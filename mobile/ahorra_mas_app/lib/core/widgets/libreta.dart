import 'dart:math' as math;

import 'package:flutter/material.dart';

import '../theme/app_theme.dart';

/// Objetos de la "Libreta de ahorro" (DESIGN.md, versión 3): la tapa vino cosida, la hoja con
/// encabezados de folio y asientos en renglones horizontales, el doble subrayado del total, el
/// talón del comprobante, el sello de goma estampado, las marcas de racha y la escalera de la tasa.
///
/// Geometría en `double` (ángulos, anchos, posiciones): nunca montos. El dinero llega ya
/// formateado por `Dinero` (R-01).

/// Fondo de la app: la hoja de la libreta, verde pálido liso (sin tramas ni rayas).
class FondoHoja extends StatelessWidget {
  const FondoHoja({super.key, required this.child});

  final Widget child;

  @override
  Widget build(BuildContext context) => ColoredBox(color: AhorraColores.of(context).hoja, child: child);
}

/// Tipo de papel de una [Lamina].
enum EstiloLamina {
  /// Lámina por defecto (pantallas no rediseñadas, UI-11): 14 px y borde de 1 px.
  tarjeta,

  /// Folio de la hoja: sin relleno, sin borde y sin radio. El contenido vive sobre el papel.
  folio,

  /// Talón del comprobante: borde dentado arriba y abajo, como un recibo cortado.
  recibo,
}

/// Lámina: "otro papel" sobre la hoja (o un folio de la propia hoja, según [estilo]).
class Lamina extends StatelessWidget {
  const Lamina({
    super.key,
    required this.child,
    this.relleno = const EdgeInsets.all(18),
    this.color,
    this.onTap,
    this.estilo = EstiloLamina.tarjeta,
  });

  final Widget child;
  final EdgeInsets relleno;
  final Color? color;
  final VoidCallback? onTap;
  final EstiloLamina estilo;

  @override
  Widget build(BuildContext context) {
    final c = AhorraColores.of(context);
    switch (estilo) {
      case EstiloLamina.tarjeta:
        return Material(
          color: color ?? c.superficie,
          shape: RoundedRectangleBorder(
            borderRadius: BorderRadius.circular(14),
            side: BorderSide(color: c.reglaSuave),
          ),
          clipBehavior: Clip.antiAlias,
          child: InkWell(onTap: onTap, child: Padding(padding: relleno, child: child)),
        );
      case EstiloLamina.folio:
        return Material(
          type: MaterialType.transparency,
          child: InkWell(onTap: onTap, child: Padding(padding: relleno, child: child)),
        );
      case EstiloLamina.recibo:
        const diente = BordeTalon.alto;
        return CustomPaint(
          foregroundPainter: _ContornoTalon(color: c.regla),
          child: ClipPath(
            clipper: const BordeTalon(),
            child: Material(
              color: color ?? c.superficie,
              child: InkWell(
                onTap: onTap,
                child: Padding(
                  padding: relleno.copyWith(top: relleno.top + diente, bottom: relleno.bottom + diente),
                  child: child,
                ),
              ),
            ),
          ),
        );
    }
  }
}

/// Borde dentado del talón (dientes de 8 dp arriba y abajo).
class BordeTalon extends CustomClipper<Path> {
  const BordeTalon();

  static const ancho = 8.0;
  static const alto = 4.0;

  static Path ruta(Size s) {
    final n = math.max(1, (s.width / ancho).floor());
    final paso = s.width / n;
    final p = Path()..moveTo(0, alto);
    for (var i = 0; i < n; i++) {
      p
        ..lineTo(paso * i + paso / 2, 0)
        ..lineTo(paso * (i + 1), alto);
    }
    p.lineTo(s.width, s.height - alto);
    for (var i = n; i > 0; i--) {
      p
        ..lineTo(paso * i - paso / 2, s.height)
        ..lineTo(paso * (i - 1), s.height - alto);
    }
    return p..close();
  }

  @override
  Path getClip(Size size) => ruta(size);

  @override
  bool shouldReclip(BordeTalon oldClipper) => false;
}

class _ContornoTalon extends CustomPainter {
  _ContornoTalon({required this.color});

  final Color color;

  @override
  void paint(Canvas canvas, Size size) {
    canvas.drawPath(
      BordeTalon.ruta(size),
      Paint()
        ..color = color
        ..style = PaintingStyle.stroke
        ..strokeWidth = 1,
    );
  }

  @override
  bool shouldRepaint(_ContornoTalon old) => old.color != color;
}

/// Dónde corre la costura de la [TapaLibreta].
enum CosturaTapa { rectangulo, abajo }

/// Tapa de vinilo vino, plana y a sangre (sin degradado, sin sombra), con su costura de pespunte.
class TapaLibreta extends StatelessWidget {
  const TapaLibreta({
    super.key,
    required this.child,
    this.costura = CosturaTapa.rectangulo,
    this.relleno = EdgeInsets.zero,
  });

  /// Franja compacta de tapa (paso del PIN): costura solo en el borde inferior.
  const TapaLibreta.franja({super.key, required this.child, this.relleno = EdgeInsets.zero})
      : costura = CosturaTapa.abajo;

  final Widget child;
  final CosturaTapa costura;
  final EdgeInsets relleno;

  @override
  Widget build(BuildContext context) {
    final c = AhorraColores.of(context);
    final oscuro = Theme.of(context).brightness == Brightness.dark;
    return ColoredBox(
      color: c.tapa,
      child: CustomPaint(
        foregroundPainter: Costura(
          color: c.sobreTapa.withValues(alpha: oscuro ? 0.30 : 0.38),
          modo: costura,
        ),
        child: Padding(padding: relleno, child: child),
      ),
    );
  }
}

/// Pespunte de la tapa: trazos de 6 dp con huecos de 4 dp, a 10 dp del borde. Decorativo.
class Costura extends CustomPainter {
  const Costura({required this.color, this.modo = CosturaTapa.rectangulo, this.margen = 10});

  final Color color;
  final CosturaTapa modo;
  final double margen;

  @override
  void paint(Canvas canvas, Size size) {
    final p = Paint()
      ..color = color
      ..style = PaintingStyle.stroke
      ..strokeWidth = 1.2
      ..strokeCap = StrokeCap.round;
    final ruta = Path();
    if (modo == CosturaTapa.rectangulo) {
      ruta.addRRect(RRect.fromRectAndRadius(
        Rect.fromLTWH(margen, margen, size.width - margen * 2, size.height - margen * 2),
        const Radius.circular(4),
      ));
    } else {
      final y = size.height - margen;
      ruta
        ..moveTo(0, y)
        ..lineTo(size.width, y);
    }
    for (final m in ruta.computeMetrics()) {
      for (var d = 0.0; d < m.length; d += 10) {
        canvas.drawPath(m.extractPath(d, math.min(d + 6, m.length)), p);
      }
    }
  }

  @override
  bool shouldRepaint(Costura old) => old.color != color || old.modo != modo || old.margen != margen;
}

/// Encabezado de folio: el título impreso de una sección de la hoja, con su detalle a la
/// derecha y la regla de 2 px en Tinta a todo el ancho. Si [onTap], todo el encabezado se toca.
///
/// [chevron] es solo visual (E-15): pinta el chevron y el alto de 44 dp **sin** crear un gesto
/// propio, para cuando el toque lo lleva el bloque que contiene al encabezado (una sola acción y
/// una sola parada de foco, como en `b36bd99`).
class EncabezadoFolio extends StatelessWidget {
  const EncabezadoFolio(
    this.titulo, {
    super.key,
    this.detalle,
    this.onTap,
    this.chevron = false,
    this.estilo,
    this.arriba = 22,
    this.textoKey,
  });

  final String titulo;
  final String? detalle;
  final VoidCallback? onTap;

  /// Pinta el chevron (y el alto mínimo de 44) aunque [onTap] sea nulo. No añade ningún gesto.
  final bool chevron;
  final TextStyle? estilo;

  /// Aire sobre el encabezado.
  final double arriba;
  final Key? textoKey;

  @override
  Widget build(BuildContext context) {
    final c = AhorraColores.of(context);
    final conChevron = onTap != null || chevron;
    final fila = ConstrainedBox(
      constraints: BoxConstraints(minHeight: conChevron ? 44 : 0),
      child: Row(
        crossAxisAlignment: CrossAxisAlignment.end,
        children: [
          Expanded(
            child: Text(
              titulo,
              key: textoKey,
              style: estilo ??
                  TextStyle(
                    fontFamily: AppTheme.familia,
                    fontSize: 18,
                    fontWeight: FontWeight.w800,
                    letterSpacing: -0.2,
                    height: 1.2,
                    color: c.tinta,
                  ),
            ),
          ),
          if (detalle != null) ...[
            const SizedBox(width: 10),
            Padding(
              padding: const EdgeInsets.only(bottom: 2),
              child: Text(detalle!, style: AppTheme.cifra(tamano: 12, peso: FontWeight.w600, color: c.tintaGris)),
            ),
          ],
          if (conChevron) Icon(Icons.chevron_right_rounded, size: 22, color: c.tintaGris),
        ],
      ),
    );
    final cuerpo = Padding(
      padding: EdgeInsets.only(top: arriba),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: [
          fila,
          const SizedBox(height: 6),
          ColoredBox(color: c.tinta, child: const SizedBox(height: 2, width: double.infinity)),
          const SizedBox(height: 2),
        ],
      ),
    );
    if (onTap == null) return cuerpo;
    return Material(type: MaterialType.transparency, child: InkWell(onTap: onTap, child: cuerpo));
  }
}

/// Cabecera de columnas de los asientos: nombres en minúsculas con inicial mayúscula, en Tinta
/// Gris, y una regla de 1 px debajo.
class EncabezadoAsientos extends StatelessWidget {
  const EncabezadoAsientos({
    super.key,
    this.numero = false,
    this.fecha = false,
    this.concepto = 'Concepto',
    required this.monto,
  });

  final bool numero;
  final bool fecha;
  final String concepto;
  final String monto;

  @override
  Widget build(BuildContext context) {
    final c = AhorraColores.of(context);
    final estilo = TextStyle(
      fontFamily: AppTheme.familia,
      fontSize: 11.5,
      fontWeight: FontWeight.w600,
      color: c.tintaGris,
      height: 1.2,
    );
    final escala = MediaQuery.textScalerOf(context).scale(100) / 100;
    return Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      children: [
        ConstrainedBox(
          constraints: const BoxConstraints(minHeight: 28),
          child: Row(
            crossAxisAlignment: CrossAxisAlignment.end,
            children: [
              if (numero) SizedBox(width: Asiento.anchoNumero * escala, child: Text('Nº', style: estilo)),
              if (fecha) SizedBox(width: Asiento.anchoFecha * escala, child: Text('Fecha', style: estilo)),
              Expanded(flex: 3, child: Text(concepto, style: estilo)),
              const SizedBox(width: 8),
              // A la derecha, sobre las cifras; con texto grande envuelve en vez de desbordar.
              Expanded(flex: 2, child: Text(monto, textAlign: TextAlign.end, style: estilo)),
            ],
          ),
        ),
        const SizedBox(height: 4),
        ColoredBox(color: c.tintaGris.withValues(alpha: 0.55), child: const SizedBox(height: 1, width: double.infinity)),
      ],
    );
  }
}

/// Asiento: un renglón de la libreta (mínimo 52 dp) con número de renglón o fecha, concepto y
/// subconcepto, y a la derecha la cifra principal con la otra moneda debajo (Dos Monedas).
/// Cada cifra va en una sola línea que se encoge y nunca se parte.
class Asiento extends StatelessWidget {
  const Asiento({
    super.key,
    this.numero,
    this.fecha,
    this.marcador,
    required this.concepto,
    this.subconcepto,
    this.principal,
    this.secundaria,
    this.monto,
    this.onTap,
    this.colorPrincipal,
    this.realce,
    this.renglon = true,
    this.estiloConcepto,
    this.anchoMonto = 140,
  });

  static const anchoNumero = 28.0;
  static const anchoFecha = 54.0;

  final String? numero;
  final String? fecha;

  /// Muestra de color (cuentas del gráfico) u otro marcador pequeño delante del concepto.
  final Widget? marcador;
  final String concepto;
  final String? subconcepto;

  /// Cifra principal (arriba) y la otra moneda (debajo). Alternativa: [monto], un widget libre.
  final String? principal;
  final String? secundaria;
  final Widget? monto;
  final VoidCallback? onTap;
  final Color? colorPrincipal;

  /// Fondo tenue cuando el renglón está seleccionado (p. ej. la porción tocada de la dona).
  final Color? realce;

  /// Regla inferior de 1 px.
  final bool renglon;
  final TextStyle? estiloConcepto;
  final double anchoMonto;

  @override
  Widget build(BuildContext context) {
    final c = AhorraColores.of(context);
    // Las columnas de número y fecha crecen con el texto (1,3× no las encima al concepto).
    final escala = MediaQuery.textScalerOf(context).scale(100) / 100;
    final gris = TextStyle(fontFamily: AppTheme.familia, fontSize: 12, height: 1.3, color: c.tintaGris);
    Widget cifra(String texto, TextStyle estilo) => FittedBox(
          fit: BoxFit.scaleDown,
          alignment: Alignment.centerRight,
          child: Text(texto, maxLines: 1, softWrap: false, style: estilo),
        );
    final derecha = monto ??
        (principal == null
            ? null
            : Column(
                crossAxisAlignment: CrossAxisAlignment.end,
                mainAxisSize: MainAxisSize.min,
                children: [
                  cifra(principal!, AppTheme.cifra(tamano: 14.5, peso: FontWeight.w700, color: colorPrincipal ?? c.tinta)),
                  if (secundaria != null)
                    cifra(secundaria!, AppTheme.cifra(tamano: 12, peso: FontWeight.w500, color: c.tintaGris)),
                ],
              ));
    final fila = Padding(
      padding: const EdgeInsets.symmetric(vertical: 9),
      child: Row(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          if (numero != null)
            SizedBox(
              width: anchoNumero * escala,
              child: Padding(
                padding: const EdgeInsets.only(top: 2),
                child: Text(numero!, style: AppTheme.cifraCondensada(tamano: 12.5, peso: FontWeight.w600, color: c.tintaGris, alto: 1.3)),
              ),
            ),
          if (fecha != null)
            SizedBox(
              width: anchoFecha * escala,
              child: Padding(
                padding: const EdgeInsets.only(top: 1),
                child: Text(fecha!, style: AppTheme.cifra(tamano: 13, peso: FontWeight.w600, color: c.tinta)),
              ),
            ),
          if (marcador != null) ...[
            Padding(padding: const EdgeInsets.only(top: 4), child: marcador!),
            const SizedBox(width: 8),
          ],
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              mainAxisSize: MainAxisSize.min,
              children: [
                Text(
                  concepto,
                  maxLines: 1,
                  overflow: TextOverflow.ellipsis,
                  style: estiloConcepto ??
                      TextStyle(
                        fontFamily: AppTheme.familia,
                        fontSize: 14.5,
                        fontWeight: FontWeight.w600,
                        height: 1.3,
                        color: c.tinta,
                      ),
                ),
                if (subconcepto != null)
                  Text(subconcepto!, maxLines: 1, overflow: TextOverflow.ellipsis, style: gris),
              ],
            ),
          ),
          if (derecha != null) ...[
            const SizedBox(width: 10),
            ConstrainedBox(constraints: BoxConstraints(maxWidth: anchoMonto), child: derecha),
          ],
        ],
      ),
    );
    final caja = ConstrainedBox(
      constraints: const BoxConstraints(minHeight: 52),
      child: DecoratedBox(
        decoration: BoxDecoration(
          color: realce,
          border: renglon ? Border(bottom: BorderSide(color: c.regla)) : null,
        ),
        child: fila,
      ),
    );
    if (onTap == null) return caja;
    return Material(type: MaterialType.transparency, child: InkWell(onTap: onTap, child: caja));
  }
}

/// Doble subrayado contable (dos reglas de 1 px separadas por 2 dp, en Tinta): el total "cuadra".
/// No es un `Filete(doble: true)`, que el Espejo y la Racha no admiten.
class ReglaTotal extends StatelessWidget {
  const ReglaTotal({super.key});

  @override
  Widget build(BuildContext context) {
    final c = AhorraColores.of(context);
    Widget linea() => ColoredBox(color: c.tinta, child: const SizedBox(height: 1, width: double.infinity));
    return Column(
      mainAxisSize: MainAxisSize.min,
      crossAxisAlignment: CrossAxisAlignment.stretch,
      children: [linea(), const SizedBox(height: 2), linea()],
    );
  }
}

/// Separador fino. `doble` se conserva por compatibilidad: ahora es un filete algo más marcado.
class Filete extends StatelessWidget {
  const Filete({super.key, this.doble = false, this.color, this.suave = false});

  final bool doble;
  final bool suave;
  final Color? color;

  @override
  Widget build(BuildContext context) {
    final c = AhorraColores.of(context);
    final col = color ?? (doble ? c.regla : c.reglaSuave);
    return SizedBox(height: 1, width: double.infinity, child: ColoredBox(color: col));
  }
}

/// Etiqueta secundaria en gris (tipo de cuenta, encabezado de bloque). Respeta mayúsculas y minúsculas.
class Rubrica extends StatelessWidget {
  const Rubrica(this.texto, {super.key, this.color, this.alineacion});

  final String texto;
  final Color? color;
  final TextAlign? alineacion;

  @override
  Widget build(BuildContext context) => Text(
        texto,
        textAlign: alineacion,
        style: AppTheme.rubrica(color: color ?? AhorraColores.of(context).tintaGris),
      );
}

/// Cifra alineada a la derecha que se encoge antes de desbordar su columna.
class CeldaCifra extends StatelessWidget {
  const CeldaCifra(this.texto, {super.key, this.negrita = false, this.color});

  final String texto;
  final bool negrita;
  final Color? color;

  @override
  Widget build(BuildContext context) => Align(
        alignment: Alignment.topRight,
        child: FittedBox(
          fit: BoxFit.scaleDown,
          alignment: Alignment.topRight,
          child: Text(
            texto,
            maxLines: 1,
            style: AppTheme.cifra(
              tamano: 13.5,
              peso: negrita ? FontWeight.w700 : FontWeight.w600,
              color: color ?? AhorraColores.of(context).tinta,
            ),
          ),
        ),
      );
}

/// Proporción de columnas: concepto | Bs | USD.
const flexLibro = [14, 10, 7];

/// Fila de concepto y cifras (sin reglas verticales); renglón fino opcional al pie.
class FilaLibro extends StatelessWidget {
  const FilaLibro({
    super.key,
    required this.concepto,
    required this.cifras,
    this.onTap,
    this.separador = true,
    this.sangria = 0,
    this.relleno = const EdgeInsets.symmetric(vertical: 10),
  });

  final Widget concepto;
  final List<Widget> cifras;
  final VoidCallback? onTap;
  final bool separador;
  final double sangria;
  final EdgeInsets relleno;

  @override
  Widget build(BuildContext context) {
    final c = AhorraColores.of(context);
    final fila = Row(
      crossAxisAlignment: CrossAxisAlignment.center,
      children: [
        Expanded(
          flex: flexLibro[0],
          child: Padding(
            padding: relleno.copyWith(left: sangria, right: 8),
            child: Align(alignment: Alignment.centerLeft, child: concepto),
          ),
        ),
        for (var i = 0; i < cifras.length; i++)
          Expanded(
            flex: flexLibro[math.min(i + 1, flexLibro.length - 1)],
            child: Padding(
              padding: relleno.copyWith(left: 6, right: 0),
              child: cifras[i],
            ),
          ),
      ],
    );
    return Material(
      type: MaterialType.transparency,
      child: InkWell(
        onTap: onTap,
        child: DecoratedBox(
          decoration: BoxDecoration(
            border: separador ? Border(bottom: BorderSide(color: c.reglaSuave)) : null,
          ),
          child: fila,
        ),
      ),
    );
  }
}

/// Guía punteada suave que une un concepto con su monto.
class GuiaPunteada extends StatelessWidget {
  const GuiaPunteada({super.key});

  @override
  Widget build(BuildContext context) => SizedBox(
        height: 2,
        child: CustomPaint(painter: _PuntosPainter(AhorraColores.of(context).regla)),
      );
}

class _PuntosPainter extends CustomPainter {
  _PuntosPainter(this.color);

  final Color color;

  @override
  void paint(Canvas canvas, Size size) {
    final p = Paint()..color = color;
    for (var x = 0.0; x < size.width; x += 5) {
      canvas.drawCircle(Offset(x + 1, size.height / 2), 1, p);
    }
  }

  @override
  bool shouldRepaint(_PuntosPainter old) => old.color != color;
}

/// Semilla determinista a partir de un texto (para que capturas y pruebas sean estables).
int _semilla(String texto) {
  var h = 17;
  for (final u in texto.codeUnits) {
    h = (h * 31 + u) & 0x7fffffff;
  }
  return h;
}

/// "Estampar": la estampa cae de 1,25 a 1,0 con un leve rebote y aparece en 240 ms. Responde a
/// un gesto (el pago confirmado, el sello creado). Con movimiento reducido, estado final directo.
class Estampar extends StatelessWidget {
  const Estampar({super.key, required this.child});

  final Widget child;

  static const duracion = Duration(milliseconds: 240);

  @override
  Widget build(BuildContext context) {
    if (MediaQuery.maybeDisableAnimationsOf(context) ?? false) return child;
    return TweenAnimationBuilder<double>(
      tween: Tween(begin: 0, end: 1),
      duration: duracion,
      curve: Curves.easeOutBack,
      builder: (context, v, hijo) => Opacity(
        opacity: v.clamp(0.0, 1.0),
        child: Transform.scale(scale: 1.25 - 0.25 * v, child: hijo),
      ),
      child: child,
    );
  }
}

/// Sello de goma estampado: doble contorno (2 px fuera, 1 px dentro a 3 dp), texto en
/// MAYÚSCULAS en el mismo color de tinta (sin opacidad sobre el texto), una rotación fija por
/// uso y un desgaste de motas del color del papel sobre el contorno, nunca sobre el texto.
class SelloEstampado extends StatelessWidget {
  const SelloEstampado({
    super.key,
    required this.texto,
    required this.color,
    this.detalle,
    this.grados = -4,
    this.semantica,
    this.tamano = 16,
    this.papel,
  });

  final String texto;
  final String? detalle;
  final Color color;

  /// Rotación en grados (geometría, no dinero).
  final double grados;

  /// Frase para el lector de pantalla; `null` ⇒ la estampa es decorativa (`ExcludeSemantics`).
  final String? semantica;
  final double tamano;

  /// Color del papel sobre el que se estampa (para el desgaste). Por defecto, la hoja.
  final Color? papel;

  @override
  Widget build(BuildContext context) {
    final c = AhorraColores.of(context);
    final cuerpo = Container(
      decoration: BoxDecoration(
        color: color.withValues(alpha: 0.06),
        border: Border.all(color: color, width: 2),
        borderRadius: BorderRadius.circular(3),
      ),
      padding: const EdgeInsets.all(3),
      child: Container(
        padding: EdgeInsets.symmetric(horizontal: tamano * 0.6, vertical: tamano * 0.3),
        decoration: BoxDecoration(
          border: Border.all(color: color, width: 1),
          borderRadius: BorderRadius.circular(1.5),
        ),
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            Text(
              texto.toUpperCase(),
              maxLines: 1,
              style: AppTheme.cifraCondensada(tamano: tamano, peso: FontWeight.w800, color: color, alto: 1.05, espaciado: 1.5),
            ),
            if (detalle != null)
              Text(
                detalle!.toUpperCase(),
                maxLines: 1,
                style: AppTheme.cifraCondensada(
                    tamano: tamano * 0.72, peso: FontWeight.w700, color: color, alto: 1.15, espaciado: 0.6),
              ),
          ],
        ),
      ),
    );
    final estampa = Transform.rotate(
      angle: grados * math.pi / 180,
      child: CustomPaint(
        foregroundPainter: _Desgaste(semilla: _semilla(texto + (detalle ?? '')), papel: papel ?? c.hoja),
        child: cuerpo,
      ),
    );
    final animada = Estampar(child: estampa);
    if (semantica == null) return ExcludeSemantics(child: animada);
    return Semantics(container: true, label: semantica, excludeSemantics: true, child: animada);
  }
}

/// Motas del color del papel sobre el contorno exterior (desgaste de la goma). Deterministas.
class _Desgaste extends CustomPainter {
  _Desgaste({required this.semilla, required this.papel});

  final int semilla;
  final Color papel;

  @override
  void paint(Canvas canvas, Size size) {
    final r = math.Random(semilla);
    final p = Paint()..color = papel;
    final n = 10 + r.nextInt(5);
    final perimetro = 2 * (size.width + size.height);
    for (var i = 0; i < n; i++) {
      var d = r.nextDouble() * perimetro;
      final hondo = 0.4 + r.nextDouble() * 1.4; // dentro del contorno de 2 px
      final radio = 0.6 + r.nextDouble() * 0.4;
      Offset o;
      if (d < size.width) {
        o = Offset(d, hondo);
      } else if ((d -= size.width) < size.height) {
        o = Offset(size.width - hondo, d);
      } else if ((d -= size.height) < size.width) {
        o = Offset(size.width - d, size.height - hondo);
      } else {
        d -= size.width;
        o = Offset(hondo, size.height - d);
      }
      canvas.drawCircle(o, radio, p);
    }
  }

  @override
  bool shouldRepaint(_Desgaste old) => old.semilla != semilla || old.papel != papel;
}

/// Sello de compromiso: estampa violeta (−4°) con "SELLADO" y su detalle en USD. Una por vista.
class SelloRectangular extends StatelessWidget {
  const SelloRectangular({super.key, required this.titulo, required this.detalle, this.tamano = 15});

  final String titulo;
  final String detalle;
  final double tamano;

  @override
  Widget build(BuildContext context) {
    final c = AhorraColores.of(context);
    return SelloEstampado(
      texto: titulo,
      detalle: detalle,
      color: c.sello,
      grados: -4,
      tamano: tamano,
      semantica: '$titulo: $detalle',
    );
  }
}

enum TipoMarca { aporte, colchon, sinAporte }

/// Marca de un día de racha, estampada: llena = aporte; contorno punteado = día colchón
/// (cubierto, no fallo); Hoja Honda = sin aporte. Nunca rojo.
class MarcaDia extends StatelessWidget {
  const MarcaDia({super.key, required this.etiqueta, required this.tipo, this.descripcion});

  final String etiqueta;
  final TipoMarca tipo;
  final String? descripcion;

  @override
  Widget build(BuildContext context) {
    final c = AhorraColores.of(context);
    final texto = Text(
      etiqueta,
      style: AppTheme.cifraCondensada(
        tamano: 13,
        peso: FontWeight.w700,
        alto: 1.1,
        color: tipo == TipoMarca.aporte ? c.sobreTapa : (tipo == TipoMarca.colchon ? c.tinta : c.tintaGris),
      ),
    );
    final radio = BorderRadius.circular(3);
    final Widget marca = switch (tipo) {
      TipoMarca.aporte => Container(
          height: 28,
          alignment: Alignment.center,
          decoration: BoxDecoration(color: c.tapa, borderRadius: radio),
          child: texto,
        ),
      TipoMarca.colchon => CustomPaint(
          painter: _BordePunteadoPainter(c.tinta),
          child: Container(height: 28, alignment: Alignment.center, child: texto),
        ),
      TipoMarca.sinAporte => Container(
          height: 28,
          alignment: Alignment.center,
          decoration: BoxDecoration(color: c.hojaHonda, borderRadius: radio),
          child: texto,
        ),
    };
    // Rotación determinista de ±2,5° según el día: cada marca parece estampada a mano.
    final grados = ((_semilla(etiqueta) % 11) - 5) / 2;
    final estampada = Transform.rotate(angle: grados * math.pi / 180, child: marca);
    return descripcion == null ? estampada : Tooltip(message: descripcion!, child: estampada);
  }
}

class _BordePunteadoPainter extends CustomPainter {
  _BordePunteadoPainter(this.color);

  final Color color;

  @override
  void paint(Canvas canvas, Size size) {
    final p = Paint()
      ..color = color
      ..style = PaintingStyle.stroke
      ..strokeWidth = 1.4;
    final ruta = Path()
      ..addRRect(RRect.fromRectAndRadius(
          Rect.fromLTWH(0.7, 0.7, size.width - 1.4, size.height - 1.4), const Radius.circular(3)));
    for (final m in ruta.computeMetrics()) {
      for (var d = 0.0; d < m.length; d += 6) {
        canvas.drawPath(m.extractPath(d, math.min(d + 3.5, m.length)), p);
      }
    }
  }

  @override
  bool shouldRepaint(_BordePunteadoPainter old) => old.color != color;
}

/// Tira de progreso de la meta: 8 dp, extremos rectos, en vino sobre Hoja Honda, con marcas
/// finas al 25, 50 y 75 % (como las divisiones de una regla).
class TiraProgreso extends StatelessWidget {
  const TiraProgreso({super.key, required this.fraccion, this.alto = 8});

  final double fraccion;
  final double alto;

  @override
  Widget build(BuildContext context) {
    final c = AhorraColores.of(context);
    final f = fraccion.clamp(0.0, 1.0);
    return Semantics(
      label: 'Progreso ${(f * 100).round()} por ciento',
      excludeSemantics: true,
      child: SizedBox(
        height: alto,
        child: LayoutBuilder(
          builder: (context, l) => Stack(
            children: [
              Positioned.fill(child: ColoredBox(color: c.hojaHonda)),
              FractionallySizedBox(widthFactor: f, heightFactor: 1, child: ColoredBox(color: c.tapa)),
              for (final m in const [0.25, 0.5, 0.75])
                Positioned(
                  left: l.maxWidth * m - 0.5,
                  top: 0,
                  bottom: 0,
                  child: ColoredBox(color: c.hoja, child: const SizedBox(width: 1)),
                ),
            ],
          ),
        ),
      ),
    );
  }
}

/// Etiqueta de la tasa BCV: "1 US$ = Bs 498,73 - Tasa BCV 27 nov", en una etiqueta de 6 px
/// con borde fino (sobre la tapa, en Sobre Tapa al 25 %).
class PildoraTasa extends StatelessWidget {
  const PildoraTasa({super.key, required this.tasa, required this.fecha, this.sobreTapa = false});

  /// Tasa ya formateada (p. ej. "36,52").
  final String tasa;

  /// Fecha ya formateada (p. ej. "07 nov").
  final String fecha;

  /// `true` cuando va sobre la tapa vino.
  final bool sobreTapa;

  @override
  Widget build(BuildContext context) {
    final c = AhorraColores.of(context);
    final tinta = sobreTapa ? c.sobreTapa : c.tinta;
    final tenue = sobreTapa ? c.sobreTapaTenue : c.tintaGris;
    return Semantics(
      label: 'Tasa BCV del $fecha: un dólar equivale a $tasa bolívares',
      excludeSemantics: true,
      child: Container(
        padding: const EdgeInsets.fromLTRB(10, 7, 12, 7),
        decoration: BoxDecoration(
          color: sobreTapa ? null : c.superficie,
          borderRadius: BorderRadius.circular(6),
          border: Border.all(color: sobreTapa ? c.sobreTapa.withValues(alpha: 0.25) : c.regla),
        ),
        child: Row(
          mainAxisSize: MainAxisSize.min,
          children: [
            Icon(Icons.currency_exchange_rounded, size: 15, color: tenue),
            const SizedBox(width: 8),
            Flexible(
              child: Text.rich(
                TextSpan(children: [
                  TextSpan(text: '1 US\$ = ', style: TextStyle(color: tenue)),
                  TextSpan(text: 'Bs $tasa', style: AppTheme.cifra(tamano: 14, peso: FontWeight.w700, color: tinta)),
                  TextSpan(text: '  -  Tasa BCV $fecha', style: TextStyle(color: tenue)),
                ]),
                // Envuelve en vez de cortar: la fecha de la tasa nunca se pierde con texto grande.
                style: TextStyle(fontFamily: AppTheme.familia, fontSize: 12.5, fontWeight: FontWeight.w500, color: tinta),
              ),
            ),
          ],
        ),
      ),
    );
  }
}

/// Un punto de la [EscaleraTasa]: la tasa ya formateada y su fecha ya formateada.
typedef PuntoTasa = ({String valor, String fecha});

/// Escalera de la tasa del mes: SOLO los dos puntos reales del contrato (tasa de inicio y de
/// cierre, con sus fechas), unidos por una línea. No interpola ni calcula montos.
class EscaleraTasa extends StatelessWidget {
  const EscaleraTasa({
    super.key,
    required this.inicio,
    required this.fin,
    required this.sube,
    required this.semantica,
    this.alto = 150,
  });

  final PuntoTasa inicio;
  final PuntoTasa fin;

  /// `true` si la tasa de cierre es mayor que la de inicio (el bolívar perdió valor); `null` si son iguales.
  final bool? sube;
  final String semantica;
  final double alto;

  @override
  Widget build(BuildContext context) {
    final c = AhorraColores.of(context);
    final cs = Theme.of(context).colorScheme;
    final valor = AppTheme.cifra(tamano: 13.5, peso: FontWeight.w700, color: c.tinta);
    final fecha = AppTheme.cifra(tamano: 12, peso: FontWeight.w500, color: c.tintaGris);
    return Semantics(
      container: true,
      label: semantica,
      excludeSemantics: true,
      child: SizedBox(
        height: alto,
        child: LayoutBuilder(builder: (context, l) {
          const margen = 34.0;
          final base = alto - 26;
          const arribaY = 30.0;
          final abajoY = base - 22;
          final medioY = (arribaY + abajoY) / 2;
          final y1 = sube == null ? medioY : (sube! ? abajoY : arribaY);
          final y2 = sube == null ? medioY : (sube! ? arribaY : abajoY);
          final p1 = Offset(margen, y1);
          final p2 = Offset(l.maxWidth - margen, y2);
          return Stack(
            clipBehavior: Clip.none,
            children: [
              Positioned.fill(
                child: CustomPaint(
                  painter: _Escalera(p1: p1, p2: p2, base: base, linea: cs.primary, regla: c.regla, papel: c.hoja),
                ),
              ),
              Positioned(left: 0, top: y1 - 26, child: Text(inicio.valor, style: valor)),
              Positioned(right: 0, top: y2 - 26, child: Text(fin.valor, style: valor)),
              Positioned(left: 0, top: base + 6, child: Text(inicio.fecha, style: fecha)),
              Positioned(right: 0, top: base + 6, child: Text(fin.fecha, style: fecha)),
            ],
          );
        }),
      ),
    );
  }
}

class _Escalera extends CustomPainter {
  _Escalera({
    required this.p1,
    required this.p2,
    required this.base,
    required this.linea,
    required this.regla,
    required this.papel,
  });

  final Offset p1;
  final Offset p2;
  final double base;
  final Color linea;
  final Color regla;
  final Color papel;

  @override
  void paint(Canvas canvas, Size size) {
    final r = Paint()
      ..color = regla
      ..strokeWidth = 1;
    canvas.drawLine(Offset(0, base), Offset(size.width, base), r);
    for (final p in [p1, p2]) {
      for (var y = p.dy + 6; y < base; y += 6) {
        canvas.drawLine(Offset(p.dx, y), Offset(p.dx, math.min(y + 3, base)), r);
      }
    }
    // Un solo tramo recto entre los dos puntos reales: no se inventan valores intermedios.
    canvas.drawLine(
      p1,
      p2,
      Paint()
        ..color = linea
        ..strokeWidth = 2
        ..strokeCap = StrokeCap.round,
    );
    for (final p in [p1, p2]) {
      canvas.drawCircle(p, 6, Paint()..color = papel);
      canvas.drawCircle(p, 4, Paint()..color = linea);
    }
  }

  @override
  bool shouldRepaint(_Escalera old) =>
      old.p1 != p1 || old.p2 != p2 || old.base != base || old.linea != linea || old.regla != regla || old.papel != papel;
}
