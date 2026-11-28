package ve.impulsatech.ahorramas.compartido.dominio;

import java.util.regex.Pattern;

/**
 * Texto que llega de un sistema externo y no está verificado (p. ej. la cabecera de un archivo de liquidación en cuarentena):
 * antes de llevarlo a registros, auditoría, eventos o casos se le quitan los caracteres de control (incluidos CR/LF, NEL,
 * U+2028/U+2029 y los de formato como los cambios de dirección) y se recorta a un máximo. Función pura (R-19, U-14).
 *
 * <p>2026-11-27-r02 (Rebanada 0): vive en el kernel {@code compartido} (R-02: "todo texto externo se trata como no confiable", en
 * todos los módulos). Se movió sin cambiar su lógica; se agregó {@link #MAX_TEXTO_LIBRE}. {@code pagos.dominio.TextoNoConfiable}
 * queda como fachada que delega.
 */
public final class TextoNoConfiable {

    /** Largo máximo del nombre de archivo (igual a la columna {@code pagos.archivo_liquidacion.nombre_archivo}). */
    public static final int MAX_NOMBRE_ARCHIVO = 120;
    /** Largo de un SHA-256 en hexadecimal. */
    public static final int MAX_HASH = 64;
    /**
     * 2026-11-27-r02: largo máximo del texto libre de un sistema externo que el núcleo guarda o publica (descripción del movimiento
     * bancario = {@code consolidacion.movimiento.descripcion VARCHAR(200)}, motivo del suiche, motivo del KYC, motivo de revocación).
     */
    public static final int MAX_TEXTO_LIBRE = 200;

    private static final Pattern NO_IMPRIMIBLES = Pattern.compile("[\\p{Cc}\\p{Cf}\\u2028\\u2029]");

    private TextoNoConfiable() {
    }

    /** Lo que queda en la evidencia en lugar de un texto externo con forma de número de tarjeta (E-11, R-02). */
    public static final String MARCADOR_PAN = "[omitido: forma de PAN]";

    /**
     * Conciliación E-11 (C-13, R-02): texto externo listo para la evidencia (log, auditoría inmutable, evento, caso, fila). Se
     * {@link #acotar acota} y, si el resultado tiene forma de PAN según {@link DetectorPan}, se reemplaza ENTERO por
     * {@link #MARCADOR_PAN}: el valor nunca llega a un ledger append-only. {@code null} se conserva.
     */
    public static String paraEvidencia(String texto, int maximo) {
        String acotado = acotar(texto, maximo);
        if (acotado == null) {
            return null;
        }
        return DetectorPan.contienePan(acotado) || DetectorPan.contienePan(texto) ? MARCADOR_PAN.substring(0, Math.min(maximo, MARCADOR_PAN.length()))
                : acotado;
    }

    /**
     * Seguridad E-17 (C-20, R-02): el texto tal cual, salvo que tenga forma de PAN según {@link DetectorPan}, en cuyo caso es
     * {@link #MARCADOR_PAN}. Sin sanear ni recortar: para valores que ya cumplen su formato (p. ej. la referencia del suiche) y
     * solo deben cambiar si traen un número de tarjeta. {@code null} se conserva.
     */
    public static String sinPan(String texto) {
        return DetectorPan.contienePan(texto) ? MARCADOR_PAN : texto;
    }

    /** {@code null} se conserva; si no, quita los caracteres de control y recorta a {@code maximo} sin partir un par sustituto. */
    public static String acotar(String texto, int maximo) {
        if (maximo < 0) {
            throw new IllegalArgumentException("maximo < 0");
        }
        if (texto == null) {
            return null;
        }
        String limpio = NO_IMPRIMIBLES.matcher(texto).replaceAll("");
        if (limpio.length() <= maximo) {
            return limpio;
        }
        int corte = maximo;
        if (corte > 0 && Character.isHighSurrogate(limpio.charAt(corte - 1))) {
            corte--;
        }
        return limpio.substring(0, corte);
    }
}
