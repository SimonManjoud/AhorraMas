import 'dart:ui' show SemanticsAction;

import 'package:ahorra_mas_app/app/app.dart';
import 'package:ahorra_mas_app/core/config/app_config.dart';
import 'package:ahorra_mas_app/core/di/providers.dart';
import 'package:ahorra_mas_app/core/money/dinero.dart';
import 'package:ahorra_mas_app/core/storage/almacen_seguro.dart';
import 'package:ahorra_mas_app/core/widgets/dinero_widgets.dart';
import 'package:ahorra_mas_app/fake/fake_api.dart';
import 'package:ahorra_mas_app/features/cofre/domain/cofre_models.dart';
import 'package:ahorra_mas_app/features/cofre/presentation/cofre_providers.dart';
import 'package:ahorra_mas_app/features/cofre/presentation/espejo_screen.dart';
import 'package:ahorra_mas_app/features/cofre/presentation/meta_detalle_screen.dart';
import 'package:ahorra_mas_app/features/cofre/presentation/racha_screen.dart';
import 'package:ahorra_mas_app/features/cofre/presentation/widgets/cofre_widgets.dart';
import 'package:ahorra_mas_app/features/consolidacion/domain/consolidacion_models.dart';
import 'package:ahorra_mas_app/features/consolidacion/presentation/consolidacion_providers.dart';
import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:intl/date_symbol_data_local.dart';

import '../capturas/arnes_capturas.dart';
import 'recolector_semantico.dart';

/// Ronda 4 (Fase E) del paquete 2026-11-27-ui-libreta: E-13, E-14, E-15, E-16 y E-19 del cierre
/// §9.6. Solo presentación (UI-13): las pruebas sobrescriben providers solo para fabricar el
/// escenario. E-20 está en `libreta_r2_test.dart` (E-9), E-17 en `lecturas_tasa_test.dart` y E-22 en
/// `inventario_interacciones_test.dart`.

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
  await tester.tap(find.byKey(const ValueKey('login-continuar')));
  await tester.pumpAndSettle();
  for (final d in FakeApi.pinDemo.split('')) {
    await tester.tap(find.byKey(ValueKey('pin-$d')));
  }
  await tester.pump();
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

Future<void> _atras(WidgetTester tester) async {
  await tester.tap(find.byTooltip('Atrás').last);
  await tester.pumpAndSettle();
}

final _bloqueEspejo = find.byWidgetPredicate((w) => w.runtimeType.toString() == '_BloqueEspejo');

/// `InkWell` con `onTap` dentro de [bloque].
int _gestos(Finder bloque) => find
    .descendant(of: bloque, matching: find.byWidgetPredicate((w) => w is InkResponse && w.onTap != null))
    .evaluate()
    .length;

bool _dentro(BuildContext? ctx, Finder bloque) {
  if (ctx == null) return false;
  final raiz = bloque.evaluate().single;
  var dentro = false;
  (ctx as Element).visitAncestorElements((a) {
    if (a == raiz) dentro = true;
    return !dentro;
  });
  return dentro;
}

List<Aporte> _aportes(int n) => [
      for (var i = 0; i < n; i++)
        Aporte(
          idAporte: 8000 + i,
          fechaHora: DateTime(2026, 11, 26 - i, 9),
          tipo: 'aporte',
          origen: 'cuota_del_dia',
          montoUsdCts: 240,
          montoBsCts: 119696,
        ),
    ];

void main() {
  setUpAll(() async {
    await initializeDateFormatting('es');
    // Métrica real de Proxima Nova (como `libreta_r2_test.dart`): el alto de la Ruta cumplida (E-19) depende
    // de ella; con Ahem la fila ya mide 48 dp y la prueba no distinguiría.
    await cargarFuentesReales();
  });

  group('E-13 · todo el resumen de la Racha abre la Racha (como b36bd99:262-292)', () {
    testWidgets('días, multiplicador y colchones abren la Racha una vez; la franja no navega', (tester) async {
      _pantallaAlta(tester);
      final fake = FakeApi(latencia: Duration.zero);
      await _entrar(tester, fake);
      await _irA(tester, 'Cofre');
      final r = await fake.racha();
      final racha = find.byType(RachaScreen, skipOffstage: false);
      final resumen = find.byType(RachaResumen);
      expect(_gestos(resumen), 1, reason: 'un solo gesto en todo el resumen');
      final partes = {
        'días': find.descendant(of: resumen, matching: find.textContaining('días de racha')),
        'multiplicador': find.descendant(of: resumen, matching: find.text(Dinero.multiplicador(r.multiplicadorX100))),
        'colchones': find.descendant(of: resumen, matching: find.textContaining(RegExp('colch(ón libre|ones libres)'))),
      };
      for (final MapEntry(key: parte, value: f) in partes.entries) {
        expect(f, findsOneWidget, reason: parte);
        await tester.tap(f);
        await tester.pumpAndSettle();
        expect(racha, findsOneWidget, reason: '$parte abre la Racha exactamente una vez');
        await _atras(tester);
        expect(racha, findsNothing, reason: '$parte empujó una sola ruta');
      }
      final franja = find.byType(FranjaDias);
      final caja = tester.getRect(franja);
      for (final x in [0.05, 0.5, 0.95]) {
        await tester.tapAt(Offset(caja.left + caja.width * x, caja.center.dy));
        await tester.pumpAndSettle();
        expect(racha, findsNothing, reason: 'la franja de días no abre la Racha (como la base)');
      }
    });
  });

  group('E-14 · sin «Ver los N asientos»: el Detalle se abre como en la base (la meta)', () {
    for (final n in [5, 6]) {
      testWidgets('con $n aportes', (tester) async {
        _pantallaAlta(tester);
        await _entrar(tester, FakeApi(latencia: Duration.zero),
            overrides: [aportesProvider.overrideWith((ref, id) async => _aportes(n))]);
        await _irA(tester, 'Cofre');
        final bloque = find.byKey(const ValueKey('asientos-cofre'));
        expect(bloque, findsOneWidget);
        expect(find.textContaining('Ver los'), findsNothing);
        expect(find.text('Los 5 más recientes de 6 asientos'), n == 6 ? findsOneWidget : findsNothing);
        expect(find.descendant(of: bloque, matching: find.byWidgetPredicate((w) => w is ButtonStyleButton)), findsNothing);
        expect(_gestos(bloque), 0, reason: 'el bloque de asientos no tiene ninguna acción');
        await tester.tap(find.descendant(of: find.byType(MetaCard).first, matching: find.text('Viaje en marzo')));
        await tester.pumpAndSettle();
        expect(find.byType(MetaDetalleScreen), findsOneWidget, reason: 'la meta abre el Detalle (acceso de b36bd99)');
      });
    }

    testWidgets('con los asientos en error: «Reintentar» (UI-12) vuelve a pedir el GET y la meta abre el Detalle',
        (tester) async {
      _pantallaAlta(tester);
      var lecturas = 0;
      await _entrar(tester, FakeApi(latencia: Duration.zero), overrides: [
        aportesProvider.overrideWith((ref, id) async {
          lecturas++;
          throw Exception('sin asientos');
        }),
      ]);
      await _irA(tester, 'Cofre');
      final bloque = find.byKey(const ValueKey('asientos-cofre'));
      expect(find.descendant(of: bloque, matching: find.text('No pudimos cargar los asientos')), findsOneWidget);
      final antes = lecturas;
      await tester.tap(find.descendant(of: bloque, matching: find.text('Reintentar')));
      await tester.pumpAndSettle();
      expect(lecturas, antes + 1, reason: '«Reintentar» repite la lectura de UI-12');
      expect(_gestos(bloque), 1, reason: 'la única acción del bloque es «Reintentar»');
      await tester.tap(find.descendant(of: find.byType(MetaCard).first, matching: find.text('Viaje en marzo')));
      await tester.pumpAndSettle();
      expect(find.byType(MetaDetalleScreen), findsOneWidget);
    });
  });

  group('E-15 · el Espejo tiene una sola acción y una sola parada de foco (como b36bd99:211-232)', () {
    testWidgets('un gesto, un nodo semántico tocable, un Tab y Enter abre el Espejo una vez', (tester) async {
      _pantallaAlta(tester);
      final semantica = tester.ensureSemantics();
      final fake = FakeApi(latencia: Duration.zero);
      await _entrar(tester, fake);
      await _irA(tester, 'Cofre');
      final e = await fake.espejoImpacto();
      // (1) Un solo InkWell con onTap en el bloque; el encabezado conserva el chevron.
      expect(_gestos(_bloqueEspejo), 1);
      expect(find.descendant(of: _bloqueEspejo, matching: find.byIcon(Icons.chevron_right_rounded)), findsOneWidget);
      // (2) Un solo nodo semántico tocable con los textos del bloque.
      final nodos = nodosTocablesCon(tester, ['Espejo de Impacto', Dinero.bs(e.perdidaEvitadaBsCts), e.frase]);
      expect(nodos, hasLength(1), reason: 'el lector anuncia un solo botón para el Espejo');
      expect(nodos.single.getSemanticsData().label, startsWith('Espejo de Impacto'));
      expect(nodos.single.getSemanticsData().hasAction(SemanticsAction.tap), isTrue);

      // (3) Teclado: se parte del control enfocable anterior al Espejo.
      Focus.of(tester.element(find.descendant(of: _bloqueEspejo, matching: find.text(e.frase)))).requestFocus();
      await tester.pump();
      expect(_dentro(FocusManager.instance.primaryFocus?.context, _bloqueEspejo), isTrue);
      await tester.sendKeyDownEvent(LogicalKeyboardKey.shiftLeft);
      await tester.sendKeyEvent(LogicalKeyboardKey.tab);
      await tester.sendKeyUpEvent(LogicalKeyboardKey.shiftLeft);
      await tester.pump();
      final anterior = FocusManager.instance.primaryFocus!;
      expect(_dentro(anterior.context, _bloqueEspejo), isFalse, reason: 'el foco anterior está fuera del Espejo');
      await tester.sendKeyEvent(LogicalKeyboardKey.tab);
      await tester.pump();
      expect(_dentro(FocusManager.instance.primaryFocus?.context, _bloqueEspejo), isTrue, reason: 'un Tab entra al Espejo');
      final enEspejo = FocusManager.instance.primaryFocus!;
      await tester.sendKeyEvent(LogicalKeyboardKey.tab);
      await tester.pump();
      expect(_dentro(FocusManager.instance.primaryFocus?.context, _bloqueEspejo), isFalse,
          reason: 'el siguiente Tab sale del Espejo: una sola parada de foco');
      enEspejo.requestFocus();
      await tester.pump();
      await tester.sendKeyEvent(LogicalKeyboardKey.enter);
      await tester.pumpAndSettle();
      expect(find.byType(EspejoScreen, skipOffstage: false), findsOneWidget, reason: 'Enter abre el Espejo una vez');
      semantica.dispose();
    });
  });

  group('E-16 · el «≈ Bs» del retiro lleva su tasa y su fecha', () {
    final tasa26 = Tasa(fecha: DateTime(2026, 11, 26), valorBsX10000: 4987321);

    Future<int> abrirYRetirar(WidgetTester tester, FakeApi fake) async {
      await _irA(tester, 'Cofre');
      await tester.tap(find.descendant(of: find.byType(MetaCard).first, matching: find.text('Viaje en marzo')));
      await tester.pumpAndSettle();
      final meta = (await fake.metas()).firstWhere((m) => m.nombre == 'Viaje en marzo');
      expect(meta.acumuladoUsdCts, greaterThanOrEqualTo(1000));
      await tester.ensureVisible(find.widgetWithText(OutlinedButton, 'Retirar'));
      await tester.tap(find.widgetWithText(OutlinedButton, 'Retirar'));
      await tester.pumpAndSettle();
      await tester.enterText(find.byType(TextFormField), '10,00');
      await tester.pump();
      await tester.tap(find.widgetWithText(FilledButton, 'Continuar'));
      await tester.pumpAndSettle();
      return meta.acumuladoUsdCts;
    }

    // `TextoEnfasis` muestra «…» en cursiva y sin comillas: el texto visible no las lleva.
    Future<void> confirmarPin(WidgetTester tester) async {
      await tester.enterText(find.byKey(const ValueKey('stepup-pin')), FakeApi.pinDemo);
      await tester.tap(find.byKey(const ValueKey('stepup-confirmar')));
      await tester.pumpAndSettle();
    }

    testWidgets('con tasa del 26 nov: la hoja PIN y el mensaje rotulan la tasa; el retiro es de \$10,00', (tester) async {
      _pantallaAlta(tester);
      final fake = FakeApi(latencia: Duration.zero);
      await _entrar(tester, fake, overrides: [tasaHoyProvider.overrideWith((ref) async => tasa26)]);
      final antes = await abrirYRetirar(tester, fake);
      final eq = Equivalencia.bsDeUsd(1000, tasa26.valorBsX10000)!;
      expect(eq, startsWith('≈ Bs'));
      expect(find.text('Retirar \$10,00 ($eq a tasa BCV 26 nov) de Viaje en marzo.'), findsOneWidget);
      await confirmarPin(tester);
      expect(find.textContaining('Retiraste \$10,00 ($eq a tasa BCV 26 nov)'), findsOneWidget);
      final despues = (await fake.metas()).firstWhere((m) => m.nombre == 'Viaje en marzo').acumuladoUsdCts;
      expect(antes - despues, 1000, reason: 'el repositorio recibe montoUsdCts: 1000');
    });

    testWidgets('sin tasa: el texto es el de la base (solo USD) y el retiro es el mismo', (tester) async {
      _pantallaAlta(tester);
      final fake = FakeApi(latencia: Duration.zero);
      await _entrar(tester, fake, overrides: [tasaHoyProvider.overrideWith((ref) async => throw Exception('sin tasa'))]);
      final antes = await abrirYRetirar(tester, fake);
      expect(find.text('Retirar \$10,00 de Viaje en marzo.'), findsOneWidget);
      expect(find.descendant(of: find.byType(BottomSheet), matching: find.textContaining('≈')), findsNothing);
      await confirmarPin(tester);
      expect(find.textContaining(RegExp(r'Retiraste \$10,00( de tu cofre\.|\. Tu sello)')), findsOneWidget);
      final despues = (await fake.metas()).firstWhere((m) => m.nombre == 'Viaje en marzo').acumuladoUsdCts;
      expect(antes - despues, 1000);
    });
  });

  testWidgets('E-19 · la Ruta cumplida de Inicio tiene un blanco de 48 dp y abre la meta', (tester) async {
    _pantallaAlta(tester);
    final fake = FakeApi(latencia: Duration.zero);
    await _entrar(tester, fake, overrides: [
      rutasDelDiaProvider.overrideWith((ref) async => [
            for (final r in await fake.rutasDelDia())
              RutaDelDia(
                idMeta: r.idMeta,
                nombreMeta: r.nombreMeta,
                fecha: r.fecha,
                montoSugeridoUsdCts: r.montoSugeridoUsdCts,
                montoSugeridoBsCts: r.montoSugeridoBsCts,
                tasaValorBsX10000: r.tasaValorBsX10000,
                aportadoHoyUsdCts: r.montoSugeridoUsdCts,
                estatus: 'cumplida',
                periodosRestantes: r.periodosRestantes,
                mensaje: r.mensaje,
              ),
          ]),
    ]);
    final texto = find.text('¡Cumpliste tu Ruta de hoy!');
    final gesto = find.ancestor(of: texto, matching: find.byType(InkWell)).first;
    expect(tester.getSize(gesto).height, greaterThanOrEqualTo(48));
    final detalle = find.byWidgetPredicate((w) => w is MetaDetalleScreen, skipOffstage: false);
    for (final tocar in <String, Future<void> Function()>{
      'texto': () => tester.tap(texto),
      'a 4 dp del borde superior': () => tester.tapAt(tester.getTopLeft(gesto) + const Offset(180, 4)),
    }.entries) {
      await tocar.value();
      await tester.pumpAndSettle();
      expect(detalle, findsOneWidget, reason: '${tocar.key} abre la meta');
      // Volver a tocar «Cofre» estando en su rama la devuelve a /cofre (shell.dart, initialLocation).
      await _irA(tester, 'Cofre');
      await _irA(tester, 'Inicio');
      expect(detalle, findsNothing);
    }
  });
}
