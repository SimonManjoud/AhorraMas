# Resumen para el usuario · noche del 27 al 28 de noviembre

> Documento de la mesa (modo autónomo, UI-15). **Cerrado el 2026-11-28 ~03:00.** No hice commit, push, cambios de rama ni carpetas nuevas.

## 1 · Estado de un vistazo: los tres paquetes están CERRADOS

| Paquete | Qué es | Veredicto final | Rondas |
|---|---|---|---|
| **CI** (`2026-11-27-ci-*`) | Arreglo del fallo de GitHub Actions (falso positivo de tarjetas en Linux + `chmod` de DAST) | ✅ **APROBADO CON OBSERVACIONES (doble)** | 4 |
| **UI Libreta** (`2026-11-27-ui-*`, `2026-11-27-ui-libreta-*`) | Correcciones de UI + rediseño visual «Libreta de ahorro», solo visual | ✅ **APROBADO CON OBSERVACIONES (doble)** | 5 (+ 3 del paquete previo) |
| **R-02** (`2026-11-27-r02-texto-externo-*`) | Ningún texto externo con forma de tarjeta llega a tablas, eventos, ledgers, casos, logs ni respuestas | ✅ **APROBADO CON OBSERVACIONES (doble)** | 3 |

«Con observaciones» = sin ningún CRÍTICO, ALTO ni MEDIO abierto; solo quedan BAJO/INFO y residuales que **necesitan tu aceptación por escrito** (sección 3).

**Verificación integrada que corrí yo sobre el árbol combinado final (2026-11-28 ~02:50):**

| Suite | Resultado |
|---|---|
| Núcleo `mvnw -B verify` (Windows) | **315 pruebas, 0 fallas, 0 errores, 1 omitida**, BUILD SUCCESS (incluye ArquitecturaTest y OE4) |
| Simuladores `mvnw -B verify` | **31 / 0**, BUILD SUCCESS |
| App `flutter analyze` / `flutter test` | **sin problemas / 219 pasan, 1 omitida** |

Los auditores además corrieron el núcleo en Linux (orden por defecto e inverso): 315/0/0/1.

**GitHub Actions** del commit `869e586`: todo verde (archivado en `2026-11-26-s3-evidencias/devsecops/actions/`). El próximo push debe repetirlo.

## 2 · Lo más importante que cambió esta noche

- **Rediseño «Libreta de ahorro»**: tapa vino cosida, asientos numerados con US$ y Bs, sellos estampados, comprobante tipo talón, escalera de tasa en el Espejo, paleta de 6 tintas; botones en píldora (UI-10). Capturas finales en `2026-11-27-ui-evidencias/libreta-r4/` y `libreta-r5/`.
- **Tu regla «no toques funcionalidades» (UI-13) quedó blindada por una prueba**: un inventario de las 59 interacciones compara cada pantalla con la versión original (`b36bd99`) y falla si aparece, desaparece o cambia de destino cualquier acción. Por eso se revirtieron: la transición «pasar página» en el celular (rompía el gesto de volver), áreas tocables reducidas, 4 botones nuevos en pantallas vacías (UI-14) y el enlace «Ver los N asientos».
- **R-02 encontró y corrigió dos problemas reales**: (1) nuestra primera versión **apagaba la alerta de sanciones AML-04-LISTAS** al depurar el motivo del KYC — ahora el proveedor envía un indicador explícito; (2) un KYC con «Sin coincidencia en listas de sanciones» disparaba una alerta falsa. También: metas antiguas, logs de conciliación con la referencia cruda, nombres del titular, `codigoAutorizacion` en las respuestas.

## 3 · Lo que necesita tu aceptación por escrito

Cada cierre tiene su tabla con una recomendación por fila (el Líder recomienda **aceptar** casi todo y corregir lo demás después de la demo):

| Paquete | Dónde está la tabla | Filas |
|---|---|---|
| CI | `2026-11-27-ci-cierre.md`, sección "Ronda 4" | OBS-1…OBS-6 |
| UI | `2026-11-27-ui-libreta-cierre.md`, §10.8 | 24 filas |
| R-02 | `2026-11-27-r02-texto-externo-cierre.md`, sección "Rondas 2 y 3 — cierre", RC.6 | P-1…P-13 |

Puedes responderme simplemente «acepto las recomendaciones del Líder» o decirme qué filas no.

## 4 · Decisiones que tomé sin preguntarte (revísalas)

- **M-01/M-02 (R-02):** notas en `docs/contrato-api.md` y `docs/contrato-simuladores.md` («un texto externo puede llegar como `[omitido: forma de PAN]`»); la ronda 4 de CI y R-02 se auditaron juntas.
- **M-03 (R-02):** corregí los logs de conciliación tocando solo esas líneas de `ServicioConciliacion`; en AML-04 `true`/`false` del proveedor deciden y solo `null` usa el motivo.
- **M-04 (R-02):** nombres de más de 60 caracteres se recortan (antes daban un 409 accidental de la BD). **Pendiente tuyo:** ¿prefieres responder `400 VALIDACION`? (el Líder sugiere aceptar el recorte ahora y cambiarlo en la Sesión 4).
- **M-UI-01:** la ronda 5 de UI salió directo de los dos informes, sin plan nuevo.
- **M-UI-02:** las teclas del PIN se anuncian como «botón» al lector de pantalla (solo semántica, mismo toque). Se revierte quitando 2 líneas si prefieres paridad estricta.
- Retoques triviales de texto/comentarios (CLAUDE.md §6), declarados en cada `-cambios.md`.

## 5 · Antes de la demo (martes 1 de diciembre)

1. **Ensaya la demo en el emulador Android.** Ningún agente pudo usar un dispositivo, lector de pantalla ni teclado físico, y el sandbox de Codex nunca pudo ejecutar Flutter (los 219 verdes son de Auditor-Claude, del Carpintero y míos).
2. **En modo `FAKE_API` no muestres un pago rechazado**: el modo demo muestra una comisión hipotética en el rechazo (residual R0-4b; no se tocó la FakeApi por tu regla).
3. **Orden de la demo** sigue siendo el de U-33 (pagar TDC y crear regla/nómina antes de «Avanzar 1 día»).

## 6 · Commit y push (lo haces tú)

Estás en `C:\dev\Fintech`, rama `s3-entrega`, una sola carpeta. Hay ~7,7 MB de cambios sin commit (ningún archivo pasa de 0,4 MB) sobre el commit local `34a940c`.

**Decisión previa (goldens):** el commit local `34a940c` ya incluye 37 PNG de referencia de pruebas (`mobile/ahorra_mas_app/test/capturas/goldens`, 4,95 MB). El Líder recomendaba no versionarlos. Si quieres quitarlos del repo (sin borrarlos del disco), agrega antes del commit: `git rm -r --cached mobile/ahorra_mas_app/test/capturas/goldens`. Si te da igual, déjalos.

En **cmd**:

```bat
chcp 65001
cd /d C:\dev\Fintech
git branch --show-current
git status
git add -A
git commit -m "Sesión 3: rediseño UI Libreta (rondas 3-5), R-02 texto externo sin PAN y ronda 4 del barrido de CI"
git push
```

- `git branch --show-current` debe decir `s3-entrega`. Si dice otra cosa, **no sigas** y avísame.
- `git status` no debe mostrar nada de `backend/data` (está ignorado).
- El push sube **dos commits**: `34a940c` (UI R0–R3 y rediseño) y el nuevo.

**Después del push**, dime «listo» y reviso Actions con `gh` (deben salir verdes `ci` —núcleo, simuladores, Flutter, evaluación IA— y `devsecops` —SAST, SCA, secretos, DAST). Si algo falla, lo trato como hallazgo real. Si el job de evaluación IA vuelve a fallar por `429 Too Many Requests` de Maven Central, es el límite temporal del repositorio: se relanza solo ese job.

## 7 · Pendiente del equipo (sin cambios desde ayer)

Columna «Integrante» de la bitácora de IA, revisión humana de los 30 textos (`2026-11-26-s3-evidencias/ia/muestra-revision-humana.csv`), PDFs `S3_EquipoD_*`, y la carpeta vacía `C:\dev\Fintech-s3fix` (bórrala cuando no tengas una ventana abierta dentro).
