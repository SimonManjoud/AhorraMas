package ve.impulsatech.ahorramas.pagos.dominio;

import java.util.Map;
import java.util.regex.Pattern;
import ve.impulsatech.ahorramas.compartido.dominio.ErrorNegocio;

/**
 * R-15 / U-31 · Gramática de la {@code Idempotency-Key} de un pago de TDC: un UUID en su forma canónica
 * ({@code 8-4-4-4-12} dígitos hexadecimales en minúsculas, 36 caracteres; cualquier versión). La clave es de Ahorra+ (la app la
 * genera una vez por intento) y viaja al suiche como {@code referencia}, que vuelve en el archivo de liquidación: con una sola
 * gramática en los dos extremos, la conciliación valida la {@code referencia} por su forma en lugar de pasarle la heurística de
 * PAN (Codex H-06, AC R6-01).
 *
 * <p>Solo minúsculas a propósito: la columna {@code clave_idempotencia} es {@code UNIQUE} sensible a mayúsculas, así que admitir
 * {@code ABC…} y {@code abc…} haría de un mismo UUID dos claves distintas (un reintento que cambie la caja duplicaría el pago).
 * Llaves, prefijo {@code urn:uuid:}, sin guiones o con caracteres de más no son la forma canónica. Función pura: los errores
 * nunca incluyen el valor recibido.
 */
public final class ClaveIdempotencia {

    /** Código estable del contrato para una clave presente pero que no es un UUID canónico (400). */
    public static final String CODIGO_INVALIDA = "IDEMPOTENCY_KEY_INVALIDA";

    private static final Pattern UUID_CANONICO = Pattern.compile("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");

    private ClaveIdempotencia() {
    }

    /** {@code true} si el texto es exactamente un UUID canónico (sin espacios alrededor). {@code null} no lo es. */
    public static boolean esUuidCanonico(String texto) {
        return texto != null && UUID_CANONICO.matcher(texto).matches();
    }

    /**
     * Valida la cabecera tal como llega: ausente o en blanco ⇒ {@code IDEMPOTENCY_KEY_REQUERIDA}; presente y sin la forma canónica
     * ⇒ {@code IDEMPOTENCY_KEY_INVALIDA}. Devuelve la clave sin los espacios de los extremos (como antes de U-31).
     */
    public static String exigir(String cabecera) {
        String clave = cabecera == null ? null : cabecera.trim();
        if (clave == null || clave.isEmpty()) {
            throw new ErrorNegocio(ErrorNegocio.Tipo.IDEMPOTENCY_KEY_REQUERIDA, "Todo pago requiere la cabecera Idempotency-Key");
        }
        if (!esUuidCanonico(clave)) {
            throw new ErrorNegocio(ErrorNegocio.Tipo.VALIDACION, CODIGO_INVALIDA,
                    "La Idempotency-Key debe ser un UUID en forma canónica (8-4-4-4-12, hexadecimal en minúsculas)", Map.of());
        }
        return clave;
    }
}
