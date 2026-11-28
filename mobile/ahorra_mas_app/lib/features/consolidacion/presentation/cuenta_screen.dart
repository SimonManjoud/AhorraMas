import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../core/di/providers.dart';
import '../../../core/money/dinero.dart';
import '../../../core/theme/app_theme.dart';
import '../../../core/util/fechas.dart';
import '../../../core/widgets/comunes.dart';
import '../../../core/widgets/dinero_widgets.dart';
import '../../../core/widgets/libreta.dart';
import '../domain/consolidacion_models.dart';
import 'consolidacion_providers.dart';

/// Par del movimiento en la otra moneda a la tasa BCV vigente (referencial; el contrato no trae
/// la tasa de cada movimiento). Bs → USD; USD y USDT → Bs (USDT ≈ USD, como el consolidado).
String? _equivalenciaMovimiento(Movimiento m, Tasa? tasa) {
  final monto = m.montoCts.abs();
  final esBs = m.moneda.toUpperCase() == 'VES';
  return esBs
      ? Equivalencia.usdDeBs(monto, tasa?.valorBsX10000)
      : Equivalencia.bsDeUsd(monto, tasa?.valorBsX10000);
}

/// Equivalencia del saldo nativo con la **misma** tasa que muestra la píldora de la vista (R-07):
/// no se usan `saldoBsCts`/`saldoUsdCts` de la instantánea del consolidado, que pudo calcularse
/// con otra tasa u otro día. VES → USD; cualquier otra moneda (USD, USDT) → Bs, como `TasaBcv`.
String? _equivalenciaSaldo(Cuenta c, Tasa? tasa) => c.moneda.toUpperCase() == 'VES'
    ? Equivalencia.usdDeBs(c.saldoCts, tasa?.valorBsX10000)
    : Equivalencia.bsDeUsd(c.saldoCts, tasa?.valorBsX10000);

/// Detalle de cuenta: movimientos y alias.
class CuentaScreen extends ConsumerWidget {
  const CuentaScreen({super.key, required this.idCuenta, this.cuenta});

  final int idCuenta;
  final Cuenta? cuenta;

  Future<void> _renombrar(BuildContext context, WidgetRef ref) async {
    final ctrl = TextEditingController(text: cuenta?.alias ?? '');
    final alias = await showDialog<String>(
      context: context,
      builder: (ctx) => AlertDialog(
        title: const Text('Alias de la cuenta'),
        content: TextField(
          controller: ctrl,
          autofocus: true,
          maxLength: 30,
          decoration: const InputDecoration(hintText: 'Ej. Nómina'),
        ),
        actions: [
          TextButton(onPressed: () => Navigator.pop(ctx), child: const Text('Cancelar')),
          FilledButton(onPressed: () => Navigator.pop(ctx, ctrl.text.trim()), child: const Text('Guardar')),
        ],
      ),
    );
    if (alias == null || alias.isEmpty) return;
    try {
      await ref.read(consolidacionRepositoryProvider).renombrarCuenta(idCuenta, alias);
      ref.invalidate(consolidadoProvider);
      if (context.mounted) mostrarMensaje(context, 'Alias actualizado.');
    } catch (e) {
      if (context.mounted) mostrarError(context, e);
    }
  }

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final movs = ref.watch(movimientosCuentaProvider(idCuenta));
    final tasaAsync = ref.watch(tasaHoyProvider);
    final tasa = tasaAsync.value;
    final colores = AhorraColores.of(context);
    final c = cuenta;
    return Scaffold(
      appBar: AppBar(
        title: Text(c == null ? 'Cuenta' : '${c.nombreVisible} •••• ${c.ultimos4}'),
        actions: [
          IconButton(
            tooltip: 'Cambiar alias',
            onPressed: () => _renombrar(context, ref),
            icon: const Icon(Icons.edit_outlined),
          ),
        ],
      ),
      body: RefreshIndicator(
        onRefresh: () async {
          ref.invalidate(movimientosCuentaProvider(idCuenta));
          ref.invalidate(tasaHoyProvider);
        },
        child: ListView(
          padding: const EdgeInsets.all(16),
          children: [
            if (c != null)
              Lamina(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text('Saldo', style: Theme.of(context).textTheme.labelLarge?.copyWith(color: colores.tintaGris)),
                    const SizedBox(height: 2),
                    Text(Dinero.enMoneda(c.saldoCts, c.moneda),
                        style: AppTheme.cifra(tamano: 26, peso: FontWeight.w800, color: colores.tinta)),
                    // Sin tasa no hay línea de equivalencia: RotuloTasa muestra el aviso.
                    if (_equivalenciaSaldo(c, tasa) case final eq?)
                      Text(eq,
                          key: const ValueKey('cuenta-saldo-equivalencia'),
                          style: AppTheme.cifra(tamano: 13, peso: FontWeight.w500, color: colores.tintaGris)),
                    const SizedBox(height: 12),
                    RotuloTasa(
                      tasaBsX10000: tasa?.valorBsX10000,
                      fechaTasa: tasa?.fecha,
                      cargando: tasaAsync.isLoading && !tasaAsync.hasValue,
                    ),
                  ],
                ),
              ),
            const TituloSeccion('Movimientos'),
            if (tasa != null)
              Padding(
                padding: const EdgeInsets.only(bottom: 4),
                child: Rubrica('Equivalencias ${Equivalencia.rotulo(tasa.fecha)} '
                    '(tasa vigente, no la de cada movimiento)'),
              ),
            VistaAsync<List<Movimiento>>(
              valor: movs,
              alReintentar: () => ref.invalidate(movimientosCuentaProvider(idCuenta)),
              datos: (lista) => Column(
                children: [
                  if (lista.isEmpty)
                    const EstadoVacio(
                      icono: Icons.receipt_long_outlined,
                      titulo: 'Aún no hay movimientos',
                      texto: 'Cuando tu banco registre movimientos en esta cuenta, aparecerán aquí. '
                          'Desliza hacia abajo para actualizar.',
                    ),
                  for (final m in lista)
                    ListTile(
                      contentPadding: EdgeInsets.zero,
                      // Un gasto no es un error: las salidas van en tinta gris con su signo (DESIGN.md).
                      leading: Icon(
                        m.esEntrada ? Icons.south_west : Icons.north_east,
                        color: m.esEntrada ? colores.exito : colores.tintaGris,
                      ),
                      title: Text(m.descripcion ?? m.clasificacion ?? m.naturaleza),
                      subtitle: Text(Fechas.conHora(m.fechaHora)),
                      trailing: Column(
                        mainAxisAlignment: MainAxisAlignment.center,
                        crossAxisAlignment: CrossAxisAlignment.end,
                        children: [
                          Text(
                            '${m.esEntrada ? '+' : '-'}${Dinero.enMoneda(m.montoCts.abs(), m.moneda)}',
                            style: AppTheme.cifra(
                              tamano: 14,
                              peso: FontWeight.w700,
                              color: m.esEntrada ? colores.exito : colores.tinta,
                            ),
                          ),
                          if (_equivalenciaMovimiento(m, tasa) case final eq?)
                            Text(eq, style: AppTheme.cifra(tamano: 12, peso: FontWeight.w500, color: colores.tintaGris)),
                        ],
                      ),
                    ),
                ],
              ),
            ),
          ],
        ),
      ),
    );
  }
}
