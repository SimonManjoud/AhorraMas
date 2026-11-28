package ve.impulsatech.ahorramas.compartido.web;

import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import ve.impulsatech.ahorramas.compartido.dominio.ErrorNegocio;
import ve.impulsatech.ahorramas.compartido.dominio.TextoNoConfiable;

/** Traduce errores a la respuesta estándar {@code {codigo, mensaje, detalles}} del contrato. */
@RestControllerAdvice
public class ManejadorErrores {

    private static final Logger log = LoggerFactory.getLogger(ManejadorErrores.class);

    public record RespuestaError(String codigo, String mensaje, Map<String, Object> detalles) {
    }

    @ExceptionHandler(ErrorNegocio.class)
    ResponseEntity<RespuestaError> negocio(ErrorNegocio e) {
        HttpStatus status = switch (e.tipo()) {
            case VALIDACION, IDEMPOTENCY_KEY_REQUERIDA -> HttpStatus.BAD_REQUEST;
            case NO_AUTENTICADO, STEP_UP_REQUERIDO -> HttpStatus.UNAUTHORIZED;
            case PROHIBIDO, KYC_PENDIENTE -> HttpStatus.FORBIDDEN;
            case NO_ENCONTRADO -> HttpStatus.NOT_FOUND;
            case CONFLICTO -> HttpStatus.CONFLICT;
            case REGLA_NEGOCIO, LIMITE_EXCEDIDO -> HttpStatus.UNPROCESSABLE_CONTENT;
            case SERVICIO_EXTERNO -> HttpStatus.BAD_GATEWAY;
        };
        return ResponseEntity.status(status).body(new RespuestaError(e.codigo(), e.getMessage(), e.detalles()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<RespuestaError> validacion(MethodArgumentNotValidException e) {
        Map<String, Object> campos = new LinkedHashMap<>();
        e.getBindingResult().getFieldErrors().forEach(f -> campos.put(f.getField(), f.getDefaultMessage()));
        return ResponseEntity.badRequest().body(new RespuestaError("VALIDACION", "Revisa los datos enviados", campos));
    }

    @ExceptionHandler(MissingRequestHeaderException.class)
    ResponseEntity<RespuestaError> cabecera(MissingRequestHeaderException e) {
        if ("Idempotency-Key".equalsIgnoreCase(e.getHeaderName())) {
            return ResponseEntity.badRequest().body(new RespuestaError("IDEMPOTENCY_KEY_REQUERIDA",
                    "Todo pago requiere la cabecera Idempotency-Key", Map.of()));
        }
        return ResponseEntity.badRequest().body(new RespuestaError("VALIDACION", "Falta la cabecera " + e.getHeaderName(), Map.of()));
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MissingServletRequestParameterException.class,
            MethodArgumentTypeMismatchException.class})
    ResponseEntity<RespuestaError> malFormado(Exception e) {
        return ResponseEntity.badRequest().body(new RespuestaError("VALIDACION", "Solicitud mal formada", Map.of()));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<RespuestaError> integridad(DataIntegrityViolationException e) {
        log.warn("Violación de integridad: {}", descripcionParaLog(e));
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new RespuestaError("CONFLICTO", "La operación entra en conflicto con datos existentes", Map.of()));
    }

    /** Largo máximo de la primera línea del mensaje de la base de datos que va al log. */
    static final int MAX_MENSAJE_BD_EN_LOG = 200;

    /**
     * 2026-11-27-r02 ronda 2 (E-3, X-03): PostgreSQL pone en la segunda línea del mensaje el {@code Detail} con los VALORES de la
     * fila ({@code Key (col)=(valor)} o {@code Failing row contains (…)}), que pueden ser texto de terceros o llaves de protocolo con
     * forma de PAN (R-O). Al log va solo el SQLState y la PRIMERA línea, acotada y sin forma de PAN; sin {@code SQLException} en la
     * cadena, solo la clase.
     */
    static String descripcionParaLog(Throwable e) {
        for (Throwable c = e; c != null; c = c.getCause() == c ? null : c.getCause()) {
            if (c instanceof SQLException sql) {
                String mensaje = sql.getMessage() == null ? "" : sql.getMessage().lines().findFirst().orElse("");
                return "SQLState " + sql.getSQLState() + ": " + TextoNoConfiable.paraEvidencia(mensaje, MAX_MENSAJE_BD_EN_LOG);
            }
        }
        return e.getClass().getSimpleName();
    }

    @ExceptionHandler(NoResourceFoundException.class)
    ResponseEntity<RespuestaError> noExiste(NoResourceFoundException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new RespuestaError("NO_ENCONTRADO", "Recurso no encontrado", Map.of()));
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    ResponseEntity<RespuestaError> metodo(HttpRequestMethodNotSupportedException e) {
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED).body(new RespuestaError("VALIDACION", "Método no permitido", Map.of()));
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<RespuestaError> inesperado(Exception e) {
        log.error("Error inesperado", e);
        return ResponseEntity.internalServerError()
                .body(new RespuestaError("ERROR_INTERNO", "Ocurrió un error inesperado. Intenta de nuevo.", Map.of()));
    }
}
