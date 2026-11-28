# 2026-11-26-s3-concil · Cierre del Líder (Fase D): cuarentena del archivo de liquidación con hash inválido

| Campo | Valor |
|---|---|
| Paquete | Conciliación: cuarentena por hash SHA-256 inválido (U-14; era el CRÍTICO H-07 de Codex en DevSecOps) + `V12__liquidacion_cuarentena.sql`. Entrega: `2026-11-26-s3-concil-cambios.md` |
| Auditorías consolidadas | Auditor-Claude: **RECHAZADO**, sin bloqueantes (CRÍTICO 0 · ALTO 0 · MEDIO 2 · BAJO 4 · INFO 2). Codex: **sin informe** (U-16) |
| Ronda | 1 y **2** (ver §9 «Ronda 2») |
| Veredicto de la ronda 1 (histórico) | OBSERVADO: C-01 (MEDIO) con fix pendiente; C-02 aceptado (U-19) |
| Veredicto de la ronda 2/3 (histórico, solo Auditor-Claude) | `PENDIENTE_DE_AUDITORIA_EXTERNA` con APROBADO CON OBSERVACIONES interno (§9; E-5/U-21 cerrado en la ronda 3 de Auditor-Claude) |
| Veredicto de la consolidación con Codex (histórico) | OBSERVADO: C-09/C-10 (CRÍTICO), C-11 (ALTO) → E-6…E-9 (§10) |
| **Veredicto vigente del ciclo (ronda 6, final, doble auditoría)** | **APROBADO CON OBSERVACIONES (doble)**, con **un seguimiento obligatorio: U-31** (paquete `2026-11-26-s3-idem-`). La `referencia` del archivo es la `Idempotency-Key`; si parece un PAN, E-15 bloquea la conciliación del día (Codex H-06 en Seguridad, ALTO; AC R6-01). El residual va a R8. Ver §13 |
| Veredicto de la ronda 5 (histórico) | **OBSERVADO; corrección FINAL (U-27/U-28).** E-10…E-13 cierran C-13, C-14 y C-15, y casi todo C-11 (las dos auditorías). Queda **C-11 por un caso** (año con signo `+02025-06-10`), **C-16 (MEDIO**, `referenciaSuiche` con forma de PAN en un archivo íntegro**)** y C-17 (BAJO, el rango documental de `linea`). Correcciones **E-14…E-16**; tras la re-auditoría final, el residual se documenta (U-28). Ver §12 |
| Veredicto de la ronda 4 (histórico) | **OBSERVADO.** C-09, C-10 y la parte corregible de C-12 quedan **cerrados** (las dos auditorías). Siguen abiertos: **C-11 residual (ALTO**, coerción de fecha y nombre**)**, **C-13 (ALTO**, posible PAN del nombre externo en la auditoría inmutable**)** y **C-14 (MEDIO**, sin prueba del orden cuarentena → fecha**)**. Correcciones **E-10…E-13**. Ver §11 |
| Tope alcanzable | **`PENDIENTE_DE_AUDITORIA_EXTERNA`** (pagos, conciliación y migración: auditoría obligatoria; Codex fuera, U-16) |
| Autor | Líder (subagente Claude). No edité código. El único archivo que escribí es este |
| Fecha | 2026-11-27 · plazo de la entrega: dom 2026-11-29 23:59 |

---

## 1 · Contexto leído

- `CLAUDE.md` y `AGENTS.md` completos.
- `README.md` (demo, escenarios `,98`/`,99`), `PRODUCT.md` y `DESIGN.md` (cabecera; solo afecta la SPA del backoffice).
- `docs/arquitectura.md` completo (tabla de eventos `:58-70`, R-10 `:121`, R-19 `:130`, F2 `:141-145`).
- `docs/contrato-api.md` §9 (`:296-308`) y `docs/contrato-simuladores.md` §3 (`:148-156`).
- `2026-11-26-s3-contexto-mesa.md` y `2026-11-26-s3-decisiones.md`: mandan **U-14**, **U-16** y **U-19**. Formato tomado de `2026-11-26-s3-ia-cierre.md`.
- Paquete: `2026-11-26-s3-concil-cambios.md` y `2026-11-26-s3-concil-auditoria-claude.md`, completos.
- **Código abierto y verificado por mí** antes de resolver:
  - `pagos/adaptador/salida/externos/SuicheHttp.java` completo. Descarga en `:84`, con `catch` solo de `ResourceAccess`/`HttpServerError`/`HttpClientError` en `:85`. Canónico y hash en `:88-91`, parseo sin protección en `:92-95`.
  - `pagos/aplicacion/ServicioConciliacion.java` completo. Idempotencia en `:66-71`, rama de cuarentena en `:73-75`, `cuarentena` en `:135-156` (rama `idPrevio` en `:140-142`, log en `:136`, auditoría en `:146-152`, evento en `:153`) y estatus derivado en `:166`.
  - `PersistenciaPagosJdbc.java:214-225`: normalización de hash y nombre **solo** para la columna.
  - `ServicioBackoffice.java:92-98` (descripción del caso con el nombre sin acotar), `OyentesBackoffice.java:29-32`, `EventosPagos.java:26-31`.
  - `static/backoffice/index.html:65-66` (`esc()`, chip `hash_invalido`) y `:127-131` ("Registros" y "Monto liquidado" declarados, mostrados como firmes).
  - `V12__liquidacion_cuarentena.sql` completo.
  - `WorkerPagos.java:38-45` (una corrida diaria a la 01:00; ante error, solo `log.error`) y `DemoController.java:57-63` (la conciliación de la demo ya captura `RuntimeException`).
  - `ErrorNegocio.java:56-57` y `ManejadorErrores.java:39`: `SERVICIO_EXTERNO` → **502**.
  - `SistemasExternosFalsos.java:284-290` (`SuicheFalso` con `archivosForzados`).

## 2 · Límites de ejecución considerados

| Evidencia | Carpintero | Auditor-Claude | Cómo la pondero |
|---|---|---|---|
| `backend ./mvnw -B test` | 151 / 0 / 0 / 1 omitida | 151 / 0 / 0 / 1 omitida, en copia aislada; Flyway hasta V12 | Coinciden: válida |
| Control negativo (H-07 reintroducido) | Falla con `con_diferencias` | Mutantes M1, M2 y M3: los tres hacen fallar la prueba | La prueba discrimina |
| E2E con archivo alterado de verdad | No (solo el camino íntegro, 34/34) | **Sí**: proxy alterador en 18091 (`monto` ⇒ cuarentena real, 0 transiciones y 0 reversos; `malformado` ⇒ 500) | Evidencia independiente y fuerte. El modo `malformado` es el origen de C-01 |
| Simuladores, Flutter, Actions | NO EJECUTADO | NO EJECUTADO | Justificado: el paquete no toca la app ni los simuladores. No hay permiso de push |

Confianza: **alta**. El núcleo de U-14 (cuarentena antes de cualquier efecto de dinero) está verificado en código, con mutantes y de punta a punta.

---

## 3 · Hallazgos consolidados

Hay una sola auditoría, así que la deduplicación es contra mi propia verificación. **L-n** marca una observación nueva del Líder.

| ID | Origen | Severidad final | Archivo:línea | Regla | Estado |
|---|---|---|---|---|---|
| **C-01** | AC H-01 (MEDIO) + **L-1** (Líder, BAJO, absorbido) | MEDIO | `SuicheHttp.java:84-95` | R-19, U-14, contrato §9 | Corregir → **E-1** |
| **C-02** | AC H-02 (MEDIO) | MEDIO | `ServicioConciliacion.java:66-75`; `PersistenciaPagosJdbc.java:214-225`; `V4__pagos.sql` (`fecha_liquidacion UNIQUE`, FK `(id_archivo, linea)`) | R-19 (operación), OE4 en operación real | **ACEPTADO por el usuario (U-19)** con plan de doble control para S4 (§5) |
| C-03 | AC H-03 (BAJO) | BAJO | `ServicioConciliacion.java:140-142` | AGENTS §2.G, R-19 | Corregir → **E-2** |
| C-04 | AC H-04 (BAJO) | BAJO | `ConciliacionHashInvalidoIntegracionTest.java:53-56`; `SistemasExternosFalsos.java:284-290` | AGENTS §2.G | Corregir → **E-3** (comparte clase de prueba con E-1) |
| C-05 | AC H-05 (BAJO) | BAJO | `ServicioConciliacion.java:136,148-149,153`; `ServicioBackoffice.java:95`; `index.html:127-131` | AGENTS §2.D (datos no confiables) | Corregir → **E-4** |
| C-06 | AC H-06 (BAJO) | BAJO | `docs/arquitectura.md:69`, `:130` | CLAUDE.md §0.7 | **R10** (diferido por plan D-12; §6) |
| C-07 | AC H-07 (INFO) | INFO | `SuicheHttp.java:89-91`; `contrato-simuladores.md:155-156` | R-19, U-13 | Riesgo residual en R8; endurecimiento en S4 |
| C-08 | AC H-08 (INFO) | INFO | `ServicioConciliacion.java:65,166`; `ServicioBackoffice.java:97` | — | Sin acción (confirmaciones) |

**L-1 (verificado en código, no ejecutado).** El `catch` de `:85` no captura un error de **deserialización** del cuerpo. Con un `registros` cuyo elemento no es un objeto, el `RestClientException` sale sin traducir y termina en 500 `ERROR_INTERNO`. Un elemento `null` en `registros` provoca un NPE en `TreeMap::new` (`:90`), **antes** de calcular el hash. Es la misma clase de defecto que H-01 (contenido no confiable que revienta antes de la cuarentena), así que lo absorbo en C-01 / E-1.

**Bloqueantes (unión de CRÍTICO y ALTO): ninguno.**

---

## 4 · Resoluciones (no hay desacuerdo entre auditores: solo hay uno)

### 4.1 · C-01 → MEDIO, se corrige

- **Qué pasa hoy:** `SuicheHttp` calcula `hashValido` (`:91`) y **después** convierte los registros sin protección (`:92-95`). Un archivo alterado **y** malformado lanza la excepción antes de que `ServicioConciliacion.java:73` vea el hash.
  - Resultado: 500, sin fila `hash_invalido`, sin caso y sin auditoría. Cada reintento vuelve a descargar (AC #10).
  - No mueve dinero. Pero U-14 exige cuarentena, caso y auditoría ante un hash inválido, y quien altera el archivo puede **suprimir la alerta** con solo romper la forma.
- **Decisión de diseño** (contenido no confiable = no interpretado):

  | Situación del archivo descargado | Comportamiento |
  |---|---|
  | Hash **inválido** (forma correcta o rota) | No se interpretan los registros (`registros = List.of()`). La cuarentena se aplica igual: solo lee la cabecera (`:135-156`) |
  | Hash **válido** pero forma inválida (error del suiche, no manipulación detectable) | `ErrorNegocio.servicioExterno` explícito (502, contrato `{codigo, mensaje, detalles}`), **sin persistir**: el reintento queda abierto |
  | Cuerpo **no deserializable** (no se puede ni calcular el hash) | Igual que la fila anterior: `servicioExterno`, sin persistir |

- **Por qué no se pone en cuarentena el cuerpo ilegible:**
  - Sin cabecera legible no hay nada que preservar.
  - Con C-02 aceptado (no hay remediación), una truncación transitoria de red **bloquearía el día para siempre**.
  - El WARN diario del worker y el 502 visible en el backoffice dejan rastro. Se declara como residual en R8.

### 4.2 · C-02 → ACEPTADO (U-19): límite conocido con plan de doble control para S4

- **Verificado:** `conciliar` corta en `:66-71` para cualquier estatus distinto de `recibido`, y ningún endpoint rehabilita la fecha.
  - Re-ejecutar ingenuamente tampoco sirve: la fila en cuarentena no tiene `registro_liquidacion`, así que insertar resultados violaría la FK `(id_archivo, linea)`. Lo prueba el mutante M3 de AC.
- **Impacto real:**
  - En la demo: **ninguno**, porque el simulador firma bien su archivo y el E2E da `procesado`.
  - En operación: los pagos de ese día quedan en `CAPTURADO` y una diferencia legítima del archivo íntegro nunca ordenaría su reverso.
- **Control compensatorio en S3:**
  - No se mueve dinero.
  - Hay un caso de prioridad alta abierto y un evento de auditoría.
  - **Ninguna remediación manual en BD está autorizada en S3.** Si hiciera falta, iría fuera del producto y se declararía.
  - Lo documenta el Carpintero-B en R8 (STRIDE: *Denial of Service* / *Repudiation* de la conciliación; protección de datos: integridad).
- **Plan para la Sesión 4 (diseño propuesto, no se implementa ahora):**
  1. **Modelo de datos:** una migración nueva versiona el archivo por fecha. `fecha_liquidacion` deja de ser `UNIQUE` absoluta y pasa a un **índice único parcial** sobre las filas no rechazadas (`WHERE estatus <> 'hash_invalido'`). La fila en cuarentena se **conserva intacta** como evidencia.
  2. **Doble control:**
     - Un operador `conciliacion` **solicita** la liberación de la fecha con una justificación (`POST /backoffice/conciliaciones/{fecha}/liberacion`).
     - Un `admin` **distinto** la **aprueba**. Se rechaza que el mismo operador apruebe su propia solicitud (403).
     - Auditoría: `CONCILIACION_CUARENTENA_LIBERACION_SOLICITADA` y `…_APROBADA`, encadenadas a la cuarentena original.
  3. **Re-descarga obligatoria:** la nueva conciliación del día descarga otra vez y **exige un hash válido**. Si vuelve a ser inválido, queda una segunda cuarentena.
  4. El caso del backoffice se cierra con la resolución y la referencia a las dos aprobaciones.
  5. **Pruebas:**
     - cuarentena → solicitud → aprobación por otro operador → archivo íntegro que concilia (con reverso de una diferencia `,99`) → la fila y el evento de cuarentena siguen presentes;
     - auto-aprobación → 403;
     - aprobación sin solicitud → 409.

### 4.3 · C-06 → se acepta diferirlo a R10

`docs/arquitectura.md` tiene un único dueño en la rebanada R10 (plan D-12). El diferimiento ya está declarado en `-cambios.md` §5.7. Lo que debe entrar está en §6.

---

## 5 · Correcciones para el Carpintero-A (Fase E), priorizadas

**Reglas comunes:**
- Solo el Carpintero-A ejecuta Maven en el repo principal. Orden de la mesa: SQL → **Conciliación** → Seguridad → H-15.
- No usar `backend/data/`. **Sin migración nueva**: V12 no se edita y ninguna corrección la necesita.
- No cambiar la máquina de estados, `Conciliador` ni OE4.
- Entrega: sección **"Ronda 2 (Fase E)"** en `2026-11-26-s3-concil-cambios.md`, con evidencia real y controles negativos.

### P1 · Obligatoria (MEDIO)

**E-1 · Con hash inválido no se interpretan los registros; la cuarentena se aplica igual (C-01 + L-1)**

- **Código, en `SuicheHttp.liquidacion`:**
  1. La canonicalización y el cálculo del hash no pueden lanzar con contenido extraño (`null` u otros tipos en `registros`). Un elemento no interpretable produce un hash que simplemente no coincide.
  2. Si `!hashValido`, devuelve `ArchivoLiquidacion` con `registros = List.of()` **sin parsear**.
  3. Si el hash es válido y un registro no tiene la forma esperada, o si el cuerpo no se puede deserializar, lanza `ErrorNegocio.servicioExterno("El archivo de liquidación del suiche no tiene el formato esperado")`, **sin persistir**.

  `ServicioConciliacion` no cambia en este punto.
- **Contrato:**
  - `docs/contrato-api.md` §9: "con hash inválido el contenido no se interpreta: un archivo alterado **o malformado** queda igualmente en cuarentena; con hash válido y formato inválido, `502 SERVICIO_EXTERNO`, sin registrar el archivo (se puede reintentar)".
  - `docs/contrato-simuladores.md` §3: una línea equivalente.
- **Pruebas** (clase nueva de adaptador, por ejemplo `pagos/adaptador/salida/externos/SuicheHttpLiquidacionTest`, con `RestClient.builder()` + `MockRestServiceServer`):

  | Caso | Archivo de entrada | Resultado esperado |
  |---|---|---|
  | (4) | Un registro **sin `linea`**, hash sin recalcular | `hashValido=false`, **no lanza**, `registros` vacío |
  | (5) | `fechaHoraOperacion` ilegible, hash sin recalcular | Igual que (4) |
  | (6) | Un elemento `null` en `registros` | Sin NPE; `hashValido=false` |
  | (7) | Hash **válido** calculado sobre un arreglo con un registro sin `linea` | `ErrorNegocio` de tipo `SERVICIO_EXTERNO` |
  | (8) | Cuerpo no deserializable (`registros: ["x"]`) | `SERVICIO_EXTERNO`, no 500 |

  Los casos (1) a (3) son E-3.

  **Integración:** en `ConciliacionHashInvalidoIntegracionTest`, una fecha cuyo `SuicheFalso` entregue exactamente lo que ahora produce el adaptador (`hashValido=false`, `registros=[]`, cabecera declarada). Debe dar:
  - `hash_invalido`;
  - caso `conc-hash:<fecha>`;
  - `CONCILIACION_ARCHIVO_EN_CUARENTENA`;
  - 0 resultados, 0 transiciones y 0 reversos;
  - una sola descarga tras el reintento.
- **Prueba de regresión exigida (control negativo):** restaurar el parseo antes de decidir por el hash ⇒ fallan (4), (5) y (6). Reportar la salida real.

### P2 · BAJO (fix)

**E-2 · Rama `recibido → hash_invalido` probada y trazada (C-03)**
- **Prueba de integración:**
  1. Guardar una fila `recibido` de un intento previo, con un archivo íntegro con registros, usando el repositorio real.
  2. Hacer que el suiche entregue un archivo inválido para esa fecha.
  3. Comprobar:
     - la **misma** fila pasa a `hash_invalido` (no hay segunda fila);
     - no hay resultados, transiciones ni reversos **nuevos**;
     - un solo caso;
     - la auditoría `CONCILIACION_ARCHIVO_EN_CUARENTENA` trae `intentoPrevio: true`.
- **Código:**
  - el detalle de auditoría agrega `intentoPrevio` (y el `idArchivo` previo);
  - el texto del caso lo menciona ("la fila tenía un intento previo con hash válido; revisar resultados parciales").
- **No** se cambia la firma de `ArchivoLiquidacionRechazado`: se usa `motivo`, para no alterar la carga de eventos ya serializados en el outbox.
- **Control negativo:** omitir el `UPDATE` de `:141` ⇒ falla la prueba.

**E-3 · Prueba del cálculo real del hash (C-04)**
- En la misma clase de E-1:
  - **(1)** archivo con hash correcto ⇒ `true`, con los registros convertidos;
  - **(2)** el mismo archivo con `montoCts + 100` sin recalcular ⇒ `false`;
  - **(3)** el hash en mayúsculas ⇒ `true`.
- El hash esperado se calcula **en la prueba** con su propia canonicalización (llaves ordenadas, JSON compacto), sin llamar a `ServicioCifrado.sha256Hex` desde el código bajo prueba como oráculo.
- **Control negativo:** romper el orden de llaves en `:90` ⇒ falla (1).

**E-4 · Cabecera no confiable acotada y saneada (C-05)**
- **Código:**
  - Una función pura en `pagos` (dominio o aplicación) para "texto no confiable": quita los caracteres de control (`\p{Cntrl}`, incluidos CR/LF, y `U+2028`/`U+2029`) y recorta: nombre a **120**, hash declarado a **64**.
  - Se aplica **una sola vez** en `ServicioConciliacion.cuarentena`, antes del log (`:136`), la auditoría (`:148-149`), el evento (`:153`) y la persistencia. Así el caso (`ServicioBackoffice.java:95`) y la fila reciben el mismo valor.
  - La normalización del adaptador de persistencia (`:216-217`) se mantiene como defensa.
- **SPA:** cuando `estatus = hash_invalido`, `index.html:127-130` rotula "Registros (declarado, no verificado)" y "Monto declarado (no verificado)".
- **Pruebas:**
  - unitaria de la función: CR/LF, 10 000 caracteres, `null` y Unicode de control;
  - integración: un archivo en cuarentena con nombre `"LIQ\r\nFALSO …"` de 10 000 caracteres ⇒ fila, auditoría y descripción del caso con ≤ 120 caracteres y sin CR/LF.
- **Control negativo:** quitar el saneamiento ⇒ falla la prueba de integración.

---

## 6 · Lo que no es Fase E de código (se registra para no perderlo)

1. **R10 (C-06), `docs/arquitectura.md`:**
   - fila nueva en la tabla de eventos (`:69`): `ArchivoLiquidacionRechazado | pagos | backoffice (abre caso)`;
   - la fila R-19 (`:130`) menciona: cuarentena por hash inválido, `hash_invalido`, V12, que el contenido no se interpreta y `ConciliacionHashInvalidoIntegracionTest`;
   - §8 (limitaciones) declara "una fecha en cuarentena no se puede re-conciliar en el MVP (U-19); plan de doble control en S4";
   - **README:** sin cambios de este paquete, salvo los conteos de pruebas.
2. **R8 (Carpintero-B):**
   - C-02 como riesgo aceptado (U-19), con el control compensatorio y el plan del §4.2;
   - C-07: el SHA-256 sin firma ni MAC no autentica al emisor y la cabecera no se verifica. Para S4: firma o MAC del archivo, más la consistencia `totalRegistros == registros.size()`, la suma de montos y la fecha pedida;
   - L-1: el cuerpo ilegible da 502 sin cuarentena (§4.1).
3. **Archivos anteriores a V12** con hash inválido se reportan como `hashValido=true` (C-08). No hay datos reales afectados y está declarado.

---

## 7 · Re-auditoría (ronda 2) por Auditor-Claude

Codex no participa (U-16). Auditor-Claude re-audita **el nuevo diff** en una copia aislada, con puertos 18080/18090/18091 y una BD embebida nueva en el scratchpad. Condiciones para levantar OBSERVADO:

1. Suite completa del núcleo verde (0 fallos, 0 errores), con `ArquitecturaTest` 6/6, OE4 1/1 y Flyway hasta V12 sin migración nueva.
2. **Mutantes ejecutados por el auditor:** parseo antes de decidir por el hash (E-1), omitir el `UPDATE` de la rama previa (E-2), romper la canonicalización (E-3) y quitar el saneamiento (E-4). Cada uno hace fallar su prueba.
3. **E2E con el proxy alterador** (`scratchpad/concil-aud-tools/proxy_alterador.py`), con BD nueva:
   - modo `pasar` ⇒ 34/34;
   - modo `monto` ⇒ cuarentena con 0 efectos (como en la ronda 1);
   - **modo `malformado` ⇒ `hash_invalido` + caso + auditoría, sin 500**, y un segundo `POST` sin nueva descarga.
4. Contratos §9 y §3 coinciden con lo observado. La SPA muestra los rótulos de "declarado (no verificado)".
5. Veredicto esperado: **APROBADO CON OBSERVACIONES** de Auditor-Claude, con C-02 aceptado (U-19) y C-06/C-07/C-08 listados ⇒ estado del ciclo **`PENDIENTE_DE_AUDITORIA_EXTERNA`**.

## 8 · Veredicto

**OBSERVADO** (ronda 1).
- No hay bloqueantes.
- La corrección central de U-14 es sólida y está verificada de punta a punta: un archivo alterado no concilia, no cambia ningún pago, no pide reversos y la invalidez no se lava.
- Queda abierto C-01 (MEDIO) por E-1, más los BAJO E-2, E-3 y E-4.
- C-02 queda aceptado por el usuario (U-19) con el plan del §4.2.
- Tope tras la ronda 2: **`PENDIENTE_DE_AUDITORIA_EXTERNA`**.

---

## 9 · Ronda 2 (Fase E) · Consolidación del Líder · 2026-11-27

**Insumo:** sección «Ronda 2 (Fase E)» de `2026-11-26-s3-concil-auditoria-claude.md`. Veredicto: **APROBADO CON OBSERVACIONES** (0 CRÍTICO · 0 ALTO · 0 MEDIO abiertos · 3 BAJO · 3 INFO).

**Evidencia que pondero:**
- Suite completa en la copia del auditor: 172 / 0 / 0 / 1 omitida, con `ArquitecturaTest` 6/6, OE4 1/1 y Flyway en v12, sin migración nueva.
- Mutantes M-E1 a M-E4, más uno propio (M-E1c): mueren todos.
- E2E con proxy alterador en modo `pasar`: 34/34.
- Modos `monto`, `malformado`, `nulo` y `hostil`: cuarentena, caso y auditoría, con 0 transiciones, 0 reversos, `cadenaIntegra:true` y 0 errores 500.

Todo coincide con lo que entregó el Carpintero.

**Código abierto otra vez por mí:**
- `SuicheHttp.java:76-138`: con hash inválido no interpreta los registros (`:103-108`); con hash válido, el parseo va dentro de `try` y da 502 (`:110-114`).
- La conversión `registro()` (`:135-138`) sigue usando `((Number) …).longValue()` / `.intValue()`.
- `Conciliador.java:72-73`: compara `montoCts` exacto.

### 9.1 · Estado de las correcciones y de los hallazgos

| ID (cierre) | Hallazgo AC | Corrección | Estado en la ronda 2 |
|---|---|---|---|
| C-01 + L-1 | H-01 MEDIO | E-1 | **CERRADO.** Con hash inválido, el contenido no se interpreta y se aplica la cuarentena. En E2E, `malformado` y `nulo` ya no dan 500. Queda un residual más amplio que L-1: ver R2-02 |
| C-02 | H-02 MEDIO | — | **ACEPTADO (U-19).** Plan de doble control para S4 en §4.2 |
| C-03 | H-03 BAJO | E-2 | **CERRADO** (la prueba usa el repositorio real; el mutante M-E2 muere) |
| C-04 | H-04 BAJO | E-3 | **CERRADO** (canonicalización propia de la prueba; M-E3 muere) |
| C-05 | H-05 BAJO | E-4 | **CERRADO.** `TextoNoConfiable` se aplica una vez y da el mismo valor en la fila, la auditoría, el caso y el log. La SPA rotula "(declarado, no verificado)" |
| C-06 | H-06 BAJO | R10 | **ABIERTO, diferido a R10** (plan D-12) |
| C-07 / C-08 | H-07 / H-08 INFO | — | Sin cambios: residual declarado |
| — | **R2-01** BAJO (nuevo) | — | **Se documenta.** Ver §9.2 |
| — | **R2-02** BAJO (nuevo) | — | **Se documenta.** Ver §9.2 |
| — | **R2-03** INFO (nuevo) | — | Sin acción. Opcional para S4: agregar `\p{Cs}` a `TextoNoConfiable` y usar el mismo marcador `(sin nombre)` en la auditoría y el log cuando el nombre es `null` |

### 9.2 · Resolución de R2-01 y R2-02 (preferencia de la mesa: documentar, sin reabrir código)

**R2-01 · Con hash válido, la forma solo se valida en parte → se documenta, con una salvedad que declaro.**

- **Efecto que encontré en el código.** Lo dejo dicho, como pidió la mesa. Un registro que trae el hash válido y `montoCts` fraccionario o mayor que 2^63 se **trunca o desborda** (`SuicheHttp.java:137`). Ese valor entra al `Conciliador` (`:72`), y si coincide con el del pago, el pago pasa de `CAPTURADO` a `CONCILIADO` (`ServicioConciliacion`, rama sin diferencia). Es decir: **un dato malformado puede producir una transición de estado de pago**, en vez del 502 que promete el contrato.
- **Por qué no impide documentarlo:**
  1. **No mueve dinero.** `CONCILIADO` no ordena ninguna transferencia. El truncado solo puede llevar a "coincide": no crea reversos que la comparación exacta no habría creado igual.
  2. **La única fuente posible es el propio suiche**, que firma el archivo con un hash válido y declara un monto que no es un entero de céntimos. Eso viola su contrato. El simulador nunca lo hace: es determinista y siempre emite enteros.
  3. **No da poder nuevo a un atacante.** Quien puede recalcular el hash ya puede poner cualquier monto entero (residual C-07 / U-13).
  4. La diferencia oculta es menor de 1 céntimo, o un valor absurdo, así que no representa dinero real.
  5. Un `estado` o un largo fuera de dominio dan **409 sin persistir** (`tx.execute`): no hay escritura parcial.
- **Severidad: BAJO.** No hay duda razonable de dinero que obligue a subirla (CLAUDE.md §6).
- **Salvedad.** El fix es pequeño y local: en `registro()`, `longValueExact()`/`intValueExact()` solo sobre tipos enteros, validar `estado` y los largos, y lanzar `servicioExterno(FORMATO_INVALIDO)`, con los casos 9–11 sugeridos por el auditor. Si el usuario lo prefiere antes de la entrega, entra como **E-5 opcional** y una re-auditoría corta del adaptador. Si no, pasa a S4. **No condiciona el veredicto.**

**R2-02 · El residual L-1 es más amplio de lo declarado → se documenta.**

- **Verificado en código:** `ArchivoDto` está tipado (`:77-78`), así que un elemento de `registros` que no es objeto, o un `registros` que no es arreglo, falla en Jackson **antes** de que se pueda calcular el hash. El resultado es 502 sin cuarentena (`:96-98`).
- **Por qué es aceptable para S3:**
  - No tiene efectos: no se persiste nada, no hay transiciones ni reversos, y el reintento queda abierto.
  - No da poder nuevo: quien altera el archivo en tránsito también puede truncar el cuerpo o cortar la conexión.
- **Lo que sí es débil es la trazabilidad.** Corrijo lo que afirmé en §4.1 ("el 502 deja rastro"):
  - un `POST` manual con 502 **no escribe ninguna línea** en el log del núcleo;
  - el worker corre una vez al día, sobre "ayer", sin reintento, y solo deja un `log.error`.

  Un día puede quedar `sin_archivo` sin caso ni auditoría. Se declara así en R8.

### 9.3 · Lo que pasa a R8 y R10 (lo recoge el Carpintero de documentos)

**R8 (STRIDE / protección de datos), Carpintero-B:**
1. **C-02 / U-19:** una fecha en cuarentena no se re-concilia en el MVP. Control compensatorio: sin efectos de dinero, caso de prioridad alta y auditoría, y ninguna remediación manual autorizada. Plan de doble control para S4 en §4.2.
2. **C-07 / U-13:** el SHA-256 sin firma ni MAC no autentica al emisor, y la cabecera no se verifica. Para S4: firma o MAC, más la consistencia de `totalRegistros`, la suma de montos y la fecha pedida.
3. **L-1 + R2-02:**
   - un cuerpo ilegible, un elemento de `registros` que no es objeto o un `registros` que no es arreglo dan 502 **sin cuarentena ni rastro** en un `POST` manual;
   - el worker solo deja `log.error`, una vez al día.

   Para S4: deserializar `registros` sin tipo para mandar esas roturas a cuarentena, abrir caso o auditoría (`CONCILIACION_FALLIDA`) cuando la conciliación diaria falle con `SERVICIO_EXTERNO`, y reintentar el worker.
4. **R2-01:** con hash válido, un monto o una línea fraccionarios o desbordados se truncan y pueden llevar un pago a `CONCILIADO`. Un `estado` o un largo fuera de dominio dan 409 en vez de 502. No hay movimiento de dinero y la única fuente posible es el propio suiche. Fix pequeño para S4 (o E-5 opcional si el usuario lo pide).
5. **C-08:** los archivos anteriores a V12 se reportan como `hashValido=true`. **R2-03:** las mejoras opcionales de `TextoNoConfiable`.

**R10 (sincronización de documentos existentes):**
1. **`docs/arquitectura.md`** (C-06 / H-06):
   - fila `ArchivoLiquidacionRechazado | pagos | backoffice (abre caso)` en la tabla de eventos (`:69`);
   - fila R-19 (`:130`): cuarentena `hash_invalido`, contenido no interpretado con hash inválido, V12, `ConciliacionHashInvalidoIntegracionTest` y `SuicheHttpLiquidacionTest`;
   - §8: "fecha en cuarentena no re-conciliable (U-19)".
2. **`docs/contrato-api.md` §9 (`:309-312`) y `docs/contrato-simuladores.md` §3 (`:155-158`).** Precisión de texto, por R2-01 y R2-02:
   - "malformado ⇒ cuarentena" cubre solo registros con campos faltantes, ilegibles o `null`;
   - un elemento que no es objeto, `registros` que no es arreglo o una cabecera ilegible ⇒ `502 SERVICIO_EXTERNO`, sin registrar;
   - con hash válido, un `estado` o un largo fuera de dominio ⇒ `409 CONFLICTO`, sin registrar (mientras no se aplique el fix de R2-01);
   - los números no enteros se truncan (limitación conocida).
3. **`README.md`:** conteos de pruebas reales (núcleo 172 / 0 / 0 / 1 en esta ronda; se fijan con la cifra de H-17).

### 9.4 · Veredicto del ciclo (ronda 2)

**`PENDIENTE_DE_AUDITORIA_EXTERNA`** (U-16).
- La auditoría interna da **APROBADO CON OBSERVACIONES** y no hay bloqueantes ni MEDIO abiertos. C-02 está aceptado por el usuario (U-19).
- Pendientes listados: R2-01 y R2-02 (BAJO, a R8/R10 o S4), C-06 (BAJO, a R10), y C-07, C-08 y R2-03 (INFO).
- No equivale a `APROBADO` doble. Si el usuario reactiva a Codex, audita este mismo paquete sin leer el informe de Auditor-Claude.
- Si la verificación integrada final (H-17) falla en algo de este paquete, vuelve a OBSERVADO.

> **Nota (§10):** este veredicto queda **reemplazado** por la consolidación con Codex.

---

## 10 · Consolidación con Codex (U-22) · 2026-11-27

### 10.0 · Insumos y forma de pesarlos

- **Codex:** `2026-11-26-s3-concil-auditoria-codex.md` (rondas 1 a 3 en un solo informe). Veredicto: **RECHAZADO** (2 CRÍTICO · 1 ALTO · 2 MEDIO, uno de ellos aceptado · 2 BAJO · 2 INFO).
  - **Ejecutó:** 35 pruebas sin BD en verde, y sondas con el adaptador real (`MockRestServiceServer`) y el servicio con puertos en memoria.
  - **NO EJECUTÓ:** PostgreSQL, OE4 ni E2E.
- **Auditor-Claude:** «Ronda 3» de `2026-11-26-s3-concil-auditoria-claude.md`. Veredicto: APROBADO CON OBSERVACIONES; cierra R2-01 (E-5). Abiertos: BAJO/INFO, incluido R3-01.
- **Cómo los peso:** los CRÍTICO y el ALTO de Codex vienen de sondas con dobles y de lectura de código. Por eso **los verifiqué yo en el código** antes de resolver (citas abajo). Auditor-Claude no los reportó: no hay una postura contraria con evidencia. Su R3-01 (INFO) toca el mismo punto que H-03 de Codex.

### 10.1 · Verificación propia y resolución

**CX-H-01 · CRÍTICO (confirmado): un archivo sin arreglo `registros` se toma como día sin operaciones y ordena reversos**

- **Código:** `SuicheHttp.java:105`. `a.registros() == null ? List.of() : …` corre **antes** del hash. Si el campo `registros` falta o viene `null` y el hash declarado es el SHA-256 de `[]`, `hashCoincide` da `true`.
- **Qué pasa después:**
  - `ServicioConciliacion.java:76-77` guarda el archivo como `recibido`.
  - `Conciliador.java:68-69` marca **cada** pago `CAPTURADO` del día como `falta_suiche`.
  - `ServicioConciliacion.java:105-108` lo pasa a `CON_DIFERENCIA`, llama a `reversarEnSuiche` y lo pasa a `REVERSADO`.
- **Efecto:** reverso de todos los pagos del día, es decir, dinero movido, a partir de una respuesta malformada. El contrato (`contrato-api.md` §9) promete 502 para un cuerpo malformado. Es preexistente (estaba en HEAD).
- **Resolución: CRÍTICO** (AGENTS §3: "dinero incorrecto").
  - Atenuante: hace falta que el propio suiche (o el canal) entregue un cuerpo sin el arreglo, y un atacante que ya controla el canal puede mandar `[]` legítimo con su hash (C-07, U-13).
  - Aun así, el caso cubierto por el contrato es **un error del suiche**, no un ataque, y ese error produce reversos masivos. Hay duda de dinero, así que prevalece la mayor (CLAUDE.md §6).

**CX-H-02 · CRÍTICO (confirmado): un archivo íntegro de otra fecha ordena reversos del día solicitado**

- **Código:**
  - `insertarArchivo` escribe `fecha_liquidacion = a.fechaLiquidacion()`, la que **declara** el archivo (`PersistenciaPagosJdbc.java:197-202`).
  - El servicio selecciona los pagos del día **solicitado** (`ServicioConciliacion.java:79-82`).
  - El hash cubre solo `registros` (`SuicheHttp.java:128-132`), así que la fecha no está protegida.
- **Escenario** (pido el 10 y llega el archivo íntegro del 11):
  - los pagos del 10 no se encuentran ⇒ `falta_suiche` ⇒ reverso;
  - el archivo queda guardado como del 11, así que la consulta del 10 dice `sin_archivo`;
  - cuando llegue la conciliación real del 11, la idempotencia (`:66-71`) devuelve lo ya hecho y los pagos del 11 **nunca se concilian con su archivo**.
- **Antecedente:** el Carpintero lo declaró en la ronda 1 (`-cambios.md` §5.5: "la fecha del archivo no se valida contra la solicitada", "preexistente, fuera de alcance"). Ni Auditor-Claude ni yo **ponderamos su efecto en dinero**: fue una omisión mía en el cierre de la ronda 1.
- **Resolución: CRÍTICO.**

**CX-H-03 · ALTO (confirmado; AC lo tenía como INFO R3-01) → ALTO: cabecera con coerción y campos obligatorios sin validar en la rama de hash válido**

- **Código:**
  - `ArchivoDto` (`SuicheHttp.java:77-78`) tipa `int totalRegistros` y `long montoTotalCts`. Jackson acepta por defecto un decimal en un campo entero y lo trunca: `1234.9` ⇒ 1 234 céntimos, según la sonda de Codex.
  - En la rama válida, `insertarArchivo` lo persiste en `monto_total_cts`, que la SPA muestra como "Monto liquidado".
  - `fechaLiquidacion`/`nombreArchivo` nulos o un nombre de más de 120 caracteres llegan al `INSERT` y dan **409** por la restricción (`V4__pagos.sql:99,101`), sin efectos porque ese `INSERT` va antes de conciliar.
- **No entra al cálculo de diferencias.**
- **Resolución: ALTO.** Es un valor de dinero persistido con punto flotante truncado (R-01) y rompe el contrato §9 ("hash válido y formato inválido ⇒ 502 sin registrar"). Las dos cosas son ALTO según AGENTS §3. Auditor-Claude lo vio como INFO porque no afecta el cálculo, pero la letra de R-01 y del contrato manda.
- La comprobación de consistencia (`totalRegistros == registros.size()` y `montoTotalCts == Σ montoCts`) es compatible con el simulador real: `SuicheService.java:180-187` emite exactamente `registros.size()` y la suma de los montos. Por eso **entra ahora** y no en S4 (cierra también R3-01 y parte de C-07).

**CX-H-04 · MEDIO (confirmado): un reintento sobre una fila `recibido` concilia con una descarga distinta de lo persistido → se corrige en parte y se justifica en parte**

- **Código:**
  - Con `previo` en `recibido`, se reutiliza `idPrevio` (`ServicioConciliacion.java:76-77`, sin `insertarArchivo`), pero los resultados se calculan con los registros de la **nueva** descarga (`:83-93`).
  - La FK `(id_archivo, linea)` (`V4__pagos.sql:127`) los liga a líneas del archivo **anterior**: la evidencia queda incoherente.
  - Con resultados parciales previos, `resultado_pago_uk` (`V4:129`) hace fallar el reintento con 409.
- **Qué se corrige (E-9):** si el hash de la nueva descarga no coincide con el `hash_archivo` persistido de la fila `recibido`, el reintento devuelve 502, **sin efectos y con auditoría**. Así la evidencia nunca se mezcla.
- **Qué se justifica** (requiere **aceptación del usuario**, propuesta U-23): la reanudación con el **mismo** hash y resultados parciales puede quedar en 409 y requerir intervención.
  - Sin doble efecto de dinero: `resultado_pago_uk` impide resultados duplicados, y un pago ya `REVERSADO` no vuelve a reversarse.
  - **L-3** (lo noté al verificar, preexistente): un pago que quedó en `CON_DIFERENCIA` por una caída entre la transición y el reverso (`:106-108`) sale del filtro de `:88` y ningún proceso lo retoma.

  Las dos cosas se declaran en R8, con un plan para S4: reanudación idempotente con `ON CONFLICT` sobre los resultados, y un worker que retome los `CON_DIFERENCIA` sin reverso.

**Resto de Codex (sin desacuerdo):**
- **H-05 BAJO** = R2-02 / L-1: documentado (§9.3, R8).
- **H-06 MEDIO** = C-02: **aceptado por el usuario (U-19)**. No se reabre; plan para S4 en §4.2.
- **H-07 INFO** = C-07.
- **H-08 BAJO:** los contratos dicen 64 bits para `linea`, pero el adaptador y la columna usan 32 (`SuicheHttp.java:149`, `V4:108`). Pasa a R10 junto con C-06.
- **H-09 INFO** = C-08.

### 10.2 · Tabla consolidada vigente

| ID | Origen | Severidad final | Estado |
|---|---|---|---|
| C-01, C-03, C-04, C-05, R2-01 | AC (rondas 1 a 3) + Codex (confirma las conversiones exactas por registro) | — | **CERRADOS** |
| **C-09** | Codex H-01 | **CRÍTICO** | Abierto → **E-6** |
| **C-10** | Codex H-02 (+ `-cambios.md` §5.5 ronda 1) | **CRÍTICO** | Abierto → **E-7** |
| **C-11** | Codex H-03 + AC R3-01 | **ALTO** | Abierto → **E-8** |
| **C-12** | Codex H-04 (+ L-3 del Líder) | MEDIO | **E-9** (guarda de hash distinto) + justificación del resto (**pendiente de aceptación del usuario**) |
| C-02 | AC H-02 + Codex H-06 | MEDIO | **ACEPTADO (U-19)** |
| C-06 + Codex H-08 | AC + Codex | BAJO | R10 |
| R2-02 / L-1 + Codex H-05 | AC + Codex | BAJO | R8 / S4 |
| C-07, C-08, R2-03 + Codex H-07, H-09 | AC + Codex | INFO | R8 / S4 |

**Bloqueantes (unión de CRÍTICO y ALTO): C-09, C-10 y C-11.**

### 10.3 · Correcciones para el Carpintero-A (Fase E, ronda 4), por prioridad de dinero

**Reglas comunes:**
- Sin migración nueva. No cambiar `Conciliador`, `EstadoPago`, OE4 ni el simulador.
- Las pruebas de integración corren sobre PostgreSQL real (Codex, condición 4). Se reportan suite completa, OE4 y Flyway v12.
- Cada corrección lleva su **control negativo** (revertirla ⇒ la prueba falla), con el log archivado en `evidencias/concil/ronda4-*`.
- Entrega: sección «Ronda 4 (E-6…E-9)» en `-concil-cambios.md`.

**E-6 · C-09 (CRÍTICO): la ausencia del arreglo no es un día vacío.**
- **Código:** en `SuicheHttp.liquidacion`, si `registros` falta o es `null`, `502 SERVICIO_EXTERNO` sin persistir. El arreglo explícito `[]` con su hash correcto sigue siendo válido.
  - Para distinguir "falta" de "null", basta con que `ArchivoDto.registros` llegue `null` en los dos casos y se rechace. No hace falta distinguirlos entre sí: los dos dan 502.
- **Prueba:** en `SuicheHttpLiquidacionTest`, los tres casos con el SHA-256 de `[]`:
  - campo ausente ⇒ 502;
  - `null` ⇒ 502;
  - `[]` ⇒ `hashValido=true` con 0 registros.
  - Se mantiene el caso `[null]` con hash discrepante ⇒ cuarentena.
- **Integración:** con `SuicheFalso` no se puede ejercitar el adaptador. Basta la prueba de adaptador, más la E2E del auditor (ver §10.4).
- **Control negativo:** restaurar `null ⇒ List.of()` ⇒ fallan los dos primeros casos.

**E-7 · C-10 (CRÍTICO): la fecha del archivo debe ser la solicitada.**
- **Código:** en `ServicioConciliacion.conciliar`, **en la rama de hash válido**, antes de `insertarArchivo`: si `archivo.fechaLiquidacion()` es `null` o distinta de `fecha`, entonces:
  - `502 SERVICIO_EXTERNO` sin persistir;
  - WARN con las dos fechas;
  - auditoría `CONCILIACION_ARCHIVO_FECHA_DISTINTA`, sin PII (esta auditoría va en su propia transacción y no deja fila de archivo).

  Se pone en el servicio (regla de aplicación de R-19) para que la prueban los dobles.
- **La rama de hash inválido no cambia:** la cuarentena sigue registrándose con la fecha **solicitada** (`insertarArchivoEnCuarentena`), sin importar la fecha declarada.
- **Por qué:** si la comparación de fecha fuera antes de la cuarentena, quien altera el archivo podría **evitar la alerta** con solo cambiar la fecha declarada. Es el mismo patrón que se cerró en C-01. La cuarentena no tiene efectos de dinero.
- **Prueba de integración** en `ConciliacionHashInvalidoIntegracionTest` o en una clase nueva: el `SuicheFalso` fuerza para la fecha D un archivo **íntegro** declarado D+1, con un pago `CAPTURADO` en D. Afirmar:
  - 502;
  - 0 filas de archivo para D y para D+1;
  - 0 resultados, 0 transiciones y 0 reversos;
  - el pago sigue `CAPTURADO`;
  - la auditoría `…_FECHA_DISTINTA`;
  - un reintento posterior con el archivo correcto concilia con normalidad.
- **Control negativo:** quitar la guarda ⇒ la prueba falla (aparece un reverso).

**E-8 · C-11 (ALTO): cabecera estricta y coherente en la rama válida.**
- **Código:** en `SuicheHttp`, la cabecera se lee sin coerción: `totalRegistros` y `montoTotalCts` como enteros exactos, con la misma función `entero()` de E-5 (por ejemplo, tipando esos campos como `Object` en el DTO).
- **En la rama válida, se exige:**
  - `fechaLiquidacion` y `nombreArchivo` no nulos;
  - `nombreArchivo` ≤ 120;
  - `totalRegistros == registros.size()`;
  - `montoTotalCts == Σ montoCts` (suma exacta de `long`, con `Math.addExact`).

  Cualquier violación da `502 SERVICIO_EXTERNO` sin persistir.
- **En la rama de cuarentena** se conserva la normalización tolerante: una cabecera ilegible sigue cayendo en 502 por R2-02, que está documentado.
- **Contrato:** actualizar §9 y el §3 de simuladores (lo hace el Carpintero-A porque cambia el comportamiento).
- **Prueba de adaptador:**
  - con hash de registros correcto: total decimal, total como texto, total desbordado, fecha nula, nombre nulo, nombre de 121 caracteres, conteo distinto y suma distinta ⇒ 502;
  - control: el archivo del simulador (conteo y suma coherentes) ⇒ válido.
- Además, E2E 34/34 con el simulador real, para demostrar que la consistencia no rompe la demo.
- **Control negativo:** quitar la comprobación de suma ⇒ falla el caso de suma distinta; volver al DTO tipado `long` ⇒ falla el caso del decimal.

**E-9 · C-12 (MEDIO, parte que se corrige): reintento con un archivo distinto del persistido.**
- **Código:** en `ServicioConciliacion.conciliar`, si `previo` está en `recibido` y el hash de la descarga nueva (válido) difiere del `hash_archivo` persistido, entonces:
  - `502 SERVICIO_EXTERNO`;
  - auditoría `CONCILIACION_ARCHIVO_DISTINTO_DEL_RECIBIDO` (fecha, los dos hashes acotados);
  - sin resultados, transiciones ni reversos.
- **Prueba de integración:**
  - Preparación: fila `recibido` con registros del archivo A, persistida con el repositorio real, y un archivo B íntegro distinto para la misma fecha.
  - Con B: afirmar 502, la auditoría, 0 resultados y 0 transiciones.
  - Control: el mismo A otra vez concilia y queda `procesado`.
- **Control negativo:** quitar la guarda ⇒ falla.
- **Lo no corregido (reanudación con resultados parciales y L-3)** queda justificado en §10.1, **a la espera de la aceptación del usuario**. Si no la acepta, se abre E-10 (reanudación idempotente) en S4 o antes, según decida.

**Si el usuario recorta por plazo:** E-6 y E-7 **no se recortan** (mueven dinero). E-8 es ALTO: solo se recorta con su aceptación escrita, documentándolo en R8. E-9 es lo primero que se puede pasar a justificación.

### 10.4 · Re-auditoría (ronda 4)

Se re-audita **en paralelo, por los dos auditores**, sobre el diff de E-6 a E-9 (CLAUDE.md §6, Fase E). Por el criterio de tokens de U-22, Codex se limita a ese diff y a sus condiciones.

**Auditor-Claude:**
- suite completa sobre PostgreSQL, con OE4 1/1 y `ArquitecturaTest` 6/6;
- controles negativos de E-6 a E-9 ejecutados por el auditor;
- E2E con el proxy alterador, con modos nuevos:
  - `sinregistros` (campo ausente con el hash de `[]`) ⇒ 502 y los pagos siguen `CAPTURADO`;
  - `otrafecha` (archivo íntegro de D+1) ⇒ 502 sin reversos;
  - `cabeceradecimal` ⇒ 502;
  - más `pasar` 34/34, y `monto` y `malformado` en cuarentena.

**Codex:** repite sus sondas de H-01, H-02 y H-03 sobre el adaptador y el servicio reales, y comprueba que ya no hay llamada de reverso.

**Veredicto alcanzable:** con las dos auditorías sin CRÍTICO, ALTO ni MEDIO abiertos (C-02 aceptado por U-19, y C-12 con E-9 más la justificación aceptada), **APROBADO CON OBSERVACIONES (doble)**.

### 10.5 · Lo que se añade a R8 y R10

- **R8:**
  - C-12, la parte justificada: la reanudación con resultados parciales puede quedar en 409.
  - L-3: un pago que quedó `CON_DIFERENCIA` sin reverso por una caída no lo retoma ningún proceso. Plan para S4.
  - Explicitar que la autenticidad del archivo (C-07) sigue siendo el residual mayor: E-6 a E-8 detectan archivos inconsistentes o mal dirigidos, pero no a un emisor que recalcula el hash.
- **R10:** Codex H-08 (contratos: `linea` es de 32 bits; describir las dos ramas de formato y los 502 nuevos de E-6, E-7 y E-9), además de lo ya listado en §9.3.

### 10.6 · Veredicto del ciclo

**OBSERVADO**, con bloqueantes C-09 y C-10 (CRÍTICO, reversos indebidos) y C-11 (ALTO).
- Una sola auditoría no los detectó. Con las dos, el ciclo deja de estar `PENDIENTE_DE_AUDITORIA_EXTERNA` y pasa a OBSERVADO hasta cerrar E-6 a E-9 con la re-auditoría doble.
- **Para la mesa y el usuario:**
  - decidir la aceptación de la parte justificada de C-12 (propuesta U-23);
  - E-6 y E-7 son lo primero en la cola del Carpintero-A, antes que la Fase E de Seguridad, porque mueven dinero.

> **Nota (§11):** este veredicto queda reemplazado por la ronda 4.

---

## 11 · Ronda 4 (E-6…E-9): consolidación con las dos auditorías · 2026-11-27

### 11.0 · Insumos

| Auditoría | Veredicto | Qué ejecutó | Qué no ejecutó |
|---|---|---|---|
| **Codex** («Ronda 4» de `-concil-auditoria-codex.md`) | **RECHAZADO** | 38/38 pruebas sin BD; sondas con el adaptador, el servicio, `ProcesadorPago` y `ManejadorErrores` reales, y puertos en memoria | PostgreSQL, OE4 y E2E |
| **Auditor-Claude** («Ronda 4» de `-concil-auditoria-claude.md`) | **OBSERVADO** por un MEDIO (R4-01) | Suite **211/0/0/1** (OE4 1/1, `ArquitecturaTest` 6/6, Flyway v12); 8 mutantes (incluidos dos propios); E2E con proxy en 4 corridas con BD nueva y 13 modos (`pasar` 34/34); `backend/data` intacto | — |

**Cómo los peso:**
- Lo que Codex no ejecutó (la integración) lo cubre la ejecución de Auditor-Claude.
- Las sondas de Codex con tipos JSON no canónicos y con un nombre que trae un PAN son **nuevas**: Auditor-Claude no las probó. Por eso las verifiqué en el código.

### 11.1 · Lo cerrado (las dos auditorías coinciden)

| ID | Evidencia |
|---|---|
| **C-09** (CRÍTICO) | E-6 (`SuicheHttp.java:116-119`). Codex: 502 y 0 reversos con el arreglo ausente o `null`. AC: M-E6 muere; E2E `sinregistros` y `registrosnull` sin reversos |
| **C-10** (CRÍTICO) | E-7 (`ServicioConciliacion.java:79-81`, `:145-156`). Codex: 502, 0 filas en las dos fechas y 0 reversos. AC: M-E7 reproduce el reverso y muere; E2E `otrafecha` con 0 reversos y el reintento correcto |
| **C-12** (MEDIO, parte corregible) | E-9 (`:82-84`, `:163-173`). Codex: 502 y 0 efectos; el mismo hash reanuda. AC: M-E9 muere; E2E con la fila `recibido` ajena. **El resto está aceptado (U-24)** |
| C-11 (ALTO), totales | E-8: totales sin coerción, `entero()` y `Math.addExact`. Codex: 16 entradas rechazadas. AC: M-E8a/b/c mueren. **La parte de los totales se cierra; la de la fecha y el nombre sigue abierta** (§11.2) |
| U-14 (cuarentena) | Sin regresión. AC: M-E1-r4 muere; E2E `monto`, `malformado` y `otrafechamal` dan `hash_invalido` con la fecha solicitada. Codex: `[null]` con fechas declaradas 10, 11 o ausente da cuarentena para el día 10 |
| C-02 / Codex H-06 | **ACEPTADO (U-19)**, sin cambios |

### 11.2 · Verificación propia y resolución de lo abierto

**C-11 residual · Codex H-03 (ALTO) → ALTO: coerción de tipos en la fecha y el nombre**

- **Código:** `ArchivoDto` (`SuicheHttp.java:85`) sigue tipando `LocalDate fechaLiquidacion` y `String nombreArchivo`.
  - Jackson acepta `[2025,6,10]` como `LocalDate` (formato de arreglo de JavaTime) y `123` como `"123"`.
  - Las comprobaciones de E-8 (`fecha` y `nombre` no nulos, largo ≤ 120) actúan sobre valores **ya convertidos**.
- **Matiz que verifiqué:** el reverso de la sonda de Codex (`[]` explícito, totales 0) **no lo crea la coerción**. Un archivo **bien formado** con `"2025-06-10"` y `[]` íntegro produce el mismo reverso: es la semántica correcta de "el suiche declara un día sin operaciones" (residual de autenticidad C-07/U-13).
- **Lo que sí rompe** es el contrato §9: hash válido con formato inválido debe dar 502 sin registrar, y una fecha en arreglo o un nombre numérico no son `yyyy-MM-dd` ni texto (`contrato-simuladores.md` §1, §3).
- **Resolución: ALTO.** Es "contrato roto" (AGENTS §3), el mismo criterio con el que se subió C-11 en §10.1. El arreglo es trivial y del mismo tipo que E-8.

**C-13 · Codex H-10 (ALTO) → ALTO: el nombre (y el hash) externos pueden llevar un PAN a la auditoría inmutable**

- **Código:** `archivoDeOtraFecha` (`ServicioConciliacion.java:151-152`) escribe `nombreArchivo` y `hashDeclarado` en el `detalle` de `CONCILIACION_ARCHIVO_FECHA_DISTINTA`, pasando solo por `TextoNoConfiable.acotar`. Esa función quita los caracteres de control y recorta, **pero no detecta un PAN**. `AuditoriaJdbc` serializa el detalle a JSONB en `auditoria.evento`, que es append-only (R-10).
- **Lo mismo pasa en código preexistente, del propio paquete:**
  - la cuarentena (`:187` log, `:202` auditoría, `:211` evento `ArchivoLiquidacionRechazado` ⇒ `event_publication` y la descripción del caso en `ServicioBackoffice.java:95`);
  - la columna `archivo_liquidacion.nombre_archivo`;
  - el `hashDeclarado` (texto libre externo de hasta 64 caracteres), en las dos auditorías.
- **Resolución: ALTO.** Es R-02 sobre un ledger inmutable: el dato no se puede borrar, y en duda prevalece la mayor. Es el mismo criterio que C-12/C-13 de `-seg-cierre.md` §9.1. La probabilidad es baja (hace falta un suiche que ponga un PAN en el nombre), pero el daño sería irreversible.

**C-14 · AC R4-01 (MEDIO) → MEDIO: ninguna prueba protege que la cuarentena vaya antes que la guarda de fecha**

- **Código:** el orden actual es correcto: cuarentena en `:75-78` y luego fecha en `:79-81`. Lo confirma el E2E `otrafechamal` de AC.
- Pero el mutante que lo invierte pasa 27/27. Todas las pruebas de cuarentena usan la **misma** fecha (`ConciliacionHashInvalidoIntegracionTest.java:56,180,248`).
- Es la regla que el contrato promete y que el §10.3 justificó: cambiar la fecha no debe evitar la alerta.
- **Resolución: MEDIO** (prueba faltante de una regla, AGENTS §3). Se corrige solo con una prueba.

**C-15 · AC R4-02 (BAJO):** el contrato describe de más la rama de cuarentena. Se corrige el texto en E-13.

**AC R4-03 (INFO):** el 502 de E-6 no deja rastro, y una fila `recibido` con otro hash bloquea el día. Es la misma clase que R2-02/H-05, ya en R8; la remediación es la de C-02/U-24, para S4.

**Bloqueantes (unión de CRÍTICO y ALTO): C-11 residual y C-13.**

### 11.3 · Correcciones para el Carpintero-C, priorizadas

**Reglas comunes:**
- Sin migración nueva. No cambiar `Conciliador`, OE4 ni el simulador.
- **No editar `DetectorPan`:** pertenece al paquete `-seg-` y lo amplía su E-8. Conciliación solo lo **usa** (mismo módulo `pagos.dominio`).
- Cada corrección lleva su **control negativo** (revertirla ⇒ la prueba falla), con el log en `evidencias/concil/ronda5-*`.
- Entrega: «Ronda 5» en `-concil-cambios.md`.

**E-10 · C-11 residual (ALTO): fecha y nombre con su tipo JSON original.**
- **Código:** en `ArchivoDto`, `fechaLiquidacion` y `nombreArchivo` pasan a `Object`, como los totales en E-8.
  - En la **rama de hash válido** se exige: fecha **texto** `yyyy-MM-dd` (`LocalDate.parse` estricto) y nombre **texto** no vacío de ≤ 120 caracteres. Si no, 502 sin persistir.
  - En la **rama de cuarentena** se mantiene la lectura tolerante: una fecha no textual se ignora, porque la cuarentena usa la fecha solicitada, y el nombre se convierte a texto para la evidencia (pasando por E-11).
- **Pruebas de adaptador** (amplían el caso 19), con el SHA-256 de `[]` coherente y totales 0:
  - `"fechaLiquidacion":[2025,6,10]` ⇒ 502;
  - `"nombreArchivo":123` ⇒ 502.
  - Controles: el mismo archivo con `"2025-06-10"` y un nombre de texto ⇒ válido; y fecha en arreglo con hash discrepante ⇒ cuarentena.
- **Prueba adaptador → servicio:** `MockRestServiceServer` con el `SuicheHttp` real dentro del servicio, como en la sonda de Codex, o un test de integración equivalente. Con un pago `CAPTURADO` y la fecha en arreglo: 502, 0 archivos y 0 reversos.
- **Control negativo:** volver a `LocalDate` y `String` en el DTO ⇒ fallan los dos casos.

**E-11 · C-13 (ALTO): ningún texto externo con forma de PAN entra a la evidencia.**
- **Código:** una sola función de evidencia en `pagos.dominio`, por ejemplo `TextoNoConfiable.paraEvidencia(texto, max)`: hace `acotar` y, si `DetectorPan` detecta un PAN, devuelve el marcador fijo `"[omitido: forma de PAN]"`.
- **Se aplica a todo uso del nombre y del hash declarados que vienen del suiche:**
  - las auditorías `CONCILIACION_ARCHIVO_FECHA_DISTINTA`, `…_DISTINTO_DEL_RECIBIDO` y `…_EN_CUARENTENA`;
  - el evento `ArchivoLiquidacionRechazado` (y con él la descripción del caso);
  - los WARN;
  - la fila de cuarentena (`insertarArchivoEnCuarentena`).
- **Decisión (con Codex):** en `FECHA_DISTINTA` **se omite el nombre**. Bastan las dos fechas y el hash para correlacionar.
- **Pruebas:**
  - unitaria de `paraEvidencia`: un PAN contiguo, uno dentro del nombre (`LIQ_4111111111111111.json`), un hash hexadecimal normal (no se marca) y `null`;
  - integración ①: un archivo íntegro de otra fecha cuyo nombre lleva `4111111111111111` ⇒ 502 y `FECHA_DISTINTA` **sin el valor**;
  - integración ②: una cuarentena con nombre y `hashDeclarado` con un PAN ⇒ ni la fila, ni `auditoria.evento`, ni `event_publication`, ni `backoffice.caso_soporte` contienen el valor. Se puede comprobar con el barrido Luhn de `SinPanIntegracionTest` limitado a esas tablas o con una consulta directa.
- **Control negativo:** volver a `acotar` ⇒ fallan ① y ②.
- Una consecuencia: el SPA del backoffice ya no podrá mostrar ese valor, porque nunca se guarda.

**E-12 · C-14 (MEDIO): prueba del orden cuarentena → fecha.**
- **Prueba:** en `ConciliacionHashInvalidoIntegracionTest`, el `SuicheFalso` fuerza para D un `ArchivoLiquidacion(D+1, …, hashValido=false, …)`. Se espera:
  - 200 `hash_invalido` con fila **para D**, 0 filas para D+1, caso `conc-hash:D` y `CONCILIACION_ARCHIVO_EN_CUARENTENA` ×1;
  - **0** `CONCILIACION_ARCHIVO_FECHA_DISTINTA`;
  - 0 resultados, transiciones y reversos.
- **Control negativo:** M-E7-orden (adelantar la guarda de fecha) ⇒ falla.

**E-13 · C-15 (BAJO): contrato.** En `contrato-api.md` §9 y `contrato-simuladores.md` §3:
- `registros` ausente o `null` ⇒ 502 **siempre**, también con hash discrepante;
- la fecha debe ser texto `yyyy-MM-dd` y el nombre, texto (E-10);
- matizar "cambiar la cabecera no evita la alerta": vale para la fecha, el nombre y los totales decimales o ausentes, pero no para totales no numéricos ni una fecha ilegible, que dan 502 (R2-02);
- un nombre o hash con forma de PAN se omite de la evidencia (E-11).

Así se cierran también la parte de contratos de Codex H-08 y de R4-02.

**Prioridad y recortes:** E-10 y E-11 **no se recortan** (ALTO). E-12 es una sola prueba: no conviene recortarla. E-13 es texto.

### 11.4 · Re-auditoría (ronda 5) y veredicto

- **Re-auditoría en paralelo** por los dos auditores sobre el diff de E-10 a E-13.
  - **Codex:** repite sus sondas de H-03 (fecha en arreglo, nombre numérico) y H-10 (nombre con un PAN) sobre el adaptador y el servicio reales.
  - **Auditor-Claude:** suite completa, controles negativos, E2E con proxy en modos nuevos `fechaarreglo`, `nombrenumero` y `nombrepan` (íntegro de otra fecha y en cuarentena), más `pasar` 34/34, y un barrido de la BD desechable sin el PAN sintético.
- **Veredicto alcanzable:** con las dos auditorías sin CRÍTICO, ALTO ni MEDIO abiertos, **APROBADO CON OBSERVACIONES (doble)**.
  - Siguen aceptados C-02 (U-19) y el resto de C-12 (U-24).
  - Pasan a R8/R10: R2-02/H-05, R4-03, C-07, C-08, R2-03 y los textos.
- **Veredicto vigente: OBSERVADO** (bloqueantes C-11 residual y C-13; MEDIO C-14).

### 11.5 · Lo que se añade a R8 y R10

- **R8:**
  - la evidencia de conciliación nunca guarda un texto externo con forma de PAN (tras E-11);
  - R4-03 (el 502 de E-6 sin rastro, y la fila `recibido` bloqueada por otro hash, que se remedia como C-02/U-24 en S4);
  - lo que ya estaba listado en §9.3 y §10.5.
- **R10:** C-06 (`docs/arquitectura.md`: eventos, R-19, §8), si E-13 no lo cubre ya en los contratos.

> **Nota (§12):** este veredicto queda reemplazado por la ronda 5.

---

## 12 · Ronda 5: consolidación y corrección FINAL (U-27/U-28) · 2026-11-27

### 12.0 · Insumos y marco

- **Codex** («Ronda 5»): **RECHAZADO**.
  - H-01, H-02, H-04 y H-10 cerrados, sin regresión.
  - H-03 abierto **por un caso**.
  - H-08 (BAJO), sobre la documentación.
- **Auditor-Claude** («Ronda 5»): **OBSERVADO** por R5-01 (MEDIO).
  - R5-02 (INFO, fuera de alcance).
  - Una nota: "una fecha ilegible con hash inválido ⇒ cuarentena" se aparta de §11.3. **Lo acepto:** es lo que dice el contrato (la cuarentena usa la fecha solicitada y la declarada es solo evidencia) y refuerza U-14.
- **U-28:** esta es la **corrección final** del paquete. Después de la re-auditoría doble, lo que quede en BAJO o MEDIO (o heurístico) se documenta como aceptado en R8. Solo un **CRÍTICO nuevo que mueva dinero** reabre otra ronda.

### 12.1 · Verificación propia y resolución

**C-11, último caso · Codex H-03 → ALTO por la letra del contrato, sin efecto de dinero adicional → E-14**

- **Código:** `fechaEstricta` (`SuicheHttp.java:150-155`) solo exige que el valor sea texto y luego llama a `LocalDate.parse(s)`.
- **Lo reproduje en el scratchpad con `java F.java`:** `"+02025-06-10"` se convierte en `2025-06-10`. En cambio, `"+2025-06-10"` y `"02025-06-10"` fallan, porque `ISO_LOCAL_DATE` admite años expandidos con signo.
- **El efecto de dinero que observó Codex** (el reverso) es el mismo que produce el archivo **canónico** equivalente con `[]` íntegro: "día sin operaciones", el residual C-07/U-13. No hay efecto **adicional**.
- Pero el contrato exige `yyyy-MM-dd`, así que sigue siendo "contrato roto". Mantengo **ALTO**, con el mismo criterio que en §11.2. El arreglo es trivial.

**C-16 · AC R5-01 (MEDIO) → MEDIO → E-15**

- **Código:** `registro()` (`SuicheHttp.java:≈225`) solo valida que `referenciaSuiche` tenga como máximo 40 caracteres, y lo mismo pasa con `referencia`.
- Con un archivo **íntegro**, una referencia con forma de PAN llega a `registro_liquidacion`, a la descripción y a `clave_origen` del caso de diferencia (`ServicioBackoffice.abrirCasoPorDiferencia`) y al evento `DiferenciaConciliacion` en el outbox.
- **Ninguno de esos destinos es un ledger append-only:** la auditoría `CONCILIACION_DIFERENCIA` solo guarda el tipo y la diferencia (`ServicioConciliacion.java:115-116`). Por eso no aplica el criterio de ALTO de C-13.
- Es R-02 sobre datos mutables: **MEDIO**, como propone AC.
- AC midió **0 falsos positivos en 219 000** referencias del simulador.

**C-17 · Codex H-08 (BAJO) → BAJO → E-16:** los contratos documentan `linea` como de 64 bits, pero el adaptador y la columna usan 32 (`SuicheHttp.java:≈149`, `V4:108`).

**R5-02 (AC, INFO "fuera de alcance") → lo reclasifico ALTO preexistente y lo derivo a Seguridad** (ver §12.4)

- **Código:**
  - `ProcesadorPago.java:185` escribe `nuevo.referenciaSuiche()` (que viene de la respuesta de autorización o de captura del suiche) en `historial_estado_pago` (append-only, R-10);
  - `:187` lo escribe en el `detalle` de `auditoria.evento` (append-only);
  - ninguno de los dos pasa por `DetectorPan`.
- Es R-02 sobre ledgers inmutables. Con el mismo criterio de C-12/C-13 (`-seg-cierre.md` §9.1) y C-13 aquí (§11.2), es **ALTO**, aunque sea preexistente y tenga la misma condición previa: un suiche que rompe su contrato.
- **No es de Conciliación:** es el flujo de pago F2.

**Bloqueantes de este paquete (unión de CRÍTICO y ALTO): C-11, último caso.** R5-02 es ALTO, pero se gestiona en Seguridad.

### 12.2 · Correcciones finales para el Carpintero-C

**Reglas comunes:**
- Sin migración nueva.
- **`SuicheHttp.java` es compartido** con Seguridad (E-16 de `-seg-cierre.md` §10). La mesa asigna un solo dueño a la vez, o el mismo Carpintero hace los dos cambios en una entrega.
- **`DetectorPan` no se edita:** se **usa** (lo cambia la ronda final de Seguridad, E-13). Si los dos cambios conviven, las pruebas de E-15 tienen que pasar con el detector nuevo.
- Cada corrección lleva su control negativo, con logs en `evidencias/concil/ronda6-*`.
- Entrega: «Ronda 6 (final)» en `-concil-cambios.md`.

**E-14 · C-11 (ALTO): fecha estrictamente `yyyy-MM-dd`.**
- **Código:** en `fechaEstricta`, exigir `^\d{4}-\d{2}-\d{2}$` **antes** de `LocalDate.parse`. `fechaTolerante` (cuarentena) no cambia: la fecha declarada es solo evidencia.
- **Pruebas de adaptador:** con el SHA-256 de `[]` coherente y totales 0, `"+02025-06-10"` y `"2025-6-10"` ⇒ 502. Controles: `"2025-06-10"` ⇒ válido; `"+02025-06-10"` con hash discrepante ⇒ cuarentena.
- **Prueba adaptador → servicio** (como la sonda de Codex): un pago `CAPTURADO` con `"+02025-06-10"` ⇒ 502, 0 archivos y **0 reversos**.
- **Control negativo:** quitar la regex ⇒ fallan.

**E-15 · C-16 (MEDIO): referencias del archivo con forma de PAN ⇒ 502.**
- **Código:** en `registro()` (rama de hash válido), si `DetectorPan.contienePan(referenciaSuiche)` o `contienePan(referencia)`, se lanza y el resultado es `502 SERVICIO_EXTERNO` (`FORMATO_INVALIDO`), sin persistir y sin el valor en el log.
- **Pruebas:**
  - de adaptador: `referenciaSuiche = "4111111111111111"` y `referencia = "4111 1111 1111 1111"` con hash recalculado ⇒ 502;
  - control: las referencias reales del simulador ⇒ válidas (se reutiliza la medición de 0/219 000 de AC o se repite sobre una muestra archivada);
  - de integración: el valor ausente de `registro_liquidacion`, `backoffice.caso_soporte` y `event_publication`.
- **Control negativo:** quitar la guarda ⇒ falla.

**E-16 · C-17 (BAJO): contrato.** En `contrato-api.md` §9 y `contrato-simuladores.md` §3:
- `linea`: entero de 32 bits, ≥ 1;
- `fechaLiquidacion`: texto `yyyy-MM-dd` exacto, sin signo ni año expandido;
- una referencia con forma de PAN ⇒ 502;
- una fecha ilegible con hash discrepante ⇒ cuarentena (la nota de AC).

### 12.3 · Criterios de la re-auditoría FINAL (los dos auditores)

1. Suite completa sobre PostgreSQL con 0 fallos y 0 errores, con OE4, `ArquitecturaTest`, cuarentena y archivo ajeno incluidos. Lo ejecuta AC; Codex lo cita si su sandbox sigue sin BD.
2. La sonda de Codex con `"+02025-06-10"` ⇒ 502, 0 filas, 0 resultados, 0 transiciones y **0 reversos**. El control canónico sigue igual.
3. La sonda de R5-01 de AC ⇒ 502, y el PAN no aparece en `registro_liquidacion`, el caso ni el outbox. Las referencias del simulador siguen sin falsos positivos.
4. Los controles negativos de E-14 y E-15 mueren, ejecutados por AC.
5. E2E con proxy: `pasar` 34/34, más `monto` y `malformado` en cuarentena (sin regresión) y los modos nuevos `fechasigno` y `refpan` ⇒ 502 sin reversos.
6. Los contratos (E-16) coinciden con lo observado.

**Cierre (U-28):** si se cumplen los criterios 1 a 6, el veredicto es **APROBADO CON OBSERVACIONES (doble)**. Lo que quede en BAJO o MEDIO o sea heurístico se documenta en R8 como aceptado (U-28), sin otra ronda. Solo un **CRÍTICO nuevo que mueva dinero** abre otra.

### 12.4 · R5-02: corrección propuesta para la ronda final de Seguridad, o riesgo en R8

- **¿Entra en el alcance de U-27?** La ronda final de Seguridad autoriza "el detector de PAN robusto en la **guarda**". Aplicar esa misma guarda en un punto de ingreso más del suiche entra en su espíritu. Lo dejo como **E-17 propuesto** en `-seg-cierre.md` §10.5, **sujeto a confirmación de la mesa**.
- **Diseño mínimo**, sin tocar la máquina de estados (R-14) ni el emparejamiento de la conciliación:
  - en `ProcesadorPago.java:185,187`, **solo en lo que se escribe en los ledgers** (`historial_estado_pago` y `auditoria.evento`), la referencia del suiche pasa por la función de evidencia de Conciliación (E-11, `TextoNoConfiable.paraEvidencia`). Si tiene forma de PAN, se guarda el marcador;
  - `pago_tdc.referencia_suiche` (mutable) conserva el valor para el emparejamiento. Es residual en R8.
- **Si la mesa no lo admite en U-27:** pasa a R8 como **ALTO preexistente**. **Necesita la aceptación escrita del usuario**, porque U-28 solo cubre BAJO, MEDIO y lo heurístico.

### 12.5 · Lo que pasa a R8 tras la ronda final

- El residual que dejen las re-auditorías, aceptado por U-28.
- R5-02, si no se corrige (ALTO, con aceptación expresa).
- Lo ya listado en §9.3, §10.5 y §11.5: C-02/U-19, C-12/U-24, R2-02/H-05, R4-03, C-07, C-08 y R2-03.
- **R10:** C-06 y H-08 (contratos y arquitectura), si E-16 no los cubre.

> **Nota (§13):** este veredicto queda reemplazado por la ronda 6 (final).

---

## 13 · Ronda 6 (final): cierre con doble auditoría · 2026-11-27

### 13.0 · Insumos

| Auditoría | Veredicto | Qué ejecutó | Qué no ejecutó |
|---|---|---|---|
| **Codex** («Ronda 6 (final)») | **APROBADO CON OBSERVACIONES**: H-03 (C-11) y R5-01 (C-16) cerrados; H-01, H-02, H-04 y H-10 siguen cerrados; ningún CRÍTICO nuevo; el residual heurístico del detector va a R8 | Sondas en memoria | PostgreSQL y E2E |
| **Auditor-Claude** («Ronda 6 (final)») | **APROBADO CON OBSERVACIONES**: cumple los 6 criterios de §12.3 | Suite 254; 5 mutantes muertos; E2E con proxy 34/34 más los modos nuevos (`fechasigno`, `refpan`); **0/219 000** 502 falsos sobre las referencias `S7B` | — |

**Cómo los peso:** lo que Codex no ejecutó lo cubre la ejecución de Auditor-Claude, igual que en las rondas anteriores. **No hay desacuerdo.**

### 13.1 · Estado final

| ID | Estado |
|---|---|
| C-09, C-10 (CRÍTICO, reversos indebidos) | **CERRADOS** (ronda 4, sin regresión en 5 y 6) |
| C-11 (ALTO, tipado estricto de la cabecera) | **CERRADO** (E-8, E-10 y E-14; el último caso fue el año con signo `+02025-06-10`) |
| C-13 (ALTO, texto externo con forma de PAN en la evidencia) | **CERRADO** (E-11) |
| C-14 (MEDIO, orden cuarentena → fecha) | **CERRADO** (E-12) |
| C-16 (MEDIO, referencias del archivo con forma de PAN) | **CERRADO** (E-15), con la **salvedad de §13.2** |
| C-01, C-03…C-05, C-12 (parte corregible), C-15, C-17 | **CERRADOS** |
| C-02 (U-19) y el resto de C-12 (U-24) | **ACEPTADOS por el usuario** → R8 |

### 13.2 · Seguimiento U-31: la `referencia` es la `Idempotency-Key` (Codex H-06 en Seguridad, ALTO; AC R6-01, BAJO)

- **Qué pasa:** E-15 aplica `DetectorPan` a la `referencia` del archivo, que es la **`Idempotency-Key` del pago**: un texto opaco de hasta 64 caracteres que **elige el cliente**. Una clave con forma de PAN, o uno de los UUID que el detector marca (AC midió 2 de cada 2 000 000), hace que **todo el archivo del día** dé 502, y así en cada reintento. Ese día no se concilia: los pagos quedan `CAPTURADO` y los reversos legítimos no se ordenan.
- **Responsabilidad:** el riesgo lo introdujo **E-15, que diseñé yo** en §12.2. Apliqué la guarda heurística a un campo cuyo formato no controla el suiche sino el cliente. Lo registro para que conste.
- **Decisión del usuario (U-31):** la `Idempotency-Key` debe ser un **UUID canónico** al crear el pago (si no, 400 con código estable), y en la conciliación la `referencia` se valida **como UUID**, sin heurística de PAN. Lo implementa el **Carpintero-D** en el paquete aparte `2026-11-26-s3-idem-`, con doble auditoría. Cierra R6-01 aquí y H-06 en Seguridad. La acción R4-05 (cédulas terminadas en 666) va con U-31.
- **Efecto sobre este veredicto:**
  - el APROBADO CON OBSERVACIONES (doble) de Conciliación queda **sujeto al cierre de `-idem-`**;
  - si ese paquete no cierra antes de la carga, este riesgo pasa a R8 como **ALTO abierto, con su plan**, y eso **necesita la aceptación expresa del usuario** (U-28 no cubre ALTO);
  - **la demo no se afecta:** la app genera un UUID por intento (`ServicioPagoTdc`), y la medición de falsos positivos sobre UUID es de 2/2 000 000.

### 13.3 · Lista completa de lo que pasa a R8 (U-19, U-24, U-28)

1. **C-02 / U-19 (MEDIO aceptado):** una fecha en cuarentena no se re-concilia en el MVP. Plan para S4 con doble control: solicitud y aprobación por operadores distintos, re-descarga con hash válido, índice único parcial y la fila de cuarentena preservada (§4.2).
2. **C-12 / U-24 (MEDIO aceptado):** la reanudación parcial de una conciliación interrumpida puede quedar en 409. **L-3:** un pago en `CON_DIFERENCIA` sin reverso completado no lo retoma ningún proceso. Plan para S4: resultados idempotentes con `ON CONFLICT` y un worker que retome los `CON_DIFERENCIA`.
3. **Residual heurístico del detector (U-27/U-28):**
   - la evidencia (E-11) y las referencias del archivo (E-15) dependen de `DetectorPan`, con los límites de `-seg-cierre.md` §11.3;
   - tasas medidas: `S7B` 0/219 000 y UUID 2/2 000 000 (hasta U-31).
4. **L-1 / R2-02 / Codex H-05 / R4-03 (trazabilidad):**
   - un cuerpo ilegible, un elemento de `registros` que no es objeto, un `registros` que no es arreglo, una fecha o totales ilegibles con hash discrepante, o el arreglo ausente (E-6) dan **502 sin caso ni auditoría**;
   - el worker corre una vez al día, sin reintento, y solo deja `log.error`;
   - una fila `recibido` con otro hash bloquea el día (502 permanente) y su remediación es la de C-02/U-24.
   - Plan para S4: auditar todo `SERVICIO_EXTERNO` de la conciliación, abrir un caso `CONCILIACION_FALLIDA` y reintentar en el worker.
5. **Cabecera y autenticidad (C-07 / Codex H-07 / AC R3-01, U-13):**
   - el SHA-256 solo cubre `registros` y no autentica al emisor;
   - la coherencia de conteo y suma ya se verifica (E-8) y la fecha se coteja con la pedida (E-7 y E-14), pero el **nombre** de la cabecera no está protegido.
   - Plan para S4: firma o MAC del archivo completo, cabecera incluida.
6. **C-08 / Codex H-09:** los archivos procesados antes de V12 con hash inválido se reportan `hashValido=true` (no hay datos reales).
7. **R2-03:** `TextoNoConfiable` no filtra los sustitutos UTF-16 solitarios (`\p{Cs}`), y con un nombre `null` la auditoría y el log usan `"null"`, mientras que la fila usa `(sin nombre)`.
8. **Del flujo de pago (U-30, en Seguridad):** los ledgers ya quedan protegidos por E-17. El residual R4-04 (`pago_tdc.referencia_suiche`, que es mutable, y las respuestas de `/pagos-tdc`) está listado en `-seg-cierre.md` §11.3.
9. **U-31 / R6-01:** solo si `-idem-` no cierra antes de la carga (ver §13.2).

**R10:** C-06 (`docs/arquitectura.md`: el evento `ArchivoLiquidacionRechazado`, la fila R-19 con la cuarentena, la estrictez de la cabecera y V12, y en §8 los límites de U-19 y U-24). Los contratos §9 y §3 ya están sincronizados (E-13 y E-16; AC criterio 6).

### 13.4 · Veredicto del ciclo

**APROBADO CON OBSERVACIONES (doble).**
- Las dos auditorías cierran todos los CRÍTICO, ALTO y MEDIO del paquete, salvo los aceptados por el usuario (U-19, U-24).
- Las observaciones son las de §13.3.
- **Seguimiento obligatorio:** U-31 (`-idem-`).
- **Condición común:** la verificación integrada **H-17**.

