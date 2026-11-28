# Auditoría externa de R-02 · Texto externo y del titular

**Ahorra+ · 28 de noviembre de 2026 · Veredicto: RECHAZADO**

La entrega cierra el H-02 original de conciliación con `falta_suiche` y depura los campos previstos en las rutas nuevas. Quedan dos bloqueantes del paquete: una meta persistida antes del cambio puede enviar su nombre a un ledger append-only, y la depuración del motivo KYC puede suprimir la alerta de sanciones. La revisión también identifica rutas preexistentes de registro y de logs, además de documentación contractual pendiente.

## Alcance y contexto leído

- Rama `s3-entrega`, HEAD `34a940c`. Revisé `git diff HEAD` de `backend/src` y los archivos Java nuevos, `docs/arquitectura.md` y los dos documentos R8 del 26 de noviembre. Leí los puertos, adaptadores JDBC y HTTP, productores, consumidores, migraciones y tests vecinos. Los cambios de UI y README pertenecen a otro paquete. Para el contexto de producto usé el README de HEAD.
- `AGENTS.md` §§0–5, `CLAUDE.md` §4, `PRODUCT.md`, `DESIGN.md`, `docs/arquitectura.md` §§2, 5, 7 y 8, `docs/contrato-api.md`, `docs/contrato-simuladores.md`, `2026-11-26-s3-proteccion-datos.md` y `2026-11-26-s3-stride-owasp.md`. Consulté los pasajes de seguridad y conciliación del concepto, C4 Contexto, Contenedores y Flujos, OpenAPI y plan de certificación. Para las relaciones y restricciones de datos usé las migraciones versionadas.
- Plan, decisiones R02-01…04 y M-01/M-02, entrega y evidencias del paquete. Del paquete CI, rondas propias 1–3, cierre y cambios de ronda 4. El veredicto de CI se emite por separado.

## Hallazgos

Los paths Java abreviados parten de `backend/src/main/java/ve/impulsatech/ahorramas/`, salvo los tests indicados por nombre.

| ID | Severidad | Estado | Regla y ubicación |
|---|---|---|---|
| H-01 | ALTO | Abierto | R-02, R-10, B2 · `cofre/adaptador/salida/persistencia/PersistenciaCofreJdbc.java:227`, `:344`, `cofre/aplicacion/ServicioMovimientosCofre.java:113`, `:117`, `:153` |
| H-02 | ALTO | Abierto | Control AML-04, CA-02 y RK-2 · `identidad/aplicacion/ServicioKyc.java:83`–`:89`, `backoffice/adaptador/entrada/eventos/OyentesBackoffice.java:40`–`:42`, `backoffice/aplicacion/ServicioBackoffice.java:112`–`:114` |
| H-03 | ALTO | Preexistente, fuera del diff | R-02, API10 y protección de logs · `pagos/aplicacion/ProcesadorPago.java:127`–`:151`, `perfilia/adaptador/salida/externos/RedactorLlmHttp.java:47`–`:53` |
| H-04 | ALTO | Preexistente, fuera del inventario B | R-02, CP-SEG-05 · `identidad/dominio/Usuario.java:41`–`:56`, `identidad/adaptador/salida/persistencia/PersistenciaIdentidadJdbc.java:44`–`:45`, `identidad/aplicacion/ServicioAcceso.java:182`, `:217` |
| H-05 | MEDIO | Abierto | M-01, plan §8, CLAUDE §0.7 y AGENTS §2.C/H · `docs/contrato-api.md:45`, `:80`, `:121`, `:240`, `docs/contrato-simuladores.md:95`, `:142`, `:190` |
| H-06 | MEDIO | Abierto | R-O, R02-03 y cobertura T-08 · `pagos/aplicacion/ServicioPagos.java:161`, `pagos/adaptador/entrada/web/PagosController.java:55`–`:69`, `2026-11-26-s3-stride-owasp.md:280` |

### H-01 · El nombre de una meta anterior al cambio se vuelve a publicar

**Evidencia.** `MetaAhorro.crear` depura en `MetaAhorro.java:35`. JDBC reconstruye las metas existentes con el constructor del record y el valor de la columna `nombre`. Los publicadores pasan `meta.nombre()` directamente. `OyentesPuntos.java:33` y `:47` lo incorporan al concepto visible y `PersistenciaPuntosJdbc.java:80` inserta ese texto en `puntos.transaccion_puntos.descripcion`. `OyentesNotificaciones.java:61` y `:66` lo usan para la meta cumplida y el sello roto. Un aporte posterior al despliegue puede causar una escritura nueva con un texto anterior al despliegue. El caso afecta también a las vistas que proyectan el nombre, como `cofre/aplicacion/ServicioCuotas.java:83`–`:85`.

**Escenario.** En una BD de prueba, hidratar una meta activa como habría quedado guardada en HEAD con un nombre que contiene un PAN público de prueba y hacer un aporte con el código nuevo. JShell confirmó que el constructor usado en la hidratación conserva ese valor. La escritura posterior se verificó por el recorrido del código. T-07 crea su meta por el POST ya endurecido (`TextoExternoSinPanIntegracionTest.java:492`–`:501`).

**Recomendación y prueba.** Depurar la proyección al publicar y al mostrar metas existentes. Definir el manejo de filas mutables anteriores y de publicaciones pendientes con datos históricos, preservando R-10. Añadir un test con una fila de meta creada con la forma anterior y comprobar el valor en los tres eventos, la notificación, la API y el ledger de puntos después de operar la meta.

### H-02 · Depurar el motivo KYC puede eliminar una alerta de sanciones

**Evidencia.** `ServicioKyc` conserva `coincideListaSanciones` en la fila y la auditoría, pero `KycResuelto` lleva el motivo depurado. El oyente lo pasa a backoffice, que solo abre `AML-04-LISTAS` si el motivo contiene `sancion`. La entrega reconoce esta pérdida en RK-2. T-05 prueba el marcador y T-05b prueba el motivo ordinario en escenarios separados.

**Escenario.** El doble de KYC devuelve rechazo, coincidencia en listas y el motivo ordinario de sanciones con un PAN sintético añadido. En JShell, el predicado de backoffice fue verdadero sobre el motivo anterior y falso sobre el marcador que recibirá el oyente. El nivel de riesgo que `ServicioBackoffice` asigna a la alerta es `alto`.

**Recomendación y prueba.** Conservar el indicador estructurado como fuente de la decisión AML. Para mantener la forma del record en esta entrega, obtener el indicador mediante un puerto estable o preservar una clasificación segura derivada del indicador en el valor contractual existente. Una sola prueba debe exigir el marcador en los destinos de texto y una alerta `AML-04-LISTAS` para el mismo resultado. Añadir el control con indicador falso.

### H-03 · Dos rutas de error trasladan texto de terceros a logs

**Evidencia.** `SuicheHttp.java:74` deserializa el estado de la operación desde el suiche sin lista permitida. En `ProcesadorPago.java:151`, un estado desconocido se registra íntegro. La copia a `mensaje_suiche.codigo_respuesta` se recorta a diez caracteres en `pagos/adaptador/salida/persistencia/PersistenciaPagosJdbc.java:165`, lo que protege esa celda del PAN completo. Para el LLM, el guardrail de fidelidad filtra las redacciones recibidas correctamente. En la rama HTTP fallida, `RedactorLlmHttp.java:52` registra `e.getMessage()`. Confirmé en memoria con `RestClient` y `MockRestServiceServer` que el mensaje por defecto de un 500 trae el cuerpo recibido.

**Escenario.** En dobles locales, devolver un estado de operación desconocido con un fixture sintético y un 500 del LLM con el fixture en el cuerpo. El flujo del suiche conserva su manejo de estado desconocido y el LLM usa el respaldo. Ambas ramas registran el valor antes de cualquier guarda de texto.

**Recomendación y prueba.** Usar datos internos en los logs, como ID del pago, categoría de fallo, código HTTP y correlación. Validar por lista permitida el estado del suiche. Agregar pruebas del adaptador y del caso de uso que capturen los logs y exijan ausencia del fixture, con los mismos resultados funcionales.

### H-04 · Los nombres del titular admiten texto con forma de PAN

**Evidencia.** `IdentidadController.java:39` exige nombres obligatorios. `Usuario.nuevo` comprueba que el primer nombre y el apellido existan y luego guarda cadenas recortadas en los extremos. JDBC envía los cuatro campos a la tabla de identidad. `ServicioAcceso` proyecta el primer nombre en la sesión y el perfil. `ServicioKyc.java:79` también lo transmite al proveedor KYC.

**Escenario.** Con datos válidos de prueba, usar un PAN público como primer nombre. JShell confirmó que `Usuario.nuevo` lo acepta y que el record devuelve el valor. Revisé por código la ruta JDBC, las proyecciones HTTP y el envío al proveedor.

**Recomendación y prueba.** Agregar una guarda de ingreso para los cuatro nombres, con una política compatible con nombres legítimos. Probar el registro con un fixture y un control con apóstrofes y guiones. Verificar la tabla, las respuestas y la solicitud de KYC. Es una ruta preexistente, distinta del modelo del dispositivo incluido en B1.

### H-05 · Falta sincronizar la semántica de los contratos

**Evidencia.** Los dos Markdown de contrato quedan fuera del diff. M-01 difiere a Fase E las notas que pide el plan §8. El comportamiento ya cambió, incluido el propósito OTP acotado a 20 caracteres y el nuevo significado de las respuestas de descripción, motivo y nombre. `2026-11-27-r02-texto-externo-cambios.md` §2 R4 registra la tarea pendiente.

**Escenario, recomendación y prueba.** Un consumidor recibe el marcador en un campo que el contrato presenta como texto de negocio. Anotar en ambos contratos los campos afectados, los límites y el marcador truncado de OTP donde corresponda. Conservar tipos, nombres y códigos de error. Contrastar las notas con las respuestas de T-02, T-04, T-05 y T-07.

### H-06 · El código de autorización también sale por HTTP

**Evidencia.** `VistaPago` recibe `p.codigoAutorizacion()` y la exponen POST, GET de detalle y GET de lista. El contrato ya incluye la propiedad en `docs/contrato-api.md:239`. La descripción específica de R-O en STRIDE y el R8 destaca la referencia del suiche en las respuestas. T-08 permite la llave en su celda y revisa el estado de la operación, pero omite comprobar el límite HTTP para ese valor.

**Escenario, recomendación y prueba.** Con el estímulo T-08 de código de autorización sintético, la proyección HTTP mantiene el dato de la fila. Precisar y confirmar el alcance de R02-03 para ese campo en las respuestas del titular. Si el residual acordado cubre solo la fila y el intercambio con el suiche, depurar la proyección manteniendo la forma. Añadir aserciones de POST y GET de detalle y lista. El código crudo sigue siendo necesario para la captura.

## Verificado en código y pruebas

| Ruta | Resultado del recorrido |
|---|---|
| Motivo del suiche (A2) | `SuicheHttp.java:283`–`:295` traduce el 4xx a rechazo. Las ramas de autorización y captura pasan por `ProcesadorPago.java:220` antes de guardar, publicar `PagoEstadoCambiado` y proyectar el motivo a notificaciones, pagos y KPIs. T-02 y T-03 cubren rechazo explícito y captura rechazada con el doble. El 4xx se siguió por código. |
| Conciliación con diferencia (A1, H-02 original) | `ServicioConciliacion.java:92`–`:105` usa la referencia cruda para emparejar. `:123`–`:129` depura la copia del evento, y `ServicioBackoffice.java:84`–`:89` construye el caso con esa copia. La auditoría de diferencias lleva tipo e importe. T-01 exige `falta_suiche`, reverso, marcador en el evento, un caso y una sola columna permitida por valor. |
| Descripción bancaria (A3) | `ServicioSincronizacion.java:94`–`:100`, `:115`–`:117` usa la descripción depurada para la fila y el evento. Notificaciones y GET de movimientos consumen esas copias. La sincronización de una fila anterior usa `ON CONFLICT DO NOTHING`, de modo que el endurecimiento es prospectivo. |
| Motivo y referencia KYC (A4–A5) | `ServicioKyc.java:83`–`:90` guarda ambos valores depurados, publica y devuelve el motivo depurado. `refProveedor` queda en la fila. T-05 verifica fila, evento, notificación y respuesta. La dependencia semántica de AML está en H-02 de este informe. |
| Modelo de dispositivo (B1) | `Dispositivo.java:40`–`:59` depura para registro y login con equipo nuevo. Ambos publican el modelo ya depurado. T-06 comprueba filas, eventos, aviso y el modelo legítimo. |
| Nombre de meta (B2) | La creación depura antes de persistir y T-07 verifica el aporte y el asiento de puntos. Las metas de datos anteriores están cubiertas por H-01 de este informe. |
| Alias de cuenta (B3) | `ServicioConsolidado.java:53`–`:58` acota y depura antes del update. Consolidado y cuentas de origen leen el alias almacenado. T-07 comprueba el marcador y el control legítimo. |
| Revocación y OTP (B4–B5) | `ServicioConsentimientos.java:156`–`:161` y `ServicioAcceso.java:141`–`:151` reutilizan el valor depurado en la fila, la auditoría y el evento. El OTP conserva el máximo de 20 caracteres y la notificación usa el propósito depurado. T-07 cubre ambos. |

**Detector y arquitectura.** Comparé los cuerpos con `git show b36bd99:<ruta>`: 102 líneas de código de `DetectorPan` y 37 de `TextoNoConfiable` coinciden al normalizar el paquete, comentarios, visibilidad pública de `MIN`, `MAX` y `luhn`, y la adición de `MAX_TEXTO_LIBRE`. Las fachadas delegan. `compartido` sigue abierto y el detector depende de `java.util.regex`. El diff carece de cambios en migraciones, records de eventos y forma de contratos.

**Conciliación y R-O.** La referencia cruda sigue en `pago_tdc.referencia_suiche` y en el emparejamiento. `resultado_conciliacion` persiste IDs, línea, tipo y diferencia. `registro_liquidacion` ya tenía su referencia bajo la validación de `SuicheHttp.java:236`–`:250` para el archivo con hash válido. El diff no agrega una escritura de referencia cruda. Las llaves del banco se conservan para las llamadas y la deduplicación. T-01 y T-08 verifican sus destinos de BD. Los tres documentos revisados declaran R-O ampliado y el R8 mantiene C-12/C-13 como residuales, con sus pruebas. H-06 de este informe precisa el destino HTTP adicional.

**Oráculos.** T-01…T-08 combinan estímulos distintos que pasan Luhn, un barrido de forma del outbox, una proyección de dígitos sobre más de 80 columnas y aserciones sobre destinos concretos. Las pruebas gestionan estado global de los dobles en `finally` y comprueban la limpieza de llaves. La proyección detecta el valor en una celda y el conjunto puede agrupar filas con igual columna y valor. El R-O se comprueba en BD. Las rutas de logs, los datos de versión anterior y la combinación sanciones con PAN requieren los controles de los hallazgos.

## Evidencia ejecutada y limitaciones

| Comando | Resultado observado |
|---|---|
| `git diff HEAD` acotado, `git diff --check HEAD` y comparación con `git show b36bd99:<ruta>` | Revisé los archivos modificados y nuevos. El chequeo de whitespace terminó con código 0. Comparación de los cuerpos del detector y del saneador sin diferencias de lógica. |
| `python -I -B -` por entrada estándar, invocando `jshell --no-startup --feedback silent --class-path <clases y JAR locales> -` | Java 21.0.8. Pasaron seis métodos de dominio y falsos positivos. Resultado independiente: 0/53 textos fijos, 0/100.000 por cada uno de cuatro formatos generados. C-13 produjo 20.000/20.000 con dígitos pegados al primer grupo sin marcar y 20.000/20.000 controles con primer grupo intacto detectados. C-12 pasó el control de su residual. |
| Mismo comando, sondas de frontera | 9.325/10.000 cuentas sintéticas de 20 dígitos con prefijo `0102` fueron marcadas, semilla 20261127. Cuando esas cuentas se incluyeron en texto libre se aplicó el marcador. Es una medición propia, compatible con el 92,7 % histórico de R-M. Una llave R-O conserva el valor por su función de protocolo. Confirmé además el diferencial de AML, la aceptación del nombre del titular, la hidratación de meta y el cuerpo de error de Spring, sin tocar BD ni red. |
| Mismo comando, arquitectura | `ApplicationModules.verify()` y cuatro reglas ArchUnit pasaron sobre el bytecode existente de `backend/target/classes`. |

**Evidencia de la mesa leída.** `cd backend && mvnw.cmd -B verify` en Windows y `./mvnw -B verify` en Linux, con orden por defecto e inverso, registran 294 pruebas, 0 fallas, 0 errores y 1 omitida. En las tres, `ArquitecturaTest` pasó 6/6 y `Oe4ConciliacionIntegracionTest` pasó 1/1. Sus aserciones exigen 500 operaciones resueltas, cero duplicados, cero operaciones sin resultado y los estados finales esperados (`:63`–`:90`). `cd mocks/simuladores && mvnw.cmd -B -o verify` registra 31 pruebas verdes. El resumen de mutantes y sus logs registran 10/10 controles sensibles a retirar cada guarda. Los archivos están en `2026-11-27-r02-texto-externo-evidencias/`.

**NO EJECUTADO por Codex.** Maven del núcleo y los simuladores, OE4 con PostgreSQL, los mutantes transaccionales y la generación de documentación de módulos requieren destinos de escritura adicionales. `python scripts/prueba_e2e.py` requiere servicios activos y Flutter está fuera del alcance. GitHub Actions queda pendiente del push. La confianza sobre la ejecución integrada se basa en evidencia de la mesa. Los recorridos y sondas propios sustentan los hallazgos.

## Condiciones para aprobar

1. Cerrar H-01 y H-02 con regresiones sobre una meta persistida antes del cambio y un único rechazo KYC con sanciones y texto depurado.
2. Corregir las rutas de H-03 y H-04 o formalizar su tratamiento preexistente con alcance, decisión y evidencia de la mesa. Alinear R-O y T-08 con la política HTTP de H-06.
3. Incorporar las notas semánticas de M-01 en los contratos, presentar el diff de corrección y repetir la suite compartida y los casos afectados.

# Ronda 2

**Ahorra+ · 28 de noviembre de 2026 · Paquete 2026-11-27-r02-texto-externo · Veredicto RECHAZADO**

X-01 y X-02 quedan cerrados en los escenarios que motivaron el rechazo de la ronda 1. X-03 queda abierto por una ruta preexistente del verificador de pagos que puede escribir en el log el valor que R-O reserva a la fila y a los usos autorizados. La precedencia del indicador KYC también difiere del contrato cuando el proveedor devuelve `false`.

## Alcance y contexto leído

Rama `s3-entrega`, HEAD `34a940c`. Revisé el diff de `backend/src`, los Java nuevos y los cambios de arquitectura, contratos, protección de datos y STRIDE del paquete. Leí `AGENTS.md` §§0–5, `CLAUDE.md` §4, `README.md`, `PRODUCT.md`, `DESIGN.md`, `docs/arquitectura.md` (R-02, R-10, R-19, R-23 y R-O), ambos contratos, el plan, las decisiones, el informe propio de ronda 1, el cierre del Líder (X-01…X-04, E-1…E-9 y §5), `-cambios.md` §9 y evidencias `*-r2*`. Consulté los pasajes pertinentes de concepto, C4 Flujos, OpenAPI y plan de certificación. Para los datos usé las migraciones y los adaptadores JDBC. El E-R de Lucid y el resto de `Documentos/` quedan fuera del alcance de este diff. Conservé la independencia respecto del informe de Auditor-Claude. Excluí el paquete móvil y mantuve fuera de la auditoría `backend/data`.

## Hallazgos

Las rutas Java de producción son relativas a `backend/src/main/java/ve/impulsatech/ahorramas/`.

| ID | Severidad | Regla y evidencia | Resultado |
|---|---|---|---|
| H-R2-01 | ALTO, preexistente | R-02, R-O y E-3 · `pagos/aplicacion/ServicioConciliacion.java:259`, `:269` | El verificador conserva el `Detail` de PostgreSQL en los WARN (RK-R2-5). |
| H-R2-02 | MEDIO | AML-04, E-2 y `docs/contrato-simuladores.md:210` · `backoffice/aplicacion/ServicioBackoffice.java:117`–`:119` | Un rechazo con indicador explícito `false` puede crear una alerta de nivel alto. |
| H-R2-03 | MEDIO, preexistente | R-02 y R-10 · `pagos/aplicacion/ProcesadorPago.java:129`, `pagos/adaptador/salida/persistencia/PersistenciaPagosJdbc.java:160`–`:165` | Un estado desconocido queda crudo y truncado en un registro inmutable (RK-R2-1). |
| H-R2-04 | BAJO | Contrato de registro · `identidad/dominio/Usuario.java:44`–`:53`, `:106`–`:114`, `docs/contrato-api.md:54`–`:57` | Un nombre de más de 60 caracteres se acepta recortado (RK-R2-2). |
| H-R2-05 | BAJO | M-01 y AGENTS §2.C · `docs/contrato-api.md:36`–`:39`, `:54`–`:57`, `docs/contrato-simuladores.md:208`–`:209` | Las notas confunden el alcance del detector y los destinos de los campos de identidad. |

### H-R2-01 · El worker todavía registra datos de la fila

**Evidencia y escenario.** El verificador registra `e.getMessage()` al fallar la consulta de estado o la recuperación de un autorizado huérfano. Ambas ramas llegan a `ProcesadorPago.java:140`, `:149` o `:111` y finalmente a `:189`, que actualiza la referencia cruda mediante `PersistenciaPagosJdbc.java:134`–`:138`. Si en esa operación hay una colisión de `referencia_suiche` (`V4__pagos.sql:59`, `UNIQUE`), PostgreSQL puede incluir el valor íntegro en `Detail`. Confirmé en memoria con PgJDBC y Spring JDBC que una `DuplicateKeyException` traducida conserva el valor del `Detail` en `getMessage()`. El manejador HTTP corregido en E-3 queda fuera de este recorrido del worker. Una llave R-O con forma de PAN cabe entera en la columna y puede salir entera al log.

**Recomendación y test.** Registrar ID del pago, etapa y SQLState o clase de error mediante un diagnóstico seguro. Probar los dos `catch` con un fallo de integridad que incluya una referencia sintética en `Detail`, y exigir que el log conserve la correlación y omita el valor. El test actual del manejador HTTP debe seguir en verde. El ajuste pertenece al manejo de errores del verificador y puede conservar intactos el emparejamiento, las transiciones y OE4.

### H-R2-02 · El motivo todavía puede sobreescribir un negativo explícito

**Evidencia y escenario.** `ServicioBackoffice` aplica `TRUE || motivo contiene sancion`, tal como se implementó en el cierre E-2. El contrato de simuladores, la tabla de eventos y el comentario del método describen el motivo como respaldo para el indicador ausente. Confirmé con el servicio real y un repositorio en memoria que `false` con «Sin coincidencia en listas de sanciones» crea `AML-04-LISTAS`. En un resultado rechazado el oyente sí invoca el servicio. T-05c usa un motivo de control sin esa palabra. La alerta usa una clave única por usuario (`PersistenciaBackofficeJdbc.java:71`–`:76`), por lo que una alerta espuria ocupa la misma clave de un positivo posterior.

**Recomendación y test.** Hacer que `true` y `false` decidan y que `null` recurra al motivo histórico, o conciliar expresamente con cumplimiento la política de contradicciones y ajustar el contrato y las pruebas. Cubrir `true` con motivo depurado, el JSON viejo sin campo y `false` con un motivo que menciona sanciones.

### H-R2-03 · El límite de 10 caracteres conserva texto externo

**Evidencia y escenario.** La consulta registra `op.estado()` antes del `switch`. JDBC conserva hasta los primeros diez caracteres y el trigger de `V4__pagos.sql:94` impide modificarlos. Diez caracteres quedan por debajo del mínimo de trece del detector. Pueden conservar un fragmento de un dato o caracteres de control. R-O protege llaves de protocolo y este campo es evidencia de diagnóstico. T-10 exige el límite y la ausencia del PAN completo. Esa prueba pasa aunque se guarde el prefijo.

**Recomendación y test.** Guardar el valor si pertenece al conjunto de estados conocidos y una etiqueta interna fija para un estado desconocido. Revisar también los `codigoRespuesta` de autorización, captura y reverso que usan la misma columna. Ampliar T-10 para exigir la etiqueta y la ausencia del fragmento, con un control de estados conocidos y pago aún `EN_VERIFICACION`.

### H-R2-04 · Registro de nombres largos

**Evidencia y escenario.** Con los demás datos válidos, un nombre ASCII de 61 caracteres antes llegaba a `VARCHAR(60)` (`V2__identidad.sql:12`–`:15`) y el manejador traducía la infracción a `409 CONFLICTO`. Ahora se registra con `201` y el nombre queda recortado. El contrato lo declara y U-7 fija el recorte en dominio. En los nombres que llegan al proveedor KYC se pierde el sufijo de forma silenciosa.

**Recomendación y test.** Fijar el comportamiento decidido en un test HTTP de 60 y 61 caracteres para registro y verificar el nombre guardado y la proyección al proveedor. Mantener explícito el resultado de la entrada larga en la documentación de registro.

### H-R2-05 · Precisiones de contrato

**Evidencia y escenario.** El contrato API dice «cualquier separador», aunque `DetectorPan.java:33`–`:37`, `:72`–`:92` impone separadores y agrupaciones concretos. La nota de registro atribuye los cuatro nombres y el modelo a salidas que tienen una proyección menor (`ServicioAcceso.java:182`, `:216`–`:218`; `ServicioKyc.java:79`). La nota del simulador atribuye `refProveedor` a `KycResuelto`, notificaciones y respuesta, aunque `ServicioKyc.java:84`–`:91` solo lo persiste.

**Recomendación y test.** Remitir a la definición de la heurística del contrato de simuladores y enumerar cada destino de los nombres, el modelo y `refProveedor`. Contrastar la documentación con las aserciones de forma del JSON de T-05 y T-07 y con los DTO HTTP.

## Lo verificado

- **X-01, cerrado.** Ambas hidrataciones de JDBC pasan por el constructor compacto (`PersistenciaCofreJdbc.java:227`, `:344`; `MetaAhorro.java:35`–`:37`). Los publicadores usan el nombre del agregado (`ServicioMovimientosCofre.java:113`, `:117`, `:153`). Un evento anterior republicado todavía puede llevar el nombre histórico. Su asiento pasa por `TransaccionPuntos.transferencia` (`:56`–`:60`) y `PuntosAcreditados` usa `tx.descripcion()` (`ServicioPuntos.java:71`–`:74`). T-09 cubre la fila anterior y T-09b ejercita el consumidor con un evento de forma histórica. La pareja de pruebas cubre ambas guardas. T-09b publica dentro de una transacción de prueba y el camino de arranque se verificó por configuración (`application.yml:25`), sin un reinicio propio. Los avisos de eventos históricos siguen siendo el residual documentado del cierre §5.5.
- **X-02, cerrado para la pérdida original.** El evento conserva el `Boolean` del proveedor y su motivo depurado (`EventosIdentidad.java:19`, `ServicioKyc.java:83`–`:91`, `OyentesBackoffice.java:40`–`:43`). T-05c exige en la misma operación el marcador y una alerta alta. El serializador real de Modulith con Jackson 3 lee como `null` un evento sin el campo y la prueba de compatibilidad lo entrega al oyente. AML-01, AML-02 y AML-03 usan montos, acumulado y frecuencia de pagos (`ReglasAml.java:26`–`:34`). Revisé los consumidores de `KycResuelto` y el uso del motivo en cumplimiento. La prioridad del negativo queda en H-R2-02.
- **E-3, rutas corregidas.** LLM y SMS registran el código HTTP o la clase de error. BCV traduce a texto propio y mantiene el 404 de inflación y el respaldo de tasas. `ProcesadorPago.java:153`–`:155` depura el estado desconocido para el WARN. `ManejadorErrores.java:68`–`:92` elimina el `Detail` en el 409 HTTP. Los tests respectivos, T-02 y T-10 figuran verdes en la evidencia de la mesa. El recorrido del worker queda en H-R2-01. El cuerpo de solicitud del LLM sigue limitado al seudónimo, perfil, rasgos y distribución (`RedactorLlmHttp.java:37`–`:49`, R-23).
- **X-04 y X-06, cerrados en las rutas nuevas.** Se depuran los cuatro nombres al crear un usuario. U-7 y T-07 cubren dominio, persistencia y los campos que cada salida consume. X-08 conserva las filas anteriores. `ServicioPagos.java:164`–`:165` depura `codigoAutorizacion` en la proyección común de POST, GET de detalle y GET de lista. T-08 verifica esas respuestas y una captura exitosa con la llave intacta en su fila. Las notas de E-7/E-8 están incorporadas con las discrepancias de H-R2-02 y H-R2-05. El residual de cuentas de 20 dígitos de E-6 sigue pendiente de aceptación escrita.
- **E-9 y conciliación.** Contra HEAD, coinciden los cuerpos normalizados del detector y el saneador (102 y 37 líneas, respectivamente), con fachadas que delegan. `DetectorPanTest`, `TextoNoConfiableTest`, `Conciliador`, `SuicheHttp`, OE4 y las migraciones carecen de diff contra HEAD. `SinPanIntegracionTest` tiene el diff anterior de CI y `ServicioConciliacion` la depuración de la referencia del evento de ronda 1. Ambos quedan fuera del diff de ronda 2 según la comparación de la mesa con su foto de ronda 1. El emparejamiento sigue usando la referencia de protocolo y la última migración sigue siendo V12. OE4 conserva sus aserciones de 500 operaciones, cero duplicados y los resultados esperados.

## Evidencia ejecutada y NO EJECUTADO

| Comando | Resultado |
|---|---|
| `git -c core.safecrlf=false diff --check HEAD -- backend docs/arquitectura.md docs/contrato-api.md docs/contrato-simuladores.md` | Código 0. |
| `git diff HEAD --numstat` por rutas y `git ls-files -o --exclude-standard -- backend` | Inventario de cambios y archivos nuevos. Sin migraciones cambiadas o nuevas. |
| `python -X utf8 -I -B -` por entrada estándar | Cuerpos del detector y del saneador iguales a HEAD tras normalizar el traslado, comentarios, visibilidad y la constante añadida. |
| `jshell --no-startup --feedback silent --class-path <clases compiladas y JAR locales> -` | Seis métodos de dominio pasaron sobre el bytecode existente. Confirmé la lectura del indicador ausente con el serializador de Modulith, cuatro escenarios de AML con repositorio en memoria y la conservación de `Detail` por Spring JDBC. |

**Evidencia de la mesa leída.** `cd backend && mvnw.cmd -B verify` en Windows y `cd backend && ./mvnw -B verify` en Linux, también con `-Dsurefire.runOrder=reversealphabetical`: los tres logs registran 310 pruebas, 0 fallas, 0 errores y 1 omitida, con `BUILD SUCCESS`. `ArquitecturaTest` 6/6, OE4 1/1 y `SinPanIntegracionTest` 21/21. `cd mocks/simuladores && mvnw.cmd -B -o verify`: 31 pruebas, 0 fallas, 0 errores y 0 omitidas. Evidencia en `-evidencias/windows-verify-r2.txt`, `linux-verify-r2.txt`, `linux-reverso-r2.txt`, `simuladores-verify-r2.txt`, `criterios-estaticos-r2.txt` y `mutantes-r2/resumen.txt`.

**NO EJECUTADO por Codex.** Maven del núcleo y simuladores, integración PostgreSQL, OE4 y mutantes. Las corridas generan archivos de compilación, reportes, objetos KYC y datos de BD fuera del único archivo autorizado. `python scripts/prueba_e2e.py` requiere servicios activos y `flutter analyze` y `flutter test` quedan fuera de alcance por el paquete móvil en edición. La confianza en integración y OE4 es menor que con una corrida propia. Las conclusiones sobre los hallazgos se apoyan en el código y las comprobaciones indicadas.

## Condiciones para aprobar

Cerrar H-R2-01 y demostrar la ausencia de datos de fila en los dos logs. Resolver la precedencia de AML-04 de H-R2-02 y la persistencia de texto en el ledger de H-R2-03, o presentar una justificación aceptada para los MEDIO. Repetir las pruebas afectadas y OE4 en la siguiente entrega.


# Ronda 3

**Ahorra+ · 28 de noviembre de 2026 · APROBADO CON OBSERVACIONES**

## Alcance y contexto leído

Ronda 3 de `2026-11-27-r02-texto-externo`, rama `s3-entrega`, HEAD `34a940c`, sobre los cambios sin commit. Revisé H-R2-01, H-R2-02, H-R2-03, H-R2-05 y la decisión M-04 sobre H-R2-04.

- `AGENTS.md` (§§0–6), `CLAUDE.md` (§4), `README.md`, `PRODUCT.md` y `DESIGN.md`.
- `docs/arquitectura.md`, `docs/contrato-api.md`, `docs/contrato-simuladores.md`, las filas T-14 y T-27 de R8 en `2026-11-26-s3-stride-owasp.md` y el criterio OE4 de `Documentos/Ahorra+ - Plan de certificacion.docx`.
- Plan del paquete, decisiones M-03 y M-04, rondas 1 y 2 de este informe, entrega §10 y evidencias de ronda 3. Abrí los archivos actuales del diff, sus productores, consumidores y adaptadores vecinos, V4 y las pruebas citadas. La comparación entre rondas usa el diff y el cotejo publicados por la mesa contra su foto de ronda 2. Cotejé los bloques del diff con los archivos actuales. Los modelos C4 y E-R quedan fuera de este alcance.

Las rutas Java abreviadas de producción parten de `backend/src/main/java/ve/impulsatech/ahorramas/`. Las pruebas Java parten de `backend/src/test/java/ve/impulsatech/ahorramas/`.

## Lo verificado en código

| Punto | Resultado |
|---|---|
| **H-R2-01 · Cerrado** | El diff de ronda 3 de `pagos/aplicacion/ServicioConciliacion.java:259–263` y `:273–276` reemplaza únicamente los dos WARN y añade sus comentarios. Cada aviso conserva el ID del pago y registra la clase de la excepción o el código y texto propio depurado de `ErrorNegocio`. El emparejamiento (`:95–105`), las transiciones, el reintento y la recuperación mantienen su lógica. Al revertir esos bloques en memoria, queda frente a HEAD únicamente el cambio anterior del evento de diferencia. `compartido/infraestructura/BaseDatosEmbebidaConfig.java:30–36` y `docker-compose.yml:7–8` fijan `log_error_verbosity=terse`. `docs/arquitectura.md:131` y `:231–237` describen el control y el residual del mensaje primario del servidor. T-11 (`TextoExternoSinPanIntegracionTest.java:975–1053`) cubre la colisión de referencia por ambas ramas, exige los dos WARN correlacionados, comprueba el ajuste efectivo con `SHOW` y verifica los estados y la ausencia de los dígitos en la salida capturada. |
| **H-R2-02 · Cerrado** | `backoffice/aplicacion/ServicioBackoffice.java:119–123` da prioridad a `true` y `false` y consulta el motivo solo para `null`. `backoffice/adaptador/entrada/eventos/OyentesBackoffice.java:40–43` invoca la regla en los rechazos y también en aprobaciones con indicador positivo. La clave `aml:listas:<id>` conserva la deduplicación del INSERT de `PersistenciaBackofficeJdbc.java:71–76`. T-05d exige una alerta alta para KYC aprobado con `true` y cero con `false`. T-05e espera a los oyentes y exige cero para el rechazo con `false` y motivo que menciona sanciones. T-05b ahora fija `true`. T-05c y la deserialización del evento anterior cubren el positivo con motivo depurado y el respaldo histórico. `TextoExternoSinPanIntegracionTest.java:520–540`, `:705–772` y `:781–837`. |
| **H-R2-03 · Cerrado en el alcance de ronda 3** | Autorización, captura, consulta y reverso pasan por `codigoParaMensaje` en `pagos/aplicacion/ProcesadorPago.java:92–93`, `:115–116`, `:137` y `:176–177`. El auxiliar usa `paraEvidencia(codigo, 10)` (`:35–40`, `:167–170`), que también verifica el texto original completo (`compartido/dominio/TextoNoConfiable.java:39–45`). La consulta sigue decidiendo con `op.estado()` (`:138`). El adaptador hace INSERT y V4 conserva el trigger contra UPDATE/DELETE (`PersistenciaPagosJdbc.java:160–165`, `V4__pagos.sql:84–95`, R-10). Sin cambios ni altas en migraciones. T-10 exige el marcador acotado en la fila y el unitario conserva los códigos conocidos y `null`. R8/T-27 declara que el texto que queda fuera de la heurística puede conservar hasta 10 caracteres depurados. La lista de estados queda como mejora de la Sesión 4. `TextoExternoSinPanIntegracionTest.java:934–956`, `ProcesadorPagoCodigoMensajeTest.java:17–32`, `2026-11-26-s3-stride-owasp.md:130`. |
| **H-R2-05 y M-04 · Verificados con las precisiones de abajo** | Los dos contratos describen la precedencia de AML-04. La API remite a la heurística del simulador. `refProveedor` va a `identidad.verificacion_kyc` y el motivo depurado se publica y devuelve. Los cuatro campos de nombre se guardan. El primer nombre y el primer apellido se proyectan a sesión, `/me` y la solicitud KYC. El modelo se guarda y se publica en `DispositivoRegistrado`. M-04 conserva el `201` con recorte a 60 en el registro, cubierto por T-12 con entradas de 60 y 61 caracteres. `docs/contrato-api.md:35–41`, `:54–61`, `:98–101`, `docs/contrato-simuladores.md:208–213`, `identidad/aplicacion/ServicioAcceso.java:89–93`, `:182`, `:216–218`, `identidad/aplicacion/ServicioKyc.java:79–91`, `TextoExternoSinPanIntegracionTest.java:1064–1080`. |

**Invariantes.** `DetectorPan` y `TextoNoConfiable` (kernel y fachadas) y `SinPanIntegracionTest` quedan fuera del diff de ronda 3. La mesa reporta igualdad byte a byte con su foto de ronda 2 (`criterios-estaticos-r3.txt:6–17`). `Conciliador`, `SuicheHttp` y OE4 también carecen de diff contra HEAD. OE4 conserva sus aserciones de 500 pagos, cero duplicados y resultados finales (300 conciliados, 100 rechazados y 100 reversados), con 100 diferencias resueltas. `Oe4ConciliacionIntegracionTest.java:25–31`, `:59–65`, `:79–100`.

## Hallazgos

| ID | Severidad | Regla | Evidencia y escenario | Recomendación y prueba sugerida |
|---|---|---|---|---|
| H-R3-01 | **BAJO** | R-02, M-04, AGENTS §2.C/H | `docs/arquitectura.md:131` presenta los cuatro nombres como enviados a KYC. `docs/contrato-api.md:59–61` vuelve a generalizar las salidas al describir el recorte. Un registro con los cuatro campos deja los secundarios en la fila. La solicitud KYC recibe los primarios y el adaptador los convierte a mayúsculas en el JSON HTTP. T-12 observa la solicitud en el puerto, antes de esa conversión. `ServicioKyc.java:79`, `ServicioAcceso.java:182`, `:216–218`, `identidad/adaptador/salida/externos/AdaptadoresExternosIdentidad.java:37–43`. | Precisar las proyecciones del recorte y la normalización del adaptador. Como control, complementar T-12 con cuatro valores distintos y verificar qué campos salen en el JSON del adaptador. |
| H-R3-02 | **BAJO** | R-02, AGENTS §2.H | La fila T-14 de R8 conserva como pendiente la fuga del log de integridad HTTP y en la misma fila da por aplicada la corrección (`2026-11-26-s3-stride-owasp.md:147`, `compartido/web/ManejadorErrores.java:68–92`). Además, `docs/arquitectura.md:131` describe el reenvío del log embebido sin precisar plataforma. T-11 espera las sentencias del servidor en Windows y comprueba el ajuste con `SHOW` en ambas plataformas (`TextoExternoSinPanIntegracionTest.java:1021–1033`). | Marcar el párrafo de T-14 como histórico y precisar el alcance de la captura embebida con Windows y Linux. Mantener como regresión T-11 y la prueba del manejador HTTP. |
| H-R3-03 | **BAJO** | M-03, AGENTS §2.G | El comentario de T-05b atribuye la alerta al texto (`TextoExternoSinPanIntegracionTest.java:536`). Ese caso fija `true` en `:523` y el indicador decide en `ServicioBackoffice.java:119–123`. | Actualizar el comentario para describir la conservación del motivo y la alerta causada por el indicador. T-05e y la compatibilidad del evento histórico ya distinguen los dos comportamientos. |

## Evidencia ejecutada

| Comando | Resultado de Codex |
|---|---|
| `git --no-optional-locks -c core.safecrlf=false diff --check HEAD -- backend/src docker-compose.yml docs/arquitectura.md docs/contrato-api.md docs/contrato-simuladores.md "docs/auditorías/2026-11-26-s3-stride-owasp.md"` | Código 0. |
| `git --no-optional-locks status --porcelain --untracked-files=all -- backend/src/main/resources/db/migration` | Sin salida. El inventario termina en `V12__liquidacion_cuarentena.sql`. |
| `git --no-optional-locks diff HEAD --name-only -- ':(glob)backend/src/**/Oe4ConciliacionIntegracionTest.java' ':(glob)backend/src/**/Conciliador.java' ':(glob)backend/src/**/SuicheHttp.java'` | Sin salida. |
| `python -X utf8 -I -B -` por entrada estándar | Cotejo de 21 bloques del diff con los 8 archivos actuales. Reversión en memoria de los bloques de `ServicioConciliacion` y contraste con HEAD. Código 0. |
| `docker compose config --quiet` | Código 0. Validación de la configuración de Compose. |

**Evidencia de la mesa.** `mvnw.cmd -B verify` en Windows, `./mvnw -B verify` en Linux y la repetición Linux con `-Dsurefire.runOrder=reversealphabetical` registran 315 pruebas, 0 fallas, 0 errores y 1 omitida. En las tres constan `ArquitecturaTest` 6/6, OE4 1/1, `SinPanIntegracionTest` 21/21, `TextoExternoSinPanIntegracionTest` 18/18 y el unitario de códigos 1/1. Revisé los tres archivos `windows-verify-r3.txt`, `linux-verify-r3.txt` y `linux-reverso-r3.txt`, el resumen de 9 mutantes rechazados y la sonda de Compose con parámetros ligados en `-evidencias/sonda-compose-r3.txt`.

**NO EJECUTADO por Codex.** `cd backend && mvnw.cmd -B verify`, `cd mocks/simuladores && mvnw.cmd test`, T-11, OE4 y los mutantes en ejecución propia. Maven genera artefactos y las pruebas de integración escriben datos temporales y objetos KYC fuera del archivo autorizado. `flutter analyze` y `flutter test` quedan fuera del alcance. `python scripts/prueba_e2e.py` y el arranque de Compose requieren servicios y escrituras fuera del alcance. La confianza en el comportamiento bajo ejecución es menor que con una corrida propia y se apoya en la evidencia de la mesa.

## Condiciones para aprobar

La ronda queda **APROBADA CON OBSERVACIONES**. Se verificaron las correcciones de conciliación, AML-04 y depuración previa al ledger. Quedan tres precisiones de documentación y comentarios de severidad BAJO.
