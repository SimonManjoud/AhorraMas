# 2026-11-27-ui-libreta · Plan del Líder: rediseño visual «Libreta de ahorro» (app Flutter)

| Campo | Valor |
|---|---|
| Proyecto | Ahorra+ · Impulsa Tech, C.A. |
| Autor | Líder (arquitecto y director de arte, subagente Claude) |
| Fecha | 2026-11-27 |
| Rama / base | `ui-mejoras` (sin commit), sobre el árbol de la ronda 2 del paquete `2026-11-27-ui` |
| Decisiones del usuario | `2026-11-27-ui-decisiones.md`: UI-05 (rechazo visual, rediseño real), UI-06 (dirección «Libreta de ahorro», 5 pantallas), UI-07 (demo 2026-12-01, cierre el lunes 30; CI y R-02 tienen prioridad hasta el domingo 29). Siguen vigentes UI-01 (solo frontend Flutter) y UI-02 (R4 diferida) |
| Paquete previo | `2026-11-27-ui-*`: su cierre (§9, ronda 2) queda **OBSERVADO**, y sus correcciones abren este plan como **Rebanada 0** |
| Estado | `PLAN` → Fase B (Carpintero) → doble auditoría en paralelo del paquete completo (Rebanada 0 + rediseño) |

**Idea central en una frase:** *Ahorra+ es tu libreta de ahorro venezolana: una tapa vino cosida que se abre a hojas pautadas
donde cada monto se asienta en su renglón numerado, en Bs y en US$, y donde cada logro y cada pago quedan estampados con un sello de
tinta.*

---

## Paso 0 · Contexto leído

- **Mandato y reglas:** `CLAUDE.md` (§4 restricciones, §5 Cofre, §7 Flutter, §8 verificación), `AGENTS.md` (estructura y
  checklist), `README.md`, `PRODUCT.md` (usuario 22-40 años, Android, voz y avisos), `DESIGN.md` completo (frontmatter, Overview
  v2, Named Rules, componentes, Do's and Don'ts) y `docs/contrato-api.md` §2-§4 (`/consolidado`, `/tasas/hoy`, metas, aportes,
  racha, sello, `/espejo-impacto`, pagos).
- **Paquete previo completo:** `2026-11-27-ui-plan.md`, `-decisiones.md` (UI-01…UI-07), `-cambios.md` (incluida la §9), ambas
  auditorías (rondas 1 y 2) y `-cierre.md`, al que este Líder añadió la §9 (consolidación de la ronda 2).
- **Código de presentación abierto:** `lib/core/theme/app_theme.dart`, `lib/core/widgets/{libreta,comunes,dinero_widgets,
  teclado_pin}.dart`, `features/auth/presentation/login_screen.dart`, `features/consolidacion/presentation/{home_screen.dart,
  widgets/grafico_posicion.dart}`, `features/cofre/presentation/{cofre_screen,espejo_screen}.dart` y
  `widgets/{cofre_widgets,boton_apartar}.dart`, `features/pagos/presentation/{resultado_pago,pago_tdc_flow_screen}.dart`,
  `cofre_providers.dart` (existe `aportesProvider`), `cofre_models.dart` (`Aporte`, `EspejoImpacto`), `fechas.dart`,
  `fake_api.dart:1205-1250` y `:1700-1722`, `pubspec.yaml` (fuentes Archivo 400-800 y ArchivoCondensado 600-800 ya empaquetadas).
- **Pruebas abiertas:** `test/widget/{rediseno,estados_ui,flujos,cofre_ui,pagos_ui,recorrido}_test.dart`, `helpers.dart` y el arnés
  `test/capturas/{arnes_capturas,capturas_test}.dart` (`@Tags(['capturas'])`, omitido por defecto en `dart_test.yaml`).
- **Capturas revisadas:** `docs/auditorías/2026-11-27-ui-evidencias/despues-r2/` (login, PIN, Inicio claro/oscuro, Cofre, Espejo y
  Resultado) y `.impeccable/review/` (la **versión 1** que el usuario descartó: Inicio y Cofre con guilloché, reglas verticales y
  monoespaciada). `.impeccable/review/v2/` contiene la v2.
- **Núcleo (solo lectura):** `ServicioTasas.java:51-74`, `ServicioPagos.java:155-165`, `PagoTdc.java:60-69`, `EstadoPago.java:17-27`.
- **Skills usadas de verdad:** `frontend-design` (proceso de dos pasadas y lista de «tells» de diseño generado),
  `ui-ux-pro-max` (`--design-system`, dominio `chart`, `ux`, `typography`, stack `flutter` y `pro-rules.md`) y `dataviz` (validador de
  paleta ejecutado; resultados en §2.7). **Descartado de ui-ux-pro-max, con su porqué:** el `--design-system` propuso
  *glassmorphism*, «azul de confianza + verde de ganancia» y la pareja Caveat/Quicksand. Las tres cosas contradicen la marca: el
  vidrio es la fintech genérica que el usuario rechazó, el verde es el «verde dinero» prohibido y la letra manuscrita infantiliza.
  **Sí se adoptó:** dona con un máximo de 6 porciones y la barra apilada como alternativa (dominio `chart`), duración de movimiento
  según el contexto y no un único valor (`ux`), y la lista previa a la entrega de `pro-rules.md` (contraste en ambos temas,
  movimiento reducido, texto dinámico, objetivos de 48 dp).
- **No abierto:** `backend/data/`, `Documentos/`, `C:\dev\Fintech-s3fix`. No se ejecutó Flutter: dos auditores estaban trabajando
  sobre este árbol.

---

## 0 · Rebanada 0 — cierre de la ronda 2 del paquete `2026-11-27-ui` (OBLIGATORIA, va primero)

Viene de `2026-11-27-ui-cierre.md` §9. El Carpintero la implementa **antes** del rediseño, en el diseño actual, con sus pruebas. La
doble auditoría del paquete libreta la **re-verifica en el diseño nuevo**: si una rebanada posterior reescribe la pantalla, el
criterio se exige igual allí.

| # | Hallazgo (cierre §9) | Severidad | Archivo:línea | Cambio | Prueba nueva o ajustada | Criterio de aceptación |
|---|---|---|---|---|---|---|
| **R0-1** | C2-01 (Codex H-03 / Claude H-R2-01) | **ALTO** | `pagos/presentation/pago_tdc_flow_screen.dart:187` | `subtitle: … Text(_conUsd(_cotizacion!.totalCts, rotular: true))`: el encabezado persistente del paso 2 lleva su fecha («Bs 1.002,77 (≈ $2,01 a tasa BCV 27 nov)»). Sin tasa sigue saliendo solo Bs (`_conUsd` ya lo hace). No se toca `_solicitud`, `_pagar`, `montoCts`, `Idempotency-Key` ni el step-up | `pagos_ui_test.dart`, grupo E-3: avanzar hasta el paso 3 (cotizar `1.000,77`, «Continuar», «Es correcto» sin pulsar) a 360×800 con **1,0× y 1,3×**: si `find.textContaining('≈ \$').hitTestable()` encuentra algo, entonces `find.textContaining('a tasa BCV 27 nov').hitTestable()` es `findsWidgets`, y el `RenderParagraph` del subtítulo no excede sus líneas. Con `tasaHoyProvider` en error: en el paso 3 `find.textContaining('\$').hitTestable()` no encuentra nada | En ningún paso del flujo (1 a 4) se ve un «≈ $» sin su fecha en pantalla, a 1,0× y a 1,3×. El `montoCts` enviado no cambia (`recorrido_test` sigue exigiendo `montoCts: 100077`) |
| **R0-2** | C2-02 (Codex H-05) | **MEDIO** | `cofre/presentation/widgets/cofre_widgets.dart:149`, `:199-221`, `:240-241`; `cofre_screen.dart:107-117`, `:151` | `MetaCard` recibe `tasaBsX10000` y `fechaTasa` opcionales (los pasa `CofreScreen`, desde el mismo `tasaHoyProvider` que ya usa el encabezado «Mis metas», `cofre_screen.dart:30`, `:76`: **una sola fuente de tasa por vista**, la lección de C-02). Con tasa, bajo «$112,40 de $300,00» va «≈ Bs … de ≈ Bs …» y junto a «Hoy toca $x» va «≈ Bs …». Sin tasa no se inventa ningún Bs. La insignia `SelloRectangular` sigue solo en USD (excepción vigente de `DESIGN.md`). La fecha ya está en la vista: el encabezado «Mis metas» la rotula con `Equivalencia.bsDeUsd(…, rotular: true)` | `cofre_ui_test.dart`: (a) Cofre con dos metas (la demo) y tasa: la `MetaCard` de «Fondo de emergencia» contiene «≈ Bs» y la vista contiene «a tasa BCV 27 nov»; (b) una meta **pausada** (sin `cuotaHoy`) con tasa general: también muestra «≈ Bs»; (c) `tasaHoyProvider` en error: ninguna `MetaCard` contiene «≈ Bs» y no aparece ningún Bs inventado | En «Mis metas», ningún monto va en una sola moneda cuando hay tasa; sin tasa, solo USD y ningún «≈ Bs». La insignia del sello sigue sin «Bs» (`cofre_ui_test.dart:334` intacta) |
| **R0-3** | C2-03 (Codex H-07) | **MEDIO** | `resultado_pago.dart:140`; `pagar_screen.dart:56`; `cuenta_screen.dart:120`; `core/widgets/dinero_widgets.dart:64-66` (`Equivalencia.rotulo` sin fecha); `cofre/presentation/crear_meta_screen.dart:152` (literal «a tasa BCV de hoy», hallado por el Líder) | Los rótulos dejan de llamar «de hoy» a una tasa que el núcleo puede devolver de un día anterior (`ServicioTasas.java:67-69`). Textos nuevos: resultado «…(tasa BCV vigente, no la del pago)»; Pagar «…(tasa vigente, no la de cada pago)»; Cuenta «…(tasa vigente, no la de cada movimiento)»; `Equivalencia.rotulo(null)` → «a tasa BCV vigente»; `crear_meta_screen.dart:152` usa `Equivalencia.rotulo(tasa.fecha)`. Se conservan, letra por letra, las subcadenas que fijan las pruebas: «Montos en Bs; equivalencia en USD», «a tasa BCV dd mmm», «no la del pago», «no la de cada pago», «Equivalencias a tasa BCV» | `pagos_ui_test.dart`: `ResultadoPagoView` con un pago del 13/11 y una tasa **del 27/11 consultada el 28/11** (la `Tasa` trae fecha 27/11): contiene «a tasa BCV 27 nov» y «no la del pago», y **no** contiene «de hoy». `cofre_ui_test.dart:123` cambia de «…a tasa BCV de hoy» a «…a tasa BCV vigente» (cambio de texto exacto y de igual rigor, justificado en `cambios.md`). `grep -rn "tasa de hoy\|BCV de hoy" lib/` → vacío | Ninguna vista afirma «de hoy» sobre una tasa; toda equivalencia lleva la fecha real de la tasa o «vigente» si el contrato no la trae. `DESIGN.md` (Dos Monedas) dice «tasa BCV vigente, con su fecha» |
| **R0-4** | C2-04 (Codex H-08 + hallazgo del Líder) | **BAJO** | `resultado_pago.dart:185-187` (comentario); `lib/fake/fake_api.dart:1713` (**una línea, autorizada por el Líder** por paridad, CLAUDE.md §7) | (1) El comentario dice la verdad: «La API publica la comisión **cobrada** (`PagoTdc.comisionCobrada()`): 0 en rechazo y reverso. La rama de comisión hipotética es defensiva». (2) `_PagoF.dominio`: `comisionCts: estado == EstadoPago.rechazado \|\| estado == EstadoPago.reversado ? 0 : comisionCts`, igual que `PagoTdc.java:66-69`. Nada más cambia en la `FakeApi` | `pagos_ui_test.dart`: rechazo **con el payload real** (`comisionCts: 0`) ⇒ «No se cobró», «Bs 0,00», `find.textContaining('habría sido')` vacío. La prueba defensiva actual (`:533-551`, comisión positiva) se conserva. `test/fake/fake_api_test.dart`: un pago con fondos insuficientes devuelve `comisionCts == 0` | La demo (`FAKE_API=true`) y el núcleo real muestran lo mismo en un rechazo. `test/fake/*` sigue verde |
| **R0-5** | C2-05 (Claude H-R2-03 / Codex H-09) | **INFO** (preexistente) | `cofre_widgets.dart:160-196` | **Se resuelve en la rebanada L3**, que rediseña `MetaCard`: la insignia y la etiqueta de estado pasan a un `Wrap` bajo el nombre cuando no caben | En `libreta_ui_test.dart` (L3): meta **pausada y sellada**, 360×800, fuente real y `TextScaler.linear(1.3)`: `takeException()` nulo y el nombre en ≤ 2 líneas; sigue habiendo una sola `SelloRectangular` | Ninguna meta (pausada, sellada o ambas) desborda ni parte el nombre palabra por palabra a 1,3× |
| **R0-6** | C2-07 (Claude H-R2-04, elevado por el Líder) | **BAJO** | `resultado_pago.dart:191` | `EstadoPago.enVerificacion` pasa a «Total de la operación» (como `desconocido`): `EstadoPago.java:21` permite `EN_VERIFICACION → CAPTURADO`, y la `FakeApi` ya descuenta el saldo en ese estado (`fake_api.dart:1232`). `pendiente` y `autorizado` siguen con «Total a debitar». El `switch` sigue exhaustivo y sin `default` | `pagos_ui_test.dart:109-117` y la tabla de `:267-269`: `enVerificacion` ⇒ «Total de la operación» y **ningún** «Total a debitar» (aserción más estricta; se justifica en `cambios.md`). `recorrido_test.dart:137` **no cambia**: ese «Total a debitar» es la cotización del paso 2 del flujo, no el Resultado | Ningún estado en el que el débito pudo ocurrir dice «a debitar». La explicación «en proceso de verificación… no necesitas repetirlo» no cambia |

**Residuales que la mesa presenta al usuario para su aceptación escrita** (cierre §9.3): **C2-06** (BAJO: cortes de línea dentro de
una cifra en oraciones como «(habría sido Bs 30,00 ≈ / $0,06)»; se arregla en R4 con espacios duros, porque toca ~20 aserciones de
texto exacto), **C2-08** (INFO: «≈ $0,00» para una comisión de Bs 2,00; R4) y **C2-09** (INFO: la rúbrica de Pagar queda fuera de
pantalla al bajar al historial; cumple «alcanzable en la misma vista»). **En el diseño nuevo**, toda cifra de un asiento va en un
`Text` de una línea que se encoge y no se corta (criterio A-6), así que C2-06 no puede aparecer en ningún renglón nuevo.

---

## 1 · Diagnóstico visual honesto: por qué se ve genérico

**La causa de fondo es una sola.** La v2 tomó la plantilla Material, *tarjeta blanca redondeada sobre fondo gris*, y le pintó
encima el color de la marca. «La Libreta» quedó como un nombre de tokens (`hoja`, `lámina`, `regla`), no como un objeto que se vea.
La v1 había intentado la libreta y el usuario la descartó. Leyendo sus capturas (`.impeccable/review/02-inicio-claro.png`,
`03-cofre-claro.png`), lo que falló fue la **ejecución**: un guilloché que ensuciaba todo el fondo, reglas verticales que la
convertían en hoja de cálculo, monoespaciada de terminal y rúbricas en mayúsculas espaciadas. La v2 tiró la idea junto con los
errores. Este plan recupera la idea sin repetir ninguno de esos errores (tabla en §2.1).

| Pantalla (captura `despues-r2/`) | Lo que se ve | Por qué es genérico |
|---|---|---|
| **Ingreso, paso 1** (`01-login-cedula-claro.png`) | Portada vino con degradado diagonal, tres chips con contorno («Tasa BCV del día», «Cofre Protector», «Solo lectura») y una tarjeta blanca de 28 px con sombra montada encima. Debajo, un vacío gris | Es la plantilla de *onboarding* fintech: un bloque de color con degradado, chips de beneficios y una tarjeta flotante con sombra. Nada dice «libreta»: el degradado convierte la tapa (un objeto) en un fondo de pantalla, y los chips son marketing en el lugar de la marca |
| **Ingreso, PIN** (`02-login-pin-claro.png`) | Chip con la cédula, una tarjeta «Mis bancos» y un teclado de 12 círculos blancos sobre gris | Es el teclado de PIN de cualquier banco. La tapa desaparece justo después de la portada: la continuidad del objeto se rompe en el segundo paso |
| **Inicio** (`03-inicio-claro.png`) | Tarjeta vino de 28 px con sombra y **anillos concéntricos** decorativos; debajo, una tarjeta blanca con una **dona de 236 px en 5 colores arcoíris** (azul, naranja, aguamarina, ámbar, rosa) | Es el *kit SaaS*: el total grande en una tarjeta con gradiente o decoración, y un gráfico de colores en otra tarjeta. Los anillos no significan nada. La paleta de gráficos no tiene relación con la marca: incluye **violeta** (`#6250D6`, el tono reservado del Sello: choca con *Un Sello*), **rojo** (`#E34948`, el tono de error) y **verde** (`#008300`, el «verde dinero» prohibido). La dona ocupa media pantalla y empuja hacia abajo lo más «libreta» que hay: la lista de cuentas |
| **Cofre** (`05-cofre-claro.png`) | Tres tarjetas blancas apiladas (meta, racha, Espejo), un botón píldora vino, una insignia lila con candado y 16 cuadritos vino de 28 dp | Todas las tarjetas pesan lo mismo, así que no hay jerarquía. La cifra del día («Hoy toca apartar $1,74») va en *headline* de 22 sp, igual que un título cualquiera. El Sello, el engranaje más original del producto, es una etiqueta *chip* de Material. El Espejo es un párrafo dentro de una tarjeta |
| **Espejo de Impacto** (`08-espejo-claro.png`) | Una frase de 30 sp en negrita, una etiqueta «Provisional» y **tres tablas de dos columnas** (etiqueta | valor) en tarjetas | Es el «corazón del diferencial» (CLAUDE.md §5.3) y se lee como un formulario de detalles. No hay una cifra protagonista ni nada visual que muestre el espejo (la tasa que sube contra el bolívar). La cifra que importa (Bs 2.487,69) va en 15 sp, dentro de una fila |
| **Resultado del pago** (`11-resultado-en-verificacion-claro.png`) | Un reloj de Material de 84 dp centrado, un título centrado, un párrafo centrado y una tarjeta con filas | Es la pantalla de éxito o error de cualquier app: icono gigante, título y tarjeta. No parece un comprobante. La línea de tiempo usa la línea vertical gris de Material |
| **Transversal** | Botones píldora de 52 dp, barra de navegación con indicador píldora rosa, radios de 24 y 28 en todo, fondo `#EEF2EE` liso | Un solo radio para todo, sin jerarquía, que es el «tell» n.º 4 de `frontend-design`. La píldora es el botón por defecto de Material 3 |

Lo que **sí** funciona y se conserva: el vino `#5C1726` (es reconocible), Archivo Condensed para la cifra de la tapa (es la única
cifra con carácter), el contenido de producto (posición global, «Protegido en divisas», Ruta del día, racha con colchones) y todas
las correcciones de negocio de R0–R3 (R-17, Dos Monedas, estados).

---

## 2 · Dirección de arte: «Libreta de ahorro»

### 2.1 · Concepto y principios

La libreta de ahorro bancaria venezolana es un objeto que el usuario de 22 a 40 años vio en la mano de sus padres: una **tapa de
vinilo vino, cosida al lomo, con una etiqueta blanca para el nombre del titular**, y dentro **hojas pautadas** con columnas de
fecha, concepto y monto, **renglones numerados en el margen**, cifras impresas en columna y **sellos de goma** de la agencia. Cada
pantalla de Ahorra+ es un momento de ese objeto:

| Momento | Pantalla | Gesto visual |
|---|---|---|
| La tapa cerrada | Ingreso | La pantalla entera es la tapa cosida, y la cédula se escribe en la **etiqueta del titular** |
| La libreta abierta | Inicio | La tapa queda arriba, a sangre, con la posición global; debajo, la **hoja de posición** con un asiento por cuenta |
| La hoja del cofre | Cofre | La cuota del día en cifra grande, el **Sello estampado** sobre la meta, la racha como fechas selladas y los **asientos** del cofre |
| El espejo | Espejo de Impacto | Una cifra protagonista y la **escalera de la tasa** (dos puntos reales del contrato) |
| El comprobante | Resultado del pago | Un **talón** con borde dentado y el estado **estampado** encima |

**Principios (cada uno corrige un error de v1 o de v2):**

| # | Principio | Corrige |
|---|---|---|
| P1 | **La hoja es la pantalla, no la tarjeta.** El contenido se organiza por encabezados de folio y renglones sobre el fondo. Las láminas blancas quedan solo para lo que en la vida real es *otro papel*: la etiqueta del titular, el talón del comprobante y la ficha de una porción | v2: tarjetas iguales sobre gris |
| P2 | **Renglones horizontales, nunca reglas verticales.** Las columnas se alinean por la cifra tabular, no por líneas | v1: hoja de cálculo |
| P3 | **Una cifra protagonista por pantalla**, en Archivo Condensed 800 de 52 a 64 sp. El resto de las cifras, en Archivo tabular de 14 sp | v2: todo en el mismo peso |
| P4 | **Nada de monoespaciada ni de rúbricas en mayúsculas.** Las mayúsculas solo existen dentro de una estampa, porque un sello de goma real las tiene | v1: aire de terminal y etiquetas espaciadas |
| P5 | **El fondo sigue liso.** La textura nace de objetos con sentido (costura, renglón, sello, borde dentado), nunca de un patrón de fondo | v1: guilloché |
| P6 | **El color con voz propia significa algo**: vino = la tapa y la acción; violeta = el Sello de compromiso; las tintas de estado (verde, rojo, gris) = el estado de un pago; las «tintas de libreta» = las cuentas en el gráfico | v2: arcoíris sin relación con la marca |
| P7 | **Una estampa grande por vista** (amplía *Un Sello*): el sello violeta en el Cofre, el estado en el comprobante y «Provisional» en el Espejo. Inicio e Ingreso no llevan estampas | Evita que el recurso se gaste |
| P8 | **El movimiento responde a un gesto**: se estampa al confirmar y se pasa la página al navegar. No hay entradas en cascada ni brillos | v2 y la lista de «tells» |

**Revisión de la pasada 1 contra el brief** (proceso de `frontend-design`): se compararon los tokens con los defaults que
produciría para «app fintech». Se cambiaron tres cosas: (1) el botón píldora, que es el default de M3, pasa a ser un rectángulo
de 10 px, como una ventanilla; (2) el gráfico arcoíris, que es el default de cualquier librería, pasa a usar las «tintas de libreta»;
(3) las etiquetas de columna en mayúsculas espaciadas, que serían el default de un *ledger* generado, pasan a minúsculas sin
espaciar. Se mantiene a propósito un rasgo que la lista de `frontend-design` marca como default (el renglón fino de una columna
densa, «tell» n.º 3), porque **el brief lo pide literalmente** («movimientos como asientos con renglones»). Lo que lo aleja del
periódico genérico es lo que solo tiene esta libreta: la tapa cosida, la numeración de renglón, el sello y la doble moneda en cada
asiento.

### 2.2 · Sistema visual: renglones, columnas de asiento y numeración

**Encabezado de folio** (`EncabezadoFolio`, nuevo): reemplaza al título de lámina. Lleva el título en Archivo 800 de 18 sp a la
izquierda, un detalle opcional a la derecha (cifra tabular de 12 sp en Tinta Gris; por ejemplo «al 27 nov» o «5 cuentas») y,
debajo, una **regla de 2 px en Tinta** a todo el ancho de la hoja, con 8 dp de aire arriba y 6 dp abajo. Es la línea impresa
del encabezado de un cuaderno.

**Cabecera de columnas** (`EncabezadoAsientos`, nuevo): una fila de 28 dp con los nombres de columna en Archivo 600 de 11,5 sp,
Tinta Gris, **en minúsculas con inicial mayúscula** («Nº», «Fecha», «Concepto», «US$», «Bs»). Debajo lleva una regla de 1 px en
Tinta Gris.

**Asiento** (`Asiento`, nuevo): un renglón de **mínimo 52 dp** (objetivo táctil de 48 dp o más) con una regla inferior de 1 px en
`regla` (`#B4C2B7` claro, `#4A574D` oscuro: es una línea, no un texto, y separa sin gritar).

```
 Nº  Concepto                              US$ / Bs
 ──────────────────────────────────────────────────
 01  ■ Nómina                               $30,94
       Cuenta corriente - VES - 4821   Bs 15.430,22
 ──────────────────────────────────────────────────   ← renglón 1 px
```

- **Columna Nº** (24 dp): número de renglón de dos dígitos («01», «02»…) en ArchivoCondensado 600 de 12 sp, tabular, Tinta Gris.
  Imita el número impreso en el margen de cada renglón de la libreta. Solo se usa donde el contenido **es** una secuencia: cuentas
  en el orden estable del consolidado (Inicio), aportes por fecha (Cofre) e historial del pago por `secuencia` (Resultado).
- **Columna Fecha** (52 dp, solo en asientos con fecha): «27 nov» en cifra tabular de 13 sp.
- **Columna Concepto** (flexible): el texto principal en Archivo 600 de 14,5 sp y el subconcepto en Archivo 400 de 12 sp Tinta
  Gris. Hace *ellipsis* en una línea.
- **Columna Monto** (alineada a la derecha, de 96 a 120 dp): **la cifra principal arriba** (Archivo 700 de 14,5 sp, tabular) y
  **la otra moneda debajo** (Archivo 500 de 12 sp, tabular, Tinta Gris). Así cumple *Dos Monedas* en cada renglón sin una tercera
  columna apretada. Cada cifra va en `FittedBox(scaleDown)` con `maxLines: 1`: **nunca se corta ni se parte**.
- **Total** (`ReglaTotal` + `Asiento` de total): **doble subrayado contable** (dos reglas de 1 px separadas por 2 dp, en Tinta)
  encima del renglón de total, con la cifra en ArchivoCondensado 700 de 26 sp. Es la convención contable de «cuadrado». **No** usa
  `Filete(doble: true)`, que `estados_ui_test.dart:142` prohíbe en el Espejo y en la Racha, y no se usa en el Espejo.

### 2.3 · Tipografía (solo las fuentes ya empaquetadas)

| Rol | Familia y peso | Tamaño | Uso |
|---|---|---|---|
| `cifraTapa` | ArchivoCondensado 800, tabular, `height` 0,95, `letterSpacing` −1,2 | 64 sp (se encoge con `FittedBox`) | Total en USD de la tapa de Inicio. Una por pantalla |
| `cifraHeroe` | ArchivoCondensado 800, tabular | 52 sp | «Hoy toca apartar» en el Cofre; pérdida evitada en el Espejo |
| `cifraTotal` | ArchivoCondensado 700, tabular | 26 sp | Total de un asiento, total del comprobante, dígitos del teclado (28 sp, 600) |
| `encabezadoFolio` | Archivo 800, −0,2 | 18 sp | Títulos de folio |
| `concepto` | Archivo 600 | 14,5 sp | Concepto de un asiento |
| `cifraAsiento` | Archivo 700 / 500, tabular | 14,5 / 12 sp | Montos de renglón |
| `columna` | Archivo 600, Tinta Gris | 11,5 sp | Cabecera de columnas, en minúsculas |
| `numeroRenglon` | ArchivoCondensado 600, tabular | 12 sp | «01», «02» |
| `estampa` | ArchivoCondensado 800, **MAYÚSCULAS**, `letterSpacing` +1,5 | 14 a 22 sp | **Solo** dentro de `SelloEstampado` |
| Cuerpo | Archivo 400 | 14 sp, `height` 1,45 | Explicaciones de 65-75 caracteres |

Las funciones `AppTheme.cifra` y `AppTheme.rubrica` siguen existiendo. Se añade `AppTheme.cifraCondensada({tamano, peso, color})`.

### 2.4 · La tapa vino

- **Color plano** `#5C1726` (oscuro `#7A2236`). **Se retiran** el degradado de la portada del ingreso, la sombra de la tapa de
  Inicio y los `AnillosTapa`. *Supera UI-04:* la mesa debe confirmarlo con el usuario como **UI-08** (§4.2). Si el usuario prefiere
  conservarlos, el plan funciona igual con el degradado; solo se pierde coherencia de objeto.
- **Costura** (`Costura`, `CustomPainter` nuevo): un pespunte de trazos de 6 dp con huecos de 4 dp, de 1,2 dp de grosor, en
  `sobreTapa` al 38 %, a 10 dp del borde. En el ingreso rodea la tapa entera; en Inicio corre solo a lo largo del borde inferior.
  Es decorativo (`ExcludeSemantics`) y va dentro de un `RepaintBoundary`.
- **Etiqueta del titular** (solo en el ingreso): un rectángulo de `superficie` (`#FBFCFA`) con 6 px de radio y un filete interior
  de 1 px en `reglaSuave` a 3 dp, como la etiqueta pegada en la tapa. Dentro van el selector V/E y la cédula.
- **Grabado**: «Libreta de ahorro» en Archivo 600 de 12 sp, `sobreTapaTenue`, `letterSpacing` +0,8. Se escribe en minúsculas:
  el grabado es la marca del objeto, no una rúbrica.
- Sobre la tapa, el botón primario se **invierte**: fondo `sobreTapa`, texto `tapa` (11,33:1).

### 2.5 · El sello estampado

`SelloEstampado` (nuevo, en `libreta.dart`) es la estampa genérica: un rectángulo con **doble contorno** (exterior de 2 px e interior
de 1 px a 3 dp), 3 px de radio, relleno transparente o `tinta` al 6 %, texto `estampa` en el **mismo color de tinta** y **sin
opacidad sobre el texto**, para que el contraste sea el real. Lleva:

- **Rotación** fija por uso: −4° para el Sello de compromiso, −6° para el estado del pago y +3° para «Provisional».
- **Desgaste**: un `CustomPainter` que pinta entre 10 y 14 motas de 1,2 a 2 dp con el color del papel **sobre el contorno, nunca
  sobre el texto**. Usa una semilla determinista (el *hash* del texto), así que las capturas y las pruebas son estables.
- **Semántica**: `Semantics(label: …, excludeSemantics: true)` con el texto en frase normal («Sellado: $50,00 hasta el 15 mar»).
  En el comprobante es decorativo (`ExcludeSemantics`): el título ya dice el estado.

| Uso | Tinta claro / oscuro | Texto |
|---|---|---|
| Sello de compromiso (`SelloRectangular`, se mantiene la clase y su API) | `sello` `#5A3E9E` / `#A794E8` | «SELLADO» + «$50,00 · hasta 15 mar» (solo USD, como hoy) |
| Pago capturado o conciliado | `exito` `#2F6B45` / `#8FD3A6` | «PAGADO» |
| Pago en proceso, pendiente, autorizado o con diferencia | `enProceso` `#47524A` / `#A9B8AD` | «EN PROCESO» o «EN REVISIÓN» |
| Pago rechazado | `peligro` `#A3271F` / `#FFB4A8` | «RECHAZADO» (es un error real, no un sello roto) |
| Pago reversado | `enProceso` | «REVERSADO» |
| Espejo provisional | `tintaGris` | «PROVISIONAL» |

Las **marcas de racha** (`MarcaDia`) también se ven estampadas: un cuadrado con 3 px de radio, una rotación determinista de ±2,5°
según el día y el número del día en `sobreTapa`. El **día colchón** conserva su contorno punteado en Tinta (cubierto, no fallo), y
el día sin aporte queda en `hojaHonda`. **Nunca rojo.**

### 2.6 · Paleta (sin colores base nuevos, salvo la de gráficos)

Se conservan **todos** los tokens de `AhorraColores` y sus pares de contraste ya probados. No se crea ningún color de interfaz
nuevo. Cambian los **roles**:

- **Hoja** `#EEF2EE` (oscuro `#111613`): pasa de «fondo gris detrás de tarjetas» a **papel de la libreta**, porque el contenido vive
  directamente encima. Es el verde pálido del papel de seguridad de una libreta.
- **Lámina** `#FBFCFA` (oscuro `#1A211C`): solo para «otro papel» (etiqueta del titular, talón del comprobante y ficha de la
  porción).
- **Regla** `#B4C2B7` (oscuro `#4A574D`): renglones (1,64:1 y 2,41:1 sobre la hoja: son líneas, no texto).
- **Tinta** `#1B1F1C`: la regla de folio de 2 px y el doble subrayado.

Contrastes medidos por el Líder con la fórmula WCAG (todos de texto ≥ 4,5:1): `tapa`/`sobreTapa` (botón invertido) 11,33; tinta/hoja
14,75; tintaGris/hoja 7,22; sello/hoja 7,09; exito/lámina 6,17; peligro/lámina 7,12; enProceso/lámina 7,93; sobreTapaTenue/tapa 7,46.
En oscuro: sello/hoja 7,01; exito/lámina 9,42; peligro/lámina 9,66; tintaGris/hoja 8,84; sobreTapaTenue/tapa 6,13; tapa/sobreTapa 8,62.

### 2.7 · Paleta de gráficos «Tintas de libreta» (sustituye al arcoíris)

Se reduce de 8 a **6 series** (`AppTheme.maxSeries = 6`; la 6.ª cuenta en adelante se pliega en «Otras», en gris). Es lo que
recomienda el dominio `chart` para una dona: un máximo de 6 porciones y la barra apilada si hay más. **Sin violeta** (reservado al
Sello), **sin rojo** (reservado al error) y **sin verde dinero**. Cada tinta tiene una historia de la libreta:

| Orden | Nombre | Claro | Oscuro |
|---|---|---|---|
| 1 | Azul bolígrafo | `#2F5BB7` | `#5A82D6` |
| 2 | Vino tinta | `#8A2A40` | `#BC4663` |
| 3 | Verde libreta (petróleo) | `#00856F` | `#25A386` |
| 4 | Ocre fechador | `#A8740C` | `#B88520` |
| 5 | Azul sello | `#3B9CC4` | `#3E9FC8` |
| 6 | Rosa vino | `#C2577E` | `#D07397` |
| Otras | Grafito | `#9AA59D` | `#6B756E` |

**Validación real** (`dataviz/scripts/validate_palette.js`, ejecutada por el Líder):

- Claro sobre lámina `#FBFCFA`: **ALL CHECKS PASS**. Luminosidad dentro de la banda, croma ≥ 0,10, CVD mínimo ΔE 9,9 (protan),
  visión normal mínima ΔE 17,8 y las 6 por encima de 3:1.
- Claro sobre hoja `#EEF2EE` (la dona ahora va sobre el papel): PASS, con un **WARN de contraste en «Azul sello» (2,76:1)**. Por
  eso la leyenda-lista con nombre y monto va siempre visible (la exige `dataviz`), y las porciones llevan 2 dp de separación.
- Oscuro sobre lámina `#1A211C` y sobre hoja `#111613`: PASS, con un **WARN de CVD en la franja de piso** (verde libreta ↔ vino
  tinta, ΔE 7,5 deutan). Es legal solo con codificación secundaria, y aquí la hay: la separación de 2 dp, la leyenda-lista y el
  número de renglón en cada asiento.

El color sigue a la cuenta (orden estable) y nunca a su tamaño. Las cifras y las etiquetas nunca usan el color de serie: van en
Tinta y Tinta Gris.

### 2.8 · Formas y elevación

| Token | Valor | Uso |
|---|---|---|
| Tapa | 0 (a sangre) | Ingreso e Inicio |
| Hoja / folio | 0, sin relleno | Secciones de contenido |
| Talón | 4 px + borde dentado arriba y abajo (dientes de 8 dp) | Comprobante del pago |
| Etiqueta | 6 px | Etiqueta del titular, etiqueta de tasa, ficha de la porción |
| Botón | **10 px**, 52 dp de alto | Primario (vino) y secundario (contorno de 1,5 px en Regla) |
| Estampa | 3 px | `SelloEstampado`, `MarcaDia` |
| Lámina por defecto (otras pantallas) | 24 → **14 px** + borde de 1 px en `reglaSuave` | Pagar, Cuenta, Detalle de meta, Racha y el flujo de pago, para que no choquen al navegar |
| Barra de navegación | indicador rectangular de 8 px en `primaryContainer` | Pestaña de libreta, no píldora |

La interfaz no lleva sombras. La única que queda es la de la tarjeta de crédito dibujada (es un objeto). La barra de navegación
cambia su sombra por una regla superior de 1 px en `reglaSuave`.

### 2.9 · Movimiento sobrio

| Gesto | Disparador | Animación | Movimiento reducido |
|---|---|---|---|
| **Estampar** | Aparece un `SelloEstampado` (resultado del pago, sello recién creado) y la marca del día tras «Apartar» | Escala 1,25 → 1,0 con `easeOutBack`, opacidad 0 → 1, 240 ms. Al terminar, `HapticFeedback.lightImpact()` **solo** en el comprobante y al sellar | Estado final inmediato, sin vibración |
| **Pasar página** | Navegar hacia adelante dentro de una pestaña (Cofre → Espejo, Pagar → Resultado) | `pageTransitionsTheme` con un `PageTransitionsBuilder` propio: la página nueva entra desde la derecha (de 0,12 a 0) con un borde de 1 px en `regla` en su lado izquierdo y la anterior se desplaza −0,04. 280 ms, `easeOutCubic`; al volver, 220 ms (salir más rápido que entrar) | `Duration.zero` |
| **Asentar** | Llega un aporte nuevo a los asientos del Cofre | El renglón nuevo entra con opacidad de 0 a 1 y un desplazamiento horizontal de 8 dp a 0 en 200 ms | Sin animación |
| Dona | Igual que hoy (barrido de 900 ms y selección de 280 ms) | Se conserva | Se conserva (ya lo respeta) |

**Se retiran** el `AnimatedSwitcher` con deslizamiento entre los pasos del ingreso (pasa a un fundido de 180 ms) y el rebote del sello
viejo (lo reemplaza «Estampar»). Todo pasa por `MediaQuery.maybeDisableAnimationsOf(context)`.

### 2.10 · Modo oscuro «Libreta de noche»

Es el mismo objeto de noche, no una inversión: la tapa `#7A2236` con costura en `sobreTapa` al 30 %; el papel `#111613`; los renglones
en `#4A574D`; la regla de folio en Tinta oscura `#E2EAE3`; el talón y la etiqueta en `#1A211C`; las tintas de estampa en sus pasos
oscuros (§2.5) y las tintas de gráficos oscuras (§2.7). Los contrastes están medidos en §2.6. Se captura cada pantalla en los dos
temas.

---

## 3 · Las cinco pantallas: bocetos, jerarquía y widgets

Ancho de referencia: 360 dp. El margen lateral de la hoja pasa de 16 a **20 dp**, porque es el margen de un papel. `[x]` es el botón
primario; `▓` es la tapa vino; `┄` es la costura; `━` es la regla de folio de 2 px; `─` es el renglón de 1 px; `═` es el doble
subrayado.

### 3.1 · Ingreso, paso 1: la tapa cerrada (`login_screen.dart`)

```
▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓   ← la pantalla entera es la tapa (a sangre)
▓ ┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄ ▓   ← costura a 10 dp del borde
▓ ┆ [▣] Ahorra+                 Modo demo  ┆ ▓   ← logo invertido; «Modo demo» como etiqueta
▓ ┆                                        ┆ ▓
▓ ┆ Libreta de ahorro                      ┆ ▓   ← grabado, 12 sp, sobreTapaTenue
▓ ┆ Hola de nuevo                          ┆ ▓   ← Condensed 800, 48 sp (texto exacto intacto)
▓ ┆ Todo tu dinero en Bs y USD, a tasa     ┆ ▓
▓ ┆ BCV, en una sola libreta.              ┆ ▓
▓ ┆                                        ┆ ▓
▓ ┆ ┌──────────────────────────────────┐   ┆ ▓   ← ETIQUETA DEL TITULAR (lámina, 6 px,
▓ ┆ │ Ingresa con tu cédula            │   ┆ ▓      filete interior de 1 px a 3 dp)
▓ ┆ │ Luego te pediremos tu PIN.       │   ┆ ▓
▓ ┆ │ [V|E]  12.345.678                │   ┆ ▓   ← `login-cedula`, cifras Condensed 28 sp
▓ ┆ │ ──────────────────────────────── │   ┆ ▓   ← renglón donde se «escribe»
▓ ┆ └──────────────────────────────────┘   ┆ ▓
▓ ┆ [   Continuar  →   ]  (invertido)      ┆ ▓   ← `login-continuar`: fondo sobreTapa, texto vino
▓ ┆                                        ┆ ▓
▓ ┆ ¿No tienes cuenta? Regístrate          ┆ ▓
▓ ┆ 🔒 Ahorra+ nunca te pedirá la clave    ┆ ▓
▓ ┆    de tu banco.                        ┆ ▓
▓ ┆ Demo: V-12.345.678 - PIN 1234          ┆ ▓
▓ ┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄ ▓
▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓
```

- **Jerarquía:** saludo → etiqueta del titular (la única superficie clara) → Continuar. Los tres chips de beneficios **se retiran**:
  eran marketing, y la frase ya dice lo mismo. «Tasa BCV del día» también era un «de hoy» impreciso (C2-03).
- **Lo memorable:** la etiqueta blanca pegada en la tapa cosida.
- **Texto en la tapa:** `sobreTapa` (cuerpo) y `sobreTapaTenue` (≥ 7,46:1). El aviso de sesión expirada va en `peligro` oscuro
  `#FFB4A8` sobre la tapa (contraste por verificar en la prueba de pares, ≥ 4,5:1; si no llega, va dentro de la etiqueta).
- **Widgets:** `TapaLibreta` (nuevo, `libreta.dart`: contenedor vino a sangre con `Costura` en rectángulo o solo abajo);
  `_EtiquetaTitular` (privado, nuevo, en `login_screen.dart`, sustituye a la tarjeta de `:216-288`); `_PortadaLogin` reescrito sin
  `LinearGradient` (si se aprueba UI-08); `_CampoCedula` con nuevo estilo y **sin cambios** de formateo, validación ni claves; se
  retira `_Beneficio`. El botón invertido usa `FilledButton.styleFrom(backgroundColor: c.sobreTapa, foregroundColor: c.tapa)`.

### 3.2 · Ingreso, paso 2: la libreta abierta en el PIN (`login_screen.dart`, `core/widgets/teclado_pin.dart`)

```
▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓   ← franja de tapa (88 dp) con costura inferior
▓ ←  [▭ V-12.345.678]                          ▓   ← `login-volver`; la cédula, en una etiqueta
▓ ┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄ ▓
  Hola de nuevo, María                          ← Archivo 800, 26 sp (texto exacto)
  Mis bancos (3)                          ⌄     ← `mis-bancos`: EncabezadoFolio pulsable
  ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
  01  Banco Ávila                        ••••   ← asientos (solo al desplegar)
  ──────────────────────────────────────────
  02  Banco Orinoco                      ••••
  ──────────────────────────────────────────
  03  CriptoAndes Exchange               ••••
  Activa Saldo rápido para ver aquí…
              Tu PIN de Ahorra+
          ▢  ▢  ▢  ▢  ▢  ▢                       ← casillas de 14×18 con raya inferior
                                                    (llena = punto vino), no círculos
     1        2        3                          ← teclado plano: dígitos Condensed 600
  ─────────────────────────────                     de 28 sp, sin relleno de círculo,
     4        5        6                            renglón de 1 px entre filas
  ─────────────────────────────
     7        8        9
  ─────────────────────────────
              0        ⌫
  [            Entrar            ]              ← `login-entrar` (botón de 10 px)
```

- **Jerarquía:** saludo → bancos que el equipo recuerda (si los hay) → PIN. La franja vino continúa el objeto del paso 1.
- **Widgets:** `TapaLibreta.franja` (variante compacta); `_MisBancos` y `_FilaBanco` como `Asiento` (las claves `mis-bancos` y los
  textos «Mis bancos (3)», «••••», «Saldo rápido activo», «Aún no conocemos tus bancos» no cambian); `PuntosPin` → casillas
  (mantiene `longitud`, `maximo` y `error`; el error va en `cs.error`); `TecladoPin` → teclas planas de **64×56 dp** (objetivo ≥ 48 dp)
  con *ripple* rectangular. Se mantienen las claves `pin-0`…`pin-9` y `pin-borrar`. `TecladoPin` y `PuntosPin` también se usan en el
  *step-up*: el cambio es solo visual y se captura allí (§5.4).
- **Seguridad:** las casillas nunca muestran el dígito (como hoy). Los montos de Mis bancos solo aparecen con Saldo rápido activo
  (sin cambios de lógica).

### 3.3 · Inicio: la libreta abierta (`home_screen.dart`, `widgets/grafico_posicion.dart`)

```
▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓   ← AppBar sobre la tapa (backgroundColor: tapa)
▓ [▣] Hola, María                       🔔     ▓      «Hola, María» intacto
▓                                              ▓
▓ Posición global · En 5 cuentas         👁     ▓   ← «Posición global» exacto; `tapa-ocultar`
▓ $432,92                                      ▓   ← cifraTapa 64 sp (`total-usd`)
▓ ≈ Bs 215.911,28                              ▓   ← 18 sp, sobreTapaTenue (`total-bs`)
▓                                              ▓
▓ Protegido en divisas                  66 %   ▓
▓ ███████████████████████░░░░░░░░░░░░          ▓   ← barra de 6 dp, extremos rectos
▓ ■ Divisas $285,90     ■ Bolívares $147,02    ▓
▓ ┌──────────────────────────────────────┐     ▓   ← etiqueta de tasa (6 px, borde de 1 px
▓ │ ⇄ 1 US$ = Bs 498,73 - Tasa BCV 27 nov │     ▓      en sobreTapa al 25 %). Único «Tasa BCV»
▓ └──────────────────────────────────────┘     ▓
▓ ┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄ ▓   ← costura inferior
                                                ← papel (hoja), margen de 20 dp
  Ruta de hoy - 27 nov                          ← Tinta Gris, 12 sp (texto actual)
  Viaje en marzo, hoy toca ·········· $1,47     ← guía punteada (GuiaPunteada existente)
  [ Apartar $1,47   Bs 733,14 ]                 ← BotonApartarCuota (10 px)
  y 1 más en tu Cofre

  ¿Dónde está tu dinero?               al 27 nov ← EncabezadoFolio
  ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
  Toca una porción o un renglón para ver el detalle.
                  ╭──────╮
               ╭──╯ En USD ╰──╮                 ← dona de 208 dp, hueco de 66 (igual que hoy),
               │   $432,92    │                    anillo de 26 dp (34 al tocar), sin esquinas
               ╰──╮ 5 cuentas╭──╯                   redondeadas, separación de 2 dp, «tintas»
                  ╰──────╯
  ┃ Nómina                              ✕       ← ficha de la porción (`detalle-porcion`):
  ┃ Banco Ávila · Banco · Cuenta corriente         lámina de 6 px con una barra de 4 dp del
  ┃ VES - 4821                                     color de la porción a la izquierda
  ┃ $30,94   Bs 15.430,22 - 7,1 % del total  Movimientos
  Nº  Concepto                        US$ / Bs  ← EncabezadoAsientos
  ──────────────────────────────────────────
  🏦 Banco Ávila                                ← institución (texto exacto, una vez)
  01 ■ Nómina                           $30,94  ← Asiento: muestra de color de 10 dp
       Cuenta corriente - VES - 4821 Bs 15.430,22   (cuadrada, en la columna Nº)
  ──────────────────────────────────────────
  02 ■ Ahorro en divisas              $200,50
       Cuenta en divisas - USD - …  Bs 99.995,79
  🏦 Banco Orinoco
  03 ■ Gastos del mes                  $97,79
  04 ■ Cuenta ahorro                   $18,29
  ₿ CriptoAndes Exchange   Solo lectura
  05 ■ USDT                            $85,40
  ══════════════════════════════════════════   ← ReglaTotal
      Total                          $432,92    ← cifraTotal 26 sp
                                 Bs 215.911,28
  🔗 3 instituciones vinculadas   Gestionar vínculos
  [ + Vincular bancos ]                          ← `btn-vincular` (contorno, 10 px)
  🔒 Ahorra+ nunca te pedirá la clave de tu banco.
     Sincronizado 27/11/2026 10:00
```

- **Jerarquía:** total en USD (cifra única de 64 sp) → «Protegido en divisas» (el porqué del producto) → la acción de hoy → la
  hoja de posición. La **lista de cuentas pasa a ser el centro** como asientos, y la dona baja a 208 dp como resumen del folio.
- **Dos Monedas por renglón:** cada asiento lleva USD arriba y **Bs debajo** (hoy lleva USD y %). El % se queda en la ficha y en el
  centro de la dona. Así se corrige además un incumplimiento latente de «ningún monto aparece solo» en la leyenda.
- **Pruebas que fijan esta pantalla, y cómo se respetan:** `find.text('Posición global')`, `find.text('Banco Ávila')` y
  `find.textContaining('Tasa BCV')` dan **exactamente uno** (`flujos_test.dart:44-48`, `rediseno_test.dart`): la cabecera del folio
  **no** dice «Posición global», la institución aparece una sola vez y la única «Tasa BCV» es la etiqueta de tasa. La geometría de
  la dona garantiza que el toque de `rediseno_test.dart` (radio 66 + 18 = 84 dp, a −90° + 0,12) cae en la primera porción: el hueco
  sigue en **66** y el anillo mide ≥ 24 (66 + 26 = 92 > 84). `find.textContaining('Nómina').first` debe seguir siendo el asiento
  pulsable que abre Cuenta (`recorrido_test.dart:57-59`, `cofre_ui_test.dart:197-199`): la ficha de la porción está cerrada al
  entrar, y el asiento va antes que cualquier otro «Nómina». Se mantienen las claves `total-usd`, `total-bs`, `tapa-ocultar`,
  `montos-ocultos`, `montos-visibles`, `centro-total`, `detalle-porcion` y `btn-vincular`, el *tooltip* «Cerrar detalle», el texto
  «Movimientos» y el formato «${moneda} - ${ultimos4}» **solo** en la ficha (el asiento usa «${tipo} - ${moneda} - ${ultimos4}»,
  como hoy).
- **Widgets:** `_Tapa` reescrita sobre `TapaLibreta` (sin `AnillosTapa`, sin sombra y sin radio); `_Composicion` con extremos rectos;
  `PildoraTasa` → **etiqueta de tasa** (misma clase y mismos textos `'1 US$ = '`, `'Bs $tasa'`, `'  -  Tasa BCV $fecha'`; solo
  cambian la forma y el icono sin círculo); `_RutaDeHoy` como renglón sobre la hoja, sin lámina; `GraficoPosicion` sobre
  `Lamina(estilo: EstiloLamina.folio)` + `EncabezadoFolio`; `_Detalle` como ficha; `_FilaCuenta` → `Asiento`; total con
  `ReglaTotal`. `AppBar` de Inicio con `backgroundColor: c.tapa`, `foregroundColor: c.sobreTapa` y `systemOverlayStyle` claro.

### 3.4 · Cofre: la hoja del cofre (`cofre_screen.dart`, `widgets/cofre_widgets.dart`, `widgets/boton_apartar.dart`)

```
  Cofre Protector                  + Nueva meta  ← AppBar sobre la hoja (texto exacto)
  ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
  Viaje en marzo                 ╔═══════════╗   ← SelloRectangular → SelloEstampado violeta,
  Viaje - Diaria                 ║ SELLADO   ║      −4°, doble contorno y desgaste. UNO por vista
                                 ║ $50,00 ·  ║
  $112,40 de $300,00             ║ hasta 15 mar║
  ≈ Bs 56.058,… de ≈ Bs 149.619,…╚═══════════╝   ← R0-2: el par en Bs
  ▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬╍╍╍╍╍╍╍╍╍╍╍╍╍╍╍╍╍╍╍╍╍╍╍╍   15 mar 2027  ← TiraProgreso de 8 dp con marcas al 25 %
  Hoy toca apartar                               ← Archivo 600, 14 sp, Tinta Gris
  $1,74                                          ← cifraHeroe 52 sp (la única de la pantalla)
  Bs 867,79 a tasa BCV 498,73 Bs/USD (27 nov)    ← subtexto (subcadena fijada por la prueba)
  - 108 periodos restantes
  [  Apartar $1,74      Bs 867,79  ]             ← BotonApartarCuota (texto «Apartar $x» intacto)

  Racha                         16 días de racha ›  ← EncabezadoFolio pulsable → /cofre/racha
  ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
  1,25x - 1 colchón libre - ya aportaste hoy
  ▣13 ▣14 ▣15 ⬚16 ▣17 ▣18 ▣19 ▣20               ← MarcaDia estampadas (±2,5°); ⬚ = colchón
  ▣21 ⬚22 ▣23 ▣24 ▣25 ▣26                          punteado, nunca rojo

  Asientos del cofre                 Viaje en marzo ← EncabezadoFolio (NUEVO: aportesProvider)
  ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
  Fecha   Concepto                    US$ / Bs
  ──────────────────────────────────────────
  27 nov  Cuota del día                 $1,74   ← Asiento con fecha
                                     Bs 867,79  ← Bs del aporte (montoBsCts, a la tasa
  ──────────────────────────────────────────       del día del aporte: es el ledger)
  26 nov  Redondeo                      $0,40
                                     Bs 199,49
  …  (los 5 más recientes)   Ver todos ›        ← abre /cofre/meta/{id}

  Espejo de Impacto                          ›   ← EncabezadoFolio pulsable
  ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
  Bs 2.487,69                                    ← cifraTotal 26 sp en vino
  Tu cofre de $196,40 te protegió de perder Bs 2.487,69 este mes.
  Simulación informativa, no asesoría.

  Mis metas - $196,40 apartados (≈ Bs 97.950,98 a tasa BCV 27 nov)  ← texto actual
  ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
  Fondo de emergencia                $40,00 sellado
  Emergencias - Semanal
  $84,00 de $500,00  ≈ Bs … de ≈ Bs …   ← R0-2
  ▬▬▬▬▬╍╍╍╍╍╍╍╍╍╍╍╍╍╍╍╍╍╍╍╍╍╍╍   30 jun 2027
  Hoy toca ··························· $1,10  ≈ Bs …
  ──────────────────────────────────────────
```

- **Jerarquía:** la cuota de hoy (52 sp) → el sello estampado (el engranaje firma) → la racha → los asientos → el Espejo → el resto
  de las metas. Las metas dejan de ser tarjetas: son bloques separados por renglón.
- **Asientos del cofre (nuevo):** `ref.watch(aportesProvider(destacada.idMeta))`, un *provider* que ya existe
  (`cofre_providers.dart:15`) y que `refrescarCofre` ya invalida (`:35`). No se toca ningún *provider*. Es una llamada GET más,
  `GET /metas/{id}/aportes`, que ya está en el contrato (§3.3) y en la `FakeApi`. Muestra los 5 más recientes, con fecha, concepto
  según `origen` («Cuota del día», «Manual», «Regla») o «Retiro» (en Tinta Gris con signo −, **nunca rojo**) y la cifra en USD con
  su **Bs del ledger** (`montoBsCts`). Si `montoBsCts` es nulo, va «≈ Bs …» con la tasa de la vista y la columna lleva el rótulo.
  Carga: tres renglones esqueleto planos; error: una línea «No pudimos cargar los asientos» con «Reintentar».
- **Pruebas que fijan esta pantalla:** «Cofre Protector», «Apartar $2,40» y «131 periodos restantes» dan exactamente uno; «a tasa
  BCV 498,73 Bs/USD (27 nov)» sigue en el subtexto de la cuota; `find.textContaining('Mis metas')` contiene «$»;
  `find.textContaining('días de racha')` sigue siendo pulsable y abre la Racha; `find.text('Espejo de Impacto')` abre el Espejo;
  `find.byType(SelloRectangular)` da uno; «sellado» se mantiene en la meta que no lleva la estampa. Los asientos **no** repiten el
  texto «Apartar …» ni «periodos restantes».
- **Widgets:** `_Destacada` reescrita (sin `Lamina`; `MetaCard` en modo «destacada» + bloque de cuota con `cifraHeroe`);
  `MetaCard` rediseñada (R0-2 y R0-5: insignia y estado en un `Wrap` bajo el nombre cuando no caben); `RachaResumen` como
  `EncabezadoFolio` pulsable con el mismo texto «N días de racha»; `FranjaDias`/`MarcaDia` estampadas; `_BloqueEspejo` con la cifra en
  vino y el aviso; `_AsientosCofre` (privado, nuevo); `TiraProgreso` restilizada; `BotonApartarCuota` sin cambios de lógica (hereda la
  forma del tema).

### 3.5 · Espejo de Impacto (`espejo_screen.dart`)

```
  ← Espejo de Impacto
  ‹   noviembre 2026   ›                         ← sin cambios de lógica de mes
  ┌──────────────────────────────────────────┐  ← Lamina (estilo folio, SIN relleno): la ÚNICA
  │                            ╔═════════════╗│     Lamina ancestro de `espejo-frase`
  │ Lo que tu cofre salvó     ║ PROVISIONAL ║│  ← SelloEstampado gris, +3° (si provisional)
  │                            ╚═════════════╝│
  │ Bs 2.487,69                               │  ← cifraHeroe 52 sp, vino (perdidaEvitadaBsCts)
  │ ≈ $4,99                                   │  ← 18 sp tabular (perdidaEvitadaUsdCts)
  │ Tu cofre de $196,40 te protegió de        │  ← `espejo-frase`, Archivo 600, 17 sp (frase
  │ perder Bs 2.487,69 este mes.              │     del contrato tal cual)
  └──────────────────────────────────────────┘
  La tasa en el mes                              ← EncabezadoFolio
  ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                                   ● 498,73     ← EscaleraTasa (CustomPainter, 140 dp de alto):
                              ╱                    dos puntos REALES (tasaInicio, tasaFin),
                         ╱                         línea de 2 dp en vino, puntos de 8 dp
          475,39 ●  ╱                              y etiquetas en cifra tabular de 13 sp
          01 nov                      27 nov
  El bolívar perdió 4,91 % frente al dólar este mes.  ← Dinero.porcentajePb(devaluacionPb)
  Asientos del mes                               ← EncabezadoFolio
  ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
  Concepto                              Valor
  ──────────────────────────────────────────
  Saldo de tus cofres                 $196,40
                               ≈ Bs 97.950,98   ← par con la tasa de cierre (tasaFin, rotulada
  ──────────────────────────────────────────       en la escalera)
  Tasa BCV al inicio (01 nov 2026)  475,39 Bs/USD
  Tasa BCV al cierre (27 nov 2026)  498,73 Bs/USD
  Inflación mensual             Aún no publicada
  Tu dinero total                     $432,92
                               Bs 215.911,28
  Calculado con cada aporte vivo de tu cofre: dólares × (tasa de cierre − tasa del día…).
  ──────────────────────────────────────────
  ⓘ Simulación informativa, no asesoría. …        ← AvisoSimulacion(texto: e.disclaimer)
```

- **Jerarquía:** la cifra de 52 sp **es** el espejo. Debajo va la frase del contrato, que conserva la voz del producto. La escalera
  muestra *por qué* (la tasa sube), y los asientos dan el detalle para la defensa académica.
- **Honestidad de datos:** la escalera usa **solo** `tasaInicio`, `tasaFin` y sus fechas del contrato (§3.7). **No** calcula
  «saldo × tasa» para compararlo con la pérdida evitada, porque el núcleo calcula por aporte (`usd × (tasaFin − tasaReferencia)`) y
  las dos cifras no coincidirían: un auditor lo marcaría como contradicción. Si falta `tasaInicio` o `tasaFin`, no hay escalera y
  quedan los asientos. El único Bs derivado es «≈ Bs» del saldo de cofres, con `Dinero.usdABs` (entero, HALF_UP) y la tasa de
  cierre rotulada. Semántica de la escalera: «La tasa BCV pasó de 475,39 Bs/USD el 01 nov a 498,73 Bs/USD el 27 nov».
- **Pruebas que fijan esta pantalla:** `espejo-frase` con **exactamente una** `Lamina` ancestro (`estados_ui_test.dart:141`): el
  bloque de arriba es la única `Lamina` que la contiene y no se anida otra. Ningún `Filete(doble: true)` (`:142`), así que tampoco se
  usa `ReglaTotal` aquí. Se conservan «Simulación informativa, no asesoría» y «no constituye asesoría» (`recorrido_test.dart:77`).
- **Widgets:** `_Contenido` reescrito; `EscaleraTasa` (nuevo, en `libreta.dart` o privado en `espejo_screen.dart`, ver §5.1);
  `_Fila` → `Asiento`; `EtiquetaLibro('Provisional')` → `SelloEstampado`.

### 3.6 · Resultado del pago: el comprobante (`resultado_pago.dart`)

```
  ← Pago de TDC
  /\/\/\/\/\/\/\/\/\/\/\/\/\/\/\/\/\/\/\/\/\/\   ← talón: Lamina(estilo: recibo), borde dentado
  │ Comprobante de pago TDC                   │
  │ 27/11/2026 10:00              ╔══════════╗│  ← SelloEstampado del estado, −6°, se estampa
  │                               ║EN PROCESO║│     al aparecer (+ vibración leve). Es
  │ Pago en proceso               ╚══════════╝│     decorativo (ExcludeSemantics)
  │ Tu pago está en proceso de verificación   │  ← `resultado-explicacion` (texto intacto)
  │ con el banco. No es un pago fallido…      │
  │ ┌──────────────────────────────────────┐  │
  │ │ ⇄ 1 US$ = Bs 498,73 - Tasa BCV 27 nov│  │  ← RotuloTasa (único «Tasa BCV»)
  │ └──────────────────────────────────────┘  │
  │ Montos en Bs; equivalencia en USD a tasa  │  ← `resultado-rubrica-tasa` (R0-3: «vigente»)
  │ BCV 27 nov (tasa BCV vigente, no la del pago)
  │ Concepto                         Bs / US$ │  ← EncabezadoAsientos
  │ ───────────────────────────────────────── │
  │ Estado                     [⏱ En proceso] │  ← EtiquetaPago (sin cambios)
  │ Monto                         Bs 1.000,77 │
  │                                  ≈ $2,01  │
  │ Comisión                          Bs 2,00 │
  │                                  ≈ $0,00  │
  │ ═════════════════════════════════════════ │  ← ReglaTotal
  │ Total de la operación        Bs 1.002,77  │  ← R0-6; cifraTotal 26 sp; ÚNICA aparición
  │                                  ≈ $2,01  │     del total (findsOneWidget)
  │ Referencia                       S7B-1073 │
  │ Fecha                    27/11/2026 10:00 │
  \/\/\/\/\/\/\/\/\/\/\/\/\/\/\/\/\/\/\/\/\/\/   ← borde dentado
  Línea de tiempo                                ← EncabezadoFolio (texto exacto)
  ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
  01  27/11 10:00  Pendiente           usuario   ← Asiento numerado por `secuencia`
  ──────────────────────────────────────────
  02  27/11 10:00  En verificación      suiche
  [ ⟳ Actualizar estado ]                        ← contorno (texto exacto)
  [            Listo            ]
```

- **Jerarquía:** el sello del estado y el título (el «qué pasó») → la explicación → los asientos del dinero → el total con doble
  subrayado → la línea de tiempo como asientos. El icono gigante de Material **se retira**.
- **Por qué el total no se repite arriba:** las pruebas exigen que el total aparezca **una sola vez**
  (`find.text(Dinero.bs(100277))`, `find.text(Dinero.bs(103051))` y «≈ $…» con `findsOneWidget`, en `pagos_ui_test.dart:103-115`,
  `:161` y `:288`). El protagonista de arriba es la **estampa**, no un monto.
- **Pruebas que fijan esta pantalla:** «Pago en proceso», «Pago rechazado», «Línea de tiempo», «Actualizar estado», «Listo», «No se
  cobró», «(habría sido …)», «Total debitado», «Total debitado (en revisión)», «Bs 0,00» y «≈ $0,00» se mantienen letra por letra.
  `find.text('En proceso')` sigue en `findsWidgets` (etiqueta y línea de tiempo). El texto de la estampa va en MAYÚSCULAS
  («EN PROCESO»), así que no colisiona con «En proceso». `find.byIcon(Icons.cancel)` sigue en `findsNothing` para «en proceso»: la
  estampa no usa iconos. `textContaining('Tasa BCV 27 nov')` da uno (la etiqueta de tasa).
- **Widgets:** `ResultadoPagoView` reorganizado dentro de `Lamina(estilo: EstiloLamina.recibo)`; `_EstampaEstado` (privado, nuevo:
  mapea `EstadoPago` → texto y tinta con un `switch` **exhaustivo y sin `default`**, como `_comisionYTotal`); `_Fila` → `Asiento` sin
  número; `LineaTiempoPago` → asientos numerados (la clase pública se mantiene); `estiloEstado` sin cambios.

---

## 4 · Cambios propuestos a `DESIGN.md` (con su porqué)

### 4.1 · Cambios (los aplica el Carpintero en L7, en la ruta existente)

| Sección | Hoy | Propuesta | Por qué |
|---|---|---|---|
| Comentario de conciliación | «versión 2, moderna» | «versión 3, *Libreta de ahorro* (ciclo `2026-11-27-ui-libreta`)», con capturas en `docs/auditorías/2026-11-27-ui-libreta-evidencias/` | Trazabilidad |
| **Overview** | «la libreta se vuelve una app táctil y cálida. El fondo es liso… láminas de 24 px… botones píldora» | El concepto de §2.1: tapa cosida, hoja pautada, renglón numerado y sello. Añadir la lección: «la v1 falló por guilloché, reglas verticales y monoespaciada; la v2 por tarjetas genéricas» | El norte creativo debe describir lo que el usuario eligió (UI-06) |
| Key Characteristics | Tapa de 28 px con píldora; láminas de 24 px; dona | Tapa a sangre con costura; hoja con encabezados de folio y asientos en dos monedas; sello estampado; una cifra protagonista | Ídem |
| **Named Rules** | Un Sello, Dos Monedas, Fondo Liso | (a) **Un Sello** se mantiene; se añade **Una Estampa**: como máximo una estampa grande por vista. (b) **Dos Monedas**: «tasa BCV **vigente**, con su fecha» en vez de «de hoy» (R0-3), y «en un asiento, la otra moneda va debajo de la cifra principal». (c) **Fondo Liso** se precisa: «el fondo no lleva patrones; los renglones, la costura y el borde dentado son objetos de contenido, no textura de fondo». (d) Nueva **Sin Reglas Verticales** | (a) evita gastar el sello; (b) C2-03 y P2; (c) aclara que los renglones no reabren el guilloché; (d) la lección de la v1 |
| **Colors** | Hoja = «fondo liso de toda la app» | Hoja = **papel** (el contenido vive encima); Lámina = «otro papel» (etiqueta, talón, ficha); Regla = renglón | P1 |
| **Paleta de gráficos** | 8 colores, arcoíris (con violeta, rojo y verde) | 6 «tintas de libreta» (§2.7) con sus resultados del validador y los dos WARN declarados; «Otras» desde la 6.ª | Marca (P6), *Un Sello*, sin verde dinero y dominio `chart` (máximo 6) |
| **Typography** | Display de 56 sp; *Headline* para la cuota | La tabla de §2.3 (cifraTapa 64, cifraHeroe 52, cifraTotal 26, número de renglón, estampa en mayúsculas solo dentro de sellos) | P3 y P4 |
| **Layout** | Láminas separadas 12-16 px; margen de 16 | Margen de hoja de 20 dp; orden nuevo de Ingreso, Inicio, Cofre, Espejo y Resultado (§3) | Refleja el código nuevo |
| **Elevation** | Sombras de la barra, de la tarjeta de crédito y de la tapa (UI-04) | Sin sombras, salvo la tarjeta de crédito dibujada; barra de navegación con regla superior | Plano como el papel (si se aprueba UI-08) |
| **Shapes** | 24 / 28 / 16 / píldora | La tabla de §2.8 (botón de 10 px, talón, etiqueta, estampa; lámina por defecto de 14 px) | Jerarquía de formas en lugar de un radio para todo |
| **Components** | Píldora de tasa; dona; sello como insignia con rebote; marcas de 9 px | Etiqueta de tasa; `TapaLibreta` + `Costura`; `EncabezadoFolio`; `EncabezadoAsientos`/`Asiento`/`ReglaTotal`; `SelloEstampado` (tintas por uso, desgaste, rotación); marcas estampadas; talón; `EscaleraTasa`; teclado plano con casillas; movimiento «Estampar» y «Pasar página» | Contrato visual verificable por los auditores |
| **Do's and Don'ts** | «Do pon el contenido en láminas de 24 px» | «Do asienta el contenido en renglones sobre la hoja; usa lámina solo para otro papel». Añadir: «Don't uses reglas verticales, monoespaciada ni mayúsculas fuera de una estampa»; «Don't uses violeta, rojo ni verde en la paleta de gráficos» | Ídem |

### 4.2 · Decisiones que la mesa debe confirmar con el usuario (antes de L2)

| ID propuesto | Decisión | Alternativa si el usuario dice que no |
|---|---|---|
| **UI-08** | Retirar el degradado del ingreso, la sombra de la tapa de Inicio y los anillos (supera UI-04) a cambio de la tapa plana con costura | Se conservan el degradado y la sombra; la costura y la etiqueta del titular se aplican igual |
| **UI-09** | Paleta de gráficos «tintas de libreta» con 6 series (antes 8) | Se mantiene la de 8, solo si el usuario la prefiere (incumple P6) |
| **UI-10** | Botones rectangulares de 10 px en toda la app (antes píldora) | Píldora solo en el secundario |
| **UI-11** | La lámina por defecto pasa de 24 a 14 px con borde en las pantallas que no se rediseñan (Pagar, Cuenta, Detalle de meta, Racha y el flujo) | Se dejan como están; la incoherencia al navegar queda registrada |
| **UI-12** | Asientos del cofre: una llamada `GET /metas/{id}/aportes` más al abrir el Cofre | Sin asientos en el Cofre (el renglón numerado queda en Inicio y en el Resultado) |

---

## 5 · Alcance, exclusiones, riesgos, criterios y pruebas

### 5.1 · Archivos que se tocan

| Archivo | Rebanada | Qué |
|---|---|---|
| `lib/features/pagos/presentation/pago_tdc_flow_screen.dart` | R0 | Solo `:187` (R0-1) |
| `lib/features/pagos/presentation/pagar_screen.dart` | R0 | Solo el texto de `:56` (R0-3) |
| `lib/features/consolidacion/presentation/cuenta_screen.dart` | R0 | Solo el texto de `:120` (R0-3) |
| `lib/features/cofre/presentation/crear_meta_screen.dart` | R0 | Solo `:152` (R0-3) |
| `lib/fake/fake_api.dart` | R0 | **Solo `:1713`** (R0-4, una línea autorizada) |
| `lib/core/widgets/dinero_widgets.dart` | R0, L1 | `Equivalencia.rotulo(null)` (R0-3); `MontoBsConUsd` con `condensada` opcional (L1). La aritmética no cambia |
| `lib/core/theme/app_theme.dart` | L1 | Botones de 10 px; `cifraCondensada`; `_serieClaro`/`_serieOscuro` de 6 y `maxSeries = 6`; indicador de navegación; regla superior de la barra; lámina/`cardTheme` de 14 px; `pageTransitionsTheme` (L7); comentario de dirección actualizado |
| `lib/core/widgets/libreta.dart` | L1 | `Lamina` + `EstiloLamina {tarjeta, folio, recibo}` (**misma clase**: `find.byType(Lamina)` sigue funcionando); nuevos `EncabezadoFolio`, `EncabezadoAsientos`, `Asiento`, `ReglaTotal`, `TapaLibreta` (+ `.franja`), `Costura`, `SelloEstampado` (+ `_Estampar`, `_Desgaste`), `BordeTalon` (`CustomClipper`), `EscaleraTasa`; `SelloRectangular`, `MarcaDia`, `TiraProgreso` y `PildoraTasa` restilizados con la **misma API**; `AnillosTapa` se borra cuando deje de usarse |
| `lib/core/widgets/comunes.dart` | L1 | `TituloSeccion` con el aspecto de `EncabezadoFolio` (mismo texto); `EtiquetaEstado` de 6 px; `LaminaEsqueleto` con 3 renglones planos; `AvisoSimulacion` sin cambios de texto |
| `lib/core/widgets/teclado_pin.dart` | L4 | `PuntosPin` en casillas y `TecladoPin` plano (mismas claves y API) |
| `lib/features/consolidacion/presentation/home_screen.dart` | L2 | §3.3 |
| `lib/features/consolidacion/presentation/widgets/grafico_posicion.dart` | L2 | §3.3 |
| `lib/features/cofre/presentation/cofre_screen.dart` | R0, L3 | R0-2 (pasar la tasa) y §3.4 |
| `lib/features/cofre/presentation/widgets/cofre_widgets.dart` | R0, L3 | R0-2, R0-5 y §3.4 |
| `lib/features/auth/presentation/login_screen.dart` | L4 | Solo los widgets de presentación (`_pasoCedula`, `_pasoPin`, `_PortadaLogin`, `_Beneficio`, `_CampoCedula` (estilo), `_MisBancos`/`_FilaBanco` (estilo)). **No** se tocan `_continuar`, `_entrar`, `_digito`, `_borrar`, `_volver`, el recuerdo del equipo, el saldo rápido ni la validación de la cédula |
| `lib/features/cofre/presentation/espejo_screen.dart` | L5 | §3.5 (la lógica de mes no cambia) |
| `lib/features/pagos/presentation/resultado_pago.dart` | R0, L6 | R0-3, R0-4 (comentario), R0-6 y §3.6 |
| `test/widget/pagos_ui_test.dart`, `cofre_ui_test.dart`, `test/fake/fake_api_test.dart` | R0 | Pruebas de R0-1 a R0-6 |
| `test/widget/libreta_ui_test.dart` (**nuevo**) | L1-L7 | Pruebas del rediseño (§5.5) |
| `test/widget/estados_ui_test.dart` | L1 | Pares de contraste nuevos |
| `test/capturas/capturas_test.dart`, `arnes_capturas.dart` | L1, L7 | Carpeta de salida configurable y capturas nuevas |
| `DESIGN.md`, `README.md` | L7 | §4.1; cifra real de pruebas en `README.md:103` |
| `docs/auditorías/2026-11-27-ui-libreta-cambios.md` y `docs/auditorías/2026-11-27-ui-libreta-evidencias/` | todas | Entrega del Carpintero |

### 5.2 · Lo que NO se toca

La lógica, los *providers* (solo se **lee** `aportesProvider`, que ya existe), la `FakeApi` (salvo `:1713` en R0-4), los DTOs,
`features/*/domain/*`, `features/*/data/*`, `ServicioPagoTdc` e `intento_pago`, la `Idempotency-Key`, `step_up.dart` (solo hereda el
estilo de `TecladoPin`), `router.dart` y las rutas, `dinero.dart` y `fechas.dart`, `pubspec.yaml`/`pubspec.lock` (**sin dependencias
ni fuentes nuevas**; solo Archivo y ArchivoCondensado ya empaquetadas), `tarjeta_visual.dart`, `backend/`, `mocks/`,
`tablero-kpis/`, los contratos y `Documentos/`. Tampoco `backend/data/` ni `C:\dev\Fintech-s3fix`. Ninguna `ValueKey` se
renombra ni se borra.

### 5.3 · Riesgos

| # | Riesgo | Mitigación |
|---|---|---|
| K-1 | **Las 118 pruebas fijan textos y conteos exactos** (§3: «Posición global», «Banco Ávila», «Tasa BCV» y totales con `findsOneWidget`) | Cada boceto de §3 lista lo que fija cada pantalla. Regla: ningún texto fijado cambia, salvo las 3 aserciones de R0 justificadas (`cofre_ui_test.dart:123`; `pagos_ui_test.dart:109-117` y `:269`). Ningún texto decorativo nuevo repite una cadena fijada; la estampa va en mayúsculas para no colisionar |
| K-2 | `Lamina` como ancestro único de `espejo-frase` y del texto del colchón | `Lamina` conserva la clase; el estilo `folio` es la misma clase. Prohibido anidar `Lamina` en el Espejo |
| K-3 | Geometría de la dona en `rediseno_test.dart` | Hueco de 66 y anillo ≥ 24; la primera porción sigue empezando a −90° |
| K-4 | Un cambio de tema global afecta pantallas fuera de las 5 (botones, lámina de 14 px, `TecladoPin` en el *step-up*) | UI-10/UI-11 con el usuario; capturas obligatorias de Pagar, flujo paso 2/4, *step-up*, Cuenta, Detalle de meta y Racha en claro y oscuro |
| K-5 | Más cifras por renglón → desbordes a 1,3× | `FittedBox(scaleDown)` y `maxLines: 1` en cada cifra; prueba a 1,3× sin excepción en las 5 pantallas (A-6) |
| K-6 | La vibración en pruebas | `HapticFeedback` no lanza en `flutter_test` (canal sin manejador); si lo hiciera, se envuelve en `try`. Se verifica en L6 |
| K-7 | **Plazo**: CI y R-02 tienen prioridad hasta el domingo 29 (UI-07) | Las rebanadas están ordenadas por impacto y tienen una línea de corte (§6). Lo que no llegue hereda el estilo de L1 sin romperse |
| K-8 | Estampas y sello «decorativos» que ocultan información a lectores de pantalla | La estampa del sello tiene semántica completa; la del pago es decorativa porque el título dice lo mismo (prueba de semántica en §5.5) |
| K-9 | Capturas: el rasterizado difiere entre Windows y Linux | Siguen bajo demanda (`@Tags(['capturas'])`). Las capturas «después» se generan en el mismo equipo que las «antes» (`despues-r2/`) |
| K-10 | Un auditor puede ver los asientos del Cofre (`montoBsCts` del día del aporte) y la equivalencia de hoy como dos tasas en la misma vista | La columna lo dice: «Bs (al aportar)». Es un dato del ledger, no una equivalencia. Si `montoBsCts` es nulo, se usa la tasa de la vista con su rótulo |

### 5.4 · Criterios de aceptación verificables

| # | Criterio | Cómo se verifica |
|---|---|---|
| A-1 | `flutter analyze` sin incidencias; `flutter test` con **118 + nuevas, todas en verde**; `~1` = capturas omitidas. Ninguna aserción se debilita; las 3 que cambian (R0) quedan listadas y justificadas en `cambios.md` | Salida real en `cambios.md` |
| A-2 | Rebanada 0 completa: R0-1 a R0-6 con sus pruebas (§0) | Pruebas de §0 |
| A-3 | **Antes/después con el arnés R0:** las 37 capturas de `despues-r2/` son el «antes»; el «después» se guarda en `docs/auditorías/2026-11-27-ui-libreta-evidencias/despues/` con **los mismos nombres**, más las nuevas: `16-cofre-asientos`, `17-espejo-escalera`, `18-resultado-pagado`, `19-resultado-rechazado-estampa`, `20-login-pin-bancos`, `21-stepup`, `22-meta-pausada-sellada-texto130`, `23-pago-paso3-claro` y `-texto130` (R0-1), `inicio-texto130`, `cofre-texto130` y `espejo-texto130`, en claro y oscuro donde aplique. `despues-r2/` no se sobrescribe | `flutter test --tags capturas --run-skipped --update-goldens test/capturas` + copia; los auditores comparan por pares |
| A-4 | **Reconocible a 2 metros:** cada una de las 5 pantallas contiene al menos uno de `TapaLibreta`, `SelloEstampado` o `EncabezadoAsientos`; ninguna de las 5 contiene `AnillosTapa`, `LinearGradient` (si se aprueba UI-08) ni un `Card`/`Lamina` con radio de 24 | Prueba de widgets en `libreta_ui_test.dart` + capturas reducidas al 25 % en `cambios.md` |
| A-5 | **Contraste:** todo par de texto nuevo ≥ 4,5:1 en claro **y** oscuro (`tapa`/`sobreTapa`, `sello`/`hoja`, `exito`/`superficie`, `peligro`/`superficie`, `enProceso`/`superficie`, `tintaGris`/`hoja` y `peligro`-oscuro/`tapa` para el aviso de sesión expirada); marcas de gráfico ≥ 3:1 o leyenda visible (WARN declarados en §2.7) | `estados_ui_test.dart` (ampliado) + salida del validador de `dataviz` pegada en `cambios.md` |
| A-6 | **Dos Monedas:** cada asiento con monto muestra las dos monedas, o la vista tiene su rótulo con fecha y la regla de §0; ninguna cifra de asiento se parte en dos líneas; sin tasa, ningún «≈» inventado | Pruebas en `libreta_ui_test.dart` (Inicio: cada asiento contiene `Dinero.bs(saldoBsCts)`; Cofre: asientos con Bs; Resultado: total una vez y su «≈ $») |
| A-7 | **Un Sello / Una Estampa:** `find.byType(SelloRectangular)` ≤ 1 por vista (la prueba con dos metas selladas sigue en verde) y como máximo un `SelloEstampado` grande por vista | Pruebas existentes + nueva |
| A-8 | **Sin rojo** en el colchón, en un sello roto ni en un retiro: el color de `MarcaDia(colchon)` y el de un asiento de retiro ≠ `peligro` | Prueba nueva |
| A-9 | **Paleta:** `AppTheme.maxSeries == 6`, 6 colores distintos por tema y ninguno igual a `sello`, `peligro` ni `exito`; la prueba del asistente (segmentos con colores distintos) sigue en verde | Prueba nueva + `estados_ui_test.dart` |
| A-10 | **Movimiento reducido:** con `disableAnimations: true`, la estampa aparece en su estado final en el primer `pump` (sin `Transform` de escala distinta de 1) y la transición de página dura 0 | Prueba nueva |
| A-11 | **Texto a 1,3×** (360×800, fuentes reales): las 5 pantallas sin excepción; meta pausada y sellada con el nombre en ≤ 2 líneas (R0-5) | Prueba nueva + capturas `*-texto130` |
| A-12 | Avisos: «Simulación informativa, no asesoría.» en el Espejo (pantalla y bloque del Cofre) y en el asistente | Pruebas existentes |
| A-13 | Alcance: `git diff --stat` solo muestra los archivos de §5.1; `git diff -- pubspec.yaml pubspec.lock lib/features/*/domain lib/features/*/data lib/app lib/core/money lib/core/util` vacío; en `lib/fake/fake_api.dart` solo cambia una línea | Salida real en `cambios.md` |
| A-14 | R-01: no aparece ningún `double` nuevo en cálculos de dinero (los `double` de geometría, como ángulos o anchos, están permitidos y se comentan) | `grep` en `cambios.md` |
| A-15 | `DESIGN.md` describe el código nuevo (§4.1) y `README.md:103` lleva la cifra real de pruebas. No se crea ningún `.md` fuera de `docs/auditorías/` | Revisión de los auditores |

### 5.5 · Pruebas nuevas (`test/widget/libreta_ui_test.dart`, salvo las de R0)

1. **Inicio:** asientos numerados «01» a «05», en el orden del consolidado; cada uno contiene USD y `Dinero.bs(saldoBsCts)`; un
   solo «Tasa BCV»; un solo «Posición global»; el total con `ReglaTotal`; existe `TapaLibreta` y no existe `AnillosTapa`; tocar el
   asiento de «Nómina» abre «Movimientos».
2. **Dona:** con 7 cuentas falsas, la 6.ª y la 7.ª se pliegan en «Otras» (gris); los colores de las porciones salen de la paleta
   nueva.
3. **Cofre:** existe `SelloEstampado` violeta con semántica «Sellado: …»; los asientos muestran los aportes de la `FakeApi` con su
   fecha y su Bs; tras «Apartar $2,40» aparece un asiento nuevo «Cuota del día» y el aviso «¡Apartaste…»; un retiro se ve en Tinta
   Gris con signo −; con el error de `aportesProvider`, la línea de reintento.
4. **Espejo:** `EscaleraTasa` con las dos fechas y las dos tasas del contrato; sin `tasaInicio`, no hay escalera y la frase sigue
   en una única `Lamina`; estampa «PROVISIONAL» solo si `provisional`.
5. **Resultado:** para cada uno de los 9 `EstadoPago`, la estampa correcta (texto y tinta) y `ExcludeSemantics`; el total aparece
   una sola vez; `capturado` vibra una vez (con un `SystemChannels.platform` simulado) y con movimiento reducido no vibra.
6. **Ingreso:** `login-cedula` está dentro de la etiqueta del titular; «Continuar» con fondo `sobreTapa`; la franja vino en el paso
   PIN; `PuntosPin` no muestra dígitos; las teclas miden ≥ 48 × 48 dp.
7. **Transversales:** A-5 (pares), A-8 (sin rojo), A-9 (paleta), A-10 (movimiento reducido) y A-11 (1,3×).

### 5.6 · Verificación ejecutable (CLAUDE.md §8, parte de la app)

    cd mobile/ahorra_mas_app && flutter analyze
    cd mobile/ahorra_mas_app && flutter test
    cd mobile/ahorra_mas_app && flutter test --tags capturas --run-skipped --update-goldens test/capturas
    node <dataviz>/scripts/validate_palette.js "#2F5BB7,#8A2A40,#00856F,#A8740C,#3B9CC4,#C2577E" --mode light --surface "#EEF2EE"
    node <dataviz>/scripts/validate_palette.js "#5A82D6,#BC4663,#25A386,#B88520,#3E9FC8,#D07397" --mode dark --surface "#111613"
    flutter run --dart-define=FAKE_API=true   # recorrido manual de la demo, si hay emulador; si no, NO EJECUTADO con motivo

`backend`, simuladores y E2E: **NO EJECUTADO**, fuera de alcance (UI-01). Los dos auditores corren lo mismo y en paralelo.

---

## 6 · Rebanadas, ordenadas por impacto en la demo

Ventana real: UI-07 da prioridad a CI y a R-02 hasta el domingo 29, así que el grueso cabe entre el domingo por la noche y el
lunes 30 por la mañana. La doble auditoría corre el lunes 30 por la tarde. Cada rebanada deja la app verde y demostrable.

| Orden | Rebanada | Contenido | Tamaño | Gate |
|---|---|---|---|---|
| 1 | **R0 · Cierre de la ronda 2** | §0 (R0-1 a R0-4 y R0-6; R0-5 va en L3) | ~1-2 h | **Obligatoria**, es bloqueante (C2-01 ALTO) |
| 2 | **L1 · Fundaciones** | Tokens (§2.3-§2.8), `libreta.dart` (todos los widgets nuevos y restilizados), `comunes.dart`, arnés con carpeta configurable y pruebas transversales A-5, A-8, A-9 y A-10 | ~3 h | Obligatoria: sin ella no hay rediseño. Por sí sola ya cambia todas las pantallas (botones, lámina, sello, marcas y etiqueta de tasa) |
| 3 | **L2 · Inicio** | §3.3 (tapa a sangre, asientos y dona en tintas) | ~2,5 h | Obligatoria: es la pantalla de la demo que más se ve |
| 4 | **L3 · Cofre** | §3.4 + R0-5 (sello estampado, cuota de 52 sp, racha estampada, asientos del cofre, `MetaCard`) | ~3 h | Obligatoria: es el diferencial (CLAUDE.md §5) |
| 5 | **L4 · Ingreso** | §3.1-§3.2 + `teclado_pin.dart` | ~2 h | Alta: es la primera impresión de la demo |
| ✂ | *Línea de corte* | Si a las 12:00 del lunes 30 no se ha llegado aquí, L5 y L6 se entregan solo con lo que heredan de L1 (sello estampado, asientos de `_Fila` y botones), y su rediseño completo pasa a un paquete posterior | | |
| 6 | **L5 · Espejo de Impacto** | §3.5 (cifra de 52 sp, `EscaleraTasa` y asientos) | ~1,5 h | Media-alta |
| 7 | **L6 · Resultado del pago** | §3.6 (talón, estampa y línea de tiempo en asientos) | ~1,5 h | Media-alta |
| 8 | **L7 · Cierre de entrega** | «Pasar página» (`pageTransitionsTheme`), `DESIGN.md` (§4.1), `README.md:103`, todas las capturas «después», validador, `cambios.md` | ~1,5 h | Obligatoria (docs y evidencia), aunque se corten L5 y L6. «Pasar página» es lo primero que se recorta si falta tiempo |

**Auditoría:** el paquete toca dinero en pantalla (Dos Monedas), R-17 en el Resultado, la paridad de la `FakeApi` y los cuatro
engranajes del Cofre, así que la doble auditoría en paralelo es **obligatoria** (CLAUDE.md §6). Los auditores reciben este plan, el
`cambios.md` y las dos carpetas de capturas, y re-verifican C2-01, C2-02, C2-03, C2-04, C2-05 y C2-07 **en el diseño nuevo**. El cierre
del paquete libreta cierra también el paquete `2026-11-27-ui` (su cierre §9.4).
