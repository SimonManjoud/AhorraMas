// Línea base del inventario de interacciones (E-22, cierre `2026-11-27-ui-libreta` §9.6; formato
// de la ronda 5, H-17).
//
// `inventarioBase`, `gestosBase` y `cuentaGestosBase` son la salida del recolector
// (`recolector_semantico.dart`) sobre `b36bd99`. Sobre `inventarioBase` solo se admiten tres
// ajustes, cada uno con su ID y su porqué (tablas en `2026-11-27-ui-libreta-cambios.md` §10.4 y
// §11). Todo lo demás, y `gestosBase` y `cuentaGestosBase` enteras, debe coincidir entrada por entrada.
//
// Formato de cada entrada de `inventarioBase`: `rótulo|acciones|roles` (ver `recolector_semantico.dart`).

/// (i) Renombres de rótulo del rediseño, por estado: `(entrada en b36bd99, entrada hoy)`. Cada par se
/// aplica **una vez** (multiconjunto). Ninguno cambia la acción ni el rol: solo cambia el texto con
/// el que el lector de pantalla anuncia el **mismo** control.
const renombresRediseno = <String, List<(String, String)>>{
  // REN-1 · I-15 (teclado del PIN): la tecla de borrar ganó el rótulo «Borrar» (en la base era un
  // icono sin rótulo). Misma tecla, mismo manejador. El rol de botón que gana a la vez es ROL-1.
  'ingreso-pin': [('|tap+focus|', 'Borrar|tap+focus|button')],
  'teclado-pin-habilitado': [('|tap+focus|', 'Borrar|tap+focus|button')],
  // REN-2 · I-48/I-49 (Ruta de hoy de Inicio): en la base la lámina tocable absorbía en su nodo todos
  // los textos de la página y su rótulo empezaba por «Posición global» (el texto «Ruta de hoy» o
  // «¡Cumpliste…» iba más abajo, ver `inventario-b36bd99.detalle.txt`). Hoy el nodo empieza por su
  // propio texto. Es la misma lámina con el mismo destino (la sonda (b) fija la URI exacta).
  'inicio-ruta-pendiente': [('Posición global|tap+focus|', 'Ruta de hoy - ## nov|tap+focus|')],
  'inicio-ruta-cumplida': [('Posición global|tap+focus|', '¡Cumpliste tu Ruta de hoy!|tap+focus|')],
  // (REN-3 se retiró en la ronda 5: con H-18 el selector «Cuenta de origen del apartado» del Detalle
  // vuelve a tener su propio nodo y coincide con la base sin renombre.)
  // REN-4 · I-55 (flujo TDC, atajos de monto): los chips «Mínimo» y «Total» llevan su equivalente en
  // USD (Dos Monedas, UI-03, correcciones R0 del paquete `ui` conservadas por UI-05). Mismos chips.
  'tdc-paso-monto': [
    ('Mínimo Bs ##.###,##|tap+focus|button', 'Mínimo Bs ##.###,## (≈ \$##,##)|tap+focus|button'),
    ('Total Bs ##.###,##|tap+focus|button', 'Total Bs ##.###,## (≈ \$###,##)|tap+focus|button'),
  ],
  'tdc-paso-monto-cotizado': [
    ('Mínimo Bs ##.###,##|tap+focus|button', 'Mínimo Bs ##.###,## (≈ \$##,##)|tap+focus|button'),
    ('Total Bs ##.###,##|tap+focus|button', 'Total Bs ##.###,## (≈ \$###,##)|tap+focus|button'),
  ],
};

/// (ii) Cambios de rol semántico aceptados, por estado: `(entrada en b36bd99, entrada hoy)`, cada par
/// una vez. La acción y el rótulo no cambian.
///
/// ROL-1 · I-15 (teclado del PIN, `teclado_pin.dart`): cada tecla se declara **botón**
/// (`Semantics(button: true, enabled: onTap != null)`). En `b36bd99` era un `InkWell` sin rol: el
/// lector anunciaba «1» a secas. Se **conserva** porque es una mejora de accesibilidad (el lector
/// dice «1, botón» y, con el teclado ocupado, «inhabilitado») y no cambia el toque: es el mismo
/// `InkWell(onTap: habilitado ? … : null)` con el mismo manejador (todas las pruebas que ingresan
/// teclean el PIN con esas teclas). Las 10 teclas de dígito; la de borrar va en REN-1.
const cambiosDeRol = <String, List<(String, String)>>{
  'ingreso-pin': _rol1Digitos,
  'teclado-pin-habilitado': _rol1Digitos,
};

const _rol1Digitos = [
  ('#|tap+focus|', '#|tap+focus|button'),
  ('#|tap+focus|', '#|tap+focus|button'),
  ('#|tap+focus|', '#|tap+focus|button'),
  ('#|tap+focus|', '#|tap+focus|button'),
  ('#|tap+focus|', '#|tap+focus|button'),
  ('#|tap+focus|', '#|tap+focus|button'),
  ('#|tap+focus|', '#|tap+focus|button'),
  ('#|tap+focus|', '#|tap+focus|button'),
  ('#|tap+focus|', '#|tap+focus|button'),
  ('#|tap+focus|', '#|tap+focus|button'),
];

/// (iii) Lista blanca: entradas nuevas autorizadas expresamente, por estado.
const listaBlanca = <String, List<String>>{
  // UI-12 (M-b, cierre §9.4 c): «Reintentar» de la lectura `GET /metas/{id}/aportes` del Cofre.
  'cofre-asientos-error': ['Reintentar|tap+focus|button'],
  // ROL-1 con el teclado ocupado: las 11 teclas se anuncian como botones inhabilitados. **No** son
  // acciones (no tienen `tap` ni foco); en `b36bd99` esas teclas no tenían nodo propio.
  'teclado-pin-ocupado': [
    '#||button+inhabilitado',
    '#||button+inhabilitado',
    '#||button+inhabilitado',
    '#||button+inhabilitado',
    '#||button+inhabilitado',
    '#||button+inhabilitado',
    '#||button+inhabilitado',
    '#||button+inhabilitado',
    '#||button+inhabilitado',
    '#||button+inhabilitado',
    'Borrar||button+inhabilitado',
  ],
};

// ---------------------------------------------------------------------------------------------
// GENERADO: salida literal del recolector ejecutado sobre `b36bd99` (copia `git archive` fuera de
// `C:\dev`). No se edita a mano; se regenera como indica `2026-11-27-ui-libreta-cambios.md` §11.
// La misma salida está en `docs/auditorías/2026-11-27-ui-evidencias/libreta-r5/inventario-b36bd99.txt`
// y `inventario-b36bd99.gestos.txt`.
//
// `gestosBase`: gestos de puntero escritos en `lib/` que el árbol semántico no ve (H-17 a). En
// `b36bd99` solo hay uno, el giro de `TarjetaVisual` (`tarjeta_visual.dart:51-57`, dentro de un
// `Semantics(excludeSemantics: true)`), presente igual hoy. Aparece en `ajustes` y `mas` porque la
// rama de Pagar sigue montada fuera de escena en el `StatefulShellRoute`.
//
// `cuentaGestosBase`: todos los gestos activos escritos en `lib/` (los vea o no la semántica), por
// estado, como `Tipo[callbacks]` sin el archivo (el rediseño los movió a `libreta.dart`).
// ---------------------------------------------------------------------------------------------

