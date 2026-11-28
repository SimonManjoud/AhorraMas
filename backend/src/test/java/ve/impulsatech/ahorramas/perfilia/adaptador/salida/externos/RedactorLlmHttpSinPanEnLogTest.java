package ve.impulsatech.ahorramas.perfilia.adaptador.salida.externos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.util.Arrays;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.client.ResponseCreator;
import org.springframework.web.client.RestClient;
import ve.impulsatech.ahorramas.compartido.dominio.DetectorPan;
import ve.impulsatech.ahorramas.soporte.OraculoDigitos;
import ve.impulsatech.ahorramas.perfilia.dominio.ClasificadorPerfil;
import ve.impulsatech.ahorramas.perfilia.dominio.ClasificadorPerfil.Rasgos;

/**
 * 2026-11-27-r02 ronda 2 (E-3.2, X-03; patrón C-14): si el proveedor LLM responde un error cuyo cuerpo trae un PAN, el adaptador usa
 * el respaldo como siempre ({@code Optional.empty()}) y el WARN lleva solo el código HTTP o la clase del fallo, nunca el cuerpo remoto.
 */
@ExtendWith(OutputCaptureExtension.class)
class RedactorLlmHttpSinPanEnLogTest {

    /** PAN de prueba público (Diners de Stripe), distinto de los de la ronda 1. */
    static final String PAN = "3056 9300 0902 0004";

    static String digitos(String s) {
        return OraculoDigitos.digitos(s);
    }

    private static java.util.Optional<String> redactar(ResponseCreator respuesta) {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://llm.prueba");
        MockRestServiceServer servidor = MockRestServiceServer.bindTo(builder).build();
        servidor.expect(requestTo("http://llm.prueba/llm/v1/explicaciones")).andRespond(respuesta);
        Rasgos r = new Rasgos("proteger", 6, "baja", "R3", 1_000, 1);
        var resultado = new RedactorLlmHttp(builder.build()).redactar(834_201_517L, ClasificadorPerfil.clasificar(r), r);
        servidor.verify();
        return resultado;
    }

    @Test
    void unErrorDelProveedorConUnPanEnElCuerpoNoLlegaAlLog(CapturedOutput salida) {
        assertThat(OraculoDigitos.pasaLuhn(PAN)).isTrue();
        assertThat(DetectorPan.contienePan(PAN)).isTrue();
        String cuerpo = "{\"error\":\"tarjeta " + PAN + " rechazada\",\"titular\":\"MARIA SECRETA\"}";
        for (HttpStatus estado : new HttpStatus[] {HttpStatus.INTERNAL_SERVER_ERROR, HttpStatus.BAD_REQUEST}) {
            assertThat(redactar(withStatus(estado).body(cuerpo).contentType(MediaType.APPLICATION_JSON))).as("respaldo").isEmpty();
            assertThat(salida.getAll()).contains("Proveedor LLM no disponible (HTTP " + estado.value() + "), se usa la explicación de respaldo");
        }
        // respuesta 200 ilegible que cita el PAN: solo la clase del fallo
        assertThat(redactar(withSuccess("{\"texto\": " + PAN + "x", MediaType.APPLICATION_JSON))).isEmpty();
        assertThat(salida.getAll()).containsPattern("Proveedor LLM no disponible \\([A-Za-z]+Exception\\)");
        assertThat(salida.getAll()).doesNotContain("MARIA SECRETA").doesNotContain(PAN);
        assertThat(Arrays.stream(salida.getAll().split("\\R"))).noneMatch(l -> digitos(l).contains(digitos(PAN)));
    }
}
