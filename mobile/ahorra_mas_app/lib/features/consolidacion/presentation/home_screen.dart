import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';

import '../../../core/di/providers.dart';
import '../../../core/money/dinero.dart';
import '../../../core/session/session_controller.dart';
import '../../../core/theme/app_theme.dart';
import '../../../core/util/fechas.dart';
import '../../../core/widgets/comunes.dart';
import '../../../core/widgets/libreta.dart';
import '../../auth/domain/recuerdo_equipo.dart';
import '../../auth/presentation/auth_providers.dart';
import '../../cofre/domain/cofre_models.dart';
import '../../cofre/presentation/cofre_providers.dart';
import '../../cofre/presentation/widgets/boton_apartar.dart';
import '../domain/consolidacion_models.dart';
import 'consolidacion_providers.dart';
import 'vincular_bancos.dart';
import 'widgets/grafico_posicion.dart';

/// Inicio: la libreta abierta. Arriba, la tapa vino a sangre con la posición global en USD y Bs,
/// cuánto está protegido en divisas y la tasa BCV con su fecha; debajo, sobre la hoja, la Ruta
/// de hoy y la hoja de posición (dona y un asiento por cuenta, en las dos monedas).
class HomeScreen extends ConsumerWidget {
  const HomeScreen({super.key});

  Future<void> _refrescar(WidgetRef ref) async {
    try {
      await ref.read(consolidacionRepositoryProvider).sincronizar();
    } catch (_) {
      // Si la sincronización falla mostramos el último consolidado disponible.
    }
    ref.invalidate(rutasDelDiaProvider);
    ref.invalidate(consolidadoProvider);
    await ref.read(consolidadoProvider.future).catchError((_) => _vacio);
  }

  static final _vacio = Consolidado(
    tasa: const Tasa(fecha: null, valorBsX10000: 0),
    totalBsCts: 0,
    totalUsdCts: 0,
    actualizadoEn: null,
    instituciones: const [],
  );

  static const _margen = EdgeInsets.symmetric(horizontal: 20);

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final usuario = ref.watch(sessionProvider)?.usuario;
    final consolidado = ref.watch(consolidadoProvider);
    // El equipo recuerda los bancos (sin montos) para mostrarlos en el login la próxima vez.
    ref.listen(consolidadoProvider, (_, s) {
      final d = s.value;
      if (d == null) return;
      ref.read(recuerdoEquipoServiceProvider).recordarBancos([
        for (final i in d.instituciones) BancoRecordado(nombre: i.nombre, tipo: i.tipo),
      ]);
    });
    final c = AhorraColores.of(context);
    final t = Theme.of(context).textTheme;
    return Scaffold(
      // La barra superior es parte de la tapa: mismo vino, sin costura entre ambas.
      appBar: AppBar(
        backgroundColor: c.tapa,
        foregroundColor: c.sobreTapa,
        systemOverlayStyle: SystemUiOverlayStyle.light.copyWith(statusBarColor: Colors.transparent),
        iconTheme: IconThemeData(color: c.sobreTapa),
        actionsIconTheme: IconThemeData(color: c.sobreTapa),
        titleTextStyle: t.headlineSmall?.copyWith(fontWeight: FontWeight.w800, color: c.sobreTapa),
        titleSpacing: 20,
        title: Row(
          children: [
            Container(
              width: 34,
              height: 34,
              decoration: BoxDecoration(color: c.sobreTapa, borderRadius: BorderRadius.circular(6)),
              child: Icon(Icons.savings_rounded, size: 20, color: c.tapa),
            ),
            const SizedBox(width: 12),
            Expanded(
              child: Text(
                'Hola, ${usuario?.primerNombre ?? ''}',
                overflow: TextOverflow.ellipsis,
              ),
            ),
          ],
        ),
        actions: [
          IconButton(
            tooltip: 'Notificaciones',
            onPressed: () => context.push('/mas/notificaciones'),
            icon: const Icon(Icons.notifications_none_rounded),
          ),
          const SizedBox(width: 8),
        ],
      ),
      body: RefreshIndicator(
        color: c.tapa,
        onRefresh: () => _refrescar(ref),
        child: ListView(
          physics: const AlwaysScrollableScrollPhysics(),
          padding: const EdgeInsets.only(bottom: 28),
          children: [
            VistaAsync<Consolidado>(
              valor: consolidado,
              alReintentar: () => ref.invalidate(consolidadoProvider),
              cargando: const Padding(padding: EdgeInsets.fromLTRB(20, 16, 20, 0), child: LaminaEsqueleto()),
              datos: (datos) => Column(
                crossAxisAlignment: CrossAxisAlignment.stretch,
                children: [
                  _Tapa(consolidado: datos),
                  Padding(padding: _margen, child: _Vinculos(instituciones: datos.instituciones.length)),
                  const Padding(padding: _margen, child: _RutaDeHoy()),
                  Padding(
                    padding: _margen,
                    child: datos.instituciones.isEmpty ? const _SinBancos() : GraficoPosicion(consolidado: datos),
                  ),
                  const SizedBox(height: 22),
                  Padding(padding: _margen, child: _Pie(consolidado: datos)),
                ],
              ),
            ),
          ],
        ),
      ),
    );
  }
}

/// Tapa vino: "Posición global" con el total en USD como cifra protagonista y su equivalente en
/// Bs, cuánto está protegido en divisas frente a lo que sigue en bolívares y la etiqueta de la
/// tasa BCV. Plana, sin sombra ni anillos (UI-08), con la costura corriendo por el borde inferior.
/// El ojo oculta los montos (p. ej. en lugares públicos).
class _Tapa extends StatefulWidget {
  const _Tapa({required this.consolidado});

  final Consolidado consolidado;

  @override
  State<_Tapa> createState() => _TapaState();
}

class _TapaState extends State<_Tapa> {
  bool _oculto = false;

  static const _velo = '••••••';

  @override
  Widget build(BuildContext context) {
    final c = AhorraColores.of(context);
    final t = Theme.of(context).textTheme;
    final consolidado = widget.consolidado;
    final cuentas = consolidado.cuentas;
    final tasa = consolidado.tasa;
    var enDivisasUsdCts = 0;
    var enBolivaresUsdCts = 0;
    for (final cu in cuentas) {
      if (cu.moneda == 'VES') {
        enBolivaresUsdCts += cu.saldoUsdCts;
      } else {
        enDivisasUsdCts += cu.saldoUsdCts;
      }
    }
    final base = enDivisasUsdCts + enBolivaresUsdCts;
    final reducir = MediaQuery.maybeDisableAnimationsOf(context) ?? false;
    final cifraTapa = AppTheme.cifraCondensada(tamano: 64, peso: FontWeight.w800, color: c.sobreTapa, alto: 0.95, espaciado: -1.2);

    return TapaLibreta(
      costura: CosturaTapa.abajo,
      relleno: const EdgeInsets.fromLTRB(20, 2, 10, 30),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            crossAxisAlignment: CrossAxisAlignment.center,
            children: [
              // Con texto grande, "en 5 cuentas" baja de línea en vez de cortar el rótulo.
              Expanded(
                child: Wrap(
                  spacing: 8,
                  crossAxisAlignment: WrapCrossAlignment.end,
                  children: [
                    Text('Posición global', style: t.titleSmall?.copyWith(color: c.sobreTapa, fontWeight: FontWeight.w700)),
                    if (cuentas.isNotEmpty)
                      Text(
                        'en ${cuentas.length} ${cuentas.length == 1 ? 'cuenta' : 'cuentas'}',
                        style: t.bodySmall?.copyWith(color: c.sobreTapaTenue),
                      ),
                  ],
                ),
              ),
              IconButton(
                key: const ValueKey('tapa-ocultar'),
                tooltip: _oculto ? 'Mostrar montos' : 'Ocultar montos',
                onPressed: () => setState(() => _oculto = !_oculto),
                color: c.sobreTapa,
                icon: Icon(_oculto ? Icons.visibility_off_outlined : Icons.visibility_outlined, size: 22),
              ),
            ],
          ),
          Padding(
            padding: const EdgeInsets.only(right: 10),
            child: AnimatedSwitcher(
              duration: reducir ? Duration.zero : const Duration(milliseconds: 200),
              child: _oculto
                  ? Column(
                      key: const ValueKey('montos-ocultos'),
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Text('\$ $_velo', style: cifraTapa),
                        const SizedBox(height: 6),
                        Text('Bs $_velo',
                            style: AppTheme.cifra(tamano: 18, peso: FontWeight.w600, color: c.sobreTapaTenue)),
                      ],
                    )
                  : Column(
                      key: const ValueKey('montos-visibles'),
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        FittedBox(
                          fit: BoxFit.scaleDown,
                          alignment: Alignment.centerLeft,
                          child: Text(
                            Dinero.usd(consolidado.totalUsdCts),
                            key: const ValueKey('total-usd'),
                            style: cifraTapa,
                          ),
                        ),
                        const SizedBox(height: 6),
                        Row(
                          children: [
                            Text('≈ ', style: AppTheme.cifra(tamano: 18, color: c.sobreTapaTenue)),
                            Flexible(
                              child: Text(
                                Dinero.bs(consolidado.totalBsCts),
                                key: const ValueKey('total-bs'),
                                overflow: TextOverflow.ellipsis,
                                style: AppTheme.cifra(tamano: 18, peso: FontWeight.w600, color: c.sobreTapaTenue),
                              ),
                            ),
                          ],
                        ),
                      ],
                    ),
            ),
          ),
          if (base > 0) ...[
            const SizedBox(height: 20),
            Padding(
              padding: const EdgeInsets.only(right: 10),
              child: _Composicion(
                enDivisasUsdCts: enDivisasUsdCts,
                enBolivaresUsdCts: enBolivaresUsdCts,
                oculto: _oculto,
              ),
            ),
          ],
          if (tasa.valorBsX10000 > 0) ...[
            const SizedBox(height: 16),
            Padding(
              padding: const EdgeInsets.only(right: 10),
              child: PildoraTasa(
                tasa: Dinero.numero(Dinero.dividirRedondeando(tasa.valorBsX10000, 100)),
                fecha: Fechas.libreta(tasa.fecha),
                sobreTapa: true,
              ),
            ),
          ],
        ],
      ),
    );
  }
}

/// Barra de composición de la tapa: qué parte del dinero está en divisas (USD, USDT),
/// protegida de la devaluación, y qué parte sigue en bolívares. Extremos rectos.
class _Composicion extends StatelessWidget {
  const _Composicion({required this.enDivisasUsdCts, required this.enBolivaresUsdCts, required this.oculto});

  final int enDivisasUsdCts;
  final int enBolivaresUsdCts;
  final bool oculto;

  @override
  Widget build(BuildContext context) {
    final c = AhorraColores.of(context);
    final t = Theme.of(context).textTheme;
    final total = enDivisasUsdCts + enBolivaresUsdCts;
    final pct = (enDivisasUsdCts * 100 / total).round();
    final flexDivisas = (enDivisasUsdCts * 1000 / total).round();
    final flexBs = 1000 - flexDivisas;
    final suave = c.sobreTapa.withValues(alpha: 0.28);
    return Semantics(
      label: '$pct por ciento de tu dinero está protegido en divisas',
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: [
          Row(
            children: [
              Expanded(
                child: Text('Protegido en divisas',
                    style: t.labelMedium?.copyWith(color: c.sobreTapaTenue, fontWeight: FontWeight.w600)),
              ),
              Text('$pct %', style: AppTheme.cifraCondensada(tamano: 18, peso: FontWeight.w800, color: c.sobreTapa)),
            ],
          ),
          const SizedBox(height: 8),
          SizedBox(
            height: 6,
            child: Row(
              crossAxisAlignment: CrossAxisAlignment.stretch,
              children: [
                if (flexDivisas > 0) Expanded(flex: flexDivisas, child: ColoredBox(color: c.sobreTapa)),
                if (flexDivisas > 0 && flexBs > 0) const SizedBox(width: 2),
                if (flexBs > 0) Expanded(flex: flexBs, child: ColoredBox(color: suave)),
              ],
            ),
          ),
          const SizedBox(height: 10),
          Row(
            children: [
              Expanded(
                child: _Leyenda(
                  color: c.sobreTapa,
                  texto: 'Divisas',
                  monto: oculto ? '••••' : Dinero.usd(enDivisasUsdCts),
                ),
              ),
              Expanded(
                child: _Leyenda(
                  color: suave,
                  texto: 'Bolívares',
                  monto: oculto ? '••••' : Dinero.usd(enBolivaresUsdCts),
                ),
              ),
            ],
          ),
        ],
      ),
    );
  }
}

class _Leyenda extends StatelessWidget {
  const _Leyenda({required this.color, required this.texto, required this.monto});

  final Color color;
  final String texto;
  final String monto;

  @override
  Widget build(BuildContext context) {
    final c = AhorraColores.of(context);
    return Row(
      children: [
        Container(width: 9, height: 9, color: color),
        const SizedBox(width: 6),
        Flexible(
          child: Text.rich(
            TextSpan(children: [
              TextSpan(text: '$texto  ', style: TextStyle(color: c.sobreTapaTenue)),
              TextSpan(text: monto, style: AppTheme.cifra(tamano: 12.5, peso: FontWeight.w700, color: c.sobreTapa)),
            ]),
            overflow: TextOverflow.ellipsis,
            style: TextStyle(fontFamily: AppTheme.familia, fontSize: 12.5, fontWeight: FontWeight.w500),
          ),
        ),
      ],
    );
  }
}

/// La cuota de hoy de la meta pendiente, escrita sobre la hoja con su botón de un toque.
class _RutaDeHoy extends ConsumerWidget {
  const _RutaDeHoy();

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final rutas = ref.watch(rutasDelDiaProvider).value ?? const <RutaDelDia>[];
    if (rutas.isEmpty) return const SizedBox.shrink();
    final pendientes = rutas.where((r) => !r.cumplida).toList();
    final c = AhorraColores.of(context);
    final t = Theme.of(context).textTheme;
    final ruta = pendientes.isEmpty ? rutas.first : pendientes.first;
    if (pendientes.isEmpty) {
      return Padding(
        padding: const EdgeInsets.only(top: 14),
        child: InkWell(
          onTap: () => context.go('/cofre/meta/${ruta.idMeta}'),
          // Blanco de al menos 48 dp, como la lámina tocable de la base (E-19).
          child: ConstrainedBox(
            constraints: const BoxConstraints(minHeight: 48),
            child: Padding(
              padding: const EdgeInsets.symmetric(vertical: 10),
              child: Row(
                children: [
                  Icon(Icons.check_rounded, size: 20, color: c.exito),
                  const SizedBox(width: 10),
                  Expanded(child: Text('¡Cumpliste tu Ruta de hoy!', style: t.titleSmall)),
                ],
              ),
            ),
          ),
        ),
      );
    }
    // Toda la lámina abre el detalle de la meta, como en la base (E-2). El botón y «y N más» son
    // gestos anidados: ganan su propio toque y no navegan al detalle.
    return Padding(
      padding: const EdgeInsets.only(top: 14),
      child: Lamina(
        estilo: EstiloLamina.folio,
        relleno: EdgeInsets.zero,
        onTap: () => context.go('/cofre/meta/${ruta.idMeta}'),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            Padding(
              padding: const EdgeInsets.symmetric(vertical: 6),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.stretch,
                children: [
                  Text('Ruta de hoy - ${Fechas.libreta(ruta.fecha ?? DateTime.now())}',
                      style: t.bodySmall?.copyWith(color: c.tintaGris)),
                  const SizedBox(height: 2),
                  // Línea de guía de la libreta: los puntos corren por detrás, y el concepto y la
                  // cifra los tapan con el color del papel (el concepto se acorta si no cabe).
                  Stack(
                    children: [
                      const Positioned(left: 0, right: 0, bottom: 7, child: GuiaPunteada()),
                      Row(
                        mainAxisAlignment: MainAxisAlignment.spaceBetween,
                        crossAxisAlignment: CrossAxisAlignment.end,
                        children: [
                          Flexible(
                            child: ColoredBox(
                              color: c.hoja,
                              child: Padding(
                                padding: const EdgeInsets.only(right: 8),
                                child: Text('${ruta.nombreMeta}, hoy toca',
                                    overflow: TextOverflow.ellipsis,
                                    style: t.titleSmall?.copyWith(fontWeight: FontWeight.w700)),
                              ),
                            ),
                          ),
                          ColoredBox(
                            color: c.hoja,
                            child: Padding(
                              padding: const EdgeInsets.only(left: 8),
                              child: Text(Dinero.usd(ruta.faltanteHoyUsdCts),
                                  style: AppTheme.cifraCondensada(tamano: 24, peso: FontWeight.w800, color: c.tinta)),
                            ),
                          ),
                        ],
                      ),
                    ],
                  ),
                ],
              ),
            ),
            const SizedBox(height: 10),
            BotonApartarCuota(ruta: ruta),
            if (pendientes.length > 1)
              Align(
                alignment: Alignment.center,
                child: TextButton(
                  onPressed: () => context.go('/cofre'),
                  child: Text('y ${pendientes.length - 1} más en tu Cofre'),
                ),
              ),
          ],
        ),
      ),
    );
  }
}

/// Línea de vínculos bajo la tapa: cuántas instituciones y acceso a sus consentimientos.
class _Vinculos extends StatelessWidget {
  const _Vinculos({required this.instituciones});

  final int instituciones;

  @override
  Widget build(BuildContext context) {
    final c = AhorraColores.of(context);
    final texto = switch (instituciones) {
      0 => 'Sin instituciones vinculadas',
      1 => '1 institución vinculada',
      _ => '$instituciones instituciones vinculadas',
    };
    return Padding(
      padding: const EdgeInsets.only(top: 6),
      // El botón va en una sola línea y a la derecha, con su ancho natural (hasta el 60 % de la fila:
      // si no cabe, se reduce entero y nunca se parte). Con texto grande es la cuenta de vínculos la
      // que envuelve (E-10).
      child: LayoutBuilder(
        builder: (context, l) => Row(
          children: [
            Icon(Icons.link_rounded, size: 18, color: c.tintaGris),
            const SizedBox(width: 6),
            Expanded(
              child: Text(texto, style: Theme.of(context).textTheme.bodySmall?.copyWith(color: c.tintaGris)),
            ),
            ConstrainedBox(
              constraints: BoxConstraints(maxWidth: l.maxWidth * 0.6),
              child: TextButton(
                onPressed: () => context.push('/inicio/consentimientos'),
                child: const FittedBox(
                  fit: BoxFit.scaleDown,
                  child: Text('Gestionar vínculos', maxLines: 1),
                ),
              ),
            ),
          ],
        ),
      ),
    );
  }
}

/// Pie: botón para vincular más bancos, regla de oro y hora de sincronización.
class _Pie extends ConsumerWidget {
  const _Pie({required this.consolidado});

  final Consolidado consolidado;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final c = AhorraColores.of(context);
    final t = Theme.of(context).textTheme;
    return Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      children: [
        OutlinedButton.icon(
          key: const ValueKey('btn-vincular'),
          onPressed: () => iniciarVinculacion(context, ref),
          icon: const Icon(Icons.add_rounded, size: 20),
          label: const Text('Vincular bancos'),
        ),
        const SizedBox(height: 16),
        const AvisoSinClaves(compacto: true),
        const SizedBox(height: 4),
        Padding(
          padding: const EdgeInsets.only(left: 20),
          child: Text('Sincronizado ${Fechas.conHora(consolidado.actualizadoEn)}',
              style: t.bodySmall?.copyWith(color: c.tintaGris)),
        ),
      ],
    );
  }
}

class _SinBancos extends StatelessWidget {
  const _SinBancos();

  @override
  Widget build(BuildContext context) {
    final t = Theme.of(context).textTheme;
    final c = AhorraColores.of(context);
    return Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      children: [
        const EncabezadoFolio('Tu libreta está en blanco'),
        const SizedBox(height: 10),
        Text(
          'Vincula tus bancos y billeteras desde la página oficial de cada banco. Aquí verás '
          'todo tu dinero en un solo lugar, en Bs y USD a tasa BCV.',
          style: t.bodyMedium?.copyWith(color: c.tintaGris),
        ),
      ],
    );
  }
}
