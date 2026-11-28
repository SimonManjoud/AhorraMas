"""Mutaciones de la ronda 5 (H-17, H-18). Aplica cada una, ejecuta las pruebas, restaura el archivo
desde su copia en memoria y comprueba la restauración byte a byte (filecmp contra una copia en disco).
Uso: python -I mutar.py <raiz_app> <salida.txt>
"""
import filecmp
import os
import re
import shutil
import subprocess
import sys

APP = sys.argv[1]
SALIDA = sys.argv[2]
FLUTTER = r'C:\Users\sebas\develop\flutter\bin\flutter.bat'
INV = 'test/widget/inventario_interacciones_test.dart'
R5 = 'test/widget/libreta_r5_test.dart'
COPIAS = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'copias')

MUTACIONES = [
    ('M-R5-1', 'H-18: sin el Semantics(container) del selector',
     'lib/features/cofre/presentation/meta_detalle_screen.dart',
     """                      Semantics(
                        container: true,
                        child: _SelectorCuenta(
                          seleccion: _idCuentaOrigen,
                          alCambiar: (id) => setState(() => _idCuentaOrigen = id),
                        ),
                      ),""",
     """                      _SelectorCuenta(
                        seleccion: _idCuentaOrigen,
                        alCambiar: (id) => setState(() => _idCuentaOrigen = id),
                      ),""", [R5, INV]),
    ('M-R5-2', 'H-17 a: GestureDetector(excludeFromSemantics) con acción en el vacío de canjes (UI-14)',
     'lib/features/puntos/presentation/puntos_screen.dart',
     """              children: const [
                EstadoVacio(
                  icono: Icons.redeem_outlined,""",
     """              children: [
                GestureDetector(excludeFromSemantics: true, onTap: () => Navigator.of(context).maybePop(), child: const SizedBox(height: 40)),
                const EstadoVacio(
                  icono: Icons.redeem_outlined,""", [INV]),
    ('M-R5-3', 'H-17 a (MA-6): GestureDetector(excludeFromSemantics, go(/cofre)) sobre «Posición global»',
     'lib/features/consolidacion/presentation/home_screen.dart',
     """                    Text('Posición global', style: t.titleSmall?.copyWith(color: c.sobreTapa, fontWeight: FontWeight.w700)),""",
     """                    GestureDetector(excludeFromSemantics: true, onTap: () => context.go('/cofre'), child: Text('Posición global', style: t.titleSmall?.copyWith(color: c.sobreTapa, fontWeight: FontWeight.w700))),""",
     [INV]),
    ('M-R5-4', 'H-17 a: Listener(onPointerUp) en el vacío de movimientos (UI-14)',
     'lib/features/puntos/presentation/puntos_screen.dart',
     """              children: const [
                EstadoVacio(
                  icono: Icons.stars_outlined,""",
     """              children: [
                Listener(onPointerUp: (_) => Navigator.of(context).maybePop(), child: const SizedBox(height: 40)),
                const EstadoVacio(
                  icono: Icons.stars_outlined,""", [INV]),
    ('M-R5-5', 'H-17 a: GestureDetector(onDoubleTap) (sin acción semántica) sobre «Posición global»',
     'lib/features/consolidacion/presentation/home_screen.dart',
     """                    Text('Posición global', style: t.titleSmall?.copyWith(color: c.sobreTapa, fontWeight: FontWeight.w700)),""",
     """                    GestureDetector(onDoubleTap: () => context.go('/cofre'), child: Text('Posición global', style: t.titleSmall?.copyWith(color: c.sobreTapa, fontWeight: FontWeight.w700))),""",
     [INV]),
    ('M-R5-6', 'H-17 b: teclas del PIN sin button: true (ROL-1 deja de cumplirse)',
     'lib/core/widgets/teclado_pin.dart',
     """      button: true,
      enabled: onTap != null,""",
     """      enabled: onTap != null,""", [INV]),
    ('M-R5-7', 'H-17 b: teclas del PIN sin enabled (ocupado deja de anunciarse inhabilitado)',
     'lib/core/widgets/teclado_pin.dart',
     """      button: true,
      enabled: onTap != null,""",
     """      button: true,""", [INV]),
    ('M-R5-8', 'H-17 b: rol de enlace en el Espejo (misma acción, otro rol)',
     'lib/features/cofre/presentation/cofre_screen.dart',
     """    return Lamina(
      estilo: EstiloLamina.folio,
      relleno: EdgeInsets.zero,
      onTap: abrir,""",
     """    return Semantics(link: true, child: Lamina(
      estilo: EstiloLamina.folio,
      relleno: EdgeInsets.zero,
      onTap: abrir,""", [INV], ('MARCA_CIERRE_ESPEJO',)),
    ('M-R5-9', 'H-17 c: la fila de cuenta abre otra cuenta válida (id + 1)',
     'lib/features/consolidacion/presentation/widgets/grafico_posicion.dart',
     """      onTap: () => context.push('/inicio/cuenta/${cuenta.idCuenta}', extra: cuenta),""",
     """      onTap: () => context.push('/inicio/cuenta/${cuenta.idCuenta + 1}', extra: cuenta),""", [INV]),
    ('M-R5-10', 'H-17 c: las MetaCard de «Mis metas» abren la otra meta válida (1 <-> 2)',
     'lib/features/cofre/presentation/cofre_screen.dart',
     """                            onTap: () => context.push('/cofre/meta/${m.idMeta}'),""",
     """                            onTap: () => context.push('/cofre/meta/${m.idMeta == 1 ? 2 : 1}'),""", [INV]),
]


def resumen(salida: str) -> str:
    lineas = [l for l in salida.splitlines() if re.match(r'^\d\d:\d\d \+\d+', l)]
    ultima = lineas[-1] if lineas else '(sin resumen)'
    m = re.search(r'\+(\d+)(?: ~\d+)?(?: -(\d+))?: (.*)$', ultima)
    fallos = sorted({l.split(': ', 1)[1].strip() for l in salida.splitlines()
                     if re.match(r'^\d\d:\d\d \+\d+.* -\d+: ', l) and '[E]' in l})
    return (m.group(0) if m else ultima), fallos


def main():
    os.makedirs(COPIAS, exist_ok=True)
    out = []
    for item in MUTACIONES:
        mid, desc, rel, antes, despues, pruebas = item[:6]
        ruta = os.path.join(APP, rel)
        copia = os.path.join(COPIAS, mid + '.orig')
        shutil.copyfile(ruta, copia)
        with open(ruta, 'rb') as f:
            original = f.read()
        texto = original.decode('utf-8')
        assert texto.count(antes) == 1, (mid, 'no aparece una sola vez')
        mutado = texto.replace(antes, despues)
        if mid == 'M-R5-8':
            # Cierra el Semantics(link) tras la Lamina del Espejo: el primer «    );\n  }» después del cambio.
            i = mutado.index('Semantics(link: true, child: Lamina(')
            j = mutado.index('\n    );\n  }', i)
            mutado = mutado[:j] + '\n    ));\n  }' + mutado[j + len('\n    );\n  }'):]
        try:
            with open(ruta, 'wb') as f:
                f.write(mutado.encode('utf-8'))
            r = subprocess.run([FLUTTER, 'test', *pruebas], cwd=APP, capture_output=True, text=True,
                               encoding='utf-8', errors='replace')
            total, fallos = resumen(r.stdout + r.stderr)
            razones = [l.strip() for l in (r.stdout + r.stderr).splitlines()
                       if l.strip().startswith(('Gestos nuevos', 'Gestos perdidos', 'Acciones nuevas',
                                                'Acciones perdidas', 'Expected:', 'Actual:'))
                       or 'debe abrir exactamente' in l or 'no absorbe' in l]
        finally:
            with open(ruta, 'wb') as f:
                f.write(original)
        igual = filecmp.cmp(ruta, copia, shallow=False)
        out.append(f'== {mid} · {desc}\n   archivo: {rel}\n   pruebas: {" ".join(pruebas)}\n'
                   f'   exit={r.returncode} · {total}\n'
                   + ''.join(f'   falla: {x}\n' for x in fallos)
                   + ''.join(f'   motivo: {x}\n' for x in razones[:8])
                   + f'   restaurado byte a byte: {igual}\n')
        print(out[-1], flush=True)
    with open(SALIDA, 'w', encoding='utf-8', newline='\n') as f:
        f.write('\n'.join(out))


main()
