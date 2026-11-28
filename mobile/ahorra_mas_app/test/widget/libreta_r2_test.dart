import 'package:ahorra_mas_app/app/app.dart';
import 'package:ahorra_mas_app/core/config/app_config.dart';
import 'package:ahorra_mas_app/core/di/providers.dart';
import 'package:ahorra_mas_app/core/money/dinero.dart';
import 'package:ahorra_mas_app/core/storage/almacen_seguro.dart';
import 'package:ahorra_mas_app/core/theme/app_theme.dart';
import 'package:ahorra_mas_app/core/widgets/comunes.dart';
import 'package:ahorra_mas_app/core/widgets/libreta.dart';
import 'package:ahorra_mas_app/fake/fake_api.dart';
import 'package:ahorra_mas_app/features/cofre/domain/cofre_models.dart';
import 'package:ahorra_mas_app/features/cofre/presentation/cofre_providers.dart';
import 'package:ahorra_mas_app/features/cofre/presentation/widgets/boton_apartar.dart';
import 'package:ahorra_mas_app/features/cofre/presentation/widgets/cofre_widgets.dart';
import 'package:ahorra_mas_app/features/consolidacion/domain/consolidacion_models.dart';
import 'package:ahorra_mas_app/features/consolidacion/presentation/consolidacion_providers.dart';
import 'package:ahorra_mas_app/features/pagos/domain/pagos_models.dart';
import 'package:ahorra_mas_app/features/pagos/presentation/resultado_pago.dart';
import 'package:flutter/cupertino.dart' show CupertinoPageTransitionsBuilder;
import 'package:flutter/material.dart';
import 'package:flutter/rendering.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:intl/date_symbol_data_local.dart';

import '../capturas/arnes_capturas.dart';
import 'helpers.dart';

/// Ronda 2 (Fase E) del paquete 2026-11-27-ui-libreta: E-1, E-2, E-3, E-4, E-6, E-8, E-9, E-10 y
/// E-11 del cierre del Líder. Solo presentación (UI-13): ningún flujo, ruta ni dato cambia.
///
/// Se cargan las fuentes reales de la app (las mismas del arnés de capturas): los criterios de
/// «una sola línea» y de «sin desborde a 1,3×» dependen de la métrica real de Proxima Nova, no de Ahem.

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

void _texto(WidgetTester tester, double escala) {
  tester.platformDispatcher.textScaleFactorTestValue = escala;
  addTearDown(tester.platformDispatcher.clearTextScaleFactorTestValue);
}

/// Líneas que ocupa un texto: filas distintas de las cajas de su selección completa.
int _lineas(WidgetTester tester, Finder texto) {
  final p = tester.renderObject<RenderParagraph>(texto);
  final largo = p.text.toPlainText().length;
  final cajas = p.getBoxesForSelection(TextSelection(baseOffset: 0, extentOffset: largo));
  return cajas.map((c) => c.top.round()).toSet().length;
}

EspejoImpacto _espejo({TasaFechada? tasaFin}) => EspejoImpacto(
      anio: 2026,
      mes: 11,
      provisional: true,
      saldoCofresUsdCts: 19640,
      perdidaEvitadaBsCts: 248769,
      perdidaEvitadaUsdCts: 499,
      tasaInicio: TasaFechada(fecha: DateTime(2026, 11, 1), valorBsX10000: 4753900),
      tasaFin: tasaFin,
      devaluacionPb: 491,
      inflacionMensualPb: null,
      totalBsCts: 21591128,
      totalUsdCts: 43292,
      frase: 'Tu cofre de \$196,40 te protegió de perder Bs 2.487,69 este mes.',
      disclaimer: 'Simulación informativa, no constituye asesoría financiera.',
    );

/// Tasa de la vista (27 nov) distinta de la tasa fijada para la cuota (490,00 del lunes 24 nov).
final _tasaVista = Tasa(fecha: DateTime(2026, 11, 27), valorBsX10000: 4987321);

List _rutaConOtraTasa(FakeApi fake) => [
      tasaHoyProvider.overrideWith((ref) async => _tasaVista),
      rutasDelDiaProvider.overrideWith((ref) async {
        final rutas = await fake.rutasDelDia();
        return [
          for (final r in rutas)
            RutaDelDia(
              idMeta: r.idMeta,
              nombreMeta: r.nombreMeta,
              fecha: DateTime(2026, 11, 24),
              montoSugeridoUsdCts: r.montoSugeridoUsdCts,
              montoSugeridoBsCts: Dinero.usdABs(r.montoSugeridoUsdCts, 4900000),
              tasaValorBsX10000: 4900000,
              aportadoHoyUsdCts: r.aportadoHoyUsdCts,
              estatus: r.estatus,
              periodosRestantes: r.periodosRestantes,
              mensaje: r.mensaje,
            ),
        ];
      }),
    ];

void main() {
  setUpAll(() async {
    await initializeDateFormatting('es');
    await cargarFuentesReales();
  });

  group('E-1 · transiciones del sistema en Android, iOS y macOS', () {
    test('builders por plataforma, en claro y en oscuro', () {
      for (final tema in [AppTheme.claro(), AppTheme.oscuro()]) {
        final b = tema.pageTransitionsTheme.builders;
        expect(b[TargetPlatform.iOS], isA<CupertinoPageTransitionsBuilder>());
        expect(b[TargetPlatform.macOS], isA<CupertinoPageTransitionsBuilder>());
        expect(b[TargetPlatform.android], isA<PredictiveBackPageTransitionsBuilder>());
        expect(b[TargetPlatform.windows], isA<PasarPagina>());
        expect(b[TargetPlatform.linux], isA<PasarPagina>());
        expect(b[TargetPlatform.fuchsia], isA<PasarPagina>());
      }
    });

    for (final reducir in [false, true]) {
      testWidgets('iOS: el gesto desde el borde vuelve y un arrastre corto se cancela'
          '${reducir ? ' (movimiento reducido)' : ''}', (tester) async {
        usarPantallaTelefono(tester);
        if (reducir) {
          tester.platformDispatcher.accessibilityFeaturesTestValue = const FakeAccessibilityFeatures(disableAnimations: true);
          addTearDown(tester.platformDispatcher.clearAccessibilityFeaturesTestValue);
        }
        final nav = GlobalKey<NavigatorState>();
        await tester.pumpWidget(MaterialApp(
          navigatorKey: nav,
          theme: AppTheme.claro(),
          home: const Scaffold(body: Center(child: Text('primera'))),
        ));
        expect(MediaQuery.of(tester.element(find.text('primera'))).disableAnimations, reducir);
        nav.currentState!.push(MaterialPageRoute<void>(builder: (_) => const Scaffold(body: Center(child: Text('segunda')))));
        await tester.pumpAndSettle();
        expect(find.text('segunda'), findsOneWidget);
        expect(find.text('primera'), findsNothing);

        // Arrastre corto (30 px): el gesto se cancela y la página se queda.
        await tester.dragFrom(const Offset(5, 300), const Offset(30, 0));
        await tester.pumpAndSettle();
        expect(find.text('segunda'), findsOneWidget);
        expect(nav.currentState!.canPop(), isTrue);

        // Arrastre largo desde el borde: vuelve a la primera.
        await tester.dragFrom(const Offset(5, 300), const Offset(400, 0));
        await tester.pumpAndSettle();
        expect(find.text('primera'), findsOneWidget);
        expect(find.text('segunda'), findsNothing);
        expect(nav.currentState!.canPop(), isFalse);
      }, variant: TargetPlatformVariant.only(TargetPlatform.iOS));
    }
  });

  group('E-2 · áreas tocables iguales a la base', () {
    testWidgets('Cofre: título, cifra, frase y aviso del Espejo abren el detalle exactamente una vez', (tester) async {
      _pantallaAlta(tester);
      final fake = FakeApi(latencia: Duration.zero);
      await _entrar(tester, fake);
      await _irA(tester, 'Cofre');
      final e = await fake.espejoImpacto();
      final partes = {
        'título': find.text('Espejo de Impacto'),
        'cifra': find.text(Dinero.bs(e.perdidaEvitadaBsCts)),
        'frase': find.text(e.frase),
        'aviso': find.text(AvisoSimulacion.textoBase),
      };
      for (final MapEntry(key: parte, value: f) in partes.entries) {
        expect(f, findsOneWidget, reason: parte);
        await tester.tap(f);
        await tester.pumpAndSettle();
        expect(find.byKey(const ValueKey('espejo-frase')), findsOneWidget, reason: '$parte abre el Espejo');
        // Una sola ruta nueva: un solo «Atrás» devuelve al Cofre.
        await tester.tap(find.byTooltip('Atrás').last);
        await tester.pumpAndSettle();
        expect(find.byKey(const ValueKey('espejo-frase')), findsNothing, reason: '$parte empujó una sola ruta');
        expect(find.text('Hoy toca apartar'), findsOneWidget, reason: parte);
      }
    });

    testWidgets('Inicio: texto, cifra y aire de la Ruta de hoy abren la meta; botón e «y N más» hacen lo suyo',
        (tester) async {
      _pantallaAlta(tester);
      final fake = FakeApi(latencia: Duration.zero);
      await _entrar(tester, fake);
      final rutas = await fake.rutasDelDia();
      final pendientes = rutas.where((r) => !r.cumplida).toList();
      final ruta = pendientes.first;
      final detalle = find.widgetWithText(AppBar, ruta.nombreMeta);

      Future<void> tocarYVolver(String parte, Future<void> Function() tocar) async {
        await tocar();
        await tester.pumpAndSettle();
        expect(detalle, findsOneWidget, reason: '$parte abre el detalle de la meta');
        await _irA(tester, 'Inicio');
        expect(find.textContaining('Ruta de hoy - '), findsOneWidget);
      }

      await tocarYVolver('texto', () => tester.tap(find.textContaining('Ruta de hoy - ')));
      await tocarYVolver('cifra', () => tester.tap(find.text(Dinero.usd(ruta.faltanteHoyUsdCts))));
      await tocarYVolver('aire entre la guía y el botón', () {
        final abajoTexto = tester.getBottomLeft(find.textContaining('hoy toca')).dy;
        final arribaBoton = tester.getTopLeft(find.byType(BotonApartarCuota)).dy;
        expect(arribaBoton - abajoTexto, greaterThan(4));
        return tester.tapAt(Offset(180, (abajoTexto + arribaBoton) / 2));
      });

      // «y N más» va al Cofre (no al detalle).
      if (pendientes.length > 1) {
        await tester.tap(find.text('y ${pendientes.length - 1} más en tu Cofre'));
        await tester.pumpAndSettle();
        expect(find.text('Hoy toca apartar'), findsOneWidget);
        expect(detalle, findsNothing);
        await _irA(tester, 'Inicio');
      }

      // El botón ejecuta su propia acción (aparta la cuota) y no navega.
      await tester.tap(find.byType(BotonApartarCuota));
      await tester.pumpAndSettle();
      expect(find.textContaining('¡Apartaste'), findsOneWidget);
      expect(detalle, findsNothing);
      expect(find.byType(NavigationBar), findsOneWidget);
    });
  });

  group('E-3 y E-4 · cada «≈» del Cofre con su propia tasa y fecha', () {
    for (final escala in [1.0, 1.3]) {
      testWidgets('meta destacada rotulada con la tasa de la vista; la Ruta con la tasa fijada (${escala}x)',
          (tester) async {
        usarPantallaTelefono(tester);
        _texto(tester, escala);
        final fake = FakeApi(latencia: Duration.zero);
        await _entrar(tester, fake, overrides: _rutaConOtraTasa(fake));
        await _irA(tester, 'Cofre');
        expect(tester.takeException(), isNull);

        final card = find.byType(MetaCard).first;
        final meta = tester.widget<MetaCard>(card).meta;
        final bsEnCard = find.descendant(of: card, matching: find.textContaining('≈ Bs'));
        expect(bsEnCard, findsWidgets);
        for (final el in bsEnCard.evaluate()) {
          final texto = (el.widget as Text).data!;
          if (texto.contains('a tasa BCV 27 nov')) continue;
          // La línea «≈ Bs … de ≈ Bs …» se cierra con su rótulo en la misma fila.
          expect(el.widget.key, ValueKey('meta-bs-${meta.idMeta}'), reason: texto);
          final rotulo = find.byKey(ValueKey('meta-bs-tasa-${meta.idMeta}'));
          expect(tester.widget<Text>(rotulo).data, 'a tasa BCV 27 nov');
          expect(rotulo.hitTestable(), findsOneWidget);
          final filaBs = tester.getRect(find.byKey(ValueKey('meta-bs-${meta.idMeta}')));
          final filaRotulo = tester.getRect(rotulo);
          expect(filaRotulo.top, lessThan(filaBs.bottom), reason: 'misma fila');
          expect(filaRotulo.bottom, greaterThan(filaBs.top), reason: 'misma fila');
        }
        // La tasa de la cuota (490,00) nunca rotula una cifra de la meta.
        expect(find.descendant(of: card, matching: find.textContaining('490,00')), findsNothing);

        // E-4: la Ruta nombra su tasa por su origen y la fecha es la del periodo.
        expect(find.textContaining('fijada para la cuota (490,00 Bs/USD)'), findsOneWidget);
        expect(find.textContaining('Cuota del 24 nov'), findsOneWidget);
        expect(find.textContaining('Bs/USD (24 nov)'), findsNothing);
        expect(find.textContaining('Bs/USD (27 nov)'), findsNothing);
        expect(tester.takeException(), isNull);
      });
    }
  });

  group('E-6 · el «≈ \$» del Espejo en el Cofre lleva su tasa de cierre', () {
    for (final (nombre, tasaFin, rotulo) in [
      ('con fecha de cierre', TasaFechada(fecha: DateTime(2026, 11, 26), valorBsX10000: 4985000), 'a tasa BCV 26 nov'),
      ('sin tasa de cierre', null, 'a tasa BCV de cierre del mes'),
    ]) {
      for (final escala in [1.0, 1.3]) {
        testWidgets('$nombre (${escala}x)', (tester) async {
          usarPantallaTelefono(tester);
          _texto(tester, escala);
          final fake = FakeApi(latencia: Duration.zero);
          await _entrar(tester, fake, overrides: [
            tasaHoyProvider.overrideWith((ref) async => _tasaVista),
            espejoProvider.overrideWith((ref, m) async => _espejo(tasaFin: tasaFin)),
          ]);
          await _irA(tester, 'Cofre');
          final usd = find.text('≈ \$4,99 $rotulo');
          await tester.ensureVisible(usd);
          await tester.pumpAndSettle();
          expect(usd, findsOneWidget);
          expect(find.textContaining('≈ \$4,99 a tasa BCV vigente'), findsNothing);
          if (tasaFin != null) expect(find.textContaining('≈ \$4,99 a tasa BCV 27 nov'), findsNothing);
          expect(tester.takeException(), isNull);
        });
      }
    }
  });

  group('E-8 · el ingreso respeta la barra de navegación del sistema', () {
    void barraInferior(WidgetTester tester) {
      usarPantallaTelefono(tester);
      tester.view.padding = const FakeViewPadding(bottom: 144); // 48 dp a 3×
      tester.view.viewPadding = const FakeViewPadding(bottom: 144);
      addTearDown(tester.view.resetPadding);
      addTearDown(tester.view.resetViewPadding);
    }

    testWidgets('paso 1: «Continuar» y el pie quedan sobre los 48 dp inferiores', (tester) async {
      barraInferior(tester);
      await tester.pumpWidget(_app(FakeApi(latencia: Duration.zero)));
      await tester.pumpAndSettle();
      await tester.drag(find.byType(Scrollable).first, const Offset(0, -3000));
      await tester.pumpAndSettle();
      expect(tester.getRect(find.byKey(const ValueKey('login-continuar'))).bottom, lessThanOrEqualTo(800 - 48));
      expect(tester.getRect(find.textContaining('Demo: V-12.345.678')).bottom, lessThanOrEqualTo(800 - 48));
    });

    testWidgets('paso 2: «Entrar» queda sobre los 48 dp inferiores', (tester) async {
      barraInferior(tester);
      await tester.pumpWidget(_app(FakeApi(latencia: Duration.zero)));
      await tester.pumpAndSettle();
      await tester.enterText(find.byKey(const ValueKey('login-cedula')), '${FakeApi.cedulaDemo}');
      await tester.ensureVisible(find.byKey(const ValueKey('login-continuar')));
      await tester.tap(find.byKey(const ValueKey('login-continuar')));
      await tester.pumpAndSettle();
      await tester.drag(find.byKey(const ValueKey('paso-pin')), const Offset(0, -3000));
      await tester.pumpAndSettle();
      expect(tester.getRect(find.byKey(const ValueKey('login-entrar'))).bottom, lessThanOrEqualTo(800 - 48));
    });
  });

  testWidgets('E-9 · el selector V/E es una píldora y conserva su selección', (tester) async {
    usarPantallaTelefono(tester);
    final semantica = tester.ensureSemantics();
    await tester.pumpWidget(_app(FakeApi(latencia: Duration.zero)));
    await tester.pumpAndSettle();

    final segmento = find.ancestor(of: find.text('V'), matching: find.byType(AnimatedContainer)).first;
    final deco = tester.widget<AnimatedContainer>(segmento).decoration! as BoxDecoration;
    final alto = tester.getSize(segmento).height;
    expect((deco.borderRadius! as BorderRadius).topLeft.x, greaterThanOrEqualTo(alto / 2));
    final contenedor = find.ancestor(of: segmento, matching: find.byType(Container)).first;
    final decoContenedor = tester.widget<Container>(contenedor).decoration! as BoxDecoration;
    expect((decoContenedor.borderRadius! as BorderRadius).topLeft.x,
        greaterThanOrEqualTo(tester.getSize(contenedor).height / 2));
    // Ronda 4 (E-20, CL-37): cada segmento conserva el blanco de `b36bd99` (40×46) y es píldora.
    for (final n in ['V', 'E']) {
      final s = find.ancestor(of: find.text(n), matching: find.byType(AnimatedContainer)).first;
      final tam = tester.getSize(s);
      expect(tam.width, greaterThanOrEqualTo(40), reason: n);
      expect(tam.height, greaterThanOrEqualTo(46), reason: n);
      final d = tester.widget<AnimatedContainer>(s).decoration! as BoxDecoration;
      expect((d.borderRadius! as BorderRadius).topLeft.x, greaterThanOrEqualTo(tam.height / 2), reason: n);
    }

    final v = find.bySemanticsLabel(RegExp('^Venezolano'));
    final e = find.bySemanticsLabel(RegExp('^Extranjero'));
    expect(tester.getSemantics(v), isSemantics(isSelected: true, isButton: true));
    expect(tester.getSemantics(e), isSemantics(isSelected: false, isButton: true));
    await tester.tap(find.text('E'));
    await tester.pumpAndSettle();
    expect(tester.getSemantics(e), isSemantics(isSelected: true));
    expect(tester.getSemantics(v), isSemantics(isSelected: false));
    await tester.tap(find.text('V'));
    await tester.pumpAndSettle();
    expect(tester.getSemantics(v), isSemantics(isSelected: true));
    semantica.dispose();
  });

  group('E-10 · «Gestionar vínculos» en una línea', () {
    for (final escala in [1.0, 1.3]) {
      testWidgets('Inicio a 360×800 (${escala}x)', (tester) async {
        usarPantallaTelefono(tester);
        _texto(tester, escala);
        await _entrar(tester, FakeApi(latencia: Duration.zero));
        expect(tester.takeException(), isNull);
        final boton = find.text('Gestionar vínculos');
        expect(_lineas(tester, boton), 1);
        // A la derecha de la hoja (20 dp de margen).
        expect(tester.getRect(find.widgetWithText(TextButton, 'Gestionar vínculos')).right, closeTo(340, 1));
        // Ronda 3 (H2-04): el `FittedBox` no encoge el texto (escala efectiva 1,0): su caja mide lo
        // mismo que el ancho natural del párrafo. Con un tope menor, el texto se reduciría y esto falla.
        final caja = find.ancestor(of: boton, matching: find.byType(FittedBox)).first;
        final natural = tester.renderObject<RenderParagraph>(boton).size.width;
        expect(tester.getSize(caja).width / natural, closeTo(1.0, 0.001));
      });
    }
  });

  group('E-11 · el rótulo del talón no se parte', () {
    final tasa = Tasa(fecha: DateTime(2026, 11, 27), valorBsX10000: 4987321);
    for (final escala in [1.0, 1.3]) {
      for (final estado in EstadoPago.values) {
        testWidgets('${estado.name} (${escala}x)', (tester) async {
          usarPantallaTelefono(tester);
          _texto(tester, escala);
          await tester.pumpWidget(MaterialApp(
            theme: AppTheme.claro(),
            home: Scaffold(
              body: ResultadoPagoView(
                pago: Pago(
                  idPago: 40,
                  estado: estado,
                  montoCts: 100051,
                  comisionCts: 3000,
                  motivoRechazo: estado == EstadoPago.rechazado ? 'Fondos insuficientes en la cuenta de origen' : null,
                  fechaHoraCreacion: DateTime(2026, 11, 27, 10, 15),
                ),
                tasa: tasa,
              ),
            ),
          ));
          await tester.pumpAndSettle();
          expect(tester.takeException(), isNull);
          expect(_lineas(tester, find.text('Comprobante de pago TDC')), 1);
          expect(find.byType(SelloEstampado), findsOneWidget);
        });
      }
    }
  });
}
