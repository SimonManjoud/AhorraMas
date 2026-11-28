# 2026-11-26-s3 · Contexto de la mesa — punto de reanudación

**Escrito por:** la mesa (sesión principal de Claude), 2026-11-26 ~23:35, al cortar la sesión por pedido del usuario.
**Para:** la mesa de la próxima sesión. Léelo después del Paso 0 de `CLAUDE.md` y antes de despachar agentes.
**Nada está commiteado.** Todo el trabajo vive en el árbol de trabajo (`git status`). No hacer commit/push sin permiso explícito del usuario.

---

## 1 · Objetivo y plazo

Entregable técnico de la **Sesión 3 — "MVP seguro con IA integrada"** (30 % de la nota) del curso de Fintech (enunciado: `docs/Instrucciones_Proyecto_Fintech_IA_Alumnos_1.pdf`; texto convertido en el scratchpad de la sesión anterior, puede haberse borrado — regenerar con `pdftotext -layout`).
- **Carga:** domingo **2026-11-29 23:59** (archivos `S3_EquipoD_<Entregable>.pdf`). **Presentación:** martes 2026-12-01.
- Rúbrica S3: MVP+demo 2,5 · IA evaluada con métricas + model card 3 · DevSecOps 2 · Cifrado y protección de datos 1,5 · Bitácora IA + análisis ético 1.
- **Fuera del alcance de los agentes (U-03):** láminas y guion (los hace el equipo). Sí entran: filas de bitácora de IA y análisis ético.

## 2 · Documentos del ciclo (todos en `docs/auditorías/`)

| Archivo | Qué es |
|---|---|
| `2026-11-26-s3-plan.md` | Plan del Líder: rebanadas R0–R11, opcionales, olas, rúbrica |
| `2026-11-26-s3-decisiones.md` | **Decisiones del usuario U-01…U-20** (mandan sobre el plan) + asignación de la mesa |
| `2026-11-26-s3-<paquete>-cambios.md` | Entregas del Carpintero por paquete |
| `2026-11-26-s3-<paquete>-auditoria-claude.md` / `-auditoria-codex.md` | Auditorías |
| `2026-11-26-s3-<paquete>-cierre.md` | Consolidación del Líder |
| `2026-11-26-s3-stride-owasp.md`, `-proteccion-datos.md`, `-arquitectura-datos.md` | **Borradores R8** (aún sin cifras finales ni U-18) |
| `2026-11-26-s3-evidencias/{ia,devsecops,sql,tls}/` | Evidencias reales (JSON/CSV/logs `.log.txt`) |

## 3 · Estado por paquete

| Paquete (prefijo) | Rebanadas | Estado | Falta |
|---|---|---|---|
| **IA** (`-ia-`) | R0–R4, R2c, R3-eval + Fase E | ✅ **APROBADO CON OBSERVACIONES, doble auditoría** (cierre §9 "Ronda 2") | (1) **H-15:** prueba permanente de rollback de `decidir` (sin código de producción) → sección "Ronda 3 (H-15)" en `-ia-cambios.md`. (2) **H-17:** verificación integrada final (ver §5). Si H-17 falla vuelve a OBSERVADO. H-13 se justifica (solo Javadoc + model card). |
| **DevSecOps** (`-devsecops-`) | R5 | **OBSERVADO** (cierre escrito). **Fase E a medias** (agente cortado). | E-3 ✅ hecho (evidencias renombradas a `.log.txt`). E-4 **a medias**: `.semgrep/ahorra.yml` y `.semgrep/tests/ahorra.java` ampliados (el agente reportó 25/25 positivos y 3 negativos correctos en sus sondas) pero **falta el re-escaneo del repo con triage** y su evidencia (`evidencias/devsecops/ronda2/`). **Pendientes:** E-1 (`scripts/devsecops_local.sh`: no decir "OK" si falla SBOM/e2e o se aborta DAST), E-2 (`.gitleaks.toml` por ruta **y** valor + `gitleaks dir` en el script + prueba negativa), E-5 (ZAP autenticado con sesión demo, ejecución en Ola 3), BAJO E-6…E-11, y la sección "Ronda 2 (Fase E)" en `-devsecops-cambios.md`. Luego re-auditoría (Auditor-Claude). |
| **Seguridad** (`-seg-`) | R6 (TLS opt-in, fail-fast de llaves, prueba sin PAN), R7 (CORS, errores) | Auditoría Claude: **RECHAZADO formal sin bloqueantes** (2 MEDIO). Codex sin informe (cortado, U-16). **Falta el cierre del Líder** (estaba por escribirlo; verificó el bypass de Base64 sin relleno en `ValidadorSecretos.java:91,102`). | Cierre del Líder → Fase E: H-01 (prueba sin PAN que discrimine: emisor falso con valor tipo PAN + barrido Luhn de lo persistido, incl. `ref_tarjeta_emisor` y JSON de auditoría/eventos); **U-20** (clave BD `ahorramas` y huella mTLS fuera del perfil base + validador: llaves de prueba publicadas, `prod`+perfiles locales, Base64 sin relleno, espacios); H-06 (prueba CORS `*`/`null`). La desviación `spring.web.error.*` es **correcta** (verificada contra Spring Boot 4.1.2). Máximo alcanzable: `PENDIENTE_DE_AUDITORIA_EXTERNA`. |
| **Conciliación** (`-concil-`) | Cuarentena por hash inválido (U-14, era CRÍTICO H-07 de Codex) + V12 | Auditoría Claude: **RECHAZADO sin bloqueantes** (2 MEDIO). Codex sin informe. **Falta el cierre del Líder.** | Cierre → Fase E: H-01 (si el hash es inválido **no parsear registros**: hoy un registro malformado da 500 antes de la cuarentena; prueba con registro malformado); H-02 **aceptado por el usuario (U-19)** → documentar con plan de doble control S4; BAJO (prueba de la rama `recibido → hash_invalido`, prueba con cálculo real del hash, acotar cabecera no confiable en log/auditoría/caso). Máximo: `PENDIENTE_DE_AUDITORIA_EXTERNA`. |
| **SQL literal** (`-sql-`) | U-10: reescribir 3 SQL concatenados (`PersistenciaCofreJdbc`, `PersistenciaPuntosJdbc`) | **Código y prueba escritos** (`PersistenciaSqlLiteralIntegracionTest.java`; evidencias `evidencias/sql/semgrep-corte-antes-HEAD.txt` y `-despues.txt`). **Falta `-sql-cambios.md`** (agente cortado mientras lo redactaba). | Verificar que la suite completa pasa con este cambio (no consta), redactar `-sql-cambios.md`, auditoría Claude (toca ledgers → obligatoria). Máximo: `PENDIENTE_DE_AUDITORIA_EXTERNA`. |
| **Documentos** (`-docs-`) | R8 final, R9, R10, R11 reducido | Solo borradores R8 | Ver §4. Los redacta el Carpintero; los corrigen Líder y Auditor-Claude (U-02). |

### Cifras reales ya obtenidas (para la model card y R8; fuente: JSON en `evidencias/ia/`)
- Clasificador `reglas-1.2` vs referencia latente `gen-1.0` (N=10 000, generador pre-registrado SHA `754549e0…`, dataset `515b20ee…`): exactitud 0,6046 [0,5948–0,6132], macro-F1 0,5820, macro-AUC 0,7737, sobre-riesgo 0,1330; líneas base 0,4118 (mayoritaria) y 0,5433 (solo tolerancia).
- Guardia PII del simulador (68 casos): bloquea 0,4211, falsos positivos 0,2333 (débil; Rop1 no aprobado).
- Payload núcleo→LLM: 4 320/4 320 conformes. LLM exacto 500/500; respaldo 0/500 → 500/500 tras R3.
- Guardrail de salida ronda 2: M1–M10 100 %, 0 FP; ronda 1 detectaba 0 % de M7–M9. **0 %** en cifras en letras y afirmaciones cualitativas (declararlo).
- Pruebas (última corrida conocida, antes de seg/concil/sql integrados): núcleo 150–151, simuladores 31, Flutter 64, E2E 34 OK.
- DevSecOps ronda 1: Gitleaks 0 secretos (historial); Trivy 0 CVE; Semgrep 3 SQL (corte rojo, U-10) + simuladores como root (DS-0002 HIGH).

## 4 · Pendientes en orden recomendado

1. **Cierres del Líder** de Seguridad y Conciliación (incluyen U-19, U-20).
2. **Fase E** (un solo dueño de Maven a la vez):
   - Carpintero-A (Maven): terminar SQL (`-sql-cambios.md` + suite) → Fase E Conciliación → Fase E Seguridad (U-20) → H-15.
   - Carpintero-B (sin Maven): terminar Fase E DevSecOps (E-4 triage, E-1, E-2, E-5, BAJO) → documentos R8 con U-12/U-13/U-18/U-19 (PIN, PII en claro, token de operador, step-up y hash sin firma como **riesgos conocidos declarados**, sin tocar código).
3. **Re-auditorías** Auditor-Claude de cada Fase E (Codex no, U-16).
4. **Ola 3** (necesita el núcleo arriba, coordinar puertos): SBOM CycloneDX + `trivy sbom`, ZAP baseline autenticado tras R6/R7, job `evaluacion-ia`, corte `sast` en verde tras SQL, controles negativos de los 4 cortes. **Push a una rama para ver GitHub Actions: pedir permiso al usuario**; sin él, `NO EJECUTADO`.
5. **H-17 verificación integrada final** sobre el árbol completo (IA+seg+concil V12+sql+devsecops): `backend ./mvnw -B test` 0/0, simuladores, `flutter analyze && flutter test`, E2E con BD nueva V1…V12, evidencias IA iguales byte a byte. La ejecuta el Carpintero y la re-ejecuta Auditor-Claude.
6. **Documentos finales:** R9 (ficha del dataset, informe de evaluación IA, model card — con H-13, H-14 y la debilidad PII), R8 final con cifras de Ola 3, R10 (sincronizar `README.md` 68/30/55 → cifras reales, `docs/arquitectura.md`: corregir R-06 que afirma PII cifrada — U-12 —, conciliación en cuarentena, V11/V12), R11 reducido (filas de bitácora de IA de esta sesión + análisis ético; columna "Integrante" la llena el equipo).
7. **Cierre global del Líder** y resumen al usuario (qué quedó APROBADO doble, qué `PENDIENTE_DE_AUDITORIA_EXTERNA`, qué riesgos declarados).
8. El equipo: revisión humana de 30 textos (`evidencias/ia/muestra-revision-humana.csv`), PDF de láminas, guion, video de respaldo.

**Recorte si falta tiempo** (plan §8): Rop1–Rop3 nunca entran; luego CSP; luego job `evaluacion-ia` en CI (queda la corrida local). No se recorta: model card + evaluación IA, R5 local, R6, R8, R9.

## 5 · Reglas operativas aprendidas (respetarlas al reanudar)

- **Un solo agente con Maven en el repo principal a la vez** (choques de `target/` y PostgreSQL embebido). Los auditores trabajan en **copias aisladas** del árbol en el scratchpad (`tar` con exclusión de `backend/data`, `*/target`, `*/build`, `*/.dart_tool`, `.idea`, `.impeccable`), tomadas al recibir el paquete.
- **Puertos:** 8080/8090 para el Carpintero; auditores en 18080/18090 con BD embebida nueva en el scratchpad (`scripts/prueba_e2e.py --nucleo … --simuladores …`). **Nunca** `backend/data/` ni aplicar V11/V12 sobre él sin que el usuario lo pida. Apagar todo al terminar.
- **Codex fuera (U-16):** revisión obligatoria desactivada; no relanzar Codex sin que el usuario lo pida (falta de tokens). Paquetes sin doble auditoría → `PENDIENTE_DE_AUDITORIA_EXTERNA`.
- Docker Desktop: el usuario lo encendió; verificar con `docker info` al reanudar.
- `.gitignore` tiene cambios del usuario sin commit (ignora `CLAUDE.md`/`AGENTS.md`): no tocarlo.
- Nunca fabricar cifras: todo número de los documentos debe salir de un JSON/log archivado.
- Los subagentes de esta sesión (Líder, Carpinteros, auditores) **no se pueden reanudar** desde una sesión nueva: relanzarlos con prompts autocontenidos (Paso 0 completo + este documento + `-decisiones.md` + el `-cierre.md`/`-cambios.md` del paquete).

## 7 · Bitácora de reanudación

- **2026-11-27 (mañana):** árbol verificado sin cambios (49 entradas en `git status`), Docker arriba, sin puertos ocupados. Relanzados con prompts autocontenidos y en paralelo: **Líder** → `-seg-cierre.md` y `-concil-cierre.md`; **Carpintero-A** (único con Maven) → terminar paquete SQL (`-sql-cambios.md` + suite + Semgrep); **Carpintero-B** (sin Maven) → terminar Fase E de DevSecOps (E-1, E-2, E-4 triage, E-5, BAJO; "Ronda 2" en `-devsecops-cambios.md`). Siguiente: Fases E de Conciliación y Seguridad + H-15 (Carpintero-A), re-auditorías (Auditor-Claude), R8 con U-18 (Carpintero-B), Ola 3, H-17, R9/R10/R11.

## 12 · Estado al 2026-11-27 16:18 — CICLO CERRADO (pendiente solo de acciones del usuario)

- **Cierre global definitivo:** `docs/auditorías/2026-11-26-s3-cierre.md`. Los 8 paquetes de código (IA, SQL, Conciliación, Seguridad, DevSecOps, KPIs, Puntos, `idem`) y H-17/Ola 3: **APROBADO CON OBSERVACIONES con doble auditoría** (Auditor-Claude + Codex). Ningún CRÍTICO/ALTO abierto. Riesgos residuales aceptados en R8 (`-stride-owasp.md` §6), con los ALTO preexistentes declarados (PIN eludible, PII en claro, token de operador).
- **Documentos:** revisión del Líder + auditoría documental de Auditor-Claude (`-documentos-auditoria-claude.md`, APROBADO CON OBS.). El STRIDE/OWASP queda formalmente `PENDIENTE_DE_AUDITORIA_EXTERNA` (Codex no auditó documentos).
- **Árbol congelado:** huella `evidencias/h17/h17-arbol-sha256-cierre.txt` (sha256 `19f740e7…a0ab0`), 513/513 OK; vs H-17 solo difieren 4 documentos (M-03). Sin servicios ni procesos activos; `backend/data` sin cambios desde 10:46.
- **Codex:** usado de nuevo desde las 16:01 (U-35); auditó `idem` y H-17/Ola 3 (16:12). No hay trabajos de Codex activos.
- **Pendiente del usuario (20:00):** revisar U-35 y las decisiones de la mesa M-01…M-03; push según `-instrucciones-push.md` (U-29) y compartir el run de Actions para archivarlo; columna "Integrante" de la bitácora; revisión humana de 30 textos (`evidencias/ia/muestra-revision-humana.csv`); guion de la demo en el orden U-33 (pagar TDC y crear regla/nómina antes de "Avanzar 1 día"); PDFs `S3_EquipoD_*`; decisiones de producto abiertas (definición de la tasa de reversos, ZAP 10098→FAIL, HALF_UP del multiplicador, supuestos de volumen).
- Si el usuario sube y Actions falla: tratarlo como hallazgo real (sin silenciar), con un Carpintero nuevo + Auditor-Claude.

## 11 · Estado al 2026-11-27 ~14:00 — recta final

- **Cerrados APROBADO CON OBSERVACIONES (doble):** IA, SQL, Conciliación, Seguridad (incl. adenda R4.8), KPIs, Puntos; DevSecOps en lo local. Todos pendientes solo de H-17 (y DevSecOps de la Ola 3).
- **`idem` (U-31 + R4-05):** solo Auditor-Claude (Codex fuera otra vez, **U-32**) → OBSERVADO hasta las pruebas de U-34; luego `PENDIENTE_DE_AUDITORIA_EXTERNA`.
- **U-33:** la demo se reordena (pagar TDC ANTES de "Avanzar 1 día"; el simulador usa el reloj real) → README en R10 + aviso al equipo para su guion.
- **R8 final** hecho por el Carpintero-E (controles §5, riesgos R-A…R-Y §6). Falta sumar lo de `idem-cierre` (AC-04, AC-05, AC-07, AC-08/U-33) y cifras de Ola 3.
- **En curso — Carpintero-F:** etapa 1 pruebas U-34 → etapa 2 Ola 3 local (`devsecops_local.sh` completo con SBOM y ZAP contra el núcleo, `trivy image`) → etapa 3 **H-17** (`h17-verificacion.md`).
- **Después:** Auditor-Claude re-ejecuta H-17 y audita Ola 3; instrucciones de push al usuario (U-29) para Actions; R10 (README con cifras de H-17 y orden U-33, `arquitectura.md` R-06/R-19/C-06, contratos) + R8 final con Ola 3; revisión de documentos (Líder + Auditor-Claude); cierre global del Líder (`2026-11-26-s3-cierre.md`).

## 10 · Estado al 2026-11-27 12:50 (tras el límite de uso de las 12:4x)

| Paquete | Estado |
|---|---|
| IA | APROBADO CON OBS. (doble). H-15 cerrado. Falta H-17. |
| SQL | APROBADO CON OBS. (doble). Falta H-17. |
| DevSecOps | APROBADO CON OBS. (doble) en lo local (`devsecops-cierre.md` §11). Falta Ola 3 + `sast` verde tras U-26b. |
| Seguridad | Ronda final (U-27/U-30) entregada (`seg-cambios.md` "Ronda 4 (final U-27)", suite 251). Re-auditoría final: Auditor-Claude reanudado; Codex en curso (`a46c…`). Luego cierre del Líder. |
| Conciliación | Corrección final (U-28: E-14 año `^\d{4}-\d{2}-\d{2}$`, E-15 ref con forma de PAN ⇒ 502, E-16 contratos) **a medias** (corte por límite en E-16) → Carpintero-C reanudado. Luego doble re-auditoría final y cierre. |
| KPIs (U-26) | Cierre escrito (`kpis-cierre.md`): corrección final E-1 (tasas a `Long`) en cola del Carpintero-C. |
| Puntos (U-26b) | `OyentesPuntos.java:36` a enteros es-VE: en cola del Carpintero-C (último). |
| Documentos | R8/R9/R11 listos; R8 debe recoger lo nuevo (listas "pasa a R8" de todos los cierres). R10 tras H-17. |

Decisiones nuevas desde §9: U-24…U-30 y U-26b (ver `-decisiones.md`). **Push lo hace el usuario (U-29).** Después de los paquetes: Ola 3 (SBOM, ZAP contra el núcleo, `trivy image`, Actions con push del usuario), **H-17** (verificación integrada: suite, simuladores, Flutter, E2E V1…V12, evidencias IA byte a byte), R8 final + R10, revisión de documentos (Líder + Auditor-Claude) y cierre global.

**Para retomar en una sesión nueva:** `cd C:\dev\Fintech` y `claude --continue` (última conversación) o `claude --resume` (elegir de la lista). Si los agentes de esta sesión no responden, relanzarlos con prompts autocontenidos usando este documento.

## 9 · Estado al 2026-11-27 ~mediodía (actualizado por la mesa)

- **Codex de vuelta (U-22).** Decisiones nuevas U-21 (truncado de montos → corregido), U-23 (multiplicador de racha → documentar).
- **IA:** APROBADO CON OBSERVACIONES (doble). H-15 entregado (solo prueba) → re-verificación de Auditor-Claude en curso. Falta H-17.
- **SQL:** E-4 entregado (orden fijado por prueba; Codex tenía razón: sin `ORDER BY` 15 vs 16 puntos) → ronda 3 doble en curso.
- **Conciliación:** Auditor-Claude ronda 3 APROBADO CON OBS.; **Codex estado final RECHAZADO con 2 CRÍTICO** (H-01 arreglo `registros` ausente ⇒ día vacío ⇒ reversos; H-02 archivo íntegro de otra fecha ⇒ reversos) + H-03 ALTO (totales truncados) → consolidación del Líder en curso → Fase E con un **Carpintero NUEVO** (el anterior acumuló demasiado contexto).
- **Seguridad:** Auditor-Claude ronda 2 APROBADO CON OBS.; **Codex RECHAZADO con 4 ALTO** (equivalencia HMAC de llaves; puntos ciegos de `DetectorPan`; titular/últimos4 del suiche sin validar; cuerpo de error del emisor en log) + 1 MEDIO CORS → consolidación del Líder en cola.
- **DevSecOps:** Codex ronda 2 RECHAZADO (H-09 ALTO artefacto de Gitleaks sin redactar; 3 MEDIO) → espera ronda 2 de Auditor-Claude.
- **Documentos:** R8 completo (10 riesgos declarados); R9 (ficha dataset, evaluación IA, model card) y R11 (bitácora 13 filas, análisis ético) completos. Pendiente: revisión Líder/Auditor-Claude, R10 tras H-17. El equipo: columna "Integrante" y revisión humana de 30 textos.
- **Suite actual:** 203/0/0/1. Pendientes globales: Ola 3 (SBOM, ZAP contra el núcleo, Actions con permiso de push), H-17, R10, cierre global.

## 8 · INCIDENTE 2026-11-27 10:46 — BD local del usuario migrada por un mutante

- **Qué pasó (reportado por Carpintero-A, Fase E de Seguridad):** un mutante de control ("DEFECTO", que repone `spring.profiles.default: local`) hizo que una prueba de arranque sin perfil levantara la app completa en perfil local **desde `backend/` sobre `backend/data/pgdata`** (puerto 15432). Flyway aplicó **V11 y V12** (v10 → v12). El arranque tenía el worker activo y `republish-outstanding-events-on-restart=true`: **pudo reprocesar eventos pendientes del outbox** (no verificado, para no volver a tocar la BD). Log archivado por el Carpintero en `evidencias/tls/ronda2/`.
- **Verificado por la mesa:** `backend/data/pgdata` modificado a las 10:46 (37 archivos); `objetos-kyc/` sin cambios (último 11-07); ningún `postgres.exe` abierto sobre `backend/data` (el único en marcha usa el scratchpad del Carpintero). No hay copia previa de la BD.
- **Contención:** el Carpintero blinda las pruebas de arranque real (BD temporal en `target/`, puerto 0, worker apagado) y repite el control con la prueba blindada.
- **Decisión del usuario:** inspeccionar una copia. **Resultado (mesa, 10:55, copia en el scratchpad `incidente-bd/`, original intacto):** `flyway_schema_history` con V11 y V12 aplicadas el 2026-11-27 10:46:04 (éxito); `event_publication` 593 filas, **0 completadas hoy y 0 pendientes** → **ningún evento reprocesado**; `auditoria.evento` sin filas de hoy; barrido de todas las columnas de fecha: ninguna escritura de hoy fuera de Flyway (las otras coincidencias son fechas futuras: vencimientos, objetivos, liberación de sellos). Único efecto: V11 (`modelo-0.3` → `retirada`, `sim-llm-1.0` → `activa`) y V12 (CHECK de estatus de liquidación ampliado), que el código nuevo exige de todas formas. Copia detenida y puerto 25432 libre.
- **Nadie borra ni "arregla" `backend/data/` sin permiso explícito.**

## 6 · Estado del entorno al cortar (23:35)

- Agentes detenidos: Líder (iba a escribir los cierres de seg y concil), Carpintero-IA (redactaba `-sql-cambios.md`), Carpintero-DevSecOps (re-escaneo de E-4).
- Sin servicios escuchando en 8080/8090/8443/18080/18090; sin procesos java/postgres de los agentes.
- Árbol: 25 archivos modificados + nuevos (V11, V12, `ValidadorSecretos`, `VerificadorExplicacion`, pruebas nuevas, `.github/`, `.semgrep/`, `.zap/`, `.gitleaks.toml`, `.gitattributes`, scripts, `docs/auditorías/`). **Sin commit.**
