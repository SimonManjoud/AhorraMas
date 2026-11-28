# 2026-11-26-s3 · Esquema de protección de datos

| Campo | Valor |
|---|---|
| Proyecto | Ahorra+ · Impulsa Tech, C.A. |
| Rebanada | R8 · redacta el Carpintero-E (documentación, U-02) |
| Estado | `R8 FINAL (2026-11-27, con la Ola 3 local y H-17)`, lista para revisión del Líder y de los auditores. No se autoaprueba |
| Cubre (rúbrica S3, 1,5 pts) | TLS 1.2+, cifrado en reposo, tokenización del PAN, gestión y rotación de llaves |
| Decisiones aplicadas | U-12/U-18 (PII en claro: brecha declarada), U-14 (contenido externo no confiable), U-19 (cuarentena sin remediación), U-20 (credenciales fuera del perfil base), U-21 (montos estrictos), U-24 (reanudación parcial), U-27/U-28 (detector de PAN y residual aceptado), U-30 (E-17), U-31 (UUID canónico; doble auditoría), U-33 (demo reordenada) |

**Base de las referencias:** árbol de trabajo al 2026-11-27 (~13:40 −04), releído para esta versión. Las migraciones aplicadas
no cambian. Las convenciones de evidencia, las rutas abreviadas (`…/`, `test/`, `mig/`, `yml`, `ev/`), las marcas
`PENDIENTE (push)` (solo GitHub Actions, U-29), y los identificadores de riesgo (R-A…R-Z4) son los de
`2026-11-26-s3-stride-owasp.md`. *Verificado en código* = leído por mí; *verificado ejecutando* = comando real archivado por
quien lo ejecutó. Nada se marca como ejecutado si no lo fue.

**Estado de auditoría:** los controles de R6/R7, U-20, U-27 y U-30 (`-seg-`) y los de conciliación (`-concil-`) tienen doble
auditoría cerrada con **APROBADO CON OBSERVACIONES** (`-seg-cierre.md` §11.6; `-concil-cierre.md` §13.4). U-31 está
implementado con **doble auditoría** (Auditor-Claude y Codex, que cierra H-06; `-idem-cierre.md` §7). La verificación
integrada H-17 dio núcleo 270/0/0/1, simuladores 31, Flutter 67 y E2E 35/35 con V1…V12 (`2026-11-26-s3-h17-verificacion.md`);
Auditor-Claude la reprodujo con las mismas cifras (`2026-11-26-s3-h17-auditoria-claude.md`) y Codex la auditó
(`2026-11-26-s3-h17-auditoria-codex.md`). Este documento lo revisó el Líder (`2026-11-26-s3-revision-documentos.md`) y lo
auditó Auditor-Claude: APROBADO CON OBSERVACIONES (`2026-11-26-s3-documentos-auditoria-claude.md`); según el plan R8 no exige
la auditoría de Codex.

---

## 1 · Clasificación e inventario de datos

Clasificación del C4 "Contenedores" / "Flujos de datos": **RESTRINGIDO** (claves, tokens, biometría, KYC),
**CONFIDENCIAL** (saldos, pagos, PII), **SEUDONIMIZADO** (sin identificadores directos; lo único que ve el LLM).

| Dato | Clase | Dónde vive | Protección actual (evidencia) | Brecha |
|---|---|---|---|---|
| Clave bancaria del usuario | RESTRINGIDO | **Nunca entra a Ahorra+**: se escribe en la banca del banco (OAuth2) | Por diseño (`docs/contrato-simuladores.md:56-71`) | — |
| PAN / CVV / banda | RESTRINGIDO | **No existe en el sistema** | Por diseño + guardas de ingreso en **todo texto externo** (suiche, emisor, Open Banking y KYC) y en el texto libre del titular que el núcleo reenvía (`2026-11-27-r02-texto-externo`) + marcador en ledgers, outbox y casos + prueba ejecutable con barrido independiente (§4) | Residual heurístico aceptado (U-27, STRIDE R-L; C-12, C-13); llaves de protocolo conservadas en sus filas mutables (R-O ampliado, R02-03) |
| Token de consentimiento bancario | RESTRINGIDO | `boveda.secreto` (esquema aislado) | AES-256-GCM con llave de bóveda (`…/consolidacion/adaptador/salida/externos/BovedaSecretosLocal.java:29-48`); la BD del núcleo solo guarda la referencia (`mig/V3__consolidacion.sql:55`, `:59`); destrucción al revocar (`BovedaSecretosLocal.java:45-48`) | Bóveda simulada en la misma BD (producción: Vault + KMS) |
| Fotos KYC (cédula, selfie) | RESTRINGIDO | Disco (`ahorra.almacen-objetos.directorio`, `yml:66-67`) | Cifradas antes de escribir (`…/identidad/adaptador/salida/externos/AdaptadoresExternosIdentidad.java:90-99`); la BD guarda referencia + SHA-256 (`mig/V2__identidad.sql:72-73`) | Se cifran con la **llave de la bóveda** (`…/compartido/cifrado/ServicioCifrado.java:55-57`): misma llave para dos propósitos |
| PIN | RESTRINGIDO | `identidad.credencial.pin_hash` | BCrypt (`AdaptadoresExternosIdentidad.java:105`; `mig/V2__identidad.sql:32`) | **Bloqueo eludible, ALTO, declarado (U-18)**: STRIDE T-02 / R-A |
| OTP | RESTRINGIDO | `identidad.desafio_otp.codigo_hash` | SHA-256(`idDesafio:código`) (`…/identidad/aplicacion/ServicioAcceso.java:226-227`), un uso, 5 min, 3 intentos (`…/identidad/dominio/DesafioOtp.java:11-25`) | 6 dígitos: el hash solo no resiste fuerza bruta fuera de línea; lo acota la expiración |
| Correo, teléfono | CONFIDENCIAL | `identidad.usuario` | AES-256-GCM + índice ciego HMAC-SHA256 (`…/identidad/adaptador/salida/persistencia/PersistenciaIdentidadJdbc.java:47-48`; `V2__identidad.sql:17-21`). *Prueba:* `test/IdentidadYConsolidacionIntegracionTest.java:18` | — |
| **Cédula, nombres, apellidos, fecha de nacimiento** | CONFIDENCIAL | `identidad.usuario` | **En claro** (`V2__identidad.sql:11-16`; `PersistenciaIdentidadJdbc.java:39-46`), `UNIQUE` sobre la cédula en claro (`V2:25`) | **Brecha ALTO, declarada (U-12/U-18)**, contra `CLAUDE.md` §4.10 y CP-SEG-06. Plan en §7 |
| Titular de la TDC | CONFIDENCIAL | `pagos.tarjeta_credito.titular_confirmado` | En claro (`mig/V4__pagos.sql:25`). **S3 (C-12):** solo se guarda si el beneficiario del suiche pasa la validación (`…/pagos/aplicacion/ServicioTarjetas.java:88-122`: `ultimos4` de 4 dígitos que coincide, titular no vacío y sin forma de PAN) | Igual que la fila anterior (en claro) |
| Saldos, movimientos, pagos | CONFIDENCIAL | Esquemas `consolidacion`, `pagos` | Control de acceso por usuario; sin cifrado de columna ni de volumen | Cifrado de volumen/TDE en producción. `pago_tdc.referencia_suiche` conserva la referencia del suiche tal cual (STRIDE R-O, INFO) |
| Archivo de liquidación del suiche | CONFIDENCIAL | `pagos.archivo_liquidacion`, `registro_liquidacion` | **S3 (U-14, U-21, U-28):** SHA-256 verificado sin interpretar el contenido; si no coincide, solo se guarda la cabecera **sin forma de PAN** (`TextoNoConfiable.paraEvidencia`) con estatus `hash_invalido` y la fecha solicitada (`…/pagos/aplicacion/ServicioConciliacion.java:75-77`, `:189-220`; `mig/V12__liquidacion_cuarentena.sql:15`); con hash válido, validación estricta sin coerción (STRIDE T-08) | Sin firma: integridad sí, autenticidad no (R-E, MEDIO); fecha en cuarentena no re-conciliable (R-H, **U-19**); reanudación parcial (R-K, **U-24**) |
| Rasgos para la IA | SEUDONIMIZADO | Petición al LLM | `idSeudonimo` + rangos (`…/perfilia/adaptador/salida/externos/RedactorLlmHttp.java:36-48`; `V2__identidad.sql:22`); **4 320 / 4 320** payloads conformes a la lista blanca (`ev/ia/payload-llm.json`) | El seudónimo es estable por usuario (vinculable entre peticiones); la guardia PII del proveedor es débil (42,11 % de bloqueo, 23,33 % de falsos positivos; `ev/ia/guardia-pii.json`): la protección real es la minimización |
| Auditoría e historial de pagos | CONFIDENCIAL | `auditoria.evento`, `pagos.historial_estado_pago` | Append-only + cadena SHA-256 (`mig/V1__esquemas_y_auditoria.sql:46-68`). **S3:** ningún texto externo con forma de PAN llega a estos ledgers: referencia del suiche con marcador (`…/pagos/aplicacion/ProcesadorPago.java:188-191`, E-17), evidencia de conciliación por `paraEvidencia` (`…/pagos/dominio/TextoNoConfiable.java:30-37`), y los eventos de tarjetas descartadas y beneficiario inválido sin el valor (`ServicioTarjetas.java:60-62`, `:93-96`). **`2026-11-27-r02-texto-externo`:** también el motivo de revocación del consentimiento y el propósito del OTP (texto del titular que llega a `auditoria.evento`) y el nombre de la meta (llega a `puntos.transaccion_puntos.descripcion`, append-only) pasan por `paraEvidencia` antes de escribir | Mismo rol de BD con DDL (STRIDE T-07) |

## 2 · Cifrado en tránsito (TLS 1.2 o superior)

**Por defecto (demo):** el núcleo escucha **HTTP** en 8080 (`yml:41-42`); la app Android permite texto claro
(`mobile/ahorra_mas_app/android/app/src/main/AndroidManifest.xml:6`) y usa `http://10.0.2.2:8080` / `http://localhost:8080`
(`mobile/ahorra_mas_app/lib/core/config/app_config.dart:25`, `:27`); el núcleo llama a los simuladores por HTTP (`yml:70`).
Es una decisión de la demo (plan D-10): el emulador, la app, `prueba_e2e.py` y el tablero usan HTTP.

**Implementado en S3 (R6): perfil `tls` opt-in** (`--spring.profiles.active=local,tls`, `yml:150-178`):

| Aspecto | Configuración | Evidencia |
|---|---|---|
| Puerto y protocolo | HTTPS en 8443 con HTTP/2 (`yml:155-158`) | ALPN `h2` (`ev/tls/handshakes-openssl.txt`) |
| Versiones | Solo `TLSv1.3,TLSv1.2` (`yml:166`) | *Verificado ejecutando* con `openssl s_client`: TLS 1.3 y 1.2 aceptados; **TLS 1.1 y 1.0 rechazados** (alerta 70, *protocol version*) |
| Suites | TLS 1.3: AES-GCM y ChaCha20-Poly1305; TLS 1.2: solo ECDHE + AEAD (`yml:167-175`) | 1.3 negoció `TLS_AES_256_GCM_SHA384`; 1.2 `ECDHE-ECDSA-AES256-GCM-SHA384`; **1.2 con CBC rechazado** (alerta 40) |
| Certificado | Autofirmado de desarrollo, generado por `scripts/generar_certificado_dev.sh` en `backend/data/tls/` (ignorado por Git); keystore PKCS12 por variable (`yml:159-164`) | `ev/tls/generar-certificado.txt` |
| HSTS | Spring Security envía `Strict-Transport-Security: max-age=31536000 ; includeSubDomains` en HTTPS | `ev/tls/ronda2/arranque-local-tls.log.txt`. **Es evidencia de configuración, no de protección efectiva**: con un certificado autofirmado el navegador no confía y la app no hace pinning (C-07 de `-seg-`, STRIDE R-R) |
| Prueba de no regresión | El perfil `tls` solo habilita 1.2/1.3 con AEAD | `test/compartido/ConfiguracionSeguraTest.java:95`; arranque `local,tls` del JAR re-ejecutado por Auditor-Claude en la ronda final (`ev/tls/ronda4-auditor-claude/arranques-tls-docker.log.txt`) |

**Qué no hay (declarado):** TLS por defecto, *pinning* en la app, `usesCleartextTraffic="false"`, TLS hacia PostgreSQL y
hacia los simuladores, mTLS real (se simula con la cabecera `X-Client-Cert-Fingerprint`,
`…/compartido/integracion/HubIntegracionesConfig.java:19`, `:44`).

**Diseño de producción (no implementado):**

| Tramo | Diseño |
|---|---|
| App → borde | TLS 1.3 (1.2 con ECDHE+AEAD como mínimo) terminado en el API Gateway/WAF con certificado de CA pública; HSTS; *pinning* de la clave pública (SPKI) en la app con un pin de respaldo y rotación planificada; `usesCleartextTraffic="false"` y *network security config* |
| Borde → núcleo | TLS interno (malla o certificados internos) |
| Núcleo → PostgreSQL | `sslmode=verify-full` con CA interna |
| Núcleo → bancos / suiche | mTLS real con certificado de cliente guardado en la bóveda |
| Backoffice | VPN + SSO con MFA (C4), sobre TLS |

## 3 · Cifrado en reposo

| Mecanismo | Detalle verificado | Dónde |
|---|---|---|
| AES-256-GCM | IV aleatorio de 96 bits (`SecureRandom`) por mensaje, etiqueta de 128 bits, formato `Base64(IV ‖ cifrado+tag)` | `ServicioCifrado.java:24-25`, `:91-99`, `:104-113` |
| Derivación de la llave AES | SHA-256 del material Base64 configurado, para normalizar a 256 bits | `ServicioCifrado.java:34-35`, `:82-89` |
| Índice ciego | HMAC-SHA256 con llave propia sobre el valor normalizado con prefijo (`correo:` / `tel:`) | `ServicioCifrado.java:36`, `:60-68`; `PersistenciaIdentidadJdbc.java:47-48` |
| Hash de integridad | SHA-256 de objetos KYC y del arreglo `registros` del archivo de liquidación (con cuarentena si no coincide) | `ServicioCifrado.java:70-80`; `…/pagos/adaptador/salida/externos/SuicheHttp.java:130`, `:214-224` |
| Contraseñas | BCrypt (PIN y operadores del backoffice) | `AdaptadoresExternosIdentidad.java:105`; `…/backoffice/aplicacion/ServicioBackoffice.java:64` |

Observaciones:
- La derivación por SHA-256 no es un KDF con sal: es aceptable **solo** si el material de entrada ya es aleatorio de
  256 bits. **S3:** `ValidadorSecretos` exige al menos 32 bytes decodificados (`…/compartido/seguridad/ValidadorSecretos.java:65`, `:147`)
  **y material efectivo en todos los perfiles** (rechaza una llave con todos sus bytes iguales, con menos de 8 valores de byte
  distintos y, en los propósitos HMAC, con menos de 32 bytes tras quitar los ceros finales; `:189`, `:198-214`), así que
  32 bytes en cero ya no pasan (C-18). Fuera de desarrollo rechaza además las llaves publicadas (§5.1). En producción el material lo entrega el KMS.
- Las llaves de desarrollo son texto ASCII legible (p. ej. la de PII es `0123456789abcdef…`): solo sirven para la demo.
- No hay cifrado del volumen de PostgreSQL (`backend/data/pgdata` en el perfil local). Producción: cifrado de disco/TDE
  gestionado por el KMS.
- **Brecha principal, declarada (U-12/U-18):** cédula, nombres, apellidos, fecha de nacimiento y titular de la TDC no
  están cifrados (§1). `docs/arquitectura.md` (fila R-06) se corrige en R10 para no afirmar un cifrado que no existe.

## 4 · Tokenización del PAN = ausencia por diseño (R-02, reducción de alcance PCI)

Ahorra+ **no captura, no almacena y no transmite PAN** (documento de concepto §8, reducción de alcance PCI DSS 4.0).
El "token" es la referencia opaca que entrega el **banco emisor** (`refTarjeta`) más los últimos 4 dígitos.

| Capa | Control | Evidencia |
|---|---|---|
| Contrato | El emisor entrega alias, referencia opaca y últimos 4; el suiche recibe `refTarjeta`, nunca PAN; la regla del detector está descrita en el contrato de simuladores (§2) | `docs/contrato-simuladores.md:92-95`, `:122-124`; adaptador `…/pagos/adaptador/salida/externos/EmisorTarjetasHttp.java:30-41` |
| Esquema | Sin columna para PAN: `ref_tarjeta_emisor` y `ultimos_4 CHAR(4) CHECK (~ '^[0-9]{4}$')`; cuentas igual | `mig/V4__pagos.sql:18-32`; `mig/V3__consolidacion.sql:72` |
| **Detector (S3, U-27 + adenda R4.8)** | `DetectorPan`: exclusiones solo por forma exacta (UUID y hexadecimal de 32/40/64 con alguna letra a-f); tramos de grupos de dígitos unidos por 1–3 separadores (espacio, `.`, `_`, `,`, `-`, `/`), con las letras como frontera que no anula el tramo; ventanas de 13–19 dígitos que pasan Luhn y no son solo ceros: cualquiera dentro de un grupo contiguo ≥ 13, y las que cruzan separadores **solo si empiezan en un grupo de exactamente 4 dígitos** (así empieza toda agrupación impresa convencional: 4-4-4-4, 4-6-5, 4-6-4, 4-4-4-4-3). Función pura: no registra ni devuelve el valor | `…/pagos/dominio/DetectorPan.java:29-33`, `:40-51`, `:59-98`, `:101-116`; `test/pagos/dominio/DetectorPanTest.java:130`, `:149`, `:165`, `:181`, `:193`, `:257` |
| **Ingreso del emisor (S3)** | Una tarjeta con **referencia, titular, marca o `ultimos4`** con forma de PAN se **descarta** sin persistir ni registrar el valor, con WARN y auditoría `TARJETA_EMISOR_DESCARTADA`; el error HTTP del emisor se traduce sin su cuerpo (C-14) | `…/pagos/aplicacion/ServicioTarjetas.java:52-63`, `:134-136`; `EmisorTarjetasHttp.java:35-38` |
| **Ingreso del suiche (S3)** | Beneficiario validado antes de guardar, auditar o responder (`ultimos4` de 4 dígitos que coincide, titular sin forma de PAN; 502 genérico si no); referencia del suiche con forma de PAN ⇒ **marcador `[omitido: forma de PAN]`** en `historial_estado_pago` y `auditoria.evento` (E-17); archivo de liquidación con `referenciaSuiche` con forma de PAN ⇒ 502; nombre y hash declarados del archivo pasan por `paraEvidencia` antes de toda evidencia | `ServicioTarjetas.java:88-122`; `ProcesadorPago.java:188-191`; `TextoNoConfiable.java:23`, `:30-46`; `SuicheHttp.java:249-251`; `ServicioConciliacion.java:143-145`, `:161`, `:177-178`, `:192-193` |
| **Ingreso de Open Banking, KYC y del titular (`2026-11-27-r02-texto-externo`)** | Depuración en la entrada a la aplicación con el detector y el marcador del kernel (`compartido.dominio.DetectorPan`/`TextoNoConfiable`, movidos sin cambiar la heurística): descripción del movimiento bancario (fila, `MovimientoRegistrado`, notificación); motivo y referencia del KYC (fila, `KycResuelto`, notificación, alerta AML); motivo de rechazo del suiche (fila, `PagoEstadoCambiado`, notificación); referencia del suiche en `DiferenciaConciliacion` y en el caso de backoffice (el emparejamiento usa la cruda); modelo del dispositivo, nombre de la meta, alias, motivo de revocación y propósito del OTP. **Ronda 2 (Fase E):** los cuatro nombres del titular (`Usuario.nuevo`; van en claro a `identidad.usuario`, a `/me`, a la sesión y al proveedor KYC); el nombre de la meta también al hidratar (constructor de `MetaAhorro`) y la descripción de cada asiento de puntos en su fábrica (`TransaccionPuntos.transferencia`, cubre eventos en vuelo); `codigoAutorizacion` en las respuestas de `/pagos-tdc`; y los logs (adaptadores LLM, SMS y BCV sin el cuerpo remoto, estado desconocido del suiche depurado, `ManejadorErrores` sin el `Detail` de PostgreSQL). La alerta AML-04 decide con `KycResuelto.coincideListaSanciones` (campo aditivo). Con forma de PAN, el valor entero se reemplaza por el marcador; sin códigos de error nuevos | `ServicioSincronizacion.conDescripcionDepurada`, `ServicioKyc.java`, `ProcesadorPago.motivo`, `ServicioConciliacion.java`, `Dispositivo.modeloDepurado`, `MetaAhorro.crear`, `ServicioConsolidado.cambiarAlias`, `ServicioConsentimientos.revocar`, `ServicioAcceso.solicitarOtp`; `test/TextoExternoSinPanIntegracionTest.java` (T-01…T-08, oráculo por proyección de dígitos), `TextoExternoSinPanDominioTest`, `DetectorPanFachadaTest`, `TextoExternoFalsosPositivosTest` (0 falsos positivos en los formatos del simulador); mutantes en `2026-11-27-r02-texto-externo-evidencias/` |
| **Prueba ejecutable (S3)** | Ninguna columna puede guardar un PAN; `/tarjetas` nunca devuelve un número; un emisor falso con PAN no deja rastro; 10 tarjetas trampa y 13 respuestas de beneficiario inválidas; **barrido con implementación independiente** (sin regex, ventanas por posición final, Luhn propio, sin exclusiones por columna) de todas las columnas de texto y JSON del núcleo y de `event_publication`, con resultado cero y controles positivos revertidos (incluido texto mixto en el outbox) | `test/SinPanIntegracionTest.java:86`, `:209`, `:248`, `:262`, `:295`, `:326`, `:381`, `:398`, `:422`, `:522`, `:532`, `:560`; `EmisorTarjetasHttpSinPanTest`; `ConciliacionArchivoAjenoIntegracionTest.java:168`, `:195`; mutantes M-C17a/b, M-C20 (`ev/tls/ronda4/`) |
| **Verificación de los auditores** | Sonda independiente de Auditor-Claude: **27/27** positivos en la guarda y en el barrido; de punta a punta, **0** apariciones del PAN en `ref_tarjeta_emisor`, `titular_confirmado`, `mensaje_suiche`, `auditoria.evento`, `event_publication` y respuestas. Codex: **23/23** en la guarda y en el barrido. E2E de conciliación: 0 PAN en 162 columnas | `ev/tls/ronda4-auditor-claude/sonda-pan-auditor.adenda.log.txt`, `sonda-integracion-auditor.adenda.log.txt`; `-seg-cierre.md` §11.6; `-concil-auditoria-claude.md` (ronda 6) |
| DAST | ZAP 10062 (*PII Disclosure*) en FAIL; validado contra una API falsa con un PAN de prueba en `/tarjetas` | **Contra el núcleo real (Ola 3):** la sesión de demo de ZAP pidió `/tarjetas` y `/consolidado` con 200 y **10062 no se disparó**; 0 FAIL en total (`ev/devsecops/ola3/corrida-2/zap-api.json`) |

**Límites del detector (residual aceptado, U-27; STRIDE R-L y R-M):**
- La guarda **no** detecta agrupaciones cuyo primer grupo no tiene 4 dígitos unidas a otro grupo (8-8, 6-10, 5-5-6, Amex 5-5-5,
  3-4-4-5) ni un 4×4 pegado a dígitos previos; el barrido de la prueba sí. Ninguno de los dos detecta separadores fuera de los
  seis cubiertos (salto de línea, `:`, `;`, 4 o más caracteres) ni un PAN dentro de un token hexadecimal de forma exacta
  (`ev/tls/ronda4-auditor-claude/sonda-residual-auditor.adenda.log.txt`; `-seg-cambios.md` R4.6, R4.8).
- Falsos positivos del lado seguro con referencias numéricas largas: `REF-` + 16 dígitos 64,75–65,30 %, cuenta de 20 dígitos
  92,7 %, `TDC-banco-AAAAMMDD-NNNNNN` 47,75 %; 0/219 000 en las referencias del simulador y 0/2 000 en UUID y SHA-256 (cifras y
  fuentes en STRIDE R-M). Con emisores reales, la guarda descartaría muchas tarjetas: para S4, formatos de referencia por
  institución antes de la heurística.
- Tampoco detectan un PAN fundido en un hex de 32/40/64 o en un UUID con letras (C-12) y la guarda no ve un 4×4 cuyo primer
  grupo queda pegado a otros dígitos (`Ref 0094111 1111 1111 1111`, C-13: 20 000/20 000 en la medición de
  `TextoExternoFalsosPositivosTest`); residual fijado, sin cambiar la heurística (plan R-02, RK-1).
- **R-O ampliado (R02-03):** las llaves de protocolo con forma de PAN se conservan en sus filas mutables
  (`pago_tdc.referencia_suiche`, `pago_tdc.codigo_autorizacion`, `cuenta_vinculada.ref_cuenta_externa`,
  `movimiento.ref_movimiento_externo`), igual que las respuestas de `/pagos-tdc`, `/backoffice/pagos` y los KPIs; nunca llegan al
  outbox, a los ledgers ni a los casos (`TextoExternoSinPanIntegracionTest` T-08). INFO.
- Un UUID canónico **solo de dígitos** como `Idempotency-Key` puede esconder un PAN agrupado y llegaría a la auditoría
  `PAGO_PENDIENTE` (append-only); hace falta un cliente modificado con la sesión y el step-up del propio usuario (AC-05, BAJO,
  aceptado por U-31/U-28; STRIDE R-Z1). Plan S4: registrar la clave con `TextoNoConfiable.paraEvidencia`.

Si en una fase posterior Ahorra+ capturara datos de tarjeta, exigiría tokenización propia (bóveda de tokens o proveedor
certificado) y evaluación formal de alcance PCI DSS antes de habilitarlo (concepto §8).

## 5 · Gestión de llaves

### 5.1 Inventario

| Llave / credencial | Propósito | Algoritmo | Origen hoy (S3) | Origen en producción | Separación |
|---|---|---|---|---|---|
| `ahorra.cifrado.clave-pii` | PII en reposo | AES-256-GCM | Variable `AHORRA_CLAVE_PII`, **sin valor por defecto en el perfil base** (`yml:63`); valor de desarrollo solo en `local \| docker` (`yml:113`) | KMS/HSM (llave de datos envuelta) | Propia |
| `ahorra.cifrado.clave-indice` | Índice ciego | HMAC-SHA256 | `AHORRA_CLAVE_INDICE` (`yml:64`; desarrollo `:114`) | KMS | Propia |
| `ahorra.cifrado.clave-boveda` | Tokens bancarios **y** objetos KYC | AES-256-GCM | `AHORRA_CLAVE_BOVEDA` (`yml:65`; desarrollo `:115`) | Vault (transit) + KMS | **Compartida entre dos propósitos** (brecha menor: separar la llave KYC) |
| `ahorra.seguridad.jwt-secreto` | Firma de tokens | HMAC-SHA256 (HS256) | `AHORRA_JWT_SECRETO` (`yml:56`; desarrollo `:111`) | Keycloak con RS256 (par de llaves, `kid`, JWKS) | Propia |
| Huella mTLS | Identificar al cliente ante bancos/suiche | — (simulada) | **S3 (U-20):** `AHORRA_HUELLA_MTLS` **sin valor por defecto** en el perfil base (`yml:76`); valor de desarrollo solo en `local \| docker` (`yml:105`); huella propia de prueba en `application-test.yml` | Certificado X.509 de cliente en Vault | — |
| Contraseña de BD | Acceso a PostgreSQL | — | **S3 (U-20):** `AHORRA_DB_URL`, `AHORRA_DB_USER` y `AHORRA_DB_PASSWORD` **sin valor por defecto** en el perfil base (`yml:15-17`); el valor `ahorramas` solo existe en `local \| docker` (`yml:100-102`) y en `docker-compose.yml`. Con BD embebida no se usan | Vault (credenciales dinámicas) | — |
| Keystore TLS | TLS del núcleo (perfil `tls`) | Certificado autofirmado de desarrollo | Generado por script en `backend/data/tls/` (ignorado por Git); contraseña por variable (`yml:161-163`) | Certificado de CA en el gateway | — |

**Validador fail-fast (S3, R6 + U-20 + C-15 + C-18)** — `ValidadorSecretos`, registrado antes que cualquier otro bean
(`…/compartido/seguridad/SeguridadConfig.java:44-47`). Detiene el arranque (sin mostrar el valor) si:
- se combina un perfil de desarrollo con otro que no lo es (p. ej. `prod,docker`, `ValidadorSecretos.java:121-126`);
- falta una llave o credencial obligatoria (`:132-133`), tiene espacios o saltos de línea (`:136-137`), no es Base64 (`:144`) o
  mide menos de 32 bytes decodificados (`:147-148`);
- **en todos los perfiles**, no tiene material efectivo: todos sus bytes iguales, menos de 8 valores de byte distintos o, en
  `jwt-secreto` y `clave-indice`, menos de 32 bytes tras quitar los ceros finales (`:198-214`);
- repite la llave de otro propósito, comparando también la **llave HMAC efectiva** (`:154-158`, `:218-239`);
- **fuera de desarrollo**, es una de las **8 llaves publicadas** (4 de desarrollo y 4 de prueba), comparando la huella de los
  bytes decodificados **y** de la llave HMAC efectiva, de modo que no se elude quitando el relleno, con una variante no
  canónica, con ceros finales hasta 64 bytes ni con la reducción SHA-256 de una llave larga (`:80`, `:160-162`, `:218-239`);
- **fuera de desarrollo**, la contraseña de BD o la huella mTLS son las publicadas (`:93`, `:96`, `:166-183`).

*Verificado ejecutando:* 9 arranques reales del JAR de la ronda 2 terminan con **exit 1 antes de abrir la BD** y sin el valor en
el log (`ev/tls/ronda2/arranques-fallidos-resumen.txt`); en la ronda final, el JAR en `produccion` con la JWT de 32 bytes en
cero ⇒ exit 1, 0 líneas de Hikari, 0 apariciones del valor (`ev/tls/ronda4/seg-ronda4-arranque-prod-llave-cero.log.txt`) y
Auditor-Claude repitió los tres casos degenerados (`ev/tls/ronda4-auditor-claude/arranque-prod-jwt-*.resumen.log.txt`).
*Pruebas:* `test/compartido/ConfiguracionSeguraTest.java:191`, `:209`, `:259`, `:275`, `:298`, `:313`, `:331`, `:451`, `:471`,
`:500`, `:517`, `:532`, `:546`.

**Las llaves publicadas.** Las 4 de desarrollo y las 4 de prueba están en el historial de Git: se declaran
**comprometidas por definición**. Gitleaks (R5) solo las exceptúa por **ruta y valor** (`.gitleaks.toml`): fuera de su
archivo se reportan. Esa excepción evita bloquear esos archivos, **no las declara seguras**; su rechazo fuera de
desarrollo es el validador de arriba. **Residual (STRIDE R-Q):** los perfiles `docker` (demo con compose, `yml:98`) y `test`
(dentro del JAR) aceptan las llaves publicadas por diseño; una llave HMAC aleatoria de exactamente 32 bytes que termine en
`0x00` (1/256) se rechaza (se recomienda generar 48 bytes).

### 5.2 Rotación (diseño; el MVP **no** la implementa)

Hoy el texto cifrado no lleva identificador de versión de llave (`ServicioCifrado.java:98`: solo `IV ‖ cifrado`), así
que rotar exigiría re-cifrar todo de una vez. Procedimiento propuesto para la Sesión 4:

1. **Formato versionado:** `v<n>:` + Base64(IV ‖ cifrado+tag); un **anillo de llaves** `{versión → llave}`; se cifra
   siempre con la vigente y se descifra con la versión indicada.
2. **Re-cifrado perezoso:** al leer un registro con versión vieja se re-cifra con la vigente; un job recorre el resto;
   la llave vieja se retira cuando el conteo de registros con su versión llega a 0 (auditado).
3. **Índice ciego:** rotar la llave HMAC invalida los índices ⇒ doble índice temporal (viejo + nuevo), recalcular y
   luego retirar el viejo.
4. **JWT:** `kid` en la cabecera, dos llaves aceptadas durante una ventana ≥ vida máxima del token (hoy 30 días para
   saldo rápido, `yml:61`; 8 h para operador).
5. **Periodicidad propuesta:** llaves de datos anual o ante cambio de personal clave; JWT trimestral; certificados
   según su vencimiento; **inmediata ante compromiso**.
6. **Compromiso:** revocar la llave en el KMS, rotar, re-cifrar, invalidar sesiones (cambio de llave JWT), registrar el
   incidente (CP-ISO-09) y notificar según la normativa aplicable.

## 6 · Integridad de los datos operativos (S3)

| Tema | Estado | Evidencia |
|---|---|---|
| Archivo del suiche alterado | Cuarentena sin efectos (U-14): ni resultados, ni transiciones, ni reversos; caso + auditoría; la fecha declarada no evita la alerta | STRIDE T-08; `test/ConciliacionHashInvalidoIntegracionTest.java:73`, `:178`, `:210`, `:248`, `:275` |
| Archivo íntegro pero malformado, de otra fecha o distinto del ya recibido | `502 SERVICIO_EXTERNO` sin persistir (arreglo ausente, enteros no exactos, cabecera incoherente, fecha no `yyyy-MM-dd`, nombre inválido, `referenciaSuiche` con forma de PAN); fecha ajena y hash distinto con auditoría | STRIDE T-08 y S3-06; `test/pagos/adaptador/salida/externos/SuicheHttpLiquidacionTest.java:193-435`; `test/ConciliacionArchivoAjenoIntegracionTest.java` |
| Montos fraccionarios o desbordados con hash válido | **Corregido (U-21):** se rechazan, no se truncan | `SuicheHttp.java:236-268`; STRIDE R-G (cerrado) |
| `referencia` del archivo (= `Idempotency-Key`) | **U-31:** se valida como UUID canónico, sin heurística de PAN; una `referencia` fuera de contrato da 502 al día completo (AC-07, INFO) | `SuicheHttp.java:241-246`; `…/pagos/dominio/ClaveIdempotencia.java:24`; STRIDE R-N, R-Z2 |
| Fecha en cuarentena | **No se re-concilia** en el MVP; **ninguna remediación manual en BD está autorizada en S3** | **U-19 aceptado**; plan de doble control (dos operadores distintos) en STRIDE R-H |
| Reanudación parcial y pago `CON_DIFERENCIA` sin reverso (L-3) | Puede quedar en 409 / sin retomar; sin doble efecto de dinero | **U-24 aceptado**; STRIDE R-K |
| Contenido ilegible del suiche | 502 sin caso ni auditoría | BAJO, STRIDE R-F |
| Reloj del simulador frente al reloj demo | Un pago hecho después de "Avanzar 1 día" se reversa en la conciliación (`falta_suiche`); H-17: orden viejo 0 conciliados · 2 diferencias, orden nuevo 3 conciliados · 0 diferencias | INFO, **U-33** (demo reordenada), STRIDE R-Z4; `ev/h17/h17-e2e-orden-u33.log.txt`, `h17-e2e-contraste-orden-viejo.log.txt` |
| Puntos acreditados | El multiplicador trunca en lugar de redondear HALF_UP; lo acreditado no se corrige sin asiento de reverso. El texto del bono ya es entero y es-VE (U-26b), pero las filas anteriores conservan `x1.25` (ledger inmutable) y la app muestra los dos formatos | BAJO, **U-23** (STRIDE R-J); P-01 (STRIDE R-V) |
| **Incidente del 2026-11-27 10:46 (entorno de desarrollo)** | Una prueba de arranque mutada (mutante "DEFECTO") abrió y migró la BD local de la demo (`backend/data/pgdata`, V10 → V12). Inspección de una copia: **ningún evento reprocesado**, sin escrituras de auditoría ni de negocio; único efecto, V11/V12, que el código nuevo exige igual. **No hay datos reales.** Contención: las pruebas de arranque real usan BD temporal en `target/`, puerto aleatorio y worker apagado; las rondas siguientes registraron `backend/data/pgdata` sin cambios antes y después | `2026-11-26-s3-contexto-mesa.md` §8; `2026-11-26-s3-seg-cambios.md` R2.7; `ev/tls/ronda2/backend-data-pgdata-mtime-antes-despues-mutante-aislado.txt`; `ev/tls/ronda4-auditor-claude/backend-data-pgdata-antes-despues.log.txt`. Lección: ningún control de prueba puede abrir datos persistentes del entorno de demo |

## 7 · Brechas declaradas y plan para la Sesión 4

| Brecha | Severidad | Decisión | Plan |
|---|---|---|---|
| Cédula, nombres, apellidos, fecha de nacimiento y titular en claro (R-B) | **ALTO** | U-12/U-18: documentar, sin código | Migración nueva: cédula → índice ciego HMAC (login y unicidad) + AES-GCM; el resto → AES-GCM; re-cifrado en lote; prueba que barre `identidad.usuario` y `pagos.tarjeta_credito` buscando PII legible; dejar de registrar el mensaje del motor en `ManejadorErrores.java:68` |
| Llave compartida bóveda/KYC | BAJO | Documentado | Llave propia para objetos KYC |
| Sin rotación ni versión de llave | MEDIO | Documentado | §5.2 |
| TLS solo opt-in, sin pinning, texto claro en Android | ALTO fuera de desarrollo | Documentado (decisión de demo, plan D-10) | §2, diseño de producción |
| Hash de liquidación sin firma; nombre de cabecera no protegido (R-E) | MEDIO | U-13 | Firma o MAC del archivo completo, cabecera incluida |
| Fecha en cuarentena sin remediación (R-H) | MEDIO | **U-19 aceptado** | Doble control |
| Reanudación parcial y L-3 (R-K) | MEDIO | **U-24 aceptado** | Resultados idempotentes con `ON CONFLICT` + worker que retome los `CON_DIFERENCIA` |
| Residual heurístico del detector de PAN (R-L) | BAJO | **U-27 aceptado** | Formatos de referencia por institución antes de la heurística |
| Falsos positivos del detector con emisores reales (R-M) | INFO en el MVP; disponibilidad en producción | **U-27 aceptado** | Ídem; medir con datos reales |
| Llaves de protocolo con forma de PAN en filas mutables y respuestas (R-O ampliado: referencia del suiche, código de autorización, `ref_cuenta_externa`, `ref_movimiento_externo`; desde la ronda 2 de R-02 el código de autorización sale depurado en `/pagos-tdc`) | INFO | **R02-03: aceptado por el usuario** (`2026-11-27-r02-texto-externo-decisiones.md`) | Formato por institución al recibir cada llave y tokenización de la que no cumpla |
| Cuentas de 20 dígitos en una descripción o un alias reemplazadas por el marcador (R-M: 95,67 % contigua, 68,22 % con guiones, 95,60 % en alias) | INFO (cosmético; el movimiento se registra) | **PENDIENTE DE USUARIO** (`2026-11-27-r02-texto-externo-cierre.md` §3.6) | Enmascarar solo el tramo (el detector devolvería posiciones) |
| Filas mutables previas al despliegue sin sanear (alias, modelo, descripción, motivo KYC, nombres, nombre de la meta) y trazas de excepciones inesperadas en el log (X-08) | INFO | Pendiente de aceptación escrita (`2026-11-27-r02-texto-externo-cierre.md` §5) | Saneo revisado (Flyway Java) y máscara de PAN en el *layout* del log |
| `Idempotency-Key` sin forma fija (R-N) | Cerrado | **U-31: corregido** | Doble auditoría (`-idem-cierre.md` §7) |
| UUID solo de dígitos que esconde un PAN (R-Z1, AC-05) | BAJO | **U-31 + U-28: aceptado** | Registrar la clave con `paraEvidencia` en la auditoría |
| Imágenes de contenedor con 151 MEDIUM y 12 LOW del SO base, 0 HIGH/CRITICAL (R-X4) | MEDIUM/LOW de Trivy | U-28 | Imagen base mínima o *distroless* |
| Perfiles `docker`/`test` aceptan llaves publicadas (R-Q) | INFO | Documentado | `test` como desarrollo solo con `application-test.yml` en el classpath |

## 8 · Resumen para la rúbrica

| Requisito | Estado | Evidencia |
|---|---|---|
| TLS 1.2 o superior | **Implementado como perfil opt-in** (1.2/1.3, solo AEAD; 1.0, 1.1 y CBC rechazados, verificado con openssl); la demo por defecto sigue en HTTP; producción en gateway | §2 |
| Cifrado en reposo | Implementado para correo, teléfono, tokens bancarios y KYC; **brecha ALTO declarada** para cédula, nombres, apellidos, fecha de nacimiento y titular | §1, §3, §7 |
| Tokenización del PAN | Ausencia por diseño + referencia opaca del emisor + **detector por ventanas ancladas, guardas en todo texto externo, marcador en ledgers y prueba ejecutable con barrido independiente**, con doble auditoría (S3); residual heurístico aceptado y declarado | §4 |
| Gestión de llaves | Inventario, origen por entorno, perfil base sin secretos y **validador fail-fast con material efectivo y huella HMAC efectiva, verificado con arranques reales**; separación por propósito parcial; **rotación diseñada, no implementada** | §5 |

## 9 · Pendiente para cerrar este documento

- Hecho en esta versión: DAST contra el núcleo (10062 no se disparó), `docker compose up` del perfil `docker` (C-10; `ev/devsecops/ola3/corrida-2/compose-up.log.txt`) y H-17.
- Hecho: revisión del Líder y auditoría de Auditor-Claude (`2026-11-26-s3-documentos-auditoria-claude.md`).
