# 2026-11-26-s3 · Auditoría documental final (Auditor-Claude): R8, R9, R10, R11 y borrador de cierre global

| Campo | Valor |
|---|---|
| Alcance | R8: `-stride-owasp.md`, `-proteccion-datos.md`, `-arquitectura-datos.md` · R9: `-ficha-dataset.md`, `-evaluacion-ia.md`, `-model-card.md` · R11: `-bitacora-ia.md`, `-analisis-etico.md` · R10: `README.md`, `docs/arquitectura.md`, `docs/contrato-api.md`, `docs/contrato-simuladores.md` · borrador `-cierre.md` |
| Auditor | Auditor-Claude (subagente), independiente del Carpintero-E y del Líder. No edité ningún documento auditado; el único archivo que escribí es este |
| Fecha | 2026-11-27, 15:46–16:05 (America/Caracas), sobre el árbol de trabajo de esa hora |
| Independencia | La revisión del Líder (`-revision-documentos.md`) la leí para saber qué cambió, pero verifiqué cada punto contra el código y las evidencias. No leí ningún `-auditoria-codex.md` nuevo |
| **Veredicto** | **APROBADO CON OBSERVACIONES** (0 CRÍTICO · 0 ALTO · 0 MEDIO · 4 BAJO · 6 INFO). Ninguna cifra sin fuente, ningún control inexistente presentado como implementado, ninguna contradicción con un cierre o una decisión U-xx. Los documentos que afirman controles de seguridad (R8) siguen como máximo en **`PENDIENTE_DE_AUDITORIA_EXTERNA`** mientras Codex no los audite (`CLAUDE.md` §6) |

## 1 · Contexto leído

- `CLAUDE.md` (§4, §6, §8, §9), `AGENTS.md` (§2, §3), `README.md`, `-s3-decisiones.md` (U-01…U-35, M-01…M-03), `-s3-contexto-mesa.md` §11.
- Los 13 documentos del alcance, completos (el STRIDE en sus 356 líneas, con las tablas §2–§7 leídas desde el archivo).
- `-revision-documentos.md` del Líder; `-h17-verificacion.md`; mi `-h17-auditoria-claude.md`; `-idem-cierre.md`, `-devsecops-cierre.md` §11.
- Evidencias consultadas: `evidencias/ia/{clasificador.json, guardia-pii.json, llm.json, llm-antes-r3-ronda1.json, payload-llm.json, guardrail-salida.json, guardrail-salida-operadores-ronda2-con-verificador-ronda1.json, dataset.csv, dataset.sha256}`; `evidencias/devsecops/ola3/corrida-2/*`; `evidencias/tls/handshakes-openssl.txt`; `evidencias/h17/*` (incluida `h17-arbol-sha256-final.txt`).
- Código abierto para verificar citas: `ServicioAcceso.java`, `ServicioTokens.java`, `SeguridadConfig.java`, `ValidadorSecretos.java`, `PersistenciaPagosJdbc.java`, `ProcesadorPago.java`, `TextoNoConfiable.java`, `CalculadoraKpis.java`, `Montos.java`, `OyentesPuntos.java`, `OyentesBackoffice.java`, `AdaptadoresExternosIdentidad.java`, `ClaveIdempotencia.java`, `ErrorNegocio.java`, `ManejadorErrores.java`, `ServicioReglas.java`, `application.yml`, `V4__pagos.sql`, `V9__datos_semilla.sql`, `V11__version_modelo_honesta.sql`, `SinPanIntegracionTest.java`, `GeneradorDatasetSintetico.java` (hash), simuladores `KycService.java`, `Tiempo.java`, `BancoService.java`.
- PDF de concepto (`Documentos/Ahorra+ - Impulsa Tech, C.A - …pdf`, extraído con `pdftotext`) para los supuestos de volumen.

## 2 · Evidencia ejecutada

| # | Qué | Resultado |
|---|---|---|
| V1 | Script propio (`<scratchpad>\aud-docs\citas.py`) que extrae **todas** las citas `archivo:línea[-línea]` de los 13 documentos, resuelve el archivo en el árbol actual y comprueba que la línea exista | **487 citas** (STRIDE 319, protección 113, arquitectura de datos 38, model card 17), **0** archivos inexistentes, **0** líneas fuera de rango |
| V2 | Verificación **semántica** de 24 citas (leí la línea y comprobé que es el control afirmado) | **24/24 correctas**. Ejemplos: `ServicioAcceso.java:192` (contador vuelve a 0), `:118` (reactivación), `ServicioTokens.java:73` (8 h), `SeguridadConfig.java:180` (`"operador".equals(tipo)`), `ValidadorSecretos.java:147` (`BYTES_MINIMOS`), `:156` (huellas), `PersistenciaPagosJdbc.java:108` (`FOR UPDATE`), `ProcesadorPago.java:188` (`TextoNoConfiable.sinPan`), `TextoNoConfiable.java:23` (marcador), `:44-46` (`sinPan`), `CalculadoraKpis.java:85` (`tasaPb`), `Montos.java:38` (`formatearMultiplicador`), `OyentesPuntos.java:36`, `OyentesBackoffice.java:48` (`ahorra.demo.habilitado`), `AdaptadoresExternosIdentidad.java:105` (BCrypt 10), `yml:56`, `:59`, `:61` (30 días saldo rápido), `:166` (TLSv1.3,TLSv1.2), `V4__pagos.sql:56`, `V9:61`, `V11:17-18`, `SinPanIntegracionTest.java:86`, `:560` |
| V3 | Muestreo de cifras contra sus fuentes (Python sobre los JSON/CSV; `grep` en logs) | **71 cifras verificadas, 71 coinciden** (tabla §3) |
| V4 | `sha256sum` del generador y del dataset | `GeneradorDatasetSintetico.java` = `754549e0…3f539d4`; `dataset.csv` = `515b20ee…b726a3`. Coinciden con la ficha y la model card |
| V5 | `sha256sum -c h17-arbol-sha256-final.txt` en el repo (15:5x) | **512/513**: `README.md` FAILED (cambió después de tomar la huella final; DOC-04) |
| V6 | `pdftotext` del PDF de concepto, búsqueda de los supuestos de volumen | "Mercado objetivo inicial … **60.000 (supuesto propio: 1 % del mercado** disponible)", "Mercado disponible … 6 millones (supuesto…)" (DOC-09) |

## 3 · Cifras verificadas (muestra)

| Documento:línea | Cifra | Fuente | ✓ |
|---|---|---|---|
| model-card:63 | Exactitud 0.6046 [0.5948, 0.6132]; mayoritaria 0.4118 [0.4022, 0.4211]; tolerancia 0.5433 [0.5328, 0.5527] | `clasificador.json` `reglas/lineasBase[*].ic95Bootstrap.exactitud` | ✓ |
| model-card:64 | Macro-F1 0.5820 [0.5713, 0.5920]; 0.1945 [0.1912, 0.1975]; 0.5424 [0.5323, 0.5516] | ídem `macroF1` | ✓ |
| model-card:65-66 | Macro-AUC 0.7737 [0.7666, 0.7798]; AUC 0.8256 / 0.6539 / 0.8414; tolerancia 0.7640 / 0.5623 / 0.7784 | ídem `macroAucOvr`, `aucOvr*` | ✓ |
| model-card:67-68 | Sobre-riesgo 0.1330 [0.1267, 0.1397]; tolerancia 0.3071 [0.2980, 0.3166]; sub-clasificación 0.2624 [0.2541, 0.2711] | ídem | ✓ |
| model-card:70 | 0 sugerencias fuera de perfil, 0 violaciones R-23 | `invariantes` | ✓ |
| model-card:89-94 | R4 0.2468, R5 0.1945, R2 0.0759; brecha 0.1709036398957582; R2 sub 0.3207; contrafactual 0.2389683659077171 → 0.0846262341325811; volatilidad alta 0.0973, recall dinámico 0.26851851851851855 | `sesgos.rangoIngreso[*]`, `brechasRangoIngreso[1]`, `penalizacionIngresoBajo`, `volatilidadSaldo[1]` | ✓ |
| model-card:20 | Reglas 800 / 1 200 / 1 500 pb | `invariantes.reglaSugeridaPctIngresoPbPorPerfil` | ✓ |
| model-card:78-79 | LLM 500 casos, 1.0 / 0.0; respaldo 0.0 → 1.0, 500 sin aviso, 224 alucinación extendida | `llm.json`, `llm-antes-r3-ronda1.json` | ✓ |
| model-card:80 | Payload 4320/4320, `tasaConformidad` 1.0 | `payload-llm.json` | ✓ |
| model-card:81 | Guardia PII 0.42105263157894735 / 0.23333333333333334 (68 casos) | `guardia-pii.json` `total` (TP 16/38, FP 7/30) | ✓ |
| model-card:82, :84 | 9995/9995 y 4998/4998, 0 FP; L1 y L2 0.0 | `guardrail-salida.json` | ✓ |
| model-card:83 | 0.687543771885943 y 0.6894757903161265 | `guardrail-salida-operadores-ronda2-con-verificador-ronda1.json` | ✓ |
| ficha:48-56 | N 10 000 (`wc` 10 001), semilla 20261126, hashes | `dataset.csv`, `clasificador.json`, V4 | ✓ |
| ficha:107-116 | Referencia 4118/3813/2069; predicción 5024/3453/1523; objetivo 3429/2952/3619; tolerancia 3382/3407/3211; R1–R5 984/3979/3415/1329/293; metas 2986/4011/1973/1030; informal 5117/4883; horizonte 1–120; volatilidad 0–9904, ≥3 000: 3668; ingreso 1020–618387 | `dataset.csv` (recontado con Python) y `clasificador.json` | ✓ |
| ficha:34; model-card:22 | `DATE '2026-10-15'` (V9), `DATE '2026-11-26'` (V11) | `V9__datos_semilla.sql:61`, `V11:17-18` | ✓ |
| STRIDE §7 | SBOM 109/39; `trivy sbom` 110/40 paquetes, 0 vulns | `corrida-2/sbom-*.cdx.json`, `trivy-sbom-*.json` | ✓ |
| STRIDE §7; protección:225 | `trivy image` 247/186 paquetes, 151 MEDIUM + 12 LOW (88 con corrección), 0 HIGH/CRITICAL, ubuntu 26.04 | `trivy-imagen-*.json` | ✓ |
| STRIDE §7 | Trivy fs 109/40/99 paquetes, 0 vulns | `trivy-fs-*.json` | ✓ |
| STRIDE §7 | Semgrep 324 reglas en 214 archivos, 0 hallazgos; corte 0 en 178 | `semgrep-scan.log.txt`, `semgrep-corte.log.txt` | ✓ |
| STRIDE §7; protección:116 | ZAP 62 mensajes, 20 de la sesión (19×200 + 1×404), cobertura true/true, 0 FAIL, 10062 ausente; E2E por el proxy 35/35 | `zap-api.json`, `zap-api-urls.txt`, `zap-api-completo.json`, `prueba-e2e-por-zap.log.txt` | ✓ |
| STRIDE §7 | Baseline FAIL-NEW 0, WARN-NEW 3, IGNORE 2, PASS 63; 10098 PASS | `zap-baseline-backoffice.log.txt` | ✓ |
| STRIDE T-05; protección:59-60 | TLS 1.3 `TLS_AES_256_GCM_SHA384`, TLS 1.2 `ECDHE-ECDSA-AES256-GCM-SHA384`; 1.1/1.0 alerta 70; CBC alerta 40; ALPN h2 | `tls/handshakes-openssl.txt` | ✓ |
| STRIDE R-Z4; cierre:23, :37 | Orden U-33 38/38; orden viejo 5 fallas | `h17-e2e-orden-u33.log.txt` (38 `[OK ]`), `h17-e2e-contraste-orden-viejo.log.txt:63` | ✓ |
| README:101-111; STRIDE:41-43; protección:20 | 270/0/0/1, 31, 67, 35/35, V1…V12 | `h17/*.log.txt` y mi re-ejecución (`-h17-auditoria-claude.md` E1–E6) | ✓ |
| arquitectura-datos:87 | 60.000 usuarios, 1 % del mercado | PDF de concepto §4 (V6) | ✓ |

## 4 · Criterios de la mesa

| Criterio | Resultado |
|---|---|
| Ninguna cifra sin fuente archivada (≥ 20) | **Cumplido**: 71/71 (§3). Los volúmenes de `-arquitectura-datos.md` están rotulados como supuestos; el de usuarios sí tiene fuente (DOC-09) |
| Nada contradice un cierre o una U-xx | **Cumplido.** Estados de los 9 paquetes en STRIDE :29-38 y cierre §1 coherentes con sus cierres; R-A/R-B/R-C como ALTO declarados (U-18); U-19/U-24/U-27/U-28 como aceptados; U-31 como `PENDIENTE_DE_AUDITORIA_EXTERNA`; U-33 aplicada. Matiz de redacción en DOC-10 |
| Honestidad sobre lo no ejecutado o pendiente | **Cumplido.** Actions `PENDIENTE (push)` (U-29) en README:136-137, STRIDE §7/§8, ética:102, cierre §4; el sandbox de Codex sin PostgreSQL (`pg_ctl` error 87, fuente `-sql-cierre.md`) en ética:106 y cierre:73; `idem` y R8 en `PENDIENTE_DE_AUDITORIA_EXTERNA`; rotación de llaves "diseñada, no implementada" (protección §5.2). Restos de estado viejo en DOC-01 y DOC-07/08 |
| Coherencia entre documentos (IDs de riesgo y estados) | **Cumplido en los IDs**: R-A…R-Z4 y R-X1…R-X4 se usan igual en STRIDE §6, protección §7, cierre §3/§5 y `arquitectura.md` §8 (R-A, R-C, R-D, R-L, R-M). **Incoherencia de estado** en DOC-01 |
| `archivo:línea` vigentes | **Cumplido**: 487/487 existen en el árbol actual y 24/24 de la muestra semántica son el control afirmado (V1, V2) |
| Demo del README en el orden U-33 | **Cumplido**: `README.md:81-95` paga la TDC (paso 5) antes de "Avanzar 1 día" (paso 6, "siempre al final"), con el porqué y la nota de la regla y la nómina (H17-C1). Imprecisión menor en DOC-02 |

## 5 · Hallazgos

| ID | Sev. | Documento:línea | Regla | Resumen |
|---|---|---|---|---|
| DOC-01 | BAJO | `-evaluacion-ia.md:9`, `:264`; `-ficha-dataset.md:143` | Coherencia entre documentos | Siguen diciendo que la re-ejecución de H-17 por Auditor-Claude "está pendiente", mientras `-model-card.md:50-51`, `README.md:110-111`, STRIDE :40-41, `-proteccion-datos.md:21` y `-cierre.md:23` ya la dan por hecha (lo está: `-h17-auditoria-claude.md`, veredicto C, 15/15 iguales byte a byte) |
| DOC-02 | BAJO | `README.md:92-93` | Exactitud de la demo (U-33, H17-C1) | El paréntesis "(y una nómina inyectada después tampoco dispara el aporte automático)" generaliza de más: según el código (`ServicioReglas.java:97-99`), una nómina inyectada después de avanzar **sí** dispara una regla creada **antes** del avance, porque la hora real queda después de la vigencia. Las líneas :94-95 lo dicen bien. Esta conclusión sale del código; no la ejecuté |
| DOC-03 | BAJO (preexistente) | `README.md:77` | Exactitud de la demo | "cualquier cédula; terminada en `666` → rechazo". El KYC simulado también rechaza las terminadas en **000** ("Prueba de vida no superada", `mocks/simuladores/…/kyc/KycService.java:46-47`); `prueba_e2e.py` ya las evita (R4-05). Un presentador que use una cédula redonda verá un rechazo inesperado |
| DOC-04 | BAJO | `-cierre.md:97-100`; `evidencias/h17/h17-arbol-sha256-final.txt` | Disciplina de evidencia (M-03) | La huella final (`4e34b524…`) ya no describe el árbol: `README.md` cambió después de tomarla (V5: 512/513). Solo es documentación (no invalida H-17), pero el cierre afirma una huella que no coincide. Hay que regenerarla como **último paso**, después de aplicar las correcciones de este informe |
| DOC-05 | INFO | `docs/contrato-api.md:19-20` | Contrato | "Ausente o en blanco ⇒ `400 IDEMPOTENCY_KEY_REQUERIDA`" omite la salvedad de AC-04 / R-Z3: con la cabecera presente y **en blanco** y sin step-up, el núcleo responde 401 (el step-up va primero, como dice el mismo contrato en :233). Sugerencia: "ausente ⇒ 400; en blanco ⇒ 400 tras el step-up" |
| DOC-06 | INFO | `docs/contrato-simuladores.md` (no lo menciona) | Contrato (R-Z4) | El contrato no declara que los simuladores usan el **reloj real** (`Tiempo.java:18`, `Clock.system`) y no siguen el reloj demo del núcleo. Ese hecho explica AC-08 y H17-C1. Sugerencia: una línea en el control demo `POST /simulador/ob/{codigo}/movimientos` (:113) y en el suiche |
| DOC-07 | INFO | `-cierre.md:7`, `:19`, `:22-23`, `:74-75` frente a STRIDE :7 y §8, `-proteccion-datos.md:22`, `-analisis-etico.md:106` | Coherencia (U-32 frente a U-35) | El cierre dice "Codex audita desde las 16:00" (lectura de la mesa de U-35) y los documentos R8 y R11 dicen "Codex solo si vuelve" o "salió otra vez (U-32)". Ninguno es falso hoy, pero son dos relatos. Al cerrar, unificar con lo que haya pasado y quitar las expectativas con hora ("desde las 16:00") |
| DOC-08 | INFO | `-proteccion-datos.md:239-241`; STRIDE §8, último punto | Estado obsoleto | "Revisión del Líder y de los auditores" sigue como pendiente, pero el Líder ya revisó (:22) y este informe cubre a Auditor-Claude. Solo queda Codex |
| DOC-09 | INFO | `-arquitectura-datos.md:87`; `-revision-documentos.md` D-3; `-cierre.md:92` | Fuente de cifras | El supuesto de **60.000 usuarios (1 % del mercado disponible)** sí está en el PDF de concepto (§4 "Mercado objetivo", "supuesto propio"), así que esa fila tiene fuente y basta con citar la sección. Siguen como supuestos del borrador, a confirmar por el equipo, los "1–2 pagos/mes" y los "≈ 6–8 eventos por pago" |
| DOC-10 | INFO | STRIDE :38 frente a `-cierre.md:22` | Precisión | Para `-idem-`, el STRIDE dice "Auditor-Claude: APROBADO CON OBSERVACIONES" y el cierre "APROBADO en lo técnico". Las dos son ciertas para rondas distintas (U-31 / E-1). Conviene nombrar la ronda en ambos |

**Recomendaciones (todas de redacción; ninguna toca código):**
- **DOC-01:** cambiar las tres frases a "reproducida por Auditor-Claude con las mismas cifras (`-h17-auditoria-claude.md`, veredicto C)".
- **DOC-02:** quitar el paréntesis o decir "y una regla creada después de avanzar no toma la nómina".
- **DOC-03:** "(terminada en `666` → sanciones; en `000` → prueba de vida fallida)".
- **DOC-04:** regenerar `h17-arbol-sha256-final.txt` y su sha256 en `-cierre.md` §6 al final, y repetir la cuenta de archivos que no son documentación.
- **DOC-05 a DOC-10:** opcionales. DOC-07 y DOC-08 se resuelven al consolidar el cierre.

## 6 · Lo que está bien (breve)

- **Cifras:** cada cifra de la muestra coincide con su archivo, sin redondeos a mano (la ficha y la model card copian los valores tal como están en los JSON).
- **Límites declarados:**
  - la model card y la ficha dicen sin rodeos que no hay modelo entrenado, que la validez es interna, que el LLM es un simulador y que la guardia PII es débil;
  - el STRIDE no presenta como implementado nada que el MVP no tenga (gateway, WAF, rate limiting, mTLS real, rotación de llaves).
- **R10 cumple la lista del Líder:**
  - el README tiene la sección de CI y DevSecOps y la de evaluación de IA;
  - `arquitectura.md` matiza F3 y el bloqueo de 3 PIN (R-A) y suma a §8 R-A, R-C, R-D, el rate limiting y el detector de PAN;
  - `arquitectura.md` §7 tiene las filas de IA, seguridad y DevSecOps;
  - `contrato-api.md:59-61` declara R-A.
- **R11:**
  - la bitácora tiene 20 filas con su artefacto y la columna "Integrante" queda para el equipo;
  - el análisis ético incorpora la delegación bajo U-35, la dependencia de Codex, los errores de los propios controles y los cortes por plazo.

## 7 · Condiciones y estado

- **Para entregar:** aplicar DOC-01 a DOC-03 (redacción) y, como último paso, DOC-04 (regenerar la huella final).
- **Estado de los documentos:**
  - **R8:** con la revisión del Líder y esta auditoría quedan con revisión interna completa. Por afirmar controles de seguridad, siguen en **`PENDIENTE_DE_AUDITORIA_EXTERNA`** hasta que Codex los audite (`CLAUDE.md` §6).
  - **R9, R10 y R11:** **APROBADO CON OBSERVACIONES** (BAJO e INFO de arriba).
- **NO EJECUTADO:** no re-ejecuté pruebas para esta auditoría, porque es documental. Las cifras de ejecución que cité las reproduje en `-h17-auditoria-claude.md` (E1–E12). La revisión humana de los 30 textos y la columna "Integrante" son del equipo: no se pueden verificar aquí.
