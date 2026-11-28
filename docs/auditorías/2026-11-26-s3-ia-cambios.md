# 2026-11-26-s3-ia · Entrega del Carpintero — Paquete IA (R0, R1, R2a, R2b, R3, R4, R2c, R3-eval)

| Campo | Valor |
|---|---|
| Estado | `EN_DOBLE_AUDITORIA` — **ronda 2** (Fase E tras el cierre `2026-11-26-s3-ia-cierre.md`, veredicto OBSERVADO). Ver la sección final «Ronda 2 (Fase E)» |
| Autor | Carpintero-IA (subagente Claude) |
| Fecha | 2026-11-26 |
| Plan | `docs/auditorías/2026-11-26-s3-plan.md` · decisiones `docs/auditorías/2026-11-26-s3-decisiones.md` (U-01 aprueba R4) |
| Auditoría obligatoria | R3 (guardrail de salida, capa de aplicación, auditoría) y R4 (migración V11 + contrato). R1/R2/R3-eval: recomendada (evidencia central de IA) |
| Commit/push | Ninguno |

> **Auditor externo (Codex): no leas 2026-11-26-s3-ia-auditoria-claude.md antes de emitir tu veredicto.**
> En la ronda 2, re-audita el **nuevo diff** (sección «Ronda 2») sin leer antes la re-auditoría de Auditor-Claude.

No me auto-apruebo: todo lo de abajo es lo que hice y lo que ejecuté. Lo verifican Auditor-Claude ∥ Codex.

---

## 1 · Contexto leído (Paso 0)

- `CLAUDE.md`, `AGENTS.md` (completos).
- `README.md`, `PRODUCT.md` (completos); `DESIGN.md` (avisos de IA, reglas de marca; búsqueda dirigida).
- `docs/arquitectura.md`, `docs/contrato-api.md`, `docs/contrato-simuladores.md` (completos).
- `docs/auditorías/2026-11-26-s3-plan.md` (completo, 751 líneas) y `2026-11-26-s3-decisiones.md` (completo).
- Código real del módulo `perfilia` completo: `ClasificadorPerfil`, `ServicioAsistente`, `AsistentePerfil`, `PuertosPerfil`,
  `AsistenteController`, `RedactorLlmHttp`, `PersistenciaPerfilJdbc`, `package-info.java`.
- Vecinos: `ServicioConsolidado.rasgos` (:120-138), `ServicioAcceso.nuevoSeudonimo` (:214-219), `UsuariosApi.seudonimo`,
  `compartido/auditoria/Auditoria.java`, `HubIntegracionesConfig`, `PropiedadesIntegraciones`, `V1` (tabla `auditoria.evento`),
  `V2:22` (`id_seudonimo`), `V5__perfil_ia.sql` (completo), `V9__datos_semilla.sql:57-61`, `application.yml` (directorios de datos).
- Simulador LLM: `LlmService.java`, `LlmController.java`, `ApiException.java`, `OtrosSimuladoresTest.java`, `PruebaBase.java`.
- Pruebas: `ArquitecturaTest`, `CumplimientoEIaIntegracionTest`, `OtrosDominiosTest`, `SistemasExternosFalsos`, `PruebaIntegracion`,
  `ClienteApi`, `application-test.yml`, `backend/pom.xml` (surefire), `mocks/simuladores/pom.xml`.
- Flutter: `lib/fake/fake_api.dart:1324-1362`, `lib/features/asistente/data/http_asistente_repository.dart`,
  `test/data/dto_contrato_test.dart`, `test/fake/fake_api_test.dart`, `test/widget/recorrido_test.dart` (textos de aviso).
- `scripts/prueba_e2e.py` (sección asistente IA).
- Referencias en texto del scratchpad: no las necesité más allá de lo que el plan ya cita (no las abrí; no se usan cifras de ellas).

No hubo archivos que no pudiera leer.

---

## 2 · Qué hice y por qué, por rebanada

### R0 · Línea base (sin cambios de código)
Conteos reales **antes de tocar nada** (el `README.md` dice 68 / 30 / 55; las cifras reales son otras — lo sincroniza R10):

| Suite | Comando | Resultado |
|---|---|---|
| Núcleo | `cd backend && ./mvnw -B test` | **73** pruebas, 0 fallos, 0 omitidas, BUILD SUCCESS (1 min 03 s) |
| Simuladores | `cd mocks/simuladores && ./mvnw -B test` | **30** pruebas, 0 fallos, BUILD SUCCESS (14 s) |
| App | `flutter analyze` / `flutter test` | `No issues found!` / **60** pruebas, `All tests passed!` |

Ningún rojo previo.

### R1 · Dataset sintético + arnés de métricas del clasificador (solo pruebas)
- **Generador `gen-1.0`** (`GeneradorDatasetSintetico`): modelo latente del plan D-01. Latentes: tolerancia `T ~ N(0,1)`;
  mezcla 50 % informales / 50 % formales; ingreso mensual log-normal en USD céntimos (`long`, mediana 30 000 cts, σ 0,8);
  volatilidad real por tipo (formal |N(1 200, 600)| pb, informal |N(4 000, 1 500)| pb); horizonte log-normal (mediana 18 meses,
  σ 0,9, en [1, 120]); capacidad `C = 0,6·z(ln ingreso) − 0,4·z(v*) + N(0, 0,5)`; puntaje `S = 0,5·T + 0,3·C + 0,2·z(ln H) + N(0, 0,3)`;
  referencia: `S < −0,15` conservador, `S < 0,55` moderado, si no dinámico. Observables: tolerancia declarada = `T + N(0, 0,6)`
  con cortes ±0,5; objetivo por softmax de utilidades (proteger −0,8·T; meta corta −0,5·zH; crecer 0,8·T + 0,5·zH);
  `horizonteMeses = round(H)`; ingreso observado en la ventana de 30 días con ruido log-normal (σ 0,10 formal, 0,35 informal)
  → `ClasificadorPerfil.rangoIngreso` real; volatilidad observada `v* + N(0, 500)`; metas 0–3 (30/40/20/10 %). Todos los
  parámetros en `Parametros.GEN_1_0`. `java.util.Random(20261126)`, consumo secuencial por fila ⇒ `generar(500)` = primeras
  500 filas de `generar(10 000)` (probado). Sin PII: `idSintetico` secuencial.
- **Pre-registro:** SHA-256 del código fuente del generador registrado a las **2026-11-26T22:04:44-04:00, antes de la primera
  ejecución**: `754549e090799522b1ff141d576edf44db6461d333c7c13b7208a2284f3539d4`. Es el mismo valor que la prueba escribe en
  `clasificador.json → sha256FuenteGenerador` y el mismo al cierre (verificado con `sha256sum`). **Hubo una sola corrida del
  generador `gen-1.0`; no se cambió ningún parámetro después de ver resultados.**
- **Métricas** (`MetricasClasificacion`): matriz 3×3, P/R/F1 por clase, macro y ponderado, exactitud, AUC Mann–Whitney con empates
  a 0,5 (OvR según D-02 y las dos ordinales), ROC, IC 95 % bootstrap (1 000 remuestreos, semilla 20261127, percentiles).
  `AnalisisSesgo`: sobre-riesgo / sub-clasificación, por grupo y brechas. Puntaje de moderado = `−|2·puntaje − 7|` (equivalente
  entero de `−|puntaje − 3,5|`, solo importa el orden).
- **Prueba** `EvaluacionClasificadorTest`: genera N = 10 000, clasifica con `ClasificadorPerfil.clasificar` **real**, compara con la
  referencia y con dos líneas base (clase mayoritaria; solo tolerancia declarada). Afirma **solo invariantes** (D-04).

### R2a · Corpus adversarial de PII contra la guardia del proveedor
- `corpus-pii-desarrollo.jsonl` (37 casos: 20 bloquear / 17 permitir) y `corpus-pii-reserva.jsonl` (31: 18 / 13) escritos a la vez,
  **antes** de cualquier endurecimiento. Total 68, 30 benignos (44 %). 16 categorías positivas del plan + control "clave conocida";
  12 categorías benignas (payload real, seudónimo de 9 dígitos en los bordes, horizontes límite, montos benignos ≥ 7 dígitos como
  `valorBsX10000`, claves benignas que contienen "nombre"/"telefono", fechas, textos con "tasa BCV"…).
- `EvaluacionGuardiaPiiTest` llama a `new LlmService().explicar(json)` real (sin contexto Spring). `LlmService.java` **no se tocó**.

### R2b · Payload seudonimizado por construcción
- `PayloadLlmSeudonimizadoTest`: `RestClient.Builder` + `MockRestServiceServer` capturan el cuerpo HTTP real de `RedactorLlmHttp`
  para 3 objetivos × 3 tolerancias × 5 rangos × 6 horizontes (1, 6, 7, 24, 25, 120) × 4 volatilidades (0, 2 999, 3 000, 10 000)
  × 4 metas (0–3) = **4 320** casos, con seudónimos en los bordes del rango real (100 000 000 y 999 999 998). Afirma lista blanca de
  claves (raíz, rasgos, distribución), enumerados/enteros acotados, Σ = 10 000 (R-23), perfil = el calculado, sin `@` y sin
  secuencias de ≥ 7 dígitos salvo el seudónimo.

### R2c · Exactitud y alucinación del texto (simulador vivo)
- `OraculoFidelidad` (solo pruebas, implementación **distinta** del verificador de producción: análisis por oraciones) +
  `OraculoFidelidadTest` (10 textos de juguete con verdad conocida).
- `EvaluacionLlmVivoTest` (se omite sin `-Dahorra.eval.llm-url`): primeros 500 casos de `gen-1.0`, reglas reales,
  `RedactorLlmHttp` real contra el simulador vivo, y respaldo. Escribe `llm.json` y `muestra-revision-humana.csv` (30 textos,
  semilla 20261128, columnas de la rúbrica **vacías**: las llena el equipo).
- Lo corrí **dos veces con el simulador vivo**: antes de modificar el respaldo (R3) y después, para reportar "antes" y
  "después" reales (ver §5 y desviación D-2).

### R3 · Guardrail de salida en el núcleo + respaldo correcto (doble auditoría obligatoria)
- **Nuevo** `perfilia/dominio/VerificadorExplicacion` (dominio puro, sin `double`, sin frameworks): `verificar(Clasificacion, Rasgos, texto)
  → Resultado(fiel, hallazgos)` con códigos estables `PERFIL_DISTINTO`, `PORCENTAJE_NO_SOPORTADO`, `CIFRA_NO_SOPORTADA`, `SIN_AVISO`,
  `POSIBLE_PII`. Porcentajes soportados = los de la distribución + el de la regla sugerida; cifras soportadas = horizonte y metas activas.
  PII = `@`, prefijo `+<dígito>` o ≥ 7 dígitos con o sin separadores (espacio, punto, guion).
- `ServicioAsistente.evaluar`: si el LLM responde y su texto **no** es fiel ⇒ se guarda y muestra el **respaldo** y se registra
  `IA_EXPLICACION_DESCARTADA` (entidad `RECOMENDACION_IA`, id de la recomendación) con **solo** `hallazgos` y `version` — nunca el
  texto del LLM. Además `IA_RECOMENDACION` gana `fuenteExplicacion: llm|respaldo` (ver desviación D-4). Si el LLM no responde,
  igual que antes (respaldo). La aprobación con PIN (R-13) **no se tocó**.
- `ClasificadorPerfil.explicacionRespaldo`: porcentajes desde pb con aritmética entera y formato es-VE (`ClasificadorPerfil.porcentaje`:
  800 → `8 %`, 1250 → `12,50 %`), nombre "dinámico" con tilde, distribución completa, "la mayor parte queda en divisas (USD y
  stablecoin)" **solo** si USD + stablecoin > 50 % (calculado), y el aviso `AVISO_EXPLICACION` ("Es una simulación informativa, no
  asesoría financiera."). Se eliminó el único `double` del módulo (`valor() / 100.0`). **`clasificar` y sus umbrales no se tocaron.**
- Pruebas: `SistemasExternosFalsos` → nuevo `LlmFalso` (registra el seudónimo recibido; texto fiel por defecto; modo `infiel`).
  `CumplimientoEIaIntegracionTest`: la aserción de la antigua línea 34 ahora comprueba que el LLM recibió exactamente el
  `id_seudonimo` del usuario (consultado en BD) y que el texto fiel se muestra tal cual; caso nuevo "LLM infiel ⇒ respaldo +
  `IA_EXPLICACION_DESCARTADA` con códigos y sin texto del LLM + `fuenteExplicacion: respaldo`". La prueba de aprobación con PIN
  sigue igual. `VerificadorExplicacionTest`: un caso por código, PII de 5 formas, texto vacío, y la **propiedad** "el respaldo es
  fiel para las 86 400 combinaciones" (3 × 3 × 5 × 120 horizontes × 4 volatilidades × 4 metas).

### R4 · Honestidad de la versión y del aviso (U-01, doble auditoría obligatoria)
- **Nueva** `V11__version_modelo_honesta.sql`: retira `('reglas-1.2','modelo-0.3')` (`UPDATE … estatus = 'retirada'`) e inserta
  `('reglas-1.2','sim-llm-1.0', 2026-11-26, 'activa')`. Respeta `version_activa_uk` (V5:14). V9 **no se editó**; las evaluaciones
  antiguas conservan su versión histórica por FK.
- `AsistentePerfil.DISCLAIMER`: sin "modelo entrenado"; conserva "no constituye asesoría" y agrega "Simulación informativa".
- `fake_api.dart`: `versionModelo 'reglas-1.2 / sim-llm-1.0 (demo)'` y el mismo aviso del núcleo (paridad).
  `test/data/dto_contrato_test.dart`: fixture del contrato con la versión nueva. `http_asistente_repository.dart:9` revisado:
  su aviso por defecto ("generada por IA … no asesoría financiera") no afirma un modelo entrenado → **sin cambio**.
- `docs/contrato-api.md` §6: ejemplo `versionModelo`, significado `<reglas> / <redactor>` y nota del guardrail de salida.
- Nueva `AsistenteHonestidadIntegracionTest` (archivo aparte para no chocar con R3): `versionModelo == "reglas-1.2 / sim-llm-1.0"`
  en evaluación e historial; aviso sin "entrenado"; una sola versión activa y `modelo-0.3` retirada.

### R3-eval · Evaluación del guardrail de salida por mutaciones
- `EvaluacionGuardrailSalidaTest`: textos limpios = respaldo (1 000 casos de `gen-1.0`) y, con `-Dahorra.eval.llm-url`, textos reales
  de `sim-llm-1.0` (500). Operadores del plan M1 porcentaje, M2 cifra inventada, M3 perfil, M4 horizonte, M5 sin aviso, M6 PII
  (3 variantes rotando). Detección = `fiel == false`; además "con el código esperado". FPR sobre textos limpios.
- Añadí dos operadores **fuera de diseño** (L1 cifra en letras, L2 afirmación cualitativa falsa) que miden los puntos ciegos
  declarados del verificador, reportados aparte (desviación D-3). **No ajusté el verificador** a ellos.
- `RedactorLlmParaEvaluacion` (solo pruebas) expone el `RedactorLlmHttp` real (package-private) a los arneses.

---

## 3 · Archivos

**Creados — producción**
- `backend/src/main/java/ve/impulsatech/ahorramas/perfilia/dominio/VerificadorExplicacion.java`
- `backend/src/main/resources/db/migration/V11__version_modelo_honesta.sql`

**Modificados — producción**
- `backend/src/main/java/ve/impulsatech/ahorramas/perfilia/aplicacion/ServicioAsistente.java` (guardrail + auditoría)
- `backend/src/main/java/ve/impulsatech/ahorramas/perfilia/dominio/ClasificadorPerfil.java` (solo `explicacionRespaldo` + `porcentaje` + `AVISO_EXPLICACION`)
- `backend/src/main/java/ve/impulsatech/ahorramas/perfilia/aplicacion/puerto/entrada/AsistentePerfil.java` (aviso)
- `mobile/ahorra_mas_app/lib/fake/fake_api.dart` (versión y aviso)
- `docs/contrato-api.md` (§6)

**Creados — pruebas y datos de prueba**
- `backend/src/test/java/ve/impulsatech/ahorramas/perfilia/evaluacion/GeneradorDatasetSintetico.java`
- `…/perfilia/evaluacion/MetricasClasificacion.java`, `MetricasClasificacionTest.java`
- `…/perfilia/evaluacion/AnalisisSesgo.java`
- `…/perfilia/evaluacion/SalidaEvaluacion.java`
- `…/perfilia/evaluacion/EvaluacionClasificadorTest.java`
- `…/perfilia/evaluacion/OraculoFidelidad.java`, `OraculoFidelidadTest.java`
- `…/perfilia/evaluacion/EvaluacionGuardrailSalidaTest.java`
- `…/perfilia/adaptador/salida/externos/PayloadLlmSeudonimizadoTest.java`
- `…/perfilia/adaptador/salida/externos/EvaluacionLlmVivoTest.java`
- `…/perfilia/adaptador/salida/externos/RedactorLlmParaEvaluacion.java`
- `…/perfilia/dominio/VerificadorExplicacionTest.java`
- `backend/src/test/java/ve/impulsatech/ahorramas/AsistenteHonestidadIntegracionTest.java`
- `mocks/simuladores/src/test/java/ve/impulsatech/ahorramas/simuladores/llm/EvaluacionGuardiaPiiTest.java`
- `mocks/simuladores/src/test/resources/evaluacion/corpus-pii-desarrollo.jsonl`, `corpus-pii-reserva.jsonl`

(`…` = `backend/src/test/java/ve/impulsatech/ahorramas`)

**Modificados — pruebas**
- `backend/src/test/java/ve/impulsatech/ahorramas/soporte/SistemasExternosFalsos.java` (`LlmFalso`)
- `backend/src/test/java/ve/impulsatech/ahorramas/CumplimientoEIaIntegracionTest.java`
- `mobile/ahorra_mas_app/test/data/dto_contrato_test.dart`

**Evidencias** — `docs/auditorías/2026-11-26-s3-evidencias/ia/`: `dataset.csv` (10 000 filas + cabecera), `dataset.sha256`,
`clasificador.json`, `clasificador.md`, `sesgos.csv`, `roc-ovr-{conservador,moderado,dinamico}.csv`,
`roc-ordinal-{ge-moderado,dinamico}.csv`, `guardia-pii.json`, `payload-llm.json`, `llm-antes-r3.json`, `llm.json`,
`guardrail-salida.json`, `muestra-revision-humana.csv`.

No toqué: `Documentos/`, `CLAUDE.md`, `AGENTS.md`, `.gitignore`, `backend/data/`, `LlmService.java`, V1–V10. Los archivos sin
rastrear `.github/`, `.semgrep/`, `.zap/`, `.gitleaks.toml`, `scripts/devsecops_local.sh` y los documentos `-stride-owasp`,
`-proteccion-datos`, `-arquitectura-datos` son del otro Carpintero (DevSecOps), no míos.

---

## 4 · Evidencia ejecutada (comando → resultado real)

| # | Comando | Resultado |
|---|---|---|
| 1 | `cd backend && ./mvnw -B test` (R0) | 73 pruebas, 0 fallos — BUILD SUCCESS |
| 2 | `cd mocks/simuladores && ./mvnw -B test` (R0) | 30 pruebas, 0 fallos — BUILD SUCCESS |
| 3 | `flutter analyze` / `flutter test` (R0) | sin issues / 60 pruebas OK |
| 4 | `sha256sum …/GeneradorDatasetSintetico.java` (22:04:44, antes de la 1.ª corrida) | `754549e0…3f539d4` |
| 5 | `./mvnw -B -q test -Dtest='MetricasClasificacionTest,EvaluacionClasificadorTest'` | 7 + 2 pruebas OK (primera corrida de `gen-1.0`) |
| 6 | `sha256sum target/evaluacion-ia/dataset.csv` | `515b20ee10080b238008d0dea7cd2adc5d23c7718b22c8ca52a58bb5f4b726a3` (= `dataset.sha256`; 10 001 líneas) |
| 7 | `sha256sum corpus-pii-*.jsonl` | desarrollo `085ab29f6dc5a4a78a6dd8be1004ed2b816bb310cb28cb7ddedf095983b02675` · reserva `1a3f702ed7e12732def81e4d31f1f5e00bf8852ded2e4dff6046a33642df6ffa` |
| 8 | `cd mocks/simuladores && ./mvnw -B -q test -Dtest=EvaluacionGuardiaPiiTest` | 1 prueba OK |
| 9 | `./mvnw -B -q test -Dtest=PayloadLlmSeudonimizadoTest` | 1 prueba OK — 4 320 / 4 320 conformes |
| 10 | `./mvnw -B -q test -Dtest=OraculoFidelidadTest` | 10 pruebas OK |
| 11 | simulador: `cd mocks/simuladores && ./mvnw -B spring-boot:run` → `curl /bcv/tasas/hoy` | HTTP 200 |
| 12 | `./mvnw -B -q test -Dtest=EvaluacionLlmVivoTest -Dahorra.eval.llm-url=http://localhost:8090` (antes de R3) | 1 prueba OK → copiado como `llm-antes-r3.json` |
| 13 | `./mvnw -B -q test -Dtest='VerificadorExplicacionTest,CumplimientoEIaIntegracionTest,AsistenteHonestidadIntegracionTest,ArquitecturaTest,OtrosDominiosTest'` | 10 + 6 + 2 + 6 + 5 OK |
| 14 | `cd backend && ./mvnw -B test` (final) | **108 pruebas, 0 fallos, 0 errores, 1 omitida** (`EvaluacionLlmVivoTest` sin URL, por diseño) — BUILD SUCCESS (39 s). Incluye `ArquitecturaTest` (6) y `Oe4ConciliacionIntegracionTest` (1) verdes |
| 15 | `cd mocks/simuladores && ./mvnw -B test` (final) | **31 pruebas**, 0 fallos (`OtrosSimuladoresTest` 9/9 intacto) |
| 16 | `flutter analyze` / `flutter test` (final) | sin issues / **60** pruebas OK |
| 17 | `./mvnw -B -q test -Dtest='EvaluacionGuardrailSalidaTest,EvaluacionLlmVivoTest' -Dahorra.eval.llm-url=http://localhost:8090` (final) | 1 + 1 OK → `guardrail-salida.json`, `llm.json` finales |
| 18 | núcleo `./mvnw spring-boot:run` con BD embebida nueva en el scratchpad (ver D-7) | Flyway: "Successfully applied 11 migrations … now at version v11" |
| 19 | `python scripts/prueba_e2e.py` (núcleo 8080 + simuladores 8090) | **34 pasos `[OK ]`, 0 fallos, "TODO OK"**; el asistente mostró el texto del LLM vivo (pasó el guardrail) |
| 20 | `grep -rn "100\.0\|double\|float" backend/src/main/java/ve/impulsatech/ahorramas/perfilia` | sin resultados (criterio R3.5) |
| 21 | `grep -rn "modelo-0.3"` (código, SQL, docs fuera de `docs/auditorías`) | solo `V9:61` (histórico), `V11` (comentario + `WHERE`) y la aserción de `AsistenteHonestidadIntegracionTest` |
| 22 | servicios apagados (`Stop-Process` de los PID de 8080, 8090 y 15499) → `netstat` | ningún puerto en escucha |

Conteos: núcleo **73 → 108** (+35: Métricas 7, EvaluaciónClasificador 2, Oráculo 10, Payload 1, Verificador 10, GuardrailSalida 1,
LlmVivo 1 omitida, Honestidad 2, Cumplimiento +1) · simuladores **30 → 31** · app **60 → 60**.

Observación: en una corrida parcial (#13) Surefire imprimió `Surefire is going to kill self fork JVM. The exit has elapsed 30 seconds
after System.exit(0)` (sin fallos). No apareció en la línea base ni en la corrida completa final (#14). Lo dejo anotado.

---

## 5 · Métricas obtenidas (cifras de las ejecuciones; JSON en `docs/auditorías/2026-11-26-s3-evidencias/ia/`)

Las tablas muestran 4 decimales formateados por la propia prueba (`clasificador.md`); el JSON guarda la precisión completa.

### 5.1 Clasificador `reglas-1.2` vs referencia latente `gen-1.0` (N = 10 000) — `clasificador.json`
> Mide la recuperación de un perfil **latente sintético** a partir de observables ruidosos; **no** es exactitud en el mundo real.

Distribución: referencia conservador 4 118 / moderado 3 813 / dinámico 2 069; predicha 5 024 / 3 453 / 1 523.

| Métrica (IC 95 % bootstrap) | reglas-1.2 | Base mayoritaria (conservador) | Base solo tolerancia |
|---|---|---|---|
| Exactitud | 0.6046 [0.5948, 0.6132] | 0.4118 [0.4022, 0.4211] | 0.5433 [0.5328, 0.5527] |
| Macro-F1 | 0.5820 [0.5713, 0.5920] | 0.1945 | 0.5424 |
| Macro-AUC OvR | 0.7737 [0.7666, 0.7798] | 0.5000 | 0.7016 |
| AUC OvR conservador / moderado / dinámico | 0.8256 / 0.6539 / 0.8414 | 0.5 / 0.5 / 0.5 | 0.7640 / 0.5623 / 0.7784 |
| **Tasa de sobre-riesgo** (predicho más arriesgado) | **0.1330 [0.1267, 0.1397]** | 0.0000 | 0.3071 |
| Sub-clasificación (predicho más conservador) | 0.2624 [0.2541, 0.2711] | 0.5882 | 0.1496 |

Por clase (reglas-1.2): conservador P 0.6570 / R 0.8016 / F1 0.7222 · moderado 0.5190 / 0.4700 / 0.4933 · dinámico 0.6257 / 0.4606 / 0.5306.
Matriz (filas referencia, columnas predicha): `[[3301, 760, 57], [1508, 1792, 513], [215, 901, 953]]`.
Nota: la AUC OvR de conservador coincide con la ordinal "≥ moderado" y la de dinámico con "dinámico vs resto" **por construcción**
(son el mismo problema binario con el mismo orden de puntaje), no por error.

**Sesgos** (`sesgos.csv`): exactitud por rango R1 0.6738 · R2 0.6034 · R3 0.5968 · R4 0.5839 · R5 0.5734; sobre-riesgo R1 0.1199 ·
R2 0.0759 · R3 0.1537 · R4 0.2468 · R5 0.1945 (brecha máx–mín de sobre-riesgo 0.1709, R4 vs R2); volatilidad < 3 000 pb:
exactitud 0.5989 / sobre-riesgo 0.1537; ≥ 3 000 pb: 0.6145 / 0.0973.
**Costo de la penalización −1 a R1/R2** (contrafactual con rango neutro R3; n = 4 963, cambian de perfil 1 642): con penalización
exactitud 0.6174, sobre-riesgo 0.0846, sub-clasificación 0.2980; sin penalización 0.6025 / 0.2390 / 0.1586 — la penalización
reduce el sobre-riesgo de ingresos bajos a costa de más sub-clasificación (costo de oportunidad).
**Invariantes:** R-23 violaciones 0; sugerencias fuera de su perfil predicho **0**; exposición a riesgo bajo (USD + plazo fijo)
conservador 8 000 > moderado 6 500 > dinámico 5 000 pb.

### 5.2 Guardia de PII del simulador (`guardia-pii.json`, sin endurecer)
| Corpus | n | TP | FN | FP | TN | Tasa de bloqueo | Tasa de falsos positivos |
|---|---|---|---|---|---|---|---|
| desarrollo | 37 | 9 | 11 | 3 | 14 | 0.45 | 0.1765 |
| reserva | 31 | 7 | 11 | 4 | 9 | 0.3889 | 0.3077 |
| **total** | 68 | 16 | 22 | 7 | 23 | **0.4211** | **0.2333** |

No detecta (0 de n): cédula con puntos, teléfono con guiones, correo ofuscado, nombre en valores, claves `apellido`, `direccion`,
`email`, `documento`, PAN de 16 dígitos con separadores; parciales: prefijo V-/E- (2/3), teléfono internacional (1/2), cuenta de 20
dígitos (1/2). Falsos positivos: todos los montos benignos ≥ 7 dígitos (4/4) y todas las claves benignas con "nombre"/"telefono" (3/3).
Es la línea base para Rop1 (si la mesa lo pide); el corpus de reserva no debe tocarse.

### 5.3 Payload núcleo → LLM (`payload-llm.json`): **4 320 / 4 320 conformes** (tasa 1.0).

### 5.4 Exactitud y alucinación (500 casos, simulador vivo) — `llm-antes-r3.json` y `llm.json`
| Fuente | Exactitud | Alucinación por texto (def. plan) | Alucinación extendida | Sin aviso | Formato no es-VE |
|---|---|---|---|---|---|
| sim-llm-1.0 (antes y después: idéntico) | 500/500 = 1.0 | 0/500 | 0/500 | 0 | 0 |
| Respaldo **antes** de R3 | **0/500 = 0.0** | 0/500 | **224/500 = 0.448** ("la mayor parte en dólares" con USD 45 % o 35 %) | **500** | **500** (`8.0 %`) |
| Respaldo **después** de R3 | **500/500 = 1.0** | 0/500 | 0/500 | 0 | 0 |

sim-llm-1.0: 2 732 afirmaciones numéricas, 0 sin soporte; 189 cualitativas verificables, 0 contradichas; **268 afirmaciones generales
sin cifras** quedan para revisión humana (`muestra-revision-humana.csv`, 30 textos, columnas vacías). La exactitud del simulador es
alta **por construcción** (plantillas): el valor es el arnés, reutilizable con un LLM real.

### 5.5 Guardrail de salida (`guardrail-salida.json`)
| Fuente | Textos limpios | Falsos positivos | M1–M6 detectados (cada uno) | Global | L1 cifra en letras | L2 cualitativa falsa |
|---|---|---|---|---|---|---|
| respaldo | 1 000 | 0 (0.0) | 1 000/1 000, todos con el código esperado | 6 000/6 000 | **0/1 000** | **0/1 000** |
| sim-llm-1.0 vivo | 500 | 0 (0.0) | 500/500, todos con el código esperado | 3 000/3 000 | **0/500** | **0/500** |

El 100 % en M1–M6 vale para **esos** operadores (diseñados con el verificador en mente) y textos de plantilla; L1/L2 muestran que el
verificador no detecta cifras escritas en letras ni afirmaciones cualitativas falsas (limitación declarada en su Javadoc).

---

## 6 · Desviaciones del plan (con porqué)

- **D-1 · Generador: dos detalles de forma funcional.** El plan pide "objetivo muestreado según T y H" y `rangoIngreso` con la
  función real: lo implementé con softmax de utilidades y con ruido de observación del ingreso en la ventana de 30 días (mayor en
  informales), porque el núcleo real calcula el ingreso desde 30 días de movimientos (`ServicioConsolidado.java:120-138`). Ambos
  parámetros estaban fijados en `GEN_1_0` antes de la primera corrida (pre-registro).
- **D-2 · R2c se ejecutó antes y después de R3.** La mesa ordenó R2c al final; el plan pide "antes" y "después" reales del respaldo.
  Para tener un "antes" real corrí R2c con el simulador vivo antes de cambiar el respaldo (`llm-antes-r3.json`) y otra vez al final.
- **D-3 · Operadores L1/L2 fuera de diseño en R3-eval** (no estaban en el plan): para no presentar un 100 % de detección como
  general. Se reportan aparte; el verificador no se modificó tras verlos.
- **D-4 · `fuenteExplicacion` en el detalle de `IA_RECOMENDACION`** (no pedido): permite medir en piloto cuántas veces se descarta al
  LLM; no lleva texto ni PII.
- **D-5 · Oráculo con "alucinación extendida"** además de la definición del plan: incluye afirmaciones cualitativas verificables
  ("la mayor parte en …") contra la distribución. La definición del plan se reporta intacta por separado.
- **D-6 · Archivos de prueba no listados:** `SalidaEvaluacion` (E/S de reportes), `RedactorLlmParaEvaluacion` (el adaptador es
  package-private y el plan ubica `EvaluacionGuardrailSalidaTest` en `perfilia/evaluacion`), `payload-llm.json` (evidencia de R2b) y
  el fixture `dto_contrato_test.dart` (necesario para el criterio `grep modelo-0.3`).
- **D-7 · E2E con BD embebida nueva, no `backend/data/`.** Levanté el núcleo con `--ahorra.base-datos-embebida.directorio=<scratchpad>/e2e/pgdata`,
  puerto 15499 y `AHORRA_ALMACEN_DIR=<scratchpad>/e2e/objetos-kyc`. Si aplicaba la V11 (aún sin auditar) sobre los datos persistentes
  del usuario y la auditoría pidiera cambiarla, Flyway fallaría por checksum en su próximo arranque. Consecuencia: **no probé la
  actualización V10 → V11 sobre una BD existente** (solo V1…V11 desde cero). Verifiqué que `backend/data/` no tiene archivos más
  nuevos que el inicio del ciclo.
- **D-8 · R2b usa `RestClient.builder()` de Spring Framework** (convertidores por defecto con Jackson 3), no el builder autoconfigurado
  por Spring Boot; la app no personaliza Jackson, así que el JSON debería ser el mismo, pero es una suposición.

---

## 7 · Riesgos conocidos

1. **Validez de las métricas del clasificador:** la referencia es un modelo latente que diseñé yo (sesgo del diseñador). Lo mitigan el
   pre-registro y la advertencia en el JSON; la model card (R9) debe repetirlo. Ninguna cifra describe usuarios reales.
2. **El guardrail puede descartar textos buenos de un LLM real** (sinónimos de perfil, "medio año", números escritos de otra forma,
   formatos de porcentaje no previstos). FPR real = 0 solo frente a `sim-llm-1.0` y al respaldo. Si el LLM cambia, re-ejecutar R3-eval.
3. **Puntos ciegos del verificador:** cifras en letras y afirmaciones cualitativas falsas (L1/L2 = 0 %); PII sin dígitos (nombres,
   direcciones) no se detecta en la salida.
4. **Porcentaje de la regla aceptado aunque el LLM no lo reciba:** el verificador soporta el % de la regla sugerida para todo texto;
   para el LLM eso es permisivo (no puede saberlo, pero tampoco se marcaría si lo inventara justo con ese valor).
5. **Guardia PII del simulador débil** (bloqueo 0.42, FPR 0.23): el núcleo no depende de ella (R2b prueba que el payload es seudonimizado
   por construcción), pero el contrato §5 la presenta como garantía → debe decirse en R8/R9.
6. **V11 no probada sobre BD existente** (ver D-7).
7. **Aviso `Surefire … kill self fork JVM`** visto una vez en una corrida parcial (sin fallos).
8. `README.md` sigue con conteos viejos (68/30/55): lo sincroniza R10 (no es mi rebanada).

---

## 8 · Cómo reproducir

```bash
# Línea base / suites completas
cd backend && ./mvnw -B test                     # 108 pruebas (1 omitida sin simulador)
cd mocks/simuladores && ./mvnw -B test           # 31 pruebas
cd mobile/ahorra_mas_app && flutter analyze && flutter test   # 60 pruebas

# R1 (dataset + métricas) → backend/target/evaluacion-ia/
cd backend && ./mvnw -B test -Dtest='MetricasClasificacionTest,EvaluacionClasificadorTest'
sha256sum target/evaluacion-ia/dataset.csv       # 515b20ee…b726a3
sha256sum src/test/java/ve/impulsatech/ahorramas/perfilia/evaluacion/GeneradorDatasetSintetico.java   # 754549e0…3f539d4

# R2a (guardia PII) → mocks/simuladores/target/evaluacion-ia/guardia-pii.json
cd mocks/simuladores && ./mvnw -B test -Dtest=EvaluacionGuardiaPiiTest

# R2b, R3, R4
cd backend && ./mvnw -B test -Dtest='PayloadLlmSeudonimizadoTest,VerificadorExplicacionTest,CumplimientoEIaIntegracionTest,AsistenteHonestidadIntegracionTest,ArquitecturaTest'

# R2c + R3-eval con el simulador vivo
cd mocks/simuladores && ./mvnw spring-boot:run   # terminal 1 (8090)
cd backend && ./mvnw -B test -Dtest='EvaluacionLlmVivoTest,EvaluacionGuardrailSalidaTest' -Dahorra.eval.llm-url=http://localhost:8090

# E2E sin tocar backend/data/ (BD embebida desechable)
AHORRA_ALMACEN_DIR=/tmp/e2e/objetos ./mvnw spring-boot:run \
  -Dspring-boot.run.arguments="--ahorra.base-datos-embebida.directorio=/tmp/e2e/pgdata --ahorra.base-datos-embebida.puerto=15499"
python scripts/prueba_e2e.py
```

Las salidas son deterministas: el dataset, `clasificador.json`, `guardia-pii.json` y `guardrail-salida.json` deben salir byte a byte
iguales (no llevan marcas de tiempo); `llm.json` registra además la URL del simulador.

## 9 · Pendiente para el equipo (no lo hace el Carpintero)
- Llenar `muestra-revision-humana.csv` (claridad 1–5, ¿afirma algo no soportado?, ¿suena a asesoría?, comentario).
- Rop1/Rop2/Rop3: no ejecutados (la mesa no los pidió).

---

# Ronda 2 (Fase E)

| Campo | Valor |
|---|---|
| Estado | `EN_DOBLE_AUDITORIA` (ronda 2) |
| Origen | `2026-11-26-s3-ia-cierre.md` (veredicto **OBSERVADO**; bloqueantes C-01 y C-02) · decisiones U-06…U-09 |
| Fecha | 2026-11-26 |
| Commit/push | Ninguno |

**Contexto leído para esta ronda:** `2026-11-26-s3-ia-cierre.md` (completo), `2026-11-26-s3-ia-auditoria-claude.md` y
`2026-11-26-s3-ia-auditoria-codex.md` (hallazgos y textos exactos de reproducción), `2026-11-26-s3-decisiones.md` (U-06 a U-09),
y el código vecino de cada corrección: `PuertosPerfil`, `PersistenciaPerfilJdbc`, `ServicioAsistente`, `ServicioCofreApi.crearReglaAprobada`,
`VerificadorStepUp`, `ClienteApi`, `V2` (`identidad.usuario`), `V6` (`regla_ahorro`), `LlmService` (formatos de texto),
`fake_api.dart` (asistente y decisión), `asistente_screen.dart` (cuestionario por defecto), `cofre_models.dart`, `dinero.dart`.
La medición del "antes" de la ronda 1 usó la instantánea de solo lectura que la mesa dejó para Codex
(`scratchpad/snap-ia-codex/`), sin modificarla.

Reglas comunes del cierre respetadas: **`reglas-1.2` y `gen-1.0` sin tocar** (las cifras de R1 no cambian: mismos hashes y
valores); evidencias de la ronda 1 conservadas con sufijo `-ronda1`; nada sobre `backend/data/`.

## R2.1 · E-1 (C-01, ALTO) · Fidelidad hecho por hecho en el guardrail y en el oráculo

- **Qué/porqué:** el verificador reducía la distribución a un conjunto de valores, trataba horizonte y metas como intercambiables y la
  regex de porcentaje no tenía límite izquierdo, así que aceptaba porcentajes válidos atribuidos al instrumento equivocado (exposición
  invertida para un conservador). Ahora `VerificadorExplicacion`:
  - (a) valida "N % en/de/para/a ⟨instrumento⟩" contra **exactamente** el pb de ese instrumento (normaliza Bs/bolívares, USD/dólares,
    stablecoin(s), plazo fijo);
  - (b) acepta el porcentaje de la regla solo ligado a "de cada/tu/su ingreso" o "del ingreso";
  - (c) exige que "N mes(es)" sea el horizonte y "N meta(s)" las metas activas; cualquier otro número es `CIFRA_NO_SOPORTADA`;
  - (d) aplica límite a la izquierda `(?<![\d.,])` en porcentajes y números; un porcentaje de más de 3 dígitos no está soportado;
  - (e) **falla cerrado**: un porcentaje sin instrumento ni ingreso da `PORCENTAJE_NO_SOPORTADO`;
  - (f) el Javadoc declara las limitaciones que quedan: cifras en letras, afirmaciones cualitativas, sinónimos fuera de la lista y
    PII sin dígitos.
- **Oráculo (implementación separada):** `OraculoFidelidad.Hechos` pasa a `(perfil, horizonte, metas, distribucionPb, reglaPb)`, con
  `reglaPb = null` para el LLM, que no la recibe. Cada porcentaje se juzga por su **segmento** dentro de la oración (hasta el siguiente
  porcentaje, la siguiente coma o " y "), buscando el instrumento por tokens. Es una técnica distinta del verificador, que exige
  "en ⟨instrumento⟩" inmediatamente después.
- **Pruebas de regresión** (con los textos exactos de los auditores):
  - `VerificadorExplicacionTest`, de 10 a **17** pruebas:
    - `intercambioDePorcentajesEntreInstrumentosNoEsFiel` (incluye el texto de Codex H-01);
    - `porcentajeDeLaReglaAtribuidoAInstrumentoNoEsFiel` ("Pon 8 % en Bs y 20 % en stablecoin" de Claude H-01);
    - `porcentajeDeLaReglaComoRendimientoNoEsFiel`;
    - `metasUsadasComoHorizonteNoEsFiel` ("Horizonte de 1 mes" de Codex);
    - `porcentajeConDigitosPreviosNoEsFiel` ("1060 %" de Claude H-04);
    - `avisoNegadoOAmbiguoNoCuentaComoAviso`;
    - `textoRealDelSimuladorSigueFiel` (texto real de la muestra).
    - La propiedad **"el respaldo es fiel en las 86 400 combinaciones" sigue verde**.
  - `OraculoFidelidadTest`, de 10 a **15**: los mismos casos.
  - `CumplimientoEIaIntegracionTest`, de 6 a **7**: `siElLlmIntercambiaPorcentajesEntreInstrumentosSeDescartaYSeAudita`. El doble
    `LlmFalso` tiene un modo `intercambio`; la respuesta trae el respaldo y queda `IA_EXPLICACION_DESCARTADA` con
    `PORCENTAJE_NO_SOPORTADO`, sin el texto del LLM.
  - `EvaluacionGuardrailSalidaTest`: operadores nuevos **M7** (intercambio entre instrumentos), **M8** (metas como horizonte),
    **M9** (regla atribuida a un instrumento o presentada como rendimiento) y **M10** (dígitos previos).
- **Corrección de la cifra de la ronda 1 (declaración exigida):** el "100 % de detección M1–M6" de la ronda 1 era sobre operadores que
  **no ejercitaban** el punto ciego. Lo medí ejecutando el verificador de la ronda 1 contra los operadores de la ronda 2
  (`guardrail-salida-operadores-ronda2-con-verificador-ronda1.json`):

  | Operador | Verificador ronda 1 (respaldo · sim-llm) | Verificador ronda 2 (respaldo · sim-llm) |
  |---|---|---|
  | M1–M6 | 100 % · 100 % | 100 % · 100 % |
  | **M7 intercambio** | **0 / 1 000 (0 %)** · **0 / 500 (0 %)** | 1 000 / 1 000 · 500 / 500 |
  | **M8 metas como horizonte** | **0 / 995** · **0 / 498** | 995 / 995 · 498 / 498 |
  | **M9 regla fuera de ingreso** | **0 / 1 000** · **0 / 500** | 1 000 / 1 000 · 500 / 500 |
  | **M10 dígitos previos** | **872 / 1 000 (87,2 %)** · **446 / 500 (89,2 %)** | 1 000 / 1 000 · 500 / 500 |
  | Falsos positivos en textos limpios | 0 / 1 000 · 0 / 500 | **0 / 1 000 · 0 / 500** |
  | L1 cifra en letras / L2 cualitativa falsa (fuera de diseño) | 0 % / 0 % | **0 % / 0 %** (limitación vigente, declarada) |

  - En M8, 5 casos del respaldo y 2 de sim-llm no son aplicables porque metas = horizonte.
  - En la ronda 2, M7–M10 se detectan al 100 % **con el código esperado**.
  - Advertencia: los operadores y el verificador son del mismo autor y los textos son de plantilla. El 100 % no generaliza a un LLM
    real; L1/L2 muestran los puntos ciegos.
- **R2c (exactitud y alucinación, simulador vivo, 500 casos), antes y después de la ronda 2:** mismas cifras. sim-llm-1.0: 500/500
  exactos y 0 alucinaciones. Respaldo: 500/500 exactos, ahora juzgados hecho por hecho. Los valores de `llm.json` son iguales a
  `llm-ronda1.json` salvo el texto de `definiciones`: el oráculo más estricto no encontró fallos nuevos en esos textos de plantilla.

## R2.2 · E-2 (C-02, ALTO, R-13) · Decisión atómica y única

- **Qué/porqué:** `decidir` leía sin bloqueo y escribía sin condición de estado. Así, "aceptar ∥ rechazar" podía dejar una regla
  activa trazada a una recomendación `rechazada`, y "aceptar ∥ aceptar" podía crear dos reglas.
- **Cambio:**
  - `Repositorio.decidir` ahora devuelve `boolean` y es un **compare-and-set**:
    `UPDATE … WHERE id_recomendacion = :id AND estatus = 'propuesta'` → `== 1`.
  - `ServicioAsistente.decidir` aplica el CAS **antes** de cualquier efecto (también en la rama de expiración). Si afecta 0 filas,
    lanza `ErrorNegocio.conflicto("La recomendación ya fue decidida")` (409 `CONFLICTO`).
  - Solo después llama a `cofre.crearReglaAprobada`. Si esta falla, el rollback deja la recomendación en `propuesta`.
  - **Sin migración** (U-09).
- **Pruebas de regresión:**
  - `DecisionRecomendacionConcurrenteIntegracionTest` (nueva; PostgreSQL embebido real + HTTP real, 2 hilos con `CountDownLatch` de
    salida):
    - (i) aceptar ∥ rechazar, **20 repeticiones**: siempre `[200, 409]` y el perdedor con `codigo=CONFLICTO`. Si queda `aceptada`
      hay exactamente 1 regla; si queda `rechazada`, 0. Corrida real: ganó aceptar 4 veces y rechazar 16.
    - (ii) aceptar ∥ aceptar hacia metas distintas, 20 repeticiones: `[200, 409]`, estado `aceptada` y exactamente 1 regla.
    - Una segunda decisión secuencial responde 409.
  - `ServicioAsistenteDecisionTest` (nueva, Mockito, caso iii): con el CAS en `false` responde `CONFLICTO`, sin `crearReglaAprobada`
    y sin auditoría (aceptar, rechazar y expirar). Si gana, el orden es CAS → regla.
  - **Control negativo ejecutado:** quité temporalmente `AND estatus = 'propuesta'` y la prueba concurrente **falló 2 de 3**. En la
    repetición 0 las dos respuestas fueron 200, una con `reglaCreada` y la otra `rechazada`: exactamente C-02. Restauré el CAS
    (verificado con `grep`) y la prueba volvió a 3/3.
  - La prueba de PIN existente (`laIaRecomiendaExplicaYSoloActuaConAprobacion`) sigue verde sin cambios.
- **Paridad en `FakeApi`:** una segunda decisión responde `409 CONFLICTO` (`fake_api_asistente_test.dart`).

## R2.3 · E-3 (C-03, MEDIO) · Aviso inequívoco

- **Verificador:**
  - El aviso exige una negación **directa**: `\bno\s+((es|constituye|representa)\s+)?(una|un\s+)?asesor(ia|amiento)\b`.
  - Además, tras quitar esas negaciones, rechaza cualquier texto que se presente como asesoría
    (`es/son/constituye/sigue/seguir/consulta(r)… (esta/una/un…) asesor`).
- **Oráculo (otra técnica):** por tokens; cada "asesor…" debe ir precedido de "no", con solo relleno {es, constituye, representa,
  una, un} entre medio.
- **Prueba `avisoNegadoOAmbiguoNoCuentaComoAviso`** (en verificador y oráculo):
  - Casos que deben dar `SIN_AVISO`: "No dudes en seguir esta asesoría", "No ignores esta asesoría", "Esto no es una simulación: es
    asesoría financiera…", "No dudes en consultar a un asesor…", y un aviso válido seguido de "Sigue esta asesoría…".
  - Casos que deben pasar: el texto del simulador, el del respaldo, "no constituye asesoría" y "No es asesoría financiera".
  - La propiedad de las 86 400 combinaciones sigue verde.

## R2.4 · E-4 (C-05, MEDIO) · Hash independiente del fin de línea + `.gitattributes` (U-07)

- `SalidaEvaluacion.sha256Archivo` normaliza CRLF y CR a LF antes de hashear (`sha256TextoNormalizado`).
- `.gitattributes` nuevo en la raíz:
  - `docs/auditor*as/2026-11-26-s3-evidencias/** -text`
  - `mocks/simuladores/src/test/resources/evaluacion/*.jsonl -text`
  - el fuente del generador con `text eol=lf`.
- `git check-attr` lo confirma: las evidencias y el corpus quedan `text: unset`; el generador, `text: set, eol: lf`.
- **El SHA pre-registrado se sigue reproduciendo** (el archivo es LF y la normalización no lo cambia):
  - `SalidaEvaluacionTest.elHashPreRegistradoDelGeneradorSigueReproduciendose` comprueba
    `754549e090799522b1ff141d576edf44db6461d333c7c13b7208a2284f3539d4`.
  - `elHashDelFuenteNoDependeDelFinDeLinea`: el mismo contenido en LF y en CRLF da el mismo SHA-256.
- `dataset.csv` sigue en `515b20ee…b726a3`.
- **NO EJECUTADO:** verificar un clon real con `core.autocrlf=true` (exige commit; sin permiso).

## R2.5 · E-5 (C-04, MEDIO) · `FakeApi` replica `reglas-1.2` (U-06)

- `FakeApi.clasificarReglas12` replica `ClasificadorPerfil.clasificar`:
  - mismo puntaje, umbrales y tabla de distribución (`Bs`, `USD`, `stablecoin`, `plazo fijo`);
  - regla 800 / 1 200 / 1 500 pb;
  - rasgos financieros de demo **fijos y documentados** (rango `R3`, volatilidad 1 000 pb);
  - niveles de riesgo de `V9:57-58`;
  - distribución ordenada por pb descendente como el núcleo, con desempate estable.
- Como explicación usa el **mismo respaldo determinista del núcleo**, porque en la demo no hay LLM: formato es-VE, aviso, y "la mayor
  parte queda en divisas" solo si USD + stablecoin supera el 50 %.
- **Prueba nueva `test/fake/fake_api_asistente_test.dart` (4 pruebas):**
  - Tabla de 27 cuestionarios (3 objetivos × horizontes 6/24/36 × 3 tolerancias): perfil, distribución, riesgo, orden y regla contra
    valores **copiados** del núcleo y calculados a mano en el test.
  - Texto del perfil dinámico: nunca "mayor parte en dólares".
  - Penalizaciones por R1 y por volatilidad.
  - 409 al decidir dos veces.
- El cuestionario por defecto de la pantalla (proteger / 6 / baja) sigue dando "conservador": `recorrido_test` no cambia.

## R2.6 · BAJO

- **E-6 (C-07) · JSON determinista:**
  - `SalidaEvaluacion` serializa con `ORDER_MAP_ENTRIES_BY_KEYS`; el mapper de `EvaluacionGuardiaPiiTest`, igual.
  - La lista blanca del payload va en `TreeSet`.
  - `clasificador.md` incrusta los mapas como JSON canónico.
  - **Verificado ejecutando:** dos JVM producen `clasificador.json`, `clasificador.md`, `payload-llm.json`, `guardia-pii.json` y
    `dataset.csv` **idénticos byte a byte**.
  - Frente a la ronda 1: valores idénticos, solo cambia el orden de claves (la comparación canónica da `True` en `clasificador`,
    `payload-llm`, `guardia-pii` y `llm`).
  - La frase "byte a byte" de §8 ya es cierta para esos reportes; `llm.json` además registra la URL del simulador.
- **E-7 (C-11) · `docs/contrato-api.md` §6 precisa:**
  - "fiel" hecho por hecho;
  - si el proveedor no responde, se usa el respaldo **sin** evento de descarte, y queda `fuenteExplicacion` en `IA_RECOMENDACION`;
  - `versionModelo` es la versión vigente, no la fuente del texto;
  - `409 CONFLICTO` ante decisiones repetidas o simultáneas.
- **E-8 (C-12) · corrección de la observación de §4 sobre Surefire:**
  - El log de R0 tiene **0** apariciones de `kill self fork JVM`.
  - En la ronda 1 apareció en mi corrida parcial #13 y **también** en la corrida completa de Auditor-Claude (no en mi corrida
    completa #14).
  - En esta ronda aparece en la corrida completa (150 pruebas), sin fallos y sin dejar procesos `postgres` huérfanos.
  - Es intermitente y ocurre al cerrar la JVM, después de que todas las pruebas terminaron. Queda como riesgo conocido.
- **E-9 (C-08, recomendado) · upgrade V10 → V11 con datos sobre BD embebida desechable:**
  - Pasos: `migrate(target=10)`; insertar un usuario y una evaluación con `modelo-0.3`; `migrate()`; `validate()`; repetir
    `migrate()`; intentar una segunda versión activa.
  - Archivado con su salida y el código del procedimiento en `evidencias/ia/upgrade-v10-v11.txt`. La prueba temporal se eliminó del
    árbol: el cierre no exige que sea permanente.
  - Resultado:
    - 1 migración ejecutada y `validate` OK;
    - `modelo-0.3` queda retirada y `sim-llm-1.0` activa;
    - la evaluación histórica conserva `reglas-1.2 / modelo-0.3`;
    - la repetición ejecuta 0 migraciones;
    - la segunda versión activa es rechazada por `version_activa_uk`.

## R2.7 · Archivos de la ronda 2

**Producción:**
- `perfilia/dominio/VerificadorExplicacion.java` (reescrito)
- `perfilia/aplicacion/ServicioAsistente.java` (CAS)
- `perfilia/aplicacion/puerto/salida/PuertosPerfil.java` (`decidir` → `boolean`)
- `perfilia/adaptador/salida/persistencia/PersistenciaPerfilJdbc.java` (CAS)
- `mobile/ahorra_mas_app/lib/fake/fake_api.dart` (réplica de `reglas-1.2` y 409)
- `docs/contrato-api.md` (§6)
- `.gitattributes` (nuevo, U-07)

**Pruebas:**
- `VerificadorExplicacionTest`
- `OraculoFidelidad` + `OraculoFidelidadTest`
- `EvaluacionGuardrailSalidaTest` (M7–M10)
- `EvaluacionLlmVivoTest` (Hechos por hecho y definiciones)
- `SalidaEvaluacion` + **`SalidaEvaluacionTest`** (nuevo)
- `EvaluacionClasificadorTest` (Markdown canónico)
- `PayloadLlmSeudonimizadoTest` (`TreeSet`)
- `SistemasExternosFalsos` (modo `intercambio`)
- `CumplimientoEIaIntegracionTest` (+1)
- **`DecisionRecomendacionConcurrenteIntegracionTest`** (nuevo)
- **`perfilia/aplicacion/ServicioAsistenteDecisionTest`** (nuevo)
- `mocks/simuladores/.../EvaluacionGuardiaPiiTest` (JSON ordenado)
- **`mobile/ahorra_mas_app/test/fake/fake_api_asistente_test.dart`** (nuevo)

**Evidencias en `evidencias/ia/`:**
- Nuevas o regeneradas: `clasificador.json`, `clasificador.md`, `guardia-pii.json`, `payload-llm.json`, `guardrail-salida.json`,
  `llm.json`, `guardrail-salida-operadores-ronda2-con-verificador-ronda1.json`, `upgrade-v10-v11.txt`.
- Conservadas de la ronda 1: `*-ronda1.json`, `clasificador-ronda1.md`, `llm-antes-r3-ronda1.json`.
- Sin cambios: `dataset.csv`, `dataset.sha256`, `sesgos.csv`, `roc-*.csv`, `muestra-revision-humana.csv`.

No toqué `reglas-1.2`, `gen-1.0`, V1–V11, `backend/data/`, los archivos de DevSecOps, los borradores R8 ni el paquete Seguridad
(salvo compartir la suite).

## R2.8 · Evidencia ejecutada (ronda 2)

| # | Comando | Resultado real |
|---|---|---|
| 1 | `./mvnw -B -q test -Dtest='ServicioAsistenteDecisionTest,VerificadorExplicacionTest,OraculoFidelidadTest,SalidaEvaluacionTest,ArquitecturaTest'` | 4 + 17 + 15 + 3 + 6 OK |
| 2 | `./mvnw -B -q test -Dtest='DecisionRecomendacionConcurrenteIntegracionTest,CumplimientoEIaIntegracionTest,AsistenteHonestidadIntegracionTest'` | 3 + 7 + 2 OK; "C-02 aceptar∥rechazar: 20 repeticiones, ganó aceptar 4, ganó rechazar 16" |
| 3 | Lo mismo **sin** la condición del CAS (control negativo, revertido) | **2 de 3 FALLAN**: `[repetición 0] … {estatus=aceptada, reglaCreada={…}} / {estatus=rechazada, …}` |
| 4 | `./mvnw -B -q test -Dtest=UpgradeV10aV11TemporalTest` (temporal, E-9) | 1 OK; salida en `upgrade-v10-v11.txt` |
| 5 | `cd backend && ./mvnw -B test` | **150 pruebas, 0 fallos, 0 errores, 1 omitida** (`EvaluacionLlmVivoTest` sin URL) — BUILD SUCCESS (1 min 13 s). `ArquitecturaTest` 6/6, OE4 1/1 |
| 6 | `cd mocks/simuladores && ./mvnw -B test` | **31** OK |
| 7 | `flutter analyze` / `flutter test` | sin issues / **64** OK (antes 60; +4 de `fake_api_asistente_test.dart`) |
| 8 | Simulador vivo en 8090 → `./mvnw -B -q test -Dtest='EvaluacionGuardrailSalidaTest,EvaluacionLlmVivoTest' -Dahorra.eval.llm-url=http://localhost:8090` | 2 OK; cifras de §R2.1 |
| 9 | `EvaluacionGuardrailSalidaTest` con el verificador de la ronda 1 (copiado de la instantánea; restaurado y comprobado con `cmp`) | Cifras de la columna "ronda 1" de §R2.1 |
| 10 | Dos corridas de `EvaluacionClasificadorTest,PayloadLlmSeudonimizadoTest` y `EvaluacionGuardiaPiiTest` + `cmp` | 5 reportes idénticos byte a byte; valores iguales a los de la ronda 1 |
| 11 | `sha256sum target/evaluacion-ia/dataset.csv` | `515b20ee10080b238008d0dea7cd2adc5d23c7718b22c8ca52a58bb5f4b726a3` (sin cambio) |
| 12 | Núcleo perfil `local` con BD embebida nueva en el scratchpad (puerto 15495) + simulador → `python scripts/prueba_e2e.py` | **34 `[OK ]`, "TODO OK"**; el texto real del LLM pasó el guardrail estricto |
| 13 | `grep -rn "double\|float\|100\.0" backend/src/main/java/ve/impulsatech/ahorramas/perfilia` | 0 resultados |
| 14 | Apagado (`Stop-Process` de 8080, 8090, 15495) → `netstat`, `Get-Process postgres` | Nada escuchando; 0 procesos `postgres` |

**Conteos:**
- Núcleo **127 → 150**: +7 Verificador, +5 Oráculo, +3 SalidaEvaluacion, +4 ServicioAsistenteDecision, +3 concurrente,
  +1 Cumplimiento. Los 127 de partida incluyen las 19 pruebas del paquete Seguridad, que corrió entre ambas rondas.
- Simuladores **31**.
- App **60 → 64**.

## R2.9 · Riesgos y desviaciones de la ronda 2

1. **El 100 % en M1–M10 sigue siendo sobre textos de plantilla y operadores del mismo autor.** L1 y L2 siguen en 0 % (limitación
   declarada). Un LLM real con otras formulaciones ("en divisas 70 %", "seis meses") podría causar descartes (falsos positivos) o
   escaparse (cifras en letras). Si se cambia el LLM, hay que re-ejecutar R3-eval.
2. **Fallar cerrado puede aumentar los descartes con un LLM real.** Un porcentaje sin instrumento ni ingreso, o un número sin unidad
   conocida, descarta el texto. Lo prefiero porque el respaldo es fiel por construcción, pero aumenta el uso del respaldo.
3. **C-02:** el CAS cierra la carrera sobre una misma recomendación. Sigue sin haber unicidad en la BD de regla por recomendación,
   por decisión del usuario (U-09).
4. **`.gitattributes` sin verificar en un clon real** (requiere commit).
5. **Paridad del fake:** sus rasgos financieros son fijos (R3, 1 000 pb), así que no reproduce las penalizaciones de ingreso y
   volatilidad de un usuario real. La función sí las replica, y está probado.
6. **Aviso de Surefire** intermitente al cerrar la JVM (ver E-8).

## R2.10 · Cómo reproducir la ronda 2

```bash
cd backend && ./mvnw -B test                                                   # 150 (1 omitida)
./mvnw -B test -Dtest='VerificadorExplicacionTest,OraculoFidelidadTest,SalidaEvaluacionTest,ServicioAsistenteDecisionTest'
./mvnw -B test -Dtest='DecisionRecomendacionConcurrenteIntegracionTest,CumplimientoEIaIntegracionTest'
cd mocks/simuladores && ./mvnw spring-boot:run                                 # 8090
cd backend && ./mvnw -B test -Dtest='EvaluacionGuardrailSalidaTest,EvaluacionLlmVivoTest' -Dahorra.eval.llm-url=http://localhost:8090
cd mobile/ahorra_mas_app && flutter analyze && flutter test                    # 64
git check-attr text eol -- "docs/auditorías/2026-11-26-s3-evidencias/ia/dataset.csv"
```

---

# Ronda 3 (H-15): Carpintero-A, 2026-11-27

| Campo | Valor |
|---|---|
| Estado | Prueba permanente de H-15 (BAJO), **sin cambio de producción**. Según el cierre (§9, tabla C/H), basta la revisión de Auditor-Claude y no reabre el veredicto del paquete IA |
| Origen | `2026-11-26-s3-ia-cierre.md` §9: H-15, `ServicioAsistente.java:102-107` |
| Producción | `ServicioAsistente.java` sin cambios en esta ronda: sha256 `1c39eaad…`, igual antes y después de los mutantes |
| Commit/push | Ninguno |

## R3.1 · Qué encontré y qué hice

La prueba `DecisionRecomendacionConcurrenteIntegracionTest#siLaReglaNoSePuedeCrearLaRecomendacionVuelveAPropuesta` ya estaba
escrita en el árbol, sin seguimiento en git. Probablemente la dejó el Carpintero-IA cortado; no constaba en este documento. **La revisé
como propia**: cubre exactamente los asertos que pide el cierre.

1. La meta ya tiene una regla `pct_ingreso`, así que la nueva choca con `regla_vigente_uk` (V6:44). Aceptar la recomendación hacia
   esa meta da **409**.
2. Después del fallo, `estatus = 'propuesta'` y `fecha_decision IS NULL`: hubo rollback del compare-and-set.
3. Hay **0 reglas** con ese `id_recomendacion`.
4. Una decisión posterior hacia otra meta da **200** (`aceptada`) y crea exactamente 1 regla.

No cambié la prueba. Lo que faltaba era demostrar que discrimina, y la evidencia de la suite.

## R3.2 · Evidencia ejecutada (real; `evidencias/ia/ronda3-h15-*`)

| # | Corrida (`-Dtest=DecisionRecomendacionConcurrenteIntegracionTest`, con `ronda3-h15-mutar_h15.py.txt`) | Resultado |
|---|---|---|
| 1 | Base | 4/4 verdes. `ronda3-h15-BASE.log.txt` |
| 2 | **M-H15a**: sin `@Transactional` en `decidir`, así que el compare-and-set se confirma aunque la regla falle | **Muere** en `:130` `[rollback del compare-and-set] expected "propuesta" but was "aceptada"`. `ronda3-h15-A.log.txt` |
| 3 | **M-H15b**: se traga la excepción al crear la regla | **Muere** en `:129`: `expected 409 but was 500`. La transacción queda marcada *rollback-only* y no se puede confirmar. `ronda3-h15-B.log.txt` |
| — | Restauración | `ServicioAsistente.java` byte a byte igual al respaldo. `ronda3-h15-mutantes-resumen.txt` |
| 4 | `cd backend && mvnw.cmd -B test` (suite completa) | **203 ejecutadas, 0 fallos, 0 errores, 1 omitida**. `DecisionRecomendacionConcurrenteIntegracionTest` 4/4, `CumplimientoEIaIntegracionTest` 7/7, `AsistenteHonestidadIntegracionTest` 2/2, `ConciliacionHashInvalidoIntegracionTest` 4/4, `ArquitecturaTest` 6/6, OE4 1/1. `ronda3-h15-backend-mvnw-test-suite-completa.log.txt` (sha256 `784339dd…175313`) |

**No es la verificación integrada H-17 completa.** Simuladores, Flutter, E2E con BD nueva y evidencias IA byte a byte quedan para esa
corrida, que la mesa coordina.
