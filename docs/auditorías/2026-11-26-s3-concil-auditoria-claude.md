# 2026-11-26-s3-concil · Auditoría interna (Auditor-Claude) — Cuarentena del archivo de liquidación con hash inválido

| Campo | Valor |
|---|---|
| Tema | Decisión U-14 / Codex H-07 (CRÍTICO): hash SHA-256 inválido ⇒ cuarentena antes de cualquier efecto |
| Fecha | 2026-11-26 (ronda 1) · 2026-11-27 (rondas 2 y 3) |
| Auditor | Auditor-Claude (subagente interno, independiente del Carpintero) |
| Independencia | **No leí** `2026-11-26-s3-concil-auditoria-codex.md` antes de emitir este veredicto (en las dos rondas no existe: U-16). Verifiqué en archivos y ejecutando, no en el resumen del Carpintero. |
| **Veredicto vigente (ronda 6, final U-28)** | **APROBADO CON OBSERVACIONES.** Los criterios 1 a 6 del cierre §12.3 se cumplen. E-14 cierra C-11 y E-15 cierra C-16/R5-01; E-16 deja los contratos sincronizados. Lo verifiqué con la suite 254/0/0/1, 5 mutantes (todos fallan) y E2E con proxy en 3 corridas con BD nueva: `pasar` 34/34, 20 modos, 0 PAN en 162 columnas. **Ninguna referencia legítima del simulador da 502:** 0/219 000 del formato `S7B-…`, y en `pasar` el E2E da 34/34 con E-15 activo. Queda R6-01 (BAJO, heurístico, a R8 por U-28): 2 de cada 2 000 000 UUID aleatorios en `referencia` se marcan como PAN. No hay CRÍTICO nuevo. Detalle en "Ronda 6 (final)" al final. |
| Veredicto ronda 5 | **OBSERVADO por un único MEDIO nuevo con plan de cierre (R5-01)**, sin CRÍTICO ni ALTO. E-10…E-13 cierran C-11 residual, C-13, C-14 (mi R4-01: el mutante M-E7-orden ahora falla) y C-15. Lo verifiqué con la suite 236/0/0/1, 7 mutantes y E2E con proxy en 3 corridas con BD nueva (`pasar` 34/34), y un barrido de PAN sobre las 162 columnas de texto. **R5-01:** un `referenciaSuiche` con forma de PAN dentro de un archivo **íntegro** llega a `registro_liquidacion`, a la descripción y a la `clave_origen` del caso, y al outbox. Es la misma clase que C-13, fuera de la lista de E-11. Detalle en "Ronda 5" al final. |
| Veredicto ronda 4 | **OBSERVADO por un único MEDIO con plan de cierre (R4-01)**, sin CRÍTICO ni ALTO. E-6…E-9 cierran C-09, C-10, C-11 y la parte corregible de C-12: verificado con la suite 211/0/0/1, 8 mutantes y E2E con proxy (modos `otrafecha`, `sinregistros`, `registrosnull`, `cabeceradecimal`, `cabeceranula`, `nombrenulo`, `conteo`, `totaltexto`, `monto`, `malformado`, `otrafechamal`, reintento con fila `recibido` ajena y `pasar` 34/34). R4-01: un mutante que adelanta la guarda de fecha a la cuarentena **sobrevive**; falta la prueba de esa regla del contrato. Se levanta con esa prueba (o con la aceptación del usuario). No es RECHAZADO porque el MEDIO tiene plan concreto (AGENTS §3). Detalle en "Ronda 4" al final. |
| Veredicto ronda 3 | **APROBADO CON OBSERVACIONES.** E-5 (U-21) cierra R2-01: verificado con suite completa 200/0/0/1, 8 mutantes y E2E con el simulador real. Quedan abiertos solo BAJO/INFO: R2-02, H-06, H-07, H-08, R2-03 y R3-01. El paquete sigue en **`PENDIENTE_DE_AUDITORIA_EXTERNA`** hasta que exista el informe de Codex (U-22). Detalle en "Ronda 3" al final. |
| Veredicto ronda 2 | **APROBADO CON OBSERVACIONES.** E-1…E-4 cierran H-01, H-03, H-04 y H-05: verificado en código, con suite completa, 5 mutantes y E2E con proxy alterador. H-02 (MEDIO) queda **aceptado por el usuario (U-19)**. Quedan abiertos solo BAJO/INFO: R2-01, R2-02, H-06 (diferido a R10), H-07, H-08, R2-03. Tope del ciclo (U-16): **`PENDIENTE_DE_AUDITORIA_EXTERNA`**; lo aplica el cierre. Detalle en "Ronda 2" al final. |
| Veredicto ronda 1 | RECHAZADO sin bloqueantes (2 MEDIO: H-01 sin plan, H-02 sin aceptación) |
| Conteo vigente (ronda 6, final) | CRÍTICO 0 · ALTO 0 en el paquete · MEDIO 0 abiertos (aceptados: C-02 por U-19, el resto de C-12 por U-24) · BAJO 3 (R6-01, R2-02, H-06) · INFO 4 (H-07, H-08, R2-03, R4-03) · R5-01 **CERRADO** (E-15) · R5-02 reclasificado a ALTO y llevado a Seguridad (E-17/U-30; fuera de este paquete) |
| Conteo ronda 5 | CRÍTICO 0 · ALTO 0 · MEDIO 1 abierto (R5-01) + 1 aceptado (C-02, U-19) · BAJO 2 (R2-02, H-06) · INFO 5 (H-07, H-08, R2-03, R4-03, R5-02) · R4-01 y R4-02 **CERRADOS** (E-12, E-13) |
| Conteo ronda 4 | CRÍTICO 0 · ALTO 0 · MEDIO 1 abierto (R4-01) + 1 aceptado (C-02, U-19) · BAJO 3 (R4-02, R2-02, H-06) · INFO 4 (H-07, H-08, R2-03, R4-03) · C-09, C-10, C-11 y la parte corregible de C-12 **CERRADOS** |
| Conteo ronda 3 | CRÍTICO 0 · ALTO 0 · MEDIO 0 abiertos (1 aceptado, U-19) · BAJO 2 (R2-02, H-06) · INFO 4 (H-07, H-08, R2-03, R3-01) · R2-01 **CERRADO** |

---

## 1 · Alcance revisado

Diff real (`git diff` del árbol principal; copia aislada `snap-concil-auditor-claude` idéntica byte a byte en los 10 archivos de código del paquete, comprobado con `cmp`):

- `backend/src/main/java/ve/impulsatech/ahorramas/pagos/aplicacion/ServicioConciliacion.java` (rama `cuarentena`, `conciliacion` deriva `hashValido` del estatus)
- `backend/src/main/java/ve/impulsatech/ahorramas/pagos/aplicacion/puerto/salida/PuertosPagos.java` (`insertarArchivoEnCuarentena`)
- `backend/src/main/java/ve/impulsatech/ahorramas/pagos/adaptador/salida/persistencia/PersistenciaPagosJdbc.java:214-225`
- `backend/src/main/java/ve/impulsatech/ahorramas/pagos/api/EventosPagos.java:26-31` (`ArchivoLiquidacionRechazado`)
- `backend/src/main/java/ve/impulsatech/ahorramas/backoffice/adaptador/entrada/eventos/OyentesBackoffice.java:29-32`
- `backend/src/main/java/ve/impulsatech/ahorramas/backoffice/aplicacion/ServicioBackoffice.java:92-98`
- `backend/src/main/resources/db/migration/V12__liquidacion_cuarentena.sql` (nueva)
- `backend/src/main/resources/static/backoffice/index.html:66`
- `backend/src/test/java/ve/impulsatech/ahorramas/ConciliacionHashInvalidoIntegracionTest.java` (nueva)
- `backend/src/test/java/ve/impulsatech/ahorramas/soporte/SistemasExternosFalsos.java`: solo `SuicheFalso` (`archivosForzados`, `descargasPorFecha`, `reversosPorReferencia`). El `LlmFalso` del mismo diff es del paquete IA y queda fuera de alcance.
- `docs/contrato-api.md` §9 y `docs/contrato-simuladores.md` §3. Los cambios de §6 en `contrato-api.md` son del paquete IA y quedan fuera de alcance.

Vecinos abiertos: `SuicheHttp.java` (sin cambios; `:76-98`), `V4__pagos.sql:97-131`, `V8__backoffice_y_notificaciones.sql:17-31`, `RepositorioBackoffice.abrirCaso` (`ON CONFLICT (clave_origen) DO NOTHING`), `BackofficeController.java:87-89`, `WorkerPagos.java:37-45`, `DemoController.java:45-70`, `scripts/prueba_e2e.py`.

Fuera de alcance: paquetes IA, Seguridad, DevSecOps y SQL del árbol.

## 2 · Contexto leído

`CLAUDE.md` (completo), `AGENTS.md` (completo, §2 y §3), `README.md`, `PRODUCT.md`, `DESIGN.md` (cabecera y tokens), `docs/arquitectura.md` (completo, incluidas R-14…R-19 y la tabla de eventos), `docs/contrato-api.md` (convenciones, §4, §8 y §9), `docs/contrato-simuladores.md` (convenciones y §3), `docs/auditorías/2026-11-26-s3-decisiones.md` (U-08, U-13, U-14 y U-15), la sección "Hallazgos preexistentes" de `docs/auditorías/2026-11-26-s3-devsecops-auditoria-codex.md` (H-07, de otro paquete) y `docs/auditorías/2026-11-26-s3-concil-cambios.md`.

No consulté `Documentos/` (no era necesario para este diff).

## 3 · Evidencia ejecutada (todo en mi copia aislada o en el scratchpad)

| # | Comando | Resultado real |
|---|---|---|
| 1 | `cd snap-concil-auditor-claude/backend && ./mvnw -B test` | **151 pruebas, 0 fallos, 0 errores, 1 omitida** (`EvaluacionLlmVivoTest`, por diseño). BUILD SUCCESS. `ArquitecturaTest` 6/6, **`Oe4ConciliacionIntegracionTest` 1/1**, `ConciliacionHashInvalidoIntegracionTest` 1/1, `PagosTdcIntegracionTest` 5/5. Flyway: `Migrating schema "public" to version "12 - liquidacion cuarentena"` → `now at version v12`. Aviso preexistente de Surefire `kill self fork JVM` sin fallos. Log: `scratchpad/concil-auditor-backend-test.log` |
| 2 | **Control negativo, mutante M1**: rama de cuarentena reemplazada por el `log.warn` anterior (copia aparte `concil-aud-ctrlneg`), `-Dtest=ConciliacionHashInvalidoIntegracionTest` | **FALLA**: `expected: "hash_invalido" but was: "con_diferencias"`. Reproduce H-07. |
| 3 | **M2**: `conciliacion()` con `hashValido = true` fijo (el "lavado" anterior) | **FALLA**: `expected: false but was: true` |
| 4 | **M3**: un reintento vuelve a descargar si el estatus es `hash_invalido` | **FALLA**: `expected: "hash_invalido" but was: null`. El reintento revienta: el archivo en cuarentena no tiene registros, así que la FK `(id_archivo, linea)` de `resultado_conciliacion` falla. Esto pesa en H-02. Restauré el código y lo confirmé con `cmp` contra el snapshot. |
| 5 | E2E (U-08): simuladores en **18090**; un proxy alterador propio en 18091 (`scratchpad/concil-aud-tools/proxy_alterador.py`) entre núcleo y suiche, que altera `registros` **sin recalcular el hash**; núcleo en **18080**, BD embebida nueva en `scratchpad/concil-aud-e2e-data/pgdata` (puerto 15496). Proxy en modo `pasar`; `python scripts/prueba_e2e.py --nucleo :18080 --simuladores :18090` | **34 `[OK ]`, "TODO OK"**: `3 conciliados · 0 diferencias · procesado`. La primera tentativa falló en KYC porque mi proxy no aceptaba cuerpos *chunked*; lo corregí y repetí. |
| 6 | 2.ª corrida del E2E sobre la **misma** BD, en modo `monto` | **No sirve como prueba de alteración.** El reloj demo del núcleo ya iba en 2026-11-27, pero el simulador fecha las operaciones con su reloj real (2026-11-26). El archivo del 27 llegó vacío, nada se alteró y el hash era válido: `2 diferencias` (`falta_suiche`). Es un artefacto preexistente de repetir el E2E sobre la misma BD; no se le atribuye al paquete. |
| 7 | Reinicio de los tres servicios con BD **nueva** (`pgdata2`); proxy en modo `monto` (+100 cts al registro 1); E2E | **33 OK + 1 FALLA esperada**: `archivo del suiche con hash SHA-256 verificado → 0 conciliados · 0 diferencias · hash_invalido`. El log del núcleo muestra `WARN … LIQ_S7B_20261126.json del 2026-11-26 en cuarentena`. |
| 8 | Sonda de backoffice (`scratchpad/concil-aud-tools/sonda.py 2026-11-26`) | `estatus hash_invalido`, `hashValido false`, `resultados []`. Pagos 1 (Bs 15.000,00) y 3 (Bs 10.000,13) siguen **CAPTURADO**; ninguno en CONCILIADO, CON_DIFERENCIA ni REVERSADO. **1 caso** `diferencia/alta/abierto` sin pago. Auditoría: `CONCILIACION_ARCHIVO_EN_CUARENTENA` ×1, ningún `CONCILIACION_DIFERENCIA` ni `CONCILIACION_EJECUTADA`; `cadenaIntegra: true`. Log: `scratchpad/concil-aud-sonda-1.log` |
| 9 | Proxy en modo `pasar` (el suiche ya entrega el archivo íntegro); `POST` y `GET /backoffice/conciliaciones` del mismo día | Los dos siguen en `hash_invalido`/`false`. El proxy registra **una sola descarga** del 2026-11-26: no se volvió a descargar. Sigue habiendo 1 caso y los pagos siguen CAPTURADO. Log: `scratchpad/concil-aud-sonda-2.log` |
| 10 | Proxy en modo `malformado`: inyecta un registro sin `linea` en el archivo del 2026-11-25 (hash, por tanto, inválido); `POST /backoffice/conciliaciones` | **`500 ERROR_INTERNO`**. `NullPointerException: Cannot invoke "java.lang.Number.intValue()"` en `SuicheHttp`. `GET` → `sin_archivo`. **Sin cuarentena, sin caso y sin auditoría**; tampoco hubo efectos de dinero. Es H-01. Log: `scratchpad/concil-aud-sonda-3-malformado.log` |
| 11 | Apagado: `TaskStop` y `Stop-Process` solo de **mis** PID (filtrados por la ruta de mi snapshot o scratchpad) | `Get-NetTCPConnection` sin escuchas en 18080/18090/18091/15496; **0** `postgres.exe` con mi directorio de datos. No toqué `backend/data/` ni 8080/8090, ni procesos ajenos. |
| — | `mocks/simuladores ./mvnw test`, `flutter analyze/test` | **NO EJECUTADO**: este paquete no toca simuladores ni la app (el backoffice no está en Flutter ni en `FakeApi`). Los cambios Flutter del árbol son del paquete IA. |
| — | GitHub Actions | **NO EJECUTADO**: no hay permiso de push. |

---

## 4 · Tabla de hallazgos

| ID | Severidad | Archivo:línea | Regla | Resumen |
|---|---|---|---|---|
| H-01 | **MEDIO** | `backend/src/main/java/ve/impulsatech/ahorramas/pagos/adaptador/salida/externos/SuicheHttp.java:88-95` | R-19, U-14 (caso + auditoría ante hash inválido) | Un archivo alterado **y** malformado revienta en el parseo antes de llegar a la cuarentena: 500, sin caso, sin auditoría y vuelve a descargarse en cada reintento |
| H-02 | **MEDIO** | `ServicioConciliacion.java:67-75`; `PersistenciaPagosJdbc.java:214-225` | R-19 (conciliación diaria, OE4), operación | No hay remediación para una fecha en cuarentena: sus pagos quedan CAPTURADO para siempre y una diferencia legítima de ese día nunca se reversa |
| H-03 | BAJO | `ServicioConciliacion.java:140-142` | Tests (G), R-19 | La rama `recibido → hash_invalido` no tiene prueba y deja mezclados registros (y posibles resultados) del intento previo bajo el estatus de cuarentena |
| H-04 | BAJO | `ConciliacionHashInvalidoIntegracionTest.java:53-56`; `SistemasExternosFalsos.java:284-290` | Tests (G) | La prueba inyecta `hashValido=false` en el doble: ninguna prueba automática ejercita el cálculo real del SHA-256 de `SuicheHttp` con un archivo alterado |
| H-05 | BAJO | `ServicioConciliacion.java:136,148,153`; `ServicioBackoffice.java:95`; `index.html:127-131` | Seguridad (D), datos no confiables | Campos de cabecera no confiables (nombre, totales) van sin acotar ni sanear al log, a la auditoría, a la descripción del caso y a la vista "Monto liquidado" |
| H-06 | BAJO | `docs/arquitectura.md:69`, `:130` | H (docs), CLAUDE §0.7 | La tabla de eventos no lista `ArchivoLiquidacionRechazado` y la fila R-19 no menciona la cuarentena (el Carpintero lo difiere a R10) |
| H-07 | INFO | `SuicheHttp.java:89-91`; `contrato-simuladores.md` §3 | R-19, U-13 | El hash solo cubre `registros` (la cabecera no se verifica) y no autentica al emisor. Es residual, el Carpintero lo declaró y queda para S4 |
| H-08 | INFO | `ServicioConciliacion.java:65,166`; `ServicioBackoffice.java:97` | — | Confirmaciones y notas menores: archivos anteriores a V12, `synchronized` solo por JVM, `tipo=diferencia` |

---

## 5 · Detalle por hallazgo

### H-01 · MEDIO · Un archivo alterado y malformado esquiva la cuarentena

- **Evidencia (verificado en código y ejecutando).** `SuicheHttp.liquidacion` calcula `hashValido` (`:91`) y **después** convierte cada registro sin manejar errores (`:92-95`: `((Number) r.get("linea")).intValue()`, `(String) …`, `OffsetDateTime.parse(…)`). Si el contenido alterado también rompe la forma (falta un campo, cambia un tipo o una fecha no se puede leer), la excepción sale del adaptador antes de que `ServicioConciliacion.conciliar` (`:73`) evalúe `hashValido`.
- **Escenario (paso 10 de la evidencia).** El archivo del 2026-11-25 llevaba un registro sin `linea`. Resultado: `500 ERROR_INTERNO` y NPE. No queda fila `hash_invalido`, ni `CONCILIACION_ARCHIVO_EN_CUARENTENA`, ni caso en el backoffice. Como no se guardó nada, cada `POST` y cada corrida del worker (`WorkerPagos.java:41`) vuelven a descargar y a fallar. El worker solo deja un `log.error`.
- **Impacto.** No mueve dinero: falla antes de cualquier efecto, y eso está bien. Pero U-14 exige cuarentena, caso y auditoría ante un hash inválido, y aquí el hash **es** inválido. Quien manipula el archivo puede suprimir la alerta con solo romper la forma. Tampoco es un comportamiento de contrato: el contrato promete `hash_invalido`, no un 500.
- **Recomendación.** En `SuicheHttp`, si `!hashValido`, no parsear el contenido no confiable: devolver `ArchivoLiquidacion` con `registros = List.of()`. La cuarentena no los usa (`ServicioConciliacion.java:135-156` solo lee la cabecera). Hay una alternativa complementaria para cuando el hash es válido pero la forma no: envolver el parseo y traducir el error en un `ErrorNegocio.servicioExterno` explícito, en vez de NPE y 500.
- **Test sugerido.** Una prueba de adaptador (`SuicheHttp` + `MockRestServiceServer`) con un registro sin `linea` y el hash sin recalcular debe devolver `hashValido=false` sin lanzar. Y una prueba de integración, al estilo de `ConciliacionHashInvalidoIntegracionTest`, que confirme `hash_invalido` + caso + auditoría para ese archivo.

### H-02 · MEDIO · No hay remediación para una fecha en cuarentena

Es el riesgo que el Carpintero declaró en `-cambios.md` §5.1. Se pedía evaluar si es aceptable o si bloquea la operación.

- **Evidencia.** `conciliar` corta en `:67-70` para cualquier estatus distinto de `recibido`. Ningún endpoint ni migración permite re-conciliar o rehabilitar la fecha. `PATCH /backoffice/casos/{id}` (`BackofficeController.java:102`) solo cierra el caso. El mutante M3 (paso 4) muestra además que "re-ejecutar" ingenuamente tampoco serviría: la fila en cuarentena no tiene `registro_liquidacion`, así que insertar resultados viola la FK `(id_archivo, linea)` de `V4__pagos.sql:127`. La remediación necesita diseño, no un simple reintento.
- **Para la demo: no bloquea.** El simulador siempre firma bien su archivo (`contrato-simuladores.md` §3) y el E2E normal da `procesado` (paso 5). La cuarentena solo aparece si alguien altera el archivo.
- **Para la operación: sí es un bloqueo real de conciliación.** Una corrupción transitoria (un *proxy*, un bug del suiche o un truncado) deja ese día **sin conciliar para siempre**. Sus pagos quedan en `CAPTURADO` y nunca llegan a `CONCILIADO`, lo que choca con el "100 % conciliado" de OE4 en operación real. Peor: si el archivo íntegro del día trae una diferencia legítima (escenarios `,99` o `,98`), el reverso al usuario (CLAUDE §4.4, F2) **nunca** se ordena. La única salida hoy sería tocar la BD a mano, sin auditoría.
- **Recomendación.** Aceptarlo por escrito para S3 (MVP académico), con un plan concreto para S4: re-conciliación con doble control (`conciliacion` + `admin`), justificación en auditoría (`CONCILIACION_CUARENTENA_LIBERADA`), descarga nueva que exija hash válido y un modelo de datos que lo permita sin editar la fila histórica. Un ejemplo de modelo: una versión de archivo por fecha, con `fecha_liquidacion` única solo entre filas no rechazadas (índice único parcial) y la fila en cuarentena preservada.
- **Test sugerido (para el fix futuro).** Archivo en cuarentena → liberación con doble control → archivo íntegro concilia → la fila y el evento de cuarentena se conservan; sin doble control → `403`.

### H-03 · BAJO · Rama `recibido → hash_invalido` sin prueba y con estado mezclado

`ServicioConciliacion.java:140-142` reutiliza `idPrevio` cuando un intento anterior dejó la fila en `recibido`. Esa fila solo existe si la primera descarga tuvo hash **válido** (`:76-77`), así que ya trae sus `registro_liquidacion` y quizás resultados y transiciones parciales (cada uno va en su propia transacción, `:96-109`). Marcarla `hash_invalido` deja datos de un archivo íntegro bajo el estatus de cuarentena, y la consulta (`:167-171`) mostraría resultados parciales con `hashValido=false`. Es conservador y no produce nuevos efectos, pero ninguna prueba lo cubre: un mutante que omita el `UPDATE` no se detectaría.

- **Recomendación.** Probar ese camino (insertar `recibido` y luego un archivo inválido) y documentar en el caso que la fila tenía un intento previo.

### H-04 · BAJO · La prueba no ejercita el detector real del hash

`ConciliacionHashInvalidoIntegracionTest` construye `ArchivoLiquidacion(..., hashValido=false, ...)` en `SuicheFalso` (`SistemasExternosFalsos.java:284-290`). Es un buen diseño para el servicio, y los mutantes M1–M3 demuestran que la prueba discrimina. Pero ninguna prueba automática verifica que `SuicheHttp` marque `false` cuando se altera un registro. El E2E solo cubre el camino válido (`prueba_e2e.py:210`). Mi paso 7 lo cubrió a mano con el proxy.

- **Test sugerido.** Una prueba de adaptador con `MockRestServiceServer`: un archivo con hash correcto da `true`; el mismo con `montoCts+100` da `false`; las mayúsculas en el hash siguen dando `true`. Se puede unir a la de H-01.

### H-05 · BAJO · Cabecera no confiable sin acotar ni sanear

- `log.warn` con `archivo.nombreArchivo()` sin neutralizar CR/LF (`:136`), lo que permite inyectar líneas en el log.
- La auditoría guarda `nombreArchivo` y `hashDeclarado` completos (`:148-149`), y el evento y la descripción del caso usan el nombre sin recortar (`:153`; `ServicioBackoffice.java:95`). Un archivo con un nombre de MB entra tal cual al ledger de auditoría y al caso. Solo la columna se recorta a 120 (`PersistenciaPagosJdbc.java:218`).
- La SPA muestra "Registros" y "Monto liquidado" declarados por un archivo en cuarentena (`index.html:127-130`) como si fueran datos firmes. En el paso 8: `montoTotalCts 3500090`. La SPA escapa con `esc()`, así que no hay XSS.
- **Recomendación.** Recortar y sanear `nombreArchivo`/`hashDeclarado` (p. ej. 120 y 64 caracteres, sin caracteres de control) antes del log, la auditoría y el evento. En la vista, rotular "declarado (no verificado)" cuando `estatus = hash_invalido`.

### H-06 · BAJO · Documentación de arquitectura sin sincronizar

`docs/arquitectura.md:69` (tabla de eventos) no lista `ArchivoLiquidacionRechazado | pagos | backoffice (abre caso)`. La fila R-19 (`:130`) no menciona la cuarentena, V12 ni la nueva prueba. CLAUDE §0.7 pide actualizar los docs existentes que el cambio toca. El Carpintero lo difiere a R10 (`-cambios.md` §5.7). Es aceptable si R10 lo cierra, pero queda abierto.

### H-07 · INFO · Alcance del hash (residual declarado)

El SHA-256 solo cubre `registros` (`SuicheHttp.java:89-91`, coherente con `contrato-simuladores.md` §3). Por eso `fechaLiquidacion`, `totalRegistros`, `montoTotalCts` y `nombreArchivo` no se verifican, y un hash recibido en la misma respuesta no autentica al emisor. Ya está documentado (U-13 y `-cambios.md` §5.2). Para S4: verificar la consistencia de la cabecera (`totalRegistros == registros.size()`, la suma de montos y la fecha pedida) y firma/MAC del archivo.

### H-08 · INFO · Confirmaciones y notas menores

- Los archivos anteriores a V12 con hash inválido se reportan con `hashValido=true` (`:166`). Está declarado y no hay datos reales.
- `synchronized` (`:65`) serializa solo dentro de una JVM. Con el worker separado (`ahorra.worker.habilitado`), dos instancias podrían descargar a la vez. En la cuarentena, el `UNIQUE (fecha_liquidacion)` hace que la segunda transacción revierta completa (fila, auditoría y evento salen juntos del outbox), así que no hay doble caso.
- `tipo=diferencia` con `clave_origen = conc-hash:<fecha>` (`ServicioBackoffice.java:97`) no choca con `conc:<fecha>:<id>`. Es aceptable sin migrar `backoffice`.

---

## 6 · Lo que está bien (verificado)

- **Cuarentena antes de cualquier efecto.** `ServicioConciliacion.java:73-75` retorna antes de `insertarArchivo` (que guardaría los registros), de `Conciliador.conciliar`, de `insertarResultado`, de `procesador.transicion`, de `reversarEnSuiche` y de `DiferenciaConciliacion`. Lo verifiqué en código, con el mutante M1 y en E2E real con un archivo alterado (paso 8: 0 transiciones, 0 reversos y ningún `CONCILIACION_DIFERENCIA`).
- **La invalidez no se lava.** El reintento y el `GET` conservan `hash_invalido`, sin nueva descarga (pasos 3, 4 y 9). `hashValido` se deriva del estatus persistido (`:166`).
- **R-10.** No hay `UPDATE` ni `DELETE` en `mensaje_suiche`, `historial_estado_pago` ni `auditoria.evento`; la auditoría recibe un solo evento, con la cadena íntegra (`cadenaIntegra: true`). `archivo_liquidacion` no es ledger (V4 no le pone trigger), así que su `UPDATE` de estatus ya existía y es legítimo.
- **R-14.** La máquina de estados no cambia. Con un archivo íntegro, el camino es el de siempre: CAPTURADO → CON_DIFERENCIA → REVERSADO y CAPTURADO → CONCILIADO (control de la prueba). OE4 1/1 en verde.
- **V12** es nueva y no edita migraciones aplicadas. El nombre `archivo_liquidacion_estatus_check` coincide con el que PostgreSQL genera para el CHECK de columna de V4. El nuevo CHECK cubre los cuatro estatus que el código escribe (`recibido`, `procesado`, `con_diferencias`, `hash_invalido`); `sin_archivo` solo es respuesta y nunca se persiste. `hash_invalido` (13) cabe en `VARCHAR(16)`. La migración se aplicó sobre BD nueva en las pruebas y en E2E.
- **Límites de módulos.** El evento vive en `pagos.api` y el backoffice lo consume con `@ApplicationModuleListener` (outbox: se publica en la misma transacción que la fila y la auditoría). `ArquitecturaTest` 6/6.
- **Caso único por día**: `clave_origen UNIQUE` + `ON CONFLICT DO NOTHING`. Lo comprobé en la prueba y en E2E: un caso tras el reintento.
- **La prueba discrimina.** Tres mutantes independientes (M1, M2 y M3) la hacen fallar.
- **Contratos.** `contrato-api.md` §9 y `contrato-simuladores.md` §3 coinciden con el comportamiento observado, salvo el caso malformado de H-01.
- **La entrega es honesta.** La evidencia de `-cambios.md` coincide con la mía: 151 pruebas, 1 omitida, y el control negativo da `con_diferencias`.

## 7 · Condiciones para aprobar

1. **H-01:** fix (no parsear el contenido cuando el hash es inválido, o tratar el error de forma como fallo de integridad) + prueba de adaptador/integración con un archivo malformado.
2. **H-02:** aceptación escrita del usuario para S3 con un plan de remediación con doble control para S4, registrada en `2026-11-26-s3-decisiones.md`; o bien implementarla.
3. BAJO H-03 a H-06: fix o justificación del Carpintero (H-06 puede cerrarse en R10).
4. Nueva ronda de doble auditoría sobre el diff de corrección.

---
---

# Ronda 2 (Fase E) · Auditor-Claude · 2026-11-27

| Campo | Valor |
|---|---|
| Objeto | Diff de corrección E-1…E-4 (`2026-11-26-s3-concil-cierre.md` §5) entregado en `-cambios.md` "Ronda 2 (Fase E)" |
| Independencia | No existe `-auditoria-codex.md` (U-16); no leí ningún informe externo. No confié en el resumen del Carpintero: re-ejecuté todo en mi copia |
| **Veredicto ronda 2** | **APROBADO CON OBSERVACIONES**: 0 CRÍTICO · 0 ALTO · 0 MEDIO abiertos (H-02 aceptado, U-19) · BAJO 3 · INFO 3 |
| Tope del ciclo | `PENDIENTE_DE_AUDITORIA_EXTERNA` (U-16; pagos, conciliación y migración exigen doble auditoría) |

## R2-1 · Alcance y copia auditada

- Copia aislada `scratchpad/snap-concil-r2-auditor-claude/`. `diff -rq backend/src` contra el árbol principal: **idéntica**, salvo
  `PersistenciaSqlLiteralIntegracionTest.java`. Ese archivo es del paquete SQL (ronda 2), lo modificaron en el árbol principal a las 10:28,
  después de la copia, y queda fuera de alcance. Al terminar, volví a comparar con `cmp` los 8 archivos del paquete: siguen idénticos.
- Diff auditado: `SuicheHttp.java` (completo), `ServicioConciliacion.java` (completo), `pagos/dominio/TextoNoConfiable.java` (nuevo),
  `static/backoffice/index.html:129-130`, `SuicheHttpLiquidacionTest.java` (nuevo, 8 casos), `TextoNoConfiableTest.java` (nuevo, 7 casos),
  `ConciliacionHashInvalidoIntegracionTest.java:153-268` (3 métodos nuevos), `docs/contrato-api.md:309-312` y `docs/contrato-simuladores.md:155-158`.
  Los sha256 de `SuicheHttp.java` (`d9a6a479…62bfda`) y `ServicioConciliacion.java` (`e759d674…d9a68`) coinciden con los declarados en `-cambios.md` R2.3.
- Vecinos abiertos: `PersistenciaPagosJdbc.java:215-230`, `ServicioBackoffice.java:92-98`, `V4__pagos.sql:97-131`, `V8:17-31` (`descripcion TEXT`),
  `V12` (sin cambios; **no hay migración nueva**, Flyway llega a v12), `ManejadorErrores.java:39,68,85`, `WorkerPagos.java:38-45`,
  `PruebaIntegracion`, `ClienteApi` y `SistemasExternosFalsos.SuicheFalso`.

## R2-2 · Contexto leído (ronda 2)

`CLAUDE.md` y `AGENTS.md` completos. `README.md`, `PRODUCT.md` y `DESIGN.md`, solo lo que afecta a la SPA del backoffice; no cambiaron
desde la ronda 1. `docs/arquitectura.md`: R-10, R-14…R-19 y la tabla de eventos. `contrato-api.md` §9 y `contrato-simuladores.md` §3.
`2026-11-26-s3-contexto-mesa.md`, `-decisiones.md` (U-14, U-16, U-19), `-concil-cierre.md` completo, `-concil-cambios.md` completo
(incluida la "Ronda 2"), mi informe de la ronda 1 y las evidencias `evidencias/concil/ronda2-*` del Carpintero. No consulté `Documentos/`.

## R2-3 · Evidencia ejecutada (todo en mi copia o en el scratchpad; puertos 18080/18090/18091/15499)

| # | Comando | Resultado real |
|---|---|---|
| 1 | `snap…/backend && ./mvnw -B test` | **BUILD SUCCESS: 172 ejecutadas, 0 fallos, 0 errores, 1 omitida** (`EvaluacionLlmVivoTest`, por diseño). `ArquitecturaTest` 6/6, **OE4 1/1**, `PagosTdcIntegracionTest` 5/5, `ConciliacionHashInvalidoIntegracionTest` 4/4, `SuicheHttpLiquidacionTest` 8/8, `TextoNoConfiableTest` 7/7. Flyway: `now at version v12`. Coincide con la cifra del Carpintero (172/0/0/1). Log: `scratchpad/concil-r2-aud-suite.log` |
| 2 | **M-E1** (parsear sin protección **antes** de decidir por el hash, como en la ronda 1) + **M-E2** (omitir el `UPDATE` de `ServicioConciliacion.java:151`) | **5 fallos**: casos 4, 5, 6 y 7 del adaptador; E-2 en `:221` (`estatus` ≠ `hash_invalido`) |
| 3 | **M-E3** (sin `TreeMap`: no se ordenan las llaves en `SuicheHttp.java:128`) + **M-E4** (sin `TextoNoConfiable.acotar` en `:139-140`) | **4 fallos**: casos 1, 3 y 7; E-4 en `:260` |
| 4 | **M-E1c** (mutante propio): sin la guarda de `null` **y** sin el `catch` de `hashCoincide` (`:128-132`) | **1 fallo**: caso 6 (vuelve el NPE de la ronda 1). Si se quita solo la guarda de `null`, el `catch` lo absorbe: es defensa en profundidad |
| — | Restauración | `cp` desde el árbol principal y `cmp`: idénticos, 0 marcas `MUTANTE` |
| 5 | **Sondas propias**: dos clases temporales en la copia, borradas después. Ver R2-4 | Adaptador A1–A10 e integración I1–I5. Extracto: `evidencias/concil/ronda2-auditor-claude-sondas.txt` |
| 6 | E2E. Simuladores en 18090; `proxy_alterador.py` extendido en 18091 (modos nuevos `nulo`, `noobjeto`, `cabecera` y `hostil`); núcleo `java -jar` en 18080 con `AHORRA_SIMULADORES_URL=:18091` y BD embebida **nueva** en `scratchpad/concil-r2-aud-e2e/run1` (15499). Modo `pasar`: `prueba_e2e.py --nucleo :18080 --simuladores :18090` | **34 `[OK ]`, "TODO OK"**: `3 conciliados · 0 diferencias · procesado` |
| 7 | Misma BD, fechas pasadas con `POST /backoffice/conciliaciones` (sonda) | **`malformado`** (registro sin `linea`, 2026-11-25): **200 `hash_invalido`**, 1 caso, 1 `CONCILIACION_ARCHIVO_EN_CUARENTENA` (`intentoPrevio:false`) y `cadenaIntegra:true`. Un 2.º `POST` en `pasar` sigue en `hash_invalido`; el proxy registra **una sola descarga**. **`nulo`** (2026-11-24): igual, 200 `hash_invalido` + caso + auditoría. **`noobjeto`** (`registros:[…, 1]`, 2026-11-23): **502 `SERVICIO_EXTERNO`**, `GET` → `sin_archivo`, 0 casos, 0 auditoría. **`cabecera`** (`totalRegistros:"no-numerico"`, 2026-11-22): **502**, `sin_archivo`; luego `pasar` → **200 `procesado`**, así que el reintento queda abierto y no se persistió nada. **`hostil`** (nombre `LIQ\r\nFALSO WARN …` + U+2028 + U+202E + 10 000 `X`, 2026-11-21): 200 `hash_invalido`; fila, auditoría, caso y log con el **mismo** nombre de 120 caracteres sin controles; el WARN del log ocupa una sola línea |
| 8 | Reinicio de los tres servicios con BD **nueva** (`run2`), modo `monto` (+100 cts al registro 1, hash intacto); E2E | **33 OK + 1 FALLA esperada**: `0 conciliados · 0 diferencias · hash_invalido`. Sonda: pagos 1 (Bs 15.000,00) y 3 (Bs 10.000,13) siguen **CAPTURADO**; 0 CONCILIADO, 0 CON_DIFERENCIA, 0 REVERSADO; auditoría de conciliación = solo `CONCILIACION_ARCHIVO_EN_CUARENTENA` ×1; `cadenaIntegra:true`; 1 caso. Un 2.º `POST` en `pasar` sigue en `hash_invalido` **sin nueva descarga** |
| 9 | Núcleo: `grep " ERROR \|ERROR_INTERNO\|NullPointer"` en los logs de run1 y run2 | **0**. Ningún 500 en ningún modo (en la ronda 1, el modo `malformado` daba 500 por un NPE) |
| 10 | Apagado: `Stop-Process` solo de `java.exe`, `python.exe` y `postgres.exe` cuya línea de comando contiene mi snapshot o `concil-r2-aud` | 0 procesos míos vivos y 0 escuchas en 18080/18090/18091/15499. No toqué 8080/8090, `backend/data/` ni procesos ajenos |
| — | `mocks/simuladores ./mvnw test`, `flutter analyze/test` | **NO EJECUTADO**: la ronda 2 no toca simuladores, app ni `FakeApi` (el backoffice es la SPA estática del núcleo). Sí empaqueté el simulador para el E2E |
| — | GitHub Actions | **NO EJECUTADO**: no hay permiso de push |
| — | SPA en navegador | **NO EJECUTADO** (no hice la verificación visual). Los rótulos están verificados en código: `index.html:129-130` |

Extracto de las evidencias 6–9 y de los mutantes: `evidencias/concil/ronda2-auditor-claude-e2e-mutantes.txt`. Los logs completos están en
`scratchpad/concil-r2-aud-evid/`.

## R2-4 · Resultados de las sondas (lo que las pruebas del Carpintero no cubren)

| Sonda | Entrada | Resultado real |
|---|---|---|
| A1 / A2 | Hash inválido con un elemento **no objeto** en `registros` (`[1, {…}]`), o con `registros: {}` | `ErrorNegocio SERVICIO_EXTERNO` (502), **sin cuarentena** |
| A3 / A3b | Hash inválido con `totalRegistros: "x"` o `null` | 502, sin cuarentena (L-1 declarado) |
| A10 | Cuerpo truncado | 502 |
| A4 / A4b | **Hash válido** con `montoCts: 123400.7` o `linea: 1.9` | **Se acepta**, `hashValido=true`, y se trunca en silencio a `123400` y `1` |
| A8 | Hash válido con `estado: "pendiente"` | El adaptador lo acepta. En integración (I2): **409 `CONFLICTO`** por el CHECK `V4:114`, con 0 filas |
| I4 | Hash válido con `referenciaSuiche` de 41 caracteres | **409 `CONFLICTO`** (`VARCHAR(40)`, `V4:111`), 0 filas |
| A5 / I1 | Sustitutos UTF-16 solitarios en el nombre y en el hash | `\p{Cs}` no se filtra, pero la cuarentena **no falla**: 200 `hash_invalido`, con fila y auditoría (el JDBC los convierte en `?`) |
| A6 / I5 | `hashArchivo: null` o `nombreArchivo: null` | Cuarentena correcta. La fila guarda `(sin nombre)`; la auditoría y el log guardan `null` |
| A7 | Llave duplicada en un registro | Se queda con el último valor, y el hash se calcula sobre ese mismo valor, así que lo que se interpreta es lo que se verifica. Correcto |
| A9 | Hash inválido con valores anidados arbitrarios | No lanza: `false` y `registros` vacío |
| I3 | Nombre hecho solo de controles, `totalRegistros: -5`, `montoTotalCts: Long.MIN_VALUE` | 200 `hash_invalido`, nombre `""`, total 0 en la fila (`-5` en la auditoría) y monto declarado tal cual (la SPA lo rotula "no verificado") |

## R2-5 · Estado de los hallazgos de la ronda 1

| ID | Ronda 1 | Corrección | Verificación en ronda 2 | Estado |
|---|---|---|---|---|
| H-01 | MEDIO | E-1 | `SuicheHttp.java:103-108`: con hash inválido devuelve la cabecera y `registros=List.of()` **sin interpretar**. `hashCoincide` (`:123-133`) no lanza (guarda de `null` + `catch`). Con hash válido, el parseo va dentro de `try` (`:110-114`) y da 502. Mutantes M-E1 y M-E1c mueren. En E2E, `malformado` y `nulo` dan **cuarentena + caso + auditoría, sin 500**, y no hay nueva descarga | **CERRADO**. Queda el residual R2-02 (forma rota a nivel de tipos JSON) |
| H-02 | MEDIO | — | No lo reabro: el usuario lo aceptó (U-19) con el plan de doble control del cierre §4.2 | **ACEPTADO (U-19)** |
| H-03 | BAJO | E-2 | `ServicioConciliacion.java:142-166`: misma fila, `intentoPrevio` e `idArchivoPrevio` en la auditoría, `motivo` en el caso y la firma del evento intacta. Prueba `:210` sobre el repositorio real; el mutante M-E2 muere | **CERRADO** |
| H-04 | BAJO | E-3 | La prueba usa una canonicalización propia (cadenas escritas a mano) y un cuerpo con otro orden de llaves y espacios; no usa `ServicioCifrado` como oráculo. M-E3 mata los casos 1, 3 y 7. En E2E, `pasar` da `procesado` con el simulador real y `monto` da `hash_invalido` | **CERRADO** |
| H-05 | BAJO | E-4 | `TextoNoConfiable.java:17,23-39` (`\p{Cc}`, `\p{Cf}`, U+2028/2029; recorte sin partir pares) se aplica una sola vez en `cuarentena` (`:138-141`). En E2E, `hostil` da el mismo valor de 120 caracteres en fila, auditoría, evento/caso y log (una línea). SPA: `index.html:129-130` rotula "(declarado, no verificado)". M-E4 muere | **CERRADO** (ver la nota de R2-03) |
| H-06 | BAJO | Diferido a R10 (plan D-12) | `docs/arquitectura.md` todavía no menciona `ArchivoLiquidacionRechazado` ni `hash_invalido` (0 coincidencias) | **ABIERTO, diferido** (cierre §6.1) |
| H-07 | INFO | S4 | Sin cambios: residual declarado | INFO |
| H-08 | INFO | — | Sin cambios | INFO |

**Contratos.** `contrato-api.md:309-312` y `contrato-simuladores.md:155-158` describen bien los casos alterado, `null`, campo faltante,
fecha ilegible, hash válido con registro incompleto y cuerpo ilegible. Hay dos imprecisiones (R2-01 y R2-02).

## R2-6 · Hallazgos nuevos

| ID | Severidad | Archivo:línea | Regla | Resumen |
|---|---|---|---|---|
| R2-01 | BAJO | `SuicheHttp.java:135-138`; `PersistenciaPagosJdbc.insertarArchivo`; `V4__pagos.sql:111,114`; `contrato-api.md:311-312` | Contrato §9 ("hash válido y formato inválido ⇒ 502"), R-01 (cts enteros) | Con hash válido, la validación de forma es parcial. Los números fraccionarios se **truncan en silencio** (`longValue()`/`intValue()`) y los valores fuera de dominio dan **409 CONFLICTO**, no 502 |
| R2-02 | BAJO | `SuicheHttp.java:77-78,93-99`; `contrato-api.md:309`; `contrato-simuladores.md:157` | U-14, contrato §9 | El residual L-1 es **más amplio** que "cabecera rota". Un archivo alterado con un elemento no objeto en `registros`, o con `registros` que no es un arreglo, da 502 sin cuarentena, y el contrato promete cuarentena para "alterado **o malformado**" |
| R2-03 | INFO | `TextoNoConfiable.java:17`; `PersistenciaPagosJdbc.java:217-218`; `ManejadorErrores.java:39`; `WorkerPagos.java:38-45` | — | Notas menores y confirmaciones (detalle abajo) |

### R2-01 · BAJO · Con hash válido, la forma solo se valida en parte

- **Evidencia (sondas A4, A4b, A8, I2 e I4).**
  - `registro()` (`:136-137`) convierte con `((Number) …).longValue()` / `.intValue()`. Por eso `montoCts: 123400.7` se convierte en 123400 y `linea: 1.9` en 1, sin error. Un `BigInteger` mayor que 2^63 **desbordaría** en silencio (por inspección de `Number.longValue()`; no lo ejecuté).
  - Los valores que el esquema rechaza (`estado` ∉ {capturado, reversado}, `V4:114`; `referenciaSuiche` > 40, `V4:111`) pasan el adaptador y revientan en `insertarArchivo`. El resultado es **409 `CONFLICTO` "entra en conflicto con datos existentes"** (`ManejadorErrores.java:68`), cuando el contrato nuevo promete 502.
- **Impacto.**
  - **Bajo:** el contenido lleva un hash válido, así que es el propio suiche el que declara mal (y U-13/H-07 ya admiten que un atacante que recalcula el hash puede poner cualquier valor).
  - No hay persistencia parcial (I2 e I4: 0 filas, gracias a `tx.execute`), no hay efectos de dinero y el reintento queda abierto.
  - Pero un monto fraccionario de céntimos se acepta y se trunca, en vez de rechazarse: va contra el espíritu de R-01 y puede ocultar una diferencia menor de 1 cto. Y el 409 confunde al operador.
- **Es preexistente:** el cast es el mismo de la ronda 1. Lo que cambió es que el contrato ahora promete 502 para "formato inválido".
- **Recomendación.**
  - En `registro()`, aceptar solo `Integer`/`Long`, o `BigInteger`/`BigDecimal` con `longValueExact()`/`intValueExact()`.
  - Validar `estado ∈ {capturado, reversado}` y los largos del esquema (40/64).
  - Cualquier violación ⇒ `servicioExterno(FORMATO_INVALIDO)`.
  - Puede ir a S4 o a una corrección menor; no bloquea.
- **Tests sugeridos:** casos 9–11 en `SuicheHttpLiquidacionTest`: hash válido con `montoCts` fraccionario, con `estado` desconocido y con `referenciaSuiche` de 41 caracteres. Los tres deben dar `SERVICIO_EXTERNO`.

### R2-02 · BAJO · L-1 es más amplio de lo declarado (evaluación pedida)

- **Evidencia.**
  - En E2E, el modo `noobjeto` da 502, `sin_archivo`, 0 casos y 0 auditoría. Lo mismo dan las sondas A1, A2, A3, A3b y A10.
  - La causa es el DTO tipado (`ArchivoDto`, `:77-78`): Jackson falla antes de que se pueda calcular el hash, no solo con la cabecera rota (lo declarado en `-cambios.md` R2.6.1), sino también con **cualquier elemento de `registros` que no sea objeto**, aunque la cabecera esté intacta.
  - El caso 8 lo exigía así el propio cierre (`registros: ["x"]` ⇒ 502). Pero choca con la regla 1 del cierre §5 E-1 ("`null` u otros tipos en `registros` ⇒ hash que no coincide") y con el texto del contrato ("alterado **o malformado** ⇒ cuarentena").
- **Evaluación del residual (L-1 y su ampliación): ACEPTABLE para S3.**
  1. **Cero efectos:** nada se persiste (en `cabecera` → `pasar` se llega a `procesado`) y no hay transiciones ni reversos.
  2. **No da poder nuevo al atacante.** Quien puede alterar el archivo en tránsito también puede cortar la conexión o truncar el cuerpo (A10), y eso da el mismo 502. La diferencia entre cuarentena y 502 en estos casos es de **trazabilidad**, no de integridad.
  3. **La trazabilidad sí es débil.** El 502 de un `POST` manual no deja **ninguna** línea en el log del núcleo (`ManejadorErrores` no registra `SERVICIO_EXTERNO`: 0 coincidencias en mi log). El worker corre **una vez al día**, solo sobre "ayer", sin reintento, y solo deja un `log.error` (`WorkerPagos.java:38-45`). Un día puede quedar `sin_archivo` sin caso ni auditoría. Eso matiza el "queda rastro" del cierre §4.1.
- **Recomendación.**
  - **(a) Contrato** (corrección de texto, en cualquier ronda): precisar en §9 y §3 que "malformado" significa "registros con campos faltantes, ilegibles o `null`". Si un elemento no es un objeto, si `registros` no es un arreglo o si la cabecera no se puede leer, el resultado es 502 sin registrar.
  - **(b) S4 / R8:** deserializar `registros` sin tipo (`List<Object>` o `JsonNode`) para que esas roturas también vayan a cuarentena. Además, abrir un caso o un evento de auditoría (`CONCILIACION_FALLIDA`) cuando la conciliación diaria falla con `SERVICIO_EXTERNO`, y reintentar el worker.
  - Que el Carpintero-B lo registre en R8 junto con L-1.
- **Test sugerido (para S4):** `registros: [1, {…}]` con hash sin recalcular ⇒ `hash_invalido`. Y en integración: fallo 502 del worker ⇒ caso abierto.

### R2-03 · INFO · Notas y confirmaciones

- `TextoNoConfiable` no filtra sustitutos solitarios (`\p{Cs}`). No causa daño: en la sonda I1, JDBC los convierte en `?` y la cuarentena se registra (200, fila y auditoría). Opcional: agregar `\p{Cs}` al patrón.
- Con `nombreArchivo = null`, la fila guarda `(sin nombre)` (`PersistenciaPagosJdbc.java:218`) y la auditoría y el log guardan `"null"`. Es una divergencia mínima con "el mismo valor en todos lados"; solo pasa con `null`.
- `catch (RestClientException)` (`SuicheHttp.java:96`) también absorbe `UnknownHttpStatusCodeException` con el mensaje de formato. Es inocuo: sigue siendo 502.
- **Confirmado en código y ejecutando:**
  - **R-10:** sin `UPDATE`/`DELETE` nuevos sobre ledgers, un solo evento de auditoría por cuarentena y `cadenaIntegra:true` en las tres corridas.
  - **R-14…R-19:** máquina de estados, `Conciliador` y OE4 sin cambios. Con un archivo íntegro, la prueba de control (`:136-150`) sigue pasando por CAPTURADO → CON_DIFERENCIA → REVERSADO. OE4 1/1.
  - **Límites de módulos:** `TextoNoConfiable` vive en `pagos.dominio`, es puro (solo `java.util.regex`) y lo usa `pagos.aplicacion`. `ArquitecturaTest` 6/6.
  - **Sin migración nueva:** V12 intacta.
  - La firma de `ArchivoLiquidacionRechazado` no cambia (no altera el outbox).
- Sobre la entrega del Carpintero: coincide con lo que reproduje (172/0/0/1, los mismos 9 fallos de mutantes y los mismos resultados en E2E). Honesta.

## R2-7 · Condiciones y veredicto

- Las condiciones del cierre §7 para levantar OBSERVADO se cumplen:
  1. Suite verde, con `ArquitecturaTest` 6/6, OE4 1/1 y Flyway en v12.
  2. Los cuatro mutantes M-E1…M-E4 (más M-E1c) mueren.
  3. E2E con proxy: `pasar` 34/34; `monto` en cuarentena sin efectos; `malformado` da `hash_invalido` + caso + auditoría, sin 500 y sin nueva descarga.
  4. Los contratos coinciden con lo observado, salvo las imprecisiones de R2-01 y R2-02. La SPA rotula "no verificado" (verificado en código).
- **Veredicto de Auditor-Claude (ronda 2): APROBADO CON OBSERVACIONES.**
  - Pendientes no bloqueantes: R2-01 (BAJO), R2-02 (BAJO; contrato + R8/S4), H-06 (BAJO, R10), H-07, H-08 y R2-03 (INFO).
  - H-02 sigue aceptado por el usuario (U-19).
- **Tope del ciclo:** `PENDIENTE_DE_AUDITORIA_EXTERNA` (U-16). No equivale a `APROBADO` doble.

---
---

# Ronda 3 (E-5, U-21) · Auditor-Claude · 2026-11-27

| Campo | Valor |
|---|---|
| Objeto | E-5: con hash válido, conversión estricta de los registros en `SuicheHttp` (cierra R2-01). Entrega en `-concil-cambios.md`, sección "Ronda 3 (E-5)" |
| Independencia | Codex audita este paquete en paralelo (U-22). **No leí** `2026-11-26-s3-concil-auditoria-codex.md` |
| **Veredicto ronda 3** | **APROBADO CON OBSERVACIONES**. R2-01 queda **CERRADO**; no hay hallazgos nuevos por encima de INFO |
| Estado del paquete | `PENDIENTE_DE_AUDITORIA_EXTERNA` hasta que el cierre consolide el informe de Codex |

## R3-A · Contexto leído y copia auditada

- **Leído:** `-decisiones.md` (U-21 y U-22), `-concil-cierre.md` §9 (§9.2 y §9.3), `-concil-cambios.md` "Ronda 3 (E-5)" y mi sección "Ronda 2". CLAUDE.md y AGENTS.md no cambiaron desde la ronda 2.
- **Copia:** `scratchpad/snap-concil-r3-auditor-claude/`. Al empezar, `diff -rq backend/src` contra el árbol principal no dio diferencias; al terminar, `cmp` de `SuicheHttp.java`, `ServicioConciliacion.java`, `SuicheHttpLiquidacionTest.java` y los dos contratos: idénticos.
  - sha256 de `SuicheHttp.java`: `b2ba3d27…ba16e57`, el mismo que declara el Carpintero.
- **Diff real contra la copia de la ronda 2:** solo cambia `SuicheHttp.java`:
  - `:117-119`: líneas repetidas ⇒ 502;
  - `:140-141`: `ESTADOS_LIQUIDACION`;
  - `:149-181`: `registro()` estricto, `entero()` y `texto()`.
  - `ServicioConciliacion` no cambia y **la rama de hash inválido (`:103-108`) tampoco**.
- **Pruebas:** `SuicheHttpLiquidacionTest` agrega los casos 9-15 (`:180-235`). En cada uno el hash se recalcula sobre la forma alterada con `canon(…)`, una canonicalización propia de la prueba.
- **Vecinos abiertos:**
  - `SuicheService.liquidacion` del simulador (`:170-187`): solo emite `capturado`/`reversado`, montos > 0 (`V4:53`, `monto_cts > 0` del pago) y `referencia` = clave de idempotencia;
  - `SuicheDtos.RegistroLiquidacion` (`int linea`, `long montoCts`);
  - `V4__pagos.sql:108-117`.

## R3-B · Evidencia ejecutada

| # | Comando | Resultado real |
|---|---|---|
| 1 | `snap-concil-r3…/backend && ./mvnw -B test` | **BUILD SUCCESS: 200 ejecutadas, 0 fallos, 0 errores, 1 omitida** (`EvaluacionLlmVivoTest`). `ArquitecturaTest` 6/6, **OE4 1/1**, `ConciliacionHashInvalidoIntegracionTest` 4/4, `SuicheHttpLiquidacionTest` **15/15**, `PagosTdcIntegracionTest` 5/5. Flyway en v12 (sin migración nueva). Coincide con la cifra del Carpintero |
| 2 | **M-E5a** (propio, más acotado que el del Carpintero): vuelven los casts laxos solo en `linea` y `montoCts` | 3 fallos: casos 9, 10 y 13. El M-E5a del Carpintero reemplaza todo `registro()` y por eso tumba 6 casos; los dos son coherentes |
| 3 | **M-E5b**: sin la comprobación de líneas repetidas (`:117`) | 1 fallo: caso 13 en `:219` |
| 4 | **M-E5c** (propio): `entero()` acepta `Double` | 2 fallos: casos 9 y 13. `123400.0` no cuela |
| 5 | **M-E5d** (propio): `BigInteger.longValue()` en lugar de `longValueExact()` | 1 fallo: caso 10 (desborde) |
| 6 | **M-E5e** (propio): sin el dominio de `estado` | 1 fallo: caso 11 |
| 7 | **M-E5f** (propio): sin `linea ≥ 1` ni `monto > 0` | 2 fallos: casos 13 y 14 |
| 8 | **M-E5g** (propio): tope de `referenciaSuiche` en 4000 | 1 fallo: caso 12 |
| 9 | **M-E1-r3** (regresión de la cuarentena): parsear antes de decidir por el hash | **10 fallos**, entre ellos los casos **4, 5 y 6**: la cuarentena con hash inválido sigue **sin interpretar** los registros y las pruebas lo protegen |
| — | Restauración tras cada mutante | `cp` desde el árbol principal y `cmp`: idéntico, 0 marcas `MUTANTE` |
| 10 | **R-01:** `grep -nE "\b(double\|float\|Double\|Float)\b" SuicheHttp.java` | Solo aparecen en los comentarios `:146` y `:170`. No hay ninguna variable, cast ni aritmética de punto flotante: los decimales se rechazan **por tipo** (`instanceof`) |
| 11 | E2E con el simulador **real** y el adaptador estricto. El simulador estaba en **18190** y el núcleo en **18180**: los puertos 18080/18090 los ocupaba otro agente (`snap-seg-r2-…`), no los toqué. BD embebida nueva en el scratchpad (15599), perfil `local` explícito (*) | **34 `[OK ]`, "TODO OK"**: `3 conciliados · 0 diferencias · procesado`. Ningún `ERROR` ni "formato esperado" en el log del núcleo: el archivo genuino pasa la validación estricta |
| 12 | Apagado | Detuve solo los procesos con mi snapshot o `concil-r3-aud-e2e` en la línea de comando: 0 vivos y 0 escuchas en 18180/18190/15599. Los procesos del otro agente en 18080/18090 siguen intactos |
| — | Simuladores `mvnw test`, Flutter, Actions | **NO EJECUTADO**: E-5 no toca simuladores, app ni `FakeApi`, y no hay permiso de push |

(*) El primer arranque sin perfil se detuvo por la guarda de secretos de producción (cambio del paquete Seguridad, fuera de alcance), y
eso es lo esperado. El Carpintero también arrancó el JAR en `local`.

Extracto de la evidencia: `evidencias/concil/ronda3-auditor-claude-evidencia.txt`.

## R3-C · Estado de los hallazgos

| ID | Estado ronda 2 | Verificación ronda 3 | Estado |
|---|---|---|---|
| R2-01 | BAJO | Cerrado por E-5, con hash válido:<br>• `entero()` (`:163-171`) acepta solo tipos enteros, y `BigInteger` con `longValueExact`; `linea` pasa además por `Math.toIntExact`.<br>• `estado` ∈ {capturado, reversado}; `referenciaSuiche` ≤ 40 y obligatoria; `referencia` ≤ 64 y opcional; líneas sin repetir.<br>• Todo dentro del `try` de `:110-114` o con `ErrorNegocio` directo ⇒ `502 SERVICIO_EXTERNO`, sin persistir (no se llega a `insertarArchivo`).<br>• Los 409 de la ronda 2 (sondas I2 e I4) quedan atajados antes: lo cubren los casos 11 y 12, y M-E5e y M-E5g lo demuestran. | **CERRADO** |
| R2-02 | BAJO | Sin cambios de código. Una parte de la precisión de texto que pedí ya está en los contratos: la "forma válida" (`contrato-api.md:312-314`, `contrato-simuladores.md:163-164`). Falta la otra parte: decir que un elemento no objeto o una cabecera ilegible dan 502 sin registrar. El cierre §9.3.2 la asigna a otra rebanada | **ABIERTO** (BAJO, documentado; S4/R8) |
| H-06 | BAJO | `arquitectura.md` sigue pendiente de R10 | ABIERTO, diferido |
| H-07, H-08, R2-03 | INFO | Sin cambios | INFO |
| H-02 | MEDIO | Aceptado por el usuario (U-19); no lo reabro | ACEPTADO |

## R3-D · Observaciones nuevas

**R3-01 · INFO · `SuicheHttp.java:77-78` (`ArchivoDto`). La cabecera sigue con coerción de Jackson.**
- **Qué pasa:** `totalRegistros` (`int`) y `montoTotalCts` (`long`) se deserializan con las coerciones por defecto de Jackson. Lo declara el propio Carpintero en R3.5.1.
- **Por qué es solo INFO:**
  - no entran al `Conciliador`;
  - en cuarentena se rotulan "declarado (no verificado)".
- **El matiz:** con hash válido, la SPA muestra `montoTotalCts` como "Monto liquidado" (`index.html:130`) **sin** haberlo cotejado contra la suma de los registros (C-07/H-07).
- **Para S4:** junto con la consistencia de cabecera, verificar `totalRegistros == registros.size()` y `montoTotalCts == Σ montoCts`; si no coinciden, ⇒ 502.

**Confirmaciones:**
- Exigir `montoCts > 0` y `linea ≥ 1` es más estricto que el esquema, pero coherente con el simulador: los pagos tienen `monto_cts > 0` (`V4:53`) y un reverso conserva el monto original. El caso 15 y el E2E confirman que un `reversado` con `referencia` nula sigue siendo válido.
- Un `referencia` vacío (`""`) se rechaza. El simulador nunca lo emite: siempre usa la clave de idempotencia.
- R-10, R-14…R-19 y los límites de módulos siguen sin cambios: el diff no toca ni la aplicación ni la persistencia. OE4 1/1 y `ArquitecturaTest` 6/6.
- La entrega del Carpintero coincide con lo que reproduje (200/0/0/1, los casos 9-15 y 34/34 en E2E). Es honesta.

## R3-E · Veredicto

**APROBADO CON OBSERVACIONES** (Auditor-Claude, ronda 3).
- R2-01 está cerrado y la cuarentena con hash inválido no tuvo regresión (M-E1-r3).
- R-01 se respeta en el adaptador.
- Pendientes no bloqueantes: R2-02 y H-06 (BAJO, documentados o diferidos) y H-07, H-08, R2-03 y R3-01 (INFO).
- El paquete queda en `PENDIENTE_DE_AUDITORIA_EXTERNA` hasta que el Líder consolide el informe de Codex (U-22).

---
---

# Ronda 4 (E-6…E-9, consolidación con Codex) · Auditor-Claude · 2026-11-27

| Campo | Valor |
|---|---|
| Objeto | Diff de E-6…E-9 (`-concil-cierre.md` §10.3), en la entrega `-concil-cambios.md` "Ronda 4" (Carpintero-C) |
| Independencia | La mesa me autorizó a leer el informe de Codex de las rondas 1 a 3, porque el Líder ya lo había consolidado. Su informe **no tiene** sección "Ronda 4" y no leí ninguna. Re-ejecuté todo en mi copia |
| **Veredicto ronda 4** | **OBSERVADO por R4-01 (MEDIO, falta una prueba, con plan de cierre)**. No hay CRÍTICO ni ALTO abiertos. C-09, C-10, C-11 y la parte corregible de C-12 quedan **CERRADOS** |

## R4-0 · Autocrítica: lo que no vi en las rondas 1 a 3

- **C-09** (Codex H-01): no lo detecté. Mis sondas probaron `hashArchivo: null` (A6) y elementos `null`, pero **nunca** un `registros` ausente o `null` con el SHA-256 de `[]`. Era justo la combinación que convierte un error de forma en "día sin operaciones" y ordena reversos.
- **C-10** (Codex H-02): el Carpintero lo declaró en la ronda 1 (`-cambios.md` §5.5) como "preexistente". Lo leí y no ponderé su efecto en dinero.
- **C-11:** lo clasifiqué INFO (R3-01) porque no entra al `Conciliador`. Acepto que el Líder lo subiera a ALTO: un monto declarado se persistía truncado (R-01) y se rompía el contrato §9.
- **Lección para mis sondas:** de aquí en adelante incluyo siempre las ausencias estructurales (campo faltante o `null` con un hash "legítimo") y la coherencia entre la petición y la respuesta (fecha pedida contra fecha declarada).

## R4-1 · Contexto leído y copia auditada

- **Leído:** `-concil-cierre.md` §10 completo; `-concil-auditoria-codex.md` (H-01…H-09, condiciones); `-concil-cambios.md` "Ronda 4" completa; `-decisiones.md` (U-22, U-24 citado en la entrega); los contratos §9 y §3 actualizados.
- **Copia:** `scratchpad/snap-concil-r4-auditor-claude/`. Al empezar, `diff -rq backend/src` contra el árbol principal no dio diferencias. Al terminar, `cmp` de `SuicheHttp.java`, `ServicioConciliacion.java`, las dos clases de prueba y los dos contratos: idénticos.
- **Código leído entero:**
  - `SuicheHttp.java:79-175`: `ArchivoDto` con totales `Object`, E-6 en `:116-119`, cuarentena con `tolerante()` en `:121-125`, rama válida estricta en `:126-140` y `cabeceraCoherente` en `:148-163`;
  - `ServicioConciliacion.java:66-173`, en este orden: idempotencia `:69`, descarga `:74`, cuarentena `:75-78`, E-7 `:79-81`, E-9 `:82-84`, y luego `archivoDeOtraFecha` `:145-156` y `archivoDistintoDelRecibido` `:163-173`;
  - las pruebas `SuicheHttpLiquidacionTest` (casos 16-21) y `ConciliacionArchivoAjenoIntegracionTest`.
- **`backend/data/`:** antes y después, 0 archivos modificados después de las 10:50; el más reciente es de las 10:46:07. No se tocó.

## R4-2 · Evidencia ejecutada

| # | Comando / escenario | Resultado real |
|---|---|---|
| 1 | `snap-concil-r4…/backend && ./mvnw -B test` | **BUILD SUCCESS: 211 ejecutadas, 0 fallos, 0 errores, 1 omitida**. `ArquitecturaTest` 6/6, **OE4 1/1**, cuarentena 4/4, archivo ajeno 2/2, adaptador 21/21, `PagosTdcIntegracionTest` 5/5. Flyway en v12, sin migración nueva. Coincide con el Carpintero |
| 2 | **M-E6**: `registros == null ⇒ List.of()` | 1 fallo: caso 16 |
| 3 | **M-E7**: sin la guarda de fecha | 1 fallo: `ConciliacionArchivoAjenoIntegracionTest:115` **"cero reversos"**. **Se reproduce el reverso indebido** de Codex H-02, sobre PostgreSQL |
| 4 | **M-E8a** (sin la comprobación de suma) / **M-E8b** (totales con la coerción de Jackson) / **M-E8c** (sin exigir fecha ni nombre) | 1 fallo cada uno: casos 20, 18 y 19 |
| 5 | **M-E9**: sin la guarda de hash distinto | 1 fallo: `:169` **"cero reversos"**. Reproduce Codex H-04 |
| 6 | **M-E7-orden** (propio): la guarda de fecha se ejecuta **antes** de la cuarentena | **SOBREVIVE: 27/27 verdes**. Ver R4-01 |
| 7 | **M-E1-r4** (propio, regresión de la cuarentena): parsear antes del hash | 10 fallos y 1 error, entre ellos los casos 4, 5 y 6. La cuarentena sigue sin interpretar los registros |
| — | Restauración tras cada mutante | `cp` y `cmp` contra el árbol principal: idénticos, 0 marcas `MUTANTE` |
| 8 | **E2E run A** (BD nueva, modo `otrafecha`: para la fecha D el proxy entrega el archivo **íntegro** de D−1) | `prueba_e2e` da 33 OK + 1 FALLA esperada (`sin_archivo`). Los pagos 1 (Bs 15.000,00) y 3 (Bs 10.000,13) siguen **CAPTURADO**; 0 CON_DIFERENCIA y 0 REVERSADO. El proxy no registra **ninguna** llamada de reverso de la conciliación; el único `REVERSO` es el del escenario `,77` del propio E2E, antes de conciliar. Auditoría `CONCILIACION_ARCHIVO_FECHA_DISTINTA` ×1 (`fechaDeclarada 2026-11-26`, `id_entidad` nulo); WARN con las dos fechas. **Reintento** en `pasar`: 200 `procesado`, 3 conciliados, pagos CONCILIADO |
| 9 | Run A, fechas pasadas: `sinregistros`, `registrosnull` (con el SHA-256 de `[]`), `cabeceradecimal` (`montoTotalCts: 0.9`), `cabeceranula`, `nombrenulo`, `conteo` (+1), `totaltexto` (`"0"`) | **502 `SERVICIO_EXTERNO`** en los siete, `GET` → `sin_archivo` y 0 casos. Tras `totaltexto`, en `pasar` se llega a `procesado`: el reintento queda abierto |
| 10 | Run A: `malformado` · **`otrafechamal`** (archivo de D−1 **alterado**: un registro `null` con el hash intacto) | Los dos dan 200 `hash_invalido` con caso y auditoría. En `otrafechamal` la fila queda con la fecha **solicitada** (2026-11-17), aunque declara `LIQ_S7B_20261116`. El orden real es correcto (ver R4-01) |
| 11 | **E2E run B** (BD nueva, modo `sinregistros` sobre el día con pagos) | 33 OK + 1 FALLA esperada. Los pagos siguen CAPTURADO, 0 reversos. Auditoría de conciliación: **vacía** (ver R4-03) |
| 12 | Run B, **E-9**. Inserté con JDBC en **mi** BD desechable (puerto 15499; sonda `concil-r4-aud-tools/jdbc/FilaRecibida.java`) una fila `recibido` del día con un hash ajeno (`a`×64), para simular un intento previo interrumpido. Luego `POST` en `pasar` | **502** "archivo distinto del ya recibido". La fila sigue `recibido` y 0 resultados. Pagos CAPTURADO, 0 reversos. Auditoría `CONCILIACION_ARCHIVO_DISTINTO_DEL_RECIBIDO` ×1 con los dos hashes. El caso de control "mismo hash ⇒ reanuda" lo cubre la prueba de integración: no lo reproduje en E2E porque exigiría sembrar también los `registro_liquidacion` |
| 13 | **E2E run C** (BD nueva, modo `monto`) | Regresión de la cuarentena: 33 OK + 1 FALLA esperada (`hash_invalido`). Pagos CAPTURADO, 0 reversos, `CONCILIACION_ARCHIVO_EN_CUARENTENA` ×1; el reintento no vuelve a descargar |
| 14 | **E2E run D** (BD nueva, modo `pasar`) | **34/34, "TODO OK"**: `3 conciliados · 0 diferencias · procesado`. La cabecera estricta acepta el archivo genuino del simulador |
| 15 | `grep " ERROR \|ERROR_INTERNO"` en los cuatro logs del núcleo | 0 en todos |
| 16 | Puertos y apagado | 18080/18090/18091 + BD 15499; estaban libres antes de empezar. Detuve solo los procesos de mi snapshot o `concil-r4-aud-*` después de cada run: 0 vivos y 0 escuchas. No usé 8080/8090 |
| — | Simuladores `mvnw test`, Flutter, Actions | **NO EJECUTADO**: el diff no toca simuladores, app ni `FakeApi` (sí empaqueté el simulador), y no hay permiso de push |

Extracto: `evidencias/concil/ronda4-auditor-claude-evidencia.txt`. Logs completos en `scratchpad/concil-r4-aud-*`.

## R4-3 · Estado de los bloqueantes y de C-12

| ID | Verificación | Estado |
|---|---|---|
| C-09 (CRÍTICO) | `SuicheHttp.java:116-119`: sin arreglo ⇒ 502 antes del hash. El mutante M-E6 muere. En E2E, `sinregistros` y `registrosnull` con el SHA-256 de `[]` dan 502 **sin reversos** (run B, sobre el día con pagos). `[]` explícito sigue siendo válido (caso 17; run A en `pasar` sobre días vacíos ⇒ `procesado`) | **CERRADO** |
| C-10 (CRÍTICO) | `ServicioConciliacion.java:79-81` + `:145-156`. El mutante M-E7 reproduce el reverso indebido y muere. E2E `otrafecha` (run A): 502, 0 reversos, auditoría y reintento correcto | **CERRADO** |
| C-11 (ALTO) | Totales `Object` + `entero()` + `cabeceraCoherente` (`Math.addExact`), sin `double`/`float`. M-E8a/b/c mueren. En E2E, `cabeceradecimal`, `totaltexto`, `conteo`, `cabeceranula` y `nombrenulo` dan 502, y `pasar` da 34/34 | **CERRADO** (también cierra mi R3-01) |
| C-12 (MEDIO, parte corregible) | `:82-84` + `:163-173`. M-E9 reproduce el reverso y muere. E2E con la fila `recibido` ajena: 502, 0 efectos y auditoría | **CERRADO**. El resto está aceptado por U-24 |
| Cuarentena (U-14) | M-E1-r4 muere. En E2E, `monto` (run C), `malformado` y `otrafechamal` dan `hash_invalido` con la fecha solicitada | Sin regresión |
| OE4 / R-10 / R-14…R-19 / módulos | OE4 1/1 y `ArquitecturaTest` 6/6. Solo se añaden auditorías (INSERT); sin UPDATE ni DELETE sobre ledgers; `cadenaIntegra:true` en todas las corridas. Máquina de estados y `Conciliador` sin cambios | Sin regresión |

## R4-4 · Hallazgos

| ID | Severidad | Archivo:línea | Regla | Resumen |
|---|---|---|---|---|
| R4-01 | **MEDIO** | `ServicioConciliacion.java:75-81`; `ConciliacionHashInvalidoIntegracionTest.java:56,180,248`; `ConciliacionArchivoAjenoIntegracionTest.java:79` | Contrato §9 (`contrato-api.md:322-323`), cierre §10.3 E-7 ("por qué"), AGENTS §3 (test faltante de una regla) | Ninguna prueba protege que **la cuarentena vaya antes que la guarda de fecha**: el mutante M-E7-orden pasa 27/27 |
| R4-02 | BAJO | `contrato-api.md:315-316,322-323`; `contrato-simuladores.md:163-167` | Contrato §9/§3, R2-02 | El contrato pone "registros ausente/null ⇒ 502" bajo "con hash válido" y dice que, con hash inválido, "nada de esto se exige" y "cambiar la cabecera no evita la alerta". En realidad, sin arreglo es 502 **también** con hash discrepante (caso 16; `-cambios.md` R4.6.2), y unos totales no numéricos también dan 502 (R2-02) |
| R4-03 | INFO | `SuicheHttp.java:117-118`; `ManejadorErrores.java:39` | R2-02 (trazabilidad) | El 502 de E-6 no deja rastro: auditoría de conciliación vacía y sin WARN (run B). Los de E-7 y E-9 sí auditan. Además, una fila `recibido` con un hash distinto bloquea el día en cada reintento (502 permanente), y su remediación es la misma de C-02 y U-24 |

### R4-01 · MEDIO · Falta la prueba de una regla de seguridad: la cuarentena va primero

- **Evidencia.**
  - El orden del código es correcto (`:75-78` antes que `:79-81`) y se comprueba en E2E (`otrafechamal` ⇒ `hash_invalido` con la fecha solicitada, caso y auditoría).
  - Pero el mutante que invierte el orden (`if (!fecha.equals(archivo.fechaLiquidacion())) throw …` **antes** de `if (!archivo.hashValido())`) deja **27/27 en verde**.
  - La entrega (`-cambios.md` R4.2, E-7) dice que lo cubren "el `caso21` en el adaptador y la de cuarentena que ya existía en el servicio". No es así:
    - el caso 21 solo comprueba que el adaptador devuelve `hashValido=false`;
    - todas las pruebas de cuarentena del servicio fuerzan archivos con la **misma** fecha que se pide (`ConciliacionHashInvalidoIntegracionTest.java:56,180,248`).
- **Por qué es MEDIO:**
  - el contrato lo promete de forma explícita ("cambiar la cabecera no evita la alerta", `contrato-api.md:322-323`);
  - el cierre §10.3 lo pone como razón del diseño (es el mismo patrón que se cerró en C-01);
  - un refactor que adelantara la guarda dejaría a quien altera el archivo **cambiar la fecha declarada para evitar la cuarentena y el caso**. Solo quedarían un 502 y un `FECHA_DISTINTA` en la auditoría, sin efectos de dinero.
  - AGENTS §3 clasifica como MEDIO el "test faltante de una regla".
- **Plan de cierre (una prueba, sin tocar producción).** En `ConciliacionHashInvalidoIntegracionTest`:
  1. El `SuicheFalso` fuerza, para D, un `ArchivoLiquidacion(D+1, …, hashValido=false, …)`.
  2. Se espera:
     - 200 `hash_invalido` con fila **para D**, 0 filas para D+1, caso `conc-hash:D` y `CONCILIACION_ARCHIVO_EN_CUARENTENA` ×1;
     - **0** `CONCILIACION_ARCHIVO_FECHA_DISTINTA`;
     - 0 resultados, transiciones y reversos.
  3. **Control negativo:** M-E7-orden ⇒ falla.

  También se puede cerrar con la aceptación escrita del usuario.

### R4-02 · BAJO · El contrato describe de más la rama de cuarentena

- **Qué corregir en el texto de §9 y §3:**
  - Sacar (a) del bloque "con hash válido": `registros` ausente o `null` da 502 **siempre**.
  - Matizar "cambiar la cabecera no evita la alerta": vale para la fecha, el nombre y unos totales decimales o ausentes, pero unos totales no numéricos o una fecha ilegible dan 502 (R2-02).
- Puede ir en R10, con Codex H-08.

### R4-03 · INFO · Trazabilidad de E-6 y fila `recibido` bloqueada

- **E-6 no deja rastro.** Es la clase R2-02 / Codex H-05, que el Carpintero declara en R4.6.2. Para S4: que el servicio audite **todo** `SERVICIO_EXTERNO` de la conciliación, no solo E-7 y E-9.
- **Una fila `recibido` con otro hash bloquea el día.** Todo reintento da 502 mientras el suiche no repita el archivo original. Comparte remediación con C-02 (doble control) y U-24. En la consulta se ve `estatus: recibido` con `hashValido: true`, porque se deriva del estatus (preexistente).

### Lo que está bien

- Las guardas de E-7 y E-9 van **después** de la cuarentena y **antes** de cualquier escritura de archivo o resultado.
- Sus auditorías van en transacciones propias, sin PII y con los textos acotados por `TextoNoConfiable`.
- E-8 lee los totales sin coerción: se rechazan por tipo, sin punto flotante (R-01), y la suma usa `Math.addExact`.
- La cabecera tolerante en cuarentena preserva la alerta.
- La entrega del Carpintero coincide con mi reproducción: 211/0/0/1, los 6 mutantes y 34/34. La única excepción es la afirmación de cobertura de R4-01.

## R4-5 · Veredicto

**OBSERVADO (Auditor-Claude, ronda 4)** por **R4-01 (MEDIO)**. Los bloqueantes C-09, C-10 y C-11 y la parte corregible de C-12 están cerrados y verificados en código, en mutantes y en E2E.
- **Para levantarlo:** la prueba de integración de R4-01 con su control negativo, o la aceptación del usuario.
- Con eso, mi veredicto pasa a **APROBADO CON OBSERVACIONES**. Las pendientes no bloqueantes serían R4-02, R2-02 y H-06 (BAJO) y H-07, H-08, R2-03 y R4-03 (INFO); C-02 sigue aceptado (U-19).
- El estado del ciclo lo fija el Líder cuando consolide con la re-auditoría de Codex.

---
---

# Ronda 5 (E-10…E-13) · Auditor-Claude · 2026-11-27

| Campo | Valor |
|---|---|
| Objeto | Diff de E-10…E-13 (`-concil-cierre.md` §11.3), en la entrega `-concil-cambios.md` "Ronda 5" (Carpintero-C) |
| Independencia | No leí ninguna sección "Ronda 5" del informe de Codex. Re-ejecuté todo en mi copia |
| **Veredicto ronda 5** | **OBSERVADO por R5-01 (MEDIO, con plan)**. El diff de E-10…E-13 está correcto y verificado; R5-01 es un hueco **de cobertura** del principio de C-13 que E-11 no enumeraba |

## R5-A · Contexto leído y copia auditada

- **Leído:** `-concil-cierre.md` §11 completo y `-concil-cambios.md` "Ronda 5" completa. Contratos §9 (`contrato-api.md:315-331`) y §3.
- **Copia:** `scratchpad/snap-concil-r5-auditor-claude/`. Al empezar, `diff -rq backend/src` contra el árbol principal no dio diferencias. Al terminar, `cmp` de `SuicheHttp`, `ServicioConciliacion`, `TextoNoConfiable` y los dos contratos: idénticos.
- **Diff real contra mi copia de la ronda 4:**
  - `SuicheHttp.java`: `ArchivoDto` con fecha y nombre `Object` (`:86`); cuarentena con `fechaTolerante` y `String.valueOf` (`:123-126`); rama válida con `fechaEstricta` (`LocalDate.parse`) y `texto(…, 120)` (`:137-139`).
  - `TextoNoConfiable.paraEvidencia` (`:30-37`): `acotar` + `DetectorPan` sobre el texto acotado **y** el original, que se reemplaza entero por `MARCADOR_PAN`.
  - `ServicioConciliacion.java`:
    - el nombre de la fila íntegra pasa por `conNombreParaEvidencia` (`:86`, `:143-146`);
    - `FECHA_DISTINTA` sin nombre (`:160-161`);
    - `DISTINTO_DEL_RECIBIDO` con los dos hashes por la guarda (`:177-178`);
    - la cuarentena usa `paraEvidencia` (`:192-193`).
  - El orden cuarentena → fecha → hash previo no cambia.
- **`backend/data/`:** antes y después, 0 archivos modificados después de las 10:50 (el más reciente, de las 10:46:07).

## R5-B · Evidencia ejecutada

| # | Comando / escenario | Resultado real |
|---|---|---|
| 1 | `./mvnw -B test` (copia r5) | **BUILD SUCCESS: 236 ejecutadas, 0 fallos, 0 errores, 1 omitida**. `ArquitecturaTest` 6/6, **OE4 1/1**, cuarentena 5/5, archivo ajeno 4/4, adaptador 23/23, `SuicheHttpConciliacionIntegracionTest` 1/1, `TextoNoConfiableTest` 9/9, `SinPanIntegracionTest` 12/12, `PagosTdcIntegracionTest` 5/5. Flyway en v12. Coincide con el Carpintero |
| 2 | **M-E10**: fecha y nombre con `json.convertValue` (la coerción de antes) | 3 fallos: casos 19 y 22 y la prueba de punta a punta `:84` (**"cero reversos"**: se pide un reverso) |
| 3 | **M-E11a** (`paraEvidencia` solo acota) / **M-E11b** (el nombre vuelve a `FECHA_DISTINTA`) | 3 fallos (unitaria, `:178`, `:201`) / 1 fallo (`:179`) |
| 4 | **M-E11c** (propio): el detector solo mira el texto **acotado**, no el original | 1 fallo: la unitaria `:59` (PAN cortado por el recorte) |
| 5 | **M-E11d** (propio): la fila íntegra se guarda sin `conNombreParaEvidencia` | 1 fallo: `ConciliacionArchivoAjenoIntegracionTest:186` |
| 6 | **M-E7-orden** (mi mutante de R4-01) | **Ahora falla**: `ConciliacionHashInvalidoIntegracionTest:254` (responde 502 "otra fecha" en vez de la cuarentena). **R4-01 queda cerrado** |
| 7 | **M-E1-r5** (regresión de la cuarentena: parsear antes del hash) | 10 fallos y 1 error (entre ellos los casos 4, 5 y 6) |
| — | Restauración | `cp` y `cmp` contra el árbol principal tras cada mutante: idénticos |
| 8 | **E2E run A** (BD nueva; puertos 18080/18090/18091 y BD 15499, libres antes de empezar) en `pasar` | **34/34, "TODO OK"** |
| 9 | Run A, fechas pasadas | **`fechaarreglo`** (`[2026,11,26]`, hash válido) ⇒ **502**, sin fila. **`nombrenumero`** (`123`, hash válido) ⇒ **502**. **`nombrepan_cuarentena`** (nombre `LIQ 4111 1111 1111 1111.json`, hash `4111-1111-1111-1111`) ⇒ 200 `hash_invalido`, con el **marcador** en la fila (respuesta `GET`), en la auditoría JSONB (`nombreArchivo` y `hashDeclarado`), en el caso, en el outbox (`event_publication`) y en el WARN del log. **`nombrepan_otrafecha`** (íntegro de D−1 con `LIQ_4111111111111111.json`) ⇒ 502, y `FECHA_DISTINTA` = `{fecha, hashDeclarado, fechaDeclarada}`, **sin la llave `nombreArchivo`**. **`nombrepan_valido`** ⇒ `procesado`, con el marcador en la fila y en la respuesta. **`fechailegible_mal`** (fecha `"ayer"` + registro `null`) ⇒ **cuarentena** (ver R5-C). Regresión: `malformado` y `otrafechamal` dan cuarentena con la fecha solicitada; `sinregistros`, `cabeceradecimal` y `cabecera` (total no numérico, hash válido) dan 502 |
| 10 | Run A, `DISTINTO_DEL_RECIBIDO`. Sembré con JDBC en **mi** BD desechable una fila `recibido` con hash `4111 1111 1111 1111` y luego `POST` en `pasar` | 502. La auditoría trae `hashRecibido: "[omitido: forma de PAN]"`. Es la única forma de llevar un PAN a ese detalle: un hash nuevo válido siempre es hexadecimal de 64 caracteres, y el detector lo excluye |
| 11 | **Barrido de PAN en la BD** (sonda `concil-r5-aud-tools/jdbc/Barrido.java`: 162 columnas de texto/JSON, incluido `event_publication`; patrones contiguo, con espacios y con guiones) | Run A: **una sola** coincidencia, `pagos.archivo_liquidacion.hash_archivo`, que es la fila que **sembré yo** en el paso 10 (artefacto de la sonda, no del producto). Marcador presente en 2 filas, 2 auditorías, 1 caso y 1 outbox |
| 12 | **E2E run C** (BD nueva) en `fechaarreglo` sobre el **día con pagos**, luego `nombrenumero` el mismo día, luego `pasar` | `fechaarreglo`: 33 OK + 1 FALLA esperada (`sin_archivo`). Pagos 1 (Bs 15.000,00) y 3 (Bs 10.000,13) siguen **CAPTURADO**; 0 reversos de conciliación (el único `REVERSO` del proxy es el del escenario `,77` del E2E). `nombrenumero`: 502, todo sigue CAPTURADO. `pasar`: 200 `procesado`, 3 conciliados. El barrido de PAN da 0 |
| 13 | **E2E run B** (BD nueva), **modo propio `refpan`**: el proxy agrega al archivo del día un registro con `referenciaSuiche: "4111111111111111"`, **recalcula** el hash, el conteo y la suma (archivo íntegro) | 34/34 (`con_diferencias`: 3 conciliados y 1 `falta_ahorra`). Pagos CONCILIADO, 0 reversos. **El barrido encuentra el PAN en 4 columnas:** `pagos.registro_liquidacion.referencia_suiche`, `backoffice.caso_soporte.descripcion`, `backoffice.caso_soporte.clave_origen` y `public.event_publication.serialized_event`. Ver R5-01 |
| 14 | Falsos positivos de `DetectorPan` sobre el formato real del simulador (`S7B-AAAAMMDD-NNNNNN`, 219 000 referencias entre 2025 y 2026; sonda `fp/FalsosPositivos.java` contra `target/classes`) | **0 marcadas**. Control `4111111111111111` ⇒ `true` |
| 15 | Logs del núcleo y apagado | 0 `ERROR` o `ERROR_INTERNO` en las tres corridas. Detuve solo mis procesos: 0 vivos y 0 escuchas. No usé 8080/8090 |
| — | Simuladores `mvnw test`, Flutter, Actions | **NO EJECUTADO**: el diff no los toca y no hay permiso de push |

Extracto: `evidencias/concil/ronda5-auditor-claude-evidencia.txt`.

## R5-C · El cambio de comportamiento (fecha textual ilegible con hash inválido: de 502 a cuarentena)

**Evaluación: correcto y conforme al contrato. Es una mejora.**
- **Principio:** el contrato dice "contenido no confiable = no interpretado" y "cambiar la cabecera no evita la alerta" (`contrato-api.md:326-328`). Antes, una `fechaLiquidacion: "ayer"` rompía la deserialización del DTO tipado y daba 502 **sin rastro** (R2-02): quien alteraba el archivo podía suprimir la alerta con solo romper la fecha.
- **Ahora:**
  - `fechaTolerante` la ignora y la cuarentena usa la fecha **solicitada**, la única que importa (E-12);
  - lo comprobé en E2E (`fechailegible_mal` ⇒ `hash_invalido` + caso + auditoría) y en el caso 23;
  - no tiene efecto de dinero y reduce la superficie de R2-02.
- **La desviación respecto del plan:** el cierre §11.3 E-13 listaba "fecha ilegible ⇒ 502" entre las excepciones. El Carpintero lo declaró (R5.2) y dejó el contrato escrito con el comportamiento real (`:327`, "otra, ilegible o no textual"). Recomiendo que el Líder lo registre en el cierre.
- **Lo que sigue en R2-02:**
  - `registros` ausente o `null`, totales no numéricos, `hashArchivo` objeto o arreglo, y un cuerpo que no es JSON;
  - el contrato los enumera bien (`:328-329`).

## R5-D · Estado de los hallazgos

| ID | Verificación | Estado |
|---|---|---|
| C-11 residual (ALTO) | E-10. M-E10 falla (y se pide el reverso). En E2E, `fechaarreglo` y `nombrenumero` dan 502 sin persistir ni reversar (run C, sobre el día con pagos) | **CERRADO** |
| C-13 (ALTO) | E-11 para **nombre y hash declarados**. M-E11a/b/c/d fallan. En E2E, el marcador aparece en la fila, la auditoría, el evento (outbox), el caso, el log y la respuesta, y `FECHA_DISTINTA` va sin nombre. El barrido no encuentra PAN de producto | **CERRADO** en su alcance. El residuo de la misma clase va en R5-01 |
| C-14 = mi R4-01 (MEDIO) | E-12. M-E7-orden ahora falla (`:254`) | **CERRADO** |
| C-15 = mi R4-02 (BAJO) | E-13. `contrato-api.md:318-331` y `contrato-simuladores.md` §3 coinciden con lo observado | **CERRADO** |
| R2-02 | Se reduce: la fecha ilegible ya va a cuarentena. Lo que queda está bien enumerado en el contrato | BAJO (R8/S4) |
| H-06, H-07, H-08, R2-03, R4-03 | Sin cambios | BAJO/INFO |
| Regresión | Cuarentena (M-E1-r5, E2E), OE4 1/1, `ArquitecturaTest` 6/6, R-01 (sin `double`/`float`; la fecha se rechaza por tipo), R-10 (solo INSERT de auditoría; `cadenaIntegra:true`) | Sin regresión |

## R5-E · Hallazgos nuevos

| ID | Severidad | Archivo:línea | Regla | Resumen |
|---|---|---|---|---|
| R5-01 | **MEDIO** | `SuicheHttp.java` `registro()` (validación de `referenciaSuiche` ≤ 40 y `referencia` ≤ 64, sin guarda de PAN); `ServicioConciliacion.java:120-127` (`refSuiche` ⇒ `DiferenciaConciliacion`); `ServicioBackoffice.java:86,89` (descripción y `clave_origen` del caso) | R-02, CLAUDE §4.10, principio de E-11 ("ningún texto externo con forma de PAN entra a la evidencia") | Un `referenciaSuiche` con forma de PAN en un archivo **íntegro** llega a 4 columnas: `registro_liquidacion`, la descripción del caso, la `clave_origen` del caso y `event_publication` |
| R5-02 | INFO (fuera de alcance, preexistente) | `ProcesadorPago.java:85,108,138,146,185`; `SuicheHttp.autorizar/capturar/consultar` | R-02, R-10 | El `referenciaSuiche` que devuelve el suiche al autorizar, capturar o consultar se guarda en `pago_tdc` y en `historial_estado_pago`, que es **append-only**, sin guarda de PAN |

### R5-01 · MEDIO · Las referencias de los registros de un archivo íntegro no pasan por la guarda de PAN

- **Evidencia (verificado ejecutando):** E2E run B con el modo `refpan` y el barrido (paso 13).
  - El registro extra no tiene pago, así que da `falta_ahorra`.
  - `ServicioConciliacion` toma su `referenciaSuiche` para el evento `DiferenciaConciliacion` (`:121-127`), y el backoffice lo copia en la descripción del caso (", ref. suiche …") y en su `clave_origen` (`ServicioBackoffice.java:86,89`).
  - El registro, a su vez, se guarda en `registro_liquidacion`.
  - **No toca** `auditoria.evento`: `CONCILIACION_DIFERENCIA` solo lleva `resultado` y `diferenciaCts`.
- **Por qué MEDIO y no ALTO:**
  - es la misma clase que C-13 (texto externo del suiche con forma de PAN que entra a la evidencia), y el principio que el cierre fijó para E-11 lo cubre;
  - pero en este camino **no** llega a un ledger inmutable (caso, outbox y `registro_liquidacion` no tienen trigger append-only);
  - exige que el propio suiche ponga un PAN en **su** identificador de operación, y su formato real (`S7B-AAAAMMDD-NNNNNN`) no se parece.
  - Si el Líder aplica literalmente el criterio de C-13 ("en duda prevalece la mayor"), lo puede subir a ALTO; dejo la evidencia para esa decisión.
- **Plan de cierre (pequeño, en este paquete):**
  - En `registro()`, rama de hash válido: si `referenciaSuiche` o `referencia` tienen forma de PAN (`DetectorPan.contienePan`), lanzar `servicioExterno(FORMATO_INVALIDO)` ⇒ **502 sin persistir**.
  - Rechazar y no enmascarar, porque son las llaves de emparejamiento del `Conciliador`: con un marcador, dos registros chocarían.
  - **Sin riesgo para la demo:** 0 falsos positivos en 219 000 referencias del formato del simulador (paso 14).
  - Prueba de adaptador: caso 24, hash válido con `referenciaSuiche` `4111111111111111` y con `4111 1111 1111 1111`, y `referencia` con un PAN ⇒ 502. Control negativo: sin la guarda ⇒ falla.
  - Opcional, en integración: el `SinPanIntegracionTest` con un archivo íntegro así ⇒ 502 y 0 columnas con PAN.

### R5-02 · INFO · Fuera de alcance: la misma clase en el flujo de pago

- Por inspección (no lo ejecuté): `ProcesadorPago` guarda `r.referenciaSuiche()` y `op.referenciaSuiche()` de las respuestas del suiche en `pago_tdc` y en `historial_estado_pago` (`:185`, append-only, R-10). No pasan por `DetectorPan`.
- Si el suiche devolviera un PAN como referencia, quedaría en un ledger inmutable. Con el criterio de C-13, eso sería ALTO.
- Pertenece al paquete `-seg-` o al flujo de pagos, no a Conciliación. Lo reporto según AGENTS §4.5 para que la mesa lo enrute. Si se aplica, conviene la misma guarda que en R5-01, en `SuicheHttp.enviar` y en `consultar`.

## R5-F · Veredicto

**OBSERVADO (Auditor-Claude, ronda 5)** por **R5-01 (MEDIO)**.
- E-10, E-11, E-12 y E-13 están correctos y verificados en código, en mutantes y en E2E.
- Quedan **cerrados** C-11 residual, C-13 (en su alcance), C-14/R4-01 y C-15/R4-02.
- El cambio de comportamiento de R5-C es correcto.
- **Para levantar el OBSERVADO:** la guarda de PAN en las referencias del registro, con su prueba y su control negativo (plan de R5-01), o la aceptación del usuario.
- Con eso, mi veredicto pasa a **APROBADO CON OBSERVACIONES**. Las pendientes no bloqueantes serían R2-02 y H-06 (BAJO) y H-07, H-08, R2-03, R4-03 y R5-02 (INFO, este último fuera de alcance, a enrutar); C-02 y el resto de C-12 siguen aceptados (U-19, U-24).

---
---

# Ronda 6 (final, U-28) · Auditor-Claude · 2026-11-27

| Campo | Valor |
|---|---|
| Objeto | Diff de E-14…E-16 (`-concil-cierre.md` §12.2), en la entrega `-concil-cambios.md` "Ronda 6 (final U-28)", y el ajuste de `DetectorPan` (adenda R4.8 de `-seg-cambios.md`) en lo que afecta a E-15 |
| Marco | U-28: el residual BAJO, MEDIO o heurístico se documenta en R8; **solo un CRÍTICO nuevo que mueva dinero reabre**. No encontré ninguno |
| Independencia | No leí la "Ronda 6" del informe de Codex |
| **Veredicto final** | **APROBADO CON OBSERVACIONES** (criterios 1 a 6 del §12.3 verificados) |

## R6-A · Contexto leído y copia auditada

- **Leído:** `-concil-cierre.md` §12 completo y `-concil-cambios.md` "Ronda 6" completa. Contratos `contrato-api.md:315-334` y `contrato-simuladores.md:166-174`.
- **Copia:** `scratchpad/snap-concil-final-auditor-claude/`. `diff -rq backend/src` contra el árbol principal: idéntica en el paquete. Las únicas diferencias son `pagos/api/KpisApi.java` y `pagos/dominio/CalculadoraKpis.java`, más un párrafo de KPI en `contrato-api.md:344`, que otro paquete modificó en el árbol principal **después** de la copia (fuera de alcance). Al terminar, `cmp` de `SuicheHttp`, `ServicioConciliacion`, `DetectorPan`, `TextoNoConfiable` y `contrato-simuladores.md`: idénticos.
- **Diff real contra mi copia de la ronda 5** (`SuicheHttp.java`):
  - `FECHA_EXACTA` (`[0-9]{4}-[0-9]{2}-[0-9]{2}`) se comprueba **antes** de `LocalDate.parse` en `fechaEstricta`; `fechaTolerante` no cambia;
  - en `registro()`, `DetectorPan.contienePan(referencia) || contienePan(referenciaSuiche)` ⇒ `IllegalArgumentException` sin el valor ⇒ 502 `FORMATO_INVALIDO`;
  - el bloque de beneficiario (`:48-51`) es del E-16 de Seguridad y queda fuera de este paquete.
  - `DetectorPan.algunaVentanaEsPan` ahora ancla al inicio de un grupo de exactamente 4 dígitos las ventanas que cruzan separadores.
- **`backend/data/`:** antes y después, 0 archivos modificados después de las 10:50 (el más reciente, de las 10:46:07).

## R6-B · Evidencia ejecutada (criterios del §12.3)

| Criterio | Comando / escenario | Resultado real |
|---|---|---|
| 1 | `./mvnw -B test` (copia final) | **BUILD SUCCESS: 254 ejecutadas, 0 fallos, 0 errores, 1 omitida**. `ArquitecturaTest` 6/6, **OE4 1/1**, cuarentena 5/5, archivo ajeno 4/4, adaptador 25/25, `SuicheHttpConciliacionIntegracionTest` 1/1, `DetectorPanTest` 9/9, `SinPanIntegracionTest` 15/15, `PagosTdcIntegracionTest` 5/5. Flyway en v12. `TASA_FALSOS_POSITIVOS referencias_simulador_suiche=0/219000`. Coincide con el Carpintero |
| 4 | **M-E14** (sin `FECHA_EXACTA`) | 2 fallos: caso 24 y la prueba de punta a punta `:93` (**"cero reversos"**: con `+02025-06-29` se pide el reverso, como en la sonda de Codex) |
| 4 | **M-E15** (sin la guarda de PAN en las referencias) | 2 fallos: caso 25 y la prueba de punta a punta `:93` (se pide el reverso) |
| 4 | **M-E15b** (propio): la guarda solo sobre `referenciaSuiche`, sin `referencia` | 1 fallo: caso 25 `:391`. Las dos ramas están cubiertas |
| — | **M-E7-orden** (propio, regresión de R4-01) y **M-E1-final** (propio, regresión de la cuarentena) | Fallan los dos: `:254`, y 12 fallos que incluyen los casos 4, 5 y 6 |
| — | Restauración | `cp` y `cmp` contra el árbol principal tras cada mutante: idénticos |
| 5 | **E2E run A** (BD nueva; 18080/18090/18091 y BD 15499, libres antes de empezar), `pasar` | **34/34, "TODO OK"** (`3 conciliados · 0 diferencias · procesado`, con E-14 y E-15 activos) |
| 2, 5, 6 | Run A, 16 modos sobre fechas pasadas | **`fechasigno`** (`+02026-11-26`, hash válido) ⇒ 502. Con `fechaarreglo`, `nombrenumero`, `nombrepan_otrafecha`, `otrafecha`, `sinregistros`, `registrosnull`, `cabeceradecimal` y `conteo` ⇒ 502 sin fila. Con `nombrepan_cuarentena`, `fechailegible_mal`, `malformado`, `otrafechamal`, `nulo` y `hostil` ⇒ `hash_invalido` + caso, con el **marcador** del PAN en la fila, la auditoría, el caso y el outbox. `nombrepan_valido` ⇒ `procesado` con marcador. **Barrido** de 162 columnas de texto/JSON: **0 PAN** |
| 2, 3, 5 | **E2E run B** (BD nueva) sobre el **día con pagos**: `refpan` durante el E2E (registro extra con `referenciaSuiche` `4111111111111111`, hash, conteo y suma **recalculados**), luego `refpan_referencia` (`referencia` `4111 1111 1111 1111` en un registro real, hash recalculado), luego `fechasigno`, y por último `pasar` | `refpan`: 33 OK + 1 FALLA esperada (`sin_archivo`). Los tres modos alterados dan **502** `FORMATO_INVALIDO`. Pagos 1 (Bs 15.000,00) y 3 (Bs 10.000,13) siguen **CAPTURADO**; 0 CON_DIFERENCIA y 0 REVERSADO; ningún reverso de conciliación en el proxy (el único es el del escenario `,77` del E2E). **Barrido tras los 502: 0 PAN** (en la ronda 5, el mismo `refpan` dejaba el PAN en 4 columnas). `pasar`: 200 `procesado`, 3 conciliados. Log del núcleo: 0 `ERROR` y 0 apariciones de `4111` |
| 5 | **E2E run D** (BD nueva), `monto` durante el E2E | 33 OK + 1 FALLA esperada (`hash_invalido`). Pagos CAPTURADO, 0 reversos, `CONCILIACION_ARCHIVO_EN_CUARENTENA` ×1. El reintento no vuelve a descargar (1 descarga) |
| 3 | **Falsos positivos de E-15 con el detector ajustado** (sonda propia `concil-fin-aud-tools/fp/FalsosPositivosFinal.java` contra `target/classes`) | `S7B-AAAAMMDD-NNNNNN` (2025-2026 × 300 por día): **0/219 000**. **`referencia` = UUID v4 aleatorio** (es la `Idempotency-Key` de Ahorra+, que el suiche devuelve en el archivo): **2/2 000 000** (0,0001 %; por ejemplo `18464838-9567-4476-8306-146552757196`). Controles con un PAN contiguo y agrupado ⇒ `true`. Ver R6-01 |
| 6 | Contratos | `contrato-api.md:317` (`linea` de 32 bits ≥ 1; `montoCts` de 64), `:319` (referencias con forma de PAN ⇒ 502), `:322` (`yyyy-MM-dd` exacto, sin signo; `+02025-06-10` no vale), `:332` (marcador). `contrato-simuladores.md:168-174`: lo mismo. **Coinciden con lo observado** |
| — | Apagado | Detuve solo mis procesos tras cada corrida: 0 vivos y 0 escuchas. No usé 8080/8090 |
| — | Simuladores `mvnw test`, Flutter, Actions | **NO EJECUTADO**: el diff no los toca y no hay permiso de push |

Extracto: `evidencias/concil/ronda6-auditor-claude-evidencia.txt`.

**Mi medición de la ronda 5** (0/219 000) se hizo con el `DetectorPan` de esa copia. Que la versión intermedia de Seguridad diera 28 % (según `-cambios.md` R6.2) es coherente: la midieron sobre otra versión del detector. Con la versión final, mi sonda independiente da 0/219 000, igual que su prueba permanente.

## R6-C · Estado

| ID | Verificación | Estado |
|---|---|---|
| C-11, último caso (ALTO) | E-14. M-E14 falla (y se pide el reverso). `fechasigno` ⇒ 502 sin reversos en run B (día con pagos). Con hash discrepante, `+0…` sigue en cuarentena (caso 24) | **CERRADO** |
| C-16 = mi R5-01 (MEDIO) | E-15. M-E15 y M-E15b fallan. `refpan`/`refpan_referencia` ⇒ 502, 0 reversos, 0 PAN en la BD | **CERRADO** |
| C-17 = Codex H-08 (BAJO) | E-16. Contratos sincronizados | **CERRADO** |
| R5-02 | El Líder lo reclasificó a ALTO y lo llevó a Seguridad (E-17/U-30). Fuera de este paquete: no lo audito aquí | Fuera de alcance |
| Regresión | Cuarentena (M-E1-final; `monto`, `malformado`, `nulo`, `hostil` y `otrafechamal` en E2E), orden cuarentena → fecha (M-E7-orden), OE4 1/1, `ArquitecturaTest` 6/6, R-01 (la fecha y los totales se rechazan por tipo o forma, sin punto flotante), R-10 (`cadenaIntegra:true`) | Sin regresión |

## R6-D · Observaciones nuevas (no bloqueantes; a R8 por U-28)

**R6-01 · BAJO · heurístico · `SuicheHttp.registro()` (guarda E-15 sobre `referencia`) + `DetectorPan`.**
- **Qué pasa:** la `referencia` de cada registro es la `Idempotency-Key` UUID v4 del pago. El detector ajustado marca como PAN a **1 de cada 1 000 000** UUID aleatorios (medido: 2/2 000 000). Un UUID cuyos grupos 3 a 5 son todos dígitos (`…-4476-8306-146552757196`) forma una ventana anclada que pasa Luhn.
- **Efecto si toca:** **ese día entero** da 502 en cada reintento, porque el suiche devuelve el mismo archivo. Los pagos quedan CAPTURADO **sin mover dinero**, pero la fecha no se puede conciliar sin intervención. La remediación es la misma que C-02/U-24.
- **No mueve dinero, así que no reabre** (U-28).
- **Mejora sugerida para S4:**
  - validar `referencia` como UUID (es una llave **propia** de Ahorra+) en lugar de aplicarle la heurística de PAN;
  - o excluir los tokens con forma de UUID en `DetectorPan`, igual que ya excluye los hexadecimales de ≥ 32 caracteres. Esto último es de Seguridad.
- **Test sugerido:** 10⁶ UUID aleatorios con semilla fija ⇒ 0 marcados, y `18464838-9567-4476-8306-146552757196` como caso fijo.

**Confirmaciones:**
- El orden en `registro()` es correcto: la guarda de PAN va dentro del `try` de la rama válida, así que el valor no llega al log (0 apariciones de `4111` en el log del núcleo).
- Con hash discrepante, los registros siguen sin interpretarse: la cuarentena no ejecuta E-15. Es correcto, porque no se persisten.

## R6-E · Veredicto final

**APROBADO CON OBSERVACIONES (Auditor-Claude, ronda 6, final U-28).**
- Todos los bloqueantes del paquete (C-09, C-10, C-11 y C-13) y los MEDIO corregibles (C-12 en parte, C-14 y C-16) están cerrados y verificados en código, en mutantes y en E2E.
- **Sin CRÍTICO nuevo.**
- **A R8 (U-28):** R6-01 (BAJO heurístico), R2-02/H-05 y R4-03 (502 sin rastro), H-06/C-06 (`arquitectura.md`, R10), C-07 (autenticidad), C-08, R2-03 y la parte aceptada de C-12 (U-24).
- **Siguen aceptados:** C-02 (U-19) y el resto de C-12 (U-24).
- **Fuera de este paquete:** R5-02 (Seguridad, E-17).
- El estado del ciclo lo fija el Líder cuando consolide con la ronda final de Codex.
