package ve.impulsatech.ahorramas.compartido;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.EnumerablePropertySource;
import org.springframework.core.env.PropertySource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mock.env.MockEnvironment;
import ve.impulsatech.ahorramas.AhorraMasApplication;
import ve.impulsatech.ahorramas.compartido.seguridad.ValidadorSecretos;
import ve.impulsatech.ahorramas.compartido.seguridad.ValidadorSecretos.Secreto;

/**
 * R6 · Protección de datos en la configuración (CLAUDE.md §4.10, CP-ISO-02, CP-ISO-11): secretos fuera del perfil
 * base, llaves de desarrollo solo en perfiles de desarrollo, TLS opt-in sin protocolos obsoletos y fallo rápido real.
 */
class ConfiguracionSeguraTest {

    static final String DEV_JWT = "ZGV2LXNvbG8tYWhvcnJhLW1hcy1zZWNyZXRvLWp3dC0yNTYtYml0cy0wMDAwMDAwMA==";
    /**
     * Llaves válidas fuera de desarrollo: se GENERAN en cada corrida (Fase E, E-3). Cualquier literal del repositorio es una
     * llave publicada y el validador la rechaza fuera de local/docker/test, incluidas las de application-test.yml.
     */
    static final String[] LLAVES_OK = llavesAleatorias(4);
    /** Huella mTLS no publicada para los casos que no la prueban (generada: un literal del repositorio no valdría en prod). */
    static final String HUELLA_OK = "SHA256:" + llavesAleatorias(1)[0];

    static String[] llavesAleatorias(int n) {
        SecureRandom azar = new SecureRandom();
        String[] r = new String[n];
        for (int i = 0; i < n; i++) {
            byte[] b = new byte[32];
            azar.nextBytes(b);
            b[31] |= 1;   // E-14: un último byte cero (1 de cada 256) dejaría la llave HMAC efectiva en 31 bytes y se rechazaría
            r[i] = Base64.getEncoder().encodeToString(b);
        }
        return r;
    }

    static List<PropertySource<?>> documentos(String recurso) throws IOException {
        return new YamlPropertySourceLoader().load(recurso, new ClassPathResource(recurso));
    }

    static Object valor(PropertySource<?> doc, String clave) {
        return doc.getProperty(clave);
    }

    static String perfil(PropertySource<?> doc) {
        Object p = doc.getProperty("spring.config.activate.on-profile");
        return p == null ? null : p.toString();
    }

    @Test
    void elPerfilBaseNoTraeValoresPorDefectoParaLasLlaves() throws IOException {
        PropertySource<?> base = documentos("application.yml").stream().filter(d -> perfil(d) == null).findFirst().orElseThrow();
        for (Secreto s : ValidadorSecretos.SECRETOS) {
            assertThat(valor(base, s.propiedad())).as(s.propiedad()).isEqualTo("${" + s.variable() + "}");
        }
    }

    @Test
    void lasLlavesDeDesarrolloSoloEstanEnLocalYDockerYLasDePruebaEnTest() throws IOException {
        List<PropertySource<?>> docs = documentos("application.yml");
        List<String> perfilesConLlaves = new ArrayList<>();
        for (PropertySource<?> d : docs) {
            if (perfil(d) != null && valor(d, "ahorra.seguridad.jwt-secreto") != null) {
                perfilesConLlaves.add(perfil(d));
                for (Secreto s : ValidadorSecretos.SECRETOS) {
                    assertThat(valor(d, s.propiedad()).toString()).as(s.propiedad()).startsWith("${" + s.variable() + ":");
                }
            }
        }
        assertThat(perfilesConLlaves).containsExactly("local | docker");
        PropertySource<?> test = documentos("application-test.yml").getFirst();
        for (Secreto s : ValidadorSecretos.SECRETOS) {
            assertThat(valor(test, s.propiedad())).as(s.propiedad()).isNotNull();
            assertThat(valor(test, s.propiedad()).toString()).doesNotContain("${");
        }
    }

    @Test
    void elPerfilTlsSoloHabilitaTls12YTls13ConSuitesAead() throws IOException {
        PropertySource<?> tls = documentos("application.yml").stream().filter(d -> "tls".equals(perfil(d))).findFirst().orElseThrow();
        assertThat(valor(tls, "server.ssl.enabled")).isEqualTo(true);
        assertThat(valor(tls, "server.port")).isEqualTo(8443);
        List<String> protocolos = Arrays.stream(valor(tls, "server.ssl.enabled-protocols").toString().split(",")).map(String::strip).toList();
        assertThat(protocolos).containsExactlyInAnyOrder("TLSv1.3", "TLSv1.2").doesNotContain("TLSv1", "TLSv1.1", "SSLv3");
        List<String> suites = new ArrayList<>();
        for (String nombre : ((EnumerablePropertySource<?>) tls).getPropertyNames()) {
            if (nombre.startsWith("server.ssl.ciphers[")) {
                suites.add(valor(tls, nombre).toString());
            }
        }
        assertThat(suites).isNotEmpty().allSatisfy(s -> {
            assertThat(s).matches(".*(GCM|CHACHA20_POLY1305).*");
            assertThat(s).matches("TLS_(AES|CHACHA20)_.*|TLS_ECDHE_.*");   // TLS 1.3 o ECDHE (secreto perfecto hacia adelante)
            assertThat(s).doesNotContain("CBC", "RC4", "3DES", "NULL", "EXPORT");
        });
        // el perfil por defecto (local) sigue en HTTP 8080: TLS es opt-in
        PropertySource<?> base = documentos("application.yml").stream().filter(d -> perfil(d) == null).findFirst().orElseThrow();
        assertThat(valor(base, "server.port")).isEqualTo(8080);
        assertThat(valor(base, "server.ssl.enabled")).isNull();
    }

    @Test
    void laPaginaDeErrorNoExponeDetallesYNoSeUsanLasClavesRetiradasDeSpringBoot4() throws IOException {
        for (PropertySource<?> d : documentos("application.yml")) {
            for (String nombre : ((EnumerablePropertySource<?>) d).getPropertyNames()) {
                assertThat(nombre).as("server.error.* fue retirado en Spring Boot 4.0 (no tiene efecto)").doesNotStartWith("server.error.");
            }
        }
        PropertySource<?> base = documentos("application.yml").stream().filter(d -> perfil(d) == null).findFirst().orElseThrow();
        assertThat(valor(base, "spring.web.error.include-message")).isEqualTo("never");
        assertThat(valor(base, "spring.web.error.include-stacktrace")).isEqualTo("never");
        assertThat(valor(base, "spring.web.error.include-binding-errors")).isEqualTo("never");
        assertThat(valor(base, "spring.web.error.include-exception")).isEqualTo(false);
    }

    @Test
    void corsSinComodinesYSoloOrigenesDelTableroEnDesarrollo() throws IOException {
        List<PropertySource<?>> docs = documentos("application.yml");
        PropertySource<?> base = docs.stream().filter(d -> perfil(d) == null).findFirst().orElseThrow();
        assertThat(valor(base, "ahorra.seguridad.cors-origenes[0]")).as("el perfil base no habilita CORS").isNull();
        PropertySource<?> dev = docs.stream().filter(d -> "local | docker".equals(perfil(d))).findFirst().orElseThrow();
        assertThat(valor(dev, "ahorra.seguridad.cors-origenes[0]")).isEqualTo("http://localhost:8070");
        assertThat(valor(dev, "ahorra.seguridad.cors-origenes[1]")).isEqualTo("http://127.0.0.1:8070");
        assertThat(valor(dev, "ahorra.seguridad.cors-origenes[2]")).isNull();
    }

    // ------------------------------------------------------------------------------ ValidadorSecretos

    /**
     * Entorno con las llaves dadas, BD embebida y una huella mTLS no publicada (para que cada caso se concentre en lo suyo).
     * {@code perfil} admite una lista separada por comas.
     */
    private static MockEnvironment entorno(String perfil, String... llaves) {
        MockEnvironment env = new MockEnvironment();
        if (perfil != null) {
            env.setActiveProfiles(perfil.split(","));
        }
        for (int i = 0; i < llaves.length; i++) {
            env.setProperty(ValidadorSecretos.SECRETOS.get(i).propiedad(), llaves[i]);
        }
        env.setProperty("ahorra.base-datos-embebida.habilitada", "true");
        env.setProperty(ValidadorSecretos.HUELLA_MTLS.propiedad(), HUELLA_OK);
        return env;
    }

    /** Valor literal de una propiedad YAML ({@code ${VAR:valor}} se reduce a su valor por defecto). */
    private static String literal(Object v) {
        String t = v.toString();
        return t.startsWith("${") ? t.substring(t.indexOf(':') + 1, t.length() - 1) : t;
    }

    @Test
    void llavesCorrectasNoTienenProblemas() {
        assertThat(ValidadorSecretos.problemas(entorno("produccion", LLAVES_OK))).isEmpty();
    }

    @Test
    void faltaUnaLlaveYElMensajeNombraLaVariableSinValores() {
        var p = ValidadorSecretos.problemas(entorno("produccion", LLAVES_OK[0], LLAVES_OK[1]));
        assertThat(p).containsExactly("falta AHORRA_CLAVE_INDICE (ahorra.cifrado.clave-indice)", "falta AHORRA_CLAVE_BOVEDA (ahorra.cifrado.clave-boveda)");
        assertThat(String.join(" ", p)).doesNotContain(LLAVES_OK[0]).doesNotContain(LLAVES_OK[1]);
    }

    @Test
    void llaveCortaNoBase64ORepetidaSonRechazadas() {
        assertThat(ValidadorSecretos.problemas(entorno("produccion", "c2hvcnQ=", LLAVES_OK[1], LLAVES_OK[2], LLAVES_OK[3])))
                .containsExactly("AHORRA_JWT_SECRETO tiene 40 bits; se exigen al menos 256");
        assertThat(ValidadorSecretos.problemas(entorno("produccion", "no*es*base64", LLAVES_OK[1], LLAVES_OK[2], LLAVES_OK[3])))
                .containsExactly("AHORRA_JWT_SECRETO no es Base64 válido");
        assertThat(ValidadorSecretos.problemas(entorno("produccion", LLAVES_OK[0], LLAVES_OK[1], LLAVES_OK[2], LLAVES_OK[1])))
                .containsExactly("AHORRA_CLAVE_BOVEDA repite la llave de otro propósito (cada propósito necesita su propia llave)");
    }

    @Test
    void lasLlavesDeDesarrolloSoloSeAceptanEnPerfilesDeDesarrollo() {
        String[] conDev = {DEV_JWT, LLAVES_OK[1], LLAVES_OK[2], LLAVES_OK[3]};
        assertThat(ValidadorSecretos.problemas(entorno("produccion", conDev))).singleElement().asString()
                .startsWith("AHORRA_JWT_SECRETO es una llave de DESARROLLO").doesNotContain(DEV_JWT);
        assertThat(ValidadorSecretos.problemas(entorno("local", conDev))).isEmpty();
        assertThat(ValidadorSecretos.problemas(entorno("docker", conDev))).isEmpty();
        // Sin perfil activo rige el perfil por defecto de Spring, "default", que no es de desarrollo. Desde la Fase E (E-4) la
        // aplicación real tampoco declara spring.profiles.default: es el mismo escenario (ver elArranqueRealSinPerfilFallaRapido...).
        assertThat(ValidadorSecretos.problemas(entorno(null, conDev))).as("sin perfil activo rige 'default', que no es desarrollo")
                .singleElement().asString().contains("DESARROLLO");
    }

    /**
     * Guarda de rotación (E-3): TODO valor de llave, contraseña de BD o huella mTLS que aparece en los dos YAML del repositorio
     * (desarrollo y pruebas) se reconoce como publicado y se rechaza en producción. Si alguien rota uno sin actualizar las
     * huellas del validador, esta prueba falla.
     */
    @Test
    void todosLosValoresPublicadosEnLosDosYamlSeRechazanEnProduccion() throws IOException {
        PropertySource<?> dev = documentos("application.yml").stream().filter(d -> "local | docker".equals(perfil(d))).findFirst().orElseThrow();
        PropertySource<?> test = documentos("application-test.yml").getFirst();
        for (PropertySource<?> doc : List.of(dev, test)) {
            List<String> llaves = new ArrayList<>();
            for (Secreto s : ValidadorSecretos.SECRETOS) {
                llaves.add(literal(valor(doc, s.propiedad())));
            }
            assertThat(ValidadorSecretos.problemas(entorno("produccion", llaves.toArray(String[]::new)))).as(doc.getName())
                    .hasSize(4).allSatisfy(m -> assertThat(m).contains("llave de DESARROLLO o de PRUEBAS"));
            MockEnvironment conHuella = entorno("produccion", LLAVES_OK);
            conHuella.setProperty(ValidadorSecretos.HUELLA_MTLS.propiedad(), literal(valor(doc, ValidadorSecretos.HUELLA_MTLS.propiedad())));
            assertThat(ValidadorSecretos.problemas(conHuella)).as(doc.getName()).singleElement().asString()
                    .startsWith("AHORRA_HUELLA_MTLS es una huella mTLS de DESARROLLO o de PRUEBAS");
        }
        MockEnvironment conClave = entornoBdExterna("produccion", literal(valor(dev, "spring.datasource.password")));
        assertThat(ValidadorSecretos.problemas(conClave)).singleElement().asString()
                .startsWith("AHORRA_DB_PASSWORD es la contraseña de BD de DESARROLLO");
    }

    // ------------------------------------------------------------------------------ Fase E (E-2, E-3)

    private static MockEnvironment entornoBdExterna(String perfil, String claveBd) {
        MockEnvironment env = entorno(perfil, LLAVES_OK);
        env.setProperty("ahorra.base-datos-embebida.habilitada", "false");
        env.setProperty("spring.datasource.url", "jdbc:postgresql://bd.interna:5432/ahorramas");
        env.setProperty("spring.datasource.username", "nucleo");
        if (claveBd != null) {
            env.setProperty("spring.datasource.password", claveBd);
        }
        return env;
    }

    @Test
    void elPerfilBaseNoTraeCredencialesDeDesarrollo() throws IOException {
        PropertySource<?> base = documentos("application.yml").stream().filter(d -> perfil(d) == null).findFirst().orElseThrow();
        Pattern sensible = Pattern.compile(".*(password|secreto|clave|huella).*");
        List<String> revisadas = new ArrayList<>();
        for (String nombre : ((EnumerablePropertySource<?>) base).getPropertyNames()) {
            if (sensible.matcher(nombre).matches()) {
                revisadas.add(nombre);
                assertThat(valor(base, nombre).toString()).as(nombre + ": solo ${VARIABLE}, sin valor por defecto ni literal")
                        .matches("\\$\\{[A-Z0-9_]+\\}");
            }
        }
        assertThat(revisadas).contains("spring.datasource.password", "ahorra.integraciones.huella-certificado-mtls", "ahorra.seguridad.jwt-secreto",
                "ahorra.cifrado.clave-pii", "ahorra.cifrado.clave-indice", "ahorra.cifrado.clave-boveda");
    }

    @Test
    void lasVariantesDeTextoDeUnaLlavePublicadaTambienSeRechazan() {
        String sinRelleno = DEV_JWT.substring(0, DEV_JWT.length() - 2);                               // ...MDAwMA
        String noCanonica = DEV_JWT.substring(0, DEV_JWT.length() - 3) + "B==";                       // ...MDAwMB==, mismos bytes
        assertThat(Base64.getDecoder().decode(sinRelleno)).isEqualTo(Base64.getDecoder().decode(DEV_JWT));
        assertThat(Base64.getDecoder().decode(noCanonica)).isEqualTo(Base64.getDecoder().decode(DEV_JWT));
        for (String variante : List.of(sinRelleno, noCanonica)) {
            assertThat(ValidadorSecretos.problemas(entorno("produccion", variante, LLAVES_OK[1], LLAVES_OK[2], LLAVES_OK[3])))
                    .singleElement().asString().startsWith("AHORRA_JWT_SECRETO es una llave de DESARROLLO").doesNotContain(variante);
        }
        // la llave repetida también se detecta por los bytes, no por el texto (32 bytes en Base64 terminan en un '=')
        String otraForma = LLAVES_OK[0].substring(0, LLAVES_OK[0].length() - 1);
        assertThat(ValidadorSecretos.problemas(entorno("produccion", LLAVES_OK[0], LLAVES_OK[1], LLAVES_OK[2], otraForma)))
                .containsExactly("AHORRA_CLAVE_BOVEDA repite la llave de otro propósito (cada propósito necesita su propia llave)");
    }

    @Test
    void unaLlaveConEspaciosOSaltosDeLineaSeRechazaSinMostrarla() {
        for (String conEspacio : List.of(LLAVES_OK[0] + "\n", " " + LLAVES_OK[0], LLAVES_OK[0] + "\r\n",
                LLAVES_OK[0].substring(0, 10) + " " + LLAVES_OK[0].substring(10))) {
            for (String perfil : List.of("produccion", "local")) {
                assertThat(ValidadorSecretos.problemas(entorno(perfil, conEspacio, LLAVES_OK[1], LLAVES_OK[2], LLAVES_OK[3])))
                        .containsExactly("AHORRA_JWT_SECRETO contiene espacios o saltos de línea");
            }
        }
    }

    @Test
    void cadaLlaveDePruebaSeRechazaEnProduccionYSeAceptaEnTest() throws IOException {
        PropertySource<?> test = documentos("application-test.yml").getFirst();
        for (int i = 0; i < ValidadorSecretos.SECRETOS.size(); i++) {
            String[] llaves = LLAVES_OK.clone();
            llaves[i] = valor(test, ValidadorSecretos.SECRETOS.get(i).propiedad()).toString();
            assertThat(ValidadorSecretos.problemas(entorno("produccion", llaves))).singleElement().asString()
                    .startsWith(ValidadorSecretos.SECRETOS.get(i).variable() + " es una llave de DESARROLLO o de PRUEBAS");
            assertThat(ValidadorSecretos.problemas(entorno("test", llaves))).isEmpty();
        }
    }

    @Test
    void unPerfilDeDesarrolloNoSeCombinaConOtroQueNoLoSea() {
        String[] conDev = {DEV_JWT, LLAVES_OK[1], LLAVES_OK[2], LLAVES_OK[3]};
        for (String combinacion : List.of("prod,docker", "prod,local", "produccion,test", "docker,staging")) {
            List<String> p = ValidadorSecretos.problemas(entorno(combinacion, conDev));
            assertThat(p).as(combinacion).anySatisfy(m -> assertThat(m).startsWith("combinación de perfiles no permitida"))
                    .anySatisfy(m -> assertThat(m).startsWith("AHORRA_JWT_SECRETO es una llave de DESARROLLO"));
        }
        assertThat(ValidadorSecretos.problemas(entorno("local,tls", conDev))).isEmpty();
        assertThat(ValidadorSecretos.problemas(entorno("docker", conDev))).isEmpty();
        assertThat(ValidadorSecretos.problemas(entorno("tls", conDev))).as("tls solo no es desarrollo").singleElement().asString()
                .contains("llave de DESARROLLO");
        assertThat(ValidadorSecretos.problemas(entorno("produccion", LLAVES_OK))).isEmpty();
    }

    @Test
    void sinBdEmbebidaSeExigenLasCredencialesYLaContrasenaPublicadaSeRechazaFueraDeDesarrollo() {
        MockEnvironment sinNada = entornoBdExterna("produccion", null);
        sinNada.setProperty("spring.datasource.url", "");
        sinNada.setProperty("spring.datasource.username", "");
        assertThat(ValidadorSecretos.problemas(sinNada)).containsExactly("falta AHORRA_DB_URL (spring.datasource.url)",
                "falta AHORRA_DB_USER (spring.datasource.username)", "falta AHORRA_DB_PASSWORD (spring.datasource.password)");
        assertThat(ValidadorSecretos.problemas(entornoBdExterna("produccion", "ahorramas"))).singleElement().asString()
                .startsWith("AHORRA_DB_PASSWORD es la contraseña de BD de DESARROLLO").doesNotContain(": ahorramas");
        assertThat(ValidadorSecretos.problemas(entornoBdExterna("produccion", "ahorramas\n"))).as("con salto de línea").hasSize(1);
        for (String perfil : List.of("local", "docker", "test")) {
            assertThat(ValidadorSecretos.problemas(entornoBdExterna(perfil, "ahorramas"))).as(perfil).isEmpty();
        }
        assertThat(ValidadorSecretos.problemas(entornoBdExterna("produccion", llavesAleatorias(1)[0]))).isEmpty();
        // con BD embebida las credenciales no se usan y no se exigen
        assertThat(ValidadorSecretos.problemas(entorno("produccion", LLAVES_OK))).isEmpty();
    }

    @Test
    void laHuellaMtlsEsObligatoriaYLasPublicadasSeRechazanFueraDeDesarrollo() {
        MockEnvironment sinHuella = entorno("produccion", LLAVES_OK);
        sinHuella.setProperty(ValidadorSecretos.HUELLA_MTLS.propiedad(), "");
        assertThat(ValidadorSecretos.problemas(sinHuella)).containsExactly("falta AHORRA_HUELLA_MTLS (ahorra.integraciones.huella-certificado-mtls)");
        for (String publicada : List.of("SHA256:AHORRA-MAS-DEV-CLIENT-CERT", "SHA256:AHORRA-MAS-TEST-CLIENT-CERT", " SHA256:AHORRA-MAS-DEV-CLIENT-CERT ")) {
            MockEnvironment env = entorno("produccion", LLAVES_OK);
            env.setProperty(ValidadorSecretos.HUELLA_MTLS.propiedad(), publicada);
            assertThat(ValidadorSecretos.problemas(env)).as(publicada).singleElement().asString()
                    .startsWith("AHORRA_HUELLA_MTLS es una huella mTLS de DESARROLLO o de PRUEBAS").doesNotContain("AHORRA-MAS-");
            for (String perfil : List.of("local", "docker", "test")) {
                MockEnvironment dev = entorno(perfil, LLAVES_OK);
                dev.setProperty(ValidadorSecretos.HUELLA_MTLS.propiedad(), publicada);
                assertThat(ValidadorSecretos.problemas(dev)).as(perfil).isEmpty();
            }
        }
    }

    @Test
    void elArranqueRealFallaRapidoFueraDeLosPerfilesDeDesarrolloSinLlaves() {
        for (Secreto s : ValidadorSecretos.SECRETOS) {
            Assumptions.assumeTrue(System.getenv(s.variable()) == null, "la variable " + s.variable() + " está definida en este entorno");
        }
        assertThat(arranqueFallido("--spring.profiles.active=produccion"))
                .hasStackTraceContaining("Arranque detenido por la configuración de secretos")
                .hasStackTraceContaining("falta AHORRA_JWT_SECRETO")
                .hasStackTraceContaining("falta AHORRA_CLAVE_BOVEDA")
                .hasStackTraceContaining("falta AHORRA_DB_PASSWORD")
                .hasStackTraceContaining("falta AHORRA_HUELLA_MTLS");
    }

    /** E-4: sin perfil la aplicación real ya no cae en "local" (llaves de desarrollo, demo, OTP expuesto): se detiene. */
    @Test
    void elArranqueRealSinPerfilFallaRapidoYNoUsaLlavesDeDesarrollo() {
        for (Secreto s : ValidadorSecretos.SECRETOS) {
            Assumptions.assumeTrue(System.getenv(s.variable()) == null, "la variable " + s.variable() + " está definida en este entorno");
        }
        Assumptions.assumeTrue(System.getenv("SPRING_PROFILES_ACTIVE") == null && System.getenv("SPRING_PROFILES_DEFAULT") == null,
                "hay un perfil fijado por variable de entorno");
        assertThat(arranqueFallido())
                .hasStackTraceContaining("Arranque detenido por la configuración de secretos")
                .hasStackTraceContaining("falta AHORRA_JWT_SECRETO")
                .hasStackTraceContaining("falta AHORRA_HUELLA_MTLS");
    }

    /**
     * Argumentos de AISLAMIENTO para los arranques reales: aunque un defecto (o un mutante de control) dejara arrancar la
     * aplicación, nunca abre {@code backend/data/} ni un puerto fijo, ni corre el worker o republica eventos del outbox.
     * Se agregó tras el incidente de la Fase E (un mutante "perfil por defecto local" abrió y migró backend/data/pgdata).
     */
    static final String[] AISLAMIENTO = {"--server.port=0", "--spring.main.banner-mode=off", "--ahorra.base-datos-embebida.directorio=",
            "--ahorra.base-datos-embebida.puerto=0", "--ahorra.almacen-objetos.directorio=target/objetos-kyc-arranque-prueba",
            "--ahorra.worker.habilitado=false", "--spring.modulith.events.republish-outstanding-events-on-restart=false",
            "--ahorra.integraciones.url-simuladores=http://127.0.0.1:9"};

    /** Arranque real que DEBE fallar; si arrancara, el contexto se cierra de inmediato y se devuelve null (la prueba falla). */
    static Throwable arranqueFallido(String... argumentos) {
        String[] args = new String[AISLAMIENTO.length + argumentos.length];
        System.arraycopy(AISLAMIENTO, 0, args, 0, AISLAMIENTO.length);
        System.arraycopy(argumentos, 0, args, AISLAMIENTO.length, argumentos.length);
        try (ConfigurableApplicationContext ctx = SpringApplication.run(AhorraMasApplication.class, args)) {
            return null;
        } catch (Throwable t) {
            return t;
        }
    }

    @Test
    void mapaDeSecretosCubreLosCuatroPropositos() {
        assertThat(ValidadorSecretos.SECRETOS).extracting(Secreto::variable)
                .containsExactly("AHORRA_JWT_SECRETO", "AHORRA_CLAVE_PII", "AHORRA_CLAVE_INDICE", "AHORRA_CLAVE_BOVEDA");
    }

    // ------------------------------------------------------------------------------ Ronda 3 (consolidación Codex): C-15

    /** La misma llave con bytes cero al final hasta el bloque de HMAC-SHA256 (64 bytes): para HMAC es la MISMA llave. */
    static String conCerosHastaElBloque(String base64) {
        byte[] b = Base64.getDecoder().decode(base64);
        assertThat(b.length).as("la llave publicada cabe en un bloque").isLessThan(64);
        return Base64.getEncoder().encodeToString(Arrays.copyOf(b, 64));
    }

    /** Equivalencia que prueba la propia JCA (oráculo independiente del validador): misma firma HMAC con las dos llaves. */
    static byte[] hmac(byte[] llave) {
        try {
            javax.crypto.Mac mac = javax.crypto.Mac.getInstance("HmacSHA256");
            mac.init(new javax.crypto.spec.SecretKeySpec(llave, "HmacSHA256"));
            return mac.doFinal("mensaje de prueba".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        } catch (java.security.GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    /** 80 bytes al azar cuyo SHA-256 no termina en 0x00 (si terminara, su llave HMAC efectiva mediría 31 bytes: E-14 la rechaza). */
    static byte[] largaConResumenSinCeroFinal() throws Exception {
        SecureRandom azar = new SecureRandom();
        while (true) {
            byte[] larga = new byte[80];
            azar.nextBytes(larga);
            byte[] resumen = java.security.MessageDigest.getInstance("SHA-256").digest(larga);
            if (resumen[31] != 0) {
                return larga;
            }
        }
    }

    @Test
    void laJcaConfirmaLasDosEquivalenciasDeHmac() throws Exception {
        byte[] k = Base64.getDecoder().decode(DEV_JWT);
        assertThat(hmac(Arrays.copyOf(k, 64))).as("ceros finales").isEqualTo(hmac(k));
        byte[] larga = largaConResumenSinCeroFinal();
        byte[] resumen = java.security.MessageDigest.getInstance("SHA-256").digest(larga);
        assertThat(hmac(larga)).as("llave > 64 bytes frente a su SHA-256").isEqualTo(hmac(resumen));
    }

    /**
     * C-15 (Codex H-01): una llave HMAC publicada (de desarrollo o de pruebas) con ceros finales tiene OTRA huella de bytes pero es
     * la misma llave para HmacSHA256: se rechaza fuera de desarrollo, en {@code jwt-secreto} y en {@code clave-indice}, sin mostrar
     * el valor. En {@code clave-pii}/{@code clave-boveda} (SHA-256 de todos los bytes) no hay equivalencia: no se rechaza.
     */
    @Test
    void unaLlaveHmacPublicadaConCerosFinalesSeRechazaFueraDeDesarrollo() throws IOException {
        PropertySource<?> dev = documentos("application.yml").stream().filter(d -> "local | docker".equals(perfil(d))).findFirst().orElseThrow();
        PropertySource<?> test = documentos("application-test.yml").getFirst();
        for (PropertySource<?> doc : List.of(dev, test)) {
            String jwt = conCerosHastaElBloque(literal(valor(doc, "ahorra.seguridad.jwt-secreto")));
            String indice = conCerosHastaElBloque(literal(valor(doc, "ahorra.cifrado.clave-indice")));
            assertThat(ValidadorSecretos.problemas(entorno("produccion", jwt, LLAVES_OK[1], LLAVES_OK[2], LLAVES_OK[3]))).as(doc.getName())
                    .singleElement().asString().startsWith("AHORRA_JWT_SECRETO es una llave de DESARROLLO o de PRUEBAS").doesNotContain(jwt);
            assertThat(ValidadorSecretos.problemas(entorno("produccion", LLAVES_OK[0], LLAVES_OK[1], indice, LLAVES_OK[3]))).as(doc.getName())
                    .singleElement().asString().startsWith("AHORRA_CLAVE_INDICE es una llave de DESARROLLO o de PRUEBAS").doesNotContain(indice);
            assertThat(ValidadorSecretos.problemas(entorno("local", jwt, LLAVES_OK[1], indice, LLAVES_OK[3]))).as("en desarrollo se acepta")
                    .isEmpty();
            String pii = conCerosHastaElBloque(literal(valor(doc, "ahorra.cifrado.clave-pii")));
            assertThat(ValidadorSecretos.problemas(entorno("produccion", LLAVES_OK[0], pii, LLAVES_OK[2], LLAVES_OK[3])))
                    .as("clave-pii se deriva con SHA-256 de todos sus bytes: con ceros es otra llave AES").isEmpty();
        }
    }

    /** C-15: dos propósitos HMAC con la misma llave efectiva (ceros finales; llave larga frente a su SHA-256) cuentan como repetidos. */
    @Test
    void dosPropositosHmacConLaMismaLlaveEfectivaSeConsideranRepetidos() throws Exception {
        String repetida = "AHORRA_CLAVE_INDICE repite la llave de otro propósito (cada propósito necesita su propia llave)";
        String conCeros = Base64.getEncoder().encodeToString(Arrays.copyOf(Base64.getDecoder().decode(LLAVES_OK[0]), 64));
        assertThat(ValidadorSecretos.problemas(entorno("produccion", LLAVES_OK[0], LLAVES_OK[1], conCeros, LLAVES_OK[3]))).containsExactly(repetida);
        byte[] larga = largaConResumenSinCeroFinal();
        String resumen = Base64.getEncoder().encodeToString(java.security.MessageDigest.getInstance("SHA-256").digest(larga));
        assertThat(ValidadorSecretos.problemas(entorno("produccion", Base64.getEncoder().encodeToString(larga), LLAVES_OK[1], resumen, LLAVES_OK[3])))
                .containsExactly(repetida);
        assertThat(ValidadorSecretos.problemas(entorno("produccion", LLAVES_OK))).as("control: cuatro llaves distintas").isEmpty();
    }

    // ------------------------------------------------------------------------------ Ronda 4 (final U-27): E-14 (C-18)

    static String b64(byte[] b) {
        return Base64.getEncoder().encodeToString(b);
    }

    /** Las tres llaves degeneradas del cierre §10.2: 32 bytes en cero, 32 bytes 0x41 y 3 bytes al azar + 29 ceros. */
    static List<String> llavesDegeneradas() {
        byte[] tres = new byte[32];
        tres[0] = 0x17;
        tres[1] = (byte) 0xA9;
        tres[2] = 0x5C;
        byte[] as = new byte[32];
        Arrays.fill(as, (byte) 0x41);
        return List.of(b64(new byte[32]), b64(as), b64(tres));
    }

    @Test
    void unaLlaveDegeneradaSeRechazaEnTodosLosPerfilesSinMostrarla() {
        for (String mala : llavesDegeneradas()) {
            for (String perfil : List.of("produccion", "local", "docker", "test", "local,tls")) {
                for (int proposito = 0; proposito < 4; proposito++) {
                    String[] llaves = LLAVES_OK.clone();
                    llaves[proposito] = mala;
                    List<String> p = ValidadorSecretos.problemas(entorno(perfil, llaves));
                    assertThat(p).as("%s en %s (propósito %d)", mala, perfil, proposito).singleElement().asString()
                            .startsWith(ValidadorSecretos.SECRETOS.get(proposito).variable()).contains("no es una llave aleatoria")
                            .doesNotContain(mala);
                }
            }
        }
    }

    /** E-14 en HMAC: muchos valores distintos pero casi todo ceros finales ⇒ llave efectiva corta (no aplica a pii/bóveda). */
    @Test
    void unaLlaveHmacConPocoMaterialEfectivoSeRechaza() {
        byte[] b = new byte[48];
        for (int i = 0; i < 20; i++) {
            b[i] = (byte) (i * 37 + 11);
        }
        String corta = b64(b);   // 20 bytes útiles + 28 ceros: llave HMAC efectiva de 160 bits
        assertThat(ValidadorSecretos.problemas(entorno("local", corta, LLAVES_OK[1], LLAVES_OK[2], LLAVES_OK[3]))).singleElement().asString()
                .startsWith("AHORRA_JWT_SECRETO deja una llave HMAC efectiva de 160 bits").doesNotContain(corta);
        assertThat(ValidadorSecretos.problemas(entorno("local", LLAVES_OK[0], LLAVES_OK[1], corta, LLAVES_OK[3]))).singleElement().asString()
                .startsWith("AHORRA_CLAVE_INDICE deja una llave HMAC efectiva");
        assertThat(ValidadorSecretos.problemas(entorno("local", LLAVES_OK[0], corta, LLAVES_OK[2], LLAVES_OK[3])))
                .as("clave-pii se deriva con SHA-256 de todos sus bytes: el largo decodificado basta").isEmpty();
    }

    @Test
    void lasOchoLlavesPublicadasYUnaAleatoriaTienenMaterialSuficiente() throws IOException {
        PropertySource<?> dev = documentos("application.yml").stream().filter(d -> "local | docker".equals(perfil(d))).findFirst().orElseThrow();
        PropertySource<?> test = documentos("application-test.yml").getFirst();
        for (PropertySource<?> doc : List.of(dev, test)) {
            for (Secreto s : ValidadorSecretos.SECRETOS) {
                byte[] b = Base64.getDecoder().decode(literal(valor(doc, s.propiedad())));
                assertThat(ValidadorSecretos.materialInsuficiente(s, b)).as("%s %s", doc.getName(), s.variable()).isNull();
            }
        }
        assertThat(ValidadorSecretos.problemas(entorno("produccion", LLAVES_OK))).as("aleatorias").isEmpty();
    }

    /** Arranque real (aislado) en produccion con la llave JWT en cero: se detiene antes de crear beans, sin mostrar el valor. */
    @Test
    void elArranqueRealConUnaLlaveEnCeroSeDetieneSinMostrarla() {
        String cero = llavesDegeneradas().getFirst();
        Throwable t = arranqueFallido("--spring.profiles.active=produccion", "--ahorra.seguridad.jwt-secreto=" + cero,
                "--ahorra.cifrado.clave-pii=" + LLAVES_OK[1], "--ahorra.cifrado.clave-indice=" + LLAVES_OK[2],
                "--ahorra.cifrado.clave-boveda=" + LLAVES_OK[3], "--ahorra.integraciones.huella-certificado-mtls=" + HUELLA_OK,
                "--ahorra.base-datos-embebida.habilitada=true");
        assertThat(t).isNotNull().hasStackTraceContaining("Arranque detenido por la configuración de secretos")
                .hasStackTraceContaining("AHORRA_JWT_SECRETO tiene todos sus bytes iguales");
        java.io.StringWriter traza = new java.io.StringWriter();
        t.printStackTrace(new java.io.PrintWriter(traza));
        assertThat(traza.toString()).doesNotContain(cero);
    }
}
