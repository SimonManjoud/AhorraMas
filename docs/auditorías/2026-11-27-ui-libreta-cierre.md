# 2026-11-27-ui-libreta · Cierre del Líder (Fase D, ronda 1): Rebanada 0 y rediseño «Libreta de ahorro»

| Campo | Valor |
|---|---|
| Proyecto | Ahorra+ · Impulsa Tech, C.A. |
| Autor | Líder (arquitecto y director de arte senior, subagente Claude) |
| Fecha | 2026-11-27 |
| Paquete | `2026-11-27-ui-decisiones.md` (UI-01…UI-13) · `2026-11-27-ui-libreta-plan.md` · `2026-11-27-ui-libreta-cambios.md` · `2026-11-27-ui-libreta-auditoria-claude.md` · `2026-11-27-ui-libreta-auditoria-codex.md` |
| Rama / base | `ui-mejoras` (sin commit), base `b36bd99`. Árbol compartido con las rondas 1-2 del paquete `2026-11-27-ui` |
| Veredicto de los auditores | Auditor-Claude: **APROBADO CON OBSERVACIONES (condicionado)** (0 ALTO, 2 MEDIO, 6 BAJO, 8 INFO) · Codex: **RECHAZADO** (2 ALTO, 4 MEDIO, 2 BAJO) |
| **Veredicto consolidado** | **OBSERVADO.** 2 bloqueantes ALTO (CL-01 transición global sin gestos de plataforma, CL-02 áreas tocables perdidas) y 5 MEDIO (CL-03 a CL-07). Todas las correcciones son de presentación o restauran el comportamiento de la base. Caben esta noche o el sábado 2026-11-28 temprano (≈ 3,5 h, §5) |
| Estado del ciclo | `OBSERVADO` → Fase E (Carpintero, E-1…E-12) → ronda 2 de doble auditoría en paralelo → cierre final en este mismo archivo (§8) |
| **Rondas 2 y 3 (§9, 2026-11-28)** | Ronda 2: Claude APROBADO CON OBS. ∥ Codex RECHAZADO → **OBSERVADO** (H-09 → UI-14, H2-01). Ronda 3: Claude RECHAZADO (H3-01) ∥ Codex RECHAZADO (H-12) → **OBSERVADO**. Inventario exhaustivo de interacciones del Líder (§9.5) y **ronda 4 E-13…E-22** (§9.6). Estado: `OBSERVADO` → Fase E ronda 4 |
| **Rondas 4 y 5 (§10, 2026-11-28) · VEREDICTO FINAL** | Ronda 4: Claude APROBADO CON OBS. ∥ Codex RECHAZADO (H-17, H-18 MEDIO) → **OBSERVADO**. Ronda 5: Claude APROBADO CON OBS. ∥ Codex APROBADO CON OBS. → **APROBADO CON OBSERVACIONES (doble)**, pendiente de la aceptación escrita del usuario (tabla única §10.8). Cierra también el paquete `2026-11-27-ui` |

Mandan **UI-13** (solo visual: ningún cambio de comportamiento, flujo, ruta, provider, FakeApi ni contrato) y **UI-10** (botones
en forma de píldora). El rediseño es una mejora visual real: los dos auditores lo reconocen y este cierre no lo cuestiona. Lo que
bloquea es que dos detalles de presentación quitaron comportamiento que la app ya tenía.

---

## 1 · Contexto leído (Paso 0)

- `CLAUDE.md` (§4, §6 Fase D/E, §7 Flutter, §8), `AGENTS.md` (checklist §2, formato y severidades §3), `DESIGN.md` (Sello estampado
  `:280-291`, Paleta `:187`, Libreta de noche `:203`, Movimiento `:332-340`, token `day-mark` `:124-129`), `docs/contrato-api.md`
  (`RutaDelDia` `:147-150`, Espejo, aportes).
- `docs/auditorías/`: decisiones UI-01…UI-13, mi plan (`§0` Rebanada 0, «Pasar página» `:296`, A-5 `:738`, L7 `:796`), `cambios.md`,
  los dos informes completos y el cierre anterior `2026-11-27-ui-cierre.md` §9 (residuales C2-06, C2-08, C2-09 y condición §9.4).
- **Código abierto (estado actual):** `lib/core/theme/app_theme.dart` (`:150-217` colores y tintas, `:461-470` `pageTransitionsTheme`,
  `:518-560` `PasarPagina`), `lib/core/widgets/libreta.dart` (`Lamina` `:36-88`, `EncabezadoFolio` `:222-290`),
  `lib/core/widgets/comunes.dart:216-245` (`AvisoSimulacion`), `lib/core/widgets/dinero_widgets.dart:47-70` (`Equivalencia`),
  `lib/features/cofre/presentation/cofre_screen.dart` (`:60-125`, `_Destacada` `:131-187`, `_BloqueEspejo` `:306-342`),
  `lib/features/cofre/presentation/widgets/cofre_widgets.dart` (`RutaDelDiaCard` `:70-100`, `MetaCard` `:150-300`),
  `lib/features/cofre/domain/cofre_models.dart` (`RutaDelDia` `:50-75`, `TasaFechada` `:305-310`, `EspejoImpacto` `:312-342`),
  `lib/features/cofre/presentation/espejo_screen.dart:90-110`, `lib/features/consolidacion/presentation/home_screen.dart`
  (`_RutaDeHoy` `:377-470`, `_Vinculos` `:473-505`), `lib/features/auth/presentation/login_screen.dart` (`:160-176`, `:300-310`,
  `:500-565`), `lib/features/pagos/presentation/resultado_pago.dart:125-150`, `grafico_posicion.dart` y `asistente_screen.dart:205-240`
  (uso de las tintas). Pruebas: `libreta_ui_test.dart:532-560`, `cofre_ui_test.dart:85-100`, búsqueda de textos fijados en `test/`.
- **Bases de comparación:** `git show b36bd99:…/cofre_screen.dart` y la instantánea de la ronda 2 que auditó Auditor-Claude
  (`…\scratchpad\audit-ui-claude-r2\app\lib`). SDK Flutter 3.47.9: `material/page_transitions_theme.dart:764-771`.
- **Capturas** de `2026-11-27-ui-evidencias/libreta/`: `01-login-cedula-claro`, `03-inicio-claro`, `05-cofre-claro` revisadas a ojo.
- **No abierto:** `backend/data/`, `Documentos/`, `C:\dev\Fintech-s3fix`.

## 2 · Verificación propia del Líder (solo lectura)

| # | Comprobación | Resultado |
|---|---|---|
| 1 | `pageTransitionsTheme` en `b36bd99` y en la ronda 2 | **No existía**: regían los builders por defecto del SDK. Hoy `app_theme.dart:461-470` pone `PasarPagina` en las 6 plataformas |
| 2 | Builders por defecto del SDK (`page_transitions_theme.dart:764-771`) | Android `PredictiveBackPageTransitionsBuilder`, iOS y macOS `CupertinoPageTransitionsBuilder`, Windows y Linux `ZoomPageTransitionsBuilder` |
| 3 | `_BloqueEspejo` en `b36bd99` (`:211-218`) y en la ronda 2 (`:217-218`) | `Lamina(onTap: () => context.push('/cofre/espejo'))` sobre **todo** el bloque. Hoy solo `EncabezadoFolio(onTap:)` (`cofre_screen.dart:320`): cifra, frase y aviso ya no navegan. **Funcionalidad perdida, confirmada** |
| 4 | `_RutaDeHoy` pendiente en la ronda 2 (`home_screen.dart:409-410`) | `Lamina(onTap: go('/cofre/meta/…'))` sobre toda la lámina. Hoy el `InkWell` (`:411-457`) termina antes del botón y del aire inferior. **Área reducida, confirmada** |
| 5 | Resto de callbacks de navegación (conteo por archivo, ronda 2 frente a hoy, 17 archivos de `lib/`) | Sin otras pérdidas. Las dos afordancias nuevas («Reintentar» `cofre_screen.dart:233` y «Ver los N asientos» `:254`) son lecturas o rutas ya existentes (UI-12) |
| 6 | Contraste del ejemplo de cédula (`login_screen.dart:562-563`, `tintaGris` al 55 %) sobre la lámina | Claro 2,66:1 · oscuro 3,38:1 (coincide con Codex). Con alfa 0,80: 4,70:1 y 5,59:1. Opaco: 7,93:1 y 7,94:1 |
| 7 | Uso de las 6 tintas (`AppTheme.serie`) | Solo marcas (porciones de la dona, barra del asistente, muestras de la leyenda). **Ningún texto** se pinta con ellas: el umbral de texto de 4,5:1 no aplica |
| 8 | Textos que las correcciones tocan y están fijados en pruebas | `cofre_ui_test.dart:96` (`'a tasa BCV 498,73 Bs/USD (27 nov)'`). Ninguna prueba fija «Comprobante de pago TDC», «$… sellado» completo ni el «≈ $» del Espejo |

**NO EJECUTADO:** `flutter analyze`, `flutter test`, capturas y dispositivo. El Líder es de solo lectura y se apoya en la evidencia
reproducida byte a byte por Auditor-Claude (`+152 ~1`, 50/50 PNG). El gesto de iOS y el atrás predictivo de Android no se probaron
en dispositivo por ningún agente. Los hallazgos CL-01 y CL-02 están verificados en el código del SDK y en las dos bases.

---

## 3 · Hallazgos consolidados (deduplicados por archivo:línea + regla)

Rutas Dart relativas a `mobile/ahorra_mas_app/`. «Base» = `b36bd99` y ronda 2.

| ID | Codex | Claude | **Consolidado** | Archivo:línea | Regla | Decisión |
|---|---|---|---|---|---|---|
| **CL-01** | H-01 ALTO | H-01 MEDIO | **ALTO** | `lib/core/theme/app_theme.dart:461-470`, `:518-560` | UI-13 | `PasarPagina` sustituye los builders de todas las plataformas: se pierde el gesto de volver desde el borde en iOS/macOS y el atrás predictivo de Android. **E-1** |
| **CL-02** | H-02 ALTO | H-05 BAJO | **ALTO** | `cofre_screen.dart:320` (Espejo), `home_screen.dart:411-457` (Ruta de hoy) | UI-13 | El cuerpo del resumen del Espejo dejó de abrir el detalle. La Ruta de hoy perdió el área tocable de la lámina. **E-2** |
| **CL-03** | — | H-02 MEDIO | **MEDIO** | `cofre_widgets.dart:287-297` (destacada), `cofre_screen.dart:150-157` | Dos Monedas, R-07, lección C-02 | El «≈ Bs … de ≈ Bs …» de la meta destacada usa `tasaHoyProvider` sin rótulo, pegado a la tasa rotulada de la Ruta (otra tasa en metas semanales). **E-3** |
| **CL-04** | H-03 MEDIO | — | **MEDIO** | `cofre_screen.dart:176-178`, `cofre_widgets.dart:85-87` | R-07 (tasa fechada) | «a tasa BCV 498,73 Bs/USD (27 nov)» presenta la **fecha del periodo** de la cuota como fecha de la tasa. Viene de D-11 (ronda 1) y la Libreta lo hereda. **E-4** |
| **CL-05** | H-04 MEDIO | — | **MEDIO** | `cofre_widgets.dart:186-190`, `:197-200` | Dos Monedas, `DESIGN.md:285` | El monto sellado va solo en USD. `DESIGN.md:285` exige que el texto junto a la estampa lleve el par en Bs, y no existe. Visible en `05-cofre-claro.png` y `22-…texto130.png`. **E-5** |
| **CL-06** | H-06 MEDIO | H-13 INFO | **MEDIO** | `cofre_screen.dart:326-336` | Dos Monedas, R-07 | «≈ $4,99» del resumen del Espejo se calcula a la tasa de cierre (`tasaFin`) sin rótulo propio. Es el mismo patrón que CL-03, así que se aplica el mismo criterio. **E-6** |
| **CL-07** | H-05 (b) MEDIO | — | **MEDIO** | `login_screen.dart:561-563` | A-5 (texto ≥ 4,5:1) | Ejemplo «12.345.678» a 2,66:1 (claro) y 3,38:1 (oscuro). Falla A-5 en los dos temas y, en claro, incluso 3:1 de texto grande. **E-7** |
| **CL-08** | H-05 (a) MEDIO | — (validador declarado) | **BAJO, residual justificado** | `app_theme.dart:206-213`, `DESIGN.md:187` | A-5 (marcas ≥ 3:1 o leyenda visible) | Las tintas solo pintan marcas (§2 #7). Todas cumplen salvo el azul sello sobre la hoja clara (2,76:1), que se cubre con la leyenda-lista visible con nombre y montos y la separación de 2 dp, conforme a A-5 aprobado. **R-02** (§6) |
| **CL-09** | — | H-04 BAJO | **BAJO (restauración)** | `login_screen.dart:167-176`, `:305-307` | UI-13 | Se retiró el `SafeArea` de la base y el `ListView` del PIN usa `padding: EdgeInsets.zero`: «Entrar» y el pie pueden quedar bajo la barra de navegación de Android, que es la plataforma de la demo. **E-8** |
| **CL-10** | H-07 BAJO | (B) «conmutador, no botón» | **BAJO** | `login_screen.dart:505`, `:523` | UI-10 | El selector V/E se anuncia como botón (`Semantics(button: true)`) y quedó casi rectangular (radio 3). La decisión del usuario es literal: píldora en toda la app. **E-9** |
| **CL-11** | — | H-03 BAJO | **BAJO** | `home_screen.dart:496-501` | Calidad visual | «Gestionar vínculos» se parte en dos líneas en el primer viewport de Inicio (`03-inicio-claro.png`). **E-10** |
| **CL-12** | — | H-06 BAJO | **BAJO** | `resultado_pago.dart:131-145` | Calidad visual | «Comprobante de pago TDC» se parte con estampas anchas y a 1,3×. **E-11** |
| **CL-13** | — | H-07 BAJO (preexistente) | **BAJO, residual** | `comunes.dart:238`, `espejo_screen.dart:208` | CLAUDE.md §4.7 | El aviso sale duplicado en el Espejo. El literal obligatorio está presente. **R-03** (§6) |
| **CL-14** | — | H-08 BAJO | **BAJO** | `dinero_widgets.dart:42`, `:73`; `cuenta_screen.dart:14`; `pagar_screen.dart:28`; `meta_detalle_screen.dart:546` | Coherencia con R0-3 | Hay comentarios que aún dicen «tasa BCV del día». **E-12** |
| **CL-15** | H-08 BAJO | (C) R0-4b correcto | **BAJO, residual autorizado** | `lib/fake/fake_api.dart:1713`, `resultado_pago.dart:289-320` | R-17, paridad FakeApi | En la demo, un rechazo muestra «(habría sido …)». UI-13 prohíbe tocar la FakeApi. **R-01** (§6) |
| CL-16 | — | H-16 INFO | **INFO** | `DESIGN.md:127` | Coherencia de docs | El token `day-mark.typography` dice `cifra` y el código usa `cifraCondensada`. Se arregla dentro de **E-1** (docs) |
| CL-17 | (Lo verificado) | H-09 INFO | **INFO, conforme** | `cofre_screen.dart:233`, `:254` | UI-12 | «Reintentar» y «Ver los N asientos» son una lectura y una ruta existentes. No requieren acción |
| CL-18 | — | H-10, H-11, H-12, H-14, H-15 INFO | **INFO** | `libreta.dart:661-682`, `:1018-1026`; `resultado_pago.dart`; capturas 06/07/09; `inicio-1280.png` | Movimiento, honestidad del gráfico, jerarquía, coherencia, R4 | Se registran para después de la demo. No bloquean. **R-04** (§6) |

**Bloqueantes (unión de CRÍTICO/ALTO):** CL-01 y CL-02. **MEDIO abiertos:** CL-03, CL-04, CL-05, CL-06 y CL-07.

---

## 4 · Resolución de desacuerdos (con evidencia del código)

### (a) CL-01 · Transición global: Codex ALTO, Claude MEDIO → **prevalece ALTO**

- **Hechos (§2 #1-#2):** la base no sobrescribía `pageTransitionsTheme`, así que en iOS/macOS regía `CupertinoPageTransitionsBuilder`,
  el único que monta `_CupertinoBackGestureDetector` (`cupertino/route.dart`), y en Android `PredictiveBackPageTransitionsBuilder`.
  `PasarPagina.buildTransitions` (`app_theme.dart:523-560`) devuelve desplazamiento, fundido y filo, o el hijo tal cual con movimiento
  reducido. **No conserva ninguno de los dos mecanismos.**
- **Postura de Claude:** no toca lógica, rutas ni datos, y la demo corre en Android y web, así que lo dejó en MEDIO. Advirtió que
  «si la mesa aplica literalmente "cualquier cambio funcional = ALTO", este es el candidato».
- **Resolución:** UI-13 dice «ningún cambio de comportamiento». Volver deslizando desde el borde (iOS) y la vista previa del atrás
  predictivo (Android 14+) **son comportamiento de navegación**, no decoración. Además, Android es justo la plataforma de la demo.
  Prevalece la severidad mayor. **La omisión es de este Líder:** el plan (`:296`, L7 `:796`) prescribió un `pageTransitionsTheme`
  propio sin advertir que reemplazaba los builders que llevan los gestos. El Carpintero siguió el plan.
- **Corrección mínima:** restaurar los builders del SDK donde llevan gestos (iOS, macOS, Android) y dejar «Pasar página» solo donde el
  SDK no ofrece gesto (Windows, Linux, Fuchsia; la web de escritorio de la demo usa el de Windows). **E-1.**

### (b) CL-02 · Toque en el cuerpo del Espejo: Codex ALTO, Claude BAJO (H-05) → **prevalece ALTO**

- **Verificado contra la base:** en `b36bd99` (`cofre_screen.dart:211-218`) y en la ronda 2 (`:217-218`) el bloque del Espejo entero era
  `Lamina(onTap: push('/cofre/espejo'))`. Tocar la frase «Tu cofre de … te protegió…» abría el detalle. Hoy el único `InkWell` es el
  del `EncabezadoFolio` (`:320`, `libreta.dart:286-288`). La frase, la cifra nueva y el aviso quedan fuera. Lo mismo ocurre con la
  Ruta de hoy de Inicio (ronda 2 `:409-410` frente a hoy `:411-457`).
- **Postura de Claude:** el destino sigue siendo alcanzable (por el título), así que lo dejó en BAJO. `recorrido_test.dart:73` sigue
  verde porque toca el título.
- **Resolución:** **se perdió funcionalidad que existía** (el toque sobre el cuerpo ya no hace nada). Bajo UI-13 eso es una regresión
  de comportamiento y se restaura. ALTO. **E-2.**

### (c) CL-03 a CL-07 · MEDIO

- **CL-03 (solo Claude) → MEDIO.** Verificado: la destacada recibe `tasa` de `tasaHoyProvider` (`cofre_screen.dart:154-156`) y su
  línea Bs no lleva rótulo (`cofre_widgets.dart:159` lo delega a «Mis metas», que está a más de una pantalla, `16-cofre-asientos`).
  Debajo, la Ruta rotula **otra** tasa. Es el patrón C-02 de la ronda 1. Hoy no diverge (meta diaria), por eso es MEDIO y no ALTO.
- **CL-04 (solo Codex) → MEDIO.** Verificado: `RutaDelDia.fecha` es el inicio del periodo (contrato `:147-150`; el modelo no trae fecha
  de la tasa, `cofre_models.dart:54-69`). El texto la pone entre paréntesis justo tras el valor de la tasa, que es la forma con la que
  el resto de la app rotula **la fecha de la tasa**. CL-03 y CL-04 se corrigen juntos porque ambos dicen a qué tasa y fecha va cada «≈».
- **CL-05 (solo Codex) → MEDIO.** El incumplimiento es de la regla escrita en `DESIGN.md:285`, que este mismo paquete reescribió.
- **CL-06: Codex MEDIO, Claude INFO → MEDIO.** Claude razonó que la tasa de cierre del mes en curso coincide con la vigente visible. Es
  cierto hoy, pero el Espejo del mes en curso es provisional y su `tasaFin` es la del cálculo, no la de la vista. La lectura correcta
  exige el mismo criterio que CL-03, y Claude lo propone así («si H-02 se resuelve rotulando, conviene aplicar el mismo criterio
  aquí»). Se toma la severidad mayor por coherencia.
- **CL-07 (Codex) → MEDIO.** Se reproduce el cálculo (§2 #6). A-5 del plan exige 4,5:1 a todo texto nuevo, y el ejemplo es texto.
- **CL-08 (Codex MEDIO) → BAJO, residual justificado.** Las tintas no pintan texto (§2 #7). El criterio aprobado A-5 (`plan :738`)
  pide a las marcas 3:1 **o leyenda visible**, y el WARN del azul sello está declarado en `DESIGN.md:187` con su codificación
  secundaria. Reclasificarlo no relaja nada aprobado. Cambiar la paleta esta noche invalidaría el validador y la prueba de daltonismo.
  Queda para que el usuario lo acepte (R-02).

### (d) BAJO visuales

- **CL-09 (SafeArea):** se trata como **restauración obligatoria** aunque sea BAJO. La base protegía abajo y a los lados, y en
  Android con botones de navegación «Entrar» puede quedar tapado. Es justo el dispositivo de la demo.
- **CL-10 (V/E):** Claude lo leyó como conmutador y Codex como botón. El código lo anuncia como botón (`Semantics(button: true)`,
  `:509-512`) y UI-10 es una instrucción literal del usuario. Se corrige porque son dos números (E-9).
- **CL-13 (aviso duplicado):** **no se toca en este ciclo.** Quitar el duplicado obliga a cambiar `AvisoSimulacion`, que comparte el
  asistente de IA. Si se relajara la detección a «asesor», desaparecería el literal obligatorio «Simulación informativa, no
  asesoría» (CLAUDE.md §4.7). Es preexistente desde `b36bd99` y el literal está presente. Queda como residual R-03 para un ciclo de
  textos.

---

## 5 · Veredicto y correcciones (Fase E)

### **Veredicto: OBSERVADO**

Hay 2 ALTO abiertos (CL-01, CL-02) y 5 MEDIO (CL-03…CL-07). Ninguno toca dinero real, lógica, contrato ni backend, y todos se
corrigen en la capa de presentación o restaurando el comportamiento de la base.

**Reglas para el Carpintero en todas las E-n:** solo presentación. No se tocan providers, rutas (`router.dart`), FakeApi, DTOs,
`domain/`, `data/`, `core/money`, `pubspec.*`, backend, mocks ni contrato. Se conservan las `ValueKey` y los destinos de navegación
existentes, y la píldora en todo botón (UI-10). Cada aserción existente que cambie se declara en `cambios.md` (§ ronda 2) con su porqué
y debe quedar igual de estricta o más.

### 5.1 · Obligatorias (cierran los bloqueantes y los MEDIO; ≈ 2 h 45 min)

| ID | Cierra | Archivo | Cambio mínimo | Prueba | Criterio de aceptación |
|---|---|---|---|---|---|
| **E-1** | CL-01 (+ CL-16) | `lib/core/theme/app_theme.dart:461-470`; `DESIGN.md` › Movimiento `:336` y token `:127` | `builders: { android: PredictiveBackPageTransitionsBuilder(), iOS: CupertinoPageTransitionsBuilder(), macOS: CupertinoPageTransitionsBuilder(), windows: PasarPagina(), linux: PasarPagina(), fuchsia: PasarPagina() }`. `PasarPagina` no cambia. En `DESIGN.md`: «Pasar página solo en web/escritorio; en iOS, macOS y Android se usan las transiciones del sistema para conservar el gesto de volver y el atrás predictivo (UI-13)». Además `day-mark.typography` → `cifra-condensada` | (1) Unitaria, en `AppTheme.claro()` y `AppTheme.oscuro()`: `builders[iOS]` y `[macOS]` `isA<CupertinoPageTransitionsBuilder>()`, `[android]` `isA<PredictiveBackPageTransitionsBuilder>()`, `[windows]` `isA<PasarPagina>()`. (2) Widget con `variant: TargetPlatformVariant.only(TargetPlatform.iOS)`: `MaterialApp(theme: AppTheme.claro())`, empujar una `MaterialPageRoute`, `dragFrom(Offset(5, 300), Offset(400, 0))` + `pumpAndSettle` ⇒ se vuelve a la primera página. Con un arrastre corto (30 px) ⇒ se queda en la segunda (cancelación). Repetir con `MediaQueryData(disableAnimations: true)`. (3) `libreta_ui_test.dart:532-560` sigue verde | Gesto de borde de iOS verificado por prueba. Android vuelve al builder del SDK (el atrás predictivo en dispositivo Android 14+ queda **NO EJECUTADO** si no hay equipo, y se declara). La web de escritorio conserva «Pasar página». Las capturas no cambian (el arnés captura estados asentados) |
| **E-2** | CL-02 | `cofre_screen.dart:306-342` (`_BloqueEspejo`); `home_screen.dart:406-468` (`_RutaDeHoy` pendiente) | **Espejo:** envolver la `Column` entera en `Lamina(estilo: EstiloLamina.folio, relleno: EdgeInsets.zero, onTap: () => context.push('/cofre/espejo'))`. El `EncabezadoFolio` puede conservar su `onTap` (chevron y 44 dp). Por ser el `InkWell` interno, el toque en el título navega una sola vez. **Ruta de hoy:** envolver la `Column` completa (texto, guía, `BotonApartarCuota` y «y N más») en `Lamina(estilo: folio, relleno: EdgeInsets.zero, onTap: () => context.go('/cofre/meta/${ruta.idMeta}'))`, como en la ronda 2. El `InkWell` interior puede quedarse o retirarse | Widget (Cofre con Espejo): tocar el título, la cifra `Dinero.bs(perdidaEvitadaBsCts)`, la frase y el aviso; cada toque abre `/cofre/espejo` **exactamente una vez** (una sola ruta nueva en la pila). Widget (Inicio con ruta pendiente): tocar el texto «Ruta de hoy - …», la cifra y `tapAt` en el aire entre la guía y el botón ⇒ abre el detalle de la meta. Tocar `BotonApartarCuota` ejecuta **su** acción y no navega. «y N más» va a `/cofre`. `recorrido_test.dart:73`, `estados_ui_test.dart:148` y `capturas_test.dart:100/274/330` siguen verdes | Las áreas tocables igualan las de la base (ronda 2). Los botones anidados conservan su acción. Ningún destino nuevo |
| **E-3** | CL-03 | `cofre_widgets.dart:283-297` | Solo cuando `destacada: true` y hay tasa: añadir el rótulo de la tasa de la vista a la línea Bs, `'$acumuladoBs de $objetivoBs ${Equivalencia.rotulo(fechaTasa)}'`, o en una segunda línea inmediatamente debajo si a 1,3× el `FittedBox` lo achica de forma ilegible. Las metas no destacadas («Mis metas») no cambian | Widget: Cofre con `rutasDelDiaProvider` a una tasa (p. ej. 490,00 del 24 nov) distinta de `tasaHoyProvider` (498,73 del 27 nov). Dentro del `MetaCard` destacado, todo «≈ Bs» va acompañado de `a tasa BCV 27 nov` hit-testable a 1,0× y 1,3× (360×800, sin excepción de layout). La aserción exacta de R0-2 (`cofre_ui_test.dart:124-126`, meta no destacada) sigue igual | Cada «≈» del primer viewport del Cofre tiene su propia tasa y fecha a la vista |
| **E-4** | CL-04 | `cofre_screen.dart:175-180`; `cofre_widgets.dart:84-88` | Solo texto. La fecha del periodo deja de ir entre paréntesis tras la tasa. Forma propuesta (el Carpintero puede pulir la redacción si cumple el criterio): Cofre «Bs 867,79 a la tasa BCV fijada para la cuota (498,73 Bs/USD) - cuota del 27 nov - 108 periodos restantes». Tarjeta «Cuota del 27 nov: $2,40 - Bs 1.196,96 a la tasa BCV fijada para la cuota (498,73 Bs/USD)». Sin `fecha`, se omite «cuota del …». No se cambia el cálculo ni el dato | Ajustar `cofre_ui_test.dart:96` (aserción declarada): exigir `'fijada para la cuota (498,73 Bs/USD)'` y `'cuota del 27 nov'`, y `findsNothing` para `'Bs/USD (27 nov)'`. Nuevo caso con `fecha` = lunes 24 nov: aparece `'cuota del 24 nov'` y no aparece `'Bs/USD (24 nov)'`. `flujos_test.dart:100` y `libreta_ui_test.dart:243` («periodos restantes») siguen verdes | Ningún texto atribuye a la tasa una fecha que es del periodo. Se cumple R-07: la tasa se identifica por su origen (la cuota) |
| **E-5** | CL-05 | `cofre_widgets.dart:180-200` (`MetaCard`) | Con `selladoBs = _bs(sello.montoSelladoUsdCts)`: (i) **con estampa** (`conSello`): texto adyacente en Tinta Gris, nunca violeta, «≈ Bs 24.936,61 sellados» dentro del `Wrap` de marcas bajo el nombre. (ii) **Sin estampa:** «$50,00 sellado (≈ Bs 24.936,61)». Sin tasa no se añade ningún Bs (queda como hoy) | Ampliar `cofre_ui_test.dart:140-160`: con dos metas selladas y tasa, se encuentran los dos «≈ Bs … sellad…», sigue habiendo **un** `SelloRectangular` y el texto nuevo no usa `c.sello`. Con `tasaHoyProvider` en error, ningún «≈ Bs» de sellado. `libreta_ui_test.dart:306` (R0-5 a 1,3×) sigue verde y sin excepción de layout | Cumple `DESIGN.md:285` («el texto de al lado lleva el par en Bs»). Se conservan Un Sello y R0-5 |
| **E-6** | CL-06 | `cofre_screen.dart:326-336` (`_BloqueEspejo`) | `'≈ ${Dinero.usd(espejo.perdidaEvitadaUsdCts)} a tasa BCV ${Fechas.libreta(espejo.tasaFin!.fecha)}'` cuando `tasaFin?.fecha != null`. Si no, `'≈ $… a tasa BCV de cierre del mes'`. **No** se usa `Equivalencia.rotulo(null)`, porque diría «vigente», que no es lo que el contrato calcula | Widget: Espejo con `tasaFin.fecha` = 26 nov y `tasaHoy` = 27 nov ⇒ dentro del bloque aparece `'a tasa BCV 26 nov'` junto al «≈ $». Con `tasaFin` nulo ⇒ `'de cierre del mes'`. Sin desborde a 1,3× (el `Wrap` ya envuelve) | El par Bs/USD del resumen se atribuye a su tasa real, igual que en el detalle |
| **E-7** | CL-07 | `login_screen.dart:562-563` | `hintStyle` con `c.tintaGris.withValues(alpha: 0.80)` (4,70:1 claro, 5,59:1 oscuro) o `c.tintaGris` opaco (7,9:1), a elección del Carpintero | `estados_ui_test.dart` (bloque de contraste): leer `hintStyle.color` del `TextField` `login-cedula`, componerlo con `Color.alphaBlend` sobre `c.superficie` y exigir ≥ 4,5:1 en claro **y** oscuro | A-5 cumplido por el único texto que fallaba |
| **E-8** | CL-09 | `login_screen.dart:198` (paso 1) y `:305-307` (paso 2) | Paso 2: `padding: EdgeInsets.only(bottom: MediaQuery.paddingOf(context).bottom)` en el `ListView`. Paso 1: el mismo relleno inferior en el `SingleChildScrollView` (la tapa puede seguir a sangre). Sin cambios en `_continuar`, `_entrar` ni `PopScope` | Widget con `MediaQueryData(padding: EdgeInsets.only(bottom: 48))` a 360×800: tras desplazar al final, el borde inferior de `login-entrar` (paso 2) y de `login-continuar` y el pie (paso 1) queda ≤ alto − 48 | Se restaura la protección inferior de la base |
| **E-9** | CL-10 | `login_screen.dart:505`, `:523` | Contenedor `BorderRadius.circular(24)` y segmento seleccionado `BorderRadius.circular(22)` (píldora). Se mantienen 40×44, `Semantics`, `onTap` y colores | Widget: la `BoxDecoration` del segmento seleccionado tiene radio ≥ alto/2. Tocar «E» cambia la selección (`Semantics.selected`) y tocar «V» la devuelve | UI-10 cumplido: ningún control anunciado como botón es rectangular |

### 5.2 · Recomendadas antes de la demo (BAJO; ≈ 45 min; si no entran, pasan a residuales R-05)

| ID | Cierra | Archivo | Cambio mínimo | Prueba | Criterio |
|---|---|---|---|---|---|
| **E-10** | CL-11 | `home_screen.dart:496-501` | Quitar el `Flexible` del `TextButton` y dejar el `Expanded` en el texto. Si a 1,3× desborda, usar `OverflowBar` (el botón baja a la línea siguiente alineado a la derecha) | A 360×800 y 1,0×: el `RenderParagraph` de «Gestionar vínculos» tiene 1 línea (`computeLineMetrics().length == 1`). A 1,3×: `takeException()` nulo. `recorrido_test.dart:51` y `estados_ui_test.dart:191` siguen verdes | Botón en una línea y a la derecha, como en la ronda 2 |
| **E-11** | CL-12 | `resultado_pago.dart:131-145` | Cambiar la `Row` (rótulo `Expanded` + estampa) por `Wrap(alignment: WrapAlignment.spaceBetween, crossAxisAlignment: WrapCrossAlignment.center, runSpacing: 6)`: si no cabe, la estampa baja y el rótulo nunca se parte. Mismo texto | En la tabla de estados existente (9 estados) a 1,0× y 1,3×: el `RenderParagraph` de «Comprobante de pago TDC» tiene 1 línea, hay una sola estampa y no hay excepción de layout | El rótulo del talón no se parte |
| **E-12** | CL-14 | Comentarios en `dinero_widgets.dart:42`, `:73`; `cuenta_screen.dart:14`; `pagar_screen.dart:28`; `meta_detalle_screen.dart:546` | Solo comentarios: «tasa BCV del día» → «tasa BCV vigente» | `grep -rn "del día" lib` sin coincidencias que hablen de tasa | La documentación interna coincide con R0-3 |

### 5.3 · Verificación que entrega el Carpintero (ronda 2, en `2026-11-27-ui-libreta-cambios.md`, sección nueva)

1. `flutter analyze` → `No issues found!`; `flutter test` → todo verde, con el conteo nuevo (base `+152 ~1`) y la lista de pruebas
   añadidas por E-n.
2. Capturas regeneradas con el arnés (`--tags capturas --run-skipped`) en la misma carpeta `libreta/`, como mínimo 01, 02, 03, 05, 16,
   22, 11, 12, 18, `cofre-texto130`, `inicio-texto130` y `resultado-texto130`, sin líneas «AVISO».
3. `git diff --name-only b36bd99 -- lib/fake lib/app/router.dart lib/core/money lib/features/*/data lib/features/*/domain pubspec.yaml backend mocks docs/contrato-api.md`
   → vacío (UI-13).
4. Lista de aserciones existentes modificadas (se espera solo `cofre_ui_test.dart:96`, por E-4) con su justificación.
5. `NO EJECUTADO` explícito: el gesto de iOS y el atrás predictivo de Android en dispositivo, si no hay equipo.

**Esfuerzo total:** ≈ 3,5 h (E-1 20 min · E-2 35 min · E-3/E-4 35 min · E-5 30 min · E-6 15 min · E-7/E-9 15 min · E-8 15 min ·
recomendadas 45 min · verificación y capturas 30 min). Se puede hacer esta noche o el sábado 2026-11-28 temprano, sin chocar con
CI/R-02 (prioridad hasta el domingo, UI-07), y deja la re-auditoría para el domingo y el cierre para el lunes 2026-11-30.

---

## 6 · Residuales que este Líder propone aceptar (requieren aceptación escrita del usuario)

| ID | Origen | Qué queda | Por qué se acepta | Cuándo se arregla |
|---|---|---|---|---|
| **R-01** | CL-15 (Codex H-08) · R0-4b | En **modo demo**, un pago rechazado muestra «(habría sido Bs 30,00 ≈ $0,06)». El núcleo real publica comisión 0 y no lo produce | UI-13 prohíbe tocar la FakeApi. El comprobante dice «No se cobró» y el total es cero. Con el núcleo real no ocurre | Una línea en `fake_api.dart:1713` en un ciclo que autorice tocar la FakeApi |
| **R-02** | CL-08 (Codex H-05 a) | El azul sello de los gráficos sobre la hoja clara está a 2,76:1 (marca, no texto) | Criterio A-5 aprobado (marcas ≥ 3:1 **o** leyenda visible). Hay leyenda-lista con nombre y montos, 2 dp de separación y WARN declarado en `DESIGN.md:187` | R4 (accesibilidad), con el validador de nuevo |
| **R-03** | CL-13 (Claude H-07) | El aviso del Espejo sale duplicado («Simulación informativa, no asesoría. Simulación informativa basada en…») | Es preexistente desde `b36bd99`. El literal obligatorio de CLAUDE.md §4.7 está presente, y arreglarlo toca el aviso compartido con la IA | Ciclo de textos |
| **R-04** | CL-18 (Claude INFO) | `Estampar` se repite en cada montaje, la escalera es esquemática, el estado aparece tres veces en el talón, Pagar/Detalle/Racha siguen como tarjetas y el ancho de escritorio queda a 1280 | Son decisiones de alcance (UI-02/UI-11) o pulido sin regla rota. Los datos de la escalera son reales y están rotulados | Después de la demo / R4 |
| **R-05** | E-10…E-12 si no entran | «Gestionar vínculos» partido, rótulo del talón partido, comentarios «del día» | BAJO puramente visual o de documentación | Primer ciclo tras la demo |
| Heredados | Cierre `2026-11-27-ui` §9.3 y `cambios.md` §5 | **C2-06** (cortes dentro de una cifra a 1,3×), **C2-08** («≈ $0,00» en comisiones de céntimos), **C2-09** (rúbrica de Pagar fuera de pantalla), **N-01** («Cofre Pro…» a 1,3×), **N-02** («origen.. No se debitó», FakeApi) | Ya presentados. Ninguno es CRÍTICO, ALTO ni MEDIO | R4 / ciclo de FakeApi |

**Aviso para el usuario por E-1:** con la corrección, la animación «Pasar página» se verá en la **web de escritorio**. En el
**emulador Android y en iPhone**, la app usará la transición del sistema, porque es la que trae el gesto de volver. Es el precio de
respetar UI-13. Si prefieres «Pasar página» también en Android aun perdiendo el atrás predictivo, eso contradice UI-13 y requiere
tu decisión expresa.

---

## 7 · Autocrítica del Líder

- **CL-01 nace en mi plan** (`:296`, `:688`, `:796`): prescribí un `pageTransitionsTheme` propio para todas las plataformas sin
  advertir que el builder de cada plataforma es el que lleva el gesto. Tras UI-13 debí revisar ese punto.
- **CL-02:** el boceto del plan (§3.4, `:504`) marcó el Espejo como «EncabezadoFolio pulsable» y no fijó como criterio que se
  conservara el área tocable de la base (bloque entero). A partir de ahora, todo restyle de un bloque tocable lleva el criterio «misma área tocable que la
  base, con prueba sobre el cuerpo».
- **CL-04** viene de D-11 (ronda 1) y ninguno de los cierres anteriores lo vio. Lo corrige E-4.

## 8 · Condiciones para el APROBADO doble (ronda 2)

1. E-1…E-9 aplicadas con su prueba y la evidencia real del §5.3. E-10…E-12 aplicadas o pasadas a R-05.
2. Doble auditoría **en paralelo** sobre el diff de corrección (Auditor-Claude ∥ Codex, sin verse), con foco en: los gestos y
   builders por plataforma (E-1), las áreas tocables del Espejo y de la Ruta frente a la base (E-2), cada «≈» del Cofre con su
   propia tasa y fecha (E-3, E-4, E-6), el par Bs del sellado sin romper Un Sello (E-5), y UI-13 (diff vacío en las rutas
   protegidas del §5.3 #3). **Codex no pudo ejecutar Flutter en la ronda 1** por el bloqueo del SDK. La mesa debe darle un
   entorno con Flutter o una copia propia del SDK. Si no puede, sus comprobaciones dinámicas quedan `NO EJECUTADO` y se apoyan en las
   de Auditor-Claude.
3. Cero CRÍTICO/ALTO y cero MEDIO sin arreglo. Los residuales R-01…R-05 y los heredados, con aceptación escrita del usuario
   registrada aquí.
4. El Líder actualiza este archivo con la ronda 2 (§9). Ese veredicto cierra también el paquete `2026-11-27-ui` (cierre anterior §9.4 #4).

---

## 9 · Rondas 2 y 3 (Fase D): consolidación, inventario de interacciones y ronda 4

| Campo | Valor |
|---|---|
| Autor / fecha | Líder (subagente Claude) · 2026-11-28, modo autónomo de la mesa (UI-15) |
| Base de comparación | `b36bd99` frente al árbol de trabajo (`34a940c` + ronda 3 sin commit en `mobile/`). Los cambios sin commit de `backend/` son de otro paquete (R-02) y quedan fuera |
| Ronda 2 | Auditor-Claude: **APROBADO CON OBSERVACIONES (condicionado)** (0 ALTO, 1 MEDIO, 1 BAJO, 6 INFO) · Codex: **RECHAZADO** (1 ALTO, 1 BAJO, 1 INFO + H-08 residual) → **OBSERVADO** |
| Ronda 3 | Auditor-Claude: **RECHAZADO** (1 ALTO, 1 BAJO residual, 3 INFO) · Codex: **RECHAZADO** (1 ALTO, 3 MEDIO, 1 BAJO) → **OBSERVADO** |
| **Veredicto consolidado (rondas 2-3)** | **OBSERVADO.** Bloqueantes abiertos: **CL-27** (Racha, área perdida) y **CL-28** («Ver los N asientos», acceso nuevo). MEDIO: CL-29 (doble foco del Espejo), CL-30 (equivalencia del retiro sin fecha) y CL-31 (lecturas de tasa; se cierra con justificación y prueba). El inventario del Líder añade 2 BAJO de área (CL-36, CL-37). Todo es de presentación |
| Estado | `OBSERVADO` → ronda 4 (Carpintero, E-13…E-22) → doble auditoría en paralelo **acotada al diff de la ronda 4 y a la prueba de inventario** |

Regla de este cierre: UI-13 manda (ninguna interacción nueva ni perdida frente a `b36bd99`). UI-12 autoriza **solo la lectura**
`GET /metas/{id}/aportes`. UI-14 deja los 4 vacíos como en la base. UI-10 pide píldora en todo botón.

### 9.1 · Contexto leído (Paso 0)

- `CLAUDE.md` (§4, §6 Fase D/E, §7 Flutter, §8), `AGENTS.md` (§2, §3), `DESIGN.md` (Vacío `:334`, Movimiento `:342`).
- `docs/auditorías/`: `2026-11-27-ui-decisiones.md` (UI-01…UI-15), este cierre (§1-§8), `2026-11-27-ui-libreta-cambios.md` §8 y §9 (completo),
  `2026-11-27-ui-libreta-auditoria-claude.md` («Ronda 2» `:207-375` y «Ronda 3» `:377-523`) y `2026-11-27-ui-libreta-auditoria-codex.md`
  («Ronda 2» `:129-217` y «Ronda 3» `:220-331`).
- **Código, en las dos versiones:** extraje con `git show b36bd99:<ruta>` los **26** archivos de `mobile/ahorra_mas_app/lib/` que cambian y
  los copié junto a su versión actual en `…\scratchpad\lider-libreta-r3\{base,now}\lib\`. Leí completos, en las dos versiones,
  `cofre_screen.dart`, `cofre_widgets.dart` (`MetaCard`, `RachaResumen`, `RutaDelDiaCard`), `home_screen.dart` (`_RutaDeHoy`, `_Vinculos`,
  `_Pie`, tapa), `libreta.dart` (`Lamina`, `EncabezadoFolio`, `Asiento`, `FilaLibro`, `MarcaDia`), `teclado_pin.dart`, `login_screen.dart`
  (selector V/E, «Mis bancos»), `grafico_posicion.dart` (`_FilaCuenta`), `meta_detalle_screen.dart` (`_retirar`, reglas, historial) y el bloque
  de temas de botón de `app_theme.dart`. En el resto, leí las líneas de interacción y su contenedor. También revisé
  `consolidacion_providers.dart:18-19` (`tasaHoyProvider` es `autoDispose`), `dinero_widgets.dart` (`Equivalencia`), `step_up.dart:126` y
  `test/widget/helpers.dart` y `libreta_r3_test.dart`.
- **No abierto:** `backend/` y `backend/data/`, `Documentos/`.
- **NO EJECUTADO** por el Líder (solo lectura): `flutter analyze`, `flutter test`, capturas y dispositivo. Las mediciones de área de §9.5 salen
  de leer el código (rellenos y tamaños declarados), no de una sonda ejecutada. Me apoyo en la evidencia reproducida por Auditor-Claude
  (`+190 ~1` en la ronda 2; `+195 ~1`, 19/19 PNG y sonda de la Racha en la ronda 3). Codex no pudo ejecutar Flutter en ninguna ronda
  (sandbox).

### 9.2 · Ronda 2: hallazgos consolidados (deduplicados por archivo:línea + regla)

| ID | Codex | Claude | **Consolidado** | Archivo:línea | Regla | Resolución |
|---|---|---|---|---|---|---|
| **CL-19** | H-09 ALTO | — (comparó contra la ronda 1, no contra `b36bd99`) | **ALTO** | `pagar_screen.dart:64-72`, `puntos_screen.dart:125-135`, `:255-265`, `consentimientos_screen.dart:69-77` | UI-13 | Cuatro acciones nuevas en vacíos (D-19 del paquete `ui`). **Lo decidió el usuario: UI-14.** Cerrado en la ronda 3 y verificado por los dos auditores (Claude R3-3 (1), Codex «Cierres») |
| **CL-20** | — | H2-01 MEDIO | **MEDIO** | `meta_detalle_screen.dart:284-309` | R-07, criterio de E-4 | Fecha del periodo presentada como fecha de la tasa en el Detalle. Cerrado en la ronda 3 (M11a y M11b rompen la prueba) |
| **CL-21** | H-10 BAJO | — | **BAJO** | `cofre_screen.dart:252-302` | R-07, Dos Monedas | Equivalente a tasa vigente bajo «Bs al aportar». Cerrado en la ronda 3 («Bs al aportar no disponible») |
| **CL-22** | — | H2-04 INFO | **INFO** | `libreta_r2_test.dart:384-399` | Robustez | E-10 no detectaba el encogimiento. Cerrado en la ronda 3 (M10 rompe la prueba) |
| **CL-23** | — | H2-02 BAJO | **BAJO, residual** | `cofre_widgets.dart:324-349` | Calidad visual (C2-06) | Rótulo de la destacada bajo la fecha a 1,0× y cifras Bs reducidas a 1,3×. No se aplicó (ver `cambios.md` §9.6). Pasa a **R-06** (R4) |
| **CL-24** | H-11 INFO | (E-1 «coherente con el aviso») | **INFO** | `app_theme.dart:462-476`, `DESIGN.md:342` | Precisión documental | En la web, la animación sigue al SO del navegador: Windows y Linux usan «Pasar página» y macOS usa Cupertino. Se precisa el texto en **E-18** |
| CL-25 | — | H2-03, H2-05, H2-07, H2-08 INFO | **INFO** | (ver informe) | Robustez / R4 / textos | Sin acción en este ciclo. Pasan a R-04 |
| CL-26 | H-08 BAJO | — | **BAJO, residual** | `fake_api.dart:1713` | R-17, paridad FakeApi | Es el mismo R-01 (§6). Sin cambios |
| (CL-29) | — | H2-06 INFO («igual que en la base») | ver ronda 3 | `cofre_screen.dart:331-339` | UI-13 | La parte del Espejo de H2-06 **no** es igual a la base y se consolida con H-14 (CL-29). La parte del botón ocupado de Inicio sí es igual a `b36bd99:409-454` y no requiere acción |

**Desacuerdo de la ronda 2 (CL-19).** Codex lo marcó ALTO contra `b36bd99`. Auditor-Claude no lo vio porque comparó contra la ronda 1, que
ya incluía D-19. La decisión UI-14 del usuario le da la razón a Codex. **Veredicto ronda 2: OBSERVADO**, corregido en la ronda 3.

### 9.3 · Ronda 3: hallazgos consolidados

| ID | Codex | Claude | **Consolidado** | Archivo:línea (ahora → base) | Regla | Resolución |
|---|---|---|---|---|---|---|
| **CL-27** | — (su inventario cita `:429 → B265` sin ver el área) | **H3-01 ALTO** | **ALTO** | `cofre_widgets.dart:420-438` → base `:262-292` | UI-13; criterio §4(b) y §7 | En la base, **todo** `RachaResumen` (días, multiplicador y «N colchones libres - ya aportaste hoy») era un `InkWell` que abría `/cofre/racha`. Ahora solo el `EncabezadoFolio`. Verificado por mí en las dos versiones y por la sonda de Claude (base 1 apertura, ahora 0). **E-13** |
| **CL-28** | **H-12 ALTO** | — (lo dio por autorizado: CL-17) | **ALTO** | `cofre_screen.dart:254-260` | UI-13; alcance de UI-12 | «Ver los N asientos» es un `TextButton` de **navegación** sin equivalente en la base. UI-12 autoriza leer el GET, no un acceso nuevo. El Detalle de meta con su historial de aportes **ya existía en la base** (`meta_detalle_screen.dart` B487-493) y se abría desde la `MetaCard` (B107, B149). Por eso se mantiene el acceso idéntico: **se quita el botón**. Revoco la parte de CL-17 que lo aceptaba. **E-14** |
| **CL-29** | **H-14 MEDIO** | H2-06 INFO | **MEDIO** | `cofre_screen.dart:329-336`, `libreta.dart:289-290` | UI-13 (teclado y lector de pantalla) | En la base (B211-232) el Espejo tenía **un** `InkWell` y su título era una `Row` sin gesto. Ahora hay dos: el de la lámina y el del encabezado. Al tocar se navega una sola vez, pero con Tab hay dos paradas de foco y el lector anuncia dos botones para la misma acción. Es una interacción nueva. **E-15** |
| **CL-30** | **H-15 MEDIO** | — | **MEDIO** | `meta_detalle_screen.dart:87-90`, `:98-100`; `step_up.dart:126` | Dos Monedas, R-07 | La hoja del PIN y el mensaje de éxito del retiro muestran «≈ Bs …» sin tasa ni fecha. El pago TDC ya lo rotula (`pago_tdc_flow_screen.dart:105-108`, `:126`). Cambio de texto. **E-16** |
| **CL-31** | **H-13 MEDIO** | H3-04 INFO (dentro de gestos existentes) | **MEDIO → se cierra con justificación y prueba** | `cofre_screen.dart:32`, `:54`; `cuenta_screen.dart:69`, `:87`; `pagar_screen.dart:29`, `:38`; `meta_detalle_screen.dart:176`; `pago_tdc_flow_screen.dart:103`, `:163`, `:477`, `:490`; `resultado_pago.dart:48`; `ajustes_screen.dart:106` | UI-13 | Ver §9.4 (b). No se retira código. **E-17** (prueba espía) y una M-xx para que el usuario lo ratifique |
| **CL-32** | H-16 BAJO | — | **BAJO** | `DESIGN.md:334` | UI-14, coherencia documental | La guía de vacíos aún prescribe «una acción útil». **E-18** |
| CL-33 | — | H3-02 INFO | **INFO → se cierra** | `libreta_r3_test.dart:64-70` | Robustez | La prueba de UI-14 solo mira dentro del `EstadoVacio`. Lo cubre la prueba de inventario (**E-22**) |
| CL-34 | — | H3-03 INFO | **INFO → se cierra** | `cofre_ui_test.dart:255`, `:265-266` (y nombre de `:81`, nota de Codex) | Robustez | La aserción usa la fecha de `tasaHoy` como fecha del periodo. **E-21** |
| CL-35 | (inventario) | H3-04 INFO | **INFO, conforme** | — | UI-13 | Aparte de CL-27…CL-31 y de los dos BAJO de §9.5, no hay interacción nueva ni perdida (lo confirma mi inventario) |
| **CL-36** | — | — | **BAJO (inventario del Líder)** | `home_screen.dart:391-401` → base `:409-420` | UI-13 (área reducida) | «¡Cumpliste tu Ruta de hoy!»: en la base era una `Lamina(onTap)` con relleno 18 alrededor de una fila de 36 dp (≈ 72 dp de alto tocable). Ahora es un `InkWell` con relleno vertical 10 alrededor de una fila de ≈ 20-22 dp (≈ 40-42 dp, por debajo de 48). No se pierde contenido, pero el blanco se reduce a la mitad. **E-19** |
| **CL-37** | — | — | **BAJO (inventario del Líder)** | `login_screen.dart:522-523` → base `:567-568` | UI-13 (área reducida), UI-10 | Cada segmento V/E medía 40×**46** en la base y ahora mide 40×**44**. El error es mío: E-9 (§5.1) dijo «se mantienen 40×44». **E-20** |

### 9.4 · Resolución de desacuerdos (con evidencia del código)

**(a) CL-27, Racha: solo Claude, ALTO → prevalece ALTO.** Lo verifiqué en las dos versiones. En la base, `RachaResumen` es
`Material > InkWell(onTap) > Padding > Row[Column[días; «1,25x - 1 colchón libre - ya aportaste hoy»], chevron]`. Ahora es
`Column[EncabezadoFolio(onTap), SizedBox, Text(colchones)]`, así que el texto de colchones quedó fuera de todo gesto. Es la misma clase de
defecto que CL-02, que se consolidó ALTO. Codex listó el callback (`:429 → B265`) pero no comparó el área. Se mantiene el precedente.

**(b) CL-31, lecturas de tasa: Codex MEDIO, Claude INFO → MEDIO, cerrado con justificación y prueba.** Los hechos:
1. `tasaHoyProvider` y `GET /tasas/hoy` **ya existían en la base**: el provider no cambió (`consolidacion_providers.dart:18-19`, diff vacío)
   y Crear meta ya lo observaba (B103).
2. Las lecturas nuevas implementan la regla **Dos Monedas** (CLAUDE.md §4.9, innegociable: «ningún monto aparece solo») y la decisión **UI-03**
   del usuario para pagos («tasa BCV del día rotulada con su fecha, sin cambios en el backend»). Además, **UI-05** conserva las correcciones
   R0-R3 del paquete `ui`, que son las que introdujeron estas lecturas.
3. Las invalidaciones van dentro de gestos que ya existían (arrastrar para refrescar, avanzar el reloj demo). Refrescan el dato que la vista
   muestra, igual que en la base esos mismos gestos refrescaban sus datos. Si se quitaran, la vista mostraría una tasa con una fecha vieja
   después de avanzar el reloj demo (R-07).
4. No hay endpoint nuevo, escritura, ruta ni acción del usuario nueva.

La diferencia con UI-14 es que D-19 añadía **acciones** que la persona podía ejecutar, y aquí solo hay **lecturas** de presentación que exige
una regla innegociable. Retirar las lecturas rompería §4.9, que prevalece sobre la lectura literal de UI-13 (CLAUDE.md §4: «si el usuario pide
algo que contradice este §4, la mesa advierte el conflicto»). Codex tiene razón en que no estaba fijado ni probado. **Se cierra con E-17:**
una prueba espía que fija exactamente qué GET de tasa emite cada gesto, más una **M-xx PENDIENTE DE USUARIO** para que lo ratifique.

**(c) CL-28, «Ver los N asientos»: Codex ALTO, Claude lo dio por autorizado → prevalece ALTO.** En la ronda 1, este Líder aceptó el botón
(CL-17) porque reutilizaba un destino existente. Ese criterio es insuficiente bajo UI-13: un destino existente con **un acceso nuevo** es una
interacción nueva. UI-12 dice «asientos con la llamada existente», es decir, lectura. «Reintentar» de esa misma lectura (`cofre_screen.dart:237`)
**sí** queda autorizado. Es recuperar la lectura que autoriza UI-12, está documentado en `DESIGN.md:335`, Codex lo aceptó expresamente
(«reintento del GET de UI-12») y sin él el error de los asientos no tendría salida, porque el refresco del Cofre no invalida
`aportesProvider`. Se registra en la lista blanca del inventario con su ID.

**(d) CL-29, doble foco: Codex MEDIO, Claude INFO («igual que en la base») → MEDIO.** La afirmación de Claude vale para Inicio
(`b36bd99:409-454`, botón ocupado bajo la lámina) y no para el Espejo: en `b36bd99:211-232` el título era una `Row` sin `InkWell`.

### 9.5 · Inventario exhaustivo de interacciones (`b36bd99` → árbol de trabajo)

**Método.** Para los 26 archivos de `lib/` que cambian, extraje las dos versiones y busqué por archivo `InkWell|GestureDetector|onTap|onPressed|
onLongPress|onChanged|onSubmitted|onRefresh|onSelected|onDestinationSelected|*Button|FloatingActionButton|context.(push|go|pop)|Navigator|
.pop(|Semantics(|button: true|Dismissible|Tooltip|FocusNode|autofocus|canRequestFocus|ListTile|PopupMenu|showDialog|showModalBottomSheet|
RefreshIndicator|Checkbox|Switch|Radio|Slider|DropdownButton|TabBar|*Chip|PopScope|touchCallback|alAccionar|alReintentar|Focus(|Shortcuts`,
más `Lamina(|Asiento(|EncabezadoFolio(|FilaLibro(`, y en una segunda pasada `IgnorePointer|AbsorbPointer|ExcludeFocus|ExcludeSemantics|
MouseRegion|showDatePicker|SnackBarAction|SelectableText|tooltip:`. En **14 archivos** las líneas de interacción son idénticas en contenido
(solo cambia su número). En los otros 12 revisé cada diferencia y su contenedor (qué contenido queda dentro del gesto). También comparé
los temas de botón (`minimumSize` iguales: 64×52, 64×48, 48×44) para descartar encogimientos globales.

**Criterio de «área reducida».** (1) Algún contenido visible (texto, cifra o icono) que en la base disparaba la acción y ahora no lo hace, o
(2) un control cuyo blanco se achica frente a la base y queda por debajo de 48 dp. Los rellenos de un contenedor que dejó de verse (lámina →
folio) no cuentan si todo el contenido sigue cubierto y el blanco sigue ≥ 48 dp.

Rutas relativas a `mobile/ahorra_mas_app/lib/`. «B» = línea en `b36bd99`.

| # | Archivo | Interacción | Base (B) | Ahora | Dictamen | Acción |
|---|---|---|---|---|---|---|
| I-01 | `app/shell.dart` | Barra inferior `goBranch` | B25 | :26 | igual | — |
| I-02 | `core/theme/app_theme.dart` | Temas Filled/Outlined/Text/FAB (tamaños mínimos) | B363-407 | :401-445 | igual (mismos `minimumSize`; solo cambian formas, píldora UI-10) | — |
| I-03 | `core/theme/app_theme.dart` | Gesto de volver / atrás predictivo | builders del SDK | :462-476 | igual en Android, iOS y macOS (E-1); en Windows y Linux cambia solo la animación, y la base no tenía gesto ahí | E-18 (doc, H-11) |
| I-04 | `core/widgets/comunes.dart` | `VistaAsync`/`VistaError` «Reintentar» | B14-57 | :17-133 | igual | — |
| I-05 | `core/widgets/comunes.dart` | `confirmar()` Cancelar / Aceptar | B203-214 | :392-408 | igual (mismo `pop(true/false)`; estilo por tono) | — |
| I-06 | `core/widgets/comunes.dart` | `EstadoVacio.accion/alAccionar` | — | :153-193 | capacidad del componente **sin uso** (0 llamadas, UI-14) | La vigila E-22 |
| I-07 | `core/widgets/comunes.dart` | `mostrarError`/`mostrarMensaje` (SnackBar sin acción) | B178-194 | :352-368 | igual | — |
| I-08 | `core/widgets/dinero_widgets.dart` | Campo de monto `onChanged`, `autofocus` | B50-72 | :174-215 | igual (el oyente nuevo solo pinta la equivalencia) | — |
| I-09 | `core/widgets/libreta.dart` | `Lamina.onTap` | B43-44 | :65, :70, :80-81 | igual (tres estilos; con `onTap` nulo no hay gesto ni foco) | se juzga en cada uso |
| I-10 | `core/widgets/libreta.dart` | `FilaLibro.onTap` | B157-158 | :609-610 | igual | — |
| I-11 | `core/widgets/libreta.dart` | `EncabezadoFolio.onTap` | — | :289-290 | componente nuevo, usado **solo** en I-31 e I-29 | E-15 |
| I-12 | `core/widgets/libreta.dart` | `Asiento.onTap` | — | :481-482 | componente nuevo, usado solo en I-49 (sustituye el `InkWell` de la base) | — |
| I-13 | `core/widgets/libreta.dart` | `MarcaDia` con `Tooltip` (pulsación larga) | B304 | :864 | igual | — |
| I-14 | `core/widgets/teclado_pin.dart` | Teclas 0-9 | B46, B92-94 (círculo 58×58) | :65, :121-122 (64×56) | igual (área total mayor; alto 56 ≥ 48; `Semantics(button)` añadido) | — |
| I-15 | `core/widgets/teclado_pin.dart` | Borrar | B65 | :90 | igual (+ rótulo «Borrar») | — |
| I-16 | `features/asistente/…/asistente_screen.dart` | 19 controles (chips, slider, segmentado, evaluar, casilla, decidir, historial, selector, reintento) | B121-319 | :121-324 | igual (19/19, mismo contenido) | — |
| I-17 | `features/auth/…/login_screen.dart` | `PopScope` del ingreso | B159 | :160 | igual | — |
| I-18 | `login_screen.dart` | Continuar | B268-270 | :251-253 | igual | — |
| I-19 | `login_screen.dart` | «Crear cuenta» → `/registro` | B293-294 | :267-268 | igual | — |
| I-20 | `login_screen.dart` | Volver al paso 1 | B336-339 | :316-320 | igual | — |
| I-21 | `login_screen.dart` | Entrar | B375-377 | :364-366 | igual | — |
| I-22 | `login_screen.dart` | Selector V/E (`GestureDetector` + `Semantics(button)`) | B559-568 (40×**46**) | :514-523 (40×**44**) | **área reducida** (CL-37) | **E-20** |
| I-23 | `login_screen.dart` | Cédula `onSubmitted`/`onChanged` | B594-595 | :549-550 | igual | — |
| I-24 | `login_screen.dart` | «Mis bancos» despliega | B722-724 | :680-682 | igual (cubre título, resumen y flecha como la base) | — |
| I-25 | `features/cofre/…/cofre_screen.dart` | «Nueva meta» (AppBar) | B32-33 | :38-39 | igual | — |
| I-26 | `cofre_screen.dart` | Arrastrar para refrescar | B43-48 | :49-55 | mismo gesto; además invalida `tasaHoyProvider` | E-17 (CL-31) |
| I-27 | `cofre_screen.dart` | Reintentar metas; «Crear mi primera meta» | B55, B57, B261 | :62, :64, :386 | igual | — |
| I-28 | `cofre_screen.dart` + `cofre_widgets.dart` | `MetaCard` destacada → `/cofre/meta/<id>` | B149 + B150-151 | :158 + :235-236 | igual (en las dos versiones, «Hoy toca…» y la cuota no son tocables) | — |
| I-29 | `cofre_screen.dart` + `cofre_widgets.dart` | Racha → `/cofre/racha` | B192 + B262-292 (todo el resumen) | :207 + :426-430 (solo el encabezado) | **área reducida** (CL-27, H3-01) | **E-13** |
| I-30 | `cofre_widgets.dart` | `FranjaDias` (solo tooltip, sin navegar) | B320-330 | :465-475 | igual | — |
| I-31 | `cofre_screen.dart` | Espejo → `/cofre/espejo` | B211-212 (un `InkWell`) | :329-332 + :336 (dos `InkWell`) | misma área; **parada de foco y nodo semántico nuevos** (CL-29) | **E-15** |
| I-32 | `cofre_screen.dart` | Asientos: «Reintentar» → `invalidate(aportesProvider)` | — | :237 | **nueva, autorizada por UI-12** (lectura; `DESIGN.md:335`) | se conserva; lista blanca de E-22 |
| I-33 | `cofre_screen.dart` | Asientos: «Ver los N asientos» → `/cofre/meta/<id>` | — | :254-260 | **nueva, no autorizada** (CL-28, H-12) | **E-14** |
| I-34 | `cofre_screen.dart` | Filas de asiento | — | :300 (`Asiento` sin `onTap`) | sin interacción | — |
| I-35 | `cofre_screen.dart` + `cofre_widgets.dart` | `MetaCard` de «Mis metas» | B102-107 | :118 + :235-236 | igual (área igual o mayor: sin el margen interior de la lámina) | — |
| I-36 | `features/cofre/…/crear_meta_screen.dart` | Fecha, categoría, monto, frecuencia, crear, `pushReplacement` | B64-196 | :65-211 | igual (+ `Semantics(liveRegion)` sin gesto) | — |
| I-37 | `features/cofre/…/espejo_screen.dart` | Refrescar, mes −/+, reintentar | B49-74 | :48-73 | igual | — |
| I-38 | `features/cofre/…/racha_screen.dart` | Refrescar, reintentar | B24-29 | :24-29 | igual | — |
| I-39 | `features/cofre/…/meta_detalle_screen.dart` | Menú de estado, refrescar, reintentar, aportar, retirar, crear regla, selector de cuenta, romper/sellar, interruptor de regla, diálogo de monto, hoja de regla | B159-685 (35 líneas) | :166-716 (las mismas) | igual. Los vacíos de reglas y aportes (B444, B487) pasan a `EstadoVacio` **sin acción** (:464, :509) | — |
| I-40 | `meta_detalle_screen.dart` | Retirar: texto de la hoja PIN y del mensaje | B84 (solo USD) | :87-100 | misma acción; texto con «≈ Bs» sin tasa (CL-30) | **E-16** |
| I-41 | `meta_detalle_screen.dart` | Observa la tasa al construir | — | :176 | lectura de presentación | E-17 |
| I-42 | `features/cofre/…/widgets/boton_apartar.dart` | Apartar cuota | B58-59 | :59-60 | igual | — |
| I-43 | `cofre_widgets.dart` | `RutaDelDiaCard` apartar | B94-96 | :102-104 | igual | — |
| I-44 | `features/consolidacion/…/consentimientos_screen.dart` | FAB «Vincular», refrescar, reintentar, revocar; filas sin gesto; vacío | B43-80 | :54-107 | igual (vacío sin acción, UI-14) | — |
| I-45 | `features/consolidacion/…/cuenta_screen.dart` | Renombrar (diálogo con `autofocus`), reintentar, filas sin gesto | B21-91 | :40-135 | igual | — |
| I-46 | `cuenta_screen.dart` | Arrastrar para refrescar | B63-64 | :84-88 | mismo gesto; además invalida la tasa | E-17 |
| I-47 | `features/consolidacion/…/home_screen.dart` | Notificaciones, refrescar (`_refrescar` igual), reintentar, ocultar montos | B80-97, B204-207 | :92-109, :195-198 | igual | — |
| I-48 | `home_screen.dart` | Ruta de hoy **pendiente** → `/cofre/meta/<id>`; Apartar; «y N más» → `/cofre` | B409-455 | :410-466 | igual (E-2; todo el contenido cubierto) | — |
| I-49 | `home_screen.dart` | Ruta de hoy **cumplida** → `/cofre/meta/<id>` | B409-420 (`Lamina` relleno 18, ≈ 72 dp) | :391-401 (relleno vertical 10, ≈ 40-42 dp) | **área reducida** (CL-36) | **E-19** |
| I-50 | `home_screen.dart` | «Gestionar vínculos»; «Vincular bancos» | B488-489, B510-512 | :506-507, :534-536 | igual | — |
| I-51 | `features/consolidacion/…/widgets/grafico_posicion.dart` | Dona (`touchCallback`), cerrar ficha, «ver cuenta», fila de cuenta → `/inicio/cuenta/<id>` | B254, B363-366, B406-407, B495-497 | :267, :381-384, :427-428, :524-539 | igual (`Asiento` envuelve la fila entera; el «Total» no se toca en ninguna versión) | — |
| I-52 | `features/notificaciones/…/notificaciones_screen.dart` | Refrescar, reintentar, marcar leída | B30-48 | :30-57 | igual | — |
| I-53 | `features/pagos/…/pagar_screen.dart` | Reintentos, «Pagar» de la tarjeta, historial → `/pagar/pago/<id>`; vacío de tarjetas sin gesto | B41-179 | :65-221 | igual (UI-14) | — |
| I-54 | `pagar_screen.dart` | Arrastrar para refrescar | B27-31 | :33-38 | mismo gesto; además invalida la tasa | E-17 |
| I-55 | `features/pagos/…/pago_tdc_flow_screen.dart` | 15 manejadores (cuenta, atajos, consultar, cotizar, beneficiario, confirmar, pagar, tarjeta, `pushReplacement`) | B130-385 | :144-468 | igual (`selectedItemBuilder` solo pinta; `Semantics(liveRegion)` sin gesto) | E-17 (lecturas :103, :163, :477, :490; UI-03) |
| I-56 | `features/pagos/…/resultado_pago.dart` | Reintentar, Actualizar, «Listo» → `/pagar` | B49-143 | :54-192 | igual | E-17 (lectura :48; UI-03) |
| I-57 | `features/perfil/…/ajustes_screen.dart` | Diálogo de motivo, saldo rápido, revocar, salir, reloj demo | B62-167 | :62-167 | igual; el reloj demo además invalida la tasa (:106) | E-17 |
| I-58 | `features/perfil/…/mas_screen.dart` | Ítems de «Más» y cerrar sesión | B23-78 | :23-78 | igual (solo cambia el icono de «Mi racha») | — |
| I-59 | `features/puntos/…/puntos_screen.dart` | Pestañas, reintentos, copiar, cerrar, canjear; vacíos sin gesto | B31-247 | :31-271 | igual (UI-14) | — |

**Resumen del inventario.** De 59 grupos, **53 son iguales**. Hay **2 nuevos**: I-33, que se quita, e I-32, que está autorizado por UI-12.
Hay **3 de área o foco**: I-29 y I-49 con área reducida, e I-31 con foco duplicado. Hay **1 de texto** (I-40) y **1 de área en un control**
(I-22). Las lecturas de tasa (I-26, I-41, I-46, I-54…I-57) son efectos de gestos existentes y se resuelven en §9.4 (b). **No hay ninguna
interacción perdida por completo.**

### 9.6 · Ronda 4 (Fase E): correcciones E-13…E-22

**Reglas para el Carpintero** (las de §5 siguen vigentes): solo presentación y pruebas. No se tocan providers, `router.dart`, FakeApi, DTOs,
`domain/`, `data/`, `core/money`, `pubspec.*`, backend, mocks ni contratos. Se conservan `ValueKey` y destinos. Toda aserción existente que
cambie se declara con su porqué y debe quedar igual de estricta o más. Las rutas son relativas a `mobile/ahorra_mas_app/`.

| ID | Cierra | Archivo | Cambio mínimo | Prueba | Criterio de aceptación |
|---|---|---|---|---|---|
| **E-13** | CL-27 (H3-01, ALTO) | `lib/features/cofre/presentation/widgets/cofre_widgets.dart:414-440` (`RachaResumen`); depende de E-15 | Envolver la `Column` entera (encabezado + línea de colchones) en `Material(type: transparency, child: InkWell(onTap: onTap, …))`, como en la base `:262-266`. El `EncabezadoFolio` **pierde su `onTap`** y conserva el chevron con `chevron: onTap != null` (E-15), así que la vista no cambia y hay un solo foco. `FranjaDias` queda **fuera** del `InkWell`, como en la base (`cofre_screen.dart` B192) | Widget (Cofre demo, `_pantallaAlta`): tocar «N días de racha», el multiplicador («1,25x») y «N colchón(es) libre(s)». Cada toque abre `RachaScreen` **una vez**, y un solo «Atrás» vuelve al Cofre. Tocar una marca de `FranjaDias` no navega. Dentro de `RachaResumen` hay **un** `InkWell` con `onTap` no nulo. Mutación: devolver `RachaResumen` a la versión de la ronda 3 ⇒ falla | El área tocable iguala la de `b36bd99` (todo el resumen). Capturas `05-cofre-*` idénticas byte a byte a `libreta-r3/` |
| **E-14** | CL-28 (H-12, ALTO) | `lib/features/cofre/presentation/cofre_screen.dart:254-260` | **Quitar** el `TextButton` «Ver los N asientos». Si `lista.length > 5`, mostrar texto **no interactivo** en Tinta Gris, alineado a la derecha: `'Los 5 más recientes de ${lista.length} asientos'`. «Reintentar» (`:237`) **se conserva** (UI-12, §9.4 c). Añadir `ValueKey('asientos-cofre')` a la `Column` del bloque (solo para la prueba). El acceso al Detalle queda como en la base: la `MetaCard` | Widget con `aportesProvider` sobrescrito a 5 y a 6 aportes: con 6, aparece «Los 5 más recientes de 6 asientos», `find.textContaining('Ver los')` no encuentra nada y dentro de `asientos-cofre` no hay `ButtonStyleButton` ni `InkWell` con `onTap`. Con 5, no aparece la línea. Con error: «Reintentar» existe y vuelve a pedir el GET. En los tres casos, tocar la `MetaCard` destacada abre `/cofre/meta/<id>` (acceso de la base) | Ningún acceso nuevo al Detalle. La lectura de UI-12 y su reintento siguen. Si cambia `16-cofre-asientos-*`, se declara |
| **E-15** | CL-29 (H-14, MEDIO) | `lib/core/widgets/libreta.dart:223-291` (`EncabezadoFolio`); `cofre_screen.dart:336` | Parámetro solo visual `final bool chevron` (por defecto `false`). El chevron y el alto mínimo de 44 se pintan si `onTap != null \|\| chevron`. El `InkWell` interno solo existe si `onTap != null`. Espejo: `EncabezadoFolio('Espejo de Impacto', chevron: true)` **sin** `onTap`. El toque sobre el título cae en la `Lamina(onTap: abrir)` (misma ruta, una vez) | Widget (Cofre demo): (1) dentro del bloque del Espejo hay **un** `InkWell` con `onTap` no nulo; (2) con `tester.ensureSemantics()`, un solo nodo con `SemanticsAction.tap` cuyo rótulo empieza por «Espejo de Impacto»; (3) teclado: desde el `InkWell` anterior, **un** `Tab` lleva el foco al Espejo y el siguiente `Tab` lo saca del bloque; `Enter` abre `/cofre/espejo` una vez. E-2 (`libreta_r2_test.dart:183-252`) y `recorrido_test.dart:73` siguen verdes | Una sola acción y una sola parada de foco, como en `b36bd99:211-232`. Capturas `05-cofre-*` sin cambios |
| **E-16** | CL-30 (H-15, MEDIO) | `lib/features/cofre/presentation/meta_detalle_screen.dart:88` | `Equivalencia.bsDeUsd(monto, tasa?.valorBsX10000, fechaTasa: tasa?.fecha, rotular: true)`. Así, la hoja PIN y el mensaje dicen «Retirar $10,00 (≈ Bs 4.987,30 a tasa BCV 26 nov) de «…».». Sin tasa, «Retirar $10,00 de «…».», como en la base. No cambian el monto ni la llamada | Widget: `tasaHoyProvider` con fecha 26 nov y meta con acumulado ≥ $10. Retirar $10: la hoja de `solicitarStepUp` contiene «a tasa BCV 26 nov» en la misma frase que «≈ Bs», y el mensaje final también. Con la tasa en error: el texto es exactamente el de la base. En los dos casos el repositorio recibe `montoUsdCts: 1000` (FakeApi: el acumulado baja $10,00) | Ningún «≈ Bs» del retiro va sin su tasa y fecha. Mismo criterio que el pago TDC (`pago_tdc_flow_screen.dart:126`) |
| **E-17** | CL-31 (H-13, MEDIO) | Solo prueba nueva `test/widget/lecturas_tasa_test.dart`; sin cambio en `lib/` | Repositorio espía: un `consolidacionRepositoryProvider` sobrescrito que delega en el de FakeApi y **cuenta** las llamadas a `tasaHoy()`. Si el sobrescrito no es posible sin tocar `lib/`, se usa un contador en el propio FakeApi **desde la prueba** (envolviéndolo) | Escenarios: (a) abrir Pagar en frío ⇒ exactamente **1** `tasaHoy()` (lectura compartida); (b) arrastrar para refrescar en Pagar, Cuenta y Cofre ⇒ **+1** cada vez; (c) avanzar el reloj demo con el Cofre montado ⇒ +1 y la fecha mostrada pasa a la del reloj nuevo; (d) `tasaHoy()` en error ⇒ Pagar, Cuenta, Cofre y el comprobante muestran sus montos sin «≈» (o «Equivalencia… no disponible») y **todas** sus acciones de la base siguen (pagar, historial, renombrar, apartar) | El efecto de los gestos queda acotado y probado: solo `GET /tasas/hoy` (existente), sin endpoints nuevos y con degradación limpia. Se registra M-xx (§9.7) |
| **E-18** | CL-32 (H-16, BAJO) + CL-24 (H-11, INFO) | `DESIGN.md:334`, `:342` (doc existente) | `:334`: «**Vacío:** icono en un cuadro de Hoja Honda, título y texto con voz de marca. Solo lleva una acción si la pantalla ya la tenía en ese estado; los vacíos de Pagar, Puntos (movimientos y canjes) y Vínculos son informativos (UI-14)». `:342`: «solo web/escritorio con anfitrión Windows o Linux; en la web sobre macOS, iOS o Android se usa la transición del sistema» | `grep -n "una acción útil" DESIGN.md` ⇒ vacío | La guía ya no prescribe acciones en los vacíos, y el alcance web de «Pasar página» es exacto |
| **E-19** | CL-36 (BAJO) | `lib/features/consolidacion/presentation/home_screen.dart:391-401` | Dentro del `InkWell` de la Ruta cumplida: `ConstrainedBox(constraints: BoxConstraints(minHeight: 48))` con la fila centrada verticalmente, o relleno vertical 14. Mismo destino y mismo texto | Widget (Inicio con `rutasDelDiaProvider` sobrescrito a una ruta cumplida): `tester.getSize(InkWell)` con alto ≥ 48. Tocar el texto y `tapAt` a 4 dp del borde superior del `InkWell` abre `/cofre/meta/<id>` | Blanco ≥ 48 dp, sin contenido fuera del gesto |
| **E-20** | CL-37 (BAJO) | `lib/features/auth/presentation/login_screen.dart:505-527` | Segmento `height: 46` (como la base) con `BorderRadius.circular(23)`; contenedor con `padding: 3` (como la base) y `circular(26)`. Se mantienen 40 de ancho, `Semantics`, `onTap` y colores | Ampliar la prueba E-9 (`libreta_r2_test.dart`): cada segmento mide ≥ 40×46, los dos radios son ≥ alto/2 y el cambio V↔E funciona igual | Blanco igual al de `b36bd99`, en píldora (UI-10). Si cambia `01-login-cedula-*`, se declara |
| **E-21** | CL-34 (H3-03, INFO) | `test/widget/cofre_ui_test.dart:81`, `:255`, `:265-266` | Solo prueba: en `:266`, `'Cuota del ${_libreta(meta.cuotaHoy!.fecha!)}'` en lugar de `tasa.fecha`. Los nombres de `:81` y `:255` dejan de decir «la tasa con su fecha» o «del día» y pasan a «tasa fijada para la cuota y fecha del periodo» | La suite sigue verde. Mutación: con la fecha del periodo distinta de la de la tasa, la aserción vieja pasaba y la nueva falla si el texto usa la fecha de la tasa | La prueba ya no mezcla los dos conceptos |
| **E-22** | Goteo de interacciones (CL-33/H3-02 y regresión de CL-27…CL-37) | `test/widget/inventario_interacciones_test.dart` (nuevo) y `test/widget/inventario_base.dart` (nuevo, datos) | **Prueba de inventario en dos partes.** **(a) Inventario semántico:** con `tester.ensureSemantics()` y viewport alto (1080×6000 a 3×), se recorre el árbol semántico de cada pantalla y estado de la lista de abajo. Se anota cada nodo con `SemanticsAction.tap`, `longPress`, `increase/decrease` o `isFocusable` como `«primera línea del rótulo con los dígitos en #»\|acción`, y la lista ordenada se compara con la esperada. **La lista esperada se genera ejecutando el mismo recolector sobre `b36bd99`**, en una copia `git archive b36bd99` dentro del scratchpad (nunca en `C:\dev`), y se guarda en `inventario_base.dart`. Solo se permiten dos ajustes, cada uno comentado con su ID: (i) renombres de texto del rediseño (tabla en `cambios.md`) y (ii) la lista blanca `{'Reintentar' de asientos: UI-12}`. Cualquier entrada de más o de menos hace fallar la prueba. **(b) Sonda de áreas:** para cada bloque tocable de la base, se toca **cada `Text` visible** que contiene y se exige el destino de la base exactamente una vez: Espejo → `/cofre/espejo`; Racha → `/cofre/racha` (y `FranjaDias` → nada); `MetaCard` destacada y de «Mis metas» → `/cofre/meta/<id>`; Ruta pendiente y cumplida → `/cofre/meta/<id>`; filas de cuenta → `/inicio/cuenta/<id>`; «Mis bancos» → despliega | **Pantallas y estados:** ingreso (pasos 1 y 2), Inicio (Ruta pendiente y cumplida), Cofre (demo; con 6 aportes; asientos en error), Espejo, Racha, Detalle de meta, Pagar, flujo TDC pasos 1-3, comprobante (pagado, rechazado, en proceso), Puntos (3 pestañas), Vínculos, Más, Ajustes, y los 4 vacíos de UI-14 (pantalla completa, no solo el `EstadoVacio`). **Mutaciones exigidas**, cada una debe romper la prueba: volver a añadir «Ver los N asientos»; un `GestureDetector(onTap)` junto a un vacío (M13 de Claude); `onTap` en el `EncabezadoFolio` del Espejo; la línea de colchones fuera del `InkWell`; quitar el `onTap` de una fila de cuenta | Cualquier acción nueva o perdida, o cualquier contenido que deje de tocarse en las pantallas rediseñadas, hace fallar la suite. Los auditores pueden comparar las dos salidas del recolector (`libreta-r4/inventario-b36bd99.txt` y `inventario-actual.txt`) en lugar de rehacer el barrido a mano |

**Orden sugerido y esfuerzo (≈ 4 h 15 min):** E-15 → E-13 (comparten `EncabezadoFolio`, 35 min) · E-14 (15 min) · E-16 (15 min) · E-19 y E-20
(20 min) · E-18 y E-21 (15 min) · E-17 (40 min) · E-22 (≈ 1 h 45 min, incluida la línea base en `b36bd99`) · verificación y capturas (30 min).
Cabe el sábado 2026-11-28 y deja la re-auditoría para el domingo y el cierre para el lunes 2026-11-30 (UI-07).

**Verificación que entrega el Carpintero** (sección «Ronda 4» de `cambios.md`):
1. `flutter analyze` → `No issues found!`. `flutter test` → todo verde, con el conteo nuevo sobre `+195 ~1` y la lista de pruebas añadidas por E-n.
2. La salida literal del recolector de E-22 en `b36bd99` y en el árbol actual, y el diff entre las dos (solo renombres declarados más la lista blanca).
3. Las mutaciones de E-13, E-14, E-15 y E-22, cada una con su resultado `-n` y su reversión (`git diff --quiet` en el archivo).
4. Capturas regeneradas en `docs/auditorías/2026-11-27-ui-evidencias/libreta-r4/` y `cmp` contra `libreta-r3/`. Se esperan idénticas, salvo
   `01-login-cedula-*` (E-20) y, si aplica, `16-cofre-asientos-*` (E-14). Cada diferencia se revisa a ojo y se declara.
5. `git diff --name-only b36bd99 -- lib/fake lib/app/router.dart lib/core/money lib/core/di 'lib/features/*/data' 'lib/features/*/domain'
   'lib/features/*/presentation/*_providers.dart' pubspec.yaml pubspec.lock` → vacío (UI-13).
6. `NO EJECUTADO` explícito para lo que no haya equipo: teclado físico, lector de pantalla y dispositivo.

### 9.7 · Residuales y decisiones para registrar (UI-15, M-xx que la mesa anota en `-decisiones.md`)

| ID | Qué | Propuesta del Líder | Estado |
|---|---|---|---|
| M-a | CL-31: lecturas de `GET /tasas/hoy` (existente) en Cofre, Cuenta, Pagar, Detalle, flujo y comprobante, y su refresco dentro de gestos existentes | Se mantienen: son el mecanismo de Dos Monedas (§4.9), de UI-03 y de UI-05. Quedan acotadas por la prueba E-17 | **PENDIENTE DE USUARIO** (ratificar) |
| M-b | «Reintentar» de los asientos del Cofre (I-32) | Autorizado como parte de la lectura de UI-12 (`DESIGN.md:335`) | **PENDIENTE DE USUARIO** (ratificar) |
| R-06 | CL-23 (H2-02): rótulo de la destacada y cifras Bs a 1,3× | A R4, junto con C2-06 | PENDIENTE DE USUARIO |
| R-01…R-04 | Los de §6 (comisión hipotética en demo, azul sello 2,76:1, aviso duplicado del Espejo, INFO de pulido/R4) más H2-03, H2-05, H2-07 y H2-08 | Sin cambios | PENDIENTE DE USUARIO |
| R-05 | E-10…E-12 | **Vacío**: se aplicaron en la ronda 2 | Cerrado |
| Heredados | C2-06, C2-08, C2-09, N-01, N-02, N-04…N-07 | Sin cambios | PENDIENTE DE USUARIO |

### 9.8 · Autocrítica del Líder

- **CL-17 (ronda 1) fue un error mío.** Acepté «Ver los N asientos» porque el destino ya existía. Con UI-13, lo que cuenta es **el acceso**, no
  el destino. Esto le costó una ronda al paquete.
- **E-9 (§5.1) fijó 40×44** para el selector V/E sin comprobar que la base medía 40×46 (CL-37).
- El criterio de §7 («misma área tocable que la base, con prueba sobre el cuerpo») lo apliqué solo a los dos bloques señalados en la ronda 1 y
  no hice un barrido completo. De ahí salieron CL-27 y CL-36. **A partir de ahora**, el inventario de §9.5 y la prueba E-22 son la condición
  de entrada de cualquier ronda que toque presentación. Ningún auditor debería tener que repetir el barrido a mano.

### 9.9 · Condiciones para el APROBADO doble (ronda 4)

1. E-13…E-22 aplicadas, con su prueba y la evidencia de §9.6. Las mutaciones de E-22 rompen la prueba.
2. Doble auditoría **en paralelo** (Auditor-Claude ∥ Codex, sin verse), **acotada** al diff de la ronda 4 y a la comparación de las dos salidas
   del inventario (E-22). Si el inventario es correcto, ninguna diferencia de interacción frente a `b36bd99` puede quedar fuera de él. Un
   hallazgo de interacción nuevo debe venir con la entrada del inventario que lo demuestra.
3. Cero CRÍTICO/ALTO y cero MEDIO sin arreglo. CL-31 queda cerrado por E-17 con la M-a anotada. Los residuales de §9.7 y §6 quedan
   registrados como PENDIENTE DE USUARIO (UI-15). Con eso, el veredicto alcanzable es **APROBADO CON OBSERVACIONES** hasta que el usuario
   ratifique M-a y M-b y acepte los residuales, y **APROBADO** después.
4. El Líder consolida la ronda 4 en este archivo (§10). Ese veredicto cierra también el paquete `2026-11-27-ui` (cierre anterior §9.4 #4).

---

## 10 · Rondas 4 y 5 — cierre

| Campo | Valor |
|---|---|
| Autor / fecha | Líder (subagente Claude) · 2026-11-28, modo autónomo de la mesa (UI-15, M-UI-01) |
| Informes | `-auditoria-claude.md` «Ronda 4» (`:527-713`) y «Ronda 5» (`:716-857`) · `-auditoria-codex.md` «# Ronda 4» (`:333-433`) y «# Ronda 5» (`:436-492`) · `-cambios.md` §10, §11 y §11.9 |
| Ronda 4 | Auditor-Claude: **APROBADO CON OBSERVACIONES** (H4-01 BAJO, H4-02…H4-05 INFO) · Codex: **RECHAZADO** sin ALTO (H-17 MEDIO, H-18 MEDIO, H-19 BAJO) → **OBSERVADO** (2 MEDIO). La mesa despachó la ronda 5 mínima (M-UI-01) |
| Ronda 5 | Auditor-Claude: **APROBADO CON OBSERVACIONES** (H5-01 BAJO, H5-02…H5-05 INFO) · Codex: **APROBADO CON OBSERVACIONES** (H-20 BAJO, H-21 BAJO) |
| Independencia | Claude no abrió la ronda 4 ni la 5 de Codex antes de su veredicto (`grep -c` declarado en `:535` y `:724`). Codex declara auditar a ciegas (`:345`, `:448`) |
| Ejecución | Auditor-Claude ejecutó todo en snapshots propios: `+216 ~1` (r4) y `+219 ~1` (r5), línea base de E-22 regenerada en su propia copia `git archive b36bd99` e idéntica byte a byte, 6 + 7 mutaciones propias y sondas físicas en las dos versiones. **Codex no pudo ejecutar Flutter en ninguna ronda** (sandbox: `CreateFile failed 5`). Su parte dinámica descansa en la evidencia de la mesa y de Auditor-Claude, pero en la r5 regeneró `inventario_base.dart` con `generar_base.py` y le salió idéntico byte a byte al fixture. Es una auditoría externa real, aunque estática: no aplica `PENDIENTE_DE_AUDITORIA_EXTERNA` |
| **Veredicto final del paquete** | **APROBADO CON OBSERVACIONES (doble)**, pendiente de la aceptación escrita del usuario de la tabla §10.8. Cero CRÍTICO, cero ALTO y cero MEDIO abiertos. Quedan 2 BAJO de la prueba (H5-01, H-20) y residuales BAJO/INFO ya presentados |
| Estado del ciclo | `APROBADO_CON_OBSERVACIONES` (doble). Pasa a `APROBADO` cuando el usuario firme §10.8. Rondas 3, 4 y 5 **sin commit** (solo `34a940c` es local). Commit y push esperan el permiso del usuario (CLAUDE.md §9) |

### 10.1 · Contexto leído (Paso 0)

- `CLAUDE.md` (§4, §6, §9), `AGENTS.md` (§2 y §3) y `2026-11-27-ui-decisiones.md` (UI-01…UI-15 y M-UI-01).
- `2026-11-27-ui-cierre.md` completo (incluido §9), este cierre hasta §9.9 y `-cambios.md` §10, §11 y §11.9.
- Las secciones «Ronda 4» y «Ronda 5» de los dos informes de auditoría, leídas completas.
- Código, en solo lectura: `meta_detalle_screen.dart:219-228`, `teclado_pin.dart:113-120`, `recolector_semantico.dart:164` y `:228-237`,
  `tarjeta_visual.dart:51-57`, `app_theme.dart:462` y `README.md:103`.
- **No abierto:** `backend/` (otro paquete), `backend/data/` y `Documentos/`.

### 10.2 · Verificación propia del Líder (solo lectura)

| # | Comprobación | Resultado |
|---|---|---|
| 1 | `git diff --name-only b36bd99 -- lib/fake lib/app/router.dart lib/core/money lib/core/di lib/core/util 'lib/features/*/data' 'lib/features/*/domain' 'lib/features/*/presentation/*_providers.dart' pubspec.yaml pubspec.lock` (en `mobile/ahorra_mas_app`) | **Vacío** (UI-13) |
| 2 | H-18: `meta_detalle_screen.dart:223` | `container: true` alrededor de `_SelectorCuenta`, como se declaró |
| 3 | ROL-1: `teclado_pin.dart:118` | `enabled: onTap != null`. `onTap` sigue con la condición `habilitado` de la base |
| 4 | §11.9: `README.md:103` y `app_theme.dart:462` | Dice «219 pruebas» y «solo en Windows, Linux y Fuchsia (app o web…)». H-21, H5-03 y H5-04 quedan **cerrados** |
| 5 | H5-01: `recolector_semantico.dart:164` | Sigue `contains('/ahorra_mas_app/lib/')`. **Abierto** (BAJO) |
| 6 | H-20: `recolector_semantico.dart:228-237` | El `Listener` cuenta `onPointerPanZoomStart` y no cuenta `…PanZoomUpdate` ni `…PanZoomEnd`. **Abierto** (BAJO) |
| 7 | `git diff --stat b36bd99 -- lib/features/pagos/presentation/widgets/tarjeta_visual.dart` | Vacío. El giro sin acción semántica (`:51-57`, `Semantics(button, excludeSemantics)` sobre `GestureDetector(onTap)`) es **preexistente** |
| 8 | `git ls-files mobile/ahorra_mas_app/test/capturas/goldens` y `git log -1` de esa ruta | **37 PNG (4,95 MB) versionados en `34a940c`**, en contra de la recomendación del cierre `2026-11-27-ui` §5 (C-11). La carpeta `2026-11-27-ui-evidencias/` mide 30,75 MB: 208 archivos versionados, y `libreta-r3/`, `libreta-r4/` y `libreta-r5/` siguen sin seguimiento |

**NO EJECUTADO** por el Líder: `flutter analyze`, `flutter test`, capturas, lector de pantalla y dispositivo (soy de solo lectura). Me apoyo en
`+219 ~1` reproducido por Auditor-Claude (`:752`) y por el Carpintero tras §11.9 (`-cambios.md:872`).

### 10.3 · Ronda 4: hallazgos consolidados (deduplicados por archivo:línea + regla)

Rutas Dart relativas a `mobile/ahorra_mas_app/`.

| ID | Claude | Codex | **Consolidado** | Archivo:línea | Regla | Decisión y estado |
|---|---|---|---|---|---|---|
| **CL-38** | H4-01 BAJO | H-18 MEDIO | **MEDIO** | `meta_detalle_screen.dart:209-224`; `inventario_base.dart` (REN-3) | UI-13 (I-39), accesibilidad | El nodo del selector absorbía la Ruta del día (328×428). Se corrigió en la r5 con `Semantics(container: true)` y se retiró REN-3. **Cerrado por los dos** (Claude `:802`, Codex `:467`) |
| **CL-39** | H4-02 INFO | H-17 MEDIO | **MEDIO** | `recolector_semantico.dart`, `inventario_interacciones_test.dart` | UI-13, E-22, AGENTS §2 G | El inventario no veía gestos sin semántica, roles ni destino exacto. Se corrigió en la r5 con (a') gestos ocultos más la cuenta por tipo, roles en cada entrada, URI exacta y punto sin texto. **Cerrado por los dos** (Claude `:803-806`, Codex `:468-470`). Lo que queda son límites: CL-45 y CL-49 |
| **CL-40** | — | H-19 BAJO | **BAJO** | `DESIGN.md:342`; `app_theme.dart:465-474` | Coherencia de docs | Fuchsia faltaba en la guía. Ahora `DESIGN.md:342` lo dice. **Cerrado** (Claude `:808`, Codex `:472`). El comentario del tema quedó en CL-47 |
| CL-41 | H4-03 INFO | — | **INFO** | `docs/contrato-api.md`, `docs/contrato-simuladores.md` | Atribución | El diff de los contratos es del paquete R-02, no de este. Para `ui-libreta`, el comando 5 de §9.6 se lee **sin** los contratos (#1 de §10.2). Sin acción |
| CL-42 | H4-04 INFO | — | **INFO** | `lecturas_tasa_test.dart` (c) | UI-13, M-a | La relectura al volver al Cofre es el mecanismo de Riverpod 3 que ya regía en la base. Lo nuevo es la lectura en sí, que queda en **M-a** |
| CL-43 | H4-05 INFO | (I-09…I-16, sin hallazgo) | **INFO** | `libreta.dart:241`, `:299` | UI-13 (latente) | `EncabezadoFolio.onTap` y `EstadoVacio.alAccionar` no tienen usos. E-22 vigila que no vuelvan. Pasa a R-04 |

### 10.4 · Ronda 5: hallazgos consolidados

| ID | Claude | Codex | **Consolidado** | Archivo:línea | Regla | Decisión y estado |
|---|---|---|---|---|---|---|
| CL-44 | H5-02 INFO | H-20 (2.ª parte) | **INFO** | `-cambios.md` §11.7 | Exactitud de la entrega | La frase sobre `--track-widget-creation` era inexacta: sin seguimiento la prueba **falla** (`+5 -5`). Se corrigió en §11.9 #3. **Cerrado** |
| **CL-45** | (H5-05, límite) | H-20 (1.ª parte) BAJO | **BAJO** | `recolector_semantico.dart:228-237` | E-22, AGENTS §2 G | Un `Listener` cuyo único callback sea `onPointerPanZoomUpdate`/`End` (trackpad) no entra en ninguna lista. Hoy no hay ningún `Listener(` en `lib/` (Claude `:832`). **Residual**, §10.8 |
| CL-46 | H5-04 INFO | H-21 BAJO | **BAJO** | `README.md:103` | CLAUDE §0.7 | 216 → 219. Se corrigió en §11.9 #1 (verificado, §10.2 #4). **Cerrado** |
| CL-47 | H5-03 INFO | — | **INFO** | `app_theme.dart:462` | Coherencia con `DESIGN.md:342` | Comentario alineado en §11.9 #2. **Cerrado** |
| **CL-48** | H5-01 BAJO | — | **BAJO** | `recolector_semantico.dart:164` | Robustez de la prueba | Si la app se copia a una carpeta con otro nombre, la prueba da un rojo falso (`+214 -5`). Falla en el lado seguro y no aprueba nada indebido. CI y el repo usan `mobile/ahorra_mas_app`. **Residual**, §10.8 |
| CL-49 | H5-05 INFO | (`:461`, NO EJECUTADO) | **INFO** | `inventario_interacciones_test.dart`; `tarjeta_visual.dart:51-57` | Límites declarados, UI-02 | (1) No se recorren diálogos, hojas ni pasos posteriores al pago (MA5-7 pasa). Esos grupos se revisaron a mano en §9.5. (2) El giro de `TarjetaVisual` no responde al doble toque del lector; es preexistente. **Residuales**, §10.8 |

**Bloqueantes (unión de CRÍTICO/ALTO), rondas 4-5:** ninguno. **MEDIO abiertos:** ninguno (CL-38 y CL-39 cerrados en la r5).

### 10.5 · Resolución de desacuerdos (con evidencia del código)

- **CL-38: MEDIO (Codex H-18) frente a BAJO (Claude H4-01) → MEDIO.** Claude sostuvo que UI-13 no exige paridad semántica. Codex lo
  trató como un cambio en I-39. Resuelvo con el inventario de la base: en `b36bd99`, el nodo accionable se llamaba «Cuenta de origen del
  apartado» (`inventario-b36bd99.detalle.txt:134`). En la r4, un doble toque del lector **en cualquier punto de la tarjeta de la Ruta**
  abría el selector (sonda #11 de Claude). Para quien usa lector, eso es una interacción distinta, y UI-13 la prohíbe. Además, la mesa
  ya lo había corregido (M-UI-01). Prevalece la severidad mayor.
- **CL-39: MEDIO (Codex H-17) frente a INFO (Claude H4-02) → MEDIO.** En §9.8 este Líder hizo de E-22 la condición de entrada de toda
  ronda de presentación. Un punto ciego del instrumento que guarda UI-13 pesa como MEDIO, no como INFO. Además, Codex encontró un delta
  real que el inventario no mostraba: el rol `button` de las teclas del PIN, que hoy es ROL-1. Prevalece MEDIO.
- **CL-46: BAJO (Codex) frente a INFO (Claude) → BAJO**, ya cerrado. **CL-45:** solo Codex lo vio. Lo verifiqué en `:228-237` (§10.2 #6).

### 10.6 · Registro de ROL-1 (decisión del Carpintero aceptada)

| Campo | Valor |
|---|---|
| Qué | `_Tecla` (`teclado_pin.dart:113-120`) se envuelve en `Semantics(label, button: true, enabled: onTap != null)`. El lector dice «1, botón», y con el teclado ocupado anuncia las teclas como inhabilitadas |
| Por qué es solo semántica | El `InkWell(onTap: habilitado ? … : null)` es el de la base (`:65`, `:90`), y `Semantics` no interviene en el *hit testing*. La sonda física de Auditor-Claude da resultados idénticos en `b36bd99` y hoy: `150/1` con el teclado habilitado, `/0` ocupado, y 11 nodos `tap` frente a 0 (`-auditoria-claude.md:793-794`) |
| Postura de los auditores | Claude: **aceptado** bajo UI-13 (`:810-815`). Codex: **aceptable bajo UI-13** (`:471`) |
| Control | Declarado en `inventario_base.dart:38-86` (`cambiosDeRol` y lista blanca del PIN ocupado). M-R5-6, M-R5-7 y MA5-5 rompen la prueba si cambia |
| Decisión del Líder | **Aceptado como solo semántica.** Lo tomó la mesa en modo autónomo, así que queda en la tabla §10.8 para que el usuario lo ratifique. La mesa lo registra como M-xx en `-decisiones.md`. Revertirlo es trivial (`-cambios.md` §11.7) |

### 10.7 · Veredicto final

- **Paquete `2026-11-27-ui-libreta`: APROBADO CON OBSERVACIONES (doble)**, pendiente de la aceptación escrita del usuario.
  - Se cumplen las condiciones de §9.9: E-13…E-22 cerrados (r4), H-17, H-18 y H-19 cerrados (r5), y cero CRÍTICO, ALTO y MEDIO.
  - E-22 compara de verdad con `b36bd99`: la línea base salió idéntica en tres generaciones independientes (Carpintero, Auditor-Claude y el generador de Codex).
  - UI-13 se cumple: frente a la base, la única acción nueva es el «Reintentar» de UI-12 (M-b). Los únicos cambios declarados son de rótulo (REN-1, REN-2 y REN-4) y de rol (ROL-1).
  - No puede ser `APROBADO` pleno mientras sigan sin firmar M-a, M-b, ROL-1 y los residuales de §10.8.
- **Paquete `2026-11-27-ui`: APROBADO CON OBSERVACIONES (doble)** por absorción.
  - Su ALTO C2-01 y sus MEDIO C2-02 y C2-03 se cerraron en la Rebanada 0, igual que C2-05 y C2-07 (Claude r1 `:156-162`, Codex r1 `:114-117`). C2-04 quedó parcial y su resto es R0-4b.
  - El estado final se declara en `2026-11-27-ui-cierre.md` §10. Sus residuales entran en la misma tabla §10.8.
- **Observaciones del veredicto:**
  - Ningún agente probó con lector real, teclado físico ni dispositivo.
  - Codex nunca pudo ejecutar Flutter.
  - Antes de la demo conviene ensayarla en el emulador Android (§10.8, V-01).

### 10.8 · Tabla única de PENDIENTE DE USUARIO (paquetes `2026-11-27-ui` y `2026-11-27-ui-libreta`)

Recomendación: **Aceptar** = queda como está y se firma. **Después** = se acepta para la demo y se corrige en un ciclo posterior al 2026-12-01.
Ninguna fila es CRÍTICO, ALTO ni MEDIO.

| # | ID | Qué es (una línea) | Recomendación |
|---|---|---|---|
| 1 | **M-a** (CL-31) | La app lee `GET /tasas/hoy` (endpoint que ya existía) en Cofre, Cuenta, Pagar, Detalle, flujo y comprobante, y la refresca en gestos existentes. Lo acota E-17 | **Aceptar** (ratificar) |
| 2 | **M-b** (I-32) | «Reintentar» de los asientos del Cofre, reintento de la lectura de UI-12 | **Aceptar** (ratificar) |
| 3 | **ROL-1** | Las teclas del PIN se anuncian como botón y, si el teclado está ocupado, como inhabilitadas. El toque no cambia (§10.6) | **Aceptar** (ratificar) |
| 4 | **R-01** = R0-4b (C2-04 parcial, Codex H-08) | Con `FAKE_API=true`, un pago rechazado muestra «(habría sido Bs 30,00 ≈ $0,06)». Con el núcleo real no pasa (`fake_api.dart:1713`) | **Después** (una línea, si se autoriza tocar la FakeApi). En la demo con `FAKE_API`, no mostrar un rechazo |
| 5 | N-02 = C-13 | El motivo de rechazo sale como «…origen.. No se debitó» (doble punto, FakeApi) | **Después** (mismo ciclo que R-01) |
| 6 | R-02 (CL-08) | El azul sello de los gráficos está a 2,76:1 sobre la hoja clara. Solo pinta marcas, con leyenda visible (A-5) | **Aceptar** (se revalida en R4) |
| 7 | R-03 (CL-13) | El aviso del Espejo sale duplicado. El literal obligatorio está y es preexistente | **Después** (ciclo de textos) |
| 8 | R-04 (CL-18, CL-25, CL-43) | Pulido INFO: `Estampar` en cada montaje, escalera esquemática, estado triplicado en el talón, Pagar/Detalle/Racha en tarjeta, 1280 px, H2-03/05/07/08 y callbacks sin usos | **Aceptar** |
| 9 | R-06 = H2-02 (CL-23) + C2-06 | A 1,3×, el rótulo de la meta destacada y algunas cifras Bs se parten o se encogen | **Después** (R4) |
| 10 | C2-08 | Comisiones de céntimos muestran «≈ $0,00». La aritmética es correcta | **Después** (R4: «≈ < $0,01») |
| 11 | C2-09 | La rúbrica de la tasa en Pagar queda fuera de pantalla al bajar al historial. Cumple la regla | **Aceptar** |
| 12 | N-01 + C-04 + N-07 | Texto grande y anchos estrechos: «Cofre Pro…» a 1,3×, píldora cortada a 1,3× y pestaña «Recompensas» recortada a 360 dp | **Después** (R4) |
| 13 | N-04 | «Pasar página» solo en Windows, Linux y Fuchsia. Android e iOS usan la transición del sistema, que trae el gesto de volver (E-1) | **Aceptar** (es lo que pide UI-13) |
| 14 | N-05 | «a tasa BCV 27 nov» aparece dos veces en la meta destacada | **Aceptar** |
| 15 | N-03 | Tras «Apartar», la meta del día pasa a la siguiente pendiente (comportamiento de la base) | **Aceptar** |
| 16 | N-06 | `recorrido_test.dart:73` toca el Espejo sin `ensureVisible`: es frágil si crece la meta del día | **Después** |
| 17 | TarjetaVisual (CL-49) | La tarjeta se anuncia «Toca para ver el reverso», pero el doble toque del lector no la gira (preexistente) | **Después** (R4) |
| 18 | H5-01 (CL-48) | La prueba de inventario exige que la carpeta se llame `ahorra_mas_app`. Con otro nombre da un rojo falso | **Aceptar** para la demo. **Después**: una línea |
| 19 | H-20 (CL-45) | El inventario no ve un `Listener` de trackpad (`onPointerPanZoomUpdate`/`End`). Hoy no hay ninguno | **Después** |
| 20 | CL-49 (H4-02.3, MA5-7) | El inventario no recorre diálogos, hojas ni pasos posteriores al pago. Se revisaron a mano en §9.5 | **Aceptar** (límite declarado) |
| 21 | C-10, C-12, C-14 | `liveRegion` «Cargando…» repetidos, canje pintado en color peligro y la app abierta durante el cambio de día en Caracas | **Después** (cola) |
| 22 | C-11 goldens | 37 PNG (4,95 MB) de `test/capturas/goldens/` quedaron versionados en `34a940c`. Las evidencias `libreta-r3…r5` siguen sin seguimiento | **Decidir antes del próximo commit.** Recomiendo versionar las evidencias de `docs/auditorías/` y, después de la demo, sacar los goldens del índice |
| 23 | UI-02 · R4 diferida | Accesibilidad del PIN, mínimos de 48 dp, escalado de texto y riel tablet/web (incluye las filas 9, 10, 12 y 17) | **Después** (ciclo R4) |
| 24 | V-01 · NO EJECUTADO | No se probó con lector real, teclado físico ni emulador o dispositivo. Codex nunca ejecutó Flutter | **Aceptar**, ensayando la demo en el emulador Android (`flutter run` y `--dart-define=FAKE_API=true`) antes del 2026-12-01 |

R-05 (E-10…E-12) está **cerrado**: se aplicó en la ronda 2. M-UI-01 ya quedó registrada por la mesa.

### 10.9 · Autocrítica del Líder

- Consolidé E-22 (§9.6) sin exigir que el recolector mirara roles, gestos sin semántica ni destinos exactos. Codex lo vio en la r4, y le costó
  al paquete una ronda más (la 5). Un instrumento de paridad debe definir primero **qué** compara (acción, rol, destino, gesto) y después cómo.
- En §9.6 no fijé que REN-n solo se aceptara para renombres de texto **sin** cambio de agrupación. Así entró REN-3, que tapaba CL-38.

### 10.10 · Lo que falta para `APROBADO` pleno

1. La aceptación escrita del usuario de las 24 filas de §10.8. Las marcadas **Después** se aceptan para la demo y van a la cola.
2. La mesa registra ROL-1 (y, si quiere, M-a y M-b ratificadas) como M-xx en `2026-11-27-ui-decisiones.md`.
3. Commit de las rondas 3-5 solo con permiso del usuario, decidiendo antes la fila 22 (goldens y evidencias).
