package ve.impulsatech.ahorramas.pagos.aplicacion;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import ve.impulsatech.ahorramas.compartido.auditoria.Auditoria;
import ve.impulsatech.ahorramas.compartido.auditoria.Auditoria.Actor;
import ve.impulsatech.ahorramas.compartido.dominio.ErrorNegocio;
import ve.impulsatech.ahorramas.compartido.dominio.Reloj;
import ve.impulsatech.ahorramas.pagos.api.EventosPagos.ArchivoLiquidacionRechazado;
import ve.impulsatech.ahorramas.pagos.api.EventosPagos.DiferenciaConciliacion;
import ve.impulsatech.ahorramas.pagos.api.PagosApi;
import ve.impulsatech.ahorramas.pagos.aplicacion.puerto.salida.PuertosPagos.*;
import ve.impulsatech.ahorramas.pagos.dominio.Conciliador;
import ve.impulsatech.ahorramas.pagos.dominio.EstadoPago;
import ve.impulsatech.ahorramas.pagos.dominio.PagoTdc;
import ve.impulsatech.ahorramas.pagos.dominio.TextoNoConfiable;

/**
 * F2 · paso 8: conciliación diaria contra el archivo de liquidación del suiche (R-19).
 * Diferencia → CON_DIFERENCIA → reverso solicitado al suiche → caso en backoffice y aviso al usuario.
 */
@Service
class ServicioConciliacion implements PagosApi {

    private static final Logger log = LoggerFactory.getLogger(ServicioConciliacion.class);

    private final Repositorio repo;
    private final Suiche suiche;
    private final ProcesadorPago procesador;
    private final Reloj reloj;
    private final Auditoria auditoria;
    private final ApplicationEventPublisher eventos;
    private final TransactionTemplate tx;

    ServicioConciliacion(Repositorio repo, Suiche suiche, ProcesadorPago procesador, Reloj reloj, Auditoria auditoria,
                         ApplicationEventPublisher eventos, TransactionTemplate tx) {
        this.repo = repo;
        this.suiche = suiche;
        this.procesador = procesador;
        this.reloj = reloj;
        this.auditoria = auditoria;
        this.eventos = eventos;
        this.tx = tx;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ResumenPago> pagosPorEstado(String estado, int limite) {
        EstadoPago e = estado == null || estado.isBlank() ? null : EstadoPago.valueOf(estado.trim().toUpperCase());
        return repo.pagosPorEstado(e, limite).stream()
                .map(p -> new ResumenPago(p.idPago(), p.idUsuario(), p.estado().name(), p.montoCts(), p.comisionCobrada(), p.referenciaSuiche(),
                        p.claveIdempotencia(), p.fechaHoraCreacion(), p.motivoRechazo()))
                .toList();
    }

    @Override
    public synchronized ResumenConciliacion conciliar(LocalDate fecha) {
        var previo = repo.archivo(fecha);
        if (previo.isPresent() && !"recibido".equals(previo.get().estatus())) {
            // idempotente: una conciliación por día. Un archivo en cuarentena (hash_invalido) tampoco se vuelve a descargar
            // ni a conciliar: un reintento no "lava" la invalidez.
            return conciliacion(fecha);
        }
        ArchivoLiquidacion archivo = suiche.liquidacion(fecha);
        if (!archivo.hashValido()) {
            // va PRIMERO: cambiar la fecha declarada (o cualquier otra cosa de la cabecera) no evita la cuarentena
            return cuarentena(fecha, archivo, previo.map(ArchivoGuardado::idArchivo).orElse(null));
        }
        if (!fecha.equals(archivo.fechaLiquidacion())) {
            throw archivoDeOtraFecha(fecha, archivo);
        }
        if (previo.isPresent() && !previo.get().hashArchivo().equalsIgnoreCase(archivo.hashArchivo())) {
            throw archivoDistintoDelRecibido(fecha, previo.get(), archivo);
        }
        long idArchivo = previo.map(ArchivoGuardado::idArchivo)
                .orElseGet(() -> tx.execute(s -> repo.insertarArchivo(conNombreParaEvidencia(archivo), reloj.ahora(), "recibido")));

        OffsetDateTime desde = fecha.atStartOfDay(reloj.zona()).toOffsetDateTime();
        OffsetDateTime hasta = fecha.plusDays(1).atStartOfDay(reloj.zona()).toOffsetDateTime();
        Map<Long, PagoTdc> pagos = new LinkedHashMap<>();
        repo.pagosCapturadosEntre(desde, hasta).forEach(p -> pagos.put(p.idPago(), p));
        repo.pagosPorReferencias(archivo.registros().stream().map(RegistroArchivo::referenciaSuiche).toList(),
                archivo.registros().stream().map(RegistroArchivo::referencia).toList()).forEach(p -> pagos.putIfAbsent(p.idPago(), p));

        List<Conciliador.PagoAConciliar> aConciliar = new ArrayList<>();
        pagos.values().stream()
                .filter(p -> p.estado() == EstadoPago.CAPTURADO || p.estado() == EstadoPago.REVERSADO || p.estado() == EstadoPago.RECHAZADO)
                .forEach(p -> aConciliar.add(new Conciliador.PagoAConciliar(p.idPago(), p.claveIdempotencia(), p.referenciaSuiche(), p.montoCts(), p.estado())));
        List<Conciliador.RegistroLiquidacion> registros = archivo.registros().stream()
                .map(r -> new Conciliador.RegistroLiquidacion(r.linea(), r.referenciaSuiche(), r.referencia(), r.montoCts(), r.estado())).toList();

        List<Conciliador.Resultado> resultados = Conciliador.conciliar(aConciliar, registros);
        boolean conDiferencias = false;
        for (Conciliador.Resultado r : resultados) {
            tx.executeWithoutResult(s -> repo.insertarResultado(idArchivo, fecha, r));
            PagoTdc pago = r.idPago() == null ? null : pagos.get(r.idPago());
            if (!r.diferencia()) {
                if (pago != null && pago.estado() == EstadoPago.CAPTURADO) {
                    procesador.transicion(pago.idPago(), "sistema", x -> x.pasarA(EstadoPago.CONCILIADO));
                }
                continue;
            }
            conDiferencias = true;
            if (pago != null && pago.estado() == EstadoPago.CAPTURADO) {
                procesador.transicion(pago.idPago(), "sistema", x -> x.pasarA(EstadoPago.CON_DIFERENCIA));
                if (procesador.reversarEnSuiche(pago, "Diferencia en conciliación: " + r.tipo())) {
                    procesador.transicion(pago.idPago(), "suiche", x -> x.pasarA(EstadoPago.REVERSADO));
                }
            }
            Long idUsuario = pago == null ? null : pago.idUsuario();
            // 2026-11-27-r02 (A1, R-02): la referencia es texto del suiche; al evento (outbox) y al caso de backoffice nunca llega con
            // forma de PAN. El emparejamiento de arriba (Conciliador, pagosPorReferencias) sigue con la referencia CRUDA.
            String refSuiche = TextoNoConfiable.sinPan(pago != null ? pago.referenciaSuiche()
                    : registros.stream().filter(x -> x.linea() == r.linea()).map(Conciliador.RegistroLiquidacion::referenciaSuiche).findFirst().orElse(null));
            tx.executeWithoutResult(s -> {
                auditoria.registrar(Actor.sistema, null, "CONCILIACION_DIFERENCIA", "RESULTADO_CONCILIACION", r.idPago(),
                        Map.of("resultado", r.tipo().name(), "diferenciaCts", r.diferenciaCts() == null ? 0 : r.diferenciaCts()));
                eventos.publishEvent(new DiferenciaConciliacion(r.idPago(), idUsuario, r.tipo().name(),
                        r.diferenciaCts() == null ? 0 : r.diferenciaCts(), refSuiche, fecha));
            });
        }
        String estatus = conDiferencias ? "con_diferencias" : "procesado";
        tx.executeWithoutResult(s -> {
            repo.actualizarEstatusArchivo(idArchivo, estatus);
            auditoria.registrar(Actor.sistema, null, "CONCILIACION_EJECUTADA", "ARCHIVO_LIQUIDACION", idArchivo,
                    Map.of("fecha", fecha.toString(), "registros", archivo.totalRegistros(), "resultados", resultados.size()));
        });
        return conciliacion(fecha);
    }

    /**
     * E-11 (R-02): también en un archivo íntegro el nombre es texto externo que se guarda en la fila; si tiene forma de PAN se
     * guarda el marcador. Los registros y los totales (ya verificados) no cambian.
     */
    private static ArchivoLiquidacion conNombreParaEvidencia(ArchivoLiquidacion a) {
        return new ArchivoLiquidacion(a.fechaLiquidacion(), TextoNoConfiable.paraEvidencia(a.nombreArchivo(), TextoNoConfiable.MAX_NOMBRE_ARCHIVO),
                a.hashArchivo(), a.hashValido(), a.totalRegistros(), a.montoTotalCts(), a.registros());
    }

    /**
     * E-7 (C-10, R-19): un archivo íntegro que declara otra fecha (o ninguna) no es el de este día. Conciliarlo marcaría
     * {@code falta_suiche} y reversaría cada pago capturado del día pedido, y lo dejaría guardado bajo la fecha ajena. Se rechaza
     * con 502 SIN registrar fila de archivo ni resultados (el reintento queda abierto); solo queda la auditoría, en su propia
     * transacción, con las dos fechas y el hash (sin el nombre, E-11). Solo aplica con hash válido: con hash inválido la cuarentena se registra antes y con la fecha solicitada.
     */
    private ErrorNegocio archivoDeOtraFecha(LocalDate fecha, ArchivoLiquidacion archivo) {
        log.warn("Archivo de liquidación rechazado: se pidió el {} y el suiche entregó uno íntegro declarado {}", fecha, archivo.fechaLiquidacion());
        tx.executeWithoutResult(s -> {
            Map<String, Object> detalle = new LinkedHashMap<>();
            detalle.put("fecha", fecha.toString());
            detalle.put("fechaDeclarada", String.valueOf(archivo.fechaLiquidacion()));
            // E-11: sin el nombre (bastan las dos fechas y el hash para correlacionar) y el hash pasa por la guarda de PAN
            detalle.put("hashDeclarado", String.valueOf(TextoNoConfiable.paraEvidencia(archivo.hashArchivo(), TextoNoConfiable.MAX_HASH)));
            auditoria.registrar(Actor.sistema, null, "CONCILIACION_ARCHIVO_FECHA_DISTINTA", "ARCHIVO_LIQUIDACION", null, detalle);
        });
        return ErrorNegocio.servicioExterno("El suiche entregó un archivo de liquidación de otra fecha: no se concilió nada");
    }

    /**
     * E-9 (C-12, parte corregida): un intento previo dejó la fila en {@code recibido} con sus registros; si la descarga nueva
     * (íntegra) trae otro hash, es OTRO archivo. Conciliarlo ligaría resultados a líneas del archivo guardado. Se rechaza con 502,
     * sin resultados, transiciones ni reversos, y queda en auditoría con los dos hashes. Con el mismo hash se reanuda.
     */
    private ErrorNegocio archivoDistintoDelRecibido(LocalDate fecha, ArchivoGuardado previo, ArchivoLiquidacion archivo) {
        log.warn("Archivo de liquidación del {} rechazado: su hash no coincide con el del archivo ya recibido (fila {})", fecha, previo.idArchivo());
        tx.executeWithoutResult(s -> {
            Map<String, Object> detalle = new LinkedHashMap<>();
            detalle.put("fecha", fecha.toString());
            detalle.put("hashRecibido", String.valueOf(TextoNoConfiable.paraEvidencia(previo.hashArchivo(), TextoNoConfiable.MAX_HASH)));
            detalle.put("hashNuevo", String.valueOf(TextoNoConfiable.paraEvidencia(archivo.hashArchivo(), TextoNoConfiable.MAX_HASH)));
            auditoria.registrar(Actor.sistema, null, "CONCILIACION_ARCHIVO_DISTINTO_DEL_RECIBIDO", "ARCHIVO_LIQUIDACION", previo.idArchivo(), detalle);
        });
        return ErrorNegocio.servicioExterno("El suiche entregó un archivo distinto del ya recibido para esa fecha: no se concilió nada");
    }

    /**
     * R-19 / U-14: el SHA-256 del archivo no coincide con su contenido ⇒ cuarentena ANTES de cualquier efecto. Se registra
     * solo la cabecera con estatus {@code hash_invalido}; no se insertan resultados, no hay transiciones de pago ni reversos
     * en el suiche. Queda en auditoría y el backoffice abre un caso (evento {@link ArchivoLiquidacionRechazado}).
     */
    private ResumenConciliacion cuarentena(LocalDate fecha, ArchivoLiquidacion recibido, Long idPrevio) {
        // La cabecera no está verificada: se sanea y acota UNA vez y ese mismo valor va al log, la auditoría, el evento (caso) y la fila.
        ArchivoLiquidacion archivo = new ArchivoLiquidacion(recibido.fechaLiquidacion(),
                TextoNoConfiable.paraEvidencia(recibido.nombreArchivo(), TextoNoConfiable.MAX_NOMBRE_ARCHIVO),
                TextoNoConfiable.paraEvidencia(recibido.hashArchivo(), TextoNoConfiable.MAX_HASH), false, recibido.totalRegistros(),
                recibido.montoTotalCts(), List.of());
        boolean intentoPrevio = idPrevio != null;
        log.warn("Archivo de liquidación {} del {} en cuarentena: su SHA-256 no coincide con el contenido{}", archivo.nombreArchivo(), fecha,
                intentoPrevio ? " (la fila tenía un intento previo con hash válido)" : "");
        String motivo = "El SHA-256 declarado no coincide con el contenido del archivo" + (intentoPrevio
                ? ". La fila tenía un intento previo con hash válido: revisar resultados parciales"
                : "");
        tx.executeWithoutResult(s -> {
            long id;
            if (intentoPrevio) {
                repo.actualizarEstatusArchivo(idPrevio, "hash_invalido");   // quedó "recibido" de un intento previo interrumpido
                id = idPrevio;
            } else {
                id = repo.insertarArchivoEnCuarentena(fecha, archivo, reloj.ahora());
            }
            Map<String, Object> detalle = new LinkedHashMap<>();
            detalle.put("fecha", fecha.toString());
            detalle.put("nombreArchivo", String.valueOf(archivo.nombreArchivo()));
            detalle.put("hashDeclarado", String.valueOf(archivo.hashArchivo()));
            detalle.put("registrosDeclarados", archivo.totalRegistros());
            detalle.put("motivo", motivo);
            detalle.put("intentoPrevio", intentoPrevio);
            if (intentoPrevio) {
                detalle.put("idArchivoPrevio", idPrevio);
            }
            auditoria.registrar(Actor.sistema, null, "CONCILIACION_ARCHIVO_EN_CUARENTENA", "ARCHIVO_LIQUIDACION", id, detalle);
            eventos.publishEvent(new ArchivoLiquidacionRechazado(fecha, id, archivo.nombreArchivo(), motivo));
        });
        return conciliacion(fecha);
    }

    /** El resultado de integridad se deriva del estatus persistido: una consulta posterior no pierde la invalidez. */
    @Override
    @Transactional(readOnly = true)
    public ResumenConciliacion conciliacion(LocalDate fecha) {
        var a = repo.archivo(fecha).orElse(null);
        if (a == null) {
            return new ResumenConciliacion(fecha, null, null, false, "sin_archivo", 0, 0, 0, 0, List.of());
        }
        boolean hashValido = !"hash_invalido".equals(a.estatus());
        List<Conciliador.Resultado> res = repo.resultados(a.idArchivo());
        int conciliados = (int) res.stream().filter(r -> !r.diferencia()).count();
        return new ResumenConciliacion(fecha, a.nombreArchivo(), a.hashArchivo(), hashValido, a.estatus(), a.totalRegistros(), a.montoTotalCts(),
                conciliados, res.size() - conciliados,
                res.stream().map(r -> new LineaResultado(r.idPago(), r.linea(), r.tipo().name(), r.diferenciaCts())).toList());
    }

    @Override
    @Transactional(readOnly = true)
    public ResumenDia resumenDelDia(long idUsuario, LocalDate fecha) {
        var uso = repo.usoDelDia(idUsuario, fecha.atStartOfDay(reloj.zona()).toOffsetDateTime(),
                fecha.plusDays(1).atStartOfDay(reloj.zona()).toOffsetDateTime());
        return new ResumenDia(uso.montoCts(), uso.operaciones());
    }

    @Override
    public int resolverEnVerificacion() {
        int n = 0;
        for (PagoTdc p : repo.pagosPorEstado(EstadoPago.EN_VERIFICACION, 200)) {
            try {
                procesador.verificar(p);
                n++;
            } catch (RuntimeException e) {
                // 2026-11-27-r02 ronda 3 (H-R2-01): texto propio (ErrorNegocio, acotado y sin forma de PAN) o solo la clase; nunca
                // getMessage() de una excepción de la BD (su Detail cita los valores de la fila, p. ej. la referencia del suiche)
                log.warn("No se pudo verificar el pago {}: {}", p.idPago(), e instanceof ErrorNegocio negocio
                        ? negocio.codigo() + ": " + TextoNoConfiable.paraEvidencia(negocio.getMessage(), TextoNoConfiable.MAX_TEXTO_LIBRE)
                        : e.getClass().getSimpleName());
            }
        }
        for (PagoTdc p : repo.pagosPorEstado(EstadoPago.AUTORIZADO, 200)) {
            // autorizados huérfanos (p. ej. caída del núcleo entre autorización y captura)
            if (p.fechaHoraCreacion().isBefore(reloj.ahora().minusMinutes(2))) {
                try {
                    procesador.procesar(p.idPago());
                    n++;
                } catch (RuntimeException e) {
                    // 2026-11-27-r02 ronda 3 (H-R2-01): ídem
                    log.warn("No se pudo capturar el pago {}: {}", p.idPago(), e instanceof ErrorNegocio negocio
                            ? negocio.codigo() + ": " + TextoNoConfiable.paraEvidencia(negocio.getMessage(), TextoNoConfiable.MAX_TEXTO_LIBRE)
                            : e.getClass().getSimpleName());
                }
            }
        }
        return n;
    }
}
