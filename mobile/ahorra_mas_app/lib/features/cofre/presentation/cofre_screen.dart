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
import '../domain/cofre_models.dart';
import 'cofre_providers.dart';
import 'widgets/boton_apartar.dart';
import 'widgets/cofre_widgets.dart';
import '../../../core/widgets/texto_enfasis.dart';

/// Pestaña "Cofre Protector": la hoja del cofre. Primero la meta del día con su sello estampado
/// y la cuota de hoy como cifra protagonista; luego la racha en marcas estampadas, el Espejo de
/// Impacto, los asientos del cofre (lo último apartado) y el resto de las metas.
class CofreScreen extends ConsumerWidget {
  const CofreScreen({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final metas = ref.watch(metasProvider);
    final racha = ref.watch(rachaProvider);
    final espejo = ref.watch(espejoProvider(null));
    final rutas = ref.watch(rutasDelDiaProvider).value ?? const <RutaDelDia>[];
    // Una sola fuente de tasa para toda la vista (encabezado «Mis metas» y cada meta, R0-2).
    final tasa = ref.watch(tasaHoyProvider).value;
    final c = AhorraColores.of(context);
    return Scaffold(
      appBar: AppBar(
        title: const Text('Cofre Protector'),
        actions: [
          TextButton.icon(
            onPressed: () => context.push('/cofre/nueva'),
            icon: const Icon(Icons.add, size: 20),
            label: const Text('Nueva meta'),
          ),
          const SizedBox(width: 8),
        ],
      ),
      body: FondoHoja(
        child: RefreshIndicator(
          color: c.tinta,
          onRefresh: () async {
            ref.invalidate(metasProvider);
            ref.invalidate(rachaProvider);
            ref.invalidate(espejoProvider);
            ref.invalidate(rutasDelDiaProvider);
            ref.invalidate(tasaHoyProvider);
          },
          child: ListView(
            physics: const AlwaysScrollableScrollPhysics(),
            padding: const EdgeInsets.fromLTRB(20, 0, 20, 32),
            children: [
              VistaAsync<List<Meta>>(
                valor: metas,
                alReintentar: () => ref.invalidate(metasProvider),
                datos: (lista) {
                  if (lista.isEmpty) return _SinMetas(alCrear: () => context.push('/cofre/nueva'));
                  // La meta destacada es la primera de la lista con cuota pendiente; si no hay, la primera.
                  final pendientes = rutas.where((r) => !r.cumplida).toList();
                  final destacada = lista.firstWhere(
                    (m) => pendientes.any((r) => r.idMeta == m.idMeta),
                    orElse: () => lista.first,
                  );
                  final pendiente = pendientes.where((r) => r.idMeta == destacada.idMeta).firstOrNull;
                  final resto = lista.where((m) => m.idMeta != destacada.idMeta).toList();
                  // Un solo sello violeta por vista: lo lleva la destacada o, si no tiene, la primera sellada.
                  final idSello = destacada.selloActivo != null
                      ? destacada.idMeta
                      : resto.where((m) => m.selloActivo != null).firstOrNull?.idMeta;
                  final apartado = lista.fold<int>(0, (a, m) => a + m.acumuladoUsdCts);
                  final apartadoBs = Equivalencia.bsDeUsd(apartado, tasa?.valorBsX10000, fechaTasa: tasa?.fecha, rotular: true);
                  return Column(
                    crossAxisAlignment: CrossAxisAlignment.stretch,
                    children: [
                      _Destacada(
                        meta: destacada,
                        ruta: pendiente?.idMeta == destacada.idMeta ? pendiente : null,
                        conSello: idSello == destacada.idMeta,
                        tasa: tasa,
                      ),
                      racha.when(
                        data: (r) => _BloqueRacha(racha: r),
                        loading: () => const SizedBox(height: 80),
                        error: (_, _) => const SizedBox.shrink(),
                      ),
                      // El Espejo va antes de los asientos: es un engranaje del Cofre y debe verse
                      // en la primera pantalla (recorrido_test lo toca sin desplazarse).
                      if (espejo.value case final e?) _BloqueEspejo(espejo: e),
                      _AsientosCofre(meta: destacada),
                      EncabezadoFolio(
                        'Mis metas - ${Dinero.usd(apartado)} apartados${apartadoBs == null ? '' : ' ($apartadoBs)'}',
                        arriba: 28,
                        estilo: Theme.of(context).textTheme.titleSmall?.copyWith(fontWeight: FontWeight.w800, color: c.tinta),
                      ),
                      if (resto.isEmpty)
                        Padding(
                          padding: const EdgeInsets.symmetric(vertical: 12),
                          child: TextoEnfasis(
                            'Solo tienes esta meta. Crea otra con «Nueva meta».',
                            style: Theme.of(context).textTheme.bodySmall?.copyWith(color: c.tintaGris),
                          ),
                        ),
                      for (final m in resto)
                        DecoratedBox(
                          decoration: BoxDecoration(border: Border(bottom: BorderSide(color: c.regla))),
                          child: MetaCard(
                            meta: m,
                            conSello: m.idMeta == idSello,
                            tasaBsX10000: tasa?.valorBsX10000,
                            fechaTasa: tasa?.fecha,
                            onTap: () => context.push('/cofre/meta/${m.idMeta}'),
                          ),
                        ),
                    ],
                  );
                },
              ),
            ],
          ),
        ),
      ),
    );
  }
}

/// La meta del día: su bloque con el sello estampado y la tira, y debajo la cuota de hoy como
/// la cifra protagonista de la pantalla, con su botón de un toque.
class _Destacada extends StatelessWidget {
  const _Destacada({required this.meta, required this.ruta, required this.conSello, required this.tasa});

  final Meta meta;
  final RutaDelDia? ruta;
  final bool conSello;
  final Tasa? tasa;

  @override
  Widget build(BuildContext context) {
    final c = AhorraColores.of(context);
    final t = Theme.of(context).textTheme;
    final r = ruta;
    return Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      children: [
        MetaCard(
          meta: meta,
          conSello: conSello,
          mostrarCuota: ruta == null,
          destacada: true,
          tasaBsX10000: tasa?.valorBsX10000,
          fechaTasa: tasa?.fecha,
          onTap: () => context.push('/cofre/meta/${meta.idMeta}'),
        ),
        if (r != null) ...[
          const SizedBox(height: 2),
          Text(
            r.estatus == 'colchon' ? 'Hoy (día colchón)' : 'Hoy toca apartar',
            style: t.titleSmall?.copyWith(color: c.tintaGris, fontWeight: FontWeight.w600),
          ),
          FittedBox(
            fit: BoxFit.scaleDown,
            alignment: Alignment.centerLeft,
            child: Text(
              Dinero.usd(r.faltanteHoyUsdCts),
              style: AppTheme.cifraCondensada(tamano: 52, peso: FontWeight.w800, color: c.tinta, alto: 1.05, espaciado: -0.8),
            ),
          ),
          const SizedBox(height: 2),
          // La tasa es la fijada para la cuota (no la de la vista) y la fecha es la del periodo, no la
          // de la tasa: no va entre paréntesis tras el valor (R-07, E-4). El periodo va en su propia
          // línea para que el valor de la tasa no se parta («Bs/ USD»).
          Text(
            '${Dinero.bs(Dinero.usdABs(r.faltanteHoyUsdCts, r.tasaValorBsX10000))} a tasa BCV fijada para la cuota '
            '(${Dinero.tasa(r.tasaValorBsX10000)})\n'
            '${r.fecha == null ? '' : 'Cuota del ${Fechas.libreta(r.fecha)} - '}'
            '${r.periodosRestantes} ${r.periodosRestantes == 1 ? 'periodo restante' : 'periodos restantes'}',
            style: t.bodySmall?.copyWith(color: c.tintaGris),
          ),
          const SizedBox(height: 14),
          BotonApartarCuota(ruta: r),
        ],
      ],
    );
  }
}

/// Racha: encabezado de folio que abre la Racha y las marcas estampadas de los últimos días
/// (lleno = aporte, punteado = día colchón, cubierto y nunca rojo).
class _BloqueRacha extends StatelessWidget {
  const _BloqueRacha({required this.racha});

  final Racha racha;

  @override
  Widget build(BuildContext context) {
    final dias = [...racha.ultimosDias]..sort((a, b) => a.fecha.compareTo(b.fecha));
    final recientes = dias.length > 16 ? dias.sublist(dias.length - 16) : dias;
    return Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      children: [
        RachaResumen(racha: racha, onTap: () => context.push('/cofre/racha')),
        if (recientes.isNotEmpty) ...[const SizedBox(height: 12), FranjaDias(dias: recientes)],
      ],
    );
  }
}

/// Asientos del cofre: los 5 aportes y retiros más recientes de la meta del día, con su fecha y
/// su Bs del ledger (`montoBsCts`, a la tasa del día del aporte). Solo lee `aportesProvider`
/// (`GET /metas/{id}/aportes`, UI-12). Si el ledger no trae el Bs, la fila lo dice («Bs al aportar no
/// disponible»): bajo la columna «Bs al aportar» nunca se pone un equivalente a la tasa vigente (H-10).
class _AsientosCofre extends ConsumerWidget {
  const _AsientosCofre({required this.meta});

  final Meta meta;

  static const _maximo = 5;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final c = AhorraColores.of(context);
    final t = Theme.of(context).textTheme;
    final aportes = ref.watch(aportesProvider(meta.idMeta));
    final Widget cuerpo = aportes.when(
      skipLoadingOnRefresh: true,
      skipLoadingOnReload: true,
      loading: () => const LaminaEsqueleto(),
      error: (_, _) => Row(
        children: [
          Expanded(child: Text('No pudimos cargar los asientos', style: t.bodySmall?.copyWith(color: c.tintaGris))),
          TextButton(onPressed: () => ref.invalidate(aportesProvider(meta.idMeta)), child: const Text('Reintentar')),
        ],
      ),
      data: (lista) {
        if (lista.isEmpty) {
          return Padding(
            padding: const EdgeInsets.symmetric(vertical: 12),
            child: Text('Aún no hay asientos: aparta la cuota de hoy y aquí verás el primero.',
                style: t.bodySmall?.copyWith(color: c.tintaGris)),
          );
        }
        final recientes = lista.take(_maximo).toList();
        return Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            const EncabezadoAsientos(fecha: true, monto: 'US\$ / Bs al aportar'),
            for (final a in recientes) _AsientoAporte(aporte: a),
            // Solo texto (E-14): no es un acceso nuevo al Detalle. El Detalle con todo el historial se
            // sigue abriendo como en la base, tocando la meta.
            if (lista.length > _maximo)
              Padding(
                padding: const EdgeInsets.only(top: 8),
                child: Text(
                  'Los $_maximo más recientes de ${lista.length} asientos',
                  textAlign: TextAlign.end,
                  style: t.bodySmall?.copyWith(color: c.tintaGris),
                ),
              ),
          ],
        );
      },
    );
    return Column(
      key: const ValueKey('asientos-cofre'),
      crossAxisAlignment: CrossAxisAlignment.stretch,
      children: [
        const EncabezadoFolio('Asientos del cofre'),
        const SizedBox(height: 4),
        cuerpo,
      ],
    );
  }
}

class _AsientoAporte extends StatelessWidget {
  const _AsientoAporte({required this.aporte});

  /// Texto de la columna «Bs al aportar» cuando el ledger no trae `montoBsCts` (H-10).
  static const bsNoDisponible = 'Bs al aportar no disponible';

  final Aporte aporte;

  @override
  Widget build(BuildContext context) {
    final c = AhorraColores.of(context);
    final a = aporte;
    final concepto = switch (a.origen) {
      _ when a.esRetiro => 'Retiro',
      'cuota_del_dia' => 'Cuota del día',
      'regla' => 'Regla automática',
      _ => 'Aporte manual',
    };
    final signo = a.esRetiro ? '−' : '';
    // Solo el Bs histórico del ledger (a la tasa del día del aporte). Si falta, no se sustituye por
    // un equivalente a la tasa vigente: quedaría bajo «Bs al aportar» sin su fuente ni su fecha.
    final bsLedger = a.montoBsCts;
    final String bs = bsLedger != null ? '$signo${Dinero.bs(bsLedger)}' : bsNoDisponible;
    return Asiento(
      key: ValueKey('asiento-aporte-${a.idAporte}'),
      fecha: Fechas.libreta(a.fechaHora),
      concepto: concepto,
      principal: '$signo${Dinero.usd(a.montoUsdCts)}',
      secundaria: bs,
      // Un retiro va en Tinta Gris con su signo: no es un error, nunca rojo.
      colorPrincipal: a.esRetiro ? c.tintaGris : c.tinta,
    );
  }
}

/// Espejo de Impacto en la hoja: la pérdida evitada en vino, la frase del contrato y el aviso.
/// Todo el bloque abre el detalle con un único gesto, como en la base (E-2, E-15); el encabezado
/// conserva su chevron.
class _BloqueEspejo extends StatelessWidget {
  const _BloqueEspejo({required this.espejo});

  final EspejoImpacto espejo;

  @override
  Widget build(BuildContext context) {
    final c = AhorraColores.of(context);
    final cs = Theme.of(context).colorScheme;
    final t = Theme.of(context).textTheme;
    void abrir() => context.push('/cofre/espejo');
    // El «≈ $» se calcula a la tasa de cierre del cálculo (`tasaFin`), no a la de la vista: se
    // rotula con su propia fecha (E-6). Sin fecha, se dice de dónde viene, nunca «vigente».
    final fechaFin = espejo.tasaFin?.fecha;
    final rotuloUsd = fechaFin != null ? 'a tasa BCV ${Fechas.libreta(fechaFin)}' : 'a tasa BCV de cierre del mes';
    return Lamina(
      estilo: EstiloLamina.folio,
      relleno: EdgeInsets.zero,
      onTap: abrir,
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: [
          // Un solo gesto (el de la lámina), como en `b36bd99:211-232`: el encabezado solo pinta el
          // chevron y no crea una segunda parada de foco ni un segundo botón (E-15).
          const EncabezadoFolio('Espejo de Impacto', chevron: true),
          const SizedBox(height: 10),
          Wrap(
            crossAxisAlignment: WrapCrossAlignment.end,
            spacing: 10,
            children: [
              Text(Dinero.bs(espejo.perdidaEvitadaBsCts),
                  style: AppTheme.cifraCondensada(tamano: 30, peso: FontWeight.w800, color: cs.primary, alto: 1.05)),
              Padding(
                padding: const EdgeInsets.only(bottom: 3),
                child: Text('≈ ${Dinero.usd(espejo.perdidaEvitadaUsdCts)} $rotuloUsd',
                    style: AppTheme.cifra(tamano: 13, peso: FontWeight.w600, color: c.tintaGris)),
              ),
            ],
          ),
          const SizedBox(height: 4),
          Text(espejo.frase, style: t.bodyMedium),
          const SizedBox(height: 4),
          Text(
            AvisoSimulacion.textoBase,
            style: t.bodySmall?.copyWith(color: c.tintaGris, fontStyle: FontStyle.italic),
          ),
        ],
      ),
    );
  }
}

class _SinMetas extends StatelessWidget {
  const _SinMetas({required this.alCrear});

  final VoidCallback alCrear;

  @override
  Widget build(BuildContext context) {
    final t = Theme.of(context).textTheme;
    final c = AhorraColores.of(context);
    return Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      children: [
        const EncabezadoFolio('¿Para qué quieres ahorrar?'),
        const SizedBox(height: 10),
        Text(
          'Elige una meta con fecha y monto en dólares. Nosotros la convertimos en una pequeña '
          'cuota diaria a tasa BCV.',
          style: t.bodyMedium?.copyWith(color: c.tintaGris),
        ),
        const SizedBox(height: 14),
        Align(
          alignment: Alignment.centerLeft,
          child: FilledButton(onPressed: alCrear, child: const Text('Crear mi primera meta')),
        ),
      ],
    );
  }
}
