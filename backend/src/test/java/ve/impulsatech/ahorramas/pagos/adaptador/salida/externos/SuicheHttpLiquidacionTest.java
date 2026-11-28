package ve.impulsatech.ahorramas.pagos.adaptador.salida.externos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;
import ve.impulsatech.ahorramas.compartido.dominio.ErrorNegocio;
import ve.impulsatech.ahorramas.pagos.aplicacion.puerto.salida.PuertosPagos.ArchivoLiquidacion;

/**
 * R-19 / U-14 · Fase E de conciliación (E-1 y E-3): el adaptador real del suiche calcula el SHA-256 de {@code registros}
 * (JSON compacto, llaves en orden alfabético) SIN interpretar el contenido; si no coincide, devuelve solo la cabecera
 * ({@code registros} vacío) para que el núcleo lo ponga en cuarentena, esté bien formado o no. Con hash válido y forma
 * inválida, o con un cuerpo que no se puede leer, responde {@code SERVICIO_EXTERNO}.
 *
 * <p>El hash esperado se calcula aquí con una canonicalización propia (cadenas escritas a mano con las llaves ordenadas), no con
 * {@code ServicioCifrado}; el cuerpo HTTP lleva las llaves desordenadas y con espacios, así que la prueba solo pasa si el
 * adaptador canonicaliza de verdad.
 */
class SuicheHttpLiquidacionTest {

    static final LocalDate DIA = LocalDate.of(2025, 6, 10);
    static final String BASE = "http://suiche.prueba";

    /** Forma canónica (llaves en orden alfabético, sin espacios) de los dos registros del archivo. */
    static final String CANON_1 = "{\"estado\":\"capturado\",\"fechaHoraOperacion\":\"2025-06-10T10:00:00-04:00\",\"linea\":1,"
            + "\"montoCts\":123400,\"referencia\":\"3f2a9c1e-7b4d-4e8a-9c6f-0d1e2f3a4b5c\",\"referenciaSuiche\":\"S7B-1\"}";
    static final String CANON_2 = "{\"estado\":\"capturado\",\"fechaHoraOperacion\":\"2025-06-10T11:30:00-04:00\",\"linea\":2,"
            + "\"montoCts\":200000,\"referencia\":\"a1b2c3d4-e5f6-4a7b-8c9d-0e1f2a3b4c5d\",\"referenciaSuiche\":\"S7B-2\"}";
    static final String HASH_ORIGINAL = sha256("[" + CANON_1 + "," + CANON_2 + "]");

    /** Los mismos registros como los mandaría el suiche: otro orden de llaves y espacios. */
    static String reg1(String montoCts, String fecha, boolean conLinea) {
        return "{ " + (conLinea ? "\"linea\": 1, " : "") + "\"referencia\": \"3f2a9c1e-7b4d-4e8a-9c6f-0d1e2f3a4b5c\", \"referenciaSuiche\": \"S7B-1\", \"montoCts\": " + montoCts
                + ", \"estado\": \"capturado\", \"fechaHoraOperacion\": \"" + fecha + "\" }";
    }

    static final String REG_2 = "{ \"montoCts\": 200000, \"linea\": 2, \"referenciaSuiche\": \"S7B-2\", \"referencia\": \"a1b2c3d4-e5f6-4a7b-8c9d-0e1f2a3b4c5d\","
            + " \"fechaHoraOperacion\": \"2025-06-10T11:30:00-04:00\", \"estado\": \"capturado\" }";

    static String cuerpo(String hash, String registrosJson) {
        return "{ \"fechaLiquidacion\": \"2025-06-10\", \"nombreArchivo\": \"LIQ_S7B_20250610.json\", \"hashArchivo\": \"" + hash + "\","
                + " \"totalRegistros\": 2, \"montoTotalCts\": 323400, \"registros\": " + registrosJson + " }";
    }

    static String sha256(String s) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Un adaptador real contra un suiche HTTP simulado que entrega exactamente {@code cuerpo}. */
    static ArchivoLiquidacion descargar(String cuerpo) {
        RestClient.Builder builder = RestClient.builder().baseUrl(BASE);
        MockRestServiceServer servidor = MockRestServiceServer.bindTo(builder).build();
        servidor.expect(requestTo(BASE + "/suiche/liquidaciones/" + DIA)).andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess(cuerpo, MediaType.APPLICATION_JSON));
        SuicheHttp suiche = new SuicheHttp(builder.build(), JsonMapper.builder().build());
        ArchivoLiquidacion a = suiche.liquidacion(DIA);
        servidor.verify();
        return a;
    }

    static void sinHashValidoNiRegistros(ArchivoLiquidacion a) {
        assertThat(a.hashValido()).isFalse();
        assertThat(a.registros()).as("el contenido no confiable no se interpreta").isEmpty();
        // la cabecera llega igual para registrar la cuarentena
        assertThat(a.fechaLiquidacion()).isEqualTo(DIA);
        assertThat(a.nombreArchivo()).isEqualTo("LIQ_S7B_20250610.json");
        assertThat(a.totalRegistros()).isEqualTo(2);
    }

    static ErrorNegocio errorDe(String cuerpo) {
        ErrorNegocio e = catchThrowableOfType(ErrorNegocio.class, () -> descargar(cuerpo));
        assertThat(e).as("debe lanzar ErrorNegocio").isNotNull();
        return e;
    }

    // ---------------------------------------------------------------- E-3 · cálculo real del hash

    @Test
    void caso1_hashCorrectoSobreLaFormaCanonicaDaValidoYConvierteLosRegistros() {
        ArchivoLiquidacion a = descargar(cuerpo(HASH_ORIGINAL, "[" + reg1("123400", "2025-06-10T10:00:00-04:00", true) + ", " + REG_2 + "]"));
        assertThat(a.hashValido()).isTrue();
        assertThat(a.registros()).hasSize(2);
        var r1 = a.registros().getFirst();
        assertThat(r1.linea()).isEqualTo(1);
        assertThat(r1.referencia()).isEqualTo("3f2a9c1e-7b4d-4e8a-9c6f-0d1e2f3a4b5c");
        assertThat(r1.referenciaSuiche()).isEqualTo("S7B-1");
        assertThat(r1.montoCts()).isEqualTo(123_400);
        assertThat(r1.estado()).isEqualTo("capturado");
        assertThat(r1.fechaHoraOperacion()).isEqualTo(OffsetDateTime.parse("2025-06-10T10:00:00-04:00"));
        assertThat(a.registros().get(1).montoCts()).isEqualTo(200_000);
    }

    @Test
    void caso2_montoAlteradoSinRecalcularElHashDaInvalido() {
        sinHashValidoNiRegistros(descargar(cuerpo(HASH_ORIGINAL, "[" + reg1("123500", "2025-06-10T10:00:00-04:00", true) + ", " + REG_2 + "]")));
    }

    @Test
    void caso3_elHashEnMayusculasSigueSiendoValido() {
        ArchivoLiquidacion a = descargar(cuerpo(HASH_ORIGINAL.toUpperCase(Locale.ROOT),
                "[" + reg1("123400", "2025-06-10T10:00:00-04:00", true) + ", " + REG_2 + "]"));
        assertThat(a.hashValido()).isTrue();
        assertThat(a.registros()).hasSize(2);
    }

    // ---------------------------------------------------------------- E-1 · hash inválido ⇒ no se interpreta, no lanza

    @Test
    void caso4_registroSinLineaConHashSinRecalcularNoLanzaYQuedaInvalido() {
        String c = cuerpo(HASH_ORIGINAL, "[" + reg1("123400", "2025-06-10T10:00:00-04:00", false) + ", " + REG_2 + "]");
        assertThatCode(() -> descargar(c)).doesNotThrowAnyException();
        sinHashValidoNiRegistros(descargar(c));
    }

    @Test
    void caso5_fechaIlegibleConHashSinRecalcularNoLanzaYQuedaInvalido() {
        String c = cuerpo(HASH_ORIGINAL, "[" + reg1("123400", "ayer a las diez", true) + ", " + REG_2 + "]");
        assertThatCode(() -> descargar(c)).doesNotThrowAnyException();
        sinHashValidoNiRegistros(descargar(c));
    }

    @Test
    void caso6_elementoNullEnRegistrosNoProvocaNpeYQuedaInvalido() {
        String c = cuerpo(HASH_ORIGINAL, "[" + reg1("123400", "2025-06-10T10:00:00-04:00", true) + ", null]");
        assertThatCode(() -> descargar(c)).doesNotThrowAnyException();
        sinHashValidoNiRegistros(descargar(c));
    }

    // ---------------------------------------------------------------- E-1 · hash válido con forma inválida, o cuerpo ilegible ⇒ 502

    @Test
    void caso7_hashValidoSobreUnRegistroSinLineaEsFalloDelSuicheNoCuarentena() {
        String canonSinLinea = "{\"estado\":\"capturado\",\"fechaHoraOperacion\":\"2025-06-10T10:00:00-04:00\","
                + "\"montoCts\":123400,\"referencia\":\"3f2a9c1e-7b4d-4e8a-9c6f-0d1e2f3a4b5c\",\"referenciaSuiche\":\"S7B-1\"}";
        String hash = sha256("[" + canonSinLinea + "," + CANON_2 + "]");
        ErrorNegocio e = errorDe(cuerpo(hash, "[" + reg1("123400", "2025-06-10T10:00:00-04:00", false) + ", " + REG_2 + "]"));
        assertThat(e.tipo()).isEqualTo(ErrorNegocio.Tipo.SERVICIO_EXTERNO);
        assertThat(e.getMessage()).isEqualTo(SuicheHttp.FORMATO_INVALIDO);
    }

    @Test
    void caso8_cuerpoNoDeserializableEsServicioExternoNoErrorInterno() {
        ErrorNegocio e = errorDe(cuerpo(HASH_ORIGINAL, "[\"x\"]"));
        assertThat(e.tipo()).isEqualTo(ErrorNegocio.Tipo.SERVICIO_EXTERNO);
        assertThat(e.getMessage()).isEqualTo(SuicheHttp.FORMATO_INVALIDO);
    }

    // ---------------------------------------------------------------- E-5 (U-21, R2-01) · hash válido con un campo fuera de dominio ⇒ 502

    /** Un registro canónico con los campos dados (valores JSON ya escritos), en orden alfabético y compacto. */
    static String canon(String estado, String fecha, String linea, String monto, String referencia, String refSuiche) {
        return "{\"estado\":" + estado + ",\"fechaHoraOperacion\":" + fecha + ",\"linea\":" + linea + ",\"montoCts\":" + monto
                + ",\"referencia\":" + referencia + ",\"referenciaSuiche\":" + refSuiche + "}";
    }

    static final String FECHA = "\"2025-06-10T10:00:00-04:00\"";

    /** El archivo con el registro 1 alterado y el hash RECALCULADO sobre esa forma (el suiche "firma" su propio error). */
    static ErrorNegocio conHashValidoSobre(String registro1) {
        String arreglo = "[" + registro1 + "," + CANON_2 + "]";
        assertThat(sha256(arreglo)).as("el hash del caso es válido por construcción").isNotEqualTo(HASH_ORIGINAL);
        return errorDe(cuerpo(sha256(arreglo), arreglo));
    }

    static void esFormatoInvalido(ErrorNegocio e) {
        assertThat(e.tipo()).isEqualTo(ErrorNegocio.Tipo.SERVICIO_EXTERNO);
        assertThat(e.getMessage()).isEqualTo(SuicheHttp.FORMATO_INVALIDO);
    }

    @Test
    void caso9_montoFraccionarioNoSeTruncaSeRechaza() {
        esFormatoInvalido(conHashValidoSobre(canon("\"capturado\"", FECHA, "1", "123400.7", "\"3f2a9c1e-7b4d-4e8a-9c6f-0d1e2f3a4b5c\"", "\"S7B-1\"")));
        esFormatoInvalido(conHashValidoSobre(canon("\"capturado\"", FECHA, "1", "123400.0", "\"3f2a9c1e-7b4d-4e8a-9c6f-0d1e2f3a4b5c\"", "\"S7B-1\"")));
    }

    @Test
    void caso10_montoQueDesbordaUnLongSeRechaza() {
        esFormatoInvalido(conHashValidoSobre(canon("\"capturado\"", FECHA, "1", "9223372036854775808", "\"3f2a9c1e-7b4d-4e8a-9c6f-0d1e2f3a4b5c\"", "\"S7B-1\"")));
        esFormatoInvalido(conHashValidoSobre(canon("\"capturado\"", FECHA, "1", "18446744073709675016", "\"3f2a9c1e-7b4d-4e8a-9c6f-0d1e2f3a4b5c\"", "\"S7B-1\"")));
    }

    @Test
    void caso11_estadoFueraDeDominioSeRechaza() {
        esFormatoInvalido(conHashValidoSobre(canon("\"pendiente\"", FECHA, "1", "123400", "\"3f2a9c1e-7b4d-4e8a-9c6f-0d1e2f3a4b5c\"", "\"S7B-1\"")));
    }

    @Test
    void caso12_referenciaSuicheMasLargaQueElEsquemaOAusenteSeRechaza() {
        esFormatoInvalido(conHashValidoSobre(canon("\"capturado\"", FECHA, "1", "123400", "\"3f2a9c1e-7b4d-4e8a-9c6f-0d1e2f3a4b5c\"", "\"" + "S".repeat(41) + "\"")));
        esFormatoInvalido(conHashValidoSobre(canon("\"capturado\"", FECHA, "1", "123400", "\"3f2a9c1e-7b4d-4e8a-9c6f-0d1e2f3a4b5c\"", "null")));
        esFormatoInvalido(conHashValidoSobre(canon("\"capturado\"", FECHA, "1", "123400", "\"" + "R".repeat(65) + "\"", "\"S7B-1\"")));
    }

    @Test
    void caso13_lineaFraccionariaCeroORepetidaSeRechaza() {
        esFormatoInvalido(conHashValidoSobre(canon("\"capturado\"", FECHA, "1.9", "123400", "\"3f2a9c1e-7b4d-4e8a-9c6f-0d1e2f3a4b5c\"", "\"S7B-1\"")));
        esFormatoInvalido(conHashValidoSobre(canon("\"capturado\"", FECHA, "0", "123400", "\"3f2a9c1e-7b4d-4e8a-9c6f-0d1e2f3a4b5c\"", "\"S7B-1\"")));
        esFormatoInvalido(conHashValidoSobre(canon("\"capturado\"", FECHA, "2", "123400", "\"3f2a9c1e-7b4d-4e8a-9c6f-0d1e2f3a4b5c\"", "\"S7B-1\"")));   // repite la línea 2
    }

    @Test
    void caso14_montoNoPositivoOComoTextoSeRechaza() {
        esFormatoInvalido(conHashValidoSobre(canon("\"capturado\"", FECHA, "1", "0", "\"3f2a9c1e-7b4d-4e8a-9c6f-0d1e2f3a4b5c\"", "\"S7B-1\"")));
        esFormatoInvalido(conHashValidoSobre(canon("\"capturado\"", FECHA, "1", "-123400", "\"3f2a9c1e-7b4d-4e8a-9c6f-0d1e2f3a4b5c\"", "\"S7B-1\"")));
        esFormatoInvalido(conHashValidoSobre(canon("\"capturado\"", FECHA, "1", "\"123400\"", "\"3f2a9c1e-7b4d-4e8a-9c6f-0d1e2f3a4b5c\"", "\"S7B-1\"")));
    }

    // ---------------------------------------------------------------- Ronda 4 · E-6 (C-09): sin arreglo no hay "día vacío"

    static final String HASH_VACIO = sha256("[]");

    /**
     * Cuerpo con cabecera libre. {@code registros == null} omite el campo; los demás valores van ya escritos como JSON
     * ({@code "null"}, {@code "2.5"}, {@code "\"x\""}…) o {@code null} para omitirlos.
     */
    static String cuerpoLibre(String fecha, String nombre, String hash, String total, String monto, String registros) {
        StringBuilder sb = new StringBuilder("{ \"hashArchivo\": \"").append(hash).append('"');
        if (fecha != null) {
            sb.append(", \"fechaLiquidacion\": ").append(fecha);
        }
        if (nombre != null) {
            sb.append(", \"nombreArchivo\": ").append(nombre);
        }
        if (total != null) {
            sb.append(", \"totalRegistros\": ").append(total);
        }
        if (monto != null) {
            sb.append(", \"montoTotalCts\": ").append(monto);
        }
        if (registros != null) {
            sb.append(", \"registros\": ").append(registros);
        }
        return sb.append(" }").toString();
    }

    static final String FECHA_DIA = "\"2025-06-10\"";
    static final String NOMBRE = "\"LIQ_S7B_20250610.json\"";
    static final String DOS_REGISTROS = "[" + reg1("123400", "2025-06-10T10:00:00-04:00", true) + ", " + REG_2 + "]";

    @Test
    void caso16_campoRegistrosAusenteONullConElHashDeVacioEs502NoUnDiaSinOperaciones() {
        esFormatoInvalido(errorDe(cuerpoLibre(FECHA_DIA, NOMBRE, HASH_VACIO, "0", "0", null)));     // campo ausente
        esFormatoInvalido(errorDe(cuerpoLibre(FECHA_DIA, NOMBRE, HASH_VACIO, "0", "0", "null")));   // null explícito
        // tampoco con un hash cualquiera: la ausencia estructural es un cuerpo malformado (502), no contenido que poner en cuarentena
        esFormatoInvalido(errorDe(cuerpoLibre(FECHA_DIA, NOMBRE, HASH_ORIGINAL, "2", "323400", null)));
    }

    @Test
    void caso17_elArregloVacioExplicitoConSuHashSigueSiendoUnArchivoValido() {
        ArchivoLiquidacion a = descargar(cuerpoLibre(FECHA_DIA, NOMBRE, HASH_VACIO, "0", "0", "[ ]"));
        assertThat(a.hashValido()).isTrue();
        assertThat(a.registros()).isEmpty();
        assertThat(a.totalRegistros()).isZero();
        assertThat(a.montoTotalCts()).isZero();
        // y [null] con el hash de [] sigue yendo a cuarentena (no se interpreta)
        sinHashValidoNiRegistros(descargar(cuerpo(HASH_VACIO, "[null]")));
    }

    // ---------------------------------------------------------------- Ronda 4 · E-8 (C-11): cabecera estricta con hash válido

    /** El archivo íntegro de dos registros (hash correcto) con la cabecera dada. */
    static ErrorNegocio cabeceraInvalida(String fecha, String nombre, String total, String monto) {
        return errorDe(cuerpoLibre(fecha, nombre, HASH_ORIGINAL, total, monto, DOS_REGISTROS));
    }

    @Test
    void caso18_totalesDeCabeceraNoEnterosOFueraDeRangoSeRechazanSinTruncar() {
        esFormatoInvalido(cabeceraInvalida(FECHA_DIA, NOMBRE, "2", "323400.9"));             // decimal (antes: 323400)
        esFormatoInvalido(cabeceraInvalida(FECHA_DIA, NOMBRE, "2", "323400.0"));             // decimal "entero": tampoco
        esFormatoInvalido(cabeceraInvalida(FECHA_DIA, NOMBRE, "2", "\"323400\""));           // texto
        esFormatoInvalido(cabeceraInvalida(FECHA_DIA, NOMBRE, "2", "9223372036854775808"));  // desborda long
        esFormatoInvalido(cabeceraInvalida(FECHA_DIA, NOMBRE, "2", "null"));
        esFormatoInvalido(cabeceraInvalida(FECHA_DIA, NOMBRE, "2", null));                   // ausente
        esFormatoInvalido(cabeceraInvalida(FECHA_DIA, NOMBRE, "2.9", "323400"));
        esFormatoInvalido(cabeceraInvalida(FECHA_DIA, NOMBRE, "\"2\"", "323400"));
        esFormatoInvalido(cabeceraInvalida(FECHA_DIA, NOMBRE, "4294967298", "323400"));      // desborda int (2^32 + 2)
        esFormatoInvalido(cabeceraInvalida(FECHA_DIA, NOMBRE, null, "323400"));
    }

    @Test
    void caso19_fechaONombreAusentesONombreFueraDeLargoSeRechazan() {
        esFormatoInvalido(cabeceraInvalida("null", NOMBRE, "2", "323400"));
        esFormatoInvalido(cabeceraInvalida(null, NOMBRE, "2", "323400"));
        esFormatoInvalido(cabeceraInvalida(FECHA_DIA, "null", "2", "323400"));
        esFormatoInvalido(cabeceraInvalida(FECHA_DIA, null, "2", "323400"));
        esFormatoInvalido(cabeceraInvalida(FECHA_DIA, "\"\"", "2", "323400"));
        esFormatoInvalido(cabeceraInvalida(FECHA_DIA, "\"" + "N".repeat(121) + "\"", "2", "323400"));
        // control: 120 caracteres caben en la columna
        ArchivoLiquidacion a = descargar(cuerpoLibre(FECHA_DIA, "\"" + "N".repeat(120) + "\"", HASH_ORIGINAL, "2", "323400", DOS_REGISTROS));
        assertThat(a.hashValido()).isTrue();
        assertThat(a.nombreArchivo()).hasSize(120);
    }

    @Test
    void caso20_conteoOSumaDeCabeceraIncoherentesConLosRegistrosSeRechazan() {
        esFormatoInvalido(cabeceraInvalida(FECHA_DIA, NOMBRE, "3", "323400"));
        esFormatoInvalido(cabeceraInvalida(FECHA_DIA, NOMBRE, "1", "323400"));
        esFormatoInvalido(cabeceraInvalida(FECHA_DIA, NOMBRE, "2", "323401"));
        esFormatoInvalido(cabeceraInvalida(FECHA_DIA, NOMBRE, "2", "323399"));
        // control: cabecera coherente (como la emite el simulador) ⇒ válido con los totales exactos
        ArchivoLiquidacion a = descargar(cuerpoLibre(FECHA_DIA, NOMBRE, HASH_ORIGINAL, "2", "323400", DOS_REGISTROS));
        assertThat(a.hashValido()).isTrue();
        assertThat(a.totalRegistros()).isEqualTo(2);
        assertThat(a.montoTotalCts()).isEqualTo(323_400);
        assertThat(a.fechaLiquidacion()).isEqualTo(DIA);
    }

    @Test
    void caso21_conHashInvalidoLaCabeceraNoSeExigeYSigueLaCuarentena() {
        // cabecera incompleta o con decimales + contenido alterado ⇒ cuarentena (cambiar la cabecera no evita la alerta)
        String alterado = "[" + reg1("123500", "2025-06-10T10:00:00-04:00", true) + ", " + REG_2 + "]";
        ArchivoLiquidacion a = descargar(cuerpoLibre("\"2025-06-11\"", null, HASH_ORIGINAL, "2.9", "323400.9", alterado));
        assertThat(a.hashValido()).isFalse();
        assertThat(a.registros()).isEmpty();
        assertThat(a.fechaLiquidacion()).isEqualTo(LocalDate.of(2025, 6, 11));   // la declarada: el núcleo registra con la solicitada
        ArchivoLiquidacion b = descargar(cuerpoLibre(null, null, HASH_ORIGINAL, null, null, alterado));
        assertThat(b.hashValido()).isFalse();
        assertThat(b.totalRegistros()).isZero();
        assertThat(b.montoTotalCts()).isZero();
    }

    // ---------------------------------------------------------------- Ronda 5 · E-10 (C-11 residual): fecha y nombre con su tipo JSON

    @Test
    void caso22_conHashValidoLaFechaDebeSerTextoIsoYElNombreTexto() {
        for (String fecha : List.of("[2025,6,10]", "20250610", "\"2025-6-10\"", "\"10/06/2025\"", "\"2025-06-31\"", "{\"anio\":2025}", "true")) {
            esFormatoInvalido(errorDe(cuerpoLibre(fecha, NOMBRE, HASH_VACIO, "0", "0", "[]")));
        }
        for (String nombre : List.of("123", "12.5", "[\"LIQ.json\"]", "{\"n\":\"LIQ.json\"}", "true")) {
            esFormatoInvalido(errorDe(cuerpoLibre(FECHA_DIA, nombre, HASH_VACIO, "0", "0", "[]")));
        }
        // control: el mismo archivo con fecha yyyy-MM-dd y nombre de texto es válido
        ArchivoLiquidacion a = descargar(cuerpoLibre(FECHA_DIA, NOMBRE, HASH_VACIO, "0", "0", "[]"));
        assertThat(a.hashValido()).isTrue();
        assertThat(a.fechaLiquidacion()).isEqualTo(DIA);
        assertThat(a.nombreArchivo()).isEqualTo("LIQ_S7B_20250610.json");
    }

    @Test
    void caso23_conHashInvalidoLaFechaNoTextualSeIgnoraYElNombreSeLlevaATexto() {
        String alterado = "[" + reg1("123500", "2025-06-10T10:00:00-04:00", true) + ", " + REG_2 + "]";
        ArchivoLiquidacion a = descargar(cuerpoLibre("[2025,6,10]", "123", HASH_ORIGINAL, "2", "323400", alterado));
        assertThat(a.hashValido()).as("cuarentena, no 502").isFalse();
        assertThat(a.fechaLiquidacion()).as("la cuarentena usa la fecha solicitada").isNull();
        assertThat(a.nombreArchivo()).isEqualTo("123");
        ArchivoLiquidacion b = descargar(cuerpoLibre("\"ayer\"", "\"LIQ.json\"", HASH_ORIGINAL, "2", "323400", alterado));
        assertThat(b.hashValido()).isFalse();
        assertThat(b.fechaLiquidacion()).isNull();
    }

    // ---------------------------------------------------------------- Ronda 6 (final U-28) · E-14 y E-15

    @Test
    void caso24_laFechaDebeSerExactamenteYyyyMmDdSinSignoNiAnioExpandido() {
        for (String fecha : List.of("\"+02025-06-10\"", "\"+2025-06-10\"", "\"02025-06-10\"", "\"-2025-06-10\"", "\"2025-06-10 \"", "\"2025-06-10T00:00\"",
                "\"２０２５-06-10\"")) {
            esFormatoInvalido(errorDe(cuerpoLibre(fecha, NOMBRE, HASH_VACIO, "0", "0", "[]")));
        }
        // control canónico intacto
        assertThat(descargar(cuerpoLibre(FECHA_DIA, NOMBRE, HASH_VACIO, "0", "0", "[]")).fechaLiquidacion()).isEqualTo(DIA);
        // con hash discrepante la fecha declarada es solo evidencia: cuarentena, no 502
        String alterado = "[" + reg1("123500", "2025-06-10T10:00:00-04:00", true) + ", " + REG_2 + "]";
        assertThat(descargar(cuerpoLibre("\"+02025-06-10\"", NOMBRE, HASH_ORIGINAL, "2", "323400", alterado)).hashValido()).isFalse();
    }

    @Test
    void caso25_unaReferenciaConFormaDePanEnUnArchivoIntegroEs502() {
        esFormatoInvalido(conHashValidoSobre(canon("\"capturado\"", FECHA, "1", "123400", "\"3f2a9c1e-7b4d-4e8a-9c6f-0d1e2f3a4b5c\"", "\"4111111111111111\"")));
        // U-31: en "referencia" el PAN ya no lo detiene la heurística sino la gramática UUID (sigue siendo 502)
        esFormatoInvalido(conHashValidoSobre(canon("\"capturado\"", FECHA, "1", "123400", "\"4111 1111 1111 1111\"", "\"S7B-1\"")));
        esFormatoInvalido(conHashValidoSobre(canon("\"capturado\"", FECHA, "1", "123400", "\"3f2a9c1e-7b4d-4e8a-9c6f-0d1e2f3a4b5c\"", "\"S7B-3782-822463-10005\"")));
        // control: referencias con la forma real del simulador (S7B-AAAAMMDD-NNNNNN y la clave de idempotencia UUID) son válidas
        String real = canon("\"capturado\"", FECHA, "1", "123400", "\"" + java.util.UUID.nameUUIDFromBytes("r".getBytes(StandardCharsets.UTF_8)) + "\"",
                "\"S7B-20250610-000123\"");
        String arreglo = "[" + real + "," + CANON_2 + "]";
        ArchivoLiquidacion a = descargar(cuerpo(sha256(arreglo), arreglo));
        assertThat(a.hashValido()).isTrue();
        assertThat(a.registros().getFirst().referenciaSuiche()).isEqualTo("S7B-20250610-000123");
    }

    // ---------------------------------------------------------------- U-31 (Codex H-06, AC R6-01) · referencia = UUID canónico

    /** La clave de idempotencia del registro 1 en los casos anteriores (UUID canónico). */
    static final String REF_1 = "3f2a9c1e-7b4d-4e8a-9c6f-0d1e2f3a4b5c";
    /** UUID v4 de la evidencia de R6-01: el {@code DetectorPan} lo marca (grupos 3 a 5 solo dígitos) y antes bloqueaba el día. */
    static final String UUID_MARCADO_R6_01 = "18464838-9567-4476-8306-146552757196";

    @Test
    void caso26_unaReferenciaQueNoEsUnUuidCanonicoEnUnArchivoIntegroEs502() {
        for (String mala : List.of("R-1", "4111111111111111", "clave-123", REF_1.toUpperCase(Locale.ROOT), "{" + REF_1 + "}", "urn:uuid:" + REF_1,
                REF_1.replace("-", ""), REF_1 + "0", " " + REF_1, REF_1 + " ", "S7B-20250610-000123")) {
            esFormatoInvalido(conHashValidoSobre(canon("\"capturado\"", FECHA, "1", "123400", "\"" + mala + "\"", "\"S7B-1\"")));
        }
        // controles: la misma forma con la referencia canónica es válida, y una referencia ausente (null) sigue valiendo (caso 15)
        assertThat(descargar(cuerpo(HASH_ORIGINAL, DOS_REGISTROS)).registros().getFirst().referencia()).isEqualTo(REF_1);
    }

    @Test
    void caso27_unUuidQueElDetectorDePanMarcabaYaNoBloqueaLaConciliacion() {
        // precondición: es un falso positivo del detector; con la guarda E-15 sobre "referencia" este archivo íntegro daba 502
        assertThat(ve.impulsatech.ahorramas.pagos.dominio.DetectorPan.contienePan(UUID_MARCADO_R6_01)).isTrue();
        String r1 = canon("\"capturado\"", FECHA, "1", "123400", "\"" + UUID_MARCADO_R6_01 + "\"", "\"S7B-20250610-000123\"");
        String arreglo = "[" + r1 + "," + CANON_2 + "]";
        ArchivoLiquidacion a = descargar(cuerpo(sha256(arreglo), arreglo));
        assertThat(a.hashValido()).isTrue();
        assertThat(a.registros()).hasSize(2);
        assertThat(a.registros().getFirst().referencia()).isEqualTo(UUID_MARCADO_R6_01);
        // y la guarda de PAN de referenciaSuiche se mantiene con esa misma referencia válida
        esFormatoInvalido(conHashValidoSobre(canon("\"capturado\"", FECHA, "1", "123400", "\"" + UUID_MARCADO_R6_01 + "\"", "\"4111 1111 1111 1111\"")));
    }

    @Test
    void caso15_unRegistroReversadoYUnaReferenciaNulaSiguenSiendoValidos() {
        String r1 = canon("\"reversado\"", FECHA, "1", "123400", "null", "\"S7B-1\"");
        String arreglo = "[" + r1 + "," + CANON_2 + "]";
        ArchivoLiquidacion a = descargar(cuerpo(sha256(arreglo), arreglo));
        assertThat(a.hashValido()).isTrue();
        assertThat(a.registros().getFirst().estado()).isEqualTo("reversado");
        assertThat(a.registros().getFirst().referencia()).isNull();
        assertThat(a.registros().getFirst().montoCts()).isEqualTo(123_400);
    }
}
