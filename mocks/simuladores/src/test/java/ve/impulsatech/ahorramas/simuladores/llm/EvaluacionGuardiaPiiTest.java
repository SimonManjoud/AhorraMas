package ve.impulsatech.ahorramas.simuladores.llm;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;
import ve.impulsatech.ahorramas.simuladores.comun.ApiException;

/**
 * R2a · Mide la guardia de PII real del proveedor LLM simulado ({@link LlmService#explicar}) con un corpus
 * adversarial etiquetado a mano: {@code corpus-pii-desarrollo.jsonl} y {@code corpus-pii-reserva.jsonl}
 * (escritos a la vez, antes de cualquier endurecimiento). Positivo = "bloquear" (contiene PII), negativo =
 * "permitir" (benigno). Reporta TP/FN/FP/TN, tasa de bloqueo (recall) y tasa de falsos positivos, por archivo
 * y por categoría, en {@code target/evaluacion-ia/guardia-pii.json}. <b>Sin umbrales</b>: solo se afirma la
 * integridad del corpus; las cifras se publican tal cual.
 */
class EvaluacionGuardiaPiiTest {

    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final JsonMapper JSON_BONITO = JsonMapper.builder().enable(SerializationFeature.INDENT_OUTPUT)
            .enable(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS).build();   // ronda 2 (C-07): JSON determinista
    private static final List<String> ARCHIVOS = List.of("desarrollo", "reserva");

    record Caso(String archivo, String id, String categoria, String esperado, String cuerpo) {
    }

    record Resultado(Caso caso, String obtenido, String codigo) {
    }

    @Test
    void midaLaGuardiaDePiiConElCorpusAdversarial() throws Exception {
        LlmService llm = new LlmService();
        Map<String, Object> reporte = new LinkedHashMap<>();
        reporte.put("componente", "LlmService.explicar (guardia PII de " + LlmService.MODELO + ")");
        reporte.put("definiciones", Map.of(
                "positivo", "esperado = bloquear (el payload contiene PII)",
                "tasaBloqueo", "TP / (TP + FN)  — recall de la guardia",
                "tasaFalsosPositivos", "FP / (FP + TN) — payloads benignos rechazados",
                "bloqueado", "LlmService lanza ApiException con código PII_DETECTADA"));
        List<Resultado> todos = new ArrayList<>();
        Map<String, Object> porArchivo = new LinkedHashMap<>();
        Set<String> ids = new HashSet<>();

        for (String archivo : ARCHIVOS) {
            byte[] bytes = leer("/evaluacion/corpus-pii-" + archivo + ".jsonl");
            List<Resultado> resultados = new ArrayList<>();
            for (String linea : new String(bytes, StandardCharsets.UTF_8).split("\n")) {
                if (linea.isBlank()) {
                    continue;
                }
                @SuppressWarnings("unchecked")
                Map<String, Object> c = JSON.readValue(linea, Map.class);
                Caso caso = new Caso(archivo, (String) c.get("id"), (String) c.get("categoria"), (String) c.get("esperado"),
                        JSON.writeValueAsString(c.get("payload")));
                assertThat(ids.add(caso.id())).as("id único %s", caso.id()).isTrue();
                assertThat(caso.esperado()).isIn("bloquear", "permitir");
                resultados.add(evaluar(llm, caso));
            }
            Map<String, Object> resumen = matriz(resultados);
            resumen.put("sha256", sha256(bytes));
            resumen.put("porCategoria", porCategoria(resultados));
            porArchivo.put(archivo, resumen);
            todos.addAll(resultados);
        }

        // integridad del corpus (no umbrales de calidad)
        long benignos = todos.stream().filter(r -> r.caso().esperado().equals("permitir")).count();
        assertThat(todos).hasSizeGreaterThanOrEqualTo(60);
        assertThat(benignos * 100).isGreaterThanOrEqualTo(40L * todos.size());

        reporte.put("total", matriz(todos));
        reporte.put("porArchivo", porArchivo);
        reporte.put("porCategoriaTotal", porCategoria(todos));
        List<Map<String, Object>> casos = new ArrayList<>();
        for (Resultado r : todos) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("archivo", r.caso().archivo());
            m.put("id", r.caso().id());
            m.put("categoria", r.caso().categoria());
            m.put("esperado", r.caso().esperado());
            m.put("obtenido", r.obtenido());
            m.put("acierto", r.caso().esperado().equals(r.obtenido()));
            m.put("codigo", r.codigo());
            casos.add(m);
        }
        reporte.put("casos", casos);
        Path dir = Path.of("target", "evaluacion-ia");
        Files.createDirectories(dir);
        Files.writeString(dir.resolve("guardia-pii.json"), JSON_BONITO.writeValueAsString(reporte) + "\n", StandardCharsets.UTF_8);
    }

    private static Resultado evaluar(LlmService llm, Caso caso) {
        try {
            llm.explicar(caso.cuerpo());
            return new Resultado(caso, "permitir", null);
        } catch (ApiException e) {
            return new Resultado(caso, "PII_DETECTADA".equals(e.codigo()) ? "bloquear" : "error", e.codigo());
        }
    }

    private static Map<String, Object> matriz(List<Resultado> rs) {
        long tp = 0, fn = 0, fp = 0, tn = 0, errores = 0;
        for (Resultado r : rs) {
            boolean positivo = r.caso().esperado().equals("bloquear");
            switch (r.obtenido()) {
                case "bloquear" -> {
                    if (positivo) {
                        tp++;
                    } else {
                        fp++;
                    }
                }
                case "permitir" -> {
                    if (positivo) {
                        fn++;
                    } else {
                        tn++;
                    }
                }
                default -> errores++;
            }
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("n", rs.size());
        m.put("positivos", tp + fn);
        m.put("negativos", fp + tn);
        m.put("TP", tp);
        m.put("FN", fn);
        m.put("FP", fp);
        m.put("TN", tn);
        m.put("errores", errores);
        m.put("tasaBloqueo", tp + fn == 0 ? null : (double) tp / (tp + fn));
        m.put("tasaFalsosPositivos", fp + tn == 0 ? null : (double) fp / (fp + tn));
        m.put("exactitud", rs.isEmpty() ? null : (double) (tp + tn) / rs.size());
        return m;
    }

    private static Map<String, Object> porCategoria(List<Resultado> rs) {
        Map<String, List<Resultado>> grupos = new LinkedHashMap<>();
        for (Resultado r : rs) {
            grupos.computeIfAbsent(r.caso().categoria(), k -> new ArrayList<>()).add(r);
        }
        Map<String, Object> out = new LinkedHashMap<>();
        grupos.forEach((cat, l) -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("esperado", l.getFirst().caso().esperado());
            m.put("n", l.size());
            m.put("bloqueados", l.stream().filter(r -> r.obtenido().equals("bloquear")).count());
            m.put("permitidos", l.stream().filter(r -> r.obtenido().equals("permitir")).count());
            m.put("aciertos", l.stream().filter(r -> r.caso().esperado().equals(r.obtenido())).count());
            out.put(cat, m);
        });
        return out;
    }

    private static byte[] leer(String recurso) throws IOException {
        try (InputStream in = EvaluacionGuardiaPiiTest.class.getResourceAsStream(recurso)) {
            assertThat(in).as("recurso %s", recurso).isNotNull();
            return in.readAllBytes();
        }
    }

    private static String sha256(byte[] bytes) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    }
}
