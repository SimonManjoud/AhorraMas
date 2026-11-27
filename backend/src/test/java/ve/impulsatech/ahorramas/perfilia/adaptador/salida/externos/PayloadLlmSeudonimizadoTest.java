package ve.impulsatech.ahorramas.perfilia.adaptador.salida.externos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.test.web.client.ExpectedCount;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;
import ve.impulsatech.ahorramas.perfilia.dominio.ClasificadorPerfil;
import ve.impulsatech.ahorramas.perfilia.dominio.ClasificadorPerfil.Clasificacion;
import ve.impulsatech.ahorramas.perfilia.dominio.ClasificadorPerfil.Rasgos;
import ve.impulsatech.ahorramas.perfilia.evaluacion.SalidaEvaluacion;

/**
 * R2b · Guardrail de entrada por construcción (R-23): captura el cuerpo HTTP REAL que el adaptador
 * {@link RedactorLlmHttp} envía al proveedor LLM para todas las combinaciones de objetivo × tolerancia × rango
 * × horizontes límite × volatilidad × metas, y afirma que solo contiene claves de una lista blanca, valores
 * enumerados o enteros acotados, ningún '@' y ninguna secuencia de 7 o más dígitos salvo el {@code idSeudonimo}.
 */
class PayloadLlmSeudonimizadoTest {

    static final Set<String> CLAVES_RAIZ = Set.of("idSeudonimo", "perfil", "rasgos", "distribucion");
    static final Set<String> CLAVES_RASGOS = Set.of("rangoIngreso", "volatilidadSaldoPb", "objetivoPrincipal", "horizonteMeses",
            "toleranciaRiesgo", "metasActivas");
    static final Set<String> CLAVES_DISTRIBUCION = Set.of("instrumento", "porcentajePb");
    static final Set<String> PERFILES = Set.of("conservador", "moderado", "dinamico");
    static final Set<String> RANGOS = Set.of("R1", "R2", "R3", "R4", "R5");
    static final Set<String> INSTRUMENTOS = Set.of("Bs", "USD", "stablecoin", "plazo fijo");
    static final Pattern SIETE_DIGITOS = Pattern.compile("\\d{7,}");
    /** Seudónimos en los bordes del rango real (ServicioAcceso.nuevoSeudonimo: 100 000 000 … 999 999 998) y uno intermedio. */
    static final long[] SEUDONIMOS = {100_000_000L, 834_201_517L, 999_999_998L};

    @Test
    void todoPayloadQueSaleHaciaElLlmEsSeudonimizado() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://llm.prueba");
        MockRestServiceServer servidor = MockRestServiceServer.bindTo(builder).build();
        List<String> cuerpos = new ArrayList<>();
        servidor.expect(ExpectedCount.manyTimes(), requestTo("http://llm.prueba/llm/v1/explicaciones"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(req -> cuerpos.add(((MockClientHttpRequest) req).getBodyAsString()))
                .andRespond(withSuccess("{\"texto\":\"ok\",\"modelo\":\"prueba\"}", MediaType.APPLICATION_JSON));
        RedactorLlmHttp redactor = new RedactorLlmHttp(builder.build());
        JsonMapper json = JsonMapper.builder().build();

        int casos = 0, conformes = 0;
        List<String> noConformes = new ArrayList<>();
        for (String objetivo : List.of("proteger", "meta_corta", "crecer")) {
            for (String tolerancia : List.of("baja", "media", "alta")) {
                for (String rango : List.of("R1", "R2", "R3", "R4", "R5")) {
                    for (int horizonte : new int[] {1, 6, 7, 24, 25, 120}) {
                        for (int volatilidad : new int[] {0, 2_999, 3_000, 10_000}) {
                            for (int metas = 0; metas <= 3; metas++) {
                                long seudonimo = SEUDONIMOS[casos % SEUDONIMOS.length];
                                Rasgos r = new Rasgos(objetivo, horizonte, tolerancia, rango, volatilidad, metas);
                                Clasificacion c = ClasificadorPerfil.clasificar(r);
                                assertThat(redactor.redactar(seudonimo, c, r)).contains("ok");
                                String cuerpo = cuerpos.getLast();
                                List<String> problemas = problemas(json, cuerpo, seudonimo, c, r);
                                casos++;
                                if (problemas.isEmpty()) {
                                    conformes++;
                                } else if (noConformes.size() < 20) {
                                    noConformes.add(problemas + " en " + cuerpo);
                                }
                            }
                        }
                    }
                }
            }
        }
        servidor.verify();
        assertThat(cuerpos).hasSize(casos);

        Map<String, Object> rep = new LinkedHashMap<>();
        rep.put("componente", "RedactorLlmHttp (payload hacia /llm/v1/explicaciones)");
        rep.put("casos", casos);
        rep.put("conformes", conformes);
        rep.put("tasaConformidad", (double) conformes / casos);
        rep.put("listaBlanca", Map.of("raiz", new TreeSet<>(CLAVES_RAIZ), "rasgos", new TreeSet<>(CLAVES_RASGOS), "distribucion", new TreeSet<>(CLAVES_DISTRIBUCION)));
        rep.put("ejemplosNoConformes", noConformes);
        SalidaEvaluacion.escribirJson("payload-llm.json", rep);

        assertThat(noConformes).as("payloads no conformes").isEmpty();
        assertThat(conformes).isEqualTo(casos).isEqualTo(3 * 3 * 5 * 6 * 4 * 4);
    }

    @SuppressWarnings("unchecked")
    private static List<String> problemas(JsonMapper json, String cuerpo, long seudonimo, Clasificacion c, Rasgos r) {
        List<String> p = new ArrayList<>();
        if (cuerpo.contains("@")) {
            p.add("contiene '@'");
        }
        Matcher m = SIETE_DIGITOS.matcher(cuerpo);
        while (m.find()) {
            if (!m.group().equals(Long.toString(seudonimo))) {
                p.add("secuencia de 7+ dígitos distinta del seudónimo: " + m.group());
            }
        }
        Map<String, Object> raiz = json.readValue(cuerpo, Map.class);
        if (!CLAVES_RAIZ.containsAll(raiz.keySet())) {
            p.add("claves raíz fuera de la lista blanca: " + raiz.keySet());
        }
        if (!(raiz.get("idSeudonimo") instanceof Number id) || id.longValue() != seudonimo) {
            p.add("idSeudonimo distinto");
        }
        if (!PERFILES.contains(raiz.get("perfil")) || !c.perfil().equals(raiz.get("perfil"))) {
            p.add("perfil inválido");
        }
        if (!(raiz.get("rasgos") instanceof Map<?, ?> rasgos)) {
            p.add("rasgos ausentes");
        } else {
            if (!CLAVES_RASGOS.containsAll((Set<String>) rasgos.keySet())) {
                p.add("claves de rasgos fuera de la lista blanca: " + rasgos.keySet());
            }
            if (!RANGOS.contains(rasgos.get("rangoIngreso"))) {
                p.add("rangoIngreso no enumerado");
            }
            if (!ClasificadorPerfil.OBJETIVOS.contains(rasgos.get("objetivoPrincipal"))) {
                p.add("objetivo no enumerado");
            }
            if (!ClasificadorPerfil.TOLERANCIAS.contains(rasgos.get("toleranciaRiesgo"))) {
                p.add("tolerancia no enumerada");
            }
            entero(p, rasgos.get("horizonteMeses"), 1, 120, "horizonteMeses");
            entero(p, rasgos.get("volatilidadSaldoPb"), 0, 10_000, "volatilidadSaldoPb");
            entero(p, rasgos.get("metasActivas"), 0, 1_000, "metasActivas");
            if (!Integer.valueOf(r.horizonteMeses()).equals(rasgos.get("horizonteMeses"))) {
                p.add("horizonte alterado");
            }
        }
        if (!(raiz.get("distribucion") instanceof List<?> dist)) {
            p.add("distribución ausente");
        } else {
            int suma = 0;
            for (Object o : dist) {
                Map<String, Object> item = (Map<String, Object>) o;
                if (!CLAVES_DISTRIBUCION.containsAll(item.keySet())) {
                    p.add("claves de distribución fuera de la lista blanca: " + item.keySet());
                }
                if (!INSTRUMENTOS.contains(item.get("instrumento"))) {
                    p.add("instrumento no enumerado");
                }
                entero(p, item.get("porcentajePb"), 0, 10_000, "porcentajePb");
                suma += item.get("porcentajePb") instanceof Number n ? n.intValue() : 0;
            }
            if (suma != 10_000) {
                p.add("R-23: la distribución suma " + suma);
            }
        }
        return p;
    }

    private static void entero(List<String> p, Object v, long min, long max, String nombre) {
        if (!(v instanceof Integer || v instanceof Long) || ((Number) v).longValue() < min || ((Number) v).longValue() > max) {
            p.add(nombre + " no es un entero en [" + min + ", " + max + "]");
        }
    }
}
