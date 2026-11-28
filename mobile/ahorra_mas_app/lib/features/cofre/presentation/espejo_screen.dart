import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../core/money/dinero.dart';
import '../../../core/theme/app_theme.dart';
import '../../../core/util/fechas.dart';
import '../../../core/widgets/comunes.dart';
import '../../../core/widgets/libreta.dart';
import '../domain/cofre_models.dart';
import 'cofre_providers.dart';

/// Espejo de Impacto: cuánto poder de compra salvó el cofre en divisas frente a la devaluación.
/// Solo lee del ledger y de la tasa BCV; es una simulación informativa, no asesoría.
class EspejoScreen extends ConsumerStatefulWidget {
  const EspejoScreen({super.key});

  @override
  ConsumerState<EspejoScreen> createState() => _EspejoScreenState();
}

class _EspejoScreenState extends ConsumerState<EspejoScreen> {
  late MesAnio _mes;

  @override
  void initState() {
    super.initState();
    final hoy = DateTime.now();
    _mes = (anio: hoy.year, mes: hoy.month);
  }

  bool get _esMesActual {
    final hoy = DateTime.now();
    return _mes.anio == hoy.year && _mes.mes == hoy.month;
  }

  void _mover(int delta) {
    final d = DateTime(_mes.anio, _mes.mes + delta);
    setState(() => _mes = (anio: d.year, mes: d.month));
  }

  @override
  Widget build(BuildContext context) {
    final clave = _esMesActual ? null : _mes;
    final espejo = ref.watch(espejoProvider(clave));
    return Scaffold(
      appBar: AppBar(title: const Text('Espejo de Impacto')),
      body: FondoHoja(
        child: RefreshIndicator(
        color: AhorraColores.of(context).tinta,
        onRefresh: () async => ref.invalidate(espejoProvider(clave)),
        child: ListView(
          padding: const EdgeInsets.fromLTRB(20, 4, 20, 32),
          children: [
            Row(
              children: [
                IconButton(onPressed: () => _mover(-1), icon: const Icon(Icons.chevron_left)),
                Expanded(
                  child: Text(
                    Fechas.mesAnio(_mes.anio, _mes.mes),
                    textAlign: TextAlign.center,
                    style: Theme.of(context).textTheme.titleMedium?.copyWith(fontWeight: FontWeight.w700),
                  ),
                ),
                IconButton(
                  onPressed: _esMesActual ? null : () => _mover(1),
                  icon: const Icon(Icons.chevron_right),
                ),
              ],
            ),
            const SizedBox(height: 8),
            VistaAsync<EspejoImpacto>(
              valor: espejo,
              alReintentar: () => ref.invalidate(espejoProvider(clave)),
              datos: (e) => _Contenido(espejo: e),
            ),
          ],
        ),
      ),
      ),
    );
  }
}

class _Contenido extends StatelessWidget {
  const _Contenido({required this.espejo});

  final EspejoImpacto espejo;

  @override
  Widget build(BuildContext context) {
    final t = Theme.of(context).textTheme;
    final cs = Theme.of(context).colorScheme;
    final c = AhorraColores.of(context);
    final e = espejo;
    final inicio = e.tasaInicio;
    final fin = e.tasaFin;
    String valor(int x10000) => Dinero.numero(Dinero.dividirRedondeando(x10000, 100));
    // El único Bs derivado de la vista: el saldo de los cofres a la tasa de cierre (entero, HALF_UP),
    // rotulada en la escalera y en su asiento. La pérdida evitada viene tal cual del contrato.
    final saldoBs = fin == null ? null : Dinero.bs(Dinero.usdABs(e.saldoCofresUsdCts, fin.valorBsX10000));
    // La cifra del espejo es la protagonista; la escalera muestra el porqué (la tasa subió) con los
    // dos puntos reales del contrato; los asientos dan el detalle para la defensa.
    return Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      children: [
        Lamina(
          estilo: EstiloLamina.folio,
          relleno: const EdgeInsets.only(top: 6, bottom: 4),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.stretch,
            children: [
              Row(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Expanded(
                    child: Padding(
                      padding: const EdgeInsets.only(top: 6),
                      child: Text('Lo que tu cofre salvó',
                          style: t.titleSmall?.copyWith(color: c.tintaGris, fontWeight: FontWeight.w600)),
                    ),
                  ),
                  if (e.provisional)
                    Padding(
                      padding: const EdgeInsets.only(left: 8, right: 4, top: 2),
                      child: SelloEstampado(
                        texto: 'Provisional',
                        color: c.tintaGris,
                        grados: 3,
                        tamano: 13,
                        semantica: 'Provisional: el mes aún no cierra',
                      ),
                    ),
                ],
              ),
              const SizedBox(height: 4),
              FittedBox(
                fit: BoxFit.scaleDown,
                alignment: Alignment.centerLeft,
                child: Text(
                  Dinero.bs(e.perdidaEvitadaBsCts),
                  maxLines: 1,
                  style: AppTheme.cifraCondensada(tamano: 52, peso: FontWeight.w800, color: cs.primary, alto: 1.05, espaciado: -0.6),
                ),
              ),
              Text('≈ ${Dinero.usd(e.perdidaEvitadaUsdCts)}',
                  style: AppTheme.cifra(tamano: 18, peso: FontWeight.w600, color: c.tintaGris)),
              const SizedBox(height: 12),
              Text(
                e.frase,
                key: const ValueKey('espejo-frase'),
                style: t.titleMedium?.copyWith(fontWeight: FontWeight.w600, height: 1.35),
              ),
            ],
          ),
        ),
        const EncabezadoFolio('La tasa en el mes'),
        if (inicio != null && fin != null) ...[
          const SizedBox(height: 14),
          EscaleraTasa(
            inicio: (valor: valor(inicio.valorBsX10000), fecha: Fechas.libreta(inicio.fecha)),
            fin: (valor: valor(fin.valorBsX10000), fecha: Fechas.libreta(fin.fecha)),
            sube: fin.valorBsX10000 == inicio.valorBsX10000 ? null : fin.valorBsX10000 > inicio.valorBsX10000,
            semantica: 'La tasa BCV pasó de ${Dinero.tasa(inicio.valorBsX10000)} el ${Fechas.libreta(inicio.fecha)} '
                'a ${Dinero.tasa(fin.valorBsX10000)} el ${Fechas.libreta(fin.fecha)}',
          ),
        ],
        const SizedBox(height: 10),
        Text(
          'Devaluación del bolívar frente al dólar en el mes: ${Dinero.porcentajePb(e.devaluacionPb)}.',
          style: t.bodyMedium?.copyWith(color: c.tinta),
        ),
        const EncabezadoFolio('Asientos del mes'),
        const EncabezadoAsientos(monto: 'Valor'),
        Asiento(
          concepto: 'Saldo de tus cofres',
          subconcepto: fin == null ? null : 'Bs a la tasa de cierre',
          principal: Dinero.usd(e.saldoCofresUsdCts),
          secundaria: saldoBs == null ? null : '≈ $saldoBs',
        ),
        if (inicio != null)
          Asiento(
            concepto: 'Tasa BCV al inicio',
            subconcepto: Fechas.libretaAnio(inicio.fecha),
            principal: Dinero.tasa(inicio.valorBsX10000),
          ),
        if (fin != null)
          Asiento(
            concepto: 'Tasa BCV al cierre',
            subconcepto: Fechas.libretaAnio(fin.fecha),
            principal: Dinero.tasa(fin.valorBsX10000),
          ),
        Asiento(
          concepto: 'Inflación mensual',
          principal: e.inflacionMensualPb == null ? 'Aún no publicada' : Dinero.porcentajePb(e.inflacionMensualPb!),
        ),
        Asiento(
          concepto: 'Tu dinero total',
          principal: Dinero.usd(e.totalUsdCts),
          secundaria: Dinero.bs(e.totalBsCts),
        ),
        const SizedBox(height: 12),
        Text(
          'Calculado con cada aporte vivo de tu cofre: dólares × (tasa de cierre − tasa del día del '
          'aporte o del 1.º del mes).',
          style: t.bodySmall?.copyWith(color: c.tintaGris),
        ),
        const SizedBox(height: 12),
        AvisoSimulacion(texto: e.disclaimer),
      ],
    );
  }
}
