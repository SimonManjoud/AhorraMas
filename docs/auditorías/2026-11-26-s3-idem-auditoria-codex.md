# Ahorra+ · Auditoría externa de idempotencia y liquidación

**Fecha** 2026-11-27 · **Veredicto** APROBADO CON OBSERVACIONES · **H-06 cerrado para el contrato U-31.**

La API y la liquidación comparten la gramática del identificador. Un UUID admitido al crear un pago ya puede superar la validación de la misma referencia en la liquidación aunque la heurística de PAN lo marque. La confianza es reducida para los efectos en PostgreSQL y la ejecución Flutter. En esas capas contrasté el código y los registros de ejecución archivados.

## Alcance y contexto leído

- `AGENTS.md`, `CLAUDE.md` §4.4, §6 y §7, `README.md`, `PRODUCT.md`, `DESIGN.md`, `docs/arquitectura.md` §5, `docs/contrato-api.md` y `docs/contrato-simuladores.md`.
- Documento de concepto (pago de TDC y OE4), C4 de contexto, contenedores y flujos (F2), especificación OpenAPI y plan de certificación (pago, step-up, idempotencia y OE4) en `Documentos/`.
- `2026-11-26-s3-plan.md`, `2026-11-26-s3-decisiones.md:100,106,124-152`, `2026-11-26-s3-seg-auditoria-codex.md:209,216`, `2026-11-26-s3-idem-cambios.md` incluidas las dos rondas, `2026-11-26-s3-idem-cierre.md` y el registro R8 en `2026-11-26-s3-stride-owasp.md:269`.
- Diff y vecinos del núcleo (controlador, dominio, servicios, adaptador Suiche, JDBC, V4 y pruebas), simuladores (Suiche y KYC), Flutter (generador, transporte, FakeApi y pruebas) y `scripts/prueba_e2e.py`. El alcance del paquete se deriva de U-31, R4-05 y E-1/U-34, junto con el plan general de S3.

Las referencias Java abreviadas identifican clases únicas en el repositorio. La evidencia archivada se encuentra en `docs/auditorías/2026-11-26-s3-evidencias/`.

## Evidencia ejecutada

| Comando y origen | Resultado |
|---|---|
| En `backend` del snapshot, `mvnw.cmd -B -o "-Dtest=ArquitecturaTest,*DominioTest,TasaBcvTest,ClaveIdempotenciaTest,DetectorPanTest,TextoNoConfiableTest,SuicheHttpLiquidacionTest,SuicheHttpBeneficiarioTest,ConfiguracionSeguraTest,CorsOrigenesTest,CalculadoraKpisTest,PayloadLlmSeudonimizadoTest,VerificadorExplicacionTest,ServicioAsistenteDecisionTest,ServicioTarjetasSinDatosRemotosEnLogTest,TextoBonoRachaTest" test` | **Exit 0**. 162 pruebas, 0 fallos, 0 errores, 0 omitidas. Incluye `ClaveIdempotenciaTest` 3/3, `SuicheHttpLiquidacionTest` 27/27 y `ArquitecturaTest` 6/6. |
| En `mocks/simuladores` del snapshot, `mvnw.cmd -B -o test` | **Exit 0**, 31 pruebas, 0 fallos, 0 errores, 0 omitidas. |
| PostgreSQL, `PagosTdcIntegracionTest`, `SuicheHttpConciliacionIntegracionTest`, OE4 y mutantes Java | **NO EJECUTADO**. El intento inicial de la selección Java incluyó también `EmisorTarjetasHttpSinPanTest`, que requiere PostgreSQL. Quedó en 164 pruebas reportadas y 2 errores de contexto por `Gave up waiting for server to start after 10000ms` y `Connection refused`. La selección sin esa clase pasó como consta arriba. |
| En el snapshot de Flutter, `flutter analyze --no-pub` y `flutter pub get --offline`, con reintento directo mediante `dart.exe flutter_tools.snapshot pub get --offline` y `dart.exe flutter_tools.snapshot test --no-pub test/data/idempotencia_test.dart test/fake/fake_api_test.dart` | Análisis y pruebas **NO EJECUTADOS**. Los lanzadores de Flutter se quedaron sin salida. La invocación directa falló al arrancar, con exit 1, `CreateFile failed 5 (Acceso denegado)` al invocar Git. |
| `docker version --format '{{.Server.Version}}'` y `python scripts/prueba_e2e.py` | Docker **exit 1**, acceso denegado al motor. E2E **NO EJECUTADO** por falta de servicios aislados utilizables. La ejecución de Codex fue en el snapshot indicado, sin usar 8080, 8090 ni `backend/data`. |

**Evidencia archivada contrastada.** `h17/h17-backend-mvnw-test-suite-completa.log.txt:669-674,693-704,959-962` registra 2/2 en `SuicheHttpConciliacionIntegracionTest`, 9/9 en `PagosTdcIntegracionTest` y el éxito de la suite. `h17/h17-flutter-test.log.txt:100` registra 67 pruebas aprobadas. `h17/h17-e2e-prueba_e2e.log.txt:38,50-54` registra el 400 de U-31 y «3 conciliados · 0 diferencias · procesado». Los cuatro fallos esperados de mutación y su restauración por SHA-256 se registran en `idem/idem-e1-mutantes-resumen.txt:1-17` y los logs individuales `idem/idem-e1-mutante-M-AC{1,2,4,6}.log.txt`.

## Hallazgos

| ID | Severidad | Regla | Estado |
|---|---|---|---|
| H-06 | ALTO original | R-19 / U-31 | Cerrado en el flujo U-31. |
| H-01 | BAJO | R-02 / AC-05 | Residual de PAN en UUID numérico, aceptado en R8 para la simulación. |
| H-02 | BAJO | Paridad del contrato / AC-04 | Precedencia de error distinta en FakeApi para cabecera en blanco sin step-up. Documentada. |
| H-03 | INFO | R-15 / R-19 | Corte explícito del contrato para datos previos con claves opacas y desfase en el OpenAPI histórico. |

### H-06 · Validación coherente desde el pago hasta la liquidación

- `ClaveIdempotencia.java:24-47` hace coincidencia completa del patrón ASCII hexadecimal en minúsculas `8-4-4-4-12`, para cualquier versión. El método de cabecera recorta los extremos con `trim()`. Ausencia o blanco dan `IDEMPOTENCY_KEY_REQUERIDA`. Una clave presente con texto opaco, mayúsculas, envoltorio, PAN contiguo o agrupado convencional da `IDEMPOTENCY_KEY_INVALIDA` sin eco de su valor. Lo ejecuté en `ClaveIdempotenciaTest.java:25-78`.
- `PagosController.java:53-59` exige `pin_otp` antes del servicio. `ServicioPagos.java:78-115` valida antes de buscar por clave y antes de escritura, auditoría, publicación o llamada al suiche. `ManejadorErrores.java:30-43,51-55` convierte la validación de negocio en 400. La prueba HTTP de `PagosTdcIntegracionTest.java:88-120` comprueba el estado, código, ausencia de eco y de efectos, con control positivo 201/200. La revisión del orden de ejecución es propia y la comprobación HTTP se apoya en el registro archivado.
- Con hash válido, `SuicheHttp.java:145-206,236-256` acepta `referencia` ausente o UUID canónico exacto, sin invocar `DetectorPan` para ese campo. Invoca el detector sobre `referenciaSuiche` (E-15). El error de estructura sale como `SERVICIO_EXTERNO` (502) antes del primer registro del archivo en `ServicioConciliacion.java:67-86`. La cuarentena de hash inválido sigue su camino propio. Ejecuté los casos de adaptador de `SuicheHttpLiquidacionTest.java:389-443`, incluido el UUID que el detector marca, la sustitución por otra forma inválida y la guarda de `referenciaSuiche`. La prueba con adaptador y BD en `SuicheHttpConciliacionIntegracionTest.java:135-167` añade el control de cero fila y cero reverso para 502, seguido del caso conciliado.
- R-15 mantiene el reintento del titular con 200 y el mismo pago, el 409 si el dueño es otro, y el arbitraje de carreras con `UNIQUE` y `ON CONFLICT DO NOTHING`. La rama perdedora vuelve a aplicar el control de dueño. Tras timeout, la consulta usa la clave original. Evidencia en `ServicioPagos.java:80-83,94-122`, `PersistenciaPagosJdbc.java:86-96`, `V4__pagos.sql:52`, `ProcesadorPago.java:100-127` y `SuicheService.java:170-185`. Conservar los controles de integración de archivo íntegro y reintento durante cambios futuros de cualquiera de los dos contratos.

### H-01 · Un UUID numérico puede transportar un PAN

`ClaveIdempotencia.java:24-31` comprueba la gramática. Un valor canónico solo de dígitos puede contener una secuencia 4-4-4-4 con forma de PAN. El camino de escritura se confirma en `ServicioPagos.java:100-107`, `PersistenciaPagosJdbc.java:86-96,201-209` y `ProcesadorPago.java:69-75`. Una solicitud de pago con sesión y step-up puede introducir el valor en el pago, la auditoría append-only y el intercambio con el suiche. La entrada de liquidación puede conservarlo también con hash válido. La muestra sintética ya declarada está en R8 (`2026-11-26-s3-stride-owasp.md:269`). Los UUID v4 aleatorios del flujo de la app reducen la exposición en el uso normal.

El residual es BAJO para la simulación académica y su tratamiento es el registrado bajo U-31/U-28. La categoría técnica es confidencialidad R-02. Probar con datos sintéticos una redacción con `TextoNoConfiable.paraEvidencia` o la omisión de la clave cruda de `PAGO_PENDIENTE`. `TextoNoConfiable.java:25-36` hereda los límites del detector. Verificar ausencia del valor en la evidencia, igualdad de la clave operativa para el reintento y que una fila válida sin pago asociado todavía pueda producir `falta_ahorra`. El cierre de H-06 cubre la disponibilidad de la liquidación bajo el nuevo contrato.

### H-02 y H-03 · Paridad y corte de compatibilidad

- **H-02.** Una cabecera presente y en blanco sin `pin_otp` da 401 en el núcleo y 400 en FakeApi, por el orden de `PagosController.java:55-58` y `fake_api.dart:1187-1204`. `docs/contrato-api.md:19-22` declara la diferencia, fuera del flujo normal de la app. Para un cambio futuro de paridad, probar el mismo caso en ambos adaptadores y verificar que sus estados y códigos coinciden.
- **H-03.** V4 permite claves opacas hasta 64 caracteres y U-31 valida antes de consultar un pago existente. Un pago legado con una clave opaca pendiente de liquidar podría devolver 400 al reintentar o impedir procesar un archivo posterior con esa clave (502). Escenario derivado de `V4__pagos.sql:52`, `ServicioPagos.java:78-83` y `SuicheHttp.java:236-246`. La evidencia integrada usa BD nueva (`h17/h17-nucleo-e2e1-extracto.log.txt:4-17)). Para una actualización con datos, verificar previamente los pendientes y probar el corte con un pago legado en una BD desechable. La especificación OpenAPI de `Documentos/` todavía dice «1–64 caracteres» en su apartado de cabeceras y esquema del POST. Si se publica como contrato de cliente, sincronizarla con `docs/contrato-api.md:17-24,232-239` y probar mayúsculas, falta de guiones y clave válida.

## Invariantes y pruebas de U-34

| Caso | Qué discrimina |
|---|---|
| AC-01, `PagosTdcIntegracionTest.java:129-160` | B tiene su propio step-up y usa la misma clave de A. Si desaparece la guarda de dueño, B recibe el 200 del reintento de A y falla la aserción de 409. También se comprueban el cuerpo, la fila e historial de A, la ausencia de escritura para B y una sola captura. |
| AC-02, `PagosTdcIntegracionTest.java:171-220` | Dos UUID válidos, sin step-up y con solo PIN, separan la autorización de la gramática. Si el caso de uso corre primero, puede responder 401 igualmente, pero falla el primer conteo de pagos, historial, mensajes y auditoría. El log archivado da `[2, 6, 4, 2]`. El control con OTP demuestra que las consultas y el doble del suiche observan efectos reales. |
| AC-03, `idempotencia_test.dart:206-238` | La prueba crea el pago con OTP y reintenta con la misma clave y solo PIN o token inexistente. Si la devolución por clave se adelanta al step-up, el futuro emite un `Pago` y falla la expectativa de 401. También comprueba saldo, cantidad de pagos y el resultado con OTP. |
| AC-06, `PagosTdcIntegracionTest.java:228-235` | Consulta `information_schema` y exige que la constante y la columna valgan 64. Poner 65 en la constante hace fallar la igualdad y el UUID canónico de 36 caracteres cabe. |

R4-05 queda verificado en código. `PruebaIntegracion.java:48-52` vuelve a sortear el sufijo 666 que rechaza el falso (`SistemasExternosFalsos.java:97`). `prueba_e2e.py:87-92` evita 666 y 000, que el simulador usa para sanciones y prueba de vida (`KycService.java:42-48`).

## Condiciones de cierre

H-06 se cierra para U-31 y E-1 satisface U-34 en el código y en la evidencia archivada. Las observaciones de esta ronda quedan en R8 y en el alcance de una eventual actualización con datos previos. El veredicto del paquete se apoya en la ejecución propia sin BD y conserva la salvedad de integración indicada arriba.
