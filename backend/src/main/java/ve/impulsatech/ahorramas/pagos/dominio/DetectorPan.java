package ve.impulsatech.ahorramas.pagos.dominio;

/**
 * R-02 (nunca PAN), CP-SEG-05: alias del detector del kernel ({@link ve.impulsatech.ahorramas.compartido.dominio.DetectorPan}).
 *
 * <p>2026-11-27-r02 (Rebanada 0): la implementación se movió a {@code compartido.dominio} sin cambiar la heurística (ventanas
 * deslizantes de la ronda 4 de Seguridad, U-27, C-17) para que identidad, consolidación y cofre depuren su texto externo sin depender
 * de {@code pagos}. Esta fachada conserva las firmas y constantes que usan pagos y sus pruebas (E-15, E-17, T-24, T-28 y
 * {@code DetectorPanTest}); solo delega. Se elimina en la Sesión 4.
 */
public final class DetectorPan {

    static final int MIN = ve.impulsatech.ahorramas.compartido.dominio.DetectorPan.MIN;
    static final int MAX = ve.impulsatech.ahorramas.compartido.dominio.DetectorPan.MAX;

    private DetectorPan() {
    }

    /** {@code true} si el texto contiene al menos una ventana de 13-19 dígitos con forma de PAN. {@code null} no contiene nada. */
    public static boolean contienePan(String texto) {
        return ve.impulsatech.ahorramas.compartido.dominio.DetectorPan.contienePan(texto);
    }

    static boolean luhn(String digitos) {
        return ve.impulsatech.ahorramas.compartido.dominio.DetectorPan.luhn(digitos);
    }
}
