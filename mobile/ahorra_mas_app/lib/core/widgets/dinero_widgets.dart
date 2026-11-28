import 'package:flutter/material.dart';
import 'package:flutter/services.dart';

import '../money/dinero.dart';
import '../theme/app_theme.dart';
import '../util/fechas.dart';
import 'libreta.dart';

/// Monto en Bs y USD (uno principal y el otro como equivalencia).
class MontoDual extends StatelessWidget {
  const MontoDual({
    super.key,
    required this.bsCts,
    required this.usdCts,
    this.principalUsd = false,
    this.estilo,
    this.alineacion = CrossAxisAlignment.start,
  });

  final int bsCts;
  final int usdCts;
  final bool principalUsd;
  final TextStyle? estilo;
  final CrossAxisAlignment alineacion;

  @override
  Widget build(BuildContext context) {
    final t = Theme.of(context).textTheme;
    final principal = principalUsd ? Dinero.usd(usdCts) : Dinero.bs(bsCts);
    final secundario = principalUsd ? Dinero.bs(bsCts) : Dinero.usd(usdCts);
    return Column(
      crossAxisAlignment: alineacion,
      mainAxisSize: MainAxisSize.min,
      children: [
        Text(principal, style: estilo ?? t.titleMedium?.copyWith(fontWeight: FontWeight.w700)),
        Text('≈ $secundario', style: t.bodySmall?.copyWith(color: Theme.of(context).colorScheme.onSurfaceVariant)),
      ],
    );
  }
}

/// Equivalencias referenciales a la tasa BCV **vigente** (R-01 y R-07).
///
/// Los pagos y los movimientos solo traen su moneda; la tasa de la operación no existe en el
/// contrato. La app muestra el par Bs/USD con la tasa BCV vigente y lo rotula con su fecha: nunca
/// se presenta como la tasa de la operación. Aritmética entera con `Dinero` (HALF_UP), sin `double`.
class Equivalencia {
  Equivalencia._();

  /// `≈ $2,01` (o `≈ $2,01 a tasa BCV 27 nov` si [rotular]); `null` si no hay tasa.
  static String? usdDeBs(int bsCts, int? tasaBsX10000, {DateTime? fechaTasa, bool rotular = false}) {
    if (tasaBsX10000 == null || tasaBsX10000 <= 0) return null;
    final usd = '≈ ${Dinero.usd(Dinero.bsAUsd(bsCts, tasaBsX10000))}';
    return rotular ? '$usd ${rotulo(fechaTasa)}' : usd;
  }

  /// `≈ Bs 1.196,96` (o con rótulo de tasa si [rotular]); `null` si no hay tasa.
  static String? bsDeUsd(int usdCts, int? tasaBsX10000, {DateTime? fechaTasa, bool rotular = false}) {
    if (tasaBsX10000 == null || tasaBsX10000 <= 0) return null;
    final bs = '≈ ${Dinero.bs(Dinero.usdABs(usdCts, tasaBsX10000))}';
    return rotular ? '$bs ${rotulo(fechaTasa)}' : bs;
  }

  /// `a tasa BCV 27 nov` (o `a tasa BCV vigente` si no se conoce la fecha). Nunca «de hoy»: el
  /// núcleo puede devolver la última tasa publicada, de un día anterior (`ServicioTasas`).
  static String rotulo(DateTime? fechaTasa) =>
      fechaTasa == null ? 'a tasa BCV vigente' : 'a tasa BCV ${Fechas.libreta(fechaTasa)}';

  static const noDisponible = 'Equivalencia en USD no disponible';
}

/// Monto en Bs como cifra principal (moneda real del débito) con su equivalencia en USD a la
/// tasa BCV vigente debajo. Sin tasa, solo el Bs: nunca un USD inventado.
class MontoBsConUsd extends StatelessWidget {
  const MontoBsConUsd({
    super.key,
    required this.bsCts,
    required this.tasaBsX10000,
    this.fechaTasa,
    this.rotular = false,
    this.fuerte = false,
    this.tamano = 14,
    this.alineacion = CrossAxisAlignment.end,
    this.color,
  });

  final int bsCts;
  final int? tasaBsX10000;
  final DateTime? fechaTasa;
  final bool rotular;
  final bool fuerte;
  final double tamano;
  final CrossAxisAlignment alineacion;
  final Color? color;

  @override
  Widget build(BuildContext context) {
    final c = AhorraColores.of(context);
    final eq = Equivalencia.usdDeBs(bsCts, tasaBsX10000, fechaTasa: fechaTasa, rotular: rotular);
    final alinear = alineacion == CrossAxisAlignment.end ? TextAlign.end : TextAlign.start;
    return Column(
      crossAxisAlignment: alineacion,
      mainAxisSize: MainAxisSize.min,
      children: [
        Text(
          Dinero.bs(bsCts),
          textAlign: alinear,
          style: AppTheme.cifra(
            tamano: tamano,
            peso: fuerte ? FontWeight.w800 : FontWeight.w600,
            color: color ?? c.tinta,
          ),
        ),
        if (eq != null)
          Text(eq, textAlign: alinear, style: AppTheme.cifra(tamano: 12, peso: FontWeight.w500, color: c.tintaGris)),
      ],
    );
  }
}

/// Tasa de la vista: la píldora BCV con su fecha (Dos Monedas) o, si no cargó, el aviso de que
/// la equivalencia en USD no está disponible.
class RotuloTasa extends StatelessWidget {
  const RotuloTasa({super.key, required this.tasaBsX10000, this.fechaTasa, this.cargando = false});

  final int? tasaBsX10000;
  final DateTime? fechaTasa;
  final bool cargando;

  @override
  Widget build(BuildContext context) {
    final c = AhorraColores.of(context);
    final tasa = tasaBsX10000;
    if (tasa == null || tasa <= 0) {
      if (cargando) return const SizedBox(height: 38);
      return Row(
        children: [
          Icon(Icons.currency_exchange_rounded, size: 16, color: c.tintaGris),
          const SizedBox(width: 6),
          Expanded(
            child: Text(
              Equivalencia.noDisponible,
              style: Theme.of(context).textTheme.bodySmall?.copyWith(color: c.tintaGris),
            ),
          ),
        ],
      );
    }
    return Align(
      alignment: Alignment.centerLeft,
      child: PildoraTasa(
        tasa: Dinero.numero(Dinero.dividirRedondeando(tasa, 100)),
        fecha: Fechas.libreta(fechaTasa),
      ),
    );
  }
}

/// Campo para escribir montos ("2,40" o "2.40"); valida y convierte a céntimos sin `double`.
///
/// Con [tasaBsX10000] muestra, mientras se escribe, la equivalencia en la otra moneda a la tasa
/// BCV vigente (en Bs si el campo es en USD; en USD si el [prefijo] es `Bs`). La validación y los
/// céntimos que devuelve no cambian.
class CampoMonto extends StatelessWidget {
  const CampoMonto({
    super.key,
    required this.controller,
    required this.etiqueta,
    this.prefijo = r'$ ',
    this.maximoCts,
    this.minimoCts = 1,
    this.ayuda,
    this.alCambiar,
    this.autofocus = false,
    this.mensajeMaximo,
    this.tasaBsX10000,
    this.fechaTasa,
  });

  final TextEditingController controller;
  final String etiqueta;
  final String prefijo;
  final int? maximoCts;
  final int minimoCts;
  final String? ayuda;
  final ValueChanged<int?>? alCambiar;
  final bool autofocus;
  final String? mensajeMaximo;
  final int? tasaBsX10000;
  final DateTime? fechaTasa;

  bool get _enBs => prefijo.trim().toLowerCase().startsWith('bs');

  String? _equivalencia(String texto) {
    final cts = Dinero.parsear(texto);
    if (cts == null || cts <= 0) return null;
    return _enBs
        ? Equivalencia.usdDeBs(cts, tasaBsX10000, fechaTasa: fechaTasa, rotular: true)
        : Equivalencia.bsDeUsd(cts, tasaBsX10000, fechaTasa: fechaTasa, rotular: true);
  }

  @override
  Widget build(BuildContext context) {
    Widget campo(String? ayudaFinal) => TextFormField(
          controller: controller,
          autofocus: autofocus,
          keyboardType: const TextInputType.numberWithOptions(decimal: true),
          inputFormatters: [FilteringTextInputFormatter.allow(RegExp(r'[0-9.,]'))],
          decoration: InputDecoration(
            labelText: etiqueta,
            prefixText: prefijo,
            helperText: ayudaFinal,
            helperMaxLines: 2,
          ),
          onChanged: (v) => alCambiar?.call(Dinero.parsear(v)),
          validator: (v) {
            final cts = Dinero.parsear(v ?? '');
            if (cts == null) return 'Escribe un monto válido (ej. 2,40)';
            if (cts < minimoCts) return 'El monto debe ser mayor a cero';
            if (maximoCts != null && cts > maximoCts!) {
              return mensajeMaximo ?? 'El máximo es ${prefijo.trim()} ${Dinero.numero(maximoCts!)}';
            }
            return null;
          },
        );
    if (tasaBsX10000 == null) return campo(ayuda);
    return ValueListenableBuilder<TextEditingValue>(
      valueListenable: controller,
      builder: (context, valor, _) {
        final eq = _equivalencia(valor.text);
        final partes = [?eq, ?ayuda];
        return campo(partes.isEmpty ? null : partes.join(' - '));
      },
    );
  }
}
