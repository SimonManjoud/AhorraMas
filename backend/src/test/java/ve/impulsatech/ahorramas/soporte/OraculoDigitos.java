package ve.impulsatech.ahorramas.soporte;

/**
 * 2026-11-27-r02 ronda 2 (E-3): oráculo propio de las pruebas de adaptador, independiente de {@code DetectorPan}: Luhn propio para fijar
 * los estímulos y la PROYECCIÓN DE DÍGITOS (un PAN "está" en un texto si sus dígitos aparecen en los dígitos del texto, con cualquier
 * separador).
 */
public final class OraculoDigitos {

    private OraculoDigitos() {
    }

    public static String digitos(String s) {
        return s.replaceAll("[^0-9]", "");
    }

    /** Luhn sobre los dígitos del texto (independiente del de producción). */
    public static boolean pasaLuhn(String texto) {
        String d = digitos(texto);
        int suma = 0;
        for (int i = 0; i < d.length(); i++) {
            int x = d.charAt(d.length() - 1 - i) - '0';
            if (i % 2 == 1) {
                x = x * 2 > 9 ? x * 2 - 9 : x * 2;
            }
            suma += x;
        }
        return !d.isEmpty() && suma % 10 == 0;
    }
}
