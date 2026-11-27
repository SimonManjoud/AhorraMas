package ve.impulsatech.ahorramas.pagos.dominio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import ve.impulsatech.ahorramas.compartido.dominio.ErrorNegocio;

/**
 * U-31 (Codex H-06, AC R6-01) · La {@code Idempotency-Key} es un UUID canónico: {@code 8-4-4-4-12} hexadecimal en minúsculas.
 * Los casos negativos son las formas "casi UUID" que un cliente o un suiche podrían mandar, y las claves opacas que antes se
 * aceptaban (con forma de PAN incluidas). Ningún mensaje de error lleva el valor.
 */
class ClaveIdempotenciaTest {

    /** El UUID v4 de la evidencia de R6-01 que el {@link DetectorPan} marca como PAN (grupos 3 a 5 solo dígitos). */
    static final String UUID_MARCADO_R6_01 = "18464838-9567-4476-8306-146552757196";

    @Test
    void aceptaUuidCanonicosDeCualquierVersionIncluidoElQueElDetectorMarcaba() {
        Random semilla = new Random(20261127L);
        for (int i = 0; i < 10_000; i++) {
            String v4 = new UUID(semilla.nextLong(), semilla.nextLong()).toString();
            assertThat(ClaveIdempotencia.esUuidCanonico(v4)).as(v4).isTrue();
        }
        for (String ok : List.of(UUID.randomUUID().toString(), UUID.nameUUIDFromBytes("v3".getBytes(StandardCharsets.UTF_8)).toString(),
                "00000000-0000-0000-0000-000000000000", UUID_MARCADO_R6_01)) {
            assertThat(ClaveIdempotencia.esUuidCanonico(ok)).as(ok).isTrue();
            assertThat(ClaveIdempotencia.exigir(ok)).isEqualTo(ok);
        }
        // precondición de la prueba: ese UUID es justamente un falso positivo del detector (por eso bloqueaba la conciliación)
        assertThat(DetectorPan.contienePan(UUID_MARCADO_R6_01)).isTrue();
        // los espacios de los extremos se quitan, como antes de U-31 (la cabecera HTTP no los conserva de todos modos)
        assertThat(ClaveIdempotencia.exigir("  " + UUID_MARCADO_R6_01 + "\t")).isEqualTo(UUID_MARCADO_R6_01);
    }

    static final List<String> INVALIDAS = List.of(
            "4111111111111111", "4111 1111 1111 1111", "4111-1111-1111-1111",      // forma de PAN (Codex H-06)
            "k", "clave-123", "S7B-20261127-000001", "R".repeat(64),                // claves opacas que antes valían
            "3f2a9c1e-7b4d-4e8a-9c6f-0d1e2f3a4b5c".toUpperCase(Locale.ROOT),         // mayúsculas: el mismo UUID no puede ser dos claves
            "3F2A9C1E-7b4d-4e8a-9c6f-0d1e2f3a4b5c",                                 // caja mixta
            "{3f2a9c1e-7b4d-4e8a-9c6f-0d1e2f3a4b5c}", "urn:uuid:3f2a9c1e-7b4d-4e8a-9c6f-0d1e2f3a4b5c",
            "3f2a9c1e7b4d4e8a9c6f0d1e2f3a4b5c",                                     // 32 hex sin guiones
            "3f2a9c1e-7b4d-4e8a-9c6f-0d1e2f3a4b5c0", "3f2a9c1e-7b4d-4e8a-9c6f-0d1e2f3a4b5",
            "3f2a9c1e-7b4d-4e8a-9c6f_0d1e2f3a4b5c", "3f2a9c1e-7b4d-4e8a-9c6f-0d1e2f3a4b5g",
            "3f2a9c1e-7b4d-4e8a-9c6f-0d1e2f3a4b5c\n", "3f2a9c1e-7b4d-4e8a-9c6f-0d1e-2f3a4b5c",
            "１８４６４８３８-9567-4476-8306-146552757196");                         // dígitos no ASCII

    @Test
    void rechazaTodoLoQueNoEsLaFormaCanonicaConUnCodigoEstableYSinElValor() {
        for (String mala : INVALIDAS) {
            // "\n" final: trim() lo quita en exigir(); la forma pura (esUuidCanonico) no lo acepta
            assertThat(ClaveIdempotencia.esUuidCanonico(mala)).as("[%s]", mala).isFalse();
            if (mala.endsWith("\n")) {
                continue;
            }
            ErrorNegocio e = catchThrowableOfType(ErrorNegocio.class, () -> ClaveIdempotencia.exigir(mala));
            assertThat(e).as("[%s]", mala).isNotNull();
            assertThat(e.tipo()).isEqualTo(ErrorNegocio.Tipo.VALIDACION);   // 400
            assertThat(e.codigo()).isEqualTo("IDEMPOTENCY_KEY_INVALIDA");
            assertThat(e.getMessage()).doesNotContain("4111").doesNotContain("3f2a9c1e").doesNotContain("18464838").doesNotContain("clave-");
            assertThat(e.detalles()).isEmpty();
        }
    }

    @Test
    void ausenteOEnBlancoSigueSiendoRequerida() {
        for (String vacia : new String[] {null, "", "   ", "\t"}) {
            ErrorNegocio e = catchThrowableOfType(ErrorNegocio.class, () -> ClaveIdempotencia.exigir(vacia));
            assertThat(e.tipo()).isEqualTo(ErrorNegocio.Tipo.IDEMPOTENCY_KEY_REQUERIDA);
            assertThat(e.codigo()).isEqualTo("IDEMPOTENCY_KEY_REQUERIDA");
        }
        assertThat(ClaveIdempotencia.esUuidCanonico(null)).isFalse();
    }
}
