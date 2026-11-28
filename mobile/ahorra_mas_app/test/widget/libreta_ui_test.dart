import 'package:ahorra_mas_app/core/api/api_exception.dart';
import 'package:ahorra_mas_app/app/app.dart';
import 'package:ahorra_mas_app/core/config/app_config.dart';
import 'package:ahorra_mas_app/core/di/providers.dart';
import 'package:ahorra_mas_app/core/money/dinero.dart';
import 'package:ahorra_mas_app/core/storage/almacen_seguro.dart';
import 'package:ahorra_mas_app/core/theme/app_theme.dart';
import 'package:ahorra_mas_app/core/util/fechas.dart';
import 'package:ahorra_mas_app/core/widgets/libreta.dart';
import 'package:ahorra_mas_app/core/widgets/teclado_pin.dart';
import 'package:ahorra_mas_app/fake/fake_api.dart';
import 'package:ahorra_mas_app/features/auth/domain/auth_models.dart';
import 'package:ahorra_mas_app/features/cofre/domain/cofre_models.dart';
import 'package:ahorra_mas_app/features/cofre/presentation/cofre_providers.dart';
import 'package:ahorra_mas_app/features/cofre/presentation/espejo_screen.dart';
import 'package:ahorra_mas_app/features/cofre/presentation/widgets/boton_apartar.dart';
import 'package:ahorra_mas_app/features/cofre/presentation/widgets/cofre_widgets.dart';
import 'package:ahorra_mas_app/features/consolidacion/domain/consolidacion_models.dart';
import 'package:ahorra_mas_app/features/consolidacion/presentation/widgets/grafico_posicion.dart';
import 'package:ahorra_mas_app/features/pagos/domain/pagos_models.dart';
import 'package:ahorra_mas_app/features/pagos/presentation/resultado_pago.dart';
import 'package:fl_chart/fl_chart.dart';
import 'package:flutter/material.dart';
import 'package:flutter/rendering.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:intl/date_symbol_data_local.dart';

import 'helpers.dart';

/// Rediseño "Libreta de ahorro" (ciclo 2026-11-27-ui-libreta): tapa cosida, asientos en dos
/// monedas, sello estampado, escalera de la tasa, talón del comprobante, tintas de libreta,
/// movimiento reducido y texto a 1,3×. Solo presentación: ningún flujo cambia (UI-13).

const _disp = DispositivoInfo(huella: 'prueba', plataforma: 'Android', modelo: 'X');

Future<void> _entrar(WidgetTester tester, FakeApi fake) async {
  await tester.pumpWidget(appDePrueba(fake: fake));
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

/// Pantalla alta para que las listas perezosas construyan todo.
void _pantallaAlta(WidgetTester tester) {
  tester.view.physicalSize = const Size(1080, 6000);
  tester.view.devicePixelRatio = 3.0;
  addTearDown(tester.view.reset);
}

void _texto130(WidgetTester tester) {
  tester.platformDispatcher.textScaleFactorTestValue = 1.3;
  addTearDown(tester.platformDispatcher.clearTextScaleFactorTestValue);
}

Future<void> _irA(WidgetTester tester, String pestana) async {
  await tester.tap(find.descendant(of: find.byType(NavigationBar), matching: find.text(pestana)));
  await tester.pumpAndSettle();
}

Future<FakeApi> _logueado() async {
  final fake = FakeApi(latencia: Duration.zero, ahora: DateTime(2026, 11, 27, 10));
  await fake.login(nacionalidadDoc: 'V', cedula: FakeApi.cedulaDemo, pin: FakeApi.pinDemo, dispositivo: _disp);
  return fake;
}

Widget _conOverrides(FakeApi fake, List overrides, {Widget? home}) => ProviderScope(
      retry: (_, _) => null,
      overrides: [
        appConfigProvider.overrideWithValue(const AppConfig(apiBaseUrl: 'http://test/api/v1', fakeApi: true)),
        fakeApiProvider.overrideWithValue(fake),
        almacenSeguroProvider.overrideWithValue(AlmacenEnMemoria()),
        ...overrides.cast(),
      ],
      child: home == null
          ? const AhorraApp()
          : MaterialApp(theme: AppTheme.claro(), darkTheme: AppTheme.oscuro(), home: home),
    );

/// Ningún widget pinta un degradado ni una sombra (UI-08: tapa plana, sin sombra).
void _sinDegradadoNiSombra(WidgetTester tester) {
  BoxDecoration? deco(Widget w) => switch (w) {
        Container(decoration: final BoxDecoration d) => d,
        DecoratedBox(decoration: final BoxDecoration d) => d,
        _ => null,
      };
  final conDegradado = find.byWidgetPredicate((w) => deco(w)?.gradient != null);
  final conSombra = find.byWidgetPredicate((w) => (deco(w)?.boxShadow ?? const []).isNotEmpty);
  expect(conDegradado, findsNothing);
  expect(conSombra, findsNothing);
}

EspejoImpacto _espejo({bool provisional = true, bool conInicio = true}) => EspejoImpacto(
      anio: 2026,
      mes: 11,
      provisional: provisional,
      saldoCofresUsdCts: 19640,
      perdidaEvitadaBsCts: 248769,
      perdidaEvitadaUsdCts: 499,
      tasaInicio: conInicio ? TasaFechada(fecha: DateTime(2026, 11, 1), valorBsX10000: 4753900) : null,
      tasaFin: TasaFechada(fecha: DateTime(2026, 11, 27), valorBsX10000: 4987321),
      devaluacionPb: 491,
      inflacionMensualPb: null,
      totalBsCts: 21591128,
      totalUsdCts: 43292,
      frase: 'Tu cofre de \$196,40 te protegió de perder Bs 2.487,69 este mes.',
      disclaimer: 'Simulación informativa, no constituye asesoría financiera.',
    );

void main() {
  setUpAll(() => initializeDateFormatting('es'));

  group('L2 · Inicio: la libreta abierta', () {
    testWidgets('tapa cosida sin degradado ni sombra; asientos 01–05 en USD y Bs; total con doble subrayado',
        (tester) async {
      _pantallaAlta(tester);
      final fake = FakeApi(latencia: Duration.zero);
      await _entrar(tester, fake);
      final consolidado = await fake.consolidado();

      expect(find.byType(TapaLibreta), findsOneWidget);
      expect(find.text('Posición global'), findsOneWidget);
      expect(find.textContaining('Tasa BCV'), findsOneWidget);
      expect(find.byType(ReglaTotal), findsOneWidget);
      expect(find.byType(EncabezadoAsientos), findsOneWidget);
      _sinDegradadoNiSombra(tester);

      final cuentas = consolidado.cuentas;
      expect(cuentas, hasLength(5));
      for (var i = 0; i < cuentas.length; i++) {
        final numero = (i + 1).toString().padLeft(2, '0');
        final asiento = find.ancestor(of: find.text(numero), matching: find.byType(Asiento));
        expect(asiento, findsOneWidget, reason: 'renglón $numero');
        // Dos Monedas por renglón: el USD arriba y el Bs de la cuenta debajo, en el mismo asiento.
        expect(find.descendant(of: asiento, matching: find.text(Dinero.usd(cuentas[i].saldoUsdCts))), findsOneWidget);
        expect(find.descendant(of: asiento, matching: find.text(Dinero.bs(cuentas[i].saldoBsCts))), findsOneWidget);
        expect(find.descendant(of: asiento, matching: find.text(cuentas[i].nombreVisible)), findsOneWidget);
      }

      // Tocar el asiento de "Nómina" abre la cuenta (el flujo no cambia).
      await tester.tap(find.textContaining('Nómina').first);
      await tester.pumpAndSettle();
      expect(find.text('Movimientos'), findsOneWidget);
    });

    testWidgets('dona: desde la 6.ª cuenta se pliega en «Otras» y usa las tintas de libreta', (tester) async {
      _pantallaAlta(tester);
      final cuentas = [
        for (var i = 1; i <= 7; i++)
          Cuenta(
            idCuenta: i,
            alias: 'Cuenta $i',
            ultimos4: '000$i',
            tipo: 'corriente',
            moneda: 'VES',
            saldoCts: i * 50000,
            saldoBsCts: i * 50000,
            saldoUsdCts: i * 100,
            soloLectura: false,
          ),
      ];
      final consolidado = Consolidado(
        tasa: Tasa(fecha: DateTime(2026, 11, 27), valorBsX10000: 5000000),
        totalBsCts: cuentas.fold(0, (a, c) => a + c.saldoBsCts),
        totalUsdCts: cuentas.fold(0, (a, c) => a + c.saldoUsdCts),
        actualizadoEn: DateTime(2026, 11, 27, 10),
        instituciones: [
          InstitucionConsolidada(
            idInstitucion: 1,
            nombre: 'Banco Ávila',
            tipo: 'banco',
            totalBsCts: 0,
            totalUsdCts: 0,
            cuentas: cuentas,
          ),
        ],
      );
      await tester.pumpWidget(conTema(GraficoPosicion(consolidado: consolidado)));
      await tester.pumpAndSettle();

      final secciones = tester.widget<PieChart>(find.byType(PieChart)).data.sections;
      expect(AppTheme.maxSeries, 6);
      expect(secciones, hasLength(6)); // 5 cuentas propias + "Otras"
      for (var i = 0; i < 5; i++) {
        expect(secciones[i].color, AppTheme.serieClaro[i]);
      }
      expect(secciones.last.color, const Color(0xFF9AA59D)); // gris "Otras"
      // Los 7 renglones siguen en la hoja, numerados.
      expect(find.text('07'), findsOneWidget);
    });
  });

  test('L1 · tintas de libreta: 6 por tema, distintas, sin violeta, rojo ni verde de estado', () {
    for (final (tema, serie) in [(AppTheme.claro(), AppTheme.serieClaro), (AppTheme.oscuro(), AppTheme.serieOscuro)]) {
      final c = tema.extension<AhorraColores>()!;
      expect(serie, hasLength(AppTheme.maxSeries));
      expect(serie.toSet(), hasLength(6));
      expect(serie, isNot(contains(c.sello)));
      expect(serie, isNot(contains(c.peligro)));
      expect(serie, isNot(contains(c.exito)));
    }
  });

  group('L3 · Cofre: la hoja del cofre', () {
    testWidgets('sello estampado con su frase; asientos del ledger con fecha y Bs; al apartar se asienta uno nuevo',
        (tester) async {
      _pantallaAlta(tester);
      final semantica = tester.ensureSemantics();
      final fake = FakeApi(latencia: Duration.zero);
      await _entrar(tester, fake);
      await _irA(tester, 'Cofre');

      expect(find.byType(SelloEstampado), findsOneWidget);
      expect(find.bySemanticsLabel(RegExp(r'^Sellado: \$')), findsOneWidget);
      semantica.dispose();
      // La estampa del sello va en USD (excepción vigente) y sin rojo.
      final sello = tester.widget<SelloEstampado>(find.byType(SelloEstampado));
      final c = AhorraColores.of(tester.element(find.byType(SelloEstampado)));
      expect(sello.color, c.sello);

      final meta = (await fake.metas()).firstWhere((m) => m.nombre == 'Viaje en marzo');
      final antes = await fake.aportes(meta.idMeta);
      expect(find.text('Asientos del cofre'), findsOneWidget);
      for (final a in antes.take(5)) {
        final asiento = find.byKey(ValueKey('asiento-aporte-${a.idAporte}'));
        expect(asiento, findsOneWidget);
        expect(find.descendant(of: asiento, matching: find.text(Fechas.libreta(a.fechaHora))), findsOneWidget);
        expect(find.descendant(of: asiento, matching: find.text(Dinero.usd(a.montoUsdCts))), findsOneWidget);
        // El Bs es el del ledger (a la tasa del día del aporte), no una equivalencia de hoy.
        expect(find.descendant(of: asiento, matching: find.text(Dinero.bs(a.montoBsCts!))), findsOneWidget);
      }
      // Los asientos no repiten la acción ni los periodos de la cuota.
      expect(find.textContaining('periodos restantes'), findsOneWidget);

      final boton = find.descendant(of: find.byType(BotonApartarCuota), matching: find.byType(FilledButton));
      await tester.ensureVisible(boton);
      await tester.pumpAndSettle();
      await tester.tap(boton);
      await tester.pumpAndSettle();
      expect(find.textContaining('¡Apartaste'), findsOneWidget);
      final despues = await fake.aportes(meta.idMeta);
      expect(despues.first.origen, 'cuota_del_dia');
      // Con la cuota cumplida, la meta del día pasa a la siguiente pendiente (lógica existente de
      // CofreScreen, sin cambios): los asientos se vuelven a leer del ledger para esa meta.
      final siguiente = (await fake.rutasDelDia()).where((r) => !r.cumplida).firstOrNull;
      final idMostrada = siguiente?.idMeta ?? meta.idMeta;
      final ultimo = (await fake.aportes(idMostrada)).first;
      expect(find.byKey(ValueKey('asiento-aporte-${ultimo.idAporte}')), findsOneWidget);
      await tester.pump(const Duration(seconds: 5));
      await tester.pumpAndSettle();
    });

    testWidgets('un retiro se asienta en Tinta Gris con signo −, nunca en rojo', (tester) async {
      _pantallaAlta(tester);
      final fake = await _logueado();
      final paso = await fake.stepUp(pin: FakeApi.pinDemo);
      final r = await fake.retirar(1, montoUsdCts: 100, stepUp: paso.token);
      expect(r.aporte.esRetiro, isTrue);
      await _entrar(tester, fake);
      await _irA(tester, 'Cofre');

      final asiento = find.byKey(ValueKey('asiento-aporte-${r.aporte.idAporte}'));
      expect(asiento, findsOneWidget);
      expect(find.descendant(of: asiento, matching: find.text('Retiro')), findsOneWidget);
      final cifra = tester.widget<Text>(find.descendant(of: asiento, matching: find.text('−${Dinero.usd(100)}')));
      final c = AhorraColores.of(tester.element(asiento));
      expect(cifra.style?.color, c.tintaGris);
      expect(cifra.style?.color, isNot(c.peligro));
    });

    testWidgets('si los asientos no cargan: una línea con "Reintentar" (el resto del Cofre sigue)', (tester) async {
      _pantallaAlta(tester);
      final fake = FakeApi(latencia: Duration.zero);
      await tester.pumpWidget(_conOverrides(fake, [
        aportesProvider.overrideWith((ref, id) => Future<List<Aporte>>.error(const ApiException.red())),
      ]));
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

      expect(find.text('No pudimos cargar los asientos'), findsOneWidget);
      expect(find.widgetWithText(TextButton, 'Reintentar'), findsOneWidget);
      expect(find.byType(SelloEstampado), findsOneWidget);
      expect(find.text('Espejo de Impacto'), findsOneWidget);
    });

    testWidgets('R0-5 · meta pausada y sellada a 1,3×: sin desborde, nombre en ≤ 2 líneas y un solo sello',
        (tester) async {
      usarPantallaTelefono(tester);
      _texto130(tester);
      final meta = Meta(
        idMeta: 9,
        nombre: 'Fondo de emergencia',
        categoria: CategoriaMeta.emergencia,
        montoObjetivoUsdCts: 50000,
        fechaObjetivo: DateTime(2027, 6, 30),
        frecuenciaCuota: FrecuenciaCuota.semanal,
        estatus: 'pausada',
        acumuladoUsdCts: 8400,
        progresoPb: 1680,
        sello: Sello(idSello: 3, montoSelladoUsdCts: 4000, fechaLiberacion: DateTime(2027, 6, 30), estatus: 'activo'),
      );
      await tester.pumpWidget(conTema(Padding(
        padding: const EdgeInsets.symmetric(horizontal: 20),
        child: MetaCard(meta: meta, tasaBsX10000: 4987321, fechaTasa: DateTime(2026, 11, 27)),
      )));
      await tester.pumpAndSettle();
      expect(tester.takeException(), isNull);
      expect(find.byType(SelloRectangular), findsOneWidget);
      // Con texto grande la estampa baja bajo el nombre: no le quita ancho (R0-5).
      expect(tester.getTopLeft(find.byType(SelloRectangular)).dy,
          greaterThan(tester.getBottomLeft(find.text(meta.nombre)).dy));
      final nombre = tester.renderObject<RenderParagraph>(find.text(meta.nombre));
      expect(nombre.didExceedMaxLines, isFalse);
      expect(find.text('pausada'), findsOneWidget);
    });
  });

  group('L5 · Espejo de Impacto', () {
    Widget espejo(EspejoImpacto e) => _conOverrides(
          FakeApi(latencia: Duration.zero),
          [espejoProvider.overrideWith((ref, m) => Future.value(e))],
          home: const EspejoScreen(),
        );

    testWidgets('escalera con los dos puntos reales del contrato y estampa PROVISIONAL', (tester) async {
      _pantallaAlta(tester);
      final semantica = tester.ensureSemantics();
      await tester.pumpWidget(espejo(_espejo()));
      await tester.pumpAndSettle();

      final escalera = tester.widget<EscaleraTasa>(find.byType(EscaleraTasa));
      expect(escalera.inicio, (valor: '475,39', fecha: '01 nov'));
      expect(escalera.fin, (valor: '498,73', fecha: '27 nov'));
      expect(escalera.sube, isTrue);
      expect(find.bySemanticsLabel(RegExp('La tasa BCV pasó de 475,39 Bs/USD el 01 nov a 498,73 Bs/USD el 27 nov')),
          findsOneWidget);
      semantica.dispose();
      expect(find.text('PROVISIONAL'), findsOneWidget);
      // La cifra protagonista es la del contrato, con su par en USD.
      expect(find.text(Dinero.bs(248769)), findsOneWidget);
      expect(find.text('≈ ${Dinero.usd(499)}'), findsOneWidget);
      // El único Bs derivado: el saldo de los cofres a la tasa de cierre (entero, HALF_UP).
      expect(find.text('≈ ${Dinero.bs(Dinero.usdABs(19640, 4987321))}'), findsOneWidget);
      expect(find.textContaining('Simulación informativa, no asesoría'), findsOneWidget);
      expect(find.ancestor(of: find.byKey(const ValueKey('espejo-frase')), matching: find.byType(Lamina)), findsOneWidget);
    });

    testWidgets('sin tasa de inicio no hay escalera; mes cerrado sin estampa', (tester) async {
      _pantallaAlta(tester);
      await tester.pumpWidget(espejo(_espejo(provisional: false, conInicio: false)));
      await tester.pumpAndSettle();
      expect(find.byType(EscaleraTasa), findsNothing);
      expect(find.text('PROVISIONAL'), findsNothing);
      expect(find.byType(SelloEstampado), findsNothing);
      expect(find.ancestor(of: find.byKey(const ValueKey('espejo-frase')), matching: find.byType(Lamina)), findsOneWidget);
    });
  });

  group('L6 · Resultado: el comprobante', () {
    final tasa = Tasa(fecha: DateTime(2026, 11, 27), valorBsX10000: 4987321);
    const esperado = <EstadoPago, String>{
      EstadoPago.pendiente: 'EN PROCESO',
      EstadoPago.autorizado: 'EN PROCESO',
      EstadoPago.enVerificacion: 'EN PROCESO',
      EstadoPago.capturado: 'PAGADO',
      EstadoPago.conciliado: 'PAGADO',
      EstadoPago.conDiferencia: 'EN REVISIÓN',
      EstadoPago.rechazado: 'RECHAZADO',
      EstadoPago.reversado: 'REVERSADO',
      EstadoPago.desconocido: 'POR CONFIRMAR',
    };

    test('la tabla cubre todos los estados', () => expect(esperado.keys.toSet(), EstadoPago.values.toSet()));

    for (final estado in EstadoPago.values) {
      testWidgets('${estado.codigo}: estampa "${esperado[estado]}", decorativa, en el talón', (tester) async {
        usarPantallaTelefono(tester);
        await tester.pumpWidget(MaterialApp(
          theme: AppTheme.claro(),
          home: Scaffold(
            body: ResultadoPagoView(
              pago: Pago(
                idPago: 50,
                estado: estado,
                montoCts: 100051,
                comisionCts: 3000,
                fechaHoraCreacion: DateTime(2026, 11, 27, 10, 15),
              ),
              tasa: tasa,
            ),
          ),
        ));
        await tester.pumpAndSettle();
        final c = AhorraColores.of(tester.element(find.byType(ResultadoPagoView)));
        final estampa = find.byKey(const ValueKey('estampa-estado'));
        expect(estampa, findsOneWidget);
        final texto = tester.widget<Text>(find.descendant(of: estampa, matching: find.text(esperado[estado]!)));
        final tinta = switch (estado) {
          EstadoPago.capturado || EstadoPago.conciliado => c.exito,
          EstadoPago.rechazado => c.peligro,
          _ => c.enProceso,
        };
        expect(texto.style?.color, tinta);
        // Decorativa: el título ya dice el estado al lector de pantalla.
        expect(find.ancestor(of: find.text(esperado[estado]!), matching: find.byType(ExcludeSemantics)), findsWidgets);
        // Talón con borde dentado y una sola aparición del total.
        expect(find.byWidgetPredicate((w) => w is Lamina && w.estilo == EstiloLamina.recibo), findsOneWidget);
        final total = estado == EstadoPago.rechazado || estado == EstadoPago.reversado ? 0 : 103051;
        expect(find.text(Dinero.bs(total)), findsOneWidget);
        expect(find.byType(ReglaTotal), findsOneWidget);
      });
    }

    testWidgets('línea de tiempo: asientos numerados por secuencia', (tester) async {
      usarPantallaTelefono(tester);
      await tester.pumpWidget(MaterialApp(
        theme: AppTheme.claro(),
        home: Scaffold(
          body: ResultadoPagoView(
            pago: Pago(
              idPago: 51,
              estado: EstadoPago.enVerificacion,
              montoCts: 100077,
              comisionCts: 200,
              fechaHoraCreacion: DateTime(2026, 11, 27, 10),
              historial: [
                CambioEstadoPago(
                    secuencia: 1,
                    estadoAnterior: null,
                    estadoNuevo: EstadoPago.pendiente,
                    fechaHora: DateTime(2026, 11, 27, 10),
                    actor: 'usuario'),
                CambioEstadoPago(
                    secuencia: 2,
                    estadoAnterior: EstadoPago.pendiente,
                    estadoNuevo: EstadoPago.enVerificacion,
                    fechaHora: DateTime(2026, 11, 27, 10),
                    actor: 'suiche'),
              ],
            ),
            tasa: tasa,
          ),
        ),
      ));
      await tester.pumpAndSettle();
      final linea = find.byType(LineaTiempoPago);
      expect(find.descendant(of: linea, matching: find.text('01')), findsOneWidget);
      expect(find.descendant(of: linea, matching: find.text('02')), findsOneWidget);
      expect(find.descendant(of: linea, matching: find.text('En proceso')), findsOneWidget);
    });
  });

  group('L4 · Ingreso: la tapa cerrada y el PIN', () {
    testWidgets('la cédula se escribe en la etiqueta sobre la tapa; "Continuar" invertido; sin degradado',
        (tester) async {
      usarPantallaTelefono(tester);
      await tester.pumpWidget(appDePrueba(fake: FakeApi(latencia: Duration.zero)));
      await tester.pumpAndSettle();

      expect(find.ancestor(of: find.byKey(const ValueKey('login-cedula')), matching: find.byType(TapaLibreta)),
          findsOneWidget);
      final c = AhorraColores.of(tester.element(find.byKey(const ValueKey('login-continuar'))));
      final boton = tester.widget<FilledButton>(find.byKey(const ValueKey('login-continuar')));
      expect(boton.style?.backgroundColor?.resolve(<WidgetState>{}), c.sobreTapa);
      expect(boton.style?.foregroundColor?.resolve(<WidgetState>{}), c.tapa);
      expect(find.text('Libreta de ahorro'), findsOneWidget);
      _sinDegradadoNiSombra(tester);
    });

    testWidgets('paso PIN: franja de tapa, teclas ≥ 48 dp y las casillas nunca muestran el dígito', (tester) async {
      usarPantallaTelefono(tester);
      final semantica = tester.ensureSemantics();
      await tester.pumpWidget(appDePrueba(fake: FakeApi(latencia: Duration.zero)));
      await tester.pumpAndSettle();
      await tester.enterText(find.byKey(const ValueKey('login-cedula')), '${FakeApi.cedulaDemo}');
      await tester.tap(find.byKey(const ValueKey('login-continuar')));
      await tester.pumpAndSettle();

      expect(find.byType(TapaLibreta), findsOneWidget);
      for (final k in ['pin-1', 'pin-0', 'pin-borrar']) {
        final s = tester.getSize(find.byKey(ValueKey(k)));
        expect(s.width, greaterThanOrEqualTo(48), reason: k);
        expect(s.height, greaterThanOrEqualTo(48), reason: k);
      }
      for (final d in ['1', '2', '3']) {
        await tester.tap(find.byKey(ValueKey('pin-$d')));
      }
      await tester.pump();
      expect(find.descendant(of: find.byType(PuntosPin), matching: find.byType(Text)), findsNothing);
      expect(find.bySemanticsLabel('PIN: 3 de 6 dígitos'), findsOneWidget);
      semantica.dispose();
    });
  });

  group('Transversales', () {
    testWidgets('sin rojo: el día colchón y el sello roto nunca usan Tinta Roja', (tester) async {
      await tester.pumpWidget(conTema(const Row(
        children: [
          Expanded(child: MarcaDia(etiqueta: '16', tipo: TipoMarca.colchon)),
          Expanded(child: MarcaDia(etiqueta: '17', tipo: TipoMarca.sinAporte)),
        ],
      )));
      final c = AhorraColores.of(tester.element(find.text('16')));
      for (final dia in ['16', '17']) {
        expect(tester.widget<Text>(find.text(dia)).style?.color, isNot(c.peligro));
      }
      final rojos = find.byWidgetPredicate((w) =>
          w is Container && w.decoration is BoxDecoration && (w.decoration! as BoxDecoration).color == c.peligro);
      expect(rojos, findsNothing);
    });

    testWidgets('movimiento reducido: la estampa aparece en su estado final y "Pasar página" no desplaza',
        (tester) async {
      await tester.pumpWidget(MediaQuery(
        data: const MediaQueryData(disableAnimations: true),
        child: conTema(const SelloRectangular(titulo: 'Sellado', detalle: '\$50,00 - 15 mar')),
      ));
      expect(find.descendant(of: find.byType(Estampar), matching: find.byType(Opacity)), findsNothing);
      expect(find.text('SELLADO'), findsOneWidget);

      await tester.pumpWidget(MediaQuery(
        data: const MediaQueryData(disableAnimations: true),
        child: MaterialApp(
          theme: AppTheme.claro(),
          home: Builder(
            builder: (context) => const PasarPagina().buildTransitions<void>(
              MaterialPageRoute<void>(builder: (_) => const SizedBox()),
              context,
              const AlwaysStoppedAnimation(0.3),
              const AlwaysStoppedAnimation(0),
              const Text('hoja nueva'),
            ),
          ),
        ),
      ));
      expect(find.text('hoja nueva'), findsOneWidget);
      expect(find.ancestor(of: find.text('hoja nueva'), matching: find.byType(SlideTransition)), findsNothing);
      // Ronda 2 (E-1): «Pasar página» solo rige en web/escritorio. En Android la ruta anfitriona usa
      // ahora el builder del SDK (FadeForwards, con su SlideTransition), así que la aserción se evalúa
      // en Windows, donde la ruta anfitriona también es «Pasar página». La aserción no cambia.
    }, variant: TargetPlatformVariant.only(TargetPlatform.windows));

    testWidgets('con movimiento: la estampa se estampa (aparece en 240 ms) y se asienta', (tester) async {
      await tester.pumpWidget(conTema(const SelloRectangular(titulo: 'Sellado', detalle: '\$50,00 - 15 mar')));
      expect(find.descendant(of: find.byType(Estampar), matching: find.byType(Opacity)), findsOneWidget);
      await tester.pumpAndSettle();
      expect(tester.widget<Opacity>(find.descendant(of: find.byType(Estampar), matching: find.byType(Opacity))).opacity, 1);
    });

    testWidgets('texto a 1,3× en 360×800: Inicio, Cofre y Espejo sin desbordes', (tester) async {
      usarPantallaTelefono(tester);
      _texto130(tester);
      await _entrar(tester, FakeApi(latencia: Duration.zero));
      expect(tester.takeException(), isNull, reason: 'Inicio');
      await tester.scrollUntilVisible(find.byType(ReglaTotal), 300);
      await tester.pumpAndSettle();
      expect(tester.takeException(), isNull, reason: 'Inicio abajo');

      await _irA(tester, 'Cofre');
      expect(tester.takeException(), isNull, reason: 'Cofre');
      await tester.scrollUntilVisible(find.text('Asientos del cofre'), 300);
      await tester.pumpAndSettle();
      expect(tester.takeException(), isNull, reason: 'Cofre asientos');

      final espejo = find.text('Espejo de Impacto');
      await tester.ensureVisible(espejo);
      await tester.pumpAndSettle();
      await tester.tap(espejo);
      await tester.pumpAndSettle();
      expect(find.byKey(const ValueKey('espejo-frase')), findsOneWidget);
      expect(tester.takeException(), isNull, reason: 'Espejo');
    });
  });
}
