# 2026-11-27-ui-libreta · Entrega del Carpintero: Rebanada 0 + rediseño visual «Libreta de ahorro»

> **Auditor externo (Codex): no leas auditoria-claude.md antes de emitir tu veredicto.**

| Campo | Valor |
|---|---|
| Proyecto | Ahorra+ · Impulsa Tech, C.A. |
| Autor | Carpintero (subagente Claude) |
| Fecha | 2026-11-27 |
| Rama | `ui-mejoras` (sin commit ni push) |
| Plan | `2026-11-27-ui-libreta-plan.md` (Líder) |
| Decisiones que mandan sobre el plan | UI-08 (tapa plana, sin degradado, sombra ni anillos), UI-09 (6 tintas), **UI-10 (botones en píldora)**, UI-11 (lámina de 14 px con borde), UI-12 (asientos del Cofre con `GET /metas/{id}/aportes`), **UI-13 (solo visual)**, **UI-14 (vacíos sin acción, ronda 3)** |
| Rebanadas entregadas | **R0** (R0-1, R0-2, R0-3, R0-4 solo comentario, R0-5 en L3, R0-6) · **L1 · L2 · L3 · L4 · L5 · L6 · L7** completas |
| Estado | Ronda 1: auditada, cierre `OBSERVADO`. Ronda 2 (§8): auditada (Auditor-Claude: APROBADO CON OBSERVACIONES condicionado a H2-01; Codex: RECHAZADO por H-09). Ronda 3 (§9): auditada, cierre §9 `OBSERVADO`. Ronda 4 (§10, E-13…E-22): auditada (Auditor-Claude: APROBADO CON OBSERVACIONES, H4-01; Codex: RECHAZADO sin ALTO, H-17/H-18/H-19) → M-UI-01. **Ronda 5 (§11, H-18/H4-01, H-17/H4-02, H-19): `EN_DOBLE_AUDITORIA`** (pendiente de Auditor-Claude ∥ Codex). No me auto-apruebo |

---

## 1 · Contexto leído (Paso 0)

- `CLAUDE.md` (§4, §7 Flutter, §8), `AGENTS.md`, `README.md`, `PRODUCT.md`, `DESIGN.md`, `docs/contrato-api.md` (§3.3 aportes, espejo).
- `docs/auditorías/2026-11-27-ui-decisiones.md` (UI-01…UI-13), `2026-11-27-ui-cierre.md` §9 (consolidación de la ronda 2: C2-01…C2-09), `2026-11-27-ui-libreta-plan.md` completo (§0 Rebanada 0, §1 diagnóstico, §2 dirección de arte, §3 bocetos, §4.1 DESIGN.md, §5 alcance/criterios/pruebas, §6 rebanadas).
- Capturas «antes»: `docs/auditorías/2026-11-27-ui-evidencias/despues-r2/` (Inicio, Cofre).
- Código abierto antes de tocarlo: `app_theme.dart`, `libreta.dart`, `comunes.dart`, `dinero_widgets.dart`, `teclado_pin.dart`, `shell.dart`, `login_screen.dart`, `home_screen.dart`, `grafico_posicion.dart`, `cofre_screen.dart`, `cofre_widgets.dart`, `boton_apartar.dart`, `espejo_screen.dart`, `resultado_pago.dart`, `pago_tdc_flow_screen.dart` (:95-200), `pagar_screen.dart` (:45-62), `cuenta_screen.dart` (:110-125), `crear_meta_screen.dart` (:140-160), `meta_detalle_screen.dart` (:490-540), `cofre_providers.dart`, `cofre_models.dart`, `consolidacion_models.dart`, `fechas.dart`, `dinero.dart` (solo lectura), `fake_api.dart` (:190-216, :958-961, :1195-1250, :1700-1722, solo lectura), y todas las pruebas de `test/widget/*`, `test/fake/fake_api_test.dart`, `test/capturas/*`.
- Skills usadas: `frontend-design` (dos pasadas, «tells»: se evitó el kit de tarjetas iguales, el número en marcadores donde no hay secuencia y las mayúsculas fuera de estampas), `ui-ux-pro-max` (stack `flutter`: `Semantics`, `TextScaler`; lista previa a la entrega de `pro-rules.md`: contraste en ambos temas, movimiento reducido, 48 dp, texto grande), `dataviz` (validador de paleta ejecutado, §4.4).
- **No abierto:** `backend/data/`, `Documentos/`, `C:\dev\Fintech-s3fix`.

---

## 2 · Qué se hizo y por qué, por rebanada

### R0 · Cierre de la ronda 2 (en el diseño nuevo)

| # | Hallazgo | Cambio | Archivo:línea |
|---|---|---|---|
| R0-1 | C2-01 (ALTO) | El encabezado persistente del paso 2 rotula su «≈ $» con la fecha: `_conUsd(_cotizacion!.totalCts, rotular: true)`. No se toca `_solicitud`, `_pagar`, `montoCts`, `Idempotency-Key` ni el step-up | `pago_tdc_flow_screen.dart:186-188` |
| R0-2 | C2-02 (MEDIO) | `MetaCard` recibe `tasaBsX10000`/`fechaTasa` de la **misma** `tasaHoyProvider` que el encabezado «Mis metas»: acumulado y objetivo llevan «≈ Bs … de ≈ Bs …» y «Hoy toca» su «≈ Bs». Sin tasa no aparece ningún Bs. La estampa del sello sigue solo en USD | `cofre_widgets.dart` (`MetaCard`, `_bs`), `cofre_screen.dart` (`tasa` pasada a `_Destacada` y a cada meta de «Mis metas») |
| R0-3 | C2-03 (MEDIO) | Ningún rótulo dice «de hoy»: `Equivalencia.rotulo(null)` → «a tasa BCV vigente»; Resultado «(tasa BCV vigente, no la del pago)»; Pagar «(tasa vigente, no la de cada pago)»; Cuenta «(tasa vigente, no la de cada movimiento)»; Crear meta usa `Equivalencia.rotulo(tasa.fecha)`. `grep -rn "tasa de hoy\|BCV de hoy" lib/` → vacío | `dinero_widgets.dart:64-67`, `resultado_pago.dart` (rúbrica), `pagar_screen.dart:56`, `cuenta_screen.dart:120`, `crear_meta_screen.dart:152` |
| R0-4 | C2-04 (BAJO) | **Solo el comentario** («la API publica la comisión cobrada; la rama "habría sido" es defensiva») y una prueba con el payload real (`comisionCts: 0`). **El cambio de `fake_api.dart:1713` NO se aplicó** (UI-13): queda residual (§6) | `resultado_pago.dart` (doc de `_comisionYTotal`) |
| R0-5 | C2-05 (INFO) | Resuelto en L3: estado y «$x sellado» en un `Wrap` bajo el nombre; con texto grande (ancho útil < 300 dp de texto base) la estampa baja bajo el nombre y nunca lo parte | `cofre_widgets.dart` (`MetaCard`, `LayoutBuilder`) |
| R0-6 | C2-07 (BAJO) | `EN_VERIFICACION` → «Total de la operación» (puede pasar a `CAPTURADO`, `EstadoPago.java:21`). `switch` exhaustivo y sin `default` | `resultado_pago.dart` (`_comisionYTotal`) |

### L1 · Fundaciones (todas las pantallas)

- **`app_theme.dart`:** contrato de dirección «Libreta de ahorro»; paleta de gráficos de **6 tintas** (`serieClaro`/`serieOscuro`, `maxSeries = 6`, sin violeta, rojo ni verde); `cifraCondensada()`; lámina/`cardTheme` de **14 px con borde** (UI-11); campos 8 px; diálogos y hojas 14 px; snackbars 8 px; **botones en píldora sin cambios** (UI-10); `PasarPagina` (L7) en `pageTransitionsTheme`.
- **`libreta.dart`:** `Lamina` con `EstiloLamina {tarjeta, folio, recibo}` (misma clase); nuevos `TapaLibreta` (+`.franja`), `Costura`, `EncabezadoFolio`, `EncabezadoAsientos`, `Asiento`, `ReglaTotal`, `BordeTalon`, `Estampar`, `SelloEstampado` (doble contorno, rotación, desgaste determinista), `EscaleraTasa`; restilizados con la **misma API**: `SelloRectangular` (ahora estampa violeta −4°), `MarcaDia` (3 px, ±2,5°), `TiraProgreso` (8 dp, extremos rectos, marcas al 25/50/75 %), `PildoraTasa` (etiqueta de 6 px que **envuelve** en vez de cortar la fecha). `AnillosTapa` se borró (ya no tiene usos).
- **`comunes.dart`:** `TituloSeccion` con aspecto de folio (mismo texto); `LaminaEsqueleto` como renglones planos; `EstadoVacio`/`VistaError` sin círculos; `EtiquetaEstado` de 6 px; `AvisoSinClaves` con `color` opcional (para la tapa).
- **`shell.dart`** (solo decoración): la barra de navegación cambia la sombra por una regla superior de 1 px. Indicador en **píldora** (se conserva, en el espíritu de UI-10).

### L2 · Inicio (`home_screen.dart`, `grafico_posicion.dart`)
Barra superior y tapa del mismo vino, a sangre, sin sombra ni anillos (UI-08), con la costura inferior; total en Condensed 64 sp; «Protegido en divisas» con barra de extremos rectos; etiqueta de tasa. Sobre la hoja: vínculos, **Ruta de hoy** con guía punteada (técnica de «leader»: la guía corre por detrás y el texto la tapa con el color del papel), y el folio «¿Dónde está tu dinero?» (dona de 208 dp, hueco 66, anillo 26/34, sin esquinas, 2 dp de separación, tintas de libreta; ficha de la porción con barra de color; **asientos numerados 01–05 con USD arriba y Bs debajo**; total con doble subrayado).

### L3 · Cofre (`cofre_screen.dart`, `cofre_widgets.dart`)
Meta del día como bloque de la hoja con el **Sello estampado**; «Hoy toca apartar» como cifra protagonista de 52 sp; racha como folio tocable («16 días de racha», «1,25x») con marcas estampadas; **Espejo** en la hoja (pérdida evitada en vino 30 sp + ≈ USD + frase + aviso); **«Asientos del cofre»** con `aportesProvider` (los 5 más recientes de la meta del día, fecha, concepto, USD y **Bs del ledger** con la columna «US$ / Bs al aportar»; retiro en Tinta Gris con «−»; carga en renglones esqueleto; error en una línea con «Reintentar»; «Ver los N asientos» abre el detalle); «Mis metas» como folio con una meta por bloque separada por renglón.
*Desvío del plan:* el Espejo va **antes** de los asientos, porque `recorrido_test.dart:73` toca «Espejo de Impacto» sin desplazarse y debe quedar en la primera pantalla (ninguna prueba existente se cambió por esto).

### L4 · Ingreso (`login_screen.dart`, `teclado_pin.dart`)
Paso 1: la pantalla entera es la **tapa cosida** (sin degradado ni chips de beneficios): marca invertida, «Modo demo» como etiqueta, grabado «Libreta de ahorro», «Hola de nuevo» en Condensed 48 sp, la **etiqueta del titular** (lámina con filete interior) con V/E y la cédula sobre su renglón, «Continuar» invertido (fondo Sobre Tapa, letra vino). Paso 2: franja de tapa con la cédula en una etiqueta, «Mis bancos» como folio desplegable con asientos numerados, **casillas** del PIN (nunca el dígito; `Semantics` «PIN: n de 6 dígitos») y **teclado plano** de 64×56 dp con renglones. Entre pasos, fundido de 180 ms. **No se tocaron** `_continuar`, `_entrar`, `_digito`, `_borrar`, `_volver`, el recuerdo del equipo, el saldo rápido ni la validación.

### L5 · Espejo (`espejo_screen.dart`)
Folio con «Lo que tu cofre salvó», la pérdida evitada en Condensed 52 sp (`primary`), su ≈ USD, la frase del contrato (`espejo-frase`, una sola `Lamina` ancestro) y la estampa **PROVISIONAL** (+3°) si aplica; folio «La tasa en el mes» con la **escalera** (solo los dos puntos reales del contrato, tramo recto, sin interpolar); devaluación; «Asientos del mes» (saldo de cofres con ≈ Bs a la tasa de cierre, tasas de inicio y cierre, inflación, dinero total); explicación y aviso. La lógica de mes no cambió.

### L6 · Resultado del pago (`resultado_pago.dart`)
**Talón** con borde dentado (`Lamina(estilo: recibo)`): rótulo, **estampa del estado** (−6°, decorativa; `switch` exhaustivo: PAGADO verde, EN PROCESO/EN REVISIÓN/REVERSADO/POR CONFIRMAR gris, RECHAZADO rojo), título, explicación, etiqueta de tasa y rúbrica, asientos con la cabecera «Bs / USD» (solo «Bs» sin tasa), total bajo el doble subrayado en Condensed 26 sp (una sola vez). «Línea de tiempo» como asientos numerados por `secuencia`. La vista pasa de `ListView` a `SingleChildScrollView` (contenido corto y fijo) para que la línea de tiempo exista aunque el talón llene la pantalla. **Sin vibración** (UI-13).

### L7 · Cierre
`PasarPagina` (página nueva desde la derecha con filo de 1 px y fundido; sin movimiento con `disableAnimations`), `DESIGN.md` reescrito según §4.1 **con la píldora conservada**, `README.md:103` con la cifra real de pruebas, arnés de capturas con carpeta configurable y escenas nuevas, validador de paleta y esta entrega.

---

## 3 · Archivos

**Código de presentación (`mobile/ahorra_mas_app/lib/`):** `core/theme/app_theme.dart`, `core/widgets/libreta.dart`, `core/widgets/comunes.dart`, `core/widgets/dinero_widgets.dart` (solo `Equivalencia.rotulo` y un comentario), `core/widgets/teclado_pin.dart`, `app/shell.dart` (solo decoración), `features/auth/presentation/login_screen.dart`, `features/consolidacion/presentation/home_screen.dart`, `features/consolidacion/presentation/widgets/grafico_posicion.dart`, `features/consolidacion/presentation/cuenta_screen.dart` (un texto), `features/cofre/presentation/cofre_screen.dart`, `features/cofre/presentation/widgets/cofre_widgets.dart`, `features/cofre/presentation/espejo_screen.dart`, `features/cofre/presentation/crear_meta_screen.dart` (un rótulo), `features/pagos/presentation/resultado_pago.dart`, `features/pagos/presentation/pago_tdc_flow_screen.dart` (una línea), `features/pagos/presentation/pagar_screen.dart` (un texto).

**Pruebas (`mobile/ahorra_mas_app/test/`):** `widget/libreta_ui_test.dart` (**nuevo**, 26 pruebas), `widget/pagos_ui_test.dart` (grupo R0 añadido + 2 aserciones R0-6), `widget/cofre_ui_test.dart` (grupo R0-2 añadido + aserción R0-3), `widget/estados_ui_test.dart` (9 pares de contraste nuevos), `capturas/capturas_test.dart` y `capturas/arnes_capturas.dart` (carpeta configurable y escenas nuevas).

**Docs:** `DESIGN.md`, `README.md`, este archivo, `docs/auditorías/2026-11-27-ui-evidencias/libreta/` (50 PNG + `validador-paleta.txt` + `verificacion.txt`).

**Lo que NO se tocó (verificado):** `git diff --stat -- pubspec.yaml pubspec.lock lib/fake lib/features/*/domain lib/features/*/data lib/core/money lib/core/util lib/app/router.dart */pagos_providers.dart */cofre_providers.dart backend mocks` → **vacío**. Ni `ServicioPagoTdc`, ni `intento_pago`, ni `step_up.dart`, ni rutas, ni FakeApi, ni DTOs, ni contrato. Ninguna `ValueKey` existente se renombró ni se borró. Sin dependencias ni fuentes nuevas.

---

## 4 · Evidencia (comandos y salidas reales)

Flutter 3.47.9 (stable), Windows 11, Git Bash. Salidas literales en `2026-11-27-ui-evidencias/libreta/verificacion.txt`.

### 4.1 · Análisis y pruebas
```
$ cd mobile/ahorra_mas_app && flutter analyze
No issues found! (ran in 2.2s)
$ flutter test
00:06 +152 ~1: All tests passed!
$ flutter test test/widget/libreta_ui_test.dart
00:02 +26: All tests passed!
```
- Línea base antes de tocar nada: `+118 ~1: All tests passed!` (mismo equipo).
- **+34 pruebas nuevas:** 26 en `libreta_ui_test.dart` + 5 en `pagos_ui_test.dart` (R0-1 a 1,0× y 1,3×, R0-1 sin tasa, R0-3, R0-4) + 3 en `cofre_ui_test.dart` (R0-2 a, b, c). `~1` = capturas omitidas por etiqueta.

### 4.2 · Aserciones existentes que cambian (solo las 3 que autoriza el plan, ninguna se debilita)
| Archivo:línea | Antes | Ahora | Por qué |
|---|---|---|---|
| `cofre_ui_test.dart:124` | `'≈ $… a tasa BCV de hoy'` | `'≈ $… a tasa BCV vigente'` + `find.textContaining('de hoy')` → `findsNothing` | R0-3 (C2-03): texto exacto de igual rigor y una aserción más |
| `pagos_ui_test.dart:111-117` | EN_VERIFICACION ⇒ «Total a debitar» | ⇒ «Total de la operación» y **ningún** «Total a debitar» | R0-6 (C2-07): más estricta |
| `pagos_ui_test.dart:272` | tabla: `enVerificacion: ('Total a debitar', …)` | `('Total de la operación', …)` | R0-6 |

`recorrido_test.dart:137` («Total a debitar» del paso 2 del flujo) **no cambia**.

### 4.3 · Capturas (arnés R0)
```
$ flutter test --tags capturas --run-skipped --update-goldens --dart-define=CAPTURAS_DIR=goldens-libreta test/capturas
00:08 +16: All tests passed!     (sin ningún "AVISO capturas": cero excepciones de layout)
```
50 PNG movidas a `docs/auditorías/2026-11-27-ui-evidencias/libreta/` (no se sobrescribieron `despues/` ni `despues-r2/`). Pares «antes» (`despues-r2/`) / «después» (`libreta/`) con los mismos nombres `01`…`15`, `pago-paso2-*`, `inicio-1280`, `pagar-1280`, `inicio-texto130`, `pagar-texto130`, `resultado-texto130`; nuevas: `16-cofre-asientos-{claro,oscuro}`, `17-espejo-escalera-{claro,oscuro}`, `18-resultado-pagado-{claro,oscuro}`, `20-login-pin-bancos-{claro,oscuro}`, `22-meta-pausada-sellada-texto130`, `23-pago-paso3-claro`, `23-pago-paso3-texto130`, `cofre-texto130`, `espejo-texto130`. **Revisadas a ojo** (y corregidas antes de entregar): Ruta de hoy cortada → técnica de «leader»; rótulo «Posición global» cortado a 1,3× → `Wrap`; etiqueta de tasa con la fecha cortada → envuelve; cabecera del talón partida en 3 líneas → estampa junto al rótulo y título a todo el ancho; cabecera de cifras no alineada a la derecha y fecha de asiento encimada a 1,3× → columnas que escalan con el texto.

### 4.4 · Validador de paleta (`dataviz/scripts/validate_palette.js`, salida en `libreta/validador-paleta.txt`)
- Claro sobre hoja `#EEF2EE`: **ALL CHECKS PASS**; WARN de contraste en azul sello `#3B9CC4` (2,76:1).
- Claro sobre lámina `#FBFCFA`: **ALL CHECKS PASS**, sin WARN.
- Oscuro sobre `#111613`: **ALL CHECKS PASS**; WARN de CVD verde libreta ↔ vino tinta (ΔE 7,5 deutan).
- Codificación secundaria de los dos WARN: asientos numerados con nombre y montos siempre visibles, 2 dp de separación entre porciones (coinciden con el plan §2.7).

### 4.5 · Criterios de aceptación (plan §5.4)
| # | Resultado | Evidencia |
|---|---|---|
| A-1 | ✔ analyze limpio; 152 + 1 omitida | §4.1 |
| A-2 | ✔ R0-1, R0-2, R0-3, R0-5, R0-6 con pruebas; R0-4 parcial por UI-13 (comentario + prueba; FakeApi residual) | `pagos_ui_test.dart` grupo «R0», `cofre_ui_test.dart` grupo «R0-2», `libreta_ui_test.dart` «R0-5» |
| A-3 | ✔ con la ruta que pidió la mesa (`2026-11-27-ui-evidencias/libreta/`); sin `21-stepup` (§6) | §4.3 |
| A-4 | ✔ Ingreso/Inicio con `TapaLibreta`, Cofre/Resultado con `SelloEstampado`, Inicio/Espejo/Resultado con `EncabezadoAsientos`; sin degradado ni sombra (`_sinDegradadoNiSombra`) | `libreta_ui_test.dart` L2, L4 |
| A-5 | ✔ 9 pares nuevos ≥ 4,5:1 en claro y oscuro; tintas ≥ 3:1 o leyenda visible | `estados_ui_test.dart:112-138`, §4.4 |
| A-6 | ✔ cada asiento de Inicio con USD y Bs; Cofre con Bs del ledger; total una vez con su «≈ $»; sin tasa ningún «≈» | `libreta_ui_test.dart` L2/L3/L6, R0-2 (c) |
| A-7 | ✔ un `SelloRectangular`/estampa por vista (la prueba con dos metas selladas sigue verde) | `cofre_ui_test.dart:137-163` |
| A-8 | ✔ colchón, sin aporte y retiro nunca en `peligro` | `libreta_ui_test.dart` «sin rojo», «retiro» |
| A-9 | ✔ `maxSeries == 6`, 6 distintas por tema, sin sello/peligro/éxito; la prueba del asistente sigue verde | `libreta_ui_test.dart` «tintas de libreta», «dona» |
| A-10 | ✔ estampa sin `Opacity` con movimiento reducido; `PasarPagina` sin `SlideTransition` | `libreta_ui_test.dart` «movimiento reducido» |
| A-11 | ✔ Inicio, Cofre (con asientos) y Espejo a 1,3× sin excepción; Resultado a 1,3× (prueba E-2 existente); meta pausada y sellada con nombre ≤ 2 líneas | `libreta_ui_test.dart` «texto a 1,3×», «R0-5» |
| A-12 | ✔ avisos intactos | `recorrido_test.dart:76-77`, `estados_ui_test.dart:142` |
| A-13 | ✔ salvo `lib/app/shell.dart` (solo decoración de la barra; el plan lo pedía en §2.8 y lo excluía en A-13: se registra el desvío) | §3 |
| A-14 | ✔ ningún `double` nuevo en dinero: todos son geometría o tipografía (`tamano`, `grados`, `alto`, anchos, `Animation<double>`) | `git diff -U0 -- lib \| grep "^+" \| grep double` |
| A-15 | ✔ `DESIGN.md` y `README.md:103` actualizados; ningún `.md` nuevo fuera de `docs/auditorías/` | §3 |

---

## 5 · Desvíos del plan (con su porqué)

1. **Botones en píldora** en toda la app (UI-10) — se ignoró el botón rectangular de 10 px del plan. El indicador de la barra de navegación también se queda en píldora (mismo lenguaje de forma).
2. **R0-4 sin `fake_api.dart:1713`** (UI-13): solo el comentario y la prueba del payload real; tampoco se añadió la prueba de `test/fake/fake_api_test.dart` (fallaría sin el cambio).
3. **Sin vibración** al estampar (UI-13: es comportamiento, no presentación).
4. **Espejo antes de los asientos** en el Cofre (prueba existente `recorrido_test.dart:73`).
5. **«Pasar página»** usa la duración de la ruta de `MaterialPage` (300 ms entrada y salida), no 280/220 ms: cambiarla exige tocar las rutas (`router.dart`), fuera de alcance (UI-13).
6. **Resultado** con `SingleChildScrollView` en vez de `ListView` (contenido corto; evita que la línea de tiempo deje de construirse).
7. `shell.dart` cambiado (solo decoración), ver A-13.
8. Racha del Cofre: el folio dice «16 días de racha» con «1,25x» como detalle (el plan proponía «Racha» con el detalle «16 días de racha»): la cifra de días es lo que la persona lee primero, y el texto tocable que fija la prueba se conserva.

---

## 6 · Residuales y lo no hecho

| ID | Severidad sugerida | Descripción | Propuesta |
|---|---|---|---|
| R0-4b (C2-04) | BAJO | La `FakeApi` sigue publicando `comisionCts` en un rechazo (`fake_api.dart:1713`); en modo demo un rechazo muestra «(habría sido …)», que el núcleo real no produce. Excluido por UI-13 | Una línea en un ciclo que autorice tocar la `FakeApi` |
| C2-06 | BAJO (residual aceptado) | A 1,3× la fecha del encabezado del paso 2 puede partirse entre líneas («27 / nov»; `23-pago-paso3-texto130.png`). La fecha está completa en pantalla | R4: espacios duros en `Equivalencia`/`Fechas.libreta` |
| C2-08 | INFO | «≈ $0,00» para comisiones de céntimos | R4 |
| C2-09 | INFO | Rúbrica de Pagar fuera de pantalla con el historial | Cumple la regla |
| C-04 | INFO (mejorado) | La etiqueta de tasa ya **envuelve** en vez de cortar la fecha | Cerrar en R4 |
| N-01 | INFO (nuevo) | A 1,3× el título «Cofre Protector» de la barra se acorta («Cofre Pro…») por el botón «Nueva meta» (`cofre-texto130.png`). Barra superior de Material, sin cambios de este paquete | R4 (texto grande) |
| N-02 | INFO (preexistente) | El motivo de rechazo de la FakeApi termina en punto y la vista añade otro («origen.. No se debitó») | Ciclo de FakeApi o de textos |
| N-03 | INFO (comportamiento existente) | Tras «Apartar», la meta del día pasa a la siguiente pendiente (lógica de `CofreScreen`, intacta), así que «Asientos del cofre» muestra los de esa meta; el aporte nuevo se ve en el detalle de la meta que se aportó | Decisión de producto si se quiere fijar la meta |

**NO EJECUTADO:**
- `21-stepup` (captura del diálogo de step-up): no se tomó; el diálogo no cambia de estructura (solo hereda radio 14 px y campos de 8 px). Motivo: tiempo; los auditores pueden tomarla con el arnés.
- `flutter run --dart-define=FAKE_API=true` en emulador: no hay emulador en esta sesión de agente.
- `backend` (`mvnw test`), simuladores y `scripts/prueba_e2e.py`: fuera de alcance (UI-01, solo frontend).
- Capturas reducidas al 25 % (A-4): no se generaron; las capturas a tamaño completo cubren la comparación.

---

## 7 · Cómo reproducir

```bash
cd mobile/ahorra_mas_app
flutter analyze                                   # No issues found!
flutter test                                      # +152 ~1: All tests passed!
flutter test test/widget/libreta_ui_test.dart     # +26
flutter test --tags capturas --run-skipped --update-goldens --dart-define=CAPTURAS_DIR=goldens-libreta test/capturas
#   → test/capturas/goldens-libreta/*.png (comparar con docs/auditorías/2026-11-27-ui-evidencias/despues-r2/)
grep -rn "tasa de hoy\|BCV de hoy" lib/          # vacío (R0-3)
node <dataviz>/scripts/validate_palette.js "#2F5BB7,#8A2A40,#00856F,#A8740C,#3B9CC4,#C2577E" --mode light --surface "#EEF2EE"
node <dataviz>/scripts/validate_palette.js "#5A82D6,#BC4663,#25A386,#B88520,#3E9FC8,#D07397" --mode dark --surface "#111613"
flutter run --dart-define=FAKE_API=true           # demo V-12345678 / PIN 1234
```

Puntos de verificación sugeridos para la doble auditoría (cierre §9.4): C2-01 en el paso 3 a 1,0× y 1,3× con y sin tasa (grupo «R0» de `pagos_ui_test.dart`), C2-02 en «Mis metas» con y sin tasa, C2-03 con `grep`, C2-04 (parcial, residual R0-4b), C2-05 a 1,3×, C2-07 en la tabla de estados; y A-4…A-11 en el diseño nuevo.


---

## 8 · Ronda 2 (Fase E): correcciones E-1…E-12 del cierre `2026-11-27-ui-libreta-cierre.md`

> **Auditor externo (Codex): no leas auditoria-claude.md antes de emitir tu veredicto.**

| Campo | Valor |
|---|---|
| Autor | Carpintero (subagente Claude) · 2026-11-27 |
| Alcance | E-1…E-9 (obligatorias) y E-10…E-12 (recomendadas): **todas aplicadas**, ninguna pasa a R-05 |
| Reglas | UI-13 (solo presentación) y UI-10 (píldora). Sin cambios en providers, rutas, FakeApi, DTOs, `domain/`, `data/`, `core/money`, `pubspec.*`, backend, mocks ni contrato. `ValueKey` y destinos de navegación conservados |
| Estado | `EN_DOBLE_AUDITORIA` (ronda 2). No me auto-apruebo |

### 8.1 · Contexto leído (Paso 0, ronda 2)
`CLAUDE.md` (§4, §7 Flutter, §8), `AGENTS.md`, `DESIGN.md`, `2026-11-27-ui-decisiones.md` (UI-10, UI-13), el plan, mi entrega de la ronda 1,
los dos informes (`-auditoria-claude.md`, `-auditoria-codex.md`) y el cierre (`-cierre.md` §3-§8). Código abierto antes de tocarlo:
`app_theme.dart`, `libreta.dart` (`Lamina`, `EncabezadoFolio`, `MarcaDia`), `cofre_screen.dart`, `cofre_widgets.dart`, `cofre_models.dart`,
`boton_apartar.dart`, `home_screen.dart`, `login_screen.dart`, `resultado_pago.dart`, `dinero_widgets.dart`, `fechas.dart`, y las pruebas
`cofre_ui_test.dart`, `libreta_ui_test.dart`, `estados_ui_test.dart`, `recorrido_test.dart`, `pagos_ui_test.dart`, `helpers.dart`,
`capturas/arnes_capturas.dart`. SDK: `material/page_transitions_theme.dart:764-771`, `material/predictive_back_page_transitions_builder.dart`,
`cupertino/route.dart:1572`, `widgets/overflow_bar.dart`. **No abierto:** `backend/data/`, `Documentos/`.

### 8.2 · Qué se hizo, por corrección

Rutas Dart relativas a `mobile/ahorra_mas_app/`.

| ID | Cierra | Cambio (archivo:línea) | Prueba |
|---|---|---|---|
| **E-1** | CL-01 (+CL-16) | `lib/core/theme/app_theme.dart:462-476`: `android: PredictiveBackPageTransitionsBuilder()`, `iOS`/`macOS: CupertinoPageTransitionsBuilder()`, `windows`/`linux`/`fuchsia: PasarPagina()` (import de `cupertino.dart` con `show`, `:14`). `PasarPagina` no cambia (solo su comentario). `DESIGN.md`: Movimiento (`:342`, «Pasar página solo en web/escritorio… UI-13») y token nuevo `typography.cifra-condensada` (`:64-69`) al que apunta `day-mark.typography` (`:133`) | `libreta_r2_test.dart` grupo «E-1»: builders por plataforma en claro y oscuro; en iOS (`TargetPlatformVariant.only(iOS)`) arrastre de 30 px desde el borde ⇒ se queda (cancelación); arrastre de 400 px ⇒ vuelve a la primera; repetido con `disableAnimations` |
| **E-2** | CL-02 | `cofre_screen.dart:310-360` (`_BloqueEspejo`): toda la `Column` en `Lamina(estilo: folio, relleno: zero, onTap: push('/cofre/espejo'))`; el `EncabezadoFolio` conserva su `onTap` (chevron, 44 dp; es el `InkWell` interno, gana el toque y se navega una sola vez). `home_screen.dart:406-474` (`_RutaDeHoy` pendiente): toda la `Column` (texto, guía, `BotonApartarCuota`, «y N más») en `Lamina(folio, relleno: zero, onTap: go('/cofre/meta/…'))`; se retiró el `InkWell` interior (la lámina lo cubre) | `libreta_r2_test.dart` grupo «E-2»: (a) Cofre: tocar título, cifra `Dinero.bs(perdidaEvitadaBsCts)`, frase y aviso ⇒ abre el Espejo y **un solo** «Atrás» vuelve al Cofre (una sola ruta empujada). (b) Inicio: texto «Ruta de hoy - …», cifra y `tapAt` en el aire entre la guía y el botón ⇒ detalle de la meta; «y 1 más en tu Cofre» ⇒ Cofre; tocar `BotonApartarCuota` ⇒ «¡Apartaste…» y **no** navega |
| **E-3** | CL-03 | `cofre_widgets.dart:176-182` (`_rotuloTasa`, solo `destacada` y con tasa) y `:326-352`: la línea «≈ Bs … de ≈ Bs …» pasa a una `Row` propia que **termina con su rótulo** `Equivalencia.rotulo(fechaTasa)` («a tasa BCV 27 nov», key `meta-bs-tasa-<id>`) en la misma fila. El «≈ Bs» de «Hoy toca» (solo si la destacada no tiene Ruta) lleva el rótulo debajo. «Mis metas» no cambia | `libreta_r2_test.dart` «E-3 y E-4» a 1,0× y 1,3× (360×800): Cofre con la Ruta a 490,00 (24 nov) y la vista a 498,73 (27 nov); en el `MetaCard` destacado **cada** texto «≈ Bs» contiene «a tasa BCV 27 nov» o es `meta-bs-<id>` con su rótulo hit-testable en la misma fila; ningún «490,00» dentro de la meta; sin excepción de layout. `cofre_ui_test.dart` R0-2 (meta no destacada) sin cambios y verde |
| **E-4** | CL-04 | `cofre_screen.dart:175-184`: «Bs 867,79 a tasa BCV fijada para la cuota (498,73 Bs/USD)» y, en su propia línea, «Cuota del 27 nov - 108 periodos restantes» (sin fecha se omite «Cuota del …»). `cofre_widgets.dart:84-92` (`RutaDelDiaCard`): «Cuota del 27 nov: $2,40 - Bs 1.196,96 a tasa BCV fijada para la cuota (498,73 Bs/USD)». Solo texto; ni cálculo ni dato | `cofre_ui_test.dart:96-101` (aserción declarada, §8.4) y caso nuevo `:105` con `fecha` = lunes 24 nov (y sin fecha). En el Cofre, `libreta_r2_test.dart` exige «fijada para la cuota (490,00 Bs/USD)», «Cuota del 24 nov» y ningún «Bs/USD (24 nov)» ni «Bs/USD (27 nov)». `grep -rn "Bs/USD (" lib` → vacío |
| **E-5** | CL-05 | `cofre_widgets.dart:193-227`: con estampa, «≈ Bs 24.936,61 sellados» (+ rótulo en la destacada, E-3) en Tinta Gris, en su línea a todo el ancho **justo bajo el nombre y la estampa** (key `meta-sellado-<id>`); sin estampa, «$10,00 sellado (≈ Bs 4.987,32)» junto al candado. Sin tasa no se añade ningún Bs | `cofre_ui_test.dart:209-222` (ampliación del caso de dos metas selladas): exactamente 2 textos de sellado con su «≈ Bs», ninguno en `c.sello`, **un** `SelloRectangular`. Nuevo `:224`: con `tasaHoyProvider` en error, ningún texto de sellado ni «≈ Bs». `libreta_ui_test.dart` R0-5 a 1,3× verde |
| **E-6** | CL-06 | `cofre_screen.dart:322-347`: «≈ $4,99 a tasa BCV <fecha de tasaFin>», o «≈ $4,99 a tasa BCV de cierre del mes» si `tasaFin` o su fecha es nula. No usa `Equivalencia.rotulo(null)` | `libreta_r2_test.dart` «E-6»: `tasaFin` = 26 nov y vista = 27 nov ⇒ «≈ $4,99 a tasa BCV 26 nov» (nunca «27 nov» ni «vigente»); `tasaFin` nulo ⇒ «de cierre del mes»; a 1,0× y 1,3× sin excepción |
| **E-7** | CL-07 | `login_screen.dart:565-568`: `hintStyle` con `tintaGris` al **80 %** (4,70:1 claro y 5,59:1 oscuro, cálculo del cierre) | `estados_ui_test.dart:140-155`: en claro y oscuro (`platformBrightnessTestValue`), `Color.alphaBlend(hint, superficie)` contra `superficie` ≥ 4,5:1 |
| **E-8** | CL-09 | `login_screen.dart:194-205` (paso 1: `abajo = MediaQuery.paddingOf(context).bottom` sumado al relleno inferior del contenido; la tapa sigue a sangre) y `:308-310` (paso 2: `ListView` con `padding: EdgeInsets.only(bottom: …)`). Sin cambios en `_continuar`, `_entrar` ni `PopScope` | `libreta_r2_test.dart` «E-8» con `FakeViewPadding(bottom: 48 dp)` a 360×800: paso 1, tras desplazar al final, `login-continuar` y el pie «Demo: …» con `bottom ≤ 752`; paso 2, `login-entrar` con `bottom ≤ 752` |
| **E-9** | CL-10 | `login_screen.dart:508-509` (contenedor `circular(24)`) y `:527` (segmento seleccionado `circular(22)`). Se mantienen 40×44, `Semantics(button, selected)`, `onTap` y colores | `libreta_r2_test.dart` «E-9»: radio del segmento ≥ alto/2 y del contenedor ≥ alto/2; `Semantics` «Venezolano» seleccionado; tocar «E» ⇒ «Extranjero» seleccionado y «Venezolano» no; tocar «V» lo devuelve |
| **E-10** | CL-11 | `home_screen.dart:491-518` (`_Vinculos`): `Row(icono, Expanded(texto), ConstrainedBox(maxWidth: 60 % de la fila, TextButton(FittedBox(scaleDown, «Gestionar vínculos»))))`. El botón toma su ancho natural, en una línea y a la derecha; con texto grande envuelve la cuenta de vínculos. *Desvío:* el cierre proponía `OverflowBar` si desbordaba a 1,3× (con Ahem desborda); lo probé y, al bajar el botón, `OverflowBar` alinea **también** la cuenta de vínculos a la derecha (mal en `inicio-texto130`), así que lo sustituí por el tope del 60 % | `libreta_r2_test.dart` «E-10» a 1,0× y 1,3× (360×800): «Gestionar vínculos» en 1 línea, borde derecho a 340 dp, sin excepción. `recorrido_test.dart:51` y `estados_ui_test.dart` verdes |
| **E-11** | CL-12 | `resultado_pago.dart:130-146`: `Row(Expanded(rótulo), estampa)` → `Wrap(spaceBetween, center, spacing 8, runSpacing 6)`: si no caben, la estampa baja y el rótulo nunca se parte. Mismo texto | `libreta_r2_test.dart` «E-11»: los 9 estados × 1,0× y 1,3× (18 casos): «Comprobante de pago TDC» en 1 línea, un solo `SelloEstampado`, sin excepción |
| **E-12** | CL-14 | Solo comentarios «tasa BCV del día» → «tasa BCV vigente»: `dinero_widgets.dart:42`, `:73`, `:162`; `cuenta_screen.dart:14`; `pagar_screen.dart:28`; `meta_detalle_screen.dart:175`, `:546`; `pago_tdc_flow_screen.dart:100`, `:524` | `grep -rn "del día" lib` (filtrando Ruta/meta/cuota del día): quedan solo `cofre_screen.dart:215` y `espejo_screen.dart:203`, que hablan de «la tasa del día **del aporte**» (correcto: es la del ledger, no la vigente) |

**Por qué E-3 y E-5 quedaron así (y no como se esbozó primero):** la primera versión ponía el rótulo de E-3 en una línea aparte bajo el
«≈ Bs» y el «≈ Bs … sellados» dentro del `Wrap` de la columna del nombre. Con la métrica de prueba (Ahem) eso añadía ≈ 110 dp a la meta del
día y empujaba «Espejo de Impacto» bajo la barra de navegación: `recorrido_test.dart:73` (que toca el título sin desplazarse) fallaba, y en
la captura real el texto sellado se partía en dos líneas junto a la estampa. Llevar el rótulo al final de la fila del «≈ Bs» y el sellado a
su propia línea a todo el ancho resuelve las dos cosas sin tocar la prueba. En la captura real el rótulo cabe en la misma fila a 1,0×; a
1,3× el `FittedBox` reduce las cifras en Bs a ≈ el tamaño de 1,0× (legible, `cofre-texto130.png`).

**Por qué la Ruta del Cofre va en dos líneas (E-4):** con el texto nuevo en una sola oración, el valor de la tasa se partía en «Bs/ USD» a
1,0× (primera captura de esta ronda). Con «a tasa BCV fijada…» (en vez de «a la tasa…», como el resto de la app) y el periodo en su propia
línea, la tasa queda entera a 1,0× y 1,3× (`05-cofre-claro.png`, `cofre-texto130.png`).

### 8.3 · Archivos de la ronda 2

**Código (`mobile/ahorra_mas_app/lib/`):** `core/theme/app_theme.dart`, `features/cofre/presentation/cofre_screen.dart`,
`features/cofre/presentation/widgets/cofre_widgets.dart`, `features/consolidacion/presentation/home_screen.dart`,
`features/auth/presentation/login_screen.dart`, `features/pagos/presentation/resultado_pago.dart`; solo comentarios (E-12):
`core/widgets/dinero_widgets.dart`, `features/consolidacion/presentation/cuenta_screen.dart`, `features/pagos/presentation/pagar_screen.dart`,
`features/cofre/presentation/meta_detalle_screen.dart`, `features/pagos/presentation/pago_tdc_flow_screen.dart`.

**Pruebas (`mobile/ahorra_mas_app/test/`):** `widget/libreta_r2_test.dart` (**nuevo**, 34 pruebas; carga las fuentes reales con
`cargarFuentesReales()` del arnés de capturas porque «una línea» y «sin desborde» dependen de la métrica real de Archivo, no de Ahem),
`widget/cofre_ui_test.dart` (aserción `:96` declarada + 2 pruebas nuevas + ampliación del caso de dos sellos), `widget/estados_ui_test.dart`
(2 pruebas nuevas, E-7), `widget/libreta_ui_test.dart` (solo la **variante de plataforma** de una prueba, §8.4).

**Docs:** `DESIGN.md` (Movimiento y token `cifra-condensada`), `README.md:103` (190 pruebas), esta sección,
`docs/auditorías/2026-11-27-ui-evidencias/libreta-r2/` (50 PNG + `verificacion.txt`). La carpeta `libreta/` (ronda 1) **no se tocó**.

### 8.4 · Aserciones existentes que cambian (y una prueba cuya plataforma cambia)

| Archivo:línea | Antes | Ahora | Por qué |
|---|---|---|---|
| `cofre_ui_test.dart:96-99` | `textContaining('a tasa BCV 498,73 Bs/USD (27 nov)')` ⇒ uno | `'fijada para la cuota (498,73 Bs/USD)'` ⇒ uno; `RegExp('cuota del 27 nov', caseSensitive: false)` ⇒ uno; `'Bs/USD (27 nov)'` ⇒ **ninguno** | E-4 (CL-04), la única autorizada por el cierre. Más estricta: exige el origen de la tasa, la fecha como periodo y prohíbe la forma anterior |
| `libreta_ui_test.dart:532-561` («movimiento reducido… "Pasar página" no desplaza») | sin variante (plataforma de prueba por defecto = Android) | `variant: TargetPlatformVariant.only(TargetPlatform.windows)`; **ninguna aserción cambia** | Con E-1, la ruta **anfitriona** del `MaterialApp` de la prueba usa en Android el builder del SDK (`FadeForwardsPageTransitionsBuilder`, que lleva `SlideTransition`), y la aserción `ancestor(SlideTransition) ⇒ nada` lo encontraba aunque `PasarPagina` no desplace. En Windows la ruta anfitriona vuelve a ser «Pasar página», que es lo que la prueba mide. Igual de estricta. **Se declara para que el Líder la acepte o la rechace** |

Ninguna otra aserción existente cambió. `recorrido_test.dart:73`, `estados_ui_test.dart:148`, `flujos_test.dart:100`, `libreta_ui_test.dart:243`
y `capturas_test.dart` siguen verdes sin tocarse.

### 8.5 · Evidencia (comandos y salidas reales; literal en `libreta-r2/verificacion.txt`)

Flutter 3.47.9 (stable), Windows 11, Git Bash.
```
$ cd mobile/ahorra_mas_app && flutter analyze
No issues found! (ran in 2.4s)
$ flutter test
00:07 +190 ~1: All tests passed!
$ flutter test test/widget/libreta_r2_test.dart
00:03 +34: All tests passed!
$ flutter test --tags capturas --run-skipped --update-goldens --dart-define=CAPTURAS_DIR=goldens-libreta-r2 test/capturas
00:08 +16: All tests passed!        (0 líneas «AVISO capturas»)
$ git diff --name-only b36bd99 -- lib/fake lib/app/router.dart lib/core/money 'lib/features/*/data' 'lib/features/*/domain' \
    pubspec.yaml pubspec.lock ../../backend ../../mocks ../../docs/contrato-api.md
(vacío)                              # UI-13; git status de esas rutas tampoco muestra archivos sin rastrear
$ grep -rn "Bs/USD (" lib
(vacío)                              # E-4
```
- **Conteo:** base `+152 ~1` → `+190 ~1` (+38): 34 en `libreta_r2_test.dart` (E-1: 3 · E-2: 2 · E-3/E-4: 2 · E-6: 4 · E-8: 2 · E-9: 1 ·
  E-10: 2 · E-11: 18), 2 en `estados_ui_test.dart` (E-7), 2 en `cofre_ui_test.dart` (E-4 lunes 24 nov y sin fecha; E-5 sin tasa).
  `~1` = capturas omitidas por etiqueta.
- **Las pruebas nuevas discriminan (mutaciones reales, revertidas después):** iOS con `PasarPagina` ⇒ falla «E-1 iOS»; `onTap: null` en la
  lámina del Espejo ⇒ falla «E-2 Cofre»; `onTap: null` en la Ruta de hoy ⇒ falla «E-2 Inicio»; sin relleno inferior en el ingreso ⇒ falla
  «E-8»; `Row(Expanded(rótulo), estampa)` en el talón ⇒ fallan 11 casos de «E-11». Cada archivo se restauró desde copia y la suite completa
  volvió a dar `+190 ~1`.

### 8.6 · Capturas (`docs/auditorías/2026-11-27-ui-evidencias/libreta-r2/`, 50 PNG, mismos nombres que `libreta/`)

Revisadas a ojo y corregidas antes de entregar:
- `05-cofre-claro.png`: «≈ Bs 24.936,61 sellados a tasa BCV 27 nov» bajo nombre y estampa; «≈ Bs … de ≈ Bs …» cerrado con «a tasa BCV
  27 nov» en la misma fila; Ruta «… fijada para la cuota (498,73 Bs/USD)» / «Cuota del 27 nov - 108 periodos restantes»; Espejo
  «≈ $4,99 a tasa BCV 27 nov» (`tasaFin` del demo = 27 nov). «Espejo de Impacto» sigue en el primer viewport.
- `cofre-texto130.png`: la estampa baja bajo el nombre (R0-5) y la tasa de la Ruta no se parte. (Primera pasada: «Bs/ USD» partido y
  rótulo desalineado → corregidos.)
- `03-inicio-claro.png` / `inicio-texto130.png`: «Gestionar vínculos» en una línea y a la derecha en ambos; a 1,3× envuelve la cuenta de
  vínculos. (Primera pasada con `OverflowBar`: la cuenta quedaba alineada a la derecha → sustituido.)
- `01-login-cedula-claro.png`: selector V/E en píldora; ejemplo «12.345.678» más legible. `02-login-pin-claro.png`: sin cambios visibles
  (el arnés no simula barra inferior).
- `resultado-texto130.png`, `18-resultado-pagado-*`, `11-…`, `12-…`: rótulo del talón en una línea; a 1,3× la estampa baja.
- `06-meta-detalle-claro.png`: «Cuota del 27 nov: $1,74 - Bs 867,79 a tasa BCV fijada para la cuota (498,73 Bs/USD)».
- `22-meta-pausada-sellada-texto130.png`: «≈ Bs 24.936,61 sellados» bajo la estampa (meta no destacada: el rótulo lo lleva «Mis metas»).
- E-1 no cambia ninguna captura (el arnés captura estados asentados).

### 8.7 · Riesgos conocidos y residuales

| ID | Severidad sugerida | Descripción |
|---|---|---|
| N-04 | INFO | Con E-1, el emulador Android de la demo usa la transición del sistema y no «Pasar página»; solo la web de escritorio la conserva. Es lo previsto en el cierre §6 («Aviso para el usuario por E-1») |
| N-05 | INFO | En la meta destacada «a tasa BCV 27 nov» aparece dos veces (sellado y fila Bs): lo exige el criterio de E-3 («todo «≈ Bs» con su tasa»). Si el Líder prefiere un único rótulo por meta, es un cambio de una línea |
| N-06 | INFO | `recorrido_test.dart:73` toca «Espejo de Impacto» sin desplazarse; con Ahem el título queda a 15 dp de la barra de navegación (centro en y = 713, barra desde 728). Una línea más en la meta del día lo rompería: conviene que una ronda futura haga `ensureVisible` en esa prueba |
| Heredados | — | R-01…R-04 del cierre, C2-06, C2-08, C2-09, N-01 («Cofre Pro…» a 1,3×, visible en `cofre-texto130.png`) y N-02: sin cambios |

**NO EJECUTADO:**
- Gesto de volver de iOS y atrás predictivo de Android 14+ **en dispositivo**: no hay equipo ni emulador en esta sesión. El gesto de iOS
  está cubierto por prueba de widget (variante iOS); el de Android solo por el tipo de builder (`PredictiveBackPageTransitionsBuilder`).
- `flutter run --dart-define=FAKE_API=true` en emulador: no hay emulador en esta sesión de agente.
- Backend, simuladores y `scripts/prueba_e2e.py`: fuera de alcance (UI-01, solo frontend).

### 8.8 · Cómo reproducir (ronda 2)
```bash
cd mobile/ahorra_mas_app
flutter analyze                                          # No issues found!
flutter test                                             # +190 ~1: All tests passed!
flutter test test/widget/libreta_r2_test.dart            # +34
flutter test --tags capturas --run-skipped --update-goldens --dart-define=CAPTURAS_DIR=goldens-libreta-r2 test/capturas
#   → test/capturas/goldens-libreta-r2/*.png (comparar con docs/auditorías/2026-11-27-ui-evidencias/libreta/ y libreta-r2/)
git diff --name-only b36bd99 -- lib/fake lib/app/router.dart lib/core/money 'lib/features/*/data' 'lib/features/*/domain' pubspec.yaml
grep -rn "Bs/USD (" lib                                  # vacío (E-4)
```

---

## 9 · Ronda 3 (mínima): UI-14 / H-09, H2-01, H-10 y H2-04

> **Auditor externo (Codex): no leas auditoria-claude.md antes de emitir tu veredicto.**

| Campo | Valor |
|---|---|
| Autor | Carpintero (subagente Claude) · 2026-11-27 |
| Alcance | UI-14 / H-09 Codex (ALTO), H2-01 Auditor-Claude (MEDIO), H-10 Codex (BAJO) y H2-04 Auditor-Claude (INFO, trivial: solo prueba). **H2-02 (BAJO) no se toca**: queda como residual (§9.6) |
| Reglas | UI-13 (solo presentación), UI-14 (vacíos como `b36bd99`), UI-10 (píldora). Sin cambios en FakeApi, DTOs, providers, rutas, `domain/`, `data/`, `core/money`, `pubspec.*`, backend, mocks ni contratos |
| Estado | `EN_DOBLE_AUDITORIA` (ronda 3). No me auto-apruebo |

### 9.1 · Contexto leído (Paso 0, ronda 3)
`CLAUDE.md` (§4, §7, §8), `AGENTS.md` (§2, §3), `DESIGN.md`; `2026-11-27-ui-decisiones.md` (UI-01…UI-14; UI-13 solo visual, UI-14 nuevo;
UI-15 apareció en disco durante la ronda y no cambia este alcance), `2026-11-27-ui-libreta-cierre.md` (CL-04/E-4, E-10, §6, §8), este archivo
(§8) y las secciones «Ronda 2» de `-auditoria-claude.md` (H2-01…H2-08) y `-auditoria-codex.md` (H-09…H-11, H-08). Código abierto antes de
tocarlo: `pagar_screen.dart`, `puntos_screen.dart`, `consentimientos_screen.dart`, `vincular_bancos.dart` (`iniciarVinculacion`),
`comunes.dart` (`EstadoVacio`), `meta_detalle_screen.dart` (`_Encabezado`, aportes), `cofre_screen.dart` (`_AsientosCofre`, `_AsientoAporte`),
`cofre_widgets.dart` (`RutaDelDiaCard`, `MetaCard` :170-360), `home_screen.dart` (`_Vinculos`), `libreta.dart` (`Asiento`), `cofre_models.dart`,
`router.dart`, `shell.dart` y los `*_providers.dart` (solo lectura); y `git show b36bd99:` de `pagar_screen`, `puntos_screen`,
`consentimientos_screen`, `home_screen` y `meta_detalle_screen`. Pruebas: `helpers.dart`, `libreta_r2_test.dart`, `libreta_ui_test.dart`,
`cofre_ui_test.dart`, `estados_ui_test.dart`, `capturas/arnes_capturas.dart`, `capturas/capturas_test.dart`. **No abierto:** `backend/` (otro
Carpintero trabaja ahí), `backend/data/`, `Documentos/`.

### 9.2 · Qué se hizo, por hallazgo

Rutas Dart relativas a `mobile/ahorra_mas_app/`.

| ID | Cambio (archivo:línea) | Prueba | Criterio |
|---|---|---|---|
| **UI-14 / H-09** (Codex, ALTO) | Se quitan `accion`/`alAccionar` de los 4 vacíos. Quedan solo icono, título y texto, con el estilo nuevo (`EstadoVacio` en lámina): `pagar_screen.dart:66-72` (sin «Gestionar vínculos»), `puntos_screen.dart:125-135` (sin «Ir a mi Cofre») y `:255-264` (sin «Ver recompensas»), `consentimientos_screen.dart:69-77` (sin «Vincular un banco»; el FAB «Vincular» de la base sigue). Se retira el `import go_router` de `puntos_screen.dart`, que solo usaba la acción quitada (la base tampoco lo tenía). `EstadoVacio` conserva sus parámetros opcionales porque es un componente genérico (su prueba de componente, `estados_ui_test.dart:100`, no cambia), pero **ninguna pantalla** los usa | `test/widget/libreta_r3_test.dart`, grupo «UI-14 · H-09» (3 pruebas, con los providers sobrescritos a listas vacías): dentro de cada `EstadoVacio`, `ButtonStyleButton` ⇒ nada e `InkWell` ⇒ nada; los textos de las 4 acciones ⇒ nada. Accesos de la base: en Inicio, «Gestionar vínculos» abre «Vínculos con bancos»; el FAB «Vincular» abre la hoja de bancos (`BottomSheet`); la pestaña «Recompensas» muestra la primera recompensa del fake y la pestaña «Cofre» de la barra sigue funcionando | Con listas vacías no hay acción nueva y el acceso original a la vinculación sigue (`b36bd99`). Mutación: devolver cada archivo a `HEAD` (`34a940c`) ⇒ falla exactamente su prueba |
| **H2-01** (Claude, MEDIO) | `meta_detalle_screen.dart:302-313`: «≈ Bs 56.057,49 a tasa BCV fijada para la cuota (498,73 Bs/USD)», sin la fecha del periodo entre paréntesis (mismo criterio que E-4). Se retira `fechaTasa = meta.cuotaHoy?.fecha` (antes `:285`) y se actualiza el comentario de `:292`. Entre el valor y «Bs/USD» va un espacio duro (` `): en la primera captura de esta ronda la línea se partía en «(498,73 / Bs/USD)», y ahora la tasa baja entera. Key nueva `meta-acumulado-bs` (solo para la prueba). La fecha del periodo sigue en la tarjeta de la Ruta («Cuota del 27 nov: …») | `libreta_r3_test.dart`, «H2-01»: `metaProvider` con `cuotaHoy.fecha` = lunes 24 nov y tasa 490,00 (vista del 27 nov). **Texto exacto** de `meta-acumulado-bs` = `'≈ ${Dinero.bs(usdABs(acumulado, 4900000))} a tasa BCV fijada para la cuota (490,00 Bs/USD)'`; `RegExp(r'Bs/USD \(\d')` ⇒ nada; «(24 nov)» ⇒ nada; «Cuota del 24 nov» ⇒ uno | Ningún texto del Detalle atribuye a la tasa la fecha del periodo (R-07, CL-04/E-4) |
| **H-10** (Codex, BAJO) | `cofre_screen.dart:214-300`: si `montoBsCts` es nulo, la cifra secundaria del asiento es **«Bs al aportar no disponible»** (`_AsientoAporte.bsNoDisponible`, `:281`). Ya no se calcula un «≈ Bs» a la tasa de la vista bajo la columna «Bs al aportar». Se retira el parámetro `tasa` de `_AsientosCofre` y `_AsientoAporte`, que solo servía para ese equivalente (`:96`, `:253`). Con `montoBsCts` presente no cambia nada | `libreta_r3_test.dart`, «H-10»: `aportesProvider` con un aporte de $10,00 con `montoBsCts: null` y uno de control con Bs 3.000,00 (distinto del equivalente vigente). Fila nula: «$10,00» y «Bs al aportar no disponible», sin ningún «≈» ni el equivalente vigente. Fila de control: «Bs 3.000,00», sin «no disponible» ni el equivalente vigente | Bajo «Bs al aportar» solo aparece el Bs histórico del ledger o el aviso explícito |
| **H2-04** (Claude, INFO) | Solo prueba: `libreta_r2_test.dart:395-399` (grupo E-10) añade que la caja del `FittedBox` de «Gestionar vínculos» mida lo mismo que el ancho natural del `RenderParagraph` (factor 1,0 ± 0,001) a 1,0× y 1,3×. No cambia ninguna aserción existente | Con la mutación M10 del Auditor (tope al 30 %), **falla** (factores 0,544 y 0,418). Sin mutación, verde | La prueba E-10 detecta el encogimiento |

### 9.3 · Archivos de la ronda 3

**Código (`lib/`):** `features/pagos/presentation/pagar_screen.dart`, `features/puntos/presentation/puntos_screen.dart`,
`features/consolidacion/presentation/consentimientos_screen.dart`, `features/cofre/presentation/meta_detalle_screen.dart` y
`features/cofre/presentation/cofre_screen.dart`.
**Pruebas (`test/`):** `widget/libreta_r3_test.dart` (**nuevo**, 5 pruebas), `widget/cofre_ui_test.dart` (2 aserciones declaradas, §9.4),
`widget/libreta_r2_test.dart` (H2-04, solo añade) y `capturas/capturas_test.dart` (una captura nueva bajo demanda de los vacíos y del asiento
sin Bs, con los providers sobrescritos solo en la prueba).
**Docs:** `README.md:103` (195 pruebas), esta sección y `docs/auditorías/2026-11-27-ui-evidencias/libreta-r3/` (19 PNG + `verificacion.txt`).
`libreta/` y `libreta-r2/` no se tocaron. La carpeta temporal `test/capturas/goldens-libreta-r3/` se borró tras copiar las capturas.

### 9.4 · Aserciones existentes que cambian

| Archivo:línea | Antes | Ahora | Por qué |
|---|---|---|---|
| `cofre_ui_test.dart:263-267` («Detalle de meta: el diálogo de aporte…») | `textContaining('(27 nov)')` ⇒ al menos uno («La tasa del encabezado lleva su fecha») | `'a tasa BCV fijada para la cuota'` ⇒ al menos uno; `'Cuota del 27 nov'` ⇒ uno; `RegExp(r'Bs/USD \(\d')` ⇒ **ninguno** | La aserción vieja **exigía el defecto H2-01** (la fecha del periodo tras la tasa). La nueva es más estricta: exige el origen de la tasa y la fecha como periodo, y prohíbe la forma anterior |
| `cofre_ui_test.dart:428-433` («meta con cuota: "≈ Bs" en el objetivo…») | `textContaining('(27 nov)')` ⇒ al menos uno | `meta-acumulado-bs` termina en `a tasa BCV fijada para la cuota (<Dinero.tasa con  >)`; `'Cuota del <fecha de la cuota>'` ⇒ uno; `RegExp(r'Bs/USD \(\d')` ⇒ ninguno | El mismo motivo que la fila anterior |

No cambió ninguna otra aserción existente. En `libreta_r2_test.dart`, E-10 solo **añade** una aserción (H2-04).

### 9.5 · Evidencia (comandos y salidas reales; literal en `libreta-r3/verificacion.txt`)

Flutter 3.47.9 (stable), Windows 11, Git Bash.
```
$ cd mobile/ahorra_mas_app && flutter analyze
No issues found! (ran in 2.4s)
$ flutter test
00:08 +195 ~1: All tests passed!            # base +190 ~1 → +5 (libreta_r3_test.dart)
$ flutter test test/widget/libreta_r3_test.dart
00:02 +5: All tests passed!
$ flutter test test/widget/libreta_r2_test.dart
00:03 +34: All tests passed!                # E-10 con la aserción de H2-04
$ flutter test test/widget/cofre_ui_test.dart
00:03 +18: All tests passed!
$ flutter test --tags capturas --run-skipped --update-goldens --dart-define=CAPTURAS_DIR=goldens-libreta-r3 test/capturas
00:09 +17: All tests passed!                # 0 líneas «AVISO capturas»; 55 PNG
cmp contra libreta-r2/: 48 idénticas byte a byte; distintas solo 06-meta-detalle-claro/oscuro; nuevas 24…28
$ git diff --name-only b36bd99 -- lib/fake lib/app/router.dart lib/core/money lib/core/di 'lib/features/*/data' \
    'lib/features/*/domain' 'lib/features/*/presentation/*_providers.dart' pubspec.yaml pubspec.lock \
    ../../docs/contrato-api.md ../../docs/contrato-simuladores.md ../../mocks
(vacío)                                      # UI-13
```
- **Primera ejecución completa (antes de ajustar §9.4):** `flutter test` dio 2 fallos. Eran justo las dos aserciones de `cofre_ui_test.dart`
  que exigían «(27 nov)» tras la tasa del Detalle. Se reescribieron más estrictas (§9.4) y la suite volvió a verde.
- **Las pruebas nuevas discriminan (mutaciones reales, revertidas desde copia):** se devolvió cada archivo de `lib/` a su versión de `HEAD`
  (`34a940c`), de uno en uno, y se ejecutó `flutter test test/widget/libreta_r3_test.dart`. `pagar_screen` ⇒ falla «Pagar sin tarjetas»;
  `consentimientos_screen` ⇒ falla «Vínculos vacío»; `puntos_screen` ⇒ falla «Puntos sin movimientos ni canjes»; `meta_detalle_screen` ⇒
  falla «H2-01»; `cofre_screen` ⇒ falla «H-10». En todos los casos el resultado fue `+4 -1`. Con el tope de «Gestionar vínculos» al 30 %,
  fallan los 2 casos de E-10 (factores 0,544 y 0,418). Tras restaurar, `git diff --quiet` de `home_screen.dart` no muestra cambios y la
  suite completa da `+195 ~1`.

### 9.6 · Capturas (`docs/auditorías/2026-11-27-ui-evidencias/libreta-r3/`, 19 PNG) y residuales

Se copiaron solo las afectadas y las 5 de la demo (claro y oscuro): `01-login-cedula`, `03-inicio`, `05-cofre`, `08-espejo` y
`18-resultado-pagado` (idénticas byte a byte a `libreta-r2/`), `06-meta-detalle` (cambia), `16-cofre-asientos` (idéntica, porque los datos demo
traen el Bs del ledger) y las nuevas en claro `24-vinculos-vacio`, `25-pagar-vacio`, `26-puntos-vacio`, `27-puntos-canjes-vacio` y
`28-asientos-sin-bs`. Las revisé a ojo:
- `06-meta-detalle-claro/oscuro`: «≈ Bs 56.057,49 a tasa BCV fijada para la cuota / (498,73 Bs/USD)». La tasa baja entera y sin fecha. Debajo
  se lee «Cuota del 27 nov: $1,74 - Bs 867,79 a tasa BCV fijada para la cuota (498,73 Bs/USD)», así que la misma tasa se rotula igual en las
  dos líneas.
- `24`, `25`, `26` y `27`: icono, título y texto en lámina, sin botón. En `24` el único acceso a vincular es el FAB «Vincular», como en la base.
- `28-asientos-sin-bs-claro`: «15 oct · Aporte manual · $10,00 / Bs al aportar no disponible» y la fila de control «01 oct · Cuota del día ·
  $10,00 / Bs 3.000,00». El aviso cabe en la columna y no se ve encogido.

| ID | Severidad sugerida | Descripción |
|---|---|---|
| **H2-02** | BAJO (residual, propuesto para R4 junto con C2-06) | **No se aplicó porque no es trivial.** Pasar el rótulo de la meta destacada a un `Wrap` (para que baje de línea en vez de encoger las cifras a 1,3×) obliga a cambiar la aserción «misma fila» de la prueba E-3 (`libreta_r2_test.dart`, ronda 2). Además, con la métrica Ahem de las pruebas añade una línea a la meta del día, que es justo lo que rompía `recorrido_test.dart:73` (N-06). Se ve en `05-cofre-claro.png`: «a tasa BCV 27 nov» queda bajo «15 mar 2027». Queda pendiente de decisión del Líder o del usuario |
| N-07 | INFO (preexistente) | En `26` y `27`, la pestaña «Recompensas» sale recortada con desvanecido a 360 dp. Es idéntico en `13-puntos-claro.png` de `libreta-r2/` (byte a byte), así que queda fuera de esta ronda |
| Heredados | — | R-01…R-04 del cierre, C2-06, C2-08, C2-09, N-01, N-02, N-04…N-06, H2-03, H2-05…H2-08, y H-08 y H-11 de Codex: sin cambios |

**NO EJECUTADO:**
- `flutter run --dart-define=FAKE_API=true` en emulador: no hay emulador en esta sesión de agente.
- Gestos de plataforma en dispositivo: no aplican a esta ronda.
- `backend mvnw test`, simuladores y `scripts/prueba_e2e.py`: fuera de alcance por UI-01, y otro Carpintero trabaja en `backend/` en paralelo.

### 9.7 · Cómo reproducir (ronda 3)
```bash
cd mobile/ahorra_mas_app
flutter analyze                                          # No issues found!
flutter test                                             # +195 ~1: All tests passed!
flutter test test/widget/libreta_r3_test.dart            # +5
flutter test --tags capturas --run-skipped --update-goldens --dart-define=CAPTURAS_DIR=goldens-libreta-r3 test/capturas
#   → test/capturas/goldens-libreta-r3/*.png (comparar con docs/auditorías/2026-11-27-ui-evidencias/libreta-r2/ y libreta-r3/)
git diff --name-only b36bd99 -- lib/fake lib/app/router.dart lib/core/money 'lib/features/*/data' 'lib/features/*/domain' pubspec.yaml
grep -rnE "Fechas\.libreta\((fechaTasa|r\.fecha|ruta\.fecha)" lib   # solo «Cuota del …», «Ruta de hoy - …» y el rótulo genérico de Equivalencia
```

---

## 10 · Ronda 4: E-13…E-22 del cierre (§9.6)

> **Auditor externo (Codex): no leas auditoria-claude.md antes de emitir tu veredicto.**

| Campo | Valor |
|---|---|
| Autor | Carpintero (subagente Claude) · 2026-11-28 |
| Alcance | Exactamente E-13…E-22 de `2026-11-27-ui-libreta-cierre.md` §9.6. Nada funcional nuevo |
| Reglas | UI-13 (solo presentación), UI-12 (solo la lectura de aportes y su «Reintentar»), UI-14 y UI-10. Sin cambios en FakeApi, DTOs, providers, rutas, `domain/`, `data/`, `core/money`, `core/di`, `pubspec.*`, backend, mocks ni contratos (§10.6) |
| Estado | `EN_DOBLE_AUDITORIA` (ronda 4). No me auto-apruebo |

### 10.1 · Contexto leído (Paso 0, ronda 4)
- **Reglas y diseño:** `CLAUDE.md` (§4, §7, §8), `AGENTS.md` (§0-§3) y `DESIGN.md` (Vacío `:334`, Movimiento `:342`).
- **Paquete:** `2026-11-27-ui-decisiones.md` (UI-01…UI-15) y `2026-11-27-ui-libreta-cierre.md` completo, incluidos §9.4, el inventario §9.5 de
  59 grupos y §9.6 E-13…E-22. También este archivo (§8, §9) y las secciones «Ronda 3» de `-auditoria-claude.md` (H3-01…H3-04) y de
  `-auditoria-codex.md` (H-12…H-16).
- **Código, en el árbol y con `git show b36bd99:`, antes de tocarlo:**
  - `cofre_widgets.dart` (`RachaResumen`, base `:251-292`) y `libreta.dart` (`Lamina`, `EncabezadoFolio`).
  - `cofre_screen.dart` (`_BloqueRacha`, `_AsientosCofre`, `_BloqueEspejo`, base `:202-232`) y `home_screen.dart` (`_RutaDeHoy`, base `:395-455`).
  - `login_screen.dart` (selector V/E, base `:545-585`; «Mis bancos») y `meta_detalle_screen.dart` (`_retirar`, `pedirMonto`, Ruta de la meta).
  - Widgets compartidos: `step_up.dart`, `dinero_widgets.dart` (`Equivalencia`) y `texto_enfasis.dart`.
  - Otras vistas: `grafico_posicion.dart` (`_FilaCuenta`), `pagar_screen.dart`, `cuenta_screen.dart`, `ajustes_screen.dart` (`_avanzarReloj`) y
    `puntos_screen.dart`.
  - Infraestructura: `app_theme.dart` (builders), `app/router.dart`, `app/shell.dart`, `core/di/providers.dart`, `consolidacion_providers.dart`,
    `cofre_providers.dart` y `fake_api.dart` (`tasaHoy`, `pago`, `avanzarReloj`).
- **Pruebas:** `helpers.dart`, `libreta_r2_test.dart`, `libreta_r3_test.dart`, `cofre_ui_test.dart` y `capturas_test.dart`.
- **SDK:** `semantics.dart` (`flagsCollection`, `Tristate`).
- **No abierto:** `backend/` (otro paquete trabaja ahí), `backend/data/` y `Documentos/`.

### 10.2 · Qué se hizo, por corrección

Rutas Dart relativas a `mobile/ahorra_mas_app/`.

| ID | Cambio (archivo:línea) | Prueba | Resultado frente al criterio |
|---|---|---|---|
| **E-13** (CL-27/H3-01, ALTO) | `cofre_widgets.dart:412-445`: la `Column` de `RachaResumen` (encabezado **y** línea de colchones) va dentro de un solo `Material(transparency) > InkWell(onTap)` (`:443`), como en `b36bd99:262-266`. El `EncabezadoFolio` ya no lleva `onTap`: solo `chevron: onTap != null`. `FranjaDias` sigue fuera del gesto (`cofre_screen.dart:208`, igual que en la base) | `libreta_r4_test.dart`, «E-13»: en el Cofre demo, tocar «N días de racha», el multiplicador y «N colchón libre» abre `RachaScreen` **una vez** (`skipOffstage: false`), y un «Atrás» vuelve. Tres toques sobre `FranjaDias` no navegan. Dentro de `RachaResumen` hay 1 `InkResponse` con `onTap` | Cumple. M-R4-1 (devolver `cofre_widgets.dart` a la ronda 3) ⇒ fallan E-13 y la sonda E-22 (b). `05-cofre-*` idénticas byte a byte a `libreta-r3/` |
| **E-14** (CL-28/H-12, ALTO) | `cofre_screen.dart:254-264`: se **quita** el `TextButton` «Ver los N asientos». Con más de 5 aportes queda un texto no interactivo en Tinta Gris, alineado a la derecha: «Los 5 más recientes de N asientos». «Reintentar» (`:237`, UI-12) se conserva. `ValueKey('asientos-cofre')` en la `Column` del bloque (`:270`), solo para la prueba | `libreta_r4_test.dart`, «E-14» (3 casos): con 6 aportes aparece «Los 5 más recientes de 6 asientos»; con 5, no. En los dos, `textContaining('Ver los')` no encuentra nada y el bloque no tiene `ButtonStyleButton` ni `InkResponse` con `onTap`. Con error, «Reintentar» vuelve a pedir el GET (contador +1) y es la única acción del bloque. En los tres casos, tocar la `MetaCard` destacada abre `MetaDetalleScreen` | Cumple. M-R4-2 (volver a añadir el botón) ⇒ fallan E-14 y el inventario: `cofre-demo` (la demo trae 14 aportes) y `cofre-seis-aportes`. Cambian `16-cofre-asientos-*` y `22-meta-pausada-sellada-texto130` (declaradas en §10.6) |
| **E-15** (CL-29/H-14, MEDIO) | `libreta.dart:221-292`: `EncabezadoFolio` gana el parámetro solo visual `chevron` (por defecto `false`). El chevron y el alto de 44 se pintan si `onTap != null \|\| chevron` (`:254`, `:282`); el `InkWell` interno solo existe con `onTap`. `cofre_screen.dart:343`: `const EncabezadoFolio('Espejo de Impacto', chevron: true)`, **sin** `onTap`. El toque lo recibe la `Lamina(onTap: abrir)` | `libreta_r4_test.dart`, «E-15»: (1) Un solo `InkResponse` con `onTap` en `_BloqueEspejo`, y el chevron sigue. (2) Con `ensureSemantics`, hay **un** nodo con `tap` que contiene el título, la cifra o la frase, y su rótulo empieza por «Espejo de Impacto». (3) Teclado: desde el foco del Espejo, Shift+Tab sale del bloque. Desde ese control anterior, **un** Tab entra al Espejo y el siguiente Tab sale. Enter abre `EspejoScreen` una vez. E-2 (`libreta_r2_test.dart`) y `recorrido_test.dart` siguen verdes | Cumple. M-R4-3 (`onTap: abrir` en el encabezado) ⇒ fallan E-15 y el inventario (`cofre-demo`, `cofre-seis-aportes`, `cofre-asientos-error`). `05-cofre-*` sin cambios |
| **E-16** (CL-30/H-15, MEDIO) | `meta_detalle_screen.dart:88-90`: `Equivalencia.bsDeUsd(monto, tasa?.valorBsX10000, fechaTasa: tasa?.fecha, rotular: true)`. La hoja del PIN y el mensaje dicen «Retirar $10,00 (≈ Bs 4.987,32 a tasa BCV 26 nov) de «…».». Sin tasa, el texto es el de la base. No cambian el monto ni la llamada | `libreta_r4_test.dart`, «E-16»: con `tasaHoyProvider` del 26 nov, la hoja muestra exactamente `Retirar $10,00 (≈ Bs … a tasa BCV 26 nov) de Viaje en marzo.` (`TextoEnfasis` muestra «…» en cursiva y sin comillas), y el mensaje final contiene el mismo rótulo. Con la tasa en error, la hoja dice exactamente `Retirar $10,00 de Viaje en marzo.` y no tiene ningún «≈». En los dos casos, el acumulado del FakeApi baja 1000 céntimos | Cumple. M-R4-9 (sin `rotular`) ⇒ falla |
| **E-17** (CL-31/H-13, MEDIO) | Solo una prueba nueva, `test/widget/lecturas_tasa_test.dart` (4 casos). Espía: una subclase de `FakeApi` que cuenta cada `tasaHoy()` (es el puerto `ConsolidacionRepository` en modo demo). Sin cambios en `lib/` | **(a)** Inicio no lee la tasa (usa la del consolidado), y abrir Pagar en frío la lee **1** vez, sin más lecturas al asentarse. **(b)** Arrastrar para refrescar (`fling`) en Pagar, Cuenta y Cofre suma **+1** cada vez. **(c)** Avanzar el reloj demo con el Cofre montado: el encabezado «Mis metas» pasa de «a tasa BCV 27 nov» a «a tasa BCV 28 nov», con **+1** lectura. La prueba encontró que esa lectura no ocurre en Ajustes sino al volver a ver el Cofre, porque Riverpod 3 pausa los oyentes de las ramas fuera de escena. La prueba lo fija así: 0 lecturas en Ajustes y +1 al volver. **(d)** Con `tasaHoy()` en error, Pagar, el comprobante y Cuenta no muestran «≈», y el Cofre tampoco en «Mis metas» ni en las `MetaCard`. Siguen todas las acciones de la base: pagar (`pagar-4` abre el flujo), historial (abre el comprobante), renombrar (abre el diálogo) y apartar («¡Apartaste…») | Cumple. Solo se lee `GET /tasas/hoy` (existente), sin endpoints nuevos. M-R4-11 (el refresco de Pagar sin `invalidate(tasaHoyProvider)`) ⇒ falla (b). La **M-a** sigue PENDIENTE DE USUARIO (cierre §9.7) |
| **E-18** (CL-32/H-16 + CL-24/H-11) | `DESIGN.md:334`: «**Vacío:** icono en un cuadro de Hoja Honda, título y texto con voz de marca. Solo lleva una acción si la pantalla ya la tenía en ese estado; los vacíos de Pagar, Puntos (movimientos y canjes) y Vínculos son informativos (UI-14).» `DESIGN.md:342`: «Pasar página solo en web/escritorio con anfitrión Windows o Linux; en la web sobre macOS, iOS o Android, y en las apps de iOS, macOS y Android, se usa la transición del sistema…». Coincide con `app_theme.dart:462-476` | `grep -n "una acción útil" DESIGN.md` ⇒ sin coincidencias | Cumple |
| **E-19** (CL-36, BAJO) | `home_screen.dart:391-409`: dentro del `InkWell` de la Ruta cumplida va un `ConstrainedBox(minHeight: 48)` con la fila centrada. Mismo destino y mismo texto | `libreta_r4_test.dart`, «E-19», con la métrica real de Archivo (`cargarFuentesReales()`): el `InkWell` mide ≥ 48 de alto. Tocar el texto y hacer `tapAt` a 4 dp del borde superior abren `MetaDetalleScreen` | Cumple. **Nota:** la primera corrida de M-R4-7 (sin el alto mínimo) **pasó**, porque con la fuente Ahem de las pruebas la fila ya medía 48. Por eso la prueba carga las fuentes reales, como `libreta_r2_test.dart`. Con ellas, M-R4-7 ⇒ falla (`mutaciones.txt` guarda las dos corridas) |
| **E-20** (CL-37, BAJO) | `login_screen.dart:505-528`: contenedor con `padding: 3` y `circular(26)`; segmento con `height: 46` y `circular(23)`. Se mantienen 40 de ancho, `Semantics`, `onTap` y colores | `libreta_r2_test.dart`, prueba E-9 (solo **añade** aserciones): cada segmento V y E mide ≥ 40×46 y su radio es ≥ alto/2. El cambio V↔E funciona igual | Cumple. M-R4-8 (alto 44) ⇒ falla. Cambian `01-login-cedula-*` (declaradas en §10.6) |
| **E-21** (CL-34/H3-03, INFO) | Solo prueba (`cofre_ui_test.dart`). (i) Los nombres de `:81` y `:255` ya no dicen «con su fecha» ni «del día». (ii) En la prueba del Detalle, la fecha esperada de «Cuota del …» sale de `meta.cuotaHoy!.fecha` y no de `tasa.fecha`. (iii) El escenario pasa a ser **divergente**: `_FakeTasaDeAyer` publica la tasa vigente con fecha del día anterior (26 nov) y la cuota es del 27 nov. La prueba exige que las dos fechas difieran, que aparezca «Cuota del 27 nov» y que **no** aparezca «Cuota del 26 nov». La aserción del diálogo de aporte (`a tasa BCV <fecha de la tasa>`) no cambia, y ahora comprueba la fecha real de la tasa | La suite sigue verde | Cumple. M-R4-10 (la tarjeta de la Ruta del Detalle con la fecha de la tasa vigente) ⇒ falla. M-R4-12 (volver a la aserción vieja `Cuota del ${tasa.fecha}` en el escenario divergente) ⇒ falla: la aserción vieja solo pasaba porque las dos fechas coincidían |
| **E-22** (CL-33/H3-02 y la regresión de CL-27…CL-37) | Tres archivos de prueba nuevos: `test/widget/recolector_semantico.dart` (el recolector), `test/widget/inventario_interacciones_test.dart` (9 pruebas) y `test/widget/inventario_base.dart` (la línea base generada en `b36bd99` y los ajustes declarados). Detalle en §10.4 | (a) Inventario semántico de **29 estados** contra `b36bd99`. (b) Sonda de áreas sobre el Espejo, la Racha (y la franja, que no navega), la `MetaCard` destacada y las de «Mis metas», la Ruta pendiente y la cumplida, las 5 filas de cuenta y «Mis bancos» | Cumple. Las 5 mutaciones exigidas la rompen (§10.5). La sonda (b) **también pasa en `b36bd99`**, así que lo que exige es comportamiento de la base |

### 10.3 · Archivos de la ronda 4

**Código (`lib/`):**
- `core/widgets/libreta.dart` (E-15)
- `features/cofre/presentation/widgets/cofre_widgets.dart` (E-13)
- `features/cofre/presentation/cofre_screen.dart` (E-14, E-15)
- `features/cofre/presentation/meta_detalle_screen.dart` (E-16)
- `features/consolidacion/presentation/home_screen.dart` (E-19)
- `features/auth/presentation/login_screen.dart` (E-20)

**Pruebas (`test/widget/`):**
- Nuevas: `libreta_r4_test.dart` (8 pruebas), `lecturas_tasa_test.dart` (4), `inventario_interacciones_test.dart` (9), `inventario_base.dart` (datos) y
  `recolector_semantico.dart` (código compartido por las dos anteriores).
- Modificadas: `libreta_r2_test.dart` (E-20, solo añade aserciones) y `cofre_ui_test.dart` (E-21, §10.7).

**Docs:**
- `DESIGN.md:334` y `:342` (E-18), `README.md:103` (216 pruebas) y esta sección.
- `docs/auditorías/2026-11-27-ui-evidencias/libreta-r4/`: 23 PNG, `verificacion.txt`, `mutaciones.txt` y las salidas del inventario
  (`inventario-b36bd99.txt`, `inventario-actual.txt`, sus `.detalle.txt` e `inventario-diff.txt`).
- La carpeta temporal `test/capturas/goldens-libreta-r4/` se borró tras copiar las capturas.

### 10.4 · E-22: inventario de interacciones frente a `b36bd99`

**Recolector** (`recolector_semantico.dart`). Con `ensureSemantics()` recorre el árbol semántico de la vista y salta los nodos fusionados en su
padre, invisibles u ocultos. Anota cada nodo que tiene `tap`, `longPress`, `increase` o `decrease`, o que es enfocable
(`flagsCollection.isFocused != Tristate.none`), como `«rótulo»|acciones`.

El rótulo es la primera línea **con alguna letra** del label (o, si falta, del tooltip, la pista, el valor o el primer descendiente que lo tenga),
con los dígitos cambiados por `#`. Así, los montos y las fechas no cuentan como diferencia, y la columna de número «01» de las filas de cuenta nuevas
no tapa el nombre. La primera versión usaba la «primera línea» a secas y convertía las 5 cuentas en «##». La cambié antes de generar la línea base
definitiva, y la regla es la misma en las dos versiones.

**Estados (29), en una vista de 360×6000 lógicos**, para que todo el contenido esté construido y no dependa del alto de cada diseño:
- **Ingreso:** `ingreso-cedula`, `ingreso-pin`.
- **Inicio:** `inicio-ruta-pendiente`, `inicio-ruta-cumplida`.
- **Cofre:** `cofre-demo`, `cofre-seis-aportes`, `cofre-asientos-error`, `espejo`, `racha`, `meta-detalle`.
- **Pagos:** `pagar`, `tdc-paso-tarjeta`, `tdc-paso-monto`, `tdc-paso-monto-cotizado`, `tdc-paso-beneficiario`, `tdc-paso-confirmar`,
  `comprobante-capturado`, `comprobante-rechazado`, `comprobante-en_verificacion`.
- **Puntos:** `puntos-movimientos`, `puntos-recompensas`, `puntos-canjes`.
- **Resto:** `vinculos`, `mas`, `ajustes`.
- **Los 4 vacíos de UI-14, a pantalla completa:** `vacio-pagar`, `vacio-puntos-movimientos`, `vacio-puntos-canjes`, `vacio-vinculos`.

La navegación usa el `routerProvider` (`go`), que no cambió desde `b36bd99`. Los estados especiales se fabrican sobrescribiendo providers solo
en la prueba: rutas cumplidas, 6 aportes, aportes en error, listas vacías y `pagoProvider` para los 3 comprobantes.

**Cómo se generó la línea base:**
1. Se extrajo `git archive b36bd99 mobile/ahorra_mas_app` en el scratchpad (`…\scratchpad\carpintero-r4\base\`, fuera de `C:\dev`) y se ejecutó
   `flutter pub get --offline`.
2. Se copiaron allí los 3 archivos de prueba y se ejecutó
   `flutter test test/widget/inventario_interacciones_test.dart --dart-define=INVENTARIO_SALIDA=<ruta>/base.txt` ⇒ `+9: All tests passed!`
   (incluida la sonda (b)).
3. Un script convirtió la salida en `inventario_base.dart`, con la cabecera escrita a mano delante. Regenerarla después dio un archivo idéntico
   byte a byte (`cmp`).
4. El mismo comando en el árbol actual produce `inventario-actual.txt`.

En modo generación (`INVENTARIO_SALIDA`), la parte (a) solo escribe. Sin ese modo, compara como multiconjunto y falla ante cualquier entrada de
más o de menos.

**Diferencias de `b36bd99` a hoy (`inventario-diff.txt`).** Todas están explicadas y no hay ninguna otra:

| Estado | b36bd99 | Hoy | Ajuste | Por qué |
|---|---|---|---|---|
| `cofre-asientos-error` | — | `Reintentar\|tap+focus` | Lista blanca (UI-12, M-b) | Es el reintento de la lectura autorizada `GET /metas/{id}/aportes` (cierre §9.4 c) |
| `ingreso-pin` | `\|tap+focus` | `Borrar\|tap+focus` | REN-1 | I-15: la tecla de borrar ganó su rótulo. Misma tecla y mismo manejador |
| `inicio-ruta-pendiente` | `Posición global\|tap+focus` | `Ruta de hoy - ## nov\|tap+focus` | REN-2 | En la base, el nodo de la lámina tocable absorbía todos los textos de la página. Su rótulo completo es «Posición global / … / Ruta de hoy - ## nov / Viaje en marzo, hoy toca / …» (`inventario-b36bd99.detalle.txt`). Es la misma lámina con el mismo destino (I-48) |
| `inicio-ruta-cumplida` | `Posición global\|tap+focus` | `¡Cumpliste tu Ruta de hoy!\|tap+focus` | REN-2 | El mismo caso: en la base, el rótulo contiene «¡Cumpliste tu Ruta de hoy!» más abajo (I-49) |
| `meta-detalle` | `Cuenta de origen del apartado\|tap+focus` | `Pendiente\|tap+focus` | REN-3 | Es el mismo selector de cuenta (I-39). Hoy su nodo absorbe primero los textos de la tarjeta de la Ruta, y su rótulo completo sigue terminando en «Cuenta de origen del apartado / Sin especificar» (`inventario-actual.detalle.txt`) |
| `tdc-paso-monto`, `tdc-paso-monto-cotizado` | `Mínimo Bs ##.###,##`, `Total Bs ##.###,##` | Lo mismo con `(≈ $##,##)` | REN-4 | Los atajos «Mínimo» y «Total» llevan su USD (UI-03, R0 del paquete `ui`, que UI-05 conserva). Son los mismos chips |

Cada renombre se aplica **una sola vez** por estado. Si la entrada no existe en la base, la prueba lanza un error. Ningún renombre cambia la
acción (`tap+focus` en los dos lados). **No se perdió ni se añadió ninguna acción** fuera de la lista blanca.

**(b) Sonda de áreas.** En cada bloque tocable de la base, la sonda recorre todos los textos e iconos (`RichText`) visibles del bloque, salvo los que
están dentro de un botón anidado. Toca el centro de cada uno y exige **una** instancia del destino (con `skipOffstage: false`, dos rutas iguales
apiladas fallan). Luego vuelve atrás y exige que no quede ninguna. Bloques y destinos:
- Espejo → `EspejoScreen`.
- Racha → `RachaScreen`; la franja de días (3 puntos) → ningún destino.
- Las 2 `MetaCard` → `MetaDetalleScreen`.
- Ruta de hoy pendiente y cumplida → `MetaDetalleScreen` (con `go`).
- Las 5 filas de cuenta → `CuentaScreen`.
- Cabecera de «Mis bancos» → alterna el despliegue en cada toque.

### 10.5 · Mutaciones (literal en `libreta-r4/mutaciones.txt`)

`mutar.py` (en el scratchpad) aplica cada mutación, ejecuta las pruebas indicadas, restaura el archivo desde una copia y compara la restauración
byte a byte (`filecmp`). **Las 12 se restauraron con resultado `True`**, y al terminar `flutter test` dio `+216 ~1`. No se usa `git diff --quiet`
porque los archivos ya tenían cambios sin commit de las rondas 1 a 3.

| ID | Corrección | Mutación | Pruebas | Resultado |
|---|---|---|---|---|
| M-R4-1 | E-13 | `cofre_widgets.dart` como en la ronda 3 (`HEAD`) | r4 + inventario | `+15 -2`: E-13 y la sonda «Cofre» |
| M-R4-2 | E-14 / E-22 | Volver a añadir «Ver los N asientos» | r4 + inventario | `+14 -3`: E-14 (6 aportes), inventario «recorrido» (`cofre-demo`) y «6 aportes» |
| M-R4-3 | E-15 / E-22 | `onTap: abrir` en el `EncabezadoFolio` del Espejo | r4 + inventario | `+14 -3`: E-15, inventario «recorrido» y «6 aportes / error» |
| M-R4-4 | E-22 | `GestureDetector(onTap)` «Explorar» junto al vacío de canjes (M13 de Auditor-Claude) | inventario | `+8 -1`: «los 4 vacíos» |
| M-R4-5 | E-22 | Línea de colchones fuera del `InkWell` (gesto solo en el encabezado) | inventario | `+8 -1`: sonda «Cofre» |
| M-R4-6 | E-22 | Sin `onTap` en `_FilaCuenta` | inventario | `+6 -3`: «recorrido», «Ruta cumplida» y sonda «Inicio pendiente» |
| M-R4-7 | E-19 | `minHeight: 0` | r4 | Primera corrida (Ahem): `+8`, **pasó**. Con fuentes reales: `+7 -1` |
| M-R4-8 | E-20 | Segmento de 44 | r2 | `+33 -1`: E-9 |
| M-R4-9 | E-16 | `bsDeUsd` sin rótulo | r4 | `+7 -1`: E-16 con tasa |
| M-R4-10 | E-21 | La Ruta del Detalle con la fecha de la tasa vigente | `cofre_ui_test` | `+17 -1`: «Detalle de meta…» |
| M-R4-11 | E-17 | El refresco de Pagar sin `invalidate(tasaHoyProvider)` | `lecturas_tasa_test` | `+3 -1`: (b) |
| M-R4-12 | E-21 | La aserción vieja (`Cuota del ${tasa.fecha}`) en el escenario divergente | `cofre_ui_test` | `+17 -1` |

### 10.6 · Evidencia (comandos y salidas reales; literal en `libreta-r4/verificacion.txt`)

Flutter 3.47.9 (stable), Windows 11, Git Bash.
```
$ cd mobile/ahorra_mas_app && flutter analyze
No issues found! (ran in 2.3s)
$ flutter test
00:10 +216 ~1: All tests passed!            # base +195 ~1 → +21 (r4 8, lecturas 4, inventario 9)
$ flutter test test/widget/libreta_r4_test.dart               → 00:03 +8: All tests passed!
$ flutter test test/widget/lecturas_tasa_test.dart            → 00:02 +4: All tests passed!
$ flutter test test/widget/inventario_interacciones_test.dart → 00:05 +9: All tests passed!
$ flutter test test/widget/libreta_r2_test.dart               → 00:03 +34: All tests passed!
$ flutter test test/widget/cofre_ui_test.dart                 → 00:03 +18: All tests passed!
$ flutter test test/widget/libreta_r3_test.dart               → 00:02 +5: All tests passed!
# en la copia b36bd99 (scratchpad), modo generación:
$ flutter test test/widget/inventario_interacciones_test.dart --dart-define=INVENTARIO_SALIDA=…/base.txt → 00:05 +9: All tests passed!
$ flutter test --tags capturas --run-skipped --update-goldens --dart-define=CAPTURAS_DIR=goldens-libreta-r4 test/capturas
00:07 +17: All tests passed!                # 0 líneas «AVISO»; 55 PNG
$ git diff --name-only b36bd99 -- lib/fake lib/app/router.dart lib/core/money lib/core/di lib/core/util 'lib/features/*/data' \
    'lib/features/*/domain' 'lib/features/*/presentation/*_providers.dart' pubspec.yaml pubspec.lock \
    ../../docs/contrato-api.md ../../docs/contrato-simuladores.md ../../mocks
(vacío)                                      # UI-13
```

**Capturas (`libreta-r4/`, 23 PNG), comparadas con `cmp` y revisadas a ojo.** Frente a `libreta-r3/` (19 PNG), 15 son idénticas byte a byte:
`03-inicio`, `05-cofre` (E-13 y E-15 no cambian nada visible), `06`, `08`, `18` y `24`…`28`. Las que cambian son estas:
- `01-login-cedula-claro/oscuro` (E-20): el selector V/E es un poco más alto (46 dp) y sigue siendo una píldora. Sin recortes.
- `16-cofre-asientos-claro/oscuro` (E-14): bajo los 5 asientos se lee «Los 5 más recientes de 14 asientos» en Tinta Gris, alineado a la derecha y
  sin aspecto de botón.

Frente a `libreta-r2/` (el resto de las 55), 32 son idénticas. Las que cambian son estas:
- `22-meta-pausada-sellada-texto130` (E-14): el botón «Ver los 6 asientos» pasa a ser el texto «Los 5 más recientes de 6 asientos», y el
  desplazamiento varía unos px.
- `09-pagar-claro/oscuro` y `pagar-1280`: el cambio **no** viene de la ronda 4. La «Fecha límite» dice «06/12/2026 - 8 días» y en `libreta-r2/`
  decía «9 días», porque esa cuenta usa el reloj real (hoy es 28 nov) y no el `ahora` del FakeApi. Es preexistente: `pagar_screen.dart` no se tocó
  en esta ronda.

### 10.7 · Aserciones existentes que cambian

| Archivo | Antes | Ahora | Por qué |
|---|---|---|---|
| `cofre_ui_test.dart` (prueba del Detalle, antes `:255-267`) | `FakeApi` normal; `'Cuota del ${_libreta(tasa.fecha!)}'` ⇒ uno | `_FakeTasaDeAyer` (tasa del 26 nov, cuota del 27 nov). Se exige `meta.cuotaHoy!.fecha != tasa.fecha`, `'Cuota del ${_libreta(meta.cuotaHoy!.fecha!)}'` ⇒ uno y `'Cuota del ${_libreta(tasa.fecha!)}'` ⇒ **ninguno** | E-21 (H3-03). Es más estricta: separa los dos conceptos en un escenario donde las fechas divergen (M-R4-10 y M-R4-12) |
| `cofre_ui_test.dart:81`, `:255` (solo nombres) | «…rotula la tasa con su fecha…», «…con la tasa del día» | «…tasa fijada para la cuota y la fecha del periodo…», «…tasa fijada para la cuota y fecha del periodo; el diálogo de aporte rotula la tasa vigente con su fecha» | E-21 |
| `libreta_r2_test.dart` (E-9) | — | Solo **añade**: cada segmento V/E mide ≥ 40×46 y su radio es ≥ alto/2 | E-20 |

### 10.8 · Riesgos conocidos, residuales y NO EJECUTADO

- **Alcance del inventario.** Cubre los 29 estados listados, en tema claro y a 1,0×. La parte (a) no vigila una interacción que solo exista en otro
  estado, como un diálogo abierto, un paso del flujo posterior al pago o el asistente de IA. Esos grupos (I-16, I-36, I-45 renombrar, I-57) ya se
  revisaron línea a línea en el §9.5 del cierre y no cambiaron en esta ronda.
- **Rótulos absorbidos.** Cuando un nodo tocable absorbe los textos de sus hermanos (la lámina de la Ruta en la base, el selector del Detalle
  hoy), su primera línea no nombra al control. De ahí salen REN-2 y REN-3. Para auditarlo sin rehacer el barrido, los `.detalle.txt` traen el
  rótulo completo de cada nodo.
- **E-17 (c):** la lectura que provoca el reloj demo ocurre al volver a ver el Cofre, no en Ajustes, porque Riverpod 3 pausa los oyentes fuera de
  escena. Es el comportamiento real y la prueba lo fija. El número de lecturas no cambia (+1).
- **Capturas con reloj real:** los «N días» hasta la fecha límite en Pagar dependen del día en que se ejecutan (preexistente, ver §10.6).
- **Residuales del cierre §6 y §9.7** (R-01…R-06, M-a, M-b y heredados): **sin cambios**, PENDIENTE DE USUARIO.

**NO EJECUTADO:**
- Teclado físico y lector de pantalla reales (TalkBack o VoiceOver). E-15 se verificó con eventos de teclado simulados y con el árbol semántico del
  motor de pruebas, porque no hay dispositivo en esta sesión.
- `flutter run` en emulador o dispositivo: no hay emulador en esta sesión de agente.
- `backend mvnw test`, simuladores y `scripts/prueba_e2e.py`: quedan fuera de alcance por UI-01, y otro paquete trabaja en `backend/`.

### 10.9 · Cómo reproducir (ronda 4)
```bash
cd mobile/ahorra_mas_app
flutter analyze && flutter test                                   # +216 ~1
flutter test test/widget/inventario_interacciones_test.dart       # compara con b36bd99 (inventario_base.dart)
# Regenerar la línea base (fuera de C:\dev):
#   git -C C:/dev/Fintech archive b36bd99 mobile/ahorra_mas_app | tar -x -C <scratch>
#   cd <scratch>/mobile/ahorra_mas_app && flutter pub get --offline
#   copiar test/widget/{inventario_interacciones_test,recolector_semantico,inventario_base}.dart
#   flutter test test/widget/inventario_interacciones_test.dart --dart-define=INVENTARIO_SALIDA=<scratch>/base.txt
#   (genera base.txt, base.txt.detalle.txt y base.txt.json; comparar con libreta-r4/inventario-b36bd99.txt)
flutter test --tags capturas --run-skipped --update-goldens --dart-define=CAPTURAS_DIR=goldens-libreta-r4 test/capturas
```

## 11 · Ronda 5 (mínima): H-18 / H4-01, H-17 / H4-02 y H-19

> **Auditor externo (Codex): no leas auditoria-claude.md antes de emitir tu veredicto.**

| Campo | Valor |
|---|---|
| Autor | Carpintero (subagente Claude) · 2026-11-28 |
| Alcance | Solo lo que lista M-UI-01, tomado de los dos informes de la ronda 4: H-18 (Codex) = H4-01 (Auditor-Claude), H-17 (Codex) = H4-02 (Auditor-Claude) y H-19 (Codex). Nada funcional nuevo |
| Reglas | UI-13 (solo presentación y semántica), UI-02 (accesibilidad R4 diferida, aquí solo lo pedido). Sin cambios en FakeApi, DTOs, providers, rutas, `domain/`, `data/`, `core/money`, `core/di`, `pubspec.*`, backend, mocks ni contratos |
| Estado | `EN_DOBLE_AUDITORIA` (ronda 5). No me auto-apruebo |

### 11.1 · Contexto leído (Paso 0, ronda 5)
- `CLAUDE.md` (§4, §7 Flutter, §8), `DESIGN.md` (`:342`, Movimiento).
- `2026-11-27-ui-decisiones.md` (UI-01…UI-15, **UI-13** y **M-UI-01**), §10 de este archivo y las secciones «Ronda 4» de
  `-auditoria-claude.md` (H4-01…H4-05, MA-1…MA-6) y de `-auditoria-codex.md` (H-17, H-18, H-19).
- Código, en el árbol y con `git show b36bd99:`: `meta_detalle_screen.dart` (`:200-232`, `_SelectorCuenta` `:330-360`; base `:185-215`),
  `teclado_pin.dart` (base `:35-100`), `libreta.dart` (`Lamina`), `home_screen.dart` (`_RutaDeHoy`, base `:395-412`),
  `grafico_posicion.dart` (`_FilaCuenta`, base `:480`), `cofre_widgets.dart` (`MetaCard`), `cofre_screen.dart`, `puntos_screen.dart`
  (vacíos), `tarjeta_visual.dart`, `app/router.dart`, `app_theme.dart:462-476` y `fake_api.dart` (ids de cuentas y metas).
- Pruebas: `recolector_semantico.dart`, `inventario_interacciones_test.dart`, `inventario_base.dart`, `libreta_r4_test.dart`,
  `libreta_r2_test.dart:134-145` (E-1).
- SDK: `widget_inspector.dart` (`InspectorSerializationDelegate`, ubicación de creación), `gesture_detector.dart`, `ink_well.dart`,
  `basic.dart` (`Listener`, `ExcludeSemantics`) y `dart:ui` `SemanticsFlags`/`SemanticsRole`.
- **No abierto:** `backend/` (otro Carpintero), `backend/data/`, `Documentos/`.

### 11.2 · Qué se hizo, por hallazgo

Rutas Dart relativas a `mobile/ahorra_mas_app/`.

| ID | Cambio (archivo:línea) | Prueba | Resultado frente al criterio |
|---|---|---|---|
| **H-18 / H4-01** (MEDIO / BAJO) | `meta_detalle_screen.dart:219-228`: `_SelectorCuenta` va dentro de `Semantics(container: true, child: …)`. El selector vuelve a ser su propio nodo y la Ruta del día queda en otro. Mismo `DropdownButtonFormField`, mismo `alCambiar`, misma área física | Nueva `test/widget/libreta_r5_test.dart` (2 pruebas): (1) con `ensureSemantics`, hay **un** nodo con `tap` que contiene «Cuenta de origen del apartado»; su nombre **empieza** por ese rótulo, contiene «Sin especificar» y no contiene «Hoy toca», «Cuota del», «Pendiente» ni «periodos restantes»; su alto no pasa del desplegable (antes 428 dp, sonda #11 de H4-01); el texto de la Ruta está en otro nodo. (2) Tocar con el dedo «Hoy toca apartar» no abre el selector; la acción `tap` del nodo (doble toque del lector) sí abre su menú | Cumple. En el inventario, `meta-detalle` coincide con `b36bd99` **sin renombre**: REN-3 se retiró de `inventario_base.dart`. M-R5-1 (quitar el `Semantics`) ⇒ fallan las dos pruebas: la de r5 (`Actual: 'Pendiente\n'`) y el inventario (`Pendiente\|tap+focus\|button` en lugar de `Cuenta de origen del apartado\|tap+focus\|button`) |
| **H-17 (a) / H4-02.2** gestos sin semántica | `recolector_semantico.dart:147-300`: `recolectarGestos` recorre el árbol de **widgets** y anota cada `GestureDetector`, `InkWell`/`InkResponse`, `RawGestureDetector` o `Listener` **escrito en `lib/`** (ubicación de creación de `flutter test`, `creadoEnLaApp` `:164`), montado y con algún callback no nulo, que el árbol semántico no ve (`motivoOculto` `:259`): `Listener`, `excludeFromSemantics: true`, ancestro `ExcludeSemantics`/`Semantics(excludeSemantics)`, o solo callbacks sin acción semántica (`onTapDown`, `onDoubleTap`, `onPan…`). Además, `recolectarTodosLosGestos` cuenta **todos** los gestos activos de `lib/` por `Tipo[callbacks]` | `inventario_interacciones_test.dart:163-190`: en cada uno de los 31 estados, la lista de gestos ocultos debe ser igual a `gestosBase` y la cuenta de todos los gestos de `lib/` igual a `cuentaGestosBase`, ambas generadas en `b36bd99` | Cumple. En `b36bd99` hay **un** gesto oculto, y sigue igual hoy: el giro de `TarjetaVisual` (`tarjeta_visual.dart:51-57`, `GestureDetector(onTap)` dentro de `Semantics(excludeSemantics: true)`; preexistente, ver §11.7). La cuenta total coincide en los 31 estados (265 = 265); solo cambia el archivo creador, porque el rediseño movió los `InkWell` a `libreta.dart`, y por eso el archivo no se compara. M-R5-2 (MA-6 en un vacío de UI-14), M-R5-3 (MA-6 literal), M-R5-4 (`Listener`) y M-R5-5 (`onDoubleTap`) ⇒ fallan |
| **H-17 (b)** roles | `recolector_semantico.dart:55-82`: cada entrada pasa a `rótulo\|acciones\|roles`. Roles de control: `button`, `link`, `textField`, `slider`, `keyboardKey`, `checkbox`, `toggle`, `radio`, más el `SemanticsRole` (`role:tab`…) y `inhabilitado`. Entran también los nodos con rol de control y sin acción (un botón inhabilitado). Un contenedor con solo `SemanticsRole` (formulario, panel) no entra. Estados nuevos: `teclado-pin-habilitado` y `teclado-pin-ocupado` (el `TecladoPin` montado solo, con el mismo constructor en las dos versiones) | Inventario con línea base regenerada en `b36bd99` (formato nuevo). Los cambios de rol se declaran en `cambiosDeRol` (pares base → hoy, una vez cada uno) y, si no hay entrada en la base, en `listaBlanca` | Cumple. **Decisión ROL-1 (teclas del PIN):** se **conserva** `button: true` de `teclado_pin.dart:113-120`, porque es una mejora de accesibilidad (el lector dice «1, botón») y el toque es el mismo `InkWell(onTap: habilitado ? … : null)` de la base. Se añade `enabled: onTap != null` (`:118`, solo semántica) para que el teclado ocupado se anuncie como inhabilitado y no como un botón que no responde. Queda declarado en `inventario_base.dart:38-64` y `:66-86`. M-R5-6 (sin `button`), M-R5-7 (sin `enabled`) y M-R5-8 (`Semantics(link: true)` sobre el Espejo, misma acción) ⇒ fallan |
| **H-17 (c)** destino exacto | `inventario_interacciones_test.dart:192` (`_uriDe`: el `GoRouterState` de la pantalla destino) y `_sondear` (`:256-296`): cada toque exige **una** instancia del destino **y su URI exacta**: `/cofre/espejo`, `/cofre/racha`, `/cofre/meta/<idMeta de la MetaCard tocada>`, `/cofre/meta/<idMeta de la ruta>` (misma regla que la base: la primera pendiente o la primera) e `/inicio/cuenta/<idCuenta de la fila tocada>`. Se exige además que cada tarjeta y cada fila sean de una meta o cuenta distinta. También se toca un **punto interior sin texto** del gesto principal de cada bloque (`_puntoSinTexto` `:231`, rejilla que evita textos, iconos y botones anidados). Los iconos ya estaban en la sonda: `Icon` se pinta con `RichText` | La sonda (b) nueva **también pasa en `b36bd99`** (`+10` en la copia, modo generación) | Cumple. M-R5-9 (la fila abre la cuenta `id + 1`, otra válida) ⇒ `Expected: '/inicio/cuenta/1002'`, `Actual: '/inicio/cuenta/1003'`. M-R5-10 (la `MetaCard` abre la otra meta válida) ⇒ `Expected: '/cofre/meta/2'`, `Actual: '/cofre/meta/1'`. Las dos pasaban con la sonda de la ronda 4, que solo miraba el tipo de pantalla |
| **H-19** (BAJO) | Lo menos invasivo: solo la guía. `DESIGN.md:342` dice ahora «solo Windows, Linux y Fuchsia (app o web)» y remite al mapa de `pageTransitionsTheme` (`app_theme.dart:465-474`) y a la prueba E-1 (`libreta_r2_test.dart:134-145`, que ya exigía Fuchsia). Sin cambios en el tema ni en la prueba | `grep -n Fuchsia DESIGN.md` ⇒ `:342` | Cumple: guía, tema y prueba dicen lo mismo |

### 11.3 · Archivos de la ronda 5

**Código (`lib/`):**
- `features/cofre/presentation/meta_detalle_screen.dart` (H-18: `Semantics(container: true)`).
- `core/widgets/teclado_pin.dart` (ROL-1: `enabled: onTap != null` y comentario).

**Pruebas (`test/widget/`):**
- Nueva: `libreta_r5_test.dart` (2 pruebas).
- Modificadas: `recolector_semantico.dart` (roles y gestos), `inventario_interacciones_test.dart` (gestos, cuenta, estados del PIN, URI exacta
  y punto sin texto; 10 pruebas) e `inventario_base.dart` (regenerada en `b36bd99`; REN-3 retirado; `cambiosDeRol`, `gestosBase` y
  `cuentaGestosBase` nuevas).

**Docs:**
- `DESIGN.md:342` (H-19) y esta sección (también el campo «Estado» de la cabecera).
- `docs/auditorías/2026-11-27-ui-evidencias/libreta-r5/`: `verificacion.txt`, `mutaciones.txt`, `inventario-b36bd99.*` e
  `inventario-actual.*` (`.txt`, `.detalle.txt`, `.gestos.txt`, `.todos-los-gestos.txt`), `inventario-diff.txt`,
  `inventario-gestos-diff.txt` (vacío) y las herramientas `generar_base.py`, `cabecera.dart` y `mutar.py`.
- **No tocado:** `README.md:103` sigue diciendo «216 pruebas»; ahora son **219**. Queda fuera de mi encargo (solo `mobile/`, `DESIGN.md` y
  los docs `ui-libreta`): **pendiente para la mesa**.

### 11.4 · E-22 con el formato de la ronda 5: diferencias de `b36bd99` a hoy

Literal en `libreta-r5/inventario-diff.txt`. Todas están declaradas y no hay otras:

| Estado | b36bd99 | Hoy | Ajuste |
|---|---|---|---|
| `cofre-asientos-error` | — | `Reintentar\|tap+focus\|button` | Lista blanca (UI-12, M-b), igual que en la ronda 4, ahora con su rol |
| `ingreso-pin`, `teclado-pin-habilitado` | `\|tap+focus\|` | `Borrar\|tap+focus\|button` | REN-1 (rótulo «Borrar») + ROL-1 |
| `ingreso-pin`, `teclado-pin-habilitado` | 10 × `#\|tap+focus\|` | 10 × `#\|tap+focus\|button` | ROL-1 (`cambiosDeRol`) |
| `teclado-pin-ocupado` | — | 10 × `#\|\|button+inhabilitado` y `Borrar\|\|button+inhabilitado` | ROL-1 (`listaBlanca`): **sin** acción ni foco; en la base esas teclas no tenían nodo |
| `inicio-ruta-pendiente`, `inicio-ruta-cumplida` | `Posición global\|tap+focus\|` | `Ruta de hoy - ## nov…` / `¡Cumpliste tu Ruta de hoy!…` | REN-2, sin cambio |
| `tdc-paso-monto`, `tdc-paso-monto-cotizado` | `Mínimo/Total Bs …\|tap+focus\|button` | lo mismo con `(≈ $…)` | REN-4, sin cambio |
| `meta-detalle` | — | — | **Sin diferencias** (H-18). REN-3 retirado |

Gestos ocultos: `inventario-gestos-diff.txt` está **vacío** (24 = 24, todos `GestureDetector[onTap]@tarjeta_visual.dart|ancestroExcluye`).
Cuenta de todos los gestos de `lib/`: igual en los 31 estados.

**Cómo se generó la línea base** (como en §10.4, con un paso más):
1. `git archive b36bd99 mobile/ahorra_mas_app | tar -x` en `…\scratchpad\libreta-r5\base\` (fuera de `C:\dev`) y `flutter pub get --offline`.
2. Copiar allí los 3 archivos del inventario y ejecutar `flutter test test/widget/inventario_interacciones_test.dart
   --dart-define=INVENTARIO_SALIDA=<scratch>/base.txt` ⇒ `+10: All tests passed!`, sonda (b) nueva incluida.
3. `python -I generar_base.py cabecera.dart base.txt.json base.txt.gestos.json base.txt.todos-los-gestos.json inventario_base.dart`. La
   cabecera (ajustes con su porqué) es la única parte escrita a mano.
4. Una segunda generación independiente dio los 6 archivos de salida y `inventario_base.dart` **idénticos byte a byte** (`cmp`).

### 11.5 · Mutaciones (literal en `libreta-r5/mutaciones.txt`)

`mutar.py` aplica cada mutación, ejecuta las pruebas, restaura desde la copia en memoria y comprueba con `filecmp` contra una copia en
disco. **Las 10 se restauraron con `True`**, y después `flutter test` dio `+219 ~1`.

| ID | Hallazgo | Mutación | Resultado |
|---|---|---|---|
| M-R5-1 | H-18 | Sin el `Semantics(container: true)` del selector | `+10 -2`: `libreta_r5` y el inventario «recorrido» (`meta-detalle`) |
| M-R5-2 | H-17 a | `GestureDetector(excludeFromSemantics: true, onTap: maybePop)` en el vacío de canjes (UI-14) | `+9 -1`: «los 4 vacíos» ⇒ `Gestos nuevos: [GestureDetector[onTap]@puntos_screen.dart\|excludeFromSemantics]` |
| M-R5-3 | H-17 a (MA-6) | El mismo gesto con `go('/cofre')` sobre «Posición global» | `+6 -4`: los 4 recorridos que pasan por Inicio |
| M-R5-4 | H-17 a | `Listener(onPointerUp)` en el vacío de movimientos | `+9 -1`: `Listener[onPointerUp]@puntos_screen.dart\|listener` |
| M-R5-5 | H-17 a | `GestureDetector(onDoubleTap)` (sin acción semántica) sobre «Posición global» | `+6 -4`: `…\|sinAccionSemantica` |
| M-R5-6 | H-17 b | Teclas del PIN sin `button: true` | `+8 -2`: «recorrido» (`ingreso-pin`) y «teclado del PIN» |
| M-R5-7 | H-17 b | Teclas del PIN sin `enabled` | `+9 -1`: `#\|\|button` en lugar de `#\|\|button+inhabilitado` |
| M-R5-8 | H-17 b | `Semantics(link: true)` sobre la `Lamina` del Espejo (misma acción) | `+8 -2`: `Espejo de Impacto\|tap+focus\|link` |
| M-R5-9 | H-17 c | `_FilaCuenta` abre `/inicio/cuenta/${idCuenta + 1}` (otra cuenta válida) | `+9 -1`: sonda «Inicio pendiente», URI 1003 en lugar de 1002 |
| M-R5-10 | H-17 c | Las `MetaCard` de «Mis metas» abren la otra meta (1 ↔ 2) | `+9 -1`: sonda «Cofre», URI `/cofre/meta/1` en lugar de `/cofre/meta/2` |

MA-6 del Auditor-Claude (que pasaba en la ronda 4) es M-R5-3 y ahora falla. MA-4 (cambio de destino) ya fallaba en la ronda 4 y sigue
fallando.

### 11.6 · Evidencia (comandos y salidas reales; literal en `libreta-r5/verificacion.txt`)

Flutter 3.47.9 (stable), Windows 11, Git Bash.
```
$ cd mobile/ahorra_mas_app && flutter analyze
No issues found! (ran in 2.6s)
$ flutter test
00:11 +219 ~1: All tests passed!            # ronda 4 +216 ~1 → +3 (libreta_r5 2, inventario +1: teclado del PIN)
$ flutter test test/widget/libreta_r5_test.dart               → 00:01 +2: All tests passed!
$ flutter test test/widget/inventario_interacciones_test.dart → 00:07 +10: All tests passed!
$ flutter test test/widget/libreta_r4_test.dart               → 00:03 +8: All tests passed!
$ flutter test test/widget/libreta_r2_test.dart               → 00:03 +34: All tests passed!
$ flutter test test/widget/cofre_ui_test.dart                 → 00:03 +18: All tests passed!
# en la copia b36bd99 (scratchpad), modo generación:
$ flutter test test/widget/inventario_interacciones_test.dart --dart-define=INVENTARIO_SALIDA=…/base.txt → 00:06 +10: All tests passed!
$ flutter test --tags capturas --run-skipped --update-goldens --dart-define=CAPTURAS_DIR=goldens-libreta-r5 test/capturas
00:08 +17: All tests passed!                # 55 PNG, 55/55 idénticas byte a byte a libreta-r4/r3/r2 (cmp); carpeta temporal borrada
$ git diff --name-only b36bd99 -- lib/fake lib/app/router.dart lib/core/money lib/core/di lib/core/util 'lib/features/*/data' \
    'lib/features/*/domain' 'lib/features/*/presentation/*_providers.dart' pubspec.yaml pubspec.lock
(vacío)                                      # UI-13
$ git -c core.safecrlf=false diff --check -- lib test ../../DESIGN.md
(sin salida)
```
Las capturas no cambian: las dos correcciones de `lib/` solo tocan el árbol semántico.

### 11.7 · Riesgos conocidos, residuales y NO EJECUTADO

- **Alcance de (a').** Mira los widgets de gesto escritos en `lib/`. Un gesto oculto creado dentro de un widget de un paquete (SDK,
  `fl_chart`, `go_router`) no entra, porque esos los gestiona su paquete con su semántica. Depende de `--track-widget-creation`, que
  `flutter test` activa por defecto; si alguien lo desactiva, `creadoEnLaApp` devuelve `false` y (a') de la versión actual queda vacía,
  pero la línea base (`inventario_base.dart`, generada con seguimiento) no lo está, así que la prueba **falla**
  (`flutter test --no-track-widget-creation test/widget/inventario_interacciones_test.dart` ⇒ `+5 -5: Some tests failed.`). Solo
  pasaría sin vigilar si además se regenerara la base sin seguimiento. Siguen sin recorrerse diálogos, hojas y pasos posteriores al
  pago (§10.8).
- **Preexistente, fuera de alcance:** el giro de `TarjetaVisual` (`tarjeta_visual.dart:51-57`, sin cambios desde `b36bd99`) se anuncia
  como botón «Toca para ver el reverso», pero su `GestureDetector` queda excluido de la semántica, así que el doble toque del lector no
  lo gira. Ahora (a') lo deja a la vista y lo fija como línea base. Corregirlo cambiaría la semántica de una pantalla no rediseñada:
  queda como residual de accesibilidad R4 (UI-02), **PENDIENTE DE USUARIO**.
- **ROL-1** es una decisión del Carpintero (conservar el rol de botón y añadir `enabled`). Si la mesa o los auditores prefieren la paridad
  estricta con la base, se revierte quitando `button` y `enabled` de `_Tecla` y las entradas de ROL-1 de `inventario_base.dart`
  (M-R5-6 muestra que la prueba lo detecta).
- **Residuales del cierre §6 y §9.7** (R-01…R-06, M-a, M-b y heredados): **sin cambios**, PENDIENTE DE USUARIO.

**NO EJECUTADO:**
- Lector de pantalla real (TalkBack o VoiceOver), teclado físico y `flutter run` en emulador o dispositivo: no hay equipo en esta sesión.
  H-18 y ROL-1 se verificaron con el árbol semántico y las acciones semánticas del motor de pruebas.
- `backend mvnw test`, simuladores y `scripts/prueba_e2e.py`: fuera de alcance (UI-01), y otro Carpintero trabaja en `backend/`.

### 11.8 · Cómo reproducir (ronda 5)
```bash
cd mobile/ahorra_mas_app
flutter analyze && flutter test                                   # +219 ~1
flutter test test/widget/libreta_r5_test.dart                     # H-18
flutter test test/widget/inventario_interacciones_test.dart       # E-22 + H-17 contra b36bd99 (inventario_base.dart)
# Regenerar la línea base (fuera de C:\dev):
#   git -C C:/dev/Fintech archive b36bd99 mobile/ahorra_mas_app | tar -x -C <scratch>
#   cd <scratch>/mobile/ahorra_mas_app && flutter pub get --offline
#   copiar test/widget/{inventario_interacciones_test,recolector_semantico,inventario_base}.dart
#   flutter test test/widget/inventario_interacciones_test.dart --dart-define=INVENTARIO_SALIDA=<scratch>/base.txt
#   python -I generar_base.py cabecera.dart base.txt.json base.txt.gestos.json base.txt.todos-los-gestos.json inventario_base.dart
#   (generar_base.py y cabecera.dart en libreta-r5/; comparar con test/widget/inventario_base.dart y libreta-r5/inventario-b36bd99.*)
# Mutaciones: python -I mutar.py <ruta de mobile/ahorra_mas_app> <salida.txt>   (desde una carpeta del scratchpad)
```

### 11.9 · Retoques triviales (CLAUDE.md §6)

Solo texto y comentarios. No cambia ninguna lógica ni prueba.
1. `README.md:103`: «216 pruebas de la app» pasa a «219 pruebas de la app» (H5-04 / Codex H-21). La cifra es la de la corrida real de abajo.
2. `mobile/ahorra_mas_app/lib/core/theme/app_theme.dart:462-464`: el comentario «solo en web/escritorio» pasa a «solo en Windows, Linux y
   Fuchsia (app o web)». Ahora aclara que en web manda la plataforma del anfitrión (H5-03). El mapa de builders no cambia.
3. Este archivo, §11.7, primer punto: se corrige la frase sobre `--track-widget-creation` (H5-02). Sin seguimiento, la prueba falla
   (`+5 -5`, verificado con `flutter test --no-track-widget-creation test/widget/inventario_interacciones_test.dart`). No pasa en vacío.

Verificación tras aplicarlos (`mobile/ahorra_mas_app`):
```
flutter analyze  ⇒  No issues found! (ran in 2.6s)
flutter test     ⇒  00:13 +219 ~1: All tests passed!
```
