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
