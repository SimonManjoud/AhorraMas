package ve.impulsatech.ahorramas.pagos.aplicacion;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ve.impulsatech.ahorramas.pagos.dominio.TextoNoConfiable;

/**
 * 2026-11-27-r02 ronda 3 (RK-R2-1; Auditor-Claude H2-03, Codex H-R2-03): el código o estado que devuelve el suiche llega a
 * {@code pagos.mensaje_suiche.codigo_respuesta} ({@code VARCHAR(10)}, append-only R-10) por {@link ProcesadorPago#codigoParaMensaje}:
 * la forma de PAN se detecta sobre el texto COMPLETO antes de cortar (queda el marcador acotado, nunca los 10 primeros dígitos); los
 * códigos y estados del contrato del suiche quedan intactos. Lo usan las cuatro escrituras (autorización, captura, consulta y reverso);
 * la consulta la fija además T-10 de {@code TextoExternoSinPanIntegracionTest} contra la BD.
 */
class ProcesadorPagoCodigoMensajeTest {

    @Test
    void unCodigoConFormaDePanQuedaComoMarcadorYLosDelContratoIntactos() {
        assertThat(ProcesadorPago.MAX_CODIGO_RESPUESTA).isEqualTo(10);
        String marcador = TextoNoConfiable.MARCADOR_PAN.substring(0, 10);
        // PAN de prueba público (Luhn válido) con y sin separadores: ni completo ni su prefijo de 10
        assertThat(ProcesadorPago.codigoParaMensaje("4263982640269299")).isEqualTo(marcador);
        assertThat(ProcesadorPago.codigoParaMensaje("4263 9826 4026 9299")).isEqualTo(marcador);
        assertThat(ProcesadorPago.codigoParaMensaje("estado 4263-9826-4026-9299")).isEqualTo(marcador);
        // los del contrato del suiche (docs/contrato-simuladores.md) y los estados de la consulta, intactos
        for (String c : new String[] {"00", "05", "51", "404", "no_existe", "autorizado", "capturado", "rechazado", "reversado"}) {
            assertThat(ProcesadorPago.codigoParaMensaje(c)).as(c).isEqualTo(c);
        }
        // sin forma de PAN: se acota a la columna y se quitan los caracteres de control; null se conserva
        assertThat(ProcesadorPago.codigoParaMensaje("t11-desconocido")).isEqualTo("t11-descon");
        assertThat(ProcesadorPago.codigoParaMensaje("0\r\n5")).isEqualTo("05");
        assertThat(ProcesadorPago.codigoParaMensaje(null)).isNull();
    }
}
