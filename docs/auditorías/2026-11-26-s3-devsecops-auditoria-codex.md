# Ahorra+ · Auditoría externa de R5: CI/CD y DevSecOps

**Veredicto vigente (Ronda 3): APROBADO CON OBSERVACIONES**

**Fecha:** 2026-11-26 · **Auditor:** Codex · **Ronda:** 1 · **Veredicto: RECHAZADO**

R5 requiere corregir dos hallazgos MEDIO: el script local puede declarar éxito sin completar controles exigidos en CI, y la excepción de secretos no está restringida a las rutas de desarrollo. No se acredita todavía el cumplimiento ejecutado de los cuatro controles del curso: DAST y la ruta SCA por SBOM siguen pendientes, correctamente declarados para Ola 3. Estos pendientes autorizados no se califican como ocultación de evidencia.

**Conteo:** R5: 2 MEDIO y 1 INFO. Fuera de alcance / preexistentes: 1 CRÍTICO, 3 ALTO y 1 MEDIO. Total: 8 hallazgos (1 CRÍTICO, 3 ALTO, 3 MEDIO, 1 INFO). El rechazo de R5 se sostiene por sus propios defectos, independientemente de los preexistentes. No constituye una auditoría integral del paquete Seguridad ni de IA.

**Confianza:** alta en las observaciones estáticas citadas; reducida para comportamiento de herramientas, funcionamiento de Actions y DAST. Docker no fue accesible desde el sandbox. Ningún resultado archivado se presenta como una ejecución propia.

## Alcance y procedencia

Revisión de los ocho archivos nuevos: `.github/workflows/ci.yml`, `.github/workflows/devsecops.yml`, `.github/dependabot.yml`, `.semgrep/ahorra.yml`, `.semgrep/tests/ahorra.java`, `.gitleaks.toml`, `.zap/reglas.tsv`, `scripts/devsecops_local.sh`; paquete de entrega y evidencias de `docs/auditorías/2026-11-26-s3-evidencias/devsecops/`.

Código revisado en el snapshot solicitado:
`C:\Users\sebas\AppData\Local\Temp\claude\65e6b03abaaf1487\5fb98da3-281d-4361-9afe-a9c17d62f9da\scratchpad\snap-devsecops-codex\`.

Se compararon por contenido 29 archivos del snapshot con el repositorio principal: los ocho archivos R5 y los archivos de implementación citados coincidían. La única diferencia de ese conjunto fue `docs/contrato-api.md`, en el apartado IA; se leyó el diff y no afecta las cláusulas de identidad/pagos usadas aquí. Las evidencias archivadas comparadas también coincidían. Las referencias `archivo:línea` siguientes corresponden a `C:\dev\Fintech`, sin usar la numeración del commit base para archivos desplazados.

`git diff -- .github/workflows/ci.yml .github/workflows/devsecops.yml .github/dependabot.yml .semgrep/ahorra.yml .semgrep/tests/ahorra.java .gitleaks.toml .zap/reglas.tsv scripts/devsecops_local.sh` no produjo diff: son archivos sin seguimiento, confirmado con `git status --short -- .github .semgrep .gitleaks.toml .zap scripts/devsecops_local.sh`. Se revisó por ello su contenido completo como adición, no un diff vacío.

Se abrieron vecinos necesarios: Compose/Dockerfiles, argumentos y dependencias de `scripts/prueba_e2e.py`, persistencias Cofre/Puntos para triage SQL, identidad/autenticación, seguridad JWT, backoffice, conciliación y pruebas de identidad. R8 y los paquetes IA/Seguridad no se auditan. **No se leyó el informe Auditor-Claude.** No hubo Maven, servicios, commit, push ni correcciones de código. El único archivo creado es este informe.

## Contexto leído

- `AGENTS.md` y `CLAUDE.md`, completos; particularmente restricciones §4 y protocolo de independencia.
- `README.md`, `PRODUCT.md`, `DESIGN.md`.
- `docs/arquitectura.md`, `docs/contrato-api.md`, `docs/contrato-simuladores.md`.
- `docs/auditorías/2026-11-26-s3-plan.md`: contexto y criterios aplicables, D-09, R5 y dependencias/Ola 3; no se auditan las restantes rebanadas.
- `docs/auditorías/2026-11-26-s3-decisiones.md`, completo: prevalece la asignación que difiere Maven/servicios a Ola 3.
- `docs/auditorías/2026-11-26-s3-devsecops-cambios.md`: entrega, contexto, inventario, evidencia, triage y pendientes. Su descripción de R8 no se adopta como evidencia de una auditoría documental.
- `Documentos/Ahorra+ - Plan de certificacion.docx`: extracción XML en memoria de criterios CP-SEG-01/02/06, CP-ISO-01/02/05/08 y controles relacionados. CP-SEG-06 exige expresamente nombres cifrados; CP-ISO-08 exige que SQL concatenado y montos flotantes hagan fallar la construcción.
- `Documentos/Ahorra+ - Especificacion de API (OpenAPI 3) y mapeo de mensajeria.docx`: extracción selectiva de autenticación, cinco minutos de step-up, cifrado y codificación segura. No se trató como especificación YAML ejecutable para ZAP.
- Los PDF de concepto/C4 y Lucid no se consultaron: no se modifican modelos ni arquitectura en R5; los contratos del repositorio y los criterios anteriores son la base de esta revisión limitada. No se afirma haber validado sus diagramas.

La primera lectura PowerShell de contexto mostró problemas de codificación; los textos relevantes se volvieron a leer con UTF-8. Un intento de abrir `FiltroAutenticacion.java` falló porque no existe; se identificó y revisó la implementación real en `SeguridadConfig.java`, `ValidadorSesion.java` y `VerificadorStepUp.java`.

## Evidencia ejecutada y límites

### Verificación propia

| Comando / operación | Resultado real |
|---|---|
| `docker version` | Cliente 29.9.2; acceso al servidor rechazado: `permission denied while trying to connect to the docker API at npipe:////./pipe/dockerDesktopLinuxEngine`. No se intentó elevar permisos. |
| Los comandos `git diff -- …` y `git status --short -- …` reproducidos arriba | Archivos R5 nuevos sin seguimiento; revisión completa de las adiciones. |
| `Get-Content -Encoding UTF8 <archivo>` con contador de líneas; búsquedas `rg` acotadas | Lectura estática de código, configuración, fixtures, contratos y logs. |
| `python -` con script en memoria (`pathlib`, `hashlib`, `json`) | Comparación de 29 archivos; comparación de evidencias; conteo de resultados/paquetes; cálculo de hashes siguientes. Sin archivos auxiliares. |
| `python -` con `zipfile` y `xml.etree.ElementTree` | Lectura selectiva en memoria de los dos DOCX indicados. No se renderizaron ni modificaron. |

**NO EJECUTADO independientemente:** actionlint, `semgrep --test`, Semgrep scan/corte, Gitleaks y Trivy fs/config/corte con las imágenes fijadas en `scripts/devsecops_local.sh:26`. Motivo común: API Docker inaccesible. No se ejecutó el script local: además de Docker, escribe en `target/devsecops/`, fuera del único archivo autorizado. No se generaron reportes sustitutos ni fixtures persistentes.

**NO EJECUTADO:** Maven, SBOM, Compose, E2E, ZAP, pruebas de explotación y Flutter, por alcance/instrucción explícita. Actions/push: no ejecutados ni autorizados. No se verificó en remoto que cada SHA/tag corresponda a la etiqueta comentada; sí se verificó que las referencias estén fijadas sintácticamente. Tampoco se verificó configuración de protección de ramas: un job fallido no demuestra por sí solo que GitHub impida fusionar.

### Evidencia del Carpintero inspeccionada, no reejecutada

| Evidencia | Contenido comprobado |
|---|---|
| `resumen.txt:4` y `actionlint.log` | El resumen registra exit 0; log vacío. Es evidencia archivada, no validación propia del linter. |
| `semgrep-test.log` | `4/4: All tests passed`. Cuatro reglas probadas; no significa cuatro casos individuales ni cobertura exhaustiva. |
| `semgrep.json`, `semgrep-scan.log` | 4 resultados, 0 errores; log: 104 reglas, 196 archivos. Tres SQL concatenados y simulador sin USER. |
| `semgrep-corte.log`, `resumen.txt:7` | 3 hallazgos SQL, exit 1; 3 reglas sobre 175 archivos Java. El gate SAST está rojo. |
| `gitleaks.log`, `gitleaks.sarif` | Log: 5 commits, 0 fugas; SARIF: 0 resultados. No acredita archivos aún sin commit ni ausencia absoluta de secretos. |
| `trivy-fs-nucleo.json`, `trivy-fs-simuladores.json`, `trivy-fs-app.json` | 109, 40 y 99 paquetes respectivamente; 0 vulnerabilidades en cada resultado. Se comprobó que no eran escaneos de cero paquetes. |
| `trivy-config.json` | `DS-0002` HIGH en simuladores y dos `DS-0026` LOW, uno por Dockerfile. |
| `trivy-corte.log`, `resumen.txt:13` | Corte CRITICAL con parche disponible: exit 0 archivado; aparecen los dos POM y pubspec.lock. |
| `resumen.txt:14`, `resumen.txt:15` | SBOM y DAST explícitamente OMITIDOS. No hay evidencia ZAP/SBOM que permita cerrarlos. |

Hashes SHA-256 recalculados, coincidentes con los prefijos/sufijos declarados en la entrega:

```text
resumen.txt    e736c058640011ae46a64670e67673991677a8f53341c6788681c61b2adca29e
semgrep.json   306c9ddcb02bfb9622ff09bfe47029261e1a69fb9b0859008adf6439fa96ad2d
semgrep.sarif  8ec634a9167bc836f0176fe9e19965fc4ddf075f80bfd81f59320177603978e6
gitleaks.sarif 584cd83dfa44420f9476f34127486161374ffc53bbb24700444e43d8e202cd68
```

Los controles sintéticos Gitleaks E9/E10 se describen en la entrega, pero sus fixtures y salidas no están en la carpeta archivada revisada. **No verificados independientemente.** La diferencia entre commits reportados y total del repositorio se declara en la entrega; no se infiere cobertura de todas las referencias Git a partir de `fetch-depth: 0`.

## Evaluación de los cuatro requisitos

| Requisito | Gate verificado en código | Estado |
|---|---|---|
| SAST | `.github/workflows/devsecops.yml:64`: `--error --severity ERROR`, reglas propias. Tests antes del scan (`:48`). | Gate real en configuración y exit 1 en evidencia archivada. Las reglas de registro se reportan, no bloquean por hallazgo: coincide con D-09. |
| SCA | `.github/workflows/devsecops.yml:131`: SBOM de ambos Java y fs de Flutter con `--severity CRITICAL --ignore-unfixed --exit-code 1`. | Diseño de corte conforme a D-09. fs local documentado; ruta SBOM CI todavía no ejecutada. HIGH y CRITICAL sin parche requieren triage, no desaparecen del reporte completo. |
| Secretos | `.github/workflows/devsecops.yml:82`: historial sin shallow checkout; `:89` Gitleaks sin neutralización de su salida. | Gate configurado; excepción demasiado amplia por ubicación (H-02). No hay prueba propia de ausencia de secretos. |
| DAST básico | `.github/workflows/devsecops.yml:170`: baseline, configuración FAIL/WARN, `-I`; el paso no tiene `continue-on-error`. | Previsto para cortar por FAIL y tolerar WARN; pendiente de ejecución y de verificar IDs efectivos de `.zap/reglas.tsv`. Baseline público del backoffice no demuestra cobertura autenticada de API. |

Las acciones están fijadas por SHA; los cuatro scanners por tag y digest; CycloneDX por versión. Ambos workflows declaran únicamente `contents: read`, desactivan persistencia de credenciales, usan `pull_request` y tienen timeout. No se encontró `pull_request_target` ni interpolación `${{ … }}` dentro de `run:`: las expresiones vistas están en concurrencia y rutas de artefactos. No hay credenciales productivas identificadas en estos ocho archivos.

La reproducibilidad no es absoluta: `p/java`, `p/owasp-top-ten`, `p/github-actions`, `p/dockerfile` y las bases CVE son remotas/mutables, como admite la entrega. Las imágenes de aplicación vecinas usan tags, no digests. Dependabot cubre los ecosistemas declarados, pero no se acreditó actualización automática de las imágenes embebidas como texto en scripts/workflows. Estos límites no invalidan el pinning de los ejecutables de escaneo.

## Tabla de hallazgos R5

Los escenarios siguientes son reproducciones propuestas a partir del código; **no se ejecutaron** salvo que se indique expresamente evidencia archivada.

| ID | Severidad | Archivo:línea | Regla / evidencia | Reproducción, recomendación y test sugerido |
|---|---|---|---|---|
| H-01 | MEDIO | `scripts/devsecops_local.sh:71`, `:96`, `:121`, `:131`, `:149` | R5: mismos controles locales y CI. Errores en pasos marcados 0 no afectan salida; DAST abortado tampoco. | Con otros gates verdes, fallar SBOM/E2E o tener `/actuator/health` respondiendo: puede salir 0. Propagar fallos operativos y distinguir omisión solicitada de aborto. Test de fallos inyectados por paso y puerto ocupado. |
| H-02 | MEDIO | `.gitleaks.toml:15`, `:17`, `:21` | R5 exige excepción mínima por ruta + regex. Allowlist global por valor, sin condición de ruta. | Reutilizar una llave excluida en configuración no local: queda exceptuada si la regla la detecta. Limitar por ruta **y** valor; probar llave permitida dentro/fuera y otra llave en la misma ruta. |
| H-03 | INFO | `docs/auditorías/2026-11-26-s3-devsecops-cambios.md:139`, `:188`; `docs/auditorías/2026-11-26-s3-evidencias/devsecops/resumen.txt:7` | Evidencia honesta: SAST rojo; SBOM/DAST/Actions pendientes. | Completar Ola 3 y decisión SQL con nueva evidencia. Test de un control negativo por gate y ejecución completa final. No presentar R5 como cumplimiento ejecutado 4/4 todavía. |

### H-01 · El script puede producir un verde que CI no produciría

`paso` devuelve siempre 0 y solo modifica `CORTE_FALLIDO` cuando su segundo argumento es 1. SBOM, análisis SBOM, scan general, reportes Trivy y E2E se invocan con 0. Por ejemplo, un fallo Maven o una vulnerabilidad CRITICAL detectada únicamente en el SBOM no bloquea la salida local; CI sí exige generar el SBOM y aplica el corte sobre él (`devsecops.yml:117`, `:131`). La ruta local solo aplica su corte de vulnerabilidades al filesystem (`devsecops_local.sh:116`).

Además, si el núcleo ya responde en 8080, el script escribe `ABORTADO` en `:132`, omite ZAP y puede terminar con `Política de corte: OK` en `:166`. No es lo mismo que el usuario solicitar `--sin-dast`. La detección tampoco prueba que el puerto esté libre: un servicio que responda 404/401 a health cae en la rama que intenta levantar Compose.

**Recomendación:** conservar ejecución de pasos para recopilar reportes, pero acumular por separado errores de herramienta/precondición y hallazgos bloqueantes. Aplicar a SBOM el mismo corte que CI; fallar si DAST solicitado no pudo correr y si E2E no pobló correctamente el entorno. Pruebas propuestas con comandos dobles que devuelvan códigos controlados, sin arrancar servicios reales, y una prueba de health ocupado.

### H-02 · Una llave de desarrollo queda exceptuada en cualquier ubicación

Las cuatro regex están ancladas y no son exclusiones de directorio completo: esto es positivo. Sin embargo, `[allowlist]` tiene únicamente `regexTarget = "secret"`; no restringe ruta ni perfil. El texto de `.gitleaks.toml:6` no implementa protección frente al mismo valor en una ruta nueva. La declaración de uso prohibido en producción tampoco cambia el comportamiento del scanner. El vencimiento es un comentario, no un control automático.

**Recomendación:** excepción de conjunción ruta autorizada + valor exacto, compatible con la versión fijada, sin exceptuar todo `application.yml` ni todo `test/`. Un riesgo aceptado por valor global necesitaría aceptación explícita: las decisiones U-01…U-09 no la contienen. Incorporar prueba que coloque el mismo secreto sintético detectable dentro y fuera del ámbito permitido, y un secreto diferente dentro. Los controles E10 narrados solo distinguen valores; no prueban este límite por ubicación.

### H-03 · Triage correcto, cierre operativo pendiente

Se contrastaron los tres SQL señalados: `PersistenciaCofreJdbc.java:204`, `:209`, `:213` usa filtros literales internos y parámetros; `PersistenciaPuntosJdbc.java:31`, `:36`, `:41`, `:45`, `:47` usa identificadores literales internos. No se encontró entrada del usuario concatenada en esos fragmentos. Son coincidencias reales de la regla, no una SQLi demostrada. La entrega los deja abiertos y bloqueantes del scanner; no los silencia.

Las reglas Semgrep tienen ejemplos positivos y negativos distintos: montos long frente a double, varianza/objects benignos, SQL parametrizado y concatenación literal, identificador interno y nombreArchivo en log, CORS específico frente a comodín. Son pruebas discriminantes del patrón. Su alcance es sintáctico: nombres y formas concretas, no un análisis completo de flujo de PII o dinero. No se ejecutaron mutaciones adicionales ni se certifica cobertura de alias, constructores, records o concatenaciones de log. El informe `4/4` no debe interpretarse como cobertura de todas esas variantes.

El simulador sin USER (`mocks/simuladores/Dockerfile:13`) se reporta tanto por Semgrep como por Trivy y tiene corrección propuesta; no está ignorado. Los IGNORE de ZAP tienen justificación escrita y los WARN conocidos plazo de revisión; falta comprobar contra una corrida que los IDs activan los controles pretendidos. No se califican como finalizados por su sola presencia en el TSV.

## Hallazgos preexistentes fuera de alcance

Todas las rutas Java de esta sección parten de `backend/src/main/java/ve/impulsatech/ahorramas/`. Se indican completas en la tabla para que la evidencia sea localizable. Verificados en código; **no verificados ejecutando**. No se implementó ningún arreglo.

| ID | Severidad | Archivo:línea | Regla / descripción | Escenario y recomendación / test |
|---|---|---|---|---|
| H-04 | ALTO | `backend/src/main/java/ve/impulsatech/ahorramas/identidad/aplicacion/ServicioAcceso.java:115`, `:192` | Seguridad, F3/CP-SEG-02: revocación no limita sucesivos intentos de PIN. | Continuar después de tres fallos, misma huella o huella nueva. Bloqueo/retardo por cuenta persistente y atómico; probar cuarto intento, huella nueva y concurrencia. |
| H-05 | ALTO | `backend/src/main/resources/db/migration/V2__identidad.sql:11`; `backend/src/main/java/ve/impulsatech/ahorramas/identidad/adaptador/salida/persistencia/PersistenciaIdentidadJdbc.java:43` | R-06, CLAUDE §4.10, CP-SEG-06: cédula, nombres/apellidos y fecha de nacimiento en claro. | Consultar fila sin descifrar: recupera esos campos. Migración nueva y cifrado/índices ciegos apropiados; test de lectura directa y de unicidad/mayoría de edad. |
| H-06 | ALTO | `backend/src/main/java/ve/impulsatech/ahorramas/compartido/seguridad/ServicioTokens.java:73`; `backend/src/main/java/ve/impulsatech/ahorramas/compartido/seguridad/SeguridadConfig.java:108` | CLAUDE §4.10: token de operador 8 h, sin consulta de vigencia del operador en cada petición. | Desactivar operador/cambiar rol tras login: JWT conserva acceso/rol hasta vencer. Revocación/versionado y TTL menor; test de desactivación y cambio de rol con token ya emitido. |
| H-07 | CRÍTICO | `backend/src/main/java/ve/impulsatech/ahorramas/pagos/adaptador/salida/externos/SuicheHttp.java:91`; `backend/src/main/java/ve/impulsatech/ahorramas/pagos/aplicacion/ServicioConciliacion.java:70`, `:103`, `:130` | R-19, CLAUDE §4.4: hash inválido no impide conciliación ni reversos; hash no autenticado. | Alterar registros sin actualizar hash: solo WARN y continúa. Rechazar/cuarentenar antes de mutar; test sin asientos/transiciones/reversos y consulta posterior que preserve invalidez. |
| H-08 | MEDIO | `backend/src/main/java/ve/impulsatech/ahorramas/compartido/seguridad/VerificadorStepUp.java:40`; `backend/src/main/resources/application.yml:58` | R-16 / control reforzado: ventana reutilizable sin enlace a operación ni comprobación de igualdad de dispositivo con sesión actual. | Reusar step-up para un segundo pago distinto dentro de cinco minutos. Decidir autorización por operación o aceptación documentada de ventana; test de segundo pago, expiración, dispositivo distinto e idempotencia. |

### H-04 · La revocación existe, pero no detiene la búsqueda del PIN

`ServicioAcceso.iniciarSesion` solo impide continuar si el dispositivo está reportado robado (`:110`). Llama a `verificarPin` aun si fue revocado por tres fallos. En la tercera falla se reinicia el contador a cero (`:192`); para huella desconocida se pasa dispositivo null (`:115`) y no hay dispositivo que revocar. Con PIN correcto se reactiva el dispositivo (`:119`). No se afirma que conocer un PIN correcto sea un bypass de autenticación: el problema es que se permite seguir probando indefinidamente, por ciclos, sin bloqueo de cuenta en este camino.

La prueba `backend/src/test/java/ve/impulsatech/ahorramas/IdentidadYConsolidacionIntegracionTest.java:50` comprueba revocación inmediata y permite login posterior correcto (`:61`); no demuestra límite de intentos posteriores. La actualización del contador es lectura y escritura separadas (`PersistenciaIdentidadJdbc.java:90`, `:97`), por lo que la remediación también debe abordar concurrencia.

### H-05 · Cifrado parcial de la identidad

El esquema almacena nombres y documento como valores ordinarios; el adaptador entrega esos valores directamente al INSERT (`PersistenciaIdentidadJdbc.java:43` a `:46`). Solo correo y teléfono pasan por `cifrarPii` (`:47`, `:48`). CP-SEG-06 menciona explícitamente nombres cifrados: no es una deducción basada únicamente en el nombre de columnas. El test de PII existente inspecciona correo y hash PIN (`IdentidadYConsolidacionIntegracionTest.java:24`), no los otros campos. No editar V2 ya aplicada; diseñar migración nueva con tratamiento de los datos existentes.

### H-06 · Sesión corporativa sin revocación individual

El login comprueba estatus activo y contraseña (`ServicioBackoffice.java:63`), pero el JWT contiene el rol durante ocho horas. El validador transversal acepta el tipo operador sin consultar estado de cuenta; el convertidor obtiene el rol del propio JWT (`SeguridadConfig.java:126`). La rotación global de la llave podría invalidar todos los tokens, pero no es revocación individual. La severidad refleja privilegios de backoffice, no una vulnerabilidad de firma JWT demostrada.

### H-07 · Integridad detectada pero no aplicada a la decisión financiera

El adaptador compara SHA-256 con un hash recibido en la misma respuesta, sin firma/MAC. Eso detecta inconsistencias, no autentica al emisor frente a quien pueda sustituir contenido y hash. La falta de firma por sí sola excede el contrato vigente, que describe SHA-256; **la razón CRÍTICA es continuar aun con `hashValido=false`**.

Después del WARN, se registra archivo, se concilia, se cambia estado y se puede solicitar reverso (`ServicioConciliacion.java:73`, `:90`, `:104`). Además, una consulta posterior llama a `conciliacion(fecha, true)` (`:130`), perdiendo la señal de invalidez en la respuesta. Se recomienda cuarentena previa a todo efecto, conservación del resultado de integridad y, como endurecimiento separado, autenticación del archivo/canal. No se ejecutó ataque ni se afirma que hubiera dinero real afectado: el proyecto es una simulación académica.

### H-08 · Step-up por ventana, no por transacción

`ServicioTokens.java:68` emite token stepup con usuario, dispositivo y nivel, sin identidad de pago. El verificador comprueba tipo, sujeto y nivel, pero no consume jti ni coteja dispositivo con la sesión actual. El decoder sí verifica que el dispositivo del token siga activo; no se afirma que admita un dispositivo revocado. `PagosController.java:56` exige PIN_OTP, pero no liga esa autorización a monto/destino/clave de intento.

Los cinco minutos están documentados en `docs/contrato-api.md` §1.4; **no se reportan como plazo fuera de contrato**, ni se confunde reutilización de step-up con reutilización del OTP original. El riesgo MEDIO es la amplitud de la autorización dentro de esa ventana, frente al control por operación descrito en certificación. Una remediación debe preservar reintentos idempotentes del mismo pago y distinguirlos de uno nuevo.

## Lo que está bien

- Cuatro jobs de seguridad separados y política D-09 explícita; no se usa `continue-on-error` para neutralizar sus gates en Actions.
- Pinning de acciones y ejecutables, token de lectura, checkout sin credenciales persistidas y sin interpolación de entrada de PR en shell.
- Fixtures Semgrep positivos y negativos útiles; el gate existente descubre tres coincidencias reales y conserva su fallo.
- Triage SQL sustentado en código, hallazgo root visible, conteos de Trivy respaldados por inventarios y pendientes rotulados con honestidad.
- No se alteraron reglas de negocio, migraciones ni contratos desde R5. No se confunde ausencia de hallazgos de scanner con certificación de seguridad de la aplicación.

## Condiciones para aprobar

1. Corregir H-01 y demostrar que los fallos de herramientas, SBOM/E2E y DAST solicitado impiden una salida local verde; demostrar paridad del corte SBOM con CI.
2. Corregir H-02 con excepción por ruta y valor y prueba negativa fuera de ruta, o aportar aceptación explícita del usuario de ese MEDIO con alcance/plazo. No consta esa aceptación ahora.
3. Mantener H-03 abierto operativamente hasta decidir el triage SQL y ejecutar Ola 3: SBOM y su corte, DAST final tras R6/R7, IDs ZAP efectivos, controles negativos de los cuatro gates y evidencias completas. Actions permanece NO EJECUTADO mientras no haya push autorizado; no se exige vulnerar esa restricción para cerrar esta ronda.
4. Someter las correcciones R5 a nueva auditoría. Los hallazgos preexistentes deben remitirse a un ciclo de remediación propio: H-04…H-07 impiden una aprobación global de seguridad. H-08 necesita corrección o justificación aceptada; no se exige incluir esos fixes dentro del diff R5.

No se concede APROBADO por la presencia del YAML ni por los resultados del Carpintero. Se conserva la independencia y se entrega evidencia estática suficiente para corregir el alcance autorizado, con ejecución independiente pendiente por restricciones del entorno.

## Ronda 2 · Fase E de R5

**Fecha:** 2026-11-27 · **Veredicto:** **RECHAZADO** · **Hallazgos nuevos en R5:** 1 ALTO, 3 MEDIO.

La excepción de Gitleaks por ruta y valor corrige H-02. El script ya propaga los fallos de SBOM y e2e y distingue la omisión solicitada del DAST abortado. H-01 queda parcialmente corregido por una salida ambigua del ayudante ZAP. El nuevo paso de Gitleaks en CI puede subir el árbol sin redactar cuando falla el escaneo. El DAST autenticado contra el núcleo permanece **PENDIENTE (Ola 3)**.

### Alcance y contexto leído

- `AGENTS.md` (§0, §2, §4 y §5), `CLAUDE.md` (§4, §6 y §8), `README.md`, `PRODUCT.md`, `DESIGN.md`, `docs/arquitectura.md` y los contratos `docs/contrato-api.md` y `docs/contrato-simuladores.md`. Consulté el Plan de certificación y la especificación OpenAPI de `Documentos/` para CP-ISO-02, CP-ISO-05, CP-ISO-08, CP-SEG-05, registro, login y controles por endpoint.
- Plan de Sesión 3, D-09 y R5, decisiones U-17/U-22, cierre del Líder E-1…E-11, entrega del Carpintero incluida la Fase E, mi informe de ronda 1 y evidencia archivada en `docs/auditorías/2026-11-26-s3-evidencias/devsecops/ronda2/`. U-22 restablece la auditoría externa. El informe de Auditor-Claude quedó fuera de la lectura.
- Revisé el árbol de trabajo contra `6a2a7c9` y la ronda 1. Abrí ambos workflows, Dependabot, el script, la configuración de Gitleaks, las reglas y fixtures Semgrep, los tres archivos de `.zap/` y el Dockerfile de simuladores. Contrasté con Compose, e2e, el controlador de identidad y los tests invocados en CI. Los 11 archivos principales del paquete coinciden por SHA-256 entre el repo y el snapshot. Los hallazgos de otros paquetes quedan en el alcance de su propia auditoría.

### Evidencia propia y límites

| Comando o comprobación | Resultado observado |
|---|---|
| `docker version --format '{{.Server.Version}}'` | Exit **1**, permiso denegado en `npipe:////./pipe/dockerDesktopLinuxEngine`. |
| `docker compose -p ahorra-devsecops -f docker-compose.yml -f .zap/compose-dast-windows.yml config --quiet` | Exit **0**. Validación de la configuración, sin arranque. |
| `..\herramientas\actionlint-1.7.12\actionlint.exe -no-color` | Exit **0** en el snapshot. ShellCheck propio **NO EJECUTADO**, sin binario en PATH. |
| `bash --noprofile --norc -n scripts/devsecops_local.sh` | **NO EJECUTADO**. Git Bash abortó al inicializarse con `CreateFileMapping`, Win32 error 5. El script completo tampoco se ejecutó. |
| `python -I -B -` con el ayudante cargado en memoria y dobles de ZAP | Cobertura cruzada, exit **0** con ambos GET de la sesión demo en 401. Error HTTP 503 del Replacer, exit **1** con traceback del ayudante. Sin red, servicios ni archivos de prueba escritos. |
| `Get-FileHash`, lectura de SARIF/JSON, conteo de anotaciones Semgrep y `git -c core.quotepath=false status --porcelain --ignored -- <carpeta de evidencias>` | Coinciden los hashes de Gitleaks, las reglas y el fixture Semgrep, el ayudante ZAP y el TSV con sus registros de validación. Los dos SARIF Gitleaks tienen cero resultados. Conté 77 anotaciones Semgrep. Los diez hashes de renombrado registrados coinciden y no aparecen archivos ignorados en la carpeta DevSecOps. |

**NO EJECUTADO por Codex:** los contenedores de Gitleaks (`git`, `dir` y control negativo), Semgrep, Trivy y ZAP, por falta de acceso al motor y de ejecutables nativos de esos escáneres. **NO EJECUTADO en esta ronda de auditoría:** Maven/SBOM, e2e real, DAST contra el núcleo, construcción de imágenes, prueba de UID en ejecución y GitHub Actions, por alcance. Confianza reducida sobre resultados de integración y escaneos en vivo. Los hallazgos se sustentan en código, fuentes primarias y, para H-10/H-11, pruebas propias en memoria.

### Estado de los hallazgos previos y de E-1…E-11

| Corrección | Estado y evidencia |
|---|---|
| **E-1 / H-01** | **Parcial.** `scripts/devsecops_local.sh:95-137` separa hallazgos y fallos operativos. `:203-216` genera los dos SBOM y aplica el mismo filtro CRITICAL con arreglo que CI (`.github/workflows/devsecops.yml:140-145`). `:220-237` cuenta como operativo un DAST solicitado que no pudo arrancar y rotula `OMITIDO` cuando se pide. `:266-272` contabiliza e2e como requisito. La evidencia archivada `e1-politica-corte-pruebas.txt:16-251` registra once casos con dobles, incluidos SBOM con salidas 1/2, ambos contadores y puerto ocupado. La salida operativa del ayudante todavía puede contarse como hallazgo, ver H-11. |
| **E-2 / H-02** | **Cerrado para la excepción.** `.gitleaks.toml:28-46` y `:55-68` fijan la regla `generic-api-key`, rutas ancladas, valores exactos y vencimiento 2026-12-20. `e2-gitleaks-sintetico.txt:27-103` registra 16 detecciones con reglas por defecto en ambos modos, 8 con la configuración actual y 8 en `git` frente a 4 en `dir` al quitar `targetRules`. Los casos detectados incluyen secretos nuevos en rutas permitidas y valores conocidos fuera de ruta. Constaté el comportamiento también en el código de v8.30.1, como se detalla abajo. |
| **E-2 / Árbol** | `scripts/devsecops_local.sh:172-191` añade el corte `dir` al historial. `arbol-publicable.log.txt:1`, `gitleaks-arbol.log.txt:1-2` y `resumen.txt:9-11` registran 635 archivos, unos 6,98 MB y exit 0. Es la copia del contenido de trabajo de archivos versionados y nuevos sin ignorar. El script toma la lista del índice y los bytes del disco, por lo que un archivo con cambios preparados y cambios de trabajo diferentes puede tener otra versión al confirmar. `gitleaks.log.txt:1-3` declara cinco commits escaneados y cero detecciones. El snapshot tiene siete commits alcanzables. El código de Gitleaks usa `git log --full-history --all` por defecto, con filtros de diff. La cifra archivada describe los commits reportados por la herramienta. En CI el nuevo escaneo del checkout tiene el bloqueante H-09. |
| **E-3 / Evidencias** | **Corregido el formato.** `scripts/devsecops_local.sh:98,120-125` usa `.log.txt` y excluye de la copia local el árbol temporal. El inventario y los hashes en `e3-renombrado-sha256.txt:2-23` respaldan diez pares. El cierre menciona once en `2026-11-26-s3-devsecops-cierre.md:113-117`. La carpeta revisada contiene cero archivos con sufijo `.log` y Git muestra los `.log.txt` como publicables. La integridad del archivado en corridas repetidas queda abierta en H-12. |
| **E-4 / E-6** | **Cobertura ampliada.** `.semgrep/ahorra.yml` y `.semgrep/tests/ahorra.java` cubren retornos, parámetros y records de dinero, composición SQL, PII en distintos estilos de log y CORS con comodines. Conté 48 positivos y 29 negativos. Por regla, R-01 17/12, SQL 10/8, PII 12/4 y CORS 9/5. El archivo `e4-semgrep-reglas.txt:3-26,83-95` registra 4/4 reglas en verde y las tres mutaciones en rojo. `semgrep-corte.log.txt:19` registra 3 reglas ERROR sobre 177 archivos y 0 detecciones. El escaneo de registro archivado tiene un hallazgo anterior al ajuste del workflow. `postfix-github.txt:1-8` registra la reejecución focalizada con 0 hallazgos. La cobertura es sintáctica e intraarchivo. Sigue documentado el límite de anotaciones CORS de clase que conviven con otra anotación con argumentos. |
| **E-5 / H-03** | El diseño incorpora e2e por el proxy, registro/KYC/login sintéticos y Bearer mediante Replacer (`.github/workflows/devsecops.yml:204-218`, `.zap/dast_api.py:114-141,210-238`). El TSV mantiene 10062 en FAIL y su valor para R-02 como **PENDIENTE (Ola 3)** (`.zap/reglas.tsv:25`). Con hashes coincidentes, `e5-dast-api-validacion.txt:1-39` documenta ZAP 2.17.0 contra una API falsa. Caso limpio exit 0, caso PAN sintético con alerta 10062 exit 1, objetivo caído o clave ausente exit 3. `e5-reglas-tsv-parser-zap.txt:1-2` registra 29 entradas y 10062 en FAIL. Falta corregir H-10/H-11 y ejecutar contra el núcleo en Ola 3. |
| **E-7 / E-8** | **Verificados en código.** `.github/workflows/ci.yml:134-146` selecciona las dos pruebas de IA y exige ambos JSON no vacíos. Sus productores están en `backend/src/test/java/ve/impulsatech/ahorramas/perfilia/adaptador/salida/externos/EvaluacionLlmVivoTest.java:84` y `backend/src/test/java/ve/impulsatech/ahorramas/perfilia/evaluacion/EvaluacionGuardrailSalidaTest.java:103`. Los alcances de CI y local incluyen tablero, scripts y ZAP con los paquetes JS y Python (`devsecops.yml:59-64`, `scripts/devsecops_local.sh:163-168`). Dart y JS embebido en HTML están declarados como límites. |
| **E-9 / E-10 / E-11** | **Implementados en configuración.** Trivy reporta y corta por CRITICAL corregible en ambas imágenes (`.github/workflows/devsecops.yml:178-190`, `scripts/devsecops_local.sh:258-265`). Dependabot incorpora Compose (`.github/dependabot.yml:34-38`). El riesgo del PostgreSQL embebido tiene vencimiento en la entrega (`2026-11-26-s3-devsecops-cambios.md:481-487`). La entrega de JAR y SHA-256 se limita a push a main, tras los cuatro jobs de CI (`.github/workflows/ci.yml:161-190`). El Dockerfile de simuladores crea un usuario de sistema y lo activa antes del ENTRYPOINT (`mocks/simuladores/Dockerfile:13-17`). El JSON Trivy archivado no contiene DS-0002. El arranque y UID efectivo quedan pendientes de Ola 3. |

En Gitleaks v8.30.1, el recorrido de archivos consulta `shouldSkipPath` antes de abrir el archivo. Esa función mira las rutas de las excepciones globales sin evaluar la conjunción. La traducción de configuración incorpora los bloques con `targetRules` a las excepciones de la regla correspondiente. El detector evalúa después ruta y regex sobre el hallazgo. Esto explica la diferencia reproducida por el Carpintero. [Recorrido de archivos](https://github.com/gitleaks/gitleaks/blob/v8.30.1/sources/files.go#L114-L128), [filtro de rutas](https://github.com/gitleaks/gitleaks/blob/v8.30.1/sources/common.go#L33-L49), [carga de reglas](https://github.com/gitleaks/gitleaks/blob/v8.30.1/config/config.go#L220-L228), [evaluación por hallazgo](https://github.com/gitleaks/gitleaks/blob/v8.30.1/detect/detect.go#L761-L802), [opciones Git por defecto](https://github.com/gitleaks/gitleaks/blob/v8.30.1/sources/git.go#L66-L88).

### Hallazgos nuevos

| ID | Severidad | Evidencia principal | Estado |
|---|---|---|---|
| H-09 | **ALTO** | `.github/workflows/devsecops.yml:95-110` | El artefacto del detector puede contener una copia del árbol sin redactar si falla el escaneo. |
| H-10 | **MEDIO** | `.zap/dast_api.py:259-278` | Los 200 del e2e pueden acreditar rutas que responden 401 con la sesión de demo. |
| H-11 | **MEDIO** | `.zap/dast_api.py:207-238,282-283`, `scripts/devsecops_local.sh:101-109,266-270` | Excepciones operativas del ayudante salen como hallazgos. Es la parte abierta de H-01. |
| H-12 | **MEDIO** | `scripts/devsecops_local.sh:79-87,116-137,203-222` | El archivado puede reutilizar resultados anteriores o anunciar una copia fallida como exitosa. |

**H-09 · El trabajo de secretos puede publicar archivos originales.** Viola CP-ISO-02 y el requisito de redactar el artefacto. El paso copia los archivos versionados en `target/devsecops/arbol`. Si `gitleaks dir` devuelve código distinto de cero, Bash se detiene antes de `rm -rf`. El paso siguiente usa `if: always()` y sube todo `target/devsecops/` durante 90 días. `--redact` actúa sobre el SARIF. Un archivo ordinario que el escáner detecte solamente en el árbol podría quedar dentro del artefacto. Verificado por flujo de código y semántica documentada. La publicación real queda **NO EJECUTADA**. Mover la copia fuera del directorio de evidencia, garantizar su limpieza y limitar la subida a los SARIF explícitos. Prueba sugerida con un hallazgo sintético exclusivo de `dir` y otra con fallo de herramienta. Comprobar que el job queda rojo y el artefacto contiene exclusivamente los SARIF. [Shell predeterminado en Actions](https://docs.github.com/en/actions/reference/workflows-and-actions/workflow-syntax#defaultsrun.shell), [función always](https://docs.github.com/en/actions/reference/workflows-and-actions/expressions#always), [subida de directorios](https://github.com/actions/upload-artifact/blob/cf430e030ddbb5b0abf93d22962f4752f3646cd9/README.md#upload-an-entire-directory).

**H-10 · La cobertura de autenticación debe comprobarse por ruta.** U-17/E-5 pide acreditar el análisis de consolidado y tarjetas con autenticación. La expresión de cobertura acepta cualquier 200 del historial y el segundo contador se satisface con un 200 en cualquier ruta de API marcada como petición de ZAP. En el doble, e2e aportó 200 en las dos rutas, la sesión demo obtuvo 401 en ambas y 200 en `/me`. El ayudante marcó ambas rutas cubiertas y devolvió 0. Exigir para cada ruta un GET 200 de las peticiones realizadas por ZAP en la sesión actual. Prueba sugerida con exactamente este historial mixto, que debe devolver 3, y un control positivo con 200 de la sesión demo en ambas.

**H-11 · El ayudante no reserva el 1 para alertas FAIL.** El ayudante documenta 0/1/3 y el script local interpreta 1 como hallazgo. El manejo de excepciones de `sesion_demo` deja fuera las llamadas de versión, Replacer, `accessUrl`, exportación y lectura de reglas. Un fallo HTTP 503 inyectado en `addRule` produjo traceback y exit 1 del ayudante. El script lo clasificaría como `HALLAZGO` y terminaría en 1 si el resto pasa. La clasificación del script se verificó en código. Capturar fallos esperables de API, parseo y E/S en el punto de entrada, emitir 3 con mensaje redactado y quitar la regla del Replacer aun si falla una petición. Pruebas sugeridas con 503, timeout y exportación fallida. Cada caso operativo debe producir 3 en Python y 2 en el script. Conservar 1 para el caso sintético con 10062 en FAIL.

**H-12 · La carpeta de evidencias se reutiliza entre corridas.** Afecta la trazabilidad de E-3 y `CLAUDE.md` §4.8. `mkdir -p` reutiliza `target/devsecops` y `terminar` copia todos los reportes por extensión. Una corrida completa seguida de `--sin-dast --sin-maven --archivar-en <carpeta>` puede adjuntar el ZAP/SBOM previo junto a un resumen que indica OMITIDO. Además, los códigos de `mkdir`, `find` y `cp` del archivado no alimentan el contador operativo y el mensaje de copia se imprime de todos modos. Comportamiento inferido del código, **NO EJECUTADO**. Usar una carpeta de resultados por corrida, publicar únicamente los archivos de esa corrida y contabilizar errores de archivado solicitado. Prueba sugerida con reportes de una corrida previa y un destino inaccesible. Verificar que no se copien archivos viejos y que el segundo caso salga 2.

### Invariantes confirmadas y condiciones de cierre

- Los workflows limitan el token a `contents: read`, desactivan la persistencia del checkout y fijan cada acción por SHA. Las imágenes de las herramientas están fijadas por tag y digest y CycloneDX por versión (`.github/workflows/devsecops.yml:26-39`, `scripts/devsecops_local.sh:36-41`). Revisé todos los `run:`. Las expresiones de Actions aparecen en concurrencia o parámetros de artefactos. El socket Docker que monta Trivy concede al contenedor acceso al motor. Las bases de aplicación y reglas de registro remotas mantienen la limitación de reproducibilidad ya documentada.
- No identifiqué secretos reales nuevos en el diff de R5 revisado. Las excepciones son para valores públicos de demo/pruebas. Su rechazo en arranques fuera de esos perfiles pertenece a R6. La ejecución de DAST genera su clave efímera y las credenciales de usuario de la corrida. La redacción archivada se verificó sobre los archivos del ayudante en la prueba sintética. La entrega aún menciona `::add-mask::` en `2026-11-26-s3-devsecops-cambios.md:413-414`. En el workflow vigente la clave se crea con `umask 077` en el directorio temporal del runner (`.github/workflows/devsecops.yml:191-196)).
- Cerrar H-09 antes de habilitar la subida de artefactos de este job. Reauditar los cambios y las pruebas de H-10, H-11 y H-12. En Ola 3 quedan SBOM y su corte, Trivy de imágenes construidas, UID de simuladores, e2e por ZAP y DAST real con 200 autenticado en ambos GET, URLs y triage. Ejecutar Actions cuando se autorice y conservar la evidencia de los cortes. H-04…H-08 conservan su historial fuera del alcance de R5.

## Ronda 3 · Fase E de R5

**Fecha:** 2026-11-27 · **Veredicto:** **APROBADO CON OBSERVACIONES** para el alcance de esta ronda, conforme a U-28. H-09, el bloqueante de la ronda 2, queda cerrado. Los riesgos residuales BAJO/MEDIO quedan para R8. No se identificó un CRÍTICO nuevo que mueva dinero. El cierre global de R5 sigue sujeto a la evidencia de Ola 3 y el corte SAST sigue rojo por U-26b.

### Alcance y contexto leído

- Revisé los seis archivos de E-12…E-19 en `snap-devsecops-r3-codex`, su diff contra `snap-devsecops-r2-codex`, el evento `AporteRegistrado`, el oyente y la aplicación y persistencia de puntos. Los seis archivos y `OyentesPuntos.java` coinciden por SHA-256 con el árbol principal al momento de la comparación. E-17 pertenece a la corrección Java de U-26.
- Consulté `AGENTS.md`, `CLAUDE.md`, `README.md`, `PRODUCT.md`, `DESIGN.md`, `docs/arquitectura.md`, `docs/contrato-api.md`, `docs/contrato-simuladores.md`, el Plan de certificación (CP-ISO-01, -02, -05, -08) y la especificación OpenAPI (Bearer, consolidado y tarjetas). El plan de entrega es `2026-11-26-s3-plan.md` (D-09 y R5).
- Leí el cierre del Líder §10, U-26, U-26b, U-28, mi ronda 2, la entrega «Ronda 3 (Fase E)» y los registros de `2026-11-26-s3-evidencias/devsecops/ronda3/`. La auditoría de Claude queda fuera de la lectura.

### Evidencia propia y evidencia archivada

| Comprobación propia | Resultado observado |
|---|---|
| `../herramientas/actionlint-1.7.12/actionlint.exe -no-color` en el snapshot | Exit **0**, sin diagnósticos. |
| `python -I -B -` con el ayudante cargado en memoria, ZAP simulado y reportes en memoria | Mismos GET con e2e 200 y ZAP 401, exit **3**. Solo una ruta con 200 nuevo, **3**. Ambas con 200 nuevo, **0**. Alerta 10062 en FAIL con cobertura, **1**. HTTP 503 al instalar Replacer, timeout y error de exportación, **3**. El Replacer se retiró en timeout y error de exportación. La clave sintética quedó fuera de la salida y los reportes simulados. Las dos sondas residuales se detallan abajo. El arnés terminó en **0** con sus nueve aserciones de resultado satisfechas. |
| `Get-FileHash -Algorithm SHA256`, `git diff --no-index --numstat` y lectura de JSON/SARIF | Las seis huellas de R3 coinciden con la entrega §R3.4. Leí un hallazgo y cero errores en el JSON Semgrep de `corrida-local-2`, y cero resultados en cada SARIF Gitleaks. Inventario de R3, 54 archivos sin sufijo `.log`. |
| `docker version --format '{{.Server.Version}}'` | Exit **1**, acceso denegado a `npipe:////./pipe/dockerDesktopLinuxEngine`. |
| `bash --noprofile --norc -n scripts/devsecops_local.sh` | **NO EJECUTADO**. Bash falló al inicializarse con `CreateFileMapping`, Win32 error 5. |

**Evidencia del Carpintero, revisada:** `e12-artefacto-gitleaks.txt` registra 4/4 con doble de Docker, incluido el control negativo que reproduce H-09 en R2. `e13-e14-dast-api.txt` registra siete escenarios por versión. `e15-e18-script.txt` registra 10/10 y `e1-regresion-politica-corte.txt` 11/11. `e16-e19-semgrep.txt` registra 4/4 reglas con 109 anotaciones y controles negativos que fallan al quitar las ramas B y C o marcar A18 como `ok:`. `e19-reglas-tsv-parser-zap.txt` registra 29 reglas, 10062 en FAIL y 10098 en WARN. El resumen de `corrida-local-2` registra exit **1** por Semgrep, cero fallos operativos, Gitleaks git/dir y Trivy filesystem en **0**, y SBOM/DAST omitidos a pedido. La primera corrida conserva los fallos operativos de Trivy por timeout.

**NO EJECUTADO por Codex:** contenedores de Semgrep, Gitleaks, Trivy y ZAP, script local completo y arneses Bash, por las restricciones de ejecución indicadas. Maven, Flutter, e2e, SBOM, imágenes, DAST contra el núcleo y Actions quedan fuera de la ejecución propia de esta ronda. La confianza en la integración real es reducida. No utilicé 8080, 8090 ni `backend/data`.

### Estado de H-09…H-12

| ID | Estado | Evidencia y riesgo residual |
|---|---|---|
| H-09 / E-12 | **Cerrado (ALTO)** | `.github/workflows/devsecops.yml:88-114`. El árbol se crea en `$RUNNER_TEMP`, se monta de solo lectura y se elimina con `trap … EXIT`. Su paso corre aunque falle el historial. Los dos escaneos usan `--redact` y la subida con `always()` selecciona solo `target/devsecops/*.sarif`. El flujo queda verificado en código y por el arnés archivado. La publicación real queda para Ola 3. |
| H-10 / E-13 | **Cerrado para el flujo de CI y local con ZAP nuevo** | `.zap/dast_api.py:158-171,213-224,296-317`. Cada ruta exige su propio GET 200 de tipo 15 y el tráfico proxy se reporta como dato informativo. Verifiqué el caso mixto y el de una sola ruta con 200. Queda la observación BAJA H-14 si se reutiliza el demonio. |
| H-11 / E-14 | **Corregido para los fallos previstos, residual BAJO** | `.zap/dast_api.py:198-210,247-265,283-284` y `scripts/devsecops_local.sh:102-116,179-184,322-323`. HTTP, timeout y errores de exportación cubiertos devuelven 3. El script clasifica 3 como operativo (exit 2) y 1 como hallazgo. Una respuesta de alertas con JSON válido de tipo lista (`[]`) reproduce `AttributeError` sin capturar y termina en exit 1 por la vía del intérprete. Residual de clasificación bajo U-28. Validar la forma de la respuesta y el campo `alerts` antes del triage. Prueba propuesta con lista y objeto sin `alerts`, ambos con salida 3. |
| H-12 / E-15 | **Parcialmente cerrado, residual MEDIO** | `scripts/devsecops_local.sh:80-93,142-177`. Las pruebas archivadas confirman la limpieza normal, rechazo de destino con resumen y exit 2 sin anuncio ante destino inaccesible. Verifiqué en código que el estado de `rm -rf` inicial y el de `find` en la sustitución de proceso quedan sin comprobar. Si `find` falla tras enumerar parte de los archivos, `err` puede seguir en cero y anunciar copia completa. Un archivado interrumpido también puede dejar reportes sin `resumen.txt` que el destino acepta en un reintento. Registrar este residual de trazabilidad en R8 según U-28. Comprobar la limpieza y el inventario, y publicar el archivo de la corrida mediante un destino temporal y renombrado tras verificarlo. Pruebas propuestas con `find` parcial y reintento sobre un destino que contiene un SBOM viejo sin resumen. |

### Observaciones y controles confirmados

- **H-13 · BAJO, Java preexistente, U-26b.** `backend/src/main/java/ve/impulsatech/ahorramas/puntos/adaptador/entrada/eventos/OyentesPuntos.java:34-36` es un verdadero positivo de R-01 (`CLAUDE.md` §4.2 y §4.9). El literal `100.0` convierte el multiplicador entero ×100 en `double`, y la concatenación escribe, por ejemplo, `x1.25` para 125. La cantidad acreditada viene de `e.bonoRacha()`. La descripción se guarda en el ledger por `ServicioPuntos.java:64-72` y `PersistenciaPuntosJdbc.java:80`. El impacto es textual y el corte SAST debe seguir señalándolo hasta la corrección Java de U-26b. Usar cociente y resto enteros y formato es-VE. Probar un multiplicador 125 con el texto `x1,25` y los mismos puntos y clave de origen.
- **H-14 · BAJO, cobertura con un demonio reutilizado.** Por `.zap/dast_api.py:158-171,213-224,254-259,277-298`, el tipo 15 se lee de todo el historial. En mi doble, dos 200 de un uso anterior y los 401 de las rutas exigidas en el uso actual dieron exit 0. CI y el script local crean un contenedor nuevo (`.github/workflows/devsecops.yml:195-200`, `scripts/devsecops_local.sh:291-294`). Registrar en R8 conforme a U-28. Para el uso repetido, acotar por IDs de mensajes de la ejecución actual y probar historial anterior con 200 más ejecución actual con 401 (exit 3).
- **E-16 y E-19.** Confirmé las ramas por sufijo de destino y por operando en `.semgrep/ahorra.yml:69-110` y los fixtures positivos de división decimal, negativos enteros y `Math.multiplyExact` en `.semgrep/tests/ahorra.java:60-108`. Los alcances heurísticos se declaran en `.semgrep/ahorra.yml:11-18`. El comentario de 10098 se actualiza y el umbral permanece WARN hasta validación de Ola 3.
- **E-18.** La clave efímera se redacta en logs del demonio y en el diagnóstico de CI, y se comprueba antes de archivar o subir (`scripts/devsecops_local.sh:123-139,164-167,312-327`, `.github/workflows/devsecops.yml:195-207,223-248`). El arnés archivado comprueba la redacción y retirada de un archivo sembrado. **Observación BAJA** por código, ya que un error de lectura de `grep` puede interpretarse como cero coincidencias y el borrado de archivos detectados puede fallar sin detener el archivado o la subida. Verificar los códigos de búsqueda y de borrado antes de publicar. Probar error de lectura y eliminación fallida con una clave sintética.
- **Configuración.** Las cuatro imágenes de DevSecOps coinciden por tag y digest en CI y local. Actionlint tiene digest en local, CycloneDX versión exacta y las acciones SHA completo. Ambos workflows declaran `contents: read`, desactivan la persistencia de credenciales del checkout y los bloques `run:` carecen de interpolación `${{ }}`. Trivy de imágenes usa el socket Docker del runner, con acceso al motor.

### Condiciones para el cierre global

Ola 3 debe aportar el corte SAST verde tras U-26b, los SBOM y su corte, Trivy de imágenes y UID de simuladores, e2e por ZAP y DAST real con 200 de la sesión actual en las dos rutas, y la ejecución de Actions con el artefacto Gitleaks en caso de hallazgo sintético. Registrar el resultado real de cada control y las observaciones residuales en R8 según U-28. El veredicto de esta ronda se limita al diff revisado.
