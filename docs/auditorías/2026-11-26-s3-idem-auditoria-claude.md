# 2026-11-26-s3-idem · Auditoría interna (Auditor-Claude): `Idempotency-Key` como UUID canónico (U-31) y cédulas …666 (R4-05)

| Campo | Valor |
|---|---|
| Tema | U-31 (Codex H-06 + AC R6-01) y R4-05 |
| Fecha | 2026-11-27 |
| Auditor | Auditor-Claude (subagente interno, independiente del Carpintero-D) |
| Independencia | **No leí** `2026-11-26-s3-idem-auditoria-codex.md` antes de este veredicto |
| **Veredicto** | **APROBADO CON OBSERVACIONES** sobre el diff U-31/R4-05: no encontré CRÍTICO ni ALTO, y el diff no tiene MEDIO propio. Hay **dos MEDIO preexistentes fuera del diff** (AC-01, AC-02, según AGENTS §4.5): son pruebas que faltan para R-15 (409 entre personas) y para R-16 (step-up sin efectos). El código se comporta bien en ambos casos: lo verifiqué ejecutando. Además, `cambios.md` §2.1 dice que el 409 está cubierto, y no lo está. Hay que cerrar los dos MEDIO con prueba (unas 20 líneas, sin tocar producción) o dejarlos aceptados en R8 (U-28). |
| Conteo | CRÍTICO 0 · ALTO 0 · MEDIO 2 (preexistentes) · BAJO 4 · INFO 3 |
| Commit/push | Ninguno |

## 1 · Alcance revisado

Diff real del paquete (el árbol tiene además cambios sin commit de otros paquetes; audité lo que describe `-idem-cambios.md` §3 y sus vecinos):

- `backend/.../pagos/dominio/ClaveIdempotencia.java` (nuevo), `PagoTdc.java:27-41`, `aplicacion/ServicioPagos.java:77-123`,
  `adaptador/entrada/web/PagosController.java:53-60`, `adaptador/salida/externos/SuicheHttp.java:229-258`.
- Vecinos: `DetectorPan.java`, `TextoNoConfiable.java`, `Conciliador.java:41-84`, `ServicioConciliacion`, `PersistenciaPagosJdbc.java:88-113,206-209`,
  `ProcesadorPago.java:74-158`, `ManejadorErrores.java:30-58`, `ErrorNegocio.java`, `V4__pagos.sql:52`.
- Pruebas: `ClaveIdempotenciaTest`, `PagosDominioTest`, `SuicheHttpLiquidacionTest` (casos 25-27), `SuicheHttpConciliacionIntegracionTest`,
  `PagosTdcIntegracionTest`, `PruebaIntegracion.registrar`, `SinPanIntegracionTest` (barrido), `Oe4ConciliacionIntegracionTest`.
- App: `lib/fake/fake_api.dart:1167-1245`, `lib/features/pagos/domain/intento_pago.dart`, `test/data/idempotencia_test.dart`, `test/fake/fake_api_test.dart`.
- Simulador (solo lectura): `SuicheService.java`, `SuicheController.java`, `KycService.java:46`.
- Docs: `docs/contrato-api.md:17-29,226-232,318-328`, `docs/contrato-simuladores.md` §3, `docs/arquitectura.md` fila R-15, `scripts/prueba_e2e.py:89-91,191-196`.

## 2 · Contexto leído

`CLAUDE.md` (§4.4, §4.10, §6, §8), `AGENTS.md` (§2, §3, §4.5), `README.md`, `docs/arquitectura.md` (R-14…R-19), `docs/contrato-api.md` (Convenciones, §4,
§9), `docs/contrato-simuladores.md` §2-§3, `2026-11-26-s3-decisiones.md` (U-28, U-31, R4-05, U-30/E-17), `-seg-auditoria-codex.md` «Ronda 4
(final)» (H-06), `-concil-auditoria-claude.md` «Ronda 6 (final)» (R6-01), `2026-11-26-s3-idem-cambios.md` y los logs de
`2026-11-26-s3-evidencias/idem/` (los cotejé: E2E 35 `[OK ]`, suite 267/0/0/1). `PRODUCT.md` y `DESIGN.md` solo los consulté: no hay cambio de UI.
`Documentos/` no lo consulté porque el cambio no toca el modelo E-R ni el C4.

## 3 · Evidencia ejecutada

Todo corrió en mi copia aislada `scratchpad/snap-idem-auditor-claude` (la comparé con `diff -rq` contra el árbol principal: `backend/src`, `mocks/simuladores/src`,
`mobile/.../lib` y `test`, `scripts` y los 3 docs son **idénticos**). Los logs están en `scratchpad/idem-aud-claude/`.

| # | Comando / escenario | Resultado real |
|---|---|---|
| 1 | `cd backend && mvnw.cmd -o -B test` | **BUILD SUCCESS · 267 ejecutadas, 0 fallos, 0 errores, 1 omitida** (`EvaluacionLlmVivoTest`). `ArquitecturaTest` 6/6, **OE4 1/1**, `SinPanIntegracionTest` 15/15, `PagosTdcIntegracionTest` 6/6, `SuicheHttpLiquidacionTest` 27/27, `SuicheHttpConciliacionIntegracionTest` 2/2, `ClaveIdempotenciaTest` 3/3, cuarentena 5/5, archivo ajeno 4/4. 1:25 min |
| 2 | `cd mocks/simuladores && mvnw.cmd -o -B test` | **31/0/0/0**, BUILD SUCCESS |
| 3 | `flutter pub get --offline && flutter analyze && flutter test` | **No issues found** · **66 pruebas, All tests passed** |
| 4 | Mutantes propios (`tools/mutantes.py`: aplica, corre, restaura y compara SHA-256; `cmp` final contra el árbol principal = idéntico) | **M-AC1** (`ServicioPagos.repetido` sin verificar dueño ⇒ otra persona recibe el pago ajeno): **SOBREVIVE a la suite completa 267/0** → AC-01. **M-AC2** (`PagosController`: step-up **después** del caso de uso ⇒ el pago se ejecuta y luego responde 401): **SOBREVIVE 267/0** → AC-02. **M-AC3** (`matches()`→`find()` en la gramática): **MUERE** (3 fallos: `ClaveIdempotenciaTest`, `SuicheHttpLiquidacionTest`, `PagosTdcIntegracionTest`). **M-AC4** (`FakeApi`: reintento antes del step-up, el orden anterior): **SOBREVIVE 66/0** → AC-03. **M-AC5** (`FakeApi` sin recorte): **MUERE**. Una primera tanda salió inválida porque `mvnw.cmd` no estaba en el PATH: la descarté y no la cuento |
| 5 | E2E, corrida 1: JARs construidos desde mi copia (núcleo SHA-256 `b01b6bcb…`, simuladores `4472d24a…`), simuladores en **18090**, núcleo en **18080** perfil `local`, BD embebida **nueva** en mi scratchpad (puerto 15620), `AHORRA_ALMACEN_DIR` en mi scratchpad; `python -I scripts/prueba_e2e.py --nucleo :18080 --simuladores :18090` | **35/35 `[OK ]`, "TODO OK"**. Paso U-31 `400 IDEMPOTENCY_KEY_INVALIDA` sin pago nuevo; conciliación `3 conciliados · 0 diferencias · procesado`. Log del núcleo: 0 `ERROR`, 0 apariciones de `4111`, 0 de `no-es-un-uuid` |
| 6 | Sonda propia `tools/sonda_idem.py` (misma corrida, dos usuarios nuevos A y B) | **Todo OK en R-15/R-16/U-31**: A con K ⇒ 201; reintento ⇒ 200 con el mismo pago; **B con la K de A ⇒ 409 `CONFLICTO`**, sin pago para B y sin `idPago` ni `montoCts` en la respuesta. K en mayúsculas ⇒ 400 `INVALIDA` (no devuelve el pago existente). Clave inválida sin step-up ⇒ **401** (el step-up va primero). Reintento con K sin step-up ⇒ 401. **UUID válido con step-up de solo PIN ⇒ 401 y 0 pagos nuevos.** Sin cabecera ⇒ 400 `REQUERIDA`; cabecera vacía con step-up ⇒ 400 `REQUERIDA`. **Dos cabeceras `Idempotency-Key` ⇒ 400 `INVALIDA`** (Spring las une con coma: antes U-31 eso era una clave opaca válida). Las 6 formas inválidas ⇒ 400 sin eco del valor y sin pago. **El suiche no tiene ninguna operación con esas referencias** (`GET /suiche/operaciones/{ref}` ⇒ `no_existe`; el control con K ⇒ `capturado`). Las últimas 200 auditorías no tienen rastro de las claves inválidas. Dato para la paridad: cabecera vacía **sin** step-up ⇒ **401** en el núcleo (ver AC-04) |
| 7 | Misma sonda: conciliación del día **después** de avanzar el reloj demo | 2 fallos de la sonda (`0 conciliados · 3 dif`, pagos `REVERSADO`). **No vienen de U-31.** El simulador fecha la operación con el reloj real (2026-11-27), así que la puse en el archivo del 2026-11-27, que ya estaba conciliado; el día demo 2026-11-28 quedó vacío ⇒ `falta_suiche` ⇒ reverso. Lo comprobé en `GET /suiche/liquidaciones/2026-11-27`: 6 registros, incluido `18464838-…`; el del 2026-11-28 tiene 0. Ver AC-08. Por eso hice la corrida 2 |
| 8 | E2E, corrida 2: BD y simuladores **nuevos** (puerto 15621), `tools/sonda_r6.py`: pagos con la clave **de R6-01** `18464838-9567-4476-8306-146552757196`, con el UUID solo de dígitos `00000000-4111-1111-1111-111100000000` y con un v4 de control; después se avanza un día | **`2026-11-27: 3 conciliados · 0 dif · procesado`, hash válido; los 3 pagos `CONCILIADO`.** Así **R6-01 queda cerrado de punta a punta con el simulador real**: un pago cuya clave es el UUID que el detector marcaba ya no bloquea el día. El residual también es real: el UUID que esconde `4111-1111-1111-1111` se acepta y aparece en `/backoffice/auditoria` y `/backoffice/pagos` (AC-05). `cadenaIntegra=true`. Log: 0 `ERROR` |
| 9 | Apagado | `Stop-Process` solo de los `java.exe` cuya línea de comando contiene `idem-aud-claude`; `pg_ctl stop -m fast` en mis dos `pgdata`. Al final: **0 java, 0 postgres míos y 0 escuchas en 18080/18090/15620/15621**. Nunca usé 8080/8090 |
| 10 | `backend/data/` | `find backend/data -newermt "2026-11-27 13:30"` ⇒ **0 archivos**. Nunca arranqué nada con cwd en `backend/` en perfil local |

**NO EJECUTADO:** los mutantes del Carpintero (`idem-mutantes.py.txt`) no los re-ejecuté porque escriben sobre rutas del árbol principal; solo coteje
sus logs y escribí mutantes propios. Tampoco ejecuté Actions, Semgrep ni ZAP (sin push, U-29; Docker apagado), ni los arranques `local,tls`/`docker`
(el diff no toca configuración). La app no la corrí en un emulador: no hay cambio de UI.

## 4 · Tabla de hallazgos

| ID | Severidad | Archivo:línea | Regla | Resumen |
|---|---|---|---|---|
| AC-01 | **MEDIO** (preexistente, fuera del diff) | `ServicioPagos.java:119`; falta en `PagosTdcIntegracionTest` | R-15, AGENTS §2.G | Ninguna prueba verifica que una persona que reusa la clave de otra reciba 409: M-AC1 sobrevive 267/0. `cambios.md` §2.1 dice que está cubierto |
| AC-02 | **MEDIO** (preexistente, fuera del diff) | `PagosController.java:56`; `PagosTdcIntegracionTest.java:65-81` | R-16 (step-up PIN+OTP), R-15 | Ninguna prueba verifica que un pago sin step-up `pin_otp` no tenga efectos: M-AC2 (ejecuta el pago y después da 401) sobrevive 267/0 |
| AC-03 | BAJO | `fake_api.dart:1191-1197`; `test/data/idempotencia_test.dart` | Paridad `FakeApi` (AGENTS §2.F) | El cambio de orden declarado (step-up antes del reintento) no tiene prueba: M-AC4 sobrevive 66/0 |
| AC-04 | BAJO | `fake_api.dart:1187-1191` | Paridad `FakeApi` | Con la cabecera presente pero vacía o en blanco y sin step-up, el núcleo responde 401 `STEP_UP_REQUERIDO` (medido) y el `FakeApi` responde 400 `IDEMPOTENCY_KEY_REQUERIDA` |
| AC-05 | BAJO (residual aceptado por U-31) | `ServicioPagos.java:106-107`; `SuicheHttp.java:244`; `PersistenciaPagosJdbc.java:206-209` | R-02 | Un UUID canónico solo de dígitos puede esconder un PAN agrupado: llega a `pago_tdc`, a la auditoría `PAGO_PENDIENTE` (append-only), al backoffice, al suiche y a `registro_liquidacion.referencia`. Antes de U-31 era peor |
| AC-06 | BAJO | `PagoTdc.java:27` | Limpieza | `LARGO_MAXIMO_CLAVE` ya no se usa (código muerto) |
| AC-07 | INFO | `SuicheHttp.java:244`; `SuicheController.java:41-51` | R-19 / U-21 | Una `referencia` fuera de contrato sigue bloqueando el día completo (502), igual que cualquier registro malformado |
| AC-08 | INFO (preexistente, fuera de alcance) | simulador `SuicheService` (reloj real) vs. reloj demo del núcleo | Demo | Un pago hecho **después** de avanzar el reloj demo cae en el archivo del día real y termina en `falta_suiche` ⇒ reverso automático |
| AC-09 | INFO (preexistente) | `SinPanIntegracionTest.java:130-165` | Pruebas | El barrido marca los UUID solo de dígitos: hay una probabilidad baja de falso rojo con claves aleatorias |

## 5 · Detalle por hallazgo

**AC-01 · MEDIO · preexistente · R-15 (otra persona ⇒ 409) sin prueba.**
- **Evidencia:** `ServicioPagos.repetido` (`:118-123`) es el único punto que impide que el usuario B, con la clave de A, reciba **el pago de A**
  (monto, estado, últimos 4 e historial). Si lo cambio por `if (false)` (M-AC1), la suite completa sigue en 267/0. Ni `caminoFelizIdempotenteYPuntual`,
  ni `exigeIdempotencyKeyYStepUpConOtp`, ni OE4, ni el E2E prueban ese caso. `-idem-cambios.md` §2.1 dice «clave de otro usuario ⇒ `409` …
  Cubierto por las pruebas existentes». Esa afirmación no se sostiene.
- **El código está bien:** la sonda (#6) da 409 `CONFLICTO`, sin pago para B y sin datos del pago de A en la respuesta.
- **Por qué importa ahora:** U-31 cambió justo la entrada de `pagar()`; un refactor futuro de esa zona podría perder el chequeo sin que nada falle.
- **Recomendación / prueba sugerida** (`PagosTdcIntegracionTest`): A paga con K ⇒ 201. B (otro `preparar()`) paga con K ⇒ 409 `CONFLICTO`; el cuerpo
  no trae `idPago` ni `montoCts`; `COUNT(pago_tdc WHERE id_usuario = B) = 0`; `capturasPorReferencia.get(K) = 1`. Hay que verificar que M-AC1 muera.

**AC-02 · MEDIO · preexistente · R-16: «step-up primero» sin prueba de ausencia de efectos.**
- **Evidencia:** M-AC2 mueve `stepUp.exigir(PIN_OTP)` **después** de `pagos.pagar(...)` (`PagosController.java:56-58`). El pago con step-up de solo PIN
  se crea, se autoriza y se captura, y la respuesta es 401: la suite queda en 267/0. `exigeIdempotencyKeyYStepUpConOtp` (`:71-74`) solo mira el status
  y `nivelRequerido`, no si se creó el pago. El contrato nuevo (`contrato-api.md:231-232`) además declara el orden step-up → gramática, y ninguna
  prueba lo fija.
- **El código está bien:** la sonda da 401 con 0 pagos nuevos (solo PIN) y 401 con una clave inválida sin step-up.
- **Recomendación / prueba sugerida:** en `exigeIdempotencyKeyYStepUpConOtp`, tras `soloPin`, afirmar que `COUNT(pago_tdc)` del usuario no cambia y que
  `suiche.ops` no tiene la clave. Añadir el caso «clave `no-es-un-uuid` sin step-up ⇒ 401 `STEP_UP_REQUERIDO`». M-AC2 debe morir.

**AC-03 · BAJO · el cambio de orden del `FakeApi` no tiene prueba.** `cambios.md` §2.4 declara el cambio de orden, y el código lo hace bien
(`fake_api.dart:1191` antes de `:1196`). Pero si vuelvo al orden anterior (M-AC4), las 66 pruebas siguen verdes. **Prueba sugerida:** pagar con
`uuid` y step-up `pin_otp` ⇒ ok; repetir con `uuid` y un token de solo PIN ⇒ `STEP_UP_REQUERIDO` (hoy devuelve el pago existente).

**AC-04 · BAJO · paridad en la cabecera vacía.** El núcleo solo resuelve antes del step-up la cabecera **ausente** (`MissingRequestHeaderException`,
`ManejadorErrores.java:51-56`). Una cabecera **presente y vacía** pasa al controlador: primero se pide el step-up (401) y después `exigir` (400
`REQUERIDA`). Lo medí en la sonda #6. El `FakeApi` trata la cabecera vacía como ausente y responde 400 antes del step-up (`fake_api.dart:1188-1191`),
y su comentario dice «mismo orden que el núcleo». Impacto real nulo, porque la app siempre manda un UUID. **Recomendación:** documentar la diferencia en
el comentario, o pedir el step-up antes de la comprobación de vacío. Si se cambia, agregar una prueba de paridad.

**AC-05 · BAJO · residual R-02 declarado por el Carpintero. Mi evaluación:**
- **Comprobado ejecutando** (#8): `00000000-4111-1111-1111-111100000000` se acepta como clave (201 y luego `CONCILIADO`). Queda en
  `pago_tdc.clave_idempotencia`, en `auditoria.evento` (`PAGO_PENDIENTE.idempotencyKey`, append-only, `ServicioPagos.java:107`), se ve en
  `/backoffice/auditoria` y `/backoffice/pagos`, viaja al suiche y vuelve en `registro_liquidacion.referencia`.
- **Por qué BAJO:** para explotarlo hace falta un cliente **modificado** con la sesión del propio usuario y step-up `pin_otp`, y el dato lo elige ese
  mismo usuario. Ahorra+ no lo pide ni lo deduce. U-31 es **estrictamente mejor** que antes: un PAN contiguo o agrupado con espacios o guiones ya no
  entra (M-U31a del Carpintero; mis casos de la sonda). Filtrar por versión o variante RFC no lo cierra, porque `8`/`9` son dígitos y la versión
  también. En el caso del suiche hostil, el valor solo llega a `registro_liquidacion.referencia`, que es mutable: los resultados del `Conciliador` no
  llevan la `referencia` (`Conciliador.java:35,79-82`), así que no pasa a casos, eventos ni auditoría. No mueve dinero, así que no reabre (U-28).
- **Opción 1** (registrar la clave en la auditoría con `TextoNoConfiable.paraEvidencia`): es **coherente con E-11/E-17** y cierra el único destino
  inmutable. Su costo es mínimo: cerca de 1 de cada 10⁶ claves legítimas quedaría con el marcador en la auditoría, y `idPago` conserva la
  trazabilidad. No cierra `pago_tdc` (mutable) ni el suiche, que necesita la clave. **Recomendada para R8**, o como cambio de una línea si el Líder
  lo quiere ya. **No es necesaria ahora.**
- **Opción 2** (exigir que la `referencia` coincida con una clave existente): **la desaconsejo.** Un registro legítimo sin pago en Ahorra+ es hoy una
  diferencia `falta_ahorra` que abre un caso (`Conciliador.java:79-82`). Si el adaptador lo convierte en un 502 que bloquea el día, se vuelve al
  problema que U-31 resolvió y se esconde una discrepancia real. Si algún día se quiere, la vía conforme es guardar `null` y una marca en la fila
  cuando no coincida, no un 502.

**AC-06 · BAJO.** `PagoTdc.LARGO_MAXIMO_CLAVE = 64` (`:27`) quedó sin uso en el código y en las pruebas. Hay que quitarlo o usarlo en un `assert`
de compatibilidad con `VARCHAR(64)`.

**AC-07 · INFO.** La `referencia` fuera de contrato (no es UUID) da 502 para todo el día. Es coherente con U-21: cualquier registro malformado
también lo da. En la demo, las rutas `/suiche/autorizaciones|capturas` del simulador están abiertas: un cliente distinto del núcleo podría registrar
una operación con una referencia opaca y bloquear el día. También lo bloquearía un pago viejo con clave opaca creado antes de U-31. Eso solo es
posible con clientes no oficiales: la app genera UUID v4 desde el primer commit (`131d71c`) y el E2E usa `uuid4()`. La remediación es la de C-02/U-24.

**AC-08 · INFO · preexistente.** El simulador fecha las operaciones con el reloj real. Si el guion de la demo paga después de
`POST /demo/reloj/avanzar`, el pago cae en el archivo de un día que ya se concilió, y el día demo siguiente lo reversa como `falta_suiche`
(corrida 1, #7). Esto no tiene que ver con U-31. Conviene anotarlo en el guion de la demo y en R8.

**AC-09 · INFO · preexistente.** El barrido de `SinPanIntegracionTest` marca los UUID solo de dígitos. Con unos cientos de claves aleatorias por
corrida, la probabilidad de un falso rojo es del orden de 10⁻⁴. El Carpintero ya lo declaró en su §5.2; la limpieza de su prueba nueva es correcta
(el control sin limpieza da 5 fallos).

## 6 · Lo que está bien (verificado)

- **Gramática:** `matches()` anclado, solo ASCII, solo minúsculas, cualquier versión. M-AC3 muere. Los dígitos de ancho completo, `\n`, las llaves,
  `urn:`, la falta de guiones, el carácter de más y la caja mixta se rechazan.
- **Sin efectos:** la clave inválida se rechaza antes de `pagoPorClave` y de cualquier control (`ServicioPagos.java:80`). La prueba de integración
  cuenta pagos y auditoría, y comprueba que el suiche no recibió nada. Mi sonda lo confirma contra el simulador real, y lo mismo vale para las dos
  cabeceras repetidas.
- **Error:** código estable `IDEMPOTENCY_KEY_INVALIDA` con `Tipo.VALIDACION` ⇒ 400 y `detalles` vacío; el mensaje no repite el valor (verificado en
  la prueba y en la sonda).
- **R-15 intacto:** sin cabecera ⇒ 400 `REQUERIDA`; el step-up va primero; la misma clave devuelve el mismo pago (200); la clave de otra persona da
  409; `ON CONFLICT` sigue en su lugar; ante un timeout se consulta con la misma referencia (E2E y suite). Ver AC-01 y AC-02 por las pruebas que faltan.
- **Solo minúsculas, coherente de punta a punta:** `UNIQUE` sensible a mayúsculas (`V4__pagos.sql:52`), emparejamiento exacto en el `Conciliador`
  (`:55`), y tanto la app (`Uuid().v4()`) como Java y Python generan minúsculas. Hay prueba de 1 000 claves en la app. Una clave en mayúsculas ⇒ 400,
  nunca el pago existente.
- **Conciliación:** una `referencia` no UUID con hash válido ⇒ 502 sin fila ni reverso (pruebas, adaptador real y PostgreSQL); `null` sigue valiendo;
  `referenciaSuiche` conserva E-15 (caso 27 y el control con PAN). **El UUID de R6-01 ya no bloquea el día**, comprobado de punta a punta con el
  simulador real (#8).
- **No regresión:** conciliación (cuarentena 5/5, archivo ajeno 4/4, OE4 1/1), Seguridad (`SinPan` 15/15, E-17 intacto: `ProcesadorPago` no lo toca
  este diff) y `ArquitecturaTest` 6/6. Que el adaptador `SuicheHttp` use `pagos.dominio.ClaveIdempotencia` es la dirección correcta (adaptador →
  dominio).
- **R4-05:** `PruebaIntegracion.registrar` vuelve a sortear …666, y el E2E vuelve a sortear …666 y …000. La ampliación a …000 está bien justificada
  (`KycService.java:46`) y no toca producción ni el simulador.
- **Docs sincronizados:** Convenciones, códigos, §4 y §9 de `contrato-api.md`, §3 de `contrato-simuladores.md` y la fila R-15 de `arquitectura.md`
  coinciden con el código. No quedan menciones a la gramática vieja «1–64».

## 7 · Condiciones para aprobar sin observaciones

1. **AC-01 y AC-02:** agregar las dos pruebas sugeridas (M-AC1 y M-AC2 deben morir), o que el Líder o el usuario los acepten por escrito en R8 (U-28).
   Corregir la afirmación de cobertura de `-idem-cambios.md` §2.1.
2. **AC-03 a AC-06** (BAJO): opcionales; recomiendo AC-03, que es una prueba de pocas líneas.
3. **AC-05:** dejarlo documentado en R8 como residual aceptado de U-31, con la opción 1 como mejora futura.
