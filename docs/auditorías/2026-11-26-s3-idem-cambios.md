# 2026-11-26-s3-idem · Entrega del Carpintero-D: `Idempotency-Key` como UUID canónico (U-31) y cédulas …666 en pruebas (R4-05)

| Campo | Valor |
|---|---|
| Estado | `EN_DOBLE_AUDITORIA` |
| Origen | **U-31** (`2026-11-26-s3-decisiones.md`): Codex H-06 (ALTO, `-seg-auditoria-codex.md` «Ronda 4 (final)») + Auditor-Claude R6-01 (BAJO, `-concil-auditoria-claude.md` «Ronda 6 (final)»). **R4-05** (Líder, `-seg-cierre.md` §11.4) |
| Autor | Carpintero-D (subagente Claude) |
| Fecha | 2026-11-27 |
| Auditoría | Re-auditoría corta doble (U-31). Toca pagos, conciliación, contratos y R-02 → listado obligatorio de CLAUDE.md §6 |
| Commit/push | Ninguno (U-29) |
| Migraciones | Ninguna |

> **Auditor externo (Codex): no leas 2026-11-26-s3-idem-auditoria-claude.md antes de emitir tu veredicto.**

No me auto-apruebo: lo que sigue es lo que cambié y lo que ejecuté.

## 1 · Contexto leído

- `CLAUDE.md` (§4, §6, §7, §8) y `AGENTS.md` completos; `README.md`, `PRODUCT.md`, `DESIGN.md` (cabecera; la UI no cambia).
- `docs/arquitectura.md` (R-14…R-19), `docs/contrato-api.md` (Convenciones, §4 pagos TDC, §9 conciliación), `docs/contrato-simuladores.md` §3.
- `2026-11-26-s3-contexto-mesa.md` §8 (incidente `backend/data/`), §6/§10; `2026-11-26-s3-decisiones.md` (U-28, U-29, **U-31**, acción R4-05).
- `-seg-auditoria-codex.md` «Ronda 4 (final)» (H-06), `-concil-auditoria-claude.md` «Ronda 6 (final)» (R6-01, UUID `18464838-9567-4476-8306-146552757196`),
  `-concil-cierre.md` §12, `-seg-cierre.md` §11 (§11.1 H-06, §11.4 R4-05).
- Código: `PagosController`, `ServicioPagos`, `PagoTdc`, `ControlesPago`, `Conciliador`, `ServicioConciliacion`, `SuicheHttp`, `DetectorPan`,
  `TextoNoConfiable`, `ManejadorErrores`, `ErrorNegocio`, `V4__pagos.sql` (`clave_idempotencia VARCHAR(64) UNIQUE`, `registro_liquidacion.referencia`
  mutable, `mensaje_suiche`/historial append-only); pruebas `SuicheHttpLiquidacionTest`, `SuicheHttpConciliacionIntegracionTest`,
  `PagosTdcIntegracionTest`, `PagosDominioTest`, `SinPanIntegracionTest` (barrido), `ConciliacionHashInvalido/ArchivoAjenoIntegracionTest`,
  `SistemasExternosFalsos`, `PruebaIntegracion`, `scripts/prueba_e2e.py`; simulador `KycService` (…666 y …000) y `SuicheService`.
- App: `lib/features/pagos/domain/intento_pago.dart` (genera `const Uuid().v4()`), `http_pagos_repository.dart`, `lib/fake/fake_api.dart`,
  `test/data/idempotencia_test.dart`, `test/fake/fake_api_test.dart`. No hay DTO que cambiar (no hay campos nuevos).

## 2 · Qué cambié y por qué

### 2.1 U-31 · creación del pago

- **Nuevo `pagos/dominio/ClaveIdempotencia.java`** (dominio puro). `esUuidCanonico` = `[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}`
  (coincidencia completa, ASCII, cualquier versión). `exigir(cabecera)`: recorta extremos (como antes); ausente/blanco ⇒ `IDEMPOTENCY_KEY_REQUERIDA`
  (sin cambio); presente y no canónica ⇒ **`400 IDEMPOTENCY_KEY_INVALIDA`** (`Tipo.VALIDACION`, código propio, `detalles` vacío, mensaje sin el valor).
- **Supuesto declarado: "canónico" = minúsculas.** RFC 9562 emite minúsculas; Java, Dart (`uuid`) y Python generan minúsculas. Además
  `clave_idempotencia` es `UNIQUE` sensible a mayúsculas: admitir `ABC…` y `abc…` haría de un UUID dos claves y un reintento que cambie la caja
  duplicaría el pago (R-15). Llaves, `urn:uuid:`, sin guiones o con caracteres de más ⇒ 400.
- `ServicioPagos.java:80`: `ClaveIdempotencia.exigir` **antes** de `pagoPorClave` y de cualquier control ⇒ una clave inválida no crea pago, historial,
  auditoría, evento ni mensaje al suiche. `PagoTdc.java:32` aplica la misma regla como invariante del agregado (reemplaza el chequeo "1–64").
- **Lo que no cambia de R-15:** cabecera ausente ⇒ `IDEMPOTENCY_KEY_REQUERIDA` (lo sigue resolviendo `ManejadorErrores`); step-up `pin_otp` se exige
  antes (adaptador web); misma clave ⇒ `200` con el mismo pago; clave de otro usuario ⇒ `409`; `INSERT … ON CONFLICT`; timeout ⇒ consulta con la
  misma referencia. Cubierto por las pruebas existentes (`caminoFelizIdempotenteYPuntual`, `exigeIdempotencyKeyYStepUpConOtp`, OE4) y el E2E,
  **excepto** dos casos que no tenían prueba (corrección por AC-01/AC-02 de Auditor-Claude): "clave de otro usuario ⇒ 409" y "sin step-up
  `pin_otp` no hay efectos". Sus pruebas se agregaron en la Ronda 2 (E-1 / U-34, al final de este documento).
- La app ya genera UUID v4 en minúsculas (`intento_pago.dart:20`); ahora hay prueba de que 1 000 claves generadas pasan la gramática del contrato.

### 2.2 U-31 · conciliación (`SuicheHttp.registro()`, `:240-251`)

- `referencia`: se sigue leyendo como texto opcional (≤ 64); si está presente debe ser `ClaveIdempotencia.esUuidCanonico` ⇒ si no, 502
  `FORMATO_INVALIDO` sin persistir (rama de hash válido, igual que el resto de la validación estricta). **Ya no** se le aplica `DetectorPan`.
  `null` sigue valiendo (caso 15, contrato vigente; el `Conciliador` empareja por `referenciaSuiche` y usa la `referencia` solo como respaldo).
- `referenciaSuiche`: conserva la guarda E-15 (`DetectorPan.contienePan` ⇒ 502).
- Un PAN (contiguo o agrupado) en `referencia` sigue dando 502: no es un UUID canónico.

### 2.3 Contratos y docs (en su ruta)

- `docs/contrato-api.md`: Convenciones (gramática, códigos 400 y su porqué), lista de códigos (`IDEMPOTENCY_KEY_INVALIDA`), §4 `POST /pagos-tdc`
  (orden: step-up → gramática → reintento; sin efectos), §9 (`referencia` ausente o UUID canónico, sin heurística de PAN; `referenciaSuiche` con
  la guarda).
- `docs/contrato-simuladores.md` §3: `referencia` = UUID canónico; "forma esperada" del archivo actualizada.
- `docs/arquitectura.md` fila R-15: la clave es un UUID canónico validado al crear y en la liquidación.

### 2.4 App (paridad `FakeApi`)

- `fake_api.dart` `pagar`: mismo orden que el núcleo (clave en blanco ⇒ `IDEMPOTENCY_KEY_REQUERIDA` → step-up → gramática ⇒ `400
  IDEMPOTENCY_KEY_INVALIDA` → reintento → KYC/controles). Recorte igual al `String.trim()` de Java (solo ≤ U+0020). **Cambio de orden declarado:**
  antes el `FakeApi` buscaba el reintento **antes** del step-up; el núcleo exige step-up primero, así que ahora coinciden. Las pruebas que usaban
  `'k'`, `'k-77'`, `'x'` pasan a UUID.

### 2.5 Dobles de prueba ajustados (no la lógica del simulador)

- `SuicheHttpLiquidacionTest`: las referencias `R-1`/`R-2` de los archivos de prueba pasan a UUID canónicos (`3f2a9c1e-…`, `a1b2c3d4-…`). Sin esto,
  los negativos de los casos 9–14 y 25 pasarían **por la razón equivocada** (la referencia inválida) y dejarían de probar lo suyo.
- `PagosDominioTest`: claves `"clave-"+monto` y `"k"` ⇒ UUID (`nameUUIDFromBytes`/`randomUUID`).
- **No los toqué (no pasan por el adaptador):** `ConciliacionHashInvalidoIntegracionTest:212-213` (`PREVIO-1/2`) arma `RegistroArchivo` al nivel
  del **puerto** (salta `SuicheHttp`), por eso no le afecta. Lo reporto: representa una salida que el adaptador ya no produciría; no cambia lo
  que esa prueba verifica (cuarentena de una fila previa).
- El simulador real (`SuicheService`) devuelve como `referencia` la clave que recibe: con la app/E2E ya son UUID. Sus 31 pruebas no cambian.

### 2.6 R4-05

- `PruebaIntegracion.registrar` (`:49-52`): vuelve a sortear si `cedula % 1000 == 666` (el KYC falso solo rechaza …666).
- `scripts/prueba_e2e.py` (`:89-91`): vuelve a sortear si termina en **666 o 000**. **Ampliación declarada:** el `KycService` real del simulador
  también rechaza …000 ("prueba de vida", `KycService.java:46`), misma clase de falso rojo para H-17. No toqué producción ni el simulador.
- E2E: **un paso nuevo** (U-31): `Idempotency-Key: no-es-un-uuid` ⇒ 400 `IDEMPOTENCY_KEY_INVALIDA` y el listado de pagos no crece. El E2E pasa de
  **34 a 35** comprobaciones (los auditores que usen el proxy deben esperar 35).

## 3 · Archivos

| Archivo | Cambio |
|---|---|
| `backend/src/main/java/ve/impulsatech/ahorramas/pagos/dominio/ClaveIdempotencia.java` | **Nuevo** |
| `backend/src/main/java/ve/impulsatech/ahorramas/pagos/dominio/PagoTdc.java` | `:32`, `:39` |
| `backend/src/main/java/ve/impulsatech/ahorramas/pagos/aplicacion/ServicioPagos.java` | import `:24`, `:79-80` |
| `backend/src/main/java/ve/impulsatech/ahorramas/pagos/adaptador/salida/externos/SuicheHttp.java` | import `:22`, javadoc `:229-235`, `:240-251` |
| `backend/src/test/java/ve/impulsatech/ahorramas/pagos/dominio/ClaveIdempotenciaTest.java` | **Nuevo** (3 pruebas) |
| `backend/src/test/java/ve/impulsatech/ahorramas/pagos/dominio/PagosDominioTest.java` | claves UUID + caso `INVALIDA` |
| `backend/src/test/java/.../pagos/adaptador/salida/externos/SuicheHttpLiquidacionTest.java` | referencias UUID; `caso26`, `caso27` |
| `backend/src/test/java/.../pagos/adaptador/salida/externos/SuicheHttpConciliacionIntegracionTest.java` | sobrecarga `cuerpo(…, referencia, …)`; prueba nueva con adaptador real + servicio + PostgreSQL |
| `backend/src/test/java/ve/impulsatech/ahorramas/PagosTdcIntegracionTest.java` | prueba nueva `unaIdempotencyKeyQueNoEsUnUuidCanonicoEs400SinCrearNada` |
| `backend/src/test/java/ve/impulsatech/ahorramas/soporte/PruebaIntegracion.java` | R4-05 |
| `scripts/prueba_e2e.py` | R4-05 + paso U-31 |
| `mobile/ahorra_mas_app/lib/fake/fake_api.dart` | paridad U-31 |
| `mobile/ahorra_mas_app/test/data/idempotencia_test.dart` | 2 pruebas nuevas; clave UUID |
| `mobile/ahorra_mas_app/test/fake/fake_api_test.dart` | claves UUID |
| `docs/contrato-api.md`, `docs/contrato-simuladores.md`, `docs/arquitectura.md` | §2.3 |

Varios de estos archivos ya tenían cambios sin commit de otros paquetes: el `git diff` del árbol incluye esos cambios; los míos son los descritos arriba.

## 4 · Evidencia ejecutada (resultados reales)

Logs en `docs/auditorías/2026-11-26-s3-evidencias/idem/`.

| # | Comando / escenario | Resultado |
|---|---|---|
| 1 | `cd backend && mvnw.cmd -o -B test` (suite completa, perfil `test`, PG embebido temporal) | **BUILD SUCCESS · 267 ejecutadas, 0 fallos, 0 errores, 1 omitida** (`EvaluacionLlmVivoTest`). `ArquitecturaTest` 6/6, **OE4 1/1**, `SinPanIntegracionTest` 15/15, `PagosTdcIntegracionTest` 6/6, `SuicheHttpLiquidacionTest` 27/27, `SuicheHttpConciliacionIntegracionTest` 2/2, `ClaveIdempotenciaTest` 3/3, `DetectorPanTest` 9/9, cuarentena 5/5, archivo ajeno 4/4. 1:18 min. `idem-backend-mvnw-test-suite-completa.log.txt` |
| 2 | Mutantes (`idem-mutantes.py.txt`: aplica, corre 5 clases, restaura y compara byte a byte) | **Los 4 mueren**, archivo restaurado = original en los 4. **M-U31a** (sin gramática al crear): 3 fallos (`PagosTdcIntegracionTest:95` — con `4111111111111111` como clave **se creó un pago CAPTURADO**, `ClaveIdempotenciaTest:63`, `PagosDominioTest:62`). **M-U31b** (sin gramática en `referencia`): 3 (`caso25`, `caso26`, integración `:148`, día 2025-08-01). **M-U31c** (vuelve `DetectorPan` sobre `referencia`): 2 (`caso27`, integración `:159` "ya no es 502" ⇒ recibió 502). **M-U31d** (`(?i)`, mayúsculas): 4. Logs `idem-mutante-*.log.txt` |
| 3 | Orden `SuicheHttpConciliacionIntegracionTest` → `SinPanIntegracionTest` (`-Dsurefire.runOrder=reversealphabetical`) | 17/17 verdes: la prueba nueva no contamina el barrido. **Control sin la limpieza** (`UPDATE registro_liquidacion SET referencia = NULL` quitado): **5 fallos** en `SinPanIntegracionTest` (el oráculo propio marca el UUID de R6-01 en `registro_liquidacion.referencia`). Restaurado y comparado. `idem-orden-*.log.txt`, `idem-control-sin-limpieza.log.txt` |
| 4 | `cd mocks/simuladores && mvnw.cmd -B test` | **31/0/0/0**, BUILD SUCCESS. `idem-simuladores-mvnw-test.log.txt` |
| 5 | `flutter analyze` / `flutter test` | **No issues found** / **66 pruebas, All tests passed**. Mutante **M-F1** (`FakeApi` sin la gramática): falla la prueba U-31 de paridad; restaurado con `cmp`. `idem-flutter-*.log.txt` |
| 6 | E2E: `java -jar simuladores.jar --server.port=8090` y `java -jar nucleo.jar --spring.profiles.active=local --server.port=8080 --ahorra.base-datos-embebida.directorio=<scratchpad>\idem\e2e\run\pgdata --ahorra.base-datos-embebida.puerto=15610` con `AHORRA_ALMACEN_DIR=<scratchpad>\…\kyc`, cwd en el scratchpad; `python scripts/prueba_e2e.py` | **35/35 `[OK ]`, "TODO OK"**: idempotencia (200 mismo pago), paso nuevo U-31 (`400 IDEMPOTENCY_KEY_INVALIDA`, sin pago nuevo), timeout ⇒ consulta, `,77` ⇒ reverso, **conciliación `3 conciliados · 0 diferencias · procesado`** con E-15 y U-31 activos. Log del núcleo: 0 `ERROR`, 0 apariciones de `4111`. JAR SHA-256 `e0512451…` (núcleo), `c0154ccf…` (simuladores) |
| 7 | Apagado | Procesos java del E2E detenidos; el PostgreSQL embebido (datos en mi scratchpad, puerto 15610) sobrevivió al kill y lo detuve con `pg_ctl stop -D <scratchpad>/…/pgdata -m fast`. Al final: 0 escuchas en 8080/8090/15610 y ningún java/postgres míos |
| 8 | `backend/data/` antes y después | Listado de 1 238 archivos (mtime + tamaño) **idéntico** (`cmp`); 0 archivos posteriores a las 10:50. Nunca arranqué nada con cwd `backend/` en perfil local |

**Medición de R6-01 sobre la gramática:** 10 000 UUID con semilla fija 20261127 + nil + v3 + el UUID de R6-01 ⇒ todos canónicos
(`ClaveIdempotenciaTest`); la conciliación ya no depende de `DetectorPan` para la `referencia`, así que la tasa de bloqueo por UUID legítimo es 0 por
construcción (antes: 2/2 000 000 según AC).

**No ejecutado:** Actions/Semgrep/ZAP (sin push, U-29; Docker apagado); arranque `local,tls`/`docker` (el diff no toca configuración).

## 5 · Riesgos conocidos y decisiones para el Líder

1. **Residual R-02 aceptado por U-31 (no nuevo, pero hay que nombrarlo):** un UUID "canónico" solo de dígitos puede esconder un PAN agrupado
   4-4-4-4 (p. ej. `00000000-4111-1111-1111-111100000000`). (a) Al **crear** el pago: un cliente modificado podría mandarlo como clave y quedaría en
   `pago_tdc`, en la auditoría `PAGO_PENDIENTE` (`idempotencyKey`, append-only) y se enviaría al suiche. **Antes de U-31 era peor**: se aceptaba
   `4111111111111111` tal cual (M-U31a lo demuestra). (b) En la **conciliación**: un suiche hostil podría meter esa forma en `referencia` y ahora
   llega a `registro_liquidacion.referencia` (mutable); antes E-15 la bloqueaba. Es el costo explícito de U-31 (disponibilidad del día frente a una
   heurística con falsos positivos). Si se quiere cerrar: registrar la clave en la auditoría con `TextoNoConfiable.paraEvidencia`, o exigir además
   que la `referencia` del archivo coincida con una clave existente. No lo hice: fuera de U-31. Propongo R8.
2. **Falsos positivos del oráculo de prueba:** el barrido de `SinPanIntegracionTest` marca UUID solo de dígitos (≈ 7,5·10⁻⁷ de los v4). Por eso la
   prueba nueva limpia la `referencia` que escribe. Si un barrido se corriera sobre una BD de demo/E2E podría dar un falso rojo (análogo a R4-06).
3. **Clientes con claves no UUID** (o UUID en mayúsculas) reciben ahora 400. La app propia ya cumple; un pago **previo** creado con una clave no UUID
   ya no se puede "reintentar" con esa clave (400 en vez de 200). Las BD de demo creadas por la app/E2E solo tienen UUID en minúsculas.
4. El orden step-up → gramática hace que una clave inválida sin step-up responda 401, no 400 (igual que antes para el resto de validaciones del cuerpo de negocio).

## 6 · Cómo reproducir

    cd backend && mvnw.cmd -o -B test
    cd backend && mvnw.cmd -o -B test -Dtest=ClaveIdempotenciaTest,PagosDominioTest,SuicheHttpLiquidacionTest,PagosTdcIntegracionTest,SuicheHttpConciliacionIntegracionTest -Dsurefire.failIfNoSpecifiedTests=false
    python -I docs/auditorías/2026-11-26-s3-evidencias/idem/idem-mutantes.py.txt     (copiarlo a .py; restaura solo)
    cd mocks/simuladores && mvnw.cmd -B test
    cd mobile/ahorra_mas_app && flutter analyze && flutter test
    E2E: JARs copiados al scratchpad, cwd en el scratchpad, BD embebida nueva (ver fila 6); nunca desde backend/ en perfil local.

---

## Ronda 2 (E-1 / U-34) · solo pruebas · Carpintero-F · 2026-11-27

Corrección E-1 de `-idem-cierre.md` §3 (U-34). **Producción sin cambios** (núcleo y simuladores, sha256 idéntico); en la app, el único cambio de
`lib/` es un **comentario** de `fake_api.dart` (AC-04). No me auto-apruebo. Commit/push: ninguno (U-29).

### R2.1 · Qué agregué

| Ítem | Dónde | Qué fija |
|---|---|---|
| **(a) AC-01 · R-15** | `backend/src/test/java/ve/impulsatech/ahorramas/PagosTdcIntegracionTest.java:129` `reusarLaClaveDeOtraPersonaEs409SinCrearPagoNiExponerElAjeno` | A paga con K (201). B (otro `preparar()`, con su step-up `pin_otp`) paga con la **misma** K y otro monto ⇒ **409 `CONFLICTO`**; el cuerpo no trae `idPago`, `montoCts`, `estado`, `historial`, `referenciaSuiche` ni `comisionCts` (ni el monto ni `CAPTURADO` en texto); **0 pagos** y 0 auditorías `PAGO_PENDIENTE` de B; 1 sola fila con K; la fila del pago de A (usuario, monto, comisión, estado, ref. suiche, `fecha_hora_actualizacion`) y su historial **sin cambios**; `capturasPorReferencia[K] = 1`; el listado de B vacío |
| **(b) AC-02 · R-16** | mismo archivo `:171` `sinStepUpPinOtpNoHayNingunEfectoDelPago` (+ ayudante `:212` `efectosDelUsuario`) | UUID válido **sin** step-up y otro con step-up de **solo PIN** ⇒ 401 `STEP_UP_REQUERIDO` (`nivelRequerido=pin_otp`) y **[pagos, historial, mensajes al suiche, auditorías] = [0, 0, 0, 0]** del usuario; ninguna de las claves en `pago_tdc` ni en `suiche.ops` (0 llamadas al suiche falso). Luego el orden step-up → gramática: `no-es-un-uuid` sin step-up ⇒ **401, no 400**. **Control** al final: la misma clave con `pin_otp` ⇒ 201 y los cuatro contadores > 0 (las consultas no son vacías por construcción) |
| **(c) AC-03 · paridad `FakeApi`** | `mobile/ahorra_mas_app/test/data/idempotencia_test.dart:206` | Pagar con `uuid` y `pin_otp` ⇒ ok; repetir el **mismo** `uuid` con un token de **solo PIN** y con un token inexistente ⇒ 401 `STEP_UP_REQUERIDO` (no el pago existente); sin pago nuevo ni débito; control: con `pin_otp` devuelve el mismo `idPago` |
| **(d) AC-06** | `PagosTdcIntegracionTest.java:228` `elLargoMaximoDeLaClaveCoincideConElEsquema` | `PagoTdc.LARGO_MAXIMO_CLAVE` == `information_schema.columns.character_maximum_length` de `pagos.pago_tdc.clave_idempotencia` == 64, y el UUID canónico (36) cabe. La constante deja de ser código muerto sin tocar `main` |
| **(e) AC-04 / AC-01 texto** | `mobile/ahorra_mas_app/lib/fake/fake_api.dart:1186-1189` (comentario) y §2.1 de este documento | El comentario ya no dice "mismo orden que el núcleo": declara la diferencia de la cabecera presente y **vacía** (FakeApi 400 `REQUERIDA` antes del step-up; núcleo 401) y que va a R8. §2.1 ya no afirma una cobertura que no existía |

### R2.2 · Evidencia ejecutada (resultados reales)

Evidencias en `docs/auditorías/2026-11-26-s3-evidencias/idem/` (prefijo `idem-e1-`).

| # | Comando | Resultado |
|---|---|---|
| 1 | `cd backend && mvnw.cmd -o -B test` (perfil `test`, PG embebido temporal) | **BUILD SUCCESS · 270 ejecutadas, 0 fallos, 0 errores, 1 omitida** (`EvaluacionLlmVivoTest`), 1:29 min. `ArquitecturaTest` 6/6, `Oe4ConciliacionIntegracionTest` 1/1, `PagosTdcIntegracionTest` **9/9** (6 + 3 nuevas). `idem-e1-backend-mvnw-test-suite-completa.log.txt` |
| 2 | `flutter analyze` / `flutter test` | **No issues found** / **67 pruebas, All tests passed** (66 + 1). `idem-e1-flutter-analyze.log.txt`, `idem-e1-flutter-test.log.txt` |
| 3 | Mutantes (`idem-e1-mutar_e1.py.txt`) sobre una **copia** del árbol en el scratchpad (`tar` sin `backend/data`, `target`, `build`, `.dart_tool`); aplica, corre `PagosTdcIntegracionTest` (núcleo) o `test/data/idempotencia_test.dart` (app), restaura y compara sha256 | **Los 4 mueren; restaurado = original en los 4.** **M-AC1** (`ServicioPagos.repetido`: `if (false)`) ⇒ falla `:145`: B recibió **200 con el pago de A** (`idPago`, monto 1 500 000, `CAPTURADO`, historial). **M-AC2** (`PagosController`: `stepUp.exigir` **después** de `pagos.pagar`) ⇒ falla `:188` con efectos **[2, 6, 4, 2]** (2 pagos, 6 filas de historial, 4 mensajes al suiche, 2 auditorías creados antes del 401). **M-AC4** (`FakeApi`: reintento antes del step-up) ⇒ "Expected: throws … 401 STEP_UP_REQUERIDO · Actual: emitted Pago". **M-AC6** (extra: `LARGO_MAXIMO_CLAVE = 65`) ⇒ falla `:233`. `idem-e1-mutante-M-AC{1,2,4,6}.log.txt`, `idem-e1-mutantes-resumen.txt` |
| 4 | sha256 de `backend/src/main`, `mocks/simuladores/src/main` y `mobile/ahorra_mas_app/lib` (269 archivos) antes y después | **268 idénticos.** Único distinto: `fake_api.dart` (`a4acf1a6…` → `2c43a046…`). Reconstruyendo el archivo con el comentario anterior se obtiene exactamente `a4acf1a62c8402c13c0df10d1dd731fe31a315376a66b0c6790fd9f0aa2382a2` ⇒ el cambio es **solo el comentario** |
| 5 | `backend/data/` (1 238 archivos, mtime + tamaño) antes y después | **Idéntico** (`cmp`). Ningún arranque desde `backend/` en perfil local; ningún java/postgres vivo al terminar |

**Primera versión de (b), descartada y declarada:** el primer borrador comprobaba los tres 401 antes de contar efectos; M-AC2 moría, pero por la
aserción de orden (la clave inválida daba 400), no por la de efectos. Reordené la prueba (primero claves válidas + conteo, después el orden) para
que el conteo sea el que mata a M-AC2; el log de la fila 3 es de la versión final.

### R2.3 · Criterios de aceptación de `-idem-cierre.md` §3

1. M-AC1 ⇒ falla (a): **cumplido**. 2. M-AC2 ⇒ falla (b): **cumplido**. 3. M-AC4 ⇒ falla (c): **cumplido**. 4. Suite 270/0/0 y Flutter verde:
**cumplido**. 5. sha256 de producción del núcleo sin cambios; en `fake_api.dart` solo el comentario: **cumplido**.
Re-verificación independiente: Auditor-Claude en H-17. Tope del paquete: **`PENDIENTE_DE_AUDITORIA_EXTERNA`** (U-32).

### R2.4 · Cómo reproducir

    cd backend && mvnw.cmd -o -B test -Dtest=PagosTdcIntegracionTest -Dsurefire.failIfNoSpecifiedTests=false
    cd mobile/ahorra_mas_app && flutter test test/data/idempotencia_test.dart
    python -I idem-e1-mutar_e1.py <copia-del-árbol-en-el-scratchpad> <dir-de-logs> [M-AC1 M-AC2 M-AC4 M-AC6]   (copiarlo a .py; se niega a correr fuera de un scratchpad)
