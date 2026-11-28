# 2026-11-27-r02-texto-externo · Auditoría interna (Auditor-Claude) · Ronda 1

**Tema:** texto externo y del titular sin forma de PAN (C-02, C-08, C-09; Codex H-02) · **Fecha:** 2026-11-28
**Veredicto R-02 (ronda 1):** **APROBADO CON OBSERVACIONES** — 0 CRÍTICO · 0 ALTO · 0 MEDIO · 4 BAJO · 3 INFO.
**Independencia:** no leí ningún informe de Codex de esta ronda (ni de R-02 ni de la ronda 4 de CI). De Codex leí solo las rondas 1 a 3
del paquete CI. No confié en el resumen del Carpintero: todo lo que sigue lo verifiqué en el código o ejecutando.
**Estado del ciclo:** el cambio toca R-02, R-10, conciliación y eventos entre módulos. Por CLAUDE.md §6 no queda `APROBADO` hasta que
cierre la auditoría de Codex sobre el mismo paquete.

---

## 1. Alcance revisado

- **Diff real** (`git diff HEAD`, HEAD `34a940c`, rama `s3-entrega`) de `backend/`, `docs/arquitectura.md`,
  `docs/auditorías/2026-11-26-s3-proteccion-datos.md` y `-s3-stride-owasp.md`: 16 archivos modificados, +331/−267.
- **Archivos nuevos:** `compartido/dominio/DetectorPan.java`, `compartido/dominio/TextoNoConfiable.java`,
  `TextoExternoSinPanIntegracionTest`, `TextoExternoSinPanDominioTest`, `compartido/dominio/TextoExternoFalsosPositivosTest` y
  `pagos/dominio/DetectorPanFachadaTest`.
- **Vecinos abiertos:**
  - los 5 `*/api/Eventos*.java`, para el origen de cada campo `String`;
  - `ServicioBackoffice` (caso por diferencia, `alertaPorKyc`), `OyentesNotificaciones`, `AdaptadoresNotificaciones` y `ServicioPagos.vista`;
  - `SuicheHttp`, `OpenBankingHttp`, `BcvHttp`, `AdaptadoresExternosIdentidad`, `RedactorLlmHttp` y `EmisorTarjetasHttp` (C-14);
  - `ServicioTasas`, `ManejadorErrores`, `ConsolidacionController` (callback OAuth y revocación), `IdentidadController`, `CofreController`,
    `ServicioMovimientosCofre` (origen del aporte), `Usuario.nuevo` y `PersistenciaIdentidadJdbc`;
  - migraciones `V2`, `V3`, `V4`, `V6` y `V7` (largos de columna, `CHECK` y llaves);
  - simuladores `BancoService`, `SuicheService` y `KycService`.
- **Fuera de este paquete** (ignorado por instrucción): `mobile/`, `README.md` y `docs/auditorías/2026-11-27-ui-*`.

## 2. Contexto leído

- `CLAUDE.md` (§0, §4, §6, §7, §8) y `AGENTS.md` (§2 checklist y §3 formato).
- `README.md`, `PRODUCT.md` y `DESIGN.md`: este último no aplica, porque el paquete no toca UI.
- `docs/arquitectura.md` (§2 eventos y kernel, R-02, R-10, R-19, R-23, §7 y §8), `docs/contrato-api.md` y `docs/contrato-simuladores.md`.
- En `docs/auditorías/`:
  - `2026-11-27-r02-texto-externo-plan.md` completo;
  - `-decisiones.md` (R02-01…R02-04, M-01 y M-02);
  - `-cambios.md` completo y sus evidencias (`r0-detector-movido-diff.txt` y `mutantes/`).
- **No consultados:** `Documentos/` y el E-R de Lucid. No cambian el alcance.

## 3. Evidencia ejecutada (resultados reales)

**Snapshot nuevo:** `C:\Users\sebas\AppData\Local\Temp\claude\65e6b03abaaf1487\5fb98da3-281d-4361-9afe-a9c17d62f9da\scratchpad\audit-r02-claude\snap`.
- Es una copia del árbol sin `.git`, `target/`, `data/`, `build/`, `.dart_tool/`, `mobile/` ni `Documentos/`.
- `diff -rq backend/src` contra el worktree no da diferencias, ni al empezar ni al terminar.
- Bases: `git archive 34a940c` en `…\base` y `git archive b36bd99` en `…\b36`. Logs en `…\audit-r02-claude\logs\`.

**Condiciones de la ejecución:**
- No corrí Maven en el repo y no usé los puertos 8080/8090 (las pruebas usan puertos aleatorios y PostgreSQL embebido en el puerto 0).
- No toqué `backend/data` y no dejé contenedores (`docker ps -a`: 0 `audit*` al terminar).
- **Desviación declarada (igual que en la ronda 3 de CI):** dentro del contenedor, `./mvnw -v` no arranca. Por eso usé la distribución
  local de **Maven 3.9.9** (la misma que fija `.mvn/wrapper/maven-wrapper.properties`), montada en solo lectura en `/opt/maven`.
  En Windows sí usé `mvnw.cmd`.

| # | Comando | Resultado real |
|---|---|---|
| E1 | Snapshot · Windows · `cd backend && mvnw.cmd -B verify` | **Tests run: 294, Failures: 0, Errors: 0, Skipped: 1 · BUILD SUCCESS** (1:47 min, rc=0). La omitida es `EvaluacionLlmVivoTest`. `TextoExternoSinPanIntegracionTest` 9/0, `TextoExternoSinPanDominioTest` 3/0, `TextoExternoFalsosPositivosTest` 3/0, `DetectorPanFachadaTest` 2/0, `DetectorPanTest` 10/0, `TextoNoConfiableTest` 9/0, `SinPanIntegracionTest` 21/0, `ArquitecturaTest` 6/0, `Oe4ConciliacionIntegracionTest` 1/0, `ConciliacionHashInvalido…` 5/0, `ConciliacionArchivoAjeno…` 4/0, `SuicheHttpLiquidacionTest` 27/0, `SuicheHttpConciliacion…` 2/0 (`win-verify.log`) |
| E2 | Snapshot · Linux (`eclipse-temurin:21-jdk`, OpenJDK 21.0.13.1, `--user 1000:1000`, `TZ=America/Caracas`, `backend/` en solo lectura copiado a `/tmp/b`) · `mvn -B verify`, orden por defecto | **294/0/0/1 · BUILD SUCCESS** (2:21 min, rc=0); `diff contra /src: 0` (`linux-ambos.log`) |
| E3 | Igual · `mvn -B verify -Dsurefire.runOrder=reversealphabetical` | **294/0/0/1 · BUILD SUCCESS** (1:27 min, rc=0). `TextoExternoSinPanIntegracionTest` corre **antes** que `SinPanIntegracionTest` y que OE4: ejercita RK-4 |
| E4 | Snapshot · `mocks/simuladores` · `mvnw.cmd -B verify` | **31/0/0/0 · BUILD SUCCESS** (8 s, rc=0) (`sim-verify.log`) |
| E5 | R0 byte a byte: `diff` de `b36bd99:pagos/dominio/{DetectorPan,TextoNoConfiable}.java` contra `compartido/dominio/*` | Ver §6.1: solo cambian el `package`, el Javadoc, la visibilidad de `MIN`/`MAX`/`luhn` y la constante nueva `MAX_TEXTO_LIBRE` |
| E6 | Búsqueda de los **14 PAN** de los estímulos (literal y por proyección de dígitos, línea a línea) en la salida completa de E1 y de E2+E3, que incluye los logs de la aplicación | **0** apariciones en las dos plataformas. Los caminos probados no dejan el PAN en los logs |
| E7 | Falsos positivos de `paraEvidencia` (clase entregada, `target/classes`) sobre formatos bancarios venezolanos plausibles, 100 000 por forma, semilla 20261128 (`probe\FP.java`) | Ver H-03 (`falsos-positivos-r02.log`) |
| E8 | 4 mutantes propios de R-02, cada uno en una copia del snapshot (`mutar.py`, `mvnw.cmd -B -o test -Dtest=…`) | Ver §6.7 (`mut-MX1…MX4.log`) |

**NO EJECUTADO**, con su motivo:
- `python scripts/prueba_e2e.py` y `flutter run`: necesitan los servicios en 8080/8090, que la instrucción prohíbe.
- `flutter analyze/test`: el paquete no toca `mobile/`, y la UI es de otro paquete.
- GitHub Actions: depende del push del usuario.
- `./mvnw` dentro del contenedor: lo sustituí por la misma versión de Maven (ver arriba).

## 4. Tabla de hallazgos

| ID | Severidad | Archivo:línea | Regla | Resumen |
|---|---|---|---|---|
| H-01 | BAJO | `pagos/aplicacion/ProcesadorPago.java:151`; `identidad/adaptador/salida/externos/AdaptadoresExternosIdentidad.java:74`; `perfilia/adaptador/salida/externos/RedactorLlmHttp.java:52`; `consolidacion/adaptador/salida/externos/BcvHttp.java:53` → `consolidacion/aplicacion/ServicioTasas.java:64`, `:86`, `:103`; `compartido/web/ManejadorErrores.java:68` | R-02 (logs), PCI (precedente C-14) | Rutas de texto externo hacia los **logs** que el inventario del plan no cubre. Ningún oráculo barre los logs: el mutante MX4 sobrevive. Preexistente |
| H-02 | BAJO | `docs/auditorías/2026-11-26-s3-stride-owasp.md` (fila R-O); `-r02-texto-externo-cambios.md:219-221`; `pagos/aplicacion/ServicioPagos.java:161`; `CasosDeUsoPagos.java:55` | AGENTS §2.H | El R-O ampliado dice que las respuestas devuelven "la referencia del suiche", pero `POST/GET /pagos-tdc` devuelven además `codigoAutorizacion` (otra llave de R-O). T-08 no fija la respuesta |
| H-03 | BAJO | `consolidacion/aplicacion/ServicioSincronizacion.java:115-118`; `ServicioConsolidado.java:57`; `TextoExternoFalsosPositivosTest` | R-02 / disponibilidad (R-M, RK-1) | Una descripción o un alias con una cuenta de **20 dígitos** queda reemplazado entero por el marcador: **95,5 %** contigua y **68,2 %** con guiones. U-5 no mide esa forma y la documentación no declara la tasa |
| H-04 | BAJO | `docs/contrato-api.md:45`, `:52`, `:80`, `:121`, `:240`, `:256`; `docs/contrato-simuladores.md:94-95`, `:143`, `:191` | CLAUDE.md §0.7, M-01 | Siguen pendientes las notas semánticas del contrato ("puede llegar como `[omitido: forma de PAN]`"). M-01 las programa para la Fase E |
| H-05 | INFO | `backoffice/aplicacion/ServicioBackoffice.java:113` | RK-2 | La alerta AML-04 depende del texto del motivo. Lo confirmo: T-05b cubre el motivo real. Queda declarado para la Sesión 4 |
| H-06 | INFO | — | — | Rutas **revisadas y descartadas** como fuga: no requieren cambio (§6.2) |
| H-07 | INFO | — | — | Confirmaciones: R0 idéntico byte a byte, Modulith y ArchUnit, OE4, R-10, records, oráculos y mutantes (§6) |

## 5. Detalle por hallazgo

### H-01 · BAJO · Texto externo hacia los logs, fuera del inventario del plan (preexistente)

**Evidencia** (verificada en el código):

1. **Estado de la consulta al suiche.** `ProcesadorPago.java:151`:
   `default -> log.warn("Estado desconocido del suiche para el pago {}: {}", p.idPago(), op.estado())`.
   - `op.estado()` es texto del suiche (la consulta por timeout) y se escribe **crudo** en el log.
2. **Cuerpo de respuestas de error en el mensaje de la excepción.** El proyecto mismo documenta en `EmisorTarjetasHttp.java:25-27`
   (C-14) que `RestClient` pone el **cuerpo** de la respuesta en el mensaje de la excepción. Aun así, tres adaptadores registran
   `e.getMessage()` de un `RestClientException`:
   - SMS: `AdaptadoresExternosIdentidad.java:74`;
   - LLM: `RedactorLlmHttp.java:52`;
   - BCV: `BcvHttp.java:53` relanza el `HttpClientErrorException` que no es 404, y `tasas()` no captura nada. `ServicioTasas.java:64`,
     `:86` y `:103` registran después `e.getMessage()`.
3. **Detalle de la base de datos.** `ManejadorErrores.java:68` registra `getMostSpecificCause().getMessage()` de una violación de
   integridad.
   - PgJDBC incluye por defecto el `Detail: Key (col)=(valor)`.
   - La única llave `UNIQUE` sin `ON CONFLICT` que guarda un valor externo es `pago_tdc.referencia_suiche` (R-O). Dos pagos con la misma
     referencia con forma de PAN la escribirían en el log.
   - Es teórico: el simulador no repite referencias.

**Cobertura de las pruebas.** Ninguno de los dos oráculos (`celdasConDigitos`, `barridoDeForma`) mira los logs. Lo comprobé con el
**mutante MX4**: agregué en la rama de rechazo `log.warn("…: {}", r.motivo())`. T-02 **pasa** (1/0/0/0) y el log contiene
`Rechazo tarjeta ####-####-####-####` (`mut-MX4.log`). En los caminos del plan la situación es buena: E6 da 0 apariciones de los 14 PAN
en la salida de la suite completa, en Windows y en Linux.

**Por qué BAJO:**
- Es preexistente y fuera del objetivo del plan (§1: tablas, outbox y casos).
- Afecta solo a los logs, nunca a un ledger.
- Los emisores de estos textos (BCV, SMS, LLM y el estado del suiche) no tienen motivo para enviar un PAN.
- Aun así, la instrucción de esta auditoría incluye los logs, y el precedente C-14 ya trató esta misma clase para el emisor.

**Recomendación** (una de las dos):
- **(a) Corregir.** Aplicar el patrón de C-14: texto propio con el código HTTP, sin `e.getMessage()` de un `RestClientResponseException`,
  y `TextoNoConfiable.sinPan(op.estado())` en `:151`. Son 4 o 5 líneas.
- **(b) Declarar.** Registrarlo en R-O o R8 como residual de logs.

**Test sugerido:** en T-02, con `OutputCaptureExtension` de Spring Boot, exigir que la salida capturada no contenga los dígitos de
`PAN_T02_MOTIVO`. Así MX4 muere. Añadir una prueba con `estado` forzado en el `SuicheFalso` para `:151`.

### H-02 · BAJO · El R-O ampliado omite que `codigoAutorizacion` también sale en la respuesta

**Evidencia:**
- `ServicioPagos.java:161` construye `VistaPago(…, p.referenciaSuiche(), p.codigoAutorizacion(), …)`.
- El campo está en el contrato (`contrato-api.md:239`, `"codigoAutorizacion": "AUT..."`), así que `POST/GET /pagos-tdc` devuelven la
  llave tal cual.
- Los textos nuevos dicen otra cosa:
  - fila R-O de `stride-owasp.md`: "También las respuestas … devuelven la referencia del suiche";
  - `-cambios.md:219-221`: "… devuelven la referencia del suiche".
- `arquitectura.md` §8 ("las respuestas … conservan el valor que entrega el banco o el suiche") es ambiguo pero admisible.
- T-08 fija la frontera solo en la BD; la respuesta no se comprueba.

**Por qué BAJO:** el valor ya está aceptado como R-O (R02-03) y la respuesta es al propio titular. El problema es la precisión del
residual documentado, no una fuga nueva.

**Recomendación:** nombrar `codigoAutorizacion` junto a `referenciaSuiche` en la fila R-O, en `-cambios.md` §7 y en
`proteccion-datos.md` §7.

**Test sugerido:** en T-08, tras el pago, `GET /pagos-tdc/{id}`. `codigoAutorizacion` debe ser el PAN de prueba (frontera R-O
explícita) y `motivoRechazo`/`mensaje` no deben contener sus dígitos.

### H-03 · BAJO · Falsos positivos con cuentas de 20 dígitos en descripciones y alias, sin medir ni declarar

**Evidencia (E7, `falsos-positivos-r02.log`, 100 000 por forma):**

| Forma | Reemplazadas por el marcador |
|---|---|
| `TRANSFERENCIA A <cuenta de 20 dígitos contigua>` (códigos de banco reales `0102`…`0191`) | **95 540 (95,54 %)** |
| `TRANSF RECIBIDA DE ####-####-##-##########` | **68 204 (68,20 %)** |
| Alias `Cuenta <20 dígitos>` | **95 602 (95,60 %)** |
| Pago móvil (teléfono + cédula, teléfono + ref. de 12), ref. de 8-12, ref. + fecha, lote/terminal/ref., monto es-VE + ref., cuenta enmascarada `****1234` | **0** |

**Alcance:**
- Lo verifiqué con grep: la descripción del movimiento no alimenta ninguna regla del Cofre ni de PerfilIA. Solo la usan la fila, el
  evento, la notificación y la API.
- **No hay efecto en el dinero.** El movimiento se registra y las reglas reaccionan igual (T-04 lo comprueba con dos movimientos).
- Sí hay un efecto real en la experiencia: en un banco real, las descripciones de transferencias suelen llevar la cuenta.

**Qué falta:**
- U-5 mide **solo** los formatos del simulador; el punto 5 del encargo pide también cuentas de 20 dígitos.
- RK-1 lo declara "cosmético", sin la tasa.
- R-M mide el 92,7 % solo sobre las llaves de protocolo, no sobre la descripción ni el alias.

**Recomendación:**
- Agregar la medición a `TextoExternoFalsosPositivosTest`, con la tasa impresa y una aserción de "residual existe", como C-13.
- Declarar la tasa en R-M o R8 y en la nota de contrato (H-04).
- Para la Sesión 4: enmascarar solo el tramo, lo que exige que `DetectorPan` devuelva posiciones (plan §3.3).

**Test sugerido:** `residualRmUnaDescripcionConCuentaDe20DigitosQuedaConElMarcador`, con una semilla fija y la tasa impresa.

### H-04 · BAJO · Notas semánticas del contrato pendientes (M-01)

**Evidencia:** `grep "omitido" docs/contrato-*.md` solo encuentra `contrato-api.md:345`, que ya existía (archivo de liquidación). Siguen
sin nota los campos `modelo`, `motivoRechazo` (KYC y pago), `descripcion` (movimientos y puntos) y `nombre` de la meta, y los puntos del
simulador (`contrato-simuladores.md:94-95`, `:143`, `:191`). La forma del contrato no cambia, y `FakeApi` no necesita paridad porque
nunca emite un PAN.

**Por qué BAJO y no MEDIO:**
- Tiene un plan de cierre explícito: M-01 ("se hacen en la Fase E junto con lo que pidan los auditores").
- `-cambios.md` §2 lo declara con transparencia.
- Es **condición de cierre**: CLAUDE.md §6 pide los contratos sincronizados para dar el ciclo por terminado.

**Recomendación:** aplicar las notas del plan §8 en la Fase E, con la tasa de H-03.

### H-05 · INFO · RK-2 confirmado

- `alertaPorKyc` busca `"sancion"` en el motivo (`ServicioBackoffice.java:113`). Un motivo con forma de PAN **y** con "sanción" pierde
  la alerta.
- T-05b comprueba que el motivo real ("Coincidencia en listas de sanciones") se conserva y crea `AML-04-LISTAS`.
- La mejora para la Sesión 4 (usar `coincideListaSanciones` del resultado) es correcta y está declarada.

### H-06 · INFO · Rutas de texto libre buscadas fuera del plan y descartadas (verificado en el código)

| Ruta | Por qué no fuga |
|---|---|
| `AporteDto.origen` → `cofre.aporte`, `auditoria.evento`, `AporteRegistrado` | `ServicioMovimientosCofre.java:64-66` solo admite `manual` y `cuota_del_dia`, y `V6:68` tiene un `CHECK` |
| Callback OAuth `error` / `code` / `state` | `ServicioConsentimientos.java:111-115`: no se guarda ni se audita el texto. El mensaje HTML es propio y va escapado |
| `RevocarDto.motivo` del dispositivo | `ServicioDispositivos.java:61` publica `m.codigo()` (enumerado), y `V2:49` tiene un `CHECK` |
| `objetivoPrincipal` y `toleranciaRiesgo` (PerfilIA) | `ClasificadorPerfil.java:24-27` los limita a listas cerradas |
| Correo y teléfono del registro | Se guardan cifrados con un índice ciego (`PersistenciaIdentidadJdbc.java:47-48`) y no van a eventos |
| Nombres y apellidos del titular | Están en una fila mutable propia (PII del titular) y no van a eventos ni ledgers (`UsuarioRegistrado` solo lleva el id y la fecha). Es la misma clase que el alias, pero sin reenvío: es un residual menor, no lo registro como hallazgo |
| Login del backoffice (`correoCorporativo`) | No se audita el correo intentado; solo `LOGIN_BACKOFFICE` con el id del operador (`ServicioBackoffice.java:66`) |
| `naturaleza` del movimiento | `V3:95` tiene `CHECK IN ('credito','debito')`, y el INSERT va antes del evento |
| `nombreArchivo` en el log de cuarentena | Ya se depura (`ServicioConciliacion.java:192-198`, E-11) |
| `codigoRespuesta` del suiche | `mensaje_suiche.codigo_respuesta VARCHAR(10)`, menos de 13 dígitos (plan A10) |
| `DiferenciaConciliacion`: rama "registro sin pago" | `sinPan` envuelve toda la expresión (`ServicioConciliacion.java:123-124`). Con `SuicheHttp` es inalcanzable (E-15 rechaza el archivo) |

### H-07 · INFO · Confirmaciones

Ver §6.

## 6. Verificación de los 8 puntos del encargo

### 6.1 R0: detector movido sin cambio de lógica, fachadas y límites

- **Diferencia contra `b36bd99`** (E5):
  - `DetectorPan`: el `package`; un párrafo de Javadoc; `MIN`/`MAX`, de `static final int` a `public static final int` con Javadoc; y
    `luhn`, de `static` a `public static`. Ninguna línea de lógica cambia.
  - `TextoNoConfiable`: el `package`, un párrafo de Javadoc y la constante nueva `MAX_TEXTO_LIBRE = 200`. Los cuerpos de `paraEvidencia`,
    `sinPan` y `acotar` y el patrón `NO_IMPRIMIBLES` son idénticos.
  - `pagos/dominio/DetectorPan.java` en HEAD es igual a `b36bd99` (`cmp`).
- **Fachadas:**
  - son `final` y delegan, con las mismas firmas públicas y de paquete del original (`contienePan`, `luhn`, `MIN`, `MAX`, `paraEvidencia`,
    `sinPan`, `acotar`, `MAX_NOMBRE_ARCHIVO`, `MAX_HASH`, `MARCADOR_PAN`) más `MAX_TEXTO_LIBRE`;
  - `DetectorPanTest` y `TextoNoConfiableTest` no cambian (no están en `git diff`) y siguen verdes contra la fachada, que delega en el
    kernel: así prueban la heurística movida.
- **Límites:**
  - `identidad`, `consolidacion` y `cofre` importan solo `compartido.dominio.TextoNoConfiable` (grep de imports); `pagos` sigue con sus
    fachadas;
  - `compartido` es `Type.OPEN` (`package-info.java:8`) y el detector solo usa `java.util.regex`;
  - `ArquitecturaTest` 6/0 en las tres corridas.

### 6.2 Inventario de rutas: el PAN no llega y lo legítimo pasa

| Ruta del plan | Guarda (archivo:línea) | Destinos comprobados (prueba) | Lo legítimo |
|---|---|---|---|
| A1 Referencia en `DiferenciaConciliacion` y el caso | `ServicioConciliacion.java:123-124` (`sinPan`) | Outbox = marcador; **un** caso con `ref. suiche [omitido…]`; resultado `falta_suiche` y `CAPTURADO → CON_DIFERENCIA → REVERSADO`; el PAN **solo** en `pago_tdc.referencia_suiche` por los dos oráculos (T-01 `:273-323`) | OE4 500/500 |
| A2 Motivo del suiche (autorización, captura y 4xx) | `ProcesadorPago.java:219-221`. Cubre el `mensaje` del 4xx de `SuicheHttp.java:292-298`, porque la guarda está en la aplicación | Fila, `PagoEstadoCambiado`, notificación y `GET /pagos-tdc[/id]` (T-02); captura con el prefijo propio (T-03) | `Fondos insuficientes` intacto |
| A3 Descripción del movimiento | `ServicioSincronizacion.java:95`, `:115-118`; `refMovimiento` intacto | Fila, `MovimientoRegistrado`, notificación y API (T-04) | `PAGO TDC *1234 AHORRA+ REF 18464838-956`, que es la forma real de `BancoService.java:116` y `:315` |
| A4/A5 Motivo y referencia del KYC | `ServicioKyc.java:83-84` | Fila, `KycResuelto`, notificación y respuesta (T-05) | Motivo de sanciones y su alerta (T-05b) |
| B1 Modelo del dispositivo | `Dispositivo.java:57-60` (fábrica: registro y login con un equipo nuevo) | Fila (3 equipos), `DispositivoRegistrado` y notificación (T-06) | `Pixel 8` |
| B2 Nombre de la meta | `MetaAhorro.java:36-39`, después de la validación | `cofre.meta_ahorro`, `AporteRegistrado` y **`puntos.transaccion_puntos.descripcion`** (append-only) (T-07) | `TextoExternoSinPanDominioTest` |
| B3 Alias | `ServicioConsolidado.java:57-58` | `cuenta_vinculada.alias_usuario` (T-07) | `Mi cuenta nómina` |
| B4 Motivo de revocación | `ServicioConsentimientos.java:156-157` | Fila, **`auditoria.evento`** y `ConsentimientoRevocado` (T-07) | Por defecto, `revocado_por_usuario` |
| B5 Propósito del OTP | `ServicioAcceso.java:141-147` | Fila, **`auditoria.evento`**, `OtpEnviado` y notificación con el mismo valor de 20 caracteres (T-07) | `general` |

- **Largos frente al esquema:** los máximos coinciden con las columnas. `motivo_revocacion` y `motivo_rechazo` son `TEXT`; la
  descripción, `VARCHAR(200)`; `ref_proveedor_kyc` y `modelo`, 80; `nombre`, 60; el alias, 40; `proposito`, 20. La descripción de
  puntos (`VARCHAR(200)`) admite `Aporte de $3,00 a «[omitido: forma de PAN]»`.
- **Rutas no cubiertas por el plan:** solo encontré las de los logs (H-01). El resto lo descarté en H-06.

### 6.3 Conciliación y OE4 intactas

- **El emparejamiento sigue con la referencia cruda:**
  - `pagosPorReferencias(archivo.registros()…referenciaSuiche)` (`:92`);
  - `PagoAConciliar(…, p.referenciaSuiche(), …)` (`:98`);
  - `Conciliador.conciliar` (`:102`).
- `sinPan` solo se aplica **después**, al construir el evento (`:123`).
- **¿Dónde se guarda la referencia cruda?** **Solo** en `pagos.pago_tdc.referencia_suiche`, una fila mutable (R-O).
  - `registro_liquidacion.referencia_suiche` viene del archivo, y E-15 rechaza ahí la forma de PAN (`SuicheHttp.java:249-250`).
  - `resultado_conciliacion` no tiene columnas de referencia (`V4:120-131`).
  - El historial y la auditoría usan `sinPan` (`ProcesadorPago.java:188`).
  - El oráculo de dígitos de T-01 lo confirma: el conjunto de celdas nuevas es exactamente `{pago_tdc.referencia_suiche}`.
- **Regresión de OE4:** `Oe4ConciliacionIntegracionTest` 1/0 y las 4 clases de conciliación verdes en las tres corridas.

### 6.4 R-10, migraciones, contratos y records

- `git status` y `git diff` sobre `backend/src/main/resources` no muestran cambios; la última migración sigue siendo `V12` (no hay V13).
- La depuración ocurre **antes** de escribir, así que `puntos.transaccion_puntos`, `auditoria.evento` e `historial_estado_pago` reciben
  ya el marcador.
- Los `*/api/Eventos*.java` no tienen diff: la forma de los records no cambia y los eventos en vuelo se siguen deserializando.
- `contrato-api.md` y `contrato-simuladores.md` no tienen diff. Ver H-04.

### 6.5 Falsos positivos

- **Simulador:** U-5 da **0** en 53 textos fijos y en 4 formas × 100 000. Lo verifiqué contra el código: los formatos citados
  (`BancoService.java:116`, `:315`, `:263-290`; `KycService.java:41`; `SuicheService.java:91-99`) son reales.
- **Cuentas de 20 dígitos:** ver H-03.
- **Llaves con cuentas reales** (R-M): se conservan crudas por R-O, así que no pierden datos.

### 6.6 Documentación de los residuales

- **R-O ampliado:**
  - `arquitectura.md` R-02 ("Única excepción…") y §8 son correctos y están justificados: idempotencia R-15, llamadas al banco y al
    suiche, y R-M en el 92,7 %;
  - el R8 (`stride-owasp.md`, fila R-O; `proteccion-datos.md` §7) cita R02-03 y T-08;
  - la única imprecisión es H-02.
- **C-12 y C-13:**
  - `arquitectura.md` §8 los declara con un ejemplo (`Ref 0094111 1111 1111 1111`);
  - `proteccion-datos.md` da la medición de C-13 (20 000/20 000, que reproduce el log de E1);
  - `TextoExternoFalsosPositivosTest:87-129` los fija como `isFalse()` con controles positivos, sin tocar `DetectorPanTest` (CA-05).
- **Clase C** (texto de operadores): está declarada en R-O y en §8.

### 6.7 Pruebas: significativas, con oráculo independiente y mutantes reproducidos

- **Oráculo independiente.** `celdasConDigitos` (`TextoExternoSinPanIntegracionTest.java:109-122`) no usa `DetectorPan`: proyecta los
  dígitos con `regexp_replace` sobre todas las columnas de texto y JSON (más de 80, con precondición) y exige el conjunto **exacto** de
  celdas nuevas.
  - Los 14 PAN son distintos, con el Luhn propio y vistos por los dos detectores (`:253-262`).
  - Los ganchos se reinician en `finally`, y la limpieza se verifica fuera del `finally` (`exigirLimpio`).
- **Mutantes propios.** Los elegí a propósito **distintos** de los 10 del Carpintero (que quitan la guarda): ahora la fila y el
  evento quedan bien y la fuga va a un destino que solo los oráculos ven.

| Mutante | Cambio (copia del snapshot) | Esperado | Resultado real |
|---|---|---|---|
| **MX1** | `ServicioKyc`: la auditoría `KYC_*` agrega `"motivo", r.motivo()` **crudo**. La fila, el evento y la respuesta siguen depurados | Solo el oráculo puede verlo | **Muere**: T-05 `:455 → exigirSoloPermitidas:166 [oráculo de dígitos]`, con `auditoria.evento.detalle → {"motivo": "Documento #### … ilegible", …}` inesperado |
| **MX2** | `ServicioConciliacion`: la auditoría `CONCILIACION_DIFERENCIA` agrega la referencia cruda. El evento y el caso siguen depurados | Solo el oráculo | **Muere**: T-01 `:312`, conjunto real `{auditoria.evento.detalle, pago_tdc.referencia_suiche}` frente al permitido `{pago_tdc…}` |
| **MX3** | `ServicioSincronizacion`: la fila queda depurada, pero `MovimientoRegistrado` usa `externo.descripcion()` | Falla el evento | **Muere**: T-04 `:410` |
| **MX4** | `ProcesadorPago`: `log.warn` con el motivo crudo | Mide la cobertura de los logs | **Sobrevive** (1/0/0/0); el log contiene el PAN. Ver H-01 |

- **Reproducción** (generador en `…\audit-r02-claude\mutar.py`): `python -I mutar.py MX1 MX2 MX3 MX4`, con la salida en `logs\mut-MX*.log`.
- **Mutantes del Carpintero:** sus registros (`mutantes/M-*.txt`) son coherentes con su generador; no los repetí uno por uno.

### 6.8 Notas de contrato (M-01)

Siguen pendientes. Ver H-04.

## 7. Lo que está bien

- **Diseño.** La guarda va en la entrada a la aplicación o en la fábrica de dominio. Así la fila, el evento, la notificación y la
  respuesta reciben el **mismo** valor. Las pruebas con dobles la ejercitan (los dobles saltan `SuicheHttp` y la guarda sigue actuando).
- **Kernel.** Mover el detector al kernel con fachadas evita el ciclo `pagos ↔ identidad/consolidacion`. Además, mantiene válidas las
  citas `archivo:línea` del R8.
- **B5.** Elimina una inconsistencia previa: la auditoría y el evento llevaban el propósito entero, mientras la fila lo cortaba a 20.
- **Cota de 200.** Acotar a 200 elimina además el riesgo de que un texto enorme rompa `notificacion.mensaje VARCHAR(500)`.
- **Evidencia.** La del paquete coincide con mi ejecución: 294/0/0/1 en las tres corridas, 31/0 en los simuladores, R0 idéntico y la
  medición de C-13.

## 8. Condiciones para aprobar sin observaciones

1. **H-04:** aplicar las notas semánticas del contrato (M-01) en la Fase E. Es condición de **cierre** del ciclo.
2. **H-01:** corregir los 5 sitios de log (patrón C-14 y `sinPan`) con una prueba de salida capturada, o declararlo como residual en R8.
3. **H-02:** nombrar `codigoAutorizacion` en el R-O de las respuestas y, si se puede, fijar la respuesta en T-08.
4. **H-03:** medir y declarar la tasa con cuentas de 20 dígitos en descripciones y alias.

Ninguna bloquea. Falta la auditoría de Codex del mismo paquete (CLAUDE.md §6).

*Auditor-Claude · R-02 ronda 1 · 2026-11-28. Solo creé este archivo y la sección "Ronda 4" de `2026-11-27-ci-auditoria-claude.md`. No
edité código.*

---
---

# Ronda 2 (Fase E) · Auditoría interna (Auditor-Claude)

**Fecha:** 2026-11-28 · **Copia:** `C:\dev\Fintech`, rama `s3-entrega`, HEAD `34a940c` + diff sin commit.
**Veredicto R-02 (ronda 2):** **APROBADO CON OBSERVACIONES, condicionado.** 0 CRÍTICO · 0 ALTO · **2 MEDIO** con plan de cierre (H2-01,
H2-02) · 3 BAJO · 2 INFO. Por AGENTS §3, un MEDIO con plan de cierre no hace RECHAZADO, pero el ciclo no puede quedar `APROBADO`
hasta que H2-01 y H2-02 tengan fix verificado o aceptación escrita del usuario.
**Independencia:** no leí ninguna "Ronda 2" de Codex. De `-auditoria-codex.md` leí solo la ronda 1, ya consolidada en el cierre
(comprobé antes por sus encabezados que no tiene otra sección). No confié en `-cambios.md` §9: lo verifiqué en el código, con mi propio
diff y ejecutando.
**Estado del ciclo:** sigue `EN_DOBLE_AUDITORIA`. El cambio toca R-02, R-10, eventos entre módulos y un control AML. Por CLAUDE.md §6
no queda `APROBADO` sin la ronda 2 de Codex.

## R2.1 Alcance y contexto leído

- **Paso 0:**
  - `CLAUDE.md` y `AGENTS.md` (§2 y §3);
  - `docs/arquitectura.md` (tabla de eventos, R-02 `:131`, §8), `docs/contrato-api.md` y `docs/contrato-simuladores.md` (diff contra HEAD);
  - del paquete: plan, decisiones, `-cambios.md` (§9 completa), mi ronda 1, la ronda 1 de Codex y el cierre (E-1…E-9, §3, §5);
  - los R8 tocados (`2026-11-26-s3-stride-owasp.md`, filas R-O, R-M, X-08 y T-27; `2026-11-26-s3-proteccion-datos.md`).
- **Diff de la ronda 2, independiente del del Carpintero:** `diff -ruN` de **mi** snapshot de la ronda 1
  (`…\scratchpad\audit-r02-claude\snap\backend\src`) contra el worktree actual (`logs\diff-main-r1-vs-r2.txt`).
  - Cambian 17 archivos de `main` y 4 de `test`, y hay 7 archivos de prueba nuevos. Es el mismo conjunto que declara §9.3.
  - **No cambian:** `DetectorPan`/`TextoNoConfiable` (kernel y fachadas de `pagos.dominio`), `DetectorPanTest`, `TextoNoConfiableTest`,
    `SinPanIntegracionTest`, `ServicioConciliacion`, `Conciliador`, `SuicheHttp` ni las migraciones.
- **Vecinos abiertos:**
  - eventos y SQL: `EventosCofre`, `EventosIdentidad`, `PersistenciaCofreJdbc` (todos los `SELECT`/`INSERT`/`UPDATE` de
    `cofre.meta_ahorro`), `PersistenciaPuntosJdbc` (la única inserción en el ledger), `PersistenciaPagosJdbc:160-166` y
    `PersistenciaKpisJdbc:42` (`codigo_respuesta`), y V2/V4/V7 (largos, `UNIQUE` de `referencia_suiche`);
  - consumidores de eventos y flujo de pagos: `OyentesPuntos`, `OyentesNotificaciones`, `ServicioMovimientosCofre`,
    `ProcesadorPago` completo (`autorizar`, `capturar`, `verificar`, `transicion`) y `ServicioConciliacion.resolverEnVerificacion`;
  - adaptadores: `OpenBankingHttp.llamar`, `SuicheHttp` (`consultar`, `enviar` y `motivo`);
  - el resto: `BaseDatosEmbebidaConfig`, `docker-compose.yml`, `IdentidadController.RegistroDto` (sin `@Size`), `Moneda.de` y los
    **35** `log.*` de `main` (los 33 de la ronda 1, más 2 por el `catch` que se partió en SMS y LLM);
  - simulador `KycService.java:41-50`.

## R2.2 Evidencia ejecutada (resultados reales)

**Snapshot nuevo:** `C:\Users\sebas\AppData\Local\Temp\claude\65e6b03abaaf1487\5fb98da3-281d-4361-9afe-a9c17d62f9da\scratchpad\audit-r02-claude-r2\snap`.
- Copia de `backend/` y `mocks/` sin `target/`, `data/`, `build/`, `.dart_tool/` ni `.git`.
- `diff -rq` de `backend/src` y `mocks/simuladores/src` contra el worktree: **0 diferencias al empezar y al terminar**.
- Logs en `…\audit-r02-claude-r2\logs\`.

**Condiciones de la ejecución:**
- No corrí Maven en el repo y no usé los puertos 8080/8090 (puertos aleatorios y PostgreSQL embebido en el puerto 0).
- No toqué `backend/data`. Al terminar no quedó ningún contenedor `audit-r02*`.
- **Desviación declarada (la misma de la ronda 1):** dentro del contenedor `./mvnw -v` no arranca, así que usé Maven **3.9.9** local
  (la versión del wrapper), montado en solo lectura. En Windows usé `mvnw.cmd`.

| # | Comando | Resultado real |
|---|---|---|
| E1 | Windows · `cd snap\backend && mvnw.cmd -B verify` | **Tests run: 310, Failures: 0, Errors: 0, Skipped: 1 · BUILD SUCCESS** (1:31 min, rc=0). La omitida es `EvaluacionLlmVivoTest`. `ArquitecturaTest` 6/0, `Oe4ConciliacionIntegracionTest` 1/0, `ConciliacionHashInvalido…` 5/0, `ConciliacionArchivoAjeno…` 4/0, `SuicheHttpLiquidacionTest` 27/0, `SuicheHttpConciliacion…` 2/0, `SinPanIntegracionTest` 21/0, `DetectorPanTest` 10/0, `TextoNoConfiableTest` 9/0, `TextoExternoSinPanIntegracionTest` 14/0, `TextoExternoSinPanDominioTest` 6/0, `TextoExternoFalsosPositivosTest` 4/0, `ManejadorErroresSinPanEnLogTest` 2/0, `RedactorLlmHttpSinPanEnLogTest` 1/0, `EnvioSmsHttpSinPanEnLogTest` 1/0, `BcvHttpSinPanTest` 2/0, `ServicioPuntosDescripcionDepuradaTest` 1/0, `CofreProtectorIntegracionTest` 6/0 (`win-verify.log`) |
| E2 | Linux (`eclipse-temurin:21-jdk`, OpenJDK 21.0.13.1, `--user 1000:1000`, `TZ=America/Caracas`; `snap/backend` en solo lectura, copiado a `/tmp/b`; `diff contra /src: 0`) · `mvn -B verify` | **310/0/0/1 · BUILD SUCCESS** (2:30 min, rc=0) (`linux-verify.log`) |
| E3 | Igual · `mvn -B verify -Dsurefire.runOrder=reversealphabetical` | **310/0/0/1 · BUILD SUCCESS** (2:09 min, rc=0). `TextoExternoSinPanIntegracionTest` corre **antes** que `SinPanIntegracionTest` y que OE4 (`linux-reverso.log`) |
| E4 | `snap\mocks\simuladores` · `mvnw.cmd -B -o verify` | **31/0/0/0 · BUILD SUCCESS** (rc=0). `git diff HEAD -- mocks/` vacío (`sim-verify.log`) |
| E5 | Barrido propio de la salida completa (`barrer.py`). Extrae de las 7 clases de prueba de R-02 todo literal de 13 a 19 dígitos que pase Luhn (**25 PAN**) y busca su proyección de dígitos línea a línea | **0** apariciones en E1 (857 líneas), E2 (2 136) y E3 (2 143) |
| E6 | Mediciones (salida de E1, igual en E2/E3) | `RESIDUAL_RM_20 semilla=20261130 n=100000 contigua=95667 (95.67%) guiones_4-4-2-10=68217 (68.22%) alias=95598 (95.60%)`; `TASA_FALSOS_POSITIVOS_R02 … fijos=0/63 …=0`; `RESIDUAL_C13` 20 000/20 000; `REF-16dig=1306 (65.30%)`, `referencias_simulador_suiche=0/219000`. Coinciden con §9.7 y con mi medición de la ronda 1 (95,54 / 68,20 / 95,60 %) |
| E7 | 7 mutantes propios + 1 sonda, cada uno en una copia del snapshot (`mutar2.py`, `mvnw.cmd -B -o test -Dtest=…`) | Ver R2.5 (`mut-*.log`, `mutantes-resumen.txt`) |
| E8 | Criterios estáticos: `git status`/`git diff HEAD` y `diff -rq` contra mi snapshot de la ronda 1 | Ver R2.4 (punto E-9) |

**NO EJECUTADO**, con su motivo:
- `python scripts/prueba_e2e.py` y `flutter run`: necesitan los servicios en 8080/8090, que la instrucción prohíbe.
- `flutter analyze/test`: el paquete no toca `mobile/`, y otro agente lo edita en paralelo.
- GitHub Actions y ZAP: dependen del push del usuario.
- `./mvnw` dentro del contenedor: lo sustituí por la misma versión de Maven.

## R2.3 Tabla de hallazgos (ronda 2)

Rutas Java bajo `backend/src/main/java/ve/impulsatech/ahorramas/`.

| ID | Severidad | Archivo:línea | Regla | Resumen |
|---|---|---|---|---|
| **H2-01** | **MEDIO** | `pagos/aplicacion/ServicioConciliacion.java:259`, `:269`; `compartido/infraestructura/BaseDatosEmbebidaConfig.java:30-32`; `docs/arquitectura.md:131` | R-02 (logs), X-03/E-3, precedente C-14 | E-3 no cierra el `Detail` de PostgreSQL. La **sonda SONDA-RK5** pone una referencia del suiche con forma de PAN **repetida** en la verificación del worker, y deja el PAN en el log por dos vías: el WARN de `:259` y el log del servidor que el PostgreSQL embebido reenvía al log de la aplicación (`DETALLE:`). La segunda anula también E-3.4 en el perfil local. `arquitectura.md` da la clase por cerrada |
| **H2-02** | **MEDIO** | `backoffice/adaptador/entrada/eventos/OyentesBackoffice.java:42` | E-2 (cierre §4, E-2.2), AML-04 | Falta la prueba de una rama de la regla: un KYC **aprobado** con `coincideListaSanciones = true` crea la alerta (comportamiento nuevo), pero ninguna prueba lo ejercita. **MX5 sobrevive** (14/0) |
| H2-03 | BAJO | `pagos/adaptador/salida/persistencia/PersistenciaPagosJdbc.java:165`; `pagos/aplicacion/ProcesadorPago.java:86`, `:108`, `:129`, `:163` | R-02, R-10 (RK-R2-1) | `mensaje_suiche.codigo_respuesta` (append-only) guarda hasta 10 caracteres del estado o del código del suiche sin depurar. **No es un PAN** (10 < 13), pero sí pueden ser los 10 primeros dígitos de uno. No está declarado en R8 |
| H2-04 | BAJO | `identidad/dominio/Usuario.java:107-114`; `docs/contrato-api.md:56-57` | Contrato §1.1 (RK-R2-2) | Un nombre de más de 60 caracteres se recorta en silencio y así va al KYC. Está documentado, y el 409 de antes era un accidente de la BD. Es aceptable, aunque sería mejor un `400 VALIDACION`, como en `MetaAhorro.crear` |
| H2-05 | BAJO | `docs/contrato-api.md:95`; `docs/contrato-simuladores.md:210-211`, frente a `backoffice/aplicacion/ServicioBackoffice.java:118` | CLAUDE.md §0.7 (E-7) | Las notas de contrato dicen que la alerta AML-04 "no depende del texto" o que el texto "solo cuenta para un evento viejo". Pero el código también alerta por el texto cuando el indicador es `false`. Es el lado seguro y coincide con el diseño del cierre §3.2, pero la nota no lo describe bien |
| H2-06 | INFO | `puntos/dominio/TransaccionPuntos.java:20`, `:56-60` | R-10 | La guarda del ledger está en la fábrica y no en el constructor compacto, que es público. Hoy el único constructor en `main` es la fábrica (grep), así que E-1.2 se cumple |
| H2-07 | INFO | — | — | Confirmaciones de E-1…E-9 (R2.4) |

## R2.4 Verificación de E-1…E-9 contra su criterio

### E-1 · X-01 (meta legada → ledger de puntos): **cerrado**

- **Constructor compacto** (`MetaAhorro.java:35-37`).
  - Las **dos** hidrataciones (`PersistenciaCofreJdbc.java:228`, `:344`) usan el constructor canónico. No hay otro lector de
    `cofre.meta_ahorro.nombre`: grep en `main`, donde las únicas sentencias son `:40`, `:49` (actualiza solo estatus y cierre), `:56-77`,
    `:111`, `:135` y `:204-212`.
  - Los tres eventos (`ServicioMovimientosCofre.java:113`, `:117`, `:153`) y las vistas (`ServicioMetas.java:75`,
    `ServicioCuotas.java:83-85`) leen `meta.nombre()`, que ya llega depurado.
  - Es idempotente sobre lo que depuró `crear` (`:47`).
- **Guarda del ledger** (`TransaccionPuntos.java:56-60`).
  - Es la única construcción en `main`. El canje (`ServicioPuntos.java:97-98`) también pasa por ella.
  - `PuntosAcreditados` lleva `tx.descripcion()` (`ServicioPuntos.java:74`).
  - **Falsos positivos de la descripción completa: no hay superficie nueva.** En `Aporte de $X a «nombre»`, la `a «` corta el tramo
    (`DetectorPan.java:38` solo une dígitos con `[ ./_,-]{1,3}`), así que el monto y el nombre nunca forman una ventana juntos. El
    monto máximo ($1.000.000,00) tiene 9 dígitos.
- **Eventos en vuelo:** T-09b publica un `AporteRegistrado` crudo y el asiento queda con el marcador. `MetaCumplida` en vuelo pasa por
  la misma fábrica (`OyentesPuntos.java:47`). `SelloRoto` en vuelo solo llega a notificaciones (fila mutable; residual §5.5 del
  cierre).
- **Mutantes:**
  - **MX9** (la fábrica solo acota y no detecta) **muere** en 3 pruebas: U-6 `:118`, `ServicioPuntosDescripcionDepuradaTest:59` y T-09b
    `:819`.
  - Los logs de M-E1a/b/c del Carpintero son coherentes con su generador.

### E-2 · X-02 (alerta AML-04-LISTAS): **cerrado en lo que pedía el cierre; queda un hueco de prueba (H2-02) y una nota imprecisa (H2-05)**

- **¿Se crea siempre que corresponde?**

  | Resultado del proveedor | ¿Se crea la alerta? | Prueba |
  |---|---|---|
  | Rechazado, indicador `true`, motivo con PAN | Sí | T-05c (exactamente 1, nivel `alto`) |
  | Rechazado, indicador `false`, motivo limpio con "sancion" | Sí (por el texto, como en b36bd99) | MX8 hace fallar T-05 `:518` |
  | Aprobado, indicador `true` | Sí (**nuevo**; antes no) | **Ninguna: H2-02** |
  | Indicador `null` o `false` y motivo con PAN | No | Residual §5.4 del cierre, declarado |

  Para el mismo resultado del proveedor, la alerta **nunca se crea menos** que en b36bd99, salvo ese residual.
- **¿El tipo `Boolean` es compatible con los eventos viejos y con `null`?** **Sí.**
  - La prueba de compatibilidad usa el `EventSerializer` real: el JSON viejo, sin el campo, da `null` y la alerta se crea por el texto.
  - **MX8** (sin la vuelta al texto) **muere** justo en esa prueba (`:752`).
  - **M-E2b** del Carpintero (el campo como primitivo) muestra que Jackson 3 lanza `MismatchedInputException`, así que el tipo envuelto
    es necesario.
  - Un proveedor que omite el campo da `null` (`AdaptadoresExternosIdentidad.java:53`, `Boolean`) y la regla vuelve al texto.
  - Los eventos en vuelo de antes del despliegue tienen el motivo **crudo** (b36bd99 publicaba `r.motivo()`), así que la vuelta al texto
    funciona con ellos. La ronda 1 no se desplegó: no hay eventos con el motivo depurado y sin el indicador.
- **¿Otro código de cumplimiento en el motivo KYC que se pierda?** **No.**
  - El único consumidor del motivo con lógica es `alertaPorKyc`. `OyentesNotificaciones.java:108-111` solo lo muestra.
  - AML-01…03 salen de montos (`ReglasAml.java:26-34`).
  - El simulador solo emite "Coincidencia en lista de sanciones" y "Prueba de vida no superada" (`KycService.java:44`, `:47`).
- **Productor:** **MX10** (publica `null`) **muere** en T-05c `:721`.
- **Mutante sobreviviente:** **MX5** (el oyente vuelve a `!aprobado`) **sobrevive**. Ver H2-02.

### E-3 · X-03 (logs): **cerrado en los sitios del cierre; incompleto para el `Detail` de PostgreSQL (H2-01)**

- **Sitios corregidos, verificados en el diff:**
  - `ProcesadorPago.java:153-155`;
  - `RedactorLlmHttp.java:52-59` y `AdaptadoresExternosIdentidad.java:73-79`: código HTTP o clase, nunca `getMessage()`;
  - `BcvHttp.java:42-85`: `ErrorNegocio` sin causa y con texto propio. El 404 de la inflación sigue en `Optional.empty()`;
  - `ManejadorErrores.java:84-92`;
  - `ServicioSincronizacion.java:79-83` y `DemoController.java:61-64`.
- **Revisé uno por uno los 35 `log.*`.** Coincido con la tabla §9.5, con dos precisiones:
  1. `ServicioSincronizacion.java:77` recibe solo `ErrorNegocio` con texto propio (`OpenBankingHttp.java:103` concatena
     `getStatusCode()`, no el cuerpo). Un `Moneda.de` inválido (`IllegalArgumentException` con el valor del banco) ahora cae en `:82`
     y solo registra la clase: **mejora** de la ronda 2.
  2. **#28-29** (`ServicioConciliacion:259`, `:269`): la sonda demuestra que la fuga es alcanzable (H2-01).
- **Cuerpos de error.** Con Spring 7, el `getMessage()` de un `RestClientException` por cuerpo ilegible no incluye el mensaje de la
  causa, así que los 200 ilegibles no fugan por `getMessage()`.
- **Mutantes:**
  - **MX4** (repetido, `log.warn` con el motivo crudo) **muere**: T-02 `:423`, oráculo de la salida. En la ronda 1 sobrevivía.
  - **MX7** (la primera línea de la BD sin `paraEvidencia`) **muere**: `ManejadorErroresSinPanEnLogTest` `:63`.

### E-4 · X-04 (nombres del titular): **cerrado**

- `Usuario.nuevo` depura los cuatro nombres después de la validación de vacío (`Usuario.java:44-53`, `:66-67`, `:107-114`). Un
  obligatorio que solo trae caracteres de control da la misma validación.
- Lo que sale de ahí está verificado:
  - la sesión, `/me` y la `SolicitudKyc` (T-07);
  - el simulador recibe `[OMITIDO: FORMA DE PAN]`, porque el adaptador pasa los nombres a mayúsculas (`AdaptadoresExternosIdentidad.java:40`),
    como dice `contrato-simuladores.md:212`.
- **MX6** (segundo nombre y segundo apellido solo con `trim`) **muere** en U-7 `:135`. T-07 solo cubre `primerNombre`, pero U-7 cubre los
  cuatro.
- RK-R2-2: ver H2-04.

### E-5 · X-06 (`codigoAutorizacion` en HTTP): **cerrado**

- `ServicioPagos.java:162-167` pasa el código por `sinPan`.
- Grep de `codigoAutorizacion|codigo_autorizacion` en `main`: la única proyección HTTP es `VistaPago` (`CasosDeUsoPagos.java:55`).
- La fila (`PersistenciaPagosJdbc.java:137`) y la captura (`ProcesadorPago.java:102`, que lee la fila) no cambian.
- T-08 está en verde en las tres corridas.

### E-6 · X-07 (cuentas de 20 dígitos): **medido y fijado**

- `RESIDUAL_RM_20` da lo mismo en Windows y en Linux (E6), dentro de ±0,15 puntos de mi medición independiente de la ronda 1.
- `DetectorPan*` sin diff.
- La aceptación sigue **PENDIENTE DE USUARIO**.

### E-7/E-8 · Notas de contrato, `arquitectura.md` y R8: **casi todas veraces; dos imprecisiones (H2-01, H2-05)**

- **Contrastadas con el código y verdaderas:**
  - nombres (§1.1, con el recorte declarado), `modelo`, `proposito` cortado a 20, `motivoRechazo` del KYC y del pago, `alias`;
  - `descripcion`, con las tasas medidas, y `nombre`/`nombreMeta`, también para la meta legada;
  - `codigoAutorizacion` depurado y `referenciaSuiche` en R-O (A9), `descripcion` de puntos y `ref. suiche [omitido…]` en la diferencia;
  - `contrato-simuladores.md` (banco, suiche, KYC);
  - la tabla de eventos de `arquitectura.md:61` y §8 (R-M de 20 dígitos, R-O con E-5, X-08), y las filas R-O, R-M y X-08 de
    `stride-owasp.md`.
- **No veraces:**
  1. `arquitectura.md:131`: "una violación de integridad registra solo el SQLState y la primera línea…". Es cierto solo en
     `ManejadorErrores`, no en el worker ni en el log del servidor (H2-01). Además, RK-R2-5 no aparece en `arquitectura.md`, en R8 ni en
     la lista de residuales del cierre §5. Solo está en `-cambios.md` §9.10.
  2. La nota de AML-04 (H2-05).

### E-9 · Criterios estáticos y suite: **cumplen**

- **Migraciones:** `git status --short backend/src/main/resources` vacío. La última sigue siendo V12, sin V13.
- **Archivos que no podían cambiar:** `diff -rq` contra mi snapshot de la ronda 1 confirma que no cambiaron:
  - `DetectorPan.java`/`TextoNoConfiable.java` (kernel y fachadas), `DetectorPanTest`, `TextoNoConfiableTest`;
  - `SinPanIntegracionTest`, igual que en la ronda 4 de CI;
  - `ServicioConciliacion`, `Conciliador` y `SuicheHttp`.
- **Records de eventos:** el único que cambia en `*/api/` es `KycResuelto`, con un componente al final (`git diff HEAD`).
- **Suite:**
  - 294 + 16 = **310** en las tres corridas, con 0 fallas, 0 errores y 1 omitida;
  - OE4 1/0 (500/500) y las 4 clases de conciliación en verde;
  - `ArquitecturaTest` 6/0.

## R2.5 Mutantes y sonda propios (cada uno en una copia del snapshot; nunca en el repo)

Generador: `…\audit-r02-claude-r2\mutar2.py`. Logs: `…\logs\mut-<id>.log`. Resumen: `…\logs\mutantes-resumen.txt`.

| ID | Cambio | Pruebas | Resultado real |
|---|---|---|---|
| **SONDA-RK5** | **Sin mutar `main`.** Solo agrega en la copia una prueba a `TextoExternoSinPanIntegracionTest`: (1) `refSuicheForzada = "4111 1111 1111 1111"`; (2) un pago normal queda `CAPTURADO` con esa referencia; (3) con `estadoConsultaForzado` desconocido, un pago del escenario 13 queda `EN_VERIFICACION`, y su operación en el suiche tiene la **misma** referencia; (4) se reinician los ganchos y se llama a `PagosApi.resolverEnVerificacion()`, como el worker. Al final exige `salidaSinDigitos` | **Falla (la fuga existe).** `resueltos=0`, y el pago 2 sigue `EN_VERIFICACION` (se reintenta en cada ciclo del worker). Dos líneas de la salida llevan los dígitos (enmascaradas en el log): `WARN … ServicioConciliacion : No se pudo verificar el pago #: PreparedStatementCallback; SQL [UPDATE pagos.pago_tdc …]` seguida de `  Detail: Ya existe la llave (referencia_suiche)=(#### #### #### ####).`, e `INFO … i.z.t.d.p.embedded.EmbeddedPostgres : … DETALLE:  Ya existe la llave (referencia_suiche)=(#### #### #### ####).` |
| MX4 | `ProcesadorPago`: `log.warn` con el motivo crudo (ronda 1, repetido) | T-02 | **Muere** (`:423`, oráculo de la salida) |
| **MX5** | `OyentesBackoffice`: vuelve a `if (!e.aprobado())` | `TextoExternoSinPanIntegracionTest` completa | **Sobrevive** (14/0/0/0). Ver H2-02 |
| MX6 | `Usuario`: segundo nombre y segundo apellido solo con `trim` | U-7 y T-07 | **Muere** (U-7 `:135`; T-07 pasa porque solo cubre `primerNombre`) |
| MX7 | `ManejadorErrores`: la primera línea de la BD sin `paraEvidencia` | `ManejadorErroresSinPanEnLogTest` | **Muere** (`:63`: esperaba `SQLState …: [omitido: forma de PAN]`) |
| MX8 | `ServicioBackoffice`: solo el indicador, sin la vuelta al texto | `TextoExternoSinPanIntegracionTest` completa | **Muere** (2: compatibilidad E-2 `:752` y T-05 `:518`) |
| MX9 | `TransaccionPuntos.transferencia`: `acotar` en lugar de `paraEvidencia` | U-6, `ServicioPuntosDescripcionDepuradaTest`, T-09b | **Muere** (3: `:118`, `:59`, `:819`) |
| MX10 | `ServicioKyc` publica el indicador `null` | T-05c | **Muere** (`:721`: 0 alertas) |

**Resultado:** 6/7 mutantes mueren. MX5 sobrevive y es un hueco real de prueba (H2-02). La sonda confirma H2-01.

## R2.6 Detalle por hallazgo

### H2-01 · MEDIO · El `Detail` de PostgreSQL con un valor externo sigue llegando al log (RK-R2-5 alcanzable, y una vía nueva)

**Evidencia** (SONDA-RK5, `mut-SONDA-RK5.log`):

1. **Vía del worker.** `ServicioConciliacion.java:259` registra `e.getMessage()` de la `DuplicateKeyException`.
   - Spring arma ese mensaje con el de `PSQLException`, y PgJDBC pone en la segunda línea `Detail: Key (referencia_suiche)=(<valor>)`.
   - `:269` (captura de los autorizados huérfanos) es la misma clase.
   - Es el `ManejadorErrores:68` de X-03, pero por la ruta del worker. El cierre congeló el archivo, y el Carpintero lo declaró solo en
     `-cambios.md` §9.10 (RK-R2-5).
2. **Vía nueva, no declarada.** El servidor PostgreSQL escribe el error con su `DETALLE` en su propio log (`log_error_verbosity` por
   defecto). En el perfil local, el `EmbeddedPostgres` de zonky reenvía esa salida al log de la aplicación con nivel INFO
   (`BaseDatosEmbebidaConfig.java:30-32` no configura nada al respecto).
   - Así, **cualquier** violación de una restricción con un valor con forma de PAN deja el valor en el log, también por la ruta HTTP.
   - E-3.4 (`ManejadorErrores`) limpia su propio WARN, pero no esta línea. `ManejadorErroresSinPanEnLogTest` es unitaria (no toca la
     BD), así que no lo ve.
   - En Docker, el mismo texto queda en el log del contenedor `postgres` (`docker-compose.yml:5-13`, sin configuración).
3. **El pago queda atascado en `EN_VERIFICACION`.** El worker lo reintenta en cada ciclo, así que la línea se **repite** cada vez.
4. **Documentación.** `arquitectura.md:131` afirma lo contrario.

**Por qué MEDIO y no ALTO:**
- Hacen falta **dos** anomalías del suiche: una referencia con forma de PAN, repetida en dos operaciones.
- El valor es una llave R-O, que el usuario aceptó cruda en su columna y en las respuestas (R02-03, A9). El log, en cambio, es un destino
  que R02-03 no cubre.
- Es la misma alcanzabilidad teórica que `ManejadorErrores:68`, que el Líder incluyó en el ALTO de X-03. Si aplica ese mismo criterio,
  puede subirlo (CLAUDE.md §6).

**Recomendación** (unas pocas líneas, sin migración y sin tocar el emparejamiento):
1. En `ServicioConciliacion.java:259` y `:269`, el patrón de `DemoController.java:63-64`: `e instanceof ErrorNegocio n ? n.codigo() + ": "
   + n.getMessage() : e.getClass().getSimpleName()`.
   - Requiere que el Líder autorice tocar **solo esas dos líneas de log** del archivo congelado.
   - Después hay que repetir OE4 y las 4 clases de conciliación.
2. En `BaseDatosEmbebidaConfig`, `.setServerConfig("log_error_verbosity", "terse")`, y en `docker-compose.yml`, `command: ["postgres", "-c",
   "log_error_verbosity=terse"]`. Así el servidor omite `DETAIL` en su log. El cliente (PgJDBC) sigue recibiendo el `Detail`, que
   `ManejadorErrores` ya recorta.
3. Corregir la frase de `arquitectura.md:131`. Si algo de lo anterior no entra, declararlo en §8 y en la fila X-08 de R8, y agregarlo a la
   lista de aceptación del cierre §5.

**Test sugerido:** convertir SONDA-RK5 en **T-11**, con un PAN de prueba nuevo y la limpieza de la referencia en `finally`. Debe exigir 0
líneas con los dígitos en la salida capturada y que el pago siga `EN_VERIFICACION`, sin cambio de flujo.

### H2-02 · MEDIO · Falta la prueba de la rama "aprobado con coincidencia en listas" de AML-04

**Evidencia:**
- `OyentesBackoffice.java:42` llama a la regla si `!e.aprobado() || TRUE.equals(e.coincideListaSanciones())`. Es la segunda mitad que
  pidió el cierre en E-2.2.
- Con esa rama, un KYC **aprobado** con el indicador `true` crea `AML-04-LISTAS`, cosa que en b36bd99 no pasaba.
- T-05c y su control solo usan `rechazado`. Ninguna prueba ejercita el resultado aprobado con el indicador.
- **MX5** (quitar la rama) pasa los 14 casos de la clase.

**Por qué MEDIO:** AGENTS §3 lo define así ("test faltante de una regla"). Se trata de una rama de un control de cumplimiento que se
acaba de introducir. No es una regresión: hoy el comportamiento es correcto, pero nada lo fija.

**Recomendación y test sugerido:** **T-05d**:
- `KycFalso` con resultado `aprobado` y `sancionesForzado = true` ⇒ exactamente una `AML-04-LISTAS` de nivel `alto` (esperando a los
  oyentes);
- control con `aprobado` y `false` ⇒ ninguna alerta;
- debe matar a MX5.

Si el doble no permite forzar `aprobado` junto al indicador, basta con un gancho aditivo, como `sancionesForzado`.

### H2-03 · BAJO · `mensaje_suiche.codigo_respuesta` puede guardar 10 dígitos de un PAN (RK-R2-1)

**Evidencia:**
- `PersistenciaPagosJdbc.java:165` solo corta a 10. Recibe:
  - el `estado` de la consulta (`ProcesadorPago.java:129`);
  - el `codigoRespuesta` de la autorización, la captura y el reverso (`:86`, `:108`, `:163`).
- La tabla es append-only (R-10, CLAUDE.md §4.3) y también se lee en KPIs (`PersistenciaKpisJdbc.java:42-47`).
- T-10 exige "≤ 10 y sin los dígitos del PAN completo", y se cumple.

**¿Puede ser un PAN?** **No:** 10 < `DetectorPan.MIN` = 13. Por eso **no es ALTO**. Pero sí pueden ser los 10 **primeros** dígitos,
más que el BIN de 6 que permite el truncamiento PCI. Además, no está declarado en R8.

**Recomendación** (una línea, sin migración): en `registrarMensaje`, `TextoNoConfiable.paraEvidencia(codigo, 10)` (fachada de
`pagos.dominio`). Detecta sobre el texto **completo** antes de cortar (`TextoNoConfiable.java:44`) y deja `[omitido: `. Si no se hace,
declararlo en R8.

**Test sugerido:** ampliar T-10 para exigir `codigo_respuesta = '[omitido: '` en la consulta.

### H2-04 · BAJO · Recorte silencioso de nombres de más de 60 caracteres (RK-R2-2)

**Evidencia:**
- `RegistroDto` no tiene `@Size` (`IdentidadController.java:39-41`). Antes, la inserción fallaba por `VARCHAR(60)` (SQLState 22001, que
  Spring traduce a `DataIntegrityViolationException`). El resultado era un `409 CONFLICTO` con el mensaje "conflicto con datos
  existentes", que era engañoso y no estaba en el contrato.
- Ahora el nombre se recorta (`Usuario.java:111`), y `contrato-api.md:56-57` lo declara.

**¿Aceptable o vuelta a 409?** No hay que volver a 409, porque era un defecto. El recorte es aceptable, ya que está documentado y un
componente de nombre de más de 60 caracteres es excepcional. Pero altera **en silencio** un dato de identidad que va al KYC, a
diferencia de `MetaAhorro.crear` (`MetaAhorro.java:41-42`), que rechaza.

**Recomendación** (opcional, no bloquea): `400 VALIDACION` "máximo 60 caracteres". Es un código existente, así que no hace falta
un error nuevo (R02-01). Si se adopta, hay que ajustar U-7 (80 ⇒ 60) y la nota del contrato.

### H2-05 · BAJO · La nota de AML-04 en los contratos no describe la vuelta al texto

**Evidencia:**
- `contrato-api.md:95` dice "La alerta AML-04 de backoffice no depende de ese texto: la decide `coincideListaSanciones`".
- `contrato-simuladores.md:210-211` dice que el texto "solo cuenta para un evento viejo sin el indicador".
- El código (`ServicioBackoffice.java:118`) alerta también por el texto cuando el indicador es `false`. MX8 lo confirma: T-05 `:518`
  depende de eso.

Es el lado seguro y coincide con el cierre §3.2. El problema es solo de redacción.

**Recomendación:** "La decide `coincideListaSanciones`. Por compatibilidad, un motivo que menciona sanciones también la crea, aunque el
indicador falte o sea `false`."

### H2-06 · INFO · La guarda del ledger de puntos está en la fábrica, no en el constructor

- `TransaccionPuntos` ya tiene un constructor compacto (`:20-43`) y es público.
- Un productor futuro que use `new TransaccionPuntos(…)` se saltaría la guarda.
- Hoy no pasa: grep de `new TransaccionPuntos` en `main` da solo `:58`.
- Para la Sesión 4, mover el `paraEvidencia` al constructor compacto.

### H2-07 · INFO · Lo que está bien

- **E-1:** cubre las dos hidrataciones y los eventos en vuelo sin tocar adaptadores ni migraciones. La guarda del ledger no abre falsos
  positivos nuevos.
- **E-2:** es aditivo y compatible, con prueba real del serializador. Los mutantes del Carpintero (M-E2b) y los míos (MX8, MX10) muestran
  que la prueba es sensible.
- **E-3:** los cinco sitios del cierre quedan con el patrón C-14. MX4, que sobrevivía en la ronda 1, ahora muere. La mejora colateral de
  `ServicioSincronizacion:82` evita que llegue al log el valor de `Moneda.de`.
- **E-4/E-5/E-6:** correctos, con sus pruebas. Mis números coinciden con los del Carpintero en las tres plataformas.
- **Estabilidad:** suite **310/0/0/1** en Windows y en Linux (orden por defecto e inverso), con **0** PAN de estímulo en la salida, OE4
  intacta, sin migraciones y con los archivos congelados sin diff.

## R2.7 Condiciones para aprobar

1. **H2-01:** aplicar los puntos 1 y 2 de la recomendación (corregir el log del worker y quitar el `DETAIL` del log del servidor) y la
   frase de `arquitectura.md`, con T-11. **O bien**, aceptación escrita del usuario, con el residual declarado en §8, en R8 y en el
   cierre §5.
2. **H2-02:** agregar T-05d, que debe matar a MX5.
3. **Sin bloqueo:** H2-03 (una línea o declaración en R8), H2-04 (opcional) y H2-05 (redacción de dos notas).
4. Falta la ronda 2 de Codex sobre el mismo paquete (CLAUDE.md §6).

*Auditor-Claude · R-02 ronda 2 · 2026-11-28. Solo escribí esta sección. No edité código ni otros documentos. Los mutantes y la sonda
corrieron en copias del scratchpad (`…\audit-r02-claude-r2\mut\`).*

---

# Ronda 3 (Fase E) · Auditoría interna (Auditor-Claude)

**Fecha:** 2026-11-28 · **Copia:** `C:\dev\Fintech`, rama `s3-entrega`, HEAD `34a940c` + diff sin commit.
**Veredicto R-02 (ronda 3):** **APROBADO CON OBSERVACIONES.** 0 CRÍTICO · 0 ALTO · 0 MEDIO · 2 BAJO (H3-01, H3-02) · 5 INFO.
Mis dos MEDIO de la ronda 2 (H2-01, H2-02) quedan **cerrados con fix verificado**. H2-03 y H2-05 también quedan cerrados, y H2-04
queda documentado y fijado por T-12 (M-04, sigue **PENDIENTE DE USUARIO** la alternativa `400 VALIDACION`).
**Independencia:** no leí la sección "Ronda 3" de `-auditoria-codex.md`. Solo vi por sus encabezados que existe (línea 186). De Codex
leí solo las rondas 1 y 2. No confié en `-cambios.md` §10: hice mi propio diff y mis propias corridas.
**Estado del ciclo:** `EN_DOBLE_AUDITORIA`. El cambio toca R-02, R-10, logs y un control AML. Por CLAUDE.md §6, el paquete no queda
`APROBADO` sin la ronda 3 de Codex y el cierre del Líder.

## R3.1 Alcance y contexto leído

- **Paso 0:**
  - `CLAUDE.md` y `AGENTS.md` (§2 y §3);
  - `docs/arquitectura.md` (`:61`, R-02 `:131`, §8 `:225-237`), `docs/contrato-api.md` (`:34-40`, §1.1 `:52-61`, §1.5 `:95-101`) y
    `docs/contrato-simuladores.md` (§4 `:200-213`);
  - del paquete: `-decisiones.md` (M-01…M-04), `-cierre.md` (§4 y §5), `-cambios.md` §10 completa, mis rondas 1 y 2, y las rondas 1 y 2
    de Codex;
  - del R8 (`2026-11-26-s3-stride-owasp.md`), las filas T-14 y T-27.
- **Diff de la ronda 3, independiente del del Carpintero:** `diff -ruN` de **mi** snapshot de la ronda 2 (`…\audit-r02-claude-r2\snap`)
  contra el snapshot nuevo (`logs\diff-r2-vs-r3.txt`), más `git diff HEAD -- docker-compose.yml`. Hay **7 archivos de `src` + `docker-compose.yml`**,
  el mismo conjunto que declara §10.3:
  - `ServicioBackoffice`, `BaseDatosEmbebidaConfig`, `ProcesadorPago` y `ServicioConciliacion`;
  - `TextoExternoSinPanIntegracionTest`, `ProcesadorPagoCodigoMensajeTest` (nuevo) y `SistemasExternosFalsos`.
- **Vecinos abiertos:**
  - flujo de eventos y alertas: `OyentesBackoffice:40-43`, `ServicioKyc:79-90` y el simulador `KycService.java:44`;
  - persistencia de pagos: `PersistenciaPagosJdbc:160-166`, `PersistenciaKpisJdbc:42-47` (único lector de `codigo_respuesta`, sin lógica
    sobre él) y `V4__pagos.sql:84-94` (columna `VARCHAR(10)` y trigger `mensaje_suiche_inmutable`);
  - `ErrorNegocio` (todas las construcciones de `pagos`), `PagosApi`, `WorkerPagos` y `application-test.yml` (worker deshabilitado,
    `directorio: ""`, BD efímera);
  - pruebas: `Oe4ConciliacionIntegracionTest:72-95` (afirma por su usuario), `SinPanIntegracionTest:470-476`, y los helpers
    `salidaSinDigitos`, `esperarOyentes` y `alertasAml04`;
  - `.github/workflows/*.yml` y `scripts/*.sh`: ningún otro punto arranca un PostgreSQL;
  - `ServicioAcceso:73-74`, `:182`, `:217` y `AdaptadoresExternosIdentidad:40` (destinos de los nombres), y
    `Usuario:31-32`/`Dispositivo:49-50` (60/80).

## R3.2 Evidencia ejecutada (resultados reales)

**Snapshot nuevo:** `C:\Users\sebas\AppData\Local\Temp\claude\65e6b03abaaf1487\5fb98da3-281d-4361-9afe-a9c17d62f9da\scratchpad\audit-r02-claude-r3\snap`.
- Copia de `backend/` sin `target/` ni `data/`, más `docker-compose.yml` y los tres docs.
- `diff -rq backend/src` contra el worktree: **0 diferencias al empezar y al terminar**.
- Logs en `…\audit-r02-claude-r3\logs\`; scripts en `…\tools\`.

**Condiciones:**
- No corrí Maven en el repo. No usé los puertos 8080/8090 ni publiqué puertos.
- No toqué `backend/data`. Al terminar no quedó ningún contenedor `audit-r02*`, y HEAD sigue en `34a940c`.
- **Desviación declarada (la misma de las rondas 1 y 2):** en el contenedor usé Maven **3.9.9** del host (la versión del wrapper), en
  solo lectura y `-o`. El repositorio local del host va como cola de solo lectura (`-Dmaven.repo.local.tail`). No usé la caché
  `ahorra-r02-m2` del Carpintero.
- Mis mutantes de Windows corrieron mientras corría el `verify` de Linux. Las dos corridas salieron verdes igual.

| # | Comando | Resultado real |
|---|---|---|
| E1 | Windows · `cd snap\backend && mvnw.cmd -B verify` | **Tests run: 315, Failures: 0, Errors: 0, Skipped: 1 · BUILD SUCCESS** (1:29 min, rc=0). La omitida es `EvaluacionLlmVivoTest`. `TextoExternoSinPanIntegracionTest` 18/0, `ProcesadorPagoCodigoMensajeTest` 1/0, `ArquitecturaTest` 6/0, `Oe4ConciliacionIntegracionTest` 1/0, `ConciliacionHashInvalido…` 5/0, `ConciliacionArchivoAjeno…` 4/0, `SuicheHttpLiquidacionTest` 27/0, `SuicheHttpConciliacion…` 2/0, `SinPanIntegracionTest` 21/0, `DetectorPanTest` 10/0, `TextoNoConfiableTest` 9/0, `PagosTdcIntegracionTest` 9/0, `CumplimientoEIaIntegracionTest` 7/0, `CofreProtectorIntegracionTest` 6/0 (`win-verify.log`) |
| E2 | Linux (`eclipse-temurin:21-jdk`, OpenJDK 21.0.13.1, `--user 1000:1000`, `TZ=America/Caracas`; snapshot `:ro` copiado a `/tmp/b`; `diff contra /src: 0`) · `mvn -B verify` | **315/0/0/1 · BUILD SUCCESS** (2:43 min, rc=0). Por defecto, OE4 corre **antes** que `TextoExternoSinPanIntegracionTest` (`linux-verify.log`) |
| E3 | Igual · `mvn -B verify -Dsurefire.runOrder=reversealphabetical` | **315/0/0/1 · BUILD SUCCESS** (2:24 min, rc=0). `TextoExternoSinPanIntegracionTest` (con T-11) corre **antes** que `SinPanIntegracionTest` y que OE4 (`linux-reverso.log`) |
| E4 | Barrido propio de la salida completa (`tools\barrer3.py`). Extrae de las **8** clases de prueba de R-02 todo literal de 13 a 19 dígitos que pase Luhn (**27 PAN**) y busca su proyección de dígitos línea a línea | **0** apariciones en E1 (857 líneas), E2 (886) y E3 (902) |
| E5 | Igual, sumando la clase de CI `SinPanIntegracionTest` (34 PAN) | E1: **1** línea, que es la `SENTENCIA` del servidor con un **literal de la prueba** `SinPanIntegracionTest.java:475` (ver H3-06; ya estaba en mi log de la ronda 2). E2/E3: 0 |
| E6 | `grep -c "DETALLE:"` en la salida de Windows | Ronda 2 (mi `win-verify.log`): **2**. Ronda 3: **0** |
| E7 | SONDA-RK5 (la misma de la ronda 2, ampliada) y 5 mutantes propios, cada uno en una copia del snapshot (`tools\mutar3.py`) | Ver R3.4 (`mut-*.log`, `mutantes-resumen.txt`) |
| E8 | PostgreSQL 17 de `docker-compose.yml`, con y sin `terse` (`tools\sonda-pg.sh`). Contenedor sin puertos; choque `UNIQUE` con el valor como **parámetro ligado** (`\bind` de psql 17, como PgJDBC) | `terse`: `SHOW` = `terse` y **0** líneas del log del servidor con los dígitos (solo `ERROR` y `STATEMENT … ($1)`). `default`: **1** línea (`DETAIL:  Key (r)=(…) already exists.`) (`sonda-pg.log`) |

**NO EJECUTADO**, con su motivo:
- Simuladores (`mvnw verify`): en esta ronda no cambian (`git diff HEAD -- mocks/` sigue vacío). Mi última corrida fue la de la
  ronda 2: 31/0/0/0.
- `python scripts/prueba_e2e.py` y `flutter run`: necesitan 8080/8090, que la instrucción prohíbe.
- `flutter analyze/test`: el paquete no toca `mobile/`.
- `docker compose up` completo: usaría 5432/8080/8090. Lo sustituí por E8 con la misma imagen y el mismo `command`.
- GitHub Actions y ZAP: dependen del push del usuario.

## R3.3 Verificación por punto del encargo

### (1) Logs de conciliación, `terse` y `arquitectura.md:131`: **cerrado** (H2-01). Quedan dos precisiones (H3-02, H3-07)

- **`ServicioConciliacion`: solo cambian los dos `log.warn`.**
  - Mi diff contra la ronda 2 toca solo `:259-263` (verificación) y `:273-276` (captura de huérfanos). Contra HEAD, además, está el
    `sinPan` de la ronda 1 en la referencia del evento.
  - `Conciliador`, `SuicheHttp`, `PersistenciaPagosJdbc` y `Oe4ConciliacionIntegracionTest` no tienen diff contra HEAD.
  - OE4 da 1/0 (500/500) en las tres corridas, en los dos órdenes.
- **El patrón del log es correcto.**
  - Un `ErrorNegocio` se registra con su código y su texto propio, pasado por `paraEvidencia(…, 200)`. Cualquier otra excepción se
    registra solo con la clase.
  - En `pagos` no hay ningún `ErrorNegocio` con texto externo: todas las construcciones son de texto fijo o con valores del enum
    (`PagoTdc.java:45`, `ControlesPago`, `ClaveIdempotencia`). Por eso MA5 sobrevive y es equivalente (H3-05).
- **SONDA-RK5 reproducida sobre el árbol de la ronda 3** (sin mutar `main`; PAN `4111…`; dos pagos con la **misma** referencia y el
  worker):

  | | Windows | Linux |
  |---|---|---|
  | Resultado | **1/0, BUILD SUCCESS** (en la ronda 2 fallaba) | **1/0, BUILD SUCCESS** |
  | Pagos | `resueltos=0`, el pago 2 sigue `EN_VERIFICACION` (flujo intacto) | Igual |
  | Ajustes del servidor | `log_error_verbosity=terse`, `log_parameter_max_length_on_error=0` | Igual |
  | WARN | `No se pudo verificar el pago <id>: DuplicateKeyException` | Igual |
  | Log del servidor en la salida | 40 líneas de `EmbeddedPostgres`, 1 `SENTENCIA … pago_tdc` y **0** `DETALLE` | 37 líneas (arranque), **0** `STATEMENT` y **0** `DETAIL` |
  | Líneas con los dígitos del PAN | **0** | **0** |

  - En Linux, el `stderr` del postmaster es `pipe:[1630]` (leído de `/proc/<pid>/fd/2`). Eso confirma RK-R3-5: en Linux, las líneas de
    error del servidor no llegan a la salida.
  - Una marca impresa una sola vez aparece **1** vez en `getAll()`, así que la salida capturada no se duplica (relevante para la
    espera de T-11).
  - Logs: `mut-SONDA-RK5.log` y `mut-SONDA-RK5-linux.log`.
- **`log_error_verbosity=terse` (`BaseDatosEmbebidaConfig.java:36`, `docker-compose.yml:8`). ¿Afecta algo más?** **No, más allá de lo
  declarado.**
  - Solo cambia lo que el **servidor** escribe en **su** log. El cliente sigue recibiendo todos los campos del error: el WARN muestra
    `DuplicateKeyException`, y `ManejadorErroresSinPanEnLogTest` y T-11 siguen verdes.
  - Ningún código de la aplicación lee el log del servidor.
  - El costo es operativo: el log del servidor pierde `DETAIL`/`HINT`/`CONTEXT` (también el `CONTEXT` de los triggers de
    inmutabilidad). La aplicación los sigue recibiendo, y es un trueque razonable.
  - Ningún otro punto arranca un PostgreSQL (busqué en workflows y scripts).
  - E8 confirma el efecto en la imagen real del compose.
  - RK-R3-2 (`ERROR` y `STATEMENT` con `$n`) se confirma. La `STATEMENT` sí cita **literales** (H3-06).
- **T-11 en Linux (RK-R3-5): robusta para lo que puede ver.**
  - En Linux, la vía del log del servidor no es observable en la salida, así que T-11 la fija con `SHOW log_error_verbosity = terse`
    (`:1029`).
  - Esa verificación prueba el control real, que es la configuración efectiva del servidor. M3-1c del Carpintero muere en Linux justo
    ahí.
  - Los dos WARN de la aplicación sí se verifican por el oráculo de dígitos en las dos plataformas. MA3, mío, muere en Windows.
  - En Windows, la espera de `≥ 2` `STATEMENT` (`:1026`) es correcta: en E1 hay exactamente 2 líneas
    `SENTENCIA:  UPDATE pagos.pago_tdc SET estado_actual…` en toda la salida, y las dos son de T-11. Precisión menor en H3-07.
- **`arquitectura.md:131`.** La frase de la ronda 2, que daba la clase por cerrada, quedó corregida: ahora cubre el verificador y el
  servidor. Le queda una imprecisión de plataforma (H3-02).

### (2) AML-04: **cerrado** (H2-02 y Codex H-R2-02)

- **El código coincide con M-03.**
  - `ServicioBackoffice.java:120`: `coincide = sanciones != null ? sanciones : motivo contiene "sancion"`. `true` y `false` deciden,
    y solo `null` usa el texto.
  - El oyente no cambia (`OyentesBackoffice.java:42`, sin diff contra la ronda 2): llama a la regla si el KYC no se aprobó o si el
    indicador es `TRUE`.
  - Tabla resultante:

    | Proveedor | Alerta | Prueba |
    |---|---|---|
    | rechazado, `true`, motivo con PAN | 1, alto | T-05c |
    | rechazado, `true`, motivo limpio | 1 | T-05b (ajustada) |
    | **aprobado, `true`** | **1, alto** | **T-05d** |
    | aprobado, `false` | 0 | control de T-05d |
    | **rechazado, `false`, «Sin coincidencia en listas de sanciones»** | **0** | **T-05e** |
    | rechazado, `false`, motivo con PAN | 0 | control de T-05c |
    | evento viejo sin el campo (`null`) y motivo con sanción | 1 | compatibilidad E-2 |
- **T-05d mata a MX5.** Lo confirma el `MX5.txt` del Carpintero, y mi **MA4** (en el productor: `ServicioKyc` publica `null` cuando el
  KYC se aprueba) **muere** en T-05d `:802`. Las dos mitades de la rama "aprobado con coincidencia" quedan fijadas: el oyente y el
  productor.
- **T-05e** fija el negativo explícito y espera a los oyentes antes de afirmar el cero (`esperarOyentes`, `:836`), así que no es una
  aserción vacía. M3-2a del Carpintero muere ahí.
- **El ajuste de T-05b es legítimo y no debilita la suite.**
  - T-05b dependía de un resultado **contradictorio** que solo producía el doble: con `motivoForzado`, el indicador valía `false` por
    omisión (`SistemasExternosFalsos.java:123-125`).
  - El simulador real siempre emite el texto de sanciones junto con `true` (`KycService.java:44`).
  - Con la precedencia decidida, el caso "`false` + texto" pasa a ser "sin alerta", y lo cubre T-05e en sentido inverso. Ningún
    comportamiento vigente queda sin prueba.
  - Solo quedó desactualizado el comentario de `:536` (H3-03).
- **`KycFalso`:** el cambio es aditivo. Busqué todos los usos de `sancionesForzado`: solo están en esta clase, siempre se reinician en
  `finally`, y nadie lo fijaba sin `motivoForzado`. `CumplimientoEIa…` (ruta `…666`) queda 7/0.

### (3) `paraEvidencia(…, 10)` en las 4 escrituras de `mensaje_suiche`: **cerrado en código; prueba parcial** (H3-01)

- **Las cuatro escrituras pasan por `codigoParaMensaje`** (`ProcesadorPago.java:93`, `:116`, `:137`, `:177`; helper `:168-169`).
  - `paraEvidencia` detecta sobre el texto **completo** antes de cortar (`compartido/dominio/TextoNoConfiable.java:44`), así que un PAN
    queda como `[omitido: ` (10 caracteres exactos) y no sus 10 primeros dígitos.
  - Los códigos y estados del contrato no cambian (U-COD). `PersistenciaKpisJdbc:42-47` solo los proyecta.
- **R-10 append-only intacto.**
  - `git status --short backend/src/main/resources` está vacío. La última migración sigue siendo `V12`, sin V13.
  - El trigger `mensaje_suiche_inmutable` (`V4__pagos.sql:94`) no cambia.
  - La depuración ocurre en la aplicación, antes del `INSERT`. El adaptador conserva su corte a 10 como defensa.
- **RK-R3-3** (un código sin forma de PAN se guarda acotado, no como etiqueta fija): acepto el residual.
  - Un fragmento de menos de 13 dígitos no es un PAN, y su prefijo de 10 ya no puede quedar.
  - Está declarado en la fila T-27 del R8. La lista permitida es razonable para la Sesión 4.
- **Prueba:** solo la escritura de la **consulta** se ejercita contra la BD (T-10 ampliada). La unitaria fija el helper. Mis **MA1**
  (autorización cruda) y **MA2** (reverso crudo) **sobreviven** 49/0 (H3-01).

### (4) Contratos, R8 y M-04: **alineados** (H2-05 y Codex H-R2-05, cerrados)

- **Contrastado con el código y veraz:**
  - `contrato-api.md:34-40` remite a la heurística de `contrato-simuladores.md` §2.2, en vez de decir "cualquier separador".
  - §1.1 `:55-61`, destinos de los nombres:
    - los cuatro van a `identidad.usuario`;
    - solo `primerNombre` y `primerApellido` salen en la `Sesion` (`ServicioAcceso:217`), en `/me` (`:182`) y en la `SolicitudKyc`
      (`ServicioKyc:79`), en mayúsculas hacia el proveedor (`AdaptadoresExternosIdentidad:40`);
    - el `modelo` va a `DispositivoRegistrado`.
  - §1.5 `:99-101`: la precedencia de AML-04 coincide con `:120` y `OyentesBackoffice:42`.
  - `contrato-simuladores.md:208-213`: `refProveedor` "solo se guarda" (en `ServicioKyc`, la referencia no viaja en `KycResuelto`).
  - La tabla de eventos de `arquitectura.md:61` y §8 `:231-237` (RK-R3-2 declarado).
  - Las filas T-14 y T-27 del R8.
  - La forma del contrato no cambia: mismos campos, tipos y códigos.
- **M-04 documentado y fijado.**
  - `contrato-api.md:59-61` declara el `201` y el recorte a 60 en la fila, la `Sesion`, `/me` y la solicitud al KYC.
  - **T-12** (`:1065`) lo fija con 60 y 61 caracteres en esos cuatro destinos, sin cambiar el comportamiento.
  - La alternativa `400 VALIDACION` sigue **PENDIENTE DE USUARIO**. Mantengo mi recomendación de la ronda 2, sin bloquear.

### (5) RK-R3-1: T-11 sobre la BD compartida. **Sin efecto cruzado demostrable**

- `resolverEnVerificacion()` solo lo llama T-11. Lo verifiqué con grep en `test` y `main`: el resto son el worker, deshabilitado en
  `application-test.yml`, y `PagosApi`.
- Ninguna prueba afirma sobre pagos `EN_VERIFICACION`/`AUTORIZADO` ajenos ni sobre conteos globales de `pago_tdc`/`mensaje_suiche`.
  OE4 filtra por su usuario (`:79`, `:86-88`), y `PagosTdcIntegracionTest` filtra por su clave.
- **Residuos que deja T-11:**
  - el pago 1, `CAPTURADO` con `S7B-LIMPIADA-T11`, alineado con el suiche falso: si OE4 corre después, concilia;
  - el pago 2, `EN_VERIFICACION`, y el pago 3, `AUTORIZADO` hace 10 minutos: los dos sin referencia y retirados del suiche falso.
    Nadie vuelve a procesarlos, porque el worker está apagado;
  - los pagos pendientes de otras clases que T-11 resuelve "como el worker": son de usuarios de pruebas ya terminadas.
- La BD es efímera (`directorio: ""`), así que el valor fijo `S7B-LIMPIADA-T11` no choca entre corridas.
- **Hecho:** los dos órdenes en Linux, y Windows, quedan 315/0/0/1. En E3, T-11 corre antes que OE4. El riesgo queda declarado y es
  aceptable (INFO).

### Barrido de regresión

- **Sin diff contra mi snapshot de la ronda 2 (`cmp`):**
  - `compartido/dominio/DetectorPan.java` y `TextoNoConfiable.java`, más sus dos fachadas en `pagos/dominio`;
  - `SinPanIntegracionTest.java`, `OyentesBackoffice.java` y `ManejadorErrores.java`.
- **Sin diff contra HEAD:** `Conciliador`, `SuicheHttp`, `PersistenciaPagosJdbc`, `Oe4ConciliacionIntegracionTest` y
  `src/main/resources`.
- `ArquitecturaTest` 6/0 en las tres corridas.

## R3.4 Mutantes y sonda propios (cada uno en una copia del snapshot; nunca en el repo)

Generador: `…\audit-r02-claude-r3\tools\mutar3.py`. Logs: `…\logs\mut-<id>.log`. Resumen: `…\logs\mutantes-resumen.txt`.

| ID | Cambio | Pruebas | Resultado real |
|---|---|---|---|
| **SONDA-RK5** | La de la ronda 2, **sin mutar `main`**, ampliada con la espera fija, el `SHOW` y `/proc` | `#sondaAuditorRk5`, en Windows y en Linux | **Pasa en las dos** (en la ronda 2 fallaba): 0 líneas con el PAN (R3.3-1) |
| **MA3** | El WARN de la captura de huérfanos registra `String.valueOf(e.getCause())` (`PSQLException` con su `Detail`) | T-11 | **Muere** (`:1028`, `salidaSinDigitos`) |
| **MA4** | `ServicioKyc` publica el indicador `null` si el KYC se aprobó (productor de la rama de H2-02) | `TextoExternoSinPanIntegracionTest` completa | **Muere** (T-05d `:802`; 18 corridas, 1 falla) |
| **MA1** | La **autorización** vuelve a guardar el `codigoRespuesta` crudo en `mensaje_suiche` | `TextoExterno…`, `ProcesadorPagoCodigoMensajeTest`, `SinPanIntegracionTest`, `PagosTdcIntegracionTest` | **Sobrevive** (49/0). Ver H3-01 |
| **MA2** | El **reverso** vuelve a guardar el `codigoRespuesta` crudo | Las mismas | **Sobrevive** (49/0). Ver H3-01 |
| MA5 | El `ErrorNegocio` del verificador va al log sin `paraEvidencia` | Las mismas | Sobrevive (49/0). **Equivalente hoy:** ningún `ErrorNegocio` del camino del worker lleva texto externo (H3-05) |

Resultado: los dos mutantes del área de riesgo principal (logs con el `Detail` y AML-04) **mueren**. La sonda confirma el cierre de
H2-01 en las dos plataformas. Los sobrevivientes son un hueco de prueba de bajo impacto (MA1, MA2) y uno equivalente (MA5).
Leí los logs de los 10 mutantes del Carpintero (`-evidencias/mutantes-r3/`, incluido `M3-1c-linux`): todos terminan en `BUILD FAILURE`, con 1 o 2 pruebas en falla, como dice §10.6. No los volví a ejecutar.

## R3.5 Tabla de hallazgos (ronda 3)

Rutas Java bajo `backend/src/main/java/ve/impulsatech/ahorramas/` y de prueba bajo `backend/src/test/java/ve/impulsatech/ahorramas/`.

| ID | Severidad | Archivo:línea | Regla | Resumen |
|---|---|---|---|---|
| **H3-01** | **BAJO** | `pagos/aplicacion/ProcesadorPago.java:93`, `:116`, `:177`; prueba `TextoExternoSinPanIntegracionTest` (T-10) | R-02 / R-10 (RK-R2-1), AGENTS §2.G | De las 4 escrituras depuradas de `mensaje_suiche`, solo la **consulta** (`:137`) tiene prueba contra la BD. Autorización, captura y reverso dependen de la revisión del código. MA1 y MA2 sobreviven |
| **H3-02** | **BAJO** | `docs/arquitectura.md:131`; `docs/auditorías/2026-11-26-s3-stride-owasp.md` T-14 | CLAUDE.md §0.7 | Dicen que el binario embebido "reenvía" el log del servidor al de la aplicación. Es cierto solo en **Windows**: en Linux, como en CI, el `stderr` del postmaster queda en una tubería que no llega a la salida (RK-R3-5, comprobado en `/proc`). RK-R3-5 solo consta en `-cambios.md` §10.7 |
| H3-03 | INFO | `TextoExternoSinPanIntegracionTest.java:536` (y el javadoc `:505-506`) | — | El comentario de T-05b sigue diciendo "la alerta AML por listas depende del texto del motivo". Desde M-03 depende del indicador `true` |
| H3-04 | INFO | `-cierre.md` §5.4 | CLAUDE.md §6 (Fase D) | El residual "resultado KYC contradictorio" cambió de naturaleza. Desde M-03, un `false` con texto de sanciones, **con o sin PAN**, no alerta **por decisión** (RK-R3-4), ya no como residual del lado seguro. El Líder debe reescribirlo en el cierre final |
| H3-05 | INFO | `pagos/aplicacion/ServicioConciliacion.java:262`, `:275` | — | MA5 sobrevive porque es equivalente: los `ErrorNegocio` de `pagos` llevan texto propio. El `paraEvidencia` es defensa en profundidad y no necesita prueba |
| H3-06 | INFO | Log del servidor (Windows); origen `SinPanIntegracionTest.java:475` | R-02 (RK-R3-2) | Con `terse`, la `STATEMENT` de un SQL con un **literal** lo sigue citando: la prueba de CI arma `UPDATE … SET ultimos_4 = '<16 dígitos>'` (Luhn válido) y esa línea llega a la salida en Windows. Su origen es solo la prueba (el núcleo usa parámetros tipados) y no es regresión (estaba en mi log de la ronda 2). Confirma la redacción de RK-R3-2 en §8. Los barridos por estímulos de R-02 no la cuentan |
| H3-07 | INFO | `TextoExternoSinPanIntegracionTest.java:1024-1026` | — | La espera de Windows cuenta `≥ 2` `STATEMENT` en toda la salida capturada. Hoy es exacta (2, las dos de T-11). Si una prueba futura de la clase hiciera fallar ese mismo `UPDATE`, la espera podría cumplirse antes. Aun así, el primer `DETAIL` precede a su `STATEMENT`, así que una regresión se seguiría viendo. Mejora opcional: contar solo las líneas posteriores a una marca propia de T-11 |

## R3.6 Detalle de los BAJO

### H3-01 · BAJO · Tres de las cuatro escrituras depuradas de `mensaje_suiche` sin prueba que las fije

- **Evidencia.**
  - T-10 ampliada fija `[omitido: ` solo en la fila `tipo = 'consulta'`. `ProcesadorPagoCodigoMensajeTest` fija el helper, no su uso.
  - MA1 (`:93`, autorización) y MA2 (`:177`, reverso) devuelven `r.codigoRespuesta()` crudo y pasan las 49 pruebas de pagos y R-02.
    `:116` (captura) es la misma clase.
- **Por qué BAJO.** El código hoy es correcto, como verifiqué en el diff. Una regresión en un sitio solo volvería al riesgo de RK-R2-1,
  que era BAJO: 10 caracteres son menos de 13, así que nunca un PAN.
- **Recomendación y test sugerido (no bloquea).** Un gancho aditivo `codigoRespuestaForzado` en `SuicheFalso`, y un T-10b:
  - el `codigoRespuesta` de la autorización, la captura y el reverso con forma de PAN;
  - exigir `codigo_respuesta = '[omitido: '` en las tres filas.

  Debe matar a MA1 y MA2. Si no entra, basta con declararlo en la fila T-27.

### H3-02 · BAJO · "Reenvía al log de la aplicación" es cierto solo en Windows

- **Evidencia.**
  - En la SONDA-RK5 en Linux, `/proc/<postmaster>/fd/2` es `pipe:[1630]`: hay 37 líneas de arranque y 0 `STATEMENT`/`DETAIL` del
    servidor en la salida.
  - En Windows hay 40 líneas, con la `SENTENCIA`.
  - `arquitectura.md:131` y la fila T-14 lo dan por general.
- **Impacto.** Es documental. El control (`terse`) es el mismo en las dos plataformas, y T-11 lo fija con el `SHOW`. Pero alguien que
  lea el documento esperaría ver el log del servidor en la salida en CI, y es justo lo que llevó a la primera falla de T-11 en Linux.
- **Recomendación.** Agregar "(en Windows; en Linux su salida no llega al log de la aplicación, RK-R3-5)" en `:131` y en T-14.

## R3.7 Estado de mis hallazgos de la ronda 2

| Ronda 2 | Estado | Evidencia |
|---|---|---|
| H2-01 (MEDIO) | **Cerrado** | Los dos WARN y `terse` (embebido y compose), T-11, SONDA-RK5 en verde en Windows y Linux, MA3 muere, E6 (2 → 0 `DETALLE`), E8 |
| H2-02 (MEDIO) | **Cerrado** | T-05d, con MX5 y MA4 muertos |
| H2-03 (BAJO) | **Cerrado** (con H3-01 como hueco de prueba) | `codigoParaMensaje` en las 4 escrituras y T-10 |
| H2-04 (BAJO) | Documentado y fijado (M-04, **PENDIENTE DE USUARIO**) | `contrato-api.md:59-61`, T-12 |
| H2-05 (BAJO) | **Cerrado** | `contrato-api.md:99-101`, `contrato-simuladores.md:208-213` |
| H2-06 (INFO) | Sin cambio (Sesión 4) | — |

## R3.8 Condiciones

- **Para aprobar sin observaciones:**
  - H3-01: T-10b, o declararlo en la fila T-27;
  - H3-02: dos frases;
  - H3-03: el comentario;
  - H3-04: que el Líder reescriba §5.4 en el cierre.

  Ninguna bloquea.
- **Siguen pendientes de aceptación escrita del usuario:**
  - X-07 (cuentas de 20 dígitos);
  - M-04 (`400 VALIDACION` o el recorte);
  - los residuales del cierre §5;
  - RK-R3-2 y RK-R3-3.
- **Falta la ronda 3 de Codex** sobre el mismo paquete, y la consolidación del Líder (CLAUDE.md §6).

*Auditor-Claude · R-02 ronda 3 · 2026-11-28. Solo escribí esta sección. No edité código ni otros documentos. Los mutantes y la sonda
corrieron en copias del scratchpad (`…\audit-r02-claude-r3\mut\`), y las corridas de Linux en contenedores efímeros sin puertos.*
