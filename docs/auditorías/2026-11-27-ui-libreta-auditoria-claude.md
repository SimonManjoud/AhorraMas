# 2026-11-27-ui-libreta · Auditoría interna (Auditor-Claude): Rebanada 0 + rediseño «Libreta de ahorro»

| Campo | Valor |
|---|---|
| Proyecto | Ahorra+ · Impulsa Tech, C.A. |
| Auditor | Auditor-Claude (subagente interno, independiente del Carpintero) |
| Fecha | 2026-11-27 |
| Rama | `ui-mejoras` (base `b36bd99`, sin commit) |
| Paquete | `2026-11-27-ui-libreta-plan.md` (Líder) · `2026-11-27-ui-libreta-cambios.md` (Carpintero) |
| Independencia | **No leí** `2026-11-27-ui-libreta-auditoria-codex.md` (ni existía en la carpeta al empezar) antes de emitir este veredicto |
| **Veredicto** | **APROBADO CON OBSERVACIONES (condicionado)**: 0 CRÍTICO, 0 ALTO, **2 MEDIO** (con arreglo de 1-3 líneas cada uno), 6 BAJO, 8 INFO. La Rebanada 0 queda cerrada (C2-01, C2-02, C2-03, C2-05, C2-07) y R0-4b está correctamente fuera. No hallé cambios de lógica, flujos, rutas, providers de escritura, FakeApi, DTOs, contrato ni pagos. Los dos MEDIO piden arreglo o justificación aceptada antes del `APROBADO` doble |

---

## 1 · Contexto leído (Paso 0)

- `CLAUDE.md` (§4, §5, §7 Flutter, §8), `AGENTS.md` (§2 checklist, §3 formato), `README.md` (`:103`), `PRODUCT.md`, `DESIGN.md` actual (completo en lo que toca: tokens YAML `:1-139`, reglas `:149-367`) y su diff frente a `git show b36bd99:DESIGN.md`, `docs/contrato-api.md` (§3.3 aportes `:159-170`, Espejo).
- `docs/auditorías/`: `2026-11-27-ui-decisiones.md` (UI-01…UI-13), `2026-11-27-ui-cierre.md` §9 (ronda 2, C2-01…C2-09), `2026-11-27-ui-libreta-plan.md` (§0 Rebanada 0, §1, §2.5-2.10, §5) y `2026-11-27-ui-libreta-cambios.md` completo.
- Código abierto (estado actual): `app_theme.dart`, `libreta.dart` (`:650-1093` completo: `Estampar`, `SelloEstampado`, `SelloRectangular`, `MarcaDia`, `TiraProgreso`, `PildoraTasa`, `EscaleraTasa`), `comunes.dart` (`AvisoSimulacion` `:216-245`), `dinero_widgets.dart`, `teclado_pin.dart`, `shell.dart`, `login_screen.dart`, `home_screen.dart`, `grafico_posicion.dart`, `cofre_screen.dart`, `cofre_widgets.dart` (`MetaCard` `:139-360`), `espejo_screen.dart` (`:83-215`), `resultado_pago.dart`, `pago_tdc_flow_screen.dart` (`:95-115`, `:184-190`), `pagar_screen.dart`, `cuenta_screen.dart`, `crear_meta_screen.dart`; `cofre_providers.dart`, `http_cofre_repository.dart:60-62`, `fake_api.dart:958-961` (solo lectura).
- Núcleo (solo lectura, para paridad): `ServicioMovimientosCofre.java:158-160` (aportes invertidos: más reciente primero), `PersistenciaCofreJdbc.java:103-106`, `RutaDelDia.java:21-40` (tasa fijada por periodo; semanal = lunes).
- SDK Flutter 3.47.9 (solo lectura): `material/page_transitions_theme.dart:764-767` (builders por defecto: Android `PredictiveBackPageTransitionsBuilder`, iOS `CupertinoPageTransitionsBuilder`), `cupertino/route.dart:253,697` (`_CupertinoBackGestureDetector`).
- Las **50 capturas** de `2026-11-27-ui-evidencias/libreta/` las comparé byte a byte con las mías; revisé a ojo: 01, 03 (claro y oscuro), 04, 05 (claro y oscuro), 06, 07, 08, 09, 11, 12, 16, 17, 18, 20, 22, 23-texto130, cofre-texto130, inicio-texto130, resultado-texto130, inicio-1280, y como «antes» `despues-r2/inicio-1280.png`.
- **No abierto:** `backend/data/`, `Documentos/`, `C:\dev\Fintech-s3fix`, `2026-11-27-ui-libreta-auditoria-codex.md`.

## 2 · Alcance y cómo se aisló el diff de este paquete

El árbol mezcla la ronda 2 (sin commit) y este paquete. Para aislarlo usé **mi propio snapshot de la ronda 2** (`…\scratchpad\audit-ui-claude-r2\app`, el que audité en la ronda 2) y lo comparé con el árbol actual:

```
diff -rq --strip-trailing-cr audit-ui-claude-r2/app/lib  mobile/ahorra_mas_app/lib
```
→ exactamente los **17 archivos** de `lib/` que lista `-libreta-cambios.md` §3 (ni uno más). En `test/`: `arnes_capturas.dart`, `capturas_test.dart`, `cofre_ui_test.dart`, `estados_ui_test.dart`, `pagos_ui_test.dart` y el nuevo `libreta_ui_test.dart`. `pubspec.yaml`/`pubspec.lock` idénticos. Diffs guardados en `…\scratchpad\audit-libreta-claude\diff-lib.txt` (5.205 líneas) y `diff-test.txt`.

`git diff --stat b36bd99 -- lib/fake lib/features/cofre/{data,domain} cofre_providers.dart lib/features/pagos/{domain,data} lib/core/money lib/app/router.dart pubspec.* backend mocks docs/contrato-api.md` → **vacío**.

## 3 · Evidencia ejecutada (snapshot propio y nuevo)

Snapshot: `C:\Users\sebas\AppData\Local\Temp\claude\65e6b03abaaf1487\5fb98da3-281d-4361-9afe-a9c17d62f9da\scratchpad\audit-libreta-claude\app` (copia de `mobile/ahorra_mas_app` sin `build/`, `.dart_tool/` ni goldens). Flutter 3.47.9 stable, Windows 11, Git Bash.

| # | Comando (en el snapshot) | Resultado real |
|---|---|---|
| 1 | `flutter pub get --offline` | `Got dependencies!` |
| 2 | `flutter analyze` | `No issues found! (ran in 2.7s)` |
| 3 | `flutter test` | `00:14 +152 ~1: All tests passed!` (coincide con `-cambios.md` §4.1; línea base de la ronda 2 = +118 ~1 ⇒ **+34**) |
| 4 | `flutter test --tags capturas --run-skipped --update-goldens --dart-define=CAPTURAS_DIR=goldens-libreta test/capturas` | `00:07 +16: All tests passed!`; **0** líneas «AVISO»; 50 PNG |
| 5 | `cmp` de cada PNG contra `docs/auditorías/2026-11-27-ui-evidencias/libreta/` | **50/50 idénticas byte a byte** (`iguales=50 distintas=0`) |
| 6 | `grep -rn "BCV del día\|tasa del día\|de hoy" lib` | Solo comentarios y frases de producto («cuota de hoy», «Ruta de hoy»); **ningún** texto visible llama «de hoy» a una tasa |
| 7 | `grep "^+.*double"` en el diff de `lib/` | Solo geometría/tipografía/animación; ningún `double` nuevo en dinero |

**NO EJECUTADO:** `flutter run` en emulador o iOS (sin dispositivo en esta sesión; H-01 se verificó en el código del SDK, no en un iPhone); `backend mvnw test`, simuladores y `scripts/prueba_e2e.py` (fuera de alcance por UI-01: solo frontend; ningún archivo del backend cambió); captura `21-stepup` (no la pedía la mesa; el diálogo no cambia de estructura).

---

## 4 · Tabla de hallazgos

| ID | Sev. | Archivo:línea | Regla | Resumen |
|---|---|---|---|---|
| H-01 | **MEDIO** | `lib/core/theme/app_theme.dart:461-470` | UI-13 (solo visual), interacción de plataforma | `PasarPagina` reemplaza el builder de **todas** las plataformas: en iOS/macOS se pierde el gesto de deslizar desde el borde para volver; en Android, la animación de «atrás predictivo» |
| H-02 | **MEDIO** | `cofre_screen.dart:82-86` + `cofre_widgets.dart:287-297` frente a `cofre_screen.dart:176-178` | Dos Monedas / lección C-02 («una sola fuente de tasa por vista») | En la meta destacada, el «≈ Bs … de ≈ Bs …» usa `tasaHoyProvider` sin rótulo, y la única tasa visible a su lado es la de la Ruta (fijada el lunes en metas semanales) |
| H-03 | BAJO | `home_screen.dart:497-500` | Calidad visual (UI-05/UI-06) | «Gestionar vínculos» se parte en dos líneas a 1,0× en el primer viewport de Inicio (y queda centrado a 1280) |
| H-04 | BAJO | `login_screen.dart:167-171`, `:307` | Regresión de inserciones del sistema | Se retiró el `SafeArea` (que cubría abajo y a los lados en los dos pasos) y el `ListView` del PIN usa `padding: EdgeInsets.zero`: el pie y «Entrar» pueden quedar bajo la barra de navegación de Android |
| H-05 | BAJO | `cofre_screen.dart:320` (Espejo), `home_screen.dart` (`_RutaDeHoy`) | UI-13 (área tocable) | El bloque del Espejo en el Cofre antes se tocaba entero; ahora solo el encabezado. Lo mismo con la Ruta de hoy, donde ahora solo se toca el texto, no toda la lámina |
| H-06 | BAJO | `resultado_pago.dart:136-143` | Calidad visual | El rótulo «Comprobante de pago TDC» se parte en 2 líneas cuando la estampa es ancha («RECHAZADO», «EN PROCESO»), y siempre a 1,3× |
| H-07 | BAJO (preexistente desde `b36bd99`) | `comunes.dart:238` | Disclaimer (CLAUDE.md §4.7) | El Espejo muestra el aviso duplicado: «Simulación informativa, no asesoría. Simulación informativa basada en la tasa oficial BCV; no constituye asesoría financiera.» |
| H-08 | BAJO | `dinero_widgets.dart:42`, `:73`; `cuenta_screen.dart:14`; `pagar_screen.dart:28`; `meta_detalle_screen.dart:546` | Coherencia con R0-3 | Hay comentarios de código que aún dicen «tasa BCV del día» (no son texto visible) |
| H-09 | INFO | `cofre_screen.dart:233`, `:253-255` | UI-12 / UI-13 | Dos afordancias nuevas: «Reintentar» (`ref.invalidate` del provider de lectura) y «Ver los N asientos» (`push` a una ruta existente). Dentro de UI-12 |
| H-10 | INFO | `libreta.dart:661-682`, `:755` | DESIGN › Movimiento | `Estampar` se repite en cada montaje (cada visita al Cofre o al Detalle y al volver con scroll), no «solo al gesto» como dice el doc de la clase |
| H-11 | INFO | `libreta.dart:1018-1026` | Honestidad del gráfico | La escalera es esquemática: la pendiente indica solo la dirección, no la magnitud (+4,91 % se dibuja con la misma inclinación que +82 %). Valores y fechas rotulados |
| H-12 | INFO | `resultado_pago.dart` (talón) | Jerarquía | El estado aparece 3 veces en el talón (estampa, título y etiqueta «Aplicado/Rechazado») |
| H-13 | INFO | `cofre_screen.dart` (`_BloqueEspejo`) | Dos Monedas | «≈ $4,99» del Espejo en el Cofre va sin rótulo propio. La tasa del mes en curso coincide con la vigente visible, y el detalle la rotula |
| H-14 | INFO | capturas 06/07/09 frente a 03/05 | Coherencia | Pagar, Detalle y Racha (UI-11) siguen como pilas de tarjetas, mientras Inicio, Cofre y Espejo son «hoja»: dos lenguajes al navegar (previsto por el alcance) |
| H-15 | INFO | `inicio-1280.png` | R4 diferido (UI-02) | A 1280 el botón «Apartar» mide ~1.900 px y todo va a ancho completo (ya pasaba en la ronda 2 con las láminas) |
| H-16 | INFO | `DESIGN.md:120-125` (`day-mark.typography: {typography.cifra}`) frente a `libreta.dart:835` (`cifraCondensada`) | Coherencia de docs | Token desfasado. El texto de DESIGN (`:296`) sí dice Condensed |

---

## 5 · Detalle por hallazgo

### H-01 · MEDIO · `PasarPagina` quita el gesto de volver en iOS/macOS y el atrás predictivo de Android
- **Evidencia (verificado en código):** `app_theme.dart:461-470` registra `PasarPagina()` para `android, iOS, linux, macOS, windows, fuchsia`. En Flutter 3.47.9 los builders por defecto son `PredictiveBackPageTransitionsBuilder` (Android) y `CupertinoPageTransitionsBuilder` (iOS/macOS) (`page_transitions_theme.dart:764-767`). El deslizamiento desde el borde en iOS lo da `_CupertinoBackGestureDetector`, que solo monta el builder Cupertino (`cupertino/route.dart:253`). `PasarPagina.buildTransitions` (`app_theme.dart:523-560`) no lo incluye. El proyecto tiene `ios/` y `macos`/`windows` como destinos.
- **Por qué importa:** UI-13 dice «ningún cambio de comportamiento». Las rutas, los flujos y el botón «atrás» siguen iguales, y en Android y web el botón o gesto del sistema sigue haciendo *pop*. Pero en iOS se pierde una forma de navegar, y en Android se pierde la vista previa animada del atrás predictivo. No lo subo a ALTO porque no toca lógica, rutas, datos ni dinero, y la demo corre en Android y web. Si la mesa aplica literalmente «cualquier cambio funcional = ALTO», este es el único candidato.
- **Reproducción:** en un iPhone o simulador, abrir Cofre → Espejo e intentar volver deslizando desde el borde izquierdo: no responde (antes sí). No ejecutado en dispositivo.
- **Recomendación:** limitar `PasarPagina` a `android/windows/linux/fuchsia` y dejar `TargetPlatform.iOS: CupertinoPageTransitionsBuilder()` y `macOS` igual. Otra opción es envolver con el builder por defecto. Si se quiere conservar el atrás predictivo en Android, usar `PredictiveBackPageTransitionsBuilder` ahí y aplicar `PasarPagina` solo en web/escritorio. Es un cambio de 2-3 líneas y no afecta pruebas ni capturas (el arnés usa Android).
- **Test sugerido:** `test('iOS conserva el builder Cupertino', () => expect(AppTheme.claro().pageTransitionsTheme.builders[TargetPlatform.iOS], isA<CupertinoPageTransitionsBuilder>()))`.

### H-02 · MEDIO · Meta destacada del Cofre: «≈ Bs» a una tasa y, al lado, otra tasa rotulada
- **Evidencia:** R0-2 pasa `tasa` (de `tasaHoyProvider`) también a `_Destacada` (`cofre_screen.dart:82-86`). El `MetaCard` destacado pinta «≈ Bs 56.057,49 de ≈ Bs 149.619,63» **sin rótulo** (`cofre_widgets.dart:287-297`, y el doc de `:159` dice «el rótulo lo lleva el encabezado Mis metas»). Justo debajo, la línea de la Ruta rotula **otra** tasa: «Bs 867,79 a tasa BCV 498,73 Bs/USD (27 nov)» (`cofre_screen.dart:176-178`, `r.tasaValorBsX10000`). El rótulo de la tasa de la vista («Mis metas … a tasa BCV 27 nov») queda bajo racha, Espejo y asientos, a más de una pantalla de distancia (`16-cofre-asientos-claro.png`).
- **Cuándo diverge (verificado en el núcleo):** `RutaDelDia.inicioPeriodo` fija la cuota semanal el **lunes** con la tasa de ese día (`RutaDelDia.java:21-25`). Si la meta del día es semanal, de martes a domingo el primer viewport muestra un «≈ Bs» a la tasa vigente pegado a una tasa rotulada de otro día y valor. Es el patrón C-02 de la ronda 1 (consolidado ALTO): «une un saldo convertido con una tasa a la etiqueta de otra». En la demo (meta diaria, misma tasa) no se ve; por eso MEDIO y no ALTO. La regla escrita («alcanzable en la misma vista») se cumple al pie de la letra; la lectura que hará la persona, no.
- **Recomendación (mínima, solo presentación):** en el `MetaCard` destacado (`destacada: true`), rotular la línea con su fecha: «≈ Bs … de ≈ Bs … a tasa BCV 27 nov» (`Equivalencia.rotulo(fechaTasa)`). Así cada «≈» lleva su propia tasa. «Mis metas» no cambia y la aserción exacta de R0-2 (a) sigue verde, porque solo mira «Fondo de emergencia» (no destacada). Otra opción, menos limpia, es usar en la destacada la tasa de la ruta.
- **Test sugerido:** Cofre con la ruta a una tasa distinta de `tasaHoy` (sobrescribir `rutasDelDiaProvider`): dentro del `MetaCard` destacado, todo «≈ Bs» contiene `a tasa BCV <fecha de tasaHoy>`.

### H-03 · BAJO · «Gestionar vínculos» partido
- **Evidencia:** `home_screen.dart:494-500`: `Expanded(texto)` + `Flexible(TextButton)` reparten 1:1, así que el botón recibe ~½ del ancho y su texto envuelve a 1,0× (`03-inicio-claro.png`, `03-inicio-oscuro.png`). A 1280 queda flotando en el centro (`inicio-1280.png`). En la ronda 2 iba en una línea y a la derecha (`despues-r2/inicio-1280.png`). Es lo primero que se ve bajo la tapa en la demo.
- **Recomendación:** quitar el `Flexible` del botón y dejar el `Expanded` en el texto (con 1,3× el texto de la izquierda envuelve, no el botón), o usar `Wrap`/`OverflowBar`. Así se mantiene la píldora (UI-10).
- **Test sugerido:** a 360×800 y 1,0×, el `RenderParagraph` de «Gestionar vínculos» tiene 1 línea (`computeLineMetrics().length == 1`).

### H-04 · BAJO · Inserciones inferiores del ingreso
- **Evidencia:** antes, `SafeArea(top: _paso == 1, …)` protegía abajo y a los lados en los dos pasos. Ahora `login_screen.dart:167-171` no tiene `SafeArea` y el paso 2 usa `ListView(padding: EdgeInsets.zero)` (`:307`), que **anula** el relleno automático de `MediaQuery`. El arnés de capturas no simula la barra del sistema, así que las capturas no lo muestran. No verificado en dispositivo.
- **Recomendación:** `padding: EdgeInsets.only(bottom: MediaQuery.paddingOf(context).bottom)` en el `ListView` del PIN y lo mismo al pie del paso 1 (la tapa puede seguir a sangre).
- **Test sugerido:** `MediaQuery(padding: EdgeInsets.only(bottom: 48))`: el borde inferior de `login-entrar` al final del scroll queda ≤ alto − 48.

### H-05 · BAJO · Áreas tocables reducidas
- **Evidencia:** `_BloqueEspejo` era `Lamina(onTap: /cofre/espejo)` (bloque entero). Ahora solo `EncabezadoFolio(onTap:)` (`cofre_screen.dart:320`): tocar la cifra «Bs 2.487,69» o la frase ya no navega. En `_RutaDeHoy`, el `onTap` cubría toda la lámina y ahora cubre solo el bloque de texto. Los destinos son los mismos; `recorrido_test.dart:73` sigue verde porque toca el título.
- **Recomendación:** envolver todo el bloque del Espejo en el `InkWell` del folio (por ejemplo, con `Lamina(estilo: folio, onTap: …)`), para conservar el gesto de la ronda 2.

### H-06 · BAJO · Rótulo del talón partido
- **Evidencia:** `12-resultado-rechazado-claro.png` y `11-resultado-en-verificacion-claro.png` muestran «Comprobante de pago / TDC», y `resultado-texto130.png` muestra «Comprobante de / pago TDC». La estampa a la derecha le quita ancho.
- **Recomendación:** acortar a «Comprobante TDC» o poner la estampa debajo del título cuando no quepa (la misma técnica que R0-5).

### H-07 · BAJO (preexistente) · Aviso del Espejo duplicado
- **Evidencia:** `AvisoSimulacion` antepone `textoBase` cuando el texto no contiene «no asesor» (`comunes.dart:238`). El `disclaimer` del contrato dice «no constituye asesoría», así que sale duplicado (`17-espejo-escalera-claro.png`). Ya pasaba en `b36bd99` (`espejo_screen.dart:132` de esa versión). **El literal obligatorio «Simulación informativa, no asesoría» está presente**, así que no hay incumplimiento de CLAUDE.md §4.7, solo redundancia.
- **Recomendación:** conservar el literal obligatorio y mostrar el texto del contrato solo si añade algo, por ejemplo detectando `asesor` y escribiendo «Simulación informativa, no asesoría. Basada en la tasa oficial BCV.». Como cambia un texto compartido con el asistente (IA), conviene hacerlo en un ciclo de textos y no en este.

### H-08 · BAJO · Comentarios con «tasa del día»
Solo documentación interna (`dinero_widgets.dart:42`, `:73`, y otros). Alinear con R0-3 («tasa BCV vigente») para que la defensa académica no encuentre contradicciones.

### H-09 · INFO · Afordancias nuevas en «Asientos del cofre» (dentro de UI-12)
`aportesProvider` ya existía en `b36bd99` (`cofre_providers.dart:15`, invalidado tras aportar en `:35`; usado en `meta_detalle_screen.dart:502`). El repositorio HTTP (`http_cofre_repository.dart:61-62`) y la `FakeApi` (`fake_api.dart:958-961`) no cambiaron. El orden coincide: el núcleo invierte la lista (`ServicioMovimientosCofre.java:160`) y la Fake también (`.reversed`), así que `take(5)` muestra los más recientes en los dos modos. «Reintentar» solo re-lee y «Ver los N asientos» abre `/cofre/meta/{id}`, que ya se abre tocando la meta. Es una lectura adicional de red al abrir el Cofre (`autoDispose`), sin escritura. Lo considero conforme a UI-12; lo dejo registrado porque la mesa pidió revisar todo callback nuevo.

### H-10 · INFO · `Estampar` se reproduce en cada montaje
`SelloEstampado` siempre envuelve en `Estampar` (`libreta.dart:755`), y `TweenAnimationBuilder` arranca con cada elemento nuevo: al volver al Cofre, al hacer scroll de ida y vuelta en «Mis metas» o al reabrir el Detalle, el sello «cae» otra vez. `DESIGN.md:335` («aparece una estampa») lo permite; el doc de la clase («responde a un gesto») no. Con movimiento reducido no ocurre (probado en `libreta_ui_test.dart:532`). Opcional: `Estampar` solo en el comprobante y al crear el sello.

### H-11 · INFO · Escalera esquemática
Usa **solo** `tasaInicio`/`tasaFin` reales del contrato, sin puntos intermedios, con valores y fechas rotulados y semántica completa (`espejo_screen.dart:150-160`, prueba `libreta_ui_test.dart:345-358`). Es honesta en datos. La pendiente es fija (`libreta.dart:1020-1024`), así que no comunica la magnitud. Opcional: rotular «+4,91 %» sobre el tramo o escalar la altura con un tope.

### H-12 · INFO · Estado triplicado en el talón
Estampa «PAGADO» + título «¡Pago exitoso!» + etiqueta «Aplicado». La estampa es decorativa para el lector de pantalla (bien). Visualmente, la etiqueta de la fila «Estado» sobra junto a la estampa; se podría quitar la fila en un ciclo posterior (es texto o estructura, no lógica).

### H-13 · INFO · «≈ $» del Espejo en el Cofre
Viene del contrato (`perdidaEvitadaUsdCts`, a la tasa de cierre del mes en curso, que es la vigente) y la tasa vigente con su fecha está en el mismo viewport. Si H-02 se resuelve rotulando, conviene aplicar el mismo criterio aquí («≈ $4,99 a tasa BCV 27 nov»).

### H-14, H-15, H-16 · INFO
Coherencia entre pantallas rediseñadas y no rediseñadas (previsto en el plan §5.1 / UI-11), ancho en escritorio (R4 diferido por UI-02) y token `day-mark.typography` desfasado en `DESIGN.md`.

---

## 6 · Verificación por bloque pedido por la mesa

### (A) UI-13 · Solo visual
- **Sin cambios** en la `FakeApi`, DTOs, `domain/`, `data/`, `core/money`, `router.dart`, providers de cofre y pagos, `ServicioPagoTdc`, `intento_pago`, `step_up`, `pubspec`, backend, mocks ni contrato (§2, verificado con `diff` y `git diff`).
- `pago_tdc_flow_screen.dart`: el único cambio es `:187` (`rotular: true` en el subtítulo). `_solicitud`, `_pagar`, `montoCts`, `Idempotency-Key` y step-up intactos (`recorrido_test` sigue exigiendo `montoCts: 100077` y está verde).
- `login_screen.dart`: `_continuar`, `_entrar`, `_digito`, `_borrar`, `_volver`, `PopScope`, recuerdo y saldo rápido intactos. Las `ValueKey` (`login-cedula`, `login-continuar`, `login-volver`, `login-entrar`, `mis-bancos`, `pin-*`) se conservan. El saldo rápido muestra los mismos montos (el total pasó de arriba a abajo).
- `shell.dart`: solo la decoración (sombra → regla de 1 px). `NavigationBar` y su `onDestinationSelected` no cambian.
- `home_screen.dart`: mismos `onTap` y destinos (`/cofre/meta/{id}`, `/cofre`, `/inicio/consentimientos`, `/inicio/cuenta/{id}`). Cambió el orden visual (la Ruta va antes de la dona), que es maquetación. `_oculto` y la selección de la dona no cambian.
- `resultado_pago.dart`: `alActualizar`/`alTerminar`, `enProceso` y `exitoso` sin cambios. `ListView` → `SingleChildScrollView`, que es presentación. La estampa usa un `switch` exhaustivo sin `default` (`:202+`).
- Sin `HapticFeedback` (`grep` vacío): la vibración del plan quedó fuera, bien hecho.
- **Cambios de comportamiento hallados:** H-01 (gesto de plataforma, MEDIO), H-05 (áreas tocables, BAJO) y H-04 (inserciones, BAJO). Ninguno toca la lógica de negocio.

### (B) UI-10 · Píldora
`filledButtonTheme`, `outlinedButtonTheme`, `textButtonTheme` y `chipTheme` siguen con `StadiumBorder` (`app_theme.dart:400-433`), y el FAB **pasa** de radio 20 a `StadiumBorder` (`:448`). No hay `styleFrom` con forma propia en el diff: los dos `styleFrom` nuevos de `login_screen` solo cambian colores (el «Continuar» invertido). **Ningún botón dejó de ser píldora.** Las teclas del PIN pasaron de círculos a teclas planas de 64×56 (antes tampoco eran píldora); el selector V/E es un conmutador, no un botón. Los dos los cubre el lenguaje «estampa/etiqueta» de DESIGN.

### (C) Rebanada 0

| # | Criterio | Estado | Evidencia |
|---|---|---|---|
| C2-01 (R0-1) | Ningún «≈ $» sin fecha en el paso 3, a 1,0× y 1,3×, con y sin tasa | **Cerrado** | `pago_tdc_flow_screen.dart:187-188`. Pruebas `pagos_ui_test.dart` «R0-1 … 1.0×/1.3×» (hit-testable + `RenderParagraph` contiene «a tasa BCV 27 nov») y «sin tasa» (ningún `$`). Captura `23-pago-paso3-texto130.png`: «(≈ $2,01 a tasa BCV 27 / nov)»; el corte de la fecha es el residual aceptado C2-06 |
| C2-02 (R0-2) | «Mis metas» en las dos monedas con la tasa de la vista; sin tasa, ningún Bs | **Cerrado** en «Mis metas» (pruebas a, b, c en `cofre_ui_test.dart`). En la meta **destacada**, ver H-02 (MEDIO) |
| C2-03 (R0-3) | Nada dice «de hoy» sobre una tasa | **Cerrado** | `grep` (§3 #6). `Equivalencia.rotulo(null)` → «a tasa BCV vigente». Prueba R0-3. Textos de Resultado, Pagar, Cuenta y Crear meta |
| C2-04 (R0-4) | Comentario veraz + prueba con el payload real | **Cerrado en lo autorizado** | Prueba R0-4 (`comisionCts: 0` ⇒ «No se cobró», «Bs 0,00», sin «habría sido») |
| R0-4b | `fake_api.dart:1713` sin tocar (UI-13) | **Correcto** | `git diff b36bd99 -- lib/fake` vacío. En modo demo el rechazo sigue mostrando «(habría sido Bs 30,00 ≈ $0,06)» (`12-resultado-rechazado-claro.png`), que el núcleo real no produce: residual que debe aceptar el usuario |
| C2-05 (R0-5) | Meta pausada y sellada a 1,3× sin desborde, nombre ≤ 2 líneas, un sello | **Cerrado** | `cofre_widgets.dart:213-257` (`LayoutBuilder` + `Wrap`). Prueba `libreta_ui_test.dart:306`. Captura `22-meta-pausada-sellada-texto130.png` |
| C2-07 (R0-6) | `EN_VERIFICACION` ⇒ «Total de la operación» | **Cerrado** | Prueba más estricta (`findsNothing` de «Total a debitar»). Tabla de estados. Captura `11` |

### (D) Reglas de negocio
- **R-01:** dinero con `Dinero.usdABs`/`bsAUsd` y `valorBsX10000`, enteros HALF_UP. El Espejo calcula su único Bs derivado con `usdABs(saldoCofresUsdCts, fin.valorBsX10000)` (`espejo_screen.dart:97`). Ningún `double` nuevo en dinero (§3 #7). El `p.usdCts * 100 / total` de la ficha de la porción es un porcentaje mostrado y es **preexistente**.
- **es-VE:** correcto en todas las capturas revisadas («Bs 1.030,51», «$2,07», «4,91 %»).
- **Dos Monedas:** asientos con la otra moneda debajo. Asientos del cofre con el Bs **del ledger** (`montoBsCts`) y la columna «US$ / Bs al aportar». Sin tasa, ningún «≈» (pruebas R0-2 c y R0-1). Observaciones H-02 y H-13.
- **Un Sello:** un `SelloRectangular` violeta por vista (prueba `cofre_ui_test.dart` con dos metas selladas y R0-5). **Estampas nuevas de colores:** «PAGADO» en Tinta Verde (`#2F6B45`, el token `exito` que ya existía, no el «verde dinero» `#008300` que se retiró de los gráficos), «RECHAZADO» en Tinta Roja (error real) y el resto en gris. **No violan Un Sello**: la regla trata del Sello de compromiso violeta, y `DESIGN.md:192-194` añade «Una Estampa» (como máximo una estampa grande por vista), que se cumple: el comprobante, el Espejo y el Cofre llevan una cada uno, e Inicio e Ingreso ninguna. Tampoco violan los colores reservados: el violeta sigue exclusivo del Sello, el rojo solo para errores reales y el verde solo para confirmaciones, como documenta `DESIGN.md:173`, `:181-182`. **Conforme.**
- **Sin rojo** en el día colchón (punteado en Tinta), sin aporte (Hoja Honda), retiro (Tinta Gris con «−») ni sello roto: pruebas «sin rojo» y «retiro» de `libreta_ui_test.dart`, y capturas 05 y 07.
- **Disclaimers:** presentes en el Espejo (pantalla y bloque del Cofre) y en el asistente (`estados_ui_test` y `recorrido_test` en verde). Duplicado preexistente: H-07.
- **Escalera honesta:** dos puntos reales, sin interpolar. Dirección por comparación entera de `valorBsX10000`. Pendiente esquemática: H-11.

### (E) Calidad visual (capturas)
- **Mejora real frente a la ronda 2:** el ingreso como tapa cosida con la etiqueta del titular, Inicio con la tapa a sangre y los asientos numerados, el Cofre con la cuota de 52 sp y el Sello estampado, el Espejo con su cifra protagonista y la escalera, y el talón dentado. El objeto «libreta» por fin se ve y deja de leerse como el kit de tarjetas genérico. Los modos claro y oscuro son coherentes («Libreta de noche»). Las tintas de los gráficos dejan de ser un arcoíris.
- **«Apartar» en el Cofre:** sigue visible en el primer viewport, a ancho completo, en Vino Tapa con su Bs, justo debajo de la cifra protagonista (`05-cofre-*`, `cofre-texto130.png`). **Jerarquía correcta.**
- **Defectos:** H-03 («Gestionar vínculos»), H-06 (rótulo del talón), «Cofre Pro…» a 1,3× (N-01, preexistente), la fecha partida del paso 3 a 1,3× (C2-06, residual) y «origen.. No se debitó» (N-02, preexistente, de la FakeApi). No hay desbordes: 0 «AVISO» en el arnés y `takeException` nulo en las pruebas a 1,3×.
- **Coherencia:** H-14 (Pagar, Detalle y Racha siguen siendo tarjetas) y H-15 (escritorio).

### (F) Pruebas
- Solo cambian las **3 aserciones existentes** declaradas (`cofre_ui_test.dart:124`, `pagos_ui_test.dart:111-117`, `:272`), y las 3 son **más estrictas** o de igual rigor (añaden `findsNothing`). Ninguna existente se borró (`diff-test.txt`: las únicas líneas `-` son esas 3, más comentarios del arnés).
- Las pruebas nuevas son significativas: prueban reglas (fecha junto al «≈» con hit-test, ningún Bs inventado sin tasa, Tinta Gris en el retiro, una sola estampa, movimiento reducido, contraste ≥ 4,5:1 en 9 pares, 6 tintas sin violeta, rojo ni verde de estado, escalera con los dos puntos del contrato) y no la implementación.
- Falta prueba para: H-01 (builder por plataforma), H-02 (destacada con tasas distintas) y H-03 (una línea).

### (G) DESIGN.md
Reescrito y veraz frente al código en los puntos verificados: tokens de radio (estampa 3, etiqueta 6, campo 8, lámina 14, `full` para botones), la tabla de estampas, Una Estampa, Dos Monedas con «vigente» y «al aportar», píldora (UI-10, `:155`, `:251-259`, `:355`), sin degradado ni sombra (UI-08), sin vibración (UI-13, `:340`), paleta de 6 tintas con la salida real del validador y la barra con regla superior. `README.md:103` tiene la cifra real (152). Desfases menores: H-16 y no documenta que `PasarPagina` reemplaza el gesto de iOS (H-01).

---

## 7 · Lo que está bien (breve)
- El aislamiento del paquete es exacto: 17 archivos de `lib/`, ninguno fuera de la lista de `-cambios.md`.
- La evidencia del Carpintero es **reproducible byte a byte**: +152 ~1 y 50/50 PNG idénticas en mi snapshot.
- UI-13 se respetó con disciplina: sin vibración, sin tocar `router.dart` (por eso la duración de la ruta queda la de Material) y `fake_api` intacta (R0-4b como residual).
- R0-1 es de una línea y está probado con hit-test a dos escalas. R0-2 usa una sola fuente de tasa para «Mis metas». R0-6 deja la tabla de estados exhaustiva.
- Los asientos del cofre usan el Bs del ledger (`montoBsCts`), que es la cifra más honesta posible, y el orden es el mismo en el núcleo y en la Fake.

## 8 · Condiciones para el APROBADO (doble)
1. **H-01:** restituir `CupertinoPageTransitionsBuilder` en iOS/macOS (y, si se quiere, el atrás predictivo en Android), o que el usuario acepte por escrito la pérdida del gesto.
2. **H-02:** rotular con su fecha el «≈ Bs» de la meta destacada (o usar la tasa de la ruta), con su prueba, o que el usuario lo acepte por escrito.
3. Recomendado antes de la demo (BAJO, no bloquea): H-03 y H-04. Opcionales: H-05 y H-06.
4. Residuales que el usuario debe aceptar por escrito (vienen del cierre §9.3 y siguen igual): **R0-4b** (FakeApi «habría sido» en el rechazo), **C2-06**, **C2-08**, **C2-09**, más N-01/N-02 (INFO).
5. Re-auditoría del diff de corrección en paralelo con Codex.

**Veredicto del Auditor-Claude: APROBADO CON OBSERVACIONES (condicionado a cerrar H-01 y H-02 con arreglo o aceptación escrita).** Confianza alta en lo ejecutado (análisis, pruebas y capturas reproducidas). H-01 y H-04 están verificados en el código, no en un dispositivo.
