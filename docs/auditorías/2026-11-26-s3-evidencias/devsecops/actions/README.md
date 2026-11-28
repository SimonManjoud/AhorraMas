# Evidencia · GitHub Actions en `s3-entrega` (Ola 3)

Archivado por la mesa el 2026-11-28 con `gh run view --json` (metadatos reales de GitHub; los JSON están junto a este archivo).

| Workflow | Run | Commit | Intento | Resultado |
|---|---|---|---|---|
| `ci` | [46099338046](https://github.com/SimonManjoud/AhorraMas/actions/runs/46099338046) | `869e586` | 2 | ✅ success |
| `devsecops` | [46099338094](https://github.com/SimonManjoud/AhorraMas/actions/runs/46099338094) | `869e586` | 1 | ✅ success |

**Jobs de `ci`:** Núcleo (mvnw verify · ArquitecturaTest · OE4) ✅ · Simuladores ✅ · App Flutter (analyze + test) ✅ · Evaluación de IA contra el LLM simulado ✅ · Entrega ⏭ (solo corre en `main`, por diseño: `if: github.ref == 'refs/heads/main'`).

**Jobs de `devsecops`:** SAST (Semgrep CE + reglas propias) ✅ · SCA + SBOM (CycloneDX + Trivy) ✅ · Secretos (Gitleaks, historial completo) ✅ · DAST (OWASP ZAP, API autenticada + baseline del backoffice) ✅.

**Intento 1 de `ci`:** falló solo el job de Evaluación de IA por `429 Too Many Requests` de Maven Central al resolver `spring-modulith-bom:2.1.2` (límite temporal del repositorio, no un fallo de pruebas). El intento 2 pasó sin cambios de código.

**Antecedente:** el run del commit `b36bd99` (46084248622 / 46084248607) falló por 6 pruebas de `SinPanIntegracionTest` (falso positivo en Linux por la fracción de 9 dígitos de `OffsetDateTime`) y por un `chmod -R` en el job DAST. Corregido en el paquete `docs/auditorías/2026-11-27-ci-*`.

**Pendiente:** el próximo push (UI Libreta + R-02 + ronda 4 de CI) debe repetir este verde; su run se archiva aquí.
