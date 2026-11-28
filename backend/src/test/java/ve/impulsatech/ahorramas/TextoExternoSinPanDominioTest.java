package ve.impulsatech.ahorramas;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;
import ve.impulsatech.ahorramas.cofre.dominio.MetaAhorro;
import ve.impulsatech.ahorramas.compartido.dominio.ErrorNegocio;
import ve.impulsatech.ahorramas.compartido.dominio.TextoNoConfiable;
import ve.impulsatech.ahorramas.identidad.dominio.Dispositivo;
import ve.impulsatech.ahorramas.identidad.dominio.Usuario;
import ve.impulsatech.ahorramas.perfilia.dominio.ClasificadorPerfil;
import ve.impulsatech.ahorramas.perfilia.dominio.ClasificadorPerfil.Clasificacion;
import ve.impulsatech.ahorramas.perfilia.dominio.ClasificadorPerfil.Rasgos;
import ve.impulsatech.ahorramas.perfilia.dominio.VerificadorExplicacion;
import ve.impulsatech.ahorramas.puntos.dominio.TransaccionPuntos;

/**
 * 2026-11-27-r02 · pruebas unitarias de dominio (U-2, U-3, U-4) de la depuración de texto externo (R-02). Los PAN son de prueba
 * públicos; su Luhn lo fija {@link SinPanIntegracionTest#pasaLuhn} (oráculo propio de la prueba, no el de producción).
 */
class TextoExternoSinPanDominioTest {

    static final OffsetDateTime AHORA = OffsetDateTime.of(2026, 11, 27, 10, 0, 0, 0, ZoneOffset.ofHours(-4));
    static final String MARCADOR = TextoNoConfiable.MARCADOR_PAN;

    /** U-2 (B1): el modelo del dispositivo con forma de PAN se reemplaza entero; uno legítimo queda intacto; el largo es ≤ 80. */
    @Test
    void elModeloDelDispositivoNoGuardaUnPan() {
        assertThat(SinPanIntegracionTest.pasaLuhn("371449635398431")).isTrue();
        assertThat(Dispositivo.nuevo(1, "h", "Android", "Pixel 3714 496353 98431", AHORA).modelo()).isEqualTo(MARCADOR);
        assertThat(Dispositivo.nuevo(1, "h", "Android", "Pixel 371449635398431", AHORA).modelo()).isEqualTo(MARCADOR);
        assertThat(Dispositivo.nuevo(1, "h", "Android", "Pixel 8", AHORA).modelo()).isEqualTo("Pixel 8");
        assertThat(Dispositivo.nuevo(1, "h", "Android", "  Ahorra+ Android  ", AHORA).modelo()).isEqualTo("Ahorra+ Android");
        assertThat(Dispositivo.nuevo(1, "h", "Android", null, AHORA).modelo()).isEqualTo("desconocido");
        assertThat(Dispositivo.nuevo(1, "h", "Android", "   ", AHORA).modelo()).isEqualTo("desconocido");
        assertThat(Dispositivo.nuevo(1, "h", "Android", "\r\n\u0000", AHORA).modelo()).as("solo caracteres de control").isEqualTo("desconocido");
        assertThat(Dispositivo.nuevo(1, "h", "Android", "Pixel\r\n8", AHORA).modelo()).as("sin CR/LF").isEqualTo("Pixel8");
        assertThat(Dispositivo.nuevo(1, "h", "Android", "M".repeat(200), AHORA).modelo()).hasSize(Dispositivo.MAX_MODELO);
        // el PAN más allá del carácter 80 tampoco se guarda (paraEvidencia mira también el texto entero)
        assertThat(Dispositivo.nuevo(1, "h", "Android", "M".repeat(79) + " 4111111111111111", AHORA).modelo()).isEqualTo(MARCADOR);
    }

    /** U-3 (B2): el nombre de la meta con forma de PAN se reemplaza entero; las validaciones de vacío y largo siguen iguales. */
    @Test
    void elNombreDeLaMetaNoGuardaUnPan() {
        LocalDate objetivo = AHORA.toLocalDate().plusDays(100);
        assertThat(SinPanIntegracionTest.pasaLuhn("4242424242424242")).isTrue();
        assertThat(MetaAhorro.crear(1, "Tarjeta 4242424242424242", "viaje", 30_000, objetivo, "diaria", AHORA).nombre()).isEqualTo(MARCADOR);
        assertThat(MetaAhorro.crear(1, "Tarjeta 4242 4242 4242 4242", "viaje", 30_000, objetivo, "diaria", AHORA).nombre()).isEqualTo(MARCADOR);
        assertThat(MetaAhorro.crear(1, "  Viaje en marzo ", "viaje", 30_000, objetivo, "diaria", AHORA).nombre()).isEqualTo("Viaje en marzo");
        assertThat(MetaAhorro.crear(1, "Regalo de diciembre 2026", "otro", 30_000, objetivo, "diaria", AHORA).nombre())
                .isEqualTo("Regalo de diciembre 2026");
        assertThat(MetaAhorro.crear(1, "x".repeat(60), "otro", 30_000, objetivo, "diaria", AHORA).nombre()).hasSize(60);
        for (String invalido : new String[] {null, "", "   ", "x".repeat(61), "\u0000\u0001"}) {
            assertThatThrownBy(() -> MetaAhorro.crear(1, invalido, "viaje", 30_000, objetivo, "diaria", AHORA)).as("%s", invalido)
                    .isInstanceOf(ErrorNegocio.class).hasMessageContaining("máximo 60 caracteres");
        }
    }

    /**
     * U-4 (A12, R-23): el texto del LLM con un PAN no es fiel (cualquier número no soportado falla cerrado), así que se usa la
     * explicación de respaldo y el texto del LLM nunca llega a {@code perfilia.recomendacion}.
     */
    @Test
    void unTextoDelLlmConUnPanNoEsFiel() {
        Rasgos r = new Rasgos("proteger", 6, "baja", "R3", 1_000, 1);
        Clasificacion c = ClasificadorPerfil.clasificar(r);
        String respaldo = ClasificadorPerfil.explicacionRespaldo(c, r);
        assertThat(VerificadorExplicacion.verificar(c, r, respaldo).fiel()).as("control: el respaldo es fiel").isTrue();
        for (String pan : new String[] {"4111 1111 1111 1111", "4111111111111111", "4111-1111-1111-1111"}) {
            var v = VerificadorExplicacion.verificar(c, r, respaldo + " Tu tarjeta " + pan + " queda registrada.");
            assertThat(v.fiel()).as(pan).isFalse();
            assertThat(v.hallazgos()).as(pan).isNotEmpty();
        }
    }

    // ------------------------------------------------------------------------------------------ ronda 2 (Fase E)

    /** PAN de prueba públicos de la ronda 2 (distintos de los 14 de la ronda 1); Luhn propio de la prueba y visibles por el detector. */
    static final String PAN_U6_META = "6331 1019 9999 0016";
    static final String PAN_U6_ASIENTO = "3852 0000 0232 37";
    static final String PAN_U7_NOMBRE = "3787 344936 71000";

    @Test
    void losEstimulosDeLaRonda2SonPanesQueElDetectorVe() {
        assertThat(List.of(PAN_U6_META, PAN_U6_ASIENTO, PAN_U7_NOMBRE)).allSatisfy(p -> {
            assertThat(SinPanIntegracionTest.pasaLuhn(p.replaceAll("[^0-9]", ""))).as("Luhn propio · %s", p).isTrue();
            assertThat(ve.impulsatech.ahorramas.compartido.dominio.DetectorPan.contienePan(p)).as("detector · %s", p).isTrue();
        });
    }

    /**
     * U-6 (E-1, X-01): el constructor canónico de {@link MetaAhorro} (el que usa la hidratación desde la BD) depura el nombre, y la
     * fábrica del asiento de puntos depura la descripción (la guarda del ledger append-only, R-10). Lo legítimo queda intacto.
     */
    @Test
    void laMetaHidratadaYElAsientoDePuntosNoLlevanUnPan() {
        LocalDate objetivo = AHORA.toLocalDate().plusDays(100);
        // la forma de PersistenciaCofreJdbc.mapMeta: constructor canónico con el nombre tal cual viene de la fila
        MetaAhorro legada = new MetaAhorro(7L, 1, "Tarjeta " + PAN_U6_META, "viaje", 30_000, objetivo, "diaria", AHORA, "activa", null);
        assertThat(legada.nombre()).isEqualTo(MARCADOR);
        assertThat(legada.cambiarEstatus("pausada", AHORA).nombre()).as("las copias también").isEqualTo(MARCADOR);
        assertThat(legada.cerrar("cumplida", AHORA).nombre()).isEqualTo(MARCADOR);
        assertThat(new MetaAhorro(7L, 1, "Viaje en marzo", "viaje", 30_000, objetivo, "diaria", AHORA, "activa", null).nombre())
                .isEqualTo("Viaje en marzo");
        assertThat(new MetaAhorro(7L, 1, null, "viaje", 30_000, objetivo, "diaria", AHORA, "activa", null).nombre()).isNull();
        // idempotente: crear() ya depuró y el constructor no cambia nada
        assertThat(MetaAhorro.crear(1, "Tarjeta " + PAN_U6_META, "viaje", 30_000, objetivo, "diaria", AHORA).nombre()).isEqualTo(MARCADOR);
        assertThat(MetaAhorro.crear(1, " Viaje 2027 ", "viaje", 30_000, objetivo, "diaria", AHORA).nombre()).isEqualTo("Viaje 2027");

        TransaccionPuntos conPan = TransaccionPuntos.transferencia(1, 2, 10, "meta", "Aporte de $3,00 a «Tarjeta " + PAN_U6_ASIENTO + "»",
                "aporte:1", AHORA);
        assertThat(conPan.descripcion()).isEqualTo(MARCADOR);
        for (String legitima : new String[] {"Aporte de $999.999,99 a «Viaje 2027»", "Bono de racha x1,5", "Pago puntual de tu TDC",
                "¡Meta cumplida! «Fondo de emergencia»", "Canje: Café en Valencia"}) {
            assertThat(TransaccionPuntos.transferencia(1, 2, 10, "meta", legitima, "k", AHORA).descripcion()).as(legitima).isEqualTo(legitima);
        }
        assertThat(TransaccionPuntos.transferencia(1, 2, 10, "meta", null, "k", AHORA).descripcion()).isNull();
        assertThat(TransaccionPuntos.transferencia(1, 2, 10, "meta", "x".repeat(250), "k", AHORA).descripcion())
                .hasSize(TransaccionPuntos.MAX_DESCRIPCION);
    }

    /** U-7 (E-4, X-04): los cuatro nombres del titular con forma de PAN se reemplazan por el marcador; los nombres reales quedan intactos. */
    @Test
    void losNombresDelTitularNoGuardanUnPan() {
        LocalDate nacimiento = LocalDate.of(1995, 4, 12);
        Usuario conPan = Usuario.nuevo("V", 12_345_678, PAN_U7_NOMBRE, "Tarjeta " + PAN_U7_NOMBRE, "Pérez " + PAN_U7_NOMBRE, PAN_U7_NOMBRE,
                nacimiento, "maria@correo.com", "04141234567", 123_456_789L, AHORA);
        assertThat(List.of(conPan.primerNombre(), conPan.segundoNombre(), conPan.primerApellido(), conPan.segundoApellido()))
                .containsOnly(MARCADOR);
        Usuario real = Usuario.nuevo("V", 12_345_678, " María José ", "D'Angelo", "Pérez-Rojas", "Ñañez", nacimiento, "maria@correo.com",
                "04141234567", 123_456_789L, AHORA);
        assertThat(List.of(real.primerNombre(), real.segundoNombre(), real.primerApellido(), real.segundoApellido()))
                .containsExactly("María José", "D'Angelo", "Pérez-Rojas", "Ñañez");
        Usuario opcionales = Usuario.nuevo("V", 12_345_678, "María", "  ", "Pérez", "\u0000", nacimiento, "maria@correo.com",
                "04141234567", 123_456_789L, AHORA);
        assertThat(opcionales.segundoNombre()).as("vacío ⇒ null").isNull();
        assertThat(opcionales.segundoApellido()).as("solo caracteres de control ⇒ null").isNull();
        assertThat(Usuario.nuevo("V", 12_345_678, "M".repeat(80), null, "Pérez", null, nacimiento, "maria@correo.com", "04141234567",
                123_456_789L, AHORA).primerNombre()).hasSize(Usuario.MAX_NOMBRE);
        // los mensajes de validación no cambian; un obligatorio que solo trae caracteres de control recibe la misma validación
        for (String[] invalido : new String[][] {{null, "Pérez"}, {"  ", "Pérez"}, {"María", ""}, {"\u0001\u0002", "Pérez"},
                {"María", "\r\n"}}) {
            assertThatThrownBy(() -> Usuario.nuevo("V", 12_345_678, invalido[0], null, invalido[1], null, nacimiento, "maria@correo.com",
                    "04141234567", 123_456_789L, AHORA)).as("%s / %s", invalido[0], invalido[1])
                    .isInstanceOf(ErrorNegocio.class).hasMessage("Nombre y apellido son obligatorios");
        }
    }
}
