# 2026-11-27-r02-texto-externo · Cierre del Líder (Fase D, ronda 1)

**Tema:** texto externo y del titular sin forma de PAN (C-02, C-08, C-09; Codex H-02 del paquete CI).
**Fecha:** 2026-11-28 · **Copia:** `C:\dev\Fintech`, rama `s3-entrega`, HEAD `34a940c`, diff sin commit, compartido con la ronda 4 de CI
(M-02: misma suite, veredictos separados).
**Insumos:**
- Plan (`-plan.md`), decisiones (`-decisiones.md`: R02-01…R02-04, M-01, M-02) y entrega (`-cambios.md`, con sus evidencias).
- `-auditoria-claude.md`: **APROBADO CON OBSERVACIONES** (4 BAJO, 3 INFO).
- `-auditoria-codex.md`: **RECHAZADO** (4 ALTO, 2 de ellos preexistentes; 2 MEDIO). Codex trabajó en solo lectura, sin Maven ni
  PostgreSQL (JShell en memoria + evidencia de la mesa).
- Los dos informes declaran que no leyeron al otro antes de su veredicto.

## Veredicto de la ronda 1: **OBSERVADO**

- **Bloqueantes (unión de CRÍTICO/ALTO, CLAUDE.md §6):**
  - X-01: una meta legada lleva su nombre con forma de PAN al ledger de puntos.
  - X-02: la depuración del motivo KYC puede suprimir la alerta `AML-04-LISTAS`. **Es una regresión de cumplimiento introducida por
    este paquete.**
  - X-03: texto de terceros en los logs. ALTO preexistente.
  - X-04: nombres del titular con forma de PAN. ALTO preexistente.
- **Requieren fix (MEDIO):** X-05 (notas de contrato, M-01) y X-06 (`codigoAutorizacion` en las respuestas HTTP).
- **BAJO con decisión del usuario:** X-07 (cuentas de 20 dígitos reemplazadas por el marcador). Se mide y se documenta ahora; aceptar
  el residual queda **PENDIENTE DE USUARIO**, con recomendación (§3.6).
- **Lo que ya está bien:**
  - el H-02 original (conciliación `falta_suiche` → evento → caso) queda cerrado según los dos auditores;
  - R0 sin cambio de heurística;
  - conciliación y OE4 intactas (500/500);
  - R-10 sin UPDATE ni DELETE, sin migraciones;
  - Modulith y ArchUnit en verde;
  - 10/10 mutantes del Carpintero y MX1-MX3 de Auditor-Claude mueren.
- **Estado del ciclo:** `EN_CORRECCION`. Sigue la Fase E, ronda 2 (§4), y después una doble auditoría en paralelo sobre el diff nuevo.

---

## 1. Contexto leído (Paso 0)

- `CLAUDE.md` (§4, §6, §7, §8) y `AGENTS.md` (§2, §3, §4).
- `docs/arquitectura.md`: R-02 `:131`, R-10, R-23, tabla de eventos (§2), §7 `:193` y §8 (R-O, C-12, C-13).
- `docs/contrato-api.md`: `:40-57` registro y dispositivo, `:69` OTP, `:80` KYC, `:116-121` cuentas y movimientos, `:131-149` metas,
  `:239-240` pagos, `:256` puntos y `:345` casos.
- `docs/contrato-simuladores.md`: `:94-95`, `:143` y `:191`.
- Paquete: los seis artefactos de R-02 y, del paquete CI, el cierre (rondas 1-2, insumos §R2.6) y `-cambios.md` §10.
- **Código abierto para resolver** (bajo `backend/src/main/java/ve/impulsatech/ahorramas/`):
  - cofre: `cofre/dominio/MetaAhorro.java` (`:10-20`, `:28-53`, `:70`, `:78`);
    `cofre/adaptador/salida/persistencia/PersistenciaCofreJdbc.java` (`:40-43`, `:49`, `:61`, `:204-228`, `:343-347`);
    `cofre/aplicacion/ServicioMovimientosCofre.java` (`:108-118`, `:148-154`); `ServicioMetas.java:75`; `ServicioCuotas.java:83-85`;
    `cofre/api/EventosCofre.java:12-19`;
  - puntos: `puntos/adaptador/entrada/eventos/OyentesPuntos.java:31-48`; `puntos/aplicacion/ServicioPuntos.java:53-72`, `:134-135`;
    `puntos/dominio/TransaccionPuntos.java:12`, `:45-47`; `V7__puntos.sql:52-71` (`descripcion VARCHAR(200)` y trigger
    `transaccion_puntos_inmutable`);
  - `src/main/resources/application.yml:25` (`republish-outstanding-events-on-restart: true`);
  - identidad y backoffice: `identidad/aplicacion/ServicioKyc.java:79-90`; `identidad/api/EventosIdentidad.java:14`;
    `identidad/aplicacion/puerto/salida/ServiciosExternosIdentidad.java:43` (`Boolean coincideListaSanciones`);
    `backoffice/adaptador/entrada/eventos/OyentesBackoffice.java:39-44`; `backoffice/aplicacion/ServicioBackoffice.java:84-90`,
    `:111-116`; simulador `KycService.java:44`;
  - logs: `pagos/aplicacion/ProcesadorPago.java:120-152`; `perfilia/adaptador/salida/externos/RedactorLlmHttp.java:47-54`;
    `identidad/adaptador/salida/externos/AdaptadoresExternosIdentidad.java:66-76`; `consolidacion/adaptador/salida/externos/BcvHttp.java:46-55`;
    `consolidacion/aplicacion/ServicioTasas.java:57-65`, `:86`, `:103`; `compartido/web/ManejadorErrores.java:66-71`, `:85`; el patrón C-14
    de `pagos/adaptador/salida/externos/EmisorTarjetasHttp.java:25-41`; la traducción de errores de `OpenBankingHttp.java:65-105` y
    `SuicheHttp.java:45-81`; los 33 `log.*` de `main` (grep);
  - titular: `identidad/dominio/Usuario.java:11-24`, `:41`, `:55-56`, `:91-96`; `PersistenciaIdentidadJdbc.java:38-50`;
    `ServicioAcceso.java:182`, `:217`; `V2__identidad.sql:12-13` (`VARCHAR(60)`);
  - pagos: `pagos/aplicacion/ServicioPagos.java:161` y los usos de `codigoAutorizacion()` (`ProcesadorPago.java:86`, `:100`, `:139`;
    `PersistenciaPagosJdbc.java:137`).
- **No consultados:** `Documentos/` y el E-R de Lucid. No cambian el alcance de este cierre.
- **No leí `backend/data`**, por restricción: no sé si la base local tiene metas o nombres con forma de PAN (§3.1).

## 2. Hallazgos unificados (deduplicados por archivo:línea y regla)

| ID | Origen (severidad declarada) | Severidad final | Archivo:línea | Regla | Resumen | Destino |
|---|---|---|---|---|---|---|
| **X-01** | Codex H-01 (ALTO) · Claude: no lo reporta | **ALTO · bloqueante** | `PersistenciaCofreJdbc.java:227`, `:344`; `ServicioMovimientosCofre.java:113`, `:117`, `:153`; `OyentesPuntos.java:33`, `:47`; `TransaccionPuntos.java:45-47` | R-02, R-10 | Una meta guardada antes del cambio se hidrata sin depurar, y su nombre se publica y se escribe en el ledger append-only de puntos en cada aporte | E-1 |
| **X-02** | Codex H-02 (ALTO) · Claude H-05 (INFO, RK-2) | **ALTO · bloqueante** | `ServicioKyc.java:83`, `:89`; `OyentesBackoffice.java:40-43`; `ServicioBackoffice.java:113` | Control AML-04, CA-02 | Con forma de PAN, el motivo KYC se reemplaza entero por el marcador y se pierde la palabra "sancion" de la que depende la alerta | E-2 |
| **X-03** | Codex H-03 (ALTO, preexistente) · Claude H-01 (BAJO; MX4 sobrevive) | **ALTO · preexistente · bloqueante en este paquete** | `ProcesadorPago.java:151`; `RedactorLlmHttp.java:52`; `AdaptadoresExternosIdentidad.java:74`; `BcvHttp.java:53` → `ServicioTasas.java:64`, `:86`, `:103`; `ManejadorErrores.java:68` | R-02 (logs), PCI, precedente C-14 | Texto de terceros (estado del suiche, cuerpos HTTP de error, `Detail` de PostgreSQL) llega crudo a los logs | E-3 |
| **X-04** | Codex H-04 (ALTO, preexistente) · Claude H-06 (INFO, descartado como "residual menor") | **ALTO · preexistente · bloqueante en este paquete** | `Usuario.java:41`, `:55-56`; `PersistenciaIdentidadJdbc.java:44-45`; `ServicioKyc.java:79`; `ServicioAcceso.java:182`, `:217` | R-02, CP-SEG-05, R02-02 | Los cuatro nombres del titular admiten texto con forma de PAN, se guardan en claro y se envían al proveedor KYC | E-4 |
| **X-05** | Codex H-05 (MEDIO) · Claude H-04 (BAJO) | **MEDIO** | `docs/contrato-api.md` y `docs/contrato-simuladores.md` (líneas en E-7) | CLAUDE.md §0.7, M-01 | Faltan las notas semánticas ("puede llegar como `[omitido: forma de PAN]`") | E-7 |
| **X-06** | Codex H-06 (MEDIO) · Claude H-02 (BAJO) | **MEDIO** | `ServicioPagos.java:161`; fila R-O de `2026-11-26-s3-stride-owasp.md`; `-cambios.md:219-221` | R-O, R02-03, T-08 | `codigoAutorizacion` sale crudo en `POST/GET /pagos-tdc`. R02-03 lo aceptó en la fila, no en la respuesta | E-5 |
| **X-07** | Claude H-03 (BAJO) · Codex: lo mide (9 325/10 000) sin abrir hallazgo | **BAJO · PENDIENTE DE USUARIO** | `ServicioSincronizacion.java:115-118`; `ServicioConsolidado.java:57`; `TextoExternoFalsosPositivosTest` | R-M / disponibilidad (RK-1) | Una descripción o un alias con una cuenta de 20 dígitos queda reemplazado entero por el marcador: 95,5 % de las veces contigua y 68,2 % con guiones | E-6 + aceptación |
| X-08 | Líder | INFO · residual | Filas mutables previas al despliegue | R-02 | La depuración es prospectiva. Las filas viejas (alias, modelo, descripción, motivo KYC, nombres, nombre de meta) no se sanean, y no hay V13 | §5, aceptación |
| X-09 | Claude H-06, H-07 · Codex "Verificado" | INFO | — | — | Confirmaciones: rutas descartadas, R0 idéntico, OE4, R-10, oráculos y mutantes | — |

## 3. Resolución con evidencia del código

### 3.1 X-01 · ¿La meta legada llega al ledger append-only de puntos? **Sí, por construcción. ALTO.**

**Recorrido verificado:**
1. **Hidratación.** `MetaAhorro` es un `record` sin constructor compacto (`MetaAhorro.java:10-20`). La depuración vive solo en la
   fábrica `crear` (`:36`). Las dos lecturas de BD usan el constructor canónico con `rs.getString("nombre")` crudo: `mapMeta`
   (`PersistenciaCofreJdbc.java:344`, que usa `metaParaActualizar` `:61` en el aporte) y la regla activa con su meta (`:227`).
2. **Publicación.** En cada aporte, `ServicioMovimientosCofre.java:117` publica `AporteRegistrado(…, meta.nombre(), …)`. Además,
   `:113` publica `MetaCumplida` y `:153` publica `SelloRoto`.
3. **Ledger.** `OyentesPuntos.java:33` arma `"Aporte de $X a «" + e.nombreMeta() + "»"` y `:47` arma `"¡Meta cumplida! «…»"`.
   `ServicioPuntos.acreditar` (`:64-72`) lo pasa a `TransaccionPuntos.transferencia` (`:45-47`), que lo inserta en
   `puntos.transaccion_puntos.descripcion`. Esa tabla tiene el trigger `transaccion_puntos_inmutable` (`V7:71`), así que **no se puede
   corregir después**: solo queda un asiento de reverso, y el texto original seguiría ahí.
4. **Eventos en vuelo.** Con `republish-outstanding-events-on-restart: true` (`application.yml:25`), un `AporteRegistrado` o un
   `MetaCumplida` serializado antes del despliegue con el nombre crudo se vuelve a entregar al arrancar, y llega al ledger aunque la
   hidratación ya esté corregida.

**Alcanzabilidad.** Hace falta una fila de `cofre.meta_ahorro` escrita antes del cambio con un nombre con forma de PAN. Antes del cambio,
`crear` no depuraba nada, y cualquier instancia que haya corrido el HEAD anterior puede tenerla. No pude verificar `backend/data`, por
restricción. El barrido de la suite no encontró ninguna, pero la suite parte de una BD limpia. Que el daño sea **irreversible** en un
ledger R-10 basta para ALTO.

**Por qué Auditor-Claude no lo vio.** Auditó las guardas sobre la entrada (T-07 crea la meta por el POST ya endurecido) y no la ruta
de lectura. No es un desacuerdo de severidad, sino un hallazgo nuevo.

**¿Migrar o depurar al leer y publicar? → Basta con depurar al leer y publicar. No hace falta V13.**
- Una migración SQL no puede aplicar `DetectorPan` (está en Java, con Luhn y separadores). Una migración Java de Flyway sería código
  nuevo de alto riesgo para el sábado, y además no puede tocar lo que ya está en el ledger.
- Depurar en el **constructor compacto** del agregado cubre de una vez las dos hidrataciones, los tres eventos, las vistas
  (`ServicioMetas.java:75`, `ServicioCuotas.java:83-85`) y las notificaciones.
- Una guarda en la **fábrica del asiento de puntos** cierra los eventos en vuelo y cualquier productor futuro: es el único camino de
  escritura del ledger (`ServicioPuntos.java:71` y el canje en `:134-135`).
- La fila vieja de `cofre.meta_ahorro` queda como está. Es mutable, no sale de su columna una vez corregida la proyección, y queda en el
  residual X-08.

### 3.2 X-02 · ¿El motivo KYC depurado pierde el código AML-04-LISTAS? **Sí: la alerta deja de crearse. ALTO, y es regresión de este paquete.**

**Antes y después:**
- **b36bd99:** `KycResuelto.motivo` = `r.motivo()` crudo. Si contiene "sancion", `alertaPorKyc` (`ServicioBackoffice.java:113`) crea
  `AML-04-LISTAS` con nivel `alto` (`:114`).
- **Ahora:**
  - `ServicioKyc.java:83` reemplaza el motivo **entero** por `[omitido: forma de PAN]` si tiene forma de PAN;
  - `:89` publica ese valor;
  - `OyentesBackoffice.java:42` se lo pasa a `alertaPorKyc`;
  - el predicado de texto da `false`, y **no se crea la alerta**.

**Qué se conserva y qué se pierde:**
- **Se conserva** el indicador estructurado: `verificacion_kyc.coincide_lista_sanciones` (`ServicioKyc.java:86`), la auditoría
  `"sanciones"` (`:88`) y la respuesta (`:90`).
- **Se pierde** la creación automática de la alerta, que es lo que ve el oficial de cumplimiento.
- **No hay otro código de cumplimiento afectado.** El único que deriva del KYC es AML-04. AML-01… salen de montos (`monitorearPago`),
  y la alerta no guarda el motivo, así que su visualización no depende del texto.

**Alcanzabilidad.** El simulador dice "Coincidencia en lista de sanciones", sin dígitos (`KycService.java:44`), así que la suite no lo
ve. Pero un proveedor real puede citar el identificador de la entrada de la lista o un número de documento. Un identificador de 13 a 19
dígitos pasa Luhn ~10 % de las veces y, con eso, la alerta se pierde en silencio.

**Desacuerdo.** Auditor-Claude lo deja en INFO porque está "declarado" (RK-2) y T-05b cubre el motivo real. Codex lo sube a ALTO. **Gana
ALTO**, por tres razones:
1. Es la pérdida de un control de cumplimiento, y la introduce el propio diff.
2. RK-2 la clasificó BAJO en **mi** plan. Me equivoqué: declarar una regresión de un control AML no la vuelve aceptable.
3. Ante la duda en cumplimiento prevalece la severidad mayor (CLAUDE.md §6).

T-05b prueba el motivo y el marcador en escenarios separados, así que no detecta la combinación.

**Corrección (preservando el código estructurado).** Se descartan dos alternativas:
- un puerto nuevo entre backoffice e identidad: es más código, y depende del orden de commit en un oyente asíncrono;
- codificar la clasificación dentro del texto del motivo: el control seguiría dependiendo de un texto.

Se elige agregar al evento el hecho estructurado, `Boolean coincideListaSanciones` (E-2). Es un cambio **aditivo** y compatible con los
eventos en vuelo: un JSON viejo sin el campo se deserializa con `null`, y entonces la regla vuelve al predicado de texto de siempre.
Con esto, la alerta nunca se crea **menos** que en b36bd99 para el mismo resultado del proveedor. La única excepción es un resultado
contradictorio (indicador `false`, motivo crudo que habla de sanciones **y** trae forma de PAN), que queda como residual INFO (§5).

### 3.3 X-03 · Logs → **ALTO preexistente; entra ahora (es barato)**

**Verifiqué los sitios en el código:**

| Sitio | Qué se escribe en el log |
|---|---|
| `ProcesadorPago.java:151` | `op.estado()` crudo del suiche. La copia en `mensaje_suiche.codigo_respuesta` sí queda acotada a 10 (`PersistenciaPagosJdbc.java:165`) |
| `RedactorLlmHttp.java:52` y `AdaptadoresExternosIdentidad.java:74` | `e.getMessage()` de un `RestClientException`, que trae el cuerpo de la respuesta (lo documenta el propio C-14, `EmisorTarjetasHttp.java:25-27`; Codex lo reprodujo con `MockRestServiceServer`) |
| `BcvHttp.java:53` | Relanza el `HttpClientErrorException` crudo, y `ServicioTasas.java:64`, `:86` y `:103` registran su `getMessage()` |
| `ManejadorErrores.java:68` | `getMostSpecificCause().getMessage()`, que en PgJDBC incluye `Detail: Key (col)=(valor)` |

**Descartados como fuga.** Los demás `log.*` con `getMessage()` reciben textos propios: `OpenBankingHttp.java:65-105` y
`SuicheHttp.java:45-81` ya traducen sus errores a `ErrorNegocio` o `SuicheSinRespuesta`, sin el cuerpo.

**Resolución.** Auditor-Claude lo deja en BAJO y Codex en ALTO. **Gana ALTO.**
- Es PAN en logs, la misma clase que C-14, que ya se corrigió para el emisor.
- El objetivo de este paquete es justamente R-02 ("todo texto externo se trata como no confiable", `arquitectura.md:131`), y CI-03
  no admite residuales de texto externo.
- La prueba de que hoy no hay cobertura es que MX4 sobrevive.
- Es preexistente, pero el arreglo son unas 6 líneas con un patrón ya auditado (C-14). Por eso entra ahora y no queda como residual.

### 3.4 X-04 · Nombres del titular → **ALTO preexistente; entra ahora**

**Hechos verificados:**
- `Usuario.nuevo` solo comprueba vacío y hace `trim` (`Usuario.java:41`, `:55-56`).
- Los cuatro nombres se guardan **en claro** (`PersistenciaIdentidadJdbc.java:44-45`; no son PII cifrada, a diferencia del correo y el
  teléfono).
- Se envían al **proveedor KYC** (`ServicioKyc.java:79`), que es un tercero.
- Salen en `/me` y en la sesión (`ServicioAcceso.java:182`, `:217`).

**La postura de Auditor-Claude** ("no van a eventos ni ledgers: residual menor") es cierta para el outbox, pero no se sostiene por tres
razones:
1. El oráculo CP-SEG-05 promete "ninguna columna con PAN".
2. El valor sale a un tercero.
3. **El alias de la cuenta (B3)**, que es la misma clase (texto del titular en una fila mutable que solo va a respuestas), entró por
   decisión del usuario (R02-02). Por coherencia, los nombres también.

Va con el mismo marcador (R02-01: sin errores nuevos en el contrato ni cambios en `FakeApi`). Un nombre legítimo nunca tiene 13 dígitos,
así que no hay falsos positivos. Un titular que escribe una tarjeta como nombre queda con el marcador y el KYC lo rechazará, que es lo
correcto.

### 3.5 X-06 · `codigoAutorizacion` en las respuestas → **MEDIO; se depura la proyección**

- **Qué cubre R02-03.** Acepta `codigo_autorizacion` como llave en su **fila** ("nunca llegan a outbox, ledgers ni casos"). La respuesta
  HTTP que la acepta explícitamente es solo la de `referenciaSuiche` (plan A9).
- **Qué necesita el valor crudo.** Solo la captura (`ProcesadorPago.java:100`, que lee la fila). Depurar la **vista**
  (`ServicioPagos.java:161`) con `sinPan` no rompe el protocolo ni la forma del contrato. Es una línea.
- **Por qué depurar y no documentar.** Documentarlo, como pide Auditor-Claude, ampliaría un residual que el usuario no aceptó. Codex
  plantea esta misma opción.

### 3.6 X-07 · Cuentas de 20 dígitos en descripción y alias → **se mide y se documenta; aceptar el residual: PENDIENTE DE USUARIO**

**Por qué no se ajusta ahora:**
- Eximir las cuentas de 20 dígitos (prefijo `01xx` o `0Nxx` con guiones) del detector **abre un hueco**. Un PAN de 16 dígitos con 4
  dígitos delante forma justo una "cuenta de 20" y pasaría entero, y ya no habría ninguna línea que lo viera.
- Enmascarar solo el tramo exige que `DetectorPan` devuelva posiciones. Es heurística nueva: habría que re-medir R4.8 y re-auditar, y
  no cabe antes del domingo (plan §3.3).

**Efecto.**
- Es solo cosmético: el movimiento se registra y las reglas del Cofre no leen la descripción (grep de Auditor-Claude; T-04 registra los
  dos movimientos).
- Hay un costo real de experiencia: la descripción de una transferencia bancaria suele traer la cuenta.

**Recomendación al usuario:**
1. **Aceptar el residual por escrito**, con la tasa medida y declarada en R-M y en las notas de contrato.
2. Para la Sesión 4, enmascarar por tramo, junto con la tokenización de R-L/R-O.

Si el usuario no lo acepta, la única alternativa segura antes del domingo es que la app muestre la cuenta enmascarada de la fila
(`ultimos4`) junto al marcador, sin tocar el detector. Eso es cambio de UI, de otro paquete.

### 3.7 X-05 · Notas de contrato → **MEDIO; entran ahora** (M-01; condición de cierre de CLAUDE.md §6).

### 3.8 Lo demás

- **RK-2:** queda reemplazado por X-02.
- **RK-3** (`clave_origen` del caso sin pago), **RK-5** (caracteres de control), **R-O ampliado** (R02-03), **clase C** (texto de
  operadores), **C-12** y **C-13** (residuales fijados en `TextoExternoFalsosPositivosTest`): están declarados y ningún auditor los
  objeta. Pasan a la lista de aceptación (§5).
- **Mutantes MX1-MX3 de Auditor-Claude:** mueren. Confirman que el oráculo por proyección de dígitos ve destinos que las aserciones
  directas no ven.

---

## 4. Fase E, ronda 2 (Carpintero) — mínima, con prueba y criterio por punto

**Reglas para toda la ronda:**
- **Sin migraciones.** No se crea V13 ni se edita ninguna.
- **No se toca:** `DetectorPan`/`TextoNoConfiable` (heurística y kernel), `DetectorPanTest`, `TextoNoConfiableTest`,
  `SinPanIntegracionTest` ni `CAMPOS_TEMPORALES` (el paquete CI está cerrado).
- **Conciliación intacta:** no se tocan `ServicioConciliacion`, `Conciliador`, `SuicheHttp` ni el emparejamiento. OE4 tiene que seguir
  en 500/500 con 0 duplicados.
- **Records:** solo cambia `KycResuelto`, con un campo aditivo (E-2).
- **Pruebas nuevas:** van en las clases de R-02 (`TextoExternoSinPanIntegracionTest`, `TextoExternoSinPanDominioTest`,
  `TextoExternoFalsosPositivosTest`) o en clases nuevas de prueba de adaptador.
- **Estímulos:** cada uno con un PAN de prueba público **distinto** de los 14 ya usados, con Luhn fijado. Los ganchos de los dobles se
  reinician en `finally`, y la limpieza se verifica fuera (`exigirLimpio`).
- **Orden de trabajo:** E-2 → E-1 → E-5 → E-3 → E-4 → E-6 → E-7/E-8 → E-9.

### E-1 · X-01 (ALTO) — el nombre de la meta se depura al hidratar y el ledger de puntos tiene su guarda

1. **`MetaAhorro` con constructor compacto:** `nombre = TextoNoConfiable.paraEvidencia(nombre, MAX_NOMBRE)` (`null` se conserva).
   - `crear` (`:28-53`) mantiene sus validaciones y mensajes. Como `paraEvidencia` es idempotente (el marcador no tiene dígitos), aplicarla
     dos veces no cambia nada.
   - Cubre `PersistenciaCofreJdbc.java:227` y `:344`, los tres eventos, las vistas y las notificaciones, sin tocar los adaptadores.
2. **Guarda del ledger** en `TransaccionPuntos.transferencia` (`TransaccionPuntos.java:45-47`, la única fábrica del asiento):
   `descripcion = TextoNoConfiable.paraEvidencia(descripcion, 200)` (`= V7 descripcion VARCHAR(200)`).
   - `ServicioPuntos.acreditar` (`:71-72`) publica `PuntosAcreditados` con la descripción **del asiento ya construido**, no con el
     parámetro.
   - Así quedan cubiertos los eventos en vuelo de antes del despliegue y el canje (`:134-135`).
3. **Pruebas:**
   - **T-09** (integración), `unaMetaGuardadaAntesDelCambioNoLlevaSuNombreConFormaDePanAlLedger`:
     - inserta con `JdbcClient` una fila de `cofre.meta_ahorro`, simulando la forma de HEAD, con un nombre con un PAN nuevo y un objetivo
       de $3,00;
     - hace un aporte manual que la cumple, por la API;
     - exige el marcador en `puntos.transaccion_puntos.descripcion` (los asientos del aporte y de la meta cumplida), en
       `AporteRegistrado` y `MetaCumplida` del outbox, en la notificación y en `GET` de la meta;
     - exige que el oráculo de dígitos encuentre el PAN **solo** en `cofre.meta_ahorro.nombre`, la fila legada;
     - en el `finally`: `UPDATE cofre.meta_ahorro SET nombre = 'T09-LIMPIA'` por `id_meta`, con la limpieza verificada fuera.
   - **T-09b** (integración): publica dentro de un `TransactionTemplate` un `AporteRegistrado` con el nombre crudo, simulando un evento
     en vuelo. Exige el marcador en el asiento y en `PuntosAcreditados`, y 0 celdas con el PAN fuera de lo permitido.
   - **U-6** (dominio):
     - `new MetaAhorro(…, "Tarjeta <PAN>", …).nombre()` da el marcador;
     - "Viaje en marzo" queda intacto;
     - `TransaccionPuntos.transferencia` con una descripción con PAN da el marcador;
     - con "Aporte de $999.999,99 a «Viaje 2027»", "Bono de racha x1,5" y "Pago puntual de tu TDC", el texto queda intacto.
4. **Criterio:** T-09, T-09b y U-6 en verde. U-26b, `CofreProtectorIntegracionTest` y T-07 siguen en verde. Mueren dos mutantes:
   **M-E1a** (sin el constructor compacto ⇒ falla T-09) y **M-E1b** (sin la guarda del asiento ⇒ falla T-09b).

### E-2 · X-02 (ALTO) — la alerta AML-04 decide con el indicador estructurado

1. **El evento:** `KycResuelto(long idUsuario, boolean aprobado, String motivo, Boolean coincideListaSanciones)`.
   - El campo va al final y en tipo **envuelto**, para que un evento en vuelo sin el campo se lea con `null`.
   - `ServicioKyc.java:89` publica `r.coincideListaSanciones()`. El motivo sigue depurado como hoy.
2. **El oyente** (`OyentesBackoffice.java:40-43`) llama a `alertaPorKyc(idUsuario, e.coincideListaSanciones(), e.motivo())` si
   `!e.aprobado() || Boolean.TRUE.equals(e.coincideListaSanciones())`.
3. **`ServicioBackoffice.alertaPorKyc`** (`:111-116`) crea `AML-04-LISTAS` si `Boolean.TRUE.equals(sanciones)` **o** si el motivo
   contiene "sancion", como hoy. Esto último es la vuelta compatible.
   - Misma regla, mismo nivel `alto` y misma `clave_origen` `aml:listas:<id>`. Es idempotente.
4. **Pruebas:**
   - **T-05c** (integración, **un solo** resultado del KYC): `KycFalso` con resultado `rechazado`, `sancionesForzado = true` (gancho
     aditivo) y motivo `"Coincidencia en listas de sanciones ref <PAN nuevo>"`. En la misma corrida tienen que darse:
     - el marcador en `verificacion_kyc.motivo_rechazo`, en `KycResuelto.motivo`, en la notificación y en la respuesta;
     - `coincideListaSanciones = true` en el outbox;
     - **exactamente una** alerta `AML-04-LISTAS` con nivel `alto` para ese usuario;
     - el oráculo de dígitos vacío.
   - **Control:** `sancionesForzado = false` y motivo `"Documento <PAN> ilegible"` ⇒ ninguna alerta AML-04. T-05 y T-05b siguen en
     verde.
   - **Compatibilidad** (sin BD): con el `EventSerializer` inyectado, el JSON viejo
     `{"idUsuario":1,"aprobado":false,"motivo":"Coincidencia en lista de sanciones"}` se deserializa a `KycResuelto` sin excepción y
     con el indicador en `null`. Con esa entrada, `alertaPorKyc` sigue creando la alerta (vuelta al texto).
   - Se confirma que la paridad por reflexión de `SinPanIntegracionTest` sigue en verde. El componente nuevo no es temporal, así que no
     se toca esa clase.
5. **Criterio:** todo lo anterior en verde. Mueren dos mutantes: **M-E2a** (`alertaPorKyc` vuelve a mirar solo el texto ⇒ falla T-05c)
   y **M-E2b** (el campo como `boolean` primitivo ⇒ hay que reportar qué hace la prueba de compatibilidad con Jackson 3.1.7). Si M-E2b no
   falla, se deja constancia del motivo en `-cambios.md`. Se repite M-A4.

### E-3 · X-03 (ALTO preexistente) — sin texto de terceros en los logs (patrón C-14)

1. **`ProcesadorPago.java:151`:** el estado se registra como `TextoNoConfiable.paraEvidencia(op.estado(), 20)`, por la fachada
   `pagos.dominio`. Así se quitan CR/LF y la forma de PAN. La rama `default` no cambia de comportamiento: el pago sigue
   `EN_VERIFICACION`.
2. **`RedactorLlmHttp.java:52` y `AdaptadoresExternosIdentidad.java:74`:** si la excepción es `RestClientResponseException`, se
   registra `"HTTP " + código`; si no, el nombre simple de la clase. **Nunca `getMessage()`.** El resultado funcional no cambia: el LLM
   usa el respaldo y el SMS no corta el flujo.
3. **`BcvHttp`:** `tasas`, `tasaHoy` e `inflacionPb` (salvo el 404, que sigue siendo `Optional.empty()`) traducen sus errores a
   `ErrorNegocio.servicioExterno` con texto propio y el código HTTP, como `OpenBankingHttp.java:99-105`. `ServicioTasas` no cambia: sigue
   cayendo a la última tasa guardada (`:57-68`).
4. **`ManejadorErrores.java:68`:** registra solo el SQLState (si la causa es `SQLException`) y la **primera línea** del mensaje (PostgreSQL
   pone `Detail:` en la siguiente) pasada por `paraEvidencia(…, 200)`. La respuesta `409 CONFLICTO` no cambia.
5. **Barrido:** el Carpintero lista en `-cambios.md` los 33 `log.*` de `main` con la excepción que puede llegar a cada uno. Todo
   `getMessage()` de una excepción que pueda traer el cuerpo de un tercero se trata igual. Lo que no cambie se justifica en una línea.
6. **Pruebas** (con `OutputCaptureExtension` de Spring Boot):
   - T-02 exige además que la salida capturada no tenga los dígitos de su PAN (así **MX4 muere**);
   - **T-10** (integración): el `SuicheFalso` con el gancho aditivo `estadoConsultaForzado` devuelve un estado desconocido con un PAN. El
     pago queda `EN_VERIFICACION`, y ni la salida ni `mensaje_suiche` tienen los dígitos;
   - **pruebas de adaptador** con `MockRestServiceServer` para el LLM (500 con un PAN en el cuerpo), el SMS (500) y el BCV (500 y 400):
     sin dígitos en la salida ni en el mensaje de la excepción, y con el resultado funcional de siempre;
   - **prueba unitaria de `ManejadorErrores`:** con un `DataIntegrityViolationException` cuya causa trae `Detail: Key
     (referencia_suiche)=(<PAN>)`, responde 409 y no deja dígitos en la salida.
7. **Criterio:** todo en verde. Mueren **MX4** (de Auditor-Claude, repetido) y **M-E3** (`RedactorLlmHttp` vuelve a `getMessage()` ⇒
   falla su prueba). En la suite completa (Windows y Linux), los PAN de todos los estímulos aparecen **0** veces, literales o por
   proyección de dígitos, como en el E6 de Auditor-Claude.

### E-4 · X-04 (ALTO preexistente) — nombres del titular

1. En `Usuario.nuevo`, **después** de la validación de vacío (`:41`): los cuatro nombres pasan por
   `TextoNoConfiable.paraEvidencia(trim, 60)` (`= V2 VARCHAR(60)`).
   - Si un nombre obligatorio queda vacío al quitarle los caracteres de control, se lanza la misma validación de siempre.
   - Los opcionales siguen como hoy: vacío ⇒ `null`.
2. No se cambia la hidratación de `Usuario`. Los nombres viejos no van a eventos ni a ledgers, así que caen en el residual X-08.
3. **Pruebas:**
   - **U-7** (dominio):
     - un PAN como `primerNombre`, `segundoApellido`, etc. da el marcador;
     - "María José", "D'Angelo", "Pérez-Rojas" y "Ñañez" quedan intactos;
     - los mensajes de validación no cambian.
   - **T-07** se amplía con un registro cuyo `primerNombre` es un PAN nuevo. Exige el marcador en `identidad.usuario.primer_nombre`, en
     `/me` y en la sesión, y en la solicitud que recibe el `KycFalso` (se captura en el doble). El oráculo de dígitos queda vacío.
4. **Criterio:** U-7 y T-07 en verde. Muere **M-E4** (sin la guarda ⇒ fallan U-7 y T-07). Los registros de la demo y de E2E no cambian:
   U-5 se amplía con los nombres de la demo y da 0 marcados.

### E-5 · X-06 (MEDIO) — `codigoAutorizacion` sale depurado en HTTP

1. `ServicioPagos.java:161`: `TextoNoConfiable.sinPan(p.codigoAutorizacion())`. El Carpintero confirma por grep que no hay otra
   proyección HTTP del campo; KPIs y backoffice no lo seleccionan (`PersistenciaKpisJdbc.java:30`). La fila y la captura no cambian.
2. **Prueba:** T-08 se amplía. Con `codigoAutorizacionForzado` igual a un PAN:
   - `POST /pagos-tdc`, `GET /pagos-tdc/{id}` y `GET /pagos-tdc` devuelven el marcador en `codigoAutorizacion`;
   - la fila conserva el valor crudo (R-O);
   - la captura se completa (el flujo no cambia);
   - `motivoRechazo` y `mensaje` no contienen sus dígitos.
3. **Criterio:** T-08 en verde. Muere **M-E5** (sin `sinPan` ⇒ falla T-08).

### E-6 · X-07 (BAJO) — medir y fijar el residual de las cuentas de 20 dígitos (sin cambiar el detector)

1. **Prueba:** `TextoExternoFalsosPositivosTest.residualRmUnaDescripcionOAliasConCuentaDe20DigitosQuedaConElMarcador`.
   - Semilla fija, 100 000 casos por forma, con las tres formas de H-03: contigua con códigos de banco reales, con guiones y alias.
   - Imprime `RESIDUAL_RM_20 …` con las tasas.
   - Exige que el residual **exista** (tasa > 0), como C-13. Si algún día cae a 0, alguien cambió el detector y tiene que decidirlo.
2. Se documenta la tasa en `docs/arquitectura.md` §8 (R-M), en `2026-11-26-s3-proteccion-datos.md` §7 y en la nota de contrato (E-7).
   Se dice expresamente por qué no se exime la forma (§3.6).
3. **Criterio:** prueba en verde y tasa reportada. `DetectorPan*` sin diff.

### E-7 · X-05 (MEDIO) — notas semánticas de contrato (M-01), sin cambiar la forma

- **`docs/contrato-api.md`:** "puede llegar como `[omitido: forma de PAN]`" en:
  - `primerNombre`…`segundoApellido` (`:42`, E-4);
  - `modelo` (`:45`, `:52`);
  - `proposito` del OTP (`:69`), con el máximo de 20 y el marcador cortado `[omitido: forma de P`;
  - `motivoRechazo` del KYC (`:80`);
  - `alias` (`:116`, `:120`);
  - `descripcion` de movimientos (`:121`), con la tasa de E-6;
  - `nombre` y `nombreMeta` de metas y ruta (`:131-149`);
  - `codigoAutorizacion` (`:239`, E-5) y `motivoRechazo` del pago (`:240`);
  - `descripcion` de puntos (`:256`);
  - y se extiende `:345` al caso de la diferencia `falta_suiche` (`ref. suiche [omitido: forma de PAN]`).
- **`docs/contrato-simuladores.md`:** qué hace el núcleo con la descripción del movimiento (`:94-95`), con el motivo del suiche (`:143`)
  y con el motivo y la referencia del KYC (`:191`). El indicador `coincideListaSanciones` pasa a ser la fuente de la alerta AML-04.
- **Criterio:** se contrastan las notas con las respuestas reales de T-02, T-04, T-05, T-07 y T-08. Tipos, nombres y códigos de error
  quedan sin cambios, y `FakeApi` no se toca (nunca emite un PAN).

### E-8 · Documentación existente

- **`docs/arquitectura.md`:**
  - tabla de eventos: `KycResuelto` con `coincideListaSanciones`;
  - R-02 `:131`: nombres del titular, hidratación de la meta y guarda del ledger de puntos, logs con el patrón C-14;
  - §8: R-O (`codigoAutorizacion` sale depurado en HTTP; `referenciaSuiche` sigue en R-O, A9) y R-M (tasa de E-6);
  - RK-2 queda cerrado.
  - **Opcional**, sin código: media frase en `:193` sobre la vuelta al crudo con `\uXXXX`. Cierra R4-H01/OBS-2 del paquete CI.
- **R8:** fila R-O de `2026-11-26-s3-stride-owasp.md` y `2026-11-26-s3-proteccion-datos.md` §4 y §7.
- **`-cambios.md`:** se agrega la §9 "Ronda 2" y se corrige `:219-221`.

### E-9 · Verificación (resultados reales, en `2026-11-27-r02-texto-externo-evidencias/*-r2.txt`)

- **Suite:**
  - Windows: `mvnw.cmd -B verify`;
  - Linux (`eclipse-temurin:21-jdk`, `--user 1000:1000`, `TZ=America/Caracas`, copia efímera **sin `backend/data`**), en el orden por
    defecto y en `reversealphabetical`;
  - se espera `294 + N` pruebas (N declarado), con 0 fallas, 0 errores y 1 omitida;
  - además: `ArquitecturaTest` 6/0, OE4 1/0 (500/500), las 4 clases de conciliación en verde, `SinPanIntegracionTest` 21/0 y
    `DetectorPanTest`/`TextoNoConfiableTest` sin diff y en verde.
- **Simuladores:** `mvnw.cmd -B -o verify` en verde. No se tocan.
- **Mutantes:** M-E1a, M-E1b, M-E2a, M-E2b (reportado), M-E3, MX4, M-E4 y M-E5, cada uno con su log. Se repiten M-A4 y M-B2, porque
  cambia el código vecino.
- **Criterios estáticos** (`git diff` / `git status`):
  - sin cambios en `src/main/resources/db/migration`;
  - `compartido/dominio/DetectorPan.java` y `TextoNoConfiable.java` sin diff en esta ronda;
  - el único record de `*/api/Eventos*.java` que cambia es `KycResuelto`;
  - `SinPanIntegracionTest.java` igual que en la ronda 4 de CI;
  - sin restos de sondas ni de mutantes en `backend/src`.
- **NO EJECUTADO**, con motivo, como en la ronda 1: E2E, Flutter, ZAP y Actions.

**Plazo:**
1. Fase E el sábado 2026-11-28 por la mañana (≈ 4-5 h).
2. Doble re-auditoría en paralelo el sábado por la tarde: Auditor-Claude ∥ Codex, solo sobre el diff de la ronda 2 y sin leerse.
3. Cierre de la ronda 2 el sábado por la noche.
4. Commit y push del usuario el domingo temprano, junto con la ronda 4 de CI (`2026-11-27-ci-cierre.md` R4.5), con margen para Actions
   antes del domingo a las 23:59.

**Corte.** Si el domingo a las 14:00 quedan abiertos E-3 o E-4, los dos ALTO **preexistentes**, la mesa le presenta al usuario la
aceptación **escrita** de ese residual, con su alcance. Es lo que admite la condición 2 de Codex y el §4.3 del plan. **E-1 y E-2 no se
recortan:** uno es irreversible en un ledger y el otro es una regresión de cumplimiento de este diff.

---

## 5. Residuales que el usuario deberá aceptar por escrito al cierre del paquete

Se presentan junto con el veredicto de la ronda 2. **Recomiendo aceptarlos todos.**

1. **R-O ampliado (R02-03):** `referencia_suiche`, `codigo_autorizacion`, `ref_cuenta_externa` y `ref_movimiento_externo` crudos en sus
   filas, y `referenciaSuiche` en las respuestas (A9). Nunca llegan a outbox, ledgers ni casos (T-01, T-08).
2. **X-07 · cuentas de 20 dígitos** reemplazadas por el marcador en la descripción y el alias, con la tasa de E-6. **PENDIENTE DE
   USUARIO** (§3.6).
3. **X-08 · filas mutables previas al despliegue:** no se sanean (sin V13; `backend/data` no se toca).
   - Verificado: ninguna vuelve a publicarse. `DispositivoRegistrado` sale solo al registrar (`ServicioAcceso.java:88`, `:112`),
     `MovimientoRegistrado` solo al insertar (`ON CONFLICT DO NOTHING`), `KycResuelto` solo al verificar, y el alias y los nombres solo
     van a respuestas.
   - La excepción es la meta, que E-1 cubre en la proyección.
   - Recomendación para la Sesión 4: un script de saneo revisado (Flyway Java) para las filas mutables.
4. **Resultado KYC contradictorio:** indicador `false` o ausente, con un motivo crudo que habla de sanciones y trae forma de PAN ⇒ sin
   alerta (§3.2). Es un caso marginal; la fuente autoritativa pasa a ser el indicador.
5. **Notificaciones de eventos en vuelo previos al despliegue** (`MetaCumplida`, `SelloRoto` con el nombre crudo): la notificación es
   una fila mutable y la cubre X-08. El ledger sí queda protegido (E-1.2).
6. **C-12 y C-13** (heurística del detector, fijada en `TextoExternoFalsosPositivosTest`), **RK-3**, **RK-5**, la **clase C** (texto de
   operadores del backoffice) y `ManejadorErrores.java:85` (`log.error` con la traza de una excepción inesperada). Tras E-3, ningún
   adaptador conocido deja escapar sin traducir una excepción con el cuerpo de un tercero.

## 6. Firmas

- Líder: consolidación de la ronda 1 de R-02, 2026-11-28. No edité código. Solo escribí este archivo y la sección "Ronda 4" de
  `2026-11-27-ci-cierre.md`.
- Ningún agente aprobó su propio trabajo. Los dos auditores declaran que no leyeron el informe del otro.
- Para el Carpintero: este cierre es la lista de la Fase E. Nada fuera de E-1…E-9 sin avisar a la mesa.

---

# Rondas 2 y 3 — cierre (Fase D, veredicto final del paquete)

**Fecha:** 2026-11-28 · **Copia:** `C:\dev\Fintech`, rama `s3-entrega`, HEAD `34a940c`, diff sin commit (compartido con la ronda 4 de CI,
M-02). Modo autónomo (UI-15): el usuario todavía no respondió nada de lo que aquí queda pendiente.
**Insumos:**
- `-decisiones.md`: R02-01…R02-04 y M-01…M-04.
- `-cambios.md` §9 (ronda 2: E-1…E-9, N = 16, 310 pruebas) y §10 (ronda 3, mínima, por M-03: 5 pruebas nuevas, 315).
- `-auditoria-claude.md`: ronda 2, **APROBADO CON OBSERVACIONES condicionado** (H2-01 y H2-02 MEDIO, 3 BAJO, 2 INFO); ronda 3,
  **APROBADO CON OBSERVACIONES** (H3-01 y H3-02 BAJO, H3-03…H3-07 INFO).
- `-auditoria-codex.md`: ronda 2, **RECHAZADO** (H-R2-01 ALTO preexistente, 2 MEDIO, 2 BAJO); ronda 3, **APROBADO CON OBSERVACIONES**
  (H-R3-01…H-R3-03 BAJO).
- `2026-11-27-ci-cierre.md` "Ronda 4" (R4.4: OBS-1…OBS-6; R4.5: un solo commit con R-02).
- Los dos auditores declaran, en las dos rondas, que no leyeron la ronda equivalente del otro antes de su veredicto.

**Contrastado en el código por el Líder** (rutas bajo `backend/src/main/java/ve/impulsatech/ahorramas/`):
- AML-04: `backoffice/aplicacion/ServicioBackoffice.java:119-123` y `backoffice/adaptador/entrada/eventos/OyentesBackoffice.java:40-43`.
- KYC: `identidad/aplicacion/ServicioKyc.java:79-90` y `identidad/adaptador/salida/externos/AdaptadoresExternosIdentidad.java:39-53`. Solo
  `primerNombre` y `primerApellido` van al proveedor, en mayúsculas, y el indicador llega como `Boolean`, que puede ser `null`.
- `consolidacion/adaptador/entrada/programador/SincronizacionProgramada.java:33`.
- Documentos: `docs/arquitectura.md:131`, `:193` y `:231-237`; `docs/contrato-api.md:54-61`; la fila T-14 de
  `2026-11-26-s3-stride-owasp.md:147`.
- Prueba: `backend/src/test/java/ve/impulsatech/ahorramas/TextoExternoSinPanIntegracionTest.java:503-506` y `:520-540`.

## RC.1 Hallazgos unificados de las rondas 2 y 3 (deduplicados por archivo:línea y regla)

| ID | Origen (severidad declarada) | Severidad final | Archivo:línea | Regla | Estado |
|---|---|---|---|---|---|
| **Y-01** | Codex H-R2-01 (ALTO, preexistente) · Claude H2-01 (MEDIO) | **ALTO** (M-03: en seguridad prevalece la mayor) | `pagos/aplicacion/ServicioConciliacion.java:259-263`, `:273-276`; `compartido/infraestructura/BaseDatosEmbebidaConfig.java:30-36`; `docker-compose.yml:7-8` | R-02 (logs), precedente C-14 | **Cerrado en la ronda 3**, verificado por los dos. Los WARN registran la clase o el `ErrorNegocio` depurado y el servidor corre con `terse`. T-11 cubre las dos ramas, SONDA-RK5 pasa en Windows y Linux, mueren M3-1a/b/c y MA3, y OE4 da 1/0 |
| **Y-02** | Claude H2-02 (MEDIO) | MEDIO | `OyentesBackoffice.java:42` | AML-04, AGENTS §3 (test faltante) | **Cerrado** con T-05d. Mueren MX5 y MA4 |
| **Y-03** | Codex H-R2-02 (MEDIO) | MEDIO | `ServicioBackoffice.java:119-123` | AML-04, contrato §4 | **Cerrado (M-03):** `true` y `false` deciden; solo `null` recurre al texto. Lo fija T-05e, y mueren M3-2a/b/c |
| **Y-04** | Codex H-R2-03 (MEDIO, preexistente) · Claude H2-03 (BAJO) | **MEDIO** (ledger append-only, R-10) | `pagos/aplicacion/ProcesadorPago.java:93`, `:116`, `:137`, `:177`, helper `:168-169` | R-02, R-10 | **Cerrado en código** en las 4 escrituras de `mensaje_suiche`. La prueba contra la BD solo cubre la consulta: queda Z-01 |
| **Y-05** | Claude H2-04 (BAJO) · Codex H-R2-04 (BAJO) | BAJO | `identidad/dominio/Usuario.java:107-114`; `docs/contrato-api.md:59-61` | Contrato §1.1 | **Documentado y fijado por T-12.** La alternativa `400 VALIDACION` la decide el usuario (M-04) |
| **Y-06** | Claude H2-05 (BAJO) · Codex H-R2-05 (BAJO) | BAJO | `docs/contrato-api.md:35-41`, `:55-61`, `:99-101`; `docs/contrato-simuladores.md:208-213` | CLAUDE.md §0.7 | **Cerrado en la ronda 3**; lo confirman los dos |
| Y-07 | Claude H2-06 (INFO) | INFO | `puntos/dominio/TransaccionPuntos.java:20`, `:56-60` | R-10 | Residual. Hoy la única construcción es la fábrica. Sesión 4: mover la guarda al constructor compacto |
| **Z-01** | Claude H3-01 (BAJO) | BAJO | `ProcesadorPago.java:93`, `:116`, `:177`; T-10 | R-10, AGENTS §2.G | **Residual de prueba** (MA1 y MA2 sobreviven). El código es correcto, y el peor caso de una regresión es RK-R2-1: 10 caracteres, nunca un PAN. Se declara en T-27 (retoque RT-4) y T-10b pasa a la Sesión 4 |
| **Z-02** | Claude H3-02 (BAJO) · Codex H-R3-02 (BAJO) | BAJO | `docs/arquitectura.md:131`; `2026-11-26-s3-stride-owasp.md:147` (T-14) | CLAUDE.md §0.7 | **Retoque trivial** (RT-1b, RT-3). Precisión del Líder: la frase "reenvía al de la aplicación" está en `arquitectura.md:131`, no en T-14. El problema de T-14 es otro, el que señala Codex: su "**Queda:**" sigue dando por abierto el log de integridad de `ManejadorErrores.java:68`, que se cerró en la ronda 2. El resto de ese "Queda" (`SincronizacionProgramada.java:33`, `/error`) **sigue vigente** y no se toca |
| **Z-03** | Codex H-R3-01 (BAJO) · Claude: dio el contrato por veraz | BAJO | `docs/arquitectura.md:131`; `docs/contrato-api.md:59-61` | R-02, M-04, AGENTS §2.C | **Retoque trivial** (RT-1a, RT-2). Ver el desacuerdo D-2 |
| **Z-04** | Codex H-R3-03 (BAJO) · Claude H3-03 (INFO) | BAJO (prevalece la mayor; es un comentario) | `TextoExternoSinPanIntegracionTest.java:505-506`, `:536` | M-03, AGENTS §2.G | **Retoque trivial** (RT-5) |
| Z-05 | Claude H3-04 (INFO) | INFO | Este cierre, §5.4 | CLAUDE.md §6 | **Cerrado aquí:** §5.4 queda reescrito en RC.4 |
| Z-06 | Claude H3-05, H3-06, H3-07 (INFO) | INFO | `ServicioConciliacion.java:262`, `:275`; `SinPanIntegracionTest.java:475`; `TextoExternoSinPanIntegracionTest.java:1024-1026` | — | Sin acción. H3-05: MA5 es equivalente; es defensa en profundidad. H3-06: confirma RK-R3-2; el literal sale de una prueba, y el núcleo usa parámetros. H3-07: mejora opcional de la espera de T-11, para la Sesión 4 |

## RC.2 Desacuerdos entre auditores y su resolución

- **D-1 · Y-01: Claude MEDIO, Codex ALTO.** M-03 lo resolvió antes de la ronda 3: en seguridad, con duda razonable, prevalece ALTO
  (CLAUDE.md §6). Lo ratifico. Es la misma clase que X-03, que fue ALTO en la ronda 1, y el pago atascado repetía la línea en cada ciclo.
- **D-2 · Z-03: Claude dio por veraces los destinos de los nombres; Codex abre un BAJO.** Los dos tienen parte de razón:
  - `docs/contrato-api.md:55-58` es exacto, como verificó Claude: "`primerNombre` y `primerApellido` salen además en la `Sesion`, en
    `GET /me` y en la solicitud al proveedor KYC (los otros dos no salen)".
  - En cambio, `docs/arquitectura.md:131` dice "los cuatro nombres del titular, que además van al proveedor KYC", y el código solo envía
    dos (`ServicioKyc.java:79`; `AdaptadoresExternosIdentidad.java:39-40`, en mayúsculas). Además, la frase del recorte en
    `contrato-api.md:59-61` vuelve a generalizar: "y sale en la `Sesion`, en `/me` y hacia el KYC".
  - **Resolución:** confirmo el BAJO documental de Codex, que se corrige con RT-1a y RT-2. No afecta a los datos ni al comportamiento.
- **D-3 · Y-04: Claude BAJO, Codex MEDIO.** Prevalece MEDIO, porque es un ledger append-only. Se corrigió en la ronda 3, así que no
  cambia el veredicto.
- **D-4 · Z-04: Claude INFO, Codex BAJO.** Prevalece BAJO. Es un comentario de prueba y se corrige como retoque.

## RC.3 Veredicto FINAL del paquete R-02: **APROBADO CON OBSERVACIONES (doble)**, pendiente de la aceptación escrita del usuario

- **Las dos auditorías de la ronda 3 cierran sin bloqueantes:** Auditor-Claude con 0 CRÍTICO, 0 ALTO, 0 MEDIO y 2 BAJO; Codex con
  0 CRÍTICO, 0 ALTO, 0 MEDIO y 3 BAJO. Ninguno leyó al otro antes de su veredicto.
- **Los dos auditores verificaron el fix de todos los bloqueantes del paquete:** X-01…X-04 (de la ronda 1, cerrados en la ronda 2) e
  Y-01 (de la ronda 2, cerrado en la ronda 3). También están cerrados todos los MEDIO: X-05, X-06, Y-02, Y-03 e Y-04.
- **R02-02 se cumplió sin recorte:** R3 (los textos del titular) entró completo. El corte del domingo a las 14:00 (§4, "Corte") **no hizo
  falta**, porque E-3 y E-4 cerraron en la ronda 2.
- **Evidencia ejecutada (real, de dos corridas independientes):**
  - el Carpintero (`-evidencias/*-r3.txt`) y Auditor-Claude (en su propio snapshot) obtienen **315/0/0/1** en Windows y en Linux
    (`eclipse-temurin:21-jdk`, usuario 1000, `TZ=America/Caracas`), con el orden por defecto y con el inverso;
  - `ArquitecturaTest` 6/0, OE4 1/0 (500/500, 0 duplicados), las 4 clases de conciliación en verde y `SinPanIntegracionTest` 21/0;
  - los barridos de los dos encuentran 0 PAN de estímulo en la salida completa de las tres corridas;
  - mutantes: mueren los 9 del Carpintero. De los de Auditor-Claude mueren los del riesgo principal (MA3, MA4); sobreviven MA1 y MA2
    (Z-01) y MA5, que es equivalente;
  - no hay migraciones (sigue V12), `DetectorPan`/`TextoNoConfiable` no tienen diff y R-10 no tiene `UPDATE` ni `DELETE`.
- **Confianza.** Codex no corrió Maven ni PostgreSQL, porque su sandbox es de solo lectura. Verificó en el código, con JShell y sobre la
  evidencia de la mesa. La ejecución integrada la respaldan las dos corridas independientes de arriba.
- **Por qué no es `APROBADO` a secas:** quedan BAJO e INFO abiertos, y residuales que el usuario debe aceptar por escrito (CLAUDE.md §6).
- **NO EJECUTADO** en las tres rondas, con su motivo:
  - `scripts/prueba_e2e.py` y `flutter run`: requieren 8080/8090;
  - Flutter: el paquete no toca `mobile/`;
  - ZAP/DAST y GitHub Actions: dependen del push del usuario.

## RC.4 Residual §5.4 reescrito (M-03; sustituye al texto de §5.4)

> **4. AML-04 decide por el indicador estructurado del proveedor.** Es la decisión M-03, así que ya no es un residual del lado seguro.
> - `coincideListaSanciones = true` ⇒ una `AML-04-LISTAS` de nivel `alto`, con el KYC rechazado **o aprobado** (T-05b, T-05c, T-05d).
> - `false` ⇒ **ninguna** alerta, aunque el motivo hable de sanciones, tenga o no forma de PAN (T-05e). Es **comportamiento decidido**:
>   el resultado estructurado del proveedor es la fuente autoritativa. Así, un negativo explícito no ocupa la `clave_origen`
>   `aml:listas:<id>` de un positivo posterior.
> - `null` ⇒ decide el texto del motivo ("sancion"). Solo es por compatibilidad con los eventos en vuelo serializados antes de que
>   existiera el campo (prueba de compatibilidad E-2).
> - **Residual que queda (marginal):** el proveedor responde **sin** el indicador (`null`, que el puerto admite:
>   `AdaptadoresExternosIdentidad.java:53`) y con un motivo que habla de sanciones **y** tiene forma de PAN. El motivo llega ya
>   reemplazado por el marcador, así que no hay alerta. Si además el KYC sale aprobado, el oyente ni siquiera invoca la regla
>   (`OyentesBackoffice.java:42`). El simulador siempre emite el indicador (`KycService.java:44`).
> - **Mitigación para la Sesión 4:** tratar un indicador ausente como fallo cerrado (revisión manual o error de integración), no como
>   "sin coincidencia".

## RC.5 Retoque trivial declarado (antes del commit; CLAUDE.md §6, "textos, comentarios")

La mesa puede despacharlo **directo**, sin una nueva doble auditoría, siempre que lo declare.
- **Quién:** lo ejecuta el **Carpintero**, porque la prueba es código fuente. Lo registra en `-cambios.md` §11 "Retoque declarado", con
  el `git diff` de esas líneas.
- **Condiciones:** solo cambian prosa y comentarios. No cambia ningún campo, tipo, código de error, aserción ni línea ejecutable. Si el
  diff toca algo más, deja de ser trivial y vuelve a doble auditoría.
- **Verificación mínima:** `cd backend && mvnw.cmd -B -o test -Dtest=TextoExternoSinPanIntegracionTest` (18/0).

| # | Hallazgo | Archivo | Texto |
|---|---|---|---|
| RT-1a | Z-03 | `docs/arquitectura.md:131` | "y los cuatro nombres del titular, que además van al proveedor KYC" → "y los cuatro nombres del titular (solo `primerNombre` y `primerApellido` van además al proveedor KYC, en mayúsculas)" |
| RT-1b | Z-02 | `docs/arquitectura.md:131` | "así que su propio log, que el binario embebido reenvía al de la aplicación, omite el `DETAIL`" → "así que su propio log omite el `DETAIL` (en Windows el binario embebido lo reenvía al de la aplicación; en Linux, como en CI, no llega a la salida y T-11 fija el ajuste con `SHOW`: RK-R3-5)" |
| RT-2 | Z-03 | `docs/contrato-api.md:59-61` | "(y sale en la `Sesion`, en `/me` y hacia el KYC)" → "(y, si es `primerNombre` o `primerApellido`, sale así en la `Sesion`, en `/me` y hacia el KYC)" |
| RT-3 | Z-02 | `2026-11-26-s3-stride-owasp.md:147` (T-14) | Después de "que en PostgreSQL puede incluir la cédula de la clave violada;", agregar "*(cerrado por `2026-11-27-r02`, ver la actualización al final de esta celda)*". Después de "ya no lleva el `DETAIL` con los valores de la fila", agregar "(en Windows el binario embebido lo reenvía al log de la aplicación; en Linux no llega a la salida, RK-R3-5)". No tocar `SincronizacionProgramada` ni `/error`, que siguen abiertos |
| RT-4 | Z-01 | `2026-11-26-s3-stride-owasp.md:130` (T-27) | Agregar una frase: "Prueba contra la BD solo para la consulta (T-10); autorización, captura y reverso quedan fijados por la revisión del código y el helper (`ProcesadorPagoCodigoMensajeTest`); T-10b queda para la Sesión 4 (H3-01)" |
| RT-5 | Z-04 | `TextoExternoSinPanIntegracionTest.java:505-506` y `:536` | Javadoc: "T-05b (RK-2, M-03): el motivo real de sanciones se conserva intacto; la alerta `AML-04-LISTAS` la crea el indicador `coincideListaSanciones = true`". Línea `:536`: "// T-05b (M-03): la alerta AML por listas la decide el indicador (true); el motivo real no se toca" |

**Lo que no es trivial queda como residual,** porque necesita código o pruebas nuevas:
- T-10b, con el gancho `codigoRespuestaForzado` (Z-01);
- el complemento de T-12 con cuatro valores distintos y el JSON del adaptador (Codex H-R3-01);
- la marca propia de T-11 (H3-07);
- la guarda en el constructor de `TransaccionPuntos` (Y-07);
- `400 VALIDACION` para los nombres largos (M-04).

## RC.6 PENDIENTE DE USUARIO (tabla única)

Lo que el usuario tiene que aceptar por escrito o decidir. "Aceptar" quiere decir: residual declarado en esta entrega, con la mejora
indicada para la Sesión 4.

| # | Qué es | Recomendación del Líder |
|---|---|---|
| P-1 | **R-O ampliado (R02-03).** Las llaves de protocolo (`referencia_suiche`, `codigo_autorizacion`, `ref_cuenta_externa`, `ref_movimiento_externo`) quedan crudas en sus filas, y `referenciaSuiche` en las respuestas (A9). Nunca llegan a outbox, ledgers, casos ni logs, y `codigoAutorizacion` sale depurado en HTTP | **Aceptar.** Sesión 4: tokenización, junto con R-L |
| P-2 | **E-6 / X-07, cuentas de 20 dígitos.** Una descripción o un alias que trae una cuenta se reemplaza entero por el marcador: 95,67 % de las veces contigua, 68,22 % con guiones y 95,60 % en alias. Es cosmético: el movimiento se registra y el Cofre no lee la descripción | **Aceptar.** Sesión 4: enmascarar solo el tramo |
| P-3 | **C-12 y C-13.** Residuales de la heurística del detector, fijados en `TextoExternoFalsosPositivosTest` | **Aceptar**. El detector no se cambia antes del domingo |
| P-4 | **M-04, nombres de más de 60 caracteres.** Hoy responden `201` y se recortan a 60 (documentado, T-12). La alternativa es `400 VALIDACION` | **Aceptar el recorte ahora y corregir después** (Sesión 4: `400 VALIDACION`, como `MetaAhorro.crear`). Cambiarlo hoy exige código, prueba y otra doble auditoría, sin margen antes del domingo |
| P-5 | **§5.4 reescrito (RC.4).** Con `false` no hay alerta, por decisión. Queda el caso marginal "indicador ausente + motivo con forma de PAN", que tampoco alerta | **Aceptar.** Sesión 4: indicador ausente = fallo cerrado |
| P-6 | **X-08 y §5.5.** Las filas mutables anteriores al despliegue no se sanean (no hay V13 y `backend/data` no se toca). Las notificaciones de eventos en vuelo llevan el nombre crudo. El ledger sí está protegido | **Aceptar.** Sesión 4: saneo revisado (Flyway Java) |
| P-7 | **Logs residuales.** Pueden citar el mensaje: las trazas de excepciones inesperadas (`ManejadorErrores:85`, `WorkerPagos:44`, `CierreDiarioCofre:31`) y `SincronizacionProgramada:33`. Con `terse`, el servidor todavía registra `ERROR` y `STATEMENT`, sin los valores ligados, y un PostgreSQL de despliegue debe configurarse igual (RK-R3-2). En Linux el log del servidor no se ve en la salida (RK-R3-5) | **Aceptar.** Sesión 4: máscara de PAN en el *layout* de Logback |
| P-8 | **RK-R3-3.** Un `mensaje_suiche.codigo_respuesta` sin forma de PAN se guarda acotado a 10 caracteres, no como etiqueta fija | **Aceptar.** Sesión 4: lista permitida de estados |
| P-9 | **Z-01 / H3-01.** De las 4 escrituras en `mensaje_suiche`, solo la consulta tiene prueba contra la BD (MA1 y MA2 sobreviven) | **Aceptar**, con la declaración RT-4, y **corregir después** (T-10b) |
| P-10 | **Retoque trivial RT-1…RT-5.** Cubre Z-02, Z-03 y Z-04, los BAJO documentales de los dos auditores | **Corregir ya**, antes del commit, como retoque declarado (RC.5). No hace falta aceptar ningún residual |
| P-11 | **RK-3, RK-5, la clase C, Y-07 y los INFO de Z-06** | **Aceptar**. No afectan a dinero ni a estados |
| P-12 | **Paquete CI, OBS-1…OBS-6** (`2026-11-27-ci-cierre.md` R4.4) | **Aceptar**. Es una decisión aparte, aunque va en el mismo commit |
| P-13 | **Commit y push.** Un solo commit con la ronda 4 de CI y R-02, ya con el retoque RC.5. Se limita a `backend/src`, `docker-compose.yml`, `docs/arquitectura.md`, los dos contratos y los artefactos de los dos paquetes en `docs/auditorías/`. `mobile/`, `DESIGN.md` y `README.md` son del paquete de UI, que sigue en auditoría, y este veredicto no los cubre | **Autorizar**, después de P-10. Que Actions quede en verde (`ci` y `devsecops`) cierra el NO EJECUTADO de los dos paquetes |

## RC.7 Estado y siguiente paso

- **Estado del paquete R-02:** `APROBADO CON OBSERVACIONES` (doble). Queda **cerrado** cuando se cumplan tres condiciones:
  1. el retoque RC.5 está aplicado y declarado en `-cambios.md` §11;
  2. el usuario acepta por escrito P-1…P-9, P-11 y P-12, o pide corregir alguno, lo que abriría una ronda nueva;
  3. el usuario hace commit y push (P-13), y `ci` y `devsecops` quedan en verde en GitHub Actions. Un hallazgo real de ZAP no se
     resuelve relajando `.zap/reglas.tsv`.
- **Nada de esto se ejecuta sin permiso explícito del usuario** (CLAUDE.md §9). La mesa le presenta RC.6 al usuario cuando despierte.

## RC.8 Firmas

- Líder: consolidación de las rondas 2 y 3 y veredicto final de R-02, 2026-11-28. No edité código. Solo escribí esta sección de este
  archivo, y las secciones anteriores quedan intactas.
- Ningún agente aprobó su propio trabajo. Los dos auditores declaran, en cada ronda, que no leyeron el informe del otro.
