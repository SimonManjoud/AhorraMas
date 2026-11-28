# 2026-11-26-s3-kpis · Auditoría interna (Auditor-Claude): KPIs del tablero sin punto flotante (U-26)

| Campo | Valor |
|---|---|
| Tema | U-26 / E-17 / L-1: `tasaPb` y `percentil` de `CalculadoraKpis` con aritmética entera (R-01) |
| Fecha | 2026-11-27 |
| Auditor | Auditor-Claude (subagente interno, independiente del Carpintero) |
| **Veredicto** | **APROBADO CON OBSERVACIONES** (0 CRÍTICO · 0 ALTO · 0 MEDIO · 1 BAJO · 5 INFO) |
| Independencia | No leí `2026-11-26-s3-kpis-auditoria-codex.md` antes de emitir este veredicto |
| Código editado | Ninguno. Todo se ejecutó en una copia aislada en el scratchpad; sin commit ni push |

## 1 · Alcance revisado

- **Diff:** `backend/src/main/java/ve/impulsatech/ahorramas/pagos/dominio/CalculadoraKpis.java:75-101`. Cambian `tasaPb` (`:81-87`) y `percentil` (`:95-101`).
- **Pruebas:** `backend/src/test/java/ve/impulsatech/ahorramas/pagos/dominio/CalculadoraKpisTest.java`. Hay 3 pruebas nuevas (`:148`, `:165`, `:187`), y las 4 existentes (`:33`, `:44`, `:53`, `:121`) no cambian.
- **Consumidores:**
  - `pagos/aplicacion/ServicioKpis.java`, `pagos/adaptador/salida/persistencia/PersistenciaKpisJdbc.java` y `pagos/api/KpisApi.java`: sin diff.
  - Llamadores de `tasaPb`, solo en `CalculadoraKpis.java:199` y `:287-288`. Llamadores de `percentil`, solo en `:105`, con p = 50/95/99.
- **Contrato:** `docs/contrato-api.md` §KPIs (`:338-345`). El archivo tiene diff de otros ciclos, en `:215-331`; la sección de KPIs no cambia.
- **Tablero:** `tablero-kpis/tablero.js` y `tablero-kpis/datos-demo.js` no tienen diff. El diff de `tablero-kpis/README.md` (CORS de 8070) pertenece al ciclo de Seguridad, no a este paquete.

## 2 · Contexto leído

- `CLAUDE.md`: §4.2 (R-01, aritmética entera y HALF_UP), §6 y §8.
- `AGENTS.md`: §2 (checklist A–H) y §3 (formato).
- `README.md` (hojeado), `docs/arquitectura.md` (R-01) y `docs/contrato-api.md` §KPIs.
- `docs/auditorías/2026-11-26-s3-decisiones.md:93` (U-26) y `docs/auditorías/2026-11-26-s3-devsecops-cierre.md` §10.2 (`:273-293`: L-1, E-17 y las fronteras pedidas).
- La entrega `docs/auditorías/2026-11-26-s3-kpis-cambios.md` y sus evidencias en `2026-11-26-s3-evidencias/kpis/`.
- Código: `CalculadoraKpis.java` completo, `CalculadoraKpisTest.java`, `ServicioKpis.java` y `EstadoPago.java:17-27`.
- También `ArquitecturaTest.java:59-65`, `scripts/prueba_e2e.py` (argumentos `--nucleo`/`--simuladores`) y `application.yml` (perfil `local`).

## 3 · Evidencia ejecutada (real)

Todo se ejecutó sobre la copia aislada `…\scratchpad\snap-kpis-auditor-claude\`. Antes de empezar comprobé que la copia es idéntica al repo: SHA-256 igual en `CalculadoraKpis.java` (`F7ED48C291AD…`), `CalculadoraKpisTest.java` (`9C9C9424D1C3…`), `SeguridadConfig.java` y `pom.xml`. Los registros quedaron en `…\scratchpad\audk\`.

| # | Comando | Resultado real |
|---|---|---|
| 1 | `cd backend && mvnw.cmd -o -B test` (suite completa) | **239 ejecutadas, 0 fallos, 0 errores, 1 omitida · BUILD SUCCESS**. Incluye `ArquitecturaTest` y OE4. Aviso de Surefire "kill self fork JVM… 30 seconds after System.exit(0)": ver H-05 |
| 2 | `java VerificaKpis.java`: verificación propia con oráculo exacto `BigDecimal`/`BigInteger` y copia literal de las fórmulas nueva y anterior | Detalle en las tres filas siguientes |
| 2a | `tasaPb` frente a HALF_UP exacto | **0 fallos en 7 020 000 pares**: barrido d ∈ [1, 2 000] con n ∈ [0, 3d]; 1 000 000 de pares al azar con d hasta ~2^34; **15 000 fronteras exactas k + ½** (d = 20 000·m, n = (2k+1)·m). **0 discrepancias** con la fórmula anterior |
| 2b | Desborde | `tasaPb(Long.MAX_VALUE, 1)`, `(1, Long.MIN_VALUE)` y `(Long.MIN_VALUE, −1)` lanzan `ArithmeticException` (long overflow). `tasaPb(300 000, 1)` lanza `ArithmeticException` (integer overflow); **la fórmula anterior devolvía −1 294 967 296 en silencio**. `d = 0` → `null`. El máximo con conteos `int` del tablero es `tasaPb(Integer.MAX_VALUE, Integer.MAX_VALUE)` = 10 000 |
| 2c | `percentil` frente al rango más cercano exacto | **0 fallos** en p ∈ [0, 100] × N ∈ [1, 20 000]. La fórmula anterior fallaba en **2 821 casos**, la misma cifra que declara el Carpintero, y **0 de ellos en p50/p95/p99**. Extendí el barrido de p50/p95/p99 a **N ∈ [20 001, 5 000 000]: 0 discrepancias**. p7 de 100: anterior → 8.ª muestra (`7/100.0*100 = 7.000000000000001`), nueva → 7.ª. Los p < 0 y p > 100 se acotan |
| 3 | Mutantes con `mutar.py` sobre la copia, `-Dtest=CalculadoraKpisTest` | Detalle en las cinco filas siguientes |
| 3a | **M-K1**: truncar, sin `+ d` | **Muerto**: 2 fallos (`:150` "0,5 pb sube"; `:170` `2/3: 6666 ≠ 6667`) |
| 3b | **M-K2**: `floorDiv` en lugar de `ceilDiv` en el percentil | **Muerto**: 3 fallos, entre ellos 2 pruebas existentes (`:36`, `:86`) y `:197` (`p95 de 2: 0 ≠ 1`) |
| 3c | **M-K3** (propio): HALF_DOWN en la frontera (`+ d − 1`) | **Muerto**: 2 fallos (`:150`; `:170` `1/32: 312 ≠ 313`) |
| 3d | **M-K4** (propio): percentil sin `− 1` | **Muerto**: 3 fallos (`:35`, `:87`, `:197` `p50 de 2: 1 ≠ 0`) |
| 3e | **M-K5** (propio): `Math.toIntExact` → cast `(int)` silencioso | **SOBREVIVE**: 7/7 en verde. Ver H-01 |
| 3f | Restauración de la copia | Hash `F7ED48C291AD`, igual al original |
| 4 | `mvnw -DskipTests package` (núcleo y simuladores, en la copia) | Simuladores en **18090**; núcleo en **18080**, perfil `local`, PostgreSQL embebido **nuevo** en el puerto 15599 y `pgdata` en el scratchpad. URLs de simuladores y de núcleo apuntadas a 18090/18080 |
| 5 | `python -I scripts/prueba_e2e.py --nucleo http://localhost:18080 --simuladores http://localhost:18090` | **34/34 [OK], "TODO OK"**, exit 0 |
| 6 | `kpis_endpoint.py`: login del operador de conciliación, `GET /api/v1/backoffice/kpis?rango=30d\|24h&bucket=auto` y recálculo independiente con `Fraction` (HALF_UP exacto, sin float) | Detalle en las tres filas siguientes |
| 6a | `rango=30d` | **HTTP 200**: pagos 4 · aprobados 2 · rechazados 2 · reversados 0 · timeouts 1 de 9 mensajes. `tasaAprobacionPb 5000`, `tasaReversosPb 0`, `tasaTimeoutsPb 1111`. Latencia del suiche p50/p95/p99 = 3/7/7 ms; extremo a extremo p95 = 4 028 ms. 31 intervalos. **0 diferencias** con el recálculo en el resumen y en cada intervalo |
| 6b | `rango=24h` | **HTTP 200**, ventana vacía porque el E2E adelanta el reloj de demo. Las tres tasas son `null`, es decir, **d = 0 → null** de punta a punta |
| 6c | Forma de la respuesta | Las tasas y latencias salen como enteros JSON y las claves del resumen coinciden con el contrato. Las cifras coinciden con las que declara el Carpintero en `cambios.md` §5, fila 8 |
| 7 | Limpieza | Procesos detenidos (`taskkill /T` y el `postgres.exe` de la copia). Ningún proceso escucha en 18080/18090/15599. No se usaron los puertos 8080/8090. El cambio más reciente en `backend/data/` es de las 10:46:07: no se tocó |
| — | Semgrep (corte `sast` con la regla E-16) | **NO EJECUTADO**: es del paquete DevSecOps y queda fuera de este alcance. Por inspección, `CalculadoraKpis.java` ya no tiene literales `10_000.0` ni `double`. La revisión con `grep` de `double`/`float`/`Math.round`/`Math.ceil(`/`Math.floor(` en `*/dominio/**` de `main` da **0 usos en código**; solo aparecen comentarios y la cadena de formato de `Montos.java:36`, que formatea un `BigDecimal` |
| — | Flutter y `mocks/simuladores` `mvnw test` | **NO EJECUTADO**: el cambio no toca la app ni los simuladores |

## 4 · Tabla de hallazgos

| ID | Severidad | Archivo:línea | Regla | Resumen |
|---|---|---|---|---|
| H-01 | BAJO | `CalculadoraKpisTest.java` (falta) / `CalculadoraKpis.java:79,86` | AGENTS §2 G | Ninguna prueba fija que el desborde **lance**: el mutante M-K5 sobrevive |
| H-02 | INFO | `CalculadoraKpis.java:84-86` | R-01 (HALF_UP) | Con negativos se comporta como `Math.round` (½ hacia +∞), no como `RoundingMode.HALF_UP` (½ lejos de 0). No se alcanza con conteos |
| H-03 | INFO | `ArquitecturaTest.java:59-65` | R-01 / AGENTS §2 A | La guarda de ArchUnit solo revisa **campos**: una expresión local con `double` en el dominio volvería a pasar sin que nada la detecte |
| H-04 | INFO (preexistente) | `CalculadoraKpis.java:34,68,123-124` | Coherencia de la definición de KPI | `tasaReversosPb` cuenta en el numerador los REVERSADO **sin captura**, pero el denominador (aprobados) los excluye |
| H-05 | INFO (preexistente) | Surefire, suite completa | — | Aviso "kill self fork JVM" tras `System.exit(0)`; también aparece en el log del Carpintero |
| H-06 | INFO | `tablero-kpis/datos-demo.js:12`, `tablero-kpis/README.md` | — | Confirmación: el JS del modo demo conserva `Math.round` (no es dominio Java ni dinero) y el diff del README es de otro ciclo |

## 5 · Detalle por hallazgo

**H-01 · BAJO · Falta la prueba del desborde.**

- **Qué pasa:** el Javadoc (`:79`) promete "Un resultado fuera de `int` lanza en lugar de truncar", y `cambios.md` §2 lo presenta como mejora. Sin embargo, ninguna prueba lo fija: el mutante M-K5, que cambia `Math.toIntExact(...)` por `(int)(...)`, pasa 7/7.
- **Riesgo:** una refactorización futura puede volver al truncado silencioso sin que nada falle. Comprobé que, con la fórmula anterior, `tasaPb(300 000, 1)` devolvía −1 294 967 296.
- **Reproducción:** `python -I mutar.py <copia>/CalculadoraKpis.java M-K5` y luego `mvnw -o -B test -Dtest=CalculadoraKpisTest` → BUILD SUCCESS.
- **Recomendación y prueba sugerida:** añadir a `laTasaEnteraRedondeaHalfUpEnLasFronteras`:
  - `assertThatThrownBy(() -> CalculadoraKpis.tasaPb(300_000, 1)).isInstanceOf(ArithmeticException.class)`;
  - `assertThatThrownBy(() -> CalculadoraKpis.tasaPb(Long.MAX_VALUE, 1)).isInstanceOf(ArithmeticException.class)`.
- **Bloqueo:** no bloquea, porque con conteos `int` y la relación del tablero hace falta numerador/denominador > 214 748 (ver H-04).

**H-02 · INFO · Semántica de redondeo con negativos.**

- **Qué pasa:** `floorDiv(20 000·n + d, 2·d)` es `floor(x + ½)`, es decir, ½ hacia +∞. Coincide con `RoundingMode.HALF_UP` para x ≥ 0, pero no para x < 0. Por ejemplo, `tasaPb(−1, 20 000)` = 0, mientras que `BigDecimal` con HALF_UP daría −1.
- **Por qué está bien así:** es exactamente la semántica de la versión anterior, que es lo que pedía U-26 ("los KPIs dan lo mismo"). La prueba `:159` lo fija de forma explícita, y los conteos nunca son negativos.
- **Recomendación opcional:** precisar en el Javadoc "HALF_UP para n/d ≥ 0; con negativos, semántica de `Math.round`", o rechazar los negativos con una precondición. No requiere cambio.

**H-03 · INFO · Sin guarda automática para `double` local en el dominio.**

- **Qué pasa:** `elDominioNuncaUsaPuntoFlotanteParaMontos` (`ArquitecturaTest.java:60-65`) usa `noFields()`. Por eso la violación original de L-1 pasó, y una nueva tampoco fallaría. El Carpintero ya lo declaró (riesgo 3).
- **Recomendación para la mesa, fuera de este alcance:** una regla de ArchUnit `noClasses().that().resideInAPackage("..dominio..").should().callMethod(Math.class, "round", double.class)` (más `ceil`/`floor`), o confiar en la regla Semgrep E-16 del corte `sast`.
- **Prueba sugerida:** la misma regla de ArchUnit, con un control negativo.

**H-04 · INFO · Preexistente, no lo introduce este diff: definición de `tasaReversosPb`.**

- **Qué pasa:**
  - `EstadoPago.java:22` permite `AUTORIZADO → REVERSADO`, con lo que `captura` queda en `null`.
  - Ese pago cuenta como **rechazado** (`:68`) y a la vez suma en `reversados` (`:123-124`).
  - El denominador de `tasaPb(reversados, aprobados)` (`:199`, `:288`) no lo incluye.
  - El Javadoc (`:34`) dice "solo puede reversarse lo que se capturó", y el tablero lo rotula "reversados ÷ capturados" (`tablero.js:161`).
- **Efecto:** con reversos de autorización la tasa puede superar el 100 %; la prueba `:157` acepta 3/2 → 15 000. En el extremo, el numerador también puede crecer sin que crezca el denominador, que es el único camino hacia el desborde de H-01.
- **Recomendación (ticket aparte):** contar en `reversados` solo los REVERSADO con captura para la tasa, o renombrar la definición en el Javadoc, el contrato y el tablero.
- **Por qué no se corrige aquí:** cambiaría cifras visibles y U-26 exige que no cambien.

**H-05 · INFO · Aviso de Surefire.**

- **Qué pasa:** el fork de Surefire tarda más de 30 s en terminar tras `System.exit(0)`, probablemente por los hilos del PostgreSQL embebido.
- **Por qué no bloquea:** la suite termina en BUILD SUCCESS y el aviso también aparece en `kpis-backend-mvnw-test-suite-completa.log.txt`. Es preexistente y no tiene que ver con U-26.

**H-06 · INFO · Confirmaciones de alcance.**

- `datos-demo.js:12` sigue con `Math.round(n*10000/d)`: es JavaScript del modo demo, ni dominio Java ni dinero, y R-01 sobre el dominio Java no lo alcanza. Para N ≤ ~10^11 da el mismo resultado; es el argumento de `devsecops-cierre.md:281-285`.
- El diff de `tablero-kpis/README.md` (orígenes CORS 8070) es del ciclo de Seguridad y no forma parte de este paquete.

## 6 · Lo que está bien

- **Corrección matemática:**
  - `floorDiv(20 000·n + d, 2·d)` = ⌊10 000·n/d + ½⌋ con d > 0: es HALF_UP exacto para n ≥ 0.
  - El signo se normaliza bien; `d = 0` → `null`; todo desborde lanza, incluido `Long.MIN_VALUE` vía `multiplyExact(2, MIN)`/`negateExact`. Verificado con 7 millones de pares y 15 000 fronteras exactas.
- **Percentil:**
  - `ceilDiv(p·N, 100) − 1` es el rango más cercano exacto.
  - `(long) p · N` no puede desbordar con `int × int`, y el acotado a [0, N−1] cubre p fuera de rango.
  - La diferencia en p7 es una **corrección real**: el `double` daba 7,000000000000001 → techo 8. No es una regresión.
  - En p50 (0,5 exacto), p95 y p99, el error relativo de `0.95`/`0.99` en `double` (≈4,7·10⁻¹⁷ y ≈9·10⁻¹⁸) es menor que medio ulp relativo (≥ 5,55·10⁻¹⁷), así que el producto vuelve siempre al entero exacto. Por eso la equivalencia vale para todo N y no solo para N ≤ 20 000; lo confirmé empíricamente hasta N = 5·10⁶.
- **Equivalencia de KPIs visibles:** las 4 pruebas previas no cambian y pasan. Los mutantes M-K0 del Carpintero, M-K1…M-K4 propios y M-K1/M-K2 repetidos mueren. El endpoint real da las mismas cifras que el recálculo exacto. El TPS se calcula en el tablero (pagos ÷ segundos) y los picos son conteos: no se ven afectados.
- **Arquitectura:** el dominio sigue puro (solo `java.lang.Math` entero), no cambia la firma pública (`Integer tasaPb(long, long)`, `long percentil(long[], int)`) y `ArquitecturaTest` pasa 6/6 dentro de la suite.
- **Contrato y tablero:** sin cambios de forma; los campos siguen siendo enteros en pb y en ms.
- **Evidencia:** la de `cambios.md` coincide con lo que reproduje: 239/0/0/1, 34/34, las cifras del endpoint, los 2 821 casos y los fallos de M-K1/M-K2.

## 7 · Condiciones para aprobar

No hay bloqueantes ni MEDIO abiertos. Para pasar de **APROBADO CON OBSERVACIONES** a **APROBADO**, falta:

1. **(Recomendado, BAJO)** Cerrar H-01 con las dos aserciones `assertThatThrownBy(... ArithmeticException)` propuestas. Es un cambio solo de prueba y no altera producción.
2. **(Opcional)** H-02: una línea en el Javadoc.
3. **(Opcional)** H-03 y H-04 como tickets aparte para la mesa: la regla de ArchUnit para llamadas con `double` en el dominio y la definición de `tasaReversosPb`.
4. Que el corte `sast` de DevSecOps confirme que la regla E-16 ya no marca `CalculadoraKpis.java`. Aquí queda **NO EJECUTADO**.

Por CLAUDE.md §6, este paquete toca R-01, así que el estado final requiere también el veredicto de Codex y el cierre del Líder.

---

# Ronda 2 (final U-28): re-auditoría de E-1 · Auditor-Claude, 2026-11-27

| Campo | Valor |
|---|---|
| Alcance | E-1 de `2026-11-26-s3-kpis-cierre.md` §3 (C-01 MEDIO + C-02 BAJO) y los 5 criterios del §4; entrega "Ronda 2 (final U-28)" de `2026-11-26-s3-kpis-cambios.md` |
| **Veredicto Ronda 2** | **APROBADO CON OBSERVACIONES** (0 CRÍTICO · 0 ALTO · 0 MEDIO · 0 BAJO · 2 INFO). Se cumplen los 5 criterios del cierre §4 |
| Independencia | No leí la parte nueva (Ronda 2) de `2026-11-26-s3-kpis-auditoria-codex.md` ni `2026-11-26-s3-puntos-auditoria-codex.md` antes de emitir este veredicto |
| Código editado | Ninguno. Todo se ejecutó en la copia aislada `…\scratchpad\snap-lote-auditor-claude\`, con registros en `…\scratchpad\audl\`. Sin commit ni push |

## R2.1 · Contexto leído

- `CLAUDE.md` §4.2, §4.3, §4.9, §6 y §8; `AGENTS.md` §2-§3.
- `docs/arquitectura.md` (R-01, R-10, R-21) y `docs/contrato-api.md` §9 (`:338-346`).
- `2026-11-26-s3-decisiones.md` (U-26, U-26b, U-28), `2026-11-26-s3-kpis-cierre.md` completo y la Ronda 2 de `-kpis-cambios.md`.
- Código real. La copia es idéntica al repo: verifiqué el SHA-256 archivo por archivo.
  - `CalculadoraKpis.java`: `:75-93`, y los llamadores en `:204` y `:292-293`.
  - `KpisApi.java` (`:27-55`), `CalculadoraKpisTest.java` (`:153-245`) y `BackofficeController.java`.
  - `tablero-kpis/tablero.js` (`:127-239`) y `datos-demo.js`.

## R2.2 · Evidencia ejecutada (real)

| # | Comando | Resultado |
|---|---|---|
| 1 | **Criterio 1** · `cd backend && mvnw.cmd -o -B test` (suite completa, en la copia) | **260 ejecutadas, 0 fallos, 0 errores, 1 omitida · BUILD SUCCESS** (`suite.log`, `c21ba7d1d1a22e36`). `ArquitecturaTest` 6/6, `Oe4ConciliacionIntegracionTest` 1/1 y `CalculadoraKpisTest` **11/11**. Sigue el aviso de Surefire "kill self fork JVM" (H-05, preexistente) |
| 2 | **Criterio 2** · la sonda de Codex | La cubre `elCalculoConMuchosReversosPorAprobacionDaLaTasaExactaEnElResumenYEnElIntervalo` (`CalculadoraKpisTest.java:195`), que pasa en la suite. Caso: 214 749 `REVERSADO` sin captura y 1 aprobado en el intervalo 1, más otro aprobado en el intervalo 2. Resultado: resumen **1 073 745 000**, intervalo 1 **2 147 490 000** e intervalo 2 **0**, sin excepción. M-K5 y M-K6 (fila 3) lo confirman: el mismo caso da negativo o lanza si se vuelve a 32 bits |
| 3 | **Criterio 3** · mutantes propios con `mutar_lote.py` sobre la copia, `-Dtest=CalculadoraKpisTest` | Los 5 mueren; detalle en la tabla siguiente. Verifiqué la restauración por hash (`mutantes.txt`, `24770eaf006681a9`) |
| 4 | **Criterio 4** · JAR recién empaquetado. Simuladores en **18090**; núcleo en **18080**, perfil `local`, con PostgreSQL embebido **nuevo** en 15599 y `pgdata` en el scratchpad. `python -I scripts/prueba_e2e.py --nucleo http://localhost:18080 --simuladores http://localhost:18090` | **34/34 [OK], "TODO OK"**, exit 0 (`e2e.log`, `90d09a4d3e641599`) |
| 5 | Con los servicios del E2E arriba: login del operador de conciliación, `GET /api/v1/backoffice/kpis?rango=30d&bucket=auto` y `rango=24h`, con recálculo independiente en Python (`Fraction`, HALF_UP exacto, sin float) | Detalle en la tabla de abajo (`kpis_endpoint.log`, `3c88c86380ab1b9a`) |
| 6 | **Criterio 5** · lectura del contrato y de los Javadoc | `docs/contrato-api.md:343-345` ("enteros de 64 bits o `null`; pueden superar 10 000…"), `KpisApi.java:33-34` y `CalculadoraKpis.java:79-83` coinciden con el código: `Long`, rango `0…Integer.MAX_VALUE`, `IllegalArgumentException` y `d = 0 ⇒ null` |
| 7 | Semgrep R-01, con la imagen fija de `scripts/devsecops_local.sh` | **0 hallazgos** en 177 archivos; `CalculadoraKpis.java` ya no aparece. Control negativo: la fórmula anterior con `double` en `tasaPb` da exit 1 en `CalculadoraKpis.java:92`. Detalle en `2026-11-26-s3-puntos-auditoria-claude.md` §3 |
| 8 | Limpieza | Detuve los procesos de la copia con `taskkill /T`: núcleo, simuladores y el `postgres.exe` de `audl\run`. Nada escucha en 18080/18090/15599 y **no usé 8080/8090**. `backend/data/pgdata` sigue con su última modificación a las 10:46:07: no se tocó |
| — | Flutter y `mocks/simuladores mvnw test` | **NO EJECUTADO**: E-1 no toca la app ni los simuladores, y el JSON no cambia de forma |

Detalle de los mutantes (fila 3):

| Mutante | Cambio | Resultado |
|---|---|---|
| **M-K5** | `(long)(int) floorDiv(…)` | **Muerto**: 3 fallos (`expected 2147490000L but was -2147477296L`). **Mi M-K5 de la ronda 1 (H-01) ya no sobrevive** |
| **M-K6** | `(long) toIntExact(…)` | Muerto: 3 errores `ArithmeticException` |
| **M-K7** | Sin validar el rango | Muerto: 1 fallo (`fueraDelRangoDeConteosLanza`) |
| **M-K8** (propio) | Solo la cota inferior | Muerto: `MAX+1` y `Long.MAX_VALUE` no lanzan |
| **M-K9** (propio) | Solo la cota superior | Muerto: `−1/20 000` no lanza |

Detalle del GET (fila 5):

- **`rango=30d`:** HTTP 200 con pagos 4 · aprobados 2 · rechazados 2 · reversados 0 · timeouts 1.
  - **`tasaAprobacionPb 5000`, `tasaReversosPb 0`, `tasaTimeoutsPb 1111`**: las mismas cifras de la entrega y de mi ronda 1.
  - **0 diferencias** con el recálculo, en el resumen y en los 31 intervalos.
  - Las tasas siguen siendo **enteros JSON** (tipo `int` al deserializar) y las 19 claves del resumen no cambian.
- **`rango=24h`:** HTTP 200 con las tasas en `null` (d = 0).

## R2.3 · Tabla de hallazgos (Ronda 2)

| ID | Severidad | Archivo:línea | Regla | Resumen |
|---|---|---|---|---|
| R2-01 | INFO | `CalculadoraKpis.java:204`, `:292` | R-01 / robustez | `aprobados + rechazados` se suma en `int` antes de llegar a `tasaPb` |
| R2-02 | INFO | `CalculadoraKpisTest.java:213-226` | AGENTS §2 G | La prueba de serialización usa un `JsonMapper` sin configurar, no el de Spring |

## R2.4 · Detalle por hallazgo

**R2-01 · INFO · Suma en `int` antes de `tasaPb`.**

- **Qué pasa:** con más de 2^31 pagos terminales, la suma daría negativo. Ahora eso lanza `IllegalArgumentException` (500), en lugar de mostrar un número falso.
- **Escenario:** inalcanzable. Haría falta tener en memoria más de 2 147 millones de objetos `Pago`, un volumen imposible para la ventana máxima de 92 días del prototipo.
- **Recomendación opcional:** `tasaPb(aprobados, (long) aprobados + rechazados)` en los dos llamadores.
- **Prueba sugerida:** ninguna obligatoria, porque el caso no se puede construir en memoria. No requiere acción en U-28.

**R2-02 · INFO · Serialización probada fuera del contexto de Spring.**

- **Qué pasa:** el GET real (fila 5) confirma la forma del JSON con cifras chicas; la cifra grande solo se ve en la prueba, que usa un `JsonMapper` sin configurar.
- **Por qué el riesgo es nulo:** Jackson serializa `Long` como número por defecto, y nada lo cambia en `backend/src` (`WRITE_NUMBERS_AS_STRINGS`, `ToStringSerializer` o `NumberSerializer`: 0 usos).
- **Tablero:** `tablero.js` divide un `Number` de JS. El máximo posible, 21 474 836 470 000, es menor que 2^53, así que se representa exacto.
- **Recomendación opcional:** una prueba `@WebMvcTest` o de integración que sirva un `Resumen` con `tasaReversosPb = 2 147 490 000` por el `ObjectMapper` del contexto. No requiere acción en U-28.

## R2.5 · Estado de los hallazgos de la ronda 1

| ID ronda 1 | Estado |
|---|---|
| H-01 (BAJO, M-K5 vivo) | **CERRADO**: M-K5 muere con 3 fallos y M-K6 con 3 errores |
| H-02 (INFO, desempate con negativos) | **CERRADO**: los negativos ya no se aceptan (`fueraDelRangoDeConteosLanza`; M-K9 muere) |
| H-03, H-04, H-05, H-06 | Sin cambios. Pasan a R8 según `-kpis-cierre.md` §5 (C-03, C-04, C-05). H-03 se complementa en `-puntos-auditoria-claude.md` P-03: Semgrep tampoco ve un `double` intermedio sin sufijo |

## R2.6 · Lo que está bien

- `tasaPb` devuelve un `Long` exacto. Con `0 ≤ n, d ≤ 2^31−1`, `20 000·n + d ≤ 4,3·10^13` y `2·d ≤ 4,3·10^9`, lejos de `Long.MAX_VALUE`, así que no hace falta `multiplyExact`.
- La fórmula HALF_UP no cambió: las fronteras y la equivalencia con la versión anterior (unos 2,45 millones de pares) siguen en verde.
- El JSON no cambió de forma, el tablero no se tocó y las cifras del GET son idénticas antes y después de E-1.
- El contrato §9 y los dos Javadoc dicen lo mismo que el código.

## R2.7 · Condiciones para aprobar

- **Este paquete no tiene condiciones pendientes:** los criterios 1 a 5 del cierre §4 se cumplen con evidencia propia.
- Por U-28, R2-01 y R2-02 (INFO) se pueden documentar en R8 sin otra ronda.
- Para el estado final faltan el veredicto de Codex (Ronda 2) y el cierre del Líder (CLAUDE.md §6).
