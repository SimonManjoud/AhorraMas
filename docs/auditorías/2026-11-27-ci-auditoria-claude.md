# 2026-11-27-ci · Auditoría interna (Auditor-Claude)

**Tema:** fallo de GitHub Actions en `s3-entrega` (commit b36bd99): barrido de PAN de `SinPanIntegracionTest` en Linux y `chmod` del job DAST.
**Fecha:** 2026-11-27
**Copia auditada:** `C:\dev\Fintech-s3fix` (git worktree, rama `s3-entrega`, base b36bd99), diff sin commit.
**Independencia:** no leí `2026-11-27-ci-auditoria-codex.md` antes de emitir este veredicto.
**Veredicto:** **APROBADO CON OBSERVACIONES** (0 CRÍTICO, 0 ALTO, 0 MEDIO, 1 BAJO, 5 INFO).

---

## 1. Alcance revisado

`git -C C:/dev/Fintech-s3fix status` y `git diff`: 3 archivos modificados y 3 artefactos nuevos en `docs/auditorías/`.

| Archivo | Diff |
|---|---|
| `backend/src/test/java/ve/impulsatech/ahorramas/SinPanIntegracionTest.java` | +1 prueba (15 → 16 `@Test`), máscara de fechas-hora ISO, `Hallazgo` por valor, comparación `nuevos(después, antes)` |
| `backend/src/test/java/ve/impulsatech/ahorramas/pagos/dominio/DetectorPanTest.java` | +1 prueba de regresión del detector de producción |
| `.github/workflows/devsecops.yml` | 2 líneas de `chmod` del job `dast` |

No cambió código de producción, migraciones, contratos, simuladores ni la app. Lo verifiqué con `diff -rq` entre `git archive b36bd99` y el worktree: solo difieren los 2 archivos de test. No hay restos de `ZzzDiagnosticoTemporalTest`, `OrdenCiTemporal`, `ClassOrderer`, `testclass.order` ni `@Disabled` (`grep` sobre `backend/src` y `pom.xml`: 0 coincidencias).

## 2. Contexto leído

- `C:\dev\Fintech\CLAUDE.md` y `C:\dev\Fintech\AGENTS.md` (§2 checklist y §3 formato).
- En el worktree: `README.md`, `PRODUCT.md`, `DESIGN.md`, `docs/arquitectura.md` (R-02 línea 131, R-10, R-23 y la tabla de pruebas en las líneas 193-194), `docs/contrato-api.md` y `docs/contrato-simuladores.md`. Ninguno describe el detector propio del barrido, así que no hacía falta sincronizarlos.
- Paquete: `2026-11-27-ci-decisiones.md`, `2026-11-27-ci-cambios.md` y todas las evidencias de `2026-11-27-ci-evidencias/`: `ci-failed.log`, `devsecops-failed.log`, `linux-*.txt`, `windows-*.txt` y `devsecops-chmod-repro.txt`.
- Código:
  - `SinPanIntegracionTest` completo y su versión base (`git show b36bd99:…`);
  - `DetectorPanTest`, `pagos/dominio/DetectorPan.java` y sus usos (`SuicheHttp:249`, `ServicioTarjetas:119,135-136`, `TextoNoConfiable:35,45`);
  - los 5 `*/api/Eventos*.java`;
  - `soporte/PruebaIntegracion` y `pom.xml` (surefire);
  - `.github/workflows/devsecops.yml` (job `dast` completo), `.github/workflows/ci.yml` y `scripts/devsecops_local.sh:309`.

## 3. Evidencia ejecutada (resultados reales)

Lo ejecuté todo en un snapshot propio: `…\scratchpad\audit-ci-claude\{actual,base,diag}`. `actual` es una copia del worktree sin `target/`, `build/`, `.dart_tool/`, `.idea/` ni `data/`; `base` sale de `git archive b36bd99`. No corrí Maven en el worktree, no usé los puertos 8080/8090 (las pruebas usan puerto aleatorio) y no toqué ningún `backend/data`. Linux = contenedor `eclipse-temurin:21-jdk`, `--user 1000:1000`, `TZ=America/Caracas`.

| # | Comando | Resultado real |
|---|---|---|
| E1 | `actual` · Windows · `mvnw.cmd -B verify` | **Tests run: 272, Failures: 0, Errors: 0, Skipped: 1 · BUILD SUCCESS** (1:37 min). SinPan 16/16, DetectorPanTest 10/10, ArquitecturaTest 6/6, OE4 1/1. La omitida es `EvaluacionLlmVivoTest` |
| E2 | `actual` · Linux · `./mvnw -B verify` (orden por defecto de surefire) | **Tests run: 272, Failures: 0, Errors: 0, Skipped: 1 · BUILD SUCCESS**. SinPan 16/16, DetectorPanTest 10/10 |
| E3 | `base` (b36bd99) · Linux · `./mvnw -B verify` | **Tests run: 270, Failures: 6, Errors: 0, Skipped: 1 · BUILD FAILURE**. Son las MISMAS 6 pruebas y las MISMAS líneas que en CI: `:455`, `:393`, `:551`, `:318`, `:589`, `:510`, todas sobre `public.event_publication.serialized_event`. Reproduce CI sin forzar el orden de clases |
| E4 | `base` · Linux · `./mvnw -B test -Dtest=SinPanIntegracionTest` (sola) | 15/15 verde en esta corrida. El fallo con la clase sola es **probabilístico** (ver INFO H-04) |
| E5 | `diag` (= base + una sonda `zzz.ZzzSondaAuditoriaTest` que solo existe en mi copia y corre al final con `-Dsurefire.runOrder=alphabetical`) · Linux. La sonda pasa los dos detectores (el de b36bd99 y el del diff, copiados literalmente) por TODAS las columnas de texto/JSON barridas | `valores=60619 marcados_base=67 marcados_nuevo=1` (detalle en §3.1) |
| E6 | Sonda Java aislada con el detector del diff (copiado literalmente) | Confirma el hueco H-01: **20000/20000** PAN Visa de 16 dígitos con Luhn válido, escritos como `#### #### #### ####-11-27T20:11:24Z`, quedan **ocultos**. Controles: `4111 1111 1111 1111` se marca; `4111111111111111-2026-11-27T…` se marca |
| E7 | La misma sonda con el detector base | El base marca `4111 1111 1111 1111-11-27T20:11:24Z`. Tasa de falso positivo por fecha-hora `{"fechaHora":"…:SS.fffffffff-04:00"}`: **1766/20000 (8,8 %)** con fracción de 9 dígitos (Linux) y **0/20000** con 7 dígitos (Windows) |
| E8 | Sonda con el `DetectorPan` de producción | **0/20000** falsos positivos con fracción de 9 dígitos; `4111 1111 1111 1111-11-27T20:11:24Z` → `true` (lo marca) |
| E9 | `python -c yaml.safe_load(...)` sobre `devsecops.yml` y `ci.yml` | OK: jobs `sast, secretos, sca, dast` / `nucleo, simuladores, app, evaluacion-ia, entrega` |
| E10 | `actionlint` 1.7.12 (imagen local, `-no-color`) sobre ambos workflows | `rc=0`, sin hallazgos |
| E11 | `docker ps -a \| grep audit-ci` | Ningún contenedor residual |

### 3.1 Resultado de la sonda E5: causa raíz confirmada y sin fuga real de R-02

- De los 67 valores que marca el detector **base**, 66 están en `public.event_publication.serialized_event`. Los 66 llevan un `"fechaHora":"…T…:SS.<9 dígitos>-04:00"`, por ejemplo `"2026-11-27T20:34:43.651801066-04:00"`. Corresponden a eventos `UsuarioRegistrado`, `PagoSolicitado` y `MovimientoRegistrado`, con forma `{"idUsuario":28,"idPago":93,"montoCts":108651,"fechaHora":"…"}` o `{"…","descripcion":"PAGO NOMINA"}`. El detector **nuevo** no marca ninguno de los 66.
- El valor restante lo marcan los dos detectores: `pagos.pago_tdc.referencia_suiche = "4111 1111 1111 1111"`. Es el residual documentado de E-17, que en la base quedó sin limpiar porque la prueba falló en `:589`, antes de su `UPDATE … 'S7B-LIMPIADA'`. Es un efecto del fallo, no una fuga.
- **Conclusión (verificado ejecutando):** las 6 fallas se explican por el falso positivo de la fecha-hora en nanosegundos. Ningún evento del outbox ni ninguna otra columna guarda un PAN ni un dato del emisor o del suiche con forma de PAN. En particular, `MovimientoRegistrado.descripcion`, `PagoEstadoCambiado.motivo/ultimos4Tarjeta` y `DiferenciaConciliacion.referenciaSuiche` están limpios. Esto vale para los datos que genera la suite.

## 4. Tabla de hallazgos

| ID | Severidad | Archivo:línea | Regla | Resumen |
|---|---|---|---|---|
| H-01 | BAJO | `SinPanIntegracionTest.java:152` y `:184` | R-02 (oráculo del barrido) | La máscara de fecha-hora no es "exacta" en sus bordes: esconde un PAN cuyo último grupo hace de año (o cuyos primeros 2 dígitos hacen de minutos del desfase), si va unido por un separador |
| H-02 | INFO | `SinPanIntegracionTest.java:260` y `:704` | R-02 | `nuevos()` compara por (columna, valor): una fila NUEVA con un valor idéntico a uno previo no cuenta como nueva |
| H-03 | INFO | `SinPanIntegracionTest.java` (barridos globales) | R-02 | Los barridos globales siguen sin cubrir lo que escriban las clases que corren DESPUÉS de `SinPanIntegracionTest` (preexistente) |
| H-04 | INFO | `2026-11-27-ci-cambios.md:199` | AGENTS §2.G (evidencia) | "falla con `SinPanIntegracionTest` sola" es probabilístico, no determinista |
| H-05 | INFO | `.github/workflows/devsecops.yml:176,222` | DevSecOps | El arreglo de `chmod` es correcto y suficiente (confirmación) |
| H-06 | INFO | `docs/arquitectura.md:194` | AGENTS §2.H | Dice que GitHub Actions está "pendiente del push del usuario", y ya corrió (fuera de alcance) |

## 5. Detalle por hallazgo

### H-01 · BAJO · La máscara de fecha-hora puede comerse parte de un PAN en sus bordes

- **Dónde:** `largoFechaHoraIso`, en `SinPanIntegracionTest.java:150-185`. Las condiciones de borde están en `:152` (`i > 0 && Character.isLetterOrDigit(s.charAt(i - 1))`) y en `:184`.
- **Qué pasa:** solo se exige que el carácter vecino no sea alfanumérico. Pero los separadores del barrido (` -./_,`) tampoco lo son, así que un tramo de dígitos de un PAN puede seguir "a través" de la frontera. La máscara entonces se lleva los dígitos de la fecha que en realidad son del PAN y los cambia por `#`, que corta el tramo.
- **Evidencia (E6):**
  - `tieneFormaDePan("4111 1111 1111 1111-11-27T20:11:24Z")` → **false**: el último `1111` se toma como año y quedan 12 dígitos.
  - `"4111-1111-1111-1111-11-27T20:11:24.5-04:00"` → false.
  - `"5500.0000.0000.0004-01-01T00:00:00Z"` → false.
  - `"2026-11-27T20:11:24-04:41 11 1111 1111 1111"` → false (los minutos del desfase se comen el `41` inicial).
  - Con PAN aleatorios de 16 dígitos y Luhn válido en la primera forma: **20000/20000 ocultos**.
  - El detector base (E7) y el `DetectorPan` de producción (E8) **sí** marcan la primera forma. Por tanto, es una regresión del oráculo de prueba frente a b36bd99.
- **Por qué solo BAJO:**
  - No hay productor de esa forma. Jackson escribe la fecha-hora completa entre comillas (`"fechaHora":"2026-…"`).
  - La concatenación natural `<PAN>-<fecha-hora completa>` sí se detecta: lo prueba la propia regresión del Carpintero y E6.
  - El `DetectorPan` de producción no cambió y no tiene el hueco.
  - Aun así, contradice lo que afirma `2026-11-27-ci-cambios.md:175`: "Un PAN no cabe en esa forma".
- **Reproducción:** agregar `assertThat(tieneFormaDePan("4111 1111 1111 1111-11-27T20:11:24Z")).isTrue();` a `elDetectorDeLaPruebaNoConfundeUnaFechaHoraIsoEnNanosegundosConUnPan`. Hoy falla.
- **Recomendación (2-4 líneas, solo en la prueba):** endurecer los bordes. Que el carácter previo no sea alfanumérico **ni** un separador de `SEPARADORES` precedido de un dígito, y lo mismo con el carácter posterior: que no sea un separador seguido de un dígito. Alternativa más simple: exigir como delimitador un carácter fuera de `SEPARADORES` y de los alfanuméricos (comillas, inicio o fin de texto, `:`, `=`…). Así se mantiene la exclusión de `"…"` en JSON y el hueco se cierra. Corregir también la frase de `cambios.md:175`.
- **Test sugerido:** en la misma prueba de regresión, `isTrue()` para:
  - `"4111 1111 1111 1111-11-27T20:11:24Z"`
  - `"4111-1111-1111-1111-11-27T20:11:24.5-04:00"`
  - `"2026-11-27T20:11:24-04:41 11 1111 1111 1111"`

  Y mantener `isFalse()` para el JSON real del evento.

### H-02 · INFO · Comparación contra el estado previo por valor y no por fila

- **Dónde:** `nuevos()` en `:260`, usado por los controles positivos y por E-17 (`:704` y siguientes).
- **Qué pasa:** `Hallazgo(columna, valor)` es un conjunto. Si una prueba crea una fila nueva con un valor idéntico a uno que ya estaba, la diferencia no la ve.
- **Por qué no es un hueco:**
  - En los **controles positivos** es fail-safe: si el valor inyectado ya existía, el control FALLA en vez de pasar en falso.
  - En E-17, un JSON del outbox idéntico byte a byte a uno previo no es realista, porque lleva `idPago`/`idUsuario`.
  - Los tres barridos dedicados (`ningunValorGuardadoTieneFormaDePan`, `cadaFormatoNuevo…` y `unaRespuestaDeBeneficiarioInvalida…`) siguen exigiendo `barrer()` **vacío en toda la BD** (verificado en el diff, `:427`, `:571` y `:626`). Un PAN preexistente de cualquier clase anterior los hace fallar.
- **Mejora opcional:** incluir el `ctid` o el `id` de la fila en `Hallazgo` cuando se compara contra el estado previo.

### H-03 · INFO · Cobertura temporal de los barridos globales (preexistente)

Los barridos globales solo ven lo que escribieron las clases que corrieron ANTES. Una fuga introducida por una clase que corre después no se detecta en esa corrida. Esto ya pasaba en b36bd99 y el diff no lo empeora. Mejora opcional: repetir el barrido en un `@AfterAll` global o en una clase que surefire corra al final.

### H-04 · INFO · La evidencia de "falla sola" es probabilística

`cambios.md:199` dice que el fallo aparece "con cualquier orden, incluso con `SinPanIntegracionTest` sola". En mi corrida E4 la clase sola pasó 15/15. Con la suite completa (E3) falla siempre, y la tasa medida es de 8,8 % por fecha-hora (E7). La causa raíz se sostiene; solo conviene decir "casi seguro con la suite completa, probabilístico con la clase sola". No afecta al arreglo.

### H-05 · INFO · `devsecops.yml`: el `chmod` acotado es correcto (confirmación)

- **`:222` (ZAP baseline):** `chmod -R a+rwx "$SALIDA/zap"`.
  - En `zap/` solo escriben el runner (`mkdir`, `cp reglas.tsv`, `dast_api.py --salida "$SALIDA/zap"` en el host) y luego ZAP (uid 1000) dentro del contenedor. No hay archivos de root, así que el `chmod -R` no puede fallar.
  - El directorio queda `a+rwx` y ZAP puede escribir `zap-baseline.{html,json,md}`.
  - Los archivos que crea ZAP (umask 022) quedan legibles para `upload-artifact`.
  - El `rm -f` del paso "Ningún reporte contiene la clave" depende del permiso del directorio (`a+rwx`, sin sticky bit), así que funciona.
  - Es la misma línea que `scripts/devsecops_local.sh:309`.
- **`:176` (Levantar…):** `chmod a+rwx "$SALIDA" "$SALIDA/zap"` sin `-R`. Ambos directorios los acaba de crear el runner y ningún contenedor monta `$SALIDA` antes de Trivy (que corre como root y no necesita el permiso).
- **No quedan otros `chmod -R` sobre `$SALIDA`:** en `sast`, `secretos` y `sca`, `chmod a+rwx "$SALIDA"` va sin `-R`; en `ci.yml` solo hay `chmod +x mvnw`.
- **Validación:** YAML válido (E9) y `actionlint` limpio (E10). Reviso también la reproducción del Carpintero (`devsecops-chmod-repro.txt`): el paso original da `rc=1` y el corregido `rc=0`, y llega a ZAP.
- **NO EJECUTADO:** el job `dast` real en GitHub Actions, porque necesita push (U-29/CI-02). Lo confirmará la próxima corrida.

### H-06 · INFO · Doc desactualizada (fuera de alcance)

`docs/arquitectura.md:194` dice "El mismo pipeline en GitHub Actions … está pendiente del push del usuario", pero las corridas 46084248622/46084248607 ya existen. Conviene actualizarlo cuando el pipeline quede verde. No bloquea.

## 6. Respuestas a los puntos del encargo

1. **Causa raíz:** confirmada (E3, E5, E7). La fracción de 9 dígitos de `OffsetDateTime` en Linux forma `SS.fffffffff-HH` = 13 dígitos, que pasan Luhn el 8,8 % de las veces, y eso explica las 6 fallas. No hay fuga real de R-02 en ningún evento ni columna (§3.1).
2. **Exactitud de la máscara:** hay un hueco en los bordes (H-01, BAJO).
   - Los controles positivos siguen detectando: 16/16 en Windows y en Linux, con aserciones de detección intactas.
   - No hay ninguna prueba ciega ni `@Disabled`.
   - Los barridos dedicados siguen siendo globales y exigen vacío (H-02).
3. **`DetectorPan` de producción:** no tiene el falso positivo (0/20000, E8; nueva prueba en `DetectorPanTest`). Una ventana que cruza separadores debe empezar en un grupo de 4 dígitos. Además, solo se aplica a referencias, titular, marca, últimos 4 y texto no confiable, nunca a fechas-hora ni al outbox.
4. **`devsecops.yml`:** correcto (H-05).
5. **Archivos residuales:** no hay. Re-ejecuté la suite completa tras el borrado: Windows 272/0/1 y Linux 272/0/1, ambos BUILD SUCCESS (E1, E2).

**NO EJECUTADO:**
- `mocks/simuladores ./mvnw test` y `flutter analyze/test`: fuera del diff; el Carpintero tampoco los tocó y en CI estaban verdes.
- `python scripts/prueba_e2e.py`: requiere servicios en 8080/8090, prohibidos para esta auditoría.
- Workflows reales de GitHub Actions: requieren push.
- Orden de clases EXACTO de CI forzado con `ClassOrderer`: no lo repetí porque el orden por defecto en Linux (E3) ya reprodujo las mismas 6 fallas.

## 7. Lo que está bien

- El diagnóstico es correcto y está bien probado. No se tocó producción ni el reloj, y no se relajaron los separadores `-` y `.`, que habrían debilitado R-02.
- `Hallazgo.toString` enmascara los dígitos: el log de CI dirá qué disparó el barrido sin imprimir un número de tarjeta.
- "Revertido" ahora se verifica en la fila exacta (`eventoDelOutbox(id)` igual al valor original) y no con "la columna desapareció".
- E-17 exige exactamente `Hallazgo("pagos.pago_tdc.referencia_suiche", refPan)` y sigue limpiándolo.
- El cambio en DevSecOps es mínimo y coherente con el script local.

## 8. Condiciones para aprobar sin observaciones

- Cerrar H-01: endurecer los bordes en `largoFechaHoraIso` y agregar los 3 `isTrue()` sugeridos. Si se prefiere no cambiarlo, el Líder debe aceptar el residual por escrito y corregir la frase de `cambios.md:175`.
- Opcional: H-04 (precisar la redacción de la evidencia) y H-06 (actualizar la doc tras el pipeline verde).
- Confirmar con la próxima corrida de GitHub Actions (`ci` y `devsecops`) tras el push del usuario.

---

# Ronda 2 (Fase E)

**Fecha:** 2026-11-27 · **Copia auditada:** `C:\dev\Fintech-s3fix` (worktree, rama `s3-entrega`, base b36bd99, diff sin commit).
**Insumos:** `-cierre.md` §5 (E-1…E-4) y `-cambios.md` §6-§8.
**Independencia:** no leí ningún informe de Codex de la ronda 2. Sí leí su informe de la ronda 1, ya consolidado en el cierre.
**Veredicto de la ronda 2:** **APROBADO CON OBSERVACIONES** (0 CRÍTICO, 0 ALTO, 0 MEDIO, 1 BAJO, 4 INFO).

E-1…E-4 se cumplen. El único resto es el residual de la máscara, que el propio criterio E-1 acepta (R2-H01, BAJO). Por la regla de
CLAUDE.md §6, este paquete toca seguridad (oráculo de R-02), así que no queda `APROBADO` sin la auditoría de Codex de esta ronda.

## R2.1 Contexto leído

- `C:\dev\Fintech\CLAUDE.md` (§4, §6, §8) y `C:\dev\Fintech\AGENTS.md` (§2 checklist, §3 formato).
- En el worktree:
  - `docs/arquitectura.md`: R-02 (`:131`) y la tabla de pruebas (`:193-194`);
  - el paquete en `docs/auditorías/`: `2026-11-27-ci-decisiones.md`, `-cambios.md` (completo, incluido §8), mi informe de la ronda 1, `-cierre.md` y `-auditoria-codex.md` (ronda 1);
  - las evidencias `*-r2.txt`: `contraprueba-E1-r2`, `contraprueba-E2-r2` y las cabeceras de las demás.
- Código real:
  - `SinPanIntegracionTest.java` completo, con el diff contra b36bd99 y contra mi snapshot de la ronda 1 (`…\scratchpad\audit-ci-claude\actual`);
  - `pagos/dominio/DetectorPan.java`;
  - los 5 `*/api/Eventos*.java` (campos `String` que pueden traer texto externo);
  - `.github/workflows/ci.yml` y `devsecops.yml` (disparadores `on:` y el diff).

## R2.2 Alcance: qué cambió en esta ronda

`git -C C:/dev/Fintech-s3fix diff --stat b36bd99 -- . ':!docs/auditorías'` da 4 archivos, +273/−69:

| Archivo | ¿Cambió frente a la ronda 1? | Cómo lo verifiqué |
|---|---|---|
| `backend/src/test/java/ve/impulsatech/ahorramas/SinPanIntegracionTest.java` | **Sí**, el único archivo de código | `diff -u` contra mi snapshot de la ronda 1. Los cambios son exactamente E-1 (bordes `:162` y `:194`, Javadoc `:150-158`, 10 casos `:679-683`, control del outbox `:716-723`) y E-2 (valor exacto en `:458`, `:522`, `:539`, `:705`, `:713` y `:723`; `finally` en `:775-782`; aserción final fuera, `:784`) |
| `backend/src/test/java/ve/impulsatech/ahorramas/pagos/dominio/DetectorPanTest.java` | No | `diff` contra el snapshot de la ronda 1: idéntico |
| `.github/workflows/devsecops.yml` | No | El diff contra b36bd99 son las mismas 2 líneas de `chmod` auditadas en la ronda 1 (H-05) |
| `docs/arquitectura.md` | Sí, `:193-194` (E-3) | Ver R2.4 |
| Producción (`backend/src/main`), `DetectorPan`, `pom.xml`, `mocks/`, `mobile/`, `scripts/` | No | `git diff b36bd99 -- backend/src/main \| wc -l` da **0** |

**Restos de diagnóstico:**
- `grep -rIlE 'ClassOrderer|testclass\.order|Zzz|OrdenCi|Sonda|CONTRAPRUEBA|assertThat\(true\)\.isFalse|MethodOrderer|@Disabled'` sobre `backend/src`, `backend/pom.xml` y `.github` no da **ninguna** coincidencia.
- `git status --short --ignored` solo muestra los 4 archivos modificados, los artefactos de `docs/auditorías/` y los `target/` ignorados. No hay ningún archivo sin seguimiento fuera de `docs/auditorías/`.

## R2.3 Evidencia ejecutada (resultados reales)

**Snapshot nuevo:** `C:\Users\sebas\AppData\Local\Temp\claude\65e6b03abaaf1487\5fb98da3-281d-4361-9afe-a9c17d62f9da\scratchpad\audit-ci-claude-r2\actual`.
- Es una copia del worktree sin `target/`, `build/`, `.dart_tool/`, `.idea/`, `data/` ni `.git`.
- `diff -rq` de `backend/` contra el worktree no da diferencias.

**Condiciones de las corridas:**
- No corrí Maven en el worktree, no usé los puertos 8080/8090 (las pruebas usan puerto aleatorio) y no toqué ningún `backend/data`.
- Linux = contenedor `eclipse-temurin:21-jdk`, `--user 1000:1000`, `TZ=America/Caracas`, con `backend/` montado en solo lectura y copiado a un directorio efímero.
- Los logs están en `…\audit-ci-claude-r2\logs\`, y las sondas y mutantes en `…\audit-ci-claude-r2\{probe,mut,sonda,tools}\`. Nada de eso entra al repo.
- Al terminar, `docker ps -a` no muestra ningún contenedor `audit*`.

| # | Comando | Resultado real |
|---|---|---|
| R2-E1 | Snapshot · Windows · `cd backend && mvnw.cmd -B verify` | **Tests run: 272, Failures: 0, Errors: 0, Skipped: 1 · BUILD SUCCESS** (1:38 min, rc=0). SinPan 16/16, DetectorPanTest 10/10, ArquitecturaTest 6/6, OE4 1/1. La omitida es `EvaluacionLlmVivoTest` (`win-verify-r2.log`) |
| R2-E2 | Snapshot · Linux · `./mvnw -B verify` (orden por defecto de surefire, el que en la ronda 1 reprodujo las 6 fallas de CI sobre b36bd99) | **Tests run: 272, Failures: 0, Errors: 0, Skipped: 1 · BUILD SUCCESS** (2:10 min, rc=0). SinPan 16/16, DetectorPanTest 10/10, ArquitecturaTest 6/6, OE4 1/1. La copia tenía `diff: 0` contra `/src` (`linux-verify-r2.log`) |
| R2-E3 | Snapshot · Linux · `./mvnw -B test -Dsurefire.runOrder=reversealphabetical` | **Tests run: 272, Failures: 0, Errors: 0, Skipped: 1 · BUILD SUCCESS** (1:19 min). SinPan 16/16 (`linux-mutantes-r2.log`, al final) |
| R2-E4 | Snapshot + sonda propia `zzz.ZzzAuditorSondaR2Test` (solo en la copia del contenedor) · Linux · `./mvnw -B test -Dsurefire.runOrder=alphabetical` (la sonda corre última) | **273/0/0/1 · BUILD SUCCESS**. `columnas=157 valores=60597 fechasHoraIso=581 entreComillas=581 sinComillas=0 sinComillasConFraccion9YDesfase=0 marcadosPorDetectorR2=0` (`linux-sonda-fechas-r2.log`). Reproduce de forma independiente la sonda del Carpintero (§8.4): ninguna fecha-hora fuera de comillas, así que la causa raíz del CI sigue cubierta |
| R2-E5 | Sonda masiva sin BD (`probe\Probe.java`) con el detector copiado **literalmente** del archivo entregado (`DetR2`, líneas 49 y 61-254; `diff` de esas líneas = vacío), más el de la ronda 1 (`DetR1`), el de b36bd99 (`DetBase`) y el `DetectorPan` de producción. Semilla 20261127 | Ver R2.3.1 (`sonda-pan-r2.log`) |
| R2-E6 | Contrapruebas propias en Linux, 5 mutantes de `SinPanIntegracionTest`, cada uno con `./mvnw -B -q test -Dtest=SinPanIntegracionTest` | Ver R2.3.2 (`linux-mutantes-r2.log`; diffs en `mut\<M>\diff.txt`) |

### R2.3.1 Sonda masiva: ¿queda algún PAN oculto?

Para cada forma generé **20 000** PAN con Luhn válido:
- largos 13-19;
- prefijos 4, 51, 55, 2221, 34, 37, 6011, 3528 y 62;
- agrupados sin separador o con `' '`, `-`, `.`, `_`, `,`, doble espacio o `' - '`.

Las fechas-hora llevan fracción de 0 a 9 dígitos y zona `Z`, `-04:00`, `+00:00`, `+05:30`, `-12:00`, `+14:00` o `-04:41`, o van sin zona. Control: el PAN solo, sin contexto, no lo marca el detector R2 en **0/20000** casos.

| Forma | Oculto R2 (entregado) | Oculto R1 | Oculto b36bd99 | Oculto producción |
|---|---|---|---|---|
| F01-F03 `P-D`, `P D`, `D P` en texto plano | 0 | 0 | 0 | 0 |
| F04-F05 `{"nota":"P-D"}`, `{"nota":"D P"}` | 0 | 0 | 0 | 0 |
| F06, F13 `{"fechaHora":"D","nota":"P"}` (compacto y con espacios, como `jsonb::text`) | 0 | 0 | 0 | 0 |
| F07-F08 arrays `["D","P"]` y `["P","D"]` | 0 | 0 | 0 | 0 |
| F09-F10 JSON anidado con escapes `\"` | 0 | 0 | 0 | 0 |
| F11-F12, F19 comillas adyacentes `"P"D"`, `"D"P`, `"P"-"D"` | 0 | 0 | 0 | 0 |
| F14 texto libre `registro D tarjeta P` | 0 | 0 | 0 | 0 |
| F15-F18 `"P-D"`, `"D-P"`, `"PD"` y `"DP"` (pegados) | 0 | 0 | 0 | F18: **14236** (preexistente, R2-H04) |
| F20-F21 espacio dentro de la cadena, `"P,D"` | 0 | 0 | 0 | 0 |
| F22 `{"fechaHora":"P-D"}` | 0 | 0 | 0 | 0 |
| F23 PAN como "fracción" (`…:24.<P>-04:00`) | 0 | 0 | 0 | 0 |
| F24 fecha sin zona con fracción de 9 junto a P | 0 | 0 | 0 | 0 |
| **F28-F31** solapamiento por la izquierda (el último grupo del PAN hace de año), en texto, `{"nota":…}`, `{"fechaHora":…}` (valor entero) y array | **0** | 20000 | 0 | 0 |
| **F32-F35** solapamiento por la derecha (los minutos del desfase son los 2 primeros dígitos del PAN), en las mismas 4 envolturas | **0** | 11890 | 0 | 20000 (preexistente, R2-H04) |
| **F25** PAN de **13** dígitos escrito **como** una fecha-hora completa entre comillas (`"…:SS.fffffffff-HH:MM"`, con SS = 2 primeros dígitos, la fracción = 9 siguientes y HH = 2 últimos) | **20000** | 20000 | 0 | 20000 |
| F26 PAN de 16 + `abcdef0123456789` (token hex de 32) | 20000 | — | 20000 | 20000 (preexistente, R2-H03) |
| F27 PAN de 16 como los tres primeros grupos de un UUID con letra hex | 20000 | — | 20000 | 20000 (preexistente, R2-H03) |

**Falsos positivos.** Evento legítimo `{"idUsuario":…,"idPago":…,"montoCts":…,"fechaHora":"…:SS.f9-04:00"}`:
- detector R2: **0/20000**;
- detector de b36bd99: **2018/20000** (10,1 %), que es la causa raíz del CI.

En `jsonb` con espacio, fracción de 1 a 9 dígitos y zonas variadas, R2 da 0/20000.

**Conclusión:**
- El hueco C-01 queda **cerrado**: F28-F35 dan 0/20000 en las 8 envolturas. La ronda 1 dejaba pasar 20000 y 11890.
- Ninguna forma con texto, otro valor, comillas, escapes, espacios o arrays alrededor oculta un PAN.
- La única forma nueva que oculta un PAN frente a b36bd99 es F25 (R2-H01). Encaja con el residual que el propio criterio E-1 acepta: solo cabe una ventana de exactamente 13 dígitos, nunca 15-19.
- Además confirmé por inspección que la máscara no puede tocar dígitos fuera de las comillas. `"` no está en `SEPARADORES` (`:49`), así que ya cortaba el tramo antes de la ronda 2. Enmascarar algo estrictamente entre dos comillas solo puede quitar tramos contenidos en esa cadena.

### R2.3.2 Contrapruebas: reproducibles y no tautológicas

| Mutante (solo en la copia del contenedor) | Qué cambia frente al entregado | Esperado | Resultado real |
|---|---|---|---|
| **M-E1** | Los bordes de `:162` y `:194` vuelven a los de la ronda 1 (`isLetterOrDigit`) | Fallan la regresión y el control del outbox | **16 pruebas, 2 fallas**: `elDetectorDeLaPrueba…:683` y `elBarridoDetectaUnPanJuntoAOtroGrupo…:723`. Reproduce `contraprueba-E1-r2.txt` |
| **M-E2a** | Orden por nombre de método; `assertThat(true).isFalse()` **justo después de crear el pago**, antes de la primera consulta (el punto equivalente a la falla de b36bd99 en `:589`, más exigente que el de la contraprueba del Carpintero, que fallaba al final del `try`); prueba extra `zzzAuditorFilaDelPagoLimpia` (consulta directa y `barrer()` vacío) | Solo falla E-17 y la fila queda limpia | **17 pruebas, 1 falla** (`:760`, la forzada). `AUDITOR-E2 pago_tdc con PAN = 0 ; limpiadas = 1`. `unaRespuesta…` (barrido global) y `zzz…` pasan |
| **M-E2b** | Igual que M-E2a, pero la limpieza del `finally` está desactivada (`idPago != null && Boolean.getBoolean("nunca")`). Simula la ronda 1 | La contraprueba debe **detectarlo** | **17 pruebas, 3 fallas**: E-17 (`:760`), `unaRespuestaDeBeneficiario…:643` (barrido global) y `zzz…:794`. `pago_tdc con PAN = 1 ; limpiadas = 0`. La contraprueba de E-2 discrimina: no es tautológica |
| **M-E2c** | `elBarridoDetectaUnPanEnUnaColumnaInocua` inyecta `"Mi visa 5500-0000-0000-0004"` en vez del valor esperado | El control por valor exacto falla | **16 pruebas, 1 falla** en `:458` |
| **M-E2d** | M-E2c, más la aserción de la ronda 1 (`columnas(...).contains(col)`) | El control por columna **pasa** aunque el valor sea otro | **rc=0** (verde). Demuestra la debilidad C-03 que E-2 cierra |

En el log, el conteo "diff vs entregado" de líneas (~1590) es un artefacto de fin de línea. `/src` tiene CRLF (checkout de Windows) y el mutante LF. El diff real de cada mutante, de 5 a 19 líneas, está en `mut\<M>\diff.txt`.

## R2.4 Documentación (E-3): verificada

- **`docs/arquitectura.md:193`:** "excluye solo UUID, hex de 32/40/64 y fechas-hora ISO que sean un valor JSON completo". Coincide con el código (`:162`, `:194`, `sinIdentificadoresExactos`).
- **`docs/arquitectura.md:194`:** no afirma ningún verde. Dice que corre "en cada push" (cierto: `ci.yml:8-12` y `devsecops.yml:18-24` usan `push: branches: ["**"]`) y que la primera corrida sobre b36bd99 falló por dos causas corregidas (coherente con `-decisiones.md` y con `ci-failed.log`/`devsecops-failed.log`).
  - **NO EJECUTADO:** contrastar con la lista real de corridas de Actions. `gh` no está instalado en este entorno.
- **`-cambios.md`:**
  - §6 retira "Un PAN no cabe en esa forma" y describe el residual de forma veraz, aunque no explícita para 13 dígitos (R2-H01). "Fecha-hora sin zona… 11 dígitos" es correcto: SS + 9 dígitos de fracción.
  - §7 corrige "casi seguro / probabilístico" (C-06).
  - §8 cita líneas que verifiqué una a una: `:162`, `:194`, `:150-158`, `:458`, `:519-522`, `:539`, `:672`, `:679-683`, `:705`, `:713`, `:716-723`, `:754`, `:775-782` y `:784`.
  - Los conteos declarados (272/0/0/1; contrapruebas 16/2 y 17/1; sonda 581/581 y 0 marcados) coinciden con lo que reproduje en R2-E1…E6.
  - La cabecera dice `EN_DOBLE_AUDITORIA`, no `APROBADO`.
  - No vi ninguna afirmación de un verde de Actions.

## R2.5 Hallazgos de la ronda 2

| ID | Severidad | Archivo:línea | Regla | Resumen |
|---|---|---|---|---|
| R2-H01 | BAJO | `SinPanIntegracionTest.java:150-158`, `:162`, `:194`; `-cambios.md:176-181` | R-02 (oráculo CP-SEG-05) | Residual exacto de E-1: un número de **13** dígitos con Luhn válido escrito **como** una fecha-hora completa entre comillas queda oculto en esa copia JSON. b36bd99 sí lo marcaba |
| R2-H02 | INFO | `SinPanIntegracionTest.java:753-754`, `:778` | Calidad del oráculo | La limpieza de E-17 depende de `idPago != null`. Si el POST persiste el pago y responde distinto de 201, no limpia |
| R2-H03 | INFO (preexistente, fuera de alcance) | `SinPanIntegracionTest.java:214-253`; `DetectorPan.java:29` | R-02 | Las máscaras hex/UUID (política documentada en `arquitectura.md:193`) ocultan un PAN fundido en un token hex de 32 o en la forma de un UUID |
| R2-H04 | INFO (preexistente, fuera de alcance) | `DetectorPan.java:72` | R-02 | El detector de **producción** no ve un PAN cuyo primer grupo está pegado a otros dígitos o agrupado distinto de 4: `Ref 0094111 1111 1111 1111` da `false` |
| R2-H05 | INFO | — | — | Confirmación: E-1…E-4 cumplidos; C-01, C-03, C-06 y C-07 cerrados |

### R2-H01 · BAJO · Residual de 13 dígitos de la máscara de fecha-hora

- **Evidencia (R2-E5, F25):**
  - De 104 814 PAN Visa de 13 dígitos con Luhn válido, el 19,1 % se puede escribir como `"…:SS.fffffffff-HH:MM"` (SS ≤ 60, HH ≤ 18), y el detector entregado oculta **20000/20000** de esos.
  - Ejemplo concreto: `{"descripcion":"2026-11-27T20:11:41.111111111-01:00"}` contiene la ventana `4111111111101`, que pasa Luhn.
  - Resultados para ese ejemplo: R2 `false`, b36bd99 `true` y producción `false`.
  - Ningún PAN de 15 a 19 dígitos cabe: el tramo máximo es SS|f9|HH = 13. Visa, Mastercard y Amex de hoy no entran.
- **¿Es alcanzable desde un dato externo real?** Solo de forma teórica, y el barrido en conjunto lo sigue viendo.
  - Los campos `String` de los eventos que pueden traer texto externo son `MovimientoRegistrado.descripcion`, `KycResuelto.motivo`, `DispositivoRegistrado.modelo`, `DiferenciaConciliacion.referenciaSuiche` y `ArchivoLiquidacionRechazado.nombreArchivo`. Esa descripción tendría que ser **exactamente** una fecha-hora ISO cuyos dígitos formen un PAN de 13, algo que ningún banco, KYC ni suiche emite como representación de una tarjeta.
  - Esos mismos valores también se guardan en columnas de texto plano sin comillas: `consolidacion.movimiento.descripcion`, `identidad.dispositivo.modelo`, la fila KYC, `pagos.pago_tdc.referencia_suiche`, `caso_soporte.descripcion` (concatenada) y, cuando el archivo se registra, `nombre_archivo` (`V4__pagos.sql:101`; no verifiqué si todo archivo rechazado se registra). Ahí la máscara no aplica, y el detector R2 **sí** marca la misma cadena sin comillas (`true`, verificado).
  - Solo la copia del outbox queda ciega.
  - Esto cumple el criterio E-1 del cierre, que acepta como residual "una cadena JSON que es entera una fecha-hora ISO".
- **Por qué BAJO y no más:** el hueco de C-01 (PAN de 16 unido por separador) está cerrado y medido (F28-F35 = 0). Lo que queda es una forma de 13 dígitos que no representa una tarjeta, con copia visible en otra columna.
- **Recomendación (solo documentación, o una línea en la prueba):**
  - En el Javadoc `:155-158` y en `-cambios.md` §6, decir explícitamente que lo único que puede ocultarse es una ventana de **exactamente 13 dígitos** (SS|fracción|HH) dentro de una cadena JSON que es entera una fecha-hora.
  - Opcional, más estricto (lo que Codex sugirió en la ronda 1): enmascarar solo si la clave JSON previa es un campo temporal conocido (`"fechaHora":"`, `"fechaLiquidacion":"`…).
- **Test sugerido:** `assertThat(tieneFormaDePan("{\"descripcion\":\"2026-11-27T20:11:41.111111111-01:00\"}")).as("residual documentado de 13 dígitos").isFalse();` junto a `assertThat(tieneFormaDePan("2026-11-27T20:11:41.111111111-01:00")).isTrue();`. Así el residual queda fijado y no crece sin que nadie lo note. Si se adopta la restricción por clave, el primero pasa a `isTrue()`.

### R2-H02 · INFO · La limpieza de E-17 depende de que el POST devuelva 201

- **Dónde:** `idPago` se asigna en `:754`, después de `assertThat(pago.status()).isEqualTo(201)` (`:753`), y el `finally` limpia solo `if (idPago != null)` (`:778`).
- **Escenario:** si el núcleo persistiera el pago con la referencia forzada y respondiera 5xx, el `UPDATE` no correría y el PAN quedaría en `pago_tdc` para los barridos siguientes. Es la misma cascada que C-03 quería evitar, en un caso que hoy no ocurre (en R2-E1…E4, E-17 da 201).
- **Recomendación:** en el `finally`, limpiar también por valor: `UPDATE pagos.pago_tdc SET referencia_suiche = 'S7B-LIMPIADA' WHERE referencia_suiche = :refPan`. Ese valor solo lo escribe esta prueba.
- **Test sugerido:** M-E2a con el fallo forzado antes de `:754`. No bloquea.

### R2-H03 · INFO (preexistente) · Máscaras hex/UUID

- `4111111111111111abcdef0123456789` (32 caracteres hex con letra) y `41111111-1111-1111-1111-11111111111a` quedan ocultos para el detector del barrido (R2 y b36bd99) y para el de producción: 20000/20000 en F26 y F27.
- Es la política de "forma exacta" documentada desde la ronda 4 de seguridad (`arquitectura.md:193`). No cambió en este paquete.
- Lo reporto porque el encargo pide toda forma que oculte un PAN.
- **Recomendación:** que el paquete `2026-11-27-r02-texto-externo` lo deje explícito como residual o lo acote, por ejemplo excluyendo solo los UUID de las columnas `id`/`referencia` conocidas.

### R2-H04 · INFO (preexistente) · Ventanas ancladas del `DetectorPan` de producción

- **Evidencia:** `DetectorPan.java:72` solo cruza separadores desde un grupo de exactamente 4 dígitos (decisión U-27, contra falsos positivos con `S7B-AAAAMMDD-NNNNNN`). Por eso no ve:
  - `Ref 0094111 1111 1111 1111`;
  - `"2026-11-27T20:11:24.1234111 1111 1111 1111"`;
  - `2026-11-27T20:11:24-04:41 11 1111 1111 1111`.

  En la sonda: F18 14236/20000 y F32-F35 20000/20000. Los detectores del barrido (R2 y b36bd99) sí los marcan, así que el oráculo cumple su papel.
- **Relevancia:** el paquete `2026-11-27-r02-texto-externo` va a aplicar `DetectorPan`/`TextoNoConfiable` a la descripción del movimiento, el motivo KYC y el modelo, donde un texto como `PAGO TDC 0094111…` es más plausible que en una referencia del suiche.
- **Recomendación:** que ese plan decida explícitamente si mantiene el anclaje y agregue a `DetectorPanTest` estas formas, como `isTrue()` o como residual documentado.

### R2-H05 · INFO · Confirmaciones

- **E-1:** cumple el criterio literal: comilla antes (`:162`) y después (`:194`). Los 10 `isTrue()` pasan con el entregado y fallan con la ronda 1 (M-E1). Los `isFalse()` del evento real se mantienen (`:674-676`), y el control del outbox `{"fechaHora":"4111 1111 1111 1111-11-27T20:11:24Z"}` se exige por `Hallazgo` exacto (`:723`).
- **E-2:**
  - Valor exacto en los 6 controles (`:458`, `:522`, `:539`, `:705`, `:713` y `:723`), más el `containsExactly` de la columna (`:519-520`).
  - No es tautológico: M-E2c falla y M-E2d (la versión por columna) pasa.
  - El `finally` (`:775-782`) envuelve todo lo posterior a la creación del pago, con la aserción final fuera (`:784`). M-E2a limpia, y M-E2b demuestra que la contraprueba detecta la falta de limpieza.
- **E-3:** veraz (R2.4).
- **E-4:** conteos reproducidos en Windows y Linux (272/0/0/1).
- **La causa raíz del CI sigue resuelta:** 0/20000 falsos positivos con nanosegundos, 581/581 fechas-hora entre comillas en la BD real de la suite, y Linux verde en tres órdenes de clases.
- **Estado de mis hallazgos de la ronda 1:** H-01 queda cerrado (F28-F35 = 0). H-04 y H-06 también quedan cerrados (C-06 y C-07). H-02 (identidad de fila) sigue sin exigirse, conforme al cierre §3.3. H-03 se mantiene igual (preexistente, se derivó al paquete aparte).

## R2.6 NO EJECUTADO (con motivo)

- **`mocks/simuladores ./mvnw test`, `flutter analyze/test`:** el diff no los toca (producción, `mocks/` y `mobile/` sin cambios frente a b36bd99).
- **`python scripts/prueba_e2e.py`:** necesita los servicios en 8080/8090, que están prohibidos para esta auditoría.
- **Workflows reales de GitHub Actions (`ci` y `devsecops`, incluido ZAP):** necesitan el push del usuario (CI-02). Tampoco pude listar las corridas existentes, porque `gh` no está instalado.
- **Orden exacto de CI forzado con `ClassOrderer`:** no lo repetí. El orden por defecto de surefire en Linux reprodujo las 6 fallas en la ronda 1 (E3), y aquí da verde junto con los órdenes inverso y alfabético (R2-E2…E4).

## R2.7 Veredicto y condiciones

**APROBADO CON OBSERVACIONES** (ronda 2): 0 CRÍTICO, 0 ALTO, 0 MEDIO, 1 BAJO (R2-H01) y 4 INFO.

- **Para el cierre:**
  - R2-H01 queda dentro del residual que el criterio E-1 ya acepta. Basta con explicitar "13 dígitos" en el Javadoc y en `-cambios.md` §6, o con aceptarlo por escrito.
  - R2-H02 es opcional.
  - R2-H03 y R2-H04 son insumos para el paquete `2026-11-27-r02-texto-externo`, donde C-02 sigue ALTO abierto y bloquea la entrega, no este commit.
- **Estado del ciclo:** sigue pendiente la auditoría de Codex de la ronda 2 (CLAUDE.md §6: con una sola auditoría no se puede declarar `APROBADO`).
- **Criterio práctico final, después del push:** la corrida de Actions tiene que quedar verde en `ci` (Núcleo, Simuladores, App, Evaluación IA y Entrega) y en `devsecops` (SAST, Secretos, SCA y DAST).


---

# Ronda 3 (Fase E)

**Fecha:** 2026-11-27 · **Copia auditada:** `C:\dev\Fintech-s3fix` (worktree, rama `s3-entrega`, base b36bd99, diff sin commit).
**Insumos:** `-cierre.md`, "Ronda 2" (criterios E-5…E-8, C-10, C-11 y C-15), y `-cambios.md` §6 y §9.
**Independencia:** no leí ningún informe de Codex de la ronda 3. De Codex leí solo sus rondas 1 y 2, ya consolidadas en el cierre.
**Veredicto de la ronda 3:** **APROBADO CON OBSERVACIONES** (0 CRÍTICO, 0 ALTO, 0 MEDIO, 1 BAJO, 3 INFO).

Se cumplen E-5…E-8 y queda cerrado el bloqueante C-10. No encontré ningún PAN de 15 a 19 dígitos que pase el barrido del outbox, ni
ninguna regresión frente a b36bd99 con un PAN real. Quedan tres imprecisiones teóricas de la documentación y del oráculo, sin ruta
alcanzable hoy (R3-H01…R3-H03).

Este paquete toca seguridad: es el oráculo de R-02. Por CLAUDE.md §6, no queda `APROBADO` sin la auditoría de Codex de esta ronda.

## R3.1 Contexto leído

- **Reglas del ciclo:** `C:\dev\Fintech\CLAUDE.md` (§4, §6, §8) y `C:\dev\Fintech\AGENTS.md` (§2 checklist, §3 formato).
- **En el worktree:**
  - `docs/arquitectura.md`, tabla de pruebas `:185-194`;
  - `-decisiones.md`;
  - `-cambios.md`: §6, §9 completo y sus líneas citadas;
  - mis rondas 1 y 2;
  - las rondas 1 y 2 de Codex;
  - el cierre de la ronda 2 completo, de R2.1 a R2.7;
  - las cabeceras y conteos de las evidencias `*-r3.txt`.
- **Código real:**
  - `SinPanIntegracionTest.java`, completo, contra `git show b36bd99:…` y contra mi snapshot de la ronda 2;
  - `EventosCofre.java`, `EventosIdentidad.java` y los 5 `*/api/Eventos*.java`, para ver los tipos de los componentes;
  - `ServicioSincronizacion.java:85-100` y `PersistenciaConsolidacionJdbc.java:158-165`, para el orden INSERT → `publishEvent`;
  - `DetectorPan.java`, `DetectorPanTest.java` y `.github/workflows/*.yml`.

## R3.2 Alcance y criterios estáticos (verificado en código)

| Criterio | Cómo lo verifiqué | Resultado |
|---|---|---|
| La máscara de fechas ya no existe | Conté las apariciones de `largoFechaHoraIso`, `sinFechasHoraIso`, `esDigito` y `enRango` en el archivo entregado | **0** apariciones |
| `tieneFormaDePan`, `sinIdentificadoresExactos`, `hayVentanaConLuhn`, `pasaLuhn`, `esHex` y `tieneLetraHex` son idénticos a b36bd99 | Extraje cada método por llaves balanceadas con `probe\metodos.py` y lo comparé contra `git archive b36bd99` | **IGUAL** los 6 (833, 1827, 429, 356, 153 y 137 caracteres). `SEPARADORES`, `SEPARACION_MAXIMA` y `SECUENCIA_PAN` también son iguales |
| Producción sin cambios | `git diff b36bd99 -- backend/src/main \| wc -l` y `diff -rq backend/src/main` contra mi snapshot de la ronda 2 | **0** líneas. `main` es igual al de la ronda 2 |
| `DetectorPan`, `DetectorPanTest`, `pom.xml` y workflows sin cambios en esta ronda | `cmp` contra mi snapshot de la ronda 2 | Los 5 archivos son iguales (`DetectorPan.java`, `DetectorPanTest.java`, `devsecops.yml`, `ci.yml` y `pom.xml`) |
| Única exclusión temporal | Lectura de `:208-212`, `:253-281` y `:351-380` | `CAMPOS_TEMPORALES` solo se aplica en `eventoTieneFormaDePan` (`:266`, `:272`), y esa función solo la usa `barrer()` en `COLUMNA_OUTBOX` (`:370`). El resto de columnas, `jsonb` incluidos, pasa por `tieneFormaDePan` tal cual |
| Nada temporal en el repo | `grep -rIlE 'ClassOrderer\|testclass\.order\|Zzz\|OrdenCi\|Sonda\|CONTRAPRUEBA\|assertThat\(true\)\.isFalse\|MethodOrderer\|@Disabled\|MUTANTE\|AUDITOR-'` sobre `backend/src`, `backend/pom.xml` y `.github` | **0** archivos. `git status` solo muestra los 4 archivos modificados y `docs/auditorías/`. Lo ignorado es `backend/target/` (ver R3-H04) y los dos `.log` de evidencia |

Diff acumulado frente a b36bd99: 4 archivos, +537/−66. En esta ronda solo cambiaron `SinPanIntegracionTest.java` y
`docs/arquitectura.md:193`.

## R3.3 Evidencia ejecutada (resultados reales)

**Snapshot nuevo:** `C:\Users\sebas\AppData\Local\Temp\claude\65e6b03abaaf1487\5fb98da3-281d-4361-9afe-a9c17d62f9da\scratchpad\audit-ci-claude-r3\actual`.
- Copia del worktree sin `.git`, `target/`, `data/`, `build/`, `.dart_tool/`, `.idea/` ni `node_modules/`.
- `diff -rq backend/src` contra el worktree no da diferencias, ni antes ni al terminar.
- La base es `git archive b36bd99`, en `…\audit-ci-claude-r3\base`.

**Condiciones:**
- No corrí Maven en el worktree, no usé los puertos 8080/8090 (las pruebas usan puerto aleatorio) y no toqué ningún `backend/data`.
- Linux = contenedor `eclipse-temurin:21-jdk` (OpenJDK 21.0.13.1), `--user 1000:1000`, `TZ=America/Caracas`, con `backend/` montado en
  solo lectura y copiado a `/tmp/b`.
- **Desviación declarada:** el wrapper `mvnw` no pudo instalar Maven en el contenedor. Descarga y extrae `apache-maven-3.9.9`, pero
  termina en `ClassNotFoundException: org.codehaus.plexus.classworlds.launcher.Launcher`, con y sin volumen de caché, y la falla es
  reproducible. Por eso monté en solo lectura la distribución local de **Maven 3.9.9** (la misma versión que fija
  `.mvn/wrapper/maven-wrapper.properties`) en `/opt/maven` y corrí `mvn -B …`. En Windows sí usé `mvnw.cmd`.
- Logs en `…\audit-ci-claude-r3\logs\`. Sondas en `…\probe\` y `…\probe2\`. Mutantes en `…\mut\`, generados por `…\mutar.py`. Scripts de
  corrida: `…\linux.sh` y `…\mutantes.sh`.
- Al terminar, `docker ps -a` no mostró ningún contenedor `audit*`.

| # | Comando | Resultado real |
|---|---|---|
| R3-E1 | Snapshot · Windows · `cd backend && mvnw.cmd -B verify` | **Tests run: 275, Failures: 0, Errors: 0, Skipped: 1 · BUILD SUCCESS** (1:31 min, rc=0). SinPan 19/19, DetectorPanTest 10/10, ArquitecturaTest 6/6, OE4 1/1. La omitida es `EvaluacionLlmVivoTest` (`win-verify-r3.log`) |
| R3-E2 | Snapshot · Linux · `mvn -B verify`, orden por defecto de surefire (el que en la ronda 1 reprodujo las 6 fallas de CI sobre b36bd99) | **275/0/0/1 · BUILD SUCCESS** (2:21 min). SinPan 19/19, DetectorPanTest 10/10, ArquitecturaTest 6/6, OE4 1/1; `diff contra /src: 0` (`linux-verify-r3.log`). La línea final `rc=` falta porque edité `linux.sh` mientras corría y bash dio un error de sintaxis **después** de Maven. El `BUILD SUCCESS` de Maven es la evidencia |
| R3-E3 | Snapshot · Linux · `mvn -B test -Dsurefire.runOrder=reversealphabetical` | **275/0/0/1 · BUILD SUCCESS** (1:20 min, rc=0). SinPan 19/19 (`linux-reverso-r3.log`) |
| R3-E4 | Sonda masiva sin BD (`probe\Probe.java`) con el detector entregado copiado **literalmente** (`probe\extraer.py` extrae `SEPARADORES`, `SEPARACION_MAXIMA`, `JSON_ESTRICTO` y los 9 métodos), con Jackson **3.1.7** del classpath real. Semilla 20261127, 20 000 casos por forma | Ver R3.3.1 (`sonda-masiva-r3.log`) |
| R3-E5 | Mi sonda de la ronda 2 (F01-F35, F25-F27 y falsos positivos), con dos detectores: `eventoTieneFormaDePan(MovimientoRegistrado, ·)`, que es el camino del outbox, y `tieneFormaDePan`, que es el de las demás columnas | Ver R3.3.2 (`sonda-F01-F35-r3.log`) |
| R3-E6 | Casos de borde dirigidos (`probe\Edge.java`, `probe\Nfe.java`) | Ver R3-H01…H03 (`bordes-r3.log`) |
| R3-E7 | 9 contrapruebas propias en Linux, cada una con `mvn -B test -Dtest=SinPanIntegracionTest` sobre una copia mutada | Ver R3.3.3 (`linux-mutantes-r3.log`, `mut-<M>.log`) |

### R3.3.1 Sonda masiva sobre el barrido del outbox: ¿pasa algún PAN?

En cada forma, "crudo" es el barrido de b36bd99 sobre el texto: `tieneFormaDePan` tiene el mismo cuerpo, así que lo comparo
directamente. "Regresión" es crudo `true` y R3 `false`.
- Los PAN tienen Luhn válido, largos de 13 a 19 y prefijos 4, 51, 55, 2221, 34, 37, 6011, 3528 y 62.
- Van agrupados sin separador o con `' '`, `-`, `.`, `_`, `,`, doble espacio o `' - '`.
- El tipo es `MovimientoRegistrado`, salvo donde la tabla indica otro.

| Forma | Crudo b36bd99 | **Oculto R3** | Regresión |
|---|---|---|---|
| K1-K2: PAN en una **clave**, a profundidad 1 y anidada (2-40) | 20000 | **0** | 0 |
| S1-S2: PAN en un **texto**, a profundidad 1 y anidado (1-60) | 20000 | **0** | 0 |
| S3: texto con dígitos o separadores escritos como **`\uXXXX`** y `/` como `\/` | 145 | **0** | 0 |
| S4: texto con **`\"`** alrededor del PAN | 20000 | **0** | 0 |
| N1-N2: **entero** (también negativo) | 20000 | **0** | 0 |
| N3-N4: **decimal**, con el punto al azar y con ceros finales | 20000 | **0** | 0 |
| N5-N6: **exponencial** `d.ddd(E\|e)(+\|-)n` y `<PAN>e±n` | 20000 | **0** | 0 |
| N7: **ceros a la izquierda** (`00<PAN>`, JSON inválido que cae al crudo) | 20000 | **0** | 0 |
| N8: `0.<1-12 ceros><PAN>` | 20000 | **0** | 0 |
| N9: número de más de 1000 dígitos (supera `StreamReadConstraints` y cae al crudo) | 20000 | **0** | 0 |
| A1-A2: **arreglo** de números agrupados (`,` / `, ` / `,  `), a profundidad 1 y anidado | 16223 / 18975 | 2885 / 1025 | **0** (*) |
| T1: `fechaHora` **anidado** (profundidad 2-30) con un ISO cuyo tramo `SS\|f9\|HH` pasa Luhn | 20000 | **0** | 0 |
| T2-T3: el mismo ISO en el `fechaHora` de un tipo **no listado** (`KycResuelto`) y con tipo `null` | 20000 | **0** | 0 |
| T4-T7: `fechaHora` con un valor **no ISO** (PAN agrupado; fracción = PAN; mes 13, día 32, 30 de febrero, hora 24; ISO con prefijo o sufijo) | 20000 | **0** | 0 |
| T9-T10: `fechaHora` como número, como objeto o como arreglo | 20000 | **0** | 0 |
| D1-D4: **clave duplicada**, también con el PAN primero, anidada y duplicada por escape (`fecha\u0048ora`) | 20000 | **0** | 0 |
| G1-G2: **basura final** y dos objetos seguidos | 20000 | **0** | 0 |
| J1: **JSON inválido** (comilla simple, coma final, comentario, truncado, `NaN`) | 20000 | **0** | 0 |
| J2: raíz que no es objeto (arreglo, texto, número, arreglo con un `fechaHora` Luhn) | 20000 | **0** | 0 |
| J3: **1200 niveles** de anidamiento (supera el límite y cae al crudo) | 20000 | **0** | 0 |
| J4: BOM o espacios iniciales | 20000 | **0** | 0 |
| **Total** | | | **0 regresiones** |

(*) Los "ocultos" de A1-A2 son un artefacto de mi generador. Cuando un grupo empieza en `0`, lo escribo como `-<grupo sin ceros>` para
que el JSON sea válido, y así deja de ser el PAN: el crudo de b36bd99 tampoco lo ve. La columna de regresiones da 0.

**Falsos positivos.** Probé eventos legítimos de los 3 tipos con fracción de 9 dígitos y `-04:00`:
- detector entregado: **0/20000**;
- detector de b36bd99: 2018/20000. Esa es la causa raíz del CI, que queda resuelta (R3-E5).

**Residual declarado C-15** (ISO en el `fechaHora` tipado, a profundidad 1, con el tramo `SS|f9|HH` Luhn de 13): oculto **20000/20000**.
Así está previsto. El mismo ISO en `descripcion`, en el `fechaHora` de `KycResuelto` o en un `fechaHora` anidado da 0/20000 en los
tres casos.

### R3.3.2 Sonda de la ronda 2 (F01-F35) con el detector entregado

- **F01-F24 y F28-F35:** **0** ocultos en el camino del outbox y 0 en el de las demás columnas, en todas las envolturas: texto,
  `{"nota":…}`, `{"fechaHora":…}` con valor entero, arreglos, escapes `\"`, comillas adyacentes y `jsonb` con espacios.
- **F18 y F32-F35** solo los pierde el `DetectorPan` de **producción** (14236 y 20000). Es C-13, preexistente y derivado al paquete R-02.
- **F25** (PAN de 13 escrito como fecha-hora completa): en mi sonda la envoltura es `{"fechaHora":"…"}`.
  - El camino del outbox con tipo `MovimientoRegistrado` lo oculta (**20000**). Es exactamente C-15.
  - El detector general lo marca (0 ocultos).
  - Si la clave es `descripcion` (la forma M1 de la ronda 2), el outbox lo marca: 0/20000 ocultos.
- **F26-F27** (hex de 32 y UUID): 20000, igual que en b36bd99 y en producción. Es C-12, preexistente y derivado.
- **PAN solo, sin contexto:** 0/20000 sin marcar.

### R3.3.3 Contrapruebas propias (Linux, solo en la copia del contenedor)

| Mutante | Cambio | Esperado | Resultado real |
|---|---|---|---|
| **M-R3a** | `CAMPOS_TEMPORALES` excluye además `descripcion` de `MovimientoRegistrado`, un campo que **no es temporal** | Falla la paridad, y T2 y T3 dejan de detectarse | **19 pruebas, 2 fallas:** la paridad (`:931`) y `…BarreTodoLoDemas…:895`, con **T2 y T3** listados |
| **M-R3b** | La lista nombra `fecha` en lugar de `fechaHora` en `MovimientoRegistrado`: un renombre no reflejado | Fallan la paridad y F1 | **19, 2 fallas:** la paridad (`:931`) y `[F1 outbox]` (`:835`) |
| **M-R3c** | **Main:** se agrega `record EventoAuditorR3(long idUsuario, Instant cuando)` a `EventosCofre` (un componente temporal nuevo) | Falla la paridad | **19, 1 falla:** la paridad. `but was` incluye `EventosCofre$EventoAuditorR3=[cuando]` |
| **M-R3c2** | **Main:** se agrega un record con un `java.time.Duration` | Debe obligar a decidir | **19, 1 falla:** `:923 [tipo de java.time sin decidir: …EventoAuditorR3b.plazo]` |
| **M-R3d** | **Main:** se renombra `UsuarioRegistrado.fechaHora` a `fechaAlta` y la lista no se toca | Fallan la paridad y la exclusión de ese tipo | **19, 3 fallas:** la paridad, F2 `UsuarioRegistrado` (`:839`) y el control de integración por `barrer()` (`:987`, "F1 en el outbox… campo temporal tipado") |
| **M-R3e** | La exclusión deja de exigir profundidad 1: también salta un `fechaHora` ISO anidado | Fallan T7b y T7c | **19, 1 falla:** `:898`, con **T7b y T7c** |
| **M-R3f** | La exclusión deja de exigir un ISO válido (`esFechaHoraIsoConZona` se quita) | Fallan T6 y "mes 13" | **19, 2 fallas:** **T6** (`:895`) y `[mes 13 en el campo tipado]` (`:789`) |
| **M-R3g** | Orden por nombre de método; `assertThat(true).isFalse()` justo **antes** de asignar `idPago`; prueba final `zzzAuditorR3PagoTdcLimpio`, que cuenta filas y exige `barrer()` vacío | Solo falla la forzada y `pago_tdc` queda limpio (E-6) | **20, 1 falla** (`:1022`, la forzada). `AUDITOR-R3 pago_tdc con la referencia PAN = 0 ; limpiadas = 1` |
| **M-R3h** | M-R3g **sin** la limpieza por valor de E-6 | La contraprueba debe detectarlo | **20, 3 fallas:** la forzada, `unaRespuesta…:738` (barrido global) y `zzz…:1072`. `con la referencia PAN = 1 ; limpiadas = 0`. M-R3g no es tautológica |

**Conclusiones (punto 3 del encargo):**
- La paridad por reflexión falla si un record **agrega** un campo temporal (M-R3c) o un tipo de `java.time` no previsto (M-R3c2).
- También falla si se **renombra** el campo, tanto en el record (M-R3d) como en la lista (M-R3b).
- Y falla si se excluye un campo **que no es temporal** (M-R3a).
- **Límite de cobertura, aceptable:** la paridad solo mira las 5 clases de `CLASES_DE_EVENTOS`. Un evento de una sexta clase no la hace
  fallar, pero tampoco está en la lista, así que se barre entero: el error posible es un falso positivo, nunca un falso negativo.

**Punto 4:** reproduje M-E3e/M-E3e2 del Carpintero como M-R3g/M-R3h, con la misma falla forzada. Las demás contrapruebas son nuevas y
cubren lo que la tabla 9.4.1 no tocaba (profundidad, validez ISO, renombres y tipos nuevos en `main`).

**Punto 5, limpieza de E-17 (`:1040-1049`).**
- El `UPDATE … WHERE referencia_suiche = :r` corre siempre, dentro del `finally` exterior y después de la limpieza por `idPago`.
- Es efectivo aunque `idPago` siga en `null` (M-R3g), y discrimina (M-R3h).
- Detalle menor, que no registro como hallazgo: si el primer `UPDATE` lanzara una excepción, el segundo no correría.

## R3.4 Documentación (punto 6)

- **`docs/arquitectura.md:193`: veraz.**
  - Coincide con el código en las máscaras de UUID y hex, en el modo estricto con vuelta al crudo, en el barrido de claves, textos y
    números y en la exclusión tipada de los 3 campos, a profundidad 1 y según el `event_type`.
  - La lista está verificada por reflexión.
  - "Residual: ese valor, con una ventana máxima de 13 dígitos, no se barre" se sostiene: ver R3-H01, la ventana efectiva sigue siendo
    13.
- **`docs/arquitectura.md:194`:** no cambió en esta ronda y no afirma ningún verde de Actions.
- **`-cambios.md` §9:** comprobé una a una las líneas citadas: `:109`, `:154`, `:208`, `:226`, `:253`, `:266`, `:283`, `:293`, `:370`,
  `:388`, `:599`, `:763`, `:799`, `:829`, `:853`, `:912`, `:967-988` y `:1040-1047`.
  - Mis conteos coinciden con los declarados: 275/0/0/1 en Windows y en Linux con los dos órdenes, y SinPan 19/19.
  - N = 3 `@Test` nuevos. Lo comprobé con el diff: 16 + 3 = 19.
  - No vi ninguna afirmación de un verde de Actions.
- **`-cambios.md` §6 (`:181-183`), §9.7 (`:546`) y Javadoc `:249-251`:** dicen "la ventana `SS|fracción de 9|HH` = 13 dígitos con
  desfase negativo". Es incompleto (R3-H01).
- **`:224`, `:241` y `-cambios.md:406-408`:** dicen que los números "conservan todos los dígitos del literal". Es inexacto para los ceros
  a la izquierda en notación científica (R3-H02).
- **`:258-262` y `-cambios.md` §9.1.3:** "si no parsea, se barre el crudo" no cubre `NumberFormatException` (R3-H03).

## R3.5 Hallazgos de la ronda 3

| ID | Severidad | Archivo:línea | Regla | Resumen |
|---|---|---|---|---|
| R3-H01 | BAJO | `SinPanIntegracionTest.java:249-251`, `:272`, `:283-290`; `-cambios.md:181-183`, `:546` | R-02 (oráculo CP-SEG-05), AGENTS §2.H | El residual C-15 tiene una **segunda** forma de 13 dígitos, con cualquier desfase: un año extendido `±YYYYYYYYY-MM-DD`. Además, el parseo acepta un año de 10 dígitos con cero (`+0…`), que el serializador nunca escribe |
| R3-H02 | INFO | `SinPanIntegracionTest.java:306`, `:320`; `:224`; `-cambios.md:406-408` | R-02 (equivalencia con b36bd99) | `BigDecimal.toString()` en notación científica pierde los ceros a la izquierda: una ventana que solo pasa Luhn con ceros delante (≤12 dígitos significativos) deja de verse |
| R3-H03 | INFO | `SinPanIntegracionTest.java:258-262` | Calidad del oráculo | Un exponente fuera de rango (`1e9999999999`) lanza `NumberFormatException`, que no es `JacksonException`: el barrido lanza en lugar de caer al crudo. Es fail-safe |
| R3-H04 | INFO | — | — | Confirmaciones: C-10 y C-11 cerrados; E-5…E-8 cumplidos; 0 regresiones; `backend/target/` ignorado en el worktree |

### R3-H01 · BAJO · El residual C-15 tiene otra forma de 13 dígitos

- **Evidencia (R3-E6, `bordes-r3.log`):**
  - `DateTimeFormatter.ISO_OFFSET_DATE_TIME` acepta un año extendido con signo, de hasta 10 dígitos.
  - Con el tipo `MovimientoRegistrado`:
    - `{"fechaHora":"+426887968-11-11T11:11:11Z"}`: crudo b36bd99 `true`, entregado `false`. El tramo `426887968-11-11` da 13 dígitos y
      `4268879681111` pasa Luhn.
    - Lo mismo con `+05:30`: `false`. No depende de que el desfase sea negativo.
    - `"+0426887968-11-11T…Z"`: también `false`. Esa ventana tiene 14 dígitos, pero empieza en `0`, así que equivale en Luhn a la de 13.
  - Control: la misma cadena en `descripcion` da `true`.
  - El serializador real de Jackson 3 **sí** escribe años extendidos: `{"fechaHora":"+411111111-11-11T11:11:11.111111111-11:11:11"}`.
    No escribe nunca `+0…` ni desfases sin `:` (los probé: `-0005`, `-111111` y `-1111` **no** parsean).
  - Conclusión: la ventana efectiva máxima sigue siendo **13**, y ningún PAN de 15 a 19 dígitos cabe.
- **¿Es alcanzable?** Hoy no. Verificado en código:
  - `UsuarioRegistrado` y `PagoSolicitado` toman la fecha del `Reloj`.
  - En `MovimientoRegistrado`, el movimiento se inserta en `consolidacion.movimiento.fecha_hora TIMESTAMPTZ` **antes** de publicar
    (`ServicioSincronizacion.java:94-97`; `PersistenciaConsolidacionJdbc.java:158-163`), y el evento solo sale si el INSERT devuelve
    un id.
  - PostgreSQL limita el año a 294276. Con 6 dígitos, el tramo es `YYYYYY|MM|DD` = 10. Un año de 9 dígitos hace fallar el INSERT y la
    transacción, así que no se publica nada.
- **Qué está mal:**
  - El Javadoc de `:249-251` y `-cambios.md` §6 y §9.7 describen el residual solo como "`SS|fracción de 9|HH` = 13 dígitos con
    desfase negativo". Es incompleto.
  - La exclusión acepta más formas de las que el serializador produce. Por ejemplo, `+0…` existe solo porque el parseo es más amplio
    que la escritura.
  - `arquitectura.md:193` ("ventana máxima de 13 dígitos") sigue siendo correcto.
- **Por qué BAJO:** es la misma capacidad máxima declarada (13), en una forma que hoy no es alcanzable por la cota de `TIMESTAMPTZ`. No
  cambia el veredicto sobre C-10.
- **Recomendación** (una de las dos):
  - **(a) Redacción.** Javadoc y `-cambios.md`: "capacidad máxima: una ventana de 13 dígitos (`SS|f9|HH` con desfase negativo, o un año
    extendido `YYYYYYYYY|MM|DD`)".
  - **(b) Endurecer (2-3 líneas, solo en la prueba).** Excluir solo la forma canónica que escribe el serializador, con año de 4
    dígitos: `valor.length() > 4 && valor.charAt(4) == '-' &&
    DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(OffsetDateTime.parse(valor)).equals(valor)`. Con eso desaparece la forma del año y
    el residual queda en una sola forma.
- **Test sugerido:** fijar `eventoTieneFormaDePan(MOVIMIENTO, "{\"fechaHora\":\"+426887968-11-11T11:11:11Z\"}")`:
  - con (a), como `isFalse()` y la etiqueta "residual C-15 documentado";
  - con (b), como `isTrue()`.

### R3-H02 · INFO · Los ceros a la izquierda se pierden en notación científica

- **Evidencia:** para `X12 = 469665815640`, un número de 12 dígitos con Luhn válido:
  - `{"m":0.00000469665815640}` (5 ceros): crudo `true`, R3 `true`;
  - con **6 a 9 ceros**: crudo `true`, R3 **`false`**.
- **Causa:** `BigDecimal.toString()` pasa a notación científica cuando el exponente ajustado es menor que −6: `4.69665815640E-7`.
  Desaparecen los ceros que el crudo usaba para formar la ventana de 13, `0469665815640`.
- **Alcance:** solo afecta a ventanas que necesitan ceros delante, es decir, a números de 12 dígitos significativos o menos. Ningún PAN
  real (13 a 19 dígitos, que nunca empieza en 0) se pierde: N3-N8 dan 0 ocultos en 20000 por forma.
- **No es alcanzable:** ningún record de `*/api/Eventos*.java` tiene `double`, `float` ni `BigDecimal`
  (`grep -n "double\|float\|BigDecimal"`: sin coincidencias; R-01), y Jackson escribe los `long` como enteros.
- **Qué falla:** contradice "conservar todos los dígitos del literal" (`:224`, `-cambios.md:406-408`), y es la única diferencia formal
  frente a b36bd99 que encontré fuera de C-15.
- **Recomendación opcional:** en `:306` y `:320`, barrer `bd.toPlainString()` cuando `Math.abs(bd.scale()) <= 1100`. El límite ya lo
  acota `maxNumberLength` = 1000, y evita una cadena gigante con exponentes enormes. Si no se cumple, usar `toString()`. Si no se
  cambia, ajustar la frase del Javadoc.
- **Test sugerido:** `assertThat(eventoTieneFormaDePan(MOVIMIENTO, "{\"m\":0.000000469665815640}")).isTrue()`, junto a
  `pasaLuhn("0469665815640")`.

### R3-H03 · INFO · `NumberFormatException` no cae al texto crudo

- **Evidencia (`bordes-r3.log`, `Nfe.java`):** `JSON_ESTRICTO.readTree("{\"m\":1e9999999999}")` lanza
  `java.lang.NumberFormatException: … value exceeds limits` (`BigDecimalParser._parseFailure`). Lo mismo pasa con `1e-9999999999`,
  `1E+2147483648` y `0.0e-99999999999`.
- **Efecto:**
  - El `catch (JacksonException e)` de `:260` no la atrapa, así que `eventoTieneFormaDePan` lanza y `barrer()` aborta.
  - La prueba quedaría en **error**. Es fail-safe: nunca un verde con un PAN oculto.
  - No es alcanzable, porque el serializador no escribe exponentes.
- **Qué falla:** no coincide con el Javadoc ("si no parsea… se barre el texto crudo").
- **Recomendación opcional:** `catch (JacksonException | NumberFormatException | ArithmeticException e) { return tieneFormaDePan(json); }`.
- **Test sugerido:** `assertThat(eventoTieneFormaDePan(MOVIMIENTO, "{\"m\":1e9999999999,\"d\":\"4111 1111 1111 1111\"}")).isTrue()`.

### R3-H04 · INFO · Confirmaciones

- **C-10 cerrado** (E-5):
  - No queda ninguna heurística por forma.
  - El detector general es idéntico a b36bd99.
  - El outbox se decodifica en modo estricto.
  - La única exclusión es por tipo, a profundidad 1, con valor ISO válido y según el `event_type`.
  - Las cuatro manifestaciones de la ronda 2 se detectan: M1 = T3 y F25 con `descripcion`; M2 = T1 y S4; M3 = T4 y K1; M4 = T5 y el
    detector general.
  - 0 regresiones con PAN reales en 37 formas × 20 000 y en F01-F35.
- **C-14 cerrado de paso:** S3 (`\uXXXX`) da 0 ocultos, cuando el crudo solo veía 145/20000.
- **C-11 cerrado** (E-6): lo prueban M-R3g y M-R3h.
- **E-7 y E-8:** se cumplen, salvo las imprecisiones de R3-H01…H03. Los conteos están reproducidos en Windows y en Linux con dos
  órdenes.
- **La causa raíz del CI sigue resuelta:** 0/20000 falsos positivos, y Linux verde en el orden por defecto y en el inverso.
- **Estado de mis hallazgos de la ronda 2:**
  - R2-H01 (residual de 13, M1) queda **cerrado**: ahora es T3 y se detecta.
  - R2-H02 queda **cerrado** (C-11).
  - R2-H03 y R2-H04 siguen iguales: son preexistentes y van al paquete R-02.
- **`backend/target/`:** existe en el worktree y está ignorado por git. Viene de la corrida Windows del Carpintero en el worktree
  (`-cambios.md` §9.4, fila 1). No entra al repo; basta con no hacer `git add -f`.

## R3.6 NO EJECUTADO (con motivo)

- **Orden exacto de CI con `ClassOrderer`:** no lo repetí. El Carpintero lo declara verde (`linux-orden-ci-r3.txt`: 275/0/0/1), y
  yo corrí el orden por defecto (el que reprodujo las 6 fallas en la ronda 1) y el inverso.
- **`mvnw` dentro del contenedor:** lo sustituí por la misma versión de Maven, 3.9.9, por la falla del wrapper (ver R3.3).
- **`mocks/simuladores ./mvnw test`, `flutter analyze/test`:** no los ejecuté porque el diff no toca `mocks/`, `mobile/` ni producción.
- **`python scripts/prueba_e2e.py`:** necesita los servicios en 8080/8090, que están prohibidos para esta auditoría.
- **Workflows reales de GitHub Actions (`ci` y `devsecops`, incluido ZAP):** necesitan el push del usuario (CI-02).

## R3.7 Veredicto y condiciones

**APROBADO CON OBSERVACIONES** (ronda 3): 0 CRÍTICO, 0 ALTO, 0 MEDIO, 1 BAJO (R3-H01) y 3 INFO (R3-H02…H04).

- **Sobre los hallazgos:**
  - **C-10 (ALTO) queda cerrado con evidencia ejecutada.** No hay bloqueantes de mi parte.
  - R3-H01 pide corregir la redacción del residual (opción a) o endurecer la exclusión a la forma canónica (opción b). Son
    2-3 líneas solo en la prueba.
  - R3-H02 y R3-H03 son opcionales.
- **Estado del ciclo:** falta la auditoría de Codex de la ronda 3. Por CLAUDE.md §6, no se puede declarar `APROBADO` con una sola
  auditoría.
- **Criterio práctico final, después del push:**
  - `ci` en verde: Núcleo, Simuladores, App, Evaluación IA y Entrega;
  - `devsecops` en verde: SAST, Secretos, SCA y DAST.


---

# Ronda 4 (Fase E, mínima: H-05 de Codex)

**Fecha:** 2026-11-28 · **Copia auditada:** `C:\dev\Fintech`, rama `s3-entrega`, HEAD `34a940c` (la ronda 3 está en `869e586`), diff sin
commit. Se audita junto con el paquete `2026-11-27-r02-texto-externo` (M-02): el árbol y la suite son los mismos, y cada paquete tiene su
veredicto.
**Insumos:**
- `-cambios.md` §10, junto con su cabecera, §6 y la corrección del §9.1;
- las rondas 1-3 de Codex (H-05, H-06 y H-07);
- `-cierre.md`;
- mis rondas 1-3.

**Independencia:** no leí ningún informe de Codex de la ronda 4.
**Veredicto de la ronda 4:** **APROBADO CON OBSERVACIONES** (0 CRÍTICO, 0 ALTO, 0 MEDIO, 0 BAJO, 3 INFO).

H-05 queda cerrado con evidencia ejecutada. En la familia de cargas que lo provoca, la ronda 3 tenía **246** regresiones en 50 000
frente a b36bd99; la ronda 4 tiene **0**. Repetí la batería masiva de la ronda 3 y no hay ninguna regresión en las 37 formas. C-15 queda
documentado con precisión. Este paquete es el oráculo de R-02 (seguridad): por CLAUDE.md §6, no queda `APROBADO` sin la ronda 4 de Codex.

## R4.1 Criterios estáticos (verificado en el código)

| Criterio | Cómo lo verifiqué | Resultado |
|---|---|---|
| El detector general no cambia | `metodos.py` (extracción por llaves balanceadas) contra `b36bd99` y contra `869e586` | `tieneFormaDePan`, `sinIdentificadoresExactos`, `hayVentanaConLuhn`, `pasaLuhn`, `esHex` y `tieneLetraHex`: **IGUAL** (833, 1827, 429, 356, 153 y 137 caracteres). `SEPARADORES`, `SEPARACION_MAXIMA` y `SECUENCIA_PAN` también son iguales. La máscara de fechas sigue sin existir (0 apariciones) |
| Cambio acotado al barrido del outbox | `git diff HEAD -- …/SinPanIntegracionTest.java` | `JSON_ESTRICTO` ya no activa `USE_BIG_INTEGER_FOR_INTS` ni `USE_BIG_DECIMAL_FOR_FLOATS` ni desactiva `STRIP_TRAILING_BIGDECIMAL_ZEROES`: el árbol **solo valida** (`:231-234`). `nodoTieneFormaDePan` se reemplaza por `tokensTienenFormaDePan` (`:293-335`), que recorre los tokens de la misma carga con `JSON_ESTRICTO.createParser` (`:278`) y barre cada número por `JsonParser.getString()`, es decir, el texto literal. Hay 2 `@Test` nuevos (`:939`, `:966`) y se amplía el control transaccional (`:1063-1073`). `CAMPOS_TEMPORALES`, la paridad por reflexión, F1/F2, T1-T13 y E-17 no cambian |
| Lógica del recorrido por tokens | Lectura de `:293-335` | Es correcta. La exclusión solo vale a profundidad 1 (`abiertos.size() == 1`), con un nombre de la lista y un valor `VALUE_STRING` ISO; con cualquier otro valor cae al barrido normal. En un arreglo, los números seguidos se acumulan por coma y se barren al llegar a otro elemento o al cierre; el cierre de un objeto no consume la unión. `STRICT_DUPLICATE_DETECTION` llega al parser porque sale del mismo `JsonMapper` |
| Producción | `git diff HEAD -- backend/src/main` | Solo hay cambios del paquete R-02; nada de esta ronda |
| Líneas citadas en `-cambios.md` §10 | Las comprobé una a una (`:231`, `:263`, `:293`, `:930`, `:939`, `:944`, `:966`, `:1063-1073`) | Correctas. Solo `:286-291` apunta al Javadoc de `tokensTienenFormaDePan` y no a la llamada a `createParser` (`:278`). Es un detalle sin efecto |

## R4.2 Evidencia ejecutada (resultados reales)

**Snapshot nuevo, el mismo del paquete R-02:**
- `…\scratchpad\audit-r02-claude\snap`, con `diff -rq backend/src` igual al worktree, al empezar y al terminar.
- Logs en `…\audit-r02-claude\logs\`.
- **Condiciones y desviación** (Maven 3.9.9 local en el contenedor, porque `./mvnw` no arranca): las mismas declaradas en
  `2026-11-27-r02-texto-externo-auditoria-claude.md` §3.

| # | Comando | Resultado real |
|---|---|---|
| R4-E1 | Windows · `mvnw.cmd -B verify` | **294/0/0/1 · BUILD SUCCESS** (1:47 min). `SinPanIntegracionTest` **21/0**, `ArquitecturaTest` 6/0, OE4 1/0, `DetectorPanTest` 10/0 (`win-verify.log`) |
| R4-E2 | Linux · `mvn -B verify`, orden por defecto | **294/0/0/1 · BUILD SUCCESS** (2:21 min); SinPan 21/0 (`linux-ambos.log`) |
| R4-E3 | Linux · `mvn -B verify -Dsurefire.runOrder=reversealphabetical` | **294/0/0/1 · BUILD SUCCESS** (1:27 min); SinPan 21/0 |
| R4-E4 | Mi batería masiva de la ronda 3 (`Probe.java`, sin cambios) contra el detector entregado, copiado **literalmente** (`extraer4.py` → `DetR4.java`), con Jackson 3.1.7. Semilla 20261127, 20 000 casos por forma | Ver R4.3 (`sonda-masiva-r4.log`) |
| R4-E5 | Sonda dirigida a H-05 (`H05.java`): 50 000 arreglos cuyo PAN solo está completo en el **literal** de 2-4 números (enteros, `0.ddd…` con ceros iniciales y finales, decimales, negativos y `ne-<trozo>`). Compara crudo b36bd99, ronda 3 (`DetR3`, copia literal de `869e586`) y ronda 4. Semilla 20261128 | Ver R4.3 (`sonda-h05-r4.log`) |
| R4-E6 | Casos de borde de la ronda 3 (`Edge.java`): año extendido, ceros iniciales en notación científica, exponentes fuera de rango y uniones de arreglos | Ver R4.3 (`bordes-r4.log`) |
| R4-E7 | 2 contrapruebas propias (`mutar.py MX5 MX6`), cada una con `mvnw.cmd -B -o test -Dtest=SinPanIntegracionTest` sobre una copia mutada | Ver R4.4 |

## R4.3 Resultados de las sondas

**Batería masiva de la ronda 3 (R4-E4):**
- **0 regresiones** frente a b36bd99 en las 37 formas: claves, textos con escapes y `\"`, enteros, decimales, exponentes, ceros a la
  izquierda, más de 1000 dígitos, arreglos, `fechaHora` anidado, no ISO o de otro tipo, claves duplicadas, basura final, JSON inválido,
  raíz que no es objeto, 1200 niveles y BOM.
- Las cifras de "ocultos" coinciden con las de la ronda 3, forma por forma. Los únicos son los de A1-A2 (2885 y 1025), un artefacto ya
  explicado de mi generador (un grupo que empieza en 0 se escribe `-…`) en el que el crudo tampoco lo ve.
- **Falsos positivos** en eventos legítimos de los 3 tipos, con una fracción de 9 dígitos y `-04:00`: **0/20 000**. La causa raíz del CI
  sigue resuelta.
- **Residual C-15** (`SS|f9|HH` Luhn de 13 en el `fechaHora` tipado): oculto 20 000/20 000, que es lo declarado.

**Sonda H-05 (R4-E5)**, con N = 50 000:

| Detector | Detectados por el crudo b36bd99 | Ocultos | **Regresiones frente a b36bd99** |
|---|---|---|---|
| Ronda 3 (`869e586`) | 48 815 | 1 355 | **246** (ej.: `{"x":{"y":[9E-4,-4.966030400725]},…}`) |
| **Ronda 4 (entregado)** | 48 815 | 1 185 | **0** |

Los 1 185 ocultos de la ronda 4 tampoco los ve el crudo, por ejemplo cuando la `e` de un exponente corta el tramo. No son regresiones.

**Casos dirigidos (R4-E5/E6), en el orden crudo b36bd99 → ronda 3 → ronda 4:**

| Caso | crudo b36bd99 | Ronda 3 | Ronda 4 | Lectura |
|---|---|---|---|---|
| Regresiones de Codex: `{"a":[4002,0.00000000000]}` y `{"a":[1e-4002,0.00000000000]}` | true | false | **true** | **H-05 cerrado** |
| Controles de Codex: `{"a":4002e12}` y `{"a":[4002,0E-11]}` | false | false | false | Sin cambio |
| Mi R3-H02: `{"m":0.000000469665815640}` (6 ceros) y `…0.0000000469…` (7) | true | false | **true** | R3-H02 cerrado de paso |
| Mi R3-H03: `1e9999999999`, `1e-9999999999` y `1E+2147483648` junto a un PAN | true | **`NumberFormatException`** | **true** / false (igual que el crudo) | R3-H03 cerrado de paso. El árbol ya no usa `BigDecimal` y el barrido no convierte el número |
| Arreglos: `[4111 ,1111 ,1111 ,1111]`, `[4111,-1111,…]`, `[4111.1111,1111.1111]` y `[1,2,3,4111…]` | true | true | true | Paridad |
| Cortes de la unión: `null` en medio, texto en medio, `[[…],[…]]`, objeto en medio y dos arreglos | false | false | false | Paridad |
| Año extendido `+426887968-11-11T…Z` (Luhn de 13) en el `fechaHora` tipado | true | false | false | Es el residual C-15 (b), ya documentado |

## R4.4 Contrapruebas propias

Las dos son distintas de la M-H05 del Carpintero, que usa `getDecimalValue()`.

| Mutante | Cambio | Esperado | Resultado real |
|---|---|---|---|
| **MX5** | Los literales seguidos de un arreglo se unen con `\|` (que no es separador) en vez de `,` | Fallan la regresión H-05 y el control transaccional | **21 pruebas, 3 fallas:** `elBarridoDelOutboxTomaLosDigitosDelLiteralDeCadaNumero:944` (`{"a":[4002,0.00000000000]}`), el control transaccional `:1072` (falta el `Hallazgo` exacto) y además `elBarridoDelOutboxBarreTodoLoDemasSinExcepcionTemporal:917` (los arreglos de T1-T13) |
| **MX6** | El número se barre por su **valor** (`getNumberValue().toString()`), tanto en la unión como suelto | Fallan la regresión y el control | **21 pruebas, 2 fallas:** `:944` y `:1072` |

**Cómo se reproducen:**
- `python -I mutar.py MX5 MX6` (en `…\audit-r02-claude\`), con la salida en `logs\mut-MX5.log` y `mut-MX6.log`.
- Las dos muestran que la prueba nueva y el control transaccional no son tautológicos. La aserción `containsExactly(new Hallazgo(…))`
  falla por la ruta real de `barrer()`.

**Contraprueba de limpieza de E-17** (M-E3e/M-E3e2): no la repetí en esta ronda. El código de la limpieza (`:1133`, el `UPDATE` por valor) no cambia frente a la ronda
3 (diff), y la verifiqué entonces con M-R3g/M-R3h. Además, `contrapruebas-r4.txt` del Carpintero da los mismos conteos (0/1 y 1/0).

## R4.5 Documentación de C-15 (H-07 de Codex)

- **`docs/arquitectura.md:193`** (fila Seguridad): veraz y precisa.
  - Dice "barre … cada número por su **texto literal** (también los números seguidos de un arreglo)".
  - Dice también: "en la serialización canónica que escribe el outbox su ventana máxima es de 13 dígitos (`SS|fracción|HH` o, con año
    extendido, `AAAAAAAAA|MM|DD`), y el filtro de la prueba acepta además formas no canónicas".
  - Lo comprobé con el serializador: Jackson 3 escribe `+411111111-11-11T11:11:11.111111111-11:11:11` y `+294276-…`, y nunca `+0…`
    (`bordes-r4.log`). Así queda resuelto mi R3-H01: la ronda adoptó su opción (a), redacción, y además fija la forma no canónica en una
    prueba.
- **Javadoc `:253-261`, `-cambios.md` §6 y §10.2:** son coherentes con lo anterior.
- **Corrección del §9.1.3:** el tachado y la nota de "esa afirmación era falsa" son la forma correcta de dejar constancia.
- **Mitigación no hecha** (truncar `fechaHora` en el origen): está justificada, porque cambiaría el valor del evento y no está en el plan.

## R4.6 Hallazgos de la ronda 4

| ID | Severidad | Archivo:línea | Resumen |
|---|---|---|---|
| R4-H01 | INFO | `SinPanIntegracionTest.java:268-275`; `docs/arquitectura.md:193` | El **H-06** de Codex sigue igual, como límite preexistente: una carga que no parsea o cuya raíz no es un objeto va al crudo, que no decodifica `\uXXXX`. `-cambios.md` §10.4 lo declara, pero `arquitectura.md:193` dice solo "se barre el texto crudo", sin ese límite. Recomendación opcional: media frase en `:193` |
| R4-H02 | INFO | `-cambios.md` §10.1 punto 1 | Cita `:286-291` para el recorrido por tokens. La llamada a `createParser` está en `:278`; el rango citado es el Javadoc |
| R4-H03 | INFO | — | Confirmaciones: H-05 cerrado; R3-H01, R3-H02 y R3-H03 (mis observaciones de la ronda 3) cerrados; 0 regresiones; la paridad por reflexión, F1/F2, T1-T13 y el rollback del outbox siguen intactos y verdes en las tres corridas |

## R4.7 NO EJECUTADO (con motivo)

- **Orden exacto de CI con `ClassOrderer`:** no lo repetí. Corrí el orden por defecto (el que reprodujo las fallas en la ronda 1) y el
  inverso.
- **`./mvnw` dentro del contenedor:** lo sustituí por Maven 3.9.9, la misma versión.
- **Flutter y E2E:** no aplican, o necesitan los puertos 8080/8090, que están prohibidos.
- **GitHub Actions (`ci` y `devsecops`, incluido ZAP):** depende del push del usuario (CI-02).

## R4.8 Veredicto y condiciones

**APROBADO CON OBSERVACIONES** (ronda 4): 0 CRÍTICO, 0 ALTO, 0 MEDIO, 0 BAJO y 3 INFO.

- **H-05 (ALTO de Codex) queda cerrado con evidencia ejecutada.** No hay bloqueantes de mi parte. R4-H01 y R4-H02 son opcionales.
- **Estado del ciclo:** falta la ronda 4 de Codex. Por CLAUDE.md §6, no se puede declarar `APROBADO` con una sola auditoría.
- **Criterio práctico final, después del push:**
  - `ci` en verde: Núcleo, Simuladores, App, Evaluación IA y Entrega;
  - `devsecops` en verde: SAST, Secretos, SCA y DAST.
