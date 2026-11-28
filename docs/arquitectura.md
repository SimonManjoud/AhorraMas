# Ahorra+ · Arquitectura del MVP

Este documento explica cómo el código implementa la arquitectura obligatoria del proyecto
(**monolito modular + hexagonal + Clean Architecture + DDD ligero**), cómo se corresponde con los
modelos C4 y con el modelo entidad-relación de Lucid, y dónde se garantiza cada regla de negocio.

---

## 1. Del C4 al código

| Contenedor C4 (nivel 2) | Implementación en el MVP | Dónde |
|---|---|---|
| App móvil Ahorra+ (Flutter) | App Flutter, Material 3, Riverpod + go_router | `mobile/ahorra_mas_app` |
| API Gateway (TLS, JWT, rate limit, Idempotency-Key) | Cadena de seguridad transversal: validación JWT, alcances por endpoint, `Idempotency-Key` (UUID canónico) obligatoria en pagos, perfil `tls` opt-in (TLS 1.2/1.3 AEAD en el propio núcleo). **Sin rate limiting**: no hay gateway en el MVP | `compartido/seguridad`, `pagos/adaptador/entrada/web` |
| Servicio de Identidad (Keycloak OIDC) | Módulo **M1 identidad**: PIN con BCrypt, dispositivos, OTP, step-up, tokens de vida corta (HS256). En producción se reemplaza por Keycloak (RS256) sin tocar los demás módulos | `identidad/` |
| Núcleo Ahorra+ (monolito modular) | Spring Boot 4.1 · Java 21 (CLAUDE.md exige Java; el C4 decía Kotlin) | `backend/` |
| Servicio de perfil de riesgo (IA, Python) | Módulo **M4 perfilia**: el clasificador es un servicio de dominio detrás de un puerto; el contenedor Python puede sustituirlo como adaptador | `perfilia/` |
| Hub de integraciones (ACL, timeouts, mTLS) | Adaptadores de salida HTTP de cada módulo + `HubIntegracionesConfig` (timeouts, huella de certificado cliente que simula mTLS) | `*/adaptador/salida/externos`, `compartido/integracion` |
| Worker de procesos (cola en PostgreSQL / outbox) | Adaptadores de entrada `programador` (`@Scheduled`) + **registro de publicaciones de eventos de Spring Modulith en PostgreSQL** (outbox: los eventos se guardan en la misma transacción y se reintentan) | `*/adaptador/entrada/programador`, tabla `event_publication` |
| Base de datos transaccional (PostgreSQL) | Un **esquema por módulo**: `identidad`, `consolidacion`, `pagos`, `perfilia`, `cofre`, `puntos`, `backoffice`, `notificaciones` | `backend/src/main/resources/db/migration` |
| Ledger de puntos (append-only) | Esquema `puntos` con triggers que impiden UPDATE/DELETE y trigger diferido de partida doble | `V7__puntos.sql` |
| Registro de auditoría (WORM) | `auditoria.evento` append-only con **cadena de hashes SHA-256** (cada evento sella al anterior) verificable desde el backoffice | `V1__…sql`, `compartido/auditoria` |
| Bóveda de secretos (Vault + KMS) | Esquema `boveda` aislado, contenido cifrado AES-256-GCM con llave propia; la BD del núcleo guarda solo la referencia | `consolidacion/adaptador/salida/externos/BovedaSecretosLocal` |
| Documentos KYC (objetos cifrados) | Almacén de objetos en disco cifrado; la BD guarda referencia + SHA-256 | `identidad/adaptador/salida/externos` |
| Backoffice web (React SPA) | SPA estática mínima (HTML + JS) servida por el núcleo en `/backoffice/` | `backend/src/main/resources/static/backoffice` |
| Sistemas externos (bancos, suiche, BCV, cripto, KYC, LLM, notificaciones) | **Simuladores en carpeta aparte** | `mocks/simuladores` |

## 2. Monolito modular

Cada paquete de primer nivel es un módulo de negocio (los módulos M1–M7 del E-R). **Spring Modulith**
verifica en cada build (`ArquitecturaTest`) que:

* un módulo solo usa de otro su paquete `api` (`@NamedInterface`), nunca sus clases internas;
* no hay dependencias cíclicas entre módulos.

```mermaid
graph LR
  identidad[M1 identidad]
  consolidacion[M2 consolidacion] --> identidad
  cofre[M5 cofre] --> consolidacion & identidad
  pagos[M3 pagos] --> consolidacion & identidad
  perfilia[M4 perfilia] --> cofre & consolidacion & identidad
  puntos[M6 puntos] -. eventos .-> cofre & pagos & identidad
  backoffice[M7 backoffice] --> pagos & identidad & consolidacion
  notificaciones -. eventos .-> identidad & consolidacion & cofre & pagos & puntos
  demo --> cofre & pagos
```

`compartido` es el *kernel compartido* (módulo abierto): dinero/tasa, reloj, errores, auditoría,
cifrado, seguridad, integración y el detector de PAN con el texto no confiable (R-02, `compartido.dominio`). La documentación generada de módulos (PlantUML + canvases) queda en
`backend/target/spring-modulith-docs` al correr las pruebas.

### Comunicación entre módulos

* **Consultas síncronas** por interfaces del paquete `api` (p. ej. `TasasApi`, `CuentasApi`, `UsuariosApi`, `CofreApi`, `PagosApi`).
* **Eventos de dominio** persistidos (outbox) y consumidos con `@ApplicationModuleListener` (asíncronos, transaccionales, reintentables):

| Evento | Publica | Consumen |
|---|---|---|
| `UsuarioRegistrado` | identidad | puntos (abre cuenta y nivel Base) |
| `KycResuelto`, `DispositivoRegistrado/Revocado`, `OtpEnviado` | identidad | notificaciones, backoffice (alerta AML por listas). Motivo del KYC, modelo del dispositivo y propósito del OTP sin forma de PAN (R-02). `KycResuelto` lleva además `Boolean coincideListaSanciones` (campo aditivo al final, 2026-11-27-r02 ronda 2): es la fuente de `AML-04-LISTAS`; `true` y `false` deciden siempre (ronda 3, M-03: un `false` con un motivo que menciona sanciones no crea alerta; un `true` la crea también con el KYC aprobado) y solo un evento en vuelo sin el campo (`null`) vuelve al texto del motivo |
| `MovimientoRegistrado` | consolidacion | **cofre (reglas de ahorro automático)**, notificaciones. Descripción sin forma de PAN |
| `ConsentimientoActivado/Revocado` | consolidacion | notificaciones. Motivo de revocación sin forma de PAN |
| `AporteRegistrado`, `MetaCumplida` | cofre | puntos, notificaciones. Nombre de la meta sin forma de PAN (llega al ledger de puntos) |
| `SelloRoto`, `ColchonUsado`, `RachaCerrada` | cofre | notificaciones. `SelloRoto` lleva el nombre de la meta sin forma de PAN |
| `PagoSolicitado` | pagos | backoffice (monitoreo AML) |
| `PagoEstadoCambiado` | pagos | notificaciones. Motivo de rechazo sin forma de PAN |
| `PagoCapturado` | pagos | puntos (pago puntual, financiado por el banco aliado) |
| `DiferenciaConciliacion` | pagos | backoffice (abre caso). Referencia del suiche sin forma de PAN (el emparejamiento usa la cruda) |
| `ArchivoLiquidacionRechazado` | pagos | backoffice (abre caso de prioridad alta por archivo de liquidación en cuarentena; nombre del archivo sin forma de PAN) |
| `PuntosAcreditados`, `NivelAlcanzado` | puntos | notificaciones |

## 3. Hexagonal dentro de cada módulo

```
<modulo>/
├── api/                      ← puerto público para otros módulos (interfaces + eventos)
├── dominio/                  ← modelo puro: agregados, objetos valor, servicios de dominio (sin Spring)
├── aplicacion/
│   ├── puerto/entrada/       ← casos de uso (interfaces)
│   ├── puerto/salida/        ← repositorios y sistemas externos (interfaces)
│   └── Servicio*.java        ← implementación de los casos de uso (transacciones, orquestación)
└── adaptador/
    ├── entrada/web|eventos|programador   ← REST, oyentes de eventos, worker
    └── salida/persistencia|externos      ← JDBC (PostgreSQL), HTTP (simuladores), bóveda, almacén
```

Reglas verificadas con **ArchUnit** en `ArquitecturaTest`:

1. `dominio` no depende de Spring, Jakarta, JDBC, Jackson, `aplicacion`, `adaptador` ni infraestructura.
2. `aplicacion` no depende de `adaptador`.
3. Los adaptadores de entrada no usan los de salida.
4. **R-01**: ningún campo del dominio es `double`/`float`.

La prueba de que los puertos funcionan: las pruebas de integración sustituyen todos los adaptadores
HTTP por dobles en proceso (`SistemasExternosFalsos`) sin cambiar una línea del núcleo.

**Decisión — JDBC explícito (`JdbcClient`) en vez de JPA**: el modelo de dominio son *records*
inmutables, los ledgers son append-only y las consultas usan bloqueos (`FOR UPDATE`, *advisory
locks*), `ON CONFLICT` e índices parciales. SQL explícito hace visibles esas garantías.

### Migraciones (Flyway, solo se agregan; nunca se editan las aplicadas)

| Versión | Contenido |
|---|---|
| V1 | Esquemas por módulo y auditoría con cadena de hashes |
| V2 | Identidad (usuario, credencial, dispositivos, OTP, KYC) |
| V3 | Consolidación (instituciones, alianzas, consentimientos, cuentas, saldos, movimientos, tasas, inflación) y bóveda (`boveda.secreto`) |
| V4 | Pagos (tarjetas, pago, historial, mensajes al suiche, liquidación, conciliación) |
| V5 | Perfil e IA (versión del modelo, instrumentos, evaluaciones, recomendaciones, distribución) |
| V6 | Cofre Protector (metas, reglas, cuota diaria, aportes, racha, sello, reporte mensual) |
| V7 | Puntos (niveles, cuentas, ledger con partida doble, recompensas, canjes) |
| V8 | Backoffice y notificaciones |
| V9 | Datos semilla |
| V10 | Marca de la tarjeta de crédito (`visa` / `mastercard`) |
| **V11** | Versión honesta del modelo de IA (`reglas-1.2 / sim-llm-1.0`; U-01) |
| **V12** | Estatus `hash_invalido` del archivo de liquidación (cuarentena; U-14) |

## 4. Dinero y tasa BCV

* Montos **siempre** en céntimos `long`/`BIGINT` con moneda explícita (R-01). La app tampoco usa flotantes.
* Tasa BCV como `valorBsX10000` fechada (R-07); conversión con aritmética entera (`BigInteger`) y
  redondeo **HALF_UP** al céntimo (`TasaBcv`).
* Porcentajes en puntos básicos (10 000 = 100 %), multiplicadores ×100.

## 5. Reglas de integridad del E-R (R-01 … R-23)

| Regla | Dónde se garantiza |
|---|---|
| R-01 montos enteros | Tipos `BIGINT` + dominio (`TasaBcv`, `Montos`) + ArchUnit |
| R-02 sin claves ni PAN | No existen columnas para ello; token en `boveda.secreto` cifrado; tarjeta = alias + últimos 4 (`CHECK ~ '^[0-9]{4}$'`). Todo texto externo se trata como no confiable con el detector y el marcador del kernel (`compartido.dominio.DetectorPan` y `TextoNoConfiable`; `pagos.dominio` conserva fachadas que delegan). El núcleo **descarta** una tarjeta del emisor cuya referencia, titular, marca o últimos 4 tenga forma de PAN; **rechaza** el beneficiario del suiche que no cumple (últimos 4 que coinciden, titular sin forma de PAN) y el archivo de liquidación con una `referenciaSuiche` con forma de PAN (R-19); y **depura en la entrada a la aplicación** el texto libre que llega a tablas, al outbox, a ledgers o a casos (`paraEvidencia`/`sinPan`: acota, quita los caracteres de control y, si hay forma de PAN, reemplaza el valor **entero** por `[omitido: forma de PAN]`): la referencia del suiche hacia el historial, la auditoría, `DiferenciaConciliacion` y el caso de backoffice; el motivo de rechazo del suiche; la descripción del movimiento bancario; el motivo y la referencia del KYC; y el texto del titular que el núcleo reenvía (modelo del dispositivo, nombre de la meta, alias de la cuenta, motivo de revocación, propósito del OTP y los cuatro nombres del titular (solo `primerNombre` y `primerApellido` van además al proveedor KYC, en mayúsculas)). El nombre de la meta se depura también **al hidratar** (constructor de `MetaAhorro`: una fila guardada antes del cambio no llega cruda a eventos ni vistas), y el ledger de puntos tiene su propia guarda en la única fábrica del asiento (`TransaccionPuntos.transferencia`: cubre los eventos en vuelo del outbox). **Logs:** el texto de terceros no llega crudo (patrón C-14): los adaptadores HTTP registran el código HTTP o la clase del fallo, nunca `getMessage()` de un `RestClientException` (que trae el cuerpo remoto); el BCV traduce sus errores a `SERVICIO_EXTERNO` con texto propio; el estado desconocido del suiche va depurado; una violación de integridad que llega a la API registra solo el SQLState y la primera línea del mensaje de PostgreSQL (sin el `Detail` con los valores); el verificador de pagos (`ServicioConciliacion.resolverEnVerificacion`, lo que corre el worker) registra el id del pago y solo la clase del error (o el código y el texto propio, depurado, de un `ErrorNegocio`), nunca `getMessage()` de una excepción de la BD; y el **servidor** PostgreSQL corre con `log_error_verbosity=terse` (embebido en `BaseDatosEmbebidaConfig` y en `docker-compose.yml`), así que su propio log omite el `DETAIL` (en Windows el binario embebido lo reenvía al de la aplicación; en Linux, como en CI, no llega a la salida y T-11 fija el ajuste con `SHOW`: RK-R3-5) (`Key (col)=(valor)`). El código o estado del suiche que se guarda en `mensaje_suiche.codigo_respuesta` (append-only) pasa por `paraEvidencia` (ronda 3: nunca los 10 primeros dígitos de un PAN). **Única excepción:** las llaves de protocolo en filas mutables (`ref_cuenta_externa`, `ref_movimiento_externo`, `codigo_autorizacion` y `pago_tdc.referencia_suiche`) se conservan tal cual, porque reemplazarlas rompería la idempotencia y las llamadas al banco y al suiche; nunca llegan al outbox, a los ledgers ni a los casos, y `codigoAutorizacion` sale depurado en las respuestas HTTP (residual R-O ampliado, §8). La heurística tiene residuales aceptados (U-27: R-L, R-M y los insumos C-12/C-13 de `2026-11-27-ci`), declarados en `docs/auditorías/2026-11-26-s3-stride-owasp.md` |
| R-03 un consentimiento activo; débito solo bancos | Índice único parcial `consentimiento_activo_uk`; `Consentimiento.solicitar` |
| R-04 alianza/tarjeta solo BANCO; cripto solo lectura | FK compuesta `(id_institucion, tipo='banco')`; `CuentaConSaldo.soloLecturaPara` |
| R-05 históricos con un vigente | `CHECK fecha_fin > fecha_inicio` + índices únicos parciales `WHERE fecha_fin IS NULL` |
| R-06 mayor de edad, únicos, PII | `CHECK` de edad; **correo y teléfono** cifrados con AES-256-GCM en el adaptador y únicos por índice ciego HMAC. **Cédula, nombres, apellidos y fecha de nacimiento se guardan en claro** (`V2__identidad.sql`; `UNIQUE` sobre la cédula en claro), igual que el titular de la TDC: es una **brecha declarada** (U-12/U-18), con plan de cifrado para la Sesión 4 en `docs/auditorías/2026-11-26-s3-proteccion-datos.md` |
| R-07 tasa única por moneda/fecha | `UNIQUE (id_moneda, fecha_vigencia)`; cada aporte guarda la tasa usada |
| R-08 meta en USD, acumulado calculado | `CHECK fecha_objetivo > fecha_creacion`; acumulado = Σ ledger (`Aporte.acumulado`) |
| R-09 cuota del día | `RutaDelDia` (dominio) + `UNIQUE (id_meta, fecha)` |
| R-10 ledgers append-only | Triggers `impedir_modificacion` en `aporte`, `transaccion_puntos`, `asiento_puntos`, `historial_estado_pago`, `mensaje_suiche`, `reporte_mensual`, `auditoria.evento` |
| R-11 racha y colchón | Índice único de racha activa + `Racha.evaluarDia` |
| R-12 sello | `SelloCompromiso.sellar/seRompeCon`; romperlo cierra la racha |
| R-13 regla con aprobación | `fecha_aprobacion NOT NULL`, `CHECK` de subtipo, step-up PIN, FK a la recomendación aceptada |
| R-14 estados del pago + historial | `EstadoPago` (máquina de estados) + `CHECK` + historial inmutable en cada transición |
| R-15 idempotencia | `UNIQUE clave_idempotencia` + `INSERT … ON CONFLICT DO NOTHING`; ante timeout se consulta con la misma referencia. La clave es un UUID canónico (`ClaveIdempotencia`, U-31): se valida al crear el pago y, como `referencia`, en el archivo de liquidación |
| R-16 controles del pago | Consentimiento con débito, `CHECK beneficiario_confirmado`, step-up PIN+OTP, límite diario con *advisory lock* por usuario, antifraude de velocidad |
| R-17 comisión única | Calculada al crear el pago; no se cobra si es rechazado/reversado |
| R-18 puntualidad | `PagoTdc.capturado` compara con `fecha_limite_pago`; solo entonces puntos del banco aliado |
| R-19 conciliación | `Conciliador` (dominio) + `CHECK (id_pago IS NOT NULL OR linea IS NOT NULL)`; prueba OE4. El SHA-256 del archivo se calcula **sin interpretar** los registros: si no coincide, el archivo queda en **cuarentena** (`hash_invalido`, V12) con la fecha solicitada, sin resultados, transiciones ni reversos, con auditoría y caso en backoffice (U-14). Con hash válido el archivo se valida **sin coerción** antes de escribir nada (arreglo `registros` obligatorio, enteros exactos, cabecera coherente con los registros, fecha `yyyy-MM-dd` igual a la pedida, `referencia` UUID canónico, `referenciaSuiche` sin forma de PAN); cualquier violación ⇒ `502` sin registrar. Pruebas: `ConciliacionHashInvalidoIntegracionTest`, `ConciliacionArchivoAjenoIntegracionTest`, `SuicheHttpLiquidacionTest` |
| R-20 arco exclusivo de cuentas de puntos | `CHECK cuenta_puntos_arco_ck` + índices únicos por dueño |
| R-21 partida doble | `TransaccionPuntos` (dominio) + *constraint trigger* diferido en BD |
| R-22 canje | `Niveles.validarCanje` (saldo, nivel, stock, vigencia) |
| R-23 distribución = 100 %, IA seudonimizada | *Constraint trigger* diferido; el LLM recibe solo `idSeudonimo` y rangos (minimización por construcción: 4 320/4 320 payloads conformes a la lista blanca). La guardia del simulador (422 `PII_DETECTADA`) es **débil** —bloquea el 42,11 % de los payloads con PII y rechaza el 23,33 % de los benignos (`docs/auditorías/2026-11-26-s3-evidencias/ia/guardia-pii.json`)—, así que la protección real es la minimización, no la guardia |

## 6. Flujos

* **F1 Vinculación**: selección múltiple → un consentimiento por banco (alcance mínimo) → la app abre
  la banca del simulador (el usuario escribe su clave allí) → `callback` → canje del código por token
  (mTLS simulado) → bóveda → sincronización → posición global.
* **F2 Pago de TDC**: beneficiario confirmado por el suiche → step-up PIN + OTP → `PENDIENTE`
  (idempotente) → autorización (timeout configurable) → captura → `CAPTURADO` → conciliación diaria.
  Excepciones: timeout → `EN_VERIFICACION` → consulta con la misma referencia (worker cada 30 s);
  rechazo → sin débito ni comisión; captura rechazada → reverso de la autorización; diferencia en la
  conciliación → `CON_DIFERENCIA` → reverso → caso en backoffice → aviso al usuario.
* **F3 Saldo rápido**: token `saldo:leer` ligado al dispositivo (huella) que no sirve para nada más;
  la revocación del dispositivo (por robo, por el usuario o tras 3 PIN fallidos seguidos en ese dispositivo) anula sesión y token.
  **El bloqueo por 3 PIN es eludible** (riesgo declarado R-A, ALTO, U-18): el contador vuelve a 0, un dispositivo revocado se
  reactiva con el PIN correcto y una huella nueva no tiene dispositivo que revocar (`docs/auditorías/2026-11-26-s3-stride-owasp.md` T-02, R-A).
* **F4 IA explicable**: rasgos seudonimizados → reglas versionadas → LLM solo redacta → la regla
  sugerida se crea **solo** si el usuario acepta con PIN → todo queda en auditoría (versión, rasgos, decisión).

### Cofre Protector (módulo nuevo)

| Engranaje | Implementación |
|---|---|
| Ruta del día | `RutaDelDia`: ⌈(objetivo − acumulado) / periodos restantes⌉ a la tasa BCV del día, fijada una vez por periodo (diaria o semanal). Aporte en un toque (`origen = cuota_del_dia`) |
| Racha con días colchón | `Racha` + cierre diario del worker: día sin aporte → colchón (2–5 por mes según tramo); sin colchones → la racha se cierra. Tramos ×1,0 / ×1,25 / ×1,5 / ×2,0 multiplican los Puntos Ahorro |
| Espejo de Impacto | `EspejoImpacto`: Σ usdᵢ × (tasaFin − tasaRefᵢ) con el ledger inmutable y la tasa BCV; frase y disclaimer; se congela una vez en `REPORTE_MENSUAL` al cerrar el mes |
| Sello de compromiso | `SelloCompromiso`: lógico; un retiro que toca lo sellado antes de la fecha lo rompe y cierra la racha (pierde el multiplicador, nunca dinero) |

Las **reglas de ahorro automático** (porcentaje de ingreso, redondeo, fijo quincenal) reaccionan a
`MovimientoRegistrado` y son idempotentes por `clave_origen` (un movimiento nunca aporta dos veces).

## 7. Pruebas

| Tipo | Qué cubre |
|---|---|
| Arquitectura | Spring Modulith (límites/ciclos) + ArchUnit (capas, R-01) + documentación de módulos |
| Dominio (unitarias) | Tasa y redondeo, cuotas R-09, racha/colchón R-11, sello R-12, Espejo, reglas R-13, máquina de estados R-14, comisión R-17, puntualidad R-18, conciliación R-19, partida doble R-21, canje R-22, IA R-23, AML |
| Integración | App completa sobre PostgreSQL real embebido + HTTP real: F1, F3, Cofre de punta a punta, F2 con todos los escenarios, IA, backoffice/AML, inmutabilidad y auditoría |
| **OE4** | `Oe4ConciliacionIntegracionTest`: 500 transacciones (con timeouts, rechazos, capturas rechazadas, diferencias y faltantes, y reintentos con la misma clave) → **100 % conciliado, cero duplicados** |
| E2E | `scripts/prueba_e2e.py` contra núcleo + simuladores reales (incluye verificación del hash SHA-256 del archivo de liquidación y la `Idempotency-Key` inválida ⇒ 400) |
| Evaluación de IA | Dataset sintético `gen-1.0` (N = 10 000, generador pre-registrado), arnés de métricas con IC 95 % bootstrap, guardia PII, payload seudonimizado y guardrail de salida (operadores M1–M10); 15 salidas comparables byte a byte con `docs/auditorías/2026-11-26-s3-evidencias/ia/` (`EvaluacionClasificadorTest`, `PayloadLlmSeudonimizadoTest`, `EvaluacionGuardrailSalidaTest`, `EvaluacionLlmVivoTest`) |
| Seguridad | `ConfiguracionSeguraTest` (llaves fail-fast, perfiles, TLS, errores, arranques reales), `SinPanIntegracionTest` (ninguna columna con PAN y barrido independiente de toda la BD, que excluye solo UUID y hex de 32/40/64; en el outbox valida el JSON en modo estricto (clave duplicada o texto sobrante ⇒ se barre el texto crudo) y barre cada clave, cada texto y cada número por su **texto literal** (también los números seguidos de un arreglo; una carga que no parsea, cuya raíz no es un objeto o con una clave duplicada se barre cruda, sin decodificar los escapes `\uXXXX`: residual C-14/OBS-2, igual que antes), salvo el valor ISO con zona de los campos `OffsetDateTime` tipados de `UsuarioRegistrado`, `MovimientoRegistrado` y `PagoSolicitado`, a profundidad 1 y según el `event_type` (lista explícita verificada por reflexión contra los records); residual: ese valor no se barre; en la serialización canónica que escribe el outbox su ventana máxima es de 13 dígitos (`SS\|fracción\|HH` o, con año extendido, `AAAAAAAAA\|MM\|DD`), y el filtro de la prueba acepta además formas no canónicas que el serializador no escribe), `TextoExternoSinPanIntegracionTest` (texto externo y del titular depurado en tablas, outbox, ledgers, casos y logs, con un oráculo propio por proyección de dígitos; las llaves de protocolo solo en su columna, R-O; la meta legada y el evento en vuelo hacia el ledger de puntos; la alerta AML-04 por el indicador estructurado y la compatibilidad con un `KycResuelto` viejo), `TextoExternoSinPanDominioTest`, las pruebas de adaptador sin texto remoto en los logs (`RedactorLlmHttpSinPanEnLogTest`, `EnvioSmsHttpSinPanEnLogTest`, `BcvHttpSinPanTest`, `ManejadorErroresSinPanEnLogTest`), `DetectorPanFachadaTest`, `TextoExternoFalsosPositivosTest` (0 falsos positivos en los formatos del simulador y en los nombres de la demo; residuales C-12/C-13 y R-M de las cuentas de 20 dígitos fijados), `DetectorPanTest`, `CorsOrigenesTest` y `CorsYErroresIntegracionTest`, `ConciliacionHashInvalidoIntegracionTest`, `ConciliacionArchivoAjenoIntegracionTest`, `SuicheHttpLiquidacionTest` |
| DevSecOps | `scripts/devsecops_local.sh`: Semgrep (4 reglas propias y corte), Gitleaks (historial y árbol), Trivy (fs, config, SBOM e imagen), ZAP autenticado y baseline, con controles negativos de los 4 cortes (`docs/auditorías/2026-11-26-s3-evidencias/devsecops/ola3/`). El mismo pipeline corre en GitHub Actions en cada push (`.github/workflows/ci.yml` y `devsecops.yml`). La primera corrida sobre `s3-entrega` (b36bd99) falló por dos causas, una de la prueba (`SinPanIntegracionTest` en Linux) y otra del workflow (`chmod` del job DAST), corregidas en `docs/auditorías/2026-11-27-ci-*` |

## 8. Limitaciones conocidas del MVP

* Identidad local (PIN + JWT HS256) en lugar de Keycloak; biometría delegada al teléfono.
* mTLS simulado con una cabecera de huella de certificado; bóveda y almacén de objetos locales cifrados.
* El worker corre dentro del mismo despliegue (se puede separar con `ahorra.worker.habilitado`).
* PII parcialmente en claro (cédula, nombres, apellidos, fecha de nacimiento, titular): brecha declarada, ver R-06 (U-12/U-18).
* TLS solo como perfil opt-in (`tls`: TLS 1.2/1.3 con suites AEAD en el puerto 8443); la demo por defecto va por HTTP y la app no hace *pinning*.
* Conciliación: una fecha en **cuarentena no se re-concilia** en el MVP (no hay remediación con doble control; U-19), y la **reanudación parcial** de una conciliación interrumpida puede quedar en 409, sin un proceso que retome un pago en `CON_DIFERENCIA` sin reverso completado (U-24). Plan para la Sesión 4 en `docs/auditorías/2026-11-26-s3-stride-owasp.md` §6.2.
* El hash del archivo de liquidación no está firmado: detecta corrupción, no a un emisor que recalcula el hash (U-13).
* El backoffice es una SPA mínima sin MFA ni VPN; operadores demo con clave `demo`. El token de operador dura 8 h y no se
  revoca del lado del servidor (R-C, ALTO, U-18).
* **Sin rate limiting** (no hay gateway; OWASP API4): solo el antifraude de velocidad y el límite diario de pagos.
* **Bloqueo de 3 PIN eludible** (R-A, ALTO, U-18; ver F3).
* **Step-up reutilizable** durante 5 min, sin ligarlo al dispositivo ni a la operación (R-D, MEDIO, U-13).
* **Detector de PAN heurístico**: agrupaciones no convencionales pueden escapar a la guarda y referencias numéricas largas
  legítimas pueden descartarse (residual aceptado, U-27; `docs/auditorías/2026-11-26-s3-stride-owasp.md` R-L, R-M). Tampoco ve un
  PAN fundido en un hex de 32/40/64 o en un UUID con letras (C-12) ni un 4×4 cuyo primer grupo queda pegado a otros dígitos
  (`Ref 0094111 1111 1111 1111`, C-13); ambos quedan fijados en `TextoExternoFalsosPositivosTest`.
* **Cuentas bancarias de 20 dígitos en texto libre (R-M, 2026-11-27-r02 ronda 2)**: una descripción de movimiento o un alias que trae
  una cuenta de 20 dígitos queda reemplazado **entero** por el marcador cuando alguna ventana de la cuenta pasa Luhn: 95,67 % si va
  contigua (con los códigos de banco reales), 68,22 % con guiones 4-4-2-10 y 95,60 % en un alias (`TextoExternoFalsosPositivosTest`,
  semilla fija, 100 000 por forma). Es un falso positivo del lado seguro y cosmético: el movimiento se registra igual y las reglas
  del Cofre no leen la descripción. **No se exime la forma**: un PAN de 16 con 4 dígitos delante forma justo una "cuenta de 20" y
  pasaría entero. Plan para la Sesión 4: enmascarar solo el tramo (el detector tendría que devolver posiciones). Aceptación:
  PENDIENTE DE USUARIO.
* **Llaves de protocolo con forma de PAN (R-O ampliado, 2026-11-27-r02)**: `consolidacion.cuenta_vinculada.ref_cuenta_externa`,
  `consolidacion.movimiento.ref_movimiento_externo`, `pagos.pago_tdc.codigo_autorizacion` y `pagos.pago_tdc.referencia_suiche`
  (filas mutables) conservan el valor que entrega el banco o el suiche, porque reemplazarlo rompería la idempotencia (R-15) y las
  llamadas de captura y consulta; las respuestas de `/pagos-tdc`, `/backoffice/pagos` y `pagosRecientes` de los KPIs devuelven la
  **referencia del suiche** tal cual (A9), y el **código de autorización** sale depurado en `/pagos-tdc` (ronda 2, E-5; la fila lo
  conserva para la captura). Nunca llegan al outbox, a los ledgers ni a los casos (`TextoExternoSinPanIntegracionTest` T-08). El texto de los operadores del backoffice
  (resolución, justificación y motivo de cambio de límite) no se depura (personal interno, R-C). Plan para la Sesión 4: formato
  por institución y tokenización de las llaves.
* **Depuración prospectiva (X-08, 2026-11-27-r02)**: las filas mutables escritas antes del cambio (alias, modelo, descripción, motivo
  KYC, nombres, nombre de la meta) no se sanean (sin migración). Ninguna vuelve a publicarse, salvo la meta, que se depura al hidratar.
  La traza de una excepción inesperada (`ManejadorErrores` `log.error`, `WorkerPagos` y `CierreDiarioCofre`) puede citar su mensaje;
  ningún adaptador conocido deja escapar sin traducir el cuerpo de un tercero. Con `log_error_verbosity=terse` el servidor sigue
  registrando la línea `ERROR` y la `STATEMENT` (con `$n`, sin valores: `log_parameter_max_length_on_error` queda en 0, el valor por
  defecto); el mensaje primario de algunos errores de entrada (p. ej. `invalid input syntax … "<valor>"`) cita el valor; con los
  parámetros tipados de `JdbcClient` no se conoce una ruta que lo provoque con texto externo. Un PostgreSQL distinto del de `docker-compose.yml` debe
  configurarse igual (despliegue). Plan para la Sesión 4: un saneo revisado de las filas
  y una máscara de PAN en el *layout* del log.
* Los umbrales AML, antifraude y la serie BCV/inflación del simulador son ilustrativos.
* Sin autorización SUDEBAN: el MVP no opera con dinero ni usuarios reales.
