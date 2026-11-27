package ve.impulsatech.ahorramas.compartido.seguridad;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.regex.Pattern;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * Seguridad transversal (rol del API Gateway + validación de JWT del C4):
 * stateless, tokens de vida corta, alcance por endpoint y anulación de sesiones de dispositivos revocados.
 */
@Configuration(proxyBeanMethods = false)
public class SeguridadConfig {

    /** Fallo rápido si faltan o son débiles las llaves, antes de crear cualquier otro bean (static: es un BeanFactoryPostProcessor). */
    @Bean
    static ValidadorSecretos validadorSecretos() {
        return new ValidadorSecretos();
    }

    @Bean
    SecurityFilterChain cadenaSeguridad(HttpSecurity http, JwtDecoder decoder) throws Exception {
        http.csrf(c -> c.disable())
                .cors(c -> { })
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> a
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers("/api/v1/auth/registro", "/api/v1/auth/login",
                                "/api/v1/consentimientos/callback", "/api/v1/backoffice/auth/login",
                                "/api/v1/demo/**", "/backoffice/**", "/actuator/health", "/actuator/info", "/error",
                                "/", "/index.html").permitAll()
                        .requestMatchers("/api/v1/saldo-rapido").hasAuthority("SCOPE_saldo:leer")
                        .requestMatchers("/api/v1/backoffice/**", "/actuator/modulith").hasAuthority("SCOPE_operador")
                        .anyRequest().hasAuthority("SCOPE_sesion"))
                .oauth2ResourceServer(o -> o
                        .jwt(j -> j.decoder(decoder).jwtAuthenticationConverter(convertidor()))
                        .authenticationEntryPoint((req, res, ex) -> escribirError(res, 401, "NO_AUTENTICADO", "Tu sesión no es válida o expiró"))
                        .accessDeniedHandler((req, res, ex) -> escribirError(res, 403, "PROHIBIDO", "No tienes permiso para esta operación")))
                .exceptionHandling(e -> e
                        .authenticationEntryPoint((req, res, ex) -> escribirError(res, 401, "NO_AUTENTICADO", "Se requiere autenticación"))
                        .accessDeniedHandler((req, res, ex) -> escribirError(res, 403, "PROHIBIDO", "No tienes permiso para esta operación")));
        return http.build();
    }

    /**
     * CORS solo para las rutas que consumen herramientas web de operación desde otro origen (el tablero de KPIs en
     * {@code tablero-kpis/} y el modo demo) y solo para los orígenes EXACTOS de {@code ahorra.seguridad.cors-origenes}
     * (sin comodines ni credenciales). Sin orígenes configurados no se registra CORS. La app móvil no lo necesita y el
     * resto del API sigue sin CORS.
     */
    /** Un origen web exacto: esquema http/https, host (nombre, IPv4 o IPv6 entre corchetes) y puerto opcional. Nada más. */
    static final Pattern ORIGEN_EXACTO = Pattern.compile("(?i)https?://(?:[a-z0-9](?:[a-z0-9-]*[a-z0-9])?(?:[.][a-z0-9](?:[a-z0-9-]*[a-z0-9])?)*"
            + "|[\\[][0-9a-f:.]+[\\]])(?::[0-9]{1,5})?");

    /**
     * Seguridad E-15 (C-16 residual): la forma canónica del origen según {@link java.net.URI}, o {@code null} si no es un origen
     * válido. Exige esquema http/https, host (nombre sin punto final, IPv4 con octetos ≤ 255 o IPv6 entre corchetes que el
     * analizador de literales acepte, sin consulta DNS), puerto -1 o 1..65535, y nada de usuario, ruta, consulta ni fragmento.
     * La forma canónica va en minúsculas y sin el puerto por defecto (80/443): es la que el navegador manda en {@code Origin}. Una
     * entrada que no sea igual a su forma canónica nunca coincidiría con un {@code Origin} real (CORS roto sin aviso).
     */
    static String origenCanonico(String origen) {
        java.net.URI u;
        try {
            u = new java.net.URI(origen);
        } catch (java.net.URISyntaxException e) {
            return null;
        }
        String esquema = u.getScheme() == null ? null : u.getScheme().toLowerCase(java.util.Locale.ROOT);
        String host = u.getHost();
        if (!("http".equals(esquema) || "https".equals(esquema)) || host == null || host.endsWith(".") || u.getRawUserInfo() != null
                || !(u.getRawPath() == null || u.getRawPath().isEmpty()) || u.getRawQuery() != null || u.getRawFragment() != null) {
            return null;
        }
        int puerto = u.getPort();
        if (puerto == 0 || puerto > 65_535 || puerto < -1) {
            return null;
        }
        String hostMin = host.toLowerCase(java.util.Locale.ROOT);
        if (hostMin.startsWith("[")) {
            try {
                if (!(java.net.InetAddress.getByName(hostMin.substring(1, hostMin.length() - 1)) instanceof java.net.Inet6Address)) {
                    return null;
                }
            } catch (java.net.UnknownHostException | RuntimeException e) {
                return null;
            }
        } else if (hostMin.matches("[0-9.]+") && !esIpv4(hostMin)) {
            return null;
        }
        boolean porDefecto = puerto == -1 || "http".equals(esquema) && puerto == 80 || "https".equals(esquema) && puerto == 443;
        return esquema + "://" + hostMin + (porDefecto ? "" : ":" + puerto);
    }

    private static boolean esIpv4(String host) {
        String[] o = host.split("[.]", -1);
        if (o.length != 4) {
            return false;
        }
        for (String x : o) {
            if (x.isEmpty() || x.length() > 3 || x.length() > 1 && x.startsWith("0") || Integer.parseInt(x) > 255) {
                return false;
            }
        }
        return true;
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource(Environment env) {
        List<String> origenes = Binder.get(env).bind("ahorra.seguridad.cors-origenes", Bindable.listOf(String.class)).orElse(List.of())
                .stream().map(String::strip).filter(o -> !o.isEmpty()).toList();
        UrlBasedCorsConfigurationSource fuente = new UrlBasedCorsConfigurationSource();
        if (origenes.isEmpty()) {
            return fuente;
        }
        // CorsConfiguration.checkOrigin compara sin distinguir mayúsculas (spring-web 7.0.10): "NULL" también habilitaría Origin: null
        if (origenes.stream().anyMatch(o -> o.contains("*") || o.equalsIgnoreCase("null"))) {
            throw new IllegalStateException("ahorra.seguridad.cors-origenes no admite comodines ni el origen 'null'");
        }
        // C-16: setAllowedOrigins separa por comas y quita la barra final, así que "http://a,null" o "null/" pasarían la guarda
        // anterior y terminarían habilitando el origen opaco. Cada entrada debe ser UN origen http(s)://host[:puerto] exacto.
        for (String o : origenes) {
            if (!ORIGEN_EXACTO.matcher(o).matches() || !o.equals(origenCanonico(o))) {
                throw new IllegalStateException("ahorra.seguridad.cors-origenes: cada entrada debe ser un solo origen http(s)://host[:puerto]"
                        + " en forma canónica (minúsculas, puerto válido y sin el puerto por defecto ni ceros iniciales), sin ruta, barra final,"
                        + " comas ni espacios");
            }
        }
        CorsConfiguration c = new CorsConfiguration();
        c.setAllowedOrigins(origenes);
        // y se revalida la lista EFECTIVA (ya normalizada por Spring): nunca debe diferir de lo validado
        if (c.getAllowedOrigins() == null || !c.getAllowedOrigins().equals(origenes)) {
            throw new IllegalStateException("ahorra.seguridad.cors-origenes: la lista efectiva de orígenes difiere de la configurada");
        }
        c.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        c.setAllowedHeaders(List.of("Authorization", "Content-Type", "Idempotency-Key"));
        c.setAllowCredentials(false);
        c.setMaxAge(3600L);
        fuente.registerCorsConfiguration("/api/v1/backoffice/**", c);
        fuente.registerCorsConfiguration("/api/v1/demo/**", c);
        return fuente;
    }

    @Bean
    JwtDecoder jwtDecoder(@Value("${ahorra.seguridad.jwt-secreto}") String secreto, ObjectProvider<ValidadorSesion> validador) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(ServicioTokens.clave(secreto)).macAlgorithm(MacAlgorithm.HS256).build();
        OAuth2TokenValidator<Jwt> dispositivo = jwt -> {
            String tipo = jwt.getClaimAsString(ServicioTokens.TIPO);
            Object disp = jwt.getClaim(ServicioTokens.DISPOSITIVO);
            ValidadorSesion v = validador.getIfAvailable();
            if (v == null || disp == null || tipo == null || "operador".equals(tipo)) {
                return OAuth2TokenValidatorResult.success();
            }
            long idUsuario = Long.parseLong(jwt.getSubject());
            long idDispositivo = ((Number) disp).longValue();
            boolean valido = "saldo".equals(tipo) ? v.saldoRapidoActivo(idUsuario, idDispositivo) : v.dispositivoActivo(idUsuario, idDispositivo);
            return valido ? OAuth2TokenValidatorResult.success()
                    : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "Dispositivo revocado", null));
        };
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(JwtValidators.createDefaultWithIssuer("ahorra-mas"), dispositivo));
        return decoder;
    }

    private static JwtAuthenticationConverter convertidor() {
        JwtGrantedAuthoritiesConverter alcances = new JwtGrantedAuthoritiesConverter();
        JwtAuthenticationConverter c = new JwtAuthenticationConverter();
        c.setJwtGrantedAuthoritiesConverter(jwt -> {
            Collection<GrantedAuthority> autoridades = new ArrayList<>(alcances.convert(jwt));
            String rol = jwt.getClaimAsString(ServicioTokens.ROL);
            if (rol != null) {
                autoridades.add(new SimpleGrantedAuthority("ROL_" + rol));
            }
            return List.copyOf(autoridades);
        });
        return c;
    }

    static void escribirError(HttpServletResponse res, int status, String codigo, String mensaje) throws IOException {
        res.setStatus(status);
        res.setContentType("application/json;charset=UTF-8");
        res.getWriter().write("{\"codigo\":\"" + codigo + "\",\"mensaje\":\"" + mensaje + "\",\"detalles\":{}}");
    }
}
