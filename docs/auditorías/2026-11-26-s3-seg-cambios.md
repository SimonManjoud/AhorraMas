# 2026-11-26-s3-seg · Entrega del Carpintero — Paquete Seguridad en código (R6, R7)

| Campo | Valor |
|---|---|
| Estado | `EN_DOBLE_AUDITORIA` |
| Autor | Carpintero (subagente Claude; mismo que el paquete IA) |
| Fecha | 2026-11-26 |
| Plan | `docs/auditorías/2026-11-26-s3-plan.md` §6 R6 y R7 · decisiones `2026-11-26-s3-decisiones.md` |
| Auditoría | **Obligatoria** (secretos, configuración de seguridad, TLS, CORS) |
| Commit/push | Ninguno |

> **Auditor externo (Codex): no leas 2026-11-26-s3-seg-auditoria-claude.md antes de emitir tu veredicto.**

No me auto-apruebo. Lo que sigue es lo que hice y lo que ejecuté; lo verifican Auditor-Claude ∥ Codex.

---

## 1 · Contexto leído (Paso 0)

- `CLAUDE.md` (§4.10 secretos/seguridad, §7, §8), `AGENTS.md` (§2 D, E), `README.md` (arranque, Docker, demo), `PRODUCT.md`, `DESIGN.md`
  (leídos en el paquete IA de este mismo ciclo; releí las partes de arranque y seguridad).
- `docs/arquitectura.md` (§1 API Gateway, §8 limitaciones), `docs/contrato-api.md` (convenciones, backoffice §9), `docs/contrato-simuladores.md`.
- Plan §6 R6 y R7 completos, D-10, D-11, E-07…E-10; decisiones U-01…U-05.
- Código real: `backend/src/main/resources/application.yml` (completo), `backend/src/test/resources/application-test.yml`,
  `compartido/seguridad/SeguridadConfig.java` y `ServicioTokens.java` (completos), `compartido/web/ManejadorErrores.java`,
  `compartido/integracion/HubIntegracionesConfig.java` y `PropiedadesIntegraciones.java`, `compartido/cifrado/ServicioCifrado.java`
  (consumidores de las llaves y derivación), `compartido/infraestructura/BaseDatosEmbebidaConfig.java`, `AhorraMasApplication.java`,
  `demo/DemoController.java` (condicional), `backend/Dockerfile`, `docker-compose.yml`, `V3__consolidacion.sql:65-79`,
  `V4__pagos.sql:18-32`, `PagosTdcIntegracionTest` (obtención de tarjetas), `soporte/PruebaIntegracion.java`, `ClienteApi.java`,
  `scripts/prueba_e2e.py` (cabecera y llamadas), `tablero-kpis/README.md` y `tablero.js` (uso de CORS).
- Metadatos de configuración de Spring Boot 4.1.2 (`spring-boot-web-server-4.1.2.jar`, `additional-spring-configuration-metadata.json`)
  para confirmar el nombre vigente de las propiedades de error (ver desviación D-1).

No hubo archivos que no pudiera leer. No toqué archivos del paquete IA (en auditoría en ese momento), ni de DevSecOps, ni borradores R8.

---

## 2 · Qué hice y por qué

### R6 · Protección de datos en código

1. **Secretos fuera del perfil base (E-07, D-11).** En `application.yml` las cuatro llaves (`jwt-secreto`, `clave-pii`, `clave-indice`,
   `clave-boveda`) quedan como `${AHORRA_…}` **sin valor por defecto**. Los valores de desarrollo existentes se movieron a un documento
   activado solo por los perfiles `"local | docker"` (siguen pudiéndose sobrescribir por variable de entorno). El perfil `test` usa
   **llaves nuevas aleatorias** propias en `application-test.yml` (distintas de las de desarrollo: las pruebas ya no dependen de ellas).
   `docker-compose.yml` no se tocó: el perfil `docker` trae sus llaves de desarrollo.
2. **Fallo rápido con mensaje claro.** Nuevo `compartido/seguridad/ValidadorSecretos` (un `BeanFactoryPostProcessor` registrado como
   `@Bean static` en `SeguridadConfig`): corre **antes de crear cualquier bean** (BD, Flyway, servidor web) y detiene el arranque si
   falta una llave, no es Base64, mide < 256 bits, dos propósitos comparten llave o, **fuera de `local`/`docker`/`test`**, se usa una de las
   llaves de desarrollo publicadas en Git (se comparan por SHA-256; el código solo guarda las huellas). El mensaje nombra la variable y la
   propiedad, **nunca el valor**. Por qué: con solo `${VAR}` Spring falla, pero en un orden no garantizado y con un mensaje genérico; y las
   llaves de desarrollo, ya comprometidas por estar en el historial, no deben poder llegar a otro entorno (D-11 lo pedía documentado; lo
   hice ejecutable).
3. **Perfil `tls` opt-in (E-08, D-10).** Documento de perfil `tls`: puerto 8443, `TLSv1.3,TLSv1.2`, suites solo AEAD (TLS 1.3 y ECDHE
   para 1.2, sin CBC), HTTP/2, almacén PKCS12 (`AHORRA_TLS_KEYSTORE`, por defecto `./data/tls/nucleo-dev.p12`) y clave del almacén leída
   de `tls-dev.properties` (vía `spring.config.import: optional:file:…`) o de `AHORRA_TLS_CLAVE`; `url-publica-nucleo` pasa a
   `https://localhost:8443`. El perfil por defecto sigue en HTTP 8080 (no se rompe la app, el emulador, el e2e ni el tablero).
4. **`scripts/generar_certificado_dev.sh`**: `keytool` EC P-256 / SHA256withECDSA, 90 días, SAN `localhost`, `127.0.0.1`, `10.0.2.2`, en
   `backend/data/tls/` (ignorado por Git) o en `AHORRA_TLS_DIR`; clave del almacén **aleatoria** (`openssl rand -hex 24`), guardada en
   `tls-dev.properties` (permisos 600 donde el sistema de archivos lo permite) y no impresa.
5. **Pruebas:** `compartido/ConfiguracionSeguraTest` (12) — lee el `application.yml` REAL con `YamlPropertySourceLoader`: el perfil base no
   trae valores por defecto; las llaves de desarrollo solo en `"local | docker"`; `test` con las suyas; `tls` solo 1.2/1.3 y suites AEAD;
   el perfil base sigue en 8080 sin SSL; casos del validador (falta, corta, no Base64, repetida, llave de desarrollo en `produccion`
   rechazada y en `local`/`docker` aceptada; las 4 llaves del YAML reconocidas); y un **arranque real** de `AhorraMasApplication` con
   `--spring.profiles.active=produccion` que falla con el mensaje esperado (se omite si el entorno define las variables).
   `SinPanIntegracionTest` (3, CP-SEG-05) — ninguna columna de los esquemas del núcleo con tokens `pan/card/cvv/cvc/track*`,
   `numero_tarjeta` o vencimiento en tablas de tarjeta; `CHECK ultimos_4` de `tarjeta_credito` y `cuenta_vinculada` rechaza `'12a4'` y
   `CHAR(4)` rechaza 16 dígitos; `GET /api/v1/tarjetas` sin secuencias de 13–19 dígitos.

### R7 · Remediaciones de configuración

1. **Página `/error` sin detalles (E-09).** Ver desviación D-1: la línea `server.error.include-message: always` **no tenía efecto** en
   Spring Boot 4 (la clave se retiró en 4.0.0). Lo correcto y explícito ahora: `spring.web.error.include-message: never`,
   `include-binding-errors: never`, `include-stacktrace: never`, `include-exception: false`; se eliminó el bloque `server.error`.
2. **CORS por configuración (E-10).** `SeguridadConfig.corsConfigurationSource` deja `allowedOriginPatterns("*")` y usa orígenes **exactos**
   de `ahorra.seguridad.cors-origenes` (base: lista vacía ⇒ no se registra CORS; `local | docker`: `http://localhost:8070` y
   `http://127.0.0.1:8070`, el tablero; `test`: `http://localhost:8070`), sin credenciales, solo en `/api/v1/backoffice/**` y
   `/api/v1/demo/**`. Rechaza en el arranque un origen con `*` o `null`.
3. **Pruebas:** `CorsYErroresIntegracionTest` (4): preflight y POST desde el origen permitido reciben `Access-Control-Allow-Origin`;
   origen ajeno ⇒ 403 sin cabeceras; el resto del API no tiene CORS; un error lanzado **fuera de `ManejadorErrores`** (filtro solo de prueba,
   antes de Spring Security) llega a `/error` sin `message`, `trace` ni `exception`. **Control negativo ejecutado**: con
   `-Dspring.web.error.include-message=always` la prueba FALLA porque el cuerpo trae `"message":"DETALLE-INTERNO jdbc:postgresql://…"`.
   `ConfiguracionSeguraTest` añade: ninguna clave `server.error.*` en el YAML y `spring.web.error.*` en `never`; CORS sin orígenes en base.
4. `tablero-kpis/README.md`: la opción B (abrir `index.html` como archivo, origen `null`) queda solo para modo Demo; el modo En vivo exige
   servirlo en el puerto 8070 (ver D-3).
5. Opcional del plan (CSP de `/backoffice/**`): **no** lo hice (el plan lo condiciona a que ZAP lo señale; no tengo esa corrida).

---

## 3 · Archivos

**Creados:** `backend/src/main/java/ve/impulsatech/ahorramas/compartido/seguridad/ValidadorSecretos.java` ·
`backend/src/test/java/ve/impulsatech/ahorramas/compartido/ConfiguracionSeguraTest.java` ·
`backend/src/test/java/ve/impulsatech/ahorramas/SinPanIntegracionTest.java` ·
`backend/src/test/java/ve/impulsatech/ahorramas/CorsYErroresIntegracionTest.java` · `scripts/generar_certificado_dev.sh` ·
evidencias en `docs/auditorías/2026-11-26-s3-evidencias/tls/` (`generar-certificado.txt`, `handshakes-openssl.txt`,
`arranque-prod-sin-llaves.txt`, `arranque-prod-llave-dev-y-corta.txt`, `perfil-docker-arranca.txt`).

**Modificados:** `backend/src/main/resources/application.yml` · `backend/src/test/resources/application-test.yml` ·
`backend/src/main/java/ve/impulsatech/ahorramas/compartido/seguridad/SeguridadConfig.java` · `tablero-kpis/README.md`.

**No tocados:** `docker-compose.yml`, `ManejadorErrores.java`, `HubIntegracionesConfig.java`, `scripts/prueba_e2e.py`, `README.md`
(sincronización en R10), `.gitignore`, `backend/data/` (comprobado: ningún archivo más nuevo que el inicio del ciclo), archivos del
paquete IA, DevSecOps y R8.

---

## 4 · Evidencia ejecutada (comando → resultado real)

| # | Comando | Resultado |
|---|---|---|
| 1 | `./mvnw -B -q test -Dtest=ConfiguracionSeguraTest` | 10 → (tras R7) **12** pruebas OK |
| 2 | `./mvnw -B -q test -Dtest=SinPanIntegracionTest` | **3** OK |
| 3 | `./mvnw -B -q test -Dtest=CorsYErroresIntegracionTest` | **4** OK |
| 4 | idem método `…NoExponeElMensajeInterno` con `-Dspring.web.error.include-message=always` (control negativo) | **FALLA** como debe: cuerpo con `"message":"DETALLE-INTERNO …"` |
| 5 | idem con `-Dserver.error.include-message=always` (la clave vieja) | pasa: el cuerpo no trae `message` ⇒ la clave vieja no tenía efecto (D-1) |
| 6 | `AHORRA_TLS_DIR=<scratchpad>/tls bash scripts/generar_certificado_dev.sh` | almacén PKCS12 EC P-256, SHA256withECDSA, 90 días, SAN localhost/127.0.0.1/10.0.2.2 |
| 7 | núcleo `-Dspring-boot.run.profiles=local,tls` (BD embebida desechable, puerto 15498) | `Tomcat started on port 8443 (https)` |
| 8 | `openssl s_client -connect localhost:8443 -tls1_3` | `TLSv1.3`, `TLS_AES_256_GCM_SHA384` |
| 9 | `… -tls1_2` | `TLSv1.2`, `ECDHE-ECDSA-AES256-GCM-SHA384` |
| 10 | `… -tls1_2 -cipher ECDHE-ECDSA-AES128-SHA256` (CBC) | rechazado: `alert handshake failure` (40) |
| 11 | `… -tls1_1 -cipher DEFAULT@SECLEVEL=0` y `… -tls1` | rechazados: `tlsv1 alert protocol version` (70) |
| 12 | `… -alpn h2,http/1.1 -tls1_3` | `ALPN protocol: h2` |
| 13 | `curl -k -D - https://localhost:8443/actuator/health` | 200; `Strict-Transport-Security: max-age=31536000 ; includeSubDomains`, `X-Frame-Options: DENY`, `X-Content-Type-Options: nosniff` |
| 14 | `http://localhost:8443` / `http://localhost:8080` con el perfil tls | 400 / nadie escucha |
| 15 | `SPRING_PROFILES_ACTIVE=prod ./mvnw -B -q spring-boot:run` sin variables | exit 1: "Arranque detenido … falta AHORRA_JWT_SECRETO … AHORRA_CLAVE_PII … AHORRA_CLAVE_INDICE … AHORRA_CLAVE_BOVEDA"; 0 líneas de Hikari/Flyway/Tomcat |
| 16 | idem (PowerShell) con la llave JWT de desarrollo y `AHORRA_CLAVE_BOVEDA` de 40 bits | exit 1: "AHORRA_JWT_SECRETO es una llave de DESARROLLO …" y "AHORRA_CLAVE_BOVEDA tiene 40 bits …"; 0 valores de llaves en el log |
| 17 | núcleo `-Dspring-boot.run.profiles=docker` con BD embebida desechable | arranca (`profile is active: "docker"`, 8080); preflight desde `http://localhost:8070` → 200 con `Access-Control-Allow-Origin: http://localhost:8070`; desde `https://atacante.example` → 403 |
| 18 | `cd backend && ./mvnw -B test` | **127 pruebas, 0 fallos, 0 errores, 1 omitida** (`EvaluacionLlmVivoTest`, por diseño) — BUILD SUCCESS (1 min 12 s). `ArquitecturaTest` 6/6 y OE4 verdes |
| 19 | simuladores + núcleo perfil por defecto (`local`, HTTP 8080, BD embebida nueva en el scratchpad, puerto 15496) → `python scripts/prueba_e2e.py` | **34 pasos `[OK ]`, "TODO OK"** |
| 20 | apagado de los núcleos levantados (`Stop-Process`) → `netstat` | 8080, 8443 y los puertos de BD sin escuchar (el simulador 8090 sigue arriba para la Fase E del paquete IA; se apaga al final) |

Conteo del núcleo: 108 (cierre del paquete IA) → **127** (+12 ConfiguracionSegura, +3 SinPan, +4 CorsYErrores).
Simuladores y app: sin cambios en este paquete (no re-ejecutados aquí).

Las corridas #15 y #16 se capturaron antes de un ajuste cosmético del mensaje: la lista de perfiles salía de un `Set` en orden
variable (`[local, docker, test]` en una, `[test, docker, local]` en la otra); ahora el texto es fijo, "local, docker y test". La
corrida completa #18 ya incluye ese ajuste.

---

## 5 · Desviaciones del plan (con porqué)

- **D-1 · E-09 no era una fuga real en Spring Boot 4.** `server.error.include-message` está **retirada** desde 4.0.0 (deprecación de nivel
  `error`, reemplazo `spring.web.error.include-message`, según los metadatos de `spring-boot-web-server-4.1.2`), así que `always` se
  ignoraba y regía el valor por defecto (`never`). Lo demostré con el control negativo (#4 / #5). El cambio del plan
  (`include-message: never` bajo `server.error`) **tampoco** habría tenido efecto; uso las claves vigentes `spring.web.error.*` y agrego
  una prueba que impide reintroducir claves `server.error.*`. Esto debe corregirse en el STRIDE/OWASP (R8) y en la nota E-09 del plan.
- **D-2 · Validador de arranque (no pedido explícitamente).** El plan pide "falla rápido con mensaje claro"; con solo `${VAR}` sin defecto
  el fallo depende del orden de creación de beans (podía fallar antes la conexión a la BD). Además hice ejecutable el "prohibidas fuera de
  desarrollo" de D-11 (rechazo por huella SHA-256).
- **D-3 · Opción B del tablero.** Con CORS por origen exacto, abrir `index.html` como archivo (`origin: null`) ya no sirve en modo En vivo.
  No habilité `null` (lo pueden enviar iframes con sandbox y documentos locales arbitrarios); actualicé `tablero-kpis/README.md`.
- **D-4 · `docker compose up --build` NO EJECUTADO.** Docker Desktop estaba arriba, pero el Carpintero-DevSecOps lo usaba (contenedor de
  Semgrep en curso) y su DAST usa el mismo `docker-compose.yml` y los mismos puertos 8080/8090/5432. En su lugar arranqué el núcleo con el
  perfil `docker` (llaves de desarrollo de ese perfil) sobre una BD embebida (#17). Queda pendiente el `compose` real en la re-ejecución del
  DAST (R5).
- **D-5 · Certificado y BD de la evidencia en el scratchpad**, no en `backend/data/` (instrucción de la mesa). El script admite
  `AHORRA_TLS_DIR`; su destino por defecto es `backend/data/tls/`, como dice el plan.
- **D-6 · `ConfiguracionSeguraTest` levanta la aplicación real** (perfil `produccion`) para probar el fallo rápido; se salta con `Assumptions`
  si el entorno define alguna `AHORRA_*`.

---

## 6 · Riesgos conocidos

1. **Llaves de desarrollo siguen en el historial de Git** (comprometidas por definición). El validador impide su uso fuera de
   `local`/`docker`/`test`, pero un entorno real que se active con el perfil `docker` las aceptaría: ese perfil es de demo y no debe
   usarse en producción (documentarlo en R8).
2. **Credenciales de BD con valor por defecto** (`AHORRA_DB_USER/PASSWORD: ahorramas`) siguen en el perfil base: fuera del alcance
   del plan (D-11 solo nombra las 4 llaves); se recomiendan en la misma política en otra rebanada.
3. **TLS solo en el núcleo y opt-in**; sin pinning en la app, sin TLS hacia PostgreSQL ni hacia los simuladores. La clave del almacén
   queda en un archivo junto al almacén (aceptable solo en desarrollo); en Windows/NTFS `chmod 600` no tiene efecto.
4. **HSTS** lo agrega Spring Security por defecto solo en peticiones HTTPS; `max-age` de 1 año sin `preload` (correcto para desarrollo).
5. **Aviso de Surefire** `kill self fork JVM … 30 seconds after System.exit(0)` en la corrida completa (#18), sin fallos. Coincide con que
   ahora hay dos contextos de Spring en la suite (el de `CorsYErroresIntegracionTest`, con un filtro solo de prueba, más el arranque
   fallido de `ConfiguracionSeguraTest`). Comprobé que no quedan procesos `postgres` huérfanos.
6. El rechazo de orígenes `*`/`null` en `SeguridadConfig` no tiene prueba unitaria propia (el método es package-private); lo cubre la
   lectura del YAML y la prueba de integración con el origen exacto.

---

## 7 · Cómo reproducir

```bash
cd backend && ./mvnw -B test        # 127 pruebas (1 omitida)
./mvnw -B test -Dtest='ConfiguracionSeguraTest,SinPanIntegracionTest,CorsYErroresIntegracionTest'
# control negativo de /error (debe FALLAR):
./mvnw -B test -Dtest='CorsYErroresIntegracionTest#unErrorFueraDeManejadorErroresNoExponeElMensajeInterno' -Dspring.web.error.include-message=always

# TLS opt-in
bash scripts/generar_certificado_dev.sh                       # backend/data/tls/ (o AHORRA_TLS_DIR=…)
cd backend && ./mvnw spring-boot:run -Dspring-boot.run.profiles=local,tls
echo | openssl s_client -connect localhost:8443 -tls1_3        # TLSv1.3
echo | openssl s_client -connect localhost:8443 -tls1_1 -cipher 'DEFAULT@SECLEVEL=0'   # rechazado
curl -k -D - https://localhost:8443/actuator/health            # Strict-Transport-Security

# Fallo rápido fuera de los perfiles de desarrollo
SPRING_PROFILES_ACTIVE=prod ./mvnw spring-boot:run            # "Arranque detenido … falta AHORRA_JWT_SECRETO …"

# Demo intacta
cd mocks/simuladores && ./mvnw spring-boot:run ; cd backend && ./mvnw spring-boot:run ; python scripts/prueba_e2e.py
```

---

# Ronda 2 (Fase E): Carpintero-A, 2026-11-27

| Campo | Valor |
|---|---|
| Estado | `EN_DOBLE_AUDITORIA` (re-auditoría de la ronda 2) |
| Origen | `2026-11-26-s3-seg-cierre.md` §5 (E-1…E-6) y `2026-11-26-s3-seg-auditoria-claude.md`; decisión **U-20** |
| Auditoría | **Codex no disponible (U-16): este paquete solo tendrá Auditor-Claude → tope `PENDIENTE_DE_AUDITORIA_EXTERNA`**. Nota: según **U-22**, Codex volvió y hará una auditoría por paquete sobre su estado final. Lo decide la mesa. |
| Commit/push | Ninguno |
| **Incidente** | **Un mutante de control abrió y migró `backend/data/pgdata` (V10 → V12).** Ver §R2.7. Lo avisé a la mesa en cuanto lo detecté. |

> **Auditor externo (Codex): no leas 2026-11-26-s3-seg-auditoria-claude.md antes de emitir tu veredicto.**

No me apruebo a mí mismo. No hay migraciones nuevas.

## R2.1 · Contexto leído en esta ronda

- `-seg-cierre.md` y `-seg-auditoria-claude.md` (hallazgos y detalle), y `-decisiones.md` (U-20, U-21, U-22).
- Código: `ValidadorSecretos.java` completo, `application.yml` completo, `application-test.yml`, `ConfiguracionSeguraTest.java` y
  `SinPanIntegracionTest.java` completos.
- Pagos y adaptadores: `ServicioTarjetas.java`, `EmisorTarjetasHttp.java`, `PuertosPagos` (`TarjetaExterna`) y
  `SistemasExternosFalsos` (emisor falso).
- Infraestructura: `SeguridadConfig.java:75-100`, `BaseDatosEmbebidaConfig.java`, `HubIntegracionesConfig.java:44` y
  `PropiedadesIntegraciones.java`.
- Esquema: `V4__pagos.sql:18-32` (`tarjeta_credito`).
- Arranque y scripts: `backend/pom.xml`, `docker-compose.yml:29-33` y `scripts/generar_certificado_dev.sh`.
- Spring: `CorsConfiguration.checkOrigin` en el JAR `spring-web-7.0.10` (`javap`). Compara con **`equalsIgnoreCase`**.

## R2.2 · Qué cambié y por qué

**E-1 · "Sin PAN" con estímulo real y guarda en el ingreso (C-01, R-02, CP-SEG-05)**
- **(a)** Función pura nueva `pagos/dominio/DetectorPan.java`: detecta 13-19 dígitos que pasan Luhn, contiguos o en grupos de 4
  separados por espacio o guion, sin alfanuméricos al lado.
  - `ServicioTarjetas.tarjetas` (`:46-55`) la aplica antes de `guardarTarjeta` (`conFormaDePan`, `:80`) sobre `refTarjeta`, y
    también sobre `titular` y `marca`. Desviación menor: el cierre pedía solo `refTarjeta`; revisar los tres es más estricto.
  - Si hay coincidencia: no guarda la tarjeta, escribe un WARN sin el valor, registra en auditoría `TARJETA_EMISOR_DESCARTADA`
    (institución, `idUsuario` interno, motivo; **sin** valor ni referencia) y sigue con las demás.
  - Prueba unitaria: `DetectorPanTest`.
- **(b)** El emisor falso pasa a ser `SistemasExternosFalsos.EmisorFalso`. Con `conTrampaPan` entrega, junto a la tarjeta normal,
  una tarjeta con `refTarjeta = 4111111111111111`.
  - Prueba `SinPanIntegracionTest#elNucleoNoPersisteNiDevuelveUnPanAunqueElEmisorLoEnvie` (`:170`): `GET /tarjetas` y `POST …/beneficiario`
    no tienen PAN; la trampa no está en `pagos.tarjeta_credito`, la normal sí; hay evento de auditoría sin el valor.
- **(c)** `#ningunValorGuardadoTieneFormaDePan` (`:203`) hace un recorrido F1 + F2 completo con la trampa activa: tarjetas,
  beneficiario, pago `CAPTURADO` con PIN+OTP y conciliación de una fecha propia con ese pago.
  - Después **barre todas** las columnas `text`, `varchar`, `char`, `json` y `jsonb` de los 10 esquemas del núcleo y de
    `public.event_publication`. Espera **cero** coincidencias, con un detector y un Luhn **propios de la prueba**.
  - **Sin exclusiones**: `EXCLUSIONES_BARRIDO` está vacío.
  - En la suite completa el barrido corre sobre toda la BD compartida (después de OE4 y del resto) y da 0.
- **(d)** Fragmentos de columnas prohibidos ampliados: `tarjeta_numero`, `nro` + `tarjeta`/`tdc`, `bin` y `numero` en tablas `tarjeta*`.
  No chocó ninguna columna existente.
- **(e)** `EmisorTarjetasHttpSinPanTest` usa el adaptador real con el `RestClient.Builder` **de la aplicación** (sus convertidores
  JSON) y `MockRestServiceServer`. Los campos `numero`, `pan`, `cvv` y `vencimiento` se ignoran al deserializar.
- **M3 permanente:** `#elBarridoDetectaUnPanEnUnaColumnaInocua` (`:234`) mete un PAN en `alias_usuario` dentro de una
  transacción que se revierte y exige que el barrido lo encuentre.
- **Contrato:** `docs/contrato-simuladores.md` §2 (tarjetas) declara la frontera: el núcleo descarta, audita sin el valor e ignora
  los campos que no están en el contrato.

**E-2 · Credenciales de BD y huella mTLS fuera del perfil base (C-02, U-20)**
- `application.yml` base (`:12-17`, `:76`): `spring.datasource.url|username|password` = `${AHORRA_DB_URL}`, `${AHORRA_DB_USER}`,
  `${AHORRA_DB_PASSWORD}`, y `huella-certificado-mtls` = `${AHORRA_HUELLA_MTLS}`, todo **sin valor por defecto**.
- Los valores de desarrollo pasan al documento `"local | docker"` (`:99-105`), y se pueden sobrescribir por variable.
- `application-test.yml` recibe una huella propia de prueba.
- `docker-compose.yml` no se tocó: el perfil `docker` toma los valores de desarrollo y compose ya fija la BD.
- **Validador** (`ValidadorSecretos.java:147-165`):
  - Solo exige `AHORRA_DB_URL/USER/PASSWORD` si `ahorra.base-datos-embebida.habilitada` no es `true`: con la BD embebida el
    `DataSource` no los usa.
  - Siempre exige `AHORRA_HUELLA_MTLS`.
  - Fuera de desarrollo rechaza la contraseña publicada y las huellas publicadas (desarrollo y pruebas). Compara el SHA-256 del texto,
    tal cual y sin espacios en los extremos (`:80-86`). Estos valores no tienen que ser Base64.

**E-3 · Validador sin vías de elusión (C-03, CX-1…CX-3, AC H-03/H-04/H-05)**
- **Bytes, no texto.** Las huellas de llaves publicadas (`LLAVES_PUBLICADAS`, `:67`) y la detección de llave repetida usan el SHA-256
  de los **bytes decodificados** (`:137`). Así quedan cerradas a la vez la variante sin relleno y la no canónica.
- **Espacios.** Cualquier espacio en blanco, interior o en los extremos (`\n` incluido), da "contiene espacios o saltos de línea"
  (`:123`). Ya no hay `strip()`, así que el validador y los consumidores aceptan exactamente lo mismo.
- **Llaves publicadas.** Son las 4 de desarrollo **y** las 4 de `application-test.yml`. La prueba de guarda
  `#todosLosValoresPublicadosEnLosDosYamlSeRechazanEnProduccion` lee los dos YAML (llaves, huellas y contraseña).
- **Combinación de perfiles** (`:105-113`). Si hay un perfil de desarrollo junto con uno fuera de `{local, docker, test, tls}`, el
  arranque falla con "combinación de perfiles no permitida: [prod, docker]". Los perfiles no son secretos. `local,tls` sigue
  permitido, y `tls` solo no cuenta como desarrollo.
- **Llaves de las pruebas.** Las de `ConfiguracionSeguraTest` se **generan en cada corrida** (`SecureRandom`): todo literal del
  repositorio se rechaza en producción. La suite y la demo siguen con sus llaves porque `test`, `local` y `docker` son perfiles
  de desarrollo.

**E-4 · Sin perfil, el JAR no arranca en modo demo (C-04)**
- Quité `spring.profiles.default: local` de `application.yml`.
- `./mvnw spring-boot:run` sigue en `local` gracias a `spring-boot.run.profiles=local` en un **perfil Maven**
  (`demo-local-por-defecto`, `pom.xml`). Es una propiedad, no `<configuration><profiles>`, así que `-Dspring-boot.run.profiles=local,tls`
  sigue mandando.
- **Desviación respecto del cierre.** Lo puse en un perfil que solo se activa si **no** existe `SPRING_PROFILES_ACTIVE`. Con una
  propiedad simple, `SPRING_PROFILES_ACTIVE=prod ./mvnw spring-boot:run` (la reproducción de la ronda 1) habría arrancado en `local`,
  porque el argumento del plugin le gana a la variable de entorno. Verificado: con esa variable, arranca en `prod` y se detiene (§R2.4).
- El comentario de `ConfiguracionSeguraTest` (`:195-197`) ahora describe el escenario real.
- Prueba nueva: `#elArranqueRealSinPerfilFallaRapidoYNoUsaLlavesDeDesarrollo` (`:362`).

**E-5 · Rechazo de `*` y `null` en CORS probado (C-05)**
- `SeguridadConfig.java:88`: `equalsIgnoreCase("null")`. Verifiqué que `checkOrigin` compara sin distinguir mayúsculas, así que
  `NULL` configurado habilitaría `Origin: null`.
- `CorsOrigenesTest` cubre `*`, `null`, ` null `, `NULL`, `Null`, `http://*.x` y un subdominio con comodín. Comprueba que el origen
  exacto es válido, que no hay credenciales y que CORS solo aplica a `/backoffice/**` y `/demo/**`. Documenta además el
  comportamiento de Spring (`NULL` coincide con `null`).

**E-6 · Opcional, hecho**
- `generar_certificado_dev.sh`: `umask 077` va antes del `mkdir`, del almacén y de la clave.
- Los arranques reales de `ConfiguracionSeguraTest` pasan por `arranqueFallido(...)`: si la aplicación llegara a arrancar, el
  contexto se cierra de inmediato. Los dos arranques llevan además argumentos de **AISLAMIENTO** (`:379`): BD embebida temporal,
  puerto 0, worker y republicación del outbox apagados, simuladores en un puerto muerto. Este endurecimiento nació del incidente
  de §R2.7.

## R2.3 · Archivos de esta ronda

| Archivo | Cambio |
|---|---|
| `backend/src/main/java/ve/impulsatech/ahorramas/compartido/seguridad/ValidadorSecretos.java` | E-2, E-3 (reescrito) |
| `backend/src/main/java/ve/impulsatech/ahorramas/compartido/seguridad/SeguridadConfig.java` | E-5 (`equalsIgnoreCase`) |
| `backend/src/main/java/ve/impulsatech/ahorramas/pagos/dominio/DetectorPan.java` | **Nuevo** (E-1) |
| `backend/src/main/java/ve/impulsatech/ahorramas/pagos/aplicacion/ServicioTarjetas.java` | E-1 (guarda + auditoría) |
| `backend/src/main/resources/application.yml` | E-2, E-4 |
| `backend/src/test/resources/application-test.yml` | E-2 (huella de prueba) |
| `backend/pom.xml` | E-4 (perfil Maven `demo-local-por-defecto`) |
| `scripts/generar_certificado_dev.sh` | E-6 (`umask`) |
| `backend/src/test/java/ve/impulsatech/ahorramas/compartido/ConfiguracionSeguraTest.java` | E-2/E-3/E-4/E-6: llaves generadas, 9 pruebas nuevas, aislamiento de arranques |
| `backend/src/test/java/ve/impulsatech/ahorramas/compartido/seguridad/CorsOrigenesTest.java` | **Nueva** (E-5) |
| `backend/src/test/java/ve/impulsatech/ahorramas/pagos/dominio/DetectorPanTest.java` | **Nueva** (E-1a) |
| `backend/src/test/java/ve/impulsatech/ahorramas/pagos/adaptador/salida/externos/EmisorTarjetasHttpSinPanTest.java` | **Nueva** (E-1e) |
| `backend/src/test/java/ve/impulsatech/ahorramas/SinPanIntegracionTest.java` | E-1 b/c/d + M3 |
| `backend/src/test/java/ve/impulsatech/ahorramas/soporte/SistemasExternosFalsos.java` | `EmisorFalso` con trampa |
| `docs/contrato-simuladores.md` §2 | Frontera R-02 de las tarjetas del emisor |
| `docs/auditorías/2026-11-26-s3-evidencias/tls/ronda2/*` | Evidencias (27 archivos) |

## R2.4 · Evidencia ejecutada (real, 2026-11-27; `evidencias/tls/ronda2/`)

| # | Comando | Resultado |
|---|---|---|
| 1 | `mvnw.cmd -B test -Dtest=ConfiguracionSeguraTest,CorsOrigenesTest,DetectorPanTest,SinPanIntegracionTest,EmisorTarjetasHttpSinPanTest` | 35/35 verdes. `pruebas-seguridad-nuevas.log.txt` |
| 2 | Mutantes (`mutar_seg.py.txt`: reemplazos exactos sobre respaldos, con restauración y verificación byte a byte) | Ver la tabla siguiente. `mutantes-resumen.txt`, `mutante-*.log.txt` |
| 3 | `cd backend && mvnw.cmd -B test` (suite completa, versión final) | **BUILD SUCCESS: 193 ejecutadas, 0 fallos, 0 errores, 1 omitida** (`EvaluacionLlmVivoTest`, por diseño). `ArquitecturaTest` 6/6, OE4 1/1, `SinPanIntegracionTest` 7/7, `ConfiguracionSeguraTest` 20/20. `backend-mvnw-test-suite-completa.log.txt` (sha256 `4bd061fb…d43b1f`) |
| 4 | 9 arranques reales del JAR (`arranques_fallidos.ps1.txt`, valores redactados en la copia archivada) | Los **9: exit 1, 0 líneas de Hikari/Flyway/Tomcat/BD embebida, 0 valores en el log**. Detalle en la tabla de abajo. `arranques-fallidos-resumen.txt`, `arranque-*.log.txt` |
| 5 | `./mvnw spring-boot:run` **sin argumentos** + simuladores 8090 + `python scripts/prueba_e2e.py` (con el pom todavía con la propiedad simple; la versión final con perfil Maven se volvió a verificar en la fila 9) | Perfil `"local"`, BD embebida en el scratchpad, **34/34 "TODO OK"**. `arranque-local-mvnw-sin-argumentos.log.txt`, `e2e-perfil-por-defecto-mvnw.log.txt` |
| 6 | `./mvnw spring-boot:run -Dspring-boot.run.profiles=local,tls` (certificado generado en el scratchpad con el script) | `"local", "tls"`, Tomcat 8443 (https); `/actuator/health` 200 con `Strict-Transport-Security`. `arranque-local-tls.log.txt` |
| 7 | JAR `--spring.profiles.active=docker` sobre BD embebida desechable (18434) | Arranca, health 200. `arranque-docker-bd-embebida.log.txt` |
| 8 | `SPRING_PROFILES_ACTIVE=prod ./mvnw spring-boot:run` (perfil Maven inactivo) | `"prod"` → "Arranque detenido…". `arranque-mvnw-SPRING_PROFILES_ACTIVE-prod.log.txt` |
| 9 | `./mvnw spring-boot:run` sin argumentos tras el cambio a perfil Maven | `"local"`, arranca. `arranque-mvnw-sin-argumentos-perfil-maven.log.txt` |
| 10 | Apagado | Detuve solo mis procesos (núcleo, simuladores y los `postgres.exe` de `seg-e-run`): 0 escuchas en mis puertos. Hay un `postgres.exe` sobre `scratchpad/incidente-bd/pgdata:25432` que **no es mío**; no lo toqué |
| — | `mocks/simuladores ./mvnw test`, Flutter | **NO EJECUTADO**: no se tocaron |
| — | `docker compose up --build` (C-10) | **NO EJECUTADO**: Ola 3 |

Los 9 arranques de la fila 4:

| Caso | Mensaje esperado |
|---|---|
| `prod` + llave JWT de desarrollo **sin relleno** | rechazada como llave de DESARROLLO |
| `prod` + llave **no canónica** (`…MDAwMB==`) | rechazada |
| `prod,docker` sin variables | combinación de perfiles + 4 llaves + contraseña de BD + huella |
| `prod` + las 4 **llaves de prueba** | las 4 rechazadas |
| `prod` + llave con `\n` final | "contiene espacios o saltos de línea" |
| `prod` + contraseña de BD publicada | rechazada |
| `prod` + huella mTLS de pruebas | rechazada |
| `prod` sin `AHORRA_DB_*` ni huella | 4 "falta …" |
| **Sin perfil** | "No active profile set, falling back to … \"default\"" → "falta …" |

Resultado de los mutantes:

| Mutante | Qué hace | Resultado |
|---|---|---|
| M1 | Sin la guarda de ingreso | **Muere**: (b) en `:177`, y (c) en el **barrido**, que encuentra `pagos.tarjeta_credito.ref_tarjeta_emisor` (`mutante-M1-barrido-final.log.txt`) |
| M2 | Sin guarda + la vista expone `refTarjetaEmisor` en lugar del alias | **Muere** (b) |
| M3 | PAN en `alias_usuario` | El barrido lo detecta. Queda como prueba permanente (`:234`) |
| TEXTO | Comparar la huella del texto (las 8 huellas de texto) | **Muere**: `#lasVariantesDeTexto…` (`:264`) |
| COMBINA | Sin control de combinación | **Muere** (`:300`, `[prod,docker]`) |
| ESPACIOS | Sin rechazo de espacios | **Muere** (`:278`) |
| CLAVEBD | Sin rechazo de la contraseña publicada | **Muere** (`:223` guarda YAML y `:317`) |
| DEFECTO | `spring.profiles.default: local` de vuelta | **Muere** (`:368`, `:369` tras el aislamiento). Ver §R2.7 |
| CORS | Sin rechazo de `*`/`null` | **Muere** (`CorsOrigenesTest:37`) |

Las pruebas de los mutantes se ejecutaron con la versión de `ConfiguracionSeguraTest` **anterior** al aislamiento. El aislamiento no
cambia ninguna aserción. DEFECTO se repitió con la versión final (`mutante-DEFECTO-aislado.log.txt`): muere, arranca sobre una BD
temporal vacía en un puerto aleatorio y **no** toca `backend/data/`. Las marcas de tiempo de `pgdata` antes y después son iguales:
`backend-data-pgdata-mtime-antes-despues-mutante-aislado.txt`.

## R2.5 · Riesgos y límites que quedan

1. **El detector de PAN** no cubre el formato Amex 4-6-5 con separadores (sí cubre 15 dígitos contiguos). Un PAN pegado a letras
   (p. ej. `A4111…B`) no se detecta: es a propósito, para no confundirlo con hashes o identificadores.
2. **El evento `TARJETA_EMISOR_DESCARTADA` se repite** en cada `GET /tarjetas` mientras el emisor siga mandando la trampa. Es ruido
   de auditoría acotado y sin valor sensible. Se puede deduplicar en S4.
3. **El perfil `docker`** sigue aceptando los valores de desarrollo por diseño (demo con compose). Riesgo residual para R8.
4. **`./mvnw spring-boot:run` con `SPRING_PROFILES_ACTIVE` definida** no aplica el perfil `local` por defecto. Es intencional (§E-4).
5. **R8/R10 (Carpintero-B / R10):**
   - `2026-11-26-s3-proteccion-datos.md:103` ya no debe decir "por defecto `ahorramas`";
   - el README debe listar las variables obligatorias fuera de desarrollo (`AHORRA_DB_*`, `AHORRA_HUELLA_MTLS`, 4 llaves);
   - la fila R-02 de `docs/arquitectura.md` debe agregar "el núcleo descarta una referencia con forma de PAN".
6. **C-07, C-08 y C-10** quedan como en el cierre §6.

## R2.6 · Cómo reproducir

```bash
cd backend && ./mvnw -B test                                               # 193 run, 0 F, 0 E, 1 omitida
./mvnw -B test -Dtest='ConfiguracionSeguraTest,CorsOrigenesTest,DetectorPanTest,SinPanIntegracionTest,EmisorTarjetasHttpSinPanTest'
./mvnw -B -q -DskipTests package
powershell -File arranques_fallidos.ps1 -Jar target/nucleo-0.1.0-SNAPSHOT.jar -Salida <tmp>   # 9 × "OK" (reponer los literales redactados)
# Demo (perfil Maven por defecto) con BD desechable: nunca backend/data/
AHORRA_BASEDATOSEMBEBIDA_DIRECTORIO=<tmp>/pg AHORRA_ALMACEN_DIR=<tmp>/kyc ./mvnw spring-boot:run   # "local"
python scripts/prueba_e2e.py                                               # 34/34
SPRING_PROFILES_ACTIVE=prod ./mvnw spring-boot:run                         # "Arranque detenido …"
```
Mutantes: `python -I mutar_seg.py <respaldo> backend aplicar <M>` → prueba → `restaurar`.
**No repetir DEFECTO sin el aislamiento de §E-6** (ver §R2.7).

## R2.7 · Incidente: un mutante abrió y migró `backend/data/pgdata`

- **Qué pasó.** A las 10:46 corrí junto con otros el mutante **DEFECTO** (vuelve a poner `spring.profiles.default: local`). La prueba
  nueva `#elArranqueRealSinPerfil…` llamó a `SpringApplication.run` sin perfil. Con el mutante, eso levantó la aplicación **completa**
  en perfil `local`, desde `backend/` y con su configuración: BD embebida en `./data/pgdata` (puerto 15432), worker activo y
  `republish-outstanding-events-on-restart=true`.
- **Qué hizo Flyway.** Encontró la BD de demo del usuario en **v10** y aplicó **V11 y V12**. Log:
  `mutantes-validador-cors-INCIDENTE.log.txt`, líneas 48-87 (`Current version of schema "public": 10` … `now at version v12`).
  La prueba falló, como correspondía al mutante, y el contexto quedó vivo hasta el final de esa JVM de Surefire.
- **Qué no sé.** No verifiqué si el worker o la republicación del outbox llegaron a procesar algo en esos segundos, para no volver
  a abrir esa BD.
- **Lo que hice:**
  - avisé a la mesa en el acto;
  - comprobé que no queda nada escuchando en 15432 ni ningún `postgres.exe` sobre esa carpeta;
  - **no** borré, restauré ni "arreglé" nada. Flyway no se deshace: cómo restaurar (copia de respaldo o empezar de cero, como dice el README) lo decide el usuario;
  - blindé las pruebas de arranque real (§E-6, `AISLAMIENTO`) y repetí DEFECTO: ahora muere sin tocar `backend/data/`.
- **Causa raíz.** El riesgo de la prueba de arranque real ya existía (la de `produccion` de la ronda 1 tampoco estaba aislada). El
  mutante lo hizo visible porque convierte un arranque que debía fallar en uno exitoso con la configuración de la demo. La lección
  operativa: toda prueba que llama a `SpringApplication.run` con la configuración real debe llevar argumentos de aislamiento.

---

# Ronda 3 (consolidación Codex): Carpintero-C, 2026-11-27

| Campo | Valor |
|---|---|
| Estado | `EN_DOBLE_AUDITORIA` (re-auditoría doble del diff de C-12…C-16, `-seg-cierre.md` §9.4) |
| Origen | `-seg-cierre.md` §9 (Líder): ALTO **C-12** (Codex H-03 + AC R2-02) y **C-13** (Codex H-02 + AC R2-01); MEDIO **C-14** (H-04), **C-15** (H-01) y **C-16** (H-05). Decisión **U-25** |
| Autor | Carpintero-C (subagente Claude) |
| Commit/push | Ninguno |
| Migraciones | Ninguna |

> **Auditor externo (Codex): no leas 2026-11-26-s3-seg-auditoria-claude.md antes de emitir tu veredicto.**

No me auto-apruebo: lo que sigue es lo que cambié y lo que ejecuté.

**Sobre los ID.** El cierre §9.3 numera las correcciones E-7…E-12 y U-25 llama "E-10, E-11, E-12" a los BAJO. Seguí la instrucción de la mesa:
se corrigen los cinco hallazgos **C-12…C-16** (en el cierre, E-7…E-11). El único BAJO de §9.2, **R2-03** (E-12 del cierre: filtrar por usuario el
conteo de `TARJETA_EMISOR_DESCARTADA` en `ningunValorGuardadoTieneFormaDePan`), **no** se cambió (U-25: va documentado a R8). La prueba nueva
de estímulos sí filtra por usuario.

## R3.1 · Contexto leído

- `CLAUDE.md` (§4, §7, §8) y `AGENTS.md`; `README.md`, `PRODUCT.md`, `DESIGN.md`; `docs/arquitectura.md` (R-02); `docs/contrato-api.md`
  (`/tarjetas/{id}/beneficiario`) y `docs/contrato-simuladores.md` (`/suiche/beneficiarios/consulta`).
- `-contexto-mesa.md` (incidente §8), `-decisiones.md` (U-20, U-25), `-seg-cierre.md` §9, `-seg-auditoria-codex.md` (H-01…H-05) y la sección
  "Ronda 2" de `-seg-auditoria-claude.md`.
- Código: `DetectorPan`, `ServicioTarjetas`, `EmisorTarjetasHttp`, `SuicheHttp.consultarBeneficiario`, `PuertosPagos` (`Beneficiario`,
  `TarjetaExterna`, `TarjetaGuardada`), `PersistenciaPagosJdbc` (`guardarTarjeta`, `confirmarTitular`), `V4__pagos.sql:18-32`
  (`ultimos_4 CHAR(4) CHECK`, `titular_confirmado VARCHAR(120)`), `ValidadorSecretos`, `ServicioTokens.clave`, `ServicioCifrado` (`derivar` e
  índice HMAC), `SeguridadConfig.corsConfigurationSource`, `application.yml`/`application-test.yml` (orígenes y llaves publicadas),
  `SistemasExternosFalsos`, `SinPanIntegracionTest`, `DetectorPanTest`, `EmisorTarjetasHttpSinPanTest`, `ConfiguracionSeguraTest`, `CorsOrigenesTest`,
  y `SuicheService.consultarBeneficiario` del simulador (devuelve los `ultimos4` de la tarjeta: la comparación con la tarjeta guardada es compatible).

## R3.2 · Qué cambié y por qué

**C-12 (ALTO) · beneficiario validado antes de guardar, auditar o responder · `ServicioTarjetas.java:85-125`.**
- `motivoBeneficiarioInvalido()` (`:106`) devuelve el código del primer problema, nunca el valor: `ULTIMOS4_INVALIDO` (no son exactamente 4
  dígitos, o nulos), `ULTIMOS4_NO_COINCIDE` (distintos de los de la tarjeta guardada; el simulador devuelve los de la tarjeta),
  `TITULAR_INVALIDO` (nulo, vacío o de más de 120 caracteres, el largo de la columna) y `TITULAR_CON_FORMA_DE_PAN` (`DetectorPan`).
- Si hay problema (`:91-97`): WARN con la tarjeta y el código; auditoría `BENEFICIARIO_RESPUESTA_INVALIDA` (`motivo`, `idUsuario`) en su propia
  transacción; `502 SERVICIO_EXTERNO` con mensaje genérico. **No** se llama a `confirmarTitular` ni se audita `BENEFICIARIO_CONSULTADO`.
- El método ya no es `@Transactional`: la consulta HTTP al suiche va fuera de la transacción y lo válido (`confirmarTitular` + auditoría) va
  en una sola `tx.executeWithoutResult` (`:98`). Antes, un `ultimos4` nulo daba NPE en `Map.of` ⇒ 500.
- Además, `ultimos4` de la tarjeta que entrega el **emisor** también pasa por `DetectorPan` (`:136`): un PAN ahí ya no llega al `INSERT`.

**C-13 (ALTO) · `DetectorPan` con agrupaciones convencionales y barrido independiente · `DetectorPan.java`.**
- **Contiguos** (`:23`): 13-19 dígitos con Luhn delimitados por cualquier carácter **que no sea dígito**, así que un PAN pegado a letras
  (`TDC4111111111111111`) se detecta. Para no confundir hashes: si el tramo está dentro de un token alfanumérico de ≥ 32 caracteres solo
  hexadecimales, se ignora (`dentroDeTokenHexadecimal`, `:70`).
- **Agrupados** (`:26`): primer grupo de 4 y un separador `[ ./-]` entre grupos (pueden mezclarse): 4-4-4-4, 4-4-4-4-{1..3}, 4-4-4-{1..3},
  4-6-5 (Amex) y 4-6-4 (Diners). No puede ser parte de una cadena más larga de grupos (miradas atrás y adelante) ni de un UUID
  (`dentroDeUuid`, `:57`; ver caso abajo).
- Lo usan los campos de tarjeta del emisor (referencia, titular, marca, últimos 4) y el titular del beneficiario. Es un control de ingreso del
  lado seguro: ante la duda, la tarjeta se descarta (y queda auditada sin el valor).
- **Barrido de la prueba** (`SinPanIntegracionTest.tieneFormaDePan`): ya **no** copia la expresión de producción. Recorre el texto carácter a
  carácter, toma cada tramo maximal de dígitos unidos por un separador `[ -./]` con **cualquier** agrupación, exige que a los lados no haya letra
  ni dígito (así no lee tramos de hashes ni de identificadores) y marca PAN si el tramo entero o uno de sus grupos tiene 13-19 dígitos y pasa su
  Luhn propio. `EXCLUSIONES_BARRIDO` sigue vacío: no hizo falta ninguna exclusión.

**C-14 (MEDIO) · sin el cuerpo remoto en el log.**
- `EmisorTarjetasHttp.java:31-41`: `RestClientResponseException` ⇒ `ErrorNegocio.servicioExterno("El emisor <banco> respondió HTTP <código> …")`;
  otra `RestClientException` (sin respuesta o cuerpo ilegible) ⇒ `servicioExterno` con texto fijo. Ni el cuerpo ni el mensaje remoto ni la
  causa viajan.
- `ServicioTarjetas.java:72, 129`: el WARN usa `descripcionSegura(e)`: código + mensaje si es `ErrorNegocio` (texto propio del núcleo), si no
  solo la clase de la excepción. Nunca `e.getMessage()` de una excepción externa.
- **Revisión con `grep` de `log.*e.getMessage()` en `pagos` y `consolidacion`** (lo pide el §9.3):
  - `pagos/aplicacion/ServicioConciliacion.java:248,258` y `pagos/adaptador/entrada/programador/WorkerPagos.java:34`: las excepciones vienen
    de `ProcesadorPago` / `SuicheHttp`, cuyos mensajes son textos propios (`SuicheSinRespuesta("El suiche no respondió…")`,
    `"Consulta rechazada: " + código`). Sin cuerpo remoto. Sin cambio.
  - `pagos/aplicacion/ProcesadorPago.java:177`: transición de estado (dominio). Sin cambio.
  - `consolidacion/aplicacion/ServicioSincronizacion.java:76,79` y `consolidacion/adaptador/entrada/programador/SincronizacionProgramada.java:33`
    (open banking: cuentas y movimientos) y `consolidacion/aplicacion/ServicioTasas.java:64,86,103` (BCV, datos públicos): pueden llevar el
    mensaje de una excepción HTTP del simulador. **No los toqué** (otro módulo, fuera del alcance del cierre). **Quedan listados para S4**: mismo
    patrón (traducir en el adaptador + `descripcionSegura`). Riesgo: datos de cuentas (no PAN) en un log rotativo.

**C-15 (MEDIO) · llave efectiva de HMAC · `ValidadorSecretos.java:72-77, 148-160, 184-205`.**
- `PROPOSITOS_HMAC = {jwt-secreto, clave-indice}`: los que se entregan tal cual a `HmacSHA256`. `clave-pii` y `clave-boveda` pasan antes por
  SHA-256 de todos sus bytes (`ServicioCifrado.derivar`) y no tienen equivalencias.
- `llaveEfectivaHmac()` (`:198`) aplica RFC 2104 como la JCA: más de 64 bytes ⇒ SHA-256; luego se quitan los ceros finales (HMAC rellena con
  ceros hasta el bloque).
- `huellas()` (`:184`): huella de los bytes y, en los propósitos HMAC, también la de la llave efectiva. La comparación con las llaves publicadas y
  la de llaves repetidas entre propósitos usan **cualquiera** de las huellas. Las 8 huellas publicadas no cambian: ninguna llave publicada
  termina en `0x00` ni pasa de 64 bytes, así que su huella efectiva es la de sus bytes (lo comprueba la prueba al leer los dos YAML).
- No agregué un mínimo sobre la llave efectiva: una llave aleatoria de 32 bytes termina en `0x00` 1 de cada 256 veces y se rechazaría sin motivo.

**C-16 (MEDIO) · CORS: un solo origen exacto por entrada · `SeguridadConfig.java:80-110`.**
- `ORIGEN_EXACTO` (`:81`): `http(s)://host[:puerto]`, con host de nombre, IPv4 o IPv6 entre corchetes. Sin ruta, barra final, consulta, usuario,
  comas ni espacios. Cualquier otra entrada detiene el arranque (`IllegalStateException`, sin el valor).
- Después de `setAllowedOrigins` se revalida la lista **efectiva** (`:107`): si Spring la normalizó distinto de lo validado, también se detiene.
- La guarda de la ronda 2 (`*`, `null` sin distinguir mayúsculas) se conserva antes, con su mensaje.

**Contratos:** `docs/contrato-api.md` (`POST /tarjetas/{id}/beneficiario`: el 502 nuevo y la auditoría) y `docs/contrato-simuladores.md`
(`/suiche/beneficiarios/consulta`: lo que el núcleo exige). El resto de C-13…C-16 no cambia nada visible del contrato.

## R3.3 · Archivos de esta ronda

| Archivo | Cambio |
|---|---|
| `backend/src/main/java/ve/impulsatech/ahorramas/pagos/dominio/DetectorPan.java` | C-13 |
| `backend/src/main/java/ve/impulsatech/ahorramas/pagos/aplicacion/ServicioTarjetas.java` | C-12, C-14 (+ `TransactionTemplate` en el constructor) |
| `backend/src/main/java/ve/impulsatech/ahorramas/pagos/adaptador/salida/externos/EmisorTarjetasHttp.java` | C-14 |
| `backend/src/main/java/ve/impulsatech/ahorramas/compartido/seguridad/ValidadorSecretos.java` | C-15 |
| `backend/src/main/java/ve/impulsatech/ahorramas/compartido/seguridad/SeguridadConfig.java` | C-16 |
| `backend/src/test/java/ve/impulsatech/ahorramas/soporte/SistemasExternosFalsos.java` | `EmisorFalso.trampasExtra`, `SuicheFalso.beneficiarioForzado` |
| `backend/src/test/java/ve/impulsatech/ahorramas/pagos/dominio/DetectorPanTest.java` | reescrita con casos construidos |
| `backend/src/test/java/ve/impulsatech/ahorramas/SinPanIntegracionTest.java` | barrido propio + 5 pruebas nuevas |
| `backend/src/test/java/ve/impulsatech/ahorramas/pagos/aplicacion/ServicioTarjetasSinDatosRemotosEnLogTest.java` | **nueva** (C-14) |
| `backend/src/test/java/ve/impulsatech/ahorramas/pagos/adaptador/salida/externos/EmisorTarjetasHttpSinPanTest.java` | + caso C-14 |
| `backend/src/test/java/ve/impulsatech/ahorramas/compartido/ConfiguracionSeguraTest.java` | + 3 casos C-15 |
| `backend/src/test/java/ve/impulsatech/ahorramas/compartido/seguridad/CorsOrigenesTest.java` | + 3 casos C-16 |
| `docs/contrato-api.md`, `docs/contrato-simuladores.md` | beneficiario |
| `docs/auditorías/2026-11-26-s3-evidencias/tls/ronda3/seg-ronda3-*` | evidencia |

## R3.4 · Pruebas nuevas

| Prueba | Qué fija |
|---|---|
| `DetectorPanTest` (6) | **Oráculo propio**: los PAN se generan con un dígito verificador calculado por la prueba (control: reproduce 4111…1111, 3782…0005, 3056…5904 y 4222…2222). Positivos: 7 agrupaciones × 4 separadores × 3 contextos (≥ 80 casos), mezcla de separadores, contiguos de 13 a 19 dígitos pegados a letras o en JSON. Negativos: los mismos con Luhn roto; 300 SHA-256 (minúsculas, mayúsculas, con prefijo), 300 UUID, un UUID cuyos bloques centrales **sí** pasan Luhn leídos como 4-4-4-4, alias, titulares, cédula, RIF, teléfonos, fechas, montos es-VE, 12 y 20 dígitos, 5 grupos de 4 |
| `SinPanIntegracionTest.elDetectorDeLaPruebaReconoceAmexYLosSeparadoresPuntoYBarra` (`:313`) | autoprueba del barrido: Amex con espacio y guion, punto, barra, un grupo PAN dentro de un tramo más largo; UUID y fecha-hora no |
| `…elBarridoDetectaUnPanAmexEnElJsonDelOutbox` (`:325`) | control positivo revertido en `public.event_publication.serialized_event` (lo pidió Codex) |
| `…elBarridoDetectaLosFormatosNuevosEnUnaColumnaInocua` (`:342`) | control positivo revertido de los 4 formatos nuevos en `alias_usuario` |
| `…cadaFormatoNuevoQueMandeElEmisorSeDescartaSinGuardarNiDevolverElValor` (`:366`) | **estímulo por formato**: el emisor manda 6 tarjetas trampa (referencia Amex 4-6-5, con punto, con barra, pegada a letras; titular con Amex; `ultimos4` = PAN). Solo se guarda la normal; nada en la respuesta; auditoría de descarte sin el valor; barrido de toda la BD vacío |
| `…unaRespuestaDeBeneficiarioInvalidaEs502SinGuardarAuditarNiDevolverElValor` (`:404`) | **C-12**: 10 respuestas anómalas del suiche (PAN, nulo o 5 dígitos en `ultimos4`; `ultimos4` distinto; titular con PAN en 3 formas, nulo, en blanco, de 121) ⇒ 502 `SERVICIO_EXTERNO`, titular sin cambio, auditoría con el motivo esperado y sin el valor, ningún `BENEFICIARIO_CONSULTADO` nuevo, log capturado sin el valor, barrido vacío; control: la respuesta normal confirma |
| `ServicioTarjetasSinDatosRemotosEnLogTest` (2) | **C-14**: una excepción con un PAN y un titular en el mensaje no llega al WARN (sí la institución y la clase); un `ErrorNegocio` sí se registra |
| `EmisorTarjetasHttpSinPanTest.unErrorDelEmisorNoLlevaElCuerpoRemotoEnLaExcepcion` (`:52`) | **C-14**: 500 y 400 con cuerpo `{"pan":…,"titular":…}` y un 200 ilegible ⇒ `SERVICIO_EXTERNO` con banco y código; sin el cuerpo en mensaje ni causa |
| `ConfiguracionSeguraTest.laJcaConfirmaLasDosEquivalenciasDeHmac` (`:423`) | oráculo independiente: la propia JCA da la misma firma con la llave + ceros y con una llave de 80 bytes frente a su SHA-256 |
| `…unaLlaveHmacPublicadaConCerosFinalesSeRechazaFueraDeDesarrollo` (`:438`) | **C-15**: las llaves JWT e índice de los dos YAML, con ceros hasta 64 bytes ⇒ rechazadas en `produccion` (mensaje sin el valor), aceptadas en `local`; `clave-pii` con ceros no es equivalente (se acepta: es otra llave AES) |
| `…dosPropositosHmacConLaMismaLlaveEfectivaSeConsideranRepetidos` (`:458`) | **C-15**: índice = JWT + ceros, e índice = SHA-256 de un JWT de 80 bytes ⇒ "repite la llave" |
| `CorsOrigenesTest.unaEntradaCompuestaONoCanonicaDetieneElArranque` (`:67`) | **C-16**: 14 entradas (coma, `null/`, barra final, ruta, sin esquema, `ftp`, consulta, usuario, puerto inválido, espacio) ⇒ `IllegalStateException` |
| `…springNormalizaComasYBarraFinal` (`:78`) | el motivo, ejecutado: con Spring 7.0.10 `"http://localhost:8070,null"` y `"null/"` habilitan `Origin: null` |
| `…losOrigenesExactosLocalesYHttpsSiguenValiendo` (`:88`) | control: `localhost`, `127.0.0.1`, `https://…`, `[::1]` y esquema en mayúsculas siguen valiendo |

## R3.5 · Evidencia ejecutada (real, 2026-11-27; `evidencias/tls/ronda3/seg-ronda3-*`)

Mutantes en una **copia** de `backend/` en el scratchpad (sin `data/` ni `target/`), generados por `seg-ronda3-mutar_seg_r3.py.txt`. Cada uno
vuelve a copiar del repo los 6 archivos que algún mutante toca, cambia un fragmento y al final se restaura (hashes `ORIGINAL`).

| # | Comando / mutante | Resultado |
|---|---|---|
| 1 | `mvnw.cmd -o -B test -Dtest=DetectorPanTest,SinPanIntegracionTest,EmisorTarjetasHttpSinPanTest,ServicioTarjetasSinDatosRemotosEnLogTest,ConfiguracionSeguraTest,CorsOrigenesTest,CorsYErroresIntegracionTest,PagosTdcIntegracionTest,ArquitecturaTest` | **67/67** verdes. `seg-ronda3-pruebas.log.txt` |
| 2 | **M-C12**: sin validar el beneficiario | **1 fallo**: la prueba de C-12 (`:426`, el caso `ultimos4 = PAN` responde 200). `seg-ronda3-mutante-M-C12.log.txt` |
| 3 | **M-C13a**: el `DetectorPan` de la ronda 2 | **5 fallos**: 3 de `DetectorPanTest` (agrupaciones, pegado a letras y un **falso positivo** del detector viejo con `4111 1111 1111 1111 1111`), la de estímulos por formato (`:379`, se guardaron trampas) y la de C-12 (titular Amex). `seg-ronda3-mutante-M-C13a.log.txt` |
| 4 | **M-C13b**: el barrido con la expresión de la ronda 2 (la copiada de producción) | **3 fallos**: las dos autopruebas (Amex) y el control revertido del outbox. `seg-ronda3-mutante-M-C13b.log.txt` |
| 5 | **M-C13c**: sin la exclusión de UUID | **1 fallo**: el negativo del UUID con bloques que pasan Luhn. `seg-ronda3-mutante-M-C13c.log.txt` |
| 6 | **M-C14a**: el WARN vuelve a `e.getMessage()` | **1 fallo** (`:46`, el marcador aparece en el log). `seg-ronda3-mutante-M-C14a.log.txt` |
| 7 | **M-C14b**: el adaptador sin traducir las excepciones de `RestClient` | **1 fallo** (`:55`, no lanza `ErrorNegocio` y el cuerpo viaja). `seg-ronda3-mutante-M-C14b.log.txt`. (El primer intento de este mutante no compiló, por un error mío en el mutante; lo rehíce) |
| 8 | **M-C15**: huella solo de los bytes | **2 fallos**: las dos pruebas de C-15 (`:445`, `:461`). `seg-ronda3-mutante-M-C15.log.txt` |
| 9 | **M-C16**: CORS validado solo en la entrada | **1 fallo**: la de entradas compuestas (`:71`). `seg-ronda3-mutante-M-C16.log.txt` |
| 10 | `cd backend && mvnw.cmd -o -B test` (repo principal, con la ronda 4 de conciliación ya integrada) | **228 ejecutadas, 0 fallos, 0 errores, 1 omitida**, BUILD SUCCESS. `ArquitecturaTest` 6/6, OE4 1/1, `SinPanIntegracionTest` 12/12, `ConfiguracionSeguraTest` 23/23 (incluye los arranques reales aislados). `seg-ronda3-backend-mvnw-test-suite-completa.log.txt` |
| 11 | E2E con el **simulador real**: JAR recién empaquetado, `local` con BD embebida **nueva** en el scratchpad (puerto 15504), simuladores en 8090, `python scripts/prueba_e2e.py` | **34/34, "TODO OK"**; "beneficiario confirmado por el suiche → MARÍA PÉREZ": la comparación de `ultimos4` con la tarjeta guardada es compatible con el simulador. `seg-ronda3-e2e-simulador-real.log.txt`. Servicios y PostgreSQL apagados después; puertos libres |
| — | `backend/data/pgdata`, antes y después | Misma fecha de modificación más reciente; 0 archivos modificados después de las 10:50. No se tocó |

Huellas (sha256, 16): pruebas `8d301ec46f2dbb2c`, suite `cb686918e57e909e`, E2E `e697029e66128f38`, M-C12 `7b05fe8ee475259d`, M-C13a `46d89347e9fe70ea`,
M-C13b `9d7565f7a2aada89`, M-C13c `86a838ba37125272`, M-C14a `18e83ee16838270a`, M-C14b `c4039d0ce75440d4`, M-C15 `2e2b101f5c79d4b0`,
M-C16 `34e3a241a196185a`, script `ec5b2ce0122eedbf`.

**Sobre el PAN de prueba en los logs archivados.** El log de la suite contiene `4111111111111111` **una vez**: es PostgreSQL repitiendo la sentencia
literal de la prueba preexistente `laBaseDeDatosRechazaGuardarMasQueLosUltimos4` (un `UPDATE … ultimos_4 = '4111…'` que la BD rechaza). Los
logs de los mutantes lo contienen porque los mutantes, a propósito, lo dejan pasar o lo muestran en el mensaje de la aserción. Es el número de
pruebas público de Visa; no es un dato de nadie.

## R3.6 · Riesgos y límites que quedan

1. **Falsos positivos del detector (aceptados, del lado seguro).** Un identificador numérico legítimo de 13-19 dígitos que pase Luhn (1 de cada
   10) en referencia, titular o marca hace descartar la tarjeta. Pasa a R8 con los formatos cubiertos.
2. **Formatos no cubiertos.** Agrupaciones no convencionales (p. ej. 4-3-3-3 o 2-2-…), separadores distintos de espacio, guion, punto y barra
   (coma, guion bajo, salto de línea), un PAN pegado a letras **dentro** de un token hexadecimal de ≥ 32 caracteres, o un PAN escrito con
   caracteres de ancho completo. El barrido independiente tampoco mira tramos pegados a letras (para no leer hashes). R8.
3. **Logs de `consolidacion`** (C-14, listados arriba): el mismo patrón queda para S4.
4. **C-15:** el validador reconoce las equivalencias de HMAC, no la reutilización de una llave publicada **derivada** de otra forma (p. ej. un
   prefijo). Para fabricar eso hace falta aprovisionar a propósito una llave manipulada.
5. **R2-03 (BAJO)** y **R2-04 (INFO, perfil `test` en el JAR)**: sin cambios (U-25 / R8).

## R3.7 · Cómo reproducir

```
cd backend && mvnw.cmd -o -B test -Dtest=DetectorPanTest,SinPanIntegracionTest,EmisorTarjetasHttpSinPanTest,ServicioTarjetasSinDatosRemotosEnLogTest,ConfiguracionSeguraTest,CorsOrigenesTest
python -I seg-ronda3-mutar_seg_r3.py <copia>/backend <repo>/backend <dir con DetectorPan.ronda2.java y barrido.ronda2.txt> M-C12|M-C13a|M-C13b|M-C13c|M-C14a|M-C14b|M-C15|M-C16|restaurar
cd backend && mvnw.cmd -o -B test
# E2E: igual que en la ronda 4 de conciliación (BD desechable en el scratchpad, nunca backend/data/)
```

---

# Ronda 4 (final U-27): Carpintero-C, 2026-11-27

| Campo | Valor |
|---|---|
| Estado | `EN_DOBLE_AUDITORIA` (re-auditoría doble final, criterios 1-9 de `-seg-cierre.md` §10.3) |
| Origen | `-seg-cierre.md` §10 (Líder): **C-17** (ALTO, E-13), **C-18** (MEDIO, E-14), **C-16 residual** (MEDIO, E-15), **C-19** (BAJO, E-16) y, por **U-30**, **C-20** (ALTO preexistente, E-17, §10.5). Decisiones **U-27** (ronda final; el hueco heurístico que quede va a R8) y **U-28** |
| Autor | Carpintero-C (subagente Claude). Único dueño de `SuicheHttp.java`: el E-10 de Conciliación (fecha y nombre estrictos) sigue intacto |
| Commit/push | Ninguno |
| Migraciones | Ninguna |

> **Auditor externo (Codex): no leas 2026-11-26-s3-seg-auditoria-claude.md antes de emitir tu veredicto.**

No me auto-apruebo: lo que sigue es lo que cambié y lo que ejecuté.

## R4.1 · Contexto leído

- `-seg-cierre.md` §10 completo (incluido §10.5, E-17); `-decisiones.md` U-27, U-28 y U-30; las secciones "Ronda 3" de `-seg-auditoria-claude.md` (R3-01…R3-06,
  con la sonda `SondaPanAuditorTest`) y de `-seg-auditoria-codex.md` (H-02/H-03 con el contexto numérico, H-05).
- Código: `DetectorPan`, `TextoNoConfiable`, `ServicioTarjetas`, `ProcesadorPago.transicion` (`:170-195`), `ValidadorSecretos`, `SeguridadConfig`,
  `SuicheHttp.consultarBeneficiario`, `V4__pagos.sql` (`mensaje_suiche` no guarda la referencia: solo un código de ≤ 10 caracteres; la referencia
  llega a `historial_estado_pago.referencia_suiche` y al detalle de la auditoría), `SistemasExternosFalsos`, las pruebas del paquete y
  `BancoService` del simulador (las referencias de tarjeta son `TDC-<banco>-<8 hex>`: como mucho 12 dígitos seguidos, nunca una ventana).

## R4.2 · Qué cambié y por qué

**E-13 · C-17 (ALTO) · `DetectorPan` por ventanas deslizantes (`DetectorPan.java`).**
1. **Exclusiones solo por forma exacta** (`:28`, `enmascararExcluidos` en `:52`): un UUID `8-4-4-4-12` hexadecimal y un token hexadecimal de
   **exactamente** 32, 40 o 64 caracteres, delimitados por caracteres no alfanuméricos y **con al menos una letra a-f**. Un token de la misma forma
   pero solo con dígitos no se excluye, porque podría esconder un PAN (`41111111-1111-1111-1234-567890123456` se marca). Se enmascaran con letras.
2. **Tramos** (`:32`): grupos de dígitos unidos por separadores de 1 a 3 caracteres entre espacio, punto, guion, barra, guion bajo y coma. Esto
   cubre también los separadores que la ronda 3 dejaba fuera: coma, `_`, doble espacio y ` - `. Las letras cortan el tramo pero no lo anulan, así que
   `TDC4111…` se mira.
3. **Ventanas** (`algunaVentanaEsPan`, `:69`): sobre los dígitos de cada tramo, **cualquier** ventana contigua de 13 a 19 dígitos que pase Luhn,
   salvo la que es solo ceros. Ya no hay miradas de "no forma parte de una cadena más larga".
   - **Matiz que declaro:** excluir la ventana de solo ceros no está en el §10.2. Lo agregué porque `0…0` pasa Luhn (suma 0) y cualquier relleno de
     13 ceros o más (hashes de relleno `0`×64, el propio relleno de la cuarentena) se marcaría sin ser una tarjeta. Una ventana con algún dígito
     distinto de cero sigue contando aunque empiece en cero.
- **Barrido de la prueba** (`SinPanIntegracionTest.tieneFormaDePan`, `:86`): implementación **independiente**.
  - Recorre el texto carácter a carácter, sin expresiones regulares.
  - Enmascara los UUID con su propio tokenizador (cinco tokens unidos por guion) y los hexadecimales de forma exacta.
  - Acumula los dígitos con hasta 3 separadores seguidos, y recorre las ventanas **por su posición final** (al revés que producción), con su propio
    Luhn de tabla.
  - Sigue sin exclusiones por columna: `EXCLUSIONES_BARRIDO` vacío.
  - El único falso positivo que apareció en la BD de prueba lo **causaba una prueba mía de la ronda 4 de Conciliación**: un "hash" de 64 `2` en
    `archivo_liquidacion.hash_archivo`. Ese valor contiene una ventana con Luhn válido, y nunca existe en producción (ahí el hash es el SHA-256 que
    verifica el adaptador, o la cuarentena con ceros). Lo **corregí en el dato de la prueba** (`"1f".repeat(32)` / `"2e".repeat(32)` en
    `ConciliacionArchivoAjenoIntegracionTest`), sin excluir la columna.
  - Es determinista: las fechas de los datos no influyen, porque ninguna forma un tramo de 13 dígitos.

**E-14 · C-18 (MEDIO) · llaves degeneradas, en todos los perfiles (`ValidadorSecretos.java:150, 189-216`).** `materialInsuficiente()` corre después
del mínimo de largo y rechaza, sin mostrar el valor:
- una llave con **todos sus bytes iguales**: 32 ceros (llave HMAC efectiva vacía; AES derivada de un valor conocido) o 32 × `0x41`;
- una llave con **menos de 8 valores de byte distintos**: 3 bytes útiles + 29 ceros;
- en `jwt-secreto` y `clave-indice` (HMAC), una llave que tras quitar los ceros finales (la normalización de C-15) deje **menos de 32 bytes**. El
  mensaje sugiere `openssl rand -base64 48`.

Las 8 llaves publicadas cumplen las tres reglas, y hay una prueba que lo asegura, así que `local`, `docker` y `test` no se rompen.
- **Efecto que declaro:** con un mínimo de 32 bytes efectivos, una llave HMAC aleatoria de **exactamente 32 bytes** cuyo último byte sea `0x00`
  (1 de cada 256) se rechaza al arrancar: su llave efectiva mide 31 bytes. Es el umbral que pide el cierre. El mensaje explica cómo generar una de
  48 bytes, y con esa la probabilidad es despreciable.
- En las pruebas, el generador de llaves aleatorias fuerza el último byte distinto de cero (`b[31] |= 1`), y el de 80 bytes descarta los SHA-256 que
  terminan en `0x00`. Así se evitan corridas intermitentes.

**E-15 · C-16 residual (MEDIO) · CORS con forma canónica (`SeguridadConfig.java:91-141, 152`).** `origenCanonico()` analiza cada entrada con
`java.net.URI`:
- esquema `http` o `https`;
- host presente y sin punto final;
- un IPv4 con 4 octetos ≤ 255 y sin ceros iniciales;
- un IPv6 entre corchetes que `InetAddress` acepte como **literal**, sin consulta DNS (solo se llama para literales entre corchetes);
- puerto -1 o entre 1 y 65535;
- sin usuario, ruta, consulta ni fragmento.

La entrada debe ser **igual** a su forma canónica: minúsculas y sin el puerto por defecto 80/443. Se conservan la expresión de la ronda 3 como primer
filtro y la revalidación de la lista efectiva.
- **Cambio de comportamiento que declaro:** `HTTP://LOCALHOST:8070` (que la ronda 3 aceptaba) y un dominio IDN sin punycode ahora detienen el arranque.
  La configuración del repositorio (`http://localhost:8070`, `http://127.0.0.1:8070`) no cambia.

**E-16 · C-19 (BAJO) · `SuicheHttp.consultarBeneficiario` (`:47-51`).** `catch (RestClientException)` ⇒ `ErrorNegocio.servicioExterno(...)` con texto
fijo. Así un 200 ilegible o de otro tipo da 502 y no 500, sin el cuerpo ni la causa.

**E-17 · C-20 (ALTO preexistente, U-30) · `ProcesadorPago.java:185-191`.** La referencia que devuelve el suiche pasa por `TextoNoConfiable.sinPan()`
(`TextoNoConfiable.java:44`, que usa `DetectorPan`) **solo** para lo que se escribe en `historial_estado_pago` y en el detalle de `auditoria.evento`. Si
tiene forma de PAN, se guarda `[omitido: forma de PAN]`.
- No cambia la máquina de estados ni `pago_tdc.referencia_suiche` (mutable), que conserva la referencia real porque la usan la consulta por timeout y
  el emparejamiento del `Conciliador`.
- No cambia la respuesta de la API ni el contrato. Esos dos son el residual (R4.6).

**Contratos:** `docs/contrato-simuladores.md` §2 describe la regla nueva (ventanas, separadores, exclusiones exactas, la guarda de `ultimos4` del
emisor y la tasa de falsos positivos medida). `docs/contrato-api.md` (`/tarjetas/{id}/beneficiario`) agrega el 502 para una respuesta ilegible.

## R4.3 · Archivos de esta ronda

| Archivo | Cambio |
|---|---|
| `backend/src/main/java/ve/impulsatech/ahorramas/pagos/dominio/DetectorPan.java` | E-13 (reescrito) |
| `backend/src/main/java/ve/impulsatech/ahorramas/pagos/dominio/TextoNoConfiable.java` | `sinPan` (E-17) |
| `backend/src/main/java/ve/impulsatech/ahorramas/pagos/aplicacion/ProcesadorPago.java` | E-17 |
| `backend/src/main/java/ve/impulsatech/ahorramas/compartido/seguridad/ValidadorSecretos.java` | E-14 |
| `backend/src/main/java/ve/impulsatech/ahorramas/compartido/seguridad/SeguridadConfig.java` | E-15 |
| `backend/src/main/java/ve/impulsatech/ahorramas/pagos/adaptador/salida/externos/SuicheHttp.java` | E-16 (solo `consultarBeneficiario`) |
| `backend/src/test/java/ve/impulsatech/ahorramas/soporte/SistemasExternosFalsos.java` | `SuicheFalso.refSuicheForzada` (E-17) |
| `backend/src/test/java/ve/impulsatech/ahorramas/pagos/dominio/DetectorPanTest.java` | reescrita para las ventanas (8 pruebas) |
| `backend/src/test/java/ve/impulsatech/ahorramas/SinPanIntegracionTest.java` | barrido nuevo + estímulos y 3 pruebas nuevas |
| `backend/src/test/java/ve/impulsatech/ahorramas/compartido/ConfiguracionSeguraTest.java` | + 4 pruebas (E-14), generadores sin cero final |
| `backend/src/test/java/ve/impulsatech/ahorramas/compartido/seguridad/CorsOrigenesTest.java` | + 2 pruebas (E-15); se quitó `HTTP://LOCALHOST:8071` del control |
| `backend/src/test/java/ve/impulsatech/ahorramas/pagos/adaptador/salida/externos/SuicheHttpBeneficiarioTest.java` | **nueva** (E-16) |
| `backend/src/test/java/ve/impulsatech/ahorramas/ConciliacionArchivoAjenoIntegracionTest.java` | solo el dato de 2 hashes (ver E-13) |
| `docs/contrato-simuladores.md` §2, `docs/contrato-api.md` (beneficiario) | sincronizados |
| `docs/auditorías/2026-11-26-s3-evidencias/tls/ronda4/seg-ronda4-*` | evidencia |

## R4.4 · Pruebas nuevas

| Prueba | Qué fija |
|---|---|
| `DetectorPanTest.reconoceUnPanJuntoAOtrosGruposDeDigitos` (`:165`) | Los 6 casos de R3-01 (`<PAN> 12/29`, `<PAN>/12-29`, `TDC-0902-<PAN agrupado>`, `0902 <PAN>`, `MARIA 2 <Amex>`, Amex + CVV); MC + vencimiento; `MARIA 0902 <PAN>`; el **contexto numérico de Codex** ("Titular 3 cuotas 4111 1111 1111 1111 vence 12/29 cvv 123"); `pago 1500000 <PAN>`; 20 dígitos y 5 × 4 que **contienen** un PAN; coma, `_`, doble espacio, ` - `; una forma de UUID solo con dígitos que esconde un PAN |
| `…conLuhnInvalidoEnTodasLasVentanasNingunaFormaEsPan` (`:181`) | Negativos con Luhn roto en **todas** sus ventanas: se buscan con el oráculo propio de la prueba (con ventanas, `4111111111111112` sí contiene una ventana válida, `1111111111112`). También el relleno de ceros |
| `…noConfundeHashesNiUuidNiValoresLegitimosDeLosCampos` (`:193`) | 300 SHA-256 (de 64, 40 y 32 caracteres, en mayúsculas, con prefijo), 600 UUID (sueltos y tras `TDC-0902-`), el UUID cuyos bloques centrales pasan Luhn, `TDC-0902-12345678`, cédula, RIF, teléfonos, fechas, montos es-VE, `LIQ_S7B_20250610.json` y 12 dígitos |
| `…midoLaTasaDeFalsosPositivosSobreIdentificadoresAlAzar` (`:223`) | **Medición** con semilla fija 20261127, en 2 000 de cada uno: `REF-` + 16 dígitos ⇒ **1 306 (65,30 %)**; `REF-` + 12 dígitos ⇒ 0; UUID ⇒ **0**; SHA-256 ⇒ **0**. Las dos últimas se afirman en 0 |
| `SinPanIntegracionTest.elDetectorDeLaPruebaReconoceElPanJuntoAOtrosGruposDeDigitos` (`:522`) | Autoprueba del barrido: 13 formatos (ventana, separadores nuevos, pegado a letras). UUID, SHA-256, ceros y `TDC-0902-12345678` no se marcan |
| `…elBarridoDetectaUnPanJuntoAOtroGrupoEnUnaColumnaInocuaYEnElOutbox` (`:532`) | Control positivo revertido con texto **mixto** (`Mi visa 4111 1111 1111 1111 12/29`) en `alias_usuario` **y** en el JSON de `event_publication` |
| `…cadaFormatoNuevoQueMandeElEmisor…` (`:422`) | Ahora con 10 tarjetas trampa: las de la ronda 3 más `TDC-0902-4111-1111-1111-1111`, `5555 5555 5555 4444 12/29`, `3782 822463 10005 1234` y un titular `MARIA 0902 <PAN>`. Solo queda la tarjeta normal, nada en la respuesta, y el barrido de **toda** la BD (que incluye `ref_tarjeta_emisor`, `mensaje_suiche`, `auditoria.evento` y `event_publication`) queda vacío |
| `…unaRespuestaDeBeneficiarioInvalida…` (`:465`) | 13 respuestas del suiche: las de la ronda 3 más los titulares `MARIA 0902 <PAN>`, `MARIA <MC> 12/29` y `MARIA 2 <Amex>` ⇒ 502 `TITULAR_CON_FORMA_DE_PAN`. Titular sin cambio, auditoría, log y barrido sin el valor |
| `…unaReferenciaDelSuicheConFormaDePanNoLlegaAlHistorialNiALaAuditoria` (`:560`) | **E-17**: la autorización devuelve `4111 1111 1111 1111` como referencia. El pago llega a `CAPTURADO` sin cambios en el flujo; `historial_estado_pago` y la auditoría `PAGO_*` tienen el marcador y no el PAN; el barrido solo encuentra `pago_tdc.referencia_suiche`, el residual mutable documentado. La prueba lo limpia (fila y operación del suiche falso) para no contaminar otros barridos ni el archivo del día de OE4 |
| `ConfiguracionSeguraTest.unaLlaveDegeneradaSeRechazaEnTodosLosPerfilesSinMostrarla` (`:500`) | Las 3 degeneradas × 4 propósitos × `produccion`, `local`, `docker`, `test` y `local,tls` ⇒ un solo problema por caso, sin el valor |
| `…unaLlaveHmacConPocoMaterialEfectivoSeRechaza` (`:517`) | 20 bytes útiles + 28 ceros: rechazada en JWT e índice (160 bits efectivos). En `clave-pii` no aplica |
| `…lasOchoLlavesPublicadasYUnaAleatoriaTienenMaterialSuficiente` (`:532`) | Las 4 llaves de cada YAML pasan `materialInsuficiente`, y las aleatorias también en `produccion` |
| `…elArranqueRealConUnaLlaveEnCeroSeDetieneSinMostrarla` (`:546`) | Arranque real aislado en `produccion` con la JWT en cero ⇒ "Arranque detenido…" y "todos sus bytes iguales", sin el valor en la traza |
| `CorsOrigenesTest.unaAutoridadInvalidaOUnaFormaNoCanonicaDetienenElArranque` (`:110`) | Los 5 del cierre (`:99999`, `[:::]`, `https://…:443`, `:08070`, `HTTP://LOCALHOST:8070`) y 9 más (`:0`, `[::g]`, `:80`, mayúscula en el host, punto final, `999.1.1.1`, `127.0.0.01`, `_` en el host, fragmento), sin el valor en el mensaje |
| `…lasFormasCanonicasSeAceptanYCoincidenConElOriginDelNavegador` (`:121`) | Las 4 aceptaciones del cierre, y `checkOrigin(<serialización del navegador>)` devuelve cada una |
| `SuicheHttpBeneficiarioTest` (1) | **E-16**: JSON roto, un arreglo, un objeto en `titular` y una cadena suelta, todos 200 ⇒ `SERVICIO_EXTERNO`, sin el marcador ni el titular en el mensaje o la causa |

## R4.5 · Evidencia ejecutada (real, 2026-11-27; `evidencias/tls/ronda4/seg-ronda4-*`)

Los mutantes corrieron en una **copia** de `backend/` en el scratchpad, sincronizada con el repo antes de empezar. Los genera
`seg-ronda4-mutar_seg_r4.py.txt`, que usa `seg-ronda4-DetectorPan.ronda3.java.txt` y `seg-ronda4-barrido.ronda3.txt`; al final se restauran (`ORIGINAL`).

| # | Comando / control | Resultado |
|---|---|---|
| 1 | `mvnw.cmd -o -B test -Dtest=DetectorPanTest,TextoNoConfiableTest,SinPanIntegracionTest,ConfiguracionSeguraTest,CorsOrigenesTest,CorsYErroresIntegracionTest,SuicheHttpBeneficiarioTest,SuicheHttpLiquidacionTest,ConciliacionArchivoAjenoIntegracionTest,ConciliacionHashInvalidoIntegracionTest,PagosTdcIntegracionTest,ArquitecturaTest` | **116/116**. `seg-ronda4-pruebas.log.txt` (contiene la línea `TASA_FALSOS_POSITIVOS`) |
| 2 | **Criterio 2** · la sonda de Auditor-Claude (`SondaPanAuditorTest`, copiada **solo en la copia**, sin cambios) | **27/27 positivos detectados por la guarda Y por el barrido**: los 6 de VENTANA, los 4 NO-DECL y los 2 pegados a letras. SHA-256 0/2000 y UUID 0/2000 en los dos. De sus 13 "negativos" se marcan 3, como corresponde a la regla de ventanas: `visa Luhn roto` (contiene la ventana `1111111111112`), `20 digitos` y `5x4 grupos` (contienen el PAN `4111111111111111` completo). Los otros 10 dan `false` en los dos. `REF-` al azar: 1 295/2 000. `seg-ronda4-sonda-pan-auditor.log.txt` |
| 3 | **M-C17a**: el `DetectorPan` de la ronda 3 | **5 fallos**: `DetectorPanTest` (ventanas) y 4 de `SinPanIntegracionTest`: estímulos del emisor, beneficiario (`MARIA 0902 <PAN>` da 200), E-17 y el control mixto. `seg-ronda4-mutante-M-C17a.log.txt` |
| 4 | **M-C17b**: el barrido de la ronda 3 (fronteras por tramo entero) | **2 fallos**: su autoprueba de ventanas y el control positivo mixto (`:569`, el outbox). `seg-ronda4-mutante-M-C17b.log.txt` |
| 5 | **M-C18**: sin exigir material efectivo | **3 fallos**: las degeneradas (la llave en cero se acepta en `produccion`), la HMAC de 160 bits y el arranque real. `seg-ronda4-mutante-M-C18.log.txt` |
| 6 | **M-C16b**: CORS solo con la expresión de la ronda 3 | **1 fallo**: autoridad inválida o no canónica (`:114`). `seg-ronda4-mutante-M-C16b.log.txt` |
| 7 | **M-C19**: el 200 ilegible del beneficiario sin traducir | **1 fallo** (`:39`). `seg-ronda4-mutante-M-C19.log.txt` |
| 8 | **M-C20**: la referencia a los ledgers sin `sinPan` | **1 fallo**: E-17 (`:581`, el PAN en `historial_estado_pago`). `seg-ronda4-mutante-M-C20.log.txt` |
| 9 | `cd backend && mvnw.cmd -o -B test` (repo principal, con Conciliación ronda 5 y KPIs) | **251 ejecutadas, 0 fallos, 0 errores, 1 omitida**, BUILD SUCCESS. `ArquitecturaTest` 6/6, OE4 1/1, `SinPanIntegracionTest` 15/15, `ConfiguracionSeguraTest` 27/27, `CorsOrigenesTest` 9/9. `seg-ronda4-backend-mvnw-test-suite-completa.log.txt` |
| 10 | **Criterio 5** · arranque real del **JAR** en `produccion` desde el scratchpad, con la JWT de 32 bytes en cero y las demás llaves aleatorias por variables de entorno (puerto 0, BD temporal, worker apagado) | **exit 1**. "Arranque detenido… AHORRA_JWT_SECRETO tiene todos sus bytes iguales". **0** líneas de Hikari y **0** apariciones del valor en el log. `seg-ronda4-arranque-prod-llave-cero.log.txt` |
| 11 | E2E con el **simulador real**: perfil `local`, BD embebida **nueva** en el scratchpad (puerto 15504), simuladores en 8090 | **34/34, "TODO OK"**, con "beneficiario confirmado por el suiche → MARÍA PÉREZ". El log del núcleo tiene **0** descartes de tarjeta: las referencias del simulador no dan falsos positivos. `seg-ronda4-e2e-simulador-real.log.txt`. Servicios y PostgreSQL apagados después; puertos libres |
| — | `backend/data/pgdata`, antes y después | Misma fecha de modificación más reciente; 0 archivos modificados después de las 10:50. No se tocó |
| — | Arranques reales del JAR en `local,tls`, `docker` y `test` (criterio 5, segunda parte) | **NO EJECUTADO** como JAR: `local,tls` necesita el certificado de desarrollo y `docker` la BD de compose. Lo cubren la prueba de material de las 8 llaves publicadas (las de esos perfiles), la de degeneradas en esos perfiles y el arranque `local` del E2E. Queda para Auditor-Claude, que ya los corrió en la ronda 2 |

Tasa de falsos positivos archivada en `seg-ronda4-tasa-falsos-positivos.txt` (para R8, R3-04).

Huellas (sha256, primeros 16 caracteres): pruebas `1b27149479bb08ee`, suite `4d314519bea96b13`, E2E `ef177e11ee810add`, arranque en `prod` `64c9e029f6e3e8c2`,
sonda AC `d4829bbc23ad6ffc`, tasa `aa618eb3fdfb0920`, M-C17a `faec5a8213dba155`, M-C17b `5bac1e7e09ecd49c`, M-C18 `beb0b2e049e99144`, M-C16b
`e35371ed471e5426`, M-C19 `0a4f74c42de1ecd6`, M-C20 `e4d034aad430ba7b`, script `b92ce41ed250a82f`.

## R4.6 · Riesgos y límites que quedan (a R8 por U-27; sin otra ronda)

1. **Falsos positivos del lado seguro (R3-04, cifra nueva):** **65,3 %** de las referencias `REF-` con 16 dígitos al azar se descartan, contra 9,65 %
   con la regla de la ronda 3. Con ventanas, cualquier número de 16 dígitos tiene 10 ventanas y alguna pasa Luhn. En los UUID y SHA-256 de forma exacta,
   0 %. Un emisor real con referencias numéricas largas perdería tarjetas. El simulador no (12 dígitos como máximo).
2. **Residual heurístico aceptado (U-27):** separadores de 4 o más caracteres o distintos de los seis cubiertos (salto de línea, `:`, `;`); un PAN dentro
   de un token hexadecimal de forma **exacta** (32/40/64 con una letra a-f, o un UUID con una letra); dígitos de ancho completo u otros sistemas de
   numeración.
3. **E-17, residual explícito del cierre:** `pago_tdc.referencia_suiche` (mutable) y la respuesta de `POST /pagos-tdc` conservan la referencia real
   aunque tenga forma de PAN (la necesitan la consulta por timeout y la conciliación). Con el simulador, la referencia es `S7B-…`.
4. **E-14:** una llave HMAC aleatoria de exactamente 32 bytes que termine en `0x00` se rechaza (1/256). Se recomienda generar 48.
5. **E-15:** un IPv6 se exige tal como lo escribe el navegador (comprimido, `[::1]`): `[0:0:0:0:0:0:0:1]` no se normaliza y no coincidiría. Un dominio
   IDN debe ir en punycode.
6. Sin cambios, ya documentados para R8: R2-03 (U-25), R2-04 (perfil `test` en el JAR), R3-06, C-07, C-08 y los logs de `consolidacion` (C-14).

## R4.7 · Cómo reproducir

```
cd backend && mvnw.cmd -o -B test -Dtest=DetectorPanTest,SinPanIntegracionTest,ConfiguracionSeguraTest,CorsOrigenesTest,SuicheHttpBeneficiarioTest
python -I seg-ronda4-mutar_seg_r4.py <copia>/backend <repo>/backend <dir con DetectorPan.ronda3.java y barrido.ronda3.txt> M-C17a|M-C17b|M-C18|M-C16b|M-C19|M-C20|restaurar
cd backend && mvnw.cmd -o -B test
# Arranque real en prod con llave en cero (desde el scratchpad, aislado):
AHORRA_JWT_SECRETO=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA= AHORRA_CLAVE_PII=<aleatoria> AHORRA_CLAVE_INDICE=<aleatoria> AHORRA_CLAVE_BOVEDA=<aleatoria> AHORRA_HUELLA_MTLS=<aleatoria> \
  java -jar nucleo.jar --spring.profiles.active=produccion --server.port=0 --ahorra.base-datos-embebida.habilitada=true --ahorra.base-datos-embebida.directorio= --ahorra.base-datos-embebida.puerto=0 --ahorra.worker.habilitado=false
```

## R4.8 · Adenda (Carpintero-C, 2026-11-27, misma ronda, antes de la re-auditoría): ajuste de `DetectorPan` por medición

**Por qué.** Al preparar la ronda 6 de Conciliación medí la regla de ventanas sobre la referencia real del simulador del suiche
(`S7B-AAAAMMDD-NNNNNN`, `SuicheService.java:84`). La regla de R4.2 marcaba **28,00 %** (61 329/219 000): la fecha y el secuencial se unen por el guion y
forman ventanas de 13-14 dígitos. Efectos:
- E-17 escribía el marcador en `historial_estado_pago` y en la auditoría para un 28 % de pagos **legítimos**: se pierde trazabilidad, no hay fuga;
- la guarda de Conciliación E-15 habría devuelto 502 sobre archivos legítimos.

El E2E de R4.5 no lo mostró porque no mira esos ledgers.

**Cambio** (`DetectorPan.java:59`, `algunaVentanaEsPan`):
- **Dentro de un grupo contiguo** de 13 o más dígitos: cualquier ventana, como antes.
- **Una ventana que cruza separadores** debe empezar al inicio de un grupo de **exactamente 4 dígitos** y puede terminar en cualquier dígito. Toda
  agrupación impresa convencional empieza con un grupo de 4: 4-4-4-4, 4-6-5, 4-6-4, 4-4-4-4-3.
- Las exclusiones exactas, los separadores y la regla de solo ceros no cambian.

**Evidencia** (`evidencias/tls/ronda4/seg-ronda4-ajuste-*`, `seg-ronda4-sonda-pan-auditor-ajuste.log.txt`):
- referencias del simulador: **0/219 000**, con una prueba nueva y permanente `DetectorPanTest.lasReferenciasDelSimuladorDelSuicheNoSonFalsosPositivos`;
- sonda de Auditor-Claude: **27/27 positivos** en la guarda y en el barrido, y 0/2000 en SHA-256 y en UUID;
- `REF-` con 16 dígitos al azar: 65,30 % (sin cambio: es un solo grupo);
- `DetectorPanTest` 9/9 y `SinPanIntegracionTest` 15/15;
- suite **254/0/0/1** (`concil/ronda6-backend-mvnw-test-suite-completa.log.txt`);
- E2E 34/34 con la guarda E-15 activa.

**Residual nuevo (a R8, U-27):** un PAN impreso en grupos que no empiezan en 4 dígitos (p. ej. 8-8: `41111111 11111111`) **y** unido a otro grupo de
dígitos ya no se detecta. Solo, contiguo o con su propia agrupación de 4, sí se detecta.

> **Corrección de texto (cierre del Líder §11.6, R4-02 de Auditor-Claude):** la frase anterior está incompleta: no es solo 8-8. La guarda ajustada **ya
> no detecta** estas agrupaciones (el barrido de la prueba **sí** las detecta, porque es un superconjunto):
> - **8-8** (`41111111 11111111`), sola o seguida de otro grupo (p. ej. `… 12/29`);
> - **6-10**;
> - **5-5-6**;
> - **Amex 5-5-5**;
> - **un 4×4 pegado a dígitos previos** (p. ej. `09` + `4111 1111 1111 1111`).
>
> Es decir: toda agrupación cuyo primer grupo **no** tiene exactamente 4 dígitos y que va unida por separadores a otro grupo, más el 4×4 cuyo primer grupo
> queda fusionado con dígitos anteriores. Lo que **sí** se detecta: el PAN contiguo (solo o dentro de texto), 4-4-4-4, Amex 4-6-5 (también con un grupo
> posterior), 4-8-4 y `fecha-PAN` con el PAN en grupos de 4. Fuente: `evidencias/tls/ronda4-auditor-claude/sonda-residual-auditor.adenda.log.txt`
> (que además muestra sin detectar 3-4-4-5 y, en la guarda y en el barrido, el 4×4 separado por salto de línea o `:` y un PAN dentro de un SHA-256 de
> forma exacta, ya declarados en R4.6 punto 2). Residual aceptado por U-27; lo recoge R8.

**El barrido de la prueba no cambió:** sigue mirando cualquier ventana, así que es más estricto que la guarda (un superconjunto). Eso es lo deseable en un
oráculo.
