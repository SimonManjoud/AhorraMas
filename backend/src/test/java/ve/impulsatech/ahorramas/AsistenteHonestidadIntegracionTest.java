package ve.impulsatech.ahorramas;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import ve.impulsatech.ahorramas.soporte.PruebaIntegracion;

/**
 * R4 · Honestidad de la versión y del aviso de la IA (decisión U-01, migración V11): no existe un modelo
 * entrenado; el perfil sale de reglas versionadas y el LLM simulado solo redacta.
 */
class AsistenteHonestidadIntegracionTest extends PruebaIntegracion {

    @Test
    void laVersionYElAvisoDescribenLoQueRealmenteHay() {
        UsuarioPrueba u = usuarioConBancos();
        var ev = u.api().post("/api/v1/perfil/evaluaciones", Map.of("objetivoPrincipal", "crecer", "horizonteMeses", 36, "toleranciaRiesgo", "alta"));
        assertThat(ev.status()).as("evaluación: %s", ev.cuerpo()).isEqualTo(200);
        assertThat(ev.texto("recomendacion.versionModelo")).isEqualTo("reglas-1.2 / sim-llm-1.0");
        assertThat(ev.texto("recomendacion.disclaimer")).doesNotContainIgnoringCase("entrenado").contains("no constituye asesoría")
                .contains("Simulación informativa");
        assertThat(((Map<?, ?>) u.api().get("/api/v1/recomendaciones").lista().getFirst()).get("versionModelo"))
                .isEqualTo("reglas-1.2 / sim-llm-1.0");
    }

    @Test
    void hayUnaSolaVersionActivaYLaAnteriorQuedaRetirada() {
        List<Map<String, Object>> versiones = jdbc.sql("SELECT version_modelo, estatus FROM perfilia.version_modelo_ia ORDER BY id_version")
                .query((rs, i) -> Map.<String, Object>of("modelo", rs.getString(1), "estatus", rs.getString(2))).list();
        assertThat(versiones).filteredOn(v -> "activa".equals(v.get("estatus"))).extracting(v -> v.get("modelo")).containsExactly("sim-llm-1.0");
        assertThat(versiones).filteredOn(v -> "modelo-0.3".equals(v.get("modelo"))).extracting(v -> v.get("estatus")).containsExactly("retirada");
    }
}
