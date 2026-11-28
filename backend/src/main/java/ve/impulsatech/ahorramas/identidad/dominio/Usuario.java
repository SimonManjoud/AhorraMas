package ve.impulsatech.ahorramas.identidad.dominio;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.Period;
import java.util.Locale;
import java.util.regex.Pattern;
import ve.impulsatech.ahorramas.compartido.dominio.ErrorNegocio;
import ve.impulsatech.ahorramas.compartido.dominio.TextoNoConfiable;

/** Agregado USUARIO (R-06). La PII se cifra en el adaptador de persistencia, no aquí. */
public record Usuario(
        Long idUsuario,
        String nacionalidadDoc,
        int cedula,
        String primerNombre,
        String segundoNombre,
        String primerApellido,
        String segundoApellido,
        LocalDate fechaNacimiento,
        String correo,
        String telefonoMovil,
        long idSeudonimo,
        OffsetDateTime fechaRegistro,
        String estatus) {

    private static final Pattern CORREO = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final Pattern TELEFONO = Pattern.compile("^04(12|14|16|24|26|22)\\d{7}$");
    private static final Pattern PIN = Pattern.compile("^\\d{6}$");
    public static final int EDAD_MINIMA = 18;
    /** Largo de los cuatro nombres en {@code identidad.usuario} (V2: VARCHAR 60). */
    public static final int MAX_NOMBRE = 60;

    /** Crea un usuario nuevo validando las invariantes del registro. */
    public static Usuario nuevo(String nacionalidadDoc, int cedula, String primerNombre, String segundoNombre,
                                String primerApellido, String segundoApellido, LocalDate fechaNacimiento,
                                String correo, String telefono, long idSeudonimo, OffsetDateTime ahora) {
        if (!"V".equals(nacionalidadDoc) && !"E".equals(nacionalidadDoc)) {
            throw ErrorNegocio.validacion("La nacionalidad del documento debe ser V o E");
        }
        if (cedula <= 0 || cedula > 99_999_999) {
            throw ErrorNegocio.validacion("Cédula inválida");
        }
        if (vacio(primerNombre) || vacio(primerApellido)) {
            throw ErrorNegocio.validacion("Nombre y apellido son obligatorios");
        }
        // 2026-11-27-r02 ronda 2 (E-4, X-04; R-02, CP-SEG-05): los nombres son texto libre del titular que se guarda en claro, sale en
        // /me y en la sesión y se envía al proveedor KYC (un tercero): acotados a la columna, sin caracteres de control y, con forma de
        // PAN, reemplazados ENTEROS por el marcador. Un obligatorio que queda vacío al depurarlo recibe la misma validación de siempre
        String primerNombreDepurado = depurarNombre(primerNombre);
        String primerApellidoDepurado = depurarNombre(primerApellido);
        if (primerNombreDepurado == null || primerApellidoDepurado == null) {
            throw ErrorNegocio.validacion("Nombre y apellido son obligatorios");
        }
        if (fechaNacimiento == null || Period.between(fechaNacimiento, ahora.toLocalDate()).getYears() < EDAD_MINIMA) {
            throw ErrorNegocio.regla("R-06", "Debes ser mayor de edad para registrarte");
        }
        String correoNorm = normalizarCorreo(correo);
        if (!CORREO.matcher(correoNorm).matches()) {
            throw ErrorNegocio.validacion("Correo inválido");
        }
        String telNorm = normalizarTelefono(telefono);
        if (!TELEFONO.matcher(telNorm).matches()) {
            throw ErrorNegocio.validacion("Teléfono móvil inválido (formato 04XX1234567)");
        }
        return new Usuario(null, nacionalidadDoc, cedula, primerNombreDepurado, depurarNombre(segundoNombre), primerApellidoDepurado,
                depurarNombre(segundoApellido), fechaNacimiento, correoNorm, telNorm, idSeudonimo, ahora, "activo");
    }

    /** PIN de registro: exactamente 6 dígitos. (Login y step-up no lo validan, para no bloquear PIN antiguos.) */
    public static void validarPin(String pin) {
        if (pin == null || !PIN.matcher(pin).matches()) {
            throw ErrorNegocio.validacion("El PIN debe tener exactamente 6 dígitos");
        }
    }

    public static String normalizarCorreo(String correo) {
        return correo == null ? "" : correo.trim().toLowerCase(Locale.ROOT);
    }

    public static String normalizarTelefono(String telefono) {
        return telefono == null ? "" : telefono.replaceAll("[^0-9]", "");
    }

    public boolean activo() {
        return "activo".equals(estatus);
    }

    public String nombreCorto() {
        return primerNombre + " " + primerApellido;
    }

    public String documento() {
        return nacionalidadDoc + cedula;
    }

    public Usuario conId(long id) {
        return new Usuario(id, nacionalidadDoc, cedula, primerNombre, segundoNombre, primerApellido, segundoApellido,
                fechaNacimiento, correo, telefonoMovil, idSeudonimo, fechaRegistro, estatus);
    }

    private static boolean vacio(String s) {
        return s == null || s.isBlank();
    }

    /** Vacío ⇒ {@code null} (como antes); si no, {@code paraEvidencia(trim, 60)}, y vacío tras quitar los caracteres de control ⇒ {@code null}. */
    private static String depurarNombre(String s) {
        if (vacio(s)) {
            return null;
        }
        String d = TextoNoConfiable.paraEvidencia(s.trim(), MAX_NOMBRE).trim();
        return d.isEmpty() ? null : d;
    }
}
