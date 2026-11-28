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

---

# Ronda 2 (Fase E) · Re-auditoría de E-1…E-12

| Campo | Valor |
|---|---|
| Auditor | Auditor-Claude (subagente interno, independiente del Carpintero) |
| Fecha | 2026-11-27 |
| Rama / commits | `s3-entrega`: `b36bd99` (base) → `869e586` (CI) → `34a940c` (UI, incluye esta ronda) |
| Paquete | `2026-11-27-ui-libreta-cierre.md` (§5 E-1…E-12, §8) · `2026-11-27-ui-libreta-cambios.md` §8 (Ronda 2) |
| Independencia | **No leí** ninguna sección «Ronda 2» de `2026-11-27-ui-libreta-auditoria-codex.md`. Leí su ronda 1, ya consolidada en el cierre. Durante esta auditoría `git status` mostró ese archivo modificado y no lo abrí |
| **Veredicto ronda 2** | **APROBADO CON OBSERVACIONES (condicionado)**: 0 CRÍTICO, 0 ALTO, **1 MEDIO** (H2-01, arreglo de una línea), 1 BAJO, 6 INFO. Los bloqueantes CL-01 y CL-02 y los MEDIO CL-03…CL-07 quedan **cerrados y verificados ejecutando**. H2-01 es el mismo defecto de CL-04 en una pantalla que E-4 no tocó. Debe cerrarse, o aceptarse por escrito, antes del `APROBADO` doble |

## R2-1 · Contexto leído (Paso 0)

- `CLAUDE.md` (§4, §6 Fase E, §7 Flutter, §8), `AGENTS.md` (§2 checklist, §3 formato y severidades), `DESIGN.md` (Movimiento `:338-347`, token `cifra-condensada` `:64-69`, `day-mark` `:130-134`), `README.md:103`.
- `docs/auditorías/`: `2026-11-27-ui-decisiones.md` (UI-01…UI-13; UI-10 píldora, UI-13 solo visual), `2026-11-27-ui-libreta-plan.md`, `2026-11-27-ui-libreta-cambios.md` (completo, §8 Ronda 2), mi informe de la ronda 1 (este archivo, arriba), `2026-11-27-ui-libreta-auditoria-codex.md` (solo la ronda 1) y `2026-11-27-ui-libreta-cierre.md` (OBSERVADO; CL-01…CL-18, E-1…E-12, R-01…R-05).
- Código abierto (estado de `34a940c`): `app_theme.dart` (`:462-476`, `PasarPagina` `:527-575`), `libreta.dart` (`Lamina` `:36-88`, `EncabezadoFolio` `:223-292`), `cofre_screen.dart` (`:170-185`, `_BloqueEspejo` `:310-360`), `cofre_widgets.dart` (`RutaDelDiaCard` `:80-95`, `MetaCard` `:137-400`), `home_screen.dart` (`_RutaDeHoy` `:403-474`, `_Vinculos` `:478-518`), `login_screen.dart` (`:190-206`, `:305-312`, `:500-570`), `resultado_pago.dart:125-150`, `boton_apartar.dart`, `meta_detalle_screen.dart:280-312`, `cofre_models.dart` (`RutaDelDia` `:50-75`, `cuotaHoy` `:115`), `dinero_widgets.dart`. Pruebas: `libreta_r2_test.dart` (completo), `libreta_ui_test.dart:515-570`, `cofre_ui_test.dart:85-255`, `estados_ui_test.dart:137-156`, `helpers.dart`.
- SDK Flutter 3.47.9 (solo lectura): `material/page_transitions_theme.dart:755-771` (builders por defecto), `material/predictive_back_page_transitions_builder.dart` (delega en `FadeForwardsPageTransitionsBuilder`).
- Bases de comparación: `git show b36bd99:` de `home_screen.dart` (`:409-454`), `cofre_screen.dart` (`:200-232`) y `meta_detalle_screen.dart` (`:291`); mi snapshot de la ronda 1 de Libreta (`…\scratchpad\audit-libreta-claude\app`) y el de la ronda 2 del paquete `ui` (`…\scratchpad\audit-ui-claude-r2\app`).
- Capturas: las 50 de `2026-11-27-ui-evidencias/libreta-r2/` (R2-3 #6-#7 y R2-8).
- **No abierto:** `backend/data/`, `Documentos/` ni ninguna sección «Ronda 2» de Codex. No ejecuté Maven ni toqué `backend/`, porque otro agente trabaja ahí.

## R2-2 · Aislamiento del diff de la ronda 2

Comparé mi snapshot de la ronda 1 con un snapshot nuevo del estado actual (`diff -rq --strip-trailing-cr`). Cambian **exactamente los 11 archivos de `lib/`** que lista `cambios.md` §8.3: 6 de código (`app_theme`, `cofre_screen`, `cofre_widgets`, `home_screen`, `login_screen`, `resultado_pago`) y 5 solo de comentarios (`dinero_widgets`, `cuenta_screen`, `pagar_screen`, `meta_detalle_screen`, `pago_tdc_flow_screen`). En `test/` cambian `cofre_ui_test`, `estados_ui_test` y `libreta_ui_test`, y se añade `libreta_r2_test`. `arnes_capturas.dart`, `capturas_test.dart`, `pubspec.yaml` y `pubspec.lock` no cambian. Los diffs están en `…\scratchpad\audit-libreta-claude-r2\diff-lib.txt` (645 líneas) y `diff-test.txt`. Revisé E-12 línea a línea: solo cambian comentarios.

## R2-3 · Evidencia ejecutada (snapshot propio y nuevo)

Snapshot: `C:\Users\sebas\AppData\Local\Temp\claude\65e6b03abaaf1487\5fb98da3-281d-4361-9afe-a9c17d62f9da\scratchpad\audit-libreta-claude-r2\app` (copia de `mobile/ahorra_mas_app` sin `build/`, `.dart_tool/` ni goldens). Flutter 3.47.9 stable (rev. `c197ca5199`), Windows 11, Git Bash.

| # | Comando (en el snapshot salvo que se indique) | Resultado real |
|---|---|---|
| 1 | `flutter pub get --offline` | Dependencias resueltas sin error. El aviso «2 packages have newer versions incompatible…» es informativo |
| 2 | `flutter analyze` | `No issues found! (ran in 3.1s)` |
| 3 | `flutter test` | `00:14 +190 ~1: All tests passed!`. Coincide con `cambios.md` §8.5. La ronda 1 dio +152 ~1, así que hay **+38** |
| 4 | `flutter test test/widget/libreta_r2_test.dart` | `00:03 +34: All tests passed!` |
| 5 | `flutter test --tags capturas --run-skipped --update-goldens --dart-define=CAPTURAS_DIR=goldens-libreta-r2 test/capturas` | `00:07 +16: All tests passed!`; **0** líneas «AVISO»; 50 PNG |
| 6 | `cmp` de cada PNG contra `docs/auditorías/2026-11-27-ui-evidencias/libreta-r2/` | **50/50 idénticas byte a byte** (`iguales=50 distintas=0`) |
| 7 | `cmp` de `libreta-r2/` contra `libreta/` (ronda 1) | Cambian 17: 01, 03, 05, 06, 11 y 12 (en claro y oscuro), 22, `cofre-texto130`, `inicio-1280`, `inicio-texto130` y `resultado-texto130`. Las otras 33 son idénticas a las que audité en la ronda 1. Revisé a ojo las 17 que cambian |
| 8 | En `C:\dev\Fintech`: `git diff --name-only b36bd99 HEAD -- …/lib/fake …/lib/app/router.dart …/lib/core/money …/lib/core/util '…/lib/features/*/data' '…/lib/features/*/domain' '…/presentation/*_providers.dart' …/pubspec.yaml …/pubspec.lock docs/contrato-api.md docs/contrato-simuladores.md mocks` | **vacío** (UI-13) |
| 9 | `git show --name-only 34a940c`, sin `mobile/ahorra_mas_app` ni `docs/auditorías` | Solo `DESIGN.md` y `README.md`. Ningún archivo de `backend/`, `mocks/` ni contratos. Los dos tests de `backend/` que difieren de `b36bd99` vienen de `869e586` (el commit de CI), fuera de este paquete |
| 10 | Mutaciones propias: cada una se aplicó al snapshot, se ejecutó y se revirtió copiando el archivo del repo. Al final, `diff -rq` entre snapshot y repo no da diferencias en `lib/` ni en `test/` | Ver tabla R2-3.1 |
| 11 | Sonda temporal (prueba en el snapshot, borrada después): escala efectiva del texto de «Gestionar vínculos» | A 1,0×, caja 125,0 = natural 125,0 (factor 1,000). A 1,3×, caja 162,5 = natural 162,5 (factor 1,000). Fila de 320 dp. El texto del botón no se encoge en ninguna de las dos escalas |

### R2-3.1 · Mutaciones: ¿las pruebas nuevas discriminan?

| ID | Mutación | Prueba ejecutada | Resultado |
|---|---|---|---|
| M1 | Quitar `variant: windows` de la prueba de movimiento reducido (`libreta_ui_test.dart:561`) | esa prueba | **Falla**: «Found 4 widgets with type SlideTransition that are ancestors of "hoja nueva"». Son los de la ruta anfitriona en Android, lo que confirma el motivo declarado en §8.4 |
| M2 | `PasarPagina` ignora `disableAnimations` (`app_theme.dart:543`) | la misma prueba, en Windows | **Falla** (4 `SlideTransition`). La prueba sigue midiendo «Pasar página» |
| M3 | iOS → `PasarPagina()` | grupo E-1 | **Fallan** «builders por plataforma» e «iOS: el gesto desde el borde…» |
| M4 | `onTap: null` en la lámina del Espejo (`cofre_screen.dart`) | grupo E-2 | **Falla** «Cofre: título, cifra, frase y aviso…» |
| M5 | `_rotuloTasa` siempre `null` | grupo E-3/E-4 | **Fallan** los casos de 1,0× y 1,3× |
| M6 | Quitar `$rotuloUsd` del «≈ $» del Espejo | grupo E-6 | **Fallan** los 4 casos |
| M7 | `hintStyle` vuelve a alfa 0,55 | «cédula» de `estados_ui_test` | **Fallan** claro y oscuro |
| M8 | Segmento V/E con radio 3 | E-9 | **Falla** |
| M9 | Texto del sellado con estampa sin el «≈ Bs» | `cofre_ui_test.dart` | **Falla** «"Mis metas" en Bs y USD y un solo Sello…» |
| M10 | Tope del botón «Gestionar vínculos» al 30 % de la fila (en vez del 60 %) | grupo E-10 | **Pasa** (+2). Ver H2-04 |

**NO EJECUTADO:**
- Gesto de volver en un iPhone o simulador iOS y atrás predictivo en Android 14+ **en dispositivo**: no hay equipo ni emulador en esta sesión. El gesto de iOS lo cubre la prueba de widget con variante iOS (M3). El de Android solo se verifica por el tipo de builder, que es el mismo de `b36bd99`.
- `flutter run --dart-define=FAKE_API=true`: no hay emulador.
- `backend mvnw test`, simuladores y `scripts/prueba_e2e.py`: fuera de alcance por UI-01. `34a940c` no toca ningún archivo de backend, y la mesa pidió no ejecutar Maven por el trabajo en paralelo en `backend/`.

## R2-4 · Verificación de E-1…E-12 contra su criterio del cierre

| E | Cierra | Estado | Evidencia (verificado en código y ejecutando) |
|---|---|---|---|
| **E-1** | CL-01 (+CL-16) | **Cerrado** | `app_theme.dart:462-476`: Android con `PredictiveBackPageTransitionsBuilder`, iOS y macOS con `CupertinoPageTransitionsBuilder`, y Windows, Linux y Fuchsia con `PasarPagina`. Para Android, iOS y macOS son **los mismos** builders por defecto del SDK que regían en `b36bd99` (`page_transitions_theme.dart:764-770`). Hay prueba unitaria en claro y oscuro. Con variante iOS, un arrastre de 30 px se cancela y uno de 400 px vuelve, con y sin movimiento reducido; M3 la rompe. `DESIGN.md:342` dice «solo web/escritorio…» y el token `day-mark` apunta a `cifra-condensada` (`:133`, `:64-69`). En la web, `defaultTargetPlatform` sigue al SO del navegador: la web de escritorio en Windows conserva «Pasar página» y la web en Android usa el builder del sistema. Es coherente con el aviso del cierre §6 |
| **E-2** | CL-02 | **Cerrado** | Espejo: `Lamina(folio, relleno: zero, onTap: abrir)` envuelve título, cifra, «≈ $», frase y aviso (`cofre_screen.dart:331-358`). El folio es un `Material` transparente con `InkWell` (`libreta.dart:67-71`), así que no cambia nada visual. Ruta de hoy: `Lamina(folio, onTap: go('/cofre/meta/…'))` cubre texto, guía, botón e «y N más» (`home_screen.dart:409-472`), igual que `b36bd99:409-454`. En la prueba E-2, cada toque abre el Espejo y un solo «Atrás» vuelve. En Inicio, texto, cifra y aire abren la meta, el botón aparta sin navegar e «y 1 más» va al Cofre. M4 la rompe |
| **E-3** | CL-03 | **Cerrado** (ver H2-02, BAJO) | `cofre_widgets.dart:177-182`, `:324-349`, `:392-397`: en la meta destacada, la fila «≈ Bs … de ≈ Bs …» termina con «a tasa BCV 27 nov» (key `meta-bs-tasa-<id>`), y el sellado también lo lleva. «Mis metas» no cambia y R0-2 sigue en verde. La prueba usa la Ruta a 490,00 (24 nov) y la vista a 498,73 (27 nov), a 1,0× y 1,3×; M5 la rompe. Capturas `05-cofre-*` y `cofre-texto130` |
| **E-4** | CL-04 | **Cerrado en el Cofre y en la tarjeta de la Ruta. Abierto en el Detalle de meta (H2-01, MEDIO)** | `cofre_screen.dart:175-184` y `cofre_widgets.dart:84-92`: «a tasa BCV fijada para la cuota (498,73 Bs/USD)» y «Cuota del 27 nov…». Pruebas `cofre_ui_test.dart:96-140` y `libreta_r2_test.dart:285-289`. **Pero** `meta_detalle_screen.dart:284-309` sigue escribiendo «≈ Bs 56.057,49 a tasa BCV 498,73 Bs/USD (27 nov)» con `fechaTasa = meta.cuotaHoy?.fecha`, que es la fecha del periodo. Sale justo encima de la línea ya corregida (`06-meta-detalle-claro.png`) |
| **E-5** | CL-05 | **Cerrado** | Con estampa: «≈ Bs 24.936,61 sellados» (más el rótulo en la destacada), en Tinta Gris bajo el nombre y la estampa. Sin estampa: «$10,00 sellado (≈ Bs 4.987,32)». Las dos ramas usan la misma `ValueKey('meta-sellado-<id>')`, pero son excluyentes (`conSello` / `!conSello`, `cofre_widgets.dart:200`, `:218`), así que no hay clave duplicada. Sin tasa no hay par. La prueba con dos metas selladas exige 2 textos, ninguno en `c.sello`, y un `SelloRectangular`; también hay caso sin tasa. M9 la rompe. Capturas 05 y 22 |
| **E-6** | CL-06 | **Cerrado** | `cofre_screen.dart:322-326`: «≈ $4,99 a tasa BCV <fecha de `tasaFin`>», o «… de cierre del mes» sin esa fecha; nunca «vigente». 4 casos (con y sin cierre, a 1,0× y 1,3×); M6 los rompe |
| **E-7** | CL-07 | **Cerrado** | `login_screen.dart:566-568`, alfa 0,80. La prueba compone el alfa sobre `superficie` en claro y oscuro y exige ≥ 4,5:1; M7 la rompe |
| **E-8** | CL-09 | **Cerrado** (ver H2-05, INFO) | El paso 1 suma `paddingOf(context).bottom` al relleno inferior (`:195-205`) y el paso 2 usa `ListView(padding: only(bottom: …))` (`:309-310`). No cambian `_continuar`, `_entrar` ni `PopScope`. La prueba simula una barra de 48 dp. El Carpintero declara la mutación; yo no la repetí |
| **E-9** | CL-10 | **Cerrado** | Contenedor con `circular(24)` (alto 48) y segmento con `circular(22)` (alto 44): píldora. Verificados la semántica `button`/`selected` y el cambio V↔E; M8 la rompe. Capturas 01 |
| **E-10** | CL-11 | **Cerrado** (ver H2-04, INFO) | `home_screen.dart:493-517`. «Gestionar vínculos» queda en una línea y a la derecha a 1,0× y 1,3× (capturas 03, `inicio-texto130`, `inicio-1280`), y la sonda confirma que el texto no se encoge en esas escalas. El desvío (tope del 60 % en vez de `OverflowBar`) está justificado: con `OverflowBar` la cuenta de vínculos se alineaba a la derecha |
| **E-11** | CL-12 | **Cerrado** | `resultado_pago.dart:130-146` (`Wrap spaceBetween`). 18 casos (9 estados × 2 escalas) con el rótulo en una línea y una sola estampa. En las capturas 11, 12 y `resultado-texto130` el rótulo ya no se parte |
| **E-12** | CL-14 | **Cerrado** | Solo comentarios (diff revisado). Los dos «del día» que quedan (`cofre_screen.dart:215`, `espejo_screen.dart:203`) hablan de la tasa del aporte (ledger), y eso es correcto |

**Desvíos declarados (§8.2 y §8.4):**
- **`libreta_ui_test.dart:532-561` (variante Windows): es legítimo y no esconde nada.** M1 muestra que en Android la aserción `ancestor(SlideTransition)` encontraba los 4 `SlideTransition` de la **ruta anfitriona** (`FadeForwardsPageTransitionsBuilder`, que vuelve a regir en Android como en `b36bd99`), no los de `PasarPagina`. M2 muestra que en Windows la prueba sigue fallando si `PasarPagina` deja de respetar el movimiento reducido. La prueba ya no dice nada sobre Android con movimiento reducido, pero eso ahora lo resuelve el builder del SDK, el mismo de la base, y no el código de la app. Hay una mejora opcional en H2-03.
- **`cofre_ui_test.dart:96-100` es más estricta.** Antes exigía el texto viejo. Ahora exige el origen de la tasa, la fecha como periodo y `findsNothing` de «Bs/USD (27 nov)», y añade un caso con lunes 24 nov y otro sin fecha. Ninguna otra aserción existente cambió (`diff-test.txt`).
- Llevar E-3 y E-5 a filas propias y partir la Ruta en dos líneas está justificado: evita el corte «Bs/ USD» y mantiene «Espejo de Impacto» en el primer viewport para `recorrido_test.dart:73`. El costo a 1,3× queda en H2-02.

## R2-5 · Tabla de hallazgos (ronda 2)

| ID | Sev. | Archivo:línea | Regla | Resumen |
|---|---|---|---|---|
| H2-01 | **MEDIO** | `lib/features/cofre/presentation/meta_detalle_screen.dart:284-285`, `:306-309` | R-07 (tasa fechada), criterio de E-4 / CL-04 | El Detalle de meta presenta la **fecha del periodo** de la cuota (`cuotaHoy.fecha`) como fecha de la tasa: «a tasa BCV 498,73 Bs/USD (27 nov)». Es el mismo defecto de CL-04, en un archivo que E-4 no tocó, y la verificación `grep "Bs/USD ("` no lo detecta |
| H2-02 | BAJO | `lib/features/cofre/presentation/widgets/cofre_widgets.dart:324-349` | Calidad visual / texto grande (familia C2-06, R4) | A 1,3×, compartir fila con el rótulo encoge las cifras «≈ Bs … de ≈ Bs …» a ≈ 0,97 de su tamaño a 1,0× (368 px de ancho, frente a 448 px en la ronda 1). A 1,0×, el rótulo queda alineado bajo «15 mar 2027» y puede leerse como parte de la columna de la fecha |
| H2-03 | INFO | `test/widget/libreta_ui_test.dart:541-561` | Robustez de la prueba | La variante Windows es correcta, pero la aserción sigue dependiendo de la ruta anfitriona. Conviene limitarla al subárbol que construye `PasarPagina` |
| H2-04 | INFO | `home_screen.dart:503-513`; `test/widget/libreta_r2_test.dart:384-397` | Robustez de la prueba | La prueba E-10 no detecta que el `FittedBox` encoja el texto: M10, con tope al 30 %, pasa. Hoy no se encoge a 1,0× ni a 1,3× (sonda), pero sí lo haría con escalas mayores (R4) |
| H2-05 | INFO | `login_screen.dart:195-205`, `:309-310` | Inserciones del sistema | Se restauró el borde inferior, que es lo que pedía E-8. El `SafeArea` de la base también cubría izquierda y derecha (muesca en horizontal). No afecta a la demo en vertical |
| H2-06 | INFO | `cofre_screen.dart:331-339`; `home_screen.dart:409-461`; `boton_apartar.dart:59` | Accesibilidad / paridad con la base | Hay `InkWell` anidados con la misma acción (folio y encabezado del Espejo), así que el lector de pantalla anuncia dos botones. Mientras `BotonApartarCuota` está ocupado (`onPressed: null`), un toque sobre él cae en la lámina y abre la meta. Las dos cosas son **iguales que en `b36bd99:409-454`**: no hay regresión |
| H2-07 | INFO | `login_screen.dart:563-568` | UX | Al 80 %, el ejemplo «12.345.678» se parece mucho a un valor escrito, y además coincide con la cédula demo. No cambia el comportamiento (la validación sigue igual) |
| H2-08 | INFO | `cofre_widgets.dart:350`, `:442`; `resultado_pago.dart:130-146` | Coherencia visual | «a tasa BCV 27 nov» aparece dos veces en la meta destacada (N-05, ya declarado). En el talón a 1,0×, la estampa va al lado del rótulo con PAGADO y debajo con RECHAZADO o EN PROCESO, así que la cabecera cambia de forma según el estado. Es aceptable y viene de E-11 |

## R2-6 · Detalle por hallazgo

### H2-01 · MEDIO · Detalle de meta: la fecha del periodo aparece como fecha de la tasa
- **Evidencia (verificada en código y en captura):** `meta_detalle_screen.dart:284` hace `final tasa = meta.cuotaHoy?.tasaValorBsX10000;` y `:285` hace `final fechaTasa = meta.cuotaHoy?.fecha;`. `cuotaHoy` es un `RutaDelDia` (`cofre_models.dart:115`), y su `fecha` es el **inicio del periodo** de la cuota (contrato `:147-150`, lo mismo que el cierre verificó para CL-04). Las líneas `:306-309` arman `'≈ Bs … a tasa BCV ${Dinero.tasa(tasa)}' '${fechaTasa == null ? '' : ' (${Fechas.libreta(fechaTasa)})'}'`. Es justo la forma «valor de la tasa + (fecha)» que E-4 quitó del Cofre. En `06-meta-detalle-claro.png` y `-oscuro.png` se lee «≈ Bs 56.057,49 a tasa BCV 498,73 Bs/USD (27 nov)» y, dos renglones más abajo, la línea ya corregida «Cuota del 27 nov: … a tasa BCV fijada para la cuota (498,73 Bs/USD)». La misma vista rotula la misma tasa de dos maneras.
- **Origen:** no existía en `b36bd99` (`:291`, sin fecha). Entró con el paquete `2026-11-27-ui`: está en mi snapshot `audit-ui-claude-r2` y en el de la ronda 1 de Libreta, así que forma parte de `34a940c`. Ni Codex ni yo lo vimos en la ronda 1; yo revisé la captura 06 de esa ronda y no lo advertí. E-4 solo tocó `cofre_screen` y `cofre_widgets`, aunque su criterio es general: «Ningún texto atribuye a la tasa una fecha que es del periodo».
- **Por qué la verificación no lo detecta:** `grep -rn "Bs/USD (" lib` busca el texto literal, pero aquí «Bs/USD» sale de `Dinero.tasa()` y « (» es otro literal. Lo mismo pasa con las aserciones `findsNothing` de `libreta_r2_test.dart:288-289`, que además solo se ejecutan en el Cofre.
- **Escenario:** una meta semanal, el miércoles 26 nov. El detalle diría «a tasa BCV 490,00 Bs/USD (24 nov)», como si el BCV hubiera publicado esa tasa el 24, cuando en realidad es la tasa fijada el lunes para la cuota. En la meta diaria de la demo la fecha y el valor coinciden, por eso es MEDIO y no ALTO (el mismo criterio que se aplicó a CL-04).
- **Recomendación (solo texto, una línea, cumple UI-13):** escribir `'≈ ${Dinero.bs(…)} a tasa BCV fijada para la cuota (${Dinero.tasa(tasa)})'` y quitar el paréntesis con la fecha, porque la línea de la cuota que va debajo ya dice «Cuota del …». Actualizar el comentario de `:293`. Conviene también cambiar la verificación por algo que no dependa de cómo se concatena el texto, por ejemplo `grep -rnE 'Fechas\.libreta\((fechaTasa|r\.fecha|ruta\.fecha)' lib` o, mejor aún, la prueba siguiente.
- **Test sugerido:** abrir el Detalle de meta (`/cofre/meta/1`) con `metaProvider` sobrescrito para que `cuotaHoy.fecha` sea el lunes 24 nov y la vista sea del 27 nov. Comprobar que `find.textContaining(RegExp(r'Bs/USD \(\d'))` da `findsNothing`, que `find.textContaining('fijada para la cuota')` encuentra al menos uno y que `find.textContaining('Cuota del 24 nov')` encuentra uno. Conviene usar esa misma `RegExp` en la prueba E-3/E-4 del Cofre en lugar de los dos literales.

### H2-02 · BAJO · Rótulo de la meta destacada: tamaño a 1,3× y lectura a 1,0×
- **Evidencia:** en el `cofre-texto130.png` de la ronda 1 (`libreta/`), la línea «≈ Bs 56.057,49 de ≈ Bs 149.619,63» ocupaba de x=40 a x=488 a 1,3×. En `libreta-r2/` ocupa de 40 a 408, porque el `Expanded(FittedBox)` comparte la fila con el rótulo, que no se encoge. Así, a 1,3× las cifras en Bs salen **más pequeñas que a 1,0×**, donde ocupan de 40 a 420 (`05-cofre-claro.png`). El Carpintero lo declara («≈ el tamaño de 1,0×») y el texto sigue legible. A 1,0×, el rótulo va alineado a la derecha justo bajo «15 mar 2027», y se lee como «15 mar 2027 / a tasa BCV 27 nov».
- **Recomendación (puede ir a R4 junto con C2-06):** poner el rótulo pegado al Bs y dejar que baje a la línea siguiente, alineado a la izquierda, solo cuando no quepa. Por ejemplo, un `Wrap` con el texto Bs sin `FittedBox` y el rótulo como segundo hijo. Así no se añade altura a 1,0× ni se encogen las cifras a 1,3×. Si se toca, revisar `recorrido_test.dart:73` (N-06).
- **Test sugerido:** a 1,3×, el `RenderParagraph` de `meta-bs-<id>` debe dibujarse a una escala efectiva de al menos 1,0, es decir, (ancho de la caja del `FittedBox` / ancho intrínseco del texto) × 1,3 ≥ 1,0.

### H2-03 · INFO · Prueba de movimiento reducido
La variante es legítima (M1, M2). Para que la prueba no dependa de la plataforma anfitriona, conviene limitar la búsqueda a lo que construye `PasarPagina`: envolver el resultado de `buildTransitions` en un `KeyedSubtree(key: k)` y exigir que `find.descendant(of: find.byKey(k), matching: find.byType(SlideTransition))` dé `findsNothing`. Así se puede quitar la variante.

### H2-04 · INFO · E-10 no detecta el encogimiento
Añadir a la prueba E-10, a 1,0× y 1,3×, que `tester.getSize(fittedBox).width` sea aproximadamente `RenderParagraph.getMaxIntrinsicWidth` (factor 1,0). Con eso, M10 fallaría.

### H2-05 · INFO · Inserciones laterales del ingreso
Si en R4 se habilita la orientación horizontal, aplicar también `MediaQuery.paddingOf(context)` a `left` y `right` del contenido. La tapa puede seguir a sangre.

### H2-06 · INFO · Gestos anidados
Es opcional. El `InkWell` del `EncabezadoFolio` podría llevar `ExcludeSemantics` o `Semantics(button: false)` cuando lo envuelve una lámina con la misma acción, y el toque sobre el botón ocupado se podría absorber con un `AbsorbPointer`. Ninguna de las dos cosas es una regresión frente a la base y ambas cambiarían comportamiento, así que corresponden a un ciclo que no esté bajo UI-13.

### H2-07 y H2-08 · INFO
Para que el ejemplo no se lea como un valor escrito, se puede cambiar su texto («Ej.: 12.345.678») sin bajar el contraste, en un ciclo de textos. N-05 y la forma de la cabecera del talón quedan a criterio del Líder.

## R2-7 · Reglas de negocio, UI-13 y UI-10 (ronda 2)

- **UI-13:** el diff está vacío en las rutas protegidas (R2-3 #8 y #9). Todo lo que cambia en esta ronda es presentación: textos, `Lamina(folio)` alrededor de bloques que en la base ya eran tocables, los builders de transición de la base en Android, iOS y macOS, el relleno inferior y los radios. No cambió ningún provider, ruta, destino de navegación, `ValueKey` existente, la FakeApi ni ningún DTO. La única afordancia «nueva» frente a la ronda 1 es la que E-2 restaura de la base.
- **UI-10:** el selector V/E ya es una píldora (E-9). El resto de botones sigue con `StadiumBorder`; esta ronda no los toca.
- **R-01:** no hay aritmética nueva. Los Bs nuevos usan `Dinero.usdABs` con `valorBsX10000` entero (`_bs`), y el «≈ $» del Espejo viene del contrato (`perdidaEvitadaUsdCts`). No hay ningún `double` nuevo en dinero.
- **es-VE:** correcto en todas las capturas revisadas («Bs 24.936,61», «$4,99», «498,73 Bs/USD»).
- **Dos Monedas con tasa y fecha:** se cumple en el Cofre (E-3, E-5, E-6) y en el sellado. No se cumple en el Detalle de meta (H2-01).
- **Un Sello:** sigue habiendo un solo `SelloRectangular` por vista, y el texto del sellado va en Tinta Gris (prueba E-5, M9).
- **Sin rojo** en colchón ni sello: nada cambió (capturas 05 y 07).
- **Disclaimers:** el bloque del Espejo en el Cofre conserva `AvisoSimulacion.textoBase`, y ahora ese aviso también es tocable. El aviso duplicado del Espejo sigue como R-03.

## R2-8 · Calidad visual (las 17 capturas que cambian, revisadas a ojo)

- `05-cofre-claro/oscuro`: el sellado lleva su par en Bs y su rótulo; la Ruta muestra la tasa entera en una línea y el periodo en otra; el Espejo dice «≈ $4,99 a tasa BCV 27 nov». «Espejo de Impacto» sigue en el primer viewport. No hay cortes. Queda la observación H2-02 (rótulo bajo la fecha).
- `cofre-texto130`: la estampa baja (R0-5), «(498,73 Bs/USD)» va entero en su línea y no hay desbordes. Las cifras en Bs salen reducidas (H2-02). «Cofre Pro…» es N-01, heredado.
- `03-inicio-claro/oscuro`, `inicio-texto130`, `inicio-1280`: «Gestionar vínculos» va en una línea y a la derecha; a 1,3× es la cuenta de vínculos la que se parte. «Tasa BCV 27 / nov» partido a 1,3× es el heredado C-04/C2-06.
- `01-login-cedula-claro/oscuro`: V/E en píldora y ejemplo legible (H2-07).
- `11` y `12` (claro y oscuro) y `resultado-texto130`: el rótulo del talón va en una línea. Con estampas anchas o a 1,3×, la estampa baja a la izquierda sin chocar con el título (H2-08). «habría sido» es R-01 y «origen..» es N-02, ambos heredados.
- `22-meta-pausada-sellada-texto130`: «≈ Bs 24.936,61 sellados» va bajo la estampa. El rótulo de la tasa lo lleva el encabezado «Mis metas», porque esta meta no es la destacada. Correcto.
- `06-meta-detalle-claro/oscuro`: la línea de la cuota está corregida, pero la línea de arriba conserva el defecto **H2-01**.
- Las otras 33 capturas son idénticas byte a byte a las de la ronda 1 (R2-3 #7), que ya revisé.

## R2-9 · Lo que está bien (breve)

- La evidencia del Carpintero se reproduce **byte a byte**: `+190 ~1`, `+34` y 50/50 PNG idénticas.
- E-1 devuelve exactamente los builders del SDK que regían en la base, y el gesto de iOS queda probado con cancelación y regreso, también con movimiento reducido.
- Las pruebas nuevas **discriminan**: 9 de mis 10 mutaciones rompen la prueba que les corresponde. La única excepción es la de H2-04.
- El desvío de la prueba de movimiento reducido está bien declarado y es correcto. La única aserción existente que se modificó (`cofre_ui_test.dart:96`) quedó más estricta.
- UI-13 se respetó con disciplina: el diff está vacío en FakeApi, router, providers, data, domain, money, pubspec y contrato.

## R2-10 · Condiciones para el APROBADO (doble)

1. **H2-01 (MEDIO):** quitar la fecha del periodo del rótulo de la tasa en `meta_detalle_screen.dart:306-309` («fijada para la cuota», como en E-4) y añadir la prueba sugerida (`RegExp(r'Bs/USD \(\d')` con `findsNothing` en el Detalle y en el Cofre). La alternativa es que el usuario lo acepte por escrito. Es un cambio de una línea, solo de texto.
2. **H2-02 (BAJO):** arreglarlo o pasarlo a R4 junto con C2-06, con la aceptación del usuario.
3. Los INFO (H2-03…H2-08) no bloquean.
4. Siguen pendientes de aceptación escrita los residuales del cierre: R-01…R-04, C2-06, C2-08, C2-09, N-01, N-02 y N-04…N-06.
5. Si se aplica la corrección de H2-01, basta con que los dos auditores re-verifiquen ese diff de una línea y su prueba.

**Veredicto del Auditor-Claude (ronda 2): APROBADO CON OBSERVACIONES (condicionado a cerrar H2-01 con arreglo o aceptación escrita).** Los bloqueantes CL-01 y CL-02 están cerrados y verificados ejecutando. Mi confianza en lo ejecutado es alta: análisis, suite completa, 10 mutaciones y 50/50 capturas. Los gestos de plataforma están verificados con pruebas de widget y en el código del SDK, no en un dispositivo.

---

# Ronda 3 · Re-auditoría de UI-14/H-09, H2-01, H-10 y H2-04 (y barrido UI-13 del diff acumulado)

| Campo | Valor |
|---|---|
| Auditor | Auditor-Claude (subagente interno, independiente del Carpintero) |
| Fecha | 2026-11-27 |
| Rama / base | `s3-entrega`, HEAD `34a940c` + cambios sin commit de la ronda 3 (5 archivos de `lib/`, 3 de `test/` modificados, `test/widget/libreta_r3_test.dart` nuevo, `README.md:103`). Base de comparación: `b36bd99`. Los cambios sin commit de `backend/` (paquete R-02) quedan fuera |
| Paquete | `2026-11-27-ui-decisiones.md` (UI-13, UI-14, UI-15) · `2026-11-27-ui-libreta-cierre.md` · `2026-11-27-ui-libreta-cambios.md` §9 |
| Independencia | **No leí** ninguna sección «Ronda 3» de `-auditoria-codex.md`. Leí solo sus rondas 1 y 2 (ya consolidadas); al leerlo, `grep -i "ronda 3"` sobre ese archivo no dio coincidencias |
| **Veredicto ronda 3** | **RECHAZADO** (1 ALTO, 0 MEDIO, 1 BAJO residual, 3 INFO). Las cuatro correcciones pedidas (UI-14/H-09, H2-01, H-10, H2-04) están **cerradas y verificadas ejecutando**. El ALTO es nuevo, pero viene de la ronda 1 (`34a940c`): el barrido UI-13 del punto (6) encontró un **área tocable perdida** en el resumen de la Racha del Cofre (`RachaResumen`). Es la misma clase de defecto que CL-02, que el cierre consolidó como ALTO. El arreglo es de presentación y de pocas líneas |

## R3-1 · Contexto leído (Paso 0)

- `CLAUDE.md` (§4, §6, §7 Flutter, §8), `AGENTS.md` (§2 checklist, §3 formato y severidades), `DESIGN.md` (no cambió en esta ronda).
- `docs/auditorías/`: `2026-11-27-ui-decisiones.md` (UI-13 solo visual; UI-14 quitar las 4 acciones de los vacíos; UI-15 modo autónomo), `2026-11-27-ui-libreta-cierre.md` (CL-01…CL-18, §4(b) criterio de áreas tocables, §7 «misma área tocable que la base»), `2026-11-27-ui-libreta-cambios.md` §9 completo, mis rondas 1 y 2 (este archivo) y las rondas 1 y 2 de Codex.
- Código (worktree): `pagar_screen.dart`, `puntos_screen.dart`, `consentimientos_screen.dart`, `meta_detalle_screen.dart:280-315`, `cofre_screen.dart` (`_BloqueRacha` `:193-210`, `_AsientosCofre`/`_AsientoAporte` `:214-310`, `_BloqueEspejo`), `cofre_widgets.dart` (`MetaCard` `:225-240`, `RachaResumen` `:412-440`), `home_screen.dart` (`_RutaDeHoy` `:376-420`, `_Vinculos` `:495-515`), `grafico_posicion.dart:520-541`, `libreta.dart` (`Lamina`, `EncabezadoFolio`, `Asiento`), `comunes.dart` (`EstadoVacio` `:146-210`), `cuenta_screen.dart`, `ajustes_screen.dart`, `login_screen.dart`.
- Base: `git show b36bd99:` de `pagar_screen.dart` (`:39-50`), `puntos_screen.dart` (`:123-124`, `:242-243`), `consentimientos_screen.dart` (`:43-44`, `:58`), `cofre_widgets.dart` (`RachaResumen` `:251-292`), `home_screen.dart` (`:395-412`), `grafico_posicion.dart` (`:485-520`), `cofre_screen.dart` y `meta_detalle_screen.dart`.
- Pruebas: `libreta_r3_test.dart` (completo) y los diffs de `cofre_ui_test.dart`, `libreta_r2_test.dart` y `capturas_test.dart`.
- Capturas: `docs/auditorías/2026-11-27-ui-evidencias/libreta-r3/` (05, 06, 24, 25, 26, 27 y 28 revisadas a ojo; las 19 comparadas con `cmp`).
- **No abierto:** `backend/` (ni ejecuté Maven), `backend/data/`, `Documentos/` ni ninguna sección «Ronda 3» de Codex.

## R3-2 · Evidencia ejecutada (snapshot propio y nuevo)

Snapshot: `C:\Users\sebas\AppData\Local\Temp\claude\65e6b03abaaf1487\5fb98da3-281d-4361-9afe-a9c17d62f9da\scratchpad\audit-libreta-claude-r3\app` (copia de `mobile/ahorra_mas_app` del worktree, sin `build/`, `.dart_tool/` ni goldens). Flutter 3.47.9 stable (rev. `c197ca5199`), Windows 11, Git Bash. Base para la sonda: `…\audit-libreta-claude-r3\base\mobile\ahorra_mas_app` (`git archive b36bd99`).

| # | Comando | Resultado real |
|---|---|---|
| 1 | `flutter pub get --offline` | `Got dependencies!` (aviso informativo «2 packages have newer versions incompatible…») |
| 2 | `flutter analyze` | `No issues found! (ran in 2.9s)` |
| 3 | `flutter test` | `00:12 +195 ~1: All tests passed!` (coincide con `cambios.md` §9.5; ronda 2: +190 ~1) |
| 4 | `flutter test test/widget/libreta_r3_test.dart` | `00:02 +5: All tests passed!` |
| 5 | `flutter test test/widget/libreta_r2_test.dart` | `00:04 +34: All tests passed!` |
| 6 | `flutter test test/widget/cofre_ui_test.dart` | `00:04 +18: All tests passed!` |
| 7 | `flutter test --tags capturas --run-skipped --update-goldens --dart-define=CAPTURAS_DIR=goldens-libreta-r3 test/capturas` | `00:08 +17: All tests passed!`; **0** líneas «AVISO»; 55 PNG |
| 8 | `cmp` de las 19 PNG de `libreta-r3/` contra las mías | **19/19 idénticas byte a byte** |
| 9 | `cmp` de mis 55 PNG contra `libreta-r2/` | 48 idénticas; distintas solo `06-meta-detalle-claro/oscuro`; nuevas 24…28. Coincide con §9.5 |
| 10 | En `C:\dev\Fintech\mobile\ahorra_mas_app`: `git diff --name-only b36bd99 -- lib/fake lib/app/router.dart lib/core/money lib/core/di lib/core/util 'lib/features/*/data' 'lib/features/*/domain' 'lib/features/*/presentation/*_providers.dart' pubspec.yaml pubspec.lock ../../docs/contrato-api.md ../../docs/contrato-simuladores.md ../../mocks` | **vacío** (UI-13, worktree incluido) |
| 11 | `git diff --name-only HEAD -- mobile/ahorra_mas_app` + archivos no rastreados | Exactamente los 8 archivos y la prueba nueva de `cambios.md` §9.3. `git diff --check` limpio |
| 12 | Barrido UI-13 (R3-5): en los 26 archivos de `lib/` que cambian, conteo por archivo en `b36bd99` y en el worktree de `onTap/onPressed/InkWell/GestureDetector/context.push|go|pop/Navigator/animateTo/alAccionar/alReintentar/showDialog/showModalBottomSheet/iniciarVinculacion/ref.invalidate/PopScope/…`, más un segundo conteo de botones, `ListTile`, `Semantics` y `TextField` | 10 archivos con diferencias, revisadas una a una (tabla R3-5) |
| 13 | Sonda temporal (prueba en el snapshot, borrada después): en el Cofre, tocar «16 días de racha» y tocar «1 colchón libre», y contar `RachaScreen` | **Worktree:** encabezado ⇒ 1, colchones ⇒ **0**. **Base `b36bd99`** (la misma sonda): encabezado ⇒ 1, colchones ⇒ **1**. Ver H3-01 |
| 14 | Mutaciones propias (cada una se aplicó al snapshot, se ejecutó y se revirtió copiando desde el repo; al final, `diff -rq --strip-trailing-cr` entre snapshot y repo no da diferencias en `lib/` ni `test/`) | Tabla R3-2.1 |

### R3-2.1 · Mutaciones: ¿las pruebas de la ronda 3 discriminan?

| ID | Mutación | Prueba | Resultado |
|---|---|---|---|
| M10 | Tope de «Gestionar vínculos» al 30 % (`home_screen.dart`, `l.maxWidth * 0.3`) | grupo E-10 de `libreta_r2_test.dart` | **Falla** `+0 -2` (factor real 0,418 a 1,3×). H2-04 cerrado |
| M11a | Detalle: volver a añadir « (24 nov)» tras «(490,00 Bs/USD)», con espacio normal | `libreta_r3_test.dart` + `cofre_ui_test.dart` | **Falla** `+21 -2` |
| M11b | Igual, pero unido con espacio duro (`\u00A0(…)`), que la `RegExp(r'Bs/USD \(\d')` no detecta | ídem | **Falla** `+21 -2` (lo atrapan el texto exacto de `libreta_r3_test.dart:188-192` y el `endsWith` de `cofre_ui_test.dart:430-431`) |
| M12 | Asiento sin Bs: volver a un «≈ Bs …» calculado a una tasa | `libreta_r3_test.dart` | **Falla** `+4 -1` (H-10) |
| M13 | Vacío de canjes: añadir un `GestureDetector(onTap)` con el texto «Explorar» **fuera** del `EstadoVacio`, dentro del mismo `ListView` | grupo UI-14 | **Pasa** (`+1`). Ver H3-02 (INFO) |

**NO EJECUTADO:**
- `flutter run --dart-define=FAKE_API=true` en emulador o dispositivo: no hay emulador en esta sesión.
- `backend mvnw test`, simuladores y `scripts/prueba_e2e.py`: fuera de alcance (UI-01). La mesa prohibió ejecutar Maven porque otro paquete (R-02) trabaja en `backend/`. La ronda 3 no toca ningún archivo de `backend/`, `mocks/` ni contratos (R3-2 #10 y #11).

## R3-3 · Verificación de las correcciones pedidas

| Punto | Estado | Evidencia |
|---|---|---|
| **(1) UI-14 / H-09** | **Cerrado** | Las 4 acciones ya no existen: `grep -rn "alAccionar" lib` solo encuentra la definición en `comunes.dart:153-193`, y ninguna pantalla pasa `accion`/`alAccionar` (`pagar_screen.dart:66-72`, `puntos_screen.dart:125-135` y `:255-264`, `consentimientos_screen.dart:69-77`). Frente a `b36bd99`, los 4 vacíos de la base eran solo texto (`pagar_screen.dart:43-50`, `Lamina(ListTile)` sin `onTap`; `puntos_screen.dart:124` y `:243`, `Center(Text)`; `consentimientos_screen.dart:58`, `Center(Text)`). Hoy son `EstadoVacio` sin botón ni `InkWell` (prueba `_vacioSinAccion`). Los accesos originales siguen intactos: el FAB «Vincular» llama a `iniciarVinculacion` (`consentimientos_screen.dart:54-55` = base `:43-44`), «Gestionar vínculos» de Inicio abre `/inicio/consentimientos` (`home_screen.dart:507` = base `:489`), y siguen las pestañas de Puntos y la barra de navegación. En las capturas 24-27 se ven icono, título y texto, sin botón. Retirar el `import go_router` de `puntos_screen.dart` deja el archivo como en la base. Que `EstadoVacio` conserve los parámetros opcionales sin uso es aceptable: es un componente genérico y no genera ninguna interacción |
| **(2) H2-01** | **Cerrado** | `meta_detalle_screen.dart:308-313`: «≈ Bs … a tasa BCV fijada para la cuota (498,73 Bs/USD)», sin fecha; se retiró `fechaTasa`. La fecha del periodo queda como «Cuota del 27 nov» en la tarjeta de la Ruta (en la captura 06, las dos líneas rotulan la misma tasa del mismo modo). Las 2 aserciones reescritas son `cofre_ui_test.dart:265-267` y `:430-433`. Antes **exigían el defecto** («(27 nov)» con `findsWidgets`). Ahora exigen el origen de la tasa y la fecha como periodo, y prohíben `Bs/USD (\d`. Además, `:430-431` fija con `endsWith` el final exacto de la línea del encabezado, y `libreta_r3_test.dart:187-192` fija el texto completo con una cuota del lunes 24 nov a 490,00 (vista del 27 nov), que es el escenario donde la fecha del periodo y la de la tasa divergen. Son más estrictas y no esconden nada: M11a y M11b (incluso con espacio duro) las rompen. Hay una observación menor en H3-03 |
| **(3) H-10** | **Cerrado** | `cofre_screen.dart:281` y `:296-299`: con `montoBsCts` nulo, la cifra secundaria es «Bs al aportar no disponible»; con el Bs del ledger no cambia nada. Se retiró el parámetro `tasa`, que solo servía para ese equivalente (`:96`, `:253`), y `flutter analyze` sigue limpio. La prueba usa una fila nula y una fila de control a 300,00 Bs/USD (distinta del equivalente vigente); M12 la rompe. En la captura 28 se lee «$10,00 / Bs al aportar no disponible» y «$10,00 / Bs 3.000,00», sin encogimiento. Es solo la presentación de un dato ausente y no inventa ningún monto (R-01, R-07) |
| **(4) H2-04** | **Cerrado** | `libreta_r2_test.dart:395-399` exige que la caja del `FittedBox` dividida por el ancho natural del `RenderParagraph` sea 1,0 ± 0,001, a 1,0× y 1,3×. `RenderFittedBox` maqueta al hijo sin restricciones, así que el tamaño del hijo es el natural y la razón mide la escala efectiva. M10 la rompe (0,418); sin mutación pasa |
| **(5) H2-02 como residual BAJO** | **Justificado** | Verificado en `05-cofre-claro.png` (idéntica a la de `libreta-r2/`): «a tasa BCV 27 nov» sigue bajo «15 mar 2027» a 1,0×, y a 1,3× las cifras en Bs se reducen. No viola ninguna regla: el par Bs/USD lleva su rótulo de tasa y fecha en la misma fila (Dos Monedas se cumple) y se lee bien. El arreglo propuesto (`Wrap`) obliga a reescribir la aserción «misma fila» de E-3 y pone en riesgo `recorrido_test.dart:73` (N-06). Es calidad visual, no comportamiento: BAJO, residual para R4 junto con C2-06, pendiente de que el usuario lo acepte (bajo UI-15, la mesa lo registra como M-xx) |
| **(7) Capturas `libreta-r3/`** | **Conformes** | 19/19 reproducidas byte a byte. Revisé a ojo 05, 06, 24, 25, 26, 27 y 28: sin cortes nuevos, sin rojo en colchón ni sello, un solo sello por vista y formato es-VE correcto («Bs 3.000,00», «498,73 Bs/USD»). En la 06 la tasa baja entera gracias al espacio duro. En la 25 se ven «Tasa BCV 27 nov» y el «≈ $30,08» del historial con su rótulo de tasa vigente (heredado de R0-3). La pestaña «Recompensa…» recortada en la 26 y la 27 es N-07: preexistente e idéntica a `13-puntos-claro.png` |

## R3-4 · Tabla de hallazgos (ronda 3)

| ID | Sev. | Archivo:línea | Regla | Resumen |
|---|---|---|---|---|
| **H3-01** | **ALTO** | `mobile/ahorra_mas_app/lib/features/cofre/presentation/widgets/cofre_widgets.dart:412-440` (`RachaResumen`); uso en `cofre_screen.dart:207` | UI-13 (ningún cambio de comportamiento); criterio del cierre §4(b) y §7 («misma área tocable que la base») | En `b36bd99` (`cofre_widgets.dart:262-292`), **todo** el resumen de la racha (días, multiplicador y la línea «N colchones libres - ya aportaste hoy») era un `InkWell` que abría `/cofre/racha`. Hoy solo es tocable el `EncabezadoFolio` (`:426-430`); la línea de colchones (`:432-437`) ya no navega. Lo confirmé con una sonda en los dos árboles (R3-2 #13) |
| H2-02 | BAJO (residual) | `cofre_widgets.dart:324-349` | Calidad visual (familia C2-06) | Sin cambios desde la ronda 2. Residual justificado (R3-3, punto 5) |
| H3-02 | INFO | `test/widget/libreta_r3_test.dart:64-70` | Robustez de la prueba | `_vacioSinAccion` solo busca botones e `InkWell` **dentro** del `EstadoVacio`, además de los 4 literales retirados. Una acción nueva puesta junto al vacío (M13) pasa la prueba |
| H3-03 | INFO | `test/widget/cofre_ui_test.dart:265-266` | Robustez de la prueba | `'Cuota del ${_libreta(tasa.fecha!)}'` usa la fecha de `tasaHoy` como fecha del **periodo**, y así vuelve a mezclar los dos conceptos que H2-01 separa. Pasa porque la meta demo es diaria. Además, el `findsWidgets` de «fijada para la cuota» en `:265` lo cumple la tarjeta de la Ruta por sí sola. El encabezado lo fijan `:430-431` y `libreta_r3_test.dart:187-192`, así que no queda ningún hueco en la cobertura total |
| H3-04 | INFO | Barrido UI-13 (R3-5) | UI-13 / UI-12 | Aparte de H3-01, no hay ninguna interacción nueva que no tenga equivalente en `b36bd99` o autorización de UI-12. Las nuevas invalidaciones de `tasaHoyProvider` van dentro de gestos que ya existían (refrescar y avanzar el reloj demo) |

## R3-5 · Barrido UI-13 del diff acumulado `b36bd99..worktree` de `mobile/` (punto 6)

Método: R3-2 #12. De los 26 archivos de `lib/` que cambian, solo 10 tienen diferencias en el conteo de interacciones. En los otros 16, los manejadores y destinos son idénticos. Estas son todas las diferencias:

| Archivo (hoy) | Interacción añadida, movida o retirada | Equivalente en `b36bd99` | Dictamen |
|---|---|---|---|
| `core/widgets/comunes.dart:152-193` | `EstadoVacio.accion/alAccionar` → `OutlinedButton` | No existía | Capacidad del componente que **ninguna pantalla usa** (UI-14). Sin efecto |
| `core/widgets/comunes.dart:400-408` | `FilledButton` de confirmación con estilo según el tono | `:209-214` (el mismo `Navigator.pop(ctx, true/false)`) | Solo estilo |
| `core/widgets/libreta.dart` (`Lamina` `:65-81`, `EncabezadoFolio` `:289-290`, `Asiento` `:481-482` y `:610`) | `onTap` opcionales de los componentes nuevos | — | Su efecto se juzga en cada uso (filas siguientes) |
| `cofre/presentation/cofre_screen.dart:54` | `ref.invalidate(tasaHoyProvider)` en el refresco | El mismo `RefreshIndicator` (`:44-47`) | Mismo gesto; refresca la tasa que ahora se muestra (lectura existente) |
| `cofre_screen.dart:237` | «Reintentar» → `ref.invalidate(aportesProvider)` | No existía | Autorizado por UI-12 (lectura `GET /metas/{id}/aportes`), CL-17 |
| `cofre_screen.dart:258` | «Ver los N asientos» → `push('/cofre/meta/<id>')` | Ruta existente (`:149`) | Autorizado por UI-12, CL-17 |
| `cofre_screen.dart:324-336` | Espejo: `Lamina(onTap)` + `EncabezadoFolio(onTap)` → `push('/cofre/espejo')` | `:212`, `Lamina(onTap)` sobre el bloque entero | Restaurado en E-2. El doble `InkWell` es H2-06 (INFO, igual que en la base) |
| `cofre/presentation/widgets/cofre_widgets.dart:426-430` | `RachaResumen`: `onTap` solo en el encabezado | `:262-292`, `InkWell` sobre todo el resumen | **Área reducida: H3-01 (ALTO)** |
| `cofre_widgets.dart:233-236` | `MetaCard`: `InkWell(onTap)` | `:150-151` | Igual |
| `consolidacion/presentation/home_screen.dart:391-392` | Ruta cumplida: `InkWell` → `go('/cofre/meta/<id>')` | `:410`, un `Lamina(onTap)` común a las ramas cumplida y pendiente | Misma acción y misma área; solo se separaron las ramas |
| `home_screen.dart:413` | Ruta pendiente: `Lamina(onTap)` | `:410` | Restaurado en E-2 |
| `home_screen.dart` (se retiró un `ExcludeSemantics`) | Semántica | — | No es una interacción |
| `consolidacion/presentation/widgets/grafico_posicion.dart:524-541` | `_FilaCuenta` como `Asiento(onTap: push('/inicio/cuenta/<id>'))` | `:495-497`, `InkWell` sobre la fila entera | Mismo destino; `Asiento` envuelve la fila completa (`libreta.dart:481-482`) |
| `consolidacion/presentation/cuenta_screen.dart:86-87` | `onRefresh` también invalida `tasaHoyProvider` | `:64`, el mismo `onRefresh` | Mismo gesto (lectura existente) |
| `pagos/presentation/pagar_screen.dart:38` | El refresco también invalida `tasaHoyProvider` | `:29-31` | Mismo gesto |
| `pagar_screen.dart:66-72` | El vacío de tarjetas ya no usa `ListTile` | `:43-50`, `Lamina(ListTile)` sin `onTap` | Sin interacción en los dos |
| `perfil/presentation/ajustes_screen.dart:106` | `_avanzarReloj` (demo) también invalida `tasaHoyProvider` | `:102-105` | Mismo gesto |
| `auth/presentation/login_screen.dart` | `FilledButton`/`TextButton` con estilo nuevo (`:251-269`, `:364-366`), V/E `:519`, PIN `:682` | `:268-294`, `:375-377`, `:564`, `:724` | Mismos manejadores (`_continuar`, `/registro`, `_entrar`, `_volver`) |
| `core/widgets/teclado_pin.dart`, `crear_meta_screen.dart`, `pago_tdc_flow_screen.dart` | Solo se añaden `Semantics(…)` | — | Accesibilidad, sin manejadores nuevos |

Conteo global de `onTap:` en pantallas (`lib/` sin `core/widgets`): 21 en la base y 23 hoy. Los 2 de más son el `EncabezadoFolio` del Espejo y la separación de la Ruta cumplida, y ninguno lleva a un destino nuevo. Aparte de H3-01, no queda ninguna interacción nueva ni perdida frente a `b36bd99` que UI-12 no autorice.

## R3-6 · Detalle por hallazgo

### H3-01 · ALTO · La línea de colchones de la Racha dejó de abrir la Racha
- **Evidencia (verificada en código y ejecutando):** en la base `b36bd99`, `cofre_widgets.dart:262-292` es `Material(transparency) > InkWell(onTap) > Padding > Row[Column[título; «1,25x - 1 colchón libre - ya aportaste hoy»], chevron]`. Hoy, `cofre_widgets.dart:420-438` es `Column[EncabezadoFolio(título, detalle: multiplicador, onTap), SizedBox, Text(«1 colchón libre…»)]`. El `Text` de colchones queda fuera de todo `InkWell`, y `_BloqueRacha` (`cofre_screen.dart:199-209`) no lo envuelve en ninguna lámina tocable. En la sonda (R3-2 #13), tocar «1 colchón libre» abre `RachaScreen` en la base (1) y hoy no hace nada (0). En `05-cofre-claro.png` se ve «1 colchón libre» bajo la regla del folio.
- **Origen:** commit `34a940c` (rediseño Libreta, ronda 1). Ni Codex ni yo lo vimos en las rondas 1 y 2. El barrido de la ronda 2 comparó contra la ronda 1, no contra `b36bd99`, y E-2 se limitó a los dos bloques señalados.
- **Severidad:** es la misma clase de defecto que CL-02 (Espejo y Ruta de hoy), que el cierre §4(b) consolidó como **ALTO** con el criterio «se perdió funcionalidad que existía; bajo UI-13 es una regresión de comportamiento». Aplico ese criterio por coherencia. Atenuantes: el destino sigue alcanzable desde el encabezado del mismo bloque, y no hay dinero, datos ni seguridad en juego. Si el Líder decide bajar la severidad, debería revisar también su precedente.
- **Recomendación (solo presentación, cumple UI-13):** como en E-2, envolver la `Column` de `RachaResumen` en `Material(type: transparency, child: InkWell(onTap: onTap, …))` o en `Lamina(estilo: EstiloLamina.folio, relleno: EdgeInsets.zero, onTap: onTap)`. El `onTap` del `EncabezadoFolio` puede retirarse o quedarse (H2-06). `FranjaDias` debe quedar fuera del área tocable, como en la base (en `cofre_screen.dart:192` de la base, el `onTap` solo se pasaba a `RachaResumen`).
- **Test sugerido:** en el Cofre demo, tocar «N días de racha», el multiplicador y «N colchón(es) libre(s)». Cada toque debe abrir `RachaScreen` exactamente una vez (un solo «Atrás» vuelve). Tocar una marca de `FranjaDias` no debe navegar (paridad con la base).

### H3-02 · INFO · La prueba de UI-14 solo mira dentro del `EstadoVacio`
Para cubrir la regresión inversa (volver a añadir una acción junto al vacío), conviene comprobar que el subárbol completo del estado vacío no contiene `ButtonStyleButton`, `InkWell` ni `GestureDetector`: el `ListView` de Puntos, la `Column` de Pagar y el cuerpo de Vínculos, sin contar el FAB. No bloquea: hoy el código está bien, y lo verifiqué leyendo cada rama.

### H3-03 · INFO · Una aserción vuelve a mezclar la fecha de la tasa con la del periodo
En `cofre_ui_test.dart:266`, conviene usar `meta.cuotaHoy!.fecha` (como en `:432`) en lugar de `tasa.fecha` para «Cuota del …». El nombre de la prueba (`:255`, «con la tasa del día») también quedó desfasado.

### H3-04 · INFO · Barrido UI-13
Ver R3-5. Solo se registra para confirmar el invariante; no requiere acción.

## R3-7 · Reglas de negocio (ronda 3)

- **R-01:** se **retiró** aritmética (el equivalente a la tasa vigente de H-10) y no hay ningún `double` nuevo.
- **R-07:** ninguna línea del Detalle ni del Cofre atribuye a la tasa la fecha del periodo (M11a, M11b).
- **Dos Monedas:** el Detalle sigue mostrando el par Bs/USD con su tasa. El asiento sin Bs dice explícitamente que falta el dato, en vez de inventarlo.
- **Un Sello, sin rojo y disclaimers:** sin cambios (capturas 05, 06 y 28).
- **UI-10:** no hay botones nuevos.
- **UI-13:** las rutas protegidas no tienen diff. La ronda 3 solo **quita** interacciones (las 4 de UI-14) y no añade ninguna.

## R3-8 · Lo que está bien (breve)

- La evidencia del Carpintero se reproduce **byte a byte**: `No issues found!`, `+195 ~1`, `+5`, `+34`, `+18`, `+17` y 19/19 capturas.
- Las cuatro correcciones son mínimas, solo de presentación, y su prueba discrimina (M10, M11a, M11b, M12).
- Las dos aserciones reescritas pasan de exigir el defecto a prohibirlo, con texto exacto y un escenario que separa el periodo de la tasa.
- El espacio duro de «(498,73 Bs/USD)» evita el corte de la tasa que mostraba la primera captura de la ronda.

## R3-9 · Condiciones para el APROBADO (doble)

1. **H3-01 (ALTO):** restaurar el área tocable completa de `RachaResumen` como en `b36bd99`, con la prueba sugerida. Son pocas líneas de presentación. La re-auditoría puede limitarse a ese diff, su prueba y una pasada de `flutter analyze` y `flutter test`.
2. **H2-02 (BAJO):** residual justificado para R4. Requiere la aceptación del usuario (o una M-xx de la mesa bajo UI-15).
3. Los INFO (H3-02…H3-04, y H2-03 y H2-05…H2-08 de la ronda 2) no bloquean.
4. Siguen pendientes de aceptación escrita los residuales del cierre: R-01…R-04, C2-06, C2-08, C2-09, N-01, N-02 y N-04…N-07.

**Veredicto del Auditor-Claude (ronda 3): RECHAZADO** por un único ALTO nuevo (H3-01), de la misma clase que CL-02, que se arregla con pocas líneas. UI-14/H-09, H2-01, H-10 y H2-04 quedan **cerrados y verificados ejecutando**. Mi confianza es alta: análisis, suite completa, 5 mutaciones, 19/19 capturas y una sonda contra la base `b36bd99`. No hubo ejecución en dispositivo.

---

# Ronda 4 · Re-auditoría de E-13…E-22 (inventario de interacciones frente a `b36bd99`)

| Campo | Valor |
|---|---|
| Auditor | Auditor-Claude (subagente interno, independiente del Carpintero) |
| Fecha | 2026-11-28 |
| Rama / base | `s3-entrega`, HEAD `34a940c` + cambios sin commit de las rondas 2-4 en `mobile/`. Base: `b36bd99`. Los cambios sin commit de `backend/` y de los contratos (paquete R-02, otro agente) quedan fuera; no ejecuté Maven |
| Paquete | `2026-11-27-ui-decisiones.md` (UI-01…UI-15) · `2026-11-27-ui-libreta-cierre.md` §9 (inventario I-01…I-59, E-13…E-22, §9.9) · `2026-11-27-ui-libreta-cambios.md` §10 |
| Independencia | **No abrí** ninguna sección «Ronda 4» de `-auditoria-codex.md`. Leí solo sus rondas 1-3 (`:1-331`). Antes de escribir, `grep -c "Ronda 4"` sobre ese archivo dio 1 coincidencia, que no abrí |
| **Veredicto ronda 4** | **APROBADO CON OBSERVACIONES** (0 CRÍTICO, 0 ALTO, 0 MEDIO, 1 BAJO, 4 INFO). E-13…E-22 cumplen su criterio y lo verifiqué ejecutando. **La línea base de E-22 sale de verdad de `b36bd99`:** la regeneré en mi propia copia `git archive` y es idéntica byte a byte. La prueba falla cuando aparece o desaparece una acción (5 de mis 6 mutaciones la rompen). La sexta muestra un límite conocido (H4-02). Quedan pendientes de usuario M-a, M-b y los residuales del cierre (§9.7), como prevé §9.9 |

## R4-1 · Contexto leído (Paso 0)

- `CLAUDE.md` (§4, §6, §7 Flutter, §8), `AGENTS.md` (§2 checklist, §3 formato y severidades), `DESIGN.md` (`:334` Vacío y `:342` Movimiento, ya con E-18).
- `docs/auditorías/`:
  - `2026-11-27-ui-decisiones.md`, de UI-01 a UI-15.
  - `2026-11-27-ui-libreta-cierre.md` §9 completo: CL-19…CL-37, §9.4 a-d, el inventario §9.5, E-13…E-22 en §9.6, §9.7 y §9.9.
  - `2026-11-27-ui-libreta-cambios.md` §10 completo.
  - Mis rondas 1-3 en este archivo y las rondas 1-3 de Codex (H-12…H-16 y su inventario de callbacks).
- **Código del diff de la ronda 4**, aislado comparando mi snapshot de la ronda 3 (`…\scratchpad\audit-libreta-claude-r3\app`) con el nuevo:
  - `libreta.dart:221-300` (`EncabezadoFolio`, `chevron`).
  - `cofre_widgets.dart:412-445` (`RachaResumen`).
  - `cofre_screen.dart:228-275` y `:318-345`.
  - `meta_detalle_screen.dart:85-100` y `:205-225`.
  - `home_screen.dart:385-420`.
  - `login_screen.dart:500-530`.
- **Contraste con la base** (`git show b36bd99:`): `ajustes_screen.dart` (`_avanzarReloj`), `teclado_pin.dart` (tecla de borrar), `pago_tdc_flow_screen.dart:228-243` (atajos) y `meta_detalle_screen.dart:195-225`.
- **Pruebas:** `recolector_semantico.dart`, `inventario_interacciones_test.dart`, `inventario_base.dart`, `libreta_r4_test.dart` y `lecturas_tasa_test.dart`, completos. De `libreta_r2_test.dart` y `cofre_ui_test.dart`, sus diffs frente a la ronda 3.
- **Evidencias** en `2026-11-27-ui-evidencias/libreta-r4/`: las 23 PNG, los 5 archivos del inventario y `mutaciones.txt`.
- **No abierto:** `backend/`, `backend/data/`, `Documentos/` y la «Ronda 4» de Codex.

## R4-2 · Evidencia ejecutada (snapshot nuevo y propio)

Snapshot: `C:\Users\sebas\AppData\Local\Temp\claude\65e6b03abaaf1487\5fb98da3-281d-4361-9afe-a9c17d62f9da\scratchpad\audit-libreta-claude-r4\`.
- `app\` es una copia de `mobile/ahorra_mas_app` sin `build/`, `.dart_tool/` ni goldens.
- `base\mobile\ahorra_mas_app\` sale de `git archive b36bd99 mobile/ahorra_mas_app | tar -x`.

Entorno: Flutter 3.47.9 stable (rev. `c197ca5199`), Windows 11 y Git Bash.

| # | Comando | Resultado real |
|---|---|---|
| 1 | `flutter pub get --offline` (en `app` y en `base`) | `Got dependencies!` en los dos |
| 2 | `flutter analyze` (`app`) | `No issues found! (ran in 2.9s)` |
| 3 | `flutter test` (`app`) | `00:16 +216 ~1: All tests passed!`. Coincide con `cambios.md` §10.6 (+21 sobre los `+195 ~1` de la ronda 3) |
| 4 | Por archivo: `libreta_r4_test` · `lecturas_tasa_test` · `inventario_interacciones_test` · `libreta_r2_test` · `cofre_ui_test` · `libreta_r3_test` · `recorrido_test` | `+8` · `+4` · `+9` · `+34` · `+18` · `+5` · `+3`, todas `All tests passed!` |
| 5 | **Línea base E-22 reproducida:** copié a `base\…\test\widget\` los 3 archivos del inventario y ejecuté `flutter test test/widget/inventario_interacciones_test.dart --dart-define=INVENTARIO_SALIDA=<snap>\base.txt` | `00:05 +9: All tests passed!`. La sonda (b) también pasa en `b36bd99`. `cmp base.txt libreta-r4/inventario-b36bd99.txt` ⇒ **idéntico**. `cmp base.txt.detalle.txt libreta-r4/inventario-b36bd99.detalle.txt` ⇒ **idéntico** |
| 6 | Script propio (`…\audit-libreta-claude-r4\scripts\cmp_base.py`, `python -I`): extrae la constante `inventarioBase` de `inventario_base.dart` y la compara con mi `base.txt.json` | `estados dart 29 json 29` · **`IGUAL`** · 275 entradas. La constante es la salida literal de `b36bd99`, sin ninguna edición a mano |
| 7 | Mismo recolector en modo generación sobre `app` ⇒ `actual.txt` | `+9`. `cmp` con `libreta-r4/inventario-actual.txt` y con su `.detalle.txt` ⇒ **idénticos** |
| 8 | `diff base.txt actual.txt` | Hay exactamente 1 alta («Reintentar», `cofre-asientos-error`) y 9 sustituciones: REN-1 (1), REN-2 (2), REN-3 (1) y REN-4 (4, «Mínimo» y «Total» en los 2 estados del monto) más la propia alta. Coincide línea a línea con `libreta-r4/inventario-diff.txt`. **No hay ninguna otra diferencia** |
| 9 | **6 mutaciones propias contra E-22** (`scripts\mutar.py`): aplico el cambio en `app`, ejecuto, restauro y compruebo con `filecmp` contra `C:\dev\…` | Tabla R4-2.1. Las 6 se restauraron `True` |
| 10 | Sonda del reloj demo (prueba temporal, borrada después): espía de `metas()` en `b36bd99` y en el árbol actual. Pasos: Cofre, luego Ajustes, avanzar el reloj y volver al Cofre | **Las dos versiones dan:** `al abrir Cofre=1, tras avanzar en Ajustes=1, al volver al Cofre=2`. Ver H4-04 |
| 11 | Sonda del selector del Detalle (temporal, borrada): rectángulo del nodo semántico con `tap` que contiene «Cuenta de origen del apartado» contra el tamaño del `DropdownButtonFormField`, y un toque físico sobre «Hoy toca apartar» | Nodo de **328×428**, desplegable de **292×56**, y el toque **no** abre el menú. Ver H4-01 |
| 12 | `flutter test --tags capturas --run-skipped --update-goldens --dart-define=CAPTURAS_DIR=goldens-aud-r4 test/capturas` | `00:07 +17: All tests passed!`, **0** «AVISO» y 55 PNG. `cmp` contra `libreta-r4/`: **23/23 idénticas**. Contra `libreta-r3/` cambian solo `01-login-cedula-claro/oscuro` y `16-cofre-asientos-claro/oscuro`, las que declaró el Carpintero |
| 13 | En el repo: `git diff --name-only b36bd99 -- lib/fake lib/app/router.dart lib/core/money lib/core/di lib/core/util 'lib/features/*/data' 'lib/features/*/domain' 'lib/features/*/presentation/*_providers.dart' pubspec.yaml pubspec.lock` | **vacío** (UI-13). Si se añaden `../../docs/contrato-*.md`, hoy aparecen los dos contratos, por cambios sin commit del paquete R-02 (H4-03) |
| 14 | `git diff --check b36bd99 -- mobile/ahorra_mas_app` | limpio |
| 15 | Barrido UI-13 textual del acumulado (R4-5) | Ver R4-5 |
| 16 | Al terminar: `diff -rq --strip-trailing-cr` de `app\lib` y `app\test\widget` contra el repo | sin diferencias |

### R4-2.1 · Mutaciones propias contra E-22 (inventario `+9` sin mutar)

| ID | Mutación | Resultado | Lectura |
|---|---|---|---|
| MA-1 | Acción **nueva**: `IconButton(tooltip: 'Compartir')` en la AppBar del Espejo (`espejo_screen.dart:46`) | **Falla** `+8 -1`: «recorrido» ⇒ `Acciones nuevas: [Compartir\|tap+focus]` | (a) detecta altas en una pantalla no rediseñada |
| MA-2 | Acción **perdida**: `onTap: null` en la `MetaCard` de «Mis metas» (`cofre_screen.dart:118`) | **Falla** `+6 -3`: «recorrido» y «6 aportes/error» ⇒ `Acciones perdidas: [Fondo de emergencia\|tap+focus]`. La sonda «MetaCard 1» también falla | (a) y (b) detectan bajas |
| MA-3 | Quitar el «Reintentar» de los asientos, la entrada de la lista blanca (`cofre_screen.dart:237`) | **Falla** `+8 -1`: `Acciones perdidas: [Reintentar\|tap+focus]` | La lista blanca se **exige**: no es solo una tolerancia |
| MA-4 | **Destino** cambiado: la Ruta de hoy pendiente hace `go('/cofre')` en lugar de `/cofre/meta/<id>` (`home_screen.dart:417`) | **Falla** `+8 -1`, solo en la sonda (b): «Ruta de hoy (pendiente) › «Ruta de hoy - 27 nov» debe abrir el destino de la base…». La parte (a) **pasa** | (a) no mira destinos; los cubre (b) solo en sus bloques (H4-02) |
| MA-5 | **Doble gesto** en la Racha: `onTap: onTap` en el `EncabezadoFolio` dentro del `InkWell` de `RachaResumen` (`cofre_widgets.dart:431`) | **Falla** `+14 -3` (inventario y `libreta_r4_test`): `Acciones nuevas: [# colchón libre\|tap+focus]` | La multiconjunto detecta duplicados (clase CL-29) |
| MA-6 | Gesto **fuera del árbol semántico**: `GestureDetector(excludeFromSemantics: true, onTap: go('/cofre'))` sobre «Posición global» (`home_screen.dart:186`) | **Pasa** `+9` | Punto ciego del método (H4-02). Hoy `lib/` no tiene ningún `excludeFromSemantics`, `Listener(` ni `onPointer…`. El único `ExcludeSemantics` (`libreta.dart:765`) envuelve una estampa decorativa sin gestos |

Además, las 12 mutaciones del Carpintero (`libreta-r4/mutaciones.txt`) cubren las 5 exigidas por el cierre. No las repetí.

## R4-3 · Verificación de E-13…E-22 contra su criterio (cierre §9.6)

| ID | Estado | Evidencia |
|---|---|---|
| **E-13** (H3-01, ALTO) | **Cerrado** | `cofre_widgets.dart:425-443`: la `Column` completa (encabezado y colchones) va dentro de un solo `Material(transparency) > InkWell(onTap)`. El encabezado solo lleva `chevron: onTap != null` (`:431`). `FranjaDias` queda fuera, como en la base. En el inventario, `## días de racha\|tap+focus` aparece una sola vez en los 3 estados del Cofre, igual que en `b36bd99`. La sonda (b) toca cada texto e icono del resumen y abre `RachaScreen` una vez. La franja no navega. La sonda también pasa en la base (#5). MA-5 y M-R4-1/M-R4-5 rompen la prueba. **H3-01 queda cerrado** |
| **E-14** (H-12, ALTO) | **Cerrado** | `cofre_screen.dart:255-263`: el `TextButton` se sustituyó por un `Text` no interactivo que dice «Los 5 más recientes de N asientos» (en la captura 16, en Tinta Gris y alineado a la derecha, sin aspecto de botón). «Reintentar» (`:237`) sigue. Los inventarios de `cofre-demo` y `cofre-seis-aportes` son **idénticos** a `b36bd99`. El de `cofre-asientos-error` es la base más «Reintentar». MA-3 demuestra que esa entrada se exige. **H-12 queda cerrado** |
| **E-15** (H-14, MEDIO) | **Cerrado** | `cofre_screen.dart:343`: `const EncabezadoFolio('Espejo de Impacto', chevron: true)`, sin `onTap`. En `libreta.dart:254` y `:299` el `InkWell` solo existe con `onTap`. Inventario: hay una sola entrada `Espejo de Impacto\|tap+focus`, como en la base. La prueba E-15 cuenta 1 gesto, 1 nodo semántico, 1 parada de Tab y Enter ⇒ 1 `EspejoScreen`. La captura 05 es idéntica a la de `libreta-r3`, con el chevron |
| **E-16** (H-15, MEDIO) | **Cerrado** | `meta_detalle_screen.dart:90`: `rotular: true` y `fechaTasa: tasa?.fecha`. La prueba fija el texto exacto `Retirar $10,00 (≈ Bs … a tasa BCV 26 nov) de Viaje en marzo.` y el mismo rótulo en el mensaje final. Sin tasa, el texto es el de la base, sin «≈». El acumulado baja exactamente 1000 céntimos (R-01: el monto que se envía no cambia) |
| **E-17** (H-13, MEDIO → justificación) | **Cerrado con prueba** | `lecturas_tasa_test.dart` (4 casos, `+4`): (a) 1 lectura al abrir Pagar; (b) +1 en cada refresco; (c) +1 al volver al Cofre; (d) degradación sin «≈» y con las acciones de la base. Solo se usa `GET /tasas/hoy`, que ya existía (`consolidacion_providers.dart:18-19` sin diff). La lectura diferida **no** es un cambio de comportamiento propio de este paquete (H4-04). **M-a sigue PENDIENTE DE USUARIO** |
| **E-18** (H-16 + H-11) | **Cerrado** | `grep -n "una acción útil" DESIGN.md` ⇒ sin coincidencias. `:334` y `:342` coinciden con `app_theme.dart:462-474` (Android/iOS/macOS usan los builders del SDK y Windows/Linux usan `PasarPagina`) |
| **E-19** (CL-36, BAJO) | **Cerrado** | `home_screen.dart:395`: `ConstrainedBox(minHeight: 48)` dentro del `InkWell`, con el mismo destino y el mismo texto. La prueba carga las fuentes reales, porque con Ahem la mutación M-R4-7 pasaba, y exige alto ≥ 48. Tocar el texto y tocar a 4 dp del borde abren la meta. La base medía ≈ 72 dp y el criterio pedía ≥ 48: se cumple |
| **E-20** (CL-37, BAJO) | **Cerrado** | `login_screen.dart:507-527`: relleno 3, segmentos de 40×**46** con `circular(23)` y contenedor con `circular(26)`. E-9 (`libreta_r2_test.dart:369-377`) solo **añade** aserciones: ≥ 40×46 y radio ≥ alto/2. En la captura 01, la píldora no tiene recortes (UI-10) |
| **E-21** (H3-03, INFO) | **Cerrado** | `cofre_ui_test.dart`: `_FakeTasaDeAyer` separa la tasa (26 nov) del periodo (27 nov). La prueba exige que las dos fechas sean distintas, `Cuota del 27 nov` ⇒ 1 y `Cuota del 26 nov` ⇒ 0. Es más estricta que antes |
| **E-22** | **Cerrado, con límites declarados (H4-02)** | Línea base **real** de `b36bd99` (#5, #6). Comparación como multiconjunto en los dos sentidos (`_resta`), con los renombres aplicados una sola vez y error si no existen en la base (`inventario_interacciones_test.dart:110-130`). Las altas, las bajas y los duplicados fallan (MA-1, MA-2, MA-3, MA-5) |

**Renombres REN-1…REN-4 (¿solo rótulo?).** Verifiqué cada uno contra el código de las dos versiones y contra los `.detalle.txt`:
- **REN-1**, tecla de borrar del PIN: es el mismo `onTap: habilitado ? alBorrar : null` (base `teclado_pin.dart:65`, hoy `:90`). Solo se añade `semantica: 'Borrar'`. **Solo cambia el rótulo.**
- **REN-2**, Ruta de hoy pendiente y cumplida: en la base, el nodo tocable absorbía la página entera. Su rótulo completo contiene «Ruta de hoy - ## nov / Viaje en marzo, hoy toca» o «¡Cumpliste tu Ruta de hoy!» (#5, detalle). El destino `/cofre/meta/<id>` lo prueba la sonda (b) en las dos versiones, y MA-4 muestra que un cambio de destino la rompe. **Solo cambia el rótulo**, y el nuevo es mejor que el de la base.
- **REN-3**, selector «Cuenta de origen del apartado»: es el mismo `DropdownButtonFormField` con el mismo `alCambiar`, y el área física no cambia (#11). **La acción no cambia**, pero el renombre se debe a una agrupación semántica nueva (H4-01).
- **REN-4**, atajos «Mínimo» y «Total»: los `onPressed` son idénticos línea a línea (base `pago_tdc_flow_screen.dart:229-242`, hoy `:263-276`). Solo el `label` añade el USD (UI-03). **Solo cambia el rótulo.**

**Lista blanca.** Tiene una sola entrada, `cofre-asientos-error: Reintentar` (UI-12, M-b). Es el reintento de la lectura `GET /metas/{id}/aportes` (`ref.invalidate(aportesProvider)`), sin ruta ni escritura nueva. Se exige (MA-3).

**Lo que pidió la mesa, punto por punto.**
- Racha tocable entera: sí (E-13).
- «Ver los N asientos» ya no es interactivo: sí (E-14).
- Espejo con un solo foco: sí (E-15).
- Retiro con la fecha de la tasa: sí (E-16).
- Ruta cumplida ≥ 48 dp: sí (E-19).
- Selector V/E de 40×46: sí (E-20).

## R4-4 · Tabla de hallazgos (ronda 4)

| ID | Sev. | Archivo:línea | Regla | Resumen |
|---|---|---|---|---|
| **H4-01** | **BAJO** | `mobile/ahorra_mas_app/lib/features/cofre/presentation/meta_detalle_screen.dart:209-224`; `test/widget/inventario_base.dart:23` (REN-3) | Accesibilidad (R4 diferida por UI-02); la paridad semántica con `b36bd99` no la exige UI-13 | En el Detalle, la `Lamina` que agrupa `RutaDelDiaCard` y `_SelectorCuenta` hace que el nodo con `tap` del selector absorba los textos de la Ruta. El lector anuncia «Pendiente, Hoy toca apartar…, Cuota del…, Cuenta de origen del apartado, Sin especificar» como **un** botón de 328×428. En la base era «Cuenta de origen del apartado / Sin especificar». El toque físico no cambia |
| H4-02 | INFO | `test/widget/recolector_semantico.dart:30`, `:47`, `:94-100` | Alcance de E-22 | La parte (a) indexa por `rótulo\|acciones` y no por destino. MA-4 (cambio de destino) solo lo detecta la sonda (b) porque la Ruta está entre sus bloques. MA-6 (gesto con `excludeFromSemantics`) no lo detecta ninguna parte. A esto se suma lo ya declarado en `cambios.md` §10.8 (diálogos y pasos no recorridos) |
| H4-03 | INFO | `docs/contrato-api.md`, `docs/contrato-simuladores.md` (sin commit) | Atribución / disciplina | El comando 5 de verificación del cierre (§9.6) ya no da vacío si incluye los contratos. Los cambios son del paquete R-02 (texto «2026-11-27-r02»), no de este. `mobile/` no toca contratos |
| H4-04 | INFO | `test/widget/lecturas_tasa_test.dart` (c); `ajustes_screen.dart:106` | UI-13, M-a | La relectura diferida al volver al Cofre es el mecanismo de Riverpod 3 que **ya aplicaba en la base** a `metasProvider` (#10: el mismo patrón 1 → 1 → 2 en `b36bd99`). No es un cambio de comportamiento propio. Lo único nuevo es la lectura de la tasa en sí, cubierta por M-a (pendiente de usuario) |
| H4-05 | INFO | `mobile/ahorra_mas_app/lib/core/widgets/libreta.dart:241`, `:299` | UI-13 (latente) | `EncabezadoFolio.onTap` se queda sin llamadas (0 usos), igual que `EstadoVacio.alAccionar`. No genera interacción y E-22 vigila que no se reintroduzca (MA-5, M-R4-3) |

## R4-5 · Barrido UI-13 final del diff acumulado `b36bd99..worktree` de `mobile/`

- **Rutas protegidas:** sin diff (#13). Cambian 26 archivos de `lib/`, los mismos que en la ronda 3.
- **Conteo textual**, en `lib/` sin `core/widgets`, base → hoy:
  - `onTap:` 21 → 22, `onPressed:` 60 → 61 y `push/go/pop` 29 → 30.
  - `InkWell(` 4 → 4 y `GestureDetector(` 2 → 2.
- **Las tres diferencias, una por una:**
  - `home_screen.dart`, +1 `onTap` y +1 `go`: la Ruta de hoy se dividió en dos ramas excluyentes, cumplida (`:392`) y pendiente (`:417`), con el **mismo** destino que el único `Lamina(onTap)` de la base (`:410`).
  - `cofre_screen.dart`, +1 `onPressed`: es el «Reintentar» de UI-12 (lista blanca).
  - `core/widgets`: capacidades de componentes. `Lamina`, `Asiento` y `FilaLibro` se juzgan en cada uso. `EncabezadoFolio.onTap` y `EstadoVacio.alAccionar` no tienen usos (H4-05).
- **El diff de la ronda 4 sobre la ronda 3** solo **quita** gestos («Ver los N asientos» y el `onTap` del encabezado del Espejo) y **restaura** uno de la base (el `InkWell` de toda la Racha). No añade ningún destino.
- **El inventario ejecutado (#8) confirma lo mismo:** frente a `b36bd99`, en los 29 estados, la única acción nueva es la autorizada por la lista blanca. No hay ninguna acción perdida.
- **Conclusión:** no queda ninguna interacción nueva ni perdida frente a `b36bd99`, salvo la autorizada por UI-12. Los cambios de lectura de tasa quedan acotados por E-17 y M-a.

## R4-6 · Detalle por hallazgo

### H4-01 · BAJO · El selector de cuenta del Detalle absorbe la Ruta en su nodo semántico
- **Evidencia:**
  - **Base:** en `b36bd99:195-206`, `RutaDelDiaCard` y `_SelectorCuenta` eran hermanos sueltos, y el detalle del inventario de la base anota el selector como `Cuenta de origen del apartado / Sin especificar|tap+focus`.
  - **Hoy:** van dentro de una sola `Lamina` (`meta_detalle_screen.dart:209-224`), y el nodo con `tap` empieza por «Pendiente / Hoy toca apartar $#,## (Bs ###,##) para Viaje en marzo / Cuota del ## nov… / ### periodos restantes / Cuenta de origen del apartado / Sin especificar» (`inventario-actual.detalle.txt`).
  - **Sonda #11:** el nodo mide 328×428 y el desplegable 292×56. Un toque físico en «Hoy toca» no abre el menú.
- **Impacto:** el toque con el dedo no cambia y la acción es la misma. El cambio afecta a quien usa lector de pantalla: el foco del lector abarca toda la tarjeta de la Ruta y la anuncia como si fuera el botón del selector, y un doble toque sobre esa zona abre el selector de cuenta. Viene de las rondas 1-2, no de la ronda 4. E-22 lo absorbió como REN-3 sin calificarlo.
- **Severidad:** BAJO, porque no hay dinero, datos ni seguridad en juego. Es accesibilidad, diferida a R4 por UI-02, y la paridad semántica no es una interacción nueva bajo UI-13.
- **Recomendación (solo presentación):** envolver `RutaDelDiaCard(...)` o `_SelectorCuenta(...)` en `Semantics(container: true, child: …)`. Así el selector recupera su nodo propio, y la entrada REN-3 sobra porque la línea base de `b36bd99` coincide sin renombre.
- **Test sugerido:** en `meta-detalle`, `nodosTocablesCon(['Cuenta de origen del apartado'])` devuelve un nodo cuyo rótulo **empieza** por «Cuenta de origen del apartado» y no contiene «Hoy toca». Después, retirar REN-3 de `inventario_base.dart`.
- Si no entra antes de la demo, se registra como residual junto a R-04 (pulido y R4), PENDIENTE DE USUARIO (UI-15).

### H4-02 · INFO · Límites de la prueba de inventario
1. **Destinos.** La parte (a) compara `rótulo|acciones`, no adónde lleva cada acción. Un cambio de destino solo falla si el bloque está en la sonda (b): Espejo, Racha, `MetaCard`, Ruta, filas de cuenta y «Mis bancos». MA-4 lo demuestra.
2. **Gestos invisibles a la semántica.** Ni (a) ni (b) ven un `GestureDetector(excludeFromSemantics: true)`, un `Listener` ni `onPointer…` fuera de los bloques de la sonda (MA-6). Hoy no hay ninguno en `lib/`.
3. **Estados fuera del recorrido.** Diálogos, hojas y pasos posteriores al pago, ya declarados en §10.8.

No bloquea. El cierre (§9.9 punto 2) acepta usar el inventario como herramienta del auditor y no como prueba total. Recomendación opcional y barata:
- Una prueba estática que falle si `lib/` contiene `excludeFromSemantics: true`, `Listener(` u `onPointer` fuera de una lista permitida.
- En (a), anotar la ruta resultante de los nodos de navegación, o ampliar (b) a «Gestionar vínculos», «y N más» y la barra.

### H4-03 · INFO · El comando 5 de verificación del cierre ya no da vacío si incluye los contratos
`git diff --name-only b36bd99 -- … ../../docs/contrato-api.md ../../docs/contrato-simuladores.md` lista hoy los dos contratos. Su diff es el del paquete R-02 (cambios sin commit, «Texto libre con forma de número de tarjeta (R-02, 2026-11-27-r02)»), que otro agente está editando. Cuando el Carpintero ejecutó el comando, el resultado era vacío. Para este paquete, la parte de `mobile/` sigue en vacío (#13). Se anota para que el Líder no lo atribuya a `ui-libreta` al consolidar.

### H4-04 · INFO · E-17 (c): la relectura al volver al Cofre no es un cambio de comportamiento del paquete
- **Lo que el Carpintero encontró y yo reproduje:** en Ajustes, «avanzar el reloj» invalida `tasaHoyProvider`, pero la lectura ocurre al volver a ver el Cofre.
- **Base contra hoy:** el mismo patrón ya existía en `b36bd99` con los providers que `_avanzarReloj` invalidaba allí (`rachaProvider`, `metasProvider`, `rutasDelDiaProvider` y `consolidadoProvider`). La sonda #10 da `metas()` = 1 → 1 → 2 en las dos versiones.
- **Conclusión:** el momento de la lectura es el mecanismo de Riverpod 3 (oyentes en pausa de las ramas fuera de escena) y no un cambio introducido aquí. El único delta frente a la base es que **existe** una lectura de tasa (+1 `GET /tasas/hoy`, endpoint existente). Es exactamente lo que cubre M-a (cierre §9.4 b), que sigue **PENDIENTE DE USUARIO**. La prueba (c) fija «0 en Ajustes y +1 al volver», que es el comportamiento real.

### H4-05 · INFO · `EncabezadoFolio.onTap` sin usos
Tras E-13 y E-15, ningún llamador pasa `onTap` a `EncabezadoFolio` (`grep -rn "EncabezadoFolio(" lib`: 9 usos, ninguno con `onTap`). Dejar la capacidad es aceptable, igual que `EstadoVacio.alAccionar` en la ronda 3. Si se reintroduce, el inventario falla (MA-5, M-R4-3).

## R4-7 · Reglas de negocio (ronda 4)

- **R-01:** sin aritmética nueva. E-16 solo rotula un equivalente que ya existía, y el retiro sigue enviando `montoUsdCts` entero (`-1000` comprobado).
- **R-07 / Dos Monedas:** el «≈ Bs» del retiro lleva tasa y fecha (E-16). E-21 separa la fecha de la tasa de la fecha del periodo.
- **Un Sello / sin rojo / disclaimers:** sin cambios. En la captura 05 se ven un sello, colchones punteados en tinta y el aviso del Espejo.
- **UI-10:** el selector V/E sigue siendo una píldora (radio ≥ alto/2, probado). No hay botones nuevos.
- **UI-12 / UI-13 / UI-14:** ver R4-3 y R4-5. Los 4 vacíos tienen el mismo inventario que `b36bd99`, a pantalla completa (`vacio-*` sin diff en #8).
- **Formato es-VE:** en las capturas 16 y 01 se lee «Bs 3.385,27», «$6,80» y «12.345.678».

## R4-8 · Lo que está bien (breve)

- Toda la evidencia del Carpintero se reproduce: `No issues found!`, `+216 ~1`, los 6 conteos por archivo, las salidas del recolector byte a byte en las dos versiones y 23/23 capturas.
- La línea base es la salida literal de `b36bd99`, comprobada por dos vías: `cmp` de los `.txt` y comparación estructural de la constante Dart con el JSON.
- Las correcciones son mínimas y restauran la base: el `InkWell` de toda la Racha y un solo gesto en el Espejo. Además retiran el único acceso nuevo.
- E-22 convierte el barrido manual en una prueba que discrimina altas, bajas y duplicados, y su lista blanca se exige.

## R4-9 · Condiciones para el APROBADO (doble)

1. **Sin bloqueantes ni MEDIO abiertos.** E-13…E-22 quedan cerrados.
2. **H4-01 (BAJO):** arreglarlo con un `Semantics(container: true)`, unos 10 minutos, o registrarlo como residual de accesibilidad (R4) PENDIENTE DE USUARIO.
3. **H4-02…H4-05 (INFO):** no bloquean.
4. **M-a y M-b** (cierre §9.7) siguen **PENDIENTE DE USUARIO** (ratificar), igual que los residuales R-01…R-06 y los heredados C2-06, C2-08, C2-09, N-01, N-02 y N-04…N-07. Según §9.9, mientras estén pendientes, el veredicto alcanzable es APROBADO CON OBSERVACIONES.

**NO EJECUTADO:**
- Lector de pantalla real (TalkBack o VoiceOver), teclado físico y `flutter run` en emulador o dispositivo: no hay equipo en esta sesión. E-15 y H4-01 se verificaron con el árbol semántico y los eventos de teclado del motor de pruebas.
- `backend mvnw test`, simuladores y `scripts/prueba_e2e.py`: quedan fuera de alcance (UI-01), y la mesa prohibió Maven porque otro paquete trabaja en `backend/`.

**Veredicto del Auditor-Claude (ronda 4): APROBADO CON OBSERVACIONES.** No quedan CRÍTICO, ALTO ni MEDIO abiertos. H3-01 y H-12 quedan cerrados y verificados ejecutando. E-22 compara de verdad con `b36bd99` y falla ante altas, bajas y duplicados. Queda 1 BAJO de accesibilidad (H4-01) y 4 INFO. Confianza alta: suite completa, línea base regenerada de forma independiente, 6 mutaciones propias, 2 sondas temporales contra la base y 23/23 capturas. No hubo dispositivo.


# Ronda 5 · Re-auditoría de H-18/H4-01, H-17/H4-02, ROL-1 y H-19

| Campo | Valor |
|---|---|
| Auditor | Auditor-Claude (subagente interno, independiente del Carpintero) |
| Fecha | 2026-11-28 |
| Rama / base | `s3-entrega`, HEAD `34a940c` + cambios sin commit en `mobile/`. Base: `b36bd99`. Los cambios sin commit de `backend/` (otro paquete) quedan fuera; no ejecuté Maven |
| Paquete | `2026-11-27-ui-decisiones.md` (UI-13, UI-15, M-UI-01) · `2026-11-27-ui-libreta-cambios.md` §10 y §11 · mi «Ronda 4» · «Ronda 4» de Codex (H-17, H-18, H-19) |
| Independencia | **No abrí** ninguna «Ronda 5» de `-auditoria-codex.md`: `grep -c "Ronda 5"` sobre ese archivo dio **0** antes de empezar. Al escribir esta sección dio 1, que no abrí: el veredicto ya estaba formado. Leí solo su «Ronda 4» (`:333-433`) |
| **Veredicto ronda 5** | **APROBADO CON OBSERVACIONES** (0 CRÍTICO, 0 ALTO, 0 MEDIO, 1 BAJO, 4 INFO). H-18/H4-01, H-17/H4-02 y H-19 quedan **cerrados** y verificados ejecutando. ROL-1 se acepta bajo UI-13. La línea base de la ronda 5 sale de verdad de `b36bd99`: la regeneré en mi copia `git archive` y los 8 archivos de salida y `inventario_base.dart` son idénticos byte a byte |

## R5-1 · Contexto leído (Paso 0)

- `CLAUDE.md` (§4, §6, §7 Flutter, §8), `AGENTS.md` (§2 y §3), `DESIGN.md:342`.
- `2026-11-27-ui-decisiones.md` completo (UI-01…UI-15 y M-UI-01), `-cambios.md` §10 y §11, mi «Ronda 4» y la «Ronda 4» de Codex.
- Código: diff de la ronda 5 aislado contra mi snapshot de la ronda 4 (`…\scratchpad\audit-libreta-claude-r4\app\lib`). Solo cambian dos archivos:
  - `meta_detalle_screen.dart:219-228`: `Semantics(container: true)` alrededor de `_SelectorCuenta`.
  - `teclado_pin.dart:113-118`: comentario y `enabled: onTap != null`. `button: true` ya venía de rondas anteriores.
- Contraste con la base (`git show b36bd99:`): `meta_detalle_screen.dart:185-215` y `teclado_pin.dart` completo (`git diff b36bd99`).
- Pruebas completas: `libreta_r5_test.dart`, `recolector_semantico.dart`, `inventario_interacciones_test.dart` e `inventario_base.dart` (cabecera `:1-101`).
- Evidencias `libreta-r5/`: `generar_base.py` (revisado antes de ejecutarlo: solo lee JSON y escribe Dart), `cabecera.dart`, inventarios y `inventario-diff.txt`.
- `app_theme.dart:460-475`, `libreta_r2_test.dart:134-145` (E-1) y `README.md:103`.
- **No abierto:** `backend/`, `backend/data/`, `Documentos/` y cualquier «Ronda 5» de Codex.

## R5-2 · Evidencia ejecutada (snapshot nuevo y propio)

Snapshot: `C:\Users\sebas\AppData\Local\Temp\claude\65e6b03abaaf1487\5fb98da3-281d-4361-9afe-a9c17d62f9da\scratchpad\audit-libreta-claude-r5\`.
- `cur\ahorra_mas_app\` es una copia de `mobile/ahorra_mas_app` sin `build/`, `.dart_tool/` ni goldens. La primera copia se llamó `app\` (ver H5-01).
- `base\mobile\ahorra_mas_app\` sale de `git archive b36bd99 mobile/ahorra_mas_app | tar -x`.

Entorno: Flutter 3.47.9 stable (rev. `c197ca5199`), Windows 11 y Git Bash.

| # | Comando | Resultado real |
|---|---|---|
| 1 | `flutter pub get --offline` (en `cur` y en `base`) | `Got dependencies!` en los dos. Al terminar, `pubspec.lock` del snapshot es idéntico al del repo (`cmp`) |
| 2 | `flutter analyze` (`cur`) | `No issues found! (ran in 3.2s)` |
| 3 | `flutter test` (`cur\ahorra_mas_app`) | `00:17 +219 ~1: All tests passed!`. Coincide con `cambios.md` §11.6 (+3 sobre los `+216 ~1` de la ronda 4) |
| 3b | `flutter test` en la primera copia, llamada `app\` | `00:11 +214 ~1 -5: Some tests failed.` Fallan las 5 pruebas de inventario que registran estados, con «Cuenta de gestos… De menos: [InkWell[onTap]…]». Ver **H5-01** |
| 4 | Por archivo: `libreta_r5_test` · `inventario_interacciones_test` · `libreta_r4_test` · `libreta_r2_test` · `cofre_ui_test` | `+2` · `+10` · `+8` · `+34` · `+18`, todas `All tests passed!` |
| 5 | **Línea base regenerada:** copié a `base\…\test\widget\` los 3 archivos del inventario y ejecuté `flutter test test/widget/inventario_interacciones_test.dart --dart-define=INVENTARIO_SALIDA=<snap>\out\base.txt` | `00:06 +10: All tests passed!`, con la sonda (b) nueva (URI exacta y punto sin texto) también en `b36bd99` |
| 6 | `cmp` de mis 4 salidas `base.txt{,.detalle.txt,.gestos.txt,.todos-los-gestos.txt}` contra `libreta-r5/inventario-b36bd99.*` | **Idénticos** los 4 |
| 7 | `python -I generar_base.py cabecera.dart base.txt.json base.txt.gestos.json base.txt.todos-los-gestos.json inventario_base.regen.dart` (con **mis** JSON) y `cmp` contra `test/widget/inventario_base.dart` del repo | `estados 31 entradas 292 gestos 24`, **idéntico**. Las constantes `inventarioBase`, `gestosBase` y `cuentaGestosBase` son la salida literal de `b36bd99`. Lo único escrito a mano es la cabecera (REN-1, REN-2, REN-4, ROL-1 y la lista blanca) |
| 8 | Mismo recolector en modo generación sobre `cur` ⇒ `actual.txt` y `cmp` contra `libreta-r5/inventario-actual.*` | `+10` e **idénticos** los 4 |
| 9 | `diff base.txt actual.txt` contra `libreta-r5/inventario-diff.txt` | **Igual** línea a línea. `diff` de `.gestos.txt` base y actual: **vacío** (24 = 24, todos `GestureDetector[onTap]@tarjeta_visual.dart\|ancestroExcluye`). `meta-detalle` **no aparece** en el diff |
| 10 | 7 mutaciones propias (`scripts\mutar_aud.py`, `python -I`): aplico el cambio en `cur`, ejecuto, restauro y comparo con `filecmp` contra `C:\dev\…` | Tabla R5-2.1. Las 7 se restauraron con `True` |
| 11 | Sonda temporal `sonda_r5_test.dart` en `cur` y en `base` (copiada, ejecutada y borrada) | Tabla R5-2.2 |
| 12 | `flutter test --no-track-widget-creation test/widget/inventario_interacciones_test.dart` (`cur`) | `00:06 +5 -5: Some tests failed.`, «De menos: [GestureDetector[onTap]…]». Ver **H5-02** |
| 13 | En el repo: `git diff --name-only b36bd99 -- lib/fake lib/app/router.dart lib/core/money lib/core/di lib/core/util 'lib/features/*/data' 'lib/features/*/domain' 'lib/features/*/presentation/*_providers.dart' pubspec.yaml pubspec.lock` | **vacío** (UI-13) |
| 14 | `git -c core.safecrlf=false diff --check b36bd99 -- mobile/ahorra_mas_app DESIGN.md` | limpio |
| 15 | Al terminar: `diff -rq --strip-trailing-cr` de `cur\…\lib` y `cur\…\test\widget` contra el repo | sin diferencias (no quedó ninguna mutación) |

**NO EJECUTADO:**
- Capturas (`--tags capturas`): las dos líneas de `lib/` de esta ronda solo tocan el árbol semántico, y el Carpintero declara 55/55 PNG idénticas. No las regeneré.
- Lector de pantalla real (TalkBack o VoiceOver), teclado físico y `flutter run` en emulador o dispositivo: no hay equipo en esta sesión. H-18 y ROL-1 se verificaron con el árbol semántico y las acciones semánticas del motor de pruebas.
- `backend mvnw test`, simuladores y `scripts/prueba_e2e.py`: fuera de alcance (UI-01), y la mesa prohibió Maven.

### R5-2.1 · Mutaciones propias (inventario `+10` sin mutar)

| ID | Mutación | Resultado | Lectura |
|---|---|---|---|
| MA5-1 | `GestureDetector(excludeFromSemantics: true, onTap: push('/cofre/racha'))` sobre el encabezado del Espejo del Cofre (`cofre_screen.dart:343`): desvía el toque físico sin tocar la semántica | **Falla** `+7 -3`: `Gestos nuevos: [GestureDetector[onTap]@cofre_screen.dart\|excludeFromSemantics]` en dos estados, y la sonda «Espejo» (`Found 0 widgets with type "EspejoScreen"`) | (a') y (b) ven el gesto oculto. Es el caso MA-6 de la ronda 4, ahora con desvío |
| MA5-2 | El mismo tipo de gesto, `onTap: maybePop`, sobre el título de la AppBar del Espejo (`espejo_screen.dart:46`), **fuera** de la sonda (b) | **Falla** `+9 -1`: `Gestos nuevos: [GestureDetector[onTap]@espejo_screen.dart\|excludeFromSemantics]` | (a') sola lo detecta en una pantalla no rediseñada |
| MA5-3 | **Destino con id cambiado**: la Ruta de hoy pendiente (`home_screen.dart:417`) abre otra meta válida (`rutas.firstWhere((r) => r.idMeta != ruta.idMeta)`) | **Falla** `+9 -1`: `Expected: '/cofre/meta/1'`, `Actual: '/cofre/meta/2'` | La URI exacta de (b) cierra el punto ciego de MA-4 |
| MA5-4 | **Solo rol**: `Semantics(button: true)` sobre el `InkWell` de `RachaResumen` (`cofre_widgets.dart:443`), con la misma acción | **Falla** `+8 -2`: `Acciones nuevas: [## días de racha\|tap+focus\|button]`, `perdidas: […\|tap+focus\|]` | (a) compara roles |
| MA5-5 | ROL-1 con `enabled: true` fijo (`teclado_pin.dart:118`) | **Falla** `+9 -1`: `#\|\|button` en lugar de `#\|\|button+inhabilitado` | El estado inhabilitado se exige, no solo se tolera |
| MA5-6 | H-18 con la frontera mal puesta: `MergeSemantics` sobre la `Column` de la Ruta y el selector (`meta_detalle_screen.dart:210`) | **Falla** `+9 -3`: `libreta_r5` (`Actual: 'Pendiente\n'` y el menú no abre por la acción) e inventario (`Acciones nuevas: [Pendiente\|tap+focus\|button]`, `perdidas: [Apartar…, Cuenta de origen del…]`) | Las dos pruebas discriminan, también con una variante distinta de M-R5-1 |
| MA5-7 | **Límite**: `GestureDetector(excludeFromSemantics)` dentro del diálogo «Alias de la cuenta» (`cuenta_screen.dart:43`), un estado que el recorrido no abre | **Pasa** `+10` | Límite declarado (§10.8 y §11.7): diálogos, hojas y pasos posteriores al pago no se recorren. Ver H5-05 |

Las 10 mutaciones del Carpintero (`libreta-r5/mutaciones.txt`) cubren además `Listener`, `onDoubleTap`, el vacío de UI-14, `link` y el id de cuenta. No las repetí.

### R5-2.2 · Sonda de toque físico (temporal, borrada), en las dos versiones

| Comprobación | `b36bd99` | Hoy |
|---|---|---|
| Nodo semántico con `tap` del selector del Detalle | 1 nodo, 328×56, `Cuenta de origen del apartado / Sin especificar` | 1 nodo, **292×56** (igual que su desplegable), `Cuenta de origen del apartado / Sin especificar` |
| Toque físico en el centro, a 8 dp de cada lado y a 6 dp del borde superior del desplegable | abre el menú las 4 veces | abre el menú las 4 veces |
| Elegir la última cuenta del menú (4 opciones) | `… / Cuenta ahorro •••• 5520 - Bs 9.120,45` | lo mismo |
| PIN habilitado: toques físicos `1`, `5`, `0` y borrar; después, acción `tap` en cada nodo que la tenga | `150/1`, 11 nodos con `tap`, después `1501234567890/2` | **idéntico** |
| PIN ocupado: los mismos toques y acciones | `/0`, **0** nodos con `tap` | **idéntico** |

El ancho del desplegable (328 → 292) y la tecla del PIN (72×64 → 64×56) cambiaron en rondas anteriores (lámina y teclado, ya auditados). En la ronda 5 no cambia nada físico.

## R5-3 · Verificación por hallazgo

| ID | Estado | Evidencia |
|---|---|---|
| **H-18 (Codex) / H4-01 (mío)** | **Cerrado** | `meta_detalle_screen.dart:222-228`: `Semantics(container: true, child: _SelectorCuenta(…))`, con el mismo `seleccion` y el mismo `alCambiar`. El inventario `meta-detalle` es **idéntico** a `b36bd99`, también el rótulo completo del detalle (`Cuenta de origen del apartado / Sin especificar\|tap+focus\|button` en las dos versiones). REN-3 se retiró de verdad: no aparece en `inventario_base.dart` (`:25-26` lo explica) y la prueba lanzaría `StateError` si hubiera un ajuste sin entrada. El nodo mide lo que el desplegable (292×56; en la ronda 4 medía 328×428). La Ruta queda en otro nodo. **Toque sin cambio:** la sonda R5-2.2 abre el menú desde 4 puntos y cambia la selección igual que en la base. `libreta_r5_test.dart` cubre el nombre que empieza por el rótulo, la ausencia de «Hoy toca», «Cuota del», «Pendiente» y «periodos restantes», el alto, el nodo aparte de la Ruta, el toque sobre la Ruta (no abre) y la acción semántica (abre). M-R5-1 y MA5-6 la rompen |
| **H-17 (a)** gestos sin semántica | **Cerrado** | `recolector_semantico.dart:153-299`: (a') anota cada gesto de `lib/` oculto a la semántica (`Listener`, `excludeFromSemantics`, ancestro que excluye o callbacks sin acción semántica). `cuentaGestosBase` fija además cuántos gestos `Tipo[callbacks]` hay por estado. La base tiene 24 ocultos, todos de `TarjetaVisual` (`tarjeta_visual.dart:54`, sin diff desde `b36bd99`), y hoy son los mismos. MA5-1 y MA5-2 fallan. Límite: los estados no recorridos (MA5-7, H5-05) |
| **H-17 (b)** roles | **Cerrado** | `recolector_semantico.dart:55-82`: `rótulo\|acciones\|roles` con `button`, `link`, `textField`, `slider`, `keyboardKey`, `checkbox`, `toggle`, `radio`, `role:*` e `inhabilitado`. Los nodos con rol y sin acción también cuentan (`:119`). Estados nuevos del PIN habilitado y ocupado. MA5-4 y MA5-5 fallan |
| **H-17 (c)** URI exacta | **Cerrado** | `inventario_interacciones_test.dart:192` (`GoRouterState.uri`) y `:272-279`. `idMeta` e `idCuenta` salen del widget tocado (`:581`, `:622`), con la misma regla de la base para la Ruta (`:606-608` frente a `home_screen.dart:384-386`). Exige ids distintos entre tarjetas y entre filas (`:590`, `:631`). El punto interior sin texto (`:231-254`) se toca en cada bloque. La sonda pasa también en `b36bd99` (#5). MA5-3 falla |
| **H-17 · línea base** | **Reproducida** | #5-#9: los 8 archivos de salida y `inventario_base.dart` son idénticos byte a byte con mi propia generación |
| **ROL-1** (`button: true` + `enabled`) | **Aceptado** | Ver R5-4 |
| **H-19** | **Cerrado** | `DESIGN.md:342`: «solo Windows, Linux y Fuchsia» (cabecera de la fila) y «solo con anfitrión Windows, Linux o Fuchsia (app o web)». Coincide con `app_theme.dart:465-474` (Android `PredictiveBack`, iOS y macOS `Cupertino`; Windows, Linux y Fuchsia `PasarPagina`) y con E-1 (`libreta_r2_test.dart:137-143`, que exige las 6 plataformas en claro y oscuro). Queda el comentario del tema, que es impreciso (H5-03) |

## R5-4 · ROL-1: ¿solo semántica, aceptable bajo UI-13 y sin cambio de toque?

- **¿Es solo semántica?** Sí. `_Tecla` (`teclado_pin.dart:113-129`) envuelve el mismo `Material > InkWell(onTap: onTap)` en `Semantics(label: semantica, button: true, enabled: onTap != null)`. `onTap` sigue siendo `habilitado ? () => alDigito(d) : null` (`:65`) y `habilitado ? alBorrar : null` (`:90`), como en la base. `Semantics` no participa en el *hit testing*.
- **¿Cambia el toque o la acción?** No. La sonda R5-2.2 da resultados idénticos en las dos versiones: toques físicos (`150/1` habilitado, `/0` ocupado) y acciones semánticas (11 nodos con `tap` habilitado y 0 ocupado, con el mismo efecto). El teclado ocupado no gana ninguna acción: sus 11 nodos son `#\|\|button+inhabilitado`, sin `tap` ni foco.
- **¿Encaja en UI-13?** Sí. UI-13 prohíbe cambiar comportamiento, lógica, flujos, providers, rutas, FakeApi y contrato, y nada de eso cambia aquí. El rol y el estado inhabilitado son presentación para el lector. Corrigen un anuncio que en la base era pobre («1» a secas, y teclas ocupadas que no se anunciaban). UI-02 difiere la «accesibilidad PIN» de R4 en conjunto, pero no prohíbe este ajuste, que es mínimo, no amplía el alcance visual y está declarado (`inventario_base.dart:39-64`, `:67-85`). M-R5-6, M-R5-7 y MA5-5 muestran que cualquier cambio de rol se detecta.
- **Decisión:** se acepta como mejora de accesibilidad. Como la tomó el Carpintero, el Líder debe registrarla en el cierre, o como M-xx según UI-15. Revertirla es trivial (`cambios.md` §11.7).

## R5-5 · Tabla de hallazgos (ronda 5)

| ID | Sev. | Archivo:línea | Regla | Resumen |
|---|---|---|---|---|
| **H5-01** | **BAJO** | `mobile/ahorra_mas_app/test/widget/recolector_semantico.dart:164` | Robustez de la prueba (AGENTS §2 G) | `creadoEnLaApp` exige que la ruta contenga `/ahorra_mas_app/lib/`. Si la app está en una carpeta con otro nombre, (a') y la cuenta quedan vacías y la suite da `+214 ~1 -5` (#3b). Falla en el lado seguro: no aprueba nada indebido. Pero da un rojo falso a quien copie la app fuera de `mobile/ahorra_mas_app` (un auditor, una copia con otro nombre o un CI con otra ruta). **Recomendación:** comparar contra `'${Directory.current.path}/lib/'` normalizado, o contra la URI `package:ahorra_mas_app/` si la ubicación la expone. **Test sugerido:** ejecutar la suite en una copia llamada distinto y exigir que pase |
| H5-02 | INFO | `docs/auditorías/2026-11-27-ui-libreta-cambios.md` §11.7, primer punto | Exactitud de la entrega | Dice que sin `--track-widget-creation` (a') «quedan vacías… las comparaciones seguirían pasando sin vigilar». No es así: la línea base no está vacía (24 ocultos y 265 gestos), y con `--no-track-widget-creation` la prueba **falla** `+5 -5` (#12). Solo pasaría si además se regenerara la base sin seguimiento. Conviene corregir el texto. El comportamiento real es el deseable |
| H5-03 | INFO | `mobile/ahorra_mas_app/lib/core/theme/app_theme.dart:462` | Coherencia con `DESIGN.md:342` (H-19) | El comentario dice «"Pasar página" solo en web/escritorio». No cubre Fuchsia ni la web con anfitrión macOS, iOS o Android, que usan la transición del sistema. Solo es un comentario: el mapa y la prueba son correctos. Se puede alinear en un paso futuro, que solo tocaría texto |
| H5-04 | INFO | `README.md:103` | Docs sincronizadas (CLAUDE §0.7) | Dice «216 pruebas de la app (1 omitida…)». Hoy son **219** (`+219 ~1`, #3). Fuera del encargo del Carpintero (§11.3). **Lo corrige la mesa o el Carpintero después** |
| H5-05 | INFO | `test/widget/inventario_interacciones_test.dart` (alcance del recorrido); `tarjeta_visual.dart:51-57` | Límites declarados, UI-02 | (1) Los diálogos, hojas y pasos posteriores al pago siguen fuera del recorrido (MA5-7 pasa), como declara §10.8 y §11.7. (2) La URI exacta toma el id del widget tocado. Si la pantalla pasara a la tarjeta una meta equivocada, la sonda no lo vería, pero eso sería un cambio de datos que detectan otras pruebas. (3) El giro de `TarjetaVisual` es preexistente y queda como residual R4 PENDIENTE DE USUARIO: se anuncia como botón y su gesto está excluido de la semántica |

## R5-6 · Barrido UI-13 final (acumulado `b36bd99..worktree` de `mobile/`)

- **Diff de la ronda 5 sobre la ronda 4** (`diff -r` contra mi snapshot r4): solo `meta_detalle_screen.dart` (un `Semantics(container: true)`) y `teclado_pin.dart` (`enabled:` y un comentario). No hay ningún gesto, callback, ruta ni provider nuevo.
- **Rutas protegidas:** sin diff (#13).
- **Conteo textual en `lib/`**, base → hoy, el mismo de la ronda 4:
  - `excludeFromSemantics` 0 → 0, `Listener(` 0 → 0, `onPointer` 0 → 0, `onLongPress:` 0 → 0, `onDoubleTap` 0 → 0 y `GestureDetector(` 2 → 2.
  - `onTap:` 26 → 31, `onPressed:` 66 → 68 e `InkWell(` 7 → 11. Las diferencias son las ya explicadas en R4-5: componentes de `core/widgets`, la Ruta de Inicio en dos ramas excluyentes con el mismo destino y el «Reintentar» de UI-12.
- **Los `excludeSemantics` de `lib/`** (`comunes.dart:60`, `libreta.dart:765-766`, `:916`, `:960`, `:1023`, `teclado_pin.dart:20`) envuelven piezas decorativas o de lectura (cargando, progreso, tasa, gráfico, estampa y puntos del PIN), sin gestos. El único con gesto es `tarjeta_visual.dart:54`, sin diff desde la base (H5-05).
- **Lo que confirma el inventario ejecutado (#9):** en los 31 estados, frente a `b36bd99`, solo aparecen las diferencias declaradas: la lista blanca de UI-12, REN-1, REN-2, REN-4 y ROL-1. Los gestos ocultos son los mismos y la cuenta de gestos es igual.
- **Conclusión:** no queda ninguna interacción nueva ni perdida frente a `b36bd99`, salvo el «Reintentar» autorizado por UI-12. ROL-1 cambia solo semántica.

## R5-7 · Reglas de negocio (ronda 5)

- **R-01, Dos Monedas, Un Sello, sin rojo y avisos:** no hay cambio visual ni aritmético. Las dos líneas de `lib/` solo tocan semántica.
- **UI-10, UI-12, UI-14:** sin cambios. Los 4 vacíos siguen con el inventario y los gestos de la base.

## R5-8 · Condiciones para el APROBADO (doble)

1. **Sin bloqueantes ni MEDIO abiertos.** H-18/H4-01, H-17/H4-02 y H-19 quedan cerrados.
2. **H5-01 (BAJO):** arreglarlo con un cambio de una línea en la prueba, o registrarlo como residual. No bloquea.
3. **H5-02…H5-05 (INFO):** no bloquean. H5-04 (README 216 → 219) queda para la mesa o el Carpintero.
4. **ROL-1:** el Líder lo registra en el cierre como decisión aceptada (o como M-xx según UI-15).
5. **M-a, M-b y los residuales** del cierre §9.7 siguen **PENDIENTE DE USUARIO**. Según §9.9, el veredicto alcanzable es APROBADO CON OBSERVACIONES.

**Veredicto del Auditor-Claude (ronda 5): APROBADO CON OBSERVACIONES.** No quedan CRÍTICO, ALTO ni MEDIO.
- El selector del Detalle vuelve a anunciarse como «Cuenta de origen del apartado», en su propio nodo y con el toque intacto. Su inventario es idéntico a `b36bd99`.
- E-22 vigila ahora los gestos ocultos, los roles y la URI exacta. Su línea base se reproduce byte a byte desde `b36bd99`.
- 6 de mis 7 mutaciones fallan. La séptima pasa, y es un límite declarado.
- ROL-1 es solo semántica.

Queda 1 BAJO de robustez de la prueba (H5-01) y 4 INFO. Confianza alta: ejecuté la suite completa (`+219 ~1`), regeneré la línea base, hice 7 mutaciones propias y una sonda física en las dos versiones. No hubo dispositivo.
