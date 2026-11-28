import 'package:ahorra_mas_app/app/app.dart';
import 'package:ahorra_mas_app/core/config/app_config.dart';
import 'package:ahorra_mas_app/core/di/providers.dart';
import 'package:ahorra_mas_app/core/money/dinero.dart';
import 'package:ahorra_mas_app/core/storage/almacen_seguro.dart';
import 'package:ahorra_mas_app/core/widgets/comunes.dart';
import 'package:ahorra_mas_app/fake/fake_api.dart';
import 'package:ahorra_mas_app/features/cofre/domain/cofre_models.dart';
import 'package:ahorra_mas_app/features/cofre/presentation/cofre_providers.dart';
import 'package:ahorra_mas_app/features/consolidacion/domain/consolidacion_models.dart';
import 'package:ahorra_mas_app/features/consolidacion/presentation/consolidacion_providers.dart';
import 'package:ahorra_mas_app/features/pagos/domain/pagos_models.dart';
import 'package:ahorra_mas_app/features/pagos/presentation/pagos_providers.dart';
import 'package:ahorra_mas_app/features/puntos/domain/puntos.dart';
import 'package:ahorra_mas_app/features/puntos/presentation/puntos_providers.dart';
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:intl/date_symbol_data_local.dart';

/// Ronda 3 del paquete 2026-11-27-ui-libreta: UI-14 (H-09 de Codex), H2-01 (Auditor-Claude) y H-10
/// (Codex). Solo presentación (UI-13): ningún flujo, ruta, provider ni dato cambia; las pruebas
/// sobrescriben providers solo para fabricar el escenario (listas vacías, fecha de periodo, Bs nulo).

Widget _app(FakeApi fake, {List overrides = const []}) => ProviderScope(
      retry: (_, _) => null,
      overrides: [
        appConfigProvider.overrideWithValue(const AppConfig(apiBaseUrl: 'http://test/api/v1', fakeApi: true)),
        fakeApiProvider.overrideWithValue(fake),
        almacenSeguroProvider.overrideWithValue(AlmacenEnMemoria()),
        ...overrides.cast(),
      ],
      child: const AhorraApp(),
    );

Future<void> _entrar(WidgetTester tester, FakeApi fake, {List overrides = const []}) async {
  await tester.pumpWidget(_app(fake, overrides: overrides));
  await tester.pumpAndSettle();
  await tester.enterText(find.byKey(const ValueKey('login-cedula')), '${FakeApi.cedulaDemo}');
  await tester.ensureVisible(find.byKey(const ValueKey('login-continuar')));
  await tester.tap(find.byKey(const ValueKey('login-continuar')));
  await tester.pumpAndSettle();
  for (final d in FakeApi.pinDemo.split('')) {
    await tester.ensureVisible(find.byKey(ValueKey('pin-$d')));
    await tester.tap(find.byKey(ValueKey('pin-$d')));
  }
  await tester.pump();
  await tester.ensureVisible(find.byKey(const ValueKey('login-entrar')));
  await tester.tap(find.byKey(const ValueKey('login-entrar')));
  await tester.pumpAndSettle();
}

Future<void> _irA(WidgetTester tester, String pestana) async {
  await tester.tap(find.descendant(of: find.byType(NavigationBar), matching: find.text(pestana)));
  await tester.pumpAndSettle();
}

void _pantallaAlta(WidgetTester tester) {
  tester.view.physicalSize = const Size(1080, 6000);
  tester.view.devicePixelRatio = 3.0;
  addTearDown(tester.view.reset);
}

/// Ningún botón (de ningún tipo) dentro del estado vacío que lleva [titulo].
void _vacioSinAccion(String titulo) {
  final vacio = find.ancestor(of: find.text(titulo), matching: find.byType(EstadoVacio));
  expect(vacio, findsOneWidget, reason: titulo);
  expect(find.descendant(of: vacio, matching: find.byType(ButtonStyleButton)), findsNothing, reason: titulo);
  expect(find.descendant(of: vacio, matching: find.byType(InkWell)), findsNothing, reason: titulo);
}

void main() {
  setUpAll(() async {
    await initializeDateFormatting('es');
  });

  group('UI-14 · H-09: los estados vacíos vuelven a ser solo texto e icono (como b36bd99)', () {
    testWidgets('Pagar sin tarjetas: sin «Gestionar vínculos»; el acceso de Inicio a los vínculos sigue',
        (tester) async {
      _pantallaAlta(tester);
      await _entrar(tester, FakeApi(latencia: Duration.zero), overrides: [
        tarjetasProvider.overrideWith((ref) async => const <Tarjeta>[]),
      ]);
      await _irA(tester, 'Pagar');
      _vacioSinAccion('No encontramos tarjetas');
      expect(find.text('Vincula tu banco con permiso de débito para ver y pagar tus TDC.'), findsOneWidget);
      expect(find.byIcon(Icons.credit_card_off_outlined), findsOneWidget);
      expect(find.text('Gestionar vínculos'), findsNothing);

      // Acceso original (b36bd99): «Gestionar vínculos» bajo la tapa de Inicio.
      await _irA(tester, 'Inicio');
      await tester.tap(find.text('Gestionar vínculos'));
      await tester.pumpAndSettle();
      expect(find.text('Vínculos con bancos'), findsOneWidget);
    });

    testWidgets('Vínculos vacío: sin segundo botón; vincular sigue en el botón flotante «Vincular»',
        (tester) async {
      _pantallaAlta(tester);
      await _entrar(tester, FakeApi(latencia: Duration.zero), overrides: [
        consentimientosProvider.overrideWith((ref) async => const <Consentimiento>[]),
      ]);
      await tester.tap(find.text('Gestionar vínculos'));
      await tester.pumpAndSettle();
      expect(find.text('Vínculos con bancos'), findsOneWidget);
      _vacioSinAccion('Aún no vinculas bancos');
      expect(find.text('Vincular un banco'), findsNothing);

      // El acceso de la base: el FAB abre la hoja de selección de bancos (iniciarVinculacion).
      final fab = find.widgetWithText(FloatingActionButton, 'Vincular');
      expect(fab, findsOneWidget);
      await tester.tap(fab);
      await tester.pumpAndSettle();
      expect(find.byType(BottomSheet), findsOneWidget);
    });

    testWidgets('Puntos sin movimientos ni canjes: sin «Ir a mi Cofre» ni «Ver recompensas»; las pestañas siguen',
        (tester) async {
      _pantallaAlta(tester);
      final fake = FakeApi(latencia: Duration.zero);
      await _entrar(tester, fake, overrides: [
        movimientosPuntosProvider.overrideWith((ref) async => const <MovimientoPuntos>[]),
        canjesProvider.overrideWith((ref) async => const <Canje>[]),
      ]);
      await _irA(tester, 'Puntos');
      _vacioSinAccion('Aún no tienes movimientos');
      expect(find.text('Ir a mi Cofre'), findsNothing);

      await tester.tap(find.widgetWithText(Tab, 'Mis canjes'));
      await tester.pumpAndSettle();
      _vacioSinAccion('Aún no has canjeado recompensas');
      expect(find.text('Ver recompensas'), findsNothing);

      // Accesos de la base: la pestaña «Recompensas» y la barra de navegación (Cofre).
      await tester.tap(find.widgetWithText(Tab, 'Recompensas'));
      await tester.pumpAndSettle();
      final primera = (await fake.recompensas()).first;
      expect(find.textContaining(primera.descripcion), findsWidgets);
      await _irA(tester, 'Cofre');
      expect(find.text('Hoy toca apartar'), findsOneWidget);
    });
  });

  group('H2-01 · Detalle de meta: la fecha del periodo nunca rotula la tasa', () {
    testWidgets('cuota del lunes 24 nov a 490,00: «fijada para la cuota (490,00 Bs/USD)», sin fecha tras la tasa',
        (tester) async {
      _pantallaAlta(tester);
      final fake = FakeApi(latencia: Duration.zero);
      const tasaCuota = 4900000;
      await _entrar(tester, fake, overrides: [
        metaProvider.overrideWith((ref, id) async {
          final m = await fake.meta(id);
          final r = m.cuotaHoy!;
          return Meta(
            idMeta: m.idMeta,
            nombre: m.nombre,
            categoria: m.categoria,
            montoObjetivoUsdCts: m.montoObjetivoUsdCts,
            fechaObjetivo: m.fechaObjetivo,
            frecuenciaCuota: m.frecuenciaCuota,
            estatus: m.estatus,
            acumuladoUsdCts: m.acumuladoUsdCts,
            progresoPb: m.progresoPb,
            fechaCreacion: m.fechaCreacion,
            sello: m.sello,
            cuotaHoy: RutaDelDia(
              idMeta: r.idMeta,
              nombreMeta: r.nombreMeta,
              fecha: DateTime(2026, 11, 24),
              montoSugeridoUsdCts: r.montoSugeridoUsdCts,
              montoSugeridoBsCts: Dinero.usdABs(r.montoSugeridoUsdCts, tasaCuota),
              tasaValorBsX10000: tasaCuota,
              aportadoHoyUsdCts: r.aportadoHoyUsdCts,
              estatus: r.estatus,
              periodosRestantes: r.periodosRestantes,
              mensaje: r.mensaje,
            ),
          );
        }),
      ]);
      final ruta = (await fake.rutasDelDia()).firstWhere((r) => !r.cumplida);
      await tester.tap(find.textContaining('Ruta de hoy - '));
      await tester.pumpAndSettle();
      expect(find.widgetWithText(AppBar, ruta.nombreMeta), findsOneWidget);

      final meta = await fake.meta(ruta.idMeta);
      final linea = tester.widget<Text>(find.byKey(const ValueKey('meta-acumulado-bs')));
      expect(
        linea.data,
        // Entre «490,00» y «Bs/USD» va un espacio duro (U+00A0): la tasa nunca se parte.
        '≈ ${Dinero.bs(Dinero.usdABs(meta.acumuladoUsdCts, tasaCuota))} a tasa BCV fijada para la cuota (490,00\u00A0Bs/USD)',
      );
      // Ninguna tasa de la vista va seguida de una fecha entre paréntesis (forma de CL-04/H2-01).
      expect(find.textContaining(RegExp(r'Bs/USD \(\d')), findsNothing);
      expect(find.textContaining('(24 nov)'), findsNothing);
      // La fecha del periodo se sigue mostrando, como periodo, en la tarjeta de la Ruta.
      expect(find.textContaining('Cuota del 24 nov'), findsOneWidget);
    });
  });

  group('H-10 · asiento sin Bs histórico', () {
    testWidgets('montoBsCts nulo ⇒ «Bs al aportar no disponible»; la fila de control conserva su Bs del ledger',
        (tester) async {
      _pantallaAlta(tester);
      final fake = FakeApi(latencia: Duration.zero);
      // Bs histórico de control a 300,00 Bs/USD, distinto del equivalente a la tasa vigente.
      final aportes = [
        Aporte(
          idAporte: 9001,
          fechaHora: DateTime(2026, 10, 15, 9),
          tipo: 'aporte',
          origen: 'manual',
          montoUsdCts: 1000,
          montoBsCts: null,
        ),
        Aporte(
          idAporte: 9002,
          fechaHora: DateTime(2026, 10, 1, 9),
          tipo: 'aporte',
          origen: 'cuota_del_dia',
          montoUsdCts: 1000,
          montoBsCts: 300000,
        ),
      ];
      await _entrar(tester, fake, overrides: [
        aportesProvider.overrideWith((ref, id) async => aportes),
      ]);
      await _irA(tester, 'Cofre');
      final tasaVigente = (await fake.tasaHoy()).valorBsX10000;
      final equivalenteVigente = Dinero.bs(Dinero.usdABs(1000, tasaVigente));
      expect(equivalenteVigente, isNot(Dinero.bs(300000)));

      final sinBs = find.byKey(const ValueKey('asiento-aporte-9001'));
      expect(sinBs, findsOneWidget);
      expect(find.descendant(of: sinBs, matching: find.text(Dinero.usd(1000))), findsOneWidget);
      expect(find.descendant(of: sinBs, matching: find.text('Bs al aportar no disponible')), findsOneWidget);
      expect(find.descendant(of: sinBs, matching: find.textContaining('Bs ')), findsOneWidget,
          reason: 'el único texto con «Bs » de la fila es el aviso');
      expect(find.descendant(of: sinBs, matching: find.textContaining('≈')), findsNothing);
      expect(find.descendant(of: sinBs, matching: find.textContaining(equivalenteVigente)), findsNothing);

      final control = find.byKey(const ValueKey('asiento-aporte-9002'));
      expect(find.descendant(of: control, matching: find.text(Dinero.bs(300000))), findsOneWidget);
      expect(find.descendant(of: control, matching: find.textContaining('no disponible')), findsNothing);
      expect(find.descendant(of: control, matching: find.textContaining(equivalenteVigente)), findsNothing);
    });
  });
}
