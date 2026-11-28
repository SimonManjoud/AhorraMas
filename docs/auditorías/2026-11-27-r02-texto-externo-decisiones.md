# 2026-11-27-r02-texto-externo · Decisiones del usuario

Registro de la mesa. Origen: CI-03 (`2026-11-27-ci-decisiones.md`). Plan: `2026-11-27-r02-texto-externo-plan.md` (Líder).

| ID | Decisión | Fuente |
|---|---|---|
| R02-01 (D-1) | Marcador en lugar del texto con forma de PAN (el mismo de E-17), sin errores nuevos en el contrato ni migración V13, según el plan. | Plan del Líder; aceptado implícitamente al aprobar el alcance |
| R02-02 (D-2) | **Se incluye R3** (textos del titular: nombre de meta, alias de cuenta, motivo de revocación, propósito del OTP). Si el domingo 2026-11-29 a las 14:00 no ha cerrado, R3 solo se recorta con aceptación escrita del usuario. | Usuario, pregunta de la mesa |
| R02-03 (D-3) | Las llaves de protocolo `ref_cuenta_externa`, `ref_movimiento_externo` y `codigo_autorizacion` quedan como **residual R-O ampliado**, documentado en `docs/arquitectura.md` y en el R8, con su justificación (idempotencia; nunca llegan a outbox, ledgers ni casos). | Usuario, pregunta de la mesa |
| R02-04 (D-4) | Orden: primero se aprueba la ronda 2 de CI y **el usuario hace commit y push** de CI en `s3-entrega` (para ver Actions); R-02 arranca encima de ese commit. | Usuario, pregunta de la mesa |
