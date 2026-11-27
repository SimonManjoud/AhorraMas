package ve.impulsatech.ahorramas.perfilia.adaptador.salida.externos;

import org.springframework.web.client.RestClient;
import ve.impulsatech.ahorramas.perfilia.aplicacion.puerto.salida.PuertosPerfil.RedactorExplicaciones;

/**
 * Solo pruebas: expone el adaptador REAL {@link RedactorLlmHttp} (package-private) apuntando a una URL dada,
 * para que los arneses de evaluación llamen al simulador vivo sin reimplementar el payload.
 */
public final class RedactorLlmParaEvaluacion {

    private RedactorLlmParaEvaluacion() {
    }

    public static RedactorExplicaciones contra(String urlBase) {
        return new RedactorLlmHttp(RestClient.builder().baseUrl(urlBase).build());
    }
}
