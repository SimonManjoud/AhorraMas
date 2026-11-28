# 2026-11-26-s3-sql · Auditoría interna (Auditor-Claude) — SQL literal en cofre y puntos (U-10)

| Campo | Valor |
|---|---|
| Tema | U-10: reescribir como SQL literal, sin `nosemgrep`, los hallazgos S-1…S-3 de `ahorra-sql-concatenado` |
| Fecha | 2026-11-27 |
| Auditor | Auditor-Claude (subagente), independiente del Carpintero |
| Paquete auditado | `2026-11-26-s3-sql-cambios.md` (Carpintero-A). No existe `-sql-plan.md`: el alcance lo fija U-10 |
| **Veredicto vigente (ronda 3)** | **APROBADO CON OBSERVACIONES**: 0 CRÍTICO, 0 ALTO, 0 MEDIO abiertos. H-02 se reclasificó a MEDIO, igual que C-02 del cierre §7.1 (el Líder lo resolvió a favor de Codex), y ya está **cerrado con verificación**. Quedan solo INFO (H-03…H-10). Ver §9 |
| Veredicto ronda 2 (histórico) | APROBADO CON OBSERVACIONES. H-02 BAJO se había aceptado como límite; **retiro esa aceptación en la ronda 3**, porque su premisa ("el orden no afecta los montos") era falsa para los puntos |
| Veredicto ronda 1 (histórico) | RECHAZADO (formal, sin bloqueantes): 0 CRÍTICO, 0 ALTO, 1 MEDIO (prueba que falta, el código de producción no tiene defectos), 1 BAJO, 4 INFO |
| Tope del paquete | **`PENDIENTE_DE_AUDITORIA_EXTERNA`** (U-16: Codex fuera; auditoría obligatoria porque toca la persistencia de ledgers) |
| Independencia | No existe ni se leyó ningún `-sql-auditoria-codex.md` |
| Código editado por el auditor | Ninguno. Las mutaciones se hicieron solo en mi copia aislada y se revirtieron (sha256 verificado) |

---

## 1 · Alcance revisado

- `backend/src/main/java/ve/impulsatech/ahorramas/cofre/adaptador/salida/persistencia/PersistenciaCofreJdbc.java`:
  `git diff HEAD` (1 hunk, `:199-231`). sha256 `7b84f89f…867fba`, igual al que cita el Carpintero y al de mi copia.
- `backend/src/main/java/ve/impulsatech/ahorramas/puntos/adaptador/salida/persistencia/PersistenciaPuntosJdbc.java`:
  `git diff HEAD` (1 hunk, `:26-65`). sha256 `4c30e401…c37a46`, igual al citado.
- `backend/src/test/java/ve/impulsatech/ahorramas/PersistenciaSqlLiteralIntegracionTest.java` (nuevo, sin seguimiento
  en git; sha256 `d5d6aa77…`, igual en el repo y en la copia).
- Vecinos que revisé: puertos `RepositorioCofre.java:57-59` y `RepositorioPuntos.java:13-17`, llamadores
  `ServicioReglas.java:88-121` y `ServicioPuntos.java:45-134`, `V6__cofre_protector.sql` (`regla_ahorro` `:24-44`,
  `meta_ahorro.estatus` `:17`), `V7__puntos.sql` (arco R-20 `:33-50`, R-10 `:69-74`, R-21 `:76-96`).
- `git diff --stat HEAD -- backend/src/main/resources/db/migration/`: no se modificó ninguna migración aplicada
  (V11 y V12 son nuevas y pertenecen a otros paquetes). Los diffs de `cofre` y `puntos` se limitan a esos dos archivos.
- Fuera de alcance: el resto de los cambios del árbol (paquetes IA, seg, concil, devsecops).

## 2 · Contexto leído

`CLAUDE.md` y `AGENTS.md` completos; `README.md`; `PRODUCT.md`; `DESIGN.md` (cabecera y tokens; el cambio no toca la UI);
`docs/arquitectura.md` completo (§3 decisión `JdbcClient`, §5 R-10, R-13, R-20, R-21); `docs/contrato-api.md` (índice,
§3.4 Reglas, §5 Puntos: el cambio no toca el contrato); `docs/contrato-simuladores.md` (índice: no aplica);
`docs/auditorías/2026-11-26-s3-contexto-mesa.md`; `2026-11-26-s3-decisiones.md` (U-10, U-16);
`2026-11-26-s3-devsecops-cambios.md` §5.1-5.2 (S-1…S-3); `2026-11-26-s3-sql-cambios.md`; las evidencias de
`2026-11-26-s3-evidencias/sql/` (`mutaciones.diff.txt`, logs de base/AB/CD/suite y salidas de Semgrep, con sus sha256
comprobados contra los que cita la entrega); `scripts/devsecops_local.sh:27,94-101`; `.semgrep/ahorra.yml` actual.
No consulté `Documentos/` ni el E-R de Lucid: el cambio no altera el modelo.

## 3 · Evidencia ejecutada (real, en mi copia aislada `scratchpad/snap-sql-auditor-claude/`)

Entorno: Windows 11, Java 21.0.8, `mvnw.cmd`, Docker 29.9.2. No usé los puertos 8080/8090 ni `backend/data/`. Al terminar
no quedaron procesos `java`/`postgres` (`tasklist`: sin coincidencias).

| # | Comando | Resultado real | Evidencia archivada (`evidencias/sql/`) |
|---|---|---|---|
| E1 | `cd backend && mvnw.cmd -B test` | **BUILD SUCCESS, `Tests run: 154, Failures: 0, Errors: 0, Skipped: 1`** (1:18 min, fin 2026-11-27T10:13:30-04:00). `ArquitecturaTest` 6/6, `Oe4ConciliacionIntegracionTest` 1/1, `PersistenciaSqlLiteralIntegracionTest` 2/2. Omitido: `EvaluacionLlmVivoTest` (por diseño). Coincide con la cifra del Carpintero | `auditor-claude-suite-completa.log.txt` (sha256 `2c7ff2cd…`) |
| E2 | Mutantes **C** (sin `m.estatus` en la consulta por tipo) + **B** (sin `ON CONFLICT` en la cuenta de comercio), `-Dtest=PersistenciaSqlLiteralIntegracionTest` | **2/2 fallan**: `:63` y `:91` `DuplicateKey … cuenta_puntos_comercio_uk`. **Reproduce** lo reportado por el Carpintero | `auditor-claude-mutacion-M1-CB.log.txt` |
| E3 | Mutantes propios **E** (sin `r.estatus = 'activa'` en la consulta por tipo, `:213`) + **G** (la lectura de la cuenta de usuario busca por `id_comercio`, `:39`) | **E SOBREVIVE** (la prueba de reglas pasa). G detectado (`:75` timeout: falla el oyente de `UsuarioRegistrado`) | `auditor-claude-mutacion-M2-EG.log.txt` |
| E4 | Mutantes propios **F** (sin `ORDER BY r.id_regla` en ambas consultas) + **H** (`CUENTA_COMERCIO` con tipo `fondeo_banco`) | **F SOBREVIVE**. H detectado (`:90` viola `cuenta_puntos_arco_ck`) | `auditor-claude-mutacion-M3-FH.log.txt` |
| E5 | Restauración | sha256 de ambos adaptadores igual al original (`7b84f89f…`, `4c30e401…`) | — |
| E6 | Semgrep (imagen fija `semgrep/semgrep:1.184.0@sha256:cc1b6826…22695ed`, la de `devsecops_local.sh:27`), **solo** `ahorra-sql-concatenado` extraída de la versión **actual** de `.semgrep/ahorra.yml` (sha256 `09cb6f0d…`), banderas de `semgrep-corte` (`--error --severity ERROR --no-git-ignore`), sobre los dos adaptadores **de HEAD** | **3 hallazgos** (`PersistenciaCofreJdbc.java:213`, `PersistenciaPuntosJdbc.java:45`, `:47`), exit 1 | `auditor-claude-semgrep-antes-HEAD.txt` |
| E7 | Ídem sobre `backend/src/main` + `mocks/simuladores/src/main` del árbol | **0 hallazgos en 175 archivos**, exit 0 | `auditor-claude-semgrep-despues.txt` |
| E8 | Corte completo con `.semgrep/ahorra.yml` actual (todas las reglas ERROR) sobre los dos adaptadores | 0 hallazgos, exit 0 | `auditor-claude-semgrep-corte-4-reglas-dos-archivos.txt` |
| — | `semgrep --test` de las reglas, corte SAST completo del repo, simuladores, Flutter, E2E | **NO EJECUTADO**: fuera del alcance de U-10 (ni contrato, ni simuladores, ni app ni API cambian). El corte completo es del paquete DevSecOps (Ola 3) | — |

Resultado: Semgrep `ahorra-sql-concatenado` pasa de **3 en HEAD a 0 en el árbol**, verificado ejecutando.

## 4 · Tabla de hallazgos

| ID | Severidad | Archivo:línea | Regla | Resumen |
|---|---|---|---|---|
| H-01 | **MEDIO** | `PersistenciaSqlLiteralIntegracionTest.java:47-48,61-63` (protege `PersistenciaCofreJdbc.java:213`) | R-13 / AGENTS §2.G | La prueba no detecta que se quite `r.estatus = 'activa'` de la consulta por tipo: con ese mutante, una regla quincenal **pausada** volvería a aportar |
| H-02 | BAJO | `PersistenciaSqlLiteralIntegracionTest.java:57,65` (protege `PersistenciaCofreJdbc.java:207,213`) | AGENTS §2.G | El orden `ORDER BY r.id_regla` no se discrimina: si se quita, la prueba sigue verde |
| H-03 | INFO | `.semgrep/ahorra.yml:70-114` | — | La regla volvió a cambiar después de la entrega (sha256 `09cb6f0d…`, no el `3f664892…` citado). Volví a correrla: mismo 3 → 0 |
| H-04 | INFO | `PersistenciaPuntosJdbc.java:153,158` (preexistente, fuera de alcance) | CP-ISO-08 | `SQL_RECOMPENSA + " WHERE …"` es una expresión constante (JLS §15.29): javac la junta en un solo literal. No es entrada variable. Sin acción |
| H-05 | INFO | `PersistenciaSqlLiteralIntegracionTest.java:67` | — | La aserción de inyección no distingue HEAD de lo actual (el valor ya iba como parámetro). Lo declaró el Carpintero. Sirve de guarda de regresión |
| H-06 | INFO | `PersistenciaCofreJdbc.java:203-214` | — | Hay `SELECT`/`JOIN` duplicados en dos constantes (costo aceptado de U-10, declarado). Si alguna pierde una columna, falla `mapReglaActiva`, compartido, y las dos consultas se ejercitan en la prueba |

## 5 · Detalle por hallazgo

### H-01 · MEDIO · Mutante sobreviviente en el filtro de estatus de la regla de la consulta por tipo

- **Evidencia (verificado ejecutando, E3):** quité `r.estatus = 'activa' AND` de `SQL_REGLAS_ACTIVAS_POR_TIPO`
  (`PersistenciaCofreJdbc.java:213`) y `lasReglasActivasSeFiltranPorUsuarioYPorTipoComoAntes` **pasó**. El motivo es
  que la única regla pausada de la prueba (`:47-48`) es de tipo `redondeo`, así que el filtro `r.tipo = 'fijo_quincenal'`
  ya la excluye. `doesNotContain(…, pausada, …)` (`:63`) se cumple sin importar el estatus.
- **Impacto (verificado en código):** `ServicioReglas.ejecutarQuincenales` (`ServicioReglas.java:114-116`) recorre
  `reglasActivasPorTipo("fijo_quincenal")` y llama a `aportarPorRegla` **sin volver a mirar el estatus**. Esa cláusula
  SQL es la única barrera para que una regla pausada no escriba aportes en el ledger append-only del cofre (R-10: un
  aporte indebido no se borra, se corrige con reverso) y para que no actúe una regla que el usuario detuvo (R-13). El
  código actual está **bien** y coincide con HEAD. Lo que falta es la prueba que impida perder la cláusula, y U-10
  existe justamente para reescribir ese texto. El otro filtro de estatus de regla (consulta por usuario, `:207`) sí está
  cubierto por `containsExactly` (`:57`).
- **Reproducción:** aplicar a mano el mutante E sobre `:213` y correr
  `mvnw.cmd -B test -Dtest=PersistenciaSqlLiteralIntegracionTest`: queda verde. Log en `auditor-claude-mutacion-M2-EG.log.txt`.
- **Recomendación / plan de cierre (solo prueba, sin código de producción):** crear una regla `fijo_quincenal` en la
  meta `m2` del usuario `u`, que hoy solo tiene `pct_ingreso`, con lo que no choca con `regla_vigente_uk` (V6 `:44`).
  Pausarla con `PATCH /reglas/{id}` y agregarla a `doesNotContain` en `:63`. Después, repetir el mutante E y comprobar
  que **falla**. Archivar el log como en §4.2 de la entrega.
- **Test sugerido:** `assertThat(porTipo).extracting(r -> r.regla().idRegla()).doesNotContain(quincenalPausada)`.
  Opcional: una integración de `ejecutarQuincenales` en un día 15 que verifique que la regla pausada no deja ningún
  aporte con `clave_origen = 'regla:<id>:q:<fecha>'`.

### H-02 · BAJO · `ORDER BY` sin discriminar

- **Evidencia (E4):** al quitar `ORDER BY r.id_regla` de las dos constantes, la prueba sigue verde. Con tablas
  pequeñas recién insertadas, PostgreSQL devuelve las filas en orden físico, que coincide con el de `id_regla`.
- **Impacto:** bajo. En `ServicioReglas` cada regla aporta con su propia `clave_origen`, así que el orden no cambia
  la idempotencia ni los montos, solo el orden de inserción en el ledger. HEAD ya tenía el `ORDER BY` y se conservó.
- **Recomendación:** opcional. Si se quiere fijarlo, insertar las reglas en un orden de `id_regla` distinto del orden
  físico (difícil de forzar con `BIGSERIAL`) o aceptarlo como límite declarado. No bloquea.

### H-03 · INFO · Regla Semgrep en movimiento

La entrega cita `.semgrep/ahorra.yml` con sha256 `3f664892…` y la regla extraída con `9406dacc…`. El archivo actual
tiene sha256 `09cb6f0d…`, y la regla SQL agrega una fuente por efecto lateral (`StringBuilder.append`) además de
cambiar el formato. Volví a correr con la versión actual (E6, E7): sigue en **3 → 0**. Esto confirma el riesgo 1 que
declaró el Carpintero. Si la regla cambia de nuevo antes del corte de la Ola 3, hay que repetir E6 y E7.

### H-04 · INFO · Concatenación de solo constantes (preexistente)

`PersistenciaPuntosJdbc.java:145-149` declara `private static final String SQL_RECOMPENSA` con un bloque de texto
literal, así que es una variable constante. `SQL_RECOMPENSA + " WHERE c.estatus = 'activo' …"` (`:153`) y
`… + " WHERE r.id_recompensa = :id FOR UPDATE OF r"` (`:158`) son expresiones constantes que javac resuelve al
compilar. No hay entrada variable y el `FOR UPDATE OF r` del canje (R-22) no cambió. Se reporta para que el criterio
"cero concatenación" quede explícito: no la hay en tiempo de ejecución, y estas líneas no forman parte de U-10.

### H-05 / H-06 · INFO

Ya descritos en la tabla. No requieren acción.

## 6 · Lo que está bien (verificado en código y ejecutando)

- **Semántica idéntica de las tres sentencias** (verificado en código, comparando con `git diff HEAD`):
  - Reglas por usuario y por tipo: mismo `SELECT r.*, m.…`, mismo `JOIN … ON m.id_meta = r.id_meta`, mismos filtros
    `r.estatus = 'activa' AND m.estatus = 'activa'`, mismo predicado final (`m.id_usuario = :v` / `r.tipo = :v`) y
    mismo `ORDER BY r.id_regla`. Solo cambian los espacios: el `\s` anterior más la concatenación equivale al espacio
    literal de ahora, y el bloque de texto agrega un salto de línea final que no tiene efecto. Se usa el mismo nombre de
    parámetro `:v` con el mismo tipo enlazado (`long` → `Long`, `String`). `mapReglaActiva` (`:226-231`) copia, campo
    por campo, el lambda que había antes.
  - Cuentas de puntos: las parejas (tipo, columna) `usuario/id_usuario`, `fondeo_banco/id_institucion` y
    `comercio/id_comercio` coinciden con el arco R-20 (`V7:38-45`). El `INSERT … ON CONFLICT DO NOTHING` sin destino
    explícito y la lectura `single()` son los mismos que en HEAD. Ahora la pareja queda fijada en una sola constante
    (`SentenciasCuenta`), lo que elimina la posibilidad de pasar los dos argumentos sueltos de forma incoherente. Lo
    confirma el mutante H, que la BD rechaza.
- **Bloqueos e idempotencia:** ninguna de las tres sentencias usaba ni usa `FOR UPDATE` o *advisory lock*. Los vecinos
  quedaron intactos: `FOR UPDATE` (`PersistenciaCofreJdbc.java:61,249`; `PersistenciaPuntosJdbc.java:158`) y
  `ON CONFLICT` (`:154,267,334`; `PersistenciaPuntosJdbc.java:141`).
- **R-10 y R-21 intactos:** el diff no toca `aporte`, `transaccion_puntos`, `asiento_puntos` ni `registrar`, y no se
  editó ninguna migración aplicada. Triggers `impedir_modificacion` y partida doble diferida sin cambios (`V7:69-96`).
  OE4 en verde (E1).
- **Cero concatenación de SQL en lo cambiado:** las cinco sentencias son literales completos y el valor siempre viaja
  como parámetro con nombre. No se usó `nosemgrep` (U-10 cumplida). Semgrep pasa de 3 a 0 (E6, E7).
- **Arquitectura:** los cambios quedan solo en adaptadores de salida, sin dependencias nuevas; `ArquitecturaTest` 6/6.
- **La prueba discrimina en lo principal:** reproduje C y B (mismos fallos y líneas que el Carpintero), y G y H
  también se detectan. 4 de los 6 mutantes que corrí mueren; los 2 que sobreviven se describen en H-01 y H-02.
- **Evidencia del paquete coherente:** los sha256 de los logs coinciden con `-sql-cambios.md` y las cifras
  (154/0/0/1, 3 → 0) coinciden con mi ejecución independiente.

## 7 · Condiciones para aprobar

1. **H-01:** agregar a la prueba el caso de regla `fijo_quincenal` pausada (sin código de producción), volver a correr
   el mutante E y mostrar que falla, más la suite completa en verde. Con eso, este auditor pasaría a
   `APROBADO CON OBSERVACIONES` (H-02 BAJO, H-03…H-06 INFO).
2. H-02: opcional (fix o límite declarado).
3. Aunque se cierre H-01, el paquete queda en **`PENDIENTE_DE_AUDITORIA_EXTERNA`** (U-16). No puede quedar `APROBADO`
   con una sola auditoría.

---

## 8 · Ronda 2 (re-auditoría de la Fase E), 2026-11-27

**Veredicto ronda 2: APROBADO CON OBSERVACIONES.** El estado del paquete sigue en **`PENDIENTE_DE_AUDITORIA_EXTERNA`** (U-16).

### 8.1 · Paquete y contexto leído

- `2026-11-26-s3-sql-cierre.md` del Líder: C-01…C-05, correcciones E-1/E-2/E-3 y las condiciones de su §4.
- Sección "Ronda 2 (Fase E)" de `2026-11-26-s3-sql-cambios.md`.
- `PersistenciaSqlLiteralIntegracionTest.java` nueva versión (sha256 `6ed20007…`, igual en el repo y en mi copia).
- Vecinos del método nuevo:
  - `ServicioCofreApi.cerrarDia` (`:57-67`);
  - `ServicioMovimientosCofre.aportarPorRegla` (`:78-87`);
  - `ServicioReglas.ejecutarQuincenales` (`:110-121`);
  - `CierreDiarioCofre.java:29` y `DemoController.java:56`, que son los llamadores de `cerrarDia`.
- Copia aislada nueva: `scratchpad/snap-sql-r2-auditor-claude/`, sin `backend/data` ni `target`. No usé los puertos
  8080/8090 ni `backend/data/`. Al terminar no quedó ningún proceso `java` ni `postgres`.

### 8.2 · Evidencia ejecutada (real)

| # | Comando | Resultado real | Evidencia (`evidencias/sql/`) |
|---|---|---|---|
| R2-1 | sha256 de los adaptadores en la copia y en el repo | `PersistenciaCofreJdbc.java` `7b84f89f…867fba` y `PersistenciaPuntosJdbc.java` `4c30e401…c37a46`: **iguales a la ronda 1**, sin cambios de producción | — |
| R2-2 | `cd backend && mvnw.cmd -B test` | **BUILD SUCCESS: `Tests run: 173, Failures: 0, Errors: 0, Skipped: 1`** (fin 10:35:30-04:00). `ArquitecturaTest` 6/6, OE4 1/1, `PersistenciaSqlLiteralIntegracionTest` 3/3. Omitida `EvaluacionLlmVivoTest`, por diseño. Coincide con el Carpintero. La subida de 154 a 173 viene de pruebas de otros paquetes del árbol, más el método nuevo | `auditor-claude-ronda2-suite-completa.log.txt` |
| R2-3 | Mutantes **E + G** con `-Dtest=PersistenciaSqlLiteralIntegracionTest` | **E muere** en `:73` (`doesNotContain quincenalPausada`) **y** en `:102` (la regla pausada no escribe en el ledger). G muere en `:117` (timeout del oyente) | `auditor-claude-ronda2-mutacion-EG.log.txt` |
| R2-4 | Mutantes **F + H** | **F sobrevive**: las dos pruebas de reglas quedan verdes. H muere en `:132` (`cuenta_puntos_arco_ck`) | `auditor-claude-ronda2-mutacion-FH.log.txt` |
| R2-5 | Mutantes **A + B** (los del Carpintero) | A muere en `:67` y B en `:133` (`DuplicateKey`) | `auditor-claude-ronda2-mutacion-AB.log.txt` |
| R2-6 | Mutantes **C + D** (los del Carpintero) | C muere en `:73` y D en `:126` (`EmptyResultDataAccess`) | `auditor-claude-ronda2-mutacion-CD.log.txt` |
| R2-7 | Restauración después de cada corrida | Los dos sha256 quedan iguales al original en las 4 corridas, según la línea `restaurado:` de cada log. Script usado: `auditor-claude-ronda2-mutar.sh.txt` | — |
| R2-8 | Semgrep con la imagen fija de `devsecops_local.sh:27`, solo `ahorra-sql-concatenado` extraída de `.semgrep/ahorra.yml` **vigente**, con las banderas de `semgrep-corte` | sha256 de la regla **`09cb6f0d…8cca`**, igual a la ronda 1 y al Carpintero. **HEAD: 3** hallazgos (`:213`, `:45`, `:47`), exit 1. **Árbol: 0 en 176 archivos**, exit 0 | `auditor-claude-ronda2-semgrep-antes-HEAD.txt`, `auditor-claude-ronda2-semgrep-despues.txt` |

Resultado de los mutantes: 7 de 8 mueren (A, B, C, D, E, G, H). Solo sobrevive F, como se esperaba (§8.3).
Todas las condiciones del §4 del cierre se cumplen.

### 8.3 · Estado de los hallazgos

| ID | Ronda 1 | Ronda 2 | Evidencia |
|---|---|---|---|
| H-01 | MEDIO | **CERRADO** | La regla `fijo_quincenal` pausada en `m2` (`:59-61,73`) y el método nuevo `unaReglaQuincenalPausadaNoEscribeEnElLedgerDelCofre` (`:87-106`) matan al mutante E por dos vías: la consulta y el efecto en el ledger (R2-3). El segundo cubre lo que pedía el test sugerido: la regla activa aporta una sola vez, también tras el reintento, y la pausada no deja ningún aporte ni por `clave_origen` ni por `id_regla` |
| H-02 | BAJO | **ACEPTADO como límite declarado** | Ver la evaluación siguiente |
| H-03 | INFO | **CERRADO** | La regla vigente sigue siendo `09cb6f0d…`, y el control positivo y negativo da 3 → 0 (R2-8). Si la regla cambia antes de la Ola 3, hay que repetirlo (riesgo ya declarado) |
| H-04…H-06 | INFO | Sin cambios | Sin acción. H-04 se declara en R8 según el cierre (C-04) |

**Evaluación del límite E-2 (H-02): lo acepto.**
1. El `ORDER BY r.id_regla` está en el código (verificado en `:207,213`, sha sin cambios) y es el mismo de HEAD.
2. Que el mutante F no muera lo reproduje yo. El Carpintero reporta 3/3, incluido el intento de pausar y reactivar, y
   resulta coherente con el orden físico de tablas pequeñas.
3. El impacto en dinero e idempotencia es nulo. Cada regla aporta con su propia `clave_origen`
   (`ServicioReglas.java:103-104,115-116`) y `aportarPorRegla` es idempotente por esa clave (`:80`). El orden solo cambia
   el orden de inserción en el ledger.
4. El Carpintero **no** dejó en la prueba un paso que aparente discriminar sin hacerlo. El límite está comentado en el
   código (`:62-63`) y declarado en `-cambios.md` (R2.4.1).
5. Las aserciones `containsExactly` e `isSorted` no se vuelven inestables mientras el `ORDER BY` exista.

Forzar la detección (con `CLUSTER` o tablas grandes) costaría más de lo que aporta para un riesgo BAJO.

### 8.4 · Hallazgos nuevos de la ronda 2 (sin bloqueo)

| ID | Severidad | Archivo:línea | Regla | Descripción y recomendación |
|---|---|---|---|---|
| H-07 | INFO (preexistente, fuera de alcance) | `ServicioReglas.java:110-121`, comparado con `:97-99`; `CierreDiarioCofre.java:29` | R-13 | `ejecutarQuincenales` **no** compara `fechaInicioVigencia` de la regla con la `fecha` que se cierra; `ejecutarPorMovimiento` sí lo hace. Como el worker cierra "ayer", una regla aprobada el día 16 a las 00:xx aportaría por el día 15, que es anterior a su aprobación. La prueba nueva **depende** de ese comportamiento: una regla aprobada hoy aporta por el 2025-01-15 (`:96-101`). Si en el futuro se endurece R-13 en quincenales, la aserción positiva `:101` fallará y habrá que usar un día 15 posterior a la aprobación. Recomendación: declararlo como riesgo conocido para la Sesión 4. No toca U-10 ni el código de este paquete |
| H-08 | INFO | `PersistenciaSqlLiteralIntegracionTest.java:98-99`; `ServicioMovimientosCofre.java:78-94` | — | `cerrarDia(2025-01-15)` aporta a **todas** las quincenales activas del contexto compartido, aunque hoy solo las crea esta clase (riesgo 3, declarado por el Carpintero). El aporte se fecha con `reloj.ahora()`, no con el día 15, aunque la clave diga `:q:2025-01-15`. No afecta a ninguna aserción actual. Si otra prueba llega a contar aportes de reglas quincenales, conviene aislar ese caso |

### 8.5 · Condiciones restantes

- Ninguna condición queda para este auditor. H-02 está aceptado como límite y H-03…H-08 son INFO.
- El ciclo no puede pasar de **`PENDIENTE_DE_AUDITORIA_EXTERNA`** sin una segunda auditoría independiente (U-16).

---

## 9 · Ronda 3 (re-auditoría de E-4: `ORDER BY` con efecto en puntos), 2026-11-27

**Veredicto ronda 3: APROBADO CON OBSERVACIONES** (solo INFO). El estado del paquete es **`PENDIENTE_DE_AUDITORIA_EXTERNA`**
hasta que el Líder consolide con la re-auditoría de Codex, que corre en paralelo. No leí la parte nueva de
`-sql-auditoria-codex.md`.

### 9.1 · Contexto y corrección de mi postura de la ronda 2

- **Leído:**
  - `-sql-cierre.md` §7 (consolidación con Codex, desacuerdo resuelto a MEDIO, E-4);
  - "Ronda 3 (E-4)" de `-sql-cambios.md`;
  - `PersistenciaSqlLiteralIntegracionTest.java` en su nueva versión, sha256 `db9f0ba7…`, igual en el repo y en mi
    copia `snap-sql-r3-auditor-claude/`;
  - el cálculo del cierre §7.1.
- **Corrección:** en §8.3 acepté H-02 con el argumento de que el orden "no afecta montos ni idempotencia". **Era
  incompleto.** Solo miré la `clave_origen` de los aportes en USD y pasé por alto el bono de 10 puntos del primer aporte
  del día, más el truncado por aporte en `PuntosPorAporte`. El orden cambia **puntos acreditados en un ledger
  inmutable**. Retiro esa aceptación. Comparto la resolución del Líder: MEDIO por cobertura, mientras que el código de
  producción es correcto.
- **Verificación propia del efecto**, con dos quincenales del mismo usuario y racha ×1,25:

  | Orden de proceso | Puntos de `meta` | Puntos de `racha` | Total |
  |---|---|---|---|
  | $2,00 primero (orden por id, el vigente) | 12 + 1 = 13 | 3 + 0 = 3 | **16** |
  | $1,00 primero | 11 + 2 = 13 | 2 + 0 = 2 | **15** |

  Lo que discrimina es el bono de `racha`; el concepto `meta` da 13 en los dos órdenes. Coincide con lo que obtuve
  ejecutando (§9.2).

### 9.2 · Evidencia ejecutada (real, en la copia aislada nueva)

| # | Comando | Resultado real | Evidencia (`evidencias/sql/`) |
|---|---|---|---|
| R3-1 | sha256 de los adaptadores en la copia y en el repo | `7b84f89f…867fba` y `4c30e401…c37a46`: **iguales a las rondas 1 y 2**, sin cambios de producción | — |
| R3-2 | `cd backend && mvnw.cmd -B test` | **BUILD SUCCESS: `Tests run: 203, Failures: 0, Errors: 0, Skipped: 1`** (fin 11:22:25-04:00). `ArquitecturaTest` 6/6, OE4 1/1, `PersistenciaSqlLiteralIntegracionTest` 6/6. Coincide con el Carpintero | `auditor-claude-ronda3-suite-completa.log.txt` |
| R3-3 | **F2**: sin `ORDER BY` solo en la consulta por tipo | **Muere en 4 pruebas**: (b) `:188 [SQL_REGLAS_ACTIVAS_POR_TIPO]`, (a) `:127`, la de la ronda 2 `:76` (`isSorted`) y **(c) `:153` con `expected: 16L but was: 15L`** | `auditor-claude-ronda3-mutacion-F2.log.txt` |
| R3-4 | **Gemelo F2D** (mutante propio): `ORDER BY r.id_regla DESC` en la consulta por tipo | **Muere** igual que F2, también con **15 en lugar de 16** en (c). Esto muestra que (c) depende del sentido del orden y no solo de que exista la cláusula | `auditor-claude-ronda3-mutacion-F2D.log.txt` |
| R3-5 | **F1**: sin `ORDER BY` solo en la consulta por usuario | **Muere**: (b) `:188 [SQL_REGLAS_ACTIVAS_DE_USUARIO]` y (a) `:125` (`containsExactly`) | `auditor-claude-ronda3-mutacion-F1.log.txt` |
| R3-6 | **F**: sin `ORDER BY` en las dos | **Muere en 4 pruebas**: (b), (a) `:125`, `:76` y (c) 16 → 15. En las rondas 1 y 2 este mutante sobrevivía | `auditor-claude-ronda3-mutacion-F.log.txt` |
| R3-7 | Restauración después de cada corrida | sha256 del adaptador igual al original en las 4 corridas (línea `restaurado:` de cada log). Script: `auditor-claude-ronda3-mutar.sh.txt` | — |

No repetí A…E, G y H en esta ronda: el diff solo agrega pruebas y no toca las aserciones que matan a esos mutantes.
Ya los verifiqué en la ronda 2 (R2-3…R2-6). Semgrep no cambia: los adaptadores tienen el mismo sha256 y R2-8 sigue
valiendo con la regla `09cb6f0d…`.

### 9.3 · ¿El caso de 16 puntos depende de verdad del orden? Sí

1. **Lo verifiqué ejecutando:** con el orden correcto da 16 (R3-2). Sin orden o con orden inverso, el resto del
   escenario queda idéntico y da 15 (R3-3, R3-4, R3-6).
2. **El orden físico es el contrario del orden por id:** el ayudante `usuarioConQuincenalesEnOrdenInverso` (`:160-178`)
   inserta primero la regla de mayor id y luego la de menor id, con ids explícitos. Así, sin `ORDER BY`, PostgreSQL
   devuelve el orden contrario. El Carpintero no necesitó `EXPLAIN` y yo tampoco: el mutante muere de forma
   reproducible, igual en sus corridas que en las mías.
3. **Lo que se afirma es el ledger de puntos, no la consulta:** créditos por `clave_origen` `aporte:<id>` y
   `aporte:<id>:racha` (`:200-208`), separados por concepto, y `id_aporte` menor para la regla de menor id (`:156`).
4. **La guarda (b) es independiente del plan:** si otro entorno enmascarara el orden físico, (b) sigue detectando la
   pérdida o el cambio de la cláusula en las dos constantes.

### 9.4 · Estado de los hallazgos

| ID | Ronda 2 | Ronda 3 | Evidencia |
|---|---|---|---|
| H-02 (= C-02) | BAJO, aceptado como límite | **MEDIO → CERRADO** | Los mutantes F, F1, F2 y el gemelo F2D mueren (R3-3…R3-6), y (c) fija el efecto en puntos |
| H-01, H-03 | Cerrados | Siguen cerrados | — |
| H-04…H-08 | INFO | Sin cambios | H-04 y H-07 van a R8, según el cierre |

### 9.5 · Hallazgos nuevos (INFO, sin bloqueo)

| ID | Severidad | Archivo:línea | Descripción y recomendación |
|---|---|---|---|
| H-09 | INFO | `PersistenciaSqlLiteralIntegracionTest.java:137` | (c) calcula `hoy` con `LocalDate.now(America/Caracas)`, mientras que el aporte se fecha con `reloj.ahora()` (`ServicioMovimientosCofre.java:92-94`). Si la prueba cruza la medianoche de Caracas entre la preparación y `cerrarDia`, la racha podría quedar con un día menos o el aporte no contaría como "primero del día", y la prueba fallaría de forma intermitente. La probabilidad es muy baja. Recomendación opcional: tomar `hoy` del puerto `Reloj` inyectado |
| H-10 | INFO | `ServicioReglas.java:91-105`; prueba (a) `:125` | El efecto de negocio (c) se demuestra solo para la consulta **por tipo** (quincenales). La consulta **por usuario** (`ejecutarPorMovimiento`) tiene la misma sensibilidad al bono del primer aporte del día cuando un movimiento dispara dos reglas. Allí la cubren (a), con orden físico inverso, y (b), y así F1 muere. No hace falta otra prueba. Se anota para que R8 y L-2 hablen de los dos caminos |
| — | Comentario sobre L-2 (Líder) | `PuntosPorAporte.java:22` | Coincido en que el truncado por aporte es lo que vuelve visible el orden. Que siga así o pase a HALF_UP lo decide el usuario. La prueba (c) fija el cálculo **vigente** y tendrá que ajustarse si cambia |

### 9.6 · Condiciones restantes

- Ninguna condición queda para este auditor.
- El cierre del ciclo depende de que el Líder consolide con la re-auditoría de Codex (U-22).
