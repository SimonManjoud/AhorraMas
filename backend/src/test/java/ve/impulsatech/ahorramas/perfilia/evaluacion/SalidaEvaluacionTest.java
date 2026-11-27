package ve.impulsatech.ahorramas.perfilia.evaluacion;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Ronda 2: hash del pre-registro independiente del fin de línea (C-05) y JSON determinista (C-07). */
class SalidaEvaluacionTest {

    /** SHA-256 del generador gen-1.0 registrado antes de la primera corrida (ronda 1, 2026-11-26T22:04:44-04:00). */
    static final String SHA_PRERREGISTRO = "754549e090799522b1ff141d576edf44db6461d333c7c13b7208a2284f3539d4";

    @Test
    void elHashDelFuenteNoDependeDelFinDeLinea(@TempDir Path dir) throws IOException {
        String contenido = "linea uno\nlínea dos con tilde\n\nfin\n";
        Path lf = dir.resolve("lf.java");
        Path crlf = dir.resolve("crlf.java");
        Files.writeString(lf, contenido, StandardCharsets.UTF_8);
        Files.writeString(crlf, contenido.replace("\n", "\r\n"), StandardCharsets.UTF_8);
        assertThat(Files.readAllBytes(lf)).isNotEqualTo(Files.readAllBytes(crlf));
        assertThat(SalidaEvaluacion.sha256Archivo(crlf)).isEqualTo(SalidaEvaluacion.sha256Archivo(lf));
        // para un archivo LF el hash es el mismo que el de sus bytes (sha256sum)
        assertThat(SalidaEvaluacion.sha256Archivo(lf)).isEqualTo(GeneradorDatasetSintetico.sha256(contenido));
    }

    @Test
    void elHashPreRegistradoDelGeneradorSigueReproduciendose() {
        assertThat(SalidaEvaluacion.sha256Archivo(EvaluacionClasificadorTest.FUENTE_GENERADOR)).isEqualTo(SHA_PRERREGISTRO);
    }

    @Test
    void elJsonEsDeterministaAunqueElMapaNoLoSea() {
        Map<String, Object> a = new LinkedHashMap<>();
        a.put("zeta", 1);
        a.put("alfa", Map.of("y", 2, "b", 3, "m", List.of(Map.of("k2", 1, "k1", 2))));
        Map<String, Object> b = new LinkedHashMap<>();
        b.put("alfa", Map.of("m", List.of(Map.of("k1", 2, "k2", 1)), "b", 3, "y", 2));
        b.put("zeta", 1);
        assertThat(SalidaEvaluacion.json(a)).isEqualTo(SalidaEvaluacion.json(b));
        assertThat(SalidaEvaluacion.json(a).indexOf("\"alfa\"")).isLessThan(SalidaEvaluacion.json(a).indexOf("\"zeta\""));
    }
}
