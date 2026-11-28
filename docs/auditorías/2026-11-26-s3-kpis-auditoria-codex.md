# Auditoría externa de Ahorra+ · KPIs enteros (U-26 / E-17)

**Fecha** 2026-11-27 · **Veredicto vigente** `APROBADO CON OBSERVACIONES` (Ronda 2) · **Veredicto de Ronda 1** `RECHAZADO` (1 medio y 1 bajo, cerrados en Ronda 2).

La tasa de reversos puede inutilizar una consulta completa del tablero por un desborde del resultado a `int`. Las siete pruebas de KPIs y las seis de arquitectura pasaron. La confianza es alta en el cálculo aislado y reducida en la integración, ya que PostgreSQL embebido no arrancó en este entorno.

## Alcance revisado

- Diff de `CalculadoraKpis.java:75-105` y `CalculadoraKpisTest.java:135-209` frente a `HEAD` (`6a2a7c9`). Igualdad SHA-256 entre el snapshot y el repositorio en ambos archivos y en los cuatro consumidores Java identificados abajo. Las referencias abreviadas apuntan a los archivos Java homónimos bajo `backend/src/`.
- Cadena de lectura en `PersistenciaKpisJdbc.java:27-61`, servicio en `ServicioKpis.java:32-57`, DTO en `KpisApi.java:19-54`, endpoint en `BackofficeController.java:24,78-83` y renderizado en `tablero-kpis/tablero.js:126-162,315-319`. Leí también el cálculo local en `tablero-kpis/datos-demo.js:9-20,63-92`.
- El diff de U-26 conserva parámetros, nombres de campos, unidades y lógica del tablero. En el árbol compartido hay cambios de CORS y documentación ajenos a este paquete que sí afectan el origen admitido para el modo en vivo. `tablero-kpis/README.md:18-22,35-37`, `SeguridadConfig.java:86-115`, `backend/src/main/resources/application.yml:107-110`.

## Contexto leído

- `AGENTS.md`, `CLAUDE.md` (en especial §4.2, líneas 153-155), `README.md`, `PRODUCT.md`, `DESIGN.md`, `docs/arquitectura.md` (§3-5, R-01), `docs/contrato-api.md` (§9, líneas 338-345) y `docs/contrato-simuladores.md`.
- `docs/auditorías/2026-11-26-s3-decisiones.md:89-93` (U-26), `2026-11-26-s3-devsecops-cierre.md` (§10.2, líneas 273-293, origen E-17/L-1) y `2026-11-26-s3-kpis-cambios.md` (entrega, pruebas y evidencia). No existe un `2026-11-26-s3-kpis-plan.md` en la ruta prevista. El alcance queda limitado al encargo, U-26 y el diff de la entrega. Auditoría independiente del informe de KPIs de Claude.
- En `Documentos/`, consulté el concepto (flujo de pago y backoffice), los C4 de contexto, contenedores y flujos de datos, la especificación OpenAPI 3 (§5.3.9, tabla de endpoints y DTO) y el plan de certificación (OE4 y pruebas no funcionales del tablero).

## Evidencia ejecutada

Comandos ejecutados en el snapshot indicado. Maven generó los artefactos de compilación en el `target/` de esa copia. Los intentos de integración usaron puertos dinámicos y almacenamiento temporal de PostgreSQL. No se usaron los puertos 8080/8090 ni `backend/data`.

| Comando | Resultado propio |
|---|---|
| `cd backend`, luego `.\mvnw.cmd -o -B '-Dtest=CalculadoraKpisTest' '-Dsurefire.useFile=false' '-DdisableXmlReport=true' test` | `BUILD SUCCESS`. 7 pruebas, 0 fallos, 0 errores, 0 omitidas. |
| `cd backend`, luego `.\mvnw.cmd -o -B '-Dtest=ArquitecturaTest,CorsYErroresIntegracionTest,Oe4ConciliacionIntegracionTest' '-Dserver.port=0' '-Dahorra.base-datos-embebida.puerto=0' '-Dahorra.base-datos-embebida.directorio=' '-Dsurefire.useFile=false' '-DdisableXmlReport=true' test` | Arquitectura 6/6. Surefire registró 11 casos, 0 fallos y 5 errores de arranque. CORS (4 casos) y OE4 (1 caso), **NO EJECUTADO** en sus cuerpos. `pg_ctl: could not create restricted token: error code 87`, seguido de `could not start server: error code 3` y espera agotada a los 10 s. |
| `jshell --feedback silent -`, por entrada estándar con los dos métodos extraídos del snapshot y referencia `BigDecimal` HALF_UP | `tasaPb(5,0)=null`, `tasaPb(7,7)=10000`, `tasaPb(1,20000)=1`, `tasaPb(Integer.MAX_VALUE,Integer.MAX_VALUE)=10000`. Para `n=d=461145544565510` dio 10000 y al sumar 1 a ambos dio `long overflow`. Con `n=0,d=4611686018427387903` dio 0 y al sumar 1 a `d` dio `long overflow`. `Long.MAX_VALUE/Long.MAX_VALUE`, `Long.MIN_VALUE/Long.MIN_VALUE` y `1/Long.MIN_VALUE` también lanzaron. Para `−1/20000` dio 0 y la referencia HALF_UP dio −1. |
| Misma sesión de `jshell`, percentiles | Para el arreglo 1 a 100, p0 → 1, p100 → 100 y p7 → 7. El cálculo anterior produjo `7.000000000000001` antes del techo y seleccionó la muestra 8. Con una muestra de valor 42, p0/p50/p95/p99/p100 devolvieron 42. p95 devolvió 0 sin muestras y 19 para las muestras 1 a 20. |
| `cd backend`, luego `jshell --class-path target/classes --feedback silent -`, por entrada estándar con pagos sintéticos de ID distinto | `CalculadoraKpis.calcular` devolvió `2147480000` pb con 214 748 reversos y 1 aprobación. Con 214 749 reversos y 1 aprobación lanzó en el resumen (línea 199). Con una segunda aprobación en otro intervalo, el resumen quedó dentro del rango y lanzó en la serie (línea 288). |
| `git diff --check -- '*CalculadoraKpis*'` y búsqueda léxica en `backend/src/main/java/**/dominio/*.java` | Sin errores de diff. Los resultados de flotantes y redondeo previo en `CalculadoraKpis.java:77-93` son comentarios. En el dominio Java inspeccionado, los demás decimales encontrados estaban en comentarios o cadenas de formato/versión. |
| `mvnw.cmd test` completo del núcleo, suite de simuladores, `flutter analyze`, `flutter test`, `python scripts/prueba_e2e.py` y GET autenticado en vivo | **NO EJECUTADO** por Codex. Se ejecutó la selección anterior del núcleo. El fallo de PostgreSQL impidió la integración y la consulta en vivo. Simuladores y Flutter no tuvieron cambios en U-26. |

Como evidencia de entrega, los archivos `kpis-backend-mvnw-test-suite-completa.log.txt:728-731`, `kpis-e2e-simulador-real.log.txt:53` y `kpis-get-kpis-30d.json.txt:2` registran 239 casos con 1 omitido, un E2E exitoso y HTTP 200 respectivamente, bajo `docs/auditorías/2026-11-26-s3-evidencias/kpis/`. No son resultados de esta ejecución.

## Hallazgos

| ID | Severidad | Evidencia | Criterio |
|---|---|---|---|
| H-01 | MEDIO | `CalculadoraKpis.java:87,123-125,199,265-267,288`, `KpisApi.java:33,38-41,52-53` | U-26, consulta de KPIs y tasa exacta de reversos |
| H-02 | BAJO | `CalculadoraKpis.java:75-87`, `CalculadoraKpisTest.java:148-180` | R-01 y manejo de límites declarado por el método |

### H-01 · Una tasa de reversos fuera de `int` deja sin respuesta útil a todo el tablero

El numerador cuenta todos los pagos en `REVERSADO`, incluidos los que nunca se capturaron. El denominador cuenta solo las aprobaciones. La máquina admite un reverso desde `AUTORIZADO` y la entrega prueba explícitamente un numerador mayor al denominador. Así, los conteos de entrada caben en `int` y la tasa puede excederlo. `EstadoPago.java:19-24`, `CalculadoraKpis.java:62-69,115-125`, `CalculadoraKpisTest.java:46-47,157`.

La sonda reprodujo el fallo con 214 749 reversos y 1 aprobación. La tasa exacta es 2 147 490 000 pb, el método anterior devolvía −2 147 477 296 pb por truncamiento y el nuevo lanza `ArithmeticException`. La excepción también se reprodujo en un intervalo con el resumen dentro del rango. Por la cadena del servicio y el manejador genérico, el efecto esperado es HTTP 500 para la consulta completa, incluido el resto de los KPIs. Verifiqué ese efecto por lectura de código. `CalculadoraKpis.java:87,198-204,283-288`, `ServicioKpis.java:49-57`, `BackofficeController.java:78-83`, `ManejadorErrores.java:83-87`.

**Cierre y prueba sugerida.** Conservar la definición vigente y representar exactamente la tasa de reversos como entero de 64 bits en resumen y serie, coordinando el tipo con el contrato y conservando el nombre, la unidad y la nulabilidad. Cubrir el primer caso fuera de `int` tanto en el resumen como en un solo intervalo, y verificar que un GET autenticado devuelve la tasa exacta y los demás KPIs.

### H-02 · El contrato del ayudante omite límites intermedios y el alcance de HALF_UP

Para conteos no negativos, la igualdad entre `floor(n·10000/d + ½)` y `floorDiv(20000·n+d, 2·d)` vale con `d>0`. La aritmética comprobada impide la corrupción silenciosa, aunque puede lanzar antes de obtener un cociente representable. Por ejemplo, `n=d=461145544565511` debería dar 10 000 pb y se desborda en la suma. `Math.abs(Long.MIN_VALUE)` tampoco produce un denominador positivo. Para negativos, `floor(x+½)` desempata hacia +∞ y preserva `Math.round`. HALF_UP desempata alejándose de cero. Esta diferencia queda fuera de los conteos no negativos que pasan hoy los llamadores. `CalculadoraKpis.java:75-87,198-199,287-288`, `CalculadoraKpisTest.java:159-160`.

**Cierre y prueba sugerida.** Documentar y validar el rango de conteos admitido y el criterio de desempate, o calcular con `BigInteger` cuando se desborden los intermedios si se mantiene el soporte para todo `long`. Añadir pruebas del rango elegido con `n=d` grande, `d=Long.MIN_VALUE` y un empate negativo, con resultado exacto o rechazo explícito según el contrato definido.

## Lo que está bien

- El dominio de KPIs quedó con aritmética entera. `d=0` conserva `null` y las tasas representables del tablero mantienen el redondeo. Las pruebas cubren aprobación, reversos, latencia y picos con los datos existentes. `CalculadoraKpis.java:81-105,193-201`, `CalculadoraKpisTest.java:75-110,148-183`.
- El percentil usa techo de `p·N/100`, pasa a índice desde cero y conserva el ajuste a los extremos. La multiplicación cabe en `long` para `p` y `N` de tipo `int`. La corrección de p7 quedó reproducida y se mantiene la equivalencia para p50/p95/p99 del tablero. El cálculo de TPS y los campos consumidos permanecen iguales en el diff. `CalculadoraKpis.java:95-105,193-201`, `CalculadoraKpisTest.java:186-208`, `tablero-kpis/tablero.js:126-162`.

## Condiciones para aprobar

Cerrar H-01 con evidencia de regresión o contar con una justificación aceptada por escrito según `AGENTS.md:131-171`. Re-auditar el diff y verificar el GET autenticado en un entorno aislado con PostgreSQL operativo. H-02 queda como observación de alcance del contrato interno.

## Ronda 2 · 2026-11-27

**Veredicto externo vigente** `APROBADO CON OBSERVACIONES`. E-1 cierra H-01 y H-02. Queda una observación BAJA de documentación, incorporada al residual C-04 de U-28. La confianza es alta en el cálculo y la serialización aislados y reducida en el recorrido HTTP con PostgreSQL, cuya evidencia es archivada.

### Alcance y contexto leído

- `AGENTS.md`, `CLAUDE.md` §4.2 y §4.10, `README.md`, `PRODUCT.md`, `DESIGN.md`, `docs/arquitectura.md`, `docs/contrato-api.md` §9 y `docs/contrato-simuladores.md`. Consulté el concepto, C4 de flujos, la ficha `TableroKpis` de OpenAPI y el plan de certificación para la tasa de reversos.
- `2026-11-26-s3-decisiones.md:93,99-100,118`, plan general `2026-11-26-s3-plan.md`, `2026-11-26-s3-kpis-cierre.md:51-94` y `2026-11-26-s3-kpis-cambios.md:109-163`. U-26 y E-1 del cierre fijan el alcance del paquete.
- Revisé el diff y los consumidores reales. SHA-256 idéntico entre el árbol de trabajo y `snap-lote-codex` para `CalculadoraKpis.java`, `KpisApi.java` y `CalculadoraKpisTest.java`. El endpoint devuelve `TableroKpis` directamente y el tablero consume las tasas por nombre como números o `null`. `ServicioKpis.java:49-57`, `BackofficeController.java:78-83`, `tablero-kpis/tablero.js:126-162`.

### Evidencia y cinco criterios de E-1

Ejecución propia desde `backend` de `snap-lote-codex` con Java 21.0.8.

| Criterio del cierre §4 | Evidencia verificada |
|---|---|
| 1 · Suite, arquitectura y OE4 | `mvnw.cmd -o -B test -Dtest=CalculadoraKpisTest` → **11/11**. `mvnw.cmd -o -B test -Dtest=ArquitecturaTest` → **6/6**. El archivo de la mesa `kpis-r2-y-puntos-backend-mvnw-test-suite-completa.log.txt:27-29,661-667,693,968-971` registra 260 casos, 0 fallos, 0 errores, 1 omitido y OE4 1/1. |
| 2 · Regresión de 214 749/1 | `jshell --class-path "$cp" --feedback silent -` con el classpath de Surefire y pagos sintéticos → **2 147 490 000 pb** en resumen y primer intervalo. Al añadir otra aprobación en el segundo intervalo, el resumen dio **1 073 745 000 pb** y los intervalos **[2 147 490 000, 0]**. Verifiqué con Jackson el entero exacto y el `null` en los campos aplicables de ambos tipos. |
| 3 · Controles negativos | Verifiqué huellas y resultados archivados bajo `2026-11-26-s3-evidencias/kpis/`. `kpis-r2-mutante-M-K5.log.txt:48-88` tiene 3 fallos por truncamiento. `kpis-r2-mutante-M-K6.log.txt:48-78` tiene 3 errores por desborde. `kpis-r2-mutante-M-K7.log.txt:48-62` tiene 1 fallo por admitir entradas inválidas. Las mutaciones quedaron **NO EJECUTADAS por Codex**. |
| 4 · GET autenticado y E2E | Evidencia archivada de la mesa. `kpis-r2-get-kpis-30d-antes.json.txt:1-2` y `kpis-r2-get-kpis-30d.json.txt:1-2` registran HTTP 200 y los mismos enteros **5 000 / 0 / 1 111 pb**. `kpis-r2-y-puntos-e2e-simulador-real.log.txt:1-53` contiene 34 comprobaciones OK y `TODO OK`. |
| 5 · Contrato y Javadoc | El contrato §9, el Javadoc de `KpisApi` y el del ayudante coinciden con E-1. Queda pendiente la frase del Javadoc general de `CalculadoraKpis` sobre qué reversos se cuentan. `docs/contrato-api.md:340-348`, `KpisApi.java:32-54`, `CalculadoraKpis.java:28-34,75-93`. |

**NO EJECUTADO por Codex** PostgreSQL, Docker, suite completa, OE4, GET autenticado, E2E, simuladores y Flutter. La ejecución externa se acotó a pruebas sin BD en el snapshot. El intento de arranque de PostgreSQL embebido de la ronda anterior falló en este entorno y quedó sin reintento.

### Hallazgos y cierre

| Hallazgo | Regla y estado | Evidencia |
|---|---|---|
| H-01 | R-01 y E-1. **Cerrado**. | `CalculadoraKpis.java:85-93,203-204,292-293`, `CalculadoraKpisTest.java:171-176,195-225` y sonda de 214 749/1. |
| H-02 | HALF_UP y rango de E-1. **Cerrado**. | `CalculadoraKpis.java:75-93`, `CalculadoraKpisTest.java:154-185` y sonda de límites. |
| H-03 | **BAJO**. El Javadoc general conserva una definición contradictoria de la tasa. Residual C-04 para R8, bajo U-28. | `CalculadoraKpis.java:30-34,128-129`, `KpisApi.java:33-34`, `docs/contrato-api.md:343-345`, `tablero-kpis/tablero.js:161`. |

**H-01 y H-02.** Las tasas existentes del `Resumen` y del `Bucket` son `Long`. El `Bucket` mantiene sus dos tasas, aprobación y reversos, y el conteo de timeouts. El resumen conserva también la tasa de timeouts. La fórmula mantiene HALF_UP y devuelve `null` con denominador cero para entradas válidas. Con ambos conteos en `Integer.MAX_VALUE`, el numerador intermedio máximo es 42 951 820 423 647 y el denominador intermedio máximo es 4 294 967 294. Ambos caben en `long` y la tasa máxima de **21 474 836 470 000 pb** cabe también como entero exacto en el `Number` del tablero. JShell comprobó el máximo, el empate de 0,5 pb, `0/0 → null` y 8 rechazos con `IllegalArgumentException` por negativos o valores superiores al máximo. `CalculadoraKpis.java:75-93,203-204,292-293`, `KpisApi.java:39-54`.

**H-03.** Escenario de lectura: un reverso sin captura aumenta el numerador y no aumenta aprobados. La prueba de tasa superior a `int` lo demuestra, aunque el Javadoc general dice que solo puede reversarse lo capturado. El criterio 5 queda parcialmente cumplido. Registrar la frase y el rótulo junto con C-04 en R8 y alinear la redacción al definir el KPI. El ejemplo de reverso sin captura de `CalculadoraKpisTest.java:195-208` sirve como comprobación de la definición. C-03 y C-05 quedan como observaciones del cierre, sin bloqueantes de E-1.
