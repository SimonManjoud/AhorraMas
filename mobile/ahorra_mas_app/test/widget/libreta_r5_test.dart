import 'dart:ui' show SemanticsAction;

import 'package:ahorra_mas_app/app/app.dart';
import 'package:ahorra_mas_app/core/config/app_config.dart';
import 'package:ahorra_mas_app/core/di/providers.dart';
import 'package:ahorra_mas_app/core/storage/almacen_seguro.dart';
import 'package:ahorra_mas_app/fake/fake_api.dart';
import 'package:ahorra_mas_app/features/cofre/presentation/meta_detalle_screen.dart';
import 'package:ahorra_mas_app/features/cofre/presentation/widgets/cofre_widgets.dart';
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:intl/date_symbol_data_local.dart';

import 'recolector_semantico.dart';

/// Ronda 5 del paquete 2026-11-27-ui-libreta: H-18 (Codex) / H4-01 (Auditor-Claude). Solo
/// semántica (UI-13): el selector «Cuenta de origen del apartado» del Detalle de meta vuelve a ser
/// un nodo propio, como en `b36bd99`, y la Ruta del día es otro nodo. H-17 está en
/// `inventario_interacciones_test.dart`.

Widget _app(FakeApi fake) => ProviderScope(
      retry: (_, _) => null,
      overrides: [
        appConfigProvider.overrideWithValue(const AppConfig(apiBaseUrl: 'http://test/api/v1', fakeApi: true)),
        fakeApiProvider.overrideWithValue(fake),
        almacenSeguroProvider.overrideWithValue(AlmacenEnMemoria()),
      ],
      child: const AhorraApp(),
    );

Future<void> _alDetalle(WidgetTester tester) async {
  tester.view.physicalSize = const Size(1080, 6000);
  tester.view.devicePixelRatio = 3.0;
  addTearDown(tester.view.reset);
  await tester.pumpWidget(_app(FakeApi(latencia: Duration.zero, ahora: DateTime(2026, 11, 27, 10))));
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
  await tester.tap(find.descendant(of: find.byType(NavigationBar), matching: find.text('Cofre')));
  await tester.pumpAndSettle();
  await tester.tap(find.descendant(of: find.byType(MetaCard).first, matching: find.text('Viaje en marzo')));
  await tester.pumpAndSettle();
  expect(find.byType(MetaDetalleScreen), findsOneWidget);
  expect(find.textContaining('Hoy toca apartar'), findsOneWidget, reason: 'la meta demo tiene su Ruta del día');
}

/// Cuántas veces se ve «Sin especificar»: 1 con el selector cerrado, más con su menú abierto.
int _sinEspecificar() => find.text('Sin especificar', skipOffstage: false).evaluate().length;

void main() {
  setUpAll(() async {
    await initializeDateFormatting('es');
  });

  group('H-18 / H4-01 · el selector de cuenta del Detalle tiene su propio nombre accesible', () {
    testWidgets('el nodo del selector empieza por su rótulo y no lleva la Ruta; la Ruta es otro nodo', (tester) async {
      final semantica = tester.ensureSemantics();
      await _alDetalle(tester);

      final selector = nodosTocablesCon(tester, ['Cuenta de origen del apartado']);
      expect(selector, hasLength(1), reason: 'un solo nodo accionable para el selector');
      final datos = selector.single.getSemanticsData();
      expect(datos.label, startsWith('Cuenta de origen del apartado'),
          reason: 'el lector lo anuncia por su rótulo, como en b36bd99 («Cuenta de origen del apartado / Sin especificar»)');
      expect(datos.label, contains('Sin especificar'));
      for (final ajeno in ['Hoy toca', 'Cuota del', 'Pendiente', 'periodos restantes']) {
        expect(datos.label, isNot(contains(ajeno)), reason: 'el nombre del selector no absorbe «$ajeno» de la Ruta');
      }
      // El nodo mide lo que el desplegable, no la lámina entera (la sonda #11 de H4-01 medía 328×428).
      final caja = tester.getRect(find.byWidgetPredicate((w) => w is DropdownButtonFormField));
      expect(selector.single.rect.height, lessThanOrEqualTo(caja.height + 1));

      // La Ruta del día sigue en el árbol, en un nodo que no es el del selector.
      final ruta = [
        for (final n in nodosSemanticos(tester))
          if (n.getSemanticsData().label.contains('Hoy toca apartar')) n,
      ];
      expect(ruta, isNotEmpty);
      expect(ruta.any((n) => n.id == selector.single.id), isFalse);
      semantica.dispose();
    });

    testWidgets('activar el nodo desde el lector abre el selector; el toque físico no cambia', (tester) async {
      final semantica = tester.ensureSemantics();
      await _alDetalle(tester);
      expect(_sinEspecificar(), 1);

      // Toque físico sobre la Ruta: no abre el selector (como en b36bd99 y en la ronda 4).
      await tester.tap(find.textContaining('Hoy toca apartar'));
      await tester.pumpAndSettle();
      expect(_sinEspecificar(), 1, reason: 'tocar la Ruta no abre el selector de cuenta');

      // Doble toque del lector (acción `tap` del nodo): abre el menú de cuentas.
      final nodo = nodosTocablesCon(tester, ['Cuenta de origen del apartado']).single;
      tester.binding.renderViews.first.owner!.semanticsOwner!.performAction(nodo.id, SemanticsAction.tap);
      await tester.pumpAndSettle();
      expect(_sinEspecificar(), greaterThan(1), reason: 'la acción del nodo abre el menú del selector');
      semantica.dispose();
    });
  });
}
