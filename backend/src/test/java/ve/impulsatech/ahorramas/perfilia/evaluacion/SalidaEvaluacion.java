package ve.impulsatech.ahorramas.perfilia.evaluacion;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * Escritura de los reportes de evaluación en {@code backend/target/evaluacion-ia/} (no versionado).
 *
 * <p>Ronda 2 (C-07): el JSON se serializa con las claves de todo mapa <b>ordenadas alfabéticamente</b>, para que dos
 * ejecuciones produzcan los mismos bytes aunque el reporte use {@code Map.of} (cuyo orden de iteración cambia entre JVM).
 * Los conjuntos que se publiquen deben ser ordenados ({@code TreeSet}) en el código que arma el reporte.
 */
public final class SalidaEvaluacion {

    public static final Path DIRECTORIO = Path.of("target", "evaluacion-ia");
    private static final JsonMapper JSON = JsonMapper.builder()
            .enable(SerializationFeature.INDENT_OUTPUT)
            .enable(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS)
            .build();

    private SalidaEvaluacion() {
    }

    public static Path escribir(String nombre, String contenido) {
        try {
            Files.createDirectories(DIRECTORIO);
            Path destino = DIRECTORIO.resolve(nombre);
            Files.writeString(destino, contenido, StandardCharsets.UTF_8);
            return destino;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static Path escribirJson(String nombre, Object valor) {
        return escribir(nombre, json(valor) + "\n");
    }

    /** JSON canónico (claves ordenadas, sangría fija) de un valor; también se usa para incrustar mapas en el Markdown. */
    public static String json(Object valor) {
        return JSON.writeValueAsString(valor);
    }

    /**
     * SHA-256 de un archivo de texto del repositorio (p. ej. el código fuente del generador), o "no-disponible".
     * Ronda 2 (C-05): normaliza los fines de línea a LF antes de hashear, así que el mismo contenido da el mismo hash en
     * un clon con {@code core.autocrlf=true} (CRLF) que en uno con LF. Para un archivo que ya es LF el resultado es
     * idéntico al {@code sha256sum} del archivo.
     */
    public static String sha256Archivo(Path archivo) {
        try {
            return Files.exists(archivo) ? sha256TextoNormalizado(Files.readString(archivo, StandardCharsets.UTF_8)) : "no-disponible";
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** SHA-256 de un texto tras convertir CRLF y CR sueltos a LF. */
    public static String sha256TextoNormalizado(String texto) {
        return GeneradorDatasetSintetico.sha256(texto.replace("\r\n", "\n").replace('\r', '\n'));
    }

    /** Formato fijo para tablas Markdown (4 decimales, punto decimal); el JSON conserva la precisión completa. */
    public static String f4(double v) {
        return Double.isNaN(v) ? "NaN" : String.format(Locale.ROOT, "%.4f", v);
    }
}
