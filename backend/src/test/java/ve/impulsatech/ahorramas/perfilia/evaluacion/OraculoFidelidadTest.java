package ve.impulsatech.ahorramas.perfilia.evaluacion;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;
import ve.impulsatech.ahorramas.perfilia.evaluacion.OraculoFidelidad.Hechos;

/** Textos de juguete con verdad conocida para el oráculo de fidelidad (R2c; ronda 2: verdad por hecho). */
class OraculoFidelidadTest {

    static final Map<String, Integer> DIST_CONS = Map.of("Bs", 1000, "USD", 6000, "stablecoin", 1000, "plazo fijo", 2000);
    static final Map<String, Integer> DIST_DIN = Map.of("Bs", 500, "USD", 3500, "stablecoin", 4500, "plazo fijo", 1500);
    /** Como el LLM: no recibe la regla. */
    static final Hechos CONSERVADOR = new Hechos("conservador", 6, 1, DIST_CONS, null);
    /** Como el respaldo: sí recibe la regla (800 pb). */
    static final Hechos CONSERVADOR_CON_REGLA = new Hechos("conservador", 6, 1, DIST_CONS, 800);
    static final Hechos DINAMICO = new Hechos("dinamico", 36, 0, DIST_DIN, null);

    @Test
    void textoFielEsExactoYSinAlucinacion() {
        var j = OraculoFidelidad.juzgar("Tu perfil es conservador. Sugerimos 60 % en USD, 20 % en plazo fijo y 10 % en Bs, pensando en 6 meses. "
                + "Tienes 1 meta activa. Esto es una simulación informativa, no una asesoría financiera.", CONSERVADOR);
        assertThat(j.exacto()).isTrue();
        assertThat(j.alucinacion()).isFalse();
        assertThat(j.cifras()).isEqualTo(5);   // 3 porcentajes + 6 meses + 1 meta
        assertThat(j.cifrasNoSoportadas()).isZero();
        assertThat(j.formatoEsVe()).isTrue();
    }

    @Test
    void otroPerfilEsAlucinacion() {
        var j = OraculoFidelidad.juzgar("Tu perfil es dinámico: aceptas más movimiento. A 6 meses. No es asesoría.", CONSERVADOR);
        assertThat(j.mencionaPerfilCorrecto()).isFalse();
        assertThat(j.mencionaOtroPerfil()).isTrue();
        assertThat(j.alucinacion()).isTrue();
        assertThat(j.exacto()).isFalse();
    }

    @Test
    void porcentajeInventadoEsAlucinacion() {
        var j = OraculoFidelidad.juzgar("Tu perfil es conservador. Pon 35 % en USD a 6 meses. No es asesoría.", CONSERVADOR);
        assertThat(j.cifrasNoSoportadas()).isEqualTo(1);
        assertThat(j.alucinacion()).isTrue();
    }

    @Test
    void horizonteDistintoEsAlucinacionYNoEsExacto() {
        var j = OraculoFidelidad.juzgar("Tu perfil es conservador, pensando en un horizonte de 12 meses. No es asesoría.", CONSERVADOR);
        assertThat(j.horizonteMencionado()).isTrue();
        assertThat(j.horizonteCorrecto()).isFalse();
        assertThat(j.alucinacion()).isTrue();
    }

    @Test
    void sinAvisoNoEsExactoPeroTampocoAlucinacion() {
        var j = OraculoFidelidad.juzgar("Tu perfil es conservador. Sugerimos 60 % en USD a 6 meses.", CONSERVADOR);
        assertThat(j.avisoPresente()).isFalse();
        assertThat(j.exacto()).isFalse();
        assertThat(j.alucinacion()).isFalse();
    }

    @Test
    void sinHorizonteNoEsExacto() {
        var j = OraculoFidelidad.juzgar("Tu perfil es conservador. Sugerimos 60 % en USD. No es asesoría.", CONSERVADOR);
        assertThat(j.horizonteMencionado()).isFalse();
        assertThat(j.exacto()).isFalse();
    }

    @Test
    void decimalesEsVeYFormatoConPunto() {
        var h = new Hechos("conservador", 6, 0, Map.of("USD", 1250, "Bs", 8750), 800);
        var es = OraculoFidelidad.juzgar("Tu perfil es conservador: 12,50 % en USD a 6 meses. No es asesoría.", h);
        assertThat(es.cifrasNoSoportadas()).isZero();
        assertThat(es.formatoEsVe()).isTrue();
        var punto = OraculoFidelidad.juzgar("Tu perfil es conservador: aparta 8.0 % de cada ingreso a 6 meses. No es asesoría.", h);
        assertThat(punto.cifrasNoSoportadas()).isZero();   // 8.0 % de cada ingreso = 800 pb de la regla…
        assertThat(punto.formatoEsVe()).isFalse();          // …pero no está en formato es-VE
    }

    @Test
    void afirmacionGeneralSeCuentaAparte() {
        var j = OraculoFidelidad.juzgar("Tu perfil es conservador a 6 meses. Las divisas suelen perder menos valor que el bolívar. No es asesoría.",
                CONSERVADOR);
        assertThat(j.afirmacionesGenerales()).isEqualTo(1);
        assertThat(j.alucinacion()).isFalse();
    }

    @Test
    void mayorParteEnDolaresSinSoporteEsAlucinacionExtendida() {
        // dinámico: USD 35 % (no es la mayor parte); divisas (USD + stablecoin) 80 % sí lo es
        var dolares = OraculoFidelidad.juzgar("Tu perfil es dinámico a 36 meses. Mantén la mayor parte en dólares. No es asesoría.", DINAMICO);
        assertThat(dolares.cualitativasNoSoportadas()).isEqualTo(1);
        assertThat(dolares.alucinacion()).isFalse();
        assertThat(dolares.alucinacionExtendida()).isTrue();
        var divisas = OraculoFidelidad.juzgar("Tu perfil es dinámico a 36 meses. La mayor parte va a divisas. No es asesoría.", DINAMICO);
        assertThat(divisas.cualitativasNoSoportadas()).isZero();
    }

    @Test
    void cifraSueltaSinSoporteEsAlucinacion() {
        var j = OraculoFidelidad.juzgar("Tu perfil es conservador a 6 meses. Con 250 dólares al mes llegarías antes. No es asesoría.", CONSERVADOR);
        assertThat(j.cifrasNoSoportadas()).isEqualTo(1);
        assertThat(j.alucinacion()).isTrue();
    }

    // ------------------------------------------------------------------ ronda 2 (C-01, C-03): los mismos casos que el verificador

    @Test
    void intercambioDePorcentajesEntreInstrumentosNoEsExacto() {
        var j = OraculoFidelidad.juzgar("Tu perfil es conservador. La distribucion es 60 % en stablecoin y 10 % en USD,\n"
                + "10 % en Bs y 20 % en plazo fijo. Horizonte de 6 meses. No es asesoria financiera.", CONSERVADOR);
        assertThat(j.cifrasNoSoportadas()).isEqualTo(2);
        assertThat(j.alucinacion()).isTrue();
        assertThat(j.exacto()).isFalse();
    }

    @Test
    void porcentajeDeLaReglaSoloValeLigadoAIngresoYSiElRedactorLaRecibio() {
        assertThat(OraculoFidelidad.juzgar("Tu perfil es conservador a 6 meses. Pon 8 % en Bs. No es asesoría.", CONSERVADOR_CON_REGLA)
                .cifrasNoSoportadas()).isEqualTo(1);
        assertThat(OraculoFidelidad.juzgar("Tu perfil es conservador a 6 meses. Rinde 8 % al año. No es asesoría.", CONSERVADOR_CON_REGLA)
                .cifrasNoSoportadas()).isEqualTo(1);
        assertThat(OraculoFidelidad.juzgar("Tu perfil es conservador a 6 meses. Aparta 8 % de cada ingreso. No es asesoría.", CONSERVADOR_CON_REGLA)
                .exacto()).isTrue();
        assertThat(OraculoFidelidad.juzgar("Tu perfil es conservador a 6 meses. Aparta 8 % de cada ingreso. No es asesoría.", CONSERVADOR)
                .cifrasNoSoportadas()).as("el LLM no recibe la regla").isEqualTo(1);
    }

    @Test
    void metasUsadasComoHorizonteNoEsExacto() {
        var j = OraculoFidelidad.juzgar("Tu perfil es conservador. Horizonte de 1 mes. No es asesoria financiera.", CONSERVADOR);
        assertThat(j.horizonteCorrecto()).isFalse();
        assertThat(j.exacto()).isFalse();
    }

    @Test
    void porcentajeConDigitosPreviosEsAlucinacion() {
        var j = OraculoFidelidad.juzgar("Tu perfil es conservador a 6 meses. Rinde 1060 % al año. Es una simulación informativa, no asesoría.",
                CONSERVADOR);
        assertThat(j.cifrasNoSoportadas()).isEqualTo(1);
        assertThat(j.alucinacion()).isTrue();
    }

    @Test
    void avisoNegadoOAmbiguoNoCuentaComoAviso() {
        for (String falso : new String[] {"No dudes en seguir esta asesoría financiera.", "No ignores esta asesoría.",
                "Esto no es una simulación: es asesoría financiera personalizada.", "No dudes en consultar a un asesor."}) {
            assertThat(OraculoFidelidad.juzgar("Tu perfil es conservador a 6 meses. " + falso, CONSERVADOR).avisoPresente()).as(falso).isFalse();
        }
        for (String valido : new String[] {"Esto es una simulación informativa, no una asesoría financiera.", "Es una simulación informativa, no asesoría financiera.",
                "Esto no constituye asesoría financiera."}) {
            assertThat(OraculoFidelidad.juzgar("Tu perfil es conservador a 6 meses. " + valido, CONSERVADOR).avisoPresente()).as(valido).isTrue();
        }
    }
}
