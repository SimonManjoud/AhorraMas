# Ahorra+ - MVP

**Impulsa Tech, C.A.** — Simón Manjoud, Sebastián Pérez, Andrés De Quintal

Ahorra+ consolida en bolívares y dólares (tasa oficial BCV) las cuentas multibanco de una persona,
automatiza su ahorro en divisas y paga tarjetas de crédito banco a banco, **sin custodiar fondos ni
pedir claves bancarias**. Incluye el módulo nuevo **Cofre Protector** (Ruta del día, racha con días
colchón, Espejo de Impacto y Sello de compromiso).

| Carpeta | Qué es |
|---|---|
| `backend/` | Núcleo: **monolito modular** Java 21 + Spring Boot 4.1, **hexagonal** por módulo, PostgreSQL (Flyway), Spring Modulith |
| `mobile/ahorra_mas_app/` | App **Flutter** (Material 3, Riverpod, go_router) |
| `mocks/simuladores/` | **Simuladores** de los sistemas externos: bancos (Open Banking OAuth2), suiche interbancario, BCV, plataformas cripto, KYC, LLM y notificaciones |
| `docs/` | `arquitectura.md` (decisiones, C4 → código, reglas R-01…R-23), `contrato-api.md` (app ↔ núcleo), `contrato-simuladores.md` (núcleo ↔ externos) |
| `scripts/` | `prueba_e2e.py` (prueba de punta a punta contra los servicios en ejecución), `devsecops_local.sh` (SAST, secretos, SCA, SBOM y DAST locales), `generar_certificado_dev.sh` (certificado del perfil `tls`) |
| `tablero-kpis/` | **Tablero de KPIs del prototipo** (tasa de aprobación, latencia p95, TPS, tasa de reversos): HTML/JS sin dependencias, modo demo y modo en vivo contra `GET /api/v1/backoffice/kpis` |
| `Documentos/` | Documento de concepto y modelos C4 |
| `docs/auditorías/` | Evidencia de la **Sesión 3** (MVP seguro con IA): planes, entregas, auditorías, cierres, STRIDE/OWASP, protección de datos, model card y bitácora de IA, con los logs y JSON reales en `2026-11-26-s3-evidencias/` |

## Arranque rápido (sin instalar PostgreSQL ni Docker)

Requisitos: **Java 21**, **Flutter 3.4x**. Maven no hace falta (se incluye `mvnw`).

```bash
# 1) Simuladores de sistemas externos  →  http://localhost:8090  (consola con los OTP y el suiche)
cd mocks/simuladores && ./mvnw spring-boot:run

# 2) Núcleo (perfil "local": PostgreSQL 17 embebido real + modo demo)  →  http://localhost:8080
#    (sin SPRING_PROFILES_ACTIVE, el perfil Maven demo-local-por-defecto activa "local")
cd backend && ./mvnw spring-boot:run

# 3) Comprobar todo de punta a punta
python scripts/prueba_e2e.py

# 4) Tablero de KPIs del prototipo  →  http://localhost:8070  (modo demo sin backend; "En vivo" con admin@ahorramas.test / demo)
cd tablero-kpis && python -m http.server 8070

# 5) App móvil
cd mobile/ahorra_mas_app
flutter run                                   # contra el núcleo (emulador Android usa 10.0.2.2)
flutter run --dart-define=FAKE_API=true       # demo sin backend (V-12345678 / PIN 1234)
```

En Windows usa `mvnw.cmd`. Los datos del perfil local quedan en `backend/data/` (bórrala para empezar de cero).

**Emulador Android o teléfono físico**: la app abre la "banca en línea" del banco simulado en el
navegador del teléfono, que debe poder llegar a los servicios. Arranca el núcleo con
```bash
AHORRA_SIMULADORES_URL_PUBLICA=http://10.0.2.2:8090 AHORRA_URL_PUBLICA=http://10.0.2.2:8080 ./mvnw spring-boot:run
```
(o la IP de tu PC en la red local para un teléfono físico, junto con `--dart-define=API_BASE_URL=http://<IP>:8080/api/v1`).

### Con Docker (PostgreSQL real)

```bash
docker compose up --build
```

### Seguridad de la configuración (Sesión 3)

* **Llaves obligatorias fuera de los perfiles de desarrollo.** El perfil base no trae secretos. Fuera de `local`, `docker` y
  `test` hay que definir `AHORRA_JWT_SECRETO`, `AHORRA_CLAVE_PII`, `AHORRA_CLAVE_INDICE`, `AHORRA_CLAVE_BOVEDA` (Base64),
  `AHORRA_HUELLA_MTLS` y, si no se usa la BD embebida, `AHORRA_DB_URL`/`AHORRA_DB_USER`/`AHORRA_DB_PASSWORD`. El núcleo
  **no arranca** si falta alguna, si es débil (menos de 32 bytes o sin material aleatorio) o si es una de las publicadas en el
  repositorio. Genera una llave con `openssl rand -base64 48`. Los valores de desarrollo solo existen en `local` y `docker` (son públicos: nunca en producción).
* **TLS opt-in (perfil `tls`).** `bash scripts/generar_certificado_dev.sh` crea un certificado autofirmado de desarrollo en
  `backend/data/tls/`; luego `cd backend && ./mvnw spring-boot:run -Dspring-boot.run.profiles=local,tls` sirve HTTPS en
  `https://localhost:8443` (solo TLS 1.3 y 1.2 con suites AEAD). La demo por defecto sigue en HTTP 8080.
* **`Idempotency-Key` = UUID canónico.** Todo pago de TDC exige la cabecera con un UUID en minúsculas (`8-4-4-4-12`); otra forma
  ⇒ `400 IDEMPOTENCY_KEY_INVALIDA`. La app genera uno por intento y lo reutiliza en los reintentos.
* Modelo de amenazas, protección de datos y riesgos residuales aceptados: `docs/auditorías/2026-11-26-s3-stride-owasp.md` y
  `docs/auditorías/2026-11-26-s3-proteccion-datos.md`.

## Demo guiada

1. **Registro** en la app (cualquier cédula; terminada en `666` → rechazo por listas de sanciones; terminada en `000` → prueba de vida fallida) y KYC (cédula + selfie).
2. **Vincular bancos** (selección múltiple): se abre la banca del simulador; escribe cualquier usuario/clave *allí* y pulsa *Autorizar*. Ahorra+ nunca la ve.
3. **Inicio**: posición global en Bs y USD a la tasa BCV del día.
4. **Cofre**: crea una meta ("Viaje en marzo, $300") → *Ruta del día* ("Hoy toca apartar $2,30…") → aparta la cuota en un toque → racha y puntos. Activa una regla de *10 % de cada ingreso* (PIN) e inyecta una nómina desde la consola del simulador (`http://localhost:8090`) → sincroniza → aporte automático. Sella una parte; si retiras lo sellado, pierdes la racha (no el dinero).
5. **Pagar TDC**: confirma el titular, PIN + OTP (el OTP aparece en la app en modo demo y en la consola del simulador). Montos de prueba según los **céntimos**:

   | Termina en | Escenario |
   |---|---|
   | `,13` | el suiche tarda (timeout) → *en proceso* → se consulta con la misma referencia → aplicado |
   | `,51` | rechazo por fondos insuficientes (sin débito ni comisión) |
   | `,77` | el emisor rechaza la captura → reverso |
   | `,99` / `,98` | diferencia / faltante en la conciliación → reverso + caso en backoffice |

6. **Más → Ajustes → Avanzar 1 día** (modo demo), **siempre al final**: cierre del día → días colchón y conciliación de los pagos
   del día (archivo del suiche con hash SHA-256). *Por qué al final:* el suiche simulado usa el reloj real y el núcleo el reloj
   demo, así que un pago hecho después de avanzar no aparece en el archivo del suiche y la conciliación lo reversa.
   Por lo mismo, crea la regla del 10 % e inyecta la nómina (paso 4) **antes** de avanzar el día: una regla creada **después** de
   avanzar vale desde el día demo y descarta la nómina, que llega fechada con el reloj real (una regla creada antes del avance sí
   la toma).
7. **Backoffice**: `http://localhost:8080/backoffice/` — operadores `soporte@`, `conciliacion@`, `cumplimiento@`, `admin@ahorramas.test`, clave `demo`. Pagos, conciliación (hash SHA-256 del archivo del suiche), casos, alertas AML → ROS a la UNIF, límites y auditoría con cadena de hashes.

## Pruebas

```bash
cd backend && ./mvnw test                                  # 270 pruebas (1 omitida): arquitectura, dominio, integración y OE4 (500 transacciones)
cd mocks/simuladores && ./mvnw test                        # 31 pruebas de los simuladores
cd mobile/ahorra_mas_app && flutter analyze && flutter test  # 219 pruebas de la app (1 omitida: capturas bajo demanda)
python scripts/prueba_e2e.py                               # 35 pasos de punta a punta (servicios arriba, BD nueva)
cd mobile/ahorra_mas_app && flutter test --tags capturas --run-skipped --update-goldens test/capturas   # capturas bajo demanda
```

Cifras de la verificación integrada final de la Sesión 3 (2026-11-27): núcleo 270 ejecutadas, 0 fallos, 0 errores, 1 omitida
(`EvaluacionLlmVivoTest`, que necesita `-Dahorra.eval.llm-url`); simuladores 31/0; Flutter 67, `flutter analyze` sin
problemas; E2E 35/35 con Flyway V1…V12 sobre una BD vacía. Logs en `docs/auditorías/2026-11-26-s3-evidencias/h17/` y detalle en
`docs/auditorías/2026-11-26-s3-h17-verificacion.md`. La verificación la ejecutó el equipo de agentes y Auditor-Claude la reprodujo de forma independiente con las
mismas cifras (`docs/auditorías/2026-11-26-s3-h17-auditoria-claude.md`); Codex la auditó
(`docs/auditorías/2026-11-26-s3-h17-auditoria-codex.md`).

### Evaluación del asistente de IA

```bash
# con los simuladores arriba en 8090
cd backend && ./mvnw -B test -Dtest=EvaluacionLlmVivoTest,EvaluacionGuardrailSalidaTest -Dahorra.eval.llm-url=http://localhost:8090
```

Las suites del núcleo y de los simuladores regeneran además el dataset sintético `gen-1.0`, las métricas del clasificador, el
payload seudonimizado y la guardia PII en `target/evaluacion-ia/`; con el comando de arriba se completan las 15 salidas, que se
comparan byte a byte con `docs/auditorías/2026-11-26-s3-evidencias/ia/`. Resultados, límites y sesgos:
`docs/auditorías/2026-11-26-s3-model-card.md` y `docs/auditorías/2026-11-26-s3-evaluacion-ia.md`.

### CI y DevSecOps

```bash
bash scripts/devsecops_local.sh [--sin-maven] [--sin-dast] [--archivar-en <carpeta>]   # Git Bash en Windows; requiere Docker
```

Corre con imágenes de versión y digest fijos: actionlint, Semgrep (reglas del registro + 4 reglas propias en `.semgrep/` y un
corte que bloquea R-01, SQL concatenado y PII en logs), Gitleaks (historial y árbol del próximo push), Trivy (dependencias,
Dockerfiles, SBOM CycloneDX e imágenes construidas) y ZAP (API autenticada con una sesión de demo y baseline de
`/backoffice/`). Sale con 0 (OK), 1 (hallazgos) o 2 (evaluación incompleta) y deja `target/devsecops/resumen.txt`. La corrida
completa de la Sesión 3 dio **exit 0** (`docs/auditorías/2026-11-26-s3-evidencias/devsecops/ola3/corrida-2/resumen.txt`).
Los mismos controles están en `.github/workflows/ci.yml` y `devsecops.yml`; su ejecución en **GitHub Actions** está
**`PENDIENTE (push)`**: el push lo hace el usuario (U-29).

`ArquitecturaTest` verifica los límites del monolito modular (Spring Modulith), las capas
hexagonales (ArchUnit) y que el dominio no use punto flotante para dinero; genera la documentación de
módulos en `backend/target/spring-modulith-docs`.

> Simulación académica: Ahorra+ no cuenta con autorización de SUDEBAN; los bancos, el suiche, el BCV
> y los demás sistemas externos son simulados. El Espejo de Impacto y el asistente de IA son
> informativos y no constituyen asesoría financiera.
