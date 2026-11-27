# 2026-11-26-s3 · Instrucciones de push para el usuario (U-29)

Preparado por la mesa el 2026-11-27 ~15:30 y **confirmado a las 16:18 tras el cierre global definitivo**. **El commit y el push los hace el usuario.** Ningún agente hizo commit ni push.

## 1 · Antes de subir

1. El **cierre global del Líder** ya es definitivo (`docs/auditorías/2026-11-26-s3-cierre.md`). El árbol quedó congelado con la huella de cierre `evidencias/h17/h17-arbol-sha256-cierre.txt` (sha256 `19f740e75031fbdc025a10494ac700c088fe3588cc3d1f8fa17bc531431a0ab0`, 513/513 OK verificado por la mesa a las 16:18). Puedes comprobar que nada cambió con `sha256sum -c "docs/auditorías/2026-11-26-s3-evidencias/h17/h17-arbol-sha256-cierre.txt"` (en Git Bash) antes de hacer commit.
2. Revisa `git status`. Hoy hay ~45 archivos modificados y ~35 rutas nuevas (código, pruebas, migraciones V11/V12, `.github/`, `.semgrep/`, `.zap/`, `.gitleaks.toml`, `.gitattributes`, scripts, `docs/auditorías/` con ~600 archivos / ~28 MB de evidencias; ningún archivo supera 5 MB).
3. Decisiones tuyas, no de los agentes:
   - **`.gitignore`**: tiene cambios tuyos (ignora `CLAUDE.md` y `AGENTS.md`). Súbelo o no según prefieras; los agentes no lo tocaron.
   - **`docs/Instrucciones_Proyecto_Fintech_IA_Alumnos_1.pdf`**: está sin rastrear; decide si va al repo.
   - **`Documentos/~$orra+ - Plan de certificacion.docx`**: es un archivo temporal de Word que ya estaba versionado desde antes; conviene borrarlo del repo (`git rm --cached`) — los agentes no tocan `Documentos/`.
   - **`backend/data/`** está ignorado y NO debe subirse (tu BD local, ahora en v12 tras el incidente documentado).

## 2 · Push sugerido (a una rama, no a `main`)

```bash
cd C:\dev\Fintech
git checkout -b s3-entrega
git add -A            # o selecciona; revisa que no entre backend/data ni nada personal
git status            # revisa la lista
git commit -m "Sesión 3: MVP seguro con IA integrada (IA evaluada, DevSecOps, TLS/llaves, conciliación endurecida, KPIs/puntos enteros, Idempotency-Key UUID)"
git push -u origin s3-entrega
```

## 3 · Qué revisar en GitHub Actions

En la pestaña **Actions** del repo `SimonManjoud/AhorraMas`, para la rama `s3-entrega`:

| Workflow | Jobs que deben salir en verde | Qué demuestra |
|---|---|---|
| `ci.yml` | núcleo (`./mvnw -B verify`), simuladores, app Flutter | Build + 270/31/67 pruebas en CI |
| `devsecops.yml` | `sast` (Semgrep, reglas propias), `sca` (SBOM CycloneDX + Trivy), `secretos` (Gitleaks historial + árbol), `dast` (ZAP baseline/autenticado) | Los 4 controles del curso (SAST, SCA, secretos, DAST) ejecutados en CI |

Comprueba además:
- El **artefacto de Gitleaks** contiene solo archivos `*.sarif` (sin copia del árbol) — es la corrección E-12.
- Ningún log muestra la API key de ZAP ni tokens (E-18).

## 4 · Después

Comparte con la mesa el **enlace del run** (o los logs/capturas) para archivarlo como evidencia en `docs/auditorías/2026-11-26-s3-evidencias/devsecops/actions/` y cerrar el último `PENDIENTE (Ola 3)` de R8. Si algún job falla, pásame el log: lo trataremos como hallazgo real (sin silenciarlo).
