import 'package:fl_chart/fl_chart.dart';
import 'package:flutter/material.dart';
import 'package:go_router/go_router.dart';

import '../../../../core/money/dinero.dart';
import '../../../../core/theme/app_theme.dart';
import '../../../../core/util/fechas.dart';
import '../../../../core/widgets/libreta.dart';
import '../../domain/consolidacion_models.dart';

/// Una porción de la dona: una cuenta (o "Otras" desde la 6.ª cuenta).
class _Porcion {
  _Porcion({required this.cuentas, required this.institucion, required this.color, required this.usdCts, required this.bsCts});

  final List<Cuenta> cuentas;

  /// `null` para "Otras".
  final InstitucionConsolidada? institucion;
  final Color color;
  final int usdCts;
  final int bsCts;

  bool get esOtras => institucion == null;
}

String tipoCuentaLegible(String tipo) => switch (tipo) {
      'corriente' => 'Cuenta corriente',
      'ahorro' => 'Cuenta de ahorro',
      'divisas' => 'Cuenta en divisas',
      'billetera' => 'Billetera',
      _ => tipo.isEmpty ? 'Cuenta' : '${tipo[0].toUpperCase()}${tipo.substring(1)}',
    };

/// Porcentaje para mostrar (geometría y lectura, no dinero: el monto viene de `Dinero`).
String _porcentaje(double p) {
  final v = p < 10 ? (p * 10).round() / 10 : p.roundToDouble();
  final s = v == v.roundToDouble() ? v.toStringAsFixed(0) : v.toStringAsFixed(1).replaceAll('.', ',');
  return '$s %';
}

/// Hoja de posición "¿Dónde está tu dinero?": encabezado de folio, la dona en "tintas de libreta"
/// (resumen del folio) y un asiento numerado por cuenta, agrupado por institución, con el USD
/// arriba y el Bs debajo (Dos Monedas por renglón). Cierra con el total en doble subrayado.
class GraficoPosicion extends StatefulWidget {
  const GraficoPosicion({super.key, required this.consolidado});

  final Consolidado consolidado;

  @override
  State<GraficoPosicion> createState() => _GraficoPosicionState();
}

class _GraficoPosicionState extends State<GraficoPosicion> {
  int? _sel;

  /// Color por cuenta según su lugar estable en la lista (nunca por su tamaño).
  Map<int, Color> _colores(BuildContext context, List<Cuenta> cuentas) {
    final pliega = cuentas.length > AppTheme.maxSeries;
    return {
      for (var i = 0; i < cuentas.length; i++)
        cuentas[i].idCuenta:
            pliega && i >= AppTheme.maxSeries - 1 ? AppTheme.serieOtras(context) : AppTheme.serie(context, i),
    };
  }

  List<_Porcion> _porciones(BuildContext context, Map<int, Color> colores) {
    final todas = widget.consolidado.cuentas;
    final pliega = todas.length > AppTheme.maxSeries;
    final propias = <_Porcion>[];
    final otras = <Cuenta>[];
    var i = 0;
    for (final inst in widget.consolidado.instituciones) {
      for (final cu in inst.cuentas) {
        if (pliega && i >= AppTheme.maxSeries - 1) {
          if (cu.saldoUsdCts > 0) otras.add(cu);
        } else if (cu.saldoUsdCts > 0) {
          propias.add(_Porcion(
              cuentas: [cu], institucion: inst, color: colores[cu.idCuenta]!, usdCts: cu.saldoUsdCts, bsCts: cu.saldoBsCts));
        }
        i++;
      }
    }
    if (otras.isNotEmpty) {
      propias.add(_Porcion(
        cuentas: otras,
        institucion: null,
        color: AppTheme.serieOtras(context),
        usdCts: otras.fold(0, (a, c) => a + c.saldoUsdCts),
        bsCts: otras.fold(0, (a, c) => a + c.saldoBsCts),
      ));
    }
    return propias;
  }

  InstitucionConsolidada? _institucionDe(Cuenta c) {
    for (final i in widget.consolidado.instituciones) {
      if (i.cuentas.any((x) => x.idCuenta == c.idCuenta)) return i;
    }
    return null;
  }

  @override
  void didUpdateWidget(GraficoPosicion old) {
    super.didUpdateWidget(old);
    if (old.consolidado != widget.consolidado) _sel = null;
  }

  @override
  Widget build(BuildContext context) {
    final c = AhorraColores.of(context);
    final t = Theme.of(context).textTheme;
    final colores = _colores(context, widget.consolidado.cuentas);
    final porciones = _porciones(context, colores);
    final total = porciones.fold<int>(0, (a, p) => a + p.usdCts);
    final sel = _sel != null && _sel! < porciones.length ? porciones[_sel!] : null;
    final reducir = MediaQuery.maybeDisableAnimationsOf(context) ?? false;
    final actualizado = widget.consolidado.actualizadoEn;
    var renglon = 0;

    return Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      children: [
        EncabezadoFolio(
          '¿Dónde está tu dinero?',
          detalle: actualizado == null ? null : 'al ${Fechas.libreta(actualizado)}',
        ),
        const SizedBox(height: 8),
        Text('Toca una porción o un renglón para ver el detalle.', style: t.bodySmall?.copyWith(color: c.tintaGris)),
        if (total > 0) ...[
          const SizedBox(height: 14),
          Center(
            child: SizedBox(
              width: 208,
              height: 208,
              child: _Dona(
                porciones: porciones,
                total: total,
                seleccionada: _sel,
                reducir: reducir,
                alTocar: (i) => setState(() => _sel = (i == null || i == _sel) ? null : i),
                centro: _Centro(porcion: sel, total: total, cuentas: widget.consolidado.cuentas.length),
              ),
            ),
          ),
          AnimatedSize(
            duration: reducir ? Duration.zero : const Duration(milliseconds: 260),
            curve: Curves.easeOutCubic,
            alignment: Alignment.topCenter,
            child: sel == null
                ? const SizedBox(width: double.infinity, height: 10)
                : Padding(
                    padding: const EdgeInsets.only(top: 12, bottom: 6),
                    child: _Detalle(
                      key: ValueKey(_sel),
                      porcion: sel,
                      total: total,
                      alCerrar: () => setState(() => _sel = null),
                    ),
                  ),
          ),
        ],
        const SizedBox(height: 6),
        const EncabezadoAsientos(numero: true, monto: 'US\$ / Bs'),
        for (final inst in widget.consolidado.instituciones) ...[
          _EncabezadoInstitucion(institucion: inst),
          for (final cu in inst.cuentas)
            _FilaCuenta(
              numero: (++renglon).toString().padLeft(2, '0'),
              cuenta: cu,
              color: colores[cu.idCuenta]!,
              enGrafico: total > 0 && cu.saldoUsdCts > 0,
              destacada: sel != null && sel.cuentas.any((x) => x.idCuenta == cu.idCuenta),
            ),
        ],
        const SizedBox(height: 10),
        const ReglaTotal(),
        Asiento(
          numero: '',
          concepto: 'Total',
          renglon: false,
          estiloConcepto: t.titleSmall?.copyWith(fontWeight: FontWeight.w800, color: c.tinta),
          anchoMonto: 180,
          monto: Column(
            crossAxisAlignment: CrossAxisAlignment.end,
            mainAxisSize: MainAxisSize.min,
            children: [
              FittedBox(
                fit: BoxFit.scaleDown,
                child: Text(Dinero.usd(widget.consolidado.totalUsdCts),
                    maxLines: 1, style: AppTheme.cifraCondensada(tamano: 26, peso: FontWeight.w700, color: c.tinta)),
              ),
              FittedBox(
                fit: BoxFit.scaleDown,
                child: Text(Dinero.bs(widget.consolidado.totalBsCts),
                    maxLines: 1, style: AppTheme.cifra(tamano: 12.5, peso: FontWeight.w500, color: c.tintaGris)),
              ),
            ],
          ),
        ),
      ],
    );
  }

  /// Usado por [_Detalle] para nombrar la institución de cada cuenta de "Otras".
  String nombreInstitucion(Cuenta c) => _institucionDe(c)?.nombre ?? '';
}

/// La dona: barrido de entrada (900 ms), porción tocada que crece y las demás que se atenúan.
/// Sin esquinas redondeadas y con 2 dp de separación (codificación secundaria a la del color).
class _Dona extends StatelessWidget {
  const _Dona({
    required this.porciones,
    required this.total,
    required this.seleccionada,
    required this.reducir,
    required this.alTocar,
    required this.centro,
  });

  final List<_Porcion> porciones;
  final int total;
  final int? seleccionada;
  final bool reducir;
  final ValueChanged<int?> alTocar;
  final Widget centro;

  @override
  Widget build(BuildContext context) {
    final c = AhorraColores.of(context);
    final resumen = porciones
        .map((p) => '${p.esOtras ? 'Otras cuentas' : p.cuentas.first.nombreVisible} ${_porcentaje(p.usdCts * 100 / total)}')
        .join(', ');
    return Semantics(
      label: 'Distribución de tu posición global por cuenta: $resumen',
      child: TweenAnimationBuilder<double>(
        tween: Tween(begin: reducir ? 1 : 0, end: 1),
        duration: reducir ? Duration.zero : const Duration(milliseconds: 900),
        curve: Curves.easeOutCubic,
        builder: (context, avance, _) {
          final secciones = <PieChartSectionData>[
            for (var i = 0; i < porciones.length; i++)
              PieChartSectionData(
                value: porciones[i].usdCts * avance,
                color: seleccionada == null || seleccionada == i
                    ? porciones[i].color
                    : porciones[i].color.withValues(alpha: 0.28),
                radius: seleccionada == i ? 34 : 26,
                showTitle: false,
                borderSide: BorderSide(color: c.hoja, width: 0),
              ),
            // Relleno transparente para el barrido de entrada; no se puede tocar.
            if (avance < 1)
              PieChartSectionData(value: total * (1 - avance), color: Colors.transparent, radius: 26, showTitle: false),
          ];
          return Stack(
            alignment: Alignment.center,
            children: [
              PieChart(
                PieChartData(
                  sections: secciones,
                  centerSpaceRadius: 66,
                  sectionsSpace: 2,
                  startDegreeOffset: -90,
                  pieTouchData: PieTouchData(
                    mouseCursorResolver: (e, r) =>
                        (r?.touchedSection?.touchedSectionIndex ?? -1) >= 0 ? SystemMouseCursors.click : MouseCursor.defer,
                    touchCallback: (e, r) {
                      if (e is! FlTapUpEvent) return;
                      final i = r?.touchedSection?.touchedSectionIndex ?? -1;
                      alTocar(i >= 0 && i < porciones.length ? i : null);
                    },
                  ),
                ),
                duration: reducir ? Duration.zero : const Duration(milliseconds: 280),
                curve: Curves.easeOutCubic,
              ),
              IgnorePointer(child: SizedBox(width: 118, child: centro)),
            ],
          );
        },
      ),
    );
  }
}

class _Centro extends StatelessWidget {
  const _Centro({required this.porcion, required this.total, required this.cuentas});

  final _Porcion? porcion;
  final int total;
  final int cuentas;

  @override
  Widget build(BuildContext context) {
    final c = AhorraColores.of(context);
    final t = Theme.of(context).textTheme;
    final p = porcion;
    final reducir = MediaQuery.maybeDisableAnimationsOf(context) ?? false;
    final Widget contenido = p == null
        ? Column(
            key: const ValueKey('centro-total'),
            mainAxisSize: MainAxisSize.min,
            children: [
              Text('En USD', style: t.bodySmall?.copyWith(color: c.tintaGris)),
              FittedBox(
                fit: BoxFit.scaleDown,
                child: Text(Dinero.usd(total),
                    style: AppTheme.cifraCondensada(tamano: 26, peso: FontWeight.w700, color: c.tinta, alto: 1.15)),
              ),
              Text('$cuentas ${cuentas == 1 ? 'cuenta' : 'cuentas'}', style: t.bodySmall?.copyWith(color: c.tintaGris)),
            ],
          )
        : Column(
            key: ValueKey('centro-${p.cuentas.first.idCuenta}'),
            mainAxisSize: MainAxisSize.min,
            children: [
              Text(_porcentaje(p.usdCts * 100 / total),
                  style: AppTheme.cifraCondensada(tamano: 30, peso: FontWeight.w800, color: c.tinta, alto: 1.1)),
              Text(
                p.esOtras ? 'Otras ${p.cuentas.length} cuentas' : p.cuentas.first.nombreVisible,
                textAlign: TextAlign.center,
                maxLines: 2,
                overflow: TextOverflow.ellipsis,
                style: t.bodySmall?.copyWith(color: c.tintaGris, fontWeight: FontWeight.w600),
              ),
            ],
          );
    return AnimatedSwitcher(
      duration: reducir ? Duration.zero : const Duration(milliseconds: 200),
      child: contenido,
    );
  }
}

/// Ficha de la porción tocada (otro papel sobre la hoja): institución, banco o cripto, tipo de
/// cuenta, moneda y montos, con una barra del color de la porción a la izquierda.
class _Detalle extends StatelessWidget {
  const _Detalle({super.key, required this.porcion, required this.total, required this.alCerrar});

  final _Porcion porcion;
  final int total;
  final VoidCallback alCerrar;

  @override
  Widget build(BuildContext context) {
    final c = AhorraColores.of(context);
    final t = Theme.of(context).textTheme;
    final p = porcion;
    final cuenta = p.cuentas.first;
    final inst = p.institucion;
    final cripto = inst?.tipo == 'plataforma_cripto';
    final padre = context.findAncestorStateOfType<_GraficoPosicionState>();
    return Container(
      key: const ValueKey('detalle-porcion'),
      clipBehavior: Clip.antiAlias,
      decoration: BoxDecoration(
        color: c.superficie,
        borderRadius: BorderRadius.circular(6),
        border: Border.all(color: c.reglaSuave),
      ),
      child: IntrinsicHeight(
        child: Row(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            Container(width: 4, color: p.color),
            Expanded(
              child: Padding(
                padding: const EdgeInsets.fromLTRB(14, 10, 4, 10),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Row(
                      crossAxisAlignment: CrossAxisAlignment.center,
                      children: [
                        Expanded(
                          child: Text(
                            p.esOtras ? 'Otras ${p.cuentas.length} cuentas' : cuenta.nombreVisible,
                            style: t.titleSmall?.copyWith(fontWeight: FontWeight.w800),
                          ),
                        ),
                        IconButton(
                          tooltip: 'Cerrar detalle',
                          visualDensity: VisualDensity.compact,
                          onPressed: alCerrar,
                          icon: const Icon(Icons.close_rounded, size: 20),
                        ),
                      ],
                    ),
                    if (p.esOtras)
                      for (final cu in p.cuentas)
                        Padding(
                          padding: const EdgeInsets.only(top: 2),
                          child: Text('${cu.nombreVisible} - ${padre?.nombreInstitucion(cu) ?? ''}',
                              style: t.bodySmall?.copyWith(color: c.tintaGris)),
                        )
                    else
                      Wrap(
                        spacing: 6,
                        runSpacing: 6,
                        children: [
                          _Etiqueta(
                              icono: cripto ? Icons.currency_bitcoin_rounded : Icons.account_balance_rounded,
                              texto: inst!.nombre),
                          _Etiqueta(
                              icono: cripto ? Icons.lock_outline_rounded : Icons.verified_outlined,
                              texto: cripto ? 'Cripto - solo lectura' : 'Banco'),
                          _Etiqueta(icono: Icons.wallet_rounded, texto: tipoCuentaLegible(cuenta.tipo)),
                          _Etiqueta(icono: Icons.payments_outlined, texto: '${cuenta.moneda} - ${cuenta.ultimos4}'),
                        ],
                      ),
                    const SizedBox(height: 10),
                    Row(
                      crossAxisAlignment: CrossAxisAlignment.end,
                      children: [
                        Expanded(
                          child: Column(
                            crossAxisAlignment: CrossAxisAlignment.start,
                            children: [
                              Text(Dinero.usd(p.usdCts),
                                  style: AppTheme.cifraCondensada(tamano: 24, peso: FontWeight.w700, color: c.tinta, alto: 1.15)),
                              Text('${Dinero.bs(p.bsCts)} - ${_porcentaje(p.usdCts * 100 / total)} del total',
                                  style: AppTheme.cifra(tamano: 12, peso: FontWeight.w500, color: c.tintaGris)),
                            ],
                          ),
                        ),
                        if (!p.esOtras)
                          TextButton(
                            onPressed: () => context.push('/inicio/cuenta/${cuenta.idCuenta}', extra: cuenta),
                            child: const Text('Movimientos'),
                          ),
                      ],
                    ),
                  ],
                ),
              ),
            ),
          ],
        ),
      ),
    );
  }
}

class _Etiqueta extends StatelessWidget {
  const _Etiqueta({required this.icono, required this.texto});

  final IconData icono;
  final String texto;

  @override
  Widget build(BuildContext context) {
    final c = AhorraColores.of(context);
    return Container(
      padding: const EdgeInsets.fromLTRB(6, 4, 8, 4),
      decoration: BoxDecoration(color: c.hoja, borderRadius: BorderRadius.circular(4)),
      child: Row(
        mainAxisSize: MainAxisSize.min,
        children: [
          Icon(icono, size: 14, color: c.tintaGris),
          const SizedBox(width: 5),
          Flexible(
            child: Text(texto,
                overflow: TextOverflow.ellipsis,
                style: TextStyle(fontFamily: AppTheme.familia, fontSize: 12, fontWeight: FontWeight.w600, color: c.tinta)),
          ),
        ],
      ),
    );
  }
}

/// Institución como subtítulo de un grupo de asientos (aparece una sola vez).
class _EncabezadoInstitucion extends StatelessWidget {
  const _EncabezadoInstitucion({required this.institucion});

  final InstitucionConsolidada institucion;

  @override
  Widget build(BuildContext context) {
    final c = AhorraColores.of(context);
    final t = Theme.of(context).textTheme;
    final cripto = institucion.tipo == 'plataforma_cripto';
    return Padding(
      padding: const EdgeInsets.only(top: 14, bottom: 0),
      child: Row(
        children: [
          Icon(cripto ? Icons.currency_bitcoin_rounded : Icons.account_balance_rounded, size: 15, color: c.tintaGris),
          const SizedBox(width: 6),
          Flexible(
            child: Text(institucion.nombre,
                overflow: TextOverflow.ellipsis,
                style: t.labelLarge?.copyWith(color: c.tintaGris, fontWeight: FontWeight.w700, fontSize: 13)),
          ),
          if (cripto) ...[
            const SizedBox(width: 8),
            Text('Solo lectura', style: t.labelSmall?.copyWith(color: c.tintaGris, fontWeight: FontWeight.w500)),
          ],
        ],
      ),
    );
  }
}

/// Asiento de una cuenta: número de renglón, muestra de su tinta, nombre y tipo, y el saldo en
/// USD con su Bs debajo. Tocarlo abre la cuenta.
class _FilaCuenta extends StatelessWidget {
  const _FilaCuenta({
    required this.numero,
    required this.cuenta,
    required this.color,
    required this.enGrafico,
    required this.destacada,
  });

  final String numero;
  final Cuenta cuenta;
  final Color color;
  final bool enGrafico;
  final bool destacada;

  @override
  Widget build(BuildContext context) {
    final c = AhorraColores.of(context);
    return Asiento(
      numero: numero,
      marcador: Container(
        width: 10,
        height: 10,
        decoration: BoxDecoration(
          color: enGrafico ? color : null,
          border: enGrafico ? null : Border.all(color: c.regla, width: 1.5),
        ),
      ),
      concepto: cuenta.nombreVisible,
      subconcepto: '${tipoCuentaLegible(cuenta.tipo)} - ${cuenta.moneda} - ${cuenta.ultimos4}',
      principal: Dinero.usd(cuenta.saldoUsdCts),
      secundaria: Dinero.bs(cuenta.saldoBsCts),
      realce: destacada ? color.withValues(alpha: 0.10) : null,
      onTap: () => context.push('/inicio/cuenta/${cuenta.idCuenta}', extra: cuenta),
    );
  }
}
