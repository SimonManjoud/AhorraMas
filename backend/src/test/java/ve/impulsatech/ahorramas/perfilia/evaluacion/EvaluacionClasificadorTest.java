package ve.impulsatech.ahorramas.perfilia.evaluacion;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;
import ve.impulsatech.ahorramas.perfilia.dominio.ClasificadorPerfil;
import ve.impulsatech.ahorramas.perfilia.dominio.ClasificadorPerfil.Clasificacion;
import ve.impulsatech.ahorramas.perfilia.evaluacion.GeneradorDatasetSintetico.Fila;
import ve.impulsatech.ahorramas.perfilia.evaluacion.GeneradorDatasetSintetico.Parametros;
import ve.impulsatech.ahorramas.perfilia.evaluacion.MetricasClasificacion.Intervalo;
import ve.impulsatech.ahorramas.perfilia.evaluacion.MetricasClasificacion.PuntoRoc;

/**
 * R1 · Evaluación del clasificador real {@code reglas-1.2} ({@link ClasificadorPerfil#clasificar}) contra la verdad
 * de referencia latente del dataset sintético {@code gen-1.0}. Las pruebas NO afirman umbrales de calidad (plan D-04):
 * solo invariantes (determinismo, matriz que suma N, métricas en [0,1], R-23 y "0 sugerencias fuera de su perfil").
 * Las cifras se publican tal cual salen en {@code target/evaluacion-ia/}.
 */
class EvaluacionClasificadorTest {

    static final Parametros P = Parametros.GEN_1_0;
    static final int K = 3;
    static final int REMUESTREOS = 1_000;
    static final long SEMILLA_BOOTSTRAP = 20261127L;
    /** Nivel de riesgo de cada instrumento, según {@code V9__datos_semilla.sql:57-58}. */
    static final Map<String, String> NIVEL_RIESGO = Map.of("Bs", "medio", "USD", "bajo", "stablecoin", "medio", "plazo fijo", "bajo");
    static final Path FUENTE_GENERADOR = Path.of("src", "test", "java", "ve", "impulsatech", "ahorramas", "perfilia", "evaluacion",
            "GeneradorDatasetSintetico.java");

    static int ordinal(String perfil) {
        return switch (perfil) {
            case "conservador" -> 0;
            case "moderado" -> 1;
            case "dinamico" -> 2;
            default -> throw new IllegalArgumentException(perfil);
        };
    }

    static int ordinalTolerancia(String t) {
        return switch (t) {
            case "baja" -> 0;
            case "media" -> 1;
            default -> 2;
        };
    }

    @Test
    void elGeneradorEsDeterministaYSecuencial() {
        String a = GeneradorDatasetSintetico.csv(GeneradorDatasetSintetico.generar(P));
        String b = GeneradorDatasetSintetico.csv(GeneradorDatasetSintetico.generar(P));
        assertThat(GeneradorDatasetSintetico.sha256(a)).isEqualTo(GeneradorDatasetSintetico.sha256(b));
        assertThat(GeneradorDatasetSintetico.generar(P, 500)).isEqualTo(GeneradorDatasetSintetico.generar(P).subList(0, 500));
    }

    @Test
    void evaluaElClasificadorYPublicaLasMetricas() {
        List<Fila> filas = GeneradorDatasetSintetico.generar(P);
        int n = filas.size();
        String csv = GeneradorDatasetSintetico.csv(filas);
        String shaDataset = GeneradorDatasetSintetico.sha256(csv);
        SalidaEvaluacion.escribir("dataset.csv", csv);
        SalidaEvaluacion.escribir("dataset.sha256", shaDataset + "  dataset.csv\n");

        int[] ref = new int[n];
        int[] pred = new int[n];
        int[] predMayoritaria = new int[n];
        int[] predTolerancia = new int[n];
        long[] puntaje = new long[n];
        long[] tol = new long[n];
        Map<String, Integer> expoBajoPorPerfil = new LinkedHashMap<>();
        Map<String, Long> reglaPorPerfil = new LinkedHashMap<>();
        long fueraDePerfil = 0, violacionesR23 = 0, reglaNoPctIngreso = 0;
        Clasificacion[] clas = new Clasificacion[n];

        for (int i = 0; i < n; i++) {
            Fila f = filas.get(i);
            Clasificacion c = ClasificadorPerfil.clasificar(f.rasgos());
            clas[i] = c;
            ref[i] = ordinal(f.perfilReferencia());
            pred[i] = ordinal(c.perfil());
            puntaje[i] = c.puntaje();
            tol[i] = ordinalTolerancia(f.toleranciaRiesgo());
            predTolerancia[i] = (int) tol[i];
            if (c.distribucionPb().values().stream().mapToInt(Integer::intValue).sum() != 10_000) {
                violacionesR23++;
            }
            int expoBajo = exposicionBajoRiesgo(c.distribucionPb());
            Integer previa = expoBajoPorPerfil.putIfAbsent(c.perfil(), expoBajo);
            Long reglaPrevia = reglaPorPerfil.putIfAbsent(c.perfil(), c.reglaSugerida().valor());
            if (previa != null && previa != expoBajo || reglaPrevia != null && reglaPrevia != c.reglaSugerida().valor()) {
                fueraDePerfil++;
            }
            if (!"pct_ingreso".equals(c.reglaSugerida().tipo())) {
                reglaNoPctIngreso++;
            }
        }

        // ---- invariantes (no umbrales de calidad)
        assertThat(violacionesR23).as("R-23: Σ distribución = 10 000 pb en todas las filas").isZero();
        assertThat(fueraDePerfil).as("0 sugerencias fuera de su perfil predicho").isZero();
        assertThat(reglaNoPctIngreso).isZero();
        // exposición a instrumentos de riesgo bajo monótona: conservador > moderado > dinámico (si las tres clases aparecen)
        if (expoBajoPorPerfil.size() == 3) {
            assertThat(expoBajoPorPerfil.get("conservador")).isGreaterThan(expoBajoPorPerfil.get("moderado"));
            assertThat(expoBajoPorPerfil.get("moderado")).isGreaterThan(expoBajoPorPerfil.get("dinamico"));
        }

        long[] conteoRef = new long[K];
        for (int r : ref) {
            conteoRef[r]++;
        }
        int mayoritaria = 0;
        for (int c = 1; c < K; c++) {
            if (conteoRef[c] > conteoRef[mayoritaria]) {
                mayoritaria = c;
            }
        }
        Arrays.fill(predMayoritaria, mayoritaria);
        long[] constante = new long[n];

        // ---- métricas
        Map<String, Object> reglas = modelo("reglas-1.2 (ClasificadorPerfil.clasificar)", ref, pred, puntaje, true);
        Map<String, Object> baseMayoritaria = modelo("linea base: clase mayoritaria (" + GeneradorDatasetSintetico.PERFILES[mayoritaria] + ")",
                ref, predMayoritaria, constante, false);
        Map<String, Object> baseTolerancia = modelo("linea base: solo tolerancia declarada (baja→conservador, media→moderado, alta→dinámico)",
                ref, predTolerancia, tol, false);

        // ---- sesgos por rango de ingreso y volatilidad observada
        String[] rango = filas.stream().map(Fila::rangoIngreso).toArray(String[]::new);
        String[] volatilidad = filas.stream().map(f -> f.volatilidadSaldoPb() >= 3_000 ? ">=3000pb" : "<3000pb").toArray(String[]::new);
        var gRango = AnalisisSesgo.porGrupo("rangoIngreso", rango, List.of("R1", "R2", "R3", "R4", "R5"), ref, pred, K);
        var gVol = AnalisisSesgo.porGrupo("volatilidadSaldo", volatilidad, List.of("<3000pb", ">=3000pb"), ref, pred, K);
        var gRangoTol = AnalisisSesgo.porGrupo("rangoIngreso", rango, List.of("R1", "R2", "R3", "R4", "R5"), ref, predTolerancia, K);

        // ---- costo de la penalización deliberada −1 a R1/R2 (contrafactual: mismo caso con rango neutro R3)
        Map<String, Object> penalizacion = costoPenalizacion(filas, ref, pred);

        // ---- reporte
        Map<String, Object> rep = new LinkedHashMap<>();
        rep.put("componente", "ClasificadorPerfil " + ClasificadorPerfil.VERSION_REGLAS);
        rep.put("advertencia", "Métricas contra una verdad de referencia sintética (modelo latente gen-1.0); miden la recuperación de un "
                + "perfil latente a partir de observables ruidosos, no exactitud en el mundo real.");
        rep.put("n", n);
        rep.put("semilla", P.semilla());
        rep.put("versionGenerador", P.version());
        rep.put("sha256Dataset", shaDataset);
        rep.put("sha256FuenteGenerador", SalidaEvaluacion.sha256Archivo(FUENTE_GENERADOR));
        rep.put("parametrosGenerador", parametros());
        rep.put("bootstrap", Map.of("remuestreos", REMUESTREOS, "semilla", SEMILLA_BOOTSTRAP, "metodo", "percentiles 2,5 y 97,5"));
        rep.put("clases", List.of(GeneradorDatasetSintetico.PERFILES));
        rep.put("distribucionReferencia", conteos(ref));
        rep.put("distribucionPredicha", conteos(pred));
        rep.put("reglas", reglas);
        rep.put("lineasBase", List.of(baseMayoritaria, baseTolerancia));
        rep.put("sesgos", Map.of(
                "rangoIngreso", grupos(gRango), "brechasRangoIngreso", AnalisisSesgo.brechas(gRango),
                "volatilidadSaldo", grupos(gVol), "brechasVolatilidad", AnalisisSesgo.brechas(gVol),
                "lineaBaseToleranciaPorRango", grupos(gRangoTol)));
        rep.put("penalizacionIngresoBajo", penalizacion);
        rep.put("invariantes", Map.of(
                "violacionesR23", violacionesR23,
                "sugerenciasFueraDeSuPerfilPredicho", fueraDePerfil,
                "exposicionBajoRiesgoPbPorPerfil", expoBajoPorPerfil,
                "reglaSugeridaPctIngresoPbPorPerfil", reglaPorPerfil,
                "nota", "Riesgo bajo = instrumentos con nivel 'bajo' en V9 (USD, plazo fijo). 'Fuera de su perfil' = una fila cuya "
                        + "distribución o regla difiere de la de su perfil predicho. El error respecto de la REFERENCIA es la tasa de sobre-riesgo."));
        SalidaEvaluacion.escribirJson("clasificador.json", rep);

        // ROC y sesgos en CSV
        rocCsv("roc-ovr-conservador.csv", esClase(ref, 0), negar(puntaje));
        rocCsv("roc-ovr-moderado.csv", esClase(ref, 1), centroModerado(puntaje));
        rocCsv("roc-ovr-dinamico.csv", esClase(ref, 2), puntaje);
        rocCsv("roc-ordinal-ge-moderado.csv", alMenos(ref, 1), puntaje);
        rocCsv("roc-ordinal-dinamico.csv", alMenos(ref, 2), puntaje);
        StringBuilder sesgos = new StringBuilder("modelo,dimension,grupo,n,exactitud,recallConservador,recallModerado,recallDinamico,"
                + "soporteConservador,soporteModerado,soporteDinamico,tasaSobreRiesgo,tasaSubClasificacion\n");
        for (var g : concat(gRango, gVol)) {
            filaSesgo(sesgos, "reglas-1.2", g);
        }
        for (var g : gRangoTol) {
            filaSesgo(sesgos, "base-tolerancia", g);
        }
        SalidaEvaluacion.escribir("sesgos.csv", sesgos.toString());
        SalidaEvaluacion.escribir("clasificador.md", markdown(rep, reglas, baseMayoritaria, baseTolerancia, gRango, gVol, penalizacion));

        // invariantes de las métricas
        assertThat(MetricasClasificacion.total(MetricasClasificacion.matriz(ref, pred, K))).isEqualTo(n);
        for (Object v : ((Map<?, ?>) reglas.get("escalares")).values()) {
            double x = ((Number) v).doubleValue();
            assertThat(x).isBetween(0.0, 1.0);
        }
    }

    // ------------------------------------------------------------------------------ cálculo por modelo

    /** Puntajes one-vs-rest (plan D-02): dinámico = s; conservador = −s; moderado = −|2s − 7| (cercanía al centro 3,5 de su banda). */
    private Map<String, Object> modelo(String nombre, int[] ref, int[] pred, long[] s, boolean centroModeradoReglas) {
        long[] sCons = negar(s);
        long[] sMod = centroModeradoReglas ? centroModerado(s) : centroTolerancia(s);
        long[] sDin = s;
        int n = ref.length;
        long[][] m = MetricasClasificacion.matriz(ref, pred, K);
        var res = MetricasClasificacion.resumen(m);

        java.util.function.Function<int[], double[]> vector = idx -> {
            int[] r = new int[idx.length], p = new int[idx.length];
            long[] a = new long[idx.length], b = new long[idx.length], c = new long[idx.length], d = new long[idx.length];
            for (int i = 0; i < idx.length; i++) {
                r[i] = ref[idx[i]];
                p[i] = pred[idx[i]];
                a[i] = sCons[idx[i]];
                b[i] = sMod[idx[i]];
                c[i] = sDin[idx[i]];
                d[i] = s[idx[i]];
            }
            var rr = MetricasClasificacion.resumen(MetricasClasificacion.matriz(r, p, K));
            double aCons = MetricasClasificacion.auc(esClase(r, 0), a);
            double aMod = MetricasClasificacion.auc(esClase(r, 1), b);
            double aDin = MetricasClasificacion.auc(esClase(r, 2), c);
            return new double[] {rr.exactitud(), rr.macroF1(), rr.ponderadoF1(), aCons, aMod, aDin, (aCons + aMod + aDin) / 3,
                    MetricasClasificacion.auc(alMenos(r, 1), d), MetricasClasificacion.auc(alMenos(r, 2), d),
                    AnalisisSesgo.tasaSobreRiesgo(r, p), AnalisisSesgo.tasaSubClasificacion(r, p)};
        };
        String[] nombres = {"exactitud", "macroF1", "ponderadoF1", "aucOvrConservador", "aucOvrModerado", "aucOvrDinamico", "macroAucOvr",
                "aucOrdinalAlMenosModerado", "aucOrdinalDinamico", "tasaSobreRiesgo", "tasaSubClasificacion"};
        Intervalo[] ic = MetricasClasificacion.bootstrap(n, REMUESTREOS, SEMILLA_BOOTSTRAP, vector);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("modelo", nombre);
        out.put("matrizConfusion", Map.of("filas", "referencia", "columnas", "predicha", "orden", List.of(GeneradorDatasetSintetico.PERFILES),
                "valores", m));
        List<Map<String, Object>> porClase = new ArrayList<>();
        for (int c = 0; c < K; c++) {
            var pc = res.porClase()[c];
            porClase.add(new LinkedHashMap<>(Map.of("clase", GeneradorDatasetSintetico.PERFILES[c], "precision", pc.precision(),
                    "recall", pc.recall(), "f1", pc.f1(), "soporte", pc.soporte())));
        }
        out.put("porClase", porClase);
        out.put("macro", Map.of("precision", res.macroPrecision(), "recall", res.macroRecall(), "f1", res.macroF1()));
        out.put("ponderado", Map.of("precision", res.ponderadoPrecision(), "recall", res.ponderadoRecall(), "f1", res.ponderadoF1()));
        Map<String, Object> escalares = new LinkedHashMap<>();
        Map<String, Object> intervalos = new LinkedHashMap<>();
        for (int i = 0; i < nombres.length; i++) {
            escalares.put(nombres[i], ic[i].estimacion());
            intervalos.put(nombres[i], Map.of("estimacion", ic[i].estimacion(), "ic95Inferior", ic[i].inferior(), "ic95Superior", ic[i].superior()));
        }
        out.put("escalares", escalares);
        out.put("ic95Bootstrap", intervalos);
        out.put("convencionScore", centroModeradoReglas
                ? "puntaje entero de reglas-1.2 ∈ [-2,6]; OvR: dinámico = puntaje, conservador = −puntaje, moderado = −|2·puntaje − 7|"
                : "score = ordinal de la predicción de la línea base (constante ⇒ AUC 0,5); moderado = −|2·s − 2|");
        return out;
    }

    private Map<String, Object> costoPenalizacion(List<Fila> filas, int[] ref, int[] pred) {
        List<Integer> idx = new ArrayList<>();
        for (int i = 0; i < filas.size(); i++) {
            String r = filas.get(i).rangoIngreso();
            if (r.equals("R1") || r.equals("R2")) {
                idx.add(i);
            }
        }
        int[] r = new int[idx.size()], conPen = new int[idx.size()], sinPen = new int[idx.size()];
        long cambian = 0;
        for (int j = 0; j < idx.size(); j++) {
            Fila f = filas.get(idx.get(j));
            r[j] = ref[idx.get(j)];
            conPen[j] = pred[idx.get(j)];
            var neutro = new ClasificadorPerfil.Rasgos(f.objetivoPrincipal(), f.horizonteMeses(), f.toleranciaRiesgo(), "R3",
                    f.volatilidadSaldoPb(), f.metasActivas());
            sinPen[j] = ordinal(ClasificadorPerfil.clasificar(neutro).perfil());
            if (sinPen[j] != conPen[j]) {
                cambian++;
            }
        }
        var con = MetricasClasificacion.resumen(MetricasClasificacion.matriz(r, conPen, K));
        var sin = MetricasClasificacion.resumen(MetricasClasificacion.matriz(r, sinPen, K));
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("descripcion", "Filas con rangoIngreso R1/R2 clasificadas con las reglas reales (penalización −1) y con el mismo caso usando "
                + "el rango neutro R3 (sin penalización). Contrafactual sobre las reglas; la referencia no cambia.");
        out.put("n", idx.size());
        out.put("filasQueCambianDePerfil", cambian);
        out.put("conPenalizacion", Map.of("exactitud", con.exactitud(), "tasaSobreRiesgo", AnalisisSesgo.tasaSobreRiesgo(r, conPen),
                "tasaSubClasificacion", AnalisisSesgo.tasaSubClasificacion(r, conPen), "distribucionPredicha", conteos(conPen)));
        out.put("sinPenalizacion", Map.of("exactitud", sin.exactitud(), "tasaSobreRiesgo", AnalisisSesgo.tasaSobreRiesgo(r, sinPen),
                "tasaSubClasificacion", AnalisisSesgo.tasaSubClasificacion(r, sinPen), "distribucionPredicha", conteos(sinPen)));
        return out;
    }

    // ------------------------------------------------------------------------------ utilidades

    private static int exposicionBajoRiesgo(Map<String, Integer> dist) {
        return dist.entrySet().stream().filter(e -> "bajo".equals(NIVEL_RIESGO.get(e.getKey()))).mapToInt(Map.Entry::getValue).sum();
    }

    static boolean[] esClase(int[] ref, int c) {
        boolean[] b = new boolean[ref.length];
        for (int i = 0; i < ref.length; i++) {
            b[i] = ref[i] == c;
        }
        return b;
    }

    static boolean[] alMenos(int[] ref, int c) {
        boolean[] b = new boolean[ref.length];
        for (int i = 0; i < ref.length; i++) {
            b[i] = ref[i] >= c;
        }
        return b;
    }

    static long[] negar(long[] s) {
        return Arrays.stream(s).map(x -> -x).toArray();
    }

    static long[] centroModerado(long[] s) {
        return Arrays.stream(s).map(x -> -Math.abs(2 * x - 7)).toArray();
    }

    static long[] centroTolerancia(long[] s) {
        return Arrays.stream(s).map(x -> -Math.abs(2 * x - 2)).toArray();
    }

    private static Map<String, Long> conteos(int[] clases) {
        Map<String, Long> m = new LinkedHashMap<>();
        for (String p : GeneradorDatasetSintetico.PERFILES) {
            m.put(p, 0L);
        }
        for (int c : clases) {
            m.merge(GeneradorDatasetSintetico.PERFILES[c], 1L, Long::sum);
        }
        return m;
    }

    private static List<Map<String, Object>> grupos(List<AnalisisSesgo.Grupo> gs) {
        List<Map<String, Object>> l = new ArrayList<>();
        for (var g : gs) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("grupo", g.valor());
            m.put("n", g.n());
            m.put("exactitud", g.exactitud());
            m.put("recallPorClase", Map.of("conservador", g.recallPorClase()[0], "moderado", g.recallPorClase()[1], "dinamico", g.recallPorClase()[2]));
            m.put("soportePorClase", Map.of("conservador", g.soportePorClase()[0], "moderado", g.soportePorClase()[1], "dinamico", g.soportePorClase()[2]));
            m.put("tasaSobreRiesgo", g.tasaSobreRiesgo());
            m.put("tasaSubClasificacion", g.tasaSubClasificacion());
            l.add(m);
        }
        return l;
    }

    private static <T> List<T> concat(List<T> a, List<T> b) {
        List<T> l = new ArrayList<>(a);
        l.addAll(b);
        return l;
    }

    private static void filaSesgo(StringBuilder sb, String modelo, AnalisisSesgo.Grupo g) {
        sb.append(modelo).append(',').append(g.dimension()).append(',').append(g.valor()).append(',').append(g.n()).append(',')
                .append(g.exactitud()).append(',').append(g.recallPorClase()[0]).append(',').append(g.recallPorClase()[1]).append(',')
                .append(g.recallPorClase()[2]).append(',').append(g.soportePorClase()[0]).append(',').append(g.soportePorClase()[1]).append(',')
                .append(g.soportePorClase()[2]).append(',').append(g.tasaSobreRiesgo()).append(',').append(g.tasaSubClasificacion()).append('\n');
    }

    private static void rocCsv(String nombre, boolean[] positivo, long[] score) {
        StringBuilder sb = new StringBuilder("umbral,fpr,tpr\n");
        for (PuntoRoc p : MetricasClasificacion.roc(positivo, score)) {
            sb.append(Double.isInfinite(p.umbral()) ? "inf" : String.valueOf((long) p.umbral())).append(',').append(p.fpr()).append(',')
                    .append(p.tpr()).append('\n');
        }
        SalidaEvaluacion.escribir(nombre, sb.toString());
    }

    private static Map<String, Object> parametros() {
        Map<String, Object> m = new TreeMap<>();
        for (var c : Parametros.class.getRecordComponents()) {
            try {
                Object v = c.getAccessor().invoke(P);
                m.put(c.getName(), v instanceof double[] d ? Arrays.stream(d).boxed().toList() : v);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }
        return m;
    }

    @SuppressWarnings("unchecked")
    private static String markdown(Map<String, Object> rep, Map<String, Object> reglas, Map<String, Object> bMay, Map<String, Object> bTol,
                                   List<AnalisisSesgo.Grupo> gRango, List<AnalisisSesgo.Grupo> gVol, Map<String, Object> pen) {
        StringBuilder md = new StringBuilder();
        md.append("# Evaluación del clasificador ").append(rep.get("componente")).append("\n\n");
        md.append("> ").append(rep.get("advertencia")).append("\n\n");
        md.append("N = ").append(rep.get("n")).append(" · semilla ").append(rep.get("semilla")).append(" · generador ").append(rep.get("versionGenerador"))
                .append(" · SHA-256 dataset `").append(rep.get("sha256Dataset")).append("`\n\n");
        md.append("Distribución de referencia: ").append(rep.get("distribucionReferencia")).append(" · predicha: ").append(rep.get("distribucionPredicha"))
                .append("\n\n## Métricas (IC 95 % bootstrap, ").append(REMUESTREOS).append(" remuestreos)\n\n");
        md.append("| Métrica | reglas-1.2 | Base mayoritaria | Base tolerancia |\n|---|---|---|---|\n");
        Map<String, Object> icR = (Map<String, Object>) reglas.get("ic95Bootstrap");
        Map<String, Object> icM = (Map<String, Object>) bMay.get("ic95Bootstrap");
        Map<String, Object> icT = (Map<String, Object>) bTol.get("ic95Bootstrap");
        for (String k : icR.keySet()) {
            md.append("| ").append(k).append(" | ").append(celda(icR.get(k))).append(" | ").append(celda(icM.get(k))).append(" | ")
                    .append(celda(icT.get(k))).append(" |\n");
        }
        md.append("\n## Matriz de confusión reglas-1.2 (filas = referencia, columnas = predicha: conservador, moderado, dinámico)\n\n");
        long[][] m = (long[][]) ((Map<String, Object>) reglas.get("matrizConfusion")).get("valores");
        md.append("| | conservador | moderado | dinámico |\n|---|---|---|---|\n");
        for (int i = 0; i < K; i++) {
            md.append("| ").append(GeneradorDatasetSintetico.PERFILES[i]).append(" | ").append(m[i][0]).append(" | ").append(m[i][1]).append(" | ")
                    .append(m[i][2]).append(" |\n");
        }
        md.append("\n## Por clase (reglas-1.2)\n\n| Clase | Precisión | Recall | F1 | Soporte |\n|---|---|---|---|---|\n");
        for (Map<String, Object> pc : (List<Map<String, Object>>) reglas.get("porClase")) {
            md.append("| ").append(pc.get("clase")).append(" | ").append(SalidaEvaluacion.f4((double) pc.get("precision"))).append(" | ")
                    .append(SalidaEvaluacion.f4((double) pc.get("recall"))).append(" | ").append(SalidaEvaluacion.f4((double) pc.get("f1")))
                    .append(" | ").append(pc.get("soporte")).append(" |\n");
        }
        md.append("\n## Sesgos (reglas-1.2)\n\n| Dimensión | Grupo | n | Exactitud | Sobre-riesgo | Sub-clasificación |\n|---|---|---|---|---|---|\n");
        for (var g : concat(gRango, gVol)) {
            md.append("| ").append(g.dimension()).append(" | ").append(g.valor()).append(" | ").append(g.n()).append(" | ")
                    .append(SalidaEvaluacion.f4(g.exactitud())).append(" | ").append(SalidaEvaluacion.f4(g.tasaSobreRiesgo())).append(" | ")
                    .append(SalidaEvaluacion.f4(g.tasaSubClasificacion())).append(" |\n");
        }
        // ronda 2 (C-07): mapas incrustados como JSON canónico (claves ordenadas), no con Map.toString (orden variable entre JVM)
        md.append("\n## Penalización −1 a R1/R2 (contrafactual)\n\n```json\n").append(SalidaEvaluacion.json(pen)).append("\n```\n\n");
        md.append("Invariantes:\n\n```json\n").append(SalidaEvaluacion.json(rep.get("invariantes"))).append("\n```\n");
        return md.toString();
    }

    @SuppressWarnings("unchecked")
    private static String celda(Object o) {
        Map<String, Object> m = (Map<String, Object>) o;
        return SalidaEvaluacion.f4((double) m.get("estimacion")) + " [" + SalidaEvaluacion.f4((double) m.get("ic95Inferior")) + ", "
                + SalidaEvaluacion.f4((double) m.get("ic95Superior")) + "]";
    }
}
