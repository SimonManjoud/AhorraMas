# 2026-11-27-ci · Fallo de GitHub Actions en `s3-entrega` (commit b36bd99)

Registro de la mesa. Trabajo en la copia de trabajo aparte `C:\dev\Fintech-s3fix` (git worktree, rama `s3-entrega`), para no mezclarlo con el ciclo de UI (`ui-mejoras`, en `C:\dev\Fintech`).

## Hechos (logs reales en `2026-11-27-ci-evidencias/`)

- Run `ci` 46084248622: job **Núcleo** falla — `Tests run: 270, Failures: 6, Errors: 0, Skipped: 1`. Las 6 fallas están en `SinPanIntegracionTest`: el barrido de PAN encuentra `public.event_publication.serialized_event` incluso después de revertir (rollback) la inyección del control positivo, o sea, el valor ya estaba en el outbox antes de la prueba. En local (Windows) pasaban 270/270: el orden de clases de surefire en Linux difiere.
- Run `devsecops` 46084248607: job **DAST** falla en "ZAP baseline del backoffice" por `chmod: changing permissions of 'target/devsecops/trivy-imagen-*.json': Operation not permitted` (archivos de dueño root creados por el contenedor de Trivy; `bash -e` aborta). ZAP no llegó a correr: no es un hallazgo de ZAP.
- Verdes: App Flutter, Simuladores, Gitleaks, Semgrep, SCA+SBOM. Saltados por dependencia: Evaluación IA, Entrega.

## Decisiones del usuario

| ID | Decisión | Fuente |
|---|---|---|
| CI-01 | Se autoriza tocar backend y CI para corregir el fallo ("puedes tocar el back ya que el cicd no pasó, olvida mi anterior instrucción"). | Usuario, 2026-11-27 |
| CI-02 | Corrección en worktree aparte sobre `s3-entrega`, con Carpintero + Auditor-Claude ∥ Codex; el commit/push lo hace el usuario (U-29). | Usuario, pregunta de la mesa |
| CI-03 | Las rutas de producción con texto externo sin depurar hacia outbox/casos (H-02 de Codex, confirmado por el Líder en `2026-11-27-ci-cierre.md`) se **corrigen antes de la entrega del domingo 2026-11-29** en un paquete aparte `2026-11-27-r02-texto-externo` (mismo worktree, después de la ronda 2 de CI), con doble auditoría. No se aceptan como residual. | Usuario, pregunta de la mesa |
