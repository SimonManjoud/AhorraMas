# Contrato de los simuladores (mocks) — Ahorra+ MVP

Los sistemas externos del C4 se reemplazan en el MVP por **un solo servicio Spring Boot**
ubicado en `mocks/simuladores` (puerto **8090**). El núcleo (`backend/`) solo los consume a
través de sus adaptadores de salida (capa anticorrupción / Hub de integraciones).

Convenciones (iguales que el núcleo):

* JSON camelCase. Montos **siempre enteros en céntimos** (`...Cts`, `long`). Nunca `double`.
* Tasas: `valorBsX10000` = Bs por 1 USD × 10⁴ (ej. 301,37 Bs/USD → `3013700`).
* Fechas `yyyy-MM-dd`; fecha-hora ISO-8601 con offset (`2026-11-04T10:15:30-04:00`), zona `America/Caracas`.
* Errores: `{"codigo": "TEXTO_MAYUS", "mensaje": "..."}` con el status HTTP adecuado.
* Datos **deterministas**: misma cédula ⇒ mismas cuentas/tarjetas (semilla = hash de la cédula).
  El estado mutable (saldos tras débitos, operaciones del suiche, notificaciones) vive en memoria.
* **Reloj real:** los simuladores fechan todo con el reloj del sistema (`America/Caracas`, `comun/Tiempo.java`) y **no siguen el
  reloj demo del núcleo** ("Avanzar 1 día"). Por eso, en la demo, un pago hecho después de avanzar el día no aparece en el
  archivo de liquidación de ese día y se reversa, y un movimiento inyectado con el control demo queda fechado antes de la
  vigencia de una regla creada después del avance (AC-08, H17-C1; demo reordenada por U-33).

---

## 1. BCV — tasa oficial e inflación

| Método | Ruta | Respuesta |
|---|---|---|
| GET | `/bcv/tasas/hoy?moneda=USD` | `Tasa` |
| GET | `/bcv/tasas?moneda=USD&desde=2026-09-01&hasta=2026-11-04` | `Tasa[]` (una por día, ascendente) |
| GET | `/bcv/inflacion?anio=2026&mes=10` | `Inflacion` (404 si el mes no está publicado) |
| GET | `/bcv/inflacion?desde=2026-01` | `Inflacion[]` |

```json
// Tasa
{"moneda": "USD", "fecha": "2026-11-04", "valorBsX10000": 4987321,
 "fuente": "BCV", "fechaHoraPublicacion": "2026-11-04T08:00:00-04:00"}
// Inflacion
{"anio": 2026, "mes": 10, "variacionMensualPb": 1240, "fechaPublicacion": "2026-11-03", "fuente": "BCV"}
```

* `moneda` admite `USD` y `USDT` (USDT = misma tasa que USD).
* Serie generada: 301,37 Bs/USD el 2025-12-31 y devaluación compuesta ≈ 0,18 %/día
  (con ruido determinista por fecha). Fines de semana repiten la tasa del viernes.
* Inflación mensual determinista entre 800 y 1 800 pb (8 %–18 %). El mes en curso no está publicado.
* Control demo: `POST /simulador/bcv/tasa-hoy {"valorBsX10000": 5100000}` fuerza la tasa del día.

## 2. Instituciones (bancos y plataformas cripto) — Open Banking simulado

Catálogo fijo (códigos ficticios, **no** son bancos reales):

| codigo | nombre | tipo | tipoPlataforma |
|---|---|---|---|
| `0901` | Banco Ávila | banco | — |
| `0902` | Banco Orinoco | banco | — |
| `0903` | Banco Catatumbo | banco | — |
| `0904` | Banco Roraima | banco | — |
| `C001` | CriptoAndes Exchange | plataforma_cripto | exchange |
| `C002` | Billetera Tepuy | plataforma_cripto | billetera |

`GET /ob/instituciones` → `[{"codigo","nombre","tipo","tipoPlataforma"}]`

### 2.1 OAuth2 (authorization code). Ahorra+ nunca ve las claves.

1. `GET /ob/{codigo}/oauth/authorize?client_id=ahorra-mas&redirect_uri=<url>&state=<opaco>&scope=<scopes>&login_hint=<V12345678>`
   → **HTML** que simula la banca en línea de la institución: muestra nombre del banco, el
   alcance pedido en lenguaje simple, un campo "usuario/clave del banco" (no se valida, cualquier
   valor sirve; nunca sale del simulador) y botones **Autorizar** / **Rechazar**.
   * Autorizar → `302` a `redirect_uri?code=<code>&state=<state>`
   * Rechazar → `302` a `redirect_uri?error=access_denied&state=<state>`
   * Scopes: `saldos:leer`, `movimientos:leer`, `debito:tdc`. Una institución `plataforma_cripto`
     **rechaza** `debito:tdc` (`400` `ALCANCE_NO_PERMITIDO`).
2. `POST /ob/{codigo}/oauth/token` (`application/x-www-form-urlencoded`):
   `grant_type=authorization_code&code=..&redirect_uri=..&client_id=ahorra-mas`
   → `{"access_token":"..","token_type":"Bearer","expires_in":7776000,"scope":"saldos:leer movimientos:leer"}`
   El código es de un solo uso (`400 CODIGO_INVALIDO` si se reutiliza).
   El header `X-Client-Cert-Fingerprint` simula mTLS; si falta → `401`.
3. `POST /ob/{codigo}/oauth/revoke` form `token=..` → `200 {}`

### 2.2 Datos (Bearer `access_token`; `401 TOKEN_INVALIDO` si está revocado o no existe)

| Método | Ruta | Respuesta |
|---|---|---|
| GET | `/ob/{codigo}/cuentas` | `Cuenta[]` |
| GET | `/ob/{codigo}/cuentas/{refCuenta}/saldo` | `Saldo` |
| GET | `/ob/{codigo}/cuentas/{refCuenta}/movimientos?desde=2026-10-01` | `Movimiento[]` |
| GET | `/ob/{codigo}/tarjetas` | `Tarjeta[]` (solo bancos; cripto → `[]`) |

```json
// Cuenta
{"refCuenta": "0901-AH-7f3a9c", "ultimos4": "4821", "tipo": "corriente|ahorro|divisas|billetera",
 "moneda": "VES|USD|USDT", "titular": "MARIA PEREZ"}
// Saldo
{"refCuenta": "0901-AH-7f3a9c", "moneda": "VES", "saldoCts": 1543022, "saldoDisponibleCts": 1500000,
 "fechaHora": "2026-11-04T10:00:00-04:00"}
// Movimiento
{"refMovimiento": "MV-0901-000123", "fechaHora": "...", "naturaleza": "credito|debito",
 "montoCts": 250000, "descripcion": "PAGO NOMINA", "clasificacionSugerida": "ingreso|gasto|transf_propia|pago_tdc"}
// Tarjeta (nunca PAN: solo alias opaco + últimos 4)
{"refTarjeta": "TDC-0902-91ab", "ultimos4": "7781", "titular": "MARIA PEREZ",
 "estadoCuenta": {"fechaCorte": "2026-10-28", "fechaLimitePago": "2026-11-12",
                  "saldoTotalCts": 18450000, "pagoMinimoCts": 1845000}}
```

* Cada banco genera 1–2 cuentas por cédula (al menos una en VES; ~50 % también `divisas` en USD).
  Cada plataforma cripto genera 1 cuenta `billetera` en `USDT`.
* Bancos `0902` y `0904` emiten una TDC al usuario.
* **Frontera de confianza (R-02):** el núcleo **descarta** (no guarda ni devuelve) toda tarjeta cuya `refTarjeta`, `titular`,
  `marca` o `ultimos4` contenga algo con forma de número de tarjeta, registra `TARJETA_EMISOR_DESCARTADA` en auditoría sin el
  valor y sigue con las demás. "Forma de número de tarjeta" (`DetectorPan`, ventanas deslizantes): en cada tramo de grupos de
  dígitos unidos por separadores cortos (1 a 3 caracteres entre espacio, punto, guion, barra, guion bajo y coma; las letras cortan
  el tramo pero no lo anulan), una ventana de 13 a 19 dígitos que pase Luhn y no sea solo ceros: cualquiera dentro de un grupo
  contiguo de 13 o más dígitos, y las que cruzan separadores solo si empiezan en un grupo de exactamente 4 dígitos (así empieza
  toda agrupación impresa: 4-4-4-4, 4-6-5…; por eso la referencia del suiche `S7B-AAAAMMDD-NNNNNN` no se marca). Solo se excluyen
  por forma exacta los UUID `8-4-4-4-12` y los tokens hexadecimales de 32, 40 o 64 caracteres (con alguna letra a-f). Es del
  lado seguro: una referencia numérica larga legítima puede descartarse (≈ 65 % de las `REF-` con 16 dígitos al azar; 0 % de
  UUID y SHA-256). Usa referencias como `TDC-0902-<hex>` con a lo sumo 12 dígitos seguidos. Los campos que no están en el contrato
  (p. ej. `numero`, `cvv`) se ignoran al deserializar.
* Movimientos: últimos 60 días; nómina (`ingreso`) los días 15 y último de cada mes y 6–12 gastos/mes.
* **Texto del banco (R-02, 2026-11-27-r02):** la `descripcion` del movimiento se guarda, se publica (`MovimientoRegistrado`), se
  notifica y se devuelve acotada a 200, sin caracteres de control y, si tiene forma de número de tarjeta (§ arriba), **reemplazada
  entera** por `[omitido: forma de PAN]`; el movimiento se registra igual. `refMovimiento` y `refCuenta` son llaves de protocolo
  (idempotencia y llamadas al banco): se guardan tal cual en su fila y nunca llegan a eventos, ledgers ni casos (residual R-O). Las
  descripciones del simulador nunca se marcan (medido: 0 %); una cuenta de 20 dígitos dentro de la descripción sí suele marcarse
  (95,67 % contigua, 68,22 % con guiones; R-M en `docs/arquitectura.md` §8).
* Control demo: `POST /simulador/ob/{codigo}/movimientos`
  `{"cedula":"V12345678","refCuenta":"..","naturaleza":"credito","montoCts":500000,"descripcion":"PAGO NOMINA","clasificacion":"ingreso"}`
  inyecta un movimiento (y ajusta el saldo) para disparar reglas de ahorro.

## 3. Suiche interbancario simulado

Todas las operaciones se identifican con `referencia` = clave de idempotencia del pago en
Ahorra+ (un UUID canónico: `8-4-4-4-12` hexadecimal en minúsculas, ver `contrato-api.md` Convenciones; U-31). Repetir una petición con la misma `referencia` **devuelve el mismo resultado** y nunca
duplica (idempotencia del lado del suiche).

| Método | Ruta | Cuerpo → Respuesta |
|---|---|---|
| POST | `/suiche/beneficiarios/consulta` | `{"bancoEmisor":"0902","refTarjeta":".."}` → `{"titular":"MARIA PEREZ","ultimos4":"7781","refTarjeta":".."}` (404 `TARJETA_NO_EXISTE`). El núcleo exige `ultimos4` = los de la tarjeta (4 dígitos) y un titular ≤ 120 sin forma de PAN; si no, 502 |
| POST | `/suiche/autorizaciones` | `Autorizacion` → `RespuestaSuiche` |
| POST | `/suiche/capturas` | `{"referencia":"..","codigoAutorizacion":".."}` → `RespuestaSuiche` |
| POST | `/suiche/reversos` | `{"referencia":"..","motivo":".."}` → `RespuestaSuiche` |
| GET | `/suiche/operaciones/{referencia}` | `Operacion` (consulta de estado; `estado:"no_existe"` si no llegó) |
| GET | `/suiche/liquidaciones/{fecha}` | `ArchivoLiquidacion` |

```json
// Autorizacion
{"referencia": "a1b2-...", "bancoOrigen": "0901", "refCuentaOrigen": "0901-AH-7f3a9c",
 "bancoEmisor": "0902", "refTarjeta": "TDC-0902-91ab", "montoCts": 1500000, "moneda": "VES"}
// RespuestaSuiche
{"referencia": "..", "resultado": "aprobado|rechazado", "codigoRespuesta": "00|51|05|91",
 "codigoAutorizacion": "AUT123456", "referenciaSuiche": "S7B-20261104-000123",
 "motivo": "Fondos insuficientes", "fechaHora": "..."}
// Operacion
{"referencia": "..", "estado": "no_existe|autorizado|capturado|rechazado|reversado",
 "referenciaSuiche": "..", "codigoAutorizacion": "..", "montoCts": 1500000, "fechaHora": "..."}
// R-02 (2026-11-27-r02): el núcleo trata el texto del suiche como no confiable. `motivo` (rechazo de la autorización o de la
// captura, y el `mensaje` de un 4xx) llega a la fila del pago, a `PagoEstadoCambiado`, a la notificación y a la respuesta acotado a
// 200 y, con forma de PAN, como `[omitido: forma de PAN]`. Un `estado` de la consulta que no es de la lista deja el pago
// `EN_VERIFICACION` y al log va acotado a 20, sin forma de PAN. `codigoAutorizacion` y `referenciaSuiche` se guardan tal cual en la
// fila (la captura y el emparejamiento de la conciliación los usan: residual R-O); la respuesta de la app devuelve
// `codigoAutorizacion` depurado, y el evento y el caso de una diferencia de conciliación llevan la referencia depurada.
// ArchivoLiquidacion
{"fechaLiquidacion": "2026-11-04", "nombreArchivo": "LIQ_S7B_20261104.json", "hashArchivo": "<sha256>",
 "totalRegistros": 2, "montoTotalCts": 3000000,
 "registros": [{"linea": 1, "referencia": "..", "referenciaSuiche": "..", "montoCts": 1500000,
                "estado": "capturado|reversado", "fechaHoraOperacion": "..."}]}
```

**Escenarios deterministas** según los dos últimos dígitos de `montoCts` (`montoCts % 100`):

| `% 100` | Escenario |
|---|---|
| `13` | **Timeout**: la autorización se procesa (queda `autorizado`) pero la respuesta tarda `simulador.suiche.retardo-timeout-ms` (8 000 ms por defecto) — el núcleo corta antes y debe **consultar** con la misma referencia. |
| `51` | **Rechazo** en autorización: `codigoRespuesta 51`, "Fondos insuficientes". |
| `77` | Autoriza pero **rechaza la captura** (`05`, "Operación no permitida por el emisor") — el núcleo debe reversar. |
| `99` | Captura bien, pero el archivo de liquidación trae el **monto distinto** (+100 cts) → diferencia en conciliación. |
| `98` | Captura bien, pero la operación **no aparece** en el archivo de liquidación (`falta_suiche`). |
| otro | Camino feliz. |

* La captura debita el saldo de la cuenta origen (en el simulador de bancos) y abona la TDC
  (reduce `saldoTotalCts`). El reverso lo deshace.
* Un reverso sobre una operación `capturado` o `autorizado` la deja `reversado`.
* El archivo de liquidación de una fecha incluye todas las operaciones capturadas/reversadas de
  ese día (zona Caracas), salvo las alteradas por los escenarios 98/99.
* `hashArchivo` = SHA-256 del arreglo `registros` en JSON compacto con llaves en orden alfabético. Si el núcleo
  calcula otro valor, pone el archivo en **cuarentena** (`hash_invalido`) y no concilia ese día (ver `contrato-api.md` §9).
  El núcleo calcula el hash **sin interpretar** los registros: con hash inválido no los lee (alterado o malformado da igual);
  con hash válido y un registro sin la forma esperada, o un cuerpo ilegible, responde `502 SERVICIO_EXTERNO` sin registrar el archivo.
  "Forma esperada": `linea` entero de 32 bits ≥ 1 y `montoCts` entero positivo de 64 bits, sin decimales; líneas sin repetir; `estado` ∈
  `capturado|reversado`; `referenciaSuiche` ≤ 40 caracteres sin forma de número de tarjeta (§2); `referencia` ausente o un UUID
  canónico (la clave que envió el núcleo; se valida por su forma, sin la heurística de PAN, U-31) (ver `contrato-api.md` §9). `registros` debe estar presente siempre
  (un arreglo, aunque sea `[]`; ausente o `null` ⇒ `502`, también con hash discrepante). Con hash válido también se exige la
  cabecera: `fechaLiquidacion` texto exactamente `yyyy-MM-dd` (sin signo ni año expandido) igual a la fecha pedida, `nombreArchivo` texto presente y ≤ 120,
  `totalRegistros` = cantidad de registros y `montoTotalCts` = suma exacta de `montoCts`, ambos enteros sin decimales; si no,
  `502` sin registrar. Un nombre o hash con forma de PAN no se guarda (marcador). El simulador siempre cumple esta forma.

## 4. KYC

`POST /kyc/verificaciones`
```json
{"nacionalidad": "V", "cedula": 12345678, "primerNombre": "MARIA", "primerApellido": "PEREZ",
 "fechaNacimiento": "1995-04-12",
 "documentos": [{"tipo": "cedula", "hashSha256": ".."}, {"tipo": "selfie", "hashSha256": ".."}]}
```
→ `{"refProveedor": "KYC-..", "resultado": "aprobado|rechazado", "pruebaVidaSuperada": true,
"coincideListaSanciones": false, "motivo": null}`

* Cédula terminada en `666` → `coincideListaSanciones: true`, `rechazado`.
* Cédula terminada en `000` → `pruebaVidaSuperada: false`, `rechazado`.
* Falta selfie o cédula → `400 DOCUMENTOS_INCOMPLETOS`.
* **Lo que hace el núcleo (R-02, 2026-11-27-r02):** `motivo` (máx. 200) se guarda, se publica en `KycResuelto`, se notifica y se
  devuelve; `refProveedor` (máx. 80) solo se guarda (`identidad.verificacion_kyc`). Los dos, sin caracteres de control y, con forma
  de PAN, como `[omitido: forma de PAN]`. **`coincideListaSanciones` es la fuente de la alerta `AML-04-LISTAS`** (viaja en
  `KycResuelto`): `true` la crea (también con `resultado: aprobado`) y `false` no la crea aunque el `motivo` mencione sanciones. El
  texto del motivo ("sancion") solo cuenta para un evento viejo sin el indicador (`null`). Los nombres que el núcleo envía
  (`primerNombre`, `primerApellido`) ya van depurados (un nombre con forma de PAN llega como `[OMITIDO: FORMA DE PAN]`, en mayúsculas).

## 5. Proveedor de IA (LLM) simulado

`POST /llm/v1/explicaciones`
```json
{"idSeudonimo": 834201, "perfil": "conservador|moderado|dinamico",
 "rasgos": {"rangoIngreso": "R2", "volatilidadSaldoPb": 3400, "objetivoPrincipal": "proteger",
            "horizonteMeses": 6, "toleranciaRiesgo": "baja", "metasActivas": 1},
 "distribucion": [{"instrumento": "USD", "porcentajePb": 6000}, {"instrumento": "Bs", "porcentajePb": 1000}]}
```
→ `{"texto": "explicación en español simple (3–5 oraciones)", "modelo": "sim-llm-1.0"}`

* **Guardia de seudonimización**: si el cuerpo contiene algo que parezca PII (secuencia de 7–9
  dígitos fuera de `idSeudonimo`, un `@`, o claves `cedula`, `nombre`, `correo`, `telefono`)
  responde `422 PII_DETECTADA`. Sirve para demostrar que el núcleo solo envía datos seudonimizados.

## 6. Notificaciones (push, SMS, correo)

| Método | Ruta | |
|---|---|---|
| POST | `/notificaciones/{canal}` (`push`/`sms`/`correo`) | `{"destino":"..","titulo":"..","mensaje":"..","tipo":"otp|pago|meta|racha|cuota|seguridad|movimiento"}` → `{"id":"..","estatus":"enviada"}` |
| GET | `/notificaciones?destino=..` | últimas 100 enviadas |

## 7. Consola del simulador

`GET /` → página HTML sencilla que muestra: últimos SMS/push (para ver los **OTP** en la demo),
operaciones del suiche, tasa del día y formularios para los controles demo (inyectar movimiento,
fijar tasa). Se refresca sola cada 5 s.

## 8. Configuración

```yaml
server.port: 8090
simulador.suiche.retardo-timeout-ms: 8000
```
