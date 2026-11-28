package ve.impulsatech.ahorramas.backoffice.adaptador.entrada.eventos;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;
import ve.impulsatech.ahorramas.backoffice.aplicacion.ServicioBackoffice;
import ve.impulsatech.ahorramas.identidad.api.EventosIdentidad.KycResuelto;
import ve.impulsatech.ahorramas.pagos.api.EventosPagos.ArchivoLiquidacionRechazado;
import ve.impulsatech.ahorramas.pagos.api.EventosPagos.DiferenciaConciliacion;
import ve.impulsatech.ahorramas.pagos.api.EventosPagos.PagoSolicitado;

/** Monitoreo de cumplimiento: casos por diferencias de conciliación y alertas AML. */
@Component
class OyentesBackoffice {

    private final ServicioBackoffice backoffice;

    OyentesBackoffice(ServicioBackoffice backoffice) {
        this.backoffice = backoffice;
    }

    @ApplicationModuleListener
    void alDetectarDiferencia(DiferenciaConciliacion e) {
        backoffice.abrirCasoPorDiferencia(e);
    }

    @ApplicationModuleListener
    void alRechazarArchivoDeLiquidacion(ArchivoLiquidacionRechazado e) {
        backoffice.abrirCasoPorArchivoEnCuarentena(e);
    }

    @ApplicationModuleListener
    void alSolicitarPago(PagoSolicitado e) {
        backoffice.monitorearPago(e);
    }

    @ApplicationModuleListener
    void alResolverKyc(KycResuelto e) {
        // 2026-11-27-r02 ronda 2 (E-2): el indicador estructurado decide; un evento viejo (sin el campo) llega con null y vale el texto
        if (!e.aprobado() || Boolean.TRUE.equals(e.coincideListaSanciones())) {
            backoffice.alertaPorKyc(e.idUsuario(), e.coincideListaSanciones(), e.motivo());
        }
    }

    /** Operadores de demostración (SSO simulado). Clave "demo". Solo en modo demo. */
    @Component
    @ConditionalOnProperty(name = "ahorra.demo.habilitado", havingValue = "true")
    static class OperadoresDemo implements ApplicationRunner {
        private final ServicioBackoffice backoffice;

        OperadoresDemo(ServicioBackoffice backoffice) {
            this.backoffice = backoffice;
        }

        @Override
        public void run(ApplicationArguments args) {
            backoffice.sembrarOperador("Sofía", "Rivas", "soporte@ahorramas.test", "soporte", "demo");
            backoffice.sembrarOperador("Carlos", "Mendoza", "conciliacion@ahorramas.test", "conciliacion", "demo");
            backoffice.sembrarOperador("Valentina", "Ortega", "cumplimiento@ahorramas.test", "oficial_cumpl", "demo");
            backoffice.sembrarOperador("Admin", "Ahorra", "admin@ahorramas.test", "admin", "demo");
        }
    }
}
