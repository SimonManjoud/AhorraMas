package ve.impulsatech.ahorramas.pagos.aplicacion;

import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import ve.impulsatech.ahorramas.compartido.auditoria.Auditoria;
import ve.impulsatech.ahorramas.compartido.auditoria.Auditoria.Actor;
import ve.impulsatech.ahorramas.compartido.dominio.ErrorNegocio;
import ve.impulsatech.ahorramas.compartido.dominio.Reloj;
import ve.impulsatech.ahorramas.consolidacion.api.CuentasApi;
import ve.impulsatech.ahorramas.pagos.aplicacion.puerto.entrada.CasosDeUsoPagos.*;
import ve.impulsatech.ahorramas.pagos.aplicacion.puerto.salida.PuertosPagos.*;
import ve.impulsatech.ahorramas.pagos.dominio.DetectorPan;

/** Tarjetas de crédito descubiertas por consentimiento (alias + últimos 4; nunca PAN, R-02). */
@Service
class ServicioTarjetas implements GestionarTarjetas {

    private static final Logger log = LoggerFactory.getLogger(ServicioTarjetas.class);

    private final Repositorio repo;
    private final EmisorTarjetas emisor;
    private final Suiche suiche;
    private final CuentasApi cuentas;
    private final Reloj reloj;
    private final Auditoria auditoria;
    private final TransactionTemplate tx;

    /** Largo de {@code pagos.tarjeta_credito.titular_confirmado} (V4). */
    static final int MAX_TITULAR = 120;
    private static final Pattern ULTIMOS4 = Pattern.compile("[0-9]{4}");

    ServicioTarjetas(Repositorio repo, EmisorTarjetas emisor, Suiche suiche, CuentasApi cuentas, Reloj reloj, Auditoria auditoria,
                     TransactionTemplate tx) {
        this.repo = repo;
        this.emisor = emisor;
        this.suiche = suiche;
        this.cuentas = cuentas;
        this.reloj = reloj;
        this.auditoria = auditoria;
        this.tx = tx;
    }

    @Override
    @Transactional
    public List<VistaTarjeta> tarjetas(long idUsuario) {
        for (CuentasApi.AccesoBanco acceso : cuentas.accesosBancos(idUsuario)) {
            try {
                for (TarjetaExterna t : emisor.tarjetas(acceso.codigoInstitucion(), acceso.accessToken())) {
                    if (conFormaDePan(t)) {
                        // R-02: el contenido del emisor no es confiable (misma frontera que U-14). Se descarta SIN persistir ni
                        // registrar el valor; las demás tarjetas del emisor siguen su curso.
                        log.warn("Se descartó una tarjeta del emisor {}: un campo tiene forma de número de tarjeta (PAN, R-02)",
                                acceso.codigoInstitucion());
                        auditoria.registrar(Actor.sistema, null, "TARJETA_EMISOR_DESCARTADA", "INSTITUCION_FINANCIERA", acceso.idInstitucion(),
                                Map.of("institucion", acceso.codigoInstitucion(), "idUsuario", idUsuario,
                                        "motivo", "Un campo de la tarjeta del emisor tiene forma de número de tarjeta (PAN); no se guardó (R-02)"));
                        continue;
                    }
                    long id = repo.guardarTarjeta(idUsuario, acceso.idInstitucion(), t, reloj.ahora());
                    if (t.estadoCuenta() != null) {
                        repo.guardarEstadoCuenta(id, t.estadoCuenta());
                    }
                }
            } catch (RuntimeException e) {
                // C-14: nunca el mensaje libre de la excepción (puede traer el cuerpo de la respuesta del emisor)
                log.warn("No se pudieron leer las tarjetas de {}: {}", acceso.codigoInstitucion(), descripcionSegura(e));
            }
        }
        return repo.tarjetas(idUsuario).stream().filter(t -> "activa".equals(t.estatus())).map(this::vista).toList();
    }

    /**
     * F2 · paso 2: el suiche devuelve el titular; el usuario confirma nombre y últimos 4.
     *
     * <p>C-12 (R-02): la respuesta del suiche no es confiable. ANTES de guardar, auditar o responder se exige {@code ultimos4} de
     * exactamente 4 dígitos e igual al de la tarjeta guardada, y un titular presente, de 120 caracteres como máximo y sin nada con
     * forma de PAN. Si no, 502 {@code SERVICIO_EXTERNO} con un mensaje genérico; el titular guardado no cambia y la auditoría
     * {@code BENEFICIARIO_RESPUESTA_INVALIDA} (en su propia transacción) solo lleva el motivo, nunca el valor recibido. La consulta
     * al suiche va fuera de la transacción.
     */
    @Override
    public BeneficiarioConfirmable confirmarBeneficiario(long idUsuario, long idTarjeta) {
        TarjetaGuardada t = repo.tarjeta(idTarjeta).filter(x -> x.idUsuario() == idUsuario).orElseThrow(() -> ErrorNegocio.noEncontrado("Tarjeta"));
        Beneficiario b = suiche.consultarBeneficiario(cuentas.institucion(t.idInstitucion()).codigo(), t.refTarjetaEmisor());
        String motivo = motivoBeneficiarioInvalido(b, t);
        if (motivo != null) {
            log.warn("Respuesta de beneficiario inválida del suiche para la tarjeta {}: {}", idTarjeta, motivo);
            tx.executeWithoutResult(s -> auditoria.registrar(Actor.sistema, null, "BENEFICIARIO_RESPUESTA_INVALIDA", "TARJETA_CREDITO", idTarjeta,
                    Map.of("motivo", motivo, "idUsuario", idUsuario)));
            throw ErrorNegocio.servicioExterno("El suiche devolvió datos del beneficiario que no se pueden verificar; intenta más tarde");
        }
        tx.executeWithoutResult(s -> {
            repo.confirmarTitular(idTarjeta, b.titular());
            auditoria.registrar(Actor.usuario, idUsuario, "BENEFICIARIO_CONSULTADO", "TARJETA_CREDITO", idTarjeta, Map.of("ultimos4", b.ultimos4()));
        });
        return new BeneficiarioConfirmable(b.titular(), b.ultimos4());
    }

    /** Código del primer problema de la respuesta del suiche (sin el valor), o {@code null} si es válida. */
    static String motivoBeneficiarioInvalido(Beneficiario b, TarjetaGuardada t) {
        if (b == null) {
            return "RESPUESTA_VACIA";
        }
        if (b.ultimos4() == null || !ULTIMOS4.matcher(b.ultimos4()).matches()) {
            return "ULTIMOS4_INVALIDO";
        }
        if (!b.ultimos4().equals(t.ultimos4())) {
            return "ULTIMOS4_NO_COINCIDE";
        }
        if (b.titular() == null || b.titular().isBlank() || b.titular().length() > MAX_TITULAR) {
            return "TITULAR_INVALIDO";
        }
        if (DetectorPan.contienePan(b.titular())) {
            return "TITULAR_CON_FORMA_DE_PAN";
        }
        return null;
    }

    /**
     * Descripción de una falla de integración apta para el log (C-14): la clase de la excepción y, solo si es un
     * {@link ErrorNegocio} (texto propio del núcleo), su mensaje. Nunca el mensaje libre de una excepción externa.
     */
    static String descripcionSegura(RuntimeException e) {
        return e instanceof ErrorNegocio n ? n.codigo() + ": " + n.getMessage() : e.getClass().getSimpleName();
    }

    /** Referencia opaca, titular o marca con forma de PAN: la tarjeta no entra al núcleo. */
    private static boolean conFormaDePan(TarjetaExterna t) {
        return DetectorPan.contienePan(t.refTarjeta()) || DetectorPan.contienePan(t.titular()) || DetectorPan.contienePan(t.marca())
                || DetectorPan.contienePan(t.ultimos4());
    }

    private VistaTarjeta vista(TarjetaGuardada t) {
        EstadoCuentaExterno e = t.estadoCuenta();
        return new VistaTarjeta(t.idTarjeta(), t.idInstitucion(), cuentas.institucion(t.idInstitucion()).nombre(), t.ultimos4(), t.alias(),
                t.titularConfirmado(), t.esPropia(),
                e == null ? null : new EstadoCuentaVista(e.fechaCorte(), e.fechaLimitePago(), e.saldoTotalCts(), e.pagoMinimoCts()),
                t.marca());
    }
}
