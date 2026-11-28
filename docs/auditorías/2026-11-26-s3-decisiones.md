# 2026-11-26-s3 · Decisiones del usuario y asignación de la mesa

Registro de gestión del ciclo (lo mantiene la mesa). Complementa `2026-11-26-s3-plan.md`.

## Decisiones del usuario (2026-11-26)

| ID | Tema | Decisión |
|---|---|---|
| U-01 | R4 · honestidad del aviso y de la versión de la IA | **Aprobado corregir.** Migración nueva `V11` con la versión real (`reglas-1.2 / sim-llm-1.0`), aviso sin "modelo entrenado", paridad en `FakeApi`, contrato y test. Doble auditoría obligatoria. |
| U-02 | Autoría de los documentos (D-13 del plan) | **Los redacta el Carpintero**, en `docs/auditorías/`. Los **corrigen el Líder y el Auditor-Claude** (y Codex en la doble auditoría). |
| U-03 | Presentación y guion | **Fuera de alcance de los agentes.** No se hacen láminas ni guion (R11 se reduce a: filas de bitácora de IA de esta sesión + análisis ético). |
| U-04 | Edición OWASP | **OWASP Top 10:2025 con columna de equivalencia a 2021**, más OWASP API Security Top 10:2023. |
| U-05 | Letra del equipo | **D** → archivos `S3_EquipoD_<Entregable>.pdf`. |

## Decisiones del usuario sobre el cierre del paquete IA (2026-11-26, ver `2026-11-26-s3-ia-cierre.md`)

| ID | Tema | Decisión |
|---|---|---|
| U-06 | E-5 · paridad del asistente en `FakeApi` | **Replicar `reglas-1.2` en `FakeApi`** (cierra el MEDIO; no se acepta como deuda). |
| U-07 | E-4 · `.gitattributes` | **Autorizado crear `.gitattributes` en la raíz** para fijar LF en el dataset y las evidencias, además de normalizar el hash en el código. |
| U-08 | E2E en re-auditoría | **Autorizado** que los auditores levanten núcleo y simuladores en 8080/8090 **de a uno a la vez, coordinado por la mesa**, con BD embebida nueva en el scratchpad (nunca `backend/data/`). |
| U-09 | V12 (unicidad regla↔recomendación) | **No por ahora.** C-02 se cierra con compare-and-set + prueba concurrente. |

## Decisiones del usuario sobre hallazgos del paquete DevSecOps (2026-11-26)

| ID | Tema | Decisión |
|---|---|---|
| U-10 | SAST: 3 SQL concatenados (`PersistenciaCofreJdbc.java:213`, `PersistenciaPuntosJdbc.java:45,47`) | **Reescribir como SQL literal** (sin `nosemgrep`). Toca persistencia de ledgers → doble auditoría obligatoria. |
| U-11 | Bypass del bloqueo de 3 PIN (preexistente, ALTO según el Carpintero) | **Sin acción por ahora** ("no hagas nada de eso por ahora"): ni corrección ni trabajo nuevo hasta nueva decisión del usuario. |
| U-12 | PII en claro (cédula, nombres, apellidos, fecha de nacimiento; `V2__identidad.sql:11-16`) | **Documentar + corregir docs:** `docs/arquitectura.md` no debe afirmar cifrado que no existe; el esquema de protección de datos lo declara como brecha con plan de remediación (Sesión 4). Sin cambios de código. |
| U-13 | MEDIO preexistentes (token de operador 8 h irrevocable, hash de liquidación sin firma, step-up reutilizable 5 min) | **Documentarlos** en STRIDE como riesgos conocidos con control compensatorio y plan para la Sesión 4. Sin cambios de código. |

## Cambio de decisión tras la auditoría de Codex del paquete DevSecOps (2026-11-26)

| ID | Tema | Decisión |
|---|---|---|
| U-14 | Hash del archivo de liquidación (Codex H-07, **CRÍTICO**; mesa lo verificó en `ServicioConciliacion.java:70-72,103-104`: hash inválido → solo WARN, se concilia y se ordenan reversos) | **Reemplaza a U-13 para este punto: corregirlo.** Hash inválido → archivo en cuarentena, sin conciliar, sin transiciones ni reversos; caso en backoffice y auditoría; pruebas. Pagos → doble auditoría obligatoria. |
| U-15 | Resto de preexistentes (PIN H-04, PII en claro H-05, token de operador H-06, step-up H-08) | **Se mantiene lo decidido:** PIN sin acción por ahora (U-11); PII, token y step-up se documentan (U-12, U-13). |

## Codex fuera del ciclo (2026-11-26)

| ID | Tema | Decisión |
|---|---|---|
| U-16 | Disponibilidad de Codex | **El usuario cortó Codex por falta de tokens.** Revisión obligatoria (gate) desactivada; jobs en curso cancelados (auditorías Codex de Seguridad y de conciliación sin informe). Desde aquí aplica CLAUDE.md §6 "Si Codex no está disponible": Auditor-Claude corre igual, pero los paquetes de auditoría obligatoria quedan **`PENDIENTE_DE_AUDITORIA_EXTERNA`**, nunca `APROBADO` con una sola auditoría. Las notas parciales de Codex no son informe ni veredicto. |

Nota parcial de Codex (paquete Seguridad, sin informe, solo como insumo): reprodujo tres vías por las que el validador acepta llaves públicas fuera de desarrollo — Base64 sin relleno, llaves de prueba publicadas, y `prod` combinado con `local`/`docker`/`test`; confirmó en los JAR de Spring Boot 4.1.2 la sustitución de `server.error.*` por `spring.web.error.*`.

## Decisiones sobre el cierre de DevSecOps (2026-11-26, ver `2026-11-26-s3-devsecops-cierre.md`)

| ID | Tema | Decisión |
|---|---|---|
| U-17 | E-4 (cobertura de reglas Semgrep 6/28) y E-5 (ZAP sin API autenticada) | **Corregir ambos.** Ampliar reglas Semgrep con sus tests; ZAP con autenticación de demo para escanear la API autenticada (la ejecución contra el núcleo queda en la Ola 3). |
| U-18 | Preexistentes ALTO: bloqueo de 3 PIN, PII en claro, token de operador 8 h | **Declararlos los tres** en STRIDE / protección de datos como riesgos conocidos con su severidad real y plan para la Sesión 4, **sin tocar código**. Para el PIN, reemplaza "sin acción" de U-11 por "documentado"; sigue sin corrección de código. |

## Decisiones sobre los paquetes Conciliación y Seguridad (2026-11-26)

| ID | Tema | Decisión |
|---|---|---|
| U-19 | Conciliación H-02 (MEDIO): fecha en cuarentena sin remediación | **Aceptado por escrito por el usuario** como límite conocido; se documenta con plan de remediación con doble control (dos operadores) para la Sesión 4. Sin código nuevo. |
| U-20 | Seguridad H-02 (MEDIO, preexistente): clave de BD y huella mTLS de desarrollo por defecto en el perfil base | **Corregir:** sacarlas del perfil base a perfiles locales/docker/test y sumarlas al validador fail-fast de R6, junto con los BAJO del validador (llaves de prueba publicadas aceptadas en `prod`, `prod` combinado con perfiles locales, Base64 sin relleno, espacios finales). |

## Decisión sobre la ronda 2 de Conciliación (2026-11-27)

| ID | Tema | Decisión |
|---|---|---|
| U-21 | Conciliación R2-01 (BAJO): monto fraccionario/desbordado truncado en silencio con hash válido (`SuicheHttp.java:137`), puede llevar un pago de CAPTURADO a CONCILIADO | **Corregir** (E-5 opcional del cierre §9 pasa a obligatoria): rechazar montos no enteros o fuera de rango (y demás campos fuera de dominio) con `502 SERVICIO_EXTERNO` sin persistir; prueba + re-auditoría corta de Auditor-Claude. En la cola del Carpintero-A después de Seguridad. |

## Codex de vuelta (2026-11-27)

| ID | Tema | Decisión |
|---|---|---|
| U-22 | Disponibilidad de Codex | **El usuario recargó tokens: Codex vuelve al ciclo** (vía `codex:codex-rescue`). Reemplaza a U-16 desde aquí. Criterio de la mesa para cuidar tokens: **una auditoría Codex por paquete, sobre su estado final** (SQL ya; Conciliación tras E-5/U-21; Seguridad y DevSecOps tras su Fase E). Con ambas auditorías, el paquete puede salir de `PENDIENTE_DE_AUDITORIA_EXTERNA`. La revisión obligatoria al cierre de turno (gate) sigue **desactivada**. |

## Decisión sobre el multiplicador de racha (2026-11-27)

| ID | Tema | Decisión |
|---|---|---|
| U-23 | L-2 (BAJO, preexistente; `sql-cierre.md` §7): el multiplicador de racha de los Puntos Ahorra trunca en vez de redondear HALF_UP (`PuntosPorAporte.java:20-23`) | **Documentarlo** en R8 como desviación conocida frente a CLAUDE.md §4.2, con plan para la Sesión 4. Sin cambio de código (evita regresión del Cofre y de las cifras de la demo). |

## Decisiones tras la consolidación con Codex de Conciliación y Seguridad (2026-11-27)

Nota: el Líder llamó "U-23" a su propuesta en `concil-cierre.md` §10; U-23 ya existía (multiplicador de racha). Esta propuesta queda registrada como **U-24**.

| ID | Tema | Decisión |
|---|---|---|
| U-24 | Conciliación, MEDIO residual: reanudación parcial de una conciliación interrumpida y L-3 (pago en `CON_DIFERENCIA` sin reverso completado), sin recuperación automática | **Aceptado por escrito por el usuario:** se documenta en R8 con plan para la Sesión 4. Se corrigen igual los CRÍTICO/ALTO (E-6…E-9 de `concil-cierre.md` §10). |
| U-25 | Seguridad, BAJO E-10, E-11, E-12 (`seg-cierre.md` §9) | **Documentarlos** en R8 en vez de corregirlos. Los ALTO (C-12, C-13) y MEDIO (C-14, C-15, C-16) se corrigen. |

## Decisión sobre la ronda 2 de DevSecOps (2026-11-27)

| ID | Tema | Decisión |
|---|---|---|
| U-26 | E-17 (`devsecops-cierre.md` §10): `CalculadoraKpis.java:77` usa `double` para la tasa de los KPIs (no es dinero; viola la letra de R-01; la regla Semgrep ampliada E-16 lo marcaría) | **Pasarlo a aritmética entera** (`tasaPb`), con prueba de que los KPIs dan lo mismo. Lo hace el Carpintero-C (Java/Maven) después de Seguridad. Sin excepción en Semgrep. |

## Criterio de corte (2026-11-27)

| ID | Tema | Decisión |
|---|---|---|
| U-27 | Seguridad tras la ronda 3 (Codex: H-02/C-13 ALTO, H-03 parcial, H-05 MEDIO; Auditor-Claude: R3-01 ALTO PAN agrupado junto a otro grupo de dígitos escapa a guarda y barrido; R3-02 MEDIO llave de 32 bytes en cero/baja entropía; R3-03 BAJO; R3-04…06 INFO) | **Una ronda final y cortar:** (1) detector de PAN robusto por **ventanas deslizantes** sobre toda secuencia de grupos de dígitos consecutivos ignorando separadores, marcando cualquier ventana de 13–19 dígitos que pase Luhn, en la guarda Y en el barrido (este con implementación independiente); se aceptan más falsos positivos del lado seguro (documentados); (2) R3-02 rechazo de llaves de baja entropía/cero; (3) CORS: autoridad y puerto válidos (H-05, R3-05). Tras la re-auditoría doble, **cualquier hueco heurístico residual de PAN se documenta como riesgo aceptado en R8, sin más rondas**. |
| U-28 | Criterio de corte global para Conciliación, DevSecOps y Seguridad | **La ronda en curso + como mucho una corrección final por paquete.** Lo que quede en BAJO/MEDIO (o heurístico) se documenta como aceptado en R8. **Solo un CRÍTICO nuevo que mueva dinero** abre otra ronda. Objetivo: dejar tiempo para Ola 3, H-17, R10 y el cierre global antes del domingo 2026-11-29 23:59. |

## Push (2026-11-27)

| ID | Tema | Decisión |
|---|---|---|
| U-29 | Push a GitHub para la Ola 3 (ver el pipeline en Actions) | **Lo hace el usuario, no los agentes ni la mesa.** Ningún agente hace commit ni push. Cuando el árbol esté listo, la mesa le entrega al usuario qué subir, a qué rama sugerida y qué revisar en Actions; el usuario comparte después el resultado (o el enlace/log) para archivarlo como evidencia. |

## Ampliación de la ronda final de Seguridad (2026-11-27)

| ID | Tema | Decisión |
|---|---|---|
| U-30 | R5-02 (ALTO preexistente, reclasificado por el Líder): `referenciaSuiche` del flujo de pago escrita sin guarda de PAN en `historial_estado_pago` y auditoría (`ProcesadorPago.java:185,187`) | **Entra en la ronda final de Seguridad (U-27) como E-17** (`seg-cierre.md` §10.5): marcador `[omitido: forma de PAN]` solo en esos dos ledgers, con `DetectorPan`, sin tocar la máquina de estados ni el emparejamiento. No abre otra ronda. |

## Extensión de U-26 (2026-11-27, mesa)

| ID | Tema | Decisión |
|---|---|---|
| U-26b | Caso nuevo del corte SAST (DevSecOps ronda 3): `OyentesPuntos.java:36` convierte `multiplicadorX100() / 100.0` a `double` para el texto del bono que queda en el ledger de puntos (formato no es-VE) | **Mismo criterio que U-26** (decidido por el usuario para `CalculadoraKpis`): aritmética entera y formato es-VE, sin `nosemgrep`. Lo hace el Carpintero-C (Java) al final de su cola; toca el ledger de puntos → doble auditoría. Nota de la mesa: el Carpintero-B usó el puerto 8080 ~2 s por error durante su ronda 3 (estaba libre; declarado). |

## Idempotency-Key como UUID (2026-11-27)

| ID | Tema | Decisión |
|---|---|---|
| U-31 | Codex H-06 (ALTO, Seguridad final) + Auditor-Claude R6-01 (BAJO, Conciliación final): la `referencia` del archivo de liquidación es la `Idempotency-Key` del pago (texto opaco ≤64); una clave con forma de PAN (o un UUID que el detector marque) hace que E-15 devuelva 502 y bloquea la conciliación de todo el día | **Exigir UUID:** al crear el pago, la `Idempotency-Key` debe ser un UUID canónico (si no, 400 con código estable); en la conciliación, la `referencia` se valida como UUID en vez de pasarle la heurística de PAN (la de `referenciaSuiche` se mantiene). Sincronizar contrato de pagos, `FakeApi`/DTO de la app (la app ya genera UUID) y pruebas. Re-auditoría corta doble. |
| — | R4-05 (Líder, `seg-cierre.md` §11): prueba intermitente — el KYC falso rechaza cédulas aleatorias terminadas en 666 y puede tumbar H-17 | Acción mínima de la mesa (sin tocar producción ni el simulador): volver a sortear la cédula si termina en 666 en `PruebaIntegracion.registrar` y en `scripts/prueba_e2e.py`. Va con U-31. |

## Codex fuera otra vez (2026-11-27)

| ID | Tema | Decisión |
|---|---|---|
| U-32 | Disponibilidad de Codex | **El usuario corta Codex de nuevo por límite de uso ("aplica lo mismo que anoche").** Reemplaza a U-22 desde aquí. Se canceló la auditoría Codex del paquete `idem` (`task-mwz9l9z5-4qkq4k`, sin informe). Aplica CLAUDE.md §6 "Si Codex no está disponible": Auditor-Claude corre igual; los paquetes que no tengan ya doble auditoría quedan **`PENDIENTE_DE_AUDITORIA_EXTERNA`** (hoy: `idem` / U-31). Los informes Codex existentes siguen valiendo. No relanzar Codex sin que el usuario lo pida. |

## Decisiones sobre el cierre de U-31 y la demo (2026-11-27)

| ID | Tema | Decisión |
|---|---|---|
| U-33 | AC-08 (Auditor-Claude, `idem-auditoria-claude.md`): si se "Avanza 1 día" en modo demo y después se paga una TDC, el pago termina reversado (`falta_suiche`) porque el simulador del suiche usa el reloj real; la demo guiada del README hace justo ese orden (paso 5 avanzar día, paso 6 pagar TDC) | **Reordenar la demo:** pagar la TDC ANTES de avanzar el día (la conciliación con "Avanzar 1 día" al final). Se cambia el orden en `README.md` (R10) y se avisa al equipo para su guion. Sin tocar código; se declara en R8. |
| U-34 | U-31, MEDIO AC-01 (409 por clave de otro dueño sin prueba) y AC-02 (step-up antes de ejecutar el pago sin prueba); BAJO AC-03 (orden del `FakeApi` sin prueba) | **Agregar las pruebas** (solo pruebas, sin tocar producción), antes de H-17. Los demás BAJO/INFO de `idem` van a R8 (U-28). |

## Modo autónomo hasta las 20:00 (2026-11-27 ~14:10)

| ID | Tema | Decisión |
|---|---|---|
| U-35 | El usuario sale hasta las 20:00 y pide **no hacerle preguntas**; avisa que el límite de Codex se reinicia a las 16:00 | La mesa decide sola dentro de los criterios ya fijados (U-27/U-28: una corrección final por paquete; BAJO/MEDIO residual a R8; solo un CRÍTICO que mueva dinero reabre) y registra cada decisión aquí como "decisión de la mesa (U-35)" para que el usuario la revise a las 20:00. **Interpretación de la mesa:** a partir de las 16:00 se usa Codex de nuevo (reemplaza a U-32 desde esa hora), con el mismo criterio de ahorro (una auditoría por paquete pendiente, sobre su estado final: `idem` y la verificación H-17/Ola 3). El push sigue siendo del usuario (U-29): la mesa deja listas las instrucciones para las 20:00. Nada de commit/push. |

### Decisiones de la mesa bajo U-35 (para revisión del usuario a las 20:00)

| ID | Tema | Decisión de la mesa |
|---|---|---|
| M-03 | La huella de H-17 (`h17-verificacion.md`) incluía `README.md`, `docs/arquitectura.md` y los dos contratos, que R10 modificó después (15:20 → 15:28) | **No se repite H-17.** La mesa verificó con `diff -rq` entre la copia del árbol de las 15:20 (sobre la que Auditor-Claude re-ejecuta H-17) y el árbol actual que **solo difieren 8 documentos** (README, `arquitectura.md`, dos contratos, tres documentos R8 y las instrucciones de push): cero cambios en código, pruebas, migraciones, configuración o scripts. El cierre global debe registrar la huella final y este delta documental. |
| M-02 | Ola 3: los pasos `sbom-nucleo`/`sbom-simuladores` de `scripts/devsecops_local.sh` fallan en Git Bash/Windows (`sh ./mvnw` → `ClassNotFoundException` del Launcher de plexus); el script lo cuenta bien como FALLO_OPERATIVO (exit 2 "INCOMPLETA") | **Aplicar el fix de una línea** propuesto por el Carpintero-F: en MINGW/MSYS invocar `cmd //c mvnw.cmd` en lugar de `sh ./mvnw`, sin cambiar el comportamiento en Linux/CI. Conservar como evidencia la corrida fallida y la corrida con el fix; re-ejecutar el script completo. Queda para la verificación de Auditor-Claude (y Codex desde las 16:00) dentro de la auditoría de la Ola 3. |
| M-01 | Ola 3: el corte `gitleaks-arbol` (árbol del próximo push) da HALLAZGO por `generic-api-key` en `mobile/ahorra_mas_app/test/fake/fake_api_test.dart:83,96` (UUID fijos de prueba de U-31 en `idempotencyKey: '…'`); triage del Carpintero-F: 2 falsos positivos; el historial sale limpio. Sin corregir, el job `secretos` de Actions quedaría rojo | **Opción (b): cambio solo de prueba** — extraer el UUID a una constante y pasar `idempotencyKey: clave`, sin producción y **sin ampliar** la allowlist de `.gitleaks.toml` (coherente con E-2: excepciones mínimas por ruta y valor). Re-ejecutar el corte y archivar antes/después. |

## Asignación de la mesa (paralelismo sobre un solo árbol de trabajo)

Para evitar choques de `target/` y de PostgreSQL embebido, **solo un Carpintero ejecuta Maven a la vez**:

| Paquete | Prefijo de artefactos | Rebanadas | Carpintero | Maven |
|---|---|---|---|---|
| IA | `2026-11-26-s3-ia-` | R0, R1, R2a, R2b, R3, R4, luego R2c y R3-eval | Carpintero-IA | Sí (dueño de Maven) |
| DevSecOps | `2026-11-26-s3-devsecops-` | R5 (workflows + herramientas locales con Docker) | Carpintero-DevSecOps | **No** hasta que la mesa lo indique (lo que dependa de Maven/servicios queda `PENDIENTE` para la Ola 3) |
| Seguridad en código | `2026-11-26-s3-seg-` | R6, R7 | Carpintero-IA, después del paquete IA | Sí |
| Documentos | `2026-11-26-s3-docs-` | R8 (borrador ya; final con cifras), R9, R10, R11 reducido | Carpintero-DevSecOps (R8 borrador); R9 tras métricas reales | No |

Entorno al despachar: Docker Desktop **apagado** (el usuario debe abrirlo para Semgrep/Trivy/Gitleaks/ZAP). Push a GitHub para ver Actions: **pendiente de permiso del usuario**.
