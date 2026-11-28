# 2026-11-27-ci · Auditoría externa (Codex)

> **Transcripción de la mesa.** Codex emitió este veredicto pero su sandbox devolvió "Acceso denegado" al escribir este archivo en el worktree `C:\dev\Fintech-s3fix`. La mesa transcribe aquí, sin modificar el contenido técnico, el informe que Codex devolvió a través del agente puente (codex-rescue). Codex no leyó `2026-11-27-ci-auditoria-claude.md`. Codex no editó código ni tocó `backend/data`.

**Veredicto: RECHAZADO**

## Hallazgos

| ID | Severidad | Archivo:línea | Regla | Hallazgo | Recomendación |
|---|---|---|---|---|---|
| H-01 | ALTO | `backend/src/test/java/ve/impulsatech/ahorramas/SinPanIntegracionTest.java:148` | R-02 | La máscara global de fechas-hora abre falsos negativos. Con Java 21, el barrido anterior detectaba el Visa de prueba `4111-1111-1111-1111` en `4111-1111-1111-1111-11-27T20:11:24.844030144-04:00`; el nuevo lo omite porque el último grupo se toma como año. También reprodujo solapamiento por el extremo derecho y una ventana sintética válida de 13 dígitos dentro de una fecha en texto libre. | Limitar la excepción a valores completos de campos temporales conocidos por tipo de evento; probar los tres casos en texto y en JSON del outbox. |
| H-02 | ALTO (preexistente) | `backend/src/main/java/.../pagos/aplicacion/ServicioConciliacion.java:120`; `.../backoffice/aplicacion/ServicioBackoffice.java:84`; `.../identidad/.../ServicioAcceso.java:85` | R-02 | Rutas que pueden persistir texto con forma de PAN en el outbox: `ServicioConciliacion` publica la `referenciaSuiche` del pago local sin depurar y backoffice la copia a la descripción del caso (escenario `falta_suiche`). Otros campos libres que llegan a eventos: `modelo` del dispositivo, motivo KYC y descripción bancaria. | Depurar esos valores antes de persistirlos o publicarlos; ampliar E-17 para comprobar el evento y el caso tras una conciliación con diferencia. |
| H-03 | MEDIO | `SinPanIntegracionTest.java:246` | Calidad de pruebas | La comparación por columna y valor mejora los controles positivos, pero varias aserciones vuelven a exigir solo la columna: otro valor nuevo en esa columna las satisface y el conjunto colapsa filas distintas con el mismo valor. | Exigir el valor inyectado y la identidad de la fila; probar una segunda fila con el mismo JSON; mover la limpieza de E-17 a `finally`. |
| H-04 | BAJO | `.github/workflows/devsecops.yml:173` | DevSecOps | El chmod acotado ya no toca los JSON de Trivy y `zap/` sigue escribible, pero el único `chmod -R` activo de DAST (en `zap/`) podría volver a fallar si se reutiliza el directorio con reportes de otro propietario. | Ajustar solo el directorio y `reglas.tsv`; verificar desde el contenedor que se crean los tres reportes. |

## Verificado

- Causa raíz del outbox: confirmada como falso positivo en Linux (`24.844030144-04` → 13 dígitos que pasan Luhn). `UsuarioRegistrado` solo llevaba el ID y una fecha legítima: no hay fuga real de R-02 en esa fila. Evidencia: `2026-11-27-ci-evidencias/linux-repro-antes.txt:9`, `ci-failed.log:225`.
- `DetectorPan` de producción no tiene el falso positivo: para cruzar separadores exige empezar en un grupo de 4 dígitos (`DetectorPan.java:59`); sus usos son guardas sobre texto externo, no sobre la serialización de fechas del outbox.
- Los barridos dedicados siguen exigiendo cero hallazgos e incluyen `event_publication` (`SinPanIntegracionTest.java:272`), con cobertura reducida por H-01.
- `git diff --check` y el análisis de ambos YAML con PyYAML 6.0.3: OK.

## NO EJECUTADO

- Suite completa del backend, E2E y ZAP real: el sandbox no permitió crear una copia de pruebas fuera del worktree y denegó el acceso a Docker.
- Codex citó como evidencia de la mesa la corrida Linux con 272 pruebas, 0 fallas, 1 omitida (`linux-orden-ci-DESPUES.txt:77`), sin reejecutarla.

## Pendiente para aprobar

Corregir H-01 y H-02 y reauditar; reforzar los controles de H-03; verificar la suite en Linux y la escritura de los reportes de ZAP en la siguiente entrega.


---

# Ronda 2

> **Transcripción de la mesa.** Codex trabajó en solo lectura (en la ronda 1 su sandbox no pudo escribir en este worktree) y devolvió el informe completo como respuesta final a través del agente puente (codex-rescue). La mesa lo copia aquí sin cambiar el contenido técnico; se omitieron las líneas de progreso `[codex]` y los enlaces se dejaron como rutas `archivo:línea`. Codex no leyó `2026-11-27-ci-auditoria-claude.md`.

**Fecha** 27 de noviembre de 2026 · **Veredicto** **RECHAZADO**

**H-01 sigue abierto.** La ronda 2 corrige los solapamientos originales entre un PAN y una fecha-hora. Aun así, la máscara confunde una comilla escapada con el inicio de un valor JSON y puede ocultar un tramo sintético de 13 dígitos que pasa Luhn. Confirmé el falso negativo con el detector Java del worktree y el serializador real de Spring Modulith, en memoria. **H-03 queda cerrado dentro del alcance de E-2.** **H-02 sigue registrado en el paquete separado indicado por CI-03 y no interviene en este veredicto.**

## Alcance revisado

Revisé `C:\dev\Fintech-s3fix`, rama `s3-entrega`, con `HEAD` en `b36bd99`. El diff acumulado frente a la base tiene cuatro archivos modificados, con 273 inserciones y 69 eliminaciones. `git status` también muestra los documentos y evidencias de auditoría sin seguimiento.

| Archivo | Resultado de la revisión |
|---|---|
| `SinPanIntegracionTest.java` | Contiene los cambios de E-1 y E-2, incluidos los controles del outbox. |
| `docs/arquitectura.md:190–195` | Cambian las líneas 193 y 194. La 194 registra el antecedente de CI sin afirmar que Actions pasó. La 193 describe una restricción JSON que el código todavía incumple. |
| `DetectorPanTest.java:281` y `.github/workflows/devsecops.yml:175,222` | Aparecen en el diff acumulado y sus cambios ya están documentados en la ronda 1. La atribución por ronda se comprobó con el paquete y sus evidencias, dado que ambas rondas están en el mismo diff sin commit. |
| `backend/src/main` y `DetectorPan.java` | Diff vacío frente a `b36bd99`. |

La búsqueda en fuentes y configuración no encontró `ClassOrderer`, `testclass.order` ni clases de sonda o contraprueba. Las referencias a esos auxiliares están en los documentos y logs de evidencia. La revisión fue de solo lectura y conservó la independencia frente al informe de Auditor-Claude.

## Contexto leído

- `C:\dev\Fintech\AGENTS.md` §§0, 2–5 y `C:\dev\Fintech\CLAUDE.md` §4. Contexto de producto y arranque en `README.md`, `PRODUCT.md` y `DESIGN.md`.
- R-02 y tabla de pruebas de `docs/arquitectura.md`, apartados pertinentes de los contratos de API y simuladores, T-12 y R-O del modelo STRIDE/OWASP, concepto §8 y caso CP-SEG-05 del plan de certificación.
- Informe externo transcrito de la ronda 1, cierre **OBSERVADO** con E-1 a E-4, `2026-11-27-ci-cambios.md` §§6–8, decisión CI-03 y plan `2026-11-27-r02-texto-externo`.
- Código del barrido, controles de integración, serialización del outbox, ruta de descripción de Open Banking y configuración pertinente de CI.

## Evidencia ejecutada

| Verificación propia | Resultado |
|---|---|
| `git --no-optional-locks status --short --branch --untracked-files=all` y `git --no-optional-locks diff b36bd99`, con `backend/data` excluido | Rama y diff acumulado verificados. `git diff --check b36bd99` devolvió código `0`. |
| `git grep` y `rg` para auxiliares temporales | Sin coincidencias en fuentes ni configuración. |
| `python -I -B -` por entrada estándar, invocando Java 21 y JShell en memoria | Ejecuté los métodos Java extraídos de `b36bd99` y del worktree sobre **74 entradas comparadas**. Incluí los diez controles entregados, longitudes de 13 a 19, bordes JSON, escapes, fracciones y el serializador de eventos de Spring Modulith 2.1.2 con `MovimientoRegistrado`. La corrida final completó todas las comparaciones. |

### Evidencia de la mesa revisada

- **E-4, suite del núcleo.** `mvnw.cmd -B verify` en Windows, `./mvnw -B verify` en Linux con el orden de CI y `./mvnw -B test -Dsurefire.runOrder=reversealphabetical` en Linux reportan cada una **272 pruebas, 0 fallas, 0 errores y 1 omitida**, con `BUILD SUCCESS`. La omitida fue `EvaluacionLlmVivoTest`. (`2026-11-27-ci-evidencias/windows-verify-r2.txt:93`, `linux-orden-ci-r2.txt:98`, `linux-reverso-r2.txt:93`)
- **Contrapruebas.** El mutante de E-1 reporta 2 fallas en 16 pruebas. La de E-2 reporta la única falla forzada y confirma cero filas con la referencia de prueba y una fila limpiada. La sonda registró 581 fechas-hora entre comillas y cero alertas en los datos de esa suite. (`contraprueba-E1-r2.txt:172`, `contraprueba-E2-r2.txt:46`, `sonda-fechas-r2.txt:54`)

### NO EJECUTADO

- **Suite Maven completa, `ArquitecturaTest`, OE4 y contrapruebas con PostgreSQL.** Maven, los reportes y PostgreSQL embebido requieren escritura. Revisé los logs de la mesa. La verificación independiente se limita a los métodos Java y a la serialización en memoria.
- **Suite de simuladores, `flutter analyze`, `flutter test` y `python scripts/prueba_e2e.py`.** Requieren artefactos de ejecución o levantar servicios con persistencia.
- **ZAP y GitHub Actions sobre la corrección.** El DAST requiere servicios y reportes. La siguiente corrida de Actions sobre la corrección depende del push reservado al usuario por CI-02.

La falta de una corrida propia de integración reduce la confianza sobre el comportamiento de la suite completa y del pipeline. El falso negativo de H-01 quedó reproducido directamente en Java.

## Hallazgos

| ID | Severidad | Estado | Archivo y regla |
|---|---|---|---|
| **H-01 / C-01** | **ALTO** | Abierto, bloqueante | `SinPanIntegracionTest.java:162,194,206` y `docs/arquitectura.md:193` · R-02, CP-SEG-05, E-1 |
| **H-03 / C-03** | **MEDIO** | Cerrado en el alcance de E-2 | `SinPanIntegracionTest.java:458,522,539,705,713,723,754,775` · `AGENTS.md` §2.G |

### H-01 · La máscara identifica comillas por carácter y pierde el contexto JSON

**Evidencia y reproducción.** Usé la fecha-hora sintética `2026-11-27T20:11:42.123456780-04:00`. Su tramo `42.123456780-04` contiene 13 dígitos y pasa el Luhn propio de la prueba. En este JSON válido, la comilla inmediatamente anterior a la fecha está escapada y pertenece al texto de `nota`. La condición de la línea 162 la acepta como borde inicial. La línea 194 encuentra el cierre real de `nota` y el detector sustituye la fecha completa por `#`.

```json
{"nota":"registro \"2026-11-27T20:11:42.123456780-04:00"}
```

`b36bd99` detecta ese tramo y la ronda 2 devuelve `false`. El mismo diferencial se observa cuando la fecha es todo el contenido de un campo de texto, cuando aparece como clave JSON y cuando está entre comillas dentro de texto libre. (Borde inicial `SinPanIntegracionTest.java:162` · Borde final `:194` · Alcance documentado `docs/arquitectura.md:193`)

| Variante comprobada | Resultado |
|---|---|
| PAN agrupado pegado a una fecha por cualquiera de los bordes, en texto libre o como valor JSON | Los diez controles entregados y los 28 casos adicionales con longitudes de 13 a 19 se detectan. |
| Fecha-hora sola en texto libre, o con prefijo y sufijo ordinarios en un valor JSON | El tramo válido se detecta. Las comillas literales alrededor de la fecha en texto libre vuelven a activar la máscara. |
| Una comilla de apertura escapada dentro del valor JSON | El tramo queda oculto si la fecha alcanza el cierre real del valor. En el caso probado con ambas comillas internas escapadas, el JSON serializado sí se detecta. |
| Sin zona, con `Z`, o con desfase positivo | Sin zona no se aplica la máscara y el tramo aislado tiene como máximo 11 dígitos. `Z` y `+` tampoco forman la ventana `segundos + fracción + hora del desfase`. |
| Fracción de 1 a 9 dígitos | La forma entre comillas y con zona se enmascara. Solo la fracción de 9, unida a un desfase negativo, permite la ventana de 13 del ejemplo. Una fracción fuera del límite no se enmascara. |
| Dígitos o separadores escritos como escapes `\u` en el JSON bruto | Hay casos que se detectan tras decodificar y se omiten al leer el JSON bruto en ambas versiones. Ese comportamiento precede a la máscara de fechas. |

**Alcanzabilidad.** Sí, para el valor serializado. La descripción de Open Banking llega como `String` a `MovimientoRegistrado`. Pasé el evento real al serializador de Spring Modulith y confirmé el falso negativo tanto con la descripción de fecha completa como con la variante de comilla escapada. La copia corta de esa descripción en texto plano sí se detecta. La evidencia demuestra una pérdida de cobertura del **outbox**. No se inyectaron datos en un banco, un servicio ni una BD. La severidad se mantiene en **ALTO** porque la regresión afecta el control que certifica R-02. (Origen externo `consolidacion/adaptador/salida/externos/OpenBankingHttp.java:83` · Publicación `consolidacion/aplicacion/ServicioSincronizacion.java:97` · Tipo del evento `consolidacion/api/EventosConsolidacion.java:12`)

**Recomendación y test sugerido.** Determinar el contexto JSON antes de aplicar la excepción y limitarla a campos temporales conocidos por tipo de evento. Barrer los campos de texto externo sin excepción temporal. Probar, en el mismo evento, que una fecha tipada con nanosegundos se acepta y que el mismo tramo en una descripción, con y sin comilla escapada, genera el hallazgo exacto del outbox. Conservar los diez controles de borde y añadir el caso de texto plano con comillas literales.

### H-03 · Los controles exigen el valor exacto y E-17 limpia en `finally`

**Evidencia y escenario.** Los seis controles positivos exigen el par `(columna, valor exacto inyectado)`. Un valor distinto en la misma columna deja de satisfacerlos. E-17 captura `idPago` antes de verificar el estado, restablece la referencia forzada del suiche en un `finally` interior y limpia el pago y la operación falsa en el `finally` exterior. La aserción de limpieza queda después. La contraprueba de la mesa cubre el fallo de una aserción con el ID del pago ya capturado. (Controles exactos `SinPanIntegracionTest.java:705` · Limpieza de E-17 `:775`)

**Recomendación y test sugerido.** Conservar la contraprueba que fuerza una falla antes de la limpieza y comprueba la fila. La identidad de fila sigue como mejora opcional según el cierre. Si se incorpora, el caso sugerido son dos filas con el mismo valor. (Alcance de E-2 `2026-11-27-ci-cierre.md:143`)

## Lo verificado a favor

- Los tres barridos dedicados siguen exigiendo cero hallazgos e incluyen `public.event_publication`. El control de regresión del outbox comprueba el valor exacto y la restauración de la fila por ID. (Barrido `SinPanIntegracionTest.java:281` · Restauración `:723`)
- **H-02 / C-02** sigue registrado como **ALTO preexistente** en el plan `2026-11-27-r02-texto-externo`, conforme a CI-03. **H-04 / C-04** sigue aceptado según el cierre de la ronda 1. (`2026-11-27-ci-decisiones.md:17` · `2026-11-27-r02-texto-externo-plan.md:3` · `2026-11-27-ci-cierre.md:150`)

## Condiciones para aprobar

1. Cerrar H-01 con una excepción temporal que distinga campos tipados de texto libre, claves y comillas escapadas. Alinear `docs/arquitectura.md:193` con la implementación.
2. Incorporar la regresión con el tramo sintético de 13 dígitos, mantener los controles E-1 y E-2 y volver a presentar la evidencia de E-4 en Linux, incluido el orden de CI, para reauditoría.


---

# Ronda 3

> **Transcripción de la mesa.** Codex trabajó en solo lectura (su sandbox no puede escribir en este worktree) y devolvió el informe íntegro a través del agente puente (codex-rescue). La mesa lo copia aquí sin cambiar el contenido técnico; los enlaces quedan como rutas `archivo:línea`. Codex no leyó `2026-11-27-ci-auditoria-claude.md`.

**Fecha** 27 de noviembre de 2026 · **Veredicto** **RECHAZADO**

**C-10 queda cerrado:** la máscara temporal desapareció y reproduje con el serializador real de Spring Modulith que una fecha con forma de PAN se detecta en texto libre, incluso junto a una comilla escapada. **C-11 queda cerrado** por inspección del código y evidencia de la mesa. La ronda se rechaza por **H-05**, una regresión nueva del barrido numérico en JSON válido. La entrada de prueba pasa Luhn y `b36bd99` la detecta.

## Alcance revisado

Revisé `C:\dev\Fintech-s3fix`, rama `s3-entrega`, con `HEAD` en `b36bd99`. El diff acumulado contiene cuatro archivos modificados, con 537 inserciones y 66 eliminaciones. Revisé SinPanIntegracionTest.java, arquitectura.md:193, los cambios acumulados en `DetectorPanTest.java` y `devsecops.yml`, y los records y publicadores de eventos que sustentan la excepción.

El diff de `backend/src/main`, incluido `DetectorPan.java`, está vacío. Los cambios acumulados de `DetectorPanTest.java` y `devsecops.yml` coinciden con los descritos en las rondas previas. La igualdad byte a byte con la ronda 2 consta en `-cambios.md:389`; la atribución independiente se apoya en el diff acumulado y los informes previos, dado que `HEAD` sigue en la base. La búsqueda por nombres y referencias no encontró sondas, mutantes ni `ClassOrderer` de esta ronda en fuentes, configuración o compilados. El archivo temporal de Word `Documentos/~$orra+ - Plan de certificacion.docx` ya figura en `b36bd99`.

Trabajé en solo lectura, sin acceder a `backend/data`, editar archivos, cambiar ramas ni hacer commit o push. La auditoría se mantuvo a ciegas respecto del informe de Auditor-Claude.

## Contexto leído

- `C:\dev\Fintech\AGENTS.md` §§0, 2–5 y `C:\dev\Fintech\CLAUDE.md` §4. Contexto de producto, arranque y marca en `README.md`, `PRODUCT.md` y `DESIGN.md`.
- `docs/arquitectura.md` en R-02 y la tabla de pruebas, apartados pertinentes de `docs/contrato-api.md` y `docs/contrato-simuladores.md`, concepto §8, plan de certificación CP-SEG-05 y STRIDE/OWASP T-12 y R-O.
- Las dos rondas transcritas en `2026-11-27-ci-auditoria-codex.md`, `2026-11-27-ci-cierre.md` en Ronda 2 y E-5 a E-8, `2026-11-27-ci-cambios.md` §§6 y 9, decisión CI-03 y plan `2026-11-27-r02-texto-externo`.
- Código del barrido y sus controles, cinco contenedores de records de eventos, publicación de `MovimientoRegistrado`, esquema JDBC del outbox y serializador de Spring Modulith 2.1.2.

## Evidencia ejecutada

| Verificación propia | Resultado |
|---|---|
| `git --no-optional-locks diff --check b36bd99 -- ':(exclude)backend/data'` | Código de salida `0`. |
| `python -I -B -` por entrada estándar, con `git show b36bd99:<ruta>` | Los cuerpos de `tieneFormaDePan`, `sinIdentificadoresExactos` y sus cuatro métodos auxiliares son idénticos a la base. También coinciden `SEPARADORES` y `SEPARACION_MAXIMA`. |
| `python -I -B -` invocando `jshell --no-startup --feedback silent --class-path <clases y dependencias locales> -` | Ejecuté los métodos extraídos del fuente sobre **74 entradas comparadas** y corrieron las cuatro regresiones entregadas que se pueden aislar de la BD, incluida la paridad. Usé Java 21.0.8, Jackson 3.1.7 y la clase real `JacksonEventSerializer` 2.1.2 con un `JsonMapper` local, sin levantar Spring. Las sondas adicionales confirmaron H-05, H-06 y el alcance de C-15. |

| Casos probados en memoria | Resultado |
|---|---|
| Claves, texto, entero, entero Luhn de 19 dígitos mayor que `Long.MAX_VALUE`, decimal ordinario y exponente con el PAN en la mantisa | Detectados. |
| Arreglo de enteros consecutivos, objetos y arreglos anidados, escapes `\u` en claves y valores bajo una raíz objeto | Detectados. Dos arreglos con decimales perdieron una coincidencia presente en la base. |
| Solapamientos de 13–19 dígitos junto a una fecha, fecha como clave o texto libre y descripción con comilla escapada | Detectados. Reproduje las variantes de descripción con el serializador real. |
| `fechaHora` anidado, en otro `event_type`, numérico o con fecha inválida | Detectados. Solo se omite el valor ISO válido del campo superior en los tres tipos previstos. |
| JSON inválido, claves duplicadas y tokens sobrantes | Jackson rechazó duplicados y tokens sobrantes. El barrido crudo detectó los PAN escritos directamente. Se reprodujeron los límites con escapes descritos en H-06. |

### Evidencia de la mesa revisada

- Windows `mvnw.cmd -B verify`, Linux `./mvnw -B verify` en orden por defecto y orden de CI, y Linux `./mvnw -B test -Dsurefire.runOrder=reversealphabetical` reportan cada uno **275 pruebas, 0 fallas, 0 errores, 1 omitida** (`EvaluacionLlmVivoTest`) y `BUILD SUCCESS`. Los registros incluyen `SinPanIntegracionTest`, `ArquitecturaTest` y OE4. (`2026-11-27-ci-evidencias/windows-verify-r3.txt:94`, `linux-verify-r3.txt:90`, `linux-orden-ci-r3.txt:94`, `linux-reverso-r3.txt:90`)
- La contraprueba de E-17 forzó una falla después del POST y antes de asignar `idPago`. Con el `UPDATE` por valor quedaron **0 filas con la referencia de prueba y 1 limpiada**. Al retirar ese `UPDATE` quedó **1 fila con la referencia y 0 limpiadas**. La sonda reportó 3.020 filas de outbox, 581 exclusiones repartidas entre los tres pares previstos y cero hallazgos en los datos de esa corrida. (`contrapruebas-r3.txt:152`, `sonda-r3.txt:10`)

### NO EJECUTADO

- **Suite Maven completa, `ArquitecturaTest`, OE4 y contrapruebas con PostgreSQL.** Maven, Surefire y PostgreSQL embebido requieren escribir artefactos o datos. La verificación propia se limitó al código y a la ejecución en memoria.
- **Simuladores, `flutter analyze`, `flutter test`, E2E y ZAP.** Requieren artefactos de ejecución o servicios con persistencia.
- **GitHub Actions sobre la corrección.** La ejecución remota depende del push reservado al usuario por CI-02.

La falta de una ejecución propia reduce la confianza sobre la integración y el pipeline. H-05 quedó reproducido directamente en Java.

## Hallazgos

| ID | Severidad | Estado | Archivo y regla |
|---|---|---|---|
| **H-05** | **ALTO** | **Abierto, bloqueante** | `SinPanIntegracionTest.java:226`, `:306`, `:320`; `2026-11-27-ci-cambios.md:406` · R-02, CP-SEG-05, E-5.3 |
| H-06 | INFO | Límite preexistente del barrido crudo | `SinPanIntegracionTest.java:259`, `:263`; `docs/arquitectura.md:193` · R-02, C-14 |
| H-07 / C-15 | INFO | Residual declarado con precisión documental pendiente | `SinPanIntegracionTest.java:249`, `:285`; `docs/arquitectura.md:193`; `2026-11-27-ci-cambios.md:181` · E-7, `AGENTS.md` §2.H |
| H-01 / C-10 | ALTO histórico | Cerrado | `SinPanIntegracionTest.java:253`, `:829`, `:853` · R-02, E-5 |
| C-11 | INFO | Cerrado | `SinPanIntegracionTest.java:1040`, `:1047` · E-6, `AGENTS.md` §2.G |

### H-05 · El barrido pierde dígitos del literal numérico

**Evidencia y reproducción.** En `{"a":[4002,0.00000000000]}`, el detector base conserva el tramo `4002,0.00000000000`, que contiene la secuencia sintética `4002000000000000`, de 16 dígitos y con Luhn válido. Jackson conserva la escala del `BigDecimal`, pero `numberValue().toString()` lo representa como `0E-11`. El recorrido acaba barriendo `4002,0E-11`. Resultado ejecutado con `event_type` de `MovimientoRegistrado`: **base `true`, ronda 3 `false`**. `{"a":[1e-4002,0.00000000000]}` da el mismo diferencial. También probé el escalar `4002e12`, cuyo valor entero equivale al fixture: ambas versiones devuelven `false`. El bloqueo corresponde a la pérdida de una coincidencia del **literal** exigido por E-5.3. Los records publicados hoy tienen campos planos y montos enteros, por lo que la reproducción se limita al barrido de una carga sintética. (`SinPanIntegracionTest.java:302`; afirmación de la entrega en `2026-11-27-ci-cambios.md:406`)

**Recomendación y test sugerido.** Conservar el texto exacto de los tokens numéricos y usarlo también al barrer números contiguos en arreglos. Verifiqué que `JsonParser.getString()` devuelve `0.00000000000` y `1e-4002` tal como aparecen en la entrada. Añadir ambos arreglos como regresiones, fijar la precondición Luhn y exigir el `Hallazgo` exacto al inyectar una de las cargas en el control transaccional del outbox.

### H-06 · La caída al barrido crudo conserva el límite con escapes Unicode

**Evidencia y reproducción.** `["4111\u00201111\u00201111\u00201111"]` parsea como arreglo, pero el método deriva al barrido crudo por el tipo de raíz. `{"a":"4111\u00201111\u00201111\u00201111","a":0}` deriva al mismo camino por la clave duplicada. Ambas entradas devuelven `false` en la base y en ronda 3. El objeto con una única clave `a` y ese mismo valor devuelve `true` en ronda 3. La mejora de C-14 cubre el árbol que llega a recorrerse. (`SinPanIntegracionTest.java:259`)

**Recomendación y test sugerido.** Documentar el límite del barrido crudo para cargas rechazadas. Para ampliar la cobertura, recorrer las raíces válidas sin excepción temporal y registrar las cargas rechazadas por formato además del barrido crudo. Fijar un arreglo raíz con escapes y un duplicado que combine escapes con un valor inocuo.

### H-07 / C-15 · El límite de 13 dígitos corresponde a la serialización canónica

**Evidencia y reproducción.** Confirmé la ventana de 13 dígitos en `24.844030144-04` y que `MovimientoRegistrado.fechaHora` se toma del movimiento del banco. El filtro también acepta el texto sintético `+0411111111-11-19T00:00:00-04:00`, cuyo tramo de fecha contiene una ventana de **14** dígitos con Luhn válido. El barrido crudo devuelve `true`; el barrido tipado devuelve `false`. Al serializar el mismo `OffsetDateTime`, Modulith escribe `+411111111-11-19T00:00:00-04:00`, con 13 dígitos en ese tramo. El año extendido también muestra que `SS|fracción|HH` es una forma de alcanzar 13, y que la parte de fecha puede alcanzar el mismo largo. (Filtro `SinPanIntegracionTest.java:283`; publicación `ServicioSincronizacion.java:93`; documentación `docs/arquitectura.md:193`)

**Recomendación y test sugerido.** Precisar en el Javadoc, arquitectura y §6 de cambios que el límite de 13 corresponde a lo que serializan los records actuales. Añadir una prueba que fije el resultado esperado para la fecha con año extendido y su variante con cero inicial. En el cierre, el recuento de llamadas directas a `publishEvent` es 23 en el árbol revisado. Las 23 usan records de los cinco contenedores de la prueba de paridad. (`2026-11-27-ci-cierre.md:495`)

### Cierre de H-01/C-10 y C-11

- **H-01/C-10.** Los casos que activaban la máscara de ronda 2 se detectan. La excepción se aplica al valor de `fechaHora`, a profundidad 1, con ISO válido y con el nombre binario de `UsuarioRegistrado`, `MovimientoRegistrado` o `PagoSolicitado`. La prueba de reflexión pasó con esos tres pares. Conservar F1/F2, T1–T13 y el control por fila. (`SinPanIntegracionTest.java:829`)
- **C-11.** El `finally` de E-17 ejecuta el `UPDATE` por `refPan` aunque `idPago` siga en `null`. También se restablece el gancho del suiche y se limpia la operación falsa por su clave. Conservar M-E3e y su contraprueba M-E3e2 para cubrir la falla anterior a la asignación del ID. (`SinPanIntegracionTest.java:1040`)

## Lo verificado a favor

- `barrer()` lee `event_type` y `serialized_event`, conserva el valor crudo para comparar el hallazgo exacto y sigue usando el detector base en las demás columnas. Los controles del outbox usan rollback y comprueban la restauración por ID. (`SinPanIntegracionTest.java:350`, `:967`)
- `arquitectura.md:194` registra los dos fallos previos de CI. Los logs de ronda 3 sustentan corridas locales de Windows y Linux. H-02/C-02 sigue **ALTO preexistente, fuera de este veredicto**, en el paquete R-02 por CI-03. (`docs/arquitectura.md:194`; `2026-11-27-ci-decisiones.md:17`)

## Condiciones para aprobar

1. Cerrar H-05 con el barrido de los literales numéricos originales y verificar ambos arreglos contra la base y la corrección. Alinear la afirmación sobre conservación de dígitos en `-cambios.md` con el comportamiento entregado.
2. Repetir F1/F2, T1–T13, paridad, rollback del outbox y la contraprueba de limpieza de E-17. Presentar evidencia de la suite del núcleo en Linux, incluido el orden de CI, para reauditoría.


# Ronda 4

**28 de noviembre de 2026 · Veredicto: APROBADO CON OBSERVACIONES**

H-05 queda cerrado para los dos literales numéricos que la ronda 3 perdía. H-07/C-15 queda cerrado por precisión documental y prueba de serialización. H-06 sigue como observación informativa. El veredicto corresponde al paquete CI, según M-02 y la separación acordada en CI-03.

## Alcance y contexto leído

- Rama `s3-entrega`, HEAD `34a940c`, con el diff de trabajo de `backend/src/test/java/ve/impulsatech/ahorramas/SinPanIntegracionTest.java`, `docs/arquitectura.md:193` y `2026-11-27-ci-cambios.md` §§6, 9 y 10. Bases comparadas: `b36bd99` y `869e586`.
- `AGENTS.md` §§0–5, `CLAUDE.md` §4, README en HEAD, `PRODUCT.md`, `DESIGN.md`, arquitectura R-02, R-10, R-19, R-23 y R-O, y los dos contratos vigentes. Consulté los pasajes de seguridad y conciliación del concepto, C4, OpenAPI y plan de certificación, incluido CP-SEG-05.
- Rondas 1–3 de este informe, cierre de CI, entrega de ronda 4, logs de CI propios de la mesa y decisiones CI-03 y M-02. La ronda se revisó sobre el mismo árbol que R-02 texto externo, con veredictos independientes.

## Evidencia ejecutada

| Comando | Resultado observado |
|---|---|
| `git rev-parse --short HEAD`, `git status --short --branch`, `git diff HEAD` acotado y `git diff --check HEAD` sobre las rutas auditadas | Rama y base confirmadas. El chequeo de whitespace terminó con código 0. El diff de esta ronda cambia el oráculo de prueba y su documentación. |
| `python -I -B -` por entrada estándar, invocando `jshell --no-startup --feedback silent --class-path <clases y JAR locales> -` | Java 21.0.8, Jackson 3.1.7 y `JacksonEventSerializer` real de Spring Modulith 2.1.2 con un `JsonMapper` local. Se ejecutaron seis métodos del test fuente, incluidos F1–F2, T1–T13, la regresión de nanosegundos, ambos literales, C-15 y la paridad por reflexión. Pasaron además 79 comparaciones. Para cada literal el resultado fue `b36bd99=true`, ronda 3 `false`, ronda 4 `true`. |
| Mismo comando de JShell con los métodos de `ArquitecturaTest` que operan sobre bytecode | Pasaron `ApplicationModules.verify()` y las cuatro reglas de ArchUnit sobre las clases compiladas disponibles en `backend/target/classes`. |

**Evidencia de la mesa leída.** `mvnw.cmd -B verify` en Windows y `./mvnw -B verify` en Linux, con orden por defecto e inverso, registran cada uno 294 pruebas, 0 fallas, 0 errores y 1 omitida, con `SinPanIntegracionTest` 21/0/0/0, `ArquitecturaTest` 6/0/0/0 y OE4 1/0/0/0. `contrapruebas-r4.txt:20` y `:43`–`:45` muestran que M-H05 hace fallar tanto la regresión unitaria como el control transaccional. La sonda E-17 registra 0 filas con la referencia de prueba y 1 limpiada con la corrección, frente a 1 y 0 cuando se retira la limpieza por valor (`:61`, `:78`). Evidencias en `2026-11-27-ci-evidencias/*-r4.txt`.

**NO EJECUTADO por Codex.** `cd backend && mvnw.cmd -B verify`, sus variantes Linux, `cd mocks/simuladores && mvnw.cmd -B verify`, las contrapruebas con PostgreSQL y la generación de documentación de módulos requieren escribir en destinos adicionales. E2E, Flutter y GitHub Actions quedan sin ejecución propia por el alcance y las restricciones de escritura y arranque. La confianza es directa para el diferencial del oráculo y menor para la suite completa y el runner remoto.

## Hallazgos

Las referencias abreviadas a `SinPanIntegracionTest.java` corresponden a `backend/src/test/java/ve/impulsatech/ahorramas/SinPanIntegracionTest.java`.

| ID | Severidad | Estado | Evidencia y regla |
|---|---|---|---|
| H-05 | ALTO histórico | Cerrado | `SinPanIntegracionTest.java:266`, `:293`, `:312`, `:939`, `:1064`–`:1074` · R-02, CP-SEG-05, E-5.3 |
| H-06 / C-14 | INFO | Residual preexistente | `SinPanIntegracionTest.java:269`–`:275`, `:915` · R-02, C-14 |
| H-07 / C-15 | INFO | Cerrado documentalmente | `SinPanIntegracionTest.java:253`–`:260`, `:966`–`:981`, `docs/arquitectura.md:193`, `2026-11-27-ci-cambios.md` §§6 y 10.2 |

### H-05 · Cierre verificado

El árbol valida la raíz objeto, duplicados y tokens sobrantes. El recorrido posterior usa `JsonParser.getString()` para conservar el literal, y evalúa las rachas numéricas contiguas de cada arreglo al encontrar otro tipo de token o al cerrar el arreglo. Se fijó Luhn para la secuencia sintética de 16 dígitos y se reprodujeron `[4002,0.00000000000]` y `[1e-4002,0.00000000000]` como valores de una propiedad. El escalar `4002e12`, la variante `[4002,0E-11]` y los cortes con `null` o un arreglo anidado conservan el resultado esperado.

El control transaccional cambia una fila identificada por UUID, exige un único `Hallazgo` con columna y carga exactas para cada literal y comprueba el valor original tras el rollback. Conservar ambas regresiones y el control de sensibilidad M-H05.

### H-06 · Caída al texto crudo

Una carga inválida o de raíz distinta de objeto conserva el límite de la ronda anterior. Reproduje que un mismo fixture con separadores escapados como Unicode se detecta en un objeto válido y se omite al caer al texto crudo tras un duplicado, un sufijo inválido o una raíz de tipo cadena. Los productores actuales serializan records como objetos. Mantener el residual documentado y añadir un control de producción de cargas válidas si aparece un escritor distinto del serializador de Modulith.

### H-07/C-15 · Precisión verificada

Las tres referencias acotan la ventana de 13 dígitos a la serialización canónica de los tres campos `OffsetDateTime` y describen tanto segundos, fracción y hora del desfase como año extendido, mes y día. El test fija el año canónico de nueve dígitos, la entrada sintética de diez dígitos con cero inicial que parsea y la normalización al serializarla con Modulith. Conservar ambas variantes junto al caso original de nanosegundos.

## Lo que se mantiene verificado

Los PAN sintéticos junto a ambos extremos de una fecha, la comilla escapada, las claves y los campos anidados se detectaron. La excepción se mantiene por tipo de evento y profundidad. El `finally` de E-17 sigue limpiando por referencia aun si `idPago` queda sin asignar. H-01/C-10 y C-11 permanecen cerrados. El H-02 histórico de ingreso de texto se evalúa en el informe de R-02.

## Condiciones de cierre

Cumplidas para la ronda 4 de CI. H-06 queda registrado como INFO. Las corridas remotas posteriores al push quedan pendientes de evidencia.
