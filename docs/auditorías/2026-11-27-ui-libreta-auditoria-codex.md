# Ahorra+ · Auditoría externa de Libreta de ahorro

**Fecha** 27 de noviembre de 2026  
**Paquete** `2026-11-27-ui-libreta` · Rebanada 0 y rediseño L1–L7  
**Veredicto** **RECHAZADO** · 0 críticos, 2 altos, 4 medios, 2 bajos.

Los dos bloqueantes incumplen UI-13. El tema sustituye el mecanismo que habilita el gesto de regreso en iOS y el resumen del Espejo pierde parte de su área de navegación. La confianza es alta para el diff y los cálculos inspeccionados y reducida para la verificación interactiva, porque el sandbox impidió ejecutar Flutter.

## Alcance y atribución

- Auditados `git diff b36bd99` y los archivos sin seguimiento de `git status`. `HEAD` es `b36bd99daba2c4cab885adee85bab1bdf7e91d17`. Los dos paquetes comparten el árbol sin commit, por lo que la separación es por archivo y tramo de diff, con la atribución reconstruida desde el código y los índices de cambios.
- Del paquete anterior se identificaron R0–R3 y las correcciones E-1…E-9 en `2026-11-27-ui-cambios.md` §§2–3 y §9.3. Entre ellas están las equivalencias iniciales, las invalidaciones de tasa de Cofre, Pagar, Cuenta y Ajustes, y los dos desplazamientos de `recorrido_test.dart:138` y `:152`. Se tuvieron en cuenta al comparar pantallas y pruebas compartidas. El informe señala expresamente la fecha de cuota heredada de D-11.
- De Libreta se revisaron los tramos R0 y L1–L7 en el tema, los widgets comunes, el ingreso, Inicio y su dona, Cofre y sus asientos, Espejo, comprobante, rótulos de pago y barra inferior. Se abrieron también las pantallas vecinas, repositorios y DTOs, el reloj y el cálculo de tasas y cuotas en el núcleo, y las pruebas no rastreadas. Las decisiones UI-08 a UI-13 prevalecen sobre el plan.

## Contexto leído

- `AGENTS.md` §§0–7, `CLAUDE.md` §§4, 7 y 8, `README.md`, `PRODUCT.md`, `DESIGN.md` actual y `git show b36bd99:DESIGN.md`.
- `docs/arquitectura.md` §§4–5, `docs/contrato-api.md` en tasas, consolidado, Cofre, Espejo y pagos, y `docs/contrato-simuladores.md` en BCV y suiche.
- `docs/auditorías/2026-11-27-ui-decisiones.md` UI-01…UI-13, `2026-11-27-ui-cambios.md` §§2–3 y 9, `2026-11-27-ui-cierre.md` §9, `2026-11-27-ui-libreta-plan.md` y `2026-11-27-ui-libreta-cambios.md`. Se preservó la revisión independiente del informe de Auditor-Claude de Libreta.
- En `Documentos/`, extractos del concepto de producto y de la especificación OpenAPI 3 sobre tasas, aportes, Espejo e idempotencia. La revisión de modelos C4, E-R y certificación queda fuera del alcance visual. El contrato REST vigente y el código sustentan los hallazgos.

## Evidencia ejecutada

| Comando o comprobación independiente | Resultado |
|---|---|
| `git rev-parse HEAD`, `git -c core.quotePath=false status --short`, `git diff --stat b36bd99` | Base confirmada, 29 rutas rastreadas en el diff conjunto y nuevos de ambos paquetes en el estado. |
| `git -c core.safecrlf=false diff --check b36bd99` | Salida vacía, código 0. |
| `git diff --name-only b36bd99 -- <rutas protegidas>` y estado de archivos nuevos | Diff vacío en núcleo, simuladores, contrato API, `pubspec.*`, FakeApi, DTOs, repositorios, dominio, router, archivos de providers, step-up y dinero. Los cambios en interacciones descritos abajo están en presentación. |
| `rg -ni 'tasa de hoy\|BCV de hoy' mobile/ahorra_mas_app/lib` | Sin coincidencias de esos literales. La fecha de cuota se evaluó por su procedencia en el núcleo. |
| Cálculo independiente de luminancia relativa sRGB y composición alfa de los colores de `app_theme.dart` y `login_screen.dart` | Ratios por tinta y por tema en H-05. |
| Inspección de PNG entregados de paso 3, Cofre, asientos, meta pausada y sellada, ingreso, Espejo y comprobante pagado | Evidencia visual de la mesa leída directamente. Paso 3 a 1,0× y 1,3× muestra `≈ $2,01 a tasa BCV 27 nov`. El Espejo muestra las dos tasas y su aviso. |
| `& 'C:/Users/sebas/develop/flutter/bin/flutter.bat' --version` y prueba directa con `dart.exe flutter_tools.snapshot --version` desde el SDK de esa instalación | El lanzador quedó sin salida y se interrumpió. Dart informó 3.13.7. El snapshot de Flutter salió con código 1 y `Flutter failed to open a file at "C:\Users\sebas\develop\flutter\bin\cache\lockfile"`. |

### NO EJECUTADO

- `flutter analyze`, `flutter test`, pruebas de capturas y reproducción interactiva en copia propia. El acceso al archivo de bloqueo del SDK se rechazó antes de abrir el proyecto. La mesa aportó `No issues found!`, `+152 ~1` general, `+26` de Libreta y 50 PNG en `libreta/verificacion.txt` y `2026-11-27-ui-libreta-cambios.md` §4. Son resultados de la entrega.
- `backend\mvnw.cmd test`, `mocks\simuladores\mvnw.cmd test` y `python scripts/prueba_e2e.py`. El alcance UI-01 es Flutter. OE4, la verificación del núcleo y el recorrido contra servicios quedan sin verificación independiente en esta auditoría.

## Hallazgos

Las rutas Dart de las referencias siguientes parten de `mobile/ahorra_mas_app/`.

| ID | Severidad | Regla | Evidencia principal | Hallazgo |
|---|---|---|---|---|
| H-01 | **ALTO** | UI-13 | `lib/core/theme/app_theme.dart:461`, `:526` | «Pasar página» sustituye el comportamiento nativo del gesto de regreso. |
| H-02 | **ALTO** | UI-13 | `lib/features/cofre/presentation/cofre_screen.dart:320`, `:336` | El cuerpo del resumen del Espejo deja de abrir el detalle. |
| H-03 | **MEDIO** | R-07, Dos Monedas, C2-03 | `lib/features/cofre/presentation/cofre_screen.dart:175`, `lib/features/cofre/presentation/widgets/cofre_widgets.dart:85` | La fecha de la cuota se presenta junto a la tasa como si fuera su fecha de publicación. |
| H-04 | **MEDIO** | Dos Monedas, C2-02 | `lib/features/cofre/presentation/widgets/cofre_widgets.dart:182`, `:196` | El monto sellado carece de su par legible en Bs en el Cofre. |
| H-05 | **MEDIO** | Contraste solicitado, A-5 | `lib/core/theme/app_theme.dart:206`, `lib/features/auth/presentation/login_screen.dart:561` | Varias tintas quedan bajo 4,5:1 y el ejemplo de cédula también falla en los dos temas. |
| H-06 | **MEDIO** | R-07, Dos Monedas | `lib/features/cofre/presentation/cofre_screen.dart:326` | El resumen del Espejo agrega un equivalente con la tasa de cierre sin identificar esa tasa ni su fecha. |
| H-07 | **BAJO** | UI-10 | `lib/features/auth/presentation/login_screen.dart:509`, `:521` | Los botones V/E del ingreso son rectangulares. |
| H-08 | **BAJO** | R-17, paridad de FakeApi, residual R0-4b | `lib/fake/fake_api.dart:1713`, `lib/features/pagos/presentation/resultado_pago.dart:289` | El rechazo en demo aún presenta una comisión hipotética. |

### H-01 · El tema elimina el detector de regreso por el borde en iOS

**Evidencia y escenario.** `lib/app/app.dart:13` monta `MaterialApp.router` con este tema y `lib/app/router.dart:82` declara Espejo mediante `builder`. GoRouter 18.1.3 usa `MaterialPage` para esa configuración (`go_router/lib/src/pages/material.dart:19`). En la base no hay override de `pageTransitionsTheme`. El SDK instalado selecciona `CupertinoPageTransitionsBuilder` en iOS y `PredictiveBackPageTransitionsBuilder` en Android (`page_transitions_theme.dart:766`). El constructor Cupertino instala `_CupertinoBackGestureDetector` (`cupertino/route.dart:245–260`, `:1591`). Ahora `PasarPagina` devuelve desplazamientos, fundido y borde, o el hijo directamente con movimiento reducido. Ese árbol carece del detector. En iOS, al abrir Cofre → Espejo y deslizar desde el borde izquierdo, se pierde el regreso interactivo de la base. En Android también se sustituye la integración de regreso predictivo del SDK. El alcance de ese efecto en dispositivo quedó sin ejecutar. La flecha de la barra es otra vía y se conserva en el código.

**Recomendación y prueba sugerida.** Mantener los constructores nativos en plataformas con esos gestos, o conservar su gestión al aplicar el tratamiento visual. Añadir una prueba que abra una ruta normal en iOS, arrastre desde el borde y compruebe cancelación y regreso, también con movimiento reducido. En Android, comprobar inicio, cancelación y confirmación del regreso predictivo en un dispositivo compatible. `libreta_ui_test.dart:532` invoca la transición en aislamiento y comprueba el desplazamiento visual.

### H-02 · Se reduce el área que abre el Espejo

**Evidencia y escenario.** La base `b36bd99:mobile/ahorra_mas_app/lib/features/cofre/presentation/cofre_screen.dart:212` instala el callback en la `Lamina` que envuelve título, frase y aviso. D-10 y D-11 del paquete anterior cambian montos y fechas en Cofre. La nueva sección pone `onTap` en `EncabezadoFolio` y deja las cifras y la frase fuera de él (`cofre_screen.dart:317–340`, `libreta.dart:250–290`). Tocar «Tu cofre de … te protegió» abría el Espejo. En Libreta el mismo toque queda fuera del `InkWell`. La prueba `recorrido_test.dart:73` toca únicamente el título. Inicio muestra una reducción análoga en la «Ruta de hoy» pendiente, donde el `InkWell` termina antes del botón y del espacio inferior (`home_screen.dart:407–464`). El enlace «Ver los N asientos» abre el detalle existente como describe el plan §3.4. El reintento de asientos repite el GET y corresponde a esa lectura autorizada.

**Recomendación y prueba sugerida.** Devolver el callback al área completa del resumen y preservar las áreas táctiles previas al restilizar Ruta de hoy. Probar toques sobre el título, el cuerpo y un área interior previamente activa, y comprobar que los botones anidados ejecutan su propia acción.

### H-03 · La fecha de la cuota se confunde con la fecha de la tasa

**Evidencia y escenario.** `cofre_screen.dart:175–178` forma «a tasa BCV <valor> (<ruta.fecha>)» y `cofre_widgets.dart:85–87` emplea la misma forma. D-11 introdujo el rótulo en el paquete previo y Libreta lo conserva en la cuota destacada. `RutaDelDia.java:43–47` construye `fechaPeriodo` y el valor BCV como campos distintos. `ServicioCuotas.java:56–57` persiste el inicio del período y `:79–85` lo publica como `fecha`. `ServicioTasas.java:67–69` permite usar la última tasa disponible. Una cuota del sábado 28 calculada con la tasa del viernes 27 puede mostrar «tasa BCV … (28 nov)». La cuota semanal también separa el inicio del período de la fecha de la tasa. Los literales «de hoy» sí se corrigieron en la Rebanada 0.

**Recomendación y prueba sugerida.** Identificar el valor como «tasa BCV de la cuota» y rotular la fecha del período por separado. Mostrar fecha de tasa solo cuando proceda de ese dato. Cubrir con un fixture donde el período y la publicación difieran y verificar importe, fuente y fecha visible, sin cambiar el cálculo ni el contrato.

### H-04 · «Mis metas» completa la cuota y el progreso, pero deja el monto sellado solo en USD

**Evidencia y escenario.** El agregado, acumulado, objetivo y faltante se convierten con la tasa de la vista (`cofre_screen.dart:78`, `:113–118`, `cofre_widgets.dart:177–178`, `:195`, `:287–296`, `:339–347`). La segunda meta sellada muestra «$… sellado» como texto normal sin par en Bs (`cofre_widgets.dart:182–191`). La estampa violeta en la primera muestra el monto en USD, conforme a la excepción de su interior. Falta el texto adyacente con su equivalente, previsto en `DESIGN.md:285`. Son importes distintos del objetivo y del acumulado. En `22-meta-pausada-sellada-texto130.png` se distingue el sello de $50,00 y las equivalencias de progreso, con el par del monto sellado ausente.

**Recomendación y prueba sugerida.** Usar la tasa de «Mis metas» para el equivalente del monto sellado en texto legible junto a la estampa y añadirlo también al resumen gris de una segunda meta sellada. Completar `cofre_ui_test.dart:140` con dos metas selladas, comprobando ambos montos en Bs, una sola estampa y la ausencia de equivalencias cuando falla la tasa.

### H-05 · Contraste de las seis tintas y del ejemplo de cédula

**Evidencia y escenario.** A partir de `app_theme.dart:156–158`, `:182–184` y `:206–213`, se calcularon estos contrastes para las tintas en el orden del código.

| Fondo donde se comparan las tintas | Azul bolígrafo | Vino tinta | Verde libreta | Ocre fechador | Azul sello | Rosa vino |
|---|---:|---:|---:|---:|---:|---:|
| Hoja clara `#EEF2EE` | 5,63 | 7,47 | 4,05 | 3,59 | 2,76 | 3,75 |
| Hoja oscura `#111613` | 4,88 | 3,65 | 5,80 | 5,59 | 6,10 | 5,73 |
| Lámina clara `#FBFCFA` | 6,18 | 8,21 | 4,45 | 3,95 | 3,03 | 4,12 |
| Lámina oscura `#1A211C` | 4,38 | 3,28 | 5,21 | 5,02 | 5,47 | 5,15 |

El criterio A-5 del plan aplica 4,5:1 a texto y admite 3:1 o leyenda visible para marcas de gráfico. La lista textual y los renglones explican el azul sello claro a 2,76:1 bajo ese criterio documentado. Si se aplica a cada tinta el 4,5:1 solicitado en el encargo, fallan cuatro sobre hoja clara y una sobre hoja oscura. Hay además un incumplimiento de texto en ambos criterios. El ejemplo de cédula `12.345.678` usa `tintaGris` al 55 % en `login_screen.dart:561–563`. El color compuesto sobre su lámina da **2,64:1 claro** y **3,37:1 oscuro**. La captura `01-login-cedula-claro.png` muestra ese texto con el campo vacío. `estados_ui_test.dart:112–138` comprueba tokens opacos y otros pares, sin este compuesto.

**Recomendación y prueba sugerida.** Subir el contraste del ejemplo con un token que cumpla en ambos temas y comprobar el color compuesto sobre la lámina real. Ajustar las tintas a 4,5:1 contra sus fondos de uso si se mantiene ese umbral para las seis, o registrar la aceptación explícita del umbral de marcas del plan. Medir los seis colores en ambos temas, además de conservar la prueba de color diferenciado y leyenda.

### H-06 · El resumen del Espejo no rotula la tasa de su equivalencia

**Evidencia y escenario.** `cofre_screen.dart:326–336` agrega «Bs 2.487,69 ≈ $4,99» y la frase, sin identificar `espejo.tasaFin`. `EspejoImpacto.java:57–58` calcula ese USD con la tasa de cierre. La tasa de «Mis metas» corresponde a otro origen (`cofre_screen.dart:32`, `:78`) y la fecha de la cuota corresponde a su período. La captura `05-cofre-claro.png` reproduce la equivalencia sin rótulo propio. En un fixture donde la tasa vigente y `tasaFin` sean distintas, la persona no tiene cómo atribuir la cifra desde el resumen.

**Recomendación y prueba sugerida.** Añadir el rótulo de cierre con `espejo.tasaFin.fecha` junto a ese par, con presentación degradada si la tasa no está disponible. Probar un Espejo cuyo cierre difiera de `tasaHoyProvider`, con dos fechas visibles y atribuidas a sus respectivos importes. El detalle ya usa las dos fechas reales.

### H-07 · El selector V/E conserva el rol de botón y adopta esquinas casi rectas

**Evidencia y escenario.** `login_screen.dart:509–524` anuncia ambos controles con `Semantics(button: true)` y pinta el segmento seleccionado con radio de 3 dp. El diff reduce su radio de 11 a 3 dp. El contraste con la forma de «Continuar» se ve en `01-login-cedula-claro.png`. Las teclas del PIN tienen un componente propio en el diseño. Este hallazgo corresponde al selector V/E del ingreso.

**Recomendación y prueba sugerida.** Aplicar forma de píldora al control de nacionalidad preservando selección, etiquetas y callback. Verificar ambas selecciones y la forma efectiva en claro y oscuro. Los botones primarios, secundarios, de texto y el indicador de navegación usan `StadiumBorder` en el tema.

### H-08 · Comisión hipotética en el rechazo de demo · residual autorizado

**Evidencia y escenario.** `ServicioPagos.java:161` publica `PagoTdc.comisionCobrada()`. `PagoTdc.java:66–69` da cero en rechazo o reverso. En demo, fondos insuficientes (`fake_api.dart:1222–1226`) llega a `fake_api.dart:1713`, que publica la comisión calculada. El comprobante enseña «No se cobró», total cero y el hipotético para comisión positiva (`resultado_pago.dart:289–320`). La entrega lo mantiene como R0-4b por UI-13. El comentario y la prueba de comisión cero cierran la parte de H-08 correspondiente al payload del núcleo.

**Recomendación y prueba sugerida.** Registrar el residual para un ciclo con autorización de modificar FakeApi. En ese ciclo, probar que la FakeApi devuelve comisión cero en rechazo y reverso y que ambos comprobantes omiten el hipotético. El caso defensivo con una comisión positiva tiene cobertura aparte.

## Lo verificado

- **UI-12 y barra inferior.** La lectura ya existe en `cofre_providers.dart:15`, `http_cofre_repository.dart:61–62` y `fake_api.dart:958`. `cofre_screen.dart:225` reutiliza el provider y `:244–249` toma cinco de la lista que el servicio devuelve en orden reciente (`ServicioMovimientosCofre.java:158–160`). Para el payload vigente, el importe Bs procede del ledger, que publica `montoBsCts` como `long` (`CasosDeUsoCofre.java:85`). El fallback defensivo del DTO nullable en `cofre_screen.dart:289–299` usa el dato vigente con «≈» bajo «Bs al aportar». Si se conserva esa rama para datos incompletos, conviene rotular su fecha y fuente o mostrar que falta el Bs del ledger. En `shell.dart:18–26`, sombra y borde explican el diff y `goBranch` conserva sus argumentos.
- **R0-1 / H-03 anterior cerrado en código y capturas.** El subtítulo persistente usa `rotular: true` (`pago_tdc_flow_screen.dart:188`). Las pruebas de paso 3 exigen el párrafo visible con su fecha y cubren la ausencia de «$» cuando falla la tasa (`pagos_ui_test.dart:600–629`). El recorrido sigue exigiendo `montoCts == 100077` (`recorrido_test.dart:167`). El envío, servicio, idempotencia y step-up se verificaron por el diff de sus rutas y la atribución de los tramos de presentación.
- **R0-2 / H-05 anterior.** Acumulado, objetivo y faltante de «Mis metas» están en las dos monedas cuando hay tasa. El caso de meta pausada se cubre y el fallback sin tasa conserva USD. Queda H-04 para el monto sellado.
- **R0-3 / H-07 anterior.** Pago, Pagar, Cuenta, Crear meta y `Equivalencia.rotulo` usan fecha real o «vigente». Queda H-03 de este informe para la fecha rotulada por proximidad en la cuota y H-06 para el nuevo resumen.
- **R0-4 / H-08 anterior, R0-5 y R0-6.** La comisión real de rechazo en cero, el caso defensivo y el residual están identificados. Para `EN_VERIFICACION` se muestra «Total de la operación» y «en proceso». La meta pausada y sellada a 1,3× baja la estampa bajo el nombre, comprobado en la captura y en la estructura del layout.
- **R-01, Un Sello, avisos y Espejo.** `dinero.dart:51–70` conserva conversiones enteras HALF_UP y convención es-VE. Los flotantes de animación, geometría y porcentajes de la dona sirven al dibujo. El Cofre asigna el único Sello de compromiso en `cofre_screen.dart:73–76`. Verde «PAGADO», gris «PROVISIONAL» y rojo «RECHAZADO» son estampas de estado en vistas distintas compatibles con `DESIGN.md:192–194` y `:285–291`. El colchón usa tinta y contorno punteado, y la confirmación de romper el sello usa tono compromiso. En `espejo_screen.dart:157–165` la escalera requiere ambos puntos reales e imprime sus fechas, sin datos intermedios. Los avisos están en `espejo_screen.dart:208` y `asistente_screen.dart:106`, `:276`.
- **Pruebas.** Las tres modificaciones de aserciones declaradas conservan o aumentan el rigor frente a la evidencia de la ronda previa. `cofre_ui_test.dart:124–126` mantiene igualdad exacta y añade la ausencia de «de hoy». `pagos_ui_test.dart:111–117` exige el rótulo nuevo y la ausencia de «Total a debitar». La tabla exhaustiva mantiene monto y coincidencia por fila al ajustar ese rótulo (`pagos_ui_test.dart:272–308`). Las nuevas pruebas cubren ausencia de tasa, montos del ledger, retiro, error de lectura, dos puntos y ausencia de inicio en Espejo, nueve estados del comprobante, texto grande y movimiento reducido. La comparación con la ronda 2 depende del paquete de evidencia, pues esas suites de widgets siguen sin seguimiento. Los casos de regreso y áreas táctiles quedan pendientes según H-01 y H-02.

## Condiciones para aprobar

1. Restablecer el regreso por gesto y las áreas táctiles de la base. Verificarlos por sus puntos de entrada normales.
2. Corregir la atribución de fechas en Cofre, completar los pares del monto sellado y del resumen del Espejo, y resolver el contraste según el umbral aplicable al texto y a las tintas.
3. Ajustar el selector V/E a UI-10 y mantener R0-4b asentado como residual autorizado. Ejecutar `flutter analyze` y `flutter test` sobre el diff de corrección en un entorno habilitado para la re-auditoría.

**Resumen** Dos regresiones de interacción bloquean la Libreta. Quedan cuatro observaciones medias de presentación sobre fechas, montos y contraste, la forma del selector V/E y el residual de la comisión demo. El paso 3 recupera la fecha y el Sello violeta conserva su exclusividad. **RECHAZADO.**

# Ronda 2

**Paquete** Ahorra+ · `2026-11-27-ui-libreta` · Fase E

**Fecha** 27 de noviembre de 2026

**Veredicto** **RECHAZADO** · 0 críticos, 1 alto, 0 medios, 1 bajo y 1 informativo nuevos en esta revisión del diff acumulado.

Los dos ALTO de la ronda 1 quedan cerrados en código. El bloqueo de esta ronda es distinto. El diff completo frente a `b36bd99` conserva cuatro acciones nuevas de navegación o inicio de vinculación en estados vacíos del paquete anterior. Por lo tanto, el conjunto incumple el criterio de conservar las interacciones de la base bajo UI-13. La confianza es alta en los cambios estáticos y reducida para la ejecución de widgets y gestos de plataforma.

## Alcance y contexto leído

- Diff acumulado `b36bd99..34a940c3617481fbd2433dd95fa6268979779d66` en `mobile/`, `DESIGN.md` y `README.md`. Las rutas Dart de este informe son relativas a `mobile/ahorra_mas_app/`. Se comprobó el diff de los contratos y de los archivos protegidos del cliente.
- `AGENTS.md` §§0–7, `CLAUDE.md` §§4, 7 y 8, `README.md`, `PRODUCT.md` y `DESIGN.md`. `docs/arquitectura.md` §§4–5, `docs/contrato-api.md` en tasas, consolidado, Cofre, Espejo y pagos, y `docs/contrato-simuladores.md` en BCV.
- `docs/auditorías/2026-11-27-ui-decisiones.md` (UI-01 a UI-13), plan de Libreta, informe Codex de la ronda 1, cierre consolidado (OBSERVADO, E-1…E-12) y entrega de Libreta §8, con `libreta-r2/verificacion.txt`. Se consultaron el plan y la entrega del paquete anterior para atribuir D-19 y las lecturas de tasa. La evidencia de auditoría externa se evaluó con independencia del informe de Auditor-Claude.
- Extractos del concepto y de la especificación OpenAPI 3 en `Documentos/`. La revisión de los modelos C4 y E-R y la certificación queda fuera del alcance de presentación. Se abrieron el código de las pantallas, los widgets y las pruebas de las E-n, sus vecinos del cliente y las implementaciones Flutter del tema y la plataforma web. También se inspeccionaron `05-cofre-claro.png`, `cofre-texto130.png` y `01-login-cedula-oscuro.png`, entregadas por la mesa.

## Evidencia ejecutada

| Comando o comprobación independiente | Resultado |
|---|---|
| `git rev-parse HEAD` y `git status --short -- mobile/ DESIGN.md README.md docs/contrato-api.md docs/contrato-simuladores.md` | `34a940c3617481fbd2433dd95fa6268979779d66`. Estado vacío antes de añadir este informe. |
| `git diff b36bd99..HEAD --check -- mobile/ DESIGN.md README.md` | Sin salida, código 0. |
| `git diff --name-only b36bd99..HEAD -- <rutas protegidas>` | Sin cambios en `lib/fake/`, `lib/app/router.dart`, `lib/core/di/`, archivos de providers, `data/`, `domain/`, `lib/core/money/`, `pubspec.yaml`, `pubspec.lock` y los dos contratos. `lib/app/shell.dart` cambia sombra por borde y conserva la navegación. |
| `rg -ni -e 'tasa de hoy' -e 'BCV de hoy' -e 'Bs/USD \(' mobile/ahorra_mas_app/lib` | Sin coincidencias, código 1 de búsqueda sin resultados. |
| Contraste sRGB de la tinta gris al 80 % sobre la lámina del campo | **4,70:1** en claro y **5,58:1** en oscuro por cálculo independiente con composición continua. Ambos cumplen 4,5:1. |
| `git archive --format=tar -o <temporal>/snapshot.tar 34a940c mobile/ahorra_mas_app` y `tar.exe -xf <temporal>/snapshot.tar -C <temporal>` con el tar de Windows | Copia de trabajo fuera del repositorio preparada a partir del commit auditado. |
| `& 'C:\Users\sebas\develop\flutter\bin\flutter.bat' pub get --offline` y `& <dart.exe del SDK instalado> <flutter_tools.snapshot del SDK instalado> --version` | El lanzador quedó sin salida y se interrumpió. El snapshot terminó con código 1 por acceso denegado a `bin\cache\lockfile` del SDK instalado. |
| `& <dart.exe del SDK temporal> <flutter_tools.snapshot del SDK temporal> --no-version-check analyze --no-pub` | Arranque fallido, código 1. El sandbox denegó la ejecución de `dart language-server` desde Flutter (`CreateFile failed 5`). |
| `& <dart.exe del SDK temporal> <flutter_tools.snapshot del SDK temporal> --no-version-check test --no-pub --reporter expanded` | Arranque fallido, código 1. El sandbox denegó la ejecución de `vswhere.exe` desde Flutter (`CreateFile failed 5`). |

**NO EJECUTADO** por Codex: análisis Flutter efectivo, suite de pruebas, generación de capturas y gestos en dispositivo iOS/Android o ejecución en macOS y navegador. Las dos invocaciones aisladas terminaron en la preparación, antes de analizar o correr tests. La mesa reporta `No issues found!`, `+190 ~1` general, `+34` de Ronda 2 y `+16` de capturas bajo demanda. El `~1` corresponde a la exclusión de capturas mediante `dart_test.yaml:5–7`. Es evidencia de la mesa. Backend, simuladores, OE4 y `scripts/prueba_e2e.py` quedan fuera del encargo.

## Cierre de los hallazgos de la ronda 1 y de las correcciones E-n

| Corrección | Verificado en código |
|---|---|
| **E-1 · H-01 / CL-01 · ALTO cerrado** | `lib/core/theme/app_theme.dart:462–473` monta `PredictiveBackPageTransitionsBuilder` en Android y `CupertinoPageTransitionsBuilder` en iOS/macOS, los mismos defaults que heredaba `b36bd99` en el SDK instalado (`material/page_transitions_theme.dart:764–771`). Las rutas siguen usando las páginas Material del router. «Pasar página» queda en Windows, Linux y Fuchsia según el mapa prescrito por el cierre. `test/widget/libreta_r2_test.dart:134–180` comprueba el mapa y ejercita cancelación y regreso por arrastre en iOS con y sin movimiento reducido en un `MaterialPageRoute`. Para Android la prueba comprueba el builder. Véase H-11 para el alcance en navegador. |
| **E-2 · H-02 / CL-02 · ALTO cerrado** | `cofre_screen.dart:322–357` y `home_screen.dart:388–469` devuelven el callback a todo el cuerpo del Espejo y de la Ruta pendiente, con los mismos destinos, `push('/cofre/espejo')` y `go('/cofre/meta/…')`. `Lamina` folio pone el `InkWell` alrededor de todo el hijo (`libreta.dart:67–72`). La Ruta cumplida también conserva su toque. El encabezado del Espejo y los botones internos de Inicio conservan sus callbacks propios. Las pruebas `libreta_r2_test.dart:183–252` cubren título, cifra, frase y aviso, una sola navegación, espacio interior de Inicio y acciones de «Apartar» y «y N más». |
| **E-3 y E-4 · CL-03 y H-03 / CL-04 · MEDIO cerrados** | `cofre_widgets.dart:177–182, :323–352` atribuye las equivalencias del progreso destacado a la fecha de `tasaHoyProvider`. `cofre_screen.dart:175–183` y `cofre_widgets.dart:87–93` identifican la tasa fijada para la cuota con su valor y rotulan aparte la fecha del período. `libreta_r2_test.dart:254–292` usa dos tasas y fechas distintas a 1,0× y 1,3×. Las capturas de la mesa muestran el rótulo junto a las cifras a ambas escalas. |
| **E-5 · H-04 / CL-05 · MEDIO cerrado** | `cofre_widgets.dart:189–224` convierte el monto sellado con la tasa de la vista, muestra su par en Bs en tinta gris con o sin estampa y omite el equivalente cuando falta tasa. `cofre_ui_test.dart:182–250` cubre dos metas selladas, un solo sello, color del texto y error de tasa. |
| **E-6 · H-06 / CL-06 · MEDIO cerrado** | `cofre_screen.dart:323–346` muestra el USD que trae el Espejo con la fecha de `tasaFin`, y «a tasa BCV de cierre del mes» cuando falta esa fecha. `libreta_r2_test.dart:295–319` distingue cierre del 26 nov de tasa vigente del 27 nov, y cubre la ausencia de fecha a 1,0× y 1,3×. |
| **E-7 · H-05 / CL-07 · MEDIO cerrado para texto** | `login_screen.dart:565–568` eleva el ejemplo de cédula a 80 % de tinta gris. `estados_ui_test.dart:143–154` comprueba el compuesto sobre el fondo en ambos temas. Las tintas de gráfico se evalúan con A-5 (contraste de marcas o leyenda visible). Se conserva el WARN del azul sello sobre hoja clara con leyenda textual (residual CL-08). |
| **E-8 y E-9 · CL-09 y H-07 / CL-10 · BAJO cerrados** | `login_screen.dart:194–205, :306–310` reserva la zona inferior visible en los dos pasos y conserva el `PopScope` de ingreso. `login_screen.dart:505–528` usa radios 24/22 en el control V/E y mantiene selección y semántica de botón. `libreta_r2_test.dart:322–381` cubre la barra de 48 dp, el pie, las acciones y el cambio V/E. |
| **E-10, E-11 y E-12 · CL-11, CL-12 y CL-14** | `home_screen.dart:487–512` mantiene «Gestionar vínculos» en una línea alineada a la derecha. `resultado_pago.dart:130–146` permite bajar la estampa cuando el rótulo requiere su propia línea. Las pruebas E-10 y E-11 cubren dos escalas y los nueve estados del talón. La búsqueda de los literales obsoletos dio cero coincidencias en `lib/`. |

## Desvíos declarados en §§8.2 y 8.4

- **Movimiento reducido** (`libreta_ui_test.dart:532–561`). La variante Windows es coherente con el alcance de `PasarPagina`. La prueba llama directamente al builder y busca `SlideTransition` entre los ancestros del texto. Windows elimina el `SlideTransition` de la ruta anfitriona Android del SDK que contaminaba la aserción. El criterio de ausencia de desplazamiento se conserva. La prueba separada de iOS comprueba el gesto con movimiento reducido. El cambio de variante es aceptable para esta cobertura.
- **Aserción de cuota** (`cofre_ui_test.dart:96–102`). Ahora exige el valor y que la tasa esté «fijada para la cuota», exige «cuota del 27 nov» y prohíbe el rótulo anterior pegado al valor. Conserva el texto del botón y los períodos restantes. `:105–140` añade otro período y el caso con fecha ausente. Es una aserción más estricta para el significado del campo. El nombre del test en `:81` aún dice «la tasa con su fecha» y corresponde actualizarlo cuando se vuelva a editar esa prueba.

## Hallazgos nuevos y residual vigente

| ID | Severidad | Regla | Evidencia principal | Estado |
|---|---|---|---|---|
| **H-09** | **ALTO** | UI-13 en el diff acumulado | `pagar_screen.dart:64–72`, `puntos_screen.dart:125–135, :255–265`, `consentimientos_screen.dart:69–77` | Abierto. Cambios de interacción heredados de D-19. |
| **H-10** | **BAJO** | R-07 y Dos Monedas, trazabilidad de la tasa | `cofre_screen.dart:252–253, :293–302` y `cofre_dto.dart:51–58` | Abierto. Fallback de un asiento con payload incompleto. |
| **H-11** | **INFO** | Alcance de E-1 y `DESIGN.md:342` | `app_theme.dart:465–472` y `foundation/_platform_web.dart:45–58` del SDK | El origen de la decisión también aplica a la web. |
| **H-08** | **BAJO** | R-17 y paridad de FakeApi | `fake_api.dart:1713`, `resultado_pago.dart:288–320` | Residual R0-4b de la ronda 1. |

### H-09 · Acciones nuevas en estados vacíos frente a la base

**Evidencia y escenario.** Con el provider de tarjetas devolviendo `[]`, «Gestionar vínculos» en Pagar hace `push('/inicio/consentimientos')` incluso con el router idéntico. La rama vacía de `b36bd99` solo mostraba texto e icono (`pagar_screen.dart:39–50` de la base). Con listas de movimientos o canjes vacías, Puntos ahora abre Cofre o cambia de pestaña a Recompensas. En `b36bd99` ambas ramas eran mensajes sin acción (`puntos_screen.dart:124, :243` de la base). Vínculos añade un acceso dentro del vacío que invoca `iniciarVinculacion`, además del acceso que ya existía. D-19 estaba previsto en R3 del paquete anterior (`2026-11-27-ui-plan.md:308–309`) y está declarado en su entrega. Se atribuye a ese paquete. La comprobación solicitada de UI-13 contra `b36bd99` incluye estas interacciones, además del diff de las rutas protegidas. Se verificaron también nuevas lecturas e invalidaciones de tasa en presentación para rótulos de Dos Monedas (por ejemplo `pagar_screen.dart:28–38` y `cuenta_screen.dart:68–87`), y la lectura de aportes aprobada por UI-12. La lógica y los destinos preexistentes permanecen disponibles.

**Recomendación y prueba sugerida.** Conservar el diseño de los vacíos y restituir las acciones de la base, o registrar la excepción de alcance de D-19 frente a UI-13. Con listas vacías, fijar en pruebas de widget las acciones que deben estar disponibles, su destino o callback, y la permanencia del acceso original a la vinculación.

### H-10 · El asiento sin Bs histórico atribuye mal un equivalente defensivo

**Evidencia y escenario.** `cofre_dto.dart:57` admite `montoBsCts` ausente. Con esa entrada y una tasa de vista vigente, `cofre_screen.dart:294–297` compone un valor referencial mediante esa tasa, bajo la columna «US$ / Bs al aportar» de `:252`. El símbolo «≈» indica estimación, pero falta su fuente y fecha. Se puede reproducir con un aporte de $10,00 de un mes anterior, `montoBsCts: null` y una tasa actual de Bs 500,00/USD. El resultado mostraría «≈ Bs 5.000,00» en la columna histórica. El recorrido con el contrato y los datos actuales entrega los Bs del ledger y funciona correctamente (por ejemplo `fake_api.dart:919–925`).

**Recomendación y prueba sugerida.** Ante un Bs histórico ausente, mostrar «Bs al aportar no disponible», o identificar el equivalente como vigente con su fecha en la propia fila. Probar `montoBsCts` nulo, preservando como control una fila con Bs histórico distinto de su equivalente actual.

### H-11 · La selección de «Pasar página» depende del sistema anfitrión del navegador

**Evidencia y escenario.** El mapa no tiene una rama `kIsWeb`. El SDK traduce el sistema del navegador a `TargetPlatform`. La web en Windows o Linux selecciona `PasarPagina`. La web en macOS selecciona Cupertino. Este comportamiento cumple el mapa literal de E-1 y acota el anuncio general de «web de escritorio» del cierre §6.

**Recomendación y prueba sugerida.** Precisar en el texto qué sistemas anfitriones web reciben la animación o acordar cobertura web independiente del anfitrión. Si se quiere fijar una matriz web, probarla en navegador, incluyendo macOS y Windows/Linux, y mantener la prueba del gesto nativo.

### H-08 · Comisión hipotética del rechazo en demo

**Evidencia y escenario.** Con una respuesta de rechazo de FakeApi con comisión positiva, el talón muestra el valor hipotético y «No se cobró». El residual R0-4b permanece bajo UI-13.

**Recomendación y prueba sugerida.** Mantenerlo registrado para el ciclo que autorice tocar FakeApi. En ese ciclo comprobar comisión cero del payload de rechazo y reverso, y su presentación.

## Invariantes verificados y condiciones de cierre

- Las conversiones monetarias revisadas conservan céntimos enteros y HALF_UP mediante `dinero.dart:51–70` y la convención es-VE. Las fracciones de dibujo sirven a gráficos y animaciones. Cofre muestra una sola estampa de compromiso (`cofre_screen.dart:73–76`), el colchón usa contorno en tinta (`libreta.dart:835–852`) y la confirmación de romper el sello mantiene el tono de compromiso y la pérdida del multiplicador.
- Los pares revisados de meta, cuota, sello y Espejo se presentan con su origen y fecha alcanzable según los datos disponibles. Se mantienen el aviso en el resumen del Espejo y los avisos de Espejo e IA (`cofre_screen.dart:353`, `espejo_screen.dart:208`, `asistente_screen.dart:106, :276`). El estado `EN_VERIFICACION` figura como «En proceso» (`resultado_pago.dart:213, :276`). Los botones estándar y el selector revisado conservan la forma de píldora (`app_theme.dart:335–453`, `login_screen.dart:505–528`).
- Para aprobar el diff acumulado, cerrar H-09 mediante restauración o aclaración expresa del alcance de UI-13. Registrar H-10 y los residuales en el cierre según el flujo de auditoría. La ejecución independiente sigue pendiente por la restricción del entorno descrita arriba.


# Ronda 3

**Paquete** Ahorra+ · `2026-11-27-ui-libreta`  
**Fecha** 27 de noviembre de 2026  
**Veredicto** **RECHAZADO** · 1 ALTO, 3 MEDIO y 1 BAJO nuevos en la revisión acumulada.

H-09, H-10 y la atribución de la fecha de la cuota en Detalle quedan cerrados. El diff acumulado incorpora una entrada nueva al detalle desde «Ver los N asientos», fuera de la lectura autorizada en UI-12. Quedan además cambios en las consultas disparadas por interacciones existentes, un segundo foco en el resumen del Espejo y una equivalencia de retiro sin fecha. Confianza alta en los hallazgos estáticos y reducida para la ejecución de widgets y gestos.

## Alcance y contexto leído

- Rama `s3-entrega`, HEAD `34a940c`. Comparación de `b36bd99` con el árbol de trabajo de `mobile/ahorra_mas_app`, incluidas las 26 rutas Dart de producción modificadas y `test/widget/libreta_r3_test.dart`, que está sin seguimiento. Se examinó el diff documental de README. El encargo de backend R-02 se excluyó.
- `AGENTS.md` §§0, 2, 3 y 5, `CLAUDE.md` §§4 y 7, `README.md`, `PRODUCT.md`, `DESIGN.md`, `docs/arquitectura.md` §§4–5 y los contratos API y de simuladores para BCV, cuota, ledger, Espejo, pagos y saldo rápido. En `Documentos/`, extractos del concepto y de OpenAPI sobre BCV, Ruta del día y aportes. C4, E-R y certificación quedan fuera del examen visual.
- `2026-11-27-ui-decisiones.md`, en especial UI-10 a UI-14, plan de Libreta, rondas 1 y 2 de Codex, cierre del Líder §§5–8 y entrega de Libreta §9 con `libreta-r3/verificacion.txt`. Se consultó la entrega anterior para atribuir las lecturas de tasa. Se preservó la independencia respecto del informe de Auditor-Claude.
- Se abrieron las implementaciones de base y actuales de las pantallas, widgets, callbacks y sus vecinos de presentación, además de los providers, repositorios y modelos del cliente pertinentes. Las rutas Dart de esta ronda son relativas a `mobile/ahorra_mas_app/`. En la tabla, B identifica la línea del mismo archivo en `b36bd99`.

## Hallazgos

| ID | Severidad | Regla | Evidencia principal | Hallazgo |
|---|---|---|---|---|
| H-12 | **ALTO** | UI-13 y alcance de UI-12 | `lib/features/cofre/presentation/cofre_screen.dart:256–259` | «Ver los N asientos» introduce un botón de navegación. |
| H-13 | **MEDIO** | UI-13 | `cofre_screen.dart:32, :49–54`, `cuenta_screen.dart:69, :85–87`, `pagar_screen.dart:29, :34–38`, `ajustes_screen.dart:106` | Se amplían los efectos de abrir y refrescar pantallas y de avanzar el reloj demo. |
| H-14 | **MEDIO** | UI-13 | `cofre_screen.dart:330–336`, `lib/core/widgets/libreta.dart:67–70, :289–290` | El Espejo tiene dos controles enfocados por teclado para la misma acción. |
| H-15 | **MEDIO** | Dos Monedas, R-07 | `meta_detalle_screen.dart:87–101`, `lib/core/widgets/step_up.dart:126` | El PIN de retiro incluye un equivalente BCV sin fecha ni rótulo. |
| H-16 | **BAJO** | UI-14 y consistencia documental | `DESIGN.md:334` | La guía sigue prescribiendo una acción para cada vacío. |

### H-12 · Nuevo acceso «Ver los N asientos»

**Evidencia y escenario.** Con seis o más aportes, el folio nuevo muestra un `TextButton` que ejecuta `push('/cofre/meta/${meta.idMeta}')`. En la base se abría la meta tocando su tarjeta destacada o la de «Mis metas» (B149 y B107). El folio y el botón carecen de equivalente. UI-12 aprueba mostrar asientos con el GET existente. El plan §3.4 describe la lectura, los cinco renglones y el reintento de esa consulta. El cierre §3 CL-17 considera aceptable el vínculo por reutilizar el destino. La decisión registrada del usuario autoriza la lectura, mientras UI-13 preserva las interacciones de la base. Además, con 31 aportes el destino ofrece un máximo de 30 filas por `lista.take(30)` en `meta_detalle_screen.dart:518`, aunque el botón anuncia 31.

**Recomendación y prueba sugerida.** Dejar los cinco asientos y la recuperación del GET dentro del folio y conservar el acceso al detalle por la tarjeta original. Probar con cinco y seis aportes que la lectura funciona y que la tarjeta abre el detalle sin crear un segundo acceso. Si el usuario amplía UI-12 para incluir navegación desde el folio, verificar también el caso de más de 30 y ajustar la promesa del botón a lo que muestra el destino.

### H-13 · Consultas nuevas desde interacciones existentes

**Evidencia y escenario.** En `b36bd99` la única pantalla que observa `tasaHoyProvider` es Crear meta (B103). Ahora también lo observan Cofre, Cuenta, Pagar, Detalle de meta, el flujo de pago y el comprobante. Las observaciones pueden iniciar `GET /tasas/hoy` al abrir esas vistas. Arrastrar para refrescar Cofre, Cuenta o Pagar invalida además ese provider. Avanzar el reloj demo lo invalida en Ajustes. En la base los mismos callbacks actualizaban sus datos originales. La navegación, la operación y el provider en sí se conservan. La entrega anterior documenta las lecturas para equivalencias y el permiso del Líder para invalidar al avanzar el reloj (§ de correcciones, E-6). UI-03 fija la tasa para presentar el USD en pagos y UI-12 identifica la lectura excepcional de aportes. El delta de consultas del diff acumulado existe también fuera del flujo de pago. La fuente se verifica en `consolidacion_providers.dart:18–19` y `http_consolidacion_repository.dart:52`. Riverpod puede compartir una lectura activa entre vistas.

**Recomendación y prueba sugerida.** Reconciliar con el alcance del usuario las lecturas nuevas y su actualización por gesto o por reloj. Para cada vista, verificar qué dato de tasa fechada ya está disponible y limitar el cambio al comportamiento autorizado. Probar con un repositorio espía apertura en frío, refresco y avance de reloj con Pagar montado. Afirmar qué GET se emite y la fecha que se muestra. Mantener pruebas de equivalencia y degradación cuando falte la tasa.

### H-14 · Doble foco para abrir el Espejo

**Evidencia y escenario.** En la base B212, la lámina tenía un único `InkWell`. En la ronda 3 el `InkWell` de la lámina cubre todo el cuerpo y el encabezado añade otro `InkWell`, ambos con `abrir`. Para toque, ambos caminos llegan al mismo destino y la prueba E-2 cubre una sola navegación por toque. Con teclado, cada `InkWell` habilitado monta su propio `Focus` con `canRequestFocus` verdadero por defecto (SDK instalado, `material/ink_well.dart:758, :1333–1335, :1388–1393`). Al recorrer el Cofre con Tab, el resumen y su encabezado tienen entradas de foco separadas que abren la misma ruta. Es una diferencia de interacción respecto de la base.

**Recomendación y prueba sugerida.** Conservar el chevron como parte visual del encabezado y exponer una única acción en toda la lámina. Completar `libreta_r2_test.dart:184–205` con Tab y activación por teclado, una parada para el Espejo y una sola navegación. Conservar los casos de toque en título y cuerpo.

### H-15 · La confirmación por PIN del retiro pierde el contexto de la equivalencia

**Evidencia y escenario.** En la base, el motivo del PIN se componía en USD (B84). El nuevo diálogo de monto sí rotula la tasa en el equivalente que escribe la persona. Al aceptar y abrir el PIN, `_retirar` genera otro texto mediante `Equivalencia.bsDeUsd` con `rotular` desactivado por defecto. `step_up.dart:126` muestra ese motivo en la hoja, sin una tasa asociada. Con una tasa BCV publicada el 26 nov y un retiro el 27 nov, la hoja muestra «Retirar $10,00 (≈ Bs …)» y el mensaje de éxito reutiliza el mismo equivalente sin atribución. El monto entero del retiro se mantiene en USD en la solicitud.

**Recomendación y prueba sugerida.** Pasar `fechaTasa: tasa?.fecha` y activar `rotular` al formar el equivalente que se comparte entre la hoja y el mensaje. Probar una publicación anterior al retiro y el fallback sin tasa. Afirmar en la hoja PIN que el equivalente y la fecha aparecen juntos y que el servicio recibe los mismos céntimos USD.

### H-16 · La guía de vacíos todavía prescribe una acción

**Evidencia y escenario.** `DESIGN.md:334` enumera una acción útil como parte del estado vacío. UI-14 define los cuatro casos como informativos y el código los restaura así. Una implementación posterior que siga solo esa línea de la guía puede reintroducir las acciones retiradas.

**Recomendación y prueba sugerida.** Documentar que se muestra una acción en un vacío cuando el flujo ya la tiene autorizada y que los cuatro casos de UI-14 son informativos. Las pruebas de `libreta_r3_test.dart:77–141` ya fijan la conducta en ejecución.

## UI-13 · Inventario de callbacks del diff acumulado

Se compararon las expresiones y sus contenedores en ambas versiones. La tabla incluye callbacks desplazados por el rediseño y controles existentes que ayudan a comprobar paridad. Los callbacks de renderizado de fixtures y capturas pertenecen a pruebas.

| Área y archivo bajo `lib/` | Callback actual y equivalente en la base |
|---|---|
| Barra inferior · `app/shell.dart` | `:26` → B25. `onDestinationSelected` conserva `goBranch` con el mismo índice y `initialLocation`. |
| Componentes · `core/widgets/comunes.dart` | `:33, :133` → B31, B57. Delegación y botón de reintento. `:400, :408` → B209, B214. Cancelar y confirmar devuelven los mismos valores. `:193` incorpora el botón opcional `alAccionar`, sin equivalente en base. La búsqueda de llamadas a `EstadoVacio` en producción no encontró ninguna que suministre ese argumento. |
| Componentes · `core/widgets/libreta.dart` | `:65, :70, :81` corresponden al `onTap` de `Lamina` B44 en estilos nuevo, folio y normal. El estilo recibo de Pago recibe callback nulo. `:290` introduce el callback genérico del encabezado, usado por el Espejo, H-14. `:482` introduce el de `Asiento`. Su uso navegable `grafico_posicion.dart:539` sustituye el `InkWell` de la misma fila B497. `:610` → B158 conserva la delegación interna de tap. |
| Campo y PIN · `core/widgets/dinero_widgets.dart`, `core/widgets/teclado_pin.dart` | Campo `:215` → B72, conserva parseo y `alCambiar`. El listener nuevo renderiza una equivalencia. Teclado `:65, :90, :122` → B46, B65, B93. Dígitos, borrado y condición de habilitación iguales. |
| Login · `features/auth/presentation/login_screen.dart` | `:162` → B161, PopScope. `:240–244, :519, :549–550` → B261–265, B564, B594–595, selección V/E, escritura y envío. `:253, :268, :320, :362, :366` → B270, B294, B339, B373, B377, continuar, registro, volver, PIN y entrar. `:682` → B724, despliegue «Mis bancos» y consulta condicional de saldo rápido. |
| Cofre · `features/cofre/presentation/cofre_screen.dart` | `:39, :62, :64, :118, :158, :207, :386` → B33, B55, B57, B107, B149, B192, B261. Crear, reintentar y abrir meta o racha. `:49–54` → B43–48, refresco ampliado con BCV, H-13. `:229, :237` agregan lectura y reintento del GET de UI-12. `:258` agrega «Ver los N asientos», H-12. `:324, :332` → B212, apertura del cuerpo del Espejo. `:336` añade el control anidado, H-14. |
| Crear meta · `features/cofre/presentation/crear_meta_screen.dart` | `:65, :95, :129, :153, :162, :184, :211` → B64, B91, B125, B149, B158, B169, B196. Selector de fecha, navegación tras crear, categoría, monto, frecuencia y envío conservan su acción. |
| Espejo y Racha · `features/cofre/presentation/espejo_screen.dart`, `racha_screen.dart` | Espejo `:50, :56, :65, :73` → B51, B57, B66, B74. Refresco, mes anterior, siguiente y reintento. Racha `:26, :29` → B26, B29. Refresco y reintento. |
| Detalle de meta · `features/cofre/presentation/meta_detalle_screen.dart` | `:166, :183, :195, :198, :214, :219, :238, :246, :254, :258` → B159, B174, B186, B189, B199, B204, B219, B227, B235, B239. Salida al cancelar, menú de estado, refresco, reintento, cuota, cuenta, aportar, retirar, sellar/romper y crear regla. `:346, :405, :433, :462, :481–484, :507, :590–593, :654, :678, :700, :716` → B326, B381, B411, B441, B461–464, B487, B559–562, B623, B647, B669, B685. Selector, botones de sello, reglas y aportes, validación de monto y editor de reglas. Los manejadores de monto incorporan datos BCV para presentación (`:68, :79, :87, :113, :176`). Se mantienen los argumentos monetarios del repositorio. H-13 y H-15. |
| Widgets de Cofre · `features/cofre/presentation/widgets/boton_apartar.dart`, `cofre_widgets.dart` | Botón `:60` → B59. Widgets `:104, :236, :429` → B96, B151, B265. Acciones de apartar, meta y racha. Cambia su contenedor visual. |
| Inicio y vínculos · `features/consolidacion/presentation/home_screen.dart`, `consentimientos_screen.dart` | Inicio `:94, :102, :109, :198, :466, :507, :536` → B82, B90, B97, B207, B455, B489, B512. Notificaciones, refresco, reintento, ocultar, «y N más», «Gestionar vínculos» y vinculación. `:392, :413` → B410, una llamada al mismo detalle para cada rama mutuamente excluyente, Ruta cumplida y pendiente. Vínculos `:55, :60, :63, :107` → B44, B49, B52, B80. FAB, refresco, reintento y revocación. La lámina vacía carece de callback. |
| Dona y cuentas · `features/consolidacion/presentation/widgets/grafico_posicion.dart`, `cuenta_screen.dart` | Dona `:140, :157, :267–271, :384, :428, :539` conservan selección y cierre de porción (B134, B151, `touchCallback` de B), cerrar ficha (B366) y abrir cuenta desde ficha o fila con el mismo `extra` (B407 y B497). Cuenta `:51–52, :79, :124` → B32–33, B58, B86. Renombrar, cancelar/guardar y reintentar movimientos. `:85–87` → B64, refresco ampliado con BCV, H-13. |
| Notificaciones · `features/notificaciones/presentation/notificaciones_screen.dart` | `:31, :34, :57–62` → B31, B34, B48–53. Refrescar, reintentar y marcar leída conservados. |
| Pagar · `features/pagos/presentation/pagar_screen.dart` | `:34–38` → B28–32, refresco ampliado con BCV, H-13. `:65, :79, :89, :102, :221` → B41, B56, B66, B75, B179. Reintentos y navegación a nuevo pago o historial con el mismo `extra`. El vacío de tarjetas queda informativo. |
| Flujo TDC · `features/pagos/presentation/pago_tdc_flow_screen.dart` | `:144, :169, :179, :220, :252, :265, :272, :288, :309, :314, :341, :346, :406, :452, :468` → B130, B154, B164, B203, B218, B231, B238, B250, B271, B276, B302, B307, B345, B373, B385. Resultado, avance/retroceso del paso, selección de tarjeta y cuenta, reintentos, atajos de monto, invalidación de cotización al editar, consulta, cotización, confirmación y pago. `:230` incorpora `selectedItemBuilder` para renderizar el elemento seleccionado; entrega el mismo identificador a `onChanged`. `:103, :163, :477, :490` añaden la lectura de BCV, H-13. |
| Comprobante · `features/pagos/presentation/resultado_pago.dart` | `:54, :62–66, :184, :192` → B49, B55–59, B135, B143. Reintento, actualización y «Listo» a `/pagar`; `:48` inicia la lectura de BCV, H-13. |
| Puntos · `features/puntos/presentation/puntos_screen.dart` | `:31, :123, :198, :201, :215, :235, :253` → B31, B122, B186, B189, B203, B223, B241. Reintentos, copiar, cerrar y canjear. El controlador y las tres pestañas originales siguen en `:20–40`. Sin atajo de Cofre ni de Recompensas en los vacíos. |
| Más, Ajustes e IA · `features/perfil/presentation/mas_screen.dart`, `ajustes_screen.dart`, `features/asistente/presentation/asistente_screen.dart` | Más `:39, :78` → B39, B78. Cerrar sesión y abrir ruta. Ajustes `:73, :147, :155, :160, :167` → B73, B146, B154, B159, B166. Mismo diálogo, saldo rápido, revocación, salida y reloj. El reloj añade invalidación de BCV en `:106`, H-13. IA `:124, :136, :148, :152, :163, :168, :176, :183, :302, :314` → B124, B136, B148, B152, B163, B168, B176, B183, B301, B313. Selecciones, evaluación, decisión y reintento. |

En transiciones, `app_theme.dart:462–473` mantiene los builders nativos de Android, iOS y macOS. Donde aplica «Pasar página» cambia la animación. Los callbacks del router y los manejadores de pago e idempotencia se mantuvieron en sus archivos de base. Sigue vigente H-11, sobre la selección del builder por plataforma anfitriona del navegador.

## Cierres e invariantes verificados

- **H-09 cerrado.** Pagar `:65–72` coincide funcionalmente con B39–50. Movimientos y Mis canjes `puntos_screen.dart:123–135, :253–264` corresponden a B122–126 y B241–246. Vínculos `consentimientos_screen.dart:55, :69–77` conserva el FAB de B44 y el carácter informativo de B56–60. «Gestionar vínculos» de Inicio conserva su `push` (`:507` → B489). Los tests de ronda 3 `:77–141` cubren cada vacío y los accesos originales mediante Inicio, FAB, pestaña Recompensas y barra Cofre. Inspección directa de las capturas entregadas 24–27 confirma cajas informativas y el FAB «Vincular».
- **H-10 cerrado.** `cofre_screen.dart:253, :281, :291–302` conserva USD, el Bs histórico si existe y el texto literal «Bs al aportar no disponible» si falta. El asiento carece de referencia al provider de tasa. `libreta_r3_test.dart:201–246` usa $10,00 con Bs nulo y otra fila con Bs 3.000,00, distinto del equivalente vigente. La captura 28 confirma ambos resultados.
- **Detalle y aserciones.** `meta_detalle_screen.dart:284, :302–313` identifica la tasa fijada para la cuota. `cofre_widgets.dart:87–93` reserva «Cuota del …» para el período. La reescritura de `cofre_ui_test.dart:263–267` exige ese origen y la fecha como período, rechaza el patrón previo y conserva la aserción exacta sobre el equivalente del diálogo fechado. La expectativa del período usa la fecha de la tasa en la fixture demo porque ambas coinciden allí. `:428–433` exige el valor formateado de la tasa en el widget específico del acumulado y toma la fecha de `cuotaHoy.fecha`. `libreta_r3_test.dart:145–197` añade el caso discriminante del 24 nov con tasa de cuota de 490,00 y tasa vigente distinta. La captura 06 confirma la separación de ambos rótulos. Las aserciones reescritas conservan el chequeo de intención y el caso nuevo comprueba que pueden divergir.
- **Dinero y es-VE.** El diff mantiene `Dinero`, los céntimos enteros, `valorBsX10000` y HALF_UP (`dinero.dart:13–16, :51–70`). Las fracciones de progreso, porcentajes gráficos y animaciones sirven al dibujo. Las conversiones nuevas de presentación usan los helpers enteros. No hay cambios de contrato en los archivos del cliente revisados.
- **Dos Monedas.** Tasa y fecha de publicación para equivalencias vigentes en Inicio, Pagar, Cuenta y los pasos revisados de pago y comprobante. La cuota usa el valor fijado y su fecha de período rotulada aparte. En Espejo, la equivalencia se liga a la fecha de cierre. El saldo rápido, cuyo contrato §1.6 aporta ambos saldos y fecha de actualización, carece de fecha de tasa desde la base. Queda H-15 en retiro.
- **Un Sello, color y avisos.** Cofre asigna la estampa de compromiso a la meta destacada (`cofre_screen.dart:73–76, :152–158`). Detalle muestra una sola estampa (`meta_detalle_screen.dart:395`). Colchón en tinta y contorno punteado (`libreta.dart:835–852`), retiro en gris y rotura con tono de compromiso (`meta_detalle_screen.dart:132–138`). Avisos en Espejo e IA (`espejo_screen.dart:208`, `asistente_screen.dart:106, :276`). `EN_VERIFICACION` sigue en «En proceso» (`resultado_pago.dart:213`). Botones estándar, FAB extendido e indicador con forma de píldora en `app_theme.dart:338, :401–452, :509`; selector V/E en `login_screen.dart:505–528`.
- **Residuales previos.** H-08 (BAJO), comisión hipotética de FakeApi en rechazo, y H-11 (INFO), transición web dependiente del anfitrión, siguen registrados. `README.md:103` consigna la cifra de la evidencia entregada. La entrega propone diferir H2-02 sobre el ajuste de texto a 1,3×.

## Evidencia ejecutada y NO EJECUTADO

| Comando o comprobación | Resultado independiente |
|---|---|
| `git branch --show-current`, `git rev-parse --short HEAD`, `git status --short -- mobile README.md`, `git ls-files --others --exclude-standard -- mobile` | `s3-entrega`, `34a940c`, cambios de ronda 3 y `libreta_r3_test.dart` sin seguimiento. |
| `git -c core.safecrlf=false diff --check b36bd99 -- mobile README.md` | Código 0, sin salida. |
| `git -c core.safecrlf=false diff --no-ext-diff -U0 b36bd99 -- mobile/ahorra_mas_app/lib` y comparación de archivos con `git show b36bd99:<ruta>` | 26 rutas Dart de producción. Inventario de la sección UI-13. |
| `git diff --name-only b36bd99 -- <rutas protegidas del cliente y los dos contratos>` | Vacío en router, FakeApi, DI, providers, `domain/`, `data/`, `core/money/`, `pubspec.*` y los contratos. |
| Inspección de PNG de la entrega de ronda 3 | Verificadas visualmente 06, 24, 25, 26, 27 y 28 en claro. |
| Copia aislada por `robocopy` de la app actual a `%TEMP%` | Código 1 de copia exitosa. Incluyó el test nuevo y excluyó caché de compilación. |

**NO EJECUTADO** de forma efectiva: `flutter analyze` y `flutter test`. En la copia temporal, `dart.exe flutter_tools.snapshot --no-version-check pub get --offline` con el SDK instalado terminó con código 1 por acceso denegado a `bin\cache\lockfile`. En el SDK temporal, `pub get --offline` terminó con código 1 por `CreateFile failed 5` al lanzar Dart. Con la configuración de paquetes existente replicada en la copia, las invocaciones `dart.exe flutter_tools.snapshot --no-version-check analyze --no-pub` y `dart.exe flutter_tools.snapshot --no-version-check test --no-pub --reporter expanded` terminaron con código 1 antes de analizar o correr pruebas. El sandbox impidió lanzar respectivamente `dart language-server` y `vswhere.exe`. `dart.exe analyze` también terminó con código 1 al lanzar `dartaotruntime.exe`. No se ejecutaron capturas propias ni gestos en dispositivo.

La mesa reporta, por separado, análisis sin incidencias, **195 pruebas aprobadas y una omitida** (`+195 ~1`), cinco pruebas de ronda 3 aprobadas y 17 pruebas de capturas bajo demanda aprobadas. Las capturas se omiten por configuración en `dart_test.yaml:5–7`. Backend, simuladores, OE4 y E2E quedaron fuera del encargo.

## Condiciones para aprobar

Cerrar H-12 con paridad de navegación o autorización expresa. Resolver los efectos de consulta y foco de H-13/H-14 y fechar la equivalencia de retiro de H-15. Reauditar el diff corregido con los escenarios indicados y ejecutar la suite en un entorno Flutter habilitado.

**Resumen** H-09, H-10 y el rótulo de fecha del Detalle quedan cerrados. El acceso nuevo desde Asientos sigue bloqueando UI-13. **RECHAZADO.**

# Ronda 4

**Paquete** Ahorra+ · 2026-11-27-ui-libreta  
**Fecha** 28 de noviembre de 2026  
**Veredicto** **RECHAZADO** · 0 CRÍTICO, 0 ALTO, 2 MEDIO y 1 BAJO nuevos.

Las correcciones de asientos, Racha, Espejo, retiro, Ruta cumplida y selector V/E cumplen en código. E-17 fija los escenarios de lectura de tasa pedidos. El rechazo se debe a dos pendientes de E-22 y UI-13. El inventario deja pasar cambios de gesto, rol o destino, y REN-3 acepta que el selector de cuenta se anuncie después de toda la información de la cuota, empezando por «Pendiente».

## Alcance y contexto leído

- Rama s3-entrega, HEAD 34a940c. Base b36bd99. Se revisó el árbol de trabajo de mobile/ahorra_mas_app, incluidas las 26 rutas Dart de producción con diff acumulado y las pruebas sin seguimiento. Para atribuir E-13…E-22 se contrastó también el diff contra HEAD. El otro paquete de backend y R-02 quedó fuera del alcance.
- AGENTS.md §§0, 2, 3 y 5, CLAUDE.md §§4 y 7, README.md, PRODUCT.md, DESIGN.md, arquitectura §4–5 y los contratos API y de simuladores en BCV, Cofre, consolidación y pagos. En Documentos se consultaron los extractos pertinentes del concepto y de OpenAPI. Los modelos C4/E-R y el plan de certificación quedaron fuera del examen de presentación.
- Decisiones UI-03, UI-10, UI-12, UI-13 y UI-14, plan de Libreta, rondas 1–3 de Codex, cierre §9 con los grupos I-01…I-59, cambios §10 y sus evidencias de verificación, mutación e inventario. Se preservó la independencia de la auditoría.
- Las rutas Dart de las tablas parten de mobile/ahorra_mas_app. El prefijo B indica una línea del mismo archivo en b36bd99.

## Evidencia ejecutada

| Comando o comprobación | Resultado independiente |
|---|---|
| git rev-parse --short HEAD, git diff --name-only b36bd99 -- mobile/ahorra_mas_app/lib y git ls-files --others --exclude-standard -- mobile/ahorra_mas_app | HEAD 34a940c, 26 rutas Dart de producción con diff y 6 archivos de prueba o soporte sin seguimiento. |
| git -c core.safecrlf=false diff --check b36bd99 -- mobile DESIGN.md README.md | Código 0, sin salida. El diff móvil en router, FakeApi, DI, archivos de providers, dominio, datos, dinero y pubspec quedó vacío. |
| git archive --format=zip --output=<temporal>/base.zip b36bd99 mobile/ahorra_mas_app y Expand-Archive | Base extraída para la prueba de procedencia. Copia separada del árbol actual con robocopy. Se comparó por SHA-256 el contenido de 233 archivos de la app actual con su copia. Cero diferencias. |
| python -X utf8 - con comparación en memoria de los multiconjuntos de inventario_base.dart, inventario-b36bd99.txt e inventario-actual.txt | Coincidencia exacta del fixture con la salida base entregada, en los 29 estados. 275 entradas de base y 276 actuales. Las diferencias registradas son ocho sustituciones de rótulo en seis estados y la entrada de reintento. Un añadido de prueba y una supresión de prueba en los datos recolectados dieron respectivamente una entrada sobrante y una faltante. Esta comprobación compara los datos entregados. |
| dart.exe flutter_tools.snapshot --version, con el SDK instalado | Código 1. Acceso denegado a bin/cache/lockfile. |
| dart.exe flutter_tools.snapshot --no-version-check analyze --no-pub, en la copia con SDK temporal | Código 1. CreateFile failed 5 al iniciar dart language-server. |
| dart.exe flutter_tools.snapshot --no-version-check test --no-pub --reporter expanded, en la copia actual | Código 1. CreateFile failed 5 al iniciar vswhere.exe. |
| dart.exe flutter_tools.snapshot --no-version-check test --no-pub --reporter expanded test/widget/inventario_interacciones_test.dart --dart-define=INVENTARIO_SALIDA=<temporal>/base.txt, en el archivo extraído de b36bd99 | Código 1. Mismo bloqueo de vswhere.exe antes de ejecutar el recolector. |

**NO EJECUTADO** por Codex. Análisis Flutter efectivo, suite de widgets, regeneración de la línea base, mutaciones de widgets, capturas propias y verificación con lector de pantalla o dispositivos. Los fallos de arranque reducen la confianza de ejecución. La mesa reporta análisis limpio, **216 pruebas aprobadas y una omitida** (+216 ~1), nueve pruebas de E-22 y mutaciones M-R4-2/3/4/5/6 que fallan ante regresiones concretas. La atribución de estos resultados es de la mesa. Backend, simuladores, OE4 y E2E quedaron fuera del alcance.

## Lo verificado

| Corrección | Evidencia en código y prueba revisada |
|---|---|
| **E-13 · H3-01 cerrado** | cofre_widgets.dart:412–445 envuelve encabezado, multiplicador y línea de colchones en un InkWell, como B262–292. cofre_screen.dart:207–208 mantiene la FranjaDias fuera del gesto y abre /cofre/racha. libreta_r4_test.dart:113–140 cubre los tres toques, una apertura y ausencia de navegación al tocar la franja. |
| **E-14 · H-12 cerrado** | cofre_screen.dart:229–274 observa aportes, muestra hasta cinco y deja «Los 5 más recientes de N asientos» como Text. El detalle se abre desde las tarjetas en :118 y :158, equivalentes a B107 y B149. El único gesto del folio es Reintentar en error (:237), que invalida el mismo aportesProvider para la misma meta. cofre_providers.dart:15–16 y http_cofre_repository.dart:61–62 lo conectan con el GET de UI-12. libreta_r4_test.dart:147–184 cubre 5, 6 y error, incluye el contador de reintento y la tarjeta destacada. |
| **E-15 · H-14 cerrado** | cofre_screen.dart:328–343 conserva el único Lamina(onTap: abrir) para /cofre/espejo, equivalente a B211–232. libreta.dart:254, :289–290 distingue chevron visual de callback. libreta_r4_test.dart:189–227 exige un gesto, un nodo con tap, entrada y salida con Tab y una sola apertura con Enter. |
| **E-16 · H-15 cerrado** | meta_detalle_screen.dart:87–103 comparte el equivalente con fechaTasa y rotular: true entre hoja PIN y mensaje. El monto enviado sigue en céntimos USD. libreta_r4_test.dart:258–282 cubre tasa publicada el día anterior, ausencia de tasa y reducción de 1.000 céntimos en ambos casos. |
| **E-17 · H-13, evidencia técnica cerrada** | lecturas_tasa_test.dart:92–188 fija 0 lecturas de tasa en Inicio y 1 al abrir Pagar en frío, +1 por refresco en Pagar/Cuenta/Cofre, 0 en Ajustes y +1 al volver al Cofre tras avanzar el reloj, con fecha 27 → 28 nov. Con el proveedor en error comprueba la degradación sin equivalencia y ejercita pagar, abrir historial, renombrar y apartar. consolidacion_providers.dart:18–19 y http_consolidacion_repository.dart:52 vinculan el espía con GET /tasas/hoy. En código se conservan las lecturas adicionales de presentación y las invalidaciones registradas en H-13. M-a sigue pendiente de ratificación en cierre §9.7. |
| **E-18 · H-16 cerrado** | DESIGN.md:334 coincide con UI-14. La precisión sobre web en :342 resuelve H-11 para los anfitriones enumerados. Véase H-19 para el mapa completo. |
| **E-19 · CL-36 verificado** | home_screen.dart:391–409 aplica minHeight: 48 dentro del InkWell de la Ruta cumplida y conserva go('/cofre/meta/…') de B410. libreta_r4_test.dart:286–320 carga la fuente real y comprueba altura, toque en texto y a 4 dp del borde. |
| **E-20 · CL-37 verificado** | login_screen.dart:505–528 conserva segmentos de 40 × 46 dp y acolchado de 3 dp de B545–585, mismo callback de selección y Semantics(button, selected). Radios 23/26 en píldora. libreta_r2_test.dart:355–381 verifica las dos áreas, radios y selección. |
| **E-21 · H3-03 verificado** | cofre_ui_test.dart:49–58 y :269–283 hacen divergir la fecha de tasa y la fecha de cuota. Se espera «Cuota del» con fecha de cuota y se descarta la fecha vigente en ese rótulo. El diálogo de aporte conserva la aserción de tasa vigente fechada. |

### E-22 · Línea base, lista blanca y renombres

El fixture conserva las 275 entradas de inventario-b36bd99.txt. El procedimiento documentado usa el mismo recolector instalado en un git archive de b36bd99. Su procedencia dinámica se apoya en la corrida de la mesa. En modo normal, inventario_interacciones_test.dart:108–146 aplica cada sustitución una vez y resta ambos multiconjuntos. Un nodo nuevo o perdido que produzca una entrada en esos estados hace fallar la comparación, incluso si su rótulo está repetido.

| Ajuste | Equivalencia revisada frente a b36bd99 |
|---|---|
| Lista blanca · cofre-asientos-error | Una sola entrada Reintentar\|tap+focus. En producción es la recuperación del GET de aportes de UI-12, sin navegación ni escritura. M-b figura pendiente de ratificación en el cierre §9.7. |
| REN-1 | Borrar conserva la tecla, el guard de habilitación y alBorrar (teclado_pin.dart:88–92 ↔ B63–67). El rótulo se añade al icono. El rol de botón de las once teclas es un delta adicional del mismo archivo y queda fuera de lo que comprueba el inventario. Véase H-17. |
| REN-2 | La acción corresponde a la misma Ruta en ambos estados, con el mismo idMeta. El agregado semántico de B incluía «Posición global» antes del texto de la Ruta. En la actualidad el nodo empieza por el texto propio de la Ruta. Véanse las dos salidas .detalle.txt :100–105 en pendiente. |
| REN-3 | Continúa el mismo DropdownButtonFormField y el mismo alCambiar. El rótulo efectivo pasa de identificar la cuenta a anteponer estado, montos, tasa y períodos de la cuota. H-18 documenta la diferencia para el lector de pantalla. |
| REN-4 | «Mínimo» y «Total» añaden equivalencia en USD. Los dos onPressed conservan el campo que escriben, el importe entero respectivo y la invalidación de la cotización (pago_tdc_flow_screen.dart:260–275 ↔ B227–240). |

### UI-13 · Barrido comparativo de los 59 grupos

Se contrastaron los callbacks y sus contenedores de la tabla de ronda 3 con el diff acumulado, la ronda actual y los grupos del Líder. El inventario de widgets y el barrido de código aportan evidencias distintas.

| Grupos | Equivalente en b36bd99 y diferencias identificadas |
|---|---|
| I-01…I-08 · Shell, tema, comunes, monto | Mismos goBranch, reintento, confirmación, SnackBar y parseo/autofocus. Los builders nativos se mantienen en Android/iOS/macOS. EstadoVacio permite un callback opcional sin llamadas de producción que lo activen. El oyente añadido al campo solo dibuja la equivalencia. |
| I-09…I-16 · Lámina, folio, asiento, PIN e IA | Los usos de Lamina y FilaLibro preservan sus callbacks. EncabezadoFolio conserva un callback opcional sin consumidores en producción. Asiento sustituye el InkWell de la fila de cuenta (grafico_posicion.dart:539 ↔ B497, I-51). La pulsación larga de MarcaDia conserva su Tooltip. Los dígitos y Borrar ejecutan los mismos manejadores. Se añade el rol semántico de botón al PIN. IA conserva selecciones, evaluación, decisión, historial y reintento. |
| I-17…I-24 · Ingreso | Mismos PopScope, continuar, registro, regreso, entrada, cambio V/E, edición y envío de cédula. «Mis bancos» conserva el despliegue y la consulta condicional de saldo rápido. El V/E conserva rol y selección. |
| I-25…I-35 · Cofre | Mismos crear, reintentar, MetaCard destacada/listada, Racha y Espejo. Se restauran el área de la Racha y el foco único del Espejo. I-32 añade lectura y reintento de UI-12. I-33 queda retirado. I-34 son filas informativas. I-26 añade invalidación de tasa al refresco. |
| I-36…I-43 · Crear, Espejo, Racha, Detalle | Mismos selector de fecha/categoría/frecuencia, crear y navegación posterior, meses, refrescos, reintentos, menú de estado, cuenta, aportar, retirar, reglas, sellar/romper y diálogos. I-40 cambia texto del retiro con tasa. I-41 observa BCV para presentación. I-42/43 conservan Apartar. REN-3 cambia la agrupación accesible del selector. |
| I-44…I-52 · Inicio, vínculos, cuenta, dona, avisos | Mismos destinos, extra e IDs para Ruta y Cuenta en el código actual, más FAB de vinculación, revocar, renombrar, gestionar vínculos, ocultar saldo, notificaciones y marcar leída. La dona conserva touchCallback, cierre y acceso a movimientos. I-46 añade invalidación de tasa a la actualización. I-49 cumple el mínimo de 48 dp. |
| I-53…I-59 · Pagar, TDC, comprobante, ajustes, puntos | Mismas acciones de tarjeta, historial, origen, importe, comisión, beneficiario, autorización, actualizar, terminar, saldo rápido, revocación, sesión, reloj, pestañas y canje. I-54…I-57 incorporan lecturas o invalidación BCV en los puntos registrados. El flujo conserva la selección y los importes del repositorio. Los cuatro vacíos de UI-14 se mantienen informativos y los accesos originales siguen en sus controles. |

**Invariantes.** Las equivalencias revisadas conservan céntimos, tasas escaladas, HALF_UP y formato es-VE (dinero.dart:13–16, :51–70). Los double del diff sirven a geometría, proporciones, tipografía o animación. Los equivalentes vigentes tienen rúbrica con fecha cuando el dato está disponible. La cuota separa su período de su tasa fijada. El Espejo identifica el cierre y los asientos conservan Bs del ledger o muestran «Bs al aportar no disponible». Cofre y Detalle limitan la estampa de compromiso y mantienen los tonos de colchón y rotura, como en cofre_screen.dart:73–76, meta_detalle_screen.dart:132–138, :397 y libreta.dart:848–864. Los avisos de simulación siguen en cofre_screen.dart:362, espejo_screen.dart:208 y asistente_screen.dart:106, :276. «En proceso» se conserva para EN_VERIFICACION en resultado_pago.dart:213. Los botones del tema son StadiumBorder y V/E cumple la forma de píldora. Se conservan los residuales ya documentados, entre ellos la comisión hipotética de demo H-08 y el ajuste de texto R-06.

## Hallazgos abiertos

| ID | Severidad | Regla | Evidencia principal | Hallazgo |
|---|---|---|---|---|
| H-17 | **MEDIO** | UI-13, E-22 §9.6, AGENTS.md §2 G | test/widget/recolector_semantico.dart:14–19, :42–49, :94–99 y test/widget/inventario_interacciones_test.dart:156–163, :183–206, :454–480 | La prueba deja fuera interacciones de puntero, roles semánticos y cambios de destino entre registros. |
| H-18 | **MEDIO** | UI-13, I-39, E-22 REN-3 | lib/features/cofre/presentation/meta_detalle_screen.dart:209–222, :335–348, test/widget/inventario_base.dart:20–23 y libreta-r4/inventario-actual.detalle.txt:132–134 | Se pierde la identificación directa de «Cuenta de origen del apartado» en el nodo accionable. |
| H-19 | **BAJO** | E-18 y coherencia de DESIGN.md | DESIGN.md:342, lib/core/theme/app_theme.dart:465–473 y test/widget/libreta_r2_test.dart:137–143 | La descripción de «Pasar página» omite Fuchsia, asignado y cubierto por el tema y su prueba. |

### H-17 · E-22 cubre el multiconjunto observado y deja vías de regresión

**Evidencia y reproducción estática.** El registro compara rótulos con cuatro acciones semánticas y foco. El rol button queda fuera. El PIN prueba una diferencia real que el registro no muestra: teclado_pin.dart:113–115 añade button: true a cada tecla y la base B81–97 usa Material e InkWell sin esa declaración. Si se añadiera a un vacío un GestureDetector con onTap y excludeFromSemantics: true, no añadiría tap al árbol ni una parada de foco. Ese vacío tampoco se ejercita por puntero en E-22. La sonda de áreas toma centros de RichText, pese a describir iconos, y para cuentas y metas exige únicamente el tipo de pantalla. Una fila que abriera el ID de otra cuenta válida seguiría mostrando una CuentaScreen. La ruta obtiene ese ID de la URL (router.dart:61–67), mientras la acción seguiría produciendo el mismo rótulo de inventario. El código actual usa el ID correcto (grafico_posicion.dart:539). Los contraejemplos son de cobertura y no se ejecutaron como mutaciones.

**Recomendación y test sugerido.** Extender la comprobación de estados prioritarios a gestos de puntero sin semántica, roles de controles y destinos exactos. Identificar cada meta y cuenta en la sonda y afirmar idMeta/idCuenta o la URI esperada, además de una sola navegación. Ejercitar el icono y un punto interior sin texto en los bloques seleccionados. Comprobar que fallen una acción nueva con semántica excluida en un vacío de UI-14 y un ID de cuenta cambiado por otro válido. Fijar el rol del PIN habilitado y ocupado y declarar explícitamente cualquier diferencia aceptada frente a la base.

### H-18 · REN-3 incorpora la tarjeta de cuota al nombre accesible de un selector

**Evidencia y reproducción.** En b36bd99, inventario-b36bd99.detalle.txt:131–134 registra «Cuenta de origen del apartado / Sin especificar» como nodo accionable independiente de «Apartar». En la entrega actual, inventario-actual.detalle.txt:132–134 registra en ese nodo «Pendiente / Hoy toca apartar … / Cuota del … / … periodos restantes / Cuenta de origen del apartado / Sin especificar». El Dropdown conserva su InputDecoration y callback. La diferencia está en la frontera semántica de la lámina compartida por el resumen y el selector. En una meta demo activa con cuota pendiente y cuenta sin especificar, el nombre del control queda precedido por los detalles de otra sección. REN-3 convierte esa agregación en el resultado esperado. El cambio del árbol está documentado en las salidas de la mesa. Su anuncio por lector físico queda sin ejecutar.

**Recomendación y test sugerido.** Separar semánticamente la información de la cuota del control de selección. En una meta activa con cuota, localizar el nodo de selección por «Cuenta de origen del apartado» y exigir que ese sea el comienzo de su nombre accesible, con la cuenta seleccionada y sin texto de cuota. Activar ese nodo y comprobar que abre el selector. Retirar REN-3 al recuperar la identificación.

### H-19 · El texto de «Pasar página» cubre menos plataformas que el tema

**Evidencia y reproducción.** DESIGN.md:342 limita la animación personalizada a Windows y Linux. El mapa de app_theme.dart:472 asigna PasarPagina a TargetPlatform.fuchsia. La prueba de libreta_r2_test.dart:143 exige esa asignación. Al consultar el builder para Fuchsia se obtiene la animación personalizada.

**Recomendación y test sugerido.** Precisar Fuchsia en la guía si se conserva el mapa actual. Si el alcance acordado se limita a Windows/Linux, alinear el mapa y la prueba con ese alcance, conservando los builders nativos verificados para Android e iOS. Fijar la matriz completa de plataforma y builder en la prueba existente.

## Condiciones para aprobar

Cerrar H-17 y H-18 y reauditar E-22 con la base regenerada y las mutaciones propuestas en un entorno que pueda ejecutar Flutter. Actualizar la guía de transición o registrar H-19 en el cierre. Mantener visibles las decisiones M-a y M-b pendientes según §9.7, junto con la evidencia de E-17 y del reintento acotado de UI-12.


# Ronda 5

**Paquete** Ahorra+ · 2026-11-27-ui-libreta

**Fecha** 28 de noviembre de 2026

**Veredicto** **APROBADO CON OBSERVACIONES** · H-17, H-18 y H-19 cerrados en el alcance de M-UI-01. Dos observaciones BAJO. Confianza de ejecución reducida por el bloqueo del sandbox.

## Alcance y contexto leído

- Rama `s3-entrega`, HEAD `34a940c`, árbol de trabajo y base `b36bd99`. Se revisaron las 26 rutas Dart de producción del diff acumulado de `mobile/`, los siete archivos de prueba o soporte sin seguimiento y los vecinos pertinentes. Las rutas Dart de este informe parten de `mobile/ahorra_mas_app/`.
- `AGENTS.md` (§§0, 2, 3 y 5), `CLAUDE.md` (§§4, 7 y 8), `README.md`, `PRODUCT.md`, `DESIGN.md`, `docs/arquitectura.md` (§§4–5), `docs/contrato-api.md` (BCV, Cofre, consolidación y pagos) y `docs/contrato-simuladores.md` (BCV). Se consultaron los extractos del concepto y de OpenAPI en `Documentos/` pertinentes a la presentación y las rutas. C4, E-R y el plan de certificación quedaron fuera de este alcance.
- `2026-11-27-ui-decisiones.md` (UI-01…UI-15, M-UI-01), plan de Libreta, Ronda 4 de este informe, cierre del Líder §§9.5–9.7, entrega `2026-11-27-ui-libreta-cambios.md` §11 y evidencias `libreta-r5/` (inventarios, generador, cabecera, script de mutación y salidas). La auditoría se mantuvo a ciegas. El otro paquete de backend quedó excluido.

## Evidencia ejecutada

| Comando o comprobación | Resultado de Codex |
|---|---|
| `git rev-parse --short HEAD` y `git -c core.safecrlf=false diff --check b36bd99 -- mobile DESIGN.md` | `34a940c`. El control de espacios terminó con código 0 y sin salida. |
| `git -c core.safecrlf=false diff --exit-code b36bd99 -- <rutas móviles de router, FakeApi, DI, dinero, utilidades, dominio, datos, providers y pubspec>` | Código 0, diff vacío. Las lecturas añadidas se identificaron en los consumidores de presentación. |
| `robocopy mobile/ahorra_mas_app <temporal>/actual/mobile/ahorra_mas_app /E /XD build .idea /NFL /NDL /NJH /NJS /NP` y `git archive --format=zip --output=<temporal>/base.zip b36bd99 mobile/ahorra_mas_app` seguido de `Expand-Archive` | Copias aisladas preparadas. Coincidieron los SHA-256 de 147 archivos de `lib/`, `test/`, `assets/` y configuración del árbol actual con su copia. |
| `python -I generar_base.py cabecera.dart <base-semántica.json> <base-gestos.json> <base-todos-los-gestos.json> <temporal>/inventario-regenerado.dart` | Los JSON se reconstruyeron de las tres salidas base archivadas. El generador produjo un archivo idéntico byte por byte al fixture Dart. Comparación por estado de las salidas archivadas. 31 estados, 292 entradas de semántica en base y 304 actuales. Coinciden las 24 ocurrencias de gestos ocultos y las 265 ocurrencias totales por tipo y callbacks. La procedencia dinámica del árbol base se comprobó mediante la evidencia de la mesa. |
| `dart.exe flutter_tools.snapshot --no-version-check analyze --no-pub` y `dart.exe flutter_tools.snapshot --no-version-check test --no-pub --reporter expanded` | Desde la copia actual y con el SDK instalado, ambos terminaron con código 1 al intentar escribir `bin/cache/libimobiledevice.stamp`. Con una copia del SDK y sus artefactos, ambos terminaron con código 1, `CreateFile failed 5`, al lanzar el subproceso `dart pub --suppress-analytics --directory …/packages/flutter_tools get --example`. |
| `dart.exe flutter_tools.snapshot --no-version-check test --no-pub --reporter expanded test/widget/inventario_interacciones_test.dart --dart-define=INVENTARIO_SALIDA=<temporal>/base-recolectada.txt` | Desde el archivo extraído de `b36bd99`, con los tres archivos del inventario, código 1 por el mismo bloqueo al lanzar `dart pub`. |

**NO EJECUTADO por Codex.** Análisis Flutter efectivo, suite de widgets, regeneración dinámica de la base y mutaciones de widgets por los bloqueos anteriores. TalkBack, VoiceOver, teclado físico y ejecución en dispositivo quedaron sin comprobar en esta sesión. Backend, simuladores, OE4 y E2E quedan fuera del alcance móvil. La mesa aporta análisis limpio, **219 pruebas aprobadas y 1 omitida** (`+219 ~1`), diez pruebas de E-22 tanto en el árbol base como en el actual y fallos de las diez mutaciones. Véanse `libreta-r5/verificacion.txt` y `libreta-r5/mutaciones.txt`. Estos son resultados de la mesa.

## Lo verificado

| Punto | Evidencia y resultado |
|---|---|
| **H-18 · Cerrado** | `meta_detalle_screen.dart:210–228` sitúa `RutaDelDiaCard` y `Semantics(container: true, child: _SelectorCuenta(...))` como hermanos. `:335–355` conserva el `DropdownButtonFormField`, sus opciones y `onChanged: alCambiar`. `:224–227` conserva la actualización de `_idCuentaOrigen` de la base. El wrapper únicamente introduce la frontera semántica. Las salidas `inventario-b36bd99.detalle.txt:134` y `inventario-actual.detalle.txt:135` coinciden en «Cuenta de origen del apartado / Sin especificar» con `tap+focus` y rol `button`. REN-3 se retiró. `libreta_r5_test.dart:64–105` exige un nodo separado, el prefijo correcto, ausencia del texto de cuota en ese nombre y una altura acotada al control. Toca la Ruta y exige que el menú se mantenga cerrado, luego activa el nodo y exige que se abra. M-R5-1 registra el regreso de «Pendiente» al quitar el wrapper. |
| **H-17 · Gestos · Cerrado para los contraejemplos de ronda 4** | `recolector_semantico.dart:153–164, :171–239, :259–299` identifica widgets activos creados en `lib/` mediante la ubicación de creación. `inventario_interacciones_test.dart:165–188` compara por estado dos multiconjuntos, gestos ocultos con su motivo y todos los gestos reconocidos por tipo y callbacks. Añadir `GestureDetector(excludeFromSemantics: true, onTap: …)` a un vacío, `Listener(onPointerUp: …)` o `GestureDetector(onDoubleTap: …)` añade una entrada y rompe E-22. La mesa registra esos fallos en M-R5-2…5. |
| **H-17 · Roles · Cerrado** | `recolector_semantico.dart:55–82, :117–134` captura rol junto a rótulo y acciones. `inventario_interacciones_test.dart:125–163, :502–514` aplica los pares declarados y prueba PIN habilitado y ocupado. Quitar `button`, quitar `enabled` o añadir el rol `link` al Espejo altera las entradas previstas y rompe E-22. Evidencia de la mesa M-R5-6…8. |
| **H-17 · Destinos y área de toque · Cerrado para los contraejemplos de ronda 4** | `inventario_interacciones_test.dart:192, :201–207, :231–295, :546–631` compara la URI de la pantalla instalada con el destino esperado y comprueba una única apertura. Sonda texto, iconos y un punto interior sin texto de los bloques principales. Las tarjetas y las filas aportan su propio `idMeta` o `idCuenta`, y la Ruta usa el ID de la primera pendiente o de la primera cumplida según el caso. Una cuenta válida distinta o una meta intercambiada rompe la comparación. M-R5-9 registra `1002 → 1003` y M-R5-10, `2 → 1`. En el código actual `grafico_posicion.dart:539`, `cofre_screen.dart:118, :158` y `home_screen.dart:392, :417` conservan los destinos e identificadores. |
| **ROL-1 · Aceptable bajo UI-13** | `teclado_pin.dart:115–127` declara el rol y refleja la disponibilidad mediante `enabled: onTap != null`. Los dígitos y Borrar conservan `alDigito` y `alBorrar` con la misma condición `habilitado` (`:63–66, :88–92` frente a la base). ROL-1 por sí solo mantiene el toque. `inventario_base.dart:38–86` registra los botones activos con `tap+focus` y los ocupados como inhabilitados sin acción ni foco. El rectángulo de 64 × 56 dp pertenece al rediseño acumulado y está registrado en `DESIGN.md:330` e I-14 del cierre. |
| **H-19 · Cerrado** | `DESIGN.md:342`, `app_theme.dart:465–474` y `libreta_r2_test.dart:134–145` incluyen Fuchsia con Windows y Linux para `PasarPagina`. Android usa el builder predictivo y iOS/macOS el de Cupertino. |

### Barrido final UI-13

- Se contrastaron los callbacks, su habilitación y sus destinos en Shell, Ingreso y PIN, Cofre y Detalle, Inicio y vínculos, Cuenta, avisos, Pagar y recibos, Asistente, Ajustes y Puntos. Las cuatro pantallas vacías de UI-14 quedan informativas. Racha, Espejo, Ruta y tarjetas conservan sus accesos. Los controladores de pago y aporte conservan los importes enteros, la selección y las llamadas de escritura. La tasa de presentación conserva su rótulo y fecha cuando están disponibles.
- Delta acumulado registrado por la mesa. UI-12 incorpora el GET de aportes y `cofre_screen.dart:229–237` recupera esa lectura mediante «Reintentar». Las lecturas e invalidaciones adicionales de BCV sirven a la presentación y están acotadas por E-17 (`lecturas_tasa_test.dart:92–188`). M-a y M-b siguen pendientes de ratificación en el cierre §9.7. La aprobación de esta ronda se ciñe a M-UI-01.

## Hallazgos y observaciones

| ID | Severidad | Regla | Evidencia | Resumen |
|---|---|---|---|---|
| H-20 | **BAJO** | E-22, AGENTS.md §2 G | `test/widget/recolector_semantico.dart:228–239, :288–299` y `2026-11-27-ui-libreta-cambios.md:823–826` | La cobertura de `Listener` es parcial y §11.7 describe incorrectamente qué ocurre al quitar el rastreo de creación. |
| H-21 | **BAJO** | Plan A-15, AGENTS.md §2 H | `README.md:103` y `libreta-r5/verificacion.txt:7–8` | El README conserva la cifra de la ronda 4. |

**H-20.** Un `Listener(onPointerPanZoomUpdate: …)` como único callback sobre un vacío produce un gesto de trackpad que `callbacksDe` clasifica como vacío. Ambas listas lo omiten. El SDK expone ese callback y `onPointerPanZoomEnd`. Escenario estático de cobertura para escritorio, sin regresión observada en la interfaz actual. Recomendación y prueba sugerida. Completar esos callbacks y extender M-R5-4 con un `Listener` cuyo único callback sea `onPointerPanZoomUpdate`, exigiendo el fallo por entrada adicional. También conviene corregir §11.7. En modo normal con una base ya fijada, si se desactiva el rastreo y la recolección actual queda vacía, las comparaciones fallan en los estados con gestos esperados (27 con gestos totales y 12 con ocultos). Regenerar también la base sin rastreo sí eliminaría esa protección. Una sonda de procedencia en generación puede exigir que se detecten widgets de la app y rechazar una base vacía.

**H-21.** Al seguir el comando documentado se espera la cifra de 216 que anuncia `README.md:103`, mientras que la corrida entregada registra 219 aprobadas y una omitida. Recomendación y comprobación sugerida. La mesa puede sincronizar el README tras verificar la corrida final y comparar el número publicado con el resumen de Flutter.

## Condiciones para cerrar el paquete

La ronda 5 queda **APROBADA CON OBSERVACIONES**. Para el cierre completo, quedan el registro de H-20 y H-21, la ratificación de M-a y M-b conforme al cierre §9.7 y la constancia de las verificaciones pendientes de ejecución independiente o en dispositivo.
