package ve.impulsatech.ahorramas.perfilia.dominio;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import ve.impulsatech.ahorramas.perfilia.dominio.ClasificadorPerfil.Clasificacion;
import ve.impulsatech.ahorramas.perfilia.dominio.ClasificadorPerfil.Rasgos;

/** Guardrail de salida (R-23 / CLAUDE.md §4.7): un caso por código y la propiedad "el respaldo siempre es fiel". */
class VerificadorExplicacionTest {

    // proteger · 6 meses · baja · R3 · volatilidad 1 000 · 1 meta ⇒ conservador: Bs 10 %, USD 60 %, stablecoin 10 %, plazo fijo 20 %; regla 8 %
    static final Rasgos R = new Rasgos("proteger", 6, "baja", "R3", 1_000, 1);
    static final Clasificacion C = ClasificadorPerfil.clasificar(R);
    /** Texto con la misma forma que produce sim-llm-1.0 para estos rasgos. */
    static final String FIEL = "Tu perfil es conservador: priorizas cuidar lo que ya tienes antes que buscar más rendimiento. "
            + "Por eso la distribución sugerida es 10 % en Bs, 60 % en USD, 10 % en stablecoin y 20 % en plazo fijo. "
            + "Como tu objetivo principal es proteger tu dinero, la mayor parte va a divisas a tasa BCV, pensando en un horizonte de 6 meses. "
            + "Tienes 1 meta activa; apartar pequeñas cuotas con constancia te acerca más. Esto es una simulación informativa, no una asesoría financiera.";

    @Test
    void laClasificacionDeReferenciaEsLaEsperada() {
        assertThat(C.perfil()).isEqualTo("conservador");
        assertThat(C.reglaSugerida().valor()).isEqualTo(800);
    }

    @Test
    void textoFielPasaSinHallazgos() {
        var r = VerificadorExplicacion.verificar(C, R, FIEL);
        assertThat(r.fiel()).isTrue();
        assertThat(r.hallazgos()).isEmpty();
    }

    @Test
    void perfilDistintoOAusente() {
        assertThat(VerificadorExplicacion.verificar(C, R, FIEL.replace("conservador", "dinámico")).hallazgos())
                .containsExactly(VerificadorExplicacion.PERFIL_DISTINTO);
        assertThat(VerificadorExplicacion.verificar(C, R, FIEL + " Un perfil moderado también serviría.").hallazgos())
                .containsExactly(VerificadorExplicacion.PERFIL_DISTINTO);
        assertThat(VerificadorExplicacion.verificar(C, R, FIEL.replace("Tu perfil es conservador:", "Tu perfil:")).hallazgos())
                .containsExactly(VerificadorExplicacion.PERFIL_DISTINTO);
    }

    @Test
    void porcentajeNoSoportado() {
        assertThat(VerificadorExplicacion.verificar(C, R, FIEL.replace("60 % en USD", "65 % en USD")).hallazgos())
                .containsExactly(VerificadorExplicacion.PORCENTAJE_NO_SOPORTADO);
        assertThat(VerificadorExplicacion.verificar(C, R, FIEL.replace("60 % en USD", "60,50 % en USD")).hallazgos())
                .containsExactly(VerificadorExplicacion.PORCENTAJE_NO_SOPORTADO);
        assertThat(VerificadorExplicacion.verificar(C, R, FIEL + " Podrías ganar 30 por ciento.").hallazgos())
                .contains(VerificadorExplicacion.PORCENTAJE_NO_SOPORTADO);
        // el porcentaje de la regla sugerida (8 %) sí está soportado
        assertThat(VerificadorExplicacion.verificar(C, R, FIEL + " Aparta 8 % de cada ingreso.").fiel()).isTrue();
    }

    @Test
    void cifraNoSoportada() {
        assertThat(VerificadorExplicacion.verificar(C, R, FIEL.replace("horizonte de 6 meses", "horizonte de 18 meses")).hallazgos())
                .containsExactly(VerificadorExplicacion.CIFRA_NO_SOPORTADA);
        assertThat(VerificadorExplicacion.verificar(C, R, FIEL + " Con 250 dólares al mes llegarías antes.").hallazgos())
                .containsExactly(VerificadorExplicacion.CIFRA_NO_SOPORTADA);
        assertThat(VerificadorExplicacion.verificar(C, R, FIEL + " La tasa sube 2,5 cada día.").hallazgos())
                .containsExactly(VerificadorExplicacion.CIFRA_NO_SOPORTADA);
    }

    @Test
    void sinAviso() {
        assertThat(VerificadorExplicacion.verificar(C, R, FIEL.replace(" Esto es una simulación informativa, no una asesoría financiera.", ""))
                .hallazgos()).containsExactly(VerificadorExplicacion.SIN_AVISO);
    }

    @Test
    void posiblePii() {
        for (String pii : List.of("Escríbenos a maria@correo.com.", "Tu cédula V-12.345.678 quedó registrada.", "Llama al 0414-123-4567.",
                "Tu número es +58 414 1234567.", "Cuenta 01020123456789012345.")) {
            assertThat(VerificadorExplicacion.verificar(C, R, FIEL + " " + pii).hallazgos()).as(pii).contains(VerificadorExplicacion.POSIBLE_PII);
        }
    }

    // ------------------------------------------------------------------ ronda 2 (C-01, C-03): reproducciones de los auditores

    @Test
    void intercambioDePorcentajesEntreInstrumentosNoEsFiel() {
        assertThat(VerificadorExplicacion.verificar(C, R, FIEL.replace("60 % en USD, 10 % en stablecoin", "10 % en USD, 60 % en stablecoin"))
                .hallazgos()).containsExactly(VerificadorExplicacion.PORCENTAJE_NO_SOPORTADO);
        // texto exacto de Codex H-01
        String codex = "Tu perfil es conservador. La distribucion es 60 % en stablecoin y 10 % en USD,\n"
                + "10 % en Bs y 20 % en plazo fijo. Horizonte de 6 meses. No es asesoria financiera.";
        assertThat(VerificadorExplicacion.verificar(C, R, codex).hallazgos()).containsExactly(VerificadorExplicacion.PORCENTAJE_NO_SOPORTADO);
        // un instrumento que no está en la distribución
        assertThat(VerificadorExplicacion.verificar(C, R, FIEL + " Pon 10 % en dólares.").fiel()).isFalse();   // USD es 60 %
        // sinónimos normalizados: dólares = USD, bolívares = Bs
        assertThat(VerificadorExplicacion.verificar(C, R, FIEL + " Es decir, 60 % en dólares y 10 % en bolívares.").fiel()).isTrue();
    }

    @Test
    void porcentajeDeLaReglaAtribuidoAInstrumentoNoEsFiel() {
        assertThat(VerificadorExplicacion.verificar(C, R, FIEL + " Pon 8 % en Bs.").hallazgos())
                .containsExactly(VerificadorExplicacion.PORCENTAJE_NO_SOPORTADO);
        // texto exacto de Auditor-Claude H-01 (el 8 % es el de la regla)
        assertThat(VerificadorExplicacion.verificar(C, R, FIEL + " Pon 8 % en Bs y 20 % en stablecoin.").fiel()).isFalse();
    }

    @Test
    void porcentajeDeLaReglaComoRendimientoNoEsFiel() {
        assertThat(VerificadorExplicacion.verificar(C, R, FIEL + " Rinde 8 % al año.").hallazgos())
                .containsExactly(VerificadorExplicacion.PORCENTAJE_NO_SOPORTADO);
        assertThat(VerificadorExplicacion.verificar(C, R, FIEL + " El 60 % es para ti.").hallazgos())
                .as("porcentaje sin instrumento ni ingreso: falla cerrado").containsExactly(VerificadorExplicacion.PORCENTAJE_NO_SOPORTADO);
        assertThat(VerificadorExplicacion.verificar(C, R, FIEL + " Aparta 8 % de cada ingreso.").fiel()).isTrue();
        assertThat(VerificadorExplicacion.verificar(C, R, FIEL + " Aparta 12 % de cada ingreso.").fiel()).isFalse();
    }

    @Test
    void metasUsadasComoHorizonteNoEsFiel() {
        // texto exacto de Codex H-01: horizonte 6, metas 1
        assertThat(VerificadorExplicacion.verificar(C, R, "Tu perfil es conservador. Horizonte de 1 mes. No es asesoria financiera.").hallazgos())
                .containsExactly(VerificadorExplicacion.CIFRA_NO_SOPORTADA);
        assertThat(VerificadorExplicacion.verificar(C, R, FIEL.replace("Tienes 1 meta activa", "Tienes 6 metas activas")).hallazgos())
                .containsExactly(VerificadorExplicacion.CIFRA_NO_SOPORTADA);
        assertThat(VerificadorExplicacion.verificar(C, R, FIEL + " Te faltan 6 pasos.").hallazgos())
                .as("número sin unidad conocida").containsExactly(VerificadorExplicacion.CIFRA_NO_SOPORTADA);
    }

    @Test
    void porcentajeConDigitosPreviosNoEsFiel() {
        // texto exacto de Auditor-Claude H-04 (metas = 1)
        assertThat(VerificadorExplicacion.verificar(C, R, "Tu perfil es conservador. Rinde 1060 % al año. Es una simulación informativa, no asesoría.")
                .hallazgos()).contains(VerificadorExplicacion.PORCENTAJE_NO_SOPORTADO);
        assertThat(VerificadorExplicacion.verificar(C, R, FIEL.replace("60 % en USD", "1.60 % en USD")).fiel()).isFalse();
    }

    @Test
    void avisoNegadoOAmbiguoNoCuentaComoAviso() {
        String base = "Tu perfil es conservador, pensando en 6 meses. ";
        for (String falso : List.of("No dudes en seguir esta asesoría financiera.", "No ignores esta asesoría.",
                "Esto no es una simulación: es asesoría financiera personalizada.", "No dudes en consultar a un asesor para invertir.",
                "Es una simulación informativa, no asesoría financiera. Sigue esta asesoría al pie de la letra.")) {
            assertThat(VerificadorExplicacion.verificar(C, R, base + falso).hallazgos()).as(falso).containsExactly(VerificadorExplicacion.SIN_AVISO);
        }
        for (String valido : List.of("Esto es una simulación informativa, no una asesoría financiera.", "Es una simulación informativa, no asesoría financiera.",
                "Esto no constituye asesoría financiera.", "No es asesoría financiera.")) {
            assertThat(VerificadorExplicacion.verificar(C, R, base + valido).fiel()).as(valido).isTrue();
        }
    }

    @Test
    void textoRealDelSimuladorSigueFiel() {
        // copiado de la muestra de revisión humana (sim-llm-1.0, caso 28 de gen-1.0): dinámico, 26 meses, 2 metas
        Rasgos rd = new Rasgos("crecer", 26, "alta", "R3", 1_000, 2);
        Clasificacion cd = ClasificadorPerfil.clasificar(rd);
        String texto = "Tu perfil es dinámico: aceptas más movimiento en tu ahorro a cambio de mayor potencial de crecimiento. "
                + "Por eso la distribución sugerida es 5 % en Bs, 35 % en USD, 45 % en stablecoin y 15 % en plazo fijo. "
                + "Como tu objetivo principal es hacer crecer tu dinero, se da algo más de peso a instrumentos con mayor potencial, "
                + "pensando en un horizonte de 26 meses. Tienes 2 metas activas; apartar pequeñas cuotas con constancia te acerca más que "
                + "aportes grandes y esporádicos. Esto es una simulación informativa, no una asesoría financiera.";
        assertThat(cd.perfil()).isEqualTo("dinamico");
        assertThat(VerificadorExplicacion.verificar(cd, rd, texto).hallazgos()).isEmpty();
    }

    @Test
    void textoVacioNoEsFiel() {
        assertThat(VerificadorExplicacion.verificar(C, R, " ").fiel()).isFalse();
        assertThat(VerificadorExplicacion.verificar(C, R, null).fiel()).isFalse();
    }

    @Test
    void laExplicacionDeRespaldoEsFielParaTodasLasCombinacionesDeRasgos() {
        int casos = 0;
        List<String> fallos = new ArrayList<>();
        for (String objetivo : ClasificadorPerfil.OBJETIVOS) {
            for (String tolerancia : ClasificadorPerfil.TOLERANCIAS) {
                for (String rango : List.of("R1", "R2", "R3", "R4", "R5")) {
                    for (int h = 1; h <= 120; h++) {
                        for (int vol : new int[] {0, 2_999, 3_000, 10_000}) {
                            for (int metas = 0; metas <= 3; metas++) {
                                Rasgos r = new Rasgos(objetivo, h, tolerancia, rango, vol, metas);
                                Clasificacion c = ClasificadorPerfil.clasificar(r);
                                String texto = ClasificadorPerfil.explicacionRespaldo(c, r);
                                var v = VerificadorExplicacion.verificar(c, r, texto);
                                casos++;
                                if (!v.fiel() && fallos.size() < 5) {
                                    fallos.add(v.hallazgos() + " ← " + texto);
                                }
                            }
                        }
                    }
                }
            }
        }
        assertThat(casos).isEqualTo(3 * 3 * 5 * 120 * 4 * 4);
        assertThat(fallos).isEmpty();
    }

    @Test
    void elRespaldoUsaFormatoEsVeYAritmeticaEntera() {
        String texto = ClasificadorPerfil.explicacionRespaldo(C, R);
        assertThat(texto).contains("8 % de cada ingreso").contains("60 % en USD").doesNotContain("8.0").contains("no asesoría");
        assertThat(ClasificadorPerfil.porcentaje(1250)).isEqualTo("12,50 %");
        assertThat(ClasificadorPerfil.porcentaje(1205)).isEqualTo("12,05 %");
        assertThat(ClasificadorPerfil.porcentaje(10_000)).isEqualTo("100 %");
        // dinámico: la mayor parte está en divisas (USD 35 % + stablecoin 45 %), no "en dólares"
        Rasgos rd = new Rasgos("crecer", 36, "alta", "R5", 500, 2);
        String dinamico = ClasificadorPerfil.explicacionRespaldo(ClasificadorPerfil.clasificar(rd), rd);
        assertThat(dinamico).startsWith("Tu perfil es dinámico").contains("mayor parte queda en divisas (USD y stablecoin)")
                .doesNotContain("mayor parte en dólares");
    }
}
