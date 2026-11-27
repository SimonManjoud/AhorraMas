package ve.impulsatech.ahorramas.pagos.adaptador.salida.externos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.ExpectedCount.manyTimes;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import ve.impulsatech.ahorramas.pagos.dominio.DetectorPan;
import ve.impulsatech.ahorramas.soporte.ClienteApi;
import ve.impulsatech.ahorramas.soporte.PruebaIntegracion;

/**
 * Conciliación ronda 5 · E-10 (C-11 residual, Codex H-03): el {@link SuicheHttp} REAL (contra un {@code MockRestServiceServer})
 * dentro del servicio real y PostgreSQL. Un archivo con hash válido cuya {@code fechaLiquidacion} llega como arreglo JSON
 * ({@code [2025,6,26]}) o cuyo {@code nombreArchivo} llega como número no es "el archivo del día": 502, sin fila, sin resultados y
 * sin reverso. El archivo está armado para que, si se aceptara, tuviera efecto de dinero (+1 Bs en el pago ⇒ reverso).
 */
class SuicheHttpConciliacionIntegracionTest extends PruebaIntegracion {

    static final String BASE = "http://suiche.prueba";
    static final String PAN = "4111111111111111";
    /** UUID v4 de la evidencia de R6-01 que el {@code DetectorPan} marca como PAN (U-31). */
    static final String UUID_MARCADO_R6_01 = "18464838-9567-4476-8306-146552757196";

    record Pago(long idPago, String clave, String referenciaSuiche, long monto) {
    }

    private Pago pagoCapturado(long monto) {
        UsuarioPrueba u = usuarioConBancos();
        long idTarjeta = ((Number) u.api().get("/api/v1/tarjetas").lista().getFirst().get("idTarjeta")).longValue();
        u.api().post("/api/v1/tarjetas/" + idTarjeta + "/beneficiario", null);
        long idCuenta = ((Number) u.api().get("/api/v1/pagos-tdc/cuentas-origen").lista().getFirst().get("idCuenta")).longValue();
        u.api().conStepUp(stepUp(u, true));
        String clave = UUID.randomUUID().toString();
        var r = u.api().conCabecera("Idempotency-Key", clave).post("/api/v1/pagos-tdc", Map.of("idTarjeta", idTarjeta, "idCuentaOrigen", idCuenta,
                "montoCts", monto, "beneficiarioConfirmado", true));
        assertThat(r.status()).as("pago: %s", r.cuerpo()).isEqualTo(201);
        return new Pago(r.largo("idPago"), clave, r.texto("referenciaSuiche"), monto);
    }

    private ClienteApi conciliador() {
        ClienteApi op = cliente();
        var login = op.post("/api/v1/backoffice/auth/login", Map.of("correoCorporativo", "conciliacion@ahorramas.test", "clave", "demo"));
        assertThat(login.status()).isEqualTo(200);
        return op.conToken(login.texto("accessToken"));
    }

    /** Cuerpo del suiche con la fecha y el nombre ya escritos como JSON, y el hash CORRECTO de sus registros (canonicalización propia). */
    static String cuerpo(String fechaJson, String nombreJson, Pago p, long montoEnArchivo) {
        return cuerpo(fechaJson, nombreJson, p, montoEnArchivo, p.referenciaSuiche());
    }

    static String cuerpo(String fechaJson, String nombreJson, Pago p, long montoEnArchivo, String referenciaSuiche) {
        return cuerpo(fechaJson, nombreJson, montoEnArchivo, p.clave(), referenciaSuiche);
    }

    /** U-31: el mismo cuerpo con la {@code referencia} del registro elegida por la prueba. */
    static String cuerpo(String fechaJson, String nombreJson, long montoEnArchivo, String referencia, String referenciaSuiche) {
        String canon = "{\"estado\":\"capturado\",\"fechaHoraOperacion\":\"2025-06-26T10:00:00-04:00\",\"linea\":1,\"montoCts\":" + montoEnArchivo
                + ",\"referencia\":\"" + referencia + "\",\"referenciaSuiche\":\"" + referenciaSuiche + "\"}";
        String hash = SuicheHttpLiquidacionTest.sha256("[" + canon + "]");
        return "{ \"fechaLiquidacion\": " + fechaJson + ", \"nombreArchivo\": " + nombreJson + ", \"hashArchivo\": \"" + hash + "\","
                + " \"totalRegistros\": 1, \"montoTotalCts\": " + montoEnArchivo + ", \"registros\": [" + canon + "] }";
    }

    private String estado(long idPago) {
        return jdbc.sql("SELECT estado_actual FROM pagos.pago_tdc WHERE id_pago = :p").param("p", idPago).query(String.class).single();
    }

    private void conAdaptadorReal(LocalDate dia, String cuerpo) {
        RestClient.Builder builder = RestClient.builder().baseUrl(BASE);
        MockRestServiceServer servidor = MockRestServiceServer.bindTo(builder).build();
        servidor.expect(manyTimes(), requestTo(BASE + "/suiche/liquidaciones/" + dia)).andRespond(withSuccess(cuerpo, MediaType.APPLICATION_JSON));
        suiche.liquidacionReal = new SuicheHttp(builder.build(), json);
    }

    @Test
    void unaFechaEnArregloOUnNombreNumericoConHashValidoEs502SinArchivoNiReverso() {
        Pago p = pagoCapturado(3_333_300);
        ClienteApi op = conciliador();
        Map<LocalDate, String> casos = Map.of(
                LocalDate.of(2025, 6, 26), cuerpo("[2025,6,26]", "\"LIQ_S7B_20250626.json\"", p, p.monto() + 100),
                LocalDate.of(2025, 6, 27), cuerpo("\"2025-06-27\"", "20250627", p, p.monto() + 100),
                // ronda 6 (final U-28): E-14 fecha con signo y año expandido (Codex H-03, último caso) y E-15 referencia con forma de PAN (AC R5-01)
                LocalDate.of(2025, 6, 29), cuerpo("\"+02025-06-29\"", "\"LIQ_S7B_20250629.json\"", p, p.monto() + 100),
                LocalDate.of(2025, 6, 30), cuerpo("\"2025-06-30\"", "\"LIQ_S7B_20250630.json\"", p, p.monto() + 100, PAN));
        try {
            for (var caso : casos.entrySet()) {
                LocalDate dia = caso.getKey();
                conAdaptadorReal(dia, caso.getValue());
                var c = op.post("/api/v1/backoffice/conciliaciones", Map.of("fecha", dia.toString()));
                // primero el efecto de dinero (lo que observó la sonda de Codex): ni reverso ni transición
                assertThat(suiche.reversosPorReferencia.get(p.clave())).as("%s: cero reversos (respuesta %s)", dia, c.cuerpo()).isNull();
                assertThat(estado(p.idPago())).isEqualTo("CAPTURADO");
                assertThat(c.status()).as("%s: %s", dia, c.cuerpo()).isEqualTo(502);
                assertThat(c.texto("codigo")).isEqualTo("SERVICIO_EXTERNO");
                assertThat(jdbc.sql("SELECT COUNT(*) FROM pagos.archivo_liquidacion WHERE fecha_liquidacion = :v").param("v", dia).query(Long.class)
                        .single()).as("sin fila").isZero();
            }
            // E-15: el PAN de la referencia no llegó a ningún destino (registro, caso del backoffice, outbox)
            for (String sql : List.of("SELECT COALESCE(referencia_suiche, '') FROM pagos.registro_liquidacion",
                    "SELECT COALESCE(descripcion, '') || ' ' || COALESCE(clave_origen, '') FROM backoffice.caso_soporte",
                    "SELECT serialized_event FROM public.event_publication")) {
                assertThat(jdbc.sql(sql).query(String.class).list()).as(sql).noneMatch(t -> t.replaceAll("[^0-9]", "").contains(PAN));
            }
            // control: un archivo con fecha yyyy-MM-dd, nombre de texto y el monto exacto pasa el adaptador real y SÍ concilia
            LocalDate control = LocalDate.of(2025, 6, 28);
            conAdaptadorReal(control, cuerpo("\"2025-06-28\"", "\"LIQ_S7B_20250628.json\"", p, p.monto()));
            var ok = op.post("/api/v1/backoffice/conciliaciones", Map.of("fecha", control.toString()));
            assertThat(ok.status()).as("control: %s", ok.cuerpo()).isEqualTo(200);
            assertThat(ok.texto("estatus")).isEqualTo("procesado");
            assertThat(estado(p.idPago())).isEqualTo("CONCILIADO");
        } finally {
            suiche.liquidacionReal = null;
        }
    }

    /**
     * U-31 (Codex H-06, AC R6-01) con el adaptador REAL, el servicio y PostgreSQL. (1) Una {@code referencia} que no es un UUID
     * canónico (forma de PAN, la clave en mayúsculas, una clave opaca) en un archivo íntegro ⇒ 502, sin fila, sin reverso y el pago
     * sigue CAPTURADO. (2) Un UUID canónico que el {@code DetectorPan} marca como PAN (el de la evidencia de R6-01) ya NO bloquea el
     * día: el archivo se registra y el pago queda CONCILIADO. El pago se empareja por {@code referenciaSuiche}; la {@code referencia}
     * del archivo es la que se prueba. Al final se limpia esa referencia de la fila (mutable) para no contaminar el barrido de
     * {@code SinPanIntegracionTest}, cuyo oráculo propio también la marcaría.
     */
    @Test
    void laReferenciaSeValidaComoUuidYUnUuidQueElDetectorMarcabaYaNoBloqueaElDia() {
        Pago p = pagoCapturado(3_333_400);
        ClienteApi op = conciliador();
        Map<LocalDate, String> malas = Map.of(
                LocalDate.of(2025, 8, 1), cuerpo("\"2025-08-01\"", "\"LIQ_S7B_20250801.json\"", p.monto(), "4111 1111 1111 1111", p.referenciaSuiche()),
                LocalDate.of(2025, 8, 2), cuerpo("\"2025-08-02\"", "\"LIQ_S7B_20250802.json\"", p.monto(), "3F2A9C1E-7B4D-4E8A-9C6F-0D1E2F3A4B5C",
                        p.referenciaSuiche()),
                LocalDate.of(2025, 8, 3), cuerpo("\"2025-08-03\"", "\"LIQ_S7B_20250803.json\"", p.monto(), "clave-opaca-123", p.referenciaSuiche()));
        try {
            for (var caso : malas.entrySet()) {
                LocalDate dia = caso.getKey();
                conAdaptadorReal(dia, caso.getValue());
                var c = op.post("/api/v1/backoffice/conciliaciones", Map.of("fecha", dia.toString()));
                assertThat(c.status()).as("%s: %s", dia, c.cuerpo()).isEqualTo(502);
                assertThat(c.texto("codigo")).isEqualTo("SERVICIO_EXTERNO");
                assertThat(suiche.reversosPorReferencia.get(p.clave())).as("%s: cero reversos", dia).isNull();
                assertThat(estado(p.idPago())).isEqualTo("CAPTURADO");
                assertThat(jdbc.sql("SELECT COUNT(*) FROM pagos.archivo_liquidacion WHERE fecha_liquidacion = :v").param("v", dia).query(Long.class)
                        .single()).as("sin fila").isZero();
            }
            assertThat(DetectorPan.contienePan(UUID_MARCADO_R6_01)).as("precondición: falso positivo del detector").isTrue();
            LocalDate dia = LocalDate.of(2025, 8, 4);
            conAdaptadorReal(dia, cuerpo("\"2025-08-04\"", "\"LIQ_S7B_20250804.json\"", p.monto(), UUID_MARCADO_R6_01, p.referenciaSuiche()));
            var ok = op.post("/api/v1/backoffice/conciliaciones", Map.of("fecha", dia.toString()));
            assertThat(ok.status()).as("ya no es 502: %s", ok.cuerpo()).isEqualTo(200);
            assertThat(ok.texto("estatus")).isEqualTo("procesado");
            assertThat(estado(p.idPago())).isEqualTo("CONCILIADO");
            assertThat(suiche.reversosPorReferencia.get(p.clave())).isNull();
            assertThat(jdbc.sql("SELECT COUNT(*) FROM pagos.registro_liquidacion WHERE referencia = :r").param("r", UUID_MARCADO_R6_01)
                    .query(Long.class).single()).as("la referencia legítima se registró tal cual").isEqualTo(1);
        } finally {
            suiche.liquidacionReal = null;
            jdbc.sql("UPDATE pagos.registro_liquidacion SET referencia = NULL WHERE referencia = :r").param("r", UUID_MARCADO_R6_01).update();
        }
    }
}
