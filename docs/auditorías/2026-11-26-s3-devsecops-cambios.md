# 2026-11-26-s3-devsecops · Entrega del Carpintero-DevSecOps — R5 (pipeline CI/CD + DevSecOps) y borradores de R8

**Estado: `EN_DOBLE_AUDITORIA`**

> Auditor externo (Codex): no leas 2026-11-26-s3-devsecops-auditoria-claude.md antes de emitir tu veredicto.

| Campo | Valor |
|---|---|
| Plan | `docs/auditorías/2026-11-26-s3-plan.md` (R5, R8) + decisiones `2026-11-26-s3-decisiones.md` (U-02, U-04) |
| Autor | Carpintero-DevSecOps (no se auto-aprueba) |
| Fecha | 2026-11-26 (America/Caracas) |
| Commit base | `6a2a7c9` (`main`), con cambios sin confirmar del usuario y del paquete IA en paralelo |
| Commit / push | **Ninguno** (sin permiso del usuario) |
| Doble auditoría | **Obligatoria** para R5 (controles de seguridad, allowlists) y para el STRIDE/OWASP |
| Referencias `archivo:línea` | Al **commit base `6a2a7c9`** (`git show 6a2a7c9:<ruta>`), salvo los archivos nuevos de esta entrega. El árbol de trabajo tiene cambios en paralelo de R3/R4/R6/R7 (p. ej. `SeguridadConfig.java`, `application.yml`, `CumplimientoEIaIntegracionTest.java`) que desplazan líneas; esos cambios **no** son parte de este paquete |

---

## 1 · Contexto leído (Paso 0)

- **Repositorio:** `CLAUDE.md` y `AGENTS.md` completos; `README.md`, `PRODUCT.md` completos; `DESIGN.md` (frontmatter y
  estructura; sin impacto en R5/R8); `docs/arquitectura.md`, `docs/contrato-api.md`, `docs/contrato-simuladores.md`
  completos; `docs/auditorías/2026-11-26-s3-plan.md` y `2026-11-26-s3-decisiones.md` **completos**.
- **Referencias en texto (scratchpad de la mesa):** enunciado `Instrucciones_Proyecto_Fintech_IA_Alumnos_1.txt` (completo:
  entregables y rúbrica S3, norma "pasen todo código generado por IA por SAST/SCA"); C4 Contexto, C4 Contenedores y
  Flujos de datos (completos; zonas 0, 2, 3, 4); plan de certificación (CP-SEG-01…11, CP-ISO-01…12, controles 8.8,
  8.24, 8.28 y registro de riesgos); especificación OpenAPI §7.1, §7.2 (tabla 22 API Top 10), §7.4 (tabla 24);
  documento de concepto §8 (reducción de alcance PCI) y tabla de mercado (60.000 usuarios, supuesto propio).
- **Fuente primaria externa:** `https://top10.owasp.org/2025/` y su introducción (lista A01–A10:2025 y tabla de
  cambios 2021→2025), consultadas el 2026-11-26 (U-04 / D-14).
- **Código abierto (fuente de verdad):** `compartido/seguridad/*` (los 6 archivos), `compartido/cifrado/ServicioCifrado.java`,
  `compartido/auditoria/*`, `compartido/web/ManejadorErrores.java`, `compartido/integracion/HubIntegracionesConfig.java`,
  `BovedaSecretosLocal.java`, `AdaptadoresExternosIdentidad.java` (KYC, SMS, almacén, BCrypt), `ServicioAcceso.java`
  (login, PIN, OTP), `PersistenciaIdentidadJdbc.java` (qué se cifra), `pagos/*` (controlador, `ServicioPagos`,
  `ProcesadorPago`, `ControlesPago`, `EstadoPago`, `PagoTdc`, `SuicheHttp`, `EmisorTarjetasHttp`, `ServicioConciliacion`,
  `WorkerPagos`, `PersistenciaPagosJdbc` en sus líneas de bloqueo/idempotencia), `DemoController`, `BackofficeController`,
  `ServicioBackoffice` (login), `OyentesBackoffice` (operadores demo), `RedactorLlmHttp`, `LlmService` (guardia),
  migraciones **V1, V2, V4 completas**, V3/V5/V6/V7/V8/V9/V10 en las líneas citadas, `application.yml`,
  `application-test.yml`, `backend/pom.xml`, `mocks/simuladores/pom.xml` (coordenadas), `docker-compose.yml`, ambos
  Dockerfile, `backend/src/main/resources/static/backoffice/index.html` (escape y almacenamiento del token),
  `AndroidManifest.xml`, `app_config.dart`, `pubspec.yaml`, pruebas `IdentidadYConsolidacionIntegracionTest`,
  `CumplimientoEIaIntegracionTest`, `PagosTdcIntegracionTest`, `ArquitecturaTest`, `Oe4ConciliacionIntegracionTest`
  (líneas citadas), `scripts/prueba_e2e.py` (dependencias y argumentos), `.gitignore` (solo lectura).
- **No disponible (declarado):** la página 3 del C4 (despliegue / zona 1) no está en texto; la zona 1 se rotula como
  supuesto en el STRIDE. El archivo OpenAPI 3 no está en el repo (solo en `Documentos/`, docx), por eso ZAP usa
  baseline y no `zap-api-scan`.

## 2 · Qué se hizo y por qué

**R5 · pipeline y herramientas (todas libres, por contenedor con versión + digest fijos):**

1. **`.github/workflows/ci.yml`** — jobs `nucleo` y `simuladores` (`./mvnw -B verify`, Temurin 21, caché Maven),
   `app` (Flutter **3.47.9**, la versión local registrada con `flutter --version`; `analyze` + `test`) y `evaluacion-ia`
   (arranca el simulador y corre `EvaluacionLlmVivoTest`/`EvaluacionGuardrailSalidaTest` con `-Dahorra.eval.llm-url`;
   `-Dsurefire.failIfNoSpecifiedTests=false` porque esas pruebas las crea el paquete IA en R2c/R3). `chmod +x mvnw`
   porque `mvnw` está versionado con modo `100644` (`git ls-files -s`): sin eso `./mvnw` fallaría en Linux. No cambié
   el modo en Git (fuera de alcance).
2. **`.github/workflows/devsecops.yml`** — `push`, `pull_request`, `schedule` semanal (lunes 06:00 Caracas) y
   `workflow_dispatch`; jobs `sast`, `secretos`, `sca`, `dast` con la política de corte del plan D-09 (detalle en la
   cabecera del archivo). `permissions: contents: read`, `persist-credentials: false`, `timeout-minutes` por job,
   reportes como artefactos (no SARIF a code scanning: el repo puede ser privado).
3. **`.semgrep/ahorra.yml`** — 4 reglas propias: `ahorra-r01-dinero-en-punto-flotante` (ERROR), `ahorra-sql-concatenado`
   (ERROR, CP-ISO-08), `ahorra-pii-en-log` (ERROR, CP-ISO-05) y `ahorra-cors-comodin` (WARNING, E-10). El alcance
   (`src/main`) lo fija la línea de comandos, para que `semgrep --test` funcione. Casos positivos y negativos en
   `.semgrep/tests/ahorra.java` (incluye negativos "trampa": `varianza`, `objects`, `nombreArchivo()`).
4. **`.gitleaks.toml`** — extiende las reglas por defecto; allowlist **cerrada por valor exacto** de las 4 llaves de
   desarrollo de `application.yml:45`, `:50-52`, declaradas comprometidas por definición, con justificación y
   vencimiento (2026-12-20). Se eligió por valor y no por ruta para que cualquier **otro** secreto en esos archivos se
   siga reportando.
5. **`.zap/reglas.tsv`** — 29 reglas con acción y justificación por línea; FAIL en las que el MVP ya debe cumplir
   (p. ej. 10020, 10021, 10023, 10062 *PII Disclosure* ↔ R-02, 90022); WARN con vencimiento en brechas conocidas
   (10038 CSP, 10098 CORS → FAIL cuando cierre R7). Objetivo `/backoffice/` porque `/` no sirve página.
6. **`.github/dependabot.yml`** — maven ×2, pub, github-actions, docker ×2, semanal, `cooldown` de 14 días.
7. **`scripts/devsecops_local.sh`** — los mismos controles por Docker (Git Bash o Linux); flags `--sin-maven`,
   `--sin-dast`, `--archivar`; DAST en un proyecto compose **aparte** (`-p ahorra-devsecops`, nunca toca `backend/data/`
   ni el volumen `pgdata` del usuario; aborta si 8080 está ocupado); `resumen.txt` con el código de salida de cada paso.
   Trivy monta `~/.m2` **solo lectura** (ver §5.4).
- **Versiones fijadas (2026-11-26, todas publicadas hace ≥ 14 días):** acciones por SHA de commit resuelto con
  `git ls-remote` (`checkout v7.0.1 3d3c42e5…`, `setup-java v6.2.0 77dd5b2c…` — se descartó v6.3.0 por tener 12 días —,
  `upload-artifact v7.0.2 cf430e03…`, `setup-python v7.1.0 6d4fd22b…`, `flutter-action v2.23.0 1a449444…`); imágenes
  por etiqueta + digest consultados en Docker Hub/GHCR (`semgrep 1.184.0`, `gitleaks v8.30.1`, `trivy 0.76.2`,
  `zaproxy 2.17.0`, `actionlint 1.7.12`); `cyclonedx-maven-plugin 2.9.3` (última en Maven Central). Ninguna `latest`.

**R8 · borradores** (U-02; los corrigen Líder y Auditor): ver §8.

## 3 · Archivos

| Archivo | Acción |
|---|---|
| `.github/workflows/ci.yml` | nuevo |
| `.github/workflows/devsecops.yml` | nuevo |
| `.github/dependabot.yml` | nuevo |
| `.semgrep/ahorra.yml` | nuevo |
| `.semgrep/tests/ahorra.java` | nuevo (fixture de `semgrep --test`; no se compila) |
| `.gitleaks.toml` | nuevo |
| `.zap/reglas.tsv` | nuevo |
| `scripts/devsecops_local.sh` | nuevo |
| `docs/auditorías/2026-11-26-s3-evidencias/devsecops/*` | nuevo (reportes reales, §5) |
| `docs/auditorías/2026-11-26-s3-stride-owasp.md` | nuevo (borrador R8) |
| `docs/auditorías/2026-11-26-s3-proteccion-datos.md` | nuevo (borrador R8) |
| `docs/auditorías/2026-11-26-s3-arquitectura-datos.md` | nuevo (borrador R8) |
| `docs/auditorías/2026-11-26-s3-devsecops-cambios.md` | este documento |

**No toqué:** código fuente, pruebas, migraciones, `pom.xml`, `application*.yml`, `SeguridadConfig`, `.gitignore`,
`Documentos/`, `CLAUDE.md`, `AGENTS.md`, `backend/data/`, ni archivos del paquete IA. No ejecuté Maven ni levanté el núcleo.
Fuera del repo (scratchpad): binario de actionlint verificado por checksum y dos repos/configs de control para Gitleaks.

## 4 · Evidencia ejecutada (comando → resultado real)

Entorno: Windows 11, Git Bash, Docker Desktop 29.9.2 (arriba desde el aviso de la mesa; al inicio `docker info` no
conectaba con el demonio). Reportes archivados en `docs/auditorías/2026-11-26-s3-evidencias/devsecops/`.

| # | Comando | Resultado real |
|---|---|---|
| E1 | `curl …/actionlint_1.7.12_windows_amd64.zip` + `sha256sum` vs `actionlint_1.7.12_checksums.txt` | `6e7241b5…22f6e9` coincide |
| E2 | `docker run rhysd/actionlint:1.7.12@sha256:b1934e… -no-color` (1.ª pasada) | **2 errores reales**: `devsecops.yml:113` YAML inválido (`:` en un `name` sin comillas) y `ci.yml:126` SC2034 (variable de bucle sin uso). Corregidos |
| E3 | misma orden (2.ª pasada) | `exit=0`, sin hallazgos (incluye shellcheck integrado) |
| E4 | `semgrep --test --config .semgrep/ahorra.yml .semgrep/tests/` | Falla de la herramienta (`IndexError` en el emparejado de rutas de `--test`); se cambió a destino de archivo |
| E5 | `semgrep --test --metrics=off --config .semgrep/ahorra.yml .semgrep/tests/ahorra.java` | `4/4: ✓ All tests passed` |
| E6 | `docker run koalaman/shellcheck:v0.10.0 scripts/devsecops_local.sh` | 1.ª: solo SC2317 (*info*, funciones invocadas por `paso`: falso positivo, deshabilitado con comentario); 2.ª: `exit=0` |
| E7 | `bash scripts/devsecops_local.sh --sin-maven --sin-dast --archivar` (corrida 1) | Ver `resumen.txt`; Trivy fs de `pom.xml` falló: **Maven Central respondió 429** (bloqueo por IP, `Retry-After: 1800`) |
| E8 | ídem (corrida 2, con `~/.m2` montado solo lectura) | Trivy fs ya resolvió los `pom.xml`; `trivy-config` falló por un **error mío**: `trivy config` no acepta `--no-progress`. Corregido en el script y en `devsecops.yml` |
| E8b | ídem (corrida 3, **final**, árbol limpio de `target/devsecops`, 22:39 −04) | `actionlint 0 · semgrep-test 0 · semgrep-scan 0 · semgrep-corte 1 · gitleaks 0 · trivy-fs ×3 0 · trivy-config 0 · trivy-corte 0 · sbom OMITIDO · dast OMITIDO` → "Política de corte: FALLÓ" solo por `semgrep-corte` (§5.2). `resumen.txt` sha256 `e736c058…ca29e` |
| E9 | Gitleaks de control con **solo** reglas por defecto (`[extend] useDefault=true`, sin allowlist) sobre el historial | `5 commits scanned … no leaks found` (`git rev-list --all --count` = 7, 0 merges; ver §5.3) |
| E10 | Gitleaks sobre un repo **sintético** (scratchpad) con la llave JWT de desarrollo + dos secretos aleatorios generados en el momento | Por defecto: 3 hallazgos (`generic-api-key` L1, L2; `github-pat` L3). Con `.gitleaks.toml`: 2 (L2, L3). **La allowlist suprime solo la llave declarada** |
| E11 | `trivy fs --scanners vuln --list-all-pkgs` sobre `backend` y `mocks/simuladores` (con `~/.m2` solo lectura) | 109 y 40 paquetes resueltos, 0 vulnerabilidades (§5.4) |

## 5 · Resultados de los escaneos y triage

### 5.1 SAST · Semgrep 1.184.0 (`p/java`, `p/owasp-top-ten`, `p/github-actions`, `p/dockerfile` + reglas propias)

Corrida final (2026-11-26 22:39 −04, `resumen.txt` archivado): **104 reglas sobre 196 archivos, 4 hallazgos, 0 errores
de análisis** (`semgrep.json` sha256 `306c9ddc…6ad2d`; `semgrep.sarif` `8ec634a9…3978e6`). La corrida local usa
`--no-git-ignore`, así que analiza el árbol de trabajo **tal como estaba**, incluidos cambios sin confirmar del paquete
IA y de R6/R7 (p. ej. `ValidadorSecretos.java`, `VerificadorExplicacion.java`): sin hallazgos en ellos.

| # | Regla | Ubicación | Triage | Decisión |
|---|---|---|---|---|
| S-1 | `ahorra-sql-concatenado` (propia, ERROR) | `backend/src/main/java/ve/impulsatech/ahorramas/cofre/adaptador/salida/persistencia/PersistenciaCofreJdbc.java:213` (`… AND \s""" + filtro + …`) | **Verdadero positivo del patrón, no explotable hoy**: `filtro` solo llega desde dos literales del mismo adaptador (`:204` `"m.id_usuario = :v"`, `:209` `"r.tipo = :v"`); el valor va como parámetro (`:218`). Es un *falso positivo de explotabilidad*, no de la regla | Queda abierto y **bloquea el corte**: la mesa decide entre refactor a dos sentencias literales (preferido) o `// nosemgrep: ahorra-sql-concatenado` con justificación, en un cambio de código con auditoría. No relajé la regla |
| S-2 | `ahorra-sql-concatenado` (propia, ERROR) | `…/puntos/adaptador/salida/persistencia/PersistenciaPuntosJdbc.java:45` | Igual que S-1: `columna` viene de literales internos (`"id_usuario"` `:31`, `"id_institucion"` `:36`, `"id_comercio"` `:41`, en los métodos públicos del mismo adaptador) | Igual que S-1 |
| S-3 | `ahorra-sql-concatenado` (propia, ERROR) | `PersistenciaPuntosJdbc.java:47` | Igual que S-2 | Igual que S-1 |
| S-4 | `missing-user-entrypoint` (`p/dockerfile`, ERROR) | `mocks/simuladores/Dockerfile:13` | **Verdadero positivo**: la imagen de simuladores corre como root (el núcleo sí usa `USER ahorra`, `backend/Dockerfile:11-13`). Coincide con Trivy `DS-0002`. Riesgo bajo (solo simuladores, no productivo) | Corrección propuesta (fuera de mi lista de archivos): `useradd` + `USER` como en el núcleo. No forma parte del corte (solo reglas propias cortan) |

Hallazgos de corridas anteriores, ya resueltos o desaparecidos (se reportan, no se ocultan):
- `dependabot-missing-cooldown` ×6 (`p/github-actions`, MEDIUM) sobre **mi** `.github/dependabot.yml` (1.ª corrida, 22:16):
  **verdadero positivo, corregido** con `cooldown: { default-days: 14 }` en cada ecosistema.
- `ahorra-cors-comodin` (propia, WARNING) en `SeguridadConfig.java:71` (1.ª corrida): **verdadero positivo** (E-10). En la
  corrida final ya no aparece porque **R7, en curso en el árbol de trabajo y aún sin auditar**, cambió esa línea
  (`setAllowedOrigins(origenes)`); el cierre de E-10 lo acreditará la auditoría de R7, no este paquete.

### 5.2 Corte de reglas propias (severidad ERROR)

`semgrep scan --error --severity ERROR --config .semgrep/ahorra.yml backend/src/main mocks/simuladores/src/main` →
**exit 1, 3 hallazgos (S-1, S-2, S-3), 3 reglas sobre 175 archivos.** El corte funciona como se diseñó: el primer push
dejará rojo el job `sast` hasta la decisión de la mesa (§7.1). R-01 fuera del dominio y PII en logs: **0 hallazgos**
(el único `double` en `src/main` es `ServicioConsolidado.java:134-135`, `media`/`varianza` de volatilidad, que no
representan dinero y no tienen sufijo monetario).

### 5.3 Secretos · Gitleaks v8.30.1 (historial completo)

`gitleaks git` con `.gitleaks.toml`, `--redact`, historial completo → **`5 commits scanned … no leaks found`**, SARIF con
**0 resultados** (`gitleaks.sarif` sha256 `584cd83d…8cd68`). `git rev-list --all --count` = 7 y 0 merges: Gitleaks
informa 5 commits con contenido escaneado (diferencia no investigada a fondo; se deja anotada para el auditor).
Controles de la allowlist (E9, E10): con **solo** reglas por defecto el historial real también da 0 (las llaves de
desarrollo no disparan reglas por defecto en la sintaxis `${VAR:valor}`), así que **la allowlist no está ocultando nada
hoy**; en el repo sintético la allowlist suprime exactamente la llave declarada y deja pasar los otros dos secretos.
**Ningún secreto real detectado.** Los archivos nuevos sin confirmar no están en el historial: se cubrirán en el primer push.

### 5.4 SCA · Trivy 0.76.2 en modo filesystem (+ configuración)

Trivy resolvió los `pom.xml` contra la caché local `~/.m2` montada solo lectura (1.ª corrida: 429 de Maven Central).
Validación de que el 0 no es "0 paquetes": con `--list-all-pkgs` resolvió **109 paquetes** del núcleo y **40** de los
simuladores (p. ej. `spring-web 7.0.10`, `spring-security-core 7.1.2`, `tomcat-embed-core 11.0.27`, `postgresql 42.7.14`,
`jackson-databind 3.1.7`, `nimbus-jose-jwt 10.9.1`, `flyway-core 12.4.0`).

| Objetivo | Resultado real | Triage |
|---|---|---|
| `backend/pom.xml` (fs, vuln) | **0 vulnerabilidades** (`trivy-fs-nucleo.json` `24d635b9…a7409`) | Sin acción. Límite: no cubre el binario nativo de PostgreSQL embebido que viaja en `embedded-postgres-binaries-*` (`backend/pom.xml:112-123`) ni las imágenes base |
| `mocks/simuladores/pom.xml` | **0** (`trivy-fs-simuladores.json` `d868dabe…590f3`) | Sin acción |
| `mobile/ahorra_mas_app/pubspec.lock` | **0** (`trivy-fs-app.json` `828e51a9…af08d`) | Sin acción |
| Corte (`--severity CRITICAL --ignore-unfixed`, repo completo) | **exit 0** | Corte SCA en verde |
| `trivy config .` (Dockerfiles) | 3 fallas: `DS-0002` HIGH *Image user should not be 'root'* (`mocks/simuladores/Dockerfile`); `DS-0026` LOW *No HEALTHCHECK* (ambos Dockerfile) (`trivy-config.json` `5f5b6fec…99b1f`) | DS-0002: verdadero positivo (= S-4). DS-0026: verdadero positivo, riesgo aceptado en el MVP (compose usa `pg_isready` y el CI espera `/actuator/health`); vencimiento: Sesión 4. Ninguno corta (reporte) |

Sin CVE HIGH/CRITICAL que triagear en esta corrida. La base de vulnerabilidades es la del día (descargada de
`mirror.gcr.io/aquasec/trivy-db:2` el 2026-11-27 02:19 UTC): una corrida futura puede encontrar CVE nuevos sobre las
mismas versiones (por eso el `schedule` semanal).

## 6 · PENDIENTE (Ola 3, la mesa coordinará)

| Qué | Por qué está pendiente | Cómo se completa |
|---|---|---|
| SBOM CycloneDX (`makeBom`) + `trivy sbom` | Requiere Maven; el otro Carpintero es dueño de Maven en esta ola | `bash scripts/devsecops_local.sh --sin-dast --archivar` (o el job `sca` en Actions) |
| DAST · ZAP baseline | Requiere levantar el núcleo (`docker compose`) | `bash scripts/devsecops_local.sh --archivar` con 8080 libre; **re-ejecutar tras R6 y R7** (plan) y cambiar 10098 a FAIL si R7 cierra CORS |
| Ejecución en GitHub Actions | Push sin permiso del usuario | Push a una rama (p. ej. `s3/devsecops`) con permiso; enlace del run aquí |
| Job `evaluacion-ia` con resultados | Depende de R2c/R3 (paquete IA) | Correrá cuando existan las pruebas |
| Versión final de los documentos R8 | Dependen de R5-DAST, R6, R7 | Ver §7 de cada borrador |

## 7 · Riesgos conocidos

1. **El corte SAST quedará rojo en el primer push** por los 3 `ahorra-sql-concatenado` (§5.2) hasta que la mesa decida
   (refactor a SQL literal o `nosemgrep` con justificación en el código, que no me corresponde editar). No se relajó la
   regla para "pasar".
2. **Trivy fs sobre `pom.xml` depende de la caché `~/.m2` o de Maven Central** (que limita por IP con 429). En CI se usa
   la vía SBOM (Maven resuelve y Trivy analiza el SBOM, sin red hacia Central desde Trivy).
3. Gitleaks escanea **commits**: los archivos nuevos sin confirmar (incluidos los míos) se revisarán en el primer push.
   Semgrep local sí los incluye (`--no-git-ignore`).
4. La allowlist de Gitleaks hoy **no suprime nada** en el historial real (E9: las reglas por defecto no detectan esas
   llaves por la sintaxis `${VAR:valor}`); queda como declaración preventiva para cuando R6 las mueva a los perfiles.
5. Reglas registradas de Semgrep (`p/…`) se descargan del registro en cada corrida: su contenido puede variar entre
   ejecuciones aunque la versión del motor esté fijada.
6. ZAP baseline no está validado aún (Ola 3): IDs de reglas de `.zap/reglas.tsv` verificados contra la documentación de
   ZAP de memoria, no contra una corrida; una regla mal identificada simplemente no se aplica (queda en WARN por defecto).
7. El script deja en Docker el volumen con nombre `ahorra-trivy-cache` (base de CVE, ~140 MB) y las imágenes descargadas;
   se borran con `docker volume rm ahorra-trivy-cache`. No crea nada fuera de `target/devsecops/` y de la carpeta de evidencias.

## 8 · Borradores de R8 producidos

| Documento | Contenido |
|---|---|
| `docs/auditorías/2026-11-26-s3-stride-owasp.md` | DFD de F2 con límites de confianza; 23 amenazas STRIDE con control `archivo:línea`, estado y riesgo residual; anexos F1/F3/F4; OWASP Top 10:**2025** con equivalencia 2021; API Security Top 10:2023; brechas consolidadas |
| `docs/auditorías/2026-11-26-s3-proteccion-datos.md` | Inventario y clasificación de datos; TLS (estado: sin TLS; R6 planificado; diseño de producción); cifrado en reposo; PAN ausente por diseño; inventario de llaves y procedimiento de rotación (no implementado) |
| `docs/auditorías/2026-11-26-s3-arquitectura-datos.md` | Estado OLTP/ledgers/outbox/KPIs; propuesta bronce-plata-oro seudonimizada desde el outbox/CDC; volúmenes solo como supuestos rotulados; **blockchain no se justifica** (con criterios) |

**Hallazgos nuevos que el borrador eleva a la mesa (preexistentes, fuera del alcance de R5, verificados en código y no
ejecutados):** T-02 el bloqueo por 3 PIN fallidos se puede eludir (contador a 0, reactivación del dispositivo, huella
nueva) → fuerza bruta en línea sin bloqueo de cuenta; T-13 cédula, nombres y fecha de nacimiento en claro, en
contradicción con CP-SEG-06; T-04 token de operador de 8 h no revocable; T-08 hash de liquidación no firmado y no
bloqueante; T-10 step-up reutilizable durante 5 min.

## 9 · Cómo reproducir

```bash
# Desde la raíz, Git Bash (Windows) o bash, con Docker Desktop arriba
bash scripts/devsecops_local.sh --sin-maven --sin-dast           # lo ejecutado en esta entrega
bash scripts/devsecops_local.sh --sin-dast --archivar            # + SBOM (requiere JDK 21; usa mvnw)   [Ola 3]
bash scripts/devsecops_local.sh --archivar                       # + DAST (8080 libre)                   [Ola 3]
cat target/devsecops/resumen.txt
# Pruebas de las reglas propias
docker run --rm -v "$(pwd -W):/src" -w /src semgrep/semgrep:1.184.0 \
  semgrep --test --metrics=off --config .semgrep/ahorra.yml .semgrep/tests/ahorra.java
# Sintaxis de los workflows
docker run --rm -v "$(pwd -W):/repo" -w /repo rhysd/actionlint:1.7.12 -no-color
```
(En Git Bash exporta `MSYS_NO_PATHCONV=1` si ejecutas `docker run` a mano; el script lo hace solo.)


---

## Ronda 2 (Fase E) — correcciones E-1…E-11 del cierre `2026-11-26-s3-devsecops-cierre.md`

**Estado: `EN_DOBLE_AUDITORIA`**

> **Codex no disponible (U-16): la ronda 2 solo tendrá Auditor-Claude.** Por ser R5 de auditoría obligatoria
> (controles de seguridad y allowlists), el mejor estado alcanzable del paquete es `PENDIENTE_DE_AUDITORIA_EXTERNA`
> (`CLAUDE.md` §6), aunque Auditor-Claude apruebe. La nota "Auditor externo (Codex): no leas
> 2026-11-26-s3-devsecops-auditoria-claude.md…" de la cabecera sigue vigente si el usuario reactiva a Codex.

| Campo | Valor |
|---|---|
| Autor | Carpintero-B (DevSecOps). Retomé la Fase E que dejó a medias el Carpintero anterior y revisé su trabajo como propio (no lo di por bueno: ver E-4) |
| Fecha | 2026-11-27 (America/Caracas) |
| Commit / push | **Ninguno** (sin permiso del usuario) |
| Maven / núcleo | **No ejecuté Maven ni levanté el núcleo** (el dueño de Maven es el Carpintero-A). Lo que lo necesita queda `PENDIENTE (Ola 3)` |
| No toqué | Código Java/Dart/SQL, `application*.yml`, `.gitignore`, `CLAUDE.md`, `AGENTS.md`, `Documentos/`, `backend/data/`. Ni los 3 SQL de U-10 (los reescribió el Carpintero-A en el árbol; no los cuento como míos) |
| Evidencia | `docs/auditorías/2026-11-26-s3-evidencias/devsecops/ronda2/` (solo `.txt`, `.json`, `.sarif`; nada en `.log`) |

### R2.1 · Contexto leído (Paso 0)

`CLAUDE.md` y `AGENTS.md` completos; `README.md`, `PRODUCT.md`, `DESIGN.md` (completo; sin impacto en R5);
`docs/arquitectura.md`, `docs/contrato-api.md` (completo en lo usado: convenciones, §1 identidad, lista de GET),
`docs/contrato-simuladores.md` (convenciones y §1–§2); `2026-11-26-s3-contexto-mesa.md`, `2026-11-26-s3-decisiones.md`
(U-01…U-20), `2026-11-26-s3-plan.md` (R5 y R8), este `-cambios.md`, `-auditoria-claude.md`, `-auditoria-codex.md` y
`-cierre.md` completos. Archivos reales: `ci.yml`, `devsecops.yml`, `dependabot.yml`, `.semgrep/ahorra.yml`,
`.semgrep/tests/ahorra.java`, `.gitleaks.toml`, `.zap/reglas.tsv`, `scripts/devsecops_local.sh`,
`application-test.yml`, `application.yml` (perfiles y llaves), ambos `Dockerfile`, `docker-compose.yml`,
`scripts/prueba_e2e.py` (cliente urllib, flujos y GET usados), `ValidadorSecretos.java` (solo hashes, sin valores),
`ConfiguracionSeguraTest.java:28`, `PersistenciaPuntosJdbc.java` (estado del SQL tras U-10), `backend/pom.xml`
(PostgreSQL embebido), pruebas `Evaluacion*Test.java` (archivos que escriben) y las sondas de Auditor-Claude
(`scratchpad/aud-devsecops-out/sondas/Sondas.java`).

### R2.2 · Resumen

| ID | Sev. (cierre) | Qué hice | Estado |
|---|---|---|---|
| E-1 | MEDIO | Script con **dos contadores** (hallazgo → salida 1; fallo operativo o de precondición → salida 2), corte SBOM con paridad de CI, e2e como requisito, DAST pedido y abortado = fallo, "OMITIDO" ≠ "ABORTADO". **11/11 casos** de fallos inyectados | Corregido |
| E-2 | MEDIO | `.gitleaks.toml` sin excepción global: dos `[[allowlists]]` con `condition = "AND"` por **ruta y valor**, atados a `generic-api-key`. Paso `gitleaks dir` del árbol del próximo push (script) y del commit (CI). Prueba negativa sintética. **Encontré y esquivé un defecto de Gitleaks v8.30.1** en modo `dir` | Corregido |
| E-3 | MEDIO | Ya hecho por el Carpintero anterior (`ronda2/e3-renombrado-sha256.txt`). Verifiqué: 0 líneas `!!` y el script ya archiva `.log.txt` | Corregido (verificado) |
| E-4 | MEDIO | Reglas ampliadas revisadas: el trabajo heredado pasaba 25/25 sondas, pero **mis sondas de bordes encontraron 7 huecos más** (puertos abstractos, `Map<…, Double>`, `for` mejorado, `StringBuilder` con `append` como sentencia, `@CrossOrigin` de clase o con `{"*"}`). Corregidos con pruebas. Re-escaneo con triage | Corregido |
| E-5 | MEDIO | DAST de la **API autenticada**: e2e a través del proxy de ZAP + sesión de demo sintética (registro + KYC + login) + *replacer* `Authorization` + umbrales de `reglas.tsv` + **cobertura obligatoria** (`.zap/dast_api.py`), en workflow y script. Validado contra una API falsa (incluye control negativo con PAN → FAIL) | Listo; ejecución contra el núcleo **`PENDIENTE (Ola 3)`** |
| E-6 | BAJO | Regla CORS: `Arrays.asList`, listas mixtas, `CorsRegistry`, `@CrossOrigin` de método y de clase, `origins = {"*"}` | Corregido |
| E-7 | BAJO | `evaluacion-ia` sin `failIfNoSpecifiedTests=false` + paso que exige `llm.json` y `guardrail-salida.json` no vacíos | Corregido (no ejecutado: Actions) |
| E-8 | BAJO | SAST también sobre `tablero-kpis`, `scripts` y `.zap` con `p/javascript` y `p/python`; límites declarados | Corregido |
| E-9 | BAJO | `trivy image` (reporte + corte CRITICAL) de las imágenes del job `dast`; Dependabot `docker-compose`; riesgo aceptado del PostgreSQL embebido con vencimiento | Corregido; corrida de las imágenes `PENDIENTE (Ola 3)` |
| E-10 | BAJO | Job `entrega` en `ci.yml` (push a `main`): JAR del núcleo y de los simuladores + SHA-256 como artefactos | Corregido (no ejecutado: Actions) |
| E-11 | BAJO (opcional) | `USER simuladores` sin privilegios en `mocks/simuladores/Dockerfile` | Corregido (estático; la imagen se construye en la Ola 3) |
| D-13 | INFO | Rulesets `p/…` sin fijar | Sin cambio: sigue como riesgo reconocido (§7.5) |

### R2.3 · Detalle por corrección

#### E-1 · El script no puede terminar en verde si algo no corrió (D-01)

**Qué y por qué.** La única evidencia ejecutada del pipeline mientras Actions no corra es el script local; no puede
mentir sobre su propio resultado (`CLAUDE.md` §4.8).
- `paso <nombre> <corte|requisito|reporte> <códigos de hallazgo> <comando>`: en un **corte**, el código de "encontré algo"
  de la herramienta es `HALLAZGO`; cualquier otro código ≠ 0 es `FALLO_OPERATIVO`. Un **requisito** (SBOM, copia del
  árbol, compose, ZAP, e2e) o un **reporte** que termina ≠ 0 es siempre `FALLO_OPERATIVO`.
- Para separar "hallazgo" de "error de la herramienta", Gitleaks y Trivy corren con `--exit-code 9` (su error de
  ejecución es 1); Semgrep (`--error`) y actionlint usan 1 para hallazgos y otros códigos para errores; ZAP usa 1 para FAIL y 3 para errores.
- Salida del script: **0** = todo lo pedido corrió sin hallazgos ("Política de corte: OK"); **1** = todo corrió y hay
  hallazgos ("FALLÓ"); **2** = evaluación **INCOMPLETA** ("NO es un verde"), aunque además haya hallazgos (el resumen
  muestra los dos contadores). Docker no disponible y opción desconocida también salen con 2.
- **SBOM con el mismo corte que CI** (`trivy sbom --severity CRITICAL --ignore-unfixed`); si falla la generación, los
  `trivy sbom` quedan "NO EJECUTADO" (sin doble conteo).
- **e2e = requisito** del DAST (en CI también rompe el job). **DAST pedido y abortado** (puertos 8080, 8090, 5432 u 8091
  ocupados por cualquier proceso, no solo por un núcleo que responda `/actuator/health`; o compose/ZAP que no arrancan)
  = `ABORTADO` y fallo operativo. `--sin-dast` / `--sin-maven` = `OMITIDO`, que no cuenta.
- `--archivar-en <carpeta>` para archivar una ronda aparte; archiva solo `.sarif/.json/.html/.md/.txt` y nunca la copia del árbol.

**Evidencia** (`ronda2/e1-politica-corte-pruebas.txt`; el arnés está en `ronda2/e1-probar_politica.sh.txt`). Copia
mínima del repo en el scratchpad con `docker` y `sh ./mvnw` **falsos** en el `PATH` (no corre ninguna herramienta real):

| Caso | Escenario | Salida | Resultado |
|---|---|---|---|
| T1 | (iii) `--sin-dast --sin-maven`, todo verde | 0, "OK", `sbom`/`dast` OMITIDO | PASA |
| T2 | (i) `trivy sbom` de reporte falla por la herramienta | 2 INCOMPLETA | PASA |
| T3 | (i) CVE CRITICAL en el SBOM (corte con paridad de CI) | 1 FALLÓ | PASA |
| T4 | (i) falla la generación del SBOM (Maven) | 2, `trivy-sbom-*` NO EJECUTADO | PASA |
| T5 | corte SAST con hallazgos, lo demás verde | 1 | PASA |
| T6 | Semgrep del corte termina con error de herramienta (2) | 2 | PASA |
| T7 | un paso de **reporte** (Trivy fs) falla | 2 | PASA |
| T8 | secreto en el árbol del próximo push (`gitleaks dir`) | 1 | PASA |
| T9 | hallazgo + fallo operativo a la vez | 2, contadores 1 y 2 | PASA |
| T10 | Docker no disponible | 2, `docker` ABORTADO | PASA |
| T11 | (ii) DAST pedido con 8080 ocupado por `python -m http.server` | 2, `dast` ABORTADO | PASA |

Nota honesta: la primera corrida del arnés no usó los dobles (la ruta `C:/…` rompía el `PATH` por los dos puntos) y
ejecutó las herramientas **reales** sobre la copia incompleta: actionlint, Semgrep y Trivy fallaron por la herramienta y
el script respondió `INCOMPLETA` (2) en todos los casos, no verde. Corregí el arnés (`cygpath -u`), comprobé con
`command -v` que resuelven los dobles y repetí: 11/11. `shellcheck v0.10.0` y `bash -n`: sin hallazgos.

#### E-2 · Gitleaks por ruta Y valor; el árbol del primer push (D-02)

**Qué y por qué.** Una excepción global por valor dejaba pasar la llave en cualquier ruta (A10) y las llaves de prueba
de R6 (`application-test.yml:6-10`) romperían el job `secretos` en el primer push (A9).
- `.gitleaks.toml`: dos `[[allowlists]]` con `condition = "AND"`, `paths` exactos anclados y `regexes` exactos:
  (1) las 4 llaves de **desarrollo** solo en `backend/src/main/resources/application.yml` y en
  `backend/src/test/java/…/compartido/ConfiguracionSeguraTest.java`; (2) las 4 llaves de **prueba** solo en
  `backend/src/test/resources/application-test.yml`. Justificación y vencimiento (2026-12-20) por bloque.
- **Las llaves de `application-test.yml` están publicadas.** La excepción solo evita bloquear ese archivo de prueba; **no
  las declara seguras**. Que el arranque las rechace fuera de los perfiles de prueba depende del validador de R6
  (paquete `-seg-`, U-20, abierto): hasta que ese cierre se audite es un riesgo conocido, no un control acreditado
  (dicho en el propio archivo).
- **Defecto encontrado en la herramienta:** en Gitleaks v8.30.1, el modo `dir` **descarta el archivo entero** si su ruta
  coincide con `paths` de un `[[allowlists]]` global, sin aplicar `condition = "AND"`. Con esa forma, un secreto
  aleatorio dentro de `application-test.yml` no se reportaba en `dir` (sí en `git`). Lo esquivé atando cada excepción a
  la regla (`targetRules = ["generic-api-key"]`), que se evalúa por hallazgo en los dos modos. Efecto: si otra regla
  detecta esos valores, se reportan (conservador).
- Script: paso `arbol-publicable` (copia lo que subiría `git add -A`: versionado + nuevo no ignorado) y
  `gitleaks-arbol` (`gitleaks dir`, corte). CI: paso nuevo `gitleaks dir` sobre `git ls-files` del commit.

**Evidencia** (`ronda2/e2-gitleaks-sintetico.txt`, repo sintético con 16 detecciones por defecto):

| Config | `git` | `dir` |
|---|---|---|
| Solo reglas por defecto | 16 | 16 |
| `.gitleaks.toml` del repo (byte a byte) | **8** | **8** |
| Misma config **sin** `targetRules` | 8 | **4** (defecto de `dir`) |

Con la config del repo se reportan: el aleatorio en `application.yml`, el aleatorio en `application-test.yml`, la
llave de **desarrollo** dentro de la ruta de **prueba**, la llave de desarrollo y la de prueba en `prod/application-prod.yml`,
la de desarrollo en la ruta vecina `backend/src/main/resources/application-prod.yml` y en `application.yml.bak`
(ancla `$`), más el valor decodificado del Base64 de `application.yml:2` (otro valor). Se suprimen solo los 9 pares
ruta+valor permitidos. Repo real: ver R2.4.

#### E-3 · Evidencias que Git sí versiona (D-05)

Hecho por el Carpintero anterior: los `*.log` de la carpeta renombrados a `*.log.txt` con el mismo SHA-256
(`ronda2/e3-renombrado-sha256.txt`: son **10**; el cierre y la auditoría hablan de 11, pero en la carpeta solo había 10 y
hoy no queda ninguno: lo dejo anotado sin inventar una explicación).
El script nuevo nombra sus bitácoras `*.log.txt` y archiva solo `.sarif/.json/.html/.md/.txt`. Verificación de esta
ronda: ver R2.4 (`git status --ignored`).

#### E-4 · Cobertura real de las reglas propias de Semgrep (D-03, U-17)

**Revisión del trabajo heredado.** Las reglas ampliadas por el Carpintero anterior pasan `semgrep --test` y detectan las
**25/25** sondas positivas de Auditor-Claude con **0/3** falsos positivos (lo confirmé). Pero mis sondas de bordes
(`Bordes.java`, en la evidencia) encontraron **7 huecos** más, todos corregidos:
- R-01: métodos **abstractos** (puertos e interfaces `api`: retorno y parámetro), genéricos como `Map<String, Double>`,
  variable de un `for` mejorado.
- SQL: `StringBuilder` cuyo `append(x)` es una **sentencia** (efecto lateral) y luego `sql(sb.toString())`.
- CORS: `@CrossOrigin` **de clase** sin orígenes y `origins = {"*"}`.

`.semgrep/tests/ahorra.java` tiene ahora **77 casos** (48 `ruleid` / 29 `ok`): R-01 17/12, SQL 10/8, PII 12/4, CORS
9/5 (contados con `grep`), incluidos negativos trampa (`record Mixto(long montoCts, double varianza)`, ternario de
literales, `+` dentro del `RowMapper` o del valor de `.param`, `Math.round` asignado a `long`).

**Evidencia** (`ronda2/e4-semgrep-reglas.txt`): `semgrep --test` 4/4 ✓ (exit 0); sondas del auditor 25/25, 0/3 FP;
bordes antes → después; y **mutaciones en las tres direcciones** (negativo marcado como positivo, positivo vuelto
seguro, falso positivo en un `ok`): las tres hacen fallar `semgrep --test` (`missed lines` / `incorrect lines`, exit 1).

**Re-escaneo del repo y triage** (corrida real del script, R2.4): ver la tabla de R2.5.

**Límites que se declaran (no se afirma CP-ISO-08 completo):** análisis sintáctico e intra-archivo; no sigue SQL
recibido como **parámetro** desde otro método, ni PII que llega dentro de `e.getMessage()` (18 registros con
`getMessage()` en `src/main`; el conocido es `ManejadorErrores.java:68`, preexistente ligado a U-12); la regla PII
puede dar **falsos positivos** con `nombre` genérico (p. ej. `institucion.nombre()`; hoy no hay ninguno en el código);
`@CrossOrigin` de clase no se ve si la misma clase tiene otro `@CrossOrigin(` con argumentos.

#### E-5 · DAST que observa la API autenticada (D-04, U-17)

**Qué y por qué.** El baseline sobre `/backoffice/` no veía la API (el e2e iba directo al núcleo) y el FAIL de 10062
no podía ejercer R-02.
- **Job `dast` (CI) y paso 6 del script:** compose → Trivy de imágenes (E-9) → **ZAP en modo demonio** (clave de API
  efímera: `openssl rand` + `::add-mask::` en CI, `/dev/urandom` en local; nunca se archiva) → **e2e A TRAVÉS de ZAP**
  (`http_proxy`, sin `no_proxy`: urllib manda también `localhost` al proxy) → **`.zap/dast_api.py`** → baseline de
  `/backoffice/` (se mantiene) → bitácoras → `down -v`.
- **`.zap/dast_api.py` (nuevo, solo biblioteca estándar, `python -I`):** (1) **sesión de demo**: registra un usuario
  **sintético** con cédula y PIN aleatorios de la corrida (nunca credenciales reales ni secretos del repo), KYC simulado
  y `POST /auth/login`, todo por ZAP; (2) regla del **replacer** de ZAP `Authorization: Bearer <token>`; (3) ZAP pide
  por su cuenta (`core/action/accessUrl`) los 19 GET de usuario del contrato y los GET de `/api/v1` vistos en el e2e
  (sin backoffice ni el callback OAuth); (4) espera el pasivo, exporta HTML/JSON/MD y aplica `reglas.tsv` (mismas
  semánticas que `zap-baseline.py`: FAIL rompe, WARN no, no listada = WARN), **solo sobre el host del núcleo** (no
  sobre los simuladores); (5) **cobertura obligatoria**: sale con 3 (operativo) si ZAP no vio `GET /api/v1/consolidado`
  y `GET /api/v1/tarjetas` con 200, o si ninguna petición de ZAP con la sesión de demo obtuvo 200 (autenticación rota).
  Redacta JWT, la clave de API y el PIN en todo lo que escribe; archiva la lista de URLs vistas (`zap-api-urls.txt`).
- Hallazgos de diseño al validar (corregidos antes de entregar): la API de ZAP se usa por el dominio reservado
  `http://zap/` a través del proxy (si el puerto publicado difiere del interno, ZAP no reconoce `127.0.0.1:<puerto>`
  como propio); y la **araña tradicional no procesa semillas JSON** que no están en el árbol del sitio, por eso
  `accessUrl`.
- **Docker Desktop (Windows):** ZAP no tiene la red del anfitrión; `.zap/compose-dast-windows.yml` (override, solo para
  el DAST local) pone las URL públicas en `host.docker.internal` para que el OAuth del banco simulado y su callback se
  resuelvan dentro de ZAP. En Linux/CI, `--network host`.
- `.zap/reglas.tsv:25` (10062): ya no se presenta como control de R-02; dice que analiza la API autenticada y que su
  valor como control de R-02 sobre el núcleo real queda **PENDIENTE (Ola 3)**.

**Evidencia en esta ronda** (`ronda2/e5-dast-api-validacion.txt`, `ronda2/e5-reglas-tsv-parser-zap.txt`):
actionlint (con shellcheck) y shellcheck en verde; `reglas.tsv` cargado por `zap_common.load_config` de ZAP 2.17.0: 29
reglas (10 FAIL, 15 WARN, 4 IGNORE). Validación del ayudante con ZAP 2.17.0 real contra una **API falsa** (no el núcleo):

| Caso | Resultado |
|---|---|
| bueno (Bearer exigido, sin PAN) | login 200; 19/19 peticiones de ZAP con la sesión de demo en 200; cobertura `consolidado` y `tarjetas` sí; **exit 0** |
| pan (PAN de prueba `4111…1111` en `/tarjetas`) | **10062 PII Disclosure (High) → FAIL → exit 1**: la regla sí dispara sobre JSON pedido con la sesión de demo (control negativo DAST) |
| objetivo caído | "Sesión de demo fallida: HTTP 502" → **exit 3** |
| sin `ZAP_API_KEY` | **exit 3** |
| redacción | 0 archivos con JWT ni con la clave de API (10 archivos revisados) |

**`PENDIENTE (Ola 3)`:** corrida contra `docker compose` (script `bash scripts/devsecops_local.sh --archivar-en …` con
8080/8090/5432/8091 libres, o el job `dast` en Actions). Criterio: `zap-api.json` con cobertura `true` en los dos GET,
`zap-api-urls.txt` archivado y triage de cada alerta FAIL/WARN. No verificado aún: que el e2e completo pase por el proxy
en Docker Desktop con el override (diseñado, no ejecutado).

#### E-6 · Regla CORS (D-06)

Detecta `setAllowedOrigin*/addAllowedOrigin*/allowedOrigin*` con `"*"` directo, en `List.of`, `Set.of`,
`Arrays.asList` o arreglo (listas mixtas incluidas), `CorsRegistry.allowedOrigins("*")`, `@CrossOrigin` de método o de
clase sin orígenes, con `origins = "*"`, `{"*"}` o `value = "*"`. 9 positivos y 5 negativos en `ahorra.java`; 5/5
sondas CORS del auditor. Sigue en WARNING (no corta), como en el diseño.

#### E-7 · `evaluacion-ia` no puede pasar sin evaluar (D-09)

`ci.yml`: quité `-Dsurefire.failIfNoSpecifiedTests=false` (las dos pruebas existen: `EvaluacionLlmVivoTest.java:84`
escribe `llm.json`, `EvaluacionGuardrailSalidaTest.java:103` escribe `guardrail-salida.json`) y agregué un paso que
falla si alguno de los dos JSON no existe o está vacío. Validado con actionlint; **no ejecutado** (Actions, sin permiso de push).

#### E-8 · Alcance del SAST (D-08)

`devsecops.yml` y el script analizan también `tablero-kpis/`, `scripts/` y `.zap/` con `p/javascript` y `p/python`.
**Límites declarados:** la app Flutter (Dart) no tiene SAST de seguridad (`flutter analyze` no lo es; Semgrep CE no
tiene reglas Dart en los rulesets usados); el JS dentro de `backend/src/main/resources/static/backoffice/index.html` no
lo analizan las reglas JS (están en `<script>` dentro de HTML; tiene 12 `innerHTML`): queda para revisión manual (R8).

#### E-9 · SCA de imágenes y del PostgreSQL embebido (D-07)

- Job `dast` y script: `trivy image` de `ahorra-dast-nucleo`/`-simuladores` (reporte JSON completo) + **corte CRITICAL
  con arreglo**. `PENDIENTE (Ola 3)` (las imágenes se construyen con Maven dentro de Docker al levantar compose).
- Anticipo sin construir nada: `trivy image eclipse-temurin:21-jre` (base de ejecución de las dos imágenes,
  `sha256:d77e090a…`, Ubuntu 26.04): **0 CRITICAL, 0 HIGH**, 151 MEDIUM (88 con arreglo), 12 LOW
  (`ronda2/trivy-imagen-base-temurin21jre.json`). Los MEDIUM no cortan y se revisan en la Ola 3 con la imagen real.
- `dependabot.yml`: ecosistema `docker-compose` en `/` (cubre `postgres:17`).
- **Riesgo aceptado con vencimiento — binario PostgreSQL 17.6.0 embebido** (`io.zonky.test.postgres:embedded-postgres-binaries-*:17.6.0`,
  `backend/pom.xml:24`): Trivy lo ve como coordenada Maven y no mapea los CVE del servidor que trae dentro. Solo corre
  en el perfil `local` (demo en la máquina del equipo, sin datos reales, puerto 15432 según `application.yml`; no
  verifiqué en qué interfaz escucha); el perfil `docker` usa `postgres:17` (cubierto por Dependabot y escaneable con
  `trivy image`). **Vence el 2026-12-20 (Sesión 4)**: subir a la última 17.x de zonky o comprobar los avisos de
  seguridad de PostgreSQL posteriores a 17.6. Fijar las bases por digest: no lo hice (opcional en el cierre; Dependabot
  `docker` ya propone las actualizaciones y fijar digest sin construir la imagen no se puede verificar hoy).

#### E-10 · "CD" (D-10)

Job `entrega` en `ci.yml`: solo en `push` a `main` y con `nucleo`, `simuladores`, `app` y `evaluacion-ia` verdes;
empaqueta (`-DskipTests`, las pruebas ya corrieron) y sube `nucleo-*.jar`, `simuladores-*.jar` y `sha256-entrega.txt`
como artefactos. Sin publicar imágenes, sin desplegar, sin permisos ni secretos nuevos. **APK no incluido**: no puedo
verificar la cadena Android del runner sin una corrida y prefiero no agregar un job que nunca corrió en verde.
**No ejecutado** (Actions).

#### E-11 · Simuladores sin root (D-14)

`mocks/simuladores/Dockerfile`: `RUN useradd --system simuladores` + `USER simuladores` (verifiqué con `grep` que los
simuladores no escriben en disco). Efecto estático: `trivy config` ya no reporta `DS-0002` y Semgrep ya no reporta
`missing-user-entrypoint` (R2.4). La imagen y el arranque como usuario sin privilegios se comprueban en la Ola 3.

### R2.4 · Evidencia ejecutada (comando → resultado real)

Entorno: Windows 11, Git Bash, Docker Desktop 29.9.2; imágenes con versión + digest de la ronda 1 (sin cambios).
Corrida completa del script el 2026-11-27 10:39–10:55 (−04), árbol con 55 cambios sin confirmar (incluye los de otros
paquetes en curso, p. ej. el SQL de U-10 del Carpintero-A). Archivos en `ronda2/` salvo que se indique.
**El árbol siguió cambiando durante y después de la corrida** (otros paquetes: p. ej. `backend/pom.xml` modificado a las
10:54, en plena fase de Trivy): las cifras valen para ese instante y la re-auditoría debe volver a correr el script.

| # | Comando | Resultado real |
|---|---|---|
| R1 | `bash scripts/devsecops_local.sh --sin-maven --sin-dast --archivar-en …/ronda2` | **exit 0, "Política de corte: OK"**: 12 pasos OK, `sbom` y `dast` OMITIDOS a pedido, hallazgos 0 · fallos operativos 0 (`resumen.txt` `a40630c6…ff4ee5ab`; consola en `corrida-final-consola.txt`) |
| R2 | actionlint 1.7.12 (incluye shellcheck de los `run:`) | exit 0 (`actionlint.log.txt` vacío) |
| R3 | `semgrep --test` reglas propias | `4/4 ✓ All tests passed`, exit 0 (77 casos) |
| R4 | Semgrep completo (`p/java`, `p/owasp-top-ten`, `p/github-actions`, `p/dockerfile`, `p/javascript`, `p/python` + propias) | **324 reglas sobre 213 archivos, 1 hallazgo, 0 errores** (`semgrep.json` `bff787d9…004046e6`, `semgrep.sarif` `4e3eb753…65aaa66d`). Triage en R2.5 |
| R5 | Corte (reglas propias ERROR) en `backend/src/main` y `mocks/simuladores/src/main` | **exit 0, 3 reglas sobre 177 archivos, 0 hallazgos** (era exit 1 con S-1…S-3 en la ronda 1) |
| R6 | Gitleaks `git` (historial completo) | exit 0, "5 commits scanned… no leaks found", SARIF con 0 resultados |
| R7 | Gitleaks `dir` del árbol del próximo push (`arbol-publicable`: 635 archivos versionados + nuevos no ignorados) | **exit 0, ~6,98 MB, no leaks found** (en la ronda 1, A9 daba exit 1 por `application-test.yml:6`) |
| R8 | Trivy fs (vuln) núcleo / simuladores / app | 109 / 40 / 99 paquetes, **0 vulnerabilidades** (base de CVE del día) |
| R9 | `trivy config .` | 2 fallas `DS-0026` LOW (sin HEALTHCHECK, ambos Dockerfile). **`DS-0002` HIGH ya no aparece** (E-11) |
| R10 | Corte Trivy CRITICAL con arreglo, repo completo | exit 0 |
| R11 | Prueba sintética de Gitleaks (E-2) | `e2-gitleaks-sintetico.txt`: config del repo 8/8 en `git` y `dir`; sin `targetRules` 8 vs 4 |
| R12 | Política de corte con dobles (E-1) | `e1-politica-corte-pruebas.txt`: 11/11 casos |
| R13 | Reglas Semgrep: sondas, bordes y mutaciones (E-4) | `e4-semgrep-reglas.txt`: 25/25 y 0/3 FP; 3/3 mutaciones detectadas |
| R14 | ZAP 2.17.0 real + API falsa (E-5) | `e5-dast-api-validacion.txt`: exits 0 / 1 (10062 FAIL) / 3 / 3; 0 secretos en reportes |
| R15 | `zap_common.load_config` sobre `reglas.tsv` (imagen ZAP 2.17.0) | 29 reglas: 10 FAIL, 15 WARN, 4 IGNORE (`e5-reglas-tsv-parser-zap.txt`) |
| R16 | `trivy image eclipse-temurin:21-jre` (E-9, anticipo) | 0 CRITICAL, 0 HIGH, 151 MEDIUM, 12 LOW (`trivy-imagen-base-temurin21jre.json`) |
| R17 | Tras corregir el hallazgo de R4: actionlint + Semgrep `p/github-actions`/`p/owasp-top-ten` sobre `.github` | exit 0 y **0 hallazgos** (32 reglas, 3 archivos; `postfix-github.txt`, `semgrep-postfix-github.json`) |
| R18 | `gitleaks dir` sobre la carpeta de evidencias `devsecops/` completa | exit 0, no leaks found (los reportes archivados no llevan secretos) |
| R19 | `git status --porcelain --ignored docs/auditorías/2026-11-26-s3-evidencias` | **0 líneas `!!`**; `ronda2/` sin ningún `*.log` (E-3) |
| R20 | `shellcheck v0.10.0 scripts/devsecops_local.sh`; `bash -n`; `py_compile` de `dast_api.py` | sin hallazgos (el `__pycache__` que creó `py_compile` en `.zap/` lo borré) |

**NO EJECUTADO** (con motivo): SBOM CycloneDX y `trivy sbom` (requiere Maven, cuyo dueño es el Carpintero-A; Ola 3);
DAST contra el núcleo, Trivy de las imágenes construidas y arranque de los simuladores sin root (requieren
`docker compose up --build`, que compila con Maven dentro de Docker y ocupa 8080/8090/5432; Ola 3); jobs de Actions,
incluidos `entrega` y la comprobación de `evaluacion-ia` (sin permiso de push).

### R2.5 · Triage de los hallazgos de esta ronda

| # | Herramienta / regla | Ubicación | Triage | Decisión |
|---|---|---|---|---|
| T-1 | Semgrep `p/github-actions` · `unsafe-add-mask-workflow-command` (WARNING) | `.github/workflows/devsecops.yml:194` (versión de la corrida R4) | **Verdadero positivo en código mío de esta ronda**: el job `dast` dependía de `::add-mask::` para ocultar la clave efímera de la API de ZAP, y eso se puede anular con `::stop-commands::` | **Corregido**: la clave se genera en `$RUNNER_TEMP/zap-api-key` (`umask 077`) y cada paso la lee; ya no pasa por la bitácora ni por `GITHUB_ENV`. R17: 0 hallazgos |
| T-2 | Semgrep corte (reglas propias) | — | 0 hallazgos. Los 3 SQL de U-10 ya están reescritos en el árbol (trabajo del Carpintero-A, aún sin auditar: no lo acredito aquí) | El corte `sast` estaría verde **con el árbol actual**; su verde "oficial" espera la auditoría del paquete `-sql-` |
| T-3 | Semgrep `missing-user-entrypoint` / Trivy `DS-0002` (ronda 1) | `mocks/simuladores/Dockerfile` | Verdadero positivo | **Corregido** (E-11); desaparece en R4 y R9 |
| T-4 | Trivy `DS-0026` LOW ×2 | ambos Dockerfile | Verdadero positivo | Riesgo aceptado (igual que en la ronda 1): compose usa `pg_isready` y CI/script esperan `/actuator/health`. Vence en la Sesión 4 |
| T-5 | Archivo `.pyc` en la lista de analizados | `scripts/__pycache__/prueba_e2e.cpython-313.pyc` (del 2026-11-04) | No es hallazgo: el local usa `--no-git-ignore` y el archivo está ignorado por `.gitignore:19` | Sin acción |
| T-6 | Gitleaks (historial y árbol) | — | 0 hallazgos con la allowlist por ruta y valor | Sin acción |
| T-7 | Trivy SCA (fs) | — | 0 CVE (cualquier severidad) en 248 paquetes | Sin acción; el `schedule` semanal vuelve a mirar |

Ninguna regla se relajó para pasar; no hay `nosemgrep`, `.trivyignore` ni excepciones de Gitleaks fuera de E-2.

### R2.6 · `PENDIENTE (Ola 3)`

| Qué | Cómo se completa | Criterio |
|---|---|---|
| DAST autenticado contra el núcleo (E-5) | `bash scripts/devsecops_local.sh --archivar-en <carpeta>` con 8080, 8090, 5432 y 8091 libres (o el job `dast`) | `zap-api.json` con cobertura `true` en `GET /api/v1/consolidado` y `/tarjetas`; `zap-api-urls.txt` archivado; triage de cada alerta. Recién entonces 10062 cuenta como control de R-02 |
| Trivy de las imágenes construidas + corte (E-9) | La misma corrida (pasos `trivy-imagen-*`) | Reporte JSON archivado y corte CRITICAL en verde, o triage |
| Simuladores sin root en ejecución (E-11) | La misma corrida (`docker compose -p ahorra-devsecops exec simuladores id`) | `uid` distinto de 0 y simuladores sanos |
| SBOM + `trivy sbom` (paridad con CI) | `bash scripts/devsecops_local.sh --sin-dast --archivar-en …` (en el turno de Maven que asigne la mesa) | `sbom-*.cdx.json` y corte en verde |
| Actions (`ci.yml`, `devsecops.yml`, `entrega`, `evaluacion-ia`) | Push a una rama **con permiso del usuario** | Enlace del run; sin permiso queda `NO EJECUTADO` |
| Corte `sast` verde "oficial" | Auditoría del paquete `-sql-` (U-10) | Ya verde con el árbol actual (R5) |
| Controles negativos de los 4 cortes (cierre §7.6) | Secretos: hecho (E-2). SAST: hecho sobre las reglas (mutaciones de E-4); falta un `ruleid:` sembrado en una copia del árbol escaneado. SCA: A15 de la ronda 1 (log4j). DAST: hecho contra la API falsa (E-5); falta contra el núcleo | Archivar como `.txt` |

### R2.7 · Hallazgos nuevos encontrados en código (sin corregir; para la mesa)

- **Ningún hallazgo nuevo de SAST en Java, Python o JS** con las reglas ampliadas ni con el registro (R4, R5).
- **Punto ciego declarado, preexistente, ligado a U-12:** 18 registros en `src/main` interpolan `e.getMessage()`. El
  conocido es `compartido/web/ManejadorErrores.java:68` (detalle de PostgreSQL: puede incluir la cédula en claro). Los
  otros 17 (p. ej. `AdaptadoresExternosIdentidad.java:74`, envío de SMS) **no los verifiqué**: puede que el mensaje de la
  excepción HTTP incluya el cuerpo de la respuesta del simulador. Recomendación para la Sesión 4: no registrar
  `getMessage()` de excepciones de integración o de base de datos sin sanear. Va en R8 como riesgo conocido.
- **Herramienta, no código:** defecto de Gitleaks v8.30.1 en modo `dir` con `[[allowlists]]` globales con `paths` (salta
  el archivo e ignora `condition = "AND"`). Esquivado con `targetRules`; conviene reportarlo aguas arriba.
- **Coordinación con el Carpintero-A (U-20):** si al endurecer `ValidadorSecretos` se copian las llaves de prueba en
  claro a otro archivo (hoy solo están sus SHA-256), Gitleaks las reportará, porque la excepción es por ruta. Es lo
  correcto: cualquier excepción nueva pasa por auditoría. El cambio de U-20 en `application.yml` no afecta la excepción
  mientras las 4 llaves de desarrollo sigan en ese archivo.

### R2.8 · Archivos de esta ronda

| Archivo | Acción |
|---|---|
| `scripts/devsecops_local.sh` | reescrito (E-1, E-2, E-5, E-8, E-9) |
| `.gitleaks.toml` | reescrito (E-2) |
| `.semgrep/ahorra.yml`, `.semgrep/tests/ahorra.java` | ampliados (E-4, E-6; continúa el trabajo del Carpintero anterior) |
| `.zap/dast_api.py` | **nuevo** (E-5) |
| `.zap/compose-dast-windows.yml` | **nuevo** (E-5; override solo para el DAST local en Docker Desktop) |
| `.zap/reglas.tsv` | editado (10062 y cabecera) |
| `.github/workflows/devsecops.yml` | editado (E-2, E-5, E-8, E-9; T-1) |
| `.github/workflows/ci.yml` | editado (E-7, E-10) |
| `.github/dependabot.yml` | editado (E-9) |
| `mocks/simuladores/Dockerfile` | editado (E-11) |
| `docs/auditorías/2026-11-26-s3-evidencias/devsecops/ronda2/*` | 33 archivos de evidencia (`.txt`, `.json`, `.sarif`) |
| `docs/auditorías/2026-11-26-s3-devsecops-cambios.md` | esta sección |

### R2.9 · Riesgos conocidos de la ronda 2

1. El DAST autenticado está validado contra una API falsa, **no contra el núcleo**: el e2e por el proxy y el override de
   Docker Desktop no se han ejecutado (Ola 3). Si fallan, el script lo dice (`INCOMPLETA`), no da verde.
2. `--exit-code 9` en Gitleaks y Trivy es una convención del script local para separar hallazgo de error; en CI
   cualquier salida distinta de 0 rompe el job.
3. La sesión de demo del DAST registra un usuario sintético por corrida en la BD del proyecto compose del DAST (se borra
   con `down -v`); nunca toca `backend/data/`.
4. Las reglas Semgrep siguen siendo sintácticas e intra-archivo (límites de E-4).
5. El job `entrega` y la comprobación de `evaluacion-ia` nunca corrieron en Actions.

### R2.10 · Cómo verificar

```bash
# Desde la raíz, Git Bash o bash, con Docker arriba
bash scripts/devsecops_local.sh --sin-maven --sin-dast                 # lo de esta ronda → exit 0 hoy
bash scripts/devsecops_local.sh --archivar-en <carpeta>                # Ola 3: + SBOM + DAST (puertos libres)
docker run --rm -v "$(pwd -W):/src" -w /src semgrep/semgrep:1.184.0 \
  semgrep --test --metrics=off --config .semgrep/ahorra.yml .semgrep/tests/ahorra.java
# Política de corte con dobles (trabaja en una copia dentro de <carpeta-temporal>; no toca el repo):
bash docs/auditorías/2026-11-26-s3-evidencias/devsecops/ronda2/e1-probar_politica.sh.txt "$(pwd)" <carpeta-temporal>
```

Para re-auditar sin depender de mí: la prueba sintética de Gitleaks se rearma con los archivos y líneas listados en
`e2-gitleaks-sintetico.txt` (con valores aleatorios nuevos), y `api_falsa.py` está completo en `e5-dast-api-validacion.txt`.

---

## R8 actualizado (2026-11-27, Carpintero-B)

Los tres documentos R8 dejaron de ser borradores y quedan listos para revisión (Líder, Auditor-Claude y Codex, U-22). Solo documentos; no toqué código, Maven ni el núcleo.
- `2026-11-26-s3-stride-owasp.md`: referencias re-citadas contra el árbol del 2026-11-27. Controles reales de S3 con `archivo:línea` y su evidencia: R6 TLS y validador, R7 CORS y errores (D-1 descrita correctamente), U-14 cuarentena, guarda y barrido de PAN, guardrail de IA y minimización del payload, U-10 SQL literal y R5 ronda 2. Nueva §5 con los riesgos declarados, cada uno con su severidad real, control compensatorio y plan para la Sesión 4: R-A PIN (ALTO), R-B PII en claro (ALTO), R-C token de operador (ALTO), R-D step-up (MEDIO), R-E hash sin firma (MEDIO), R-F 502 sin rastro (BAJO), R-G montos fraccionarios (BAJO, en corrección por U-21), R-H cuarentena sin remediación (MEDIO, U-19, con plan de doble control), R-I quincenal sin vigencia (INFO) y R-J multiplicador que trunca (BAJO, U-23). Las cifras de Ola 3 quedan `PENDIENTE (Ola 3)`. `SuicheHttp.java` está marcado "verificar al cierre" porque lo está editando el Carpintero-A (U-21).
- `2026-11-26-s3-proteccion-datos.md`: TLS con la evidencia openssl real y HSTS presentado como evidencia de configuración, no de protección efectiva (C-07); PAN con la guarda de ingreso y la prueba con barrido; inventario de llaves sin valores por defecto en el perfil base (corrige la antigua línea 103, ya no dice "por defecto `ahorramas`"); validador fail-fast (9 arranques); nueva §6 de integridad, que incluye el incidente del 2026-11-27 en desarrollo; §7 con las brechas y su plan.
- `2026-11-26-s3-arquitectura-datos.md`: referencias actualizadas, V11/V12, lección del outbox tras el incidente y las métricas de IA archivadas como fuente del monitoreo del modelo.


---

## Ronda 3 (Fase E) — correcciones E-12…E-19 del cierre `2026-11-26-s3-devsecops-cierre.md` §10

**Estado: `EN_DOBLE_AUDITORIA`** (Auditor-Claude ∥ Codex, U-22; Codex limitado al diff de esta ronda).

> Auditor externo (Codex): no leas `2026-11-26-s3-devsecops-auditoria-claude.md` antes de emitir tu veredicto.

| Campo | Valor |
|---|---|
| Autor | Carpintero-B. No me autoapruebo |
| Fecha | 2026-11-27 (America/Caracas) |
| Commit / push | Ninguno |
| Restricciones respetadas | Sin Maven, sin núcleo, sin Java, sin `backend/data/`. **No usé 8080 ni 8090**: el caso T11 del arnés heredado (que ocupaba el 8080 unos segundos) ahora ocupa el **8091**, que el script también revisa. Hubo **una corrida previa con el 8080** (unos 2 s, `python -m http.server`, con el puerto libre) antes de que lo notara; la evidencia archivada es la de 8091 |
| Evidencia | `docs/auditorías/2026-11-26-s3-evidencias/devsecops/ronda3/` (solo `.txt`, `.json`, `.sarif`; ningún `.log`). Los arneses van junto a su salida como `*.sh.txt` / `*.py.txt` |
| Controles negativos | Cada corrección se probó también contra la **versión de la ronda 2** del archivo (copia tomada antes de editar), que debe fallar la misma prueba |

### R3.1 · Contexto leído

`2026-11-26-s3-devsecops-cierre.md` §10 completo (C-R2-1…C-R2-7, L-1, E-12…E-19); «Ronda 2» de
`-devsecops-auditoria-claude.md` (B1–B19, R2-01…R2-06, R2-I1…R2-I4) y de `-devsecops-auditoria-codex.md` (H-09…H-12);
`evidencias/devsecops/ronda2-auditor-claude/` (sondas, evaluador y API falsa del auditor); `2026-11-26-s3-decisiones.md`
(U-22, U-26 según la nota de la mesa); los archivos reales `devsecops.yml`, `dast_api.py`, `devsecops_local.sh`,
`ahorra.yml`, `tests/ahorra.java`, `reglas.tsv`; `CalculadoraKpis.java:75-77` y `OyentesPuntos.java:30-37` (solo lectura).

### R3.2 · Resumen

| ID | Origen (sev.) | Qué hice | Prueba y control negativo | Estado |
|---|---|---|---|---|
| **E-12** | C-R2-1 (**ALTO**) | La copia del árbol se crea en `$RUNNER_TEMP/arbol-gitleaks` (fuera de `target/devsecops/`) con `trap 'rm -rf …' EXIT`; el artefacto sube solo `target/devsecops/*.sarif`; el paso corre también si falló el historial (`success() \|\| failure()`). En local, la copia va a `target/devsecops-arbol` y se borra con `trap` | Arnés que extrae con PyYAML el `run:` y el `path:` **reales** del YAML y los ejecuta con `bash -e -o pipefail` y un `docker` falso: Gitleaks con secreto (1), con error (2) y limpio (0) ⇒ 0 copias del árbol en disco y en el artefacto solo `gitleaks-arbol.sarif`. **Control negativo:** la ronda 2 con secreto deja `target/devsecops/arbol/` y lo subiría (`cfg/app.yml` incluido). 4/4 | Corregido |
| **E-13** | C-R2-2 (MEDIO) | `evaluar_cobertura()`: una ruta exigida está cubierta solo con un GET **200 en esa ruta, pedido por ZAP con la sesión de demo** (`origen = zap-sesion-demo`). Los 200 del e2e se informan aparte (`coberturaSoloInformativaDelE2e`) y no acreditan | Arnés en memoria (ZAP falso): historial mixto de Codex (e2e 200 en las dos rutas, sesión 401 en las dos y 200 en `/me`) ⇒ **3**; sesión con 200 ⇒ **0**. **Control negativo:** la ronda 2 da **0** en el caso mixto | Corregido |
| **E-14** | C-R2-3 (MEDIO) | `main()` envuelve `ejecutar()` en `try/except` (`URLError`/`HTTPError`, `OSError`, `ValueError`/`JSONDecodeError`, `KeyError`, `TypeError`, `http.client.HTTPException`) ⇒ **3** con mensaje redactado; `removeRule` en un `finally` | 503 en `addRule`, timeout en `accessUrl`, caso `muere` (500) y exportación fallida ⇒ **3**; 10062 en FAIL ⇒ **1** (el único). En el script, un 3 del ayudante ⇒ `FALLO_OPERATIVO` (salida 2) y un 1 ⇒ `HALLAZGO`. **Control negativo:** la ronda 2 da traceback y **1** en los cuatro fallos (y no retiraba la regla en dos) | Corregido |
| **E-15** | C-R2-4 (MEDIO) | `rm -rf "$SALIDA"` al empezar; `archivar()` copia solo lo de esta corrida, verifica cada copia con `cmp`, cuenta como operativo cualquier fallo de `mkdir`/`cp`, **rechaza un destino que ya tiene otra corrida** (`resumen.txt`) y solo anuncia "copiados" si todo salió bien | A18 de Auditor-Claude ⇒ 0 archivos `sbom-*` archivados (exit 0); destino no escribible ⇒ exit 2 sin anunciar "copiados"; destino con otra corrida ⇒ exit 2 sin mezclar; salida y árbol limpios. **Control negativo:** la ronda 2 archiva 4 `sbom-*` viejos y anuncia "Reportes copiados" con exit 0 aunque la copia falló | Corregido |
| **E-16** | C-R2-5 (MEDIO) | Regla R-01 con dos ramas nuevas: (B) valor con sufijo **calculado** con literal decimal o conversión a `double/float` (inicialización, asignación o `return` de un método con sufijo); (C) aritmética flotante sobre un operando con sufijo en cualquier expresión. Nombres `UPPER_SNAKE` (`_CTS`, `_PB`…). `ahorra.java:58-59` pasa a `ruleid:` y se agrega el negativo `Math.multiplyExact` | `semgrep --test` 4/4. Sondas del auditor: R-01 de **12/19** a **18/19**. **Controles negativos:** reglas de la ronda 2 con las pruebas nuevas ⇒ falla (9 líneas R-01 no vistas); sin las ramas (B) y (C) ⇒ falla (8); A18 marcado `ok:` ⇒ falla (`incorrect lines`) | Corregido. Encontró dos casos reales: uno ya corregido por otro Carpintero (U-26) y otro abierto que deja el corte **rojo** (R3.5) |
| **E-18** | C-R2-6 (BAJO) | Script: `docker logs … 2>&1 \| redactar_clave`; `verificar_sin_clave()` al terminar (si un archivo tiene la clave: operativo, se borra y no se archiva). CI: el log de ZAP y el `tail` de diagnóstico pasan por `sed` con la clave de `$RUNNER_TEMP`, y un paso nuevo falla si algún reporte contiene la clave | Funciones reales del script (bloque `funciones-probables`): log con la línea `Setting config api.key = …` ⇒ 0 apariciones; archivo sembrado ⇒ operativo y borrado. **Control negativo:** la línea de la ronda 2 deja la clave (1 aparición) | Corregido |
| **E-19** | C-R2-7 (BAJO) | SQL: fuentes `concat`, `replace`, `MessageFormat.format`, `append(…).append(x)` e `insert`. CORS: `Collections.singletonList("*")`, `applyPermitDefaultValues()`, `originPatterns = "*"`. PII: `this.log` y los nombres `password`, `contrasena`, `refreshToken`, `jwtSecreto`, `numeroTarjeta`, `correoElectronico`. Límites restantes **declarados** en `ahorra.yml:11-20`. `reglas.tsv:28` (10098) corregido | Sondas del auditor: SQL **5/11 → 10/11**, PII **7/16 → 13/16**, CORS **1/4 → 4/4**; negativos **8/8**. Control negativo: las reglas de la ronda 2 no ven ninguno de los casos nuevos de SQL, PII ni CORS. `reglas.tsv` sigue cargando en ZAP 2.17.0 (29: 10/15/4) | Corregido |

Total de las sondas del auditor (`sondas2.java.txt`, con **su** evaluador): positivos **25/50 → 45/50**, negativos
**8/8 → 8/8** (`ronda3/e16-e19-semgrep.txt`). Los 5 que siguen sin verse son los límites declarados: A11 (`double monto;` sin
sufijo), B12 (SQL armado en un helper, entre métodos), C02 (logger de otro objeto), C08 (`java.util.logging`) y C14
(`getMessage()`).

### R3.3 · Detalle por corrección

#### E-12 · Ninguna copia del árbol en el artefacto (C-R2-1, ALTO)
- `.github/workflows/devsecops.yml`, job `secretos`: `ARBOL="$RUNNER_TEMP/arbol-gitleaks"`, `trap 'rm -rf "$ARBOL"' EXIT`,
  montaje `-v "$ARBOL:/arbol:ro"`; subida `path: target/devsecops/*.sarif`. Con `bash -e`, si Gitleaks sale ≠ 0, el
  `trap` borra igual la copia y la subida ya no puede tomarla (está fuera de `target/` y además no coincide con el patrón).
- `scripts/devsecops_local.sh`: `ARBOL="target/devsecops-arbol"` con `trap` y borrado al empezar; nunca queda dentro de la
  carpeta de reportes.
- Evidencia: `ronda3/e12-artefacto-gitleaks.txt` (arnés `ronda3/e12-probar.sh.txt`). actionlint 1.7.12: 0 errores.
- **Ola 3 (con permiso de push):** una rama con un secreto sintético y comprobar que el artefacto no contiene `arbol/`.

#### E-13 · Cobertura por ruta y solo con la sesión de ZAP (C-R2-2)
- `.zap/dast_api.py`: `evaluar_cobertura(vistos, exigidos)` devuelve la cobertura por ruta con `origen == "zap-sesion-demo"`,
  la del e2e como dato informativo, el número de rutas exigidas con 200 de la sesión y si se cumple. `zap-api.json` ahora
  dice el criterio (`criterioCobertura`).
- Evidencia: `ronda3/e13-e14-dast-api.txt` (arnés `e13-e14-probar.sh.txt` y `e13-e14-caso_dast.py.txt`).

#### E-14 · El exit 1 es solo para alertas FAIL (C-R2-3)
- `.zap/dast_api.py`: `ERRORES_OPERATIVOS` y `try/except` en `main()` ⇒ 3 con el mensaje pasado por el redactor; la regla del
  replacer se retira en un `finally` si se llegó a poner. El docstring ya no promete algo distinto.
- Evidencia: la misma `e13-e14-dast-api.txt` (siete escenarios, ronda 3 frente a ronda 2) y `e15-e18-script.txt`
  (caso `E14-script-r3`: el `paso` del script con un 3 ⇒ `FALLO_OPERATIVO`).
- Queda pendiente de la Ola 3 (no se puede sin el núcleo): el caso `muere` con ZAP real contra la API falsa del auditor.

#### E-15 · Evidencia de una sola corrida (C-R2-4)
- `scripts/devsecops_local.sh`: limpieza al empezar, `archivar()` y `terminar()` reescritos (copia `cmp`, conteo de errores,
  destino con otra corrida rechazado, `resumen.txt` al final con el resultado del archivado). La opción `--archivar-en`
  documenta que el destino no debe tener otra corrida.
- Evidencia: `ronda3/e15-e18-script.txt` (arnés `e15-e18-probar.sh.txt`). Regresión de la política de corte: los 11
  casos de E-1 siguen pasando (`ronda3/e1-regresion-politica-corte.txt`).

#### E-16 · R-01 ve la aritmética de punto flotante sobre montos (C-R2-5)
- `.semgrep/ahorra.yml`, regla `ahorra-r01-dinero-en-punto-flotante`, ramas (A)–(D) comentadas en el archivo. Mensaje
  reescrito (ya no nombra una variable que la rama (C) no tiene).
- `.semgrep/tests/ahorra.java`: `redondeadoCts` pasa a `ruleid:` (era el `ok:` engañoso), más A07, A16–A20, el patrón de
  `CalculadoraKpis.tasaPb` (positivo) y su versión entera de E-17 (negativo), conversión explícita, y negativos de suma y
  división enteras y de estadística sin sufijo. En total **109 casos (71 `ruleid` / 38 `ok`)**.
- Evidencia: `ronda3/e16-e19-semgrep.txt`.
- **Interacción con L-1 / U-26:** la regla marca `CalculadoraKpis.java:77` como se esperaba (R3.5).

#### E-18 · La clave de ZAP no llega a ningún archivo (C-R2-6)
- Script (`redactar_clave`, `verificar_sin_clave`) y CI (dos `sed` y el paso "Ningún reporte contiene la clave…").
- **Corrección del triage T-1 de la ronda 2:** allí dije que la clave "ya no pasa por la bitácora ni por `GITHUB_ENV`". Era
  cierto para la generación de la clave, pero **incompleto**: ZAP la escribe en su propio log ("Setting config api.key = …"),
  que el script archivaba y CI subía o imprimía en el diagnóstico (R2-03 de Auditor-Claude). Desde esta ronda se redacta en
  los tres lugares y se verifica al final.
- Evidencia: `ronda3/e15-e18-script.txt`.

#### E-19 · Resto de huecos de Semgrep y `reglas.tsv` (C-R2-7)
- Ver la tabla. `reglas.tsv:28` ahora dice que, desde R7, CORS solo admite orígenes exactos y rechaza comodines y `null`;
  sigue en WARN hasta que la Ola 3 lo confirme en el núcleo real. Evidencia del parser: `ronda3/e19-reglas-tsv-parser-zap.txt`.

### R3.4 · Evidencia ejecutada (comando → resultado real)

Windows 11, Git Bash, Docker 29.9.2, mismas imágenes con digest. Versiones finales: `devsecops.yml` `5439cfe6…`,
`dast_api.py` `4d402756…`, `devsecops_local.sh` `91edb66d…`, `ahorra.yml` `53a0bfbe…`, `tests/ahorra.java` `d5d3d795…`,
`reglas.tsv` `b04f444e…`. Los arneses se volvieron a correr contra estas versiones finales.

| # | Comando | Resultado real |
|---|---|---|
| S1 | `bash scripts/devsecops_local.sh --sin-maven --sin-dast --archivar-en …/ronda3/corrida-local-2` (12:09–12:29) | **exit 1, "Política de corte: FALLÓ (1 corte con hallazgos)"**, 0 fallos operativos. 12 pasos OK; `semgrep-corte` HALLAZGO (R3.5); `sbom`/`dast` OMITIDOS a pedido; `archivado OK: 20 archivo(s) + resumen.txt` (`resumen.txt` `76e5d43d…`; consola `corrida-local-2-consola.txt`) |
| S0 | La misma orden, versión anterior del script (11:46–12:08), en `ronda3/corrida-local` | **exit 2, "INCOMPLETA"**: `trivy-config` y `trivy-corte` murieron por *timeout* de Trivy (5 min por defecto; el análisis del repo completo tardó 4:36 en la ronda 2 y hoy la máquina tenía otros tres `java.exe` en marcha). Se conserva como evidencia real de que un fallo de herramienta **no** da verde. Corrección: `TRIVY_TIMEOUT=15m` en el script local |
| S2 | actionlint 1.7.12 (dentro de S1) | exit 0 |
| S3 | `semgrep --test` (dentro de S1) | `4/4 ✓ All tests passed`; 109 casos |
| S4 | Semgrep completo (324 reglas del registro + propias) | **214 archivos, 1 hallazgo (`OyentesPuntos.java:36`), 0 errores** (`corrida-local-2/semgrep.json` `19489c79…`) |
| S5 | Corte de reglas propias | exit 1: 3 reglas sobre 177 archivos, **1 hallazgo** |
| S6 | Gitleaks historial | exit 0; 5 commits; 0 resultados en el SARIF |
| S7 | Gitleaks `dir` del árbol del próximo push (831 archivos, ~14,98 MB) | exit 0; 0 resultados |
| S8 | Trivy fs núcleo / simuladores / app; `trivy config`; corte CRITICAL | 109 / 40 / 99 paquetes, **0 vulnerabilidades**; config: solo `DS-0026` LOW ×2; corte exit 0 |
| S9 | Arnés E-12 (`e12-artefacto-gitleaks.txt`) | 4/4 |
| S10 | Arnés E-13/E-14 (`e13-e14-dast-api.txt`) | 7/7 escenarios × 2 versiones |
| S11 | Arnés E-15/E-18 (`e15-e18-script.txt`) | 10/10 |
| S12 | Regresión E-1 (`e1-regresion-politica-corte.txt`, T11 con 8091) | 11/11 |
| S13 | Semgrep: mutantes, controles negativos y sondas del auditor (`e16-e19-semgrep.txt`) | ver R3.2 |
| S14 | `reglas.tsv` con `zap_common.load_config` de ZAP 2.17.0 (`e19-reglas-tsv-parser-zap.txt`) | 29 reglas: 10 FAIL, 15 WARN, 4 IGNORE; 10098 WARN; 10062 FAIL |
| S15 | `gitleaks dir` sobre `ronda3/` completo | exit 0, no leaks found (las claves de ZAP falsas de los arneses son de baja entropía a propósito) |
| S16 | `git status --porcelain --ignored docs/auditorías/2026-11-26-s3-evidencias`; búsqueda de `*.log` en `ronda3/` | 0 líneas `!!`; 0 `*.log` (54 archivos) |

**NO EJECUTADO:** SBOM y `trivy sbom` (Maven); DAST contra el núcleo, `trivy image` de las imágenes construidas, UID de
los simuladores y el caso `muere` con ZAP real (compose y puertos 8080/8090/5432, vedados); Actions (sin permiso de push).

### R3.5 · Triage del corte SAST (no se relajó ninguna regla; sin `nosemgrep` ni exclusiones por ruta)

| # | Regla | Ubicación | Triage | Estado |
|---|---|---|---|---|
| T3-1 | `ahorra-r01-dinero-en-punto-flotante` (rama B: `return` de un método con sufijo `Pb` con el literal `10_000.0`) | `backend/src/main/java/ve/impulsatech/ahorramas/pagos/dominio/CalculadoraKpis.java:77` (versión de las 11:46) | Verdadero positivo **esperado** (L-1 / R2-I1): `tasaPb` calculaba puntos básicos con punto flotante en el dominio. Sin impacto numérico (cierre §10.2) | **En corrección (U-26, Carpintero-C).** Lo detectaron mi corte independiente y la corrida S0. El archivo cambió a las 12:17 (otro Carpintero; ahora `tasaPb` está en `:81` sin literal decimal) y la corrida S1 ya no lo marca. No audité ese cambio |
| T3-2 | `ahorra-r01-dinero-en-punto-flotante` (rama C: `multiplicadorX100() / 100.0`) | `backend/src/main/java/ve/impulsatech/ahorramas/puntos/adaptador/entrada/eventos/OyentesPuntos.java:36` | **Verdadero positivo nuevo, preexistente**: el texto del asiento de puntos `"Bono de racha x" + (e.multiplicadorX100() / 100.0)` convierte un multiplicador ×100 a `double`. **No es dinero ni cambia puntos**: solo la descripción. Pero (a) viola la letra de R-01 para multiplicadores ×100; (b) el texto sale con punto decimal y en formato Java ("x1.25", no es-VE "x1,25"), y (c) queda escrito en el **ledger append-only** de puntos | **Abierto: necesita un cambio en Java** (fuera de mi alcance). Propuesta: formatear con enteros (`m / 100` y `m % 100`, con coma). Hasta que se corrija, el corte `sast` queda **rojo**, como corresponde. Lo decide la mesa |

**Con el árbol de las 12:29 el corte está rojo solo por T3-2.** El cierre §10.3 exige que no quede rojo en la entrega:
depende de la corrección Java de T3-2 (y de que se audite la de U-26).

### R3.6 · `PENDIENTE (Ola 3)` (sin cambios respecto de la ronda 2, más)

- E-12 en Actions: una rama con un secreto sintético y comprobar que el artefacto `secretos-gitleaks` solo trae SARIF (con permiso de push).
- E-13/E-14 contra el núcleo: `zap-api.json` con `cobertura` en `true` **por la sesión de ZAP** en las dos rutas, y el caso `muere` con ZAP real.
- E-18 en ejecución real: `zap-demonio.log.txt` con `<redactado>` y el paso de verificación en verde.

### R3.7 · Hallazgos nuevos para la mesa (sin corregir)

1. **`OyentesPuntos.java:36`** (T3-2): multiplicador ×100 convertido a `double` para un texto que queda en el ledger de
   puntos, con formato no es-VE. BAJO a mi juicio (sin efecto en montos ni puntos); bloquea el corte `sast`. Requiere Java.
2. **Proceso:** la regla E-16 encontró dos casos reales en `src/main` que ni ArchUnit ni la regla anterior veían
   (`CalculadoraKpis`, `OyentesPuntos`), lo que confirma el valor del MEDIO C-R2-5.

### R3.8 · Archivos de esta ronda

| Archivo | Cambio |
|---|---|
| `.github/workflows/devsecops.yml` | E-12 (árbol en `$RUNNER_TEMP` + `trap`; subida solo `*.sarif`); E-18 (logs de ZAP redactados; paso de verificación de la clave) |
| `.zap/dast_api.py` | E-13 (`evaluar_cobertura`), E-14 (`ejecutar` + `try/except` + `finally`), docstring |
| `scripts/devsecops_local.sh` | E-15 (salida limpia, `archivar` verificado, destino sin otra corrida), E-18 (`redactar_clave`, `verificar_sin_clave`), árbol fuera de la salida, `TRIVY_TIMEOUT=15m`, bloque `funciones-probables` |
| `.semgrep/ahorra.yml` | E-16 (ramas B y C de R-01, `UPPER_SNAKE`), E-19 (fuentes SQL, CORS, PII), límites declarados |
| `.semgrep/tests/ahorra.java` | 109 casos (antes 77); `:58-59` corregido a `ruleid:` |
| `.zap/reglas.tsv` | Comentario de 10098 (E-19) |
| `docs/auditorías/2026-11-26-s3-evidencias/devsecops/ronda3/*` | 54 archivos de evidencia (dos corridas del script y los arneses con su salida) |
| `docs/auditorías/2026-11-26-s3-devsecops-cambios.md` | esta sección |

### R3.9 · Cómo verificar

```bash
bash scripts/devsecops_local.sh --sin-maven --sin-dast --archivar-en <carpeta-nueva>     # hoy: exit 1 por T3-2
# Arneses (trabajan en una carpeta temporal; no tocan el repo). <r2> = copia de la versión de la ronda 2 del archivo
bash ronda3/e12-probar.sh.txt <tmp> .github/workflows/devsecops.yml <r2>/devsecops.yml
bash ronda3/e13-e14-probar.sh.txt <tmp-con-caso_dast.py> .zap/dast_api.py <r2>/dast_api.py .zap/reglas.tsv
bash ronda3/e15-e18-probar.sh.txt "$(pwd)" <tmp> <r2>/devsecops_local.sh
docker run --rm -v "$(pwd -W):/src" -w /src semgrep/semgrep:1.184.0 semgrep --test --config .semgrep/ahorra.yml .semgrep/tests/ahorra.java
```
Las versiones de la ronda 2 que usé como control negativo son las que estaban en el árbol antes de esta ronda (sha
`a0725da4…` del YAML, `947d702d…` del ayudante, `1e1e9748…` del script, citadas en la cabecera de cada salida).

---

## Ola 3 (local) · Carpintero-F · 2026-11-27 14:18–15:20

**Qué cubre:** las condiciones de `-devsecops-cierre.md` §11.3.

**Cómo lo corrí:**
- Entorno: Windows 11, Git Bash y Docker 29.9.2, con las mismas imágenes (fijadas por digest) que usa el script.
- Corrí el script **completo** (SBOM + DAST): `bash scripts/devsecops_local.sh --archivar-en docs/auditorías/2026-11-26-s3-evidencias/devsecops/ola3/<corrida>`.
- El DAST levanta el núcleo con `docker compose -p ahorra-devsecops`. Ese compose trae su propio PostgreSQL en un **volumen nuevo del proyecto**, que se borra al terminar (`down -v`).
- No usa `backend/data/`. Quedó intacto: los 1 238 archivos tienen el mismo mtime y tamaño antes y después.

No me auto-apruebo. No hice commit ni push (U-29).

### O3.1 · Corridas del script

| Corrida | Script (sha256) | Resultado real | Evidencia |
|---|---|---|---|
| **1** (14:18–14:43) | Versión previa, `91edb66d…`, sin cambios de esta ola | **exit 2, "INCOMPLETA (2 paso(s) no pudieron evaluar; 1 con hallazgos)"**. Detalle:<br>- `sbom-nucleo` y `sbom-simuladores` dieron FALLO_OPERATIVO: en Git Bash, `sh ./mvnw` lanza `ClassNotFoundException: org.codehaus.plexus.classworlds.launcher.Launcher`. Por eso sus pasos `trivy sbom` quedaron NO EJECUTADO.<br>- `gitleaks-arbol` dio HALLAZGO, exit 9 (ver O3.2).<br>- El resto salió OK, DAST incluido.<br>- Archivado OK: 42 archivos + `resumen.txt` (`810ac981…`). | `ola3/corrida-1/`, `ola3/corrida-1-consola.txt`, `ola3/corrida-1-uid-contenedores.txt` |
| **2** (14:44–15:06) | Con M-01 y M-02, `1f5a538e…` | **exit 0, "Política de corte: OK"**. Detalle:<br>- 0 hallazgos bloqueantes y 0 fallos operativos.<br>- Los 27 pasos dieron OK. `clave-zap-en-archivos` también dio OK (0 archivos).<br>- Archivado OK: 50 archivos + `resumen.txt` (`cf4e8b11…`). | `ola3/corrida-2/`, `ola3/corrida-2-consola.txt` |

La corrida 1 se archivó primero en `ola3/` y después la moví a `ola3/corrida-1/`. Verifiqué que los 43 archivos siguen íntegros con `sha256sum -c`.

### O3.2 · Cambios de esta ola (decisiones de la mesa M-01 y M-02)

**M-01 · `mobile/ahorra_mas_app/test/fake/fake_api_test.dart:81,84` y `:95,98` (solo prueba)**

- **Qué pasó:** `gitleaks-arbol` revisa el árbol del próximo push. Marcó con la regla `generic-api-key` dos UUID fijos de prueba en `idempotencyKey: '0b8c6f0e-…'`, que entraron con U-31.
- **Triage:** son **2 falsos positivos**. Los disparan el nombre `Key` y la entropía del UUID. El historial de Git salió limpio: 0 hallazgos en 5 commits.
- **Por qué importa:** sin el cambio, el job `secretos` de Actions quedaría rojo.
- **Corrección:** el UUID pasa a una constante (`const clave = '…'`) y la llamada usa `idempotencyKey: clave`. **No se tocó `.gitleaks.toml`.**
- **sha256 del archivo:** `b7b0ad99…` antes, `0ea7ccca…` después.
- **Verificación:**
  - `flutter test test/fake/fake_api_test.dart`: 9/9. `flutter analyze`: limpio.
  - `gitleaks dir` sobre el árbol del próximo push (990 archivos): **exit 0, no leaks found**.
  - En la corrida 2, `gitleaks-arbol` da OK con 0 resultados en 1 039 archivos.
  - Ningún otro patrón de prueba dispara la regla.
- **Evidencia:** `ola3/m01-gitleaks/`. Los archivos `antes-*` muestran exit 9 con 2 resultados; los `despues-*`, exit 0 con 0 resultados.

**M-02 · `scripts/devsecops_local.sh:257-260` (función `sbom`)**

- **Qué cambié:** en MINGW, MSYS o CYGWIN el script llama ahora a `cmd /c '.\mvnw.cmd' -B -q …:makeBom …`.
- **Qué no cambia:** en los demás sistemas sigue `sh ./mvnw …`. La rama `*)` es idéntica a la línea anterior, y el CI (`devsecops.yml`) no usa este script.
- **Desvío declarado frente al texto de M-02 (`cmd //c mvnw.cmd`).** Lo verifiqué por dos motivos:
  1. El script exporta `MSYS_NO_PATHCONV=1`. Con eso, `cmd //c` llega tal cual a cmd y abre un **cmd interactivo**, así que el script se colgaría. Lo comprobé: `cmd //c echo` imprimió el banner de cmd.
  2. La sesión tiene `NoDefaultCurrentDirectoryInExePath=1`. Con eso, `cmd /c mvnw.cmd` responde "no se reconoce como un comando…", y hace falta la ruta relativa `.\mvnw.cmd`.
- **Verificación:** `shellcheck` 0.10.0 dio exit 0 y `bash -n` salió OK. En la corrida 2 el SBOM lo generó **el propio script**, sin comandos manuales.

### O3.3 · Cifras reales

Todas salen de la corrida 2, salvo que la fila diga otra cosa.

| Control | Resultado |
|---|---|
| **SBOM CycloneDX** (`cyclonedx-maven-plugin` 2.9.3, spec 1.6) | Núcleo: **109 componentes** (`sbom-nucleo.cdx.json` `80a692d6…`). Simuladores: **39 componentes** (`da5a0e0d…`) |
| **`trivy sbom`** y su corte (CRITICAL, `--ignore-unfixed`, exit 9) | Núcleo (110 paquetes) y simuladores (40 paquetes): **0 vulnerabilidades** de cualquier severidad. Los dos cortes, exit 0 |
| **`trivy image`** de las imágenes que construye compose, y su corte | Imágenes: `ahorra-devsecops-nucleo` (247 paquetes) y `ahorra-devsecops-simuladores` (186 paquetes). Base **ubuntu 26.04** (`eclipse-temurin:21-jre`).<br>- Cada imagen tiene **151 MEDIUM y 12 LOW**, todas del sistema operativo base: 88 MEDIUM tienen versión corregida; 63 MEDIUM y los 12 LOW, no.<br>- **0 HIGH y 0 CRITICAL.** Los dos cortes, exit 0.<br>- Triage: es deuda de la imagen base, no del código. Plan para S4: imagen base mínima o distroless, y reconstruir cuando Ubuntu publique las correcciones |
| **UID no root en ejecución** (E-11) | **Simuladores:**<br>- `Config.User=simuladores`.<br>- `docker exec id` da `uid=999(simuladores)`.<br>- `/proc/1/status` da `Uid: 999 999 999 999`.<br>- `docker top` muestra el `java` con UID 999.<br>**Núcleo:** `uid=999(ahorra)`.<br>Medido dos veces:<br>- en la corrida 1, con compose arriba;<br>- con la imagen de la corrida 2 (`sha256:5dd7651e…`), en un contenedor propio en el puerto 18095 que respondió 200 y después se eliminó (`corrida-2-uid-simuladores-en-ejecucion.txt`) |
| **ZAP sobre la API autenticada** (`.zap/dast_api.py`, sesión de demo) | **62 mensajes en total.** 42 vienen del e2e a través del proxy y **20 son peticiones de la sesión de ZAP**:<br>- **19 GET con 200**: `/me`, `/consolidado`, `/tarjetas`, `/instituciones`, `/consentimientos`, `/tasas/hoy`, `/metas`, `/ruta-del-dia`, `/racha`, `/espejo-impacto`, `/puntos`, `/puntos/movimientos`, `/recompensas`, `/canjes`, `/limites`, `/pagos-tdc`, `/pagos-tdc/cuentas-origen`, `/notificaciones` y `/recomendaciones`.<br>- **1 GET con 404**: `/metas/1/aportes`. La meta 1 es del usuario del e2e, no de la sesión de ZAP, así que el núcleo no expuso un recurso ajeno.<br>**Cobertura por ruta y por sesión de ZAP (E-13):** `/api/v1/consolidado` true y `/api/v1/tarjetas` true.<br>**Alertas:** **0 FAIL**, 1 WARN (10038 CSP, en el callback OAuth) y 1 IGNORE (10112).<br>**10062 PII Disclosure no se disparó** sobre `/tarjetas` ni sobre `/consolidado`, pedidos con 200 por la sesión. Con eso se **cumple** la condición que `reglas.tsv` dejaba "PENDIENTE (Ola 3)" (`zap-api.json` `e4e9c539…`, `zap-api-urls.txt`) |
| **ZAP baseline de `/backoffice/`** | **FAIL-NEW 0.**<br>- WARN-NEW 3: 10038 CSP, 10063 Permissions-Policy y 90004 COEP/COOP/CORP (×3).<br>- IGNORE 2: 10049 y 10109.<br>- PASS 63.<br>**10098 Cross-Domain Misconfiguration dio PASS.** Según el comentario de `reglas.tsv`, esa era la condición para subirla de WARN a FAIL. No la cambié: queda como propuesta para la mesa.<br>Triage de los 3 WARN: son brechas conocidas de cabeceras del SPA y del gateway, ya declaradas en `reglas.tsv` y en R8 (la CSP es opcional desde R7) |
| **E2E a través del proxy de ZAP** | 35/35 `[OK ]`, "TODO OK" (`prueba-e2e-por-zap.log.txt`) |
| **SAST** | `semgrep --test`: 4/4. Escaneo completo: **324 reglas sobre 214 archivos, 0 hallazgos y 0 errores**.<br>**Corte `sast`** (3 reglas propias sobre 178 archivos): **0 hallazgos, exit 0**. Queda **en verde** tras U-26 y U-26b, sin `nosemgrep` ni exclusiones. Ya estaba en verde en la corrida 1 |
| **Secretos** | Historial: 5 commits, 0 hallazgos. Árbol del próximo push: 0 tras M-01; en la corrida 1 había 2 falsos positivos |
| **SCA de archivos**, `trivy config` y corte | Núcleo (109 paquetes), simuladores (40) y app (99): **0 vulnerabilidades**. `trivy config`: solo `DS-0026` LOW (falta HEALTHCHECK) en los 2 Dockerfiles. Corte, exit 0 |
| actionlint | exit 0 |

### O3.4 · Controles negativos de los cuatro cortes (condición 6)

Evidencia en `ola3/controles-negativos/`. Cada control corrió sobre una **copia** o una **carpeta sintética** en el scratchpad, nunca sobre el repo, con la misma imagen, el mismo modo y la misma configuración que el corte real.

| Corte | Control | Resultado real |
|---|---|---|
| SCA | `trivy sbom --severity CRITICAL --ignore-unfixed --exit-code 9` sobre un CycloneDX sintético con `log4j-core` 2.14.1 (`sbom-sintetico-log4j.cdx.json`) | **exit 9**: CVE-2021-44228 y CVE-2021-45046, las dos CRITICAL ("Total: 2 (CRITICAL: 2)") |
| SAST | El comando del corte, sobre una copia de `backend/src/main` y `mocks/simuladores/src/main` con un archivo inyectado: `record ControlNegativoSast(double montoCts, long idPago)` en `pagos/dominio` | **exit 1**: 1 hallazgo bloqueante (`ahorra-r01-dinero-en-punto-flotante`) en 179 archivos |
| Secretos | `gitleaks dir . --config .gitleaks.toml --redact --exit-code 9` sobre una carpeta con un token con forma de GitHub PAT, **generado al vuelo**: es aleatorio, no una credencial. Después borré el archivo | **exit 9**: `RuleID: github-pat`, "leaks found: 1". El token **no aparece** en la salida archivada (0 coincidencias) |
| DAST | `zap-baseline.py` contra el **núcleo real**: el JAR del árbol final, en la corrida H-17 `e2e1`. Usé una **copia** de `reglas.tsv` en la que 10038 pasa de WARN a FAIL, y como control el `reglas.tsv` original | Copia forzada: **exit 1**, `FAIL-NEW: Content Security Policy (CSP) Header Not Set [10038] x 1`. Original: exit 0, FAIL-NEW 0 |

### O3.5 · Lo NO EJECUTADO y lo que queda para la mesa

**NO EJECUTADO:**
- **GitHub Actions** (`ci`, `devsecops`, `evaluacion-ia` y `entrega`, más E-12 con un secreto sintético). El push lo hace el usuario (U-29).
- **El job `evaluacion-ia` en CI**, por el mismo motivo. Su equivalente local, el arnés de IA, dio resultados idénticos byte a byte en H-17 (`2026-11-26-s3-h17-verificacion.md`).

**Propuestas sin aplicar:**
1. Subir 10098 a FAIL en `.zap/reglas.tsv`: la Ola 3 confirmó que esa alerta no aparece.
2. Llevar a R8 el triage de `trivy image`: 151 MEDIUM y 12 LOW de ubuntu 26.04, 0 HIGH y 0 CRITICAL.

**Riesgo declarado:** la rama Windows de M-02 no tiene una prueba automatizada en el script local. Su única evidencia es la corrida 2 real.
