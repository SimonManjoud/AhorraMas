# 2026-11-26-s3-puntos · Entrega del Carpintero: texto del bono de racha sin punto flotante (U-26b)

| Campo | Valor |
|---|---|
| Estado | `EN_DOBLE_AUDITORIA` |
| Origen | Decisión **U-26b** (`2026-11-26-s3-decisiones.md`): caso nuevo del corte SAST (DevSecOps ronda 3). `OyentesPuntos.java:36` convertía `multiplicadorX100() / 100.0` a `double` para el texto del bono que queda en el ledger de puntos |
| Autor | Carpintero-C (subagente Claude) |
| Fecha | 2026-11-27 |
| Auditoría | Doble: toca el ledger de puntos (R-10, R-21) |
| Commit/push | Ninguno |
| Migraciones | Ninguna. **Los puntos acreditados no cambian**: solo el texto `descripcion` de las transacciones nuevas |

> **Auditor externo (Codex): no leas 2026-11-26-s3-puntos-auditoria-claude.md antes de emitir tu veredicto.**

No me auto-apruebo: lo que sigue es lo que cambié y lo que ejecuté.

## 1 · Contexto leído

- `CLAUDE.md` §4.2 (R-01), §4.3 (R-10) y §4.9 (formato es-VE de `DESIGN.md`); `AGENTS.md` §2 B y G; `-decisiones.md` U-26 y U-26b.
- Código: `puntos/adaptador/entrada/eventos/OyentesPuntos.java` (completo), `puntos/aplicacion/ServicioPuntos.acreditarDesdeSistema` (el texto llega como
  `descripcion` a `puntos.transaccion_puntos`), `V7__puntos.sql:52-58` (`descripcion VARCHAR(200)`, append-only), `cofre/api/EventosCofre.AporteRegistrado`
  (`int multiplicadorX100`), `V6__cofre_protector.sql:81-90` (`multiplicador_x100 ≥ 100`), `compartido/dominio/Montos.java`,
  `PersistenciaSqlLiteralIntegracionTest` (ya generaba un bono en el tramo ×1,25), `.semgrep/ahorra.yml` (regla `ahorra-r01-dinero-en-punto-flotante`) y
  `scripts/devsecops_local.sh` (imagen fija de Semgrep y comando del corte).
- `grep "Bono de racha"` en el repo (Java, Dart, Python, Markdown): ningún otro consumidor ni prueba dependía del texto anterior.

## 2 · Qué cambié y por qué

- **`Montos.formatearMultiplicador(int x100)`** (`compartido/dominio/Montos.java:38`): aritmética entera con `long`, para que `Math.abs` no desborde con
  `Integer.MIN_VALUE`. Usa coma decimal y siempre dos decimales: 100 ⇒ `×1,00`, 125 ⇒ `×1,25`, 150 ⇒ `×1,50`, 200 ⇒ `×2,00`. El signo "×" es el que usa
  el propio proyecto en sus textos (por ejemplo, "bono ×1,25" en las pruebas).
- **`OyentesPuntos.textoBonoRacha(int)`** (`:41`) arma `"Bono de racha " + Montos.formatearMultiplicador(x100)` y lo usa `alAportar` (`:36`). Antes daba
  `"Bono de racha x1.25"` o `"x2.0"`: punto decimal, no es-VE, y con `double`.
- **No cambian:**
  - los puntos acreditados (`e.bonoRacha()`, calculado en `PuntosPorAporte`, que ya era entero);
  - el concepto `racha`;
  - la clave de idempotencia `aporte:<id>:racha`;
  - las transacciones ya escritas: el ledger es append-only y no se reescribe.
- **Sin `nosemgrep`** ni exclusión de ruta.

## 3 · Archivos

| Archivo | Cambio |
|---|---|
| `backend/src/main/java/ve/impulsatech/ahorramas/compartido/dominio/Montos.java` | `formatearMultiplicador` |
| `backend/src/main/java/ve/impulsatech/ahorramas/puntos/adaptador/entrada/eventos/OyentesPuntos.java` | `textoBonoRacha`, sin `double` |
| `backend/src/test/java/ve/impulsatech/ahorramas/puntos/adaptador/entrada/eventos/TextoBonoRachaTest.java` | **nueva** |
| `backend/src/test/java/ve/impulsatech/ahorramas/PersistenciaSqlLiteralIntegracionTest.java` | + 1 aserción: el texto exacto que queda en el ledger |
| `docs/auditorías/2026-11-26-s3-evidencias/puntos/*` | evidencia |

## 4 · Pruebas

| Prueba | Qué fija |
|---|---|
| `TextoBonoRachaTest.elTextoDelBonoEsExactoParaCadaTramo` | El texto exacto de los tramos: `Bono de racha ×1,00`, `×1,25`, `×1,50` y `×2,00` |
| `TextoBonoRachaTest.elFormatoDelMultiplicadorEsEnteroYEsVe` | `×1,05` (relleno con cero), `×1,10`, `×10,00`, `×0,00`, los extremos de `int` sin desborde, y sin punto decimal |
| `PersistenciaSqlLiteralIntegracionTest.elOrdenPorIdReglaDecideLosPuntosDelPrimerAporteDelDia` (PostgreSQL) | En el escenario real del tramo ×1,25, `puntos.transaccion_puntos.descripcion` de `aporte:<id>:racha` es exactamente `Bono de racha ×1,25`, y los puntos siguen iguales: total 16, base 13, racha 3 |

## 5 · Evidencia ejecutada (real, 2026-11-27; `evidencias/puntos/`)

| # | Comando / control | Resultado |
|---|---|---|
| 1 | `mvnw.cmd -o -B test -Dtest=TextoBonoRachaTest,PersistenciaSqlLiteralIntegracionTest,ArquitecturaTest,CofreProtectorIntegracionTest` | **20/20**. `puntos-pruebas.log.txt` |
| 2 | **M-P1**: vuelve el texto con `double` (`"x" + x100 / 100.0`), en una copia (`puntos-mutar_puntos.py.txt`) | **2 fallos**: la prueba de tramos y la de integración (`:158`, el ledger guarda `x1.25`). `puntos-mutante-M-P1.log.txt` |
| 3 | **M-P2**: sin rellenar los centésimos con cero | **2 fallos** (`×1,5` en lugar de `×1,50`). `puntos-mutante-M-P2.log.txt` |
| 4 | **Corte Semgrep R-01**, con la imagen fija de `scripts/devsecops_local.sh` (`semgrep/semgrep:1.184.0@sha256:cc1b6826…`) y el comando del corte (`--error --severity ERROR --config .semgrep/ahorra.yml backend/src/main mocks/simuladores/src/main`), el repo montado en solo lectura | **0 hallazgos** en 177 archivos (3 reglas), exit 0. Tampoco hay hallazgos en `CalculadoraKpis` (U-26). `puntos-semgrep-corte.json.txt`, `puntos-semgrep-corte.stderr.txt` |
| 5 | **Control negativo del corte**: la misma imagen y regla sobre una copia con M-P1 | **exit 1**, `ahorra-r01-dinero-en-punto-flotante` en `OyentesPuntos.java:42`. La regla sí ve el caso, así que el 0 del punto 4 es real. `puntos-semgrep-control-M-P1.json.txt` |
| 6 | `cd backend && mvnw.cmd -o -B test` | **260 ejecutadas, 0 fallos, 0 errores, 1 omitida**, BUILD SUCCESS. `ArquitecturaTest` 6/6, OE4 1/1, `CofreProtectorIntegracionTest` 6/6, `PersistenciaSqlLiteralIntegracionTest` 6/6. `kpis-r2-y-puntos-backend-mvnw-test-suite-completa.log.txt` |
| 7 | E2E con el simulador real (BD nueva en el scratchpad) | **34/34**, con `+12 pts` en el aporte y `48 pts` acumulados: las mismas cifras que en las corridas anteriores de hoy. `kpis-r2-y-puntos-e2e-simulador-real.log.txt` |
| — | `backend/data/pgdata` | Sin cambios (misma fecha más reciente; 0 archivos después de las 10:50) |

Huellas (sha256, primeros 16 caracteres): pruebas `2cd38a752b3f9498`, suite `79c1acc05e4382d9`, E2E `87982c3f99de0128`, Semgrep `d1c6b05bf5a7104c`, control
`660b9447238e3119`, M-P1 `ca7aa5bdab888ef4`, M-P2 `9bf55a20ce6a8174`, script `6e3c19519bd6e223`.

## 6 · Riesgos y límites

1. Las transacciones de bono de racha escritas antes de este cambio conservan su texto viejo (`x1.25`): el ledger es inmutable (R-10). Una vista que las
   muestre tendrá los dos formatos.
2. ~~La app Flutter y `FakeApi` no muestran este texto (verificado con `grep`); si lo mostraran en el futuro, ya viene en es-VE.~~
   **Corrección de texto (cierre del Líder, P-01):** la app **sí** muestra este texto: el historial de puntos pinta `m.descripcion`
   (`mobile/ahorra_mas_app/lib/features/puntos/presentation/puntos_screen.dart:138`, `TextoEnfasis(m.descripcion ?? m.concepto)`). Por eso, en el historial
   de la app conviven las filas viejas inmutables (`x1.25`, `x2.0`; R-10, no se reescriben) con las nuevas en es-VE (`×1,25`). Es una consecuencia
   aceptada del ledger inmutable y queda declarada en R8 (`2026-11-26-s3-stride-owasp.md`, riesgos residuales). Sin cambio de código.
3. El corte Semgrep lo ejecuté yo con Docker. La corrida "oficial" de la Ola 3 (`scripts/devsecops_local.sh` completo) es del dueño de DevSecOps.

## 7 · Cómo reproducir

```
cd backend && mvnw.cmd -o -B test -Dtest=TextoBonoRachaTest,PersistenciaSqlLiteralIntegracionTest
python -I puntos-mutar_puntos.py <copia>/backend <repo>/backend M-P1|M-P2|restaurar   # siempre sobre una copia
docker run --rm -v <repo>:/src:ro -w /src semgrep/semgrep:1.184.0@sha256:cc1b68266f267878b39739373ea9985b9a78e5d64497dd875c8de100b22695ed \
  semgrep scan --metrics=off --disable-version-check --no-git-ignore --error --severity ERROR --config .semgrep/ahorra.yml backend/src/main mocks/simuladores/src/main
```
