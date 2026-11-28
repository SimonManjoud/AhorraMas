# 2026-11-26-s3-idem · Cierre del Líder: `Idempotency-Key` como UUID canónico (U-31) y cédulas …666 en pruebas (R4-05)

| Campo | Valor |
|---|---|
| Paquete | **U-31:** la `Idempotency-Key` es un UUID canónico al crear el pago y la `referencia` del archivo se valida como UUID en la conciliación, sin heurística de PAN. Cierra Codex H-06 (Seguridad) y AC R6-01 (Conciliación). Incluye **R4-05**: se vuelve a sortear la cédula si termina en `666`, en las pruebas y en el E2E. Entrega: `2026-11-26-s3-idem-cambios.md` |
| Auditorías | Auditor-Claude: **APROBADO CON OBSERVACIONES** (0 CRÍTICO · 0 ALTO · 2 MEDIO preexistentes fuera del diff · 4 BAJO · 3 INFO). **Codex: sin informe** (U-32: la auditoría se canceló) |
| Veredicto previo (histórico) | OBSERVADO hasta E-1 (U-34); después, `PENDIENTE_DE_AUDITORIA_EXTERNA` por U-32 |
| **Veredicto vigente del ciclo** | **APROBADO CON OBSERVACIONES (doble).** E-1 lo verificó Auditor-Claude ejecutando (`-h17-auditoria-claude.md` (A): APROBADO) y Codex lo auditó (`-idem-auditoria-codex.md`: APROBADO CON OBSERVACIONES; H-06 cerrado para U-31). Sale de `PENDIENTE_DE_AUDITORIA_EXTERNA`. Ver §7 |
| Autor | Líder (subagente Claude). No edité código. El único archivo que escribí es este |
| Fecha | 2026-11-27 |

## 1 · Contexto leído y verificación

- `CLAUDE.md` §4.4, §6 y §7; `-decisiones.md` (U-28, U-31, U-32, U-33 y U-34); la entrega y `-idem-auditoria-claude.md`, completas.
- `-concil-cierre.md` §13.2 y `-seg-cierre.md` §11.1/§11.4, porque este paquete es su seguimiento.
- **Código:** `PagoTdc.java:27` (`LARGO_MAXIMO_CLAVE`, sin referencias en `backend/src`: confirmado con `grep`). Los demás puntos están verificados en el código y ejecutando por Auditor-Claude, con sus citas.
- **Ejecución que pondero (Auditor-Claude):**
  - suite 267/0;
  - mutantes: M-AC3 muere; **M-AC1, M-AC2 y M-AC4 sobreviven**;
  - sonda R-15/R-16/U-31 correcta: 201/200/409/400/401 según el caso;
  - E2E con el simulador real y la clave de R6-01: **`3 conciliados · 0 dif · procesado`**. **R6-01 queda cerrado de punta a punta.**

## 2 · Hallazgos y resolución

| ID | Severidad | Resolución |
|---|---|---|
| AC-01 | MEDIO (preexistente) | R-15: que otra persona reuse una clave ajena y reciba 409 **no tiene prueba** (M-AC1 sobrevive). Además, `cambios.md` §2.1 afirma una cobertura que no existe. El código se comporta bien (sonda #6) → **E-1 (U-34)**. El Carpintero-D corrige la frase de §2.1 |
| AC-02 | MEDIO (preexistente) | R-16: que el step-up vaya **antes** de ejecutar el pago no tiene prueba de ausencia de efectos (M-AC2 sobrevive) → **E-1 (U-34)** |
| AC-03 | BAJO | El orden del `FakeApi` (step-up antes del reintento) no tiene prueba (M-AC4 sobrevive) → **E-1 (U-34)** |
| AC-04 | BAJO | La paridad con una cabecera **presente y vacía**, sin step-up, no se cumple: el núcleo da 401 y el `FakeApi`, 400. El impacto es nulo, porque la app siempre envía un UUID. **Decisión:** U-34 limita el trabajo a pruebas, así que **no se cambia el comportamiento**. Solo se corrige el **comentario** de `fake_api.dart:1187-1191`, que afirma "mismo orden que el núcleo": un cambio de texto, sin efecto funcional. La diferencia queda documentada → R8 |
| AC-05 | BAJO (residual aceptado por U-31) | Un UUID canónico **solo de dígitos** puede esconder un PAN agrupado (`00000000-4111-1111-1111-111100000000`). Llega a `pago_tdc` (mutable), a la auditoría `PAGO_PENDIENTE` (append-only), al backoffice, al suiche y a `registro_liquidacion.referencia` (mutable). Hace falta un cliente modificado, con la sesión y el step-up del propio usuario, y no mueve dinero (U-28). → R8, con la **opción 1** de AC para S4: registrar la clave en la auditoría con `TextoNoConfiable.paraEvidencia`, igual que E-11/E-17. La **opción 2** (exigir que la `referencia` coincida con una clave existente) **se descarta**, por el argumento de AC: convertiría un `falta_ahorra` legítimo en un 502 que bloquea el día |
| AC-06 | BAJO | `PagoTdc.LARGO_MAXIMO_CLAVE` quedó sin uso. **Decisión:** no se toca producción (U-34). Se **usa en una prueba** que lo ata al esquema (E-1 d). Así deja de ser código muerto, sin cambiar nada en `main` |
| AC-07 | INFO | Una `referencia` fuera de contrato (no UUID) da 502 para todo el día, igual que cualquier registro malformado (U-21). En la demo, las rutas del suiche simulado están abiertas a otros clientes → R8 |
| AC-08 | INFO (preexistente) | El simulador del suiche usa el reloj real y el núcleo el reloj demo: un pago hecho **después** de "Avanzar 1 día" termina en `falta_suiche` y se reversa. **U-33:** reordenar la demo (pagar antes de avanzar el día), en el `README.md` (R10) y en el guion del equipo. Sin código → R8 |
| AC-09 (INFO restantes) | INFO | Sin acción (ver el informe de AC) |

**Bloqueantes: ninguno.** Los dos MEDIO son pruebas que faltan para un comportamiento que ya es correcto. U-34 ordena agregarlas antes de H-17.

## 3 · Corrección E-1 (U-34): solo pruebas, sin tocar producción. Dueño: el Carpintero con Maven, antes de H-17

**(a) AC-01 · R-15, en `PagosTdcIntegracionTest`:**
- El usuario A paga con la clave K (201).
- El usuario B intenta pagar con la **misma** K (con su step-up `pin_otp`). Se espera:
  - **409 `CONFLICTO`**;
  - **sin** `idPago` ni `montoCts` en la respuesta;
  - **0 pagos nuevos** para B;
  - el pago de A sin cambios.

**(b) AC-02 · R-16, en `PagosTdcIntegracionTest`:**
- Un UUID válido **sin** step-up y otro **con step-up de solo PIN** ⇒ **401 `STEP_UP_REQUERIDO`**.
- Se cuentan **0 filas** en `pago_tdc`, en `historial_estado_pago` y en `mensaje_suiche` para esa clave, y **0 llamadas** de autorización al suiche falso.

**(c) AC-03 · paridad del `FakeApi`, en `test/data/idempotencia_test.dart` (o `test/fake/fake_api_test.dart`):**
- Pagar con un `uuid` y step-up `pin_otp` ⇒ ok.
- Repetir con el **mismo** `uuid` y un token de solo PIN ⇒ `STEP_UP_REQUERIDO`, **no** el pago existente.

**(d) AC-06:** una prueba de dominio que afirme que `PagoTdc.LARGO_MAXIMO_CLAVE` es igual al largo de `pagos.pago_tdc.clave_idempotencia` en el esquema. Se lee de `information_schema` en una prueba de integración existente, o se compara con 64 y con el UUID canónico de 36 caracteres.

**(e)** Se corrige el **comentario** de `fake_api.dart:1187-1191` (AC-04) y la frase de `cambios.md` §2.1 (AC-01).

**Criterios de aceptación** (se verifican en la re-ejecución de H-17 por Auditor-Claude):
1. **M-AC1** (`ServicioPagos.repetido` sin verificar el dueño) ⇒ **falla** (a).
2. **M-AC2** (step-up después del caso de uso) ⇒ **falla** (b).
3. **M-AC4** (el `FakeApi` con el orden anterior) ⇒ **falla** (c).
4. La suite completa del núcleo con 0 fallos y 0 errores, y `flutter analyze && flutter test` en verde.
5. El sha256 de los archivos de producción del núcleo, sin cambios respecto de la entrega de U-31. El único cambio en `fake_api.dart` es el comentario.

## 4 · Efecto sobre los paquetes que esperaban U-31

- **Conciliación** (`-concil-cierre.md` §13.2): el seguimiento U-31 queda **implementado y verificado de punta a punta** por Auditor-Claude (R6-01: el día con la clave que el detector marcaba concilia `procesado`). Por U-32, ese cierre tiene **una sola auditoría**: el ítem queda **`PENDIENTE_DE_AUDITORIA_EXTERNA`**. El veredicto doble de Conciliación no se reabre: el riesgo está mitigado y su cierre queda pendiente solo de la revisión externa.
- **Seguridad** (`-seg-cierre.md` §11.1, H-06): igual. Y la acción R4-05 queda aplicada.

## 5 · Lo que pasa a R8 y R10

- **R8:**
  1. **AC-05:** el residual de R-02 con un UUID solo de dígitos, aceptado por U-31 y U-28, con la opción 1 recomendada para S4 y la opción 2 descartada (y por qué).
  2. **AC-07:** una `referencia` fuera de contrato bloquea el día (502); las rutas del suiche simulado están abiertas en la demo.
  3. **AC-08 / U-33:** el desfase entre el reloj real del simulador y el reloj demo; la demo se reordena.
  4. **AC-04:** la diferencia de paridad documentada (cabecera vacía: 401 en el núcleo, 400 en el `FakeApi`).
- **R10:** el `README.md` "Demo guiada" pasa a pagar la TDC **antes** de "Avanzar 1 día" (U-33). Hay que avisar al equipo para su guion.

## 6 · Veredicto

- **Hoy: OBSERVADO** (falta E-1, U-34).
- **Con E-1 verificado en H-17:** **`PENDIENTE_DE_AUDITORIA_EXTERNA`** (U-32), con observaciones (§5). Si el usuario reactiva a Codex, basta una revisión acotada al diff de U-31 más E-1.

> **Nota (§7):** este veredicto queda reemplazado por el cierre con doble auditoría.

## 7 · Cierre con doble auditoría · 2026-11-27

### 7.1 · Insumos

| Auditoría | Veredicto | Qué ejecutó | Qué no ejecutó |
|---|---|---|---|
| **Auditor-Claude**, ronda 1 (`-idem-auditoria-claude.md`) | APROBADO CON OBSERVACIONES sobre el diff de U-31 | Ver §1 | — |
| **Auditor-Claude**, E-1 (`-h17-auditoria-claude.md` (A)) | **APROBADO** (los 5 criterios de §3): M-AC1, M-AC2 y M-AC4 mueren; producción sin cambios salvo el comentario del `FakeApi` | — | — |
| **Codex** (`-idem-auditoria-codex.md`, tras volver a las 16:00 según U-35) | **APROBADO CON OBSERVACIONES**: H-06 (el ALTO original de `-seg-`) **cerrado para U-31**; E-1 satisface U-34 | 162 pruebas sin BD (`ClaveIdempotenciaTest`, `SuicheHttpLiquidacionTest` y otras) | PostgreSQL (`PagosTdcIntegracionTest`, OE4), mutantes Java, Flutter y E2E: sin PostgreSQL ni Docker en su sandbox |

**Cómo los peso:** lo que Codex no ejecutó lo cubre la ejecución de Auditor-Claude (suite y mutantes de E-1) y la verificación integrada H-17, reproducida por AC. Es el mismo criterio de los demás paquetes. **No hay desacuerdo.**

### 7.2 · Estado final de los hallazgos

| ID | Estado |
|---|---|
| Codex H-06 de `-seg-` / AC R6-01 de `-concil-` | **CERRADO** (U-31). Se verificó de punta a punta con la clave que el detector marcaba: `3 conciliados · 0 dif · procesado` |
| AC-01, AC-02, AC-03 | **CERRADOS** (E-1 / U-34) |
| AC-06 | **CERRADO** (la constante se ata al esquema por prueba) |
| AC-05 = Codex H-01 (BAJO) | Un UUID solo de dígitos puede transportar un PAN → **R8, aceptado (U-31/U-28)**. Codex propone para S4 la misma opción 1: `paraEvidencia` u omitir la clave cruda en `PAGO_PENDIENTE` |
| AC-04 = Codex H-02 (BAJO) | Paridad del `FakeApi` con la cabecera en blanco sin step-up → **R8**, documentado (R-Z3) |
| Codex H-03 (INFO) | El corte de compatibilidad con los pagos previos que usan claves opacas y el desfase del OpenAPI histórico (`Documentos/`, que no se edita) → R8, como nota |
| AC-07, AC-08 (INFO) | **R8** (R-Z2, R-Z4/U-33) |

### 7.3 · Veredicto del ciclo

**APROBADO CON OBSERVACIONES (doble).** Las observaciones son las de §5, más Codex H-03.
