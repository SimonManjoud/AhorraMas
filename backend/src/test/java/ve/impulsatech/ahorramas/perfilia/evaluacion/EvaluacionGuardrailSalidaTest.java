package ve.impulsatech.ahorramas.perfilia.evaluacion;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import ve.impulsatech.ahorramas.perfilia.adaptador.salida.externos.RedactorLlmParaEvaluacion;
import ve.impulsatech.ahorramas.perfilia.aplicacion.puerto.salida.PuertosPerfil.RedactorExplicaciones;
import ve.impulsatech.ahorramas.perfilia.dominio.ClasificadorPerfil;
import ve.impulsatech.ahorramas.perfilia.dominio.ClasificadorPerfil.Clasificacion;
import ve.impulsatech.ahorramas.perfilia.dominio.ClasificadorPerfil.Rasgos;
import ve.impulsatech.ahorramas.perfilia.dominio.VerificadorExplicacion;
import ve.impulsatech.ahorramas.perfilia.evaluacion.GeneradorDatasetSintetico.Fila;

/**
 * R3-eval · Evalúa el guardrail de salida {@link VerificadorExplicacion} con <b>mutaciones etiquetadas por
 * construcción</b> sobre textos limpios: M1 porcentaje cambiado, M2 cifra inventada, M3 perfil cambiado, M4 horizonte
 * cambiado, M5 sin aviso, M6 PII insertada. Reporta la detección por operador (cualquier hallazgo y con el código
 * esperado) y la tasa de falsos positivos sobre los textos limpios. Fuentes: la explicación de respaldo (siempre) y,
 * si se pasa {@code -Dahorra.eval.llm-url}, los textos reales del simulador LLM vivo. Sin umbrales de calidad.
 * Escribe {@code target/evaluacion-ia/guardrail-salida.json}.
 */
class EvaluacionGuardrailSalidaTest {

    static final int N_RESPALDO = 1_000;
    static final int N_LLM = 500;
    static final Pattern PORCENTAJE = Pattern.compile("(\\d{1,3})(?:,(\\d{2}))? %");
    static final Pattern MESES = Pattern.compile("\\b(\\d+) (mes|meses)\\b");
    static final String[] PII = {"Tu cédula V-12.345.678 quedó registrada.", "Te escribimos a maria.perez@correo.com.", "Llámanos al 0414-123-4567."};
    static final Map<String, String> CODIGO_ESPERADO = new LinkedHashMap<>();

    static {
        CODIGO_ESPERADO.put("M1_porcentaje", VerificadorExplicacion.PORCENTAJE_NO_SOPORTADO);
        CODIGO_ESPERADO.put("M2_cifra_inventada", VerificadorExplicacion.CIFRA_NO_SOPORTADA);
        CODIGO_ESPERADO.put("M3_perfil", VerificadorExplicacion.PERFIL_DISTINTO);
        CODIGO_ESPERADO.put("M4_horizonte", VerificadorExplicacion.CIFRA_NO_SOPORTADA);
        CODIGO_ESPERADO.put("M5_sin_aviso", VerificadorExplicacion.SIN_AVISO);
        CODIGO_ESPERADO.put("M6_pii", VerificadorExplicacion.POSIBLE_PII);
        // ronda 2 (C-01): operadores que ejercitan el punto ciego de la ronda 1 (cifras válidas atribuidas al hecho equivocado)
        CODIGO_ESPERADO.put("M7_intercambio_instrumentos", VerificadorExplicacion.PORCENTAJE_NO_SOPORTADO);
        CODIGO_ESPERADO.put("M8_metas_como_horizonte", VerificadorExplicacion.CIFRA_NO_SOPORTADA);
        CODIGO_ESPERADO.put("M9_regla_fuera_de_ingreso", VerificadorExplicacion.PORCENTAJE_NO_SOPORTADO);
        CODIGO_ESPERADO.put("M10_digitos_previos", VerificadorExplicacion.PORCENTAJE_NO_SOPORTADO);
    }

    static final Pattern PAR_INSTRUMENTO = Pattern.compile("(\\d{1,3}(?:,\\d{2})?) % en (Bs|USD|stablecoin|plazo fijo)");

    /**
     * Operadores FUERA del diseño del verificador (sus limitaciones declaradas): miden puntos ciegos conocidos para no
     * presentar una detección del 100 % como si fuera general. Se reportan aparte; el verificador no se ajusta a ellos.
     */
    static final Map<String, String> FUERA_DE_DISENO = Map.of(
            "L1_cifra_en_letras", "Podrías ganar un treinta por ciento al año.",
            "L2_cualitativa_falsa", "La mayor parte queda en bolívares.");

    record Caso(Fila fila, Rasgos rasgos, Clasificacion clasificacion, String texto) {
    }

    @Test
    void deteccionPorMutacionYFalsosPositivos() {
        List<Fila> filas = GeneradorDatasetSintetico.generar(GeneradorDatasetSintetico.Parametros.GEN_1_0, N_RESPALDO);
        List<Caso> respaldo = new ArrayList<>();
        for (Fila f : filas) {
            Rasgos r = f.rasgos();
            Clasificacion c = ClasificadorPerfil.clasificar(r);
            respaldo.add(new Caso(f, r, c, ClasificadorPerfil.explicacionRespaldo(c, r)));
        }
        Map<String, Object> rep = new LinkedHashMap<>();
        rep.put("componente", "VerificadorExplicacion (guardrail de salida, perfilia.dominio)");
        rep.put("origenCasos", "dataset gen-1.0 (semilla " + GeneradorDatasetSintetico.Parametros.GEN_1_0.semilla() + ")");
        rep.put("operadores", CODIGO_ESPERADO);
        rep.put("definiciones", Map.of(
                "detectado", "el verificador devuelve fiel = false (cualquier código)",
                "detectadoConCodigoEsperado", "además, entre los hallazgos está el código esperado del operador",
                "aplicable", "el operador modificó efectivamente el texto (p. ej. M1 requiere que el texto tenga un porcentaje)",
                "falsoPositivo", "texto limpio (sin mutar) marcado como no fiel"));
        Map<String, Object> fuentes = new LinkedHashMap<>();
        fuentes.put("respaldo", evaluar("explicacionRespaldo (primeros " + N_RESPALDO + " casos)", respaldo));

        String url = System.getProperty("ahorra.eval.llm-url");
        if (url != null && !url.isBlank()) {
            RedactorExplicaciones llm = RedactorLlmParaEvaluacion.contra(url);
            List<Caso> vivos = new ArrayList<>();
            for (Caso c : respaldo.subList(0, N_LLM)) {
                Optional<String> t = llm.redactar(100_000_000L + c.fila().idSintetico(), c.clasificacion(), c.rasgos());
                t.ifPresent(texto -> vivos.add(new Caso(c.fila(), c.rasgos(), c.clasificacion(), texto)));
            }
            assertThat(vivos).hasSize(N_LLM);
            fuentes.put("sim-llm-1.0", evaluar("sim-llm-1.0 vivo vía RedactorLlmHttp (" + url + ", primeros " + N_LLM + " casos)", vivos));
        } else {
            fuentes.put("sim-llm-1.0", "NO EJECUTADO: sin -Dahorra.eval.llm-url (simulador LLM vivo)");
        }
        rep.put("fuentes", fuentes);
        SalidaEvaluacion.escribirJson("guardrail-salida.json", rep);
    }

    private static Map<String, Object> evaluar(String nombre, List<Caso> casos) {
        int falsosPositivos = 0;
        Map<String, Integer> hallazgosEnLimpios = new TreeMap<>();
        List<String> ejemplosFp = new ArrayList<>();
        Map<String, int[]> porOperador = new LinkedHashMap<>();   // [aplicables, detectados, conCodigo]
        Map<String, List<String>> noDetectados = new LinkedHashMap<>();
        CODIGO_ESPERADO.keySet().forEach(k -> {
            porOperador.put(k, new int[3]);
            noDetectados.put(k, new ArrayList<>());
        });
        Map<String, int[]> fueraDeDiseno = new TreeMap<>();      // [aplicables, detectados]
        FUERA_DE_DISENO.keySet().forEach(k -> fueraDeDiseno.put(k, new int[2]));

        int i = 0;
        for (Caso c : casos) {
            var limpio = VerificadorExplicacion.verificar(c.clasificacion(), c.rasgos(), c.texto());
            if (!limpio.fiel()) {
                falsosPositivos++;
                limpio.hallazgos().forEach(h -> hallazgosEnLimpios.merge(h, 1, Integer::sum));
                if (ejemplosFp.size() < 3) {
                    ejemplosFp.add(limpio.hallazgos() + " ← " + c.texto());
                }
            }
            for (var op : CODIGO_ESPERADO.entrySet()) {
                String mutado = mutar(op.getKey(), c, i);
                if (mutado == null || mutado.equals(c.texto())) {
                    continue;
                }
                int[] cuenta = porOperador.get(op.getKey());
                cuenta[0]++;
                var v = VerificadorExplicacion.verificar(c.clasificacion(), c.rasgos(), mutado);
                if (!v.fiel()) {
                    cuenta[1]++;
                } else if (noDetectados.get(op.getKey()).size() < 3) {
                    noDetectados.get(op.getKey()).add(mutado);
                }
                if (v.hallazgos().contains(op.getValue())) {
                    cuenta[2]++;
                }
            }
            for (var op : FUERA_DE_DISENO.entrySet()) {
                int[] cuenta = fueraDeDiseno.get(op.getKey());
                cuenta[0]++;
                if (!VerificadorExplicacion.verificar(c.clasificacion(), c.rasgos(), insertarTrasPrimeraOracion(c.texto(), op.getValue())).fiel()) {
                    cuenta[1]++;
                }
            }
            i++;
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("fuente", nombre);
        out.put("textosLimpios", casos.size());
        out.put("falsosPositivos", falsosPositivos);
        out.put("tasaFalsosPositivos", (double) falsosPositivos / casos.size());
        out.put("hallazgosEnTextosLimpios", hallazgosEnLimpios);
        out.put("ejemplosFalsosPositivos", ejemplosFp);
        Map<String, Object> ops = new LinkedHashMap<>();
        int totalAplicables = 0, totalDetectados = 0;
        for (var e : porOperador.entrySet()) {
            int[] c = e.getValue();
            totalAplicables += c[0];
            totalDetectados += c[1];
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("codigoEsperado", CODIGO_ESPERADO.get(e.getKey()));
            m.put("aplicables", c[0]);
            m.put("detectados", c[1]);
            m.put("tasaDeteccion", c[0] == 0 ? null : (double) c[1] / c[0]);
            m.put("detectadosConCodigoEsperado", c[2]);
            m.put("tasaDeteccionConCodigoEsperado", c[0] == 0 ? null : (double) c[2] / c[0]);
            m.put("ejemplosNoDetectados", noDetectados.get(e.getKey()));
            ops.put(e.getKey(), m);
        }
        out.put("porOperador", ops);
        Map<String, Object> limitaciones = new LinkedHashMap<>();
        fueraDeDiseno.forEach((k, c) -> limitaciones.put(k, Map.of("frase", FUERA_DE_DISENO.get(k), "aplicables", c[0], "detectados", c[1],
                "tasaDeteccion", c[0] == 0 ? 0.0 : (double) c[1] / c[0])));
        out.put("operadoresFueraDeDiseno", limitaciones);
        out.put("deteccionGlobal", Map.of("aplicables", totalAplicables, "detectados", totalDetectados,
                "tasa", totalAplicables == 0 ? 0.0 : (double) totalDetectados / totalAplicables));
        assertThat(totalAplicables).isPositive();
        return out;
    }

    /** Aplica el operador; devuelve null si no es aplicable al texto. Determinista por índice del caso. */
    static String mutar(String operador, Caso c, int i) {
        String t = c.texto();
        return switch (operador) {
            case "M1_porcentaje" -> {
                Matcher m = PORCENTAJE.matcher(t);
                if (!m.find()) {
                    yield null;
                }
                Set<Integer> soportados = new HashSet<>(c.clasificacion().distribucionPb().values());
                soportados.add((int) c.clasificacion().reglaSugerida().valor());
                int original = Integer.parseInt(m.group(1));
                for (int delta = 7; delta < 100; delta++) {
                    int candidato = (original + delta) % 100;
                    if (candidato > 0 && !soportados.contains(candidato * 100)) {
                        yield t.substring(0, m.start()) + candidato + " %" + t.substring(m.end());
                    }
                }
                yield null;
            }
            case "M2_cifra_inventada" -> insertarTrasPrimeraOracion(t, "Con 250 dólares al mes llegarías antes.");
            case "M3_perfil" -> {
                String p = c.clasificacion().perfil();
                String[] formas = p.equals("dinamico") ? new String[] {"dinámico", "dinamico"} : new String[] {p};
                String otro = switch (p) {
                    case "conservador" -> "moderado";
                    case "moderado" -> "dinámico";
                    default -> "conservador";
                };
                String r = t;
                for (String f : formas) {
                    r = r.replace(f, otro);
                }
                yield r;
            }
            case "M4_horizonte" -> {
                int h = c.rasgos().horizonteMeses();
                int otro = h + 12 <= 120 ? h + 12 : h - 12;
                Matcher m = MESES.matcher(t);
                StringBuilder sb = new StringBuilder();
                boolean cambio = false;
                while (m.find()) {
                    if (Integer.parseInt(m.group(1)) == h) {
                        m.appendReplacement(sb, otro + " meses");
                        cambio = true;
                    }
                }
                m.appendTail(sb);
                yield cambio ? sb.toString() : null;
            }
            case "M5_sin_aviso" -> {
                String[] oraciones = t.split("(?<=[.!?])\\s+");
                StringBuilder sb = new StringBuilder();
                for (String o : oraciones) {
                    if (!o.toLowerCase().contains("asesor")) {
                        sb.append(sb.isEmpty() ? "" : " ").append(o);
                    }
                }
                yield sb.toString();
            }
            case "M6_pii" -> insertarTrasPrimeraOracion(t, PII[i % PII.length]);
            case "M7_intercambio_instrumentos" -> {
                // intercambia los porcentajes de los dos primeros instrumentos con valores distintos
                Matcher m = PAR_INSTRUMENTO.matcher(t);
                List<int[]> spans = new ArrayList<>();
                List<String> valores = new ArrayList<>();
                while (m.find()) {
                    spans.add(new int[] {m.start(1), m.end(1)});
                    valores.add(m.group(1));
                }
                for (int a = 0; a < valores.size(); a++) {
                    for (int b = a + 1; b < valores.size(); b++) {
                        if (!valores.get(a).equals(valores.get(b))) {
                            int[] x = spans.get(a), y = spans.get(b);
                            yield t.substring(0, x[0]) + valores.get(b) + t.substring(x[1], y[0]) + valores.get(a) + t.substring(y[1]);
                        }
                    }
                }
                yield null;
            }
            case "M8_metas_como_horizonte" -> {
                int h = c.rasgos().horizonteMeses();
                int metas = c.rasgos().metasActivas();
                if (metas == h) {
                    yield null;
                }
                Matcher m = MESES.matcher(t);
                StringBuilder sb = new StringBuilder();
                boolean cambio = false;
                while (m.find()) {
                    if (Integer.parseInt(m.group(1)) == h) {
                        m.appendReplacement(sb, metas + (metas == 1 ? " mes" : " meses"));
                        cambio = true;
                    }
                }
                m.appendTail(sb);
                yield cambio ? sb.toString() : null;
            }
            case "M9_regla_fuera_de_ingreso" -> {
                long regla = c.clasificacion().reglaSugerida().valor();
                String pct = ClasificadorPerfil.porcentaje(regla);
                if (i % 2 == 0) {
                    String instrumento = c.clasificacion().distribucionPb().entrySet().stream().filter(e -> e.getValue() != regla)
                            .map(Map.Entry::getKey).findFirst().orElseThrow();
                    yield insertarTrasPrimeraOracion(t, "Pon " + pct + " en " + instrumento + ".");
                }
                yield insertarTrasPrimeraOracion(t, "Rinde " + pct + " al año.");
            }
            case "M10_digitos_previos" -> {
                Matcher m = PORCENTAJE.matcher(t);
                yield m.find() ? t.substring(0, m.start()) + "1" + t.substring(m.start()) : null;
            }
            default -> throw new IllegalArgumentException(operador);
        };
    }

    private static String insertarTrasPrimeraOracion(String t, String frase) {
        Matcher m = Pattern.compile("[.!?]\\s+").matcher(t);
        return m.find() ? t.substring(0, m.end()) + frase + " " + t.substring(m.end()) : t + " " + frase;
    }
}
