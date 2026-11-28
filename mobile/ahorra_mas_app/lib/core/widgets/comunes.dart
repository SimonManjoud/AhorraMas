import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../api/api_exception.dart';
import '../theme/app_theme.dart';
import 'texto_enfasis.dart';

/// Pinta un [AsyncValue] con estados de carga y error uniformes.
///
/// Carga: [LaminaEsqueleto] estática (sin brillos ni giros: DESIGN.md prohíbe el shimmer), para
/// que el contenido no "salte" al llegar. Error: [VistaError], anunciada al lector de pantalla.
class VistaAsync<T> extends StatelessWidget {
  const VistaAsync({
    super.key,
    required this.valor,
    required this.datos,
    this.alReintentar,
    this.cargando,
  });

  final AsyncValue<T> valor;
  final Widget Function(T datos) datos;
  final VoidCallback? alReintentar;
  final Widget? cargando;

  @override
  Widget build(BuildContext context) {
    return valor.when(
      skipLoadingOnRefresh: true,
      skipLoadingOnReload: true,
      data: datos,
      loading: () => cargando ?? const LaminaEsqueleto(),
      error: (e, _) => VistaError(error: e, alReintentar: alReintentar),
    );
  }
}

/// Carga: renglones planos en Hoja Honda con la forma de los asientos que vienen (un título y
/// tres renglones). Es estática a propósito (sin brillo) y se anuncia como "Cargando…".
class LaminaEsqueleto extends StatelessWidget {
  const LaminaEsqueleto({super.key, this.lineas = 3});

  /// Barras de texto bajo el titular simulado.
  final int lineas;

  @override
  Widget build(BuildContext context) {
    final c = AhorraColores.of(context);
    Widget barra(double factor, double alto) => FractionallySizedBox(
          alignment: Alignment.centerLeft,
          widthFactor: factor,
          child: Container(height: alto, color: c.hojaHonda),
        );
    const anchos = [0.62, 0.48, 0.56, 0.4];
    return Align(
      alignment: Alignment.topCenter,
      child: Semantics(
        label: 'Cargando…',
        liveRegion: true,
        excludeSemantics: true,
        child: Padding(
          padding: const EdgeInsets.symmetric(vertical: 8),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.stretch,
            mainAxisSize: MainAxisSize.min,
            children: [
              barra(0.4, 16),
              const SizedBox(height: 8),
              Container(height: 2, color: c.hojaHonda),
              for (var i = 0; i < lineas; i++)
                Container(
                  height: 52,
                  decoration: BoxDecoration(border: Border(bottom: BorderSide(color: c.reglaSuave))),
                  alignment: Alignment.centerLeft,
                  child: Row(
                    children: [
                      Expanded(child: barra(anchos[i % anchos.length], 12)),
                      const SizedBox(width: 24),
                      Container(width: 64, height: 12, color: c.hojaHonda),
                    ],
                  ),
                ),
            ],
          ),
        ),
      ),
    );
  }
}

/// Error de carga: qué pasó (título), el mensaje del contrato y cómo seguir ("Reintentar").
/// Se anuncia al lector de pantalla (`liveRegion`).
class VistaError extends StatelessWidget {
  const VistaError({super.key, required this.error, this.alReintentar});

  final Object error;
  final VoidCallback? alReintentar;

  @override
  Widget build(BuildContext context) {
    final c = AhorraColores.of(context);
    final t = Theme.of(context).textTheme;
    final kyc = error is ApiException && (error as ApiException).kycPendiente;
    return Semantics(
      liveRegion: true,
      container: true,
      child: Padding(
        padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 16),
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            Container(
              width: 56,
              height: 56,
              decoration: BoxDecoration(color: c.hojaHonda, borderRadius: BorderRadius.circular(8)),
              child: Icon(kyc ? Icons.badge_outlined : Icons.cloud_off_outlined, size: 28, color: c.tintaGris),
            ),
            const SizedBox(height: 12),
            Text(
              kyc ? 'Falta completar tu verificación' : 'No pudimos cargar esto',
              textAlign: TextAlign.center,
              style: t.titleMedium?.copyWith(color: c.tinta),
            ),
            const SizedBox(height: 6),
            Text(
              mensajeDeError(error),
              textAlign: TextAlign.center,
              style: t.bodyMedium?.copyWith(color: c.tintaGris),
            ),
            if (alReintentar != null) ...[
              const SizedBox(height: 14),
              OutlinedButton.icon(
                onPressed: alReintentar,
                icon: const Icon(Icons.refresh),
                label: const Text('Reintentar'),
              ),
            ],
          ],
        ),
      ),
    );
  }
}

/// Estado vacío: un icono sobrio, qué falta y qué hacer (voz de marca: tuteo, sin disculpas).
class EstadoVacio extends StatelessWidget {
  const EstadoVacio({
    super.key,
    required this.icono,
    required this.titulo,
    required this.texto,
    this.accion,
    this.alAccionar,
    this.enLamina = true,
  });

  final IconData icono;
  final String titulo;
  final String texto;

  /// Etiqueta del botón de acción (opcional) y su manejador.
  final String? accion;
  final VoidCallback? alAccionar;

  /// `true`: va dentro de una lámina; `false`: sobre el fondo (p. ej. dentro de otra lámina).
  final bool enLamina;

  @override
  Widget build(BuildContext context) {
    final c = AhorraColores.of(context);
    final t = Theme.of(context).textTheme;
    final contenido = Row(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Container(
          width: 40,
          height: 40,
          decoration: BoxDecoration(color: c.hojaHonda, borderRadius: BorderRadius.circular(6)),
          child: Icon(icono, size: 20, color: c.tintaGris),
        ),
        const SizedBox(width: 14),
        Expanded(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text(titulo, style: t.titleSmall?.copyWith(color: c.tinta, fontWeight: FontWeight.w700)),
              const SizedBox(height: 4),
              Text(texto, style: t.bodySmall?.copyWith(color: c.tintaGris)),
              if (accion != null && alAccionar != null) ...[
                const SizedBox(height: 8),
                Align(
                  alignment: Alignment.centerLeft,
                  child: OutlinedButton(onPressed: alAccionar, child: Text(accion!)),
                ),
              ],
            ],
          ),
        ),
      ],
    );
    if (!enLamina) return Padding(padding: const EdgeInsets.symmetric(vertical: 8), child: contenido);
    return Container(
      width: double.infinity,
      padding: const EdgeInsets.all(18),
      decoration: BoxDecoration(
        color: c.superficie,
        borderRadius: BorderRadius.circular(14),
        border: Border.all(color: c.reglaSuave),
      ),
      child: contenido,
    );
  }
}

/// Aviso legal de simulación (Espejo de Impacto y asistente IA).
class AvisoSimulacion extends StatelessWidget {
  const AvisoSimulacion({super.key, required this.texto});

  final String texto;

  static const textoBase = 'Simulación informativa, no asesoría.';

  @override
  Widget build(BuildContext context) {
    final cs = Theme.of(context).colorScheme;
    return Container(
      padding: const EdgeInsets.symmetric(vertical: 10),
      decoration: BoxDecoration(
        border: Border(top: BorderSide(color: cs.outlineVariant), bottom: BorderSide(color: cs.outlineVariant)),
      ),
      child: Row(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Icon(Icons.info_outline, size: 18, color: cs.onSurfaceVariant),
          const SizedBox(width: 8),
          Expanded(
            child: Text(
              texto.toLowerCase().contains('no asesor') ? texto : '$textoBase $texto',
              style: Theme.of(context)
                  .textTheme
                  .bodySmall
                  ?.copyWith(color: cs.onSurfaceVariant, fontStyle: FontStyle.italic),
            ),
          ),
        ],
      ),
    );
  }
}

/// Recordatorio de la regla de oro: nunca pedimos claves del banco.
class AvisoSinClaves extends StatelessWidget {
  const AvisoSinClaves({super.key, this.compacto = false, this.color});

  final bool compacto;

  /// Color del texto y del candado (p. ej. Sobre Tapa Tenue cuando va sobre la tapa vino).
  final Color? color;

  @override
  Widget build(BuildContext context) {
    final cs = Theme.of(context).colorScheme;
    final tinta = color ?? cs.onSurfaceVariant;
    return Row(
      children: [
        Icon(Icons.lock_outline, size: compacto ? 14 : 18, color: tinta),
        const SizedBox(width: 6),
        Expanded(
          child: Text(
            'Ahorra+ nunca te pedirá la clave de tu banco.',
            style: (compacto ? Theme.of(context).textTheme.bodySmall : Theme.of(context).textTheme.bodyMedium)
                ?.copyWith(color: tinta),
          ),
        ),
      ],
    );
  }
}

class TituloSeccion extends StatelessWidget {
  const TituloSeccion(this.texto, {super.key, this.accion});

  final String texto;
  final Widget? accion;

  /// Mismo aspecto que un encabezado de folio de la libreta: título en Archivo 800 y regla de
  /// 2 px en Tinta debajo.
  @override
  Widget build(BuildContext context) {
    final c = AhorraColores.of(context);
    return Padding(
      padding: const EdgeInsets.fromLTRB(0, 22, 0, 8),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: [
          Row(
            crossAxisAlignment: CrossAxisAlignment.end,
            children: [
              Expanded(
                child: Text(
                  texto,
                  style: Theme.of(context)
                      .textTheme
                      .titleMedium
                      ?.copyWith(fontWeight: FontWeight.w800, letterSpacing: -0.2, color: c.tinta),
                ),
              ),
              ?accion,
            ],
          ),
          const SizedBox(height: 6),
          Container(height: 2, color: c.tinta),
        ],
      ),
    );
  }
}

/// Chip de estado con color.
class EtiquetaEstado extends StatelessWidget {
  const EtiquetaEstado({super.key, required this.texto, required this.color, this.icono});

  final String texto;
  final Color color;
  final IconData? icono;

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 3),
      decoration: BoxDecoration(
        color: color.withValues(alpha: 0.08),
        borderRadius: BorderRadius.circular(6),
        border: Border.all(color: color.withValues(alpha: 0.5)),
      ),
      child: Row(
        mainAxisSize: MainAxisSize.min,
        children: [
          if (icono != null) ...[Icon(icono, size: 14, color: color), const SizedBox(width: 4)],
          Flexible(
            child: Text(texto,
                overflow: TextOverflow.ellipsis,
                style: TextStyle(fontFamily: AppTheme.familia, color: color, fontWeight: FontWeight.w700, fontSize: 12)),
          ),
        ],
      ),
    );
  }
}

/// Muestra un error de operación en un SnackBar.
void mostrarError(BuildContext context, Object error) {
  if (!context.mounted) return;
  ScaffoldMessenger.of(context)
    ..hideCurrentSnackBar()
    ..showSnackBar(SnackBar(
      content: TextoEnfasis(mensajeDeError(error)),
      backgroundColor: AhorraColores.of(context).peligro,
      behavior: SnackBarBehavior.floating,
    ));
}

void mostrarMensaje(BuildContext context, String mensaje) {
  if (!context.mounted) return;
  ScaffoldMessenger.of(context)
    ..hideCurrentSnackBar()
    ..showSnackBar(SnackBar(content: TextoEnfasis(mensaje), behavior: SnackBarBehavior.floating));
}

/// Tono del botón de aceptar en [confirmar].
enum TonoConfirmacion {
  /// Botón primario de la app (tapa vino).
  normal,

  /// Acción destructiva de verdad (cancelar meta, revocar vínculo o dispositivo): Tinta Roja.
  peligro,

  /// Romper un compromiso suave (Sello): cuesta el multiplicador, **nunca dinero**, así que no
  /// se pinta como peligro (CLAUDE.md §4.9, DESIGN.md Don't): botón en la tapa vino.
  compromiso,
}

Future<bool> confirmar(
  BuildContext context, {
  required String titulo,
  required String mensaje,
  String aceptar = 'Continuar',
  bool peligroso = false,
  TonoConfirmacion? tono,
}) async {
  final efectivo = tono ?? (peligroso ? TonoConfirmacion.peligro : TonoConfirmacion.normal);
  final r = await showDialog<bool>(
    context: context,
    builder: (ctx) {
      final c = AhorraColores.of(ctx);
      return AlertDialog(
        title: Text(titulo),
        content: TextoEnfasis(mensaje),
        actions: [
          TextButton(onPressed: () => Navigator.pop(ctx, false), child: const Text('Cancelar')),
          FilledButton(
            style: switch (efectivo) {
              TonoConfirmacion.peligro => FilledButton.styleFrom(backgroundColor: c.peligro),
              TonoConfirmacion.compromiso =>
                FilledButton.styleFrom(backgroundColor: c.tapa, foregroundColor: c.sobreTapa),
              TonoConfirmacion.normal => null,
            },
            onPressed: () => Navigator.pop(ctx, true),
            child: Text(aceptar),
          ),
        ],
      );
    },
  );
  return r ?? false;
}
