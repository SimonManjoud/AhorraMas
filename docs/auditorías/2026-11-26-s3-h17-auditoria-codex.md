# Ahorra+ · Auditoría externa de H-17 y Ola 3 local

**Fecha** 2026-11-27 · **Veredicto** APROBADO CON OBSERVACIONES para H-17 y Ola 3 local.

Verifiqué que las 499 rutas de producto fuera de la documentación coinciden por SHA-256 con la corrida archivada. La huella final tiene tres diferencias documentales adicionales respecto de sus propios valores. La confianza es reducida para PostgreSQL, E2E, Flutter y DevSecOps sobre Docker porque esas ejecuciones se evaluaron con registros archivados. La ejecución de GitHub Actions sigue pendiente conforme a U-29.

## Alcance y contexto leído

- `AGENTS.md`, `CLAUDE.md` §4.4 y §6, `README.md`, `PRODUCT.md`, `DESIGN.md`, `docs/arquitectura.md`, `docs/contrato-api.md` y `docs/contrato-simuladores.md`.
- En `Documentos/`, concepto (pago de TDC y OE4), C4 de contexto, contenedores y flujos, especificación OpenAPI y plan de certificación (OE4 y CP-ISO-01/02/05/08).
- `2026-11-26-s3-plan.md` (R5, R10 y criterios de cierre), `2026-11-26-s3-decisiones.md:100,106,124-152` (U-28, U-29, U-31…U-35 y M-01…M-03), `2026-11-26-s3-h17-verificacion.md` incluido §6, `2026-11-26-s3-devsecops-cambios.md:807-892`, `2026-11-26-s3-devsecops-cierre.md` §11.3 y mi `2026-11-26-s3-devsecops-auditoria-codex.md` Ronda 3.
- Evidencias de `h17/`, `devsecops/ola3/` e `ia/verificacion-integrada.txt`; código de `ArquitecturaTest`, OE4, el E2E y pruebas del paquete U-31/U-34; diff de `scripts/devsecops_local.sh` y `fake_api_test.dart`, configuración de Gitleaks, workflows, reglas ZAP, Dockerfiles y reportes de herramientas.

El plan general y los criterios de aceptación de H-17 y de Ola 3 sirvieron de base. Las rutas de evidencia abreviadas se cuentan desde `docs/auditorías/2026-11-26-s3-evidencias/`.

## Evidencia ejecutada por Codex

| Comando y origen | Resultado observado |
|---|---|
| En el árbol principal, `sha256sum -c` sobre cada lista `h17/h17-arbol-sha256{,-final}.txt` | La utilidad de Git for Windows no inició (MSYS `CreateFileMapping`, error 5). Repetí la misma comprobación binaria por archivo con `Get-FileHash -LiteralPath $ruta -Algorithm SHA256` y, de forma independiente, con `hashlib.sha256(Path(ruta).read_bytes())` vía `python -I -B -`. Original **509/513**, final **510/513**. `git -c core.quotepath=false ls-files --cached --others --exclude-standard` sin `docs/auditorías/` dio el mismo conjunto de 513 rutas. |
| En `backend` del snapshot, `mvnw.cmd -B -o "-Dtest=ArquitecturaTest,*DominioTest,TasaBcvTest,ClaveIdempotenciaTest,DetectorPanTest,TextoNoConfiableTest,SuicheHttpLiquidacionTest,SuicheHttpBeneficiarioTest,ConfiguracionSeguraTest,CorsOrigenesTest,CalculadoraKpisTest,PayloadLlmSeudonimizadoTest,VerificadorExplicacionTest,ServicioAsistenteDecisionTest,ServicioTarjetasSinDatosRemotosEnLogTest,TextoBonoRachaTest" test` | **Exit 0**, **162** pruebas, 0 fallos, 0 errores y 0 omitidas. `ArquitecturaTest` **6/6**, `ClaveIdempotenciaTest` 3/3, `SuicheHttpLiquidacionTest` 27/27 y `ConfiguracionSeguraTest` 27/27. Los archivos de producto de las suites coinciden con las huellas del árbol principal. |
| En `mocks/simuladores` del snapshot, `mvnw.cmd -B -o test` | **Exit 0**, **31** pruebas, 0 fallos, 0 errores y 0 omitidas. |
| En el snapshot, `../herramientas/actionlint-1.7.12/actionlint.exe -no-color` | **Exit 0**, sin diagnósticos. |
| `flutter analyze --no-pub`, `flutter pub get --offline` y reintentos con `dart.exe flutter_tools.snapshot pub get --offline` y `dart.exe flutter_tools.snapshot test --no-pub test/data/idempotencia_test.dart test/fake/fake_api_test.dart` en el snapshot | **NO EJECUTADO** (análisis y tests). Los lanzadores se quedaron sin salida y las invocaciones directas fallaron antes de analizar o probar. Exit 1, `CreateFile failed 5 (Acceso denegado)` al invocar Git. |
| Suite con PostgreSQL y OE4, `python scripts/prueba_e2e.py` y arnés IA con LLM vivo | **NO EJECUTADO**. El primer intento de Maven añadió `EmisorTarjetasHttpSinPanTest`, que inicia PostgreSQL embebido. Reportó 164 pruebas y 2 errores de contexto (timeout de 10 s y `Connection refused`). Se repitió con la selección sin BD. Los servicios de E2E y el LLM no se levantaron. |
| `docker version --format '{{.Server.Version}}'`, `bash scripts/devsecops_local.sh` y GitHub Actions | Docker **exit 1**, acceso denegado a `dockerDesktopLinuxEngine`. Ola 3 completa y controles negativos **NO EJECUTADOS** por Codex. Actions **NO EJECUTADO**, pendiente del push de U-29. |

El snapshot omitía 31 rutas `.impeccable/` incluidas en el inventario principal y tenía versiones distintas de cuatro documentos frente a la huella original. Fuera de esas rutas coincidió íntegramente con los valores originales. Las pruebas propias se ejecutaron en el snapshot, sin usar 8080, 8090 ni `backend/data`.

## Consistencia de la evidencia archivada

| Control | Cotejo de resultados |
|---|---|
| Suites | Maven núcleo **270 registrados**, **269 ejecutados** con éxito y 1 omitido por diseño (`EvaluacionLlmVivoTest` sin URL). Cero fallos y errores. Arquitectura 6/6, OE4 1/1 y pagos 9/9. `h17/h17-backend-mvnw-test-suite-completa.log.txt:27-29,650-656,693-704,959-962`. OE4 exige 500 transacciones, cero duplicados y resultado de conciliación para cada pago remitido al suiche (`Oe4ConciliacionIntegracionTest.java:19-25,61-91`). Simuladores **31/31**, Flutter **67/67**, análisis limpio (`h17-simuladores-mvnw-test.log.txt:169-172`, `h17-flutter-test.log.txt:100`, `h17-flutter-analyze.log.txt:27`, dentro de `h17/`). |
| E2E estándar y U-33 | Conté **35/35** y 0 fallas en `h17/h17-e2e-prueba_e2e.log.txt`. Líneas 38 y 50-54 registran 400 U-31, «3 conciliados · 0 diferencias · procesado» y cadena de auditoría íntegra. Flyway aplicó V1–V12 desde BD vacía (`h17/h17-nucleo-e2e1-extracto.log.txt:4-17`). El orden U-33 dio **38/38** y dos pagos conciliados. El contraste dio 33 OK y 5 fallas, incluidos dos reversos (`h17/h17-e2e-orden-u33.log.txt:54-63`, `h17/h17-e2e-contraste-orden-viejo.log.txt:54-63`). El E2E por ZAP también dio **35/35**. |
| IA | El arnés con URL registra **2/2**, cero omitidas (`h17/h17-ia-arnes-llm-url.log.txt:34-37`). `h17/h17-ia-comparacion-byte-a-byte.txt:2-16` marca **15/15 iguales**. Recalculé los 15 SHA-256 de los archivos base de `ia/` y coincidieron con la tabla y el alcance descrito en `ia/verificacion-integrada.txt`. La igualdad con las salidas regeneradas queda respaldada por el registro de esa corrida. |
| Ola 3 | `devsecops/ola3/corrida-1/resumen.txt:11,17-20` muestra 2 fallos operativos de SBOM y un hallazgo Gitleaks. `corrida-2/resumen.txt:5-33` contiene **27 pasos con exit 0**, comprobación de clave de ZAP sin coincidencias y 50 archivos más resumen. La consola registra 0 hallazgos bloqueantes y 0 fallos operativos (`corrida-2-consola.txt:298-327`). |
| SAST | El corte posterior a U-26b registra **0 hallazgos**, 3 reglas sobre 178 archivos (`corrida-2/semgrep-corte.log.txt:6-19`, `corrida-2/resumen.txt:6-8`). |
| SBOM y Trivy | Conté **109/39** componentes en los CycloneDX 1.6 `sbom-{nucleo,simuladores}.cdx.json` de corrida 2. Sus `trivy-sbom-{nucleo,simuladores}.json` contienen **0 CVE**. Los `trivy-imagen-{nucleo,simuladores}.json` contienen, cada uno, **0 CRITICAL, 0 HIGH, 151 MEDIUM y 12 LOW**. Los cortes registrados dieron 0 (`corrida-2/resumen.txt:17-27`). Véase H-03 para la atribución por componente. |
| ZAP autenticado | Leí `corrida-2/zap-api.json:1-40` y conté 62 mensajes en `zap-api-urls.txt`, 42 de proxy y 20 de la sesión de demo. Diecinueve GET de esa sesión dieron 200 y uno dio 404 para `/metas/1/aportes`. `/api/v1/consolidado` y `/api/v1/tarjetas` tienen sus propios 200 de la sesión (líneas 46 y 62). **0 FAIL** y ausencia de 10062 en el reporte, con 10038 WARN y 10112 IGNORE (`zap-api-autenticada.log.txt:2-7`). El baseline de backoffice tiene 0 FAIL y 3 WARN. |
| UID efectivo | `devsecops/ola3/corrida-1-uid-contenedores.txt:5-11,21-27` registra UID **999** para núcleo y simuladores. En la segunda corrida, `corrida-2-uid-simuladores-en-ejecucion.txt:2-15` confirma el usuario de imagen y UID **999** del PID 1 en simuladores. Coincide con las directivas `USER` de `backend/Dockerfile:11-13` y `mocks/simuladores/Dockerfile:13-15`. |
| Cuatro controles negativos | En `devsecops/ola3/controles-negativos/`, `control-negativo-sca.txt:31-43` registra exit **9**, dos CVE CRITICAL; `control-negativo-sast.txt:16-34`, exit **1**, una regla R-01; `control-negativo-secretos.txt:2-13`, exit **9**, un hallazgo sintético redactado; `control-negativo-dast.txt:24-29,48-51`, exit **1** al exigir la alerta 10038 y **0** con la política original. |

## Hallazgos

| ID | Severidad | Criterio | Resultado |
|---|---|---|---|
| H-01 | BAJO | M-03 / trazabilidad | Huella final desactualizada en tres documentos. La huella original conserva el delta documental exacto de cuatro. |
| H-02 | INFO | H-17 / conteo de suite | El total 270 incluye una prueba omitida. |
| H-03 | INFO | Ola 3 / inventario Trivy | Un MEDIUM por imagen corresponde al análisis del binario Go de `pebble`. |

### H-01 · La lista final falla en tres rutas documentales

Los propios archivos de lista tienen los SHA-256 publicados en `2026-11-26-s3-h17-verificacion.md:109-125` (`36cf9996…8777` y `4e34b524…3de3`) y sus 513 rutas son idénticas. Entre las dos listas solo cambian los cuatro SHA-256 documentados. Contra los bytes del árbol principal el resultado es el siguiente.

| Lista | Coinciden | Archivos con SHA-256 distinto |
|---|---:|---|
| Original | **509/513** | `README.md`, `docs/arquitectura.md`, `docs/contrato-api.md`, `docs/contrato-simuladores.md` |
| Final (`h17-arbol-sha256-final.txt:55,276-278`) | **510/513** | `README.md` (`95fe79c9…ae64`), `docs/contrato-api.md` (`2eada3d0…962a6`), `docs/contrato-simuladores.md` (`1708bfba…fd21`) |

Los hashes discrepantes se reproducen por bytes en PowerShell y Python. Los tres documentos tienen LF y el cálculo con CRLF tampoco produce el hash esperado. El diff del snapshot muestra contenido documental, incluyendo registro y orden de la demo, precedencia de error y PIN en el contrato API, y la nota de reloj real de los simuladores (`README.md:77-131`, `docs/contrato-api.md:19-23,61-63`, `docs/contrato-simuladores.md:15-18`). El snapshot es una referencia para ese diff. La huella original es la referencia verificable de la corrida. Las **499/499** rutas fuera de la documentación y los **10/10** archivos de `Documentos/` coinciden con ambas listas. Los documentos de auditoría están fuera de su inventario, por lo que la comparación de 513 entradas tampoco verifica el número total de documentos de auditoría citados en M-03.

Para cerrar la trazabilidad documental, publicar la lista final recalculada junto al cierre de la mesa y comprobar **513/513**. Como control, el diff contra la lista original debe cambiar exactamente las cuatro rutas de M-03. El cotejo de producto ya sustenta el resultado de las pruebas, de acuerdo con M-03.

### H-02 · La suite Maven cuenta las pruebas omitidas en el total

`h17/h17-backend-mvnw-test-suite-completa.log.txt:703-704,959-962` registra 270 casos, con 1 omitido. La redacción «270 ejecutadas» de `2026-11-26-s3-h17-verificacion.md:26` y `ia/verificacion-integrada.txt:5` debe expresar 270 registradas, 269 aprobadas y 1 omitida. El arnés posterior sí ejecuta la prueba de LLM. Para reproducir el conteo comparar la línea resumen Surefire con la suma de casos aprobados y omitidos.

### H-03 · Trivy también encontró un MEDIUM en el binario de pebble

`2026-11-26-s3-devsecops-cambios.md:861` atribuye todos los resultados al sistema operativo base. El desglose JSON da 162 vulnerabilidades para el objetivo Ubuntu y un MEDIUM para `usr/bin/pebble` en cada imagen (`corrida-2/trivy-imagen-nucleo.json:30598,30773`, `corrida-2/trivy-imagen-simuladores.json:29578,29753`). La evidencia confirma los totales y los umbrales de corte. Para el seguimiento de la imagen base, conservar la atribución por objetivo y comprobar el recuento de `Results[].Vulnerabilities[]` por severidad en el próximo escaneo.

## Cambios y controles confirmados

- **M-01.** El diff contra `snap-idem-codex` de `fake_api_test.dart:81-99` conserva los dos UUID ficticios y los pasa como constantes locales. El SHA-256 del archivo cambia de `b7b0ad99…` a `0ea7ccca…` y el de `.gitleaks.toml` permanece en `bc7209e5…` frente a idem y Ronda 3. Conté dos resultados `generic-api-key` en las líneas 83 y 96 en el SARIF de antes y cero en el de después y en corrida 2 (`devsecops/ola3/m01-gitleaks/{antes,despues}-gitleaks-arbol.sarif`, `corrida-2/gitleaks-arbol.sarif`). La configuración de detección conserva el mismo contenido.
- **M-02.** `scripts/devsecops_local.sh:68-70,255-263` usa `cmd /c '.\mvnw.cmd'` en MINGW/MSYS/CYGWIN con `MSYS_NO_PATHCONV=1`, que pasa `/c` sin conversión. La ruta explícita resuelve el wrapper local. La rama `*)` conserva el comando `sh ./mvnw` y los argumentos del snapshot previo. El hash del script cambia de `91edb66d…` a `1f5a538e…`. Los dos SBOM y su corte figuran con exit 0 en el registro real de corrida 2. La rama Windows queda verificada por diff y por ese registro.
- **Workflows.** El inventario contiene `ci.yml` (`5b7de5c1…`) y `devsecops.yml` (`5439cfe6…`). Ambos son idénticos a los de `snap-devsecops-r3-codex` y coinciden con ambas huellas H-17 (líneas 3-4). El workflow realiza su SBOM con su propio comando (`.github/workflows/devsecops.yml:128-134`). Actionlint local dio 0.

## Condiciones de cierre

La evidencia respalda el alcance local de H-17 y Ola 3 con las observaciones H-01 a H-03. Para el cierre documental, registrar la huella vigente y conservar el delta respecto de la corrida. El cierre final de R5 mantiene la condición de Actions de `2026-11-26-s3-devsecops-cierre.md:432-447`, incluida la comprobación del artefacto E-12 si se autoriza la rama con secreto sintético. U-29 reserva el push al usuario.
