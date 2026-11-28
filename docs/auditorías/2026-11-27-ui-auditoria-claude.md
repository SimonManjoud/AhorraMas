# 2026-11-27-ui · Auditoría interna (Auditor-Claude): mejora de UI de la app Flutter, rebanadas R0–R3

> Auditoría independiente y en paralelo con Codex. **No se leyó `2026-11-27-ui-auditoria-codex.md`** antes de emitir
> este veredicto.

| Campo | Valor |
|---|---|
| Proyecto | Ahorra+ · Impulsa Tech, C.A. |
| Auditor | Auditor-Claude (subagente interno, independiente del Carpintero) |
| Fecha | 2026-11-27 |
| Paquete | `2026-11-27-ui-plan.md` · `2026-11-27-ui-decisiones.md` (UI-01…UI-04) · `2026-11-27-ui-cambios.md` |
| Rama / base | `ui-mejoras` (sin commit), base `b36bd99` (= `HEAD`) |
| Alcance | R0 (arnés de capturas), R1 [ESTRICTA], R2 [ESTRICTA] y R3 [OBLIGATORIA]. R4 diferida por UI-02, no auditada como entrega |
| **Veredicto** | **APROBADO CON OBSERVACIONES**: 0 CRÍTICO, 0 ALTO, 3 MEDIO con plan de cierre concreto (ver §7), 4 BAJO y 3 INFO. El APROBADO pleno requiere cerrar los MEDIO o que el usuario los acepte por escrito |

---

## 1 · Contexto leído (Paso 0)

- **Completos:** `CLAUDE.md`, `AGENTS.md`, `DESIGN.md`, el plan del Líder, `2026-11-27-ui-decisiones.md` y
  `2026-11-27-ui-cambios.md`.
- **Por secciones:** `README.md` (§Pruebas, líneas 95-112), `PRODUCT.md` (Platform, Users, Purpose, Positioning),
  `docs/arquitectura.md` (R-01, R-07, R-17: líneas 93, 121-122, 130-146), `docs/contrato-api.md` (`GET /tasas/hoy` :122,
  pagos :227-246: confirmé que pagos y movimientos no traen tasa ni USD).
- **Código (diff real completo, 19 archivos):** `core/theme/app_theme.dart`, `core/widgets/{comunes,dinero_widgets}.dart`,
  `features/pagos/presentation/{pagar_screen,pago_tdc_flow_screen,resultado_pago}.dart`,
  `features/cofre/presentation/{cofre_screen,crear_meta_screen,espejo_screen,meta_detalle_screen,racha_screen}.dart`,
  `features/cofre/presentation/widgets/{boton_apartar,cofre_widgets}.dart`,
  `features/consolidacion/presentation/{consentimientos_screen,cuenta_screen}.dart`, `features/puntos/...puntos_screen.dart`,
  `features/asistente/...asistente_screen.dart`, `features/notificaciones/...`, `features/perfil/...mas_screen.dart`.
- **Vecinos (solo lectura):** `core/money/dinero.dart` (`usdABs`, `bsAUsd`, `enMoneda`), `core/util/fechas.dart`,
  `core/widgets/libreta.dart` (`PildoraTasa` :371-413), `features/pagos/domain/pagos_models.dart` (`EstadoPago`,
  `exitoso`/`fallido`/`enProceso`), `test/widget/{recorrido_test,helpers}.dart`, las 3 pruebas nuevas, `dart_test.yaml`,
  `test/capturas/*`. **Núcleo (solo lectura):** `backend/.../pagos/dominio/PagoTdc.java:67-69` (`comisionCobrada()`),
  `ServicioConciliacion.java:30,115` y `ServicioPagos.java:172` (semántica de `CON_DIFERENCIA`).
- **No abierto:** `backend/data/` (prohibido), `Documentos/` (no aplica a un cambio solo de UI), el informe de Codex
  (independencia).

---

## 2 · Alcance verificado del diff

- `git diff --stat`: 19 archivos de `mobile/ahorra_mas_app/lib/`, `+1182 −406`. `git status`: nuevos solo en
  `mobile/ahorra_mas_app/` (`dart_test.yaml`, `test/capturas/`, 3 pruebas) y `docs/auditorías/`. **Nada fuera del
  alcance de UI-01.**
- `git diff b36bd99 --stat -- test/ pubspec.yaml pubspec.lock lib/fake lib/features/pagos/domain lib/core/money` →
  **vacío**: ninguna prueba existente, dependencia, `FakeApi`, `ServicioPagoTdc`/`intento_pago` ni `Dinero` cambió.
- Todos los archivos tocados están en la lista §4 del plan para R1–R3. `home_screen.dart` y `login_screen.dart` no se tocaron.

---

## 3 · Evidencia ejecutada (resultados reales)

Snapshot propio (sin `build/` ni `.dart_tool/`) en
`C:\Users\sebas\AppData\Local\Temp\claude\65e6b03abaaf1487\5fb98da3-281d-4361-9afe-a9c17d62f9da\scratchpad\audit-ui-claude\`;
línea base extraída con `git archive b36bd99` en `…\scratchpad\audit-ui-base\`. Flutter
`/c/Users/sebas/develop/flutter/bin/flutter` (3.47.9). Nada se ejecutó dentro de `C:\dev\Fintech`.

| # | Comando | Resultado real |
|---|---|---|
| 1 | `flutter pub get --offline` (snapshot) | `Got dependencies!` |
| 2 | `flutter analyze` (snapshot) | `No issues found! (ran in 2.7s)` |
| 3 | `flutter test` (snapshot) | `00:12 +91 ~1: All tests passed!` (91 = 67 + 24 nuevas; `~1` = capturas omitidas por etiqueta) |
| 4 | `flutter test` (línea base `b36bd99`) | `00:08 +67: All tests passed!` → confirma la cifra de partida |
| 5 | `flutter test --tags capturas --run-skipped --update-goldens test/capturas` (snapshot) | `00:05 +6: All tests passed!`; 34 PNG. **34/34 idénticas byte a byte** (`cmp`) a `…-evidencias/despues/` |
| 6 | Mismo arnés sobre la línea base `b36bd99` | `+6: All tests passed!`; **34/34 idénticas byte a byte** a `…-evidencias/antes/` |
| 7 | Medición en copia experimental de `recorrido_test` "pago TDC completo" (`getCenter`) | `Continuar` y = **667** (sin ayuda en vivo) / **703** (con ayuda en vivo); `btn-pagar` y = **715**; `NavigationBar` top y = **728** |
| 8 | Experimento: `CampoMonto` del flujo con `tasaBsX10000`/`fechaTasa` (2 líneas) + pruebas originales sin tocar | Ayuda visible (`≈ $2,01 a tasa BCV 27 nov`); `00:05 +91 ~1: All tests passed!` |
| 9 | Experimento: además `ensureVisible` antes de `Continuar` y `btn-pagar` en `recorrido_test` | `recorrido_test` `+3: All tests passed!`; suite `+91 ~1` |
| 10 | Contraste WCAG 2.x calculado aparte (Python, linealización sRGB) | Ver §5.5: todos ≥ 4,5:1; Platinum antes `#8E9AAF` = 2,76:1 |
| — | `cd backend && ./mvnw test`, `mocks/simuladores && ./mvnw test`, `python scripts/prueba_e2e.py` | **NO EJECUTADO**: fuera de alcance (UI-01: no se tocó núcleo ni simuladores; la E2E no usa la app) y la mesa prohíbe usar 8080/8090 y tocar `backend/data` |
| — | `flutter run --dart-define=FAKE_API=true` (demo manual) | **NO EJECUTADO**: sin emulador y entorno no interactivo. Sustituto: arnés de capturas (filas 5-6) y lectura visual de las PNG |

Los experimentos 7-9 se hicieron en una copia descartable del snapshot (`…\scratchpad\exp\app\`); no se editó el repo.

---

## 4 · Tabla de hallazgos

| ID | Sev. | Archivo:línea | Regla | Resumen |
|---|---|---|---|---|
| H-01 | MEDIO | `features/pagos/presentation/resultado_pago.dart:127-136`, `:201` | UI-03, R-07, Dos Monedas | El resultado no rotula que el USD es equivalencia a la tasa **de hoy**; en un pago histórico, "Total debitado Bs X / ≈ $Y" con la píldora de hoy puede leerse como el USD cobrado |
| H-02 | MEDIO | `test/widget/recorrido_test.dart:138`, `:149`; `pago_tdc_flow_screen.dart:278-285` | AGENTS §2.G (pruebas que prueban la regla), D-03 | Prueba frágil por posición (13 px de margen) que condicionó la UI; la retirada de la equivalencia en vivo **no era necesaria** con el código actual |
| H-03 | MEDIO | `DESIGN.md` (Overview :135, Elevation :210, Colors, Components), `README.md:103`, `:108` | AGENTS §2.H, CLAUDE §0.7, plan §4 y criterio 13 | Docs existentes sin sincronizar (67 pruebas; sin la nota de equivalencia referencial, tokens Gold/Platinum, esqueleto/vacío; DESIGN contradice UI-04) |
| H-04 | BAJO | `resultado_pago.dart:201` | R-14/R-17 (redacción), AGENTS §2.F | `CON_DIFERENCIA` (ya capturado) y `DESCONOCIDO` pasan de "Total debitado" a "Total a debitar" |
| H-05 | BAJO | `core/widgets/libreta.dart:412-413` usado por `dinero_widgets.dart:146-149` en Pagar, Resultado y Cuenta | Dos Monedas (fecha de la tasa), D-34 | A 1,3× la píldora corta la fecha ("Tasa BCV 2…", `pagar-texto130.png`). Diferido por UI-02, pero R1 la llevó a 3 vistas nuevas |
| H-06 | BAJO | `pagar_screen.dart:148-149`; `resultado_pago.dart:190` | Dos Monedas (nit) | "≈ $0,00 de $1.002,54": el tope no lleva "≈"; "(habría sido Bs 30,00)" solo en Bs |
| H-07 | BAJO | `pago_tdc_flow_screen.dart:518` (`_Linea` con `Flexible`) | DESIGN (cifras alineadas) | En el paso 4 la cifra empieza a mitad de la lámina y el rótulo "a tasa BCV 27 nov" queda a ras derecho: columna desalineada (visible en `10-pago-paso4-*`) |
| H-08 | INFO | `core/widgets/comunes.dart:60-64` | Accesibilidad | Cada `LaminaEsqueleto` es `liveRegion`: en Inicio, varias anuncian "Cargando…" a la vez |
| H-09 | INFO | `test/capturas/goldens/` (4,5 MB) + `docs/auditorías/2026-11-27-ui-evidencias/` (9,0 MB) | Disciplina de repo | 34 PNG duplicados entre `test/` y `docs/`; decidir antes del commit si los goldens se versionan |
| H-10 | INFO | `puntos_screen.dart` (canje "-260" en `peligro`) | DESIGN Colors | Preexistente y fuera de alcance: el canje de puntos se pinta en rojo, como las salidas antes de D-14 |

---

## 5 · Verificación por punto del encargo

### 5.1 Dinero en UI (R-01, R-07, Dos Monedas, UI-03)
- **Aritmética entera verificada.** `Equivalencia.usdDeBs/bsDeUsd` (`dinero_widgets.dart:47-60`) usan solo
  `Dinero.bsAUsd`/`usdABs` (`dinero.dart:61-66`, `dividirRedondeando` HALF_UP sobre `int`). Busqué en las líneas `+` del diff
  `double|toDouble|/ n|round(`: los únicos `double` son de geometría (alto/ancho del esqueleto, `tamano` de fuente) y la
  fracción de la racha, que ya existía. **Ningún monto pasa por `double`.**
- **Sin tasa no se inventa USD.** `null` o `≤ 0` ⇒ `null` (`:51`, `:58`); `RotuloTasa` muestra "Equivalencia en USD no
  disponible" (`:133-146`). Probado: `pagos_ui_test.dart:137-158` (`find.textContaining('$')` → nada) y
  `cofre_ui_test.dart:118-125`.
- **HALF_UP real:** `pagos_ui_test.dart:127-135` (1 cts Bs a 2 Bs/USD ⇒ `$0,01`; 100077 a 4987321 ⇒ 201 cts ⇒ `$2,01`).
  Lo comprobé a mano: 100077 × 10⁴ / 4 987 321 = 200,66 ⇒ 201.
- **Rotulado como equivalencia del día:** Pagar (rúbrica "Montos en Bs; equivalencia en USD a tasa BCV dd mmm",
  `pagar_screen.dart:77-81`), flujo (rótulo bajo el total, `:297`, `:366`; motivo del step-up con "a tasa BCV dd mmm",
  `:126`), Cuenta ("Equivalencias a tasa BCV dd mmm", `cuenta_screen.dart:108-112`). **Falta en Resultado** → H-01.
- **Formato es-VE** en todas las capturas (`Bs 1.002,77`, `$2,01`, `≈ Bs 97.950,98`). Bs sigue siendo la cifra principal
  del débito; el USD siempre lleva "≈".
- **Monto enviado intacto:** `_solicitud.montoCts = _cotizacion!.montoCts` (`pago_tdc_flow_screen.dart:111-116`); la tasa
  solo se usa para pintar.

### 5.2 R-17: lo debitado según el estado
- Contrastado con el núcleo: `PagoTdc.comisionCobrada()` devuelve 0 si `RECHAZADO` o `REVERSADO` (`PagoTdc.java:67-69`).
  La app replica esa regla con `EstadoPago.fallido` (`pagos_models.dart:99`, mismos dos estados):
  `resultado_pago.dart:179-197` ⇒ "Comisión: No se cobró (habría sido Bs X)" y "Total debitado: Bs 0,00 / ≈ $0,00".
  `CAPTURADO`/`CONCILIADO` ⇒ "Total debitado = monto + comisión" (`:199-201`).
- Captura `12-resultado-rechazado` antes: "Total debitado Bs 1.030,51" bajo "No se debitó dinero" (contradicción);
  **después: "Bs 0,00" y "No se cobró"**. Corregido el D-01 (ALTO del plan).
- Pruebas: `pagos_ui_test.dart:76-111` para `RECHAZADO`, `REVERSADO`, `CAPTURADO` y `EN_VERIFICACION`. Son pruebas de la
  regla: `Bs 1.030,51` y `Bs 30,00` → `findsNothing`.
- Matiz de redacción en `CON_DIFERENCIA` → H-04 (no cambia cifras).

### 5.3 Pagos y step-up (R-14…R-16)
- `ServicioPagoTdc`, `intento_pago.dart` y `pagos_repository.dart` sin cambios (diff vacío). En `_pagar`
  (`pago_tdc_flow_screen.dart:118-159`) el orden sigue igual: `prepararIntento`, step-up `pin_otp` si hace falta, luego
  `_servicio.pagar`. Ante `esReintentable`, mismo intento. Solo cambió el texto del `motivo` (`:126`).
- La reutilización de la `Idempotency-Key` está probada de punta a punta con un repositorio que falla por red:
  `pagos_ui_test.dart:161-252` ⇒ `claves[1] == claves[0]` y termina en "Pago en proceso". `test/data/idempotencia_test.dart`
  sigue verde y sin cambios.
- El error reintentable ya no es rojo: fondo `hojaHonda`, reloj en `enProceso`, texto en tinta, `liveRegion`
  (`:372-397`), y el texto "Puedes reintentar con seguridad…" se mantiene. Cumple AGENTS §2.F ("en proceso, nunca fallido").
- PIN/OTP: `step_up.dart` y `teclado_pin.dart` sin cambios. Las claves `btn-pagar`, `stepup-*` y `pin-*` siguen intactas.

### 5.4 Un Sello, Fondo Liso, sin rojo, avisos
- **Un Sello:** en Cofre hay una sola `SelloRectangular` aunque haya dos metas selladas (`cofre_ui_test.dart:129-155`,
  que sella la segunda por la API falsa). También en Detalle (`:55`). Confirmado en `05-cofre-*` y `06-meta-detalle-*`.
- **Sello sin rojo:** `TonoConfirmacion.compromiso` ⇒ botón en `tapa`/`sobreTapa` (`comunes.dart:363-369`), usado en
  "Romper sello" (`meta_detalle_screen.dart:138`). Probado en `cofre_ui_test.dart:47-66` (fondo = `tapa`, distinto de
  `peligro`). Cancelar meta y revocar siguen con `peligroso: true` (son destructivos, correcto).
- **Colchón:** `MarcaDia` y su leyenda no cambiaron (contorno punteado; `07-racha-*`). Retiros y salidas en `tintaGris`
  (`meta_detalle_screen.dart:510`, `cuenta_screen.dart:128`).
- **Fondo Liso:** las láminas y el esqueleto son planos (`hojaHonda` sobre `superficie`, sin animación;
  `estados_ui_test.dart:77` prueba que se asienta en menos de 3 cuadros). No hay brillo, neón ni confeti.
- **Avisos intactos:** `AvisoSimulacion` en Espejo (`espejo_screen.dart:154`), en el bloque del Cofre
  (`cofre_screen.dart:232`, visible en `05-cofre-*`) y en el asistente (`asistente_screen.dart:106`, `:276`, visible en
  `14-asistente-claro`). El texto base "Simulación informativa, no asesoría." no cambió (`comunes.dart:213`).

### 5.5 Accesibilidad entregada en R3
- **Contraste recalculado aparte** (WCAG 2.x): Gold claro `#8A6100`/lámina **5,38:1**; Platinum claro `#56627A` **5,96:1**
  (antes `#8E9AAF` **2,76:1**); Gold oscuro **8,82:1**; Platinum oscuro **9,15:1**; tinta gris sobre hoja honda 6,54:1
  (claro) y 7,03:1 (oscuro); texto del aviso reintentable 13,37:1 / 11,85:1; "≈ $" del botón (sobreTapa al 80 % sobre la
  tapa) 7,70:1 / 6,09:1; `EtiquetaLibro` 7,01:1 / 6,83:1. Coincide con `cambios.md` §2 y con `estados_ui_test.dart:112-128`
  (fórmula correcta: linealización sRGB y +0,05).
- **liveRegion:** `VistaError` (`comunes.dart:101`), `LaminaEsqueleto` (`:62`, ver H-08), aviso reintentable
  (`pago_tdc_flow_screen.dart:376`) y error de fecha en Crear meta (`crear_meta_screen.dart:166`).
- **Datos sensibles:** ninguna etiqueta semántica nueva contiene PIN, OTP ni números de cuenta completos. El esqueleto
  usa `excludeSemantics` con "Cargando…". La captura del PIN muestra puntos, no dígitos. El teclado de PIN no cambió
  (D-30 queda en R4).

### 5.6 Calidad Flutter
- **Feature-first:** la presentación solo usa providers y modelos de dominio (`Tasa` de `consolidacion/domain`), igual
  que antes (el flujo de pago ya importaba `consolidacion_providers`). `core/widgets/dinero_widgets.dart` depende solo
  de `core`. Sin dependencias nuevas (`pubspec` sin diff). `FakeApi` sin cambios.
- **Pruebas:** las 24 nuevas prueban reglas (R-17, HALF_UP, nada de USD inventado, la misma clave al reintentar, sello no
  rojo, Un Sello con dos metas selladas, contraste, `liveRegion`) y no la implementación. **Ninguna prueba existente se
  debilitó:** las rastreadas tienen diff vacío respecto de `b36bd99`.
- `dart_test.yaml` salta la etiqueta `capturas` por defecto. Es correcto: el rasterizado depende de la plataforma y las
  capturas no deben ser una puerta de CI.
- Evidencia visual **reproducible**: regeneré antes y después con el mismo arnés y salieron idénticas byte a byte
  (§3, filas 5-6).

### 5.7 Riesgo de `recorrido_test` → H-02
### 5.8 DESIGN.md / README.md → H-03

### 5.9 Juicio visual (capturas leídas: 05, 06, 07, 08, 09, 10 claro y oscuro, 11, 12 antes y después, 13, 14, `pagar-texto130`)
- **Mejora clara:** el resultado rechazado ya no se contradice; Pagar tiene la tasa con fecha y el par USD; Espejo,
  Racha y Detalle pasan de filas sueltas con filete doble (v1) a láminas de 24 px coherentes con Inicio y Cofre; la
  distribución del asistente usa la paleta categórica (azul, naranja, aguamarina, ámbar) en vez de dos grises iguales.
- **Sin regresiones de desborde** a 360×800, 1280×800 ni 1,3× (el arnés no reportó excepciones de layout).
- **Defectos menores:** H-05 (fecha cortada a 1,3×), H-07 (columna del paso 4 desalineada) y el "Fecha límite
  06/12/2026 - 9 días" que se parte en dos líneas a 1,3× (preexistente). Ningún monto aparece sin su par en las vistas
  tocadas, salvo los nits de H-06.

---

## 6 · Detalle de hallazgos

### H-01 · MEDIO · El USD del resultado no se rotula como equivalencia del día
- **Dónde:** `resultado_pago.dart:127-136` (solo `RotuloTasa`), `:165-171` (`_monto` sin rótulo) y `:201`.
- **Regla:** UI-03 ("tasa BCV del día rotulada con su fecha"), R-07 (la tasa es de la operación) y plan §6-R1 ("el texto lo
  rotula") y §7 ("toda equivalencia dice 'a tasa BCV de hoy · dd mmm'; nunca se presenta como la tasa del pago").
- **Evidencia:** Pagar, el flujo y Cuenta llevan un rótulo explícito. El resultado solo lleva la píldora
  "1 US$ = Bs 498,73 - Tasa BCV 27 nov" y, abajo, "Total debitado Bs X ≈ $Y" junto a la fecha **del pago**.
- **Escenario:** Pagar → Historial → abrir un pago del 13/11 que fue `CAPTURADO`. Se lee "Total debitado Bs 1.030,51
  ≈ $2,07" con la píldora del 27 nov. Es fácil entender que se cobraron $2,07, cuando ese USD sale de la tasa de hoy y no
  de la del día del pago. En la demo no se nota porque todos los pagos son del mismo día.
- **Recomendación:** debajo de la píldora, una `Rubrica` como la de Pagar: "Montos en Bs; equivalencia en USD a tasa BCV
  27 nov (de hoy, no la del pago)". O usar `Equivalencia.rotulo` en la fila del total. Es una línea.
- **Test sugerido:** en `pagos_ui_test`, `ResultadoPagoView` con `fechaHoraCreacion` = 13/11 y tasa del 27/11 ⇒
  `find.textContaining('equivalencia en USD a tasa BCV 27 nov')` encuentra un widget.

### H-02 · MEDIO · `recorrido_test` frágil por posición, y la UI se recortó por él
- **Dónde:** `test/widget/recorrido_test.dart:138` (`tap(find.text('Continuar'))`) y `:149` (`tap(btn-pagar)`), sin
  `ensureVisible`. `pago_tdc_flow_screen.dart:278-285` (`CampoMonto` del flujo sin `tasaBsX10000`).
- **Regla:** AGENTS §2.G (las pruebas prueban la regla, no la geometría) y plan D-03 (equivalencia del monto en el
  momento de decidir).
- **Evidencia medida (§3, fila 7):** a 360×800, `btn-pagar` y = 715 y la barra empieza en 728 (**13 px**); `Continuar`
  y = 667 sin la ayuda en vivo y 703 con ella (25 px). El tap de `WidgetTester` no se desplaza: si el centro cae bajo la
  barra, el toque se pierde y la prueba falla por un motivo de layout, no de negocio.
- **Contra lo declarado:** `cambios.md` §6.1 y §6.3 dicen que la ayuda en vivo del campo de monto "se retiró por el
  punto 1". Con el código entregado **no hace falta retirarla**: devolver `tasaBsX10000: _tasa?.valorBsX10000,
  fechaTasa: _tasa?.fecha` al `CampoMonto` (2 líneas) deja **91/91 verdes con las pruebas originales** (fila 8; la ayuda
  "≈ $2,01 a tasa BCV 27 nov" aparece). Puede que hiciera falta en una versión intermedia, pero ya no.
- **Impacto probable:** R4 (pendiente) sube los mínimos táctiles a 48 dp y escala el texto, y casi seguro baja
  `btn-pagar` de 728.
- **Recomendación:** (1) en `recorrido_test.dart`, `await tester.ensureVisible(...)` + `pumpAndSettle()` antes de
  `Continuar` (:138) y de `btn-pagar` (:149), como ya hacen `pagos_ui_test.dart:208` y `:219`. No debilita nada: mismos
  pasos y mismas aserciones, justificado línea a línea en el `cambios.md` de la corrección. (2) Restaurar la
  equivalencia en vivo del monto (D-03 completo). Verificado en la fila 9: `recorrido_test` 3/3 y suite 91/91.
- **Test sugerido:** en `pagos_ui_test`, tras `enterText('1.000,77')`, `find.text('≈ $2,01 a tasa BCV 27 nov')` encuentra un widget.

### H-03 · MEDIO · DESIGN.md y README.md sin sincronizar
- **Dónde:** `README.md:103` y `:108` siguen diciendo "67 pruebas de la app"; la cifra real es 91 (+1 omitida).
  `DESIGN.md:135` ("el único degradado permitido es el de la tarjeta") y `:210` (sombras solo en la barra y la tarjeta)
  contradicen UI-04 (la sombra de la tapa y el degradado del ingreso se mantienen). Falta registrar la equivalencia
  referencial, los tokens Gold/Platinum, el esqueleto y el estado vacío.
- **Regla:** CLAUDE §0.7 y §6 ("criterio de terminado: docs existentes sincronizados"), AGENTS §2.H y plan §4 y
  criterio 13. La mesa limitó al Carpintero a `mobile/` y `docs/auditorías/`, así que **no es una falta del Carpintero**,
  pero queda pendiente para cerrar el ciclo.
- **Evaluación del texto propuesto en `cambios.md` §7:** **correcto y conviene aplicarlo**. Los puntos (a)-(d) coinciden
  con el código: `Equivalencia.noDisponible`, los hex de `app_theme.dart:174-175` y `:200-201`, `LaminaEsqueleto` y
  `EstadoVacio`. Agregaría: (e) en *Sello de compromiso* o *Buttons*: "Romper el sello se confirma con el botón en Vino
  Tapa, nunca en Tinta Roja; cancelar meta y revocar sí son destructivos"; (f) en *Píldora de tasa BCV*: "también encabeza
  Pagar, el resultado del pago y Cuenta (Hoja Honda)"; (g) en *Buttons*: el primario de pago lleva "≈ $" al 80 % y se
  reduce junto con el texto (FittedBox), como "Apartar"; (h) en *Colors*: las salidas de dinero van en Tinta Gris con su
  signo; (i) en el README, el comando de capturas
  `flutter test --tags capturas --run-skipped --update-goldens`. Si se aplica H-01, ajustar (a) con "de hoy, no la del pago".
- **Cierre:** que la mesa encargue la edición a quien corresponda (en su ruta, sin crear `.md` nuevos) antes del `cierre.md`.

### H-04 · BAJO · `CON_DIFERENCIA` aparece como "Total a debitar"
- `resultado_pago.dart:201`: todo lo que no es `exitoso` ni `fallido` se rotula "Total a debitar". Pero `CON_DIFERENCIA`
  viene de un pago **capturado** con diferencia en la conciliación, a la espera de reverso
  (`ServicioConciliacion.java:30,115`; el núcleo cobra su comisión: `comisionCobrada()` solo es 0 en
  RECHAZADO/REVERSADO). Antes decía "Total debitado". Lo mismo pasa con `DESCONOCIDO`.
- **Recomendación:** `CON_DIFERENCIA` ⇒ "Total debitado (en revisión)" o un rótulo neutro "Total de la operación";
  "Total a debitar" solo para `PENDIENTE`/`AUTORIZADO`/`EN_VERIFICACION`.
- **Test:** `ResultadoPagoView` con `conDiferencia` ⇒ ni "Total a debitar" ni el icono `cancel`.

### H-05 · BAJO · La píldora de tasa corta la fecha con texto grande
- `libreta.dart:412-413` (`maxLines: 1` y elipsis). En `pagar-texto130.png` se lee "Tasa BCV 2…". R1 llevó la píldora a
  Pagar, al resultado y a Cuenta, donde es la única referencia de fecha de la tasa en la vista.
- Es D-34, que el usuario difirió a R4 (UI-02). Se registra como riesgo aceptado. **Recomendación:** que D-34 sea lo
  primero de R4, o que `RotuloTasa` pase a dos líneas cuando `textScaler > 1,15` sin tocar `libreta.dart`.

### H-06 · BAJO · Nits de Dos Monedas
- `pagar_screen.dart:148-149`: "≈ $0,00 de $1.002,54". El tope también es una equivalencia, así que debería decir
  "≈ $0,00 de ≈ $1.002,54" o "(≈ $… de $…)".
- `resultado_pago.dart:190`: "(habría sido Bs 30,00)" va solo en Bs. Es contrafactual y aceptable, pero puede llevar su
  "≈ $".

### H-07 · BAJO · Columna de cifras desalineada en el paso 4
- `pago_tdc_flow_screen.dart:518`: `Flexible` (ajuste suelto) junto a un `Expanded` reparte la mitad del ancho para cada
  uno, así que el monto empieza a mitad de la lámina mientras `_RotuloEquivalencia` queda a ras derecho (`10-pago-paso4-*`:
  "Bs 1.002,77" termina en x≈585 y "a tasa BCV 27 nov" en x≈647). `resultado_pago.dart` ya lo resolvió con
  `Expanded` + `Align(centerRight)`. Conviene aplicar lo mismo en `_Linea` (y en `_Dato` de Pagar, que ya venía así).

### H-08 · INFO · Varios "Cargando…" simultáneos
- `comunes.dart:60-64`: como `LaminaEsqueleto` es el valor por defecto de `VistaAsync`, en Inicio pueden anunciarse
  varias regiones vivas a la vez. Sugerencia: `liveRegion` solo en la primera, o quitarlo y dejar la etiqueta.

### H-09 · INFO · PNG duplicadas
- 34 goldens en `test/capturas/goldens/` (4,5 MB) y 68 en `docs/auditorías/…-evidencias/` (9,0 MB), donde las de
  "después" son las mismas que los goldens. Antes del commit, decidir si los goldens se versionan o se ignoran
  (las evidencias de `docs/` bastan).

### H-10 · INFO · Preexistente, fuera de alcance
- El canje de puntos se pinta en `peligro` (rojo) en Puntos (`13-puntos-claro`). No es un sello ni un colchón, pero choca
  con el criterio de D-14 ("un gasto no es un error"). Anotarlo para la cola.

---

## 7 · Lo que está bien (breve)

- D-01 (ALTO del plan) corregido y alineado con el núcleo: R-17 visible y probado.
- Cero cambios en dominio, datos, `FakeApi`, pruebas existentes y dependencias; el pago y el step-up quedan intactos
  y la idempotencia se probó de punta a punta.
- La aritmética de equivalencias es entera y centralizada (`Equivalencia`); nunca se inventa un USD.
- Sello sin rojo, Un Sello probado con dos metas selladas, avisos de simulación intactos, contraste corregido y
  verificado de forma independiente.
- Las láminas de 24 px dan coherencia visual a los engranajes del Cofre. La evidencia es reproducible byte a byte.

## 8 · Condiciones para APROBADO pleno

1. **H-01:** rotular la equivalencia del resultado como "de hoy, no la del pago" y agregar la prueba sugerida.
2. **H-02:** `ensureVisible` en `recorrido_test.dart:138` y `:149` (justificado en el `cambios.md` de la corrección) y
   restaurar la equivalencia en vivo del monto del flujo, con su prueba.
3. **H-03:** actualizar `DESIGN.md` y `README.md` en su ruta con la propuesta de `cambios.md` §7 y los agregados (e)-(i).
4. Opcionales recomendados antes de la demo: H-04 y H-07, que son de bajo costo. H-05 queda para R4 (UI-02).

Si el usuario acepta por escrito H-01, H-02 o H-03 como están, el veredicto se mantiene **APROBADO CON OBSERVACIONES**
y la aceptación queda registrada en el `cierre.md`.

---

## Ronda 2 (Fase E) · Auditoría del diff de corrección E-1…E-9

| Campo | Valor |
|---|---|
| Fecha | 2026-11-27 |
| Auditor | Auditor-Claude (independiente del Carpintero) |
| Diff auditado | `git diff b36bd99` completo (23 archivos rastreados, +1.291/−413) más los no rastreados (`dart_test.yaml`, `test/capturas/`, `test/widget/{cofre,estados,pagos}_ui_test.dart`), con foco en lo tocado en la ronda 2 (`cambios.md` §9.3) |
| Independencia | **No leí ninguna sección de ronda 2 de Codex.** `2026-11-27-ui-auditoria-codex.md` solo contiene la ronda 1 (ya consolidada), según `grep -n "^#"` |
| **Veredicto ronda 2** | **APROBADO CON OBSERVACIONES (condicionado).** 0 CRÍTICO, 0 ALTO, **1 MEDIO** (H-R2-01, residuo de C-03 en el paso 3 del flujo; se arregla con una línea), 1 BAJO y 4 INFO. No habilita el `APROBADO` doble hasta que H-R2-01 se corrija o el usuario lo acepte por escrito |

### R2.1 · Contexto leído (Paso 0)

- `CLAUDE.md`, `AGENTS.md` (§2 checklist, §3 formato), `README.md` (diff completo), `DESIGN.md` (diff completo), `PRODUCT.md`
  y `docs/contrato-api.md` (leídos en la ronda 1; en esta ronda solo los contrasté con las afirmaciones de E-8).
- Paquete: `2026-11-27-ui-plan.md`, `-decisiones.md`, `-cambios.md` (completo, incluida la §9 Ronda 2), mi informe de la ronda 1,
  `-auditoria-codex.md` (ronda 1) y `-cierre.md` (§2–§8, lista E-1…E-9 y sus criterios).
- Código abierto: `resultado_pago.dart` (completo), `pago_tdc_flow_screen.dart` (completo), `pagar_screen.dart` (`:1-200`),
  `cuenta_screen.dart` (completo), `meta_detalle_screen.dart:270-400`, `ajustes_screen.dart` (diff y `:85-125`),
  `dinero_widgets.dart:1-140` (`Equivalencia`, `MontoBsConUsd`, `RotuloTasa`), `pagos_models.dart:80-104` (`EstadoPago`, 9 valores),
  `cofre_widgets.dart:150-175` (`MetaCard`), `grafico_posicion.dart:479-497`, `home_screen.dart:163`, el arnés
  `test/capturas/{capturas_test,arnes_capturas}.dart` y las pruebas `pagos_ui_test.dart` (`:79-118`, `:160-262`, `:264-531`),
  `cofre_ui_test.dart:221-354` y el diff de `recorrido_test.dart`.
- Núcleo (solo lectura): `backend/.../pagos/dominio/EstadoPago.java` (completo, transiciones `:19-27`) y `PagoTdc.java:50-80`
  (`comisionCobrada()` `:66-69`).
- No abierto: `backend/data/` (prohibido), `Documentos/` y `C:\dev\Fintech-s3fix`.

### R2.2 · Evidencia ejecutada (resultados reales)

Snapshot propio y nuevo en `C:\Users\sebas\AppData\Local\Temp\claude\65e6b03abaaf1487\5fb98da3-281d-4361-9afe-a9c17d62f9da\scratchpad\audit-ui-claude-r2\app`:
copia de `mobile/ahorra_mas_app` sin `build/` ni `.dart_tool/` (`diff -rq lib` contra el repo: idéntico). La línea base
`b36bd99` está en `…\audit-ui-claude-r2\base` (`git archive`). Flutter 3.47.9, Windows 11.

| # | Comando (en el snapshot) | Resultado real |
|---|---|---|
| 1 | `flutter pub get` | `Got dependencies!` (sin dependencias nuevas: `git diff b36bd99 --stat -- pubspec.yaml pubspec.lock` vacío) |
| 2 | `flutter analyze` | `No issues found! (ran in 3.1s)` |
| 3 | `flutter test` | `00:13 +118 ~1: All tests passed!`. Coincide con `cambios.md` §9.4: 118 pruebas, y el `~1` es el archivo de capturas que omite la etiqueta |
| 4 | `flutter test --tags capturas --run-skipped --update-goldens test/capturas` | `00:05 +7: All tests passed!`, sin ningún «AVISO capturas». 37 PNG |
| 5 | `cmp` de las 37 PNG regeneradas contra `docs/auditorías/2026-11-27-ui-evidencias/despues-r2/` | **37/37 idénticas byte a byte.** La evidencia del Carpintero es reproducible |
| 6 | Sonda propia del auditor (`test/capturas/sonda_auditor_test.dart`, **solo en el snapshot**): flujo de los pasos 1 a 3 a 1,0× y a 1,3×, menú de cuentas, paso 2 cotizado, Cuenta a 1,0× y a 1,3×, historial de Pagar | `+6: All tests passed!`. Las capturas `sonda-*.png` quedan en el snapshot (`test/capturas/goldens/`) y las revisé todas. Ver H-R2-01 |
| 7 | Sonda `test/widget/sonda_metacard_test.dart` (fuente Ahem; meta «Viaje en marzo» **pausada y sellada**; pantalla Cofre), corrida en la **base `b36bd99`** y en el **estado actual** | Base: `overflowed by 45 pixels` (1080 px físicos) y `5.0 pixels` (1200). Actual: `49 pixels` y `9.0 pixels`. Ver H-R2-03 |
| 8 | Misma sonda con fuentes reales (`sonda_metacard_real_test.dart`, con el arnés de capturas), a 1,0× y a 1,3× | Sin excepción en ninguna de las dos escalas. A 1,3× el nombre de la meta se parte palabra por palabra (`sonda-metacard-130.png`) |
| 9 | `git diff b36bd99 --stat -- lib/fake lib/features/*/domain lib/features/*/data lib/core/money lib/core/widgets/libreta.dart lib/app pubspec.*` | Vacío: no cambiaron `FakeApi`, el dominio (incluidos `ServicioPagoTdc` e `intento_pago`), los DTOs, `dinero.dart`, `libreta.dart`, `router.dart` ni las dependencias |
| 10 | `grep double` en los tres archivos tocados de pagos y cuenta | Sin coincidencias (R-01) |
| 11 | `cd backend && ./mvnw test`, simuladores, `python scripts/prueba_e2e.py` | **NO EJECUTADO**: fuera de alcance (UI-01). El diff no toca el núcleo, los simuladores ni los contratos (verificado con `git diff --stat`) |
| 12 | `flutter run --dart-define=FAKE_API=true` | **NO EJECUTADO**: el entorno no tiene emulador ni sesión interactiva. Sustituto: el arnés y las sondas, que recorren la app real con la API falsa |

Las sondas solo existen en el snapshot. En el repositorio solo modifiqué este informe.

### R2.3 · Verificación de E-1…E-9 contra el criterio de aceptación del cierre

| # | Criterio (cierre §6) | Resultado | Evidencia |
|---|---|---|---|
| **E-1 / C-01** | `CON_DIFERENCIA` nunca dice «Total a debitar»; `switch` exhaustivo; R-17 según el estado | **CUMPLE** | `resultado_pago.dart:189-195`: `switch` sin `default` sobre los 9 `EstadoPago` (`pagos_models.dart:81-89`). Lo contrasté con `EstadoPago.java:23-24`: `CON_DIFERENCIA` solo nace de `CAPTURADO`, así que el débito ya ocurrió, y solo sale a `REVERSADO` o `CONCILIADO`. También con `PagoTdc.comisionCobrada()` (`:66-69`), que cobra comisión en todos los estados salvo `RECHAZADO` y `REVERSADO`. La UI coincide: `conDiferencia` muestra «Total debitado (en revisión)» con monto + comisión, y `rechazado`/`reversado` muestran Bs 0,00 y «No se cobró». Las pruebas `pagos_ui_test.dart:264-313` (los 9 estados, la cobertura de la tabla y la transición `CON_DIFERENCIA` → `REVERSADO`) están en verde. Es solo lectura: no se tocó ningún modelo ni DTO |
| **E-2 / C-03** | Fecha completa y «no la del pago» en el Resultado, a 1,0× y a 1,3× | **CUMPLE** | `resultado_pago.dart:136-143`. En `resultado-texto130.png` la píldora se corta («Tasa …», D-34 diferido a R4), pero la rúbrica envuelve en tres líneas y muestra íntegro «a tasa BCV 27 nov (tasa de hoy, no la del pago)». Sin tasa no hay rúbrica y se ve el aviso (`pagos_ui_test.dart:347`) |
| **E-3 / C-03** | «Ninguna cifra "≈ $" del flujo aparece sin su fecha en la vista» | **CUMPLE EN LOS PASOS 1, 2 Y 4; FALLA EN EL PASO 3** → **H-R2-01** | Pasos 1 y 2: `_RubricaEquivalencias` (`:484-504`) muestra la fecha, el aviso si hay error y nada mientras carga (`sonda-paso1-texto130.png`; `sonda-menu-cuentas-claro.png`, donde la rúbrica sigue visible sobre el menú; `pago-paso2-claro.png`). La equivalencia en vivo volvió (`:285-286`, «≈ $2,01 a tasa BCV 27 nov»). `_Linea` usa `Expanded` + `Align` (`:551-565`) y las cifras quedan alineadas (`10-pago-paso4-claro.png`). El `montoCts` enviado sigue siendo `_cotizacion!.montoCts` (`:114`), sin cambios. **Paso 3:** ver H-R2-01 |
| **E-4 / C-06** | `ensureVisible` sin debilitar la prueba; equivalencia en vivo restaurada | **CUMPLE** | El diff de `recorrido_test.dart` son 6 líneas añadidas: dos `ensureVisible` + `pumpAndSettle` con su comentario. Ninguna aserción cambió ni se quitó. La ayuda en vivo volvió al paso 2 |
| **E-5 / C-02** | Cuenta calcula la equivalencia con la tasa de la píldora; sin tasa no hay «$» | **CUMPLE** | `cuenta_screen.dart:27-29` y `:102-105` ya no usan `saldoBsCts`/`saldoUsdCts`. Las cuentas VES usan `usdDeBs` y el resto `bsDeUsd`, la misma regla de los movimientos y de `TasaBcv`. Las pruebas `cofre_ui_test.dart:221-291` usan dos tasas distintas (dan «≈ $1,00» y nunca «$2,00»; «≈ Bs 2.500,00» y nunca «1.250,00») y también cubren la tasa en error. En `sonda-cuenta-130.png` la píldora se corta, pero la rúbrica de movimientos lleva «27 nov» completo en la misma vista. Comprobé el cálculo a mano: Bs 15.430,22 / 498,7321 = 30,938, que se muestra como «≈ $30,94» |
| **E-6 / C-05** | La tasa se refresca al avanzar el reloj demo, sin efectos colaterales | **CUMPLE** | `ajustes_screen.dart:106`, una sola línea (`git diff`: 1 inserción; el `import` ya existía y `analyze` sale limpio). Revisé los efectos colaterales: invalidar `tasaHoyProvider` solo afecta a las vistas que lo observan (Pagar, el flujo, el Resultado y Cuenta). En el flujo la tasa solo sirve para mostrar; `montoCts`, `Idempotency-Key` y el step-up no dependen de ella (`:111-116`, `:118-131`). La prueba `pagos_ui_test.dart:451-497`, que recorre el `indexedStack` real, está en verde, y la contraprueba está documentada en `cambios.md` §9.4 |
| **E-7 / C-08** | Ningún monto en una sola moneda cuando hay tasa | **CUMPLE** | `resultado_pago.dart:205-216` muestra «(habría sido Bs 30,00 ≈ $0,06)», y solo Bs si no hay tasa. `meta_detalle_screen.dart:293-300`, `:362` y `:377-379` muestran «≈ Bs» en el objetivo y en el texto del sello, con la tasa de la cuota rotulada «(27 nov)» en `:306-310`. La insignia se queda en USD, como la excepción que justificó el Líder. `_Limites` de `pagar_screen.dart` muestra «≈ $0,00 de ≈ $1.002,54». Revisé las capturas `06-meta-detalle-claro`, `12-resultado-rechazado-oscuro` y `pagar-texto130` |
| **E-8 / C-07** | DESIGN.md y README.md dicen la verdad; `README.md:108` intacto | **CUMPLE** | Contrasté cada afirmación con el código: sombra vino de 24 px al 22 % (`home_screen.dart:163`); degradado solo en `login_screen.dart` y en `tarjeta_visual.dart` (`grep LinearGradient`); «Romper sello» en Vino Tapa (la prueba de la ronda 1 sigue en verde); botón «Pagar Bs X ≈ $Y» al 80 % (`pago_tdc_flow_screen.dart:417-423`); `nivel-gold` y `nivel-platinum`. La línea de cifras de la Sesión 3 (antes `:107`, ahora `:108` porque se añadió la línea de capturas) **mantiene su texto**. «118 pruebas de la app» coincide con mi ejecución |
| **E-9** | Capturas con la fecha completa en el flujo y en el Resultado | **CUMPLE** | Las 37 PNG regeneradas son idénticas byte a byte (fila 5). Están `pago-paso2-*` y `resultado-texto130`. No se tocó `despues/` de la ronda 1 |

**Cambios fuera de la lista literal declarados por el Carpintero:**

- *Rúbrica bajo la píldora en Pagar* (`pagar_screen.dart:50-59`): es correcta y entra en el alcance de C-03/C-04. Evita que la
  primera pantalla a 1,3× muestre «≈ $» con la píldora cortada (`pagar-texto130.png`). No añade otro «Tasa BCV» con mayúscula,
  así que la prueba `findsOneWidget` de la píldora sigue siendo válida. Al bajar hasta el historial (`sonda-pagar-historial.png`)
  la rúbrica queda arriba, fuera de pantalla. Lo acepto porque la regla pide que sea «alcanzable en la misma vista» (H-R2-06, INFO).
- *Nota en los movimientos de Cuenta* (`cuenta_screen.dart:116-121`): «(tasa de hoy, no la de cada movimiento)» es cierta, porque el
  contrato no trae la tasa de cada movimiento. La aserción existente sigue usando `textContaining`.
- *Aserción en `pagos_ui_test.dart:89-91`*: pasó de exigir el texto exacto «(habría sido Bs 30,00)» a exigir el texto exacto con
  «≈ $0,06». **No se debilitó: ahora es más estricta.** El resto de aserciones del caso no cambia (Bs 0,00, «No se cobró», ningún
  «Total a debitar» y ningún monto + comisión).

**Invariantes confirmados:**

- R-01: solo `Dinero.bsAUsd/usdABs`, con HALF_UP entero y sin `double`.
- Formato es-VE.
- Un Sello: la insignia no cambió y la prueba con dos metas selladas sigue en verde.
- Fondo Liso.
- Sello y colchón sin rojo (`06-meta-detalle`, `sonda-metacard`).
- Avisos «Simulación informativa, no asesoría.» intactos (el Espejo aparece en `sonda-metacard-130.png`).
- `FakeApi`, `ServicioPagoTdc` e `Idempotency-Key` sin cambios (fila 9). La prueba que reintenta con la misma clave sigue en verde.

### R2.4 · Tabla de hallazgos (ronda 2)

| ID | Sev. | Archivo:línea | Regla | Resumen |
|---|---|---|---|---|
| **H-R2-01** | **MEDIO** | `features/pagos/presentation/pago_tdc_flow_screen.dart:187` | Dos Monedas (`DESIGN.md:176`), UI-03, criterio de E-3 (cierre §6) | En el paso 3 (Confirmar beneficiario), el subtítulo del paso 2 muestra «Bs 1.002,77 (≈ $2,01)» y la vista no muestra ninguna fecha de tasa |
| H-R2-02 | BAJO | `resultado_pago.dart:216`; `pago_tdc_flow_screen.dart:492`; `dinero_widgets.dart` (`Equivalencia`) | Legibilidad de las cifras | Hay saltos de línea dentro de una cifra: «≈ / $0,06» (`12-resultado-rechazado-oscuro.png`) y «27 / nov» (`pago-paso2-claro.png`) |
| H-R2-03 | INFO | `features/cofre/presentation/widgets/cofre_widgets.dart:160` | Texto grande (R4) | El desborde de `MetaCard` (meta pausada y sellada) **ya existía**: 45 px en la base y 49 px ahora, con Ahem. Con las fuentes reales no desborda, pero a 1,3× el nombre se parte palabra por palabra |
| H-R2-04 | INFO | `resultado_pago.dart:191` | R-14, R-17 (semántica) | `EN_VERIFICACION` muestra «Total a debitar», aunque `EstadoPago.java:21` permite `EN_VERIFICACION → CAPTURADO` (el débito pudo haber ocurrido ya). Es el rótulo que fijó el cierre (E-1) |
| H-R2-05 | INFO | `pago_tdc_flow_screen.dart:299` (`_Linea('Comisión')`) | Dos Monedas | «Comisión Bs 2,00 ≈ $0,00» (`sonda-paso2-cotizado-texto130.png`): el HALF_UP es correcto, pero una comisión mayor que cero se lee como «$0,00». Viene de la ronda 1 |
| H-R2-06 | INFO | `pagar_screen.dart:50-59` | Dos Monedas («alcanzables») | Al ver el historial, la rúbrica queda arriba, fuera de pantalla. Es aceptable; queda para R4 si se quiere fijarla |

### R2.5 · Detalle de hallazgos

#### H-R2-01 · MEDIO · El paso 3 del flujo muestra «≈ $» sin fecha en la vista

- **Archivo:línea:** `pago_tdc_flow_screen.dart:187`: `subtitle: _cotizacion == null ? null : Text(_conUsd(_cotizacion!.totalCts))`.
  `_conUsd` usa `rotular: false` por defecto (`:105-109`). En la base (`b36bd99`, `:172`) el subtítulo era solo `Dinero.bs(...)`,
  así que **el «(≈ $…)» lo introdujo este diff**.
- **Regla:** Dos Monedas («con la tasa BCV y su fecha alcanzables en la misma vista»; el texto nuevo de E-8 añade «Toda vista con
  equivalencias lleva una rúbrica con la fecha»), UI-03 y el criterio literal de E-3: «Ninguna cifra "≈ $" del flujo aparece sin su
  fecha en la vista».
- **Evidencia:** en `sonda-paso3-claro.png` (snapshot del auditor), el paso 3 muestra «Origen y monto / Bs 1.002,77 (≈ $2,01)», la
  lámina del beneficiario y «Es correcto». **No hay ninguna fecha de tasa en pantalla.** La rúbrica del paso 2 y el rótulo bajo el
  total están dentro de pasos colapsados (el `AnimatedCrossFade` del `Stepper`), y el rótulo del paso 4 todavía no se ha montado.
  El riesgo 4 de `cambios.md` §9.6 dice que «la misma vista la muestra bajo el total del paso 4». Eso vale para el paso 4
  (`10-pago-paso4-claro.png`), pero **no para el paso 3**, que es donde la persona confirma a quién le paga.
- **Por qué MEDIO y no ALTO:** es una sola cifra derivada, la misma que se vio con su fecha un instante antes (paso 2) y que se verá
  con su fecha en el paso siguiente. No cambia ningún monto enviado ni ningún estado. Aun así, deja **incumplido en uno de sus cuatro
  pasos** el criterio de aceptación de E-3, que fue un bloqueante ALTO en la ronda 1. Si el Líder aplica la regla de severidad mayor
  de C-03, puede elevarlo; lo dejo señalado para la consolidación.
- **Reproducción:** Pagar → «Pagar esta tarjeta» (`pagar-4`) → cuenta Nómina → monto `1.000,77` → «Ver comisión» → «Continuar».
- **Recomendación (una línea):** usar `Text(_conUsd(_cotizacion!.totalCts, rotular: true))`, que muestra «Bs 1.002,77 (≈ $2,01 a
  tasa BCV 27 nov)», o volver a dejar el subtítulo solo en Bs, como en la base. La primera opción es más coherente con Dos Monedas.
  Ninguna de las dos toca el `montoCts` enviado ni los textos que fijan las pruebas existentes (`recorrido_test` busca «Total a
  debitar», no el subtítulo).
- **Prueba sugerida:** en `pagos_ui_test.dart`, grupo E-3, avanzar hasta el paso 3 (como en `:196-215`) y comprobar que, mientras
  `find.textContaining('≈ \$').hitTestable()` encuentre algo, `find.textContaining('a tasa BCV 27 nov').hitTestable()` dé `findsWidgets`.

#### H-R2-02 · BAJO · Saltos de línea dentro de una cifra

- En `12-resultado-rechazado-oscuro.png` se lee «(habría sido Bs 30,00 ≈» / «$0,06)», y en `pago-paso2-claro.png`, «…a tasa BCV 27» /
  «nov». Las fechas y las cifras siguen completas, pero cuesta más leerlas. El Carpintero lo declaró para «27 nov» en su riesgo 2.
- **Recomendación (R4):** poner un espacio duro (`\u00A0`) entre «≈» y la cifra en `Equivalencia.usdDeBs/bsDeUsd`, y dentro de
  `Fechas.libreta`. Obliga a ajustar las pruebas que comparan el texto exacto, así que conviene hacerlo en R4 y no ahora.
- **Prueba sugerida:** a 360×800, el `RenderParagraph` de «(habría sido …)» no corta la línea entre «≈» y «$».

#### H-R2-03 · INFO · El desborde de `MetaCard` ya existía: no es una regresión de la ronda 2

- **Medición (fila 7):** con Ahem, una meta pausada y sellada desborda el `Row` de `cofre_widgets.dart:160` tanto en la **base
  `b36bd99` (45 px con 1080 px físicos; 5 px con 1200)** como en el **estado actual (49 px y 9 px)**. El defecto es anterior al ciclo.
  La ronda 1 lo agravó en 4 px (el relleno de `EtiquetaLibro`), tal como declaró el Carpintero.
- **Con las fuentes reales (fila 8):** no desborda ni a 1,0× ni a 1,3×. Aun así, a 1,3× el nombre «Viaje en marzo» ocupa seis
  renglones («Viaj / e / en / mar / zo»), porque ni la insignia ni la etiqueta «pausada» pueden encogerse (`sonda-metacard-130.png`).
- **Recomendación:** dejarlo para R4 (texto grande) y poner la insignia y la etiqueta en un `Wrap` bajo el nombre cuando no quepan.
  No bloquea, porque en la demo la meta sellada no está pausada.
- **Prueba sugerida:** en `cofre_ui_test.dart`, una meta pausada y sellada a 360×800 con escala 1,3×: `takeException()` debe ser
  nulo y el `RenderParagraph` del nombre debe ocupar como máximo 2 líneas.

#### H-R2-04 · INFO · `EN_VERIFICACION` muestra «Total a debitar»

- `EstadoPago.java:21` permite `EN_VERIFICACION → CAPTURADO`: después de un timeout, el débito pudo haber ocurrido ya, y «a debitar»
  afirma que todavía no ocurrió. No lo cuento como hallazgo contra la ronda 2 por dos razones: el cierre fijó este rótulo de forma
  explícita (E-1), y la explicación de la vista dice «en proceso de verificación… no lo repitas». **Propuesta para la cola:** usar
  «Total de la operación», como en `desconocido`.

#### H-R2-05 · INFO · «≈ $0,00» para una comisión mayor que cero

- Bs 2,00 a una tasa de 498,7321 da $0,004, que con HALF_UP se redondea a $0,00. La aritmética es correcta, pero «≈ $0,00» junto a
  «Bs 2,00» confunde. **Propuesta (R4):** mostrar «≈ < $0,01» cuando el resultado sea 0 y el monto en Bs sea mayor que 0.

#### H-R2-06 · INFO · La rúbrica de Pagar queda fuera de pantalla al ver el historial

- Cumple la regla de que la fecha sea «alcanzable en la misma vista». Si se quiere tener la fecha siempre a la vista, R4 podría fijarla.

### R2.6 · Lo que está bien (breve)

- C-01 está cerrado de raíz: con el `switch` exhaustivo, un estado nuevo no compila hasta que se le asigne un rótulo, y la tabla de
  los 9 estados está atada a `EstadoPago.values`.
- C-02 está cerrado con una sola fuente de tasa por vista y probado con dos tasas distintas: la prueba falla si se vuelve a usar la
  instantánea.
- C-03 está cerrado en el Resultado, en Pagar, en Cuenta y en los pasos 1, 2 y 4, también a 1,3× (prueba con `didExceedMaxLines` y
  escala real verificada). Solo queda el residuo del paso 3 (H-R2-01).
- C-05 se resolvió con una línea, una prueba sobre el `indexedStack` real y una contraprueba documentada.
- La evidencia es exacta: 118 pruebas y 1 omitida, `analyze` limpio y 37/37 PNG idénticas byte a byte en mi snapshot independiente.
- Se respetó el alcance: no cambiaron `FakeApi`, el dominio, los DTOs, `dinero.dart`, `libreta.dart`, `router.dart` ni las dependencias.

### R2.7 · Condiciones y veredicto de la ronda 2

- **Veredicto: APROBADO CON OBSERVACIONES (condicionado).** No hay ningún CRÍTICO ni ALTO. Quedan abiertos un MEDIO (H-R2-01), con un
  plan de cierre de una línea más su prueba, un BAJO (H-R2-02, para R4) y cuatro INFO.
- **Para el `APROBADO` pleno hace falta una de estas dos cosas:**
  1. Aplicar la recomendación de H-R2-01 con la prueba sugerida y regenerar `10-pago-paso4-*`, porque cambiará el subtítulo.
  2. Que el usuario acepte H-R2-01 por escrito y que esa aceptación quede registrada en `cierre.md`.
- H-R2-02 y H-R2-03 pasan a R4 (UI-02). Si se aplica la opción 1, basta con re-auditar ese diff de una línea con una verificación
  puntual.
