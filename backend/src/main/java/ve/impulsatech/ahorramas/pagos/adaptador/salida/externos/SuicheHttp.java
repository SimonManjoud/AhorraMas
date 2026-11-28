package ve.impulsatech.ahorramas.pagos.adaptador.salida.externos;

import java.math.BigInteger;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.databind.json.JsonMapper;
import ve.impulsatech.ahorramas.compartido.cifrado.ServicioCifrado;
import ve.impulsatech.ahorramas.compartido.dominio.ErrorNegocio;
import ve.impulsatech.ahorramas.pagos.aplicacion.puerto.salida.PuertosPagos.*;
import ve.impulsatech.ahorramas.pagos.dominio.ClaveIdempotencia;
import ve.impulsatech.ahorramas.pagos.dominio.DetectorPan;

/**
 * Adaptador del suiche interbancario (capa anticorrupción). Timeouts y errores 5xx se traducen a
 * {@link SuicheSinRespuesta}: el resultado es desconocido y se debe consultar, nunca asumir fallo.
 */
@Component
class SuicheHttp implements Suiche {

    private final RestClient http;
    private final JsonMapper json;

    SuicheHttp(@Qualifier("suiche") RestClient http, JsonMapper json) {
        this.http = http;
        this.json = json;
    }

    @Override
    public Beneficiario consultarBeneficiario(String bancoEmisor, String refTarjeta) {
        try {
            return http.post().uri("/suiche/beneficiarios/consulta").body(Map.of("bancoEmisor", bancoEmisor, "refTarjeta", refTarjeta))
                    .retrieve().body(Beneficiario.class);
        } catch (HttpClientErrorException e) {
            throw ErrorNegocio.regla("TARJETA_NO_EXISTE", "El suiche no reconoce la tarjeta destino");
        } catch (ResourceAccessException | HttpServerErrorException e) {
            throw ErrorNegocio.servicioExterno("El suiche no está disponible para confirmar el beneficiario");
        } catch (RestClientException e) {
            // E-16 (C-19): un 200 ilegible o con otro tipo no es "error inesperado" (500): es una respuesta inválida del suiche (502).
            // Texto propio: ni el cuerpo ni el mensaje de la excepción.
            throw ErrorNegocio.servicioExterno("El suiche devolvió una respuesta de beneficiario que no se puede leer");
        }
    }

    @Override
    public RespuestaSuiche autorizar(SolicitudAutorizacion s) {
        return enviar("/suiche/autorizaciones", s);
    }

    @Override
    public RespuestaSuiche capturar(String referencia, String codigoAutorizacion) {
        return enviar("/suiche/capturas", Map.of("referencia", referencia, "codigoAutorizacion", codigoAutorizacion == null ? "" : codigoAutorizacion));
    }

    @Override
    public RespuestaSuiche reversar(String referencia, String motivo) {
        return enviar("/suiche/reversos", Map.of("referencia", referencia, "motivo", motivo));
    }

    @Override
    public OperacionSuiche consultar(String referencia) {
        try {
            return http.get().uri("/suiche/operaciones/{r}", referencia).retrieve().body(OperacionSuiche.class);
        } catch (HttpClientErrorException e) {
            if (e.getStatusCode() == HttpStatus.NOT_FOUND) {
                return new OperacionSuiche(referencia, "no_existe", null, null, null);
            }
            throw new SuicheSinRespuesta("Consulta rechazada: " + e.getStatusCode(), e);
        } catch (ResourceAccessException | HttpServerErrorException e) {
            throw new SuicheSinRespuesta("El suiche no respondió la consulta", e);
        }
    }

    /**
     * Cabecera sin coerción (Conciliación E-8, C-11, R-01): {@code totalRegistros} y {@code montoTotalCts} llegan como el valor JSON
     * crudo ({@code Integer}/{@code Long}/{@code BigInteger} si son enteros; {@code Double}/{@code BigDecimal}/{@code String} si no),
     * para que la rama de hash válido los exija enteros exactos sin truncar. {@code registros} ausente o {@code null} llega
     * {@code null} en los dos casos (E-6). E-10 (C-11 residual): {@code fechaLiquidacion} y {@code nombreArchivo} también llegan
     * crudos, porque Jackson aceptaría {@code [2025,6,10]} como fecha y {@code 123} como texto; la rama válida exige texto.
     */
    record ArchivoDto(Object fechaLiquidacion, Object nombreArchivo, String hashArchivo, Object totalRegistros, Object montoTotalCts,
                      List<Map<String, Object>> registros) {
    }

    static final String FORMATO_INVALIDO = "El archivo de liquidación del suiche no tiene el formato esperado";

    /** Fecha del contrato: exactamente cuatro, dos y dos dígitos ASCII (sin signo ni año expandido). */
    static final java.util.regex.Pattern FECHA_EXACTA = java.util.regex.Pattern.compile("[0-9]{4}-[0-9]{2}-[0-9]{2}");

    /** Largo de {@code pagos.archivo_liquidacion.nombre_archivo} (V4). */
    static final int MAX_NOMBRE_ARCHIVO = 120;

    /**
     * R-19 / U-14. Contenido no confiable = no interpretado: el hash se calcula sin interpretar los registros y, si no coincide,
     * se devuelve solo la cabecera ({@code registros} vacío) para que el núcleo lo ponga en cuarentena, esté el contenido bien
     * formado o no. Con hash válido y forma inválida, o con un cuerpo que ni siquiera se puede leer, es un fallo del suiche:
     * {@code SERVICIO_EXTERNO} (502) sin registrar nada, de modo que el reintento queda abierto.
     */
    @Override
    public ArchivoLiquidacion liquidacion(LocalDate fecha) {
        ArchivoDto a;
        try {
            a = http.get().uri("/suiche/liquidaciones/{f}", fecha).retrieve().body(ArchivoDto.class);
        } catch (ResourceAccessException | HttpServerErrorException | HttpClientErrorException e) {
            throw ErrorNegocio.servicioExterno("No se pudo obtener el archivo de liquidación del suiche");
        } catch (RestClientException e) {
            // cuerpo no deserializable (p. ej. un elemento de "registros" que no es objeto): no hay contenido sobre el cual decidir
            throw ErrorNegocio.servicioExterno(FORMATO_INVALIDO);
        }
        if (a == null) {
            throw ErrorNegocio.servicioExterno(FORMATO_INVALIDO);
        }
        // E-6 (C-09): sin arreglo no hay "día sin operaciones". Solo un arreglo explícito (aunque sea []) se compara con el hash;
        // un campo ausente o null es un cuerpo malformado ⇒ 502 sin registrar, nunca un archivo vacío válido que ordene reversos.
        List<Map<String, Object>> crudos = a.registros();
        if (crudos == null) {
            throw ErrorNegocio.servicioExterno(FORMATO_INVALIDO);
        }
        boolean hashValido = hashCoincide(crudos, a.hashArchivo());
        if (!hashValido) {
            // cuarentena: la cabecera es evidencia no confiable y conserva la normalización tolerante (el núcleo la registra con la
            // fecha SOLICITADA, así que una fecha declarada ilegible o no textual simplemente se ignora; el nombre se lleva a texto)
            return new ArchivoLiquidacion(fechaTolerante(a.fechaLiquidacion()), a.nombreArchivo() == null ? null : String.valueOf(a.nombreArchivo()),
                    a.hashArchivo(), false, tolerante(a.totalRegistros(), Integer.class), tolerante(a.montoTotalCts(), Long.class), List.of());
        }
        List<RegistroArchivo> registros;
        int totalRegistros;
        long montoTotalCts;
        LocalDate fechaLiquidacion;
        String nombreArchivo;
        try {
            registros = crudos.stream().map(SuicheHttp::registro).toList();
            totalRegistros = Math.toIntExact(entero(a.totalRegistros()));
            montoTotalCts = entero(a.montoTotalCts());
            fechaLiquidacion = fechaEstricta(a.fechaLiquidacion());
            nombreArchivo = texto(a.nombreArchivo(), MAX_NOMBRE_ARCHIVO, true);
            cabeceraCoherente(registros, totalRegistros, montoTotalCts);
        } catch (RuntimeException e) {
            throw ErrorNegocio.servicioExterno(FORMATO_INVALIDO);
        }
        if (registros.stream().map(RegistroArchivo::linea).distinct().count() != registros.size()) {
            throw ErrorNegocio.servicioExterno(FORMATO_INVALIDO);   // línea repetida: violaría la PK (id_archivo, linea) → 409
        }
        return new ArchivoLiquidacion(fechaLiquidacion, nombreArchivo, a.hashArchivo(), true, totalRegistros, montoTotalCts, registros);
    }

    /** E-10: la fecha de un archivo íntegro es TEXTO {@code yyyy-MM-dd} (ISO estricto); un arreglo, un número o null lanzan. */
    private static LocalDate fechaEstricta(Object v) {
        if (!(v instanceof String s)) {
            throw new IllegalArgumentException("fechaLiquidacion no es texto");
        }
        // Conciliación E-14 (C-11, último caso): ISO_LOCAL_DATE admite años expandidos con signo ("+02025-06-10" ⇒ 2025-06-10);
        // el contrato exige exactamente yyyy-MM-dd, así que la forma se comprueba ANTES de interpretar la fecha.
        if (!FECHA_EXACTA.matcher(s).matches()) {
            throw new IllegalArgumentException("fechaLiquidacion no es yyyy-MM-dd");
        }
        return LocalDate.parse(s);   // DateTimeParseException (RuntimeException) si no es una fecha válida (p. ej. 2025-06-31)
    }

    /** Cuarentena: la fecha declarada es solo evidencia; si no es un texto yyyy-MM-dd válido se ignora (null). */
    private static LocalDate fechaTolerante(Object v) {
        try {
            return v instanceof String s ? LocalDate.parse(s) : null;
        } catch (RuntimeException e) {
            return null;
        }
    }

    /**
     * E-8 (C-11): con hash válido la cabecera también es estricta (fecha y nombre se validan con {@code fechaEstricta} y
     * {@code texto}): {@code totalRegistros} igual a la cantidad de registros y {@code montoTotalCts} igual a la suma exacta de sus
     * montos ({@code Math.addExact}: un desborde lanza). El simulador emite exactamente eso.
     */
    private static void cabeceraCoherente(List<RegistroArchivo> registros, int totalRegistros, long montoTotalCts) {
        if (totalRegistros != registros.size()) {
            throw new IllegalArgumentException("totalRegistros no coincide con los registros");
        }
        long suma = 0;
        for (RegistroArchivo r : registros) {
            suma = Math.addExact(suma, r.montoCts());
        }
        if (montoTotalCts != suma) {
            throw new IllegalArgumentException("montoTotalCts no coincide con la suma de los registros");
        }
    }

    /**
     * Rama de cuarentena: la cabecera solo se guarda como evidencia, así que se mantiene la coerción de Jackson que tenía el DTO
     * tipado (un ausente o null vale 0). Si ni así se puede leer, es un cuerpo ilegible: 502 como antes (R2-02, documentado).
     */
    private <T extends Number> T tolerante(Object v, Class<T> tipo) {
        try {
            return json.convertValue(v == null ? 0 : v, tipo);
        } catch (RuntimeException e) {
            throw ErrorNegocio.servicioExterno(FORMATO_INVALIDO);
        }
    }

    /**
     * Integridad: SHA-256 del arreglo de registros en JSON compacto con llaves en orden alfabético. Nunca lanza: un elemento
     * {@code null} se serializa como {@code null} y cualquier contenido que no se pueda canonicalizar cuenta como hash que no coincide.
     */
    private boolean hashCoincide(List<Map<String, Object>> crudos, String hashDeclarado) {
        if (hashDeclarado == null) {
            return false;
        }
        try {
            List<Map<String, Object>> ordenados = crudos.stream().map(r -> r == null ? null : (Map<String, Object>) new TreeMap<>(r)).toList();
            return ServicioCifrado.sha256Hex(json.writeValueAsString(ordenados)).equalsIgnoreCase(hashDeclarado);
        } catch (RuntimeException e) {
            return false;
        }
    }

    /** Estados que el esquema admite en {@code pagos.registro_liquidacion.estado_suiche} (V4). */
    static final Set<String> ESTADOS_LIQUIDACION = Set.of("capturado", "reversado");

    /**
     * Conversión estricta de un registro con hash válido (Conciliación E-5, U-21, R-01). Ningún campo se trunca ni se coacciona:
     * {@code linea} y {@code montoCts} deben ser enteros JSON (Integer, Long o BigInteger dentro de rango; un número con
     * decimales llega como Double/BigDecimal y se rechaza sin hacer aritmética de punto flotante), positivos; {@code estado}
     * del dominio; {@code referencia} ausente o UUID canónico (U-31) y {@code referenciaSuiche} presente, ≤ 40 y sin forma de PAN.
     * Cualquier violación lanza y se traduce a SERVICIO_EXTERNO.
     */
    private static RegistroArchivo registro(Map<String, Object> r) {
        int linea = Math.toIntExact(entero(r.get("linea")));
        long monto = entero(r.get("montoCts"));
        String referencia = texto(r.get("referencia"), 64, false);
        String referenciaSuiche = texto(r.get("referenciaSuiche"), 40, true);
        // U-31 (Codex H-06, AC R6-01): la referencia es la Idempotency-Key de Ahorra+, así que se valida por su gramática (UUID
        // canónico, o ausente) y NO con la heurística de PAN: un UUID legítimo que el detector marcara bloqueaba la conciliación del
        // día. Un PAN, agrupado o no, no es un UUID canónico, así que tampoco entra. Inválida ⇒ 502 sin persistir, sin el valor.
        if (referencia != null && !ClaveIdempotencia.esUuidCanonico(referencia)) {
            throw new IllegalArgumentException("referencia no es un UUID canónico");
        }
        // Conciliación E-15 (C-16, R-02): la referencia del suiche es texto externo opaco; con forma de PAN no entra (registro, caso,
        // evento): el registro es inválido ⇒ 502 sin persistir. El valor no se registra: solo se lanza sin él.
        if (DetectorPan.contienePan(referenciaSuiche)) {
            throw new IllegalArgumentException("referencia del suiche con forma de número de tarjeta");
        }
        String estado = texto(r.get("estado"), 10, true);
        if (linea < 1 || monto <= 0 || !ESTADOS_LIQUIDACION.contains(estado)) {
            throw new IllegalArgumentException("registro fuera de dominio");
        }
        return new RegistroArchivo(linea, referencia, referenciaSuiche, monto, estado,
                OffsetDateTime.parse(texto(r.get("fechaHoraOperacion"), 64, true)));
    }

    /** Entero exacto: solo tipos enteros de JSON; BigInteger fuera de {@code long} lanza ArithmeticException. */
    private static long entero(Object v) {
        if (v instanceof Integer || v instanceof Long || v instanceof Short || v instanceof Byte) {
            return ((Number) v).longValue();
        }
        if (v instanceof BigInteger b) {
            return b.longValueExact();
        }
        throw new IllegalArgumentException("no es un entero");   // null, texto, Double, Float, BigDecimal…
    }

    private static String texto(Object v, int largoMaximo, boolean obligatorio) {
        if (v == null && !obligatorio) {
            return null;
        }
        if (!(v instanceof String s) || s.isEmpty() || s.length() > largoMaximo) {
            throw new IllegalArgumentException("texto inválido");
        }
        return s;
    }

    private RespuestaSuiche enviar(String ruta, Object cuerpo) {
        try {
            return http.post().uri(ruta).body(cuerpo).retrieve().body(RespuestaSuiche.class);
        } catch (HttpClientErrorException e) {
            // 4xx: el suiche respondió y no procesó la operación → rechazo explícito.
            return new RespuestaSuiche(null, "rechazado", String.valueOf(e.getStatusCode().value()), null, null, motivo(e));
        } catch (ResourceAccessException | HttpServerErrorException e) {
            throw new SuicheSinRespuesta("Sin respuesta del suiche en " + ruta, e);
        }
    }

    private String motivo(HttpClientErrorException e) {
        try {
            Map<String, Object> m = json.readValue(e.getResponseBodyAsString(), new tools.jackson.core.type.TypeReference<Map<String, Object>>() { });
            return String.valueOf(m.getOrDefault("mensaje", "Operación rechazada por el suiche"));
        } catch (RuntimeException ex) {
            return "Operación rechazada por el suiche";
        }
    }
}
