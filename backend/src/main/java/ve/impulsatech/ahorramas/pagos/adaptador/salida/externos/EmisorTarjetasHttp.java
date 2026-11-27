package ve.impulsatech.ahorramas.pagos.adaptador.salida.externos;

import java.util.List;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import ve.impulsatech.ahorramas.compartido.dominio.ErrorNegocio;
import ve.impulsatech.ahorramas.pagos.aplicacion.puerto.salida.PuertosPagos.EmisorTarjetas;
import ve.impulsatech.ahorramas.pagos.aplicacion.puerto.salida.PuertosPagos.TarjetaExterna;

/** Lee las tarjetas que el banco emisor expone por consentimiento (alias + últimos 4 dígitos). */
@Component
class EmisorTarjetasHttp implements EmisorTarjetas {

    private final RestClient http;

    EmisorTarjetasHttp(@Qualifier("simuladores") RestClient http) {
        this.http = http;
    }

    /**
     * C-14 (PCI: sin datos de tarjeta en los logs): el manejador de estado de {@code RestClient} pone el CUERPO de la respuesta en
     * el mensaje de la excepción, y un error de lectura puede citar fragmentos del contenido. Aquí se traducen a un
     * {@link ErrorNegocio} con texto propio: el banco y, si lo hay, el código HTTP. Nunca el cuerpo ni el mensaje remoto.
     */
    @Override
    public List<TarjetaExterna> tarjetas(String codigoBanco, String token) {
        List<TarjetaExterna> r;
        try {
            r = http.get().uri("/ob/{c}/tarjetas", codigoBanco).headers(h -> h.setBearerAuth(token)).retrieve()
                    .body(new ParameterizedTypeReference<List<TarjetaExterna>>() { });
        } catch (RestClientResponseException e) {
            throw ErrorNegocio.servicioExterno("El emisor " + codigoBanco + " respondió HTTP " + e.getStatusCode().value() + " al leer las tarjetas");
        } catch (RestClientException e) {
            throw ErrorNegocio.servicioExterno("El emisor " + codigoBanco + " no respondió o su respuesta de tarjetas no se pudo leer");
        }
        return r == null ? List.of() : r;
    }
}
