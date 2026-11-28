package ve.impulsatech.ahorramas;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import ve.impulsatech.ahorramas.soporte.ClienteApi.Respuesta;
import ve.impulsatech.ahorramas.soporte.PruebaIntegracion;

/**
 * Ronda 2 · C-02 (R-13, concurrencia): dos decisiones simultáneas sobre la MISMA recomendación, contra PostgreSQL real
 * embebido y HTTP real. Con el compare-and-set exactamente una tiene efecto y la otra recibe 409 CONFLICTO: nunca queda una
 * regla trazada a una recomendación rechazada ni dos reglas desde una sola propuesta.
 */
class DecisionRecomendacionConcurrenteIntegracionTest extends PruebaIntegracion {

    static final int REPETICIONES = 20;
    static final ExecutorService HILOS = Executors.newFixedThreadPool(2);

    @AfterAll
    static void cerrar() {
        HILOS.shutdownNow();
    }

    private long meta(UsuarioPrueba u, String nombre) {
        var r = u.api().post("/api/v1/metas", Map.of("nombre", nombre, "categoria", "emergencia", "montoObjetivoUsdCts", 50_000,
                "fechaObjetivo", LocalDate.now().plusMonths(6).toString(), "frecuenciaCuota", "semanal"));
        assertThat(r.status()).as("meta: %s", r.cuerpo()).isEqualTo(201);
        return r.largo("idMeta");
    }

    private long recomendacion(UsuarioPrueba u) {
        var ev = u.api().post("/api/v1/perfil/evaluaciones", Map.of("objetivoPrincipal", "proteger", "horizonteMeses", 6, "toleranciaRiesgo", "baja"));
        assertThat(ev.status()).as("evaluación: %s", ev.cuerpo()).isEqualTo(200);
        return ev.largo("recomendacion.idRecomendacion");
    }

    /** Lanza las dos decisiones detrás de una misma barrera de salida y devuelve sus respuestas. */
    private List<Respuesta> aLaVez(UsuarioPrueba u, long idRec, Map<String, Object> d1, Map<String, Object> d2) throws Exception {
        CountDownLatch salida = new CountDownLatch(1);
        String ruta = "/api/v1/recomendaciones/" + idRec + "/decision";
        Future<Respuesta> a = HILOS.submit(() -> {
            salida.await();
            return u.api().post(ruta, d1);
        });
        Future<Respuesta> b = HILOS.submit(() -> {
            salida.await();
            return u.api().post(ruta, d2);
        });
        salida.countDown();
        return List.of(a.get(), b.get());
    }

    private long reglasDe(long idRec) {
        return jdbc.sql("SELECT COUNT(*) FROM cofre.regla_ahorro WHERE id_recomendacion = :r").param("r", idRec).query(Long.class).single();
    }

    private String estatus(long idRec) {
        return jdbc.sql("SELECT estatus FROM perfilia.recomendacion_ia WHERE id_recomendacion = :r").param("r", idRec).query(String.class).single();
    }

    @Test
    void aceptarYRechazarALaVezDejaUnSoloResultadoCoherente() throws Exception {
        UsuarioPrueba u = usuarioConBancos();
        u.api().conStepUp(stepUp(u, false));
        int ganoAceptar = 0, ganoRechazar = 0;
        for (int i = 0; i < REPETICIONES; i++) {
            long meta = meta(u, "Meta A" + i);
            long idRec = recomendacion(u);
            var r = aLaVez(u, idRec, Map.of("aceptar", true, "entendioExplicacion", true, "idMeta", meta),
                    Map.of("aceptar", false, "entendioExplicacion", true));
            List<Integer> status = r.stream().map(Respuesta::status).sorted().toList();
            assertThat(status).as("repetición %d: %s / %s", i, r.get(0).cuerpo(), r.get(1).cuerpo()).containsExactly(200, 409);
            Respuesta perdedora = r.get(0).status() == 409 ? r.get(0) : r.get(1);
            assertThat(perdedora.texto("codigo")).isEqualTo("CONFLICTO");
            String final_ = estatus(idRec);
            if ("aceptada".equals(final_)) {
                ganoAceptar++;
                assertThat(reglasDe(idRec)).as("aceptada ⇒ exactamente una regla").isEqualTo(1);
            } else {
                ganoRechazar++;
                assertThat(final_).isEqualTo("rechazada");
                assertThat(reglasDe(idRec)).as("rechazada ⇒ ninguna regla (R-13)").isZero();
            }
        }
        assertThat(ganoAceptar + ganoRechazar).isEqualTo(REPETICIONES);
        System.out.printf("C-02 aceptar∥rechazar: %d repeticiones, ganó aceptar %d, ganó rechazar %d%n", REPETICIONES, ganoAceptar, ganoRechazar);
    }

    @Test
    void dosAceptacionesALaVezHaciaMetasDistintasCreanUnaSolaRegla() throws Exception {
        UsuarioPrueba u = usuarioConBancos();
        u.api().conStepUp(stepUp(u, false));
        for (int i = 0; i < REPETICIONES; i++) {
            long metaA = meta(u, "Meta A" + i);
            long metaB = meta(u, "Meta B" + i);
            long idRec = recomendacion(u);
            var r = aLaVez(u, idRec, Map.of("aceptar", true, "entendioExplicacion", true, "idMeta", metaA),
                    Map.of("aceptar", true, "entendioExplicacion", true, "idMeta", metaB));
            assertThat(r.stream().map(Respuesta::status).sorted().toList()).as("repetición %d", i).containsExactly(200, 409);
            assertThat(estatus(idRec)).isEqualTo("aceptada");
            assertThat(reglasDe(idRec)).as("una propuesta ⇒ como máximo una regla").isEqualTo(1);
        }
    }

    /**
     * Ronda 3 · H-15: el compare-and-set y la creación de la regla van en la MISMA transacción. Si la regla no se puede crear
     * (aquí: la meta ya tiene una regla {@code pct_ingreso} y {@code (id_meta, tipo)} es único, V6), todo se revierte y la
     * recomendación vuelve a {@code propuesta}: se puede decidir de nuevo.
     */
    @Test
    void siLaReglaNoSePuedeCrearLaRecomendacionVuelveAPropuesta() {
        UsuarioPrueba u = usuarioConBancos();
        u.api().conStepUp(stepUp(u, false));
        long ocupada = meta(u, "Meta con regla");
        assertThat(u.api().post("/api/v1/metas/" + ocupada + "/reglas", Map.of("tipo", "pct_ingreso", "porcentajePb", 1_000)).status()).isEqualTo(201);
        long idRec = recomendacion(u);
        String ruta = "/api/v1/recomendaciones/" + idRec + "/decision";

        var fallida = u.api().post(ruta, Map.of("aceptar", true, "entendioExplicacion", true, "idMeta", ocupada));
        assertThat(fallida.status()).as("decisión: %s", fallida.cuerpo()).isEqualTo(409);
        assertThat(estatus(idRec)).as("rollback del compare-and-set").isEqualTo("propuesta");
        assertThat(reglasDe(idRec)).isZero();
        assertThat(jdbc.sql("SELECT fecha_decision IS NULL FROM perfilia.recomendacion_ia WHERE id_recomendacion = :r").param("r", idRec)
                .query(Boolean.class).single()).isTrue();

        long libre = meta(u, "Meta libre");
        var ok = u.api().post(ruta, Map.of("aceptar", true, "entendioExplicacion", true, "idMeta", libre));
        assertThat(ok.status()).as("decisión posterior: %s", ok.cuerpo()).isEqualTo(200);
        assertThat(ok.texto("estatus")).isEqualTo("aceptada");
        assertThat(estatus(idRec)).isEqualTo("aceptada");
        assertThat(reglasDe(idRec)).isEqualTo(1);
    }

    @Test
    void unaDecisionYaTomadaNoSePuedeCambiarDespues() {
        UsuarioPrueba u = usuarioConBancos();
        u.api().conStepUp(stepUp(u, false));
        long meta = meta(u, "Meta secuencial");
        long idRec = recomendacion(u);
        String ruta = "/api/v1/recomendaciones/" + idRec + "/decision";
        assertThat(u.api().post(ruta, Map.of("aceptar", true, "entendioExplicacion", true, "idMeta", meta)).status()).isEqualTo(200);
        var segunda = u.api().post(ruta, Map.of("aceptar", false, "entendioExplicacion", true));
        assertThat(segunda.status()).isEqualTo(409);
        assertThat(estatus(idRec)).isEqualTo("aceptada");
        assertThat(reglasDe(idRec)).isEqualTo(1);
        List<Long> todas = new ArrayList<>(jdbc.sql("SELECT id_regla FROM cofre.regla_ahorro WHERE id_meta = :m").param("m", meta).query(Long.class).list());
        assertThat(todas).hasSize(1);
    }
}
