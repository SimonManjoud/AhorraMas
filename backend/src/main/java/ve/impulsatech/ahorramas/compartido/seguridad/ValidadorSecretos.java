package ve.impulsatech.ahorramas.compartido.seguridad;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.context.EnvironmentAware;
import org.springframework.core.env.Environment;

/**
 * Fallo rápido de arranque por secretos (CLAUDE.md §4.10, Plan de certificación CP-ISO-02).
 *
 * <p>Se ejecuta como {@link BeanFactoryPostProcessor}, es decir, <b>antes</b> de crear cualquier bean (base de datos,
 * Flyway, servidor web), y detiene el arranque con un mensaje claro si:
 * <ul>
 *   <li>un perfil de desarrollo ({@code local}, {@code docker}, {@code test}) está combinado con otro que no lo es
 *       (p. ej. {@code prod,docker}): solo se admite junto a {@code tls};</li>
 *   <li>falta una de las llaves obligatorias (el perfil base no trae valores por defecto), contiene espacios o saltos de
 *       línea (los consumidores decodifican el valor tal cual), no es Base64 válido o tiene menos de 256 bits;</li>
 *   <li>dos propósitos comparten la misma llave (se compara la llave <b>decodificada</b>, no su texto, y en los propósitos HMAC
 *       también la llave <b>efectiva</b> de HMAC-SHA256);</li>
 *   <li>fuera de los perfiles de desarrollo se usa una llave publicada en el repositorio (de desarrollo o de pruebas),
 *       comparando el SHA-256 de los <b>bytes decodificados</b>: el mismo valor sin relleno o con un último carácter no
 *       canónico también se reconoce. En {@code jwt-secreto} y {@code clave-indice}, que se usan tal cual como llave HMAC-SHA256,
 *       se compara además la llave efectiva (C-15): la misma llave con ceros finales, o una de más de 64 bytes frente a su
 *       SHA-256, es la misma llave para HMAC aunque sus bytes difieran;</li>
 *   <li>sin BD embebida, faltan las credenciales de la BD, o fuera de desarrollo se usa la contraseña publicada;</li>
 *   <li>falta la huella del certificado cliente mTLS, o fuera de desarrollo se usa una huella publicada.</li>
 * </ul>
 * El mensaje nombra la variable de entorno y la propiedad (y los perfiles, que no son secretos), <b>nunca el valor</b>.
 */
public final class ValidadorSecretos implements BeanFactoryPostProcessor, EnvironmentAware {

    /** Llave obligatoria: propiedad de Spring y variable de entorno que la alimenta. */
    public record Secreto(String propiedad, String variable) {
    }

    public static final List<Secreto> SECRETOS = List.of(
            new Secreto("ahorra.seguridad.jwt-secreto", "AHORRA_JWT_SECRETO"),
            new Secreto("ahorra.cifrado.clave-pii", "AHORRA_CLAVE_PII"),
            new Secreto("ahorra.cifrado.clave-indice", "AHORRA_CLAVE_INDICE"),
            new Secreto("ahorra.cifrado.clave-boveda", "AHORRA_CLAVE_BOVEDA"));

    /** Credenciales de la BD externa (no se usan con la BD embebida). */
    public static final List<Secreto> CREDENCIALES_BD = List.of(
            new Secreto("spring.datasource.url", "AHORRA_DB_URL"),
            new Secreto("spring.datasource.username", "AHORRA_DB_USER"),
            new Secreto("spring.datasource.password", "AHORRA_DB_PASSWORD"));
    static final Secreto CLAVE_BD = CREDENCIALES_BD.get(2);

    public static final Secreto HUELLA_MTLS = new Secreto("ahorra.integraciones.huella-certificado-mtls", "AHORRA_HUELLA_MTLS");

    public static final Set<String> PERFILES_DESARROLLO = Set.of("local", "docker", "test");
    /** Perfiles con los que un perfil de desarrollo puede combinarse. */
    public static final Set<String> PERFILES_COMBINABLES = Set.of("local", "docker", "test", "tls");
    private static final String PERFILES_TEXTO = "local, docker y test";
    static final int BYTES_MINIMOS = 32;

    /**
     * Propósitos cuya llave decodificada se entrega tal cual a HmacSHA256 ({@code ServicioTokens.clave}, índice ciego de
     * {@code ServicioCifrado}). {@code clave-pii} y {@code clave-boveda} pasan antes por SHA-256 de todos sus bytes, que no tiene
     * equivalencias.
     */
    static final Set<String> PROPOSITOS_HMAC = Set.of("ahorra.seguridad.jwt-secreto", "ahorra.cifrado.clave-indice");
    /** Tamaño de bloque de SHA-256 en HMAC (RFC 2104). */
    static final int BLOQUE_HMAC_SHA256 = 64;

    /**
     * SHA-256 de los BYTES DECODIFICADOS de las llaves publicadas en el repositorio (no son secretos: solo su huella):
     * las cuatro de desarrollo de {@code application.yml} y las cuatro de prueba de {@code application-test.yml}.
     */
    static final Set<String> LLAVES_PUBLICADAS = Set.of(
            // desarrollo (application.yml, documento "local | docker")
            "7ee422075961dd23d4d63281b9def2524c5d163aa13289cadd0541d73ad124fc",
            "3eb1bd439947eb762998e566ccc2e099c791118b2f40579cc4f7da2b5061b7f9",
            "f6014f6f273c428a946099c10367d089d3f3a9751c5e7c72ba530ad9f5b3072e",
            "71be35ef2b198f8245b98c5332e67a94f481d43518b79c8882108e8baf13f921",
            // pruebas (application-test.yml)
            "b3a56c78465f78ef6c53e9571c6f1c0c9836630c82aa98837c4ae817999f6a26",
            "92889785cd9270d5c23a0d0cf2232f16010ec7cd7dc390760d19acc9adca5c07",
            "c3a12efa04acea21e8f09bfdd357d7180863770ef23709460fd313b0fd4047d7",
            "8b116a9a01ff8956698d7e28dc3263d97dfe531e5ed296ffb3f4ffe313e69482");

    /** SHA-256 (del texto) de la contraseña de BD publicada (application.yml / docker-compose.yml). */
    static final Set<String> CLAVES_BD_PUBLICADAS = Set.of("31cc2baffcbc75b65d83c5756ab1532356f3d1ad822f6b53a1efccd64cf6d490");

    /** SHA-256 (del texto) de las huellas mTLS publicadas: desarrollo (application.yml) y pruebas (application-test.yml). */
    static final Set<String> HUELLAS_MTLS_PUBLICADAS = Set.of(
            "183223715278c1ff5636b980d2dbb38305743a09b354db5c231c380194e30fc3",
            "647850f727e8142291b5d87fd9e4daaac6486ba7ae9c2406c9c4ffe442274a51");

    private Environment entorno;

    @Override
    public void setEnvironment(Environment environment) {
        this.entorno = environment;
    }

    @Override
    public void postProcessBeanFactory(ConfigurableListableBeanFactory beanFactory) {
        List<String> problemas = problemas(entorno);
        if (!problemas.isEmpty()) {
            throw new IllegalStateException("Arranque detenido por la configuración de secretos:\n  - " + String.join("\n  - ", problemas)
                    + "\nEn producción las llaves vienen de la bóveda de secretos (Vault/KMS) como variables de entorno; "
                    + "los valores de desarrollo solo existen en los perfiles " + PERFILES_TEXTO + ".");
        }
    }

    /** Lista de problemas (vacía si todo está bien). Pública para poder probarla sin levantar la aplicación. */
    public static List<String> problemas(Environment env) {
        List<String> problemas = new ArrayList<>();
        List<String> perfiles = List.of(env.getActiveProfiles().length > 0 ? env.getActiveProfiles() : env.getDefaultProfiles());
        boolean hayDesarrollo = perfiles.stream().anyMatch(PERFILES_DESARROLLO::contains);
        boolean soloCombinables = perfiles.stream().allMatch(PERFILES_COMBINABLES::contains);
        if (hayDesarrollo && !soloCombinables) {
            problemas.add("combinación de perfiles no permitida: " + perfiles + " (los perfiles " + PERFILES_TEXTO
                    + " solo se combinan entre sí o con tls)");
        }
        boolean desarrollo = hayDesarrollo && soloCombinables;

        Set<String> vistas = new HashSet<>();
        for (Secreto s : SECRETOS) {
            String valor = propiedad(env, s.propiedad());
            if (valor == null || valor.isBlank()) {
                problemas.add(falta(s));
                continue;
            }
            if (valor.chars().anyMatch(Character::isWhitespace)) {
                problemas.add(s.variable() + " contiene espacios o saltos de línea");
                continue;
            }
            byte[] bytes;
            try {
                bytes = Base64.getDecoder().decode(valor);
            } catch (IllegalArgumentException e) {
                problemas.add(s.variable() + " no es Base64 válido");
                continue;
            }
            if (bytes.length < BYTES_MINIMOS) {
                problemas.add(s.variable() + " tiene " + bytes.length * 8 + " bits; se exigen al menos " + BYTES_MINIMOS * 8);
            } else {
                String material = materialInsuficiente(s, bytes);
                if (material != null) {
                    problemas.add(s.variable() + " " + material);
                }
            }
            Set<String> huellas = huellas(s, bytes);
            if (huellas.stream().anyMatch(vistas::contains)) {
                problemas.add(s.variable() + " repite la llave de otro propósito (cada propósito necesita su propia llave)");
            }
            vistas.addAll(huellas);
            if (!desarrollo && huellas.stream().anyMatch(LLAVES_PUBLICADAS::contains)) {
                problemas.add(s.variable() + " es una llave de DESARROLLO o de PRUEBAS (publicada en el repositorio) y no se acepta fuera de"
                        + " los perfiles " + PERFILES_TEXTO);
            }
        }

        if (!"true".equalsIgnoreCase(propiedad(env, "ahorra.base-datos-embebida.habilitada"))) {
            for (Secreto s : CREDENCIALES_BD) {
                String valor = propiedad(env, s.propiedad());
                if (valor == null || valor.isBlank()) {
                    problemas.add(falta(s));
                } else if (s.equals(CLAVE_BD) && !desarrollo && publicado(CLAVES_BD_PUBLICADAS, valor)) {
                    problemas.add(s.variable() + " es la contraseña de BD de DESARROLLO (publicada en el repositorio) y no se acepta fuera de"
                            + " los perfiles " + PERFILES_TEXTO);
                }
            }
        }

        String huellaMtls = propiedad(env, HUELLA_MTLS.propiedad());
        if (huellaMtls == null || huellaMtls.isBlank()) {
            problemas.add(falta(HUELLA_MTLS));
        } else if (!desarrollo && publicado(HUELLAS_MTLS_PUBLICADAS, huellaMtls)) {
            problemas.add(HUELLA_MTLS.variable() + " es una huella mTLS de DESARROLLO o de PRUEBAS (publicada en el repositorio) y no se acepta"
                    + " fuera de los perfiles " + PERFILES_TEXTO);
        }
        return problemas;
    }

    /** Mínimo de valores de byte distintos de una llave (E-14): 32 bytes aleatorios tienen ~30; una llave fabricada, muy pocos. */
    static final int VALORES_DISTINTOS_MINIMOS = 8;

    /**
     * Seguridad E-14 (C-18, en TODOS los perfiles): el largo decodificado no basta; la llave debe tener material efectivo. Se
     * rechaza la que tiene todos sus bytes iguales (p. ej. 32 bytes en cero: llave HMAC efectiva vacía, AES derivada de un valor
     * conocido), la que tiene menos de {@link #VALORES_DISTINTOS_MINIMOS} valores de byte distintos y, en los propósitos HMAC, la
     * que tras quitar los ceros finales (la misma normalización de C-15) deja menos de {@link #BYTES_MINIMOS} bytes. Devuelve el
     * motivo sin el valor, o {@code null}.
     */
    public static String materialInsuficiente(Secreto s, byte[] bytes) {
        long distintos = java.util.stream.IntStream.range(0, bytes.length).map(i -> bytes[i]).distinct().count();
        if (distintos == 1) {
            return "tiene todos sus bytes iguales: no es una llave aleatoria";
        }
        if (distintos < VALORES_DISTINTOS_MINIMOS) {
            return "tiene solo " + distintos + " valores de byte distintos (se exigen al menos " + VALORES_DISTINTOS_MINIMOS
                    + "): no es una llave aleatoria";
        }
        if (PROPOSITOS_HMAC.contains(s.propiedad())) {
            int efectiva = llaveEfectivaHmac(bytes).length;
            if (efectiva < BYTES_MINIMOS) {
                return "deja una llave HMAC efectiva de " + efectiva * 8 + " bits (los bytes cero finales no cuentan); se exigen al menos "
                        + BYTES_MINIMOS * 8 + ". Genera una llave aleatoria de 48 bytes (por ejemplo, openssl rand -base64 48)";
            }
        }
        return null;
    }

    /** Huellas de una llave: la de sus bytes y, si es de un propósito HMAC, la de su llave efectiva (C-15). */
    static Set<String> huellas(Secreto s, byte[] bytes) {
        Set<String> h = new HashSet<>();
        h.add(sha256(bytes));
        if (PROPOSITOS_HMAC.contains(s.propiedad())) {
            h.add(sha256(llaveEfectivaHmac(bytes)));
        }
        return h;
    }

    /**
     * Llave efectiva de HMAC-SHA256 (RFC 2104, igual que el proveedor JCA): una llave de más de 64 bytes se reemplaza por su
     * SHA-256, y la resultante se rellena con ceros hasta el bloque, así que los bytes cero finales no la cambian. Dos llaves con
     * la misma llave efectiva producen las mismas firmas.
     */
    static byte[] llaveEfectivaHmac(byte[] llave) {
        byte[] k = llave.length > BLOQUE_HMAC_SHA256 ? sha256Bytes(llave) : llave;
        int n = k.length;
        while (n > 0 && k[n - 1] == 0) {
            n--;
        }
        return Arrays.copyOf(k, n);
    }

    private static String falta(Secreto s) {
        return "falta " + s.variable() + " (" + s.propiedad() + ")";
    }

    /** Valor de una propiedad; {@code null} si no existe o si es un {@code ${VARIABLE}} sin valor ni defecto. */
    private static String propiedad(Environment env, String nombre) {
        try {
            return env.getProperty(nombre);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** Un valor de texto publicado se reconoce tal cual y sin espacios en los extremos. */
    private static boolean publicado(Set<String> huellas, String valor) {
        return huellas.contains(sha256(valor.getBytes(StandardCharsets.UTF_8)))
                || huellas.contains(sha256(valor.strip().getBytes(StandardCharsets.UTF_8)));
    }

    static String sha256(byte[] bytes) {
        return HexFormat.of().formatHex(sha256Bytes(bytes));
    }

    private static byte[] sha256Bytes(byte[] bytes) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(bytes);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
