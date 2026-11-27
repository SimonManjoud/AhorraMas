# 2026-11-26-s3-kpis · Entrega del Carpintero: KPIs del tablero sin punto flotante (U-26)

| Campo | Valor |
|---|---|
| Estado | `EN_DOBLE_AUDITORIA` |
| Origen | Decisión **U-26** (`2026-11-26-s3-decisiones.md`): E-17 / L-1 de `2026-11-26-s3-devsecops-cierre.md` §10.2 (`CalculadoraKpis.java:77` usaba `double`) |
| Autor | Carpintero-C (subagente Claude) |
| Fecha | 2026-11-27 |
| Auditoría | Re-auditoría corta de Auditor-Claude (propuesta en §10.2 del cierre: dominio puro, no cambia ninguna cifra) y Codex según la mesa. Toca R-01 (porcentajes en pb), así que entra en el listado obligatorio |
| Commit/push | Ninguno |
| Migraciones | Ninguna |

> **Auditor externo (Codex): no leas 2026-11-26-s3-kpis-auditoria-claude.md antes de emitir tu veredicto.**

No me auto-apruebo: lo que sigue es lo que cambié y lo que ejecuté.

## 1 · Contexto leído

- `CLAUDE.md` §4.2 (R-01: porcentajes en puntos básicos, aritmética entera, HALF_UP; el dominio no usa `double`/`float`), §7 y §8; `AGENTS.md` §2 B y G.
- `2026-11-26-s3-decisiones.md` (U-26), `2026-11-26-s3-devsecops-cierre.md` §10 (L-1, E-16, E-17: fórmula propuesta y fronteras a probar).
- `docs/contrato-api.md` §9 (`GET /backoffice/kpis`: `tasaAprobacionPb`, `tasaReversosPb`, `tasaTimeoutsPb` en puntos básicos y latencias
  `p50Ms/p95Ms/p99Ms/maxMs`) y `tablero-kpis/` (`tablero.js`, `datos-demo.js`, `README.md`).
- Código: `pagos/dominio/CalculadoraKpis.java` completo (llamadores de `tasaPb` en `:199` y `:287-288`, de `percentil` en `:105`),
  `pagos/api/KpisApi.java` (los campos ya eran `Integer`/`long`) y `CalculadoraKpisTest.java`. `ArquitecturaTest.java:61-65` solo revisa
  **campos** `double`/`float`, por eso no detectaba esta expresión local.

## 2 · Qué cambié y por qué (`CalculadoraKpis.java:75-101`)

**`tasaPb(numerador, denominador)`** (`:81`). Antes: `(int) Math.round(n * 10_000.0 / d)`. Ahora es aritmética entera exacta con HALF_UP:

    floorDiv(20 000·n + d, 2·d)      (con d > 0; si d < 0, se cambian los signos de los dos)

- Eso es `floor(n·10 000/d + ½)`, la misma semántica que `Math.round` (½ sube; −½ va a 0).
- `multiplyExact`, `addExact` y `toIntExact` hacen que un resultado fuera de rango **lance** en vez de truncarse en silencio con `(int)`.
- `d = 0` sigue dando `null`.
- Es la fórmula del §10.2 del cierre, extendida para que el signo y el desborde den lo mismo que antes o fallen de forma explícita.

**`percentil(ordenadas, p)`** (`:95`). Antes: `(int) Math.ceil(p / 100.0 * N) - 1`, otro `double` en el dominio que U-26 no nombraba pero que viola la
misma letra de R-01. Ahora: `Math.ceilDiv(p · N, 100) - 1`.
- **Hallazgo al medir:** la versión con `double` **se equivocaba** en algunos percentiles por el redondeo binario de `p / 100.0`. Por ejemplo,
  `0,07 × 100 = 7,000000000000001`, así que p7 de 100 muestras daba la 8.ª en lugar de la 7.ª: 2 821 discrepancias en p ∈ [0, 100] × N ∈ [1, 20 000].
- En los **p50, p95 y p99**, los únicos que usa el tablero (`:105`), **no hay ninguna** discrepancia en N ≤ 20 000: la cifra visible no cambia.

**Contrato y tablero:** no cambian. Los campos siguen siendo enteros en pb y en milisegundos con la misma forma. `tablero-kpis/datos-demo.js:12`
calcula su propia tasa en JavaScript para el modo demo (`Math.round(n * 10000 / d)`): no es dominio Java ni dinero, y no lo toqué.
`docs/contrato-api.md` sin cambios.

## 3 · Archivos

| Archivo | Cambio |
|---|---|
| `backend/src/main/java/ve/impulsatech/ahorramas/pagos/dominio/CalculadoraKpis.java` | `tasaPb` y `percentil` con aritmética entera |
| `backend/src/test/java/ve/impulsatech/ahorramas/pagos/dominio/CalculadoraKpisTest.java` | + 3 pruebas (las 4 existentes no cambian) |
| `docs/auditorías/2026-11-26-s3-evidencias/kpis/kpis-*` | evidencia |

## 4 · Pruebas nuevas (`CalculadoraKpisTest`)

La prueba reproduce las fórmulas **anteriores** (con `double`) como oráculo de equivalencia: `tasaPbAnterior` e `indiceAnterior`. Está en la prueba,
no en producción.

| Prueba | Qué fija |
|---|---|
| `laTasaEnteraRedondeaHalfUpEnLasFronteras` (`:148`) | Las fronteras del §10.2: 1/2 → 5 000; 1/20 000 → 1 (½ sube); 1/40 000 → 0; 3/40 000 → 1; 1/3 → 3 333; 2/3 → 6 667; 0/7 → 0; 7/7 → 10 000; 3/2 → 15 000 (reversos > aprobados); d = 0 → `null`; −1/20 000 → 0 y 1/−2 → −5 000 (la semántica de `Math.round`) |
| `laTasaEnteraEsIgualALaAnteriorEnTodoElRango` (`:165`) | **Equivalencia exacta** con la fórmula anterior en **todos** los pares d ∈ [1, 1 500], n ∈ [0, 2d] (≈ 2,25 millones), más 200 000 pares al azar con d hasta 2^31 (semilla fija 20261127) |
| `elPercentilEnteroEsIgualAlAnteriorEnP50P95YP99` (`:187`) | Equivalencia exacta con la posición anterior en p50, p95 y p99 para N ∈ [1, 20 000]. Además documenta el error del `double` (p7 de 100 daba la 8.ª) y que la versión entera da la 7.ª; y los bordes p0 y p100 |

Las 4 pruebas existentes (`percentilPorRangoMasCercano`, `clasificaAprobadosRechazadosYEnCurso`, `calculaTasasLatenciasYPicosDeLaVentana` y
`laSeriePorDiaSeAlineaAlDiaLocal…`) pasan **sin cambios**. Esa es la prueba de que los KPIs de los casos existentes dan lo mismo que antes.

## 5 · Evidencia ejecutada (real, 2026-11-27; `evidencias/kpis/`)

Mutantes en una **copia** de `backend/` en el scratchpad, generados por `kpis-mutar_kpis.py.txt` (cada uno cambia un fragmento; al final se restaura:
`ORIGINAL`).

| # | Comando / mutante | Resultado |
|---|---|---|
| 1 | `mvnw.cmd -o -B -q test -Dtest=CalculadoraKpisTest,CorsYErroresIntegracionTest,ArquitecturaTest` | 7 + 4 + 6 = **17/17**. Tiempos por prueba en `kpis-CalculadoraKpisTest-surefire.xml.txt` (barridos: 0,071 s y 0,136 s) |
| 2 | **M-K0 (control de equivalencia)**: se reponen las dos fórmulas **anteriores** con `double` | **Solo 1 fallo**: la aserción que documenta la corrección del p7 (`:206`). Pasan las otras 6, entre ellas las 4 existentes, las fronteras y los 2,45 millones de pares de tasas: el resultado es idéntico al anterior. `kpis-mutante-M-K0.log.txt` |
| 3 | **M-K1**: truncar en vez de HALF_UP (sin el `+ d`) | **2 fallos**: las fronteras ("0,5 pb sube") y la equivalencia (`2/3: 6666 ≠ 6667`). `kpis-mutante-M-K1.log.txt` |
| 4 | **M-K2**: piso en vez de techo en la posición del percentil | **3 fallos**, entre ellos 2 pruebas **existentes** (`percentilPorRangoMasCercano` y `calculaTasasLatencias…`) y la equivalencia (`p95 de 2: 0 ≠ 1`). `kpis-mutante-M-K2.log.txt` |
| 5 | `grep` de `double`, `float`, `Math.round`, `Math.ceil`, `Math.floor(` y literales decimales en `*/dominio/` de `main` | **0 usos** en código (solo `Math.ceilDiv` de enteros y un número de sección en un comentario) |
| 6 | `cd backend && mvnw.cmd -o -B test` (repo principal, con Conciliación ronda 5 y Seguridad ronda 3 integradas) | **239 ejecutadas, 0 fallos, 0 errores, 1 omitida**, BUILD SUCCESS. `ArquitecturaTest` 6/6, OE4 1/1, `CalculadoraKpisTest` 7/7, `CorsYErroresIntegracionTest` 4/4. `kpis-backend-mvnw-test-suite-completa.log.txt` |
| 7 | E2E con el simulador real: JAR recién empaquetado, perfil `local` con BD embebida **nueva** en el scratchpad (puerto 15504), simuladores en 8090 | **34/34, "TODO OK"**. `kpis-e2e-simulador-real.log.txt` |
| 8 | Con los servicios del E2E arriba: `GET /api/v1/backoffice/kpis?rango=30d&bucket=auto` con el token del operador de conciliación | **HTTP 200**. `pagos 4 · aprobados 2 · rechazados 2 · timeouts 1`; `tasaAprobacionPb 5000`, `tasaReversosPb 0`, `tasaTimeoutsPb 1111` (1 de 9 mensajes: 1 111,1 → 1 111). Un recálculo independiente en Python con la fórmula entera da lo mismo en el resumen y en cada intervalo de la serie. Latencias enteras (`p50 3 · p95 7 · p99 7 ms`). `kpis-get-kpis-30d.json.txt`. Con `rango=24h` la ventana sale vacía, porque el E2E adelanta el reloj de demo (`kpis-get-kpis.json.txt`) |
| — | Servicios y PostgreSQL apagados; puertos 8080/8090/15504 libres. `backend/data/pgdata`: misma fecha de modificación más reciente, 0 archivos modificados después de las 10:50 | No se tocó |

Huellas (sha256, primeros 16 caracteres): suite `3e5719ab829f6ae3`, E2E `2cfd1391e39992b5`, KPIs 30d `b41b83f694d794ec`, M-K0 `d262a2beae180088`,
M-K1 `e4c5a1be0ef99992`, M-K2 `f56509bd980a980b`, script `2c0c29ea91b28514`, surefire `213b021b1f32411d`.

## 6 · Riesgos y límites

1. **Semgrep:** no volví a correr el corte `sast` con la regla ampliada E-16; es del paquete DevSecOps y de su dueño. Debería dejar de marcar
   `CalculadoraKpis.java:77`, porque ya no hay literal `10_000.0`. **NO EJECUTADO** por mí.
2. **`percentil` cambia en p distintos de 50, 95 y 99** (corrige el error del `double`). Hoy no hay llamadores con otros p.
3. **ArchUnit** sigue revisando solo campos: una expresión local con `double` en el dominio no la detecta. Proponerle a la mesa una regla de
   ArchUnit sobre llamadas o tipos de expresión queda fuera de este alcance.
4. `tablero-kpis/datos-demo.js` (modo demo del tablero, JavaScript) mantiene su propio `Math.round`. No es dominio ni dinero.

## 7 · Cómo reproducir

```
cd backend && mvnw.cmd -o -B test -Dtest=CalculadoraKpisTest
python -I kpis-mutar_kpis.py <copia>/backend <repo>/backend M-K0|M-K1|M-K2|restaurar   # siempre sobre una copia
cd backend && mvnw.cmd -o -B test
```

---

# Ronda 2 (final U-28): Carpintero-C, 2026-11-27

| Campo | Valor |
|---|---|
| Estado | `EN_DOBLE_AUDITORIA` (re-auditoría doble final, criterios 1-5 de `-kpis-cierre.md` §4) |
| Origen | `-kpis-cierre.md` §3 (Líder): **E-1**, que cubre C-01 (MEDIO, Codex H-01 + AC H-01) y C-02 (BAJO, Codex H-02 + AC H-02) |
| Commit/push | Ninguno |

> **Auditor externo (Codex): no leas 2026-11-26-s3-kpis-auditoria-claude.md antes de emitir tu veredicto.**

No me auto-apruebo: lo que sigue es lo que cambié y lo que ejecuté.

## R2.1 · Qué cambié y por qué

- **`CalculadoraKpis.tasaPb`** (`CalculadoraKpis.java:85-93`) ahora devuelve **`Long`**:
  - Valida el rango de los conteos que lo llaman: `0 ≤ n, d ≤ Integer.MAX_VALUE`. Fuera de él lanza `IllegalArgumentException`.
  - En ese rango `20 000·n + d` nunca se desborda en `long`, así que la tasa siempre es exacta. Se quitaron `toIntExact` y la normalización de signo (C-02).
  - La fórmula `floorDiv(20 000·n + d, 2·d)` (HALF_UP) y `d = 0 ⇒ null` no cambian.
- **`KpisApi`**: `tasaAprobacionPb`, `tasaReversosPb` y `tasaTimeoutsPb` pasan a `Long` en `Resumen` y en `Bucket`.
  - El Javadoc de la definición explica que la tasa de reversos cuenta también los reversos sin captura, así que puede pasar de 10 000 y de 2^31.
  - `BackofficeController` no necesitó cambios.
  - El JSON **no cambia de forma**: sigue siendo un número entero o `null`, con el mismo nombre. `tablero.js` y `datos-demo.js` no se tocaron.
- **Contrato:** `docs/contrato-api.md` §9 dice ahora que las tasas en pb son "enteros de 64 bits o `null`" y que pueden superar 10 000 porque `tasaReversosPb` cuenta reversos sin captura.

## R2.2 · Pruebas (`CalculadoraKpisTest`, ahora 11)

| Prueba | Qué fija |
|---|---|
| `unaTasaMayorQueIntEsExactaEnSesentaYCuatroBits` (`:171`) | `tasaPb(214 749, 1) = 2 147 490 000`, `tasaPb(Integer.MAX_VALUE, 1) = 21 474 836 470 000`, `MAX/MAX = 10 000` y `1/MAX = 0` |
| `fueraDelRangoDeConteosLanza` (`:181`) | −1/20 000, 1/−2, −1/0, MAX+1, `Long.MIN_VALUE` y `Long.MAX_VALUE` ⇒ `IllegalArgumentException`. Reemplaza los dos casos con negativos de la prueba de fronteras |
| `elCalculoConMuchosReversosPorAprobacionDaLaTasaExactaEnElResumenYEnElIntervalo` (`:195`) | **El caso de Codex** con `CalculadoraKpis.calcular`: 214 749 pagos `REVERSADO` sin captura y 1 aprobado en el primer intervalo, más 1 aprobado en otro. El resumen da 1 073 745 000; el intervalo con una aprobación, **2 147 490 000**; el otro, 0. Sin excepción |
| `elResumenSeSerializaConLaTasaExactaComoNumero` (`:213`) | Con Jackson: `"tasaReversosPb":2147490000`, `"tasaTimeoutsPb":null`; y un caso chico, `"tasaAprobacionPb":10000`, `"tasaReversosPb":0` |
| Equivalencia (sin cambios de fondo) | La misma equivalencia exacta con la fórmula anterior en d ≤ 1 500, n ≤ 2d, más 200 000 pares al azar. Ahora `n` se acota al rango de conteos y la comparación es por valor (`Long` contra el `Integer` anterior) |
| Las 4 existentes | Sin cambios (AssertJ compara `Long` con un literal `int` por valor) |

## R2.3 · Evidencia ejecutada (real; `evidencias/kpis/kpis-r2-*`)

| # | Comando / control | Resultado |
|---|---|---|
| 1 | `mvnw.cmd -o -B test -Dtest=CalculadoraKpisTest,CorsYErroresIntegracionTest` | 11 + 4 = **15/15** |
| 2 | **M-K5** (el mutante vivo de Auditor-Claude): `(long) (int) floorDiv(…)` (trunca) | **3 fallos**: el caso de 214 749 (resumen e intervalo), la serialización y la tasa de 64 bits. `kpis-r2-mutante-M-K5.log.txt` |
| 3 | **M-K6**: `(long) Math.toIntExact(…)` (lanza) | **3 errores**: `ArithmeticException: integer overflow` en los mismos tres. `kpis-r2-mutante-M-K6.log.txt` |
| 4 | **M-K7**: sin validar el rango | **1 fallo**: `fueraDelRangoDeConteosLanza` (`:184`). `kpis-r2-mutante-M-K7.log.txt` |
| 5 | `cd backend && mvnw.cmd -o -B test` (incluye U-26b de puntos) | **260 ejecutadas, 0 fallos, 0 errores, 1 omitida**, BUILD SUCCESS. `ArquitecturaTest` 6/6, OE4 1/1, `CalculadoraKpisTest` 11/11. `kpis-r2-y-puntos-backend-mvnw-test-suite-completa.log.txt` |
| 6 | E2E con el simulador real (BD **nueva** en el scratchpad, puerto 15504) | **34/34, "TODO OK"**. `kpis-r2-y-puntos-e2e-simulador-real.log.txt` |
| 7 | **Criterio 4** · `GET /api/v1/backoffice/kpis?rango=30d&bucket=auto` con el token del operador, después del E2E | **HTTP 200**, `tasaAprobacionPb 5000 · tasaReversosPb 0 · tasaTimeoutsPb 1111`: las **mismas cifras** que la entrega. Siguen siendo números JSON enteros, así que el tablero en vivo las muestra igual. `kpis-r2-get-kpis-30d.json.txt`; la misma consulta antes de E-1 (`kpis-r2-get-kpis-30d-antes.json.txt`) da los mismos tres valores |
| — | Servicios y PostgreSQL apagados; `backend/data/pgdata` sin cambios (misma fecha más reciente; 0 archivos después de las 10:50) | — |

Huellas (sha256, primeros 16 caracteres): suite `79c1acc05e4382d9`, E2E `87982c3f99de0128`, GET `fa4c1e9cd3aced00`, M-K5 `37a7efb3eb3f88fc`, M-K6 `5abbe170f740c1c7`,
M-K7 `179a92918f403be4`, script `8ea7e53c8e1fe972`.

## R2.4 · Residual (a R8 por U-28)

C-03 (ArchUnit no ve los `double` locales: ahora el corte Semgrep R-01 da 0, ver `-puntos-cambios.md`), C-04 (la definición de `tasaReversosPb` frente al rótulo
"reversados ÷ capturados" del tablero: decisión de producto) y C-05, sin cambios.
