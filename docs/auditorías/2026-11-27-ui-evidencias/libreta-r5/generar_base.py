"""Genera test/widget/inventario_base.dart: cabecera escrita a mano + salida literal del recolector
sobre b36bd99 (base.txt.json y base.txt.gestos.json). Uso:
  python -I generar_base.py <cabecera.dart> <base.txt.json> <base.txt.gestos.json> <base.txt.todos-los-gestos.json> <salida.dart>
"""
import json
import sys


def dart(s: str) -> str:
    return "'" + s.replace('\\', '\\\\').replace("'", "\\'").replace('$', '\\$') + "'"


def bloque(nombre: str, datos: dict) -> str:
    out = [f'const {nombre} = <String, List<String>>{{']
    for estado in sorted(datos):
        entradas = datos[estado]
        if not entradas:
            out.append(f'  {dart(estado)}: [],')
            continue
        out.append(f'  {dart(estado)}: [')
        for e in entradas:
            out.append(f'    {dart(e)},')
        out.append('  ],')
    out.append('};')
    return '\n'.join(out) + '\n'


cabecera, inv, ges, todos, salida = sys.argv[1:6]
with open(cabecera, encoding='utf-8') as f:
    texto = f.read()
with open(inv, encoding='utf-8') as f:
    inventario = json.load(f)
with open(ges, encoding='utf-8') as f:
    gestos = json.load(f)
with open(todos, encoding='utf-8') as f:
    cuenta = {k: sorted(x.split('@')[0] for x in v) for k, v in json.load(f).items()}
texto += (bloque('inventarioBase', inventario) + '\n' + bloque('gestosBase', gestos) + '\n'
          + bloque('cuentaGestosBase', cuenta))
with open(salida, 'w', encoding='utf-8', newline='\n') as f:
    f.write(texto)
print('estados', len(inventario), 'entradas', sum(map(len, inventario.values())),
      'gestos', sum(map(len, gestos.values())))
