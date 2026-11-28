# 2026-11-26-s3 · Revisión de documentos del Líder (U-02): R8, R9, R10 y R11

| Campo | Valor |
|---|---|
| Revisor | Líder (subagente Claude). U-02: los documentos los redacta el Carpintero y los corrigen el Líder y Auditor-Claude |
| Fecha | 2026-11-27 (tarde), con el usuario ausente hasta las 20:00 (**U-35**: sin consultas; lo que necesita su decisión queda en §6) |
| Base | Código y documentos del árbol actual; cierres de todos los paquetes; `2026-11-26-s3-h17-verificacion.md` y `evidencias/` |
| Alcance de mis ediciones | Solo corrijo **forma** o **cifras con fuente inequívoca** en documentos del ciclo (§1). Todo cambio de fondo, y todo lo de `README.md`, `docs/arquitectura.md` y los contratos, queda en la lista para el Carpintero (§2–§5) |
| Auditor-Claude | Su revisión documental es independiente y está pendiente; esta lista no la sustituye |

## 0 · Verificaciones hechas (cifras contrastadas con su fuente)

- **Clasificador** (`evidencias/ia/clasificador.json`): exactitud 0,6046 [0,5948; 0,6132], macro-F1 0,5820, macro-AUC 0,7737, sobre-riesgo 0,1330 [0,1267; 0,1397]. Distribución predicha 5 024 / 3 453 / 1 523. **Coinciden** con la model card, el informe de evaluación y la ficha.
- **Guardia PII** (`guardia-pii.json`): TP 16 de 38 positivos (0,4211) y FP 7 de 30 negativos (0,2333). **Coinciden.**
- **Otras salidas de IA:** `payload-llm.json` 4 320/4 320; `llm.json` 500/500, exactitud 1,0, alucinación 0,0. **Coinciden.**
- **H-17** (`h17-verificacion.md`): núcleo 270/0/0/1, simuladores 31, Flutter 67, E2E 35/35 con V1…V12, IA 15/15 iguales byte a byte. **Coinciden** con el README (`:99-107`), la cabecera del STRIDE (`:41-43`) y la protección de datos.
- **Estados de los paquetes en la cabecera del STRIDE** (`:29-38`): **coinciden** con los cierres (`-seg-` §11.6, `-concil-` §13.4, `-sql-` §8.4, `-ia-` §10, `-devsecops-` §11.4, `-kpis-` §6.4, `-puntos-` §4, `-idem-` §6).
- **Riesgos declarados:** R-A…R-Z4 y R-X1…R-X4 del STRIDE §6 recogen las listas "pasa a R8" de todos los cierres. No encontré ninguna omisión de fondo.
- **R10 ya aplicado** (README y `arquitectura.md`), con estos puntos ya bien:
  - demo reordenada (U-33, `README.md:90-93`);
  - R-06 corregido (PII en claro, `arquitectura.md:135`);
  - R-02 y R-19 con la cuarentena, el detector y U-31 (`:131`, `:144`, `:148`);
  - el evento `ArchivoLiquidacionRechazado` (`:70`);
  - V12 (`:117`);
  - limitaciones de conciliación (`:198`).
- **Contratos:** `contrato-api.md` §Convenciones, §4 y §9 (U-31, la cabecera estricta, `linea` de 32 bits, KPI en 64 bits) y `contrato-simuladores.md` (detector y referencias) **coinciden** con los cierres finales.

## 1 · Correcciones que apliqué directamente (forma o cifra con fuente inequívoca)

| Documento | Corrección | Fuente |
|---|---|---|
| `-evaluacion-ia.md` (cabecera, "Paquete de origen") | Se agrega el cierre de H-15 (§10) y que H-17 **se ejecutó** (15/15 iguales byte a byte; la re-ejecución de AC está pendiente) | `-ia-cierre.md` §10; `-h17-verificacion.md` §3 |
| `-evaluacion-ia.md` (tabla de amenazas, "Reproducibilidad") | El mismo resultado de H-17, con la ruta de la evidencia | `evidencias/h17/h17-ia-comparacion-byte-a-byte.txt` |
| `-ficha-dataset.md` (§ reproducibilidad) | H-17 ejecutada: `dataset.csv` igual byte a byte (`515b20ee…`) y el generador con `754549e0…` | `-h17-verificacion.md` §2 #7 y §3 |
| `-stride-owasp.md` (T-29, R-H, R-N) | Se desambigua "Codex H-06": hay **dos** con el mismo ID. `-concil-` H-06 es la fecha en cuarentena (U-19); `-seg-` H-06 es la `Idempotency-Key` (U-31) | `-concil-cierre.md` §13.3; `-seg-cierre.md` §11.1 |
| `-bitacora-ia.md` fila 7 | "re-auditoría en curso" → cerrada, APROBADO CON OBSERVACIONES (doble) en lo local | `-devsecops-cierre.md` §11.4 |
| `-bitacora-ia.md` fila 9 | "la consolidación está pendiente" → consolidado tras cuatro rondas y la adenda: APROBADO CON OBSERVACIONES (doble) | `-seg-cierre.md` §11.6 |
| `-bitacora-ia.md` fila 10 | Faltaban Codex y el Carpintero-C como herramientas, y el resultado final (seis rondas, dos CRÍTICO corregidos, doble) | `-concil-cierre.md` §10–§13 |

## 2 · R11 · Correcciones de fondo para el Carpintero de documentos

### 2.1 `-bitacora-ia.md`: faltan los usos de IA del 27-nov (obligatorio)

Hay que agregar filas, cada una con su artefacto. La columna "Integrante" queda `[completar]`, como en las demás.

| # nueva | Herramienta / rol | Propósito | Fuente obligatoria a citar |
|---|---|---|---|
| 14 | Claude Code (**Carpintero-C**, Java/Maven) | Conciliación rondas 4–6 (E-6…E-16: arreglo ausente, otra fecha, cabecera estricta, nombre o hash con forma de PAN, año con signo); Seguridad rondas 3–4 (E-13…E-17 y la adenda R4.8 del detector); KPIs (U-26) y texto del bono (U-26b) | `-concil-cambios.md` rondas 4–6; `-seg-cambios.md` rondas 3–4 y §R4.8; `-kpis-cambios.md`; `-puntos-cambios.md` |
| 15 | Claude Code (**Carpintero-D**) | `Idempotency-Key` UUID canónico (U-31), cédulas …666 en las pruebas (R4-05) y las pruebas de U-34 | `-idem-cambios.md` |
| 16 | Claude Code (**Carpintero-E**) | R8 final, más R10 (README, `arquitectura.md`, contratos), a confirmar por la mesa | Los tres R8; `decisiones.md` M-03 |
| 17 | Claude Code (**Carpintero-F**) | **H-17** (verificación integrada) y la **Ola 3 local** (SBOM, ZAP contra el núcleo, `trivy image`, UID, controles negativos), con M-01 y M-02 | `-h17-verificacion.md`; `-devsecops-cambios.md` "Ola 3 (local)" |
| 18 | Claude Code (**Auditor-Claude**) | Re-auditorías de todos los paquetes con sondas, mutantes propios y E2E con el proxy alterador. **Incluir sus autocorrecciones:** retiró la aceptación del `ORDER BY` (`-sql-auditoria-claude.md` §9.1) y la "autocrítica" R4-0 de Conciliación | Las `-auditoria-claude.md` de cada paquete |
| 19 | **Codex** (auditor externo) | Auditorías de SQL (r1–r3), Conciliación (r1–r6, **dos CRÍTICO** que habrían ordenado reversos indebidos), Seguridad (r1–r4 + adenda), DevSecOps (r2–r3), KPIs y Puntos. **Limitación:** su sandbox nunca pudo arrancar PostgreSQL; la integración la ejecutó solo Auditor-Claude. **U-32:** la auditoría de `idem` se canceló sin informe | Las `-auditoria-codex.md`; `decisiones.md` U-22, U-32 |
| 20 | Claude Code (**mesa y Líder**) | Consolidaciones y **decisiones de corte** (U-27, U-28), y decisiones tomadas por la mesa sin consultar al usuario bajo **U-35** (M-01…M-03). **Errores propios declarados:** el Líder diseñó E-15, que introdujo el bloqueo del día por la `Idempotency-Key` (`-concil-cierre.md` §13.2), y aceptó como inocuo el límite del `ORDER BY` (`-sql-cierre.md` §7.1); los dos los detectó Codex | `-concil-cierre.md` §13.2; `-sql-cierre.md` §7.1; `decisiones.md` U-27, U-28, U-35 |

- Filas 12 y 13: "revisión del Líder y auditores pendiente" pasa a "revisado por el Líder el 2026-11-27 (este documento); Auditor-Claude pendiente".
- La nota final queda igual: "Integrante" y los 30 textos los completa el equipo.

### 2.2 `-analisis-etico.md` §8

1. **Autoría** (fila "Autoría y defensa académica"): "U-01…U-23 son decisiones del usuario" está desactualizado. Debe decir:
   - U-01…U-35 son decisiones del usuario;
   - **bajo U-35 la mesa (una IA) tomó las decisiones M-01, M-02 y M-03 sin consultarle**, registradas en `-decisiones.md` para que las revise a las 20:00. Es un punto ético real (delegación de decisiones a la IA, con límites fijados por el usuario) y debe constar.
2. **Dependencia de un proveedor:** agregar U-32 (Codex salió otra vez: `idem` queda `PENDIENTE_DE_AUDITORIA_EXTERNA`) y que el auditor externo **nunca ejecutó la integración** (sin PostgreSQL en su sandbox). La evidencia de integración tiene un solo ejecutor independiente (Auditor-Claude).
3. **Fila nueva, "Los controles también se equivocan":** el Líder introdujo con E-15 un riesgo de disponibilidad, y el Líder y Auditor-Claude aceptaron un límite que sí afectaba los puntos. Los dos errores los detectó el segundo auditor. Es el argumento a favor de la doble auditoría independiente.
4. **Fila nueva, "Cortes por plazo":** U-27 y U-28 aceptan residuales conocidos (heurística de PAN, MEDIO y BAJO documentados) para cumplir la entrega. El costo ético es entregar con riesgos **declarados**, no ocultos (R8 §6).
5. **Forma:** "`PENDIENTE (Ola 3)`" está desactualizado. La Ola 3 local se ejecutó; solo GitHub Actions queda `PENDIENTE (push)` (U-29).

## 3 · R9 · Correcciones de fondo

1. **`-model-card.md` (fila "Decisión atómica y única", `:97`) y `-evaluacion-ia.md`:** agregar:
   - la prueba permanente de rollback de H-15 (`DecisionRecomendacionConcurrenteIntegracionTest#siLaReglaNoSePuedeCrearLaRecomendacionVuelveAPropuesta`; mutantes IAa e IAb muertos);
   - **H-18 (INFO):** frente a una excepción tragada, la aserción que discrimina es el 409, porque la del estado sola no bastaría por el rollback-only de Spring.

   Fuente: `-ia-cierre.md` §10.
2. **`-model-card.md`:** no menciona la reproducibilidad de H-17. Agregar una línea en "Métricas" o en "Limitaciones": las 15 salidas se regeneraron iguales byte a byte el 2026-11-27 (`-h17-verificacion.md` §3) y la re-ejecución de AC está pendiente.
3. **Sin cambios de cifras:** las que revisé (§0) están bien.

## 4 · R10 · `README.md`, `docs/arquitectura.md` y contratos (Carpintero)

**`README.md`**
1. **Falta la sección de seguridad, CI y evaluación de IA** que pedía el plan R10. Agregar brevemente:
   - `bash scripts/devsecops_local.sh` (con `--sin-maven`, `--sin-dast` y `--archivar-en`), qué corre (Semgrep con 4 reglas propias y corte, Gitleaks, Trivy fs/config/SBOM/imagen, ZAP autenticado y baseline) y dónde queda la evidencia;
   - **GitHub Actions: `PENDIENTE (push del usuario, U-29)`**;
   - la evaluación de IA: `cd backend && ./mvnw -B test -Dtest=EvaluacionLlmVivoTest,EvaluacionGuardrailSalidaTest -Dahorra.eval.llm-url=http://localhost:8090` con los simuladores arriba, y la referencia a la model card.
2. **Nota de estado de H-17** (`:105-108`): si la re-ejecución de Auditor-Claude no ocurre antes de la carga, agregar "(ejecutada por el equipo de agentes; re-ejecución independiente pendiente)".

**`docs/arquitectura.md`**
3. **§6 F3 (`:164-165`):** "3 PIN fallidos, robo o revocación anulan sesión y token" **sobrestima el control**. El bloqueo de 3 PIN es eludible (R-A, ALTO, U-18: el contador vuelve a 0, un dispositivo revocado se reactiva con el PIN correcto y una huella nueva no revoca nada). Hay que matizarlo y remitir a STRIDE T-02/R-A.
   - **Lo mismo en `docs/contrato-api.md:59`**, "3 PIN fallidos seguidos ⇒ dispositivo revocado…". El texto describe lo que pasa en una secuencia, pero hay que agregar la nota de que el bloqueo es eludible (R-A).
4. **§8 Limitaciones:** faltan los ALTO y MEDIO declarados que el lector del documento de arquitectura debe ver:
   - **sin rate limiting** (no hay gateway; T-17/API4), y la fila "API Gateway" del §1 (`:14`) nombra "rate limit" sin aclarar que no existe;
   - bloqueo de PIN eludible (R-A);
   - token de operador de 8 h sin revocación (R-C; hoy solo dice "sin MFA ni VPN");
   - step-up reutilizable 5 min (R-D, U-13);
   - residual heurístico del detector de PAN (U-27).
5. **§1, fila "API Gateway" (`:14`):** en la columna de implementación, agregar "perfil `tls` opt-in (TLS 1.2/1.3 AEAD en el núcleo); sin rate limiting".
6. **§7 Pruebas:** faltan filas para:
   - la **evaluación de IA** (dataset `gen-1.0`, arnés con IC, guardrail M1–M10, 15 salidas comparables byte a byte);
   - **seguridad** (`ConfiguracionSeguraTest`, `SinPanIntegracionTest` con barrido independiente, CORS);
   - **DevSecOps** (`scripts/devsecops_local.sh`, los 4 cortes con controles negativos; Actions pendiente).

**Contratos**
7. Sin cambios obligatorios. **Opcional:** en `contrato-api.md` §4 (`POST/GET /pagos-tdc`), una nota de que `referenciaSuiche` se devuelve tal como la entrega el suiche (R-O).

## 5 · R8 · Ajustes menores de fondo (Carpintero)

1. **`-stride-owasp.md` cabecera (`:7`):** dice "doble auditoría obligatoria (afirma controles de seguridad)". Con U-32, dejar explícito el estado real del propio documento: revisión del Líder (esta), Auditor-Claude pendiente, y Codex solo si vuelve. Si no hay segunda auditoría, el documento se entrega como `PENDIENTE_DE_AUDITORIA_EXTERNA` (CLAUDE.md §6).
2. **`-stride-owasp.md` §7 (`:347-348`):** "con Codex desde las 16:00 por U-35". Actualizar con lo que haya pasado al cerrar (Codex volvió o no) y no dejar una expectativa en el texto final.
3. **`-arquitectura-datos.md` §3:** los supuestos de volumen (60 000 usuarios, el "1 % del mercado disponible") los debe **confirmar o retirar el equipo**; el documento ya lo dice en §5. No se pueden verificar contra el PDF de concepto desde aquí. Ver §6.

## 6 · Lo que necesita decisión del usuario o del equipo (no lo resuelvo; U-35)

| # | Tema | Quién | Fuente |
|---|---|---|---|
| D-1 | Revisar las decisiones de la mesa M-01, M-02 y M-03, tomadas bajo U-35 | Usuario | `decisiones.md` |
| D-2 | Columna "Integrante" de la bitácora y revisión humana de los 30 textos (`muestra-revision-humana.csv`) | Equipo | `-bitacora-ia.md`; `-evaluacion-ia.md` |
| D-3 | Confirmar o retirar los supuestos de volumen de `-arquitectura-datos.md` §3 | Equipo | §5.3 |
| D-4 | Definición de `tasaReversosPb` (reversos sin captura) frente a su rótulo en el tablero (R-X1) | Usuario (producto) | `-kpis-cierre.md` §6.3 |
| D-5 | Proponer o no 10098 → FAIL en `.zap/reglas.tsv` (R-X4) | Usuario | `-devsecops-cambios.md` O3.5 |
| D-6 | Si Codex vuelve, este orden de auditoría: `idem` (U-31 + E-1), Ola 3 y H-17, y el STRIDE (§5.1) | Usuario o mesa | `-idem-cierre.md` §6 |
| D-7 | Multiplicador de racha HALF_UP (L-2/R-J): sigue "documentar" (U-23). Cambiarlo es un ciclo propio con doble auditoría | Usuario | `-sql-cierre.md` §7.2 |

## 7 · Ronda 2 de la revisión (tras los informes de Codex de las 16:12 y la auditoría documental de Auditor-Claude)

**Hechos nuevos:**
- `idem` y H-17/Ola 3 tienen **doble auditoría** (`-idem-cierre.md` §7; `-h17-auditoria-codex.md`).
- Los documentos tienen **revisión del Líder y auditoría de Auditor-Claude**, APROBADO CON OBSERVACIONES (`-documentos-auditoria-claude.md`).
- **Codex no auditó documentos.** Por el plan R8/R9, el único documento que exige doble auditoría es el **STRIDE/OWASP**, que queda en `PENDIENTE_DE_AUDITORIA_EXTERNA`. Los demás quedan cerrados con AC.

La narrativa de Codex que hay que usar es la de `2026-11-26-s3-cierre.md` §0: U-16 corte → U-22 vuelta → U-32 corte → U-35 vuelta a las 16:00. Nunca ejecutó PostgreSQL ni Docker.

**Correcciones para el Carpintero-E (estados desactualizados; hacerlas antes de regenerar la huella, DOC-04):**

| Documento | Ubicación | Hoy dice | Debe decir |
|---|---|---|---|
| `-stride-owasp.md` | cabecera `:7` y §8 (`:354`, "Auditoría de este documento") | "Auditor-Claude pendiente; Codex solo si vuelve" | Revisión del Líder + Auditor-Claude: APROBADO CON OBSERVACIONES (`-documentos-auditoria-claude.md`). **Codex no auditó documentos** ⇒ el documento se entrega como `PENDIENTE_DE_AUDITORIA_EXTERNA` |
| `-stride-owasp.md` | tabla de estado `:35` (DevSecOps) y `:38` (`-idem-`) | "Ola 3 … su auditoría y Actions siguen pendientes"; "Codex sin informe (U-32) … tope `PENDIENTE_DE_AUDITORIA_EXTERNA`" | Ola 3 local: **doble auditoría** (AC (B) y Codex), Actions NO EJECUTADO (U-29). `-idem-`: **APROBADO CON OBSERVACIONES (doble)** (`-idem-cierre.md` §7) |
| `-stride-owasp.md` | `:40-43` (condición H-17) | Si todavía dice "re-ejecución de AC pendiente" | Reproducida por AC (C) con las mismas cifras y auditada por Codex (499/499 de producto iguales) |
| `-stride-owasp.md` | T-09 (`:127`), T-29 (`:157`), S3-06 (`:228`), §6 intro (`:247`), R-N (`:267`) | "una sola auditoría, U-32" / "cierre formal `PENDIENTE_DE_AUDITORIA_EXTERNA`" | **Doble auditoría** (Codex: H-06 cerrado para U-31). R-N pasa a **cerrado** |
| `-stride-owasp.md` | §7 (`:347-348`) | "re-ejecución por los auditores pendiente (con Codex desde las 16:00)" | Ola 3 y H-17 auditadas por AC y Codex. Codex evaluó Docker y PostgreSQL **con los logs archivados**, sin ejecutarlos. Quitar la expectativa con hora (DOC-07) |
| `-stride-owasp.md` | R-Z1 / R-Z3 | — | Agregar las referencias Codex H-01 y H-02 de `-idem-` (coinciden con AC-05 y AC-04). Opcional: Codex H-03 (corte de compatibilidad con claves opacas previas y OpenAPI histórico) como INFO |
| `-proteccion-datos.md` | `:19`, `:23`, `:223`, `:239-241` (DOC-08) | `idem` "`PENDIENTE_DE_AUDITORIA_EXTERNA` (U-32)"; "Revisión del Líder y de los auditores" pendiente | `idem` con doble auditoría. Este documento: revisión del Líder + Auditor-Claude (APROBADO CON OBSERVACIONES); según el plan R8 no exige a Codex |
| `-analisis-etico.md` | §8, fila "Dependencia de un proveedor" (`:106`) | Relato hasta U-32 | Agregar **U-35**: Codex volvió a las 16:00 y auditó `idem` y H-17/Ola 3. Nunca ejecutó PostgreSQL ni Docker; la integración tiene un solo ejecutor independiente (AC). Codex no auditó documentos |
| `-bitacora-ia.md` | fila 19 (Codex) | Si termina en la cancelación de `idem` (U-32) | Agregar: tras U-35 auditó `idem` (APROBADO CON OBSERVACIONES, H-06 cerrado) y H-17/Ola 3 (APROBADO CON OBSERVACIONES) a las 16:12 (`-idem-auditoria-codex.md`, `-h17-auditoria-codex.md`) |
| `-bitacora-ia.md` | fila 18 (Auditor-Claude) | — | Agregar la auditoría documental final (`-documentos-auditoria-claude.md`, APROBADO CON OBSERVACIONES) |
| `README.md` | nota de H-17 (`:105-111`), si dice "re-ejecución independiente pendiente" | — | "Reproducida por Auditor-Claude y auditada por Codex" |

**Último paso: DOC-04.** Regenerar la huella final como se indica en `2026-11-26-s3-cierre.md` §6.
