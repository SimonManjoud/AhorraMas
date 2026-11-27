# 2026-11-26-s3-h17 · Auditoría interna (Auditor-Claude): E-1/U-34 (`idem` ronda 2), Ola 3 local (DevSecOps) y H-17

| Campo | Valor |
|---|---|
| Paquetes | **(A)** `-idem-cambios.md` "Ronda 2 (E-1 / U-34)" + `-idem-cierre.md` §3 · **(B)** `-devsecops-cambios.md` "Ola 3 (local)" + `-devsecops-cierre.md` §11.3 + `evidencias/devsecops/ola3/` · **(C)** `-h17-verificacion.md` + `evidencias/h17/` + `evidencias/ia/verificacion-integrada.txt` |
| Auditor | Auditor-Claude (subagente), independiente del Carpintero-F. No edité código. El único archivo que escribí en el repo es este |
| Fecha | 2026-11-27, 15:20–15:46 (America/Caracas) |
| Independencia | No leí ningún `-auditoria-codex.md` de `idem`, H-17 ni Ola 3 (no existían al empezar y no los busqué) |
| **Veredicto (A)** | **APROBADO** en lo técnico (E-1 cumple los 5 criterios). Tope del paquete `idem`: **`PENDIENTE_DE_AUDITORIA_EXTERNA`** (U-32; toca pagos, conciliación y contratos con una sola auditoría) |
| **Veredicto (B)** | **APROBADO CON OBSERVACIONES** (0 · 0 · 0 · 1 BAJO · 3 INFO). Condiciones 1, 2, 3, 5 y 6 de §11.3 **cumplidas**; la 4 (Actions) sigue **NO EJECUTADA** (U-29) |
| **Veredicto (C)** | **APROBADO CON OBSERVACIONES** (0 · 0 · 0 · 0 · 3 INFO). H-17 reproducido de forma independiente: mismas cifras |

## 1 · Contexto leído

- `CLAUDE.md` (§4, §6, §8), `AGENTS.md` (§2, §3, §5), `README.md`.
- `-s3-contexto-mesa.md` §11 (y §6, §8, §9, §10 para el incidente de `backend/data` y el estado), `-s3-decisiones.md` U-28…U-35, M-01, M-02.
- (A) `-idem-cambios.md` completo (incluida la Ronda 2), `-idem-cierre.md` completo, `evidencias/idem/idem-e1-*`.
- (B) `-devsecops-cambios.md` "Ola 3 (local)" O3.1–O3.5, `-devsecops-cierre.md` §11 completo, los 50 + `resumen.txt` de `ola3/corrida-2/`, `corrida-1/resumen.txt`, consolas, `ola3/m01-gitleaks/`, los 4 `ola3/controles-negativos/`, los dos archivos de UID.
- (C) `-h17-verificacion.md` completo, `h17-*.txt` (lista sha256, levantar/apagar, logs E2E y contraste, comparación IA, JAR), `ia/verificacion-integrada.txt`.
- **Código abierto:** `PagosTdcIntegracionTest.java:123-240`; `test/data/idempotencia_test.dart:170-245`; `test/fake/fake_api_test.dart:70-105`; `lib/fake/fake_api.dart:1170-1200`; `ServicioPagos.java:75-123`; `PagosController.java:50-60`; `PagoTdc.java:27`; `NivelStepUp.java`; `scripts/devsecops_local.sh:1-80, 228-275`; `.gitleaks.toml` (solo hash); `scripts/prueba_e2e.py:78-215`; `ServicioReglas.java:48-107`; `ServicioSincronizacion.java:80-100`; `OyenteMovimientos.java`; simulador `Tiempo.java`, `BancoService.java:75-160`, `OpenBankingController.java:55-95`; `BaseDatosEmbebidaConfig.java:23-55`; migraciones `V3` (movimiento), `V4` (pago_tdc), `V6` (regla_ahorro).

## 2 · Dónde ejecuté

- **Copia aislada:** `<scratchpad>\snap-final-auditor-claude\`. Antes de ejecutar comprobé que coincide **513/513** con `h17-arbol-sha256.txt` (sha256 de la lista `36cf9996…e658777`, igual al declarado). A la copia le faltaban los 31 PNG de `.impeccable/` (no son código); los copié desde el repo antes del script DevSecOps para que el árbol publicable fuera idéntico.
- Herramientas: Java 21.0.8, Flutter 3.47.9, Python 3.13.7, Docker 29.9.2, Git Bash (MINGW).
- E2E en 8080/8090 (permitidos por la mesa), BD embebida **nueva** en `<scratchpad>\aud-h17\run\e2e1\pgdata` (puerto 15711), `AHORRA_ALMACEN_DIR` y cwd en el scratchpad. Script DevSecOps desde la copia (`docker compose -p ahorra-devsecops`, volumen propio).
- **`backend/data/`:** listado de 1 238 archivos (ruta + tamaño + mtime) antes, a mitad y al final: **idéntico** (`cmp`). Nunca arranqué nada con cwd en `backend/` del repo.
- Mis herramientas y logs: `<scratchpad>\aud-h17-tools\` (`mutar_ac.py`, `levantar.sh`, `Consulta.java` de solo lectura con `setReadOnly(true)`) y `<scratchpad>\aud-h17\`.

## 3 · Evidencia ejecutada (comando → resultado real)

| # | Comando | Resultado |
|---|---|---|
| E1 | `cd backend && mvnw.cmd -o -B test` (copia) | **BUILD SUCCESS · 270 / 0 / 0 / 1 omitida** (`EvaluacionLlmVivoTest`), 1:35 min. `ArquitecturaTest` 6/6, `Oe4ConciliacionIntegracionTest` 1/1, `PagosTdcIntegracionTest` 9/9, `CumplimientoEIaIntegracionTest` 7/7, `AsistenteHonestidadIntegracionTest` 2/2, `DecisionRecomendacionConcurrenteIntegracionTest` 4/4, `ConciliacionHashInvalidoIntegracionTest` 5/5, `EvaluacionClasificadorTest` 2/2, `PayloadLlmSeudonimizadoTest` 1/1, `EvaluacionGuardrailSalidaTest` 1/1 |
| E2 | `cd mocks/simuladores && mvnw.cmd -o -B test` | **BUILD SUCCESS · 31 / 0 / 0 / 0** |
| E3 | `flutter pub get --offline && flutter analyze && flutter test` | **No issues found** · **+67: All tests passed** |
| E4 | Mis mutantes (`mutar_ac.py`, sobre la copia; aplica, corre, restaura y compara sha256) | **5/5 mueren, restaurado = original en los 5** (tabla §4.A) |
| E5 | `mvnw.cmd -o -B -q clean package -DskipTests` (núcleo y simuladores, copia) | rc 0 / rc 0. JAR núcleo `1a27a4b0…`, simuladores `b12e76d6…` (no reproducibles bit a bit con los del Carpintero por las marcas de tiempo del JAR; no se compara) |
| E6 | `levantar.sh e2e1 15711` + `python -I scripts/prueba_e2e.py` (BD nueva) | Flyway `<< Empty Schema >>` → V1 … V12, "Successfully applied 12 migrations … now at version v12". **35/35 `[OK ]`, "TODO OK"**; avance `[{"dia": "2026-11-27", "conciliados": 3, "diferencias": 0}]`; "3 conciliados · 0 diferencias · procesado". Log del núcleo: **0** líneas ` ERROR `, **0** `4111` |
| E7 | Orden U-33 (el E2E paga **antes** de "Avanzar 1 día"): estado final leído de la BD con `Consulta.java` (solo lectura) | pago 1 (Bs 15.000,00) **CONCILIADO** · pago 2 (`,51`) RECHAZADO · pago 3 (`,13`) **CONCILIADO** · pago 4 (`,77`) RECHAZADO. Ninguno REVERSADO ni CON_DIFERENCIA. Coincide con `-h17-verificacion.md` #10 |
| E8 | Arnés IA con el simulador LLM arriba: `mvnw.cmd -B -o test -Dtest=EvaluacionLlmVivoTest,EvaluacionGuardrailSalidaTest -Dahorra.eval.llm-url=http://localhost:8090` | 2/2, BUILD SUCCESS |
| E9 | `cmp` de las 15 salidas (E1 + E2 + E8) contra `evidencias/ia/` | **15/15 IGUALES**. `dataset.csv` sha256 `515b20ee10080b238008d0dea7cd2adc5d23c7718b22c8ca52a58bb5f4b726a3`; `sha256FuenteGenerador` `754549e090799522b1ff141d576edf44db6461d333c7c13b7208a2284f3539d4` en `clasificador.json`; `llm.json` `c6854555…`, `guardrail-salida.json` `3b1be95d…`, `muestra-revision-humana.csv` `4f3c799a…`, `guardia-pii.json` igual |
| E10 | Contraste orden viejo: `prueba_e2e.py` otra vez sobre la **misma** BD (reloj demo ya +1 día) + consultas | **2 FALLA(S)** del script estándar: "la nómina disparó el aporte automático" y "archivo del suiche… → 0 conciliados · 2 diferencias · con_diferencias". Pagos 5 y 7 **REVERSADO** (ref. del suiche `S7B-20261127-…` con fecha real, pago creado el 2026-11-28 demo). Causa de la nómina verificada en BD y código (H17-C1) |
| E11 | `grep -rnE "double\|float\|100\.0" backend/src/main/java/.../perfilia` (repo) | Sin resultados (rc 1). En todo `backend/src/main` solo `ServicioConsolidado.java:134-135` (INFO ya declarado) y comentarios |
| E12 | `bash scripts/devsecops_local.sh --archivar-en <scratchpad>/…` (completo: SBOM + DAST) desde la copia | **rc 0, "Política de corte: OK"**, 27/27 pasos OK, cifras idénticas a la corrida 2 (§4.B, B-R) |
| E13 | `sha256sum -c h17-arbol-sha256.txt` en el **repo** (15:22, 15:32 y 15:45) | 15:22: 513/513 OK. **15:32 y 15:45: 509/513**: cambiaron `README.md` (15:23), `docs/arquitectura.md`, `docs/contrato-api.md`, `docs/contrato-simuladores.md` (R10 en curso, ajeno a esta auditoría). Ningún archivo de código, prueba, migración, script ni configuración cambió (H17-C2) |

## 4 · Resultados por bloque

### 4.A · E-1 / U-34 (`idem`, ronda 2)

**Las pruebas existen y discriminan (verificado ejecutando mis propios mutantes, no el script del Carpintero):**

| Mutante (mío) | Cambio | Resultado | Prueba que lo mata |
|---|---|---|---|
| AC-M1 (= M-AC1) | `ServicioPagos.java:119` `if (p.idUsuario() != idUsuario)` → `if (false)` | **MUERE** | `PagosTdcIntegracionTest:145`: B recibió **200 con el pago de A** (`idPago=9`, `CAPTURADO`, `montoCts=1500000`, historial) en lugar de 409 |
| AC-M2 (= M-AC2) | `PagosController.java:56` `stepUp.exigir` movido **después** de `pagos.pagar` | **MUERE** | `:188`: efectos `[2, 6, 4, 2]` (pagos, historial, mensajes al suiche, auditorías) en lugar de `[0, 0, 0, 0]`: el conteo es el que mata, no la aserción de orden |
| AC-M2b (extra) | `stepUp.exigir(NivelStepUp.PIN_OTP)` → `PIN` | **MUERE** | `:186` (la clave con solo PIN dio 201) y la prueba vieja `:74` |
| AC-M4 (= M-AC4) | `fake_api.dart`: buscar el reintento **antes** de `_requiereStepUp` (orden previo a U-31) | **MUERE** | `idempotencia_test.dart` "U-34 · AC-03": `Expected: throws … 401 STEP_UP_REQUERIDO · Actual: Future<Pago>` (+9 −1) |
| AC-M6 (= M-AC6) | `PagoTdc.LARGO_MAXIMO_CLAVE = 65` | **MUERE** | `:233` (`information_schema` = 64) |

- **Criterio 5 (producción intacta):** `diff -rq` de `backend/src/main`, `mocks/simuladores/src/main` y `mobile/ahorra_mas_app/lib` (269 archivos) entre mi copia de la entrega U-31 (`snap-idem-auditor-claude`) y el repo: **un solo archivo distinto**, `fake_api.dart` (`a4acf1a6…` → `2c43a046…`), y `diff` muestra que el cambio es **solo** el comentario de `:1186-1189`. Pruebas cambiadas: `PagosTdcIntegracionTest.java`, `idempotencia_test.dart`, `fake_api_test.dart` (M-01).
- **Comentario AC-04** (`fake_api.dart:1186-1189`): correcto. Describe la diferencia real: con la cabecera presente y vacía el `FakeApi` da 400 `IDEMPOTENCY_KEY_REQUERIDA` antes del step-up y el núcleo da 401 (Spring entrega `""` al controlador, que exige primero el step-up; `ClaveIdempotencia.exigir` resuelve después el blanco). Ya no dice "mismo orden que el núcleo".
- **Frase de §2.1 (AC-01):** corregida; ya no afirma una cobertura que no existía.
- **Calidad de las pruebas:** (a) además del 409 comprueba ausencia de fuga (sin `idPago`/`montoCts`/`estado`/`historial`/`referenciaSuiche`/`comisionCts`, sin `1500000` ni `CAPTURADO` en el texto), 0 pagos y 0 auditorías de B, el pago de A sin cambios (fila completa + historial) y `capturasPorReferencia[K] = 1`. (b) Tiene **control positivo** al final (con `pin_otp` los cuatro contadores son > 0), así que las consultas no son vacías por construcción. Prueban la regla, no la implementación.

**Hallazgos (A):** ninguno nuevo. AC-05, AC-07, AC-08 y la diferencia AC-04 siguen como residuales declarados para R8 (`-idem-cierre.md` §5).

### 4.B · Ola 3 local (DevSecOps)

**M-01** (`test/fake/fake_api_test.dart:81,84` y `:95,98`): `diff` contra la entrega U-31: solo se extrae el UUID a `const clave = '…'` y se pasa `idempotencyKey: clave`, en las dos pruebas. `.gitleaks.toml` **sin cambios** (sha256 `bc7209e5…` idéntico al de mis copias de la ronda 3 de DevSecOps y de U-31). Evidencia: `m01-gitleaks/antes-*` "leaks found: 2" → `despues-*` "no leaks found", exit 0; corrida 2 `gitleaks-arbol` exit 0 sobre 1 039 archivos.

**M-02** (`scripts/devsecops_local.sh:257-260`): `diff` contra la versión `91edb66d…`: una línea reemplazada por un `case "$(uname -s)"` con dos ramas; la rama `*)` es **idéntica** a la línea anterior (`sh ./mvnw -B -q …`), así que Linux/macOS no cambian; `devsecops.yml` no usa este script. **Evaluación del desvío `cmd /c '.\mvnw.cmd'` frente al `cmd //c mvnw.cmd` decidido:** lo **reproduje** y es correcto:
1. Con `MSYS_NO_PATHCONV=1` (que el script exporta en `:70`, en la **misma** condición `MINGW*|MSYS*|CYGWIN*`), `cmd //c echo hola` abre el **banner de cmd interactivo** (no ejecuta `echo`); con stdin de terminal el script se colgaría. `cmd /c echo hola` imprime `hola`.
2. Sin `MSYS_NO_PATHCONV`, `cmd /c` se convierte en `cmd C:/` y también abre un cmd interactivo: por eso la forma `//c` era la idiomática **solo** sin esa variable.
3. Con `NoDefaultCurrentDirectoryInExePath=1` (presente en esta sesión), `cmd /c "mvnw.cmd …"` responde *"mvnw.cmd no se reconoce como un comando interno o externo"* (me pasó al lanzar mi primera suite); hace falta `.\mvnw.cmd`.
4. El código de salida se propaga: `cmd /c '.\mvnw.cmd' -B -q -o org.example:no-existe:1.0:nada` ⇒ **rc 1**, así que un fallo de Maven sigue contando como FALLO_OPERATIVO.

**Cifras de la corrida 2 contra los archivos archivados (verificado leyendo los JSON con Python):**

| Afirmación de O3.3 | Archivo | Verificado |
|---|---|---|
| SBOM 109 / 39 componentes, CycloneDX 1.6, plugin 2.9.3 | `sbom-nucleo.cdx.json`, `sbom-simuladores.cdx.json` | **Sí**: 109 y 39, `specVersion` 1.6, `cyclonedx-maven-plugin` 2.9.3 |
| `trivy sbom` 0 vulnerabilidades; cortes exit 0 | `trivy-sbom-*.json`, `resumen.txt` | **Sí**: 0 y 0; `trivy-sbom-corte-*` exit 0 |
| ZAP: 62 mensajes, 20 de la sesión de ZAP, 19×200 + 1×404 (`/metas/1/aportes`), cobertura `/consolidado` y `/tarjetas` true, 0 FAIL, 1 WARN 10038, 1 IGNORE 10112, sin 10062 | `zap-api.json`, `zap-api-urls.txt`, `zap-api-completo.json` | **Sí**: `mensajes 62`, `peticionesZapSesionDemo 20`; conté 42 `proxy` + 20 `zap-sesion-demo` (19 `200`, 1 `404`); `cobertura` true/true; `fallas 0`; `10062` aparece **0** veces |
| Baseline backoffice: FAIL-NEW 0, WARN-NEW 3 (10038, 10063, 90004×3), IGNORE 2, PASS 63; 10098 PASS | `zap-baseline-backoffice.log.txt` | **Sí**, línea final literal `FAIL-NEW: 0 … WARN-NEW: 3 … IGNORE: 2 PASS: 63`; `PASS: Cross-Domain Misconfiguration [10098]` |
| `trivy image`: ubuntu 26.04, 151 MEDIUM + 12 LOW por imagen, 0 HIGH/CRITICAL; 88 MEDIUM con corrección, 63 MEDIUM y 12 LOW sin | `trivy-imagen-*.json` | **Sí**, en las dos imágenes: `{MEDIUM: 151, LOW: 12}`; con `FixedVersion`: 88 MEDIUM; sin: 63 MEDIUM + 12 LOW; `Config.User` `ahorra` / `simuladores`; cortes exit 0 |
| UID 999 no root | `corrida-1-uid-contenedores.txt`, `corrida-2-uid-simuladores-en-ejecucion.txt` | **Sí**: `uid=999(ahorra)`, `uid=999(simuladores)`, `/proc/1/status Uid: 999 999 999 999`, `docker top` 999 |
| SAST: corte 0 hallazgos en 178 archivos (verde tras U-26/U-26b) | `semgrep-corte.log.txt` | **Sí**: "Ran 3 rules on 178 files: 0 findings" |
| Secretos: historial 5 commits limpio; árbol limpio | `gitleaks.log.txt`, `gitleaks-arbol.log.txt` | **Sí** |
| 27 pasos OK, 0 bloqueantes, 0 fallos operativos, 50 archivos | `resumen.txt` | **Sí** |

**Controles negativos (condición 6):** los cuatro fallan como deben, según su evidencia: SCA `trivy sbom` sobre `log4j-core` 2.14.1 ⇒ **exit 9** (CVE-2021-44228 y CVE-2021-45046, CRITICAL); SAST con `record ControlNegativoSast(double montoCts, …)` inyectado en una copia ⇒ **exit 1** (`ahorra-r01-dinero-en-punto-flotante`, 179 archivos); Secretos con un token sintético `github-pat` ⇒ **exit 9**, salida redactada (`REDACTED`); DAST con `reglas.tsv` forzado (10038 = FAIL) ⇒ **exit 1** `FAIL-NEW: 1`, control con el original ⇒ exit 0. Cada uno corrió sobre una copia o carpeta sintética; el diff del DAST muestra que solo cambia la línea 21 de la copia.

**B-R · Mi re-ejecución del script completo** (`bash scripts/devsecops_local.sh --archivar-en <scratchpad>/aud-h17/devsecops-corrida-ac`, desde la copia, script `1f5a538e…`, 15:32–15:44): **rc 0, "Política de corte: OK"**, los **27 pasos OK**, `clave-zap-en-archivos` OK (0), 0 bloqueantes, 0 fallos operativos, 50 archivos + `resumen.txt`. **El SBOM lo generó el propio script por la rama M-02 en Git Bash.** Cifras **idénticas** a la corrida 2: SBOM 109 / 39; `trivy sbom` 0 / 0; `trivy image` ubuntu 26.04, `{MEDIUM: 151, LOW: 12}` en las dos, `User` `ahorra` / `simuladores`; ZAP API 62 mensajes, 20 de la sesión (19×200, 1×404), cobertura true/true, 0 FAIL, 10112 IGNORE + 10038 WARN, 10062 ausente; baseline `FAIL-NEW: 0 … WARN-NEW: 3 … IGNORE: 2 PASS: 63`, 10098 PASS; semgrep corte 0 en 178 archivos; gitleaks historial (5 commits) y árbol limpios; e2e por el proxy de ZAP "TODO OK". Única diferencia: el árbol publicable tiene 1 115 archivos (1 039 en la corrida 2) porque `docs/auditorías/` creció desde entonces; no hay diferencia en archivos de producto. Al terminar: 0 contenedores, ningún volumen `ahorra-devsecops`, puertos 5432/8080/8090/8091 libres.

### 4.C · H-17

Todas las cifras de `-h17-verificacion.md` §2 #1–#7 y #10 se reproducen en mi copia (E1–E9): 270/0/0/1, 31, 67, 35/35 con BD nueva V1…V12, 15/15 byte a byte, pagos CONCILIADO en el orden U-33. El contraste #11 se reproduce (E10). La huella del árbol (`36cf9996…`) coincide con mi copia.

## 5 · Hallazgos

| ID | Sev. | Archivo:línea | Regla | Resumen |
|---|---|---|---|---|
| H17-B1 | BAJO | `scripts/devsecops_local.sh:260` (acoplado a `:70`) | Robustez del script local | La rama Windows de M-02 funciona **solo** porque `MSYS_NO_PATHCONV=1` se exporta en `:70`; si alguien quita esa línea, `cmd /c` pasa a `cmd C:/` y el paso `sbom` abre un cmd interactivo y **cuelga** el script sin timeout. Está documentado en el comentario `:257-259`, pero no hay prueba |
| H17-B2 | INFO | — | M-02 | El desvío `cmd /c '.\mvnw.cmd'` frente al texto de M-02 (`cmd //c mvnw.cmd`) es **correcto y necesario**: reproduje las dos causas y la propagación del código de salida |
| H17-B3 | INFO | `ola3/corrida-2/zap-api-urls.txt:8-10`, `zap-api.json` | Higiene de evidencia | Se archivan los `code=` y `state=` del callback OAuth del banco **simulado**. Son de un solo uso, ya canjeados y sin valor fuera de la demo; no es un secreto. Si se quiere evidencia más limpia en S4: redactar `code=` al archivar |
| H17-B4 | INFO | `.zap/reglas.tsv` | Propuesta | La propuesta de subir 10098 a FAIL está **sin aplicar** (correcto: cambiaría el árbol de H-17). Si se aplica, es un cambio de configuración que invalida la huella de H-17 y requiere re-correr el corte DAST |
| H17-C1 | INFO (preexistente, solo demo) | `cofre/aplicacion/ServicioReglas.java:97-99`; `simuladores/comun/Tiempo.java:18-22`; `ServicioReglas.java:65` | U-33 / AC-08 | **La hipótesis del Carpintero es correcta en la causa raíz, pero el mecanismo es otro** (detalle abajo) |
| H17-C2 | INFO | `README.md`, `docs/arquitectura.md`, `docs/contrato-api.md`, `docs/contrato-simuladores.md` | Disciplina de evidencia | Después de la huella de H-17 cambiaron 4 documentos (R10, 15:23). No es código, pero la lista `h17-arbol-sha256.txt` ya no describe el árbol: hay que regenerarla al cerrar R10 (sin re-correr suites si solo cambian `.md`) |
| H17-C3 | INFO | `-h17-verificacion.md` §2 #11 | Lectura de la evidencia | Mi contraste con el `prueba_e2e.py` estándar da **2** fallas; el del Carpintero da **5** porque su script U-33 suma 3 comprobaciones de estado de pago. Coherentes |

### H17-B1 · Acoplamiento de M-02 con `MSYS_NO_PATHCONV` (BAJO)
- **Evidencia:** `scripts/devsecops_local.sh:70` exporta `MSYS_NO_PATHCONV=1` dentro de `case "$(uname -s)" in MINGW*|MSYS*|CYGWIN*)`; `:260` usa `cmd /c` bajo el mismo patrón. Reproducción: `timeout 6 cmd /c echo hola-3 </dev/null` (sin la variable) imprime el banner de cmd; `MSYS_NO_PATHCONV=1 timeout 6 cmd /c echo hola-2` imprime `hola-2`.
- **Impacto:** solo el script local en Windows; CI no lo usa. Hoy funciona (corrida 2 y la mía).
- **Recomendación (S4 o R8):** fijar la variable en la propia llamada (`MSYS_NO_PATHCONV=1 cmd /c '.\mvnw.cmd' …`) para que la rama no dependa de otra línea, o declararlo en R8 junto con "la rama Windows de M-02 no tiene prueba automatizada" (riesgo que el Carpintero ya declaró).
- **Prueba sugerida:** en el arnés del script, ejecutar `sbom` con `uname` falso = `MINGW64_NT` y `timeout`, y exigir que termine.

### H17-C1 · "La nómina disparó el aporte automático" en el orden viejo (INFO, preexistente, solo demo)
- **Pregunta de la mesa:** ¿es la misma causa que AC-08 (reloj real del simulador frente al reloj demo del núcleo)? **Sí en la causa raíz, no en el mecanismo.** AC-08 rompe la **conciliación** (el archivo del suiche del día demo no trae el pago). La nómina se pierde por la **guarda de vigencia de la regla**:
  - `ServicioReglas.java:65`: la regla se aprueba con `reloj.ahora()` del núcleo ⇒ `fecha_inicio_vigencia` en el reloj **demo**.
  - `BancoService.java:153` (simulador): el movimiento inyectado se fecha con `tiempo.ahora()`, y `Tiempo.java:18-22` es `Clock.system(America/Caracas)` ⇒ reloj **real**.
  - `ServicioReglas.java:97-99`: `if (m.fechaHora().isBefore(r.regla().fechaInicioVigencia()…)) continue;` ⇒ la regla ignora el movimiento.
- **Verificado en la BD de mi contraste (solo lectura):** regla 2 (usuario 2) `fecha_inicio_vigencia = 2026-11-28 15:30:29-04` (demo); su nómina, movimiento 236, `fecha_hora = 2026-11-27 15:30:29-04` (real): 24 h **antes** ⇒ sin aporte. La regla 1 (usuario 1, creada antes del avance) sí tiene su aporte `regla:1:mov:125` (`3657` USD cts).
- **Alcance exacto:** falla solo si la regla se **crea después** de "Avanzar 1 día" (o de varios) y el movimiento llega antes de que el reloj real alcance al demo. Una regla creada **antes** del avance sigue disparando con nóminas inyectadas después (su vigencia es anterior a la hora real). Con el orden de U-33 no ocurre. No mueve dinero ni rompe R-13 (la guarda es correcta: impide aplicar una regla a ingresos previos a su aprobación).
- **Recomendación:** sumarlo a la nota AC-08/U-33 de R8 y al guion: "crear las reglas e inyectar la nómina antes de avanzar el día". Para S4, si se quiere una demo libre de orden: que el simulador acepte un desfase de reloj (cabecera o endpoint de control) o que el núcleo envíe su fecha demo al inyectar.
- **Prueba sugerida (opcional, demo):** E2E que avanza el día, crea la regla e inyecta la nómina, y espera que **no** haya aporte (documenta la guarda).

## 6 · Lo que está bien (breve)

- E-1 cumple los 5 criterios de `-idem-cierre.md` §3 y las pruebas tienen controles positivos y comprobaciones de no-fuga.
- La evidencia del Carpintero coincide en todo lo que pude contrastar (cifras, hashes, estados de pago, 15/15 IA).
- Ningún cambio de producción en E-1, M-01, M-02 ni H-17 (salvo el comentario de `fake_api.dart`), y `.gitleaks.toml` sin ampliar.
- `backend/data/` intacto en todo el ciclo (mío y del Carpintero).

## 7 · Condiciones y estado

- **(A) `idem`:** E-1 verificado ⇒ el paquete pasa de OBSERVADO a **`PENDIENTE_DE_AUDITORIA_EXTERNA`** (U-32). Si Codex audita (U-35), basta el diff U-31 + E-1.
- **(B) DevSecOps R5:** condiciones 1, 2, 3, 5 y 6 de §11.3 **cumplidas y verificadas**. Queda la **4 (Actions, U-29)**: el APROBADO final de R5 sigue condicionado a ella o a declararla `NO EJECUTADO` con su motivo. H17-B1 a R8 o fix de una palabra.
- **(C) H-17:** reproducido. Al cerrar R10, regenerar `h17-arbol-sha256.txt` (H17-C2) y sumar H17-C1 a R8.
- **NO EJECUTADO:** GitHub Actions (U-29); el job `evaluacion-ia` en CI (mismo motivo; su equivalente local es E8–E9).
