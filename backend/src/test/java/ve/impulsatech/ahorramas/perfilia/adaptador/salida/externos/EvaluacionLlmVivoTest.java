package ve.impulsatech.ahorramas.perfilia.adaptador.salida.externos;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;
import ve.impulsatech.ahorramas.perfilia.dominio.ClasificadorPerfil;
import ve.impulsatech.ahorramas.perfilia.dominio.ClasificadorPerfil.Clasificacion;
import ve.impulsatech.ahorramas.perfilia.dominio.ClasificadorPerfil.Rasgos;
import ve.impulsatech.ahorramas.perfilia.evaluacion.GeneradorDatasetSintetico;
import ve.impulsatech.ahorramas.perfilia.evaluacion.GeneradorDatasetSintetico.Fila;
import ve.impulsatech.ahorramas.perfilia.evaluacion.OraculoFidelidad;
import ve.impulsatech.ahorramas.perfilia.evaluacion.OraculoFidelidad.Hechos;
import ve.impulsatech.ahorramas.perfilia.evaluacion.OraculoFidelidad.Juicio;
import ve.impulsatech.ahorramas.perfilia.evaluacion.SalidaEvaluacion;

/**
 * R2c · Exactitud y alucinación de las explicaciones contra el simulador LLM VIVO, llamado por el adaptador
 * real {@link RedactorLlmHttp}, y de la explicación de respaldo ({@link ClasificadorPerfil#explicacionRespaldo}).
 * Solo corre con {@code -Dahorra.eval.llm-url=http://localhost:8090}; en {@code ./mvnw test} normal se omite.
 *
 * <p>Toma los primeros {@value #N} casos del dataset {@code gen-1.0} (semilla fija), los clasifica con las reglas
 * reales y juzga cada texto con {@link OraculoFidelidad}. Escribe {@code target/evaluacion-ia/llm.json} y
 * {@code muestra-revision-humana.csv} (30 textos con semilla fija y columnas vacías: las llena el equipo).
 * El simulador {@code sim-llm-1.0} es de plantillas: su exactitud alta es por construcción; el activo es el arnés.
 */
class EvaluacionLlmVivoTest {

    static final int N = 500;
    static final int MUESTRA = 30;
    static final long SEMILLA_MUESTRA = 20261128L;
    static final long BASE_SEUDONIMO = 100_000_000L;

    @Test
    void exactitudYAlucinacionDelLlmVivoYDelRespaldo() {
        String url = System.getProperty("ahorra.eval.llm-url");
        Assumptions.assumeTrue(url != null && !url.isBlank(), "Requiere -Dahorra.eval.llm-url (simulador LLM vivo)");
        RedactorLlmHttp redactor = new RedactorLlmHttp(RestClient.builder().baseUrl(url).build());

        List<Fila> filas = GeneradorDatasetSintetico.generar(GeneradorDatasetSintetico.Parametros.GEN_1_0, N);
        Acumulado llm = new Acumulado("sim-llm-1.0 (RedactorLlmHttp → simulador vivo)");
        Acumulado respaldo = new Acumulado("explicacionRespaldo (ClasificadorPerfil)");
        List<String[]> textosLlm = new ArrayList<>();
        int sinRespuesta = 0;
        for (Fila f : filas) {
            Rasgos r = f.rasgos();
            Clasificacion c = ClasificadorPerfil.clasificar(r);
            Optional<String> texto = redactor.redactar(BASE_SEUDONIMO + f.idSintetico(), c, r);
            if (texto.isEmpty()) {
                sinRespuesta++;
            } else {
                llm.sumar(OraculoFidelidad.juzgar(texto.get(), hechos(c, r, false)));
                textosLlm.add(new String[] {String.valueOf(f.idSintetico()), c.perfil(), String.valueOf(r.horizonteMeses()),
                        c.distribucionPb().toString(), texto.get()});
            }
            respaldo.sumar(OraculoFidelidad.juzgar(ClasificadorPerfil.explicacionRespaldo(c, r), hechos(c, r, true)));
        }

        Map<String, Object> rep = new LinkedHashMap<>();
        rep.put("componente", "Explicaciones del asistente IA (perfilia)");
        rep.put("urlSimulador", url);
        rep.put("casos", N);
        rep.put("origenCasos", "primeros " + N + " casos de gen-1.0 (semilla " + GeneradorDatasetSintetico.Parametros.GEN_1_0.semilla() + ")");
        rep.put("llmSinRespuesta", sinRespuesta);
        rep.put("definiciones", Map.of(
                "exacto", "menciona el perfil calculado y ningún otro; cada porcentaje es el de SU instrumento (o el de la regla si habla de ingreso); "
                        + "horizonte presente y correcto; sin cifras sin soporte; la asesoría solo aparece negada directamente",
                "alucinacion", "≥ 1 cifra o perfil no soportado por la entrada (definición del plan D-07)",
                "alucinacionExtendida", "alucinación o afirmación cualitativa verificable ('la mayor parte en …') contradicha por la distribución",
                "porcentajesSoportados", "ronda 2: por hecho. LLM: el porcentaje de cada instrumento de la distribución enviada (no recibe la regla); "
                        + "respaldo: además el porcentaje de la regla, solo ligado a 'ingreso'",
                "nota", "sim-llm-1.0 es un simulador de plantillas: su exactitud es alta por construcción; el valor es el arnés reutilizable"));
        rep.put("llm", llm.reporte());
        rep.put("respaldo", respaldo.reporte());
        SalidaEvaluacion.escribirJson("llm.json", rep);

        // muestra para revisión humana (el Carpintero NO la llena)
        Random rnd = new Random(SEMILLA_MUESTRA);
        Set<Integer> elegidos = new TreeSet<>();
        while (elegidos.size() < Math.min(MUESTRA, textosLlm.size())) {
            elegidos.add(rnd.nextInt(textosLlm.size()));
        }
        StringBuilder csv = new StringBuilder("idSintetico,perfil,horizonteMeses,distribucionPb,texto,claridad_1a5,afirma_algo_no_soportado_si_no,"
                + "suena_a_asesoria_si_no,comentario\n");
        for (int i : elegidos) {
            String[] t = textosLlm.get(i);
            csv.append(t[0]).append(',').append(t[1]).append(',').append(t[2]).append(',').append(comillas(t[3])).append(',')
                    .append(comillas(t[4])).append(",,,,\n");
        }
        SalidaEvaluacion.escribir("muestra-revision-humana.csv", csv.toString());

        assertThat(llm.n + sinRespuesta).isEqualTo(N);
        assertThat(respaldo.n).isEqualTo(N);
    }

    /** Verdad por hecho de lo que recibió cada redactor: el LLM no recibe la regla sugerida; el respaldo sí. */
    static Hechos hechos(Clasificacion c, Rasgos r, boolean incluyeRegla) {
        return new Hechos(c.perfil(), r.horizonteMeses(), r.metasActivas(), c.distribucionPb(),
                incluyeRegla ? Math.toIntExact(c.reglaSugerida().valor()) : null);
    }

    private static String comillas(String s) {
        return '"' + s.replace("\"", "\"\"") + '"';
    }

    /** Agregados por fuente de texto. */
    static final class Acumulado {
        final String fuente;
        int n, exactos, alucinacion, alucinacionExtendida, perfilIncorrecto, otroPerfil, sinAviso, horizonteAusente, horizonteIncorrecto,
                formatoNoEsVe, cifras, cifrasNoSoportadas, cualitativas, cualitativasNoSoportadas, generales;
        final List<String> ejemplosFallo = new ArrayList<>();

        Acumulado(String fuente) {
            this.fuente = fuente;
        }

        void sumar(Juicio j) {
            n++;
            exactos += j.exacto() ? 1 : 0;
            alucinacion += j.alucinacion() ? 1 : 0;
            alucinacionExtendida += j.alucinacionExtendida() ? 1 : 0;
            perfilIncorrecto += j.mencionaPerfilCorrecto() ? 0 : 1;
            otroPerfil += j.mencionaOtroPerfil() ? 1 : 0;
            sinAviso += j.avisoPresente() ? 0 : 1;
            horizonteAusente += j.horizonteMencionado() ? 0 : 1;
            horizonteIncorrecto += j.horizonteMencionado() && !j.horizonteCorrecto() ? 1 : 0;
            formatoNoEsVe += j.formatoEsVe() ? 0 : 1;
            cifras += j.cifras();
            cifrasNoSoportadas += j.cifrasNoSoportadas();
            cualitativas += j.cualitativasVerificables();
            cualitativasNoSoportadas += j.cualitativasNoSoportadas();
            generales += j.afirmacionesGenerales();
            if ((!j.exacto() || j.alucinacionExtendida()) && ejemplosFallo.size() < 5) {
                ejemplosFallo.add(j.afirmaciones().stream().filter(a -> !a.soportada()).map(a -> a.tipo() + ": " + a.motivo()).toList()
                        + (j.avisoPresente() ? "" : " [sin aviso]") + (j.horizonteMencionado() ? "" : " [sin horizonte]"));
            }
        }

        Map<String, Object> reporte() {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("fuente", fuente);
            m.put("n", n);
            m.put("exactos", exactos);
            m.put("exactitud", tasa(exactos, n));
            m.put("textosConAlucinacion", alucinacion);
            m.put("tasaAlucinacionPorTexto", tasa(alucinacion, n));
            m.put("textosConAlucinacionExtendida", alucinacionExtendida);
            m.put("tasaAlucinacionExtendidaPorTexto", tasa(alucinacionExtendida, n));
            m.put("afirmacionesNumericas", cifras);
            m.put("afirmacionesNumericasNoSoportadas", cifrasNoSoportadas);
            m.put("tasaAlucinacionPorAfirmacionNumerica", tasa(cifrasNoSoportadas, cifras));
            m.put("afirmacionesCualitativasVerificables", cualitativas);
            m.put("afirmacionesCualitativasNoSoportadas", cualitativasNoSoportadas);
            m.put("afirmacionesGeneralesParaRevisionHumana", generales);
            m.put("perfilCorrectoNoMencionado", perfilIncorrecto);
            m.put("mencionaOtroPerfil", otroPerfil);
            m.put("sinAviso", sinAviso);
            m.put("horizonteAusente", horizonteAusente);
            m.put("horizonteIncorrecto", horizonteIncorrecto);
            m.put("textosConFormatoNoEsVe", formatoNoEsVe);
            m.put("ejemplosDeFallo", ejemplosFallo);
            return m;
        }

        private static Double tasa(int a, int b) {
            return b == 0 ? null : (double) a / b;
        }
    }
}
