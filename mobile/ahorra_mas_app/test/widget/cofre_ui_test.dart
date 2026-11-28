import 'package:ahorra_mas_app/app/app.dart';
import 'package:ahorra_mas_app/core/api/api_exception.dart';
import 'package:ahorra_mas_app/core/config/app_config.dart';
import 'package:ahorra_mas_app/core/di/providers.dart';
import 'package:ahorra_mas_app/core/money/dinero.dart';
import 'package:ahorra_mas_app/core/storage/almacen_seguro.dart';
import 'package:ahorra_mas_app/core/theme/app_theme.dart';
import 'package:ahorra_mas_app/core/widgets/dinero_widgets.dart';
import 'package:ahorra_mas_app/core/widgets/libreta.dart';
import 'package:ahorra_mas_app/fake/fake_api.dart';
import 'package:ahorra_mas_app/features/auth/domain/auth_models.dart';
import 'package:ahorra_mas_app/features/cofre/domain/cofre_models.dart';
import 'package:ahorra_mas_app/features/cofre/presentation/widgets/cofre_widgets.dart';
import 'package:ahorra_mas_app/features/consolidacion/domain/consolidacion_models.dart';
import 'package:ahorra_mas_app/features/consolidacion/presentation/consolidacion_providers.dart';
import 'package:ahorra_mas_app/features/consolidacion/presentation/cuenta_screen.dart';
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:intl/date_symbol_data_local.dart';

import 'helpers.dart';

/// R2 del ciclo 2026-11-27-ui: Cofre y Cuenta con Dos Monedas, tasa con fecha y sello sin rojo.

Future<void> _entrar(WidgetTester tester, FakeApi fake) async {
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
  await tester.pumpAndSettle();
}

/// Pantalla alta (360×2000 lógicos) para que las listas perezosas construyan todo su contenido.
void _pantallaAlta(WidgetTester tester) {
  tester.view.physicalSize = const Size(1080, 6000);
  tester.view.devicePixelRatio = 3.0;
  addTearDown(tester.view.reset);
}

/// E-21 (H3-03): el núcleo puede devolver la última tasa publicada, de un día anterior. Con la tasa
/// del 26 nov y la cuota del 27 nov, la fecha de la tasa y la del periodo divergen en la prueba.
class _FakeTasaDeAyer extends FakeApi {
  _FakeTasaDeAyer() : super(latencia: Duration.zero);

  @override
  Future<Tasa> tasaHoy() async {
    final t = await super.tasaHoy();
    return Tasa(fecha: t.fecha!.subtract(const Duration(days: 1)), valorBsX10000: t.valorBsX10000);
  }
}

Future<void> _irA(WidgetTester tester, String pestana) async {
  await tester.tap(find.descendant(of: find.byType(NavigationBar), matching: find.text(pestana)));
  await tester.pumpAndSettle();
}

void main() {
  setUpAll(() => initializeDateFormatting('es'));

  testWidgets('romper el sello se confirma con la tapa vino, nunca con Tinta Roja', (tester) async {
    _pantallaAlta(tester);
    await _entrar(tester, FakeApi(latencia: Duration.zero));
    await _irA(tester, 'Cofre');
    await tester.tap(find.text('Viaje en marzo').first);
    await tester.pumpAndSettle();

    // Un Sello por vista también en el detalle.
    expect(find.byType(SelloRectangular), findsOneWidget);

    await tester.tap(find.widgetWithText(TextButton, 'Romper sello'));
    await tester.pumpAndSettle();
    expect(find.text('¿Romper el sello?'), findsOneWidget);
    expect(find.textContaining('nunca tu dinero'), findsOneWidget);

    final boton = tester.widget<FilledButton>(find.widgetWithText(FilledButton, 'Romper sello'));
    final colores = AhorraColores.of(tester.element(find.text('¿Romper el sello?')));
    final fondo = boton.style?.backgroundColor?.resolve(<WidgetState>{});
    expect(fondo, colores.tapa);
    expect(fondo, isNot(colores.peligro));

    await tester.tap(find.text('Cancelar'));
    await tester.pumpAndSettle();
  });

  testWidgets('RutaDelDiaCard rotula la tasa fijada para la cuota y la fecha del periodo, y conserva "Apartar \$2,40"', (tester) async {
    final ruta = RutaDelDia(
      idMeta: 1,
      nombreMeta: 'Viaje en marzo',
      fecha: DateTime(2026, 11, 27),
      montoSugeridoUsdCts: 240,
      montoSugeridoBsCts: 119696,
      tasaValorBsX10000: 4987321,
      aportadoHoyUsdCts: 0,
      estatus: 'pendiente',
      periodosRestantes: 131,
      mensaje: 'Hoy toca apartar \$2,40 (Bs 1.196,96) para «Viaje en marzo»',
    );
    await tester.pumpWidget(conTema(RutaDelDiaCard(ruta: ruta, alApartar: () {})));

    // Ronda 2 (E-4, CL-04): la fecha de la ruta es la del periodo de la cuota, no la de la tasa. La
    // tasa se identifica por su origen y la fecha ya no va entre paréntesis tras el valor.
    expect(find.textContaining('fijada para la cuota (498,73 Bs/USD)'), findsOneWidget);
    expect(find.textContaining(RegExp('cuota del 27 nov', caseSensitive: false)), findsOneWidget);
    expect(find.textContaining('Bs/USD (27 nov)'), findsNothing);
    expect(find.text('Apartar \$2,40'), findsOneWidget);
    expect(find.textContaining('131 periodos restantes'), findsOneWidget);
  });

  testWidgets('E-4: con la cuota del lunes 24 nov, la fecha es del periodo y nunca de la tasa', (tester) async {
    final ruta = RutaDelDia(
      idMeta: 1,
      nombreMeta: 'Viaje en marzo',
      fecha: DateTime(2026, 11, 24),
      montoSugeridoUsdCts: 1680,
      montoSugeridoBsCts: 837870,
      tasaValorBsX10000: 4987321,
      aportadoHoyUsdCts: 0,
      estatus: 'pendiente',
      periodosRestantes: 15,
      mensaje: 'Esta semana toca apartar \$16,80 para «Viaje en marzo»',
    );
    await tester.pumpWidget(conTema(RutaDelDiaCard(ruta: ruta, alApartar: () {})));
    expect(find.textContaining(RegExp('cuota del 24 nov', caseSensitive: false)), findsOneWidget);
    expect(find.textContaining('Bs/USD (24 nov)'), findsNothing);
    expect(find.textContaining('fijada para la cuota (498,73 Bs/USD)'), findsOneWidget);

    // Sin fecha, no se inventa ninguna: solo la tasa fijada.
    await tester.pumpWidget(conTema(RutaDelDiaCard(
      ruta: RutaDelDia(
        idMeta: 1,
        nombreMeta: 'Viaje en marzo',
        fecha: null,
        montoSugeridoUsdCts: 1680,
        montoSugeridoBsCts: 837870,
        tasaValorBsX10000: 4987321,
        aportadoHoyUsdCts: 0,
        estatus: 'pendiente',
        periodosRestantes: 15,
        mensaje: 'Esta semana toca apartar \$16,80',
      ),
      alApartar: () {},
    )));
    expect(find.textContaining(RegExp('cuota del', caseSensitive: false)), findsNothing);
    expect(find.textContaining('fijada para la cuota (498,73 Bs/USD)'), findsOneWidget);
  });

  group('CampoMonto con tasa muestra la equivalencia mientras se escribe (entero HALF_UP)', () {
    testWidgets('USD → Bs', (tester) async {
      final ctrl = TextEditingController();
      addTearDown(ctrl.dispose);
      await tester.pumpWidget(conTema(CampoMonto(
        controller: ctrl,
        etiqueta: 'Monto en USD',
        tasaBsX10000: 4987321,
        fechaTasa: DateTime(2026, 11, 27),
      )));
      expect(find.textContaining('≈ Bs'), findsNothing);
      await tester.enterText(find.byType(TextFormField), '2,40');
      await tester.pump();
      expect(Dinero.bs(Dinero.usdABs(240, 4987321)), 'Bs 1.196,96');
      expect(find.text('≈ Bs 1.196,96 a tasa BCV 27 nov'), findsOneWidget);
    });

    testWidgets('Bs → USD', (tester) async {
      final ctrl = TextEditingController();
      addTearDown(ctrl.dispose);
      await tester.pumpWidget(conTema(CampoMonto(controller: ctrl, etiqueta: 'Monto', prefijo: 'Bs ', tasaBsX10000: 4987321)));
      await tester.enterText(find.byType(TextFormField), '1.000,77');
      await tester.pump();
      expect(find.text('≈ ${Dinero.usd(Dinero.bsAUsd(100077, 4987321))} a tasa BCV vigente'), findsOneWidget);
      // R0-3 (C2-03): sin fecha nunca se afirma «de hoy».
      expect(find.textContaining('de hoy'), findsNothing);
    });

    testWidgets('sin tasa no inventa equivalencia', (tester) async {
      final ctrl = TextEditingController();
      addTearDown(ctrl.dispose);
      await tester.pumpWidget(conTema(CampoMonto(controller: ctrl, etiqueta: 'Monto en USD', ayuda: 'Monto en dólares')));
      await tester.enterText(find.byType(TextFormField), '2,40');
      await tester.pump();
      expect(find.textContaining('≈'), findsNothing);
      expect(find.text('Monto en dólares'), findsOneWidget);
    });
  });

  testWidgets('Cofre: "Mis metas" en Bs y USD y un solo Sello aunque haya dos metas selladas', (tester) async {
    _pantallaAlta(tester);
    final fake = FakeApi(latencia: Duration.zero);
    // Sella también "Fondo de emergencia" (la demo ya trae sellada "Viaje en marzo").
    await fake.login(
      nacionalidadDoc: 'V',
      cedula: FakeApi.cedulaDemo,
      pin: FakeApi.pinDemo,
      dispositivo: const DispositivoInfo(huella: 'prueba', plataforma: 'Android', modelo: 'X'),
    );
    final paso = await fake.stepUp(pin: FakeApi.pinDemo);
    await fake.sellar(2, montoUsdCts: 1000, stepUp: paso.token);
    final metas = await fake.metas();
    expect(metas.where((m) => m.selloActivo != null), hasLength(2));

    await _entrar(tester, fake);
    await _irA(tester, 'Cofre');

    expect(find.text('Fondo de emergencia'), findsWidgets);
    expect(find.byType(SelloRectangular), findsOneWidget);
    expect(find.textContaining('sellado'), findsWidgets); // la otra meta sellada, sin insignia violeta

    final linea = tester.widget<Text>(find.textContaining('Mis metas')).data!;
    expect(linea, contains('\$'));
    expect(linea, contains('Bs'));
    expect(linea, contains('a tasa BCV'));

    // Ronda 2 (E-5, CL-05): el texto junto al sello lleva el par en Bs (DESIGN.md › Sello estampado),
    // en Tinta Gris y nunca en violeta: sigue habiendo un solo Sello por vista.
    final tasa = await fake.tasaHoy();
    final sellados = find.textContaining(RegExp(r'≈ Bs [\d.,]+(\)| sellados)|sellado \(≈ Bs'));
    expect(sellados, findsNWidgets(2));
    expect(find.text('≈ ${Dinero.bs(Dinero.usdABs(5000, tasa.valorBsX10000))} sellados ${Equivalencia.rotulo(tasa.fecha)}'),
        findsOneWidget);
    expect(find.textContaining('\$10,00 sellado (≈ ${Dinero.bs(Dinero.usdABs(1000, tasa.valorBsX10000))})'), findsOneWidget);
    final colores = AhorraColores.of(tester.element(sellados.first));
    for (final e in sellados.evaluate()) {
      expect((e.widget as Text).style?.color, isNot(colores.sello));
    }
    expect(find.byType(SelloRectangular), findsOneWidget);
  });

  testWidgets('E-5: sin tasa ningún «≈ Bs» de sellado (no se inventa el par)', (tester) async {
    _pantallaAlta(tester);
    final fake = FakeApi(latencia: Duration.zero);
    await tester.pumpWidget(ProviderScope(
      retry: (_, _) => null,
      overrides: [
        appConfigProvider.overrideWithValue(const AppConfig(apiBaseUrl: 'http://test/api/v1', fakeApi: true)),
        fakeApiProvider.overrideWithValue(fake),
        almacenSeguroProvider.overrideWithValue(AlmacenEnMemoria()),
        tasaHoyProvider.overrideWith((ref) => Future<Tasa>.error(const ApiException.red())),
      ],
      child: const AhorraApp(),
    ));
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
    await tester.pumpAndSettle();
    await _irA(tester, 'Cofre');

    expect(find.byType(SelloRectangular), findsOneWidget);
    expect(find.textContaining(RegExp('sellad')), findsNothing, reason: 'con estampa y sin tasa no hay texto de sellado');
    expect(find.textContaining('≈ Bs'), findsNothing);
  });

  testWidgets('Detalle de meta: tasa fijada para la cuota y fecha del periodo; el diálogo de aporte rotula la tasa vigente con su fecha', (tester) async {
    _pantallaAlta(tester);
    final fake = _FakeTasaDeAyer();
    await _entrar(tester, fake);
    final tasa = await fake.tasaHoy();
    // E-21 (H3-03): la fecha del periodo sale de la cuota de la meta, no de la tasa vigente (que
    // aquí es de un día antes: las dos fechas divergen y la prueba distingue los dos conceptos).
    final meta = (await fake.metas()).firstWhere((m) => m.nombre == 'Viaje en marzo');
    await _irA(tester, 'Cofre');
    await tester.tap(find.text('Viaje en marzo').first);
    await tester.pumpAndSettle();
    // Ronda 3 (H2-01): la tasa del encabezado es la fijada para la cuota y se identifica por su
    // origen; la fecha es la del periodo y va en «Cuota del …», nunca entre paréntesis tras la tasa.
    expect(find.textContaining('a tasa BCV fijada para la cuota'), findsWidgets);
    expect(meta.cuotaHoy!.fecha, isNot(tasa.fecha), reason: 'escenario: periodo y tasa con fechas distintas');
    expect(find.textContaining('Cuota del ${_libreta(meta.cuotaHoy!.fecha!)}'), findsOneWidget);
    expect(find.textContaining('Cuota del ${_libreta(tasa.fecha!)}'), findsNothing);
    expect(find.textContaining(RegExp(r'Bs/USD \(\d')), findsNothing);

    await tester.tap(find.widgetWithText(OutlinedButton, 'Aportar'));
    await tester.pumpAndSettle();
    await tester.enterText(find.byType(TextFormField), '2,40');
    await tester.pump();
    expect(
      find.text('≈ ${Dinero.bs(Dinero.usdABs(240, tasa.valorBsX10000))} a tasa BCV ${_libreta(tasa.fecha!)}'),
      findsOneWidget,
    );
    await tester.tap(find.text('Cancelar'));
    await tester.pumpAndSettle();
  });

  testWidgets('Cuenta: cada movimiento con su par Bs/USD, tasa fechada y salidas sin rojo', (tester) async {
    _pantallaAlta(tester);
    final fake = FakeApi(latencia: Duration.zero);
    await _entrar(tester, fake);
    final consolidado = await fake.consolidado();
    final nomina = consolidado.cuentas.firstWhere((c) => c.alias == 'Nómina');
    final movs = await fake.movimientosCuenta(nomina.idCuenta);
    expect(movs, isNotEmpty);

    await tester.scrollUntilVisible(find.textContaining('Nómina').first, 300);
    await tester.pumpAndSettle();
    await tester.tap(find.textContaining('Nómina').first);
    await tester.pumpAndSettle();
    expect(find.text('Movimientos'), findsOneWidget);
    expect(find.textContaining('Tasa BCV'), findsOneWidget); // píldora con la fecha en la lámina de saldo

    // Cuenta en Bs ⇒ cada movimiento lleva "≈ $X" a la tasa del día (rotulada en el encabezado).
    for (final m in movs) {
      expect(find.text('≈ ${Dinero.usd(Dinero.bsAUsd(m.montoCts.abs(), consolidado.tasa.valorBsX10000))}'),
          findsWidgets);
    }
    expect(find.textContaining('Equivalencias a tasa BCV'), findsOneWidget);

    final peligro = AhorraColores.of(tester.element(find.text('Movimientos'))).peligro;
    for (final icono in tester.widgetList<Icon>(find.byIcon(Icons.north_east))) {
      expect(icono.color, isNot(peligro));
    }
  });

  // ---------------------------------------------------------------------------------------------
  // Ronda 2 (Fase E) del ciclo 2026-11-27-ui: E-5 (C-02) y E-7 (C-08).
  // ---------------------------------------------------------------------------------------------

  group('E-5 · Cuenta: la equivalencia del saldo sale de la tasa de la píldora (R-07)', () {
    // Instantánea del consolidado calculada a Bs 500/USD (saldoUsdCts = 200 ⇒ $2,00), distinta
    // de la tasa de la vista (Bs 1.000/USD el 27 nov ⇒ $1,00). Id inexistente ⇒ sin movimientos.
    const ves = Cuenta(
      idCuenta: 9999,
      alias: 'Nómina',
      ultimos4: '4821',
      tipo: 'corriente',
      moneda: 'VES',
      saldoCts: 100000,
      saldoBsCts: 100000,
      saldoUsdCts: 200,
      soloLectura: false,
    );
    final tasaVista = Tasa(fecha: DateTime(2026, 11, 27), valorBsX10000: 10000000);

    Widget cuenta(Cuenta c, {bool tasaEnError = false}) => ProviderScope(
          retry: (_, _) => null,
          overrides: [
            appConfigProvider.overrideWithValue(const AppConfig(apiBaseUrl: 'http://test/api/v1', fakeApi: true)),
            fakeApiProvider.overrideWithValue(FakeApi(latencia: Duration.zero)),
            almacenSeguroProvider.overrideWithValue(AlmacenEnMemoria()),
            tasaHoyProvider.overrideWith((ref) =>
                tasaEnError ? Future<Tasa>.error(const ApiException.red()) : Future.value(tasaVista)),
          ],
          child: MaterialApp(theme: AppTheme.claro(), home: CuentaScreen(idCuenta: c.idCuenta, cuenta: c)),
        );

    testWidgets('cuenta en Bs: "≈ \$1,00" con la tasa de la vista, nunca el "\$2,00" de la instantánea',
        (tester) async {
      await tester.pumpWidget(cuenta(ves));
      await tester.pumpAndSettle();

      expect(find.text('Bs 1.000,00'), findsOneWidget);
      expect(Dinero.bsAUsd(100000, 10000000), 100);
      expect(find.text('≈ \$1,00'), findsOneWidget);
      expect(find.textContaining('\$2,00'), findsNothing);
      expect(find.textContaining('Tasa BCV 27 nov'), findsOneWidget);
    });

    testWidgets('cuenta en USD: "≈ Bs" con la tasa de la vista, nunca el saldoBsCts de la instantánea',
        (tester) async {
      const usd = Cuenta(
        idCuenta: 9998,
        alias: 'Ahorro en divisas',
        ultimos4: '1234',
        tipo: 'ahorro',
        moneda: 'USD',
        saldoCts: 250,
        saldoBsCts: 125000, // calculado a Bs 500/USD
        saldoUsdCts: 250,
        soloLectura: false,
      );
      await tester.pumpWidget(cuenta(usd));
      await tester.pumpAndSettle();

      expect(find.text('≈ Bs 2.500,00'), findsOneWidget);
      expect(find.textContaining('1.250,00'), findsNothing);
    });

    testWidgets('sin tasa: la lámina de saldo no muestra ningún "\$" y avisa', (tester) async {
      await tester.pumpWidget(cuenta(ves, tasaEnError: true));
      await tester.pumpAndSettle();

      final lamina = find.byType(Lamina).first;
      expect(find.descendant(of: lamina, matching: find.text('Bs 1.000,00')), findsOneWidget);
      expect(find.descendant(of: lamina, matching: find.textContaining('\$')), findsNothing);
      expect(find.descendant(of: lamina, matching: find.text(Equivalencia.noDisponible)), findsOneWidget);
      expect(find.byKey(const ValueKey('cuenta-saldo-equivalencia')), findsNothing);
    });
  });

  group('E-7 · Detalle de meta: objetivo y sello en las dos monedas cuando hay tasa', () {
    Future<FakeApi> logueado() async {
      final fake = FakeApi(latencia: Duration.zero, ahora: DateTime(2026, 11, 27, 10));
      await fake.login(
        nacionalidadDoc: 'V',
        cedula: FakeApi.cedulaDemo,
        pin: FakeApi.pinDemo,
        dispositivo: const DispositivoInfo(huella: 'prueba', plataforma: 'Android', modelo: 'X'),
      );
      return fake;
    }

    Future<void> abrirMeta(WidgetTester tester, FakeApi fake, String nombre) async {
      await _entrar(tester, fake);
      await _irA(tester, 'Cofre');
      final meta = find.text(nombre).last; // la lámina de la meta en "Mis metas"
      await tester.ensureVisible(meta);
      await tester.pumpAndSettle();
      await tester.tap(meta);
      await tester.pumpAndSettle();
    }

    testWidgets('meta con cuota: "≈ Bs" en el objetivo y en el texto del sello; la insignia sigue en USD',
        (tester) async {
      _pantallaAlta(tester);
      final fake = await logueado();
      final meta = (await fake.metas()).firstWhere((m) => m.nombre == 'Viaje en marzo');
      final tasa = meta.cuotaHoy!.tasaValorBsX10000;
      final sello = meta.selloActivo!;
      await abrirMeta(tester, fake, 'Viaje en marzo');

      final objetivo = tester.widget<Text>(find.byKey(const ValueKey('meta-objetivo'))).data!;
      expect(objetivo, startsWith('de ${Dinero.usd(meta.montoObjetivoUsdCts)} '));
      expect(objetivo, contains('(${Equivalencia.bsDeUsd(meta.montoObjetivoUsdCts, tasa)})'));
      expect(objetivo, contains('≈ Bs'));

      final textoSello = tester.widget<Text>(find.byKey(const ValueKey('sello-texto'))).data!;
      expect(textoSello,
          startsWith('${Dinero.usd(sello.montoSelladoUsdCts)} (${Equivalencia.bsDeUsd(sello.montoSelladoUsdCts, tasa)}) sellados hasta'));

      // La insignia (DESIGN.md › Sello de compromiso) se queda solo en USD.
      expect(find.descendant(of: find.byType(SelloRectangular), matching: find.textContaining('Bs')), findsNothing);
      // Ronda 3 (H2-01): la tasa de esa equivalencia se rotula por su origen (la cuota) y la fecha
      // del periodo va en «Cuota del …» en la misma vista, nunca entre paréntesis tras la tasa.
      expect(tester.widget<Text>(find.byKey(const ValueKey('meta-acumulado-bs'))).data,
          endsWith('a tasa BCV fijada para la cuota (${Dinero.tasa(tasa).replaceAll(' ', '\u00A0')})'));
      expect(find.textContaining('Cuota del ${_libreta(meta.cuotaHoy!.fecha!)}'), findsOneWidget);
      expect(find.textContaining(RegExp(r'Bs/USD \(\d')), findsNothing);
    });

    // Se pausa "Fondo de emergencia" (sin sello). Pausar la meta sellada destapa un desborde
    // preexistente de MetaCard con Ahem (cofre_widgets.dart:160), fuera de la lista E-1…E-9.
    testWidgets('meta sin cuota (pausada): el objetivo se queda en USD y no se inventa ningún Bs', (tester) async {
      _pantallaAlta(tester);
      final fake = await logueado();
      final meta = (await fake.metas()).firstWhere((m) => m.nombre == 'Fondo de emergencia');
      await fake.cambiarEstatusMeta(meta.idMeta, 'pausada');
      expect((await fake.meta(meta.idMeta)).cuotaHoy, isNull);
      await abrirMeta(tester, fake, 'Fondo de emergencia');

      final objetivo = tester.widget<Text>(find.byKey(const ValueKey('meta-objetivo'))).data!;
      expect(objetivo, 'de ${Dinero.usd(meta.montoObjetivoUsdCts)} - ${Dinero.porcentajePb(meta.progresoPb)}');
      expect(objetivo, isNot(contains('≈ Bs')));
      expect(find.byKey(const ValueKey('sello-texto')), findsNothing); // esta meta no tiene sello
    });
  });

  // ---------------------------------------------------------------------------------------------
  // Rebanada 0 del paquete 2026-11-27-ui-libreta: R0-2 (C2-02), Dos Monedas en «Mis metas».
  // ---------------------------------------------------------------------------------------------

  group('R0-2 (C2-02) · «Mis metas» en Bs y USD con la tasa de la vista', () {
    Future<FakeApi> logueado() async {
      final fake = FakeApi(latencia: Duration.zero, ahora: DateTime(2026, 11, 27, 10));
      await fake.login(
        nacionalidadDoc: 'V',
        cedula: FakeApi.cedulaDemo,
        pin: FakeApi.pinDemo,
        dispositivo: const DispositivoInfo(huella: 'prueba', plataforma: 'Android', modelo: 'X'),
      );
      return fake;
    }

    Future<void> abrirCofre(WidgetTester tester, FakeApi fake, {bool tasaEnError = false}) async {
      await tester.pumpWidget(ProviderScope(
        retry: (_, _) => null,
        overrides: [
          appConfigProvider.overrideWithValue(const AppConfig(apiBaseUrl: 'http://test/api/v1', fakeApi: true)),
          fakeApiProvider.overrideWithValue(fake),
          almacenSeguroProvider.overrideWithValue(AlmacenEnMemoria()),
          if (tasaEnError) tasaHoyProvider.overrideWith((ref) => Future<Tasa>.error(const ApiException.red())),
        ],
        child: const AhorraApp(),
      ));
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
      await tester.pumpAndSettle();
      await _irA(tester, 'Cofre');
    }

    Finder tarjeta(String nombre) => find.ancestor(of: find.text(nombre).last, matching: find.byType(MetaCard));

    testWidgets('(a) con tasa: la meta de «Mis metas» lleva «≈ Bs» y la vista rotula la fecha', (tester) async {
      _pantallaAlta(tester);
      final fake = await logueado();
      final meta = (await fake.metas()).firstWhere((m) => m.nombre == 'Fondo de emergencia');
      final tasa = await fake.tasaHoy();
      await abrirCofre(tester, fake);

      final m = tarjeta('Fondo de emergencia');
      expect(m, findsOneWidget);
      expect(find.descendant(of: m, matching: find.textContaining('≈ Bs')), findsWidgets);
      expect(
        find.descendant(
          of: m,
          matching: find.text('≈ ${Dinero.bs(Dinero.usdABs(meta.acumuladoUsdCts, tasa.valorBsX10000))} de '
              '≈ ${Dinero.bs(Dinero.usdABs(meta.montoObjetivoUsdCts, tasa.valorBsX10000))}'),
        ),
        findsOneWidget,
      );
      expect(find.textContaining('a tasa BCV 27 nov'), findsWidgets);
      // La estampa del sello sigue solo en USD (cofre_ui_test.dart, E-7).
      expect(find.descendant(of: find.byType(SelloRectangular), matching: find.textContaining('Bs')), findsNothing);
    });

    testWidgets('(b) meta pausada (sin cuota) con tasa: también lleva «≈ Bs»', (tester) async {
      _pantallaAlta(tester);
      final fake = await logueado();
      await fake.cambiarEstatusMeta(2, 'pausada');
      await abrirCofre(tester, fake);
      final m = tarjeta('Fondo de emergencia');
      expect(find.descendant(of: m, matching: find.text('pausada')), findsOneWidget);
      expect(find.descendant(of: m, matching: find.textContaining('≈ Bs')), findsOneWidget);
    });

    testWidgets('(c) tasa en error: ninguna meta muestra «≈ Bs» ni un Bs inventado', (tester) async {
      _pantallaAlta(tester);
      final fake = await logueado();
      await abrirCofre(tester, fake, tasaEnError: true);
      for (final m in tester.widgetList<MetaCard>(find.byType(MetaCard))) {
        expect(find.descendant(of: find.byWidget(m), matching: find.textContaining('≈ Bs')), findsNothing);
      }
      expect(find.byType(MetaCard), findsNWidgets(2));
      expect(find.textContaining('Mis metas'), findsOneWidget);
      expect(tester.widget<Text>(find.textContaining('Mis metas')).data, isNot(contains('Bs')));
    });
  });
}

String _libreta(DateTime d) {
  const meses = ['ene', 'feb', 'mar', 'abr', 'may', 'jun', 'jul', 'ago', 'sep', 'oct', 'nov', 'dic'];
  return '${d.day.toString().padLeft(2, '0')} ${meses[d.month - 1]}';
}
