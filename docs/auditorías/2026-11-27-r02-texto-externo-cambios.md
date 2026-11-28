# 2026-11-27-r02-texto-externo · Cambios del Carpintero (Fase B)

> Auditor externo (Codex): no leas auditoria-claude.md antes de emitir tu veredicto.

**Estado:** `EN_DOBLE_AUDITORIA` (**ronda 3**, pendiente: Fase E mínima en §10, sobre las rondas 2 de los dos auditores y la decisión M-03; la ronda 2 está en §9). El Carpintero no se auto-aprueba.
**Copia de trabajo:** `C:\dev\Fintech`, rama `s3-entrega`, HEAD `34a940c` (la ronda 3 de CI ya está commiteada en `869e586`, R02-04),
diff sin commit. **Va junto** con la ronda 4 mínima de CI (H-05), documentada en `2026-11-27-ci-cambios.md` §10: las dos comparten la
corrida de la suite.
**Gate:** completo (conciliación, R-02, R-10, eventos entre módulos). Sin commit ni push.
**En el mismo árbol hay cambios de otros agentes** (UI: `README.md`, `mobile/`, `docs/auditorías/2026-11-27-ui-*`) que no son de este
paquete; el diff de este paquete es el de §3.

---

## 1. Contexto leído (Paso 0)

- `CLAUDE.md` (§4, §7, §8), `AGENTS.md`, `README.md`, `PRODUCT.md`, `docs/arquitectura.md` (§2 eventos, R-02 `:131`, R-10, R-19,
  R-23, §7 y §8 con R-O), `docs/contrato-api.md` y `docs/contrato-simuladores.md` (campos de texto afectados).
- `docs/auditorías/`: `2026-11-27-r02-texto-externo-plan.md` (completo) y `-decisiones.md` (R02-01…R02-04);
  `2026-11-27-ci-cierre.md` (rondas 1 y 2, insumos §R2.6: C-12, C-13, C-15 y el oráculo de R-02); `2026-11-27-ci-auditoria-codex.md`
  ("Ronda 3": H-05, H-06, H-07); `2026-11-27-ci-cambios.md` (§6, §9); `2026-11-26-s3-stride-owasp.md` (T-12, T-27, API10, R-L, R-M,
  R-O) y `2026-11-26-s3-proteccion-datos.md` (§1, §4, §7).
- Código real abierto antes de tocarlo (todo bajo `backend/src/main/java/ve/impulsatech/ahorramas/` salvo indicación):
  `pagos/dominio/DetectorPan.java`, `TextoNoConfiable.java`; `pagos/aplicacion/ServicioConciliacion.java`, `ProcesadorPago.java`,
  `ServicioTarjetas.java`; `pagos/adaptador/salida/externos/SuicheHttp.java` (4xx y `motivo`); `backoffice/aplicacion/ServicioBackoffice.java`
  (caso por diferencia, `alertaPorKyc`), `backoffice/adaptador/entrada/eventos/OyentesBackoffice.java`;
  `notificaciones/adaptador/entrada/eventos/OyentesNotificaciones.java`; `puntos/adaptador/entrada/eventos/OyentesPuntos.java`;
  `identidad/aplicacion/ServicioAcceso.java`, `ServicioKyc.java`, `identidad/dominio/Dispositivo.java`,
  `identidad/adaptador/entrada/web/IdentidadController.java`; `consolidacion/aplicacion/ServicioSincronizacion.java`,
  `ServicioConsolidado.java`, `ServicioConsentimientos.java`, `consolidacion/adaptador/entrada/web/ConsolidacionController.java`,
  `PuertosConsolidacion.java`; `cofre/dominio/MetaAhorro.java`, `cofre/aplicacion/ServicioMovimientosCofre.java`;
  `perfilia/dominio/VerificadorExplicacion.java`, `ClasificadorPerfil.java`; los cinco `*/api/Eventos*.java`; migraciones `V1`–`V8`
  (largos de columna y triggers). Pruebas: `ArquitecturaTest`, `soporte/PruebaIntegracion`, `soporte/SistemasExternosFalsos`,
  `soporte/ClienteApi`, `SinPanIntegracionTest`, `PagosTdcIntegracionTest`, `CofreProtectorIntegracionTest`,
  `Oe4ConciliacionIntegracionTest`, `ConciliacionHashInvalidoIntegracionTest`, `pagos/dominio/DetectorPanTest`. Simuladores:
  `BancoService.java`, `KycService.java`, `SuicheService.java` (formatos para U-5).
- **No consultados** (no cambian el alcance): `Documentos/` (PDF, C4, OpenAPI) y el E-R de Lucid. `DESIGN.md` no aplica (sin UI).

## 2. Qué cambió y por qué, por rebanada

Política única (R02-01/D-1): `TextoNoConfiable.paraEvidencia(texto, máximo)` para texto libre (acota a la columna, quita caracteres de
control y, con forma de PAN, reemplaza el valor **entero** por `[omitido: forma de PAN]`) y `sinPan` para la referencia del suiche (ya
tiene formato propio). Sin errores nuevos en el contrato, sin migración, sin cambiar la forma de los `record` de eventos. La depuración va
**en la entrada a la aplicación** (o en la fábrica de dominio), donde el dato externo entra al núcleo: así la fila, el evento, la
notificación y la respuesta reciben el MISMO valor y un adaptador nuevo no puede olvidarla (plan §3.1).

### R0 · El detector pasa al kernel `compartido` (prerrequisito)

- `compartido/dominio/DetectorPan.java` y `compartido/dominio/TextoNoConfiable.java`: copia **byte a byte** de la lógica de
  `pagos.dominio`. Cambia solo el `package`, la visibilidad de `MIN`, `MAX` y `luhn` (pasan a `public`), un párrafo de Javadoc y la
  constante nueva `MAX_TEXTO_LIBRE = 200` (`= consolidacion.movimiento.descripcion VARCHAR(200)`). Evidencia:
  `2026-11-27-r02-texto-externo-evidencias/r0-detector-movido-diff.txt` (cuerpo de código **IDÉNTICO**: 102 y 37 líneas).
- `pagos/dominio/DetectorPan.java` y `TextoNoConfiable.java`: **fachadas finales que delegan**, con las mismas firmas y constantes
  (incluidos `MIN`, `MAX` y `luhn` de paquete, que usa `DetectorPanTest`). Por qué fachada y no mover todo: E-11, E-15, E-17, T-24 y
  T-28 (código de pagos ya auditado) y `DetectorPanTest`/`TextoNoConfiableTest` no cambian, y las citas `archivo:línea` del R8 siguen
  valiendo. Se eliminan en la Sesión 4.
- Por qué el kernel: `identidad`, `consolidacion` y `cofre` no pueden importar `pagos.dominio` (Modulith; además sería un ciclo, porque
  `pagos` ya depende de ellos). `compartido` es módulo abierto y `dominio` puro (CLAUDE.md §4.5 y §4.6).

### R1 · Pagos (A1, A2)

| # | Cambio | Archivo:línea | Por qué |
|---|---|---|---|
| A1 | `refSuiche = TextoNoConfiable.sinPan(<referencia del pago o del registro>)` antes de `DiferenciaConciliacion` | `pagos/aplicacion/ServicioConciliacion.java:121-124` | La referencia llegaba cruda al outbox y al caso de backoffice (Codex H-02). El emparejamiento (`pagosPorReferencias` `:92`, `Conciliador.conciliar` `:102`) **sigue con la referencia cruda**: resultados, transiciones y reversos no cambian (R-19, OE4) |
| A2 | `motivo(r)` = `paraEvidencia(<motivo del suiche o "Código N">, MAX_TEXTO_LIBRE)`; el prefijo "Captura rechazada por el emisor: " se conserva | `pagos/aplicacion/ProcesadorPago.java:214-221` (`motivo`, `:219-221`) | Ruta nueva del inventario: el motivo (autorización, captura y `mensaje` del 4xx en `SuicheHttp.java:292-298`) iba a `pago_tdc.motivo_rechazo`, `PagoEstadoCambiado`, la notificación y las respuestas |

### R2 · H-02 completo (A3, A4, A5, B1)

| # | Cambio | Archivo:línea | Por qué |
|---|---|---|---|
| A3 | `MovimientoExterno m = conDescripcionDepurada(externo)` y se usa para la fila **y** el evento; `refMovimiento` no se toca (R-15) | `consolidacion/aplicacion/ServicioSincronizacion.java:94-100`, `:109-118` | La descripción del banco llegaba a la fila (solo recortada), a `MovimientoRegistrado`, a la notificación y a la API |
| A4 | `motivo = paraEvidencia(r.motivo(), MAX_TEXTO_LIBRE)` para la fila, el evento y la respuesta | `identidad/aplicacion/ServicioKyc.java:79-90` | Motivo KYC → `verificacion_kyc`, `KycResuelto`, notificación, alerta AML y `/kyc` |
| A5 | `refProveedor = paraEvidencia(r.refProveedor(), 80)` (`MAX_REF_PROVEEDOR`, `:33`) | `ServicioKyc.java:84` | Ruta nueva: `ref_proveedor_kyc VARCHAR(80)` |
| B1 | `Dispositivo.nuevo` usa `modeloDepurado(modelo)`: `paraEvidencia(trim, 80)`; vacío ⇒ `"desconocido"` | `identidad/dominio/Dispositivo.java:40-60` | Cubre el registro y el inicio de sesión desde un equipo nuevo (`ServicioAcceso.java:88`, `:112`) |

### R3 · Textos del titular hacia ledgers (B2-B5, R02-02: incluida)

| # | Cambio | Archivo:línea | Por qué |
|---|---|---|---|
| B2 | `nombre` = `paraEvidencia(trim, 60)` **después** de la validación de vacío y largo (mismos mensajes); vacío tras depurar ⇒ la misma validación | `cofre/dominio/MetaAhorro.java:26-53` | El nombre viaja en `AporteRegistrado`/`MetaCumplida`/`SelloRoto` y llega a `puntos.transaccion_puntos.descripcion` (append-only, R-10): se depura **antes** de escribir |
| B3 | `alias` = `paraEvidencia(trim, 40)` | `consolidacion/aplicacion/ServicioConsolidado.java:31-32`, `:53-59` | `cuenta_vinculada.alias_usuario` y respuestas |
| B4 | `motivo` de revocación = `paraEvidencia(trim, 200)`; vacío ⇒ `"revocado_por_usuario"` | `consolidacion/aplicacion/ServicioConsentimientos.java:153-161` | Llega a `auditoria.evento` (append-only) y a `ConsentimientoRevocado` |
| B5 | `prop` = `paraEvidencia(trim, 20)` (`MAX_PROPOSITO_OTP`, `:41`), que reemplaza el recorte manual | `identidad/aplicacion/ServicioAcceso.java:136-151` | Llega a `auditoria.evento` y a `OtpEnviado`. Ahora la fila, la auditoría, el evento y la notificación llevan el **mismo** valor de 20 caracteres (antes, la auditoría y el evento llevaban el texto entero). El marcador queda cortado a 20 (`[omitido: forma de P`), como define `paraEvidencia` |

**Sin cambios** (plan §3.3): backoffice, notificaciones, puntos, la forma de los `record` de eventos, los adaptadores HTTP, `SuicheHttp`,
migraciones (no hay V13), contratos y la app.

### Insumos del cierre de CI (§R2.6)

- **C-12 (máscaras hex/UUID) y C-13 (anclaje en un grupo de 4):** el plan no cambia la heurística (§1, RK-1, CA-05). Se fijan como
  **residuales** en `TextoExternoFalsosPositivosTest` (no en `DetectorPanTest`, que CA-05 pide sin cambios): los dos fundidos de C-12 y
  los tres casos de C-13 son `isFalse()` con su motivo, con controles positivos (`Ref 009 4111 1111 1111 1111` sí se detecta). Medición
  de C-13: 20 000 PAN de 16 al azar con 1-3 dígitos pegados al primer grupo ⇒ **20 000/20 000 no detectados** (100 %: con el anclaje,
  esa forma nunca se ve); con el primer grupo intacto ⇒ 20 000/20 000 detectados. Documentados en `arquitectura.md` §8 y en R8.
- **C-15:** solo documentación precisa (ronda 4 de CI, H-07); la mitigación opcional (truncar `fechaHora` a microsegundos) **no** se
  hizo: no está en el plan y cambiaría el valor del evento.
- **Oráculo:** la clase nueva usa el barrido de forma de la ronda 3 (outbox por JSON y `event_type`, sin máscaras por forma) **y** un
  oráculo propio por proyección de dígitos.

### R4 · Documentos

- `docs/arquitectura.md`: R-02 reescrita (qué se descarta, qué se rechaza, qué se depura y la única excepción), tabla de eventos ("sin
  forma de PAN"), kernel (§2), §7 Seguridad (pruebas nuevas, barrido por literal, residual C-15 preciso) y §8 (C-12/C-13 y R-O ampliado).
- `docs/auditorías/2026-11-26-s3-stride-owasp.md`: T-27 (diferencia de conciliación y motivo del suiche), T-12 y API10 (Open Banking y
  KYC), **R-O reescrito** (llaves de protocolo, respuestas de backoffice y KPIs, texto de operadores; R02-03).
- `docs/auditorías/2026-11-26-s3-proteccion-datos.md`: §1 (`:36`, `:47`), §4 (fila nueva de Open Banking/KYC/titular), límites del
  detector (C-12, C-13, R-O ampliado) y §7 (R-O ampliado aceptado por R02-03).
- **No editados, pendiente de decisión de la mesa:** `docs/contrato-api.md` y `docs/contrato-simuladores.md`. El plan §8 pide anotar que
  `modelo`, `motivoRechazo`, `descripcion` y el nombre de la meta pueden llegar como `[omitido: forma de PAN]`, pero la instrucción de
  la mesa limita este paquete a `backend/`, `docs/arquitectura.md`, el R8 y `docs/auditorías` ("sin cambiar contratos"). La forma del
  contrato no cambió; solo la semántica de esos campos.

## 3. Archivos

| Archivo | Cambio |
|---|---|
| `backend/src/main/java/ve/impulsatech/ahorramas/compartido/dominio/DetectorPan.java` | **Nuevo** (R0) |
| `backend/src/main/java/ve/impulsatech/ahorramas/compartido/dominio/TextoNoConfiable.java` | **Nuevo** (R0, `MAX_TEXTO_LIBRE`) |
| `backend/src/main/java/ve/impulsatech/ahorramas/pagos/dominio/DetectorPan.java`, `TextoNoConfiable.java` | Fachadas que delegan (R0) |
| `…/pagos/aplicacion/ServicioConciliacion.java`, `ProcesadorPago.java` | A1, A2 |
| `…/consolidacion/aplicacion/ServicioSincronizacion.java` | A3 |
| `…/identidad/aplicacion/ServicioKyc.java`; `…/identidad/dominio/Dispositivo.java` | A4, A5; B1 |
| `…/cofre/dominio/MetaAhorro.java`; `…/consolidacion/aplicacion/ServicioConsolidado.java`, `ServicioConsentimientos.java`; `…/identidad/aplicacion/ServicioAcceso.java` | B2; B3, B4; B5 |
| `backend/src/test/java/ve/impulsatech/ahorramas/TextoExternoSinPanIntegracionTest.java` | **Nuevo**: T-01…T-08 + precondición |
| `backend/src/test/java/ve/impulsatech/ahorramas/TextoExternoSinPanDominioTest.java` | **Nuevo**: U-2, U-3, U-4 |
| `backend/src/test/java/ve/impulsatech/ahorramas/pagos/dominio/DetectorPanFachadaTest.java` | **Nuevo**: U-1 |
| `backend/src/test/java/ve/impulsatech/ahorramas/compartido/dominio/TextoExternoFalsosPositivosTest.java` | **Nuevo**: U-5, C-12, C-13 |
| `backend/src/test/java/ve/impulsatech/ahorramas/soporte/SistemasExternosFalsos.java` | Ganchos aditivos: `KycFalso` (`motivoForzado`, `refForzada`; reemplaza la lambda), `SuicheFalso.motivoRechazoForzado` y `codigoAutorizacionForzado`, `OpenBankingFalso.cuentaExtraForzada` |
| `docs/arquitectura.md`; `docs/auditorías/2026-11-26-s3-stride-owasp.md`, `-s3-proteccion-datos.md` | R4 |
| `docs/auditorías/2026-11-27-r02-texto-externo-cambios.md` y `-evidencias/` | Este paquete |

`SinPanIntegracionTest.java`, `docs/arquitectura.md:193` y `2026-11-27-ci-cambios.md` también cambian por la **ronda 4 de CI** (H-05,
§10 de ese archivo).

## 4. Pruebas nuevas (plan §6)

**Oráculo propio, independiente de `DetectorPan`:** `celdasConDigitos(pan)` recorre **todas** las columnas de texto y JSON de los esquemas
del núcleo y de `public.event_publication` (≥ 80, comprobado) con `regexp_replace(col::text, '[^0-9]', '', 'g') LIKE '%<dígitos>%'`.
Cada escenario usa un PAN de prueba público distinto (14 en total; Luhn propio y visibilidad por los dos detectores fijados en
`losEstimulosSonPanesDistintosQueElDetectorVe`) y exige que las celdas **nuevas** (por valor, contra el estado previo) sean
**exactamente** las permitidas. Además corre `barridoDeForma()`, el mismo recorrido de `SinPanIntegracionTest.barrer()` (ronda 3: outbox
por JSON y `event_type`, sin máscaras por forma), con la misma exigencia. Los ganchos de los dobles se reinician en `finally`; la limpieza
de los valores permitidos va en `finally` y se verifica **fuera** (`exigirLimpio`). Las consultas del outbox agrupan por JSON: Modulith
guarda una fila por oyente.

| ID | Prueba (`TextoExternoSinPanIntegracionTest`) | Qué exige |
|---|---|---|
| T-01 | `laDiferenciaDeConciliacionYSuCasoNoLlevanLaReferenciaConFormaDePan` | E-17 ampliado: referencia `5105 1051 0510 5100`, monto `…98`, captura movida a la fecha dedicada 2025-09-17, conciliación por el backoffice: `falta_suiche`, `CAPTURADO → CON_DIFERENCIA → REVERSADO`; `DiferenciaConciliacion.referenciaSuiche` = marcador; **un** caso por `clave_origen` con `ref. suiche [omitido: forma de PAN]`; PAN **solo** en `pagos.pago_tdc.referencia_suiche` (dos oráculos); limpieza en `finally` (por id, por valor y en la operación del suiche falso) |
| T-02 | `elMotivoDeRechazoDelSuicheNoGuardaNiPublicaUnPan` | Control `Fondos insuficientes` intacto; con el motivo forzado: fila, `PagoEstadoCambiado`, notificación y `GET /pagos-tdc[/id]` sin PAN y con el marcador |
| T-03 | `elMotivoDeUnaCapturaRechazadaNoGuardaUnPan` | Escenario 77: reverso hecho; `Captura rechazada por el emisor: [omitido: forma de PAN]` en la fila y la notificación |
| T-04 | `laDescripcionDelMovimientoBancarioNoGuardaNiPublicaUnPan` | Descripción con PAN ⇒ marcador en la fila, `MovimientoRegistrado` y la notificación; `PAGO TDC *1234 AHORRA+ REF 18464838-956` (forma real del simulador) intacta; los dos se registran; la API sin PAN |
| T-05 | `elMotivoYLaReferenciaDelKycNoGuardanNiPublicanUnPan` | Motivo y referencia ⇒ marcador en la fila, `KycResuelto`, la notificación y la respuesta; **T-05b**: el motivo real de sanciones queda intacto y crea `AML-04-LISTAS` (RK-2) |
| T-06 | `elModeloDelDispositivoNoGuardaNiPublicaUnPan` | Registro + inicio de sesión desde un equipo nuevo con Amex 4-6-5 ⇒ marcador en `dispositivo.modelo`, `DispositivoRegistrado` y la notificación; control `Pixel 8` intacto |
| T-07 | `losTextosDelTitularNoLleganConUnPanALosLedgersNiAlOutbox` | Meta ⇒ marcador en `cofre.meta_ahorro`, `AporteRegistrado` y **`puntos.transaccion_puntos.descripcion`** (`Aporte de $3,00 a «[omitido: forma de PAN]»`); alias ⇒ marcador (control `Mi cuenta nómina`); OTP ⇒ `[omitido: forma de P` en la fila, `auditoria.evento`, `OtpEnviado` y la notificación; revocación ⇒ marcador en la fila, `auditoria.evento` y `ConsentimientoRevocado` |
| T-08 | `lasLlavesDeProtocoloConFormaDePanSoloQuedanEnSuColumna` | R-O ampliado: `refCuenta`, `refMovimiento` y `codigoAutorizacion` con forma de PAN quedan **solo** en su columna llave (dos oráculos); nunca en outbox, `auditoria.evento` ni casos; el flujo no cambia; limpieza en `finally` |

| ID | Prueba unitaria | Qué exige |
|---|---|---|
| U-1 | `DetectorPanFachadaTest` (2) | Fachada = kernel sobre el corpus de `DetectorPanTest` + 20 000 cadenas al azar (semilla fija); `paraEvidencia`, `acotar`, `sinPan` y constantes iguales |
| U-2, U-3, U-4 | `TextoExternoSinPanDominioTest` (3) | `Dispositivo.nuevo` y `MetaAhorro.crear` con PAN ⇒ marcador; legítimos intactos; validaciones y largos iguales; el LLM con un PAN no es fiel ⇒ respaldo (A12) |
| U-5 | `TextoExternoFalsosPositivosTest.ningunFormatoDelSimuladorNiDeLaAppSeMarca` | **0** marcados: 53 textos fijos (motivos del suiche y del KYC, descripciones del generador, modelos y nombres de la app y la demo) y 100 000 × 4 formas al azar (pago y reverso de TDC con la referencia corta, `KYC-XXXXXXXX`, 4xx del suiche con el UUID completo) |
| C-12, C-13 | `residualC12…`, `residualC13…` | Residuales fijados y medidos (arriba) |

## 5. Evidencia ejecutada (resultados reales)

Evidencias en `2026-11-27-r02-texto-externo-evidencias/`. Una corrida cubre este paquete **y** la ronda 4 de CI (mismo árbol).

| Verificación (CLAUDE.md §8) | Comando | Resultado real | Evidencia |
|---|---|---|---|
| Núcleo, Windows | `cd backend && mvnw.cmd -B verify` | **294 pruebas, 0 fallas, 0 errores, 1 omitida** (`EvaluacionLlmVivoTest`), BUILD SUCCESS, 01:39 min | `windows-verify.txt` |
| Núcleo, Linux, orden por defecto | `./mvnw -B verify` en `eclipse-temurin:21-jdk`, `--user 1000:1000`, `TZ=America/Caracas`, copia efímera sin `backend/data` | **294 / 0 / 0 / 1**, BUILD SUCCESS, 02:21 min | `linux-verify.txt` |
| Núcleo, Linux, orden inverso (RK-4) | `./mvnw -B verify -Dsurefire.runOrder=reversealphabetical` (igual) | **294 / 0 / 0 / 1**, BUILD SUCCESS, 02:09 min; `TextoExternoSinPanIntegracionTest` corre **antes** de `SinPanIntegracionTest` (barridos globales) y de OE4 | `linux-reverso.txt` |
| Simuladores (no se tocaron, CA-09) | `cd mocks/simuladores && mvnw.cmd -B -o verify` | **31 / 0 / 0 / 0**, BUILD SUCCESS | `simuladores-verify.txt` |
| Rebanada 0 sin cambio de heurística (CA-05) | `diff` del original de HEAD contra el kernel; cuerpo de código sin comentarios | `DetectorPan` y `TextoNoConfiable`: **IDÉNTICOS** (102 y 37 líneas de código); `DetectorPanTest` y `TextoNoConfiableTest` sin cambios; migraciones sin cambios y sin V13 | `r0-detector-movido-diff.txt` |
| Mutantes (CA-07) | `mutantes.py` (copias del backend en el scratchpad, sin `backend/data`) | **10/10 mueren**, cada uno en su prueba y en su línea: M-A1 (`:303`), M-A2 (`:344`, `:377`), M-A3 (`:407`), M-A4 (`:436`), M-A5 (`:447`), M-B1 (dominio `:32` e integración `:472`), M-B2 (dominio `:50` e integración `:496`), M-B3 (`:507`), M-B4 (`:526`), M-B5 (`:517`) | `mutantes/` |

Conteo: 275 de la ronda 3 de CI + **17** de este paquete (`TextoExternoSinPanIntegracionTest` 9, `TextoExternoSinPanDominioTest` 3,
`DetectorPanFachadaTest` 2, `TextoExternoFalsosPositivosTest` 3) + 2 de la ronda 4 de CI = **294**. En las tres corridas del núcleo:
`ArquitecturaTest` 6/0/0/0 (CA-04), `Oe4ConciliacionIntegracionTest` 1/0/0/0 (500/500, 0 duplicados; CA-03),
`ConciliacionHashInvalidoIntegracionTest` 5/0, `ConciliacionArchivoAjenoIntegracionTest` 4/0, `SuicheHttpLiquidacionTest` 27/0,
`SuicheHttpConciliacionIntegracionTest` 2/0, `DetectorPanTest` 10/0 y `TextoNoConfiableTest` 9/0 (sin cambios), `SinPanIntegracionTest` 21/0.

Medición U-5 (igual en Windows y en Linux, semillas fijas): `TASA_FALSOS_POSITIVOS_R02 semilla=20261128 n=100000 fijos=0/53 pagoTdc=0
reversoTdc=0 kycRef=0 suiche4xxNoExiste=0` (CA-06). Residual C-13: `RESIDUAL_C13 semilla=20261129 n=20000
pegado_al_primer_grupo_no_detectado=20000 (100.00%) con_primer_grupo_intacto_detectado=20000`. Las tasas de R4.8 no cambian
(`DetectorPanTest`: `REF-16dig=1306 (65.30%)`, `referencias_simulador_suiche=0/219000`).

**NO EJECUTADO**, con su motivo:
- `python scripts/prueba_e2e.py` y `flutter run`: necesitan el núcleo en 8080 y los simuladores en 8090, puertos que la mesa prohíbe usar
  en esta tarea.
- `flutter analyze` / `flutter test`: la app no se tocó y otros agentes la están auditando en paralelo (fuera de alcance por instrucción).
- GitHub Actions: depende del push del usuario.
- Orden **exacto** de `ci-failed.log` (ClassOrderer de la ronda 3): ese log es de b36bd99 y no contiene las clases nuevas; el orden por
  defecto en Linux es el que usa el runner.

## 6. Riesgos conocidos

- **RK-1 · Falsos positivos (R-M):** una descripción o un motivo con un número largo legítimo que contenga una ventana con Luhn queda con
  el marcador. Es cosmético: el movimiento se registra igual y las reglas del Cofre no usan la descripción (`grep descripcion` en
  `cofre/` y `perfilia/`: sin usos). Los formatos del simulador dan 0 (U-5). No se tocó el anclaje de R4.8.
- **RK-2 · AML por texto:** `alertaPorKyc` busca "sancion" en el motivo. Un motivo con forma de PAN **y** "sanción" perdería la alerta.
  El motivo real sigue funcionando (T-05b). Para la Sesión 4: usar `coincideListaSanciones` en el evento.
- **RK-3 · `clave_origen` del caso sin pago** (`conc:fecha:refSuiche`): dos registros con forma de PAN y sin pago en la misma fecha se
  fundirían en un caso. Inalcanzable con `SuicheHttp` (E-15 rechaza el archivo); ambos resultados quedan en `resultado_conciliacion`.
- **RK-4 · Contaminación de barridos globales:** cubierta con limpieza en `finally` verificada fuera, valores de limpieza únicos
  (`S7B-LIMPIADA-T01`, `T08-LIMPIADA-<id>`, `T08-LIMPIO`; `pago_tdc.referencia_suiche` es `UNIQUE` y E-17 ya usa `S7B-LIMPIADA`) y la
  suite en orden inverso.
- **RK-5 · Caracteres de control:** `paraEvidencia` quita CR/LF/TAB de descripciones, motivos, modelos, nombres y alias (endurecimiento
  intencional; el simulador nunca los emite). Un nombre de meta que solo tenga caracteres de control ahora se rechaza con la validación
  de siempre.
- **RK-6 · Fachada duplicada:** delegación pura con prueba de equivalencia (U-1); se elimina en la Sesión 4.
- **B5 cambia un detalle de la auditoría:** el propósito del OTP en `auditoria.evento` y en `OtpEnviado` queda cortado a 20 (antes iba
  entero); es el mismo valor que la fila.
- **Mensajes de AssertJ:** si una aserción de valor falla, el reporte muestra PAN de prueba públicos (`5105…`, `5500…`); los hallazgos de
  los oráculos salen enmascarados (`Celda.toString()`, `Hallazgo.toString()`).

## 7. Residuales (declarados, no se corrigen aquí)

- **R-O ampliado (R02-03):** `pago_tdc.referencia_suiche`, `pago_tdc.codigo_autorizacion`, `cuenta_vinculada.ref_cuenta_externa` y
  `movimiento.ref_movimiento_externo` conservan el valor con forma de PAN (filas mutables) y las respuestas de `/pagos-tdc`,
  `/backoffice/pagos` y los KPIs devuelven la referencia del suiche; nunca llegan al outbox, a ledgers ni a casos (T-08, T-01).
  *(Corregido en la ronda 2, §9.2: `/pagos-tdc` devolvía además el `codigoAutorizacion` crudo; desde E-5 sale depurado.)*
- **Texto de operadores del backoffice** (resolución, justificación, motivo de cambio de límite): no se depura (clase C del plan, R-C).
- **C-12 y C-13:** heurística sin cambios (arriba). **C-15:** documentado (CI ronda 4).
- **Contratos:** nota semántica pendiente de la mesa (§2, R4).

## 8. Cómo reproducir

Reproducción (desde `C:\dev\Fintech`; las pruebas usan puertos aleatorios y PostgreSQL embebido en el puerto 0):

```bash
# Windows
cd backend && mvnw.cmd -B verify
# Solo este paquete
cd backend && mvnw.cmd -B test -Dtest='TextoExternoSinPanIntegracionTest,TextoExternoSinPanDominioTest,TextoExternoFalsosPositivosTest,DetectorPanFachadaTest,DetectorPanTest,TextoNoConfiableTest,SinPanIntegracionTest'
# Linux (como CI): copia efímera sin backend/data, usuario no root (PostgreSQL embebido), hora de Caracas
MSYS_NO_PATHCONV=1 docker run --rm --user 1000:1000 -e TZ=America/Caracas -e HOME=/tmp/home -v <cache-m2>:/tmp/home/.m2 \
  -v "C:/dev/Fintech/backend/src:/ro/src:ro" -v "C:/dev/Fintech/backend/pom.xml:/ro/pom.xml:ro" \
  -v "C:/dev/Fintech/backend/mvnw:/ro/mvnw:ro" -v "C:/dev/Fintech/backend/.mvn:/ro/.mvn:ro" eclipse-temurin:21-jdk \
  bash -c 'mkdir -p /tmp/b && cp -r /ro/src /ro/pom.xml /ro/mvnw /ro/.mvn /tmp/b/ && cd /tmp/b && sed -i "s/\r$//" .mvn/wrapper/maven-wrapper.properties && chmod +x mvnw && ./mvnw -B verify'
#   ...y lo mismo con  ./mvnw -B verify -Dsurefire.runOrder=reversealphabetical
# Mutantes: python mutantes.py todos  (generador en -evidencias/mutantes/mutantes.py.txt: copia el backend a un directorio temporal
# SIN backend/data ni target, aplica un reemplazo exacto por mutante y corre la prueba que debe fallar)
```

---

## 9. Ronda 2 (Fase E)

**Estado:** `EN_DOBLE_AUDITORIA` (ronda 2, pendiente). El Carpintero no se auto-aprueba.
**Insumo:** `2026-11-27-r02-texto-externo-cierre.md` (ronda 1: **OBSERVADO**; Fase E: E-1…E-9). Copia `C:\dev\Fintech`, rama
`s3-entrega`, HEAD `34a940c`, diff sin commit (el mismo árbol de la ronda 4 de CI y de la ronda 1 de este paquete). Sin commit ni push.
**Para los auditores:** el diff de ESTA ronda (solo código y pruebas de `backend/src`, contra la foto de la ronda 1 tomada antes de
empezar) está en `2026-11-27-r02-texto-externo-evidencias/diff-ronda2-r2.txt`; los docs tocados se listan en §9.3.

### 9.1 Contexto leído (Paso 0)

- `CLAUDE.md` (§4, §6, §7, §8), `AGENTS.md`, `docs/arquitectura.md` (§2 eventos, R-02 `:131`, §7 `:193`, §8), `docs/contrato-api.md`
  y `docs/contrato-simuladores.md` (campos de texto).
- `docs/auditorías/`: este paquete completo (plan, decisiones R02-01…R02-04/M-01/M-02, esta entrega, las dos auditorías) y sobre todo
  el cierre de la ronda 1 (E-1…E-9, §3, §5); la sección "Ronda 4" de `2026-11-27-ci-cierre.md` (OBS-2: media frase en `:193`).
- Código abierto antes de tocarlo (bajo `backend/src/main/java/ve/impulsatech/ahorramas/`): `cofre/dominio/MetaAhorro.java`,
  `cofre/adaptador/salida/persistencia/PersistenciaCofreJdbc.java` (hidratación `:61`, `:344`, `:227`; `guardarMeta` solo actualiza
  estatus), `cofre/aplicacion/ServicioMovimientosCofre.java` (eventos `:113`, `:117`, `:153`), `puntos/dominio/TransaccionPuntos.java`,
  `puntos/aplicacion/ServicioPuntos.java`, `puntos/adaptador/entrada/eventos/OyentesPuntos.java`, `identidad/api/EventosIdentidad.java`,
  `identidad/aplicacion/ServicioKyc.java`, `…/puerto/salida/ServiciosExternosIdentidad.java:43`,
  `backoffice/adaptador/entrada/eventos/OyentesBackoffice.java`, `backoffice/aplicacion/ServicioBackoffice.java`,
  `notificaciones/adaptador/entrada/eventos/OyentesNotificaciones.java`, `identidad/dominio/Usuario.java`, `ServicioAcceso.java`
  (`perfil`, `sesion`), `IdentidadController.java` (DTO), `pagos/aplicacion/ServicioPagos.java`, `ProcesadorPago.java`,
  `pagos/api/PagosApi.java` (`ResumenPago` sin código de autorización), `PersistenciaPagosJdbc.java` (`registrarMensaje` acota a 10),
  `PersistenciaKpisJdbc.java`, `perfilia/adaptador/salida/externos/RedactorLlmHttp.java`,
  `identidad/adaptador/salida/externos/AdaptadoresExternosIdentidad.java`, `consolidacion/adaptador/salida/externos/BcvHttp.java`,
  `OpenBankingHttp.java`, `consolidacion/aplicacion/ServicioTasas.java`, `ServicioSincronizacion.java`, `ServicioConsentimientos.java`
  (la revocación en el banco traga la excepción sin registrarla), `compartido/web/ManejadorErrores.java`, `pagos/aplicacion/ServicioTarjetas.java`
  (`descripcionSegura`, C-14), `EmisorTarjetasHttp.java` (patrón C-14), `SuicheHttp.java` (mensajes propios), `demo/DemoController.java`,
  `WorkerPagos.java` y los 33 `log.*` de `main` (§9.5); migraciones `V2`, `V6`, `V7` (largos y triggers). Pruebas:
  `TextoExternoSinPanIntegracionTest`, `TextoExternoSinPanDominioTest`, `TextoExternoFalsosPositivosTest`, `SinPanIntegracionTest`
  (paridad por reflexión, `EventSerializer`, limpieza del outbox), `Oe4ConciliacionIntegracionTest` (aserciones por usuario),
  `PagosTdcIntegracionTest` (escenario 13), `ServicioTarjetasSinDatosRemotosEnLogTest` y `EmisorTarjetasHttpSinPanTest` (patrones).
- Verificado con el driver real (jshell sobre PgJDBC 42.7.14): `PSQLException.getMessage()` pone `Detail: Key (col)=(valor)` en la
  **segunda** línea. Es la base de E-3.4.
- **No consultados:** `Documentos/` y el E-R de Lucid (no cambian el alcance). No abrí ni toqué `backend/data`.

### 9.2 Qué cambió y por qué (E-1…E-8)

Orden de trabajo: E-2 → E-1 → E-5 → E-3 → E-4 → E-6 → E-7/E-8 → E-9 (cierre §4). Sin migraciones, sin tocar `DetectorPan`/
`TextoNoConfiable`, sus pruebas, `SinPanIntegracionTest` ni la conciliación. El único record de eventos que cambia es `KycResuelto`.

| Punto | Cambio | Archivo:línea (bajo `backend/src/main/java/ve/impulsatech/ahorramas/`) | Por qué |
|---|---|---|---|
| **E-2** (X-02, ALTO) | `KycResuelto(long idUsuario, boolean aprobado, String motivo, Boolean coincideListaSanciones)`: campo **aditivo, al final y envuelto** | `identidad/api/EventosIdentidad.java:14-21` | Un JSON viejo del outbox sin el campo se lee con `null` (probado con el serializador real) |
| | `ServicioKyc` publica `r.coincideListaSanciones()`; el motivo sigue depurado (A4) | `identidad/aplicacion/ServicioKyc.java:89-90` | El hecho estructurado del proveedor ya se guardaba (`:86`) y se auditaba (`:88`); ahora viaja |
| | El oyente llama a la regla si `!aprobado` **o** el indicador es `TRUE` | `backoffice/adaptador/entrada/eventos/OyentesBackoffice.java:41-44` | |
| | `alertaPorKyc(idUsuario, Boolean sanciones, String motivo)`: `AML-04-LISTAS` si `TRUE.equals(sanciones)` **o** el motivo contiene "sancion" (vuelta compatible); mismo nivel `alto` y misma `clave_origen` `aml:listas:<id>` | `backoffice/aplicacion/ServicioBackoffice.java:111-121` | La alerta nunca se crea menos que en b36bd99 para el mismo resultado del proveedor; residual: resultado contradictorio (cierre §5.4) |
| **E-1** (X-01, ALTO) | Constructor compacto de `MetaAhorro`: `nombre = paraEvidencia(nombre, 60)` (`null` se conserva) | `cofre/dominio/MetaAhorro.java:28-37` | Cubre las dos hidrataciones (`PersistenciaCofreJdbc.java:227`, `:344`), los tres eventos, las vistas y las notificaciones sin tocar los adaptadores. Idempotente sobre lo que ya depuró `crear` (`:47`) |
| | Guarda del ledger en la **única** fábrica del asiento: `descripcion = paraEvidencia(descripcion, 200)` (`MAX_DESCRIPCION` = V7 `VARCHAR(200)`) | `puntos/dominio/TransaccionPuntos.java:45-60` | Cubre los eventos en vuelo (`republish-outstanding-events-on-restart`), el canje y cualquier productor futuro |
| | `PuntosAcreditados` lleva la descripción **del asiento** (`tx.descripcion()`), no el parámetro | `puntos/aplicacion/ServicioPuntos.java:71-74` | |
| **E-5** (X-06, MEDIO) | `VistaPago.codigoAutorizacion = sinPan(p.codigoAutorizacion())` | `pagos/aplicacion/ServicioPagos.java:162-167` | Grep: es la única proyección HTTP del campo (`PagosApi.ResumenPago`, backoffice y KPIs no lo seleccionan). La fila y la captura (`ProcesadorPago.java:102`, que lee la fila) no cambian |
| **E-3** (X-03, ALTO preexistente) | Estado desconocido del suiche al log como `paraEvidencia(op.estado(), 20)` (`MAX_ESTADO_EN_LOG`) | `pagos/aplicacion/ProcesadorPago.java:33-34`, `:153-155` | La rama `default` sigue dejando el pago `EN_VERIFICACION` |
| | LLM y SMS: `RestClientResponseException` ⇒ `HTTP <código>`; otra `RestClientException` ⇒ la clase. **Nunca `getMessage()`** | `perfilia/adaptador/salida/externos/RedactorLlmHttp.java:51-60`; `identidad/adaptador/salida/externos/AdaptadoresExternosIdentidad.java:73-79` | Patrón C-14. El LLM usa el respaldo y el SMS no corta el flujo, como antes |
| | `BcvHttp`: `tasas`, `tasaHoy` e `inflacionPb` traducen a `ErrorNegocio.servicioExterno` con texto propio ("El BCV respondió HTTP N al consultar …" / "… no se pudo leer"); el 404 de la inflación sigue siendo `Optional.empty()` | `consolidacion/adaptador/salida/externos/BcvHttp.java:18-86` | `ServicioTasas` no cambia: sigue cayendo a la última tasa guardada; ahora registra un texto propio |
| | `ManejadorErrores.integridad` registra `descripcionParaLog(e)`: `SQLState <s>: <primera línea por paraEvidencia(…, 200)>`; sin `SQLException` en la cadena, la clase | `compartido/web/ManejadorErrores.java:67-92` | PostgreSQL pone el `Detail` con los valores en la segunda línea (verificado con el driver real). La respuesta `409 CONFLICTO` no cambia |
| | Barrido (E-3.5): `ServicioSincronizacion` (catch de `RuntimeException`) y `DemoController` registran la clase (o el texto propio de un `ErrorNegocio`) | `consolidacion/aplicacion/ServicioSincronizacion.java:79-83`; `demo/DemoController.java:61-64` | Un error de BD cita la fila con datos del banco. Los 33 sitios, con su justificación, en §9.5 |
| **E-4** (X-04, ALTO preexistente) | `Usuario.nuevo`: después de la validación de vacío, los cuatro nombres pasan por `paraEvidencia(trim, 60)` (`MAX_NOMBRE` = V2 `VARCHAR(60)`); un obligatorio que queda vacío ⇒ la misma validación; opcional vacío ⇒ `null` | `identidad/dominio/Usuario.java:31-32`, `:44-53`, `:66-67`, `:106-114` | Se guardan en claro, salen en `/me` y en la sesión y van al proveedor KYC. La hidratación no cambia (X-08) |
| **E-6** (X-07, BAJO) | Medición del residual (sin tocar el detector) | `test/…/compartido/dominio/TextoExternoFalsosPositivosTest.java:148-193` | §9.4 |
| **E-7** (X-05, MEDIO) | Notas semánticas *(R-02)*, sin cambiar la forma | `docs/contrato-api.md` (Convenciones y §1.1, §1.2, §1.4, §1.5, §2, §3.1, §3.2, pagos, §5, conciliación); `docs/contrato-simuladores.md` (Open Banking, suiche, KYC) | M-01. §9.6 contrasta cada nota con su prueba |
| **E-8** | Docs existentes | `docs/arquitectura.md` (tabla de eventos `:61`, R-02 `:131`, §7 `:193` con OBS-2, §8: R-M de 20 dígitos, R-O con `codigoAutorizacion`, X-08); `docs/auditorías/2026-11-26-s3-stride-owasp.md` (R-O y R-M); `docs/auditorías/2026-11-26-s3-proteccion-datos.md` (§4 y §7) | RK-2 queda **cerrado** por E-2 |

**Corrección de la ronda 1** (`-cambios.md` §7, primer punto, "las respuestas de `/pagos-tdc` … devuelven la referencia del suiche"):
era incompleto (Auditor-Claude H-02). Desde esta ronda, `/pagos-tdc` devuelve la `referenciaSuiche` tal cual (A9) y el
`codigoAutorizacion` **depurado** (E-5).

### 9.3 Archivos de esta ronda

| Archivo | Cambio |
|---|---|
| `…/identidad/api/EventosIdentidad.java`, `…/identidad/aplicacion/ServicioKyc.java`, `…/backoffice/adaptador/entrada/eventos/OyentesBackoffice.java`, `…/backoffice/aplicacion/ServicioBackoffice.java` | E-2 |
| `…/cofre/dominio/MetaAhorro.java`, `…/puntos/dominio/TransaccionPuntos.java`, `…/puntos/aplicacion/ServicioPuntos.java` | E-1 |
| `…/pagos/aplicacion/ServicioPagos.java` | E-5 |
| `…/pagos/aplicacion/ProcesadorPago.java`, `…/perfilia/adaptador/salida/externos/RedactorLlmHttp.java`, `…/identidad/adaptador/salida/externos/AdaptadoresExternosIdentidad.java`, `…/consolidacion/adaptador/salida/externos/BcvHttp.java`, `…/compartido/web/ManejadorErrores.java`, `…/consolidacion/aplicacion/ServicioSincronizacion.java`, `…/demo/DemoController.java` | E-3 |
| `…/identidad/dominio/Usuario.java` | E-4 |
| `backend/src/test/java/ve/impulsatech/ahorramas/TextoExternoSinPanIntegracionTest.java` | +5 pruebas (T-05c, compatibilidad E-2, T-09, T-09b, T-10); T-02, T-07 y T-08 ampliadas; captura de la salida |
| `…/test/…/TextoExternoSinPanDominioTest.java` | +3 (precondición de estímulos, U-6, U-7) |
| `…/test/…/compartido/dominio/TextoExternoFalsosPositivosTest.java` | +1 (E-6) y U-5 ampliada con 10 nombres |
| `…/test/…/compartido/web/ManejadorErroresSinPanEnLogTest.java`, `…/test/…/perfilia/adaptador/salida/externos/RedactorLlmHttpSinPanEnLogTest.java`, `…/test/…/identidad/adaptador/salida/externos/EnvioSmsHttpSinPanEnLogTest.java`, `…/test/…/consolidacion/adaptador/salida/externos/BcvHttpSinPanTest.java`, `…/test/…/puntos/aplicacion/ServicioPuntosDescripcionDepuradaTest.java` | **Nuevos** (2 + 1 + 1 + 2 + 1) |
| `…/test/…/soporte/OraculoDigitos.java` | **Nuevo**: Luhn y proyección de dígitos propios de las pruebas de adaptador (fuera del paquete raíz no se ve `SinPanIntegracionTest`, que no se toca) |
| `…/test/…/soporte/SistemasExternosFalsos.java` | Ganchos aditivos: `KycFalso.sancionesForzado` y `solicitudes`; `SuicheFalso.estadoConsultaForzado` |
| `docs/arquitectura.md`, `docs/contrato-api.md`, `docs/contrato-simuladores.md`, `docs/auditorías/2026-11-26-s3-stride-owasp.md`, `docs/auditorías/2026-11-26-s3-proteccion-datos.md` | E-7, E-8 |
| `docs/auditorías/2026-11-27-r02-texto-externo-cambios.md` (esta sección) y `-evidencias/*-r2*` | Entrega |

### 9.4 Pruebas nuevas o ampliadas (N = 16)

Estímulos: **15 PAN de prueba públicos nuevos**, distintos entre sí y de los 14 de la ronda 1 (lo fija
`losEstimulosSonPanesDistintosQueElDetectorVe` para los de integración y `losEstimulosDeLaRonda2SonPanesQueElDetectorVe` para los de
dominio; `barrer_salida.py` verifica que los 28 de las dos rondas son distintos). Cada uno con Luhn propio (no el de producción). Los
ganchos se reinician en `finally` y la limpieza se verifica fuera (`exigirLimpio`).

| ID | Prueba | Qué exige |
|---|---|---|
| **T-05c** | `TextoExternoSinPanIntegracionTest.laAlertaAml04DecideConElIndicadorAunqueElMotivoTengaFormaDePan` (`:696`) | UN resultado KYC `rechazado`, `sancionesForzado = true`, motivo `Coincidencia en listas de sanciones ref 3782 822463 10005`. En la misma corrida: marcador en `verificacion_kyc.motivo_rechazo`, en `KycResuelto.motivo`, en la notificación y en la respuesta; `coincideListaSanciones = true` en el outbox y en la respuesta; **exactamente una** `AML-04-LISTAS` de nivel `alto` (se espera a que todos los oyentes del evento terminen antes de contar); oráculo vacío. **Control** (`sancionesForzado = false`, `Documento 5200 8282 8282 8210 ilegible`): `false` en el outbox y **ninguna** alerta, afirmado después de que los oyentes terminan. T-05 y T-05b siguen en verde |
| Compat. E-2 | `…unKycResueltoViejoSinElIndicadorSigueCreandoLaAlertaPorElTexto` (`:742`) | Con el `EventSerializer` inyectado (sin BD): `{"idUsuario":…,"aprobado":false,"motivo":"Coincidencia en lista de sanciones"}` ⇒ `KycResuelto` sin excepción y con el indicador `null`. Publicado en una transacción: la alerta se crea (vuelta al texto) |
| **T-09** | `…unaMetaGuardadaAntesDelCambioNoLlevaSuNombreConFormaDePanAlLedger` (`:764`) | Fila de `cofre.meta_ahorro` insertada con `JdbcClient` en la forma de HEAD (`Tarjeta 2223 0031 2200 3222`, objetivo $3,00); un aporte manual por la API la cumple. Marcador en `AporteRegistrado` y `MetaCumplida` (outbox), en los dos asientos (`Aporte de $3,00 a «[omitido: forma de PAN]»` y `¡Meta cumplida! «…»`), en la notificación y en `GET /metas/{id}`; estatus `cumplida` (flujo intacto). Por los dos oráculos, el PAN está **solo** en `cofre.meta_ahorro.nombre`; `finally`: `nombre = 'T09-LIMPIA'` por `id_meta`; limpieza verificada fuera |
| **T-09b** | `…unAporteEnVueloConElNombreCrudoNoLlegaAlLedgerDePuntos` (`:811`) | `AporteRegistrado` con el nombre crudo `Tarjeta 6200 0000 0000 0005` publicado en un `TransactionTemplate` (evento en vuelo): el asiento queda **entero** con el marcador. El PAN solo está en el propio evento simulado del outbox; `PuntosAcreditados` no tiene oyentes y **no** se persiste en el outbox (afirmado). `finally`: se reemplaza el nombre en la carga del evento ya completado; limpieza verificada fuera |
| **T-10** | `…unEstadoDesconocidoDelSuicheNoLlegaAlLogNiAlMensaje` (`:849`) | `SuicheFalso.estadoConsultaForzado = "4000002500003155"` + escenario 13: el pago queda `EN_VERIFICACION`; el WARN existe y lleva `[omitido: forma de P`; **ninguna línea** de la salida capturada tiene los dígitos del PAN; `mensaje_suiche.codigo_respuesta` ≤ 10 y sin los dígitos (ver RK-R2-1); oráculo de BD vacío |
| T-02 ampliada | `…elMotivoDeRechazoDelSuicheNoGuardaNiPublicaUnPan` (`:396`) | Además: ninguna línea de la salida capturada durante la prueba tiene los dígitos de `PAN_T02_MOTIVO` (así muere MX4) |
| T-07 ampliada | `…losTextosDelTitularNoLleganConUnPanALosLedgersNiAlOutbox` (`:555`) | Registro con `primerNombre = "6555 9000 0060 4105"`: marcador en la sesión del registro, en `identidad.usuario.primer_nombre`, en `GET /me`, en la sesión de un login y en la `SolicitudKyc` que recibe el `KycFalso` (capturada); el resto de T-07 igual; oráculo vacío |
| T-08 ampliada | `…lasLlavesDeProtocoloConFormaDePanSoloQuedanEnSuColumna` (`:625`) | Con `codigoAutorizacionForzado = 3566 0020 2036 0505`: `POST /pagos-tdc`, `GET /pagos-tdc/{id}` y `GET /pagos-tdc` devuelven el marcador; la fila conserva el valor crudo (R-O); la captura se completa (`CAPTURADO` y `capturado` en el suiche); `mensaje` y `motivoRechazo` sin sus dígitos |
| **U-6** | `TextoExternoSinPanDominioTest.laMetaHidratadaYElAsientoDePuntosNoLlevanUnPan` (`:102`) | Constructor canónico (la forma de `mapMeta`) con PAN ⇒ marcador, también en `cambiarEstatus`/`cerrar`; `Viaje en marzo` y `Viaje 2027` intactos; `null` se conserva; `transferencia` con PAN ⇒ marcador; `Aporte de $999.999,99 a «Viaje 2027»`, `Bono de racha x1,5`, `Pago puntual de tu TDC`, `¡Meta cumplida! «Fondo de emergencia»`, `Canje: Café en Valencia` intactos; 250 caracteres ⇒ 200 |
| **U-7** | `…losNombresDelTitularNoGuardanUnPan` (`:130`) | Los cuatro nombres con PAN ⇒ marcador; `María José`, `D'Angelo`, `Pérez-Rojas` y `Ñañez` intactos; opcional vacío o solo de control ⇒ `null`; 80 ⇒ 60; mensajes de validación sin cambio (también para un obligatorio solo de caracteres de control) |
| Precondición | `…losEstimulosDeLaRonda2SonPanesQueElDetectorVe` (`:90`) | Luhn propio y detector sobre los PAN de dominio |
| **E-6** | `TextoExternoFalsosPositivosTest.residualRmUnaDescripcionOAliasConCuentaDe20DigitosQuedaConElMarcador` (`:160`) | Semilla 20261130, 100 000 por forma, 25 códigos de banco reales: imprime `RESIDUAL_RM_20` y exige que el residual **exista** (> 0) en las tres formas; controles `TRANSFERENCIA A ****1234` y `TRANSFERENCIA A CUENTA PROPIA` intactos |
| U-5 ampliada | `…ningunFormatoDelSimuladorNiDeLaAppSeMarca` | + 10 nombres (demo `crear_cuenta_demo.ps1`, E2E `prueba_e2e.py`, pruebas y U-7): **0/63** fijos marcados |
| Adaptador LLM | `RedactorLlmHttpSinPanEnLogTest` (1) | `MockRestServiceServer` 500 y 400 con `3056 9300 0902 0004` y un titular en el cuerpo, y un 200 ilegible que cita el PAN: respaldo (`Optional.empty()`); el WARN lleva `HTTP 500`/`HTTP 400` o la clase; ninguna línea con los dígitos |
| Adaptador SMS | `EnvioSmsHttpSinPanEnLogTest` (1) | 500 y 400 con `3622 720627 1667`: no lanza; `HTTP <código>` en el WARN; ninguna línea con los dígitos |
| Adaptador BCV | `BcvHttpSinPanTest` (2) | 500 y 400 con `4000 0007 6000 0002` en `tasas`, `tasaHoy` e `inflacionPb`, y un 200 ilegible: `SERVICIO_EXTERNO` con texto propio, sin dígitos en el mensaje ni en la causa; 404 de la inflación ⇒ `Optional.empty()`. Con el `ServicioTasas` **real** encima (por reflexión, es de paquete): cae a la última tasa guardada, la serie devuelve lo guardado y la inflación queda vacía; los WARN llevan el texto propio y ninguna línea los dígitos |
| `ManejadorErrores` | `ManejadorErroresSinPanEnLogTest` (2) | `DataIntegrityViolationException` cuya causa es un `PSQLException` **real** del driver con `Detail: Key (referencia_suiche)=(5019 7170 1010 3742)`: `409 CONFLICTO`; el WARN lleva `SQLState 23505: ERROR: duplicate key …` y no `Detail` ni los dígitos. Sin `SQLException`: la clase. Una primera línea con forma de PAN ⇒ marcador |
| E-1 sin BD | `ServicioPuntosDescripcionDepuradaTest` (1) | `acreditarDesdeSistema` con una descripción cruda con `4000 0000 0000 3220`: el asiento insertado y el `PuntosAcreditados` publicado llevan el marcador; una legítima queda intacta |

Conteo: 294 (ronda 1 + ronda 4 de CI) + **16** = **310**: `TextoExternoSinPanIntegracionTest` 9 → 14, `TextoExternoSinPanDominioTest`
3 → 6, `TextoExternoFalsosPositivosTest` 3 → 4, y 7 en clases nuevas (2 + 1 + 1 + 2 + 1).

### 9.5 Barrido de los 33 `log.*` de `main` (E-3.5)

Lo que cambió va en **negrita**. Ningún sitio que quede sin cambio recibe el cuerpo de una respuesta HTTP de un tercero: todos los
adaptadores HTTP traducen sus errores (`OpenBankingHttp`, `SuicheHttp`, `EmisorTarjetasHttp`, `ProveedorKycHttp` y, desde esta ronda,
`BcvHttp`), o los tragan sin registrarlos (`CanalHttp`, `OpenBankingHttp.revocar` en `ServicioConsentimientos.java:147-151`), o se
corrigieron aquí (LLM y SMS).

| # | Sitio (`backend/src/main/java/ve/impulsatech/ahorramas/…`) | Qué puede llegar | Decisión |
|---|---|---|---|
| 1 | `cofre/adaptador/entrada/programador/CierreDiarioCofre.java:31` (`log.error` con traza) | Excepción inesperada del cierre diario (tablas del cofre: montos, claves) | Sin cambio: traza de una excepción inesperada, misma clase que `ManejadorErrores:85` (residual §5.6 del cierre; recomendación S4: máscara en el *layout*) |
| 2 | `cofre/aplicacion/ServicioCofreApi.java:66` | Fecha | Sin cambio: texto propio |
| 3 | `cofre/aplicacion/ServicioEspejo.java:77` | `ErrorNegocio` (texto propio) o error de BD sobre `reporte_mensual` (solo números) | Sin cambio: no hay texto de terceros en esas tablas ni cuerpo HTTP (el BCV ya se traduce en `BcvHttp`) |
| 4 | `cofre/aplicacion/ServicioRacha.java:107` | Error de BD sobre `racha` (números y fechas) | Sin cambio: sin texto externo |
| 5 | `cofre/aplicacion/ServicioReglas.java:119` | `ErrorNegocio` o error de BD sobre `aporte` (montos, claves) | Sin cambio: sin texto externo |
| 6 | `compartido/infraestructura/BaseDatosEmbebidaConfig.java:42` | Puerto | Sin cambio |
| 7 | `compartido/web/ManejadorErrores.java:68` → `:70` | `DataIntegrityViolationException` con el `Detail` de PostgreSQL | **E-3.4:** SQLState + primera línea por `paraEvidencia` (`descripcionParaLog`, `:84-92`) |
| 8 | `compartido/web/ManejadorErrores.java:85` → `:106` (`log.error` con traza) | Excepción inesperada | Sin cambio: residual aceptado por el cierre (§5.6) |
| 9 | `consolidacion/adaptador/entrada/programador/SincronizacionProgramada.java:31` | Conteo | Sin cambio |
| 10 | `…/SincronizacionProgramada.java:33` | Lo que escape de `tasaHoy()` (ya traducido) o de `sincronizarTodos()` (cada consentimiento captura lo suyo): `ErrorNegocio` o un error de BD al listar | Sin cambio: no llega un cuerpo HTTP; la lectura de la lista no cita filas |
| 11 | `consolidacion/aplicacion/ServicioSincronizacion.java:77` | `ErrorNegocio` de `OpenBankingHttp` (texto propio: código HTTP o "no está disponible") | Sin cambio |
| 12 | `consolidacion/aplicacion/ServicioSincronizacion.java:80` → `:82` | Cualquier otra `RuntimeException` dentro de la transacción del consentimiento, p. ej. un error de BD cuyo mensaje cita la fila con datos del banco (titular, `ref_cuenta_externa` R-O) | **E-3.5:** solo la clase (`getSimpleName`, como `ServicioTarjetas.descripcionSegura`, C-14) |
| 13 | `consolidacion/aplicacion/ServicioSincronizacion.java:105` → `:107` (`debug`) | Conteo | Sin cambio |
| 14-16 | `consolidacion/aplicacion/ServicioTasas.java:64`, `:86`, `:103` | Antes: `HttpClientErrorException`/`HttpServerErrorException` del BCV con el cuerpo. Ahora: `ErrorNegocio` de `BcvHttp` (texto propio) o error de BD sobre `tasa_bcv`/`inflacion` (números) | Sin cambio en `ServicioTasas` (lo pide el cierre); **E-3.3** traduce en `BcvHttp` |
| 17 | `demo/DemoController.java:62` → `:63-64` | `ErrorNegocio` de la conciliación o un error de BD que cite un registro de liquidación (referencia del suiche R-O) | **E-3.5:** `codigo: mensaje` de un `ErrorNegocio`; si no, solo la clase (perfil demo) |
| 18 | `identidad/adaptador/salida/externos/AdaptadoresExternosIdentidad.java:74` → `:76`, `:78` | `RestClientException` con el cuerpo del canal SMS | **E-3.2:** `HTTP <código>` o la clase |
| 19 | `pagos/adaptador/entrada/programador/WorkerPagos.java:31` | Conteo | Sin cambio |
| 20 | `…/WorkerPagos.java:34` | Lo que escape de `resolverEnVerificacion()` (cada pago captura lo suyo en `ServicioConciliacion:259`, `:269`): error de BD al listar | Sin cambio: la lectura no cita filas |
| 21 | `…/WorkerPagos.java:42` | Conteos | Sin cambio |
| 22 | `…/WorkerPagos.java:44` (`log.error` con traza) | Excepción inesperada de la conciliación diaria | Sin cambio: misma clase que #8 (traza); `ErrorNegocio` del suiche ya va con texto propio |
| 23 | `pagos/aplicacion/ProcesadorPago.java:151` → `:154-155` | `op.estado()` del suiche | **E-3.1:** `paraEvidencia(op.estado(), 20)` |
| 24 | `pagos/aplicacion/ProcesadorPago.java:178` → `:182` | `ErrorNegocio` de una transición inválida (texto propio del dominio) | Sin cambio |
| 25-27 | `pagos/aplicacion/ServicioConciliacion.java:157`, `:175`, `:198` | Fechas, id de fila y el nombre del archivo ya depurado por E-11 | Sin cambio (y el archivo está congelado por el cierre) |
| 28-29 | `pagos/aplicacion/ServicioConciliacion.java:259`, `:269` | `ErrorNegocio`/`SuicheSinRespuesta` de `SuicheHttp` (texto propio: código HTTP o "no respondió") o un error de BD que cite la fila del pago | **Sin cambio por restricción** (el cierre congela `ServicioConciliacion`). Un error de BD que cite la fila del pago queda como residual declarado (RK-R2-5, misma clase que §5.6 del cierre); `SuicheHttp` nunca pone el cuerpo en el mensaje |
| 30 | `pagos/aplicacion/ServicioTarjetas.java:58` | Código del banco | Sin cambio |
| 31 | `pagos/aplicacion/ServicioTarjetas.java:72` | `descripcionSegura(e)` (C-14) | Sin cambio: ya seguro |
| 32 | `pagos/aplicacion/ServicioTarjetas.java:93` | Motivo propio (C-12) | Sin cambio |
| 33 | `perfilia/adaptador/salida/externos/RedactorLlmHttp.java:52` → `:55`, `:58` | `RestClientException` con el cuerpo del proveedor LLM | **E-3.2:** `HTTP <código>` o la clase |

### 9.6 Notas de contrato contrastadas con las respuestas reales (E-7)

| Nota *(R-02)* | Prueba que la fija |
|---|---|
| `contrato-api.md` §1.1/§1.2: nombres y `modelo` | T-07 (sesión, `/me`, login, `SolicitudKyc`), T-06 (modelo), U-2, U-7 |
| §1.4: `proposito` cortado a 20 | T-07 (B5) |
| §1.5: `motivoRechazo` del KYC; AML-04 por `coincideListaSanciones` | T-05, T-05c, compatibilidad E-2 |
| §2: `alias` y `descripcion` (con la tasa de E-6) | T-07 (B3), T-04, E-6 |
| §3.1/§3.2: `nombre`/`nombreMeta`, también la meta legada | T-07 (B2), T-09, U-3, U-6 |
| Pagos: `motivoRechazo`, `codigoAutorizacion` depurado, `referenciaSuiche` (A9) | T-02, T-03, T-08 |
| §5: `descripcion` de puntos | T-07, T-09, T-09b, U-6 |
| Conciliación: `ref. suiche [omitido: forma de PAN]` en la diferencia | T-01 |
| `contrato-simuladores.md`: descripción del banco, texto del suiche (estado desconocido al log), KYC | T-04, T-08; T-02, T-03, T-10; T-05, T-05c, T-07 |

Tipos, nombres de campo y códigos de error sin cambios; `FakeApi` no se toca (nunca emite un PAN). La única nota que describe un
comportamiento **nuevo** observable sin PAN es la del recorte de un nombre de más de 60 caracteres (RK-R2-2).

### 9.7 Evidencia ejecutada (resultados reales)

Evidencias en `2026-11-27-r02-texto-externo-evidencias/` con sufijo `-r2`.

Todas sobre el **árbol final** de la ronda 2 (después del último cambio de código: el orden de dos aserciones de T-10).

| Verificación (CLAUDE.md §8, cierre E-9) | Comando | Resultado real | Evidencia |
|---|---|---|---|
| Núcleo, Windows | `cd backend && mvnw.cmd -B verify` | **310 pruebas, 0 fallas, 0 errores, 1 omitida** (`EvaluacionLlmVivoTest`), BUILD SUCCESS, 01:56 min | `windows-verify-r2.txt` |
| Núcleo, Linux, orden por defecto | `./mvnw -B verify` en `eclipse-temurin:21-jdk`, `--user 1000:1000`, `TZ=America/Caracas`, copia efímera sin `backend/data` (`linux-r2.sh.txt`) | **310 / 0 / 0 / 1**, BUILD SUCCESS, 02:29 min (openjdk 21.0.13.1) | `linux-verify-r2.txt` |
| Núcleo, Linux, orden inverso | igual, con `-Dsurefire.runOrder=reversealphabetical` | **310 / 0 / 0 / 1**, BUILD SUCCESS, 02:10 min; `TextoExternoSinPanIntegracionTest` corre **antes** de `SinPanIntegracionTest` (barridos globales) y de OE4 | `linux-reverso-r2.txt` |
| Simuladores (no se tocaron) | `cd mocks/simuladores && mvnw.cmd -B -o verify` | **31 / 0 / 0 / 0**, BUILD SUCCESS | `simuladores-verify-r2.txt` |
| PAN de los estímulos en la salida de la suite completa | `python -I barrer_salida.py <salida completa>` (28 PAN de las rondas 1 y 2, distintos entre sí; literal y proyección de dígitos por línea) | **0** apariciones en las tres corridas (Windows 926 líneas, Linux 2 124 y 2 127) | cabecera de cada `*-verify-r2.txt` / `linux-reverso-r2.txt` |
| Mutantes | `python -I mutantes_r2.py todos` | **16/17 mueren**; M-B2 es equivalente (§9.8) | `mutantes-r2/` |
| Criterios estáticos | `cmp`/`diff -rq` contra la foto de la ronda 1, `git status`/`git diff` | Todos cumplen (§9.9) | `criterios-estaticos-r2.txt` |
| Diff de la ronda 2 | `diff -ruN <foto ronda 1>/src backend/src` | 26 archivos | `diff-ronda2-r2.txt` |

En las tres corridas del núcleo: `ArquitecturaTest` **6/0/0/0** (Modulith y capas), `Oe4ConciliacionIntegracionTest` **1/0/0/0**
(500/500, 0 duplicados), `ConciliacionHashInvalidoIntegracionTest` 5/0, `ConciliacionArchivoAjenoIntegracionTest` 4/0,
`SuicheHttpLiquidacionTest` 27/0, `SuicheHttpConciliacionIntegracionTest` 2/0, `SinPanIntegracionTest` **21/0** (sin diff),
`DetectorPanTest` 10/0 y `TextoNoConfiableTest` 9/0 (sin diff), `TextoExternoSinPanIntegracionTest` 14/0, `CofreProtectorIntegracionTest`
6/0.

Mediciones (iguales en Windows y en Linux; semillas fijas): `TASA_FALSOS_POSITIVOS_R02 semilla=20261128 n=100000 fijos=0/63 pagoTdc=0
reversoTdc=0 kycRef=0 suiche4xxNoExiste=0`; **`RESIDUAL_RM_20 semilla=20261130 n=100000 contigua=95667 (95.67%)
guiones_4-4-2-10=68217 (68.22%) alias=95598 (95.60%)`** (coincide con la medición independiente de Auditor-Claude: 95,54 %, 68,20 % y
95,60 %); `RESIDUAL_C13` y las tasas de R4.8 de `DetectorPanTest` sin cambios.

### 9.8 Mutantes (cada uno en una copia del backend en el scratchpad, sin `backend/data`)

Generador: `-evidencias/mutantes-r2/mutantes_r2.py.txt` (copia `src`, `pom.xml`, `mvnw` y `.mvn` del repositorio, aplica las
ediciones exactas del mutante y corre las pruebas indicadas; el veredicto exige que **todas** las pruebas esperadas fallen y que Maven
salga con error). Un log por mutante en `-evidencias/mutantes-r2/`.

| Mutante | Qué rompe | Pruebas que fallan (todas las esperadas) | Veredicto | Log |
|---|---|---|---|---|
| **M-E1a** | Sin el constructor compacto de `MetaAhorro` | T-09 y U-6 (`Tarjeta 6331 1019 9999 0016` en lugar del marcador) | **MUERE** | `M-E1a.txt` |
| **M-E1b** | Sin la guarda de `TransaccionPuntos.transferencia` | T-09b (asiento con el nombre crudo), U-6 y `ServicioPuntosDescripcionDepuradaTest` | **MUERE** | `M-E1b.txt` |
| M-E1c | `PuntosAcreditados` vuelve a publicar el parámetro | `ServicioPuntosDescripcionDepuradaTest` | **MUERE** | `M-E1c.txt` |
| **M-E2a** | `alertaPorKyc` vuelve a mirar solo el texto | T-05c (0 alertas en vez de 1) | **MUERE** | `M-E2a.txt` |
| **M-E2b** | El campo como `boolean` primitivo | Compatibilidad E-2: **Jackson 3 lanza** `MismatchedInputException: Cannot map null into type boolean (set DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES to 'false' to allow)` al leer el JSON viejo sin el campo. Con un primitivo, un `KycResuelto` en vuelo **no se podría deserializar** al republicarse: el tipo envuelto es necesario, no cosmético | **MUERE** (reportado) | `M-E2b.txt` |
| M-E2c | El oyente ignora el indicador (además de M-E2a) | T-05c | **MUERE** | `M-E2c.txt` |
| **M-E3** | `RedactorLlmHttp` vuelve a registrar `getMessage()` (además del código HTTP) | `RedactorLlmHttpSinPanEnLogTest` (el cuerpo remoto aparece en la salida) | **MUERE** | `M-E3.txt` |
| M-E3b | `BcvHttp` deja escapar la excepción cruda (como HEAD) | `BcvHttpSinPanTest` (las dos: `HttpServerErrorException` con el cuerpo; `ServicioTasas` lo registra) | **MUERE** | `M-E3b.txt` |
| M-E3c | `ManejadorErrores` vuelve a registrar el mensaje de la causa | `ManejadorErroresSinPanEnLogTest.elDetailDePostgresqlNoLlegaAlLog` | **MUERE** | `M-E3c.txt` |
| M-E3d | El SMS vuelve a registrar `getMessage()` | `EnvioSmsHttpSinPanEnLogTest` | **MUERE** | `M-E3d.txt` |
| M-E3e | `ProcesadorPago` vuelve a registrar el estado crudo | T-10, en el oráculo de dígitos de la salida | **MUERE** | `M-E3e.txt` |
| **MX4** (de Auditor-Claude, repetido) | `log.warn` con el motivo crudo en la rama de rechazo | T-02, en el oráculo de dígitos de la salida | **MUERE** (en la ronda 1 sobrevivía) | `MX4.txt` |
| **M-E4** | Los nombres solo se recortan | T-07 y U-7 | **MUERE** | `M-E4.txt` |
| **M-E5** | La respuesta devuelve el código crudo | T-08 (`POST /pagos-tdc` devuelve `3566 0020 2036 0505`) | **MUERE** | `M-E5.txt` |
| M-A4 (ronda 1, repetido) | Sin la guarda A4 del motivo KYC | T-05 y T-05c | **MUERE** | `M-A4.txt` |
| M-B2 (ronda 1, repetido) | Sin la guarda B2 de `MetaAhorro.crear` | — (T-07 y U-3 pasan: 20/0) | **SOBREVIVE: equivalente** (RK-R2-3) | `M-B2.txt` |
| M-B2+E1a | B2 **y** el constructor compacto a la vez | T-07 y U-3 | **MUERE** | `M-B2+E1a.txt` |

Resultado: **16/17 mueren**; el único que sobrevive (M-B2) es equivalente por diseño de E-1 y M-B2+E1a lo demuestra.

### 9.9 Criterios estáticos (cierre E-9)

Evidencia: `-evidencias/criterios-estaticos-r2.txt` (comparación byte a byte contra la foto de la ronda 1 y `git status`/`git diff`).

- `backend/src/main/resources/db/migration`: **sin cambios** (`git status` vacío; la última sigue siendo `V12`; no hay V13).
- `compartido/dominio/DetectorPan.java` y `TextoNoConfiable.java`, sus fachadas de `pagos.dominio`, `DetectorPanTest`,
  `TextoNoConfiableTest` y `SinPanIntegracionTest`: **idénticos** a la ronda 1 (y `SinPanIntegracionTest` igual que en la ronda 4 de CI).
- `ServicioConciliacion.java`: idéntico a la ronda 1; `Conciliador.java` y `SuicheHttp.java`: sin diff contra HEAD.
- `*/api/Eventos*.java`: el único record que cambia es `KycResuelto` (un componente al final).
- Sin restos de sondas ni de mutantes en `backend/src` (las 5 menciones de "mutante/sonda" son comentarios preexistentes de archivos
  sin diff contra HEAD).

### 9.10 Riesgos y observaciones para la mesa (ronda 2)

- **RK-R2-1 · `mensaje_suiche.codigo_respuesta` (append-only) guarda los 10 primeros caracteres de un estado desconocido.** Es así
  desde antes (`PersistenciaPagosJdbc.java:165`) y el cierre lo da por acotado (§3.3). Con un estado con forma de PAN quedan hasta 10
  dígitos (nunca un PAN completo; T-10 lo comprueba). No lo cambié porque E-3 se limita a los logs y el archivo es del ledger de
  pagos. Si la mesa lo quiere cerrar: `paraEvidencia(op.estado(), 10)` en `ProcesadorPago.java:129` (una línea, sin migración).
- **RK-R2-2 · Nombres de más de 60 caracteres:** antes la inserción fallaba en la BD (`VARCHAR(60)` ⇒ 409); ahora se recortan a 60,
  como ya hace `Dispositivo` con el modelo. Declarado en la nota de contrato.
- **RK-R2-3 · M-B2 es ahora un mutante equivalente:** sin la guarda de `MetaAhorro.crear`, el constructor compacto de E-1 depura igual,
  así que T-07 y U-3 pasan. Es redundancia defensiva (se conserva: `crear` valida el vacío **después** de depurar). Lo prueba
  M-B2+E1a, que muere (§9.8).
- **RK-R2-4 · `PuntosAcreditados` no tiene oyentes:** no se persiste en el outbox, así que no hay celda que barrer; su descripción
  la fija `ServicioPuntosDescripcionDepuradaTest` (y M-E1c).
- **RK-R2-5 · `ServicioConciliacion.java:259` y `:269` sin cambio por restricción:** reciben texto propio de `SuicheHttp`; un error de
  BD que cite la fila del pago (con la referencia R-O) es la misma clase que las trazas de §5.6. Igual `WorkerPagos.java:44` y
  `CierreDiarioCofre.java:31` (trazas). Recomendación para la Sesión 4: una máscara de PAN en el *layout* de Logback para todo log.
- **RK-R2-6 · Cambio de comportamiento del BCV:** un error HTTP del BCV llega a `ServicioTasas` como `ErrorNegocio SERVICIO_EXTERNO` y
  no como `HttpClientErrorException`; `ServicioTasas` captura `RuntimeException`, así que el resultado (última tasa guardada) es el
  mismo (`BcvHttpSinPanTest`).
- **RK-2 (ronda 1): cerrado** por E-2.
- Residuales del cierre §5 (R-O ampliado, X-07, X-08, resultado KYC contradictorio, notificaciones de eventos en vuelo, C-12/C-13,
  RK-3, RK-5, clase C y `ManejadorErrores:85`): sin cambios; siguen pendientes de la aceptación escrita del usuario.

### 9.11 NO EJECUTADO (con su motivo)

- `python scripts/prueba_e2e.py` y `flutter run`: necesitan el núcleo en 8080 y los simuladores en 8090, puertos que la mesa prohíbe.
- `flutter analyze` / `flutter test`: la app no se tocó y otro Carpintero edita `mobile/` en paralelo.
- ZAP/DAST y GitHub Actions: dependen del push del usuario.
- `mocks/simuladores` `mvnw -B -o verify`: sí se ejecutó (no se tocaron): **31 / 0 / 0 / 0**, BUILD SUCCESS
  (`-evidencias/simuladores-verify-r2.txt`).

### 9.12 Cómo reproducir

```bash
# Windows (desde C:\dev\Fintech)
cd backend && mvnw.cmd -B verify
# Solo lo de esta ronda
cd backend && mvnw.cmd -B test -Dtest='TextoExternoSinPanIntegracionTest,TextoExternoSinPanDominioTest,TextoExternoFalsosPositivosTest,ManejadorErroresSinPanEnLogTest,RedactorLlmHttpSinPanEnLogTest,EnvioSmsHttpSinPanEnLogTest,BcvHttpSinPanTest,ServicioPuntosDescripcionDepuradaTest'
# Linux (como CI), orden por defecto y orden inverso: -evidencias/linux-r2.sh.txt (misma imagen, usuario y montajes de la ronda 1)
bash linux.sh linux-verify-r2.txt linux-verify-r2.crudo.txt "titulo" verify
bash linux.sh linux-reverso-r2.txt linux-reverso-r2.crudo.txt "titulo" verify -Dsurefire.runOrder=reversealphabetical
# PAN de los estímulos en la salida completa de una corrida: python -I barrer_salida.py <salida-completa.txt>
# Mutantes: python -I mutantes_r2.py todos   (generador en -evidencias/mutantes-r2/mutantes_r2.py.txt)
```

---

## 10. Ronda 3 (Fase E, mínima)

**Estado:** `EN_DOBLE_AUDITORIA` (ronda 3, pendiente). El Carpintero no se auto-aprueba.
**Insumo:** decisión M-03 de la mesa (`-decisiones.md`), la lista literal de las rondas 2 de los dos auditores (Auditor-Claude
H2-01…H2-05; Codex H-R2-01…H-R2-05) y M-04. Sin plan nuevo del Líder (M-03). Copia `C:\dev\Fintech`, rama `s3-entrega`, HEAD `34a940c`,
diff sin commit, el mismo árbol de las rondas 1 y 2. Sin commit ni push.
**Para los auditores:** el diff de ESTA ronda (código y pruebas de `backend/src` más `docker-compose.yml`, contra una foto tomada antes de
empezar) está en `2026-11-27-r02-texto-externo-evidencias/diff-ronda3-r3.txt`; los docs tocados se listan en §10.3.

### 10.1 Contexto leído (Paso 0)

- `CLAUDE.md` (§4, §6, §7, §8), `AGENTS.md`, `docs/arquitectura.md` (tabla de eventos `:61`, R-02 `:131`, §8), `docs/contrato-api.md`
  (Convenciones, §1.1, §1.5) y `docs/contrato-simuladores.md` (§2.2 "Frontera de confianza", §4 KYC).
- `docs/auditorías/`: `-decisiones.md` (M-03, M-04), `-cierre.md`, esta entrega §9, la sección "Ronda 2" de `-auditoria-claude.md`
  (H2-01…H2-07, SONDA-RK5, MX5) y la de `-auditoria-codex.md` (H-R2-01…H-R2-05); `2026-11-26-s3-stride-owasp.md` (T-14, T-27, R-O).
- Código abierto antes de tocarlo (bajo `backend/src/main/java/ve/impulsatech/ahorramas/`): `pagos/aplicacion/ServicioConciliacion.java`
  (`resolverEnVerificacion`), `ProcesadorPago.java` (las cuatro escrituras de `registrarMensaje` y `verificar`), `PersistenciaPagosJdbc.java`
  (`registrarMensaje`, `actualizarPago`), `pagos/aplicacion/puerto/salida/PuertosPagos.java` (`SuicheSinRespuesta`),
  `backoffice/aplicacion/ServicioBackoffice.java`, `backoffice/adaptador/entrada/eventos/OyentesBackoffice.java`,
  `identidad/aplicacion/ServicioKyc.java`, `ServicioAcceso.java` (`perfil`, `sesion`: destinos de los nombres),
  `compartido/infraestructura/BaseDatosEmbebidaConfig.java`, `compartido/web/ManejadorErrores.java`, `compartido/dominio/TextoNoConfiable.java`,
  `demo/DemoController.java` (patrón de log), `pagos/adaptador/entrada/programador/WorkerPagos.java` (deshabilitado en el perfil de
  prueba); `V4__pagos.sql` (`referencia_suiche UNIQUE`, `codigo_respuesta VARCHAR(10)`, trigger), `docker-compose.yml`,
  `application-test.yml`. Pruebas: `TextoExternoSinPanIntegracionTest` (T-05, T-05c, compatibilidad E-2, T-10), `SistemasExternosFalsos`
  (`KycFalso`, `SuicheFalso`), `PruebaIntegracion`, `Oe4ConciliacionIntegracionTest` (aserciones por usuario), `PagosTdcIntegracionTest`.
- **No consultados:** `Documentos/` y el E-R de Lucid (no cambian el alcance). No abrí ni toqué `backend/data`, `mobile/` ni los docs
  `ui-*`. No usé los puertos 8080/8090.

### 10.2 Qué cambió y por qué

| Punto | Cambio | Archivo:línea (bajo `backend/src/main/java/ve/impulsatech/ahorramas/`, salvo que se indique) | Por qué |
|---|---|---|---|
| **1** (Codex H-R2-01 ALTO / Claude H2-01; M-03) | Los dos WARN del verificador registran el id del pago y `codigo: texto` de un `ErrorNegocio` (por `paraEvidencia(…, 200)`) o **solo la clase** de cualquier otra excepción; nunca `e.getMessage()` | `pagos/aplicacion/ServicioConciliacion.java:259-263` (consulta de un `EN_VERIFICACION`) y `:273-276` (captura de un autorizado huérfano) | `DuplicateKeyException.getMessage()` arrastra el `Detail: Key (referencia_suiche)=(…)` de PgJDBC. Es el patrón de `DemoController.java:63-64`. **Solo esas dos sentencias de log**: el resto del archivo es byte a byte el de la ronda 2 (`criterios-estaticos-r3.txt` §3); emparejamiento, transiciones y OE4 sin cambio |
| | `log_error_verbosity=terse` en el servidor PostgreSQL | `compartido/infraestructura/BaseDatosEmbebidaConfig.java:30-36`; `docker-compose.yml:7-8` (`command: ["postgres", "-c", "log_error_verbosity=terse"]`) | El servidor escribe el `DETAIL` con los valores en su propio log; el binario embebido de zonky lo reenvía al de la aplicación (vía nueva de H2-01). Con `terse` se omiten `DETAIL`, `HINT`, `QUERY` y `CONTEXT`; el cliente sigue recibiendo el `Detail` (que ya ningún log registra) |
| **2** (Codex H-R2-02; M-03) | `alertaPorKyc`: `coincide = sanciones != null ? sanciones : motivo contiene "sancion"`. `true`/`false` deciden; solo `null` (evento en vuelo anterior al campo) recurre al texto | `backoffice/aplicacion/ServicioBackoffice.java:111-124` | Antes, `false` con «Sin coincidencia en listas de sanciones» creaba una `AML-04-LISTAS` espuria de nivel alto que además ocupaba la `clave_origen` `aml:listas:<id>` de un positivo posterior. El oyente no cambia (`OyentesBackoffice.java:42`: llama si `!aprobado` o el indicador es `TRUE`) |
| **3** (Claude H2-03 / Codex H-R2-03; RK-R2-1) | `codigoParaMensaje(c) = paraEvidencia(c, 10)` (`MAX_CODIGO_RESPUESTA` = `V4` `VARCHAR(10)`) en las **cuatro** escrituras de `mensaje_suiche.codigo_respuesta`: autorización, captura, consulta (`op.estado()`) y reverso | `pagos/aplicacion/ProcesadorPago.java:35-40`, `:92-93`, `:115-116`, `:137`, `:167-170`, `:176-177` | Ledger append-only (R-10). `paraEvidencia` detecta la forma de PAN sobre el texto **completo** antes de cortar: queda `[omitido: ` y no los 10 primeros dígitos. Codex pidió revisar también autorización, captura y reverso: entran. Se hace en la aplicación (R-02: "se depura en la entrada a la aplicación"); el adaptador conserva su corte a 10 como defensa |
| **4** (H2-05 / H-R2-05) | Notas de contrato con la precedencia nueva y las precisiones de Codex | `docs/contrato-api.md` Convenciones (`:37-38`: remite a la heurística de `contrato-simuladores.md` §2.2 en lugar de "cualquier separador"), §1.1 (`:55-61`: destinos reales de cada nombre y del `modelo`), §1.5 (`:99-101`: AML-04); `docs/contrato-simuladores.md` §4 (`:208-213`: `refProveedor` solo se guarda; AML-04) | Sin cambio de forma (campos, tipos, códigos). Contrastado con el código: `ServicioAcceso.java:182` (`/me`: primer nombre y primer apellido), `:216-218` (`Sesion`: ídem), `SolicitudKyc` (ídem), `ServicioKyc.java:84-91` (`refProveedor` solo a la fila; no va en `KycResuelto` ni en la respuesta) |
| **5** (M-04) | El recorte de un nombre de más de 60 caracteres queda explícito: `201`, nombre recortado a 60 en la fila, la `Sesion`, `/me` y la solicitud KYC | `docs/contrato-api.md` §1.1 (`:59-61`) | Comportamiento sin cambio (M-04). La alternativa `400 VALIDACION` sigue **PENDIENTE DE USUARIO**. Codex H-R2-04 pidió fijarlo con una prueba HTTP de 60 y 61: T-12 |
| Docs | R-02 `:131` corregida (ya no afirma que todo log de integridad va sin `Detail` sin cubrir el worker ni el servidor); tabla de eventos `:61` con la precedencia; §8 con el residual del log del servidor | `docs/arquitectura.md:61`, `:131`, `:231-237` | H2-01 punto 4; H2-05 |
| R8 | T-14: actualización (ronda 2 E-3.4 y ronda 3); T-27: `mensaje_suiche` depurado y su residual | `docs/auditorías/2026-11-26-s3-stride-owasp.md` filas T-14 y T-27 | "Declararlo en R8" (punto 3) |

### 10.3 Archivos de esta ronda

| Archivo | Cambio |
|---|---|
| `…/pagos/aplicacion/ServicioConciliacion.java` | Punto 1: las dos sentencias de log (M-03) |
| `…/compartido/infraestructura/BaseDatosEmbebidaConfig.java`, `docker-compose.yml` | Punto 1: `log_error_verbosity=terse` |
| `…/backoffice/aplicacion/ServicioBackoffice.java` | Punto 2 |
| `…/pagos/aplicacion/ProcesadorPago.java` | Punto 3 |
| `backend/src/test/java/ve/impulsatech/ahorramas/TextoExternoSinPanIntegracionTest.java` | +4 pruebas (T-05d, T-05e, T-11, T-12); T-05 y T-10 ajustadas; precondición con el estímulo nuevo |
| `backend/src/test/java/ve/impulsatech/ahorramas/pagos/aplicacion/ProcesadorPagoCodigoMensajeTest.java` | **Nuevo** (1) |
| `backend/src/test/java/ve/impulsatech/ahorramas/soporte/SistemasExternosFalsos.java` | `KycFalso`: sin `motivoForzado`, `sancionesForzado` no nulo ⇒ `aprobado` con ese indicador (aditivo; nadie lo usaba así) |
| `docs/arquitectura.md`, `docs/contrato-api.md`, `docs/contrato-simuladores.md`, `docs/auditorías/2026-11-26-s3-stride-owasp.md` | Puntos 4 y 5, R-02, R8 |
| `docs/auditorías/2026-11-27-r02-texto-externo-cambios.md` (esta sección) y `-evidencias/*-r3*`, `-evidencias/mutantes-r3/` | Entrega |

Sin migraciones (la última sigue siendo `V12`), sin cambios en `DetectorPan`/`TextoNoConfiable` (kernel y fachadas), sus pruebas,
`SinPanIntegracionTest`, `Oe4ConciliacionIntegracionTest`, `Conciliador`, `SuicheHttp`, `OyentesBackoffice`, `ManejadorErrores`,
`PersistenciaPagosJdbc` ni los records de eventos (`criterios-estaticos-r3.txt`).

### 10.4 Pruebas nuevas o ajustadas (N = 5 nuevas; 310 → 315)

Estímulo nuevo: `PAN_T11_REF_REPETIDA = "5425 2334 3010 9903"` (PAN de prueba público, distinto de los 20 de las rondas 1 y 2; la
precondición `losEstimulosSonPanesDistintosQueElDetectorVe` lo fija con el Luhn propio, el detector y el barrido de forma). La prueba
unitaria usa `4263 9826 4026 9299` (distinto de todos). Los ganchos se reinician en `finally` y la limpieza se verifica fuera.

| ID | Prueba | Qué exige |
|---|---|---|
| **T-11** (SONDA-RK5 convertida) | `TextoExternoSinPanIntegracionTest.elVerificadorNoLlevaAlLogElDetailDeLaBdConLaReferenciaDelSuiche` | El suiche devuelve la MISMA referencia con forma de PAN para tres operaciones: la 1.ª queda `CAPTURADO` con ella (R-O); la 2.ª y la 3.ª, escenario 13 con estado desconocido, quedan `EN_VERIFICACION`; la 3.ª se vuelve autorizado huérfano (fila `AUTORIZADO`, creada hace 10 min). `PagosApi.resolverEnVerificacion()` (lo que corre el worker) choca con el `UNIQUE` por **las dos ramas**. Exige: los dos pagos siguen donde estaban y sin referencia (flujo intacto); **en Windows** espera a que lleguen las **dos** `STATEMENT` del servidor (siguen al `DETAIL`, así una fuga no puede llegar tarde; en Linux el log del servidor no llega a la salida, ver RK-R3-5); **ninguna línea** de la salida con los dígitos del PAN (`salidaSinDigitos`); `SHOW log_error_verbosity` = `terse` (en las dos plataformas); los WARN `No se pudo verificar el pago <id>: DuplicateKeyException` y `No se pudo capturar el pago <id>: DuplicateKeyException` (correlación); control de `mensaje_suiche` (`t11-descon`, `autorizado`, tal cual); el PAN solo en `pago_tdc.referencia_suiche` del pago 1, por los dos oráculos. `finally`: limpia la fila y alinea o retira las operaciones del suiche falso (el archivo de hoy es de OE4) |
| **T-05d** (H2-02; mata MX5) | `…unKycAprobadoConCoincidenciaEnListasCreaLaAlertaAml04` | KYC `aprobado` con `coincideListaSanciones = true` ⇒ `KycResuelto(aprobado=true, true)` y **exactamente una** `AML-04-LISTAS` de nivel `alto`; control `aprobado` + `false` ⇒ ninguna, afirmado después de que terminan los oyentes |
| **T-05e** (H-R2-02) | `…unNegativoExplicitoDelProveedorNoCreaLaAlertaAunqueElMotivoMencioneSanciones` | `rechazado`, `false`, motivo «Sin coincidencia en listas de sanciones» (intacto en la respuesta) ⇒ **ninguna** alerta, afirmado después de que terminan los oyentes (el de backoffice sí se invoca) |
| T-05c y compatibilidad E-2 | Sin cambio | Cubren `true` con el motivo depurado (marcador) ⇒ alerta, y el JSON viejo sin el campo (`null`) + motivo con sanción ⇒ alerta |
| T-05 (ajuste) | `…elMotivoYLaReferenciaDelKycNoGuardanNiPublicanUnPan` | T-05b forzaba un resultado contradictorio (motivo «Coincidencia en listas de sanciones» con el indicador `false`, porque el doble lo ponía en `false` por omisión) y dependía de la vuelta al texto. Con la precedencia decidida, el proveedor que reporta sanciones lo hace con `true` (como el `…666` del doble): ahora fija `sancionesForzado = true`. El resto igual |
| **T-10** (ampliada; H2-03) | `…unEstadoDesconocidoDelSuicheNoLlegaAlLogNiAlMensaje` | Además: `mensaje_suiche.codigo_respuesta` de la consulta = `[omitido: ` (el marcador acotado), no el prefijo del PAN |
| **U-COD** | `ProcesadorPagoCodigoMensajeTest.unCodigoConFormaDePanQuedaComoMarcadorYLosDelContratoIntactos` | PAN contiguo, agrupado y con texto ⇒ `[omitido: `; `00`, `05`, `51`, `404`, `no_existe`, `autorizado`, `capturado`, `rechazado`, `reversado` intactos; `t11-desconocido` ⇒ `t11-descon`; CR/LF fuera; `null` se conserva |
| **T-12** (M-04; H-R2-04) | `…unNombreDeMasDe60CaracteresSeRegistraRecortadoA60` | 60 caracteres ⇒ tal cual; 61 ⇒ `201` y recortado a 60 en la fila, la sesión del registro, `GET /me` y la solicitud al proveedor KYC (fija lo documentado; no cambia el comportamiento) |

Conteo: 310 (ronda 2) + **5** = **315**: `TextoExternoSinPanIntegracionTest` 14 → 18 y `ProcesadorPagoCodigoMensajeTest` 1 (nueva).

### 10.5 Evidencia ejecutada (resultados reales)

Todas sobre el **árbol final** de la ronda 3. Evidencias en `2026-11-27-r02-texto-externo-evidencias/` con sufijo `-r3`.

| Verificación | Comando | Resultado real | Evidencia |
|---|---|---|---|
| Núcleo, Windows | `cd backend && mvnw.cmd -B verify` | **315 pruebas, 0 fallas, 0 errores, 1 omitida** (`EvaluacionLlmVivoTest`), BUILD SUCCESS, 01:54 min | `windows-verify-r3.txt` |
| Núcleo, Linux, orden por defecto | `./mvnw -B verify` en `eclipse-temurin:21-jdk`, `--user 1000:1000`, `TZ=America/Caracas`, copia efímera sin `backend/data` (`linux-r3.sh.txt`) | **315 / 0 / 0 / 1**, BUILD SUCCESS, 02:32 min (openjdk 21.0.13.1) | `linux-verify-r3.txt` |
| Núcleo, Linux, orden inverso | igual, con `-Dsurefire.runOrder=reversealphabetical` | **315 / 0 / 0 / 1**, BUILD SUCCESS, 02:10 min; `TextoExternoSinPanIntegracionTest` (con T-11) corre **antes** de `Oe4ConciliacionIntegracionTest` y de `SinPanIntegracionTest` | `linux-reverso-r3.txt` |
| Simuladores | — | **NO EJECUTADO**: no se tocaron en esta ronda (última corrida: ronda 2, 31/0/0/0) | — |
| PAN de los estímulos en la salida de la suite completa | `python -X utf8 -I barrer_salida.py <salida completa>` (30 PAN de las rondas 1, 2 y 3; literal y proyección de dígitos por línea) | **0** apariciones en las tres corridas (Windows 924 líneas, Linux 2 140 y 2 135) | cabecera de cada `*-r3.txt` |
| Mutantes | `python -X utf8 -I mutantes_r3.py <ids>` | **9/9 mueren** (§10.6) | `mutantes-r3/` |
| PostgreSQL 17 de `docker-compose.yml`, con y sin `terse` | `bash sonda-compose-r3.sh` (contenedor `postgres:17` sin puertos publicados; choque de `UNIQUE` con un valor con forma de PAN como parámetro ligado, como PgJDBC, y un control con el valor literal) | `terse` (`SHOW log_error_verbosity` = `terse`): **0** líneas del log del servidor con los dígitos tras el INSERT con parámetro (solo `ERROR` y `STATEMENT … ($1)`); por defecto: **1** (la línea `DETAIL: Key (referencia_suiche)=(…)`). El control literal cita el valor en la `STATEMENT` en los dos modos (el núcleo no arma SQL con literales) | `sonda-compose-r3.txt` |
| `docker compose config --quiet` | idem | Válido; el servicio `postgres` resuelve `command: [postgres, -c, log_error_verbosity=terse]` | — |
| Criterios estáticos | `cmp`/`diff` contra la foto de la ronda 2, `git status`/`git diff HEAD` | Todos cumplen (§10.3) | `criterios-estaticos-r3.txt` |
| Diff de la ronda 3 | `diff -ruN <foto ronda 2>/src backend/src` + `docker-compose.yml` | 8 archivos | `diff-ronda3-r3.txt` (contiene, como las fuentes de prueba, los PAN de prueba públicos de los estímulos) |

En las tres corridas del núcleo: `ArquitecturaTest` **6/0/0/0**, `Oe4ConciliacionIntegracionTest` **1/0/0/0** (500/500, 0 duplicados;
archivo sin diff), `ConciliacionHashInvalidoIntegracionTest` 5/0, `ConciliacionArchivoAjenoIntegracionTest` 4/0, `SuicheHttpLiquidacionTest`
27/0, `SuicheHttpConciliacionIntegracionTest` 2/0, `SinPanIntegracionTest` **21/0**, `DetectorPanTest` 10/0, `TextoNoConfiableTest` 9/0,
`TextoExternoSinPanIntegracionTest` **18/0**, `ProcesadorPagoCodigoMensajeTest` 1/0, `PagosTdcIntegracionTest` 9/0, `CumplimientoEIaIntegracionTest`
7/0 (`kycEnListaDeSancionesGeneraAlertaAmlEscalableAUnRos`, ruta del `…666` con `true`), `CofreProtectorIntegracionTest` 6/0. Mediciones
sin cambio: `TASA_FALSOS_POSITIVOS_R02 … fijos=0/63 …=0`, `RESIDUAL_RM_20 … 95.67% / 68.22% / 95.60%`.

### 10.6 Mutantes (cada uno en una copia del backend en el scratchpad, sin `backend/data`)

Generador: `-evidencias/mutantes-r3/mutantes_r3.py.txt` (copia `src`, `pom.xml`, `mvnw*` y `.mvn`, aplica la edición exacta, corre las
pruebas indicadas en modo `-o` y exige que **todas** las esperadas fallen y que Maven salga con error). En los logs se enmascaran las
secuencias de 4 o más dígitos.

| Mutante | Qué rompe | Pruebas que fallan (todas las esperadas) | Veredicto | Log |
|---|---|---|---|---|
| **M3-1a** | El WARN de la consulta (`:259`) vuelve a `e.getMessage()` | T-11, **en el oráculo de dígitos de la salida** (la línea con `Detail: Ya existe la llave (referencia_suiche)=(…)`) | **MUERE** | `M3-1a.txt` |
| **M3-1b** | El WARN de la captura de huérfanos (`:269`) vuelve a `e.getMessage()` | T-11, en el oráculo de la salida | **MUERE** | `M3-1b.txt` |
| **M3-1c** | Sin `log_error_verbosity=terse` en el PostgreSQL embebido | Windows: T-11, en el oráculo de la salida (las líneas `DETALLE:` que reenvía `EmbeddedPostgres`). Linux (`eclipse-temurin:21-jdk`, `mutante-linux.sh.txt`): T-11, en el `SHOW` (`expected: "terse"`) | **MUERE** en las dos | `M3-1c.txt`, `M3-1c-linux.txt` |
| **M3-2a** | AML-04 vuelve a la ronda 2 (`TRUE` **o** el texto) | T-05e (1 alerta en vez de 0) | **MUERE** | `M3-2a.txt` |
| M3-2b | AML-04 solo con el indicador (`null` ya no recurre al texto) | Compatibilidad E-2 (0 en vez de 1) | **MUERE** | `M3-2b.txt` |
| M3-2c | El texto manda (se ignora el indicador) | T-05c y T-05d | **MUERE** | `M3-2c.txt` |
| **MX5** (de Auditor-Claude, repetido) | El oyente vuelve a `if (!e.aprobado())` | T-05d | **MUERE** (en la ronda 2 sobrevivía) | `MX5.txt` |
| **M3-3a** | `codigoParaMensaje` vuelve al corte a 10 sin detectar | T-10 y `ProcesadorPagoCodigoMensajeTest` | **MUERE** | `M3-3a.txt` |
| M3-3b | La consulta vuelve a guardar `op.estado()` crudo | T-10 | **MUERE** | `M3-3b.txt` |

Resultado: **9/9 mueren** (M3-1c también en Linux). M3-1a, M3-1b y M3-1c se repitieron sobre el árbol final (después de agregar el
`SHOW` a T-11); los otros seis no dependen de ese ajuste.

### 10.7 Riesgos y observaciones para la mesa (ronda 3)

- **RK-R3-1 · T-11 llama a `resolverEnVerificacion()` sobre la BD compartida de la suite.** El worker está deshabilitado en el perfil
  de prueba (`application-test.yml`) y ninguna otra prueba lo llamaba; la llamada también resuelve los pagos `EN_VERIFICACION`/`AUTORIZADO`
  huérfanos que otras clases dejaron (como haría el worker). Ninguna prueba afirma sobre pagos ajenos después de terminar (OE4 afirma por
  su usuario); T-11 retira del suiche falso las dos operaciones que chocaron y alinea la capturada, así el archivo del día de OE4 no
  cambia. Las tres corridas (incluido el orden inverso, donde T-11 corre antes que OE4) quedan en verde.
- **RK-R3-2 · Residual del log del servidor con `terse`:** sigue la línea `ERROR` (sin valores para `UNIQUE`/`CHECK`) y la `STATEMENT`
  (con `$n`; `log_parameter_max_length_on_error` = 0 por defecto). El mensaje primario de algunos errores de entrada cita el valor
  (`invalid input syntax … "<valor>"`); con los parámetros tipados de `JdbcClient` no se conoce una ruta que lo provoque con texto
  externo. Un PostgreSQL de despliegue distinto del de `docker-compose.yml` debe configurarse igual. Declarado en `arquitectura.md` §8.
- **RK-R3-3 · `mensaje_suiche.codigo_respuesta` sin forma de PAN se guarda acotado, no como etiqueta fija.** Codex H-R2-03 proponía
  una lista de estados conocidos; la mesa pidió `paraEvidencia(…, 10)`. Queda un fragmento de < 13 dígitos posible (nunca un PAN ni su
  prefijo de 10). Declarado en R8 (T-27); lista permitida para la Sesión 4.
- **RK-R3-4 · Cambio de comportamiento de AML-04 (decidido, M-03):** un resultado contradictorio del proveedor (`false` con un motivo
  que habla de sanciones) ya no alerta; el cierre §5.4 lo trataba como residual del lado seguro. Ahora decide el indicador
  estructurado. T-05 se ajustó por eso (§10.4).
- **RK-R3-5 · El log del servidor embebido solo llega a la salida en Windows.** La primera corrida en Linux falló en T-11: con zonky en
  Linux, `pg_ctl` deja la salida del servidor fuera del log de la aplicación (solo se ve la de `initdb`), así que la espera de las dos
  `STATEMENT` nunca se cumplía. Se ajustó la prueba (no el código): la espera es solo en Windows y en las dos plataformas se exige
  `SHOW log_error_verbosity = terse`. En Linux el `DETAIL` del servidor tampoco llegaba al log de la aplicación antes de esta ronda; con
  `terse` tampoco queda en el log propio del servidor (sonda `postgres:17`).
- Las trazas de excepciones inesperadas (`ManejadorErrores` `log.error`, `WorkerPagos:44`, `CierreDiarioCofre:31`) siguen como el
  residual del cierre §5.6 (sin cambio).
- M-04: el recorte de nombres > 60 queda documentado y fijado por T-12; la alternativa `400 VALIDACION` sigue **PENDIENTE DE USUARIO**.

### 10.8 NO EJECUTADO (con su motivo)

- `cd mocks/simuladores && mvnw verify`: no se tocaron los simuladores ni su contrato de comportamiento (solo una nota del núcleo en
  `contrato-simuladores.md` §4); la última corrida es la de la ronda 2 (31/0/0/0).
- `python scripts/prueba_e2e.py` y `flutter run`: necesitan el núcleo en 8080 y los simuladores en 8090, puertos que la mesa prohíbe.
- `flutter analyze` / `flutter test`: la app no se tocó y otro paquete edita `mobile/`.
- `docker compose up` completo: usaría los puertos 8080/8090/5432; en su lugar, la sonda con `postgres:17` sin puertos y `docker
  compose config`.
- ZAP/DAST y GitHub Actions: dependen del push del usuario.

### 10.9 Cómo reproducir

```bash
# Windows (desde C:\dev\Fintech)
cd backend && mvnw.cmd -B verify
# Solo lo de esta ronda
cd backend && mvnw.cmd -B test -Dtest='TextoExternoSinPanIntegracionTest,ProcesadorPagoCodigoMensajeTest'
# Linux (como CI), orden por defecto e inverso (-evidencias/linux-r3.sh.txt)
bash linux.sh linux-verify-r3.txt linux-verify-r3.crudo.txt "titulo" verify
bash linux.sh linux-reverso-r3.txt linux-reverso-r3.crudo.txt "titulo" verify -Dsurefire.runOrder=reversealphabetical
# PAN de los estímulos en la salida completa: python -X utf8 -I barrer_salida.py <salida-completa.txt>  (-evidencias/barrer_salida-r3.py.txt)
# Mutantes: python -X utf8 -I mutantes_r3.py todos   (-evidencias/mutantes-r3/mutantes_r3.py.txt)
# PostgreSQL de docker-compose con y sin terse: bash sonda-compose-r3.sh   (-evidencias/sonda-compose-r3.sh.txt)
```

## 11. Retoques triviales (CLAUDE.md §6) — retoque declarado RC.5

Aplicado por el Carpintero el 2026-11-28, tal como lo define `2026-11-27-r02-texto-externo-cierre.md` RC.5. Solo cambian prosa y
comentarios: ningún campo, tipo, código de error, aserción ni línea ejecutable. Por eso va directo, sin nueva doble auditoría.

| # | Hallazgo | Archivo | Cambio aplicado |
|---|---|---|---|
| RT-1a | Z-03 | `docs/arquitectura.md:131` | "y los cuatro nombres del titular, que además van al proveedor KYC" → "y los cuatro nombres del titular (solo `primerNombre` y `primerApellido` van además al proveedor KYC, en mayúsculas)" |
| RT-1b | Z-02 | `docs/arquitectura.md:131` | "su propio log, que el binario embebido reenvía al de la aplicación, omite el `DETAIL`" → "su propio log omite el `DETAIL` (en Windows el binario embebido lo reenvía al de la aplicación; en Linux, como en CI, no llega a la salida y T-11 fija el ajuste con `SHOW`: RK-R3-5)" |
| RT-2 | Z-03 | `docs/contrato-api.md:60` | "(y sale en la `Sesion`, …)" → "(y, si es `primerNombre` o `primerApellido`, sale así en la `Sesion`, en `/me` y hacia el KYC)" |
| RT-3 | Z-02 | `2026-11-26-s3-stride-owasp.md:147` (T-14) | Agregados "*(cerrado por `2026-11-27-r02`, ver la actualización al final de esta celda)*" y "(en Windows el binario embebido lo reenvía al log de la aplicación; en Linux no llega a la salida, RK-R3-5)". `SincronizacionProgramada` y `/error` no se tocaron (siguen abiertos) |
| RT-4 | Z-01 | `2026-11-26-s3-stride-owasp.md:130` (T-27) | Agregada al final de la celda: "Prueba contra la BD solo para la consulta (T-10); autorización, captura y reverso quedan fijados por la revisión del código y el helper (`ProcesadorPagoCodigoMensajeTest`); T-10b queda para la Sesión 4 (H3-01)" |
| RT-5 | Z-04 | `TextoExternoSinPanIntegracionTest.java:505-506` y `:536` | Javadoc: "T-05b (RK-2, M-03): el motivo real de sanciones se conserva intacto; la alerta {@code AML-04-LISTAS} la crea el indicador {@code coincideListaSanciones = true}." Línea 536: "// T-05b (M-03): la alerta AML por listas la decide el indicador (true); el motivo real no se toca" |

Nota sobre el diff: `TextoExternoSinPanIntegracionTest.java` es un archivo nuevo sin seguimiento (`??`) y los tres `.md` ya tenían
cambios previos sin commit de este paquete, así que `git diff` muestra todo el paquete, no solo estas líneas. El cambio de RC.5 se
limita a los reemplazos de la tabla (cada texto de origen se verificó con conteo exacto = 1 antes de reemplazarlo).

**Verificación real** (2026-11-28, Windows, `cd backend && mvnw.cmd -B -o test -Dtest=TextoExternoSinPanIntegracionTest`):

```
[INFO] Tests run: 18, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 20.25 s -- in ve.impulsatech.ahorramas.TextoExternoSinPanIntegracionTest
[INFO] Tests run: 18, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

Las dos líneas `ERROR: llave duplicada viola restricción de unicidad «pago_tdc_referencia_suiche_key»` de la salida son las que provoca
T-11 a propósito, ya con `terse` (sin `DETAIL`). `mvnw.cmd -B verify` completo: NO EJECUTADO en este retoque (no cambia código
ejecutable; la suite completa queda para CI tras el commit, P-13).
