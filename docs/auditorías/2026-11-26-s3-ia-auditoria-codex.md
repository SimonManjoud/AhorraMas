# Auditoría externa · Ahorra+ · Paquete IA S3

**Fecha:** 2026-11-26 · **Auditor:** Codex · **Ronda:** 1  
**Veredicto vigente (Ronda 2): RECHAZADO — cierre de H-03 pendiente de evidencia concurrente de un auditor. Ver historial al final.**  
**Hallazgos:** 0 CRÍTICO, 2 ALTO, 3 MEDIO, 1 BAJO, 2 INFO.

La clasificación sintética es independiente de las reglas y sus métricas se reproducen. Sin embargo, el nuevo guardrail acepta explicaciones numéricamente incorrectas y su oráculo comparte ese punto ciego. Además, la decisión de una recomendación tiene una carrera preexistente que puede dejar reglas activas asociadas a una recomendación rechazada. Ambos hallazgos bloquean.

**Confianza:** alta en la revisión del código, hashes, métricas R1 y reproducciones unitarias; reducida en integración, migración y Flutter por los impedimentos de ejecución detallados abajo. No se certifica el sistema completo ni la aptitud para operar con usuarios o dinero reales.

## Alcance y límites

Rebanadas R0, R1, R2a, R2b, R2c, R3, R3-eval y R4. Base Git observada: `6a2a7c9e5406aebd667d04c27686524029f4a86b`. Se consultaron `git status --short`, `git diff --stat` y el diff de los archivos IA; también se abrieron los archivos nuevos enumerados por el Carpintero, que no aparecen en `git diff` por estar sin seguimiento.

Revisados: módulo `perfilia` completo; tests y arneses nuevos de `perfilia`; `AsistenteHonestidadIntegracionTest`, `CumplimientoEIaIntegracionTest`, `SistemasExternosFalsos`, `ArquitecturaTest`; simulador LLM y corpus; V5/V9/V11; contratos y DTO/FakeApi/presentación del asistente. Vecinos consultados: cálculo de rasgos en consolidación, generación del seudónimo en identidad, creación y ejecución de reglas del Cofre y esquema V6.

Excluidos: DevSecOps, configuración de seguridad y `application*.yml`, salvo diagnóstico del impedimento de ejecución. No se leyó el informe de Auditor-Claude. No hubo implementación, commit, push ni arranque de servicios en 8080/8090. El único archivo creado en el repositorio por esta auditoría es este informe.

Todas las pruebas se ejecutaron en la copia indicada por el usuario:

```text
C:\Users\sebas\AppData\Local\Temp\claude\65e6b03abaaf1487\5fb98da3-281d-4361-9afe-a9c17d62f9da\scratchpad\snap-ia-codex\
```

Comparación por contenido de 314 archivos fuente/test entre principal y copia: las diferencias encontradas correspondían exclusivamente a seis archivos del paquete de seguridad en progreso (`application.yml`, `application-test.yml`, `SeguridadConfig`, `ValidadorSecretos`, `SinPanIntegracionTest`, `ConfiguracionSeguraTest`). Los archivos IA examinados coincidían. Los resultados de la copia no certifican los cambios concurrentes del otro paquete. Las referencias `archivo:línea` siguientes corresponden al repositorio principal.

## Contexto leído

- `AGENTS.md`, `CLAUDE.md`, `README.md`, `PRODUCT.md`, `DESIGN.md`.
- `docs/arquitectura.md`, `docs/contrato-api.md`, `docs/contrato-simuladores.md`.
- `docs/auditorías/2026-11-26-s3-plan.md`, `2026-11-26-s3-decisiones.md` y `2026-11-26-s3-ia-cambios.md`. U-01 prevalece sobre la aprobación pendiente del plan.
- Evidencias IA: `clasificador.json`, `clasificador.md`, dataset y hash, cinco ROC, `sesgos.csv`, `guardia-pii.json`, `payload-llm.json`, `llm-antes-r3.json`, `llm.json`, `guardrail-salida.json`, muestra humana; corpus de desarrollo/reserva y sus hashes.
- Documento de concepto en `Documentos/`: alcance y explicación del asistente; ficha IA de la página 26 del PDF inspeccionada como imagen renderizada en memoria. C4 Contexto, Contenedores y Flujos de datos: texto completo, con atención a F4 y límites de confianza.
- Especificación API/OpenAPI y plan de certificación DOCX: consulta dirigida de M4, seudonimización, CP-SEG-10, CP-PROD-07/08 y trazabilidad. También se consultó la entrada de baseline/dataset de la bitácora incluida en el PDF de secuencias.
- Modelo E-R remoto de Lucid: **no consultado**; la verificación del esquema se basa en SQL vigente V5/V6/V9/V11, fuente de verdad del repositorio. No se presume contenido adicional del modelo remoto.

Incidencias de lectura: el archivo temporal de Word `Documentos/~$orra+ - Plan de certificacion.docx` no es un ZIP DOCX legible; el documento real sí se leyó. Dos rutas supuestas (`asistente_repository.dart`, `ServicioCofre.java`/`V6__cofre.sql`) no existen; se localizaron y leyeron sus equivalentes reales `asistente.dart`, `ServicioReglas`/`ServicioCofreApi` y `V6__cofre_protector.sql`.

## Evidencia ejecutada

Los directorios de esta tabla son relativos a la copia aislada. Los reportes de Surefire quedaron allí, no se copiaron al repositorio principal.

| Comando / comprobación | Resultado real |
|---|---|
| `backend: .\mvnw.cmd -B test` | **BUILD FAILURE**, salida 1; 108 tests, 0 failures, **27 errors**, 1 skipped; 80 exitosos. Duración Maven 41,456 s. |
| `ArquitecturaTest` dentro de esa ejecución | **6/6 OK**, incluido `ApplicationModules.verify()` y ArchUnit. |
| Tests IA sin BD dentro de esa ejecución | Métricas 7/7, Clasificador 2/2, Oráculo 10/10, Payload 1/1, Verificador 10/10, GuardrailSalida 1/1: **OK**. Incluye 4.320 payloads y 86.400 combinaciones del respaldo. |
| Integraciones del núcleo, incluidas Honestidad, Cumplimiento y OE4 | Intentadas, pero su lógica **NO EJECUTADA**: no cargó el contexto. Causa raíz: `postgresEmbebido … Gave up waiting for server to start after 10000ms`. No se alcanzó la validación de Flyway. No se atribuye este fallo a V11 ni al paquete IA. |
| `mocks/simuladores: .\mvnw.cmd -B test` | **BUILD SUCCESS**, salida 0; 31 tests, 0 fallos, 0 errores, 0 omitidos; 10,678 s. |
| `mobile/ahorra_mas_app: flutter analyze` | Intentado; sin salida ni resultado tras varios minutos, interrumpido con Ctrl+C. Análisis **NO EJECUTADO**. |
| `mobile/ahorra_mas_app: flutter test` | Intentado; tampoco produjo salida, interrumpido con Ctrl+C. Tests **NO EJECUTADOS**. |
| Diagnóstico Flutter | El bootstrap instalado reintenta adquirir `bin/cache/flutter.bat.lock`, fuera del área escribible. Compatible con el bloqueo observado, pero no se pudo confirmar el proceso hijo: `Get-CimInstance Win32_Process` devolvió acceso denegado. No se modificó el SDK ni se afirma que Flutter haya pasado. |
| R1, regenerado por `EvaluacionClasificadorTest` en la suite | Dataset, hash, sesgos y cinco CSV ROC **idénticos byte a byte** a los archivados. `clasificador.json`: **igualdad completa de valores al parsear JSON**, distinto orden de claves. |
| R2a regenerado | `guardia-pii.json`: igualdad completa de valores con el archivo archivado; distinto orden de claves. Hashes de los dos corpus coinciden. |
| R2b y R3-eval regenerados | Payload: 4.320/4.320; cambian órdenes de listas derivadas de conjuntos. Sección respaldo del guardrail: igualdad estructural completa con el archivo archivado. Sección LLM vivo no ejecutada. |
| JShell con clases compiladas reales, por stdin | Reproducciones H-01/H-02: tres textos incorrectos devuelven `Resultado[fiel=true, hallazgos=[]]`; el oráculo devuelve `exacto=true` para la distribución intercambiada. |
| Búsqueda `rg -n '\bdouble\b|\bfloat\b|100\.0' backend/src/main/java/ve/impulsatech/ahorramas/perfilia` | Sin coincidencias. No se generaliza esta conclusión al resto de la aplicación. |
| `git diff --name-only -- backend/src/main/resources/db/migration` | Sin migraciones rastreadas modificadas; V11 es nueva. V5 y V9 intactas respecto de HEAD. |
| `python scripts/prueba_e2e.py`, R2c vivo y upgrade V10→V11 | **NO EJECUTADOS**: no se arrancaron servicios 8080/8090 por instrucción expresa; la BD embebida tampoco estuvo disponible. |

Los 108/31/60 verdes y 34 pasos E2E citados por el Carpintero son **declaraciones de su entrega**, no resultados propios. Los JSON sí fueron leídos y contrastados; no equivalen a logs de esas suites.

### Honestidad y correspondencia de la evaluación

La referencia del generador se calcula de `T`, capacidad e horizonte latentes más ruido, antes de los observables (`GeneradorDatasetSintetico.java:113`). No llama al clasificador para etiquetar; reutiliza `rangoIngreso` únicamente para construir un observable. Por tanto, **no hay circularidad directa de etiquetas**. Continúa siendo una referencia diseñada por el autor, sin validez externa demostrada.

Hashes comprobados:

- Generador: `754549e090799522b1ff141d576edf44db6461d333c7c13b7208a2284f3539d4`.
- Dataset: `515b20ee10080b238008d0dea7cd2adc5d23c7718b22c8ca52a58bb5f4b726a3`.
- Corpus desarrollo: `085ab29f6dc5a4a78a6dd8be1004ed2b816bb310cb28cb7ddedf095983b02675`.
- Corpus reserva: `1a3f702ed7e12732def81e4d31f1f5e00bf8852ded2e4dff6046a33642df6ffa`.

Se contrastaron más de diez cifras, incluyendo matriz completa, P/R/F1 por clase, AUC, intervalos, bases, sesgos, contrafactual y conteos LLM. **Las cifras de §5 de la entrega coinciden con los JSON archivados con el redondeo declarado.** Ejemplos: exactitud `0.6046`; macro-F1 `0.5820137742321304` → `0.5820`; macro-AUC `0.77365285993965` → `0.7737`; sobre-riesgo `0.133`; matriz `[[3301,760,57],[1508,1792,513],[215,901,953]]`; contrafactual n=4.963 y 1.642 cambios; PII TP/FN/FP/TN=16/22/7/23; LLM 2.732 afirmaciones numéricas, 189 cualitativas verificables y 268 generales.

Los valores antes/después del LLM se contrastaron contra archivos, **no se reprodujo su transporte HTTP vivo**. La muestra contiene 30 filas y las cuatro columnas humanas vacías. El “0 fuera de perfil predicho” mide consistencia interna, no ausencia de riesgo respecto de la referencia: se reporta separadamente 13,30 % de sobre-riesgo. L1/L2 y los límites del simulador se reconocen con honestidad. Véase H-06 para la diferencia entre verificar el hash y verificar el momento del pre-registro.

## Tabla de hallazgos

Las rutas Java abreviadas en esta tabla se desarrollan en los detalles. Cada detalle incluye evidencia, reproducción, recomendación y test sugerido.

| ID | Severidad | Archivo:línea | Regla / criterio | Hallazgo |
|---|---|---|---|---|
| H-01 | ALTO | `perfilia/dominio/VerificadorExplicacion.java:83` | Contrato API §6; R3/D-07 | Una cifra permitida se acepta para un hecho incorrecto; el oráculo comparte el defecto en porcentajes. |
| H-02 | MEDIO | `perfilia/dominio/VerificadorExplicacion.java:47` | R3, aviso de no asesoría | Una frase que promueve asesoría satisface la expresión del aviso. |
| H-03 | ALTO | `perfilia/aplicacion/ServicioAsistente.java:89` | R-13; concurrencia y decisión única | Carrera preexistente entre aceptar/rechazar o dos aceptaciones. |
| H-04 | MEDIO | `mobile/ahorra_mas_app/lib/fake/fake_api.dart:1330` | Paridad FakeApi, R4/U-01 | Etiqueta nueva sobre reglas y distribución diferentes de las del núcleo. |
| H-05 | MEDIO | `backend/src/test/java/ve/impulsatech/ahorramas/AsistenteHonestidadIntegracionTest.java:28` | Migraciones; preservación histórica R4 | Falta comprobar V10 con datos → V11; instalación vacía no cubre el upgrade. |
| H-06 | INFO | `docs/auditorías/2026-11-26-s3-ia-cambios.md:65` | D-01, trazabilidad | SHA verificable; anterioridad del pre-registro y “una sola corrida” no verificadas. |
| H-07 | BAJO | `docs/auditorías/2026-11-26-s3-ia-cambios.md:365` | Reproducibilidad | La igualdad byte a byte prometida no se cumple para los reportes JSON. |
| H-08 | INFO | `mocks/simuladores/src/main/java/ve/impulsatech/ahorramas/simuladores/llm/LlmService.java:24` | R-23, defensa en profundidad | Guardia PII preexistente débil, medida correctamente; no garantiza ausencia universal de PII. |

## Detalle de hallazgos

### H-01 · ALTO · Fidelidad de hechos no comprobada

**Evidencia:** `backend/src/main/java/ve/impulsatech/ahorramas/perfilia/dominio/VerificadorExplicacion.java:83` reduce la distribución a un conjunto de valores; `:111` acepta indistintamente horizonte y metas. `backend/src/test/java/ve/impulsatech/ahorramas/perfilia/evaluacion/OraculoFidelidad.java:105` también usa pertenencia a un conjunto para porcentajes. El caso de uso guarda/muestra el texto cuando `fiel=true` (`ServicioAsistente.java:64`).

**Reproducción ejecutada**, con `Rasgos("proteger",6,"baja","R3",1000,1)` y su clasificación real conservadora:

```text
Tu perfil es conservador. La distribucion es 60 % en stablecoin y 10 % en USD,
10 % en Bs y 20 % en plazo fijo. Horizonte de 6 meses. No es asesoria financiera.
```

Resultado del verificador: `fiel=true`, sin hallazgos. Oráculo: `exacto=true`. La clasificación exige USD 60 % y stablecoin 10 %; el texto invierte la exposición sin ser rechazado. Otro texto, `Tu perfil es conservador. Horizonte de 1 mes. No es asesoria financiera.`, también pasa: 1 coincide con metas, aunque el horizonte es 6.

No es la limitación declarada sobre cifras en letras o frases cualitativas: son hechos numéricos expresamente cubiertos por el contrato. El 100 % M1–M6 sigue siendo correcto para esos operadores, pero M1 selecciona deliberadamente un valor ausente del conjunto y no descubre este fallo.

**Recomendación:** validar las asociaciones instrumento–porcentaje, horizonte–meses, metas–cantidad y regla–porcentaje; rechazar hechos ambiguos o usar respaldo. Mantener el oráculo independiente, pero con verdad esperada por hecho, no solo vocabulario numérico.

**Test sugerido:** permutar porcentajes entre instrumentos, usar el número de metas como horizonte y atribuir un porcentaje permitido a rentabilidad garantizada. Añadir estas mutaciones al arnés y probar el fallback/auditoría HTTP. La corrección no debe alterar `reglas-1.2`.

### H-02 · MEDIO · Falso positivo del aviso

**Evidencia:** `backend/src/main/java/ve/impulsatech/ahorramas/perfilia/dominio/VerificadorExplicacion.java:47` busca cualquier `no` seguido de `asesor` hasta 60 caracteres después, sin comprobar qué se niega.

**Reproducción ejecutada:** `Tu perfil es conservador. No dudes en seguir esta asesoria financiera.` → `fiel=true`, sin hallazgos. La negación afecta a “dudes”, no a la asesoría. El disclaimer fijo del DTO sigue presente: no se afirma que desaparezca de la pantalla, pero el cuerpo aprobado lo contradice.

**Recomendación:** exigir formulaciones inequívocas del aviso para el proveedor simulado, o insertar el aviso determinista y tratar de forma conservadora una explicación que se presenta como asesoría. Evitar presentar esta regex como verificación semántica.

**Test sugerido:** “No dudes… asesoría”, “No ignores esta asesoría” y negación explícita correcta; comprobar `SIN_AVISO`/respaldo en los negativos y conservación de los textos válidos.

### H-03 · ALTO · Decisión concurrente no serializada — preexistente / fuera del diff

**Evidencia verificada en código:** `backend/src/main/java/ve/impulsatech/ahorramas/perfilia/aplicacion/ServicioAsistente.java:89` lee `propuesta` antes de escribir; `backend/src/main/java/ve/impulsatech/ahorramas/perfilia/adaptador/salida/persistencia/PersistenciaPerfilJdbc.java:68` no bloquea; `:78` actualiza sin condición sobre estado ni comprobación de filas. V6:28 solo tiene FK sobre `id_recomendacion`, sin unicidad. `ServicioReglas.java:61` comprueba reglas por meta, no por recomendación.

**Escenario reproducible por intercalado, NO ejecutado contra BD:** dos peticiones con PIN válido leen la misma propuesta. A acepta y crea una regla; B rechaza y espera el UPDATE de A. Al confirmar A, B actualiza incondicionalmente a `rechazada`: queda la regla activa de una recomendación rechazada. Dos aceptaciones hacia metas distintas también pueden crear dos reglas desde una sola propuesta. La idempotencia posterior por `regla:<id>:mov:<id>` no fusiona reglas con identificadores distintos (`ServicioReglas.java:103`).

**Recomendación:** transición atómica `propuesta→decisión` mediante bloqueo de la recomendación o compare-and-set con comprobación de filas, dentro de la misma transacción que crea la regla. Considerar unicidad de regla por recomendación si el contrato establece una sola.

**Test sugerido:** PostgreSQL real, dos clientes y barrera tras la lectura; aceptar/rechazar y aceptar/aceptar con metas distintas. Solo una decisión debe tener efecto; la segunda debe recibir conflicto o el mismo resultado idempotente, sin regla adicional. No es una regresión introducida por R3/R4, pero AGENTS.md obliga a reportar problemas graves vecinos.

### H-04 · MEDIO · Paridad incompleta del modo demo — cálculo preexistente

**Evidencia:** `mobile/ahorra_mas_app/lib/fake/fake_api.dart:1330` clasifica solo por tolerancia. Para baja devuelve USD 70 %, USDT 20 %, Bs 10 % y regla 10 %; `backend/src/main/java/ve/impulsatech/ahorramas/perfilia/dominio/ClasificadorPerfil.java:79` devuelve para conservador USD 60 %, stablecoin 10 %, Bs 10 %, plazo fijo 20 % y regla 8 %. El nuevo `versionModelo` (`fake_api.dart:1354`) declara las mismas reglas/redactor que el núcleo, aunque FakeApi no los reproduce. El disclaimer sí coincide literalmente con el núcleo y el DTO admite la versión nueva.

**Reproducción en código:** evaluar proteger, 6 meses, tolerancia baja en ambos modos. La distribución/regla diverge incluso cuando ambos dan conservador. En tolerancia alta, FakeApi mantiene USD 40 % y la frase “mayor parte … en dólares”, defecto que R3 corrigió en el respaldo del núcleo.

**Recomendación:** fijar rasgos financieros de demo explícitos y usar reglas equivalentes, instrumentos y texto coherentes; alternativamente identificar claramente la recomendación como fixture distinto y justificar por escrito la excepción a la paridad. El sufijo `(demo)` por sí solo no demuestra paridad.

**Test sugerido:** fixtures compartidos de cuestionario+rasgos → perfil/distribución/regla, comparados entre núcleo y FakeApi; caso dinámico que no afirme mayoría en USD. Verificación Flutter pendiente en este entorno.

### H-05 · MEDIO · Upgrade histórico sin prueba

**Evidencia:** `backend/src/test/java/ve/impulsatech/ahorramas/AsistenteHonestidadIntegracionTest.java:28` comprueba estados finales de las versiones, pero no crea una evaluación en V10 antes de aplicar V11. La entrega reconoce el faltante en `docs/auditorías/2026-11-26-s3-ia-cambios.md:311`.

**Verificado en código:** V11 retira primero la pareja antigua y después inserta la nueva; respeta `version_activa_uk` de V5:14 bajo la semilla esperada y no modifica las etiquetas históricas referidas por FK. No se detectó un defecto SQL concreto. **No verificado ejecutando:** upgrade con datos persistidos y preservación de historial.

**Recomendación/test:** BD desechable migrada hasta V10, insertar usuario/evaluación/recomendación histórica válidos, aplicar V11; verificar checksums V1–V10, una sola activa, historial todavía `modelo-0.3`, nuevas evaluaciones `sim-llm-1.0`, y segundo arranque sin migraciones pendientes. No usar ni borrar `backend/data/`. El cierre requiere esa evidencia o aceptación explícita del riesgo por el usuario.

### H-06 · INFO · Límite del pre-registro

**Evidencia:** la entrega `:65` declara hash a las 22:04:44, anterior a la corrida; el JSON archiva el mismo SHA. Se recalculó y coincide. El arnés calcula el hash al producir resultados (`EvaluacionClasificadorTest.java:154`), lo cual acredita contenido, no anterioridad.

**Reproducción/comprobación:** recalcular SHA-256 del generador; comparar con `clasificador.json`. Coinciden, pero ninguno de esos archivos demuestra cuándo se fijaron los parámetros. No se encontró en el paquete IA un registro independiente de ejecución que pruebe la cronología o “una sola corrida”. **No hay evidencia de manipulación; tampoco se certifica esa afirmación histórica.**

**Recomendación:** adjuntar el registro original de la herramienta/conversación con fecha anterior a la corrida, si existe, o calificar explícitamente la anterioridad como declaración del autor. Para futuros ciclos, archivar manifiesto inmutable previo con hash y parámetros. Test sugerido: validar manifiesto contra fuente y resultados; el test no puede probar retroactivamente una fecha.

### H-07 · BAJO · Reproducibilidad semántica, no binaria

**Evidencia:** entrega `:365` promete archivos byte a byte iguales. `SalidaEvaluacion.java:15` no ordena claves, y los reportes incluyen `Map.of`/`Set.of` con orden no estable entre JVM. La comparación ejecutada encontró JSON de clasificador y PII distintos en bytes, iguales al parsearlos; las listas blancas del payload solo cambian de orden. Los CSV deterministas sí coinciden.

**Recomendación:** canonicalizar mapas/conjuntos si se necesitan hashes binarios, o corregir la instrucción a igualdad estructural y normalizar listas que representan conjuntos. Test sugerido: dos JVM independientes y comparación canónica. No invalida ninguna cifra comprobada.

### H-08 · INFO · Debilidad PII preexistente documentada

**Evidencia ejecutada:** corpus real contra `LlmService`: 16 bloqueos correctos, 22 falsos negativos, 7 falsos positivos, 23 verdaderos negativos. El código `:24`/`:25` usa cuatro claves y dígitos contiguos; omite nombres en valores y separadores. R2a mide este estado sin modificarlo, conforme al alcance.

**Escenario:** PII con puntos/guiones o apellidos en claves no reconocidas; los casos están identificados en `guardia-pii.json`. **Recomendación:** documentar el alcance exacto de la guardia y preservar la minimización por construcción del núcleo. Cualquier endurecimiento corresponde a Rop1, con reserva intacta. Test sugerido: repetir ambos corpus y añadir prueba HTTP con el builder real de producción si cambia su serialización. No se observó envío de PII desde el payload IA revisado; este hallazgo no afirma una fuga actual.

## Lo que está bien

- Reglas y umbrales de clasificación intactos. Métricas de referencia latente reproducidas; fórmulas AUC con empates, matriz, bootstrap y sesgos separadas del dominio. Sin cifras fabricadas detectadas en el contraste documental.
- Dominio IA sin flotantes, porcentajes de respaldo con aritmética entera y formato es-VE. Modulith y las seis verificaciones arquitectónicas pasaron.
- El controlador exige PIN antes de decidir (`AsistenteController.java:39`); evaluar solo guarda propuesta. La carrera H-03 no elude autenticación, pero sí rompe la exclusividad de la decisión.
- Payload explícito con seudónimo y rasgos enumerados; 4.320 casos conformes. El descarte guarda códigos y versión, no texto del LLM. Respaldo disponible cuando no hay respuesta.
- V11 nueva, V5/V9 intactas; una sola versión activa por índice y etiquetas históricas por FK. Disclaimer corregido en núcleo y FakeApi, visible en `asistente_screen.dart:275`.
- Limitaciones L1/L2, simulación académica, revisión humana pendiente y ausencia de usuarios reales declaradas. No se presentaron las metas de aceptación/comprensión de la ficha IA como resultados medidos.

Observación contractual adicional: `docs/contrato-api.md:268` termina con “Lo mismo si el proveedor no responde”. El respaldo sí ocurre, pero `ServicioAsistente.java:77` no emite `IA_EXPLICACION_DESCARTADA` cuando el Optional está vacío. Conviene precisar que “lo mismo” se refiere al respaldo, no al evento; `fuenteExplicacion=respaldo` sí queda en `IA_RECOMENDACION`.

## Condiciones para aprobar

1. Corregir H-01 y H-03, con pruebas de regresión y re-auditoría del diff real. Resolver H-02 y H-04 o presentar justificación aceptada expresamente por el usuario para los MEDIO.
2. Cerrar H-05 mediante upgrade desechable con historial, o aceptación explícita del riesgo. No aplicar una V11 todavía en revisión sobre los datos del usuario para producir evidencia.
3. Reejecutar las integraciones/OE4 en un entorno donde PostgreSQL arranque y aportar resultados; completar Flutter analyze/test. R2c/E2E deben acompañar el cierre con evidencia trazable; no sustituirlos por esta inspección de JSON.
4. Mantener las cifras R1 y la advertencia de validez sintética; no ajustar generador ni reglas para mejorar resultados. Precisar el límite temporal del pre-registro (H-06), la comparación canónica (H-07) y las garantías PII acotadas (H-08).

No se aprueba el paquete por el número de tests verdes: las reproducciones negativas H-01/H-02 pasan precisamente los verificadores actuales. La aprobación requiere cerrar los hechos señalados y la evidencia pendiente, no solo volver a ejecutar las mismas pruebas.

---

## Ronda 2 · Re-auditoría de Fase E

**Fecha:** 2026-11-26 · **Auditor:** Codex · **Veredicto: RECHAZADO**.

El rechazo de esta ronda es **por el cierre probatorio pendiente de H-03/C-02**, no por haber reproducido la carrera con el código corregido. El compare-and-set y el orden transaccional son correctos en la revisión estática y sus cuatro pruebas unitarias pasan. Sin embargo, `2026-11-26-s3-ia-cierre.md:260` exige ejecución real de la prueba concurrente por al menos un auditor. Mi intento no pudo arrancar PostgreSQL. La entrega documenta una corrida y su control negativo del Carpintero; no los convierto en una ejecución independiente. No consulté ninguna sección del informe de Auditor-Claude, incluida su ronda 2.

**Confianza:** alta en los cierres comprobados con código, unitarias, JShell y comparación de artefactos; reducida en integración, concurrencia real, Flutter y E2E. No se certifica ausencia global de regresiones ni se aprueban los otros paquetes en curso.

### Alcance y contexto leído

- `AGENTS.md`, especialmente §4; `CLAUDE.md`, especialmente §4 y §6; `README.md`, `PRODUCT.md`, `DESIGN.md`.
- `docs/arquitectura.md`, `docs/contrato-api.md`, `docs/contrato-simuladores.md`.
- `2026-11-26-s3-plan.md` (contexto, decisiones y rebanadas IA), `2026-11-26-s3-decisiones.md`, `2026-11-26-s3-ia-cambios.md` (ronda 1 y Fase E), `2026-11-26-s3-ia-cierre.md` (consolidación de ronda 1, E-1…E-9 y condiciones), y mi informe de ronda 1.
- Código real de `VerificadorExplicacion`, `OraculoFidelidad`, `ServicioAsistente`, `PuertosPerfil`, `PersistenciaPerfilJdbc`, `ClasificadorPerfil`; pruebas de guardrail, oráculo, CAS, concurrencia, payload, hashes y evaluación. Vecinos: controlador REST, redactor HTTP, `ServicioCofreApi`, `ServicioReglas`, `SistemasExternosFalsos`, `CumplimientoEIaIntegracionTest`; SQL V5/V11 y comparación V1…V11; `FakeApi` y su nuevo test.
- Evidencia bajo `2026-11-26-s3-evidencias/ia/`: JSON actuales, históricos y comparación del verificador antiguo, dataset/hash, CSV ROC/sesgos y procedimiento de upgrade.
- Las referencias conceptuales y C4/OpenAPI/certificación de `Documentos/` se mantienen como contexto de la ronda 1, cuyo informe fue releído; **no se volvieron a extraer ni se consultó Lucid** en esta re-auditoría limitada a correcciones. No se atribuye contenido nuevo a esos modelos. El esquema SQL y los contratos vigentes sustentan la revisión actual.

U-06 exige replicar las reglas en el fake; U-07 autoriza `.gitattributes`; U-09 descarta por ahora la unicidad adicional en BD. La instrucción específica de esta ronda de **no usar 8080/8090** prevalece sobre U-08. No se levantaron esos servicios. DevSecOps, Seguridad, conciliación y SQL ajeno al paquete IA quedan fuera de alcance.

**Diff nuevo:** comparé por contenido el árbol principal con `scratchpad/snap-ia-codex` (ronda 1), además del diff Git y los archivos nuevos. También contrasté 29 archivos IA/test/fake del principal con el snapshot de ejecución: sin diferencias. `ClasificadorPerfil.java` y `GeneradorDatasetSintetico.java` permanecen idénticos a ronda 1; las migraciones V1…V11 tampoco cambiaron. V12 de cuarentena pertenece a conciliación y no se audita aquí.

Todas las ejecuciones de pruebas se hicieron desde:

```text
C:\Users\sebas\AppData\Local\Temp\claude\65e6b03abaaf1487\5fb98da3-281d-4361-9afe-a9c17d62f9da\scratchpad\snap-ia-r2-codex\
```

En el repositorio principal solo se actualizó este informe. La ronda 1 se conserva, salvo la actualización explícita del veredicto de cabecera; sus cifras, hallazgos y conclusiones son históricos.

### Evidencia ejecutada por Codex

Directorios relativos al snapshot anterior; los resultados de terceros se separan abajo.

| Comando / comprobación | Resultado real |
|---|---|
| `backend: .\mvnw.cmd -B test '-Dtest=ServicioAsistenteDecisionTest,VerificadorExplicacionTest,OraculoFidelidadTest,SalidaEvaluacionTest,ArquitecturaTest,EvaluacionClasificadorTest,PayloadLlmSeudonimizadoTest,EvaluacionGuardrailSalidaTest'` | **BUILD SUCCESS**, salida 0: **49 tests, 0 fallos, 0 errores, 0 omitidos**, 25,109 s. |
| Desglose anterior | CAS servicio 4; verificador 17; oráculo 15; hash/serialización 3; arquitectura 6; clasificador 2; payload 1; evaluación guardrail 1. |
| `backend: jshell --class-path 'target/classes;target/test-classes' -` con entradas por stdin descritas abajo | Salida 0. Tres textos rechazados y oráculo de intercambio `false`. |
| `backend: .\mvnw.cmd -B test '-Dtest=DecisionRecomendacionConcurrenteIntegracionTest,CumplimientoEIaIntegracionTest,AsistenteHonestidadIntegracionTest,Oe4ConciliacionIntegracionTest'` | **BUILD FAILURE**, salida 1: 13 tests, 0 fallos de aserción, **13 errores de contexto**, 19,108 s. Su lógica de integración **NO EJECUTADA**. |
| Causa de integración | `pg_ctl: could not create restricted token: error code 87`; `could not start server: error code 3`; espera de arranque agotada a los 10 s. Puerto aleatorio 58289; Spring configurado con puerto 0. No se alcanzó Flyway ni los escenarios concurrentes/OE4. |
| `mocks/simuladores: .\mvnw.cmd -B test` | **BUILD SUCCESS**, salida 0: **31 tests, 0 fallos, 0 errores, 0 omitidos**, 7,977 s. |
| Python por stdin: comparación binaria de JSON/CSV regenerados contra evidencia principal | Idénticos: `clasificador.json`, `clasificador.md`, `payload-llm.json`, `guardia-pii.json`, dataset, sesgos y cinco ROC. La sección `respaldo` de `guardrail-salida.json` es estructuralmente idéntica. |
| Python por stdin: comparación con snapshot de ronda 1 | Seis JSON históricos preservados byte a byte: clasificador, PII, guardrail, LLM, LLM antes de R3 y payload. El archivo `guardrail-salida-operadores-ronda2-con-verificador-ronda1.json` es una **medición nueva**, no un histórico que deba existir en el snapshot antiguo. |
| `git check-attr text eol -- 'docs/auditorías/2026-11-26-s3-evidencias/ia/dataset.csv' 'mocks/simuladores/src/test/resources/evaluacion/corpus-pii-reserva.jsonl' 'backend/src/test/java/ve/impulsatech/ahorramas/perfilia/evaluacion/GeneradorDatasetSintetico.java'` | Evidencia y corpus: `text: unset`; generador: `text: set`, `eol: lf`. |
| `rg -n '\bdouble\b|\bfloat\b|100\.0' backend/src/main/java/ve/impulsatech/ahorramas/perfilia` | Sin coincidencias (salida 1 de `rg`, esperada). |
| `flutter analyze`, `flutter test` | **NO EJECUTADOS en ronda 2**. Se conserva el impedimento de bootstrap/lock del SDK documentado en ronda 1 y no se modifica el SDK fuera del snapshot. No se reclama un nuevo intento ni un resultado verde propio. |
| Suite completa del núcleo, upgrade V10→V11 y control negativo concurrente | **NO EJECUTADOS por Codex en ronda 2**: el intento dirigido confirmó que PostgreSQL no arranca; no se alteró código para introducir la mutación negativa. |
| `EvaluacionLlmVivoTest`, rama HTTP viva del guardrail y `python scripts/prueba_e2e.py` | **NO EJECUTADOS por Codex**: no se levantó un simulador vivo ni el núcleo; 8080/8090 prohibidos para esta tarea. |

No se interpreta `BUILD FAILURE` de infraestructura como prueba de un defecto del CAS. Tampoco se interpreta una prueba que no llegó a ejecutarse como evidencia de su corrección.

### Reproducciones negativas y cifras

JShell importó `perfilia.dominio.*` y `perfilia.evaluacion.*`; construyó `Rasgos("proteger",6,"baja","R3",1000,1)`, su clasificación real y `Hechos(c.perfil(),6,1,c.distribucionPb(),800)`. Se repitieron las entradas de ronda 1:

| Entrada | Salida propia de ronda 2 |
|---|---|
| `Tu perfil es conservador. La distribucion es 60 % en stablecoin y 10 % en USD, 10 % en Bs y 20 % en plazo fijo. Horizonte de 6 meses. No es asesoria financiera.` | `Resultado[fiel=false, hallazgos=[PORCENTAJE_NO_SOPORTADO]]` |
| `Tu perfil es conservador. Horizonte de 1 mes. No es asesoria financiera.` | `Resultado[fiel=false, hallazgos=[CIFRA_NO_SOPORTADA]]` |
| `Tu perfil es conservador. No dudes en seguir esta asesoria financiera.` | `Resultado[fiel=false, hallazgos=[SIN_AVISO]]` |
| `OraculoFidelidad.juzgar(textoIntercambiado,h).exacto()` | `false` |

Las pruebas verdes incluyen regla atribuida a instrumento/rendimiento, `1060 %`, avisos ambiguos y texto válido del simulador. El respaldo pasó sus **86.400 combinaciones** (`VerificadorExplicacionTest.java:170`).

Contraste de §R2.1 de la entrega con los JSON:

| Operador | R1 sobre operadores nuevos: respaldo / LLM | R2: respaldo / LLM |
|---|---|---|
| M7 intercambio | 0/1.000 · 0/500 | 1.000/1.000 · 500/500 |
| M8 metas como horizonte | 0/995 · 0/498 | 995/995 · 498/498 |
| M9 regla fuera de ingreso | 0/1.000 · 0/500 | 1.000/1.000 · 500/500 |
| M10 dígitos previos | 872/1.000 · 446/500 | 1.000/1.000 · 500/500 |

Los conteos de R2 incluyen el código esperado; M1…M6 permanecen en 100 %. Falsos positivos: 0/1.000 y 0/500; L1/L2 permanecen en 0 % de detección. **Reproduje la columna R2/respaldo**; las otras columnas fueron contrastadas con los archivos, no ejecutadas de nuevo. El 100 % no representa garantía semántica general.

`llm.json` conserva los valores de ronda 1 salvo `definiciones`: 500/500 exactos por fuente, cero alucinaciones, 2.732 afirmaciones numéricas del LLM, 189 cualitativas verificables y 268 generales. `clasificador.json` y `guardia-pii.json` conservan todos sus valores. El payload ordena las listas blancas; esto cambia el orden de arrays, no las claves permitidas. No debe describirse como igualdad literal de todos los arrays históricos.

Hashes verificados: generador normalizado `754549e090799522b1ff141d576edf44db6461d333c7c13b7208a2284f3539d4` (test verde); dataset binario `515b20ee10080b238008d0dea7cd2adc5d23c7718b22c8ca52a58bb5f4b726a3` (Python y regeneración). Las cifras de clasificación y su referencia sintética no se ajustaron.

### Estado de hallazgos anteriores

Las rutas Java abreviadas se entienden bajo `backend/src/main/java/ve/impulsatech/ahorramas/` o `backend/src/test/java/ve/impulsatech/ahorramas/`, según sean producción o pruebas. Todas las líneas citadas son del repositorio principal.

| ID | Severidad original | Estado Ronda 2 | Evidencia y conclusión |
|---|---|---|---|
| H-01 / C-01 | ALTO | **CERRADO** | `perfilia/dominio/VerificadorExplicacion.java:50`, `:126`, `:143`; `perfilia/evaluacion/OraculoFidelidad.java:188`. Asociaciones por instrumento/regla/unidad y límite izquierdo; negativas propias ahora rechazadas, M7…M10 de respaldo reproducidos. |
| H-02 / C-03 | MEDIO | **CERRADO** | `VerificadorExplicacion.java:61`, `:157`; `VerificadorExplicacionTest.java:136`. Negación directa y rechazo de asesoría afirmada; reproducción propia y unitarias verdes. |
| H-03 / C-02 | ALTO | **CORREGIDO EN CÓDIGO; CIERRE PENDIENTE** | `perfilia/adaptador/salida/persistencia/PersistenciaPerfilJdbc.java:82`; `perfilia/aplicacion/ServicioAsistente.java:87`, `:96`, `:102`, `:107`. CAS dentro de la transacción antes del efecto; 4 unitarias verdes. Falta satisfacer la ejecución por auditor exigida en `2026-11-26-s3-ia-cierre.md:260`. |
| H-04 / C-04 | MEDIO | **CERRADO EN REVISIÓN ESTÁTICA** | `mobile/ahorra_mas_app/lib/fake/fake_api.dart:1333` replica puntajes, umbrales, instrumentos y 800/1.200/1.500 pb; `:1370` construye respaldo coherente. `test/fake/fake_api_asistente_test.dart:28` contiene tabla de 27 casos. Ejecución Flutter propia pendiente, sin defecto de paridad observado en el alcance corregido. |
| H-05 / C-08 | MEDIO | **CERRADO CON EVIDENCIA DOCUMENTAL** | `2026-11-26-s3-evidencias/ia/upgrade-v10-v11.txt:5` archiva procedimiento y salida: upgrade, validate, etiqueta histórica, repetición sin migraciones y versión activa única. Complementa la ejecución independiente de ronda 1 ya consolidada por el Líder (§4.3). No lo ejecuté en esta ronda. V11 no cambió. |
| H-06 / C-06 | INFO | **VIGENTE** | `2026-11-26-s3-ia-cambios.md:65`: el hash acredita contenido, no anterioridad ni número histórico de corridas. La normalización de E-4 no elimina esta limitación. |
| H-07 / C-07 | BAJO | **CERRADO** | `perfilia/evaluacion/SalidaEvaluacion.java:24`, `PayloadLlmSeudonimizadoTest.java:94`; mapas y conjuntos ordenados. Regeneración propia coincide byte a byte con evidencia nueva. |
| H-08 / C-10 | INFO | **VIGENTE, SIN REGRESIÓN OBSERVADA** | Guardia del proveedor sin endurecer; corpus reproducido en los 31 tests. Minimización por construcción sigue pasando 4.320 payloads. Los límites PII siguen necesitando documentación acotada. |

**Hallazgos nuevos de código: ninguno confirmado en este alcance.** H-03 no se duplica como un nuevo hallazgo ni se presenta como carrera reproducida tras la corrección.

### Detalle de E-2 y cierre probatorio de H-03

`PersistenciaPerfilJdbc.decidir` ejecuta `UPDATE ... WHERE id_recomendacion = :id AND estatus = 'propuesta'` y devuelve `update() == 1`. El servicio exige el resultado antes de crear la regla, también al expirar. La excepción de conflicto evita regla y auditoría en el perdedor; `ServicioAsistenteDecisionTest.java:52` y los otros tres casos lo verifican. El controlador conserva PIN (`AsistenteController.java:39`) y los efectos del Cofre participan en la transacción (`cofre/aplicacion/ServicioCofreApi.java:39`). No se requiere la migración que U-09 excluyó.

La prueba real existe y está bien dirigida: `DecisionRecomendacionConcurrenteIntegracionTest.java:47` lanza dos solicitudes tras un latch; `:72` ejercita aceptar/rechazar 20 veces; `:99` ejercita dos aceptaciones hacia metas distintas 20 veces; comprueba estados HTTP y filas de reglas. La barrera es de salida, no posterior a las dos lecturas: por sí sola no garantiza que toda repetición fuerce el intercalado original. Por eso el control negativo documentado es relevante.

La entrega `2026-11-26-s3-ia-cambios.md:470` y `:598` declara que quitar la condición produjo 2/3 fallos y dos respuestas 200, y que restaurarla devolvió 3/3 verdes. **Verifiqué que el CAS está restaurado en el código**, pero no reproduje esa corrida ni dispongo aquí de un log independiente de auditor dentro de la evidencia IA leída. Los 150 tests, OE4 verde, 64 Flutter y 34 pasos E2E de `:600` en adelante son resultados del Carpintero, no propios.

**Recomendación concreta para cerrar:** anexar a la consolidación el comando, salida y resultado de `DecisionRecomendacionConcurrenteIntegracionTest` ejecutado por un auditor sobre este mismo código en un entorno donde PostgreSQL arranque; conservar la evidencia del control negativo. No hace falta volver a implementar el CAS. Si Auditor-Claude lo ejecutó en su ronda 2, el Líder puede aportar esa evidencia después de este veredicto independiente para cerrar H-03. No se afirma que dicha ejecución no exista; no se ha consultado por independencia.

### E-4 y E-6…E-9; regresiones

- **E-4:** `SalidaEvaluacion.java:65` normaliza CRLF/CR a LF; `SalidaEvaluacionTest.java:22` y `:35` pasan. `.gitattributes:6` preserva bytes de evidencia, `:9` los del corpus y `:12` fija LF del generador. Verificado con `git check-attr`; clon real con autocrlf **NO EJECUTADO**, sin commit autorizado.
- **E-6:** serialización determinista confirmada para los artefactos regenerados; la comparación de guardrail vivo exige la misma configuración de URL/fuente. La advertencia sobre orden de arrays históricos del payload no cambia sus métricas.
- **E-7:** `docs/contrato-api.md:266`, `:270`, `:273` distingue respaldo por ausencia del proveedor, evento de descarte y versión vigente, y añade el 409. Coincide con el caso de uso.
- **E-8:** la corrección narrativa está en `2026-11-26-s3-ia-cambios.md:539`. No encontré logs R0 ni del control negativo en el directorio de evidencia IA; el conteo histórico de avisos y la ausencia de procesos huérfanos quedan **NO VERIFICADOS independientemente**. No impide reconocer la corrección documental, ni se fabrica una causa del aviso de Surefire.
- **E-9:** procedimiento y salida archivados, leídos; se acepta como cierre documental junto con la consolidación independiente de ronda 1. La rama que intenta una segunda versión activa captura cualquier excepción: la etiqueta textual del índice no sustituye la comprobación del SQLSTATE/constraint. No se deriva de ello un defecto de V11; el índice real está presente en `V5__perfil_ia.sql:14` y no cambió.
- **R-01 / arquitectura:** las seis pruebas arquitectónicas pasaron, incluido Modulith; dominio IA sin flotantes. No se observaron nuevas dependencias entre capas o módulos.
- **R-13 / R-23:** PIN conservado; decisión atómica revisada; payload mínimo y distribuciones de 10.000 pb comprobados en pruebas sin BD. El descarte conserva códigos, nunca texto del LLM (`ServicioAsistente.java:77`). Test HTTP nuevo en `CumplimientoEIaIntegracionTest.java:87`, inspeccionado pero no ejecutado por el impedimento de BD.
- **Migraciones / OE4:** V1…V11 idénticas al snapshot de ronda 1 y al de ejecución. No se afirma OE4 verde propio: quedó bloqueado antes de su escenario de 500 transacciones. Los cambios concurrentes de conciliación/V12 están excluidos.

### Lo que está bien y condición restante

Las correcciones atacan los hechos reproducidos, conservan las reglas y el generador, muestran honestamente las cifras antes/después y preservan los históricos. Las pruebas propias confirman guardrail, oráculo, fallback exhaustivo, límites arquitectónicos, payload y hashes. El CAS es local y respeta el puerto de persistencia y la transacción.

Para pasar a **APROBADO CON OBSERVACIONES** queda acreditar la ejecución concurrente por un auditor exigida para C-02, y consignar en la consolidación la evidencia externa de integración/Flutter que este entorno no pudo producir. H-06 y H-08 permanecen INFO, sin bloqueo. La evidencia puede cerrar la reserva sin cambios funcionales si corresponde a este mismo diff. No se requiere permiso adicional para una corrección inexistente ni se inventa una aprobación basada solo en el resumen del implementador.
