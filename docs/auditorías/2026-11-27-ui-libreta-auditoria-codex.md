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
