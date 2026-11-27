package ve.impulsatech.ahorramas.perfilia.dominio;

import java.text.Normalizer;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import ve.impulsatech.ahorramas.perfilia.dominio.ClasificadorPerfil.Clasificacion;
import ve.impulsatech.ahorramas.perfilia.dominio.ClasificadorPerfil.Rasgos;

/**
 * Guardrail de salida del asistente (R-23, CLAUDE.md §4.7): decide si la redacción del proveedor LLM es <b>fiel</b> a la
 * clasificación calculada por las reglas antes de mostrarla. Si no lo es, el caso de uso usa la explicación de respaldo
 * determinista. Dominio puro: sin frameworks ni punto flotante.
 *
 * <p>Cada cifra se valida contra <b>su</b> hecho (no contra un conjunto de valores) y lo ambiguo falla cerrado:
 * <ul>
 *   <li>"N % en &lt;instrumento&gt;" debe ser exactamente el porcentaje de ese instrumento en la distribución (Bs/bolívares,
 *       USD/dólares, stablecoin(s), plazo fijo).</li>
 *   <li>"N % de cada ingreso" (o "del ingreso") debe ser el porcentaje de la regla sugerida.</li>
 *   <li>Cualquier otro porcentaje (sin instrumento ni ingreso, como rendimiento, o con más de 3 dígitos) no está soportado.</li>
 *   <li>"N mes(es)" debe ser el horizonte; "N meta(s)" debe ser el número de metas activas; cualquier otro número no está soportado.</li>
 *   <li>El aviso debe negar directamente la asesoría ("no es / no constituye / no (una) asesoría"). Además se rechazan las
 *       afirmaciones de asesoría que coinciden con una <b>lista cerrada de verbos</b> ("es/son/constituye/sigue/seguir/consulta(r)…
 *       asesor…"). Esa lista tiene puntos ciegos conocidos (otros verbos o construcciones que presentan el texto como asesoría
 *       pasan; ver H-13 del ciclo 2026-11-26-s3): no es una verificación semántica. El aviso fijo {@code DISCLAIMER} se
 *       muestra siempre aparte.</li>
 * </ul>
 * Códigos estables: {@link #PERFIL_DISTINTO}, {@link #PORCENTAJE_NO_SOPORTADO}, {@link #CIFRA_NO_SOPORTADA}, {@link #SIN_AVISO},
 * {@link #POSIBLE_PII}.
 *
 * <p><b>Limitaciones declaradas</b> (no las cubre): números escritos en letras ("treinta por ciento", "medio año"),
 * afirmaciones cualitativas sin cifras ("la mayor parte en bolívares"), sinónimos de instrumentos fuera de la lista y PII
 * sin dígitos (nombres, direcciones). Es un filtro de fidelidad numérica y de perfil, no una verificación semántica.
 */
public final class VerificadorExplicacion {

    public static final String PERFIL_DISTINTO = "PERFIL_DISTINTO";
    public static final String PORCENTAJE_NO_SOPORTADO = "PORCENTAJE_NO_SOPORTADO";
    public static final String CIFRA_NO_SOPORTADA = "CIFRA_NO_SOPORTADA";
    public static final String SIN_AVISO = "SIN_AVISO";
    public static final String POSIBLE_PII = "POSIBLE_PII";

    private static final Map<String, Pattern> MENCION_PERFIL = Map.of(
            "conservador", Pattern.compile("\\bconservador(a|es|as)?\\b"),
            "moderado", Pattern.compile("\\bmoderad(o|a|os|as)\\b"),
            "dinamico", Pattern.compile("\\bdinamic(o|a|os|as)\\b"));
    /** Porcentaje con límite a la izquierda (no forma parte de otro número), coma o punto decimal, "%" o "por ciento". */
    private static final Pattern PORCENTAJE = Pattern.compile("(?<![\\d.,])(\\d+)(?:[.,](\\d{1,2}))?\\s?(?:%|por ciento)");
    /** Lo que sigue al porcentaje: "en|de|para|a (el|la|los|las)? <instrumento>". */
    private static final Pattern A_INSTRUMENTO = Pattern.compile(
            "^\\s*(?:en|de|para|a)\\s+(?:(?:el|la|los|las)\\s+)?(bs|bolivar(?:es)?|usd|dolar(?:es)?|stablecoins?|plazos? fijos?)\\b");
    private static final Pattern A_INGRESO = Pattern.compile("^\\s*(?:de\\s+(?:cada|tu|tus|su|sus)\\s+ingresos?|del\\s+ingreso|de\\s+ingresos?)\\b");
    private static final Pattern NUMERO = Pattern.compile("(?<![\\d.,])\\d+(?:[.,]\\d+)?(?![\\d])");
    private static final Pattern A_MESES = Pattern.compile("^\\s*mes(?:es)?\\b");
    private static final Pattern A_METAS = Pattern.compile("^\\s*metas?\\b");
    private static final Pattern DIGITOS_LARGOS = Pattern.compile("\\d(?:[ .\\-]?\\d){6,}");
    private static final Pattern PREFIJO_INTERNACIONAL = Pattern.compile("\\+\\s?\\d");
    /** Negación directa de la asesoría, en la misma frase. */
    private static final Pattern AVISO = Pattern.compile("\\bno\\s+(?:(?:es|constituye|representa)\\s+)?(?:una\\s+|un\\s+)?asesor(?:ia|amiento)\\b");
    /** El texto se presenta como asesoría (se busca después de quitar las negaciones válidas). */
    private static final Pattern ASESORIA_AFIRMADA = Pattern.compile(
            "\\b(?:es|son|constituye|sigue|seguir|sigas|consulta|consultar|consultes)\\s+(?:a\\s+)?(?:(?:una|un|esta|este|la|el|tu|nuestra|nuestro)\\s+)?asesor");

    private VerificadorExplicacion() {
    }

    public record Resultado(boolean fiel, List<String> hallazgos) {
        public Resultado {
            hallazgos = List.copyOf(hallazgos);
        }
    }

    public static Resultado verificar(Clasificacion c, Rasgos r, String texto) {
        Set<String> hallazgos = new LinkedHashSet<>();
        if (texto == null || texto.isBlank()) {
            return new Resultado(false, List.of(PERFIL_DISTINTO, SIN_AVISO));
        }
        String t = normalizar(texto);

        if (t.indexOf('@') >= 0 || DIGITOS_LARGOS.matcher(t).find() || PREFIJO_INTERNACIONAL.matcher(t).find()) {
            hallazgos.add(POSIBLE_PII);
        }

        boolean mencionaPropio = false;
        for (var e : MENCION_PERFIL.entrySet()) {
            if (e.getValue().matcher(t).find()) {
                if (e.getKey().equals(c.perfil())) {
                    mencionaPropio = true;
                } else {
                    hallazgos.add(PERFIL_DISTINTO);
                }
            }
        }
        if (!mencionaPropio) {
            hallazgos.add(PERFIL_DISTINTO);
        }

        // Porcentajes: cada uno contra su hecho
        Map<String, Integer> porInstrumento = new LinkedHashMap<>(c.distribucionPb());
        StringBuilder resto = new StringBuilder(t);
        Matcher mp = PORCENTAJE.matcher(t);
        while (mp.find()) {
            if (!porcentajeSoportado(mp, t, porInstrumento, c.reglaSugerida().valor())) {
                hallazgos.add(PORCENTAJE_NO_SOPORTADO);
            }
            for (int i = mp.start(); i < mp.end(); i++) {
                resto.setCharAt(i, ' ');   // ya juzgado: no se vuelve a contar como cifra suelta
            }
        }
        // Otros números: solo horizonte ("N meses") o metas ("N metas")
        Matcher mn = NUMERO.matcher(resto);
        while (mn.find()) {
            if (!cifraSoportada(mn.group(), resto.substring(mn.end()), r)) {
                hallazgos.add(CIFRA_NO_SOPORTADA);
            }
        }

        if (!tieneAvisoInequivoco(t)) {
            hallazgos.add(SIN_AVISO);
        }
        return new Resultado(hallazgos.isEmpty(), List.copyOf(hallazgos));
    }

    private static boolean porcentajeSoportado(Matcher mp, String t, Map<String, Integer> distribucionPb, long reglaPb) {
        if (mp.group(1).length() > 3) {
            return false;
        }
        long pb = Long.parseLong(mp.group(1)) * 100 + centesimas(mp.group(2));
        String despues = t.substring(mp.end());
        Matcher mi = A_INSTRUMENTO.matcher(despues);
        if (mi.find()) {
            Integer esperado = distribucionPb.get(instrumento(mi.group(1)));
            return esperado != null && esperado == pb;
        }
        if (A_INGRESO.matcher(despues).find()) {
            return pb == reglaPb;
        }
        return false;   // porcentaje sin instrumento ni ingreso: ambiguo ⇒ falla cerrado
    }

    private static boolean cifraSoportada(String numero, String despues, Rasgos r) {
        if (!numero.chars().allMatch(Character::isDigit) || numero.length() > 4) {
            return false;
        }
        int n = Integer.parseInt(numero);
        if (A_MESES.matcher(despues).find()) {
            return n == r.horizonteMeses();
        }
        if (A_METAS.matcher(despues).find()) {
            return n == r.metasActivas();
        }
        return false;
    }

    private static boolean tieneAvisoInequivoco(String t) {
        Matcher m = AVISO.matcher(t);
        boolean hayAviso = false;
        StringBuilder sinNegaciones = new StringBuilder(t);
        while (m.find()) {
            hayAviso = true;
            for (int i = m.start(); i < m.end(); i++) {
                sinNegaciones.setCharAt(i, ' ');
            }
        }
        return hayAviso && !ASESORIA_AFIRMADA.matcher(sinNegaciones).find();
    }

    private static String instrumento(String palabra) {
        if (palabra.startsWith("bs") || palabra.startsWith("bolivar")) {
            return "Bs";
        }
        if (palabra.startsWith("usd") || palabra.startsWith("dolar")) {
            return "USD";
        }
        if (palabra.startsWith("stablecoin")) {
            return "stablecoin";
        }
        return "plazo fijo";
    }

    private static int centesimas(String decimales) {
        if (decimales == null) {
            return 0;
        }
        return decimales.length() == 1 ? Integer.parseInt(decimales) * 10 : Integer.parseInt(decimales);
    }

    private static String normalizar(String s) {
        return Normalizer.normalize(s.toLowerCase(Locale.ROOT), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
    }
}
