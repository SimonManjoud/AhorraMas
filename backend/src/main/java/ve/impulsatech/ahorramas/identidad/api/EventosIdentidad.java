package ve.impulsatech.ahorramas.identidad.api;

import java.time.OffsetDateTime;

/** Eventos de dominio publicados por Identidad (se persisten en el registro de eventos = outbox). */
public final class EventosIdentidad {

    private EventosIdentidad() {
    }

    public record UsuarioRegistrado(long idUsuario, OffsetDateTime fechaHora) {
    }

    /**
     * 2026-11-27-r02 ronda 2 (E-2, X-02): {@code coincideListaSanciones} es el hecho ESTRUCTURADO del proveedor KYC y la fuente de la
     * alerta AML-04-LISTAS (el {@code motivo} puede llegar como {@code [omitido: forma de PAN]}). Va al final y en tipo envuelto: un
     * evento serializado antes de este campo (en vuelo en el outbox) se lee con {@code null}, y entonces la regla vuelve al texto.
     */
    public record KycResuelto(long idUsuario, boolean aprobado, String motivo, Boolean coincideListaSanciones) {
    }

    public record DispositivoRegistrado(long idUsuario, long idDispositivo, String modelo, boolean primerDispositivo) {
    }

    public record DispositivoRevocado(long idUsuario, long idDispositivo, String motivo) {
    }

    /** Se envió un OTP (el código nunca viaja en el evento). */
    public record OtpEnviado(long idUsuario, String proposito) {
    }
}
