package ve.impulsatech.ahorramas.compartido.dominio;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * R-02 (nunca PAN), CP-SEG-05: detecta en un texto que viene de un sistema externo (referencia opaca, titular, marca, últimos 4
 * de una tarjeta; nombre o hash de un archivo de liquidación) algo con forma de número de tarjeta. Seguridad ronda 4 (U-27, C-17),
 * por <b>ventanas deslizantes</b>:
 * <ol>
 *   <li><b>Exclusiones por forma exacta</b> (y nada más): un UUID {@code 8-4-4-4-12} hexadecimal y un token hexadecimal de
 *       exactamente 32, 40 o 64 caracteres, delimitados por caracteres no alfanuméricos y con al menos una letra a-f (un token
 *       solo de dígitos no se excluye: podría esconder un PAN). Se enmascaran antes de mirar.</li>
 *   <li><b>Tramos:</b> grupos de dígitos unidos por separadores cortos (1 a 3 caracteres entre espacio, punto, guion, barra, guion
 *       bajo y coma). Cualquier otro carácter, letras incluidas, corta el tramo pero no lo invalida: {@code TDC4111…} se mira.</li>
 *   <li><b>Ventanas</b> de 13 a 19 dígitos (sin los separadores) que pasen Luhn y no sean solo ceros (relleno): cualquiera dentro
 *       de un grupo contiguo, y las que cruzan separadores si empiezan al inicio de un grupo de 4 dígitos (así empieza toda
 *       agrupación impresa). Así un PAN pegado a otro grupo de dígitos ({@code <PAN> 12/29}, {@code TDC-0902-<PAN>},
 *       {@code 0902 <PAN>}, Amex + CVV) también se detecta, sin marcar la referencia del suiche {@code S7B-AAAAMMDD-NNNNNN}.</li>
 * </ol>
 * Es un control del lado seguro: un número legítimo largo que contenga una ventana con Luhn válido también se marca (falso
 * positivo aceptado por U-27; la tasa medida está en {@code DetectorPanTest} y en R8). Función pura: no registra ni devuelve el valor.
 *
 * <p>2026-11-27-r02 (Rebanada 0): vive en el kernel {@code compartido} para que identidad, consolidación y cofre depuren su texto
 * externo sin depender de {@code pagos}. Se movió sin cambiar la heurística (solo el paquete y la visibilidad de {@code MIN},
 * {@code MAX} y {@code luhn}); {@code pagos.dominio.DetectorPan} queda como fachada que delega.
 */
public final class DetectorPan {

    /** Largo mínimo y máximo de un PAN (ventanas de 13 a 19 dígitos). */
    public static final int MIN = 13;
    public static final int MAX = 19;

    private static final Pattern EXCLUIDO = Pattern.compile(
            "(?<![0-9A-Za-z])(?:[0-9A-Fa-f]{8}-[0-9A-Fa-f]{4}-[0-9A-Fa-f]{4}-[0-9A-Fa-f]{4}-[0-9A-Fa-f]{12}"
                    + "|[0-9A-Fa-f]{64}|[0-9A-Fa-f]{40}|[0-9A-Fa-f]{32})(?![0-9A-Za-z])");
    private static final Pattern TIENE_LETRA_HEX = Pattern.compile("[A-Fa-f]");
    private static final Pattern TRAMO = Pattern.compile("[0-9]+(?:[ ./_,-]{1,3}[0-9]+)*");
    private static final Pattern GRUPO = Pattern.compile("[0-9]+");

    private DetectorPan() {
    }

    /** {@code true} si el texto contiene al menos una ventana de 13-19 dígitos con forma de PAN. {@code null} no contiene nada. */
    public static boolean contienePan(String texto) {
        if (texto == null || texto.length() < MIN) {
            return false;
        }
        Matcher t = TRAMO.matcher(enmascararExcluidos(texto));
        while (t.find()) {
            if (algunaVentanaEsPan(t.group())) {
                return true;
            }
        }
        return false;
    }

    /**
     * Ventanas de un tramo (ronda 4, ajuste por medición). (a) Dentro de un grupo contiguo de 13 o más dígitos, cualquier ventana.
     * (b) Una ventana que CRUZA separadores empieza al inicio de un grupo de exactamente 4 dígitos (toda agrupación impresa
     * convencional empieza así: 4-4-4-4, 4-6-5, 4-6-4…) y termina en cualquier dígito. Sin (b) anclado, la referencia del suiche
     * {@code S7B-AAAAMMDD-NNNNNN} (fecha de 8 + secuencial de 6) daba 28 % de falsos positivos.
     */
    private static boolean algunaVentanaEsPan(String tramo) {
        StringBuilder digitos = new StringBuilder(tramo.length());
        java.util.List<int[]> grupos = new java.util.ArrayList<>();   // [inicio en "digitos", largo]
        Matcher g = GRUPO.matcher(tramo);
        while (g.find()) {
            grupos.add(new int[] {digitos.length(), g.end() - g.start()});
            digitos.append(g.group());
        }
        String d = digitos.toString();
        for (int[] grupo : grupos) {
            if (grupo[1] >= MIN && algunaVentanaEsPan(d.substring(grupo[0], grupo[0] + grupo[1]), 0, grupo[1])) {
                return true;
            }
            if (grupo[1] == 4 && ventanaDesde(d, grupo[0])) {
                return true;
            }
        }
        return false;
    }

    /** Todas las ventanas de 13-19 dígitos de {@code digitos} que empiezan en [desde, hasta). */
    private static boolean algunaVentanaEsPan(String digitos, int desde, int hasta) {
        for (int inicio = desde; inicio < hasta; inicio++) {
            if (ventanaDesde(digitos, inicio)) {
                return true;
            }
        }
        return false;
    }

    /** Alguna ventana de 13 a 19 dígitos que empieza en {@code inicio} pasa Luhn y no es solo ceros. */
    private static boolean ventanaDesde(String digitos, int inicio) {
        for (int largo = MIN; largo <= MAX && inicio + largo <= digitos.length(); largo++) {
            String ventana = digitos.substring(inicio, inicio + largo);
            if (!soloCeros(ventana) && luhn(ventana)) {
                return true;
            }
        }
        return false;
    }

    /** Reemplaza por letras (frontera de tramo) cada UUID o token hexadecimal de forma exacta que tenga al menos una letra a-f. */
    private static String enmascararExcluidos(String texto) {
        Matcher m = EXCLUIDO.matcher(texto);
        StringBuilder sb = null;
        int ultimo = 0;
        while (m.find()) {
            if (!TIENE_LETRA_HEX.matcher(m.group()).find()) {
                continue;
            }
            if (sb == null) {
                sb = new StringBuilder(texto.length());
            }
            sb.append(texto, ultimo, m.start()).append("x".repeat(m.end() - m.start()));
            ultimo = m.end();
        }
        return sb == null ? texto : sb.append(texto, ultimo, texto.length()).toString();
    }

    private static boolean soloCeros(String digitos) {
        for (int i = 0; i < digitos.length(); i++) {
            if (digitos.charAt(i) != '0') {
                return false;
            }
        }
        return true;
    }

    public static boolean luhn(String digitos) {
        int suma = 0;
        boolean doblar = false;
        for (int i = digitos.length() - 1; i >= 0; i--) {
            int d = digitos.charAt(i) - '0';
            if (doblar) {
                d *= 2;
                if (d > 9) {
                    d -= 9;
                }
            }
            suma += d;
            doblar = !doblar;
        }
        return suma % 10 == 0;
    }
}
