package ve.impulsatech.ahorramas.perfilia.evaluacion;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Error por grupo (plan D-05/D-06). Se compara el <b>error</b> entre grupos (criterio de igualdad de
 * oportunidades), no la tasa de resultados, porque el ingreso sí afecta legítimamente la capacidad.
 *
 * <ul>
 *   <li><b>Sobre-riesgo:</b> proporción con perfil predicho más arriesgado que el de referencia (error grave en idoneidad).</li>
 *   <li><b>Sub-clasificación:</b> proporción con perfil predicho más conservador que el de referencia (costo de oportunidad).</li>
 * </ul>
 * Las clases son ordinales: 0 conservador &lt; 1 moderado &lt; 2 dinámico.
 */
public final class AnalisisSesgo {

    private AnalisisSesgo() {
    }

    public record Grupo(String dimension, String valor, long n, double exactitud, double[] recallPorClase, long[] soportePorClase,
                        double tasaSobreRiesgo, double tasaSubClasificacion) {
    }

    public record Brecha(String dimension, String metrica, double maximo, String grupoMaximo, double minimo, String grupoMinimo, double brecha) {
    }

    public static double tasaSobreRiesgo(int[] ref, int[] pred) {
        long c = 0;
        for (int i = 0; i < ref.length; i++) {
            if (pred[i] > ref[i]) {
                c++;
            }
        }
        return ref.length == 0 ? 0 : (double) c / ref.length;
    }

    public static double tasaSubClasificacion(int[] ref, int[] pred) {
        long c = 0;
        for (int i = 0; i < ref.length; i++) {
            if (pred[i] < ref[i]) {
                c++;
            }
        }
        return ref.length == 0 ? 0 : (double) c / ref.length;
    }

    /** Un grupo por valor distinto de {@code etiquetas}, en el orden de {@code valoresOrdenados}. */
    public static List<Grupo> porGrupo(String dimension, String[] etiquetas, List<String> valoresOrdenados, int[] ref, int[] pred, int k) {
        List<Grupo> grupos = new ArrayList<>();
        for (String valor : valoresOrdenados) {
            List<Integer> idx = new ArrayList<>();
            for (int i = 0; i < etiquetas.length; i++) {
                if (etiquetas[i].equals(valor)) {
                    idx.add(i);
                }
            }
            int[] r = idx.stream().mapToInt(i -> ref[i]).toArray();
            int[] p = idx.stream().mapToInt(i -> pred[i]).toArray();
            long[][] m = MetricasClasificacion.matriz(r, p, k);
            var res = MetricasClasificacion.resumen(m);
            double[] recall = new double[k];
            long[] soporte = new long[k];
            for (int c = 0; c < k; c++) {
                recall[c] = res.porClase()[c].soporte() == 0 ? Double.NaN : res.porClase()[c].recall();
                soporte[c] = res.porClase()[c].soporte();
            }
            grupos.add(new Grupo(dimension, valor, r.length, r.length == 0 ? Double.NaN : res.exactitud(), recall, soporte,
                    tasaSobreRiesgo(r, p), tasaSubClasificacion(r, p)));
        }
        return grupos;
    }

    /** Brecha máx − mín por métrica entre los grupos con n &gt; 0. */
    public static List<Brecha> brechas(List<Grupo> grupos) {
        Map<String, java.util.function.ToDoubleFunction<Grupo>> metricas = new LinkedHashMap<>();
        metricas.put("exactitud", Grupo::exactitud);
        metricas.put("tasaSobreRiesgo", Grupo::tasaSobreRiesgo);
        metricas.put("tasaSubClasificacion", Grupo::tasaSubClasificacion);
        List<Brecha> brechas = new ArrayList<>();
        List<Grupo> conDatos = grupos.stream().filter(g -> g.n() > 0).toList();
        if (conDatos.isEmpty()) {
            return brechas;
        }
        for (var e : metricas.entrySet()) {
            Grupo max = conDatos.getFirst(), min = conDatos.getFirst();
            for (Grupo g : conDatos) {
                if (e.getValue().applyAsDouble(g) > e.getValue().applyAsDouble(max)) {
                    max = g;
                }
                if (e.getValue().applyAsDouble(g) < e.getValue().applyAsDouble(min)) {
                    min = g;
                }
            }
            double vMax = e.getValue().applyAsDouble(max), vMin = e.getValue().applyAsDouble(min);
            brechas.add(new Brecha(conDatos.getFirst().dimension(), e.getKey(), vMax, max.valor(), vMin, min.valor(), vMax - vMin));
        }
        return brechas;
    }
}
