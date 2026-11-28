import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';

import '../../../core/api/api_exception.dart';
import '../../../core/di/providers.dart';
import '../../../core/money/dinero.dart';
import '../../../core/session/session_controller.dart';
import '../../../core/storage/almacen_seguro.dart';
import '../../../core/theme/app_theme.dart';
import '../../../core/util/fechas.dart';
import '../../../core/widgets/comunes.dart';
import '../../../core/widgets/libreta.dart';
import '../../../core/widgets/teclado_pin.dart';
import '../domain/recuerdo_equipo.dart';
import '../domain/saldo_rapido_service.dart';
import 'auth_providers.dart';

/// Ingreso en dos pasos: 1) cédula; 2) "Mis bancos" (desplegable) y PIN.
///
/// Los bancos que se listan son los que este equipo recuerda del último ingreso (sin montos).
/// Los montos por banco solo aparecen si el saldo rápido está activo en este equipo de confianza.
class LoginScreen extends ConsumerStatefulWidget {
  const LoginScreen({super.key});

  @override
  ConsumerState<LoginScreen> createState() => _LoginScreenState();
}

class _LoginScreenState extends ConsumerState<LoginScreen> {
  final _cedula = TextEditingController();
  String _nacionalidad = 'V';
  int _paso = 0;
  String _pin = '';
  bool _ocupado = false;
  String? _error;
  RecuerdoEquipo? _recuerdo;

  @override
  void initState() {
    super.initState();
    _cargarUltimaCedula();
  }

  Future<void> _cargarUltimaCedula() async {
    final almacen = ref.read(almacenSeguroProvider);
    final c = await almacen.leer(ClavesAlmacen.ultimaCedula);
    final n = await almacen.leer(ClavesAlmacen.ultimaNacionalidad);
    final r = await ref.read(recuerdoEquipoServiceProvider).leer();
    if (!mounted) return;
    setState(() {
      if (c != null && _cedula.text.isEmpty) _cedula.text = _CedulaConPuntos.agrupar(c);
      if (n != null) _nacionalidad = n;
      _recuerdo = r;
    });
  }

  @override
  void dispose() {
    _cedula.dispose();
    super.dispose();
  }

  int? get _cedulaValida {
    final c = int.tryParse(_cedula.text.replaceAll(RegExp(r'\D'), ''));
    return c == null || c <= 0 ? null : c;
  }

  /// El recuerdo del equipo solo se usa si es de la cédula escrita.
  RecuerdoEquipo? get _recuerdoDeEsta {
    final c = _cedulaValida;
    final r = _recuerdo;
    return c != null && r != null && r.esDe(_nacionalidad, c) ? r : null;
  }

  void _continuar() {
    if (_cedulaValida == null) {
      setState(() => _error = 'Escribe tu número de cédula.');
      return;
    }
    FocusScope.of(context).unfocus();
    setState(() {
      _paso = 1;
      _error = null;
      _pin = '';
    });
  }

  void _volver() => setState(() {
        _paso = 0;
        _error = null;
        _pin = '';
      });

  void _digito(String d) {
    if (_pin.length >= 6) return;
    setState(() {
      _pin += d;
      _error = null;
    });
  }

  void _borrar() {
    if (_pin.isEmpty) return;
    setState(() => _pin = _pin.substring(0, _pin.length - 1));
  }

  Future<void> _entrar() async {
    final cedula = _cedulaValida;
    if (cedula == null) {
      _volver();
      return;
    }
    if (_pin.length < 4) {
      setState(() => _error = 'El PIN tiene entre 4 y 6 dígitos.');
      return;
    }
    setState(() {
      _ocupado = true;
      _error = null;
    });
    try {
      final dispositivo = await ref.read(dispositivoProvider.future);
      final sesion = await ref.read(authRepositoryProvider).login(
            nacionalidadDoc: _nacionalidad,
            cedula: cedula,
            pin: _pin,
            dispositivo: dispositivo,
          );
      final almacen = ref.read(almacenSeguroProvider);
      // Si entra otra persona en este equipo, el saldo rápido del usuario anterior se anula aquí.
      if (_recuerdo != null && !_recuerdo!.esDe(_nacionalidad, cedula)) {
        await ref.read(saldoRapidoServiceProvider).limpiarLocal();
      }
      await almacen.escribir(ClavesAlmacen.ultimaCedula, '$cedula');
      await almacen.escribir(ClavesAlmacen.ultimaNacionalidad, _nacionalidad);
      await ref.read(recuerdoEquipoServiceProvider).recordarUsuario(
            nacionalidad: _nacionalidad,
            cedula: cedula,
            primerNombre: sesion.usuario.primerNombre,
          );
      ref.read(sessionProvider.notifier).iniciar(sesion);
    } catch (e) {
      if (!mounted) return;
      setState(() {
        _error = mensajeDeError(e);
        _pin = '';
        _ocupado = false;
      });
      // Si se bloqueó el dispositivo, el saldo rápido queda anulado.
      ref.invalidate(saldoRapidoActivoProvider);
    }
  }

  @override
  Widget build(BuildContext context) {
    final reducir = MediaQuery.maybeDisableAnimationsOf(context) ?? false;
    final c = AhorraColores.of(context);
    return PopScope(
      canPop: _paso == 0,
      onPopInvokedWithResult: (hecho, _) {
        if (!hecho && _paso == 1) _volver();
      },
      child: Scaffold(
        // Paso 1: la pantalla entera es la tapa de la libreta (a sangre bajo la barra de estado).
        backgroundColor: _paso == 0 ? c.tapa : c.hoja,
        body: AnnotatedRegion<SystemUiOverlayStyle>(
          value: SystemUiOverlayStyle.light.copyWith(statusBarColor: Colors.transparent),
          child: Center(
            child: ConstrainedBox(
              constraints: const BoxConstraints(maxWidth: 440),
              // Entre pasos, un fundido corto (sin deslizamiento).
              child: AnimatedSwitcher(
                duration: reducir ? Duration.zero : const Duration(milliseconds: 180),
                child: _paso == 0 ? _pasoCedula(context) : _pasoPin(context),
              ),
            ),
          ),
        ),
      ),
    );
  }

  /// Paso 1: la tapa cerrada. Tapa vino cosida con la marca, el grabado "Libreta de ahorro", el
  /// saludo y la etiqueta del titular (la única superficie clara), donde se escribe la cédula.
  Widget _pasoCedula(BuildContext context) {
    final t = Theme.of(context).textTheme;
    final cs = Theme.of(context).colorScheme;
    final c = AhorraColores.of(context);
    final config = ref.watch(appConfigProvider);
    final expirada = ref.read(sessionProvider.notifier).expiradaPorServidor;
    final nombre = _recuerdo?.primerNombre ?? '';
    final arriba = MediaQuery.paddingOf(context).top;
    // La tapa sigue a sangre, pero el contenido no queda bajo la barra de navegación (E-8).
    final abajo = MediaQuery.paddingOf(context).bottom;
    return TapaLibreta(
      key: const ValueKey('paso-cedula'),
      child: LayoutBuilder(
        builder: (context, limites) => SingleChildScrollView(
          child: ConstrainedBox(
            constraints: BoxConstraints(minHeight: limites.maxHeight),
            child: IntrinsicHeight(
              child: Padding(
                padding: EdgeInsets.fromLTRB(28, arriba + 26, 28, 26 + abajo),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.stretch,
                  children: [
                    _PortadaLogin(
                      saludo: nombre.isEmpty ? 'Hola de nuevo' : 'Hola de nuevo, $nombre',
                      demo: config.fakeApi,
                    ),
                    const SizedBox(height: 26),
                    _EtiquetaTitular(
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.stretch,
                        children: [
                          if (expirada)
                            Padding(
                              padding: const EdgeInsets.only(bottom: 12),
                              child: Row(
                                children: [
                                  Icon(Icons.schedule_rounded, size: 18, color: cs.error),
                                  const SizedBox(width: 8),
                                  Expanded(
                                    child: Text('Tu sesión expiró. Vuelve a ingresar.',
                                        style: t.bodyMedium?.copyWith(color: cs.error)),
                                  ),
                                ],
                              ),
                            ),
                          Text('Ingresa con tu cédula', style: t.titleMedium?.copyWith(fontWeight: FontWeight.w800)),
                          const SizedBox(height: 2),
                          Text('Luego te pediremos tu PIN de Ahorra+.', style: t.bodySmall?.copyWith(color: c.tintaGris)),
                          const SizedBox(height: 14),
                          _CampoCedula(
                            controlador: _cedula,
                            nacionalidad: _nacionalidad,
                            error: _error,
                            alCambiarNacionalidad: (n) => setState(() => _nacionalidad = n),
                            alEscribir: () {
                              if (_error != null) setState(() => _error = null);
                            },
                            alEnviar: _continuar,
                          ),
                        ],
                      ),
                    ),
                    const SizedBox(height: 18),
                    // Sobre la tapa el primario se invierte: papel con letra vino.
                    FilledButton(
                      key: const ValueKey('login-continuar'),
                      onPressed: _continuar,
                      style: FilledButton.styleFrom(backgroundColor: c.sobreTapa, foregroundColor: c.tapa),
                      child: const Row(
                        mainAxisSize: MainAxisSize.min,
                        children: [
                          Text('Continuar'),
                          SizedBox(width: 8),
                          Icon(Icons.arrow_forward_rounded, size: 20),
                        ],
                      ),
                    ),
                    const Spacer(),
                    const SizedBox(height: 18),
                    Center(
                      child: TextButton(
                        onPressed: () => context.push('/registro'),
                        style: TextButton.styleFrom(foregroundColor: c.sobreTapa),
                        child: Text.rich(
                          TextSpan(children: [
                            TextSpan(
                              text: '¿No tienes cuenta? ',
                              style: TextStyle(color: c.sobreTapaTenue, fontWeight: FontWeight.w500),
                            ),
                            const TextSpan(text: 'Regístrate'),
                          ]),
                        ),
                      ),
                    ),
                    const SizedBox(height: 8),
                    AvisoSinClaves(compacto: true, color: c.sobreTapaTenue),
                    if (config.fakeApi) ...[
                      const SizedBox(height: 8),
                      Text('Demo: V-12.345.678 - PIN 1234',
                          textAlign: TextAlign.center, style: t.bodySmall?.copyWith(color: c.sobreTapaTenue)),
                    ],
                  ],
                ),
              ),
            ),
          ),
        ),
      ),
    );
  }

  /// Paso 2: la libreta abierta en el PIN. Una franja de tapa continúa el objeto del paso 1 (con
  /// la cédula en su etiqueta); debajo, en la hoja, Mis bancos y el teclado plano.
  Widget _pasoPin(BuildContext context) {
    final t = Theme.of(context).textTheme;
    final cs = Theme.of(context).colorScheme;
    final c = AhorraColores.of(context);
    final recuerdo = _recuerdoDeEsta;
    final saldoActivo = (ref.watch(saldoRapidoActivoProvider).value ?? false) && recuerdo != null;
    final arriba = MediaQuery.paddingOf(context).top;
    return ListView(
      key: const ValueKey('paso-pin'),
      // Arriba la franja va a sangre; abajo se respeta la barra de navegación (E-8).
      padding: EdgeInsets.only(bottom: MediaQuery.paddingOf(context).bottom),
      children: [
        TapaLibreta.franja(
          relleno: EdgeInsets.fromLTRB(8, arriba + 8, 20, 24),
          child: Row(
            children: [
              IconButton(
                key: const ValueKey('login-volver'),
                tooltip: 'Cambiar cédula',
                color: c.sobreTapa,
                onPressed: _ocupado ? null : _volver,
                icon: const Icon(Icons.arrow_back_rounded),
              ),
              const SizedBox(width: 6),
              Container(
                padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 6),
                decoration: BoxDecoration(color: c.superficie, borderRadius: BorderRadius.circular(4)),
                child: Row(
                  mainAxisSize: MainAxisSize.min,
                  children: [
                    Icon(Icons.badge_outlined, size: 16, color: c.tintaGris),
                    const SizedBox(width: 6),
                    Text('$_nacionalidad-${_CedulaConPuntos.agrupar(_cedula.text)}',
                        style: AppTheme.cifra(tamano: 14, peso: FontWeight.w700, color: c.tinta)),
                  ],
                ),
              ),
            ],
          ),
        ),
        Padding(
          padding: const EdgeInsets.fromLTRB(20, 18, 20, 24),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.stretch,
            children: [
              Text(
                recuerdo == null || recuerdo.primerNombre.isEmpty
                    ? 'Ingresa tu PIN'
                    : 'Hola de nuevo, ${recuerdo.primerNombre}',
                style: t.headlineMedium,
              ),
              const SizedBox(height: 4),
              _MisBancos(recuerdo: recuerdo, saldoActivo: saldoActivo),
              const SizedBox(height: 26),
              Center(child: Text('Tu PIN de Ahorra+', style: t.titleSmall?.copyWith(color: cs.onSurfaceVariant))),
              const SizedBox(height: 12),
              PuntosPin(longitud: _pin.length, error: _error != null),
              if (_error != null) ...[
                const SizedBox(height: 10),
                Text(_error!, textAlign: TextAlign.center, style: TextStyle(color: cs.error)),
              ],
              const SizedBox(height: 14),
              TecladoPin(alDigito: _digito, alBorrar: _borrar, habilitado: !_ocupado),
              const SizedBox(height: 18),
              FilledButton(
                key: const ValueKey('login-entrar'),
                onPressed: _ocupado ? null : _entrar,
                child: _ocupado
                    ? const SizedBox(width: 22, height: 22, child: CircularProgressIndicator(strokeWidth: 2.5))
                    : const Text('Entrar'),
              ),
            ],
          ),
        ),
      ],
    );
  }
}

/// Encabezado de la tapa: marca invertida, "Modo demo" como etiqueta, el grabado "Libreta de
/// ahorro", el saludo y la frase. Sin degradado (UI-08) y sin chips de beneficios.
class _PortadaLogin extends StatelessWidget {
  const _PortadaLogin({required this.saludo, required this.demo});

  final String saludo;
  final bool demo;

  @override
  Widget build(BuildContext context) {
    final c = AhorraColores.of(context);
    final t = Theme.of(context).textTheme;
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Row(
          children: [
            Container(
              width: 40,
              height: 40,
              decoration: BoxDecoration(color: c.sobreTapa, borderRadius: BorderRadius.circular(6)),
              child: Icon(Icons.savings_rounded, color: c.tapa, size: 24),
            ),
            const SizedBox(width: 12),
            Expanded(
              child: Text('Ahorra+',
                  overflow: TextOverflow.ellipsis,
                  style: t.titleLarge?.copyWith(fontWeight: FontWeight.w800, color: c.sobreTapa)),
            ),
            if (demo)
              Container(
                padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 4),
                decoration: BoxDecoration(
                  borderRadius: BorderRadius.circular(4),
                  border: Border.all(color: c.sobreTapa.withValues(alpha: 0.4)),
                ),
                child: Text('Modo demo', style: t.labelMedium?.copyWith(color: c.sobreTapa)),
              ),
          ],
        ),
        const SizedBox(height: 40),
        Text(
          'Libreta de ahorro',
          style: TextStyle(
            fontFamily: AppTheme.familia,
            fontSize: 13,
            fontWeight: FontWeight.w600,
            letterSpacing: 0.8,
            color: c.sobreTapaTenue,
          ),
        ),
        const SizedBox(height: 6),
        Text(saludo,
            style: AppTheme.cifraCondensada(tamano: 48, peso: FontWeight.w800, color: c.sobreTapa, alto: 1.02, espaciado: -0.5)),
        const SizedBox(height: 10),
        Text(
          'Todo tu dinero en Bs y USD, a tasa BCV, en una sola libreta.',
          style: t.bodyLarge?.copyWith(color: c.sobreTapaTenue, height: 1.35),
        ),
      ],
    );
  }
}

/// Etiqueta del titular pegada en la tapa: papel claro con 6 px de radio y un filete interior de
/// 1 px a 3 dp, como la etiqueta blanca de una libreta de ahorro.
class _EtiquetaTitular extends StatelessWidget {
  const _EtiquetaTitular({required this.child});

  final Widget child;

  @override
  Widget build(BuildContext context) {
    final c = AhorraColores.of(context);
    return Material(
      color: c.superficie,
      borderRadius: BorderRadius.circular(6),
      child: Padding(
        padding: const EdgeInsets.all(3),
        child: Container(
          padding: const EdgeInsets.fromLTRB(16, 16, 16, 14),
          decoration: BoxDecoration(
            borderRadius: BorderRadius.circular(4),
            border: Border.all(color: c.reglaSuave),
          ),
          child: child,
        ),
      ),
    );
  }
}

/// Campo de la cédula: el selector V/E a la izquierda y el número escrito sobre su renglón en
/// cifras condensadas con puntos de miles (12.345.678).
class _CampoCedula extends StatelessWidget {
  const _CampoCedula({
    required this.controlador,
    required this.nacionalidad,
    required this.error,
    required this.alCambiarNacionalidad,
    required this.alEscribir,
    required this.alEnviar,
  });

  final TextEditingController controlador;
  final String nacionalidad;
  final String? error;
  final ValueChanged<String> alCambiarNacionalidad;
  final VoidCallback alEscribir;
  final VoidCallback alEnviar;

  @override
  Widget build(BuildContext context) {
    final c = AhorraColores.of(context);
    final cs = Theme.of(context).colorScheme;
    final t = Theme.of(context).textTheme;
    final hayError = error != null;
    return Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      children: [
        Container(
          height: 56,
          decoration: BoxDecoration(
            border: Border(bottom: BorderSide(color: hayError ? cs.error : c.tinta, width: hayError ? 2 : 1.5)),
          ),
          child: Row(
            children: [
              Container(
                padding: const EdgeInsets.all(3),
                // Píldora (UI-10, E-9) con el blanco de la base: segmentos de 40×46 y relleno 3 (E-20).
                decoration: BoxDecoration(color: c.hojaHonda, borderRadius: BorderRadius.circular(26)),
                child: Row(
                  mainAxisSize: MainAxisSize.min,
                  children: [
                    for (final n in const ['V', 'E'])
                      Semantics(
                        button: true,
                        selected: n == nacionalidad,
                        label: n == 'V' ? 'Venezolano' : 'Extranjero',
                        child: GestureDetector(
                          onTap: () => alCambiarNacionalidad(n),
                          child: AnimatedContainer(
                            duration: const Duration(milliseconds: 180),
                            width: 40,
                            height: 46,
                            alignment: Alignment.center,
                            decoration: BoxDecoration(
                              color: n == nacionalidad ? c.tapa : Colors.transparent,
                              borderRadius: BorderRadius.circular(23),
                            ),
                            child: Text(
                              n,
                              style: t.titleMedium?.copyWith(
                                fontWeight: FontWeight.w800,
                                color: n == nacionalidad ? c.sobreTapa : c.tintaGris,
                              ),
                            ),
                          ),
                        ),
                      ),
                  ],
                ),
              ),
              const SizedBox(width: 14),
              Expanded(
                child: TextField(
                  key: const ValueKey('login-cedula'),
                  controller: controlador,
                  keyboardType: TextInputType.number,
                  textInputAction: TextInputAction.next,
                  onSubmitted: (_) => alEnviar(),
                  onChanged: (_) => alEscribir(),
                  inputFormatters: [
                    FilteringTextInputFormatter.digitsOnly,
                    LengthLimitingTextInputFormatter(9),
                    _CedulaConPuntos(),
                  ],
                  style: AppTheme.cifraCondensada(tamano: 28, peso: FontWeight.w700, color: c.tinta, alto: 1.1),
                  cursorColor: c.tapa,
                  decoration: InputDecoration(
                    isDense: true,
                    contentPadding: EdgeInsets.zero,
                    filled: false,
                    border: InputBorder.none,
                    enabledBorder: InputBorder.none,
                    focusedBorder: InputBorder.none,
                    hintText: '12.345.678',
                    // Al 80 %: 4,70:1 en claro y 5,59:1 en oscuro sobre la etiqueta (A-5, E-7).
                    hintStyle: AppTheme.cifraCondensada(
                        tamano: 28, peso: FontWeight.w600, color: c.tintaGris.withValues(alpha: 0.80), alto: 1.1),
                  ),
                ),
              ),
            ],
          ),
        ),
        if (hayError)
          Padding(
            padding: const EdgeInsets.fromLTRB(0, 8, 0, 0),
            child: Row(
              children: [
                Icon(Icons.error_outline_rounded, size: 16, color: cs.error),
                const SizedBox(width: 6),
                Expanded(child: Text(error!, style: t.bodySmall?.copyWith(color: cs.error))),
              ],
            ),
          ),
      ],
    );
  }
}

/// Agrupa la cédula con puntos de miles mientras se escribe (12345678 → 12.345.678).
class _CedulaConPuntos extends TextInputFormatter {
  static String agrupar(String texto) {
    final d = texto.replaceAll(RegExp(r'\D'), '');
    final b = StringBuffer();
    for (var i = 0; i < d.length; i++) {
      if (i > 0 && (d.length - i) % 3 == 0) b.write('.');
      b.write(d[i]);
    }
    return b.toString();
  }

  @override
  TextEditingValue formatEditUpdate(TextEditingValue anterior, TextEditingValue nuevo) {
    final texto = agrupar(nuevo.text);
    return TextEditingValue(text: texto, selection: TextSelection.collapsed(offset: texto.length));
  }
}

/// Desplegable "Mis bancos": nombres que el equipo recuerda y, con saldo rápido activo,
/// el monto de cada institución (consultado con el token ligado a este equipo).
class _MisBancos extends ConsumerStatefulWidget {
  const _MisBancos({required this.recuerdo, required this.saldoActivo});

  final RecuerdoEquipo? recuerdo;
  final bool saldoActivo;

  @override
  ConsumerState<_MisBancos> createState() => _MisBancosState();
}

class _MisBancosState extends ConsumerState<_MisBancos> {
  bool _abierto = false;
  bool _cargando = false;
  ConsultaSaldoRapido? _consulta;
  String? _error;

  Future<void> _alternar() async {
    setState(() => _abierto = !_abierto);
    if (_abierto && widget.saldoActivo && _consulta == null && !_cargando) await _consultar();
  }

  Future<void> _consultar() async {
    setState(() {
      _cargando = true;
      _error = null;
    });
    try {
      final huella = (await ref.read(dispositivoProvider.future)).huella;
      final r = await ref.read(saldoRapidoServiceProvider).consultar(huella);
      if (!mounted) return;
      if (r == null) {
        ref.invalidate(saldoRapidoActivoProvider);
      } else {
        setState(() => _consulta = r);
      }
    } catch (e) {
      if (mounted) setState(() => _error = mensajeDeError(e));
    } finally {
      if (mounted) setState(() => _cargando = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    final c = AhorraColores.of(context);
    final t = Theme.of(context).textTheme;
    final recordados = widget.recuerdo?.bancos ?? const <BancoRecordado>[];
    final consulta = _consulta;
    final n = consulta?.saldo.bancos.length ?? recordados.length;
    final reducir = MediaQuery.maybeDisableAnimationsOf(context) ?? false;

    final String resumen;
    if (widget.saldoActivo) {
      resumen = 'Saldo rápido activo - toca para ver tus montos';
    } else if (recordados.isEmpty) {
      resumen = 'Se verán tras tu primer ingreso';
    } else {
      resumen = recordados.length <= 2
          ? recordados.map((b) => b.nombre).join(' y ')
          : '${recordados.take(2).map((b) => b.nombre).join(', ')} y ${recordados.length - 2} más';
    }

    // Encabezado de folio que se despliega: los bancos se asientan debajo, renglón por renglón.
    return Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      children: [
        Material(
          type: MaterialType.transparency,
          child: InkWell(
            key: const ValueKey('mis-bancos'),
            onTap: _alternar,
            child: Padding(
              padding: const EdgeInsets.only(top: 14),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.stretch,
                children: [
                  Row(
                    children: [
                      Expanded(
                        child: Column(
                          crossAxisAlignment: CrossAxisAlignment.start,
                          children: [
                            Text(n == 0 ? 'Mis bancos' : 'Mis bancos ($n)',
                                style: t.titleMedium?.copyWith(fontWeight: FontWeight.w800)),
                            const SizedBox(height: 2),
                            Text(resumen,
                                maxLines: 1,
                                overflow: TextOverflow.ellipsis,
                                style: t.bodySmall?.copyWith(color: c.tintaGris)),
                          ],
                        ),
                      ),
                      AnimatedRotation(
                        turns: _abierto ? 0.5 : 0,
                        duration: reducir ? Duration.zero : const Duration(milliseconds: 200),
                        child: Icon(Icons.expand_more_rounded, color: c.tintaGris),
                      ),
                    ],
                  ),
                  const SizedBox(height: 8),
                  ColoredBox(color: c.tinta, child: const SizedBox(height: 2, width: double.infinity)),
                ],
              ),
            ),
          ),
        ),
        AnimatedSize(
          duration: reducir ? Duration.zero : const Duration(milliseconds: 240),
          curve: Curves.easeOutCubic,
          alignment: Alignment.topCenter,
          child: _abierto ? _contenido(context, recordados, consulta) : const SizedBox(width: double.infinity),
        ),
      ],
    );
  }

  Widget _contenido(BuildContext context, List<BancoRecordado> recordados, ConsultaSaldoRapido? consulta) {
    final c = AhorraColores.of(context);
    final t = Theme.of(context).textTheme;
    final nota = t.bodySmall?.copyWith(color: c.tintaGris);
    final filas = <Widget>[];
    String n(int i) => (i + 1).toString().padLeft(2, '0');

    if (widget.saldoActivo && _cargando) {
      filas.add(const Padding(
        padding: EdgeInsets.all(16),
        child: Center(child: SizedBox(width: 22, height: 22, child: CircularProgressIndicator(strokeWidth: 2.5))),
      ));
    } else if (widget.saldoActivo && consulta != null) {
      final s = consulta.saldo;
      for (var i = 0; i < s.bancos.length; i++) {
        final b = s.bancos[i];
        filas.add(_FilaBanco(
            numero: n(i), nombre: b.nombre, cripto: b.esCripto, usd: Dinero.usd(b.totalUsdCts), bs: Dinero.bs(b.totalBsCts)));
      }
      filas.add(const SizedBox(height: 8));
      filas.add(const ReglaTotal());
      filas.add(Asiento(
        numero: '',
        concepto: 'Total',
        renglon: false,
        principal: Dinero.usd(s.totalUsdCts),
        secundaria: Dinero.bs(s.totalBsCts),
      ));
      filas.add(Padding(
        padding: const EdgeInsets.only(bottom: 6),
        child: Text(
          '${consulta.desdeCache ? 'Sin conexión - último conocido' : 'Actualizado'} ${Fechas.conHora(s.actualizadoEn)}',
          style: nota,
        ),
      ));
    } else {
      for (var i = 0; i < recordados.length; i++) {
        filas.add(_FilaBanco(numero: n(i), nombre: recordados[i].nombre, cripto: recordados[i].esCripto));
      }
      filas.add(Padding(
        padding: const EdgeInsets.fromLTRB(0, 10, 0, 6),
        child: Text(
          _error ??
              (recordados.isEmpty
                  ? 'Aún no conocemos tus bancos en este equipo. Aparecerán aquí después de tu primer ingreso.'
                  : 'Para ver cuánto tienes en cada banco sin ingresar, activa Saldo rápido en '
                      'Más → Perfil y seguridad. Solo funciona en este equipo.'),
          style: nota,
        ),
      ));
    }
    return Column(crossAxisAlignment: CrossAxisAlignment.stretch, children: filas);
  }
}

/// Un banco recordado como asiento: número de renglón, nombre y tipo; el monto solo con saldo
/// rápido activo (si no, "••••").
class _FilaBanco extends StatelessWidget {
  const _FilaBanco({required this.numero, required this.nombre, required this.cripto, this.usd, this.bs});

  final String numero;
  final String nombre;
  final bool cripto;
  final String? usd;
  final String? bs;

  @override
  Widget build(BuildContext context) {
    final c = AhorraColores.of(context);
    return Asiento(
      numero: numero,
      concepto: nombre,
      subconcepto: cripto ? 'Plataforma cripto' : 'Banco',
      principal: usd,
      secundaria: bs,
      monto: usd == null ? Text('••••', style: AppTheme.cifra(tamano: 14, color: c.tintaGris)) : null,
    );
  }
}
