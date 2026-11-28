# Ahorra+ · Auditoría externa de SQL literal (U-10)

**Fecha** 2026-11-27 · **Veredicto vigente (Ronda 3)** `APROBADO CON OBSERVACIONES` · 0 CRÍTICOS, 0 ALTOS, 0 MEDIOS, 0 BAJOS, 1 INFO.

El SQL final conserva el comportamiento de `HEAD`. La prueba deja pasar una regresión de orden que puede cambiar el total de puntos acreditados. Confianza alta en la revisión estática y reducida en la verificación dinámica independiente por el fallo de arranque de PostgreSQL.

## Alcance revisado

- Diff contra `HEAD` `6a2a7c9` de `PersistenciaCofreJdbc.java` y `PersistenciaPuntosJdbc.java`. Se revisó también el archivo nuevo `PersistenciaSqlLiteralIntegracionTest.java` directamente en el árbol de trabajo.
- Regla `ahorra-sql-concatenado` de `.semgrep/ahorra.yml`, sus casos Java y evidencia de las dos rondas. Referencias de código y líneas tomadas del repositorio principal.

## Contexto leído

- `AGENTS.md`, `CLAUDE.md`, `README.md`, `PRODUCT.md` y `DESIGN.md`. Secciones pertinentes de `docs/arquitectura.md` (R-10, R-11, R-13, R-20 y R-21), `docs/contrato-api.md` (§3 y §5), `docs/contrato-simuladores.md` y el plan de certificación en `Documentos/Ahorra+ - Plan de certificacion.docx` (CP-ISO-08).
- Plan general `docs/auditorías/2026-11-26-s3-plan.md` (R5), `2026-11-26-s3-decisiones.md` (U-10 y U-22), `2026-11-26-s3-sql-cambios.md` (ambas rondas) y logs del Carpintero en `2026-11-26-s3-evidencias/sql/`. El paquete carece de un plan propio, por lo que el alcance se ciñe a U-10. Se preservó la independencia respecto del informe interno y del cierre.
- Puertos de Cofre y Puntos, ejecución de reglas y aportes, cálculo y acreditación de puntos, soporte de integración y migraciones V6, V7 y V9.

## Evidencia ejecutada

| Comando | Resultado independiente |
|---|---|
| `git diff HEAD -- <rutas de ambos adaptadores>` y `Get-FileHash -Algorithm SHA256` | Diff revisado. Los dos adaptadores, la prueba y `.semgrep/ahorra.yml` coinciden byte a byte entre el árbol principal y la copia aislada. |
| `.\mvnw.cmd -B test "-Dtest=PersistenciaSqlLiteralIntegracionTest"` | En `backend` de la copia aislada. Compilaron 150 fuentes de producción y 41 de pruebas. Maven terminó con código 1. Surefire registró 3 casos, 0 fallos de aserción, 3 errores de contexto y 0 omitidos. **NO EJECUTADO** el cuerpo de los tres casos. `pg_ctl` informó `could not create restricted token: error code 87` y `could not start server: error code 3`. La espera agotó 10 000 ms. El contexto usó puerto HTTP aleatorio. |
| `.\mvnw.cmd -B test-compile` | En la copia aislada, **BUILD SUCCESS**, código 0. Maven confirmó las clases generadas en el intento anterior. |
| `docker image ls --filter reference=semgrep/semgrep:1.184.0 --format '{{.Repository}}:{{.Tag}}'` | **NO EJECUTADO** Semgrep. El acceso al motor Docker por la tubería `dockerDesktopLinuxEngine` fue denegado y no había ejecutable nativo en PATH. La comparación de ambos YAML con PyYAML confirmó que la regla extraída y la vigente son estructuralmente idénticas. |
| Suite completa del núcleo, simuladores, Flutter, E2E y mutantes | **NO EJECUTADO** por Codex. Se aplicó la verificación focalizada con compilación de respaldo solicitada para el paquete. Los logs de entrega se revisaron como evidencia de terceros. |

Los logs de entrega registran **3/3** casos verdes y **173 casos contabilizados** en la suite final, con 0 fallos, 0 errores y 1 omitido. Incluyen `ArquitecturaTest` 6/6 y OE4 1/1. La corrida archivada de Semgrep 1.184.0, con la regla aislada y `--error --severity ERROR --no-git-ignore`, pasó de 3 hallazgos en los dos adaptadores de `HEAD` a 0 en 176 archivos del árbol. El SHA-256 de la regla completa coincide con el declarado. Fuentes en la carpeta de evidencias: `ronda2-prueba-base.log.txt`, `ronda2-backend-mvnw-test-suite-completa.log.txt` y `ronda2-semgrep-regla-sql-{antes-HEAD,despues}.txt`.

El mutante E, que quita el filtro de regla activa de la consulta por tipo, falla en la prueba final tanto en la lista devuelta como en el ledger ([prueba:73][test73] y [prueba:102][test102]). Los logs de la versión intermedia acreditan que A/C detectan la pérdida del filtro de meta activa y B/D/G/H detectan cambios de idempotencia, dueño o tipo de cuenta. F pasó en dos corridas por sí solo. En la tercera se combinó con H y solo falló el caso de la cuenta de comercio. Fuentes: `ronda2-mutante-E-final.log.txt`, `ronda2-mutantes-resumen.txt` y `ronda2-mutante-F*.log.txt`.

## Hallazgos

| ID | Severidad | Evidencia | Criterio | Hallazgo |
|---|---|---|---|---|
| H-01 | MEDIO | [PersistenciaSqlLiteralIntegracionTest.java:67][test67], [PersistenciaSqlLiteralIntegracionTest.java:75][test75], [ServicioMovimientosCofre.java:97][mov97] | U-10, equivalencia de orden, AGENTS.md §2.G | La prueba deja pasar la eliminación del orden que puede alterar la acreditación de puntos. |
| H-02 | INFO | [PersistenciaPuntosJdbc.java:153][puntos153], [PersistenciaPuntosJdbc.java:158][puntos158] | U-10 y CP-ISO-08 | Quedan dos expresiones SQL de constante más literal fuera del alcance de U-10. |

### H-01 · La cobertura del orden requiere una prueba discriminante

Las dos consultas finales conservan `ORDER BY r.id_regla` ([PersistenciaCofreJdbc.java:207][cofre207] y [PersistenciaCofreJdbc.java:213][cofre213]). PostgreSQL puede devolver las filas en ese mismo orden para el plan y los datos de la prueba aun cuando se quite la cláusula, como documentan los logs del mutante F. La consulta por usuario espera dos reglas creadas en el mismo orden que sus IDs. La consulta por tipo también comprueba orden ascendente, y el caso de cierre diario solo exige un aporte activo para el usuario preparado.

**Escenario comprobado por lectura y cálculo.** Dos reglas quincenales del mismo usuario, en metas distintas, aportan $1,00 y $2,00 en el mismo cierre. El servicio recorre la lista en el orden recibido, y el primer aporte del día recibe 10 puntos base adicionales. Si ambos aportes usan un tramo ×1,25 vigente, el cálculo entero da **15 puntos** si $1,00 va primero (13 + 2) y **16 puntos** si $2,00 va primero (15 + 1). El oyente acredita esos puntos base y de racha. La cobertura faltante afecta equivalencia funcional en R-11/R-13. El código actual preserva el orden. [ServicioReglas.java:96][reglas96], [ServicioReglas.java:114][reglas114], [ServicioMovimientosCofre.java:105][mov105], [PuntosPorAporte.java:20][calculo20], [V9__datos_semilla.sql:33][v9], [OyentesPuntos.java:31][oyente31].

**Recomendación y prueba.** Añadir una comprobación determinista para cada consulta. Una prueba focalizada del adaptador puede verificar el criterio de orden de la sentencia entregada a `JdbcClient` sin fijar el texto completo ni depender del plan de PostgreSQL. Ejecutar la base y quitar el `ORDER BY` de cada consulta por separado para verificar que su caso falla. Cubrir el saldo resultante con dos reglas del mismo usuario y racha ×1,25 para hacer explícito el efecto de negocio.

### H-02 · Concatenaciones estáticas preexistentes

`recompensas` y `recompensaParaActualizar` ensamblan `SQL_RECOMPENSA` y un sufijo literal, igual que en `HEAD`. El valor `:id` se enlaza como parámetro y se conserva `FOR UPDATE OF r`. La exclusión de constante más literal de la regla tiene un caso explícito en `.semgrep/tests/ahorra.java:158`. El diff y el log de Semgrep corroboran la distinción entre las tres construcciones objetivo y estas dos expresiones estáticas. Conservar ese caso de Semgrep como control de la excepción.

## Lo que está bien

- **Cofre.** Mismo `SELECT`, `JOIN`, mapeo, filtros de regla y meta activas, filtros por usuario o tipo, valor `:v` enlazado y orden ascendente. Las lecturas reescritas tienen el mismo alcance de bloqueo que en `HEAD`. Los `FOR UPDATE` de meta y racha siguen en su sitio. [PersistenciaCofreJdbc.java:61][cofre61], [PersistenciaCofreJdbc.java:203][cofre203], [PersistenciaCofreJdbc.java:249][cofre249].
- **Puntos.** Para usuario, banco y comercio, se mantienen el tipo y la columna de dueño correspondientes, los parámetros `:t`, `:f`, `:d`, el `ON CONFLICT DO NOTHING` y la lectura `single()`. El arco y los índices únicos parciales preservan el alta idempotente. Los tres sitios de U-10 usan sentencias literales completas y carecen de `nosemgrep`. [PersistenciaPuntosJdbc.java:37][puntos37], [PersistenciaPuntosJdbc.java:62][puntos62], [V7__puntos.sql:41][v7arco].
- **R-10 y R-21.** El diff de producción se limita a leer reglas y dar de alta cuentas del catálogo. Siguen vigentes los inserts del ledger, la unicidad de `clave_origen`, los triggers de inmutabilidad, la validación de partida doble en dominio y el trigger diferido que exige al menos dos asientos y débitos iguales a créditos. [PersistenciaCofreJdbc.java:83][cofre83], [PersistenciaPuntosJdbc.java:78][puntos78], [V6__cofre_protector.sql:72][v6], [V7__puntos.sql:57][v7clave], [V7__puntos.sql:70][v7ledger], [V7__puntos.sql:95][v7doble], [TransaccionPuntos.java:21][tx21].

## Condiciones para aprobar

Cerrar H-01 con evidencia de una base verde y una prueba que falle al retirar el orden de cada consulta, o con una justificación del riesgo aceptada por escrito por el usuario conforme a AGENTS.md §4. H-02 es informativo.

[test67]: ../../backend/src/test/java/ve/impulsatech/ahorramas/PersistenciaSqlLiteralIntegracionTest.java#L67
[test73]: ../../backend/src/test/java/ve/impulsatech/ahorramas/PersistenciaSqlLiteralIntegracionTest.java#L73
[test75]: ../../backend/src/test/java/ve/impulsatech/ahorramas/PersistenciaSqlLiteralIntegracionTest.java#L75
[test102]: ../../backend/src/test/java/ve/impulsatech/ahorramas/PersistenciaSqlLiteralIntegracionTest.java#L102
[cofre61]: ../../backend/src/main/java/ve/impulsatech/ahorramas/cofre/adaptador/salida/persistencia/PersistenciaCofreJdbc.java#L61
[cofre83]: ../../backend/src/main/java/ve/impulsatech/ahorramas/cofre/adaptador/salida/persistencia/PersistenciaCofreJdbc.java#L83
[cofre203]: ../../backend/src/main/java/ve/impulsatech/ahorramas/cofre/adaptador/salida/persistencia/PersistenciaCofreJdbc.java#L203
[cofre207]: ../../backend/src/main/java/ve/impulsatech/ahorramas/cofre/adaptador/salida/persistencia/PersistenciaCofreJdbc.java#L207
[cofre213]: ../../backend/src/main/java/ve/impulsatech/ahorramas/cofre/adaptador/salida/persistencia/PersistenciaCofreJdbc.java#L213
[cofre249]: ../../backend/src/main/java/ve/impulsatech/ahorramas/cofre/adaptador/salida/persistencia/PersistenciaCofreJdbc.java#L249
[puntos37]: ../../backend/src/main/java/ve/impulsatech/ahorramas/puntos/adaptador/salida/persistencia/PersistenciaPuntosJdbc.java#L37
[puntos62]: ../../backend/src/main/java/ve/impulsatech/ahorramas/puntos/adaptador/salida/persistencia/PersistenciaPuntosJdbc.java#L62
[puntos78]: ../../backend/src/main/java/ve/impulsatech/ahorramas/puntos/adaptador/salida/persistencia/PersistenciaPuntosJdbc.java#L78
[puntos153]: ../../backend/src/main/java/ve/impulsatech/ahorramas/puntos/adaptador/salida/persistencia/PersistenciaPuntosJdbc.java#L153
[puntos158]: ../../backend/src/main/java/ve/impulsatech/ahorramas/puntos/adaptador/salida/persistencia/PersistenciaPuntosJdbc.java#L158
[mov97]: ../../backend/src/main/java/ve/impulsatech/ahorramas/cofre/aplicacion/ServicioMovimientosCofre.java#L97
[mov105]: ../../backend/src/main/java/ve/impulsatech/ahorramas/cofre/aplicacion/ServicioMovimientosCofre.java#L105
[reglas96]: ../../backend/src/main/java/ve/impulsatech/ahorramas/cofre/aplicacion/ServicioReglas.java#L96
[reglas114]: ../../backend/src/main/java/ve/impulsatech/ahorramas/cofre/aplicacion/ServicioReglas.java#L114
[calculo20]: ../../backend/src/main/java/ve/impulsatech/ahorramas/cofre/dominio/PuntosPorAporte.java#L20
[oyente31]: ../../backend/src/main/java/ve/impulsatech/ahorramas/puntos/adaptador/entrada/eventos/OyentesPuntos.java#L31
[tx21]: ../../backend/src/main/java/ve/impulsatech/ahorramas/puntos/dominio/TransaccionPuntos.java#L21
[v6]: ../../backend/src/main/resources/db/migration/V6__cofre_protector.sql#L72
[v7arco]: ../../backend/src/main/resources/db/migration/V7__puntos.sql#L41
[v7clave]: ../../backend/src/main/resources/db/migration/V7__puntos.sql#L57
[v7ledger]: ../../backend/src/main/resources/db/migration/V7__puntos.sql#L70
[v7doble]: ../../backend/src/main/resources/db/migration/V7__puntos.sql#L95
[v9]: ../../backend/src/main/resources/db/migration/V9__datos_semilla.sql#L33

## Ronda 3

**2026-11-27 · `APROBADO CON OBSERVACIONES` · H-01 (MEDIO) cerrado.** El texto anterior registra el veredicto y la evidencia de la ronda previa. H-02 sigue como observación informativa. Confianza alta en la equivalencia de ambos adaptadores y en la guarda. Confianza reducida en la reproducción independiente de la integración con PostgreSQL.

**Alcance y contexto leído.** E-4 (U-10), en `snap-sql-r3-codex`. Revisé `AGENTS.md`, `CLAUDE.md`, `README.md`, `PRODUCT.md`, `DESIGN.md`, `docs/arquitectura.md` (R-11, R-13, R-21 y R-22), ambos contratos, CP-ISO-08 del plan de certificación, el plan general R5, las decisiones U-10 y U-22, [el cierre §7](2026-11-26-s3-sql-cierre.md#73--corrección-e-4-para-el-carpintero-a-solo-pruebas-sin-tocar-producción) y [la entrega de Ronda 3](2026-11-26-s3-sql-cambios.md#ronda-3-e-4-carpintero-a-2026-11-27). Contrasté el diff de la prueba, los adaptadores, la ejecución de reglas y aportes, el oyente de puntos, el soporte de integración y las migraciones V6 y V9 con los logs de entrega.

| Verificación | Resultado |
|---|---|
| `Get-FileHash -Algorithm SHA256` y `git diff --no-index --stat -- <prueba anterior> <prueba E-4>` | Los adaptadores son idénticos al snapshot anterior y al respaldo de Ronda 2. SHA-256 de Cofre `7b84f89fd92e66484333a1daa1c0b45606c8a0f22caa974ee33f7204c0867fba` y de Puntos `4c30e401625b71eed33658e3d2dbe085cbc8eabde64315adea6373a458c37a46`. Las dos consultas de Cofre conservan el sufijo `ORDER BY r.id_regla` y se usan directamente en `jdbc.sql` ([Cofre:203][cofre203]). La prueba agrega 103 líneas y coincide byte a byte con la del árbol principal. |
| `jshell --no-startup -` con `JavaCompiler` (`--release 21 -proc:none -classpath <JAR de Maven>`) y salida de clases en memoria | Verificación independiente. Compilaron 191 fuentes y 474 clases por variante. Invoqué directamente `lasDosConsultasDeReglasTerminanEnOrderByIdRegla`. La base pasó. F1 falló en `SQL_REGLAS_ACTIVAS_DE_USUARIO` y F2 en `SQL_REGLAS_ACTIVAS_POR_TIPO`. Los SHA-256 de las dos mutaciones en memoria coinciden con [el registro de entrega](2026-11-26-s3-evidencias/sql/ronda3-mutantes-resumen.txt). |
| `.mvnw.cmd -B test "-Dtest=PersistenciaSqlLiteralIntegracionTest"` y `.mvnw.cmd -B test` | **NO EJECUTADO** por Codex en Ronda 3. Maven y PostgreSQL embebido requieren escribir archivos fuera del informe, y en la ronda anterior `pg_ctl` falló con `could not create restricted token: error code 87`. Simuladores, Flutter y E2E **NO EJECUTADOS** en esta revisión puntual. |

**Evidencia del Carpintero.** Revisé el script de mutación y los logs originales. La base pasó 6/6 en cada una de tres corridas. F1 falló en la lista por usuario y en su guarda. F2 falló en las listas por tipo y en su guarda, y el caso de negocio observó 15 puntos frente a los 16 esperados en ambas corridas. El mutante doble también falló. El log de la suite coincide con la huella de la entrega y registra 203 casos contabilizados, 0 fallos, 0 errores y 1 omitido (202 ejecutados), con Arquitectura 6/6 y OE4 1/1. [Resumen y archivos de evidencia](2026-11-26-s3-evidencias/sql/ronda3-mutantes-resumen.txt) · [Suite completa](2026-11-26-s3-evidencias/sql/ronda3-backend-mvnw-test-suite-completa.log.txt).

| ID | Severidad | Estado | Evidencia |
|---|---|---|---|
| H-01 | MEDIO | **Cerrado por E-4** | `PersistenciaSqlLiteralIntegracionTest.java:125,127,149-156,165-175,182-188` y controles F1/F2. |
| H-02 | INFO | Vigente | `PersistenciaPuntosJdbc.java:153,158`. Observación de la ronda anterior. |

**H-01 · Motivo del cierre.** La prueba inserta primero el ID mayor con $1,00 y luego el menor con $2,00. Las aserciones sobre las listas pueden detectar el orden inverso si el plan devuelve las filas así. La guarda detecta la eliminación de cada cláusula aunque PostgreSQL devuelva por coincidencia el orden esperado. El cierre quincenal consume la consulta por tipo (`ServicioReglas.java:114`), por lo que el caso de negocio discrimina F2 cuando las filas se invierten. Con racha ×1,25, procesar primero el ID menor da 15 + 1 = 16. Procesar primero el mayor da 13 + 2 = 15. La prueba verifica los créditos de ambos aportes en el ledger, 13 de meta y 3 de racha, y el orden de sus IDs. Se satisface la condición de cierre de H-01. [Prueba de orden](../../backend/src/test/java/ve/impulsatech/ahorramas/PersistenciaSqlLiteralIntegracionTest.java#L122) · [Caso de negocio](../../backend/src/test/java/ve/impulsatech/ahorramas/PersistenciaSqlLiteralIntegracionTest.java#L132) · [Guarda](../../backend/src/test/java/ve/impulsatech/ahorramas/PersistenciaSqlLiteralIntegracionTest.java#L182).
