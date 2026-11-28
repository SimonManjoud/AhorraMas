import 'package:ahorra_mas_app/app/app.dart';
import 'package:ahorra_mas_app/core/config/app_config.dart';
import 'package:ahorra_mas_app/core/di/providers.dart';
import 'package:ahorra_mas_app/core/storage/almacen_seguro.dart';
import 'package:ahorra_mas_app/fake/fake_api.dart';
import 'package:ahorra_mas_app/features/consolidacion/domain/consolidacion_models.dart';
import 'package:ahorra_mas_app/features/cofre/presentation/widgets/cofre_widgets.dart';
import 'package:ahorra_mas_app/features/consolidacion/presentation/cuenta_screen.dart';
import 'package:ahorra_mas_app/features/pagos/presentation/pago_tdc_flow_screen.dart';
import 'package:ahorra_mas_app/features/pagos/presentation/resultado_pago.dart';
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:intl/date_symbol_data_local.dart';

/// E-17 (cierre `2026-11-27-ui-libreta` §9.4 b y §9.6; CL-31 / H-13 de Codex; M-a): fija qué lecturas
/// de `GET /tasas/hoy` (endpoint y provider existentes en `b36bd99`) disparan las vistas y los gestos
/// existentes, y que sin tasa las vistas degradan limpio sin perder acciones de la base.
///
/// Espía: una `FakeApi` que cuenta cada `tasaHoy()` (es el puerto `ConsolidacionRepository` en modo
/// demo, `core/di/providers.dart`). No se toca `lib/`.

class _FakeEspia extends FakeApi {
  _FakeEspia({this.fallar = false}) : super(latencia: Duration.zero, ahora: DateTime(2026, 11, 27, 10));

  final bool fallar;
  int lecturas = 0;

  @override
  Future<Tasa> tasaHoy() async {
    lecturas++;
    if (fallar) throw Exception('BCV no disponible');
    return super.tasaHoy();
  }
}

Widget _app(FakeApi fake) => ProviderScope(
      retry: (_, _) => null,
      overrides: [
        appConfigProvider.overrideWithValue(const AppConfig(apiBaseUrl: 'http://test/api/v1', fakeApi: true)),
        fakeApiProvider.overrideWithValue(fake),
        almacenSeguroProvider.overrideWithValue(AlmacenEnMemoria()),
      ],
      child: const AhorraApp(),
    );

Future<void> _entrar(WidgetTester tester, FakeApi fake) async {
  await tester.pumpWidget(_app(fake));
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

/// Arrastra hacia abajo la lista de la vista visible para refrescar (el gesto de la base).
Future<void> _arrastrarParaRefrescar(WidgetTester tester) async {
  await tester.fling(find.byType(Scrollable).hitTestable().first, const Offset(0, 500), 1500);
  await tester.pumpAndSettle();
}

Future<void> _abrirCuenta(WidgetTester tester) async {
  await _irA(tester, 'Inicio');
  final fila = find.text('Nómina').hitTestable().last;
  await tester.ensureVisible(fila);
  await tester.tap(fila);
  await tester.pumpAndSettle();
  expect(find.byType(CuentaScreen), findsOneWidget);
}

void main() {
  setUpAll(() async {
    await initializeDateFormatting('es');
  });

  testWidgets('(a) abrir Pagar en frío lee la tasa exactamente una vez', (tester) async {
    _pantallaAlta(tester);
    final fake = _FakeEspia();
    await _entrar(tester, fake);
    expect(fake.lecturas, 0, reason: 'Inicio usa la tasa del consolidado, no GET /tasas/hoy');
    await _irA(tester, 'Pagar');
    expect(fake.lecturas, 1, reason: 'una lectura compartida por toda la vista');
    await tester.pumpAndSettle();
    expect(fake.lecturas, 1);
  });

  testWidgets('(b) arrastrar para refrescar en Pagar, Cuenta y Cofre: +1 lectura cada vez', (tester) async {
    _pantallaAlta(tester);
    final fake = _FakeEspia();
    await _entrar(tester, fake);

    await _irA(tester, 'Pagar');
    var antes = fake.lecturas;
    await _arrastrarParaRefrescar(tester);
    expect(fake.lecturas, antes + 1, reason: 'Pagar');

    await _abrirCuenta(tester);
    antes = fake.lecturas;
    await _arrastrarParaRefrescar(tester);
    expect(fake.lecturas, antes + 1, reason: 'Cuenta');

    await _irA(tester, 'Cofre');
    antes = fake.lecturas;
    await _arrastrarParaRefrescar(tester);
    expect(fake.lecturas, antes + 1, reason: 'Cofre');
  });

  testWidgets('(c) avanzar el reloj demo con el Cofre montado: +1 lectura y la fecha pasa a la del reloj', (tester) async {
    _pantallaAlta(tester);
    final fake = _FakeEspia();
    await _entrar(tester, fake);
    await _irA(tester, 'Cofre');
    // El encabezado «Mis metas» rotula la tasa de la vista (GET /tasas/hoy). El «≈ $» del Espejo va a
    // su propia tasa de cierre (E-6) y no cuenta aquí.
    final misMetas = find.textContaining(RegExp('^Mis metas'));
    String encabezado() => tester.widget<Text>(misMetas).data!;
    expect(encabezado(), contains('a tasa BCV 27 nov'));
    final antes = fake.lecturas;
    await _irA(tester, 'Más');
    await tester.tap(find.text('Perfil y seguridad'));
    await tester.pumpAndSettle();
    await tester.ensureVisible(find.text('Modo demo: avanzar el reloj 1 día'));
    await tester.tap(find.text('Modo demo: avanzar el reloj 1 día'));
    await tester.pumpAndSettle();
    // Riverpod 3 pausa los oyentes de las ramas fuera de escena: la invalidación del reloj queda
    // pendiente y la única lectura nueva ocurre al volver a ver el Cofre.
    expect(fake.lecturas, antes, reason: 'con el Cofre fuera de escena no se lee todavía');
    await _irA(tester, 'Cofre');
    expect(fake.lecturas, antes + 1, reason: 'el reloj demo solo vuelve a leer la tasa una vez');
    expect(encabezado(), contains('a tasa BCV 28 nov'));
    expect(encabezado(), isNot(contains('27 nov')));
  });

  testWidgets('(d) sin tasa: Pagar, Cuenta, Cofre y comprobante sin «≈» y con todas sus acciones de la base',
      (tester) async {
    _pantallaAlta(tester);
    final fake = _FakeEspia(fallar: true);
    await _entrar(tester, fake);

    // Pagar: sin equivalencias; pagar e historial siguen.
    await _irA(tester, 'Pagar');
    expect(fake.lecturas, greaterThan(0));
    expect(find.textContaining('≈'), findsNothing);
    await tester.tap(find.byKey(const ValueKey('pagar-4')));
    await tester.pumpAndSettle();
    expect(find.byType(PagoTdcFlowScreen), findsOneWidget, reason: 'pagar');
    await _irA(tester, 'Pagar');
    final historial = find.descendant(of: find.byType(ListTile), matching: find.byType(EtiquetaPago)).first;
    await tester.ensureVisible(historial);
    await tester.tap(historial);
    await tester.pumpAndSettle();
    expect(find.byType(ResultadoPagoScreen), findsOneWidget, reason: 'historial');
    expect(find.textContaining('≈'), findsNothing, reason: 'comprobante sin tasa');
    await _irA(tester, 'Pagar');

    // Cuenta: sin equivalencias; renombrar sigue.
    await _abrirCuenta(tester);
    expect(find.textContaining('≈'), findsNothing);
    await tester.tap(find.byTooltip('Cambiar alias'));
    await tester.pumpAndSettle();
    expect(find.byType(AlertDialog), findsOneWidget, reason: 'renombrar');
    await tester.tap(find.text('Cancelar'));
    await tester.pumpAndSettle();

    // Cofre: la meta sin «≈ Bs» de la tasa de la vista; apartar sigue.
    await _irA(tester, 'Cofre');
    expect(tester.widget<Text>(find.textContaining(RegExp('^Mis metas'))).data, isNot(contains('≈')));
    expect(find.descendant(of: find.byType(MetaCard), matching: find.textContaining('≈')), findsNothing,
        reason: 'ninguna meta con «≈» a la tasa de la vista');
    await tester.tap(find.textContaining('Apartar \$').first);
    await tester.pumpAndSettle();
    expect(find.textContaining('¡Apartaste'), findsOneWidget, reason: 'apartar');
  });
}
