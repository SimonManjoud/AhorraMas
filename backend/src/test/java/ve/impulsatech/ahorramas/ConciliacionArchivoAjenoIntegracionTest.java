package ve.impulsatech.ahorramas;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import ve.impulsatech.ahorramas.pagos.aplicacion.puerto.salida.PuertosPagos.ArchivoLiquidacion;
import ve.impulsatech.ahorramas.pagos.aplicacion.puerto.salida.PuertosPagos.RegistroArchivo;
import ve.impulsatech.ahorramas.pagos.aplicacion.puerto.salida.PuertosPagos.Repositorio;
import ve.impulsatech.ahorramas.pagos.dominio.TextoNoConfiable;
import ve.impulsatech.ahorramas.soporte.ClienteApi;
import ve.impulsatech.ahorramas.soporte.PruebaIntegracion;

/**
 * R-19 · Conciliación ronda 4 (consolidación con Codex, {@code -concil-cierre.md} §10.3), sobre PostgreSQL real.
 *
 * <ul>
 *   <li><b>E-7 (C-10, Codex H-02):</b> un archivo ÍNTEGRO que declara otra fecha no es el de este día ⇒ 502 sin registrar fila (ni
 *       para la fecha pedida ni para la declarada), sin resultados, transiciones ni reversos, con auditoría; el reintento con el
 *       archivo correcto concilia normal.</li>
 *   <li><b>E-9 (C-12, Codex H-04):</b> con una fila {@code recibido} de un intento previo, una descarga íntegra con OTRO hash ⇒ 502
 *       sin efectos y con auditoría de los dos hashes; con el mismo archivo se reanuda y queda {@code procesado}.</li>
 * </ul>
 *
 * <p>En los dos casos el archivo ajeno está armado para que, si se conciliara, produjera efectos observables: un registro con
 * +1 Bs (⇒ {@code dif_monto} ⇒ {@code CON_DIFERENCIA} ⇒ reverso en el suiche) y uno exacto (⇒ {@code CONCILIADO}). Fechas pasadas
 * propias para no cruzarse con la conciliación del día de otras pruebas del mismo contexto (OE4).
 */
class ConciliacionArchivoAjenoIntegracionTest extends PruebaIntegracion {

    static final ZoneId VET = ZoneId.of("America/Caracas");
    static final LocalDate DIA_OTRA_FECHA = LocalDate.of(2025, 6, 20);
    static final LocalDate DIA_CON_RECIBIDO = LocalDate.of(2025, 6, 22);
    static final long MONTO_1 = 1_111_100;
    static final long MONTO_2 = 2_222_200;

    @Autowired
    Repositorio repoPagos;

    record Pago(long idPago, String clave, String referenciaSuiche) {
    }

    private List<Pago> dosPagosCapturados() {
        UsuarioPrueba u = usuarioConBancos();
        long idTarjeta = ((Number) u.api().get("/api/v1/tarjetas").lista().getFirst().get("idTarjeta")).longValue();
        u.api().post("/api/v1/tarjetas/" + idTarjeta + "/beneficiario", null);
        long idCuenta = ((Number) u.api().get("/api/v1/pagos-tdc/cuentas-origen").lista().getFirst().get("idCuenta")).longValue();
        u.api().conStepUp(stepUp(u, true));
        return List.of(pagar(u, idTarjeta, idCuenta, MONTO_1), pagar(u, idTarjeta, idCuenta, MONTO_2));
    }

    private Pago pagar(UsuarioPrueba u, long idTarjeta, long idCuenta, long monto) {
        String clave = UUID.randomUUID().toString();
        var r = u.api().conCabecera("Idempotency-Key", clave).post("/api/v1/pagos-tdc", Map.of("idTarjeta", idTarjeta, "idCuentaOrigen", idCuenta,
                "montoCts", monto, "beneficiarioConfirmado", true));
        assertThat(r.status()).as("pago: %s", r.cuerpo()).isEqualTo(201);
        assertThat(r.texto("estado")).isEqualTo("CAPTURADO");
        return new Pago(r.largo("idPago"), clave, r.texto("referenciaSuiche"));
    }

    private ClienteApi conciliador() {
        ClienteApi op = cliente();
        var login = op.post("/api/v1/backoffice/auth/login", Map.of("correoCorporativo", "conciliacion@ahorramas.test", "clave", "demo"));
        assertThat(login.status()).isEqualTo(200);
        return op.conToken(login.texto("accessToken"));
    }

    private static RegistroArchivo registro(int linea, Pago p, long monto) {
        return new RegistroArchivo(linea, p.clave(), p.referenciaSuiche(), monto, "capturado", OffsetDateTime.now(VET));
    }

    /** Archivo íntegro (hashValido = true) con la fecha declarada y el hash dados; cabecera coherente con sus registros. */
    private static ArchivoLiquidacion integro(LocalDate declarada, String hash, List<RegistroArchivo> regs) {
        return new ArchivoLiquidacion(declarada, "LIQ_TEST_" + declarada + ".json", hash, true, regs.size(),
                regs.stream().mapToLong(RegistroArchivo::montoCts).sum(), regs);
    }

    private String estado(long idPago) {
        return jdbc.sql("SELECT estado_actual FROM pagos.pago_tdc WHERE id_pago = :p").param("p", idPago).query(String.class).single();
    }

    private long historial(long idPago) {
        return jdbc.sql("SELECT COUNT(*) FROM pagos.historial_estado_pago WHERE id_pago = :p").param("p", idPago).query(Long.class).single();
    }

    private long contar(String sql, Object valor) {
        return jdbc.sql(sql).param("v", valor).query(Long.class).single();
    }

    private long resultadosDe(Pago p) {
        return contar("SELECT COUNT(*) FROM pagos.resultado_conciliacion WHERE id_pago = :v", p.idPago());
    }

    // ------------------------------------------------------------------------------------------------ E-7

    @Test
    void unArchivoIntegroDeOtraFechaEs502SinRegistrarNadaNiReversarYElReintentoCorrectoConcilia() {
        List<Pago> p = dosPagosCapturados();
        Pago uno = p.get(0);
        Pago dos = p.get(1);
        long historialUno = historial(uno.idPago());
        long historialDos = historial(dos.idPago());
        LocalDate declarada = DIA_OTRA_FECHA.plusDays(1);
        suiche.archivosForzados.put(DIA_OTRA_FECHA, integro(declarada, "1f".repeat(32),
                List.of(registro(1, uno, MONTO_1 + 100), registro(2, dos, MONTO_2))));
        ClienteApi op = conciliador();

        var c = op.post("/api/v1/backoffice/conciliaciones", Map.of("fecha", DIA_OTRA_FECHA.toString()));
        // primero los efectos de dinero (lo que la sonda de Codex H-02 observó): ni reverso ni transición
        assertThat(suiche.reversosPorReferencia.get(uno.clave())).as("cero reversos (respuesta: %s)", c.cuerpo()).isNull();
        assertThat(estado(uno.idPago())).isEqualTo("CAPTURADO");
        assertThat(estado(dos.idPago())).isEqualTo("CAPTURADO");
        assertThat(c.status()).as("conciliación: %s", c.cuerpo()).isEqualTo(502);
        assertThat(c.texto("codigo")).isEqualTo("SERVICIO_EXTERNO");
        assertThat(contar("SELECT COUNT(*) FROM pagos.archivo_liquidacion WHERE fecha_liquidacion = :v", DIA_OTRA_FECHA))
                .as("sin fila para la fecha pedida").isZero();
        assertThat(contar("SELECT COUNT(*) FROM pagos.archivo_liquidacion WHERE fecha_liquidacion = :v", declarada))
                .as("ni para la fecha declarada").isZero();
        assertThat(resultadosDe(uno)).as("cero resultados").isZero();
        assertThat(resultadosDe(dos)).isZero();
        assertThat(estado(uno.idPago())).isEqualTo("CAPTURADO");
        assertThat(estado(dos.idPago())).isEqualTo("CAPTURADO");
        assertThat(historial(uno.idPago())).as("cero transiciones").isEqualTo(historialUno);
        assertThat(historial(dos.idPago())).isEqualTo(historialDos);
        assertThat(suiche.reversosPorReferencia.get(uno.clave())).as("cero reversos").isNull();
        assertThat(suiche.reversosPorReferencia.get(dos.clave())).isNull();
        String detalle = jdbc.sql("""
                SELECT detalle::text FROM auditoria.evento WHERE accion = 'CONCILIACION_ARCHIVO_FECHA_DISTINTA' AND detalle ->> 'fecha' = :v
                """).param("v", DIA_OTRA_FECHA.toString()).query(String.class).single();
        assertThat(detalle).contains("\"fechaDeclarada\": \"" + declarada + "\"").contains("1f".repeat(32));
        assertThat(op.get("/api/v1/backoffice/conciliaciones?fecha=" + DIA_OTRA_FECHA).texto("estatus")).isEqualTo("sin_archivo");

        // reintento con el archivo correcto del día ⇒ concilia normal (el 502 no dejó nada que lo bloquee)
        suiche.archivosForzados.put(DIA_OTRA_FECHA, integro(DIA_OTRA_FECHA, "2e".repeat(32),
                List.of(registro(1, uno, MONTO_1), registro(2, dos, MONTO_2))));
        var bien = op.post("/api/v1/backoffice/conciliaciones", Map.of("fecha", DIA_OTRA_FECHA.toString()));
        assertThat(bien.status()).as("reintento: %s", bien.cuerpo()).isEqualTo(200);
        assertThat(bien.texto("estatus")).isEqualTo("procesado");
        assertThat(bien.largo("conciliados")).isEqualTo(2);
        assertThat(estado(uno.idPago())).isEqualTo("CONCILIADO");
        assertThat(estado(dos.idPago())).isEqualTo("CONCILIADO");
        assertThat(suiche.reversosPorReferencia.get(uno.clave())).isNull();
    }

    // ------------------------------------------------------------------------------------------------ Ronda 5 · E-11 (C-13, R-02)

    static final LocalDate DIA_NOMBRE_PAN_OTRA_FECHA = LocalDate.of(2025, 6, 24);
    static final LocalDate DIA_NOMBRE_PAN_CUARENTENA = LocalDate.of(2025, 6, 25);
    static final String PAN_VISA = "4111111111111111";
    static final String PAN_AMEX = "378282246310005";

    static String digitos(String s) {
        return s == null ? "" : s.replaceAll("[^0-9]", "");
    }

    /**
     * ① Un archivo íntegro de otra fecha cuyo nombre y hash declarados llevan un PAN ⇒ 502 y la auditoría inmutable
     * {@code FECHA_DISTINTA} no tiene el nombre (E-11) y el hash queda como marcador. Luego el archivo correcto del día, con el
     * mismo nombre con PAN, concilia y la FILA guarda el marcador, no el nombre.
     */
    @Test
    void unNombreOHashConFormaDePanNoLlegaALaAuditoriaDeFechaDistintaNiALaFila() {
        LocalDate d = DIA_NOMBRE_PAN_OTRA_FECHA;
        ArchivoLiquidacion ajeno = new ArchivoLiquidacion(d.plusDays(1), "LIQ_" + PAN_VISA + ".json", PAN_VISA, true, 0, 0, List.of());
        suiche.archivosForzados.put(d, ajeno);
        ClienteApi op = conciliador();
        var c = op.post("/api/v1/backoffice/conciliaciones", Map.of("fecha", d.toString()));
        assertThat(c.status()).as("conciliación: %s", c.cuerpo()).isEqualTo(502);
        String detalle = jdbc.sql("""
                SELECT detalle::text FROM auditoria.evento WHERE accion = 'CONCILIACION_ARCHIVO_FECHA_DISTINTA' AND detalle ->> 'fecha' = :v
                """).param("v", d.toString()).query(String.class).single();
        assertThat(digitos(detalle)).as("ni el nombre ni el hash con PAN").doesNotContain(PAN_VISA);
        assertThat(detalle).doesNotContain("nombreArchivo").contains(TextoNoConfiable.MARCADOR_PAN);

        suiche.archivosForzados.put(d, new ArchivoLiquidacion(d, "LIQ_" + PAN_VISA + ".json", "c".repeat(64), true, 0, 0, List.of()));
        var bien = op.post("/api/v1/backoffice/conciliaciones", Map.of("fecha", d.toString()));
        assertThat(bien.status()).as("reintento: %s", bien.cuerpo()).isEqualTo(200);
        assertThat(bien.texto("estatus")).isEqualTo("procesado");
        assertThat(jdbc.sql("SELECT nombre_archivo FROM pagos.archivo_liquidacion WHERE fecha_liquidacion = :v").param("v", d).query(String.class)
                .single()).isEqualTo(TextoNoConfiable.MARCADOR_PAN);
        assertThat(digitos(bien.texto("nombreArchivo"))).doesNotContain(PAN_VISA);
    }

    /**
     * ② Cuarentena con nombre y hash declarados con PAN (agrupado y Amex) ⇒ ni la fila, ni {@code auditoria.evento}, ni el
     * outbox ({@code event_publication}), ni el caso del backoffice, ni la respuesta contienen el valor.
     */
    @Test
    void enCuarentenaUnNombreOHashConFormaDePanNoLlegaANingunaEvidencia() {
        LocalDate d = DIA_NOMBRE_PAN_CUARENTENA;
        suiche.archivosForzados.put(d, new ArchivoLiquidacion(d, "LIQ 4111 1111 1111 1111.json", "3782-822463-10005", false, 1, 100, List.of()));
        var c = conciliador().post("/api/v1/backoffice/conciliaciones", Map.of("fecha", d.toString()));
        assertThat(c.status()).as("conciliación: %s", c.cuerpo()).isEqualTo(200);
        assertThat(c.texto("estatus")).isEqualTo("hash_invalido");
        assertThat(digitos(json.writeValueAsString(c.cuerpo()))).doesNotContain(PAN_VISA).doesNotContain(PAN_AMEX);

        long idArchivo = contar("SELECT id_archivo FROM pagos.archivo_liquidacion WHERE fecha_liquidacion = :v", d);
        String fila = jdbc.sql("SELECT nombre_archivo || ' ' || hash_archivo FROM pagos.archivo_liquidacion WHERE id_archivo = :v").param("v", idArchivo)
                .query(String.class).single();
        assertThat(fila).startsWith(TextoNoConfiable.MARCADOR_PAN);
        List<String> evidencia = new java.util.ArrayList<>(List.of(fila));
        evidencia.addAll(jdbc.sql("SELECT detalle::text FROM auditoria.evento WHERE entidad = 'ARCHIVO_LIQUIDACION' AND id_entidad = :v")
                .param("v", String.valueOf(idArchivo)).query(String.class).list());
        esperar(() -> assertThat(contar("SELECT COUNT(*) FROM backoffice.caso_soporte WHERE clave_origen = :v", "conc-hash:" + d)).isEqualTo(1));
        evidencia.add(jdbc.sql("SELECT descripcion FROM backoffice.caso_soporte WHERE clave_origen = :v").param("v", "conc-hash:" + d)
                .query(String.class).single());
        List<String> outbox = jdbc.sql("SELECT serialized_event FROM public.event_publication WHERE serialized_event LIKE :v")
                .param("v", "%" + d + "%").query(String.class).list();
        assertThat(outbox).as("el evento del rechazo está en el outbox").isNotEmpty();
        evidencia.addAll(outbox);
        assertThat(evidencia).hasSizeGreaterThanOrEqualTo(4)
                .allSatisfy(e -> assertThat(digitos(e)).as(e).doesNotContain(PAN_VISA).doesNotContain(PAN_AMEX));
        assertThat(String.join(" ", evidencia)).contains(TextoNoConfiable.MARCADOR_PAN);
    }

    // ------------------------------------------------------------------------------------------------ E-9

    @Test
    void conUnaFilaRecibidaUnaDescargaIntegraConOtroHashEs502SinEfectosYConElMismoArchivoSeReanuda() {
        List<Pago> p = dosPagosCapturados();
        Pago uno = p.get(0);
        Pago dos = p.get(1);
        // archivo A: lo que el intento previo alcanzó a guardar (fila recibido + sus registros), sin resultados
        ArchivoLiquidacion a = integro(DIA_CON_RECIBIDO, "a".repeat(64), List.of(registro(1, uno, MONTO_1), registro(2, dos, MONTO_2)));
        long idPrevio = repoPagos.insertarArchivo(a, OffsetDateTime.now(VET), "recibido");
        // archivo B: íntegro, misma fecha, otro hash y otro contenido (líneas cruzadas y +1 Bs en el pago dos)
        suiche.archivosForzados.put(DIA_CON_RECIBIDO, integro(DIA_CON_RECIBIDO, "b".repeat(64),
                List.of(registro(1, dos, MONTO_2 + 100), registro(2, uno, MONTO_1))));
        long historialUno = historial(uno.idPago());
        long historialDos = historial(dos.idPago());
        ClienteApi op = conciliador();

        var c = op.post("/api/v1/backoffice/conciliaciones", Map.of("fecha", DIA_CON_RECIBIDO.toString()));
        // primero los efectos (lo que describe Codex H-04): ni reverso ni transición con el archivo ajeno
        assertThat(suiche.reversosPorReferencia.get(dos.clave())).as("cero reversos (respuesta: %s)", c.cuerpo()).isNull();
        assertThat(estado(uno.idPago())).isEqualTo("CAPTURADO");
        assertThat(estado(dos.idPago())).isEqualTo("CAPTURADO");
        assertThat(c.status()).as("conciliación: %s", c.cuerpo()).isEqualTo(502);
        assertThat(c.texto("codigo")).isEqualTo("SERVICIO_EXTERNO");
        assertThat(contar("SELECT COUNT(*) FROM pagos.resultado_conciliacion WHERE id_archivo = :v", idPrevio)).as("cero resultados").isZero();
        assertThat(jdbc.sql("SELECT estatus FROM pagos.archivo_liquidacion WHERE id_archivo = :v").param("v", idPrevio).query(String.class)
                .single()).isEqualTo("recibido");
        assertThat(contar("SELECT COUNT(*) FROM pagos.registro_liquidacion WHERE id_archivo = :v", idPrevio))
                .as("los registros guardados no cambian").isEqualTo(2);
        assertThat(estado(uno.idPago())).isEqualTo("CAPTURADO");
        assertThat(estado(dos.idPago())).isEqualTo("CAPTURADO");
        assertThat(historial(uno.idPago())).as("cero transiciones").isEqualTo(historialUno);
        assertThat(historial(dos.idPago())).isEqualTo(historialDos);
        assertThat(suiche.reversosPorReferencia.get(dos.clave())).as("cero reversos").isNull();
        String detalle = jdbc.sql("""
                SELECT detalle::text FROM auditoria.evento WHERE accion = 'CONCILIACION_ARCHIVO_DISTINTO_DEL_RECIBIDO' AND id_entidad = :v
                """).param("v", String.valueOf(idPrevio)).query(String.class).single();
        assertThat(detalle).contains("a".repeat(64)).contains("b".repeat(64)).contains(DIA_CON_RECIBIDO.toString());

        // control: el MISMO archivo A otra vez ⇒ reanuda sobre la fila guardada y queda procesado
        suiche.archivosForzados.put(DIA_CON_RECIBIDO, a);
        var reanuda = op.post("/api/v1/backoffice/conciliaciones", Map.of("fecha", DIA_CON_RECIBIDO.toString()));
        assertThat(reanuda.status()).as("reanudación: %s", reanuda.cuerpo()).isEqualTo(200);
        assertThat(reanuda.texto("estatus")).isEqualTo("procesado");
        assertThat(contar("SELECT COUNT(*) FROM pagos.archivo_liquidacion WHERE fecha_liquidacion = :v", DIA_CON_RECIBIDO)).isEqualTo(1);
        assertThat(contar("SELECT COUNT(*) FROM pagos.resultado_conciliacion WHERE id_archivo = :v", idPrevio)).isEqualTo(2);
        assertThat(estado(uno.idPago())).isEqualTo("CONCILIADO");
        assertThat(estado(dos.idPago())).isEqualTo("CONCILIADO");
        assertThat(suiche.reversosPorReferencia.get(dos.clave())).isNull();
    }
}
