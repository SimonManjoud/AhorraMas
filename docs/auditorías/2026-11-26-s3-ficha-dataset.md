# 2026-11-26-s3 · Ficha del dataset sintético `gen-1.0` (datasheet)

| Campo | Valor |
|---|---|
| Proyecto | Ahorra+ · Impulsa Tech, C.A. |
| Rebanada | R9 · redacta el Carpintero-B (U-02); la revisan el Líder y los auditores |
| Estado | `VERSIÓN R9 (2026-11-27)`. No se autoaprueba |
| Fuente de todas las cifras | `docs/auditorías/2026-11-26-s3-evidencias/ia/` (abreviado `ev/ia/`). Los valores se copian **tal como están en esos archivos** (punto decimal, sin redondear a mano). Los conteos de §4 los saqué de `ev/ia/dataset.csv` con el comando que figura ahí mismo |
| Paquete de origen | `-ia-` (R1), **APROBADO CON OBSERVACIONES con doble auditoría** (`2026-11-26-s3-ia-cierre.md` §9.5) |

> **Advertencia de uso** (textual de `ev/ia/clasificador.json → advertencia`): «Métricas contra una verdad de referencia
> sintética (modelo latente gen-1.0); miden la recuperación de un perfil latente a partir de observables ruidosos, no
> exactitud en el mundo real.»

---

## 1 · Motivación

**Para qué existe.** Para medir el clasificador de perfil de riesgo `reglas-1.2` (`ClasificadorPerfil`) sin usuarios
reales. Ahorra+ no tiene usuarios, testimonios ni datos de clientes (`PRODUCT.md`, *Evidence on Hand*), y la IA del MVP
no se entrena: es un conjunto de reglas versionadas. El dataset es **de evaluación**, no de entrenamiento.

**El problema que resuelve: no ser circular.** Etiquetar los casos con las mismas reglas que se evalúan daría 100 % por
construcción y no mediría nada. Por eso la etiqueta de referencia sale de un **modelo generativo latente** (plan D-01)
con información y forma funcional distintas a las reglas:

| | Reglas `reglas-1.2` (lo evaluado) | Referencia `gen-1.0` (la "verdad") |
|---|---|---|
| Qué ven | Solo **observables discretizados y ruidosos**: objetivo, horizonte en meses, tolerancia **declarada** (baja/media/alta), rango de ingreso R1–R5, volatilidad observada | **Latentes continuos**: tolerancia real `T`, capacidad `C` (de ingreso y volatilidad reales) y horizonte real `H` |
| Forma | Suma de enteros con umbrales (`ClasificadorPerfil.java:55-74`): puntaje ≤ 2 conservador, ≤ 4 moderado, si no dinámico | Combinación lineal continua con ruido y cortes fijos sobre `S` (§3) |
| Ruido | — | Ruido de declaración, de medición del ingreso, de volatilidad y de referencia |

Así, las métricas miden **qué tan bien recuperan las reglas un perfil latente a partir de observables ruidosos**. Las
reglas (`reglas-1.2`, publicadas el `DATE '2026-10-15'` según `backend/src/main/resources/db/migration/V9__datos_semilla.sql:61`)
son anteriores al dataset: no hubo ajuste de las reglas a los datos.

**Límite honesto de esta independencia (C-13 del cierre IA):** la validez es **interna**, no externa. El generador lo
diseñó el mismo equipo, inspirado en criterios estándar de idoneidad (disposición, capacidad y horizonte), y sus pesos
son una elección, no una medición del mercado venezolano. Un generador distinto daría cifras distintas.

**Quién lo creó.** El Carpintero-IA (agente de Claude Code) en R1, por encargo de la mesa, con pre-registro de
parámetros. Sin financiamiento ni partes externas.

## 2 · Composición

| Propiedad | Valor | Fuente |
|---|---|---|
| Archivo | `ev/ia/dataset.csv` (UTF-8, LF, cabecera + 10 000 filas) | `wc -l` = 10001 |
| N | `10000` | `ev/ia/clasificador.json → n` |
| Unidad | Una **persona sintética** por fila | — |
| Identificador | `idSintetico` secuencial 1…10 000 | `dataset.csv` |
| **PII** | **Ninguna.** No hay cédula, nombre, correo, teléfono, fecha de nacimiento, sexo, edad ni ubicación. Los montos son números generados | Columnas de §2.1 |
| SHA-256 del dataset | `515b20ee10080b238008d0dea7cd2adc5d23c7718b22c8ca52a58bb5f4b726a3` | `ev/ia/dataset.sha256`; `clasificador.json → sha256Dataset` |
| Generador | `gen-1.0` (`GeneradorDatasetSintetico`, código de prueba del núcleo) | `clasificador.json → versionGenerador` |
| SHA-256 del generador | `754549e090799522b1ff141d576edf44db6461d333c7c13b7208a2284f3539d4` | `clasificador.json → sha256FuenteGenerador` |
| Semilla | `20261126` (`java.util.Random`, consumo secuencial por fila: las primeras 500 filas de `generar(10 000)` son `generar(500)`) | `clasificador.json → semilla`; `2026-11-26-s3-ia-cambios.md` R1 |

### 2.1 · Diccionario de variables

**Observables** (lo único que recibe el clasificador; mismos tipos que el contrato del núcleo):

| Columna | Tipo | Dominio | Cómo se genera |
|---|---|---|---|
| `objetivoPrincipal` | texto | `proteger`, `meta_corta`, `crecer` | Softmax de utilidades: proteger −0,8·T; meta corta −0,5·zH; crecer 0,8·T + 0,5·zH (`kObjetivoT = 0.8`, `kObjetivoH = 0.5`) |
| `horizonteMeses` | entero | 1…120 | `round(H)` |
| `toleranciaRiesgo` | texto | `baja`, `media`, `alta` | Tolerancia **declarada** = `T + N(0, 0.6)` con cortes ±0,5 (`ruidoDeclaracion = 0.6`, `corteTolerancia = 0.5`): la gente se describe mal |
| `ingresoMensualUsdCts` | entero (céntimos) | `long`, sin punto flotante (R-01) | Ingreso latente con ruido log-normal de la ventana de 30 días (`ruidoIngresoFormal = 0.1`, `ruidoIngresoInformal = 0.35`) |
| `rangoIngreso` | texto | R1…R5 | Función **real** `ClasificadorPerfil.rangoIngreso(...)` sobre el ingreso observado (< 10 000, < 30 000, < 70 000, < 150 000 céntimos de USD, `ClasificadorPerfil.java:43-53`) |
| `volatilidadSaldoPb` | entero (pb) | 0…10 000 | Volatilidad latente + `N(0, 500)` (`ruidoVolatilidad = 500.0`) |
| `metasActivas` | entero | 0…3 | Probabilidades `[0.3, 0.4, 0.2, 0.1]` (`probMetas`) |

**Latentes** (solo para construir la referencia; el clasificador no los ve):

| Columna | Significado | Generación (`clasificador.json → parametrosGenerador`) |
|---|---|---|
| `informal` | Tipo de ingreso | `proporcionInformal = 0.5` |
| `toleranciaLatente` | Tolerancia psicológica real `T` | `N(0,1)` |
| `ingresoLatenteUsdCts` | Ingreso real (céntimos) | Log-normal: `muLnIngreso = 10.308952660644293` (mediana 30 000 cts), `sigmaLnIngreso = 0.8` |
| `volatilidadLatente` | Volatilidad real `v*` (pb) | Formal \|N(`1200.0`, `600.0`)\|; informal \|N(`4000.0`, `1500.0`)\|; se estandariza con `volZMedia = 2600.0`, `volZDe = 1800.0` |
| `horizonteLatenteMeses` | Horizonte real `H` | Log-normal con `medianaHorizonteMeses = 18.0`, `sigmaLnHorizonte = 0.9`, en [1, 120] |
| `capacidadLatente` | Capacidad financiera `C` | `C = 0.6·z(ln ingreso) − 0.4·z(v*) + N(0, 0.5)` (`capA`, `capB`, `capRuido`) |
| `puntajeLatente` | Puntaje `S` | `S = 0.5·T + 0.3·C + 0.2·z(ln H) + N(0, 0.3)` (`wT`, `wC`, `wH`, `ruidoRef`) |
| `perfilReferencia` | **Etiqueta de referencia** | `S < -0.15` conservador; `S < 0.55` moderado; si no, dinámico (`corteConservador`, `corteDinamico`) |

## 3 · Pre-registro y proceso de recolección

- **Qué se pre-registró:** el código del generador con todos sus parámetros (`Parametros.GEN_1_0`), `N = 10 000` y la
  semilla `20261126`, cuyo SHA-256 (`754549e0…3f539d4`) se registró a las **2026-11-26T22:04:44-04:00**, antes de la
  primera ejecución (`2026-11-26-s3-ia-cambios.md` R1). Hubo **una sola corrida** de `gen-1.0` y no se cambió ningún
  parámetro tras ver resultados. Cualquier cambio futuro exige una versión nueva (`gen-1.1`) reportada junto a `gen-1.0`.
- **Lo que se puede verificar y lo que no (C-06 del cierre IA).**
  - **Verificable:** que el generador del repositorio produce exactamente este dataset. Lo reprodujeron los auditores, y
    el `.gitattributes` (U-07) fija los fines de línea para que el hash no cambie al clonar en Windows.
  - **Autodeclarado:** que el SHA se registró **antes** de la primera corrida. No hay ancla externa (commit ni sello de
    tiempo). Apoyo coherente, que no es prueba: el `mtime` del generador es 22:01:14, anterior al registro (22:04:44) y a
    todas las evidencias (22:19:36) (`2026-11-26-s3-ia-auditoria-claude.md` #5). Al hacer commit se registrará el hash
    del blob de git como ancla.
- **Sin muestreo de personas reales**, sin consentimiento que pedir y sin datos de terceros.

## 4 · Distribución

Conteos sobre `ev/ia/dataset.csv` (comando: `python -I -c "import csv,collections; …Counter(columna)"`, reproducible).
La distribución de la referencia y de la predicción coincide con `clasificador.json`.

| Variable | Distribución |
|---|---|
| `perfilReferencia` | conservador 4118 · moderado 3813 · dinámico 2069 (`clasificador.json → distribucionReferencia`) |
| Predicción de `reglas-1.2` | conservador 5024 · moderado 3453 · dinámico 1523 (`clasificador.json → distribucionPredicha`) |
| `objetivoPrincipal` | proteger 3429 · meta_corta 2952 · crecer 3619 |
| `toleranciaRiesgo` | baja 3382 · media 3407 · alta 3211 |
| `rangoIngreso` | R1 984 · R2 3979 · R3 3415 · R4 1329 · R5 293 |
| `metasActivas` | 0: 2986 · 1: 4011 · 2: 1973 · 3: 1030 |
| `informal` | false 5117 · true 4883 |
| `horizonteMeses` | mínimo 1, máximo 120 |
| `volatilidadSaldoPb` | mínimo 0, máximo 9904; ≥ 3 000 pb: 3668 filas |
| `ingresoMensualUsdCts` | mínimo 1020, máximo 618387 |

Observación: R5 tiene solo 293 filas; las métricas por grupo de R5 son menos estables (§7).

## 5 · Usos

- **Usado para:** el informe de evaluación (`2026-11-26-s3-evaluacion-ia.md`). Las primeras 500 filas alimentan además
  la evaluación del LLM (`ev/ia/llm.json → origenCasos`) y las primeras 1 000 la del guardrail de salida
  (`ev/ia/guardrail-salida.json`).
- **No usar para:** afirmar exactitud en el mundo real; calibrar umbrales de producción; inferir comportamiento de la
  población venezolana; entrenar un modelo que se presente como "entrenado con datos reales".

## 6 · Distribución, mantenimiento y reproducción

- Vive en el repositorio, en `ev/ia/dataset.csv`, con su hash en `ev/ia/dataset.sha256`.
- Regenerarlo (necesita Maven, en el turno de Maven de la mesa):

```bash
cd backend && ./mvnw -B test -Dtest='MetricasClasificacionTest,EvaluacionClasificadorTest'
sha256sum target/evaluacion-ia/dataset.csv   # 515b20ee10080b238008d0dea7cd2adc5d23c7718b22c8ca52a58bb5f4b726a3
sha256sum src/test/java/ve/impulsatech/ahorramas/perfilia/evaluacion/GeneradorDatasetSintetico.java
                                             # 754549e090799522b1ff141d576edf44db6461d333c7c13b7208a2284f3539d4
```

  Verificado por mí hoy sin Maven (solo hash de los archivos archivados): ambos SHA-256 coinciden. La regeneración byte
  a byte forma parte de la verificación integrada final H-17 (`2026-11-26-s3-ia-cierre.md` §9.4, punto 4). **Ejecutada el
  2026-11-27:** `dataset.csv` regenerado es igual byte a byte (`515b20ee10080b238008d0dea7cd2adc5d23c7718b22c8ca52a58bb5f4b726a3`)
  y el generador conserva `754549e0…` (`2026-11-26-s3-h17-verificacion.md` §2 #7 y §3), reproducida por Auditor-Claude con las mismas cifras (`2026-11-26-s3-h17-auditoria-claude.md`, veredicto C).
- Mantenimiento: cualquier cambio de parámetros es `gen-1.1` con justificación escrita, y se reporta junto a `gen-1.0`.

## 7 · Limitaciones

1. **Validez interna, no externa** (C-13): mide la recuperación de un perfil latente diseñado por el equipo.
2. **El diseño premia lo que el diseñador cree correcto:** la referencia sube con ingreso y baja con volatilidad; las
   reglas hacen lo mismo con −1 a R1/R2, +1 a R4/R5 y −1 si la volatilidad ≥ 3 000 pb. El sobre-riesgo de R4 (`0.2468`
   en `clasificador.md`) muestra que el +1 a R4/R5 empuja más de lo que la referencia sostiene (ver informe §3.5).
3. **Sin atributos protegidos:** no hay sexo, edad ni ubicación (minimización por diseño). No se puede medir sesgo por
   esos atributos.
4. Grupos pequeños (R5, 293 filas).
5. No hay estacionalidad, inflación ni cambios de tasa BCV: es un corte estático.
6. El análisis de sensibilidad con otro generador (`gen-1.1-sens-*`) quedó como **opcional** y no se hizo.
