package ve.impulsatech.ahorramas.cofre.dominio;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Set;
import ve.impulsatech.ahorramas.compartido.dominio.ErrorNegocio;
import ve.impulsatech.ahorramas.compartido.dominio.TextoNoConfiable;

/** META_AHORRO (el Cofre): meta emocional con plazo y monto en USD (R-08). */
public record MetaAhorro(
        Long idMeta,
        long idUsuario,
        String nombre,
        String categoria,
        long montoObjetivoUsdCts,
        LocalDate fechaObjetivo,
        String frecuenciaCuota,
        OffsetDateTime fechaCreacion,
        String estatus,
        OffsetDateTime fechaCierre) {

    public static final Set<String> CATEGORIAS = Set.of("viaje", "emergencia", "estudio", "salud", "hogar", "otro");
    public static final Set<String> FRECUENCIAS = Set.of("diaria", "semanal");
    public static final long MAXIMO_USD_CTS = 100_000_000L; // $1.000.000
    /** Largo de {@code cofre.meta.nombre} (VARCHAR 60). */
    public static final int MAX_NOMBRE = 60;

    /**
     * 2026-11-27-r02 ronda 2 (E-1, X-01): TODA instancia lleva el nombre depurado, también la que se hidrata desde una fila guardada
     * antes de B2 ({@code PersistenciaCofreJdbc} usa este constructor). Así ni {@code AporteRegistrado}/{@code MetaCumplida}/
     * {@code SelloRoto} (outbox), ni el ledger de puntos, ni las vistas y notificaciones reciben un nombre legado con forma de PAN.
     * {@code paraEvidencia} es idempotente (el marcador no tiene dígitos): aplicarla otra vez sobre lo que ya depuró {@link #crear}
     * no cambia nada. {@code null} se conserva; la fila vieja de {@code cofre.meta_ahorro} no se reescribe (residual X-08).
     */
    public MetaAhorro {
        nombre = TextoNoConfiable.paraEvidencia(nombre, MAX_NOMBRE);
    }

    public static MetaAhorro crear(long idUsuario, String nombre, String categoria, long montoObjetivoUsdCts, LocalDate fechaObjetivo,
                                   String frecuencia, OffsetDateTime ahora) {
        if (nombre == null || nombre.isBlank() || nombre.trim().length() > MAX_NOMBRE) {
            throw ErrorNegocio.validacion("Ponle un nombre a tu meta (máximo 60 caracteres)");
        }
        // 2026-11-27-r02 (B2, R-02): el nombre es texto libre del titular que viaja en AporteRegistrado/MetaCumplida/SelloRoto
        // (outbox) y llega a puntos.transaccion_puntos.descripcion (ledger append-only, R-10): sin caracteres de control y, con forma
        // de PAN, reemplazado entero por el marcador ANTES de guardarlo
        String depurado = TextoNoConfiable.paraEvidencia(nombre.trim(), MAX_NOMBRE).trim();
        if (depurado.isEmpty()) {
            throw ErrorNegocio.validacion("Ponle un nombre a tu meta (máximo 60 caracteres)");
        }
        if (!CATEGORIAS.contains(categoria)) {
            throw ErrorNegocio.validacion("Categoría inválida");
        }
        if (montoObjetivoUsdCts <= 0 || montoObjetivoUsdCts > MAXIMO_USD_CTS) {
            throw ErrorNegocio.validacion("El monto objetivo debe ser positivo (en céntimos de USD)");
        }
        if (fechaObjetivo == null || !fechaObjetivo.isAfter(ahora.toLocalDate())) {
            throw ErrorNegocio.regla("R-08", "La fecha objetivo debe ser posterior a hoy");
        }
        String f = frecuencia == null ? "diaria" : frecuencia;
        if (!FRECUENCIAS.contains(f)) {
            throw ErrorNegocio.validacion("La frecuencia de la cuota debe ser diaria o semanal");
        }
        return new MetaAhorro(null, idUsuario, depurado, categoria, montoObjetivoUsdCts, fechaObjetivo, f, ahora, "activa", null);
    }

    public boolean activa() {
        return "activa".equals(estatus);
    }

    public boolean abierta() {
        return "activa".equals(estatus) || "pausada".equals(estatus);
    }

    /** Transiciones permitidas por el usuario: activa ↔ pausada, y cancelar mientras esté abierta. */
    public MetaAhorro cambiarEstatus(String nuevo, OffsetDateTime ahora) {
        if (!abierta()) {
            throw ErrorNegocio.regla("META_CERRADA", "La meta ya está " + estatus);
        }
        return switch (nuevo) {
            case "activa", "pausada" -> new MetaAhorro(idMeta, idUsuario, nombre, categoria, montoObjetivoUsdCts, fechaObjetivo,
                    frecuenciaCuota, fechaCreacion, nuevo, null);
            case "cancelada" -> cerrar("cancelada", ahora);
            default -> throw ErrorNegocio.validacion("Estatus no permitido: " + nuevo);
        };
    }

    public MetaAhorro cerrar(String estatusFinal, OffsetDateTime ahora) {
        return new MetaAhorro(idMeta, idUsuario, nombre, categoria, montoObjetivoUsdCts, fechaObjetivo, frecuenciaCuota, fechaCreacion,
                estatusFinal, ahora);
    }

    /** Progreso en puntos básicos (10 000 = 100 %), tope 100 %. */
    public int progresoPb(long acumuladoUsdCts) {
        if (acumuladoUsdCts <= 0) {
            return 0;
        }
        return (int) Math.min(10_000, acumuladoUsdCts * 10_000 / montoObjetivoUsdCts);
    }
}
