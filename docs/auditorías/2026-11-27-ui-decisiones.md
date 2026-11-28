# 2026-11-27-ui · Decisiones del usuario (ciclo mejora de UI Flutter)

Registro de la mesa. Rama local `ui-mejoras` (creada desde `s3-entrega`, commit `b36bd99`, ya publicado por el usuario). Plan: `2026-11-27-ui-plan.md`.

| ID | Decisión | Fuente |
|---|---|---|
| UI-01 | Alcance: solo frontend Flutter (`mobile/ahorra_mas_app`). No tocar backend, simuladores, `tablero-kpis/`, backoffice ni contratos. Codex actúa como auditor externo. | Usuario, 2026-11-27 |
| UI-02 | Rebanadas a implementar antes de la demo (2026-12-01): **R0, R1, R2 y R3**. R4 (accesibilidad PIN, 48 dp, escalado de texto, riel tablet/web) queda **diferida** para después de la demo. | Usuario, pregunta de la mesa |
| UI-03 | Equivalente USD en el flujo de pagos: **tasa BCV del día rotulada con su fecha** (la API no trae la tasa por pago). Sin cambios en el backend. | Usuario, pregunta de la mesa |
| UI-04 | Sombra de la tapa vino (D-26) y degradado de la portada de ingreso (D-27): **se mantienen tal cual**; la divergencia DESIGN.md ↔ código se registra en el cambio/cierre, sin editar código por esto. | Usuario, pregunta de la mesa |
| UI-05 | El usuario rechaza el resultado visual de R0–R3: "sigue siendo el mismo UI genérico, no genera valor". Las correcciones de R0–R3 (rondas 1 y 2) se conservan; encima se hace un **rediseño visual real** en un paquete aparte `2026-11-27-ui-libreta`. Autocrítica de la mesa: el encargo al Líder pedía "no reinventar la marca" y priorizó corrección sobre identidad. | Usuario, 2026-11-27 |
| UI-06 | Dirección elegida: **"Libreta de ahorro"** — la app como una libreta bancaria venezolana: tapa vino, movimientos como asientos con renglones y cifras tabulares, sellos que se ven estampados, cifras grandes en Archivo Condensed. Pantallas de la demo: ingreso, Inicio, Cofre, Espejo de Impacto y resultado del pago. Se mantienen las reglas de negocio de DESIGN.md (Dos Monedas, es-VE, Un Sello, sin rojo en sello/colchón, disclaimers). | Usuario, pregunta de la mesa |
| UI-07 | Plazo: listo para la **demo del 2026-12-01** (cierre con doble auditoría el lunes 2026-11-30). CI y R-02 (`s3-entrega`) tienen prioridad hasta el domingo 2026-11-29. | Usuario, pregunta de la mesa |
| UI-08 | Rediseño «Libreta» (plan `2026-11-27-ui-libreta-plan.md` §4.2): **se retiran** el degradado del ingreso, la sombra de la tapa y los anillos de Inicio; tapa plana con costura. Supera UI-04. | Usuario, pregunta de la mesa |
| UI-09 | **Sí** a la paleta de gráficos «tintas de libreta» de 6 series. | Usuario |
| UI-10 | **No** a botones rectangulares: **se mantienen los botones en forma de píldora** en toda la app. | Usuario ("mantén los botones en forma de píldora") |
| UI-11 | **Sí** a extender la lámina de 14 px con borde a las pantallas no rediseñadas (Pagar, Cuenta, Detalle de meta, Racha y el flujo de pago). | Usuario |
| UI-12 | **Sí** a los asientos del Cofre con la llamada existente `GET /metas/{id}/aportes` (sin tocar backend). | Usuario |
| UI-13 | **Solo visual: no se tocan las funcionalidades del sistema** ("no toques las funcionalidades del sistema"). Ningún cambio de comportamiento, lógica, flujos, providers, rutas, FakeApi ni contrato; la Rebanada 0 se limita a textos/rótulos/presentación de lo que ya existe. El cambio propuesto a `fake_api.dart:1713` queda **fuera** (se registra como residual). | Usuario |
