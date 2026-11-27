# 2026-11-26-s3-puntos · Auditoría interna (Auditor-Claude): texto del bono de racha sin punto flotante (U-26b)

| Campo | Valor |
|---|---|
| Tema | U-26b: `OyentesPuntos` armaba el texto del bono de racha con `multiplicadorX100() / 100.0` (R-01, formato no es-VE), y ese texto queda en el ledger de puntos |
| Fecha | 2026-11-27 |
| Auditor | Auditor-Claude (subagente interno, independiente del Carpintero) |
| **Veredicto** | **APROBADO CON OBSERVACIONES** (0 CRÍTICO · 0 ALTO · 0 MEDIO · 1 BAJO · 4 INFO) |
| Independencia | No leí `2026-11-26-s3-puntos-auditoria-codex.md` ni la Ronda 2 de `2026-11-26-s3-kpis-auditoria-codex.md` antes de emitir este veredicto |
| Código editado | Ninguno. Todo se ejecutó en la copia aislada `…\scratchpad\snap-lote-auditor-claude\`, con registros en `…\scratchpad\audl\`. Sin commit ni push |

## 1 · Alcance revisado

- **Diff (`git diff`):**
  - `backend/src/main/java/ve/impulsatech/ahorramas/compartido/dominio/Montos.java:34-43`: nuevo `formatearMultiplicador(int)`.
  - `backend/src/main/java/ve/impulsatech/ahorramas/puntos/adaptador/entrada/eventos/OyentesPuntos.java:36,40-43`: `textoBonoRacha(int)` y su uso en `alAportar`.
- **Pruebas:**
  - `backend/src/test/java/ve/impulsatech/ahorramas/puntos/adaptador/entrada/eventos/TextoBonoRachaTest.java` (nueva).
  - `backend/src/test/java/ve/impulsatech/ahorramas/PersistenciaSqlLiteralIntegracionTest.java:157-158`, con la aserción nueva sobre `descripcion` en PostgreSQL. El archivo está sin seguimiento en git (`??`): es de otro ciclo y aquí solo se añadió esa aserción.
- **Vecinos revisados:**
  - `puntos/aplicacion/ServicioPuntos.java:53-72` (`acreditarDesdeSistema`) y `puntos/adaptador/salida/persistencia/PersistenciaPuntosJdbc.java:74-82` (idempotencia por `clave_origen` y truncado a 200).
  - `V7__puntos.sql:52-58` (`descripcion VARCHAR(200)` y `clave_origen UNIQUE`) y `V6__cofre_protector.sql:84` (`multiplicador_x100 >= 100`).
  - `cofre/api/EventosCofre.java:13` y `puntos/api/EventosPuntos.java:9` (`PuntosAcreditados` lleva la descripción, y su único publicador es `ServicioPuntos:72`).
  - En la app: `mobile/…/features/puntos/presentation/puntos_screen.dart:138` y `mobile/…/core/money/dinero.dart:76-83`.
  - `.semgrep/ahorra.yml:21-120` (regla `ahorra-r01-dinero-en-punto-flotante`) y `scripts/devsecops_local.sh:38,214,222-223`.

## 2 · Contexto leído

- `CLAUDE.md`: §4.2 (R-01), §4.3 (R-10), §4.9 (es-VE), §6 y §8.
- `AGENTS.md`: §2 (checklist) y §3 (formato).
- `docs/arquitectura.md`: R-01 (`:92,112`), R-10 (`:121`, `transaccion_puntos` y `asiento_puntos` append-only) y R-21 (`:132`, partida doble).
- `docs/contrato-api.md` §5 (`:246`: `GET /puntos/movimientos` devuelve `descripcion`) y `DESIGN.md` (formato es-VE).
- `2026-11-26-s3-decisiones.md`: U-26, U-26b (`:118`) y U-28.
- La entrega `2026-11-26-s3-puntos-cambios.md`, completa.

## 3 · Evidencia ejecutada (real)

| # | Comando | Resultado real |
|---|---|---|
| 0 | SHA-256 de la copia frente al repo | Idénticos en `Montos.java`, `OyentesPuntos.java`, `TextoBonoRachaTest.java`, `PersistenciaSqlLiteralIntegracionTest.java`, `.semgrep/ahorra.yml` y `scripts/devsecops_local.sh` |
| 1 | `cd backend && mvnw.cmd -o -B test` (suite completa) | **260 ejecutadas, 0 fallos, 0 errores, 1 omitida · BUILD SUCCESS** (`suite.log`, `c21ba7d1d1a22e36`). `TextoBonoRachaTest` 2/2, `PersistenciaSqlLiteralIntegracionTest` 6/6 (PostgreSQL real), `ArquitecturaTest` 6/6 y OE4 1/1 |
| 2 | Mutantes con `mutar_lote.py` sobre la copia, `-Dtest=TextoBonoRachaTest,PersistenciaSqlLiteralIntegracionTest` | Los 5 mueren (ver la tabla siguiente). Verifiqué la restauración por hash (`mutantes.txt`, `24770eaf006681a9`) |
| 3 | **Corte Semgrep R-01** con la imagen fija `semgrep/semgrep:1.184.0@sha256:cc1b6826…95ed`: `semgrep scan --metrics=off --disable-version-check --no-git-ignore --error --severity ERROR --config .semgrep/ahorra.yml backend/src/main mocks/simuladores/src/main`, copia montada en solo lectura | **exit 0 · 0 hallazgos · 177 archivos · 3 reglas · 0 errores de análisis** (`semgrep-corte.json`, `76e12284a331e3a8`). El conteo de archivos coincide con el de la entrega |
| 4 | `semgrep --test --config .semgrep/ahorra.yml .semgrep/tests/ahorra.java` (las pruebas de las reglas, `devsecops_local.sh:214`) | **4/4 "All tests passed"**, exit 0 |
| 5 | **Controles negativos del corte**: la misma imagen y la misma regla sobre directorios aparte, cada uno con un solo archivo mutado | 3 de 4 disparan; el cuarto es una sonda de límite (ver P-03). Detalle en la tabla de controles |
| 6 | E2E con el simulador real en 18080/18090 y BD embebida **nueva** (puerto 15599, `pgdata` en el scratchpad) | **34/34, "TODO OK"**: el aporte da `+12 pts` y el total acumulado es `48 pts · nivel Base`, las mismas cifras que la entrega (`e2e.log`, `90d09a4d3e641599`) |
| 7 | Limpieza | Detuve los procesos de la copia (núcleo, simuladores y `postgres.exe` de `audl\run`). No quedan puertos 18080/18090/15599 abiertos y **no usé 8080/8090**. `backend/data/pgdata` sigue con su última modificación a las 10:46:07: no se tocó |
| — | Leer `puntos.transaccion_puntos` de la BD del E2E | **NO EJECUTADO**: el E2E no genera bono de racha, porque es el primer día y el multiplicador es ×1,00 con `bonoRacha = 0`. El texto en el ledger lo verifica en PostgreSQL real `PersistenciaSqlLiteralIntegracionTest:157-158` (tramo ×1,25), en verde en la fila 1 y con M-P1/M-P5 muertos |
| — | `flutter analyze/test` y `mocks/simuladores mvnw test` | **NO EJECUTADO**: el diff no toca la app ni los simuladores |

Detalle de los mutantes (fila 2):

| Mutante | Cambio | Resultado |
|---|---|---|
| **M-P1** | Vuelve al `"x" + (x100 / 100.0)` | **Muerto**: 2 fallos, la prueba de tramos (`but was "Bono de racha x1.0"`) y la de integración (`but was "Bono de racha x1.25"`, leído de PostgreSQL) |
| **M-P2** | Sin el cero de relleno | Muerto: 2 fallos (`×1,0`, `×1,5`) |
| **M-P3** (propio) | `Math.abs` sobre `int` | Muerto: 1 fallo, con `Integer.MIN_VALUE` desbordado (`×--21474836,0-48`) |
| **M-P4** (propio) | Punto decimal en lugar de coma | Muerto: 3 fallos |
| **M-P5** (propio) | `alAportar` pasa otro valor (`bonoRacha`) en lugar de `multiplicadorX100` | Muerto: la integración lo detecta, lo que prueba el cableado real del oyente y no solo el método estático |

Detalle de los controles negativos (fila 5):

| Control | Variante | Resultado |
|---|---|---|
| **nc1** | `OyentesPuntos.java` de `HEAD`, el código anterior | **exit 1**: `ahorra-r01-dinero-en-punto-flotante` en `OyentesPuntos.java:36` |
| **nc2** | `double d = multiplicadorX100 / 100.0;` en `formatearMultiplicador` | **exit 1** en `Montos.java:39` |
| **nc3** | `tasaPb` con la fórmula anterior con `double` | **exit 1** en `CalculadoraKpis.java:92` |
| **nc4** (sonda de límite) | `double m = multiplicadorX100; … m / 100` | **exit 0, sin hallazgo**: ver P-03 |

## 4 · Tabla de hallazgos

| ID | Severidad | Archivo:línea | Regla | Resumen |
|---|---|---|---|---|
| P-01 | BAJO | `2026-11-26-s3-puntos-cambios.md` §6.2 / `mobile/ahorra_mas_app/lib/features/puntos/presentation/puntos_screen.dart:138` | AGENTS §2 (evidencia) / R-10 | La entrega dice que la app no muestra este texto, pero sí lo muestra: el historial de puntos mezclará `x1.25`/`x2.0` (filas viejas, inmutables) con `×1,25` |
| P-02 | INFO | `Montos.java:38-43` frente a `dinero.dart:76-83` | DESIGN.md (coherencia) | Dos notaciones del mismo multiplicador en la app: `×1,50` (texto del ledger) y `1,5x` (pantalla de Racha) |
| P-03 | INFO | `.semgrep/ahorra.yml:21-120` | R-01 / AGENTS §2 A | La regla es heurística por sufijo: no ve un `double` intermedio con nombre sin sufijo (nc4) |
| P-04 | INFO | `Montos.java:38-43` | DESIGN.md es-VE | Sin separador de miles y con signo para negativos. Inalcanzable por `V6:84` (`≥ 100`), pero el método es público en el kernel |
| P-05 | INFO | `scripts/prueba_e2e.py:164` | — (script de prueba) | El E2E imprime `x{multiplicadorX100 / 100}`, que da "x1.0" con float. No es dominio ni ledger |

## 5 · Detalle por hallazgo

**P-01 · BAJO · La app sí muestra el texto del bono.**

- **Evidencia:** `puntos_screen.dart:138` pinta `TextoEnfasis(m.descripcion ?? m.concepto)` para cada movimiento. Lo alimenta `http_puntos_repository.dart:29`, desde `GET /puntos/movimientos` (`contrato-api.md:246`, campo `descripcion`).
- **Qué dice la entrega:** `-puntos-cambios.md` §6.2 afirma "La app Flutter y `FakeApi` no muestran este texto (verificado con `grep`)". Es cierto para `FakeApi`, que siembra "Racha de 7 días", pero no para la app real.
- **Efecto:** el cambio **es visible** para el usuario, y es una mejora. Sin embargo, el historial de un usuario con bonos anteriores mezclará "Bono de racha x1.25" / "x2.0" con "Bono de racha ×1,25".
- **Por qué no se corrige en código:** las filas viejas no se pueden reescribir (R-10, trigger `impedir_modificacion` sobre `transaccion_puntos`), y está bien que no se intente.
- **Reproducción:** con un usuario que tenga bonos de racha de antes y de después del cambio, abrir Puntos → Movimientos.
- **Recomendación:**
  1. Corregir la frase de §6.2 en la entrega.
  2. Registrar en R8 que los textos históricos conservan el formato anterior por inmutabilidad.
  3. Opcional, y fuera de U-26b: que la app formatee el concepto `racha` a partir de datos estructurados en vez de mostrar el texto libre.
- **Prueba sugerida:** ninguna de código. Si se adopta la opción 3, una prueba de widget del historial con los dos formatos.

**P-02 · INFO · Dos notaciones del multiplicador en la misma app.**

- **Qué pasa:** `Dinero.multiplicador` (`dinero.dart:76-83`) muestra `1,25x`, `1,5x` y `2x` en la pantalla de Racha y en las tarjetas del cofre. El ledger, en cambio, guarda `×1,25`, `×1,50` y `×2,00`.
- **Por qué no es un error:** las dos son es-VE (coma decimal) y el formato del backend es exactamente el que fijó la mesa en U-26b.
- **Recomendación:** decidir una sola notación en DESIGN.md (R8 o S4). No bloquea.

**P-03 · INFO · Límite de la heurística de Semgrep.**

- **Qué pasa:** nc4 (`double m = multiplicadorX100; String.format("%.2f", m / 100)`) da 0 hallazgos. La regla solo ve variables con sufijo `Cts`/`Pb`/`X10000`/`X100`, o literales decimales junto a ellas. Esto ya está documentado en la cabecera de `ahorra.yml` y complementa H-03 / C-03 de KPIs: ArchUnit tampoco ve los locales.
- **Lo que sí detecta:** el caso real de U-26b (nc1), el de U-26 (nc3) y una regresión directa en `Montos` (nc2). El "0 hallazgos" del corte es significativo para los patrones que la regla promete.
- **Recomendación (R8/S4):** sumar una regla ArchUnit de llamadas o tipos de expresión en `..dominio..`, o una regla Semgrep para `double`/`float` declarados en `*/dominio/**` sin importar el nombre.

**P-04 · INFO · `formatearMultiplicador` fuera del rango de negocio.**

- **Qué pasa:** con `Integer.MAX_VALUE` devuelve `×21474836,47` (es-VE pediría `×21.474.836,47`), y con negativos, `×-1,05`.
- **Por qué es inalcanzable:** `multiplicador_x100 ≥ 100` (`V6__cofre_protector.sql:84`) y los tramos sembrados no pasan de ×2,00.
- **Recomendación opcional:** documentar la precondición `x100 ≥ 0` en el Javadoc, o reutilizar el `DecimalFormat` es-VE de `Montos.formatear` sobre `BigDecimal.valueOf(x100, 2)`, que es entero exacto y sin `double`.

**P-05 · INFO · Formato en el script E2E.**

- **Qué pasa:** `scripts/prueba_e2e.py:164` imprime "racha activa → x1.0" con división en float de Python.
- **Por qué no se corrige aquí:** es una salida de consola de un script de prueba, fuera de R-01 (dominio Java) y del alcance de U-26b. Solo es cosmético.

## 6 · Lo que está bien

- **R-01:** ya no queda `double` en la ruta del bono. `formatearMultiplicador` usa solo `long` y `/`/`%` enteros, y su ampliación a `long` evita el desborde de `Math.abs(Integer.MIN_VALUE)` (M-P3 lo prueba). No hay `nosemgrep` ni exclusiones de ruta.
- **es-VE:** coma decimal y siempre dos decimales: ×1,00, ×1,25, ×1,50, ×2,00 y ×1,05.
- **Los puntos no cambian:**
  - `e.bonoRacha()` y `e.puntosBase()` siguen intactos.
  - La integración en PostgreSQL fija total 16, base 13 y racha 3, y el E2E da las mismas cifras (+12 y 48).
  - El concepto `racha` y la clave `aporte:<id>:racha` no cambian, así que un evento republicado sigue siendo idempotente (`ServicioPuntos.acreditar` corta con `repo.existeClave`, `PersistenciaPuntosJdbc.java:73-74`, y `clave_origen UNIQUE` en `V7:57`).
- **R-10 y R-21:** sin migraciones, sin `UPDATE` y sin tocar `asiento_puntos`. Solo cambia la cadena `descripcion` de las transacciones nuevas: "Bono de racha ×1,25" tiene 19 caracteres, dentro de `VARCHAR(200)`. La partida doble se arma igual: `TransaccionPuntos.transferencia(origen, cuenta, puntos, …)` (`ServicioPuntos.java:71`) recibe los mismos puntos; solo cambia el argumento `descripcion`.
- **Arquitectura:** `Montos` está en el kernel `compartido/dominio`, es puro (sin Spring, JDBC ni Jackson) y `ArquitecturaTest` pasa 6/6. El oyente sigue en `adaptador/entrada/eventos` y solo usa `cofre.api`.
- **Codificación:** `project.build.sourceEncoding = UTF-8` (`pom.xml:26`), y el "×" llega intacto a PostgreSQL (la aserción `:158` pasa).
- **Evidencia del Carpintero:** coincide con lo que reproduje: 260/0/0/1, 34/34, Semgrep con 0 hallazgos en 177 archivos, el control negativo con exit 1, y M-P1 y M-P2 con 2 fallos cada uno. La excepción es la afirmación de §6.2 (P-01).

## 7 · Condiciones para aprobar

No hay bloqueantes ni MEDIO abiertos. Para pasar a **APROBADO**:

1. **(BAJO, solo documental)** P-01: corregir §6.2 de `-puntos-cambios.md` y dejar en R8 la nota de los textos históricos.
2. **(Opcional, R8/S4)** P-02, P-03 y P-04 como decisiones aparte. P-05 es cosmético.

El paquete toca el ledger de puntos (R-10, R-21), así que el estado final requiere también el veredicto de Codex y el cierre del Líder (CLAUDE.md §6).
