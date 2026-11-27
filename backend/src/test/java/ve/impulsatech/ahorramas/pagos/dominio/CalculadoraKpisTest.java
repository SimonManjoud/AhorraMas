package ve.impulsatech.ahorramas.pagos.dominio;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;
import ve.impulsatech.ahorramas.pagos.api.KpisApi.Bucket;
import ve.impulsatech.ahorramas.pagos.dominio.CalculadoraKpis.Calculo;
import ve.impulsatech.ahorramas.pagos.dominio.CalculadoraKpis.Mensaje;
import ve.impulsatech.ahorramas.pagos.dominio.CalculadoraKpis.Pago;
import ve.impulsatech.ahorramas.pagos.dominio.CalculadoraKpis.Transicion;

/** KPIs del prototipo: tasa de aprobación, latencia p95, picos de TPS y tasa de reversos. */
class CalculadoraKpisTest {

    static final ZoneId CARACAS = ZoneId.of("America/Caracas");
    static final OffsetDateTime T0 = OffsetDateTime.of(2026, 11, 4, 10, 0, 0, 0, ZoneOffset.ofHours(-4));

    static Pago pago(long id, EstadoPago estado, long monto, OffsetDateTime creacion, boolean capturado) {
        return new Pago(id, estado, monto, 2_000, creacion, capturado ? creacion.plusSeconds(1) : null,
                estado == EstadoPago.RECHAZADO ? "Fondos insuficientes" : null, "S7B-" + id);
    }

    static Mensaje mensaje(long idPago, String tipo, OffsetDateTime envio, Long ms) {
        return new Mensaje(idPago, tipo, envio, ms == null ? null : envio.plusNanos(ms * 1_000_000), ms == null ? "timeout" : "aprobado", "00");
    }

    @Test
    void percentilPorRangoMasCercano() {
        long[] v = CalculadoraKpis.ordenadas(100, 200, 300, 400, 500, 600, 700, 800, 900, 1000);
        assertThat(CalculadoraKpis.percentil(v, 50)).isEqualTo(500);
        assertThat(CalculadoraKpis.percentil(v, 95)).isEqualTo(1000);
        assertThat(CalculadoraKpis.percentil(v, 99)).isEqualTo(1000);
        assertThat(CalculadoraKpis.percentil(new long[0], 95)).isZero();
        assertThat(CalculadoraKpis.tasaPb(1, 0)).isNull();
        assertThat(CalculadoraKpis.tasaPb(19, 20)).isEqualTo(9_500);
    }

    @Test
    void clasificaAprobadosRechazadosYEnCurso() {
        assertThat(CalculadoraKpis.aprobado(pago(1, EstadoPago.CONCILIADO, 100, T0, true))).isTrue();
        assertThat(CalculadoraKpis.aprobado(pago(2, EstadoPago.REVERSADO, 100, T0, true))).isTrue();     // capturado y luego reversado
        assertThat(CalculadoraKpis.rechazado(pago(3, EstadoPago.REVERSADO, 100, T0, false))).isTrue();   // nunca se capturó
        assertThat(CalculadoraKpis.rechazado(pago(4, EstadoPago.RECHAZADO, 100, T0, false))).isTrue();
        assertThat(CalculadoraKpis.enCurso(pago(5, EstadoPago.EN_VERIFICACION, 100, T0, false))).isTrue();
    }

    @Test
    void calculaTasasLatenciasYPicosDeLaVentana() {
        List<Pago> pagos = List.of(
                pago(1, EstadoPago.CAPTURADO, 1_500_000, T0.plusMinutes(1), true),
                pago(2, EstadoPago.CONCILIADO, 1_500_000, T0.plusMinutes(1), true),
                pago(3, EstadoPago.REVERSADO, 1_500_099, T0.plusMinutes(2), true),
                pago(4, EstadoPago.RECHAZADO, 1_500_051, T0.plusMinutes(2), false),
                pago(5, EstadoPago.EN_VERIFICACION, 1_500_013, T0.plusMinutes(70), false));
        List<Mensaje> mensajes = List.of(
                mensaje(1, "autoriz", T0.plusMinutes(1), 200L), mensaje(1, "captura", T0.plusMinutes(1).plusSeconds(1), 300L),
                mensaje(2, "autoriz", T0.plusMinutes(1), 250L), mensaje(2, "captura", T0.plusMinutes(1).plusSeconds(1), 350L),
                mensaje(3, "autoriz", T0.plusMinutes(2), 900L), mensaje(3, "captura", T0.plusMinutes(2).plusSeconds(1), 400L),
                mensaje(3, "reverso", T0.plusMinutes(3), 150L),
                mensaje(4, "autoriz", T0.plusMinutes(2), 180L),
                mensaje(5, "autoriz", T0.plusMinutes(70), null));
        List<Transicion> transiciones = List.of(
                new Transicion(1, null, EstadoPago.PENDIENTE, T0.plusMinutes(1), "usuario"),
                new Transicion(1, EstadoPago.PENDIENTE, EstadoPago.AUTORIZADO, T0.plusMinutes(1).plusSeconds(1), "suiche"),
                new Transicion(1, EstadoPago.AUTORIZADO, EstadoPago.CAPTURADO, T0.plusMinutes(1).plusSeconds(2), "suiche"),
                new Transicion(3, EstadoPago.CAPTURADO, EstadoPago.CON_DIFERENCIA, T0.plusMinutes(3), "sistema"),
                new Transicion(3, EstadoPago.CON_DIFERENCIA, EstadoPago.REVERSADO, T0.plusMinutes(3).plusSeconds(1), "suiche"),
                new Transicion(4, EstadoPago.PENDIENTE, EstadoPago.RECHAZADO, T0.plusMinutes(2).plusSeconds(1), "suiche"));

        Calculo c = CalculadoraKpis.calcular(T0, T0.plusHours(2), Duration.ofHours(1), CARACAS, pagos, mensajes, transiciones);
        var r = c.resumen();
        assertThat(r.pagos()).isEqualTo(5);
        assertThat(r.aprobados()).isEqualTo(3);
        assertThat(r.rechazados()).isEqualTo(1);
        assertThat(r.enCurso()).isEqualTo(1);
        assertThat(r.tasaAprobacionPb()).isEqualTo(7_500);           // 3 de 4 terminales
        assertThat(r.tasaReversosPb()).isEqualTo(3_333);             // 1 de 3 aprobados
        assertThat(r.timeouts()).isEqualTo(1);
        assertThat(r.tasaTimeoutsPb()).isEqualTo(1_111);             // 1 de 9 mensajes
        assertThat(r.latenciaSuiche().muestras()).isEqualTo(8);
        assertThat(r.latenciaSuiche().p95Ms()).isEqualTo(900);
        assertThat(r.latenciaSuiche().p50Ms()).isEqualTo(250);
        assertThat(r.latenciaExtremoAExtremo().muestras()).isEqualTo(3);
        assertThat(r.latenciaExtremoAExtremo().p95Ms()).isEqualTo(61_000);   // pago 3: creación 10:02 → REVERSADO 10:03:01
        assertThat(r.pagosSegundoPico()).isEqualTo(2);
        assertThat(r.pagosMinutoPico()).isEqualTo(2);
        assertThat(r.montoTotalCts()).isEqualTo(7_500_163);
        assertThat(r.comisionTotalCts()).isEqualTo(6_000);           // rechazado y reversado no cobran (R-17)

        assertThat(c.latenciasPorTipo()).extracting("tipo").containsExactly("autoriz", "captura", "reverso");
        assertThat(c.latenciasPorTipo().get(0).timeouts()).isEqualTo(1);
        assertThat(c.origenReversos()).extracting("clave").containsExactly("CON_DIFERENCIA");
        assertThat(c.motivosRechazo()).extracting("clave").containsExactly("Fondos insuficientes");
        assertThat(c.estados()).extracting("clave").containsExactly("CAPTURADO", "CONCILIADO", "RECHAZADO", "EN_VERIFICACION", "REVERSADO");

        List<Bucket> s = c.series();
        assertThat(s).hasSize(2);
        assertThat(s.get(0).inicio()).isEqualTo(T0);
        assertThat(s.get(0).pagos()).isEqualTo(4);
        assertThat(s.get(0).tasaAprobacionPb()).isEqualTo(7_500);
        assertThat(s.get(0).p95Ms()).isEqualTo(900);
        assertThat(s.get(1).pagos()).isEqualTo(1);
        assertThat(s.get(1).enCurso()).isEqualTo(1);
        assertThat(s.get(1).timeouts()).isEqualTo(1);
        assertThat(s.get(1).p95Ms()).isNull();

        assertThat(c.pagosRecientes()).hasSize(5);
        assertThat(c.pagosRecientes().get(0).idPago()).isEqualTo(5);
        assertThat(c.pagosRecientes().get(0).escenario()).isEqualTo(13);
        assertThat(c.pagosRecientes().get(0).latenciaAutorizacionMs()).isNull();
        assertThat(c.pagosRecientes().get(4).latenciaAutorizacionMs()).isEqualTo(200);
        assertThat(c.pagosRecientes().get(4).latenciaTotalMs()).isEqualTo(2_000);
    }

    @Test
    void laSeriePorDiaSeAlineaAlDiaLocalYElBucketAutomaticoDependeDeLaVentana() {
        OffsetDateTime desde = OffsetDateTime.of(2026, 11, 1, 23, 30, 0, 0, ZoneOffset.ofHours(-4));
        Calculo c = CalculadoraKpis.calcular(desde, desde.plusDays(3), Duration.ofDays(1), CARACAS,
                List.of(pago(1, EstadoPago.CAPTURADO, 100, desde.plusMinutes(10), true), pago(2, EstadoPago.CAPTURADO, 100, desde.plusHours(2), true)),
                List.of(), List.of());
        assertThat(c.series()).hasSize(4);
        assertThat(c.series().get(0).inicio().toLocalDate().toString()).isEqualTo("2026-11-01");
        assertThat(c.series().get(0).pagos()).isEqualTo(1);
        assertThat(c.series().get(1).pagos()).isEqualTo(1);
        assertThat(CalculadoraKpis.bucketAutomatico(Duration.ofHours(1))).isEqualTo(Duration.ofMinutes(1));
        assertThat(CalculadoraKpis.bucketAutomatico(Duration.ofHours(24))).isEqualTo(Duration.ofHours(1));
        assertThat(CalculadoraKpis.bucketAutomatico(Duration.ofDays(7))).isEqualTo(Duration.ofDays(1));
    }

    // ------------------------------------------------------------------------ U-26 (R-01): tasas y percentiles sin punto flotante

    /** Fórmula ANTERIOR (con double), reproducida solo en la prueba como oráculo de equivalencia. */
    static Integer tasaPbAnterior(long numerador, long denominador) {
        return denominador == 0 ? null : (int) Math.round(numerador * 10_000.0 / denominador);
    }

    /** El oráculo anterior llevado a {@code Long} (la tasa ahora es de 64 bits, KPIs E-1), para comparar valores y no tipos. */
    static Long anteriorComoLong(long numerador, long denominador) {
        Integer t = tasaPbAnterior(numerador, denominador);
        return t == null ? null : t.longValue();
    }

    /** Posición ANTERIOR del percentil (con double), oráculo de equivalencia. */
    static int indiceAnterior(int p, int n) {
        return (int) Math.ceil(p / 100.0 * n) - 1;
    }

    @Test
    void laTasaEnteraRedondeaHalfUpEnLasFronteras() {
        assertThat(CalculadoraKpis.tasaPb(1, 2)).isEqualTo(5_000);
        assertThat(CalculadoraKpis.tasaPb(1, 20_000)).as("0,5 pb sube (HALF_UP)").isEqualTo(1);
        assertThat(CalculadoraKpis.tasaPb(1, 40_000)).as("0,25 pb baja").isZero();
        assertThat(CalculadoraKpis.tasaPb(3, 40_000)).as("0,75 pb sube").isEqualTo(1);
        assertThat(CalculadoraKpis.tasaPb(1, 3)).isEqualTo(3_333);
        assertThat(CalculadoraKpis.tasaPb(2, 3)).isEqualTo(6_667);
        assertThat(CalculadoraKpis.tasaPb(0, 7)).isZero();
        assertThat(CalculadoraKpis.tasaPb(7, 7)).isEqualTo(10_000);
        assertThat(CalculadoraKpis.tasaPb(3, 2)).as("reversos > aprobados").isEqualTo(15_000);
        assertThat(CalculadoraKpis.tasaPb(5, 0)).isNull();
    }

    // ------------------------------------------------------------------------ KPIs E-1 (U-28): tasas de 64 bits y rango explícito

    /** El caso de Codex (H-01): 214 749 reversos por 1 aprobación pasa de int; la tasa exacta cabe en 64 bits. */
    @Test
    void unaTasaMayorQueIntEsExactaEnSesentaYCuatroBits() {
        assertThat(CalculadoraKpis.tasaPb(214_749, 1)).isEqualTo(2_147_490_000L);
        assertThat(CalculadoraKpis.tasaPb(Integer.MAX_VALUE, 1)).isEqualTo(21_474_836_470_000L);
        assertThat(CalculadoraKpis.tasaPb(Integer.MAX_VALUE, Integer.MAX_VALUE)).isEqualTo(10_000L);
        assertThat(CalculadoraKpis.tasaPb(1, Integer.MAX_VALUE)).isZero();
        assertThat(2_147_490_000L).as("el resultado de verdad no cabe en int").isGreaterThan(Integer.MAX_VALUE);
    }

    /** Rango de entrada (C-02): conteos de 0 a Integer.MAX_VALUE; fuera de él, IllegalArgumentException (reemplaza los negativos). */
    @Test
    void fueraDelRangoDeConteosLanza() {
        for (long[] malo : new long[][] {{-1, 20_000}, {1, -2}, {-1, 0}, {Integer.MAX_VALUE + 1L, 1}, {1, Integer.MAX_VALUE + 1L}, {Long.MIN_VALUE, 1},
                {1, Long.MIN_VALUE}, {Long.MAX_VALUE, 1}}) {
            org.assertj.core.api.Assertions.assertThatThrownBy(() -> CalculadoraKpis.tasaPb(malo[0], malo[1])).as("%d/%d", malo[0], malo[1])
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    /**
     * El caso de Codex de punta a punta en el dominio: 214 749 pagos REVERSADO sin captura y 1 aprobado en la misma ventana ⇒ el
     * resumen y el intervalo dan la tasa exacta, sin excepción. Una segunda aprobación en OTRO intervalo deja el desborde solo en
     * el primero (como en la sonda de Codex).
     */
    @Test
    void elCalculoConMuchosReversosPorAprobacionDaLaTasaExactaEnElResumenYEnElIntervalo() {
        List<Pago> pagos = new java.util.ArrayList<>();
        pagos.add(pago(1, EstadoPago.CAPTURADO, 1_500_000, T0.plusSeconds(1), true));
        for (int i = 0; i < 214_749; i++) {
            pagos.add(pago(10 + i, EstadoPago.REVERSADO, 1_500_077, T0.plusSeconds(2), false));
        }
        pagos.add(pago(5, EstadoPago.CAPTURADO, 1_500_000, T0.plusMinutes(90), true));
        Calculo c = CalculadoraKpis.calcular(T0, T0.plusHours(2), Duration.ofHours(1), CARACAS, pagos, List.of(), List.of());
        assertThat(c.resumen().tasaReversosPb()).as("214 749 / 2 · 10 000").isEqualTo(1_073_745_000L);
        Bucket primero = c.series().getFirst();
        assertThat(primero.aprobados()).isEqualTo(1);
        assertThat(primero.reversados()).isEqualTo(214_749);
        assertThat(primero.tasaReversosPb()).as("el intervalo con 1 aprobación").isEqualTo(2_147_490_000L);
        assertThat(c.series().get(1).tasaReversosPb()).isZero();
    }

    /** La forma del JSON no cambia: un número entero (ahora de 64 bits) o null, con el mismo nombre. */
    @Test
    void elResumenSeSerializaConLaTasaExactaComoNumero() {
        List<Pago> pagos = new java.util.ArrayList<>();
        pagos.add(pago(1, EstadoPago.CAPTURADO, 1_500_000, T0.plusSeconds(1), true));
        for (int i = 0; i < 214_749; i++) {
            pagos.add(pago(10 + i, EstadoPago.REVERSADO, 1_500_077, T0.plusSeconds(2), false));
        }
        Calculo c = CalculadoraKpis.calcular(T0, T0.plusHours(1), Duration.ofHours(1), CARACAS, pagos, List.of(), List.of());
        String json = tools.jackson.databind.json.JsonMapper.builder().build().writeValueAsString(c.resumen());
        assertThat(json).contains("\"tasaReversosPb\":2147490000").contains("\"tasaTimeoutsPb\":null").contains("\"tasaAprobacionPb\":");
        String chico = tools.jackson.databind.json.JsonMapper.builder().build().writeValueAsString(
                CalculadoraKpis.calcular(T0, T0.plusHours(1), Duration.ofHours(1), CARACAS, List.of(pago(1, EstadoPago.CAPTURADO, 1_500_000,
                        T0.plusSeconds(1), true)), List.of(), List.of()).resumen());
        assertThat(chico).contains("\"tasaAprobacionPb\":10000").contains("\"tasaReversosPb\":0");
    }

    /** U-26: la versión entera da EXACTAMENTE lo mismo que la anterior en todo el rango de conteos que maneja el tablero. */
    @Test
    void laTasaEnteraEsIgualALaAnteriorEnTodoElRango() {
        int comparadas = 0;
        for (long d = 1; d <= 1_500; d++) {
            for (long n = 0; n <= 2 * d; n++) {
                if (!java.util.Objects.equals(CalculadoraKpis.tasaPb(n, d), anteriorComoLong(n, d))) {
                    throw new AssertionError(n + "/" + d + ": " + CalculadoraKpis.tasaPb(n, d) + " ≠ " + anteriorComoLong(n, d));
                }
                comparadas++;
            }
        }
        java.util.Random azar = new java.util.Random(20_261_127L);   // semilla fija: determinista
        for (int i = 0; i < 200_000; i++) {
            long d = 1 + azar.nextInt(Integer.MAX_VALUE);
            long n = Math.min(Integer.MAX_VALUE, (long) (azar.nextDouble() * 2 * d));   // E-1: dentro del rango de conteos
            assertThat(CalculadoraKpis.tasaPb(n, d)).as("%d/%d", n, d).isEqualTo(anteriorComoLong(n, d));
            comparadas++;
        }
        assertThat(comparadas).isGreaterThan(2_000_000);
    }

    /** U-26: el percentil entero coincide con el anterior en los p50/p95/p99 del tablero (y corrige los p donde el double fallaba). */
    @Test
    void elPercentilEnteroEsIgualAlAnteriorEnP50P95YP99() {
        long[] base = new long[20_000];
        for (int i = 0; i < base.length; i++) {
            base[i] = i;
        }
        for (int n = 1; n <= base.length; n++) {
            long[] v = java.util.Arrays.copyOf(base, n);
            for (int p : new int[] {50, 95, 99}) {
                long anterior = v[Math.max(0, Math.min(n - 1, indiceAnterior(p, n)))];
                if (CalculadoraKpis.percentil(v, p) != anterior) {
                    throw new AssertionError("p" + p + " de " + n + ": " + CalculadoraKpis.percentil(v, p) + " ≠ " + anterior);
                }
            }
        }
        long[] cien = new long[100];
        for (int i = 0; i < 100; i++) {
            cien[i] = i + 1;
        }
        assertThat(indiceAnterior(7, 100)).as("el double daba la 8.ª muestra").isEqualTo(7);
        assertThat(CalculadoraKpis.percentil(cien, 7)).as("p7 de 100 es la 7.ª muestra").isEqualTo(7);
        assertThat(CalculadoraKpis.percentil(cien, 0)).isEqualTo(1);
        assertThat(CalculadoraKpis.percentil(cien, 100)).isEqualTo(100);
    }
}
