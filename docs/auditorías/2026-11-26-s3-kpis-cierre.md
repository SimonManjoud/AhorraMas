# 2026-11-26-s3-kpis · Cierre del Líder: KPIs del tablero sin punto flotante (U-26)

| Campo | Valor |
|---|---|
| Paquete | U-26: `CalculadoraKpis.tasaPb` y `percentil` con aritmética entera (origen: E-17 / L-1 de `2026-11-26-s3-devsecops-cierre.md` §10.2). Entrega: `2026-11-26-s3-kpis-cambios.md`. No hay `-kpis-plan.md`: el alcance lo fija U-26 |
| Auditorías | Codex: **RECHAZADO** (0 CRÍTICO · 0 ALTO · 1 MEDIO · 1 BAJO · 0 INFO) · Auditor-Claude: **APROBADO CON OBSERVACIONES** (0 · 0 · 0 · 1 BAJO · 5 INFO) |
| Marco | **U-28:** esta es la corrección final del paquete. Después de la re-auditoría doble, lo que quede en BAJO o MEDIO se documenta como aceptado en R8 |
| Veredicto de la ronda 1 (histórico) | OBSERVADO: C-01 (MEDIO) → corrección final E-1 |
| **Veredicto vigente del ciclo (ronda 2, final)** | **APROBADO CON OBSERVACIONES (doble)**. E-1 cierra C-01 y C-02. Ver §6 |
| Autor | Líder (subagente Claude). No edité código. El único archivo que escribí es este |
| Fecha | 2026-11-27 |

## 1 · Contexto leído y verificación propia

- `CLAUDE.md` §4.2 (R-01) y `AGENTS.md` §2 B/G y §3; `2026-11-26-s3-decisiones.md` (U-26, U-28).
- La entrega y las dos auditorías, completas.
- **Código verificado:**
  - `CalculadoraKpis.java:81-88`: `tasaPb` hace `Math.toIntExact(floorDiv(addExact(multiplyExact(20 000, n), d), multiplyExact(2, d)))` y normaliza el signo de `d`.
  - `:111,124`: los conteos son `int`; `reversados++` cuenta todo `REVERSADO`.
  - `:199`: `tasaPb(reversados, aprobados)`.
  - `KpisApi.java:33-53`: las tasas del `Resumen` y del `Bucket` son `Integer`, y la definición está documentada en `:33`.
  - `BackofficeController.java:79`: el único consumidor Java.
  - `tablero-kpis/tablero.js:155-161`: divide la tasa entre 100 para mostrarla y la rotula "reversados ÷ capturados".
  - `docs/contrato-api.md:338-345`: tasas "en puntos básicos", sin ancho de tipo.
- **Ejecución que pondero:**
  - Auditor-Claude: suite 239/0/0/1, M-K1…M-K4 muertos y M-K5 vivo, E2E 34/34, y el endpoint con las mismas cifras que el recálculo exacto.
  - Codex: 7/7; sondas en `jshell` sobre las clases compiladas (lanza con 214 749 reversos y 1 aprobación, en el resumen y en la serie). Integración **NO EJECUTADA** por PostgreSQL; la cubre Auditor-Claude.

## 2 · Hallazgos consolidados y resolución

| ID | Origen | Severidad final | Resolución |
|---|---|---|---|
| **C-01** | Codex H-01 (MEDIO) + AC H-01 (BAJO, la prueba del desborde) | **MEDIO** | Ver §2.1 → **E-1** |
| C-02 | Codex H-02 (BAJO) + AC H-02 (INFO) | BAJO | El rango de entrada admitido y el desempate con negativos no están definidos → se resuelve **dentro de E-1** (rango validado) |
| C-03 | AC H-03 (INFO) | INFO | ArchUnit solo ve **campos** `double`. La regla Semgrep E-16 de DevSecOps cubre en parte las expresiones. → R8 / S4 |
| C-04 | AC H-04 (INFO, preexistente) | INFO | `tasaReversosPb` cuenta REVERSADO **sin captura** en el numerador, pero el denominador es "aprobados". Además, el tablero lo rotula "reversados ÷ capturados" (`tablero.js:161`): **la etiqueta no coincide con la definición**. Cambiar la definición es una decisión de producto, no de U-26 → R8, con la decisión para S4 o para el usuario |
| C-05 | AC H-05 / H-06 (INFO) | INFO | El aviso de Surefire (preexistente) y `datos-demo.js` con `Math.round` (no es dominio ni dinero): sin acción |

### 2.1 · C-01: ¿qué efecto real tiene? → MEDIO

- **Verificado:** con conteos `int`, la tasa de reversos puede pasar de `int` cuando `reversados / aprobados > 214 748`, porque los reversos sin captura no cuentan en el denominador.
  - Antes del paquete, la tasa se truncaba **en silencio** a un valor negativo, es decir, una cifra falsa en el tablero.
  - Ahora `toIntExact` lanza, `ManejadorErrores` devuelve 500 y **toda** la consulta de KPIs falla, también en un solo intervalo de la serie.
- **¿Es alcanzable?**
  - **En la demo, no:** hacen falta más de 214 748 reversos por cada aprobación en una misma ventana o intervalo. OE4 usa 500 operaciones, y cada pago exige PIN + OTP y un antifraude de velocidad (`max-intentos-ventana`).
  - **En operación:** un intervalo con 1 aprobación y muchos reversos de autorización (una caída del emisor, por ejemplo, con el escenario `,77` masivo) podría acercarse. El efecto sería tumbar todo el tablero de monitoreo justo durante el incidente que debería mostrar.
- **Por qué MEDIO y no BAJO:**
  - el fallo "lanza" no es mejor que "trunca" para un tablero de monitoreo;
  - el arreglo correcto es barato y sin riesgo: la tasa exacta cabe en 64 bits;
  - pondero la baja alcanzabilidad, pero el efecto (500 en todo el tablero) y el costo bajo justifican corregirlo ahora como corrección final (U-28).

## 3 · Corrección FINAL para el Carpintero-C (Java/Maven)

**E-1 · C-01 + C-02: tasas en 64 bits y rango de entrada explícito.**

**Código:**
1. `tasaPb(long n, long d)` devuelve `Long`.
   - Valida el rango que usan los llamadores: `0 ≤ n ≤ Integer.MAX_VALUE` y `0 ≤ d ≤ Integer.MAX_VALUE`. Fuera de él lanza `IllegalArgumentException`.
   - En ese rango, `20 000·n + d` cabe holgadamente en `long`, así que la tasa exacta no se desborda nunca.
   - Se elimina la normalización de signo y con ella la ambigüedad del desempate con negativos (C-02).
   - La fórmula `floorDiv(20 000·n + d, 2·d)` y `d = 0 ⇒ null` no cambian.
2. En `KpisApi`, `tasaAprobacionPb`, `tasaReversosPb` y `tasaTimeoutsPb` pasan a `Long` en `Resumen` y en `Bucket`. Se ajustan los consumidores (`CalculadoraKpis`, `BackofficeController` si hace falta).
   - El JSON **no cambia de forma**: sigue siendo un número entero o `null`, con el mismo nombre y la misma unidad.
   - `tablero.js` y `datos-demo.js` no se tocan.
3. **Contrato:** en `docs/contrato-api.md` §9, "tasas en puntos básicos, entero de 64 bits; pueden superar 10 000 (por ejemplo, la tasa de reversos cuenta reversos sin captura)". Se actualiza también el Javadoc de `KpisApi.java:33` y de `tasaPb`.

**Pruebas en `CalculadoraKpisTest`:**
- `tasaPb(214_749, 1) == 2_147_490_000L`, y el caso extremo `tasaPb(Integer.MAX_VALUE, 1)` exacto;
- `CalculadoraKpis.calcular` con 214 749 pagos sintéticos REVERSADO sin captura y 1 aprobado: exacto **en el resumen** y **en un solo intervalo** de la serie (el caso de Codex con una segunda aprobación en otro intervalo), sin excepción;
- fuera de rango (`n` o `d` negativos, mayores que `Integer.MAX_VALUE`, `Long.MIN_VALUE`) ⇒ `IllegalArgumentException`. Esto reemplaza los casos con negativos (`−1/20 000`, `1/−2`) de la prueba de fronteras;
- **se conservan** la equivalencia exacta con la fórmula anterior en todo el rango barrido (n ≤ 2d, d ≤ 1 500, más 200 000 pares al azar) y las 4 pruebas existentes;
- una prueba de serialización del `Resumen` con Jackson: `tasaReversosPb` sale como el número exacto `2147490000`.

**Controles negativos:**
- volver a `Integer` con `toIntExact` ⇒ falla el caso de 214 749;
- volver a `(int)` (M-K5) ⇒ falla, con resultado negativo;
- quitar la validación de rango ⇒ fallan los casos fuera de rango.

## 4 · Criterios de la re-auditoría final (los dos auditores)

1. Suite completa del núcleo, con 0 fallos y 0 errores, incluidos `ArquitecturaTest`, OE4 y `CalculadoraKpisTest`. Lo ejecuta Auditor-Claude; Codex lo cita si su sandbox sigue sin PostgreSQL.
2. La sonda de Codex (214 749 reversos y 1 aprobación, en el resumen y en el intervalo) ⇒ **tasa exacta, sin excepción**.
3. Los tres controles negativos de E-1 mueren, ejecutados por Auditor-Claude.
4. **GET autenticado** `GET /api/v1/backoffice/kpis?rango=30d&bucket=auto` tras el E2E (34/34): HTTP 200 con las **mismas cifras** que la entrega (`tasaAprobacionPb 5000`, `tasaReversosPb 0`, `tasaTimeoutsPb 1111`). El tablero en vivo las muestra igual: el JSON no cambia de forma.
5. El contrato §9 y los Javadoc coinciden con el código.

**Cierre (U-28):** si se cumplen los criterios 1 a 5, el veredicto es **APROBADO CON OBSERVACIONES (doble)**. Lo residual (C-03, C-04 y C-05) se documenta en R8 sin otra ronda.

## 5 · Lo que pasa a R8 y R10

- **R8:**
  - **R-01 en los KPIs:** dominio sin `double` (tasas y percentiles enteros, HALF_UP para conteos no negativos) y el percentil corregido (p7 de 100 daba la 8.ª muestra).
  - **C-03:** ArchUnit no ve los `double` locales, y la cobertura que da Semgrep (E-16).
  - **C-04:** la definición de `tasaReversosPb` frente a su rótulo en el tablero; decisión para S4 o para el usuario.
- **R10:** nada adicional (el contrato §9 se actualiza en E-1).
- **Nota para DevSecOps:** tras U-26, la regla E-16 ya no debería marcar `CalculadoraKpis.java:77`. Lo verifica la Ola 3 en el corte `sast` (la entrega lo declaró NO EJECUTADO).

---

## 6 · Ronda 2 (final, U-28): cierre con doble auditoría · 2026-11-27

### 6.1 · Insumos

- **Codex** («Ronda 2» de `-kpis-auditoria-codex.md`): **APROBADO CON OBSERVACIONES**.
  - H-01 y H-02 cerrados por E-1.
  - Queda una discrepancia BAJO de documentación: el Javadoc general de `CalculadoraKpis` (`:28-34`) no dice qué reversos se cuentan.
  - PostgreSQL, GET autenticado y E2E: NO EJECUTADO.
- **Auditor-Claude** («Ronda 2» de `-kpis-auditoria-claude.md`): **APROBADO CON OBSERVACIONES** (0 BAJO, 2 INFO).
  - Los **5 criterios de §4 cumplidos ejecutando**: suite, sonda de Codex, controles negativos, GET autenticado con las mismas cifras, y contrato.
- **Cómo los peso:** la integración y el GET autenticado que Codex no ejecutó los cubre la ejecución de Auditor-Claude. **No hay desacuerdo.**

### 6.2 · Estado final

| ID | Estado |
|---|---|
| C-01 (tasa fuera de `int` ⇒ 500 en todo el tablero) | **CERRADO**: tasas en 64 bits, la sonda de 214 749 reversos da la tasa exacta y los controles negativos mueren |
| C-02 (rango de entrada y desempate con negativos) | **CERRADO**: rango validado (`IllegalArgumentException` fuera de él) |
| Codex, Javadoc general | BAJO documental → se une a C-04 en R8 |
| AC INFO 1 | La suma `aprobados + rechazados` es `int`. Es inalcanzable: los conteos de una ventana nunca se acercan a `Integer.MAX_VALUE` → R8 como límite declarado |
| AC INFO 2 | La prueba de serialización usa un `JsonMapper` suelto, no el de la aplicación. La cubre el GET autenticado (criterio 4) → sin acción |
| C-03, C-04, C-05 | → R8 (§5) |

### 6.3 · Lo que pasa a R8

1. **R-01 en los KPIs:** tasas y percentiles enteros con HALF_UP (conteos no negativos), tasas en `Long`, y el percentil corregido (p7).
2. **C-03:** ArchUnit no ve los `double` locales (Semgrep E-16 cubre en parte).
3. **C-04 y el Javadoc general (Codex):** `tasaReversosPb` cuenta reversos **sin captura** y el tablero la rotula "reversados ÷ capturados". Es una decisión de producto para S4 o para el usuario.
4. **AC INFO 1:** la suma de los denominadores es `int`, inalcanzable.

### 6.4 · Veredicto

**APROBADO CON OBSERVACIONES (doble).** La condición común es H-17.
