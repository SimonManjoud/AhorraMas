# 2026-11-26-s3-puntos · Cierre del Líder: texto del bono de racha sin punto flotante (U-26b)

| Campo | Valor |
|---|---|
| Paquete | U-26b: `OyentesPuntos.java:36` dejaba de usar `double` y pasaba a formato es-VE en el texto del bono que se escribe en el ledger de puntos. Entrega: `2026-11-26-s3-puntos-cambios.md`. No hay `-puntos-plan.md`: el alcance lo fija U-26b |
| Auditorías | Codex: **APROBADO** (0 abiertos) · Auditor-Claude: **APROBADO CON OBSERVACIONES** (0 CRÍTICO · 0 ALTO · 0 MEDIO · 1 BAJO · 4 INFO) |
| **Veredicto del ciclo** | **APROBADO CON OBSERVACIONES (doble)** |
| Autor | Líder (subagente Claude). No edité código. El único archivo que escribí es este |
| Fecha | 2026-11-27 |

## 1 · Contexto leído y verificación propia

- `CLAUDE.md` §4.2 (R-01), §4.3 (R-10) y §4.9 (es-VE); `-decisiones.md` U-26 y U-26b.
- La entrega y las dos auditorías, completas.
- **Código verificado:**
  - el diff es solo el texto: `Montos.formatearMultiplicador` (`compartido/dominio/Montos.java:38`) y `OyentesPuntos.textoBonoRacha`. Los **puntos** acreditados siguen saliendo de `e.bonoRacha()` (entero), y el concepto y la clave `aporte:<id>:racha` no cambian;
  - `mobile/ahorra_mas_app/lib/features/puntos/presentation/puntos_screen.dart:138` pinta `m.descripcion` en el historial de puntos: **confirmo P-01**.
- **Ejecución que pondero:**
  - **Auditor-Claude:** suite 260/0/0/1 (OE4 y `ArquitecturaTest` incluidos); 5 mutantes muertos; corte Semgrep R-01 con 0 hallazgos y su control negativo con exit 1; `semgrep --test` 4/4; E2E 34/34 con las mismas cifras de puntos (+12 y 48).
  - **Codex:** pruebas sin BD y revisión de código. PostgreSQL, Semgrep y E2E: NO EJECUTADO; los cubre la ejecución de Auditor-Claude y la evidencia archivada.
- **No hay desacuerdo:** Codex no reportó P-01, que es documental.

## 2 · Hallazgos y resolución

| ID | Origen | Severidad | Resolución |
|---|---|---|---|
| P-01 | AC | BAJO | La entrega (§6.2) dice que la app no muestra el texto. **Sí lo muestra** (`puntos_screen.dart:138`). En el historial convivirán las filas viejas inmutables (`x1.25`, `x2.0`; R-10, no se reescriben) con las nuevas (`×1,25`). **Acción:** el Carpintero-C corrige la frase de §6.2 de `-puntos-cambios.md` (es solo texto), y R8 lo anota como una consecuencia aceptada del ledger inmutable |
| P-02 | AC | INFO | Hay dos notaciones del multiplicador en la app: `×1,50` (texto del ledger) y `1,5x` (pantalla de Racha, `dinero.dart:76-83`). Unificar es una decisión de UX para S4, porque toca la app |
| P-03 | AC | INFO | La regla Semgrep R-01 es heurística por sufijo y no ve un `double` intermedio con un nombre sin sufijo. Se une al R3-02 de DevSecOps en R8 |
| P-04 | AC | INFO | `formatearMultiplicador` no pone separador de miles. Es inalcanzable (`V6:84`, `≥ 100`), pero el método es público en el kernel. Límite declarado |
| P-05 | AC | INFO | `prueba_e2e.py:164` imprime `x1.0` con float. Es un script de prueba, no dominio ni ledger. Cosmético |

**Bloqueantes: ninguno.** El corte `sast` queda **en verde** respecto de U-26b: 0 hallazgos, verificado por Auditor-Claude con su control negativo. Esto cumple la condición 5 de `-devsecops-cierre.md` §11.3, que queda pendiente solo de la corrida oficial de la Ola 3.

## 3 · Lo que pasa a R8

1. **R-01 / es-VE en el ledger de puntos:** el texto del bono ya es entero y es-VE (`×1,25`). Las transacciones anteriores conservan `x1.25`, porque el ledger es inmutable (R-10), así que el historial de la app mostrará los dos formatos (P-01).
2. **P-02:** la notación del multiplicador no es la misma en las dos pantallas de la app (S4, UX).
3. **P-03:** el límite heurístico de la regla Semgrep R-01, junto a R3-02 de DevSecOps.
4. **P-04:** el rango del formateador, declarado.

## 4 · Veredicto

**APROBADO CON OBSERVACIONES (doble).** Queda pendiente la corrección de texto de P-01 en la entrega. La condición común es H-17.
