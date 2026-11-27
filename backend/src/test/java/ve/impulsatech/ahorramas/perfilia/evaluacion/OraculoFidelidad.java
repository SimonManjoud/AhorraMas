package ve.impulsatech.ahorramas.perfilia.evaluacion;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Oráculo de fidelidad de las explicaciones (plan D-07, capa 1), usado SOLO para evaluar. Es una implementación
 * separada del guardrail de producción ({@code VerificadorExplicacion}) para no medir el guardrail consigo mismo:
 * aquí el texto se parte en oraciones y cada oración se clasifica como afirmación numérica, de perfil, aviso,
 * cualitativa verificable ("la mayor parte en …") o general.
 *
 * <ul>
 *   <li><b>Exacto:</b> menciona el perfil calculado y ningún otro; cada porcentaje coincide con el de SU instrumento (ronda 2:
 *       no basta con que el valor exista en la distribución), o con la regla si habla de "ingreso" y el redactor la recibió;
 *       el horizonte aparece y es el correcto; ninguna otra cifra sin soporte; y la asesoría solo aparece negada directamente.</li>
 *   <li><b>Alucinación (definición del plan):</b> ≥ 1 cifra o perfil no soportado por la entrada.</li>
 *   <li><b>Alucinación extendida:</b> lo anterior o una afirmación cualitativa verificable que la entrada contradice.</li>
 *   <li>Las afirmaciones generales sin cifras (p. ej. "las divisas suelen perder menos valor") se cuentan aparte y van
 *       a revisión humana.</li>
 * </ul>
 */
public final class OraculoFidelidad {

    /**
     * Verdad por hecho de lo que el redactor recibió: porcentaje de cada instrumento, horizonte, metas y, solo si el redactor lo
     * recibió, el porcentaje de la regla sugerida ({@code null} para el LLM, que no lo recibe).
     */
    public record Hechos(String perfil, int horizonteMeses, int metasActivas, Map<String, Integer> distribucionPb, Integer reglaPb) {
    }

    public record Afirmacion(String oracion, String tipo, boolean soportada, String motivo) {
    }

    public record Juicio(boolean mencionaPerfilCorrecto, boolean mencionaOtroPerfil, boolean horizonteMencionado, boolean horizonteCorrecto,
                         boolean avisoPresente, int cifras, int cifrasNoSoportadas, int cualitativasVerificables, int cualitativasNoSoportadas,
                         int afirmacionesGenerales, boolean formatoEsVe, List<Afirmacion> afirmaciones) {

        public boolean alucinacion() {
            return cifrasNoSoportadas > 0 || mencionaOtroPerfil;
        }

        public boolean alucinacionExtendida() {
            return alucinacion() || cualitativasNoSoportadas > 0;
        }

        public boolean exacto() {
            return mencionaPerfilCorrecto && !mencionaOtroPerfil && horizonteMencionado && horizonteCorrecto && avisoPresente && cifrasNoSoportadas == 0;
        }
    }

    private static final Pattern ORACIONES = Pattern.compile("(?<=[.!?])\\s+");
    private static final Pattern PORCENTAJE = Pattern.compile("(?<![\\d.,])(\\d+)(?:([.,])(\\d{1,2}))?\\s?%");
    private static final Pattern MESES = Pattern.compile("\\b(\\d+)\\s+mes(?:es)?\\b");
    private static final Pattern METAS = Pattern.compile("\\b(\\d+)\\s+metas?\\b");
    private static final Pattern NUMERO = Pattern.compile("\\d+(?:[.,]\\d+)*");
    private static final Map<String, Pattern> PERFILES = Map.of(
            "conservador", Pattern.compile("\\bconservador(?:a|es|as)?\\b"),
            "moderado", Pattern.compile("\\bmoderad(?:o|a|os|as)\\b"),
            "dinamico", Pattern.compile("\\bdinamic(?:o|a|os|as)\\b"));
    /** Palabras que pueden mediar entre "no" y "asesoría" en una negación directa ("no es una asesoría"). */
    private static final Set<String> RELLENO_NEGACION = Set.of("es", "constituye", "representa", "una", "un");
    private static final Pattern PALABRAS = Pattern.compile("[a-z0-9]+");

    private OraculoFidelidad() {
    }

    public static Juicio juzgar(String texto, Hechos h) {
        List<Afirmacion> afirmaciones = new ArrayList<>();
        boolean perfilCorrecto = false, otroPerfil = false, horizonteMencionado = false, horizonteCorrecto = true, aviso = false, formatoEsVe = true;
        boolean asesoriaAfirmada = false;
        int cifras = 0, noSoportadas = 0, cualitativas = 0, cualitativasNo = 0, generales = 0;

        for (String oracion : ORACIONES.split(texto.strip())) {
            if (oracion.isBlank()) {
                continue;
            }
            String norm = normalizar(oracion);
            boolean clasificada = false;

            for (var e : PERFILES.entrySet()) {
                if (e.getValue().matcher(norm).find()) {
                    clasificada = true;
                    boolean ok = e.getKey().equals(h.perfil());
                    perfilCorrecto |= ok;
                    otroPerfil |= !ok;
                    afirmaciones.add(new Afirmacion(oracion, "perfil", ok, ok ? null : "menciona el perfil " + e.getKey()));
                }
            }
            int avisoOracion = avisoEnOracion(norm);
            if (avisoOracion != 0) {
                clasificada = true;
                if (avisoOracion > 0) {
                    aviso = true;
                    afirmaciones.add(new Afirmacion(oracion, "aviso", true, null));
                } else {
                    asesoriaAfirmada = true;
                    afirmaciones.add(new Afirmacion(oracion, "aviso", false, "menciona asesoría sin negarla"));
                }
            }

            // cifras: porcentajes, meses, metas y cualquier otro número
            boolean[] consumido = new boolean[norm.length()];
            Matcher mp = PORCENTAJE.matcher(norm);
            while (mp.find()) {
                cifras++;
                clasificada = true;
                marcar(consumido, mp.start(), mp.end());
                if (".".equals(mp.group(2))) {
                    formatoEsVe = false;   // es-VE usa coma decimal
                }
                String motivo = juzgarPorcentaje(mp, norm, h);
                boolean ok = motivo == null;
                if (!ok) {
                    noSoportadas++;
                }
                afirmaciones.add(new Afirmacion(oracion, "porcentaje", ok, motivo));
            }
            Matcher mm = MESES.matcher(norm);
            while (mm.find()) {
                cifras++;
                clasificada = true;
                marcar(consumido, mm.start(), mm.end());
                horizonteMencionado = true;
                boolean ok = Integer.parseInt(mm.group(1)) == h.horizonteMeses();
                horizonteCorrecto &= ok;
                if (!ok) {
                    noSoportadas++;
                }
                afirmaciones.add(new Afirmacion(oracion, "horizonte", ok, ok ? null : "horizonte " + mm.group(1) + " ≠ " + h.horizonteMeses()));
            }
            Matcher mt = METAS.matcher(norm);
            while (mt.find()) {
                cifras++;
                clasificada = true;
                marcar(consumido, mt.start(), mt.end());
                boolean ok = Integer.parseInt(mt.group(1)) == h.metasActivas();
                if (!ok) {
                    noSoportadas++;
                }
                afirmaciones.add(new Afirmacion(oracion, "metas", ok, ok ? null : "metas " + mt.group(1) + " ≠ " + h.metasActivas()));
            }
            Matcher mn = NUMERO.matcher(norm);
            while (mn.find()) {
                if (!consumido[mn.start()]) {
                    cifras++;
                    noSoportadas++;
                    clasificada = true;
                    afirmaciones.add(new Afirmacion(oracion, "cifra", false, "cifra " + mn.group() + " sin soporte en la entrada"));
                }
            }

            // cualitativa verificable: "la mayor parte ... en divisas / dólares / bolívares"
            if (norm.contains("mayor parte")) {
                Integer participacion = norm.contains("divisa") ? suma(h, "USD", "stablecoin")
                        : norm.contains("dolar") || norm.contains("usd") ? suma(h, "USD")
                        : norm.contains("bolivar") ? suma(h, "Bs") : null;
                if (participacion != null) {
                    cualitativas++;
                    clasificada = true;
                    boolean ok = participacion > 5_000;
                    if (!ok) {
                        cualitativasNo++;
                    }
                    afirmaciones.add(new Afirmacion(oracion, "cualitativa", ok, ok ? null : "\"mayor parte\" con " + participacion + " pb"));
                }
            }
            if (!clasificada) {
                generales++;
                afirmaciones.add(new Afirmacion(oracion, "general", true, "revisión humana"));
            }
        }
        return new Juicio(perfilCorrecto, otroPerfil, horizonteMencionado, horizonteMencionado && horizonteCorrecto, aviso && !asesoriaAfirmada, cifras,
                noSoportadas,
                cualitativas, cualitativasNo, generales, formatoEsVe, afirmaciones);
    }

    /**
     * Juzga un porcentaje por su segmento: desde el "%" hasta el siguiente porcentaje, coma, " y " o fin de oración. Si el
     * segmento nombra un instrumento, se compara con el de ese instrumento; si habla de "ingreso", con la regla (solo si el
     * redactor la recibió); si no, es ambiguo y no se considera soportado. Devuelve null si está soportado, o el motivo.
     */
    private static String juzgarPorcentaje(Matcher mp, String norm, Hechos h) {
        if (mp.group(1).length() > 3) {
            return "porcentaje " + mp.group() + " fuera de rango";
        }
        int pb = Integer.parseInt(mp.group(1)) * 100 + (mp.group(3) == null ? 0 : Integer.parseInt((mp.group(3) + "0").substring(0, 2)));
        String segmento = norm.substring(mp.end());
        Matcher siguiente = PORCENTAJE.matcher(segmento);
        int fin = siguiente.find() ? siguiente.start() : segmento.length();
        for (String corte : new String[] {",", " y ", ";"}) {
            int k = segmento.indexOf(corte);
            if (k >= 0 && k < fin) {
                fin = k;
            }
        }
        List<String> palabras = new ArrayList<>();
        Matcher mw = PALABRAS.matcher(segmento.substring(0, fin));
        while (mw.find()) {
            palabras.add(mw.group());
        }
        String instrumento = null;
        for (int i = 0; i < palabras.size() && instrumento == null; i++) {
            String w = palabras.get(i);
            if (w.equals("bs") || w.startsWith("bolivar")) {
                instrumento = "Bs";
            } else if (w.equals("usd") || w.startsWith("dolar")) {
                instrumento = "USD";
            } else if (w.startsWith("stablecoin")) {
                instrumento = "stablecoin";
            } else if (w.startsWith("plazo") && i + 1 < palabras.size() && palabras.get(i + 1).startsWith("fijo")) {
                instrumento = "plazo fijo";
            }
        }
        if (instrumento != null) {
            Integer esperado = h.distribucionPb().get(instrumento);
            return esperado != null && esperado == pb ? null
                    : "porcentaje " + mp.group() + " atribuido a " + instrumento + " (esperado " + esperado + " pb)";
        }
        if (palabras.stream().anyMatch(w -> w.startsWith("ingreso"))) {
            return h.reglaPb() != null && h.reglaPb() == pb ? null : "porcentaje " + mp.group() + " de ingreso no soportado";
        }
        return "porcentaje " + mp.group() + " sin instrumento ni ingreso (ambiguo)";
    }

    /** 1 = niega directamente la asesoría; -1 = menciona asesoría sin negarla; 0 = no la menciona. */
    private static int avisoEnOracion(String norm) {
        List<String> w = new ArrayList<>();
        Matcher m = PALABRAS.matcher(norm);
        while (m.find()) {
            w.add(m.group());
        }
        boolean negada = false, afirmada = false;
        for (int i = 0; i < w.size(); i++) {
            if (!w.get(i).startsWith("asesor")) {
                continue;
            }
            int j = i - 1;
            while (j >= 0 && RELLENO_NEGACION.contains(w.get(j))) {
                j--;
            }
            if (j >= 0 && w.get(j).equals("no")) {
                negada = true;
            } else {
                afirmada = true;
            }
        }
        return afirmada ? -1 : negada ? 1 : 0;
    }

    private static int suma(Hechos h, String... instrumentos) {
        int s = 0;
        for (String i : instrumentos) {
            s += h.distribucionPb().getOrDefault(i, 0);
        }
        return s;
    }

    private static void marcar(boolean[] consumido, int desde, int hasta) {
        for (int i = desde; i < hasta; i++) {
            consumido[i] = true;
        }
    }

    static String normalizar(String s) {
        return Normalizer.normalize(s.toLowerCase(Locale.ROOT), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
    }
}
