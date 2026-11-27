import 'package:ahorra_mas_app/core/api/api_exception.dart';
import 'package:ahorra_mas_app/fake/fake_api.dart';
import 'package:ahorra_mas_app/features/asistente/domain/asistente.dart';
import 'package:ahorra_mas_app/features/auth/domain/auth_models.dart';
import 'package:ahorra_mas_app/features/cofre/domain/cofre_models.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:intl/date_symbol_data_local.dart';

/// Ronda 2 · C-04 (U-06): paridad del asistente del FakeApi con `reglas-1.2` del núcleo.
/// Los valores esperados están COPIADOS de `backend/.../perfilia/dominio/ClasificadorPerfil.java:56-88` (puntaje, umbrales,
/// distribución y regla) y de `V9__datos_semilla.sql:57-58` (nivel de riesgo), no derivados del código del fake.
const _disp = DispositivoInfo(huella: 'h', plataforma: 'Android', modelo: 'Pixel 8');

/// Tabla del núcleo: perfil → (distribución en pb, regla en pb).
const _tablaNucleo = {
  'conservador': ({'Bs': 1000, 'USD': 6000, 'stablecoin': 1000, 'plazo fijo': 2000}, 800),
  'moderado': ({'Bs': 1000, 'USD': 4500, 'stablecoin': 2500, 'plazo fijo': 2000}, 1200),
  'dinamico': ({'Bs': 500, 'USD': 3500, 'stablecoin': 4500, 'plazo fijo': 1500}, 1500),
};
const _riesgoNucleo = {'Bs': 'medio', 'USD': 'bajo', 'stablecoin': 'medio', 'plazo fijo': 'bajo'};

/// Perfil esperado con rango R3 y volatilidad 1 000 pb (los rasgos fijos del modo demo), calculado a mano con reglas-1.2:
/// objetivo (proteger 0 · meta_corta 1 · crecer 2) + horizonte (≤6: 0 · ≤24: 1 · >24: 2) + tolerancia (baja 0 · media 1 · alta 2);
/// ≤2 conservador · 3–4 moderado · ≥5 dinámico.
const _esperado = {
  // objetivo, horizonte, tolerancia → perfil
  ('proteger', 6, 'baja'): 'conservador', ('proteger', 6, 'media'): 'conservador', ('proteger', 6, 'alta'): 'conservador',
  ('proteger', 24, 'baja'): 'conservador', ('proteger', 24, 'media'): 'conservador', ('proteger', 24, 'alta'): 'moderado',
  ('proteger', 36, 'baja'): 'conservador', ('proteger', 36, 'media'): 'moderado', ('proteger', 36, 'alta'): 'moderado',
  ('meta_corta', 6, 'baja'): 'conservador', ('meta_corta', 6, 'media'): 'conservador', ('meta_corta', 6, 'alta'): 'moderado',
  ('meta_corta', 24, 'baja'): 'conservador', ('meta_corta', 24, 'media'): 'moderado', ('meta_corta', 24, 'alta'): 'moderado',
  ('meta_corta', 36, 'baja'): 'moderado', ('meta_corta', 36, 'media'): 'moderado', ('meta_corta', 36, 'alta'): 'dinamico',
  ('crecer', 6, 'baja'): 'conservador', ('crecer', 6, 'media'): 'moderado', ('crecer', 6, 'alta'): 'moderado',
  ('crecer', 24, 'baja'): 'moderado', ('crecer', 24, 'media'): 'moderado', ('crecer', 24, 'alta'): 'dinamico',
  ('crecer', 36, 'baja'): 'moderado', ('crecer', 36, 'media'): 'dinamico', ('crecer', 36, 'alta'): 'dinamico',
};

Future<FakeApi> _conSesion() async {
  final f = FakeApi(latencia: Duration.zero, ahora: DateTime(2026, 11, 4, 10));
  await f.login(nacionalidadDoc: 'V', cedula: FakeApi.cedulaDemo, pin: FakeApi.pinDemo, dispositivo: _disp);
  return f;
}

void main() {
  setUpAll(() => initializeDateFormatting('es'));

  test('perfil, distribución, riesgo y regla iguales a reglas-1.2 del núcleo (27 cuestionarios)', () async {
    final f = await _conSesion();
    expect(_esperado, hasLength(27));
    for (final e in _esperado.entries) {
      final (objetivo, horizonte, tolerancia) = e.key;
      final ev = await f.evaluar(Cuestionario(objetivoPrincipal: objetivo, horizonteMeses: horizonte, toleranciaRiesgo: tolerancia));
      final r = ev.recomendacion;
      final motivo = '$objetivo/$horizonte/$tolerancia';
      expect(ev.perfilResultante, e.value, reason: motivo);
      final (dist, regla) = _tablaNucleo[e.value]!;
      expect({for (final d in r.distribucion) d.instrumento: d.porcentajePb}, dist, reason: motivo);
      expect(r.distribucion.fold<int>(0, (s, d) => s + d.porcentajePb), 10000, reason: 'R-23 $motivo');
      for (final d in r.distribucion) {
        expect(d.nivelRiesgo, _riesgoNucleo[d.instrumento], reason: motivo);
      }
      // ordenada por porcentaje descendente, como la devuelve el núcleo
      final pbs = [for (final d in r.distribucion) d.porcentajePb];
      expect(pbs, [...pbs]..sort((a, b) => b.compareTo(a)), reason: motivo);
      expect(r.reglaSugerida!.tipo, TipoRegla.pctIngreso, reason: motivo);
      expect(r.reglaSugerida!.porcentajePb, regla, reason: motivo);
      expect(r.versionModelo, 'reglas-1.2 / sim-llm-1.0 (demo)');
    }
  });

  test('el texto es el respaldo del núcleo: formato es-VE, aviso y nunca "la mayor parte en dólares" para el dinámico', () async {
    final f = await _conSesion();
    final din = await f.evaluar(const Cuestionario(objetivoPrincipal: 'crecer', horizonteMeses: 36, toleranciaRiesgo: 'alta'));
    expect(din.perfilResultante, 'dinamico');
    expect(din.recomendacion.explicacion, startsWith('Tu perfil es dinámico porque tu objetivo es «crecer» a 36 meses'));
    expect(din.recomendacion.explicacion, contains('5 % en Bs, 35 % en USD, 45 % en stablecoin y 15 % en plazo fijo'));
    expect(din.recomendacion.explicacion, contains('La mayor parte queda en divisas (USD y stablecoin)'));
    expect(din.recomendacion.explicacion, isNot(contains('mayor parte en dólares')));
    expect(din.recomendacion.explicacion, contains('apartar 15 % de cada ingreso'));
    expect(din.recomendacion.explicacion, endsWith('Es una simulación informativa, no asesoría financiera.'));
    final cons = await f.evaluar(const Cuestionario(objetivoPrincipal: 'proteger', horizonteMeses: 1, toleranciaRiesgo: 'baja'));
    expect(cons.recomendacion.explicacion, contains('a 1 mes con tolerancia baja'));
    expect(cons.recomendacion.explicacion, contains('apartar 8 % de cada ingreso'));
    expect(cons.recomendacion.disclaimer, contains('no constituye asesoría'));
  });

  test('una recomendación ya decidida no se puede decidir de nuevo (409 CONFLICTO, como el núcleo)', () async {
    final f = await _conSesion();
    final ev = await f.evaluar(const Cuestionario(objetivoPrincipal: 'proteger', horizonteMeses: 6, toleranciaRiesgo: 'baja'));
    final pin = await f.stepUp(pin: FakeApi.pinDemo);
    final id = ev.recomendacion.idRecomendacion;
    final d = await f.decidir(id, aceptar: false, entendioExplicacion: true, stepUp: pin.token);
    expect(d.estatus, 'rechazada');
    await expectLater(
      f.decidir(id, aceptar: true, entendioExplicacion: true, stepUp: pin.token),
      throwsA(isA<ApiException>().having((e) => e.codigo, 'codigo', 'CONFLICTO').having((e) => e.statusCode, 'status', 409)),
    );
  });

  test('réplica de reglas-1.2 con rasgos financieros no demo (penalizaciones de ingreso y volatilidad)', () {
    // R1 + volatilidad ≥ 3 000: crecer(2) + 36m(2) + alta(2) − 1 − 1 = 4 → moderado (igual que el núcleo)
    final (perfil, puntaje, _, regla) = FakeApi.clasificarReglas12(
        objetivoPrincipal: 'crecer', horizonteMeses: 36, toleranciaRiesgo: 'alta', rangoIngreso: 'R1', volatilidadSaldoPb: 3000);
    expect(puntaje, 4);
    expect(perfil, 'moderado');
    expect(regla, 1200);
    // R5: proteger(0) + 3m(0) + baja(0) + 1 = 1 → conservador
    expect(FakeApi.clasificarReglas12(objetivoPrincipal: 'proteger', horizonteMeses: 3, toleranciaRiesgo: 'baja', rangoIngreso: 'R5').$1,
        'conservador');
    expect(FakeApi.porcentajeEsVe(1250), '12,50 %');
    expect(FakeApi.porcentajeEsVe(1205), '12,05 %');
  });
}
