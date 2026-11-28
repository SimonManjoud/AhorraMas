# 2026-11-27-ui · Cambios del Carpintero — R0, R1, R2 y R3 (mejora de UI de la app Flutter)

> **Auditor externo (Codex): no leas auditoria-claude.md antes de emitir tu veredicto.**

| Campo | Valor |
|---|---|
| Proyecto | Ahorra+ · Impulsa Tech, C.A. |
| Autor | Carpintero (subagente Claude) |
| Fecha | 2026-11-27 |
| Estado | Ronda 1: `EN_DOBLE_AUDITORIA` → cierre `OBSERVADO`. **Ronda 2 (Fase E, E-1…E-9): entregada, `EN_DOBLE_AUDITORIA`** (no autoaprobada; ver §9 al final) |
| Rama | `ui-mejoras` (sin commit ni push) |
| Plan | `docs/auditorías/2026-11-27-ui-plan.md` · Decisiones: `docs/auditorías/2026-11-27-ui-decisiones.md` (UI-01…UI-04) |
| Alcance entregado | R0 (arnés de capturas) · R1 [ESTRICTA] · R2 [ESTRICTA] · R3 [OBLIGATORIA]. **R4 diferida (UI-02): no implementada** |
| Nota de formato | El plan sugería un `-rN-cambios.md` por rebanada; la mesa pidió un único `2026-11-27-ui-cambios.md`. Cada sección indica su rebanada para auditarla por separado |

---

## 1 · Contexto leído (Paso 0)

- `CLAUDE.md` (§4 restricciones, §7 estándares Flutter, §8 verificación), `AGENTS.md` (checklist §2, formato §3), `README.md`,
  `PRODUCT.md`, `DESIGN.md` (completos).
- `docs/arquitectura.md` (reglas R-01, R-07, R-10…R-19, R-23) y `docs/contrato-api.md` (`GET /tasas/hoy`, `GET /pagos-tdc*`,
  cotización): por grep y secciones relevantes. Confirmado: pagos y movimientos **no** traen tasa ni USD; `GET /tasas/hoy` sí existe.
- Plan del Líder (completo) y decisiones del usuario UI-01…UI-04.
- Código abierto (todo bajo `mobile/ahorra_mas_app/`): `lib/core/widgets/{comunes,dinero_widgets,libreta}.dart`,
  `lib/core/theme/app_theme.dart`, `lib/core/money/dinero.dart`, `lib/core/util/fechas.dart`, `lib/core/api/api_exception.dart`,
  `lib/core/di/providers.dart`, `lib/app/{app,shell,router}.dart`; `features/pagos/` (`pagar_screen`, `pago_tdc_flow_screen`,
  `resultado_pago`, `pagos_providers`, `domain/pagos_models`, `domain/intento_pago`, `domain/pagos_repository`);
  `features/cofre/presentation/` (`cofre_screen`, `meta_detalle_screen`, `crear_meta_screen`, `racha_screen`, `espejo_screen`,
  `widgets/cofre_widgets`, `widgets/boton_apartar`) y `domain/cofre_models`; `features/consolidacion/` (`home_screen` —solo
  lectura—, `cuenta_screen`, `consentimientos_screen`, `consolidacion_providers`, `domain/consolidacion_models`);
  `features/puntos/presentation/puntos_screen`; `features/asistente/presentation/asistente_screen`;
  `features/perfil/presentation/mas_screen`; `features/notificaciones/presentation/notificaciones_screen`;
  `lib/fake/fake_api.dart` (solo lectura: `tasaHoy`, `pagar`, `sellar`, `stepUp`, semilla de metas y cuentas).
- Pruebas: `test/widget/{helpers,flujos_test,recorrido_test,rediseno_test}.dart`, `test/data/idempotencia_test.dart`.
- SDK de Flutter (solo lectura) para entender el `Stepper` (`AnimatedCrossFade`) y ubicar `material_fonts/`.
- **No abierto:** `backend/` (incl. `backend/data/`), `mocks/`, `Documentos/` (no aplica a un cambio solo de UI).

---

## 2 · Qué y porqué, por rebanada

### R0 · Arnés de capturas y evidencia "antes" (habilitante, sin cambio visual)

- **Nuevo** `test/capturas/arnes_capturas.dart`: carga con `FontLoader` las TTF de `assets/fonts/` (Archivo, Archivo
  Condensada) y, desde el SDK, `MaterialIcons` y `Roboto` (ubica `FLUTTER_ROOT` o lo deriva de `flutter_tester`). Sin esto
  las capturas salen en Ahem. `configurarVista` fija 360×800 lógicos a 2× (PNG livianas), brillo y escala de texto, y los
  restaura en `tearDown`. `capturar` informa en consola cualquier excepción de layout en vez de abortar (es evidencia, no aserción).
- **Nuevo** `test/capturas/capturas_test.dart` (`@Tags(['capturas'])`): `FakeApi(latencia: 0, ahora: 2026-11-27 10:00)`;
  recorre en claro y oscuro login (cédula; PIN con **3 de 4 puntos**, nunca dígitos), Inicio, Inicio con porción, Cofre,
  Detalle de meta, Racha, Espejo, Pagar, flujo en el paso 4, resultado `EN_VERIFICACION` (pago `,77`), Puntos, Más y Asistente
  con recomendación; resultado `RECHAZADO` (pantalla real con la API falsa y `pagoInicial`); Inicio y Pagar a 1280×800 y a
  360×800 con texto 1,3×. 34 PNG.
- **Nuevo** `dart_test.yaml`: etiqueta `capturas` con `skip` por defecto (el rasterizado cambia entre Windows y Linux; no es
  puerta de CI).
- Ajuste posterior solo de prueba: tras R1 el resultado es más alto y "Listo" queda fuera de la lista perezosa; se añadió
  `scrollUntilVisible` antes de tocarlo. Las capturas "antes" se tomaron con la versión previa del arnés (mismo recorrido).

### R1 · Pagos: Dos Monedas y lo debitado según el estado [ESTRICTA]

Decisión (UI-03): Bs es la cifra principal (moneda real del débito) y el USD es **referencial a la tasa BCV del día**,
calculado en la app con `Dinero.bsAUsd` (entero, HALF_UP, R-01) desde `tasaHoyProvider` y **rotulado con su fecha** en la
misma vista (R-07: nunca se presenta como la tasa de la operación). Sin tasa ⇒ solo Bs + "Equivalencia en USD no disponible";
jamás un USD inventado.

| ID | Cambio | Dónde |
|---|---|---|
| (base) | Nuevos `Equivalencia` (`usdDeBs`, `bsDeUsd`, `rotulo`, `noDisponible`), `MontoBsConUsd` (Bs + "≈ $" en cifras tabulares) y `RotuloTasa` (píldora BCV con fecha o aviso de no disponible). `CampoMonto` gana `tasaBsX10000`/`fechaTasa` opcionales (equivalencia en vivo con `ValueListenableBuilder`; validación y céntimos intactos) | `lib/core/widgets/dinero_widgets.dart:41-160`, `:163-233` |
| **D-01** (ALTO) | Lo debitado sale del **estado** (R-17): `RECHAZADO`/`REVERSADO` ⇒ "Comisión: No se cobró (habría sido Bs X)" y "Total debitado: Bs 0,00"; `CAPTURADO`/`CONCILIADO` ⇒ "Total debitado = monto + comisión"; en proceso ⇒ "Total a debitar". La explicación (`resultado-explicacion`) no cambia | `resultado_pago.dart:167-204` |
| D-02 | Resultado en `Lamina` con `RotuloTasa` y cada monto con su "≈ $". `ResultadoPagoView` recibe `tasa`/`tasaCargando` por parámetro (sigue sin depender de Riverpod: las pruebas existentes la montan sin `ProviderScope`); `ResultadoPagoScreen` los toma de `tasaHoyProvider`. Valores alineados a la derecha | `resultado_pago.dart:41-66`, `:74-92`, `:127-144`, `:255-280` |
| D-03 | Flujo: subtítulo del paso 2, chips Mínimo/Total, cuentas de origen (menú en dos líneas con saldo Bs + ≈ $; cerrado, solo el nombre vía `selectedItemBuilder`), cotización y paso 4 con su par USD y el rótulo "a tasa BCV dd mmm" bajo el total; botón "Pagar Bs X ≈ $Y" (se reducen juntos con `FittedBox`, nunca se cortan); el `motivo` del step-up también lleva el par | `pago_tdc_flow_screen.dart:101-109`, `:126`, `:163`, `:187`, `:222-250`, `:262-270`, `:288-300`, `:350-433`, `:468-473` |
| D-05 | Error reintentable (red/5xx, mismo intento) ⇒ aviso **neutro "en proceso"**: fondo `hojaHonda`, icono reloj en `enProceso`, texto en tinta, `Semantics(liveRegion)`, clave `aviso-reintentable`. Texto "Puedes reintentar con seguridad…" intacto | `pago_tdc_flow_screen.dart:375-397` |
| D-06 | Resúmenes en `Lamina` con `_Linea` en cifras tabulares (`MontoBsConUsd`) | `pago_tdc_flow_screen.dart:475-530` |
| D-07 | "Intento abcd1234… - envíos: N" se conserva, en `tintaGris` (lógica intacta) | `pago_tdc_flow_screen.dart:425-432` |
| D-04 | Pagar: `RotuloTasa` arriba del límite; límite con "≈ $x de $y"; saldo total y pago mínimo con su "≈ $"; historial con "≈ $ - fecha" y el rótulo una sola vez bajo "Historial de pagos" | `pagar_screen.dart:29-112`, `:117-156`, `:158-262` |

**No cambia (verificable en el diff):** `ServicioPagoTdc`, `prepararIntento`, `_solicitud`, el `montoCts` enviado
(`_cotizacion!.montoCts`), el orden step-up → `POST`, `solicitarStepUp` (firma), ni ninguna `ValueKey` existente.
`_tasa` se **lee** (`ref.read`) dentro de `_pagar` y se **suscribe** (`ref.watch`) en `build` (`:103`, `:163`): no hay
`watch` fuera de `build`.

### R2 · Cofre y Cuenta: Dos Monedas, tasa con fecha y sello sin rojo [ESTRICTA]

| ID | Cambio | Dónde |
|---|---|---|
| **D-08** | `confirmar` gana `TonoConfirmacion {normal, peligro, compromiso}` (se mantiene `peligroso` por compatibilidad). "¿Romper el sello?" usa `compromiso` ⇒ botón en la **tapa vino**; el texto "pierdes el multiplicador… nunca tu dinero" no cambia. Cancelar meta, revocar vínculo y revocar dispositivo siguen en rojo | `comunes.dart:335-381`; `meta_detalle_screen.dart:133-139` |
| D-09 | Retiros del historial del cofre con icono en `tintaGris` | `meta_detalle_screen.dart:509-510` |
| D-10 | "Mis metas - $X apartados (≈ Bs Y a tasa BCV dd mmm)" con `tasaHoyProvider` | `cofre_screen.dart:30`, `:76`, `:95` |
| D-11 | Tasa con fecha "(27 nov)" (`Fechas.libreta(ruta.fecha)`; se omite si `fecha` es `null`) en la cuota destacada del Cofre, en `RutaDelDiaCard` y en el encabezado de la meta. En Inicio no se añadió nada (sigue habiendo un único "Tasa BCV") | `cofre_screen.dart:165-168`; `cofre_widgets.dart:84-86`; `meta_detalle_screen.dart:300-304` |
| D-12 | `pedirMonto(..., tasa:)` ⇒ `CampoMonto` muestra "≈ Bs X a tasa BCV dd mmm" mientras se escribe en Aportar, Retirar y Sellar | `meta_detalle_screen.dart:68`, `:79`, `:113`, `:538-570` |
| D-13 | Cuenta: saldo en `Lamina` con `RotuloTasa`; cada movimiento con su par (Bs→USD; USD/USDT→Bs, USDT≈USD como el consolidado) y el rótulo "Equivalencias a tasa BCV dd mmm" bajo "Movimientos" | `cuenta_screen.dart:13-24`, `:62-110`, `:120-150` |
| D-14 | Salidas en `tintaGris` con su signo (un gasto no es un error) | `cuenta_screen.dart:126-130` |
| D-15 | "¡Apartaste $X (Bs Y)!" con `aporte.montoBsCts` (si viene); "Retiraste $X (≈ Bs Y)" y el `motivo` del step-up del retiro con la tasa del día | `boton_apartar.dart:38-43`; `meta_detalle_screen.dart:52-58`, `:86-101` |
| D-16 | Crear meta: la fecha faltante se avisa **junto al campo** (texto en `peligro` bajo el `ListTile`, `Semantics(liveRegion)`), ya no por snackbar | `crear_meta_screen.dart:35`, `:70-77`, `:80-84`, `:164-175` |

### R3 · Estados (carga/vacío/error) y coherencia visual [OBLIGATORIA]

| ID | Cambio | Dónde |
|---|---|---|
| **D-17** | `LaminaEsqueleto`: bloques planos en `hojaHonda` sobre una lámina de 24 px, **estática** (sin brillo ni giro), `Semantics(label: 'Cargando…', liveRegion)`. Es el **valor por defecto de `VistaAsync`**, así Inicio, Cofre, Pagar y el resto lo obtienen sin tocar `home_screen.dart` (fuera de la lista de archivos del plan) | `comunes.dart:8-85` |
| D-18 | `VistaError`: título ("No pudimos cargar esto" / "Falta completar tu verificación"), mensaje del contrato, "Reintentar" (texto intacto), icono en tinta gris y `Semantics(liveRegion, container)` | `comunes.dart:87-139` |
| D-19 | Nuevo `EstadoVacio(icono, titulo, texto, accion?)` con voz de marca y acción útil, en: Cuenta, Vínculos ("Vincular un banco"), Pagar (tarjetas: "Gestionar vínculos"; historial), historial y reglas del cofre, Puntos ("Ir a mi Cofre", "Ver recompensas"), Notificaciones ("Estás al día") y Asistente | `comunes.dart:141-211`; `cuenta_screen.dart:115-123`; `consentimientos_screen.dart:69-77`; `pagar_screen.dart:56-62`, `:86-91`; `meta_detalle_screen.dart:451-455`, `:496-500`; `puntos_screen.dart:126-137`, `:257-268`; `notificaciones_screen.dart:36-46`; `asistente_screen.dart:316-320` |
| D-20 | Espejo, Racha y Detalle de meta reorganizados en `Lamina`s de 24 px, sin `Filete(doble: true)`. Se conservan `espejo-frase`, el aviso de simulación, "¿Qué es un día colchón?", la leyenda de marcas, la única insignia de sello y todos los textos de las pruebas. El "▼" del Espejo pasa a icono (`south_rounded`). En el detalle, la cifra principal va sola y "de $300,00 - %" debajo (con texto ancho o grande ya no se parte en columna). `RutaDelDiaCard` pierde la regla doble de la v1 (la lámina la pone quien la usa) | `espejo_screen.dart:92-200`; `racha_screen.dart:31-112`, `:159-175`; `meta_detalle_screen.dart:196-235`, `:280-312`, `:345-430`, `:440-535`; `cofre_widgets.dart:41-46`, `:73-77` |
| D-21 | Distribución del asistente con `AppTheme.serie(context, i)` (paleta categórica en orden fijo); la leyenda ya lleva nombre y % en texto. Segmentos con clave `distribucion-i` | `asistente_screen.dart:213-246` |
| D-22 | Tokens `nivelGold` / `nivelPlatinum` en `AhorraColores` (claro y oscuro, con `copyWith`/`lerp`); Puntos los usa (Gold ya no se pinta con la tinta) | `app_theme.dart:46-47`, `:81-85`, `:112-113`, `:141-142`, `:174-175`, `:200-201`; `puntos_screen.dart:57-63` |
| D-23 | `EtiquetaLibro` en píldora (radio 999, fondo 8 %, borde 55 %) | `cofre_widgets.dart:19-38` |
| D-24 | Racha sin llama: `event_repeat` en Puntos, Más y Notificaciones | `puntos_screen.dart:147`; `mas_screen.dart:32`; `notificaciones_screen.dart:18` |
| D-25 | Estado del consentimiento legible ("Activo", "Pendiente"…) bajo el título, en vez del código crudo como `leading` | `consentimientos_screen.dart:12-22`, `:80-102` |

**Contraste de los tokens nuevos (WCAG 2.x, luminancia relativa; calculado y verificado en prueba):**

| Token | Claro (sobre lámina `#FBFCFA`) | Oscuro (sobre lámina `#1A211C`) |
|---|---|---|
| `nivelGold` | `#8A6100` → **5,38:1** | `#E3B85C` → **8,82:1** |
| `nivelPlatinum` | `#56627A` → **5,96:1** (antes `#8E9AAF` = 2,76:1) | `#B7C2D6` → **9,15:1** |
| `tintaGris` (referencia) | `#47524A` → 7,93:1 | `#A9B8AD` → 7,94:1 |
| `sobreTapaTenue` / `tapa` | `#DDBBC3`/`#5C1726` → 7,46:1 | `#E3C3CB`/`#7A2236` → 6,13:1 |

---

## 3 · Archivos

**Modificados (19, todos en `mobile/ahorra_mas_app/lib/`):** `core/theme/app_theme.dart`, `core/widgets/comunes.dart`,
`core/widgets/dinero_widgets.dart`, `features/asistente/presentation/asistente_screen.dart`,
`features/cofre/presentation/{cofre_screen,crear_meta_screen,espejo_screen,meta_detalle_screen,racha_screen}.dart`,
`features/cofre/presentation/widgets/{boton_apartar,cofre_widgets}.dart`,
`features/consolidacion/presentation/{consentimientos_screen,cuenta_screen}.dart`,
`features/notificaciones/presentation/notificaciones_screen.dart`,
`features/pagos/presentation/{pagar_screen,pago_tdc_flow_screen,resultado_pago}.dart`,
`features/perfil/presentation/mas_screen.dart`, `features/puntos/presentation/puntos_screen.dart`.

**Nuevos:** `mobile/ahorra_mas_app/dart_test.yaml`; `test/capturas/arnes_capturas.dart`, `test/capturas/capturas_test.dart`,
`test/capturas/goldens/*.png` (34); `test/widget/pagos_ui_test.dart`, `test/widget/cofre_ui_test.dart`,
`test/widget/estados_ui_test.dart`; `docs/auditorías/2026-11-27-ui-evidencias/{antes,despues}/*.png` (34 + 34); este documento.

**No tocados (comprobado con `git status`):** `backend/`, `mocks/`, `tablero-kpis/`, `docs/contrato-*.md`, `docs/arquitectura.md`,
`Documentos/`, `CLAUDE.md`, `AGENTS.md`, `.gitignore`, `pubspec.yaml`/`pubspec.lock`, `lib/fake/fake_api.dart`, `lib/core/api/*`,
`lib/core/money/dinero.dart`, DTOs (`features/*/data/*`), modelos y `ServicioPagoTdc` (`features/*/domain/*`), `router.dart`,
`home_screen.dart`, `login_screen.dart`. **Ninguna prueba existente se modificó** (`flujos_test`, `recorrido_test`,
`rediseno_test`, `test/data/*`, `test/fake/*`, `test/core/*` intactas).

---

## 4 · Evidencia ejecutada (Windows 11, Flutter 3.47.9 stable)

| Comando (desde `mobile/ahorra_mas_app`) | Resultado real |
|---|---|
| `flutter analyze` (línea base, antes de tocar nada) | `No issues found!` (dato del plan, reconfirmado al iniciar) |
| `flutter test` (línea base) | 67 pruebas verdes (plan) |
| `flutter test --tags capturas --run-skipped --update-goldens test/capturas` (antes de R1) | `00:06 +6: All tests passed!` → 34 PNG copiadas a `…-evidencias/antes/` |
| `flutter analyze` (final) | `No issues found! (ran in 2.8s)` |
| `flutter test` (final) | `00:05 +91 ~1: All tests passed!` → **91 = 67 existentes + 24 nuevas** (8 `pagos_ui_test`, 8 `cofre_ui_test`, 8 `estados_ui_test`); `~1` = archivo de capturas omitido por la etiqueta |
| `flutter test --tags capturas --run-skipped --update-goldens test/capturas` (final) | `00:05 +6: All tests passed!`, sin avisos de excepción de layout (tampoco a 1,3× ni a 1280×800) → 34 PNG copiadas a `…-evidencias/despues/` |
| `git status --short` (final) | Solo cambios bajo `mobile/ahorra_mas_app/` y `docs/auditorías/` (lista del §3) |
| `cd backend && ./mvnw test`, simuladores, `python scripts/prueba_e2e.py` | **NO EJECUTADO** — fuera de alcance (no se tocó núcleo ni simuladores; la E2E no usa la app), como indica el plan §10 |
| `flutter run --dart-define=FAKE_API=true` (demo manual en emulador) | **NO EJECUTADO** — entorno no interactivo y sin emulador en esta sesión. Sustituto: el arnés recorre la app real con la API falsa y deja las capturas de cada pantalla |

**Pruebas nuevas (qué regla prueban):**

- `pagos_ui_test.dart`: `RECHAZADO` y `REVERSADO` (monto 100051, comisión 3000) ⇒ "Total debitado" = "Bs 0,00", "No se cobró",
  y **nunca** "Bs 1.030,51" (R-17); `CAPTURADO` ⇒ total = monto + comisión con su "≈ $"; `EN_VERIFICACION` ⇒ "Total a debitar",
  sin icono de fallo; equivalencia = `Dinero.usd(Dinero.bsAUsd(100077, 4987321))` = "$2,01" y la píldora "Tasa BCV 27 nov";
  `Equivalencia` redondea medio céntimo hacia arriba en enteros (1 cts Bs a 2 Bs/USD ⇒ "$0,01"); sin tasa (proveedor en error)
  ⇒ Bs + "Equivalencia en USD no disponible" y **ningún "$"** en la pantalla; flujo completo con un repositorio que falla por red
  la primera vez ⇒ aviso `aviso-reintentable` sin `colorScheme.error` (texto y fondo), con reloj y `liveRegion`, y el reintento
  envía **la misma `Idempotency-Key`** (`claves[1] == claves[0]`) hasta "Pago en proceso".
- `cofre_ui_test.dart`: "Romper sello" con fondo = `AhorraColores.tapa` y ≠ `peligro`, una sola `SelloRectangular` en el
  detalle; `RutaDelDiaCard` con "(27 nov)" y "Apartar $2,40" intacto; `CampoMonto` USD→Bs ("≈ Bs 1.196,96 a tasa BCV 27 nov"),
  Bs→USD y sin tasa (no inventa "≈"); Cofre con **dos metas selladas** (se sella la segunda por la API falsa) ⇒ exactamente una
  insignia, y "Mis metas" con "$", "Bs" y "a tasa BCV"; diálogo "Aportar" con la equivalencia en Bs de la tasa del día y su
  fecha; Cuenta: cada movimiento con su "≈ $" exacto, píldora de tasa, rótulo y salidas sin `peligro`.
- `estados_ui_test.dart`: `VistaAsync` en error (título, mensaje, "Reintentar", `liveRegion`); en carga (`LaminaEsqueleto`,
  sin `CircularProgressIndicator`, etiqueta "Cargando…", se asienta en < 3 cuadros); Inicio con `FakeApi(latencia: 300 ms)`
  muestra el esqueleto y luego "Posición global"; `EstadoVacio` con acción; **contraste ≥ 4,5:1** de `nivelPlatinum`,
  `nivelGold`, `tintaGris` (sobre lámina y hoja honda) y `sobreTapaTenue`/`tapa` en claro y oscuro; Espejo y Racha en láminas,
  sin filetes dobles, con frase, aviso y colchón; Asistente con segmentos de colores distintos y sin icono de llama en Más;
  Vínculos con "Activo" y sin "activo".

---

## 5 · Capturas

`docs/auditorías/2026-11-27-ui-evidencias/antes/` y `…/despues/`, 34 pares con el mismo nombre: `01-login-cedula`,
`02-login-pin` (3 puntos), `03-inicio`, `04-inicio-porcion`, `05-cofre`, `06-meta-detalle`, `07-racha`, `08-espejo`,
`09-pagar`, `10-pago-paso4`, `11-resultado-en-verificacion`, `12-resultado-rechazado`, `13-puntos`, `14-asistente`, `15-mas`
(cada una `-claro` y `-oscuro`), más `inicio-1280`, `pagar-1280`, `inicio-texto130`, `pagar-texto130`. Solo datos de la demo
(María, V-12345678). Las de Inicio y login no cambian a propósito (Inicio no se tocó). Las de 1280×800 muestran que el ancho
máximo y el riel siguen pendientes (R4).

---

## 6 · Riesgos conocidos

1. **Prueba existente sensible al alto del flujo de pago.** `recorrido_test.dart` "pago TDC completo" toca "Continuar" y
   `btn-pagar` **sin desplazar** a 360×800 con la fuente Ahem de las pruebas (cada letra mide 1 em, más ancha que Archivo). Con
   el par USD el contenido creció; se compactó (láminas con relleno 12, filas con 2 px, rótulo de una línea, sin ayuda en vivo
   en el campo de monto del flujo ni en el desplegable cerrado) hasta que ambos centros quedan sobre la barra (≈ 702 y ≈ 715 px;
   la barra empieza en 728). Cualquier línea más en los pasos 2 o 4 romperá esa prueba. No se tocó la prueba.
2. **Equivalencia referencial, no tasa de la operación (R-07).** Se rotula siempre con la fecha de la tasa del día. Montos muy
   pequeños pueden mostrar "≈ $0,00" (p. ej. comisión de Bs 2,00 a 498,73): es el redondeo entero correcto. Pedir al núcleo la
   tasa del pago queda para un ciclo futuro (UI-03).
3. **En el flujo de pago, el campo "Monto a pagar" no muestra la equivalencia mientras se escribe** (se retiró por el punto 1);
   aparece en la cotización inmediatamente después de "Ver comisión". El desplegable cerrado muestra solo la cuenta; el saldo
   con su par Bs/USD se ve en el menú.
4. **El esqueleto es el valor por defecto de `VistaAsync`**: cambia la carga en todas las pantallas, también en secciones
   pequeñas (reglas, historial del asistente, cuentas de origen). Es estático y se alinea arriba; no se vio regresión en las 91
   pruebas ni en las capturas.
5. **Cambio de API compatible en `confirmar`**: nuevo `tono`; `peligroso: true` sigue funcionando (ajustes, consentimientos,
   cancelar meta).
6. **Texto preexistente con doble punto** en el rechazo de la API falsa ("…cuenta de origen.. No se debitó…", visible en
   `12-resultado-rechazado`): lo arma `resultado_pago.dart` con un `motivoRechazo` que ya termina en punto. El plan pide no
   tocar la explicación (`resultado-explicacion`); se deja anotado (INFO).
7. Las capturas dependen del rasterizado de Windows; son evidencia, no puerta de CI.

---

## 7 · Hallazgos del plan no atendidos (con motivo)

| ID | Motivo |
|---|---|
| D-30, D-31, D-32, D-33, D-34, D-35, D-36 | **R4 diferida por el usuario (UI-02).** No se implementó nada de R4, ni lo que "caía gratis" en archivos ya tocados: no se añadieron `tooltip` a las flechas del Espejo (D-33, `espejo_screen.dart`), ni `Semantics(header)` en `TituloSeccion` (D-36, `comunes.dart`), ni se cambió `isDense` del desplegable del detalle de meta (D-32, `meta_detalle_screen.dart`), ni `PildoraTasa`/`MarcaDia` (D-34, `libreta.dart`), ni mínimos táctiles del tema (D-32, `app_theme.dart`). Quedan anotados para R4 |
| D-37 | Fuera de las rebanadas (registro); cola futura, como dice el plan |
| D-26, D-27 | **Se mantienen tal cual por decisión UI-04** (sombra de la tapa vino y degradado del ingreso). Divergencia DESIGN.md ↔ código: DESIGN.md dice que solo la barra de navegación y la tarjeta dibujada llevan sombra (Elevation) y que el único degradado es el de la tarjeta (Overview); el código mantiene `home_screen.dart:163` y `login_screen.dart:409-418` |
| D-28, D-29 | INFO del plan, fuera de alcance (separador " - " fijado por pruebas; `double` preexistentes solo de geometría). No se introdujo ningún `double` sobre montos: los nuevos `double` del diff son de dibujo (anchos/altos del esqueleto, tamaño de fuente) |
| Docs (plan §4/§0.7) | **`DESIGN.md` y `README.md` NO se actualizaron**: la mesa limitó este encargo a `mobile/ahorra_mas_app/` y `docs/auditorías/`. Queda para la mesa decidir quién los edita. Texto propuesto: (a) DESIGN.md › Dos Monedas: "Cuando el contrato no trae la tasa de la operación (pagos, movimientos), el USD se muestra como equivalencia referencial a la tasa BCV del día, rotulada con su fecha ('≈ $2,01 a tasa BCV 27 nov'); sin tasa, solo Bs y 'Equivalencia en USD no disponible'." (b) Colors: tokens `nivel-gold` `#8A6100` / `#E3B85C` y `nivel-platinum` `#56627A` / `#B7C2D6`. (c) Components: "Carga: lámina esqueleto plana en Hoja Honda, sin brillo"; "Estado vacío: icono en círculo Hoja Honda, título, texto y una acción". (d) Overview/Elevation: registrar la sombra de la tapa y el degradado del ingreso (UI-04). README › Pruebas: "91 pruebas de la app" y el comando de capturas |

---

## 8 · Cómo reproducir

```bash
cd mobile/ahorra_mas_app
flutter analyze                       # → No issues found!
flutter test                          # → +91 ~1: All tests passed!
flutter test test/widget/pagos_ui_test.dart test/widget/cofre_ui_test.dart test/widget/estados_ui_test.dart   # solo las nuevas (24)
flutter test --tags capturas --run-skipped --update-goldens test/capturas   # regenera test/capturas/goldens/*.png
flutter run --dart-define=FAKE_API=true   # demo manual: V-12345678 / PIN 1234
```

Recorrido manual sugerido para la demo: Pagar (píldora de tasa, límite y tarjeta con "≈ $") → pagar Bs 1.000,77 (paso 4 con
"≈ $2,01 a tasa BCV dd mmm" y botón dual) → resultado en proceso ("Total a debitar") → Cofre ("Mis metas" con Bs, tasa con
fecha) → meta → "Romper sello" (botón vino, no rojo) → Aportar (equivalencia en Bs al escribir) → Espejo y Racha (láminas)
→ Inicio → una cuenta (movimientos con su par, salidas sin rojo).

No me autoapruebo: queda para la doble auditoría (Auditor-Claude ∥ Codex) con foco en R-01, R-07, R-17, Dos Monedas,
idempotencia del flujo de pago y los engranajes del Cofre.

---

## 9 · Ronda 2 (Fase E): correcciones E-1…E-9 del cierre

> **Auditor externo (Codex): no leas auditoria-claude.md antes de emitir tu veredicto.** Esta ronda se audita sobre el
> diff de corrección (lista de archivos en §9.3) y contra la máquina de estados (`EstadoPago.java`) y la tasa de origen.

### 9.1 · Contexto leído (Paso 0 de la ronda 2)

`CLAUDE.md` (§4, §7 Flutter, §8), `AGENTS.md`, `README.md`, `PRODUCT.md`, `DESIGN.md` (completos), `docs/contrato-api.md`
(`GET /consolidado`, `GET /tasas/hoy`, metas, pagos `:100-249`) y el paquete completo en `docs/auditorías/`: plan, decisiones
UI-01…UI-04, esta entrega (ronda 1), `auditoria-claude.md`, `auditoria-codex.md` y **`cierre.md` (§6, E-1…E-9)**. Código abierto
antes de tocarlo: `resultado_pago.dart`, `pago_tdc_flow_screen.dart`, `pagar_screen.dart`, `pagos_models.dart` (`EstadoPago`,
9 valores), `dinero_widgets.dart`, `libreta.dart` (`Rubrica`, `PildoraTasa`), `cuenta_screen.dart`, `consolidacion_providers.dart`,
`consolidacion_models.dart` (`Cuenta`, `Tasa`), `ajustes_screen.dart`, `meta_detalle_screen.dart`, `cofre_screen.dart`,
`cofre_widgets.dart`, `fake_api.dart` (solo lectura: `_tasaEn`, `tasaHoy`, `avanzarReloj`, `movimientosCuenta`,
`cambiarEstatusMeta`), las pruebas `helpers.dart`, `recorrido_test.dart`, `pagos_ui_test.dart` y `cofre_ui_test.dart`, el arnés
`test/capturas/*` y el SDK (`stepper.dart`, `animated_cross_fade.dart`) para entender qué contenido del `Stepper` queda en el árbol.
**No abierto:** `backend/` (incl. `backend/data/`), `mocks/`, `Documentos/`, `C:\dev\Fintech-s3fix`.

### 9.2 · Qué se hizo por cada E-x

| # | Hallazgo | Cambio (archivo:línea) | Prueba nueva | Resultado |
|---|---|---|---|---|
| **E-1** | C-01 (ALTO) | `resultado_pago.dart:189-195`: `switch` **exhaustivo, sin `default`**, sobre los 9 `EstadoPago`: `pendiente`/`autorizado`/`enVerificacion` → «Total a debitar»; `capturado`/`conciliado` → «Total debitado»; **`conDiferencia` → «Total debitado (en revisión)»** (monto + comisión); `desconocido` → «Total de la operación»; `rechazado`/`reversado` → `_sinCobro` (Bs 0,00 y «No se cobró»). Un estado nuevo no compila hasta que se decida su rótulo | `pagos_ui_test.dart:264-313`: tabla de los 9 estados (más una prueba que verifica que la tabla cubre `EstadoPago.values`), cada uno con su rótulo exacto y el total **en la misma fila** (Bs 1.030,51 o Bs 0,00); y `CON_DIFERENCIA` → `REVERSADO` en el mismo árbol (pasa a «Total debitado» Bs 0,00 + «No se cobró»). `pagos_ui_test.dart:103-107` (EN_VERIFICACION) intacto | Verde. `CON_DIFERENCIA` nunca dice «Total a debitar» |
| **E-2** | C-03 Resultado (ALTO) + C-04 mínimo | `resultado_pago.dart:134-144`: bajo `RotuloTasa`, solo con tasa, `Rubrica('Montos en Bs; equivalencia en USD a tasa BCV dd mmm (tasa de hoy, no la del pago)')` (clave `resultado-rubrica-tasa`). No se tocó `PildoraTasa` ni `libreta.dart` (UI-02) | `pagos_ui_test.dart:315-355`: (a) pago del 13/11 con tasa del 27/11 ⇒ «no la del pago» y «a tasa BCV 27 nov» (la píldora sigue siendo la única «Tasa BCV» con mayúscula); (b) 360×800 a **1,3× real** (`textScaler.scale(10) == 13`): `RenderParagraph.didExceedMaxLines == false` y el texto contiene «a tasa BCV 27 nov» completo; (c) sin tasa: sin rúbrica, «Equivalencia en USD no disponible», ningún «$» | Verde. Captura `resultado-texto130`: la píldora se corta («Tasa …», D-34, R4) y la rúbrica envuelve con «27 nov» íntegro |
| **E-3** | C-03 flujo (ALTO), C-06 y C-09 | `pago_tdc_flow_screen.dart`: (1) nuevo `_RubricaEquivalencias` (`:481-503`) al inicio del paso 1 (`:455`) y del paso 2 (`:216`): con tasa, «Montos en Bs; equivalencia en USD a tasa BCV dd mmm»; con error, «Equivalencia en USD no disponible»; cargando, nada. No contiene «Total a debitar». (2) `CampoMonto` del paso 2 recibe `tasaBsX10000`/`fechaTasa` (`:285-286`): vuelve la equivalencia en vivo. (3) `_Linea`: `Flexible` → `Expanded` + `Align(centerRight)` (`:550-565`), como `_Fila`. El `montoCts` enviado sigue siendo `_cotizacion!.montoCts` (sin cambios en `_solicitud`, `_pagar` ni `ServicioPagoTdc`) | `pagos_ui_test.dart:357-449`: (a) pasos 1 y 2, antes de «Ver comisión», con «a tasa BCV 27 nov» (en el paso 2, buscado **dentro del `Form`**); (b) `tasaHoyProvider` en error ⇒ aviso en ambos pasos y `find.textContaining('$')` vacío, también tras escribir el monto; (c) `enterText('1.000,77')` ⇒ «≈ $2,01 a tasa BCV 27 nov» (`Dinero.bsAUsd(100077, 4987321) == 201`); (d) a 1,3× real, la rúbrica del paso 2 no excede sus líneas | Verde. Capturas `pago-paso2-claro/oscuro` y `10-pago-paso4` (cifras ya alineadas a la derecha) |
| **E-4** | C-06 (MEDIO) | `recorrido_test.dart:138-141` y `:152-155`: `ensureVisible` + `pumpAndSettle` antes de «Continuar» y de `btn-pagar`. **Justificación línea por línea:** «se desplaza al control antes de tocarlo; la regla probada no cambia». Mismos pasos y mismas aserciones (`MARIA PEREZ`, `otp-demo`, «Pago en proceso», `EN_VERIFICACION`, `montoCts: 100077`) | No aplica (prueba existente). **Contraprueba ejecutada:** con la versión de `HEAD` de `recorrido_test.dart` y E-3 aplicado, «pago TDC completo» **falla** (`tap()` en (198, 759) no acierta; luego `MARIA PEREZ` aparece 2 veces, `recorrido_test.dart:142`). Con E-4, verde | La prueba ya no condiciona la UI a que los controles queden visibles sin desplazar |
| **E-5** | C-02 (ALTO) | `cuenta_screen.dart:24-29` (`_equivalenciaSaldo`) y `:101-105`: se retiró la línea basada en la instantánea (`saldoBsCts`/`saldoUsdCts`). Con tasa: VES ⇒ `Equivalencia.usdDeBs(saldoCts, tasa)`; otra moneda (USD, USDT) ⇒ `Equivalencia.bsDeUsd(saldoCts, tasa)`, la misma regla que `_equivalenciaMovimiento`. Sin tasa: no hay línea y `RotuloTasa` avisa | `cofre_ui_test.dart:221-291`: cuenta VES de Bs 1.000,00 con `saldoUsdCts` 200 (calculado a Bs 500/USD) y `tasaHoyProvider` a 10.000.000 (Bs 1.000/USD, 27 nov) ⇒ «≈ $1,00» y **ningún «$2,00»**; cuenta USD de $2,50 con el `saldoBsCts` de la instantánea ⇒ «≈ Bs 2.500,00», nunca «1.250,00»; tasa en error ⇒ la lámina de saldo no contiene ningún «$» y muestra el aviso. `cofre_ui_test.dart:180-201` intacta y verde | Verde. Una sola fuente de tasa por vista |
| **E-6** | C-05 (MEDIO) | `ajustes_screen.dart:106`: `ref.invalidate(tasaHoyProvider);` (una línea; el `import` ya existía). Autorizado por el Líder | `pagos_ui_test.dart:451-497`: app completa con `FakeApi(ahora: 27 nov)`: Pagar muestra «Tasa BCV 27 nov» → Más → Perfil y seguridad → avanzar 1 día → volver a Pagar **sin arrastrar** ⇒ «Tasa BCV 28 nov» y «a tasa BCV 28 nov», y ya no «27 nov». **Contraprueba ejecutada:** sin la línea, la prueba falla en `pagos_ui_test.dart:491` (0 widgets con «a tasa BCV 28 nov»); restaurada, verde | Verde |
| **E-7** | C-08 (MEDIO), implementada completa | (1) `resultado_pago.dart:202-222`: «(habría sido Bs 30,00 ≈ $0,06)» con `Equivalencia.usdDeBs`; sin tasa, solo Bs. (2) `meta_detalle_screen.dart:293-300`: «de $300,00 (≈ Bs 149.619,63) - 37,46 %» con la tasa de `meta.cuotaHoy` (rotulada con su fecha en el mismo encabezado); sin cuota, igual que antes. (3) `:362` y `:377-379`: «$50,00 (≈ Bs 24.936,61) sellados hasta …»; la insignia `SelloRectangular` sigue solo en USD (DESIGN.md). (4) `pagar_screen.dart:153-157`: «≈ $0,00 de ≈ $1.002,54» | `pagos_ui_test.dart:533-551`: rechazado con tasa ⇒ texto exacto «(habría sido Bs 30,00 ≈ $0,06)» (`Dinero.bsAUsd(3000, 4987321) == 6`); sin tasa ⇒ «(habría sido Bs 30,00)» y ningún «$». `cofre_ui_test.dart:293-354`: meta con cuota ⇒ «≈ Bs» exacto en el objetivo y en el texto del sello, la insignia sin «Bs», «(27 nov)» en la vista; meta pausada (sin cuota) ⇒ objetivo exacto «de $… - …» sin «≈ Bs». El límite «≈ … de ≈ …» se verifica con una `RegExp` en la prueba de E-6 | Verde |
| **E-8** | C-07 (MEDIO) | **`DESIGN.md`:** (a) Dos Monedas (`:176`): equivalencia referencial a la tasa **de hoy**, con «≈» y su fecha, la aclaración «tasa de hoy, no la del pago» para operaciones pasadas, el aviso sin tasa y la rúbrica que envuelve; (b) `nivel-gold`/`nivel-platinum` en el frontmatter (`:20-21`) y una viñeta en *Colors* con los pasos oscuros y sus contrastes; (c) subsección *Estados de carga, vacío y error*; (d) excepciones UI-04 en *Overview* (degradado del ingreso) y *Elevation* (sombra de la tapa); (e) romper el sello en Vino Tapa, nunca en Tinta Roja; (f) fuera de la tapa, la píldora encabeza Pagar, el resultado y Cuenta, puede recortarse (R4) y la fecha se repite en la rúbrica; (g) primario de pago «Pagar Bs 1.002,77 ≈ $2,01»; (h) Tinta Gris para salidas y retiros, Tinta Roja no marca gastos; (i) fecha del comentario de conciliación → 2026-11-27. Se mantiene el «*Pendiente:*» del riel (R4). **`README.md`:** `:103` → «118 pruebas de la app» (cifra real de esta ronda) y, en el mismo bloque, el comando de capturas bajo demanda. **`:108` no se tocó** (registro histórico de la Sesión 3) | No aplica | `git diff --stat`: `DESIGN.md` 18+/7-, `README.md` 2+/1-. Ningún `.md` nuevo fuera de `docs/auditorías/` |
| **E-9** | Evidencia | `capturas_test.dart:108-112` (paso 2 antes de cotizar, tras escribir el monto: `pago-paso2-claro` y `-oscuro`); `:239-247` (`resultado-texto130`, pago aplicado del 13/11 a 1,3×). `_resultadoRechazado` usa ahora un `_resultado(fake, pago)` común (mismo `Pago` rechazado). «Ver comisión» se toca con `_tocar` (desplaza antes) | Arnés bajo demanda | 37 PNG en `2026-11-27-ui-evidencias/despues-r2/` (las 34 de la ronda 1 + 3 nuevas). `despues/` de la ronda 1 **no se sobrescribió** |

**Ajustes adicionales dentro del alcance de C-03/C-04** (pedido de la mesa: «rúbrica que envuelve con la fecha completa en toda
vista con "≈ $", aclarando tasa de hoy, no la de la operación»):

- **Pagar** (`pagar_screen.dart:50-59`): la rúbrica, que en la ronda 1 estaba bajo «Historial de pagos», sube a la cabecera, justo
  bajo la píldora, una sola vez para toda la vista: «Montos en Bs; equivalencias en USD a tasa BCV 27 nov (tasa de hoy, no la de
  cada pago)» (clave `pagar-rubrica-tasa`). Motivo: en `despues/pagar-texto130.png` la primera pantalla mostraba los «≈ $» del
  límite y de la tarjeta con la píldora cortada y la fecha completa fuera de vista. Prueba nueva `pagos_ui_test.dart:499-531`: a
  1,3× real la rúbrica no excede sus líneas, contiene «a tasa BCV 27 nov» y «no la de cada pago», y queda **por encima** de la línea
  del límite. Captura `despues-r2/pagar-texto130.png`.
- **Cuenta** (`cuenta_screen.dart:119-120`): el rótulo de movimientos dice «Equivalencias a tasa BCV 27 nov (tasa de hoy, no la de
  cada movimiento)». La aserción existente `textContaining('Equivalencias a tasa BCV')` no cambia y sigue verde.
- **Flujo, pasos 1–2:** se usa el texto exacto del cierre, sin «no la de la operación». Ahí las cifras son de hoy (saldo, estado de
  cuenta, monto a pagar) y la operación aún no existe, así que esa aclaración confundiría. El USD sigue con «≈» y su fecha.
- Ninguna rúbrica nueva usa «Tasa BCV» con mayúscula. Inicio no cambió: sus capturas son idénticas byte a byte a las de la ronda 1.

**Una aserción de una prueba de la ronda 1 cambió, sin debilitarse:** `pagos_ui_test.dart:89-91` esperaba el texto exacto
«(habría sido Bs 30,00)», que E-7 reemplaza a propósito. Ahora espera el texto exacto nuevo «(habría sido Bs 30,00 ≈ $0,06)», que
es más estricto porque también fija el USD. Las demás aserciones de esa prueba no cambian.

### 9.3 · Archivos de la ronda 2

- **Producto (`lib/`):** `features/pagos/presentation/{resultado_pago,pago_tdc_flow_screen,pagar_screen}.dart`,
  `features/consolidacion/presentation/cuenta_screen.dart`, `features/cofre/presentation/meta_detalle_screen.dart` y
  `features/perfil/presentation/ajustes_screen.dart` (1 línea, autorizada en el cierre §3.5).
- **Pruebas:** `test/widget/pagos_ui_test.dart` (+22), `test/widget/cofre_ui_test.dart` (+5), `test/widget/recorrido_test.dart`
  (+6 líneas: dos `ensureVisible` con su comentario) y `test/capturas/capturas_test.dart` (+3 capturas).
- **Docs existentes:** `DESIGN.md` y `README.md` (`:103` y el comando de capturas).
- **Evidencia:** `docs/auditorías/2026-11-27-ui-evidencias/despues-r2/` (37 PNG); `test/capturas/goldens/` regeneradas (37).
- **No tocados:** `fake_api.dart`, DTOs (`features/*/data/*`), `features/*/domain/*` (incl. `ServicioPagoTdc` y `EstadoPago`),
  `dinero.dart`, `libreta.dart` (`PildoraTasa`), `router.dart`, `home_screen.dart`, `login_screen.dart`, `cofre_widgets.dart`,
  `pubspec.*`, `.gitignore`, `backend/`, `mocks/`, `docs/contrato-*.md`, `docs/arquitectura.md` y `Documentos/`. Ninguna
  `ValueKey` existente se renombró. Solo se añadieron `resultado-rubrica-tasa`, `pago-rubrica-tasa`, `pagar-rubrica-tasa`,
  `cuenta-saldo-equivalencia`, `meta-objetivo` y `sello-texto`.

### 9.4 · Evidencia ejecutada (Windows 11, Flutter 3.47.9 stable, desde `mobile/ahorra_mas_app`)

| Comando | Resultado real |
|---|---|
| `flutter test` (línea base de la ronda 2, antes de tocar nada) | `00:06 +91 ~1: All tests passed!` |
| `flutter test` tras los cambios de producto y antes de las pruebas nuevas | `+89 ~1 -2`: fallaban solo los dos casos RECHAZADO/REVERSADO en `pagos_ui_test.dart:85` (el texto «(habría sido Bs 30,00)» que E-7 reemplaza). `recorrido_test` ya en verde con E-4 |
| Contraprueba de E-6 (línea de `ajustes_screen.dart:106` retirada temporalmente y luego restaurada) | Prueba «E-6»: `-1`, `Found 0 widgets with text containing a tasa BCV 28 nov` (`:491`). Restaurada: verde; `git diff --stat` del archivo = 1 inserción |
| Contraprueba de E-4 (`recorrido_test.dart` de `HEAD` con E-3 aplicado, luego restaurado) | «pago TDC completo»: `-1` (`tap()` en (198,0, 759,0) no acierta; `MARIA PEREZ` ×2 en `:142`). Restaurado: verde |
| `flutter analyze` (final) | `No issues found! (ran in 2.2s)` |
| `flutter test` (final) | `00:06 +118 ~1: All tests passed!` → **118 = 91 de la ronda 1 + 27 nuevas** (22 en `pagos_ui_test`, 5 en `cofre_ui_test`); `~1` = archivo de capturas omitido por la etiqueta |
| `flutter test test/widget/pagos_ui_test.dart test/widget/cofre_ui_test.dart test/widget/recorrido_test.dart` | `00:03 +46: All tests passed!` (30 + 13 + 3) |
| `flutter test --tags capturas --run-skipped --update-goldens test/capturas` | `00:05 +7: All tests passed!`, sin ningún «AVISO capturas» (ninguna excepción de layout, tampoco a 1,3× ni a 1280×800) → 37 PNG copiadas a `despues-r2/` |
| `cmp` de `despues/` (ronda 1) contra `despues-r2/` | Cambian solo las vistas tocadas: `06-meta-detalle`, `09-pagar`, `10-pago-paso4`, `11-resultado-en-verificacion` y `12-resultado-rechazado` (claro y oscuro), más `pagar-1280` y `pagar-texto130`. Idénticas byte a byte: login, Inicio (incl. `inicio-1280` e `inicio-texto130`), Cofre, Racha, Espejo, Puntos, Asistente y Más |
| `git status --short` (final) | Solo `M DESIGN.md`, `M README.md`, los 19 archivos de la ronda 1, `M …/ajustes_screen.dart`, `M …/recorrido_test.dart` y los no rastreados del ciclo (`docs/auditorías/2026-11-27-ui-*`, `dart_test.yaml`, `test/capturas/` y las tres suites nuevas) |
| `cd backend && ./mvnw test`, simuladores, `python scripts/prueba_e2e.py` | **NO EJECUTADO**: fuera de alcance (UI-01; no se tocaron el núcleo, los simuladores ni los contratos) |
| `flutter run --dart-define=FAKE_API=true` | **NO EJECUTADO**: entorno no interactivo y sin emulador. Sustituto: el arnés recorre la app real con la API falsa (capturas) |

### 9.5 · Capturas de la ronda 2 (`docs/auditorías/2026-11-27-ui-evidencias/despues-r2/`)

- `pago-paso2-claro.png` / `pago-paso2-oscuro.png`: paso 2 antes de cotizar, con la rúbrica «Montos en Bs; equivalencia en USD a
  tasa BCV 27 nov», los chips «Mínimo Bs 13.120,00 (≈ $26,31)» / «Total …» y el campo con «≈ $2,01 a tasa BCV 27 nov» en vivo.
- `resultado-texto130.png`: pago aplicado del 13/11 a 1,3×. La píldora se corta («Tasa …», D-34 diferido a R4) y la rúbrica
  envuelve en tres líneas con «a tasa BCV 27 nov (tasa de hoy, no la del pago)» completo.
- `pagar-texto130.png`: la rúbrica de la vista bajo la píldora cortada, con la fecha completa, antes del límite «≈ $0,00 de ≈ $1.002,54».
- `06-meta-detalle-*`: «de $300,00 (≈ Bs 149.619,63) - 37,46 %» y «$50,00 (≈ Bs 24.936,61) sellados hasta 15 mar 2027». La
  insignia sigue en «$50,00 - 15 mar».
- `10-pago-paso4-*`: cifras del resumen alineadas a la derecha (C-09). `12-resultado-rechazado-*`: «(habría sido Bs 30,00 ≈ $0,06)».

### 9.6 · Riesgos y observaciones de la ronda 2

1. **Desborde preexistente fuera de la lista E (INFO, no corregido):** con la fuente Ahem de las pruebas, una meta **pausada y
   sellada** en «Mis metas» desborda 49 px el `Row` de cabecera de `MetaCard` (`cofre_widgets.dart:160`: la insignia o «$X sellado»
   más la etiqueta «pausada», ambas sin flexión). Lo destapó una prueba de E-7 que pausaba «Viaje en marzo»; la rehíce con «Fondo
   de emergencia» (sin sello). No verifiqué si ocurre con Archivo ni en la línea base (`b36bd99`). La estructura del `Row` es
   anterior a este ciclo, y la ronda 1 solo sumó 4 px de relleno a `EtiquetaLibro`. Propuesta: anotarlo para R4 (texto grande).
2. **«27 nov» puede partirse entre líneas** en la rúbrica del paso 2 a 1,0× («…a tasa BCV 27 / nov»). La fecha sigue completa y
   legible. Evitarlo pediría un espacio duro en `Fechas.libreta`/`Equivalencia.rotulo`, cuyos textos fijan varias pruebas; no se tocó.
3. **El `Stepper` mantiene en el árbol el contenido de los pasos no activos** (`AnimatedCrossFade`): la rúbrica del paso 1 sigue
   montada (oculta) en el paso 2. Por eso las pruebas del paso 2 buscan dentro del `Form`. Para la persona no cambia nada.
4. El subtítulo del paso 2 en el `Stepper` («Bs 1.002,77 (≈ $2,01)») no repite la fecha. La misma vista la muestra bajo el total
   del paso 4 («a tasa BCV 27 nov»).
5. Las capturas dependen del rasterizado de Windows: son evidencia, no puerta de CI. Sobre versionar `test/capturas/goldens/`
   (C-11) decide el usuario al hacer el commit.

### 9.7 · Cómo reproducir (ronda 2)

```bash
cd mobile/ahorra_mas_app
flutter analyze                                                       # → No issues found!
flutter test                                                          # → +118 ~1: All tests passed!
flutter test test/widget/pagos_ui_test.dart --plain-name "E-1"        # los 9 estados, la tabla y CON_DIFERENCIA → REVERSADO
flutter test test/widget/pagos_ui_test.dart --plain-name "E-6"        # avanzar el reloj demo refresca la tasa de Pagar
flutter test test/widget/cofre_ui_test.dart --plain-name "E-5"        # Cuenta con dos tasas distintas y con la tasa en error
flutter test --tags capturas --run-skipped --update-goldens test/capturas   # 37 PNG (copiadas a despues-r2/)
```

No me autoapruebo: queda para la ronda 2 de doble auditoría en paralelo (Auditor-Claude ∥ Codex), con foco en C-01 contra
`EstadoPago.java`/`ServicioConciliacion.java`, C-02 contra la tasa de origen y C-03 en cada vista con «≈ $».
