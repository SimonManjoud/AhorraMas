package ve.impulsatech.ahorramas.compartido.seguridad;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.util.ServletRequestPathUtils;

/**
 * R7 · Fase E (E-5, C-05): {@code ahorra.seguridad.cors-origenes} nunca admite comodines ni el origen {@code null}, en ninguna
 * de sus formas. {@code CorsConfiguration.checkOrigin} compara sin distinguir mayúsculas, así que {@code NULL} también cuenta.
 */
class CorsOrigenesTest {

    private static UrlBasedCorsConfigurationSource fuente(String... origenes) {
        MockEnvironment env = new MockEnvironment();
        for (int i = 0; i < origenes.length; i++) {
            env.setProperty("ahorra.seguridad.cors-origenes[" + i + "]", origenes[i]);
        }
        return (UrlBasedCorsConfigurationSource) new SeguridadConfig().corsConfigurationSource(env);
    }

    private static MockHttpServletRequest preflight(String ruta) {
        MockHttpServletRequest r = new MockHttpServletRequest("OPTIONS", ruta);
        ServletRequestPathUtils.parseAndCache(r);
        return r;
    }

    @Test
    void unComodinOElOrigenNullDetienenElArranque() {
        for (String prohibido : List.of("*", "null", " null ", "NULL", "Null", "http://*.x", "https://*.ahorramas.test")) {
            assertThatThrownBy(() -> fuente("http://localhost:8070", prohibido)).as("'%s'", prohibido)
                    .isInstanceOf(IllegalStateException.class).hasMessageContaining("no admite comodines ni el origen 'null'");
        }
    }

    @Test
    void elOrigenExactoEsValidoYSoloAplicaABackofficeYDemo() {
        UrlBasedCorsConfigurationSource f = fuente("http://localhost:8070", " http://127.0.0.1:8070 ");
        CorsConfiguration c = f.getCorsConfiguration(preflight("/api/v1/backoffice/kpis"));
        assertThat(c).isNotNull();
        assertThat(c.getAllowedOrigins()).containsExactly("http://localhost:8070", "http://127.0.0.1:8070");
        assertThat(c.getAllowCredentials()).isFalse();
        assertThat(c.checkOrigin("http://localhost:8070")).isEqualTo("http://localhost:8070");
        assertThat(c.checkOrigin("null")).isNull();
        assertThat(c.checkOrigin("https://atacante.example")).isNull();
        assertThat(f.getCorsConfiguration(preflight("/api/v1/demo/reloj"))).isNotNull();
        assertThat(f.getCorsConfiguration(preflight("/api/v1/me"))).as("el resto del API sin CORS").isNull();
    }

    @Test
    void sinOrigenesNoSeRegistraCors() {
        assertThat(fuente().getCorsConfiguration(preflight("/api/v1/backoffice/kpis"))).isNull();
    }

    /**
     * Seguridad ronda 3 · C-16 (Codex H-05): {@code setAllowedOrigins} separa por comas y quita la barra final, así que estas
     * entradas pasaban la guarda anterior y terminaban habilitando {@code null} u otro origen. Ahora cada entrada debe ser UN
     * origen http(s)://host[:puerto] exacto, y se revalida la lista efectiva.
     */
    @Test
    void unaEntradaCompuestaONoCanonicaDetieneElArranque() {
        for (String malo : List.of("http://localhost:8070,null", "http://localhost:8070, null", "null/", "NULL/", "http://localhost:8070/",
                "http://localhost:8070/tablero", "http://a.test,http://b.test", "localhost:8070", "ftp://localhost:8070", "file://",
                "http://localhost:8070?x=1", "http://usuario@localhost:8070", "http://localhost:99999x", "http://local host:8070")) {
            assertThatThrownBy(() -> fuente("http://127.0.0.1:8070", malo)).as("'%s'", malo).isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("ahorra.seguridad.cors-origenes");
        }
    }

    /** Lo que de verdad hace Spring con esas entradas (motivo de C-16): la normalización convierte "null/" en el origen opaco. */
    @Test
    void springNormalizaComasYBarraFinal() {
        CorsConfiguration c = new CorsConfiguration();
        c.setAllowedOrigins(List.of("http://localhost:8070,null"));
        assertThat(c.checkOrigin("null")).as("la coma habilitaba null").isNotNull();
        CorsConfiguration d = new CorsConfiguration();
        d.setAllowedOrigins(List.of("null/"));
        assertThat(d.checkOrigin("null")).as("la barra final también").isNotNull();
    }

    @Test
    void losOrigenesExactosLocalesYHttpsSiguenValiendo() {
        UrlBasedCorsConfigurationSource f = fuente("http://localhost:8070", "http://127.0.0.1:8070", "https://tablero.ahorramas.test",
                "http://[::1]:8070");
        CorsConfiguration c = f.getCorsConfiguration(preflight("/api/v1/backoffice/kpis"));
        assertThat(c).isNotNull();
        assertThat(c.checkOrigin("https://tablero.ahorramas.test")).isNotNull();
        assertThat(c.checkOrigin("http://localhost:8070")).isNotNull();
        assertThat(c.checkOrigin("null")).isNull();
    }

    /** Motivo del equalsIgnoreCase: el propio Spring trata "NULL" configurado como equivalente al Origin "null". */
    @Test
    void springComparaOrigenesSinDistinguirMayusculas() {
        CorsConfiguration c = new CorsConfiguration();
        c.setAllowedOrigins(List.of("NULL"));
        assertThat(c.checkOrigin("null")).isNotNull();
    }

    // ------------------------------------------------------------------------------ Ronda 4 (final U-27): E-15 (C-16 residual)

    /** Autoridad inválida o forma no canónica: pasaría el arranque y luego no coincidiría con ningún Origin real (CORS roto sin aviso). */
    @Test
    void unaAutoridadInvalidaOUnaFormaNoCanonicaDetienenElArranque() {
        for (String malo : List.of("http://localhost:99999", "http://localhost:0", "http://[:::]:8070", "http://[::g]:8070", "https://panel.test:443",
                "http://panel.test:80", "http://localhost:08070", "HTTP://LOCALHOST:8070", "http://Localhost:8070", "http://localhost.:8070",
                "http://999.1.1.1:8070", "http://127.0.0.01:8070", "http://local_host:8070", "http://localhost:8070#x")) {
            assertThatThrownBy(() -> fuente("http://127.0.0.1:8070", malo)).as("'%s'", malo).isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("forma canónica").hasMessageNotContaining(malo);
        }
    }

    /** Las cuatro formas canónicas del cierre: cada una se acepta y checkOrigin devuelve el Origin tal como lo serializa el navegador. */
    @Test
    void lasFormasCanonicasSeAceptanYCoincidenConElOriginDelNavegador() {
        List<String> buenas = List.of("http://localhost:8070", "http://127.0.0.1:8070", "http://[::1]:8070", "https://panel.test");
        CorsConfiguration c = fuente(buenas.toArray(String[]::new)).getCorsConfiguration(preflight("/api/v1/backoffice/kpis"));
        assertThat(c).isNotNull();
        for (String origen : buenas) {
            assertThat(c.checkOrigin(origen)).as(origen).isEqualTo(origen);
        }
        assertThat(c.checkOrigin("null")).isNull();
        assertThat(SeguridadConfig.origenCanonico("https://panel.test:443")).as("la forma canónica quita el puerto por defecto")
                .isEqualTo("https://panel.test");
    }
}
