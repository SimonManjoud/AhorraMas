package ve.impulsatech.ahorramas.perfilia.evaluacion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.util.List;
import org.junit.jupiter.api.Test;
import ve.impulsatech.ahorramas.perfilia.evaluacion.MetricasClasificacion.PuntoRoc;

/** Fórmulas del arnés contra valores calculados a mano (documentados en cada caso). */
class MetricasClasificacionTest {

    private static final double EPS = 1e-12;

    @Test
    void matrizYMetricasPorClaseCoincidenConElCalculoAMano() {
        // ref  = [0,0,0,1,1,2]; pred = [0,0,1,1,2,2]  ⇒  m = [[2,1,0],[0,1,1],[0,0,1]]
        long[][] m = MetricasClasificacion.matriz(new int[] {0, 0, 0, 1, 1, 2}, new int[] {0, 0, 1, 1, 2, 2}, 3);
        assertThat(m).isDeepEqualTo(new long[][] {{2, 1, 0}, {0, 1, 1}, {0, 0, 1}});
        assertThat(MetricasClasificacion.total(m)).isEqualTo(6);

        var r = MetricasClasificacion.resumen(m);
        // clase 0: P = 2/2 = 1; R = 2/3; F1 = 2·1·(2/3)/(1 + 2/3) = 0,8
        assertThat(r.porClase()[0].precision()).isCloseTo(1.0, within(EPS));
        assertThat(r.porClase()[0].recall()).isCloseTo(2.0 / 3, within(EPS));
        assertThat(r.porClase()[0].f1()).isCloseTo(0.8, within(EPS));
        // clase 1: P = 1/2; R = 1/2; F1 = 1/2
        assertThat(r.porClase()[1].precision()).isCloseTo(0.5, within(EPS));
        assertThat(r.porClase()[1].recall()).isCloseTo(0.5, within(EPS));
        assertThat(r.porClase()[1].f1()).isCloseTo(0.5, within(EPS));
        // clase 2: P = 1/2; R = 1/1; F1 = 2·0,5·1/1,5 = 2/3
        assertThat(r.porClase()[2].precision()).isCloseTo(0.5, within(EPS));
        assertThat(r.porClase()[2].recall()).isCloseTo(1.0, within(EPS));
        assertThat(r.porClase()[2].f1()).isCloseTo(2.0 / 3, within(EPS));
        // exactitud = 4/6; macro-F1 = (0,8 + 0,5 + 2/3)/3; F1 ponderado = (3·0,8 + 2·0,5 + 1·2/3)/6
        assertThat(r.exactitud()).isCloseTo(4.0 / 6, within(EPS));
        assertThat(r.macroF1()).isCloseTo((0.8 + 0.5 + 2.0 / 3) / 3, within(EPS));
        assertThat(r.ponderadoF1()).isCloseTo((3 * 0.8 + 2 * 0.5 + 2.0 / 3) / 6, within(EPS));
        assertThat(r.macroPrecision()).isCloseTo((1 + 0.5 + 0.5) / 3, within(EPS));
        assertThat(r.ponderadoRecall()).isCloseTo(r.exactitud(), within(EPS));   // el recall ponderado por soporte = exactitud
    }

    @Test
    void divisionPorCeroDaCero() {
        long[][] m = {{3, 0}, {2, 0}};   // la clase 1 nunca se predice
        var r = MetricasClasificacion.resumen(m);
        assertThat(r.porClase()[1].precision()).isZero();
        assertThat(r.porClase()[1].f1()).isZero();
    }

    @Test
    void separadorPerfectoTieneAucUno() {
        assertThat(MetricasClasificacion.auc(new boolean[] {false, false, true, true}, new long[] {1, 2, 3, 4})).isCloseTo(1.0, within(EPS));
        assertThat(MetricasClasificacion.auc(new boolean[] {true, true, false, false}, new long[] {1, 2, 3, 4})).isCloseTo(0.0, within(EPS));
    }

    @Test
    void todoEmpatadoTieneAucUnMedio() {
        assertThat(MetricasClasificacion.auc(new boolean[] {true, false, true, false, false}, new long[] {7, 7, 7, 7, 7}))
                .isCloseTo(0.5, within(EPS));
    }

    @Test
    void aucConEmpatesParcialesCoincideConMannWhitney() {
        // positivos {2,3}, negativos {1,2}: pares (2>1)=1, (2=2)=0,5, (3>1)=1, (3>2)=1 ⇒ 3,5/4 = 0,875
        assertThat(MetricasClasificacion.auc(new boolean[] {true, true, false, false}, new long[] {2, 3, 1, 2})).isCloseTo(0.875, within(EPS));
        // positivos {1,3}, negativo {2}: (1>2)=0, (3>2)=1 ⇒ 0,5
        assertThat(MetricasClasificacion.auc(new boolean[] {true, true, false}, new long[] {1, 3, 2})).isCloseTo(0.5, within(EPS));
        // sin negativos ⇒ NaN
        assertThat(MetricasClasificacion.auc(new boolean[] {true, true}, new long[] {1, 2})).isNaN();
    }

    @Test
    void curvaRocDeUmbralesDistintos() {
        // positivos {2,3}, negativos {1,2}
        List<PuntoRoc> roc = MetricasClasificacion.roc(new boolean[] {true, true, false, false}, new long[] {2, 3, 1, 2});
        assertThat(roc).extracting(PuntoRoc::fpr).containsExactly(0.0, 0.0, 0.5, 1.0);
        assertThat(roc).extracting(PuntoRoc::tpr).containsExactly(0.0, 0.5, 1.0, 1.0);
        // el área trapezoidal de la curva coincide con el AUC de Mann–Whitney (0,875)
        double area = 0;
        for (int i = 1; i < roc.size(); i++) {
            area += (roc.get(i).fpr() - roc.get(i - 1).fpr()) * (roc.get(i).tpr() + roc.get(i - 1).tpr()) / 2;
        }
        assertThat(area).isCloseTo(0.875, within(EPS));
    }

    @Test
    void bootstrapEsDeterministaYDegeneraEnMetricasConstantes() {
        var a = MetricasClasificacion.bootstrap(50, 200, 7L, idx -> new double[] {idx.length, idx[0] % 2});
        var b = MetricasClasificacion.bootstrap(50, 200, 7L, idx -> new double[] {idx.length, idx[0] % 2});
        assertThat(a[0].inferior()).isEqualTo(50.0);
        assertThat(a[0].superior()).isEqualTo(50.0);
        assertThat(a[1].inferior()).isEqualTo(b[1].inferior());
        assertThat(a[1].superior()).isEqualTo(b[1].superior());
        assertThat(a[1].inferior()).isLessThanOrEqualTo(a[1].superior());
    }
}
