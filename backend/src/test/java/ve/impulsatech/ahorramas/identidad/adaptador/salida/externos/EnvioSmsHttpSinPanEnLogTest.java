package ve.impulsatech.ahorramas.identidad.adaptador.salida.externos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;

import java.util.Arrays;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import ve.impulsatech.ahorramas.compartido.dominio.DetectorPan;
import ve.impulsatech.ahorramas.soporte.OraculoDigitos;

/**
 * 2026-11-27-r02 ronda 2 (E-3.2, X-03; patrón C-14): si el canal SMS responde un error cuyo cuerpo trae un PAN, el envío no corta el
 * flujo (como siempre) y el WARN lleva solo el código HTTP, nunca el cuerpo remoto.
 */
@ExtendWith(OutputCaptureExtension.class)
class EnvioSmsHttpSinPanEnLogTest {

    /** PAN de prueba público (Diners de 14, agrupado 4-6-4), distinto de los de la ronda 1. */
    static final String PAN = "3622 720627 1667";

    static String digitos(String s) {
        return OraculoDigitos.digitos(s);
    }

    @Test
    void unErrorDelCanalSmsConUnPanEnElCuerpoNoLlegaAlLog(CapturedOutput salida) {
        assertThat(OraculoDigitos.pasaLuhn(PAN)).isTrue();
        assertThat(DetectorPan.contienePan(PAN)).isTrue();
        for (HttpStatus estado : new HttpStatus[] {HttpStatus.INTERNAL_SERVER_ERROR, HttpStatus.BAD_REQUEST}) {
            RestClient.Builder builder = RestClient.builder().baseUrl("http://sms.prueba");
            MockRestServiceServer servidor = MockRestServiceServer.bindTo(builder).build();
            servidor.expect(requestTo("http://sms.prueba/notificaciones/sms")).andRespond(withStatus(estado)
                    .body("{\"error\":\"destino " + PAN + " invalido\"}").contentType(MediaType.APPLICATION_JSON));
            var sms = new AdaptadoresExternosIdentidad.EnvioSmsHttp(builder.build());
            assertThatCode(() -> sms.enviar("04141234567", "Tu código", "Código 123456")).as("no corta el flujo").doesNotThrowAnyException();
            servidor.verify();
            assertThat(salida.getAll()).contains("No se pudo enviar el SMS (HTTP " + estado.value() + ")");
        }
        assertThat(salida.getAll()).doesNotContain(PAN);
        assertThat(Arrays.stream(salida.getAll().split("\\R"))).noneMatch(l -> digitos(l).contains(digitos(PAN)));
    }
}
