import 'package:ahorra_mas_app/app/app.dart';
import 'package:ahorra_mas_app/core/api/api_exception.dart';
import 'package:ahorra_mas_app/core/config/app_config.dart';
import 'package:ahorra_mas_app/core/di/providers.dart';
import 'package:ahorra_mas_app/core/money/dinero.dart';
import 'package:ahorra_mas_app/core/storage/almacen_seguro.dart';
import 'package:ahorra_mas_app/core/theme/app_theme.dart';
import 'package:ahorra_mas_app/core/widgets/dinero_widgets.dart';
import 'package:ahorra_mas_app/fake/fake_api.dart';
import 'package:ahorra_mas_app/features/auth/domain/auth_models.dart';
import 'package:ahorra_mas_app/features/consolidacion/domain/consolidacion_models.dart';
import 'package:ahorra_mas_app/features/consolidacion/presentation/consolidacion_providers.dart';
import 'package:ahorra_mas_app/features/pagos/domain/pagos_models.dart';
import 'package:ahorra_mas_app/features/pagos/domain/pagos_repository.dart';
import 'package:ahorra_mas_app/features/pagos/presentation/pagar_screen.dart';
import 'package:ahorra_mas_app/features/pagos/presentation/pago_tdc_flow_screen.dart';
import 'package:ahorra_mas_app/features/pagos/presentation/resultado_pago.dart';
import 'package:flutter/material.dart';
import 'package:flutter/rendering.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:intl/date_symbol_data_local.dart';

import 'helpers.dart';

/// R1 del ciclo 2026-11-27-ui: Dos Monedas en pagos y lo debitado según el estado (R-17).

final _tasa = Tasa(fecha: DateTime(2026, 11, 27), valorBsX10000: 4987321);

Widget _vista(Pago pago, {Tasa? tasa}) => MaterialApp(
      theme: AppTheme.claro(),
      home: Scaffold(body: ResultadoPagoView(pago: pago, tasa: tasa)),
    );

Pago _pago(EstadoPago estado, {int montoCts = 100051, int comisionCts = 3000}) => Pago(
      idPago: 40,
      estado: estado,
      montoCts: montoCts,
      comisionCts: comisionCts,
      motivoRechazo: estado == EstadoPago.rechazado ? 'Fondos insuficientes en la cuenta de origen.' : null,
      fechaHoraCreacion: DateTime(2026, 11, 27, 10, 15),
    );

/// Repositorio de pagos que delega en la API falsa, pero el primer `pagar` falla por red
/// (como un timeout) y registra cada `Idempotency-Key` recibida.
class _PagosConFalloDeRed implements PagosRepository {
  _PagosConFalloDeRed(this._fake);

  final FakeApi _fake;
  final claves = <String>[];
  int fallosRestantes = 1;

  @override
  Future<Pago> pagar(SolicitudPagoTdc s, {required String idempotencyKey, required String stepUp}) async {
    claves.add(idempotencyKey);
    if (fallosRestantes-- > 0) throw const ApiException.red();
    return _fake.pagar(s, idempotencyKey: idempotencyKey, stepUp: stepUp);
  }

  @override
  Future<Beneficiario> beneficiario(int idTarjeta) => _fake.beneficiario(idTarjeta);
  @override
  Future<Cotizacion> cotizacion(int montoCts) => _fake.cotizacion(montoCts);
  @override
  Future<List<CuentaOrigen>> cuentasOrigen() => _fake.cuentasOrigen();
  @override
  Future<Limites> limites() => _fake.limites();
  @override
  Future<Pago> pago(int idPago) => _fake.pago(idPago);
  @override
  Future<List<Pago>> pagos() => _fake.pagos();
  @override
  Future<List<Tarjeta>> tarjetas() => _fake.tarjetas();
}

void main() {
  setUpAll(() => initializeDateFormatting('es'));

  group('Resultado del pago: lo debitado sale del estado (R-17)', () {
    for (final estado in [EstadoPago.rechazado, EstadoPago.reversado]) {
      testWidgets('${estado.codigo}: total debitado Bs 0,00 y la comisión no se cobró', (tester) async {
        usarPantallaTelefono(tester);
        await tester.pumpWidget(_vista(_pago(estado), tasa: _tasa));

        expect(find.text('Total debitado'), findsOneWidget);
        expect(find.text('Bs 0,00'), findsOneWidget);
        expect(find.text('≈ \$0,00'), findsOneWidget);
        expect(find.text('No se cobró'), findsOneWidget);
        // Ronda 2 (E-7): el valor hipotético lleva su par en USD (Dos Monedas). Texto exacto.
        expect(find.text('(habría sido ${Dinero.bs(3000)} ${Equivalencia.usdDeBs(3000, _tasa.valorBsX10000)})'),
            findsOneWidget);
        // Nunca "monto + comisión" como si se hubiera debitado.
        expect(find.text(Dinero.bs(100051 + 3000)), findsNothing);
        expect(find.text(Dinero.bs(3000)), findsNothing);
        expect(find.text('Total a debitar'), findsNothing);
      });
    }

    testWidgets('CAPTURADO: total debitado = monto + comisión, con su equivalencia en USD', (tester) async {
      usarPantallaTelefono(tester);
      await tester.pumpWidget(_vista(_pago(EstadoPago.capturado), tasa: _tasa));

      expect(find.text('Total debitado'), findsOneWidget);
      expect(find.text(Dinero.bs(103051)), findsOneWidget);
      expect(find.text('≈ ${Dinero.usd(Dinero.bsAUsd(103051, _tasa.valorBsX10000))}'), findsOneWidget);
      expect(find.text('No se cobró'), findsNothing);
    });

    // R0-6 (C2-07): EN_VERIFICACION puede pasar a CAPTURADO (EstadoPago.java:21) y el débito pudo
    // ocurrir; no se afirma «a debitar». Aserción más estricta: ningún «Total a debitar».
    testWidgets('EN_VERIFICACION: "Total de la operación" (en proceso, sin afirmar el débito ni fallido)', (tester) async {
      usarPantallaTelefono(tester);
      await tester.pumpWidget(_vista(_pago(EstadoPago.enVerificacion, montoCts: 100077, comisionCts: 200), tasa: _tasa));

      expect(find.text('Total de la operación'), findsOneWidget);
      expect(find.text('Total a debitar'), findsNothing);
      expect(find.text('Total debitado'), findsNothing);
      expect(find.text(Dinero.bs(100277)), findsOneWidget);
      expect(find.byIcon(Icons.cancel), findsNothing);
    });
  });

  group('Dos Monedas en el resultado', () {
    testWidgets('la equivalencia en USD es la conversión entera HALF_UP de Dinero, con la tasa fechada',
        (tester) async {
      usarPantallaTelefono(tester);
      await tester.pumpWidget(_vista(_pago(EstadoPago.enVerificacion, montoCts: 100077, comisionCts: 3000), tasa: _tasa));

      // 100077 × 10⁴ / 4987321 = 200,66… ⇒ 201 céntimos ⇒ $2,01 (sin double).
      expect(Dinero.bsAUsd(100077, 4987321), 201);
      expect(find.text('≈ ${Dinero.usd(Dinero.bsAUsd(100077, 4987321))}'), findsOneWidget);
      // La tasa de la vista va con su fecha (píldora BCV).
      expect(find.textContaining('Tasa BCV 27 nov'), findsOneWidget);
    });

    test('Equivalencia redondea medio céntimo hacia arriba con aritmética entera', () {
      // 1 céntimo de Bs a 2 Bs/USD = 0,5 céntimos de USD ⇒ HALF_UP ⇒ 1 céntimo.
      expect(Equivalencia.usdDeBs(1, 20000), '≈ \$0,01');
      expect(Equivalencia.usdDeBs(100077, 4987321, fechaTasa: DateTime(2026, 11, 27), rotular: true),
          '≈ \$2,01 a tasa BCV 27 nov');
      expect(Equivalencia.bsDeUsd(240, 4987321), '≈ ${Dinero.bs(Dinero.usdABs(240, 4987321))}');
      expect(Equivalencia.usdDeBs(100, null), isNull);
      expect(Equivalencia.usdDeBs(100, 0), isNull);
    });

    testWidgets('sin tasa (proveedor en error): solo Bs y el aviso; ningún "\$"', (tester) async {
      usarPantallaTelefono(tester);
      final fake = FakeApi(latencia: Duration.zero);
      await tester.pumpWidget(ProviderScope(
        retry: (_, _) => null,
        overrides: [
          appConfigProvider.overrideWithValue(const AppConfig(apiBaseUrl: 'http://test/api/v1', fakeApi: true)),
          fakeApiProvider.overrideWithValue(fake),
          almacenSeguroProvider.overrideWithValue(AlmacenEnMemoria()),
          tasaHoyProvider.overrideWith((ref) => Future<Tasa>.error(const ApiException.red())),
        ],
        child: MaterialApp(
          theme: AppTheme.claro(),
          home: ResultadoPagoScreen(idPago: 999999, pagoInicial: _pago(EstadoPago.capturado)),
        ),
      ));
      await tester.pumpAndSettle();

      expect(find.text(Dinero.bs(103051)), findsOneWidget);
      expect(find.text(Equivalencia.noDisponible), findsOneWidget);
      expect(find.textContaining('\$'), findsNothing);
    });
  });

  testWidgets('flujo: error de red reintentable es "en proceso" (sin rojo) y reintenta con la MISMA clave',
      (tester) async {
    usarPantallaTelefono(tester);
    final fake = FakeApi(latencia: Duration.zero);
    final repo = _PagosConFalloDeRed(fake);
    await tester.pumpWidget(ProviderScope(
      retry: (_, _) => null,
      overrides: [
        appConfigProvider.overrideWithValue(const AppConfig(apiBaseUrl: 'http://test/api/v1', fakeApi: true)),
        fakeApiProvider.overrideWithValue(fake),
        almacenSeguroProvider.overrideWithValue(AlmacenEnMemoria()),
        pagosRepositoryProvider.overrideWithValue(repo),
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

    await tester.tap(find.descendant(of: find.byType(NavigationBar), matching: find.text('Pagar')));
    await tester.pumpAndSettle();
    // Pagar muestra la tasa BCV con su fecha (Dos Monedas en la vista).
    expect(find.textContaining('Tasa BCV'), findsOneWidget);
    await tester.ensureVisible(find.byKey(const ValueKey('pagar-4')));
    await tester.pumpAndSettle();
    await tester.tap(find.byKey(const ValueKey('pagar-4')));
    await tester.pumpAndSettle();

    await tester.tap(find.text('Cuenta de origen (Bs)'));
    await tester.pumpAndSettle();
    await tester.tap(find.textContaining('Nómina').last);
    await tester.pumpAndSettle();
    await tester.enterText(find.widgetWithText(TextFormField, 'Monto a pagar'), '1.000,77');
    await tester.tap(find.text('Ver comisión'));
    await tester.pumpAndSettle();
    final cot = await fake.cotizacion(100077);
    // Cotización con su par en USD a la tasa del día.
    expect(find.text('≈ ${Dinero.usd(Dinero.bsAUsd(cot.totalCts, FakeApi.tasaBase))}'), findsWidgets);
    await tester.ensureVisible(find.text('Continuar'));
    await tester.pumpAndSettle();
    await tester.tap(find.text('Continuar'));
    await tester.pumpAndSettle();
    await tester.tap(find.byType(CheckboxListTile));
    await tester.pumpAndSettle();
    await tester.ensureVisible(find.text('Es correcto'));
    await tester.pumpAndSettle();
    await tester.tap(find.text('Es correcto'));
    await tester.pumpAndSettle();

    await tester.ensureVisible(find.byKey(const ValueKey('btn-pagar')));
    await tester.pumpAndSettle();
    await tester.tap(find.byKey(const ValueKey('btn-pagar')));
    await tester.pumpAndSettle();
    await tester.tap(find.text('Usar'));
    await tester.enterText(find.byKey(const ValueKey('stepup-pin')), FakeApi.pinDemo);
    await tester.tap(find.byKey(const ValueKey('stepup-confirmar')));
    await tester.pumpAndSettle();

    // Primer envío: falla por red ⇒ aviso neutro "en proceso", anunciado y sin el color de error.
    final aviso = find.byKey(const ValueKey('aviso-reintentable'));
    expect(aviso, findsOneWidget);
    expect(find.textContaining('Puedes reintentar con seguridad'), findsOneWidget);
    final contexto = tester.element(aviso);
    final error = Theme.of(contexto).colorScheme.error;
    final texto = tester.widget<Text>(find.descendant(of: aviso, matching: find.byType(Text)));
    expect(texto.style?.color, isNot(error));
    final caja = tester.widget<Container>(aviso).decoration! as BoxDecoration;
    expect(caja.color, isNot(error));
    expect(find.descendant(of: aviso, matching: find.byIcon(Icons.schedule)), findsOneWidget);
    expect(
      find.ancestor(of: aviso, matching: find.byWidgetPredicate((w) => w is Semantics && w.properties.liveRegion == true)),
      findsWidgets,
    );

    // Reintento: mismo intento ⇒ misma Idempotency-Key.
    await tester.ensureVisible(find.byKey(const ValueKey('btn-pagar')));
    await tester.pumpAndSettle();
    await tester.tap(find.byKey(const ValueKey('btn-pagar')));
    await tester.pumpAndSettle();
    expect(repo.claves, hasLength(2));
    expect(repo.claves[1], repo.claves[0]);
    expect(find.text('Pago en proceso'), findsOneWidget);
  });

  // ---------------------------------------------------------------------------------------------
  // Ronda 2 (Fase E) del ciclo 2026-11-27-ui: E-1, E-2, E-3, E-6 y E-7.
  // ---------------------------------------------------------------------------------------------

  group('E-1 · rótulo del total por estado (R-14, R-17): CON_DIFERENCIA ya debitó', () {
    // Rótulo y total esperados para los 9 valores de EstadoPago (monto 100051, comisión 3000).
    const esperado = <EstadoPago, (String, int)>{
      EstadoPago.pendiente: ('Total a debitar', 103051),
      EstadoPago.autorizado: ('Total a debitar', 103051),
      EstadoPago.enVerificacion: ('Total de la operación', 103051), // R0-6
      EstadoPago.capturado: ('Total debitado', 103051),
      EstadoPago.conciliado: ('Total debitado', 103051),
      EstadoPago.conDiferencia: ('Total debitado (en revisión)', 103051),
      EstadoPago.desconocido: ('Total de la operación', 103051),
      EstadoPago.rechazado: ('Total debitado', 0),
      EstadoPago.reversado: ('Total debitado', 0),
    };

    test('la tabla cubre todos los estados', () => expect(esperado.keys.toSet(), EstadoPago.values.toSet()));

    for (final estado in EstadoPago.values) {
      testWidgets('${estado.codigo}: "${esperado[estado]!.$1}" ${Dinero.bs(esperado[estado]!.$2)}', (tester) async {
        usarPantallaTelefono(tester);
        await tester.pumpWidget(_vista(_pago(estado), tasa: _tasa));
        final (rotulo, totalCts) = esperado[estado]!;

        final fila = find.ancestor(of: find.text(rotulo), matching: find.byType(Row)).first;
        expect(find.text(rotulo), findsOneWidget);
        expect(find.descendant(of: fila, matching: find.text(Dinero.bs(totalCts))), findsOneWidget);
        if (estado == EstadoPago.conDiferencia) expect(find.text('Total a debitar'), findsNothing);
        if (totalCts == 0) {
          expect(find.text('No se cobró'), findsOneWidget);
          expect(find.text(Dinero.bs(103051)), findsNothing);
        } else {
          expect(find.text('No se cobró'), findsNothing);
        }
      });
    }

    testWidgets('CON_DIFERENCIA → REVERSADO en la misma vista: pasa a Bs 0,00 y "No se cobró"', (tester) async {
      usarPantallaTelefono(tester);
      await tester.pumpWidget(_vista(_pago(EstadoPago.conDiferencia), tasa: _tasa));
      expect(find.text('Total debitado (en revisión)'), findsOneWidget);
      expect(find.text(Dinero.bs(103051)), findsOneWidget);
      expect(find.text('No se cobró'), findsNothing);

      await tester.pumpWidget(_vista(_pago(EstadoPago.reversado), tasa: _tasa));
      expect(find.text('Total debitado (en revisión)'), findsNothing);
      expect(find.text('Total debitado'), findsOneWidget);
      expect(find.text('Bs 0,00'), findsOneWidget);
      expect(find.text('No se cobró'), findsOneWidget);
      expect(find.text(Dinero.bs(103051)), findsNothing);
    });
  });

  group('E-2 · Resultado: la fecha completa de la tasa, que no es la del pago', () {
    Pago delTrece() => Pago(
          idPago: 41,
          estado: EstadoPago.capturado,
          montoCts: 100051,
          comisionCts: 3000,
          fechaHoraCreacion: DateTime(2026, 11, 13, 9, 30),
        );

    testWidgets('pago del 13/11 con tasa del 27/11: la rúbrica lo aclara', (tester) async {
      usarPantallaTelefono(tester);
      await tester.pumpWidget(_vista(delTrece(), tasa: _tasa));
      expect(find.textContaining('no la del pago'), findsOneWidget);
      expect(find.textContaining('a tasa BCV 27 nov'), findsOneWidget);
      // La píldora sigue siendo la única "Tasa BCV" con mayúscula (no se duplica).
      expect(find.textContaining('Tasa BCV 27 nov'), findsOneWidget);
    });

    testWidgets('a 360×800 con texto 1,3× la rúbrica envuelve y conserva "27 nov" completo', (tester) async {
      usarPantallaTelefono(tester);
      tester.platformDispatcher.textScaleFactorTestValue = 1.3;
      addTearDown(tester.platformDispatcher.clearTextScaleFactorTestValue);
      await tester.pumpWidget(_vista(delTrece(), tasa: _tasa));
      expect(tester.takeException(), isNull);

      final p = tester.renderObject<RenderParagraph>(find.byKey(const ValueKey('resultado-rubrica-tasa')));
      expect(p.textScaler.scale(10), closeTo(13, 0.001)); // escala 1,3× aplicada de verdad
      expect(p.didExceedMaxLines, isFalse);
      expect(p.text.toPlainText(), contains('a tasa BCV 27 nov'));
      expect(p.text.toPlainText(), contains('no la del pago'));
    });

    testWidgets('sin tasa: no hay rúbrica y se ve "Equivalencia en USD no disponible"', (tester) async {
      usarPantallaTelefono(tester);
      await tester.pumpWidget(_vista(delTrece()));
      expect(find.byKey(const ValueKey('resultado-rubrica-tasa')), findsNothing);
      expect(find.textContaining('no la del pago'), findsNothing);
      expect(find.text(Equivalencia.noDisponible), findsOneWidget);
      expect(find.textContaining('\$'), findsNothing);
    });
  });

  group('E-3 · flujo: toda cifra "≈ \$" de los pasos 1–2 tiene su fecha en la vista', () {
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

    Widget flujo(FakeApi fake, {bool tasaEnError = false}) => ProviderScope(
          retry: (_, _) => null,
          overrides: [
            appConfigProvider.overrideWithValue(const AppConfig(apiBaseUrl: 'http://test/api/v1', fakeApi: true)),
            fakeApiProvider.overrideWithValue(fake),
            almacenSeguroProvider.overrideWithValue(AlmacenEnMemoria()),
            if (tasaEnError) tasaHoyProvider.overrideWith((ref) => Future<Tasa>.error(const ApiException.red())),
          ],
          child: MaterialApp(theme: AppTheme.claro(), home: const PagoTdcFlowScreen()),
        );

    Future<void> elegirTarjeta(WidgetTester tester) async {
      await tester.tap(find.byIcon(Icons.credit_card).first);
      await tester.pumpAndSettle();
    }

    /// Contenido del paso 2 (el formulario de origen y monto).
    Finder enPaso2(Finder f) => find.descendant(of: find.byType(Form), matching: f);

    testWidgets('con tasa: rúbrica con fecha en el paso 1 y en el paso 2, antes de "Ver comisión"', (tester) async {
      usarPantallaTelefono(tester);
      await tester.pumpWidget(flujo(await logueado()));
      await tester.pumpAndSettle();

      // Paso 1: las tarjetas muestran "≈ $" y la vista lleva la fecha.
      expect(find.textContaining('≈ \$'), findsWidgets);
      expect(find.textContaining('a tasa BCV 27 nov'), findsOneWidget);

      await elegirTarjeta(tester);
      expect(find.text('Ver comisión'), findsOneWidget);
      expect(find.text('Total a debitar'), findsNothing);
      expect(enPaso2(find.textContaining('a tasa BCV 27 nov')), findsOneWidget);
      expect(enPaso2(find.textContaining('≈ \$')), findsWidgets); // chips Mínimo/Total
      expect(find.textContaining('Total a debitar'), findsNothing);
    });

    testWidgets('con la tasa en error: los pasos 1–2 avisan y no muestran ningún "\$"', (tester) async {
      usarPantallaTelefono(tester);
      await tester.pumpWidget(flujo(await logueado(), tasaEnError: true));
      await tester.pumpAndSettle();
      expect(find.text(Equivalencia.noDisponible), findsOneWidget);
      expect(find.textContaining('\$'), findsNothing);

      await elegirTarjeta(tester);
      expect(enPaso2(find.text(Equivalencia.noDisponible)), findsOneWidget);
      expect(find.textContaining('\$'), findsNothing);

      // Tampoco al escribir el monto: sin tasa no se inventa equivalencia.
      await tester.enterText(find.widgetWithText(TextFormField, 'Monto a pagar'), '1.000,77');
      await tester.pump();
      expect(find.textContaining('\$'), findsNothing);
    });

    testWidgets('el campo de monto devuelve la equivalencia en vivo con su fecha', (tester) async {
      usarPantallaTelefono(tester);
      await tester.pumpWidget(flujo(await logueado()));
      await tester.pumpAndSettle();
      await elegirTarjeta(tester);

      await tester.enterText(find.widgetWithText(TextFormField, 'Monto a pagar'), '1.000,77');
      await tester.pump();
      expect(Dinero.bsAUsd(100077, FakeApi.tasaBase), 201);
      expect(find.text('≈ \$2,01 a tasa BCV 27 nov'), findsOneWidget);
    });

    testWidgets('a 1,3× la rúbrica del paso 2 envuelve y no excede sus líneas', (tester) async {
      usarPantallaTelefono(tester);
      tester.platformDispatcher.textScaleFactorTestValue = 1.3;
      addTearDown(tester.platformDispatcher.clearTextScaleFactorTestValue);
      await tester.pumpWidget(flujo(await logueado()));
      await tester.pumpAndSettle();
      await elegirTarjeta(tester);
      expect(tester.takeException(), isNull);

      final rubrica = enPaso2(find.textContaining('Montos en Bs; equivalencia en USD'));
      final p = tester.renderObject<RenderParagraph>(rubrica);
      expect(p.textScaler.scale(10), closeTo(13, 0.001)); // escala 1,3× aplicada de verdad
      expect(p.didExceedMaxLines, isFalse);
      expect(p.text.toPlainText(), contains('a tasa BCV 27 nov'));
    });
  });

  testWidgets('E-6 · avanzar el reloj demo refresca la tasa de Pagar sin arrastrar (y E-7: límite con "≈" en ambas)',
      (tester) async {
    usarPantallaTelefono(tester);
    final fake = FakeApi(latencia: Duration.zero, ahora: DateTime(2026, 11, 27, 10));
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

    Future<void> irA(String pestana) async {
      await tester.tap(find.descendant(of: find.byType(NavigationBar), matching: find.text(pestana)));
      await tester.pumpAndSettle();
    }

    await irA('Pagar');
    expect(find.textContaining('Tasa BCV 27 nov'), findsOneWidget); // píldora
    // E-7 (4): las dos cifras del límite son equivalencias y ambas llevan "≈".
    expect(find.textContaining(RegExp(r'^≈ \$\S+ de ≈ \$\S+$')), findsOneWidget);
    expect(find.descendant(of: find.byKey(const ValueKey('pagar-rubrica-tasa')), matching: find.textContaining('a tasa BCV 27 nov')),
        findsOneWidget); // rúbrica de la vista, bajo la píldora

    await irA('Más');
    await tester.tap(find.text('Perfil y seguridad'));
    await tester.pumpAndSettle();
    final avanzar = find.text('Modo demo: avanzar el reloj 1 día');
    await tester.ensureVisible(avanzar);
    await tester.pumpAndSettle();
    await tester.tap(avanzar);
    await tester.pumpAndSettle();
    await tester.tap(find.byTooltip('Atrás').last);
    await tester.pumpAndSettle();

    // Pagar sigue vivo en el shell (indexedStack): sin arrastrar para refrescar, ya muestra el día nuevo.
    await irA('Pagar');
    expect(find.textContaining('a tasa BCV 28 nov'), findsOneWidget);
    expect(find.textContaining('Tasa BCV 28 nov'), findsOneWidget);
    expect(find.textContaining('a tasa BCV 27 nov'), findsNothing);
    expect(find.textContaining('Tasa BCV 27 nov'), findsNothing);
  });

  testWidgets('C-03/C-04 · Pagar a 360×800 y 1,3×: la rúbrica bajo la píldora conserva la fecha completa',
      (tester) async {
    usarPantallaTelefono(tester);
    tester.platformDispatcher.textScaleFactorTestValue = 1.3;
    addTearDown(tester.platformDispatcher.clearTextScaleFactorTestValue);
    final fake = FakeApi(latencia: Duration.zero, ahora: DateTime(2026, 11, 27, 10));
    await fake.login(
      nacionalidadDoc: 'V',
      cedula: FakeApi.cedulaDemo,
      pin: FakeApi.pinDemo,
      dispositivo: const DispositivoInfo(huella: 'prueba', plataforma: 'Android', modelo: 'X'),
    );
    await tester.pumpWidget(ProviderScope(
      retry: (_, _) => null,
      overrides: [
        appConfigProvider.overrideWithValue(const AppConfig(apiBaseUrl: 'http://test/api/v1', fakeApi: true)),
        fakeApiProvider.overrideWithValue(fake),
        almacenSeguroProvider.overrideWithValue(AlmacenEnMemoria()),
      ],
      child: MaterialApp(theme: AppTheme.claro(), home: const PagarScreen()),
    ));
    await tester.pumpAndSettle();
    expect(tester.takeException(), isNull);

    final p = tester.renderObject<RenderParagraph>(find.byKey(const ValueKey('pagar-rubrica-tasa')));
    expect(p.textScaler.scale(10), closeTo(13, 0.001));
    expect(p.didExceedMaxLines, isFalse);
    expect(p.text.toPlainText(), contains('a tasa BCV 27 nov'));
    expect(p.text.toPlainText(), contains('no la de cada pago'));
    // Está en la primera pantalla, junto a las primeras cifras "≈ $" (límite diario).
    expect(tester.getBottomLeft(find.byKey(const ValueKey('pagar-rubrica-tasa'))).dy,
        lessThan(tester.getTopLeft(find.textContaining(RegExp(r'^≈ \$\S+ de ≈ \$'))).dy));
  });

  group('E-7 · el valor hipotético de la comisión no cobrada va en Bs y USD', () {
    testWidgets('rechazado con tasa: "(habría sido Bs 30,00 ≈ \$0,06)"', (tester) async {
      usarPantallaTelefono(tester);
      await tester.pumpWidget(_vista(_pago(EstadoPago.rechazado), tasa: _tasa));
      final texto = tester.widget<Text>(find.textContaining('habría sido')).data!;
      expect(Dinero.bsAUsd(3000, _tasa.valorBsX10000), 6);
      expect(texto, '(habría sido Bs 30,00 ≈ \$0,06)');
    });

    testWidgets('rechazado sin tasa: solo Bs, sin USD inventado', (tester) async {
      usarPantallaTelefono(tester);
      await tester.pumpWidget(_vista(_pago(EstadoPago.rechazado)));
      expect(find.text('(habría sido Bs 30,00)'), findsOneWidget);
      expect(find.textContaining('\$'), findsNothing);
    });
  });
  // ---------------------------------------------------------------------------------------------
  // Rebanada 0 del paquete 2026-11-27-ui-libreta: cierre de la ronda 2 (C2-01, C2-03, C2-04).
  // ---------------------------------------------------------------------------------------------

  group('R0 · cierre de la ronda 2', () {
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

    Widget flujo(FakeApi fake, {bool tasaEnError = false}) => ProviderScope(
          retry: (_, _) => null,
          overrides: [
            appConfigProvider.overrideWithValue(const AppConfig(apiBaseUrl: 'http://test/api/v1', fakeApi: true)),
            fakeApiProvider.overrideWithValue(fake),
            almacenSeguroProvider.overrideWithValue(AlmacenEnMemoria()),
            if (tasaEnError) tasaHoyProvider.overrideWith((ref) => Future<Tasa>.error(const ApiException.red())),
          ],
          child: MaterialApp(theme: AppTheme.claro(), home: const PagoTdcFlowScreen()),
        );

    /// Tarjeta → origen y monto (cotizar 1.000,77) → «Continuar»: queda en el paso 3 sin confirmar.
    Future<void> hastaPaso3(WidgetTester tester) async {
      await tester.tap(find.byIcon(Icons.credit_card).first);
      await tester.pumpAndSettle();
      await tester.tap(find.text('Cuenta de origen (Bs)'));
      await tester.pumpAndSettle();
      await tester.tap(find.textContaining('Nómina').last);
      await tester.pumpAndSettle();
      await tester.enterText(find.widgetWithText(TextFormField, 'Monto a pagar'), '1.000,77');
      await tester.ensureVisible(find.text('Ver comisión'));
      await tester.pumpAndSettle();
      await tester.tap(find.text('Ver comisión'));
      await tester.pumpAndSettle();
      await tester.ensureVisible(find.text('Continuar'));
      await tester.pumpAndSettle();
      await tester.tap(find.text('Continuar'));
      await tester.pumpAndSettle();
      expect(find.text('Es correcto'), findsOneWidget); // paso 3: confirmar beneficiario
    }

    for (final escala in [1.0, 1.3]) {
      testWidgets('R0-1 (C2-01) · paso 3 a $escala×: todo «≈ \$» visible lleva su fecha en pantalla', (tester) async {
        usarPantallaTelefono(tester);
        tester.platformDispatcher.textScaleFactorTestValue = escala;
        addTearDown(tester.platformDispatcher.clearTextScaleFactorTestValue);
        await tester.pumpWidget(flujo(await logueado()));
        await tester.pumpAndSettle();
        await hastaPaso3(tester);
        expect(tester.takeException(), isNull);

        final usd = find.textContaining('≈ \$').hitTestable();
        if (usd.evaluate().isNotEmpty) {
          expect(find.textContaining('a tasa BCV 27 nov').hitTestable(), findsWidgets);
        }
        // Cada «(≈ $…)» visible (el encabezado persistente del paso 2) lleva la fecha y no excede sus líneas.
        final visibles = find.textContaining('(≈ \$').hitTestable();
        expect(visibles, findsWidgets);
        for (final e in visibles.evaluate()) {
          final p = e.renderObject! as RenderParagraph;
          expect(p.text.toPlainText(), contains('a tasa BCV 27 nov'));
          expect(p.didExceedMaxLines, isFalse);
        }
      });
    }

    testWidgets('R0-1 (C2-01) · sin tasa: en el paso 3 no se ve ningún «\$»', (tester) async {
      usarPantallaTelefono(tester);
      await tester.pumpWidget(flujo(await logueado(), tasaEnError: true));
      await tester.pumpAndSettle();
      await hastaPaso3(tester);
      expect(find.textContaining('\$').hitTestable(), findsNothing);
    });

    testWidgets('R0-3 (C2-03) · pago del 13/11 con la tasa vigente del 27/11: fecha real, nunca «de hoy»',
        (tester) async {
      usarPantallaTelefono(tester);
      await tester.pumpWidget(_vista(
        Pago(
          idPago: 42,
          estado: EstadoPago.capturado,
          montoCts: 100051,
          comisionCts: 3000,
          fechaHoraCreacion: DateTime(2026, 11, 13, 9, 30),
        ),
        tasa: _tasa,
      ));
      expect(find.textContaining('a tasa BCV 27 nov'), findsOneWidget);
      expect(find.textContaining('no la del pago'), findsOneWidget);
      expect(find.textContaining('de hoy'), findsNothing);
      expect(Equivalencia.rotulo(null), 'a tasa BCV vigente');
    });

    testWidgets('R0-4 (C2-04) · rechazo con el payload real (comisión 0): «No se cobró», Bs 0,00 y sin «habría sido»',
        (tester) async {
      usarPantallaTelefono(tester);
      await tester.pumpWidget(_vista(_pago(EstadoPago.rechazado, comisionCts: 0), tasa: _tasa));
      expect(find.text('No se cobró'), findsOneWidget);
      expect(find.text('Total debitado'), findsOneWidget);
      expect(find.text('Bs 0,00'), findsOneWidget);
      expect(find.textContaining('habría sido'), findsNothing);
    });
  });
}
