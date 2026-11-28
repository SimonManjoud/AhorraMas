# 2026-11-27-ui-libreta · Entrega del Carpintero: Rebanada 0 + rediseño visual «Libreta de ahorro»

> **Auditor externo (Codex): no leas auditoria-claude.md antes de emitir tu veredicto.**

| Campo | Valor |
|---|---|
| Proyecto | Ahorra+ · Impulsa Tech, C.A. |
| Autor | Carpintero (subagente Claude) |
| Fecha | 2026-11-27 |
| Rama | `ui-mejoras` (sin commit ni push) |
| Plan | `2026-11-27-ui-libreta-plan.md` (Líder) |
| Decisiones que mandan sobre el plan | UI-08 (tapa plana, sin degradado, sombra ni anillos), UI-09 (6 tintas), **UI-10 (botones en píldora)**, UI-11 (lámina de 14 px con borde), UI-12 (asientos del Cofre con `GET /metas/{id}/aportes`), **UI-13 (solo visual)** |
| Rebanadas entregadas | **R0** (R0-1, R0-2, R0-3, R0-4 solo comentario, R0-5 en L3, R0-6) · **L1 · L2 · L3 · L4 · L5 · L6 · L7** completas |
| Estado | Ronda 1: auditada, cierre `OBSERVADO`. **Ronda 2 (Fase E, §8 de este archivo): `EN_DOBLE_AUDITORIA`** (pendiente de Auditor-Claude ∥ Codex). No me auto-apruebo |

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
