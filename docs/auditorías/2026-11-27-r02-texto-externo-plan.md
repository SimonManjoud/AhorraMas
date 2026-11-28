# 2026-11-27-r02-texto-externo · Plan del Líder (Fase A)

**Tema:** cerrar C-02 / C-08 / C-09 del cierre `2026-11-27-ci-cierre.md` (Codex H-02, ALTO preexistente): texto externo sin depurar
que llega a tablas, al outbox (`public.event_publication`) y a los casos de backoffice.
**Decisión que lo origina:** CI-03 (`2026-11-27-ci-decisiones.md`): se corrige antes de la entrega del domingo 2026-11-29 23:59,
con doble auditoría; **no** se acepta como residual.
**Copia:** `C:\dev\Fintech-s3fix` (worktree, rama `s3-entrega`, base b36bd99). **Estado:** `PLAN` → pasa a `EN_CONSTRUCCION`
cuando la mesa confirme con el usuario D-1…D-4 (§4.6).
**Gate:** completo (toca conciliación, R-02, R-10, eventos entre módulos y contratos): Auditor-Claude ∥ Codex.

---

## 0 · Contexto leído (Paso 0)

- `C:\dev\Fintech\CLAUDE.md` y `C:\dev\Fintech\AGENTS.md` (no existen en el worktree).
- Worktree: `README.md`, `PRODUCT.md`, `DESIGN.md` (estructura; el cambio no toca UI), `docs/arquitectura.md` (§2 tabla de eventos,
  R-02 `:131`, R-10 `:139`, R-19, R-23, §7 y §8), `docs/contrato-api.md`, `docs/contrato-simuladores.md`.
- `docs/auditorías/`: `2026-11-27-ci-decisiones.md` (CI-03), `-ci-auditoria-codex.md` (H-02), `-ci-cierre.md` (§3.2, §4),
  `2026-11-26-s3-stride-owasp.md` (T-12 `:145`, T-24 `:129`, T-27 `:130`, API10 `:216`, §6.3 R-L/R-M/R-O `:278-280`),
  `2026-11-26-s3-proteccion-datos.md` (`:36`, `:47`, §4 `:103-117`). Los paquetes `-s3-concil-*` y `-s3-seg-*` se usaron vía las
  citas consolidadas del R8 (E-11, E-15, E-17, adenda R4.8); no se releyeron completos.
- Código real abierto (todo en `backend/src/main/java/ve/impulsatech/ahorramas/` salvo indicación):
  `pagos/dominio/DetectorPan.java`, `TextoNoConfiable.java`; `pagos/aplicacion/ProcesadorPago.java` (`:84-113`, `:171-200`,
  `:214-216`), `ServicioConciliacion.java` (`:56-135`), `ServicioTarjetas.java` (usos del detector);
  `pagos/adaptador/salida/externos/SuicheHttp.java` (`:40-80`, `:225-299`); `pagos/api/EventosPagos.java`;
  `backoffice/aplicacion/ServicioBackoffice.java` (`:83-116`), `backoffice/adaptador/entrada/eventos/OyentesBackoffice.java`;
  `identidad/aplicacion/ServicioAcceso.java` (`:70-143`), `identidad/dominio/Dispositivo.java` (`:39-48`),
  `identidad/aplicacion/ServicioKyc.java` (`:49-84`), `identidad/adaptador/salida/externos/AdaptadoresExternosIdentidad.java`;
  `consolidacion/aplicacion/ServicioSincronizacion.java` (`:83-113`), `ServicioConsentimientos.java` (`:103-157`),
  `ServicioConsolidado.java` (`:50-53`), `consolidacion/adaptador/salida/externos/OpenBankingHttp.java`, `BcvHttp.java`,
  `consolidacion/adaptador/salida/persistencia/PersistenciaConsolidacionJdbc.java` (`:124-175`);
  `cofre/dominio/MetaAhorro.java` (`:25-43`), `cofre/aplicacion/ServicioMovimientosCofre.java` (`:113-117`);
  `puntos/adaptador/entrada/eventos/OyentesPuntos.java` (`:33`, `:47`), `PersistenciaPuntosJdbc.java` (`:80-82`);
  `notificaciones/adaptador/entrada/eventos/OyentesNotificaciones.java`; `perfilia/aplicacion/ServicioAsistente.java` (`:55-80`),
  `perfilia/dominio/VerificadorExplicacion.java` (javadoc); los cinco `*/api/Eventos*.java`; `compartido/dominio/*`.
  Migraciones `V1`–`V4`, `V8` (columnas y triggers citados abajo). Pruebas: `ArquitecturaTest`, `soporte/PruebaIntegracion`,
  `soporte/SistemasExternosFalsos`, `SinPanIntegracionTest` (estructura y E-17 `:738`; **en edición por la ronda 2 de CI: solo
  lectura**), `Oe4ConciliacionIntegracionTest` (escenario 98 = `falta_suiche`). Simuladores: `BancoService.java`, `KycService.java`,
  `SuicheService.java`.
- **No consultados** (no cambian el alcance): `Documentos/` (PDF, C4, OpenAPI) y el E-R de Lucid.

---

## 1 · Objetivo

Que **ningún texto que llega de un sistema externo, ni texto libre del titular que el núcleo reenvía a eventos o ledgers**, con forma de
PAN según `DetectorPan`, llegue a tablas, al outbox ni a casos de backoffice. Así `docs/arquitectura.md:131` ("todo texto externo
se trata como no confiable") pasa a ser cierto y verificable. Se usa el detector y el marcador existentes; no se cambia la heurística.
La **única** excepción son los identificadores de protocolo en filas mutables (R-O ampliado, §4.4, decisión D-3). Ninguno llega a
eventos, ledgers ni casos, y una prueba lo demuestra.

**Fuera de objetivo:** cambiar `DetectorPan` (R-L/R-M siguen aceptados por U-27), la máquina de estados, el emparejamiento de la
conciliación, migraciones aplicadas, la app Flutter y los simuladores.

---

## 2 · Inventario verificado de rutas de texto libre hacia persistencia y eventos

Leyenda: **Hoy** = ¿pasa hoy por `DetectorPan`/`TextoNoConfiable`? · **Destino** = rebanada del §4 o tratamiento.

### 2.1 Clase A — sistemas externos (terceros)

| # | Origen → destinos | Evidencia (archivo:línea) | Hoy | Destino |
|---|---|---|---|---|
| **A1** | Suiche · `referenciaSuiche` del **pago local** → evento `DiferenciaConciliacion` (outbox) → `backoffice.caso_soporte.descripcion` | `ServicioConciliacion.java:121` (toma `pago.referenciaSuiche()` cruda), `:126-127` (publica); `ServicioBackoffice.java:85-88` (concatena "ref. suiche …") | **No** (E-17 solo protege historial y auditoría: `ProcesadorPago.java:188-191`) | **R1** — H-02 |
| **A2** | Suiche · `motivo` de rechazo (autorización, captura y `mensaje` del 4xx) → `pagos.pago_tdc.motivo_rechazo` (TEXT, mutable) → `PagoEstadoCambiado.motivo` (outbox) → `notificaciones.notificacion.mensaje` (VARCHAR 500) → respuestas `/pagos-tdc` y KPIs | `SuicheHttp.java:286`, `:292-298`; `ProcesadorPago.java:91`, `:113`, `:193-194`, `:214-216`; `OyentesNotificaciones.java:37`; `ServicioPagos.java:162`, `:170`; `CalculadoraKpis.java:141`, `:224` | **No** | **R1** — **ruta nueva**, no estaba en H-02 |
| **A3** | Open Banking · `descripcion` del movimiento → `consolidacion.movimiento.descripcion` (VARCHAR 200) → `MovimientoRegistrado` (outbox) → notificación → `GET /cuentas/{id}/movimientos` | `ServicioSincronizacion.java:94`, `:97-98`; `PersistenciaConsolidacionJdbc.java:165` (solo recorta a 200); `OyentesNotificaciones.java:54` | **No** | **R2** — H-02 |
| **A4** | KYC · `motivo` → `identidad.verificacion_kyc.motivo_rechazo` (TEXT) → `KycResuelto` (outbox) → notificación → respuesta de `/kyc` → `alertaPorKyc` lo lee | `AdaptadoresExternosIdentidad.java:46`; `ServicioKyc.java:78-79`, `:82`, `:83`; `OyentesNotificaciones.java:110`; `OyentesBackoffice.java:40-43`; `ServicioBackoffice.java:112-115` | **No** | **R2** — H-02 |
| **A5** | KYC · `refProveedor` → `identidad.verificacion_kyc.ref_proveedor_kyc` (VARCHAR 80) | `ServicioKyc.java:79`; `V2__identidad.sql:63` | **No** | **R2** — **ruta nueva** |
| A6 | Open Banking · `refCuenta` → `consolidacion.cuenta_vinculada.ref_cuenta_externa`: llave `UNIQUE`, se usa en cada llamada al banco y viaja al suiche como `refCuentaOrigen` | `PersistenciaConsolidacionJdbc.java:126-136`; `V3__consolidacion.sql:71`, `:78`; `ProcesadorPago.java:210` | No | **R-O ampliado** (D-3). Por grep, no llega a ningún evento, auditoría ni caso |
| A7 | Open Banking · `refMovimiento` → `consolidacion.movimiento.ref_movimiento_externo`: llave de idempotencia `ON CONFLICT` | `PersistenciaConsolidacionJdbc.java:158-163`; `V3__consolidacion.sql:93`, `:99` | No | **R-O ampliado** (D-3). Mismo grep |
| A8 | Suiche · `codigoAutorizacion` → `pagos.pago_tdc.codigo_autorizacion` (VARCHAR 20, mutable): se reenvía en la captura | `ProcesadorPago.java:86`, `:139`; `SuicheHttp.java:63`; `V4__pagos.sql:60` | No | **R-O ampliado** (D-3). No va a eventos ni ledgers |
| A9 | Suiche · `referenciaSuiche` en `pago_tdc` y en **respuestas** (`/pagos-tdc`, `/backoffice/pagos`, `pagosRecientes` de KPIs) | `ServicioConciliacion.java:61`; `CalculadoraKpis.java:221` | No (a propósito) | **R-O** vigente. Se amplía el texto a las dos respuestas de backoffice, que hoy no menciona |
| A10 | Suiche · `codigoRespuesta` → `pagos.mensaje_suiche.codigo_respuesta` (append-only) | `ProcesadorPago.java:84`, `:106`, `:159`; `V4__pagos.sql:92` (VARCHAR **10**) | — | **Cubierta por esquema**: 10 < 13 = `DetectorPan.MIN`. Su uso en "Código X" del motivo queda cubierto por A2 |
| A11 | Open Banking · `titular`, `tipo`, `moneda`, `ultimos4` de la cuenta | `PersistenciaConsolidacionJdbc.java:125` (`\d{4}` o `0000`), `:136-137`; `V3__consolidacion.sql:73` (CHECK de `tipo`) | — | **Cubierta**: el titular no se persiste; el resto es enumerado o validado |
| A12 | LLM · texto redactado → `perfilia.recomendacion` | `ServicioAsistente.java:61-68` | Indirecto | **Cubierta por el guardrail**: solo se guarda si es "fiel", y "cualquier otro número no está soportado" (`VerificadorExplicacion.java:26`). Se fija con una prueba (U-4) |
| A13 | Emisor (tarjetas), beneficiario del suiche, archivo de liquidación (nombre, hash, `referenciaSuiche` de los registros) | `ServicioTarjetas.java:52-63`, `:88-122`, `:134-136`; `SuicheHttp.java:249`; `ServicioConciliacion.java:144`, `:161`, `:177-178`, `:192-193` | **Sí** | Sin cambio (T-24, T-28, E-11, E-15) |
| A14 | BCV | `BcvHttp.java` (`TasaDto`: moneda, fecha y entero) | — | Sin texto libre |

### 2.2 Clase B — texto libre del titular que el núcleo reenvía

| # | Origen → destinos | Evidencia | Hoy | Destino |
|---|---|---|---|---|
| **B1** | `modelo` del dispositivo (lo manda la app) → `identidad.dispositivo.modelo` (VARCHAR 80) → `DispositivoRegistrado` (outbox) → notificación | `Dispositivo.java:45-46` (solo `trim` y recorte a 80); `ServicioAcceso.java:85-86`, `:90`, `:109`, `:124`; `OyentesNotificaciones.java:96` | **No** | **R2** — H-02 |
| B2 | Nombre de la meta (≤ 60) → `cofre.meta` → `AporteRegistrado`/`MetaCumplida`/`SelloRoto` (outbox) → **`puntos.transaccion_puntos.descripcion` (append-only, R-10)** → notificaciones | `MetaAhorro.java:27-28`, `:43`; `ServicioMovimientosCofre.java:113`, `:117`; `OyentesPuntos.java:33`, `:47`; `PersistenciaPuntosJdbc.java:80-82`; `OyentesNotificaciones.java:61`, `:66` | **No** | **R3** — **ruta nueva**. Llega a un ledger inmutable |
| B3 | Alias de la cuenta (≤ 40) → `consolidacion.cuenta_vinculada.alias` (mutable) → respuestas | `ServicioConsolidado.java:50-53` | **No** | **R3** — ruta nueva |
| B4 | Motivo de revocación del consentimiento (query param libre) → `consentimiento.motivo_revocacion` → **`auditoria.evento`** (append-only) → `ConsentimientoRevocado` (outbox) | `ConsolidacionController.java:95-96`; `ServicioConsentimientos.java:153-157` | **No** | **R3** — ruta nueva. Llega a un ledger inmutable |
| B5 | Propósito del OTP (≤ 20, caben 16 dígitos) → `identidad.desafio_otp.proposito` → **`auditoria.evento`** → `OtpEnviado` (outbox) | `ServicioAcceso.java:135`, `:139-143`; `V2__identidad.sql:94` | **No** | **R3** — ruta nueva. Llega a un ledger inmutable |

### 2.3 Clase C — texto de operadores autenticados (fuera de alcance, se declara)

`resolucion` de caso, `justificacion` de alerta y `motivoCambio` de límite (`BackofficeController.java:49`, `:52`; contrato-api
`:351`). Los escribe personal interno, no un sistema externo ni el titular. El backoffice ya tiene sus riesgos declarados (R-C).
Se agrega una línea a R-O/R8 y no se toca código.

**Rutas derivadas (sin código propio):** notificaciones, puntos, KPIs y respuestas consumen el valor **ya depurado** en el origen. Por
eso la corrección va en el punto de entrada (§3.1) y no en cada consumidor.

---

## 3 · Diseño de la corrección

### 3.1 Dónde se depura: en la capa de aplicación (o en la fábrica de dominio), justo donde el dato externo entra al núcleo

- **Por qué no en cada adaptador HTTP:** los puertos son sustituibles (§3 de arquitectura). Las pruebas de integración usan
  `SistemasExternosFalsos` sin tocar el núcleo, y en producción habría un adaptador por banco. Si la guarda vive en el adaptador,
  cada adaptador nuevo puede olvidarla, y las pruebas con dobles no la ejercitan. Es el mismo criterio que ya usan
  `ServicioTarjetas` (T-24) y `ProcesadorPago` (E-17).
- **Excepción que se mantiene:** la validación de **formato** del archivo de liquidación sigue en `SuicheHttp` (E-15), porque rechaza el
  archivo entero (502). En A1 se agrega además defensa en profundidad en el evento.
- **Por qué no en backoffice ni notificaciones:** son consumidores de eventos. El contrato del evento pasa a garantizar "sin forma de
  PAN", como ya documenta `ArchivoLiquidacionRechazado` (`arquitectura.md:70`). Además backoffice no puede usar `pagos.dominio`
  (límite de módulos, §4.5).

### 3.2 Rebanada 0 — el detector pasa al kernel `compartido` (prerrequisito de R2/R3)

- **Problema:** `identidad`, `consolidacion` y `cofre` no pueden importar `pagos.dominio`. Sería una violación de Modulith, y además
  un ciclo, porque `pagos` ya depende de `identidad` y de `consolidacion`.
- **Cambio:**
  - Mover la implementación a `compartido/dominio/DetectorPan.java` y `compartido/dominio/TextoNoConfiable.java`. Es dominio puro, y
    `compartido` es un módulo abierto.
  - `luhn`, `MIN` y `MAX` pasan a `public`. Se agrega `MAX_TEXTO_LIBRE = 200`.
  - `pagos/dominio/DetectorPan.java` y `TextoNoConfiable.java` quedan como **fachadas finales que delegan**: mismas firmas, mismas
    constantes y un javadoc "alias del kernel; se elimina en la Sesión 4".
- **Por qué fachada y no `git mv` de todo:**
  1. `DetectorPanTest` y `SinPanIntegracionTest` se están editando ahora en la ronda 2 de CI. Con fachada no se tocan.
  2. Se conservan válidas las citas `archivo:línea` de los mutantes y del R8 (`DetectorPanTest.java:130…`).
  3. El código de pagos ya auditado (E-15, E-17, T-24, T-28) no cambia.
- **Garantía de que no se cambió la heurística:** `git diff -M` debe mostrar la lógica idéntica byte a byte (solo `package` y
  visibilidad). `DetectorPanTest`, `TextoNoConfiableTest` y las tasas de R4.8 siguen igual, sin re-medir.

### 3.3 Política de reemplazo (D-1): marcador entero, nunca error

- **Texto libre:** `TextoNoConfiable.paraEvidencia(texto, max)`. Acota, quita caracteres de control y, si tiene forma de PAN,
  reemplaza **todo** el valor por `[omitido: forma de PAN]`. Es el mismo marcador de E-11/E-17.
- **Valor con formato propio** (referencia): `sinPan`.
- **Se descarta enmascarar solo el tramo:** exigiría que `DetectorPan` devuelva posiciones. Eso es heurística nueva, que habría que
  re-medir (R4.8) y re-auditar, y no cabe antes del domingo.
- **Se descarta rechazar con 400 los textos del titular:** añadiría un error al contrato, con paridad obligatoria en `FakeApi` (Flutter).
  La app está en otra rama (`ui-mejoras`), así que habría conflicto. Queda como mejora para la Sesión 4.

| # | Cambio exacto | Archivo |
|---|---|---|
| A1 | `String refSuiche = TextoNoConfiable.sinPan(<expresión actual>)` antes de publicar (cubre la rama del pago y la del registro). El emparejamiento sigue con la referencia cruda (`:92`, `:98`), sin cambio | `pagos/aplicacion/ServicioConciliacion.java:121-122` |
| A2 | `motivo(r)` devuelve `paraEvidencia(<texto actual>, MAX_TEXTO_LIBRE)`. El prefijo propio ("Captura rechazada por el emisor: …", `:113`) se conserva | `pagos/aplicacion/ProcesadorPago.java:214-216` |
| A3 | Antes de `registrarMovimiento`, copia del `MovimientoExterno` con `descripcion = paraEvidencia(m.descripcion(), 200)`. La copia se usa para la fila **y** para el evento. `refMovimiento` no se toca (idempotencia R-15) | `consolidacion/aplicacion/ServicioSincronizacion.java:93-98` |
| A4/A5 | Tras `proveedor.verificar`: `motivo = paraEvidencia(r.motivo(), 200)` y `refProveedor = paraEvidencia(r.refProveedor(), 80)`. Se usan en la fila, el evento y la respuesta | `identidad/aplicacion/ServicioKyc.java:76-83` |
| B1 | `mod = paraEvidencia(mod, 80)` en la fábrica (cubre registro `:85` y login con equipo nuevo `:109`) | `identidad/dominio/Dispositivo.java:45-46` |
| B2 | `nombre = paraEvidencia(nombre.trim(), 60)` después de la validación de vacío y largo | `cofre/dominio/MetaAhorro.java:27-43` |
| B3 | `a = paraEvidencia(a, 40)` | `consolidacion/aplicacion/ServicioConsolidado.java:52-53` |
| B4 | `m = paraEvidencia(m, 200)` antes de guardar, auditar y publicar | `consolidacion/aplicacion/ServicioConsentimientos.java:153` |
| B5 | `prop = paraEvidencia(prop, 20)`, que reemplaza el recorte manual de `:139`. El marcador queda cortado a 20 caracteres, como ya define `paraEvidencia` | `identidad/aplicacion/ServicioAcceso.java:135-143` |

**Sin cambios:** backoffice (A1 llega ya depurado; `clave_origen` usa `idPago` cuando existe, `ServicioBackoffice.java:89`),
notificaciones, puntos, la forma de los `record` de eventos, los adaptadores HTTP y `SuicheHttp`.

### 3.4 Impacto

- **Conciliación y OE4 (R-19):**
  - El emparejamiento (`Conciliador`, `pagosPorReferencias`) sigue con la referencia **cruda** del pago, así que el resultado, las
    transiciones y los reversos no cambian.
  - Solo cambia el texto del evento y del caso. `resultado_conciliacion` no guarda referencias (`V4__pagos.sql:120-131`).
  - OE4 debe quedar en 500/500 y cero duplicados.
- **Ledgers inmutables (R-10):**
  - No se edita ninguna fila ni migración. La depuración ocurre **antes** de escribir, así que `puntos.transaccion_puntos`,
    `auditoria.evento` e `historial_estado_pago` reciben ya el marcador (B2, B4, B5).
- **Migraciones: no hace falta V13.**
  - No cambia el esquema.
  - No hay datos que sanear: el barrido de `SinPanIntegracionTest` (E5 de la ronda 1 de CI, 60 619 valores) no encontró ningún PAN real.
  - Las filas append-only no se pueden tocar de todos modos.
  - `backend/data/` no se toca.
- **Eventos en vuelo:** la forma de los `record` no cambia, así que las publicaciones incompletas del outbox se siguen deserializando.
- **Contratos:** cambia la semántica, no la forma. `descripcion`, `motivoRechazo`, `modelo`, el nombre de la meta y el alias pueden
  llegar como `[omitido: forma de PAN]`. No hay códigos de error nuevos. `FakeApi` no cambia: nunca emite PAN, así que la paridad se
  mantiene.
- **Backoffice:** el caso de `falta_suiche` dice "ref. suiche [omitido: forma de PAN]". El operador conserva `id_pago` en el caso
  para ubicar el pago.
- **Efecto lateral positivo:** acotar a 200 evita que un motivo o una descripción enorme rompa el `INSERT` en
  `notificacion.mensaje VARCHAR(500)`. Hoy el oyente fallaría y se reintentaría sin fin.

---

## 4 · Rebanadas, secuencia y decisiones

### 4.1 Rebanadas

| Rebanada | Contenido | Archivos de producción |
|---|---|---|
| **R0** | Kernel y fachadas (§3.2) | 2 nuevos en `compartido/dominio`; 2 fachadas en `pagos/dominio` |
| **R1** (pagos) | A1, A2 | `ServicioConciliacion.java`, `ProcesadorPago.java` |
| **R2** (H-02 completo) | A3, A4, A5, B1 | `ServicioSincronizacion.java`, `ServicioKyc.java`, `Dispositivo.java` |
| **R3** (titular → ledgers) | B2, B3, B4, B5 | `MetaAhorro.java`, `ServicioConsolidado.java`, `ServicioConsentimientos.java`, `ServicioAcceso.java` |
| **R4** (docs) | §8 | Solo docs; va **después** de que cierre la ronda 2 de CI, porque `docs/arquitectura.md` es compartido |

Las rebanadas R0 a R3 no comparten archivos con la ronda 2 de CI. Prueba nueva y dobles: §6.

### 4.2 Secuencia con la ronda 2 de CI (riesgo real de choque)

- **Por qué no se puede construir en paralelo en el mismo worktree:** la ronda 2 de CI comparte `backend/target`, la base embebida y
  el diff que auditan sus auditores. Construir r02 a la vez ahí rompe las dos cosas.
- **Opción recomendada (D-4a):** el Carpintero de r02 empieza cuando la ronda 2 de CI quede **APROBADA y el usuario la haya
  commiteado** (CI-02). Así el diff de r02 sale limpio.
- **Alternativa (D-4b)**, si la ronda 2 de CI pasa de las 12:00 del sábado: un worktree aparte (`C:\dev\Fintech-r02`) desde el commit
  base. R4 (docs) se hace al integrar. Requiere el permiso del usuario para crear la rama y el worktree.

### 4.3 Recorte de emergencia

- **R1 y R2 no se recortan.** Son el H-02 que CI-03 no admite como residual, más A2, que es la misma clase (tercero → outbox).
- **R3 se puede separar** solo si el domingo a las 14:00 tiene un ALTO abierto, y solo con la aceptación **escrita** del usuario como
  residual. Es texto del propio titular, aunque B2, B4 y B5 tocan ledgers.

### 4.4 R-O ampliado (D-3): identificadores de protocolo

A6, A7, A8 y A9 se mantienen tal cual, en filas mutables y respuestas. Por qué no se reemplazan ni se descartan:

1. **Reemplazarlos rompe el protocolo.** Son llaves: `UNIQUE (usuario, institución, ref)`, `ON CONFLICT (cuenta, ref)` y la referencia
   de captura o de consulta. Todos los valores con forma de PAN colapsarían en el mismo marcador: movimientos fusionados (pérdida de
   datos) y llamadas al banco o al suiche imposibles.
2. **Descartarlos sería inaceptable en disponibilidad.** R-M mide **92,7 %** de falsos positivos con cuentas de 20 dígitos `0102…`
   (`stride-owasp.md:279`). Se perderían casi todas las cuentas reales.
3. **No salen de su fila.** Ninguno llega a eventos, ledgers ni casos (grep en §2.1), y la prueba T-08 lo fija.

Plan para la Sesión 4: el ya escrito en R-O y R-L (formato por institución y tokenización).

### 4.5 Riesgos

| # | Riesgo | Sev. | Tratamiento |
|---|---|---|---|
| RK-1 | **Falsos positivos (R-M)**: una descripción bancaria con un número de cuenta de 20 dígitos queda con el marcador | BAJO | La pérdida es cosmética: el movimiento se registra y las reglas del Cofre reaccionan igual (no usan `descripcion`; grep en `cofre/` y `perfilia/` vacío). Nunca se descarta un dato con efecto de dinero. **No se toca el anclaje R4.8** (ventanas que cruzan separadores solo desde un grupo de 4), así que `S7B-AAAAMMDD-NNNNNN` sigue en 0 %. Se mide en U-5 |
| RK-2 | **La alerta AML-04 depende del texto** (`motivo.contains("sancion")`, `ServicioBackoffice.java:113`): un motivo con PAN y "sanción" perdería la alerta | BAJO | Se declara. Prueba de regresión: el motivo real ("Coincidencia en listas de sanciones") sigue disparando la alerta (T-05b). Para la Sesión 4: usar el booleano `coincideListaSanciones` en el evento |
| RK-3 | `clave_origen` del caso sin pago = `conc:fecha:refSuiche`: dos registros con PAN sin pago en la misma fecha colapsarían en un caso | BAJO | Inalcanzable con `SuicheHttp` (E-15 rechaza el archivo). Solo pasa con un doble que salte E-15; ambos resultados quedan en `resultado_conciliacion`. Se declara |
| RK-4 | **Contaminación de los barridos globales** de `SinPanIntegracionTest` (misma BD en toda la suite): T-01 deja el PAN en `pago_tdc.referencia_suiche` (R-O) | MEDIO si se olvida | Limpieza en `finally` (`UPDATE … 'S7B-LIMPIADA'`), con la aserción de limpieza fuera del `finally`. Los ganchos nuevos de los dobles se reinician en `finally`. Un PAN distinto por escenario (§6) |
| RK-5 | `paraEvidencia` quita caracteres de control (incluido `\t`) de descripciones y motivos | INFO | Endurecimiento intencional (evita inyectar CR/LF en el caso y la notificación). El simulador nunca los emite |
| RK-6 | Fachada duplicada en `pagos/dominio` | BAJO | Delegación pura, prueba de equivalencia (U-1); se elimina en la Sesión 4 |
| RK-7 | Choque con la ronda 2 de CI (worktree y `arquitectura.md`) | ALTO operativo | §4.2 (D-4) |
| RK-8 | Los auditores pueden leer A6–A8 como contrarios al objetivo | — | D-3 explícita del usuario, con el argumento medido de §4.4 y la prueba T-08 |

### 4.6 Decisiones que la mesa debe confirmar con el usuario antes de la Fase B

| ID | Pregunta | Recomendación del Líder |
|---|---|---|
| D-1 | Política de reemplazo | Marcador **entero** con `paraEvidencia`/`sinPan`, sin errores nuevos (§3.3) |
| D-2 | ¿Se incluye R3 (texto del titular)? | **Sí**, con el mismo marcador, recortable según §4.3 |
| D-3 | ¿A6–A9 quedan como R-O ampliado (identificadores en filas mutables y respuestas, nunca en outbox, ledgers ni casos)? | **Sí** (§4.4). Si el usuario lo rechaza, no hay alternativa segura antes del domingo |
| D-4 | Secuencia | D-4a (esperar el commit de la ronda 2 de CI); D-4b como respaldo |

---

## 5 · Reglas implicadas

- **R-02:** la regla principal.
- **R-10:** depurar antes de escribir; sin UPDATE ni DELETE; sin editar migraciones.
- **R-19 y OE4:** el emparejamiento no cambia.
- **R-15:** no se tocan `refMovimiento`, `refCuenta` ni la clave de idempotencia.
- **R-13:** las reglas automáticas siguen reaccionando a `MovimientoRegistrado`.
- **R-23:** A12, el guardrail cubre el texto del LLM.
- **CLAUDE.md §4:**
  - §4.5: kernel abierto, sin nuevas dependencias hacia `pagos`.
  - §4.6: dominio puro (ArchUnit).
  - §4.10: seguridad.
- **CLAUDE.md §7:** migraciones solo nuevas (aquí ninguna).
- **AGENTS.md §2:** B, C (contratos), D, E y G.

---

## 6 · Pruebas nuevas

**Clase nueva:** `backend/src/test/java/ve/impulsatech/ahorramas/TextoExternoSinPanIntegracionTest.java`, que extiende
`PruebaIntegracion`. No es `SinPanIntegracionTest`, para no chocar con la ronda 2 de CI.

**Oráculo independiente de `DetectorPan`:**
- Barrido por **proyección de dígitos** del PAN inyectado en toda la BD: todas las columnas de texto y JSON de los esquemas del núcleo
  más `event_publication`, con `regexp_replace(col::text, '[^0-9]', '', 'g') LIKE '%<pan>%'`.
- El conjunto de celdas que lo contienen tiene que ser **exactamente** el permitido: vacío, salvo `pagos.pago_tdc.referencia_suiche`
  en T-01.
- Un PAN distinto por escenario, con Luhn válido y en agrupaciones convencionales que el detector ve.
- Se espera a los oyentes asíncronos con `esperar(...)` (`PruebaIntegracion.java:108`).

**Dobles** (`soporte/SistemasExternosFalsos.java`, cambios aditivos):
- `SuicheFalso.motivoRechazoForzado`;
- un KYC falso con `motivoForzado` y `refForzada`, que reemplaza la lambda de `:96-99` por una clase con esos campos;
- `OpenBankingFalso.inyectar`, que ya existe.

Todos los ganchos se reinician en `finally`.

| ID | Ruta | Escenario y aserciones |
|---|---|---|
| **T-01** | A1 · **E-17 ampliado a la conciliación con diferencia `falta_suiche`** | Mismo estímulo que E-17 (`SinPanIntegracionTest.java:738`): `refSuicheForzada = "4111 1111 1111 1111"`. **Además**, monto terminado en `98`, para que el suiche falso omita el registro (escenario OE4 `falta_suiche`). Se concilia una fecha dedicada (patrón de `Oe4ConciliacionIntegracionTest` / `ConciliacionHashInvalidoIntegracionTest`). Se exige: (a) `resultado_conciliacion` = `falta_suiche` y el pago en `CON_DIFERENCIA → REVERSADO` (conciliación intacta); (b) la fila de `DiferenciaConciliacion` en `event_publication` lleva el marcador; (c) **caso de backoffice**: `caso_soporte.descripcion` contiene `ref. suiche [omitido: forma de PAN]` y hay **un** caso por `clave_origen`; (d) el barrido solo encuentra el PAN en `pago_tdc.referencia_suiche`; (e) la limpieza va en `finally` |
| T-02 | A2 | Monto terminado en `51` y `motivoRechazoForzado = "Rechazo tarjeta 5500-0000-0000-0004"`. Se exige: `pago_tdc.motivo_rechazo` = marcador; `PagoEstadoCambiado` y `notificacion.mensaje` sin PAN y con el marcador; `GET /pagos-tdc/{id}` sin PAN; barrido vacío. Control: con el motivo por defecto ("Fondos insuficientes") el texto queda intacto |
| T-03 | A2 captura | Captura rechazada (escenario `77`) con un motivo con PAN. Se exige `Captura rechazada por el emisor: [omitido: forma de PAN]` y barrido vacío |
| T-04 | A3 | `inyectar` un movimiento con `"PAGO TDC 4012 8888 8888 1881"` y otro con `"PAGO TDC *1234 AHORRA+ REF 18464838-956"` (forma real del simulador, `BancoService.java:116`). Tras sincronizar: el primero queda con el marcador en la fila, en `MovimientoRegistrado` y en la notificación; el segundo queda **intacto**; ambos se registran (cuenta de filas); barrido vacío |
| T-05 | A4, A5 | KYC con `motivoForzado = "Documento 6011 1111 1111 1117 ilegible"` y `refForzada = "4222222222222"`. Se exige: `verificacion_kyc.motivo_rechazo` y `ref_proveedor_kyc` = marcador; `KycResuelto`, la notificación y la respuesta de `/kyc` sin PAN; barrido vacío. **T-05b:** el motivo real de sanciones sigue creando la alerta `AML-04-LISTAS` (RK-2) |
| T-06 | B1 | Registro **y** login desde un equipo nuevo con `modelo = "Pixel 3782 822463 10005"` (Amex 4-6-5). Se exige: `dispositivo.modelo` = marcador; `DispositivoRegistrado` y la notificación sin PAN; barrido vacío. Control: `"Pixel 8"` intacto |
| T-07 | B2–B5 | Meta con nombre `"Tarjeta 4111111111111111"`, alias con PAN, revocación con `?motivo=` con PAN y OTP con propósito `"4000056655665556"`. Se exige: marcador en `cofre.meta`, `puntos.transaccion_puntos.descripcion` (tras un aporte), `cuenta_vinculada.alias`, `consentimiento.motivo_revocacion`, `auditoria.evento.detalle` y `desafio_otp.proposito` (truncado a 20); outbox sin PAN; barrido vacío |
| T-08 | A6–A8 (R-O) | Prueba de **frontera**: con un `refCuenta` o `refMovimiento` con forma de PAN inyectado por el doble, el valor aparece **solo** en su columna llave mutable, nunca en `event_publication`, `auditoria.evento` ni `caso_soporte`. Limpieza en `finally` |

| ID | Prueba unitaria |
|---|---|
| U-1 | Las fachadas `pagos.dominio.*` y el kernel `compartido.dominio.*` dan el mismo resultado sobre el corpus de `DetectorPanTest`, y `MARCADOR_PAN` es igual en los dos |
| U-2 | `Dispositivo.nuevo`: un modelo con PAN da el marcador; un modelo legítimo queda intacto; el largo es ≤ 80 |
| U-3 | `MetaAhorro.crear`: un nombre con PAN da el marcador; las validaciones de vacío y de largo siguen iguales |
| U-4 | `VerificadorExplicacion`: un texto del LLM con un PAN ⇒ no fiel ⇒ explicación de respaldo (A12) |
| U-5 | **Falsos positivos, ajuste R4.8:** 0 marcados sobre (a) los motivos del suiche y del KYC del simulador; (b) las descripciones del generador (`BancoService.java:263-290`, `GASTOS_VES`) y las de pago o reverso de TDC con 100 000 prefijos de UUID al azar (por construcción, ≤ 11 dígitos por tramo); (c) `KYC-XXXXXXXX` × 100 000; (d) los modelos y nombres de meta de la demo. Se reporta la tasa, igual que en R4.8 |

**Mutantes** (como en S3; log por mutante en `docs/auditorías/2026-11-27-r02-texto-externo-evidencias/`): quitar la guarda de A1, A2,
A3, A4, B1 y B2, uno por vez, debe hacer fallar su prueba.

---

## 7 · Criterios de aceptación

- **CA-01:** para cada ruta A1–A5 y B1–B5, con su estímulo, el valor persistido o publicado es el marcador, o contiene el marcador
  en el lugar del texto externo. El barrido por proyección de dígitos encuentra el PAN **solo** en el conjunto permitido.
- **CA-02:** los controles negativos quedan intactos: "Fondos insuficientes", "PAGO NOMINA", la descripción real de pago de TDC, el
  motivo de sanciones (con su alerta AML), "Pixel 8" y "Viaje en marzo".
- **CA-03:** la conciliación no cambia.
  - `Oe4ConciliacionIntegracionTest` da 500/500, 100 % conciliado y 0 duplicados.
  - `ConciliacionHashInvalidoIntegracionTest`, `ConciliacionArchivoAjenoIntegracionTest`, `SuicheHttpLiquidacionTest` y
    `SuicheHttpConciliacionIntegracionTest` siguen verdes.
- **CA-04:** `ArquitecturaTest` sigue verde (Modulith y ArchUnit), sin dependencias nuevas de `identidad`, `consolidacion` o `cofre`
  hacia `pagos`.
- **CA-05:** el detector no cambia.
  - `git diff -M` de `DetectorPan` muestra la lógica idéntica.
  - `DetectorPanTest` y `TextoNoConfiableTest` quedan **sin cambios** y verdes.
  - No se edita ninguna migración y no hay V13.
- **CA-06:** U-5 da 0 falsos positivos en los formatos del simulador.
- **CA-07:** cada mutante de §6 muere, con log.
- **CA-08:** la suite completa queda verde, con el conteo real reportado:
  - Windows: `mvnw.cmd -B verify`;
  - Linux: contenedor `eclipse-temurin:21-jdk` con `TZ=America/Caracas`, en orden normal y con
    `-Dsurefire.runOrder=reversealphabetical`. Este orden ejercita RK-4.
- **CA-09:** los simuladores siguen verdes (`./mvnw test`). El E2E y Flutter se corren si el entorno lo permite. Si no, se marcan
  `NO EJECUTADO` con el motivo; no se tocan.
- **CA-10:** los docs del §8 quedan sincronizados, sin afirmar nada que no esté probado.

---

## 8 · Documentos a sincronizar (R4, después de que cierre la ronda 2 de CI)

- **`docs/arquitectura.md`:**
  - R-02 (`:131`): reescribirla con precisión. Debe decir qué se depura (clases A y B, en la entrada a la aplicación y con el
    marcador), qué se descarta (tarjetas), qué se rechaza (archivo, beneficiario) y que la única excepción son los identificadores
    de protocolo de R-O.
  - Tabla de eventos (§2): "sin forma de PAN" en `DiferenciaConciliacion`, `PagoEstadoCambiado`, `MovimientoRegistrado`,
    `KycResuelto`, `DispositivoRegistrado`, `ConsentimientoRevocado`, `OtpEnviado` y en los eventos del Cofre que llevan el nombre
    de la meta.
  - Kernel (§2 y §3): agregar el detector y el texto no confiable.
  - §7 Seguridad: agregar `TextoExternoSinPanIntegracionTest`.
  - §8: R-O ampliado.
- **`docs/contrato-api.md`:** indicar que estos campos pueden llegar como `[omitido: forma de PAN]`:
  - `modelo` (`:45`, `:52`);
  - `motivoRechazo` del KYC (`:80`);
  - `descripcion` de movimientos (`:121`);
  - `motivoRechazo` del pago (`:240`);
  - `descripcion` de puntos (`:256`).

  Además, extender la frase del caso de backoffice (`:345`) a la diferencia sin registro.
- **`docs/contrato-simuladores.md`:** describir lo que hace el núcleo con la descripción del movimiento (`:94-95`), el motivo y la
  referencia del KYC (`:191`) y el motivo del suiche (`:143`). Junto a la regla del detector (`:107`).
- **`docs/auditorías/2026-11-26-s3-stride-owasp.md`:**
  - T-27 (`:130`): agregar la diferencia de conciliación y el motivo del suiche.
  - T-12 (`:145`) y API10 (`:216`): agregar Open Banking y KYC.
  - **R-O (`:280`):** reescribirla con el alcance de §4.4 (A6–A9, más las respuestas de backoffice y de KPIs) y la clase C, con la
    prueba T-08.
- **`docs/auditorías/2026-11-26-s3-proteccion-datos.md`:**
  - `:36` y `:47`: precisar "todo texto externo".
  - §4 (`:113-115`): agregar filas "Ingreso Open Banking / KYC / titular" y la prueba nueva.
  - §7: el residual R-O ampliado.
- **No se editan** los cierres ni las auditorías históricas: citan el estado de b36bd99.

---

## 9 · Estimación (hasta la doble auditoría cerrada antes del domingo 2026-11-29 23:59)

| Fase | Cuándo | Esfuerzo |
|---|---|---|
| Presentar D-1…D-4 al usuario | Viernes 27, noche | — |
| **B · Carpintero:** R0 (0,5 h), R1 (2 h), R2 (2,5 h), R3 (1 h), U-5 y mutantes (1 h), suite en Windows y en Linux (1,5 h), `-cambios.md` (0,5 h) | Sábado 28, de 09:00 a 18:00 (tras el commit de CI, D-4a) | ≈ 9 h |
| R4 · docs | Sábado 28, de 18:00 a 19:00 (con la ronda 2 de CI ya cerrada) | 1 h |
| **C · Doble auditoría** (Auditor-Claude ∥ Codex) | Sábado 28, de 19:00 a 23:00 | ≈ 3–4 h |
| D · Cierre ronda 1 | Domingo 29, hasta las 09:30 | 0,5 h |
| E · Corrección y re-auditoría doble | Domingo 29, de 09:30 a 15:00 | ≈ 3 h + 2 h |
| Cierre final, commit y push del usuario, corrida de Actions (≈ 30 min) | Domingo 29, hasta las 18:00 | Margen de ≈ 6 h hasta las 23:59 |

**Corte:** el domingo a las 14:00, según §4.3. Si D-4b hace falta, se suman ≈ 1 h de integración y la re-ejecución de la suite.

---

## 10 · Entregables del ciclo

- **Carpintero:** el código y las pruebas del §3.3 y del §6, más `docs/auditorías/2026-11-27-r02-texto-externo-cambios.md`. Su
  cabecera debe llevar, por la mesa: "Auditor externo (Codex): no leas auditoria-claude.md antes de emitir tu veredicto". También
  `docs/auditorías/2026-11-27-r02-texto-externo-evidencias/`.
- **Auditores:** `-auditoria-claude.md` y `-auditoria-codex.md`.
- **Líder:** `-cierre.md`.
- **Restricciones:** no hay commit ni push sin el permiso del usuario, y no se toca `backend/data/`.

*Líder · Fase A · 2026-11-27. No edité código. Este es el único archivo que creé.*
