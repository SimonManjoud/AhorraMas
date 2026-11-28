package ve.impulsatech.ahorramas.consolidacion.adaptador.salida.externos;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import ve.impulsatech.ahorramas.compartido.dominio.ErrorNegocio;
import ve.impulsatech.ahorramas.compartido.dominio.TasaBcv;
import ve.impulsatech.ahorramas.consolidacion.aplicacion.puerto.salida.PuertosConsolidacion.Bcv;

/**
 * Adaptador BCV (tasa oficial e inflación).
 *
 * <p>2026-11-27-r02 ronda 2 (E-3, X-03; patrón C-14 de {@code EmisorTarjetasHttp}): el manejador de estado de {@code RestClient} pone el
 * CUERPO de la respuesta en el mensaje de la excepción, y {@code ServicioTasas} registra ese mensaje. Aquí los errores se traducen a
 * {@link ErrorNegocio#servicioExterno} con texto propio (qué se consultaba y, si lo hay, el código HTTP); nunca el cuerpo ni el mensaje
 * remoto. El 404 de la inflación sigue siendo "sin dato" ({@code Optional.empty()}).
 */
@Component
class BcvHttp implements Bcv {

    private final RestClient http;

    BcvHttp(@Qualifier("simuladores") RestClient http) {
        this.http = http;
    }

    record TasaDto(String moneda, LocalDate fecha, long valorBsX10000) {
    }

    record InflacionDto(int anio, int mes, int variacionMensualPb) {
    }

    @Override
    public TasaBcv tasaHoy() {
        TasaDto t = llamar("la tasa del día", () -> http.get().uri("/bcv/tasas/hoy?moneda=USD").retrieve().body(TasaDto.class));
        return new TasaBcv(t.fecha(), t.valorBsX10000());
    }

    @Override
    public List<TasaBcv> tasas(LocalDate desde, LocalDate hasta) {
        List<TasaDto> l = llamar("la serie de tasas", () -> http.get().uri("/bcv/tasas?moneda=USD&desde={d}&hasta={h}", desde, hasta)
                .retrieve().body(new ParameterizedTypeReference<List<TasaDto>>() { }));
        return l == null ? List.of() : l.stream().map(t -> new TasaBcv(t.fecha(), t.valorBsX10000())).toList();
    }

    @Override
    public Optional<Integer> inflacionPb(int anio, int mes) {
        try {
            InflacionDto i = http.get().uri("/bcv/inflacion?anio={a}&mes={m}", anio, mes).retrieve().body(InflacionDto.class);
            return Optional.ofNullable(i).map(InflacionDto::variacionMensualPb);
        } catch (RestClientResponseException e) {
            if (e.getStatusCode().value() == HttpStatus.NOT_FOUND.value()) {
                return Optional.empty();
            }
            throw errorHttp("la inflación", e);
        } catch (RestClientException e) {
            throw errorIlegible("la inflación");
        }
    }

    private static <T> T llamar(String que, Supplier<T> llamada) {
        try {
            return llamada.get();
        } catch (RestClientResponseException e) {
            throw errorHttp(que, e);
        } catch (RestClientException e) {
            throw errorIlegible(que);
        }
    }

    private static ErrorNegocio errorHttp(String que, RestClientResponseException e) {
        return ErrorNegocio.servicioExterno("El BCV respondió HTTP " + e.getStatusCode().value() + " al consultar " + que);
    }

    private static ErrorNegocio errorIlegible(String que) {
        return ErrorNegocio.servicioExterno("El BCV no respondió o su respuesta de " + que + " no se pudo leer");
    }
}
