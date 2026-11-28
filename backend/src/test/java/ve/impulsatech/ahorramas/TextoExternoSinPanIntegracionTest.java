package ve.impulsatech.ahorramas;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.Base64;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.modulith.events.core.EventSerializer;
import org.springframework.transaction.support.TransactionTemplate;
import ve.impulsatech.ahorramas.SinPanIntegracionTest.Hallazgo;
import ve.impulsatech.ahorramas.compartido.dominio.DetectorPan;
import ve.impulsatech.ahorramas.compartido.dominio.TextoNoConfiable;
import ve.impulsatech.ahorramas.consolidacion.api.EventosConsolidacion;
import ve.impulsatech.ahorramas.consolidacion.aplicacion.puerto.salida.PuertosConsolidacion.CuentaExterna;
import ve.impulsatech.ahorramas.consolidacion.aplicacion.puerto.salida.PuertosConsolidacion.MovimientoExterno;
import ve.impulsatech.ahorramas.cofre.api.EventosCofre;
import ve.impulsatech.ahorramas.identidad.api.EventosIdentidad;
import ve.impulsatech.ahorramas.pagos.api.EventosPagos;
import ve.impulsatech.ahorramas.pagos.api.PagosApi;
import ve.impulsatech.ahorramas.puntos.api.EventosPuntos;
import ve.impulsatech.ahorramas.soporte.ClienteApi;
import ve.impulsatech.ahorramas.soporte.PruebaIntegracion;
import ve.impulsatech.ahorramas.soporte.SistemasExternosFalsos.KycFalso;
import ve.impulsatech.ahorramas.soporte.SistemasExternosFalsos.SuicheFalso;

/**
 * 2026-11-27-r02 (Codex H-02 / CI C-02, C-08, C-09; R-02): ningún texto que llega de un sistema externo (suiche, Open Banking, KYC) ni
 * texto libre del titular que el núcleo reenvía (modelo del dispositivo, nombre de la meta, alias, motivo de revocación, propósito del
 * OTP) llega con forma de PAN a tablas, al outbox ({@code public.event_publication}) ni a los casos de backoffice. La única excepción son
 * las llaves de protocolo en filas mutables (residual R-O ampliado, decisión R02-03), que T-08 fija como frontera.
 *
 * <p><b>Oráculo propio, independiente de {@code DetectorPan}</b> (plan §6): {@link #celdasConDigitos} es la PROYECCIÓN DE DÍGITOS de
 * cada celda de texto/JSON de los esquemas del núcleo y del outbox ({@code regexp_replace(col::text, '[^0-9]', '', 'g')}): una celda
 * "contiene el PAN" si esa proyección contiene sus dígitos, con cualquier separador o marcado. Cada escenario usa un PAN de prueba
 * público DISTINTO (Luhn fijado con el Luhn propio de {@link SinPanIntegracionTest#pasaLuhn}) y exige que las celdas NUEVAS que lo
 * contienen sean EXACTAMENTE el conjunto permitido (vacío, salvo {@code pagos.pago_tdc.referencia_suiche} en T-01 y las llaves de T-08).
 * Además corre el barrido de forma de la ronda 3 de CI ({@link #barridoDeForma}: el detector propio de {@link SinPanIntegracionTest},
 * con el outbox decodificado por {@code event_type}; sin máscaras por forma). Todo se mide contra el estado previo (por valor), así no
 * depende de lo que otras clases dejaron en la BD compartida; los ganchos de los dobles y los valores permitidos se limpian en
 * {@code finally} y la limpieza se verifica FUERA del {@code finally} (RK-4).
 */
@ExtendWith(OutputCaptureExtension.class)
class TextoExternoSinPanIntegracionTest extends PruebaIntegracion {

    static final ZoneId VET = ZoneId.of("America/Caracas");
    static final String MARCADOR = TextoNoConfiable.MARCADOR_PAN;

    // Un PAN de prueba público por escenario (todas las agrupaciones son convencionales: el detector de producción las ve)
    static final String PAN_T01_REF_SUICHE = "5105 1051 0510 5100";
    static final String PAN_T02_MOTIVO = "5500-0000-0000-0004";
    static final String PAN_T03_MOTIVO_CAPTURA = "3530 1113 3330 0000";
    static final String PAN_T04_DESCRIPCION = "4012 8888 8888 1881";
    static final String PAN_T05_MOTIVO_KYC = "6011 1111 1111 1117";
    static final String PAN_T05_REF_KYC = "4222222222222";
    static final String PAN_T06_MODELO = "3714 496353 98431";
    static final String PAN_T07_META = "4242424242424242";
    static final String PAN_T07_ALIAS = "5555 5555 5555 4444";
    static final String PAN_T07_REVOCACION = "6011 0009 9013 9424";
    static final String PAN_T07_OTP = "4000056655665556";
    static final String PAN_T08_REF_CUENTA = "6011 6011 6011 6611";
    static final String PAN_T08_REF_MOVIMIENTO = "3056 9309 0259 04";
    static final String PAN_T08_COD_AUTORIZACION = "3566 0020 2036 0505";
    static final List<String> PANES = List.of(PAN_T01_REF_SUICHE, PAN_T02_MOTIVO, PAN_T03_MOTIVO_CAPTURA, PAN_T04_DESCRIPCION,
            PAN_T05_MOTIVO_KYC, PAN_T05_REF_KYC, PAN_T06_MODELO, PAN_T07_META, PAN_T07_ALIAS, PAN_T07_REVOCACION, PAN_T07_OTP,
            PAN_T08_REF_CUENTA, PAN_T08_REF_MOVIMIENTO, PAN_T08_COD_AUTORIZACION);

    // 2026-11-27-r02 ronda 2 (Fase E): un PAN de prueba público NUEVO por escenario, distinto de los 14 de la ronda 1
    static final String PAN_T05C_SANCIONES = "3782 822463 10005";
    static final String PAN_T05C_CONTROL = "5200 8282 8282 8210";
    static final String PAN_T07_NOMBRE = "6555 9000 0060 4105";
    static final String PAN_T09_META = "2223 0031 2200 3222";
    static final String PAN_T09B_EVENTO = "6200 0000 0000 0005";
    static final String PAN_T10_ESTADO = "4000002500003155";
    static final List<String> PANES_R2 = List.of(PAN_T05C_SANCIONES, PAN_T05C_CONTROL, PAN_T07_NOMBRE, PAN_T09_META, PAN_T09B_EVENTO,
            PAN_T10_ESTADO);

    // 2026-11-27-r02 ronda 3: un PAN de prueba público NUEVO, distinto de los 20 de las rondas 1 y 2
    static final String PAN_T11_REF_REPETIDA = "5425 2334 3010 9903";
    static final List<String> PANES_R3 = List.of(PAN_T11_REF_REPETIDA);

    /** Fecha dedicada de T-01 (no la usa ninguna otra prueba): la conciliación del día de hoy es de OE4. */
    static final LocalDate DIA_T01 = LocalDate.of(2025, 9, 17);

    @Autowired
    KycFalso kyc;
    @Autowired
    EventSerializer serializadorOutbox;
    @Autowired
    ApplicationEventPublisher publicador;
    @Autowired
    TransactionTemplate tx;
    @Autowired
    PagosApi pagosApi;

    // ------------------------------------------------------------------------------------------ oráculo

    static String digitos(String s) {
        return s.replaceAll("[^0-9]", "");
    }

    /** Una celda de texto: columna y valor. {@code toString} enmascara los dígitos (el log de CI no lleva números de tarjeta). */
    record Celda(String columna, String valor) {
        @Override
        public String toString() {
            String muestra = valor.length() > 240 ? valor.substring(0, 240) + "…" : valor;
            return columna + " → " + muestra.replaceAll("[0-9]", "#");
        }
    }

    private List<String[]> columnasDeTexto() {
        List<String[]> columnas = jdbc.sql("""
                SELECT table_schema, table_name, column_name FROM information_schema.columns
                 WHERE data_type IN ('text', 'character varying', 'character', 'json', 'jsonb')
                   AND (table_schema IN (:esquemas) OR (table_schema = 'public' AND table_name = 'event_publication'))
                 ORDER BY 1, 2, 3
                """).param("esquemas", List.copyOf(SinPanIntegracionTest.ESQUEMAS))
                .query((rs, i) -> new String[] {rs.getString(1), rs.getString(2), rs.getString(3)}).list();
        assertThat(columnas).as("columnas de texto del núcleo y del outbox").hasSizeGreaterThan(80)
                .anyMatch(c -> "event_publication".equals(c[1]) && "serialized_event".equals(c[2]))
                .anyMatch(c -> "caso_soporte".equals(c[1]) && "descripcion".equals(c[2]))
                .anyMatch(c -> "transaccion_puntos".equals(c[1]) && "descripcion".equals(c[2]))
                .anyMatch(c -> "auditoria".equals(c[0]) && "evento".equals(c[1]) && "detalle".equals(c[2]));
        return columnas;
    }

    /** Oráculo por proyección de dígitos: cada celda de texto/JSON cuyo texto, sin lo que no es dígito, contiene los del PAN. */
    private Set<Celda> celdasConDigitos(String pan) {
        String d = digitos(pan);
        assertThat(d).hasSizeBetween(13, 19);
        Set<Celda> celdas = new LinkedHashSet<>();
        for (String[] c : columnasDeTexto()) {
            String col = "\"" + c[0] + "\".\"" + c[1] + "\".\"" + c[2] + "\"";
            // identificadores tomados del catálogo y citados (prueba, no código de producción)
            jdbc.sql("SELECT " + col + "::text FROM \"" + c[0] + "\".\"" + c[1] + "\" WHERE regexp_replace(" + col
                            + "::text, '[^0-9]', '', 'g') LIKE :p")
                    .param("p", "%" + d + "%").query(String.class).list()
                    .forEach(v -> celdas.add(new Celda(c[0] + "." + c[1] + "." + c[2], v)));
        }
        return celdas;
    }

    /** Barrido de FORMA de la ronda 3 de CI (C-10): mismo recorrido que {@code SinPanIntegracionTest.barrer()}, mismos detectores. */
    private Set<Hallazgo> barridoDeForma() {
        Set<Hallazgo> conPan = new LinkedHashSet<>();
        for (String[] c : columnasDeTexto()) {
            String nombre = c[0] + "." + c[1] + "." + c[2];
            if (SinPanIntegracionTest.COLUMNA_OUTBOX.equals(nombre)) {
                jdbc.sql("SELECT event_type, serialized_event FROM public.event_publication WHERE serialized_event IS NOT NULL")
                        .query((rs, i) -> new String[] {rs.getString(1), rs.getString(2)}).list().stream()
                        .filter(f -> SinPanIntegracionTest.eventoTieneFormaDePan(f[0], f[1])).forEach(f -> conPan.add(new Hallazgo(nombre, f[1])));
                continue;
            }
            String sql = "SELECT \"" + c[2] + "\"::text FROM \"" + c[0] + "\".\"" + c[1] + "\" WHERE \"" + c[2] + "\" IS NOT NULL";
            jdbc.sql(sql).query(String.class).list().stream().filter(SinPanIntegracionTest::tieneFormaDePan)
                    .forEach(v -> conPan.add(new Hallazgo(nombre, v)));
        }
        return conPan;
    }

    static <T> Set<T> nuevos(Set<T> despues, Set<T> antes) {
        Set<T> n = new LinkedHashSet<>(despues);
        n.removeAll(antes);
        return n;
    }

    /** Estado previo de un escenario: celdas por PAN (oráculo de dígitos) y hallazgos del barrido de forma. */
    record Antes(Map<String, Set<Celda>> celdas, Set<Hallazgo> forma) {
    }

    private Antes antes(String... panes) {
        Map<String, Set<Celda>> c = new java.util.LinkedHashMap<>();
        for (String p : panes) {
            c.put(p, celdasConDigitos(p));
        }
        return new Antes(c, barridoDeForma());
    }

    /** Las celdas NUEVAS que contienen los dígitos de cada PAN son EXACTAMENTE las permitidas; el barrido de forma, igual. */
    private void exigirSoloPermitidas(Antes a, Map<String, Set<Celda>> permitidas) {
        Set<Hallazgo> formaPermitida = new LinkedHashSet<>();
        for (String p : a.celdas().keySet()) {
            Set<Celda> esperadas = permitidas.getOrDefault(p, Set.of());
            assertThat(nuevos(celdasConDigitos(p), a.celdas().get(p))).as("oráculo de dígitos · PAN %s", p.replaceAll("[0-9]", "#"))
                    .containsExactlyInAnyOrderElementsOf(esperadas);
            esperadas.forEach(e -> formaPermitida.add(new Hallazgo(e.columna(), e.valor())));
        }
        assertThat(nuevos(barridoDeForma(), a.forma())).as("barrido de forma (ronda 3 de CI)").containsExactlyInAnyOrderElementsOf(formaPermitida);
    }

    private void exigirLimpio(Antes a) {
        exigirSoloPermitidas(a, Map.of());
    }

    // ------------------------------------------------------------------------------------------ ayudas

    /**
     * JSON de los eventos DISTINTOS de un tipo cuyo campo de primer nivel vale {@code valor}, en orden de publicación. Spring Modulith
     * guarda una fila de {@code event_publication} por oyente (p. ej. {@code MovimientoRegistrado} tiene dos: cofre y notificaciones),
     * así que se agrupa por el JSON serializado.
     */
    private List<String> eventos(Class<?> tipo, String campo, Object valor) {
        return jdbc.sql("""
                SELECT serialized_event FROM public.event_publication WHERE event_type = :t AND serialized_event::jsonb ->> :c = :v
                 GROUP BY serialized_event ORDER BY MIN(publication_date)
                """).param("t", tipo.getName()).param("c", campo).param("v", String.valueOf(valor)).query(String.class).list();
    }

    /** El campo {@code campo} de cada evento distinto de {@link #eventos} (puede ser {@code null}). */
    private List<String> campoDeEventos(Class<?> tipo, String filtro, Object valor, String campo) {
        return eventos(tipo, filtro, valor).stream().map(j -> {
            var nodo = json.readTree(j).get(campo);
            return nodo == null || nodo.isNull() ? null : nodo.asString();
        }).toList();
    }

    private List<String> notificaciones(long idUsuario) {
        return jdbc.sql("SELECT mensaje FROM notificaciones.notificacion WHERE id_usuario = :u ORDER BY id_notificacion")
                .param("u", idUsuario).query(String.class).list();
    }

    private ClienteApi conciliador() {
        ClienteApi op = cliente();
        var login = op.post("/api/v1/backoffice/auth/login", Map.of("correoCorporativo", "conciliacion@ahorramas.test", "clave", "demo"));
        assertThat(login.status()).isEqualTo(200);
        return op.conToken(login.texto("accessToken"));
    }

    record Pagador(UsuarioPrueba u, long idTarjeta, long idCuenta) {
        ClienteApi.Respuesta pagar(long monto, String clave) {
            return u.api().conCabecera("Idempotency-Key", clave).post("/api/v1/pagos-tdc", Map.of("idTarjeta", idTarjeta,
                    "idCuentaOrigen", idCuenta, "montoCts", monto, "beneficiarioConfirmado", true));
        }
    }

    private Pagador pagador() {
        UsuarioPrueba u = usuarioConBancos();
        long idTarjeta = ((Number) u.api().get("/api/v1/tarjetas").lista().getFirst().get("idTarjeta")).longValue();
        assertThat(u.api().post("/api/v1/tarjetas/" + idTarjeta + "/beneficiario", null).status()).isEqualTo(200);
        long idCuenta = ((Number) u.api().get("/api/v1/pagos-tdc/cuentas-origen").lista().getFirst().get("idCuenta")).longValue();
        u.api().conStepUp(stepUp(u, true));
        return new Pagador(u, idTarjeta, idCuenta);
    }

    /** Ninguna LÍNEA de la salida capturada contiene los dígitos del PAN, con cualquier separador (oráculo de dígitos sobre los logs, E-3). */
    static void salidaSinDigitos(CapturedOutput salida, String pan) {
        assertThat(Arrays.stream(salida.getAll().split("\\R"))).as("salida capturada (logs) · PAN %s", pan.replaceAll("[0-9]", "#"))
                .noneMatch(l -> digitos(l).contains(digitos(pan)));
    }

    /** Espera a que TODOS los oyentes de los eventos de ese tipo cuyo campo vale {@code valor} hayan terminado (outbox completado). */
    private void esperarOyentes(Class<?> tipo, String campo, Object valor) {
        esperar(() -> assertThat(jdbc.sql("""
                SELECT COUNT(*) FILTER (WHERE completion_date IS NULL) || '/' || COUNT(*) FROM public.event_publication
                 WHERE event_type = :t AND serialized_event::jsonb ->> :c = :v
                """).param("t", tipo.getName()).param("c", campo).param("v", String.valueOf(valor)).query(String.class).single())
                .matches("0/[1-9][0-9]*"));
    }

    private long alertasAml04(long idUsuario) {
        return jdbc.sql("SELECT COUNT(*) FROM backoffice.alerta_aml WHERE id_usuario = :u AND regla_disparada = 'AML-04-LISTAS'")
                .param("u", idUsuario).query(Long.class).single();
    }

    /** Como {@code PruebaIntegracion.registrar()}, pero con el modelo del dispositivo dado (T-06). */
    private UsuarioPrueba registrarConModelo(String modelo) {
        return registrarCon("María", modelo);
    }

    /** Como {@code PruebaIntegracion.registrar()}, con el primer nombre y el modelo del dispositivo dados (T-06, T-07). */
    private UsuarioPrueba registrarCon(String primerNombre, String modelo) {
        int cedula;
        do {
            cedula = ThreadLocalRandom.current().nextInt(10_000_000, 29_999_999);
        } while (cedula % 1000 == 666);
        String tel = "0414" + String.format("%07d", ThreadLocalRandom.current().nextInt(10_000_000));
        String huella = "disp-" + cedula;
        ClienteApi api = cliente();
        var r = api.post("/api/v1/auth/registro", Map.of("nacionalidadDoc", "V", "cedula", cedula, "primerNombre", primerNombre,
                "primerApellido", "Pérez", "fechaNacimiento", "1995-04-12", "correo", "u" + cedula + "@correo.com", "telefonoMovil", tel,
                "pin", "123456", "dispositivo", Map.of("huella", huella, "plataforma", "Android", "modelo", modelo)));
        assertThat(r.status()).as("registro: %s", r.cuerpo()).isEqualTo(201);
        api.conToken(r.texto("accessToken"));
        registroT07 = r;
        return new UsuarioPrueba(r.largo("usuario.idUsuario"), cedula, "123456", huella, api);
    }

    /** La respuesta (sesión) del último registro hecho con {@link #registrarCon} (T-07 la revisa). */
    private ClienteApi.Respuesta registroT07;

    private ClienteApi.Respuesta enviarKyc(UsuarioPrueba u) {
        String cedula = Base64.getEncoder().encodeToString(("foto-cedula-" + u.cedula()).getBytes());
        String selfie = Base64.getEncoder().encodeToString(("foto-selfie-" + u.cedula()).getBytes());
        return u.api().post("/api/v1/kyc/verificaciones", Map.of("documentos",
                List.of(Map.of("tipo", "cedula", "contenidoBase64", cedula), Map.of("tipo", "selfie", "contenidoBase64", selfie))));
    }

    // ------------------------------------------------------------------------------------------ precondiciones

    /** Cada estímulo es un PAN distinto, pasa el Luhn PROPIO de la prueba y el detector de producción lo ve (si no, la prueba no prueba nada). */
    @Test
    void losEstimulosSonPanesDistintosQueElDetectorVe() {
        assertThat(PANES.stream().map(TextoExternoSinPanIntegracionTest::digitos).distinct()).hasSameSizeAs(PANES);
        assertThat(PANES).allSatisfy(p -> {
            assertThat(SinPanIntegracionTest.pasaLuhn(digitos(p))).as("Luhn propio · %s", p).isTrue();
            assertThat(DetectorPan.contienePan(p)).as("el detector lo ve · %s", p).isTrue();
            assertThat(SinPanIntegracionTest.tieneFormaDePan(p)).as("el barrido de forma lo ve · %s", p).isTrue();
        });
        assertThat(PAN_T08_COD_AUTORIZACION).hasSizeLessThanOrEqualTo(20);   // cabe en pagos.pago_tdc.codigo_autorizacion
        // ronda 2: los estímulos nuevos son distintos entre sí y de los 14 de la ronda 1, y los ven el Luhn propio y los dos detectores
        List<String> todos = new java.util.ArrayList<>(PANES);
        todos.addAll(PANES_R2);
        assertThat(todos.stream().map(TextoExternoSinPanIntegracionTest::digitos).distinct()).hasSameSizeAs(todos);
        assertThat(PANES_R2).allSatisfy(p -> {
            assertThat(SinPanIntegracionTest.pasaLuhn(digitos(p))).as("Luhn propio · %s", p).isTrue();
            assertThat(DetectorPan.contienePan(p)).as("el detector lo ve · %s", p).isTrue();
            assertThat(SinPanIntegracionTest.tieneFormaDePan(p)).as("el barrido de forma lo ve · %s", p).isTrue();
        });
        // ronda 3: igual para el estímulo nuevo, distinto de los 20 anteriores; cabe en pago_tdc.referencia_suiche (VARCHAR(40))
        todos.addAll(PANES_R3);
        assertThat(todos.stream().map(TextoExternoSinPanIntegracionTest::digitos).distinct()).hasSameSizeAs(todos);
        assertThat(PANES_R3).allSatisfy(p -> {
            assertThat(SinPanIntegracionTest.pasaLuhn(digitos(p))).as("Luhn propio · %s", p).isTrue();
            assertThat(DetectorPan.contienePan(p)).as("el detector lo ve · %s", p).isTrue();
            assertThat(SinPanIntegracionTest.tieneFormaDePan(p)).as("el barrido de forma lo ve · %s", p).isTrue();
            assertThat(p).hasSizeLessThanOrEqualTo(40);
        });
    }

    // ------------------------------------------------------------------------------------------ T-01 · A1 (E-17 ampliado)

    /**
     * T-01 (A1, E-17 ampliado a la conciliación con diferencia {@code falta_suiche}): el suiche devuelve una referencia con forma de
     * PAN y luego omite el registro del pago en el archivo de liquidación. La conciliación no cambia (falta_suiche, CON_DIFERENCIA →
     * REVERSADO, emparejamiento con la referencia cruda); el evento {@code DiferenciaConciliacion} y el caso de backoffice llevan el
     * marcador; el PAN solo queda en {@code pagos.pago_tdc.referencia_suiche} (R-O), que se limpia en {@code finally}.
     */
    @Test
    void laDiferenciaDeConciliacionYSuCasoNoLlevanLaReferenciaConFormaDePan() {
        Antes antes = antes(PAN_T01_REF_SUICHE);
        Pagador p = pagador();
        String clave = UUID.randomUUID().toString();
        Long idPago = null;
        try {
            suiche.refSuicheForzada = PAN_T01_REF_SUICHE;
            try {
                var pago = p.pagar(1_000_098, clave);   // escenario 98: el suiche omite el registro capturado (falta_suiche, como OE4)
                assertThat(pago.status()).as("pago: %s", pago.cuerpo()).isEqualTo(201);
                idPago = pago.largo("idPago");
                assertThat(pago.texto("estado")).isEqualTo("CAPTURADO");
            } finally {
                suiche.refSuicheForzada = null;
            }
            // fecha dedicada: la captura se mueve a DIA_T01 (pago_tdc es mutable) y el archivo de ese día no trae el registro
            assertThat(jdbc.sql("UPDATE pagos.pago_tdc SET fecha_hora_captura = :f WHERE id_pago = :p")
                    .param("f", DIA_T01.atTime(12, 0).atZone(VET).toOffsetDateTime()).param("p", idPago).update()).isEqualTo(1);
            var conc = conciliador().post("/api/v1/backoffice/conciliaciones", Map.of("fecha", DIA_T01.toString()));
            assertThat(conc.status()).as("conciliación: %s", conc.cuerpo()).isEqualTo(200);

            // (a) la conciliación no cambia
            long id = idPago;
            assertThat(jdbc.sql("SELECT resultado FROM pagos.resultado_conciliacion WHERE id_pago = :p").param("p", id).query(String.class).list())
                    .containsExactly("falta_suiche");
            assertThat(jdbc.sql("SELECT estado_actual FROM pagos.pago_tdc WHERE id_pago = :p").param("p", id).query(String.class).single())
                    .isEqualTo("REVERSADO");
            assertThat(jdbc.sql("SELECT estado_nuevo FROM pagos.historial_estado_pago WHERE id_pago = :p ORDER BY secuencia")
                    .param("p", id).query(String.class).list()).containsSubsequence("CAPTURADO", "CON_DIFERENCIA", "REVERSADO");
            // (b) el evento del outbox lleva el marcador
            assertThat(campoDeEventos(EventosPagos.DiferenciaConciliacion.class, "idPago", id, "referenciaSuiche")).containsExactly(MARCADOR);
            assertThat(campoDeEventos(EventosPagos.DiferenciaConciliacion.class, "idPago", id, "resultado")).containsExactly("falta_suiche");
            // (c) un caso por clave_origen, con el marcador en la descripción
            String claveOrigen = "conc:" + DIA_T01 + ":" + id;
            esperar(() -> assertThat(jdbc.sql("SELECT descripcion FROM backoffice.caso_soporte WHERE clave_origen = :k").param("k", claveOrigen)
                    .query(String.class).list()).singleElement().asString().contains("ref. suiche " + MARCADOR));
            assertThat(jdbc.sql("SELECT COUNT(*) FROM backoffice.caso_soporte WHERE id_pago = :p").param("p", id).query(Long.class).single())
                    .isEqualTo(1);
            // (d) el PAN solo está en la fila mutable del pago (R-O), por los dos oráculos
            exigirSoloPermitidas(antes, Map.of(PAN_T01_REF_SUICHE, Set.of(new Celda("pagos.pago_tdc.referencia_suiche", PAN_T01_REF_SUICHE))));
        } finally {
            // (e) limpieza (RK-4): por id y por valor, y también en la operación del suiche falso (el archivo del día de OE4)
            if (idPago != null) {
                jdbc.sql("UPDATE pagos.pago_tdc SET referencia_suiche = 'S7B-LIMPIADA-T01' WHERE id_pago = :p").param("p", idPago).update();
            }
            jdbc.sql("UPDATE pagos.pago_tdc SET referencia_suiche = 'S7B-LIMPIADA-T01' WHERE referencia_suiche = :r")
                    .param("r", PAN_T01_REF_SUICHE).update();
            suiche.ops.computeIfPresent(clave, (k, op) -> new SuicheFalso.Op(op.referencia(), op.monto(), op.estado(), "S7B-LIMPIADA-T01",
                    op.codAut(), op.fecha()));
        }
        exigirLimpio(antes);
    }

    // ------------------------------------------------------------------------------------------ T-02, T-03 · A2

    /**
     * T-02 (A2): el motivo de rechazo del suiche con forma de PAN llega con el marcador a la fila, al evento, a la notificación y a la API.
     * Ronda 2 (E-3, MX4): tampoco llega a los logs (salida capturada durante toda la prueba).
     */
    @Test
    void elMotivoDeRechazoDelSuicheNoGuardaNiPublicaUnPan(CapturedOutput salida) {
        Antes antes = antes(PAN_T02_MOTIVO);
        Pagador p = pagador();
        // control: el motivo real queda intacto
        var control = p.pagar(1_000_051, UUID.randomUUID().toString());
        assertThat(control.texto("estado")).isEqualTo("RECHAZADO");
        assertThat(control.texto("motivoRechazo")).isEqualTo("Fondos insuficientes");
        long idPago;
        try {
            suiche.motivoRechazoForzado = "Rechazo tarjeta " + PAN_T02_MOTIVO;
            var pago = p.pagar(2_000_051, UUID.randomUUID().toString());
            assertThat(pago.status()).as("pago: %s", pago.cuerpo()).isEqualTo(201);
            idPago = pago.largo("idPago");
            assertThat(pago.texto("estado")).isEqualTo("RECHAZADO");
            assertThat(pago.texto("motivoRechazo")).isEqualTo(MARCADOR);
        } finally {
            suiche.motivoRechazoForzado = null;
        }
        assertThat(jdbc.sql("SELECT motivo_rechazo FROM pagos.pago_tdc WHERE id_pago = :p").param("p", idPago).query(String.class).single())
                .isEqualTo(MARCADOR);
        assertThat(campoDeEventos(EventosPagos.PagoEstadoCambiado.class, "idPago", idPago, "motivo")).contains(MARCADOR)
                .allSatisfy(m -> assertThat(digitos(String.valueOf(m))).doesNotContain(digitos(PAN_T02_MOTIVO)));
        esperar(() -> assertThat(notificaciones(p.u().idUsuario())).anySatisfy(m -> assertThat(m).contains("fue rechazado: " + MARCADOR + "."))
                .anySatisfy(m -> assertThat(m).contains("fue rechazado: Fondos insuficientes.")));
        assertThat(digitos(p.u().api().get("/api/v1/pagos-tdc/" + idPago).cuerpo().toString())).doesNotContain(digitos(PAN_T02_MOTIVO));
        assertThat(digitos(p.u().api().get("/api/v1/pagos-tdc").cuerpo().toString())).doesNotContain(digitos(PAN_T02_MOTIVO));
        exigirLimpio(antes);
        salidaSinDigitos(salida, PAN_T02_MOTIVO);
    }

    /** T-03 (A2, captura): captura rechazada (escenario 77) con un motivo con PAN: se conserva el prefijo propio y el resto es el marcador. */
    @Test
    void elMotivoDeUnaCapturaRechazadaNoGuardaUnPan() {
        Antes antes = antes(PAN_T03_MOTIVO_CAPTURA);
        Pagador p = pagador();
        String clave = UUID.randomUUID().toString();
        long idPago;
        try {
            suiche.motivoRechazoForzado = "Emisor " + PAN_T03_MOTIVO_CAPTURA + " no permite";
            var pago = p.pagar(1_000_077, clave);
            assertThat(pago.status()).as("pago: %s", pago.cuerpo()).isEqualTo(201);
            idPago = pago.largo("idPago");
            assertThat(pago.texto("estado")).isEqualTo("RECHAZADO");
        } finally {
            suiche.motivoRechazoForzado = null;
        }
        assertThat(suiche.ops.get(clave).estado()).as("se reversó la autorización (flujo intacto)").isEqualTo("reversado");
        assertThat(jdbc.sql("SELECT motivo_rechazo FROM pagos.pago_tdc WHERE id_pago = :p").param("p", idPago).query(String.class).single())
                .isEqualTo("Captura rechazada por el emisor: " + MARCADOR);
        esperar(() -> assertThat(notificaciones(p.u().idUsuario())).anySatisfy(m -> assertThat(m).contains("Captura rechazada por el emisor: " + MARCADOR)));
        exigirLimpio(antes);
    }

    // ------------------------------------------------------------------------------------------ T-04 · A3

    /**
     * T-04 (A3): la descripción bancaria con forma de PAN llega con el marcador a la fila, a {@code MovimientoRegistrado}, a la
     * notificación y a la API; la descripción REAL del simulador para un pago de TDC ({@code BancoService.java:116}) queda intacta;
     * ambos movimientos se registran.
     */
    @Test
    void laDescripcionDelMovimientoBancarioNoGuardaNiPublicaUnPan() {
        Antes antes = antes(PAN_T04_DESCRIPCION);
        UsuarioPrueba u = usuarioConBancos();
        String refPan = "T04-PAN-" + u.cedula();
        String refReal = "T04-REAL-" + u.cedula();
        String real = "PAGO TDC *1234 AHORRA+ REF 18464838-956";
        OffsetDateTime ahora = OffsetDateTime.now(VET);
        openBanking.inyectar("0901", new MovimientoExterno(refPan, ahora, "debito", 150_000, "PAGO TDC " + PAN_T04_DESCRIPCION, "pago_tdc"));
        openBanking.inyectar("0901", new MovimientoExterno(refReal, ahora, "debito", 160_000, real, "pago_tdc"));
        assertThat(u.api().post("/api/v1/consolidado/sincronizar", null).status()).isEqualTo(202);
        esperar(() -> assertThat(jdbc.sql("SELECT COUNT(*) FROM consolidacion.movimiento WHERE ref_movimiento_externo IN (:r)")
                .param("r", List.of(refPan, refReal)).query(Long.class).single()).as("ambos se registran").isEqualTo(2));
        long idMovPan = jdbc.sql("SELECT id_movimiento FROM consolidacion.movimiento WHERE ref_movimiento_externo = :r").param("r", refPan)
                .query(Long.class).single();
        long idCuenta = jdbc.sql("SELECT id_cuenta FROM consolidacion.movimiento WHERE id_movimiento = :m").param("m", idMovPan)
                .query(Long.class).single();
        assertThat(jdbc.sql("SELECT descripcion FROM consolidacion.movimiento WHERE ref_movimiento_externo = :r").param("r", refPan)
                .query(String.class).single()).isEqualTo(MARCADOR);
        assertThat(jdbc.sql("SELECT descripcion FROM consolidacion.movimiento WHERE ref_movimiento_externo = :r").param("r", refReal)
                .query(String.class).single()).as("control: la forma real del simulador").isEqualTo(real);
        assertThat(campoDeEventos(EventosConsolidacion.MovimientoRegistrado.class, "idMovimiento", idMovPan, "descripcion")).containsExactly(MARCADOR);
        esperar(() -> assertThat(notificaciones(u.idUsuario())).anySatisfy(m -> assertThat(m).endsWith(": " + MARCADOR))
                .anySatisfy(m -> assertThat(m).endsWith(": " + real)));
        assertThat(digitos(u.api().get("/api/v1/cuentas/" + idCuenta + "/movimientos").cuerpo().toString()))
                .doesNotContain(digitos(PAN_T04_DESCRIPCION));
        exigirLimpio(antes);
    }

    // ------------------------------------------------------------------------------------------ T-05 · A4, A5

    /**
     * T-05 (A4, A5): el motivo y la referencia del proveedor KYC con forma de PAN llegan con el marcador a la fila, a
     * {@code KycResuelto}, a la notificación y a la respuesta. T-05b (RK-2, M-03): el motivo real de sanciones se conserva
     * intacto; la alerta {@code AML-04-LISTAS} la crea el indicador {@code coincideListaSanciones = true}.
     */
    @Test
    void elMotivoYLaReferenciaDelKycNoGuardanNiPublicanUnPan() {
        Antes antes = antes(PAN_T05_MOTIVO_KYC, PAN_T05_REF_KYC);
        UsuarioPrueba u = registrar();
        UsuarioPrueba sancionado = registrar();
        try {
            kyc.motivoForzado = "Documento " + PAN_T05_MOTIVO_KYC + " ilegible";
            kyc.refForzada = PAN_T05_REF_KYC;
            var r = enviarKyc(u);
            assertThat(r.status()).as("kyc: %s", r.cuerpo()).isEqualTo(200);
            assertThat(r.texto("resultado")).isEqualTo("rechazado");
            assertThat(r.texto("motivoRechazo")).isEqualTo(MARCADOR);
            kyc.refForzada = null;
            kyc.motivoForzado = "Coincidencia en listas de sanciones";
            // ronda 3 (H-R2-02, M-03): el indicador decide; un proveedor que reporta sanciones lo hace con true (como el …666 del doble)
            kyc.sancionesForzado = true;
            var r2 = enviarKyc(sancionado);
            assertThat(r2.status()).as("kyc: %s", r2.cuerpo()).isEqualTo(200);
            assertThat(r2.texto("motivoRechazo")).isEqualTo("Coincidencia en listas de sanciones");
        } finally {
            kyc.motivoForzado = null;
            kyc.refForzada = null;
            kyc.sancionesForzado = null;
        }
        assertThat(jdbc.sql("SELECT motivo_rechazo || '|' || ref_proveedor_kyc FROM identidad.verificacion_kyc WHERE id_usuario = :u")
                .param("u", u.idUsuario()).query(String.class).single()).isEqualTo(MARCADOR + "|" + MARCADOR);
        assertThat(campoDeEventos(EventosIdentidad.KycResuelto.class, "idUsuario", u.idUsuario(), "motivo")).containsExactly(MARCADOR);
        esperar(() -> assertThat(notificaciones(u.idUsuario())).anySatisfy(m -> assertThat(m).isEqualTo("Motivo: " + MARCADOR + ". Contacta a soporte.")));
        // T-05b (M-03): la alerta AML por listas la decide el indicador (true); el motivo real no se toca
        esperar(() -> assertThat(jdbc.sql("SELECT COUNT(*) FROM backoffice.alerta_aml WHERE id_usuario = :u AND regla_disparada = 'AML-04-LISTAS'")
                .param("u", sancionado.idUsuario()).query(Long.class).single()).isEqualTo(1));
        assertThat(jdbc.sql("SELECT motivo_rechazo FROM identidad.verificacion_kyc WHERE id_usuario = :u").param("u", sancionado.idUsuario())
                .query(String.class).single()).isEqualTo("Coincidencia en listas de sanciones");
        exigirLimpio(antes);
    }

    // ------------------------------------------------------------------------------------------ T-06 · B1

    /** T-06 (B1): el modelo del dispositivo con forma de PAN, en el registro Y en un inicio de sesión desde un equipo nuevo. */
    @Test
    void elModeloDelDispositivoNoGuardaNiPublicaUnPan() {
        Antes antes = antes(PAN_T06_MODELO);
        String modeloPan = "Pixel " + PAN_T06_MODELO;
        UsuarioPrueba u = registrarConModelo(modeloPan);
        for (String[] equipo : List.of(new String[] {"disp2-" + u.cedula(), modeloPan}, new String[] {"disp3-" + u.cedula(), "Pixel 8"})) {
            var login = cliente().post("/api/v1/auth/login", Map.of("nacionalidadDoc", "V", "cedula", u.cedula(), "pin", u.pin(),
                    "huellaDispositivo", equipo[0], "plataforma", "Android", "modelo", equipo[1]));
            assertThat(login.status()).as("login: %s", login.cuerpo()).isEqualTo(200);
        }
        assertThat(jdbc.sql("SELECT modelo FROM identidad.dispositivo WHERE id_usuario = :u ORDER BY id_dispositivo").param("u", u.idUsuario())
                .query(String.class).list()).containsExactly(MARCADOR, MARCADOR, "Pixel 8");
        assertThat(campoDeEventos(EventosIdentidad.DispositivoRegistrado.class, "idUsuario", u.idUsuario(), "modelo"))
                .containsExactly(MARCADOR, MARCADOR, "Pixel 8");
        esperar(() -> assertThat(notificaciones(u.idUsuario()).stream().filter(m -> m.startsWith("Se inició sesión desde un nuevo dispositivo")))
                .hasSize(2).anySatisfy(m -> assertThat(m).contains("(" + MARCADOR + ")")).anySatisfy(m -> assertThat(m).contains("(Pixel 8)")));
        exigirLimpio(antes);
    }

    // ------------------------------------------------------------------------------------------ T-07 · B2-B5

    /**
     * T-07 (B2-B5): textos del titular que el núcleo reenvía a eventos y a ledgers inmutables: el nombre de la meta (llega a
     * {@code puntos.transaccion_puntos.descripcion}, append-only), el alias de la cuenta, el motivo de revocación del consentimiento
     * (llega a {@code auditoria.evento}) y el propósito del OTP (llega a {@code auditoria.evento}; el marcador queda cortado a 20).
     */
    @Test
    void losTextosDelTitularNoLleganConUnPanALosLedgersNiAlOutbox() {
        Antes antes = antes(PAN_T07_META, PAN_T07_ALIAS, PAN_T07_REVOCACION, PAN_T07_OTP, PAN_T07_NOMBRE);
        // ronda 2 (E-4, X-04) · primer nombre con forma de PAN → fila en claro, sesión, /me y la solicitud al proveedor KYC (un tercero)
        UsuarioPrueba u = registrarCon(PAN_T07_NOMBRE, "Pixel 8");
        assertThat(registroT07.texto("usuario.primerNombre")).as("sesión del registro").isEqualTo(MARCADOR);
        verificarKyc(u);
        vincularBancos(u, "0901", "0902", "C001");
        assertThat(jdbc.sql("SELECT primer_nombre FROM identidad.usuario WHERE id_usuario = :u").param("u", u.idUsuario())
                .query(String.class).single()).isEqualTo(MARCADOR);
        assertThat(u.api().get("/api/v1/me").texto("primerNombre")).isEqualTo(MARCADOR);
        var login = cliente().post("/api/v1/auth/login", Map.of("nacionalidadDoc", "V", "cedula", u.cedula(), "pin", u.pin(),
                "huellaDispositivo", u.huella(), "plataforma", "Android", "modelo", "Pixel 8"));
        assertThat(login.status()).as("login: %s", login.cuerpo()).isEqualTo(200);
        assertThat(login.texto("usuario.primerNombre")).as("sesión del login").isEqualTo(MARCADOR);
        int cedula = u.cedula();
        assertThat(kyc.solicitudes.stream().filter(sk -> sk.cedula() == cedula)).as("lo que recibe el proveedor KYC")
                .singleElement().satisfies(sk -> assertThat(sk.primerNombre()).isEqualTo(MARCADOR));
        // B2 · nombre de la meta → AporteRegistrado → ledger de puntos
        var meta = u.api().post("/api/v1/metas", Map.of("nombre", "Tarjeta " + PAN_T07_META, "categoria", "viaje", "montoObjetivoUsdCts", 30_000,
                "fechaObjetivo", LocalDate.now(VET).plusDays(100).toString(), "frecuenciaCuota", "diaria"));
        assertThat(meta.status()).as("meta: %s", meta.cuerpo()).isEqualTo(201);
        long idMeta = meta.largo("idMeta");
        assertThat(meta.texto("nombre")).isEqualTo(MARCADOR);
        assertThat(u.api().post("/api/v1/metas/" + idMeta + "/aportes", Map.of("montoUsdCts", 300, "origen", "manual")).status()).isEqualTo(201);
        assertThat(jdbc.sql("SELECT nombre FROM cofre.meta_ahorro WHERE id_meta = :m").param("m", idMeta).query(String.class).single()).isEqualTo(MARCADOR);
        assertThat(campoDeEventos(EventosCofre.AporteRegistrado.class, "idMeta", idMeta, "nombreMeta")).containsExactly(MARCADOR);
        long idAporte = jdbc.sql("SELECT id_aporte FROM cofre.aporte WHERE id_meta = :m").param("m", idMeta).query(Long.class).single();
        esperar(() -> assertThat(jdbc.sql("SELECT descripcion FROM puntos.transaccion_puntos WHERE clave_origen = :k").param("k", "aporte:" + idAporte)
                .query(String.class).single()).isEqualTo("Aporte de $3,00 a «" + MARCADOR + "»"));
        // B3 · alias de la cuenta
        long idCuenta = ((Number) u.api().get("/api/v1/pagos-tdc/cuentas-origen").lista().getFirst().get("idCuenta")).longValue();
        assertThat(u.api().patch("/api/v1/cuentas/" + idCuenta, Map.of("alias", "Visa " + PAN_T07_ALIAS)).status()).isEqualTo(204);
        assertThat(jdbc.sql("SELECT alias_usuario FROM consolidacion.cuenta_vinculada WHERE id_cuenta = :c").param("c", idCuenta)
                .query(String.class).single()).isEqualTo(MARCADOR);
        assertThat(u.api().patch("/api/v1/cuentas/" + idCuenta, Map.of("alias", "Mi cuenta nómina")).status()).isEqualTo(204);
        assertThat(jdbc.sql("SELECT alias_usuario FROM consolidacion.cuenta_vinculada WHERE id_cuenta = :c").param("c", idCuenta)
                .query(String.class).single()).as("control").isEqualTo("Mi cuenta nómina");
        // B5 · propósito del OTP → fila, auditoría y OtpEnviado con el MISMO valor (marcador cortado a 20)
        String marcador20 = MARCADOR.substring(0, 20);
        var otp = u.api().post("/api/v1/auth/otp", Map.of("proposito", PAN_T07_OTP));
        assertThat(otp.status()).as("otp: %s", otp.cuerpo()).isBetween(200, 201);
        String idDesafio = otp.texto("idDesafio");
        assertThat(jdbc.sql("SELECT proposito FROM identidad.desafio_otp WHERE id_desafio = CAST(:d AS uuid)").param("d", idDesafio)
                .query(String.class).single()).isEqualTo(marcador20);
        assertThat(jdbc.sql("SELECT detalle ->> 'proposito' FROM auditoria.evento WHERE accion = 'OTP_SOLICITADO' AND id_entidad = :d")
                .param("d", idDesafio).query(String.class).single()).isEqualTo(marcador20);
        assertThat(campoDeEventos(EventosIdentidad.OtpEnviado.class, "idUsuario", u.idUsuario(), "proposito")).contains(marcador20);
        // B4 · motivo de revocación (query param) → fila, auditoría y ConsentimientoRevocado
        long idConsentimiento = u.api().get("/api/v1/consentimientos").lista().stream().filter(c -> "activo".equals(c.get("estatus")))
                .map(c -> ((Number) c.get("idConsentimiento")).longValue()).findFirst().orElseThrow();
        assertThat(u.api().delete("/api/v1/consentimientos/" + idConsentimiento + "?motivo=robo " + PAN_T07_REVOCACION).status()).isEqualTo(204);
        assertThat(jdbc.sql("SELECT motivo_revocacion FROM consolidacion.consentimiento WHERE id_consentimiento = :c").param("c", idConsentimiento)
                .query(String.class).single()).isEqualTo(MARCADOR);
        assertThat(jdbc.sql("SELECT detalle ->> 'motivo' FROM auditoria.evento WHERE accion = 'CONSENTIMIENTO_REVOCADO' AND id_entidad = :c")
                .param("c", String.valueOf(idConsentimiento)).query(String.class).single()).isEqualTo(MARCADOR);
        assertThat(campoDeEventos(EventosConsolidacion.ConsentimientoRevocado.class, "idConsentimiento", idConsentimiento, "motivo"))
                .containsExactly(MARCADOR);
        esperar(() -> assertThat(notificaciones(u.idUsuario())).anySatisfy(m -> assertThat(m).contains("(" + marcador20 + ")")));
        exigirLimpio(antes);
    }

    // ------------------------------------------------------------------------------------------ T-08 · A6-A8 (R-O)

    /**
     * T-08 (A6-A8, residual R-O ampliado, decisión R02-03): las llaves de protocolo con forma de PAN ({@code refCuenta},
     * {@code refMovimiento}, {@code codigoAutorizacion}) se conservan tal cual en SU columna mutable (reemplazarlas rompería la
     * idempotencia y las llamadas al banco y al suiche), y NUNCA llegan al outbox, a {@code auditoria.evento} ni a los casos: por los dos
     * oráculos, la única celda nueva con cada PAN es su columna llave. Limpieza en {@code finally}.
     */
    @Test
    void lasLlavesDeProtocoloConFormaDePanSoloQuedanEnSuColumna() {
        Antes antes = antes(PAN_T08_REF_CUENTA, PAN_T08_REF_MOVIMIENTO, PAN_T08_COD_AUTORIZACION);
        Pagador p = pagador();
        String clave = UUID.randomUUID().toString();
        try {
            openBanking.cuentaExtraForzada = new CuentaExterna(PAN_T08_REF_CUENTA, "6611", "corriente", "VES", "MARIA PEREZ");
            openBanking.inyectar("0901", new MovimientoExterno(PAN_T08_REF_MOVIMIENTO, OffsetDateTime.now(VET), "credito", 120_000,
                    "PAGO NOMINA", "ingreso"));
            assertThat(p.u().api().post("/api/v1/consolidado/sincronizar", null).status()).isEqualTo(202);
            esperar(() -> assertThat(jdbc.sql("SELECT COUNT(*) FROM consolidacion.movimiento WHERE ref_movimiento_externo = :r")
                    .param("r", PAN_T08_REF_MOVIMIENTO).query(Long.class).single()).isEqualTo(1));
            esperar(() -> assertThat(jdbc.sql("SELECT COUNT(*) FROM consolidacion.cuenta_vinculada WHERE ref_cuenta_externa = :r")
                    .param("r", PAN_T08_REF_CUENTA).query(Long.class).single()).isEqualTo(1));
            openBanking.cuentaExtraForzada = null;
            suiche.codigoAutorizacionForzado = PAN_T08_COD_AUTORIZACION;
            long idPago;
            try {
                var pago = p.pagar(1_000_000, clave);
                assertThat(pago.status()).as("pago: %s", pago.cuerpo()).isEqualTo(201);
                assertThat(pago.texto("estado")).as("el flujo no cambia: la captura usó el código crudo de la fila").isEqualTo("CAPTURADO");
                idPago = pago.largo("idPago");
                // ronda 2 (E-5, X-06): la respuesta HTTP lleva el código depurado; la fila lo conserva (R-O)
                assertThat(pago.texto("codigoAutorizacion")).as("POST /pagos-tdc").isEqualTo(MARCADOR);
                assertThat(digitos(String.valueOf(pago.get("mensaje"))) + "|" + digitos(String.valueOf(pago.get("motivoRechazo"))))
                        .doesNotContain(digitos(PAN_T08_COD_AUTORIZACION));
            } finally {
                suiche.codigoAutorizacionForzado = null;
            }
            assertThat(suiche.ops.get(clave).estado()).as("captura completada en el suiche").isEqualTo("capturado");
            assertThat(jdbc.sql("SELECT codigo_autorizacion FROM pagos.pago_tdc WHERE id_pago = :p").param("p", idPago).query(String.class)
                    .single()).as("la fila conserva la llave (R-O)").isEqualTo(PAN_T08_COD_AUTORIZACION);
            var detalle = p.u().api().get("/api/v1/pagos-tdc/" + idPago);
            assertThat(detalle.texto("codigoAutorizacion")).as("GET /pagos-tdc/{id}").isEqualTo(MARCADOR);
            long id = idPago;
            assertThat(p.u().api().get("/api/v1/pagos-tdc").lista()).as("GET /pagos-tdc")
                    .filteredOn(x -> ((Number) x.get("idPago")).longValue() == id).singleElement()
                    .satisfies(x -> assertThat(x.get("codigoAutorizacion")).isEqualTo(MARCADOR));
            assertThat(digitos(p.u().api().get("/api/v1/pagos-tdc").cuerpo().toString()) + digitos(detalle.cuerpo().toString()))
                    .doesNotContain(digitos(PAN_T08_COD_AUTORIZACION));
            long idMov = jdbc.sql("SELECT id_movimiento FROM consolidacion.movimiento WHERE ref_movimiento_externo = :r")
                    .param("r", PAN_T08_REF_MOVIMIENTO).query(Long.class).single();
            esperar(() -> assertThat(eventos(EventosConsolidacion.MovimientoRegistrado.class, "idMovimiento", idMov)).hasSize(1));
            exigirSoloPermitidas(antes, Map.of(
                    PAN_T08_REF_CUENTA, Set.of(new Celda("consolidacion.cuenta_vinculada.ref_cuenta_externa", PAN_T08_REF_CUENTA)),
                    PAN_T08_REF_MOVIMIENTO, Set.of(new Celda("consolidacion.movimiento.ref_movimiento_externo", PAN_T08_REF_MOVIMIENTO)),
                    PAN_T08_COD_AUTORIZACION, Set.of(new Celda("pagos.pago_tdc.codigo_autorizacion", PAN_T08_COD_AUTORIZACION))));
        } finally {
            openBanking.cuentaExtraForzada = null;
            suiche.codigoAutorizacionForzado = null;
            jdbc.sql("UPDATE consolidacion.cuenta_vinculada SET ref_cuenta_externa = 'T08-LIMPIADA-' || id_cuenta WHERE ref_cuenta_externa = :r")
                    .param("r", PAN_T08_REF_CUENTA).update();
            jdbc.sql("UPDATE consolidacion.movimiento SET ref_movimiento_externo = 'T08-LIMPIADA-' || id_movimiento WHERE ref_movimiento_externo = :r")
                    .param("r", PAN_T08_REF_MOVIMIENTO).update();
            jdbc.sql("UPDATE pagos.pago_tdc SET codigo_autorizacion = 'T08-LIMPIO' WHERE codigo_autorizacion = :c")
                    .param("c", PAN_T08_COD_AUTORIZACION).update();
            suiche.ops.computeIfPresent(clave, (k, op) -> new SuicheFalso.Op(op.referencia(), op.monto(), op.estado(), op.refSuiche(),
                    "T08-LIMPIO", op.fecha()));
        }
        exigirLimpio(antes);
    }

    // ------------------------------------------------------------------------------------------ ronda 2 · T-05c · E-2 (X-02)

    /**
     * T-05c (E-2, X-02): UN SOLO resultado del proveedor KYC con el indicador estructurado de sanciones y un motivo que habla de
     * sanciones Y trae forma de PAN. En la misma corrida: el motivo llega con el marcador a la fila, al evento, a la notificación y a la
     * respuesta; el indicador viaja en {@code KycResuelto}; y se crea EXACTAMENTE una alerta {@code AML-04-LISTAS} de nivel alto (en la
     * ronda 1 se perdía: el predicado de texto veía el marcador). Control: indicador {@code false} y un motivo que no habla de
     * sanciones ⇒ ninguna alerta.
     */
    @Test
    void laAlertaAml04DecideConElIndicadorAunqueElMotivoTengaFormaDePan() {
        Antes antes = antes(PAN_T05C_SANCIONES, PAN_T05C_CONTROL);
        UsuarioPrueba sancionado = registrar();
        UsuarioPrueba control = registrar();
        try {
            kyc.motivoForzado = "Coincidencia en listas de sanciones ref " + PAN_T05C_SANCIONES;
            kyc.sancionesForzado = true;
            var r = enviarKyc(sancionado);
            assertThat(r.status()).as("kyc: %s", r.cuerpo()).isEqualTo(200);
            assertThat(r.texto("resultado")).isEqualTo("rechazado");
            assertThat(r.texto("motivoRechazo")).isEqualTo(MARCADOR);
            assertThat(r.get("coincideListaSanciones")).isEqualTo(true);
            kyc.motivoForzado = "Documento " + PAN_T05C_CONTROL + " ilegible";
            kyc.sancionesForzado = false;
            var c = enviarKyc(control);
            assertThat(c.status()).as("kyc: %s", c.cuerpo()).isEqualTo(200);
            assertThat(c.texto("motivoRechazo")).isEqualTo(MARCADOR);
        } finally {
            kyc.motivoForzado = null;
            kyc.sancionesForzado = null;
        }
        assertThat(jdbc.sql("SELECT motivo_rechazo || '|' || coincide_lista_sanciones FROM identidad.verificacion_kyc WHERE id_usuario = :u")
                .param("u", sancionado.idUsuario()).query(String.class).single()).isEqualTo(MARCADOR + "|true");
        assertThat(campoDeEventos(EventosIdentidad.KycResuelto.class, "idUsuario", sancionado.idUsuario(), "motivo")).containsExactly(MARCADOR);
        assertThat(campoDeEventos(EventosIdentidad.KycResuelto.class, "idUsuario", sancionado.idUsuario(), "coincideListaSanciones"))
                .containsExactly("true");
        assertThat(campoDeEventos(EventosIdentidad.KycResuelto.class, "idUsuario", control.idUsuario(), "coincideListaSanciones"))
                .containsExactly("false");
        esperar(() -> assertThat(notificaciones(sancionado.idUsuario())).anySatisfy(m -> assertThat(m).isEqualTo("Motivo: " + MARCADOR + ". Contacta a soporte.")));
        esperar(() -> assertThat(alertasAml04(sancionado.idUsuario())).isEqualTo(1));
        assertThat(jdbc.sql("SELECT nivel_riesgo FROM backoffice.alerta_aml WHERE id_usuario = :u AND regla_disparada = 'AML-04-LISTAS'")
                .param("u", sancionado.idUsuario()).query(String.class).single()).isEqualTo("alto");
        // control: se espera a que TODOS los oyentes del evento terminen antes de afirmar la ausencia
        esperarOyentes(EventosIdentidad.KycResuelto.class, "idUsuario", control.idUsuario());
        assertThat(alertasAml04(control.idUsuario())).as("control: sin sanciones no hay alerta").isZero();
        esperarOyentes(EventosIdentidad.KycResuelto.class, "idUsuario", sancionado.idUsuario());
        assertThat(alertasAml04(sancionado.idUsuario())).as("exactamente una (idempotente por clave_origen)").isEqualTo(1);
        exigirLimpio(antes);
    }

    /**
     * E-2 · compatibilidad con los eventos en vuelo: el JSON de un {@code KycResuelto} serializado ANTES del campo nuevo (sin
     * {@code coincideListaSanciones}) se deserializa con el serializador REAL del outbox sin excepción y con el indicador en
     * {@code null}; publicado, la alerta AML-04 se sigue creando por la vuelta al texto del motivo (como en b36bd99).
     */
    @Test
    void unKycResueltoViejoSinElIndicadorSigueCreandoLaAlertaPorElTexto() {
        UsuarioPrueba u = registrar();
        String viejo = "{\"idUsuario\":" + u.idUsuario() + ",\"aprobado\":false,\"motivo\":\"Coincidencia en lista de sanciones\"}";
        var e = serializadorOutbox.deserialize(viejo, EventosIdentidad.KycResuelto.class);
        assertThat(e.idUsuario()).isEqualTo(u.idUsuario());
        assertThat(e.aprobado()).isFalse();
        assertThat(e.motivo()).isEqualTo("Coincidencia en lista de sanciones");
        assertThat(e.coincideListaSanciones()).as("el evento viejo no trae el indicador").isNull();
        assertThat(alertasAml04(u.idUsuario())).isZero();
        tx.executeWithoutResult(s -> publicador.publishEvent(e));
        esperar(() -> assertThat(alertasAml04(u.idUsuario())).as("vuelta al texto").isEqualTo(1));
    }

    // ------------------------------------------------------------------------------------------ ronda 3 · T-05d, T-05e · AML-04 (M-03)

    /**
     * T-05d (Auditor-Claude H2-02; mata MX5): un KYC APROBADO con coincidencia en listas (indicador {@code true}, sin motivo) crea
     * EXACTAMENTE una {@code AML-04-LISTAS} de nivel alto: el oyente también llama a la regla cuando el resultado es aprobado y el
     * indicador es {@code true}. Control: aprobado con {@code false} ⇒ ninguna alerta (afirmado después de que los oyentes terminan).
     */
    @Test
    void unKycAprobadoConCoincidenciaEnListasCreaLaAlertaAml04() {
        UsuarioPrueba conCoincidencia = registrar();
        UsuarioPrueba control = registrar();
        try {
            kyc.sancionesForzado = true;
            var r = enviarKyc(conCoincidencia);
            assertThat(r.status()).as("kyc: %s", r.cuerpo()).isEqualTo(200);
            assertThat(r.texto("resultado")).isEqualTo("aprobado");
            assertThat(r.get("coincideListaSanciones")).isEqualTo(true);
            kyc.sancionesForzado = false;
            var c = enviarKyc(control);
            assertThat(c.status()).as("kyc: %s", c.cuerpo()).isEqualTo(200);
            assertThat(c.texto("resultado")).isEqualTo("aprobado");
            assertThat(c.get("coincideListaSanciones")).isEqualTo(false);
        } finally {
            kyc.sancionesForzado = null;
        }
        assertThat(campoDeEventos(EventosIdentidad.KycResuelto.class, "idUsuario", conCoincidencia.idUsuario(), "aprobado"))
                .containsExactly("true");
        assertThat(campoDeEventos(EventosIdentidad.KycResuelto.class, "idUsuario", conCoincidencia.idUsuario(), "coincideListaSanciones"))
                .containsExactly("true");
        esperar(() -> assertThat(alertasAml04(conCoincidencia.idUsuario())).isEqualTo(1));
        assertThat(jdbc.sql("SELECT nivel_riesgo FROM backoffice.alerta_aml WHERE id_usuario = :u AND regla_disparada = 'AML-04-LISTAS'")
                .param("u", conCoincidencia.idUsuario()).query(String.class).single()).isEqualTo("alto");
        esperarOyentes(EventosIdentidad.KycResuelto.class, "idUsuario", control.idUsuario());
        assertThat(alertasAml04(control.idUsuario())).as("control: aprobado sin coincidencia ⇒ sin alerta").isZero();
        esperarOyentes(EventosIdentidad.KycResuelto.class, "idUsuario", conCoincidencia.idUsuario());
        assertThat(alertasAml04(conCoincidencia.idUsuario())).as("exactamente una (idempotente por clave_origen)").isEqualTo(1);
    }

    /**
     * T-05e (Codex H-R2-02, decisión M-03): un negativo EXPLÍCITO del proveedor ({@code coincideListaSanciones = false}) decide aunque
     * el motivo mencione sanciones («Sin coincidencia en listas de sanciones»): ninguna alerta AML-04 (antes se creaba una espuria de
     * nivel alto que ocupaba la {@code clave_origen} {@code aml:listas:<id>} de un positivo posterior). El motivo llega intacto (no
     * tiene forma de PAN). T-05c fija {@code true} con el motivo depurado; la compatibilidad, {@code null} con el texto.
     */
    @Test
    void unNegativoExplicitoDelProveedorNoCreaLaAlertaAunqueElMotivoMencioneSanciones() {
        UsuarioPrueba u = registrar();
        try {
            kyc.motivoForzado = "Sin coincidencia en listas de sanciones";
            kyc.sancionesForzado = false;
            var r = enviarKyc(u);
            assertThat(r.status()).as("kyc: %s", r.cuerpo()).isEqualTo(200);
            assertThat(r.texto("resultado")).isEqualTo("rechazado");
            assertThat(r.texto("motivoRechazo")).isEqualTo("Sin coincidencia en listas de sanciones");
            assertThat(r.get("coincideListaSanciones")).isEqualTo(false);
        } finally {
            kyc.motivoForzado = null;
            kyc.sancionesForzado = null;
        }
        assertThat(campoDeEventos(EventosIdentidad.KycResuelto.class, "idUsuario", u.idUsuario(), "coincideListaSanciones"))
                .containsExactly("false");
        // se espera a que TODOS los oyentes del evento (también el de backoffice, que sí se invoca: resultado rechazado) terminen
        esperarOyentes(EventosIdentidad.KycResuelto.class, "idUsuario", u.idUsuario());
        assertThat(alertasAml04(u.idUsuario())).as("el false explícito decide: sin alerta espuria").isZero();
    }

    // ------------------------------------------------------------------------------------------ ronda 2 · T-09, T-09b · E-1 (X-01)

    /**
     * T-09 (E-1, X-01): una meta guardada ANTES de B2 (fila insertada con la forma de HEAD, nombre crudo con forma de PAN) se hidrata
     * depurada: el aporte que la cumple lleva el marcador a {@code AporteRegistrado} y {@code MetaCumplida} (outbox), a los dos asientos
     * del ledger append-only de puntos, a la notificación y a {@code GET /metas/{id}}. El PAN queda SOLO en la fila legada (mutable,
     * residual X-08), que se limpia en {@code finally}.
     */
    @Test
    void unaMetaGuardadaAntesDelCambioNoLlevaSuNombreConFormaDePanAlLedger() {
        Antes antes = antes(PAN_T09_META);
        UsuarioPrueba u = usuarioConBancos();
        String nombreLegado = "Tarjeta " + PAN_T09_META;
        OffsetDateTime ahora = OffsetDateTime.now(VET);
        Long idMeta = null;
        try {
            idMeta = jdbc.sql("""
                    INSERT INTO cofre.meta_ahorro (id_usuario, nombre, categoria, monto_objetivo_usd_cts, fecha_objetivo, frecuencia_cuota,
                        fecha_creacion, estatus, fecha_cierre)
                    VALUES (:u, :n, 'viaje', 300, :fo, 'diaria', :fc, 'activa', NULL) RETURNING id_meta
                    """).param("u", u.idUsuario()).param("n", nombreLegado).param("fo", ahora.toLocalDate().plusDays(100))
                    .param("fc", ahora).query(Long.class).single();
            long id = idMeta;
            var aporte = u.api().post("/api/v1/metas/" + id + "/aportes", Map.of("montoUsdCts", 300, "origen", "manual"));
            assertThat(aporte.status()).as("aporte: %s", aporte.cuerpo()).isEqualTo(201);
            long idAporte = jdbc.sql("SELECT id_aporte FROM cofre.aporte WHERE id_meta = :m").param("m", id).query(Long.class).single();
            assertThat(campoDeEventos(EventosCofre.AporteRegistrado.class, "idMeta", id, "nombreMeta")).containsExactly(MARCADOR);
            assertThat(campoDeEventos(EventosCofre.MetaCumplida.class, "idMeta", id, "nombreMeta")).containsExactly(MARCADOR);
            esperar(() -> assertThat(jdbc.sql("SELECT descripcion FROM puntos.transaccion_puntos WHERE clave_origen = :k")
                    .param("k", "aporte:" + idAporte).query(String.class).single()).isEqualTo("Aporte de $3,00 a «" + MARCADOR + "»"));
            esperar(() -> assertThat(jdbc.sql("SELECT descripcion FROM puntos.transaccion_puntos WHERE clave_origen = :k")
                    .param("k", "meta:" + id + ":cumplida").query(String.class).single()).isEqualTo("¡Meta cumplida! «" + MARCADOR + "»"));
            esperar(() -> assertThat(notificaciones(u.idUsuario())).anySatisfy(m -> assertThat(m).contains("en «" + MARCADOR + "»")));
            assertThat(u.api().get("/api/v1/metas/" + id).texto("nombre")).isEqualTo(MARCADOR);
            assertThat(jdbc.sql("SELECT estatus FROM cofre.meta_ahorro WHERE id_meta = :m").param("m", id).query(String.class).single())
                    .as("el flujo no cambia").isEqualTo("cumplida");
            esperarOyentes(EventosCofre.MetaCumplida.class, "idMeta", id);
            esperarOyentes(EventosCofre.AporteRegistrado.class, "idMeta", id);
            // el PAN solo está en la fila legada (por los dos oráculos)
            exigirSoloPermitidas(antes, Map.of(PAN_T09_META, Set.of(new Celda("cofre.meta_ahorro.nombre", nombreLegado))));
        } finally {
            if (idMeta != null) {
                jdbc.sql("UPDATE cofre.meta_ahorro SET nombre = 'T09-LIMPIA' WHERE id_meta = :m").param("m", idMeta).update();
            }
        }
        exigirLimpio(antes);
    }

    /**
     * T-09b (E-1.2, X-01): un {@code AporteRegistrado} serializado ANTES del despliegue con el nombre crudo (evento en vuelo del outbox,
     * {@code republish-outstanding-events-on-restart}) se publica tal cual: la guarda de {@code TransaccionPuntos.transferencia} deja el
     * marcador en el asiento ({@code PuntosAcreditados}, que lleva la descripción del asiento, no tiene oyentes y no llega al outbox: lo
     * fija {@code ServicioPuntosDescripcionDepuradaTest}). El PAN solo queda en el propio evento simulado, que se limpia en
     * {@code finally} una vez completado.
     */
    @Test
    void unAporteEnVueloConElNombreCrudoNoLlegaAlLedgerDePuntos() {
        Antes antes = antes(PAN_T09B_EVENTO);
        UsuarioPrueba u = registrar();
        long idAporteFicticio = 9_000_000_000L + ThreadLocalRandom.current().nextLong(1_000_000_000L);
        String nombreCrudo = "Tarjeta " + PAN_T09B_EVENTO;
        try {
            var enVuelo = new EventosCofre.AporteRegistrado(u.idUsuario(), 0, idAporteFicticio, nombreCrudo, 300, "manual", 30, 0, 100);
            tx.executeWithoutResult(s -> publicador.publishEvent(enVuelo));
            esperar(() -> assertThat(jdbc.sql("SELECT descripcion FROM puntos.transaccion_puntos WHERE clave_origen = :k")
                    .param("k", "aporte:" + idAporteFicticio).query(String.class).single()).isEqualTo(MARCADOR));
            esperarOyentes(EventosCofre.AporteRegistrado.class, "idAporte", idAporteFicticio);
            // PuntosAcreditados no tiene oyentes: no se persiste en el outbox (su descripción, la del asiento, la fija
            // ServicioPuntosDescripcionDepuradaTest sin BD)
            assertThat(eventos(EventosPuntos.PuntosAcreditados.class, "idUsuario", u.idUsuario())).as("PuntosAcreditados fuera del outbox").isEmpty();
            // permitido: SOLO el propio evento simulado (en vuelo) en el outbox
            Set<Celda> evento = Set.copyOf(nuevos(celdasConDigitos(PAN_T09B_EVENTO), antes.celdas().get(PAN_T09B_EVENTO)));
            assertThat(evento).as("el PAN solo está en el evento simulado").isNotEmpty()
                    .allSatisfy(c -> assertThat(c.columna()).isEqualTo(SinPanIntegracionTest.COLUMNA_OUTBOX))
                    .allSatisfy(c -> assertThat(c.valor()).contains(nombreCrudo).contains("\"idAporte\":" + idAporteFicticio));
            exigirSoloPermitidas(antes, Map.of(PAN_T09B_EVENTO, evento));
        } finally {
            jdbc.sql("""
                    UPDATE public.event_publication SET serialized_event = replace(serialized_event, :n, 'T09B-LIMPIO')
                     WHERE event_type = :t AND serialized_event LIKE :p
                    """).param("n", nombreCrudo).param("t", EventosCofre.AporteRegistrado.class.getName())
                    .param("p", "%" + nombreCrudo + "%").update();
        }
        exigirLimpio(antes);
    }

    // ------------------------------------------------------------------------------------------ ronda 2 · T-10 · E-3 (X-03)

    /**
     * T-10 (E-3.1, X-03): la consulta al suiche devuelve un estado desconocido con forma de PAN. El pago queda {@code EN_VERIFICACION}
     * (sin cambio de comportamiento) y ni la salida (el WARN de {@code ProcesadorPago}) ni {@code pagos.mensaje_suiche} llevan los dígitos
     * del PAN. Ronda 3 (RK-R2-1; H2-03, H-R2-03): {@code mensaje_suiche.codigo_respuesta} (append-only) guarda el marcador acotado a
     * su columna ({@code [omitido: }), no los 10 primeros dígitos del PAN.
     */
    @Test
    void unEstadoDesconocidoDelSuicheNoLlegaAlLogNiAlMensaje(CapturedOutput salida) {
        Antes antes = antes(PAN_T10_ESTADO);
        Pagador p = pagador();
        long idPago;
        try {
            suiche.estadoConsultaForzado = PAN_T10_ESTADO;
            var pago = p.pagar(1_000_013, UUID.randomUUID().toString());   // escenario 13: la respuesta se pierde y se consulta
            assertThat(pago.status()).as("pago: %s", pago.cuerpo()).isEqualTo(201);
            idPago = pago.largo("idPago");
            assertThat(pago.texto("estado")).as("sigue en verificación").isEqualTo("EN_VERIFICACION");
        } finally {
            suiche.estadoConsultaForzado = null;
        }
        salidaSinDigitos(salida, PAN_T10_ESTADO);
        assertThat(salida.getAll()).as("el WARN existe").contains("Estado desconocido del suiche para el pago " + idPago + ": " + MARCADOR.substring(0, 20));
        assertThat(jdbc.sql("SELECT codigo_respuesta FROM pagos.mensaje_suiche WHERE id_pago = :p AND tipo = 'consulta'").param("p", idPago)
                .query(String.class).list()).isNotEmpty().allSatisfy(c -> {
                    assertThat(c).hasSizeLessThanOrEqualTo(10);
                    assertThat(digitos(c)).doesNotContain(digitos(PAN_T10_ESTADO));
                    assertThat(c).as("ronda 3: el marcador, no el prefijo del PAN").isEqualTo(MARCADOR.substring(0, 10));
                });
        exigirLimpio(antes);
    }

    // ------------------------------------------------------------------------------------------ ronda 3 · T-11 · H-R2-01 (H2-01, SONDA-RK5)

    /**
     * T-11 (Codex H-R2-01 / Auditor-Claude H2-01; SONDA-RK5 convertida en prueba): el suiche devuelve la MISMA referencia con forma de
     * PAN para tres operaciones. La primera queda {@code CAPTURADO} con ella (R-O). Al resolver los pendientes como lo hace el worker
     * ({@code PagosApi.resolverEnVerificacion}), las otras dos chocan con el {@code UNIQUE} de {@code pagos.pago_tdc.referencia_suiche}
     * por las DOS ramas del verificador: la consulta de un pago {@code EN_VERIFICACION} ({@code ServicioConciliacion:259}) y la captura
     * de un autorizado huérfano ({@code :269}). El flujo no cambia (siguen donde estaban; el worker reintentará); los dos WARN conservan
     * la correlación (id del pago y clase del error); y NINGUNA línea de la salida lleva los dígitos del PAN: ni los logs de la
     * aplicación ni el log del SERVIDOR PostgreSQL, que el binario embebido reenvía (sin {@code log_error_verbosity=terse}, su
     * {@code DETAIL} cita {@code Key (referencia_suiche)=(…)}). En Windows, antes de afirmar la ausencia se espera a que la salida del
     * servidor llegue (sus dos {@code STATEMENT}, que siguen al {@code DETAIL}); en las dos plataformas se exige
     * {@code SHOW log_error_verbosity = terse}. Control: {@code mensaje_suiche} guarda el estado conocido y el
     * desconocido sin forma de PAN tal cual (acotado a 10).
     */
    @Test
    void elVerificadorNoLlevaAlLogElDetailDeLaBdConLaReferenciaDelSuiche(CapturedOutput salida) {
        Antes antes = antes(PAN_T11_REF_REPETIDA);
        Pagador p = pagador();
        String clave1 = UUID.randomUUID().toString();
        String clave2 = UUID.randomUUID().toString();
        String clave3 = UUID.randomUUID().toString();
        Long idCapturado = null;
        try {
            long id2;
            long id3;
            suiche.refSuicheForzada = PAN_T11_REF_REPETIDA;
            try {
                var pago1 = p.pagar(100_000, clave1);
                assertThat(pago1.status()).as("pago: %s", pago1.cuerpo()).isEqualTo(201);
                assertThat(pago1.texto("estado")).isEqualTo("CAPTURADO");
                idCapturado = pago1.largo("idPago");
                suiche.estadoConsultaForzado = "t11-desconocido";   // escenario 13 + estado desconocido ⇒ EN_VERIFICACION
                var pago2 = p.pagar(100_013, clave2);
                var pago3 = p.pagar(200_013, clave3);
                assertThat(pago2.status()).as("pago: %s", pago2.cuerpo()).isEqualTo(201);
                assertThat(pago3.status()).as("pago: %s", pago3.cuerpo()).isEqualTo(201);
                assertThat(pago2.texto("estado")).isEqualTo("EN_VERIFICACION");
                assertThat(pago3.texto("estado")).isEqualTo("EN_VERIFICACION");
                id2 = pago2.largo("idPago");
                id3 = pago3.largo("idPago");
            } finally {
                suiche.refSuicheForzada = null;
                suiche.estadoConsultaForzado = null;
            }
            assertThat(suiche.ops.get(clave2).refSuiche()).isEqualTo(PAN_T11_REF_REPETIDA);
            assertThat(suiche.ops.get(clave3).refSuiche()).isEqualTo(PAN_T11_REF_REPETIDA);
            // pago 3: autorizado huérfano (caída del núcleo entre la autorización y la captura), creado hace más de 2 minutos
            assertThat(jdbc.sql("""
                    UPDATE pagos.pago_tdc SET estado_actual = 'AUTORIZADO', codigo_autorizacion = 'AUT-T11',
                        fecha_hora_creacion = fecha_hora_creacion - INTERVAL '10 minutes'
                     WHERE id_pago = :p AND estado_actual = 'EN_VERIFICACION'
                    """).param("p", id3).update()).isEqualTo(1);

            pagosApi.resolverEnVerificacion();

            // (a) el flujo no cambia: el choque deja cada pago donde estaba, sin la referencia
            assertThat(jdbc.sql("SELECT estado_actual || '|' || COALESCE(referencia_suiche, '-') FROM pagos.pago_tdc WHERE id_pago = :p")
                    .param("p", id2).query(String.class).single()).isEqualTo("EN_VERIFICACION|-");
            assertThat(jdbc.sql("SELECT estado_actual || '|' || COALESCE(referencia_suiche, '-') FROM pagos.pago_tdc WHERE id_pago = :p")
                    .param("p", id3).query(String.class).single()).isEqualTo("AUTORIZADO|-");
            assertThat(suiche.ops.get(clave3).estado()).as("la captura llegó al suiche (se reintentará, idempotente)").isEqualTo("capturado");
            // (b) En Windows el binario embebido reenvía el log del SERVIDOR al de la aplicación: se espera a que lleguen sus dos STATEMENT
            // (con $1, no con valores), que siguen al DETAIL, para que una fuga no pueda llegar después de afirmar. En Linux pg_ctl deja
            // el log del servidor fuera de la salida (verificado en el contenedor de CI); ahí lo fija el SHOW de abajo.
            if (System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT).contains("win")) {
                esperar(() -> assertThat(salida.getAll().split(java.util.regex.Pattern.quote("UPDATE pagos.pago_tdc SET estado_actual = $1"), -1)
                        .length - 1).as("las dos sentencias fallidas en el log del servidor").isGreaterThanOrEqualTo(2));
            }
            salidaSinDigitos(salida, PAN_T11_REF_REPETIDA);
            assertThat(jdbc.sql("SHOW log_error_verbosity").query(String.class).single()).as("el servidor omite el DETAIL en su log")
                    .isEqualTo("terse");
            // (c) los dos WARN existen y conservan la correlación, con la clase del error y no su mensaje
            assertThat(salida.getAll()).contains("No se pudo verificar el pago " + id2 + ": DuplicateKeyException")
                    .contains("No se pudo capturar el pago " + id3 + ": DuplicateKeyException");
            // (d) control de mensaje_suiche: el estado desconocido sin forma de PAN y el conocido quedan tal cual (acotados a 10)
            assertThat(jdbc.sql("SELECT codigo_respuesta FROM pagos.mensaje_suiche WHERE id_pago = :p AND tipo = 'consulta' ORDER BY numero_intento")
                    .param("p", id2).query(String.class).list()).containsExactly("t11-descon", "autorizado");
            // (e) el PAN solo está en la fila mutable del pago capturado (R-O), por los dos oráculos
            exigirSoloPermitidas(antes, Map.of(PAN_T11_REF_REPETIDA,
                    Set.of(new Celda("pagos.pago_tdc.referencia_suiche", PAN_T11_REF_REPETIDA))));
        } finally {
            // limpieza (RK-4): la fila del pago capturado, por id y por valor; en el suiche falso, la operación capturada se alinea con
            // ella (el archivo de hoy es de OE4) y las dos que chocaron se retiran (no están liquidadas en el núcleo)
            if (idCapturado != null) {
                jdbc.sql("UPDATE pagos.pago_tdc SET referencia_suiche = 'S7B-LIMPIADA-T11' WHERE id_pago = :p").param("p", idCapturado).update();
            }
            jdbc.sql("UPDATE pagos.pago_tdc SET referencia_suiche = 'S7B-LIMPIADA-T11' WHERE referencia_suiche = :r")
                    .param("r", PAN_T11_REF_REPETIDA).update();
            suiche.ops.computeIfPresent(clave1, (k, op) -> new SuicheFalso.Op(op.referencia(), op.monto(), op.estado(), "S7B-LIMPIADA-T11",
                    op.codAut(), op.fecha()));
            suiche.ops.remove(clave2);
            suiche.ops.remove(clave3);
        }
        exigirLimpio(antes);
    }

    // ------------------------------------------------------------------------------------------ ronda 3 · T-12 · M-04 (RK-R2-2)

    /**
     * T-12 (decisión M-04; Codex H-R2-04 / Auditor-Claude H2-04, RK-R2-2): fija el comportamiento DOCUMENTADO del registro con un nombre
     * largo ({@code docs/contrato-api.md} §1.1), sin cambiarlo: 60 caracteres se aceptan tal cual; 61 responden {@code 201} y el nombre
     * queda recortado a 60 en la fila, en la sesión, en {@code GET /me} y en la solicitud al proveedor KYC. La alternativa
     * {@code 400 VALIDACION} queda PENDIENTE DE USUARIO.
     */
    @Test
    void unNombreDeMasDe60CaracteresSeRegistraRecortadoA60() {
        String sesenta = "María" + "a".repeat(55);
        assertThat(sesenta).hasSize(60);
        UsuarioPrueba exacto = registrarCon(sesenta, "Pixel 8");   // registrarCon exige 201
        assertThat(registroT07.texto("usuario.primerNombre")).as("sesión del registro · 60").isEqualTo(sesenta);
        UsuarioPrueba largo = registrarCon(sesenta + "z", "Pixel 8");
        assertThat(registroT07.texto("usuario.primerNombre")).as("sesión del registro · 61").isEqualTo(sesenta);
        for (UsuarioPrueba u : List.of(exacto, largo)) {
            assertThat(jdbc.sql("SELECT primer_nombre FROM identidad.usuario WHERE id_usuario = :u").param("u", u.idUsuario())
                    .query(String.class).single()).isEqualTo(sesenta);
            assertThat(u.api().get("/api/v1/me").texto("primerNombre")).isEqualTo(sesenta);
            verificarKyc(u);
            int cedula = u.cedula();
            assertThat(kyc.solicitudes.stream().filter(sk -> sk.cedula() == cedula)).as("lo que recibe el proveedor KYC")
                    .singleElement().satisfies(sk -> assertThat(sk.primerNombre()).isEqualTo(sesenta));
        }
    }
}
