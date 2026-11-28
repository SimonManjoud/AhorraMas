package ve.impulsatech.ahorramas.pagos.dominio;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * 2026-11-27-r02 · U-1 (Rebanada 0): las fachadas {@code pagos.dominio.DetectorPan}/{@code TextoNoConfiable} y el kernel
 * {@code compartido.dominio} dan el MISMO resultado sobre el corpus de {@link DetectorPanTest} (sus generadores: cada agrupación con
 * cada separador, PAN contiguos, negativos con Luhn roto en todas las ventanas, hashes, UUID) más 20 000 cadenas al azar con semilla
 * fija; las constantes son iguales. {@code DetectorPanTest} y {@code TextoNoConfiableTest} no se tocaron: siguen corriendo contra la
 * fachada.
 */
class DetectorPanFachadaTest {

    static List<String> corpus() {
        List<String> c = new ArrayList<>();
        for (Object[] a : DetectorPanTest.AGRUPACIONES) {
            int largo = (int) a[0];
            String p = DetectorPanTest.pan(largo == 15 ? "37" : "45", largo);
            String r = DetectorPanTest.sinNingunaVentanaValida("45", largo);
            for (String sep : DetectorPanTest.SEPARADORES) {
                c.add(DetectorPanTest.agrupar(p, sep, (int[]) a[1]));
                c.add("ref: " + DetectorPanTest.agrupar(p, sep, (int[]) a[1]) + ".");
                c.add(DetectorPanTest.agrupar(r, sep, (int[]) a[1]));
            }
            c.add("TDC" + p);
            c.add("TDC" + r);
        }
        for (int largo = 13; largo <= 19; largo++) {
            c.add(DetectorPanTest.pan("4", largo));
        }
        for (int i = 0; i < 300; i++) {
            String h = DetectorPanTest.sha256("semilla-" + i);
            c.add(h);
            c.add(h.substring(0, 40));
            c.add(UUID.nameUUIDFromBytes(("u" + i).getBytes(StandardCharsets.UTF_8)).toString());
        }
        c.addAll(List.of("S7B-20261127-000123", "TDC-0902-12345678", "Ref 0094111 1111 1111 1111", "", "0".repeat(30),
                "{\"fechaHora\":\"2026-11-27T20:11:24.844030144-04:00\"}", "41111111-1111-1111-1234-567890123456"));
        Random azar = new Random(20_261_127L);
        String alfabeto = "0123456789 -./_,abcdefXYZ\"{}:";
        for (int i = 0; i < 20_000; i++) {
            StringBuilder sb = new StringBuilder();
            int largo = 10 + azar.nextInt(40);
            for (int k = 0; k < largo; k++) {
                sb.append(alfabeto.charAt(azar.nextInt(alfabeto.length())));
            }
            c.add(sb.toString());
        }
        c.add(null);
        return c;
    }

    @Test
    void laFachadaDelDetectorDaLoMismoQueElKernel() {
        List<String> c = corpus();
        int marcados = 0;
        for (String x : c) {
            boolean kernel = ve.impulsatech.ahorramas.compartido.dominio.DetectorPan.contienePan(x);
            assertThat(DetectorPan.contienePan(x)).as("%s", x).isEqualTo(kernel);
            marcados += kernel ? 1 : 0;
        }
        assertThat(c).hasSizeGreaterThan(20_900);
        assertThat(marcados).as("el corpus tiene positivos y negativos").isBetween(50, c.size() - 50);
        assertThat(DetectorPan.MIN).isEqualTo(ve.impulsatech.ahorramas.compartido.dominio.DetectorPan.MIN).isEqualTo(13);
        assertThat(DetectorPan.MAX).isEqualTo(ve.impulsatech.ahorramas.compartido.dominio.DetectorPan.MAX).isEqualTo(19);
        for (String d : List.of("79927398713", "79927398710", "4111111111111111", "4111111111111112")) {
            assertThat(DetectorPan.luhn(d)).as(d).isEqualTo(ve.impulsatech.ahorramas.compartido.dominio.DetectorPan.luhn(d));
        }
    }

    @Test
    void laFachadaDelTextoNoConfiableDaLoMismoQueElKernel() {
        assertThat(TextoNoConfiable.MARCADOR_PAN).isEqualTo(ve.impulsatech.ahorramas.compartido.dominio.TextoNoConfiable.MARCADOR_PAN)
                .isEqualTo("[omitido: forma de PAN]");
        assertThat(TextoNoConfiable.MAX_NOMBRE_ARCHIVO).isEqualTo(ve.impulsatech.ahorramas.compartido.dominio.TextoNoConfiable.MAX_NOMBRE_ARCHIVO);
        assertThat(TextoNoConfiable.MAX_HASH).isEqualTo(ve.impulsatech.ahorramas.compartido.dominio.TextoNoConfiable.MAX_HASH);
        assertThat(TextoNoConfiable.MAX_TEXTO_LIBRE).isEqualTo(ve.impulsatech.ahorramas.compartido.dominio.TextoNoConfiable.MAX_TEXTO_LIBRE)
                .isEqualTo(200);
        List<String> c = new ArrayList<>(corpus());
        c.addAll(List.of("LIQ\r\nFALSO\tINFO", "a\u0085b c", "X".repeat(110) + "4111111111111111", "Conciliación ñ",
                "ab😀", HexFormat.of().formatHex(new byte[32])));
        for (String x : c) {
            for (int max : new int[] {0, 3, 20, 64, 120, 200}) {
                assertThat(TextoNoConfiable.paraEvidencia(x, max)).as("paraEvidencia(%s, %d)", x, max)
                        .isEqualTo(ve.impulsatech.ahorramas.compartido.dominio.TextoNoConfiable.paraEvidencia(x, max));
                assertThat(TextoNoConfiable.acotar(x, max)).isEqualTo(ve.impulsatech.ahorramas.compartido.dominio.TextoNoConfiable.acotar(x, max));
            }
            assertThat(TextoNoConfiable.sinPan(x)).isEqualTo(ve.impulsatech.ahorramas.compartido.dominio.TextoNoConfiable.sinPan(x));
        }
    }
}
