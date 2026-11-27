package ve.impulsatech.ahorramas;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import ve.impulsatech.ahorramas.pagos.dominio.PagoTdc;
import ve.impulsatech.ahorramas.soporte.ClienteApi.Respuesta;
import ve.impulsatech.ahorramas.soporte.PruebaIntegracion;

/** M3 · F2: pago de TDC con autorización, captura, reverso, idempotencia, step-up y límites. */
class PagosTdcIntegracionTest extends PruebaIntegracion {

    record Contexto(UsuarioPrueba u, long idTarjeta, long idCuenta) {
    }

    private Contexto preparar() {
        UsuarioPrueba u = usuarioConBancos();
        var tarjetas = u.api().get("/api/v1/tarjetas").lista();
        assertThat(tarjetas).hasSize(1);
        assertThat(tarjetas.getFirst().get("ultimos4")).isEqualTo("7781");
        assertThat(tarjetas.getFirst().get("estadoCuenta")).isNotNull();
        long idTarjeta = ((Number) tarjetas.getFirst().get("idTarjeta")).longValue();
        var benef = u.api().post("/api/v1/tarjetas/" + idTarjeta + "/beneficiario", null);
        assertThat(benef.texto("titular")).isEqualTo("MARIA PEREZ");
        long idCuenta = ((Number) u.api().get("/api/v1/pagos-tdc/cuentas-origen").lista().getFirst().get("idCuenta")).longValue();
        u.api().conStepUp(stepUp(u, true));
        return new Contexto(u, idTarjeta, idCuenta);
    }

    private Respuesta pagar(Contexto c, long monto, String clave) {
        return c.u().api().conCabecera("Idempotency-Key", clave)
                .post("/api/v1/pagos-tdc", Map.of("idTarjeta", c.idTarjeta(), "idCuentaOrigen", c.idCuenta(), "montoCts", monto,
                        "beneficiarioConfirmado", true));
    }

    @Test
    void caminoFelizIdempotenteYPuntual() {
        Contexto c = preparar();
        var cot = c.u().api().get("/api/v1/pagos-tdc/cotizacion?montoCts=1500000");
        assertThat(cot.largo("comisionCts")).isEqualTo(5_000);

        String clave = UUID.randomUUID().toString();
        var r1 = pagar(c, 1_500_000, clave);
        assertThat(r1.status()).as("pago: %s", r1.cuerpo()).isEqualTo(201);
        assertThat(r1.texto("estado")).isEqualTo("CAPTURADO");
        assertThat(r1.get("esPuntual")).isEqualTo(true);
        assertThat((List<?>) r1.get("historial")).hasSize(3);   // PENDIENTE → AUTORIZADO → CAPTURADO

        var r2 = pagar(c, 1_500_000, clave);                    // el usuario tocó dos veces / reintento de red
        assertThat(r2.status()).isEqualTo(200);
        assertThat(r2.largo("idPago")).isEqualTo(r1.largo("idPago"));
        long pagos = jdbc.sql("SELECT COUNT(*) FROM pagos.pago_tdc WHERE clave_idempotencia = :k").param("k", clave).query(Long.class).single();
        assertThat(pagos).isEqualTo(1);
        assertThat(suiche.capturasPorReferencia.get(clave).get()).isEqualTo(1);   // cero cobros dobles

        // R-18: pago puntual → puntos financiados por el banco aliado
        esperar(() -> assertThat(c.u().api().get("/api/v1/puntos/movimientos").lista())
                .anyMatch(m -> "pago_puntual".equals(m.get("concepto")) && ((Number) m.get("puntos")).longValue() == 200));
    }

    @Test
    void exigeIdempotencyKeyYStepUpConOtp() {
        Contexto c = preparar();
        var sinClave = c.u().api().conCabecera("Idempotency-Key", null).post("/api/v1/pagos-tdc",
                Map.of("idTarjeta", c.idTarjeta(), "idCuentaOrigen", c.idCuenta(), "montoCts", 1000, "beneficiarioConfirmado", true));
        assertThat(sinClave.texto("codigo")).isEqualTo("IDEMPOTENCY_KEY_REQUERIDA");

        c.u().api().conStepUp(stepUp(c.u(), false));   // solo PIN: insuficiente para pagos
        var soloPin = pagar(c, 1000, UUID.randomUUID().toString());
        assertThat(soloPin.status()).isEqualTo(401);
        assertThat(soloPin.texto("detalles.nivelRequerido")).isEqualTo("pin_otp");

        c.u().api().conStepUp(stepUp(c.u(), true));
        var sinBenef = c.u().api().conCabecera("Idempotency-Key", UUID.randomUUID().toString()).post("/api/v1/pagos-tdc",
                Map.of("idTarjeta", c.idTarjeta(), "idCuentaOrigen", c.idCuenta(), "montoCts", 1000, "beneficiarioConfirmado", false));
        assertThat(sinBenef.texto("codigo")).isEqualTo("R-16");
    }

    /**
     * U-31 (Codex H-06): la Idempotency-Key debe ser un UUID canónico. Una clave opaca (con forma de PAN incluida), en mayúsculas o
     * con envoltorio ⇒ 400 {@code IDEMPOTENCY_KEY_INVALIDA} sin crear pago, sin historial, sin auditoría, sin mensaje ni operación
     * en el suiche y sin devolver el valor. Control: el mismo pedido con un UUID canónico se crea (201) y su reintento no duplica (200).
     */
    @Test
    void unaIdempotencyKeyQueNoEsUnUuidCanonicoEs400SinCrearNada() {
        Contexto c = preparar();
        String uuid = UUID.randomUUID().toString();
        List<String> invalidas = List.of("4111111111111111", "4111 1111 1111 1111", "clave-123", "3F2A9C1E-7B4D-4E8A-9C6F-0D1E2F3A4B5C",
                "{" + uuid + "}", uuid.replace("-", ""), uuid + "0");
        for (String mala : invalidas) {
            var r = pagar(c, 1_500_000, mala);
            assertThat(r.status()).as("[%s] %s", mala, r.cuerpo()).isEqualTo(400);
            assertThat(r.texto("codigo")).isEqualTo("IDEMPOTENCY_KEY_INVALIDA");
            assertThat(String.valueOf(r.cuerpo())).doesNotContain(mala).doesNotContain("4111");
        }
        long idUsuario = c.u().idUsuario();
        assertThat(jdbc.sql("SELECT COUNT(*) FROM pagos.pago_tdc WHERE id_usuario = :u").param("u", idUsuario).query(Long.class).single())
                .as("ningún pago creado").isZero();
        assertThat(jdbc.sql("SELECT COUNT(*) FROM auditoria.evento WHERE actor_id = :u AND accion = 'PAGO_PENDIENTE'")
                .param("u", String.valueOf(idUsuario)).query(Long.class).single()).as("ninguna auditoría de pago").isZero();
        for (String mala : invalidas) {
            assertThat(suiche.ops).as("nada llegó al suiche").doesNotContainKey(mala).doesNotContainKey(mala.trim());
            assertThat(jdbc.sql("SELECT COUNT(*) FROM auditoria.evento WHERE detalle::text LIKE :k").param("k", "%" + mala + "%")
                    .query(Long.class).single()).as("[%s] no quedó en la auditoría", mala).isZero();
        }

        var ok = pagar(c, 1_500_000, uuid);
        assertThat(ok.status()).as("control: %s", ok.cuerpo()).isEqualTo(201);
        var otraVez = pagar(c, 1_500_000, uuid);
        assertThat(otraVez.status()).isEqualTo(200);
        assertThat(otraVez.largo("idPago")).isEqualTo(ok.largo("idPago"));
        assertThat(jdbc.sql("SELECT COUNT(*) FROM pagos.pago_tdc WHERE id_usuario = :u").param("u", idUsuario).query(Long.class).single())
                .isEqualTo(1);
        // la consulta de auditoría de arriba no es vacía por construcción: el pago válido sí deja su PAGO_PENDIENTE
        assertThat(jdbc.sql("SELECT COUNT(*) FROM auditoria.evento WHERE actor_id = :u AND accion = 'PAGO_PENDIENTE'")
                .param("u", String.valueOf(idUsuario)).query(Long.class).single()).isEqualTo(1);
    }

    /**
     * U-34 · AC-01 (R-15): una persona que reusa la Idempotency-Key de otra recibe 409 {@code CONFLICTO}, sin ver el pago ajeno
     * (ni id, ni monto, ni estado, ni historial), sin que se le cree un pago y sin tocar el pago del dueño. Mata a M-AC1
     * ({@code ServicioPagos.repetido} sin verificar el dueño).
     */
    @Test
    void reusarLaClaveDeOtraPersonaEs409SinCrearPagoNiExponerElAjeno() {
        Contexto a = preparar();
        String k = UUID.randomUUID().toString();
        var deA = pagar(a, 1_500_000, k);
        assertThat(deA.status()).as("pago de A: %s", deA.cuerpo()).isEqualTo(201);
        long idPagoA = deA.largo("idPago");
        String sqlPagoA = "SELECT id_usuario, monto_cts, comision_cts, estado_actual, referencia_suiche, fecha_hora_actualizacion"
                + " FROM pagos.pago_tdc WHERE id_pago = :p";
        Map<String, Object> filaAntes = jdbc.sql(sqlPagoA).param("p", idPagoA).query().singleRow();
        long historialAntes = jdbc.sql("SELECT COUNT(*) FROM pagos.historial_estado_pago WHERE id_pago = :p").param("p", idPagoA)
                .query(Long.class).single();

        Contexto b = preparar();   // otra persona, con su propio step-up pin_otp vigente
        long idUsuarioB = b.u().idUsuario();
        assertThat(idUsuarioB).isNotEqualTo(a.u().idUsuario());
        var deB = pagar(b, 2_000_000, k);
        assertThat(deB.status()).as("B con la clave de A: %s", deB.cuerpo()).isEqualTo(409);
        assertThat(deB.texto("codigo")).isEqualTo("CONFLICTO");
        assertThat(deB.mapa()).doesNotContainKeys("idPago", "montoCts", "estado", "historial", "referenciaSuiche", "comisionCts");
        assertThat(String.valueOf(deB.cuerpo())).doesNotContain("1500000").doesNotContain("CAPTURADO");

        assertThat(jdbc.sql("SELECT COUNT(*) FROM pagos.pago_tdc WHERE id_usuario = :u").param("u", idUsuarioB).query(Long.class).single())
                .as("ningún pago para B").isZero();
        assertThat(jdbc.sql("SELECT COUNT(*) FROM auditoria.evento WHERE actor_id = :u AND accion = 'PAGO_PENDIENTE'")
                .param("u", String.valueOf(idUsuarioB)).query(Long.class).single()).as("ninguna auditoría de pago de B").isZero();
        assertThat(jdbc.sql("SELECT COUNT(*) FROM pagos.pago_tdc WHERE clave_idempotencia = :k").param("k", k).query(Long.class).single())
                .isEqualTo(1);
        assertThat(jdbc.sql(sqlPagoA).param("p", idPagoA).query().singleRow()).as("el pago de A no cambia").isEqualTo(filaAntes);
        assertThat(jdbc.sql("SELECT COUNT(*) FROM pagos.historial_estado_pago WHERE id_pago = :p").param("p", idPagoA).query(Long.class)
                .single()).isEqualTo(historialAntes);
        assertThat(suiche.capturasPorReferencia.get(k).get()).as("cero cobros dobles").isEqualTo(1);
        assertThat(b.u().api().get("/api/v1/pagos-tdc").lista()).as("B no ve el pago de A en su listado").isEmpty();
    }

    /**
     * U-34 · AC-02 (R-16): sin step-up {@code pin_otp} (ninguno, o solo PIN) el pago responde 401 {@code STEP_UP_REQUERIDO}
     * ANTES de ejecutar el caso de uso: 0 filas en {@code pago_tdc}, {@code historial_estado_pago} y {@code mensaje_suiche},
     * 0 auditorías y 0 llamadas al suiche falso. El orden step-up → gramática también queda fijado (clave inválida sin step-up
     * ⇒ 401, no 400). Control al final: con {@code pin_otp} la misma clave sí crea efectos (las consultas no son vacías por
     * construcción). Mata a M-AC2 (step-up después de {@code pagos.pagar}).
     */
    @Test
    void sinStepUpPinOtpNoHayNingunEfectoDelPago() {
        Contexto c = preparar();
        long idUsuario = c.u().idUsuario();
        String tokenSoloPin = stepUp(c.u(), false);
        String kSinStepUp = UUID.randomUUID().toString();
        String kSoloPin = UUID.randomUUID().toString();

        // 1) claves válidas (UUID canónico): ninguno y solo PIN ⇒ 401 y CERO efectos (pagos, historial, mensajes, auditoría, suiche)
        c.u().api().conStepUp(null);
        var sinStepUp = pagar(c, 1_500_000, kSinStepUp);
        c.u().api().conStepUp(tokenSoloPin);
        var soloPin = pagar(c, 1_500_000, kSoloPin);
        for (var r : List.of(sinStepUp, soloPin)) {
            assertThat(r.status()).as("%s", r.cuerpo()).isEqualTo(401);
            assertThat(r.texto("codigo")).isEqualTo("STEP_UP_REQUERIDO");
            assertThat(r.texto("detalles.nivelRequerido")).isEqualTo("pin_otp");
        }
        assertThat(efectosDelUsuario(idUsuario)).as("sin step-up pin_otp no hay efectos").containsExactly(0L, 0L, 0L, 0L);

        // 2) orden step-up → gramática (contrato §4): una clave inválida sin step-up ⇒ 401, no 400
        c.u().api().conStepUp(null);
        var invalidaSinStepUp = pagar(c, 1_500_000, "no-es-un-uuid");
        assertThat(invalidaSinStepUp.status()).as("%s", invalidaSinStepUp.cuerpo()).isEqualTo(401);
        assertThat(invalidaSinStepUp.texto("codigo")).isEqualTo("STEP_UP_REQUERIDO");

        assertThat(efectosDelUsuario(idUsuario)).containsExactly(0L, 0L, 0L, 0L);
        for (String k : List.of(kSinStepUp, kSoloPin, "no-es-un-uuid")) {
            assertThat(jdbc.sql("SELECT COUNT(*) FROM pagos.pago_tdc WHERE clave_idempotencia = :k").param("k", k).query(Long.class).single())
                    .isZero();
            assertThat(suiche.ops).as("nada llegó al suiche con %s", k).doesNotContainKey(k);
        }

        // control: la misma clave con step-up pin_otp sí crea el pago, su historial, sus mensajes al suiche y su auditoría
        c.u().api().conStepUp(stepUp(c.u(), true));
        var ok = pagar(c, 1_500_000, kSoloPin);
        assertThat(ok.status()).as("control: %s", ok.cuerpo()).isEqualTo(201);
        assertThat(efectosDelUsuario(idUsuario)).allSatisfy(n -> assertThat(n).isPositive());
        assertThat(suiche.ops).containsKey(kSoloPin);
    }

    /** [pagos, filas de historial, mensajes al suiche, auditorías PAGO_PENDIENTE] del usuario. */
    private List<Long> efectosDelUsuario(long idUsuario) {
        long pagos = jdbc.sql("SELECT COUNT(*) FROM pagos.pago_tdc WHERE id_usuario = :u").param("u", idUsuario).query(Long.class).single();
        long historial = jdbc.sql("SELECT COUNT(*) FROM pagos.historial_estado_pago h JOIN pagos.pago_tdc p ON p.id_pago = h.id_pago"
                + " WHERE p.id_usuario = :u").param("u", idUsuario).query(Long.class).single();
        long mensajes = jdbc.sql("SELECT COUNT(*) FROM pagos.mensaje_suiche m JOIN pagos.pago_tdc p ON p.id_pago = m.id_pago"
                + " WHERE p.id_usuario = :u").param("u", idUsuario).query(Long.class).single();
        long auditorias = jdbc.sql("SELECT COUNT(*) FROM auditoria.evento WHERE actor_id = :u AND accion = 'PAGO_PENDIENTE'")
                .param("u", String.valueOf(idUsuario)).query(Long.class).single();
        return List.of(pagos, historial, mensajes, auditorias);
    }

    /**
     * U-34 · AC-06: {@code PagoTdc.LARGO_MAXIMO_CLAVE} queda atado al esquema real ({@code pagos.pago_tdc.clave_idempotencia}
     * VARCHAR(64), V4) y un UUID canónico (36) cabe. Si alguien cambia la constante o la columna, esta prueba falla.
     */
    @Test
    void elLargoMaximoDeLaClaveCoincideConElEsquema() {
        Integer largoColumna = jdbc.sql("""
                SELECT character_maximum_length FROM information_schema.columns
                WHERE table_schema = 'pagos' AND table_name = 'pago_tdc' AND column_name = 'clave_idempotencia'""")
                .query(Integer.class).single();
        assertThat(PagoTdc.LARGO_MAXIMO_CLAVE).isEqualTo(largoColumna).isEqualTo(64);
        assertThat(UUID.randomUUID().toString()).hasSize(36);
        assertThat(36).isLessThanOrEqualTo(PagoTdc.LARGO_MAXIMO_CLAVE);
    }

    @Test
    void rechazoTimeoutYCapturaRechazada() {
        Contexto c = preparar();
        var rechazo = pagar(c, 1_000_051, UUID.randomUUID().toString());
        assertThat(rechazo.texto("estado")).isEqualTo("RECHAZADO");
        assertThat(rechazo.largo("comisionCts")).isZero();                       // R-17
        assertThat(rechazo.texto("motivoRechazo")).isEqualTo("Fondos insuficientes");

        var timeout = pagar(c, 1_000_013, UUID.randomUUID().toString());          // respuesta perdida → se consulta, nunca se reenvía a ciegas
        assertThat(timeout.texto("estado")).isEqualTo("CAPTURADO");
        assertThat((List<Map<String, Object>>) timeout.get("historial")).extracting(h -> h.get("estadoNuevo"))
                .containsExactly("PENDIENTE", "EN_VERIFICACION", "AUTORIZADO", "CAPTURADO");

        String clave77 = UUID.randomUUID().toString();
        var captura = pagar(c, 1_000_077, clave77);
        assertThat(captura.texto("estado")).isEqualTo("RECHAZADO");
        assertThat(suiche.ops.get(clave77).estado()).isEqualTo("reversado");      // se reversó la autorización
    }

    @Test
    void limiteDiarioDeOperaciones() {
        Contexto c = preparar();
        for (int i = 0; i < 5; i++) {
            assertThat(pagar(c, 10_000 + i, UUID.randomUUID().toString()).status()).isEqualTo(201);
        }
        var sexto = pagar(c, 10_000, UUID.randomUUID().toString());
        assertThat(sexto.status()).isEqualTo(422);
        assertThat(sexto.texto("codigo")).isEqualTo("LIMITE_EXCEDIDO");
        assertThat(c.u().api().get("/api/v1/limites").largo("operacionesHoy")).isEqualTo(5);
    }

    @Test
    void elHistorialDeEstadosEsInmutable() {
        Contexto c = preparar();
        long idPago = pagar(c, 20_000, UUID.randomUUID().toString()).largo("idPago");
        assertThatThrownBy(() -> jdbc.sql("UPDATE pagos.historial_estado_pago SET actor = 'operador' WHERE id_pago = :p").param("p", idPago).update())
                .hasMessageContaining("inmutable");
    }
}
