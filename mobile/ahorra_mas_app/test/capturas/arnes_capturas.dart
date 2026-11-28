import 'dart:io';

import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:flutter_test/flutter_test.dart';

/// Arnés de capturas de evidencia (R0 del ciclo 2026-11-27-ui).
///
/// Sin fuentes reales `flutter_test` dibuja todo con Ahem (cajas). Aquí se cargan con
/// [FontLoader] las TTF empaquetadas de la app (Archivo y Archivo Condensada) y, desde el SDK
/// de Flutter, MaterialIcons y Roboto (respaldo de Material). Solo se usa en las capturas
/// bajo demanda (`flutter test --tags capturas --run-skipped --update-goldens`): no es una
/// puerta de CI, porque el rasterizado cambia entre Windows y Linux.

/// Carpeta raíz del SDK de Flutter (para MaterialIcons y Roboto).
String? _raizFlutter() {
  final env = Platform.environment['FLUTTER_ROOT'];
  if (env != null && env.isNotEmpty) return env;
  // Respaldo: <flutter>/bin/cache/artifacts/engine/<plataforma>/flutter_tester(.exe)
  final exe = File(Platform.resolvedExecutable).absolute.path.replaceAll('\\', '/');
  final i = exe.indexOf('/bin/cache/');
  return i < 0 ? null : exe.substring(0, i);
}

Future<ByteData> _bytes(String ruta) async {
  final b = await File(ruta).readAsBytes();
  return ByteData.view(Uint8List.fromList(b).buffer);
}

Future<void> _familia(String nombre, List<String> rutas) async {
  final existentes = rutas.where((r) => File(r).existsSync()).toList();
  if (existentes.isEmpty) {
    // ignore: avoid_print
    print('AVISO capturas: no se encontró ninguna fuente para "$nombre" (${rutas.join(', ')})');
    return;
  }
  final cargador = FontLoader(nombre);
  for (final r in existentes) {
    cargador.addFont(_bytes(r));
  }
  await cargador.load();
}

/// Carga las fuentes reales. Llamar en `setUpAll` (fuera de la zona de tiempo falso).
Future<void> cargarFuentesReales() async {
  TestWidgetsFlutterBinding.ensureInitialized();
  const app = 'assets/fonts';
  await _familia('Archivo', [
    '$app/Archivo-Regular.ttf',
    '$app/Archivo-Medium.ttf',
    '$app/Archivo-SemiBold.ttf',
    '$app/Archivo-Bold.ttf',
    '$app/Archivo-ExtraBold.ttf',
  ]);
  await _familia('ArchivoCondensado', [
    '$app/ArchivoCondensed-SemiBold.ttf',
    '$app/ArchivoCondensed-Bold.ttf',
    '$app/ArchivoCondensed-ExtraBold.ttf',
  ]);
  final raiz = _raizFlutter();
  if (raiz == null) {
    // ignore: avoid_print
    print('AVISO capturas: no se pudo ubicar el SDK de Flutter; los iconos saldrán como cajas.');
    return;
  }
  final mf = '$raiz/bin/cache/artifacts/material_fonts';
  await _familia('MaterialIcons', ['$mf/materialicons-regular.otf', '$mf/MaterialIcons-Regular.otf']);
  await _familia('Roboto', [
    '$mf/roboto-regular.ttf',
    '$mf/roboto-medium.ttf',
    '$mf/roboto-bold.ttf',
  ]);
}

/// Configura la vista lógica [ancho]×[alto] (a 2× para que las PNG no pesen de más),
/// el brillo del sistema y la escala de texto. Todo se restaura al terminar la prueba.
void configurarVista(
  WidgetTester tester, {
  double ancho = 360,
  double alto = 800,
  Brightness brillo = Brightness.light,
  double escalaTexto = 1.0,
}) {
  const dpr = 2.0;
  tester.view.physicalSize = Size(ancho * dpr, alto * dpr);
  tester.view.devicePixelRatio = dpr;
  tester.platformDispatcher.platformBrightnessTestValue = brillo;
  tester.platformDispatcher.textScaleFactorTestValue = escalaTexto;
  addTearDown(tester.view.reset);
  addTearDown(tester.platformDispatcher.clearPlatformBrightnessTestValue);
  addTearDown(tester.platformDispatcher.clearTextScaleFactorTestValue);
}

/// Carpeta de salida de las capturas, relativa a `test/capturas/` (configurable para no pisar
/// las de otra ronda): `--dart-define=CAPTURAS_DIR=goldens-libreta`.
const carpetaCapturas = String.fromEnvironment('CAPTURAS_DIR', defaultValue: 'goldens');

/// Toma la captura `<carpetaCapturas>/<nombre>.png` de la app entera. Si la pantalla lanzó una
/// excepción de layout (p. ej. desborde con texto grande) se informa en consola y se sigue:
/// la captura es evidencia, no una aserción.
Future<void> capturar(WidgetTester tester, String nombre) async {
  await tester.pumpAndSettle();
  final e = tester.takeException();
  if (e != null) {
    // ignore: avoid_print
    print('AVISO capturas [$nombre]: excepción en pantalla: $e');
  }
  await expectLater(find.byType(MaterialApp).first, matchesGoldenFile('$carpetaCapturas/$nombre.png'));
}
