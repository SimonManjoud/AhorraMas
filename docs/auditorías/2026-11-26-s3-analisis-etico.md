# 2026-11-26-s3 · Análisis ético del asistente de IA y del uso de IA en el desarrollo

R11 reducido (U-03). Lo redacta el Carpintero-B y lo revisan el equipo y Auditor-Claude. Las cifras salen de
`docs/auditorías/2026-11-26-s3-evidencias/ia/` (abreviado `ev/ia/`), con el detalle en `2026-11-26-s3-evaluacion-ia.md`
y `2026-11-26-s3-model-card.md`. Contexto: Ahorra+ es un MVP académico **sin autorización de SUDEBAN**, sin usuarios ni
dinero reales.

---

## 1 · Qué decide la IA y qué no

El asistente **sugiere** un perfil (conservador, moderado o dinámico), una distribución del ahorro y una regla
automática, y los **explica**. **No ejecuta nada:** la regla solo se crea si la persona acepta con su PIN (R-13). Por eso
el riesgo ético principal no es una acción autónoma. Es **influir** en decisiones de ahorro de personas con ingresos
irregulares y márgenes estrechos (`PRODUCT.md`, ENCOVI: pobreza de ingresos 68,5 %).

## 2 · Sesgos e idoneidad

- **Paternalismo con los ingresos bajos.** Las reglas restan 1 punto a R1/R2. En el contrafactual de las 4963 filas
  R1/R2 (`ev/ia/clasificador.json → penalizacionIngresoBajo`), la penalización baja el sobre-riesgo de
  `0.2389683659077171` a `0.0846262341325811`, pero sube la sub-clasificación de `0.15857344348176505` a
  `0.29800523876687485`: a quien gana poco se le sugiere menos rendimiento del que su perfil latente admitiría.
  - **Postura:** en idoneidad, recomendar **más** riesgo del adecuado es el error grave; con márgenes estrechos, perder lo
    ahorrado duele más que ganar menos. Lo aceptamos como **paternalismo protector declarado**, no como neutralidad.
  - **Contrapeso:** la persona ve el porqué, puede rechazar la sugerencia y nada se aplica sin su PIN.
- **Sobre-riesgo de los ingresos altos.** R4 concentra el mayor sobre-riesgo (`0.2468`, `ev/ia/clasificador.md`): el +1
  a R4/R5 empuja más de lo que la referencia sostiene. Para la Sesión 4 se propone revisarlo con evidencia de un piloto.
- **Volatilidad alta.** Se protege de forma deliberada: sobre-riesgo `0.0973` en `>=3000pb`, con un recall de dinámico
  de `0.26851851851851855` (`ev/ia/sesgos.csv`). Coincide con la empatía hacia el ingreso irregular que pide el producto.
- **Criterio de equidad:** comparamos el **error** entre grupos (igualdad de oportunidades), no la tasa de resultados,
  porque el ingreso sí afecta de forma legítima la capacidad de asumir riesgo.
- **Lo que no podemos evaluar:** sesgos por sexo, edad o ubicación. No existen en los rasgos (minimización), así que la
  ausencia de evidencia **no es** evidencia de ausencia.

## 3 · Datos sintéticos

- **A favor:** no hay PII, no se pide consentimiento a nadie, el dataset es reproducible (SHA-256 `515b20ee…b726a3`) y la
  referencia no la producen las reglas (no hay circularidad).
- **En contra:** la "verdad" la diseñó el mismo equipo. Las métricas tienen validez **interna**, no externa (C-13).
  Presentar `0.6046` de exactitud como exactitud "real" sería engañoso; por eso cada documento repite la advertencia de
  `clasificador.json`.
- **Pre-registro autodeclarado** (C-06): no hay ancla externa de que los parámetros se fijaron antes de correr; lo
  declaramos y lo anclaremos en git al hacer commit.

## 4 · Transparencia y honestidad

- **Corrección de la etiqueta (U-01).** El sistema decía usar «un modelo entrenado con datos sintéticos» (`modelo-0.3`),
  que no existía. La migración V11 lo retira, la versión pasa a `reglas-1.2 / sim-llm-1.0` y el aviso dice: «un asistente
  de lenguaje (simulado) solo redacta la explicación con datos seudonimizados». Es el cambio ético más importante de la
  sesión: no decir que hay más IA de la que hay.
- **Explicabilidad.** La decisión es una suma de puntos legible (`model-card` §1). La explicación tiene que ser **fiel** a
  esa clasificación: si no lo es, se muestra el respaldo determinista (`ev/ia/guardrail-salida.json`: M1–M10 detectados
  al `1.0`, con `0` falsos positivos).
- **Límites dichos, no escondidos:** cifras en letras y afirmaciones cualitativas falsas se detectan al `0.0`, y el filtro
  de asesoría es una lista de verbos con puntos ciegos (H-13). La ronda 1 informó un 100 % que **sobredimensionaba** la
  evidencia; lo corregimos y publicamos la comparación con el verificador viejo (`0.687543771885943` global en respaldo).

## 5 · Supervisión humana y autonomía

- **PIN obligatorio** para aceptar (R-13) y **decisión atómica** (compare-and-set): una recomendación no puede quedar
  rechazada y a la vez haber creado una regla, ni crear dos reglas (C-02, cerrado con 160 carreras reales).
- **Caducidad de 7 días:** una sugerencia vieja no se puede aceptar con datos desactualizados.
- **Casilla "entendí la explicación"**, registrada para medir comprensión en un piloto.
- **Auditoría encadenada** de cada recomendación, decisión y descarte del guardrail.
- **Revisión humana:** 30 textos esperan la evaluación del equipo (`ev/ia/muestra-revision-humana.csv`). Sin ella no
  afirmamos nada sobre claridad percibida.

## 6 · Privacidad y PII

- **El LLM nunca recibe PII:** solo `idSeudonimo`, perfil, rasgos en rangos y distribución. `4320` / `4320` payloads
  conformes a la lista blanca (`ev/ia/payload-llm.json`). Esto importa cuando el redactor sea un proveedor externo real.
- **La guardia PII del proveedor es débil** (bloquea `0.42105263157894735` con `0.23333333333333334` de falsos positivos,
  `ev/ia/guardia-pii.json`). No la presentamos como protección; la protección es no enviar PII.
- **Brecha fuera de la IA, declarada (U-12/U-18):** cédula, nombres, apellidos y fecha de nacimiento están en claro en la
  BD del núcleo (`2026-11-26-s3-proteccion-datos.md`, brecha ALTO con plan para la Sesión 4). La IA no las usa, pero el
  sistema completo no cumple aún su promesa de PII cifrada.
- El seudónimo es estable: las peticiones de una misma persona se pueden vincular entre sí. Es aceptable para un
  redactor sin memoria; no lo sería para un proveedor que guarde historial.

## 7 · Riesgo de sobreconfianza (sesgo de automatización)

- **Riesgo:** que la persona acepte porque "lo dice la IA". La explicación fluida y el lenguaje de una app financiera
  pueden sonar a asesoría.
- **Mitigaciones:**
  - aviso fijo «Simulación informativa: no constituye asesoría financiera», que se muestra siempre;
  - el guardrail rechaza las explicaciones sin negación directa de asesoría;
  - aceptar exige un acto deliberado (PIN);
  - la explicación muestra el porqué y la distribución completa, no solo una orden.
- **Riesgo residual:** frases de asesoría afirmada con verbos fuera de la lista pasan el guardrail (H-13; p. ej. «Como tu
  asesor, te recomiendo…»). Con un LLM real ese riesgo crecería; la Sesión 4 lo atiende con una lista blanca.
- **Riesgo regulatorio:** sin autorización de SUDEBAN, todo es simulación académica. Un despliegue real exigiría el
  marco aplicable antes de mostrar recomendaciones de inversión.

## 8 · Uso de IA en el desarrollo y cómo se validó

Toda la sesión se construyó con agentes de IA (Claude Code como mesa, Líder, Carpinteros y Auditor-Claude; Codex como
auditor externo), con el detalle en `2026-11-26-s3-bitacora-ia.md`. Riesgos éticos de ese uso y cómo los tratamos:

| Riesgo | Cómo se mitigó |
|---|---|
| **Autoaprobación** (la IA valida su propio trabajo) | Roles separados: quien implementa no audita; dos auditores independientes que no se leen antes del veredicto; consolidación del Líder con verificación en código |
| **Evidencia fabricada o inflada** | Regla `CLAUDE.md` §4.8: solo resultados ejecutados y archivados; lo no ejecutado se marca `NO EJECUTADO` o `PENDIENTE`. La Ola 3 local se ejecutó; solo GitHub Actions queda `PENDIENTE (push)`, porque el push lo hace el usuario (U-29). Caso real: el 100 % de la ronda 1 del guardrail se corrigió porque un auditor lo refutó ejecutando |
| **Código inseguro generado por IA** | SAST, secretos y SCA sobre el código de la sesión (Semgrep con reglas propias, Gitleaks y Trivy, `2026-11-26-s3-devsecops-cambios.md`); pruebas de integración, mutantes y controles negativos |
| **Daño colateral de los agentes** | Un mutante de prueba migró la BD local de demo (incidente del 2026-11-27, `2026-11-26-s3-contexto-mesa.md` §8). Se inspeccionó una copia, no hubo datos reales ni eventos reprocesados y las pruebas quedaron aisladas. Lección: los agentes no deben poder tocar datos persistentes del entorno |
| **Autoría y defensa académica** | El equipo decide: U-01…U-35 son decisiones del usuario. Firma la bitácora con quién operó cada uso y debe poder defender cada decisión en la presentación. La revisión humana de los textos de la IA queda a cargo del equipo. **Delegación a la IA:** bajo **U-35** (el usuario pidió no ser consultado hasta las 20:00) la mesa, que es una IA, tomó las decisiones **M-01, M-02 y M-03 sin consultarle**, dentro de los límites que él fijó (U-27/U-28) y registradas en `2026-11-26-s3-decisiones.md` para que las revise. Es una delegación real de decisiones a la IA, acotada y trazable, y se declara como tal |
| **Dependencia de un proveedor** | El auditor externo (Codex) estuvo fuera del ciclo por falta de tokens (U-16), volvió (U-22) y salió otra vez por límite de uso (**U-32**): su primera auditoría de `idem` se canceló y el paquete quedó `PENDIENTE_DE_AUDITORIA_EXTERNA` en vez de darse por aprobado. Con **U-35** volvió a las 16:00 y auditó `idem` y H-17/Ola 3 (`2026-11-26-s3-idem-auditoria-codex.md`, `2026-11-26-s3-h17-auditoria-codex.md`, APROBADO CON OBSERVACIONES). **No auditó los documentos**: el STRIDE/OWASP, que el plan somete a doble auditoría, se entrega `PENDIENTE_DE_AUDITORIA_EXTERNA`. Además, su sandbox **nunca pudo ejecutar la integración** (PostgreSQL embebido sin arrancar, `pg_ctl` error 87; `-sql-cierre.md` §7, `-ia-cierre.md` §9.2), así que la evidencia de integración y E2E tiene **un solo ejecutor independiente** (Auditor-Claude), además del Carpintero. Tampoco ejecutó Docker: evaluó esas corridas con los logs archivados |
| **Los controles también se equivocan** | Los agentes que controlan también fallan. El Líder diseñó E-15, que introdujo un riesgo de disponibilidad (una `Idempotency-Key` marcada como PAN bloqueaba la conciliación del día; `-concil-cierre.md` §13.2), y el Líder y Auditor-Claude aceptaron como inocuo un límite del `ORDER BY` que sí cambiaba los puntos acreditados (15 frente a 16; `-sql-cierre.md` §7.1). Los dos errores los detectó el **segundo** auditor (Codex). Es el argumento práctico a favor de la doble auditoría independiente, y la razón por la que una sola auditoría no basta para aprobar |
| **Cortes por plazo** | U-27 y U-28 aceptan residuales conocidos (la heurística de PAN, y MEDIO y BAJO documentados) para cumplir la entrega del domingo. El costo ético es entregar con riesgos **declarados, no ocultos**: cada uno figura con su severidad, la decisión que lo acepta y su plan en `2026-11-26-s3-stride-owasp.md` §6 |

## 9 · Conclusión

El asistente es **conservador por diseño y honesto sobre lo que es**: reglas legibles, un redactor simulado, explicación
fiel o respaldo, y ninguna acción sin PIN. Sus problemas éticos principales están medidos y declarados: el paternalismo
con los ingresos bajos, el sobre-riesgo de los ingresos altos, la validez solo interna de los datos sintéticos y los
puntos ciegos del guardrail. No se presentan como resueltos. Lo que no se puede saber sin usuarios reales (aceptación,
comprensión, efecto en el ahorro) no se afirma.
