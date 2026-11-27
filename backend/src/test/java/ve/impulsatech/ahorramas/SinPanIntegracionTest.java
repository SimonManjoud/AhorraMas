package ve.impulsatech.ahorramas;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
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
import org.springframework.transaction.support.TransactionTemplate;
import ve.impulsatech.ahorramas.pagos.aplicacion.puerto.salida.PuertosPagos.ArchivoLiquidacion;
import ve.impulsatech.ahorramas.pagos.aplicacion.puerto.salida.PuertosPagos.Beneficiario;
import ve.impulsatech.ahorramas.pagos.aplicacion.puerto.salida.PuertosPagos.EstadoCuentaExterno;
import ve.impulsatech.ahorramas.pagos.aplicacion.puerto.salida.PuertosPagos.RegistroArchivo;
import ve.impulsatech.ahorramas.pagos.aplicacion.puerto.salida.PuertosPagos.TarjetaExterna;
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

    /** Recorre todas las columnas de texto/JSON del núcleo y de public.event_publication; devuelve "esquema.tabla.columna" con PAN. */
    private List<String> barrerContenido() {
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
        List<String> conPan = new ArrayList<>();
        for (String[] c : columnas) {
            String nombre = c[0] + "." + c[1] + "." + c[2];
            if (EXCLUSIONES_BARRIDO.containsKey(nombre)) {
                continue;
            }
            // identificadores tomados del catálogo y citados (prueba, no código de producción)
            String sql = "SELECT \"" + c[2] + "\"::text FROM \"" + c[0] + "\".\"" + c[1] + "\" WHERE \"" + c[2] + "\" IS NOT NULL";
            if (jdbc.sql(sql).query(String.class).list().stream().anyMatch(SinPanIntegracionTest::tieneFormaDePan)) {
                conPan.add(nombre);
            }
        }
        return conPan;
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
        assertThat(barrerContenido()).as("columnas con un valor con forma de PAN").isEmpty();
        // y el recorrido sí pasó por la guarda (el estímulo existió)
        assertThat(jdbc.sql("SELECT COUNT(*) FROM auditoria.evento WHERE accion = 'TARJETA_EMISOR_DESCARTADA'").query(Long.class).single())
                .isPositive();
    }

    /** (M3, autoprueba permanente del barrido) Un PAN en una columna de nombre inocuo SÍ se detecta; la transacción se revierte. */
    @Test
    void elBarridoDetectaUnPanEnUnaColumnaInocua() {
        UsuarioPrueba u = usuarioConBancos();
        long idTarjeta = ((Number) u.api().get("/api/v1/tarjetas").lista().getFirst().get("idTarjeta")).longValue();
        List<String> hallazgos = tx.execute(estado -> {
            estado.setRollbackOnly();
            jdbc.sql("UPDATE pagos.tarjeta_credito SET alias_usuario = :a WHERE id_tarjeta = :t").param("a", "Mi visa 4111-1111-1111-1111")
                    .param("t", idTarjeta).update();
            return barrerContenido();
        });
        assertThat(hallazgos).contains("pagos.tarjeta_credito.alias_usuario");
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
        List<String> hallazgos = tx.execute(estado -> {
            estado.setRollbackOnly();
            int n = jdbc.sql("""
                    UPDATE public.event_publication SET serialized_event = :s
                     WHERE id = (SELECT id FROM public.event_publication ORDER BY publication_date DESC LIMIT 1)
                    """).param("s", "{\"nota\":\"tarjeta 3782 822463 10005\"}").update();
            assertThat(n).isEqualTo(1);
            return barrerContenido();
        });
        assertThat(hallazgos).contains("public.event_publication.serialized_event");
        assertThat(barrerContenido()).as("revertido").doesNotContain("public.event_publication.serialized_event");
    }

    /** (C-13) control positivo revertido con los formatos nuevos en una columna de nombre inocuo. */
    @Test
    void elBarridoDetectaLosFormatosNuevosEnUnaColumnaInocua() {
        UsuarioPrueba u = usuarioConBancos();
        long idTarjeta = ((Number) u.api().get("/api/v1/tarjetas").lista().getFirst().get("idTarjeta")).longValue();
        for (String f : FORMATOS_NUEVOS) {
            List<String> hallazgos = tx.execute(estado -> {
                estado.setRollbackOnly();
                jdbc.sql("UPDATE pagos.tarjeta_credito SET alias_usuario = :a WHERE id_tarjeta = :t").param("a", "Mi " + f).param("t", idTarjeta).update();
                return barrerContenido();
            });
            assertThat(hallazgos).as(f).contains("pagos.tarjeta_credito.alias_usuario");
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
        assertThat(barrerContenido()).as("columnas con un valor con forma de PAN").isEmpty();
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
        assertThat(barrerContenido()).as("columnas con un valor con forma de PAN").isEmpty();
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

    /** Control positivo revertido con texto MIXTO (PAN + otro grupo de dígitos) en una columna inocua y en el JSON del outbox. */
    @Test
    void elBarridoDetectaUnPanJuntoAOtroGrupoEnUnaColumnaInocuaYEnElOutbox() {
        UsuarioPrueba u = usuarioConBancos();
        long idTarjeta = ((Number) u.api().get("/api/v1/tarjetas").lista().getFirst().get("idTarjeta")).longValue();
        String mixto = "Mi visa 4111 1111 1111 1111 12/29";
        List<String> enAlias = tx.execute(estado -> {
            estado.setRollbackOnly();
            jdbc.sql("UPDATE pagos.tarjeta_credito SET alias_usuario = :a WHERE id_tarjeta = :t").param("a", mixto).param("t", idTarjeta).update();
            return barrerContenido();
        });
        assertThat(enAlias).contains("pagos.tarjeta_credito.alias_usuario");
        List<String> enOutbox = tx.execute(estado -> {
            estado.setRollbackOnly();
            jdbc.sql("""
                    UPDATE public.event_publication SET serialized_event = :s
                     WHERE id = (SELECT id FROM public.event_publication ORDER BY publication_date DESC LIMIT 1)
                    """).param("s", "{\"nota\":\"" + mixto + "\"}").update();
            return barrerContenido();
        });
        assertThat(enOutbox).contains("public.event_publication.serialized_event");
        assertThat(barrerContenido()).as("revertido").isEmpty();
    }

    /**
     * E-17 (C-20, U-30): si el suiche devuelve una referencia con forma de PAN, el pago sigue su flujo normal, pero a los dos ledgers
     * inmutables ({@code historial_estado_pago} y {@code auditoria.evento}) llega el marcador. {@code pago_tdc.referencia_suiche}
     * (mutable) conserva la referencia real a propósito: la usan la consulta por timeout y la conciliación (residual documentado).
     */
    @Test
    void unaReferenciaDelSuicheConFormaDePanNoLlegaAlHistorialNiALaAuditoria() {
        String refPan = "4111 1111 1111 1111";
        UsuarioPrueba u = usuarioConBancos();
        long idTarjeta = ((Number) u.api().get("/api/v1/tarjetas").lista().getFirst().get("idTarjeta")).longValue();
        u.api().post("/api/v1/tarjetas/" + idTarjeta + "/beneficiario", null);
        long idCuenta = ((Number) u.api().get("/api/v1/pagos-tdc/cuentas-origen").lista().getFirst().get("idCuenta")).longValue();
        u.api().conStepUp(stepUp(u, true));
        long idPago;
        String clave = UUID.randomUUID().toString();
        suiche.refSuicheForzada = refPan;
        try {
            var pago = u.api().conCabecera("Idempotency-Key", clave).post("/api/v1/pagos-tdc", Map.of("idTarjeta", idTarjeta,
                    "idCuentaOrigen", idCuenta, "montoCts", 1_234_000, "beneficiarioConfirmado", true));
            assertThat(pago.status()).as("pago: %s", pago.cuerpo()).isEqualTo(201);
            assertThat(pago.texto("estado")).as("el flujo no cambia").isEqualTo("CAPTURADO");
            idPago = pago.largo("idPago");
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
        List<String> conPan = barrerContenido();
        assertThat(conPan).as("los ledgers inmutables y el outbox, sin el PAN")
                .doesNotContain("pagos.historial_estado_pago.referencia_suiche", "auditoria.evento.detalle", "public.event_publication.serialized_event");
        // residual documentado: la fila mutable del pago conserva la referencia real; se limpia para no contaminar otros barridos
        assertThat(jdbc.sql("SELECT referencia_suiche FROM pagos.pago_tdc WHERE id_pago = :p").param("p", idPago).query(String.class).single())
                .isEqualTo(refPan);
        assertThat(conPan).containsOnly("pagos.pago_tdc.referencia_suiche");
        jdbc.sql("UPDATE pagos.pago_tdc SET referencia_suiche = 'S7B-LIMPIADA' WHERE id_pago = :p").param("p", idPago).update();
        suiche.ops.computeIfPresent(clave, (k, op) -> new ve.impulsatech.ahorramas.soporte.SistemasExternosFalsos.SuicheFalso.Op(op.referencia(),
                op.monto(), op.estado(), "S7B-LIMPIADA", op.codAut(), op.fecha()));   // y el archivo de liquidación del día (OE4) tampoco lo lleva
        assertThat(barrerContenido()).isEmpty();
    }

    private String titular(long idTarjeta) {
        return jdbc.sql("SELECT titular_confirmado FROM pagos.tarjeta_credito WHERE id_tarjeta = :t").param("t", idTarjeta).query(String.class).single();
    }

    private long contarAuditoria(String accion, long idTarjeta) {
        return jdbc.sql("SELECT COUNT(*) FROM auditoria.evento WHERE accion = :a AND id_entidad = :t").param("a", accion)
                .param("t", String.valueOf(idTarjeta)).query(Long.class).single();
    }
}
