package ve.impulsatech.ahorramas;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.lang.reflect.RecordComponent;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.OffsetTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.modulith.events.core.EventSerializer;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.core.JacksonException;
import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import ve.impulsatech.ahorramas.cofre.api.EventosCofre;
import ve.impulsatech.ahorramas.consolidacion.api.EventosConsolidacion;
import ve.impulsatech.ahorramas.identidad.api.EventosIdentidad;
import ve.impulsatech.ahorramas.pagos.api.EventosPagos;
import ve.impulsatech.ahorramas.pagos.aplicacion.puerto.salida.PuertosPagos.ArchivoLiquidacion;
import ve.impulsatech.ahorramas.pagos.aplicacion.puerto.salida.PuertosPagos.Beneficiario;
import ve.impulsatech.ahorramas.pagos.aplicacion.puerto.salida.PuertosPagos.EstadoCuentaExterno;
import ve.impulsatech.ahorramas.pagos.aplicacion.puerto.salida.PuertosPagos.RegistroArchivo;
import ve.impulsatech.ahorramas.pagos.aplicacion.puerto.salida.PuertosPagos.TarjetaExterna;
import ve.impulsatech.ahorramas.puntos.api.EventosPuntos;
import ve.impulsatech.ahorramas.soporte.ClienteApi;
import ve.impulsatech.ahorramas.soporte.PruebaIntegracion;
import ve.impulsatech.ahorramas.soporte.SistemasExternosFalsos.EmisorFalso;

/**
 * R6 · El PAN no existe en Ahorra+ por diseño (R-02, CP-SEG-05; reducción de alcance PCI DSS del concepto §8):
 * ninguna columna puede guardarlo, las tarjetas solo guardan los últimos 4 dígitos (CHECK en BD) y la API nunca
 * devuelve un número de tarjeta.
 *
 * <p>Fase E (E-1): con ESTÍMULO real (el emisor falso entrega una tarjeta cuya referencia es un PAN de prueba que pasa Luhn),
 * el núcleo la descarta en el ingreso; y un barrido de TODO el contenido de texto/JSON guardado (esquemas del núcleo y cargas
 * de eventos del outbox) no encuentra nada con forma de PAN. El detector de la prueba es propio (no usa {@code DetectorPan}).
 */
class SinPanIntegracionTest extends PruebaIntegracion {

    static final Set<String> ESQUEMAS = Set.of("identidad", "consolidacion", "pagos", "perfilia", "cofre", "puntos", "backoffice",
            "notificaciones", "boveda", "auditoria");
    /** Fragmentos prohibidos en el nombre de una columna (por token separado por '_'). */
    static final Set<String> TOKENS_PROHIBIDOS = Set.of("pan", "card", "cvv", "cvv2", "cvc", "track", "track1", "track2");
    static final Pattern SECUENCIA_PAN = Pattern.compile("(?<!\\d)\\d{13,19}(?!\\d)");
    static final ZoneId VET = ZoneId.of("America/Caracas");
    /** Separadores que el barrido acepta entre grupos de dígitos (Seguridad ronda 3, C-13). */
    static final String SEPARADORES = " -./_,";
    /**
     * Columnas que el barrido no lee, con su motivo. Vacío: ninguna exclusión fue necesaria (si alguna llega a serlo, se lista
     * aquí y se reporta en -seg-cambios.md).
     */
    static final Map<String, String> EXCLUSIONES_BARRIDO = Map.of();

    @Autowired
    EmisorFalso emisor;
    @Autowired
    TransactionTemplate tx;

    /** Luhn propio de la prueba (tabla de dígitos doblados), independiente del de producción. */
    static boolean pasaLuhn(String digitos) {
        int[] doblado = {0, 2, 4, 6, 8, 1, 3, 5, 7, 9};
        int suma = 0;
        for (int i = 0; i < digitos.length(); i++) {
            int d = Character.digit(digitos.charAt(digitos.length() - 1 - i), 10);
            suma += i % 2 == 1 ? doblado[d] : d;
        }
        return suma % 10 == 0;
    }

    /** Máximo de separadores seguidos entre dos grupos de dígitos del mismo tramo (ronda 4: cubre doble espacio y " - "). */
    static final int SEPARACION_MAXIMA = 3;

    /**
     * Detector PROPIO del barrido. Ronda 4 (U-27, C-17): ventanas deslizantes, con una implementación independiente de la de
     * producción (sin expresiones regulares: recorre el texto carácter a carácter).
     * <ol>
     *   <li>Enmascara solo identificadores de forma EXACTA: un UUID (cinco tokens alfanuméricos hexadecimales de 8, 4, 4, 4 y 12
     *       unidos por un guion) o un token hexadecimal de 32, 40 o 64 caracteres, con al menos una letra a-f.</li>
     *   <li>Acumula los dígitos de cada tramo: los separadores de {@link #SEPARADORES} (hasta {@link #SEPARACION_MAXIMA} seguidos) no
     *       lo cortan; cualquier otro carácter, letras incluidas, sí (pero lo ya acumulado se evalúa: {@code TDC4111…} cuenta).</li>
     *   <li>Es PAN si alguna ventana de 13 a 19 dígitos del tramo (que no sea solo ceros) pasa el Luhn propio.</li>
     * </ol>
     *
     * <p>2026-11-27-ci, ronda 3 (C-10): este detector NO excluye ninguna fecha-hora (misma lógica que b36bd99). La única exclusión
     * temporal del barrido vive en {@link #eventoTieneFormaDePan}, solo para el JSON del outbox y por TIPO de campo, nunca por forma.
     */
    static boolean tieneFormaDePan(String texto) {
        if (texto == null) {
            return false;
        }
        StringBuilder digitos = new StringBuilder();
        int separadoresSeguidos = 0;
        for (char ch : sinIdentificadoresExactos(texto).toCharArray()) {
            if (ch >= '0' && ch <= '9') {
                digitos.append(ch);
                separadoresSeguidos = 0;
            } else if (SEPARADORES.indexOf(ch) >= 0 && digitos.length() > 0 && separadoresSeguidos < SEPARACION_MAXIMA) {
                separadoresSeguidos++;
            } else {
                if (hayVentanaConLuhn(digitos)) {
                    return true;
                }
                digitos.setLength(0);
                separadoresSeguidos = 0;
            }
        }
        return hayVentanaConLuhn(digitos);
    }

    /** Recorre las ventanas por su posición FINAL (al revés que producción): cualquier largo 13-19 que no sea solo ceros. */
    static boolean hayVentanaConLuhn(CharSequence d) {
        for (int fin = 13; fin <= d.length(); fin++) {
            for (int largo = 13; largo <= 19 && largo <= fin; largo++) {
                String w = d.subSequence(fin - largo, fin).toString();
                if (w.chars().anyMatch(c -> c != '0') && pasaLuhn(w)) {
                    return true;
                }
            }
        }
        return false;
    }

    static boolean esHex(String s) {
        return s.chars().allMatch(c -> c >= '0' && c <= '9' || c >= 'a' && c <= 'f' || c >= 'A' && c <= 'F');
    }

    static boolean tieneLetraHex(String s) {
        return s.chars().anyMatch(c -> c >= 'a' && c <= 'f' || c >= 'A' && c <= 'F');
    }

    /** Reemplaza por '#' los UUID y tokens hexadecimales de forma exacta (ver {@link #tieneFormaDePan}). */
    static String sinIdentificadoresExactos(String texto) {
        List<int[]> tokens = new ArrayList<>();   // [inicio, fin) de cada token alfanumérico maximal
        int i = 0;
        while (i < texto.length()) {
            if (Character.isLetterOrDigit(texto.charAt(i))) {
                int ini = i;
                while (i < texto.length() && Character.isLetterOrDigit(texto.charAt(i))) {
                    i++;
                }
                tokens.add(new int[] {ini, i});
            } else {
                i++;
            }
        }
        char[] salida = texto.toCharArray();
        int[] largosUuid = {8, 4, 4, 4, 12};
        for (int t = 0; t < tokens.size(); t++) {
            String tok = texto.substring(tokens.get(t)[0], tokens.get(t)[1]);
            if ((tok.length() == 32 || tok.length() == 40 || tok.length() == 64) && esHex(tok) && tieneLetraHex(tok)) {
                java.util.Arrays.fill(salida, tokens.get(t)[0], tokens.get(t)[1], '#');
                continue;
            }
            if (t + 4 < tokens.size()) {
                boolean uuid = true;
                StringBuilder todo = new StringBuilder();
                for (int k = 0; k < 5 && uuid; k++) {
                    int[] tk = tokens.get(t + k);
                    String s = texto.substring(tk[0], tk[1]);
                    uuid = s.length() == largosUuid[k] && esHex(s)
                            && (k == 4 || tokens.get(t + k + 1)[0] == tk[1] + 1 && texto.charAt(tk[1]) == '-');
                    todo.append(s);
                }
                if (uuid && tieneLetraHex(todo.toString())) {
                    java.util.Arrays.fill(salida, tokens.get(t)[0], tokens.get(t + 4)[1], '#');
                    t += 4;
                }
            }
        }
        return new String(salida);
    }

    // ------------------------------------------------------------------------------------------ 2026-11-27-ci, ronda 3 (C-10)

    /**
     * Campos temporales TIPADOS de los eventos del outbox, por {@code event_type} (el nombre binario de la clase, que es lo que
     * guarda Spring Modulith en {@code public.event_publication.event_type}). Es la ÚNICA exclusión temporal del barrido y solo la usa
     * {@link #eventoTieneFormaDePan}. Lista explícita: la prueba de paridad
     * ({@code laListaDeCamposTemporalesDelOutboxCoincideConLosRecordsDeEventos}) exige que sea IGUAL a los componentes de tipo
     * fecha-hora de los records de {@link #CLASES_DE_EVENTOS}; si alguien agrega uno, la prueba falla y obliga a decidir a mano.
     *
     * <p>Los {@code LocalDate} ({@code ColchonUsado.fecha}, {@code ArchivoLiquidacionRechazado.fechaLiquidacion},
     * {@code DiferenciaConciliacion.fechaConciliacion}) NO se excluyen: su forma {@code "AAAA-MM-DD"} da un tramo de 8 dígitos como
     * máximo (el guion lo une; las comillas lo cortan), que no llega a una ventana de 13. Excluirlos solo abriría huecos.
     */
    static final Map<String, Set<String>> CAMPOS_TEMPORALES = Map.of(
            EventosIdentidad.UsuarioRegistrado.class.getName(), Set.of("fechaHora"),
            EventosConsolidacion.MovimientoRegistrado.class.getName(), Set.of("fechaHora"),
            EventosPagos.PagoSolicitado.class.getName(), Set.of("fechaHora"));

    /** Las cinco clases de eventos del núcleo ({@code *.api.Eventos*}); hoy los {@code publishEvent} de main solo usan sus records. */
    static final List<Class<?>> CLASES_DE_EVENTOS = List.of(EventosIdentidad.class, EventosConsolidacion.class, EventosPagos.class,
            EventosCofre.class, EventosPuntos.class);

    /** Tipos de fecha-hora (con hora) cuyo componente de record se cuenta en la paridad de {@link #CAMPOS_TEMPORALES}. */
    static final Set<Class<?>> TIPOS_FECHA_HORA = Set.of(OffsetDateTime.class, Instant.class, ZonedDateTime.class, LocalDateTime.class,
            OffsetTime.class, LocalTime.class);

    /**
     * Lector JSON PROPIO del barrido (Jackson 3, el mismo stack que main), en modo estricto y sin fiarse de los valores por defecto:
     * clave duplicada y tokens sobrantes son error (entonces se barre el texto crudo).
     *
     * <p>Ronda 4 (H-05): el árbol que produce este lector solo se usa para VALIDAR la carga (estricta, raíz objeto). El barrido no
     * mira los valores numéricos del árbol: un {@code BigDecimal} no conserva el literal ({@code 0.00000000000} se vuelve
     * {@code 0E-11} y pierde 11 ceros que, junto al número anterior de un arreglo, podían completar una ventana de 16 dígitos). Los
     * dígitos se toman del TEXTO LITERAL de cada token ({@link JsonParser#getString()}, ver {@link #tokensTienenFormaDePan}).
     */
    static final JsonMapper JSON_ESTRICTO = JsonMapper.builder()
            .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .build();

    /**
     * Detector del barrido para {@code public.event_publication.serialized_event} (ronda 3, C-10): decide por el JSON DECODIFICADO y
     * por el {@code event_type}, no por la forma del texto.
     * <ol>
     *   <li>Si el texto no parsea con {@link #JSON_ESTRICTO} (incluye clave duplicada o basura al final) o la raíz no es un objeto,
     *       se barre el texto crudo con {@link #tieneFormaDePan}, sin ninguna exclusión (lado seguro).</li>
     *   <li>Si parsea, se barren TODOS sus tokens ({@link #tokensTienenFormaDePan}): cada nombre de propiedad (a cualquier
     *       profundidad), cada valor de texto y cada número pasan por {@link #tieneFormaDePan}. Un número se barre por su TEXTO
     *       LITERAL tal como está en la carga ({@code 0.00000000000}, {@code 1e-4002}), nunca por su valor (ronda 4, H-05). En un
     *       arreglo, los literales numéricos consecutivos se barren además unidos por coma, como los vería el barrido sobre el texto
     *       crudo (entre dos tokens JSON solo la coma y el espacio son separadores, y solo dos números seguidos de un arreglo quedan
     *       unidos así).</li>
     *   <li>Única exclusión: una propiedad de PROFUNDIDAD 1 cuyo nombre está en {@code CAMPOS_TEMPORALES} para ese
     *       {@code event_type} y cuyo valor es texto que parsea ENTERO con {@link DateTimeFormatter#ISO_OFFSET_DATE_TIME}. Un tipo de
     *       evento desconocido no tiene campos en la lista y se barre entero; el mismo nombre en otro tipo, anidado o con un valor que
     *       no es fecha-hora, se barre.</li>
     * </ol>
     * Residual (C-15, precisado en la ronda 4 por H-07): el valor de esos 3 campos tipados no se barre. El límite de 13 dígitos es
     * el de la SERIALIZACIÓN CANÓNICA que escribe el outbox para los records actuales (Spring Modulith + el {@code JsonMapper} de la
     * aplicación, ISO-8601): (a) con año de 4 dígitos, la ventana más larga es {@code SS|fracción de 9|HH} = 13 dígitos con desfase
     * negativo; (b) con año extendido ({@code +411111111-11-19T00:00:00-04:00}), el tramo de la fecha {@code AAAAAAAAA|MM|DD} llega
     * también a 13 (el año ISO canónico tiene a lo sumo 9 dígitos y el signo corta el tramo). El filtro de esta prueba
     * ({@link #esFechaHoraIsoConZona}) acepta además formas NO canónicas que el serializador nunca escribe, como un año con cero
     * inicial de 10 dígitos ({@code +0411111111-…}: 14 dígitos en el tramo); quedan fijadas como residual en
     * {@code elResidualTemporalDelOutboxSeLimitaALaSerializacionCanonica}. {@code MovimientoRegistrado.fechaHora} la elige el banco
     * ({@code MovimientoExterno.fechaHora}). Ningún PAN de 15 a 19 dígitos cabe en una serialización canónica.
     */
    static boolean eventoTieneFormaDePan(String tipoEvento, String json) {
        if (json == null) {
            return false;
        }
        JsonNode raiz;
        try {
            raiz = JSON_ESTRICTO.readTree(json);
        } catch (JacksonException e) {
            return tieneFormaDePan(json);
        }
        if (raiz == null || !raiz.isObject()) {
            return tieneFormaDePan(json);
        }
        Set<String> temporales = tipoEvento == null ? Set.of() : CAMPOS_TEMPORALES.getOrDefault(tipoEvento, Set.of());
        // ronda 4 (H-05): validado el árbol, el barrido recorre los TOKENS de la misma carga para tener el literal de cada número
        try (JsonParser p = JSON_ESTRICTO.createParser(json)) {
            return tokensTienenFormaDePan(p, temporales);
        } catch (JacksonException e) {
            return tieneFormaDePan(json);   // no ocurre (la carga ya parseó en modo estricto); lado seguro igual
        }
    }

    /**
     * Ronda 4 (H-05): barre una carga JSON ya validada token por token (ver {@link #eventoTieneFormaDePan}). Cada nombre de
     * propiedad, texto y número pasa por {@link #tieneFormaDePan}; el número, por su TEXTO LITERAL ({@link JsonParser#getString()}
     * devuelve el número tal como está escrito en la carga). En un arreglo, los literales numéricos consecutivos se barren también
     * unidos por coma; cualquier otro elemento (texto, objeto, arreglo, {@code true}/{@code false}/{@code null}) o el fin del
     * arreglo corta esa unión. Única exclusión: la propiedad de PROFUNDIDAD 1 cuyo nombre está en {@code temporales} y cuyo valor es
     * un texto que es ENTERO una fecha-hora ISO con zona.
     */
    static boolean tokensTienenFormaDePan(JsonParser p, Set<String> temporales) {
        // por cada contenedor abierto: null si es un objeto; si es un arreglo, el texto de sus números seguidos (unidos por coma)
        List<StringBuilder> abiertos = new ArrayList<>();
        JsonToken t;
        while ((t = p.nextToken()) != null) {
            if (t == JsonToken.PROPERTY_NAME) {
                String nombre = p.currentName();
                if (tieneFormaDePan(nombre)) {
                    return true;
                }
                if (abiertos.size() != 1 || !temporales.contains(nombre)) {
                    continue;
                }
                t = p.nextToken();   // valor de un campo temporal tipado a profundidad 1
                if (t == JsonToken.VALUE_STRING && esFechaHoraIsoConZona(p.getString())) {
                    continue;
                }
            }
            StringBuilder numerosSeguidos = t == JsonToken.END_OBJECT || abiertos.isEmpty() ? null : abiertos.getLast();
            if (numerosSeguidos != null) {   // un elemento de un arreglo, o su cierre
                if (t == JsonToken.VALUE_NUMBER_INT || t == JsonToken.VALUE_NUMBER_FLOAT) {
                    numerosSeguidos.append(numerosSeguidos.isEmpty() ? "" : ",").append(p.getString());
                    continue;
                }
                if (tieneFormaDePan(numerosSeguidos.toString())) {
                    return true;
                }
                numerosSeguidos.setLength(0);
            }
            switch (t) {
                case START_OBJECT -> abiertos.add(null);
                case START_ARRAY -> abiertos.add(new StringBuilder());
                case END_OBJECT, END_ARRAY -> abiertos.removeLast();
                case VALUE_STRING, VALUE_NUMBER_INT, VALUE_NUMBER_FLOAT -> {
                    if (tieneFormaDePan(p.getString())) {
                        return true;
                    }
                }
                default -> { }   // true, false y null no llevan dígitos
            }
        }
        return false;
    }

    /** El texto ENTERO es una fecha-hora ISO-8601 con zona ({@link DateTimeFormatter#ISO_OFFSET_DATE_TIME}, resolución estricta). */
    static boolean esFechaHoraIsoConZona(String valor) {
        try {
            DateTimeFormatter.ISO_OFFSET_DATE_TIME.parse(valor);
            return true;
        } catch (DateTimeParseException e) {
            return false;
        }
    }

    /**
     * Un valor guardado con forma de PAN: columna y valor. {@code equals} compara el valor real (para comparar contra el estado
     * previo); {@code toString} (lo que AssertJ imprime al fallar) lo muestra con los dígitos enmascarados, así el reporte de CI dice
     * QUÉ disparó el barrido (2026-11-27-ci: el fallo solo decía la columna) sin escribir un número de tarjeta en el log.
     */
    record Hallazgo(String columna, String valor) {
        @Override
        public String toString() {
            String muestra = valor.length() > 240 ? valor.substring(0, 240) + "…" : valor;
            return columna + " → " + muestra.replaceAll("[0-9]", "#");
        }
    }

    /** Hallazgos del barrido que no estaban en {@code antes} (comparación por valor, no por columna: no se ciega si ya había otro). */
    static Set<Hallazgo> nuevos(Set<Hallazgo> despues, Set<Hallazgo> antes) {
        Set<Hallazgo> n = new java.util.LinkedHashSet<>(despues);
        n.removeAll(antes);
        return n;
    }

    /** Columnas (esquema.tabla.columna) de los hallazgos. */
    static List<String> columnas(Set<Hallazgo> hallazgos) {
        return hallazgos.stream().map(Hallazgo::columna).distinct().sorted().toList();
    }

    /** Recorre todas las columnas de texto/JSON del núcleo y de public.event_publication; devuelve cada valor con forma de PAN. */
    private Set<Hallazgo> barrer() {
        List<String[]> columnas = jdbc.sql("""
                SELECT table_schema, table_name, column_name FROM information_schema.columns
                 WHERE data_type IN ('text', 'character varying', 'character', 'json', 'jsonb')
                   AND (table_schema IN (:esquemas) OR (table_schema = 'public' AND table_name = 'event_publication'))
                 ORDER BY 1, 2, 3
                """).param("esquemas", List.copyOf(ESQUEMAS))
                .query((rs, i) -> new String[] {rs.getString(1), rs.getString(2), rs.getString(3)}).list();
        assertThat(columnas).as("columnas de texto a barrer").hasSizeGreaterThan(80)
                .anyMatch(c -> "tarjeta_credito".equals(c[1]) && "ref_tarjeta_emisor".equals(c[2]))
                .anyMatch(c -> "mensaje_suiche".equals(c[1]))
                .anyMatch(c -> "auditoria".equals(c[0]) && "evento".equals(c[1]))
                .anyMatch(c -> "event_publication".equals(c[1]));
        Set<Hallazgo> conPan = new java.util.LinkedHashSet<>();
        for (String[] c : columnas) {
            String nombre = c[0] + "." + c[1] + "." + c[2];
            if (EXCLUSIONES_BARRIDO.containsKey(nombre)) {
                continue;
            }
            if (COLUMNA_OUTBOX.equals(nombre)) {
                // ronda 3 (C-10): el JSON del outbox se barre decodificado y por su event_type; el Hallazgo guarda el texto CRUDO
                jdbc.sql("SELECT event_type, serialized_event FROM public.event_publication WHERE serialized_event IS NOT NULL")
                        .query((rs, i) -> new String[] {rs.getString(1), rs.getString(2)}).list().stream()
                        .filter(f -> eventoTieneFormaDePan(f[0], f[1])).forEach(f -> conPan.add(new Hallazgo(nombre, f[1])));
                continue;
            }
            // identificadores tomados del catálogo y citados (prueba, no código de producción)
            String sql = "SELECT \"" + c[2] + "\"::text FROM \"" + c[0] + "\".\"" + c[1] + "\" WHERE \"" + c[2] + "\" IS NOT NULL";
            jdbc.sql(sql).query(String.class).list().stream().filter(SinPanIntegracionTest::tieneFormaDePan)
                    .forEach(v -> conPan.add(new Hallazgo(nombre, v)));
        }
        return conPan;
    }

    static final String COLUMNA_OUTBOX = "public.event_publication.serialized_event";

    /** El evento más reciente del outbox: [id, serialized_event, event_type]. */
    private String[] ultimoEventoDelOutbox() {
        return jdbc.sql("SELECT id::text, serialized_event, event_type FROM public.event_publication ORDER BY publication_date DESC, id LIMIT 1")
                .query((rs, i) -> new String[] {rs.getString(1), rs.getString(2), rs.getString(3)}).single();
    }

    /**
     * Ronda 3 (E-5.8): un evento real del outbox cuyo {@code event_type} está en {@link #CAMPOS_TEMPORALES}, prefiriendo
     * {@code MovimientoRegistrado}: [id, serialized_event, event_type].
     */
    private String[] eventoConCampoTemporalDelOutbox() {
        return jdbc.sql("""
                SELECT id::text, serialized_event, event_type FROM public.event_publication WHERE event_type IN (:tipos)
                 ORDER BY (event_type = :preferido) DESC, publication_date DESC, id LIMIT 1
                """).param("tipos", List.copyOf(CAMPOS_TEMPORALES.keySet()))
                .param("preferido", EventosConsolidacion.MovimientoRegistrado.class.getName())
                .query((rs, i) -> new String[] {rs.getString(1), rs.getString(2), rs.getString(3)}).single();
    }

    private String eventoDelOutbox(String id) {
        return jdbc.sql("SELECT serialized_event FROM public.event_publication WHERE id = CAST(:id AS uuid)").param("id", id)
                .query(String.class).single();
    }

    private ClienteApi conciliador() {
        ClienteApi op = cliente();
        var login = op.post("/api/v1/backoffice/auth/login", Map.of("correoCorporativo", "conciliacion@ahorramas.test", "clave", "demo"));
        assertThat(login.status()).isEqualTo(200);
        return op.conToken(login.texto("accessToken"));
    }

    @Test
    void ningunaColumnaDelNucleoPuedeGuardarUnPan() {
        List<Map<String, Object>> columnas = jdbc.sql("SELECT table_schema, table_name, column_name FROM information_schema.columns")
                .query((rs, i) -> Map.<String, Object>of("esquema", rs.getString(1), "tabla", rs.getString(2), "columna", rs.getString(3)))
                .list().stream().filter(c -> ESQUEMAS.contains(c.get("esquema"))).toList();
        assertThat(columnas).as("el catálogo debe listar las columnas del núcleo").hasSizeGreaterThan(100);
        List<String> sospechosas = columnas.stream().filter(c -> {
            String col = c.get("columna").toString().toLowerCase();
            String tabla = c.get("tabla").toString().toLowerCase();
            boolean token = List.of(col.split("_")).stream().anyMatch(TOKENS_PROHIBIDOS::contains);
            List<String> tokens = List.of(col.split("_"));
            boolean numero = col.contains("numero_tarjeta") || col.contains("num_tarjeta") || col.contains("tarjeta_numero")
                    || tokens.contains("nro") && (tokens.contains("tarjeta") || tokens.contains("tdc")) || tokens.contains("bin")
                    || tabla.startsWith("tarjeta") && tokens.contains("numero");
            boolean vencimiento = tabla.contains("tarjeta") && (col.contains("expir") || col.contains("vencim"));
            return token || numero || vencimiento;
        }).map(c -> c.get("esquema") + "." + c.get("tabla") + "." + c.get("columna")).toList();
        assertThat(sospechosas).isEmpty();
        // lo único que existe de una tarjeta: referencia opaca del emisor + últimos 4
        assertThat(columnas).anyMatch(c -> "tarjeta_credito".equals(c.get("tabla")) && "ultimos_4".equals(c.get("columna")));
        assertThat(columnas).anyMatch(c -> "tarjeta_credito".equals(c.get("tabla")) && "ref_tarjeta_emisor".equals(c.get("columna")));
    }

    @Test
    void laBaseDeDatosRechazaGuardarMasQueLosUltimos4() {
        UsuarioPrueba u = usuarioConBancos();
        long idTarjeta = ((Number) u.api().get("/api/v1/tarjetas").lista().getFirst().get("idTarjeta")).longValue();
        long idCuenta = jdbc.sql("SELECT id_cuenta FROM consolidacion.cuenta_vinculada WHERE id_usuario = :u LIMIT 1").param("u", u.idUsuario())
                .query(Long.class).single();
        // CHECK (ultimos_4 ~ '^[0-9]{4}$') — V4__pagos.sql:24 y V3__consolidacion.sql:72
        assertThatThrownBy(() -> jdbc.sql("UPDATE pagos.tarjeta_credito SET ultimos_4 = '12a4' WHERE id_tarjeta = :t").param("t", idTarjeta).update())
                .hasMessageContaining("tarjeta_credito_ultimos_4_check");
        assertThatThrownBy(() -> jdbc.sql("UPDATE consolidacion.cuenta_vinculada SET ultimos_4 = '12a4' WHERE id_cuenta = :c").param("c", idCuenta).update())
                .hasMessageContaining("cuenta_vinculada_ultimos_4_check");
        // CHAR(4): un número más largo ni siquiera cabe
        assertThatThrownBy(() -> jdbc.sql("UPDATE pagos.tarjeta_credito SET ultimos_4 = '4111111111111111' WHERE id_tarjeta = :t")
                .param("t", idTarjeta).update()).hasMessageContaining("character(4)");
    }

    @Test
    void laApiDeTarjetasNuncaDevuelveUnNumeroDeTarjeta() {
        UsuarioPrueba u = usuarioConBancos();
        var r = u.api().get("/api/v1/tarjetas");
        assertThat(r.status()).isEqualTo(200);
        String cuerpo = json.writeValueAsString(r.cuerpo());
        assertThat(r.lista()).isNotEmpty().allSatisfy(t -> assertThat(t.get("ultimos4").toString()).matches("\\d{4}"));
        assertThat(SECUENCIA_PAN.matcher(cuerpo).find()).as("secuencia de 13–19 dígitos en %s", cuerpo).isFalse();
        assertThat(cuerpo.toLowerCase()).doesNotContain("\"pan\"").doesNotContain("cvv").doesNotContain("numerotarjeta");
    }

    // ------------------------------------------------------------------------------------------ Fase E (E-1)

    /** (b) Estímulo: el emisor manda una tarjeta con referencia = PAN de prueba. El núcleo no la guarda ni la devuelve. */
    @Test
    void elNucleoNoPersisteNiDevuelveUnPanAunqueElEmisorLoEnvie() {
        emisor.conTrampaPan = true;
        try {
            UsuarioPrueba u = usuarioConBancos();
            var r = u.api().get("/api/v1/tarjetas");
            assertThat(r.status()).isEqualTo(200);
            String cuerpo = json.writeValueAsString(r.cuerpo());
            assertThat(r.lista()).extracting(t -> t.get("ultimos4")).contains("7781").doesNotContain("1111");
            assertThat(tieneFormaDePan(cuerpo)).as("PAN en GET /tarjetas").isFalse();
            assertThat(cuerpo).doesNotContain(EmisorFalso.PAN_TRAMPA);
            long idTarjeta = ((Number) r.lista().getFirst().get("idTarjeta")).longValue();
            var b = u.api().post("/api/v1/tarjetas/" + idTarjeta + "/beneficiario", null);
            assertThat(tieneFormaDePan(json.writeValueAsString(b.cuerpo()))).as("PAN en el beneficiario").isFalse();

            assertThat(jdbc.sql("SELECT COUNT(*) FROM pagos.tarjeta_credito WHERE id_usuario = :u AND (ref_tarjeta_emisor = :p OR ultimos_4 = '1111')")
                    .param("u", u.idUsuario()).param("p", EmisorFalso.PAN_TRAMPA).query(Long.class).single()).as("la trampa no se guardó").isZero();
            assertThat(jdbc.sql("SELECT COUNT(*) FROM pagos.tarjeta_credito WHERE id_usuario = :u").param("u", u.idUsuario()).query(Long.class).single())
                    .as("la tarjeta normal sí").isEqualTo(1);
            List<String> detalles = jdbc.sql("""
                    SELECT detalle::text FROM auditoria.evento WHERE accion = 'TARJETA_EMISOR_DESCARTADA' AND detalle ->> 'idUsuario' = :u
                    """).param("u", String.valueOf(u.idUsuario())).query(String.class).list();
            assertThat(detalles).as("evento de auditoría del descarte").isNotEmpty()
                    .allSatisfy(d -> assertThat(d).doesNotContain(EmisorFalso.PAN_TRAMPA).contains("0902").contains("PAN"));
        } finally {
            emisor.conTrampaPan = false;
        }
    }

    /**
     * (c) Barrido del contenido guardado DESPUÉS de un recorrido F1 + F2 completo (con la trampa del emisor activa): tarjetas,
     * beneficiario, pago capturado y conciliación. Cero valores con forma de PAN en todo el texto/JSON del núcleo y del outbox.
     */
    @Test
    void ningunValorGuardadoTieneFormaDePan() {
        emisor.conTrampaPan = true;
        try {
            UsuarioPrueba u = usuarioConBancos();
            long idTarjeta = ((Number) u.api().get("/api/v1/tarjetas").lista().getFirst().get("idTarjeta")).longValue();
            u.api().post("/api/v1/tarjetas/" + idTarjeta + "/beneficiario", null);
            long idCuenta = ((Number) u.api().get("/api/v1/pagos-tdc/cuentas-origen").lista().getFirst().get("idCuenta")).longValue();
            u.api().conStepUp(stepUp(u, true));
            String clave = UUID.randomUUID().toString();
            var pago = u.api().conCabecera("Idempotency-Key", clave).post("/api/v1/pagos-tdc", Map.of("idTarjeta", idTarjeta, "idCuentaOrigen", idCuenta,
                    "montoCts", 1_500_000, "beneficiarioConfirmado", true));
            assertThat(pago.status()).as("pago: %s", pago.cuerpo()).isEqualTo(201);
            assertThat(pago.texto("estado")).isEqualTo("CAPTURADO");
            // conciliación de una fecha propia con el registro de este pago (no interfiere con la del día de otras pruebas)
            LocalDate dia = LocalDate.of(2025, 7, 1);
            RegistroArchivo reg = new RegistroArchivo(1, clave, pago.texto("referenciaSuiche"), 1_500_000, "capturado", OffsetDateTime.now(VET));
            suiche.archivosForzados.put(dia, new ArchivoLiquidacion(dia, "LIQ_SINPAN_" + dia + ".json", "0".repeat(64), true, 1, 1_500_000, List.of(reg)));
            var c = conciliador().post("/api/v1/backoffice/conciliaciones", Map.of("fecha", dia.toString()));
            assertThat(c.status()).as("conciliación: %s", c.cuerpo()).isEqualTo(200);
            assertThat(c.largo("conciliados")).isEqualTo(1);
        } finally {
            emisor.conTrampaPan = false;
        }
        assertThat(barrer()).as("valores con forma de PAN (dígitos enmascarados)").isEmpty();
        // y el recorrido sí pasó por la guarda (el estímulo existió)
        assertThat(jdbc.sql("SELECT COUNT(*) FROM auditoria.evento WHERE accion = 'TARJETA_EMISOR_DESCARTADA'").query(Long.class).single())
                .isPositive();
    }

    /** (M3, autoprueba permanente del barrido) Un PAN en una columna de nombre inocuo SÍ se detecta; la transacción se revierte. */
    @Test
    void elBarridoDetectaUnPanEnUnaColumnaInocua() {
        UsuarioPrueba u = usuarioConBancos();
        long idTarjeta = ((Number) u.api().get("/api/v1/tarjetas").lista().getFirst().get("idTarjeta")).longValue();
        String inyectado = "Mi visa 4111-1111-1111-1111";
        Set<Hallazgo> antes = barrer();
        Set<Hallazgo> hallazgos = tx.execute(estado -> {
            estado.setRollbackOnly();
            jdbc.sql("UPDATE pagos.tarjeta_credito SET alias_usuario = :a WHERE id_tarjeta = :t").param("a", inyectado)
                    .param("t", idTarjeta).update();
            return barrer();
        });
        // ronda 2 (C-03): se exige el valor EXACTO inyectado, no solo la columna (otro valor nuevo de la misma columna no basta)
        assertThat(nuevos(hallazgos, antes)).as("el valor inyectado es un hallazgo NUEVO")
                .contains(new Hallazgo("pagos.tarjeta_credito.alias_usuario", inyectado));
        assertThat(jdbc.sql("SELECT COALESCE(alias_usuario, '') FROM pagos.tarjeta_credito WHERE id_tarjeta = :t").param("t", idTarjeta)
                .query(String.class).single()).as("revertido").doesNotContain("4111");
    }

    @Test
    void elDetectorDeLaPruebaReconoceLosCasosLimite() {
        assertThat(tieneFormaDePan("4111111111111111")).isTrue();
        assertThat(tieneFormaDePan("{\"ref\":\"TDC-4111111111111111\"}")).isTrue();
        assertThat(tieneFormaDePan("4111 1111 1111 1111")).isTrue();
        assertThat(tieneFormaDePan("4222222222223")).as("Luhn inválido (13 dígitos: una sola ventana)").isFalse();
        assertThat(tieneFormaDePan("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855")).as("hash hexadecimal").isFalse();
        assertThat(tieneFormaDePan("TDC-0902-abc123")).isFalse();
    }

    // ------------------------------------------------------------------------------------------ Ronda 3 (consolidación Codex)

    /** Formatos de PAN que la ronda 3 cubre (C-13). Todos son el mismo PAN de prueba público o el Amex de prueba público. */
    /** MasterCard de prueba público (ronda 4). */
    static final String PAN_MC = "5555555555554444";

    /**
     * Ronda 4 (C-17): formatos con el PAN junto a otro grupo de dígitos, los separadores que la ronda 3 no cubría y el PAN pegado a
     * letras. El barrido propio los reconoce (control del barrido: con fronteras por tramo entero, como en la ronda 3, fallaría).
     */
    static final List<String> FORMATOS_VENTANA = List.of("4111 1111 1111 1111 12/29", "4111 1111 1111 1111/12-29", "TDC-0902-4111-1111-1111-1111",
            "0902 4111 1111 1111 1111", "MARIA 2 3782 822463 10005", "3782 822463 10005 1234", "5555 5555 5555 4444 12/29",
            "4111,1111,1111,1111", "4111_1111_1111_1111", "4111  1111  1111  1111", "4111 - 1111 - 1111 - 1111", "TDC4111111111111111",
            "ref4111111111111111x");

    static final List<String> FORMATOS_NUEVOS = List.of("3782 822463 10005", "3782-822463-10005", "4111.1111.1111.1111", "4111/1111/1111/1111");

    /** (C-13) autoprueba: el barrido reconoce Amex 4-6-5 y los separadores punto y barra; sigue sin confundir hashes ni UUID. */
    @Test
    void elDetectorDeLaPruebaReconoceAmexYLosSeparadoresPuntoYBarra() {
        for (String f : FORMATOS_NUEVOS) {
            assertThat(tieneFormaDePan(f)).as(f).isTrue();
            assertThat(tieneFormaDePan("{\"alias\": \"mi tarjeta " + f + "\"}")).as(f).isTrue();
        }
        assertThat(tieneFormaDePan("pago 1500000 4111111111111111")).as("un grupo PAN dentro de un tramo más largo").isTrue();
        assertThat(tieneFormaDePan("c2f1b5a8-1234-5678-9012-345678901234")).as("UUID").isFalse();
        assertThat(tieneFormaDePan("2026-11-27 10:46:04.123-04")).as("fecha y hora").isFalse();
    }

    /** (C-13, pedido de Codex) control positivo revertido en el JSON del outbox: un PAN en {@code event_publication} SÍ se detecta. */
    @Test
    void elBarridoDetectaUnPanAmexEnElJsonDelOutbox() {
        usuarioConBancos();   // asegura filas en el outbox
        String[] fila = ultimoEventoDelOutbox();
        // ronda 3 (C-10): un evento del outbox se juzga siempre decodificado y por su event_type, nunca por el texto crudo
        assertThat(eventoTieneFormaDePan(fila[2], fila[1])).as("el evento legítimo elegido no tiene forma de PAN: %s", new Hallazgo("outbox", fila[1]))
                .isFalse();
        String inyectado = "{\"nota\":\"tarjeta 3782 822463 10005\"}";
        Set<Hallazgo> antes = barrer();
        Set<Hallazgo> hallazgos = tx.execute(estado -> {
            estado.setRollbackOnly();
            int n = jdbc.sql("UPDATE public.event_publication SET serialized_event = :s WHERE id = CAST(:id AS uuid)")
                    .param("s", inyectado).param("id", fila[0]).update();
            assertThat(n).isEqualTo(1);
            return barrer();
        });
        // 2026-11-27-ci: comparación contra el estado PREVIO y por valor (no "la columna ya no aparece"), así el control no depende
        // de lo que otras clases dejaron en el outbox compartido; la ausencia global de PAN la exigen las pruebas de barrido.
        assertThat(columnas(nuevos(hallazgos, antes))).as("el valor inyectado es un hallazgo NUEVO en el outbox")
                .containsExactly("public.event_publication.serialized_event");
        assertThat(nuevos(hallazgos, antes)).as("ronda 2 (C-03): el hallazgo nuevo es el valor EXACTO inyectado")
                .contains(new Hallazgo("public.event_publication.serialized_event", inyectado));
        assertThat(eventoDelOutbox(fila[0])).as("revertido: la fila vuelve a su valor").isEqualTo(fila[1]);
        assertThat(nuevos(barrer(), antes)).as("revertido: ningún hallazgo nuevo").isEmpty();
    }

    /** (C-13) control positivo revertido con los formatos nuevos en una columna de nombre inocuo. */
    @Test
    void elBarridoDetectaLosFormatosNuevosEnUnaColumnaInocua() {
        UsuarioPrueba u = usuarioConBancos();
        long idTarjeta = ((Number) u.api().get("/api/v1/tarjetas").lista().getFirst().get("idTarjeta")).longValue();
        Set<Hallazgo> antes = barrer();
        for (String f : FORMATOS_NUEVOS) {
            Set<Hallazgo> hallazgos = tx.execute(estado -> {
                estado.setRollbackOnly();
                jdbc.sql("UPDATE pagos.tarjeta_credito SET alias_usuario = :a WHERE id_tarjeta = :t").param("a", "Mi " + f).param("t", idTarjeta).update();
                return barrer();
            });
            assertThat(nuevos(hallazgos, antes)).as(f).contains(new Hallazgo("pagos.tarjeta_credito.alias_usuario", "Mi " + f));
        }
    }

    /** Solo los dígitos: para buscar un PAN en un texto sin importar cómo se agrupó. */
    static String digitos(String s) {
        return s == null ? "" : s.replaceAll("[^0-9]", "");
    }

    /**
     * (C-13) estímulo por cada formato nuevo: el emisor entrega, junto a la normal, una tarjeta con UN campo con forma de PAN en
     * ese formato (referencia agrupada Amex, con punto, con barra, pegada a letras; titular con PAN; últimos 4 con un PAN). Ninguna se
     * guarda ni se devuelve; cada una deja su auditoría de descarte sin el valor.
     */
    @Test
    void cadaFormatoNuevoQueMandeElEmisorSeDescartaSinGuardarNiDevolverElValor() {
        EstadoCuentaExterno ec = new EstadoCuentaExterno(LocalDate.now(VET).minusDays(7), LocalDate.now(VET).plusDays(8), 1_000_000, 100_000);
        List<TarjetaExterna> trampas = List.of(
                new TarjetaExterna("3782 822463 10005", "0005", "MARIA PEREZ", ec, "amex"),
                new TarjetaExterna("4111.1111.1111.1111", "1111", "MARIA PEREZ", ec, "visa"),
                new TarjetaExterna("4111/1111/1111/1111", "1112", "MARIA PEREZ", ec, "visa"),
                new TarjetaExterna("TDC4111111111111111", "1113", "MARIA PEREZ", ec, "visa"),
                new TarjetaExterna("TDC-0902-trampa-titular", "1114", "MARIA 3782-822463-10005", ec, "amex"),
                new TarjetaExterna("TDC-0902-trampa-ultimos4", "4111111111111111", "MARIA PEREZ", ec, "visa"),
                // ronda 4 (C-17, R3-01): el PAN junto a otro grupo de dígitos
                new TarjetaExterna("TDC-0902-4111-1111-1111-1111", "1115", "MARIA PEREZ", ec, "visa"),
                new TarjetaExterna("5555 5555 5555 4444 12/29", "4444", "MARIA PEREZ", ec, "mastercard"),
                new TarjetaExterna("3782 822463 10005 1234", "0005", "MARIA PEREZ", ec, "amex"),
                new TarjetaExterna("TDC-0902-trampa-titular2", "1116", "MARIA 0902 4111 1111 1111 1111", ec, "visa"));
        emisor.trampasExtra = trampas;
        try {
            UsuarioPrueba u = usuarioConBancos();
            var r = u.api().get("/api/v1/tarjetas");
            assertThat(r.status()).isEqualTo(200);
            String cuerpo = json.writeValueAsString(r.cuerpo());
            assertThat(r.lista()).extracting(t -> t.get("ultimos4")).containsExactly("7781");
            assertThat(tieneFormaDePan(cuerpo)).as("PAN en GET /tarjetas").isFalse();
            assertThat(digitos(cuerpo)).doesNotContain("378282246310005").doesNotContain(PAN_MC).doesNotContain(EmisorFalso.PAN_TRAMPA);
            assertThat(jdbc.sql("SELECT COUNT(*) FROM pagos.tarjeta_credito WHERE id_usuario = :u").param("u", u.idUsuario()).query(Long.class).single())
                    .as("solo la tarjeta normal").isEqualTo(1);
            List<String> detalles = jdbc.sql("""
                    SELECT detalle::text FROM auditoria.evento WHERE accion = 'TARJETA_EMISOR_DESCARTADA' AND detalle ->> 'idUsuario' = :u
                    """).param("u", String.valueOf(u.idUsuario())).query(String.class).list();
            assertThat(detalles).as("al menos un descarte auditado por trampa").hasSizeGreaterThanOrEqualTo(trampas.size())
                    .allSatisfy(d -> assertThat(digitos(d)).doesNotContain("378282246310005").doesNotContain(PAN_MC).doesNotContain(EmisorFalso.PAN_TRAMPA));
        } finally {
            emisor.trampasExtra = List.of();
        }
        assertThat(barrer()).as("valores con forma de PAN (dígitos enmascarados)").isEmpty();
    }

    /**
     * (C-12, Codex H-03) la respuesta del suiche al consultar el beneficiario no es confiable: con {@code ultimos4} que no son 4
     * dígitos (un PAN, nulo) o que no coinciden con la tarjeta, o con un titular con forma de PAN, nulo, vacío o demasiado largo, el
     * núcleo responde 502 sin guardar el titular, sin devolver el valor y sin escribirlo en la auditoría, el outbox ni el log.
     */
    @Test
    @ExtendWith(OutputCaptureExtension.class)
    void unaRespuestaDeBeneficiarioInvalidaEs502SinGuardarAuditarNiDevolverElValor(CapturedOutput salida) {
        UsuarioPrueba u = usuarioConBancos();
        long idTarjeta = ((Number) u.api().get("/api/v1/tarjetas").lista().getFirst().get("idTarjeta")).longValue();
        String titularAntes = titular(idTarjeta);
        String ref = jdbc.sql("SELECT ref_tarjeta_emisor FROM pagos.tarjeta_credito WHERE id_tarjeta = :t").param("t", idTarjeta).query(String.class).single();
        Map<Beneficiario, String> casos = new LinkedHashMap<>();
        casos.put(new Beneficiario("MARIA PEREZ", EmisorFalso.PAN_TRAMPA, ref), "ULTIMOS4_INVALIDO");
        casos.put(new Beneficiario("MARIA PEREZ", null, ref), "ULTIMOS4_INVALIDO");
        casos.put(new Beneficiario("MARIA PEREZ", "77810", ref), "ULTIMOS4_INVALIDO");
        casos.put(new Beneficiario("MARIA PEREZ", "1234", ref), "ULTIMOS4_NO_COINCIDE");
        casos.put(new Beneficiario("MARIA 4111 1111 1111 1111", "7781", ref), "TITULAR_CON_FORMA_DE_PAN");
        casos.put(new Beneficiario("MARIA 3782 822463 10005", "7781", ref), "TITULAR_CON_FORMA_DE_PAN");
        casos.put(new Beneficiario("TITULAR4111111111111111", "7781", ref), "TITULAR_CON_FORMA_DE_PAN");
        // ronda 4 (C-17, R3-01): el PAN junto a otro grupo de dígitos en el titular
        casos.put(new Beneficiario("MARIA 0902 4111 1111 1111 1111", "7781", ref), "TITULAR_CON_FORMA_DE_PAN");
        casos.put(new Beneficiario("MARIA 5555 5555 5555 4444 12/29", "7781", ref), "TITULAR_CON_FORMA_DE_PAN");
        casos.put(new Beneficiario("MARIA 2 3782 822463 10005", "7781", ref), "TITULAR_CON_FORMA_DE_PAN");
        casos.put(new Beneficiario(null, "7781", ref), "TITULAR_INVALIDO");
        casos.put(new Beneficiario("   ", "7781", ref), "TITULAR_INVALIDO");
        casos.put(new Beneficiario("M".repeat(121), "7781", ref), "TITULAR_INVALIDO");
        long consultadosAntes = contarAuditoria("BENEFICIARIO_CONSULTADO", idTarjeta);
        try {
            for (var caso : casos.entrySet()) {
                suiche.beneficiarioForzado = caso.getKey();
                var b = u.api().post("/api/v1/tarjetas/" + idTarjeta + "/beneficiario", null);
                String cuerpo = json.writeValueAsString(b.cuerpo());
                assertThat(b.status()).as("%s → %s", caso.getKey(), cuerpo).isEqualTo(502);
                assertThat(b.texto("codigo")).isEqualTo("SERVICIO_EXTERNO");
                assertThat(digitos(cuerpo)).as("la respuesta no lleva el valor").doesNotContain(EmisorFalso.PAN_TRAMPA).doesNotContain("378282246310005").doesNotContain(PAN_MC);
                assertThat(cuerpo).doesNotContain("MARIA 4111").doesNotContain("M".repeat(121));
                assertThat(titular(idTarjeta)).as("el titular guardado no cambia").isEqualTo(titularAntes);
                String detalle = jdbc.sql("""
                        SELECT detalle::text FROM auditoria.evento WHERE accion = 'BENEFICIARIO_RESPUESTA_INVALIDA' AND id_entidad = :t
                         ORDER BY id_evento DESC LIMIT 1
                        """).param("t", String.valueOf(idTarjeta)).query(String.class).single();
                assertThat(detalle).contains(caso.getValue());
                assertThat(digitos(detalle)).doesNotContain(EmisorFalso.PAN_TRAMPA).doesNotContain("378282246310005").doesNotContain(PAN_MC);
            }
            assertThat(contarAuditoria("BENEFICIARIO_RESPUESTA_INVALIDA", idTarjeta)).isEqualTo(casos.size());
            assertThat(contarAuditoria("BENEFICIARIO_CONSULTADO", idTarjeta)).as("ninguna consulta inválida se audita como válida")
                    .isEqualTo(consultadosAntes);
        } finally {
            suiche.beneficiarioForzado = null;
        }
        assertThat(digitos(salida.getAll())).as("el log no lleva el valor").doesNotContain(EmisorFalso.PAN_TRAMPA).doesNotContain("378282246310005").doesNotContain(PAN_MC);
        assertThat(barrer()).as("valores con forma de PAN (dígitos enmascarados)").isEmpty();
        // control: la respuesta normal del suiche sigue confirmando
        var ok = u.api().post("/api/v1/tarjetas/" + idTarjeta + "/beneficiario", null);
        assertThat(ok.status()).as("control: %s", ok.cuerpo()).isEqualTo(200);
        assertThat(ok.texto("ultimos4")).isEqualTo("7781");
        assertThat(titular(idTarjeta)).isEqualTo("MARIA PEREZ");
    }

    // ------------------------------------------------------------------------------------------ Ronda 4 (final U-27): C-17

    /** Autoprueba del barrido: ventanas (PAN junto a otro grupo de dígitos), separadores nuevos y pegado a letras; negativos exactos. */
    @Test
    void elDetectorDeLaPruebaReconoceElPanJuntoAOtrosGruposDeDigitos() {
        assertThat(FORMATOS_VENTANA).allSatisfy(f -> assertThat(tieneFormaDePan(f)).as(f).isTrue());
        assertThat(tieneFormaDePan("{\"clave\":\"" + java.util.UUID.nameUUIDFromBytes("x".getBytes()) + "\"}")).as("UUID exacto").isFalse();
        assertThat(tieneFormaDePan("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855")).as("SHA-256 exacto").isFalse();
        assertThat(tieneFormaDePan("0".repeat(40))).as("relleno de ceros").isFalse();
        assertThat(tieneFormaDePan("TDC-0902-12345678")).isFalse();
    }

    /**
     * 2026-11-27-ci (regresión): el valor EXACTO que hizo fallar el barrido en Linux (GitHub Actions y contenedor
     * {@code eclipse-temurin:21-jdk}): el JSON de {@code EventosIdentidad.UsuarioRegistrado} en el outbox con la fecha-hora en
     * nanosegundos y el desfase de Caracas: el tramo {@code 24.844030144-04} da 13 dígitos que pasan Luhn. Ronda 3 (C-10): el
     * detector general ya no excluye fechas (como en b36bd99) y SÍ lo marca; lo que no lo marca es el barrido del outbox, porque
     * {@code fechaHora} es un campo {@code OffsetDateTime} tipado de ese evento ({@link #eventoTieneFormaDePan}).
     */
    @Test
    void elDetectorDeLaPruebaNoConfundeUnaFechaHoraIsoEnNanosegundosConUnPan() {
        String evento = "{\"idUsuario\":7,\"fechaHora\":\"2026-11-27T20:11:24.844030144-04:00\"}";
        String usuario = EventosIdentidad.UsuarioRegistrado.class.getName();
        assertThat(pasaLuhn("2484403014404")).as("el tramo segundos|fracción|desfase SÍ pasa Luhn: por eso marcaba").isTrue();
        assertThat(tieneFormaDePan("24.844030144-04")).as("el mismo tramo fuera de una fecha-hora se sigue marcando").isTrue();
        assertThat(tieneFormaDePan(evento)).as("ronda 3: el detector general no tiene máscara de fechas").isTrue();
        assertThat(eventoTieneFormaDePan(usuario, evento)).as("evento legítimo del outbox: campo temporal tipado").isFalse();
        assertThat(eventoTieneFormaDePan(usuario, "{\"fechaHora\":\"2026-11-27T20:11:24.844030144Z\"}")).isFalse();
        assertThat(eventoTieneFormaDePan(usuario, "{\"fechaHora\":\"2026-11-27T20:11:24-04:00\"}")).isFalse();
        // T13 · ronda 2 (C-01): un PAN unido por un separador a la fecha-hora (por la izquierda o por la derecha) y la fecha-hora en
        // texto libre se marcan, en texto plano y como valor JSON, con el detector general y con el del outbox para cada tipo de la lista
        List<String> panJuntoAFechaHora = List.of("4111 1111 1111 1111-11-27T20:11:24Z", "4111-1111-1111-1111-11-27T20:11:24.844030144-04:00",
                "5500.0000.0000.0004-01-01T00:00:00Z", "2026-11-27T20:11:24-04:41 11 1111 1111 1111", "registro 2026-11-27T20:11:24.844030144-04:00");
        List<String> casos = new ArrayList<>(panJuntoAFechaHora);
        panJuntoAFechaHora.forEach(x -> casos.add("{\"nota\":\"" + x + "\"}"));
        assertThat(casos).hasSize(10).allSatisfy(x -> assertThat(tieneFormaDePan(x)).as(x).isTrue());
        for (String tipo : CAMPOS_TEMPORALES.keySet()) {
            assertThat(casos).allSatisfy(x -> assertThat(eventoTieneFormaDePan(tipo, x)).as("%s · %s", tipo, x).isTrue());
        }
        // controles: la exclusión no esconde un PAN
        assertThat(eventoTieneFormaDePan(usuario, "{\"fechaHora\":\"2026-11-27T20:11:24.844030144-04:00\",\"nota\":\"4111 1111 1111 1111\"}"))
                .isTrue();
        assertThat(tieneFormaDePan("4111111111111111-2026-11-27T20:11:24.844030144-04:00")).as("PAN pegado por guion").isTrue();
        assertThat(tieneFormaDePan("2026-11-27T20:11:24.4111111111111111-04:00")).as("fracción de 16 dígitos: no es ISO").isTrue();
        assertThat(tieneFormaDePan("2026-13-27T20:11:24.844030144-04:00")).as("mes 13: no es fecha, se mira el tramo").isTrue();
        assertThat(eventoTieneFormaDePan(usuario, "{\"fechaHora\":\"2026-13-27T20:11:24.844030144-04:00\"}")).as("mes 13 en el campo tipado")
                .isTrue();
    }

    /** Fecha-hora con nanosegundos cuyo tramo {@code 24|844030144|04} pasa Luhn (la del fallo de CI). */
    static final String FECHA_LUHN = "2026-11-27T20:11:24.844030144-04:00";
    /** Fecha-hora legítima cuyo tramo {@code 24|844030145|04} NO pasa Luhn: así el resultado de cada caso depende solo del resto. */
    static final String FECHA_SIN_LUHN = "2026-11-27T20:11:24.844030145-04:00";
    static final String MOVIMIENTO = EventosConsolidacion.MovimientoRegistrado.class.getName();

    @Autowired
    EventSerializer serializadorOutbox;

    /** JSON del evento con el serializador REAL del outbox (Spring Modulith 2.1.2 + el JsonMapper de la aplicación). */
    private String serializar(Object evento) {
        return serializadorOutbox.serialize(evento).toString();
    }

    private String movimiento(String fechaHora, String descripcion) {
        return serializar(new EventosConsolidacion.MovimientoRegistrado(7, 11, 3, "credito", "ingreso", 1_500_000, "VES",
                OffsetDateTime.parse(fechaHora), descripcion));
    }

    /** JSON real de un evento legítimo del tipo dado (uno de {@link #CAMPOS_TEMPORALES}) con esa fecha-hora. */
    private String eventoLegitimo(String tipo, String fechaHora) {
        OffsetDateTime f = OffsetDateTime.parse(fechaHora);
        if (tipo.equals(EventosIdentidad.UsuarioRegistrado.class.getName())) {
            return serializar(new EventosIdentidad.UsuarioRegistrado(7, f));
        }
        if (tipo.equals(EventosPagos.PagoSolicitado.class.getName())) {
            return serializar(new EventosPagos.PagoSolicitado(7, 9, 1_500_000, f));
        }
        assertThat(tipo).isEqualTo(MOVIMIENTO);
        return movimiento(fechaHora, "Pago de nomina");
    }

    /**
     * Ronda 3 (C-10, E-5.7): el barrido del outbox excluye SOLO los campos temporales tipados, a profundidad 1, con un valor ISO
     * válido y según el event_type (F1-F2). Los JSON legítimos salen del serializador real del outbox.
     */
    @Test
    void elBarridoDelOutboxExcluyeSoloLosCamposTemporalesTipados() {
        assertThat(pasaLuhn("2484403014404")).as("FECHA_LUHN").isTrue();
        // F1: MovimientoRegistrado real; la exclusión es necesaria (crudo = true) y está acotada (outbox = false)
        String f1 = movimiento(FECHA_LUHN, "Pago de nomina");
        assertThat(f1).contains("\"fechaHora\":\"" + FECHA_LUHN + "\"");
        assertThat(tieneFormaDePan(f1)).as("F1 crudo").isTrue();
        assertThat(eventoTieneFormaDePan(MOVIMIENTO, f1)).as("F1 outbox").isFalse();
        // F2: lo mismo con UsuarioRegistrado y PagoSolicitado
        for (String tipo : List.of(EventosIdentidad.UsuarioRegistrado.class.getName(), EventosPagos.PagoSolicitado.class.getName())) {
            String f2 = eventoLegitimo(tipo, FECHA_LUHN);
            assertThat(f2).as(tipo).contains("\"fechaHora\":\"" + FECHA_LUHN + "\"");
            assertThat(tieneFormaDePan(f2)).as("F2 crudo · %s", tipo).isTrue();
            assertThat(eventoTieneFormaDePan(tipo, f2)).as("F2 outbox · %s", tipo).isFalse();
        }
        assertThat(eventoTieneFormaDePan("ve.impulsatech.ahorramas.x.api.EventoDesconocido", f1)).as("tipo desconocido: se barre entero").isTrue();
        assertThat(eventoTieneFormaDePan(null, f1)).as("sin tipo: se barre entero").isTrue();
    }

    /**
     * Ronda 3 (C-10, E-5.7): fuera de la exclusión tipada, el barrido del outbox lo barre TODO (T1-T12; T13 está en
     * {@code elDetectorDeLaPruebaNoConfundeUnaFechaHoraIsoEnNanosegundosConUnPan}). Va aparte de F1-F2 para que una contraprueba que
     * rompa la exclusión muestre, caso por caso, cuáles de T1-T12 dejan de detectarse.
     */
    @Test
    void elBarridoDelOutboxBarreTodoLoDemasSinExcepcionTemporal() {
        assertThat(pasaLuhn("2484403014504")).as("FECHA_SIN_LUHN").isFalse();
        assertThat(pasaLuhn("4212345678004")).as("…:42.123456780-04").isTrue();
        assertThat(pasaLuhn("4111111111101")).as("…:41.111111111-01").isTrue();
        // el JSON legítimo de base de los casos T no se marca por sí mismo
        String legitimo = "{\"fechaHora\":\"" + FECHA_SIN_LUHN + "\"}";
        assertThat(tieneFormaDePan(legitimo)).isFalse();
        assertThat(eventoTieneFormaDePan(MOVIMIENTO, legitimo)).isFalse();

        Map<String, String> casos = new LinkedHashMap<>();
        // T1 (Codex M2): comilla escapada en la descripción (serializador real)
        String t1 = movimiento(FECHA_SIN_LUHN, "registro \"2026-11-27T20:11:42.123456780-04:00");
        assertThat(t1).contains("registro \\\"2026-11-27T20:11:42.123456780-04:00\"");
        casos.put("T1", t1);
        // T2 (Codex) y T3 (Claude M1/F25): la descripción ENTERA es una fecha-hora (campo de texto, no tipado)
        casos.put("T2", movimiento(FECHA_SIN_LUHN, "2026-11-27T20:11:42.123456780-04:00"));
        casos.put("T3", movimiento(FECHA_SIN_LUHN, "2026-11-27T20:11:41.111111111-01:00"));
        // T4 (Codex M3): la fecha-hora como CLAVE
        casos.put("T4", "{\"2026-11-27T20:11:42.123456780-04:00\":1,\"fechaHora\":\"" + FECHA_SIN_LUHN + "\"}");
        // T5 (Codex M4): comillas literales en texto plano (y como raíz JSON de tipo texto)
        casos.put("T5a", "\"2026-11-27T20:11:42.123456780-04:00\"");
        casos.put("T5b", "registro \"2026-11-27T20:11:42.123456780-04:00\" fin");
        // T6: campo de la lista con un valor que no es fecha-hora
        casos.put("T6", "{\"fechaHora\":\"4111 1111 1111 1111-11-27T20:11:24Z\"}");
        // T7: el nombre de la lista anidado (objeto y arreglo); el tipo fuera de la lista va aparte (abajo)
        casos.put("T7b", "{\"x\":{\"fechaHora\":\"2026-11-27T20:11:42.123456780-04:00\"},\"fechaHora\":\"" + FECHA_SIN_LUHN + "\"}");
        casos.put("T7c", "{\"x\":[{\"fechaHora\":\"2026-11-27T20:11:42.123456780-04:00\"}],\"fechaHora\":\"" + FECHA_SIN_LUHN + "\"}");
        // T8: clave duplicada, en los dos órdenes (con el árbol "gana la última": sin detección estricta, T8b ocultaría el PAN)
        casos.put("T8a", "{\"fechaHora\":\"" + FECHA_SIN_LUHN + "\",\"fechaHora\":\"4111 1111 1111 1111\"}");
        casos.put("T8b", "{\"fechaHora\":\"4111 1111 1111 1111\",\"fechaHora\":\"" + FECHA_SIN_LUHN + "\"}");
        // T9: basura al final
        casos.put("T9", legitimo + " 4111 1111 1111 1111");
        // T10 (C-14): dígitos o separadores escritos como escapes de Unicode en el JSON crudo
        casos.put("T10a", "{\"fechaHora\":\"" + FECHA_SIN_LUHN + "\",\"descripcion\":\"\\u0034111 1111 1111 1111\"}");
        casos.put("T10b", "{\"fechaHora\":\"" + FECHA_SIN_LUHN + "\",\"descripcion\":\"4111\\u00201111\\u00201111\\u00201111\"}");
        casos.put("T10c", "{\"fechaHora\":\"" + FECHA_SIN_LUHN + "\",\"descripcion\":\"4111 11\\u00311 1111 1111\"}");
        // T11: texto que no es JSON
        casos.put("T11", "nota 4111 1111 1111 1111");
        // T12: números (entero, decimal con su literal completo y números seguidos de un arreglo, como los ve el barrido crudo)
        casos.put("T12a", "{\"idPago\":4111111111111111}");
        casos.put("T12b", "{\"montoCts\":5105105105105100.0}");
        casos.put("T12c", "{\"montos\":[4111,1111,1111,1111]}");
        assertThat(casos).allSatisfy((id, x) -> assertThat(eventoTieneFormaDePan(MOVIMIENTO, x)).as("%s: %s", id, x).isTrue());
        // T7a: el nombre de la lista en un tipo que NO está en la lista
        assertThat(eventoTieneFormaDePan(EventosIdentidad.KycResuelto.class.getName(),
                "{\"idUsuario\":7,\"aprobado\":true,\"fechaHora\":\"2026-11-27T20:11:42.123456780-04:00\"}")).as("T7a").isTrue();
        // T5 también con el detector general; T10b/T10c y T12c fijan qué veía el barrido crudo (b36bd99)
        assertThat(tieneFormaDePan(casos.get("T5a"))).as("T5a crudo").isTrue();
        assertThat(tieneFormaDePan(casos.get("T5b"))).as("T5b crudo").isTrue();
        assertThat(tieneFormaDePan(casos.get("T10b"))).as("T10b: el crudo no lo ve (C-14)").isFalse();
        assertThat(tieneFormaDePan(casos.get("T10c"))).as("T10c: el crudo no lo ve (C-14)").isFalse();
        assertThat(tieneFormaDePan(casos.get("T12c"))).as("T12c: el crudo sí lo ve").isTrue();
    }

    /** Ronda 4 (H-05): cargas del outbox cuyos dígitos solo están completos en el LITERAL de los números (Codex, ronda 3). */
    static final List<String> NUMEROS_POR_SU_LITERAL = List.of("{\"a\":[4002,0.00000000000]}", "{\"a\":[1e-4002,0.00000000000]}");

    /**
     * Ronda 4 (H-05, Codex ronda 3): el barrido del outbox toma los dígitos del TEXTO LITERAL de cada número, también al unir los
     * números seguidos de un arreglo. En {@code [4002,0.00000000000]} el tramo crudo {@code 4002,0.00000000000} contiene
     * {@code 4002000000000000} (16 dígitos, Luhn válido); con el valor del árbol ({@code BigDecimal} → {@code 0E-11}) la ronda 3 barría
     * {@code 4002,0E-11} y lo perdía. b36bd99 (barrido crudo) lo detectaba: es la paridad que se restituye.
     */
    @Test
    void elBarridoDelOutboxTomaLosDigitosDelLiteralDeCadaNumero() {
        assertThat(pasaLuhn("4002000000000000")).as("precondición: la secuencia del literal pasa Luhn").isTrue();
        assertThat(new java.math.BigDecimal("0.00000000000").toString()).as("el valor pierde el literal").isEqualTo("0E-11");
        for (String x : NUMEROS_POR_SU_LITERAL) {
            assertThat(tieneFormaDePan(x)).as("crudo (como b36bd99) · %s", x).isTrue();
            assertThat(eventoTieneFormaDePan(MOVIMIENTO, x)).as("outbox · MovimientoRegistrado · %s", x).isTrue();
            assertThat(eventoTieneFormaDePan(null, x)).as("outbox · sin tipo · %s", x).isTrue();
        }
        // el literal también cuenta fuera de un arreglo y con exponente; y la unión se corta con cualquier elemento que no es número
        assertThat(eventoTieneFormaDePan(MOVIMIENTO, "{\"a\":4002.000000000000}")).isTrue();
        assertThat(eventoTieneFormaDePan(MOVIMIENTO, "{\"a\":4111111111111111e0}")).isTrue();
        assertThat(eventoTieneFormaDePan(MOVIMIENTO, "{\"a\":[[4002],0.00000000000]}")).as("el ']' corta el tramo, como en el crudo")
                .isEqualTo(tieneFormaDePan("{\"a\":[[4002],0.00000000000]}")).isFalse();
        assertThat(eventoTieneFormaDePan(MOVIMIENTO, "{\"a\":[4002,null,0.00000000000]}")).as("'null' corta el tramo, como en el crudo")
                .isEqualTo(tieneFormaDePan("{\"a\":[4002,null,0.00000000000]}")).isFalse();
        // controles de Codex: el escalar 4002e12 no tiene la secuencia en su literal (la 'e' corta el tramo) ni en el crudo
        assertThat(eventoTieneFormaDePan(MOVIMIENTO, "{\"a\":4002e12}")).isFalse();
        assertThat(tieneFormaDePan("{\"a\":4002e12}")).isFalse();
        assertThat(eventoTieneFormaDePan(MOVIMIENTO, "{\"a\":[4002,0E-11]}")).as("literal 0E-11: no hay 11 ceros que barrer").isFalse();
    }

    /**
     * Ronda 4 (H-07 de Codex, C-15): el residual temporal se limita a lo que escribe el serializador real. Con año extendido, la
     * serialización canónica de un {@code OffsetDateTime} lleva a lo sumo 13 dígitos en el tramo de la fecha (se excluye: residual
     * declarado); la variante con cero inicial (14 dígitos) la acepta el filtro de la prueba pero el serializador nunca la escribe.
     */
    @Test
    void elResidualTemporalDelOutboxSeLimitaALaSerializacionCanonica() {
        OffsetDateTime anioExtendido = OffsetDateTime.of(411_111_111, 11, 19, 0, 0, 0, 0, java.time.ZoneOffset.ofHours(-4));
        String canonico = eventoLegitimo(MOVIMIENTO, anioExtendido.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME));
        assertThat(canonico).as("serialización canónica del año extendido").contains("\"fechaHora\":\"+411111111-11-19T00:00:00-04:00\"");
        assertThat(pasaLuhn("4111111111119")).as("tramo de 13 dígitos AAAAAAAAA|MM|DD").isTrue();
        assertThat(tieneFormaDePan(canonico)).as("crudo: el tramo de 13 pasa Luhn").isTrue();
        assertThat(eventoTieneFormaDePan(MOVIMIENTO, canonico)).as("residual C-15 (13 dígitos, serialización canónica)").isFalse();
        String noCanonico = canonico.replace("+411111111-", "+0411111111-");
        assertThat(pasaLuhn("04111111111119")).as("tramo de 14 dígitos de la forma no canónica").isTrue();
        assertThat(tieneFormaDePan(noCanonico)).isTrue();
        assertThat(eventoTieneFormaDePan(MOVIMIENTO, noCanonico)).as("residual fijado: forma no canónica que el outbox no escribe").isFalse();
        assertThat(serializar(new EventosConsolidacion.MovimientoRegistrado(7, 11, 3, "credito", "ingreso", 1_500_000, "VES",
                OffsetDateTime.parse("+0411111111-11-19T00:00:00-04:00"), "x"))).as("el serializador normaliza el año")
                .contains("+411111111-11-19T00:00:00-04:00").doesNotContain("+0411111111");
    }

    /**
     * Ronda 3 (C-10, E-5.6): {@link #CAMPOS_TEMPORALES} es IGUAL a los componentes de fecha-hora de los records de eventos, por
     * reflexión. No consulta la BD. Si alguien agrega un campo temporal a un evento, esta prueba falla y obliga a decidir a mano.
     */
    @Test
    void laListaDeCamposTemporalesDelOutboxCoincideConLosRecordsDeEventos() {
        Map<String, Set<String>> porReflexion = new java.util.HashMap<>();
        int records = 0;
        for (Class<?> contenedor : CLASES_DE_EVENTOS) {
            assertThat(contenedor.getPackageName()).as(contenedor.getName()).startsWith("ve.impulsatech.ahorramas.").endsWith(".api");
            assertThat(contenedor.getDeclaredClasses()).as("eventos de %s", contenedor.getName()).isNotEmpty()
                    .allSatisfy(e -> assertThat(e.isRecord()).as(e.getName()).isTrue());
            for (Class<?> evento : contenedor.getDeclaredClasses()) {
                records++;
                for (RecordComponent c : evento.getRecordComponents()) {
                    assertThat(!c.getType().getPackageName().equals("java.time") || TIPOS_FECHA_HORA.contains(c.getType())
                            || c.getType() == LocalDate.class).as("tipo de java.time sin decidir: %s.%s", evento.getName(), c.getName()).isTrue();
                    if (TIPOS_FECHA_HORA.contains(c.getType())) {
                        porReflexion.computeIfAbsent(evento.getName(), k -> new java.util.TreeSet<>()).add(c.getName());
                    }
                }
            }
        }
        assertThat(records).as("records de eventos revisados").isGreaterThanOrEqualTo(20);
        assertThat(porReflexion).isEqualTo(CAMPOS_TEMPORALES);
    }

    /** Control positivo revertido con texto MIXTO (PAN + otro grupo de dígitos) en una columna inocua y en el JSON del outbox. */
    @Test
    void elBarridoDetectaUnPanJuntoAOtroGrupoEnUnaColumnaInocuaYEnElOutbox() {
        UsuarioPrueba u = usuarioConBancos();
        long idTarjeta = ((Number) u.api().get("/api/v1/tarjetas").lista().getFirst().get("idTarjeta")).longValue();
        String mixto = "Mi visa 4111 1111 1111 1111 12/29";
        String[] fila = ultimoEventoDelOutbox();
        Set<Hallazgo> antes = barrer();
        Set<Hallazgo> enAlias = tx.execute(estado -> {
            estado.setRollbackOnly();
            jdbc.sql("UPDATE pagos.tarjeta_credito SET alias_usuario = :a WHERE id_tarjeta = :t").param("a", mixto).param("t", idTarjeta).update();
            return barrer();
        });
        // ronda 2 (C-03): se exige el valor EXACTO inyectado en cada control, no solo la columna
        assertThat(nuevos(enAlias, antes)).contains(new Hallazgo("pagos.tarjeta_credito.alias_usuario", mixto));
        String enJson = "{\"nota\":\"" + mixto + "\"}";
        Set<Hallazgo> enOutbox = tx.execute(estado -> {
            estado.setRollbackOnly();
            jdbc.sql("UPDATE public.event_publication SET serialized_event = :s WHERE id = CAST(:id AS uuid)")
                    .param("s", enJson).param("id", fila[0]).update();
            return barrer();
        });
        assertThat(nuevos(enOutbox, antes)).contains(new Hallazgo("public.event_publication.serialized_event", enJson));
        // ronda 2 (C-01): un PAN unido por un separador a una fecha-hora, como valor de un campo temporal del outbox, se detecta
        // (la máscara de la ronda 1 lo ocultaba: el último grupo del PAN hacía de año)
        String panJuntoAFechaHora = "{\"fechaHora\":\"4111 1111 1111 1111-11-27T20:11:24Z\"}";
        Set<Hallazgo> enCampoTemporal = tx.execute(estado -> {
            estado.setRollbackOnly();
            jdbc.sql("UPDATE public.event_publication SET serialized_event = :s WHERE id = CAST(:id AS uuid)")
                    .param("s", panJuntoAFechaHora).param("id", fila[0]).update();
            return barrer();
        });
        assertThat(nuevos(enCampoTemporal, antes)).contains(new Hallazgo("public.event_publication.serialized_event", panJuntoAFechaHora));
        // ronda 3 (C-10, E-5.8): por el camino real de barrer() y con el event_type de la fila, en una fila de un tipo de la lista:
        // la descripción con comilla escapada (T1) se detecta; el evento legítimo con la fecha-hora que pasa Luhn (F1) NO
        String[] filaTemporal = eventoConCampoTemporalDelOutbox();
        assertThat(CAMPOS_TEMPORALES).containsKey(filaTemporal[2]);
        String t1 = movimiento(FECHA_SIN_LUHN, "registro \"2026-11-27T20:11:42.123456780-04:00");
        Set<Hallazgo> conT1 = tx.execute(estado -> {
            estado.setRollbackOnly();
            assertThat(jdbc.sql("UPDATE public.event_publication SET serialized_event = :s WHERE id = CAST(:id AS uuid)")
                    .param("s", t1).param("id", filaTemporal[0]).update()).isEqualTo(1);
            return barrer();
        });
        assertThat(nuevos(conT1, antes)).as("T1 en el outbox (%s)", filaTemporal[2]).contains(new Hallazgo(COLUMNA_OUTBOX, t1));
        String f1 = eventoLegitimo(filaTemporal[2], FECHA_LUHN);
        assertThat(tieneFormaDePan(f1)).as("F1 crudo: sin la exclusión tipada sería un hallazgo").isTrue();
        Set<Hallazgo> conF1 = tx.execute(estado -> {
            estado.setRollbackOnly();
            assertThat(jdbc.sql("UPDATE public.event_publication SET serialized_event = :s WHERE id = CAST(:id AS uuid)")
                    .param("s", f1).param("id", filaTemporal[0]).update()).isEqualTo(1);
            return barrer();
        });
        assertThat(nuevos(conF1, antes)).as("F1 en el outbox (%s): campo temporal tipado", filaTemporal[2]).isEmpty();
        // ronda 4 (H-05): las cargas cuyos dígitos solo están en el literal de los números, por el camino real de barrer()
        for (String literal : NUMEROS_POR_SU_LITERAL) {
            Set<Hallazgo> conLiteral = tx.execute(estado -> {
                estado.setRollbackOnly();
                assertThat(jdbc.sql("UPDATE public.event_publication SET serialized_event = :s WHERE id = CAST(:id AS uuid)")
                        .param("s", literal).param("id", filaTemporal[0]).update()).isEqualTo(1);
                return barrer();
            });
            assertThat(nuevos(conLiteral, antes)).as("H-05 en el outbox (%s): %s", filaTemporal[2], literal)
                    .containsExactly(new Hallazgo(COLUMNA_OUTBOX, literal));
        }
        assertThat(eventoDelOutbox(filaTemporal[0])).as("revertido: la fila del tipo temporal").isEqualTo(filaTemporal[1]);
        // 2026-11-27-ci: "revertido" se mide contra el estado previo (por valor) y en las filas tocadas, no como "el barrido global
        // vacío": así no depende de lo que otras clases dejaron antes en la BD compartida
        assertThat(eventoDelOutbox(fila[0])).as("revertido: el outbox").isEqualTo(fila[1]);
        assertThat(jdbc.sql("SELECT COALESCE(alias_usuario, '') FROM pagos.tarjeta_credito WHERE id_tarjeta = :t").param("t", idTarjeta)
                .query(String.class).single()).as("revertido: el alias").doesNotContain("4111");
        assertThat(nuevos(barrer(), antes)).as("revertido: ningún hallazgo nuevo").isEmpty();
    }

    /**
     * E-17 (C-20, U-30): si el suiche devuelve una referencia con forma de PAN, el pago sigue su flujo normal, pero a los dos ledgers
     * inmutables ({@code historial_estado_pago} y {@code auditoria.evento}) llega el marcador. {@code pago_tdc.referencia_suiche}
     * (mutable) conserva la referencia real a propósito: la usan la consulta por timeout y la conciliación (residual documentado).
     */
    @Test
    void unaReferenciaDelSuicheConFormaDePanNoLlegaAlHistorialNiALaAuditoria() {
        String refPan = "4111 1111 1111 1111";
        Set<Hallazgo> antes = barrer();   // 2026-11-27-ci: lo que ESTA prueba agrega se mide contra el estado previo, por valor
        UsuarioPrueba u = usuarioConBancos();
        long idTarjeta = ((Number) u.api().get("/api/v1/tarjetas").lista().getFirst().get("idTarjeta")).longValue();
        u.api().post("/api/v1/tarjetas/" + idTarjeta + "/beneficiario", null);
        long idCuenta = ((Number) u.api().get("/api/v1/pagos-tdc/cuentas-origen").lista().getFirst().get("idCuenta")).longValue();
        u.api().conStepUp(stepUp(u, true));
        Long idPago = null;
        String clave = UUID.randomUUID().toString();
        try {
            suiche.refSuicheForzada = refPan;
            try {
                var pago = u.api().conCabecera("Idempotency-Key", clave).post("/api/v1/pagos-tdc", Map.of("idTarjeta", idTarjeta,
                        "idCuentaOrigen", idCuenta, "montoCts", 1_234_000, "beneficiarioConfirmado", true));
                assertThat(pago.status()).as("pago: %s", pago.cuerpo()).isEqualTo(201);
                idPago = pago.largo("idPago");   // ronda 2: asignado antes de cualquier otra aserción, para que el finally limpie
                assertThat(pago.texto("estado")).as("el flujo no cambia").isEqualTo("CAPTURADO");
            } finally {
                suiche.refSuicheForzada = null;
            }
            List<String> historial = jdbc.sql("SELECT COALESCE(referencia_suiche, '') FROM pagos.historial_estado_pago WHERE id_pago = :p")
                    .param("p", idPago).query(String.class).list();
            assertThat(historial).isNotEmpty().allSatisfy(r -> assertThat(digitos(r)).doesNotContain(EmisorFalso.PAN_TRAMPA))
                    .contains(ve.impulsatech.ahorramas.pagos.dominio.TextoNoConfiable.MARCADOR_PAN);
            List<String> auditoria = jdbc.sql("SELECT detalle::text FROM auditoria.evento WHERE entidad = 'PAGO_TDC' AND id_entidad = :p")
                    .param("p", String.valueOf(idPago)).query(String.class).list();
            assertThat(auditoria).isNotEmpty().allSatisfy(d -> assertThat(digitos(d)).doesNotContain(EmisorFalso.PAN_TRAMPA))
                    .anySatisfy(d -> assertThat(d).contains(ve.impulsatech.ahorramas.pagos.dominio.TextoNoConfiable.MARCADOR_PAN));
            Set<Hallazgo> agregados = nuevos(barrer(), antes);
            List<String> conPan = columnas(agregados);
            assertThat(conPan).as("los ledgers inmutables y el outbox, sin el PAN")
                    .doesNotContain("pagos.historial_estado_pago.referencia_suiche", "auditoria.evento.detalle", "public.event_publication.serialized_event");
            // residual documentado: la fila mutable del pago conserva la referencia real; se limpia (finally) para no contaminar otros barridos
            assertThat(jdbc.sql("SELECT referencia_suiche FROM pagos.pago_tdc WHERE id_pago = :p").param("p", idPago).query(String.class).single())
                    .isEqualTo(refPan);
            assertThat(agregados).as("solo la fila mutable del pago lleva la referencia").containsOnly(new Hallazgo("pagos.pago_tdc.referencia_suiche", refPan));
        } finally {
            // ronda 2 (C-03): la limpieza corre aunque falle una aserción anterior (en b36bd99 una falla dejó el PAN en pago_tdc y
            // contaminó los barridos globales siguientes)
            if (idPago != null) {
                jdbc.sql("UPDATE pagos.pago_tdc SET referencia_suiche = 'S7B-LIMPIADA' WHERE id_pago = :p").param("p", idPago).update();
            }
            // ronda 3 (C-11): también por valor, aunque el POST no haya devuelto 201 (ese valor solo lo escribe esta prueba)
            jdbc.sql("UPDATE pagos.pago_tdc SET referencia_suiche = 'S7B-LIMPIADA' WHERE referencia_suiche = :r").param("r", refPan).update();
            suiche.ops.computeIfPresent(clave, (k, op) -> new ve.impulsatech.ahorramas.soporte.SistemasExternosFalsos.SuicheFalso.Op(op.referencia(),
                    op.monto(), op.estado(), "S7B-LIMPIADA", op.codAut(), op.fecha()));   // y el archivo de liquidación del día (OE4) tampoco lo lleva
        }
        assertThat(nuevos(barrer(), antes)).as("limpio: esta prueba no deja nada con forma de PAN").isEmpty();
    }

    private String titular(long idTarjeta) {
        return jdbc.sql("SELECT titular_confirmado FROM pagos.tarjeta_credito WHERE id_tarjeta = :t").param("t", idTarjeta).query(String.class).single();
    }

    private long contarAuditoria(String accion, long idTarjeta) {
        return jdbc.sql("SELECT COUNT(*) FROM auditoria.evento WHERE accion = :a AND id_entidad = :t").param("a", accion)
                .param("t", String.valueOf(idTarjeta)).query(Long.class).single();
    }
}
