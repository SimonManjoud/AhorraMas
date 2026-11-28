# 2026-11-26-s3-sql · Cierre del Líder (Fase D): SQL literal en cofre y puntos (U-10)

| Campo | Valor |
|---|---|
| Paquete | U-10: reescribir como SQL literal, sin `nosemgrep`, los hallazgos S-1…S-3 de `ahorra-sql-concatenado` (`PersistenciaCofreJdbc.java`, `PersistenciaPuntosJdbc.java`). Entrega: `2026-11-26-s3-sql-cambios.md`. **No hay `-sql-plan.md`**: el alcance lo fija U-10 |
| Auditorías consolidadas | Auditor-Claude: **RECHAZADO** formal, sin bloqueantes (CRÍTICO 0 · ALTO 0 · MEDIO 1 · BAJO 1 · INFO 4). Codex: sin informe (U-16) |
| Ronda | 1 y **2** (ver §6 «Ronda 2») |
| Veredicto de la ronda 1 (histórico) | OBSERVADO: faltaba una prueba (C-01) |
| Veredicto de la ronda 2 (histórico, antes de Codex) | `PENDIENTE_DE_AUDITORIA_EXTERNA` con APROBADO CON OBSERVACIONES interno. **Retirado:** la aceptación de C-02 como límite partía de una premisa falsa (ver §7) |
| Veredicto de la consolidación con Codex (histórico) | OBSERVADO: MEDIO de Codex H-01 → E-4 (§7) |
| **Veredicto vigente del ciclo (ronda 3, doble auditoría)** | **APROBADO CON OBSERVACIONES (doble).** Codex y Auditor-Claude aprueban E-4; solo quedan INFO y L-2 (BAJO preexistente, a decisión del usuario). Condicionado a la verificación integrada H-17. Ver §8 |
| Tope alcanzable | **`PENDIENTE_DE_AUDITORIA_EXTERNA`** (persistencia de ledgers: auditoría obligatoria; Codex fuera) |
| Autor | Líder (subagente Claude). No edité código. El único archivo que escribí es este |
| Fecha | 2026-11-27 |

## 1 · Contexto leído y verificación propia

- `CLAUDE.md`, `AGENTS.md`, `docs/arquitectura.md` (§3 `JdbcClient`, R-10, R-13, R-20, R-21), `2026-11-26-s3-decisiones.md` (U-10, U-16) y `2026-11-26-s3-contexto-mesa.md`. El paquete se leyó completo: `-sql-cambios.md` y `-sql-auditoria-claude.md`.
- **Código verificado por mí:**
  - `PersistenciaCofreJdbc.java:203-214`: dos literales completos con el mismo `SELECT`, `JOIN`, filtros `r.estatus = 'activa' AND m.estatus = 'activa'` y `ORDER BY r.id_regla`. El valor viaja como parámetro `:v`.
  - `ServicioReglas.java:114-116`: `ejecutarQuincenales` recorre `reglasActivasPorTipo("fijo_quincenal")` y llama a `aportarPorRegla` **sin volver a mirar el estatus** de la regla. La cláusula de `:213` es la única barrera.
  - `PersistenciaSqlLiteralIntegracionTest.java:47-48`: la única regla pausada es de tipo `redondeo`, y está en la meta `m1`. En `:62-63` se afirma `doesNotContain(…, pausada, …)` sobre la consulta por tipo `fijo_quincenal`, que ya la excluye por tipo. **Confirmo que H-01 es correcto:** quitar `r.estatus = 'activa'` de `:213` no cambia el resultado.
  - `V6__cofre_protector.sql:44`: `regla_vigente_uk (id_meta, tipo) WHERE estatus <> 'finalizada'`. Una segunda `fijo_quincenal` en `m1` chocaría aunque estuviera pausada. En `m2`, que solo tiene `pct_ingreso`, no choca.
- **Ejecución:** la suite completa da 154 / 0 / 0 / 1 omitida, igual en el Carpintero y en Auditor-Claude. Semgrep `ahorra-sql-concatenado` pasa de 3 a 0 con la regla vigente al auditar (sha `09cb6f0d…`). Las dos cifras coinciden y las acepto.

## 2 · Hallazgos consolidados

| ID | Origen | Severidad final | Archivo:línea | Regla | Estado |
|---|---|---|---|---|---|
| **C-01** | AC H-01 | MEDIO | Prueba `:47-48,61-63`, que protege `PersistenciaCofreJdbc.java:213` | R-13, R-10, AGENTS §2.G | Corregir → **E-1** |
| C-02 | AC H-02 | BAJO | Prueba `:57,65`, que protege `PersistenciaCofreJdbc.java:207,213` | AGENTS §2.G | Fix intentado o límite declarado → **E-2** |
| C-03 | AC H-03 | INFO | `.semgrep/ahorra.yml` (regla en movimiento) | Exactitud de la evidencia | Repetir el escaneo con la regla final → **E-3** |
| C-04 | AC H-04 (preexistente) | INFO | `PersistenciaPuntosJdbc.java:153,158` | CP-ISO-08 | Sin acción: concatenación de constantes resuelta al compilar (JLS §15.29). Declararlo en R8 para que el criterio "cero concatenación en tiempo de ejecución" quede explícito |
| C-05 | AC H-05 / H-06 | INFO | Prueba `:67`; `PersistenciaCofreJdbc.java:203-214` | — | Sin acción (límites ya declarados) |

**Bloqueantes: ninguno.** No hay desacuerdos: hay una sola auditoría y mi verificación coincide con ella.

## 3 · Correcciones para el Carpintero-A (Fase E): solo pruebas, **sin tocar código de producción**

Reglas comunes:
- Los dos adaptadores conservan su sha256 actual (`7b84f89f…867fba` y `4c30e401…c37a46`) y se verifica al terminar.
- No usar `backend/data/`.
- Entrega: sección **"Ronda 2 (Fase E)"** en `2026-11-26-s3-sql-cambios.md`, con evidencia en `evidencias/sql/` (`.log.txt`).

**E-1 · Regla `fijo_quincenal` pausada en la prueba (C-01, obligatoria)**
- En `lasReglasActivasSeFiltranPorUsuarioYPorTipoComoAntes`:
  1. Crear una regla `fijo_quincenal` en `m2`. No usar `m1`, porque choca con `regla_vigente_uk`.
  2. Pausarla con `PATCH /api/v1/reglas/{id}` `{"estatus":"pausada"}`.
  3. Agregarla a `doesNotContain` en la consulta por tipo (`:62-63`).
- La consulta por usuario (`containsExactly`, `:57`) debe seguir dando `quincenal, pct`.
- **Prueba de regresión exigida (control negativo):** aplicar el mutante E (quitar `r.estatus = 'activa' AND` de `:213`) ⇒ la prueba **falla** en la nueva aserción. Restaurar y comprobar el sha256.
- Repetir los mutantes A, B, C y D de la ronda 1, y G y H de Auditor-Claude: todos deben seguir muriendo.
- Suite completa verde.
- **Opcional recomendado:** una integración de `ejecutarQuincenales` en un día 15 (con el reloj demo). Comprueba que la regla pausada no deja ningún aporte con `clave_origen = 'regla:<id>:q:<fecha>'` y que la activa sí lo deja. Es la prueba del efecto en el ledger, no solo de la consulta.

**E-2 · `ORDER BY` (C-02, BAJO)**
- **Intento:** hacer que el orden físico difiera del de `id_regla` antes de consultar. Por ejemplo, pausar y reactivar con `PATCH` la regla de menor id: el `UPDATE` deja la versión viva en una posición física posterior. Luego aplicar el mutante F (sin `ORDER BY`).
- **Si F muere** de forma reproducible (3 corridas), se deja la prueba.
- **Si no muere, o el resultado es intermitente,** no se deja una prueba inestable: se **declara el límite** en `-cambios.md`. El orden no afecta montos ni idempotencia, porque cada regla aporta con su propia `clave_origen`.
- La aserción con `ORDER BY` real nunca es inestable: el riesgo está solo en la detección del mutante.

**E-3 · Evidencia de Semgrep con la regla final (C-03)**
- Cuando el Carpintero-B cierre E-4 de DevSecOps y la regla quede fija, repetir el control positivo (HEAD: 3 hallazgos) y el escaneo del árbol (0 hallazgos) con la versión final de `.semgrep/ahorra.yml`.
- Citar su sha256 y archivar las salidas.
- Si coincide con la corrida del corte SAST de la Ola 3, basta citar esa corrida.

## 4 · Re-auditoría (ronda 2) por Auditor-Claude

Condiciones para levantar OBSERVADO, sobre una copia aislada nueva:
1. sha256 de los dos adaptadores sin cambios respecto de la ronda 1 (cero cambios de producción).
2. Suite completa del núcleo verde, con `ArquitecturaTest` 6/6 y OE4 1/1.
3. El auditor ejecuta el mutante E y comprueba que **muere**. Repite A, B, C, D, G y H (todos mueren). Para F, revisa la prueba o la justificación de E-2.
4. Semgrep 3 → 0 con el sha final de la regla (E-3).
5. Veredicto esperado: **APROBADO CON OBSERVACIONES** de Auditor-Claude ⇒ estado del ciclo **`PENDIENTE_DE_AUDITORIA_EXTERNA`** (U-16).

## 5 · Veredicto

**OBSERVADO** (ronda 1).
- El cambio de producción cumple U-10: tres sentencias literales con la misma semántica, sin `nosemgrep`, Semgrep de 3 a 0 y R-10/R-21 intactos.
- Falta la prueba de C-01 (E-1). E-2 y E-3 son menores.
- Tope tras la ronda 2: **`PENDIENTE_DE_AUDITORIA_EXTERNA`**.

---

## 6 · Ronda 2 (Fase E) · Consolidación del Líder · 2026-11-27

**Insumo:** §8 «Ronda 2» de `2026-11-26-s3-sql-auditoria-claude.md`. Veredicto: **APROBADO CON OBSERVACIONES**.

**Evidencia que pondero:**
- sha256 de los dos adaptadores sin cambios: `7b84f89f…` y `4c30e401…`. Cero cambios de producción.
- Suite completa: 173 / 0 / 0 / 1 omitida (`ArquitecturaTest` 6/6, OE4 1/1, `PersistenciaSqlLiteralIntegracionTest` 3/3). Coincide con lo que entregó el Carpintero.
- Mutantes: 7 de 8 mueren (A, B, C, D, E, G y H). E muere por dos vías: la consulta (`:73`) y el efecto en el ledger (`:102`).
- Semgrep con la regla vigente (sha `09cb6f0d…`): 3 hallazgos en HEAD y 0 en el árbol.

**Código abierto otra vez por mí:**
- `ServicioReglas.java:110-121` (`ejecutarQuincenales`) frente a `:97-99` (`ejecutarPorMovimiento`). Confirma H-07: solo `ejecutarPorMovimiento` compara la fecha de vigencia de la regla.

### 6.1 · Estado de las correcciones y de los hallazgos

| ID (cierre) | Hallazgo AC | Corrección | Estado en la ronda 2 |
|---|---|---|---|
| C-01 | H-01 MEDIO | E-1 | **CERRADO.** Regla `fijo_quincenal` pausada en `m2`, más el método nuevo `unaReglaQuincenalPausadaNoEscribeEnElLedgerDelCofre`, que cubre la prueba opcional del efecto en el ledger |
| C-02 | H-02 BAJO | E-2 | **ACEPTADO como límite declarado.** El `ORDER BY` está en el código, el mutante F no se puede matar de forma estable y el orden no afecta montos ni idempotencia (`clave_origen` por regla). El límite está comentado en la prueba (`:62-63`) |
| C-03 | H-03 INFO | E-3 | **CERRADO** con la regla vigente (3 → 0). Si la regla cambia antes de la Ola 3, se repite el escaneo (lo cubre el corte SAST de DevSecOps) |
| C-04 / C-05 | H-04…H-06 INFO | — | Sin cambios. C-04 va a R8 |
| — | **H-07** INFO (nuevo, preexistente, fuera de U-10) | — | **Riesgo conocido para S4.** Ver §6.2 |
| — | **H-08** INFO (nuevo) | — | Sin acción. Nota de aislamiento de pruebas: `cerrarDia(2025-01-15)` actúa sobre todas las quincenales del contexto compartido, y el aporte se fecha con `reloj.ahora()` aunque su clave diga `:q:2025-01-15`. Si otra prueba llega a contar aportes quincenales, hay que aislar ese caso |

### 6.2 · H-07: quincenal sin control de vigencia (preexistente) → se documenta, sin código ahora

- **Verificado en código:** `ejecutarQuincenales` aporta por la `fecha` que cierra sin compararla con `fechaInicioVigencia`. Como el worker cierra "ayer", una regla aprobada el día 16 a las 00:xx aportaría por el día 15, que es anterior a su aprobación.
- **Severidad: INFO.** Se mantiene la del auditor:
  - el aporte es al ahorro propio del usuario, aprobado con PIN, y no sale dinero (el cofre es lógico);
  - es idempotente por `clave_origen`;
  - no lo introdujo este paquete.
- Roza la letra de R-13 ("la regla no actúa antes de su aprobación"), así que se declara como riesgo conocido.
- **Plan para S4:** aplicar en quincenales el mismo filtro que en `ejecutarPorMovimiento`. Al hacerlo, la aserción positiva de la prueba nueva (`:101`) tendrá que usar un día 15 posterior a la aprobación (aviso del auditor).

### 6.3 · Lo que pasa a R8 y R10 (lo recoge el Carpintero de documentos)

**R8 (STRIDE / OWASP, Carpintero-B):**
1. **U-10 cumplido como control de inyección SQL** (A03/2021 ↔ A05/2025): tres sentencias reescritas como literales, sin `nosemgrep`, y Semgrep de 3 a 0 con la regla sha `09cb6f0d…`. Evidencia en `evidencias/sql/auditor-claude-ronda2-semgrep-*.txt`.
2. **C-04:** `SQL_RECOMPENSA + " WHERE …"` (`PersistenciaPuntosJdbc.java:153,158`) es una concatenación **de constantes** resuelta al compilar. El criterio es "cero concatenación en tiempo de ejecución".
3. **H-07:** riesgo conocido de R-13 (quincenal sin control de vigencia), con el plan de §6.2.
4. **C-02:** limitación de prueba declarada (el orden del `ORDER BY` no se discrimina). No tiene impacto en dinero.

**R10:** sin cambios de documentos por este paquete, salvo los conteos de pruebas del `README.md`. Se fijan con la cifra final de H-17.

### 6.4 · Veredicto del ciclo (ronda 2)

**`PENDIENTE_DE_AUDITORIA_EXTERNA`** (U-16).
- La auditoría interna da **APROBADO CON OBSERVACIONES** y no hay CRÍTICO, ALTO ni MEDIO abiertos.
- Pendientes listados: C-02 (BAJO, aceptado como límite) y C-03/C-04/C-05/H-07/H-08 (INFO).
- Si la verificación integrada final (H-17) falla en algo de este paquete, vuelve a OBSERVADO.

> **Nota (§7):** este veredicto de la ronda 2 queda **reemplazado** por la consolidación con Codex.

---

## 7 · Consolidación con Codex (U-22) · 2026-11-27

**Insumo:** `2026-11-26-s3-sql-auditoria-codex.md`. Veredicto: **RECHAZADO** (0 CRÍTICO · 0 ALTO · 1 MEDIO · 0 BAJO · 1 INFO).

**Lo que Codex pudo ejecutar:**
- Compiló (`test-compile` BUILD SUCCESS).
- **NO EJECUTÓ** la integración: el PostgreSQL embebido de su sandbox no arrancó (`pg_ctl` error 87).
- **NO EJECUTÓ** Semgrep: no tenía acceso a Docker.
- Revisó estáticamente el diff y los logs archivados, y confirmó que la regla extraída y la vigente son idénticas.

Sus hallazgos se apoyan en lectura de código y cálculo, no en ejecución. Por eso **verifiqué yo el cálculo en el código** antes de resolver.

### 7.1 · Desacuerdo: ¿quitar `ORDER BY r.id_regla` es neutral? (AC/Líder: BAJO aceptado como límite; Codex: MEDIO) → **MEDIO, Codex tiene razón**

- **Postura de Auditor-Claude y mía en la ronda 2 (§6.1, C-02):** el orden "solo cambia el orden de inserción en el ledger", porque cada regla aporta con su propia `clave_origen`.
- **Postura de Codex:** el orden decide qué aporte recibe el bono de 10 puntos del primer aporte del día. Con racha ×1,25, el total cambia (15 frente a 16 puntos).
- **Verificación en código (mía):**
  1. `ServicioReglas.ejecutarQuincenales` (`:114-116`) y `ejecutarPorMovimiento` (`:96-105`) recorren la lista **en el orden en que la devuelve la consulta**. Cada `aportarPorRegla` es una transacción propia (`ServicioMovimientosCofre.java:79-88`).
  2. `registrar` calcula `primerDelDia` preguntando si el usuario ya tuvo un aporte ese día (`:97-98`). Así que el primer aporte de la lista recibe el bono.
  3. `PuntosPorAporte.calcular` (`PuntosPorAporte.java:20-23`): `base = (primero ? 10 : 0) + usdCts / 100` y `total = base × mult / 100`. Es **división entera, truncada**, aplicada **por aporte**.
  4. `OyentesPuntos.alAportar` (`:31-37`) acredita `base` y `bonoRacha` en el ledger de puntos (append-only, R-10/R-21). Lo acreditado **no se corrige** sin un asiento de reverso.
  5. El tramo ×1,25 existe en la semilla (`V9__datos_semilla.sql:33-37`, `dias_minimos 7`).
- **Cálculo** (reproduce el de Codex): dos quincenales del mismo usuario, de $1,00 y $2,00, con multiplicador 125.

  | Orden de proceso | Primer aporte (con bono) | Segundo aporte | Total |
  |---|---|---|---|
  | $1,00 primero | base 11 → ⌊13,75⌋ = 13 | base 2 → ⌊2,5⌋ = 2 | **15** |
  | $2,00 primero | base 12 → 15 | base 1 → ⌊1,25⌋ = 1 | **16** |

  Sin `ORDER BY`, el total depende del orden físico de las filas y del plan de PostgreSQL: el resultado **no es determinista**.
- **Resolución: MEDIO (prevalece la severidad mayor, CLAUDE.md §6).**
  - Se ven afectados **puntos acreditados en un ledger inmutable**, que tienen valor de canje (R-22).
  - Los dólares del cofre no cambian, pero la acreditación pierde determinismo y reproducibilidad.
  - La premisa con la que acepté el límite en §6.1 ("no afecta montos ni idempotencia") era **falsa para los puntos**: solo miré la `clave_origen` de los aportes en USD y pasé por alto el bono del primer aporte del día. **Retiro esa aceptación.**
- **El código de producción está bien:** conserva `ORDER BY r.id_regla` en las dos consultas (`PersistenciaCofreJdbc.java:207,213`, igual que en HEAD). El defecto es de **cobertura**: ninguna prueba impide perder la cláusula. El mutante F sobrevivió en las dos rondas.

### 7.2 · Hallazgos consolidados (las dos auditorías)

| ID | Origen | Severidad final | Estado |
|---|---|---|---|
| C-01 | AC H-01 | MEDIO | **CERRADO** (ronda 2). Codex confirma que el mutante E muere en `:73` y `:102` |
| **C-02** | AC H-02 (BAJO) + **Codex H-01 (MEDIO)** | **MEDIO** | **Abierto → E-4** (§7.1) |
| C-03 | AC H-03 | INFO | Cerrado (3 → 0 con la regla vigente). Codex confirma que las dos versiones de la regla son idénticas |
| C-04 | AC H-04 + Codex H-02 (INFO) | INFO | Las dos auditorías coinciden: es una concatenación de constantes, preexistente. A R8 |
| C-05 | AC H-05 / H-06 | INFO | Sin acción |
| H-07 / H-08 (AC, ronda 2) | AC | INFO | A R8 / nota de pruebas (§6.2) |
| **L-2** (Líder, nuevo, preexistente, fuera de U-10) | Verificación propia | BAJO | `PuntosPorAporte.java:22` **trunca** (`base × mult / 100`) en lugar de redondear HALF_UP (CLAUDE.md §4.2 y R-01 sobre multiplicadores ×100). Además, el truncado por aporte es lo que hace que el orden importe. **No se cambia ahora:** alteraría los puntos de la demo y tocaría el engranaje 2 del Cofre (§5, "no regresionar"). Se declara en R8 y queda **para decisión del usuario** (S4 o ciclo propio con doble auditoría). Las pruebas de E-4 usan el cálculo **vigente** |

**Bloqueantes (CRÍTICO o ALTO): ninguno.** Queda **un MEDIO** (C-02) sin justificación aceptada, así que el ciclo vuelve a **OBSERVADO**.

### 7.3 · Corrección E-4 para el Carpintero-A (solo pruebas, sin tocar producción)

Los dos adaptadores conservan su sha256 (`7b84f89f…`, `4c30e401…`). No se toca `PuntosPorAporte`, `ServicioReglas` ni `ServicioMovimientosCofre`. Entrega: sección «Ronda 3 (E-4)» en `2026-11-26-s3-sql-cambios.md`, con logs en `evidencias/sql/`.

**(a) Orden discriminante para las dos consultas**, en `PersistenciaSqlLiteralIntegracionTest`:
- Preparar por SQL directo, solo en la prueba, metas y reglas de un usuario propio con `id_regla` **explícitos e insertados en orden inverso** al de su id (por ejemplo, primero 9 000 002 y luego 9 000 001). Las metas, igual. Así el orden físico (de inserción) difiere del orden por id.
- Afirmar `containsExactly` en orden de id en `reglasActivasDeUsuario`, y lo mismo (o `isSorted` más el contenido) en `reglasActivasPorTipo`.
- Si el plan de PostgreSQL lo enmascara, adjuntar el `EXPLAIN` y apoyarse en (b).

**(b) Guarda independiente del plan:** una prueba que lea las dos sentencias por reflexión (son constantes privadas, así que **no cambia producción**) y afirme que cada una termina en `ORDER BY r.id_regla`, con espacios normalizados.

**(c) Efecto de negocio:**
- **Preparación:** el mismo usuario con dos reglas `fijo_quincenal` en metas distintas: $2,00 en la de **menor** `id_regla` y $1,00 en la de mayor. Racha del usuario en el tramo ×1,25, fijada por SQL directo sobre **su** fila de racha (no es ledger) o por el flujo demo, **sin modificar `cofre.multiplicador_racha` compartida**. Ningún aporte previo del usuario ese día.
- **Acción:** `cerrarDia` en un día 15.
- **Afirmar:**
  - el usuario recibe **16 puntos** en total por esos dos aportes (base 12 + bono 3, y base 1 + bono 0);
  - el desglose `meta` / `racha` en el ledger de puntos.
- **Aislamiento:** usar una fecha propia que no comparta claves con otros casos (H-08).

**Prueba de regresión exigida (controles negativos):**
- **F1:** quitar `ORDER BY` solo de la consulta por usuario ⇒ fallan (a) y (b).
- **F2:** quitarlo solo de la consulta por tipo ⇒ fallan (a), (b) y, si el plan lo permite, (c) con 15 puntos.
- Base verde 3/3 y suite completa verde.
- Restaurar y verificar el sha256 de los dos adaptadores.

### 7.4 · Re-auditoría y veredicto

- **Re-auditoría (CLAUDE.md §6, Fase E):** el diff de E-4 lo re-auditan **los dos auditores en paralelo**. Es corto y solo de pruebas, así que Codex puede limitarse a ese diff (criterio de tokens de U-22).
- **Condiciones para cerrar:**
  - Auditor-Claude ejecuta F1 y F2 y comprueba que mueren, con suite completa verde y sha256 sin cambios.
  - Codex verifica el diff de pruebas y que los controles negativos discriminan. Si su sandbox sigue sin PostgreSQL, se apoya en los logs de Auditor-Claude y lo declara.
- **Veredicto alcanzable:**
  - Con las dos auditorías de acuerdo: **APROBADO CON OBSERVACIONES (doble)**. Quedan C-03/C-04/C-05, H-07, H-08 (INFO) y L-2 (BAJO, preexistente, a decisión del usuario).
  - Si Codex no re-audita E-4, el cierre de C-02 queda en **`PENDIENTE_DE_AUDITORIA_EXTERNA`**.
- **Veredicto vigente: OBSERVADO.**

### 7.5 · Lo que se añade a R8 (Carpintero-B)

- **C-02:** el orden de proceso de las reglas determina qué aporte recibe el bono diario. El núcleo lo fija con `ORDER BY r.id_regla` (determinista), y E-4 lo protege con prueba.
- **L-2:** el multiplicador de racha trunca en lugar de redondear HALF_UP, por aporte (preexistente). Queda como riesgo conocido, a decisión del usuario.
- Sigue vigente lo de §6.3 (U-10 como control de inyección SQL, C-04, H-07).

---

## 8 · Ronda 3 (E-4): cierre con doble auditoría · 2026-11-27

### 8.1 · Insumos y forma de pesarlos

| Auditoría | Veredicto | Qué ejecutó | Qué no ejecutó |
|---|---|---|---|
| **Codex** («Ronda 3» de `-sql-auditoria-codex.md`) | **APROBADO CON OBSERVACIONES** (0 · 0 · 0 · 0 · 1 INFO); H-01 cerrado | Sha256 de los adaptadores (idénticos a las rondas anteriores); compilación en memoria de las 191 fuentes; la guarda (b) invocada directamente: la base pasa y F1/F2 fallan en su constante; revisión de los logs del Carpintero | PostgreSQL, Maven y la suite (`pg_ctl` error 87) |
| **Auditor-Claude** (§9 de `-sql-auditoria-claude.md`) | **APROBADO CON OBSERVACIONES** (solo INFO) | Suite **203/0/0/1** (`ArquitecturaTest` 6/6, OE4 1/1, `PersistenciaSqlLiteralIntegracionTest` 6/6); mutantes **F, F1, F2 y el gemelo F2D**: todos mueren; (c) da **16 → 15** con F, F2 y F2D | — |

**Cómo los peso** (mismo criterio que en el paquete IA, `-ia-cierre.md` §9):
- Lo que Codex no ejecutó (la integración con PostgreSQL) lo cubre la **ejecución independiente de Auditor-Claude**, en una copia aislada y con mutantes propios (F2D).
- Codex sí verificó de forma independiente lo que no depende de la BD: la guarda (b) y la identidad de los adaptadores.
- Las dos auditorías coinciden en el resultado y en el porqué. **No hay desacuerdo.**
- Auditor-Claude retiró por escrito su aceptación de la ronda 2 (§9.1 de su informe), igual que yo en §7.1.

### 8.2 · Estado final de los hallazgos

| ID | Estado |
|---|---|
| C-01 (regla pausada) | **CERRADO** (ronda 2) |
| C-02 (`ORDER BY` con efecto en puntos; Codex H-01) | **CERRADO** (ronda 3). Lo prueban (a), (b) y (c) y los mutantes F, F1, F2 y F2D. Lo confirman las dos auditorías |
| C-03 (Semgrep 3 → 0) | Cerrado. La regla no cambió (`09cb6f0d…`) |
| C-04 = Codex H-02 (concatenación de constantes) | INFO → R8 |
| C-05, H-07 y H-08 (ronda 2) | INFO → R8 / nota de pruebas |
| **H-09** (AC, nuevo) | INFO. La prueba (c) usa `LocalDate.now(America/Caracas)` en lugar del puerto `Reloj`: es inestable solo si cruza la medianoche de Caracas. Mejora opcional, sin reabrir el paquete |
| **H-10** (AC, nuevo) | INFO → R8. La consulta **por usuario** (`ejecutarPorMovimiento`) tiene la misma sensibilidad al orden. La cubren (a) y (b); no hace falta otra prueba |
| L-2 (Líder) | BAJO, preexistente, **a decisión del usuario**: el multiplicador trunca en lugar de redondear HALF_UP. Si se cambia, la prueba (c) se ajusta |

### 8.3 · Lo que pasa a R8 (Carpintero de documentos)

1. **U-10 cumplido** como control de inyección SQL (A03/2021 ↔ A05/2025): tres sentencias literales, sin `nosemgrep`, y Semgrep 3 → 0 con la regla `09cb6f0d…`. Lo confirman las dos auditorías.
2. **C-04:** `SQL_RECOMPENSA + " WHERE …"` es una concatenación de constantes resuelta al compilar; no hay concatenación en tiempo de ejecución.
3. **Determinismo de los puntos (C-02 + H-10):**
   - el orden de proceso de las reglas decide qué aporte recibe el bono diario, en **los dos caminos** (quincenal y por movimiento);
   - el núcleo lo fija con `ORDER BY r.id_regla`, y lo protegen las pruebas (a), (b) y (c), con 16 puntos en el caso de referencia.
4. **L-2:** el truncado del multiplicador de racha por aporte es un riesgo conocido, a decisión del usuario.
5. **H-07 (ronda 2):** el aporte quincenal no compara la fecha de vigencia de la regla con el día que cierra. Es un riesgo conocido de R-13, con plan para S4.

### 8.4 · Veredicto del ciclo

**APROBADO CON OBSERVACIONES (doble).**
- Las dos auditorías están cerradas, sin CRÍTICO, ALTO ni MEDIO abiertos.
- Observaciones: C-04, C-05, H-07, H-08, H-09 y H-10 (INFO) y L-2 (BAJO preexistente, a decisión del usuario).
- **Condición:** la verificación integrada final **H-17** sobre el árbol completo. Si falla en algo de este paquete, vuelve a OBSERVADO.
