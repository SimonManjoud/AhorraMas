package ve.impulsatech.ahorramas.pagos.dominio;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * R-02 / CP-SEG-05 · detector de valores con forma de PAN.
 *
 * <p>Seguridad ronda 3 (C-13) y ronda 4 (U-27, C-17): los casos se CONSTRUYEN aquí, sin usar ninguna expresión de producción. Un PAN
 * se genera con un dígito verificador calculado por la prueba (Luhn propio) y se formatea con cada agrupación y separador, solo o
 * junto a otros grupos de dígitos (ventanas). Los negativos son hashes y UUID calculados en la prueba, números con Luhn roto en
 * TODAS sus ventanas (verificado con el oráculo propio) y valores legítimos de los campos de tarjeta. La última prueba MIDE la
 * tasa de falsos positivos (se imprime y se archiva en la evidencia).
 */
class DetectorPanTest {

    /** Dígito verificador de Luhn calculado por la prueba (suma de dígitos de los dobles), independiente de producción. */
    static char verificador(String sinVerificador) {
        int suma = 0;
        for (int i = 0; i < sinVerificador.length(); i++) {
            int d = sinVerificador.charAt(sinVerificador.length() - 1 - i) - '0';
            if (i % 2 == 0) {            // la posición que se dobla es la que queda a la izquierda del verificador
                d = d * 2 / 10 + d * 2 % 10;
            }
            suma += d;
        }
        return (char) ('0' + (10 - suma % 10) % 10);
    }

    static boolean luhnPropio(String digitos) {
        return verificador(digitos.substring(0, digitos.length() - 1)) == digitos.charAt(digitos.length() - 1);
    }

    /** Oráculo propio: alguna ventana de 13-19 dígitos (que no sea solo ceros) pasa Luhn. */
    static boolean algunaVentanaPasa(String digitos) {
        for (int i = 0; i < digitos.length(); i++) {
            for (int l = 13; l <= 19 && i + l <= digitos.length(); l++) {
                String w = digitos.substring(i, i + l);
                if (!w.chars().allMatch(c -> c == '0') && luhnPropio(w)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** PAN de {@code largo} dígitos con el prefijo dado, relleno determinista y verificador correcto. */
    static String pan(String prefijo, int largo) {
        StringBuilder sb = new StringBuilder(prefijo);
        for (int i = 0; sb.length() < largo - 1; i++) {
            sb.append((char) ('0' + (i * 7 + 3) % 10));
        }
        return sb.toString() + verificador(sb.toString());
    }

    /** Número de {@code largo} dígitos en el que NINGUNA ventana de 13-19 pasa Luhn (comprobado con el oráculo propio). */
    static String sinNingunaVentanaValida(String prefijo, int largo) {
        String base = pan(prefijo, largo);
        for (int intento = 0; intento < 10_000; intento++) {
            char[] c = base.toCharArray();
            c[c.length - 1] = (char) ('0' + (c[c.length - 1] - '0' + 1 + intento) % 10);
            c[c.length / 2] = (char) ('0' + (intento / 10) % 10);
            c[2] = (char) ('0' + (intento / 100) % 10);
            String candidato = new String(c);
            if (!algunaVentanaPasa(candidato)) {
                return candidato;
            }
        }
        throw new IllegalStateException("sin candidato para " + largo);
    }

    static String agrupar(String digitos, String sep, int... grupos) {
        StringBuilder sb = new StringBuilder();
        int i = 0;
        for (int g : grupos) {
            if (i > 0) {
                sb.append(sep);
            }
            sb.append(digitos, i, i + g);
            i += g;
        }
        assertThat(i).as("la agrupación cubre todo el PAN").isEqualTo(digitos.length());
        return sb.toString();
    }

    static final List<String> SEPARADORES = List.of(" ", "-", ".", "/");

    /** Largo → agrupaciones convencionales para ese largo. */
    static final List<Object[]> AGRUPACIONES = List.of(
            new Object[] {16, new int[] {4, 4, 4, 4}},
            new Object[] {15, new int[] {4, 6, 5}},          // Amex
            new Object[] {14, new int[] {4, 6, 4}},          // Diners
            new Object[] {13, new int[] {4, 4, 4, 1}},
            new Object[] {15, new int[] {4, 4, 4, 3}},
            new Object[] {17, new int[] {4, 4, 4, 4, 1}},
            new Object[] {19, new int[] {4, 4, 4, 4, 3}});

    static String sha256(String s) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    @Test
    void elGeneradorDeLaPruebaProducePanesConocidos() {
        // control del oráculo: el verificador propio reproduce PAN de prueba públicos
        assertThat(pan("411111111111111", 16)).isEqualTo("4111111111111111");
        assertThat(pan("37828224631000", 15)).isEqualTo("378282246310005");
        assertThat(pan("3056930902590", 14)).isEqualTo("30569309025904");
        assertThat(pan("422222222222", 13)).isEqualTo("4222222222222");
        assertThat(algunaVentanaPasa("4111111111111111")).isTrue();
        // con ventanas, un número de 16 con Luhn roto puede contener una ventana de 13-15 válida: el negativo se construye con el oráculo
        assertThat(algunaVentanaPasa("4111111111111112")).as("4111…1112 contiene una ventana válida").isTrue();
        assertThat(algunaVentanaPasa(sinNingunaVentanaValida("45", 16))).isFalse();
    }

    @Test
    void reconoceCadaAgrupacionConvencionalConCadaSeparador() {
        List<String> casos = new ArrayList<>();
        for (Object[] a : AGRUPACIONES) {
            String p = pan(((int) a[0]) == 15 ? "37" : "45", (int) a[0]);
            for (String sep : SEPARADORES) {
                String agrupado = agrupar(p, sep, (int[]) a[1]);
                casos.add(agrupado);
                casos.add("ref: " + agrupado + ".");
                casos.add("{\"titular\":\"MARIA " + agrupado + "\"}");
            }
        }
        casos.add("3782 822463 10005");
        casos.add("4111.1111.1111.1111");
        casos.add("4111/1111/1111/1111");
        casos.add("4111-1111 1111.1111");                  // separadores mezclados
        assertThat(casos).hasSizeGreaterThan(80).allSatisfy(c -> assertThat(DetectorPan.contienePan(c)).as(c).isTrue());
    }

    @Test
    void reconoceUnPanContiguoAunquePegadoALetras() {
        for (int largo = 13; largo <= 19; largo++) {
            String p = pan("4", largo);
            for (String caso : List.of(p, "TDC" + p, p + "X", "TDC-0902-" + p, "visa" + p + "oro", "{\"numero\":\"" + p + "\"}", "abc" + p + "z")) {
                assertThat(DetectorPan.contienePan(caso)).as(caso).isTrue();
            }
        }
        assertThat(DetectorPan.contienePan("TDC4111111111111111")).isTrue();
        assertThat(DetectorPan.contienePan("a4111111111111111b")).as("pegado a letras").isTrue();
    }

    /**
     * Ronda 4 (C-17, R3-01 de Auditor-Claude y H-02/H-03 de Codex): un PAN pegado, con un separador, a OTRO grupo de dígitos. Los
     * seis casos del auditor, el contexto numérico de Codex y los separadores que la ronda 3 dejaba fuera.
     */
    @Test
    void reconoceUnPanJuntoAOtrosGruposDeDigitos() {
        String visa = agrupar("4111111111111111", " ", 4, 4, 4, 4);
        String amex = agrupar("378282246310005", " ", 4, 6, 5);
        String mc = "5555555555554444";
        List<String> casos = List.of(
                visa + " 12/29", visa + "/12-29", "TDC-0902-" + agrupar("4111111111111111", "-", 4, 4, 4, 4), "0902 " + visa,
                "MARIA 2 " + amex, amex + " 1234", agrupar(mc, " ", 4, 4, 4, 4) + " 12/29", "MARIA 0902 " + visa,
                "Titular 3 cuotas 4111 1111 1111 1111 vence 12/29 cvv 123",           // contexto numérico (Codex)
                "pago 1500000 " + visa, "41111111111111111111", "4111 1111 1111 1111 1111", visa + " 0000",
                agrupar("4111111111111111", ",", 4, 4, 4, 4), agrupar("4111111111111111", "_", 4, 4, 4, 4),
                agrupar("4111111111111111", "  ", 4, 4, 4, 4), agrupar("4111111111111111", " - ", 4, 4, 4, 4),
                "41111111-1111-1111-1234-567890123456");   // forma de UUID solo con dígitos: no se excluye (podría esconder un PAN)
        assertThat(casos).allSatisfy(c -> assertThat(DetectorPan.contienePan(c)).as(c).isTrue());
    }

    @Test
    void conLuhnInvalidoEnTodasLasVentanasNingunaFormaEsPan() {
        for (Object[] a : AGRUPACIONES) {
            String r = sinNingunaVentanaValida("45", (int) a[0]);
            for (String sep : SEPARADORES) {
                assertThat(DetectorPan.contienePan(agrupar(r, sep, (int[]) a[1]))).as("%s/%s", r, sep).isFalse();
            }
            assertThat(DetectorPan.contienePan("TDC" + r)).isFalse();
        }
        assertThat(DetectorPan.contienePan("0".repeat(30))).as("relleno de ceros").isFalse();
    }

    @Test
    void noConfundeHashesNiUuidNiValoresLegitimosDeLosCampos() {
        List<String> negativos = new ArrayList<>();
        for (int i = 0; i < 300; i++) {
            String h = sha256("semilla-" + i);
            negativos.add(h);
            negativos.add(h.toUpperCase(Locale.ROOT));
            negativos.add("sha256:" + h);
            negativos.add(h.substring(0, 40));
            negativos.add(h.substring(0, 32));
            negativos.add(UUID.nameUUIDFromBytes(("u" + i).getBytes(StandardCharsets.UTF_8)).toString());
            negativos.add("TDC-0902-" + UUID.nameUUIDFromBytes(("v" + i).getBytes(StandardCharsets.UTF_8)));
        }
        negativos.addAll(List.of("TDC-0902-abc123", "TDC-0902-" + "ab12cd", "TDC-0902-12345678", "MARIA PEREZ", "JOSÉ GREGORIO HERNÁNDEZ", "visa",
                "mastercard", "7781", "V-12345678", "J-123456789", "04141234567", "0414-123-4567", "+58 414 1234567", "2026-11-27T10:00:00-04:00",
                "2026/11/27", "Bs 1.234.567,89", "411111111111",          // 12 dígitos
                "LIQ_S7B_20250610.json", "c2f1b5a8-1234-5678-9012-345678901234"));
        // UUID cuyos bloques centrales son dígitos que, leídos como 4-4-4-4, SÍ pasan Luhn: sigue siendo un UUID, no una tarjeta
        String p = pan("123456789012345", 16);
        negativos.add("abcdef0a-" + p.substring(0, 4) + "-" + p.substring(4, 8) + "-" + p.substring(8, 12) + "-" + p.substring(12) + "abcdef01");
        assertThat(negativos).allSatisfy(n -> assertThat(DetectorPan.contienePan(n)).as(n).isFalse());
        assertThat(DetectorPan.contienePan(null)).isFalse();
        assertThat(DetectorPan.contienePan("")).isFalse();
    }

    /**
     * U-27 / R3-04: MEDICIÓN de la tasa de falsos positivos con semilla fija (determinista) sobre 2 000 referencias {@code REF-}
     * con 16 dígitos al azar, 2 000 UUID y 2 000 SHA-256 al azar. Los UUID y los hashes de forma exacta deben dar 0; la cifra de
     * {@code REF-} es el costo del lado seguro y se imprime para la evidencia y R8.
     */
    @Test
    void midoLaTasaDeFalsosPositivosSobreIdentificadoresAlAzar() throws Exception {
        Random azar = new Random(20_261_127L);
        MessageDigest sha = MessageDigest.getInstance("SHA-256");
        int ref = 0;
        int ref12 = 0;
        int uuid = 0;
        int hash = 0;
        int n = 2_000;
        for (int i = 0; i < n; i++) {
            StringBuilder d = new StringBuilder();
            for (int k = 0; k < 16; k++) {
                d.append((char) ('0' + azar.nextInt(10)));
            }
            ref += DetectorPan.contienePan("REF-" + d) ? 1 : 0;
            ref12 += DetectorPan.contienePan("REF-" + d.substring(0, 12)) ? 1 : 0;
            uuid += DetectorPan.contienePan(new UUID(azar.nextLong(), azar.nextLong()).toString()) ? 1 : 0;
            byte[] b = new byte[16];
            azar.nextBytes(b);
            hash += DetectorPan.contienePan(HexFormat.of().formatHex(sha.digest(b))) ? 1 : 0;
        }
        System.out.printf(Locale.ROOT, "TASA_FALSOS_POSITIVOS semilla=20261127 n=%d REF-16dig=%d (%.2f%%) REF-12dig=%d UUID=%d SHA256=%d%n",
                n, ref, ref * 100.0 / n, ref12, uuid, hash);
        assertThat(uuid).as("ningún UUID de forma exacta").isZero();
        assertThat(hash).as("ningún SHA-256 de forma exacta").isZero();
        assertThat(ref12).as("12 dígitos nunca forman una ventana").isZero();
        assertThat(ref).as("el costo del lado seguro existe y está acotado por el número de ventanas").isBetween(1, n);
    }

    /**
     * Ronda 4 (ajuste por medición, lo usa también Conciliación E-15): las referencias reales del simulador del suiche
     * ({@code S7B-AAAAMMDD-NNNNNN}, {@code SuicheService.java:84}) no se marcan nunca. Dos años × 300 operaciones por día = 219 000.
     * Con ventanas que cruzaran separadores desde cualquier dígito daba 28 % (fecha de 8 + secuencial de 6 = 14 dígitos).
     */
    @Test
    void lasReferenciasDelSimuladorDelSuicheNoSonFalsosPositivos() {
        int marcadas = 0;
        int n = 0;
        for (java.time.LocalDate d = java.time.LocalDate.of(2025, 1, 1); d.isBefore(java.time.LocalDate.of(2027, 1, 1)); d = d.plusDays(1)) {
            String dia = d.toString().replace("-", "");
            for (int s = 1; s <= 300; s++) {
                n++;
                marcadas += DetectorPan.contienePan("S7B-" + dia + "-" + String.format("%06d", s)) ? 1 : 0;
            }
        }
        System.out.printf(Locale.ROOT, "TASA_FALSOS_POSITIVOS referencias_simulador_suiche=%d/%d%n", marcadas, n);
        assertThat(n).isEqualTo(219_000);
        assertThat(marcadas).isZero();
        // y las tarjetas del simulador del banco (TDC-<banco>-<8 hex>): ni con los 8 hex en dígitos
        assertThat(DetectorPan.contienePan("TDC-0902-12345678")).isFalse();
    }

    /**
     * 2026-11-27-ci: el valor exacto que el barrido de {@code SinPanIntegracionTest} marcaba en Linux (fecha-hora en nanosegundos
     * con el desfase de Caracas: el tramo {@code 24.844030144-04} suma 13 dígitos que pasan Luhn). El detector de producción no lo
     * marca porque una ventana que cruza separadores debe empezar en un grupo de 4 dígitos (aquí los grupos son 2, 9 y 2); y sigue
     * marcando un PAN puesto junto a esa fecha-hora.
     */
    @Test
    void noConfundeUnaFechaHoraIsoEnNanosegundosDelOutboxConUnPan() {
        String evento = "{\"idUsuario\":7,\"fechaHora\":\"2026-11-27T20:11:24.844030144-04:00\"}";
        assertThat(luhnPropio("2484403014404")).isTrue();
        assertThat(DetectorPan.contienePan(evento)).isFalse();
        assertThat(DetectorPan.contienePan("{\"fechaHora\":\"2026-11-27T20:11:24.844030144-04:00\",\"nota\":\"4111 1111 1111 1111\"}")).isTrue();
    }

    @Test
    void luhnDeReferencia() {
        assertThat(DetectorPan.luhn("79927398713")).isTrue();
        assertThat(DetectorPan.luhn("79927398710")).isFalse();
    }
}
