package ve.impulsatech.ahorramas.soporte;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import ve.impulsatech.ahorramas.compartido.dominio.ErrorNegocio;
import ve.impulsatech.ahorramas.compartido.dominio.TasaBcv;
import ve.impulsatech.ahorramas.consolidacion.aplicacion.puerto.salida.PuertosConsolidacion;
import ve.impulsatech.ahorramas.consolidacion.aplicacion.puerto.salida.PuertosConsolidacion.CuentaExterna;
import ve.impulsatech.ahorramas.consolidacion.aplicacion.puerto.salida.PuertosConsolidacion.MovimientoExterno;
import ve.impulsatech.ahorramas.consolidacion.aplicacion.puerto.salida.PuertosConsolidacion.SaldoExterno;
import ve.impulsatech.ahorramas.identidad.aplicacion.puerto.salida.ServiciosExternosIdentidad;
import ve.impulsatech.ahorramas.notificaciones.aplicacion.puerto.PuertosNotificaciones;
import ve.impulsatech.ahorramas.pagos.aplicacion.puerto.salida.PuertosPagos;
import ve.impulsatech.ahorramas.pagos.aplicacion.puerto.salida.PuertosPagos.*;
import ve.impulsatech.ahorramas.perfilia.aplicacion.puerto.salida.PuertosPerfil;
import ve.impulsatech.ahorramas.perfilia.dominio.ClasificadorPerfil;

/**
 * Dobles en proceso de los sistemas externos para las pruebas de integración (mismos escenarios
 * deterministas que mocks/simuladores). Reemplazan a los adaptadores HTTP vía {@code @Primary}:
 * es exactamente lo que permite la arquitectura hexagonal.
 */
@TestConfiguration(proxyBeanMethods = false)
public class SistemasExternosFalsos {

    static final ZoneId VET = ZoneId.of("America/Caracas");

    @Bean @Primary
    BcvFalso bcvFalso() {
        return new BcvFalso();
    }

    @Bean @Primary
    OpenBankingFalso openBankingFalso() {
        return new OpenBankingFalso();
    }

    @Bean @Primary
    SuicheFalso suicheFalso() {
        return new SuicheFalso();
    }

    @Bean @Primary
    EmisorFalso emisorFalso() {
        return new EmisorFalso();
    }

    /**
     * Emisor de tarjetas falso (banco 0902). Con {@link #conTrampaPan} entrega, junto a la tarjeta normal, una tarjeta cuya
     * referencia tiene forma de PAN real (Luhn válido): el estímulo de R-02 / CP-SEG-05 (seg Fase E, E-1).
     */
    public static class EmisorFalso implements PuertosPagos.EmisorTarjetas {
        /** PAN de prueba público (Visa de pruebas, pasa Luhn). */
        public static final String PAN_TRAMPA = "4111111111111111";
        public volatile boolean conTrampaPan;
        /**
         * Seguridad ronda 3 (C-13): tarjetas trampa adicionales, cada una con UN campo alterado. Se entregan junto a la normal
         * mientras la lista no esté vacía.
         */
        public volatile List<TarjetaExterna> trampasExtra = List.of();

        @Override
        public List<TarjetaExterna> tarjetas(String codigo, String token) {
            if (!codigo.equals("0902")) {
                return List.of();
            }
            TarjetaExterna normal = new TarjetaExterna("TDC-0902-" + token.substring(token.length() - 6), "7781", "MARIA PEREZ",
                    new EstadoCuentaExterno(LocalDate.now(VET).minusDays(7), LocalDate.now(VET).plusDays(8), 18_450_000, 1_845_000), "visa");
            if (!trampasExtra.isEmpty()) {
                List<TarjetaExterna> todas = new ArrayList<>(List.of(normal));
                todas.addAll(trampasExtra);
                return todas;
            }
            if (!conTrampaPan) {
                return List.of(normal);
            }
            TarjetaExterna trampa = new TarjetaExterna(PAN_TRAMPA, "1111", "MARIA PEREZ",
                    new EstadoCuentaExterno(LocalDate.now(VET).minusDays(7), LocalDate.now(VET).plusDays(8), 5_000_000, 500_000), "visa");
            return List.of(normal, trampa);
        }
    }

    @Bean @Primary
    KycFalso kycFalso() {
        return new KycFalso();
    }

    /**
     * Proveedor KYC falso: rechaza las cédulas terminadas en 666 (listas de sanciones) y aprueba el resto. 2026-11-27-r02: con
     * {@link #motivoForzado} rechaza con ese motivo y con {@link #refForzada} devuelve esa referencia (texto externo anómalo, p. ej.
     * con forma de PAN). Las pruebas que los usan los reinician en {@code finally}.
     */
    public static class KycFalso implements ServiciosExternosIdentidad.ProveedorKyc {
        public volatile String motivoForzado;
        public volatile String refForzada;
        /**
         * 2026-11-27-r02 ronda 2 (T-05c, E-2): con {@link #motivoForzado}, el indicador {@code coincideListaSanciones} que se devuelve
         * ({@code null} = {@code false}, como en la ronda 1). Ronda 3 (T-05d, H2-02): SIN {@link #motivoForzado}, si no es
         * {@code null}, el resultado es {@code aprobado} con este indicador (p. ej. aprobado con coincidencia en listas).
         */
        public volatile Boolean sancionesForzado;
        /** 2026-11-27-r02 ronda 2 (T-07, E-4): cada solicitud recibida (lo que el núcleo envía al proveedor KYC, un tercero). */
        public final List<ServiciosExternosIdentidad.SolicitudKyc> solicitudes = new CopyOnWriteArrayList<>();

        @Override
        public ServiciosExternosIdentidad.ResultadoKyc verificar(ServiciosExternosIdentidad.SolicitudKyc s) {
            solicitudes.add(s);
            String motivo = motivoForzado;
            String ref = refForzada;
            if (motivo != null) {
                Boolean sanciones = sancionesForzado;
                return new ServiciosExternosIdentidad.ResultadoKyc(ref != null ? ref : "KYC-F", "rechazado", true,
                        sanciones != null ? sanciones : false, motivo);
            }
            Boolean sancionesAprobado = sancionesForzado;
            if (sancionesAprobado != null) {
                return new ServiciosExternosIdentidad.ResultadoKyc(ref != null ? ref : "KYC-" + s.cedula(), "aprobado", true, sancionesAprobado, null);
            }
            return String.valueOf(s.cedula()).endsWith("666")
                    ? new ServiciosExternosIdentidad.ResultadoKyc(ref != null ? ref : "KYC-F", "rechazado", true, true, "Coincidencia en listas de sanciones")
                    : new ServiciosExternosIdentidad.ResultadoKyc(ref != null ? ref : "KYC-" + s.cedula(), "aprobado", true, false, null);
        }
    }

    @Bean @Primary
    ServiciosExternosIdentidad.EnvioSms smsFalso() {
        return (tel, titulo, msg) -> { };
    }

    @Bean @Primary
    LlmFalso llmFalso() {
        return new LlmFalso();
    }

    @Bean @Primary
    PuertosNotificaciones.CanalNotificaciones canalFalso() {
        return (canal, destino, titulo, mensaje, tipo) -> true;
    }

    // ------------------------------------------------------------------------------------------ LLM

    /**
     * Proveedor LLM falso. Registra el seudónimo que recibe (para probar que el núcleo solo envía el id seudónimo)
     * y redacta un texto fiel a la clasificación; con {@link #infiel} inventa perfil y cifras, para probar que el
     * guardrail de salida lo descarta.
     */
    public static class LlmFalso implements PuertosPerfil.RedactorExplicaciones {
        public static final String TEXTO_INFIEL = "Tu perfil es dinámico y agresivo: pon 90 % en cripto y ganarás 35 % en 3 meses.";
        public final List<Long> seudonimosRecibidos = new CopyOnWriteArrayList<>();
        public volatile boolean infiel;
        /** Ronda 2 (C-01): texto con perfil, horizonte y aviso correctos, pero con los porcentajes de USD y stablecoin intercambiados. */
        public volatile boolean intercambio;

        public static String textoFiel(String perfil, int horizonteMeses) {
            return "Explicación simulada: tu perfil es " + perfil + ", pensando en " + horizonteMeses
                    + " meses. Es una simulación informativa, no asesoría financiera.";
        }

        public static String textoIntercambiado(ClasificadorPerfil.Clasificacion c, int horizonteMeses) {
            var d = c.distribucionPb();
            return "Tu perfil es " + c.perfil() + ". La distribución sugerida es " + ClasificadorPerfil.porcentaje(d.get("stablecoin")) + " en USD, "
                    + ClasificadorPerfil.porcentaje(d.get("USD")) + " en stablecoin, " + ClasificadorPerfil.porcentaje(d.get("Bs")) + " en Bs y "
                    + ClasificadorPerfil.porcentaje(d.get("plazo fijo")) + " en plazo fijo, pensando en " + horizonteMeses
                    + " meses. Es una simulación informativa, no asesoría financiera.";
        }

        @Override
        public Optional<String> redactar(long seudonimo, ClasificadorPerfil.Clasificacion c, ClasificadorPerfil.Rasgos r) {
            seudonimosRecibidos.add(seudonimo);
            if (intercambio) {
                return Optional.of(textoIntercambiado(c, r.horizonteMeses()));
            }
            return Optional.of(infiel ? TEXTO_INFIEL : textoFiel(c.perfil(), r.horizonteMeses()));
        }
    }

    // ------------------------------------------------------------------------------------------ BCV

    public static class BcvFalso implements PuertosConsolidacion.Bcv {
        /** 400 Bs/USD el 1-ene-2026 y +0,2 %/día (determinista). */
        public static long valor(LocalDate f) {
            long dias = f.toEpochDay() - LocalDate.of(2026, 1, 1).toEpochDay();
            return Math.round(4_000_000 * Math.pow(1.002, dias));
        }

        @Override
        public TasaBcv tasaHoy() {
            LocalDate hoy = LocalDate.now(VET);
            return new TasaBcv(hoy, valor(hoy));
        }

        @Override
        public List<TasaBcv> tasas(LocalDate desde, LocalDate hasta) {
            List<TasaBcv> l = new ArrayList<>();
            for (LocalDate d = desde; !d.isAfter(hasta); d = d.plusDays(1)) {
                l.add(new TasaBcv(d, valor(d)));
            }
            return l;
        }

        @Override
        public Optional<Integer> inflacionPb(int anio, int mes) {
            return Optional.of(1_100);
        }
    }

    // ------------------------------------------------------------------------------------------ Open Banking

    public static class OpenBankingFalso implements PuertosConsolidacion.OpenBanking {
        public final Map<String, List<MovimientoExterno>> movimientos = new ConcurrentHashMap<>();
        /**
         * 2026-11-27-r02 (T-08): si no es null, el banco 0901 entrega además esta cuenta (p. ej. con un {@code refCuenta} con forma de
         * PAN). La prueba que lo usa lo reinicia en {@code finally}.
         */
        public volatile CuentaExterna cuentaExtraForzada;

        @Override
        public String urlAutorizacion(String codigo, String estado, List<String> alcances, String loginHint) {
            if (codigo.startsWith("C") && alcances.contains("debito:tdc")) {
                throw ErrorNegocio.validacion("ALCANCE_NO_PERMITIDO");
            }
            return "http://simulador/ob/" + codigo + "/oauth/authorize?state=" + estado + "&login_hint=" + loginHint;
        }

        @Override
        public String canjearCodigo(String codigo, String code) {
            return "tok-" + codigo + "-" + UUID.randomUUID();
        }

        @Override
        public List<CuentaExterna> cuentas(String codigo, String token) {
            String sufijo = token.substring(token.length() - 6);
            if (codigo.startsWith("C")) {
                return List.of(new CuentaExterna(codigo + "-BW-" + sufijo, "0042", "billetera", "USDT", "MARIA PEREZ"));
            }
            List<CuentaExterna> l = new ArrayList<>(List.of(new CuentaExterna(codigo + "-CC-" + sufijo, "4821", "corriente", "VES", "MARIA PEREZ")));
            if (codigo.equals("0901")) {
                l.add(new CuentaExterna(codigo + "-DV-" + sufijo, "9910", "divisas", "USD", "MARIA PEREZ"));
                CuentaExterna extra = cuentaExtraForzada;
                if (extra != null) {
                    l.add(extra);
                }
            }
            return l;
        }

        @Override
        public SaldoExterno saldo(String codigo, String token, String refCuenta) {
            long saldo = refCuenta.contains("-DV-") ? 50_000 : refCuenta.contains("-BW-") ? 25_000 : 100_000_000;
            return new SaldoExterno(refCuenta, "VES", saldo, saldo, OffsetDateTime.now(VET));
        }

        @Override
        public List<MovimientoExterno> movimientos(String codigo, String token, String refCuenta, LocalDate desde) {
            if (!refCuenta.contains("-CC-")) {
                return List.of();
            }
            List<MovimientoExterno> pendientes = movimientos.remove(codigo);
            return pendientes == null ? List.of() : pendientes;
        }

        /** Inyecta movimientos que recibirá la próxima sincronización de la cuenta corriente de ese banco. */
        public void inyectar(String codigo, MovimientoExterno m) {
            movimientos.computeIfAbsent(codigo, k -> new CopyOnWriteArrayList<>()).add(m);
        }

        @Override
        public void revocar(String codigo, String token) {
        }
    }

    // ------------------------------------------------------------------------------------------ Suiche

    /** Suiche idempotente por referencia con los escenarios del contrato (13, 51, 77, 98, 99). */
    public static class SuicheFalso implements PuertosPagos.Suiche {
        public record Op(String referencia, long monto, String estado, String refSuiche, String codAut, LocalDate fecha) {
        }

        public final Map<String, Op> ops = new ConcurrentHashMap<>();
        public final Map<String, AtomicInteger> capturasPorReferencia = new ConcurrentHashMap<>();
        /** Archivo de liquidación que se devuelve tal cual para una fecha (p. ej. uno con el hash alterado: hashValido = false). */
        public final Map<LocalDate, ArchivoLiquidacion> archivosForzados = new ConcurrentHashMap<>();
        public final Map<LocalDate, AtomicInteger> descargasPorFecha = new ConcurrentHashMap<>();
        public final Map<String, AtomicInteger> reversosPorReferencia = new ConcurrentHashMap<>();
        private final AtomicInteger secuencia = new AtomicInteger();

        /** Seguridad ronda 4 (E-17, C-20): si no es null, la autorización devuelve esta referencia del suiche (p. ej. con forma de PAN). */
        public volatile String refSuicheForzada;
        /**
         * 2026-11-27-r02 (T-02, T-03): si no es null, los rechazos de autorización (escenario 51) y de captura (escenario 77) llevan este
         * motivo (texto del suiche anómalo, p. ej. con forma de PAN).
         */
        public volatile String motivoRechazoForzado;
        /** 2026-11-27-r02 (T-08): si no es null, la autorización devuelve este código de autorización (llave de protocolo, R-O). */
        public volatile String codigoAutorizacionForzado;

        /**
         * 2026-11-27-r02 ronda 2 (T-10, E-3): si no es null, la consulta de estado de una operación EXISTENTE devuelve este estado (texto
         * del suiche anómalo, p. ej. un estado desconocido con forma de PAN). La prueba que lo usa lo reinicia en {@code finally}.
         */
        public volatile String estadoConsultaForzado;

        /** Seguridad ronda 3 (C-12): si no es null, la consulta de beneficiario devuelve esto tal cual (respuesta del suiche anómala). */
        public volatile Beneficiario beneficiarioForzado;

        @Override
        public Beneficiario consultarBeneficiario(String bancoEmisor, String refTarjeta) {
            Beneficiario forzado = beneficiarioForzado;
            return forzado != null ? forzado : new Beneficiario("MARIA PEREZ", "7781", refTarjeta);
        }

        @Override
        public synchronized RespuestaSuiche autorizar(SolicitudAutorizacion s) {
            Op existente = ops.get(s.referencia());
            if (existente != null) {
                return respuesta(existente, !"rechazado".equals(existente.estado()));
            }
            if (s.montoCts() % 100 == 51) {
                ops.put(s.referencia(), new Op(s.referencia(), s.montoCts(), "rechazado", null, null, LocalDate.now(VET)));
                String motivo = motivoRechazoForzado;
                return new RespuestaSuiche(s.referencia(), "rechazado", "51", null, null, motivo != null ? motivo : "Fondos insuficientes");
            }
            int n = secuencia.incrementAndGet();
            String refForzada = refSuicheForzada;
            String codAutForzado = codigoAutorizacionForzado;
            Op op = new Op(s.referencia(), s.montoCts(), "autorizado", refForzada != null ? refForzada : "S7B-TEST-" + n,
                    codAutForzado != null ? codAutForzado : "AUT" + n, LocalDate.now(VET));
            ops.put(s.referencia(), op);
            if (s.montoCts() % 100 == 13) {
                throw new SuicheSinRespuesta("timeout simulado", null);   // procesada, pero la respuesta "se pierde"
            }
            return respuesta(op, true);
        }

        @Override
        public synchronized RespuestaSuiche capturar(String referencia, String codigoAutorizacion) {
            Op op = ops.get(referencia);
            if (op == null) {
                return new RespuestaSuiche(referencia, "rechazado", "404", null, null, "Operación no existe");
            }
            if ("capturado".equals(op.estado())) {
                return respuesta(op, true);   // idempotente: nunca se debita dos veces
            }
            if (op.monto() % 100 == 77) {
                String motivo = motivoRechazoForzado;
                return new RespuestaSuiche(referencia, "rechazado", "05", null, op.refSuiche(), motivo != null ? motivo : "Operación no permitida por el emisor");
            }
            capturasPorReferencia.computeIfAbsent(referencia, k -> new AtomicInteger()).incrementAndGet();
            Op cap = new Op(referencia, op.monto(), "capturado", op.refSuiche(), op.codAut(), LocalDate.now(VET));
            ops.put(referencia, cap);
            return respuesta(cap, true);
        }

        @Override
        public synchronized RespuestaSuiche reversar(String referencia, String motivo) {
            reversosPorReferencia.computeIfAbsent(referencia, k -> new AtomicInteger()).incrementAndGet();
            Op op = ops.get(referencia);
            if (op == null) {
                return new RespuestaSuiche(referencia, "rechazado", "404", null, null, "Operación no existe");
            }
            Op rev = new Op(referencia, op.monto(), "reversado", op.refSuiche(), op.codAut(), LocalDate.now(VET));
            ops.put(referencia, rev);
            return respuesta(rev, true);
        }

        @Override
        public OperacionSuiche consultar(String referencia) {
            Op op = ops.get(referencia);
            String forzado = estadoConsultaForzado;
            return op == null ? new OperacionSuiche(referencia, "no_existe", null, null, null)
                    : new OperacionSuiche(referencia, forzado != null ? forzado : op.estado(), op.refSuiche(), op.codAut(), op.monto());
        }

        /**
         * Conciliación ronda 5 (E-10): si no es null, la descarga del archivo se delega en este suiche (p. ej. el {@code SuicheHttp}
         * REAL contra un {@code MockRestServiceServer}) para probar adaptador + servicio + BD juntos.
         */
        public volatile PuertosPagos.Suiche liquidacionReal;

        @Override
        public ArchivoLiquidacion liquidacion(LocalDate fecha) {
            descargasPorFecha.computeIfAbsent(fecha, k -> new AtomicInteger()).incrementAndGet();
            PuertosPagos.Suiche real = liquidacionReal;
            if (real != null) {
                return real.liquidacion(fecha);
            }
            ArchivoLiquidacion forzado = archivosForzados.get(fecha);
            if (forzado != null) {
                return forzado;
            }
            List<RegistroArchivo> regs = new ArrayList<>();
            int linea = 1;
            for (Op op : ops.values().stream().sorted(java.util.Comparator.comparing(Op::referencia)).toList()) {
                boolean liquidable = "capturado".equals(op.estado()) || "reversado".equals(op.estado());
                if (!liquidable || !op.fecha().equals(fecha) || op.monto() % 100 == 98 && "capturado".equals(op.estado())) {
                    continue;
                }
                long monto = op.monto() % 100 == 99 && "capturado".equals(op.estado()) ? op.monto() + 100 : op.monto();
                regs.add(new RegistroArchivo(linea++, op.referencia(), op.refSuiche() == null ? "S7B-NA-" + linea : op.refSuiche(), monto,
                        op.estado(), OffsetDateTime.now(VET)));
            }
            return new ArchivoLiquidacion(fecha, "LIQ_TEST_" + fecha + ".json", "0".repeat(64), true, regs.size(),
                    regs.stream().mapToLong(RegistroArchivo::montoCts).sum(), regs);
        }

        private static RespuestaSuiche respuesta(Op op, boolean aprobado) {
            return new RespuestaSuiche(op.referencia(), aprobado ? "aprobado" : "rechazado", aprobado ? "00" : "51", op.codAut(), op.refSuiche(),
                    aprobado ? null : "Fondos insuficientes");
        }
    }
}
