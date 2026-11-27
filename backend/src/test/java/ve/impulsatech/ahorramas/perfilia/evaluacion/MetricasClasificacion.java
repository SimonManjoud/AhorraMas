package ve.impulsatech.ahorramas.perfilia.evaluacion;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import java.util.function.Function;

/**
 * Métricas de clasificación multiclase (clases ordinales 0..k−1) usadas por el arnés de evaluación.
 *
 * <p>Convenciones: la matriz de confusión tiene filas = clase de referencia y columnas = clase predicha.
 * Precisión/recall/F1 con división por cero ⇒ 0. AUC por el estadístico de Mann–Whitney con empates
 * contados como 0,5 (equivale al área bajo la ROC con interpolación lineal en los empates). Las métricas
 * son {@code double}: viven solo en código de prueba y nunca representan dinero (R-01).
 */
public final class MetricasClasificacion {

    private MetricasClasificacion() {
    }

    public record PorClase(double precision, double recall, double f1, long soporte) {
    }

    public record Resumen(double exactitud, PorClase[] porClase, double macroPrecision, double macroRecall, double macroF1,
                          double ponderadoPrecision, double ponderadoRecall, double ponderadoF1) {
    }

    public record PuntoRoc(double umbral, double fpr, double tpr) {
    }

    public record Intervalo(double estimacion, double inferior, double superior) {
    }

    public static long[][] matriz(int[] referencia, int[] predicha, int k) {
        if (referencia.length != predicha.length) {
            throw new IllegalArgumentException("longitudes distintas");
        }
        long[][] m = new long[k][k];
        for (int i = 0; i < referencia.length; i++) {
            m[referencia[i]][predicha[i]]++;
        }
        return m;
    }

    public static long total(long[][] m) {
        long t = 0;
        for (long[] fila : m) {
            for (long v : fila) {
                t += v;
            }
        }
        return t;
    }

    public static Resumen resumen(long[][] m) {
        int k = m.length;
        long n = total(m);
        long diagonal = 0;
        PorClase[] pc = new PorClase[k];
        double sumP = 0, sumR = 0, sumF = 0, wP = 0, wR = 0, wF = 0;
        for (int c = 0; c < k; c++) {
            diagonal += m[c][c];
            long soporte = Arrays.stream(m[c]).sum();
            long predichos = 0;
            for (long[] fila : m) {
                predichos += fila[c];
            }
            double p = predichos == 0 ? 0 : (double) m[c][c] / predichos;
            double r = soporte == 0 ? 0 : (double) m[c][c] / soporte;
            double f = p + r == 0 ? 0 : 2 * p * r / (p + r);
            pc[c] = new PorClase(p, r, f, soporte);
            sumP += p;
            sumR += r;
            sumF += f;
            double w = n == 0 ? 0 : (double) soporte / n;
            wP += w * p;
            wR += w * r;
            wF += w * f;
        }
        double exactitud = n == 0 ? 0 : (double) diagonal / n;
        return new Resumen(exactitud, pc, sumP / k, sumR / k, sumF / k, wP, wR, wF);
    }

    /**
     * AUC = P(score de un positivo &gt; score de un negativo) + 0,5·P(empate). Devuelve NaN si no hay
     * positivos o no hay negativos.
     */
    public static double auc(boolean[] positivo, long[] score) {
        int pos = 0;
        for (boolean b : positivo) {
            if (b) {
                pos++;
            }
        }
        int neg = positivo.length - pos;
        if (pos == 0 || neg == 0) {
            return Double.NaN;
        }
        long[] p = new long[pos];
        long[] q = new long[neg];
        int ip = 0, iq = 0;
        for (int i = 0; i < positivo.length; i++) {
            if (positivo[i]) {
                p[ip++] = score[i];
            } else {
                q[iq++] = score[i];
            }
        }
        Arrays.sort(p);
        Arrays.sort(q);
        // Para cada positivo (en orden ascendente): negativos con score menor + 0,5·negativos empatados
        double suma = 0;
        int menores = 0, menoresOIguales = 0;
        for (long v : p) {
            while (menores < q.length && q[menores] < v) {
                menores++;
            }
            while (menoresOIguales < q.length && q[menoresOIguales] <= v) {
                menoresOIguales++;
            }
            suma += menores + 0.5 * (menoresOIguales - menores);
        }
        return suma / ((double) pos * neg);
    }

    /** Curva ROC: un punto por umbral distinto (predice positivo si score ≥ umbral), de mayor a menor umbral. */
    public static List<PuntoRoc> roc(boolean[] positivo, long[] score) {
        Integer[] orden = ordenarPorScore(score);
        long pos = 0, neg = 0;
        for (boolean b : positivo) {
            if (b) {
                pos++;
            } else {
                neg++;
            }
        }
        List<PuntoRoc> puntos = new ArrayList<>();
        puntos.add(new PuntoRoc(Double.POSITIVE_INFINITY, 0, 0));
        long tp = 0, fp = 0;
        int i = orden.length - 1;
        while (i >= 0) {
            long umbral = score[orden[i]];
            while (i >= 0 && score[orden[i]] == umbral) {
                if (positivo[orden[i]]) {
                    tp++;
                } else {
                    fp++;
                }
                i--;
            }
            puntos.add(new PuntoRoc(umbral, neg == 0 ? 0 : (double) fp / neg, pos == 0 ? 0 : (double) tp / pos));
        }
        return puntos;
    }

    private static Integer[] ordenarPorScore(long[] score) {
        Integer[] orden = new Integer[score.length];
        for (int i = 0; i < orden.length; i++) {
            orden[i] = i;
        }
        Arrays.sort(orden, Comparator.comparingLong(i -> score[i]));
        return orden;
    }

    /**
     * Intervalo de confianza del 95 % por bootstrap no paramétrico (percentiles 2,5 y 97,5). {@code metricas}
     * recibe los índices remuestreados (con reemplazo) y devuelve un vector de métricas; se calcula un
     * intervalo por componente. Con B remuestreos se toman los estadísticos de orden ⌊0,025·B⌋ y ⌈0,975·B⌉−1
     * (base 0) sobre los valores no NaN.
     */
    public static Intervalo[] bootstrap(int n, int remuestreos, long semilla, Function<int[], double[]> metricas) {
        int[] todos = new int[n];
        for (int i = 0; i < n; i++) {
            todos[i] = i;
        }
        double[] puntual = metricas.apply(todos);
        double[][] valores = new double[puntual.length][remuestreos];
        Random rnd = new Random(semilla);
        int[] idx = new int[n];
        for (int b = 0; b < remuestreos; b++) {
            for (int i = 0; i < n; i++) {
                idx[i] = rnd.nextInt(n);
            }
            double[] v = metricas.apply(idx);
            for (int m = 0; m < v.length; m++) {
                valores[m][b] = v[m];
            }
        }
        Intervalo[] ic = new Intervalo[puntual.length];
        for (int m = 0; m < puntual.length; m++) {
            double[] ordenados = Arrays.stream(valores[m]).filter(x -> !Double.isNaN(x)).sorted().toArray();
            if (ordenados.length == 0) {
                ic[m] = new Intervalo(puntual[m], Double.NaN, Double.NaN);
                continue;
            }
            int b = ordenados.length;
            int inf = (int) Math.floor(0.025 * b);
            int sup = Math.max(inf, (int) Math.ceil(0.975 * b) - 1);
            ic[m] = new Intervalo(puntual[m], ordenados[inf], ordenados[sup]);
        }
        return ic;
    }
}
