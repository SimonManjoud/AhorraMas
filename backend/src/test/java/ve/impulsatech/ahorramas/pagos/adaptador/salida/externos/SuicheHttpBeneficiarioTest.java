package ve.impulsatech.ahorramas.pagos.adaptador.salida.externos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;
import ve.impulsatech.ahorramas.compartido.dominio.ErrorNegocio;

/**
 * Seguridad ronda 4 · E-16 (C-19, AC R3-03): una respuesta 200 del suiche que no se puede leer como beneficiario (JSON roto o de
 * otro tipo) es {@code SERVICIO_EXTERNO} (502), no un error inesperado (500). Ni el mensaje ni la causa llevan el cuerpo remoto.
 */
class SuicheHttpBeneficiarioTest {

    static final String BASE = "http://suiche.prueba";
    static final String MARCADOR = "4111111111111111";

    static ErrorNegocio errorCon(String cuerpo) {
        RestClient.Builder builder = RestClient.builder().baseUrl(BASE);
        MockRestServiceServer servidor = MockRestServiceServer.bindTo(builder).build();
        servidor.expect(requestTo(BASE + "/suiche/beneficiarios/consulta")).andRespond(withSuccess(cuerpo, MediaType.APPLICATION_JSON));
        SuicheHttp suiche = new SuicheHttp(builder.build(), JsonMapper.builder().build());
        ErrorNegocio e = catchThrowableOfType(ErrorNegocio.class, () -> suiche.consultarBeneficiario("0902", "TDC-0902-abc123"));
        assertThat(e).as("debe lanzar ErrorNegocio con %s", cuerpo).isNotNull();
        return e;
    }

    @Test
    void unaRespuestaIlegibleOConOtroTipoEs502SinElCuerpo() {
        for (String cuerpo : List.of("{\"titular\": \"MARIA " + MARCADOR, "[\"" + MARCADOR + "\"]", "{\"titular\": {\"pan\": \"" + MARCADOR + "\"}}",
                "\"" + MARCADOR + "\"")) {
            ErrorNegocio e = errorCon(cuerpo);
            assertThat(e.tipo()).isEqualTo(ErrorNegocio.Tipo.SERVICIO_EXTERNO);
            assertThat(e.getMessage() + " " + e.getCause()).doesNotContain(MARCADOR).doesNotContain("MARIA");
        }
    }
}
