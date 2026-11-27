package ve.impulsatech.ahorramas.perfilia.evaluacion;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import ve.impulsatech.ahorramas.perfilia.dominio.ClasificadorPerfil;

/**
 * Generador del dataset sintético de evaluación del clasificador de perfil ({@code gen-1.0}).
 *
 * <p><b>Verdad de referencia independiente de las reglas (plan D-01).</b> Cada persona sintética tiene
 * rasgos latentes continuos —tolerancia psicológica al riesgo {@code T}, ingreso mensual, volatilidad real
 * de sus saldos y horizonte {@code H}— de los que se deriva una capacidad financiera {@code C} y un puntaje
 * latente {@code S = wT·T + wC·C + wH·z(ln H) + ε}. El perfil de referencia sale de cortes fijos sobre
 * {@code S}. El clasificador solo ve <i>observables</i> ruidosos y discretizados (tolerancia declarada,
 * objetivo, horizonte en meses, rango de ingreso, volatilidad observada, metas), así que las métricas miden
 * qué tan bien recuperan las reglas {@code reglas-1.2} un perfil latente a partir de observables ruidosos;
 * <b>no</b> miden exactitud en el mundo real.
 *
 * <p><b>Pre-registro:</b> todos los parámetros están fijados en {@link Parametros#GEN_1_0} antes de la
 * primera ejecución. Cambiar cualquiera exige una versión nueva ({@code gen-1.1}) y reportar ambas corridas.
 *
 * <p>Reproducible: {@link Random} (algoritmo especificado por la JDK) con semilla fija y consumo secuencial
 * por fila, de modo que {@code generar(500)} produce exactamente las primeras 500 filas de {@code generar(10 000)}.
 * Sin PII: no hay campos de identidad; {@code idSintetico} es secuencial. Los montos son {@code long} en
 * céntimos (R-01); los {@code double} son variables latentes de simulación, nunca dinero.
 */
public final class GeneradorDatasetSintetico {

    public static final String[] PERFILES = {"conservador", "moderado", "dinamico"};

    /** Parámetros pre-registrados del modelo generativo. */
    public record Parametros(
            String version, long semilla, int n,
            // ingreso mensual: ln(ingresoUsdCts) ~ N(muLnIngreso, sigmaLnIngreso)
            double muLnIngreso, double sigmaLnIngreso,
            // mezcla de trabajadores: proporción informal y volatilidad real por tipo (unidades: pb, como double latente)
            double proporcionInformal, double volFormalMedia, double volFormalDe, double volInformalMedia, double volInformalDe,
            // ruido de observación del ingreso en la ventana de 30 días: ingresoObs = ingreso · exp(N(0, σ))
            double ruidoIngresoFormal, double ruidoIngresoInformal,
            // estandarización analítica de la volatilidad real (unidades: pb)
            double volZMedia, double volZDe,
            // horizonte latente: ln(H) ~ N(ln(medianaH), sigmaLnH), H ∈ [1, 120]
            double medianaHorizonteMeses, double sigmaLnHorizonte,
            // capacidad C = a·z(ln ingreso) − b·z(v*) + ε_C
            double capA, double capB, double capRuido,
            // puntaje latente S = wT·T + wC·C + wH·z(ln H) + ε_ref
            double wT, double wC, double wH, double ruidoRef,
            // cortes del perfil de referencia sobre S
            double corteConservador, double corteDinamico,
            // tolerancia declarada = discretizar(T + N(0, ruidoDeclaracion)) con cortes ±corteTolerancia
            double ruidoDeclaracion, double corteTolerancia,
            // objetivo principal: softmax de utilidades (proteger: −k·T; meta_corta: −k·zH; crecer: k·T + kH·zH)
            double kObjetivoT, double kObjetivoH,
            // ruido de observación de la volatilidad (unidades: pb)
            double ruidoVolatilidad,
            // distribución de metas activas 0..3
            double[] probMetas) {

        public static final Parametros GEN_1_0 = new Parametros(
                "gen-1.0", 20261126L, 10_000,
                Math.log(30_000), 0.8,
                0.5, 1_200, 600, 4_000, 1_500,
                0.10, 0.35,
                2_600, 1_800,
                18, 0.9,
                0.6, 0.4, 0.5,
                0.5, 0.3, 0.2, 0.3,
                -0.15, 0.55,
                0.6, 0.5,
                0.8, 0.5,
                500,
                new double[] {0.3, 0.4, 0.2, 0.1});
    }

    /** Una persona sintética: observables (lo único que ve el clasificador), latentes y perfil de referencia. */
    public record Fila(
            int idSintetico,
            // observables
            String objetivoPrincipal, int horizonteMeses, String toleranciaRiesgo, long ingresoMensualUsdCts, String rangoIngreso,
            int volatilidadSaldoPb, int metasActivas,
            // latentes
            boolean informal, double toleranciaLatente, long ingresoLatenteUsdCts, double volatilidadLatente, double horizonteLatenteMeses,
            double capacidadLatente, double puntajeLatente,
            // verdad de referencia
            String perfilReferencia) {

        public ClasificadorPerfil.Rasgos rasgos() {
            return new ClasificadorPerfil.Rasgos(objetivoPrincipal, horizonteMeses, toleranciaRiesgo, rangoIngreso, volatilidadSaldoPb, metasActivas);
        }
    }

    private GeneradorDatasetSintetico() {
    }

    public static List<Fila> generar(Parametros p) {
        return generar(p, p.n());
    }

    public static List<Fila> generar(Parametros p, int n) {
        Random rnd = new Random(p.semilla());
        List<Fila> filas = new ArrayList<>(n);
        for (int i = 1; i <= n; i++) {
            filas.add(fila(i, p, rnd));
        }
        return filas;
    }

    private static Fila fila(int id, Parametros p, Random rnd) {
        // --- latentes (orden de consumo del generador fijo: no reordenar)
        double t = rnd.nextGaussian();
        boolean informal = rnd.nextDouble() < p.proporcionInformal();
        double zIngreso = rnd.nextGaussian();
        long ingreso = Math.max(1, Math.round(Math.exp(p.muLnIngreso() + p.sigmaLnIngreso() * zIngreso)));
        double vol = informal
                ? Math.abs(p.volInformalMedia() + p.volInformalDe() * rnd.nextGaussian())
                : Math.abs(p.volFormalMedia() + p.volFormalDe() * rnd.nextGaussian());
        vol = Math.min(10_000, vol);
        double lnH = Math.log(p.medianaHorizonteMeses()) + p.sigmaLnHorizonte() * rnd.nextGaussian();
        double h = Math.min(120, Math.max(1, Math.exp(lnH)));
        double zH = (Math.log(h) - Math.log(p.medianaHorizonteMeses())) / p.sigmaLnHorizonte();
        double zV = (vol - p.volZMedia()) / p.volZDe();
        double zLnIngreso = (Math.log(ingreso) - p.muLnIngreso()) / p.sigmaLnIngreso();
        double c = p.capA() * zLnIngreso - p.capB() * zV + p.capRuido() * rnd.nextGaussian();
        double s = p.wT() * t + p.wC() * c + p.wH() * zH + p.ruidoRef() * rnd.nextGaussian();
        String referencia = s < p.corteConservador() ? "conservador" : s < p.corteDinamico() ? "moderado" : "dinamico";

        // --- observables
        double tDeclarada = t + p.ruidoDeclaracion() * rnd.nextGaussian();
        String tolerancia = tDeclarada < -p.corteTolerancia() ? "baja" : tDeclarada < p.corteTolerancia() ? "media" : "alta";
        String objetivo = objetivo(t, zH, p, rnd.nextDouble());
        int horizonte = (int) Math.min(120, Math.max(1, Math.round(h)));
        double ruidoIngreso = informal ? p.ruidoIngresoInformal() : p.ruidoIngresoFormal();
        long ingresoObs = Math.max(1, Math.round(ingreso * Math.exp(ruidoIngreso * rnd.nextGaussian())));
        int volObs = (int) Math.min(10_000, Math.max(0, Math.round(vol + p.ruidoVolatilidad() * rnd.nextGaussian())));
        int metas = metas(p.probMetas(), rnd.nextDouble());

        return new Fila(id, objetivo, horizonte, tolerancia, ingresoObs, ClasificadorPerfil.rangoIngreso(ingresoObs), volObs, metas,
                informal, t, ingreso, vol, h, c, s, referencia);
    }

    private static String objetivo(double t, double zH, Parametros p, double u) {
        double uProteger = -p.kObjetivoT() * t;
        double uMetaCorta = -p.kObjetivoH() * zH;
        double uCrecer = p.kObjetivoT() * t + p.kObjetivoH() * zH;
        double eP = Math.exp(uProteger);
        double eM = Math.exp(uMetaCorta);
        double eC = Math.exp(uCrecer);
        double total = eP + eM + eC;
        if (u < eP / total) {
            return "proteger";
        }
        return u < (eP + eM) / total ? "meta_corta" : "crecer";
    }

    private static int metas(double[] prob, double u) {
        double acumulada = 0;
        for (int k = 0; k < prob.length; k++) {
            acumulada += prob[k];
            if (u < acumulada) {
                return k;
            }
        }
        return prob.length - 1;
    }

    // ------------------------------------------------------------------------------ exportación

    public static final String CABECERA_CSV = "idSintetico,objetivoPrincipal,horizonteMeses,toleranciaRiesgo,ingresoMensualUsdCts,rangoIngreso,"
            + "volatilidadSaldoPb,metasActivas,informal,toleranciaLatente,ingresoLatenteUsdCts,volatilidadLatente,horizonteLatenteMeses,"
            + "capacidadLatente,puntajeLatente,perfilReferencia";

    /** CSV canónico (separador coma, decimales con punto y 6 cifras, fin de línea \n) usado para el SHA-256. */
    public static String csv(List<Fila> filas) {
        StringBuilder sb = new StringBuilder(filas.size() * 140).append(CABECERA_CSV).append('\n');
        for (Fila f : filas) {
            sb.append(f.idSintetico()).append(',').append(f.objetivoPrincipal()).append(',').append(f.horizonteMeses()).append(',')
                    .append(f.toleranciaRiesgo()).append(',').append(f.ingresoMensualUsdCts()).append(',').append(f.rangoIngreso()).append(',')
                    .append(f.volatilidadSaldoPb()).append(',').append(f.metasActivas()).append(',').append(f.informal()).append(',')
                    .append(d(f.toleranciaLatente())).append(',').append(f.ingresoLatenteUsdCts()).append(',').append(d(f.volatilidadLatente()))
                    .append(',').append(d(f.horizonteLatenteMeses())).append(',').append(d(f.capacidadLatente())).append(',')
                    .append(d(f.puntajeLatente())).append(',').append(f.perfilReferencia()).append('\n');
        }
        return sb.toString();
    }

    private static String d(double v) {
        return String.format(Locale.ROOT, "%.6f", v);
    }

    public static String sha256(String contenido) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(contenido.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
