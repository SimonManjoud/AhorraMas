import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';

import '../../../core/money/dinero.dart';
import '../../../core/theme/app_theme.dart';
import '../../../core/util/fechas.dart';
import '../../../core/widgets/comunes.dart';
import '../../../core/widgets/dinero_widgets.dart';
import '../../../core/widgets/libreta.dart';
import '../../consolidacion/domain/consolidacion_models.dart';
import '../../consolidacion/presentation/consolidacion_providers.dart';
import '../domain/pagos_models.dart';
import 'pagos_providers.dart';

/// Color e icono por estado del pago. `EN_VERIFICACION` se muestra como "en proceso", nunca fallido.
(Color, IconData) estiloEstado(BuildContext context, EstadoPago e) {
  final c = AhorraColores.of(context);
  if (e.exitoso) return (c.exito, Icons.check_circle);
  if (e.fallido) return (c.peligro, Icons.cancel);
  if (e.enProceso) return (c.enProceso, Icons.schedule);
  return (Theme.of(context).colorScheme.outline, Icons.help_outline);
}

class EtiquetaPago extends StatelessWidget {
  const EtiquetaPago({super.key, required this.estado});

  final EstadoPago estado;

  @override
  Widget build(BuildContext context) {
    final (color, icono) = estiloEstado(context, estado);
    return EtiquetaEstado(texto: estado.etiqueta, color: color, icono: icono);
  }
}

/// Pantalla de resultado / detalle de un pago con su línea de tiempo.
class ResultadoPagoScreen extends ConsumerWidget {
  const ResultadoPagoScreen({super.key, required this.idPago, this.pagoInicial});

  final int idPago;
  final Pago? pagoInicial;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final async = ref.watch(pagoProvider(idPago));
    final pago = async.value ?? pagoInicial;
    final tasa = ref.watch(tasaHoyProvider);
    return Scaffold(
      appBar: AppBar(title: const Text('Pago de TDC')),
      body: pago == null
          ? VistaAsync<Pago>(
              valor: async,
              alReintentar: () => ref.invalidate(pagoProvider(idPago)),
              datos: (p) => const SizedBox.shrink(),
            )
          : ResultadoPagoView(
              pago: pago,
              tasa: tasa.value,
              tasaCargando: tasa.isLoading && !tasa.hasValue,
              actualizando: async.isLoading,
              alActualizar: () {
                ref.invalidate(pagoProvider(idPago));
                ref.invalidate(pagosProvider);
              },
              alTerminar: () => context.go('/pagar'),
            ),
    );
  }
}

class ResultadoPagoView extends StatelessWidget {
  const ResultadoPagoView({
    super.key,
    required this.pago,
    this.alActualizar,
    this.alTerminar,
    this.actualizando = false,
    this.tasa,
    this.tasaCargando = false,
  });

  final Pago pago;
  final VoidCallback? alActualizar;
  final VoidCallback? alTerminar;
  final bool actualizando;

  /// Tasa BCV vigente para la equivalencia en USD (referencial, rotulada con su fecha).
  /// `null` ⇒ solo Bs y el aviso "Equivalencia en USD no disponible".
  final Tasa? tasa;
  final bool tasaCargando;

  @override
  Widget build(BuildContext context) {
    final t = Theme.of(context).textTheme;
    final c = AhorraColores.of(context);
    final e = pago.estado;
    final titulo = e.exitoso
        ? '¡Pago exitoso!'
        : e == EstadoPago.rechazado
        ? 'Pago rechazado'
        : e == EstadoPago.reversado
        ? 'Pago reversado'
        : 'Pago en proceso';
    final explicacion = switch (e) {
      EstadoPago.capturado || EstadoPago.conciliado => pago.mensaje ?? 'Tu pago fue aplicado.',
      EstadoPago.rechazado =>
        'Motivo: ${pago.motivoRechazo ?? 'el banco no aprobó la operación'}. No se debitó dinero de tu cuenta.',
      EstadoPago.reversado => 'El pago fue reversado y el dinero devuelto a tu cuenta de origen.',
      EstadoPago.conDiferencia =>
        'Tu pago está en proceso de revisión por una diferencia en la conciliación. No lo repitas: te avisaremos.',
      _ =>
        'Tu pago está en proceso de verificación con el banco. No es un pago fallido y no '
            'necesitas repetirlo: te avisaremos cuando se confirme.',
    };
    // Contenido corto y fijo: se construye entero (sin lista perezosa), así el comprobante y su
    // línea de tiempo existen aunque el talón ocupe toda la primera pantalla.
    return SingleChildScrollView(
      padding: const EdgeInsets.fromLTRB(20, 12, 20, 28),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: [
          // El comprobante: un talón de papel con borde dentado y el estado estampado encima.
          Lamina(
            estilo: EstiloLamina.recibo,
            relleno: const EdgeInsets.fromLTRB(18, 16, 18, 12),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.stretch,
              children: [
                // Arriba, el rótulo del talón y la estampa; el título lleva todo el ancho debajo. Si no
                // caben juntos, la estampa baja a la línea siguiente y el rótulo nunca se parte (E-11).
                Wrap(
                  alignment: WrapAlignment.spaceBetween,
                  crossAxisAlignment: WrapCrossAlignment.center,
                  spacing: 8,
                  runSpacing: 6,
                  children: [
                    Text(
                      'Comprobante de pago TDC',
                      style: t.bodySmall?.copyWith(color: c.tintaGris, fontWeight: FontWeight.w600),
                    ),
                    Padding(
                      padding: const EdgeInsets.only(top: 4, right: 4, bottom: 4),
                      child: _EstampaEstado(estado: e),
                    ),
                  ],
                ),
                const SizedBox(height: 6),
                Text(titulo, style: t.headlineSmall?.copyWith(fontWeight: FontWeight.w800)),
                const SizedBox(height: 10),
                Text(explicacion, key: const ValueKey('resultado-explicacion'), style: t.bodyMedium),
                const SizedBox(height: 16),
                RotuloTasa(tasaBsX10000: tasa?.valorBsX10000, fechaTasa: tasa?.fecha, cargando: tasaCargando),
                // La etiqueta puede recortarse con texto grande; la rúbrica envuelve y repite la fecha
                // completa. El USD es referencial a la tasa BCV vigente: nunca la tasa del pago (R-07).
                if (tasa case final tz?) ...[
                  const SizedBox(height: 6),
                  Rubrica(
                    'Montos en Bs; equivalencia en USD ${Equivalencia.rotulo(tz.fecha)} '
                    '(tasa BCV vigente, no la del pago)',
                    key: const ValueKey('resultado-rubrica-tasa'),
                  ),
                ],
                const SizedBox(height: 12),
                // Sin tasa la columna solo dice Bs: ningún «$» sin su tasa en la vista.
                EncabezadoAsientos(monto: tasa == null ? 'Bs' : 'Bs / USD'),
                _Fila('Estado', trailing: EtiquetaPago(estado: e)),
                _Fila('Monto', trailing: _monto(pago.montoCts)),
                ..._comisionYTotal(context),
                if (pago.referenciaSuiche != null) _Fila('Referencia', valor: pago.referenciaSuiche!),
                if (pago.codigoAutorizacion != null) _Fila('Autorización', valor: pago.codigoAutorizacion!),
                if (pago.esPuntual == true && e.exitoso) const _Fila('Pago puntual', valor: '+ puntos'),
                _Fila('Fecha', valor: Fechas.conHora(pago.fechaHoraCreacion), renglon: false),
              ],
            ),
          ),
          if (pago.historial.isNotEmpty) ...[
            const TituloSeccion('Línea de tiempo'),
            LineaTiempoPago(historial: pago.historial),
          ],
          const SizedBox(height: 20),
          if (e.enProceso && alActualizar != null)
            OutlinedButton.icon(
              onPressed: actualizando ? null : alActualizar,
              icon: actualizando
                  ? const SizedBox(width: 18, height: 18, child: CircularProgressIndicator(strokeWidth: 2))
                  : const Icon(Icons.refresh),
              label: const Text('Actualizar estado'),
            ),
          if (alTerminar != null) ...[
            const SizedBox(height: 8),
            FilledButton(onPressed: alTerminar, child: const Text('Listo')),
          ],
        ],
      ),
    );
  }
}

/// El estado del pago estampado en el talón (−6°). Decorativo para el lector de pantalla: el
/// título ya dice el estado. `switch` exhaustivo y sin `default`: un estado nuevo no compila
/// hasta decidir su estampa. Un rechazo es un error real (Tinta Roja); un reverso no lo es.
class _EstampaEstado extends StatelessWidget {
  const _EstampaEstado({required this.estado});

  final EstadoPago estado;

  @override
  Widget build(BuildContext context) {
    final c = AhorraColores.of(context);
    final (texto, color) = switch (estado) {
      EstadoPago.capturado || EstadoPago.conciliado => ('Pagado', c.exito),
      EstadoPago.pendiente || EstadoPago.autorizado || EstadoPago.enVerificacion => ('En proceso', c.enProceso),
      EstadoPago.conDiferencia => ('En revisión', c.enProceso),
      EstadoPago.rechazado => ('Rechazado', c.peligro),
      EstadoPago.reversado => ('Reversado', c.enProceso),
      EstadoPago.desconocido => ('Por confirmar', c.enProceso),
    };
    return SelloEstampado(
      key: const ValueKey('estampa-estado'),
      texto: texto,
      color: color,
      grados: -6,
      tamano: 16,
      papel: c.superficie,
    );
  }
}

extension on ResultadoPagoView {
  /// Monto en Bs (moneda del débito) con su «≈ $» a la tasa vigente debajo; sin tasa, solo Bs.
  /// Cada cifra en una sola línea que se encoge y nunca se parte.
  Widget _monto(int bsCts, {bool fuerte = false}) => Builder(
    builder: (context) {
      final c = AhorraColores.of(context);
      final eq = Equivalencia.usdDeBs(bsCts, tasa?.valorBsX10000, fechaTasa: tasa?.fecha);
      return Column(
        crossAxisAlignment: CrossAxisAlignment.end,
        mainAxisSize: MainAxisSize.min,
        children: [
          FittedBox(
            fit: BoxFit.scaleDown,
            child: Text(
              Dinero.bs(bsCts),
              maxLines: 1,
              style: fuerte
                  ? AppTheme.cifraCondensada(tamano: 26, peso: FontWeight.w700, color: c.tinta, alto: 1.15)
                  : AppTheme.cifra(tamano: 14.5, peso: FontWeight.w600, color: c.tinta),
            ),
          ),
          if (eq != null)
            FittedBox(
              fit: BoxFit.scaleDown,
              child: Text(
                eq,
                maxLines: 1,
                style: AppTheme.cifra(tamano: 12, peso: FontWeight.w500, color: c.tintaGris),
              ),
            ),
        ],
      );
    },
  );

  /// Lo debitado se deriva del estado (R-14, R-17). La API publica la comisión **cobrada**
  /// (`PagoTdc.comisionCobrada()`): 0 en rechazo y reverso. La rama «(habría sido …)» con una
  /// comisión positiva es defensiva. `CON_DIFERENCIA` solo nace de una captura (`EstadoPago.java`),
  /// así que ese dinero **ya salió** y está en revisión. `EN_VERIFICACION` puede pasar a
  /// `CAPTURADO` (`EstadoPago.java:21`) y el débito pudo ocurrir: no se afirma «a debitar» (R0-6).
  /// `switch` exhaustivo y sin `default`: un estado nuevo no compila hasta decidir su rótulo.
  List<Widget> _comisionYTotal(BuildContext context) => switch (pago.estado) {
    EstadoPago.rechazado || EstadoPago.reversado => _sinCobro(context),
    EstadoPago.pendiente || EstadoPago.autorizado => _conTotal('Total a debitar'),
    EstadoPago.capturado || EstadoPago.conciliado => _conTotal('Total debitado'),
    EstadoPago.conDiferencia => _conTotal('Total debitado (en revisión)'),
    EstadoPago.enVerificacion || EstadoPago.desconocido => _conTotal('Total de la operación'),
  };

  /// El total va bajo el doble subrayado contable y aparece una sola vez en el comprobante.
  List<Widget> _conTotal(String rotulo) => [
    _Fila('Comisión', trailing: _monto(pago.comisionCts), renglon: false),
    const ReglaTotal(),
    _Fila(rotulo, trailing: _monto(pago.montoCts + pago.comisionCts, fuerte: true), total: true),
  ];

  List<Widget> _sinCobro(BuildContext context) {
    final c = AhorraColores.of(context);
    // Valor hipotético de la comisión con su par en USD si hay tasa (Dos Monedas); sin tasa, solo Bs.
    final usd = Equivalencia.usdDeBs(pago.comisionCts, tasa?.valorBsX10000);
    final habria = usd == null ? Dinero.bs(pago.comisionCts) : '${Dinero.bs(pago.comisionCts)} $usd';
    return [
      _Fila(
        'Comisión',
        renglon: false,
        trailing: Column(
          crossAxisAlignment: CrossAxisAlignment.end,
          mainAxisSize: MainAxisSize.min,
          children: [
            Text(
              'No se cobró',
              textAlign: TextAlign.end,
              style: AppTheme.cifra(tamano: 14, color: c.tinta),
            ),
            if (pago.comisionCts > 0)
              FittedBox(
                fit: BoxFit.scaleDown,
                child: Text(
                  '(habría sido $habria)',
                  maxLines: 1,
                  textAlign: TextAlign.end,
                  style: AppTheme.cifra(tamano: 12, peso: FontWeight.w500, color: c.tintaGris),
                ),
              ),
          ],
        ),
      ),
      const ReglaTotal(),
      _Fila('Total debitado', trailing: _monto(0, fuerte: true), total: true),
    ];
  }
}

/// Historial del pago como asientos numerados por `secuencia`: estado, fecha y hora, y actor.
class LineaTiempoPago extends StatelessWidget {
  const LineaTiempoPago({super.key, required this.historial});

  final List<CambioEstadoPago> historial;

  @override
  Widget build(BuildContext context) {
    return Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      children: [
        for (var i = 0; i < historial.length; i++)
          Asiento(
            numero: historial[i].secuencia.toString().padLeft(2, '0'),
            marcador: Container(width: 9, height: 9, color: estiloEstado(context, historial[i].estadoNuevo).$1),
            concepto: historial[i].estadoNuevo.etiqueta,
            subconcepto:
                '${Fechas.conHora(historial[i].fechaHora)}${historial[i].actor == null ? '' : ' - ${historial[i].actor}'}',
            renglon: i < historial.length - 1,
          ),
      ],
    );
  }
}

/// Renglón del comprobante: concepto a la izquierda y la cifra (o su etiqueta) a la derecha.
class _Fila extends StatelessWidget {
  const _Fila(this.etiqueta, {this.valor, this.trailing, this.total = false, this.renglon = true});

  final String etiqueta;
  final String? valor;
  final Widget? trailing;
  final bool total;
  final bool renglon;

  @override
  Widget build(BuildContext context) {
    final c = AhorraColores.of(context);
    final t = Theme.of(context).textTheme;
    return Container(
      constraints: const BoxConstraints(minHeight: 48),
      padding: const EdgeInsets.symmetric(vertical: 8),
      decoration: BoxDecoration(
        border: renglon ? Border(bottom: BorderSide(color: c.reglaSuave)) : null,
      ),
      child: Row(
        children: [
          Expanded(
            child: Text(
              etiqueta,
              style: total ? t.titleSmall?.copyWith(fontWeight: FontWeight.w800, color: c.tinta) : t.bodyMedium,
            ),
          ),
          const SizedBox(width: 10),
          // Cifras a la derecha, como en la libreta; se encogen antes de partirse.
          ConstrainedBox(
            constraints: const BoxConstraints(maxWidth: 170),
            child:
                trailing ??
                FittedBox(
                  fit: BoxFit.scaleDown,
                  alignment: Alignment.centerRight,
                  child: Text(
                    valor ?? '',
                    maxLines: 1,
                    textAlign: TextAlign.end,
                    style: AppTheme.cifra(tamano: 14, peso: FontWeight.w600, color: c.tinta),
                  ),
                ),
          ),
        ],
      ),
    );
  }
}
