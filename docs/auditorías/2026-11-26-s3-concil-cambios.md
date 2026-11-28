# 2026-11-26-s3-concil · Entrega del Carpintero — Cuarentena del archivo de liquidación con hash inválido

| Campo | Valor |
|---|---|
| Estado | `EN_DOBLE_AUDITORIA` |
| Origen | Decisión **U-14** (`2026-11-26-s3-decisiones.md`); hallazgo **H-07 CRÍTICO** de `2026-11-26-s3-devsecops-auditoria-codex.md` (sección "Hallazgos preexistentes") |
| Autor | Carpintero (subagente Claude) |
| Fecha | 2026-11-26 |
| Auditoría | **Obligatoria** (pagos/conciliación R-14…R-19, migración nueva, contrato) |
| Commit/push | Ninguno |

> **Auditor externo (Codex): no leas 2026-11-26-s3-concil-auditoria-claude.md antes de emitir tu veredicto.**

No me auto-apruebo. Lo que sigue es lo que hice y lo que ejecuté; lo verifican Auditor-Claude ∥ Codex.

---

## 1 · Contexto leído

- `CLAUDE.md` §4.4 (pagos, conciliación con hash verificado) y §7; `AGENTS.md` §2 B (R-14…R-19) y E. Los leí completos en este mismo ciclo.
- `docs/auditorías/2026-11-26-s3-decisiones.md`: U-10…U-15. U-15 fija lo que **no** se toca: PIN, PII, token de operador y step-up.
- `docs/auditorías/2026-11-26-s3-devsecops-auditoria-codex.md`: tabla de preexistentes y detalle de H-07.
- Código real:
  - `pagos/aplicacion/ServicioConciliacion.java` (completo).
  - `pagos/adaptador/salida/externos/SuicheHttp.java:80-100`: cálculo de `hashValido` (SHA-256 del arreglo `registros` en JSON
    compacto con claves ordenadas).
  - `pagos/aplicacion/puerto/salida/PuertosPagos.java`: `Repositorio`, `ArchivoLiquidacion`, `RegistroArchivo`.
  - `pagos/adaptador/salida/persistencia/PersistenciaPagosJdbc.java:189-250`.
  - `pagos/api/EventosPagos.java` y `pagos/api/PagosApi.java` (`ResumenConciliacion`).
  - `backoffice/adaptador/entrada/eventos/OyentesBackoffice.java`, `backoffice/aplicacion/ServicioBackoffice.java`
    (`abrirCasoPorDiferencia`), `RepositorioBackoffice.abrirCaso` y `BackofficeController` (`/conciliaciones`).
  - `static/backoffice/index.html`: cómo pinta `estatus` y `hashValido`.
  - Migraciones `V4__pagos.sql:97-131` (`archivo_liquidacion`, CHECK de estatus, `fecha_liquidacion UNIQUE`) y
    `V8__backoffice_y_notificaciones.sql:17-31` (CHECK de `caso_soporte.tipo`, `clave_origen UNIQUE`).
  - Pruebas: `Oe4ConciliacionIntegracionTest`, `PagosTdcIntegracionTest` (cómo se arma un pago) y `soporte/SistemasExternosFalsos.SuicheFalso`.
- Contratos: `docs/contrato-api.md` §9 y `docs/contrato-simuladores.md` §3.

---

## 2 · Qué hice y por qué

**El defecto.** Con `hashValido=false`, `conciliar` solo hacía `log.warn`. Después registraba el archivo con sus registros, conciliaba,
cambiaba estados (`CONCILIADO` / `CON_DIFERENCIA`) y pedía reversos al suiche. Encima, la consulta posterior forzaba
`conciliacion(fecha, true)`, así que la señal de invalidez se perdía. Es decir, un archivo manipulado podía mover pagos y ordenar reversos.

**La corrección** (`ServicioConciliacion`):

1. **Cuarentena antes de cualquier efecto.** Ahora, tras descargar el archivo, `if (!archivo.hashValido()) return cuarentena(...)`.
   En una sola transacción:
   - Se registra **solo la cabecera** del archivo, con estatus `hash_invalido`, bajo la **fecha solicitada** y no la que declara el
     archivo (método nuevo `Repositorio.insertarArchivoEnCuarentena`). Sus registros **no** se guardan, porque su contenido no es confiable.
   - Si la fila ya existía en `recibido` (un intento anterior interrumpido), solo se le cambia el estatus a `hash_invalido`.
   - Se registra `CONCILIACION_ARCHIVO_EN_CUARENTENA` en auditoría con fecha, nombre, hash declarado, registros declarados y motivo.
     No contiene PII.
   - Se publica el evento nuevo `pagos.api.EventosPagos.ArchivoLiquidacionRechazado`.
   - **No** se insertan resultados, **no** hay transiciones de pago y **no** se llama a `reversarEnSuiche`.
2. **La invalidez no se "lava".** El estatus `hash_invalido` no es `recibido`, así que un reintento del mismo día entra por la rama
   idempotente existente y devuelve la cuarentena **sin volver a descargar** el archivo.
   `conciliacion(fecha)` deriva ahora `hashValido` del estatus persistido (`!"hash_invalido".equals(estatus)`), en vez del `true` fijo
   de antes. La consulta `GET` también conserva la invalidez.
3. **Caso en backoffice por el mecanismo existente.** `OyentesBackoffice.alRechazarArchivoDeLiquidacion` es un
   `@ApplicationModuleListener` (outbox) que llama a `ServicioBackoffice.abrirCasoPorArchivoEnCuarentena`:
   - Abre un caso `tipo=diferencia`, `prioridad=alta`, sin pago ni usuario.
   - Es idempotente: `clave_origen = "conc-hash:<fecha>"`, que es `UNIQUE`, así que hay un caso por día.
   - Usa `tipo=diferencia` para no migrar el esquema `backoffice`. El texto del caso dice que es una cuarentena.
   - Límites de módulos: backoffice solo usa `pagos.api` (`ArquitecturaTest` en verde).
4. **Migración nueva `V12__liquidacion_cuarentena.sql`.** Amplía el CHECK de `pagos.archivo_liquidacion.estatus` con
   `hash_invalido` (`DROP` + `ADD CONSTRAINT archivo_liquidacion_estatus_check`). V4 no se edita y las filas existentes siguen siendo válidas.
5. **Robustez de la cuarentena.** Como el contenido no es confiable, la cabecera se normaliza para que el registro de la cuarentena nunca
   falle por el esquema:
   - un hash que no sea de 64 hexadecimales se guarda como 64 ceros, aunque el hash declarado queda en la auditoría;
   - el nombre se recorta a 120 caracteres;
   - un `total_registros` negativo se guarda como 0.
6. **Lo visible:**
   - `ResumenConciliacion` puede traer `estatus: "hash_invalido"` con `hashValido: false`, `conciliados: 0`, `diferencias: 0` y
     `resultados: []`.
   - La SPA del backoffice ya mostraba "no coincide" cuando `hashValido=false`; ahora además pinta `hash_invalido` en rojo
     (`index.html:66`).
   - Contratos actualizados: `contrato-api.md` §9 (forma de `ResumenConciliacion`, estatus y regla de integridad) y
     `contrato-simuladores.md` §3 (cómo se calcula `hashArchivo` y qué hace el núcleo si no coincide).

**R-14…R-19:**
- La máquina de estados no cambia.
- Un archivo íntegro sigue el mismo camino de antes; lo prueba el control dentro de la nueva prueba, más OE4 y el E2E.
- La idempotencia "una conciliación por día" se mantiene y ahora cubre también la cuarentena.

---

## 3 · Archivos

**Creados:**
- `backend/src/main/resources/db/migration/V12__liquidacion_cuarentena.sql`
- `backend/src/test/java/ve/impulsatech/ahorramas/ConciliacionHashInvalidoIntegracionTest.java`

**Modificados:**
- `backend/src/main/java/ve/impulsatech/ahorramas/pagos/aplicacion/ServicioConciliacion.java`
- `backend/src/main/java/ve/impulsatech/ahorramas/pagos/aplicacion/puerto/salida/PuertosPagos.java` (`insertarArchivoEnCuarentena`)
- `backend/src/main/java/ve/impulsatech/ahorramas/pagos/adaptador/salida/persistencia/PersistenciaPagosJdbc.java` (SQL literal, sin concatenación)
- `backend/src/main/java/ve/impulsatech/ahorramas/pagos/api/EventosPagos.java` (`ArchivoLiquidacionRechazado`)
- `backend/src/main/java/ve/impulsatech/ahorramas/backoffice/adaptador/entrada/eventos/OyentesBackoffice.java`
- `backend/src/main/java/ve/impulsatech/ahorramas/backoffice/aplicacion/ServicioBackoffice.java`
- `backend/src/main/resources/static/backoffice/index.html` (una lista de estatus)
- `backend/src/test/java/ve/impulsatech/ahorramas/soporte/SistemasExternosFalsos.java` (`SuicheFalso`: `archivosForzados`,
  `descargasPorFecha`, `reversosPorReferencia`)
- `docs/contrato-api.md` §9 y `docs/contrato-simuladores.md` §3

**No tocados:** `SuicheHttp` (el cálculo del hash no cambia), `Conciliador`, `ProcesadorPago`, `EstadoPago`, V1–V11, PIN/PII/token/step-up
(U-15), `backend/data/`, DevSecOps, R8.

---

## 4 · Evidencia ejecutada

| # | Comando | Resultado real |
|---|---|---|
| 1 | `./mvnw -B -q test -Dtest='ConciliacionHashInvalidoIntegracionTest,Oe4ConciliacionIntegracionTest,ArquitecturaTest'` | 1 + 1 + 6 OK |
| 2 | **Control negativo**: restauré temporalmente el comportamiento anterior (WARN y seguir) y ejecuté la nueva prueba | **FALLA** como debe: `expected: "hash_invalido" but was: "con_diferencias"` (el archivo alterado se concilió: H-07 reproducido). Corrección restaurada (verificado con `grep`) |
| 3 | `cd backend && ./mvnw -B test` | **151 pruebas, 0 fallos, 0 errores, 1 omitida** (`EvaluacionLlmVivoTest`, sin URL, por diseño). BUILD SUCCESS (1 min 20 s). `ArquitecturaTest` 6/6, **OE4 1/1**, `PagosTdcIntegracionTest` 5/5 |
| 4 | Simuladores (8090) + núcleo perfil `local` con BD embebida **nueva en el scratchpad** (puerto 15494) → `python scripts/prueba_e2e.py` | Flyway: `Migrating schema "public" to version "12 - liquidacion cuarentena"`. **34 `[OK ]`, "TODO OK"**. Incluye "archivo del suiche con hash SHA-256 verificado → 3 conciliados · 0 diferencias · procesado" |
| 5 | Apagado (`Stop-Process` de 8080, 8090, 15494) → `netstat`, `Get-Process postgres` | nada escuchando; 0 procesos `postgres` |

**Qué afirma `ConciliacionHashInvalidoIntegracionTest`** (PostgreSQL real + HTTP real; fechas pasadas propias con archivos forzados en el
doble, para no interferir con la conciliación del día que hace OE4 en el mismo contexto):

1. **Hash alterado.** Dos pagos capturados: A con +1 Bs en el archivo (si fuera íntegro daría `dif_monto` y reverso) y B exacto.
   - La respuesta trae `estatus=hash_invalido`, `hashValido=false`, 0 conciliados, 0 diferencias y `resultados=[]`.
   - En la BD: **0** filas en `resultado_conciliacion` y **0** en `registro_liquidacion` para ese archivo.
   - A y B siguen en `CAPTURADO` y su historial no cambia (**0 transiciones**). **0 llamadas de reverso** al suiche.
   - Auditoría: `CONCILIACION_ARCHIVO_EN_CUARENTENA` con fecha, hash declarado y motivo, y ningún `CONCILIACION_EJECUTADA`.
   - **Caso** abierto: `clave_origen=conc-hash:2025-06-10`, `diferencia`, `alta`, sin pago, `abierto`.
2. **Reintento** después de que el suiche entregue un archivo íntegro para esa misma fecha:
   - El `POST` y el `GET` siguen dando `hash_invalido` / `hashValido=false`.
   - El archivo se descargó **1 sola vez**, sigue con 0 resultados, A sigue en `CAPTURADO` y hay **un solo** caso.
3. **Control: el mismo contenido con hash íntegro en otra fecha** concilia igual que antes:
   - Resultado: `con_diferencias`, `hashValido=true`, 1 conciliado y 1 diferencia.
   - A pasa a `REVERSADO` (CAPTURADO → CON_DIFERENCIA → REVERSADO) con 1 reverso en el suiche. B pasa a `CONCILIADO`.
   - Quedan 2 resultados y 2 registros guardados.

---

## 5 · Desviaciones y riesgos

1. **Sin camino de remediación.** Una fecha en cuarentena ya no se puede conciliar desde la API, que es lo pedido: "no lavar". Para
   conciliarla con un archivo íntegro hace falta un procedimiento manual o un endpoint futuro con doble control, por ejemplo de
   `conciliacion` + `admin` con justificación auditada. Mientras, los pagos de ese día quedan `CAPTURADO` y el caso abierto lo señala.
   **No** lo implementé: sería una superficie nueva fuera de lo pedido.
2. **El hash sigue sin autenticar al emisor.** SHA-256 sin firma ni MAC detecta archivos inconsistentes, pero no a quien sustituya a la
   vez contenido y hash. Esa parte de H-07 es endurecimiento separado: archivo firmado o MAC con llave del canal. Queda para R8 como
   riesgo residual.
3. **`tipo=diferencia` para el caso.** El CHECK de `caso_soporte.tipo` no tiene un tipo "integridad". No migré `backoffice` para no
   ampliar el alcance; el texto y `clave_origen` (`conc-hash:`) lo identifican.
4. **Archivos procesados antes de V12** con hash inválido: con el comportamiento anterior pudieron quedar `procesado`/`con_diferencias`.
   La consulta los reporta con `hashValido=true`, porque no se guardaba el resultado de integridad. En el MVP académico no hay datos
   reales afectados.
5. **La fecha del archivo no se valida contra la solicitada** cuando el hash es válido. Es preexistente, fuera de alcance; anotado.
6. **Aviso de Surefire** `kill self fork JVM` al cerrar la suite, sin fallos. Es intermitente y preexistente en este ciclo (ver la ronda
   2 del paquete IA, E-8).
7. `docs/arquitectura.md` (fila R-19) se sincroniza en R10: no es un documento de este paquete.

---

## 6 · Cómo reproducir

```bash
cd backend && ./mvnw -B test                                            # 151 (1 omitida)
./mvnw -B test -Dtest='ConciliacionHashInvalidoIntegracionTest,Oe4ConciliacionIntegracionTest'
# E2E con BD desechable (no backend/data/)
cd mocks/simuladores && ./mvnw spring-boot:run
cd backend && ./mvnw spring-boot:run -Dspring-boot.run.arguments="--ahorra.base-datos-embebida.directorio=/tmp/e2e/pgdata --ahorra.base-datos-embebida.puerto=15494"
python scripts/prueba_e2e.py
```

---

# Ronda 2 (Fase E): Carpintero-A, 2026-11-27

| Campo | Valor |
|---|---|
| Estado | `EN_DOBLE_AUDITORIA` (re-auditoría de la ronda 2) |
| Origen | `2026-11-26-s3-concil-cierre.md` §5 (E-1…E-4) y `2026-11-26-s3-concil-auditoria-claude.md` (H-01, H-03, H-04, H-05) |
| Auditoría | **Codex no disponible (U-16): este paquete solo tendrá Auditor-Claude → tope `PENDIENTE_DE_AUDITORIA_EXTERNA`** |
| Commit/push | Ninguno |

No me apruebo a mí mismo. No hay migración nueva (V12 intacta), y no cambié la máquina de estados, `Conciliador` ni OE4.
C-02 sigue **aceptado (U-19)** y C-06 (arquitectura.md) sigue diferido a R10: no los toqué.

## R2.1 · Contexto leído en esta ronda

- `CLAUDE.md` y `AGENTS.md` completos; `-concil-cierre.md` y `-concil-auditoria-claude.md` completos; `-decisiones.md` (U-14, U-16, U-19).
- Código que abrí antes de cambiar:
  - `SuicheHttp.java` y `ServicioConciliacion.java`, completos.
  - `PersistenciaPagosJdbc.java:188-230` (normalización de la cuarentena), `ServicioBackoffice.java:85-100`, `EventosPagos.java:26-31`.
  - `PuertosPagos.java` (`Repositorio`, `ArchivoLiquidacion`, `RegistroArchivo`) y `ErrorNegocio.java`.
  - `index.html:60-70,118-136`.
- Esquema: `V4__pagos.sql:97-131` (FK `(id_archivo, linea)`, `CHAR(64)`, `VARCHAR(120)`) y `V1` (`detalle JSONB`).
- Pruebas y herramientas: `application-test.yml` (`worker.habilitado: false`), `SistemasExternosFalsos.SuicheFalso` y el
  `proxy_alterador.py` del Auditor-Claude (lo reutilicé; la copia está archivada).
- Contratos `contrato-api.md` §9 y `contrato-simuladores.md` §3.

## R2.2 · Qué cambié y por qué

**E-1 (C-01 MEDIO + L-1).** Contenido no confiable = no interpretado (decisión del cierre §4.1).
- `SuicheHttp.java:83-138`: `hashCoincide` (`:123`) calcula el hash **sin interpretar** los registros y nunca lanza. Un elemento
  `null` se escribe como `null` en el JSON canónico; cualquier fallo de canonicalización cuenta como "no coincide".
- Si el hash no coincide (`:105`), el adaptador devuelve solo la cabecera, con `registros = List.of()`.
- Si el hash coincide pero un registro tiene forma inválida, `registro` (`:135`) falla dentro de un `try` y se lanza
  `ErrorNegocio.servicioExterno(FORMATO_INVALIDO)` (`:113`).
- Un cuerpo no deserializable (`RestClientException`, `:96`) o vacío (`:100`) da el mismo 502.
- `ServicioConciliacion` no cambia en este punto.
- Efecto: un archivo alterado **y** malformado ya no esquiva la cuarentena. Un fallo de forma con hash válido es del suiche:
  no se persiste nada y se puede reintentar.

**E-2 (C-03 BAJO).** Trazar la rama que la auditoría marcó sin prueba (`ServicioConciliacion.java:142-165`).
- Con una fila `recibido` previa, la auditoría agrega `intentoPrevio: true` e `idArchivoPrevio`. Sin intento previo, registra
  `intentoPrevio: false`.
- El `motivo` del evento, y por tanto el caso, dice "La fila tenía un intento previo con hash válido: revisar resultados parciales".
  El log también lo indica.
- La firma de `ArchivoLiquidacionRechazado` **no cambia** (uso `motivo`), así no se alteran eventos ya serializados en el outbox.

**E-3 (C-04 BAJO).** Solo prueba: casos 1-3 de `SuicheHttpLiquidacionTest`, que ejercitan el cálculo real del SHA-256 del adaptador.

**E-4 (C-05 BAJO).** Evitar inyección de líneas en el log y textos de megabytes en el ledger de auditoría y en el caso.
- Función pura nueva `pagos/dominio/TextoNoConfiable.java`. `acotar` quita `\p{Cc}`, `\p{Cf}` y U+2028/U+2029, y recorta sin
  partir pares sustitutos: nombre a 120 caracteres, hash a 64.
- Se aplica **una sola vez**, al entrar a `cuarentena` (`ServicioConciliacion.java:138-141`). Ese mismo valor va al log, a la
  auditoría, al evento (caso) y a la fila.
- La normalización de `PersistenciaPagosJdbc` se mantiene como defensa adicional.
- SPA (`index.html:129-130`): con `estatus = hash_invalido` rotula "Registros (declarado, no verificado)" y
  "Monto declarado (no verificado)".

**Desviación menor respecto del cierre.** El cierre pedía `\p{Cntrl}`, que en Java solo cubre ASCII. Uso además `\p{Cc}` y
`\p{Cf}` para cubrir NEL (U+0085) y los caracteres de formato (p. ej. U+202E, que invierte el texto en un visor de logs).
Es más estricto, no menos.

**Contratos actualizados**, porque cambió el comportamiento visible:
- `docs/contrato-api.md:309-312` (§9): un archivo alterado **o malformado** queda en cuarentena; la cabecera se guarda saneada;
  con hash válido y formato inválido, o con un cuerpo ilegible, la respuesta es `502 SERVICIO_EXTERNO` y el archivo no se registra.
- `docs/contrato-simuladores.md:157-158` (§3): una línea equivalente.

## R2.3 · Archivos de esta ronda

| Archivo | Tipo |
|---|---|
| `backend/src/main/java/ve/impulsatech/ahorramas/pagos/adaptador/salida/externos/SuicheHttp.java` | Producción (sha256 `d9a6a479…62bfda`) |
| `backend/src/main/java/ve/impulsatech/ahorramas/pagos/aplicacion/ServicioConciliacion.java` | Producción (sha256 `e759d674…d9a68`) |
| `backend/src/main/java/ve/impulsatech/ahorramas/pagos/dominio/TextoNoConfiable.java` | Producción, **nuevo** |
| `backend/src/main/resources/static/backoffice/index.html` | SPA (rótulos) |
| `backend/src/test/java/ve/impulsatech/ahorramas/pagos/adaptador/salida/externos/SuicheHttpLiquidacionTest.java` | Prueba, **nueva** (8 casos) |
| `backend/src/test/java/ve/impulsatech/ahorramas/pagos/dominio/TextoNoConfiableTest.java` | Prueba, **nueva** (7 casos) |
| `backend/src/test/java/ve/impulsatech/ahorramas/ConciliacionHashInvalidoIntegracionTest.java` | Prueba: +3 métodos (`:178`, `:210`, `:245`) |
| `docs/contrato-api.md` §9, `docs/contrato-simuladores.md` §3 | Contratos |
| `docs/auditorías/2026-11-26-s3-evidencias/concil/ronda2-*` | Evidencias |

## R2.4 · Pruebas nuevas

**`SuicheHttpLiquidacionTest`.** Usa el adaptador real con `MockRestServiceServer`. El hash esperado se calcula **en la prueba**
sobre cadenas canónicas escritas a mano; el cuerpo HTTP lleva las llaves en otro orden y con espacios.

| Caso | Entrada | Esperado |
|---|---|---|
| 1 (`:100`) | Hash correcto | `true`, registros convertidos campo por campo |
| 2 (`:115`) | `montoCts + 100` sin recalcular | `false`, `registros` vacío |
| 3 (`:120`) | Hash en mayúsculas | `true` |
| 4 (`:130`) | Registro sin `linea`, hash sin recalcular | No lanza; `false`, vacío, cabecera intacta |
| 5 (`:137`) | `fechaHoraOperacion` ilegible | Igual que 4 |
| 6 (`:144`) | Elemento `null` en `registros` | Sin NPE; `false` |
| 7 (`:153`) | Hash **válido** sobre un registro sin `linea` | `ErrorNegocio` `SERVICIO_EXTERNO` |
| 8 (`:163`) | `registros: ["x"]` (no deserializable) | `SERVICIO_EXTERNO` (no 500) |

**`ConciliacionHashInvalidoIntegracionTest`**, sobre PostgreSQL real:
- **E-1** (`:178`): la forma exacta que entrega el adaptador ante un archivo malformado. Comprueba:
  - `hash_invalido` y el caso `conc-hash:<fecha>`;
  - `CONCILIACION_ARCHIVO_EN_CUARENTENA` con `intentoPrevio=false`;
  - 0 registros y 0 resultados;
  - una sola descarga y un solo caso tras el reintento.
- **E-2** (`:210`): una fila `recibido` previa, insertada con el repositorio real. Comprueba:
  - la **misma** fila pasa a `hash_invalido`, sin segunda fila;
  - 0 resultados nuevos, 0 transiciones nuevas y 0 reversos;
  - un caso, que menciona el intento previo;
  - auditoría con `intentoPrevio=true` e `idArchivoPrevio`.
- **E-4** (`:245`): nombre `"LIQ\r\nFALSO …"` más 10 000 caracteres, y un hash declarado de 205. Comprueba:
  - fila y auditoría con el mismo valor, de 120 caracteres como máximo y sin CR, LF ni U+2028;
  - hash de 64 caracteres como máximo;
  - caso sin caracteres de control y sin el nombre completo.

**`TextoNoConfiableTest`**: CR/LF, 10 000 caracteres, `null`, controles Unicode y pares sustitutos.

## R2.5 · Evidencia ejecutada (real, 2026-11-27; archivada en `evidencias/concil/`)

| # | Comando | Resultado |
|---|---|---|
| 1 | `mvnw.cmd -B test -Dtest=SuicheHttpLiquidacionTest,TextoNoConfiableTest,ConciliacionHashInvalidoIntegracionTest` | **19/19 verdes**. `ronda2-pruebas-nuevas.log.txt` |
| 2 | Mutantes M-E1 (parsear antes de decidir por el hash) + M-E2 (omitir el `UPDATE` de la rama previa) | **5 fallos**: M-E1 tumba los casos 4, 5, 6 y 7; M-E2 tumba E-2 en `:221`. `ronda2-mutantes-E1-E2.log.txt` |
| 3 | Mutantes M-E3 (sin orden de llaves) + M-E4 (sin saneamiento) | **4 fallos**: M-E3 tumba los casos 1, 3 y 7; M-E4 tumba E-4 en `:260`. `ronda2-mutantes-E3-E4.log.txt` |
| — | Restauración | sha256 de los dos archivos de producción idéntico al previo a las mutaciones; 0 marcas `MUTANTE`. `ronda2-mutantes.diff.txt` |
| 4 | `cd backend && mvnw.cmd -B test` (suite completa) | **BUILD SUCCESS: 172 ejecutadas, 0 fallos, 0 errores, 1 omitida** (`EvaluacionLlmVivoTest`, por diseño). 172 = 154 de la entrega SQL + 18 nuevas. `ArquitecturaTest` 6/6, OE4 1/1. `ronda2-backend-mvnw-test-suite-completa.log.txt` (sha256 `de700e0b…c8e510`) |
| 5 | E2E en modo `pasar`: simuladores en 8090, `proxy_alterador.py` en 8091, núcleo en 8080 (`java -jar`, `AHORRA_SIMULADORES_URL=http://localhost:8091`), `python scripts/prueba_e2e.py` | **34 `[OK ]`, "TODO OK"**: `3 conciliados · 0 diferencias · procesado`. `ronda2-e2e-proxy-pasar.log.txt` |
| 6 | Proxy en modo `malformado` (inyecta un registro **sin `linea`** en el archivo vacío del 2026-11-25, sin recalcular el hash); `POST /backoffice/conciliaciones`, y luego un segundo `POST` en modo `pasar` (sonda propia `ronda2-sonda_e.py.txt`) | Ver detalle abajo. `ronda2-e2e-proxy-malformado-sonda.log.txt`, `ronda2-e2e-nucleo-extracto.log.txt` |
| 7 | Apagado | Detuve solo mis procesos (núcleo, simuladores, proxy y el `postgres.exe` de mi directorio de datos): 0 escuchas en 8080/8090/8091/15498 |
| — | `mocks/simuladores ./mvnw test`, Flutter | **NO EJECUTADO**: esta ronda no toca simuladores ni la app |
| — | GitHub Actions | **NO EJECUTADO**: sin permiso de push |

Entorno del E2E (filas 5 y 6): BD embebida **nueva** en el scratchpad (puerto 15498; Flyway V1→V12). `AHORRA_TLS_DIR` y el almacén
KYC también apuntaban al scratchpad. `backend/data/` no se usó.

Detalle de la fila 6:
- **1.er POST: 200**, `hash_invalido`, `hashValido=false`, 0 resultados. En la ronda 1 este mismo caso daba **500 (NPE)**.
- Queda **1 caso** de cuarentena y **1** evento `CONCILIACION_ARCHIVO_EN_CUARENTENA` con `intentoPrevio=false`; `cadenaIntegra=true`.
- **2.º POST**: sigue `hash_invalido`. El proxy registra **una sola descarga** del 2026-11-25 y sigue habiendo 1 caso.

La variante "hash válido + formato inválido" no se puede producir con el proxy, porque tendría que recalcular el hash. La cubren
los casos 7 y 8 del adaptador.

## R2.6 · Riesgos y límites que quedan

1. **Cabecera no deserializable con hash inválido.** Si el ataque rompe un campo de la **cabecera** (p. ej. `totalRegistros`
   no numérico o `fechaLiquidacion` ilegible), Jackson falla antes de que se pueda calcular el hash.
   - Resultado: 502 sin cuarentena. Es el caso "cuerpo no deserializable" que el cierre ya decidió así en §4.1 (L-1).
   - Queda rastro en el WARN/ERROR del worker y en el 502 del backoffice. Es residual y se declara en R8.
2. **C-02 (U-19).** Una fecha en cuarentena no tiene remediación; el plan de doble control es para S4 (cierre §4.2). Sin cambios.
3. **C-07.** El SHA-256 sin firma ni MAC no autentica al emisor, y la cabecera no se verifica contra los registros. Queda para S4.
4. **Rama de intento previo.** La fila marcada `hash_invalido` conserva los registros (y posibles resultados) del intento previo.
   Ahora queda trazado en la auditoría y en el caso, pero la consulta los mostraría con `hashValido=false`. Es conservador:
   no hay efectos nuevos.
5. **`docs/arquitectura.md` (C-06)** sigue pendiente de R10, con el contenido del cierre §6.1.

## R2.7 · Cómo reproducir

```bash
cd backend && ./mvnw -B test                                   # 172 run, 0 F, 0 E, 1 omitida
./mvnw -B test -Dtest='SuicheHttpLiquidacionTest,TextoNoConfiableTest,ConciliacionHashInvalidoIntegracionTest'   # 19/19
# E2E con proxy alterador y BD desechable (nunca backend/data/)
cd mocks/simuladores && ./mvnw spring-boot:run                                          # 8090
python -I proxy_alterador.py 8091 http://localhost:8090 <modo.txt> <proxy.log>         # copia en evidencias/concil/ronda2-proxy_alterador.py.txt
cd backend && ./mvnw -B -q -DskipTests package && AHORRA_SIMULADORES_URL=http://localhost:8091 AHORRA_TLS_DIR=<tmp>/tls \
  java -jar target/nucleo-0.1.0-SNAPSHOT.jar --ahorra.base-datos-embebida.directorio=<tmp>/pgdata \
  --ahorra.base-datos-embebida.puerto=15498 --ahorra.almacen-objetos.directorio=<tmp>/kyc
python scripts/prueba_e2e.py                                   # modo pasar: 34/34
echo malformado > <modo.txt>; python -I sonda_e.py http://localhost:8080 2026-11-25 post   # hash_invalido + 1 caso + 1 auditoría
```
Mutantes: aplicar uno por uno los de `evidencias/concil/ronda2-mutantes.diff.txt`, correr las pruebas (deben fallar) y restaurar.

---

# Ronda 3 (E-5): Carpintero-A, 2026-11-27

| Campo | Valor |
|---|---|
| Estado | `EN_DOBLE_AUDITORIA` (re-auditoría corta del adaptador) |
| Origen | Decisión **U-21**: R2-01 (BAJO) de la sección "Ronda 2" de `-concil-auditoria-claude.md`; `-concil-cierre.md` §9.2 (salvedad E-5) |
| Auditoría | Auditor-Claude. Codex, según **U-22**, hace una auditoría por paquete sobre su estado final. Hasta tener las dos: `PENDIENTE_DE_AUDITORIA_EXTERNA` |
| Commit/push | Ninguno |

> **Auditor externo (Codex): no leas 2026-11-26-s3-concil-auditoria-claude.md antes de emitir tu veredicto.**

## R3.1 · Contexto leído

- `-decisiones.md` (U-21, U-22), `-concil-cierre.md` §9 y R2-01 / R2-02 de la auditoría.
- `SuicheHttp.java` completo y `V4__pagos.sql:108-117` (`registro_liquidacion`: `referencia_suiche VARCHAR(40) NOT NULL`,
  `referencia VARCHAR(64)`, `estado_suiche IN ('capturado','reversado')`, PK `(id_archivo, linea)`).
- `SuicheDtos.RegistroLiquidacion` del simulador (`linea int`, `montoCts long`).

## R3.2 · Qué cambié y por qué (`SuicheHttp.java`)

Con hash válido, cada registro se convierte de forma **estricta**: nada se trunca ni se coacciona (R-01).
- `registro()` (`:149`), con `entero()` (`:163`):
  - `linea` y `montoCts` solo se aceptan si llegan como `Integer`, `Long`, `Short`, `Byte` o `BigInteger` dentro de 64 bits
    (`longValueExact`; `linea` además con `Math.toIntExact`).
  - Un número con decimales llega de Jackson como `Double` o `BigDecimal` y se **rechaza por su tipo**. No se hace ninguna
    aritmética de punto flotante, y así `123400.0` tampoco cuela.
  - Además se exige `linea ≥ 1` y `montoCts > 0`.
- `estado` debe estar en `ESTADOS_LIQUIDACION = {capturado, reversado}` (`:141`), el mismo dominio del esquema.
- `referenciaSuiche` es obligatoria y de 40 caracteres como máximo; `referencia` es opcional y de 64 como máximo; los dos deben ser
  texto. `fechaHoraOperacion` debe ser texto ISO-8601 con offset.
- **Líneas repetidas** (`:117`): violarían la PK y darían 409, así que también se rechazan.
- Toda violación se traduce a `ErrorNegocio.servicioExterno(FORMATO_INVALIDO)`, es decir **`502 SERVICIO_EXTERNO`**, sin persistir
  nada. Antes, un monto fraccionario o desbordado se truncaba en silencio y podía llevar un pago a `CONCILIADO`; un `estado` o un
  largo fuera de dominio daban 409.
- La rama con hash inválido (cuarentena) **no cambia**.

**Contratos** (cambió lo visible): `docs/contrato-api.md` §9 y `docs/contrato-simuladores.md` §3 enumeran ahora la "forma válida" de
cada registro.

## R3.3 · Pruebas nuevas (`SuicheHttpLiquidacionTest`, casos 9-15)

En cada caso el hash se **recalcula sobre la forma alterada**, de modo que es válido: el suiche "firma" su propio error.

| Caso | Entrada | Resultado esperado |
|---|---|---|
| 9 (`:192`) | `montoCts` `123400.7` y `123400.0` | 502 |
| 10 (`:198`) | `montoCts` `9223372036854775808` (2^63) y `18446744073709675016` | 502 |
| 11 (`:204`) | `estado` `pendiente` | 502 |
| 12 (`:209`) | `referenciaSuiche` de 41 caracteres o `null`; `referencia` de 65 | 502 |
| 13 (`:216`) | `linea` `1.9`, `0` o repetida | 502 |
| 14 (`:223`) | `montoCts` `0`, negativo o como texto `"123400"` | 502 |
| 15 (`:230`) | Control positivo: `reversado` con `referencia: null` | Válido |

## R3.4 · Evidencia ejecutada (real, 2026-11-27; `evidencias/concil/ronda3-e5-*`)

| # | Comando | Resultado |
|---|---|---|
| 1 | `mvnw.cmd -B test -Dtest=SuicheHttpLiquidacionTest,ConciliacionHashInvalidoIntegracionTest` | 15 + 4 = 19/19 verdes. `ronda3-e5-pruebas.log.txt` |
| 2 | Mutante **M-E5a**: vuelve la conversión laxa de la ronda 2 (casts) | **6 fallos**: casos 9, 10, 11, 12, 13 y 14. `ronda3-e5-mutante-M-E5a.log.txt` |
| 3 | Mutante **M-E5b**: sin la comprobación de líneas repetidas | **1 fallo**: caso 13 en `:219`, la línea repetida. `ronda3-e5-mutante-M-E5b.log.txt` |
| — | Restauración | `SuicheHttp.java` byte a byte igual al respaldo (sha256 `b2ba3d27…ba16e57`). `ronda3-e5-mutantes-resumen.txt` |
| 4 | `cd backend && mvnw.cmd -B test` | **200 ejecutadas, 0 fallos, 0 errores, 1 omitida**, BUILD SUCCESS. Cuarentena 4/4, OE4 1/1, `ArquitecturaTest` 6/6. `ronda3-e5-backend-mvnw-test-suite-completa.log.txt` (sha256 `fa9598f5…b0c214`) |
| 5 | E2E con el **simulador real** y el adaptador estricto: JAR en `local`, BD embebida nueva en el scratchpad (puerto 15503), simuladores en 8090 | **34/34, "TODO OK"**: `3 conciliados · 0 diferencias · procesado`. El archivo genuino del simulador pasa la validación estricta. `ronda3-e5-e2e-simulador-real.log.txt`. Servicios apagados después |

## R3.5 · Riesgos y límites

1. **Cabecera.** `totalRegistros` y `montoTotalCts` los deserializa Jackson directamente a `int`/`long` en `ArchivoDto`, y puede
   coaccionar un decimal. Son datos **informativos, no verificados** (C-07): no entran al `Conciliador`. Queda para S4, junto con la
   consistencia de cabecera.
2. **R2-02** (cuerpo ilegible da 502 sin rastro) sigue como está declarado en el cierre §9.2/§9.3.
3. Exigir `montoCts > 0` y `linea ≥ 1` es más estricto que el esquema, que solo pide `NOT NULL`. Lo justifica que el simulador
   siempre emite positivos y que un registro de liquidación de monto 0 o negativo no tiene sentido de negocio.

---

# Ronda 4 (consolidación Codex): Carpintero-C, 2026-11-27

| Campo | Valor |
|---|---|
| Estado | `EN_DOBLE_AUDITORIA` (re-auditoría doble del diff E-6…E-9, `-concil-cierre.md` §10.4) |
| Origen | `-concil-cierre.md` §10 (Líder): C-09 (CRÍTICO, Codex H-01), C-10 (CRÍTICO, Codex H-02), C-11 (ALTO, Codex H-03 + AC R3-01), C-12 parte corregible (MEDIO, Codex H-04). Decisión **U-24** (lo no corregido de C-12 y L-3: aceptados, van a R8) |
| Autor | Carpintero-C (subagente Claude, nuevo: no es el de las rondas 1-3) |
| Commit/push | Ninguno |
| Migraciones | Ninguna nueva. `Conciliador`, `EstadoPago`, OE4 y el simulador **sin cambios** (regla común del §10.3) |

> **Auditor externo (Codex): no leas 2026-11-26-s3-concil-auditoria-claude.md antes de emitir tu veredicto.**

No me auto-apruebo: lo que sigue es lo que cambié y lo que ejecuté.

## R4.1 · Contexto leído

- `CLAUDE.md` (§4, §7, §8) y `AGENTS.md` completos; `README.md`, `PRODUCT.md`, `DESIGN.md` (cabecera); `docs/arquitectura.md` (R-01, R-10, R-19);
  `docs/contrato-api.md` §9; `docs/contrato-simuladores.md` §3.
- `-contexto-mesa.md` (incluido el incidente §8 de `backend/data/`) y `-decisiones.md` (U-14, U-19, U-21, U-22, U-24).
- `-concil-cierre.md` §10 completo; `-concil-auditoria-codex.md` (evidencia, sondas y H-01…H-09); este documento, rondas 1-3.
- Código: `SuicheHttp.java`, `ServicioConciliacion.java`, `PersistenciaPagosJdbc.java` (`archivo`, `insertarArchivo`, `insertarArchivoEnCuarentena`),
  `PuertosPagos.java` (`ArchivoLiquidacion`, `ArchivoGuardado`), `TextoNoConfiable.java`, `ErrorNegocio`/`ManejadorErrores` (SERVICIO_EXTERNO ⇒ 502),
  la implementación JDBC de `Auditoria.registrar` (admite `id_entidad` nulo), `V4__pagos.sql:97-129`, `V12`, `SistemasExternosFalsos.SuicheFalso`,
  `SuicheHttpLiquidacionTest`, `ConciliacionHashInvalidoIntegracionTest`, `Oe4ConciliacionIntegracionTest`, `PruebaIntegracion`, `application-test.yml`
  (BD embebida en directorio temporal, puerto 0) y `SuicheService.java:170-187` del simulador (emite `fechaLiquidacion` = la pedida,
  `totalRegistros` = `registros.size()` y `montoTotalCts` = la suma exacta).

## R4.2 · Qué cambié y por qué

**E-6 · C-09 (CRÍTICO) · `SuicheHttp.java:114-119`.** Quité `registros == null ? List.of() : …`. Si el campo `registros` falta o viene `null`
(el DTO recibe `null` en los dos casos), el adaptador responde `502 SERVICIO_EXTERNO` (`FORMATO_INVALIDO`) **antes** de calcular el hash, y el
núcleo no persiste nada. Solo un arreglo explícito se compara con el hash: `[]` con el SHA-256 de `[]` sigue siendo un día válido sin
operaciones; `[null]` con hash discrepante sigue en cuarentena. La ausencia da 502 también con hash discrepante (el §10.3 dice "los dos dan
502"): no hay contenido que poner en cuarentena, y el 502 deja el reintento abierto sin efectos de dinero.

**E-8 · C-11 (ALTO) · `SuicheHttp.java:79-92, 127-176`.**
- `ArchivoDto` tipa `totalRegistros` y `montoTotalCts` como `Object` (`:85`): Jackson entrega el valor JSON crudo y ya no trunca.
- Rama de **hash válido** (`:127-139`): los dos totales pasan por la misma `entero()` de E-5 (solo tipos enteros JSON; `Double`, `BigDecimal`,
  `String` y `null` se rechazan por su tipo, sin aritmética de punto flotante, R-01). `totalRegistros` pasa además por `Math.toIntExact`.
  `cabeceraCoherente()` (`:148`) exige:
  - `fechaLiquidacion` no nula;
  - `nombreArchivo` texto no vacío de 120 caracteres como máximo (`MAX_NOMBRE_ARCHIVO`, el largo de `nombre_archivo` en V4);
  - `totalRegistros == registros.size()`;
  - `montoTotalCts == Σ montoCts`, sumado con `Math.addExact` (`:160`).

  Cualquier violación da `502 SERVICIO_EXTERNO` sin persistir. Lo que se persiste y devuelve son los totales **verificados**.
- Rama de **cuarentena** (`:121-125`, `tolerante()` en `:169`): conserva la normalización tolerante de siempre, delegada en la misma coerción de
  Jackson que tenía el DTO tipado (`convertValue`). Ausente o `null` vale 0; ilegible o desbordado da 502 como antes (R2-02). Así, cambiar o
  romper la cabecera **no** evita la cuarentena.

**E-7 · C-10 (CRÍTICO) · `ServicioConciliacion.java:79-81, 145-159`.** En la rama de hash válido, **después** de la cuarentena y antes de
`insertarArchivo`: si `archivo.fechaLiquidacion()` es distinta de la fecha pedida, o nula, el servicio:
- deja un WARN con las dos fechas;
- registra la auditoría `CONCILIACION_ARCHIVO_FECHA_DISTINTA` en su propia transacción (`fecha`, `fechaDeclarada`, nombre y hash acotados con
  `TextoNoConfiable`; sin PII; `id_entidad` nulo porque no hay fila);
- responde `502 SERVICIO_EXTERNO`.

No queda fila de archivo ni para la fecha pedida ni para la declarada. No hay resultados, transiciones ni reversos, y el reintento queda
abierto. La rama de hash inválido no cambia y va **primero** (`:75-78`): un archivo alterado que además declara otra fecha va a cuarentena con
la fecha solicitada (prueba `caso21` en el adaptador y la de cuarentena que ya existía en el servicio).

**E-9 · C-12, parte corregible (MEDIO) · `ServicioConciliacion.java:82-84, 163-174`.** Si `previo` está `recibido` y el hash de la nueva descarga
íntegra no coincide con el `hash_archivo` guardado (sin distinguir mayúsculas), el servicio:
- deja un WARN;
- registra la auditoría `CONCILIACION_ARCHIVO_DISTINTO_DEL_RECIBIDO` sobre la fila previa (`fecha`, `hashRecibido`, `hashNuevo`, acotados);
- responde `502 SERVICIO_EXTERNO`.

No hay resultados, transiciones ni reversos, y la fila sigue `recibido` con sus registros. Con el **mismo** hash se reanuda como antes.
Lo no corregido (la reanudación con resultados parciales da 409, y L-3) queda aceptado por **U-24** y va a R8/S4.

**Orden final en `conciliar`:**
1. idempotencia por estatus;
2. descarga;
3. **hash inválido ⇒ cuarentena**;
4. **fecha distinta ⇒ 502 (E-7)**;
5. **hash distinto del recibido ⇒ 502 (E-9)**;
6. conciliación.

Las guardas de E-6 y E-8 viven en el adaptador (capa anticorrupción). La de E-7 está también en el servicio, para que la prueben los dobles.

**Contratos** (cambió lo visible):
- `docs/contrato-api.md` §9 describe los cuatro 502 nuevos (a: `registros` ausente o `null`; b: cabecera; c: otra fecha; d: archivo distinto del
  recibido) y aclara que con hash inválido no se exige nada de eso.
- `docs/contrato-simuladores.md` §3 añade las exigencias de cabecera.

El simulador ya las cumple (ver el E2E abajo) y no lo toqué.

## R4.3 · Archivos de esta ronda

| Archivo | Cambio |
|---|---|
| `backend/src/main/java/ve/impulsatech/ahorramas/pagos/adaptador/salida/externos/SuicheHttp.java` | E-6, E-8 |
| `backend/src/main/java/ve/impulsatech/ahorramas/pagos/aplicacion/ServicioConciliacion.java` | E-7, E-9 (+ import de `ErrorNegocio`) |
| `backend/src/test/java/ve/impulsatech/ahorramas/pagos/adaptador/salida/externos/SuicheHttpLiquidacionTest.java` | casos 16-21 |
| `backend/src/test/java/ve/impulsatech/ahorramas/ConciliacionArchivoAjenoIntegracionTest.java` | **nuevo**: E-7 y E-9 sobre PostgreSQL |
| `docs/contrato-api.md` §9, `docs/contrato-simuladores.md` §3 | sincronizados |
| `docs/auditorías/2026-11-26-s3-evidencias/concil/ronda4-*` | evidencia (ver abajo) |

## R4.4 · Pruebas nuevas

Adaptador real contra `MockRestServiceServer` (`SuicheHttpLiquidacionTest`). El hash esperado se calcula con una canonicalización escrita a mano
en la prueba, no con `ServicioCifrado`:

| Caso | Entrada | Esperado |
|---|---|---|
| 16 (`:262`) | `registros` ausente o `null` con el SHA-256 de `[]`; ausente con otro hash | 502 en los tres |
| 17 (`:270`) | `[ ]` explícito con su hash y totales 0 · `[null]` con el hash de `[]` | válido con 0 registros · cuarentena |
| 18 (`:288`) | Hash de registros correcto. `montoTotalCts`: `323400.9`, `323400.0`, `"323400"`, 2^63, `null`, ausente. `totalRegistros`: `2.9`, `"2"`, 2^32+2, ausente | 502 en los diez |
| 19 (`:302`) | Fecha `null` o ausente; nombre `null`, ausente, `""` o de 121 caracteres · control con 120 caracteres | 502 · válido |
| 20 (`:316`) | Conteo 3 y 1, suma +1 y −1 · control coherente (como el simulador) | 502 · válido con 2 / 323 400 |
| 21 (`:330`) | Contenido alterado con cabecera decimal, fecha ajena y nombre ausente; y sin ninguna cabecera | cuarentena (no 502) |

Integración sobre PostgreSQL real (`ConciliacionArchivoAjenoIntegracionTest`). El archivo ajeno está armado para que, si se conciliara, tuviera
efectos de dinero: un registro con +1 Bs (`dif_monto` ⇒ `CON_DIFERENCIA` ⇒ reverso) y uno exacto (⇒ `CONCILIADO`). Las primeras aserciones son
los efectos (reverso y estado), para que el mutante muestre lo mismo que la sonda de Codex.

- **E-7** (`:102`): se pide D = 2025-06-20 y llega un archivo íntegro declarado D+1. Se verifica:
  - 0 reversos y los pagos siguen `CAPTURADO`;
  - 502 `SERVICIO_EXTERNO`;
  - 0 filas para D y para D+1, 0 resultados, historial sin cambios;
  - auditoría `…_FECHA_DISTINTA` con `fechaDeclarada`;
  - la consulta de D responde `sin_archivo`.

  Reintento con el archivo correcto de D ⇒ `procesado`, 2 conciliados, sin reverso.
- **E-9** (`:153`): una fila `recibido` con el archivo A, guardada con el repositorio real, y una descarga B íntegra (otro hash, líneas cruzadas,
  +1 Bs). Se verifica:
  - 0 reversos y los pagos siguen `CAPTURADO`;
  - 502 y 0 resultados;
  - la fila sigue `recibido` con sus 2 registros;
  - auditoría `…_DISTINTO_DEL_RECIBIDO` con los dos hashes.

  Control: A otra vez ⇒ reanuda en la misma fila, queda `procesado` y con 2 resultados.

## R4.5 · Evidencia ejecutada (real, 2026-11-27; `evidencias/concil/ronda4-*`)

Los mutantes corrieron en una **copia** de `backend/` en el scratchpad (sin `data/` ni `target/`). Los genera `ronda4-mutar_r4.py.txt` a partir de
los fuentes del repo; cada uno cambia un solo fragmento y al final se restaura (hashes `ORIGINAL` en la última línea del script).

| # | Comando | Resultado |
|---|---|---|
| 1 | `mvnw.cmd -o -B test -Dtest=SuicheHttpLiquidacionTest,ConciliacionArchivoAjenoIntegracionTest,ConciliacionHashInvalidoIntegracionTest` | 21 + 2 + 4 = **27/27** verdes |
| 2 | **M-E6**: se repone `null ⇒ List.of()` | **1 fallo**: caso 16 (`[debe lanzar ErrorNegocio]`). `ronda4-mutante-M-E6.log.txt` |
| 3 | **M-E7**: sin la guarda de fecha | **1 fallo** en E-7 `:115`: `expected: null but was: AtomicInteger(1)` (**reverso pedido**); la respuesta para D es `sin_archivo` porque la fila quedó guardada como D+1. Reproduce Codex H-02. `ronda4-mutante-M-E7.log.txt` |
| 4 | **M-E8a**: sin la comprobación de suma | **1 fallo**: caso 20. `ronda4-mutante-M-E8a.log.txt` |
| 5 | **M-E8b**: totales con la coerción del DTO tipado (trunca) | **1 fallo**: caso 18 (el decimal `323400.9` pasa). `ronda4-mutante-M-E8b.log.txt` |
| 6 | **M-E8c**: sin exigir fecha ni nombre | **1 fallo**: caso 19. `ronda4-mutante-M-E8c.log.txt` |
| 7 | **M-E9**: sin la guarda de hash distinto | **1 fallo** en E-9 `:169`: `AtomicInteger(1)` (**reverso pedido**); `con_diferencias` con un `dif_monto` ligado a la línea 1 del archivo A (FK incoherente). Reproduce Codex H-04. `ronda4-mutante-M-E9.log.txt` |
| 8 | `cd backend && mvnw.cmd -o -B test` (repo principal) | **211 ejecutadas, 0 fallos, 0 errores, 1 omitida**, BUILD SUCCESS. `ArquitecturaTest` 6/6, OE4 1/1, cuarentena 4/4, archivo ajeno 2/2, adaptador 21/21. Flyway: "Successfully applied 12 migrations … v12". `ronda4-backend-mvnw-test-suite-completa.log.txt` |
| 9 | E2E con el **simulador real**: JARs recién empaquetados; núcleo en perfil `local` con una BD embebida **nueva** en el scratchpad (puerto 15504); simuladores en 8090; `python scripts/prueba_e2e.py` | **34/34, "TODO OK"**: `3 conciliados · 0 diferencias · procesado`. El archivo genuino pasa la cabecera estricta. `ronda4-e2e-simulador-real.log.txt`. Después apagué los servicios y PostgreSQL; los puertos quedaron libres |
| — | `backend/data/pgdata`, antes y después | Misma fecha de modificación más reciente; 0 archivos modificados después de las 10:50 (incidente §8). No se tocó |
| — | E2E con el proxy alterador (`sinregistros`, `otrafecha`, `cabeceradecimal`) | **NO EJECUTADO** por mí: el §10.4 lo asigna a Auditor-Claude. E-6 y E-8 tienen prueba con el adaptador real; E-7 y E-9, prueba de integración |

Huellas (sha256, primeros 16 caracteres): suite `be89ec718b5aba76`, E2E `4f5e4f777636584d`, M-E6 `c97a41426c9f5487`, M-E7 `68fb35094c9769ed`,
M-E8a `f2b0511c4923a7fe`, M-E8b `2968c678e7e95050`, M-E8c `4cd44f3a09777cce`, M-E9 `1ebd66bd209318a0`, script `ff4edbcbcf10d567`.

## R4.6 · Riesgos y límites que quedan

1. **Autenticidad (C-07, el residual mayor).** E-6 a E-9 detectan archivos inconsistentes, de otra fecha o distintos del ya recibido. No detectan
   a un emisor que recalcula el hash sobre un contenido falso pero coherente. Falta firma: R8 / S4.
2. **Sin `registros` y con hash discrepante, la respuesta es 502, no cuarentena.** Quien altera el canal puede quitar el arreglo y obtener un 502
   sin rastro persistido en lugar de la alerta. Es la misma clase que R2-02 / Codex H-05 (cuerpo ilegible ⇒ 502). No mueve dinero y el
   reintento queda abierto. Los rechazos de E-7 y E-9 sí quedan en auditoría; el de E-6 solo llega al operador como 502.
3. **Cuarentena con cabecera decimal.** Por diseño (§10.3), la rama de cuarentena conserva la coerción de Jackson. Un total decimal declarado se
   guarda truncado, **como evidencia no verificada** de un archivo que nunca se concilia. No entra en ningún cálculo.
4. **U-24 (aceptado).** La reanudación con el mismo hash y resultados parciales puede dar 409. L-3 (`CON_DIFERENCIA` sin reverso tras una caída)
   no tiene un proceso que lo retome. R8 / S4.
5. **Defensa en profundidad.** El control M-E5a de la ronda 3 (conversión laxa por registro) ahora lo atraparía en parte también la suma de E-8
   (por ejemplo, el desborde). Los casos 9 y 11-14 siguen discriminando E-5 por sí solos, porque en ellos la suma coincide.

## R4.7 · Cómo reproducir

```
cd backend && mvnw.cmd -o -B test -Dtest=SuicheHttpLiquidacionTest,ConciliacionArchivoAjenoIntegracionTest,ConciliacionHashInvalidoIntegracionTest
python -I ronda4-mutar_r4.py <copia>/backend <repo>/backend M-E6|M-E7|M-E8a|M-E8b|M-E8c|M-E9|restaurar   # siempre sobre una copia
cd backend && mvnw.cmd -o -B test
# E2E con BD desechable (nunca backend/data/), desde un directorio del scratchpad:
java -jar simuladores.jar --server.port=8090
AHORRA_ALMACEN_DIR=<tmp>/objetos java -jar nucleo.jar --spring.profiles.active=local --ahorra.base-datos-embebida.directorio=<tmp>/pgdata --ahorra.base-datos-embebida.puerto=15504
python scripts/prueba_e2e.py
```

---

# Ronda 5 (consolidación de la ronda 4): Carpintero-C, 2026-11-27

| Campo | Valor |
|---|---|
| Estado | `EN_DOBLE_AUDITORIA` (re-auditoría doble del diff E-10…E-13, `-concil-cierre.md` §11.4) |
| Origen | `-concil-cierre.md` §11 (Líder): **C-11 residual** (ALTO, Codex H-03), **C-13** (ALTO, Codex H-10), **C-14** (MEDIO, AC R4-01), **C-15** (BAJO, AC R4-02) |
| Autor | Carpintero-C (subagente Claude) |
| Commit/push | Ninguno |
| Migraciones | Ninguna. `Conciliador`, OE4, el simulador y `DetectorPan` **sin cambios** (`DetectorPan` es del paquete `-seg-`: aquí solo se usa, en su versión de la ronda 3 de Seguridad) |

> **Auditor externo (Codex): no leas 2026-11-26-s3-concil-auditoria-claude.md antes de emitir tu veredicto.**

No me auto-apruebo: lo que sigue es lo que cambié y lo que ejecuté.

## R5.1 · Contexto leído

- `-concil-cierre.md` §11 completo; las secciones "Ronda 4" de `-concil-auditoria-codex.md` y de `-concil-auditoria-claude.md`.
- Código: `SuicheHttp.java` (DTO y las dos ramas), `ServicioConciliacion.java` (cuarentena, E-7, E-9), `TextoNoConfiable.java`, `DetectorPan.java`
  (Seguridad ronda 3), `PersistenciaPagosJdbc.insertarArchivoEnCuarentena`, `EventosPagos.ArchivoLiquidacionRechazado` y su caso en el backoffice,
  `SistemasExternosFalsos.SuicheFalso`, las pruebas de conciliación y `docs/contrato-api.md` §9 / `docs/contrato-simuladores.md` §3. El resto del Paso 0,
  como en la ronda 4 (R4.1).

## R5.2 · Qué cambié y por qué

**E-10 · C-11 residual (ALTO) · `SuicheHttp.java:79-87, 120-165`.**
- `ArchivoDto` tipa `fechaLiquidacion` y `nombreArchivo` como `Object` (`:86`): Jackson ya no convierte `[2025,6,10]` en `LocalDate` ni `123` en `"123"`.
- **Rama de hash válido** (`:137-138`):
  - `fechaEstricta()` (`:150`) exige un **texto** `yyyy-MM-dd` (`LocalDate.parse`, ISO estricto: rechaza `2025-6-10` y `2025-06-31`);
  - el nombre pasa por la misma `texto()` de E-5: texto no vacío de ≤ 120 caracteres.

  Cualquier otra cosa da `502 SERVICIO_EXTERNO` sin persistir.
- **Rama de cuarentena** (`:121-126`): tolerante. `fechaTolerante()` (`:158`) devuelve la fecha si es un texto válido y si no, `null` (la cuarentena
  se registra con la fecha **solicitada**). El nombre se lleva a texto con `String.valueOf` (pasa luego por E-11).
  - **Cambio de comportamiento que declaro:** antes, una fecha **textual ilegible** (`"ayer"`) en un archivo con hash inválido rompía la
    deserialización del DTO tipado y daba 502 sin rastro (R2-02). Ahora ese archivo queda en cuarentena, que es lo que pide el contrato ("cambiar
    la cabecera no evita la alerta"). El §11.3 E-13 lo listaba entre las excepciones con 502; el contrato quedó escrito con el comportamiento real.

**E-11 · C-13 (ALTO) · ningún texto externo con forma de PAN entra a la evidencia.**
- `TextoNoConfiable.paraEvidencia(texto, max)` (`TextoNoConfiable.java:23-37`): hace `acotar` y, si el texto acotado **o el original** tienen forma de
  PAN (`DetectorPan`), devuelve entero el marcador `MARCADOR_PAN = "[omitido: forma de PAN]"` (23 caracteres, cabe en el hash de 64). El original
  también cuenta, para que ni los primeros dígitos de un PAN cortado por el recorte lleguen a la evidencia. Un SHA-256 hexadecimal normal no se marca
  (`DetectorPan` excluye los tokens hexadecimales de ≥ 32 caracteres).
- Dónde se aplica (`ServicioConciliacion.java`):
  - **cuarentena** (`:192-193`): nombre y hash declarados. Ese valor único va al WARN, a la auditoría `…_EN_CUARENTENA`, al evento
    `ArchivoLiquidacionRechazado` (y con él al outbox y a la descripción del caso) y a la fila (`insertarArchivoEnCuarentena`, que además reemplaza un
    hash no hexadecimal por 64 ceros);
  - **`FECHA_DISTINTA`** (`:161`): **se quitó el nombre** del detalle (decisión del §11.3 con Codex); el hash pasa por `paraEvidencia`;
  - **`DISTINTO_DEL_RECIBIDO`** (`:177-178`): los dos hashes;
  - **archivo íntegro** (`:86, 143`): el nombre que se guarda en la fila pasa por `paraEvidencia` (`conNombreParaEvidencia`). Esto va un poco más allá
    de la lista del §11.3, pero es la misma fila y el mismo riesgo R-02. Los registros y los totales verificados no cambian.
- Consecuencia (la anticipó el Líder): el SPA del backoffice muestra el marcador y no el nombre en esos casos, porque el nombre nunca se guarda.

**E-12 · C-14 (MEDIO) · prueba del orden cuarentena → fecha.** Sin código de producción. Prueba nueva en `ConciliacionHashInvalidoIntegracionTest`, con su
mutante (abajo).

**E-13 · C-15 (BAJO) · contratos.**
- `docs/contrato-api.md` §9 ahora dice:
  - `registros` ausente o `null` da 502 **siempre**;
  - fecha **texto** `yyyy-MM-dd` y nombre **texto**;
  - `FECHA_DISTINTA` no lleva el nombre;
  - qué cambios de la cabecera no evitan la cuarentena (fecha otra, ilegible o no textual; nombre ausente o no textual; totales decimales o
    ausentes) y cuáles siguen dando 502 sin rastro (R2-02: `registros` ausente o `null`, totales no convertibles a número o fuera de rango, un
    `hashArchivo` objeto o arreglo, un cuerpo que no es JSON);
  - el marcador de PAN en toda la evidencia.
- `docs/contrato-simuladores.md` §3: lo mismo, resumido.

## R5.3 · Archivos de esta ronda

| Archivo | Cambio |
|---|---|
| `backend/src/main/java/ve/impulsatech/ahorramas/pagos/adaptador/salida/externos/SuicheHttp.java` | E-10 |
| `backend/src/main/java/ve/impulsatech/ahorramas/pagos/dominio/TextoNoConfiable.java` | E-11 (`paraEvidencia`, `MARCADOR_PAN`) |
| `backend/src/main/java/ve/impulsatech/ahorramas/pagos/aplicacion/ServicioConciliacion.java` | E-11 |
| `backend/src/test/java/ve/impulsatech/ahorramas/soporte/SistemasExternosFalsos.java` | `SuicheFalso.liquidacionReal` (delegar la descarga en el adaptador real) |
| `backend/src/test/java/ve/impulsatech/ahorramas/pagos/adaptador/salida/externos/SuicheHttpLiquidacionTest.java` | casos 22-23 |
| `backend/src/test/java/ve/impulsatech/ahorramas/pagos/adaptador/salida/externos/SuicheHttpConciliacionIntegracionTest.java` | **nueva** (E-10: adaptador + servicio + BD) |
| `backend/src/test/java/ve/impulsatech/ahorramas/pagos/dominio/TextoNoConfiableTest.java` | + 2 casos (E-11) |
| `backend/src/test/java/ve/impulsatech/ahorramas/ConciliacionArchivoAjenoIntegracionTest.java` | + ① y ② (E-11) |
| `backend/src/test/java/ve/impulsatech/ahorramas/ConciliacionHashInvalidoIntegracionTest.java` | + E-12 |
| `docs/contrato-api.md` §9, `docs/contrato-simuladores.md` §3 | E-13 |
| `docs/auditorías/2026-11-26-s3-evidencias/concil/ronda5-*` | evidencia |

## R5.4 · Pruebas nuevas

| Prueba | Qué fija |
|---|---|
| `SuicheHttpLiquidacionTest.caso22` (`:347`) | Con el SHA-256 de `[]` y totales 0. **Fecha** `[2025,6,10]`, `20250610`, `"2025-6-10"`, `"10/06/2025"`, `"2025-06-31"`, un objeto o `true` ⇒ 502. **Nombre** `123`, `12.5`, un arreglo, un objeto o `true` ⇒ 502. Control: `"2025-06-10"` con un nombre de texto ⇒ válido |
| `…caso23` (`:362`) | Con hash discrepante, fecha en arreglo y nombre `123` ⇒ cuarentena con fecha `null` y nombre `"123"`; `"ayer"` ⇒ cuarentena |
| `SuicheHttpConciliacionIntegracionTest` (1) | **E-10 de punta a punta**: el `SuicheHttp` real (contra `MockRestServiceServer`) dentro del servicio real, sobre PostgreSQL, y un pago `CAPTURADO` que el archivo trae con +1 Bs. Con la fecha en arreglo o el nombre numérico (hash correcto): 0 reversos, el pago sigue `CAPTURADO`, 502 `SERVICIO_EXTERNO` y ninguna fila. Control: el mismo archivo con el formato correcto y el monto exacto concilia (`CONCILIADO`) |
| `TextoNoConfiableTest.paraEvidencia…` (`:53`, `:64`) | Se marcan: el PAN contiguo, dentro del nombre (`LIQ_4111…json`), agrupado, Amex con guiones, con CR/LF intercalados y más allá del recorte. No se marcan: un SHA-256, un nombre normal (que sí se sanea) ni `null` |
| `ConciliacionArchivoAjenoIntegracionTest` ① (`:168`) | Archivo íntegro de otra fecha con nombre y hash con PAN: 502, y `FECHA_DISTINTA` sin el PAN, sin la llave `nombreArchivo` y con el marcador. Reintento correcto: `procesado`, con la fila y la respuesta mostrando el marcador |
| `…` ② (`:195`) | Cuarentena con nombre `LIQ 4111 1111 1111 1111.json` y hash `3782-822463-10005`. Ninguna de estas evidencias tiene el PAN Visa ni el Amex: la respuesta, la fila, cada auditoría de esa fila, la descripción del caso y el outbox (`event_publication`) |
| `ConciliacionHashInvalidoIntegracionTest.unArchivoAlteradoQueDeclaraOtraFecha…` (`:248`) | **E-12**: con hash inválido y fecha declarada D+1 da 200 `hash_invalido`. Fila para D y ninguna para D+1; una sola `…_EN_CUARENTENA`; ninguna `…_FECHA_DISTINTA`; 0 resultados, 0 transiciones y el caso `conc-hash:D` |

## R5.5 · Evidencia ejecutada (real, 2026-11-27; `evidencias/concil/ronda5-*`)

Los mutantes corrieron en una **copia** de `backend/` en el scratchpad, sincronizada con el repo antes de empezar. Los genera
`ronda5-mutar_r5.py.txt`; cada uno cambia un solo fragmento y al final se restaura (hashes `ORIGINAL`).

| # | Comando / mutante | Resultado |
|---|---|---|
| 1 | `mvnw.cmd -o -B -q test -Dtest=SuicheHttpLiquidacionTest,TextoNoConfiableTest,SuicheHttpConciliacionIntegracionTest,ConciliacionArchivoAjenoIntegracionTest,ConciliacionHashInvalidoIntegracionTest,SinPanIntegracionTest` | 23 + 9 + 1 + 4 + 5 + 12 = **54/54** verdes |
| 2 | **M-E10**: la fecha y el nombre vuelven a la coerción de Jackson (`convertValue` a `LocalDate`/`String`, igual que el DTO tipado) | **2 fallos**: caso 22 y la prueba de punta a punta (`:84`, `cero reversos`: **se pidió el reverso** con el nombre numérico `20250627`). Reproduce la sonda de Codex H-03. `ronda5-mutante-M-E10.log.txt` |
| 3 | **M-E11a**: `paraEvidencia` vuelve a solo acotar | **3 fallos**: la unitaria, ① (`:178`, PAN en `FECHA_DISTINTA`) y ② (`:201`). `ronda5-mutante-M-E11a.log.txt` |
| 4 | **M-E11b**: el nombre vuelve al detalle de `FECHA_DISTINTA` (aunque pase por la guarda) | **1 fallo**: ① (`:179`). `ronda5-mutante-M-E11b.log.txt` |
| 5 | **M-E12**: la guarda de fecha va antes de la cuarentena (M-E7-orden de AC) | **1 fallo**: E-12 (`:254`): responde 502 "otra fecha" en lugar de la cuarentena. `ronda5-mutante-M-E12.log.txt` |
| 6 | `cd backend && mvnw.cmd -o -B test` (repo principal, con Seguridad ronda 3 integrada) | **236 ejecutadas, 0 fallos, 0 errores, 1 omitida**, BUILD SUCCESS. `ArquitecturaTest` 6/6, OE4 1/1, cuarentena 5/5, archivo ajeno 4/4, adaptador 23/23, de punta a punta 1/1. `ronda5-backend-mvnw-test-suite-completa.log.txt` |
| 7 | E2E con el **simulador real**: JAR recién empaquetado, `local` con BD embebida **nueva** en el scratchpad (puerto 15504), simuladores en 8090 | **34/34, "TODO OK"**: `3 conciliados · 0 diferencias · procesado`. El archivo genuino pasa la fecha y el nombre estrictos. `ronda5-e2e-simulador-real.log.txt`. Servicios y PostgreSQL apagados; puertos libres |
| — | `backend/data/pgdata`, antes y después | Misma fecha de modificación más reciente; 0 archivos modificados después de las 10:50. No se tocó |
| — | E2E con el proxy en los modos `fechaarreglo`, `nombrenumero` y `nombrepan` | **NO EJECUTADO** por mí: el §11.4 lo asigna a Auditor-Claude. La prueba de punta a punta con el adaptador real cubre E-10 sobre la BD |

Huellas (sha256, primeros 16 caracteres): suite `e96454f09a9f0848`, E2E `8a76d45da25d3328`, M-E10 `c63969a3141db385`, M-E11a `4e9286240c48ad40`,
M-E11b `c2cc11fe87979e51`, M-E12 `4b585aaa5c8f1a83`, script `5fb6edddf486bb8a`.

## R5.6 · Riesgos y límites que quedan

1. **La cobertura de PAN es la de `DetectorPan`** (formatos y límites en `-seg-cambios.md` R3.6). Un nombre con un PAN en un formato que el detector no
   cubre sí llegaría a la evidencia.
2. **Falsos positivos.** Un nombre de archivo legítimo con 13 a 19 dígitos seguidos que pasen Luhn (por ejemplo, un correlativo largo) se guarda como
   marcador. Se pierde la correlación por nombre; quedan la fecha y el hash. El simulador usa `LIQ_S7B_AAAAMMDD.json`, que solo tiene 8 dígitos.
3. **R2-02 / R4-03** sin cambios: `registros` ausente, totales no convertibles o un cuerpo que no es JSON siguen dando 502 sin rastro persistido (R8 / S4).
4. Los **datos anteriores a esta ronda** (filas o auditorías de una BD existente) no se reescriben. R-10: el ledger es inmutable. En la BD de la demo no
   hay nombres con PAN, porque el simulador no los emite.

## R5.7 · Cómo reproducir

```
cd backend && mvnw.cmd -o -B test -Dtest=SuicheHttpLiquidacionTest,TextoNoConfiableTest,SuicheHttpConciliacionIntegracionTest,ConciliacionArchivoAjenoIntegracionTest,ConciliacionHashInvalidoIntegracionTest
python -I ronda5-mutar_r5.py <copia>/backend <repo>/backend M-E10|M-E11a|M-E11b|M-E12|restaurar   # siempre sobre una copia
cd backend && mvnw.cmd -o -B test
# E2E: como en R4.7 (BD desechable en el scratchpad, nunca backend/data/)
```

---

# Ronda 6 (final U-28): Carpintero-C, 2026-11-27

| Campo | Valor |
|---|---|
| Estado | `EN_DOBLE_AUDITORIA` (re-auditoría doble FINAL, criterios 1-6 de `-concil-cierre.md` §12.3) |
| Origen | `-concil-cierre.md` §12 (Líder): **C-11, último caso** (ALTO, Codex H-03 → E-14), **C-16** (MEDIO, AC R5-01 → E-15), **C-17** (BAJO, Codex H-08 → E-16). R5-02 se corrigió en Seguridad como E-17 (U-30; `-seg-cambios.md`, "Ronda 4") |
| Autor | Carpintero-C (subagente Claude). Único dueño de `SuicheHttp.java`: conviven el E-16 de Seguridad (beneficiario) y E-10/E-14/E-15 de Conciliación |
| Commit/push | Ninguno |
| Migraciones | Ninguna. `Conciliador`, OE4 y el simulador sin cambios |

> **Auditor externo (Codex): no leas 2026-11-26-s3-concil-auditoria-claude.md antes de emitir tu veredicto.**

No me auto-apruebo: lo que sigue es lo que cambié y lo que ejecuté.

## R6.1 · Contexto leído

`-concil-cierre.md` §12 completo; `-decisiones.md` U-28 y U-30; `SuicheHttp.java` (`fechaEstricta`, `registro`); `SuicheService.java:84` del simulador
(`referenciaSuiche = "S7B-" + AAAAMMDD + "-" + %06d`); `DetectorPan` en su versión final de Seguridad; `docs/contrato-api.md` §9 y `docs/contrato-simuladores.md` §3.

## R6.2 · Qué cambié y por qué (`SuicheHttp.java`)

**E-14 · C-11, último caso (ALTO).** `FECHA_EXACTA = [0-9]{4}-[0-9]{2}-[0-9]{2}` (`:98`) se comprueba **antes** de `LocalDate.parse`, dentro de
`fechaEstricta` (`:164`), en la rama de hash válido.
- `ISO_LOCAL_DATE` admite años expandidos con signo (`"+02025-06-10"` ⇒ 2025-06-10). Ahora eso da 502.
- `fechaTolerante` (cuarentena) no cambia: la fecha declarada es solo evidencia.

**E-15 · C-16 (MEDIO).** En `registro()` (`:241`), con hash válido, si `referencia` o `referenciaSuiche` tienen forma de PAN (`DetectorPan`, que solo se
usa, no se edita aquí), el registro es inválido ⇒ `502 SERVICIO_EXTERNO` (`FORMATO_INVALIDO`). No se persiste nada y el valor no se registra en el log:
la excepción interna no lo lleva y la externa es el texto fijo.

**Antes de E-15 medí las referencias reales del simulador, y eso obligó a ajustar `DetectorPan` (Seguridad).** Con la regla de ventanas que entregué en
la ronda final de Seguridad, `S7B-AAAAMMDD-NNNNNN` daba **28,00 % de falsos positivos** (61 329/219 000; la fecha de 8 dígitos y el secuencial de 6 se unían
por el guion y formaban ventanas de 13-14 dígitos).
- Con E-15, eso habría dado 502 en archivos legítimos (rompe la demo).
- Ya hacía que E-17 escribiera el marcador para un 28 % de pagos legítimos.

**Ajuste** (`DetectorPan.java:59`): una ventana que **cruza separadores** debe empezar al inicio de un grupo de **exactamente 4** dígitos, que es como empieza
toda agrupación impresa (4-4-4-4, 4-6-5, 4-6-4…). Dentro de un grupo contiguo sigue valiendo cualquier ventana.
- **Resultado:** 0/219 000 en las referencias del simulador (prueba permanente `DetectorPanTest.lasReferenciasDelSimuladorDelSuicheNoSonFalsosPositivos`, `:257`).
- La sonda de Auditor-Claude sigue dando **27/27 positivos** en la guarda y en el barrido.
- Lo documento como adenda en `-seg-cambios.md`.

**E-16 · C-17 (BAJO) · contratos.**
- `docs/contrato-api.md` §9:
  - `linea` es un entero de **32 bits** ≥ 1;
  - `montoCts`, de 64 bits;
  - `fechaLiquidacion` es **exactamente** `yyyy-MM-dd`, sin signo ni año expandido;
  - una `referencia` o `referenciaSuiche` con forma de PAN ⇒ 502;
  - "fecha ilegible con hash discrepante ⇒ cuarentena" ya estaba desde la ronda 5.
- `docs/contrato-simuladores.md` §3: lo mismo.

## R6.3 · Archivos de esta ronda

| Archivo | Cambio |
|---|---|
| `backend/src/main/java/ve/impulsatech/ahorramas/pagos/adaptador/salida/externos/SuicheHttp.java` | E-14, E-15 |
| `backend/src/main/java/ve/impulsatech/ahorramas/pagos/dominio/DetectorPan.java` | ajuste de ventanas ancladas (Seguridad, ver la adenda) |
| `backend/src/test/java/ve/impulsatech/ahorramas/pagos/adaptador/salida/externos/SuicheHttpLiquidacionTest.java` | casos 24-25 |
| `backend/src/test/java/ve/impulsatech/ahorramas/pagos/adaptador/salida/externos/SuicheHttpConciliacionIntegracionTest.java` | + fecha con signo y referencia PAN (adaptador real + servicio + BD) |
| `backend/src/test/java/ve/impulsatech/ahorramas/pagos/dominio/DetectorPanTest.java` | + referencias del simulador (219 000) |
| `docs/contrato-api.md` §9, `docs/contrato-simuladores.md` §3 | E-16 |
| `docs/auditorías/2026-11-26-s3-evidencias/concil/ronda6-*` | evidencia |

## R6.4 · Pruebas nuevas

| Prueba | Qué fija |
|---|---|
| `SuicheHttpLiquidacionTest.caso24` (`:376`) | Con el SHA-256 de `[]` y totales 0: `"+02025-06-10"`, `"+2025-06-10"`, `"02025-06-10"`, `"-2025-06-10"`, con espacio final, con hora y con dígitos de ancho completo ⇒ 502. Control: `"2025-06-10"` es válido; y `"+02025-06-10"` con hash discrepante da **cuarentena** |
| `…caso25` (`:389`) | Hash recalculado con `referenciaSuiche = "4111111111111111"`, `referencia = "4111 1111 1111 1111"` y `referenciaSuiche = "S7B-3782-822463-10005"` ⇒ 502. Control: la forma real del simulador (`S7B-20250610-000123` con una clave UUID) es válida |
| `SuicheHttpConciliacionIntegracionTest` (adaptador real + servicio + PostgreSQL) | Con un pago `CAPTURADO` y el archivo con +1 Bs, ahora también la fecha `"+02025-06-29"` (**criterio 2**, la sonda de Codex) y una `referenciaSuiche` PAN (**criterio 3**, la sonda de AC) dan 0 reversos, el pago sigue `CAPTURADO`, 502 y ninguna fila. Además, el PAN no aparece en `registro_liquidacion`, `backoffice.caso_soporte` (descripción y `clave_origen`) ni `event_publication`. El control canónico concilia igual |
| `DetectorPanTest.lasReferenciasDelSimuladorDelSuicheNoSonFalsosPositivos` (`:257`) | 0/219 000 referencias `S7B-AAAAMMDD-NNNNNN` (dos años × 300 por día) y `TDC-0902-12345678` ⇒ ninguna marcada (**criterio 3**, segunda parte) |

## R6.5 · Evidencia ejecutada (real, 2026-11-27; `evidencias/concil/ronda6-*`)

| # | Comando / control | Resultado |
|---|---|---|
| 1 | `mvnw.cmd -o -B test -Dtest=SuicheHttpLiquidacionTest,SuicheHttpConciliacionIntegracionTest,ConciliacionArchivoAjenoIntegracionTest,ConciliacionHashInvalidoIntegracionTest,DetectorPanTest,SinPanIntegracionTest` | **59/59**. `ronda6-pruebas.log.txt` (con las dos líneas `TASA_FALSOS_POSITIVOS`) |
| 2 | **M-E14**: sin la forma exacta (en una copia, `ronda6-mutar_r6.py.txt`) | **2 fallos**: caso 24 y la prueba de punta a punta (`:93`, `2025-06-29: cero reversos`: **se pidió el reverso**, como en la sonda de Codex). `ronda6-mutante-M-E14.log.txt` |
| 3 | **M-E15**: sin la guarda de PAN en las referencias | **2 fallos**: caso 25 y la de punta a punta (`2025-06-30`: se pidió el reverso). `ronda6-mutante-M-E15.log.txt` |
| 4 | `cd backend && mvnw.cmd -o -B test` | **254 ejecutadas, 0 fallos, 0 errores, 1 omitida**, BUILD SUCCESS. `ArquitecturaTest` 6/6, OE4 1/1, cuarentena 5/5, archivo ajeno 4/4, adaptador 25/25, de punta a punta 1/1, `SinPanIntegracionTest` 15/15. `ronda6-backend-mvnw-test-suite-completa.log.txt` |
| 5 | E2E con el **simulador real** (JAR recién empaquetado, `local`, BD embebida **nueva** en el scratchpad, puerto 15504) | **34/34, "TODO OK"**: `3 conciliados · 0 diferencias · procesado`, con E-15 activo. Las referencias reales pasan. `ronda6-e2e-simulador-real.log.txt`. Servicios y mi PostgreSQL apagados. El único `postgres.exe` que quedó vivo es de un auditor (`scratchpad/aud-seg-final`); no lo toqué |
| — | `backend/data/pgdata`, antes y después | Misma fecha de modificación más reciente; 0 archivos modificados después de las 10:50 |
| — | E2E con el proxy en los modos `fechasigno` y `refpan` (criterio 5) | **NO EJECUTADO** por mí: es de Auditor-Claude (§12.3). La prueba de punta a punta con el adaptador real cubre los dos sobre la BD |

Huellas (sha256, primeros 16 caracteres): pruebas `588f3551fd2f9cd6`, suite `1310d967ad9c69ab`, E2E `ace35124c2bfc819`, M-E14 `2108d0f84d5692ae`, M-E15 `09129bc445aa80c9`,
script `7a51853e446f5091`.

## R6.6 · Riesgos y límites (a R8 por U-28)

1. La guarda de E-15 hereda los límites de `DetectorPan` (`-seg-cambios.md` R4.6 y su adenda). Ejemplos:
   - un PAN impreso en grupos que no empiezan en 4 (8-8) no se ve si se une con otro grupo;
   - una referencia legítima con 13 a 19 dígitos seguidos que pasen Luhn da 502. El simulador no las emite.
2. Sin cambios: C-02/U-19, C-12/U-24, R2-02/H-05, R4-03, C-07, C-08 y R2-03.
