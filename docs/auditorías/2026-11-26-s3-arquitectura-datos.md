# 2026-11-26-s3 · Arquitectura de datos (analítica / big data; blockchain)

| Campo | Valor |
|---|---|
| Proyecto | Ahorra+ · Impulsa Tech, C.A. |
| Rebanada | R8 · redacta el Carpintero-E (documentación, U-02) |
| Estado | `R8 FINAL (2026-11-27, con la Ola 3 local y H-17)`, lista para revisión de Auditor-Claude (plan R8). No se autoaprueba |
| Regla de cifras | Los volúmenes son **supuestos rotulados** derivados del documento de concepto, **nunca datos medidos**: no hay usuarios reales (`PRODUCT.md`, *Evidence on Hand*) |

**Base de las referencias:** árbol de trabajo al 2026-11-27 (~13:40 −04), releído para esta versión. Las migraciones
aplicadas no cambian; las líneas de `application.yml` se re-citaron contra la versión actual (R6/U-20 la reordenaron). Los
controles de seguridad y los riesgos residuales de los datos viven en `2026-11-26-s3-stride-owasp.md` (§5 y §6) y
`2026-11-26-s3-proteccion-datos.md`; aquí solo se recoge lo que toca la arquitectura de datos.

Rutas abreviadas: `…/` = `backend/src/main/java/ve/impulsatech/ahorramas/`; `mig/` = `backend/src/main/resources/db/migration/`.

---

## 1 · Estado actual (verificado en código)

| Pieza | Implementación | Evidencia |
|---|---|---|
| OLTP | Un PostgreSQL 17 con **un esquema por módulo** (`auditoria`, `identidad`, `consolidacion`, `boveda`, `pagos`, `perfilia`, `cofre`, `puntos`, `backoffice`, `notificaciones`); SQL explícito con `JdbcClient`; montos `BIGINT` en céntimos | `mig/V1__esquemas_y_auditoria.sql:7-16`; `docs/arquitectura.md:20` |
| Ledgers append-only | Aportes, historial de pagos, mensajes al suiche, reporte mensual, asientos de puntos y auditoría con triggers que impiden UPDATE/DELETE; partida doble con *constraint trigger* diferido | `mig/V4__pagos.sql:81-82`, `:94-95`; `mig/V6__cofre_protector.sql:76-78`, `:140`; `mig/V7__puntos.sql:71-73`, `:95`; `V1:63-68` |
| Eventos / outbox | Eventos de dominio persistidos por Spring Modulith en `event_publication` (misma transacción, reintento al reiniciar con `republish-outstanding-events-on-restart: true`) | `backend/src/main/resources/application.yml:20-25`; `docs/arquitectura.md:19`, `:56-70`. **Lección del incidente del 2026-11-27** (`2026-11-26-s3-contexto-mesa.md` §8): un arranque accidental sobre la BD de la demo **pudo** reprocesar eventos pendientes; la inspección de una copia dio 593 filas, 0 pendientes y **0 reprocesados**. El reintento al reiniciar es correcto en producción, pero obliga a que ningún arranque de prueba toque una BD persistente |
| Auditoría WORM (simulada) | `auditoria.evento` con cadena SHA-256 sellada por trigger y verificable desde el backoffice | `V1:32-68`; `…/compartido/auditoria/AuditoriaJdbc.java:58` |
| KPIs | Calculados **sobre el OLTP** a demanda (`GET /api/v1/backoffice/kpis`), leyendo pagos, mensajes y transiciones de una ventana (máx. 92 días). **S3 (U-26):** tasas y percentiles con **aritmética entera** (`tasaPb` = `floorDiv(20 000·n + d, 2·d)`, HALF_UP para conteos no negativos, rango validado) y tasas en `Long` (pueden superar 10 000 Pb), con las mismas cifras que antes en el GET autenticado | `…/pagos/adaptador/salida/persistencia/PersistenciaKpisJdbc.java:28-58`; `…/pagos/dominio/CalculadoraKpis.java:85-92`, `:100`; `…/pagos/api/KpisApi.java:40`, `:54`; `docs/contrato-api.md:349-357`; `docs/auditorías/2026-11-26-s3-evidencias/kpis/kpis-r2-get-kpis-30d.json.txt`. Residual: `tasaReversosPb` cuenta reversos sin captura y el tablero la rotula "reversados ÷ capturados" (STRIDE R-X1) |
| Reporte mensual | Espejo de Impacto congelado una vez al cierre de mes | `mig/V6__cofre_protector.sql:125`, `:140` |
| Ledger de puntos | Asientos append-only con partida doble; **S3 (U-26b):** el texto del bono es entero y es-VE (`×1,25`); las filas anteriores conservan `x1.25` porque el ledger es inmutable. **S3 (U-10):** las consultas de reglas se ordenan por `id_regla`, lo que hace determinista qué aporte recibe el bono diario | `mig/V7__puntos.sql:71-73`, `:95`; `…/compartido/dominio/Montos.java:38`; `…/cofre/adaptador/salida/persistencia/PersistenciaCofreJdbc.java:207`, `:213`. Residuales: multiplicador que trunca (U-23) y textos mezclados (P-01) — STRIDE R-J, R-V |
| Datos de IA | Evaluaciones, recomendaciones (estatus `propuesta/aceptada/rechazada/expirada`), distribución sugerida; versión honesta del modelo (`reglas-1.2 / sim-llm-1.0`, U-01) | `mig/V5__perfil_ia.sql:22-72`; `mig/V11__version_modelo_honesta.sql` |
| Conciliación | Archivo de liquidación con estatus `recibido / procesado / con_diferencias / hash_invalido` (cuarentena, U-14). **S3 (U-21, U-28):** con hash válido el archivo se valida sin coerción (enteros exactos, cabecera coherente, fecha `yyyy-MM-dd` exacta e igual a la pedida, referencias sin forma de PAN) antes de escribir nada; la `referencia` se valida como UUID canónico (**U-31**) | `mig/V12__liquidacion_cuarentena.sql:15`; `…/pagos/adaptador/salida/externos/SuicheHttp.java:126-155`, `:236-268`; `…/pagos/aplicacion/ServicioConciliacion.java:67-86`. Residuales: R-E, R-F, R-H, R-K, R-N de STRIDE |
| Evidencia sin PAN | Ningún texto externo con forma de PAN (según `DetectorPan`, con su residual heurístico aceptado, STRIDE R-L) llega a `auditoria.evento`, `historial_estado_pago`, `event_publication` ni a los casos del backoffice (marcador `[omitido: forma de PAN]`) | `…/pagos/dominio/TextoNoConfiable.java:23`, `:30-46`; `…/pagos/aplicacion/ProcesadorPago.java:188-191`; barrido de toda la BD en `backend/src/test/java/ve/impulsatech/ahorramas/SinPanIntegracionTest.java:295`. Para la zona analítica propuesta (§2), esto significa que la ingesta desde el outbox ya no hereda texto externo con forma de PAN |

**No existe hoy:** almacén analítico, *data lake*, CDC, catálogo de datos ni política de retención automatizada
(el plan de certificación marca la retención "por definir", control 8.15). Para un MVP académico, los KPIs sobre el
OLTP bastan; el límite aparece con volumen (consultas analíticas compitiendo con los pagos).

## 2 · Propuesta analítica (diseño, no implementado)

```mermaid
flowchart LR
  OLTP[("PostgreSQL OLTP<br/>esquemas por módulo")]
  OUT[("event_publication<br/>(outbox)")]
  CDC["Captura de cambios<br/>(CDC del WAL o lector del outbox)"]
  SEU["Seudonimización en la ingesta<br/>id_usuario → idSeudonimo; PII fuera"]
  BR[("Bronce<br/>eventos crudos seudonimizados, inmutables")]
  PL[("Plata<br/>hechos limpios: pago, aporte, regla, recomendación")]
  OR[("Oro<br/>KPIs, cohortes, monitoreo IA, AML")]
  BI["Tablero KPIs / backoffice / reportes"]
  OLTP --> OUT --> CDC --> SEU --> BR --> PL --> OR --> BI
```

**Decisiones y porqué:**

1. **Fuente = outbox / CDC, no consultas al OLTP.** Los eventos ya existen y son transaccionales (no se pierden ni se
   duplican si el consumidor es idempotente por `clave_origen`, patrón ya usado en el núcleo). Así la analítica no
   carga la base de pagos.
2. **Seudonimizar en la ingesta.** La zona analítica nunca recibe cédula, nombres, correo ni teléfono; usa el mismo
   `id_seudonimo` que ya aísla al LLM (`mig/V2__identidad.sql:22`). Reidentificar exige pasar por el núcleo (control de
   acceso + auditoría). Cumple minimización (ISO/IEC 27701, plan de certificación 5.34).
3. **Capas bronce → plata → oro** (arquitectura *medallion*): bronce inmutable y reprocesable, plata con esquema y
   calidad, oro con agregados por caso de uso. Se elige por trazabilidad (cada KPI se reconstruye desde el evento).
4. **Tecnología por etapas:** Fase 1 basta con PostgreSQL (réplica de lectura + esquema `analitica` con vistas
   materializadas) — mismo stack, cero piezas nuevas; un motor columnar / *lakehouse* (p. ej. Parquet en almacenamiento
   de objetos + motor SQL) solo cuando el volumen lo exija.

**Casos de uso:**

| Caso | Datos (oro) | Para qué |
|---|---|---|
| KPIs transaccionales | Aprobación, p95 de latencia, TPS pico, reversos, timeouts (definiciones ya en `CalculadoraKpis`) | Operación y certificación con el suiche |
| Monitoreo del modelo de IA | Deriva de rasgos (distribución de `rangoIngreso`, volatilidad, horizonte), tasa de aceptación y de "entendí la explicación" (auditoría `decision`/`entendio`, `…/perfilia/aplicacion/ServicioAsistente.java:110`), uso del respaldo y hallazgos del guardrail de salida por código (`fuenteExplicacion`, `hallazgos`, `ServicioAsistente.java:75`, `:80`) | Gobernanza de IA (Sesión 4). Las métricas **offline** de S3 ya tienen formato estable para comparar en producción: `docs/auditorías/2026-11-26-s3-evidencias/ia/clasificador.json`, `guardrail-salida.json`, `payload-llm.json`, `guardia-pii.json`, `llm.json`. Las métricas de la ficha IA (40 % aceptadas, 70 % entienden) **solo serán medibles con usuarios reales** |
| AML | Velocidad, montos, patrones por seudónimo; alertas y ROS | Cumplimiento (UNIF) |
| Producto (Cofre) | Rachas, colchones usados, sellos rotos, Espejo de Impacto agregado | Diseño del hábito sin castigar al ingreso irregular |
| Reporte regulatorio | Conciliación diaria, diferencias, casos | SUDEBAN / auditoría |

**Gobierno y retención (propuesta):** catálogo con dueño por dataset y clasificación (CONFIDENCIAL / SEUDONIMIZADO);
acceso por rol (lectura de oro para negocio; bronce solo ingeniería de datos); retención de PII según la norma aplicable
y borrado/anonimización del usuario (CP-ISO-12) propagado como evento; los ledgers y la auditoría no se borran (se
conservan por obligación regulatoria con justificación registrada). Todo plazo concreto queda **por definir con
cumplimiento** (no se inventa aquí).

## 3 · Volúmenes (SUPUESTOS rotulados, no medidos)

| Supuesto | Valor | Origen |
|---|---|---|
| Usuarios del primer año | 60.000 | Documento de concepto §4 "Mercado objetivo" ("Mercado objetivo inicial … 60.000 (supuesto propio: 1 % del mercado disponible)"; mercado disponible 6 millones): **supuesto del equipo con fuente** (texto del PDF verificado por Auditor-Claude, `2026-11-26-s3-documentos-auditoria-claude.md` V6) |
| Pagos de TDC por usuario y mes | 1–2 | **Supuesto de este borrador** (una TDC, pago mensual; a validar) |
| Eventos de dominio por pago | ≈ 6–8 | **Supuesto** a partir del flujo F2 (solicitado, transiciones, capturado, puntos, notificaciones) |

Orden de magnitud resultante (supuesto × supuesto): del orden de 10⁵ pagos/mes y 10⁶ eventos/mes. **Conclusión de
diseño, no medición:** cabe holgadamente en PostgreSQL con réplica de lectura; "big data" no es necesario en la Fase 1.
El diseño por capas se justifica por **trazabilidad y aislamiento de la PII**, no por volumen.

## 4 · Blockchain: **no se justifica**

| Criterio para usar una cadena de bloques | ¿Se cumple en Ahorra+? |
|---|---|
| Varias partes que no confían entre sí necesitan escribir un registro común sin un operador central | **No.** Ahorra+ es el único escritor de su ledger; el dinero lo mueven bancos y suiche con sus propios registros y la conciliación diaria contra el archivo del suiche ya resuelve la discrepancia entre partes (R-19) |
| Se requiere integridad verificable del historial | Sí, y **ya se cubre** con ledgers append-only + cadena de hashes SHA-256 de auditoría (`V1:46-68`). Si se quisiera verificación externa, basta con **anclar periódicamente** la cabeza de la cadena en un tercero (sello de tiempo), sin operar una red |
| Activos tokenizados o liquidación en cadena | **No en la Fase 1.** Cripto es *solo lectura* (R-04) y los instrumentos tokenizados son Fase 3 (`PRODUCT.md`, fuera de alcance) |
| Costo / regulación | En contra: costo operativo, inmutabilidad incompatible con el borrado de datos personales y marco SUDEBAN sin autorización ITFB |

**Decisión:** no se usa blockchain. Se revisaría solo si la Fase 3 incorporara instrumentos tokenizados o un registro
compartido entre bancos aliados.

## 5 · Pendiente para cerrar este documento

- Confirmar con el equipo los dos supuestos de este borrador (pagos por usuario y eventos por pago) o retirarlos; el de usuarios ya tiene fuente en el concepto (§4).
- Hecho en esta versión: las métricas de IA archivadas (R1–R3) se citan como fuente del monitoreo del modelo (§2); KPIs en
  enteros (U-26), ledger de puntos (U-10, U-26b), validación estricta de la conciliación y evidencia sin PAN (§1).
