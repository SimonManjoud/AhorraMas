package ve.impulsatech.ahorramas.compartido.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.postgresql.util.PSQLException;
import org.postgresql.util.ServerErrorMessage;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import ve.impulsatech.ahorramas.compartido.dominio.DetectorPan;
import ve.impulsatech.ahorramas.soporte.OraculoDigitos;

/**
 * 2026-11-27-r02 ronda 2 (E-3.4, X-03): una violación de integridad responde 409 {@code CONFLICTO} como siempre, pero el log ya no lleva
 * el {@code Detail} de PostgreSQL ({@code Key (col)=(valor)}), que cita los valores de la fila: solo el SQLState y la primera línea,
 * acotada y sin forma de PAN. La excepción es la REAL del driver (PgJDBC 42.7.14 pone el {@code Detail} en la segunda línea).
 */
@ExtendWith(OutputCaptureExtension.class)
class ManejadorErroresSinPanEnLogTest {

    /** PAN de prueba público (Dankort), distinto de los de la ronda 1. */
    static final String PAN = "5019 7170 1010 3742";

    static String digitos(String s) {
        return OraculoDigitos.digitos(s);
    }

    /** Ninguna LÍNEA de la salida contiene los dígitos del PAN, con cualquier separador (oráculo por proyección de dígitos, por línea). */
    static void sinDigitosDelPan(CapturedOutput salida, String pan) {
        assertThat(Arrays.stream(salida.getAll().split("\\R"))).as("salida capturada").noneMatch(l -> digitos(l).contains(digitos(pan)));
    }

    @Test
    void elDetailDePostgresqlNoLlegaAlLog(CapturedOutput salida) {
        assertThat(OraculoDigitos.pasaLuhn(PAN)).isTrue();
        assertThat(DetectorPan.contienePan(PAN)).isTrue();
        PSQLException pg = new PSQLException(new ServerErrorMessage("SERROR\u0000C23505\u0000Mduplicate key value violates unique constraint"
                + " \"pago_tdc_referencia_suiche_key\"\u0000DKey (referencia_suiche)=(" + PAN + ") already exists.\u0000"));
        assertThat(pg.getMessage()).as("precondición: el driver pone el valor en el Detail").contains("Detail: Key (referencia_suiche)=(" + PAN);
        var e = new DataIntegrityViolationException("PreparedStatementCallback; SQL [UPDATE pagos.pago_tdc SET …]; " + pg.getMessage(), pg);

        var r = new ManejadorErrores().integridad(e);

        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(r.getBody().codigo()).isEqualTo("CONFLICTO");
        assertThat(salida.getAll()).contains("Violación de integridad: SQLState 23505: ERROR: duplicate key value violates unique constraint")
                .doesNotContain("Detail").doesNotContain(PAN);
        sinDigitosDelPan(salida, PAN);
    }

    @Test
    void sinSqlExceptionEnLaCadenaSoloVaLaClase(CapturedOutput salida) {
        var r = new ManejadorErrores().integridad(new DataIntegrityViolationException("Failing row contains (7, " + PAN + ")"));
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(salida.getAll()).contains("Violación de integridad: DataIntegrityViolationException");
        sinDigitosDelPan(salida, PAN);
        // una primera línea con forma de PAN también se reemplaza (paraEvidencia)
        assertThat(ManejadorErrores.descripcionParaLog(new DataIntegrityViolationException("x",
                new java.sql.SQLException("ERROR: valor " + PAN + " inválido", "22000")))).isEqualTo("SQLState 22000: [omitido: forma de PAN]");
    }
}
