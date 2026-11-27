package ve.impulsatech.ahorramas;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import ve.impulsatech.ahorramas.cofre.api.CofreApi;
import ve.impulsatech.ahorramas.cofre.aplicacion.puerto.salida.RepositorioCofre;
import ve.impulsatech.ahorramas.puntos.aplicacion.puerto.salida.RepositorioPuntos;
import ve.impulsatech.ahorramas.soporte.PruebaIntegracion;

/**
 * U-10 (CP-ISO-08): las sentencias que antes se armaban concatenando texto ({@code PersistenciaCofreJdbc.reglasActivas*} y
 * {@code PersistenciaPuntosJdbc.cuenta*}) ahora son literales. Esta prueba fija su comportamiento sobre PostgreSQL real:
 * filtros correctos de reglas activas y alta idempotente de cuentas de puntos (una por dueño, R-20), incluido el camino
 * {@code fijo_quincenal} y la cuenta de comercio, que ninguna otra prueba de integración recorría.
 */
class PersistenciaSqlLiteralIntegracionTest extends PruebaIntegracion {

    @Autowired
    RepositorioCofre cofre;
    @Autowired
    RepositorioPuntos puntos;
    @Autowired
    CofreApi cofreApi;

    private long meta(UsuarioPrueba u, String nombre) {
        var r = u.api().post("/api/v1/metas", Map.of("nombre", nombre, "categoria", "viaje", "montoObjetivoUsdCts", 30_000,
                "fechaObjetivo", LocalDate.now().plusMonths(4).toString(), "frecuenciaCuota", "semanal"));
        assertThat(r.status()).as("meta: %s", r.cuerpo()).isEqualTo(201);
        return r.largo("idMeta");
    }

    @Test
    void lasReglasActivasSeFiltranPorUsuarioYPorTipoComoAntes() {
        UsuarioPrueba u = usuarioConBancos();
        UsuarioPrueba otro = usuarioConBancos();
        u.api().conStepUp(stepUp(u, false));
        otro.api().conStepUp(stepUp(otro, false));
        long m1 = meta(u, "Meta quincenal");
        long m2 = meta(u, "Meta ingreso");
        long mOtro = meta(otro, "Meta del otro");
        long quincenal = u.api().post("/api/v1/metas/" + m1 + "/reglas", Map.of("tipo", "fijo_quincenal", "montoFijoUsdCts", 2_500)).largo("idRegla");
        long pct = u.api().post("/api/v1/metas/" + m2 + "/reglas", Map.of("tipo", "pct_ingreso", "porcentajePb", 1_000)).largo("idRegla");
        long quincenalOtro = otro.api().post("/api/v1/metas/" + mOtro + "/reglas", Map.of("tipo", "fijo_quincenal", "montoFijoUsdCts", 1_000))
                .largo("idRegla");
        long pausada = u.api().post("/api/v1/metas/" + m1 + "/reglas", Map.of("tipo", "redondeo", "multiploRedondeoCts", 10_000)).largo("idRegla");
        assertThat(u.api().patch("/api/v1/reglas/" + pausada, Map.of("estatus", "pausada")).status()).isEqualTo(200);
        // regla ACTIVA sobre una meta PAUSADA: la excluye el filtro m.estatus = 'activa' (no el de la regla)
        long mPausada = meta(u, "Meta pausada");
        long reglaDeMetaPausada = u.api().post("/api/v1/metas/" + mPausada + "/reglas", Map.of("tipo", "fijo_quincenal", "montoFijoUsdCts", 700))
                .largo("idRegla");
        assertThat(u.api().patch("/api/v1/metas/" + mPausada, Map.of("estatus", "pausada")).status()).isEqualTo(200);
        // Fase E (E-1): regla fijo_quincenal PAUSADA sobre una meta ACTIVA (m2; en m1 chocaría con regla_vigente_uk, V6:44).
        // Solo la excluye el filtro r.estatus = 'activa' de la consulta por tipo.
        long quincenalPausada = u.api().post("/api/v1/metas/" + m2 + "/reglas", Map.of("tipo", "fijo_quincenal", "montoFijoUsdCts", 900))
                .largo("idRegla");
        assertThat(u.api().patch("/api/v1/reglas/" + quincenalPausada, Map.of("estatus", "pausada")).status()).isEqualTo(200);
        // E-2: el orden se afirma (containsExactly / isSorted), pero quitar el ORDER BY no se detecta de forma estable en tablas
        // pequeñas (límite declarado en 2026-11-26-s3-sql-cambios.md, Ronda 2).

        var deUsuario = cofre.reglasActivasDeUsuario(u.idUsuario());
        // ORDER BY r.id_regla; sin la regla pausada ni la de la meta pausada
        assertThat(deUsuario).extracting(r -> r.regla().idRegla()).containsExactly(quincenal, pct);
        assertThat(deUsuario).allSatisfy(r -> assertThat(r.meta().idUsuario()).isEqualTo(u.idUsuario()));
        assertThat(deUsuario).allSatisfy(r -> assertThat(r.meta().estatus()).isEqualTo("activa"));

        var porTipo = cofre.reglasActivasPorTipo("fijo_quincenal");
        assertThat(porTipo).extracting(r -> r.regla().idRegla()).contains(quincenal, quincenalOtro)
                .doesNotContain(pct, pausada, reglaDeMetaPausada, quincenalPausada);
        assertThat(porTipo).allSatisfy(r -> assertThat(r.regla().tipo()).isEqualTo("fijo_quincenal"));
        assertThat(porTipo).extracting(r -> r.regla().idRegla()).isSorted();
        // un valor con caracteres SQL viaja como parámetro y no altera la sentencia
        assertThat(cofre.reglasActivasPorTipo("fijo_quincenal' OR '1'='1")).isEmpty();
    }

    /**
     * Fase E (E-1, opcional recomendado): el efecto en el ledger, no solo la consulta. El cierre de un día 15 ejecuta las reglas
     * quincenales ({@code ServicioReglas.ejecutarQuincenales}, que no vuelve a mirar el estatus): la regla activa aporta una vez
     * (idempotente por {@code clave_origen}, R-13) y la pausada no escribe nada en el ledger append-only del cofre (R-10).
     * Se usa un día 15 PASADO: el cierre de racha, cuotas y metas vencidas no tiene nada que hacer en esa fecha.
     */
    @Test
    void unaReglaQuincenalPausadaNoEscribeEnElLedgerDelCofre() {
        UsuarioPrueba u = usuarioConBancos();
        u.api().conStepUp(stepUp(u, false));
        long mActiva = meta(u, "Meta con quincenal activa");
        long mConPausada = meta(u, "Meta con quincenal pausada");
        long activa = u.api().post("/api/v1/metas/" + mActiva + "/reglas", Map.of("tipo", "fijo_quincenal", "montoFijoUsdCts", 1_500)).largo("idRegla");
        long pausada = u.api().post("/api/v1/metas/" + mConPausada + "/reglas", Map.of("tipo", "fijo_quincenal", "montoFijoUsdCts", 1_100))
                .largo("idRegla");
        assertThat(u.api().patch("/api/v1/reglas/" + pausada, Map.of("estatus", "pausada")).status()).isEqualTo(200);
        LocalDate dia15 = LocalDate.of(2025, 1, 15);

        cofreApi.cerrarDia(dia15);
        cofreApi.cerrarDia(dia15);   // reintento del worker: no duplica

        assertThat(aportesConClave("regla:" + activa + ":q:" + dia15)).as("la regla activa aporta una sola vez").isEqualTo(1);
        assertThat(aportesConClave("regla:" + pausada + ":q:" + dia15)).as("la regla pausada no escribe en el ledger").isZero();
        assertThat(jdbc.sql("SELECT COUNT(*) FROM cofre.aporte WHERE id_regla = :r").param("r", pausada).query(Long.class).single()).isZero();
        assertThat(jdbc.sql("SELECT monto_usd_cts FROM cofre.aporte WHERE clave_origen = :k").param("k", "regla:" + activa + ":q:" + dia15)
                .query(Long.class).single()).isEqualTo(1_500);
    }

    // ------------------------------------------------------------------------------------------ Ronda 3 (E-4, C-02 MEDIO)

    static final long REGLA_MENOR = 9_000_001L;   // $2,00
    static final long REGLA_MAYOR = 9_000_002L;   // $1,00
    static final LocalDate DIA_E4 = LocalDate.of(2025, 2, 15);

    /**
     * (a), y base de (c). Metas y reglas con id EXPLÍCITO insertadas en orden INVERSO a su id (primero 9 000 002, luego 9 000 001): el
     * orden físico de las filas difiere del orden por id, así que solo un {@code ORDER BY r.id_regla} devuelve el orden correcto.
     * Efecto de negocio (cierre §7.1): con racha ×1,25 el primer aporte del día recibe el bono de 10 puntos; procesar primero la
     * regla de menor id ($2,00) da 15 + 1 = 16 puntos, al revés daría 13 + 2 = 15 (cálculo vigente de PuntosPorAporte, sin tocarlo).
     */
    @Test
    void lasDosConsultasDevuelvenLasReglasEnOrdenDeIdAunqueElOrdenFisicoSeaInverso() {
        UsuarioPrueba u = usuarioConQuincenalesEnOrdenInverso(REGLA_MENOR, REGLA_MAYOR);
        // (a) orden por id en las dos consultas, aunque el orden físico sea el inverso
        assertThat(cofre.reglasActivasDeUsuario(u.idUsuario())).extracting(r -> r.regla().idRegla()).containsExactly(REGLA_MENOR, REGLA_MAYOR);
        var porTipo = cofre.reglasActivasPorTipo("fijo_quincenal").stream().map(r -> r.regla().idRegla()).toList();
        assertThat(porTipo).isSorted().containsSubsequence(REGLA_MENOR, REGLA_MAYOR);
    }

    /** (c) Efecto de negocio, en su propia prueba (ids 9 000 011/012) para que un mutante lo muestre sin depender de (a). */
    @Test
    void elOrdenPorIdReglaDecideLosPuntosDelPrimerAporteDelDia() {
        long menor = 9_000_011L;
        long mayor = 9_000_012L;
        UsuarioPrueba u = usuarioConQuincenalesEnOrdenInverso(menor, mayor);
        // racha del usuario en el tramo ×1,25 (8 días previos + el de hoy = 9 ≥ 7), solo sobre SU fila; sin aportes previos hoy
        LocalDate hoy = LocalDate.now(ZoneId.of("America/Caracas"));
        long idRacha = jdbc.sql("SELECT id_racha FROM cofre.racha WHERE id_usuario = :u AND fecha_fin IS NULL").param("u", u.idUsuario())
                .query(Long.class).optional().orElseGet(() -> jdbc.sql(
                        "INSERT INTO cofre.racha (id_usuario, fecha_inicio) VALUES (:u, :f) RETURNING id_racha").param("u", u.idUsuario())
                        .param("f", hoy.minusDays(8)).query(Long.class).single());
        for (int d = 8; d >= 1; d--) {
            jdbc.sql("INSERT INTO cofre.racha_dia (id_racha, fecha, tipo_dia) VALUES (:r, :f, 'aporte') ON CONFLICT DO NOTHING")
                    .param("r", idRacha).param("f", hoy.minusDays(d)).update();
        }
        assertThat(jdbc.sql("SELECT COUNT(*) FROM cofre.aporte a JOIN cofre.meta_ahorro m ON m.id_meta = a.id_meta WHERE m.id_usuario = :u")
                .param("u", u.idUsuario()).query(Long.class).single()).as("sin aportes previos").isZero();

        cofreApi.cerrarDia(DIA_E4);

        long aporteMenor = idAporte("regla:" + menor + ":q:" + DIA_E4);
        long aporteMayor = idAporte("regla:" + mayor + ":q:" + DIA_E4);
        esperar(() -> assertThat(puntosAcreditados(u.idUsuario(), aporteMenor, aporteMayor)).as("total de puntos").isEqualTo(16));
        assertThat(puntosPorConcepto(u.idUsuario(), aporteMenor, aporteMayor, "meta")).as("base: (10 + 2) + 1").isEqualTo(13);
        assertThat(puntosPorConcepto(u.idUsuario(), aporteMenor, aporteMayor, "racha")).as("bono ×1,25: 3 + 0").isEqualTo(3);
        // U-26b: el concepto que queda en el ledger (append-only) va en es-VE y sin punto flotante; los puntos no cambian (3)
        assertThat(jdbc.sql("SELECT descripcion FROM puntos.transaccion_puntos WHERE clave_origen = :k").param("k", "aporte:" + aporteMenor + ":racha")
                .query(String.class).single()).isEqualTo("Bono de racha ×1,25");
        assertThat(aporteMenor).as("la regla de menor id se procesa primero").isLessThan(aporteMayor);
    }

    /** Usuario con dos reglas quincenales ($2,00 en {@code menor}, $1,00 en {@code mayor}) insertadas en orden INVERSO al id. */
    private UsuarioPrueba usuarioConQuincenalesEnOrdenInverso(long menor, long mayor) {
        UsuarioPrueba u = registrar();
        esperar(() -> assertThat(jdbc.sql("SELECT COUNT(*) FROM puntos.cuenta_puntos WHERE id_usuario = :u").param("u", u.idUsuario())
                .query(Long.class).single()).isEqualTo(1));
        OffsetDateTime ahora = OffsetDateTime.now();
        for (long[] mr : new long[][] {{mayor, 100}, {menor, 200}}) {   // orden inverso al id
            jdbc.sql("""
                    INSERT INTO cofre.meta_ahorro (id_meta, id_usuario, nombre, categoria, monto_objetivo_usd_cts, fecha_objetivo, frecuencia_cuota,
                                                   fecha_creacion, estatus)
                    VALUES (:id, :u, :n, 'viaje', 50000, :fo, 'semanal', :fc, 'activa')
                    """).param("id", mr[0]).param("u", u.idUsuario()).param("n", "Meta E-4 " + mr[0]).param("fo", LocalDate.now().plusMonths(6))
                    .param("fc", ahora).update();
            jdbc.sql("""
                    INSERT INTO cofre.regla_ahorro (id_regla, id_meta, tipo, fecha_aprobacion, fecha_inicio_vigencia, estatus, monto_fijo_usd_cts)
                    VALUES (:id, :m, 'fijo_quincenal', :f, :f, 'activa', :monto)
                    """).param("id", mr[0]).param("m", mr[0]).param("f", ahora).param("monto", mr[1]).update();
        }
        return u;
    }

    /** (b) Guarda independiente del plan de PostgreSQL: las dos sentencias terminan en ORDER BY r.id_regla (lectura por reflexión). */
    @Test
    void lasDosConsultasDeReglasTerminanEnOrderByIdRegla() throws Exception {
        Class<?> adaptador = Class.forName("ve.impulsatech.ahorramas.cofre.adaptador.salida.persistencia.PersistenciaCofreJdbc");
        for (String constante : java.util.List.of("SQL_REGLAS_ACTIVAS_DE_USUARIO", "SQL_REGLAS_ACTIVAS_POR_TIPO")) {
            java.lang.reflect.Field f = adaptador.getDeclaredField(constante);
            f.setAccessible(true);
            String sql = ((String) f.get(null)).replaceAll("\\s+", " ").strip();
            assertThat(sql).as(constante).endsWith("ORDER BY r.id_regla");
        }
    }

    private long idAporte(String clave) {
        return jdbc.sql("SELECT id_aporte FROM cofre.aporte WHERE clave_origen = :k").param("k", clave).query(Long.class).single();
    }

    private long puntosAcreditados(long idUsuario, long... aportes) {
        return puntosPorConcepto(idUsuario, aportes[0], aportes[1], null);
    }

    private long puntosPorConcepto(long idUsuario, long aporteA, long aporteB, String concepto) {
        return jdbc.sql("""
                SELECT COALESCE(SUM(a.puntos), 0) FROM puntos.asiento_puntos a
                  JOIN puntos.transaccion_puntos t ON t.id_transaccion = a.id_transaccion
                  JOIN puntos.cuenta_puntos c ON c.id_cuenta_puntos = a.id_cuenta_puntos
                 WHERE c.id_usuario = :u AND a.naturaleza = 'credito'
                   AND t.clave_origen IN (:k1, :k2, :k3, :k4) AND (CAST(:c AS VARCHAR) IS NULL OR t.concepto = :c)
                """).param("u", idUsuario).param("k1", "aporte:" + aporteA).param("k2", "aporte:" + aporteA + ":racha")
                .param("k3", "aporte:" + aporteB).param("k4", "aporte:" + aporteB + ":racha").param("c", concepto).query(Long.class).single();
    }

    private long aportesConClave(String clave) {
        return jdbc.sql("SELECT COUNT(*) FROM cofre.aporte WHERE clave_origen = :k").param("k", clave).query(Long.class).single();
    }

    @Test
    void lasCuentasDePuntosSeAbrenUnaVezPorDuenoComoAntes() {
        UsuarioPrueba u = registrar();
        OffsetDateTime ahora = OffsetDateTime.now();
        // la abre, de forma asíncrona (outbox), el oyente de UsuarioRegistrado
        esperar(() -> assertThat(jdbc.sql("SELECT COUNT(*) FROM puntos.cuenta_puntos WHERE id_usuario = :u").param("u", u.idUsuario())
                .query(Long.class).single()).isEqualTo(1));
        long existente = jdbc.sql("SELECT id_cuenta_puntos FROM puntos.cuenta_puntos WHERE id_usuario = :u").param("u", u.idUsuario())
                .query(Long.class).single();
        assertThat(puntos.cuentaUsuario(u.idUsuario(), ahora)).isEqualTo(existente);
        assertThat(puntos.cuentaUsuario(u.idUsuario(), ahora)).isEqualTo(existente);

        long institucion = jdbc.sql("SELECT id_institucion FROM consolidacion.institucion_financiera WHERE tipo = 'banco' ORDER BY id_institucion DESC LIMIT 1")
                .query(Long.class).single();
        long banco = puntos.cuentaFondeoBanco(institucion, ahora);
        assertThat(puntos.cuentaFondeoBanco(institucion, ahora)).isEqualTo(banco);
        assertThat(jdbc.sql("SELECT tipo FROM puntos.cuenta_puntos WHERE id_cuenta_puntos = :c").param("c", banco).query(String.class).single())
                .isEqualTo("fondeo_banco");

        long comercio = jdbc.sql("SELECT id_comercio FROM puntos.comercio_aliado ORDER BY id_comercio LIMIT 1").query(Long.class).single();
        long cuentaComercio = puntos.cuentaComercio(comercio, ahora);
        assertThat(puntos.cuentaComercio(comercio, ahora)).isEqualTo(cuentaComercio);
        assertThat(jdbc.sql("SELECT tipo FROM puntos.cuenta_puntos WHERE id_cuenta_puntos = :c").param("c", cuentaComercio).query(String.class).single())
                .isEqualTo("comercio");
        assertThat(jdbc.sql("SELECT COUNT(*) FROM puntos.cuenta_puntos WHERE id_comercio = :c").param("c", comercio).query(Long.class).single())
                .as("una sola cuenta por comercio (R-20)").isEqualTo(1);
        assertThat(jdbc.sql("SELECT COUNT(*) FROM puntos.cuenta_puntos WHERE id_institucion = :i").param("i", institucion).query(Long.class).single())
                .isEqualTo(1);
    }
}
