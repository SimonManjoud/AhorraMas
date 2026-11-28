package ve.impulsatech.ahorramas.consolidacion.adaptador.salida.externos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.ExpectedCount.manyTimes;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.client.ResponseCreator;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.web.client.RestClient;
import ve.impulsatech.ahorramas.compartido.dominio.DetectorPan;
import ve.impulsatech.ahorramas.soporte.OraculoDigitos;
import ve.impulsatech.ahorramas.compartido.dominio.ErrorNegocio;
import ve.impulsatech.ahorramas.compartido.dominio.Reloj;
import ve.impulsatech.ahorramas.compartido.dominio.TasaBcv;
import ve.impulsatech.ahorramas.consolidacion.api.TasasApi;
import ve.impulsatech.ahorramas.consolidacion.aplicacion.puerto.salida.PuertosConsolidacion.Repositorio;

/**
 * 2026-11-27-r02 ronda 2 (E-3.3, X-03; patrón C-14): un error HTTP del BCV (500 o 400) o una respuesta ilegible cuyo cuerpo trae un PAN
 * se traduce a {@code SERVICIO_EXTERNO} con texto propio: ni el mensaje ni la causa de la excepción llevan el cuerpo. Con el
 * {@code ServicioTasas} REAL encima (construido por reflexión: es de paquete), el resultado funcional no cambia (se usa la última tasa
 * guardada; la inflación queda sin dato) y el WARN que registra no tiene los dígitos del PAN.
 */
@ExtendWith(OutputCaptureExtension.class)
class BcvHttpSinPanTest {

    /** PAN de prueba público (Visa de Stripe), distinto de los de la ronda 1. */
    static final String PAN = "4000 0007 6000 0002";
    static final String CUERPO = "{\"error\":\"tarjeta " + PAN + "\",\"titular\":\"MARIA SECRETA\"}";
    static final LocalDate DIA = LocalDate.of(2026, 11, 27);

    static String digitos(String s) {
        return OraculoDigitos.digitos(s);
    }

    private static BcvHttp bcv(ResponseCreator respuesta) {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://bcv.prueba");
        MockRestServiceServer servidor = MockRestServiceServer.bindTo(builder).ignoreExpectOrder(true).build();
        servidor.expect(manyTimes(), requestTo(org.hamcrest.Matchers.startsWith("http://bcv.prueba/bcv/"))).andRespond(respuesta);
        return new BcvHttp(builder.build());
    }

    private static ErrorNegocio error(Runnable llamada) {
        ErrorNegocio e = catchThrowableOfType(ErrorNegocio.class, llamada::run);
        assertThat(e).as("debe lanzar ErrorNegocio").isNotNull();
        assertThat(e.tipo()).isEqualTo(ErrorNegocio.Tipo.SERVICIO_EXTERNO);
        assertThat(e.getMessage() + e.getCause()).doesNotContain(PAN).doesNotContain("MARIA SECRETA");
        assertThat(digitos(e.getMessage() + e.getCause())).doesNotContain(digitos(PAN));
        return e;
    }

    @Test
    void unErrorDelBcvNoLlevaElCuerpoRemotoEnLaExcepcion() {
        assertThat(OraculoDigitos.pasaLuhn(PAN)).isTrue();
        assertThat(DetectorPan.contienePan(PAN)).isTrue();
        for (HttpStatus estado : new HttpStatus[] {HttpStatus.INTERNAL_SERVER_ERROR, HttpStatus.BAD_REQUEST}) {
            BcvHttp b = bcv(withStatus(estado).body(CUERPO).contentType(MediaType.APPLICATION_JSON));
            assertThat(error(() -> b.tasas(DIA.minusDays(10), DIA)).getMessage()).contains("HTTP " + estado.value()).contains("serie de tasas");
            assertThat(error(b::tasaHoy).getMessage()).contains("HTTP " + estado.value()).contains("tasa del día");
            assertThat(error(() -> b.inflacionPb(2026, 10)).getMessage()).contains("HTTP " + estado.value()).contains("inflación");
        }
        BcvHttp ilegible = bcv(withSuccess("[{\"fecha\": " + PAN + "x", MediaType.APPLICATION_JSON));
        assertThat(error(() -> ilegible.tasas(DIA.minusDays(10), DIA)).getMessage()).contains("no se pudo leer");
        // el 404 de la inflación sigue siendo "sin dato"
        assertThat(bcv(withStatus(HttpStatus.NOT_FOUND).body(CUERPO)).inflacionPb(2026, 10)).isEmpty();
    }

    @Test
    void conElServicioDeTasasRealElResultadoNoCambiaYElLogNoLlevaElPan(CapturedOutput salida) throws Exception {
        TasaBcv ultima = new TasaBcv(DIA.minusDays(1), 3_013_700);
        Repositorio repo = mock(Repositorio.class);
        when(repo.tasaGuardada(any())).thenReturn(Optional.empty());
        when(repo.ultimaTasaHasta(any())).thenReturn(Optional.of(ultima));
        when(repo.tasasGuardadas(any(), any())).thenReturn(List.of(ultima));
        when(repo.inflacionGuardada(org.mockito.ArgumentMatchers.anyInt(), org.mockito.ArgumentMatchers.anyInt())).thenReturn(Optional.empty());
        Reloj reloj = mock(Reloj.class);
        when(reloj.hoy()).thenReturn(DIA);
        when(reloj.ahora()).thenReturn(OffsetDateTime.of(2026, 11, 27, 10, 0, 0, 0, java.time.ZoneOffset.ofHours(-4)));
        when(reloj.zona()).thenReturn(ZoneId.of("America/Caracas"));
        for (HttpStatus estado : new HttpStatus[] {HttpStatus.INTERNAL_SERVER_ERROR, HttpStatus.BAD_REQUEST}) {
            TasasApi tasas = servicioTasas(repo, bcv(withStatus(estado).body(CUERPO).contentType(MediaType.APPLICATION_JSON)), reloj);
            assertThat(tasas.tasaDe(DIA)).as("cae a la última tasa guardada").isEqualTo(ultima);
            assertThat(tasas.serie(DIA.minusDays(3), DIA)).containsExactly(ultima);
            assertThat(tasas.inflacionMensualPb(2026, 10)).isEmpty();
        }
        Consumer<String> contiene = t -> assertThat(salida.getAll()).contains(t);
        contiene.accept("No se pudo consultar el BCV para 2026-11-27: El BCV respondió HTTP 500 al consultar la serie de tasas");
        contiene.accept("No se pudo obtener la serie BCV: El BCV respondió HTTP 400");
        contiene.accept("No se pudo consultar la inflación 2026-10: El BCV respondió HTTP 500 al consultar la inflación");
        assertThat(salida.getAll()).doesNotContain(PAN).doesNotContain("MARIA SECRETA");
        assertThat(Arrays.stream(salida.getAll().split("\\R"))).noneMatch(l -> digitos(l).contains(digitos(PAN)));
    }

    /** {@code ServicioTasas} es de paquete (consolidacion.aplicacion): se construye por reflexión con sus dependencias reales o dobles. */
    private static TasasApi servicioTasas(Repositorio repo, BcvHttp bcv, Reloj reloj) throws Exception {
        Class<?> c = Class.forName("ve.impulsatech.ahorramas.consolidacion.aplicacion.ServicioTasas");
        var ctor = c.getDeclaredConstructor(Repositorio.class, ve.impulsatech.ahorramas.consolidacion.aplicacion.puerto.salida.PuertosConsolidacion.Bcv.class,
                Reloj.class, PlatformTransactionManager.class);
        ctor.setAccessible(true);
        return (TasasApi) ctor.newInstance(repo, bcv, reloj, mock(PlatformTransactionManager.class));
    }
}
