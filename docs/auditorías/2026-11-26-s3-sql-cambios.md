# 2026-11-26-s3-sql · Entrega del Carpintero — SQL literal en los adaptadores de cofre y puntos (U-10)

| Campo | Valor |
|---|---|
| Estado | `EN_DOBLE_AUDITORIA` |
| Origen | Decisión **U-10** (`2026-11-26-s3-decisiones.md`): reescribir como SQL literal, **sin `nosemgrep`**, los hallazgos S-1…S-3 de `ahorra-sql-concatenado` (`2026-11-26-s3-devsecops-cambios.md` §5.2) |
| Plan | No existe `2026-11-26-s3-sql-plan.md`: el alcance lo fija U-10 (tres sentencias concretas, sin cambio de comportamiento) |
| Autor | Carpintero-A (subagente Claude). Retoma el trabajo de otro Carpintero cortado el 2026-11-26 ~23:35, revisado aquí como propio |
| Fecha | 2026-11-27 |
| Auditoría | **Obligatoria** (persistencia de ledgers: cofre R-10/R-13 y puntos R-20/R-21) |
| Commit/push | Ninguno |

> **Codex no disponible (U-16): este paquete solo tendrá Auditor-Claude → tope `PENDIENTE_DE_AUDITORIA_EXTERNA`.**
>
> **Auditor externo (Codex), si el usuario lo reactiva: no leas 2026-11-26-s3-sql-auditoria-claude.md antes de emitir tu veredicto.**

No me apruebo a mí mismo. Lo que sigue es lo que hice y lo que ejecuté; lo verifica Auditor-Claude.

---

## 1 · Contexto leído

- `CLAUDE.md` completo (§4 restricciones, §7 estándares, §8 verificación) y `AGENTS.md` completo (checklist §2, formato §3).
- `README.md`, `PRODUCT.md`, `DESIGN.md` (cabecera y tokens; el cambio no toca UI), `docs/arquitectura.md` completo
  (§3 decisión de `JdbcClient` explícito, §5 R-10, R-13, R-20, R-21). `docs/contrato-api.md`: §3 Cofre y §5 Puntos
  (secciones afectadas; el cambio no toca el contrato). `docs/contrato-simuladores.md`: no aplica (sin cambios en externos).
- `docs/auditorías/2026-11-26-s3-contexto-mesa.md` (punto de reanudación, §3 fila SQL, §5 reglas operativas),
  `2026-11-26-s3-decisiones.md` (U-10, U-16), `2026-11-26-s3-concil-cambios.md` (formato de entrega) y
  `2026-11-26-s3-devsecops-cambios.md` §5.2 (S-1…S-3: verdadero positivo del patrón, no explotable).
- Migraciones: `V6__cofre_protector.sql` (`regla_ahorro`: CHECK de `tipo`/`estatus`, subtipos R-13, `regla_vigente_uk`
  `:44`; `meta_ahorro.estatus` `:17`) y `V7__puntos.sql` (`cuenta_puntos` arco R-20 `:33-50`, índices únicos parciales por
  dueño `:47-50`, triggers `impedir_modificacion` `:72-74`, partida doble diferida `:77-96`).
- Código real: `cofre/adaptador/salida/persistencia/PersistenciaCofreJdbc.java` (completo, incluidos `mapRegla` y los
  `FOR UPDATE`/`ON CONFLICT` vecinos), `puntos/adaptador/salida/persistencia/PersistenciaPuntosJdbc.java` (completo),
  los puertos `RepositorioCofre.java:57-59` y `RepositorioPuntos.java:13-17`, y los llamadores
  `ServicioReglas.java:91,114` y `ServicioPuntos.java:45,61,70`. `MetaAhorro.cambiarEstatus` y `CofreController` (PATCH
  `/metas/{id}`) para construir el caso de meta pausada.
- Pruebas: `PersistenciaSqlLiteralIntegracionTest.java` (la del Carpintero anterior), `soporte/PruebaIntegracion.java`,
  `application-test.yml` (BD embebida temporal, `directorio: ""`).
- Herramienta: `scripts/devsecops_local.sh:27,79,100-101` (imagen fija de Semgrep, montaje y paso `semgrep-corte`) y
  `.semgrep/ahorra.yml` en su versión actual (sha256 `3f664892…b3b88d`, 4 reglas; la regla SQL ya es de modo *taint*).

## 2 · Qué se hizo y por qué

### 2.1 Revisión del diff heredado (sin cambios de producción en esta ronda)

`git diff` de los dos adaptadores. Lo revisé como propio y lo dejo **tal cual**:

| Antes (HEAD `6a2a7c9`) | Después | Equivalencia |
|---|---|---|
| `PersistenciaCofreJdbc.reglasActivas(filtro, valor)`: bloque de texto + `filtro` (`"m.id_usuario = :v"` o `"r.tipo = :v"`) + `" ORDER BY r.id_regla"` | Dos constantes literales completas `SQL_REGLAS_ACTIVAS_DE_USUARIO` (`:203`) y `SQL_REGLAS_ACTIVAS_POR_TIPO` (`:209`); mapeo extraído a `mapReglaActiva` (`:226`), idéntico al lambda anterior | Mismo `SELECT`, mismo `JOIN`, mismos filtros `r.estatus = 'activa' AND m.estatus = 'activa'`, mismo orden `r.id_regla`, mismo parámetro `:v` (`Long` / `String`) |
| `PersistenciaPuntosJdbc.cuenta(tipo, columna, dueno, ahora)`: `INSERT … (tipo, fecha_apertura, " + columna + ") … ON CONFLICT DO NOTHING` y `SELECT … WHERE " + columna + " = :d` | `record SentenciasCuenta(tipo, insertar, buscar)` (`:34`) con tres constantes literales `CUENTA_USUARIO`, `CUENTA_FONDEO_BANCO`, `CUENTA_COMERCIO` (`:37-45`); `cuenta(s, dueno, ahora)` (`:62`) | Mismas dos sentencias por dueño, mismo `ON CONFLICT DO NOTHING` sobre los índices únicos parciales de V7 (R-20), misma lectura `single()` |

Garantías verificadas en código:
- **Sin concatenación**: las cinco sentencias son literales completos; el único valor variable va siempre como
  parámetro con nombre. Además el par (tipo de dueño, columna) queda fijado en una sola constante, que antes se pasaba
  en dos argumentos sueltos.
- **Bloqueos e idempotencia**: ninguna de estas sentencias usaba `FOR UPDATE` ni *advisory lock* antes ni después; la
  idempotencia del alta de cuentas sigue siendo `ON CONFLICT DO NOTHING` + lectura. No se tocaron los `FOR UPDATE`
  vecinos (`PersistenciaCofreJdbc.java:61,249`) ni los `ON CONFLICT` de cuota/racha/reporte (`:154,267,334`).
- **R-10 / R-21**: el cambio no escribe en tablas de ledger (`aporte`, `transaccion_puntos`, `asiento_puntos`);
  `cuenta_puntos` es el catálogo de cuentas. `registrar` (partida doble) no cambió. Triggers y migraciones intactos.
- **Arquitectura**: cambios solo en adaptadores de salida; sin dependencias nuevas.

### 2.2 Prueba nueva: reforzada en esta ronda

`backend/src/test/java/ve/impulsatech/ahorramas/PersistenciaSqlLiteralIntegracionTest.java` (archivo nuevo del paquete,
sin seguimiento en git). Sobre PostgreSQL real embebido, contra los puertos `RepositorioCofre` / `RepositorioPuntos`:

- `lasReglasActivasSeFiltranPorUsuarioYPorTipoComoAntes` (`:35`): dos usuarios, reglas `fijo_quincenal`, `pct_ingreso`,
  una regla pausada y **(nuevo en esta ronda)** una regla activa sobre una **meta pausada** (`:48-52`). Comprueba
  `containsExactly` + orden por `id_regla` (`:57`), dueño y estatus de la meta, filtro por tipo con exclusiones (`:62-63`),
  orden, y que un valor con comillas viaja como parámetro (`:67`).
- `lasCuentasDePuntosSeAbrenUnaVezPorDuenoComoAntes` (`:71`): cuenta de usuario (la abre el oyente de
  `UsuarioRegistrado`), de banco y de comercio; cada alta dos veces → mismo id, `tipo` correcto y una sola fila por dueño.

**Por qué el refuerzo:** la versión heredada no tenía ninguna meta no activa, así que el filtro `m.estatus = 'activa'`
podía desaparecer de cualquiera de las dos consultas sin que la prueba lo notara. Lo comprobé con mutación (§4.2,
mutantes A y C): el mutante C (filtro quitado de la consulta por tipo) **solo** lo mata el caso nuevo de meta pausada.

Límite honesto: la aserción de `:67` (`"fijo_quincenal' OR '1'='1"`) no distingue el código de HEAD del actual, porque
el valor ya iba como parámetro en ambos; es una guarda de regresión contra concatenar el valor en el futuro.

## 3 · Archivos

| Archivo | Cambio | Autor |
|---|---|---|
| `backend/src/main/java/ve/impulsatech/ahorramas/cofre/adaptador/salida/persistencia/PersistenciaCofreJdbc.java` | Dos sentencias literales + `mapReglaActiva` (diff heredado, revisado, sin cambios hoy; sha256 `7b84f89f…867fba`) | Carpintero anterior |
| `backend/src/main/java/ve/impulsatech/ahorramas/puntos/adaptador/salida/persistencia/PersistenciaPuntosJdbc.java` | `SentenciasCuenta` + tres constantes literales (heredado, revisado, sin cambios hoy; sha256 `4c30e401…c37a46`) | Carpintero anterior |
| `backend/src/test/java/ve/impulsatech/ahorramas/PersistenciaSqlLiteralIntegracionTest.java` | Nuevo; hoy se agregó el caso de meta pausada | Anterior + Carpintero-A |
| `docs/auditorías/2026-11-26-s3-evidencias/sql/*` | Evidencias (§4) | Anterior (ronda 1) + Carpintero-A (ronda 2) |
| `docs/auditorías/2026-11-26-s3-sql-cambios.md` | Este documento | Carpintero-A |

Docs y contratos existentes: **sin cambios**. El cambio no altera el contrato, el esquema ni el comportamiento.

## 4 · Evidencia ejecutada (real, 2026-11-27)

Entorno: Windows 11, Java 21 vía `mvnw.cmd`, Docker 29.9.2. Sin servicios levantados (no hizo falta: todo es prueba
de integración con BD embebida temporal del perfil `test`; `backend/data/` no se usó). Sin procesos java/postgres al terminar.

### 4.1 Suite completa del núcleo

`cd backend && mvnw.cmd -B test` → **BUILD SUCCESS, `Tests run: 154, Failures: 0, Errors: 0, Skipped: 1`** (1:24 min,
fin 2026-11-27T10:06:53-04:00). Incluye `ArquitecturaTest` 6/6, `Oe4ConciliacionIntegracionTest` 1/1,
`PersistenciaSqlLiteralIntegracionTest` 2/2 (ya con el caso de meta pausada) y las pruebas de los paquetes seg, concil
e IA que ya estaban en el árbol. El omitido es `EvaluacionLlmVivoTest` (por diseño: `assumeTrue`, requiere
`-Dahorra.eval.llm-url`). **Ninguna prueba de otros paquetes falla.**
Log: `evidencias/sql/backend-mvnw-test-suite-completa.log.txt` (sha256 `cc75767e…b9f8c7`).

### 4.2 Discriminación de la prueba (mutación)

Código de producción mutado temporalmente (copia de respaldo en el scratchpad) y restaurado; sha256 verificado igual al
previo. Detalle de cada mutante: `evidencias/sql/mutaciones.diff.txt`.

| Corrida | Mutante | Resultado |
|---|---|---|
| base | ninguno | 2/2 verdes — `prueba-sql-literal-base.log.txt` |
| AB | A: sin `m.estatus = 'activa'` en la consulta por usuario · B: sin `ON CONFLICT DO NOTHING` en la cuenta de comercio | **2/2 fallan**: `:57` (`containsExactly`) y `:91` (`DuplicateKeyException cuenta_puntos_comercio_uk`) — `mutacion-AB.log.txt` |
| CD | C: sin `m.estatus = 'activa'` en la consulta por tipo · D: la lectura de la cuenta de banco usa `id_usuario` | **2/2 fallan**: `:63` (`doesNotContain reglaDeMetaPausada`) y `:84` (`EmptyResultDataAccessException`) — `mutacion-CD.log.txt` |

Los logs de Maven traen `�` en lugar de algunas tildes: así los emitió la consola de Windows al capturarlos; no es
corrupción del archivo archivado.

### 4.3 Semgrep — solo `ahorra-sql-concatenado`, versión actual de la regla

Imagen fija de `scripts/devsecops_local.sh:27`: `semgrep/semgrep:1.184.0@sha256:cc1b6826…22695ed`. Semgrep no filtra
por id de regla, así que extraje la regla de la copia actual de `.semgrep/ahorra.yml` (sha256 `3f664892…b3b88d`) a
`evidencias/sql/semgrep-regla-sql-extraida.yml` (sha256 `9406dacc…3822a`). Mismas banderas que el paso `semgrep-corte`
(`--error --severity ERROR --no-git-ignore`).

| Corrida | Alcance | Resultado |
|---|---|---|
| Antes (control positivo) | Los dos archivos tal como están en HEAD `6a2a7c9` | **3 hallazgos** bloqueantes: `PersistenciaCofreJdbc.java:213`, `PersistenciaPuntosJdbc.java:45` y `:47`, exit 1 — `semgrep-regla-sql-ronda2-antes-HEAD.txt` |
| Después | `backend/src/main` + `mocks/simuladores/src/main` del árbol actual (175 archivos Java) | **0 hallazgos**, exit 0 — `semgrep-regla-sql-ronda2-despues.txt` |

**Sin hallazgos nuevos en otros archivos** con la regla ampliada (modo *taint*). Esta regla excluye a propósito la
concatenación de solo literales/constantes, así que `SQL_RECOMPENSA + " WHERE …"` (`PersistenciaPuntosJdbc.java`,
`recompensas`/`recompensaParaActualizar`) no se marca; es constante + literal, no entrada variable.
Ronda 1 (Carpintero anterior, versión previa de las reglas, 3 reglas): `semgrep-corte-antes-HEAD.txt` 3 hallazgos /
`semgrep-corte-despues.txt` 0 hallazgos. Coincide.

## 5 · Riesgos conocidos

1. **Regla en movimiento.** El Carpintero-B sigue ampliando `.semgrep/ahorra.yml`. La evidencia vale para el sha256
   citado; si la regla cambia otra vez, hay que repetir §4.3.
2. **Concurrencia del alta de cuentas (sin cambio).** `ON CONFLICT DO NOTHING` + `SELECT` en READ COMMITTED: si dos
   transacciones abren la misma cuenta a la vez, la segunda espera a la primera y luego lee la fila confirmada. Igual
   que en HEAD; no se agregó prueba concurrente (fuera del alcance de U-10).
3. **Duplicación de texto.** Las dos consultas de reglas repiten `SELECT`/`JOIN`; si se agrega una columna a una, hay
   que agregarla a la otra. Es el costo aceptado de U-10 (literal, sin `nosemgrep`); la prueba cubre ambas.
4. **Corte SAST completo.** Aquí solo se corrió la regla SQL. El corte `semgrep-corte` completo, con las 4 reglas
   ampliadas, lo corre el paquete DevSecOps (E-4 / Ola 3).

## 6 · Cómo reproducir

```bash
# Suite completa (Windows: mvnw.cmd)
cd backend && ./mvnw -B test                                   # esperado: 154 run, 0 F, 0 E, 1 omitido
cd backend && ./mvnw -B test -Dtest=PersistenciaSqlLiteralIntegracionTest

# Semgrep, solo la regla SQL (desde la raíz; Git Bash: export MSYS_NO_PATHCONV=1)
IMG="semgrep/semgrep:1.184.0@sha256:cc1b68266f267878b39739373ea9985b9a78e5d64497dd875c8de100b22695ed"
docker run --rm -v "$PWD:/src:ro" -w /src "$IMG" semgrep scan --metrics=off --disable-version-check --no-git-ignore \
  --error --severity ERROR --config "docs/auditorías/2026-11-26-s3-evidencias/sql/semgrep-regla-sql-extraida.yml" \
  backend/src/main mocks/simuladores/src/main                 # esperado: 0 hallazgos
# Control positivo: git show HEAD:<ruta> de los dos adaptadores a una carpeta y el mismo escaneo → 3 hallazgos
```

Mutación: aplicar uno por uno los cambios de `evidencias/sql/mutaciones.diff.txt`, correr la prueba (debe fallar) y
restaurar.

---

# Ronda 2 (Fase E): Carpintero-A, 2026-11-27

| Campo | Valor |
|---|---|
| Estado | `EN_DOBLE_AUDITORIA` (re-auditoría de la ronda 2) |
| Origen | `2026-11-26-s3-sql-cierre.md` §3 (E-1, E-2, E-3) y `2026-11-26-s3-sql-auditoria-claude.md` (H-01, H-02, H-03) |
| Auditoría | **Codex no disponible (U-16): este paquete solo tendrá Auditor-Claude → tope `PENDIENTE_DE_AUDITORIA_EXTERNA`** |
| Producción | **Sin cambios.** sha256 verificado al terminar: `PersistenciaCofreJdbc.java` `7b84f89f…867fba`, `PersistenciaPuntosJdbc.java` `4c30e401…c37a46` |
| Commit/push | Ninguno |

No me apruebo a mí mismo. Solo cambió `PersistenciaSqlLiteralIntegracionTest.java`.

## R2.1 · Contexto leído en esta ronda

- `-sql-cierre.md` y `-sql-auditoria-claude.md`, completos.
- Código:
  - `ServicioReglas.java:88-121`: `ejecutarQuincenales` no vuelve a mirar el estatus de la regla.
  - `ServicioCofreApi.java:53-66`: `cerrarDia` ejecuta racha, cuotas, quincenales, metas vencidas y Espejo.
  - `ServicioMovimientosCofre.aportarPorRegla:80-89`: idempotencia por `clave_origen` y meta activa.
  - `ServicioRacha.cerrarDiasHasta:102-130` y `ServicioCuotas.cerrarCuotasHasta:90-100`: con una fecha pasada no hacen nada.
- Esquema: `V6__cofre_protector.sql:44` (`regla_vigente_uk`) y `:60-74` (`aporte`, `clave_origen UNIQUE`).
- Pruebas: `application-test.yml` (`worker.habilitado: false`) y `.semgrep/ahorra.yml` actual.

## R2.2 · Qué cambié (solo prueba)

**E-1 (C-01 MEDIO).**
- En `lasReglasActivasSeFiltranPorUsuarioYPorTipoComoAntes` (`:38`) agregué una regla `fijo_quincenal` **pausada** en `m2`
  (`:59-61`). No la puse en `m1` porque ahí chocaría con `regla_vigente_uk`.
- Esa regla entra en el `doesNotContain` de la consulta por tipo (`:73`).
- La consulta por usuario sigue dando exactamente `quincenal, pct`.

**E-1, opcional recomendado (efecto en el ledger).** Método nuevo `unaReglaQuincenalPausadaNoEscribeEnElLedgerDelCofre` (`:87`).
- Monta una regla quincenal activa y una pausada, cada una en su meta activa.
- Llama dos veces a `CofreApi.cerrarDia(2025-01-15)`. Elegí un día 15 pasado a propósito: racha, cuotas y metas vencidas no
  tienen nada que hacer en esa fecha, y como no es fin de mes no se genera Espejo.
- Comprueba:
  - la activa deja **un** aporte de 1 500 céntimos USD con `clave_origen = regla:<id>:q:2025-01-15`, también tras el reintento (R-13);
  - la pausada no deja **ningún** aporte, ni por clave ni por `id_regla` (R-10).

**E-2 (C-02 BAJO): límite declarado.**
- Intenté que el orden físico difiriera del de `id_regla`: pausé y reactivé con `PATCH` la regla de menor id antes de consultar.
- El mutante F (sin `ORDER BY` en las dos consultas) **sobrevivió en 3 de 3 corridas** (`F,H`, `F`, `F`).
- Por eso **no** dejé ese paso en la prueba, y no queda ninguna aserción que aparente discriminar lo que no discrimina.
- Lo que sí queda: el orden se afirma (`containsExactly` y `isSorted`) y la aserción nunca es inestable con el `ORDER BY` real.
  Lo que no se detecta es su ausencia.
- El impacto es nulo en montos e idempotencia: cada regla aporta con su propia `clave_origen` y el orden solo cambia el orden
  de inserción en el ledger.

**E-3 (C-03 INFO).** Repetí Semgrep con la versión vigente de `.semgrep/ahorra.yml` (§R2.3, fila 4).

## R2.3 · Evidencia ejecutada (real, 2026-11-27; `evidencias/sql/ronda2-*`)

| # | Comando | Resultado |
|---|---|---|
| 1 | `mvnw.cmd -B test -Dtest=PersistenciaSqlLiteralIntegracionTest` (base) | 3/3 verdes. `ronda2-prueba-base.log.txt` |
| 2 | Mutantes con `ronda2-mutar.py.txt` (reemplazos exactos sobre los respaldos, con restauración y sha256 en cada paso) | Ver la tabla siguiente. `ronda2-mutantes-resumen.txt` y `ronda2-mutante-*.log.txt` |
| 3 | `cd backend && mvnw.cmd -B test` (suite completa, prueba final) | **BUILD SUCCESS: 173 ejecutadas, 0 fallos, 0 errores, 1 omitida** (`EvaluacionLlmVivoTest`, por diseño). Son 172 + el método nuevo. `ArquitecturaTest` 6/6, OE4 1/1, `PersistenciaSqlLiteralIntegracionTest` 3/3. `ronda2-backend-mvnw-test-suite-completa.log.txt` (sha256 `e323dadb…2cfaf0`) |
| 4 | Semgrep, imagen fija `semgrep/semgrep:1.184.0@sha256:cc1b6826…22695ed`, **solo** `ahorra-sql-concatenado` extraída de `.semgrep/ahorra.yml` **sha256 `09cb6f0d668bbf0847272d0d517755788cc944a1d383eee878aa9bc85afc8cca`** (regla extraída `40463384…dd14b6`), con las banderas de `semgrep-corte` | **HEAD: 3 hallazgos**, exit 1 (`PersistenciaCofreJdbc.java:213`, `PersistenciaPuntosJdbc.java:45`, `:47`). **Árbol: 0 hallazgos en 176 archivos**, exit 0. Sin hallazgos nuevos en otros archivos. `ronda2-semgrep-regla-sql-antes-HEAD.txt`, `ronda2-semgrep-regla-sql-despues.txt` |
| — | Restauración final | `mutar.py restaurar` → ambos adaptadores `ORIGINAL` (sha256 arriba) |

Resultado de los mutantes:

| Mutante | Qué cambia | Resultado |
|---|---|---|
| A | Sin `m.estatus` en la consulta por usuario | **Muere** (`:69` en la versión intermedia) |
| B | Sin `ON CONFLICT` en la cuenta de comercio | **Muere** (`DuplicateKey`) |
| C | Sin `m.estatus` en la consulta por tipo | **Muere** (`:75` intermedia) |
| D | La lectura de la cuenta de banco usa `id_usuario` | **Muere** (`EmptyResult`) |
| **E** | Sin `r.estatus = 'activa'` en la consulta por tipo | **Muere en dos pruebas** (antes sobrevivía): `:73` (`doesNotContain quincenalPausada`) y `:102` (la regla pausada no escribe en el ledger), en la versión **final**: `ronda2-mutante-E-final.log.txt` |
| F | Sin `ORDER BY` en las dos consultas | **Sobrevive 3/3** → límite declarado (E-2) |
| G | La lectura de la cuenta de usuario usa `id_comercio` | **Muere** (timeout del oyente de `UsuarioRegistrado`) |
| H | `CUENTA_COMERCIO` con tipo `fondeo_banco` | **Muere** (`DataIntegrityViolation`, arco R-20) |

Nota de exactitud:
- A, B, C, D, G, H y F se corrieron con la versión **intermedia** de la prueba, que todavía tenía los dos `PATCH` de E-2.
  La diferencia con la final es solo de líneas: las de la regla 1 estaban 2 más abajo.
- El mutante E se repitió aparte sobre la versión **final**.
- La suite completa (fila 3) corrió con la versión final.
- Los archivos `semgrep-regla-sql-ronda2-*.txt` que ya estaban son de la ronda 1 de este paquete (regla `3f664892…`). Los de
  esta ronda empiezan por `ronda2-semgrep-…`.

## R2.4 · Riesgos y límites

1. **F (`ORDER BY`)**: no se puede discriminar de forma estable en tablas pequeñas (E-2). Es un límite declarado, sin impacto
   en montos ni en idempotencia.
2. **Regla Semgrep en movimiento**: la evidencia vale para el sha256 `09cb6f0d…`. Si el Carpintero-B la cambia antes del corte de
   la Ola 3, hay que repetir la fila 4, o citar esa corrida si coincide.
3. **Efecto colateral acotado de la prueba del ledger**: `cerrarDia(2025-01-15)` también aporta a otras reglas quincenales
   activas que existan en el contexto compartido. Hoy solo las crea esta misma clase. Ninguna otra prueba usa `fijo_quincenal`
   ni aserta sobre aportes de esa fecha.
4. C-04 (constante + literal en `PersistenciaPuntosJdbc.java:153,158`) queda para declararlo en R8, como pide el cierre. No hay acción de código.

## R2.5 · Cómo reproducir

```bash
cd backend && ./mvnw -B test                                            # 173 run, 0 F, 0 E, 1 omitida
./mvnw -B test -Dtest=PersistenciaSqlLiteralIntegracionTest             # 3/3
# Mutantes (desde el scratchpad; respaldo = copia de los dos adaptadores originales)
python -I mutar.py <respaldo> <repo> aplicar E      # luego la prueba debe fallar en :73 y :102
python -I mutar.py <respaldo> <repo> restaurar      # imprime ORIGINAL y el sha256 de ambos
```
Semgrep: mismo comando de §6 con `evidencias/sql/ronda2-semgrep-regla-sql-extraida.yml`.

---

# Ronda 3 (E-4): Carpintero-A, 2026-11-27

| Campo | Valor |
|---|---|
| Estado | `EN_DOBLE_AUDITORIA` (re-auditoría de **los dos** auditores sobre este diff de pruebas, U-22 y cierre §7.4) |
| Origen | `2026-11-26-s3-sql-cierre.md` §7: C-02 sube a **MEDIO** por el hallazgo H-01 de Codex. Sin `ORDER BY`, cambian los puntos acreditados (15 frente a 16) |
| Producción | **Sin cambios.** sha256 verificado: `PersistenciaCofreJdbc.java` `7b84f89f…867fba`, `PersistenciaPuntosJdbc.java` `4c30e401…c37a46`. No toqué `PuntosPorAporte`, `ServicioReglas` ni `ServicioMovimientosCofre`. El truncado L-2 lo decide el usuario |
| Commit/push | Ninguno |

> **Auditor externo (Codex): no leas 2026-11-26-s3-sql-auditoria-claude.md antes de emitir tu veredicto.**

**Corrección de lo que dije en la ronda 2.** En R2.2/E-2 y R2.4 afirmé que el orden "no afecta montos ni idempotencia". Era
**falso para los puntos**: el primer aporte del día recibe el bono de 10 y el multiplicador trunca por aporte. Retiro esa afirmación
y el "límite declarado": ahora la prueba sí discrimina el `ORDER BY`.

## R3.1 · Contexto leído

- `-sql-cierre.md` §7 completo; `PuntosPorAporte.java:20-23`; `OyentesPuntos.alAportar:31-37`.
- `ServicioRacha.registrarAporte:45-51`, `Racha.diasConsecutivos/tramoPara` (número de filas de `racha_dia`) y
  `ServicioMovimientosCofre.registrar:91-105` (`primerDelDia`).
- Esquema: `V6` (`meta_ahorro`, `regla_ahorro`, `racha`, `racha_dia`) y `V9:31-36` (tramo ×1,25 desde 7 días).

## R3.2 · Qué cambié (solo `PersistenciaSqlLiteralIntegracionTest.java`)

Las pruebas (a) y (c) usan el ayudante `usuarioConQuincenalesEnOrdenInverso(menor, mayor)` (`:160`). Para un usuario propio
inserta por SQL directo metas y reglas `fijo_quincenal` con **id explícito, en orden inverso al id**: primero la de mayor id ($1,00)
y luego la de menor id ($2,00). Así el orden físico difiere del orden por id.

- **(a)** `#lasDosConsultasDevuelvenLasReglasEnOrdenDeIdAunqueElOrdenFisicoSeaInverso` (`:122`), con ids 9 000 001 y 9 000 002.
  Afirma `containsExactly(menor, mayor)` en la consulta por usuario, e `isSorted()` más `containsSubsequence` en la consulta por tipo.
- **(b)** `#lasDosConsultasDeReglasTerminanEnOrderByIdRegla` (`:182`). Lee por reflexión las dos constantes privadas, sin cambiar
  producción, normaliza los espacios y afirma que cada una termina en `ORDER BY r.id_regla`. No depende del plan de PostgreSQL.
- **(c)** `#elOrdenPorIdReglaDecideLosPuntosDelPrimerAporteDelDia` (`:132`), separada de (a) para que un mutante la muestre sola.
  - Preparación:
    - ids 9 000 011 y 9 000 012;
    - racha del usuario en el tramo ×1,25: 8 filas `racha_dia` previas en **su** racha, más la de hoy, dan 9 días.
      No toqué `cofre.multiplicador_racha`;
    - el usuario no tiene ningún aporte previo.
  - Acción: `CofreApi.cerrarDia(2025-02-15)`, una fecha propia.
  - Afirma:
    - **16 puntos** en total en el ledger de puntos para esos dos aportes;
    - desglose `meta` = 13 (12 + 1) y `racha` = 3 (3 + 0);
    - el aporte de la regla de menor id tiene el `id_aporte` menor, es decir, se procesó primero.

## R3.3 · Evidencia ejecutada (real, 2026-11-27; `evidencias/sql/ronda3-*`)

| # | Corrida (`-Dtest=PersistenciaSqlLiteralIntegracionTest`, con `ronda3-mutar.py.txt`) | Resultado |
|---|---|---|
| 1-3 | Base, 3 corridas | **6/6 verdes las tres**. `ronda3-BASE-{1,2,3}.log.txt` |
| 4 | **F1**: sin `ORDER BY` solo en la consulta por usuario | **Muere**: (a) en `:125` y (b) en `:188` `[SQL_REGLAS_ACTIVAS_DE_USUARIO]`. `ronda3-F1-1.log.txt` |
| 5-6 | **F2**: sin `ORDER BY` solo en la consulta por tipo, 2 corridas | **Muere** en las dos: (a) en `:127`, (b) en `:188` `[SQL_REGLAS_ACTIVAS_POR_TIPO]`, la prueba de la ronda 2 en `:76` (`isSorted`) y **(c) con "expected: 16L but was: 15L"**. `ronda3-F2-{1,2}.log.txt` |
| 7 | **F**: sin `ORDER BY` en las dos | **Muere**: (a), (b), `:76` y (c) con 15 en lugar de 16. `ronda3-F-1.log.txt` |
| — | Restauración | Los dos adaptadores `ORIGINAL`, sha256 arriba. `ronda3-mutantes-resumen.txt` |
| 8 | `cd backend && mvnw.cmd -B test` (suite completa, con producción sin cambios) | **203 ejecutadas, 0 fallos, 0 errores, 1 omitida**, BUILD SUCCESS. `ArquitecturaTest` 6/6, OE4 1/1, `PersistenciaSqlLiteralIntegracionTest` 6/6. `ronda3-backend-mvnw-test-suite-completa.log.txt` (sha256 `784339dd…175313`) |

No hizo falta adjuntar un `EXPLAIN`: con el orden de inserción inverso, PostgreSQL devuelve el orden físico en las dos
consultas sin `ORDER BY`, y (a) lo detecta. Si en otro entorno un plan distinto lo enmascarara, (b) es la guarda independiente del plan.

## R3.4 · Riesgos y límites

1. **(c) usa el cálculo vigente** de `PuntosPorAporte`, con truncado (L-2). Si el usuario decide pasar a HALF_UP, los 16/15 cambian
   y la prueba se ajusta en ese ciclo.
2. **`cerrarDia(2025-02-15)` también aporta a otras reglas quincenales activas** del contexto compartido. Solo las crea esta clase y
   cada una tiene su propia `clave_origen`. Ninguna otra prueba usa esa fecha.
3. **(b) depende del nombre de las dos constantes privadas.** Si alguien las renombra, la prueba falla y obliga a revisarla.
