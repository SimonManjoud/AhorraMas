# 2026-11-26-s3-devsecops · Auditoría interna (Auditor-Claude) — R5 · Pipeline CI/CD + DevSecOps

| Campo | Valor |
|---|---|
| Tema | R5 del plan `2026-11-26-s3-plan.md`: `ci.yml`, `devsecops.yml`, `dependabot.yml`, reglas Semgrep propias y sus pruebas, `.gitleaks.toml`, `.zap/reglas.tsv`, `scripts/devsecops_local.sh` y evidencias archivadas |
| Fecha | Ronda 1: 2026-11-26 · Ronda 2: 2026-11-27 · **Ronda 3 (final, U-28): 2026-11-27** (America/Caracas) |
| Auditor | Auditor-Claude (interno, independiente del Carpintero-DevSecOps). No edité código. No hice commit ni push |
| Independencia | **No leí** `2026-11-26-s3-devsecops-auditoria-codex.md` antes de emitir ninguno de mis tres veredictos (ronda 2: ninguna parte del archivo; ronda 3: ninguna sección "Ronda 3"; de su ronda 2 solo conozco lo consolidado en `-cierre.md` §10). Las severidades de los hallazgos preexistentes las fijé con el código antes de ver las filas U-14/U-15 que la mesa agregó a `-decisiones.md` mientras auditaba (ver P-04) |
| Base | Ronda 1: commit `6a2a7c9` más el árbol de trabajo (copia aislada `scratchpad/snap-devsecops-auditor-claude`, **idéntica byte a byte** al repo en los 9 archivos de R5 y en `docker-compose.yml`, verificado con `cmp`). Ronda 2: copia `scratchpad/snap-devsecops-r2-auditor-claude`, idéntica en 18 archivos (ver "Ronda 2") |
| **Veredicto vigente (ronda 3, final)** | **APROBADO CON OBSERVACIONES** en lo construido y verificado localmente: E-12…E-19 cierran C-R2-1 (ALTO) y C-R2-2…C-R2-7 (verificado ejecutando, con controles negativos). Quedan 2 BAJO y 3 INFO (se documentan, U-28). Condiciones: corte `sast` **rojo** por `OyentesPuntos.java:36` (detección correcta) hasta U-26b; Ola 3 pendiente. El estado doble depende de Codex (U-22) |
| Veredicto ronda 2 | RECHAZADO formal, sin bloqueantes (1 MEDIO, R2-01, hoy cerrado por E-16) |
| Veredicto ronda 1 | RECHAZADO (4 MEDIO, hoy cerrados) |
| Conteo R5 | Ronda 1: CRÍTICO 0 · ALTO 0 · MEDIO 4 · BAJO 7 · INFO 3 · Ronda 2: CRÍTICO 0 · ALTO 0 · MEDIO 1 · BAJO 5 · INFO 4 · **Ronda 3: CRÍTICO 0 · ALTO 0 · MEDIO 0 · BAJO 2 · INFO 3** |
| Preexistentes (fuera de alcance) | P-01 ALTO · P-02 ALTO · P-03 MEDIO · P-04 ALTO (en el commit base; la corrección U-14 está en curso y no la audité) · P-05 MEDIO · P-06 MEDIO |

---

## 1 · Alcance revisado

- `.github/workflows/ci.yml` (150 líneas), `.github/workflows/devsecops.yml` (185), `.github/dependabot.yml` (33).
- `.semgrep/ahorra.yml` (98), `.semgrep/tests/ahorra.java` (83), `.gitleaks.toml` (28), `.zap/reglas.tsv` (34).
- `scripts/devsecops_local.sh` (167).
- `docs/auditorías/2026-11-26-s3-evidencias/devsecops/*` (19 archivos) y `2026-11-26-s3-devsecops-cambios.md`.
- Vecinos que el pipeline usa o escanea: `docker-compose.yml`, `backend/Dockerfile`, `mocks/simuladores/Dockerfile`,
  `.gitignore`, `scripts/prueba_e2e.py` (argumentos y dependencias), `application.yml` y `application-test.yml` (los
  secretos que ve Gitleaks), `SeguridadConfig.java` (rutas públicas de DAST), `BackofficeUiConfig.java` (destino de ZAP),
  las clases señaladas por S-1…S-3 y las pruebas `Evaluacion*Test.java` que invoca `ci.yml`.
- **Fuera de alcance:** los borradores R8 (`-stride-owasp.md`, `-proteccion-datos.md`, `-arquitectura-datos.md`) y los
  paquetes IA y Seguridad. Los hallazgos preexistentes que reportó el Carpintero se verifican en la §7.

## 2 · Contexto leído

- `CLAUDE.md` y `AGENTS.md` completos (checklist §2, formato §3, §4.5 preexistentes).
- `README.md` y `PRODUCT.md` completos. `DESIGN.md`: frontmatter y estructura (no aplica a R5).
- `docs/arquitectura.md` completo. `docs/contrato-api.md` completo. `docs/contrato-simuladores.md`: convenciones y §1–§2
  (no aplica a R5 más allá de los puertos 8080/8090).
- `2026-11-26-s3-plan.md`: cabecera, §0, §2 (no disponible), §3 (E-01…E-14), D-09…D-14 y R5 completa.
- `2026-11-26-s3-decisiones.md` completo, incluidas U-10…U-15, que se agregaron durante la auditoría.
- `2026-11-26-s3-devsecops-cambios.md` completo.
- Enunciado del curso (`referencias/Instrucciones_Proyecto_Fintech_IA_Alumnos_1.txt`): Sesión 3, entregables y rúbrica.
  El requisito es: "Pipeline CI/CD con SAST, análisis de dependencias (SCA), escaneo de secretos y DAST básico".
- Código abierto para los preexistentes: `ServicioAcceso.java`, `ServicioTokens.java`, `VerificadorStepUp.java`,
  `SeguridadConfig.java` (base y árbol), `ServicioConciliacion.java` (base y árbol), `SuicheHttp.java:91`,
  `V2__identidad.sql`, `PersistenciaIdentidadJdbc.java`, `ManejadorErrores.java`, `ValidadorSecretos.java` y
  `backoffice/index.html` (almacenamiento del token).

## 3 · Evidencia ejecutada (en mi copia aislada, con las mismas imágenes y digest que el script)

Entorno: Windows 11, Git Bash, Docker 29.9.2. Salidas en
`C:\Users\sebas\AppData\Local\Temp\claude\65e6b03abaaf1487\5fb98da3-281d-4361-9afe-a9c17d62f9da\scratchpad\aud-devsecops-out\`.

| # | Comando (resumen) | Resultado real | ¿Coincide con la evidencia del Carpintero? |
|---|---|---|---|
| A1 | `docker buildx imagetools inspect` de las 5 imágenes (semgrep 1.184.0, gitleaks v8.30.1, trivy 0.76.2, zaproxy 2.17.0, actionlint 1.7.12) | Los 5 digest del registro **coinciden** con los fijados en `devsecops.yml:32-35` y `devsecops_local.sh:26-30` | Sí |
| A2 | `git ls-remote` de checkout v7.0.1, setup-java v6.2.0, upload-artifact v7.0.2, setup-python v7.1.0 y flutter-action v2.23.0 | Las 5 etiquetas resuelven al **mismo SHA** fijado en los workflows (son etiquetas ligeras, así que el SHA es el del commit) | Sí |
| A3 | `actionlint:1.7.12@sha256:b1934e… -no-color -verbose` | `exit=0`, "Found 0 errors in 2 files". La imagen trae `shellcheck 0.11.0` (`which shellcheck`), así que también se revisaron los `run:` | Sí (su `actionlint.log` está vacío, 0 bytes; es lo normal con exit 0) |
| A4 | `semgrep --test --config .semgrep/ahorra.yml .semgrep/tests/ahorra.java` | `4/4: ✓ All tests passed`, `exit=0` | Sí |
| A5 | Escaneo completo (`p/java`, `p/owasp-top-ten`, `p/github-actions`, `p/dockerfile` + reglas propias, `--no-git-ignore`) | 104 reglas, 196 archivos, **4 hallazgos** (S-1 `PersistenciaCofreJdbc.java:213`, S-2/S-3 `PersistenciaPuntosJdbc.java:45,47`, S-4 `mocks/simuladores/Dockerfile:13`), 0 errores | Sí, el mismo conjunto que `semgrep.json` (sha256 `306c9ddc…` verificado) |
| A6 | Corte: `--error --severity ERROR --config .semgrep/ahorra.yml` | **`exit=1`**, 3 hallazgos, "Rules run: 3" (la regla CORS es WARNING), 175 archivos | Sí |
| A7 | **Sondas propias** contra las reglas (`aud-devsecops-out/sondas/Sondas.java`, 28 casos) | Detectó 6 de 28; ver H-01 y H-06 | — (el Carpintero no lo hizo) |
| A8 | `gitleaks git` con `.gitleaks.toml` y sin él (historial) | `exit=0` en ambos, "5 commits scanned … no leaks found" | Sí |
| A9 | `gitleaks dir` (árbol de trabajo) con y sin `.gitleaks.toml` | **`exit=1`, 1 hallazgo:** `generic-api-key` en `backend/src/test/resources/application-test.yml:6` (`jwt-secreto`, agregado por R6 en el árbol) | **No lo cubre la evidencia** (ver H-02) |
| A10 | Repositorio sintético propio: llave JWT de desarrollo en `cfg/` y en `prod/`, la misma llave con un sufijo, un secreto aleatorio y un `ghp_` aleatorio | Sin config: 5 hallazgos. Con config: 3. Se suprimen **solo** las dos apariciones exactas de la llave de desarrollo; el sufijo, el aleatorio y el PAT se reportan | La allowlist discrimina por valor exacto con anclas. Pero también suprime la llave en `prod/` (H-05) |
| A11 | Explicación de "5 de 7 commits" | `46d9051` solo trae un PDF (binario) y `6a2a7c9` solo elimina líneas (`claude.md` −12). Gitleaks analiza líneas añadidas en parches de texto, así que esos dos commits no aportan nada que escanear | Resuelve la duda abierta del Carpintero (INFO I-02) |
| A12 | `trivy fs --scanners vuln --list-all-pkgs` en backend, simuladores y app (`~/.m2` montado solo lectura, caché nueva `aud-trivy-cache`) | 109, 40 y 99 paquetes; **0 vulnerabilidades** (base de CVE descargada el 2026-11-27 03:06 UTC) | Sí (109 y 40; app 0) |
| A13 | `trivy config .` | 3 fallas: `DS-0002` HIGH (`mocks/simuladores/Dockerfile`) y `DS-0026` LOW (×2) | Sí |
| A14 | Corte SCA local (`--severity CRITICAL --ignore-unfixed --exit-code 1 .`) y además HIGH+CRITICAL | `exit=0` en ambos; 0 en los 3 objetivos | Sí |
| A15 | **Corte SCA por la vía de CI** (`trivy sbom --severity CRITICAL --ignore-unfixed --exit-code 1`) sobre un CycloneDX sintético con `log4j-core 2.14.1` | **`exit=1`**, CVE-2021-44228 CRITICAL detectado. El corte de `devsecops.yml:131-132` sí rompe el build | — |
| A16 | `.zap/reglas.tsv` cargado con el propio `zap_common.load_config` dentro de la imagen ZAP 2.17.0 fijada | Formato válido: 29 reglas (10 FAIL, 15 WARN, 4 IGNORE). `zap-baseline.py:327-328,506-510`: `-I` solo anula la salida 2 (WARN); FAIL sigue devolviendo 1 | — |
| A17 | `shellcheck v0.10.0` sobre `scripts/devsecops_local.sh` | `exit=0` | Sí |
| A18 | Versión de Flutter `3.47.9` (`ci.yml:102`) contra `releases_linux.json` | Existe en `stable` (2026-10-29) | — |
| A19 | Semgrep extra (`p/javascript`, `p/python`, `p/owasp-top-ten`) sobre `tablero-kpis/`, `scripts/prueba_e2e.py` y `backend/src/main/resources/static` | 8 archivos, 0 hallazgos | — (fuera del alcance del pipeline, ver H-08) |
| — | DAST (ZAP baseline contra `docker compose`) | **NO EJECUTADO**: la mesa prohíbe levantar servicios (otros agentes usan 8080/8090). Es `PENDIENTE (Ola 3)` en el paquete | — |
| — | SBOM CycloneDX (`makeBom`) | **NO EJECUTADO**: requiere Maven, que la mesa prohíbe en esta auditoría | — |
| — | Corrida en GitHub Actions | **NO EJECUTADO**: no hay push autorizado. Los cortes de CI se verificaron reproduciendo sus comandos en local (A6, A9, A10, A15, A16), no en un runner | — |

**Nivel de confianza:** alto en SAST, secretos, SCA de manifiestos, fijación de versiones y permisos. Bajo en DAST y SBOM
(no ejecutados por nadie) y medio en el comportamiento real en Actions (nunca corrió).

## 4 · Tabla de hallazgos (R5)

| ID | Sev. | Ubicación | Resumen |
|---|---|---|---|
| H-01 | **MEDIO** | `.semgrep/ahorra.yml:25-36`, `:49-57`, `:69-82`; `.semgrep/tests/ahorra.java` | Las reglas propias tienen falsos negativos sistemáticos que las pruebas no cubren. R-01 no ve componentes de *record*, tipos de retorno, arreglos ni lambdas. PII en log no ve concatenación, `toString` de objetos, `String.valueOf` ni la API fluida. SQL no ve el texto armado en una variable, en `StringBuilder` ni con `+=` |
| H-02 | **MEDIO** | `backend/src/test/resources/application-test.yml:6`; `devsecops.yml:84-90`; `devsecops_local.sh:104-107` | El primer push dejará rojo el job `secretos` (llave de prueba de R6 que no está en la allowlist), y el script local no puede anticiparlo porque solo escanea el historial |
| H-03 | **MEDIO** | `devsecops.yml:164-171`; `devsecops_local.sh:142-149`; `.zap/reglas.tsv:24` | El DAST tal como está diseñado no ejercita la API autenticada: poblar con el e2e no pasa por ZAP y el FAIL 10062 (R-02, PAN) nunca ve respuestas con datos. Además no se ha ejecutado |
| H-04 | **MEDIO** | `.gitignore:3` (`*.log`); `devsecops_local.sh:160-161` | 11 de los 19 archivos de evidencia (`*.log`, entre ellos `semgrep-corte.log`, `trivy-corte.log` y `gitleaks.log`) están ignorados por Git y no se versionarán, aunque `-cambios.md` los cita |
| H-05 | BAJO | `.gitleaks.toml:6-7`, `:15-28` | La allowlist por valor ignora la ruta: la llave JWT de desarrollo en un archivo `prod/` no se reporta (A10). El encabezado da a entender lo contrario |
| H-06 | BAJO | `.semgrep/ahorra.yml:94-98` | `ahorra-cors-comodin` no detecta `Arrays.asList("*")`, listas mixtas, `CorsRegistry.allowedOrigins("*")` ni `@CrossOrigin` (0 de 5 en las sondas) |
| H-07 | BAJO | `backend/Dockerfile:2,9`; `mocks/simuladores/Dockerfile:2,9`; `docker-compose.yml:6`; `dependabot.yml:26-33`; `-cambios.md` §5.4 | SCA sin escaneo de imágenes ni del binario nativo PostgreSQL 17.6.0 embebido. El "límite" no tiene triage de riesgo aceptado con vencimiento. Las imágenes base usan etiquetas flotantes y Dependabot no cubre `docker-compose.yml` |
| H-08 | BAJO | `devsecops.yml:60` | El alcance SAST no incluye `tablero-kpis/*.js`, `scripts/*.py`, la app Dart ni el JS del backoffice (12 `innerHTML`), y no se declara como límite |
| H-09 | BAJO | `devsecops_local.sh:112-116`, `:131-132`, `:149`, `:166-167` | El script local no reproduce exactamente CI, y un DAST abortado por el puerto 8080 termina con "Política de corte: OK" |
| H-10 | BAJO | `ci.yml:134-140` | `evaluacion-ia` queda en verde aunque las pruebas no existan o se renombren (`failIfNoSpecifiedTests=false`); hoy ya existen |
| H-11 | BAJO | `ci.yml`, `devsecops.yml` | El enunciado pide "CI/CD", pero no hay etapa de entrega (ni artefacto desplegable ni imagen) |
| I-01 | INFO | S-1…S-3 | El corte SAST está rojo con razón (A6). El triage es honesto (verificado en el código). U-10 decide reescribir como SQL literal: es condición para un pipeline verde |
| I-02 | INFO | Gitleaks | "5 de 7 commits" queda explicado (A11): no es un hueco |
| I-03 | INFO | `devsecops.yml:57`; `-cambios.md` §7.5 | Los rulesets del registro (`p/java`…) no están fijados; el riesgo está reconocido. Opcional: vendorizar un snapshot |

## 5 · Detalle por hallazgo

### H-01 · MEDIO · Reglas propias de Semgrep con falsos negativos sistemáticos y pruebas que no los cubren
- **Regla/contrato:** R-01 "fuera del dominio" (el propósito declarado en `ahorra.yml:4`), CP-ISO-05 y CP-ISO-08 del plan
  de certificación. AGENTS §2.G (las pruebas deben probar la regla, no la implementación).
- **Evidencia (A7, verificado ejecutando):** sondas en `aud-devsecops-out/sondas/Sondas.java` con las reglas tal cual.

  | Regla | Detecta (✓) | NO detecta (✗) |
  |---|---|---|
  | `ahorra-r01-dinero-en-punto-flotante` | `double saldoCts = 0;` y `Double montoUsdCts = null;` (variables locales) | `record PagoR(double montoCts, …)`; `double totalCts() {…}` (retorno); `double[] montosCts;`; `(double comisionPb) -> …`; `var tasaX10000 = 1.5;` |
  | `ahorra-sql-concatenado` | `jt.queryForList("…" + col)`; `jdbc.sql("""…""" + col)` | `String sql = "…" + col; jdbc.sql(sql)`; `new StringBuilder(…).append(col).toString()`; `q += col; jdbc.sql(q)` |
  | `ahorra-pii-en-log` | `log.info("x {}", u.cedula())`; `u.getCedula()` | `log.info("cedula=" + cedula)`; `String.valueOf(cedula)`; `log.atInfo().log("x {}", cedula)`; `log.info("x {}", u)` (el `toString` de un *record* imprime todos sus campos); `nombre`/`fechaNacimiento` (no están en la lista) |

  El hueco del *record* es el que más pesa. Fuera del dominio, los DTO web y de persistencia del núcleo son *records*,
  y esa es justo la zona que ArchUnit no cubre y que esta regla dice cubrir. Hoy no hay violaciones reales: grep de
  `double|float` en `src/main` → solo `ServicioConsolidado.java:134-135`, que no es dinero. Pero el corte no protegería
  de una regresión.
  Hay un ejemplo real de la clase que no se ve: `ManejadorErrores.java:68` registra
  `e.getMostSpecificCause().getMessage()` de una `DataIntegrityViolationException`. PostgreSQL incluye en ese mensaje la
  clave en conflicto (`usuario_cedula_uk`, sobre la cédula en claro, `V2__identidad.sql:25`) o la fila completa en una
  violación de `CHECK`. La regla no puede verlo (verificado en el código, no ejecutado; hoy solo se alcanza por carrera,
  porque `ServicioAcceso.java:72` valida la cédula antes).
- **Reproducción:** `semgrep scan --config .semgrep/ahorra.yml --json sondas/Sondas.java` → 6 resultados de 28 casos.
- **Recomendación:** (1) R-01: agregar los patrones `record $R(..., $T $V, ...)`, `$T $V(...) { ... }` (retorno),
  `$T[] $V;` y `($T $V) -> $E`. (2) SQL: pasar a `mode: taint` con fuente "concatenación o `format` de cadena no
  constante" y sumidero "primer argumento de `sql/query/update/…`", o sumar `pattern-inside` para la variable asignada.
  (3) PII: aceptar `$V` en cualquier subexpresión del argumento (`pattern: $LOG.$NIVEL(..., <... $V ...>, ...)`), sumar
  `atInfo().log`, `System.out.println` y `nombre|segundoNombre|primerApellido|segundoApellido|fechaNacimiento|titular`,
  y considerar `getMessage()` de excepciones SQL.
- **Prueba sugerida:** pasar cada fila ✗ de la tabla a `ruleid:` en `.semgrep/tests/ahorra.java`, con su negativo
  `ok:` (p. ej. `record X(long montoCts)`, `log.info("id {}", idUsuario)`), y mantener `semgrep --test` como corte.

### H-02 · MEDIO · El job `secretos` fallará en el primer push y el script local no lo anticipa
- **Regla:** criterio 3 de R5 ("ningún secreto real detectado; los de desarrollo, allowlisteados con justificación");
  AGENTS §2.G (la evidencia debe coincidir con lo que pasará).
- **Evidencia (A9, verificado ejecutando):** `gitleaks dir` con `.gitleaks.toml` → `exit=1`, `generic-api-key` en
  `backend/src/test/resources/application-test.yml:6` (`jwt-secreto: oTCmkq…`, valor aleatorio que agregó R6 en el árbol;
  `git diff 6a2a7c9` lo confirma). No está en la allowlist (`.gitleaks.toml:18-28` solo tiene las 4 llaves de
  desarrollo). Cuando se confirme ese cambio, `gitleaks git` (`devsecops.yml:89`) lo verá en el commit nuevo y el job
  fallará. `-cambios.md` §5.3 dice "Ningún secreto real detectado"; es cierto **para el historial**. §7.3 reconoce que
  los archivos sin confirmar se revisarán "en el primer push", pero no lo comprobó, y `devsecops_local.sh:104-107` solo
  ofrece el modo `git`.
- **Escenario:** push autorizado en la Ola 3 → `secretos` rojo → se tienta a "arreglarlo" a prisa ampliando la allowlist.
- **Recomendación:** decidirlo antes del push, con registro. (a) Allowlist de las 4 llaves **de prueba** por ruta y
  valor (`[[allowlists]]` con `paths = ['''^backend/src/test/resources/application-test\.yml$''']`, `regexes` exactos y
  `condition = "AND"`), con justificación y vencimiento. O (b) generar las llaves de prueba en tiempo de ejecución
  (p. ej. `@DynamicPropertySource`) para que nada parecido a un secreto llegue al repo. Además, sumar al script un paso
  `gitleaks dir` (o `git --staged`) para cubrir lo que aún no está en el historial.
- **Prueba sugerida:** `gitleaks dir . --config .gitleaks.toml` con `exit=0` como corte local antes de pedir push.

### H-03 · MEDIO · El DAST diseñado no observa la API; el FAIL de PAN (R-02) no se ejerce
- **Regla:** requisito del curso "DAST básico"; R-02; plan D-09 (poblar con `prueba_e2e.py` antes de ZAP).
- **Evidencia (verificado en el código, no ejecutado):** `zap-baseline.py -t http://localhost:8080/backoffice/`
  (`devsecops.yml:170`) usa la araña tradicional sobre una SPA estática (`BackofficeUiConfig.java:13-14`) cuyo
  contenido se pide por `fetch` con Bearer. ZAP no se autentica y no corre la araña AJAX (`-j`). `prueba_e2e.py`
  (`devsecops.yml:165`) habla directo con el núcleo, **no a través del proxy de ZAP**, así que poblar no agrega tráfico
  que ZAP vea. Las reglas pasivas solo evaluarán cabeceras de HTML/JS estático y de respuestas 401/405. La línea
  `10062 FAIL (PII Disclosure — R-02 …)` (`.zap/reglas.tsv:24`) da una garantía que el escaneo no puede dar. El DAST
  sigue sin ejecutarse (`-cambios.md` §6).
- **Recomendación:** que el tráfico autenticado pase por ZAP. Opciones: ZAP en modo demonio con
  `prueba_e2e.py` usando `HTTPS_PROXY/HTTP_PROXY` (urllib lo respeta) y después `zap-baseline` sobre la sesión; o
  `zap-api-scan.py` con un OpenAPI generado y la cabecera `Authorization` inyectada por `-z "-config replacer…"`.
  Documentar en el triage la cobertura real (URLs vistas) y no presentar 10062 como control de R-02 mientras no vea la API.
- **Prueba sugerida:** en la corrida de la Ola 3, que `zap-baseline.json` liste al menos un `GET /api/v1/consolidado` y un
  `GET /api/v1/tarjetas` con 200 entre los mensajes analizados.

### H-04 · MEDIO · Evidencia `*.log` que Git ignora
- **Regla:** criterio 2 de R5 (reportes reales en `docs/auditorías/…/devsecops/`); CLAUDE.md §4.8 (evidencia real y
  trazable).
- **Evidencia (verificado ejecutando):** `git check-ignore -v` → `.gitignore:3:*.log` para `semgrep-corte.log`,
  `trivy-corte.log` y `gitleaks.log` (y los otros 8 `.log`). El patrón ya está en el commit base. `--archivar` copia
  `*.log` a la carpeta de evidencias (`devsecops_local.sh:160-161`). El paquete cita esas salidas como prueba del corte,
  y al hacer push quedarán solo `resumen.txt`, los JSON y los SARIF.
- **Recomendación:** sin tocar `.gitignore` (el plan lo prohíbe): que `--archivar` copie los registros como `*.log.txt`
  (o `.txt`). Si el usuario lo autoriza, una negación `!docs/auditorías/**/*.log`.
- **Prueba sugerida:** después de archivar, `git status --porcelain --ignored docs/auditorías/2026-11-26-s3-evidencias`
  no debe mostrar `!!`.

### H-05 · BAJO · Allowlist de Gitleaks independiente de la ruta
- **Evidencia (A10):** con la llave JWT de desarrollo en `prod/application-prod.yml:3` del repo sintético, Gitleaks
  **no** la reporta. `.gitleaks.toml:6-7` dice que "estos valores en una ruta nueva" siguen reportándose "si no coincide
  con el valor exacto", lo que se presta a confusión: el valor exacto se suprime en cualquier ruta. Lo compensa en tiempo
  de ejecución `ValidadorSecretos.java:24-27,44` (rechaza llaves de desarrollo fuera de `local/docker/test`; es de R6 y
  tiene su propia auditoría).
- **Recomendación:** `[[allowlists]]` con `paths` (`application.yml`, `docker-compose.yml`) y `condition = "AND"`, y
  corregir el comentario. **Prueba:** caso sintético A10 con la llave en `prod/` → debe reportarse.

### H-06 · BAJO · Regla CORS de alcance mínimo
- **Evidencia (A7):** 0 de 5 detecciones: `setAllowedOriginPatterns(Arrays.asList("*"))`, `List.of("*", "http://x")`,
  `registry.addMapping(..).allowedOrigins("*")`, `@CrossOrigin` sin argumentos (que permite todo) y
  `@CrossOrigin(origins="*")`. Es WARNING y no corta.
- **Recomendación:** `pattern-either` con `$C.$M(..., "*", ...)` para `setAllowedOrigin*|addAllowedOrigin*|allowedOrigin*`,
  `Arrays.asList(..., "*", ...)` y la anotación. Agregar esos casos a las pruebas.

### H-07 · BAJO · Brechas de SCA declaradas a medias
- **Evidencia:** A12 lista `io.zonky.test.postgres:embedded-postgres-binaries-*:17.6.0`. Trivy lo trata como coordenada
  Maven y no mapea los CVE del servidor PostgreSQL que trae dentro. Ese binario es el que corre en el perfil `local`, el
  de la demo. `-cambios.md` §5.4 lo anota como "Límite", pero sin decisión de triage (el plan exige corregir, falso
  positivo o riesgo aceptado con vencimiento). No hay `trivy image` sobre las imágenes que el job `dast` ya construye. Las
  bases son flotantes (`maven:3.9-eclipse-temurin-21`, `eclipse-temurin:21-jre`, `postgres:17`) y Dependabot no tiene el
  ecosistema `docker-compose` para `postgres:17`.
- **Recomendación:** `trivy image` (reporte + corte CRITICAL) sobre `ahorra-dast-nucleo` y `-simuladores` tras el
  `compose up`; fijar las bases por digest; sumar `package-ecosystem: docker-compose` en `/`; y una fila de riesgo aceptado
  con vencimiento para PostgreSQL embebido (versión menor 17.6, de agosto de 2025; no verifiqué con escáner los CVE
  posteriores).

### H-08 · BAJO · Alcance SAST no declarado
- **Evidencia:** los objetivos de `devsecops.yml:60` son `backend/src/main`, `mocks/simuladores/src/main`, `.github` y los
  Dockerfile. Quedan fuera `tablero-kpis/*.js`, `scripts/prueba_e2e.py` y la app Flutter. El JS en línea de
  `backoffice/index.html` se lista como escaneado, pero las reglas JS no analizan `<script>` dentro de HTML (tiene 12
  `innerHTML`). A19: hoy esos archivos dan 0 hallazgos.
- **Recomendación:** sumar `tablero-kpis scripts` y `--config p/javascript --config p/python`, y declarar como límite la
  app Dart (`flutter analyze` no es SAST de seguridad). El enunciado pide pasar "todo código generado por IA" por SAST.

### H-09 · BAJO · El script local no es un espejo exacto de CI
- **Evidencia:** (a) SCA por `trivy fs` sobre `pom.xml` (`:112-113`) en lugar de SBOM (CI `:117-132`); está documentado.
  (b) El corte Trivy se hace sobre `.` (`:116`) y en CI por objetivo. (c) `prueba-e2e` es "reporte" (`:149`), pero en CI
  un fallo del e2e rompe el job (`devsecops.yml:165`). (d) Si el puerto 8080 está ocupado, `:131-132` escribe "ABORTADO"
  pero `CORTE_FALLIDO` sigue en 0 y el script termina con "Política de corte: OK" (`:166-167`). (e) `--no-git-ignore`
  solo en local (es una decisión razonable).
- **Recomendación:** que el aborto del DAST marque el corte como fallido (o una salida distinta, p. ej. 4), y que el
  e2e sea `paso prueba-e2e 1` para igualar a CI.

### H-10 · BAJO · `evaluacion-ia` puede pasar en verde sin evaluar nada
- **Evidencia:** `ci.yml:138-139` (`-Dtest=… -Dsurefire.failIfNoSpecifiedTests=false`). Hoy las dos pruebas existen
  (`EvaluacionLlmVivoTest.java`, `EvaluacionGuardrailSalidaTest.java`), así que la bandera ya no hace falta. Si alguna se
  renombra, el job queda en verde y vacío.
- **Recomendación:** quitar la bandera o comprobar que exista `backend/target/evaluacion-ia/llm.json` al final del job.

### H-11 · BAJO · No hay "CD"
- **Evidencia:** ningún job produce un entregable desplegable. Se suben reportes, no el jar, el APK ni la imagen. El
  enunciado dice "Pipeline CI/CD".
- **Recomendación:** un job `entrega` en `main` que suba como artefactos `nucleo-*.jar`, `simuladores-*.jar` y el APK de
  depuración (`flutter build apk --debug`), o que construya las imágenes sin publicarlas. Así se cumple la letra sin
  pedir permisos extra.

### I-01 · INFO · Corte SAST rojo, triage honesto
S-1: `PersistenciaCofreJdbc.java:213` concatena `filtro`, que solo recibe los literales `:204` y `:209`, y el valor va
como parámetro (`:218`). S-2/S-3: `PersistenciaPuntosJdbc.java:45,47` concatena `columna`, que viene de los literales
`:31`, `:36` y `:41` en un método privado. El diagnóstico del Carpintero es exacto ("verdadero positivo del patrón, no
explotable hoy") y no relajó la regla. U-10 manda reescribir como SQL literal; hasta que eso llegue (con doble
auditoría), `sast` queda rojo, y así debe ser. S-4/DS-0002 (los simuladores corren como root) es verdadero positivo y no
corta, por diseño (D-09).

### I-02 · INFO · Conteo de commits de Gitleaks
Ver A11. No hay que hacer nada.

### I-03 · INFO · Reglas del registro sin fijar
Reconocido en `-cambios.md` §7.5. Para reproducibilidad académica se puede guardar `semgrep --dump-config` o un snapshot de
los rulesets junto a las evidencias.

## 6 · Lo que está bien (verificado)

- **Los 4 requisitos del curso tienen un job cada uno** y su corte rompe el build: SAST (A6 `exit=1` real), secretos
  (A10 `exit=1` sintético), SCA (A15 `exit=1` con log4j por la vía `trivy sbom` de CI) y DAST (`reglas.tsv` válido para
  el propio parser de ZAP, FAIL → salida 1 con `-I`, A16). El DAST está diseñado pero no ejecutado; está marcado como tal.
- **Cadena de suministro:** 5 de 5 acciones fijadas por SHA (A2), 5 de 5 imágenes por etiqueta + digest (A1), ninguna
  `latest`, `cyclonedx-maven-plugin:2.9.3` fijado. `dependabot.yml` con `cooldown` de 14 días.
- **Superficie de Actions:** `permissions: contents: read` en el nivel superior y ningún job lo amplía. Sin
  `pull_request_target`. Sin `secrets.*`. `persist-credentials: false` en los 7 checkouts. `timeout-minutes` en todos
  los jobs. **Ninguna expresión `${{ }}` dentro de `run:`**: solo aparecen en `concurrency.group` y en `with.path`
  (`ci.yml:18,148`, `devsecops.yml:27`). La variable de entorno `$SALIDA` es constante.
- **Allowlist de Gitleaks mínima:** 4 valores exactos anclados `^…$`, con justificación y vencimiento. Hoy no suprime
  nada en el historial real (A8, con y sin configuración: 0) y discrimina el sufijo y los secretos aleatorios (A10).
- **Evidencia coherente:** mis corridas reproducen exactamente los conteos archivados (Semgrep 4/3, Gitleaks 0, Trivy
  109/40/0 y config 3), y los sha256 citados en `-cambios.md` coinciden con los archivos.
- **Honestidad:** lo `PENDIENTE (Ola 3)` está separado y rotulado (`-cambios.md` §6; `resumen.txt` dice "OMITIDO").
  Los hallazgos de corridas previas se reportan aunque ya se hayan corregido (`dependabot-missing-cooldown`, CORS). No
  hay `nosemgrep`, `.trivyignore` ni IGNORE sin justificación.
- `mvnw` versionado como `100644` (verificado con `git ls-files -s`). El `chmod +x` en CI es correcto y no cambia el
  modo en Git.

## 7 · Hallazgos preexistentes fuera de alcance (AGENTS.md §4.5; verificados en el código, no ejecutados, sin corregir)

Las líneas son del commit base `6a2a7c9` (`git show 6a2a7c9:<ruta>`), salvo que se indique otra cosa.

| ID | Sev. | Ubicación | Regla | Evidencia y escenario | Recomendación (cuando el usuario lo decida) |
|---|---|---|---|---|---|
| P-01 | **ALTO** | `identidad/aplicacion/ServicioAcceso.java:191-200`, `:115`, `:117-121` | Contrato API §1.2 ("3 PIN fallidos ⇒ dispositivo revocado"); AGENTS §2.D | En la 3.ª falla el contador **vuelve a 0** (`:192`). Con una huella nueva, `verificarPin` recibe `null` (`:115`) y no revoca nada. Un dispositivo revocado se **reactiva** con un login con PIN correcto (`:117-121`). `estatus` nunca pasa a `bloqueado` y no hay límite de tasa (E-11). Resultado: fuerza bruta en línea del PIN de 6 dígitos sin bloqueo de cuenta (la cédula es un dato fácil de conocer). Lo atenúa que los pagos exigen OTP (`pin_otp`), pero con nivel `pin` se puede ver la posición, sellar, retirar del cofre, aceptar la IA y activar el saldo rápido | Contador por usuario que no se reinicia hasta un login correcto con espera exponencial; bloqueo de usuario tras N ciclos; no reactivar un dispositivo revocado por `3_fallas` sin un segundo factor. Prueba: 9 PIN erróneos con huellas distintas → `403` usuario bloqueado. **U-11/U-15: sin acción por ahora** |
| P-02 | **ALTO** | `db/migration/V2__identidad.sql:10-16`, `:25`; `PersistenciaIdentidadJdbc.java:218-219` | CLAUDE.md §4.10 y AGENTS §2.D ("PII cifrada AES-256-GCM"); R-06; `docs/arquitectura.md` §5 fila R-06 | Cédula, nombres, apellidos y fecha de nacimiento en columnas en claro. Solo correo y teléfono están cifrados (`:17-21`). `UNIQUE (nacionalidad_doc, cedula)` sobre el valor en claro (`:25`). La documentación dice "PII cifrada" sin matices. Vector de fuga ligado a H-01: `ManejadorErrores.java:68` registra el detalle de PostgreSQL, que puede incluir la cédula | Cédula → índice ciego HMAC + cifrado; nombres y fecha → AES-GCM (migración nueva). Mientras tanto, corregir la afirmación en `arquitectura.md`. **U-12/U-15: documentar** (lo mínimo y obligatorio es que la documentación no afirme un cifrado que no existe) |
| P-03 | **MEDIO** | `compartido/seguridad/ServicioTokens.java:73`; `SeguridadConfig.java:88`; `static/backoffice/index.html:86` | CLAUDE.md §4.10 ("tokens de vida corta") | El token de operador vive 8 h. El validador lo deja pasar sin comprobar nada (`"operador".equals(tipo)` → `success`). "Salir" solo borra `sessionStorage`. No hay revocación del lado del servidor, aunque el token da acceso a límites, conciliación y AML | Vida de 15–30 min con renovación, lista de `jti` revocados al salir y MFA (ya está como límite). **U-13/U-15: documentar** |
| P-04 | **ALTO** (en el commit base) | `pagos/aplicacion/ServicioConciliacion.java:70-72`, `:102-106`; `SuicheHttp.java:91` | CLAUDE.md §4.4 ("conciliación … con hash verificado"); R-19 | Si el hash no coincide, solo se registra un WARN y **se concilia igual**: las diferencias pasan a `CON_DIFERENCIA` y se ordena el **reverso en el suiche** sobre un archivo no íntegro. Eso puede reversar un pago legítimo (dinero). Lo valoré ALTO antes de ver U-14. **En el árbol de trabajo ya hay una corrección en curso** (`ServicioConciliacion.java:73-74`, método `cuarentena` `:128+`, `V12__liquidacion_cuarentena.sql` y `ConciliacionHashInvalidoIntegracionTest.java`) que **no audité** (otro paquete) | Lo cierra la auditoría de U-14. Riesgo que queda, ver P-05 |
| P-05 | **MEDIO** | `SuicheHttp.java:91` | R-19 (autenticidad) | El SHA-256 viaja con el propio archivo y no está firmado: detecta corrupción, no manipulación (quien cambia el contenido recalcula el hash). La cuarentena de U-14 no lo cubre | Firma del emisor (Ed25519/HMAC con llave compartida en la bóveda) verificada antes de conciliar. Documentar en STRIDE (U-13) |
| P-06 | **MEDIO** | `compartido/seguridad/VerificadorStepUp.java:40-44`; `ServicioTokens.java:69`; `application.yml:58` | CLAUDE.md §4.4 (step-up PIN+OTP por pago); AGENTS §2.D (OTP de un solo uso) | El token de step-up solo se valida por tipo, sujeto y nivel. **No se consume** (no hay registro de `jti`), **no se compara con el dispositivo de la sesión** (el claim `dispositivo` se emite pero no se verifica) y no queda ligado a la operación. Un solo PIN+OTP autoriza varios pagos durante 5 min, acotados solo por el límite diario (5 operaciones) | `jti` de un solo uso (tabla o caché con TTL), verificar `dispositivo == UsuarioActual.dispositivo()` y, para `pin_otp`, ligar el monto y la tarjeta en un claim. **U-13/U-15: documentar** |

Nota: el Carpintero reportó cinco preexistentes. Los separo en seis porque P-05 (sin firma) es un riesgo distinto de P-04
(no bloqueante), y la corrección U-14 solo cierra P-04.

## 8 · Condiciones para aprobar R5

1. **H-01:** ampliar las reglas propias (records, retorno, arreglos, lambdas; concatenación y `toString` en logs; SQL vía
   variable) con sus casos `ruleid:`/`ok:` en `.semgrep/tests/ahorra.java` y `semgrep --test` en verde. O, si el usuario
   lo acepta por escrito, declarar esos puntos ciegos como límite en el paquete.
2. **H-02:** decisión registrada sobre las llaves de `application-test.yml` (allowlist por ruta + valor con justificación,
   o generación en tiempo de ejecución) y `gitleaks dir` con `exit=0` en el script, antes de pedir push.
3. **H-03:** DAST de la Ola 3 con tráfico autenticado por ZAP (o la cobertura real declarada y la línea 10062 sin
   presentarla como control de R-02), con los reportes archivados.
4. **H-04:** evidencias que Git sí versione (`.txt`), sin tocar `.gitignore` salvo autorización.
5. **U-10** aplicado con doble auditoría → `sast` en verde. SBOM + `trivy sbom` y la corrida en Actions (con permiso)
   archivados. Re-DAST después de R6/R7, como dice el plan.
6. Los BAJO (H-05…H-11) pueden ir como observaciones con su fix o justificación en el `-cambios.md` de la siguiente ronda.

---

## Ronda 2 (Fase E) — re-auditoría de E-1…E-11

| Campo | Valor |
|---|---|
| Fecha | 2026-11-27 (America/Caracas) |
| Paquete | `-cierre.md` (E-1…E-11) + `-cambios.md` §"Ronda 2 (Fase E)" + `evidencias/devsecops/ronda2/` (33 archivos) |
| Base | Commit `6a2a7c9` + árbol de trabajo. Copia aislada `scratchpad/snap-devsecops-r2-auditor-claude`, **idéntica byte a byte** al repo en los 18 archivos de R5 y en sus vecinos (`ci.yml`, `devsecops.yml`, `dependabot.yml`, `.semgrep/*`, `.gitleaks.toml`, `.zap/*`, `devsecops_local.sh`, `prueba_e2e.py`, ambos `Dockerfile`, `docker-compose.yml`, `application.yml`, `application-test.yml`, `.gitignore`, `.gitattributes`). Verificado con `cmp` |
| Independencia | **No leí** `2026-11-26-s3-devsecops-auditoria-codex.md` (ninguna parte) antes de este veredicto |
| Restricciones respetadas | Sin Maven, sin núcleo, sin 8080/8090 y sin `backend/data/`. Puertos propios: 18191 (ZAP) y 18291 (API falsa), ya liberados. No edité código |
| **Veredicto ronda 2** | **RECHAZADO formal, sin bloqueantes.** E-1…E-11 cierran los hallazgos de la ronda 1 (verificado ejecutando). Queda **1 MEDIO nuevo (R2-01)**, que pide fix o una justificación aceptada por el usuario, más 5 BAJO, 4 INFO y lo `PENDIENTE (Ola 3)` |
| Conteo ronda 2 | CRÍTICO 0 · ALTO 0 · **MEDIO 1** · BAJO 5 · INFO 4 |

### R2.1 · Contexto leído

- `CLAUDE.md` y `AGENTS.md` completos.
- `README.md` y `PRODUCT.md` completos. `DESIGN.md`: estructura (no aplica a R5).
- `docs/arquitectura.md`: §1–§5 y la tabla R-01…R-23. `docs/contrato-api.md`: convenciones, §1 (registro, login y KYC, que usa la sesión de demo del DAST), §8 y §9. `docs/contrato-simuladores.md`: índice y convenciones.
- `2026-11-26-s3-contexto-mesa.md` (incluidos §7 y §8, el incidente de la BD).
- `2026-11-26-s3-decisiones.md` completo (U-17, U-18 y U-22).
- `2026-11-26-s3-devsecops-cierre.md` completo (D-01…D-14, E-1…E-11, §7 y §9).
- `2026-11-26-s3-devsecops-cambios.md`: ronda 1 (índice) y "Ronda 2 (Fase E)" completa.
- Mi informe de la ronda 1.
- Evidencias `ronda2/`: `resumen.txt`, `e1-probar_politica.sh.txt`, `e2-gitleaks-sintetico.txt` y `e3-renombrado-sha256.txt`. Además verifiqué los SHA-256 citados de `resumen.txt`, `semgrep.json` y `semgrep.sarif`: coinciden.
- Código real:
  - `scripts/devsecops_local.sh` (285 líneas), `.gitleaks.toml` (68), `.semgrep/ahorra.yml` (236), `.semgrep/tests/ahorra.java` (299).
  - `.zap/dast_api.py` (283), `.zap/reglas.tsv` (35), `.zap/compose-dast-windows.yml`.
  - `ci.yml` (191), `devsecops.yml` (235), `dependabot.yml` (38), ambos `Dockerfile` y `docker-compose.yml`.
  - Vecinos: `prueba_e2e.py` (uso de proxy), `SeguridadConfig.java:74-98` (CORS real), `ArquitecturaTest.java:61-65` (alcance de R-01 en ArchUnit), `CalculadoraKpis.java:75-77`, `Evaluacion*Test.java` (archivos que escriben), `application-test.yml:6-10`.
- Enunciado del curso (Sesión 3): "Pipeline CI/CD con SAST, análisis de dependencias (SCA), escaneo de secretos y DAST básico".

### R2.2 · Evidencia ejecutada (comando → resultado real)

Entorno: Windows 11, Git Bash, Docker 29.9.2 y las mismas 5 imágenes con digest de la ronda 1. Salidas en `scratchpad/aud-devsecops-r2-out/`. La evidencia de texto, sin valores secretos (Gitleaks: 0 hallazgos sobre ella), está copiada en `docs/auditorías/2026-11-26-s3-evidencias/devsecops/ronda2-auditor-claude/`.

| # | Comando | Resultado real | ¿Coincide con el Carpintero? |
|---|---|---|---|
| B1 | `bash scripts/devsecops_local.sh --sin-maven --sin-dast` en mi copia (11:07–11:15) | **exit 0, "Política de corte: OK"**. 12 pasos OK, `sbom` y `dast` OMITIDOS; hallazgos 0 y fallos operativos 0 (`resumen.txt`) | Sí (R1). Mi copia tiene 91 cambios sin confirmar porque excluye `.impeccable/` |
| B2 | actionlint 1.7.12 `-verbose` (incluye shellcheck) | "Found 0 errors in 2 files" | Sí |
| B3 | `semgrep --test` de las reglas propias | `4/4 ✓ All tests passed`. Hay 77 casos: 48 `ruleid` y 29 `ok` (contados) | Sí |
| B4 | Semgrep completo (script: `p/java`, `p/owasp-top-ten`, `p/github-actions`, `p/dockerfile`, `p/javascript`, `p/python` y las propias) | **324 reglas, 213 archivos, 0 hallazgos, 0 errores** | Coincide con el estado posterior a T-1 (R17). R4 tenía 1 hallazgo, ya corregido |
| B5 | Corte Semgrep (reglas propias ERROR) | exit 0. 3 reglas sobre 177 archivos, 0 hallazgos | Sí (R5) |
| B6 | Gitleaks `git`, historial con `.gitleaks.toml` | exit 0. "5 commits scanned… no leaks found" | Sí |
| B7 | Gitleaks `git`, historial **solo con las reglas por defecto** (`--config` explícita con `[extend] useDefault`) | exit 0, sin hallazgos. El historial no depende de la allowlist | — (ver R2-I4) |
| B8 | Gitleaks `dir` del árbol publicable de mi copia (657 archivos) | exit 0, no leaks found | Sí (R7: 635 archivos) |
| B9 | Gitleaks `dir` del árbol publicable del **repo actual** (`git ls-files --cached --others --exclude-standard`, 705 archivos, copiado al scratchpad) | Con `.gitleaks.toml`: **exit 0**. Solo con las reglas por defecto: 1 hallazgo, `application-test.yml:6` `generic-api-key`. **La única supresión real es ese par ruta+valor** | — |
| B10 | **Repositorio sintético propio**, con un diseño distinto del del Carpintero (`armar_gitleaks.py`): los archivos reales `application.yml`, `application-test.yml` y `ConfiguracionSeguraTest.java` más líneas aleatorias; llave de prueba en la ruta de desarrollo; llaves en `deploy/prod/`, `copia/backend/…` (ancla `^`), `backend/src/main/resources/application-test.yml` (misma ruta pero en `main`) y `application-test.yml.txt` (ancla `$`); y un `ghp_` con forma válida **dentro** de la ruta permitida. Tres configuraciones × dos modos | Solo reglas por defecto: 10/10 en `git` y en `dir`. **Configuración del repo: 9/9 esperados en `git` y en `dir`**; solo se suprime el par real (`application-test.yml:6`). **Sin `targetRules`: `git` 9 y `dir` 5.** En modo `dir` se pierden los dos aleatorios de las rutas permitidas, el cruce de listas **y el `ghp_` de otra regla**: Gitleaks salta el archivo entero | **El defecto que declara el Carpintero queda confirmado de forma independiente**, y con más alcance: también oculta hallazgos de otras reglas. `targetRules` lo evita |
| B11 | Mi arnés de E-1 (copia del arnés del Carpintero con `docker` y `sh ./mvnw` falsos; T11 con **8091** en lugar de 8080) + 7 casos propios | **11/11** casos del Carpintero pasan. Casos propios: A12 actionlint con error de herramienta (3) → 2; A13 Gitleaks con error de ejecución (1) → 2, no HALLAZGO; A14 secreto en el historial (9) → 1; A15 `semgrep --test` roto → 1; A16 escaneo de reporte con error → 2; A17 opción desconocida → 2: **6/6**. A18 reproduce R2-05 | Sí, y lo amplía |
| B12 | Sondas de la ronda 1 (`Sondas.java`, 28 casos) contra las reglas nuevas | **25/25** positivos detectados y 0/3 falsos positivos | Sí (E-4) |
| B13 | **Sondas nuevas** (`sondas2.java.txt`, 58 casos) | Positivos **25/50** (R-01 12/19, SQL 5/11, PII 7/16, CORS 1/4); negativos 8/8 correctos. Ver R2-01 y R2-02 | — |
| B14 | Mutantes propios de `ahorra.java`: `ok`→`ruleid` en `:58`; `ruleid`→`ok` en `:10` | Los dos hacen fallar `--test` (exit 1: `missed lines: [59]` / `incorrect lines: [11]`). El primero demuestra que `Math.round(1.5 * 100)` asignado a `long` **no** se detecta | Coincide con sus mutaciones |
| B15 | Trivy fs (vuln) del núcleo, los simuladores y la app; `trivy config`; corte CRITICAL | 109 / 40 / 99 paquetes, **0 vulnerabilidades**. Config: solo `DS-0026` LOW ×2. **`DS-0002` ya no aparece** (E-11). Corte con exit 0 | Sí (R8–R10) |
| B16 | `reglas.tsv` cargado con `zap_common.load_config` de ZAP 2.17.0 | 29 reglas: 10 FAIL, 15 WARN, 4 IGNORE | Sí (R15) |
| B17 | **ZAP 2.17.0 real + `.zap/dast_api.py` sin cambios + mi propia API falsa** (`api_falsa_aud.py`, que **exige** el Bearer de la sesión y registra qué cabecera recibe) | `bueno`: exit 0. 19/19 GET de ZAP con **Bearer válido** según la propia API (el replacer funciona); cobertura `consolidado` y `tarjetas` sí. `pan`: exit 1 (10062 FAIL). `servidor` (Server: Apache/2.4.1): **exit 1 (10036 FAIL)**, así que el mapeo de `reglas.tsv` vale más allá de 10062. `sinauth`: **exit 3** ("Cobertura insuficiente", 0 respuestas 200 con sesión). `muere` (la API termina tras el login): **traceback, exit 1** (R2-04). En las salidas de `dast_api.py` y la consola hay 0 archivos con JWT y 0 con la clave de ZAP. **El log del contenedor de ZAP sí trae la clave** (R2-03) | 0/1/3 como reporta el Carpintero, más tres casos nuevos |
| B18 | E-3: `git status --porcelain --ignored docs/auditorías/2026-11-26-s3-evidencias`; búsqueda de `*.log`; SHA-256 de los 10 `.log.txt` | 0 líneas `!!` y 0 `*.log`. Los 10 SHA-256 coinciden con `e3-renombrado-sha256.txt` | Sí |
| B19 | Higiene de workflows (inspección automatizada de `ci.yml` y `devsecops.yml`) | Ninguna `${{ }}` dentro de `run:`; solo aparecen en `concurrency.group`, `with.path`, `name:` e `if:`. Todas las `uses:` fijadas por SHA de 40 caracteres. `permissions: contents: read` arriba y ningún job lo amplía. Sin `secrets.*` ni `pull_request_target`. 9/9 checkouts con `persist-credentials: false`. `timeout-minutes` en los 9 jobs | — |
| — | DAST contra el núcleo (compose), `trivy image` de las imágenes construidas, simuladores sin root en ejecución, SBOM + `trivy sbom` | **NO EJECUTADO.** Requieren Maven, `docker compose up --build` o los puertos 8080/8090/5432, que la mesa prohíbe a este auditor. Es `PENDIENTE (Ola 3)` en el paquete | — |
| — | Jobs de Actions (`entrega`, `evaluacion-ia`, `secretos`, `dast`…) | **NO EJECUTADO**: no hay permiso de push. Verificados solo de forma estática con actionlint | — |

**Nivel de confianza:** alto en E-1, E-2, E-3, E-4, E-6, E-8 y en la higiene de los workflows. Medio en E-5: validado contra API falsa, no contra el núcleo. Bajo en E-7, E-9 (imágenes), E-10 y E-11 en ejecución: nunca corrieron.

### R2.3 · Estado de los hallazgos de la ronda 1

| Ronda 1 | Corrección | Estado verificado |
|---|---|---|
| H-01 (MEDIO) reglas Semgrep | E-4 | **Cerrado en lo pedido**: 25/25 sondas y 0/3 FP, 77 casos y mutaciones. Las sondas nuevas abren R2-01 (MEDIO) y R2-02 (BAJO) |
| H-02 (MEDIO) `secretos` rojo en el primer push | E-2 | **Cerrado.** `gitleaks dir` con exit 0 en mi copia y en el repo actual (B8, B9). En el historial, el par `application-test.yml:6` queda exceptuado por ruta y valor (B10). El paso `gitleaks-arbol` está en el script (`devsecops_local.sh:178-191`) y en CI (`devsecops.yml:95-102`) |
| H-03 (MEDIO) DAST sin API autenticada | E-5 | **Cerrado en diseño y validado contra API falsa** (B17). La corrida contra el núcleo es `PENDIENTE (Ola 3)`, como pide el cierre §5. `reglas.tsv:25` ya no presenta 10062 como control de R-02 |
| H-04 (MEDIO) evidencia `*.log` ignorada | E-3 | **Cerrado** (B18; ver R2-I3) |
| H-05 (BAJO) allowlist sin ruta | E-2 | **Cerrado**: `deploy/prod/` y las rutas vecinas se reportan (B10) |
| H-06 (BAJO) CORS | E-6 | **Cerrado en lo pedido** (5/5 sondas). Quedan otros huecos en R2-02 |
| H-07 (BAJO) SCA de imágenes y PostgreSQL embebido | E-9 | **Cerrado**: `trivy image` con corte en el job `dast` (`devsecops.yml:178-190`) y en el script; Dependabot `docker-compose`; riesgo aceptado con vencimiento 2026-12-20. La corrida es de la Ola 3 |
| H-08 (BAJO) alcance SAST | E-8 | **Cerrado** (`devsecops.yml:60-64`; los límites Dart y el JS dentro de HTML están declarados) |
| H-09 (BAJO) el script no es espejo de CI | E-1 | **Cerrado** (B11). Condición (1) de Codex de la ronda 1 **verificada**: los fallos de herramienta, de SBOM, del e2e y un DAST pedido y abortado impiden un verde local, y el corte SBOM tiene paridad con `devsecops.yml:143-144` |
| H-10 (BAJO) `evaluacion-ia` en verde vacío | E-7 | **Cerrado** de forma estática (`ci.yml:136-146`). No ejecutado |
| H-11 (BAJO) sin "CD" | E-10 | **Cerrado** de forma estática (`ci.yml:161-191`). No ejecutado |
| D-14 / S-4 (simuladores como root) | E-11 | **Cerrado** de forma estática (`mocks/simuladores/Dockerfile:13,15`; B15). No hay escrituras a disco en `mocks/simuladores/src/main` (grep) |
| Condición (2) de Codex de la ronda 1 | E-2 | **Verificada**: la excepción es por ruta y valor, y la prueba negativa fuera de ruta se cumple (B10) |

### R2.4 · Tabla de hallazgos (ronda 2)

| ID | Sev. | Ubicación | Resumen |
|---|---|---|---|
| R2-01 | **MEDIO** | `.semgrep/ahorra.yml:4`, `:27-68`; `.semgrep/tests/ahorra.java:58-59` | El corte de R-01 no ve la **aritmética de punto flotante sobre montos enteros** (`(long)(montoCts * 0.015)`, `Math.round(montoCts / 100.0)`, `var totalCts = montoCts * 1.5`) ni las constantes `UPPER_SNAKE` (`static final double COMISION_PB`). La prueba marca uno de estos casos como `ok:`. El hueco no está declarado |
| R2-02 | BAJO | `.semgrep/ahorra.yml:75-77`, `:82-106`, `:129-164`, `:196-236` | Otros huecos que no están declarados. SQL: `append` encadenado, `.concat`, `.replace`, `MessageFormat`, `insert`. PII: nombres fuera de la lista exacta, `this.log`, JUL. CORS: `singletonList`, `applyPermitDefaultValues()`, `originPatterns` |
| R2-03 | BAJO | `devsecops_local.sh:240-241`, `:259`, `:274`, `:123-125`; `devsecops.yml:195-196`, `:203`, `:222`, `:225-232` | ZAP 2.17.0 escribe la clave de su API en el log ("Setting config api.key = …"). El script archiva ese log y CI lo sube como artefacto. Si el arranque falla, también va a la bitácora del job. Contradice "nunca se archiva" (`:259`) y el triage T-1 |
| R2-04 | BAJO | `.zap/dast_api.py:16`, `:217-228`; `devsecops_local.sh:269` | Una excepción no capturada de la API de ZAP termina con **exit 1**, que el script cuenta como HALLAZGO ("FALLÓ") y no como fallo operativo (3). No da un falso verde, pero sí rotula mal el resultado |
| R2-05 | BAJO | `devsecops_local.sh:79-80`, `:123-125` | `target/devsecops/` no se limpia al empezar, así que `--archivar` copia reportes de corridas anteriores (A18: 4 archivos `sbom-*` archivados en una corrida que dice "sbom OMITIDO") |
| R2-06 | BAJO | `devsecops.yml:97-102`, `:103-110` | Si Gitleaks encuentra un secreto en el árbol, `rm -rf "$SALIDA/arbol"` no llega a ejecutarse, y el paso `if: always()` sube **la copia completa del árbol, con el secreto en claro**, como artefacto por 90 días |
| R2-I1 | INFO (preexistente) | `pagos/dominio/CalculadoraKpis.java:75-77`; `ArquitecturaTest.java:61-65` | `tasaPb` calcula puntos básicos con `10_000.0` (punto flotante) en el **dominio**. Ni ArchUnit (solo revisa campos) ni Semgrep lo ven. Para KPI es inocuo; es la prueba de que el patrón de R2-01 existe en este código |
| R2-I2 | INFO | `.zap/reglas.tsv:28` | El comentario de 10098 dice "CORS comodín en /api/v1/backoffice/** y /api/v1/demo/**". Tras R7, `SeguridadConfig.java:80-98` solo admite orígenes exactos y rechaza comodines. El comentario quedó desactualizado |
| R2-I3 | INFO | `e3-renombrado-sha256.txt` | Hoy hay 10 `.log.txt` con el mismo SHA que los `.log`. En la ronda 1 escribí "11". No puedo reconstruir el estado anterior; lo más probable es un error de conteo mío. La diferencia no afecta el cierre de H-04 |
| R2-I4 | INFO | Mi informe de la ronda 1, A8/A9 | Sin `--config`, Gitleaks **carga solo el `.gitleaks.toml`** de la raíz del objetivo, así que mis corridas "sin config" de la ronda 1 no eran sin config. Las repetí con la configuración por defecto explícita (B7, B9): las conclusiones no cambian. Además, la excepción (1) (llaves de desarrollo) hoy no suprime nada real: las reglas por defecto no detectan esas llaves en `application.yml`. Es conservador y está bien |

### R2.5 · Detalle por hallazgo

#### R2-01 · MEDIO · R-01: el corte no ve la aritmética de punto flotante sobre montos enteros
- **Regla/contrato:** `CLAUDE.md` §4.2 ("céntimos `long` … Aritmética entera exacta, redondeo HALF_UP"); CP-ISO-08 ("un monto en punto flotante … debe hacer fallar la construcción"); el propósito declarado en `ahorra.yml:4` ("R-01 … FUERA del dominio"); cierre D-03 (puntos ciegos: corregir o declarar con aceptación del usuario).
- **Evidencia (verificado ejecutando, B13 y B14):**
  - No detectados: A16 `var totalUsdCts = montoCts * 1.5;`, A17 `long comisionCts = (long) (montoCts * 0.015);`, A18 `long redondeoCts = Math.round(montoCts / 100.0);`, A19 `int tasaAprobacionPb = (int) Math.round(3 * 10_000.0 / 7);`, A20 `double usd = montoCts / 100.0;`, A07 `static final double COMISION_PB = 1.5;` y A11 `double monto;`.
  - La regla solo mira el **tipo declarado** de un nombre con sufijo (`:59`, `:68`). El regex del nombre exige *camelCase*, pero el código usa constantes monetarias `UPPER_SNAKE` (`ReglasAml.java:12-14`, `ServicioAcceso.java:36`, `MetaAhorro.java:23`).
  - `ahorra.java:58-59` marca `long redondeadoCts = Math.round(1.5 * 100);` como `ok:` ("el resultado es long"). Así la prueba **fija como correcto** el caso de regresión más probable.
  - ArchUnit solo revisa **campos** del dominio (`ArquitecturaTest.java:61-65`), no variables locales ni expresiones. Entonces nada protege, por ejemplo, un `Math.round(restanteCts / (double) dias)` en la Ruta del día o en la comisión.
  - El patrón ya existe en el código: `CalculadoraKpis.java:77` (R2-I1).
  - El hueco no aparece en los límites declarados (`ahorra.yml:11-12`; `-cambios.md` E-4: "sintáctico e intra-archivo", parámetros entre métodos, `getMessage()`, `nombre` genérico, `@CrossOrigin`). Todas estas sondas son intra-archivo y sintácticas.
- **Reproducción:** `semgrep scan --config .semgrep/ahorra.yml sondas2.java.txt` (renombrar a `.java`) → A07, A11 y A16…A20 sin resultado. Mutante B14-a → `missed lines: [59]`.
- **Recomendación (cualquiera de las dos cierra el MEDIO):**
  - (a) **Fix**, unas pocas líneas: una rama nueva en `ahorra-r01-dinero-en-punto-flotante` con:
    - `$A * $LIT`, `$A / $LIT`, `$LIT * $A`, `(double) $A` y `(float) $A`, donde `$A` es un identificador con sufijo `Cts|Pb|X10000|X100` o `$LIT` es un literal decimal, dentro de la inicialización o la asignación de una variable con sufijo, o dentro de `return` de un método con sufijo;
    - el regex de nombre ampliado a `^[A-Z][A-Z0-9_]*_(CTS|PB|X10000|X100)$`;
    - `ahorra.java:58-59` pasado a `ruleid:`, con su negativo `ok:` (`long x = Math.multiplyExact(aCts, 2)`).
  - (b) **Justificación:** declarar el límite en `-cambios.md`, en el STRIDE y en el informe DevSecOps ("la aritmética de punto flotante sobre montos enteros y las constantes en mayúsculas no se detectan"), quitar el rótulo `ok:` engañoso o reescribir su comentario, y obtener la **aceptación por escrito del usuario** (cierre §6, D-03). R2-I1 puede quedar como preexistente documentado.
- **Prueba sugerida:** A16…A20 y A07 como `ruleid:` en `ahorra.java`; `CalculadoraKpis.tasaPb` como caso real (si se elige (a), triagear ese hallazgo como preexistente, sin `nosemgrep`).

#### R2-02 · BAJO · Otros huecos no declarados de las reglas propias (SQL, PII y CORS)
- **Evidencia (B13):**
  - **SQL (5/11).** No se detectan: B03 `.replace("{c}", col)`, B04 `MessageFormat.format`, B05 `"…".concat(col)` y B07 `sb.insert(0, col)`. Tampoco B06, la forma idiomática `sb.append("…").append(col);` como sentencia: la fuente por efecto lateral (`:102-106`) exige que el receptor sea la variable tipada, y en una cadena no lo es. Sin embargo, el mensaje (`:75-77`) afirma la cobertura de StringBuilder. B12 (helper en el mismo archivo) sí está declarado.
  - **PII (7/16).** No se detectan: C01 `this.log.info`; C02 el logger de otro objeto (`$LOG` es un regex exacto, `:131-132`); C03…C07 `correoElectronico`, `numeroTarjeta` (R-02), `refreshToken`, `password` y `jwtSecreto` (la lista de `:138` es de nombres exactos, y en `src/main` existen `password`, `refToken` y `hashOtp`); C08 `java.util.logging`. C14 `getMessage()` sí está declarado. Hoy el código usa solo `log` (17 de 17), así que C01 y C02 son de riesgo bajo.
  - **CORS (1/4).** No se detectan: D01 `Collections.singletonList("*")`, D03 `applyPermitDefaultValues()` (que permite todos los orígenes) y D05 `@CrossOrigin(originPatterns = "*")`. Es WARNING y no corta.
- **Recomendación:**
  - SQL: sumar a las fuentes `$S.concat(...)`, `$S.replace(...)`, `MessageFormat.format(...)` y `$SB.append(...).append($Y)` / `$SB.insert(...)` por efecto lateral sobre la raíz de la cadena.
  - PII: cambiar la lista de nombres exactos por un regex de **subcadena** para secretos (`(?i).*(token|secreto|clave|password|pin|otp|tarjeta|pan)\b.*`, con exclusiones como `ref|hash|id|ultimos4|cifrad`). Aceptar `$X.log` / `this.log`.
  - CORS: sumar `Collections.singletonList`, `applyPermitDefaultValues` y `originPatterns`.
  - O declarar estos casos en la lista de límites de `ahorra.yml:11-12`.
- **Prueba sugerida:** las filas XX de `sondas-evaluacion.txt` como `ruleid:`; C12 y C13 como `ok:`.

#### R2-03 · BAJO · La clave efímera de la API de ZAP queda en un log archivado y en el artefacto de CI
- **Evidencia (verificado ejecutando, B17):** en los cinco arranques, `docker logs` del ZAP 2.17.0 fijado contiene `INFO org.parosproxy.paros.common.AbstractParam - Setting config api.key = <clave> was null` (`zap-log-linea-clave-redactada.txt`). El script hace `docker logs … > "$SALIDA/zap-demonio.log.txt"` (`:274`) y `terminar` archiva `*.txt` (`:123-125`). CI lo sube en `dast-zap` (`:222`, `:225-232`) y, si ZAP no arranca, imprime `docker logs ahorra-zap | tail -100` en la bitácora del job (`:203`). La línea de la clave está entre las primeras 10 de un arranque, así que entra en ese `tail`.
- **Impacto:** bajo. La clave es aleatoria por corrida, el demonio escucha solo en `127.0.0.1` o en la red del runner, y el contenedor se destruye al terminar. Pero el paquete afirma "nunca se archiva" (`devsecops_local.sh:259`) y "nunca en la bitácora" (`devsecops.yml:191`; triage T-1), y la validación del Carpintero ("0 archivos con la clave") no revisó ese log.
- **Recomendación:** filtrar la clave antes de escribir el log, en los dos lados: `docker logs … 2>&1 | sed "s/$ZAP_API_KEY/<redactado>/g"` en el script; en CI, con la clave leída de `$RUNNER_TEMP/zap-api-key`. Después, corregir el texto de T-1.
- **Prueba sugerida:** un `grep -c "$ZAP_API_KEY"` sobre todo lo archivado que dé 0, como paso del script.

#### R2-04 · BAJO · Una excepción de `dast_api.py` se rotula como hallazgo
- **Evidencia (B17, caso `muere`):** la API se cae después del login, `accessUrl` responde 500 y aparece un `HTTPError` no capturado en `dast_api.py:227`, con exit 1. El docstring (`:16`) promete 3 para un fallo operativo, y el script, con `paso zap-api-autenticada corte 1` (`:269`), lo contaría como HALLAZGO ("FALLÓ"). Lo mismo pasa con `addRule`, `mensajes`, `pscan` y los reportes (`:217-247`), que no tienen manejo de errores. La regla del replacer tampoco se retira en ese camino (`:228`), aunque es irrelevante porque ZAP se destruye. CI falla igual.
- **Recomendación:** envolver `main()` en `try/except (urllib.error.URLError, OSError, ValueError, KeyError)` → `SALIDA_OPERATIVA`, con `removeRule` en un `finally`.
- **Prueba sugerida:** el caso `muere` de `api_falsa_aud.py.txt` con exit 3.

#### R2-05 · BAJO · Se archivan reportes de corridas anteriores
- **Evidencia (B11, A18):** una corrida con SBOM (dobles) y luego `--sin-dast --sin-maven --archivar-en X`, sin limpiar `target/` entre las dos. `X/resumen.txt` dice `sbom OMITIDO (--sin-maven)`, pero en `X/` se archivaron `sbom-nucleo.cdx.json`, `sbom-simuladores.cdx.json` y sus `.log.txt` de la corrida anterior. El script solo hace `mkdir -p "$SALIDA"` (`:79-80`), y el `find` de `:123-125` copia todo lo que encuentra. Lo mismo vale para `zap-*`, `trivy-imagen-*` y `trivy-sbom-*`. Verifiqué que el archivo `ronda2/` del Carpintero **no** está contaminado: todos sus archivos son de la corrida de 10:58 o manuales.
- **Recomendación:** `rm -rf "$SALIDA"` (o moverla con fecha) antes de `mkdir -p` en `:80`, o archivar solo los nombres que la corrida registró en `resumen.txt`.
- **Prueba sugerida:** A18 → 0 archivos `sbom-*` archivados.

#### R2-06 · BAJO · Al fallar `secretos`, el artefacto lleva la copia del árbol con el secreto
- **Evidencia (verificado en el código, no ejecutado):** en `devsecops.yml:97-102`, Actions corre `run:` con `bash -e`. Si `gitleaks dir` encuentra algo (exit 1), el `rm -rf "$SALIDA/arbol"` de `:102` no se ejecuta. El paso siguiente (`:103-110`, `if: always()`) sube `target/devsecops/` completo, **arbol incluido**, durante 90 días. El SARIF está redactado, pero la copia del árbol no. Si después se purga el historial y se rota la llave, el artefacto sigue teniendo el valor. El script local sí excluye `arbol/` (`:123`).
- **Recomendación:** crear el árbol fuera de `$SALIDA` (p. ej. `$RUNNER_TEMP/arbol`), o usar `trap 'rm -rf …' EXIT` o un paso de limpieza con `if: always()` antes de la subida; o poner `path: target/devsecops/*.sarif`.
- **Prueba sugerida:** en la Ola 3, con permiso de push, una rama con un secreto sintético: el artefacto no debe contener `arbol/`.

### R2.6 · Lo que está bien (verificado)

- **E-1:** la política de corte es correcta y no puede dar un falso verde en ninguno de los 17 casos inyectados (B11), incluidos dos que el Carpintero no probó: un error de ejecución de Gitleaks no se confunde con un hallazgo, y actionlint con error de herramienta da 2. `OMITIDO` y `ABORTADO` están separados.
- **E-2:** la excepción es por ruta y valor. `targetRules` está justificado por un defecto real de la herramienta, que confirmé con un diseño propio y que es más amplio de lo descrito (B10). Sobre el árbol real hay exactamente **una** supresión (B9). La justificación del bloque (2) dice, como pidió el cierre, que las llaves de prueba son públicas y que su rechazo depende de R6.
- **E-4:** las reglas pasan de 6/28 a 25/25 en mis sondas de la ronda 1, con 0 falsos positivos en 8 negativos trampa nuevos (B12, B13). Los mutantes funcionan en las dos direcciones (B14). No hay `nosemgrep` ni `.trivyignore`.
- **E-5:** el diseño es sólido:
  - La sesión de demo es sintética (cédula y PIN aleatorios, `@correo.test`, KYC con contenido falso) y no usa credenciales del repo.
  - El replacer lleva el Bearer válido en 19 de 19 peticiones, según la API (B17).
  - La cobertura obligatoria detecta una autenticación rota (`sinauth` → 3).
  - Los umbrales funcionan más allá de 10062 (10036 → FAIL).
  - Los JWT y el PIN se redactan.
  - `reglas.tsv:25` es honesto sobre lo que falta.
- **Workflows:** sin `${{ }}` en `run:`, todo fijado por SHA o digest, permisos mínimos, sin secretos nuevos (B19). La clave de ZAP ya no pasa por `GITHUB_ENV` ni por `::add-mask::` (T-1). Queda solo el log de ZAP (R2-03).
- **E-11:** `DS-0002` desaparece y los simuladores no escriben a disco.
- **E-3:** el renombrado conserva el contenido (SHA iguales) y no queda nada ignorado.
- **Honestidad del paquete:** lo `PENDIENTE (Ola 3)` y lo `NO EJECUTADO` están rotulados. La nota sobre la primera corrida fallida del arnés es transparente. Los hashes citados coinciden.

### R2.7 · Condiciones para aprobar R5

1. **R2-01 (MEDIO):** fix (a) con sus casos en `ahorra.java` y `semgrep --test` en verde, o justificación (b) **aceptada por escrito por el usuario**.
2. R2-02…R2-06 (BAJO): fix o justificación en el `-cambios.md` de la siguiente ronda. R2-03 y R2-06 son baratos y recomendables antes del primer push.
3. **Ola 3** (cierre §7), sin cambios: DAST contra el núcleo con `zap-api.json` con cobertura `true` y `zap-api-urls.txt` archivados; `trivy image` y el arranque sin root de los simuladores; SBOM + `trivy sbom`; el corte `sast` verde "oficial" tras la auditoría del paquete `-sql-`; los controles negativos que faltan; y Actions solo con permiso de push (si no, `NO EJECUTADO`).
4. Estado máximo del paquete: aun con R2-01 resuelto, R5 es de auditoría obligatoria. Por U-22 necesita la auditoría de Codex sobre este mismo estado para salir de `PENDIENTE_DE_AUDITORIA_EXTERNA`. Con un solo auditor, nunca puede quedar `APROBADO`.

---

## Ronda 3 (Fase E, re-auditoría FINAL según U-28) — E-12…E-19

| Campo | Valor |
|---|---|
| Fecha | 2026-11-27 (America/Caracas) |
| Paquete | `-cierre.md` §10 (C-R2-1…C-R2-7, E-12…E-19), `-cambios.md` "Ronda 3 (Fase E)" y `evidencias/devsecops/ronda3/` |
| Base | Copia aislada `scratchpad/snap-devsecops-r3-auditor-claude`, **idéntica byte a byte** al repo en los 16 archivos de R5 y sus vecinos. Los SHA coinciden con los que declara el Carpintero: `devsecops.yml` `5439cfe6`, `dast_api.py` `4d402756`, `devsecops_local.sh` `91edb66d`, `ahorra.yml` `53a0bfbe`, `tests/ahorra.java` `d5d3d795`, `reglas.tsv` `b04f444e`. También `OyentesPuntos.java` `35d9f07a` y `CalculadoraKpis.java` `f7ed48c2` |
| Independencia | No leí ninguna sección "Ronda 3" del informe de Codex. De su ronda 2 solo conozco lo que consolida `-cierre.md` §10 |
| Restricciones | Sin Maven, sin núcleo y sin `backend/data/`. **No usé 8080 ni 8090**: el arnés ocupa 8091, ZAP usa 18191 y la API falsa 18291, ya liberados. No edité código |
| **Veredicto ronda 3** | **APROBADO CON OBSERVACIONES** en lo construido y verificado localmente. E-12…E-19 cierran C-R2-1 (ALTO) y C-R2-2…C-R2-7, verificado ejecutando y con controles negativos propios. Quedan 2 BAJO y 3 INFO, que por U-28 se documentan. **Condiciones:** (a) el corte `sast` sigue **rojo** por `OyentesPuntos.java:36` hasta U-26b, y esa detección es correcta; (b) la Ola 3 sigue pendiente |
| Conteo ronda 3 | CRÍTICO 0 · ALTO 0 · MEDIO 0 · BAJO 2 · INFO 3 |

### R3.1 · Contexto leído

- `2026-11-26-s3-decisiones.md`: U-26, U-26b, U-28, U-29 y U-30.
- `-cierre.md` §10 completo.
- `-cambios.md` "Ronda 3" completa (R3.1–R3.9).
- Listado de `evidencias/devsecops/ronda3/`.
- Diffs reales entre la ronda 2 (mi copia `snap-devsecops-r2-auditor-claude`) y la ronda 3 de `devsecops.yml`, `dast_api.py` y `devsecops_local.sh`.
- `ahorra.yml` completo: ramas A–D de R-01, fuentes SQL nuevas, PII y límites declarados en `:11-20`.
- Código real: `OyentesPuntos.java:30-37`, `ServicioConsolidado.java:125-137`, `CalculadoraKpis.java:74-84` y `Montos.java:34-42`.
- El Paso 0 (CLAUDE.md, AGENTS.md, producto y contratos) es el mismo que en la ronda 2, en la misma sesión.

### R3.2 · Evidencia ejecutada (comando → resultado real)

Las salidas están en `scratchpad/aud-devsecops-r3-out/`. La copia de texto, sin valores secretos (Gitleaks: 0), está en `docs/auditorías/2026-11-26-s3-evidencias/devsecops/ronda3-auditor-claude/`.

| # | Comando | Resultado real |
|---|---|---|
| C1 | `bash scripts/devsecops_local.sh --sin-maven --sin-dast --archivar-en <carpeta nueva>` en mi copia (desde las 12:36) | **exit 1, "Política de corte: FALLÓ (1 corte con hallazgos)"**, con 0 fallos operativos. 11 pasos OK y `semgrep-corte` HALLAZGO. `sbom`/`dast` OMITIDOS. `archivado OK: 20 archivo(s) + resumen.txt`. Al terminar, `target/` solo contiene `devsecops/`: el `trap` borró la copia del árbol. Coincide con S1 del Carpintero |
| C2 | actionlint 1.7.12; `semgrep --test` | exit 0; `4/4 ✓`. Son **109 casos** (71 `ruleid` / 38 `ok`), contados |
| C3 | Semgrep completo (6 rulesets + reglas propias) | 213 archivos, **1 hallazgo**: `OyentesPuntos.java:36` `ahorra-r01-dinero-en-punto-flotante` ERROR. 0 errores |
| C4 | Corte (reglas propias ERROR) | "Ran 3 rules on 177 files: 1 finding", el mismo |
| C5 | Gitleaks historial; `dir` del árbol publicable (837 archivos) | exit 0 / exit 0, con 0 resultados en los SARIF |
| C6 | Trivy fs del núcleo, los simuladores y la app; `config`; corte | 109 / 40 / 99 paquetes, **0 CVE**. Config: solo `DS-0026` LOW ×2. Corte con exit 0 |
| C7 | **E-12, arnés propio** (`e12_aud.py`): extrae con PyYAML el `run:`, el `if:` y el `path:` **reales** del job `secretos`, los ejecuta con `bash -e -o pipefail` y un `docker` falso que registra el árbol montado, y expande el `path:` | Ronda 3, Gitleaks con secreto (1), con error (2) y limpio (0): el paso sale 1/2/0. El árbol **se montó** (2 archivos, en `$RUNNER_TEMP/arbol-gitleaks`), **no queda ninguna copia en disco** y el artefacto lleva **solo `gitleaks-arbol.sarif`**. El `if:` es `success() \|\| failure()`. **Control negativo (ronda 2):** con secreto o con error queda `target/devsecops/arbol/` y el artefacto subiría `arbol/cfg/app.yml` |
| C8 | **E-13/E-14 con ZAP 2.17.0 real** + `dast_api.py` sin cambios + mi API falsa, con un modo nuevo `mixto`: un "e2e" previo por el proxy con otra sesión obtiene 200 en `/consolidado` y `/tarjetas`; la sesión de ZAP recibe 401 ahí y 200 en `/me` | `bueno` → **0** (19/19 con Bearer válido). `pan` → **1** (10062 FAIL). `sinauth` → **3**. `muere` → **3** ("Fallo operativo del DAST (HTTPError)", sin traceback; en la ronda 2 daba 1). **`mixto` → 3** (la cobertura de la sesión de ZAP dice NO; la del e2e dice sí, pero solo como dato informativo). **Control negativo:** `dast_api.py` de la ronda 2 en el caso `mixto` → **0** (el falso verde de C-R2-2 queda reproducido y cerrado). En las salidas hay 0 archivos con JWT y 0 con la clave |
| C9 | **E-18**: la función `redactar_clave` extraída del script real, aplicada a los **5 logs reales** del contenedor de ZAP de C8 | La clave aparece 1 vez antes y **0 después** en los 5 logs (1 línea `<redactado>` en cada uno). En CI, `devsecops.yml:207` y `:229` aplican el mismo `sed`, y `:235-242` falla si algún reporte contiene la clave |
| C10 | **E-15/E-18, mi arnés de E-1** (dobles) con 4 casos nuevos | Los 11 casos del Carpintero + A12…A17: **17/17 PASA**. **A18** (artefactos viejos): **0** archivos `sbom-*` archivados (en la ronda 2 eran 4). **A19** destino que es un archivo → 2. **A20** destino con otra corrida → 2; el destino queda intacto (`resumen.txt` viejo y `viejo.json`) y no se mezcla nada. **A21** clave de ZAP sembrada en 11 reportes → 2; quedan 0 archivos con la clave en la salida y 0 en el archivado. **A22** archivado normal → 0, `archivado OK: 12`, sin copia del árbol |
| C11 | Sondas de las rondas 1 y 2 con las reglas nuevas (mi evaluador) | Ronda 1: 25/25. **Ronda 2: 45/50**, con 8/8 negativos correctos. Los 5 que faltan son **exactamente** los límites declarados en `ahorra.yml:11-20` (A11, B12, C02, C08, C14). Coincide con el Carpintero |
| C12 | **Sondas nuevas de la ronda 3** (`sondas3.java.txt`, 28 casos: ramas B/C, fuentes SQL nuevas, PII, CORS) | Positivos **13/16**, negativos **8/10**, más 2 que caen en límites declarados. Ver R3-01 y R3-02 |
| C13 | Mutante: reglas de la ronda 2 contra las pruebas de la ronda 3 | exit 1, con `missed lines` en R-01, SQL, PII y CORS |
| C14 | `reglas.tsv` con `zap_common.load_config` (ZAP 2.17.0) | 29 reglas: 10 FAIL / 15 WARN / 4 IGNORE. 10062 FAIL; 10098 WARN con el comentario corregido (E-19) |
| C15 | Búsqueda independiente de literales decimales, tipos flotantes y conversiones en `backend/src/main` y `mocks/simuladores/src/main` | Solo hay dos usos de punto flotante sobre valores monetarios: `OyentesPuntos.java:36` (el que detecta el corte) y `ServicioConsolidado.java:134-136`, que la regla no ve por el límite declarado "sin sufijo" (R3-I1). `CalculadoraKpis.tasaPb` ya es entera (`:74-84`); ese cambio de otro Carpintero no lo audité aquí. `Montos.formatear` usa `BigDecimal.valueOf(cts, 2)` y está bien |
| — | DAST contra el núcleo, `trivy image`, el UID de los simuladores, SBOM y Actions | **NO EJECUTADO** (Ola 3: compose, Maven y 8080/8090 vedados; el push solo lo hace el usuario, U-29) |

### R3.3 · Estado de C-R2-1…C-R2-7

| Consolidado | Corrección | Estado verificado |
|---|---|---|
| **C-R2-1 (ALTO)**: árbol con el secreto en el artefacto | E-12 (`devsecops.yml:98-112`) | **Cerrado** (C7, con control negativo). Prueba en Actions: Ola 3, con push del usuario |
| C-R2-2 (MEDIO): cobertura acreditada por el e2e | E-13 (`dast_api.py:213-224`) | **Cerrado** (C8 `mixto` 3 frente a 0 en la ronda 2) |
| C-R2-3 (MEDIO): excepción → exit 1 | E-14 (`dast_api.py:197-210`, `:250-265`) | **Cerrado** (C8 `muere` → 3). Ver R3-I2 |
| C-R2-4 (MEDIO): evidencia de varias corridas | E-15 (`devsecops_local.sh:84`, `:142-162`) | **Cerrado** (C10: A18–A20 y A22) |
| C-R2-5 (MEDIO): R-01 no ve la aritmética flotante | E-16 (`ahorra.yml:69-121`) | **Cerrado** (C2, C11–C13). Encontró `OyentesPuntos.java:36`: **verdadero positivo correcto** (R3.4). Quedan los huecos menores de R3-02 |
| C-R2-6 (BAJO): clave de ZAP en logs | E-18 (`devsecops_local.sh:124-140`, `:327`; `devsecops.yml:207`, `:225-242`) | **Cerrado** (C9 sobre logs reales y C10 A21) |
| C-R2-7 (BAJO): huecos de SQL/PII/CORS y `reglas.tsv:28` | E-19 | **Cerrado** (C11, C14). Las fuentes nuevas traen dos falsos positivos (R3-01) |

### R3.4 · `OyentesPuntos.java:36`: ¿la detección es correcta? ¿hay otra?

- **Es correcta.** La línea es `"Bono de racha x" + (e.multiplicadorX100() / 100.0)`. La dispara la rama (C) (`$A / $L`, `ahorra.yml:93-110`) con `$A = e.multiplicadorX100()` (sufijo `X100`) y `$L = 100.0`.
  - Viola la letra de R-01 para multiplicadores `x100` (CLAUDE.md §4.2).
  - El texto produce `x1.5` / `x1.25`, con punto decimal y no en formato es-VE (§4.9).
  - Queda escrito en el ledger append-only de puntos.
  - No cambia montos ni puntos: BAJO preexistente. El arreglo entero de U-26b, `m / 100 + "," + …`, lo pasé como negativo (E16) y la regla **no** lo marca.
- **No hay otra detección.** La única del corte es esa (C3, C4).
- La búsqueda independiente (C15) solo encuentra otro uso flotante sobre valores monetarios: `ServicioConsolidado.java:134-136`, la varianza en `double` del neto diario en céntimos USD que alimenta la "volatilidad" del perfil IA. Escapa por el límite **declarado** "un `double` sin sufijo no se detecta" (R3-I1).

### R3.5 · Hallazgos de la ronda 3

| ID | Sev. | Ubicación | Resumen y evidencia | Recomendación (por U-28: documentar) |
|---|---|---|---|---|
| R3-01 | BAJO | `.semgrep/ahorra.yml:143-144` (fuentes `$S.concat(...)` y `$S.replace(...)`) | **Falsos positivos en el corte SQL (ERROR, bloqueante).** F01 `jdbc.sql("SELECT … :x".replace(":x", ":y"))` (todo literal) y F02 `jdbc.sql(SQL_BASE.concat(" WHERE id = :id"))` (constante + literal) **se marcan**. `pattern-not: "..."` no pliega `replace`/`concat` de literales. Hoy no afecta código real (C3), pero un SQL legítimo armado así rompería el build | Agregar `pattern-not` para `"...".replace("...", "...")` y `$C.concat("...")` con `$C` constante, o declararlo en `:11-20`. Prueba: F01 y F02 como `ok:` |
| R3-02 | BAJO | `.semgrep/ahorra.yml:69-121` | **Falsos negativos de R-01 no declarados.** E03 `double r = Double.valueOf(montoCts);` y E04 `double usd = montoCts;` (conversión **implícita** de céntimos a `double`, sin cast ni literal). E14 `Math.round(montoCts * FACTOR)` con `static final double FACTOR` sin sufijo se puede leer como parte del límite A11 | Rama extra: `$T $X = $A;` / `Double.valueOf($A)` / `$A.doubleValue()` con `$T` flotante y `$A` con sufijo, o declarar en `:11-20` "conversión implícita y `valueOf` de un valor con sufijo" |
| R3-I1 | INFO (preexistente) | `consolidacion/aplicacion/ServicioConsolidado.java:134-136` | `double media`/`varianza` sobre el neto diario en céntimos USD, y `Math.sqrt` para `volatilidad` (0…10 000) del perfil IA. No mueve dinero; necesita raíz cuadrada. Escapa por el límite declarado A11 | Documentarlo en R8 junto con L-1/U-26 como uso flotante sin impacto monetario, o calcularlo con una raíz entera (Sesión 4) |
| R3-I2 | INFO | `.zap/dast_api.py:210` | `ERRORES_OPERATIVOS` no incluye `AttributeError` ni `RuntimeError` fuera de `sesion_demo`. Si ZAP devolviera JSON con una forma inesperada (p. ej. `.get` sobre una lista), volvería el traceback con exit 1. No reproducido; solo lectura de código | Capturar `Exception` en `main()` como último recurso → 3 |
| R3-I3 | INFO | `-cambios.md` R3.5 | El corte `sast` queda **rojo** por R3.4 hasta que se aplique U-26b (Java, Carpintero-C, con doble auditoría porque toca el ledger de puntos). Así debe ser: sin `nosemgrep` ni exclusiones | Repetir C3/C4 después de U-26b: 0 hallazgos esperados |

### R3.6 · Lo que está bien (verificado)

- **E-12:** cierra el ALTO de forma robusta. El árbol vive fuera de lo que se sube, el `trap` lo borra con cualquier salida y el `path:` solo admite SARIF. Además, el paso corre aunque falle el historial.
- **E-13:** el criterio es el correcto (la sesión de ZAP, por ruta) y lo demostré con ZAP real.
- **E-14:** en el script, el exit 1 queda reservado a alertas FAIL.
- **E-15:** la evidencia es de una sola corrida, con verificación `cmp`, y rechaza un destino ya usado.
- **E-18:** la clave se redacta en los tres lugares y hay una verificación final que falla cerrado: borra el archivo y da 2.
- **E-16/E-19:** 109 casos con mutantes. Los límites declarados coinciden exactamente con lo que no se detecta en mis sondas de la ronda 2. La regla nueva encontró dos casos reales (`CalculadoraKpis`, `OyentesPuntos`) que ni ArchUnit ni la regla anterior veían.
- **Higiene:** sin cambios de permisos, sin `${{ }}` en `run:` y con versiones fijas (actionlint 0).
- **Honestidad del paquete:** declara la corrida S0 fallida por timeout de Trivy, su uso de 8080 durante unos 2 s y la corrección de su triage T-1.

### R3.7 · Cierre (U-28)

- Por U-28, tras esta ronda los BAJO y los INFO se documentan en R8: R3-01, R3-02, R3-I1, R3-I2, la clave efímera de ZAP y los límites de `ahorra.yml:11-20`. No reabren el paquete porque **no hay ningún CRÍTICO**.
- **Para la entrega:**
  - el corte `sast` debe estar en verde después de U-26b (R3-I3);
  - la Ola 3 (DAST contra el núcleo, imágenes, SBOM y Actions con push del usuario, U-29) define el APROBADO final de R5; si no se ejecuta, queda `NO EJECUTADO`;
  - el estado doble depende del veredicto de Codex de esta ronda.
