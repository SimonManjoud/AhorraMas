package ve.impulsatech.ahorramas.pagos.dominio;

/**
 * Texto que llega de un sistema externo y no está verificado: alias del kernel
 * ({@link ve.impulsatech.ahorramas.compartido.dominio.TextoNoConfiable}).
 *
 * <p>2026-11-27-r02 (Rebanada 0): la implementación se movió a {@code compartido.dominio} sin cambiar su lógica. Esta fachada
 * conserva las firmas y constantes que usan pagos y sus pruebas (E-11, E-17, {@code TextoNoConfiableTest}); solo delega. Se elimina
 * en la Sesión 4.
 */
public final class TextoNoConfiable {

    /** Largo máximo del nombre de archivo (igual a la columna {@code pagos.archivo_liquidacion.nombre_archivo}). */
    public static final int MAX_NOMBRE_ARCHIVO = ve.impulsatech.ahorramas.compartido.dominio.TextoNoConfiable.MAX_NOMBRE_ARCHIVO;
    /** Largo de un SHA-256 en hexadecimal. */
    public static final int MAX_HASH = ve.impulsatech.ahorramas.compartido.dominio.TextoNoConfiable.MAX_HASH;
    /** Largo máximo del texto libre externo que se guarda o publica (2026-11-27-r02). */
    public static final int MAX_TEXTO_LIBRE = ve.impulsatech.ahorramas.compartido.dominio.TextoNoConfiable.MAX_TEXTO_LIBRE;
    /** Lo que queda en la evidencia en lugar de un texto externo con forma de número de tarjeta (E-11, R-02). */
    public static final String MARCADOR_PAN = ve.impulsatech.ahorramas.compartido.dominio.TextoNoConfiable.MARCADOR_PAN;

    private TextoNoConfiable() {
    }

    /** Ver {@link ve.impulsatech.ahorramas.compartido.dominio.TextoNoConfiable#paraEvidencia}. */
    public static String paraEvidencia(String texto, int maximo) {
        return ve.impulsatech.ahorramas.compartido.dominio.TextoNoConfiable.paraEvidencia(texto, maximo);
    }

    /** Ver {@link ve.impulsatech.ahorramas.compartido.dominio.TextoNoConfiable#sinPan}. */
    public static String sinPan(String texto) {
        return ve.impulsatech.ahorramas.compartido.dominio.TextoNoConfiable.sinPan(texto);
    }

    /** Ver {@link ve.impulsatech.ahorramas.compartido.dominio.TextoNoConfiable#acotar}. */
    public static String acotar(String texto, int maximo) {
        return ve.impulsatech.ahorramas.compartido.dominio.TextoNoConfiable.acotar(texto, maximo);
    }
}
