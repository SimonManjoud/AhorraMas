# 2026-11-27-ci · Cambios del Carpintero (fallo de GitHub Actions en `s3-entrega`, commit b36bd99)

> Auditor externo (Codex): no leas auditoria-claude.md antes de emitir tu veredicto.

**Estado:** ronda 4 (Fase E, mínima: H-05 de Codex) entregada → `EN_DOBLE_AUDITORIA` (ronda 4, pendiente). Las rondas 1 y 2
terminaron `OBSERVADO` (`2026-11-27-ci-cierre.md`); la ronda 3 la rechazó Codex por H-05 (`-auditoria-codex.md`, "Ronda 3") y el
usuario decidió corregirlo. La ronda 2 está en el §8, la ronda 3 en el §9 y la ronda 4 en el §10. El Carpintero no se auto-aprueba.
**Copia de trabajo:** `C:\dev\Fintech-s3fix` (git worktree, rama `s3-entrega`). Sin commit ni push (CI-02).
**Decisiones de la mesa:** `2026-11-27-ci-decisiones.md` (CI-01: se autoriza tocar backend y CI).

## 1. Contexto leído (Paso 0)

- `C:\dev\Fintech\CLAUDE.md` (§4, §7, §8) y `C:\dev\Fintech\AGENTS.md` (no existen en el worktree: están en `.gitignore`).
- `README.md`, `PRODUCT.md`, `DESIGN.md`, `docs/arquitectura.md` (R-02, R-10 y R-23; tabla de pruebas, línea 193),
  `docs/contrato-api.md` y `docs/contrato-simuladores.md`: busqué menciones a PAN, outbox y barrido. Ninguno describe el
  detector propio del barrido, así que no hubo que tocar contratos ni docs.
- Logs reales: `2026-11-27-ci-evidencias/ci-failed.log` y `devsecops-failed.log`.
- Código: `SinPanIntegracionTest`, `soporte/PruebaIntegracion`, `soporte/SistemasExternosFalsos`,
  `pagos/dominio/DetectorPan` y `DetectorPanTest`, los eventos `*/api/Eventos*` (`EventosIdentidad`, `EventosConsolidacion`,
  `EventosPagos`, `EventosCofre`, `EventosPuntos`), `compartido/infraestructura/RelojAjustable`, `src/test/resources/application-test.yml`,
  `pom.xml` (surefire), `.github/workflows/devsecops.yml`, `.github/workflows/ci.yml` y `scripts/devsecops_local.sh`.

## 2. Problema 1: causa raíz (núcleo, 270 pruebas, 6 fallas en `SinPanIntegracionTest`)

### 2.1 No era el orden de las clases: era la precisión del reloj en Linux

| Paso | Evidencia |
|---|---|
| Orden de CI reproducido **en Windows** (las 4 clases de integración que corren antes en CI y luego `SinPanIntegracionTest`) | 37/37 verdes: `windows-orden-ci-antes.txt` |
| `SinPanIntegracionTest` **SOLA** en Linux (contenedor `eclipse-temurin:21-jdk`, uid 1000, `TZ=America/Caracas`), sin ninguna clase antes | falla (`unaReferenciaDelSuiche…:589`): `linux-repro-antes.txt` |
| Suite completa del commit b36bd99 en Linux, con el **orden exacto de CI** (37 clases, forzado con un `ClassOrderer` temporal) | `Tests run: 270, Failures: 6, Errors: 0, Skipped: 1`: **las mismas 6 pruebas que en CI** (`linux-orden-ci-ANTES.txt`) |

Así que lo que decide el fallo es el sistema operativo, no las clases que corren antes. Las demás clases solo suben la probabilidad,
porque dejan más eventos en el outbox compartido.

### 2.2 Evento, valor y por qué el detector lo marcó

Un diagnóstico temporal (`ZzzDiagnosticoTemporalTest`, ya borrado) pasó el detector propio del barrido por cada fila de
`public.event_publication`. En Linux marcó esto:

```
EventosIdentidad$UsuarioRegistrado | OyentesPuntos.alRegistrarUsuario :: {"idUsuario":7,"fechaHora":"2026-11-27T20:11:24.844030144-04:00"}
```

- **Clase y evento:** no hay una clase culpable. Lo produce cualquier prueba que registre un usuario (`PruebaIntegracion.registrar()`).
  Ocurre con todo evento que lleve un `OffsetDateTime`: `UsuarioRegistrado.fechaHora`, `MovimientoRegistrado.fechaHora` y
  `PagoSolicitado.fechaHora`. Jackson escribe esa fecha-hora en ISO-8601 con toda la fracción.
- **Precisión del reloj:** `OffsetDateTime.now()` da 9 dígitos de fracción en Linux y 7 en Windows (medido, ver `linux-repro-antes.txt`):
  - Linux: `…50.910971864-04:00`
  - Windows: `…51.488032900-04:00` (Jackson quita los ceros del final y quedan 7 dígitos)
- **Detector propio de la prueba (`tieneFormaDePan`):** el punto y el guion son separadores que no cortan el tramo, y cualquier ventana
  de 13 a 19 dígitos puede cruzarlos. Entonces:
  - `24.844030144-04` (segundos, fracción, desfase de Caracas) forma un tramo de 2+9+2 = **13 dígitos**: `2484403014404`.
  - Ese número pasa Luhn (verificado con Python y en las pruebas nuevas).
  - Con cualquier fracción de 9 dígitos que no termine en 0, la probabilidad es de 1 en 10 por cada fecha-hora. Con decenas de eventos
    en el outbox, el fallo en Linux es casi seguro.
  - En Windows el tramo llega como máximo a 2+7+2 = 11 dígitos, y por eso nunca falló en local.
- **Detector de producción (`DetectorPan`):** no marca ese valor. Una ventana que cruza separadores tiene que empezar en un grupo de
  exactamente 4 dígitos, y aquí los grupos son de 2, 9 y 2. Además, en producción nunca se aplica a fechas-hora ni al outbox.
  Lo deja fijado la nueva prueba `DetectorPanTest.noConfundeUnaFechaHoraIsoEnNanosegundosDelOutboxConUnPan`.

### 2.3 Clasificación: **(b) FALSO POSITIVO** del detector del barrido sobre un dato legítimo (una fecha-hora)

- **No es (a):** ningún evento lleva un PAN ni un dato derivado de una tarjeta. El valor es la hora de registro del usuario, que el
  contrato del evento ya exponía. No se tocó código de producción, contratos ni migraciones.
- **No es (c):** el valor no viene de datos de prueba con forma de PAN. Aparece aunque no haya ninguna trampa activa.

## 3. Qué cambié y por qué

### 3.1 `backend/src/test/java/ve/impulsatech/ahorramas/SinPanIntegracionTest.java`

1. **Exclusión exacta de fechas-hora ISO-8601 con zona en el detector propio** (`largoFechaHoraIso` y `sinFechasHoraIso`, recorriendo
   carácter a carácter y sin expresiones regulares, igual que el resto del detector).
   - Solo se enmascara la forma `AAAA-MM-DDTHH:MM:SS[.f{1..9}](Z|±HH:MM)` con mes 01-12, día 01-31, hora 00-23, minuto 00-59,
     segundo 00-60 y zona ±00..18:00..59.
   - La fecha-hora debe estar delimitada por caracteres que no sean letras ni dígitos. Es la misma política que ya existía para
     UUID y hashes: excluir solo formas exactas.
   - Se sigue marcando:
     - una fracción de más de 9 dígitos;
     - un campo fuera de rango (mes 13);
     - una fecha-hora pegada a letras o dígitos;
     - cualquier PAN junto a la fecha-hora.
   - Por qué no otras salidas:
     - quitar `.` o `-` de los separadores debilitaría R-02, porque los formatos `4111-1111-…` y `4111.1111.…` dejarían de verse;
     - truncar el reloj de producción cambiaría el comportamiento del producto para tapar un problema de la prueba.
2. **Resistencia al orden sin quedar ciega.** El barrido ahora devuelve `Hallazgo(columna, valor)` en vez de solo la columna.
   - Los controles positivos revertidos y la prueba E-17 comparan **contra el estado previo y por valor** (`nuevos(después, antes)`):
     - `elBarridoDetectaUnPanEnUnaColumnaInocua`
     - `elBarridoDetectaUnPanAmexEnElJsonDelOutbox`
     - `elBarridoDetectaLosFormatosNuevosEnUnaColumnaInocua`
     - `elBarridoDetectaUnPanJuntoAOtroGrupoEnUnaColumnaInocuaYEnElOutbox`
     - `unaReferenciaDelSuicheConFormaDePanNoLlegaAlHistorialNiALaAuditoria`
   - Con esto un valor que ya existía no esconde uno nuevo en la misma columna, y un valor ajeno a la prueba no la hace fallar.
   - "Revertido" se verifica además en la **fila exacta** que se tocó: el `serialized_event` vuelve a su valor original, por `id`.
   - E-17 ahora exige que lo único nuevo sea `Hallazgo("pagos.pago_tdc.referencia_suiche", "4111 1111 1111 1111")`.
   - **Lo que sigue siendo global:** los tres barridos dedicados (`ningunValorGuardadoTieneFormaDePan`,
     `cadaFormatoNuevoQueMandeElEmisor…` y `unaRespuestaDeBeneficiarioInvalida…`) siguen exigiendo **cero** valores con forma de PAN
     en TODA la BD compartida, incluido todo el outbox. Si otra clase dejara un PAN, sería una fuga real de R-02 y debe fallar.
   - **Diagnóstico mejorado:** `Hallazgo.toString()` (lo que AssertJ imprime al fallar) muestra la columna y el valor con los dígitos
     enmascarados (`#`). El reporte de CI ahora dice qué disparó el barrido sin escribir un número de tarjeta en el log.
     Antes solo decía la columna.
3. **Prueba de regresión con el valor exacto:** `elDetectorDeLaPruebaNoConfundeUnaFechaHoraIsoEnNanosegundosConUnPan`.
   - Verifica que el tramo `2484403014404` pasa Luhn y que `24.844030144-04` suelto se sigue marcando.
   - Verifica que el JSON exacto del evento ya no se marca.
   - Controles positivos que deben seguir marcándose:
     - un PAN junto a la fecha-hora;
     - un PAN pegado por un guion;
     - una "fracción" de 16 dígitos;
     - un mes 13.

### 3.2 `backend/src/test/java/ve/impulsatech/ahorramas/pagos/dominio/DetectorPanTest.java`

- Prueba nueva `noConfundeUnaFechaHoraIsoEnNanosegundosDelOutboxConUnPan`: el detector de **producción** no marca el valor exacto
  y sí marca un PAN junto a él. `DetectorPan` no cambió.

### 3.3 Problema 2: `.github/workflows/devsecops.yml`, job DAST

- **Causa:** el paso "ZAP baseline del backoffice" corría `chmod -R a+rwx "$SALIDA"`.
  - Para entonces `$SALIDA` ya tenía `trivy-imagen-{nucleo,simuladores}.json`, de dueño root porque los crea el contenedor de Trivy.
  - El usuario del runner no puede cambiar sus permisos, y `bash -e` abortaba antes de ZAP.
- **Arreglo mínimo:** el chmod recursivo se limita a `"$SALIDA/zap"`, que es lo único que monta ZAP (uid 1000).
  `scripts/devsecops_local.sh:309` ya lo hacía así, y por eso en local funcionaba.
- **Mismo patrón, latente:** el primer paso del job ("Levantar …") corría `chmod -R a+rwx "$SALIDA"`. Hoy no falla porque corre antes
  de Trivy, pero se rompería si se reordenan los pasos. Cambió a `chmod a+rwx "$SALIDA" "$SALIDA/zap"` (sin `-R`).
- **Revisado, sin cambios:**
  - jobs SAST, secretos y SCA: usan `chmod a+rwx "$SALIDA"` **sin** `-R` sobre un directorio del runner;
  - `ci.yml`: solo `chmod +x mvnw`;
  - paso DAST autenticado (`dast_api.py`): corre en el host como runner y escribe en `zap/`;
  - "Ningún reporte contiene la clave": `rm -f` en un directorio del runner;
  - `scripts/devsecops_local.sh`: ya correcto.
- No cambié imágenes, versiones ni reglas de ZAP.

## 4. Archivos

| Archivo | Cambio |
|---|---|
| `backend/src/test/java/ve/impulsatech/ahorramas/SinPanIntegracionTest.java` | Exclusión exacta de fecha-hora ISO; `Hallazgo` por valor, comparación con el estado previo y diagnóstico enmascarado; prueba de regresión |
| `backend/src/test/java/ve/impulsatech/ahorramas/pagos/dominio/DetectorPanTest.java` | Prueba de regresión del detector de producción |
| `.github/workflows/devsecops.yml` | chmod del job DAST limitado (2 pasos) |
| `docs/auditorías/2026-11-27-ci-cambios.md` | Este documento |
| `docs/auditorías/2026-11-27-ci-evidencias/*.txt` | Evidencias (sección 5) |

Sin cambios en código de producción, contratos, migraciones, simuladores ni la app. Los archivos temporales `ZzzDiagnosticoTemporalTest.java`
y `OrdenCiTemporal.java` se crearon solo para el diagnóstico y ya se borraron.

## 5. Verificación ejecutada (resultados reales)

| # | Corrida | Resultado | Evidencia |
|---|---|---|---|
| 1 | ANTES · Windows · orden de CI (4 clases de integración previas + SinPan) | 37 pruebas, 0 fallas (no reproduce) | `windows-orden-ci-antes.txt` |
| 2 | ANTES · Linux · `SinPanIntegracionTest` sola + diagnóstico | 16 pruebas, 1 falla; valor marcado identificado | `linux-repro-antes.txt` |
| 3 | ANTES · Linux · suite completa b36bd99 en el **orden de CI** | **270 pruebas, 6 fallas, 1 omitida**: idéntico a CI | `linux-orden-ci-ANTES.txt` |
| 4 | DESPUÉS · Linux · `SinPanIntegracionTest` + `DetectorPanTest` | 26 pruebas, 0 fallas | (consola) |
| 5 | DESPUÉS · Windows · `mvnw -B verify` completo | **272 pruebas, 0 fallas, 1 omitida, BUILD SUCCESS** | `windows-verify-DESPUES.txt` |
| 6 | DESPUÉS · Linux · `mvnw -B verify` en el **orden de CI** | **272 pruebas, 0 fallas, 1 omitida, BUILD SUCCESS** | `linux-orden-ci-DESPUES.txt` |
| 7 | DESPUÉS · Linux · `test -Dsurefire.runOrder=reversealphabetical` | **272 pruebas, 0 fallas, 1 omitida, BUILD SUCCESS** | `linux-reverso-DESPUES.txt` |
| 8 | DESPUÉS · Windows · `test -Dsurefire.runOrder=reversealphabetical` | **272 pruebas, 0 fallas, 1 omitida, BUILD SUCCESS** | `windows-reverso-DESPUES.txt` |
| 9 | chmod: paso original y corregido como uid 1001 con reportes de dueño root (contenedor) | original: `rc=1`, no llega a ZAP; corregido: `rc=0`, llega a ZAP | `devsecops-chmod-repro.txt` |
| 10 | YAML: `yaml.safe_load` (PyYAML 6.0.3) de `devsecops.yml` y `ci.yml` | OK (jobs `sast, secretos, sca, dast` / `nucleo, simuladores, app, evaluacion-ia, entrega`) | (consola) |
| 11 | `actionlint` v1.7.12 (imagen local) sobre `devsecops.yml` y `ci.yml` | rc=0, sin hallazgos (también rc=0 antes del cambio) | (consola) |

- 272 = 270 + las 2 pruebas nuevas de regresión.
- La omitida es `EvaluacionLlmVivoTest`, igual que en CI.
- Las pruebas usan puerto 0 (`RANDOM_PORT`, `base-datos-embebida.puerto: 0`), no 8080 ni 8090.
- En el contenedor, el mensaje del chmod fue `cannot access … Permission denied` y en CI fue `changing permissions … Operation not permitted`.
  Es el mismo efecto (chmod falla y `bash -e` aborta). El texto difiere por el entorno de Docker Desktop.

**NO EJECUTADO**

- `mocks/simuladores ./mvnw -B verify`: no toqué nada que los afecte.
- `flutter analyze/test`: la app no se tocó (en CI estaba verde).
- `python scripts/prueba_e2e.py`, y ZAP y el workflow `devsecops` reales: necesitan los servicios levantados o GitHub Actions.
  La confirmación final es la próxima corrida de Actions tras el push del usuario.

## 6. Riesgos conocidos

- **Alcance de la exclusión** (reescrito en la ronda 3; las máscaras de fecha-hora por forma de las rondas 1 y 2 ya no existen, ver
  §9): la máscara de la ronda 1 ocultaba un PAN unido a la fecha-hora por un separador (C-01) y la de la ronda 2, que miraba una
  comilla a cada lado, se dejaba engañar por una comilla escapada, una clave o comillas literales (C-10). Desde la ronda 3 el detector
  general no excluye ninguna fecha, igual que en b36bd99. En el outbox se excluye solo, por TIPO, el valor ISO con zona de los campos
  `OffsetDateTime` tipados `fechaHora` de `UsuarioRegistrado`, `MovimientoRegistrado` y `PagoSolicitado`, a profundidad 1 del JSON
  decodificado y según el `event_type`. **Residual (C-15, precisado en la ronda 4 por H-07):** ese valor no se barre. El límite de
  13 dígitos es el de la **serialización canónica** que escribe el outbox para los records actuales: con año de 4 dígitos, la ventana
  `SS|fracción de 9|HH` con desfase negativo; con año extendido (`+411111111-11-19T00:00:00-04:00`), el tramo `AAAAAAAAA|MM|DD`. El
  filtro de la prueba acepta además formas no canónicas que el serializador nunca escribe (año de 10 dígitos con cero inicial: 14
  dígitos), fijadas en `elResidualTemporalDelOutboxSeLimitaALaSerializacionCanonica`. `MovimientoRegistrado.fechaHora` la elige el
  banco (`MovimientoExterno.fechaHora`). Ningún PAN de 15 a 19 dígitos cabe en una serialización canónica.
- **Fecha-hora sin zona:** no se excluye en ningún lado. Su tramo más largo es de 11 dígitos.
- **Barridos globales:** siguen dependiendo de que **ninguna** clase anterior deje un valor con forma de PAN. Es intencional (sección 3.1.2).
  Un fallo futuro ya muestra el valor enmascarado.
- **Concurrencia del outbox:** entre `antes` y `después` los oyentes asíncronos pueden crear filas. Solo afectan si tienen forma de PAN,
  y eso sería un hallazgo real.

## 7. Cómo reproducir

```bash
# Linux (como CI). Docker; el usuario no root es necesario para PostgreSQL embebido
docker run --rm --user 1000:1000 -e HOME=/tmp/h -e TZ=America/Caracas -v "<worktree>/backend:/src:ro" eclipse-temurin:21-jdk \
  bash -c 'mkdir -p /tmp/h /tmp/b && cd /tmp/b && cp -r /src/pom.xml /src/mvnw /src/.mvn /src/src . && sed -i "s/\r$//" mvnw .mvn/wrapper/* \
           && ./mvnw -B verify'
# Windows
cd backend && mvnw.cmd -B verify
cd backend && mvnw.cmd -B test -Dsurefire.runOrder=reversealphabetical
```

- Para forzar el orden exacto de CI agregué temporalmente un `ClassOrderer`. Leía la lista de clases (en el orden de las líneas
  `Running …` de `ci-failed.log`) desde `-Dorden.ci=` y se activaba con `-Djunit.jupiter.testclass.order.default=…`. Lo borré antes
  de entregar.
- Sin el arreglo, el fallo en Linux es casi seguro con la suite completa y probabilístico con `SinPanIntegracionTest` sola
  (corregido en la ronda 2, C-06: en la corrida E4 de Auditor-Claude la clase sola pasó 15/15). Lo provoca la fracción de 9 dígitos
  del reloj: 8,8 % de falsos positivos por fecha-hora, según la sonda E7 de Auditor-Claude.

---

## 8. Ronda 2 (Fase E)

> Auditor externo (Codex): no leas auditoria-claude.md antes de emitir tu veredicto.

**Insumo:** `2026-11-27-ci-cierre.md` §5 (veredicto OBSERVADO). Se hizo **exactamente** E-1…E-4, nada más.
**Contexto releído:** `C:\dev\Fintech\CLAUDE.md` (§4, §7, §8) y `C:\dev\Fintech\AGENTS.md`; `docs/arquitectura.md` (R-02 en `:131`, tabla
de pruebas en `:193-194`); `-decisiones.md`, este archivo, `-auditoria-claude.md`, `-auditoria-codex.md` y `-cierre.md`; el código real de
`SinPanIntegracionTest.java`; el esquema del outbox de Spring Modulith 2.1.2 (`serialized_event TEXT`: el texto barrido es el inyectado,
byte a byte); y `ci.yml` y `devsecops.yml` (los dos corren en cada push).
**Sin tocar** (como pide el cierre): código de producción (conciliación, backoffice, identidad y cualquier otro), `DetectorPan`,
`DetectorPanTest`, `SEPARADORES` y el workflow. La ruta C-02 (Codex H-02) queda para el paquete `2026-11-27-r02-texto-externo`.

### 8.1 E-1 · C-01 (ALTO): la máscara de fecha-hora solo vale para un valor JSON completo

Archivo: `backend/src/test/java/ve/impulsatech/ahorramas/SinPanIntegracionTest.java`.

- **Bordes** de `largoFechaHoraIso`:
  - inicial (`:162`): `i == 0 || s.charAt(i - 1) != '"'` → 0;
  - final (`:194`): enmascara solo si `s.charAt(j) == '"'`.

  Antes (ronda 1) bastaba un vecino no alfanumérico, y un separador del barrido lo es.
- **Javadoc** (`:150-158`): por qué la comilla y el residual real. Solo se oculta el contenido de una cadena JSON que es **entera** una
  fecha-hora ISO con zona y campos en rango; su tramo más largo es SS|fracción|HH (13 dígitos de estructura fija), así que no puede
  contener 16 dígitos agrupados ni un PAN unido por separadores. También se ajustó el Javadoc de `tieneFormaDePan` y de `sinFechasHoraIso`.
- **Prueba de regresión** (`elDetectorDeLaPruebaNoConfundeUnaFechaHoraIsoEnNanosegundosConUnPan`, `:679-683`):
  - `isTrue()` para los 5 casos del cierre, en texto plano **y** como `{"nota":"<x>"}`, es decir 10 valores con `allSatisfy`, que reporta
    **cada** elemento que falla:
    1. `4111 1111 1111 1111-11-27T20:11:24Z`
    2. `4111-1111-1111-1111-11-27T20:11:24.844030144-04:00` (el caso de Codex)
    3. `5500.0000.0000.0004-01-01T00:00:00Z`
    4. `2026-11-27T20:11:24-04:41 11 1111 1111 1111` (solapamiento por la derecha)
    5. `registro 2026-11-27T20:11:24.844030144-04:00` (fecha en texto libre: su ventana de 13 dígitos `2484403014404` pasa Luhn, `:672`)
  - Siguen en `isFalse()`:
    - el JSON real del evento `{"idUsuario":7,"fechaHora":"2026-11-27T20:11:24.844030144-04:00"}`;
    - `{"fechaHora":"…844030144Z"}`.
  - Las dos aserciones de `:658-659` de la ronda 1 (fecha-hora suelta) pasaron a la forma entre comillas, para que sigan probando la
    máscara. Sueltas siguen dando falso, pero por otra razón: su tramo tiene 11 dígitos o menos.
- **Control revertido en el outbox** (`elBarridoDetectaUnPanJuntoAOtroGrupoEnUnaColumnaInocuaYEnElOutbox`, `:716-723`): se inyecta
  `{"fechaHora":"4111 1111 1111 1111-11-27T20:11:24Z"}` en la fila del outbox, dentro de una transacción revertida, y se exige el
  `Hallazgo` exacto. Siguen las comprobaciones de "revertido" por `id` y "ningún hallazgo nuevo".
- **Contraprueba** (`contraprueba-E1-r2.txt`): el archivo entregado con los bordes de la ronda 1, en una copia efímera del contenedor
  Linux, generada por un script del scratchpad. El worktree no se tocó.
  - Resultado: `Tests run: 16, Failures: 2`.
  - Fallan los **10/10** casos de la regresión: AssertJ lista los 10.
  - Falla también el control nuevo del outbox (`could not find the following element(s)`).
  - Con el archivo entregado, los dos pasan (§8.5).

### 8.2 E-2 · C-03 (MEDIO): controles por valor exacto y limpieza de E-17 en `finally`

- **Valor exacto.** Cada control positivo exige `nuevos(h, antes).contains(new Hallazgo(col, valorInyectado))`, con el texto exacto
  que escribió el `UPDATE`:

  | Prueba | Línea | Valor |
  |---|---|---|
  | `elBarridoDetectaUnPanEnUnaColumnaInocua` | `:458` | `"Mi visa 4111-1111-1111-1111"` |
  | `elBarridoDetectaUnPanAmexEnElJsonDelOutbox` | `:522` | el JSON inyectado (se conserva además el `containsExactly` de la columna) |
  | `elBarridoDetectaLosFormatosNuevosEnUnaColumnaInocua` | `:539` | `"Mi " + f` |
  | `elBarridoDetectaUnPanJuntoAOtroGrupo…` | `:705` y `:713` | `mixto` y `{"nota":"<mixto>"}` |

  `columnas()` ya solo se usa en `:519-520` (`containsExactly`) y en E-17.
- **E-17 en `finally`** (`unaReferenciaDelSuicheConFormaDePanNoLlegaAlHistorialNiALaAuditoria`):
  - `idPago` pasa a `Long idPago = null` y se asigna justo después del `201` (`:754`), antes de cualquier otra aserción.
  - Un `try` exterior envuelve todo lo que sigue a la creación del pago. Su `finally` (`:775-782`) hace el `UPDATE … 'S7B-LIMPIADA'` si
    `idPago != null` y el `computeIfPresent` del suiche falso, este último siempre.
  - La aserción final "limpio" (`:784`) queda **fuera** del `finally`.
  - Sin cambio funcional en el camino verde.
- **No se hizo** la identidad de fila: no se pidió (cierre §3.3).
- **Contraprueba** (`contraprueba-E2-r2.txt`): un mutante del archivo entregado, solo en la copia del contenedor, con tres cambios:
  1. un fallo forzado (`assertThat(true).isFalse()`) justo antes del `finally` de la limpieza;
  2. orden por nombre de método, para que después de E-17 corran `unaRespuesta…`, con su barrido global de toda la BD, y una prueba
     extra `zzzContrapruebaE2…`;
  3. esa prueba extra, que consulta `pagos.pago_tdc` directamente.

  Resultado: `Tests run: 17, Failures: 1`. Falla **solo** E-17 (el fallo forzado) y la consulta da
  `CONTRAPRUEBA-E2 pago_tdc con la referencia PAN = 0 ; limpiadas (S7B-LIMPIADA) = 1`. El `finally` corrió y el barrido global
  siguiente quedó vacío. El mutante se descartó con el contenedor.

### 8.3 E-3 · C-06 y C-07 (INFO): documentación

- Este archivo:
  - §6, "Alcance de la exclusión": se retira "Un PAN no cabe en esa forma", que era falso, y se describe el residual real de E-1;
  - §7, último punto: ahora dice "casi seguro con la suite completa en Linux; probabilístico con la clase sola";
  - cabecera de estado actualizada.
- `docs/arquitectura.md`:
  - `:193` (Seguridad): el barrido "excluye solo UUID, hex de 32/40/64 y fechas-hora ISO que sean un valor JSON completo";
  - `:194` (DevSecOps): se cambia "pendiente del push del usuario" por un hecho verificable que no afirma ningún verde. El pipeline corre
    en GitHub Actions en cada push (`ci.yml`, `devsecops.yml`), y la primera corrida sobre `s3-entrega` (b36bd99) falló por dos causas,
    una de la prueba y otra del workflow, corregidas en `docs/auditorías/2026-11-27-ci-*`. El verde lo registra la mesa cuando exista.

### 8.4 Comprobación extra (diagnóstico, no es un cambio): ¿quedan fechas-hora fuera de comillas?

La máscara nueva ya no cubre una fecha-hora sin comillas. Si alguna columna guardara una así, con fracción de 9 dígitos, Linux volvería a
dar un falso positivo el 8,8 % de las veces. Para comprobarlo corrí una sonda, `ZzzSondaR2Test` (`sonda-fechas-r2.txt`):
- solo existió en la copia del contenedor;
- corrió última, con `runOrder=alphabetical`;
- barrió las 157 columnas de `barrer()` después de la suite completa en Linux.

Resultado:

- `valores=60577`, `fechasHoraIso=581` y `conFraccion9YDesfase=533`: Linux sí da nanosegundos.
- `entreComillas=581` y `sinComillas=0`: **todas** son valores JSON completos.
- `marcados por el detector de la ronda 2 = 0`.

Con los datos de la suite, la causa raíz del CI sigue cubierta. El riesgo para el futuro va al §8.6.

### 8.5 E-4 · Verificación (resultados reales)

| # | Corrida | Resultado | Evidencia |
|---|---|---|---|
| 1 | Windows · `cd backend && mvnw.cmd -B verify` (worktree) | **Tests run: 272, Failures: 0, Errors: 0, Skipped: 1 · BUILD SUCCESS** (1:28 min). SinPan 16/16, DetectorPanTest 10/10, ArquitecturaTest 6/6, OE4 1/1 | `windows-verify-r2.txt` |
| 2 | Linux · `./mvnw -B verify` en el **orden exacto de CI** | **Tests run: 272, Failures: 0, Errors: 0, Skipped: 1 · BUILD SUCCESS** (2:11 min). Orden de las 38 clases idéntico al de `ci-failed.log` (`diff` vacío) | `linux-orden-ci-r2.txt` |
| 3 | Linux · `./mvnw -B test -Dsurefire.runOrder=reversealphabetical` | **Tests run: 272, Failures: 0, Errors: 0, Skipped: 1 · BUILD SUCCESS** (1:50 min) | `linux-reverso-r2.txt` |
| 4 | Contraprueba E-1 (Linux, mutante con los bordes de la ronda 1) | `Tests run: 16, Failures: 2`: 10/10 casos + el control del outbox | `contraprueba-E1-r2.txt` |
| 5 | Contraprueba E-2 (Linux, fallo forzado antes de la limpieza) | `Tests run: 17, Failures: 1` (solo el forzado); `pago_tdc` con PAN = 0 | `contraprueba-E2-r2.txt` |
| 6 | Sonda de fechas-hora (Linux, suite completa + sonda) | `Tests run: 273, Failures: 0, Skipped: 1`; 581/581 entre comillas; 0 marcados | `sonda-fechas-r2.txt` |

Sobre los conteos:
- 272 es el mismo número que en la ronda 1: las aserciones nuevas van dentro de pruebas existentes y **no se agregó ningún `@Test`**.
- La omitida es `EvaluacionLlmVivoTest`.
- Los 273 de la corrida 6 son 272 más la sonda, que solo existió en esa copia.

Cómo se hicieron las corridas Linux:
- Contenedor `eclipse-temurin:21-jdk`, `--user 1000:1000`, `TZ=America/Caracas`.
- Se montan en solo lectura `backend/src`, `pom.xml`, `mvnw` y `.mvn`, y se copian a un directorio efímero. **No se montó `backend/data`.**
- La caché de Maven es el volumen `ahorra-r2-m2`.

**Las corridas finales 1 a 3 no tienen ningún archivo temporal:**
- En Linux, antes de correr, la copia mostró `archivos de prueba en la copia: 47; diff contra /src: 0`.
- En Windows, `git status` de `backend/` mostraba solo los 2 archivos de prueba del paquete.
- El orden de CI (corrida 2) se forzó **solo por línea de comando**, como sigue:

  ```bash
  ./mvnw -B verify -Dmaven.test.additionalClasspath=/r2/orden-classes \
    -Djunit.jupiter.testclass.order.default=orden.OrdenCi -Dorden.ci=<38 clases en el orden de ci-failed.log>
  ```

  `orden.OrdenCi` es un `ClassOrderer` de 10 líneas compilado **fuera del repo**, en el scratchpad de la sesión, y montado en `/r2`.
  No hay ningún `ClassOrderer`, `testclass.order` ni sonda en `backend/`.
- Las pruebas usan puerto aleatorio. No se usaron 8080 ni 8090.

**NO EJECUTADO** (mismos motivos que en la ronda 1):
- `mocks/simuladores ./mvnw verify` y `flutter analyze/test`: el diff no los toca.
- `python scripts/prueba_e2e.py`: necesita los servicios en 8080/8090, que están prohibidos.
- ZAP y los workflows reales de GitHub Actions: necesitan el push del usuario (CI-02).

### 8.6 Archivos y riesgos de la ronda 2

| Archivo | Cambio |
|---|---|
| `backend/src/test/java/ve/impulsatech/ahorramas/SinPanIntegracionTest.java` | E-1: bordes y Javadoc de la máscara, 10 casos y control del outbox. E-2: valor exacto en 6 controles y `finally` en E-17 |
| `docs/arquitectura.md` | `:193` y `:194` (E-3) |
| `docs/auditorías/2026-11-27-ci-cambios.md` | §6, §7, cabecera y este §8 |
| `docs/auditorías/2026-11-27-ci-evidencias/*-r2.txt` | `windows-verify-r2`, `linux-orden-ci-r2`, `linux-reverso-r2`, `contraprueba-E1-r2`, `contraprueba-E2-r2` y `sonda-fechas-r2` |

Riesgos:
- **Fecha-hora sin comillas en el futuro.** Si un cambio futuro guarda una fecha-hora con nanosegundos y desfase **fuera** de una cadena
  JSON (una columna `text` con `OffsetDateTime.toString()`, o JSON anidado con escapes `\"`), el barrido podría marcarla en Linux. Pasaría
  el 8,8 % de las veces, y es un falso positivo del lado seguro. El fallo mostraría el valor enmascarado (`Hallazgo.toString`), y la
  salida correcta sería revisar ese productor, no ensanchar la máscara. Hoy no existe ninguno: la sonda lo confirma (§8.4).
- **Lo que no se tocó.** C-02 (texto externo sin depurar en producción) sigue ALTO abierto en su paquete aparte. Este paquete no lo
  empeora ni lo resuelve.

---

## 9. Ronda 3 (Fase E)

> Auditor externo (Codex): no leas auditoria-claude.md antes de emitir tu veredicto.

**Insumo:** `2026-11-27-ci-cierre.md`, "Ronda 2" (R2.1–R2.7): veredicto OBSERVADO, bloqueante C-10 (ALTO) e INFO C-11. Se hizo
**E-5…E-8**, nada más.
**Contexto releído:** `C:\dev\Fintech\CLAUDE.md` (§4, §7, §8) y `C:\dev\Fintech\AGENTS.md`; `docs/arquitectura.md` (tabla de pruebas
`:186-194`, fila Seguridad `:193`); `-decisiones.md`, este archivo (rondas 1 y 2), las dos auditorías (rondas 1 y 2) y el cierre completo.
Código real: `SinPanIntegracionTest.java` (y su versión b36bd99), los cinco `*/api/Eventos*.java` (componentes temporales: solo
`UsuarioRegistrado.fechaHora`, `MovimientoRegistrado.fechaHora` y `PagoSolicitado.fechaHora` son `OffsetDateTime`; tres `LocalDate`), el
serializador del outbox de Spring Modulith 2.1.2 (`JacksonEventSerializer`: `JsonMapper.writeValueAsString` con el mapper de la
aplicación, desensamblado con `javap`), el esquema `v2/schema-postgresql.sql` de `spring-modulith-events-jdbc` (`event_type TEXT NOT NULL`,
`serialized_event TEXT NOT NULL`) y Jackson **3.1.7** (`tools.jackson.core` / `tools.jackson.databind`) del classpath de prueba.
**Sin tocar:** `backend/src/main` (`git diff b36bd99 -- backend/src/main` = 0 líneas), `DetectorPan`, `DetectorPanTest`, `SEPARADORES`,
`SEPARACION_MAXIMA`, las máscaras de hex y UUID y `.github/` (`DetectorPanTest.java` y `devsecops.yml` son byte a byte los de la ronda 2:
comparados con el snapshot de Auditor-Claude de la ronda 2).

### 9.1 E-5 · C-10 (ALTO): barrido del outbox por JSON parseado y lista explícita de campos temporales

Archivo único de código: `backend/src/test/java/ve/impulsatech/ahorramas/SinPanIntegracionTest.java`.

1. **Heurística quitada.** Se borraron `largoFechaHoraIso`, `sinFechasHoraIso`, `esDigito` y `enRango` (solo los usaba la máscara) y la
   llamada en `sinIdentificadoresExactos`. `tieneFormaDePan` (`:109`), `sinIdentificadoresExactos` (`:154`), `hayVentanaConLuhn`,
   `pasaLuhn`, `esHex` y `tieneLetraHex` quedaron **idénticos a b36bd99** (cuerpo comparado método a método; ver 9.5). El Javadoc de
   `tieneFormaDePan` vuelve al de b36bd99 más un párrafo (`:106-107`) que remite a la única exclusión temporal.
2. **`CAMPOS_TEMPORALES`** (`:208`): exactamente 3 entradas, con claves `X.class.getName()` (el `event_type` que guarda Modulith, con `$`):
   `EventosIdentidad.UsuarioRegistrado`, `EventosConsolidacion.MovimientoRegistrado` y `EventosPagos.PagoSolicitado` → `{"fechaHora"}`.
   El Javadoc explica por qué no van los `LocalDate` (`"AAAA-MM-DD"`: 8 dígitos como máximo).
3. **`eventoTieneFormaDePan(tipoEvento, json)`** (`:253`), independiente de producción:
   - **Parseo** con `JSON_ESTRICTO` (`:226`), un `JsonMapper` propio de Jackson 3 con `StreamReadFeature.STRICT_DUPLICATE_DETECTION` y
     `DeserializationFeature.FAIL_ON_TRAILING_TOKENS` activados **explícitamente**. Además `USE_BIG_INTEGER_FOR_INTS`,
     `USE_BIG_DECIMAL_FOR_FLOATS` y `STRIP_TRAILING_BIGDECIMAL_ZEROES` desactivado. ~~Así un número conserva todos los dígitos de su
     literal: el árbol de Jackson no guarda el literal, pero `BigInteger`/`BigDecimal` sin quitar ceros conservan la secuencia de
     dígitos.~~ **Corrección de la ronda 4 (H-05 de Codex): esa afirmación era falsa.** `BigDecimal.toString()` usa notación científica
     cuando el exponente ajustado es menor que −6: `0.00000000000` se barría como `0E-11` y perdía 11 ceros, y en
     `{"a":[4002,0.00000000000]}` el barrido dejaba de ver `4002000000000000` (16 dígitos, Luhn válido) que b36bd99 sí veía. Desde la
     ronda 4 los números se barren por su **texto literal** (`JsonParser.getString()`), ver §10.
   - **Lado seguro:** si `readTree` lanza `JacksonException` o la raíz no es un objeto, devuelve `tieneFormaDePan(json)` sobre el crudo.
   - **Recorrido** (`nodoTieneFormaDePan`, `:293`): cada nombre de propiedad a cualquier profundidad, cada texto y cada número pasan por
     `tieneFormaDePan`; `true/false/null` no. Única exclusión: profundidad 1, nombre en `CAMPOS_TEMPORALES.getOrDefault(tipo, Set.of())` y
     valor de texto que parsea **entero** con `DateTimeFormatter.ISO_OFFSET_DATE_TIME` (`esFechaHoraIsoConZona`, `:283`). Tipo
     desconocido o `null` ⇒ lista vacía ⇒ se barre entero.
   - **Una cosa más que el cierre no listaba (para no regresionar frente a b36bd99):** en un arreglo, los números consecutivos se barren
     también **unidos por coma**. Motivo: en el JSON crudo, entre dos tokens solo la coma y el espacio son separadores del barrido, y el
     único caso en que dos tokens quedan en el mismo tramo es el de dos números seguidos de un arreglo. b36bd99 veía
     `{"montos":[4111,1111,1111,1111]}` y, barriendo cada número por separado, el detector nuevo no lo vería. Queda fijado (T12c).
4. **`barrer()`** (`:370`): para `public.event_publication.serialized_event` consulta `event_type, serialized_event` y aplica
   `eventoTieneFormaDePan`; el `Hallazgo` guarda el texto **crudo** (los controles por valor exacto de E-2 no cambian). Las demás columnas,
   incluidas las `jsonb` y las otras de `event_publication`, usan `tieneFormaDePan` sin excepción.
5. **Ningún chequeo crudo sobre el outbox:** `ultimoEventoDelOutbox()` (`:388`) devuelve también el `event_type`, y el control del Amex
   (`:599`) usa `eventoTieneFormaDePan(fila[2], fila[1])`.
6. **Paridad por reflexión** — `@Test` nuevo `laListaDeCamposTemporalesDelOutboxCoincideConLosRecordsDeEventos` (`:912`), sin BD: recorre
   `CLASES_DE_EVENTOS` (las 5 clases `*.api.Eventos*`, nombradas explícitamente), exige que todas sus clases anidadas sean records (20),
   reúne los componentes `OffsetDateTime`, `Instant`, `ZonedDateTime`, `LocalDateTime`, `OffsetTime` y `LocalTime` y exige **igualdad** con
   `CAMPOS_TEMPORALES`. Además falla si aparece un componente de `java.time` de otro tipo que no sea `LocalDate` (obliga a decidir).
7. **Regresiones.** Los JSON legítimos salen del **serializador real**: se inyecta el bean `org.springframework.modulith.events.core.EventSerializer`
   (`:799`), el mismo que escribe el outbox (se pudo inyectar: no hizo falta el `JsonMapper` de la aplicación). Cada caso que depende de
   Luhn fija su precondición con `pasaLuhn` (`2484403014404` sí, `2484403014504` no, `4212345678004` sí, `4111111111101` sí).
   - `@Test` nuevo `elBarridoDelOutboxExcluyeSoloLosCamposTemporalesTipados` (`:829`): **F1** (`MovimientoRegistrado` real con
     `fechaHora = 2026-11-27T20:11:24.844030144-04:00`, descripción inocua: crudo `true`, outbox `false`; se comprueba que el serializador
     escribió esa fecha exacta), **F2** (`UsuarioRegistrado` y `PagoSolicitado`: crudo `true`, outbox `false`), tipo desconocido y `null` ⇒ `true`.
   - `@Test` nuevo `elBarridoDelOutboxBarreTodoLoDemasSinExcepcionTemporal` (`:853`): T1-T12 con `allSatisfy`, que lista **cada** caso
     que falla. Los casos con una fecha "legítima" usan `FECHA_SIN_LUHN`, para que el resultado dependa solo del resto del caso.
     T1 (comilla escapada, serializador real; se comprueba el `\"` en el JSON), T2, T3 (descripción entera = fecha-hora), T4 (clave),
     T5a/T5b (comillas literales, también con el detector general), T6, T7a (`KycResuelto`), T7b/T7c (anidado en objeto y en arreglo),
     T8a/T8b (duplicado en los dos órdenes: con el árbol "gana la última", así que T8b es el que necesita la detección estricta), T9,
     T10a/b/c (escapes de Unicode de un dígito o de un separador; T10b y T10c quedan fijados como invisibles para el crudo: C-14), T11,
     T12a/b/c (entero, decimal y números seguidos de un arreglo).
   - **T13** y la regresión del fallo de CI quedan en `elDetectorDeLaPruebaNoConfundeUnaFechaHoraIsoEnNanosegundosConUnPan` (`:763`):
     ahora `tieneFormaDePan(evento)` es **`true`** (sin máscara) y `eventoTieneFormaDePan(UsuarioRegistrado, evento)` es `false`; los 10
     casos de E-1 dan `true` con el detector general y con el del outbox para cada uno de los 3 tipos de la lista; se agrega "mes 13 en el
     campo tipado" ⇒ `true`.
   - Se separaron F y T en dos `@Test` para que una contraprueba que rompa la exclusión muestre todos los T que dejan de detectarse
     (con un solo método, M-E3a cortaba en "F1 crudo" antes de evaluar T1-T5).
8. **Control de integración revertido** en `elBarridoDetectaUnPanJuntoAOtroGrupo…` (`:967-988`): toma con `eventoConCampoTemporalDelOutbox()`
   una fila real del outbox de un tipo de la lista (prefiere `MovimientoRegistrado`; en las corridas tocó `UsuarioRegistrado`, porque a esa
   altura no había ninguna fila de `MovimientoRegistrado`: la sonda cuenta solo 2 en toda la suite). Inyecta T1 ⇒ exige el `Hallazgo`
   exacto; inyecta F1 del tipo de la fila (serializador real) ⇒ exige **ningún** hallazgo nuevo; todo con rollback y restauración por `id`.

### 9.2 E-6 · C-11 (INFO): limpieza de E-17 también por valor

En el `finally` de E-17 (`:1040-1047`), además de la limpieza por `idPago`, siempre corre
`UPDATE pagos.pago_tdc SET referencia_suiche = 'S7B-LIMPIADA' WHERE referencia_suiche = :r` con `refPan`.

### 9.3 E-7 · Documentación

- Javadoc de `tieneFormaDePan`, `CAMPOS_TEMPORALES`, `JSON_ESTRICTO` y `eventoTieneFormaDePan`: qué se excluye (3 campos tipados, a
  profundidad 1, con valor ISO válido, según el `event_type`), por qué no los `LocalDate` y el residual C-15.
- `docs/arquitectura.md:193`: describe lo implementado (máscaras de UUID y hex en todo el barrido; en el outbox, JSON en modo estricto con
  vuelta al crudo, barrido de claves, textos y números, la exclusión tipada de los 3 campos según el `event_type`, la lista verificada por
  reflexión y el residual).
- Este archivo: cabecera de estado, §6 (el residual de la máscara se reemplaza por C-15) y este §9.

### 9.4 E-8 · Verificación (resultados reales)

| # | Corrida | Resultado | Evidencia |
|---|---|---|---|
| 1 | Windows · `cd backend && mvnw.cmd -B verify` (worktree) | **Tests run: 275, Failures: 0, Errors: 0, Skipped: 1 · BUILD SUCCESS** (1:27 min). SinPan 19/19, ArquitecturaTest 6/6, OE4 1/1, DetectorPanTest 10/10 | `windows-verify-r3.txt` |
| 2 | Linux · `./mvnw -B verify`, **orden por defecto** | **275/0/0/1 · BUILD SUCCESS** (1:26 min) · SinPan 19/19 | `linux-verify-r3.txt` |
| 3 | Linux · `./mvnw -B test -Dsurefire.runOrder=reversealphabetical` | **275/0/0/1 · BUILD SUCCESS** (1:23 min) | `linux-reverso-r3.txt` |
| 4 | Linux · `./mvnw -B verify` en el **orden exacto de CI** (por línea de comando, `ClassOrderer` fuera del repo) | **275/0/0/1 · BUILD SUCCESS** (1:26 min). Orden de las 38 clases idéntico al de `ci-failed.log` (`diff` vacío) | `linux-orden-ci-r3.txt` |
| 5 | Contrapruebas M-E3a…e (+ M-E3e2 y M-E3f), Linux, `-Dtest=SinPanIntegracionTest` | Ver tabla 9.4.1 | `contrapruebas-r3.txt` |
| 6 | Sonda por columna y por (`event_type`, campo), Linux, suite completa + sonda al final | `276/0/0/1 · BUILD SUCCESS` (275 + la sonda). Ver 9.4.2 | `sonda-r3.txt` |

**Conteo:** 275 = 272 + **N = 3** `@Test` nuevos (`elBarridoDelOutboxExcluyeSoloLosCamposTemporalesTipados`,
`elBarridoDelOutboxBarreTodoLoDemasSinExcepcionTemporal` y `laListaDeCamposTemporalesDelOutboxCoincideConLosRecordsDeEventos`). La
omitida es `EvaluacionLlmVivoTest`. El `[ERROR] Surefire is going to kill self fork JVM…` que aparece al final de las corridas
completas es el cierre del fork de surefire tras `System.exit(0)` (PostgreSQL embebido); también está en los logs de la ronda 2 y no es una
falla (BUILD SUCCESS, rc=0).

#### 9.4.1 Contrapruebas (cada mutante, solo en la copia del contenedor; generados por `scratchpad/r3/mutar.py`)

| Mutante | Cambio | Esperado (cierre) | Resultado real |
|---|---|---|---|
| **M-E3a** | Máscara de la ronda 2 restituida en el detector general + chequeo crudo del outbox | Fallan al menos T1-T5 | **19 pruebas, 4 fallas.** En el `@Test` de T dejan de detectarse **T1 T2 T3 T4 T5a T5b** (y T7b T7c T10b T10c). Fallan también F1 crudo, el control de integración ("T1 en el outbox") y la regresión de CI ("el detector general no tiene máscara") |
| **M-E3b** | `CAMPOS_TEMPORALES` vacío | Falla F1, determinista | **19 pruebas, 7 fallas y 1 error:** "F1 outbox", la paridad, la regresión de CI y los barridos globales (`ningunValorGuardado…`, `cadaFormatoNuevo…`, `unaRespuesta…`, E-17: los eventos legítimos con nanosegundos vuelven a marcarse en Linux, que es la causa raíz del CI). El error es del control de integración: `IN ()` vacío en SQL |
| **M-E3c** | Sin `STRICT_DUPLICATE_DETECTION` | Falla T8 | **19 pruebas, 1 falla:** solo **T8b** |
| **M-E3d** | Sin la entrada de `PagoSolicitado` | Falla la paridad | **19 pruebas, 2 fallas:** la paridad (`expected` sin `PagoSolicitado`, `but was` con él) y "F2 outbox · PagoSolicitado" |
| **M-E3e** | `assertThat(true).isFalse()` justo después del POST (antes de asignar `idPago`), orden por nombre de método y consulta final | `pago_tdc` limpio (0 filas con `refPan`) | **20 pruebas, 1 falla** (solo la forzada). `CONTRAPRUEBA-E3e pago_tdc con la referencia PAN = 0 ; limpiadas (S7B-LIMPIADA) = 1`. El barrido global siguiente (`unaRespuesta…`) y la consulta pasan |
| M-E3e2 (control) | M-E3e **sin** la limpieza por valor de E-6 | La contraprueba debe detectarlo | **20 pruebas, 3 fallas:** la forzada, `unaRespuesta…` (barrido global) y la consulta: `pago_tdc con la referencia PAN = 1 ; limpiadas = 0`. M-E3e no es tautológica |
| M-E3f (extra) | `FAIL_ON_TRAILING_TOKENS` **desactivado** (en Jackson 3.1.7 viene activo por defecto, así que quitar el `enable` no lo apaga) | Falla T9 | **19 pruebas, 1 falla:** solo **T9** |

Con el archivo entregado, las tres corridas Linux y la de Windows dan SinPan 19/19.

#### 9.4.2 Sonda (`zzz.ZzzSondaR3Test`, solo en la copia; llama por reflexión al detector entregado)

- `columnas=157`, `valoresFueraDelOutbox=57617`, `filasOutbox=3020`, `noParsean=0`.
- **Fuera de `serialized_event`: `fechasHoraIso=0`** (y por lo tanto 0 con fracción de 9 y desfase negativo): no hay ninguna fecha-hora ISO
  con zona en ninguna otra columna, así que quitar la máscara del barrido general no reintroduce el falso positivo de CI.
- Dentro del outbox: `fechasHoraIso=581` (520 con fracción de 9 y desfase negativo). Exclusiones aplicadas, por par:
  `UsuarioRegistrado · fechaHora = 56`, `MovimientoRegistrado · fechaHora = 2`, `PagoSolicitado · fechaHora = 523` (= 581).
  **Fechas-hora del outbox fuera de una exclusión = 0.**
- **Hallazgos del barrido entregado = 0.**

Coincide con lo esperado en E-8; no apareció nada que obligara a detenerse.

### 9.5 Criterios estáticos (E-8)

1. `grep -n "largoFechaHoraIso\|sinFechasHoraIso" SinPanIntegracionTest.java` ⇒ sin salida (rc=1).
2. La única exclusión temporal es `CAMPOS_TEMPORALES` y solo la aplica `eventoTieneFormaDePan` (`:266`). Los demás usos del mapa son de
   prueba: paridad, selección de la fila de integración y el recorrido de T13 por los 3 tipos.
3. `tieneFormaDePan`, `sinIdentificadoresExactos`, `hayVentanaConLuhn`, `pasaLuhn`, `esHex` y `tieneLetraHex`: cuerpo **IGUAL** al de
   b36bd99 (comparación textual de cada método contra `git show b36bd99:…`); `SEPARADORES` y `SEPARACION_MAXIMA` iguales.
4. `git diff b36bd99 -- backend/src/main | wc -l` ⇒ **0**. `DetectorPanTest.java` y `devsecops.yml` iguales a la ronda 2. Restos:
   `grep -rIlE 'ClassOrderer|testclass\.order|Zzz|OrdenCi|Sonda|CONTRAPRUEBA|assertThat\(true\)\.isFalse|MethodOrderer|@Disabled'` sobre
   `backend/src`, `backend/pom.xml` y `.github` ⇒ 0 archivos.

### 9.6 Cómo se corrió (reproducible)

- Linux: contenedor `eclipse-temurin:21-jdk`, `--user 1000:1000`, `TZ=America/Caracas`; se montan en solo lectura `backend/src`, `pom.xml`,
  `mvnw` y `.mvn` (**no** `backend/data`) y se copian a un directorio efímero; caché de Maven en un volumen propio (`ahorra-r3-carp-m2`).
  Antes de cada corrida final la copia mostró `archivos de prueba en la copia: 47; diff contra /src: 0`.
- Orden de CI solo por línea de comando, como en la ronda 2:
  `./mvnw -B verify -Dmaven.test.additionalClasspath=/r3/orden-classes -Djunit.jupiter.testclass.order.default=orden.OrdenCi -Dorden.ci=<38 clases>`.
- Script, mutantes, sonda y `ClassOrderer`: `scratchpad/r3/` de la sesión (`correr.sh`, `mutar.py`, `mutantes/<M>/diff.txt`,
  `sonda/ZzzSondaR3Test.java`, `orden-classes/`). Nada de eso está en el repo.
- Puertos aleatorios (`RANDOM_PORT`, PostgreSQL embebido en puerto 0): no se usaron 8080 ni 8090.

**NO EJECUTADO** (mismos motivos que en las rondas 1 y 2):
- `mocks/simuladores ./mvnw verify` y `flutter analyze/test`: el diff no los toca.
- `python scripts/prueba_e2e.py`: necesita los servicios en 8080/8090, prohibidos para este trabajo.
- ZAP y los workflows reales de GitHub Actions: necesitan el push del usuario (CI-02).

### 9.7 Archivos y riesgos de la ronda 3

| Archivo | Cambio |
|---|---|
| `backend/src/test/java/ve/impulsatech/ahorramas/SinPanIntegracionTest.java` | E-5 (máscara quitada; `CAMPOS_TEMPORALES`, `JSON_ESTRICTO`, `eventoTieneFormaDePan`, `barrer()` del outbox por `event_type`, 3 `@Test` nuevos, regresión de CI y control de integración); E-6 (limpieza por valor) |
| `docs/arquitectura.md` | `:193` (E-7) |
| `docs/auditorías/2026-11-27-ci-cambios.md` | Cabecera, §6 y este §9 |
| `docs/auditorías/2026-11-27-ci-evidencias/*-r3.txt` | `windows-verify-r3`, `linux-verify-r3`, `linux-reverso-r3`, `linux-orden-ci-r3`, `contrapruebas-r3` y `sonda-r3` |

Riesgos:
- **Residual C-15** (aceptado por el cierre, documentado en el Javadoc, en §6 y en `arquitectura.md:193`): el valor ISO de los 3 campos
  tipados no se barre; capacidad máxima, una ventana de 13 dígitos con desfase negativo. La mitigación opcional (truncar
  `MovimientoRegistrado.fechaHora` a microsegundos en origen) es del paquete R-02 (R2.6.3).
- **Un evento nuevo con un campo temporal** hace fallar la paridad hasta que alguien decida a mano si va a la lista: es intencional.
- **Fecha-hora fuera del outbox:** si un cambio futuro guarda una fecha-hora con nanosegundos y desfase negativo en otra columna de texto
  o `jsonb`, el barrido podría marcarla en Linux (falso positivo del lado seguro, 1 de cada ~10). Hoy no hay ninguna (sonda: 0). La salida
  correcta sería revisar ese productor, no reintroducir una máscara por forma.
- **Mensajes de AssertJ:** cuando falla un caso de `allSatisfy`, el reporte muestra el texto del caso, que lleva PAN de prueba públicos
  (`4111…`, `5105…`); los hallazgos reales del barrido siguen saliendo enmascarados por `Hallazgo.toString()`.
- **Lo que no se tocó.** C-02 (texto externo sin depurar en producción), C-12 y C-13 siguen en el paquete `2026-11-27-r02-texto-externo`.

---

## 10. Ronda 4 (Fase E, mínima: H-05 de Codex)

**Origen:** `2026-11-27-ci-auditoria-codex.md`, "Ronda 3": **RECHAZADO** por **H-05 (ALTO)**. Decisión del usuario (vía la mesa):
corregir. Alcance cerrado: `SinPanIntegracionTest.java` (barrido del outbox), su Javadoc, `docs/arquitectura.md:193` y este archivo.
Se aprovecha para precisar el residual **C-15** (H-07 de Codex, INFO). **No** se tocó `DetectorPan` ni ninguna otra parte del oráculo:
F1/F2, T1-T13, la paridad por reflexión, el control transaccional y la limpieza de E-17 quedan como en la ronda 3.
**Copia:** `C:\dev\Fintech`, rama `s3-entrega`, HEAD `34a940c` (la ronda 3 quedó en `869e586`), diff sin commit. La suite corre junto
con el paquete `2026-11-27-r02-texto-externo`, que está en el mismo árbol (una corrida cubre los dos).

### 10.1 H-05 (ALTO): el barrido del outbox usa el texto literal de cada número

**Causa.** La ronda 3 recorría el árbol de Jackson y barría cada número con `numberValue().toString()`. Un `BigDecimal` no conserva el
literal: `0.00000000000` se imprime `0E-11` (notación científica cuando el exponente ajustado es menor que −6). En
`{"a":[4002,0.00000000000]}` el crudo tiene el tramo `4002,0.00000000000` (`4002000000000000`, 16 dígitos, Luhn válido) y b36bd99 lo
detectaba; la ronda 3 barría `4002,0E-11` y no. Lo mismo con `{"a":[1e-4002,0.00000000000]}`. La afirmación del §9.1 punto 3 de que
`BigInteger`/`BigDecimal` "conservan la secuencia de dígitos" era **falsa**; queda corregida en su lugar (tachada, con la nota).

**Cambio** (`backend/src/test/java/ve/impulsatech/ahorramas/SinPanIntegracionTest.java`):
1. `eventoTieneFormaDePan` (`:263`) sigue validando la carga con `JSON_ESTRICTO.readTree` (clave duplicada, texto sobrante o raíz que
   no es objeto ⇒ barrido crudo, igual que en la ronda 3). Validada, recorre los **tokens** de la misma carga con un `JsonParser` del
   mismo lector (`:286-291`).
2. `tokensTienenFormaDePan` (`:293`, nuevo; reemplaza a `nodoTieneFormaDePan`): cada nombre de propiedad, texto y número pasa por
   `tieneFormaDePan`; el número, por su **texto literal** (`JsonParser.getString()`). En un arreglo, los literales numéricos seguidos
   se barren además unidos por coma; cualquier otro elemento o el fin del arreglo corta la unión (igual que antes). La única exclusión
   sigue siendo la misma: profundidad 1, nombre de `CAMPOS_TEMPORALES` para ese `event_type` y texto que es entero una fecha-hora ISO.
3. `JSON_ESTRICTO` (`:231`) ya no activa `USE_BIG_INTEGER_FOR_INTS`, `USE_BIG_DECIMAL_FOR_FLOATS` ni desactiva
   `STRIP_TRAILING_BIGDECIMAL_ZEROES`: el árbol solo valida. `STRICT_DUPLICATE_DETECTION` y `FAIL_ON_TRAILING_TOKENS` siguen activos.

**Regresiones** (Codex, "Recomendación y test sugerido"):
- `elBarridoDelOutboxTomaLosDigitosDelLiteralDeCadaNumero` (`:939`, nuevo, sin BD): precondición `pasaLuhn("4002000000000000")`
  fijada; `NUMEROS_POR_SU_LITERAL` (`:930`) = `{"a":[4002,0.00000000000]}` y `{"a":[1e-4002,0.00000000000]}`: crudo `true` (como
  b36bd99) y `eventoTieneFormaDePan` `true` con `MovimientoRegistrado` y sin tipo. Además `4002.000000000000` y `4111111111111111e0`
  `true`; `[[4002],0.000…]` y `[4002,null,0.000…]` igual que el crudo (`false`); los controles de Codex `4002e12` y `[4002,0E-11]` `false`.
- Control transaccional del outbox (`elBarridoDetectaUnPanJuntoAOtroGrupoEnUnaColumnaInocuaYEnElOutbox`, `:1063-1073`): cada carga de
  `NUMEROS_POR_SU_LITERAL` se inyecta en una fila real de un tipo de `CAMPOS_TEMPORALES`, con rollback, y se exige el `Hallazgo`
  **exacto** (`containsExactly(new Hallazgo(COLUMNA_OUTBOX, literal))`) por el camino real de `barrer()`. La restauración por `id`
  sigue verificada al final.

### 10.2 C-15 / H-07 (INFO): residual temporal precisado

- Javadoc de `eventoTieneFormaDePan` (`:253-261`), `docs/arquitectura.md:193` y §6: el límite de 13 dígitos es el de la
  **serialización canónica** que escribe el outbox para los records actuales: `SS|fracción de 9|HH` con año de 4 dígitos y
  `AAAAAAAAA|MM|DD` con año extendido. El filtro de la prueba acepta además formas no canónicas que el serializador nunca escribe.
- Prueba `elResidualTemporalDelOutboxSeLimitaALaSerializacionCanonica` (`:966`, nueva): con el serializador real, el año 411111111 se
  escribe `+411111111-11-19T00:00:00-04:00` (tramo de 13 dígitos, Luhn válido: crudo `true`, outbox `false` = residual); la variante con
  cero inicial `+0411111111-…` (14 dígitos) también queda excluida (residual fijado) y el serializador la normaliza a la canónica.
- No se hizo la mitigación opcional (truncar `MovimientoRegistrado.fechaHora` en origen): no está en el plan R-02 y cambiaría el valor
  del evento.

### 10.3 Verificación (resultados reales; evidencias en `2026-11-27-ci-evidencias/*-r4.txt`)

| Verificación | Resultado real | Evidencia |
|---|---|---|
| Windows `cd backend && mvnw.cmd -B verify` | **294 pruebas, 0 fallas, 0 errores, 1 omitida** (`EvaluacionLlmVivoTest`), BUILD SUCCESS | `windows-verify-r4.txt` |
| Linux `./mvnw -B verify`, orden por defecto (`eclipse-temurin:21-jdk`, `--user 1000:1000`, `TZ=America/Caracas`, copia efímera sin `backend/data`) | **294 / 0 / 0 / 1**, BUILD SUCCESS | `linux-verify-r4.txt` |
| Linux `./mvnw -B verify -Dsurefire.runOrder=reversealphabetical` | **294 / 0 / 0 / 1**, BUILD SUCCESS | `linux-reverso-r4.txt` |
| Contraprueba **M-H05**: el barrido vuelve a tomar el VALOR del número (`getDecimalValue()`, como la ronda 3) | **Muere**: fallan `elBarridoDelOutboxTomaLosDigitosDelLiteralDeCadaNumero` (`:944`, `{"a":[4002,0.00000000000]}` ⇒ `false`) y el control transaccional (`:1072`, falta el hallazgo exacto) | `contrapruebas-r4.txt` |
| Repetición de la contraprueba de limpieza de E-17 (M-E3e / M-E3e2 de la ronda 3) | Con la falla forzada después del POST: **0 filas** con la referencia de prueba y **1 limpiada**; sin el `UPDATE` por valor: **1 fila** con la referencia y **0 limpiadas** (igual que en la ronda 3) | `contrapruebas-r4.txt` |

Conteo: 275 de la ronda 3 + **2** `@Test` nuevos de esta ronda (`elBarridoDelOutboxTomaLosDigitosDelLiteralDeCadaNumero`,
`elResidualTemporalDelOutboxSeLimitaALaSerializacionCanonica`) + 17 del paquete R-02 que comparte el árbol = 294.
`SinPanIntegracionTest` pasa de 19 a **21**, verde en las tres corridas; F1/F2, T1-T13, la paridad por reflexión, el rollback del outbox
(restauración por `id`) y E-17 siguen verdes. `ArquitecturaTest` 6/0 y OE4 1/0 en las tres.
Criterios estáticos: el diff de `backend/src/main` es solo del paquete R-02 (nada de esta ronda); `DetectorPan*`, `SEPARADORES`, las
máscaras de hex/UUID, `CAMPOS_TEMPORALES` y `.github/` no cambian en esta ronda.
**NO EJECUTADO:** Flutter, E2E y ZAP por los mismos motivos de las rondas anteriores (los simuladores sí corrieron para el paquete R-02:
31/0/0/0); GitHub Actions depende del push del usuario; el orden exacto de `ci-failed.log` (es de b36bd99 y no contiene las clases
nuevas).

### 10.4 Archivos y riesgos de la ronda 4

| Archivo | Cambio |
|---|---|
| `backend/src/test/java/ve/impulsatech/ahorramas/SinPanIntegracionTest.java` | H-05 (`tokensTienenFormaDePan`, `JSON_ESTRICTO`, 1 `@Test` nuevo y el control transaccional ampliado); C-15 (Javadoc y 1 `@Test` nuevo) |
| `docs/arquitectura.md` | `:193` (barrido por literal y residual C-15 preciso; la misma fila nombra las pruebas del paquete R-02) |
| `docs/auditorías/2026-11-27-ci-cambios.md` | Cabecera, §6, corrección del §9.1 punto 3 y este §10 |
| `docs/auditorías/2026-11-27-ci-evidencias/*-r4.txt` | `windows-verify-r4`, `linux-verify-r4`, `linux-reverso-r4`, `contrapruebas-r4` |

Riesgos:
- **H-06 (INFO, preexistente) sin cambio:** una carga que no parsea o cuya raíz no es un objeto sigue yendo al barrido crudo, que no
  decodifica `\uXXXX`. Codex lo dejó como límite documentado; no entra en la ronda mínima.
- **Doble lectura de la carga** (árbol para validar y tokens para barrer): es el mismo texto con el mismo lector; si el árbol parsea, los
  tokens también. El `catch` del recorrido cae al barrido crudo (lado seguro) aunque no debería ocurrir.
- **Lo demás** (C-12, C-13, texto externo en producción) es del paquete `2026-11-27-r02-texto-externo`, entregado junto.
