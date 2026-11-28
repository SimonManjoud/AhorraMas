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
import 'resultado_pago.dart';
import 'widgets/tarjeta_visual.dart';

/// Pestaña "Pagar": tarjetas de crédito dibujadas (número enmascarado, banco y red), su estado
/// de cuenta, el límite diario y el historial de pagos.
class PagarScreen extends ConsumerWidget {
  const PagarScreen({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final tarjetas = ref.watch(tarjetasProvider);
    final pagos = ref.watch(pagosProvider);
    final limites = ref.watch(limitesProvider).value;
    // Equivalencias en USD a la tasa BCV vigente (referenciales: los pagos solo traen Bs).
    final tasaAsync = ref.watch(tasaHoyProvider);
    final tasa = tasaAsync.value;
    return Scaffold(
      appBar: AppBar(title: const Text('Pagar mis TDC')),
      body: RefreshIndicator(
        onRefresh: () async {
          ref.invalidate(tarjetasProvider);
          ref.invalidate(pagosProvider);
          ref.invalidate(limitesProvider);
          ref.invalidate(tasaHoyProvider);
        },
        child: ListView(
          physics: const AlwaysScrollableScrollPhysics(),
          padding: const EdgeInsets.fromLTRB(16, 4, 16, 32),
          children: [
            RotuloTasa(
              tasaBsX10000: tasa?.valorBsX10000,
              fechaTasa: tasa?.fecha,
              cargando: tasaAsync.isLoading && !tasaAsync.hasValue,
            ),
            // Una sola rúbrica para toda la vista, bajo la píldora (que puede recortarse con texto
            // grande): la fecha completa queda legible junto a las primeras cifras "≈ $".
            if (tasa != null)
              Padding(
                padding: const EdgeInsets.only(left: 4, top: 6),
                child: Rubrica(
                  'Montos en Bs; equivalencias en USD ${Equivalencia.rotulo(tasa.fecha)} '
                  '(tasa vigente, no la de cada pago)',
                  key: const ValueKey('pagar-rubrica-tasa'),
                ),
              ),
            const SizedBox(height: 12),
            if (limites != null) _Limites(limites: limites, tasa: tasa),
            const TituloSeccion('Mis tarjetas'),
            VistaAsync<List<Tarjeta>>(
              valor: tarjetas,
              alReintentar: () => ref.invalidate(tarjetasProvider),
              datos: (lista) => lista.isEmpty
                  ? EstadoVacio(
                      icono: Icons.credit_card_off_outlined,
                      titulo: 'No encontramos tarjetas',
                      texto: 'Vincula tu banco con permiso de débito para ver y pagar tus TDC.',
                      accion: 'Gestionar vínculos',
                      alAccionar: () => context.push('/inicio/consentimientos'),
                    )
                  : Column(
                      children: [
                        for (final t in lista) ...[
                          _TarjetaTdc(
                            tarjeta: t,
                            tasa: tasa,
                            alPagar: () => context.push('/pagar/nuevo', extra: t),
                          ),
                          const SizedBox(height: 16),
                        ],
                      ],
                    ),
            ),
            const TituloSeccion('Historial de pagos'),
            VistaAsync<List<Pago>>(
              valor: pagos,
              alReintentar: () => ref.invalidate(pagosProvider),
              datos: (lista) => lista.isEmpty
                  ? const EstadoVacio(
                      icono: Icons.receipt_long_outlined,
                      titulo: 'Aún no has pagado tarjetas',
                      texto: 'Tus pagos aparecerán aquí con su estado: en proceso, aplicado o reversado.',
                    )
                  : Lamina(
                      relleno: const EdgeInsets.symmetric(vertical: 6),
                      child: Column(
                        children: [
                          for (final p in lista)
                            ListTile(
                              onTap: () => context.push('/pagar/pago/${p.idPago}', extra: p),
                              title: Text(Dinero.bs(p.montoCts),
                                  style: AppTheme.cifra(tamano: 15, peso: FontWeight.w700, color: AhorraColores.of(context).tinta)),
                              subtitle: Text([
                                ?Equivalencia.usdDeBs(p.montoCts, tasa?.valorBsX10000),
                                Fechas.conHora(p.fechaHoraCreacion),
                              ].join(' - ')),
                              trailing: EtiquetaPago(estado: p.estado),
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

class _Limites extends StatelessWidget {
  const _Limites({required this.limites, required this.tasa});

  final Limites limites;
  final Tasa? tasa;

  @override
  Widget build(BuildContext context) {
    final c = AhorraColores.of(context);
    final t = Theme.of(context).textTheme;
    final usado = limites.montoMaxDiarioCts == 0 ? 0.0 : limites.usadoHoyCts / limites.montoMaxDiarioCts;
    return Lamina(
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              Expanded(child: Text('Límite diario', style: t.titleSmall?.copyWith(fontWeight: FontWeight.w700))),
              Text('${limites.operacionesHoy}/${limites.maxOperacionesDiarias} operaciones',
                  style: t.bodySmall?.copyWith(color: c.tintaGris)),
            ],
          ),
          const SizedBox(height: 10),
          TiraProgreso(fraccion: usado, alto: 8),
          const SizedBox(height: 8),
          Text(
            'Usado ${Dinero.bs(limites.usadoHoyCts)} de ${Dinero.bs(limites.montoMaxDiarioCts)}',
            style: t.bodySmall?.copyWith(color: c.tintaGris),
          ),
          if (tasa case final tz?)
            Text(
              // Las dos cifras son equivalencias: ambas llevan "≈".
              '${Equivalencia.usdDeBs(limites.usadoHoyCts, tz.valorBsX10000)} de '
              '${Equivalencia.usdDeBs(limites.montoMaxDiarioCts, tz.valorBsX10000)}',
              style: AppTheme.cifra(tamano: 12, peso: FontWeight.w500, color: c.tintaGris),
            ),
        ],
      ),
    );
  }
}

class _TarjetaTdc extends StatelessWidget {
  const _TarjetaTdc({required this.tarjeta, required this.alPagar, required this.tasa});

  final Tarjeta tarjeta;
  final VoidCallback alPagar;
  final Tasa? tasa;

  @override
  Widget build(BuildContext context) {
    final c = AhorraColores.of(context);
    final t = Theme.of(context).textTheme;
    final ec = tarjeta.estadoCuenta;
    final diasLimite = ec?.fechaLimitePago?.difference(Fechas.soloFecha(DateTime.now())).inDays;
    final urgente = diasLimite != null && diasLimite <= 3;
    return Lamina(
      relleno: const EdgeInsets.all(14),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: [
          Center(
            child: ConstrainedBox(
              constraints: const BoxConstraints(maxWidth: 360),
              child: TarjetaVisual(tarjeta: tarjeta),
            ),
          ),
          const SizedBox(height: 6),
          Center(
            child: Text('Toca la tarjeta para girarla', style: t.bodySmall?.copyWith(color: c.tintaGris)),
          ),
          if (tarjeta.alias != null) ...[
            const SizedBox(height: 10),
            Padding(
              padding: const EdgeInsets.symmetric(horizontal: 4),
              child: Text(tarjeta.alias!, style: t.titleSmall?.copyWith(fontWeight: FontWeight.w700)),
            ),
          ],
          if (ec != null)
            Padding(
              padding: const EdgeInsets.fromLTRB(4, 10, 4, 0),
              child: Column(
                children: [
                  _Dato('Saldo total', Dinero.bs(ec.saldoTotalCts),
                      equivalencia: Equivalencia.usdDeBs(ec.saldoTotalCts, tasa?.valorBsX10000)),
                  _Dato('Pago mínimo', Dinero.bs(ec.pagoMinimoCts),
                      equivalencia: Equivalencia.usdDeBs(ec.pagoMinimoCts, tasa?.valorBsX10000)),
                  _Dato('Fecha de corte', Fechas.corta(ec.fechaCorte)),
                  _Dato(
                    'Fecha límite',
                    '${Fechas.corta(ec.fechaLimitePago)}${diasLimite == null ? '' : ' - ${diasLimite < 0 ? 'vencida' : '$diasLimite días'}'}',
                    color: urgente ? c.peligro : null,
                  ),
                ],
              ),
            ),
          const SizedBox(height: 12),
          FilledButton.icon(
            key: ValueKey('pagar-${tarjeta.idTarjeta}'),
            onPressed: alPagar,
            icon: const Icon(Icons.payments_outlined),
            label: const Text('Pagar esta tarjeta'),
          ),
        ],
      ),
    );
  }
}

class _Dato extends StatelessWidget {
  const _Dato(this.etiqueta, this.valor, {this.color, this.equivalencia});

  final String etiqueta;
  final String valor;
  final Color? color;

  /// Equivalencia en la otra moneda ("≈ $30,94"), si aplica.
  final String? equivalencia;

  @override
  Widget build(BuildContext context) {
    final c = AhorraColores.of(context);
    return Padding(
      padding: const EdgeInsets.symmetric(vertical: 4),
      child: Row(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Expanded(child: Text(etiqueta, style: TextStyle(color: c.tintaGris))),
          Flexible(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.end,
              children: [
                Text(valor,
                    textAlign: TextAlign.end,
                    style: AppTheme.cifra(tamano: 14, peso: FontWeight.w700, color: color ?? c.tinta)),
                if (equivalencia != null)
                  Text(equivalencia!,
                      textAlign: TextAlign.end,
                      style: AppTheme.cifra(tamano: 12, peso: FontWeight.w500, color: c.tintaGris)),
              ],
            ),
          ),
        ],
      ),
    );
  }
}
