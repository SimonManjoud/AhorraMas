import 'dart:math' as math;

import 'package:ahorra_mas_app/core/api/api_exception.dart';
import 'package:ahorra_mas_app/core/theme/app_theme.dart';
import 'package:ahorra_mas_app/core/widgets/comunes.dart';
import 'package:ahorra_mas_app/core/widgets/libreta.dart';
import 'package:ahorra_mas_app/fake/fake_api.dart';
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:intl/date_symbol_data_local.dart';

import 'helpers.dart';

/// R3 del ciclo 2026-11-27-ui: estados de carga/vacío/error, láminas en el Cofre y color.

Finder _conLiveRegion(Finder de) => find.ancestor(
      of: de,
      matching: find.byWidgetPredicate((w) => w is Semantics && w.properties.liveRegion == true),
    );

/// Luminancia relativa WCAG 2.x de un color opaco.
double _luminancia(Color c) {
  double canal(double v) => v <= 0.03928 ? v / 12.92 : math.pow((v + 0.055) / 1.055, 2.4).toDouble();
  return 0.2126 * canal(c.r) + 0.7152 * canal(c.g) + 0.0722 * canal(c.b);
}

double _contraste(Color a, Color b) {
  final la = _luminancia(a);
  final lb = _luminancia(b);
  return (math.max(la, lb) + 0.05) / (math.min(la, lb) + 0.05);
}

Future<void> _entrar(WidgetTester tester, FakeApi fake, {bool asentar = true}) async {
  await tester.pumpWidget(appDePrueba(fake: fake));
  await tester.pumpAndSettle();
  await tester.enterText(find.byKey(const ValueKey('login-cedula')), '${FakeApi.cedulaDemo}');
  await tester.tap(find.byKey(const ValueKey('login-continuar')));
  await tester.pumpAndSettle();
  for (final d in FakeApi.pinDemo.split('')) {
    await tester.tap(find.byKey(ValueKey('pin-$d')));
  }
  await tester.pump();
  await tester.ensureVisible(find.byKey(const ValueKey('login-entrar')));
  await tester.tap(find.byKey(const ValueKey('login-entrar')));
  if (asentar) await tester.pumpAndSettle();
}

void main() {
  setUpAll(() => initializeDateFormatting('es'));

  group('VistaAsync', () {
    testWidgets('en error: título, mensaje, "Reintentar" y anuncio al lector de pantalla', (tester) async {
      var reintentos = 0;
      await tester.pumpWidget(conTema(VistaAsync<int>(
        valor: AsyncValue<int>.error(const ApiException.red('Sin conexión con Ahorra+.'), StackTrace.empty),
        datos: (_) => const SizedBox.shrink(),
        alReintentar: () => reintentos++,
      )));

      expect(find.text('No pudimos cargar esto'), findsOneWidget);
      expect(find.text('Sin conexión con Ahorra+.'), findsOneWidget);
      expect(_conLiveRegion(find.text('No pudimos cargar esto')), findsWidgets);
      await tester.tap(find.text('Reintentar'));
      expect(reintentos, 1);
    });

    testWidgets('cargando: lámina esqueleto estática, sin indicador giratorio', (tester) async {
      await tester.pumpWidget(conTema(VistaAsync<int>(
        valor: const AsyncValue<int>.loading(),
        datos: (_) => const SizedBox.shrink(),
      )));
      expect(find.byType(LaminaEsqueleto), findsOneWidget);
      expect(find.byType(CircularProgressIndicator), findsNothing);
      expect(find.bySemanticsLabel('Cargando…'), findsOneWidget);
      // Estática: se asienta enseguida (un indicador giratorio o un brillo nunca se asentarían).
      expect(await tester.pumpAndSettle(), lessThan(3));
    });
  });

  testWidgets('Inicio con latencia: primero el esqueleto, luego "Posición global"', (tester) async {
    usarPantallaTelefono(tester);
    await _entrar(tester, FakeApi(latencia: const Duration(milliseconds: 300)), asentar: false);
    // El ingreso tarda (latencia de la API falsa); se avanza hasta que aparece Inicio cargando.
    for (var i = 0; i < 40 && find.byType(LaminaEsqueleto).evaluate().isEmpty; i++) {
      await tester.pump(const Duration(milliseconds: 50));
    }
    expect(find.byType(LaminaEsqueleto), findsWidgets);
    expect(find.byType(CircularProgressIndicator), findsNothing);
    expect(find.text('Posición global'), findsNothing);

    await tester.pump(const Duration(seconds: 2));
    await tester.pumpAndSettle();
    expect(find.text('Posición global'), findsOneWidget);
    expect(find.byType(LaminaEsqueleto), findsNothing);
  });

  testWidgets('EstadoVacio dice qué falta y ofrece una acción', (tester) async {
    var tocado = false;
    await tester.pumpWidget(conTema(EstadoVacio(
      icono: Icons.link,
      titulo: 'Aún no vinculas bancos',
      texto: 'Autoriza a tu banco desde su propia banca en línea.',
      accion: 'Vincular un banco',
      alAccionar: () => tocado = true,
    )));
    expect(find.text('Aún no vinculas bancos'), findsOneWidget);
    await tester.tap(find.text('Vincular un banco'));
    expect(tocado, isTrue);
  });

  test('tokens de texto con contraste ≥ 4,5:1 sobre su fondo, en claro y oscuro', () {
    for (final tema in [AppTheme.claro(), AppTheme.oscuro()]) {
      final c = tema.extension<AhorraColores>()!;
      final nombre = tema.brightness.name;
      final pares = {
        'nivelPlatinum/lamina': (c.nivelPlatinum, c.superficie),
        'nivelGold/lamina': (c.nivelGold, c.superficie),
        'tintaGris/lamina': (c.tintaGris, c.superficie),
        'tintaGris/hojaHonda': (c.tintaGris, c.hojaHonda),
        'sobreTapaTenue/tapa': (c.sobreTapaTenue, c.tapa),
        // Libreta de ahorro (paquete 2026-11-27-ui-libreta, A-5): pares nuevos de texto.
        'sobreTapa/tapa (botón invertido y cifra de la tapa)': (c.sobreTapa, c.tapa),
        'tinta/hoja (texto sobre el papel)': (c.tinta, c.hoja),
        'tintaGris/hoja (subconceptos y rúbricas)': (c.tintaGris, c.hoja),
        'sello/hoja (estampa del Sello de compromiso)': (c.sello, c.hoja),
        'exito/lamina (estampa PAGADO en el talón)': (c.exito, c.superficie),
        'peligro/lamina (estampa RECHAZADO)': (c.peligro, c.superficie),
        'enProceso/lamina (estampa EN PROCESO)': (c.enProceso, c.superficie),
        'primary/hoja (cifra del Espejo)': (tema.colorScheme.primary, c.hoja),
        'tinta/hojaHonda (día colchón)': (c.tinta, c.hojaHonda),
      };
      pares.forEach((par, colores) {
        final r = _contraste(colores.$1, colores.$2);
        expect(r, greaterThanOrEqualTo(4.5), reason: '$nombre $par = ${r.toStringAsFixed(2)}:1');
      });
    }
  });

  // Ronda 2 (E-7, CL-07): el ejemplo «12.345.678» de la cédula es texto y cumple A-5 (≥ 4,5:1) sobre
  // la etiqueta del titular, en claro y en oscuro. Se compone el alfa del hint sobre la lámina.
  for (final brillo in [Brightness.light, Brightness.dark]) {
    testWidgets('ejemplo de la cédula con contraste ≥ 4,5:1 sobre la etiqueta (${brillo.name})', (tester) async {
      tester.platformDispatcher.platformBrightnessTestValue = brillo;
      addTearDown(tester.platformDispatcher.clearPlatformBrightnessTestValue);
      await tester.pumpWidget(appDePrueba(fake: FakeApi(latencia: Duration.zero)));
      await tester.pumpAndSettle();
      final campo = find.byKey(const ValueKey('login-cedula'));
      final c = AhorraColores.of(tester.element(campo));
      expect(Theme.of(tester.element(campo)).brightness, brillo);
      final hint = tester.widget<TextField>(campo).decoration!.hintStyle!.color!;
      final r = _contraste(Color.alphaBlend(hint, c.superficie), c.superficie);
      expect(r, greaterThanOrEqualTo(4.5), reason: '${brillo.name}: ${r.toStringAsFixed(2)}:1');
    });
  }

  testWidgets('Espejo y Racha en láminas, sin filetes dobles; conservan frase, aviso y colchón', (tester) async {
    tester.view.physicalSize = const Size(1080, 6000);
    tester.view.devicePixelRatio = 3.0;
    addTearDown(tester.view.reset);
    await _entrar(tester, FakeApi(latencia: Duration.zero));
    await tester.tap(find.descendant(of: find.byType(NavigationBar), matching: find.text('Cofre')));
    await tester.pumpAndSettle();

    await tester.tap(find.text('Espejo de Impacto'));
    await tester.pumpAndSettle();
    expect(find.byKey(const ValueKey('espejo-frase')), findsOneWidget);
    expect(find.ancestor(of: find.byKey(const ValueKey('espejo-frase')), matching: find.byType(Lamina)), findsOneWidget);
    expect(find.textContaining('Simulación informativa, no asesoría'), findsOneWidget);
    expect(find.byWidgetPredicate((w) => w is Filete && w.doble), findsNothing);
    await tester.tap(find.byTooltip('Atrás').last);
    await tester.pumpAndSettle();

    await tester.tap(find.textContaining('días de racha'));
    await tester.pumpAndSettle();
    expect(find.text('Tu racha'), findsOneWidget);
    expect(find.textContaining('Qué es un día colchón'), findsOneWidget);
    expect(find.ancestor(of: find.textContaining('Qué es un día colchón'), matching: find.byType(Lamina)),
        findsOneWidget);
    expect(find.byWidgetPredicate((w) => w is Filete && w.doble), findsNothing);
    expect(tester.takeException(), isNull);
  });

  testWidgets('Asistente: segmentos de la distribución con colores distintos (paleta de gráficos)', (tester) async {
    tester.view.physicalSize = const Size(1080, 6000);
    tester.view.devicePixelRatio = 3.0;
    addTearDown(tester.view.reset);
    await _entrar(tester, FakeApi(latencia: Duration.zero));
    await tester.tap(find.descendant(of: find.byType(NavigationBar), matching: find.text('Más')));
    await tester.pumpAndSettle();
    // Sin llamas para la racha.
    expect(find.byIcon(Icons.local_fire_department_outlined), findsNothing);
    await tester.tap(find.text('Asistente IA'));
    await tester.pumpAndSettle();
    await tester.tap(find.text('Ver mi recomendación'));
    await tester.pumpAndSettle();

    final segmentos = find.byWidgetPredicate(
        (w) => w is Container && w.key is ValueKey<String> && (w.key! as ValueKey<String>).value.startsWith('distribucion-'));
    final colores = tester.widgetList<Container>(segmentos).map((c) => c.color).toList();
    expect(colores.length, greaterThanOrEqualTo(2));
    expect(colores.toSet().length, colores.length, reason: 'dos segmentos no pueden compartir color');
  });

  testWidgets('Vínculos: el estado del consentimiento se lee en palabras ("Activo")', (tester) async {
    usarPantallaTelefono(tester);
    await _entrar(tester, FakeApi(latencia: Duration.zero));
    await tester.tap(find.text('Gestionar vínculos'));
    await tester.pumpAndSettle();
    expect(find.text('Vínculos con bancos'), findsOneWidget);
    expect(find.text('Activo'), findsWidgets);
    expect(find.text('activo'), findsNothing);
  });
}
