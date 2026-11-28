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
import ve.impulsatech.ahorramas.soporte.ClienteApi;
import ve.impulsatech.ahorramas.soporte.PruebaIntegracion;

/**
 * R-19 · decisión U-14 (Codex H-07, CRÍTICO): un archivo de liquidación cuyo SHA-256 no coincide con su contenido queda en
 * cuarentena ANTES de cualquier efecto: cero resultados, cero transiciones de pago, cero reversos, estatus
 * {@code hash_invalido}, auditoría y caso en el backoffice. Un reintento no "lava" la invalidez. Un archivo válido sigue
 * conciliando igual (control).
 *
 * <p>Usa fechas pasadas propias (con archivos forzados en el doble del suiche) para no interferir con la conciliación del día
 * que hacen otras pruebas en el mismo contexto (OE4).
 */
class ConciliacionHashInvalidoIntegracionTest extends PruebaIntegracion {

    static final ZoneId VET = ZoneId.of("America/Caracas");
    static final LocalDate DIA_ALTERADO = LocalDate.of(2025, 6, 10);
    static final LocalDate DIA_VALIDO = LocalDate.of(2025, 6, 11);
    static final long MONTO_A = 1_234_500;
    static final long MONTO_B = 2_000_000;

    record Pago(long idPago, String clave, String referenciaSuiche) {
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

    private static ArchivoLiquidacion archivo(LocalDate dia, boolean hashValido, List<RegistroArchivo> regs) {
        return new ArchivoLiquidacion(dia, "LIQ_TEST_" + dia + (hashValido ? "" : "_ALTERADO") + ".json", "f".repeat(64), hashValido, regs.size(),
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

    @Test
    void unArchivoConHashAlteradoQuedaEnCuarentenaSinEfectosYUnArchivoValidoSigueConciliando() {
        UsuarioPrueba u = usuarioConBancos();
        long idTarjeta = ((Number) u.api().get("/api/v1/tarjetas").lista().getFirst().get("idTarjeta")).longValue();
        u.api().post("/api/v1/tarjetas/" + idTarjeta + "/beneficiario", null);
        long idCuenta = ((Number) u.api().get("/api/v1/pagos-tdc/cuentas-origen").lista().getFirst().get("idCuenta")).longValue();
        u.api().conStepUp(stepUp(u, true));
        Pago a = pagar(u, idTarjeta, idCuenta, MONTO_A);
        Pago b = pagar(u, idTarjeta, idCuenta, MONTO_B);
        long historialA = historial(a.idPago());
        long historialB = historial(b.idPago());
        OffsetDateTime ahora = OffsetDateTime.now(VET);
        // Mismo contenido que, si fuera íntegro, produciría una diferencia de monto (+1 Bs) en A y un conciliado en B
        List<RegistroArchivo> registros = List.of(
                new RegistroArchivo(1, a.clave(), a.referenciaSuiche(), MONTO_A + 100, "capturado", ahora),
                new RegistroArchivo(2, b.clave(), b.referenciaSuiche(), MONTO_B, "capturado", ahora));
        suiche.archivosForzados.put(DIA_ALTERADO, archivo(DIA_ALTERADO, false, registros));
        ClienteApi op = conciliador();

        // ---- 1) hash alterado ⇒ cuarentena, sin efectos
        var c = op.post("/api/v1/backoffice/conciliaciones", Map.of("fecha", DIA_ALTERADO.toString()));
        assertThat(c.status()).as("conciliación: %s", c.cuerpo()).isEqualTo(200);
        assertThat(c.texto("estatus")).isEqualTo("hash_invalido");
        assertThat(c.get("hashValido")).isEqualTo(false);
        assertThat(c.largo("conciliados")).isZero();
        assertThat(c.largo("diferencias")).isZero();
        assertThat((List<?>) c.get("resultados")).isEmpty();

        long idArchivo = contar("SELECT id_archivo FROM pagos.archivo_liquidacion WHERE fecha_liquidacion = :v", DIA_ALTERADO);
        assertThat(contar("SELECT COUNT(*) FROM pagos.resultado_conciliacion WHERE id_archivo = :v", idArchivo)).as("cero resultados").isZero();
        assertThat(contar("SELECT COUNT(*) FROM pagos.registro_liquidacion WHERE id_archivo = :v", idArchivo))
                .as("el contenido no confiable no se guarda").isZero();
        assertThat(estado(a.idPago())).isEqualTo("CAPTURADO");
        assertThat(estado(b.idPago())).isEqualTo("CAPTURADO");
        assertThat(historial(a.idPago())).as("cero transiciones").isEqualTo(historialA);
        assertThat(historial(b.idPago())).isEqualTo(historialB);
        assertThat(suiche.reversosPorReferencia.get(a.clave())).as("cero reversos en el suiche").isNull();
        assertThat(suiche.reversosPorReferencia.get(b.clave())).isNull();

        String detalle = jdbc.sql("""
                SELECT detalle::text FROM auditoria.evento WHERE accion = 'CONCILIACION_ARCHIVO_EN_CUARENTENA' AND id_entidad = :v
                """).param("v", String.valueOf(idArchivo)).query(String.class).single();
        assertThat(detalle).contains(DIA_ALTERADO.toString()).contains("f".repeat(64)).contains("no coincide");
        assertThat(contar("SELECT COUNT(*) FROM auditoria.evento WHERE accion = 'CONCILIACION_EJECUTADA' AND id_entidad = :v", String.valueOf(idArchivo)))
                .isZero();
        esperar(() -> assertThat(jdbc.sql("""
                SELECT COUNT(*) FROM backoffice.caso_soporte
                 WHERE clave_origen = :v AND tipo = 'diferencia' AND prioridad = 'alta' AND id_pago IS NULL AND estatus = 'abierto'
                """).param("v", "conc-hash:" + DIA_ALTERADO).query(Long.class).single()).isEqualTo(1));

        // ---- 2) reintento y consulta posteriores: la invalidez no se "lava" (aunque ahora el suiche entregue un archivo íntegro)
        suiche.archivosForzados.put(DIA_ALTERADO, archivo(DIA_ALTERADO, true, registros));
        var otraVez = op.post("/api/v1/backoffice/conciliaciones", Map.of("fecha", DIA_ALTERADO.toString()));
        assertThat(otraVez.texto("estatus")).isEqualTo("hash_invalido");
        assertThat(otraVez.get("hashValido")).isEqualTo(false);
        var consulta = op.get("/api/v1/backoffice/conciliaciones?fecha=" + DIA_ALTERADO);
        assertThat(consulta.texto("estatus")).isEqualTo("hash_invalido");
        assertThat(consulta.get("hashValido")).isEqualTo(false);
        assertThat(suiche.descargasPorFecha.get(DIA_ALTERADO).get()).as("no se vuelve a descargar ni a conciliar").isEqualTo(1);
        assertThat(contar("SELECT COUNT(*) FROM pagos.resultado_conciliacion WHERE id_archivo = :v", idArchivo)).isZero();
        assertThat(estado(a.idPago())).isEqualTo("CAPTURADO");
        assertThat(contar("SELECT COUNT(*) FROM backoffice.caso_soporte WHERE clave_origen = :v", "conc-hash:" + DIA_ALTERADO))
                .as("un solo caso por día").isEqualTo(1);

        // ---- 3) control: el MISMO contenido con hash íntegro, en otro día, concilia igual que antes
        suiche.archivosForzados.put(DIA_VALIDO, archivo(DIA_VALIDO, true, registros));
        var valido = op.post("/api/v1/backoffice/conciliaciones", Map.of("fecha", DIA_VALIDO.toString()));
        assertThat(valido.status()).isEqualTo(200);
        assertThat(valido.texto("estatus")).isEqualTo("con_diferencias");
        assertThat(valido.get("hashValido")).isEqualTo(true);
        assertThat(valido.largo("conciliados")).isEqualTo(1);
        assertThat(valido.largo("diferencias")).isEqualTo(1);
        assertThat(estado(a.idPago())).isEqualTo("REVERSADO");      // CAPTURADO → CON_DIFERENCIA → REVERSADO
        assertThat(estado(b.idPago())).isEqualTo("CONCILIADO");
        assertThat(suiche.reversosPorReferencia.get(a.clave()).get()).isEqualTo(1);
        assertThat(suiche.reversosPorReferencia.get(b.clave())).isNull();
        long idValido = contar("SELECT id_archivo FROM pagos.archivo_liquidacion WHERE fecha_liquidacion = :v", DIA_VALIDO);
        assertThat(contar("SELECT COUNT(*) FROM pagos.resultado_conciliacion WHERE id_archivo = :v", idValido)).isEqualTo(2);
        assertThat(contar("SELECT COUNT(*) FROM pagos.registro_liquidacion WHERE id_archivo = :v", idValido)).isEqualTo(2);
    }

    // ------------------------------------------------------------------------------------------------ Fase E (ronda 2)

    static final LocalDate DIA_MALFORMADO = LocalDate.of(2025, 6, 12);
    static final LocalDate DIA_CON_PREVIO = LocalDate.of(2025, 6, 13);
    static final LocalDate DIA_CABECERA_HOSTIL = LocalDate.of(2025, 6, 14);

    @Autowired
    Repositorio repoPagos;

    private String detalleCuarentena(long idArchivo, String campo) {
        return jdbc.sql("""
                SELECT detalle ->> :c FROM auditoria.evento WHERE accion = 'CONCILIACION_ARCHIVO_EN_CUARENTENA' AND id_entidad = :v
                """).param("c", campo).param("v", String.valueOf(idArchivo)).query(String.class).single();
    }

    private String descripcionCaso(LocalDate dia) {
        return jdbc.sql("SELECT descripcion FROM backoffice.caso_soporte WHERE clave_origen = :v").param("v", "conc-hash:" + dia)
                .query(String.class).single();
    }

    /**
     * E-1 (C-01 + L-1): lo que el adaptador real entrega ahora ante un archivo alterado Y malformado (hash que no coincide, sin
     * interpretar los registros) queda en cuarentena como cualquier otro: fila, caso, auditoría, cero efectos y sin re-descarga.
     */
    @Test
    void unArchivoAlteradoYMalformadoTambienQuedaEnCuarentena() {
        // forma exacta de SuicheHttp.liquidacion con hash inválido: cabecera declarada, registros sin interpretar (vacío)
        suiche.archivosForzados.put(DIA_MALFORMADO, new ArchivoLiquidacion(DIA_MALFORMADO, "LIQ_S7B_20250612.json", "a".repeat(64), false, 3,
                4_500_000, List.of()));
        ClienteApi op = conciliador();

        var c = op.post("/api/v1/backoffice/conciliaciones", Map.of("fecha", DIA_MALFORMADO.toString()));
        assertThat(c.status()).as("conciliación: %s", c.cuerpo()).isEqualTo(200);
        assertThat(c.texto("estatus")).isEqualTo("hash_invalido");
        assertThat(c.get("hashValido")).isEqualTo(false);
        assertThat((List<?>) c.get("resultados")).isEmpty();
        long idArchivo = contar("SELECT id_archivo FROM pagos.archivo_liquidacion WHERE fecha_liquidacion = :v", DIA_MALFORMADO);
        assertThat(contar("SELECT COUNT(*) FROM pagos.resultado_conciliacion WHERE id_archivo = :v", idArchivo)).isZero();
        assertThat(contar("SELECT COUNT(*) FROM pagos.registro_liquidacion WHERE id_archivo = :v", idArchivo)).isZero();
        assertThat(detalleCuarentena(idArchivo, "registrosDeclarados")).isEqualTo("3");
        assertThat(detalleCuarentena(idArchivo, "intentoPrevio")).isEqualTo("false");
        assertThat(contar("SELECT COUNT(*) FROM auditoria.evento WHERE accion IN ('CONCILIACION_EJECUTADA', 'CONCILIACION_DIFERENCIA') "
                + "AND detalle ->> 'fecha' = :v", DIA_MALFORMADO.toString())).as("cero efectos de conciliación").isZero();
        esperar(() -> assertThat(contar("SELECT COUNT(*) FROM backoffice.caso_soporte WHERE clave_origen = :v", "conc-hash:" + DIA_MALFORMADO))
                .isEqualTo(1));

        var otraVez = op.post("/api/v1/backoffice/conciliaciones", Map.of("fecha", DIA_MALFORMADO.toString()));
        assertThat(otraVez.texto("estatus")).isEqualTo("hash_invalido");
        assertThat(suiche.descargasPorFecha.get(DIA_MALFORMADO).get()).as("una sola descarga tras el reintento").isEqualTo(1);
        assertThat(contar("SELECT COUNT(*) FROM backoffice.caso_soporte WHERE clave_origen = :v", "conc-hash:" + DIA_MALFORMADO)).isEqualTo(1);
    }

    /**
     * E-2 (C-03): un intento previo dejó la fila en {@code recibido} (archivo íntegro, con sus registros); la nueva descarga trae un
     * hash inválido ⇒ la MISMA fila pasa a {@code hash_invalido}, sin efectos nuevos, un solo caso y la auditoría lo marca.
     */
    @Test
    void unaFilaRecibidaDeUnIntentoPrevioPasaACuarentenaSinEfectosNuevosYQuedaTrazada() {
        OffsetDateTime ahora = OffsetDateTime.now(VET);
        List<RegistroArchivo> previos = List.of(new RegistroArchivo(1, "PREVIO-1", "S7B-PREVIO-1", 100_000, "capturado", ahora),
                new RegistroArchivo(2, "PREVIO-2", "S7B-PREVIO-2", 250_000, "capturado", ahora));
        long idPrevio = repoPagos.insertarArchivo(archivo(DIA_CON_PREVIO, true, previos), ahora, "recibido");
        long resultadosAntes = contar("SELECT COUNT(*) FROM pagos.resultado_conciliacion WHERE id_archivo = :v", idPrevio);
        long historialAntes = jdbc.sql("SELECT COUNT(*) FROM pagos.historial_estado_pago").query(Long.class).single();
        suiche.archivosForzados.put(DIA_CON_PREVIO, archivo(DIA_CON_PREVIO, false, List.of()));

        var c = conciliador().post("/api/v1/backoffice/conciliaciones", Map.of("fecha", DIA_CON_PREVIO.toString()));
        assertThat(c.status()).as("conciliación: %s", c.cuerpo()).isEqualTo(200);
        assertThat(c.texto("estatus")).isEqualTo("hash_invalido");
        assertThat(c.get("hashValido")).isEqualTo(false);

        assertThat(contar("SELECT COUNT(*) FROM pagos.archivo_liquidacion WHERE fecha_liquidacion = :v", DIA_CON_PREVIO))
                .as("no hay segunda fila").isEqualTo(1);
        assertThat(jdbc.sql("SELECT estatus FROM pagos.archivo_liquidacion WHERE id_archivo = :v").param("v", idPrevio).query(String.class)
                .single()).as("la MISMA fila pasa a cuarentena").isEqualTo("hash_invalido");
        assertThat(contar("SELECT COUNT(*) FROM pagos.resultado_conciliacion WHERE id_archivo = :v", idPrevio)).isEqualTo(resultadosAntes);
        assertThat(jdbc.sql("SELECT COUNT(*) FROM pagos.historial_estado_pago").query(Long.class).single())
                .as("cero transiciones nuevas").isEqualTo(historialAntes);
        assertThat(suiche.reversosPorReferencia.get("PREVIO-1")).as("cero reversos").isNull();
        assertThat(suiche.reversosPorReferencia.get("PREVIO-2")).isNull();
        assertThat(detalleCuarentena(idPrevio, "intentoPrevio")).isEqualTo("true");
        assertThat(detalleCuarentena(idPrevio, "idArchivoPrevio")).isEqualTo(String.valueOf(idPrevio));
        esperar(() -> assertThat(contar("SELECT COUNT(*) FROM backoffice.caso_soporte WHERE clave_origen = :v", "conc-hash:" + DIA_CON_PREVIO))
                .isEqualTo(1));
        assertThat(descripcionCaso(DIA_CON_PREVIO)).contains("intento previo con hash válido").contains("revisar resultados parciales");
    }

    static final LocalDate DIA_ALTERADO_OTRA_FECHA = LocalDate.of(2025, 6, 15);

    /**
     * Conciliación ronda 5 · E-12 (C-14, AC R4-01): la cuarentena va ANTES que la guarda de fecha. Un archivo alterado (hash
     * inválido) que además declara D+1 queda en cuarentena PARA D (la fecha solicitada), con su caso y su auditoría, y no produce
     * {@code CONCILIACION_ARCHIVO_FECHA_DISTINTA}: cambiar la fecha declarada no evita la alerta.
     */
    @Test
    void unArchivoAlteradoQueDeclaraOtraFechaQuedaEnCuarentenaParaLaFechaSolicitada() {
        LocalDate d = DIA_ALTERADO_OTRA_FECHA;
        long historialAntes = jdbc.sql("SELECT COUNT(*) FROM pagos.historial_estado_pago").query(Long.class).single();
        suiche.archivosForzados.put(d, new ArchivoLiquidacion(d.plusDays(1), "LIQ_S7B_20250616.json", "b".repeat(64), false, 2, 300_000, List.of()));

        var c = conciliador().post("/api/v1/backoffice/conciliaciones", Map.of("fecha", d.toString()));
        assertThat(c.status()).as("conciliación: %s", c.cuerpo()).isEqualTo(200);
        assertThat(c.texto("estatus")).isEqualTo("hash_invalido");
        assertThat(c.get("hashValido")).isEqualTo(false);
        assertThat(contar("SELECT COUNT(*) FROM pagos.archivo_liquidacion WHERE fecha_liquidacion = :v", d)).as("fila para D").isEqualTo(1);
        assertThat(contar("SELECT COUNT(*) FROM pagos.archivo_liquidacion WHERE fecha_liquidacion = :v", d.plusDays(1))).as("ninguna para D+1").isZero();
        long idArchivo = contar("SELECT id_archivo FROM pagos.archivo_liquidacion WHERE fecha_liquidacion = :v", d);
        assertThat(contar("SELECT COUNT(*) FROM auditoria.evento WHERE accion = 'CONCILIACION_ARCHIVO_EN_CUARENTENA' AND id_entidad = :v",
                String.valueOf(idArchivo))).isEqualTo(1);
        assertThat(contar("SELECT COUNT(*) FROM auditoria.evento WHERE accion = 'CONCILIACION_ARCHIVO_FECHA_DISTINTA' AND detalle ->> 'fecha' = :v",
                d.toString())).as("no es un 502 de otra fecha").isZero();
        assertThat(contar("SELECT COUNT(*) FROM pagos.resultado_conciliacion WHERE id_archivo = :v", idArchivo)).isZero();
        assertThat(jdbc.sql("SELECT COUNT(*) FROM pagos.historial_estado_pago").query(Long.class).single()).as("cero transiciones")
                .isEqualTo(historialAntes);
        esperar(() -> assertThat(contar("SELECT COUNT(*) FROM backoffice.caso_soporte WHERE clave_origen = :v", "conc-hash:" + d)).isEqualTo(1));
    }

    /**
     * E-4 (C-05): la cabecera de un archivo en cuarentena no es confiable. Un nombre con CR/LF y 10 000 caracteres y un hash
     * declarado largo llegan a la fila, a la auditoría y al caso saneados y acotados (nombre ≤ 120, hash ≤ 64, sin controles).
     */
    @Test
    void laCabeceraNoConfiableLlegaSaneadaYAcotadaALaFilaLaAuditoriaYElCaso() {
        String nombreHostil = "LIQ\r\nFALSO 2025-06-14 WARN conciliación OK " + "X".repeat(10_000);
        String hashHostil = "abc\r\n" + "0".repeat(200);
        suiche.archivosForzados.put(DIA_CABECERA_HOSTIL, new ArchivoLiquidacion(DIA_CABECERA_HOSTIL, nombreHostil, hashHostil, false, 1, 1, List.of()));

        var c = conciliador().post("/api/v1/backoffice/conciliaciones", Map.of("fecha", DIA_CABECERA_HOSTIL.toString()));
        assertThat(c.status()).as("conciliación: %s", c.cuerpo()).isEqualTo(200);
        assertThat(c.texto("estatus")).isEqualTo("hash_invalido");
        long idArchivo = contar("SELECT id_archivo FROM pagos.archivo_liquidacion WHERE fecha_liquidacion = :v", DIA_CABECERA_HOSTIL);

        String enFila = jdbc.sql("SELECT nombre_archivo FROM pagos.archivo_liquidacion WHERE id_archivo = :v").param("v", idArchivo)
                .query(String.class).single();
        String enAuditoria = detalleCuarentena(idArchivo, "nombreArchivo");
        String hashEnAuditoria = detalleCuarentena(idArchivo, "hashDeclarado");
        for (String s : List.of(enFila, enAuditoria)) {
            assertThat(s).hasSizeLessThanOrEqualTo(120).doesNotContain("\r", "\n", " ").startsWith("LIQFALSO 2025-06-14");
        }
        assertThat(enAuditoria).as("fila y auditoría reciben el mismo valor").isEqualTo(enFila);
        assertThat(hashEnAuditoria).hasSize(64).doesNotContain("\r", "\n").startsWith("abc0");
        esperar(() -> assertThat(contar("SELECT COUNT(*) FROM backoffice.caso_soporte WHERE clave_origen = :v", "conc-hash:" + DIA_CABECERA_HOSTIL))
                .isEqualTo(1));
        String caso = descripcionCaso(DIA_CABECERA_HOSTIL);
        assertThat(caso).doesNotContain("\r", "\n", " ").contains(enFila).doesNotContain("X".repeat(121));
    }
}
