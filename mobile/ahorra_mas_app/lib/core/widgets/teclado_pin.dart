import 'package:flutter/material.dart';

import '../theme/app_theme.dart';

/// Indicador de dígitos del PIN: casillas de la libreta (llena = punto vino). Nunca muestra el dígito.
class PuntosPin extends StatelessWidget {
  const PuntosPin({super.key, required this.longitud, this.maximo = 6, this.error = false});

  final int longitud;
  final int maximo;
  final bool error;

  @override
  Widget build(BuildContext context) {
    final cs = Theme.of(context).colorScheme;
    final c = AhorraColores.of(context);
    return Semantics(
      container: true,
      label: 'PIN: $longitud de $maximo dígitos',
      excludeSemantics: true,
      child: Row(
        mainAxisAlignment: MainAxisAlignment.center,
        children: [
          for (var i = 0; i < maximo; i++)
            AnimatedContainer(
              duration: const Duration(milliseconds: 150),
              margin: const EdgeInsets.symmetric(horizontal: 5),
              width: 28,
              height: 34,
              alignment: Alignment.center,
              // Casilla de escribir a mano: papel claro con su raya inferior (vino cuando está llena).
              decoration: BoxDecoration(
                color: c.superficie,
                border: Border(
                  bottom: BorderSide(color: error ? cs.error : (i < longitud ? cs.primary : c.regla), width: 2),
                ),
              ),
              child: i < longitud
                  ? Container(
                      width: 10,
                      height: 10,
                      decoration: BoxDecoration(color: error ? cs.error : cs.primary, shape: BoxShape.circle),
                    )
                  : null,
            ),
        ],
      ),
    );
  }
}

/// Teclado numérico para PIN (4–6 dígitos): teclas planas de 64×56 dp con renglones entre filas.
class TecladoPin extends StatelessWidget {
  const TecladoPin({super.key, required this.alDigito, required this.alBorrar, this.habilitado = true});

  final ValueChanged<String> alDigito;
  final VoidCallback alBorrar;
  final bool habilitado;

  @override
  Widget build(BuildContext context) {
    final c = AhorraColores.of(context);
    Widget tecla(String d) => _Tecla(
          key: ValueKey('pin-$d'),
          onTap: habilitado ? () => alDigito(d) : null,
          child: Text(d, style: AppTheme.cifraCondensada(tamano: 28, peso: FontWeight.w600, color: c.tinta, alto: 1.1)),
        );
    Widget renglon() => Padding(
          padding: const EdgeInsets.symmetric(horizontal: 24),
          child: ColoredBox(color: c.reglaSuave, child: const SizedBox(height: 1, width: double.infinity)),
        );
    return Column(
      mainAxisSize: MainAxisSize.min,
      children: [
        for (final fila in const [
          ['1', '2', '3'],
          ['4', '5', '6'],
          ['7', '8', '9'],
        ]) ...[
          Row(mainAxisAlignment: MainAxisAlignment.spaceEvenly, children: fila.map(tecla).toList()),
          renglon(),
        ],
        Row(
          mainAxisAlignment: MainAxisAlignment.spaceEvenly,
          children: [
            const SizedBox(width: _Tecla.ancho, height: _Tecla.alto),
            tecla('0'),
            _Tecla(
              key: const ValueKey('pin-borrar'),
              onTap: habilitado ? alBorrar : null,
              semantica: 'Borrar',
              child: Icon(Icons.backspace_outlined, size: 22, color: c.tinta),
            ),
          ],
        ),
      ],
    );
  }
}

class _Tecla extends StatelessWidget {
  const _Tecla({super.key, required this.child, this.onTap, this.semantica});

  static const ancho = 64.0;
  static const alto = 56.0;

  final Widget child;
  final VoidCallback? onTap;
  final String? semantica;

  @override
  Widget build(BuildContext context) {
    // Rol de botón en cada tecla (ROL-1, ronda 5): el lector anuncia «1, botón» y, con el teclado
    // ocupado, «inhabilitado». Solo semántica: el toque es el mismo InkWell que en b36bd99.
    return Semantics(
      label: semantica,
      button: true,
      enabled: onTap != null,
      child: SizedBox(
        width: ancho,
        height: alto,
        child: Material(
          type: MaterialType.transparency,
          child: InkWell(
            onTap: onTap,
            borderRadius: BorderRadius.circular(6),
            child: Center(child: child),
          ),
        ),
      ),
    );
  }
}
