# 2026-11-26-s3-seg · Auditoría interna (Auditor-Claude) — Paquete Seguridad en código (R6, R7)

| Campo | Valor |
|---|---|
| Tema | R6 (TLS opt-in, secretos con fallo rápido, prueba "sin PAN") y R7 (CORS por lista de orígenes, `/error` sin detalles) |
| Fecha | 2026-11-26 |
| Auditor | Auditor-Claude (subagente Claude 3), independiente del Carpintero |
| Paquete | `2026-11-26-s3-plan.md` §6 R6/R7 · `2026-11-26-s3-decisiones.md` · `2026-11-26-s3-seg-cambios.md` |
| Independencia | No leí `2026-11-26-s3-seg-auditoria-codex.md` (en el momento de auditar ni siquiera existía) |
| **Veredicto vigente (ronda 4 final, 2026-11-27)** | **APROBADO CON OBSERVACIONES** sobre la versión con la adenda R4.8 (ventanas ancladas): C-16…C-20 cerrados con evidencia propia (suite 254/0/0/1, 27/27 en la sonda de PAN en guarda y barrido, 0 % de falsos positivos en las referencias del simulador, mutantes muertos, E2E 34/34, llaves degeneradas con exit 1, `local,tls` y `docker`). Pendientes: R4-02 BAJO (residual de formatos no convencionales mal declarado) y R4-03…R4-06 INFO, a R8 (U-27). La versión sin adenda tenía un MEDIO (R4-01, 28 % de referencias legítimas ocultadas en ledgers inmutables), que la adenda cierra. Ver "Ronda 4 (final)" al final. |
| Veredicto ronda 3 (histórico) | **RECHAZADO** por R3-01 (ALTO): un PAN agrupado contiguo a otro grupo de dígitos (p. ej. PAN + `12/29`, `TDC-0902-<PAN>`) escapa a la vez a `DetectorPan` y al barrido; reproducido de punta a punta (queda en `ref_tarjeta_emisor` y en `titular_confirmado`, y la API lo devuelve). C-12…C-16 cierran lo que pidió el cierre (suite 228/0/0/1, 7 mutantes muertos, E2E 34/34). Además R3-02 (MEDIO, llaves degeneradas). Ver "Ronda 3" al final. |
| Veredicto ronda 2 (histórico) | **APROBADO CON OBSERVACIONES.** E-1…E-6 cierran C-01…C-06 con evidencia ejecutada por mí (suite 193/0/0/1, 11 mutantes muertos uno por uno, 13 arranques reales del JAR, E2E 34/34, `local,tls` y `docker`). Quedan solo BAJO/INFO (R2-01…R2-06). Ver "Ronda 2" al final. Estado del ciclo: lo fija el Líder con la auditoría de Codex (U-22). |
| Veredicto ronda 1 (histórico) | **RECHAZADO** (formal, según AGENTS.md §3). **No hay bloqueantes CRÍTICO/ALTO.** Hay un único motivo: H-01 (MEDIO, dentro del alcance) no tiene plan de cierre. El paquete pasa a **APROBADO CON OBSERVACIONES** en cuanto H-01 tenga un fix verificado o una justificación aceptada por el usuario. H-02 (MEDIO) es preexistente y está fuera del alcance: se registra, pero no condiciona este veredicto (ver detalle). |
| Confianza | Alta. La suite, el arranque y las pruebas de red se ejecutaron de verdad en una copia aislada. `docker compose` y el tablero en el navegador quedan `NO EJECUTADO` (motivo más abajo). |

---

## 1 · Alcance revisado

Snapshot aislado: `…\scratchpad\snap-seg-auditor-claude\`. Con `cmp`, los 8 archivos del alcance son **idénticos** a `C:\dev\Fintech`
(`application.yml`, `application-test.yml`, `SeguridadConfig.java`, `ValidadorSecretos.java`, `CorsYErroresIntegracionTest.java`,
`SinPanIntegracionTest.java`, `ConfiguracionSeguraTest.java`, `tablero-kpis/README.md`). `scripts/generar_certificado_dev.sh` también es idéntico (mismo tamaño y fecha).

- **Diff real revisado:** `git diff` de `application.yml`, `application-test.yml`, `SeguridadConfig.java` y `tablero-kpis/README.md`. Los archivos nuevos se leyeron completos: `ValidadorSecretos.java`, las 3 pruebas y el script.
- **Vecinos abiertos:** `ServicioTokens.java:56-58`, `ServicioCifrado.java:31-36,82-83`, `ManejadorErrores.java` (completo), `BaseDatosEmbebidaConfig.java`,
  `DemoController.java:18-45`, `OyentesBackoffice.java:40-55`, `BackofficeController` (métodos HTTP), `CasosDeUsoPagos.VistaTarjeta`,
  `SistemasExternosFalsos.java:56-58,207-208`, `PruebaIntegracion.java`, `V4__pagos.sql:18-31`, `V3__consolidacion.sql:72`, `docker-compose.yml`,
  `backend/Dockerfile`, `.gitignore`, `tablero-kpis/tablero.js:315-326`, `scripts/prueba_e2e.py:77-79`.
- **Fuera de alcance (no auditado):** el paquete IA (`perfilia`, simulador LLM, V11, `fake_api.dart`, `contrato-api.md`), DevSecOps (`.github/`, `.semgrep/`, `.zap/`,
  `.gitleaks.toml`, `devsecops_local.sh`) y el cambio de `.gitignore` (ignora `CLAUDE.md`/`AGENTS.md`). Ese cambio ya estaba en el estado inicial del repositorio, no pertenece a este paquete y el Carpintero declara no haberlo tocado.
  El paquete IA en edición **no** rompió la compilación del snapshot: la suite compiló y pasó completa.

## 2 · Contexto leído (Paso 0)

`CLAUDE.md` (completo), `AGENTS.md` (completo), `README.md`, `PRODUCT.md`, `DESIGN.md` (frontmatter, principios, componentes y Do/Don't; es de UI, poco
relevante aquí), `docs/arquitectura.md` (completo), `docs/contrato-api.md` (convenciones, errores, §8 demo, §9 backoffice, `GET /tarjetas`),
`docs/contrato-simuladores.md` (convenciones, tarjetas, mTLS simulado), plan §3 (E-07…E-14), §4, §5 (D-10, D-11) y §6 R6/R7, decisiones U-01…U-09
y `-seg-cambios.md` (completo). Evidencias del Carpintero en `2026-11-26-s3-evidencias/tls/` (5 archivos). Metadatos de configuración de
Spring Boot 4.1.2 extraídos de `~/.m2` (`spring-boot-web-server-4.1.2.jar` y `spring-boot-autoconfigure-4.1.2.jar`). No consulté `Documentos/` (no hacía
falta para este alcance). Todos los archivos se pudieron leer.

## 3 · Evidencia ejecutada (comando → resultado real)

Puertos alternativos: núcleo 18080/18443, simulador 18090 y PostgreSQL embebido 18432/18433/18434, con datos en `scratchpad\seg-aud-run\`. **Nunca se usó `backend/data/`.**
El 8090 del Carpintero siguió intacto (PID 73976).

| # | Comando | Resultado |
|---|---|---|
| 1 | `cd backend && ./mvnw -B test` (snapshot) | **127 pruebas, 0 fallos, 0 errores, 1 omitida** (`EvaluacionLlmVivoTest`). BUILD SUCCESS en 1 min 17 s. `ArquitecturaTest` 6/6, `Oe4ConciliacionIntegracionTest` 1/1, `ConfiguracionSeguraTest` 12/12, `CorsYErroresIntegracionTest` 4/4, `SinPanIntegracionTest` 3/3. Aparece el aviso de Surefire `kill self fork JVM … 30 seconds after System.exit(0)` (H-09). |
| 2 | Metadatos de Spring Boot 4.1.2 (`spring-configuration-metadata.json`) | `server.error.include-message` y las demás claves `server.error.*` están marcadas `deprecation.level = error`, `replacement = spring.web.error.*`, `since = 4.0.0`. `spring.web.error.include-message` pertenece a `ErrorProperties` y su valor por defecto es `never`. **D-1 verificada en la fuente.** |
| 3 | `./mvnw -B test -Dtest='CorsYErroresIntegracionTest#unErrorFueraDeManejadorErroresNoExponeElMensajeInterno' -Dspring.web.error.include-message=always` | **FALLA** como debe. El cuerpo trae `"message":"DETALLE-INTERNO jdbc:postgresql://bd-interna:5432 usuario=ahorramas"`. |
| 4 | Lo mismo con `-Dserver.error.include-message=always` | **Pasa**: la clave vieja se ignora. **D-1 verificada también por comportamiento**, y la prueba discrimina. |
| 5 | `./mvnw -B -q package -DskipTests` (núcleo y simuladores) | Se generan `nucleo-0.1.0-SNAPSHOT.jar` y `simuladores-0.1.0-SNAPSHOT.jar` |
| 6 | `java -jar nucleo.jar --spring.profiles.active=produccion`, sin variables `AHORRA_*` | exit 1, con "Arranque detenido … falta AHORRA_JWT_SECRETO … AHORRA_CLAVE_PII … AHORRA_CLAVE_INDICE … AHORRA_CLAVE_BOVEDA". **0 líneas** con `Hikari`, `Flyway`, `Tomcat started` o `EmbeddedPostgres`. |
| 7 | Perfil `prod` con las 4 llaves de desarrollo en las variables de entorno | exit 1 con los 4 mensajes "es una llave de DESARROLLO …". **0 apariciones de cada uno de los 4 valores en el log.** |
| 8 | Perfil `tls` solo (sin `local`), sin llaves | exit 1 con "falta AHORRA_…": el perfil `tls` no cuenta como perfil de desarrollo, que es lo correcto |
| 9 | Perfiles `prod,docker` con las llaves de desarrollo | El validador **no** detiene el arranque (sigue a Hikari). Es el riesgo que declaró el Carpintero (H-04). |
| 10 | Perfil `prod` (PowerShell) con las 4 llaves **de prueba** de `application-test.yml` | El validador **no** detiene el arranque (sigue a Hikari): H-03. *Nota:* en Git Bash esta misma prueba dio un falso "no es Base64": MSYS convierte como ruta el valor que empieza por `/`. Por eso se repitió en PowerShell. |
| 11 | `bash scripts/generar_certificado_dev.sh` con `AHORRA_TLS_DIR` en el scratchpad | PKCS12 con EC P-256 y SHA256withECDSA, 90 días, SAN `localhost`, `127.0.0.1` y `10.0.2.2`. La clave no se imprime. En NTFS los permisos quedan en 644 (`chmod` no tiene efecto, ya declarado) |
| 12 | Núcleo con perfiles `local,tls` (`--server.port=18443`) | `Tomcat started on port 18443 (https)` |
| 13 | `openssl s_client -tls1_3` / `-tls1_2` | `TLSv1.3 TLS_AES_256_GCM_SHA384` / `TLSv1.2 ECDHE-ECDSA-AES256-GCM-SHA384` |
| 14 | `-tls1_2 -cipher ECDHE-ECDSA-AES128-SHA256` y `ECDHE-ECDSA-AES256-SHA` (CBC) | Ambas rechazadas con `alert handshake failure` (40) |
| 15 | `-tls1_2 -cipher AES256-GCM-SHA384` (intercambio de claves RSA estático, sin PFS) | Rechazada (40) |
| 16 | `-tls1_2 -cipher ECDHE-ECDSA-CHACHA20-POLY1305` | Aceptada (AEAD) |
| 17 | `-tls1_1` y `-tls1` con `DEFAULT@SECLEVEL=0` | Ambas rechazadas con `tlsv1 alert protocol version` (70) |
| 18 | `-alpn h2,http/1.1` · renegociación · compresión | `ALPN protocol: h2` · `Secure Renegotiation IS supported` · `Compression: NONE` |
| 19 | `curl -k -D - https://localhost:18443/actuator/health` y `/api/v1/me` | 200 y 401. Ambas respuestas traen `Strict-Transport-Security: max-age=31536000 ; includeSubDomains`, además de `X-Frame-Options: DENY`, `X-Content-Type-Options: nosniff` y `Cache-Control: no-store` |
| 20 | `curl http://localhost:18443/…` (HTTP plano contra el puerto TLS) · ¿escucha 8080/18080? | 400 · no escucha nadie |
| 21 | `curl -k "https://…/api/v1/a;b/c"` (rechazo de `StrictHttpFirewall` → `/error`) | 400 `{"timestamp","status","error","path"}` **sin `message`**. Con la configuración vieja habría salido "The request was rejected because the URL contained a potentially malicious String". |
| 22 | Núcleo **sin `--spring.profiles.active`** (rige el perfil por defecto) en 18080 + simulador en 18090 | Arranca con "No active profile set, falling back to 1 default profile: local". Demo intacta. |
| 23 | Preflights CORS en 18080 (perfil `local`) | `http://localhost:8070` → 200 con ACAO exacto. `http://127.0.0.1:8070` con `authorization` → 200. `https://atacante.example`, `null`, `http://localhost:8070.atacante.example`, `http://localhost:8071`, `https://localhost:8070` → **403** sin ACAO. Cabecera `x-step-up` → 403. Método `TRACE` → 403. `/api/v1/me` desde el tablero → sin ACAO. Ninguna respuesta trae `Access-Control-Allow-Credentials`. Login real desde el tablero → 200 con ACAO. |
| 24 | `python -I scripts/prueba_e2e.py --nucleo http://localhost:18080 --simuladores http://localhost:18090` | **34 pasos `[OK ]`, "TODO OK"**, exit 0 |
| 25 | Núcleo con perfil `docker` y BD embebida desechable (18434) | Arranca (`profile is active: "docker"`). El preflight del tablero recibe 200 con ACAO. Un `POST /api/v1/demo/reloj/avanzar` *simple* (`text/plain`, sin preflight) desde `https://atacante.example` y desde `Origin: null` devuelve **403** y **el reloj no se mueve**: el `CorsFilter` frena la escritura cruzada antes de llegar al controlador (mejora real frente a `"*"`). |
| 26 | Apagado (`Stop-Process` del java y `pg_ctl stop -m fast` de cada directorio de datos mío) | 0 puertos míos escuchando, 0 `postgres.exe` con `seg-aud-run`, 0 `java.exe` del snapshot |
| — | `docker compose up --build` | **NO EJECUTADO.** `docker-compose.yml` fija los puertos 8080, 8090 y 5432; el 8090 lo usa el Carpintero y la mesa me pidió no usarlos. Lo sustituí por #25 (perfil `docker` sobre BD embebida). Sigue pendiente el criterio del plan R6, como ya declaró el Carpintero en D-4. |
| — | Tablero de KPIs en modo En vivo en un navegador real | **NO EJECUTADO** (no hay navegador en este entorno). Equivalente verificado: el preflight y el login con `Origin: http://localhost:8070` y las mismas cabeceras que usa `tablero.js:316,326` (#23 y #25). |
| — | `flutter analyze/test` y `mocks/simuladores ./mvnw test` | **NO EJECUTADO**: este paquete no toca la app ni los simuladores |

---

## 4 · Tabla de hallazgos

| ID | Sev. | Archivo:línea | Regla | Resumen |
|---|---|---|---|---|
| H-01 | **MEDIO** | `SinPanIntegracionTest.java:23,32-39,62-71`; `SistemasExternosFalsos.java:58`; `V4__pagos.sql:23` | R-02, CP-SEG-05, AGENTS §2 G | La prueba "sin PAN" discrimina solo en parte: el caso de la API es tautológico (ningún doble aporta un valor con forma de PAN), el chequeo de columnas es solo por nombre y no hay barrido del contenido guardado |
| H-02 | MEDIO (preexistente / fuera de alcance) | `application.yml:13-15`, `:73` | CLAUDE.md §4.10, CP-ISO-02 | La credencial de BD de desarrollo (`ahorramas/ahorramas`) y la huella mTLS `…-DEV-…` siguen como valor por defecto del perfil base: aplican también en `prod` |
| H-03 | BAJO | `ValidadorSecretos.java:49-53`; `application-test.yml:6-10` | §4.10, D-11 | Las llaves de prueba, también publicadas en Git, se aceptan en `prod` (verificado, #10) |
| H-04 | BAJO | `application.yml:10-11`; `ValidadorSecretos.java:75-76`; `ConfiguracionSeguraTest.java:165-166`; `backend/Dockerfile` (ENTRYPOINT) | §4.10, principio de valores seguros por defecto | Si se omite el perfil, rige `local` (llaves de desarrollo, demo, OTP expuesto), y `prod,docker` también se acepta. El validador no avisa de combinaciones de perfiles. La prueba de la línea 165 describe un escenario que no es el de la aplicación real. |
| H-05 | BAJO | `ValidadorSecretos.java:91,99,102` vs `ServicioTokens.java:57`, `ServicioCifrado.java:36,83` | Fallo rápido coherente | El validador hace `strip()` del valor y los consumidores no. Una llave con salto de línea final pasa el validador y falla después, ya abierta la BD. |
| H-06 | BAJO | `SeguridadConfig.java:87-89` | AGENTS §2 G | El rechazo de orígenes `*`/`null` no tiene prueba (ya declarado por el Carpintero) |
| H-07 | INFO | perfil `tls` (`application.yml:138-169`) | — | HSTS correcto, pero sin efecto real con un certificado autofirmado: el navegador lo ignora si hay errores de certificado (RFC 6797 §8.1) |
| H-08 | INFO (preexistente) | `/error` (Boot por defecto) | Contrato `{codigo,mensaje,detalles}` | El cuerpo de `/error` no sigue el formato de error del contrato: es `{timestamp,status,error,path}` |
| H-09 | INFO | suite del núcleo | — | Aviso de Surefire `kill self fork JVM` al final de la suite verde |
| H-10 | INFO | `generar_certificado_dev.sh:37-46` | — | `umask 077` se fija después de crear el `.p12` (luego se aplica `chmod 600`), y en NTFS nada de esto tiene efecto (verificado: 644) |

---

## 5 · Detalle por hallazgo

### H-01 · MEDIO · La prueba "sin PAN" no discrimina en todos sus casos
**Evidencia (verificado en código):**
- *Caso API* (`SinPanIntegracionTest.java:62-71`): `GET /api/v1/tarjetas` devuelve `VistaTarjeta` (`CasosDeUsoPagos.java:39`), que no incluye `refTarjeta`. Además, el doble del emisor
  solo entrega `"TDC-0902-" + 6 caracteres` y `"7781"` (`SistemasExternosFalsos.java:58`). Ningún dato de entrada tiene 13–19 dígitos, así que la aserción
  `SECUENCIA_PAN … isFalse()` **no puede fallar** aunque el núcleo filtrara cualquier campo del emisor. Es una prueba sin estímulo.
- *Caso columnas* (`:23,32-39`): el filtro es por fragmentos del nombre. Atrapa `pan`, `card_*`, `cvv`, `track*`, `numero_tarjeta` y el vencimiento en tablas de tarjeta,
  pero no `tarjeta_numero`, `nro_tarjeta`, `nro_tdc`, `bin` ni `numero` en una tabla `tarjeta_*` (análisis exacto del `split("_")` y de los `contains`). Tampoco puede ver un
  PAN guardado en una columna con nombre inocuo. El caso concreto es `pagos.tarjeta_credito.ref_tarjeta_emisor VARCHAR(80)` (`V4__pagos.sql:23`), que guarda lo que mande el emisor.
  También quedan fuera las columnas JSON de `auditoria` y `public.event_publication`, que guardan las cargas serializadas de los eventos.
- *Caso CHECK* (`:46-60`): **sí discrimina**. Si se quita el `CHECK` o se ensancha el `CHAR(4)`, la prueba falla. En el log de #1 se ven los tres rechazos reales de PostgreSQL.

**Impacto:** R-02 está protegida de verdad en el esquema (`CHECK` + `CHAR(4)`). Pero el informe de seguridad (R8) citará esta prueba como evidencia de CP-SEG-05
("la API nunca devuelve un PAN"), y hoy la prueba no demuestra eso. Se estaría sobrestimando la evidencia.
**Reproducción:** cambiar `VistaTarjeta` para que exponga `refTarjeta`: la prueba sigue verde. Agregar una migración de prueba con la columna `pagos.tarjeta_credito.tarjeta_numero`: la prueba sigue verde.
**Recomendación:** (a) dar estímulo a la prueba: un usuario cuyo emisor falso devuelva `refTarjeta` con forma de PAN que pase Luhn (p. ej. `4111111111111111`) y, como trampa, un campo extra `numero` con un PAN.
Después, afirmar que ni `GET /tarjetas`, ni `POST /tarjetas/{id}/beneficiario`, ni `GET /pagos/{id}` lo devuelven, y decidir con el Líder si el núcleo debe **rechazar** una `ref` que parezca PAN.
(b) Hacer un barrido del contenido guardado: recorrer todas las columnas `text/varchar/char/jsonb` de los esquemas del núcleo y de `public.event_publication`, buscar secuencias de 13–19 dígitos que pasen Luhn y esperar cero resultados después de ejecutar F1+F2.
(c) Ampliar los fragmentos prohibidos con `nro`+`tarjeta`/`tdc`, `tarjeta_numero` y `bin`.
**Test sugerido:** `SinPanIntegracionTest#elNucleoNoPersisteNiDevuelveUnPanAunqueElEmisorLoEnvie` y `#ningunValorGuardadoTieneFormaDePan`.

### H-02 · MEDIO (preexistente / fuera de alcance) · Credenciales de desarrollo con valor por defecto en el perfil base
**Evidencia:** `application.yml:14-15`: `username: ${AHORRA_DB_USER:ahorramas}`, `password: ${AHORRA_DB_PASSWORD:ahorramas}` (la misma credencial de
`docker-compose.yml`). En `:73`, `huella-certificado-mtls: "SHA256:AHORRA-MAS-DEV-CLIENT-CERT"`. Las tres aplican a **cualquier** perfil, `prod` incluido, en contra de la
letra de CLAUDE.md §4.10 ("secretos de desarrollo solo en perfil local"). El validador no las cubre (`ValidadorSecretos.java:38-42`).
**Por qué no condiciona este veredicto:** el plan (D-11) limitó R6 a las 4 llaves, y el Carpintero lo declaró como riesgo conocido 2 con propuesta de otra rebanada. Lo
registro con severidad MEDIO para que el Líder y el usuario lo acepten como deuda por escrito o lo programen.
**Recomendación:** mover las tres propiedades al documento `"local | docker"` y agregar `AHORRA_DB_PASSWORD` al validador, solo como chequeo de presencia (sin exigir Base64).
**Test sugerido:** `ConfiguracionSeguraTest#elPerfilBaseNoTraeCredencialesDeDesarrollo`, que recorra el documento base y rechace cualquier `${…:valor}` en propiedades `*password*|*secreto*|*clave*|*huella*`.

### H-03 · BAJO · Las llaves de prueba (en Git) se aceptan fuera de desarrollo
**Evidencia:** `HUELLAS_DESARROLLO` (`ValidadorSecretos.java:49-53`) contiene solo las 4 de `application.yml`. Las 4 de `application-test.yml:6-10` también están en el
repositorio, pero `prod` las acepta (verificado ejecutando, #10). El riesgo es bajo porque solo viven en `src/test` y nadie las copiaría por accidente, pero son llaves comprometidas por la misma razón que las de desarrollo.
**Recomendación:** agregar sus huellas SHA-256 al conjunto, o derivar las huellas de los dos YAML con una prueba que lo vigile.
**Test sugerido:** en `ConfiguracionSeguraTest`, una variante de `lasCuatroLlavesDeDesarrolloDelYamlEstanReconocidas` sobre `application-test.yml`.

### H-04 · BAJO · Omitir el perfil equivale a usar `local`
**Evidencia:** `spring.profiles.default: local` (`application.yml:10-11`, preexistente). El `ENTRYPOINT` del `Dockerfile` no fija perfil, así que `docker run` de la imagen
sin `SPRING_PROFILES_ACTIVE` arranca en modo demo, con OTP expuesto y llaves de desarrollo, sin que nada falle. El validador da por "desarrollo" cualquier lista de perfiles que contenga
`local`, `docker` o `test` (`:75-76`), así que `prod,docker` pasa (verificado, #9). La prueba `ConfiguracionSeguraTest.java:165-166` afirma que "sin perfil activo rige
'default'". Eso es cierto para `MockEnvironment`, pero no para la aplicación real, donde rige `local` (#22).
**Recomendación (no bloqueante, decisión de diseño D-10/D-11):** quitar `spring.profiles.default` del YAML y fijar `local` solo para `./mvnw spring-boot:run` con
`<profiles>local</profiles>` en `spring-boot-maven-plugin`. El README sigue igual y el jar o la imagen quedan seguros por defecto. Además, conviene que el validador registre
un WARN si se combina un perfil de desarrollo con otro que no está en `{local, docker, test, tls}`. Por último, corregir el comentario de la prueba.
**Test sugerido:** `ConfiguracionSeguraTest#sinPerfilElJarNoUsaLlavesDeDesarrollo`, si se adopta el cambio.

### H-05 · BAJO · `strip()` aplicado solo en el validador
**Evidencia:** `ValidadorSecretos.java:91` decodifica `valor.strip()`, mientras que `ServicioTokens.clave` (`:57`) y `ServicioCifrado` (`:36,83`) decodifican el valor crudo con
`Base64.getDecoder()`, que rechaza los espacios. Una variable que venga de un archivo de secreto con `\n` final pasa el validador y falla al crear
`ServicioTokens`, después de levantar el PostgreSQL embebido. Eso contradice el objetivo de "fallar antes de abrir la BD". El mensaje no expone el valor.
**Recomendación:** que el validador no haga `strip()` (y rechace con "contiene espacios"), o que los consumidores también lo hagan.
**Test sugerido:** `llaveConEspacioFinalSeRechazaEnElValidador`.

### H-06 · BAJO · Sin prueba del rechazo de `*` y `null` en `cors-origenes`
**Evidencia:** `SeguridadConfig.java:87-89`. El método es *package-private*; ninguna prueba lo invoca (el Carpintero lo declaró en su riesgo 6).
**Test sugerido:** prueba unitaria en el mismo paquete con `MockEnvironment`, con `cors-origenes[0]=*`, `=null` y `=http://*.x`, y un `assertThatThrownBy(IllegalStateException)`.

### H-07 · INFO · HSTS en desarrollo
Lo agrega Spring Security por defecto solo en HTTPS (#19), con `max-age` de un año y `includeSubDomains`, sin `preload`. Es correcto. Con el certificado autofirmado, el
navegador ignora la cabecera (RFC 6797 §8.1), así que en la demo es una evidencia de configuración, no de protección efectiva. Conviene redactarlo así en R8.

### H-08 · INFO (preexistente) · Formato del cuerpo de `/error`
`/error` responde `{timestamp,status,error,path}` (#21, #22), no `{codigo,mensaje,detalles}`. Solo se llega ahí desde filtros, porque `ManejadorErrores` captura
`Exception`. No hay fuga de datos (`include-path: always` solo repite la ruta pedida). Mejora opcional: un `ErrorController` propio que responda con el contrato.

### H-09 · INFO · Aviso de Surefire al final de la suite
`[ERROR] Surefire is going to kill self fork JVM … 30 seconds after System.exit(0)`, con BUILD SUCCESS. Coincide con lo que declaró el Carpintero. No verifiqué si
ocurría antes del paquete (no tengo una línea base sin el paquete en el snapshot). Para mitigarlo, cerrar el contexto que levanta `SpringApplication.run` en
`ConfiguracionSeguraTest` (aunque falle en el arranque) o revisar los hilos no-daemon del PostgreSQL embebido.

### H-10 · INFO · Permisos del almacén TLS
`generar_certificado_dev.sh:37-46`: `keytool` crea el `.p12` antes de `umask 077`, aunque luego se aplica `chmod 600`. En NTFS ninguno de los dos tiene efecto (los archivos
quedan en 644, #11). Es aceptable en desarrollo: la clave del almacén es aleatoria y no se imprime. Basta con mover `umask 077` antes del `mkdir`.

---

## 6 · Lo que está bien (verificado)

- **Secretos (E-07, D-11):** el perfil base no trae ningún valor por defecto para las 4 llaves. Las de desarrollo solo viven en `"local | docker"` y `test` tiene llaves propias
  distintas. Las 4 huellas SHA-256 coinciden exactamente con los 4 valores de desarrollo (recalculadas con `sha256sum`), y cada valor decodifica a 32 bytes o más.
- **Fallo rápido real:** se ejecuta como `BeanFactoryPostProcessor` registrado `static`. Con las llaves ausentes o de desarrollo, el arranque se detiene **antes** de Hikari, Flyway,
  el PostgreSQL embebido y Tomcat (#6, #7). El mensaje nombra la variable y la propiedad, y **nunca el valor** (#7: 0 apariciones). Cubre ausencia, Base64 inválido, menos
  de 256 bits, llave repetida entre propósitos y llave de desarrollo fuera de los perfiles de desarrollo. El perfil `tls` solo **no** cuenta como desarrollo (#8).
- **TLS opt-in real:** solo TLS 1.3 y 1.2. En 1.2 solo hay suites ECDHE con AEAD (se rechazan CBC y el intercambio RSA estático), ALPN h2, renegociación segura, sin compresión y
  HSTS en HTTPS (#12-#20). El perfil por defecto sigue en HTTP 8080 y la demo no se rompe (#22, #24: e2e 34/34).
- **CORS (E-10):** solo orígenes exactos. No pasan ni el sufijo engañoso, ni otro puerto, ni otro esquema, ni `null` (#23). Sin credenciales. Solo en `/api/v1/backoffice/**` y `/api/v1/demo/**`, y el
  resto del API queda sin CORS. El perfil base no registra ninguna configuración CORS. De paso, bloquea las escrituras cruzadas simples a `/demo/**` (#25), algo que antes `"*"` permitía.
- **`/error` (E-09) y D-1:** la desviación del Carpintero es **correcta**. En Spring Boot 4.1.2, `server.error.*` está retirada con nivel `error` (#2) y la prueba
  discrimina en los dos sentidos (#3 falla, #4 pasa). El plan original (`server.error.include-message: never`) tampoco habría tenido efecto. La prueba de que
  no se reintroduzcan claves `server.error.*` es una buena salvaguarda.
- **Arquitectura y regresión:** `ArquitecturaTest` 6/6 (el validador vive en el kernel `compartido`, sin depender de ningún módulo), OE4 verde y suite 127/0/0/1, que coincide con lo que declaró el Carpintero.
- **Evidencia honesta:** el `-seg-cambios.md` declara lo que no ejecutó (D-4), las capturas tomadas antes del ajuste del mensaje y sus riesgos. Todo lo que reproduje coincide.

## 7 · Condiciones para aprobar

1. **H-01 (MEDIO, en alcance):** reforzar `SinPanIntegracionTest` con estímulo real (un emisor falso que envía un valor con forma de PAN) y con un barrido de contenido con Luhn, o que
   el usuario acepte por escrito la justificación de que R-02 queda cubierta por el `CHECK` + `CHAR(4)` y de que el caso de la API se describirá en R8 como "regresión nominal", no como prueba de CP-SEG-05.
2. **H-02 (MEDIO, preexistente):** que el Líder o el usuario lo acepten como deuda documentada en R8, o que lo programen. No bloquea este paquete.
3. **Criterio pendiente del plan R6:** `docker compose up --build` arranca. Ejecutarlo en la Ola 3 / R5 cuando los puertos estén libres (D-4).
4. BAJO/INFO (H-03…H-10): se recomiendan, no condicionan.

Cumplida la condición 1, mi veredicto pasa a **APROBADO CON OBSERVACIONES** (H-02…H-10 pendientes, todos listados).


---

# Ronda 2 (re-auditoría de la Fase E) · Auditor-Claude · 2026-11-27

| Campo | Valor |
|---|---|
| Alcance | Nuevo diff de la Fase E (E-1…E-6) de `-seg-cambios.md` "Ronda 2", contra las condiciones de `-seg-cierre.md` §5 y §7 y U-20; más el blindaje de las pruebas de arranque real tras el incidente de `-contexto-mesa.md` §8 |
| **Veredicto** | **APROBADO CON OBSERVACIONES**: 0 CRÍTICO · 0 ALTO · 0 MEDIO · 3 BAJO · 3 INFO (R2-01…R2-06) |
| Independencia | **No leí** `2026-11-26-s3-seg-auditoria-codex.md` (U-22: Codex audita este paquete en paralelo) |
| Confianza | Alta: todo ejecutado en una copia aislada, salvo `docker compose` (NO EJECUTADO, ver §R2-3) |

## R2-1 · Alcance revisado

- **Copia aislada:** `…\scratchpad\snap-seg-r2-auditor-claude\`. Con `cmp`, los 16 archivos del alcance son **idénticos** a `C:\dev\Fintech`:
  - código: `ValidadorSecretos.java`, `SeguridadConfig.java`, `DetectorPan.java`, `ServicioTarjetas.java`;
  - configuración: `application.yml`, `application-test.yml`, `pom.xml`, `generar_certificado_dev.sh`;
  - pruebas: `ConfiguracionSeguraTest`, `CorsOrigenesTest`, `DetectorPanTest`, `EmisorTarjetasHttpSinPanTest`, `SinPanIntegracionTest`, `SistemasExternosFalsos`;
  - además: `docs/contrato-simuladores.md` y `TextoNoConfiable.java` (vecino, de Conciliación).
- **Leídos completos:** `ValidadorSecretos.java`, `application.yml`, `ServicioTarjetas.java`, `DetectorPan.java`, `ConfiguracionSeguraTest.java`, `SinPanIntegracionTest.java`, `CorsOrigenesTest`, `DetectorPanTest`, `EmisorTarjetasHttpSinPanTest`, el diff de `pom.xml`, `SeguridadConfig.java:36-115`, `BaseDatosEmbebidaConfig.java`, `application-test.yml`, `SistemasExternosFalsos.EmisorFalso`, `PersistenciaPagosJdbc.guardarTarjeta`, `PuertosPagos` (`TarjetaExterna`, `Beneficiario`) y `contrato-simuladores.md:92-104`.
- **CI:** revisé `.github/workflows/ci.yml`. Ningún job arranca el núcleo sin perfil, así que E-4 no rompe la CI.
- **Evidencias del Carpintero** (`evidencias/tls/ronda2/`): `mutar_seg.py.txt`, `mutantes-resumen.txt`, `mutante-M1-barrido-final.log.txt`, `mutante-DEFECTO-aislado.log.txt` y `backend-data-pgdata-mtime-…`.
- **Fuera de alcance:** Conciliación y H-15 (en edición en el repo principal), IA, DevSecOps y SQL.

## R2-2 · Contexto leído (Paso 0)

- `CLAUDE.md` y `AGENTS.md` completos.
- `-contexto-mesa.md` completo (incluido §8), `-decisiones.md` (U-01…U-22) y `-seg-cierre.md` completo.
- `-seg-cambios.md`, rondas 1 y 2, y mi informe de la ronda 1.
- `README.md`, `PRODUCT.md`, `DESIGN.md` y `docs/arquitectura.md`: los leí en la ronda 1 de este mismo paquete. Esta ronda no toca UI, producto ni reglas de negocio, así que releí solo el arranque del `README.md` y la fila R-02 (`arquitectura.md:113`).
- `docs/contrato-api.md`: el diff no lo toca.
- `Documentos/`: no lo consulté (no hacía falta).
- No hubo archivos ilegibles.

## R2-3 · Evidencia ejecutada (comando → resultado real)

Puertos: núcleo 18080/18443, simuladores 18090 y PostgreSQL embebido 18432/18433/18434 (o aleatorio). Datos en `scratchpad\aud-seg-r2\`. **Nunca usé 8080/8090 ni `backend/data/`.** Los resúmenes están en `evidencias/tls/ronda2-auditor-claude/`.

| # | Comando | Resultado |
|---|---|---|
| 1 | `backend/data/pgdata` **antes**: listado recursivo con firma SHA-256 de (ruta, tamaño, mtime) | 1232 archivos, mtime máx. 10:46:07.479, firma `EBA5B8B7…26BCE5` |
| 2 | `cd backend && mvnw.cmd -B test` (copia) | **193 ejecutadas, 0 fallos, 0 errores, 1 omitida** (`EvaluacionLlmVivoTest`). BUILD SUCCESS en 1 min 27 s. `ArquitecturaTest` 6/6, `Oe4ConciliacionIntegracionTest` 1/1, `ConfiguracionSeguraTest` 20/20, `SinPanIntegracionTest` 7/7, `CorsOrigenesTest` 4/4, `DetectorPanTest` 3/3, `EmisorTarjetasHttpSinPanTest` 1/1. Coincide con el Carpintero. Sigue el aviso de Surefire `kill self fork JVM` (R2-06) |
| 3 | Huellas de los valores publicados, recalculadas con `base64 -d \| sha256sum` | Las 8 de `LLAVES_PUBLICADAS` (`ValidadorSecretos.java:67-77`) son el SHA-256 de los **bytes** de las 4 llaves de desarrollo y las 4 de prueba. También coinciden la contraseña `ahorramas` (`:80`) y las 2 huellas mTLS (`:83-85`). Todas las llaves miden 32 bytes o más |
| 4 | **11 mutantes, uno por uno** (mi script `mutar_auditor.py` sobre la copia desechable `mut-backend`, que restaura desde el snapshot antes de cada mutante) | **Los 11 mueren** (§R2-4). Tras restaurar: 34/34 verdes |
| 5 | **13 arranques reales del JAR** (`arranques_auditor.ps1`): directorio de trabajo vacío en el scratchpad, BD externa inexistente `127.0.0.1:9` y `--server.port=0` | Los **11 casos del cierre: exit 1**, "Arranque detenido", **0 líneas** de Hikari, Flyway, Tomcat o BD embebida, y **0 valores** en el log (§R2-5). Hay además 2 casos exploratorios (R2-04, R2-05) |
| 6 | Simuladores (JAR, 18090) + `mvnw.cmd spring-boot:run` **sin argumentos y sin `SPRING_PROFILES_ACTIVE`**. Solo `SERVER_PORT=18080` y la BD embebida en el scratchpad, por variables de entorno | `The following 1 profile is active: "local"`: actúa el perfil Maven `demo-local-por-defecto`. BD nueva con **V1…V12** aplicadas. Tomcat en 18080 |
| 7 | `python -I scripts/prueba_e2e.py --nucleo http://localhost:18080 --simuladores http://localhost:18090` | **34 `[OK ]`, "TODO OK"**, exit 0 |
| 8 | JAR con `--spring.profiles.active=local,tls`, certificado generado con el script en `AHORRA_TLS_DIR`, puerto 18443 | `"local", "tls"`, Tomcat en 18443 (https). `openssl -tls1_3`: `TLS_AES_256_GCM_SHA384`. CBC en TLS 1.2: `handshake failure`. `-tls1_1`: `protocol version`. `/actuator/health`: 200 con `Strict-Transport-Security` |
| 9 | JAR con `--spring.profiles.active=docker` sobre BD embebida desechable (18434) | Arranca, health 200. Preflight desde `http://localhost:8070`: 200 con ACAO exacto. `Origin: null`, `NULL` y `https://atacante.example`: **403** |
| 10 | `SPRING_PROFILES_ACTIVE=prod mvnw.cmd -B spring-boot:run` | `profile is active: "prod"` y "Arranque detenido…", exit 1, sin Tomcat. El perfil Maven no le gana a la variable de entorno: la desviación de E-4 está verificada |
| 11 | `generar_certificado_dev.sh` | `umask 077` (`:28`) va antes de `mkdir` (`:29`) y de `keytool` (`:39`). En NTFS los archivos siguen en 644 (ya declarado) |
| 12 | Apagado | Detuve solo mis procesos: el lanzador `javapath`, sus `java` hijos y los `postgres.exe` de `aud-seg-r2`. Quedan 0 escuchas en 18080/18090/18443/18432-18434 y 0 procesos con mi copia en la línea de comandos. No toqué los `java` ajenos (27568, 55648, 63376) |
| 13 | `backend/data/pgdata` **después** | **Idéntico**: 1232 archivos, misma mtime máxima y misma firma `EBA5B8B7…26BCE5`. Ni el snapshot ni `mut-backend` crearon un directorio `data/` |
| — | `docker compose up --build` (C-10) | **NO EJECUTADO**: fija 8080, 8090 y 5432, que la mesa me prohibió usar. Lo sustituyen #9 y el pendiente de la Ola 3 |
| — | `mocks/simuladores ./mvnw test`, `flutter analyze/test` | **NO EJECUTADO**: el paquete no toca simuladores ni app (H-17 los cubrirá) |

## R2-4 · Mutantes (cada uno **aislado**; el Carpintero corrió los 6 del validador **juntos**)

| Mutante | Cambio | Prueba que lo mata |
|---|---|---|
| M1 | `conFormaDePan` devuelve `false` | `SinPan…#elNucleoNoPersiste…:177` y **`#ningunValorGuardado…:226`**: el barrido encuentra `pagos.tarjeta_credito.ref_tarjeta_emisor`. Falla en el **barrido**, no antes, así que la prueba (c) discrimina por sí misma |
| M2 | M1 + la vista expone `refTarjetaEmisor` en lugar del alias | `:177` y `:226` |
| TEXTO | Huella del **texto**, con las 8 huellas de texto (calculadas por mí): el comportamiento de la ronda 1 | `#lasVariantesDeTexto…:265` (sin relleno y no canónica) |
| REPETIDA *(mío)* | Llave repetida comparada por el texto | `#lasVariantesDeTexto…:270` |
| COMBINA | Sin el control de combinación de perfiles | `#unPerfilDeDesarrolloNoSeCombina…:301 [prod,docker]` |
| ESPACIOS | Sin el rechazo de espacios | `#unaLlaveConEspacios…:279` |
| HUELLA *(mío)* | Sin el rechazo de la huella mTLS publicada | `#laHuellaMtls…:337` y la guarda YAML `:220` |
| CORS | Sin el rechazo de `*` y `null` | `CorsOrigenesTest:37` |
| CORSCASE *(mío)* | `equalsIgnoreCase` → `equals` | `CorsOrigenesTest:37` (`NULL`) |
| DETGRUPOS *(mío)* | Detector sin la alternativa en grupos de 4 | `DetectorPanTest:15 [4111-1111-1111-1111]` |
| DEFECTO | Vuelve `spring.profiles.default: local` | `#elArranqueRealSinPerfil…:369`. **Aislamiento verificado en el log:** arrancó en `local` con PostgreSQL embebido en un puerto aleatorio (52678), sobre una BD temporal, y Tomcat en otro puerto aleatorio (52361). No tocó `backend/data` (#13) |

No repetí CLAVEBD: es simétrico a HUELLA y lo cubren `:318` y la guarda YAML `:223-225`.

## R2-5 · Arranques reales del JAR (todos con exit 1, 0 líneas de infraestructura y 0 valores en el log)

| Caso | Mensaje |
|---|---|
| `prod` + JWT de desarrollo **sin relleno** | "AHORRA_JWT_SECRETO es una llave de DESARROLLO o de PRUEBAS…" |
| `prod` + JWT de desarrollo **no canónica** (`…MDAwMB==`) | idem |
| `prod,docker` sin variables | "combinación de perfiles no permitida: [prod, docker]", más las 4 llaves, la contraseña de BD y la huella como publicadas |
| `prod,local` + llaves de desarrollo | combinación + 4 llaves |
| `prod` + las 4 llaves **de prueba** | 4 × "llave de DESARROLLO o de PRUEBAS" |
| `prod` + las 4 llaves de desarrollo | 4 × idem |
| `prod` + `AHORRA_CLAVE_PII` con `\n` final | "contiene espacios o saltos de línea" |
| `prod` + `AHORRA_DB_PASSWORD=ahorramas` | "contraseña de BD de DESARROLLO". La única aparición de "ahorramas" en el log es el nombre del logger `v.i.ahorramas`, no el valor |
| `prod` + huella mTLS de desarrollo / de pruebas | "huella mTLS de DESARROLLO o de PRUEBAS" (2 casos) |
| **Sin perfil** y sin variables | 8 × "falta …": las 4 llaves, `AHORRA_DB_URL/USER/PASSWORD` y `AHORRA_HUELLA_MTLS` |

Casos exploratorios:
- **X1:** `test` como único perfil del JAR, con las llaves de desarrollo. El validador **pasa** y el arranque llega a Hikari, donde falla por la BD inexistente (R2-04).
- **X2:** `prod` con la huella de desarrollo en minúsculas. **Pasa** el validador (R2-05).

## R2-6 · Condiciones del cierre (§7)

| Condición | Estado | Evidencia |
|---|---|---|
| 1 · Suite verde con `ArquitecturaTest` y OE4 | ✅ | #2 |
| 2 · E-1: M1, M2 y M3 matan; el barrido corre después de F1+F2, sin exclusiones injustificadas | ✅ | §R2-4. M3 es permanente (`SinPan…:234`) y pasa en la suite. `EXCLUSIONES_BARRIDO` está vacío (`:48`). El barrido exige ver `ref_tarjeta_emisor`, `mensaje_suiche`, `auditoria.evento` y `event_publication` (`:89-93`) y cubre los 10 esquemas (los 10 `CREATE SCHEMA` de las migraciones). Tiene su propio Luhn (`:56-64`) y fragmentos de columnas ampliados (`:127-129`) |
| 3 · E-2/E-3: las 3 vías de Codex, `\n` y los valores publicados en `prod` ⇒ exit 1 antes de Hikari, sin valores | ✅ | §R2-5 |
| 4 · Arrancan `local` (`./mvnw spring-boot:run` sin argumentos), `local,tls`, `docker` y `test` (la suite); E2E 34/34 | ✅ | #6-#9 |
| 5 · E-4, E-5 y E-6 | ✅ | **E-4:** sin perfil ⇒ exit 1 (#5); el perfil Maven solo actúa sin `SPRING_PROFILES_ACTIVE` (#6, #10); comentario corregido (`:196-197`). **E-5:** `equalsIgnoreCase` (`SeguridadConfig.java:88`), con prueba y dos mutantes muertos. **E-6:** `umask` corregido (#11); la 2.ª parte (aviso de Surefire) no desapareció (R2-06) |
| Incidente §8: las pruebas de arranque real ya no pueden abrir `backend/data` | ✅ | `AISLAMIENTO` (`ConfiguracionSeguraTest.java:379-382`) se antepone a todo arranque (`:385-394`): directorio de BD vacío ⇒ BD temporal de zonky (`BaseDatosEmbebidaConfig.java:35-39`), puerto 0, worker y republicación apagados, simuladores en un puerto muerto. Los argumentos de línea de comandos ganan a cualquier documento de perfil. Comprobado con DEFECTO (§R2-4) y con #1 y #13 |

**Hallazgos de la ronda 1:**
- **Cerrados:** H-01 (C-01), H-02 (C-02; `application.yml:15-17,76` sin valor por defecto, más `#elPerfilBaseNoTraeCredencialesDeDesarrollo`), H-03, H-04 y H-05 (C-03/C-04), H-06 (C-05) y H-10.
- **Siguen como INFO:** H-07 y H-08 (redacción en R8 / mejora en S4).
- **Sigue abierto:** H-09, ahora como R2-06.

## R2-7 · Hallazgos nuevos

| ID | Sev. | Archivo:línea | Regla | Resumen |
|---|---|---|---|---|
| R2-01 | BAJO | `SinPanIntegracionTest.java:43` vs `DetectorPan.java:14-15` | AGENTS §2.G (independencia del oráculo) | El barrido tiene Luhn propio, pero **copia literalmente la expresión de candidatos** de producción. Por eso comparte sus puntos ciegos: separador `.` o `/`, Amex 4-6-5 y PAN pegado a letras (`TDC4111…`). Una referencia así pasaría la guarda **y** el barrido |
| R2-02 | BAJO | `ServicioTarjetas.java:73-74` | R-02, frontera de U-14 | El otro texto externo que se persiste, el `titular` del suiche en `confirmarBeneficiario`, entra sin pasar por `DetectorPan` y sin estímulo de prueba. El cierre solo pedía cubrir al emisor |
| R2-03 | BAJO | `SinPanIntegracionTest.java:228-229` | AGENTS §2.G | La comprobación "el estímulo existió" cuenta `TARJETA_EMISOR_DESCARTADA` en **toda** la BD compartida, no la del usuario de la prueba: otra prueba podría satisfacerla. Hoy no enmascara nada, porque M1 muere en `:226` |
| R2-04 | INFO | `ValidadorSecretos.java:57,108-114` | §4.10, riesgo residual | Dentro del **JAR**, `test` sigue contando como perfil "de desarrollo": `--spring.profiles.active=test` acepta las llaves publicadas (X1), aunque `application-test.yml` no viaja en el JAR. Es el mismo tipo de riesgo residual que `docker` (declarado por el Carpintero en R2.5-3), pero `test` no tiene ningún uso legítimo fuera de Surefire |
| R2-05 | INFO | `ValidadorSecretos.java:183-186` | — | La huella mTLS publicada se compara por texto exacto o tras `strip()`, así que en minúsculas pasa (X2). Impacto nulo: una huella de certificado no es secreta y el simulador solo exige que exista |
| R2-06 | INFO | suite del núcleo | — | Sigue el aviso de Surefire `kill self fork JVM … after System.exit(0)` aunque `arranqueFallido` cierra el contexto (la 2.ª parte de E-6 no tuvo efecto). No afecta el resultado |

**Recomendaciones (ninguna bloquea):**
- **R2-01:** en el barrido, usar un candidato más amplio: 13 a 19 dígitos con cualquier separador no alfanumérico (`[ .\-/]`), y triar los falsos positivos de hashes con la lista de exclusiones justificada. Si no, declarar en R8 los formatos que no cubre. Prueba: un caso de barrido con `4111.1111.1111.1111` en `alias_usuario`.
- **R2-02:** aplicar `DetectorPan.contienePan(b.titular())` antes de `confirmarTitular`, o declararlo en R8. Prueba: un suiche falso con titular `4111111111111111` ⇒ `titular_confirmado` sin PAN.
- **R2-03:** filtrar por `detalle ->> 'idUsuario'` del usuario de la prueba.
- **R2-04:** documentarlo en R8 junto a `docker`. Opcional: tratar `test` como desarrollo solo si `application-test.yml` está en el classpath.
- **R2-05 y R2-06:** sin acción en S3 (en R2-05, a lo sumo normalizar a minúsculas).

## R2-8 · Lo que está bien (verificado)

- **Validador (E-2/E-3):**
  - Compara los **bytes** decodificados, tanto para llaves publicadas como para llaves repetidas. Eso cierra las vías sin relleno y no canónica (confirmado por 2 mutantes).
  - Rechaza cualquier espacio, así que acepta exactamente lo mismo que los consumidores.
  - Conoce las 8 llaves publicadas (huellas recalculadas por mí) y tiene una guarda que lee los dos YAML.
  - Bloquea las combinaciones `prod,docker`, `prod,local` y `produccion,test`, y mantiene `local,tls` y `tls`.
  - Exige las credenciales de BD solo sin BD embebida, y la huella siempre.
  - No muestra valores en los mensajes: 0 en 13 logs reales.
- **E-1:**
  - La guarda está en el **único** punto de ingreso de tarjetas del emisor, antes de persistir, y la auditoría no guarda ni el valor ni la referencia.
  - La prueba con estímulo y el barrido discriminan: M1 muere **en el barrido**.
  - El adaptador HTTP real ignora `numero`, `pan` y `cvv`.
  - El contrato está actualizado (`contrato-simuladores.md:101-104`).
- **E-4:** sin perfil, el JAR y la imagen se detienen; `./mvnw spring-boot:run` sigue en `local` sin cambiar el README; `SPRING_PROFILES_ACTIVE` y `-Dspring-boot.run.profiles` siguen mandando; la CI no depende del perfil por defecto.
- **Incidente §8:** la contención es efectiva y verificable. Las pruebas de arranque real son seguras aunque un defecto deje arrancar la aplicación.
- **Evidencia honesta:** el `-cambios.md` declara el incidente, la desviación de E-4, la de E-1 (también `titular` y `marca`) y lo que no ejecutó. Todo lo que reproduje coincide. Única precisión: el Carpintero corrió los 6 mutantes del validador **en una sola corrida**; yo los repetí uno por uno y cada uno muere en su prueba.

## R2-9 · Condiciones y estado

- **Mi veredicto: APROBADO CON OBSERVACIONES.**
  - Pendientes BAJO: R2-01, R2-02 y R2-03.
  - Pendientes INFO: R2-04, R2-05, R2-06, H-07 y H-08.
- **Pendientes de ejecución o de documentación:**
  - C-10: `docker compose up --build` (Ola 3).
  - R8/R10, según `-seg-cierre.md` §6 y `-seg-cambios.md` R2.5-5: el README con las variables obligatorias, `arquitectura.md:113` con el descarte de una referencia con forma de PAN, `proteccion-datos.md:103`, y R8 con los riesgos residuales de `docker` y `test`.
- **Estado del ciclo:** lo consolida el Líder con el informe de Codex (U-22). Sin ese informe, el paquete queda en **`PENDIENTE_DE_AUDITORIA_EXTERNA`**.


---

# Ronda 3 (re-auditoría de C-12…C-16) · Auditor-Claude · 2026-11-27

| Campo | Valor |
|---|---|
| Alcance | Diff de la "Ronda 3" de `-seg-cambios.md` (C-12…C-16) contra `-seg-cierre.md` §9.3 y §9.4 |
| **Veredicto** | **RECHAZADO**: 0 CRÍTICO · **1 ALTO** · 1 MEDIO · 1 BAJO · 3 INFO (R3-01…R3-06) |
| Independencia | Leí el informe consolidado de Codex (rondas 1-2; la mesa lo autorizó). **No leí** ninguna sección "Ronda 3" de Codex |
| Confianza | Alta. Ejecuté todo en una copia aislada nueva, con sondas propias |

## R3-1 · Alcance y contexto

- **Copia aislada:** `…\scratchpad\snap-seg-r3-auditor-claude\`. Con `cmp`, los 16 archivos del alcance son **idénticos** a `C:\dev\Fintech`:
  - código: `DetectorPan`, `ServicioTarjetas`, `EmisorTarjetasHttp`, `ValidadorSecretos`, `SeguridadConfig`;
  - pruebas: `SistemasExternosFalsos`, `DetectorPanTest`, `SinPanIntegracionTest`, `ServicioTarjetasSinDatosRemotosEnLogTest`, `EmisorTarjetasHttpSinPanTest`, `ConfiguracionSeguraTest`, `CorsOrigenesTest`;
  - configuración y documentos: `application.yml`, `pom.xml`, `contrato-api.md`, `contrato-simuladores.md`.
- **Leído:**
  - `-seg-cierre.md` §9 completo, `-seg-auditoria-codex.md` (H-01…H-05) y la "Ronda 3" de `-seg-cambios.md`;
  - `DetectorPan.java` completo, `ServicioTarjetas.java:40-146`, `EmisorTarjetasHttp.java` completo, `ValidadorSecretos.java:60-215` y `SeguridadConfig.java:74-125`;
  - `SuicheHttp.consultarBeneficiario` (`:39-48`) y `ManejadorErrores` (`:41,68,85`);
  - el barrido `SinPanIntegracionTest.tieneFormaDePan` (`:78-125`), la prueba de C-12 (`:403-450`), `ServicioTarjetasSinDatosRemotosEnLogTest` y `EmisorFalso`/`SuicheFalso`;
  - el contrato `contrato-api.md:216-217` y `contrato-simuladores.md:118`.
- El resto del Paso 0 es el mismo de las rondas 1 y 2.

## R3-2 · Evidencia ejecutada

- Puertos 18080/18090 y PostgreSQL embebido en 18432 o en un puerto aleatorio.
- **Nunca 8080/8090 ni `backend/data/`.**
- Resúmenes en `evidencias/tls/ronda3-auditor-claude/` (13 archivos).

| # | Comando | Resultado |
|---|---|---|
| 1 | `backend/data/pgdata` antes (12:04) | 1232 archivos, firma `EBA5B8B7…26BCE5` |
| 2 | `mvnw.cmd -B test` (copia) | **228 ejecutadas, 0 fallos, 0 errores, 1 omitida**, BUILD SUCCESS en 1 min 52 s: ArquitecturaTest 6/6, OE4 1/1, `SinPanIntegracionTest` 12/12, `ConfiguracionSeguraTest` 23/23, `CorsOrigenesTest` 7/7, `DetectorPanTest` 6/6, `ServicioTarjetasSinDatosRemotosEnLogTest` 2/2 y `EmisorTarjetasHttpSinPanTest` 2/2. Coincide con el Carpintero. Persiste el aviso de Surefire (R2-06) |
| 3 | **7 mutantes míos, uno por uno**, en la copia desechable (`mutar_auditor_r3.py`; M-C13a usa el `DetectorPan` de mi snapshot de la ronda 2) | **Los 7 mueren** (§R3-3). Restaurados: 50/50 verdes |
| 4 | **Sonda de PAN independiente** (`SondaPanAuditorTest`): 27 positivos y 13 negativos construidos a mano, con mi propio Luhn, más 2000 SHA-256, 2000 UUID y 2000 `REF-` numéricos al azar (semilla fija), contra `DetectorPan` y contra el barrido | Ver §R3-4. **Hallazgo R3-01** |
| 5 | **Sonda de integración** (`SondaIntegracionAuditorTest`): el emisor manda 5 tarjetas trampa y el suiche 4 titulares, con formatos elegidos por mí | Ver §R3-4. **R3-01 reproducido de punta a punta** |
| 6 | **Sonda de adaptadores** (`SondaAdaptadoresAuditorTest`, `MockRestServiceServer`): el emisor y el suiche responden 500, 4xx, 200 ilegible y 200 con tipo incorrecto, todos con el marcador `4111111111111111` | El emisor da `ErrorNegocio` en los 4 casos; el marcador no aparece en el mensaje ni en la cadena de causas. El suiche da 500 y 400 como `ErrorNegocio` sin marcador. Con 200 ilegible, la `RestClientException` **sin traducir** no lleva el marcador (R3-03) |
| 7 | **Sonda de HMAC y CORS** (`SondaCorsHmacAuditorTest`) | Ver §R3-4. **R3-02** |
| 8 | JAR de los simuladores (18090) + JAR del núcleo con `local` (18080, BD **nueva** en el scratchpad, V1…V12) → `python -I scripts/prueba_e2e.py --nucleo … --simuladores …` | **34/34 "TODO OK"**, incluido "beneficiario confirmado por el suiche → MARÍA PÉREZ": la comparación de `ultimos4` es compatible con el simulador real |
| 9 | Apagado | Detuve solo lo mío: 0 escuchas en 18080/18090/18432 y 0 procesos de mi copia |
| 10 | `backend/data/pgdata` después (12:16) | **Idéntico**: misma firma `EBA5B8B7…26BCE5` |
| — | `docker compose`, simuladores `mvnw test`, Flutter | **NO EJECUTADO**: puertos prohibidos y fuera del diff |

## R3-3 · Mutantes (cada uno aislado)

| Mutante | Cambio | Lo mata |
|---|---|---|
| M-C12 | `motivoBeneficiarioInvalido` → `null` | `SinPan…#unaRespuestaDeBeneficiarioInvalida…:426` (`ultimos4` = PAN responde 200) |
| M-C13a | `DetectorPan` de la ronda 2 | 5 fallos: `#cadaFormatoNuevo…:379`, `:426` (titular Amex), `DetectorPanTest:111,119,157` |
| M-C13b | Barrido con la expresión de la ronda 2 (la copiada de producción) | 3 fallos: `:316`, `:337` (outbox) y `:352` |
| M-C14a | `descripcionSegura` → `e.getMessage()` | `ServicioTarjetasSinDatosRemotosEnLogTest:46` |
| M-C15 | Sin la huella de la llave efectiva | `ConfiguracionSeguraTest:445,461` |
| M-C16a *(mío)* | Sin la validación por entrada, solo la de la lista efectiva | `CorsOrigenesTest:71` (la revalidación efectiva sola no cubre una ruta ni un usuario) |
| M-C16b | Sin ninguna de las dos validaciones | `CorsOrigenesTest:71` |

## R3-4 · Resultados de las sondas

**PAN** (detector / barrido):
- **Positivos detectados por los dos:**
  - Amex 4-6-5 con espacio, guion, punto y barra; Amex contiguo;
  - Visa 4x4 con punto y con barra; MC 4x4 en JSON;
  - Diners 4-6-4; 13 y 19 dígitos; 4-4-4-4-3;
  - separadores mezclados; PAN seguido de texto; PAN contiguo + `12/29`.
- **Pegado a letras** (`TDC4111…`, `ref4111…x`): el detector lo ve, el barrido no. Es una diferencia de diseño declarada (R3.6-2), aceptable.
- **No detectados por ninguno (R3-01): un PAN agrupado junto a otro grupo de dígitos.**
  - `4111 1111 1111 1111 12/29`;
  - `4111 1111 1111 1111/12-29`;
  - `TDC-0902-4111-1111-1111-1111`;
  - `0902 4111 1111 1111 1111`;
  - `MARIA 2 3782 822463 10005`;
  - `3782 822463 10005 1234`.
- **Separadores no cubiertos** (coma, `_`, doble espacio, ` - `): declarados en R3.6-2.
- **Negativos, todos correctos en los dos:**
  - Luhn roto (Visa y Amex agrupado); 12 y 20 dígitos; 5 grupos de 4;
  - `TDC-0902-abc123`, cédula, RIF, teléfono, fecha y hora, monto es-VE, alias y titular.
- **Aleatorios:** 0 falsos positivos en 2000 SHA-256 y en 2000 UUID, en los dos detectores. En `REF-<16 dígitos al azar>` el detector marca 193/2000 (9,65 %, lo que se espera por Luhn): es el costo declarado en R3.6-1.

**Integración:**
- Con el emisor:
  - `REFA-3782.822463.10005` y `REFB-4111/1111/1111/1111` se **descartan**, y hay 2 eventos de auditoría del usuario;
  - **`TDC-0902-4111-1111-1111-1111`, `5555 5555 5555 4444 12/29` y `3782 822463 10005 1234` se guardan** en `pagos.tarjeta_credito.ref_tarjeta_emisor`, y el barrido no los ve.
- Con el suiche:
  - `MARIA 3782-822463-10005` y `MARIA 4111/1111/1111/1111` ⇒ **502**, sin guardar ni auditar el valor;
  - **`MARIA 0902 4111 1111 1111 1111` y `MARIA 5555 5555 5555 4444 12/29` ⇒ 200**: el PAN queda en `titular_confirmado` y **sale en la respuesta**. La auditoría no lo lleva.
- El log capturado no contiene ninguno de los PAN.

**HMAC** (perfil `produccion`):
- **Rechazadas:**
  - la JWT de desarrollo + ceros hasta 64 bytes, y + 1 cero;
  - el índice de desarrollo + 32 ceros;
  - `jwt = K80` con `índice = SHA-256(K80)`.

  La JCA confirma que esas parejas producen la misma firma. Ningún mensaje muestra el valor.
- **Aceptada correctamente:** el índice + 33 ceros (65 bytes). La JCA hashea las llaves de más de 64 bytes, así que no es equivalente.
- **Aceptadas indebidamente (R3-02):**
  - `jwt` = 32 bytes en cero: la llave efectiva queda vacía, y la JCA da la misma firma que con 1 byte cero;
  - `clave-pii` = 32 bytes en cero;
  - `jwt` = 3 bytes al azar + 61 ceros: 24 bits efectivos.
- **Falso positivo inocuo:** `jwt = K80` con `pii = SHA-256(K80)` se marca como repetida (R3-06).

**CORS** (al crear el bean):
- **Rechazadas:** `…,null`, `null/`, la barra final, una ruta, `…,http://evil.example`, un usuario, una consulta, un fragmento, ` ,null`, un tabulador, `;null`, `file://`, `-x-` y `localhost.`. En ningún caso el valor aparece en el mensaje.
- **Aceptadas:** `HTTP://LOCALHOST:8070`, `[::1]`, `127.0.0.1` y un dominio IDN, todas con `checkOrigin("null") = null`. También se acepta `http://localhost:99999`, con un puerto inválido (R3-05).

## R3-5 · Estado de C-12…C-16

| ID | Estado | Evidencia |
|---|---|---|
| C-12 (beneficiario) | **Cerrado para lo que exige el cierre**: `ultimos4` exacto y coincidente, titular válido, 502 sin persistir, auditoría y WARN sin el valor, transacción separada | Prueba `:404` (10 casos) + M-C12 + sonda (502 en los formatos cubiertos). **Pero** el titular hereda R3-01 |
| C-13 (detector y barrido) | **Parcial → R3-01 (ALTO)**. Los formatos que pidió el cierre quedan cubiertos y el barrido ya no copia la expresión (M-C13b muere). Pero los dos comparten un punto ciego nuevo, y lo reproduje de punta a punta | §R3-4 |
| C-14 (log del emisor) | **Cerrado**. El adaptador traduce a `ErrorNegocio` sin cuerpo ni causa (4 casos de mi sonda) y el WARN usa `descripcionSegura` (M-C14a muere) | Queda R3-03 en el suiche (BAJO) |
| C-15 (HMAC) | **Cerrado** en lo pedido: las equivalencias por ceros y por hash se rechazan (sonda + M-C15) | Queda R3-02 (MEDIO), de la misma familia |
| C-16 (CORS) | **Cerrado**: un origen exacto por entrada + revalidación de la lista efectiva (sonda + M-C16a/b) | R3-05 (INFO) |

## R3-6 · Hallazgos

| ID | Sev. | Archivo:línea | Regla | Resumen |
|---|---|---|---|---|
| **R3-01** | **ALTO** | `DetectorPan.java:26-27` (miradas `(?<![0-9][ ./-])` y `(?![ ./-][0-9])`) y `SinPanIntegracionTest.java:78-125` (candidatos = cada grupo o el tramo entero) | R-02, CP-SEG-05, AGENTS §2.G; mismo criterio que C-13 | **Un PAN agrupado que limita, con un separador, con otro grupo de dígitos no lo detecta ni la guarda ni el barrido.** Ejemplos: PAN + vencimiento `4111 1111 1111 1111 12/29`, el formato propio del emisor `TDC-0902-<PAN agrupado>`, `0902 <PAN>` y Amex + CVV. Reproducido: el emisor lo guarda en `ref_tarjeta_emisor` (que después viaja en la solicitud al suiche y queda en `pagos.mensaje_suiche`, append-only); el suiche lo deja en `titular_confirmado` y **la API lo devuelve**. El barrido da 0, así que la prueba "sin PAN" vuelve a sobrestimar la evidencia. El punto ciego es común a los dos y no es fruto del azar: la regla "no es parte de una cadena más larga" se aplica a la cadena entera y no a sus ventanas |
| R3-02 | MEDIO | `ValidadorSecretos.java:147-148` (mínimo sobre la longitud **decodificada**) | §4.10, CP-ISO-02; familia de C-15 | El validador acepta llaves degeneradas: 32 bytes en cero (llave HMAC efectiva **vacía**, firma JWT falsificable por cualquiera; clave AES derivada de un valor conocido) y llaves con relleno de ceros cuya llave efectiva tiene 24 bits. La vía es accidental y plausible: `head -c 32 /dev/zero \| base64`. El control declara "al menos 256 bits", y hoy mide la longitud, no el material efectivo |
| R3-03 | BAJO | `SuicheHttp.java:39-48` | Contrato de errores (`502 SERVICIO_EXTERNO`) | Una respuesta 200 ilegible o con tipo incorrecto en la consulta de beneficiario lanza una `RestClientException` **sin traducir**. Termina en "Error inesperado" (`ManejadorErrores.java:85`, 500) en vez de 502. En mi sonda el mensaje y la cadena de causas no llevan el marcador, así que no hay fuga, solo un contrato inexacto. Es el mismo patrón que se corrigió en `EmisorTarjetasHttp:37-38` |
| R3-04 | INFO | `DetectorPan` en campos `REF-<numérico>` | R3.6-1 | Uno de cada diez identificadores numéricos de 16 dígitos descarta la tarjeta (193/2000 medidos). Es del lado seguro, pero debe constar en R8 con la cifra |
| R3-05 | INFO | `SeguridadConfig.java:81-82` | — | `ORIGEN_EXACTO` acepta `:99999`, un puerto inválido. Inocuo: no coincide con ningún `Origin` real |
| R3-06 | INFO | `ValidadorSecretos.java:184-190` | — | Las huellas efectivas de HMAC se comparan contra todos los propósitos, así que `pii = SHA-256(jwt de 80 bytes)` se marca como repetida aunque las llaves reales difieren. Conservador e inocuo |

**Recomendaciones:**
- **R3-01:**
  - **Detector:** dentro de una cadena de grupos unidos por `[ ./-]`, evaluar **cada ventana de grupos consecutivos** que sume de 13 a 19 dígitos y pase Luhn, y quitar las miradas que anulan la cadena entera. Se conservan las exclusiones de UUID y de token hexadecimal.
  - **Barrido:** el mismo criterio de ventanas con su implementación propia.
  - **Pruebas:** los 6 casos de ventana de §R3-4 como positivos en `DetectorPanTest` y en la autoprueba del barrido. Un estímulo de emisor `TDC-0902-4111-1111-1111-1111` y otro con PAN + `12/29`, y un titular `MARIA 0902 <PAN>` ⇒ 502.
  - **Control negativo:** el detector actual ⇒ fallan.
  - **Costo:** más falsos positivos del lado seguro. Medirlos con el generador de `DetectorPanTest`.
- **R3-02:** rechazar si la llave efectiva (después de quitar los ceros finales; en las que no son HMAC, los bytes) mide menos de 16 bytes, o si todos sus bytes son iguales. La probabilidad de un falso rechazo con llaves aleatorias es despreciable (≈2^-128). Prueba: 32 ceros y `3 bytes + 61 ceros` ⇒ rechazadas, sin mostrar el valor.
- **R3-03:** `catch (RestClientException e)` ⇒ `ErrorNegocio.servicioExterno(...)` con texto propio, igual que en el emisor. Prueba: 200 ilegible ⇒ 502.
- **R3-04 a R3-06:** a R8 o sin acción.

## R3-7 · Lo que está bien (verificado)

- **C-12:** la validación corre **antes** de persistir, auditar o responder. La consulta HTTP va fuera de la transacción, y el NPE de `Map.of` con `ultimos4` nulo desapareció. El contrato está actualizado en los dos documentos, y el E2E con el simulador real confirma la compatibilidad de `ultimos4`.
- **C-13:** los formatos pedidos por el cierre se detectan en los dos lados. 0 falsos positivos en 4000 hashes y UUID al azar. El barrido ya es una implementación propia (M-C13b muere en 3 pruebas, incluido el control revertido del outbox).
- **C-14:** ni el cuerpo ni la causa remota salen del adaptador del emisor, en ninguno de mis 4 casos.
- **C-15 y C-16:** cierran las vías que Codex reportó, con pruebas que discriminan (mutantes muertos).
- **Evidencia del Carpintero:** coincide con lo que reproduje (228/0/0/1, 34/34, mutantes). Declara sus límites con honestidad (R3.6); R3-01 no estaba entre ellos.

## R3-8 · Condiciones para aprobar

1. **R3-01 (ALTO): corrección con la prueba y el control negativo de §R3-6.** Es bloqueante con el mismo criterio que el Líder aplicó a C-13.
2. **R3-02 (MEDIO):** corrección (es barata) o aceptación escrita del usuario, documentada en R8.
3. R3-03 (BAJO) y R3-04…R3-06 (INFO): recomendados.
4. Re-auditoría corta: mis 4 sondas archivadas (`evidencias/tls/ronda3-auditor-claude/Sonda*.java.txt`) se pueden copiar a una copia aislada y repetir. Con R3-01 corregido, la fila "VENTANA" de `sonda-pan-auditor.log.txt` y `sonda-integracion-auditor.log.txt` debe dar `true/true` y 502, respectivamente.

**Veredicto de la ronda 3: RECHAZADO** por R3-01. Es la única condición bloqueante; el resto del diff está bien hecho y verificado.


---

# Ronda 4 (final, U-27/U-28/U-30) · Auditor-Claude · 2026-11-27

| Campo | Valor |
|---|---|
| Alcance | La "Ronda 4 (final)" de `-seg-cambios.md` (E-13…E-17: C-17, C-18, C-16 residual, C-19, C-20), contra los 9 criterios de `-seg-cierre.md` §10.3. Incluye la **adenda R4.8** (ventanas ancladas). Audité las **dos versiones**: **A** = copia `snap-seg-final-auditor-claude` (R4.2, ventanas libres) y **B** = copia `snap-seg-adenda` (R4.8) |
| **Veredicto** | **APROBADO CON OBSERVACIONES, sobre la versión B (adenda)**: 0 CRÍTICO · 0 ALTO · 0 MEDIO abierto · 1 BAJO · 4 INFO. La versión A tenía un MEDIO (R4-01) que la adenda cierra, con verificación propia |
| Independencia | No leí ninguna sección "Ronda 4" de Codex |
| Confianza | Alta. Ejecuté todo en copias aisladas. `docker compose` queda NO EJECUTADO (puertos) |

## R4-1 · Alcance y contexto

- **Leído:** `-seg-cierre.md` §10 completo (incluido §10.5, E-17), `-decisiones.md` U-27, U-28, U-29 y U-30, la "Ronda 4" y la adenda R4.8 de `-seg-cambios.md`.
- **Código revisado:**
  - de producción: `DetectorPan`, `TextoNoConfiable.sinPan`, `ProcesadorPago.java:180-195`, `ValidadorSecretos.java:147-153,198`, `SeguridadConfig.java:91,152` y `SuicheHttp.java:40-52`;
  - del simulador: los formatos de referencia de `SuicheService.java:84,98,186` y `BancoService.java:214`.
- **Las copias contra el repositorio:**
  - **Versión A (`snap-seg-final`):** 71 archivos del alcance comparados con `cmp`. Difieren 4 (`DetectorPan`, `DetectorPanTest`, `SuicheHttp`, `SuicheHttpLiquidacionTest`), modificados en el repo a las 12:47-12:48, **después** de tomar la copia: son la adenda R4.8 y Conciliación E-14/E-15.
  - **Versión B (`snap-seg-adenda`):** `DetectorPan`, `SinPanIntegracionTest`, `DetectorPanTest`, `SuicheHttp`, `ValidadorSecretos`, `SeguridadConfig` y `ProcesadorPago` son **idénticos** al repo.
  - El `DetectorPan` de B es byte a byte el que ya había sondeado a las 12:49.

## R4-2 · Evidencia ejecutada

- Puertos 18080/18090/18443 y PostgreSQL embebido en 18432-18434.
- **Nunca usé 8080/8090 ni `backend/data/`.**
- Resúmenes en `evidencias/tls/ronda4-auditor-claude/` (sufijos `.snapshot` = versión A, `.adenda` = versión B).

| # | Comando | Versión A (R4.2) | Versión B (R4.8) |
|---|---|---|---|
| 1 | `backend/data/pgdata` antes (12:49) y después (13:03) | Firma `EBA5B8B7…26BCE5`, **idéntica** | idem |
| 2 | `mvnw.cmd -B test` | **251/0/0/1**: Arquitectura 6/6, OE4 1/1, SinPan 15/15, ConfiguracionSegura 27/27, CORS 9/9, DetectorPan 8/8, SuicheHttpBeneficiario 1/1 | 1.ª corrida: 254/**1 fallo**/0/1, en `CofreProtectorIntegracionTest:109` (R4-05: el KYC falso rechaza cédulas aleatorias terminadas en `666`, ajeno al paquete). Esa clase sola: 6/6. **2.ª corrida completa: 254/0/0/1**, BUILD SUCCESS: Arquitectura, OE4, SinPan 15/15, DetectorPan 9/9 |
| 3 | Mutantes míos, uno por uno (`mutar_final.py`, copias desechables) | **5/5 mueren**: M-C17a (detector de la ronda 3 ⇒ 5 fallos), M-C18 (sin material efectivo ⇒ 3), M-C16b (CORS sin la forma canónica ⇒ 1), M-C19 (`throw e` ⇒ 1) y M-C20 (sin `sinPan` ⇒ 1) | **M-ANCLA** (vuelve el detector de la versión A) muere en `DetectorPanTest.lasReferenciasDelSimuladorDelSuicheNoSonFalsosPositivos:269`. *Nota de método:* el primer intento "sobrevivió" porque `Copy-Item` conservó la fecha y Maven no recompiló; al repetirlo con la fecha actualizada sí recompila y muere. Lo declaro para que nadie repita el error |
| 4 | Sonda de PAN de la ronda 3 (27 positivos, 13 negativos, 2000 SHA-256, 2000 UUID y 2000 `REF-` de 16 dígitos) | **27/27 en la guarda y en el barrido**: los 6 de ventana, los 4 separadores antes no cubiertos y los pegados a letras. 3 de mis "negativos" (Luhn roto con 16 unos, 20 dígitos y 5×4) se marcan **correctamente**: contienen una ventana o un PAN válido. Hash 0, UUID 0, `REF-16` 1295/2000 | **Idéntico**: 27/27 en los dos, hash 0, UUID 0, `REF-16` 1295/2000 (64,75 %) |
| 5 | **Sonda de falsos positivos con valores legítimos** (`SondaFalsosPositivosAuditorTest`, formatos copiados del simulador) | **`S7B-AAAAMMDD-NNNNNN`: 16 801/60 000 = 28,00 %** (R4-01). `TDC-0902-<8 hex>`: 0/20 000 | **`S7B`: 0/60 000.** `TDC-0902-<8 hex>`: 0/20 000. Formatos de un emisor **real** (no del simulador): cédula + teléfono 0/2000, cuenta de 20 dígitos 1854/2000, `TDC-0902-AAAAMMDD-NNNNNN` 955/2000, UUID 0 (R4-03) |
| 6 | Sonda de integración de la ronda 3 (5 tarjetas trampa del emisor, 4 titulares del suiche) | **0 PAN guardados**: las 5 se descartan, con 5 eventos `TARJETA_EMISOR_DESCARTADA` y el barrido las ve. Los 4 titulares ⇒ **502**, sin guardar el titular ni auditar el valor. El log no tiene PAN | idem |
| 7 | **Sonda del flujo de pago** (`SondaFlujoPagoAuditorTest`): `referenciaSuiche` forzada a `<PAN> 12/29`, `TDC-0902-<PAN>` y `0902 <PAN>`, más 2 referencias `S7B` legítimas | PAN ⇒ `historial_estado_pago` y la auditoría `PAGO_*` con `[omitido: forma de PAN]`; 0 en `mensaje_suiche` y en `event_publication`. **`POST`/`GET /pagos-tdc` sí devuelven la referencia con el PAN** (residual declarado en R4.6-3). **La `S7B-20261101-000002` legítima queda con el marcador** en los dos ledgers (R4-01) | PAN: igual. **Las dos `S7B` legítimas quedan intactas** en el historial y en la auditoría |
| 8 | E2E: JAR de los simuladores (18090) + núcleo `local` (18080, BD nueva V1…V12) → `prueba_e2e.py` y una consulta JDBC a esa BD | 34/34. Ese día (`20261127-000001/3/4`) no hubo marcadores, pero **el día de la presentación `S7B-20261201-000001` sí se marcaría** (6 de 30 referencias del 01-12) | **34/34**. En la BD: 0/8 marcadores en el historial, 0 en la auditoría, 0 `TARJETA_EMISOR_DESCARTADA` y 1 tarjeta (la normal). Liquidación `procesado` (sin cuarentena) |
| 9 | Llaves: JAR en `prod` con la JWT = 32×`0x00`, 32×`0x41` y 3 bytes + 29 ceros | **exit 1** en los 3: "todos sus bytes iguales" / "solo 4 valores de byte distintos". 0 líneas de Hikari, Flyway o Tomcat, y 0 apariciones del valor | El validador es idéntico |
| 10 | Sonda de HMAC | Ceros finales y K80/SHA-256: rechazados. Llave en cero o de 24 bits efectivos: **rechazadas** (R3-02 cerrado). Ningún valor en los mensajes | idem |
| 11 | Sonda de CORS (20 entradas) | `HTTP://LOCALHOST:8070`, `:99999`, coma, `null/`, barra final, ruta, usuario, consulta, fragmento, `;`, tabulador, `localhost.` y `-x-`: **rechazadas**. `http://localhost:8070`, `127.0.0.1`, `[::1]` y punycode: aceptadas, con `checkOrigin("null") = null` | idem |
| 12 | Sonda de adaptadores (emisor y suiche: 500, 4xx, 200 ilegible, 200 de otro tipo, con marcador) | Todo ⇒ `ErrorNegocio` sin el marcador. El 200 ilegible del beneficiario ahora es `SERVICIO_EXTERNO` (R3-03 cerrado) | idem |
| 13 | JAR `local,tls` (certificado generado en el scratchpad, 18443) y JAR `docker` (BD embebida, 18434) | `"local","tls"` en 18443 (https): TLS 1.3 `TLS_AES_256_GCM_SHA384`, TLS 1.1 rechazado, HSTS. `"docker"` en 18080: health 200, preflight del tablero 200 con ACAO, `Origin: null` 403 | El JAR no se repitió con B: B solo cambia `DetectorPan`, que no participa del arranque |
| 14 | **Residual de la regla anclada** (`SondaResidualAuditorTest`) | — | Ver R4-02 |
| 15 | Apagado | 0 procesos míos. **Nota para la mesa:** al terminar, 18080/18090 los ocupaba otro proceso (`snap-concil-final-auditor-claude`, PID 63800/78584), que no es mío y no toqué. Mi E2E ya había terminado: hay que coordinar los puertos entre auditores | |
| — | `docker compose up --build` (C-10), simuladores `mvnw test`, Flutter | **NO EJECUTADO**: puertos prohibidos o fuera del diff | |

## R4-3 · Los 9 criterios de §10.3 (sobre la versión B)

| # | Criterio | Estado |
|---|---|---|
| 1 | Suite verde con Arquitectura, OE4 y SinPan | ✅ 254/0/0/1 (2.ª corrida; la 1.ª tuvo un fallo intermitente ajeno, R4-05) |
| 2 | Sonda de AC con 0 positivos no detectados en la guarda y el barrido | ✅ 27/27 en los dos. El contexto numérico de Codex lo cubre `DetectorPanTest`, que pasa |
| 3 | Tasas de falsos positivos archivadas; ningún hash o UUID de forma exacta marcado | ✅ Hash 0, UUID 0, `REF-16` 64,75 %, `S7B` 0 %, más los formatos de emisor real (R4-03) |
| 4 | De punta a punta: 0 PAN en las filas, los ledgers, el outbox y la API | ✅ en tarjetas, beneficiario, `mensaje_suiche`, auditoría y `event_publication`. Salvedad declarada: `pago_tdc.referencia_suiche` y la respuesta de `/pagos-tdc` conservan la referencia del suiche (R4.6-3, R4-04) |
| 5 | Llaves degeneradas: exit 1 sin el valor; `local,tls`, `docker` y `test` arrancan | ✅ |
| 6 | CORS canónico | ✅ |
| 7 | Beneficiario con 200 ilegible ⇒ 502 | ✅ |
| 8 | Mutantes de E-13…E-16 (y E-17) | ✅ 5/5 + M-ANCLA |
| 9 | E2E 34/34 y `backend/data` intacto | ✅ |

## R4-4 · Hallazgos

| ID | Sev. | Archivo:línea | Estado | Resumen |
|---|---|---|---|---|
| R4-01 | MEDIO (solo en la versión A) | `DetectorPan.java` de R4.2 + `ProcesadorPago.java:188` | **CERRADO por la adenda R4.8** (verificado: #5, #7, #8 y M-ANCLA) | Con las ventanas libres, un 28 % de las referencias **legítimas** del suiche del simulador quedaban como `[omitido: forma de PAN]` en dos ledgers inmutables (historial y auditoría), y se perdía trazabilidad para siempre. El día de la presentación habría afectado al primer pago (`S7B-20261201-000001`). En B: 0/60 000, y una prueba permanente lo protege |
| R4-02 | BAJO | `DetectorPan.java` (R4.8, `algunaVentanaEsPan`) y `-seg-cambios.md` R4.8 "Residual nuevo" | Abierto → **R8 (U-27)** con la lista correcta | **El residual declarado se queda corto.** R4.8 dice que un PAN 8-8 "solo… sí se detecta", pero **no se detecta**. Con la regla anclada, la guarda **no** ve un PAN impreso en grupos que no empiezan con 4 dígitos, **aunque esté solo**: `41111111 11111111` (8-8), 6-10, 5-5-6, 3-4-4-5, Amex 5-5-5. Tampoco ve un PAN agrupado 4×4 pegado a dígitos previos (`094111 1111 1111 1111`). Sí se detectan: contiguo, 4-x-…, 4-6-5 + CVV, `fecha-PAN` y pegado a letras. Ni la guarda ni el barrido cubren el salto de línea, `:` ni un PAN dentro de un hexadecimal de forma exacta (ya declarados en R4.6-2). **El barrido (oráculo) sí detecta** todos los formatos de grupos no convencionales, porque mira cualquier ventana. Son formatos impresos no convencionales: es un residual heurístico (U-27), no bloquea. Basta con corregir la frase en `-seg-cambios.md` y declarar la lista de `sonda-residual-auditor.adenda.log.txt` en R8 |
| R4-03 | INFO | `DetectorPan` en `ServicioTarjetas.java:135-136` | A R8 | **Impacto de los falsos positivos.** En la **demo y la app no hay impacto**: `TDC-<banco>-<8 hex>` 0/20 000, `S7B` 0/60 000, E2E sin descartes ni marcadores, y la app solo ve lo que devuelve el núcleo. Con un **emisor real**, en cambio, se descartarían tarjetas sin aviso al usuario (solo queda la auditoría): `REF-` de 16 dígitos 64,75 %, una referencia con número de cuenta de 20 dígitos 92,7 %, `TDC-<banco>-AAAAMMDD-NNNNNN` 47,75 %. En la integración con un banco real habría que pactar un formato de referencia opaco (alfanumérico) en el contrato |
| R4-04 | INFO | `pago_tdc.referencia_suiche`; `POST`/`GET /pagos-tdc` | Declarado (R4.6-3) | Confirmado ejecutando: si el suiche devuelve una referencia con forma de PAN, el pago y la API la conservan. Los dos ledgers sí la ocultan |
| R4-05 | INFO (preexistente) | `PruebaIntegracion.registrar` (cédula aleatoria) + `SistemasExternosFalsos.kycFalso` (`…666` ⇒ rechazado) | S4 | Prueba intermitente: ~0,1 % por usuario creado. Hizo fallar una vez la suite B (`CofreProtectorIntegracionTest:109`). Arreglo: excluir las terminaciones `666` en el generador |
| R4-06 | INFO | `SinPanIntegracionTest.tieneFormaDePan` | — | El barrido sigue mirando cualquier ventana, así que es un superconjunto, como debe ser un oráculo. Pero marcaría el 28 % de las `S7B` reales si se corriera sobre una BD con datos del simulador real. Hoy no pasa (el suiche falso usa `S7B-TEST-n`). Hay que tenerlo en cuenta si alguien lo reutiliza contra el E2E |

**Cerrados en esta ronda (verificado):**
- C-17 (R3-01, ALTO): todas las ventanas de R3-01 se detectan en la guarda y en el barrido, y quedan fuera de las filas, los ledgers y la API de tarjetas y beneficiario.
- C-18 (R3-02): llaves degeneradas rechazadas.
- C-16 residual: CORS canónico.
- C-19 (R3-03): 200 ilegible ⇒ 502.
- C-20/E-17: la referencia del suiche no llega a los dos ledgers.

## R4-5 · Veredicto final

**APROBADO CON OBSERVACIONES** sobre la versión B (adenda R4.8). No quedan CRÍTICO, ALTO ni MEDIO abiertos.

**Pendientes, a R8 o documentados por U-27/U-28:**
- R4-02 (BAJO): corregir el residual declarado y listar los formatos no convencionales;
- R4-03 (tasas de falsos positivos con emisores reales);
- R4-04 (`pago_tdc` y la respuesta de la API);
- R4-05 (prueba intermitente del KYC);
- R4-06;
- los INFO de rondas anteriores (R2-04, R3-04, R3-06, C-07, C-08) y C-10 (`compose`, Ola 3).

La versión A, por sí sola, habría quedado en APROBADO CON OBSERVACIONES **con un MEDIO abierto** (R4-01), que no se puede dejar en un ledger inmutable. La adenda era necesaria y está verificada.
