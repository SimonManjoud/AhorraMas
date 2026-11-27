# 2026-11-26-s3-devsecops · Cierre del Líder (Fase D): consolidación de la doble auditoría de R5

| Campo | Valor |
|---|---|
| Paquete | DevSecOps: R5 (`ci.yml`, `devsecops.yml`, `dependabot.yml`, `.semgrep/`, `.gitleaks.toml`, `.zap/reglas.tsv`, `scripts/devsecops_local.sh` y evidencias) · entrega `2026-11-26-s3-devsecops-cambios.md` |
| Auditorías | Auditor-Claude: **RECHAZADO** (R5 0/0/4/7/3 + 6 preexistentes) · Codex: **RECHAZADO** (R5 0/0/2/0/1 + preexistentes: 1 CRÍTICO, 3 ALTO, 1 MEDIO) |
| Ronda | 1 y **2** (ver §10) |
| Veredicto de la ronda 1 (histórico) | OBSERVADO: 5 MEDIO; tope `PENDIENTE_DE_AUDITORIA_EXTERNA` por U-16 |
| **Veredicto vigente del ciclo (ronda 3, final por U-28)** | **APROBADO CON OBSERVACIONES (doble) en lo construido y verificado localmente.** El APROBADO final de R5 queda **condicionado a la Ola 3** (SBOM, ZAP contra el núcleo, `trivy image`, Actions con el push del usuario según U-29, y `sast` verde tras U-26b). Ver §11 |
| Veredicto de la ronda 2 (histórico) | **OBSERVADO.** Bloqueante: **1 ALTO** (C-R2-1: el artefacto de CI puede llevar la copia del árbol con un secreto en claro). Además hay **4 MEDIO** abiertos. Correcciones **E-12…E-19**. El APROBADO final sigue condicionado a la Ola 3. Ver §10 |
| Disponibilidad de Codex | U-16: el informe de Codex de la ronda 1 de R5 **sigue siendo válido como insumo**. No habrá ronda 2 de Codex. |
| Autor | Líder. No edité código ni `.gitignore`. El único archivo que escribí es este. |
| Fecha | 2026-11-26 |

---

## 1 · Contexto leído y verificación propia

- `CLAUDE.md` §4 y §6, `AGENTS.md` §3 y §4.5.
- `2026-11-26-s3-decisiones.md` completo: U-01…U-15, en especial U-10 (SQL literal, paquete `-sql-`), U-11, U-12, U-13, U-14 (hash, paquete `-concil-`, en doble auditoría) y U-15.
- Mi plan (R5, D-09), `2026-11-26-s3-devsecops-cambios.md` (§4, §5, §6 Ola 3 y §7 riesgos) y las dos auditorías completas.
- **Verifiqué en los archivos:**
  - `scripts/devsecops_local.sh:62-71`: `paso` solo marca `CORTE_FALLIDO` si el segundo argumento es `1`. Además verifiqué `:96`, `:112-116`, `:121-124`, `:132` (el DAST "ABORTADO" no marca fallo), `:149`, `:160` (archiva `*.log`) y `:166-167`.
  - `.gitleaks.toml:15-28`: un solo `[allowlist]` global, `regexTarget = "secret"`, sin rutas.
  - `backend/src/test/resources/application-test.yml:6-10`: cuatro llaves de prueba aleatorias de R6 que **no** están en la allowlist.
  - Los valores de desarrollo están hoy en `application.yml`, en `ConfiguracionSeguraTest.java` y en `.gitleaks.toml` (verificado con grep).
  - `.gitignore:3` (`*.log`). Los 11 `.log` están en `evidencias/devsecops/`.
  - `devsecops.yml:60` (alcance SAST), `:64-65` (corte), `:84-90` (Gitleaks modo `git`), `:117-133` (SBOM y corte), `:164-171` (e2e directo y ZAP solo sobre `/backoffice/`).
  - `ci.yml:136-140` (`failIfNoSpecifiedTests=false`).

## 2 · Límites de ejecución considerados

- **Codex** no tuvo acceso a la API de Docker (`permission denied`). No ejecutó ninguna herramienta; su revisión es estática más una inspección de evidencias.
- **Auditor-Claude** sí ejecutó todo lo que se podía con Docker:
  - Digests de las 5 imágenes y SHA de las 5 acciones: coinciden.
  - actionlint: 0 errores. `semgrep --test`: 4/4. Escaneo: 4 hallazgos. Corte: `exit=1` con los 3 SQL.
  - Gitleaks en historial: 0. Gitleaks en el árbol: **1** (`application-test.yml:6`).
  - Repositorio sintético A10: comprobó el comportamiento de la allowlist.
  - Trivy fs 109/40/99 con 0 CVE; corte SBOM sintético con log4j → `exit=1`; parser de `reglas.tsv` validado.
  - **Sondas Semgrep: 6/28 detectadas.**
- Acepto esas ejecuciones como evidencia de esta ronda.
- **Nadie ejecutó** el SBOM, el DAST ni Actions. Es lo correcto: es Ola 3 y no hay permiso de push.

---

## 3 · Hallazgos de R5 consolidados

Deduplicación por `archivo:línea` + regla. Si hay duda razonable de seguridad, prevalece la severidad mayor (`CLAUDE.md` §6).

| ID | Origen | Severidad final | Archivo:línea | Regla / criterio | Destino |
|---|---|---|---|---|---|
| **D-01** | Codex H-01 (MEDIO) + Claude H-09 (BAJO) | **MEDIO** | `scripts/devsecops_local.sh:62-71`, `:96`, `:112-124`, `:132`, `:149`, `:166-167` | Criterio R5 (paridad local ↔ CI); `CLAUDE.md` §4.8 (evidencia real) | Fase E · E-1 |
| **D-02** | Codex H-02 (MEDIO) + Claude H-02 (MEDIO) + Claude H-05 (BAJO) | **MEDIO** | `.gitleaks.toml:6-7`, `:15-28`; `application-test.yml:6-10`; `devsecops.yml:84-90`; `devsecops_local.sh:104-107` | Criterio 3 de R5 (excepción mínima por ruta + valor); CP-ISO-02 | Fase E · E-2 |
| **D-03** | Claude H-01 (MEDIO). Codex: "no se certifica cobertura de records/alias/concatenaciones" (H-03, INFO) | **MEDIO** | `.semgrep/ahorra.yml:25-36`, `:49-57`, `:69-82`; `.semgrep/tests/ahorra.java` | R-01 fuera del dominio; CP-ISO-05 y CP-ISO-08; `AGENTS.md` §2.G | Fase E · E-4 (justificable, ver §6) |
| **D-04** | Claude H-03 (MEDIO). Codex: "baseline público del backoffice no demuestra cobertura autenticada" (tabla de requisitos) | **MEDIO** | `devsecops.yml:164-171`; `devsecops_local.sh:142-150`; `.zap/reglas.tsv:24` | Requisito del curso "DAST básico"; R-02 (no atribuir un control que el escaneo no ejerce) | Diseño en Fase E · E-5; validación en Ola 3 (justificable, ver §6) |
| **D-05** | Claude H-04 (MEDIO) | **MEDIO** | `.gitignore:3`; `devsecops_local.sh:160`; 11 `*.log` en `evidencias/devsecops/` | Criterio 2 de R5; `CLAUDE.md` §4.8 (evidencia trazable) | Fase E · E-3 (sin tocar `.gitignore`) |
| D-06 | Claude H-06 | BAJO | `.semgrep/ahorra.yml:94-98` | OWASP A05/API8 (CORS) | E-6 |
| D-07 | Claude H-07 | BAJO | `backend/Dockerfile:2,9`; `mocks/simuladores/Dockerfile:2,9`; `docker-compose.yml:6`; `dependabot.yml:26-33` | Triage obligatorio de R5 (riesgo aceptado con vencimiento) | E-9 |
| D-08 | Claude H-08 | BAJO | `devsecops.yml:60` | Curso: "pasen todo código generado por IA por SAST" | E-8 |
| D-09 | Claude H-10 | BAJO | `ci.yml:139` | `AGENTS.md` §2.G (un job no debe pasar sin evaluar) | E-7 |
| D-10 | Claude H-11 | BAJO | `ci.yml`, `devsecops.yml` | Enunciado: "Pipeline **CI/CD**" | E-10 (recomendado por la rúbrica) |
| D-11 | Claude I-01 + Codex H-03 (INFO) | INFO | S-1…S-3: `PersistenciaCofreJdbc.java:213`, `PersistenciaPuntosJdbc.java:45,47` | CP-ISO-08 | **U-10**: paquete `-sql-`. El `sast` sigue rojo hasta entonces, y así debe ser |
| D-12 | Claude I-02 | INFO | Gitleaks "5 de 7 commits" | — | Explicado (A11). Sin acción |
| D-13 | Claude I-03 + Codex (reproducibilidad) | INFO | `devsecops.yml:57` (rulesets `p/…` no fijados) | Reproducibilidad | Opcional: archivar `semgrep --dump-config` |
| D-14 | Semgrep S-4 + Trivy DS-0002 (los dos auditores lo citan como bien triado) | BAJO | `mocks/simuladores/Dockerfile:13` (corre como root) | Endurecimiento de contenedores | E-11 (opcional) |

**Bloqueantes de R5 (CRÍTICO/ALTO): ninguno.** Los preexistentes CRÍTICO y ALTO están fuera del alcance de R5 (§7) y no condicionan este veredicto, aunque sí la aprobación global de seguridad.

---

## 4 · Desacuerdos y su resolución

1. **D-01 · El script local puede dar verde con pasos fallidos (Codex MEDIO, Claude BAJO) → MEDIO.**
   - Verificado: `paso` ignora los fallos de los pasos `0` (SBOM, `trivy sbom`, escaneo general, e2e). Un DAST abortado escribe "ABORTADO" (`:132`) sin marcar fallo, y el script termina con "Política de corte: OK" (`:166`).
   - Mientras Actions no corra, el script local es la **única evidencia ejecutada** del pipeline. Que pueda mentir sobre su propio resultado afecta la integridad de la evidencia (`CLAUDE.md` §4.8). Prevalece MEDIO.
2. **D-02 · Allowlist de Gitleaks (Codex MEDIO por global; Claude BAJO por global y MEDIO por la llave de prueba no cubierta) → un solo hallazgo, MEDIO.**
   - Las dos facetas están en el mismo archivo y bajo la misma regla: la excepción debe ser mínima y exacta.
   - (a) Por valor global, la llave de desarrollo queda exceptuada en cualquier ruta (A10: no se reporta en `prod/`).
   - (b) Las llaves de prueba de R6 no están cubiertas: el job `secretos` **fallará en el primer push** (A9: `exit=1`) y el script no lo anticipa, porque solo usa el modo `git`.
   - Las dos se corrigen con el mismo cambio. Sin aceptación del usuario de una excepción global (no consta en U-01…U-15), es MEDIO.
3. **D-03 · Cobertura de las reglas propias (Claude MEDIO, Codex sin severidad) → MEDIO.**
   - Basta un auditor con evidencia ejecutada (6/28 sondas). Codex lo advierte en texto ("el 4/4 no debe interpretarse como cobertura"); no lo contradice.
   - Pesa CP-ISO-08 del Plan de certificación: "un monto en punto flotante o SQL concatenado debe hacer fallar la construcción". Con *records*, retornos y SQL armado en una variable fuera de alcance, esa garantía no se cumple.
4. **D-04 · El DAST no ve la API autenticada (Claude MEDIO, Codex como límite) → MEDIO.**
   - Verificado: `prueba_e2e.py` habla directo con el núcleo (`devsecops.yml:165`), no a través del proxy de ZAP. ZAP solo recorre `/backoffice/` sin autenticarse (`:170`).
   - La línea `10062 FAIL` de `.zap/reglas.tsv:24` se presenta como control de R-02 (PAN), pero no puede ejercerlo.
5. **D-05 · Evidencias `*.log` ignoradas (solo Claude, MEDIO) → MEDIO.**
   - Verificado: `.gitignore:3`. Al hacer push se perderían `semgrep-corte.log`, `trivy-corte.log` y `gitleaks.log`, que son la prueba de los cortes que cita `-cambios.md`.
   - `.gitignore` tiene cambios del usuario sin confirmar y está fuera del alcance de los agentes, así que la corrección **no lo toca** (E-3).

En el veredicto no hay desacuerdo: los dos auditores rechazan R5 por sus propios MEDIO.

---

## 5 · (a) Correcciones de R5 para el Carpintero-DevSecOps (Fase E)

Ninguna corrección necesita Maven ni levantar servicios: todas son configuración, script o pruebas de reglas. Puede empezar ya.

### P1 · Rompen el primer push o la integridad de la evidencia

**E-2 (D-02) · Excepciones de Gitleaks por ruta Y valor; cubrir el árbol de trabajo**
- `.gitleaks.toml`:
  - Reemplazar el `[allowlist]` global por bloques `[[allowlists]]` con `condition = "AND"`, `paths` exactos y `regexes` exactos, compatibles con Gitleaks v8.30.1:
    - (1) las 4 llaves de **desarrollo** solo en `^backend/src/main/resources/application\.yml$` y `^backend/src/test/java/.*/ConfiguracionSeguraTest\.java$` (la prueba de R6 que afirma esos valores);
    - (2) las 4 llaves de **prueba** solo en `^backend/src/test/resources/application-test\.yml$`.
  - Cada bloque lleva su justificación y vencimiento (2026-12-20).
  - Corregir el comentario `:6-7`.
- `scripts/devsecops_local.sh`: agregar un paso de corte `gitleaks dir` (árbol de trabajo) además del modo `git`.
- **Evidencia exigida (archivada):**
  - **(i) Repositorio sintético:** la llave de desarrollo en `prod/application-prod.yml` **se reporta**. Un secreto aleatorio dentro de `application-test.yml` **se reporta**. Las llaves permitidas en su ruta **no** se reportan.
  - **(ii)** `gitleaks dir . --config .gitleaks.toml` sobre el repo real con `exit=0`.
  - **(iii)** `gitleaks git` con `exit=0`.
- **No** generar llaves en tiempo de ejecución (`@DynamicPropertySource`): eso es código de R6, de otro paquete y otro Carpintero.

**E-3 (D-05) · Evidencias que Git sí versione, sin editar `.gitignore`**
- `devsecops_local.sh:160`: archivar los registros con extensión `.log.txt`.
- Renombrar los 11 `*.log` ya archivados a `*.log.txt`. El contenido no cambia: registrar que el SHA-256 de cada uno es el mismo antes y después.
- Actualizar las referencias en `2026-11-26-s3-devsecops-cambios.md`.
- **Evidencia exigida:** `git status --porcelain --ignored docs/auditorías/2026-11-26-s3-evidencias` sin líneas `!!`.

**E-1 (D-01) · El script no puede terminar en verde si algo no corrió**
- `scripts/devsecops_local.sh`:
  - Separar dos contadores: *hallazgo bloqueante* (salida 1) y *fallo operativo o precondición* (salida 2). Un paso de reporte que falla por error de herramienta cuenta como operativo.
  - Aplicar al SBOM el mismo corte que CI (`trivy sbom --severity CRITICAL --ignore-unfixed --exit-code 1`, paridad con `devsecops.yml:131-132`).
  - Que el e2e sea corte, igual que en CI.
  - Que un DAST **pedido y abortado** (puerto ocupado o health que no responde) sea fallo operativo, distinto de `--sin-dast`, que se rotula "OMITIDO".
  - Que el resumen final muestre los dos contadores.
- **Evidencia exigida (sin levantar el núcleo real):**
  - (i) Un `docker`/`trivy` falso en el `PATH` que devuelve 1 en el paso SBOM → salida ≠ 0.
  - (ii) Puerto 8080 ocupado con `python -m http.server 8080` → "ABORTADO" y salida 2.
  - (iii) `--sin-dast --sin-maven` con todo verde → salida 0 y "OMITIDO".
  - Las tres corridas, archivadas como `.txt`.

### P2 · MEDIO que se corrigen (con alternativa justificable, ver §6)

**E-4 (D-03) · Cobertura real de las reglas propias de Semgrep**
- `.semgrep/ahorra.yml`:
  - **R-01:** sumar componentes de *record* (`record $R(..., $T $V, ...)`), tipos de retorno, arreglos, parámetros de lambda y `var` inicializado con un literal decimal.
  - **SQL:** pasar a `mode: taint` (fuente: concatenación, `+=`, `StringBuilder.append` o `String.format` no constante; sumidero: primer argumento de `sql/query/update/queryForList/execute`), o `pattern-inside` para la variable asignada.
  - **PII en log:** `$V` en cualquier subexpresión del argumento; `atInfo().log`; `System.out.println`; y los nombres `nombre|segundoNombre|primerApellido|segundoApellido|fechaNacimiento|titular`.
- `.semgrep/tests/ahorra.java`: cada fila ✗ de las sondas de Auditor-Claude (`aud-devsecops-out/sondas/Sondas.java`) pasa a `ruleid:` con su negativo `ok:`.
- **Evidencia exigida:**
  - `semgrep --test` en verde.
  - Nuevo escaneo completo y nuevo corte, archivados.
  - **Triage de cada hallazgo nuevo**, sin relajar reglas ni usar `nosemgrep` (U-10). Si aparecen más SQL concatenados, **no los corrige este Carpintero**: se informan a la mesa para el paquete `-sql-`. Si aparece `ManejadorErrores.java:68` (detalle de PostgreSQL en el log), se registra como preexistente ligado a U-12.

**E-5 (D-04) · DAST que observe la API autenticada (diseño ahora, validación en la Ola 3)**
- `devsecops.yml` (job `dast`) y `devsecops_local.sh`:
  - Levantar ZAP en modo demonio con la API local (proxy en un puerto libre, p. ej. 8091).
  - Ejecutar `prueba_e2e.py` con `HTTP_PROXY`/`http_proxy` apuntando a ZAP (urllib respeta el proxy de entorno; comprobar que no se aplique `no_proxy` a `localhost`).
  - Esperar el escaneo pasivo y exportar los reportes HTML, JSON y MD por la API de ZAP, aplicando los umbrales de `.zap/reglas.tsv`.
  - Mantener además el baseline de `/backoffice/`.
- `.zap/reglas.tsv:24`: mientras la Ola 3 no demuestre cobertura, el comentario de 10062 **no** debe presentarse como control de R-02.
- **Evidencia exigida en esta ronda:** actionlint y shellcheck en verde sobre los cambios.
- **Evidencia exigida en la Ola 3:** `zap-*.json` lista al menos `GET /api/v1/consolidado` y `GET /api/v1/tarjetas` con respuesta 200 entre los mensajes analizados, y se archiva la lista de URLs vistas.

### P3 · BAJO (fix o justificación en `-cambios.md`; no requieren al usuario)

- **E-7 (D-09):** quitar `-Dsurefire.failIfNoSpecifiedTests=false` en `ci.yml:139` (las pruebas ya existen) y comprobar que existe `backend/target/evaluacion-ia/llm.json` al final del job.
- **E-10 (D-10) · Recomendado, porque la rúbrica dice "CI/CD":** job `entrega` en `ci.yml` para `push` a `main` que suba como artefactos `nucleo-*.jar` y `simuladores-*.jar` (y, si el tiempo lo permite, el APK de depuración). Sin publicar nada ni pedir permisos nuevos.
- **E-8 (D-08):** sumar `tablero-kpis` y `scripts` con `p/javascript` y `p/python` al escaneo, y declarar como límite la app Dart y el JS dentro de `backoffice/index.html`.
- **E-6 (D-06):** ampliar `ahorra-cors-comodin` (`Arrays.asList(..., "*", ...)`, listas mixtas, `allowedOrigins("*")`, `@CrossOrigin`) con sus pruebas.
- **E-9 (D-07):**
  - Agregar `trivy image` (reporte + corte CRITICAL) sobre las imágenes que construye el job `dast`.
  - Agregar `package-ecosystem: docker-compose` en Dependabot.
  - Registrar en el triage el **riesgo aceptado con vencimiento** del binario PostgreSQL 17.6.0 embebido. Fijar las bases por digest es opcional.
- **E-11 (D-14, opcional):** `USER` sin privilegios en `mocks/simuladores/Dockerfile`, igual que en `backend/Dockerfile`.

**Nueva ronda (ajustada por U-16):** solo audita **Auditor-Claude**, sobre el diff de E-1…E-11.
- Repite A7 (sondas), A9 y A10 (Gitleaks) y la reproducción de D-01.
- Verifica explícitamente las dos condiciones de Codex de la ronda 1, en su lugar:
  - (1) los fallos de herramientas, SBOM, e2e y DAST pedido impiden una salida local verde, y el corte del SBOM tiene paridad con CI;
  - (2) existe la excepción por ruta y valor, con la prueba negativa fuera de ruta.
- R5 es de auditoría obligatoria (controles de seguridad y allowlists), así que, aunque Auditor-Claude apruebe, el paquete queda `PENDIENTE_DE_AUDITORIA_EXTERNA` (`CLAUDE.md` §6).
- **Insumo de la nota parcial de Codex sobre Seguridad (U-16):** el validador de secretos de R6 acepta las **llaves de prueba publicadas** fuera de desarrollo. Al permitir las llaves de `application-test.yml` en Gitleaks (E-2), la justificación debe decir que esas llaves son públicas por estar en el repositorio y que su rechazo fuera de los perfiles de prueba depende del validador de R6 (paquete `-seg-`, aún abierto). E-2 **no** autoriza a tratarlas como seguras.

---

## 6 · MEDIO: corregir o justificar

| ID | Decisión del Líder | ¿Se puede justificar? |
|---|---|---|
| D-01 | **Corregir** | No. Es integridad de la evidencia y la corrección es barata. |
| D-02 | **Corregir** | No. Sin la corrección, el primer push deja rojo `secretos`; y una excepción global contradice el criterio de R5. |
| D-05 | **Corregir** | No. Sin la corrección se pierde evidencia citada. |
| D-03 | Corregir (recomendado) | **Sí, requiere aceptación del usuario:** declarar en `-cambios.md`, en el STRIDE y en el informe DevSecOps los puntos ciegos exactos de las reglas (*records*, retornos, SQL vía variable, PII concatenada) como límite conocido, sin afirmar que se cumple CP-ISO-08. |
| D-04 | Corregir el diseño (recomendado) | **Sí, requiere aceptación del usuario:** dejar el baseline público y declarar la cobertura real (URLs vistas) y que el DAST no ejercita la API autenticada ni el control R-02. Debilita el criterio "DAST básico" de la rúbrica. |

---

## 7 · (b) Pendiente de la Ola 3: no frena la Fase E, sí el APROBADO final de R5

1. **SBOM CycloneDX + `trivy sbom`** del núcleo y de los simuladores, con el corte CRITICAL (requiere Maven; la mesa asigna el turno).
2. **DAST** con el diseño de E-5, después de cerrar R6/R7 (paquete `-seg-`). Archivar las URLs vistas y verificar que los IDs de `.zap/reglas.tsv` se aplican de verdad (riesgo 6 de `-cambios.md`).
3. **Corrida en GitHub Actions** de `ci.yml` y `devsecops.yml`: **requiere permiso de push del usuario** a una rama. Archivar el enlace del run. Sin permiso, queda `NO EJECUTADO`.
4. **Job `evaluacion-ia`** con resultados reales (depende del cierre del paquete IA, Fase E en curso).
5. **`sast` en verde** cuando el paquete `-sql-` (U-10) esté auditado. Se repiten el escaneo y el corte con las reglas ampliadas de E-4.
6. **Controles negativos de los cuatro cortes**, archivados como `.txt`. Codex pidió "un control negativo por corte":
   - Secretos: repositorio sintético de E-2.
   - SAST: un caso `ruleid:` dentro del árbol escaneado, en una copia, no en el repo.
   - SCA: el CycloneDX sintético con log4j (A15).
   - DAST: una alerta FAIL forzada en una copia de `reglas.tsv`.

**Condición de cierre final de R5 (ajustada por U-16):**
- La Fase E auditada por Auditor-Claude sin MEDIO abiertos (o con las justificaciones de §6 aceptadas por el usuario).
- Los puntos 1, 2, 4, 5 y 6 ejecutados con evidencia.
- El punto 3 se exige si el usuario da el permiso; si no, queda declarado como `NO EJECUTADO`.
- Estado final máximo: **`PENDIENTE_DE_AUDITORIA_EXTERNA`**, con la aprobación interna anotada. Nunca `APROBADO` ni `APROBADO CON OBSERVACIONES`, porque falta la segunda auditoría independiente de un paquete de auditoría obligatoria.

---

## 8 · (c) Preexistentes: severidad de cada auditor y cómo quedan según U-10…U-15

| Tema | Ubicación | Auditor-Claude | Codex | Decisión del usuario | Cómo queda | ¿Consultar a la mesa? |
|---|---|---|---|---|---|---|
| Bypass del bloqueo de 3 PIN | `ServicioAcceso.java:115`, `:191-200`, `:117-121` | P-01 **ALTO** | H-04 **ALTO** | U-11/U-15: sin acción por ahora | Abierto. No se toca. | **Sí.** Los dos auditores lo ven ALTO, y U-11 dice "ni trabajo nuevo". Hay que confirmar si al menos se puede **registrar** en el STRIDE como riesgo conocido. Recomiendo que sí, por honestidad documental: no es código. |
| PII en claro (cédula, nombres, apellidos, fecha de nacimiento) | `V2__identidad.sql:10-16`, `:25`; `PersistenciaIdentidadJdbc.java:43-46` | P-02 **ALTO** | H-05 **ALTO** | U-12/U-15: documentar y corregir los documentos | Brecha documentada con plan para la Sesión 4. `docs/arquitectura.md` (fila R-06) no debe afirmar un cifrado que no existe. Vector asociado: `ManejadorErrores.java:68` registra el detalle de PostgreSQL (podría incluir la cédula); va en el mismo registro. | **Sí.** Los dos lo ven ALTO, y contradice una restricción innegociable (`CLAUDE.md` §4.10: "PII cifrada AES-256-GCM") y CP-SEG-06. Por `CLAUDE.md` §4, la mesa debe **advertir al usuario** que es un ALTO abierto contra el §4 y que se entrega como brecha declarada. |
| Token de operador de 8 h sin revocación | `ServicioTokens.java:73`; `SeguridadConfig.java:88` | P-03 MEDIO | H-06 **ALTO** | U-13/U-15: documentar | Riesgo conocido en el STRIDE, con control compensatorio y plan para la Sesión 4 | **Sí.** Codex lo **subió a ALTO**, por encima de lo que asume la decisión de documentar. |
| Hash de liquidación inválido que igual concilia y reversa | `ServicioConciliacion.java:70-72`, `:102-106` | P-04 **ALTO** | H-07 **CRÍTICO** | U-14: **corregir** (paquete `-concil-`) | Se cierra en el cierre de `-concil-`, no aquí. Prevalece CRÍTICO para ese paquete. | No (ya está decidido). |
| Hash de liquidación sin firma (autenticidad) | `SuicheHttp.java:91` | P-05 MEDIO | Parte de H-07 ("endurecimiento separado") | U-13: documentar | Riesgo conocido en el STRIDE; la cuarentena de U-14 no lo cubre | No. |
| Step-up reutilizable 5 min, sin `jti` ni ligadura a la operación o al dispositivo | `VerificadorStepUp.java:40-44`; `ServicioTokens.java:69` | P-06 MEDIO | H-08 MEDIO | U-13/U-15: documentar | Riesgo conocido en el STRIDE. Codex exige "corrección o justificación aceptada": la decisión U-13 cumple como esa aceptación. | No. |
| SQL concatenado (S-1…S-3) | `PersistenciaCofreJdbc.java:213`; `PersistenciaPuntosJdbc.java:45,47` | I-01 INFO (triage correcto) | H-03 INFO | U-10: reescribir como SQL literal | Paquete `-sql-` (Carpintero-IA, doble auditoría) | No. |

No reabro ninguna decisión del usuario. Solo señalo las tres filas donde la severidad de los auditores es mayor que lo que la decisión cubre.

---

## 9 · Veredicto

**OBSERVADO.** No hay bloqueantes CRÍTICO ni ALTO dentro de R5.

- Faltan los fixes E-1, E-2 y E-3 (no justificables) y E-4 y E-5 (corregir, o la justificación aceptada por el usuario de §6). Después, nueva doble auditoría en paralelo.
- El APROBADO final de R5 depende además de la Ola 3 (§7).
- Los preexistentes de §8 no condicionan R5, pero **impiden presentar una aprobación global de seguridad**. El STRIDE y el esquema de protección de datos deben reflejarlos tal como quedan.
- **U-16:** después de la Fase E y su re-auditoría interna, R5 quedará como mucho en **`PENDIENTE_DE_AUDITORIA_EXTERNA`**. En la entrega del domingo, el pipeline se presenta como "construido, verificado localmente y auditado internamente; auditoría externa pendiente", nunca como "aprobado en doble auditoría".
- **Nota cruzada al paquete `-seg-`** (insumo de la nota parcial de Codex, no es veredicto): en Spring Boot 4.1.2, `server.error.*` fue reemplazado por `spring.web.error.*`. Si R7 aplicó `server.error.include-message: never`, puede no tener efecto. Lo debe verificar el cierre de `-seg-`, no esta rebanada.

> **Nota (§10):** este veredicto y el tope de U-16 quedan reemplazados por la ronda 2 con las dos auditorías (U-22).

---

## 10 · Ronda 2 (Fase E) · Consolidación con las dos auditorías · 2026-11-27

### 10.0 · Insumos

| Auditoría | Veredicto | Qué ejecutó | Qué no ejecutó |
|---|---|---|---|
| **Auditor-Claude** («Ronda 2» de `-devsecops-auditoria-claude.md`) | RECHAZADO formal, sin bloqueantes (0 · 0 · 1 MEDIO · 5 BAJO · 4 INFO) | Script local exit 0; actionlint; `semgrep --test` 4/4; Semgrep completo (0); Gitleaks `git`/`dir` y un repositorio sintético propio; arnés E-1 con 17 casos; 58 sondas Semgrep nuevas; Trivy; **ZAP 2.17.0 real contra una API falsa propia** | DAST contra el núcleo, imágenes y Actions |
| **Codex** («Ronda 2» de `-devsecops-auditoria-codex.md`) | RECHAZADO (1 ALTO + 3 MEDIO nuevos) | `compose config`; actionlint; el ayudante de ZAP en memoria con dobles; hashes y SARIF; código fuente de Gitleaks v8.30.1 | Contenedores, por falta de acceso a Docker |

**Lo cerrado de la ronda 1:** las dos auditorías verifican el cierre de **E-1…E-11** (C-01…C-05 y los BAJO). Auditor-Claude lo hizo ejecutando (B1–B19); Codex, en código y evidencias. Lo único parcial es la salida ambigua del ayudante de ZAP (H-01 de Codex), que se trata abajo como C-R2-3.

**Verificación propia en el código:**
- `.github/workflows/devsecops.yml:95-110`;
- `.zap/dast_api.py:259-280`;
- `scripts/devsecops_local.sh:79-80`;
- `CalculadoraKpis.java:75-77` y sus llamadores (`:185`, `:273-274`).

### 10.1 · Deduplicación y resolución de severidades

| ID consolidado | Origen | Severidad final | Resolución |
|---|---|---|---|
| **C-R2-1** | Codex H-09 (ALTO) = AC R2-06 (BAJO) | **ALTO** | **Verificado:** el paso usa `bash -e`. Si `gitleaks dir` sale ≠ 0, el `rm -rf "$SALIDA/arbol"` de `:102` no se ejecuta, y el paso con `if: always()` sube `target/devsecops/` completo, **con el árbol en claro**, durante 90 días (`:103-110`). `--redact` solo protege el SARIF. **Por qué ALTO:** es una fuga de secretos a un artefacto que sobrevive a la purga del historial justo en el caso para el que existe el control (cuando hay un secreto). Hay duda de seguridad, así que prevalece la mayor (CLAUDE.md §6). El costo de corregirlo es mínimo |
| **C-R2-2** | Codex H-10 (MEDIO; Auditor-Claude no lo vio) | MEDIO | **Verificado:** `cobertura` acepta **cualquier** GET 200 de la ruta, sin mirar `origen` (`dast_api.py:260-261`), y `sesion_200` se cumple con un 200 en **cualquier** ruta `/api/v1/` (`:262-263`). Así, el tráfico del e2e puede "acreditar" rutas que la sesión de ZAP recibió con 401. Las pruebas de Auditor-Claude no lo vieron porque en su API falsa la sesión **sí** obtenía 200. Sobreestima la evidencia de U-17/E-5 (CLAUDE.md §4.8) |
| **C-R2-3** | Codex H-11 (MEDIO) = AC R2-04 (BAJO) | MEDIO | Una excepción no capturada da **exit 1**, que el script cuenta como hallazgo. No hay falso verde, pero rotula mal la evidencia que se presenta. Lo reprodujeron los dos auditores. Tomo la mayor |
| **C-R2-4** | Codex H-12 (MEDIO) = AC R2-05 (BAJO) | MEDIO | **Verificado:** `mkdir -p "$SALIDA"` (`:80`) reutiliza la carpeta y el archivado copia lo que encuentre (AC A18: un SBOM viejo archivado en una corrida "sbom OMITIDO"). Codex agrega que los errores de `mkdir`/`find`/`cp` del archivado no cuentan como fallos operativos. Es integridad de la evidencia (CLAUDE.md §4.8): MEDIO |
| **C-R2-5** | AC R2-01 (MEDIO; Codex no lo reportó) | MEDIO | La regla R-01 no detecta la aritmética de punto flotante sobre montos enteros ni las constantes `UPPER_SNAKE`, y `ahorra.java:58-59` fija como `ok:` un caso real de regresión. Es un hueco no declarado del control que CP-ISO-08 presenta como corte. MEDIO |
| C-R2-6 | AC R2-03 (BAJO) | BAJO | La clave de la API de ZAP queda en el log archivado y en el artefacto. Es efímera por corrida y el contenedor se destruye: no es explotable en la práctica. Pero contradice "nunca se archiva", y el arreglo es barato ⇒ fix |
| C-R2-7 | AC R2-02 (BAJO) + R2-I2 (INFO) | BAJO | Otros huecos de SQL, PII y CORS, y un comentario desactualizado en `reglas.tsv:28` ⇒ fix o declaración |
| — | AC R2-I3, R2-I4 (INFO) | INFO | Sin acción (correcciones del propio auditor) |

**Bloqueantes (unión de CRÍTICO y ALTO): C-R2-1.**

### 10.2 · Informe aparte (lo pidió la mesa): ¿es `CalculadoraKpis.java:77` una violación real de R-01?

**L-1 · BAJO, preexistente, fuera de R5.**

- **Código:** `tasaPb(numerador, denominador)` devuelve `(int) Math.round(numerador * 10_000.0 / denominador)` en el **dominio** (`pagos/dominio`). Lo usan los KPI del backoffice y del tablero (`:185`, `:273-274`).
- **¿Viola la letra?** Sí. CLAUDE.md §4.2 dice que el dominio no usa `double` y que los porcentajes en Pb se calculan con aritmética entera y HALF_UP. ArchUnit no lo ve porque solo revisa **campos** (`ArquitecturaTest.java:61-65`).
- **¿Tiene efecto real?** No.
  - **No es dinero:** son tasas de conteos de operaciones (aprobadas, reversadas, timeouts).
  - **No hay error numérico** con conteos realistas:
    - `numerador × 10 000` es exacto en `double` (es un entero menor que 2^53), y la división se redondea correctamente.
    - El cociente exacto dista al menos `1/(2·denominador)` de cualquier frontera `k + 0,5` que no sea exacta. Ese margen supera el medio ulp para cualquier denominador menor que ~10^11, así que el `double` no puede cruzar la frontera.
    - Cuando el cociente es exactamente `k + 0,5`, es representable y `Math.round` lo sube (HALF_UP para valores ≥ 0).
  - Por eso el resultado coincide con el HALF_UP entero.
- **Resolución:** BAJO, por la letra de R-01, sin impacto.
- **Corrección propuesta (E-17, Java, la hace el Carpintero-A y necesita autorización de la mesa):** `Math.toIntExact((2L * 10_000 * n + d) / (2L * d))` para n, d ≥ 0, con prueba de las fronteras:
  - 1/2 → 5 000;
  - 1/20 000 → 1 (HALF_UP);
  - 1/3 → 3 333;
  - d = 0 → `null`.
  - Debe dar exactamente los mismos KPI.
- **Si no se autoriza:** se declara en R8 como preexistente sin impacto y se tiene en cuenta en E-16 (ver la opción ahí).

### 10.3 · Correcciones para el Carpintero-B (sin Maven, sin Java), priorizadas

**Reglas comunes:**
- Sin Maven, sin núcleo, sin 8080/8090 y sin `backend/data`.
- Cada corrección lleva su **control negativo** (revertirla ⇒ la prueba falla), con la evidencia en `evidencias/devsecops/ronda3/` como `.log.txt`.
- Entrega: «Ronda 3» en `-devsecops-cambios.md`.

**P1 · Bloqueante**

**E-12 · C-R2-1 (ALTO): ninguna copia del árbol en el artefacto.**
- **Código:** en `devsecops.yml`, crear el árbol en `$RUNNER_TEMP/arbol`, **fuera** de `target/devsecops/`, con `trap 'rm -rf "$RUNNER_TEMP/arbol"' EXIT`. Limitar el `path:` de la subida a los SARIF explícitos (`target/devsecops/*.sarif`).
- **Prueba local:** un arnés `bash -e` que reproduzca el paso con un `gitleaks` falso que sale 1. Afirmar que el paso falla, que no existe `target/devsecops/arbol` y que el conjunto que se subiría (la expansión de `path:`) contiene solo `*.sarif`. Más actionlint en verde.
- **Control negativo:** la versión anterior deja `arbol/` dentro de `target/devsecops/`.
- **Ola 3 (con permiso de push):** una rama con un secreto sintético; el artefacto no debe contener `arbol/`.

**P2 · MEDIO (fix; la alternativa es una justificación que el usuario debe aceptar por escrito)**

**E-13 · C-R2-2: cobertura por ruta y por la sesión de ZAP.**
- **Código:** en `dast_api.py`, `cobertura[p]` exige un GET 200 con `origen == "zap-sesion-demo"` **en esa ruta**, y `sesion_200` se cuenta solo sobre las rutas exigidas.
- **Prueba (en memoria, con dobles):** el historial mixto de Codex (e2e con 200 en las dos rutas y la sesión con 401 en las dos y 200 en `/me`) ⇒ **3**. Control positivo: la sesión con 200 en las dos rutas ⇒ **0**.
- **Control negativo:** la expresión anterior da 0 en el caso mixto.

**E-14 · C-R2-3: el exit 1 queda reservado para alertas FAIL.**
- **Código:** envolver `main()` en `try/except (urllib.error.URLError, OSError, ValueError, KeyError, json.JSONDecodeError)`, que devuelve `SALIDA_OPERATIVA` (3) con un mensaje redactado. `removeRule` va en un `finally`.
- **Pruebas:** 503 en `addRule`, timeout, exportación fallida y el caso `muere` de Auditor-Claude ⇒ 3 en Python y 2 en el script. El caso sintético con 10062 en FAIL sigue dando 1.
- **Control negativo:** sin el `try` vuelve el traceback con 1.

**E-15 · C-R2-4: evidencia de una sola corrida.**
- **Código:** `rm -rf "$SALIDA"` (o moverla con fecha) antes de `mkdir -p` (`devsecops_local.sh:80`). El archivado copia solo lo que esta corrida registró. Los errores de `mkdir`/`find`/`cp` del archivado pedido suman a OPERATIVOS y no se anuncia "copiado" si falló.
- **Pruebas:** A18 ⇒ 0 archivos `sbom-*` archivados; un destino no escribible ⇒ exit 2.
- **Control negativo:** sin la limpieza vuelve A18.

**E-16 · C-R2-5: R-01 en Semgrep ve la aritmética de punto flotante sobre montos.**
- **Código:** la opción (a) de Auditor-Claude:
  - una rama con `$A * $LIT`, `$A / $LIT`, `$LIT * $A`, `(double) $A` y `(float) $A`, donde `$A` lleva sufijo `Cts|Pb|X10000|X100` o `$LIT` es un literal decimal, dentro de la inicialización o asignación de una variable con sufijo o del `return` de un método con sufijo;
  - el regex de nombre para `UPPER_SNAKE`;
  - `ahorra.java:58-59` pasa a `ruleid:` y se agrega el negativo `Math.multiplyExact`;
  - las sondas A07 y A16–A20 como casos.
- **Prueba:** `semgrep --test` en verde y los dos mutantes en rojo.
- **Interacción con L-1:** la regla nueva probablemente marcará `CalculadoraKpis.java:77` (`return` de `tasaPb` con el literal `10_000.0`).
  - **Preferido:** E-17 lo corrige en Java y el corte queda en verde.
  - **Si la mesa no autoriza E-17:** opción (b) para ese único caso: declararlo en los límites de `ahorra.yml` y en R8 como preexistente, con aceptación del usuario. No se usa `nosemgrep` ni exclusión por ruta, para mantener el espíritu de U-10; la rama se limita a sufijos `Cts`/`X10000`.
- **El corte `sast` no puede quedar rojo en la entrega.**

**P3 · BAJO (fix barato)**

**E-18 · C-R2-6:** redactar la clave de ZAP en los logs.
- Script: `docker logs … | sed "s/$ZAP_API_KEY/<redactado>/g"`. CI: lo mismo con la clave de `$RUNNER_TEMP`, también en el `tail` de diagnóstico.
- Un paso final `grep -rc` de la clave sobre todo lo archivado debe dar 0.
- Corregir el texto de T-1.

**E-19 · C-R2-7:**
- sumar a las reglas las fuentes SQL `concat`, `replace`, `MessageFormat` y `append(...).append(...)`, y las de CORS `singletonList`, `applyPermitDefaultValues` y `originPatterns`;
- declarar en `ahorra.yml:11-12` los huecos de PII que no se cubran;
- corregir el comentario de `reglas.tsv:28` (tras R7, CORS ya no tiene comodines).

**Fuera del Carpintero-B:**
- **E-17** (L-1, Java): Carpintero-A, **solo con autorización de la mesa**, más una revisión corta de Auditor-Claude. Es dominio puro y no cambia ninguna cifra de KPI.

**Si hay que recortar por plazo:**
- **E-12 no se recorta** (secretos).
- E-13 y E-15 tampoco conviene recortarlos: los dos protegen la honestidad de la evidencia que se presenta.
- E-14 y E-16 pueden pasar a justificación con aceptación escrita.
- E-18 y E-19 son lo primero que se puede dejar declarado.

### 10.4 · Ola 3 (no es Fase E: necesita núcleo, compose o push)

- DAST real contra el núcleo, con `zap-api.json` con cobertura `true` **por ruta y por la sesión** (tras E-13), `zap-api-urls.txt` y triage.
- `trivy image` de las imágenes construidas y UID no root de los simuladores en ejecución.
- SBOM CycloneDX + `trivy sbom` con su corte.
- El corte `sast` "oficial" en verde tras los paquetes `-sql-` y E-16/E-17.
- Los jobs de Actions, solo con permiso de push. Sin él, `NO EJECUTADO`. Incluye la prueba de E-12 con un secreto sintético.
- Los controles negativos de los 4 cortes en CI.

### 10.5 · Re-auditoría (ronda 3) y veredicto

- **Re-auditoría en paralelo** por los dos auditores sobre el diff de E-12 a E-19. Codex, limitado al diff (criterio de tokens de U-22). Auditor-Claude repite el arnés, el ZAP real contra la API falsa con el historial mixto, A18 y `semgrep --test`.
- **Veredicto alcanzable tras la ronda 3:** **APROBADO CON OBSERVACIONES (doble) en lo construido y verificado localmente.** El **APROBADO final de R5** sigue condicionado a la Ola 3 (§7). En la entrega, el pipeline se presenta como "construido y verificado localmente, con doble auditoría; ejecución en Actions y DAST contra el núcleo: <resultado de la Ola 3 o NO EJECUTADO>".
- **Veredicto vigente: OBSERVADO** (bloqueante C-R2-1, más 4 MEDIO abiertos).
- **A R8 (STRIDE / OWASP):**
  - los límites declarados de las reglas Semgrep (lo que no cubra E-16/E-19);
  - L-1 si no se autoriza E-17;
  - que la clave de ZAP es efímera;
  - la ejecución de Ola 3 tal como resulte.

> **Nota (§11):** este veredicto queda reemplazado por la ronda 3 (final).

---

## 11 · Ronda 3 (final, U-28): cierre con doble auditoría · 2026-11-27

### 11.0 · Insumos

| Auditoría | Veredicto | Qué ejecutó | Qué no ejecutó |
|---|---|---|---|
| **Codex** («Ronda 3» de `-devsecops-auditoria-codex.md`) | **APROBADO CON OBSERVACIONES**: H-09 cerrado; H-10 cerrado, con un BAJO (H-14); H-11 corregido, con un BAJO; H-12 parcial, con un MEDIO residual | Revisión de código y dobles en memoria | Contenedores, script Bash, Maven, e2e, SBOM, DAST y Actions: **NO EJECUTADO** (entorno) |
| **Auditor-Claude** («Ronda 3» de `-devsecops-auditoria-claude.md`) | **APROBADO CON OBSERVACIONES** (0 · 0 · 0 · 2 BAJO · 3 INFO) | E-12…E-19 con sus controles negativos; arnés del script; ZAP real contra una API falsa; `semgrep --test`; 28 sondas nuevas | — |

**Cómo los peso:** lo que Codex no pudo ejecutar (contenedores, script y arneses) lo cubre la ejecución de Auditor-Claude, en una copia aislada y con controles negativos. Codex sí verificó en código y con dobles los cuatro hallazgos de la ronda 2. **No hay desacuerdo**: los dos aprueban con observaciones.

### 11.1 · Estado de los hallazgos de la ronda 2

| ID consolidado | Estado |
|---|---|
| **C-R2-1** (ALTO, árbol en el artefacto; Codex H-09) | **CERRADO** (E-12) por las dos auditorías. La comprobación con un secreto sintético en Actions queda para la Ola 3 |
| C-R2-2 (cobertura ZAP por ruta; H-10) | **CERRADO** (E-13). Residual BAJO: si se **reutiliza** el demonio de ZAP, el historial previo puede acreditar rutas (Codex H-14). CI y el script crean siempre un contenedor nuevo → R8 |
| C-R2-3 (el exit 1 solo para FAIL; H-11) | **CERRADO** para los fallos previstos (E-14). Residual BAJO: una respuesta de alertas con un JSON válido de forma inesperada (`[]`) da `AttributeError` y exit 1 (Codex) → R8 |
| C-R2-4 (evidencia de una sola corrida; H-12) | **Parcial** (E-15). Residual **MEDIO**: no se comprueba el estado de `rm -rf` ni de `find` en el archivado, así que un fallo parcial podría anunciarse como copia completa, y un archivado interrumpido puede dejar reportes sin `resumen.txt` (Codex, verificado en código, `devsecops_local.sh:80-93,142-177`). **Por U-28, MEDIO residual → R8 como aceptado** |
| C-R2-5 (R-01 en Semgrep) | **CERRADO** (E-16). Encontró un **verdadero positivo**: `OyentesPuntos.java:36` (Codex H-13 = AC R3.4), que se corrige en U-26b. Residual BAJO, AC R3-02: no detecta `double x = montoCts;` ni `Double.valueOf(montoCts)` → R8 |
| C-R2-6 (la clave de ZAP en los logs) | **CERRADO** (E-18) |
| C-R2-7 (huecos de SQL, PII y CORS) | **CERRADO** (E-19). Residual BAJO, AC R3-01: falsos positivos del corte SQL con `replace`/`concat` sobre literales. Hoy no afectan código real, pero podrían romper el build con un SQL legítimo → R8 |
| L-1 / E-17 | Resuelto por **U-26** en el paquete `-kpis-` (aritmética entera, sin excepción en Semgrep) |

**Verificación propia de los dos casos Java que salieron en esta ronda:**
- `OyentesPuntos.java:36`: `"Bono de racha x" + (e.multiplicadorX100() / 100.0)`. Es un `double` para el texto que se guarda en el ledger de puntos, en formato no es-VE (`x1.25`). La **cantidad** acreditada sale de `e.bonoRacha()`, que es entero. Verdadero positivo de R-01 y de DESIGN es-VE: se corrige en **U-26b** (paquete `-puntos-`, doble auditoría).
- `ServicioConsolidado.java:134-136` (AC, INFO): la volatilidad del perfil de IA se calcula con `double` y `Math.sqrt` y se convierte a Pb.
  - Está en `aplicacion`, no en `dominio`, y **no mueve dinero**.
  - Cambiarlo ahora alteraría los rasgos que consume `reglas-1.2`, así que no se toca en S3.
  - Se declara en R8 como desvío de la letra de R-01 (una raíz cuadrada entera queda para S4).

**Bloqueantes:** ninguno. No hay ningún CRÍTICO que mueva dinero (U-28).

### 11.2 · Lo que pasa a R8 (aceptado por U-28)

1. **C-R2-4, residual MEDIO:** la integridad del archivado local (`rm -rf` y `find` sin verificar; archivado interrumpido sin `resumen.txt`). Plan para S4: comprobar los estados y un inventario por corrida.
2. **H-14 (BAJO):** el demonio de ZAP reutilizado puede acreditar rutas por su historial. Mitigación vigente: CI y el script usan un contenedor nuevo.
3. **H-11 residual (BAJO):** un JSON de alertas de forma inesperada da exit 1.
4. **R3-01 (BAJO):** falsos positivos del corte SQL con `replace`/`concat` de literales.
5. **R3-02 (BAJO):** los falsos negativos de R-01 (asignación implícita a `double`, `Double.valueOf`) y los límites declarados de `ahorra.yml:11-20`.
6. **INFO:**
   - `ServicioConsolidado.java:134-136` (`double` en la volatilidad del perfil de IA);
   - la clave efímera de ZAP;
   - los límites sintácticos e intra-archivo de las reglas;
   - y lo ya listado en §10.5.
7. **Preexistentes de §8** (PIN, PII en claro, token de operador, step-up, hash sin firma) según U-12, U-13 y U-18. Siguen sin aprobación global de seguridad.

### 11.3 · Condiciones de la Ola 3 para el APROBADO final de R5

Todo lo que no se ejecute se registra como `NO EJECUTADO` con su motivo.

1. **SBOM** CycloneDX de núcleo y simuladores, más `trivy sbom`, con el corte CRITICAL corregible y la evidencia archivada.
2. **ZAP contra el núcleo** (compose o JAR aislado): `zap-api.json` con cobertura `true` **por ruta y por la sesión de ZAP** (E-13), `zap-api-urls.txt` y triage.
3. **`trivy image`** de las dos imágenes construidas, con su corte, y el **UID no root** de los simuladores comprobado en ejecución (E-11).
4. **Actions: el push lo hace el usuario (U-29).** La mesa le entrega qué subir, a qué rama sugerida y qué revisar. Se archiva el resultado de los jobs `ci`, `devsecops` (`sast`, `secretos`, `sca`, `dast`), `evaluacion-ia` y `entrega`, incluida la prueba de E-12 con un secreto sintético si el usuario la autoriza.
5. **Corte `sast` en verde** tras **U-26b** (`OyentesPuntos.java:36`) y U-26 (`CalculadoraKpis`), sin `nosemgrep` ni exclusiones. Hoy está rojo **solo** por `OyentesPuntos.java:36`.
6. Los controles negativos de los cuatro cortes, en CI o en el script, con su evidencia.

### 11.4 · Veredicto

**APROBADO CON OBSERVACIONES (doble)** en lo construido y verificado localmente (R5). Las observaciones son las de §11.2, aceptadas por U-28.

El **APROBADO final de R5** queda **condicionado a las condiciones 1 a 6 de §11.3**. En la entrega del domingo, el pipeline se presenta como "construido, verificado localmente y con doble auditoría". La ejecución en Actions y el DAST contra el núcleo se presentan con el resultado real de la Ola 3, o como `NO EJECUTADO` con su motivo.
