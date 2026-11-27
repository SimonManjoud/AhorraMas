package ve.impulsatech.ahorramas.pagos.adaptador.salida.externos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import ve.impulsatech.ahorramas.compartido.dominio.ErrorNegocio;
import ve.impulsatech.ahorramas.pagos.aplicacion.puerto.salida.PuertosPagos.TarjetaExterna;
import ve.impulsatech.ahorramas.soporte.PruebaIntegracion;

/**
 * R-02 · Fase E de seguridad (E-1e): si el emisor agrega campos de PAN o CVV a su respuesta, el adaptador real (con los
 * convertidores JSON de la aplicación) los ignora al deserializar: no existen en {@link TarjetaExterna}.
 */
class EmisorTarjetasHttpSinPanTest extends PruebaIntegracion {

    @Autowired
    RestClient.Builder builderDeLaAplicacion;

    @Test
    void losCamposExtraDeNumeroYCvvSeIgnoran() {
        RestClient.Builder builder = builderDeLaAplicacion.clone().baseUrl("http://emisor.prueba");
        MockRestServiceServer servidor = MockRestServiceServer.bindTo(builder).build();
        servidor.expect(requestTo("http://emisor.prueba/ob/0902/tarjetas")).andRespond(withSuccess("""
                [{"refTarjeta": "TDC-0902-abc123", "ultimos4": "7781", "titular": "MARIA PEREZ", "marca": "visa", "estadoCuenta": null,
                  "numero": "4111111111111111", "pan": "4111111111111111", "cvv": "123", "vencimiento": "12/29"}]
                """, MediaType.APPLICATION_JSON));
        List<TarjetaExterna> tarjetas = new EmisorTarjetasHttp(builder.build()).tarjetas("0902", "token-de-prueba");
        servidor.verify();
        assertThat(tarjetas).singleElement().satisfies(t -> {
            assertThat(t.refTarjeta()).isEqualTo("TDC-0902-abc123");
            assertThat(t.ultimos4()).isEqualTo("7781");
        });
        assertThat(tarjetas.toString()).doesNotContain("4111111111111111").doesNotContain("cvv").doesNotContain("12/29");
    }

    /**
     * Seguridad ronda 3 · C-14 (Codex H-04): un error HTTP del emisor (4xx/5xx) o una respuesta ilegible se traducen a
     * {@code SERVICIO_EXTERNO} con texto propio (banco + código HTTP). El cuerpo remoto, aunque traiga datos de tarjeta, no viaja
     * en el mensaje ni en la causa de la excepción.
     */
    @Test
    void unErrorDelEmisorNoLlevaElCuerpoRemotoEnLaExcepcion() {
        String cuerpoSensible = "{\"pan\":\"4111111111111111\",\"titular\":\"MARIA SECRETA\"}";
        for (HttpStatus estado : List.of(HttpStatus.INTERNAL_SERVER_ERROR, HttpStatus.BAD_REQUEST)) {
            ErrorNegocio e = errorDelEmisor(withStatus(estado).body(cuerpoSensible).contentType(MediaType.APPLICATION_JSON));
            assertThat(e.tipo()).isEqualTo(ErrorNegocio.Tipo.SERVICIO_EXTERNO);
            assertThat(e.getMessage()).contains("0902").contains(String.valueOf(estado.value()));
            assertThat(e.getMessage() + e.getCause()).doesNotContain("4111111111111111").doesNotContain("MARIA SECRETA");
        }
        ErrorNegocio ilegible = errorDelEmisor(withSuccess("[{\"refTarjeta\": 4111111111111111x", MediaType.APPLICATION_JSON));
        assertThat(ilegible.tipo()).isEqualTo(ErrorNegocio.Tipo.SERVICIO_EXTERNO);
        assertThat(ilegible.getMessage() + ilegible.getCause()).doesNotContain("4111111111111111");
    }

    private ErrorNegocio errorDelEmisor(org.springframework.test.web.client.ResponseCreator respuesta) {
        RestClient.Builder builder = builderDeLaAplicacion.clone().baseUrl("http://emisor.prueba");
        MockRestServiceServer servidor = MockRestServiceServer.bindTo(builder).build();
        servidor.expect(requestTo("http://emisor.prueba/ob/0902/tarjetas")).andRespond(respuesta);
        EmisorTarjetasHttp adaptador = new EmisorTarjetasHttp(builder.build());
        ErrorNegocio e = catchThrowableOfType(ErrorNegocio.class, () -> adaptador.tarjetas("0902", "token-de-prueba"));
        assertThat(e).as("debe lanzar ErrorNegocio").isNotNull();
        return e;
    }
}
