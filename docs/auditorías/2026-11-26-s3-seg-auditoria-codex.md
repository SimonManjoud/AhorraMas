# Ahorra+ · Auditoría externa de Seguridad R6 y R7

**Fecha:** 2026-11-27 · **Entrega:** 2026-11-26-s3-seg · **Estado revisado:** rondas 1 y 2, incluida la Fase E  
**Veredicto vigente** `APROBADO CON OBSERVACIONES` (Ronda 4 y adenda R4.8). Los residuales heurísticos se documentan en R8 por U-27. El hallazgo de Conciliación se informó en su alcance propio. Confianza de integración reducida.  
**Confianza:** alta para los hallazgos sustentados en código y dependencias locales. Reducida para el comportamiento integrado, porque PostgreSQL embebido no arrancó en el entorno de la auditoría.

## Alcance revisado

Revisé el diff de trabajo contra `HEAD` (`6a2a7c9`) y los archivos nuevos de R6 y R7. El alcance abarca configuración base y perfiles Maven/Spring, TLS y HSTS, el validador temprano de secretos y sus consumidores, CORS, manejo de errores del contenedor y la frontera «sin PAN» del recorrido de tarjetas y beneficiario. Abrí los adaptadores, puertos, persistencia, migraciones y pruebas que intervienen. Leí el tramo de conciliación de la prueba «sin PAN» para verificar su estímulo y el barrido posterior. La conciliación, la IA y DevSecOps tienen sus propias auditorías.

Contrasté por SHA-256 16 archivos de configuración, implementación y pruebas entre el repositorio y la copia aislada indicada. Las 16 comparaciones coincidieron. Las referencias de línea de este informe corresponden al repositorio principal. Toda ejecución del proyecto se hizo en la copia aislada, sin usar `backend/data/` ni los puertos 8080/8090.

## Contexto leído

- `AGENTS.md` y `CLAUDE.md`, en particular §4.10.
- `README.md`, `PRODUCT.md`, `DESIGN.md`, `docs/arquitectura.md` (R-02 y límites del MVP), `docs/contrato-api.md` y `docs/contrato-simuladores.md` (tarjetas y beneficiario).
- En `Documentos/`, el concepto Ahorra+ §8, los C4 de contexto, contenedores y flujos, la especificación OpenAPI y el plan de certificación (CP-SEG-05, CP-ISO-02 y controles TLS).
- En `docs/auditorías/`, `2026-11-26-s3-plan.md` (R6/R7), `2026-11-26-s3-decisiones.md` (U-16, U-20 y U-22), `2026-11-26-s3-seg-cierre.md` (E-1 a E-6), `2026-11-26-s3-seg-cambios.md` (ambas rondas) y `2026-11-26-s3-contexto-mesa.md` §8. Usé el plan de ciclo como plan del paquete.
- Evidencias de `2026-11-26-s3-evidencias/tls/` y su `ronda2/`, incluidos arranques, suites, controles negativos e incidente. La revisión fue independiente del informe del Auditor-Claude.

## Evidencia ejecutada por Codex

Comandos Maven y Java desde `backend/` de la copia aislada, con Java 21.0.8.

| Comando o comprobación | Resultado |
|---|---|
| `mvnw.cmd -o -B test "-Dtest=ConfiguracionSeguraTest,CorsOrigenesTest,DetectorPanTest,EmisorTarjetasHttpSinPanTest,ArquitecturaTest"` | Compiló 150 fuentes de producción y 41 de pruebas. Exit 1. Surefire registró 34 casos, 0 fallos de aserción, 1 error y 0 omitidos. El cuerpo de `EmisorTarjetasHttpSinPanTest` quedó **NO EJECUTADO**: carga el contexto de integración aunque use un servidor HTTP simulado. `pg_ctl` registró `could not create restricted token: error code 87` y `could not start server: error code 3`. Zonky agotó 10 000 ms con conexión rechazada. |
| `mvnw.cmd -o -B package "-Dtest=ConfiguracionSeguraTest,CorsOrigenesTest,DetectorPanTest,ArquitecturaTest"` | Exit 0, **33/33**: configuración 20, CORS 4, detector 3, arquitectura 6. Incluye los arranques negativos de Spring sin perfil y con `produccion`. JAR reempaquetado con Spring Boot 4.1.2. |
| `java -jar target/nucleo-0.1.0-SNAPSHOT.jar` con los argumentos de aislamiento de abajo, sin perfil | Exit 1 esperado. Spring usó `default`. El validador listó las ocho variables faltantes, sin valores. Cero líneas de Tomcat, Flyway, Hikari o `postgresEmbebido` en la ejecución. |
| Inspección ZIP con Python de `target/nucleo-0.1.0-SNAPSHOT.jar` y de `META-INF/*spring-configuration-metadata.json` dentro de los JAR de Boot 4.1.2 | Confirmadas las propiedades activas `spring.web.error.include-*` y la sustitución de `server.error.include-*`. El JAR de la aplicación excluye `application-test.yml`. |
| `javap -c -p` sobre `CorsConfiguration` y `StatusHandler` de Spring Web 7.0.10, `MACVerifier` y `HMAC` de Nimbus, y `HmacCore` y `HmacCore$HmacSHA256` del JDK | Confirmé la normalización de orígenes, la incorporación del cuerpo HTTP remoto a mensajes de excepción y la normalización de llaves en HMAC. Estas inspecciones no abren servicios. |
| `mvnw.cmd -B test` completo, `SinPanIntegracionTest`, `CorsYErroresIntegracionTest`, OE4 y control de arranque exitoso con aislamiento | **NO EJECUTADO** por Codex. El intento aislado anterior confirmó el impedimento de PostgreSQL embebido. |
| `mvnw.cmd spring-boot:run` en demo/TLS, handshakes OpenSSL y HSTS por HTTP sobre TLS, `python scripts/prueba_e2e.py` | **NO EJECUTADO** por Codex. Requieren un núcleo con BD disponible. La corrida E2E también requiere simuladores aislados. |
| `docker compose up --build`, tablero en vivo y ZAP final | **NO EJECUTADO** por Codex. Pendientes de verificación integrada de la mesa. El Compose actual publica los puertos reservados. |
| `mocks/simuladores/mvnw.cmd test`, `flutter analyze`, `flutter test` | **NO EJECUTADO**. Sin cambios de simulador ni Flutter en este paquete. |

Comando exacto del arranque del JAR, sin el filtro de salida de PowerShell:

```powershell
java -jar target/nucleo-0.1.0-SNAPSHOT.jar '--server.address=127.0.0.1' '--server.port=0' '--spring.main.banner-mode=off' '--ahorra.base-datos-embebida.directorio=' '--ahorra.base-datos-embebida.puerto=0' '--ahorra.almacen-objetos.directorio=target/objetos-kyc-arranque-prueba' '--ahorra.worker.habilitado=false' '--spring.modulith.events.republish-outstanding-events-on-restart=false' '--ahorra.integraciones.url-simuladores=http://127.0.0.1:9'
```

### Evidencia de la mesa inspeccionada

- `tls/handshakes-openssl.txt:3-43` registra TLS 1.3 con AES-GCM y TLS 1.2 con ECDHE/AES-GCM, rechazo de TLS 1.0, TLS 1.1 y la suite CBC sondeada, y un 200 con HSTS. `tls/ronda2/arranque-local-tls.log.txt:1-3` confirma el arranque HTTPS en la ronda 2. El certificado es autofirmado y el cliente de la captura omitió su validación para observar la cabecera.
- `tls/ronda2/arranques-fallidos-resumen.txt:3-11` registra nueve exit 1, cero líneas de infraestructura y cero valores volcados en los casos probados. Los logs Maven de ronda 2 confirman por separado el perfil `prod` con la variable explícita y `local` al usar el perfil Maven por defecto. El E2E archivado tiene 34 comprobaciones OK y corresponde al pom anterior al último ajuste del perfil Maven. El arranque posterior con ese ajuste tiene su propio log.
- `tls/ronda2/backend-mvnw-test-suite-completa.log.txt:709-712` registra 193 casos informados, 0 fallos, 0 errores y 1 omitido. El SHA-256 coincide con el registrado en cambios. `SinPanIntegracionTest` 7/7, `CorsYErroresIntegracionTest` 4/4 y OE4 1/1 figuran en ese mismo log. El corte focalizado registra 35 casos verdes. Son ejecuciones de la mesa.
- `tls/ronda2/mutante-M1-barrido-final.log.txt:154-188` prueba que el barrido detectó la referencia contigua en `pagos.tarjeta_credito.ref_tarjeta_emisor`. M2 falla en la aserción de inclusión/exclusión de tarjetas antes de comprobar la respuesta por contenido. M3 es la prueba permanente que detecta un PAN sintético en `alias_usuario` dentro de una transacción revertida. Esta evidencia discrimina el estímulo ensayado y la ausencia de la guarda.
- `tls/ronda2/mutantes-validador-cors-INCIDENTE.log.txt:48-87` registra la migración imprevista de la BD de demo de v10 a v12. El §8 del contexto registra que la mesa inspeccionó una copia y encontró las migraciones como único efecto observado. `tls/ronda2/mutante-DEFECTO-aislado.log.txt:80-115` muestra el control posterior sobre esquema vacío, PostgreSQL y Tomcat en puertos efímeros y cierre del contexto. Las marcas comparadas de la BD de demo coinciden en `tls/ronda2/backend-data-pgdata-mtime-antes-despues-mutante-aislado.txt:1-4`. No volví a abrir esa BD.

## Hallazgos abiertos

| ID | Severidad | Corrección o regla afectada | Hallazgo |
|---|---|---|---|
| H-01 | ALTO | E-3, U-20, §4.10, CP-ISO-02 | El validador compara la llave decodificada, pero el consumidor HMAC puede usar la misma llave efectiva. |
| H-02 | ALTO | E-1, R-02, CP-SEG-05 | La guarda y el barrido comparten un patrón que omite formatos de PAN. |
| H-03 | ALTO | R-02, CP-SEG-05, contrato F2 | El titular y los últimos cuatro del beneficiario cruzan la frontera del suiche sin validación. Ruta preexistente. |
| H-04 | ALTO | R-02, CP-SEG-05, registros sin datos de tarjeta | El tratamiento de fallos del emisor puede escribir el cuerpo remoto en el log. Ruta preexistente. |
| H-05 | MEDIO | E-5, R7, lista CORS explícita | Spring normaliza la lista después de que se validan sus orígenes. |

### H-01 · La huella de bytes no representa todas las equivalencias de HMAC

**Evidencia.** `backend/src/main/java/ve/impulsatech/ahorramas/compartido/seguridad/ValidadorSecretos.java:129-143` calcula SHA-256 sobre los bytes decodificados y aplica un mínimo de 32 bytes sin longitud máxima. `backend/src/main/java/ve/impulsatech/ahorramas/compartido/seguridad/ServicioTokens.java:56-57` entrega esos bytes a HmacSHA256 y `backend/src/main/java/ve/impulsatech/ahorramas/compartido/seguridad/SeguridadConfig.java:102-104` usa HS256. El índice ciego también usa HmacSHA256 (`backend/src/main/java/ve/impulsatech/ahorramas/compartido/cifrado/ServicioCifrado.java:31-36`). El proveedor JCA normaliza la llave a un bloque antes de autenticar, por lo que entradas decodificadas distintas pueden representar la misma llave efectiva.

**Escenario.** Si la configuración aprovisiona una llave efectiva equivalente a una publicada, la huella de los bytes puede diferir y el validador aceptarla. Para JWT, la firma y la verificación conservarían material de autenticación conocido. Es un defecto en el control de arranque y requiere que se aprovisione esa configuración. Las variantes de representación Base64 de U-16 sí quedan cerradas en las pruebas actuales.

**Corrección y prueba.** Comparar las huellas del material efectivo de las llaves HMAC con las llaves publicadas correspondientes. Verificar también la separación entre los propósitos HMAC y conservar la compatibilidad de las llaves en uso. Agregar un control unitario con llaves sintéticas equivalentes para el proveedor y huellas de entrada distintas. Exigir rechazo temprano sin mostrar las llaves.

### H-02 · La guarda y el barrido tienen puntos ciegos comunes

**Evidencia.** `backend/src/main/java/ve/impulsatech/ahorramas/pagos/dominio/DetectorPan.java:14-29` reconoce 13–19 dígitos contiguos o una agrupación que comienza con cuatro bloques de cuatro. Un PAN de 15 dígitos en grupos 4-6-5 queda fuera. La guarda utiliza ese criterio antes de guardar y el campo admite hasta 80 caracteres. `backend/src/main/java/ve/impulsatech/ahorramas/pagos/aplicacion/ServicioTarjetas.java:43-58`, `backend/src/main/resources/db/migration/V4__pagos.sql:18-25`.

**Escenario.** Si el emisor devuelve una referencia con ese formato de tarjeta, la guarda no la reconoce y el repositorio puede guardarla como referencia opaca. El barrido usa una implementación separada de Luhn, pero repite la misma expresión de candidatos. También excluye números pegados a letras. Lee texto, `varchar`, `char`, JSON y JSONB en diez esquemas y el outbox, sin exclusiones, pero escanea JSON serializado como texto. El control positivo existente inserta un PAN en un campo de texto ordinario. Así distingue el caso contiguo o de cuatro bloques que ensayó la mesa, sin demostrar la ausencia de PAN en todos los formatos ni un control positivo específico en el outbox. `backend/src/test/java/ve/impulsatech/ahorramas/SinPanIntegracionTest.java:40-103`, `:234-255`.

**Corrección y prueba.** Especificar la frontera de referencia opaca y reconocer al menos las agrupaciones de tarjeta convencionales, conservando negativos de hash, UUID, alias legítimos y Luhn inválido. Luhn también puede coincidir por azar con un identificador numérico legítimo, por lo que conviene incluir casos representativos de los campos que se barren. Construir casos independientes del patrón productivo. Incluir un estímulo de emisor para cada formato admitido y un control positivo revertido en el contenido JSON del outbox. Verificar el descarte, la ausencia del valor en persistencia y respuesta, y el evento de auditoría sin dato sensible.

### H-03 · La confirmación de beneficiario persiste y devuelve texto del suiche sin verificar

**Evidencia.** `backend/src/main/java/ve/impulsatech/ahorramas/pagos/aplicacion/ServicioTarjetas.java:69-76` guarda el titular recibido, incorpora `ultimos4` a auditoría y devuelve ambos campos. La respuesta del suiche llega como DTO sin validación de esos campos. El UPDATE admite texto de hasta 120 caracteres, y la vista de tarjetas incluye el titular persistido. `backend/src/main/java/ve/impulsatech/ahorramas/pagos/adaptador/salida/externos/SuicheHttp.java:38-44`, `backend/src/main/java/ve/impulsatech/ahorramas/pagos/adaptador/salida/persistencia/PersistenciaPagosJdbc.java:82-85`, `backend/src/main/resources/db/migration/V4__pagos.sql:24-25`, `backend/src/main/java/ve/impulsatech/ahorramas/pagos/aplicacion/ServicioTarjetas.java:84-89`.

**Escenario.** La consulta puede recibir de un suiche defectuoso un titular con un PAN o un valor de `ultimos4` que exceda cuatro dígitos. El primero puede persistir y salir en la API. El segundo puede acabar en la respuesta y en el detalle de auditoría. La prueba que introduce la tarjeta trampa verifica la respuesta del beneficiario de la tarjeta normal, sin un estímulo anómalo en esa respuesta. `backend/src/test/java/ve/impulsatech/ahorramas/SinPanIntegracionTest.java:168-192`.

**Corrección y prueba.** Validar el titular y exigir exactamente cuatro dígitos en `ultimos4` antes de escribir o responder. Rechazar la respuesta externa inválida con el error de integración del contrato y metadatos seguros. Agregar un caso independiente con beneficiario sintético inválido y comprobar que no cambia el titular guardado y que el dato no llega a la API ni a auditoría.

### H-04 · Un error del emisor puede registrar el cuerpo externo

**Evidencia.** `backend/src/main/java/ve/impulsatech/ahorramas/pagos/adaptador/salida/externos/EmisorTarjetasHttp.java:21-25` usa `retrieve()` con el manejador de estado por defecto. `backend/src/main/java/ve/impulsatech/ahorramas/compartido/integracion/HubIntegracionesConfig.java:34-45` no lo reemplaza. Confirmé por bytecode que `StatusHandler` incorpora el cuerpo HTTP al mensaje de las excepciones 4xx/5xx. `backend/src/main/java/ve/impulsatech/ahorramas/pagos/aplicacion/ServicioTarjetas.java:61-63` escribe `e.getMessage()` en WARN.

**Escenario.** Si una respuesta de error del emisor contiene datos de tarjeta, el manejador puede registrarlos antes de que el producto llegue a validar un DTO. El WARN específico del descarte normal sí omite el valor.

**Corrección y prueba.** Registrar la institución, la categoría del fallo y, si es necesario, el código HTTP. Omitir el cuerpo y el mensaje libre de la excepción en esa frontera. Agregar un caso del adaptador con un error que incluya un marcador sintético sensible y comprobar que el WARN y la respuesta local lo omiten.

### H-05 · La validación CORS actúa antes de la normalización de Spring

**Evidencia.** `backend/src/main/java/ve/impulsatech/ahorramas/compartido/seguridad/SeguridadConfig.java:80-98` recorta espacios y rechaza comodines y `null` en la lista de entrada. En Spring Web 7.0.10, `setAllowedOrigins` interpreta listas delimitadas por comas y elimina la barra final de cada origen. `checkOrigin` utiliza la lista resultante y compara sin distinguir mayúsculas. Los negativos existentes prueban formas directas y cambios de mayúsculas, no el resultado de esa normalización. `backend/src/test/java/ve/impulsatech/ahorramas/compartido/seguridad/CorsOrigenesTest.java:34-51`.

**Escenario.** Una entrada de configuración puede superar la comprobación inicial y transformarse en el origen opaco prohibido en la lista efectiva. El alcance se limita a backoffice y demo, con credenciales CORS deshabilitadas. Los valores que trae el repositorio no activan ese escenario.

**Corrección y prueba.** Validar cada entrada como un solo origen HTTP(S) con host y puerto opcional, o validar el conjunto efectivo tras la normalización de Spring. Probar que una entrada compuesta o no canónica que se normalice a un origen opaco impide crear el bean y que los orígenes locales explícitos conservan el comportamiento actual.

## Controles verificados

- **TLS y errores.** El perfil `tls` conserva TLS 1.2/1.3 y limita suites a AEAD. La configuración y la evidencia archivada concuerdan con HSTS sobre HTTPS. El script aplica `umask 077` antes de crear material. Las claves `spring.web.error.*` son las de Boot 4.1.2 y tienen valores restrictivos. La respuesta de los errores de negocio sigue su manejador. La mejora C-08 sobre la forma de `/error` queda registrada por la mesa para S4. `backend/src/main/resources/application.yml:31-39`, `:147-175`, `scripts/generar_certificado_dev.sh:25-47`.
- **Perfil base y U-20.** Las cuatro llaves, la URL, el usuario, la contraseña de BD y la huella mTLS carecen de valores por defecto en el documento base. El validador exige BD externa cuando no se habilita la embebida, exige la huella siempre, rechaza los valores publicados probados y las mezclas `prod`/desarrollo. El comparador de llaves detecta las representaciones Base64 equivalentes probadas y el validador rechaza espacios sin imprimir el contenido. El arranque del JAR sin perfil falla con la configuración base. El perfil Maven conserva la demo para el comando de desarrollo. `backend/src/main/resources/application.yml:9-17`, `:50-82`, `backend/src/main/java/ve/impulsatech/ahorramas/compartido/seguridad/ValidadorSecretos.java:94-165`, `backend/pom.xml:34-44`.
- **Aislamiento tras el incidente.** Las dos pruebas reales pasan por `arranqueFallido`. Su argumento de directorio vacío prevalece sobre `./data/pgdata`; el constructor omite `setDataDirectory` y el PostgreSQL embebido elige su ubicación temporal. PostgreSQL y Tomcat usan puerto 0, el almacén KYC queda bajo `target/`, se desactivan el worker y la republicación del outbox, y se cierra el contexto si llega a arrancar. La regresión que activaba `local` ya no abre la BD de demo mediante esos arranques. Verificado en código y corroborado por el control archivado, con los arranques negativos repetidos en esta auditoría. `backend/src/test/java/ve/impulsatech/ahorramas/compartido/ConfiguracionSeguraTest.java:347-393`, `backend/src/main/java/ve/impulsatech/ahorramas/compartido/infraestructura/BaseDatosEmbebidaConfig.java:27-41`, `backend/src/main/resources/application.yml:120-128`.

## Condiciones para aprobar

1. Cerrar H-01 a H-04 con correcciones y pruebas que cubran la llave efectiva, las formas de PAN, la respuesta de beneficiario y los fallos HTTP del emisor. Cerrar H-05 o conseguir aceptación escrita de la observación MEDIO.
2. Reauditar el diff y repetir la selección de seguridad y la suite del backend, incluida OE4, en un entorno con PostgreSQL disponible, BD desechable y puertos aislados. Verificar el descarte y el barrido con el contenido de outbox comprobado. Conservar el control de regresión de arranque aislado.
3. Completar las verificaciones de integración que el plan deja pendientes para el estado final del paquete, incluidos el E2E con el perfil Maven definitivo, Compose, el tablero en vivo y el DAST de Ola 3. Registrar los resultados reales.

# Ronda 3 · Re-auditoría externa de Seguridad · 2026-11-27

**Veredicto: RECHAZADO.** Un ALTO compartido por H-02 y H-03 y un MEDIO en H-05. H-01 y H-04 quedan cerrados. Confianza alta en los resultados sin BD y reducida para la integración. El encabezado histórico de las rondas 1 y 2 registró RECHAZADO con 0 CRÍTICOS, 4 ALTOS, 1 MEDIO, 0 BAJOS y 0 INFO.

## Alcance y contexto leído

- `AGENTS.md`, `CLAUDE.md` §§4, 6 y 8, `README.md`, `PRODUCT.md`, `DESIGN.md`, `docs/arquitectura.md` §5 y F2, `docs/contrato-api.md` §4 y `docs/contrato-simuladores.md` §§2–3. Consulté los pasajes pertinentes del concepto, los C4 de contexto, contenedores y flujos, OpenAPI y el plan de certificación (CP-SEG-05, CP-ISO-02). Para el alcance de datos de esta ronda usé el SQL vigente. El E-R de Lucid quedó fuera de alcance.
- `2026-11-26-s3-plan.md` (R6/R7, plan común), `2026-11-26-s3-seg-cierre.md` §9, `2026-11-26-s3-decisiones.md` U-25, `2026-11-26-s3-contexto-mesa.md` §8, el informe propio y la Ronda 3 de `2026-11-26-s3-seg-cambios.md` con su evidencia en `2026-11-26-s3-evidencias/tls/ronda3/`. La revisión fue independiente del informe del Auditor-Claude. U-25 pide corregir C-12…C-16. La numeración de los BAJO en U-25 difiere del §9.3, donde R2-03 figura como E-12 y queda documentado para R8.
- Revisé el código y las pruebas en el snapshot `snap-seg-r3-codex`, incluidos los puertos, los adaptadores de emisor, suiche y persistencia, el controlador, el mapeo de errores, el esquema de tarjetas y los consumidores de llaves. De 25 archivos comparados por SHA-256 con el repositorio, 23 coincidieron. Las diferencias en `SuicheHttp.java` y `SistemasExternosFalsos.java` corresponden a descarga y validación del archivo de liquidación. Las rutas de beneficiario y los estímulos de Seguridad coinciden.

## Evidencia ejecutada

| Comando y método | Resultado de Codex |
|---|---|
| `jshell '-J-Dfile.encoding=UTF-8' '-J--add-modules=java.sql' --no-startup --execution local --feedback silent`, con entrada estándar desde el snapshot. Compilé con Java 21 en memoria (`JavaCompiler -proc:none --release 21`) y cargué los recursos del snapshot y los JAR de la caché Maven. | Compilaron 194 fuentes, incluido el arnés. Se ejecutaron por reflexión 16 métodos de prueba (6 `DetectorPanTest`, 7 `CorsOrigenesTest`, 3 de HMAC de `ConfiguracionSeguraTest`) y cinco bloques de sondas. Los ocho bloques concluyeron. Las sondas del beneficiario y de CORS confirmaron los defectos descritos abajo. |
| En el mismo JShell, invocación del detector y la función de barrido, del servicio con puertos y transacción doblados, del mapeador HTTP real, del adaptador con `MockRestServiceServer` y captura de WARN, del validador con JCA y del bean CORS real con propiedades indexadas. | Detector 8 positivos y 6 negativos. Barrido 4 positivos y 6 negativos, con la limitación indicada en H-02. Beneficiario 11 rechazos y un válido, más el caso residual. Emisor tres respuestas HTTP simuladas y cuatro WARN filtrados. HMAC dos equivalencias independientes. CORS cuatro orígenes válidos, seis rechazos y tres configuraciones residuales aceptadas. |
| `node -e "for (const value of ['http://localhost:99999','http://[:::]:8070','https://panel.audit.test:443','http://localhost:08070']) { try {const url=new URL(value); console.log('valid',url.origin)} catch {console.log('invalid')} }"` | Rechazó el puerto fuera de rango y la IPv6 malformada. La serialización omitió el puerto HTTPS por defecto y eliminó el cero inicial de un puerto explícito. |
| `backend/mvnw.cmd -B test` completo, integración con PostgreSQL (incluidos `SinPanIntegracionTest`, CORS HTTP y OE4) y `python scripts/prueba_e2e.py`. | **NO EJECUTADO por Codex.** La ronda se ejecutó sin BD ni escritura de artefactos de pruebas. En la ronda anterior, el intento aislado de PostgreSQL embebido falló con `could not create restricted token: error code 87`. El arranque de PostgreSQL quedó sin reintento en esta ronda. Las sondas usaron puertos de aplicación simulados en memoria, sin escuchar en 8080/8090 ni acceder a `backend/data`. |
| `mocks/simuladores/mvnw.cmd test`, `flutter analyze`, `flutter test`, Compose, tablero y DAST. | **NO EJECUTADO por Codex.** Fuera del diff acotado de esta ronda o requieren arranques externos. |

La evidencia de la mesa registra 67 pruebas focalizadas verdes (`seg-ronda3-pruebas.log.txt:539–542`) y 228 casos en la suite completa, con 0 fallos, 0 errores y 1 omitido (`seg-ronda3-backend-mvnw-test-suite-completa.log.txt:718–721`). Incluye Arquitectura 6/6, OE4 1/1 y SinPan 12/12. Los ocho controles de mutación archivados fallan con aserciones, incluido M-C13b al volver al barrido anterior. El E2E archivado registra 34 pasos `[OK ]`, termina con `TODO OK` y confirma el beneficiario con el simulador real. Verifiqué los prefijos SHA-256 de los 11 logs contra la entrega de la mesa.

## Hallazgos

| ID | Estado en Ronda 3 | Evidencia principal |
|---|---|---|
| H-01 / C-15 | **Cerrado** | `ValidadorSecretos.java:150–158,184–205` compara huellas efectivas de HMAC y rechaza equivalencias sin emitir llaves. |
| H-02 / C-13 | **Abierto, ALTO** | `DetectorPan.java:26–27,46–50` deja fuera un PAN de formato convencional en determinado contexto numérico. El barrido ya tiene lógica independiente. |
| H-03 / C-12 | **Parcial, bloqueado por H-02** | `ServicioTarjetas.java:88–122` valida `ultimos4` y emite 502 en los casos que reconoce. La brecha del detector todavía permite que un titular inválido llegue al puerto de persistencia y a la respuesta. |
| H-04 / C-14 | **Cerrado** | `EmisorTarjetasHttp.java:31–38` descarta cuerpo y causa remotos. `ServicioTarjetas.java:70–72,129–130` pasa una descripción filtrada al WARN. |
| H-05 / C-16 | **Abierto, MEDIO** | `SeguridadConfig.java:81–82,98–109` bloquea la normalización problemática original, pero admite autoridades inválidas y no exige la forma serializada del origen. |

### H-01 · Llave efectiva de HMAC

Verificado en código y ejecutando. JCA confirmó las equivalencias por ceros finales y por reducción SHA-256 de una llave mayor de 64 bytes. El validador rechazó ambas duplicidades sintéticas sin imprimir valores. Las pruebas del snapshot comprobaron también las llaves publicadas de ambos YAML con ceros finales fuera de desarrollo, el control permitido en `local` y el tratamiento distinto de la llave AES de PII. Aplica `CLAUDE.md` §4.10, CP-ISO-02 y E-10.

### H-02 y H-03 · La detección depende del contexto del texto

Verificado ejecutando. `DetectorPan` reconoce Amex 4-6-5, punto, barra y PAN pegado a letras, incluso con agrupación. Los negativos de Luhn, hash, UUID, alias y cédula dieron el resultado esperado. `SinPanIntegracionTest.java:61–119,128–152` recorre el texto y calcula Luhn por su cuenta, sin copiar la expresión de producción. Detectó los cuatro positivos aislados y omitió el caso contiguo pegado a letras, coherente con sus fronteras alfanuméricas. El control de outbox figura en `:323–337` y quedó verificado por lectura y evidencia de la mesa.

R-02, CP-SEG-05, E-7/E-8 y `docs/contrato-api.md:214–217` exigen que un PAN convencional no llegue a persistencia ni respuesta. En una sonda con titular sintético que contenía un PAN agrupado en un texto con otras cifras, el servicio llamó a `confirmarTitular`, registró `BENEFICIARIO_CONSULTADO` y devolvió el titular íntegro. El evento contenía solo los últimos cuatro. `DetectorPan.java:26–27` descarta el candidato por el contexto numérico y `ServicioTarjetas.java:119–122` acepta el titular en ese caso. `PersistenciaPagosJdbc.java:83–85` escribe el titular y `V4__pagos.sql:24–25` exige presencia y limita la longitud del titular. Verifiqué la llamada al puerto y el DTO con dobles. El efecto sobre una fila de PostgreSQL quedó **NO EJECUTADO**.

En las otras 11 respuestas inválidas, el servicio llamó solo a la auditoría de rechazo con el motivo y el ID de usuario. Incluyeron respuesta nula, últimos cuatro nulos, no numéricos, de longitud incorrecta o distintos, y titulares ausentes, demasiado largos o con PAN reconocido. El mapeador real devolvió 502 con texto genérico. La respuesta válida confirmó los cuatro dígitos coincidentes y llamó a persistencia y auditoría dentro del mismo bloque transaccional.

**Corrección y prueba sugerida.** Ajustar la guarda para reconocer un PAN convencional en texto con cifras adicionales. Validar por separado la gramática del titular si el contrato admite un conjunto definido de caracteres. Añadir un estímulo de regresión por contexto numérico en los recorridos del emisor y del suiche. Afirmar ausencia del dato en la fila, la respuesta, la auditoría y el outbox. Incorporar un control de barrido con texto mixto o una aserción independiente de ausencia del estímulo completo. Actualizar `docs/contrato-simuladores.md:101–104`, que conserva la descripción de grupos de cuatro y omite la guarda de `ultimos4` del emisor.

### H-04 · Cuerpo remoto y WARN del emisor

Verificado ejecutando el adaptador y el servicio. HTTP 400, 500 y 200 con JSON ilegible se tradujeron a `SERVICIO_EXTERNO` sin el cuerpo ni causa. El WARN conservó la institución y los datos diagnósticos del error local. Con una excepción externa genérica conservó solo la clase, sin mensaje remoto ni traza. La rama `ErrorNegocio` usa `n.getMessage()` para imprimir el texto local construido por el adaptador. E-9 pide prescindir de mensajes libres. Para que la restricción se mantenga con otros adaptadores, el test puede exigir campos estructurados de código y estado HTTP. No se observó el cuerpo remoto en el recorrido actual. Los otros puntos de registro de consolidación quedan identificados en la entrega para S4.

### H-05 · Validación efectiva y origen canónico

Verificado ejecutando el bean en Spring Web 7.0.10. Rechazó entradas compuestas, `null/` y la barra final. Conservó los cuatro orígenes válidos y bloqueó un origen ajeno. La comparación posterior a `setAllowedOrigins` comprueba que Spring conservó la lista. La validez de cada entrada depende de `ORIGEN_EXACTO`. La lista retuvo un puerto superior a 65535 y una IPv6 malformada, ambos rechazados por el analizador URL de Node. También retuvo un origen con el puerto HTTPS por defecto explícito, mientras `checkOrigin` rechazó su serialización canónica sin ese puerto. El efecto verificado es que una configuración que supera el arranque puede dejar al backoffice o al demo sin acceso CORS desde el origen previsto. Aplica R7/E-11.

**Corrección y prueba sugerida.** Validar esquema, host y rango de puerto con análisis de URL, exigir una entrada canónica por origen y mantener el control de la lista efectiva. Añadir negativos para IPv6 malformada y puerto fuera de rango, y una aserción de coincidencia con el origen serializado para el puerto por defecto. Conservar los controles de normalización de Spring y los orígenes locales explícitos.

## Condiciones para aprobar

Cerrar el defecto compartido H-02/H-03 y la validación pendiente de H-05. Repetir los controles afectados con el diff corregido. Confirmar con PostgreSQL desechable y puertos aislados que el suiche y el emisor rechazan los nuevos estímulos, y que ni el dato ni un cambio de titular quedan en persistencia o en la respuesta. La evidencia archivada de esta entrega cubre los estímulos de la mesa y los resultados de integración de su corrida.

## Ronda 4 (final) · 2026-11-27

**Veredicto externo: APROBADO CON OBSERVACIONES para el snapshot indicado.** El alcance cubre E-13 a E-17 de Seguridad. Confianza alta en las sondas sin BD y reducida para los recorridos con PostgreSQL. La comparación con el árbol principal encontró un cambio posterior en el detector y un ALTO de integración con Conciliación. Quedan consignados abajo. U-27 acepta el residual heurístico en R8 y U-28 reserva la reapertura para un CRÍTICO nuevo que mueva dinero. En esta ronda no se observó un caso de ese tipo.

### Alcance y contexto leído

- `AGENTS.md`, `CLAUDE.md` §§4, 6–8, `README.md`, `PRODUCT.md`, `DESIGN.md`, `docs/arquitectura.md` (F2, R-02, R-10 y R-14…R-19), `docs/contrato-api.md` (tarjetas, pagos y cierre operativo) y `docs/contrato-simuladores.md` §§2–3.
- Pasajes del documento de concepto, C4 de contexto, contenedores y flujos F2, OpenAPI (beneficiario y pago) y plan de certificación (CP-SEG-05, CP-ISO-02 y OE4). Para el modelo de datos revisé `V4__pagos.sql` y los mapeos JDBC. El E-R de Lucid quedó fuera del alcance de esta verificación.
- `2026-11-26-s3-plan.md` (plan común, R6/R7), `2026-11-26-s3-seg-cierre.md` §10, `2026-11-26-s3-decisiones.md` U-27, U-28 y U-30, «Ronda 4 (final U-27)» de `2026-11-26-s3-seg-cambios.md`, evidencias de `2026-11-26-s3-evidencias/tls/ronda4/` y Ronda 3 de este informe. Conservé independencia del informe del Auditor-Claude.
- Snapshot `snap-seg-final-codex` sobre `6a2a7c9`. Revisé detector, barrido, adaptadores emisor y suiche, servicio de tarjetas, mapeo 502, validador, CORS, procesador, puertos, pagos, conciliar, persistencia y pruebas vecinas. Comparé 26 archivos por SHA-256 contra el árbol principal. Coincidieron 21. Difieren `DetectorPan.java`, `DetectorPanTest.java`, `SuicheHttp.java` y los dos contratos (§§ de liquidación). La ruta de beneficiario es igual en ambos. Para verificar esas diferencias compilé también los tres Java del árbol principal en memoria junto a las demás fuentes del snapshot.

### Evidencia ejecutada

| Comando o método | Resultado de Codex |
|---|---|
| Desde el snapshot, entrada estándar a `jshell '-J-Dfile.encoding=UTF-8' '-J--add-modules=java.sql' --no-startup --execution local --feedback silent`. Compilación en memoria con `JavaCompiler -proc:none --release 21`, recursos del snapshot y JAR de la caché Maven. | **161 fuentes compiladas** incluido el arnés. Pasaron **51 métodos** sin BD invocados por reflexión, 8 de `DetectorPanTest`, 9 de `TextoNoConfiableTest`, 9 de `CorsOrigenesTest`, 24 de `ConfiguracionSeguraTest` y 1 de `SuicheHttpBeneficiarioTest`. El primer arnés falló al importar una clase de paquete y se corrigió con reflexión. |
| Mismo JShell. Sondas independientes y ejecución directa del barrido de `SinPanIntegracionTest`. | **23 positivos y 12 negativos** por implementación. Incluí ventanas de cada largo 13–19, el contexto numérico de Ronda 3, vencimiento, prefijos numéricos, Amex 4-6-5, puntos, barras, letras pegadas y fronteras de identificadores exactos. Con semilla propia 271128, **1.290/2.000 (64,5 %)** `REF-` numéricas de 16 dígitos en guarda y barrido, **0/2.000 UUID** y **0/2.000 SHA-256** en ambos. |
| Mismo JShell. `ServicioTarjetas`, `ManejadorErrores` y `MockRestServiceServer`. | **13** beneficiarios inválidos → **502**, sin escritura de titular y con auditoría de motivo. **1** válido persistido y devuelto. **4** cuerpos HTTP 200 ilegibles o de tipo inadecuado → **502** por el mapeador real, sin cuerpo ni causa en el error. Dos tarjetas de prueba descartadas antes de guardar (PAN y referencia legítima marcada), una tarjeta de formato demo guardada. |
| Mismo JShell. `ProcesadorPago.procesar` con puertos en memoria y `Conciliador.conciliar` real. | **6/6 CAPTURADO** al cruzar tres referencias (PAN sintético, `REF-` legítima marcada y referencia corriente) con flujo directo y timeout. Verifiqué los dos ledgers por sus puertos, la referencia operativa íntegra, la misma clave para autorización, consulta y captura, los datos de los eventos y el emparejamiento únicamente por referencia de suiche. Para `S7B-20261127-` con secuencias 1–500, el detector del snapshot marcó **140/500**. |
| Mismo JShell. Segunda compilación en memoria con los tres Java divergentes del árbol principal. | **161 fuentes** y **52 métodos** (la prueba adicional arrojó **0/219.000** referencias de demo del suiche marcadas). Repetí los seis pagos. En una fábrica Spring en memoria, el validador detuvo **15/15** combinaciones de llave degenerada JWT y perfil antes de crear beans, sin valor ni causa. Con el adaptador real y una liquidación HTTP simulada de SHA-256 válido, UUID + referencia de demo se leyó correctamente. Una referencia opaca de 16 dígitos marcada dio **502** al colocarse en cada uno de los dos campos de referencia. |
| `node -e` con `new URL(s).origin` para IPv6 expandida, IPv4 hexadecimal, etiqueta final numérica e IPv6 mapeada. Contrasté con el bean real y `checkOrigin` de Spring. | Los cinco rechazos y cuatro orígenes válidos de §10.3 pasaron en `CorsOrigenesTest`. Los tres desajustes adicionales se detallan en H-05. |
| `mvnw.cmd -o -B test` con PostgreSQL, integración de persistencia y `python scripts/prueba_e2e.py`. | **NO EJECUTADO por Codex**. Ronda acotada a sondas sin BD y a la escritura de este informe. El PostgreSQL embebido falló en el intento aislado anterior con `could not create restricted token: error code 87`. En esta ronda no reintenté el arranque. Las sondas no abrieron sockets ni accedieron a `backend/data`. |
| Arranques reales de JAR, nuevos TLS/Compose/DAST, suite de simuladores y Flutter. | **NO EJECUTADO por Codex**. Quedaron fuera de la selección de sondas de esta ronda. |

**Contraste con la evidencia archivada de la mesa (§10.3).** (1) `seg-ronda4-backend-mvnw-test-suite-completa.log.txt:866` registra 251 casos, 0 fallos, 0 errores, 1 omitido (`EvaluacionLlmVivoTest`), Arquitectura 6/6, OE4 1/1 y SinPan 15/15. (2–3) La sonda archivada detecta los 27 positivos en ambos y la medición con semilla 20261127 registra 1.306/2.000 (65,30 %) para `REF-` de 16 dígitos y cero en la muestra de UUID y SHA-256. (4) Revisé los estímulos y aserciones de `SinPanIntegracionTest.java:422,465,532,560` y el log focalizado, 116 casos verdes. En esta auditoría externa la evidencia de filas y outbox procede de esa corrida. (5) El log del JAR documenta la detención con JWT en cero antes de Hikari y sin el valor. El E2E usó `local` y la suite `test`. La entrega declara **NO EJECUTADO** en esta ronda el arranque del JAR en `local,tls`, `docker` y `test`. Para las otras dos degeneradas, la evidencia de esta ronda es la validación de arranque en memoria. (6–7) CORS y beneficiario verificados arriba. (8) Los logs de mutantes M-C17a, M-C17b, M-C18, M-C16b, M-C19 y M-C20 registran 5, 2, 3, 1, 1 y 1 fallos de aserción, respectivamente. (9) El log E2E tiene 34 comprobaciones `[OK ]` y termina en `TODO OK`. La entrega declara las marcas de tiempo de `backend/data` intactas en esa corrida. Contrasté los prefijos SHA-256 de los logs con la entrega. Esa suite y ese E2E corresponden al paquete archivado. La comprobación del delta posterior fue sin BD.

### Hallazgos y estado

| ID | Estado final | Evidencia |
|---|---|---|
| H-01 / C-15 y C-18 | **Cerrado** para los casos exigidos de material efectivo y llaves degeneradas. | `ValidadorSecretos.java:108,147–162,198–238` y `ConfiguracionSeguraTest.java:437,500–544`. |
| H-02 / C-13 → C-17 | **Cerrado en el snapshot** para las regresiones de Ronda 3. Residual heurístico para R8. El detector del árbol principal restringe las ventanas que cruzan separadores. | `DetectorPan.java:28–48,69–79` (snapshot), `:59–75` (árbol principal), `SinPanIntegracionTest.java:61–169`. |
| H-03 / C-12 y C-19 | **Cerrado** en los recorridos verificados. | `ServicioTarjetas.java:88–122`, `SuicheHttp.java:36–51`, `ManejadorErrores.java:31–41`. |
| H-04 / C-14 | **Cerrado**. | `EmisorTarjetasHttp.java:31–38`, `ServicioTarjetas.java:70–72,129–130`, evidencia de Ronda 3 y código de este snapshot. |
| H-05 / C-16 | **MEDIO residual aceptado** por U-28. Se cumplen los casos pactados, con discrepancias en otras formas de host. | `SeguridadConfig.java:91–121,149–162`, `CorsOrigenesTest.java:110–134` y sonda de serialización. |
| C-20 / E-17 | **Cerrado** en los dos ledgers, para los formatos reconocidos. Residual operativo documentado por U-30. | `ProcesadorPago.java:171–202`, `TextoNoConfiable.java:39–46`, `SinPanIntegracionTest.java:560`. |
| H-06 / interacción con Conciliación E-15 | **ALTO, fuera del snapshot de Seguridad**. Un falso positivo inutiliza una liquidación legítima en el árbol principal. | `SuicheHttp.java:129–149,235–243`, `ServicioConciliacion.java:74–102`, `PagoTdc.java:30–42`, `SuicheService.java:181`. |

### Detalle de los residuales y del efecto sobre pagos

- **H-02 / C-17 (R-02, CP-SEG-05 y U-27).** En el snapshot, la guarda usa una expresión para segmentar, el barrido tokeniza carácter a carácter y calcula Luhn con su tabla. Lo confirmé por código y por sonda. Ambos conservan la excepción para formas exactas UUID y hex de 32/40/64 que contienen una letra hex, y excluyen el relleno de solo ceros. Las fronteras Unicode difieren. Con `É` pegada a un token exacto de 32 hex que contiene una secuencia Luhn sintética, la guarda devuelve falso y el barrido verdadero. En el árbol principal las ventanas que atraviesan separadores deben empezar en un grupo de cuatro. Se conservaron los casos pactados que probé y se omitió, por ejemplo, el mismo número de prueba en grupos 5-3-4-4 y con un dígito adicional pegado al primer grupo de cuatro. El barrido aún detecta ambos. El contrato de simuladores §2 sigue diciendo «cualquier ventana». Registrar en R8 la excepción, las fronteras y la diferencia entre versiones. Como regresión futura, fijar ambas agrupaciones y el control S7B en guarda y barrido, junto con una regla de formato explícita.
- **H-05 (R7/E-15).** El bean acepta `http://[0:0:0:0:0:0:0:1]:8070` y `http://0x7f000001:8070`. Node serializa esos orígenes como `http://[::1]:8070` y `http://127.0.0.1:8070`; Spring devuelve `null` al recibirlos con la configuración original. También rechaza el literal canónico `http://[::ffff:7f00:1]:8070`, que el navegador conserva. El efecto observado es indisponibilidad CORS para esas variantes. Conservar los orígenes del contrato en R8 y, si se revisa después, probar la serialización IPv4/IPv6 y su coincidencia con `checkOrigin`.
- **E-17 y 65,30 % (R-02 y R-14…R-19).** La tasa mide referencias aleatorias de 16 dígitos, que dan diez ventanas de 13–16 dígitos cada una. `BancoService.java:214` emite referencias de tarjeta con cuatro dígitos de banco y ocho hex como máximo, así que el caso de la demo queda fuera de esas ventanas. Un emisor que use `REF-` de 16 dígitos sí puede perder una tarjeta legítima antes de comenzar un pago. Lo comprobé en `ServicioTarjetas.java:55–66,134–136`. En la ruta del pago, en cambio, el snapshot puede enmascarar incluso referencias legítimas del suiche (`SuicheService.java:84–85`, 140/500 en la fecha probada). El impacto observado se limitó a la evidencia histórica y de auditoría. El marcador cabe en los 40 caracteres de `V4__pagos.sql:78`. El agregado que se actualiza, los identificadores enviados al suiche y la referencia que recibe el conciliador conservan sus valores. El historial de la API proyecta estado, fecha y actor, mientras la referencia de la respuesta proviene del pago (`ServicioPagos.java:157–163`). `pago_tdc.referencia_suiche` y esa respuesta son el residual operativo expreso de U-30.
- **H-06 (R-19, contrato de liquidación).** Este efecto pertenece a Conciliación E-15 del árbol principal. El adaptador rechaza el archivo entero con un 502 si marca un valor de `referencia` o `referenciaSuiche`, aun con hash correcto y un pago legítimo. Reproduje ambos 502 con HTTP simulado, conservando el mismo archivo de control válido con UUID y referencia S7B. La API de pago admite claves opacas no vacías de hasta 64 caracteres, y el simulador devuelve esa clave como `referencia` de liquidación. La app normal usa UUID (`intento_pago.dart:20`) y el detector más reciente dejó pasar las referencias S7B medidas. El problema se manifiesta con clientes o suiches que usan referencias opacas numéricas admitidas en el pago. La excepción ocurre antes de registrar el archivo o conciliar la fecha. El pago directo y su emparejamiento de dominio funcionaron en las sondas, pero la validación de entrada puede impedir que el emparejamiento llegue a ejecutarse. Informar el ALTO al Líder para el cierre de Conciliación. Prueba sugerida para una corrección futura: captura y archivo íntegro con una referencia válida aceptada por ambos contratos, aserciones sobre conciliación del día y preservación del control R-02. Alinear la gramática del identificador entre ambos flujos. La sonda evidenció un rechazo del archivo y no estableció que el cambio ordene un débito, abono o reverso incorrecto.

**Cierre.** La comprobación externa del snapshot confirma el descarte de los estímulos de Ronda 3, el rechazo de las llaves degeneradas y la proyección acotada de los dos ledgers. Registrar en R8 los residuales heurísticos y el MEDIO de CORS bajo U-27/U-28, más el residual operativo de U-30. El ALTO de Conciliación queda informado con su evidencia y con el alcance de la corrida. El veredicto de esta ronda se limita a Seguridad sobre el snapshot indicado.

## Adenda R4.8 · 2026-11-27

**Veredicto externo de la adenda** `APROBADO CON OBSERVACIONES`. El ajuste es aceptable bajo U-27 y U-28. Conserva los casos convencionales evaluados y evita el falso positivo sobre las referencias S7B del simulador. La guarda pierde cobertura en algunas agrupaciones que el barrido de prueba todavía reconoce. Ese riesgo heurístico queda aceptado para R8.

### Alcance y contexto leído

- `AGENTS.md`, `CLAUDE.md` §4.2 y §4.10, `README.md`, `PRODUCT.md`, `DESIGN.md`, `docs/arquitectura.md:108-114`, `docs/contrato-api.md:214-217` y `docs/contrato-simuladores.md:100-109`. Consulté el concepto de exclusión del PAN, el flujo C4 de pago, la especificación OpenAPI y CP-SEG-05 del plan de certificación.
- `2026-11-26-s3-plan.md` R6 a R8, decisiones U-27 y U-28 (`2026-11-26-s3-decisiones.md:95-100`), `2026-11-26-s3-seg-cambios.md:804-832`, `2026-11-26-s3-seg-cierre.md:575-595` y mis rondas 3 y 4.
- Diff acotado a `DetectorPan.java:53-95` y `DetectorPanTest.java:251-272`. Leí como controles vecinos el algoritmo independiente de `SinPanIntegracionTest.java:62-119` y el formato emitido en `SuicheService.java:84-85`. Los tres Java del núcleo son idénticos por SHA-256 en el árbol de trabajo y `snap-lote-codex`.

### Evidencia ejecutada

| Comando o control | Resultado |
|---|---|
| `mvnw.cmd -o -B test -Dtest=CalculadoraKpisTest,TextoBonoRachaTest,DetectorPanTest` en `snap-lote-codex/backend` | **9/9** de `DetectorPanTest`, 22/22 en total. La prueba de regresión registró **0/219 000** referencias S7B marcadas. La muestra de `REF-` con 16 dígitos dio **1 306/2 000** y las muestras de UUID y SHA-256, 0/2 000 cada una. `DetectorPanTest.java:217-272`. |
| `jshell --class-path "$cp" --feedback silent -` con el classpath de Surefire y el método puro del barrido | **23/23 positivos** tanto en guarda como en barrido. Incluí vencimiento `12/29`, el prefijo `TDC-0902-`, otros grupos numéricos separados, Amex 4-6-5 con contexto, puntos, barras y separadores mixtos, y PAN agrupado o contiguo pegado a letras. `DetectorPanTest.java:129-177`, `SinPanIntegracionTest.java:86-119`. |
| Mismo JShell, sonda S7B | Del 01-01-2025 al 31-12-2026, 300 secuencias por día. La guarda marcó **0/219 000** y el barrido de ventanas amplias marcó **61 329/219 000 (28,00 %)**. La cifra del barrido reproduce en esta muestra el comportamiento de selección de ventanas anterior para S7B. `SuicheService.java:84-85`, `DetectorPan.java:59-76`, `SinPanIntegracionTest.java:86-119`. |
| PostgreSQL, Docker, barrido sobre filas, integración de pago/conciliación, E2E, simuladores y Flutter | **NO EJECUTADO por Codex**. La revisión de esta adenda se acotó a pruebas y sondas en memoria en el snapshot. El resultado del barrido corresponde a invocar su predicado puro. |

### Hallazgos para R8

| Hallazgo | Severidad y disposición | Evidencia |
|---|---|---|
| H-07 · Pérdida de cobertura por el anclaje | **MEDIO, residual heurístico aceptado** (R-02, CP-SEG-05, U-27). | `DetectorPan.java:59-76,89-95`, `SinPanIntegracionTest.java:86-119` y sonda comparativa en memoria. |
| H-08 · Documentación subestima el residual | **BAJO**. Registrar bajo U-27/U-28. | `2026-11-26-s3-seg-cambios.md:828-832`, `docs/contrato-simuladores.md:101-108` y `DetectorPan.java:69-75`. |

**H-07.** La guarda evalúa cualquier ventana contenida en un grupo contiguo de al menos 13 dígitos. Para ventanas que cruzan separadores exige que el inicio coincida con el principio de un grupo de exactamente cuatro dígitos. El final puede caer dentro de otro grupo. Con números de prueba sintéticos, la guarda devolvió `false` y el barrido `true` en **8-8, 6-10, 5-5-6, 5-3-4-4 y Amex 5-5-5**, tanto aislados como junto a otros grupos de cifras. También ocurrió en un **4-4-4-4 cuyo primer bloque se fusionó con un dígito precedente**. Cuando el dígito se fusionó al final del control 4-4-4-4, ambos detectaron el PAN. El resultado depende de si queda alguna otra ventana autorizada que pase Luhn. El barrido conserva la cobertura de los positivos de la sonda en los mismos tramos y además señala estos negativos de la guarda.

**H-08.** La entrega restringe el residual a valores unidos a otro grupo numérico. La sonda aislada demuestra que esa condición sobra. El contrato del simulador todavía describe «cualquier ventana». Registrar en R8 el anclaje, los casos aislados y el alcance del barrido y sincronizar la descripción del contrato. Si se vuelve a revisar la heurística, fijar como regresión los casos de H-07 en ambos predicados y el control S7B.

### Invariante y cierre

La prueba de referencias restringe el costo operativo del detector sobre el formato real del simulador. El anclaje deja pasar los grupos S7B de 8 y 6 dígitos y conserva los formatos convencionales verificados, incluido PAN con vencimiento o cifras separadas. El barrido amplio sigue siendo una comprobación independiente de los límites de la guarda. El dictamen externo cubre el pendiente de `2026-11-26-s3-seg-cierre.md:587-595`. Queda registrar H-07 y H-08 en R8 bajo U-27. La confianza es alta para el método y las sondas en memoria y reducida para la integración con PostgreSQL.
