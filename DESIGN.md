---
name: Ahorra+
description: La libreta viva de tu dinero en Bs y USD a tasa BCV, sin custodiar fondos ni pedir claves.
colors:
  vino-tapa: "#5C1726"
  vino-hondo: "#43101C"
  sobre-tapa: "#F7ECEE"
  sobre-tapa-tenue: "#DDBBC3"
  rosa-vino: "#EBD3D8"
  hoja: "#EEF2EE"
  hoja-honda: "#E1E8E2"
  lamina: "#FBFCFA"
  regla: "#B4C2B7"
  regla-suave: "#DCE4DD"
  tinta: "#1B1F1C"
  tinta-gris: "#47524A"
  sello-violeta: "#5A3E9E"
  tinta-roja: "#A3271F"
  tinta-verde: "#2F6B45"
  nivel-gold: "#8A6100"
  nivel-platinum: "#56627A"
  serie-1: "#2F5BB7"
  serie-2: "#8A2A40"
  serie-3: "#00856F"
  serie-4: "#A8740C"
  serie-5: "#3B9CC4"
  serie-6: "#C2577E"
  serie-otras: "#9AA59D"
typography:
  display:
    fontFamily: "Proxima Nova, sans-serif"
    fontSize: "64sp"
    fontWeight: 700
    lineHeight: 1
    letterSpacing: "-0.018em"
    fontFeature: "'tnum' 1"
  headline:
    fontFamily: "Proxima Nova, sans-serif"
    fontSize: "26sp"
    fontWeight: 700
    lineHeight: 1.15
    letterSpacing: "-0.02em"
  title:
    fontFamily: "Proxima Nova, sans-serif"
    fontSize: "17sp"
    fontWeight: 700
    lineHeight: 1.25
  body:
    fontFamily: "Proxima Nova, sans-serif"
    fontSize: "14sp"
    fontWeight: 400
    lineHeight: 1.4
  label:
    fontFamily: "Proxima Nova, sans-serif"
    fontSize: "12sp"
    fontWeight: 400
    lineHeight: 1.3
  cifra:
    fontFamily: "Proxima Nova, sans-serif"
    fontSize: "14sp"
    fontWeight: 700
    lineHeight: 1.3
    fontFeature: "'tnum' 1"
  cifra-destacada:
    fontFamily: "Proxima Nova, sans-serif"
    fontSize: "13sp"
    fontWeight: 700
    lineHeight: 1.1
    fontFeature: "'tnum' 1"
rounded:
  estampa: "3px"
  talon: "4px"
  etiqueta: "6px"
  campo: "8px"
  lamina: "14px"
  full: "999px"
spacing:
  xs: "4px"
  sm: "8px"
  md: "12px"
  lg: "16px"
  xl: "20px"
  xxl: "28px"
components:
  button-primary:
    backgroundColor: "{colors.vino-tapa}"
    textColor: "{colors.sobre-tapa}"
    typography: "{typography.title}"
    rounded: "{rounded.full}"
    height: "52px"
    padding: "0 24px"
  button-primary-pressed:
    backgroundColor: "{colors.vino-hondo}"
    textColor: "{colors.sobre-tapa}"
  button-secondary:
    backgroundColor: "{colors.lamina}"
    textColor: "{colors.tinta}"
    rounded: "{rounded.full}"
    height: "48px"
    padding: "0 20px"
  lamina:
    backgroundColor: "{colors.lamina}"
    textColor: "{colors.tinta}"
    rounded: "{rounded.lamina}"
    border: "1px {colors.regla-suave}"
    padding: "18px"
  tapa:
    backgroundColor: "{colors.vino-tapa}"
    textColor: "{colors.sobre-tapa}"
    rounded: "0"
    stitch: "trazos de 6px, huecos de 4px, 1.2px, sobre-tapa al 38 %, a 10px del borde"
  folio-header:
    textColor: "{colors.tinta}"
    rule: "2px {colors.tinta}"
  asiento:
    minHeight: "52px"
    rule: "1px {colors.regla}"
  talon:
    backgroundColor: "{colors.lamina}"
    rounded: "{rounded.talon}"
    edge: "dientes de 8px arriba y abajo"
  estampa:
    rounded: "{rounded.estampa}"
    border: "2px fuera + 1px dentro a 3px, en la tinta de su uso"
  input:
    backgroundColor: "{colors.lamina}"
    textColor: "{colors.tinta}"
    rounded: "{rounded.campo}"
    padding: "16px 18px"
  day-mark:
    backgroundColor: "{colors.vino-tapa}"
    textColor: "{colors.sobre-tapa}"
    typography: "{typography.cifra-destacada}"
    rounded: "{rounded.estampa}"
    height: "28px"
  nav-indicator:
    backgroundColor: "{colors.rosa-vino}"
    textColor: "{colors.tinta}"
    rounded: "{rounded.full}"
    height: "32px"
  nav-bar:
    backgroundColor: "{colors.lamina}"
    textColor: "{colors.tinta-gris}"
    height: "72px"
---

<!-- Conciliado con el código el 2026-11-27 (versión 3, "Libreta de ahorro"; ciclo 2026-11-27-ui-libreta, decisiones UI-06 y UI-08…UI-13): tokens de `mobile/ahorra_mas_app/lib/core/theme/app_theme.dart`, objetos de `lib/core/widgets/libreta.dart`, `teclado_pin.dart`, las pantallas de Ingreso, Inicio, Cofre, Espejo y Resultado del pago, y `tarjeta_visual.dart`. Capturas a 360×800 en claro, oscuro y con texto a 1,3×: `docs/auditorías/2026-11-27-ui-evidencias/libreta/`. Historia: la v1 (guilloché, reglas verticales, monoespaciada) se descartó por su ejecución; la v2 ("moderna", tarjetas de 24 px sobre gris) se descartó por genérica (UI-05). -->

# Design System: Ahorra+

## Overview

**Creative North Star: "Libreta de ahorro"** (versión 3)

Ahorra+ es tu libreta de ahorro venezolana: una tapa vino cosida que se abre a hojas pautadas donde cada monto se asienta en su renglón numerado, en Bs y en US$, y donde cada logro y cada pago quedan estampados con un sello de tinta. Es el objeto que la persona de 22 a 40 años vio en la mano de sus padres: tapa de vinilo vino con costura al lomo, una etiqueta blanca con el nombre del titular, hojas con renglones y cifras impresas, y sellos de goma de la agencia.

Cada pantalla es un momento de ese objeto: el ingreso es la **tapa cerrada** (la cédula se escribe en la etiqueta del titular); Inicio es la **libreta abierta** (la tapa arriba con la posición global y, debajo, la hoja de posición con un asiento por cuenta); el Cofre es la **hoja del cofre** (la cuota del día como cifra protagonista, el Sello estampado, la racha como fechas selladas y los asientos del cofre); el Espejo es **la cifra y su escalera** (los dos puntos reales de la tasa del mes); el resultado del pago es **el comprobante** (un talón con borde dentado y el estado estampado).

**La lección de las versiones anteriores:** la v1 falló por su ejecución (guilloché que ensuciaba el fondo, reglas verticales de hoja de cálculo, monoespaciada de terminal y rúbricas en mayúsculas); la v2 por genérica (tarjetas blancas iguales sobre gris, un solo radio para todo, gráfico arcoíris). La v3 recupera la idea de la libreta con objetos que significan algo: costura, renglón, número de renglón, doble subrayado, borde dentado y sello.

Se rechaza la estética cripto o de casino (neón, brillos, celebraciones estridentes), la fintech gringa genérica (verde dinero, degradados de saldo, tarjetas con sombra) y lo infantil (ilustraciones, mascotas, confeti). El único degradado y la única sombra que quedan son los de la tarjeta de crédito dibujada, porque representa un objeto físico. *Decisión UI-08:* se retiraron el degradado del ingreso, la sombra de la tapa y los anillos de Inicio (supera UI-04). *Decisión UI-10:* los botones **siguen siendo píldoras** en toda la app.

**Key Characteristics:**
- Tapa vino plana, a sangre, con su costura de pespunte (Ingreso entero; franja en el PIN; tapa de Inicio con la barra superior del mismo vino).
- El contenido vive **sobre la hoja**, ordenado por encabezados de folio (título y regla de 2 px) y asientos (renglones de 1 px). La lámina blanca solo es "otro papel": la etiqueta del titular, el talón y la ficha de una porción.
- Cada asiento lleva la cifra principal arriba y la otra moneda debajo (Dos Monedas por renglón), y un número de renglón ("01") donde el contenido es una secuencia.
- Una cifra protagonista por pantalla en Proxima Nova Bold (64 sp en la tapa, 52 sp para la cuota del día y el Espejo).
- Una estampa grande por vista: el Sello violeta en el Cofre, el estado en el comprobante o "Provisional" en el Espejo.

## Colors

### Primary
- **Vino Tapa** (#5C1726): la tapa (ingreso, franja del PIN, tapa y barra de Inicio), el botón primario, las marcas de racha y la tira de progreso. En oscuro, #7A2236. Sobre la tapa, el primario se **invierte**: fondo Sobre Tapa y letra vino (11,33:1).
- **Vino Hondo** (#43101C): estado presionado del botón primario.
- **Sobre Tapa** (#F7ECEE) / **Sobre Tapa Tenue** (#DDBBC3): texto principal y secundario sobre la tapa; la costura es Sobre Tapa al 38 % (30 % en oscuro).
- **Rosa Vino** (#EBD3D8, `primaryContainer`): indicador de la barra de navegación y avatares de acción. En oscuro el `primary` es #F2B7C3: pinta la cifra del Espejo y la línea de la escalera (en claro, el vino).

### Tertiary
- **Sello Violeta** (#5A3E9E; #A794E8 en oscuro): solo para el Sello de compromiso, que se dibuja como estampa. Nunca en botones, gráficos ni texto corrido.

### Neutral
- **Hoja** (#EEF2EE): el **papel** de la libreta. El contenido vive encima, sin tarjetas.
- **Hoja Honda** (#E1E8E2): pistas de progreso, marcas de día sin aporte y renglones esqueleto de carga.
- **Lámina** (#FBFCFA): "otro papel" (etiqueta del titular, talón del comprobante, ficha de la porción, casillas del PIN) y la lámina por defecto de las pantallas no rediseñadas.
- **Regla** (#B4C2B7) / **Regla Suave** (#DCE4DD): renglones de los asientos y bordes finos. Son líneas, no texto.
- **Tinta** (#1B1F1C) / **Tinta Gris** (#47524A): texto principal y secundario; Tinta es también la regla de 2 px del folio y el doble subrayado. Tinta Gris marca las salidas de dinero y los retiros del cofre, siempre con su signo (−); un gasto o un retiro no es un error.
- **Tinta Roja** (#A3271F): errores reales (incluida la estampa RECHAZADO) y fechas de pago urgentes.
- **Tinta Verde** (#2F6B45): confirmaciones (estampa PAGADO, cuota cumplida).
- **Nivel Gold** (#8A6100) / **Nivel Platinum** (#56627A): solo para los niveles de Puntos Ahorra (en oscuro, #E3B85C y #B7C2D6).

### Paleta de gráficos «Tintas de libreta» (UI-09)
Seis colores en orden fijo, cada uno con su historia: azul bolígrafo #2F5BB7, vino tinta #8A2A40, verde libreta (petróleo) #00856F, ocre fechador #A8740C, azul sello #3B9CC4 y rosa vino #C2577E. En oscuro: #5A82D6, #BC4663, #25A386, #B88520, #3E9FC8 y #D07397. **Sin violeta** (es del Sello), **sin rojo** (es del error) y **sin verde dinero**.
- Validador de dataviz (salida en `docs/auditorías/2026-11-27-ui-evidencias/libreta/validador-paleta.txt`): sobre la lámina clara, ALL CHECKS PASS; sobre la hoja clara, PASS con un WARN de contraste en el azul sello (2,76:1); en oscuro sobre #111613, PASS con un WARN de CVD (verde libreta ↔ vino tinta, ΔE 7,5 deutan). Los dos WARN se cubren con codificación secundaria: la leyenda-lista siempre visible con nombre y montos, la separación de 2 dp entre porciones y el número de renglón de cada asiento.
- El color sigue a la cuenta (orden estable), nunca a su tamaño. Desde la 6.ª cuenta, todas se pliegan en "Otras", en gris (#9AA59D claro, #6B756E oscuro).
- Las cifras y etiquetas nunca usan el color de serie: van en Tinta o Tinta Gris.

### Named Rules
**The Un Sello Rule.** Cada vista lleva como máximo un Sello de compromiso.

**The Una Estampa Rule.** Cada vista lleva como máximo una estampa grande (el Sello en el Cofre, el estado en el comprobante o "Provisional" en el Espejo). Inicio e Ingreso no llevan estampas. Las MAYÚSCULAS solo existen dentro de una estampa, porque un sello de goma real las tiene.

**The Dos Monedas Rule.** Ningún monto aparece solo: Bs y USD van juntos, con la tasa BCV **vigente** y su fecha alcanzables en la misma vista. En un asiento, la otra moneda va **debajo** de la cifra principal. Cuando el contrato no trae la tasa de la operación (pagos, movimientos), el USD se muestra como equivalencia referencial a la tasa BCV vigente, con «≈» y rotulada con su fecha («≈ $2,01 a tasa BCV 27 nov»); si la fecha no se conoce, «a tasa BCV vigente». Nunca se dice «de hoy»: el núcleo puede devolver la última tasa publicada, de un día anterior. Donde la cifra es de una operación pasada, la rúbrica lo dice («tasa BCV vigente, no la del pago»). Los asientos del cofre muestran el Bs **del ledger** (a la tasa del día del aporte) y su columna lo rotula («US$ / Bs al aportar»). Sin tasa: solo Bs y "Equivalencia en USD no disponible", y ningún «≈» inventado.

**The Fondo Liso Rule.** El fondo no lleva tramas ni patrones. Los renglones, la costura y el borde dentado son objetos de contenido, no textura de fondo.

**The Sin Reglas Verticales Rule.** Las columnas se alinean por la cifra tabular, nunca con líneas verticales.

### Libreta de noche (tema oscuro)
Es el mismo objeto de noche, no una inversión: hoja #111613, lámina #1A211C, hoja honda #232B25, tinta #E2EAE3 (también la regla del folio), tinta gris #A9B8AD, regla #4A574D, regla suave #2A322C; tapa #7A2236 con costura al 30 %; sello #A794E8; tinta roja #FFB4A8; tinta verde #8FD3A6. Todos los pares de texto nuevos superan 4,5:1 en los dos temas (`test/widget/estados_ui_test.dart`).

## Typography

Proxima Nova se usa en los títulos, el cuerpo, las etiquetas, los montos y las estampas.
Regular (400) se usa para el texto de lectura y Bold (700) aporta énfasis a títulos y cifras.
Las dos variantes se empaquetan como TTF en `mobile/ahorra_mas_app/assets/fonts/`.

### Hierarchy
- **cifraTapa** (Proxima Nova Bold, 64 sp, −1,2): el total en USD de la tapa de Inicio. Una por pantalla; se encoge antes de cortarse.
- **cifraHeroe** (Proxima Nova Bold, 52 sp): «Hoy toca apartar» en el Cofre y la pérdida evitada en el Espejo.
- **cifraTotal** (Proxima Nova Bold, 26 sp): el total de un folio o del comprobante (bajo el doble subrayado); 28 sp en las teclas del PIN.
- **Encabezado de folio** (Proxima Nova Bold, 18 sp): títulos de sección sobre la hoja, con su regla de 2 px.
- **Concepto** (Proxima Nova Bold, 14,5 sp) y **cifra de asiento** (Proxima Nova Bold / Regular, tabular, 14,5 / 12 sp).
- **Columna** (Proxima Nova Bold, 11,5 sp, Tinta Gris, en minúsculas con inicial mayúscula): «Nº», «Fecha», «Concepto», «US$ / Bs».
- **Estampa** (Proxima Nova Bold, MAYÚSCULAS, +1,5 de espaciado): solo dentro de una estampa.
- **Cuerpo** (Proxima Nova Regular, 14 sp): explicaciones y avisos, 65–75 caracteres por línea.

## Layout

Una columna en el teléfono, con **20 dp** de margen lateral (el margen de un papel). Las secciones se separan por encabezados de folio, no por tarjetas.

Orden de las pantallas firma:
- **Arranque:** tapa vino cosida con el icono de la app centrado y el logo Ahorra+ debajo. El ingreso aparece automáticamente.
- **Ingreso, paso 1 (tapa cerrada):** la pantalla entera es la tapa cosida: logo Ahorra+ y "Modo demo" como etiqueta; el grabado "Libreta de ahorro"; "Hola de nuevo" en Proxima Nova Bold 48 sp; la frase; la **etiqueta del titular** (lámina de 6 px con filete interior) con el selector V/E y la cédula escrita sobre su renglón; "Continuar" invertido; registro, regla de oro y datos de demo. Sin chips de beneficios.
- **Ingreso, paso 2 (PIN):** franja de tapa con la costura inferior, volver y la cédula en una etiqueta; el saludo; **Mis bancos** como encabezado de folio desplegable con un asiento por banco («••••» sin saldo rápido); casillas del PIN; teclado plano; "Entrar".
- **Inicio:** tapa (posición global, USD 64 sp, Bs, "Protegido en divisas" con barra de extremos rectos, etiqueta de tasa) → vínculos → Ruta de hoy sobre la hoja (con guía punteada) → folio "¿Dónde está tu dinero?" (dona de 208 dp, ficha de la porción, asientos numerados por institución, total con doble subrayado) → "Vincular bancos", regla de oro y sincronización.
- **Cofre:** meta del día con su Sello estampado, tira y cifras en las dos monedas → "Hoy toca apartar" en 52 sp y su botón → folio de racha con las marcas estampadas → folio del Espejo (pérdida evitada en vino) → folio "Asientos del cofre" (los 5 aportes más recientes de la meta del día, `GET /metas/{id}/aportes`) → folio "Mis metas" con una meta por bloque.
- **Espejo de Impacto:** "Lo que tu cofre salvó" con la cifra de 52 sp, su ≈ USD y la frase del contrato (y la estampa "Provisional") → folio "La tasa en el mes" con la escalera (dos puntos reales) y la devaluación → folio "Asientos del mes" → explicación y aviso.
- **Resultado del pago:** talón con borde dentado (rótulo, estampa del estado, título, explicación, etiqueta de tasa y rúbrica, asientos y total bajo el doble subrayado) → "Línea de tiempo" como asientos numerados por secuencia → acciones.
- **Pagar, Cuenta, Detalle de meta, Racha y el flujo de pago (UI-11):** heredan la lámina de 14 px con borde, los encabezados de folio, la etiqueta de tasa y las estampas.

*Pendiente (R4):* riel de navegación y dos columnas en tableta; espacios duros dentro de las cifras en oraciones largas (C2-06).

## Elevation & Depth

La interfaz es plana como el papel: no lleva sombras. La barra de navegación se separa de la hoja con una regla superior de 1 px en Regla Suave. La única sombra que queda es la de la tarjeta de crédito dibujada, porque es un objeto. Diálogos (14 px), hojas inferiores (14 px arriba) y snackbars (8 px) van sobre la lámina sin tinte de superficie.

## Shapes

| Forma | Radio | Uso |
|---|---|---|
| Tapa / folio | 0 (a sangre, sin relleno) | Ingreso, franja del PIN, tapa de Inicio; secciones sobre la hoja |
| Talón | 4 px + borde dentado (dientes de 8 dp) | Comprobante del pago |
| Etiqueta | 6 px | Etiqueta del titular, etiqueta de tasa, ficha de la porción, estado del pago |
| Campo | 8 px | Campos de texto y snackbars |
| Lámina por defecto | 14 px + borde de 1 px en Regla Suave | Pantallas no rediseñadas (UI-11), diálogos y hojas inferiores |
| Estampa | 3 px | Sello de compromiso, estampa del estado, "Provisional", marcas de racha |
| **Píldora** | 999 px | **Botones** (primario, secundario, de texto; UI-10), chips e indicador de navegación |
| Tarjeta de crédito | 20 px | El objeto dibujado |

## Components

### Buttons (píldora, UI-10)
- **Primary:** píldora de 52 dp, Vino Tapa con texto Sobre Tapa (Proxima Nova Bold, 15 sp). Puede llevar el equivalente en Bs al 80 % ("Apartar $1,47 · Bs 733,14"). Uno por vista. Sobre la tapa se invierte (fondo Sobre Tapa, letra vino).
- **Secondary (outlined):** píldora de 48 dp, fondo Lámina, borde de 1,5 px de Regla Suave.
- **Text:** píldora, texto en `primary` (vino en claro, rosa en oscuro).
- Si "Apartar $x" y su equivalente en Bs no caben, se reducen juntos; nunca se cortan. El primario de pago lleva el total en Bs y su «≈ $» al 80 %.

### Tapa y costura
`TapaLibreta` es vino plano a sangre con un pespunte (`Costura`) de trazos de 6 dp y huecos de 4 dp, a 10 dp del borde: alrededor de toda la tapa en el ingreso y solo por el borde inferior en la franja del PIN y en la tapa de Inicio. Es decorativa.

### Encabezado de folio, asientos y total
- **`EncabezadoFolio`:** título (Proxima Nova Bold, 18 sp), detalle opcional a la derecha (p. ej. «al 27 nov», «1,25x») y regla de 2 px en Tinta. Si se toca, lleva chevron y ≥ 44 dp de alto.
- **`EncabezadoAsientos`:** nombres de columna en minúsculas y una regla de 1 px.
- **`Asiento`:** renglón de ≥ 52 dp con número de renglón (Proxima Nova Bold, 12,5 sp) o fecha, muestra de color opcional, concepto y subconcepto, y a la derecha la cifra principal con la otra moneda debajo. Cada cifra va en una sola línea que se encoge y nunca se parte. Las columnas de número y fecha crecen con el texto.
- **`ReglaTotal`:** doble subrayado contable (dos reglas de 1 px separadas por 2 dp, en Tinta) sobre el total. No se usa en el Espejo ni en la Racha.

### Etiqueta de tasa BCV
`PildoraTasa` (misma clase y textos) es una etiqueta de 6 px con borde fino y un icono de cambio de divisas: "1 US$ = **Bs 498,73** - Tasa BCV 27 nov". Sobre la tapa, borde en Sobre Tapa al 25 % y sin relleno; fuera, Lámina con borde Regla. Con texto grande **envuelve** en vez de cortar: la fecha no se pierde.

### Dona de posición global
- `fl_chart` 1.3 (PieChart): 208 dp, hueco de 66 dp, anillo de 26 dp (34 dp al tocarlo), separación de 2 dp y sin esquinas redondeadas, en tintas de libreta.
- Barrido de entrada de 900 ms; al tocar una porción las demás se atenúan al 28 % en 280 ms y el centro cambia a "46 % / Ahorro en divisas". Sin animación si el sistema la quita.
- **Ficha de la porción:** lámina de 6 px con una barra de 4 dp del color de la porción a la izquierda; institución, Banco o "Cripto - solo lectura", tipo de cuenta, moneda con los últimos 4 dígitos, montos USD y Bs, % del total y "Movimientos".
- **Leyenda:** los asientos numerados de la hoja de posición, cada uno con su muestra de color cuadrada.

### Sello estampado
`SelloEstampado`: doble contorno (2 px fuera, 1 px dentro a 3 dp), 3 px de radio, relleno de su tinta al 6 %, texto en MAYÚSCULAS del mismo color (sin opacidad sobre el texto), rotación fija por uso y un desgaste determinista de motas del color del papel sobre el contorno.

| Uso | Tinta | Rotación | Texto |
|---|---|---|---|
| Sello de compromiso (`SelloRectangular`) | Sello Violeta | −4° | «SELLADO» + «$50,00 - 15 MAR» (solo USD; el texto de al lado lleva el par en Bs) |
| Pago capturado o conciliado | Tinta Verde | −6° | «PAGADO» |
| Pago pendiente, autorizado, en verificación | Tinta Gris | −6° | «EN PROCESO» |
| Pago con diferencia | Tinta Gris | −6° | «EN REVISIÓN» |
| Pago rechazado | Tinta Roja (es un error real) | −6° | «RECHAZADO» |
| Pago reversado / desconocido | Tinta Gris | −6° | «REVERSADO» / «POR CONFIRMAR» |
| Espejo provisional | Tinta Gris | +3° | «PROVISIONAL» |

La estampa del Sello y la de "Provisional" llevan semántica completa («Sellado: $50,00 - 15 mar»); la del comprobante es decorativa porque el título ya dice el estado. En el Cofre, si el texto es grande y la estampa no cabe junto al nombre de la meta, baja bajo el nombre (nunca lo parte palabra por palabra). Romper el sello se confirma con el botón en Vino Tapa, nunca en Tinta Roja.

### Marcas de racha
- **Aporte:** cuadrado de 28 dp y 3 px de radio en Vino Tapa, con el día en Proxima Nova Bold y una rotación determinista de ±2,5°, como estampado a mano.
- **Día colchón:** el mismo cuadrado con contorno punteado de Tinta: un día cubierto, no un fallo.
- **Sin aporte:** cuadrado en Hoja Honda. **Nunca rojo.**

### Progreso de meta
Tira de 8 dp con extremos rectos, en Vino Tapa sobre Hoja Honda, con marcas finas al 25, 50 y 75 %. Debajo, "$112,40 de $300,00", su par «≈ Bs … de ≈ Bs …» cuando hay tasa y la fecha destino.

### Escalera de la tasa (Espejo)
`EscaleraTasa` dibuja **solo** los dos puntos reales del contrato (tasa de inicio y de cierre con sus fechas), unidos por un tramo recto de 2 dp en `primary`, con guías punteadas hasta la línea base. No interpola ni calcula montos; sin tasa de inicio no se dibuja. Semántica: «La tasa BCV pasó de 475,39 Bs/USD el 01 nov a 498,73 Bs/USD el 27 nov».

### Talón del comprobante
`Lamina(estilo: recibo)`: papel claro con borde dentado arriba y abajo y contorno en Regla. El total aparece una sola vez, bajo el doble subrayado, en Proxima Nova Bold 26 sp.

### Tarjeta de crédito dibujada
- Proporción 1,586 y esquinas de 20 px, con un degradado del tono del banco a casi negro y dos brillos circulares suaves.
- **Frente:** banco, red en texto espaciado (VISA / MASTERCARD), chip dorado, icono contactless, "••••  ••••  ••••  7781", "VENCE ••/••", titular y logo de la red. **Reverso:** banda magnética, franja de firma, "CVV ***" y "Ahorra+ solo conoce los últimos 4 dígitos de tu tarjeta." Gira en Y en 700 ms; sin animaciones, el cambio es instantáneo. El número completo nunca existe en Ahorra+.

### Mis bancos (login)
Encabezado de folio desplegable: "Mis bancos (3)", un resumen y un chevron que gira. Debajo, un asiento numerado por banco.
- **Sin saldo rápido:** los bancos que este equipo recuerda, con "••••" en vez de montos y una nota para activar Saldo rápido.
- **Con saldo rápido activo en este equipo:** `GET /saldo-rapido` (token de solo lectura ligado al dispositivo) y cada institución con su USD y Bs, más el total bajo el doble subrayado.
- **Otra cédula o equipo nuevo:** no muestra bancos. Si entra otra persona, el token de saldo rápido del usuario anterior se borra.

### Inputs / Fields
- **Estilo:** relleno de Lámina, borde de 1 px en Regla y esquinas de 8 px. **Enfoque:** borde de 2 px en `primary`. **Error:** borde y mensaje en Tinta Roja; el mensaje dice el problema y cómo resolverlo.
- La cédula del ingreso se escribe sobre un renglón (raya inferior de 1,5 px en Tinta) en Proxima Nova Bold 28 sp.

### PIN
Seis casillas de papel con su raya inferior (vino y un punto cuando está llena; nunca el dígito), anunciadas como «PIN: 3 de 6 dígitos». Teclado plano de teclas de 64×56 dp (≥ 48 dp) con dígitos en Proxima Nova Bold 28 sp y renglones de 1 px entre filas.

### Estados de carga, vacío y error
- **Carga:** renglones esqueleto planos en Hoja Honda (un título y tres asientos), sin brillo ni giro, anunciados como "Cargando…".
- **Vacío:** icono en un cuadro de Hoja Honda, título y texto con voz de marca. Solo lleva una acción si la pantalla ya la tenía en ese estado; los vacíos de Pagar, Puntos (movimientos y canjes) y Vínculos son informativos (UI-14).
- **Error:** título, el mensaje del contrato y "Reintentar", anunciado. Los asientos del cofre fallan en una sola línea («No pudimos cargar los asientos» + "Reintentar") sin tumbar el resto del Cofre.
- **Pago reintentable:** aviso en Hoja Honda con un reloj: el pago está en proceso, nunca en rojo; se reintenta con el mismo intento.

### Movimiento
| Gesto | Animación | Movimiento reducido |
|---|---|---|
| **Estampar** (aparece una estampa) | escala 1,25 → 1,0 con `easeOutBack` y opacidad 0 → 1 en 240 ms | estado final inmediato |
| **Pasar página** (navegar hacia adelante, solo Windows, Linux y Fuchsia) | la página nueva entra desde la derecha (0,12 → 0) con un filo de 1 px en Regla y un fundido; la anterior se corre −0,04 (`PasarPagina`, duración de la ruta). Pasar página solo con anfitrión Windows, Linux o Fuchsia (app o web), que es el mapa de `pageTransitionsTheme` en `app_theme.dart` y lo que fija la prueba E-1; en la web sobre macOS, iOS o Android, y en las apps de iOS, macOS y Android, se usa la transición del sistema para conservar el gesto de volver y el atrás predictivo (UI-13) | sin desplazamiento ni fundido |
| Pasos del ingreso | fundido de 180 ms | inmediato |
| Dona | barrido de 900 ms y selección de 280 ms | inmediato |

Sin entradas en cascada ni brillos. Sin vibración (UI-13: solo visual).

### Navigation
Barra inferior Material 3 de 72 dp sobre Lámina, con una regla superior de 1 px (sin sombra). El indicador es una píldora Rosa Vino. Los iconos son outlined en reposo y rellenos al seleccionar.

## Do's and Don'ts

### Do:
- **Do** muestra cada monto en Bs y USD, con la tasa BCV vigente y su fecha en la misma vista; en un asiento, la otra moneda debajo.
- **Do** asienta el contenido en renglones sobre la hoja, bajo encabezados de folio; usa la lámina solo para "otro papel".
- **Do** usa una cifra protagonista por pantalla y una estampa grande por vista.
- **Do** usa las tintas de libreta solo en gráficos, en orden fijo, con leyenda-lista visible.
- **Do** pinta los días colchón como días cubiertos (contorno punteado), nunca como error.
- **Do** mantén "Simulación informativa, no asesoría." bajo el Espejo de Impacto y el asistente de IA.
- **Do** muestra solo los últimos 4 dígitos de cualquier tarjeta o cuenta.
- **Do** mantén los botones en píldora (UI-10).

### Don't:
- **Don't** vuelvas a poner tramas, guilloché o rayas en el fondo.
- **Don't** uses reglas verticales, monoespaciada ni mayúsculas fuera de una estampa.
- **Don't** pongas el contenido en tarjetas iguales sobre gris ni uses un solo radio para todo.
- **Don't** uses violeta, rojo ni verde en la paleta de gráficos.
- **Don't** uses neón, brillos ni celebraciones estridentes: Ahorra+ no es cripto ni casino.
- **Don't** uses verde dinero, degradados ni sombras (salvo la tarjeta de crédito dibujada).
- **Don't** uses ilustraciones, mascotas ni confeti.
- **Don't** escribas «tasa de hoy»: la tasa es la vigente, con su fecha.
- **Don't** muestres montos antes del PIN salvo con saldo rápido activo en el equipo de confianza.
- **Don't** pintes un día sin aporte, un retiro ni un sello roto en Tinta Roja: romper un sello cuesta el multiplicador, nunca dinero.
