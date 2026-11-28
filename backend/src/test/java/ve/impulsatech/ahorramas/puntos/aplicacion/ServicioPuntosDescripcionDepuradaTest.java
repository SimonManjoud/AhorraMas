package ve.impulsatech.ahorramas.puntos.aplicacion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import ve.impulsatech.ahorramas.compartido.auditoria.Auditoria;
import ve.impulsatech.ahorramas.compartido.dominio.Reloj;
import ve.impulsatech.ahorramas.compartido.dominio.TextoNoConfiable;
import ve.impulsatech.ahorramas.puntos.api.EventosPuntos.PuntosAcreditados;
import ve.impulsatech.ahorramas.puntos.aplicacion.puerto.salida.RepositorioPuntos;
import ve.impulsatech.ahorramas.puntos.dominio.Niveles.Nivel;
import ve.impulsatech.ahorramas.puntos.dominio.TransaccionPuntos;
import ve.impulsatech.ahorramas.soporte.OraculoDigitos;

/**
 * 2026-11-27-r02 ronda 2 (E-1.2, X-01): {@code ServicioPuntos.acreditar} inserta el asiento construido por
 * {@code TransaccionPuntos.transferencia} (la guarda del ledger) y publica {@link PuntosAcreditados} con la descripción DEL ASIENTO, no
 * con el parámetro. {@code PuntosAcreditados} no tiene oyentes (no llega al outbox), así que esto se fija aquí, sin BD: un llamador con
 * la descripción cruda (p. ej. un {@code AporteRegistrado} en vuelo) no lleva el PAN ni al asiento ni al evento.
 */
class ServicioPuntosDescripcionDepuradaTest {

    /** PAN de prueba público (Visa de Stripe), distinto de los de la ronda 1. */
    static final String PAN = "4000 0000 0000 3220";
    static final OffsetDateTime AHORA = OffsetDateTime.of(2026, 11, 27, 10, 0, 0, 0, ZoneOffset.ofHours(-4));

    @Test
    void elEventoLlevaLaDescripcionDelAsientoYaDepurada() {
        assertThat(OraculoDigitos.pasaLuhn(PAN)).isTrue();
        RepositorioPuntos repo = mock(RepositorioPuntos.class);
        Nivel bronce = new Nivel(1, "Bronce", 0, 1);
        when(repo.existeClave(any())).thenReturn(false);
        when(repo.cuentaSistema()).thenReturn(1L);
        when(repo.cuentaUsuario(anyLong(), any())).thenReturn(2L);
        when(repo.niveles()).thenReturn(List.of(bronce));
        when(repo.nivelVigente(anyLong())).thenReturn(Optional.of(new RepositorioPuntos.NivelVigente(bronce, AHORA)));
        Reloj reloj = mock(Reloj.class);
        when(reloj.ahora()).thenReturn(AHORA);
        ApplicationEventPublisher eventos = mock(ApplicationEventPublisher.class);
        var servicio = new ServicioPuntos(repo, reloj, mock(Auditoria.class), eventos);

        servicio.acreditarDesdeSistema(7, 30, "meta", "Aporte de $3,00 a «Tarjeta " + PAN + "»", "aporte:1");
        servicio.acreditarDesdeSistema(7, 30, "meta", "Aporte de $3,00 a «Viaje en marzo»", "aporte:2");

        ArgumentCaptor<TransaccionPuntos> asientos = ArgumentCaptor.forClass(TransaccionPuntos.class);
        verify(repo, org.mockito.Mockito.times(2)).registrar(asientos.capture());
        assertThat(asientos.getAllValues()).extracting(TransaccionPuntos::descripcion)
                .containsExactly(TextoNoConfiable.MARCADOR_PAN, "Aporte de $3,00 a «Viaje en marzo»");
        ArgumentCaptor<Object> publicados = ArgumentCaptor.forClass(Object.class);
        verify(eventos, org.mockito.Mockito.times(2)).publishEvent(publicados.capture());
        assertThat(publicados.getAllValues()).map(e -> ((PuntosAcreditados) e).descripcion())
                .containsExactly(TextoNoConfiable.MARCADOR_PAN, "Aporte de $3,00 a «Viaje en marzo»");
        assertThat(OraculoDigitos.digitos(publicados.getAllValues().toString() + asientos.getAllValues()))
                .doesNotContain(OraculoDigitos.digitos(PAN));
    }
}
