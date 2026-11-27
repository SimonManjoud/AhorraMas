package ve.impulsatech.ahorramas.pagos.aplicacion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.transaction.support.TransactionTemplate;
import ve.impulsatech.ahorramas.compartido.auditoria.Auditoria;
import ve.impulsatech.ahorramas.compartido.dominio.ErrorNegocio;
import ve.impulsatech.ahorramas.compartido.dominio.Reloj;
import ve.impulsatech.ahorramas.consolidacion.api.CuentasApi;
import ve.impulsatech.ahorramas.pagos.aplicacion.puerto.salida.PuertosPagos.EmisorTarjetas;
import ve.impulsatech.ahorramas.pagos.aplicacion.puerto.salida.PuertosPagos.Repositorio;
import ve.impulsatech.ahorramas.pagos.aplicacion.puerto.salida.PuertosPagos.Suiche;

/**
 * Seguridad ronda 3 · C-14 (Codex H-04, PCI: sin datos de tarjeta en los logs): cuando leer las tarjetas de un emisor falla, el
 * WARN nombra la institución y la clase del fallo, nunca el mensaje libre de la excepción (que con {@code RestClient} trae el cuerpo
 * de la respuesta remota). Un {@link ErrorNegocio} sí se registra: su texto es propio del núcleo.
 */
@ExtendWith(OutputCaptureExtension.class)
class ServicioTarjetasSinDatosRemotosEnLogTest {

    static final String MARCADOR = "4111111111111111";

    private static ServicioTarjetas servicio(EmisorTarjetas emisor) {
        Repositorio repo = mock(Repositorio.class);
        when(repo.tarjetas(anyLong())).thenReturn(List.of());
        CuentasApi cuentas = mock(CuentasApi.class);
        when(cuentas.accesosBancos(anyLong())).thenReturn(List.of(new CuentasApi.AccesoBanco(2, "0902", "Banco Orinoco", "token")));
        return new ServicioTarjetas(repo, emisor, mock(Suiche.class), cuentas, mock(Reloj.class), mock(Auditoria.class), mock(TransactionTemplate.class));
    }

    @Test
    void elMensajeLibreDeUnaExcepcionDelEmisorNoLlegaAlLog(CapturedOutput salida) {
        EmisorTarjetas emisor = (codigo, token) -> {
            throw new IllegalStateException("500 Internal Server Error: \"{\"pan\":\"" + MARCADOR + "\",\"titular\":\"MARIA SECRETA\"}\"");
        };
        assertThat(servicio(emisor).tarjetas(7)).isEmpty();
        assertThat(salida.getAll()).contains("No se pudieron leer las tarjetas de 0902").contains("IllegalStateException")
                .doesNotContain(MARCADOR).doesNotContain("MARIA SECRETA");
    }

    @Test
    void unErrorNegocioDelAdaptadorSiSeRegistraPorqueSuTextoEsPropio(CapturedOutput salida) {
        EmisorTarjetas emisor = (codigo, token) -> {
            throw ErrorNegocio.servicioExterno("El emisor 0902 respondió HTTP 500 al leer las tarjetas");
        };
        servicio(emisor).tarjetas(7);
        assertThat(salida.getAll()).contains("respondió HTTP 500");
    }
}
