@Tags(['capturas'])
library;

import 'dart:convert';
import 'dart:math' as math;

import 'package:ahorra_mas_app/app/app.dart';
import 'package:ahorra_mas_app/core/config/app_config.dart';
import 'package:ahorra_mas_app/core/di/providers.dart';
import 'package:ahorra_mas_app/core/storage/almacen_seguro.dart';
import 'package:ahorra_mas_app/core/theme/app_theme.dart';
import 'package:ahorra_mas_app/core/widgets/libreta.dart';
import 'package:ahorra_mas_app/fake/fake_api.dart';
import 'package:ahorra_mas_app/features/auth/domain/auth_models.dart';
import 'package:ahorra_mas_app/features/cofre/domain/cofre_models.dart';
import 'package:ahorra_mas_app/features/cofre/presentation/cofre_providers.dart';
import 'package:ahorra_mas_app/features/consolidacion/domain/consolidacion_models.dart';
import 'package:ahorra_mas_app/features/consolidacion/presentation/consolidacion_providers.dart';
import 'package:ahorra_mas_app/features/pagos/domain/pagos_models.dart';
import 'package:ahorra_mas_app/features/pagos/presentation/pagos_providers.dart';
import 'package:ahorra_mas_app/features/pagos/presentation/resultado_pago.dart';
import 'package:ahorra_mas_app/features/puntos/domain/puntos.dart';
import 'package:ahorra_mas_app/features/puntos/presentation/puntos_providers.dart';
import 'package:fl_chart/fl_chart.dart';
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:intl/date_symbol_data_local.dart';

import '../widget/helpers.dart';
import 'arnes_capturas.dart';

/// Capturas de evidencia del ciclo 2026-11-27-ui (antes/después) y del paquete libreta. Bajo demanda:
///
///     flutter test --tags capturas --run-skipped --update-goldens [--dart-define=CAPTURAS_DIR=goldens-libreta]
///
/// Solo datos de la demo (María, V-12345678). El paso PIN se captura con 3 de 4 dígitos
/// (puntos rellenos, nunca los dígitos).

FakeApi _fake() => FakeApi(latencia: Duration.zero, ahora: DateTime(2026, 11, 27, 10));

Future<void> _cedula(WidgetTester tester) async {
  await tester.enterText(find.byKey(const ValueKey('login-cedula')), '${FakeApi.cedulaDemo}');
  await tester.tap(find.byKey(const ValueKey('login-continuar')));
  await tester.pumpAndSettle();
}

Future<void> _pin(WidgetTester tester, {String? capturaTrasTres}) async {
  final digitos = FakeApi.pinDemo.split('');
  for (var i = 0; i < digitos.length; i++) {
    await tester.tap(find.byKey(ValueKey('pin-${digitos[i]}')));
    await tester.pump();
    if (i == 2 && capturaTrasTres != null) await capturar(tester, capturaTrasTres);
  }
  await tester.ensureVisible(find.byKey(const ValueKey('login-entrar')));
  await tester.tap(find.byKey(const ValueKey('login-entrar')));
  await tester.pumpAndSettle();
}

Future<void> _irA(WidgetTester tester, String pestana) async {
  await tester.tap(find.descendant(of: find.byType(NavigationBar), matching: find.text(pestana)));
  await tester.pumpAndSettle();
}

Future<void> _volver(WidgetTester tester) async {
  await tester.tap(find.byTooltip('Atrás').last);
  await tester.pumpAndSettle();
}

Future<void> _tocar(WidgetTester tester, Finder f) async {
  await tester.ensureVisible(f);
  await tester.pumpAndSettle();
  await tester.tap(f);
  await tester.pumpAndSettle();
}

Future<void> _recorrido(WidgetTester tester, String sufijo) async {
  final fake = _fake();
  await tester.pumpWidget(appDePrueba(fake: fake));
  await tester.pumpAndSettle();
  await capturar(tester, '01-login-cedula-$sufijo');
  await _cedula(tester);
  await _pin(tester, capturaTrasTres: '02-login-pin-$sufijo');
  await capturar(tester, '03-inicio-$sufijo');

  // Inicio con una porción de la dona tocada.
  final dona = find.byType(PieChart);
  await tester.ensureVisible(dona);
  await tester.pumpAndSettle();
  final centro = tester.getCenter(dona);
  const radio = 66 + 18.0;
  const a = -math.pi / 2 + 0.12;
  await tester.tapAt(centro + Offset(math.cos(a) * radio, math.sin(a) * radio));
  await tester.pumpAndSettle();
  await capturar(tester, '04-inicio-porcion-$sufijo');
  await tester.tap(find.byTooltip('Cerrar detalle'));
  await tester.pumpAndSettle();

  // Cofre y sus engranajes.
  await _irA(tester, 'Cofre');
  await capturar(tester, '05-cofre-$sufijo');
  await _tocar(tester, find.text('Viaje en marzo').first);
  await capturar(tester, '06-meta-detalle-$sufijo');
  await _volver(tester);
  await _tocar(tester, find.textContaining('días de racha').first);
  await capturar(tester, '07-racha-$sufijo');
  await _volver(tester);
  await _tocar(tester, find.text('Espejo de Impacto').first);
  await capturar(tester, '08-espejo-$sufijo');
  await _volver(tester);

  // Pagar → flujo hasta el paso 4 → resultado en proceso.
  await _irA(tester, 'Pagar');
  await capturar(tester, '09-pagar-$sufijo');
  await _tocar(tester, find.byKey(const ValueKey('pagar-4')));
  await tester.tap(find.text('Cuenta de origen (Bs)'));
  await tester.pumpAndSettle();
  await tester.tap(find.textContaining('Nómina').last);
  await tester.pumpAndSettle();
  await tester.enterText(find.widgetWithText(TextFormField, 'Monto a pagar'), '1.000,77');
  await tester.pump();
  // Ronda 2 (E-9): paso 2 antes de cotizar, con la rúbrica de la tasa y la equivalencia en vivo.
  await capturar(tester, 'pago-paso2-$sufijo');
  await _tocar(tester, find.text('Ver comisión'));
  await _tocar(tester, find.text('Continuar'));
  await tester.tap(find.byType(CheckboxListTile));
  await tester.pumpAndSettle();
  await _tocar(tester, find.text('Es correcto'));
  await capturar(tester, '10-pago-paso4-$sufijo');
  await _tocar(tester, find.byKey(const ValueKey('btn-pagar')));
  await tester.tap(find.text('Usar'));
  await tester.enterText(find.byKey(const ValueKey('stepup-pin')), FakeApi.pinDemo);
  await tester.tap(find.byKey(const ValueKey('stepup-confirmar')));
  await tester.pumpAndSettle();
  await capturar(tester, '11-resultado-en-verificacion-$sufijo');
  await tester.scrollUntilVisible(find.text('Listo'), 300);
  await _tocar(tester, find.text('Listo'));

  // Puntos y Más → asistente con recomendación.
  await _irA(tester, 'Puntos');
  await capturar(tester, '13-puntos-$sufijo');
  await _irA(tester, 'Más');
  await capturar(tester, '15-mas-$sufijo');
  await tester.tap(find.text('Asistente IA'));
  await tester.pumpAndSettle();
  await tester.tap(find.text('Ver mi recomendación'));
  await tester.pumpAndSettle();
  await tester.scrollUntilVisible(find.text('Perfil conservador'), 300);
  await capturar(tester, '14-asistente-$sufijo');
}

/// Resultado RECHAZADO como lo abre la app (pantalla de detalle con la API falsa).
Widget _resultadoRechazado(FakeApi fake) => _resultado(
      fake,
      Pago(
        idPago: 999999,
        estado: EstadoPago.rechazado,
        montoCts: 100051,
        comisionCts: 3000,
        motivoRechazo: 'Fondos insuficientes en la cuenta de origen.',
        fechaHoraCreacion: DateTime(2026, 11, 27, 10, 15),
        historial: [
          CambioEstadoPago(
              secuencia: 1,
              estadoAnterior: null,
              estadoNuevo: EstadoPago.pendiente,
              fechaHora: DateTime(2026, 11, 27, 10, 15),
              actor: 'usuario'),
          CambioEstadoPago(
              secuencia: 2,
              estadoAnterior: EstadoPago.pendiente,
              estadoNuevo: EstadoPago.rechazado,
              fechaHora: DateTime(2026, 11, 27, 10, 15),
              actor: 'suiche'),
        ],
      ),
    );

/// Ronda 2 (E-9): pago aplicado de otro día (13 nov) visto con la tasa de hoy (27 nov).
Pago _capturadoDelTrece() => Pago(
      idPago: 999998,
      estado: EstadoPago.capturado,
      montoCts: 100051,
      comisionCts: 3000,
      referenciaSuiche: 'S7B-DEMO-0013',
      codigoAutorizacion: 'AUT013',
      esPuntual: true,
      fechaHoraCreacion: DateTime(2026, 11, 13, 9, 30),
      mensaje: 'Pago aplicado a tu TDC terminada en 7781',
    );

/// Pantalla de resultado como la abre la app, con la API falsa.
Widget _resultado(FakeApi fake, Pago pago) => ProviderScope(
      retry: (_, _) => null,
      overrides: [
        appConfigProvider.overrideWithValue(const AppConfig(apiBaseUrl: 'http://test/api/v1', fakeApi: true)),
        fakeApiProvider.overrideWithValue(fake),
        almacenSeguroProvider.overrideWithValue(AlmacenEnMemoria()),
      ],
      child: MaterialApp(
        debugShowCheckedModeBanner: false,
        theme: AppTheme.claro(),
        darkTheme: AppTheme.oscuro(),
        home: ResultadoPagoScreen(idPago: pago.idPago, pagoInicial: pago),
      ),
    );

Future<void> _inicioYPagar(WidgetTester tester, String sufijo) async {
  await tester.pumpWidget(appDePrueba(fake: _fake()));
  await tester.pumpAndSettle();
  await _cedula(tester);
  await _pin(tester);
  await capturar(tester, 'inicio-$sufijo');
  await _irA(tester, 'Pagar');
  await capturar(tester, 'pagar-$sufijo');
}

void main() {
  setUpAll(() async {
    await initializeDateFormatting('es');
    await cargarFuentesReales();
  });

  testWidgets('capturas 360×800 claro', (tester) async {
    configurarVista(tester);
    await _recorrido(tester, 'claro');
  });

  testWidgets('capturas 360×800 oscuro', (tester) async {
    configurarVista(tester, brillo: Brightness.dark);
    await _recorrido(tester, 'oscuro');
  });

  for (final brillo in Brightness.values) {
    final sufijo = brillo == Brightness.light ? 'claro' : 'oscuro';
    testWidgets('captura resultado RECHAZADO $sufijo', (tester) async {
      configurarVista(tester, brillo: brillo);
      await tester.pumpWidget(_resultadoRechazado(_fake()));
      await tester.pumpAndSettle();
      await capturar(tester, '12-resultado-rechazado-$sufijo');
    });
  }

  testWidgets('capturas 1280×800 (tableta/web)', (tester) async {
    configurarVista(tester, ancho: 1280, alto: 800);
    await _inicioYPagar(tester, '1280');
  });

  testWidgets('capturas 360×800 con texto a 1,3×', (tester) async {
    configurarVista(tester, escalaTexto: 1.3);
    await _inicioYPagar(tester, 'texto130');
  });

  testWidgets('captura resultado a 1,3× (ronda 2, E-9): la fecha completa en la rúbrica', (tester) async {
    configurarVista(tester, escalaTexto: 1.3);
    await tester.pumpWidget(_resultado(_fake(), _capturadoDelTrece()));
    await tester.pumpAndSettle();
    await capturar(tester, 'resultado-texto130');
  });

  // ---------------------------------------------------------------------------------------------
  // Capturas nuevas del paquete 2026-11-27-ui-libreta (se guardan con --dart-define=CAPTURAS_DIR).
  // ---------------------------------------------------------------------------------------------

  for (final brillo in Brightness.values) {
    final sufijo = brillo == Brightness.light ? 'claro' : 'oscuro';

    testWidgets('libreta: asientos del cofre, escalera del Espejo y talón pagado ($sufijo)', (tester) async {
      configurarVista(tester, brillo: brillo);
      final fake = _fake();
      await tester.pumpWidget(appDePrueba(fake: fake));
      await tester.pumpAndSettle();
      await _cedula(tester);
      await _pin(tester);
      await _irA(tester, 'Cofre');
      await tester.scrollUntilVisible(find.text('Asientos del cofre'), 200);
      await tester.drag(find.byType(Scrollable).first, const Offset(0, -260));
      await tester.pumpAndSettle();
      await capturar(tester, '16-cofre-asientos-$sufijo');
      await tester.drag(find.byType(Scrollable).first, const Offset(0, 4000));
      await tester.pumpAndSettle();
      await _tocar(tester, find.text('Espejo de Impacto').first);
      await tester.scrollUntilVisible(find.byType(EscaleraTasa), 200);
      await tester.pumpAndSettle();
      await capturar(tester, '17-espejo-escalera-$sufijo');
    });

    testWidgets('libreta: talón PAGADO ($sufijo)', (tester) async {
      configurarVista(tester, brillo: brillo);
      await tester.pumpWidget(_resultado(_fake(), _capturadoDelTrece()));
      await tester.pumpAndSettle();
      await capturar(tester, '18-resultado-pagado-$sufijo');
    });

    testWidgets('libreta: PIN con Mis bancos desplegado ($sufijo)', (tester) async {
      configurarVista(tester, brillo: brillo);
      await tester.pumpWidget(appDePrueba(fake: _fake(), almacen: _equipoConocido()));
      await tester.pumpAndSettle();
      await tester.tap(find.byKey(const ValueKey('login-continuar')));
      await tester.pumpAndSettle();
      await tester.tap(find.byKey(const ValueKey('mis-bancos')));
      await tester.pumpAndSettle();
      await capturar(tester, '20-login-pin-bancos-$sufijo');
    });
  }

  testWidgets('libreta: paso 3 del pago (R0-1) en claro y a 1,3×', (tester) async {
    for (final escala in [1.0, 1.3]) {
      configurarVista(tester, escalaTexto: escala);
      await tester.pumpWidget(appDePrueba(fake: _fake()));
      await tester.pumpAndSettle();
      await _cedula(tester);
      await _pin(tester);
      await _irA(tester, 'Pagar');
      await _tocar(tester, find.byKey(const ValueKey('pagar-4')));
      await tester.tap(find.text('Cuenta de origen (Bs)'));
      await tester.pumpAndSettle();
      await tester.tap(find.textContaining('Nómina').last);
      await tester.pumpAndSettle();
      await tester.enterText(find.widgetWithText(TextFormField, 'Monto a pagar'), '1.000,77');
      await tester.pump();
      await _tocar(tester, find.text('Ver comisión'));
      await _tocar(tester, find.text('Continuar'));
      await capturar(tester, escala == 1.0 ? '23-pago-paso3-claro' : '23-pago-paso3-texto130');
      await tester.pumpWidget(const SizedBox());
    }
  });

  testWidgets('libreta: Cofre y Espejo a 1,3×', (tester) async {
    configurarVista(tester, escalaTexto: 1.3);
    final fake = _fake();
    await tester.pumpWidget(appDePrueba(fake: fake));
    await tester.pumpAndSettle();
    await _cedula(tester);
    await _pin(tester);
    await _irA(tester, 'Cofre');
    await capturar(tester, 'cofre-texto130');
    await _tocar(tester, find.text('Espejo de Impacto').first);
    await capturar(tester, 'espejo-texto130');
  });

  testWidgets('libreta: meta pausada y sellada a 1,3× (R0-5)', (tester) async {
    configurarVista(tester, escalaTexto: 1.3);
    final fake = _fake();
    // La meta sellada pasa a pausada: deja de ser la del día y va a «Mis metas» con su estampa.
    await fake.login(
      nacionalidadDoc: 'V',
      cedula: FakeApi.cedulaDemo,
      pin: FakeApi.pinDemo,
      dispositivo: const DispositivoInfo(huella: 'capturas', plataforma: 'Android', modelo: 'X'),
    );
    await fake.cambiarEstatusMeta(1, 'pausada');
    await tester.pumpWidget(appDePrueba(fake: fake));
    await tester.pumpAndSettle();
    await _cedula(tester);
    await _pin(tester);
    await _irA(tester, 'Cofre');
    await tester.scrollUntilVisible(find.text('pausada'), 200);
    await tester.drag(find.byType(Scrollable).first, const Offset(0, -200));
    await tester.pumpAndSettle();
    await capturar(tester, '22-meta-pausada-sellada-texto130');
  });

  // Ronda 3 (UI-14 / H-09 y H-10): estados vacíos sin acción propia y asiento sin Bs del ledger.
  // Los providers se sobrescriben solo para fabricar el escenario; la app no cambia.
  testWidgets('libreta r3: estados vacíos y asiento sin Bs histórico (claro)', (tester) async {
    configurarVista(tester);
    final fake = _fake();
    await tester.pumpWidget(ProviderScope(
      retry: (_, _) => null,
      overrides: [
        appConfigProvider.overrideWithValue(const AppConfig(apiBaseUrl: 'http://test/api/v1', fakeApi: true)),
        fakeApiProvider.overrideWithValue(fake),
        almacenSeguroProvider.overrideWithValue(AlmacenEnMemoria()),
        tarjetasProvider.overrideWith((ref) async => const <Tarjeta>[]),
        consentimientosProvider.overrideWith((ref) async => const <Consentimiento>[]),
        movimientosPuntosProvider.overrideWith((ref) async => const <MovimientoPuntos>[]),
        canjesProvider.overrideWith((ref) async => const <Canje>[]),
        aportesProvider.overrideWith((ref, id) async => [
              Aporte(idAporte: 9001, fechaHora: DateTime(2026, 10, 15, 9), tipo: 'aporte', origen: 'manual', montoUsdCts: 1000, montoBsCts: null),
              Aporte(idAporte: 9002, fechaHora: DateTime(2026, 10, 1, 9), tipo: 'aporte', origen: 'cuota_del_dia', montoUsdCts: 1000, montoBsCts: 300000),
            ]),
      ],
      child: const AhorraApp(),
    ));
    await tester.pumpAndSettle();
    await _cedula(tester);
    await _pin(tester);
    await _tocar(tester, find.text('Gestionar vínculos'));
    await capturar(tester, '24-vinculos-vacio-claro');
    await _volver(tester);
    await _irA(tester, 'Pagar');
    await capturar(tester, '25-pagar-vacio-claro');
    await _irA(tester, 'Puntos');
    await capturar(tester, '26-puntos-vacio-claro');
    await _tocar(tester, find.widgetWithText(Tab, 'Mis canjes'));
    await capturar(tester, '27-puntos-canjes-vacio-claro');
    await _irA(tester, 'Cofre');
    await tester.scrollUntilVisible(find.text('Asientos del cofre'), 200);
    await tester.drag(find.byType(Scrollable).first, const Offset(0, -260));
    await tester.pumpAndSettle();
    await capturar(tester, '28-asientos-sin-bs-claro');
  });
}

/// Almacén de un equipo donde María ya ingresó (recuerda sus bancos, sin montos).
AlmacenEnMemoria _equipoConocido() => AlmacenEnMemoria({
      ClavesAlmacen.ultimaCedula: '${FakeApi.cedulaDemo}',
      ClavesAlmacen.ultimaNacionalidad: 'V',
      ClavesAlmacen.recuerdoEquipo: jsonEncode({
        'nacionalidad': 'V',
        'cedula': FakeApi.cedulaDemo,
        'primerNombre': 'María',
        'bancos': [
          {'nombre': 'Banco Ávila', 'tipo': 'banco'},
          {'nombre': 'Banco Orinoco', 'tipo': 'banco'},
          {'nombre': 'CriptoAndes Exchange', 'tipo': 'plataforma_cripto'},
        ],
      }),
    });
