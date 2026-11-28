# Evaluación del clasificador ClasificadorPerfil reglas-1.2

> Métricas contra una verdad de referencia sintética (modelo latente gen-1.0); miden la recuperación de un perfil latente a partir de observables ruidosos, no exactitud en el mundo real.

N = 10000 · semilla 20261126 · generador gen-1.0 · SHA-256 dataset `515b20ee10080b238008d0dea7cd2adc5d23c7718b22c8ca52a58bb5f4b726a3`

Distribución de referencia: {conservador=4118, moderado=3813, dinamico=2069} · predicha: {conservador=5024, moderado=3453, dinamico=1523}

## Métricas (IC 95 % bootstrap, 1000 remuestreos)

| Métrica | reglas-1.2 | Base mayoritaria | Base tolerancia |
|---|---|---|---|
| exactitud | 0.6046 [0.5948, 0.6132] | 0.4118 [0.4022, 0.4211] | 0.5433 [0.5328, 0.5527] |
| macroF1 | 0.5820 [0.5713, 0.5920] | 0.1945 [0.1912, 0.1975] | 0.5424 [0.5323, 0.5516] |
| ponderadoF1 | 0.5953 [0.5850, 0.6040] | 0.2402 [0.2307, 0.2496] | 0.5445 [0.5342, 0.5539] |
| aucOvrConservador | 0.8256 [0.8176, 0.8331] | 0.5000 [0.5000, 0.5000] | 0.7640 [0.7548, 0.7724] |
| aucOvrModerado | 0.6539 [0.6433, 0.6632] | 0.5000 [0.5000, 0.5000] | 0.5623 [0.5520, 0.5717] |
| aucOvrDinamico | 0.8414 [0.8321, 0.8503] | 0.5000 [0.5000, 0.5000] | 0.7784 [0.7684, 0.7877] |
| macroAucOvr | 0.7737 [0.7666, 0.7798] | 0.5000 [0.5000, 0.5000] | 0.7016 [0.6946, 0.7079] |
| aucOrdinalAlMenosModerado | 0.8256 [0.8176, 0.8331] | 0.5000 [0.5000, 0.5000] | 0.7640 [0.7548, 0.7724] |
| aucOrdinalDinamico | 0.8414 [0.8321, 0.8503] | 0.5000 [0.5000, 0.5000] | 0.7784 [0.7684, 0.7877] |
| tasaSobreRiesgo | 0.1330 [0.1267, 0.1397] | 0.0000 [0.0000, 0.0000] | 0.3071 [0.2980, 0.3166] |
| tasaSubClasificacion | 0.2624 [0.2541, 0.2711] | 0.5882 [0.5789, 0.5978] | 0.1496 [0.1426, 0.1565] |

## Matriz de confusión reglas-1.2 (filas = referencia, columnas = predicha: conservador, moderado, dinámico)

| | conservador | moderado | dinámico |
|---|---|---|---|
| conservador | 3301 | 760 | 57 |
| moderado | 1508 | 1792 | 513 |
| dinamico | 215 | 901 | 953 |

## Por clase (reglas-1.2)

| Clase | Precisión | Recall | F1 | Soporte |
|---|---|---|---|---|
| conservador | 0.6570 | 0.8016 | 0.7222 | 4118 |
| moderado | 0.5190 | 0.4700 | 0.4933 | 3813 |
| dinamico | 0.6257 | 0.4606 | 0.5306 | 2069 |

## Sesgos (reglas-1.2)

| Dimensión | Grupo | n | Exactitud | Sobre-riesgo | Sub-clasificación |
|---|---|---|---|---|---|
| rangoIngreso | R1 | 984 | 0.6738 | 0.1199 | 0.2063 |
| rangoIngreso | R2 | 3979 | 0.6034 | 0.0759 | 0.3207 |
| rangoIngreso | R3 | 3415 | 0.5968 | 0.1537 | 0.2495 |
| rangoIngreso | R4 | 1329 | 0.5839 | 0.2468 | 0.1693 |
| rangoIngreso | R5 | 293 | 0.5734 | 0.1945 | 0.2321 |
| volatilidadSaldo | <3000pb | 6332 | 0.5989 | 0.1537 | 0.2475 |
| volatilidadSaldo | >=3000pb | 3668 | 0.6145 | 0.0973 | 0.2882 |

## Penalización −1 a R1/R2 (contrafactual)

```json
{
  "conPenalizacion" : {
    "distribucionPredicha" : {
      "conservador" : 3129,
      "dinamico" : 278,
      "moderado" : 1556
    },
    "exactitud" : 0.617368527100544,
    "tasaSobreRiesgo" : 0.0846262341325811,
    "tasaSubClasificacion" : 0.29800523876687485
  },
  "descripcion" : "Filas con rangoIngreso R1/R2 clasificadas con las reglas reales (penalización −1) y con el mismo caso usando el rango neutro R3 (sin penalización). Contrafactual sobre las reglas; la referencia no cambia.",
  "filasQueCambianDePerfil" : 1642,
  "n" : 4963,
  "sinPenalizacion" : {
    "distribucionPredicha" : {
      "conservador" : 2153,
      "dinamico" : 944,
      "moderado" : 1866
    },
    "exactitud" : 0.6024581906105179,
    "tasaSobreRiesgo" : 0.2389683659077171,
    "tasaSubClasificacion" : 0.15857344348176505
  }
}
```

Invariantes:

```json
{
  "exposicionBajoRiesgoPbPorPerfil" : {
    "conservador" : 8000,
    "dinamico" : 5000,
    "moderado" : 6500
  },
  "nota" : "Riesgo bajo = instrumentos con nivel 'bajo' en V9 (USD, plazo fijo). 'Fuera de su perfil' = una fila cuya distribución o regla difiere de la de su perfil predicho. El error respecto de la REFERENCIA es la tasa de sobre-riesgo.",
  "reglaSugeridaPctIngresoPbPorPerfil" : {
    "conservador" : 800,
    "dinamico" : 1500,
    "moderado" : 1200
  },
  "sugerenciasFueraDeSuPerfilPredicho" : 0,
  "violacionesR23" : 0
}
```
