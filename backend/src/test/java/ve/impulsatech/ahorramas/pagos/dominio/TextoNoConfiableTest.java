package ve.impulsatech.ahorramas.pagos.dominio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.Test;

/** E-4 (conciliación, Fase E): saneamiento y recorte de la cabecera no confiable de un archivo de liquidación. */
class TextoNoConfiableTest {

    @Test
    void quitaCrLfYTabulaciones() {
        assertThat(TextoNoConfiable.acotar("LIQ\r\nFALSO\tINFO", 120)).isEqualTo("LIQFALSOINFO");
    }

    @Test
    void quitaControlesUnicodeSeparadoresDeLineaYCambiosDeDireccion() {
        // NEL (U+0085), separador de línea/párrafo (U+2028/U+2029), RLO (U+202E), cero ancho (U+200B), NUL y DEL
        assertThat(TextoNoConfiable.acotar("a\u0085b c d‮e​f\u0000g\u007Fh", 120)).isEqualTo("abcdefgh");
    }

    @Test
    void recortaUnTextoDeDiezMilCaracteres() {
        String largo = "X".repeat(10_000);
        assertThat(TextoNoConfiable.acotar(largo, TextoNoConfiable.MAX_NOMBRE_ARCHIVO)).hasSize(120);
        assertThat(TextoNoConfiable.acotar(largo, TextoNoConfiable.MAX_HASH)).hasSize(64);
    }

    @Test
    void recortaDespuesDeSanear() {
        // los controles no cuentan para el largo: primero se quitan y luego se recorta
        assertThat(TextoNoConfiable.acotar("\r\n".repeat(500) + "abc", 3)).isEqualTo("abc");
    }

    @Test
    void nullSeConservaYTextoCortoNoCambia() {
        assertThat(TextoNoConfiable.acotar(null, 120)).isNull();
        assertThat(TextoNoConfiable.acotar("LIQ_S7B_20251126.json", 120)).isEqualTo("LIQ_S7B_20251126.json");
        assertThat(TextoNoConfiable.acotar("Conciliación ñ", 120)).isEqualTo("Conciliación ñ");
    }

    @Test
    void noPartePareSustituto() {
        String conEmoji = "ab😀";   // 'a', 'b', y un emoji de dos unidades UTF-16
        assertThat(TextoNoConfiable.acotar(conEmoji, 3)).isEqualTo("ab");
        assertThat(TextoNoConfiable.acotar(conEmoji, 4)).isEqualTo(conEmoji);
    }

    // ---------------------------------------------------------------- Conciliación ronda 5 · E-11 (C-13, R-02)

    @Test
    void paraEvidenciaReemplazaPorElMarcadorTodoTextoConFormaDePan() {
        for (String conPan : List.of("4111111111111111", "LIQ_4111111111111111.json", "LIQ 4111 1111 1111 1111.json", "LIQ-3782-822463-10005",
                "4111\r\n1111\r\n1111\r\n1111")) {
            assertThat(TextoNoConfiable.paraEvidencia(conPan, TextoNoConfiable.MAX_NOMBRE_ARCHIVO)).as(conPan).isEqualTo(TextoNoConfiable.MARCADOR_PAN);
        }
        // el PAN más allá del recorte también cuenta: ni sus primeros dígitos llegan a la evidencia
        assertThat(TextoNoConfiable.paraEvidencia("X".repeat(110) + "4111111111111111", 120)).isEqualTo(TextoNoConfiable.MARCADOR_PAN);
        assertThat(TextoNoConfiable.paraEvidencia("4111111111111111", TextoNoConfiable.MAX_HASH)).isEqualTo(TextoNoConfiable.MARCADOR_PAN);
    }

    @Test
    void paraEvidenciaNoMarcaUnHashNiUnNombreNormalYConservaNull() {
        String hash = "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855";
        assertThat(TextoNoConfiable.paraEvidencia(hash, TextoNoConfiable.MAX_HASH)).isEqualTo(hash);
        assertThat(TextoNoConfiable.paraEvidencia("LIQ_S7B_20251126.json", 120)).isEqualTo("LIQ_S7B_20251126.json");
        assertThat(TextoNoConfiable.paraEvidencia("LIQ\r\nFALSO", 120)).as("sigue saneando").isEqualTo("LIQFALSO");
        assertThat(TextoNoConfiable.paraEvidencia(null, 120)).isNull();
        assertThat(TextoNoConfiable.MARCADOR_PAN).hasSizeLessThanOrEqualTo(TextoNoConfiable.MAX_HASH);
        assertThat(TextoNoConfiable.paraEvidencia(TextoNoConfiable.MARCADOR_PAN, 120)).isEqualTo(TextoNoConfiable.MARCADOR_PAN);
    }

    @Test
    void maximoNegativoEsError() {
        assertThatThrownBy(() -> TextoNoConfiable.acotar("x", -1)).isInstanceOf(IllegalArgumentException.class);
    }
}
