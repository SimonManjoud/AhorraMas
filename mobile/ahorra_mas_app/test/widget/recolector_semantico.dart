import 'dart:ui' show CheckedState, SemanticsAction, SemanticsRole, Tristate;

import 'package:flutter/material.dart';
import 'package:flutter/rendering.dart';
import 'package:flutter_test/flutter_test.dart';

/// Recolector del inventario de interacciones (E-22 del cierre `2026-11-27-ui-libreta`, §9.6).
///
/// Recorre el árbol semántico de la vista y anota cada nodo que la persona puede accionar: con
/// `tap`, `longPress`, `increase` o `decrease`, enfocable con el teclado, o con un **rol** de
/// control (botón, enlace, campo de texto…; ronda 5, H-17 b). Cada entrada es
/// `«primera línea del rótulo con los dígitos en #»|acciones|roles`. Además, [recolectarGestos]
/// anota los gestos de puntero escritos en `lib/` que el árbol semántico **no** ve (ronda 5,
/// H-17 a). Es el mismo código que se ejecuta sobre una copia de `b36bd99` para generar la línea
/// base (`inventario_base.dart`), así que solo usa API del SDK y nada de `lib/`.

const _acciones = <SemanticsAction, String>{
  SemanticsAction.tap: 'tap',
  SemanticsAction.longPress: 'longPress',
  SemanticsAction.increase: 'increase',
  SemanticsAction.decrease: 'decrease',
};

/// Raíz del árbol semántico de la vista de la prueba.
SemanticsNode raizSemantica(WidgetTester tester) =>
    tester.binding.renderViews.first.owner!.semanticsOwner!.rootSemanticsNode!;

/// Todos los nodos visibles (no fusionados en su padre ni ocultos), en orden de recorrido.
List<SemanticsNode> nodosSemanticos(WidgetTester tester) {
  final nodos = <SemanticsNode>[];
  void visitar(SemanticsNode n) {
    final d = n.getSemanticsData();
    if (!n.isMergedIntoParent && !n.isInvisible && !d.flagsCollection.isHidden) nodos.add(n);
    n.visitChildren((h) {
      visitar(h);
      return true;
    });
  }

  visitar(raizSemantica(tester));
  return nodos;
}

/// Acciones del nodo que cuentan para el inventario (`tap+focus`, `longPress`…); vacío si ninguna.
String accionesDe(SemanticsNode n) {
  final d = n.getSemanticsData();
  final partes = [
    for (final MapEntry(key: a, value: nombre) in _acciones.entries)
      if (d.hasAction(a)) nombre,
    if (d.flagsCollection.isFocused != Tristate.none) 'focus',
  ];
  return partes.join('+');
}

/// Roles de control del nodo: botón, enlace, campo de texto, deslizador, tecla, casilla,
/// interruptor u opción de un grupo exclusivo.
List<String> _rolesDeControl(SemanticsNode n) {
  final f = n.getSemanticsData().flagsCollection;
  return [
    if (f.isButton) 'button',
    if (f.isLink) 'link',
    if (f.isTextField) 'textField',
    if (f.isSlider) 'slider',
    if (f.isKeyboardKey) 'keyboardKey',
    if (f.isChecked != CheckedState.none) 'checkbox',
    if (f.isToggled != Tristate.none) 'toggle',
    if (f.isInMutuallyExclusiveGroup) 'radio',
  ];
}

/// Rol semántico del nodo (H-17 b): sus roles de control, el `SemanticsRole` si lo hay (pestaña,
/// panel…) y `inhabilitado` si declara un rol de control y está inhabilitado. Vacío si no declara
/// ninguno.
String rolesDe(SemanticsNode n) {
  final d = n.getSemanticsData();
  final control = _rolesDeControl(n);
  return [
    ...control,
    if (d.role != SemanticsRole.none) 'role:${d.role.name}',
    if (control.isNotEmpty && d.flagsCollection.isEnabled == Tristate.isFalse) 'inhabilitado',
  ].join('+');
}

/// Normaliza un rótulo: espacios duros y repetidos a un espacio, dígitos en `#`.
String _normalizar(String t) =>
    t.replaceAll(' ', ' ').replaceAll(RegExp(r'\s+'), ' ').trim().replaceAll(RegExp(r'\d'), '#');

/// Primera línea del rótulo que tiene alguna letra (o la primera no vacía si ninguna la tiene),
/// tomada del rótulo, el tooltip, la pista o el valor; si el nodo no tiene ninguno, la del primer
/// descendiente que lo tenga. Los dígitos van en `#` (los montos y fechas de la demo no cuentan
/// como diferencia) y una columna de número («01») no tapa el nombre de la fila.
String rotuloDe(SemanticsNode n) {
  String? propio(SemanticsNode x) {
    final d = x.getSemanticsData();
    for (final t in [d.label, d.tooltip, d.hint, d.value]) {
      final lineas = t.split('\n').map((l) => l.trim()).where((l) => l.isNotEmpty).toList();
      if (lineas.isEmpty) continue;
      return lineas.firstWhere((l) => l.contains(RegExp('[A-Za-zÁÉÍÓÚÑáéíóúñ¡¿]')), orElse: () => lineas.first);
    }
    return null;
  }

  String? buscar(SemanticsNode x) {
    final p = propio(x);
    if (p != null) return p;
    String? r;
    x.visitChildren((h) {
      r = buscar(h);
      return r == null;
    });
    return r;
  }

  return _normalizar(buscar(n) ?? '');
}

/// Un nodo entra al inventario si tiene alguna acción o algún rol de control (un contenedor con
/// solo `SemanticsRole`, como un formulario o un panel, no entra).
bool _cuenta(SemanticsNode n) => accionesDe(n).isNotEmpty || _rolesDeControl(n).isNotEmpty;

/// Rótulo completo (todas sus líneas, separadas por « / »), acciones y roles de cada nodo del
/// inventario, en orden de recorrido: el detalle que acompaña al inventario para revisarlo a mano.
List<String> recolectarDetalle(WidgetTester tester) => [
      for (final n in nodosSemanticos(tester))
        if (_cuenta(n))
          '${n.getSemanticsData().label.split('\n').map(_normalizar).join(' / ')}|${accionesDe(n)}|${rolesDe(n)}',
    ];

/// Inventario ordenado de la vista actual.
List<String> recolectar(WidgetTester tester) {
  final entradas = <String>[
    for (final n in nodosSemanticos(tester))
      if (_cuenta(n)) '${rotuloDe(n)}|${accionesDe(n)}|${rolesDe(n)}',
  ]..sort();
  return entradas;
}

/// Nodos con `tap` cuyo rótulo completo contiene alguno de [textos].
List<SemanticsNode> nodosTocablesCon(WidgetTester tester, Iterable<String> textos) => [
      for (final n in nodosSemanticos(tester))
        if (n.getSemanticsData().hasAction(SemanticsAction.tap) &&
            textos.any((t) => n.getSemanticsData().label.contains(t)))
          n,
    ];

// ---------------------------------------------------------------------------------------------
// Gestos de puntero (H-17 a)
// ---------------------------------------------------------------------------------------------

/// Archivo (ruta de la URI) donde se escribió el widget del elemento. `flutter test` registra la
/// ubicación de creación de cada widget (`--track-widget-creation`, activo por defecto); `null` si
/// no la hay.
String? archivoCreador(Element e) {
  final json = e.toDiagnosticsNode().toJsonMap(
        InspectorSerializationDelegate(service: WidgetInspectorService.instance, subtreeDepth: 0),
      );
  final ubicacion = json['creationLocation'];
  final archivo = ubicacion is Map ? ubicacion['file'] : null;
  return archivo is String ? archivo.replaceAll(r'\', '/') : null;
}

/// `true` si el widget se escribió en el `lib/` de la app (no en el SDK, ni en un paquete, ni en
/// una prueba). Vale igual en el árbol actual y en la copia de `b36bd99`.
bool creadoEnLaApp(Element e) => archivoCreador(e)?.contains('/ahorra_mas_app/lib/') ?? false;

Iterable<String> _noNulos(Map<String, Object?> m) => [
      for (final MapEntry(key: k, value: v) in m.entries)
        if (v != null) k,
    ];

/// Callbacks no nulos de un widget de gesto, por nombre. Vacío si no es un widget de gesto.
List<String> callbacksDe(Widget w) {
  if (w is GestureDetector) {
    return _noNulos({
      'onTapDown': w.onTapDown,
      'onTapUp': w.onTapUp,
      'onTap': w.onTap,
      'onTapMove': w.onTapMove,
      'onSecondaryTap': w.onSecondaryTap,
      'onSecondaryTapDown': w.onSecondaryTapDown,
      'onSecondaryTapUp': w.onSecondaryTapUp,
      'onTertiaryTapDown': w.onTertiaryTapDown,
      'onTertiaryTapUp': w.onTertiaryTapUp,
      'onDoubleTapDown': w.onDoubleTapDown,
      'onDoubleTap': w.onDoubleTap,
      'onLongPressDown': w.onLongPressDown,
      'onLongPress': w.onLongPress,
      'onLongPressStart': w.onLongPressStart,
      'onLongPressMoveUpdate': w.onLongPressMoveUpdate,
      'onLongPressUp': w.onLongPressUp,
      'onLongPressEnd': w.onLongPressEnd,
      'onSecondaryLongPress': w.onSecondaryLongPress,
      'onSecondaryLongPressStart': w.onSecondaryLongPressStart,
      'onTertiaryLongPress': w.onTertiaryLongPress,
      'onVerticalDragDown': w.onVerticalDragDown,
      'onVerticalDragStart': w.onVerticalDragStart,
      'onVerticalDragUpdate': w.onVerticalDragUpdate,
      'onVerticalDragEnd': w.onVerticalDragEnd,
      'onHorizontalDragDown': w.onHorizontalDragDown,
      'onHorizontalDragStart': w.onHorizontalDragStart,
      'onHorizontalDragUpdate': w.onHorizontalDragUpdate,
      'onHorizontalDragEnd': w.onHorizontalDragEnd,
      'onPanDown': w.onPanDown,
      'onPanStart': w.onPanStart,
      'onPanUpdate': w.onPanUpdate,
      'onPanEnd': w.onPanEnd,
      'onScaleStart': w.onScaleStart,
      'onScaleUpdate': w.onScaleUpdate,
      'onScaleEnd': w.onScaleEnd,
      'onForcePressStart': w.onForcePressStart,
      'onForcePressPeak': w.onForcePressPeak,
    }).toList();
  }
  if (w is InkResponse) {
    return _noNulos({
      'onTap': w.onTap,
      'onTapDown': w.onTapDown,
      'onTapUp': w.onTapUp,
      'onDoubleTap': w.onDoubleTap,
      'onLongPress': w.onLongPress,
      'onLongPressUp': w.onLongPressUp,
      'onSecondaryTap': w.onSecondaryTap,
      'onSecondaryTapDown': w.onSecondaryTapDown,
      'onSecondaryTapUp': w.onSecondaryTapUp,
    }).toList();
  }
  if (w is RawGestureDetector) return [for (final t in w.gestures.keys) '$t'];
  if (w is Listener) {
    return _noNulos({
      'onPointerDown': w.onPointerDown,
      'onPointerMove': w.onPointerMove,
      'onPointerUp': w.onPointerUp,
      'onPointerHover': w.onPointerHover,
      'onPointerCancel': w.onPointerCancel,
      'onPointerPanZoomStart': w.onPointerPanZoomStart,
      'onPointerSignal': w.onPointerSignal,
    }).toList();
  }
  return const [];
}

/// Callbacks que el árbol semántico puede exponer como acción (`tap`, `longPress`, desplazar).
const _conAccionSemantica = {
  'onTap',
  'onLongPress',
  'onVerticalDragDown',
  'onVerticalDragStart',
  'onVerticalDragUpdate',
  'onVerticalDragEnd',
  'onHorizontalDragDown',
  'onHorizontalDragStart',
  'onHorizontalDragUpdate',
  'onHorizontalDragEnd',
};

/// Por qué el gesto no llega al lector de pantalla, o `null` si llega: es un `Listener` (nunca
/// tiene semántica), el widget excluye su semántica, un ancestro la excluye, o ninguno de sus
/// callbacks tiene acción semántica (p. ej. solo `onTapDown` o `onDoubleTap`).
String? motivoOculto(Element e, List<String> callbacks) {
  final w = e.widget;
  if (w is Listener) return 'listener';
  if ((w is GestureDetector && w.excludeFromSemantics) ||
      (w is InkResponse && w.excludeFromSemantics) ||
      (w is RawGestureDetector && w.excludeFromSemantics)) {
    return 'excludeFromSemantics';
  }
  var excluido = false;
  e.visitAncestorElements((a) {
    final aw = a.widget;
    if ((aw is ExcludeSemantics && aw.excluding) || (aw is Semantics && aw.excludeSemantics)) {
      excluido = true;
      return false;
    }
    return true;
  });
  if (excluido) return 'ancestroExcluye';
  if (w is! RawGestureDetector && !callbacks.any(_conAccionSemantica.contains)) return 'sinAccionSemantica';
  return null;
}

String _tipoYArchivo(Element e) =>
    '${e.widget.runtimeType}[${callbacksDe(e.widget).join(',')}]@${archivoCreador(e)!.split('/').last}';

/// Gestos de puntero (H-17 a): cada `GestureDetector`, `InkWell`/`InkResponse`,
/// `RawGestureDetector` o `Listener` **escrito en `lib/`**, montado y con algún callback no nulo
/// que el árbol semántico **no** ve ([motivoOculto]). Entrada: `Tipo[callbacks]@archivo|motivo`.
/// Los gestos que el árbol sí ve ya están en [recolectar].
List<String> recolectarGestos(WidgetTester tester) => [
      for (final e in tester.allElements)
        if (callbacksDe(e.widget).isNotEmpty && creadoEnLaApp(e))
          if (motivoOculto(e, callbacksDe(e.widget)) case final motivo?) '${_tipoYArchivo(e)}|$motivo',
    ]..sort();

/// Todos los gestos activos escritos en `lib/` (los vea o no la semántica): el detalle por estado
/// que acompaña al inventario para revisarlo a mano.
List<String> recolectarTodosLosGestos(WidgetTester tester) => [
      for (final e in tester.allElements)
        if (callbacksDe(e.widget).isNotEmpty && creadoEnLaApp(e)) _tipoYArchivo(e),
    ]..sort();
