package ve.impulsatech.ahorramas;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.core.Ordered;
import org.springframework.web.filter.OncePerRequestFilter;
import ve.impulsatech.ahorramas.soporte.PruebaIntegracion;

/**
 * R7 · Remediaciones de configuración de seguridad: CORS solo para orígenes exactos configurados (antes
 * {@code allowedOriginPatterns("*")}) y la página {@code /error} sin mensajes internos (antes {@code include-message: always}).
 */
@Import(CorsYErroresIntegracionTest.FiltroQueFalla.class)
class CorsYErroresIntegracionTest extends PruebaIntegracion {

    static final String PERMITIDO = "http://localhost:8070";   // application-test.yml → ahorra.seguridad.cors-origenes
    static final HttpClient HTTP = HttpClient.newHttpClient();
    static final String RUTA_FALLA = "/api/v1/prueba-solo-test/error-interno";
    static final String TEXTO_INTERNO = "DETALLE-INTERNO jdbc:postgresql://bd-interna:5432 usuario=ahorramas";

    /**
     * Solo pruebas: un filtro (antes de Spring Security, fuera de ManejadorErrores) que lanza una excepción con texto
     * interno, para que el error llegue al contenedor y termine en {@code /error} — el camino que include-message controla.
     */
    @TestConfiguration(proxyBeanMethods = false)
    static class FiltroQueFalla {
        @Bean
        FilterRegistrationBean<OncePerRequestFilter> filtroQueFalla() {
            FilterRegistrationBean<OncePerRequestFilter> r = new FilterRegistrationBean<>(new OncePerRequestFilter() {
                @Override
                protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain cadena)
                        throws ServletException, IOException {
                    if (RUTA_FALLA.equals(req.getRequestURI())) {
                        throw new IllegalStateException(TEXTO_INTERNO);
                    }
                    cadena.doFilter(req, res);
                }
            });
            r.setOrder(Ordered.HIGHEST_PRECEDENCE);
            return r;
        }
    }

    private String base() {
        return "http://localhost:" + env.getProperty("local.server.port");
    }

    private HttpResponse<String> preflight(String ruta, String origen) throws Exception {
        return HTTP.send(HttpRequest.newBuilder(URI.create(base() + ruta)).method("OPTIONS", HttpRequest.BodyPublishers.noBody())
                .header("Origin", origen).header("Access-Control-Request-Method", "POST")
                .header("Access-Control-Request-Headers", "content-type").build(), HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void elOrigenConfiguradoRecibeCabecerasCors() throws Exception {
        var r = preflight("/api/v1/backoffice/auth/login", PERMITIDO);
        assertThat(r.statusCode()).isEqualTo(200);
        assertThat(r.headers().firstValue("Access-Control-Allow-Origin")).contains(PERMITIDO);
        assertThat(r.headers().firstValue("Access-Control-Allow-Credentials")).isEmpty();

        var login = HTTP.send(HttpRequest.newBuilder(URI.create(base() + "/api/v1/backoffice/auth/login"))
                .header("Origin", PERMITIDO).header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(Map.of("correoCorporativo", "admin@ahorramas.test", "clave", "demo"))))
                .build(), HttpResponse.BodyHandlers.ofString());
        assertThat(login.statusCode()).isEqualTo(200);
        assertThat(login.headers().firstValue("Access-Control-Allow-Origin")).contains(PERMITIDO);
    }

    @Test
    void unOrigenAjenoEsRechazadoYNoRecibeCabeceras() throws Exception {
        var r = preflight("/api/v1/backoffice/auth/login", "https://atacante.example");
        assertThat(r.statusCode()).isEqualTo(403);
        assertThat(r.headers().firstValue("Access-Control-Allow-Origin")).isEmpty();
        var get = HTTP.send(HttpRequest.newBuilder(URI.create(base() + "/api/v1/backoffice/kpis")).header("Origin", "https://atacante.example")
                .GET().build(), HttpResponse.BodyHandlers.ofString());
        assertThat(get.headers().firstValue("Access-Control-Allow-Origin")).isEmpty();
    }

    @Test
    void elRestoDelApiNoTieneCorsNiParaElOrigenPermitido() throws Exception {
        var r = preflight("/api/v1/metas", PERMITIDO);
        assertThat(r.headers().firstValue("Access-Control-Allow-Origin")).isEmpty();
    }

    @Test
    void unErrorFueraDeManejadorErroresNoExponeElMensajeInterno() throws Exception {
        var r = HTTP.send(HttpRequest.newBuilder(URI.create(base() + RUTA_FALLA)).header("Accept", "application/json").GET().build(),
                HttpResponse.BodyHandlers.ofString());
        assertThat(r.statusCode()).isEqualTo(500);
        // con include-message: always este cuerpo traía TEXTO_INTERNO (verificado como control negativo, ver -seg-cambios.md)
        assertThat(r.body()).doesNotContain("DETALLE-INTERNO").doesNotContain("jdbc:").doesNotContain("\"message\"")
                .doesNotContain("\"trace\"").doesNotContain("\"exception\"").doesNotContain("IllegalStateException");
    }
}
