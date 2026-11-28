// Casos de prueba de las reglas propias (.semgrep/ahorra.yml). No se compila: solo lo lee `semgrep --test`.
// Cada "ruleid:" marca la línea siguiente como hallazgo esperado; cada "ok:" como no-hallazgo esperado.
// Ronda 2 (E-4/E-6, U-17): incluye las 28 sondas de Auditor-Claude (aud-devsecops-out/sondas/Sondas.java), marcadas [S],
// y los bordes adicionales del Carpintero-B (puertos abstractos, genéricos, for mejorado, StringBuilder, CORS), marcados [R2].
// Ronda 3 (E-16/E-19): aritmética flotante sobre montos, constantes en MAYÚSCULAS y las sondas A07, A16–A20, B03–B07, C01,
// C03–C07, D01, D03 y D05 de Auditor-Claude (evidencias/devsecops/ronda2-auditor-claude/sondas2.java.txt), marcadas [R3].
package ve.impulsatech.ahorramas.semgrep;

import java.util.*;

// ---------------------------------------------------------------- R-01 · dinero en punto flotante
// ruleid: ahorra-r01-dinero-en-punto-flotante
record PagoR(double montoCts, long idPago) {}                                   // [S] componente de record

// ok: ahorra-r01-dinero-en-punto-flotante
record PagoBien(long montoCts, long idPago) {}

// ok: ahorra-r01-dinero-en-punto-flotante
record Mixto(long montoCts, double varianza) {}                                 // [R2] double sin sufijo monetario

// Ronda 2 (Carpintero-B): métodos abstractos de puertos e interfaces api
interface PuertoSaldo {
    // ruleid: ahorra-r01-dinero-en-punto-flotante
    double saldoCts();                                                          // [R2] retorno abstracto

    // ruleid: ahorra-r01-dinero-en-punto-flotante
    void registrar(long idCuenta, double montoCts);                             // [R2] parámetro abstracto

    // ok: ahorra-r01-dinero-en-punto-flotante
    long saldoBienCts();
}

class CasosR01 {
    // ruleid: ahorra-r01-dinero-en-punto-flotante
    private double montoCts;

    // ruleid: ahorra-r01-dinero-en-punto-flotante
    Float porcentajePb = 1.5f;

    // ruleid: ahorra-r01-dinero-en-punto-flotante
    double[] montosCts;                                                         // [S] arreglo

    // ruleid: ahorra-r01-dinero-en-punto-flotante
    List<Double> comisionesCts;

    // ruleid: ahorra-r01-dinero-en-punto-flotante
    Map<String, Double> montosPorBancoCts;                                      // [R2] genérico con Double

    // ruleid: ahorra-r01-dinero-en-punto-flotante
    private final Double tasaX100 = null;                                       // [R2] campo con modificadores

    // ruleid: ahorra-r01-dinero-en-punto-flotante
    public static double comisionPb(long base) {                                // [R2] método estático
        return 0;
    }

    // ok: ahorra-r01-dinero-en-punto-flotante
    Map<String, Long> montosPorBancoBienCts;

    // ruleid: ahorra-r01-dinero-en-punto-flotante
    long redondeadoCts = Math.round(1.5 * 100);                                 // [R3] calculado con punto flotante (antes 'ok:' por error)

    // ok: ahorra-r01-dinero-en-punto-flotante
    long dobleCts = Math.multiplyExact(montoUsdCts, 2);                         // [R3] aritmética entera exacta

    // ruleid: ahorra-r01-dinero-en-punto-flotante
    static final double COMISION_PB = 1.5;                                      // [R3] A07 constante en MAYÚSCULAS

    // ok: ahorra-r01-dinero-en-punto-flotante
    static final long COMISION_FIJA_CTS = 150;                                  // [R3] constante entera

    static Integer tasaPb(long numerador, long denominador) {                   // [R3] patrón de CalculadoraKpis.tasaPb
        // ruleid: ahorra-r01-dinero-en-punto-flotante
        return denominador == 0 ? null : (int) Math.round(numerador * 10_000.0 / denominador);
    }

    static Integer tasaEnteraPb(long numerador, long denominador) {             // [R3] HALF_UP entero (propuesta E-17)
        // ok: ahorra-r01-dinero-en-punto-flotante
        return denominador == 0 ? null : Math.toIntExact((2L * 10_000 * numerador + denominador) / (2L * denominador));
    }

    void aritmetica(long montoCts, long sumaCts, double suma) {
        // ruleid: ahorra-r01-dinero-en-punto-flotante
        var totalUsdCts = montoCts * 1.5;                                       // [R3] A16

        // ruleid: ahorra-r01-dinero-en-punto-flotante
        long comisionCts = (long) (montoCts * 0.015);                           // [R3] A17

        // ruleid: ahorra-r01-dinero-en-punto-flotante
        long redondeoCts = Math.round(montoCts / 100.0);                        // [R3] A18

        // ruleid: ahorra-r01-dinero-en-punto-flotante
        int tasaAprobacionPb = (int) Math.round(3 * 10_000.0 / 7);              // [R3] A19

        // ruleid: ahorra-r01-dinero-en-punto-flotante
        double usd = montoCts / 100.0;                                          // [R3] A20 destino sin sufijo

        // ruleid: ahorra-r01-dinero-en-punto-flotante
        double proporcion = (double) sumaCts;                                   // [R3] conversión explícita

        // ok: ahorra-r01-dinero-en-punto-flotante
        long totalCts = montoCts + sumaCts;                                     // [R3] suma entera

        // ok: ahorra-r01-dinero-en-punto-flotante
        int tasaEnteraPb = (int) (montoCts * 10_000 / sumaCts);                 // [R3] división entera

        // ok: ahorra-r01-dinero-en-punto-flotante
        double media = suma / 2.0;                                              // [R3] estadística sin sufijo monetario
    }

    // ok: ahorra-r01-dinero-en-punto-flotante
    private long montoUsdCts;

    // ok: ahorra-r01-dinero-en-punto-flotante
    private double varianza;

    // ok: ahorra-r01-dinero-en-punto-flotante
    private double objects;

    // ruleid: ahorra-r01-dinero-en-punto-flotante
    double totalCts() {                                                         // [S] tipo de retorno
        return 0;
    }

    // ok: ahorra-r01-dinero-en-punto-flotante
    long totalBienCts() {
        return 0;
    }

    // ruleid: ahorra-r01-dinero-en-punto-flotante
    long convertir(long base, double valorBsX10000) {
        return base;
    }

    // ok: ahorra-r01-dinero-en-punto-flotante
    long convertirBien(long base, long valorBsX10000) {
        return base;
    }

    void locales() {
        // ruleid: ahorra-r01-dinero-en-punto-flotante
        var tasaX10000 = 1.5;                                                   // [S] inferencia con var

        // ok: ahorra-r01-dinero-en-punto-flotante
        var tasaBienX10000 = 15000L;

        // ruleid: ahorra-r01-dinero-en-punto-flotante
        double saldoCts = 0;                                                    // [S] variable local

        // ruleid: ahorra-r01-dinero-en-punto-flotante
        java.util.function.DoubleUnaryOperator f = (double comisionPb) -> comisionPb; // [S] lambda

        // ruleid: ahorra-r01-dinero-en-punto-flotante
        Double montoUsdCts = null;                                              // [S] envoltorio

        // ruleid: ahorra-r01-dinero-en-punto-flotante
        for (double tasaPb : List.of(1.0)) { }                                  // [R2] for mejorado

        // ok: ahorra-r01-dinero-en-punto-flotante
        for (long tasaBienPb : List.of(1L)) { }
    }
}

// ---------------------------------------------------------------- CP-ISO-08 · SQL concatenado
class CasosSql {
    static final String BASE = "SELECT * FROM t";

    void casos(JdbcClient jdbc, org.springframework.jdbc.core.JdbcTemplate jt, String columna, long id) {
        // ruleid: ahorra-sql-concatenado
        jdbc.sql("SELECT * FROM t WHERE " + columna + " = :d").param("d", id).query();

        // ruleid: ahorra-sql-concatenado
        jdbc.sql(String.format("DELETE FROM %s", columna)).update();

        // ruleid: ahorra-sql-concatenado
        jdbc.sql("SELECT %s FROM t".formatted(columna)).query();

        String sql = "SELECT * FROM t WHERE " + columna + " = :d";             // [S] SQL armado en una variable
        // ruleid: ahorra-sql-concatenado
        jdbc.sql(sql).query();

        // ruleid: ahorra-sql-concatenado
        jdbc.sql(new StringBuilder("SELECT ").append(columna).toString());     // [S] StringBuilder

        // ruleid: ahorra-sql-concatenado
        jt.queryForList("SELECT * FROM t WHERE c = " + columna);               // [S] JdbcTemplate

        // ruleid: ahorra-sql-concatenado
        jdbc.sql("""
            SELECT * FROM t WHERE
            """ + columna).query();                                            // [S] bloque de texto

        String q2 = "x";
        q2 += columna;                                                          // [S] +=
        // ruleid: ahorra-sql-concatenado
        jdbc.sql(q2);

        // ok: ahorra-sql-concatenado
        jdbc.sql("SELECT * FROM t WHERE id = :id").param("id", id).query();

        // ok: ahorra-sql-concatenado
        jdbc.sql("SELECT * FROM t " + "WHERE id = :id").param("id", id).query();

        // ok: ahorra-sql-concatenado
        jdbc.sql("SELECT " + "* " + "FROM t").query();                         // [S] solo literales

        // ok: ahorra-sql-concatenado
        jdbc.sql(BASE + " WHERE id = :id").query();                            // [S] constante + literal

        String fija = "SELECT * FROM t WHERE id = :id";
        // ok: ahorra-sql-concatenado
        jdbc.sql(fija).param("id", id).query();

        StringBuilder sb = new StringBuilder("SELECT * FROM t WHERE ");
        sb.append(columna);                                                     // [R2] append como sentencia
        // ruleid: ahorra-sql-concatenado
        jdbc.sql(sb.toString()).query();

        String unido = String.join(" ", "SELECT * FROM", columna);              // [R2] String.join en variable
        // ruleid: ahorra-sql-concatenado
        jdbc.sql(unido).query();

        String elegida = id > 0 ? "SELECT 1" : "SELECT 2";
        // ok: ahorra-sql-concatenado
        jdbc.sql(elegida).query();                                              // [R2] ternario de literales

        // ok: ahorra-sql-concatenado
        jdbc.sql(BASE).query((rs, n) -> rs.getString("a") + "-" + rs.getLong("b")).list(); // [R2] + en el RowMapper

        // ok: ahorra-sql-concatenado
        jdbc.sql("SELECT a FROM t WHERE b = :b").param("b", "x" + columna).query(); // [R2] + en el valor del parámetro

        // ruleid: ahorra-sql-concatenado
        jdbc.sql("SELECT * FROM t WHERE c = '{c}'".replace("{c}", columna)).query(); // [R3] B03 replace

        // ruleid: ahorra-sql-concatenado
        jdbc.sql(java.text.MessageFormat.format("SELECT {0} FROM t", columna)).query(); // [R3] B04 MessageFormat

        // ruleid: ahorra-sql-concatenado
        jdbc.sql("SELECT * FROM t WHERE ".concat(columna)).query();            // [R3] B05 concat

        StringBuilder sb3 = new StringBuilder();
        sb3.append("SELECT * FROM t WHERE ").append(columna);                   // [R3] B06 append encadenado
        // ruleid: ahorra-sql-concatenado
        jdbc.sql(sb3.toString()).query();

        StringBuilder sb4 = new StringBuilder("SELECT * FROM t WHERE x = 1");
        sb4.insert(0, columna);                                                 // [R3] B07 insert
        // ruleid: ahorra-sql-concatenado
        jdbc.sql(sb4.toString()).query();

        StringBuilder sb5 = new StringBuilder();
        sb5.append("SELECT * FROM t ").append("WHERE id = :id");                // [R3] solo literales
        // ok: ahorra-sql-concatenado
        jdbc.sql(sb5.toString()).param("id", id).query();
    }
}

// ---------------------------------------------------------------- CP-ISO-05 · PII o secretos en registros
class CasosLog {
    org.slf4j.Logger log;

    void casos(Usuario u, String cedula, String nombre, String fechaNacimiento, String cedulaCifrada,
               long idUsuario, String otp, Archivo archivo, String password, String jwtSecreto, String numeroTarjeta,
               String refreshToken, String correoElectronico, int passwordHashCount) {
        // ruleid: ahorra-pii-en-log
        log.info("Registro de {}", cedula);

        // ruleid: ahorra-pii-en-log
        log.warn("Usuario {} con correo {}", idUsuario, u.correo());

        // ruleid: ahorra-pii-en-log
        log.debug("OTP generado {}", otp);

        // ruleid: ahorra-pii-en-log
        log.error("Falla con {}", u.getTelefonoMovil());

        // ruleid: ahorra-pii-en-log
        log.info("cedula=" + cedula);                                          // [S] concatenación

        // ruleid: ahorra-pii-en-log
        log.info("x {}", u.cedula());                                          // [S] accesor de record

        // ruleid: ahorra-pii-en-log
        log.info("x {}", String.valueOf(cedula));                              // [S] envuelto

        // ruleid: ahorra-pii-en-log
        log.atInfo().log("x {}", cedula);                                      // [S] API fluida

        // ruleid: ahorra-pii-en-log
        log.info("x {} {}", nombre, fechaNacimiento);                          // [S] nombre / fecha de nacimiento

        // ruleid: ahorra-pii-en-log
        System.out.println(cedula);                                            // [S] salida estándar

        // ruleid: ahorra-pii-en-log
        log.info("x {}", u.getCedula());                                       // [S] getter

        // ruleid: ahorra-pii-en-log
        log.info("x {}", u);                                                   // [S] toString() del objeto completo

        // ok: ahorra-pii-en-log
        log.info("x {}", cedulaCifrada);                                       // [S] texto cifrado (no es PII en claro)

        // ok: ahorra-pii-en-log
        log.info("Pagos revisados contra el suiche: {}", idUsuario);

        // ok: ahorra-pii-en-log
        log.warn("El hash del archivo {} no coincide", archivo.nombreArchivo());

        // ok: ahorra-pii-en-log
        repositorio.guardar(cedula);                                            // no es un registro

        // ruleid: ahorra-pii-en-log
        this.log.info("x {}", cedula);                                          // [R3] C01 this.log

        // ruleid: ahorra-pii-en-log
        log.info("x {}", password);                                             // [R3] C06

        // ruleid: ahorra-pii-en-log
        log.info("x {}", jwtSecreto);                                           // [R3] C07

        // ruleid: ahorra-pii-en-log
        log.info("x {}", numeroTarjeta);                                        // [R3] C04 (R-02)

        // ruleid: ahorra-pii-en-log
        log.info("x {}", refreshToken);                                         // [R3] C05

        // ruleid: ahorra-pii-en-log
        log.info("x {}", correoElectronico);                                    // [R3] C03

        // ok: ahorra-pii-en-log
        log.info("x {}", passwordHashCount);                                    // [R3] otro nombre (no está en la lista)
    }
}

// ---------------------------------------------------------------- E-10 · CORS con comodín (WARNING)
class CasosCors {
    void casos(CorsConfiguration c, CorsRegistry registry) {
        // ruleid: ahorra-cors-comodin
        c.setAllowedOriginPatterns(List.of("*"));

        // ruleid: ahorra-cors-comodin
        c.setAllowedOriginPatterns(Arrays.asList("*"));                        // [S]

        // ruleid: ahorra-cors-comodin
        c.setAllowedOrigins(List.of("*", "http://x"));                         // [S] lista mixta

        // ruleid: ahorra-cors-comodin
        registry.addMapping("/**").allowedOrigins("*");                        // [S] CorsRegistry

        // ok: ahorra-cors-comodin
        c.setAllowedOriginPatterns(List.of("http://localhost:8070"));

        // ok: ahorra-cors-comodin
        registry.addMapping("/**").allowedOrigins("http://localhost:8070");
    }

    // ruleid: ahorra-cors-comodin
    @CrossOrigin                                                                // [S] sin orígenes = todos
    void anotado() {}

    // ruleid: ahorra-cors-comodin
    @CrossOrigin(origins = "*")                                                 // [S]
    void anotado2() {}

    // ok: ahorra-cors-comodin
    @CrossOrigin(origins = "http://localhost:8070")
    void anotadoBien() {}

    // ruleid: ahorra-cors-comodin
    @CrossOrigin(origins = {"*"})                                               // [R2] arreglo con comodín
    void anotado3() {}

    // ok: ahorra-cors-comodin
    @CrossOrigin(origins = {"http://localhost:8070"})
    void anotadoBien2() {}

    void config(CorsConfiguration c) {
        // ruleid: ahorra-cors-comodin
        c.addAllowedOriginPattern("*");                                         // [R2]

        // ruleid: ahorra-cors-comodin
        c.setAllowedOrigins(Collections.singletonList("*"));                    // [R3] D01

        // ruleid: ahorra-cors-comodin
        c.applyPermitDefaultValues();                                           // [R3] D03 permite todos los orígenes

        // ok: ahorra-cors-comodin
        c.setAllowedOrigins(Collections.singletonList("http://localhost:8070"));
    }

    // ruleid: ahorra-cors-comodin
    @CrossOrigin(originPatterns = "*")                                          // [R3] D05
    void anotado4() {}

    // ok: ahorra-cors-comodin
    @CrossOrigin(originPatterns = "https://*.ahorra.test")                      // [R3] patrón acotado
    void anotadoBien3() {}
}

// ruleid: ahorra-cors-comodin
@CrossOrigin                                                                    // [R2] anotación de clase sin orígenes
class ControladorAbierto {
    void a() {}
}

// ok: ahorra-cors-comodin
@CrossOrigin(origins = "http://localhost:8070")
class ControladorAcotado {
    void a() {}
}
