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
cifrado, seguridad e integración. La documentación generada de módulos (PlantUML + canvases) queda en
`backend/target/spring-modulith-docs` al correr las pruebas.

### Comunicación entre módulos

* **Consultas síncronas** por interfaces del paquete `api` (p. ej. `TasasApi`, `CuentasApi`, `UsuariosApi`, `CofreApi`, `PagosApi`).
* **Eventos de dominio** persistidos (outbox) y consumidos con `@ApplicationModuleListener` (asíncronos, transaccionales, reintentables):

| Evento | Publica | Consumen |
|---|---|---|
| `UsuarioRegistrado` | identidad | puntos (abre cuenta y nivel Base) |
| `KycResuelto`, `DispositivoRegistrado/Revocado`, `OtpEnviado` | identidad | notificaciones, backoffice (alerta AML por listas) |
| `MovimientoRegistrado` | consolidacion | **cofre (reglas de ahorro automático)**, notificaciones |
| `ConsentimientoActivado/Revocado` | consolidacion | notificaciones |
| `AporteRegistrado`, `MetaCumplida` | cofre | puntos, notificaciones |
| `SelloRoto`, `ColchonUsado`, `RachaCerrada` | cofre | notificaciones |
| `PagoSolicitado` | pagos | backoffice (monitoreo AML) |
| `PagoEstadoCambiado` | pagos | notificaciones |
| `PagoCapturado` | pagos | puntos (pago puntual, financiado por el banco aliado) |
| `DiferenciaConciliacion` | pagos | backoffice (abre caso) |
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
| R-02 sin claves ni PAN | No existen columnas para ello; token en `boveda.secreto` cifrado; tarjeta = alias + últimos 4 (`CHECK ~ '^[0-9]{4}$'`). Todo texto externo se trata como no confiable (`DetectorPan`): el núcleo **descarta** una tarjeta del emisor cuya referencia, titular, marca o últimos 4 tenga forma de PAN; valida el beneficiario del suiche (últimos 4 que coinciden, titular sin forma de PAN) antes de guardarlo; y la referencia del suiche y la evidencia de conciliación llegan a los ledgers con el marcador `[omitido: forma de PAN]` si tienen esa forma. La heurística tiene un residual aceptado (U-27), declarado en `docs/auditorías/2026-11-26-s3-stride-owasp.md` |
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
| Seguridad | `ConfiguracionSeguraTest` (llaves fail-fast, perfiles, TLS, errores, arranques reales), `SinPanIntegracionTest` (ninguna columna con PAN y barrido independiente de toda la BD, que excluye solo UUID y hex de 32/40/64; en el outbox decodifica el JSON en modo estricto (clave duplicada o texto sobrante ⇒ se barre el texto crudo) y barre cada clave, cada texto y cada número, salvo el valor ISO con zona de los campos `OffsetDateTime` tipados de `UsuarioRegistrado`, `MovimientoRegistrado` y `PagoSolicitado`, a profundidad 1 y según el `event_type` (lista explícita verificada por reflexión contra los records); residual: ese valor, con una ventana máxima de 13 dígitos, no se barre), `DetectorPanTest`, `CorsOrigenesTest` y `CorsYErroresIntegracionTest`, `ConciliacionHashInvalidoIntegracionTest`, `ConciliacionArchivoAjenoIntegracionTest`, `SuicheHttpLiquidacionTest` |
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
  legítimas pueden descartarse (residual aceptado, U-27; `docs/auditorías/2026-11-26-s3-stride-owasp.md` R-L, R-M).
* Los umbrales AML, antifraude y la serie BCV/inflación del simulador son ilustrativos.
* Sin autorización SUDEBAN: el MVP no opera con dinero ni usuarios reales.
