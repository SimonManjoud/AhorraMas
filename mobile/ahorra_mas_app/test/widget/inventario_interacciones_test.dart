import 'dart:convert';
import 'dart:io';

import 'package:ahorra_mas_app/app/app.dart';
import 'package:ahorra_mas_app/app/router.dart';
import 'package:ahorra_mas_app/core/config/app_config.dart';
import 'package:ahorra_mas_app/core/di/providers.dart';
import 'package:ahorra_mas_app/core/storage/almacen_seguro.dart';
import 'package:ahorra_mas_app/core/theme/app_theme.dart';
import 'package:ahorra_mas_app/core/widgets/teclado_pin.dart';
import 'package:ahorra_mas_app/fake/fake_api.dart';
import 'package:ahorra_mas_app/features/cofre/domain/cofre_models.dart';
import 'package:ahorra_mas_app/features/cofre/presentation/cofre_providers.dart';
import 'package:ahorra_mas_app/features/cofre/presentation/espejo_screen.dart';
import 'package:ahorra_mas_app/features/cofre/presentation/meta_detalle_screen.dart';
import 'package:ahorra_mas_app/features/cofre/presentation/racha_screen.dart';
import 'package:ahorra_mas_app/features/cofre/presentation/widgets/cofre_widgets.dart';
import 'package:ahorra_mas_app/features/consolidacion/domain/consolidacion_models.dart';
import 'package:ahorra_mas_app/features/consolidacion/presentation/consolidacion_providers.dart';
import 'package:ahorra_mas_app/features/consolidacion/presentation/cuenta_screen.dart';
import 'package:ahorra_mas_app/features/pagos/domain/pagos_models.dart';
import 'package:ahorra_mas_app/features/pagos/presentation/pagos_providers.dart';
import 'package:ahorra_mas_app/features/pagos/presentation/resultado_pago.dart';
import 'package:ahorra_mas_app/features/puntos/domain/puntos.dart';
import 'package:ahorra_mas_app/features/puntos/presentation/puntos_providers.dart';
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:go_router/go_router.dart';
import 'package:intl/date_symbol_data_local.dart';

import 'inventario_base.dart';
import 'recolector_semantico.dart';

/// E-22 (cierre `2026-11-27-ui-libreta` §9.6): inventario de interacciones frente a `b36bd99`.
///
/// **(a) Inventario semántico.** En cada pantalla y estado se recolecta el árbol semántico
/// (`recolector_semantico.dart`) y se compara con la línea base de `inventario_base.dart`, que se
/// generó ejecutando **este mismo archivo** sobre una copia `git archive b36bd99` (fuera de
/// `C:\dev`) con `--dart-define=INVENTARIO_SALIDA=<ruta>`. Solo se admiten los renombres de texto
/// del rediseño ([renombresRediseno]) y la lista blanca de UI-12 ([listaBlanca]). Cualquier entrada
/// de más o de menos hace fallar la prueba.
///
/// Cada entrada lleva también el **rol** semántico del nodo (botón, enlace…; ronda 5, H-17 b), y
/// cuentan además los controles con rol pero sin acción (un botón inhabilitado). Los roles que
/// cambian se declaran en [cambiosDeRol].
///
/// **(a') Gestos de puntero (ronda 5, H-17 a).** En los mismos estados se recorre el árbol de
/// **widgets** y se anota cada `GestureDetector`, `InkWell`/`InkResponse`, `RawGestureDetector` o
/// `Listener` escrito en `lib/` con algún callback que el árbol semántico no ve (semántica
/// excluida, `Listener`, o solo callbacks sin acción semántica como `onTapDown` u `onDoubleTap`).
/// Se compara con [gestosBase] (también generada en `b36bd99`).
///
/// **(b) Sonda de áreas.** En cada bloque tocable de la base se toca cada texto e icono visible que
/// contiene (salvo los botones anidados; los iconos también son `RichText`) y un punto interior sin
/// texto, y se exige el destino de la base exactamente una vez y con su **URI exacta** (ronda 5,
/// H-17 c: el `idMeta`/`idCuenta` del bloque tocado). La sonda también pasa sobre `b36bd99` (se
/// ejecutó allí al generar la línea base).
///
/// Solo pruebas: los providers se sobrescriben para fabricar los estados; `lib/` no cambia.

/// Con `--dart-define=INVENTARIO_SALIDA=<ruta>` se escribe el inventario recolectado y la parte
/// (a) no compara (modo generación, el que se usa sobre `b36bd99`).
const _salida = String.fromEnvironment('INVENTARIO_SALIDA');
bool get _generando => _salida.isNotEmpty;

final _recolectado = <String, List<String>>{};
final _detalle = <String, List<String>>{};
final _gestos = <String, List<String>>{};
final _todosLosGestos = <String, List<String>>{};

FakeApi _fake() => FakeApi(latencia: Duration.zero, ahora: DateTime(2026, 11, 27, 10));

Widget _app(FakeApi fake, {List overrides = const [], AlmacenSeguro? almacen}) => ProviderScope(
      retry: (_, _) => null,
      overrides: [
        appConfigProvider.overrideWithValue(const AppConfig(apiBaseUrl: 'http://test/api/v1', fakeApi: true)),
        fakeApiProvider.overrideWithValue(fake),
        almacenSeguroProvider.overrideWithValue(almacen ?? AlmacenEnMemoria()),
        ...overrides.cast(),
      ],
      child: const AhorraApp(),
    );

/// Vista alta (360×6000 lógicos): todo el contenido de cada pantalla está construido y visible, así
/// que el inventario no depende de cuánto mide cada diseño.
void _vistaAlta(WidgetTester tester) {
  tester.view.physicalSize = const Size(1080, 18000);
  tester.view.devicePixelRatio = 3.0;
  addTearDown(tester.view.reset);
}

GoRouter _router(WidgetTester tester) =>
    ProviderScope.containerOf(tester.element(find.byType(Navigator).first), listen: false).read(routerProvider);

Future<void> _ir(WidgetTester tester, String ruta, {Object? extra}) async {
  _router(tester).go(ruta, extra: extra);
  await tester.pumpAndSettle();
}

Future<void> _cedula(WidgetTester tester) async {
  await tester.enterText(find.byKey(const ValueKey('login-cedula')), '${FakeApi.cedulaDemo}');
  await tester.tap(find.byKey(const ValueKey('login-continuar')));
  await tester.pumpAndSettle();
}

Future<void> _pin(WidgetTester tester) async {
  for (final d in FakeApi.pinDemo.split('')) {
    await tester.tap(find.byKey(ValueKey('pin-$d')));
    await tester.pump();
  }
  await tester.tap(find.byKey(const ValueKey('login-entrar')));
  await tester.pumpAndSettle();
}

Future<void> _entrar(WidgetTester tester, FakeApi fake, {List overrides = const []}) async {
  await tester.pumpWidget(_app(fake, overrides: overrides));
  await tester.pumpAndSettle();
  await _cedula(tester);
  await _pin(tester);
}

/// Aplica a la línea base los renombres y cambios de rol declarados del estado (cada uno una vez, y
/// debe existir) y su lista blanca.
List<String> esperadoPara(String estado) {
  final base = inventarioBase[estado];
  if (base == null) throw StateError('Sin línea base para «$estado»');
  final esperado = [...base];
  for (final (antes, ahora) in [...?renombresRediseno[estado], ...?cambiosDeRol[estado]]) {
    final i = esperado.indexOf(antes);
    if (i < 0) throw StateError('Ajuste sin entrada en la base («$estado»): $antes');
    esperado[i] = ahora;
  }
  return [...esperado, ...?listaBlanca[estado]]..sort();
}

/// Multiconjunto «a − b» (cada entrada cuenta tantas veces como aparece).
List<String> _resta(List<String> a, List<String> b) {
  final resto = [...b];
  return [
    for (final x in a)
      if (!resto.remove(x)) x,
  ];
}

/// Recolecta el estado y, fuera del modo generación, lo compara con la base ajustada.
void _registrar(WidgetTester tester, String estado) {
  final actual = recolectar(tester);
  expect(_recolectado.containsKey(estado), isFalse, reason: 'estado repetido: $estado');
  _recolectado[estado] = actual;
  _detalle[estado] = recolectarDetalle(tester);
  final gestos = recolectarGestos(tester);
  _gestos[estado] = gestos;
  _todosLosGestos[estado] = recolectarTodosLosGestos(tester);
  if (_generando) return;
  final esperado = esperadoPara(estado);
  final sobran = _resta(actual, esperado);
  final faltan = _resta(esperado, actual);
  expect(
    sobran.isEmpty && faltan.isEmpty,
    isTrue,
    reason: 'Inventario de «$estado» distinto de b36bd99 (UI-13).\n'
        '  Acciones nuevas: $sobran\n  Acciones perdidas: $faltan',
  );
  final gestosEsperados = gestosBase[estado];
  if (gestosEsperados == null) throw StateError('Sin línea base de gestos para «$estado»');
  final gestosNuevos = _resta(gestos, gestosEsperados);
  final gestosPerdidos = _resta(gestosEsperados, gestos);
  expect(
    gestosNuevos.isEmpty && gestosPerdidos.isEmpty,
    isTrue,
    reason: 'Gestos de puntero sin semántica de «$estado» distintos de b36bd99 (UI-13, H-17 a).\n'
        '  Gestos nuevos: $gestosNuevos\n  Gestos perdidos: $gestosPerdidos',
  );
  // Cuenta de **todos** los gestos activos escritos en `lib/` (los vea o no la semántica), por tipo
  // y callbacks. El archivo no se compara: el rediseño movió los gestos a los componentes de
  // `libreta.dart` (`Lamina`, `Asiento`…), y su ubicación la fijan (a) y la sonda (b).
  final cuenta = [for (final g in _todosLosGestos[estado]!) g.split('@').first]..sort();
  final cuentaEsperada = cuentaGestosBase[estado];
  if (cuentaEsperada == null) throw StateError('Sin cuenta base de gestos para «$estado»');
  final deMas = _resta(cuenta, cuentaEsperada);
  final deMenos = _resta(cuentaEsperada, cuenta);
  expect(
    deMas.isEmpty && deMenos.isEmpty,
    isTrue,
    reason: 'Cuenta de gestos escritos en lib/ de «$estado» distinta de b36bd99 (UI-13, H-17 a).\n'
        '  De más: $deMas\n  De menos: $deMenos',
  );
}

/// URI exacta con la que se construyó la pantalla [destino] (su `GoRouterState`).
String _uriDe(WidgetTester tester, Finder destino) => GoRouterState.of(tester.element(destino)).uri.toString();

// ---------------------------------------------------------------------------------------------
// (b) Sonda de áreas
// ---------------------------------------------------------------------------------------------

Finder _porTipo(String nombre) => find.byWidgetPredicate((w) => w.runtimeType.toString() == nombre);

/// Textos e iconos visibles del bloque, sin los que están dentro de un botón anidado.
List<Element> _contenido(WidgetTester tester, Finder bloque) {
  final raiz = bloque.evaluate().single;
  final botones =
      find.descendant(of: bloque, matching: find.byWidgetPredicate((w) => w is ButtonStyleButton)).evaluate().toSet();
  return [
    for (final e in find.descendant(of: bloque, matching: find.byType(RichText)).evaluate())
      if (!_dentroDe(e, botones, raiz) && (e.renderObject! as RenderBox).size.width > 0) e,
  ];
}

bool _dentroDe(Element e, Set<Element> contenedores, Element raiz) {
  var dentro = false;
  e.visitAncestorElements((a) {
    if (contenedores.contains(a)) {
      dentro = true;
      return false;
    }
    return a != raiz;
  });
  return dentro;
}

String _textoDe(Element e) => (e.widget as RichText).text.toPlainText();

Rect _rectDe(WidgetTester tester, Element e) => tester.getRect(find.byElementPredicate((x) => x == e));

/// Un punto interior del gesto principal del bloque (el `InkResponse` con `onTap` de mayor área)
/// que no cae sobre ningún texto o icono ni sobre otro gesto o botón anidado. Se busca en una rejilla
/// desde la media altura hacia los bordes; `null` si el bloque no tiene gesto principal o no queda
/// ningún punto así.
Offset? _puntoSinTexto(WidgetTester tester, Finder bloque) {
  final gestos = [
    for (final e in find.descendant(of: bloque, matching: find.byWidgetPredicate((w) => w is InkResponse)).evaluate())
      if ((e.widget as InkResponse).onTap != null) _rectDe(tester, e),
  ]..sort((a, b) => (b.width * b.height).compareTo(a.width * a.height));
  if (gestos.isEmpty) return null;
  final r = gestos.first;
  final ocupados = [
    ...gestos.skip(1),
    for (final e in find.descendant(of: bloque, matching: find.byWidgetPredicate((w) => w is ButtonStyleButton)).evaluate())
      _rectDe(tester, e),
    for (final e in find.descendant(of: bloque, matching: find.byType(RichText)).evaluate()) _rectDe(tester, e),
  ];
  final xs = [r.left + 4, r.right - 4, r.center.dx, r.left + r.width / 4, r.right - r.width / 4];
  for (var d = 0.0; d <= r.height / 2 - 4; d += 2) {
    for (final y in [r.center.dy - d, r.center.dy + d]) {
      for (final x in xs) {
        final p = Offset(x, y);
        if (!ocupados.any((o) => o.contains(p))) return p;
      }
    }
  }
  return null;
}

/// Toca cada texto e icono de [bloque] (el `indice`-ésimo bloque que encuentra [bloque]) y un punto
/// interior sin texto, y exige que aparezca **una** instancia de [destino] (también fuera de
/// escena: dos rutas iguales apiladas fallan), construida con la URI exacta [uri]. [volver] deja
/// la vista como estaba.
Future<int> _sondear(
  WidgetTester tester, {
  required String nombre,
  required Finder bloque,
  required Finder destino,
  required String uri,
  required Future<void> Function() volver,
}) async {
  await tester.ensureVisible(bloque);
  await tester.pumpAndSettle();
  final total = _contenido(tester, bloque).length;
  expect(total, greaterThan(0), reason: nombre);
  Future<void> comprobar(String etiqueta, Offset punto) async {
    await tester.tapAt(punto);
    await tester.pumpAndSettle();
    expect(destino, findsOneWidget, reason: '$etiqueta debe abrir el destino de la base exactamente una vez');
    expect(_uriDe(tester, destino), uri, reason: '$etiqueta debe abrir exactamente $uri');
    await volver();
    await tester.pumpAndSettle();
    expect(destino, findsNothing, reason: '$etiqueta empujó más de una ruta');
  }

  for (var i = 0; i < total; i++) {
    await tester.ensureVisible(bloque);
    await tester.pumpAndSettle();
    final partes = _contenido(tester, bloque);
    expect(partes.length, total, reason: nombre);
    final parte = partes[i];
    await comprobar('$nombre › «${_textoDe(parte)}»', tester.getCenter(find.byElementPredicate((e) => e == parte)));
  }
  await tester.ensureVisible(bloque);
  await tester.pumpAndSettle();
  final punto = _puntoSinTexto(tester, bloque);
  expect(punto, isNotNull, reason: '$nombre: sin gesto principal');
  await comprobar('$nombre › punto interior sin texto', punto!);
  return total;
}

Future<void> _volverConPop(WidgetTester tester) async {
  _router(tester).pop();
  await tester.pumpAndSettle();
}

/// Ruta del día con un estatus forzado para todas las metas (solo para fabricar el estado).
List _rutasCon(FakeApi fake, String estatus) => [
      rutasDelDiaProvider.overrideWith((ref) async {
        final rutas = await fake.rutasDelDia();
        return [
          for (final r in rutas)
            RutaDelDia(
              idMeta: r.idMeta,
              nombreMeta: r.nombreMeta,
              fecha: r.fecha,
              montoSugeridoUsdCts: r.montoSugeridoUsdCts,
              montoSugeridoBsCts: r.montoSugeridoBsCts,
              tasaValorBsX10000: r.tasaValorBsX10000,
              aportadoHoyUsdCts: estatus == 'cumplida' ? r.montoSugeridoUsdCts : r.aportadoHoyUsdCts,
              estatus: estatus,
              periodosRestantes: r.periodosRestantes,
              mensaje: r.mensaje,
            ),
        ];
      }),
    ];

List<Aporte> _seisAportes() => [
      for (var i = 0; i < 6; i++)
        Aporte(
          idAporte: 7000 + i,
          fechaHora: DateTime(2026, 11, 26 - i, 9),
          tipo: 'aporte',
          origen: i.isEven ? 'cuota_del_dia' : 'manual',
          montoUsdCts: 240,
          montoBsCts: 119696,
        ),
    ];

Pago _pago(int id, EstadoPago estado) => Pago(
      idPago: id,
      estado: estado,
      montoCts: 100077,
      comisionCts: estado == EstadoPago.rechazado ? 0 : 3000,
      referenciaSuiche: estado == EstadoPago.capturado ? 'S7B-DEMO-0013' : null,
      codigoAutorizacion: estado == EstadoPago.capturado ? 'AUT013' : null,
      motivoRechazo: estado == EstadoPago.rechazado ? 'Fondos insuficientes en la cuenta de origen.' : null,
      esPuntual: estado == EstadoPago.capturado,
      fechaHoraCreacion: DateTime(2026, 11, 27, 10, 15),
      mensaje: estado == EstadoPago.enVerificacion ? 'Estamos confirmando tu pago con el banco.' : null,
    );

void main() {
  setUpAll(() async {
    await initializeDateFormatting('es');
  });

  tearDownAll(() {
    if (!_generando) return;
    final b = StringBuffer();
    for (final estado in _recolectado.keys.toList()..sort()) {
      b.writeln('== $estado');
      for (final e in _recolectado[estado]!) {
        b.writeln(e);
      }
    }
    File(_salida).writeAsStringSync(b.toString());
    File('$_salida.json').writeAsStringSync(const JsonEncoder.withIndent('  ').convert(_recolectado));
    final d = StringBuffer();
    for (final estado in _detalle.keys.toList()..sort()) {
      d.writeln('== $estado');
      for (final e in _detalle[estado]!) {
        d.writeln(e);
      }
    }
    File('$_salida.detalle.txt').writeAsStringSync(d.toString());
    for (final (sufijo, mapa) in [('gestos', _gestos), ('todos-los-gestos', _todosLosGestos)]) {
      final g = StringBuffer();
      for (final estado in mapa.keys.toList()..sort()) {
        g.writeln('== $estado');
        for (final e in mapa[estado]!) {
          g.writeln(e);
        }
      }
      File('$_salida.$sufijo.txt').writeAsStringSync(g.toString());
    }
    File('$_salida.gestos.json').writeAsStringSync(const JsonEncoder.withIndent('  ').convert(_gestos));
    File('$_salida.todos-los-gestos.json').writeAsStringSync(const JsonEncoder.withIndent('  ').convert(_todosLosGestos));
  });

  testWidgets('recorrido de la demo: ingreso, Inicio, Cofre y engranajes, Pagar y flujo TDC, Puntos, Vínculos, Más y Ajustes',
      (tester) async {
    _vistaAlta(tester);
    final semantica = tester.ensureSemantics();
    final fake = _fake();
    await tester.pumpWidget(_app(fake));
    await tester.pumpAndSettle();
    _registrar(tester, 'ingreso-cedula');
    await _cedula(tester);
    _registrar(tester, 'ingreso-pin');
    await _pin(tester);
    _registrar(tester, 'inicio-ruta-pendiente');

    await _ir(tester, '/cofre');
    _registrar(tester, 'cofre-demo');
    final metas = await fake.metas();
    await _ir(tester, '/cofre/espejo');
    _registrar(tester, 'espejo');
    await _ir(tester, '/cofre/racha');
    _registrar(tester, 'racha');
    await _ir(tester, '/cofre/meta/${metas.first.idMeta}');
    _registrar(tester, 'meta-detalle');

    await _ir(tester, '/pagar');
    _registrar(tester, 'pagar');
    await _ir(tester, '/pagar/nuevo');
    _registrar(tester, 'tdc-paso-tarjeta');
    await _ir(tester, '/pagar');
    await tester.ensureVisible(find.byKey(const ValueKey('pagar-4')));
    await tester.pumpAndSettle();
    await tester.tap(find.byKey(const ValueKey('pagar-4')));
    await tester.pumpAndSettle();
    _registrar(tester, 'tdc-paso-monto');
    await tester.tap(find.text('Cuenta de origen (Bs)'));
    await tester.pumpAndSettle();
    await tester.tap(find.textContaining('Nómina').last);
    await tester.pumpAndSettle();
    await tester.enterText(find.widgetWithText(TextFormField, 'Monto a pagar'), '1.000,77');
    await tester.pump();
    await tester.tap(find.text('Ver comisión'));
    await tester.pumpAndSettle();
    _registrar(tester, 'tdc-paso-monto-cotizado');
    await tester.tap(find.text('Continuar'));
    await tester.pumpAndSettle();
    _registrar(tester, 'tdc-paso-beneficiario');
    await tester.tap(find.byType(CheckboxListTile));
    await tester.pumpAndSettle();
    await tester.tap(find.text('Es correcto'));
    await tester.pumpAndSettle();
    _registrar(tester, 'tdc-paso-confirmar');

    await _ir(tester, '/puntos');
    _registrar(tester, 'puntos-movimientos');
    await tester.tap(find.widgetWithText(Tab, 'Recompensas'));
    await tester.pumpAndSettle();
    _registrar(tester, 'puntos-recompensas');
    await tester.tap(find.widgetWithText(Tab, 'Mis canjes'));
    await tester.pumpAndSettle();
    _registrar(tester, 'puntos-canjes');

    await _ir(tester, '/inicio/consentimientos');
    _registrar(tester, 'vinculos');
    await _ir(tester, '/mas');
    _registrar(tester, 'mas');
    await _ir(tester, '/mas/ajustes');
    _registrar(tester, 'ajustes');
    semantica.dispose();
  });

  testWidgets('Inicio con la Ruta de hoy cumplida', (tester) async {
    _vistaAlta(tester);
    final semantica = tester.ensureSemantics();
    final fake = _fake();
    await _entrar(tester, fake, overrides: _rutasCon(fake, 'cumplida'));
    expect(find.text('¡Cumpliste tu Ruta de hoy!'), findsOneWidget);
    _registrar(tester, 'inicio-ruta-cumplida');
    semantica.dispose();
  });

  testWidgets('Cofre con 6 aportes y Cofre con los asientos en error', (tester) async {
    _vistaAlta(tester);
    final semantica = tester.ensureSemantics();
    await _entrar(tester, _fake(), overrides: [aportesProvider.overrideWith((ref, id) async => _seisAportes())]);
    await _ir(tester, '/cofre');
    _registrar(tester, 'cofre-seis-aportes');
    await tester.pumpWidget(const SizedBox());
    await _entrar(tester, _fake(),
        overrides: [aportesProvider.overrideWith((ref, id) async => throw Exception('sin asientos'))]);
    await _ir(tester, '/cofre');
    _registrar(tester, 'cofre-asientos-error');
    semantica.dispose();
  });

  testWidgets('los 4 vacíos de UI-14, a pantalla completa', (tester) async {
    _vistaAlta(tester);
    final semantica = tester.ensureSemantics();
    await _entrar(tester, _fake(), overrides: [
      tarjetasProvider.overrideWith((ref) async => const <Tarjeta>[]),
      consentimientosProvider.overrideWith((ref) async => const <Consentimiento>[]),
      movimientosPuntosProvider.overrideWith((ref) async => const <MovimientoPuntos>[]),
      canjesProvider.overrideWith((ref) async => const <Canje>[]),
    ]);
    await _ir(tester, '/pagar');
    _registrar(tester, 'vacio-pagar');
    await _ir(tester, '/puntos');
    _registrar(tester, 'vacio-puntos-movimientos');
    await tester.tap(find.widgetWithText(Tab, 'Mis canjes'));
    await tester.pumpAndSettle();
    _registrar(tester, 'vacio-puntos-canjes');
    await _ir(tester, '/inicio/consentimientos');
    _registrar(tester, 'vacio-vinculos');
    semantica.dispose();
  });

  testWidgets('teclado del PIN habilitado y ocupado (rol de cada tecla, H-17 b)', (tester) async {
    _vistaAlta(tester);
    final semantica = tester.ensureSemantics();
    for (final habilitado in [true, false]) {
      await tester.pumpWidget(MaterialApp(
        key: ValueKey('pin-$habilitado'),
        theme: AppTheme.claro(),
        home: Scaffold(body: Center(child: TecladoPin(alDigito: (_) {}, alBorrar: () {}, habilitado: habilitado))),
      ));
      await tester.pumpAndSettle();
      _registrar(tester, habilitado ? 'teclado-pin-habilitado' : 'teclado-pin-ocupado');
    }
    semantica.dispose();
  });

  testWidgets('comprobante: pagado, rechazado y en proceso', (tester) async {
    _vistaAlta(tester);
    final semantica = tester.ensureSemantics();
    final pagos = {
      1: _pago(1, EstadoPago.capturado),
      2: _pago(2, EstadoPago.rechazado),
      3: _pago(3, EstadoPago.enVerificacion),
    };
    for (final MapEntry(key: id, value: p) in pagos.entries) {
      await tester.pumpWidget(ProviderScope(
        retry: (_, _) => null,
        overrides: [
          appConfigProvider.overrideWithValue(const AppConfig(apiBaseUrl: 'http://test/api/v1', fakeApi: true)),
          fakeApiProvider.overrideWithValue(_fake()),
          almacenSeguroProvider.overrideWithValue(AlmacenEnMemoria()),
          pagoProvider.overrideWith((ref, i) async => pagos[i]!),
        ],
        child: MaterialApp(
          key: ValueKey('comprobante-$id'),
          theme: AppTheme.claro(),
          home: ResultadoPagoScreen(idPago: id, pagoInicial: p),
        ),
      ));
      await tester.pumpAndSettle();
      _registrar(tester, 'comprobante-${p.estado.codigo.toLowerCase()}');
    }
    semantica.dispose();
  });

  group('(b) sonda de áreas: cada texto e icono de un bloque tocable de la base abre su destino una vez', () {
    testWidgets('Cofre: Espejo, Racha (sin la franja), meta destacada y «Mis metas»', (tester) async {
      _vistaAlta(tester);
      await _entrar(tester, _fake());
      await _ir(tester, '/cofre');
      final espejo = find.byType(EspejoScreen, skipOffstage: false);
      final racha = find.byType(RachaScreen, skipOffstage: false);
      final detalle = find.byType(MetaDetalleScreen, skipOffstage: false);
      await _sondear(tester,
          nombre: 'Espejo',
          bloque: _porTipo('_BloqueEspejo'),
          destino: espejo,
          uri: '/cofre/espejo',
          volver: () => _volverConPop(tester));
      await _sondear(tester,
          nombre: 'Racha',
          bloque: find.byType(RachaResumen),
          destino: racha,
          uri: '/cofre/racha',
          volver: () => _volverConPop(tester));
      // La franja de días no navega (en la base el gesto solo estaba en el resumen).
      final franja = find.byType(FranjaDias);
      await tester.ensureVisible(franja);
      await tester.pumpAndSettle();
      final caja = tester.getRect(franja);
      for (final x in [0.1, 0.5, 0.9]) {
        await tester.tapAt(Offset(caja.left + caja.width * x, caja.center.dy));
        await tester.pumpAndSettle();
        expect(racha, findsNothing, reason: 'la franja de días no abre la Racha');
      }
      final tarjetas = find.byType(MetaCard).evaluate().length;
      expect(tarjetas, greaterThan(1));
      final ids = <int>{};
      for (var i = 0; i < tarjetas; i++) {
        // H-17 c: la URI exacta lleva el idMeta de la tarjeta tocada (no basta con el tipo de pantalla).
        final idMeta = tester.widget<MetaCard>(find.byType(MetaCard).at(i)).meta.idMeta;
        ids.add(idMeta);
        await _sondear(tester,
            nombre: 'MetaCard $i',
            bloque: find.byType(MetaCard).at(i),
            destino: detalle,
            uri: '/cofre/meta/$idMeta',
            volver: () => _volverConPop(tester));
      }
      expect(ids.length, tarjetas, reason: 'cada tarjeta es de una meta distinta');
    });

    for (final estatus in ['pendiente', 'cumplida']) {
      testWidgets('Inicio: Ruta de hoy $estatus y filas de cuenta', (tester) async {
        _vistaAlta(tester);
        final fake = _fake();
        await _entrar(tester, fake, overrides: estatus == 'cumplida' ? _rutasCon(fake, 'cumplida') : const []);
        final detalle = find.byType(MetaDetalleScreen, skipOffstage: false);
        Future<void> aInicio() async {
          await _ir(tester, '/cofre');
          await _ir(tester, '/inicio');
        }

        // H-17 c: la Ruta abre la meta de su primera ruta pendiente (o la primera, si todas están
        // cumplidas), con la misma regla que la base.
        final rutas = await fake.rutasDelDia();
        final pendientes = rutas.where((r) => estatus == 'pendiente' && !r.cumplida).toList();
        final idMeta = (pendientes.isEmpty ? rutas.first : pendientes.first).idMeta;
        await _sondear(tester,
            nombre: 'Ruta de hoy ($estatus)',
            bloque: _porTipo('_RutaDeHoy'),
            destino: detalle,
            uri: '/cofre/meta/$idMeta',
            volver: aInicio);
        if (estatus == 'cumplida') return;
        final cuenta = find.byType(CuentaScreen, skipOffstage: false);
        final filas = _porTipo('_FilaCuenta').evaluate().length;
        expect(filas, greaterThan(0));
        final ids = <int>{};
        for (var i = 0; i < filas; i++) {
          // H-17 c: el idCuenta de la fila tocada va en la URI exacta.
          final idCuenta = ((tester.widget(_porTipo('_FilaCuenta').at(i)) as dynamic).cuenta as Cuenta).idCuenta;
          ids.add(idCuenta);
          await _sondear(tester,
              nombre: 'Fila de cuenta $i',
              bloque: _porTipo('_FilaCuenta').at(i),
              destino: cuenta,
              uri: '/inicio/cuenta/$idCuenta',
              volver: () => _volverConPop(tester));
        }
        expect(ids.length, filas, reason: 'cada fila es de una cuenta distinta');
      });
    }

    testWidgets('Ingreso: «Mis bancos» se despliega y se recoge desde cualquier parte de su cabecera', (tester) async {
      _vistaAlta(tester);
      await tester.pumpWidget(_app(_fake(), almacen: _equipoConocido()));
      await tester.pumpAndSettle();
      await tester.tap(find.byKey(const ValueKey('login-continuar')));
      await tester.pumpAndSettle();
      final bloque = find.byKey(const ValueKey('mis-bancos'));
      final banco = find.text('Banco Orinoco');
      final total = _contenido(tester, bloque).length;
      expect(total, greaterThan(0));
      for (var i = 0; i < total; i++) {
        final antes = banco.evaluate().isNotEmpty;
        final parte = _contenido(tester, bloque)[i];
        await tester.tapAt(tester.getCenter(find.byElementPredicate((e) => e == parte)));
        await tester.pumpAndSettle();
        expect(banco.evaluate().isNotEmpty, !antes, reason: '«${_textoDe(parte)}» alterna «Mis bancos»');
      }
    });
  });
}

/// Equipo donde María ya ingresó (recuerda sus bancos, sin montos), como en el arnés de capturas.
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
