# Ahorra+ · Auditoría externa de Puntos U-26b

**Fecha** 2026-11-27 · **Veredicto vigente** `APROBADO` · **Hallazgos abiertos** 0.

### Alcance y contexto leído

- `AGENTS.md`, `CLAUDE.md` §4.2, §4.3, §4.9 y §4.10, `README.md`, `PRODUCT.md`, `DESIGN.md`, `docs/arquitectura.md` §5 (R-01, R-10 y R-21), `docs/contrato-api.md` §5 y `docs/contrato-simuladores.md`. Consulté el concepto de puntos con ledger inmutable, OpenAPI M6 y la partida doble en el plan de certificación.
- `2026-11-26-s3-plan.md`, `2026-11-26-s3-decisiones.md:93,99-100,118` y `2026-11-26-s3-puntos-cambios.md:1-89`. La decisión U-26b fija el alcance específico. Revisé el evento del Cofre, el cálculo de puntos, el puerto de acreditación, el adaptador JDBC, la migración y las pruebas del recorrido.
- SHA-256 idéntico entre árbol de trabajo y `snap-lote-codex` para `OyentesPuntos.java`, `Montos.java`, `TextoBonoRachaTest.java` y `.semgrep/ahorra.yml`.

### Evidencia ejecutada

| Comando o control | Resultado |
|---|---|
| `mvnw.cmd -o -B test -Dtest=CalculadoraKpisTest,TextoBonoRachaTest,DetectorPanTest` en `snap-lote-codex/backend` | **2/2** de `TextoBonoRachaTest`, 22/22 en total, sin fallos, errores ni omitidos. Las pruebas de Puntos fijan los cuatro tramos, el relleno y los extremos de `int`. `TextoBonoRachaTest.java:14-30`. |
| `mvnw.cmd -o -B test -Dtest=ArquitecturaTest` en el mismo snapshot | **6/6**, sin fallos, errores ni omitidos. |
| Revisión estática de la regla `ahorra-r01-dinero-en-punto-flotante` | Las ramas de tipos, literales, operaciones y conversiones flotantes de `.semgrep/ahorra.yml:21-119` carecen de una expresión coincidente en el camino nuevo de `OyentesPuntos.java:30-42` y `Montos.java:34-43`. Verifiqué el corte archivado de la mesa con 0 resultados y 0 errores y el control M-P1 con 1 resultado R-01 en `OyentesPuntos.java:42`, en `2026-11-26-s3-evidencias/puntos/puntos-semgrep-{corte,control-M-P1}.json.txt:1`. |
| PostgreSQL, Docker/Semgrep, suite completa, OE4, simuladores, Flutter y E2E | **NO EJECUTADO por Codex**. El encargo limita la ejecución a pruebas sin BD. La prueba JDBC y el corte Semgrep se respaldan con evidencia archivada de la mesa. `kpis-r2-y-puntos-backend-mvnw-test-suite-completa.log.txt:736-738,968-971` registra 6/6 de integración SQL y 2/2 de texto, con 260 casos, 0 fallos, 0 errores y 1 omitido en total. |

### Hallazgos e invariantes

| Regla | Estado | Evidencia |
|---|---|---|
| R-01, U-26b y es-VE | **Conforme** | `OyentesPuntos.java:30-42`, `Montos.java:34-43`, `TextoBonoRachaTest.java:14-30`. |
| R-10, R-21 e idempotencia | **Conforme por diff y lectura** | `ServicioPuntos.java:53-55,64-73`, `TransaccionPuntos.java:38-48`, `PersistenciaPuntosJdbc.java:73-92`, `V7__puntos.sql:52-96`. |

`Montos.formatearMultiplicador` amplía a `long` antes de `Math.abs` y obtiene la parte entera y los centésimos con división y módulo enteros. Produce `×1,00`, `×1,25`, `×1,50` y `×2,00`. `OyentesPuntos.alAportar` pasa esa cadena como descripción. Conserva `e.bonoRacha()`, el concepto `racha`, el filtro de bono positivo y la clave `aporte:<id>:racha`. `PuntosPorAporte.java:20-23` y `EventosCofre.java:12-13` mantienen el cálculo y el evento enteros.

La transferencia genera el débito y el crédito por la misma cantidad y el JDBC inserta la descripción en la cabecera. Los triggers de V7 protegen los asientos históricos y comprueban la partida doble. La prueba PostgreSQL existente fija **16 puntos en total, 13 base y 3 de racha**, y la nueva aserción exige `Bono de racha ×1,25` en la fila correspondiente. `PersistenciaSqlLiteralIntegracionTest.java:149-158`.

### Condiciones para aprobar

U-26b queda aprobado sin correcciones pendientes. La confianza es alta para el formato, la aritmética y el examen estático. La confianza en la escritura efectiva del ledger es reducida por el alcance de ejecución externa sin PostgreSQL.
