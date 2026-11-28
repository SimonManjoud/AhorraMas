# 2026-11-26-s3-h17 · Verificación integrada final (H-17) sobre el árbol completo

| Campo | Valor |
|---|---|
| Estado | `EN_DOBLE_AUDITORIA`. **Nota U-32:** Codex está fuera, así que solo **Auditor-Claude** re-ejecuta esta verificación. Los paquetes de auditoría obligatoria que no tengan ya una doble auditoría quedan, como mucho, en `PENDIENTE_DE_AUDITORIA_EXTERNA` |
| Origen | `-ia-cierre.md` §9.4 (H-17). Contexto de la mesa §4.5 y §11. U-33 (orden nuevo de la demo) |
| Autor | Carpintero-F (subagente Claude), dueño único de Maven, Flutter, Docker y los puertos 8080/8090 durante esta etapa |
| Fecha | 2026-11-27, 15:00–15:20 (America/Caracas) |
| Commit/push | Ninguno (U-29). HEAD `6a2a7c9`. Todo el árbol está sin confirmar |

> **Auditor externo (Codex), si vuelve:** no leas `-h17-auditoria-claude.md` antes de emitir tu veredicto.

No me auto-apruebo. Abajo van los comandos y los resultados reales.

## 1 · Árbol verificado

- **Qué entra:** los 513 archivos de producto que devuelve `git ls-files --cached --others --exclude-standard`, sin contar `docs/auditorías/`. Es decir: los paquetes IA, `-seg-`, `-concil-` (V12), `-sql-`, `-kpis-`, `-puntos-`, `-idem-` (U-31 + E-1/U-34) y `-devsecops-` (con M-01 y M-02 de la Ola 3).
- **Huella:** la lista sha256 está en `evidencias/h17/h17-arbol-sha256.txt`. El sha256 de esa lista es `36cf99964599675847c2fd22402d5794c60c31d819e203ae9a3063a69e658777`.
- **Cuándo la tomé:** antes de la suite. Después no cambié ningún archivo de producto; solo `docs/auditorías/`.
- **Migraciones:** `V1__esquemas_y_auditoria.sql` … `V12__liquidacion_cuarentena.sql`, 12 en total.

## 2 · Comando → resultado real

Las evidencias están en `docs/auditorías/2026-11-26-s3-evidencias/h17/`. El resumen del alcance de IA está en `evidencias/ia/verificacion-integrada.txt`.

| # | Comando | Resultado real | Evidencia |
|---|---|---|---|
| 1 | `cd backend && mvnw.cmd -B test` (perfil `test`, PostgreSQL embebido temporal) | **BUILD SUCCESS: 270 ejecutadas, 0 fallos, 0 errores, 1 omitida** (`EvaluacionLlmVivoTest`, que se omite sin `-Dahorra.eval.llm-url`, por diseño). Por clase:<br>- `ArquitecturaTest` 6/6<br>- **OE4** `Oe4ConciliacionIntegracionTest` 1/1<br>- `CumplimientoEIaIntegracionTest` 7/7<br>- `AsistenteHonestidadIntegracionTest` 2/2<br>- `DecisionRecomendacionConcurrenteIntegracionTest` 4/4 (incluye la prueba de H-15)<br>- `ConciliacionHashInvalidoIntegracionTest` 5/5<br>- `PagosTdcIntegracionTest` 9/9 (con E-1/U-34)<br>- `EvaluacionClasificadorTest` 2/2<br>- `PayloadLlmSeudonimizadoTest` 1/1<br>- `EvaluacionGuardrailSalidaTest` 1/1 | `h17-backend-mvnw-test-suite-completa.log.txt` |
| 2 | `cd mocks/simuladores && mvnw.cmd -B test` | **BUILD SUCCESS: 31 ejecutadas, 0 fallos, 0 errores, 0 omitidas** | `h17-simuladores-mvnw-test.log.txt` |
| 3 | `cd mobile/ahorra_mas_app && flutter analyze && flutter test` | **No issues found** / **67 pruebas, All tests passed** | `h17-flutter-analyze.log.txt`, `h17-flutter-test.log.txt` |
| 4 | JAR: `mvnw.cmd -B -q -o clean package -DskipTests` en `backend/`. Para los simuladores, `package` en una **copia limpia** del módulo en el scratchpad (ver §4, nota 1) | Núcleo `810fa01c…`. Simuladores `4d4e184a…` | `h17-jars-sha256.txt` |
| 5 | **E2E estándar:** `bash levantar.sh e2e1 15611` y luego `python scripts/prueba_e2e.py`. Simuladores en 8090; núcleo en 8080 con perfil `local`, BD embebida **nueva** en `<scratchpad>/h17/run/e2e1/pgdata` (puerto 15611), `AHORRA_ALMACEN_DIR` en el scratchpad y el directorio de trabajo en el scratchpad | Flyway: `Current version of schema "public": << Empty Schema >>`, luego V1 → … → V12, y `Successfully applied 12 migrations to schema "public", now at version v12`. Prueba: **35/35 `[OK ]`, "TODO OK"**:<br>- idempotencia (200, el mismo pago);<br>- U-31 (400 `IDEMPOTENCY_KEY_INVALIDA` sin pago nuevo);<br>- timeout ⇒ consulta;<br>- `,77` ⇒ reverso;<br>- conciliación **"3 conciliados · 0 diferencias · procesado"**;<br>- cadena de auditoría íntegra.<br>Log del núcleo: 0 líneas `ERROR` y 0 apariciones de `4111` | `h17-e2e-prueba_e2e.log.txt`, `h17-nucleo-e2e1-extracto.log.txt` |
| 6 | **Arnés de IA con el LLM simulado del árbol final arriba:** `mvnw.cmd -B -o test -Dtest=EvaluacionLlmVivoTest,EvaluacionGuardrailSalidaTest -Dahorra.eval.llm-url=http://localhost:8090` | 2/2, BUILD SUCCESS | `h17-ia-arnes-llm-url.log.txt` |
| 7 | **Comparación byte a byte** (`cmp`) de las 15 salidas del arnés contra `evidencias/ia/`. Fuentes: la suite (#1), los simuladores (#2) y la corrida #6 | **15/15 IGUALES** (tabla §3). Dataset `515b20ee10080b238008d0dea7cd2adc5d23c7718b22c8ca52a58bb5f4b726a3`; generador `sha256FuenteGenerador` `754549e0…` dentro de `clasificador.json`, igual al de la evidencia | `h17-ia-comparacion-byte-a-byte.txt` |
| 8 | `grep -rnE "double\|float\|100\.0" backend/src/main/java/ve/impulsatech/ahorramas/perfilia` | **Sin resultados** (rc=1). Fuera de `perfilia`, solo aparece `ServicioConsolidado.java:134-135`, el INFO ya declarado en R8 (`-devsecops-cierre.md` §11.1) | — |
| 9 | Control negativo DAST de la Ola 3, con el núcleo de #5 arriba | Ver `-devsecops-cambios.md` "Ola 3 (local)" O3.4 (copia forzada: exit 1; original: exit 0) | `devsecops/ola3/controles-negativos/control-negativo-dast.txt` |
| 10 | **E2E con el ORDEN NUEVO de la demo (U-33):** `bash levantar.sh e2e2-orden-u33 15612` (otra BD **nueva**, V1…V12 aplicadas) y luego `python h17-e2e_orden_u33.py`. Es `prueba_e2e.py` más un paso final que lee el estado de cada pago después de "Avanzar 1 día". Los pagos se hacen **antes** del avance | **38/38 `[OK ]`, "TODO OK"**. El avance concilia el día 2026-11-27 con "3 conciliados · 0 diferencias · procesado". **Estado final de los pagos:**<br>- pago 1 (Bs 15.000,00): **CONCILIADO**<br>- pago 2 (`,51`): RECHAZADO (fondos, sin comisión)<br>- pago 3 (`,13` timeout): **CONCILIADO**<br>- pago 4 (`,77`): RECHAZADO (captura rechazada ⇒ reverso)<br>Ningún pago quedó REVERSADO ni CON_DIFERENCIA | `h17-e2e-orden-u33.log.txt`, `h17-nucleo-e2e2-orden-u33-extracto.log.txt` |
| 11 | **Contraste con el orden viejo (AC-08):** sobre la **misma** BD de #10, que ya tiene el reloj demo un día adelante, vuelvo a correr el script: los pagos ocurren **después** de un avance | **5 FALLA(S), como se esperaba.** El segundo avance concilia el día 2026-11-28 con **"0 conciliados · 2 diferencias · con_diferencias"**. Pagos 5 (Bs 15.000,00) y 7 (`,13`): **REVERSADO**; pagos 6 y 8: RECHAZADO. **Confirma AC-08 y la razón de U-33.**<br>Además falló *"la nómina disparó el aporte automático"*. Ver §4, nota 3 | `h17-e2e-contraste-orden-viejo.log.txt` |
| 12 | Apagado (`h17-apagar.sh.txt`) | En las dos corridas, los procesos java se detuvieron y el PostgreSQL embebido sobrevivió al kill. Lo detuve con `pg_ctl stop -D <scratchpad>/…/pgdata -m fast` ("servidor detenido"). Al final: **ningún java ni postgres vivo** y ninguna escucha en 8080/8090 (`netstat`) | — |
| 13 | `backend/data/`, antes y después de las tres etapas | Listado de **1 238 archivos** con mtime y tamaño, **idéntico** (`cmp`). Nunca arranqué nada con el directorio de trabajo en `backend/` ni sobre `backend/data` | — |

## 3 · sha256 de lo comparado byte a byte (IA)

| Archivo | Resultado | sha256 (salida regenerada = evidencia) |
|---|---|---|
| `clasificador.json` | IGUAL | `98b77f2103b0611344791bdb5712fdd28472bcd77c3e9e01102081a6ca2688d8` |
| `clasificador.md` | IGUAL | `8ba660c29b32bc29c63fd21f0748a8396016e7f540e5a8ab0c05701fd438f3d0` |
| `dataset.csv` | IGUAL | `515b20ee10080b238008d0dea7cd2adc5d23c7718b22c8ca52a58bb5f4b726a3` |
| `dataset.sha256` | IGUAL | `8c9d2b84232127250e4ca45823211f56b549ff7208d8f826e3a47ac84be958ff` |
| `payload-llm.json` | IGUAL | `fc5ab5d91e9c44dd6b3608fa07577b67bd124c08046a962d1a5b9685c587262a` |
| `roc-ordinal-dinamico.csv` | IGUAL | `44aaa99a2ddd107a142d300611076905e1a7a3ff611e8d81e33e16e421a726dc` |
| `roc-ordinal-ge-moderado.csv` | IGUAL | `cd13e1d80770e453d454306a80ce714fdcba2a748fc0f5a47e3a833da964347e` |
| `roc-ovr-conservador.csv` | IGUAL | `ced54f1c5c8d90ea21b6f08c92e27c2fe9a899671c03e82d8d0d7c354f47781a` |
| `roc-ovr-dinamico.csv` | IGUAL | `44aaa99a2ddd107a142d300611076905e1a7a3ff611e8d81e33e16e421a726dc` |
| `roc-ovr-moderado.csv` | IGUAL | `334141ac62e15187e5b162a390127c89712a99f35ce70e2fade3884883f123ce` |
| `sesgos.csv` | IGUAL | `51629558aec6bb67103c1d3d2727fd263cf950d2ba2e9a3989fac8e2460e5dc4` |
| `guardia-pii.json` (simuladores) | IGUAL | `c5b962bdfb36b7244f1d8b461b4e45c169c21d8d301d69f09aa9b84be7a9d689` |
| `llm.json` | IGUAL | `c68545553d2ae0b1a0911e5353b0397bc383c75db6622172cfcc6abe1e84a535` |
| `guardrail-salida.json` | IGUAL | `3b1be95d3117ab8efe5815e49cf985a1f2b4a77e49770e5bc2a3184edd2628df` |
| `muestra-revision-humana.csv` | IGUAL | `4f3c799a2685ec8f176073f1442203f8946d26c5a3858ee85a0de36f18d4baee` |

`roc-ordinal-dinamico.csv` y `roc-ovr-dinamico.csv` tienen el mismo hash. Ya pasaba en la evidencia original: para la clase extrema, el orden ordinal y el uno-contra-resto coinciden.

Sin la URL del LLM, la suite produce otro `guardrail-salida.json`, solo con la parte de respaldo y por diseño. Por eso la versión comparada es la de la corrida #6, que usa la URL igual que la evidencia.

**Las cifras de la model card y del informe de IA siguen intactas.**

## 4 · Notas, desvíos y lo NO EJECUTADO

1. **`clean` de los simuladores en el repo:**
   - **Qué pasó:** `mvnw.cmd clean` falló dos veces con `Failed to delete …\mocks\simuladores\target\classes\…\bcv`. La carpeta estaba vacía, pero algún proceso de Windows ajeno al ciclo la tenía abierta. No hay java vivo, y no maté nada.
   - **Cómo lo resolví:** el JAR de los simuladores se construyó con `package` sobre una **copia limpia** del módulo (`tar` sin `target`) en el scratchpad.
   - **Estado del `target/` del repo:** el clean fallido lo dejó a medias. Lo restauré con `mvnw.cmd -o package -DskipTests` (rc=0).
   - **Por qué no afecta:** la suite de los simuladores (#2) corrió **antes** de ese intento de clean, sobre el árbol del repo.
2. **"Árbol final" con salvedad:** es el árbol al momento de esta verificación. Si después de esta etapa entra un cambio de producto (por ejemplo, R10 en el `README.md`, o una propuesta de la Ola 3 como 10098 → FAIL), la huella de §1 deja de valer. Hay que volver a correr #1–#7 sobre lo que cambie.
3. **Hallazgo nuevo (para la mesa, sin corregir; INFO a mi juicio):**
   - **Qué observé:** en el contraste #11, además de los reversos de AC-08, falló el paso *"la nómina disparó el aporte automático (evento → regla)"*, que pasa en las corridas con BD nueva (#5 y #10).
   - **Hipótesis, no verificada en código:** es la misma causa raíz que AC-08. El simulador usa el reloj real y el núcleo, el reloj demo adelantado, así que la nómina que se inyecta **después** de "Avanzar 1 día" no dispara la regla.
   - **Impacto:** con el orden de U-33 (nómina y pago antes del avance) no ocurre. Pero cualquier acción de la demo que se haga **después** de avanzar el día puede fallar.
   - **Propuesta:** sumarlo a la nota de AC-08/U-33 en R8 y al aviso al equipo para el guion.
4. **NO EJECUTADO:**
   - **GitHub Actions**: el push lo hace el usuario (U-29).
   - **El job `evaluacion-ia` de CI**: mismo motivo. Su equivalente local es #6 y #7.
   - **La re-ejecución independiente de Auditor-Claude**: pendiente. La lanza la mesa.
5. **Sin cambios de producción en esta etapa.** Las únicas modificaciones de la sesión del Carpintero-F son:
   - **Etapa 1:** pruebas, más el comentario de `fake_api.dart` (`-idem-cambios.md` "Ronda 2").
   - **Etapa 2:** M-01 (prueba) y M-02 (script local), en `-devsecops-cambios.md` "Ola 3 (local)".

## 5 · Cómo reproducir

```bash
cd backend && mvnw.cmd -B test
cd mocks/simuladores && mvnw.cmd -B test
cd mobile/ahorra_mas_app && flutter analyze && flutter test
# E2E con BD nueva: copiar los JAR al scratchpad y usar evidencias/h17/h17-levantar.sh.txt y h17-apagar.sh.txt (renombrar a .sh)
bash levantar.sh <corrida-nueva> <puerto-pg> && python scripts/prueba_e2e.py && bash apagar.sh <corrida-nueva>
# Orden U-33: h17-e2e_orden_u33.py.txt (renombrar a .py) contra una BD nueva
# IA: con los simuladores en 8090
cd backend && mvnw.cmd -B -o test -Dtest=EvaluacionLlmVivoTest,EvaluacionGuardrailSalidaTest -Dahorra.eval.llm-url=http://localhost:8090
cmp backend/target/evaluacion-ia/<archivo> docs/auditorías/2026-11-26-s3-evidencias/ia/<archivo>
```
Nunca hay que arrancar con el directorio de trabajo en `backend/` en perfil `local`, porque usaría `backend/data/`.

## 6 · Huella final (M-03, H17-C2)

Lo agregó el Carpintero-E (documentación) el 2026-11-27, después de cerrar R10 y la revisión del Líder. No se re-corrieron suites:
solo cambiaron documentos (M-03).

- **Método:** el mismo de §1. La lista de 513 rutas es **idéntica** a la de `h17-arbol-sha256.txt`; la de
  `git ls-files --cached --others --exclude-standard` sin `docs/auditorías/` da las mismas 513 rutas (las 6 de `Documentos/`
  con acentos solo difieren en cómo Git cita el nombre). Cada archivo se pasó por `sha256sum -b`, en el mismo orden.
- **Archivos:** `h17-arbol-sha256.txt` se conserva tal cual (sha256 `36cf9996…8777`). La huella nueva es
  `evidencias/h17/h17-arbol-sha256-final.txt` (sha256 `4e34b5245b0e809f1418ff4f68209f36e0e83b0876f3a250365bd55b0b213de3`).
- **`sha256sum -c h17-arbol-sha256.txt` sobre el árbol actual:** **509/513 OK**. Fallan solo 4 archivos, todos documentos:

| Archivo | Por qué cambió |
|---|---|
| `README.md` | **R10:** cifras de H-17, demo reordenada (U-33), seguridad de la configuración y la carpeta `docs/auditorías/`. **Revisión del Líder:** secciones de evaluación de IA y de CI/DevSecOps, y la nota de reproducción de H-17 |
| `docs/arquitectura.md` | **R10:** R-02, R-06, R-19, R-23, el evento `ArchivoLiquidacionRechazado`, el mapa V1…V12 y las limitaciones U-19/U-24. **Revisión del Líder:** la fila API Gateway (sin rate limiting, perfil `tls`), F3 (bloqueo de PIN eludible, R-A), las filas de pruebas de §7 y las limitaciones R-A, R-C, R-D, rate limiting y detector |
| `docs/contrato-api.md` | **R10:** reordenar la viñeta del 409 (H-16). **Revisión del Líder:** nota de que el bloqueo de 3 PIN es eludible (R-A) |
| `docs/contrato-simuladores.md` | **R10:** la regla del detector con ventanas ancladas a un grupo de 4 (adenda R4.8) |

- **Comprobación restringida** a todo lo que no es documentación: las 499 rutas que no son `README.md`, `docs/*.md` ni
  `Documentos/` (código, pruebas, migraciones, configuración, scripts, workflows, reglas y archivos de la app).
  `sha256sum -c` da **499/499 OK**. Los 10 archivos de `Documentos/` también dan OK: no se tocaron.
- **Conclusión:** el delta respecto del árbol verificado en H-17 son **4 documentos y cero archivos de producto**. Las cifras
  de §2 siguen describiendo el código entregado. Los documentos de `docs/auditorías/` (los R8, R9, R11 y este) no forman parte
  de la lista, por el mismo criterio de §1.

### 6.1 · Huella de cierre (DOC-04)

La huella `h17-arbol-sha256-final.txt` dejó de describir el árbol porque después cambiaron otra vez documentos (DOC-04 de
Auditor-Claude; H-01 de `2026-11-26-s3-h17-auditoria-codex.md`). La regeneré como último paso, después de todas las ediciones
de documentos:

- **Huella de cierre (DOC-04, regenerada por el Carpintero-E como último paso, 2026-11-27):**
  `evidencias/h17/h17-arbol-sha256-cierre.txt`, sha256 **`19f740e75031fbdc025a10494ac700c088fe3588cc3d1f8fa17bc531431a0ab0`**.
  Mismo método y misma lista que `h17-arbol-sha256.txt`: 513 rutas en el mismo orden, `sha256sum -b`. `git ls-files --cached
  --others --exclude-standard` sin `docs/auditorías/` sigue dando 513 rutas.
  - `sha256sum -c h17-arbol-sha256.txt` sobre el árbol de cierre: **509/513 OK**. Difieren solo `README.md`, `docs/arquitectura.md`,
    `docs/contrato-api.md` y `docs/contrato-simuladores.md` (R10, revisión del Líder y correcciones DOC-01…DOC-09).
  - Comprobación restringida a las 499 rutas que no son documentación (código, pruebas, migraciones, configuración, scripts y
    workflows): **499/499 OK**. Los archivos de `Documentos/` también coinciden.
  - `h17-arbol-sha256.txt` (`36cf9996…8777`) y `h17-arbol-sha256-final.txt` (`4e34b524…13de3`) se conservan sin cambios como historial.
