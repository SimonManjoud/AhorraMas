# 2026-11-26-s3-seg · Cierre del Líder (Fase D): consolidación del paquete Seguridad en código (R6 + R7)

| Campo | Valor |
|---|---|
| Paquete | Seguridad: R6 (TLS opt-in, secretos con fallo rápido, prueba "sin PAN") y R7 (CORS por lista de orígenes, `/error` sin detalles). Entrega: `2026-11-26-s3-seg-cambios.md` |
| Auditorías consolidadas | Auditor-Claude: **RECHAZADO** formal, sin bloqueantes (CRÍTICO 0 · ALTO 0 · MEDIO 2 · BAJO 4 · INFO 4). Codex: **sin informe** (cortado, U-16). Su nota parcial (U-16) se usa como insumo, **no** como veredicto |
| Ronda | 1 y **2 + consolidación con Codex** (ver §9) |
| Veredicto de la ronda 1 (histórico) | OBSERVADO: correcciones E-1…E-6 |
| Veredicto de la ronda 2 (histórico) | OBSERVADO: C-12/C-13 (ALTO) y C-14…C-16 (MEDIO) → E-7…E-12 (§9) |
| **Veredicto vigente del ciclo (final)** | **APROBADO CON OBSERVACIONES (doble), completo.** Codex auditó también la adenda R4.8 (APROBADO CON OBSERVACIONES), así que deja de estar `PENDIENTE_DE_AUDITORIA_EXTERNA`. El residual va a R8. Ver §11 y §11.6 |
| Veredicto de la ronda 3 (histórico) | **OBSERVADO, en la ronda final (U-27/U-28).** C-14 y C-15 cerrados. Sigue abierto **C-17 (ALTO**, un PAN agrupado junto a otros dígitos escapa a la guarda y al barrido, = Codex H-02/H-03 y AC R3-01**)**, más C-18 (MEDIO, llaves degeneradas) y C-16 residual (MEDIO, CORS). Correcciones **E-13…E-16**. Tras la re-auditoría doble, el residual heurístico se documenta como aceptado, sin más rondas. Ver §10 |
| Tope alcanzable | Con las dos auditorías (U-22): **APROBADO (doble)**. El tope `PENDIENTE_DE_AUDITORIA_EXTERNA` de U-16 ya no aplica |
| Autor | Líder (subagente Claude). No edité código. El único archivo que escribí es este |
| Fecha | 2026-11-27 · plazo de la entrega: dom 2026-11-29 23:59 |

---

## 1 · Contexto leído

- `CLAUDE.md` y `AGENTS.md` completos. `README.md` (arranque, Docker, pruebas), `PRODUCT.md` (Evidence on Hand), `DESIGN.md` (cabecera y tokens: este paquete no tiene UI), `docs/arquitectura.md` completo (R-02 en `:113`, limitaciones §8), `docs/contrato-api.md` §9 y `docs/contrato-simuladores.md` §3.
- `2026-11-26-s3-contexto-mesa.md`, `2026-11-26-s3-decisiones.md` (U-01…U-20; mandan **U-16** y **U-20**), plan §5 D-10/D-11 y §6 R6/R7/R10, y como referencia de formato `2026-11-26-s3-ia-cierre.md`.
- Paquete: `2026-11-26-s3-seg-cambios.md` y `2026-11-26-s3-seg-auditoria-claude.md`, completos.
- **Código abierto y verificado por mí** antes de resolver:
  - `compartido/seguridad/ValidadorSecretos.java` completo (`:44`, `:49-53`, `:75-76`, `:85`, `:91`, `:99`, `:102`).
  - `backend/src/main/resources/application.yml` completo (`:10-11`, `:13-15`, `:54-63`, `:73`, `:89-106`).
  - `backend/src/test/resources/application-test.yml` completo (`:4-10`).
  - `compartido/seguridad/SeguridadConfig.java` completo (`:44-47`, `:80-99`).
  - `ServicioTokens.java:55-57` y `ServicioCifrado.java:36,83`: los consumidores decodifican el valor crudo con `Base64.getDecoder()`.
  - `ConfiguracionSeguraTest.java:29-31` (las "llaves OK" de las pruebas unitarias **son las mismas** de `application-test.yml`) y `:158-166`.
  - `SinPanIntegracionTest.java` completo; `SistemasExternosFalsos.java:55-60` (el emisor falso solo entrega `"TDC-0902-…"` y `"7781"`); `V4__pagos.sql:18-31` (`ref_tarjeta_emisor VARCHAR(80)`).
  - `pagos/aplicacion/ServicioTarjetas.java:39-55`: único punto de ingreso de las tarjetas del emisor (`repo.guardarTarjeta` en `:45`).
  - `BaseDatosEmbebidaConfig.java` (con BD embebida el `DataSource` usa `postgres` y no lee `spring.datasource.*`), `HubIntegracionesConfig.java:19,44` y `OAuthController.java:72-83` del simulador (solo exige que la huella exista).
  - `backend/Dockerfile` (el `ENTRYPOINT` no fija perfil), `docker-compose.yml` (fija `SPRING_PROFILES_ACTIVE: docker` y las credenciales de BD), `backend/pom.xml:163` (`spring-boot-maven-plugin` sin configuración), `.github/workflows/ci.yml` y `scripts/devsecops_local.sh` (el núcleo solo arranca con `./mvnw` o por `docker compose`).
- **Reproducción propia (scratchpad, fuera del repo):** con `java B64.java`, la llave JWT de desarrollo **sin relleno** (`…MDAwMA`) y con el último carácter **no canónico** (`…MDAwMB==`) decodifican a los **mismos 49 bytes** que la original, pero su SHA-256 textual cambia (`9b6df1335169…` y `b31ef683ac65…` frente a `006d7ef6e1f7…`). El validador compara la huella del **texto** (`:102`), así que las dos variantes eluden el rechazo, y los consumidores las aceptan. **Verificado ejecutando.**

## 2 · Límites de ejecución considerados

| Evidencia | Carpintero | Auditor-Claude | Codex (nota parcial) | Cómo la pondero |
|---|---|---|---|---|
| `backend ./mvnw -B test` | 127 / 0 / 0 / 1 omitida | 127 / 0 / 0 / 1 omitida, en copia aislada | NO EJECUTADO (sin informe) | Coinciden: válida |
| Fallo rápido (`prod` sin llaves, con llaves de desarrollo) | exit 1, 0 líneas de Hikari/Flyway/Tomcat | Reproducido con el JAR (#6, #7) | — | Válida |
| Vías que eluden el validador | Declaró el riesgo de `docker` (riesgo 1) | `prod,docker` (#9) y llaves de prueba (#10) **pasan** | Reprodujo 3 vías: Base64 sin relleno, llaves de prueba publicadas, `prod` + `local/docker/test` | Tres fuentes independientes, más mi reproducción de la vía Base64: **hecho establecido** |
| TLS (`openssl`, ALPN, HSTS) | Ejecutado | Ejecutado, con más suites (#12-#20) | — | Válida |
| CORS y `/error` | Ejecutado + control negativo | Ejecutado + controles negativos en los dos sentidos (#3, #4, #23, #25) | Confirmó `spring.web.error.*` en los JAR 4.1.2 | Válida |
| E2E | 34/34 | 34/34 (18080/18090) | — | Válida |
| `docker compose up --build` | NO EJECUTADO (D-4) | NO EJECUTADO (puertos) | — | **Criterio del plan R6 pendiente → Ola 3** (§6.3) |
| Tablero en navegador | — | NO EJECUTADO (equivalente con cabeceras reales) | — | Aceptado como equivalente; se repite en la Ola 3 si hay navegador |

Confianza: **alta** en los hallazgos (todos verificados en código y, los del validador, reproducidos ejecutando por dos auditores y por mí).

---

## 3 · Hallazgos consolidados

Deduplicación por `archivo:línea` + regla. Origen: **AC** = Auditor-Claude; **CX-n** = nota parcial de Codex (U-16): CX-1 Base64 sin relleno, CX-2 llaves de prueba publicadas, CX-3 `prod` combinado con perfiles locales, CX-4 confirmación de `spring.web.error.*`.

| ID | Origen | Severidad final | Archivo:línea | Regla | Estado |
|---|---|---|---|---|---|
| **C-01** | AC H-01 (MEDIO) | MEDIO | `SinPanIntegracionTest.java:23,32-39,62-71`; `SistemasExternosFalsos.java:58`; `V4__pagos.sql:23`; `ServicioTarjetas.java:44-45` | R-02, CP-SEG-05, AGENTS §2.G | Corregir → **E-1** |
| **C-02** | AC H-02 (MEDIO, preexistente) + U-20 | MEDIO | `application.yml:13-15`, `:73`; `ValidadorSecretos.java:38-42` | CLAUDE.md §4.10, CP-ISO-02 | Corregir (U-20) → **E-2** |
| **C-03** | CX-1 + CX-2 + CX-3 + AC H-03 (BAJO) + AC H-04, parte combinación (BAJO) + AC H-05 (BAJO) | **MEDIO** | `ValidadorSecretos.java:49-53`, `:75-76`, `:91`, `:99`, `:102`; `application-test.yml:6-10` | D-11 (control ejecutable), §4.10 | Corregir (U-20) → **E-3**. Ver §4.1 |
| C-04 | AC H-04, parte perfil por defecto (BAJO) | BAJO | `application.yml:10-11`; `backend/Dockerfile` (`ENTRYPOINT`); `ConfiguracionSeguraTest.java:165-166` | Valores seguros por defecto | Fix preferido o justificación → **E-4** |
| C-05 | AC H-06 (BAJO; el Carpintero lo declaró en su riesgo 6) | BAJO | `SeguridadConfig.java:87-89` | AGENTS §2.G | Corregir → **E-5** |
| C-06 | AC H-09 (INFO) + AC H-10 (INFO) | INFO | Suite del núcleo (aviso de Surefire); `generar_certificado_dev.sh:37-46` | — | Opcional → **E-6** |
| C-07 | AC H-07 (INFO) | INFO | perfil `tls` (`application.yml:138-169`) | — | Redacción en R8 (§6.2) |
| C-08 | AC H-08 (INFO, preexistente) | INFO | `/error` de Spring Boot | Contrato `{codigo, mensaje, detalles}` | Sin acción en S3. Se anota como mejora para S4 |
| C-09 | Desviación D-1 del Carpintero; AC #2-#4 y §6; CX-4 | **Confirmación (no es hallazgo)** | `application.yml:29-37` | E-09 del plan | **Correcta.** Ver §4.3 |
| C-10 | Criterio del plan R6 sin ejecutar (D-4 del Carpintero, AC §7.3) | Pendiente de verificación | `docker-compose.yml` | Criterios de R6 | Ola 3 / R5 (§6.3) |

**Bloqueantes (unión de CRÍTICO y ALTO): ninguno.** Las correcciones obligatorias son por MEDIO (C-01, C-02, C-03), que no tienen justificación aceptada: U-20 ordena corregir C-02 y C-03, y el usuario no aceptó C-01 como deuda.

---

## 4 · Desacuerdos y su resolución

### 4.1 · C-03: vías que eluden el validador (AC: tres BAJO por separado; Codex: sin severidad, nota parcial) → **MEDIO consolidado**

- **Postura de Auditor-Claude:** H-03 (llaves de prueba aceptadas en `prod`), H-04 (`prod,docker` aceptado) y H-05 (`strip()` solo en el validador) son BAJO, cada uno por separado.
- **Nota de Codex:** reprodujo tres vías por las que el validador acepta llaves públicas fuera de desarrollo. No asignó severidad porque no llegó a escribir el informe.
- **Verificación en código y ejecutando:**
  1. **Base64 sin relleno y no canónico.** El validador decodifica en `:91` (Java acepta la entrada sin `=` y no exige ceros en los bits sobrantes) y compara la huella del **texto** en `:102`. Mi reproducción (§1) confirma que las dos variantes eluden el rechazo y que los consumidores (`ServicioTokens.java:57`, `ServicioCifrado.java:36,83`) obtienen la misma llave. Por el mismo motivo, la comparación de llave repetida (`:99`) también se elude con variantes de texto.
  2. **Llaves de prueba publicadas.** `HUELLAS_DESARROLLO` (`:49-53`) tiene solo las 4 de `application.yml`. Las 4 de `application-test.yml:6-10` también están en Git y `prod` las acepta (AC #10).
  3. **Combinación de perfiles.** `:75-76` considera "desarrollo" cualquier lista que contenga `local`, `docker` o `test`, así que `prod,docker` desactiva el control (AC #9).
  4. **Espacios.** El `strip()` de `:91/:99/:102` hace que una llave con `\n` final pase el validador y falle después en los consumidores, ya abierta la BD (AC H-05). Esto contradice el objetivo de fallar antes.
- **Resolución: MEDIO.**
  - Tomados juntos, no son cuatro detalles. El control "llaves de desarrollo prohibidas fuera de desarrollo" (D-11, que el Carpintero hizo ejecutable) se elude por **cuatro vías triviales y reproducibles**.
  - R8 lo presentaría como control efectivo de CP-ISO-02. Hoy eso **sobreestima la evidencia** (CLAUDE.md §4.8).
  - Es seguridad, con duda razonable, así que prevalece la severidad mayor (CLAUDE.md §6).
  - U-20 ya ordena corregirlo, así que la severidad no cambia el trabajo. Sí cambia el veredicto: no puede cerrarse como observación BAJO.

### 4.2 · C-01: ¿el núcleo debe **rechazar** una referencia de tarjeta con forma de PAN? (pregunta abierta de AC H-01) → **Sí**

- **Hoy:** `ServicioTarjetas.java:44-45` guarda lo que mande el emisor en `ref_tarjeta_emisor VARCHAR(80)` (`V4:23`), sin mirar el valor. R-02 descansa en que el emisor respete el contrato (`refTarjeta` opaca).
- **Decisión:** el núcleo **descarta** (no persiste) toda tarjeta cuya `refTarjeta` contenga una secuencia de 13 a 19 dígitos que pase Luhn.
  - Registra un WARN y un evento de auditoría **sin el valor**.
  - Las demás tarjetas del mismo emisor se guardan normalmente.
- **Por qué** (defensa académica):
  1. R-02 dice "nunca PAN". Un núcleo que confía a ciegas en un tercero no lo garantiza: lo delega.
  2. Es la misma frontera de confianza que U-14 aplicó al archivo del suiche: el contenido externo no es confiable.
  3. Es el control mínimo que hace que el barrido de contenido (E-1 b) tenga un resultado esperado de **cero**. Sin él, la prueba con estímulo tendría que fallar.
  4. Alcance PCI: si un PAN llegara a la BD, el núcleo entraría en el alcance que el concepto (§8) dice reducir.
- **Costo:** bajo. Es una función pura de dominio, se usa en un solo punto de ingreso y no requiere migración.

### 4.3 · C-09: desviación D-1 hacia `spring.web.error.*` → **correcta; no es hallazgo**

- En Spring Boot 4.1.2, `server.error.*` está retirada (`deprecation.level = error`, reemplazo `spring.web.error.*`, desde 4.0.0). Lo verificaron Auditor-Claude en los metadatos de los JAR (AC #2) y Codex (CX-4).
- La prueba discrimina en los dos sentidos: con `spring.web.error.include-message=always` falla y con la clave vieja pasa (AC #3, #4).
- El plan original (`server.error.include-message: never`) **tampoco** habría tenido efecto. **Se corrige el plan, no el código:** la nota E-09 del plan y el STRIDE/OWASP (R8) deben decir que la fuga no ocurría en Boot 4 y que la configuración vigente es `spring.web.error.*` con su prueba de no regresión.

### 4.4 · C-02: ¿deuda fuera de alcance o corrección? (AC: MEDIO que no condiciona su veredicto) → **corrección dentro del paquete (U-20)**

- Auditor-Claude lo registró como preexistente, fuera del alcance de D-11.
- El usuario decidió corregirlo (U-20), así que entra en la Fase E de este paquete y condiciona el cierre como cualquier MEDIO.

---

## 5 · Correcciones para el Carpintero-A (Fase E), priorizadas

**Reglas comunes:**
- Solo el Carpintero-A ejecuta Maven en el repo principal (orden de la mesa: SQL → Conciliación → **Seguridad** → H-15).
- No usar `backend/data/`. El E2E va con BD embebida desechable en el scratchpad.
- Sin migraciones nuevas: ninguna de estas correcciones las necesita.
- Ningún mensaje, log o evidencia puede contener el valor de una llave, contraseña o huella.
- Entrega: sección **"Ronda 2 (Fase E)"** en `2026-11-26-s3-seg-cambios.md`, con evidencia real (comando → resultado), controles negativos y los riesgos que queden.

### P1 · Obligatorias (MEDIO)

**E-1 · Prueba "sin PAN" con estímulo real + guarda en el ingreso (C-01, R-02, CP-SEG-05)**
- **(a) Guarda de dominio.** Una función pura en `pagos/dominio` (por ejemplo `DetectorPan`) detecta en un texto una secuencia de 13 a 19 dígitos que pase Luhn:
  - contiguos, o en grupos de 4 separados por espacio o guion;
  - limitada por caracteres no alfanuméricos, para no confundir tramos de un hash hexadecimal.

  `ServicioTarjetas.tarjetas` (`:44-45`) la aplica a `refTarjeta` antes de `guardarTarjeta`. Si coincide:
  - **no** guarda la tarjeta y sigue con las demás;
  - registra un WARN sin el valor;
  - escribe en auditoría `TARJETA_EMISOR_DESCARTADA`, con institución y motivo, sin el valor ni la referencia.

  Agrega una prueba unitaria del detector con casos positivos (`4111111111111111`, `TDC-4111111111111111`, `4111-1111-1111-1111`) y negativos (Luhn inválido, 12 dígitos, un hash SHA-256 hexadecimal, `TDC-0902-abc123`, una cédula).
- **(b) Estímulo en integración.** En `SistemasExternosFalsos`, un emisor o banco de prueba que devuelva, junto a una tarjeta normal, una tarjeta con `refTarjeta = "4111111111111111"`. Prueba `SinPanIntegracionTest#elNucleoNoPersisteNiDevuelveUnPanAunqueElEmisorLoEnvie`:
  - `GET /api/v1/tarjetas` devuelve la tarjeta normal y no la trampa;
  - `pagos.tarjeta_credito` no tiene la trampa;
  - existe el evento de auditoría sin el valor.
- **(c) Barrido del contenido persistido.** Prueba `#ningunValorGuardadoTieneFormaDePan`, ejecutada **después** de un recorrido F1 + F2 completo: tarjetas, beneficiario, pago capturado y conciliación.
  - Recorre **todas** las columnas `text`, `varchar`, `char`, `json` y `jsonb` de los esquemas del núcleo (`ESQUEMAS`) **y** de `public.event_publication` (cargas serializadas de eventos). Eso incluye explícitamente `pagos.tarjeta_credito.ref_tarjeta_emisor`, `pagos.mensaje_suiche` y `auditoria.evento`.
  - Espera **cero** coincidencias con el detector.
  - Usa una implementación de Luhn propia de la prueba, independiente de la de producción.
  - No hay exclusiones por defecto. Si alguna resulta inevitable, se lista en la prueba con su motivo, y se reporta en `-cambios.md`.
- **(d) Columnas.** Amplía los fragmentos prohibidos con `nro` + `tarjeta`/`tdc`, `tarjeta_numero`, `bin` y `numero` en tablas `tarjeta*`. Cualquier columna existente que choque se lista y se justifica.
- **(e) Recomendado:** una prueba de adaptador de `EmisorTarjetasHttp` con `MockRestServiceServer`, cuya respuesta traiga un campo extra `"numero": "4111111111111111"`. Demuestra que el campo se ignora en la deserialización.
- **Prueba de regresión exigida (controles negativos, reportados en `-cambios.md`):**
  - **M1:** quitar la guarda ⇒ fallan (b) y (c).
  - **M2:** exponer `refTarjeta` en `VistaTarjeta` sin la guarda ⇒ falla (b).
  - **M3:** insertar un PAN de prueba en una columna inocua (por ejemplo `alias_usuario`) dentro de la prueba ⇒ (c) lo detecta. Puede quedar como autoprueba permanente del barrido.
- **Contrato:** `docs/contrato-simuladores.md` (tarjetas del emisor) declara que el núcleo descarta una `refTarjeta` con forma de PAN.

**E-2 · Credenciales de BD y huella mTLS fuera del perfil base (C-02, U-20)**
- **Configuración:**
  - En `application.yml` (base), `spring.datasource.url|username|password` pasan a `${AHORRA_DB_URL}`, `${AHORRA_DB_USER}` y `${AHORRA_DB_PASSWORD}`, sin valor por defecto.
  - `ahorra.integraciones.huella-certificado-mtls` pasa a `${AHORRA_HUELLA_MTLS}`, sin valor por defecto (el nombre de la variable puede variar si se justifica).
  - Los valores de desarrollo actuales van al documento `"local | docker"`, sobrescribibles por variable.
  - `application-test.yml` recibe una huella **propia de prueba**.
  - `docker-compose.yml` no se toca: el perfil `docker` trae los valores de desarrollo y compose ya fija la BD.
- **Validador:**
  - Exige la presencia de la contraseña de BD solo cuando `ahorra.base-datos-embebida.habilitada` no es `true`. Con BD embebida, el `DataSource` no usa esas propiedades (`BaseDatosEmbebidaConfig.java:47-53`).
  - Exige siempre la presencia de la huella.
  - Fuera de desarrollo rechaza los valores publicados: contraseña `ahorramas`, huella `SHA256:AHORRA-MAS-DEV-CLIENT-CERT` y la huella de prueba.
  - Ninguna de estas comprobaciones exige Base64 (no son llaves).
- **Pruebas:**
  - `ConfiguracionSeguraTest#elPerfilBaseNoTraeCredencialesDeDesarrollo`: recorre el documento base y falla ante cualquier `${…:valor}` en propiedades `*password*|*secreto*|*clave*|*huella*`.
  - Casos del validador: falta, valor publicado en `produccion` y aceptado en `local`/`docker`/`test`.
  - Arranque real en `produccion` sin las nuevas variables: exit 1 con los nombres de las variables y sin valores.
- **Criterios:**
  - `./mvnw spring-boot:run` (perfil local) arranca.
  - El perfil `docker` arranca sobre una BD embebida desechable, igual que en la ronda 1 (#17).
  - Suite completa verde y E2E 34/34.
  - Se actualiza `2026-11-26-s3-proteccion-datos.md:103`. Lo hace el Carpintero-B en R8: la línea ya no debe decir "por defecto `ahorramas`".

**E-3 · Validador sin vías de elusión (C-03, U-20, CX-1…CX-3, AC H-03/H-04/H-05)**
- **Normalización:** las huellas de llaves publicadas y la comparación de llave repetida se calculan sobre los **bytes decodificados** (SHA-256 de los bytes), no sobre el texto. Eso cierra a la vez la variante sin relleno y la no canónica.
- **Espacios:** el validador **rechaza** cualquier espacio en blanco, interior o en los extremos (`\n` final incluido), con el mensaje "contiene espacios o saltos de línea". Se elige rechazar en vez de normalizar en los consumidores porque `ServicioTokens` y `ServicioCifrado` decodifican el valor crudo: validador y consumidores deben aceptar exactamente lo mismo.
- **Llaves publicadas:** el conjunto incluye las 4 de desarrollo **y** las 4 de `application-test.yml`. Una prueba de guarda lee **los dos YAML** y falla si algún valor no está reconocido, así una rotación futura no deja huecos.
- **Combinación de perfiles:** si hay activo un perfil fuera de `{local, docker, test, tls}` **junto con** uno de desarrollo, el arranque falla con "combinación de perfiles no permitida" y nombra los perfiles (no son secretos). `local,tls` sigue permitido. `tls` solo no cuenta como desarrollo (se mantiene AC #8).
- **Pruebas unitarias.** En `produccion` se rechazan:
  - la llave de desarrollo sin relleno;
  - con el último carácter no canónico;
  - con `\n` final;
  - con espacio inicial;
  - cada llave de prueba;
  - `prod,docker`, `prod,local` y `produccion,test`.

  Se aceptan `local,tls` y `docker`.

  **Atención:** las "llaves OK" de `ConfiguracionSeguraTest.java:29-31` son las de `application-test.yml` y ahora serán rechazadas en `produccion`. Las pruebas que necesiten llaves válidas fuera de desarrollo deben **generarlas en tiempo de ejecución** (`SecureRandom`). Cualquier literal en el repositorio es una llave publicada.
- **Prueba de regresión exigida:**
  - Arranque real del JAR en `prod` con la llave JWT de desarrollo **sin relleno** ⇒ exit 1 antes de Hikari, sin el valor en el log.
  - Lo mismo con `prod,docker` y las llaves de desarrollo.
  - Lo mismo con las llaves de prueba.
  - Evidencia en `2026-11-26-s3-evidencias/tls/ronda2/` como `.log.txt`.
  - Control negativo: volver a comparar el texto ⇒ falla la prueba de "sin relleno".

### P2 · BAJO (fix, o justificación en `-cambios.md`)

**E-4 · Sin perfil, el JAR no arranca en modo demo (C-04)**
- **Preferido:**
  - quitar `spring.profiles.default: local` de `application.yml:10-11`;
  - fijar el perfil de `./mvnw spring-boot:run` con una **propiedad Maven** `<spring-boot.run.profiles>local</spring-boot.run.profiles>` en `<properties>` del `pom.xml`, **no** con `<configuration><profiles>` en el plugin. La configuración explícita del plugin anularía `-Dspring-boot.run.profiles=local,tls`, que usan el script de certificados y la evidencia TLS.
- Así el README sigue igual, y el JAR o la imagen sin perfil fallan rápido.
- Corregir el comentario engañoso de `ConfiguracionSeguraTest.java:165-166`.
- **Prueba:** `#sinPerfilElJarNoUsaLlavesDeDesarrollo` (arranque real sin perfil ⇒ exit 1).
- **Verificar:** `./mvnw spring-boot:run`, `-Dspring-boot.run.profiles=local,tls` y el E2E.
- Si algo del flujo de demo depende del perfil por defecto, se justifica y el hallazgo queda BAJO abierto.

**E-5 · Prueba del rechazo de `*`/`null` en CORS (C-05)**
- Prueba unitaria en el paquete `compartido.seguridad` con `MockEnvironment`: `cors-origenes[0]` = `*`, `null`, ` null ` (con espacios), `http://*.x` y `NULL` ⇒ `IllegalStateException`. El origen exacto es válido.
- Antes de escribir el caso `NULL`, verifica en el JAR de Spring Framework si `CorsConfiguration.checkOrigin` compara sin distinguir mayúsculas. Si es así, cambia `SeguridadConfig.java:87` a `equalsIgnoreCase("null")` (fix de una línea).
- **Control negativo:** quitar la línea `:87-89` ⇒ falla la prueba.

**E-6 · Opcional (C-06)**
- Mover `umask 077` antes del `mkdir` en `generar_certificado_dev.sh`.
- Cerrar el contexto en la prueba de arranque fallido de `ConfiguracionSeguraTest` para reducir el aviso de Surefire.
- Si no se hacen, basta una línea de justificación.

---

## 6 · Lo que no es Fase E de código (se registra para no perderlo)

1. **R8 (Carpintero-B):** STRIDE y protección de datos deben:
   - citar la prueba "sin PAN" como evidencia de CP-SEG-05 **solo después** de E-1;
   - describir D-1 correctamente (§4.3);
   - redactar HSTS como evidencia de configuración, no de protección efectiva con certificado autofirmado (C-07);
   - declarar como riesgo residual que el perfil `docker` es de demo y acepta llaves de desarrollo por diseño;
   - mantener el TLS opt-in y la ausencia de *pinning*.
2. **R10:**
   - `README.md`: variables obligatorias fuera de desarrollo (`AHORRA_DB_*`, huella mTLS, 4 llaves), perfil `tls` y conteos reales.
   - `docs/arquitectura.md:113` (fila R-02): añadir "el núcleo descarta una referencia del emisor con forma de PAN".
3. **Ola 3 / R5:** `docker compose up --build` arranca (criterio pendiente del plan R6, C-10). Se ejecuta junto con el DAST autenticado.
4. **Mejora S4 (C-08):** un `ErrorController` propio que responda `/error` con `{codigo, mensaje, detalles}`.

---

## 7 · Re-auditoría (ronda 2) por Auditor-Claude

Codex no participa (U-16). Auditor-Claude re-audita **el nuevo diff** en una copia aislada tomada al recibir la "Ronda 2" del Carpintero. Lo hace con puertos 18080/18090 y una BD embebida nueva en el scratchpad. Condiciones para levantar OBSERVADO:

1. Suite completa del núcleo verde (0 fallos, 0 errores), con `ArquitecturaTest` y OE4 incluidos.
2. **E-1:** los mutantes M1, M2 y M3 hacen fallar las pruebas, ejecutados por el auditor. El barrido corre después de F1 + F2 y no tiene exclusiones sin justificar.
3. **E-2 y E-3:** el auditor reproduce con el JAR las tres vías de Codex (sin relleno, llaves de prueba, `prod,docker`), más una llave con `\n` final y la contraseña o huella publicadas en `prod`. En todos los casos: **exit 1 antes de Hikari** y 0 apariciones del valor en el log.
4. Siguen arrancando `local` (sin argumentos, vía `./mvnw spring-boot:run`), `local,tls`, `docker` (BD embebida desechable) y `test` (suite). El E2E da 34/34.
5. **E-4, E-5 y E-6:** fix verificado, con control negativo en E-5, o justificación aceptable.
6. Veredicto esperado: **APROBADO CON OBSERVACIONES** de Auditor-Claude ⇒ estado del ciclo **`PENDIENTE_DE_AUDITORIA_EXTERNA`**, con C-06/C-07/C-08 y C-10 listados como pendientes.

## 8 · Veredicto

**OBSERVADO** (ronda 1).
- No hay bloqueantes CRÍTICO ni ALTO.
- Tres MEDIO sin justificación aceptada (C-01, C-02, C-03) exigen E-1, E-2 y E-3.
- R6 y R7 están bien encaminados y verificados en lo esencial: TLS 1.2/1.3 solo con AEAD, fallo rápido antes de la BD, CORS por origen exacto que además bloquea la escritura cruzada a `/demo/**`, y `/error` sin detalles con la clave correcta de Boot 4.
- Cuando la ronda 2 se cierre, el estado máximo es **`PENDIENTE_DE_AUDITORIA_EXTERNA`**.

> **Nota (§9):** este veredicto queda reemplazado por la ronda 2 y la consolidación con Codex.

---

## 9 · Ronda 2 + Consolidación con Codex (U-22) · 2026-11-27

### 9.0 · Insumos y forma de pesarlos

| Auditoría | Veredicto | Qué ejecutó | Qué no ejecutó |
|---|---|---|---|
| **Auditor-Claude** («Ronda 2» de `-seg-auditoria-claude.md`) | APROBADO CON OBSERVACIONES (0 · 0 · 0 · 3 BAJO · 3 INFO) | Suite 193/0/0/1; 11 mutantes aislados (todos mueren); 13 arranques reales del JAR (los 11 del cierre con exit 1 y 0 valores en el log); `local` sin argumentos, `local,tls` y `docker`; E2E 34/34; `backend/data` intacto (firma igual antes y después) | `docker compose` |
| **Codex** (`-seg-auditoria-codex.md`) | RECHAZADO (0 CRÍTICO · 4 ALTO · 1 MEDIO) | 33/33 sin BD; JAR sin perfil con exit 1; inspección de los JAR (Boot 4.1.2, Spring Web 7.0.10, Nimbus, JDK) con `javap` | Integración, E2E y TLS (no tuvo PostgreSQL) |

**Cómo los peso:** los hallazgos de Codex son de código y de bytecode, no de ejecución integrada. Los verifiqué yo en el código antes de resolver.

**Se confirma lo cerrado en la ronda 1:** C-01…C-06 quedan cerrados por E-1…E-6, verificados por Auditor-Claude ejecutando. Codex confirma en sus "Controles verificados" el perfil base de U-20, las equivalencias Base64, las combinaciones de perfiles, el aislamiento tras el incidente del §8 y TLS/`/error`.

### 9.1 · Verificación propia y resolución de severidades

Criterio: R-02 y §4.10 son seguridad, así que en caso de duda prevalece la severidad mayor (CLAUDE.md §6). La pondero con la **explotabilidad real** y la **reversibilidad** del daño.

**C-12 · Codex H-03 (ALTO) + AC R2-02 (BAJO) → ALTO: el titular y `ultimos4` del beneficiario entran sin validar**

- **Código:** `ServicioTarjetas.java:69-76`.
  - `repo.confirmarTitular(idTarjeta, b.titular())` persiste el texto del suiche (`titular_confirmado VARCHAR(120)`).
  - `auditoria.registrar(…, Map.of("ultimos4", b.ultimos4()))` lo escribe en `auditoria.evento`, que es **append-only** (R-10).
  - Los dos se devuelven en la API.
  - Ninguno pasa por `DetectorPan` ni por `^\d{4}$`.
- **Por qué ALTO y no BAJO:** si el suiche (externo, fuera de la frontera de confianza) devuelve un PAN en `ultimos4` o en `titular`, el PAN queda en un **ledger inmutable**, que no se puede borrar (la corrección por reverso no elimina el dato). Viola R-02 de forma **irreversible**.
  - La probabilidad es baja: hace falta un fallo del suiche. Pero es el mismo criterio con el que se trató en Conciliación un error de la contraparte que mueve dinero.
- Además, un `ultimos4` nulo provoca un NPE en `Map.of` ⇒ 500.

**C-13 · Codex H-02 (ALTO) + AC R2-01 (BAJO) → ALTO: `DetectorPan` y el barrido comparten puntos ciegos**

- **Código:** `DetectorPan.java:14-29` reconoce de 13 a 19 dígitos contiguos o 4 grupos de 4. **No** reconoce:
  - Amex 4-6-5;
  - los separadores `.` y `/`;
  - un PAN pegado a letras (`TDC4111…`).

  El barrido (`SinPanIntegracionTest.java:43`) **copia** la misma expresión de candidatos, así que no es un oráculo independiente (AGENTS §2.G).
- **Por qué ALTO:** la referencia que se escapa se guarda en `ref_tarjeta_emisor` y viaja en la solicitud al suiche. `ProcesadorPago.java:76,83` registra el `envio` en `pagos.mensaje_suiche`, que también es append-only. Mismo argumento que C-12: si falla el emisor, el PAN queda en un ledger inmutable. Es el control que R8 declara para CP-SEG-05.

**C-14 · Codex H-04 (ALTO) → MEDIO: un error HTTP del emisor puede dejar su cuerpo en el log**

- **Código:** `EmisorTarjetasHttp.java:21-25` usa `retrieve()` con el manejador de estado por defecto. Codex confirmó con `javap` que el mensaje de la excepción incluye el cuerpo de la respuesta.
  - `ServicioTarjetas.java:61-63` registra `e.getMessage()` en WARN.
- **Por qué MEDIO:** el destino es un **log** rotativo, no un ledger inmutable ni una respuesta de la API. Además requiere que el emisor ponga datos de tarjeta en el cuerpo de un error. Es un riesgo real (PCI: no hay PAN en los logs), pero reversible y de menor alcance que C-12 y C-13.

**C-15 · Codex H-01 (ALTO) → MEDIO: equivalencias de llave efectiva en HMAC**

- **Código:**
  - El validador compara el SHA-256 de los bytes decodificados (`ValidadorSecretos.java:129-143`).
  - HmacSHA256 (JCA) rellena con ceros las llaves de menos de 64 bytes y aplica un hash a las de más.
  - Solo `jwt-secreto` (`ServicioTokens.java:56-57`) y `clave-indice` (`ServicioCifrado.java:36`) son HMAC. `clave-pii` y `clave-boveda` pasan por `derivar` = SHA-256 de todos los bytes (`ServicioCifrado.java:82-87`), así que no tienen equivalencias.
- **Vía real:** la llave JWT de desarrollo (49 bytes) **más ceros finales**, hasta 64 bytes, es la misma llave HMAC y tiene otra huella. La vía de llaves de más de 64 bytes exigiría una preimagen de SHA-256: inviable.
- **Por qué MEDIO:** no hay ninguna vía **accidental**. Hace falta aprovisionar a propósito una llave fabricada, y quien puede hacerlo ya controla la configuración. Pero el control de U-20 declara "rechaza las llaves publicadas", y hoy no lo cumple del todo.

**C-16 · Codex H-05 (MEDIO) → MEDIO: CORS valida antes de la normalización de Spring**

- **Código:** `SeguridadConfig.java:80-98` valida cada entrada **antes** de `setAllowedOrigins`. Según Codex (bytecode de Spring Web 7.0.10), Spring separa las listas con comas y quita la barra final, así que `"http://localhost:8070,null"` pasa la validación y termina habilitando `null`.
- **Limitación:** hace falta una mala configuración del operador. Los valores del repositorio no la activan y no hay credenciales CORS.
- Se mantiene MEDIO.

**AC R2-03 (BAJO), R2-04/R2-05/R2-06 (INFO):** sin desacuerdo.
- R2-03: el conteo del estímulo no filtra por el usuario de la prueba ⇒ va en E-12.
- R2-04: `--spring.profiles.active=test` en el JAR acepta las llaves publicadas ⇒ R8, junto a `docker`. Opcional: tratar `test` como desarrollo solo si `application-test.yml` está en el classpath.
- R2-05 y R2-06: sin acción.
- C-10 (`docker compose up --build`) sigue pendiente para la Ola 3.

### 9.2 · Tabla consolidada vigente

| ID | Origen | Severidad final | Estado |
|---|---|---|---|
| C-01…C-06 | Ronda 1 (AC + nota de Codex) | — | **CERRADOS** (AC ejecutando; Codex lo confirma en código) |
| **C-12** | Codex H-03 + AC R2-02 | **ALTO** | Abierto → **E-7** |
| **C-13** | Codex H-02 + AC R2-01 | **ALTO** | Abierto → **E-8** |
| C-14 | Codex H-04 | MEDIO | Abierto → **E-9** |
| C-15 | Codex H-01 | MEDIO | Abierto → **E-10** (se puede documentar si el usuario lo acepta) |
| C-16 | Codex H-05 | MEDIO | Abierto → **E-11** (se puede documentar si el usuario lo acepta) |
| R2-03 | AC | BAJO | **E-12** |
| C-07, C-08, R2-04, R2-05, R2-06 | AC | INFO | R8 / sin acción |
| C-10 | AC | Pendiente | Ola 3 |

**Bloqueantes (unión de CRÍTICO y ALTO): C-12 y C-13.**

### 9.3 · Correcciones para el Carpintero-A (Fase E, ronda 3), priorizadas por impacto real

**Reglas comunes:**
- Sin migraciones.
- Las pruebas de integración corren con PostgreSQL. Cada corrección lleva su **control negativo** (revertirla ⇒ la prueba falla), con el log en `evidencias/tls/ronda3/`.
- Se mantienen el aislamiento de los arranques reales (§8 del contexto) y `backend/data` intacto.
- Entrega: «Ronda 3» en `-seg-cambios.md`.

**E-7 · C-12 (ALTO, no recortable): beneficiario validado antes de persistir, auditar o responder.**
- **Código:** en `ServicioTarjetas.confirmarBeneficiario`, si `ultimos4` no cumple `^\d{4}$`, si `titular` es nulo o vacío, o si `DetectorPan` detecta un PAN en `titular`:
  - `ErrorNegocio.servicioExterno` (502, con mensaje genérico);
  - **sin** `confirmarTitular`;
  - auditoría `BENEFICIARIO_RESPUESTA_INVALIDA`, sin el valor;
  - WARN sin el valor.
  - Si es posible, validar también que `ultimos4` coincida con el de la tarjeta guardada.
- **Prueba de integración:** un suiche falso cuyo beneficiario traiga `ultimos4 = "4111111111111111"`, otro con `titular` con forma de PAN y otro con `ultimos4 = null`. Afirmar:
  - 502;
  - `titular_confirmado` sin cambio;
  - el valor ausente en la respuesta, en `auditoria.evento` y en `event_publication` (con el barrido de E-8).
- **Control negativo:** quitar la validación ⇒ falla la prueba.

**E-8 · C-13 (ALTO, no recortable): detector y barrido con formatos convencionales y un oráculo independiente.**
- **Código (`DetectorPan`):** detectar de 13 a 19 dígitos con Luhn, en estas formas:
  - contiguos;
  - con un separador `[ .\-/]` entre grupos, cubriendo explícitamente 4-4-4-4, 4-6-5 (Amex), 4-4-4-4-3 y 4-4-4-4-…;
  - **en los campos de referencia, titular y marca:** también pegados a letras.
- **Barrido de la prueba:** se usa una expresión **propia y distinta** de la de producción, con fronteras alfanuméricas para no confundir hashes. Si un falso positivo sale de un hash o un UUID, se lista en `EXCLUSIONES_BARRIDO` con su motivo.
- **Pruebas:**
  - `DetectorPanTest` con positivos `3782 822463 10005`, `4111.1111.1111.1111`, `4111/1111/1111/1111` y `TDC4111111111111111`; y negativos: hash hexadecimal, UUID, `TDC-0902-abc123`, cédula, Luhn inválido.
  - Un estímulo de emisor por cada formato nuevo (la tarjeta se descarta y queda la auditoría sin el valor).
  - Un control positivo revertido en el **JSON de `event_publication`** (lo pide Codex), además del de `alias_usuario`.
- **Control negativo:** el detector anterior ⇒ fallan los positivos nuevos; un barrido con la expresión de producción ⇒ falla la autoprueba Amex del barrido.

**E-9 · C-14 (MEDIO): el log de errores del emisor no lleva el cuerpo remoto.**
- **Código:** en `ServicioTarjetas.java:61-63`, registrar solo la institución, la clase de la excepción y, si es `RestClientResponseException`, el código HTTP. Nunca `getMessage()`.
- Revisar con `grep` los otros `log.*(…e.getMessage())` en los adaptadores externos de `pagos` y `consolidacion`. Corregir los que registren excepciones HTTP o listarlos para S4.
- **Prueba de adaptador e integración:** el emisor devuelve un 500 con el cuerpo `{"pan":"4111111111111111"}`. Capturar el log (`OutputCaptureExtension`) y afirmar que el marcador no aparece.
- **Control negativo:** volver a `e.getMessage()` ⇒ falla.

**E-10 · C-15 (MEDIO; recortable con aceptación escrita): huella de la llave HMAC efectiva.**
- **Código:** para `jwt-secreto` y `clave-indice`, la huella se calcula sobre la llave **efectiva de HMAC-SHA256**: si mide más de 64 bytes, SHA-256 de los bytes; si mide 64 o menos, se quitan los ceros finales. La misma normalización se usa para comparar llaves repetidas entre los dos propósitos HMAC. Las 8 huellas publicadas se recalculan con ese criterio, y la guarda de los YAML sigue vigente.
- **Prueba unitaria:** llave de desarrollo + `0x00…` hasta 64 bytes ⇒ rechazada en `produccion`; una llave sintética de 80 bytes frente a su SHA-256 ⇒ tratadas como repetidas. El mensaje no muestra valores.
- **Control negativo:** quitar la normalización ⇒ falla.
- **Si se recorta:** declararlo en R8 como "equivalencias de HMAC: requieren aprovisionar a propósito una llave fabricada".

**E-11 · C-16 (MEDIO; recortable con aceptación escrita): CORS validado sobre la lista efectiva.**
- **Código:** tras `c.setAllowedOrigins(origenes)`, validar `c.getAllowedOrigins()`, que ya trae la normalización de Spring: rechazar `*` y `null` sin distinguir mayúsculas, y exigir que cada origen sea `http(s)://host[:puerto]` sin ruta ni coma.
- **Prueba:** en `CorsOrigenesTest`, las entradas `"http://localhost:8070,null"`, `"http://localhost:8070/"` y `"null/"` ⇒ `IllegalStateException`; los orígenes locales siguen funcionando.
- **Control negativo:** validar solo la entrada ⇒ falla.

**E-12 · R2-03 (BAJO):** filtrar el conteo de `TARJETA_EMISOR_DESCARTADA` por el usuario de la prueba (`SinPanIntegracionTest.java:228-229`).

**Si el usuario recorta por plazo:**
- **No se recortan:** E-7 y E-8 (ALTO, PAN posible en ledgers inmutables) y E-9 (barato, PCI en logs).
- **Se pueden documentar con aceptación escrita del usuario,** en este orden de recorte: primero E-12, luego E-11 y por último E-10.
- Cada MEDIO que se documente queda en R8 con su justificación, y el veredicto alcanzable pasa a APROBADO CON OBSERVACIONES (doble) solo si el usuario lo acepta por escrito.

### 9.4 · Re-auditoría (ronda 3) y veredicto

- **Re-auditoría** en paralelo por los dos auditores, sobre el diff de E-7 a E-12.
  - **Auditor-Claude:** suite completa, controles negativos uno por uno, barrido con los estímulos nuevos, E2E 34/34 y `backend/data` intacto.
  - **Codex** (criterio de tokens de U-22): limitado al diff. Repite su revisión de C-12…C-16. Si no tiene PostgreSQL, se apoya en los logs de Auditor-Claude y lo declara.
- **Veredicto alcanzable:** **APROBADO (doble)** si se corrigen E-7 a E-11; **APROBADO CON OBSERVACIONES (doble)** si el usuario acepta documentar E-10 y/o E-11.
- **Veredicto vigente: OBSERVADO** (bloqueantes C-12 y C-13).

### 9.5 · Lo que pasa a R8 y R10 (Carpintero de documentos)

- **R8:**
  - riesgos residuales de los perfiles `docker` y `test` en el JAR (R2-04);
  - HSTS con certificado autofirmado (C-07);
  - `/error` fuera del contrato (C-08, para S4);
  - los formatos de PAN que cubre `DetectorPan` (tras E-8);
  - la validación del beneficiario (tras E-7);
  - si se recortan: C-15 y C-16 con su justificación;
  - C-10 (`compose`), pendiente para la Ola 3.
- **R10:** lo del §6.2 (README con las variables obligatorias y el perfil Maven `demo-local-por-defecto`; `arquitectura.md:113` con el descarte de una referencia con forma de PAN y la validación del beneficiario; `proteccion-datos.md:103`).

> **Nota (§10):** este veredicto queda reemplazado por la ronda 3.

---

## 10 · Ronda 3: consolidación y ronda final (U-27, U-28) · 2026-11-27

### 10.0 · Insumos y marco

| Auditoría | Veredicto | Qué ejecutó | Qué no ejecutó |
|---|---|---|---|
| **Codex** («Ronda 3» de `-seg-auditoria-codex.md`) | **RECHAZADO** | 194 fuentes compiladas en memoria; 16 métodos de prueba; sondas del detector, el barrido, el beneficiario, el emisor, HMAC y el bean CORS real | PostgreSQL y E2E |
| **Auditor-Claude** («Ronda 3» de `-seg-auditoria-claude.md`) | **RECHAZADO** | Suite **228/0/0/1**; 7 mutantes muertos; sonda independiente de PAN (27 positivos, 13 negativos, 6 000 identificadores al azar); sonda de integración de punta a punta; E2E 34/34 | — |

**Alcance fijado por el usuario:**
- **U-27:** una ronda final con tres correcciones: detector por **ventanas deslizantes** (guarda y barrido independiente), llaves de baja entropía y CORS (autoridad y puerto). Después de la re-auditoría doble, cualquier hueco heurístico de PAN que quede se **documenta como riesgo aceptado** en R8, sin más rondas.
- **U-28:** solo un CRÍTICO nuevo que mueva dinero abre otra ronda. Este paquete no mueve dinero.
- **Aclaración de numeración (la señaló Codex):** U-25 dice "BAJO E-10, E-11, E-12". En §9.3, E-10 y E-11 son **MEDIO** (C-15, C-16) y se corrigieron, como manda la propia U-25. Lo que se documentó en R8 es solo **E-12 (R2-03, BAJO)**.

### 10.1 · Estado y resolución

| ID | Origen | Severidad final | Verificación y estado |
|---|---|---|---|
| C-14 (log del emisor) | Codex H-04 + AC | — | **CERRADO** por las dos auditorías: el adaptador traduce sin el cuerpo ni la causa (`EmisorTarjetasHttp.java:31-38`) y el WARN usa la descripción segura |
| C-15 (HMAC efectiva) | Codex H-01 + AC | — | **CERRADO** por las dos auditorías: ceros finales y reducción SHA-256 rechazados (`ValidadorSecretos.java:150-158,184-205`) |
| **C-17** | **Codex H-02 (ALTO) + H-03 (parcial) + AC R3-01 (ALTO)** | **ALTO** | Verificado en `DetectorPan.java:26-27`: las miradas `(?<![0-9][ ./-])` y `(?![ ./-][0-9])` descartan un grupo que limita con **otro grupo de dígitos**. Así escapan `4111 1111 1111 1111 12/29`, `TDC-0902-<PAN agrupado>`, `0902 <PAN>` y Amex + CVV. AC lo reprodujo de punta a punta: queda en `ref_tarjeta_emisor` (y por tanto en `mensaje_suiche`, append-only), queda en `titular_confirmado`, y la API lo devuelve. El barrido comparte el punto ciego. C-12 (beneficiario) queda **bloqueado por C-17**: ya valida `ultimos4` y el titular reconocible (`ServicioTarjetas.java:88-122`), pero hereda el detector. Los dos auditores coinciden. **Se corrige en E-13** |
| **C-18** | AC R3-02 | MEDIO | Verificado: el mínimo se mide sobre la longitud **decodificada** (`ValidadorSecretos.java:147-148`). 32 bytes en cero pasan: la llave HMAC efectiva queda **vacía** (un JWT se puede falsificar) y la clave AES se deriva de un valor conocido. Es una vía accidental y plausible (`head -c 32 /dev/zero \| base64`). **Se corrige en E-14** (U-27) |
| **C-16 residual** | Codex H-05 (MEDIO) + AC R3-05 (INFO) | MEDIO | `ORIGEN_EXACTO` (`SeguridadConfig.java:81-82`) acepta autoridades inválidas (`:99999`, IPv6 malformada) y formas no canónicas (`https://x:443`, `:08070`). Esas formas pasan el arranque y luego no coinciden con el `Origin` serializado, así que el backoffice o la demo pierden CORS. No hay apertura de seguridad: es una falsa configuración válida. Tomo la mayor. **Se corrige en E-15** (U-27) |
| C-19 | AC R3-03 | BAJO | Verificado: `SuicheHttp.consultarBeneficiario` (`:36-45`) no captura `RestClientException`, así que un 200 ilegible da 500 en lugar de 502. No hay fuga. **Es trivial (un `catch`), así que se incluye en E-16** |
| R3-04 | AC | INFO | Falsos positivos del detector en `REF-<numérico>`: 193/2000 con el detector actual. A R8, con la cifra nueva tras E-13 |
| R3-06 | AC | INFO | Falso positivo inocuo de llave repetida (`jwt = K80`, `pii = SHA-256(K80)`). A R8 |

**Bloqueantes (unión de CRÍTICO y ALTO): C-17.**

### 10.2 · Correcciones para el Carpintero (Java/Maven), ronda final

**Reglas comunes:**
- Sin migraciones. Sin `backend/data`, con el aislamiento de los arranques reales.
- Cada corrección lleva su **control negativo**, con logs en `evidencias/tls/ronda4/`.
- **`SuicheHttp.java` es compartido con Conciliación** (E-10 de `-concil-cierre.md` §11). La mesa asigna un solo dueño a la vez, o el mismo Carpintero hace los dos cambios en una entrega.
- Entrega: «Ronda 4 (final)» en `-seg-cambios.md`.

**E-13 · C-17 (ALTO): detector por ventanas deslizantes, en la guarda y en el barrido.**
- **Producción (`DetectorPan`):**
  1. Se segmenta el texto en **tramos**: secuencias de grupos de dígitos unidos por un separador simple `[ .\-/]` o por un espacio. Las letras cuentan como frontera, de modo que `TDC4111…` sigue detectándose.
  2. En cada tramo se concatenan los dígitos (se ignoran los separadores) y se marca **cualquier ventana contigua** de 13 a 19 dígitos que pase Luhn.
  3. Se quitan las miradas de "no forma parte de una cadena más larga".
  4. **Exclusiones**, solo para identificadores con forma exacta: tokens hexadecimales de 32, 40 o 64 caracteres y UUID 8-4-4-4-12. El resto se queda del lado seguro: más falsos positivos, documentados (U-27).
  - Se mantiene la función pura, que no devuelve el valor.
- **Barrido (`SinPanIntegracionTest`):** una implementación **independiente** de ventanas deslizantes, con su propio Luhn y sin reutilizar la expresión de producción.
  - Los falsos positivos del contenido real de la BD de prueba (referencias con fecha, por ejemplo) se excluyen **solo** por columna y formato exacto conocido, cada uno listado con su motivo.
  - La prueba debe ser **determinista** (fechas del `Reloj` de prueba, no la fecha real).
- **Pruebas:**
  - `DetectorPanTest` agrega los casos de R3-01 (`<PAN agrupado> 12/29`, `TDC-0902-<PAN agrupado>`, `0902 <PAN>`, Amex + CVV) y la sonda de contexto numérico de Codex. Se mantienen los negativos de hash, UUID, alias, cédula y Luhn inválido.
  - Integración con un estímulo del emisor **y** del suiche (titular) en esos formatos: tarjeta descartada o 502 de beneficiario, y el valor ausente de la fila, la respuesta, `auditoria.evento`, `mensaje_suiche` y `event_publication`.
  - Control positivo del barrido con texto mixto (PAN + otro grupo de dígitos) en `alias_usuario` **y** en el JSON de `event_publication`.
  - **Medición de falsos positivos:** el detector nuevo sobre 2 000 `REF-` numéricos, 2 000 UUID y 2 000 SHA-256 al azar, con semilla fija. Las tasas se archivan y van a R8.
- **Contrato:** `docs/contrato-simuladores.md:101-104` describe la regla nueva (ventanas, exclusiones y la guarda de `ultimos4` del emisor).
- **Controles negativos:** volver al detector anterior ⇒ fallan los casos de R3-01; un barrido con fronteras por tramo entero ⇒ falla su control positivo mixto.

**E-14 · C-18 (MEDIO): llaves degeneradas.**
- **Código:** además del largo, el validador exige **material efectivo**:
  - las llaves HMAC (`jwt-secreto`, `clave-indice`), tras quitar los ceros finales (la misma normalización de C-15), deben tener ≥ 32 bytes;
  - ninguna llave puede tener todos sus bytes iguales;
  - ≥ 8 valores de byte distintos. Las 8 llaves publicadas lo cumplen: hay una prueba que lo asegura, para no romper los perfiles de desarrollo.
  - Aplica **en todos los perfiles**.
  - El mensaje no muestra el valor.
- **Pruebas:**
  - 32 bytes en cero, 32 bytes `0x41`, y 3 bytes útiles más 29 ceros ⇒ rechazadas en `produccion` y en `local`;
  - una llave aleatoria (`SecureRandom`) ⇒ aceptada;
  - las 8 publicadas siguen pasando la comprobación de formato (y fuera de desarrollo se rechazan como publicadas);
  - arranque real del JAR en `prod` con una llave en cero ⇒ exit 1 sin el valor.
- **Control negativo:** quitar la comprobación ⇒ falla.

**E-15 · C-16 residual (MEDIO): CORS con autoridad válida y forma canónica.**
- **Código:** cada entrada se analiza con `java.net.URI`:
  - esquema `http` o `https`;
  - host presente (si es un literal IP, se valida con el analizador de literales; IPv6 entre corchetes);
  - puerto `-1` o entre 1 y 65535;
  - sin usuario, ruta, consulta ni fragmento;
  - y la entrada **debe ser igual a su forma canónica** (`esquema://host[:puerto]` en minúsculas, sin el puerto por defecto ni ceros iniciales).
  - Se mantiene la revalidación de la lista efectiva tras `setAllowedOrigins`.
- **Pruebas en `CorsOrigenesTest`:**
  - rechazadas: `http://localhost:99999`, `http://[:::]:8070`, `https://panel.test:443`, `http://localhost:08070` y `HTTP://LOCALHOST:8070`;
  - aceptadas: `http://localhost:8070`, `http://127.0.0.1:8070`, `http://[::1]:8070` y `https://panel.test`, cada una con `checkOrigin(<serialización del navegador>)` que la devuelve.
- **Control negativo:** volver a `ORIGEN_EXACTO` ⇒ fallan.

**E-16 · C-19 (BAJO, trivial): beneficiario con 200 ilegible ⇒ 502.**
- **Código:** en `SuicheHttp.consultarBeneficiario`, `catch (RestClientException e)` ⇒ `ErrorNegocio.servicioExterno(...)`, sin el cuerpo, igual que en el emisor.
- **Prueba de adaptador:** 200 con JSON ilegible y 200 con tipo incorrecto ⇒ `SERVICIO_EXTERNO`, y el marcador no aparece.
- **Control negativo:** quitar el `catch` ⇒ falla.

### 10.3 · Criterios de aceptación de la re-auditoría final (verificables, para los dos auditores)

1. Suite completa del núcleo sobre PostgreSQL: 0 fallos y 0 errores, con `ArquitecturaTest`, OE4 y `SinPanIntegracionTest` incluidos. Lo ejecuta Auditor-Claude; Codex lo cita si su sandbox sigue sin BD.
2. **Detector:** la sonda independiente de AC (`SondaPanAuditorTest`: 27 positivos, con los de R3-01, y 13 negativos) da **0 positivos no detectados** en la guarda **y** en el barrido. La sonda de contexto numérico de Codex se detecta.
3. **Falsos positivos:** las tasas medidas en `REF-`, UUID y SHA-256 quedan archivadas. Ningún hash ni UUID de forma exacta se marca.
4. **De punta a punta** (sonda de integración de AC con las 5 tarjetas trampa y los 4 titulares): **0** apariciones del PAN en `ref_tarjeta_emisor`, `titular_confirmado`, `mensaje_suiche`, `auditoria.evento`, `event_publication` y las respuestas de la API.
5. **Llaves:** los tres casos degenerados se rechazan con exit 1, antes de Hikari y sin el valor en el log. `local`, `local,tls`, `docker` y `test` siguen arrancando.
6. **CORS:** los 5 rechazos y las 4 aceptaciones de E-15, con `checkOrigin` sobre la forma serializada.
7. **Beneficiario:** 200 ilegible ⇒ 502 (E-16).
8. **Mutantes** de E-13 a E-16 ejecutados por AC: todos mueren.
9. E2E 34/34 y `backend/data` intacto.

**Cierre (U-27/U-28):**
- Si se cumplen los criterios 1 a 9, el veredicto es **APROBADO CON OBSERVACIONES (doble)**. Cualquier hueco **heurístico** de PAN que las auditorías encuentren después se **documenta como riesgo aceptado por el usuario (U-27)** en R8, sin otra ronda.
- Un hallazgo no heurístico de severidad ALTO o mayor se informa al usuario. Por U-28, solo un CRÍTICO que mueva dinero abre otra ronda, y este paquete no mueve dinero: cualquier otro residual se documenta como aceptado en R8.

### 10.4 · Lo que pasa a R8 (Carpintero de documentos)

- **R-02 / CP-SEG-05:**
  - la regla del detector (ventanas deslizantes, exclusiones exactas) y que se aplica a referencia, titular, marca y `ultimos4`;
  - las **tasas de falsos positivos medidas** (R3-04);
  - el **residual heurístico aceptado (U-27)**: formatos con separadores exóticos o PAN dentro de un token hexadecimal de forma exacta.
- **Llaves:** la política de material efectivo (E-14) y R3-06 (falso positivo inocuo de llave repetida).
- **CORS:** orígenes canónicos validados al arrancar.
- **De rondas anteriores:**
  - R2-03/E-12 documentado (U-25);
  - R2-04 (perfil `test` dentro del JAR) y el perfil `docker` de demo;
  - C-07 (HSTS con certificado autofirmado);
  - C-08 (`/error` fuera del contrato, para S4);
  - Codex H-04: los otros puntos de registro de `consolidacion` listados para S4;
  - C-10 (`compose`), en la Ola 3.
- **R10:** sin cambios respecto de §9.5.

### 10.5 · E-17 propuesto (viene de Conciliación R5-02; **sujeto a confirmación de la mesa**, dentro del alcance de U-27)

**C-20 · ALTO, preexistente: la referencia del suiche en el flujo de pago llega a ledgers inmutables sin pasar por la guarda de PAN**

- **Código:**
  - `ProcesadorPago.java:185` escribe `nuevo.referenciaSuiche()` (de la respuesta de autorización o de captura) en `historial_estado_pago` (append-only);
  - `:187` la escribe en el `detalle` de `auditoria.evento` (append-only).
- **Por qué ALTO:** es R-02 sobre ledgers inmutables, con el mismo criterio que C-12/C-13. Lo detectó AC en Conciliación (R5-02); ver `-concil-cierre.md` §12.4.

**E-17 · Corrección mínima**

- **Qué cambia:** **solo** lo que se escribe en esos dos ledgers. La referencia del suiche pasa por la función de evidencia (`TextoNoConfiable.paraEvidencia`, de Conciliación E-11, que usa `DetectorPan`). Si tiene forma de PAN, se guarda un marcador fijo.
- **Qué no cambia:**
  - la máquina de estados (R-14);
  - `pago_tdc.referencia_suiche` (mutable, lo usa el `Conciliador` para emparejar);
  - el contrato.
- **Prueba de integración:** un suiche falso cuya autorización devuelve `referenciaSuiche` con forma de PAN. Afirmar:
  - el pago sigue su flujo normal;
  - el valor no está en `historial_estado_pago` ni en `auditoria.evento` (con el barrido de E-13);
  - OE4 sigue verde.
- **Control negativo:** quitar la función ⇒ falla.
- **Si no se admite en U-27:** C-20 va a R8 como **ALTO preexistente aceptado**, lo que **necesita la aceptación escrita del usuario** (U-28 no cubre ALTO). El residual en `pago_tdc` (dato mutable) se documenta igual en cualquiera de los dos casos.

> **Resuelto:** la mesa y el usuario lo admitieron dentro de U-27 (**U-30**), y se implementó como E-17. Ver §11.

---

## 11 · Ronda 4 (final): cierre con doble auditoría · 2026-11-27

### 11.0 · Insumos y qué cubrió cada auditoría

| Auditoría | Veredicto | Sobre qué versión | Qué ejecutó | Qué no ejecutó |
|---|---|---|---|---|
| **Codex** («Ronda 4 (final)») | **APROBADO CON OBSERVACIONES** | El snapshot **previo** a la adenda R4.8 | Sondas en memoria de E-13…E-17; CORS con `node` y `checkOrigin` | PostgreSQL y E2E |
| **Auditor-Claude** («Ronda 4 (final)») | **APROBADO CON OBSERVACIONES** (0 · 0 · 0 abiertos) | La versión **con** la adenda R4.8 | Suite 254/0/0/1 (2.ª corrida; la 1.ª tuvo el fallo intermitente R4-05); sonda de PAN 27/27 en la guarda y en el barrido; 5 mutantes + M-ANCLA; falsos positivos 0/60 000 en `S7B` y 0 en hash y UUID; E2E 34/34 con 0 descartes en la demo; llaves degeneradas rechazadas; JAR `local,tls` y `docker` | — |

**Lo que hace la adenda R4.8** (`-seg-cambios.md` §R4.8, `DetectorPan.java:59`):
- **Motivo:** la regla de ventanas de E-13 marcaba el **28 %** de las referencias legítimas del simulador (`S7B-AAAAMMDD-NNNNNN`). Eso habría ensuciado los ledgers (E-17) y bloqueado conciliaciones legítimas (E-15 de Conciliación).
- **Cambio:** una ventana que **cruza separadores** solo cuenta si empieza en un grupo de exactamente 4 dígitos.
- **Efecto:** **reduce** la detección a cambio de la exactitud. Es un cambio de un control de seguridad (R-02), en producción.

### 11.1 · Resolución: ¿basta una auditoría para la adenda?

- **Lo que sí está doblemente auditado:** R6/R7, E-13 (detector y barrido), E-14 (llaves), E-15 (CORS), E-16 (beneficiario) y E-17 (U-30). Codex los aprobó sobre el snapshot base, y Auditor-Claude los re-ejecutó **con** la adenda: los 5 mutantes mueren y la sonda 27/27 sigue intacta.
- **Lo que solo auditó Auditor-Claude:** el **delta** de la adenda (`algunaVentanaEsPan`, más la prueba permanente `lasReferenciasDelSimuladorDelSuicheNoSonFalsosPositivos`). AC lo auditó ejecutando, con un mutante específico (M-ANCLA) y la medición de falsos positivos.
- **Decisión:** **`PENDIENTE_DE_AUDITORIA_EXTERNA`, acotado al diff de R4.8.**
  1. CLAUDE.md §6 exige doble auditoría para los cambios de seguridad. La adenda modifica qué detecta el control de R-02, y lo hace hacia **menos** detección, así que no es un detalle cosmético.
  2. U-27 acepta el *residual* heurístico **después de una re-auditoría doble**. El residual que **introduce** la adenda no pasó por ella.
  3. El diff es pequeño, un método y una prueba. Una revisión focalizada de Codex sobre ese diff (criterio de tokens de U-22) bastaría para levantarlo; no hace falta otra ronda del paquete.
  4. Si no se hace antes de la carga, el paquete se presenta así: "R6/R7 y la ronda final con doble auditoría; ajuste heurístico R4.8 del detector auditado internamente, con auditoría externa pendiente". El residual va declarado en R8 de todos modos.
- **No hay bloqueantes:** ninguna auditoría tiene CRÍTICO ni ALTO abiertos en este paquete.

**Codex H-06 (ALTO, de integración):** E-15 de Conciliación rechaza el archivo entero con 502 si una `referencia` (la `Idempotency-Key`, texto opaco de hasta 64 caracteres) **parece un PAN**. Así se bloquea la conciliación del día. **Se consolida en `-concil-cierre.md`, no aquí.**
- Lo adelanto porque es relevante: la `Idempotency-Key` la elige el **cliente**. Un cliente que envía una clave numérica que pasa Luhn podría bloquear la conciliación del día para todos, y dejar sin ordenar los reversos legítimos de ese día.

### 11.2 · Estado final de los hallazgos

| ID | Estado |
|---|---|
| C-12 (beneficiario), C-17 (detector y barrido), C-18 (llaves), C-19 (beneficiario 502), C-20 (E-17, ledgers del flujo de pago) | **CERRADOS** (las dos auditorías; C-17, con la adenda auditada solo por AC, ver §11.1) |
| C-16 (CORS) | **MEDIO residual aceptado (U-28)**, según Codex H-05: el bean acepta `http://[0:0:0:0:0:0:0:1]:8070` y `http://0x7f000001:8070`, que el navegador serializa de otra forma, y rechaza `http://[::ffff:7f00:1]:8070`. El efecto es **indisponibilidad** de CORS para esas variantes, **no** una apertura |
| AC R4-01 (MEDIO) | **Cerrado** con la adenda: las `S7B` dan 0 falsos positivos en 60 000 / 219 000 |
| AC R4-02 (BAJO) | **Corrección de texto:** el residual de §R4.8 en `-seg-cambios.md` solo menciona 8-8, y está incompleto. La lista correcta (de AC): agrupaciones que **no empiezan** en 4 dígitos unidas a otro grupo (8-8, 6-10, 5-5-6, Amex 5-5-5) y 4×4 pegado a otros dígitos. La guarda **no** las ve; el barrido **sí**. Lo corrige el Carpintero en `-seg-cambios.md` y lo copia el Carpintero de documentos en R8 |
| AC R4-03, R4-04, R4-06, R3-04, R3-06 | → R8 (§11.3) |
| AC R4-05 (INFO) | **Acción mínima antes de H-17** (§11.4) |

### 11.3 · Lo que pasa a R8 (U-27 / U-28)

1. **Residual heurístico de PAN, aceptado (U-27):** la lista completa de R4-02, y que el barrido (el oráculo) es un superconjunto de la guarda.
2. **Falsos positivos medidos (R3-04 / R4-03):**
   - `S7B` del simulador: 0/219 000;
   - hash y UUID: 0;
   - `REF-` de 16 dígitos: **64,75 %**;
   - cuenta de 20 dígitos: **92,7 %**;
   - `TDC-banco-AAAAMMDD-NNNNNN`: **47,75 %**.
   - **Riesgo de producción:** con emisores reales, la guarda descartaría la mayoría de las tarjetas. Para S4: formatos de referencia conocidos por institución (lista permitida por contrato) antes de aplicar el detector.
3. **R4-04:** `pago_tdc.referencia_suiche` (mutable) y las respuestas `POST/GET /pagos-tdc` conservan la referencia del suiche aunque tenga forma de PAN. Los ledgers inmutables sí quedan protegidos (E-17).
4. **R4-06:** el barrido marcaría el 28 % de las `S7B` reales si se corriera sobre una BD del E2E. No reutilizarlo así.
5. **C-16:** las variantes IPv4/IPv6 de CORS no canónicas (indisponibilidad, no apertura).
6. **De rondas anteriores:**
   - R2-03/E-12 (U-25);
   - R2-04 (perfil `test` dentro del JAR) y el perfil `docker` de demo;
   - R3-06;
   - C-07 (HSTS con certificado autofirmado);
   - C-08 (`/error`, para S4);
   - Codex H-04: los puntos de registro de `consolidacion`, para S4;
   - C-10 (`compose`), en la Ola 3.
7. **Estado de auditoría de la adenda R4.8** (§11.1), si sigue pendiente en la carga.

### 11.4 · R4-05: el KYC falso y las cédulas al azar, ¿pueden tumbar H-17 o la demo?

- **Verificado:**
  - `PruebaIntegracion.java:49` genera la cédula con `nextInt(10_000_000, 29_999_999)`, y `SistemasExternosFalsos.java:97` rechaza el KYC si termina en `666` (≈ 0,1 % por usuario).
  - Cada suite crea **cientos** de usuarios, así que la probabilidad de que una corrida completa falle es apreciable, no despreciable. AC lo vio en 1 de 2 corridas.
  - **El E2E tiene el mismo patrón:** `scripts/prueba_e2e.py:89` usa `random.randint(10_000_000, 29_999_999)`, y el simulador real rechaza `…666` (es la regla de la demo, README "Demo guiada" paso 1).
- **Riesgo:**
  - **Sí puede tumbar H-17**, que exige 0/0 en la suite y 34/34 en el E2E: daría un falso rojo.
  - **No afecta la demo en vivo:** ahí la cédula la escribe el presentador.
- **Acción mínima (solo de prueba, sin producción):** volver a sortear si `cedula % 1000 == 666`, en `PruebaIntegracion.registrar` y en `prueba_e2e.py`. Son dos líneas.
  - La hace el Carpintero dueño de Maven **antes de H-17**, y la revisa Auditor-Claude dentro de H-17.
  - No reabre ningún paquete. Tampoco cambia la regla `…666` del simulador, que es parte de la demo.

### 11.5 · Veredicto del ciclo

- **R6/R7 y E-13…E-17:** **APROBADO CON OBSERVACIONES (doble)**.
- **Adenda R4.8:** **`PENDIENTE_DE_AUDITORIA_EXTERNA`, acotado a ese diff.** Se levanta con una revisión focalizada de Codex.
- Las observaciones van a R8 según §11.3.
- **Condiciones:** C-10 (`compose`, Ola 3) y la verificación integrada **H-17**, con la acción R4-05 aplicada antes.

### 11.6 · Adenda R4.8: auditoría externa completada · 2026-11-27

- **Codex** («Adenda R4.8» de `-seg-auditoria-codex.md`): **APROBADO CON OBSERVACIONES**.
  - **23/23** positivos en la guarda y en el barrido: vencimiento `12/29`, el prefijo `TDC-0902-`, otros grupos numéricos, Amex 4-6-5 con contexto, separadores mixtos y PAN pegado a letras.
  - **0/219 000** referencias `S7B` marcadas por la guarda (el barrido amplio marca el 28 %, como debe un superconjunto).
  - `REF-` de 16 dígitos: 1 306/2 000; UUID y SHA-256: 0/2 000.
  - PostgreSQL y E2E: NO EJECUTADO; los cubre la ejecución de Auditor-Claude (§11.0).
- **Coincide con Auditor-Claude:** la guarda pierde cobertura en agrupaciones que **no empiezan** en 4 dígitos unidas a otro grupo, y el barrido sí las reconoce. Es el residual heurístico de R4-02, **aceptado por U-27** → R8 (§11.3, punto 1).
- **Resolución:** la adenda **sale de `PENDIENTE_DE_AUDITORIA_EXTERNA`**. El paquete Seguridad queda **APROBADO CON OBSERVACIONES (doble), completo**.
- **R8, sin cambios respecto de §11.3,** más dos precisiones:
  - las tasas que midió Codex sobre la adenda (`REF-16` 1 306/2 000, `S7B` 0/219 000 en la guarda);
  - la corrección del texto de §R4.8 en `-seg-cambios.md` (R4-02), que sigue pendiente.
- **Condiciones:** C-10 (Ola 3) y **H-17**, con R4-05 aplicado (va con U-31). El H-06 de Codex lo sigue U-31 (`-idem-`; ver `-concil-cierre.md` §13.2).
