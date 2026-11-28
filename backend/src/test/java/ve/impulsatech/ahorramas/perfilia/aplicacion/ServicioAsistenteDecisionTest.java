package ve.impulsatech.ahorramas.perfilia.aplicacion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import ve.impulsatech.ahorramas.cofre.api.CofreApi;
import ve.impulsatech.ahorramas.compartido.auditoria.Auditoria;
import ve.impulsatech.ahorramas.compartido.dominio.ErrorNegocio;
import ve.impulsatech.ahorramas.compartido.dominio.Reloj;
import ve.impulsatech.ahorramas.consolidacion.api.CuentasApi;
import ve.impulsatech.ahorramas.identidad.api.UsuariosApi;
import ve.impulsatech.ahorramas.perfilia.aplicacion.puerto.salida.PuertosPerfil.RedactorExplicaciones;
import ve.impulsatech.ahorramas.perfilia.aplicacion.puerto.salida.PuertosPerfil.Recomendacion;
import ve.impulsatech.ahorramas.perfilia.aplicacion.puerto.salida.PuertosPerfil.Repositorio;

/** Ronda 2 · C-02 (iii): si el compare-and-set pierde, el caso de uso responde CONFLICTO y no crea ninguna regla. */
class ServicioAsistenteDecisionTest {

    static final OffsetDateTime AHORA = OffsetDateTime.of(2026, 11, 27, 10, 0, 0, 0, ZoneId.of("America/Caracas").getRules()
            .getOffset(java.time.Instant.parse("2026-11-27T14:00:00Z")));

    private final Repositorio repo = mock(Repositorio.class);
    private final CofreApi cofre = mock(CofreApi.class);
    private final Auditoria auditoria = mock(Auditoria.class);
    private final Reloj reloj = mock(Reloj.class);
    private final ServicioAsistente servicio = new ServicioAsistente(repo, mock(RedactorExplicaciones.class), mock(CuentasApi.class), cofre,
            mock(UsuariosApi.class), reloj, auditoria);

    private void propuestaVigente() {
        when(reloj.ahora()).thenReturn(AHORA);
        when(repo.recomendacion(5L)).thenReturn(Optional.of(new Recomendacion(5L, 1L, "conservador", AHORA.minusHours(1), "texto", "propuesta",
                List.of(), "pct_ingreso", 800L, "reglas-1.2 / sim-llm-1.0")));
    }

    @Test
    void siOtraDecisionGanoElCompareAndSetSeRespondeConflictoSinCrearRegla() {
        propuestaVigente();
        when(repo.decidir(eq(5L), anyString(), any(), any())).thenReturn(false);
        assertThatThrownBy(() -> servicio.decidir(1L, 5L, true, true, 9L)).isInstanceOf(ErrorNegocio.class)
                .satisfies(e -> assertThat(((ErrorNegocio) e).codigo()).isEqualTo("CONFLICTO"));
        verify(cofre, never()).crearReglaAprobada(anyLong(), anyLong(), anyString(), anyLong(), any());
        verifyNoInteractions(auditoria);
    }

    @Test
    void elRechazoPerdedorTampocoRegistraDecision() {
        propuestaVigente();
        when(repo.decidir(eq(5L), eq("rechazada"), any(), any())).thenReturn(false);
        assertThatThrownBy(() -> servicio.decidir(1L, 5L, false, true, null)).isInstanceOf(ErrorNegocio.class);
        verifyNoInteractions(cofre, auditoria);
    }

    @Test
    void laExpiracionTambienUsaElCompareAndSet() {
        when(reloj.ahora()).thenReturn(AHORA);
        when(repo.recomendacion(5L)).thenReturn(Optional.of(new Recomendacion(5L, 1L, "conservador", AHORA.minusDays(8), "texto", "propuesta",
                List.of(), "pct_ingreso", 800L, "reglas-1.2 / sim-llm-1.0")));
        when(repo.decidir(eq(5L), eq("expirada"), any(), any())).thenReturn(false);
        assertThatThrownBy(() -> servicio.decidir(1L, 5L, true, true, 9L)).isInstanceOf(ErrorNegocio.class);
        verifyNoInteractions(cofre);
    }

    @Test
    void siElCompareAndSetGanaSeCreaLaReglaDespuesDeLaTransicion() {
        propuestaVigente();
        when(repo.decidir(eq(5L), eq("aceptada"), any(), any())).thenReturn(true);
        var r = servicio.decidir(1L, 5L, true, true, 9L);
        assertThat(r.estatus()).isEqualTo("aceptada");
        var orden = org.mockito.Mockito.inOrder(repo, cofre);
        orden.verify(repo).decidir(eq(5L), eq("aceptada"), any(), any());
        orden.verify(cofre).crearReglaAprobada(1L, 9L, "pct_ingreso", 800L, 5L);
    }
}
