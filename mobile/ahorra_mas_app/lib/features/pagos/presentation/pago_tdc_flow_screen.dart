import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';

import '../../../core/api/api_exception.dart';
import '../../../core/di/providers.dart';
import '../../../core/money/dinero.dart';
import '../../../core/theme/app_theme.dart';
import '../../../core/widgets/comunes.dart';
import '../../../core/widgets/dinero_widgets.dart';
import '../../../core/widgets/libreta.dart';
import '../../../core/widgets/step_up.dart';
import '../../auth/domain/auth_models.dart';
import '../../consolidacion/domain/consolidacion_models.dart';
import '../../consolidacion/presentation/consolidacion_providers.dart';
import '../../puntos/presentation/puntos_providers.dart';
import '../domain/intento_pago.dart';
import '../domain/pagos_models.dart';
import 'pagos_providers.dart';

/// Flujo F2 de pago de TDC:
/// 1. tarjeta → 2. cuenta origen + monto + cotización → 3. confirmar beneficiario →
/// 4. PIN + OTP (step-up `pin_otp`) → `POST /pagos-tdc` con `Idempotency-Key` → resultado.
class PagoTdcFlowScreen extends ConsumerStatefulWidget {
  const PagoTdcFlowScreen({super.key, this.tarjeta});

  final Tarjeta? tarjeta;

  @override
  ConsumerState<PagoTdcFlowScreen> createState() => _PagoTdcFlowScreenState();
}

class _PagoTdcFlowScreenState extends ConsumerState<PagoTdcFlowScreen> {
  late final ServicioPagoTdc _servicio;
  int _paso = 0;
  Tarjeta? _tarjeta;
  CuentaOrigen? _cuenta;
  final _monto = TextEditingController();
  final _formMonto = GlobalKey<FormState>();
  Cotizacion? _cotizacion;
  Beneficiario? _beneficiario;
  bool _beneficiarioOk = false;
  StepUp? _stepUp;
  bool _ocupado = false;
  String? _errorReintentable;

  @override
  void initState() {
    super.initState();
    _servicio = ServicioPagoTdc(ref.read(pagosRepositoryProvider));
    _tarjeta = widget.tarjeta;
    if (_tarjeta != null) _paso = 1;
  }

  @override
  void dispose() {
    _monto.dispose();
    super.dispose();
  }

  Future<void> _ejecutar(Future<void> Function() accion) async {
    setState(() => _ocupado = true);
    try {
      await accion();
    } catch (e) {
      if (mounted) mostrarError(context, e);
    } finally {
      if (mounted) setState(() => _ocupado = false);
    }
  }

  Future<void> _cotizar() async {
    if (_cuenta == null) {
      mostrarMensaje(context, 'Elige la cuenta de origen.');
      return;
    }
    if (!_formMonto.currentState!.validate()) return;
    final monto = Dinero.parsear(_monto.text)!;
    await _ejecutar(() async {
      final c = await ref.read(pagosRepositoryProvider).cotizacion(monto);
      if (c.totalCts > _cuenta!.saldoCts) {
        throw const ApiException(
            codigo: 'VALIDACION', mensaje: 'El total con comisión supera el saldo de la cuenta de origen.');
      }
      setState(() => _cotizacion = c);
    });
  }

  Future<void> _consultarBeneficiario() async {
    await _ejecutar(() async {
      final b = await ref.read(pagosRepositoryProvider).beneficiario(_tarjeta!.idTarjeta);
      setState(() {
        _beneficiario = b;
        _beneficiarioOk = false;
        _paso = 2;
      });
    });
  }

  /// Tasa BCV vigente: solo para mostrar la equivalencia en USD (referencial, rotulada con su
  /// fecha). No interviene en el monto enviado, que sigue siendo [Cotizacion.montoCts] en Bs.
  /// La suscripción (`watch`) se hace en [build]; aquí solo se lee (también se usa en [_pagar]).
  Tasa? get _tasa => ref.read(tasaHoyProvider).value;

  String _conUsd(int bsCts, {bool rotular = false}) {
    final t = _tasa;
    final eq = Equivalencia.usdDeBs(bsCts, t?.valorBsX10000, fechaTasa: t?.fecha, rotular: rotular);
    return eq == null ? Dinero.bs(bsCts) : '${Dinero.bs(bsCts)} ($eq)';
  }

  SolicitudPagoTdc get _solicitud => SolicitudPagoTdc(
        idTarjeta: _tarjeta!.idTarjeta,
        idCuentaOrigen: _cuenta!.idCuenta,
        montoCts: _cotizacion!.montoCts,
        beneficiarioConfirmado: _beneficiarioOk,
      );

  Future<void> _pagar() async {
    final solicitud = _solicitud;
    _servicio.prepararIntento(solicitud);
    var stepUp = _stepUp;
    if (stepUp == null || !stepUp.vigente(DateTime.now()) || stepUp.nivel != NivelStepUp.pinOtp) {
      stepUp = await solicitarStepUp(
        context,
        conOtp: true,
        motivo: 'Pagar ${_conUsd(_cotizacion!.totalCts, rotular: true)} a la TDC •••• ${_tarjeta!.ultimos4} '
            'desde ${_cuenta!.nombreVisible}.',
      );
      if (stepUp == null || !mounted) return;
      _stepUp = stepUp;
    }
    setState(() {
      _ocupado = true;
      _errorReintentable = null;
    });
    try {
      final pago = await _servicio.pagar(solicitud, stepUp: stepUp.token);
      ref.invalidate(pagosProvider);
      ref.invalidate(limitesProvider);
      ref.invalidate(tarjetasProvider);
      ref.invalidate(cuentasOrigenProvider);
      ref.invalidate(consolidadoProvider);
      refrescarPuntos(ref);
      if (mounted) context.pushReplacement('/pagar/pago/${pago.idPago}', extra: pago);
    } on ApiException catch (e) {
      if (!mounted) return;
      if (e.stepUpRequerido) {
        _stepUp = null;
        mostrarError(context, e);
      } else if (ServicioPagoTdc.esReintentable(e)) {
        // Mismo intento ⇒ misma Idempotency-Key: reintentar nunca duplica el pago.
        setState(() => _errorReintentable = e.mensaje);
      } else {
        mostrarError(context, e);
      }
    } finally {
      if (mounted) setState(() => _ocupado = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    ref.watch(tasaHoyProvider);
    return Scaffold(
      appBar: AppBar(title: const Text('Pagar TDC')),
      body: Stepper(
        currentStep: _paso,
        controlsBuilder: (_, _) => const SizedBox.shrink(),
        onStepTapped: (i) {
          if (i < _paso && !_ocupado) setState(() => _paso = i);
        },
        steps: [
          Step(
            title: const Text('Tarjeta'),
            subtitle: _tarjeta == null ? null : Text('${_tarjeta!.banco} •••• ${_tarjeta!.ultimos4}'),
            isActive: _paso >= 0,
            state: _paso > 0 ? StepState.complete : StepState.indexed,
            content: _PasoTarjeta(
              alElegir: (t) => setState(() {
                _tarjeta = t;
                _paso = 1;
              }),
            ),
          ),
          Step(
            title: const Text('Origen y monto'),
            // Encabezado persistente en los pasos 3 y 4: el «≈ $» lleva su fecha (Dos Monedas, R0-1).
            subtitle: _cotizacion == null ? null : Text(_conUsd(_cotizacion!.totalCts, rotular: true)),
            isActive: _paso >= 1,
            state: _paso > 1 ? StepState.complete : StepState.indexed,
            content: _tarjeta == null ? const SizedBox.shrink() : _pasoMonto(context),
          ),
          Step(
            title: const Text('Confirmar beneficiario'),
            isActive: _paso >= 2,
            state: _paso > 2 ? StepState.complete : StepState.indexed,
            content: _pasoBeneficiario(context),
          ),
          Step(
            title: const Text('Autorizar con PIN + SMS'),
            isActive: _paso >= 3,
            content: _pasoAutorizar(context),
          ),
        ],
      ),
    );
  }

  Widget _pasoMonto(BuildContext context) {
    final cuentas = ref.watch(cuentasOrigenProvider);
    final ec = _tarjeta!.estadoCuenta;
    return Form(
      key: _formMonto,
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: [
          const _RubricaEquivalencias(),
          VistaAsync<List<CuentaOrigen>>(
            valor: cuentas,
            alReintentar: () => ref.invalidate(cuentasOrigenProvider),
            datos: (lista) => lista.isEmpty
                ? const Text('No tienes cuentas en Bs con permiso de débito. Vincula un banco y '
                    'activa "Permitir débito para pagar mis TDC".')
                : DropdownButtonFormField<int>(
                    initialValue: _cuenta?.idCuenta,
                    isExpanded: true,
                    itemHeight: null,
                    decoration: const InputDecoration(labelText: 'Cuenta de origen (Bs)'),
                    // Cerrado, el campo muestra solo la cuenta; el saldo con su par Bs/USD se ve en el menú.
                    selectedItemBuilder: (_) => [
                      for (final c in lista) Text(c.nombreVisible, overflow: TextOverflow.ellipsis),
                    ],
                    items: [
                      for (final c in lista)
                        DropdownMenuItem(
                          value: c.idCuenta,
                          child: Column(
                            mainAxisSize: MainAxisSize.min,
                            crossAxisAlignment: CrossAxisAlignment.start,
                            children: [
                              Text(c.nombreVisible, overflow: TextOverflow.ellipsis),
                              Text(
                                'Saldo ${_conUsd(c.saldoCts)}',
                                overflow: TextOverflow.ellipsis,
                                style: AppTheme.cifra(
                                    tamano: 12, peso: FontWeight.w500, color: AhorraColores.of(context).tintaGris),
                              ),
                            ],
                          ),
                        ),
                    ],
                    onChanged: (id) => setState(() {
                      _cuenta = lista.firstWhere((c) => c.idCuenta == id);
                      _cotizacion = null;
                    }),
                  ),
          ),
          const SizedBox(height: 12),
          if (ec != null)
            Wrap(
              spacing: 8,
              children: [
                ActionChip(
                  label: Text('Mínimo ${_conUsd(ec.pagoMinimoCts)}'),
                  onPressed: () => setState(() {
                    _monto.text = Dinero.paraEditar(ec.pagoMinimoCts);
                    _cotizacion = null;
                  }),
                ),
                ActionChip(
                  label: Text('Total ${_conUsd(ec.saldoTotalCts)}'),
                  onPressed: () => setState(() {
                    _monto.text = Dinero.paraEditar(ec.saldoTotalCts);
                    _cotizacion = null;
                  }),
                ),
              ],
            ),
          const SizedBox(height: 8),
          CampoMonto(
            controller: _monto,
            etiqueta: 'Monto a pagar',
            prefijo: 'Bs ',
            // Equivalencia en vivo ("≈ $2,01 a tasa BCV 27 nov"); el monto enviado sigue siendo
            // el de la cotización, en Bs.
            tasaBsX10000: _tasa?.valorBsX10000,
            fechaTasa: _tasa?.fecha,
            alCambiar: (_) {
              if (_cotizacion != null) setState(() => _cotizacion = null);
            },
          ),
          const SizedBox(height: 12),
          if (_cotizacion != null) ...[
            Lamina(
              relleno: const EdgeInsets.fromLTRB(12, 10, 12, 10),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.stretch,
                children: [
                  _Linea('Monto', bsCts: _cotizacion!.montoCts, tasa: _tasa),
                  _Linea('Comisión', bsCts: _cotizacion!.comisionCts, tasa: _tasa),
                  const Filete(),
                  _Linea('Total a debitar', bsCts: _cotizacion!.totalCts, tasa: _tasa, fuerte: true),
                  _RotuloEquivalencia(tasa: _tasa),
                ],
              ),
            ),
            const SizedBox(height: 12),
            FilledButton(
              onPressed: _ocupado ? null : _consultarBeneficiario,
              child: const Text('Continuar'),
            ),
          ] else
            FilledButton.tonal(
              onPressed: _ocupado ? null : _cotizar,
              child: _ocupado
                  ? const SizedBox(width: 20, height: 20, child: CircularProgressIndicator(strokeWidth: 2))
                  : const Text('Ver comisión'),
            ),
        ],
      ),
    );
  }

  Widget _pasoBeneficiario(BuildContext context) {
    final b = _beneficiario;
    if (b == null) return const SizedBox.shrink();
    return Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      children: [
        Lamina(
          relleno: const EdgeInsets.symmetric(horizontal: 4, vertical: 2),
          child: ListTile(
            leading: const Icon(Icons.person_outline),
            title: Text(b.titular, style: const TextStyle(fontWeight: FontWeight.w700)),
            subtitle: Text('Tarjeta terminada en ${b.ultimos4} - ${_tarjeta!.banco}'),
          ),
        ),
        CheckboxListTile(
          contentPadding: EdgeInsets.zero,
          value: _beneficiarioOk,
          onChanged: (v) => setState(() => _beneficiarioOk = v ?? false),
          title: Text('Confirmo que el titular es ${b.titular} y la tarjeta termina en ${b.ultimos4}'),
          controlAffinity: ListTileControlAffinity.leading,
        ),
        FilledButton(
          onPressed: _beneficiarioOk ? () => setState(() => _paso = 3) : null,
          child: const Text('Es correcto'),
        ),
      ],
    );
  }

  Widget _pasoAutorizar(BuildContext context) {
    final c = _cotizacion;
    if (c == null || _cuenta == null || _tarjeta == null) return const SizedBox.shrink();
    final intento = _servicio.intentoActual;
    final colores = AhorraColores.of(context);
    final tasa = _tasa;
    final usdTotal = Equivalencia.usdDeBs(c.totalCts, tasa?.valorBsX10000);
    return Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      children: [
        Lamina(
          relleno: const EdgeInsets.fromLTRB(12, 10, 12, 10),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.stretch,
            children: [
              _Linea('Tarjeta', texto: '${_tarjeta!.banco} •••• ${_tarjeta!.ultimos4}'),
              _Linea('Desde', texto: _cuenta!.nombreVisible),
              const Filete(),
              _Linea('Total a debitar', bsCts: c.totalCts, tasa: tasa, fuerte: true),
              _RotuloEquivalencia(tasa: tasa),
            ],
          ),
        ),
        const SizedBox(height: 8),
        const Text('Te enviaremos un código por SMS. Confirma con tu PIN y ese código.'),
        if (_errorReintentable != null) ...[
          const SizedBox(height: 8),
          // Un error de red con el mismo intento es "en proceso", no un fallo: tono neutro, nunca rojo.
          Semantics(
            liveRegion: true,
            child: Container(
              key: const ValueKey('aviso-reintentable'),
              padding: const EdgeInsets.all(12),
              decoration: BoxDecoration(color: colores.hojaHonda, borderRadius: BorderRadius.circular(16)),
              child: Row(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Icon(Icons.schedule, size: 20, color: colores.enProceso),
                  const SizedBox(width: 10),
                  Expanded(
                    child: Text(
                      '$_errorReintentable\nPuedes reintentar con seguridad: usamos el mismo intento y nunca se cobra dos veces.',
                      style: TextStyle(color: colores.tinta),
                    ),
                  ),
                ],
              ),
            ),
          ),
        ],
        const SizedBox(height: 12),
        FilledButton.icon(
          key: const ValueKey('btn-pagar'),
          onPressed: _ocupado ? null : _pagar,
          icon: _ocupado
              ? const SizedBox(width: 18, height: 18, child: CircularProgressIndicator(strokeWidth: 2))
              : Icon(_errorReintentable == null ? Icons.lock_outline : Icons.refresh),
          label: _errorReintentable != null
              ? const Text('Reintentar pago')
              // "Pagar Bs X" y su equivalente se reducen juntos; nunca se cortan (DESIGN.md, Buttons).
              : FittedBox(
                  fit: BoxFit.scaleDown,
                  child: Row(
                    mainAxisSize: MainAxisSize.min,
                    children: [
                      Text('Pagar ${Dinero.bs(c.totalCts)}'),
                      if (usdTotal != null) ...[
                        const SizedBox(width: 10),
                        Text(
                          usdTotal,
                          style: AppTheme.cifra(tamano: 13, color: colores.sobreTapa.withValues(alpha: 0.8)),
                        ),
                      ],
                    ],
                  ),
                ),
        ),
        if (intento != null) ...[
          const SizedBox(height: 6),
          Text(
            'Intento ${intento.idempotencyKey.substring(0, 8)}… - envíos: ${intento.envios}',
            textAlign: TextAlign.center,
            style: Theme.of(context).textTheme.labelSmall?.copyWith(color: colores.tintaGris),
          ),
        ],
      ],
    );
  }
}

class _PasoTarjeta extends ConsumerWidget {
  const _PasoTarjeta({required this.alElegir});

  final ValueChanged<Tarjeta> alElegir;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    return VistaAsync<List<Tarjeta>>(
      valor: ref.watch(tarjetasProvider),
      alReintentar: () => ref.invalidate(tarjetasProvider),
      datos: (lista) => Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: [
          const _RubricaEquivalencias(),
          for (final t in lista)
            ListTile(
              contentPadding: EdgeInsets.zero,
              leading: const Icon(Icons.credit_card),
              title: Text('${t.banco} •••• ${t.ultimos4}'),
              subtitle: t.estadoCuenta == null
                  ? null
                  : Text('Mínimo ${_bsConUsd(ref, t.estadoCuenta!.pagoMinimoCts)}\n'
                      'Total ${_bsConUsd(ref, t.estadoCuenta!.saldoTotalCts)}'),
              isThreeLine: t.estadoCuenta != null,
              trailing: const Icon(Icons.chevron_right),
              onTap: () => alElegir(t),
            ),
        ],
      ),
    );
  }
}

String _bsConUsd(WidgetRef ref, int bsCts) {
  final t = ref.watch(tasaHoyProvider).value;
  final eq = Equivalencia.usdDeBs(bsCts, t?.valorBsX10000);
  return eq == null ? Dinero.bs(bsCts) : '${Dinero.bs(bsCts)} ($eq)';
}

/// Rúbrica al inicio de los pasos 1 y 2 (antes de cotizar), donde ya hay cifras "≈ $": con tasa,
/// la fecha completa (envuelve, nunca se corta); con la tasa en error, el aviso de que la
/// equivalencia no está disponible; mientras carga, nada (aún no se muestra ningún USD).
class _RubricaEquivalencias extends ConsumerWidget {
  const _RubricaEquivalencias();

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final tasa = ref.watch(tasaHoyProvider);
    final String texto;
    if (tasa.value case final t?) {
      texto = 'Montos en Bs; equivalencia en USD ${Equivalencia.rotulo(t.fecha)}';
    } else if (tasa.hasError) {
      texto = Equivalencia.noDisponible;
    } else {
      return const SizedBox.shrink();
    }
    return Padding(
      key: const ValueKey('pago-rubrica-tasa'),
      padding: const EdgeInsets.only(bottom: 8),
      child: Rubrica(texto),
    );
  }
}

/// Rótulo único de las equivalencias del resumen, bajo el total: "a tasa BCV 27 nov".
class _RotuloEquivalencia extends StatelessWidget {
  const _RotuloEquivalencia({required this.tasa});

  final Tasa? tasa;

  @override
  Widget build(BuildContext context) {
    final t = tasa;
    return Rubrica(
      t == null ? Equivalencia.noDisponible : Equivalencia.rotulo(t.fecha),
      alineacion: TextAlign.end,
    );
  }
}

/// Fila del resumen: concepto a la izquierda y, a la derecha, un texto o un monto en Bs con su
/// equivalencia en USD a la tasa BCV vigente (cifras tabulares).
class _Linea extends StatelessWidget {
  const _Linea(this.etiqueta, {this.texto, this.bsCts, this.tasa, this.fuerte = false});

  final String etiqueta;
  final String? texto;
  final int? bsCts;
  final Tasa? tasa;
  final bool fuerte;

  @override
  Widget build(BuildContext context) {
    final c = AhorraColores.of(context);
    final monto = bsCts;
    return Padding(
      padding: const EdgeInsets.symmetric(vertical: 2),
      child: Row(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Expanded(
            child: Text(
              etiqueta,
              style: TextStyle(
                  color: fuerte ? c.tinta : c.tintaGris, fontWeight: fuerte ? FontWeight.w700 : FontWeight.w500),
            ),
          ),
          const SizedBox(width: 12),
          // Cifras alineadas a la derecha en una columna fija, como `_Fila` del resultado.
          Expanded(
            child: Align(
              alignment: Alignment.centerRight,
              child: monto != null
                  ? MontoBsConUsd(
                      bsCts: monto,
                      tasaBsX10000: tasa?.valorBsX10000,
                      fechaTasa: tasa?.fecha,
                      fuerte: fuerte,
                      tamano: fuerte ? 15 : 14,
                    )
                  : Text(texto ?? '',
                      textAlign: TextAlign.end, style: TextStyle(color: c.tinta, fontWeight: FontWeight.w600)),
            ),
          ),
        ],
      ),
    );
  }
}
