# 2026-11-26-s3 · Model card · Asistente de perfil de riesgo de Ahorra+ (`reglas-1.2 / sim-llm-1.0`)

Formato basado en *Model Cards for Model Reporting* (Mitchell et al., 2019). Rebanada R9; la redacta el Carpintero-B
(U-02) y la revisan el Líder y los auditores. Estado: `VERSIÓN R9 (2026-11-27)`. Todas las cifras salen de
`docs/auditorías/2026-11-26-s3-evidencias/ia/` (abreviado `ev/ia/`) y se copian tal como están en los archivos. El
detalle está en `2026-11-26-s3-evaluacion-ia.md`.

> **Simulación informativa, no asesoría.** Ahorra+ es un MVP académico sin autorización de SUDEBAN. Bancos, suiche, BCV
> y el redactor de lenguaje son simulados.

---

## 1 · Detalles del sistema

| Campo | Valor |
|---|---|
| Nombre y versión | `reglas-1.2 / sim-llm-1.0`: versión activa en BD (`backend/src/main/resources/db/migration/V11__version_modelo_honesta.sql:17-18`) y la que devuelve la API en `versionModelo` |
| Qué es | **No es un modelo entrenado.** (1) Un **clasificador por reglas** versionadas y escritas a mano (`ClasificadorPerfil.clasificar`, `backend/src/main/java/ve/impulsatech/ahorramas/perfilia/dominio/ClasificadorPerfil.java:55-91`). (2) Un **redactor de lenguaje simulado** (`sim-llm-1.0`, plantillas en `mocks/simuladores`) que solo redacta la explicación. (3) Guardrails de entrada y salida |
| Corrección de honestidad (U-01) | La semilla V9 publicaba `('reglas-1.2', 'modelo-0.3')` como si hubiera un modelo entrenado con datos sintéticos. V11 lo retira y el aviso ya no dice "modelo entrenado". Las evaluaciones antiguas conservan su versión histórica. Evidencia del *upgrade* V10 → V11: `ev/ia/upgrade-v10-v11.txt` |
| Lógica de decisión | Puntaje entero en [-2, 6]: objetivo (proteger 0, meta corta 1, crecer 2) + horizonte (≤ 6 meses 0, ≤ 24 1, más 2) + tolerancia declarada (baja 0, media 1, alta 2) + rango de ingreso (R1/R2 −1, R4/R5 +1) − 1 si la volatilidad del saldo ≥ 3 000 pb. Perfil: ≤ 2 conservador, ≤ 4 moderado, si no dinámico. Cada perfil tiene una distribución fija (pb, suma 10 000) y una regla `pct_ingreso` de 800 / 1 200 / 1 500 pb |
| Responsables | Impulsa Tech, C.A. (Simón Manjoud, Sebastián Pérez, Andrés De Quintal). Desarrollo asistido por IA (ver `2026-11-26-s3-bitacora-ia.md`) |
| Fecha | Reglas publicadas `DATE '2026-10-15'` (V9); versión honesta `DATE '2026-11-26'` (V11) |
| Licencia / contacto | Proyecto académico del curso de Fintech; contacto: el equipo |

## 2 · Uso previsto

- **Para qué:** orientar a una persona que ahorra en Ahorra+ sobre cómo **repartir** su ahorro entre Bs, USD,
  stablecoin y plazo fijo, y sugerirle una regla de ahorro, explicándole **por qué**.
- **Quién lo usa:** el usuario final, dentro de la app, después del KYC.
- **Fuera de alcance:** asesoría financiera o de inversión; compra o venta de activos (cripto es solo lectura, R-04);
  decisiones automáticas sin aprobación; usuarios reales, porque no hay autorización regulatoria.

## 3 · Factores

- **Rasgos que usa** (solo estos, por minimización): objetivo, horizonte, tolerancia declarada, rango de ingreso R1–R5 (el
  rango, nunca el monto) y volatilidad del saldo.
- **Grupos analizados:** rango de ingreso (R1–R5) y volatilidad (< 3 000 pb y ≥ 3 000 pb).
- **No hay** sexo, edad ni ubicación: no se pueden evaluar sesgos por esos atributos.

## 4 · Métricas y datos de evaluación

- **Datos de entrenamiento:** **ninguno.** No hay entrenamiento: las reglas se escribieron a mano.
- **Datos de evaluación:** dataset 100 % sintético `gen-1.0`, N = `10000`, semilla `20261126`, SHA-256
  `515b20ee10080b238008d0dea7cd2adc5d23c7718b22c8ca52a58bb5f4b726a3`, sin PII (`2026-11-26-s3-ficha-dataset.md`).
- **La referencia** es un perfil **latente** de un modelo generativo distinto de las reglas (latentes continuos, ruido de
  declaración, otra forma funcional). Por eso la evaluación no es circular. El generador se pre-registró
  (`754549e0…3f539d4`).
- **Reproducibilidad (H-17):** el 2026-11-27 las **15** salidas del arnés (dataset, métricas, curvas ROC, sesgos, payload,
  guardia PII, LLM, guardrail y muestra de revisión humana) se regeneraron sobre el árbol final **iguales byte a byte** a
  las evidencias (`2026-11-26-s3-h17-verificacion.md` §3; `ev/h17/h17-ia-comparacion-byte-a-byte.txt`), y Auditor-Claude lo
  reprodujo de forma independiente con las mismas cifras (`2026-11-26-s3-h17-auditoria-claude.md`). Las cifras de esta
  ficha no cambiaron con la integración.
- **Advertencia textual** (`ev/ia/clasificador.json → advertencia`): «Métricas contra una verdad de referencia sintética
  (modelo latente gen-1.0); miden la recuperación de un perfil latente a partir de observables ruidosos, no exactitud en
  el mundo real.»

## 5 · Resultados cuantitativos

### Clasificador (`ev/ia/clasificador.md`, IC 95 % bootstrap)

| Métrica | reglas-1.2 | Base mayoritaria | Base "solo tolerancia" |
|---|---|---|---|
| Exactitud | 0.6046 [0.5948, 0.6132] | 0.4118 [0.4022, 0.4211] | 0.5433 [0.5328, 0.5527] |
| Macro-F1 | 0.5820 [0.5713, 0.5920] | 0.1945 [0.1912, 0.1975] | 0.5424 [0.5323, 0.5516] |
| Macro-AUC (OvR) | 0.7737 [0.7666, 0.7798] | 0.5000 [0.5000, 0.5000] | 0.7016 [0.6946, 0.7079] |
| AUC conservador / moderado / dinámico | 0.8256 / 0.6539 / 0.8414 | 0.5000 | 0.7640 / 0.5623 / 0.7784 |
| **Sobre-riesgo** (se sugiere más riesgo que el de referencia) | **0.1330 [0.1267, 0.1397]** | 0.0000 | 0.3071 [0.2980, 0.3166] |
| Sub-clasificación | 0.2624 [0.2541, 0.2711] | 0.5882 [0.5789, 0.5978] | 0.1496 [0.1426, 0.1565] |

Invariante estructural (C-09): **0 sugerencias fuera de su perfil predicho** y **0 violaciones de R-23**
(`clasificador.json → invariantes`). No mide acierto: garantiza que la distribución y la regla son las del perfil
predicho. La cifra honesta de daño es el sobre-riesgo de arriba.

### Redactor y guardrails

| Componente | Resultado | Archivo |
|---|---|---|
| `sim-llm-1.0`: exactitud / alucinación por texto (500 casos) | `1.0` / `0.0`, **por construcción** (simulador de plantillas) | `ev/ia/llm.json` |
| Respaldo: exactitud antes → después de R3 | `0.0` → `1.0` (antes: 500 sin aviso, 224 con alucinación extendida) | `ev/ia/llm-antes-r3-ronda1.json`, `ev/ia/llm.json` |
| Payload al redactor conforme a la lista blanca | `4320` / `4320` (`tasaConformidad = 1.0`) | `ev/ia/payload-llm.json` |
| Guardia PII del proveedor: bloqueo / falsos positivos (68 casos) | `0.42105263157894735` / `0.23333333333333334`: **débil** | `ev/ia/guardia-pii.json` |
| Guardrail de salida ronda 2, operadores M1–M10 | 9995/9995 (respaldo) y 4998/4998 (LLM) detectados, `0` falsos positivos | `ev/ia/guardrail-salida.json` |
| Los mismos operadores con el verificador de la ronda 1 | global `0.687543771885943` y `0.6894757903161265`; M7–M9 en 0 | `ev/ia/guardrail-salida-operadores-ronda2-con-verificador-ronda1.json` |
| Puntos ciegos L1 (cifra en letras) y L2 (afirmación cualitativa falsa) | `0.0` y `0.0` de detección | `ev/ia/guardrail-salida.json` |

## 6 · Sesgos detectados

Fuente: `ev/ia/clasificador.md` y `ev/ia/sesgos.csv`.
1. **Ingresos altos → más sobre-riesgo:** R4 `0.2468`, R5 `0.1945`, frente a R2 `0.0759`. El +1 de R4/R5 empuja más de lo
   que la referencia sostiene. Brecha de sobre-riesgo entre rangos: `0.1709036398957582`.
2. **Ingresos bajos → más sub-clasificación** (R2 `0.3207`): el −1 a R1/R2 protege del sobre-riesgo
   (`0.2389683659077171` → `0.0846262341325811` en el contrafactual) pero les recomienda menos rendimiento. Es una
   decisión de **paternalismo protector** que se declara (`2026-11-26-s3-analisis-etico.md`).
3. **Volatilidad alta → protección deliberada:** sobre-riesgo `0.0973` y recall de dinámico `0.26851851851851855`.
4. Validez **interna**, no externa (C-13): otro generador daría otras cifras.

## 7 · Supervisión humana y controles

| Control | Cómo funciona | Evidencia |
|---|---|---|
| **La IA nunca actúa sola (R-13)** | Aceptar una recomendación exige step-up con PIN | `…/perfilia/adaptador/entrada/web/AsistenteController.java:39` |
| **Decisión atómica y única** (C-02, ALTO, cerrado) | Compare-and-set `UPDATE … WHERE id_recomendacion = :id AND estatus = 'propuesta'` con `update() == 1`; la regla se crea **después** y, si falla, todo se revierte y la recomendación vuelve a `propuesta` | `…/perfilia/adaptador/salida/persistencia/PersistenciaPerfilJdbc.java:82-86`; `…/perfilia/aplicacion/ServicioAsistente.java:102-107`; control negativo y 160 carreras reales sin violar R-13 (`2026-11-26-s3-ia-cierre.md` §9.2). **H-15 (cerrado):** prueba permanente del rollback `DecisionRecomendacionConcurrenteIntegracionTest#siLaReglaNoSePuedeCrearLaRecomendacionVuelveAPropuesta` (409, `estatus = 'propuesta'`, 0 reglas y una decisión posterior con 200); los mutantes IAa (sin `@Transactional`) e IAb (excepción tragada) mueren (`2026-11-26-s3-ia-cierre.md` §10; `ev/ia/auditor-claude-ronda3-h15-*`). **H-18 (INFO):** frente a la excepción tragada, la aserción que discrimina es la del **409**; la del estado sola no bastaría por el *rollback-only* de Spring (inferido del código) |
| Caducidad | Una recomendación vence a los 7 días (`DIAS_VIGENCIA_RECOMENDACION = 7`) y pasa a `expirada` | `ServicioAsistente.java:29`, `:96` |
| Comprensión declarada | El usuario marca si entendió la explicación (`entendioExplicacion`) | `AsistenteController.java:29`; `PersistenciaPerfilJdbc.java:84` |
| Explicación fiel o respaldo | Si la redacción no es fiel, se muestra el respaldo determinista y se audita `IA_EXPLICACION_DESCARTADA` sin el texto del LLM | `ServicioAsistente.java:62-65`, `:80` |
| **Seudonimización (R-23)** | El redactor recibe solo `idSeudonimo`, perfil, rasgos en rangos y distribución | `…/perfilia/adaptador/salida/externos/RedactorLlmHttp.java:36-48`; `ev/ia/payload-llm.json` |
| **Aviso "no asesoría"** | Aviso fijo que se muestra siempre: «Recomendación orientativa calculada con reglas versionadas; un asistente de lenguaje (simulado) solo redacta la explicación con datos seudonimizados. Simulación informativa: no constituye asesoría financiera. Ahorra+ nunca mueve tu dinero sin tu aprobación.» | `…/perfilia/aplicacion/puerto/entrada/AsistentePerfil.java:14-16` |
| Auditoría | Cada evaluación, recomendación, decisión y descarte del guardrail queda en la auditoría encadenada, con la versión | `ServicioAsistente.java:70-80`, `:110` |
| Revisión humana de textos | 30 explicaciones con la rúbrica (claridad, afirmaciones no soportadas, suena a asesoría) | `ev/ia/muestra-revision-humana.csv`: **pendiente del equipo** (columnas vacías) |

## 8 · Limitaciones

1. **Sin usuarios reales:** las metas de la ficha (40 % aceptadas, 70 % entienden) no son medibles; la instrumentación
   está lista para un piloto.
2. **El redactor es un simulador de plantillas:** su exactitud de 1.0 no dice nada de un LLM real. El activo
   transferible es el arnés de evaluación.
3. **Guardia PII del proveedor débil** (`0.42105263157894735` de bloqueo con `0.23333333333333334` de falsos positivos):
   no protege por sí sola. La protección real es no enviar PII (minimización).
4. **Puntos ciegos del guardrail de salida:** cifras escritas en letras (L1) y afirmaciones cualitativas falsas (L2) se
   detectan al `0.0`. También pasan casos compuestos o semánticos (H-14): «60 % en USD y stablecoin», «El 60 % en USD te
   dará ganancias seguras», «Ganancia garantizada en USD», «En -6 meses».
5. **Filtro de asesoría por lista de verbos (H-13, BAJO):** el verificador exige una negación directa («no es / no
   constituye asesoría») y rechaza una **lista cerrada** de verbos que afirman asesoría, que tiene puntos ciegos
   conocidos. Pasan: «Esta asesoría personalizada te recomienda…», «Como tu asesor, te recomiendo…», «te brindamos
   asesoría para invertir», «Recibe asesoría personalizada aquí», «Te damos asesoramiento financiero completo»
   (`VerificadorExplicacion.java:27-30`, `:64`). Lo compensa el aviso fijo, que siempre se muestra. La lista blanca, como
   la del oráculo, queda para la Sesión 4.
6. Validez interna de la referencia (C-13) y pre-registro autodeclarado (C-06): ver la ficha del dataset.
7. Moderado es la clase débil (AUC `0.6539`).

## 9 · Consideraciones éticas

Ver `2026-11-26-s3-analisis-etico.md`: paternalismo con los ingresos bajos, sobre-riesgo de los ingresos altos,
transparencia (la corrección de "modelo entrenado"), autonomía (PIN, "entendí", caducidad), privacidad (seudónimo y
minimización), riesgo de sobreconfianza y uso de IA en el desarrollo.

## 10 · Recomendaciones para la Sesión 4

- Guardrail: filtro de asesoría por lista blanca (H-13); rechazar el signo `-` delante de cifras (H-14); estudiar L1/L2.
- Endurecer la guardia PII del proveedor (Rop1), midiendo con el corpus de reserva intacto.
- Análisis de sensibilidad con otro generador (`gen-1.1-sens-*`), sin ajustar las reglas.
- Revisar el +1 a R4/R5, que concentra el sobre-riesgo, con evidencia de un piloto.
- Medir aceptación y comprensión en un piloto con usuarios reales, cuando exista autorización.
