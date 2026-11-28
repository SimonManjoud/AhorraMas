package ve.impulsatech.ahorramas.puntos.adaptador.entrada.eventos;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ve.impulsatech.ahorramas.compartido.dominio.Montos;

/**
 * U-26b (R-01, DESIGN.md es-VE): el texto del bono de racha que queda en el ledger de puntos se arma con aritmética entera a
 * partir de {@code multiplicadorX100}, con coma decimal y dos decimales. Antes: {@code x100 / 100.0} ⇒ "x1.25", "x2.0".
 */
class TextoBonoRachaTest {

    @Test
    void elTextoDelBonoEsExactoParaCadaTramo() {
        assertThat(OyentesPuntos.textoBonoRacha(100)).isEqualTo("Bono de racha ×1,00");
        assertThat(OyentesPuntos.textoBonoRacha(125)).isEqualTo("Bono de racha ×1,25");
        assertThat(OyentesPuntos.textoBonoRacha(150)).isEqualTo("Bono de racha ×1,50");
        assertThat(OyentesPuntos.textoBonoRacha(200)).isEqualTo("Bono de racha ×2,00");
    }

    @Test
    void elFormatoDelMultiplicadorEsEnteroYEsVe() {
        assertThat(Montos.formatearMultiplicador(105)).isEqualTo("×1,05");
        assertThat(Montos.formatearMultiplicador(110)).isEqualTo("×1,10");
        assertThat(Montos.formatearMultiplicador(1_000)).isEqualTo("×10,00");
        assertThat(Montos.formatearMultiplicador(0)).isEqualTo("×0,00");
        assertThat(Montos.formatearMultiplicador(Integer.MAX_VALUE)).isEqualTo("×21474836,47");
        assertThat(Montos.formatearMultiplicador(Integer.MIN_VALUE)).as("sin desborde de abs en int").isEqualTo("×-21474836,48");
        assertThat(Montos.formatearMultiplicador(125)).doesNotContain(".").contains(",");
    }
}
