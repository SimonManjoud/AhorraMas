# Contrato de la API del Núcleo Ahorra+ (app móvil ↔ backend)

Base URL: `http://<host>:8080/api/v1` (en el emulador Android: `http://10.0.2.2:8080/api/v1`).

## Convenciones

* JSON camelCase. **Montos enteros en céntimos** (`...Cts`, enteros de 64 bits). El cliente nunca
  hace aritmética de punto flotante con dinero: solo formatea (`cts / 100` para mostrar).
* Tasa BCV: `valorBsX10000` (Bs por USD × 10⁴). Porcentajes: `...Pb` (puntos básicos, 10 000 = 100 %).
  Multiplicadores: `multiplicadorX100` (150 = 1,5x).
* Fechas `yyyy-MM-dd`; fecha-hora ISO-8601 con offset (`America/Caracas`).
* Autenticación: `Authorization: Bearer <accessToken>` salvo donde se indique.
* Operaciones sensibles requieren además `X-Step-Up: <stepUpToken>` (ver §1.4):
  * nivel `pin` → aprobar reglas, sellar/romper sello, retirar del cofre, aceptar recomendación IA,
    activar saldo rápido.
  * nivel `pin_otp` → pagos de TDC.
* Pagos: header **`Idempotency-Key`** obligatorio (UUID generado por la app **una vez por intento
  de pago**; si la app reintenta por red, reusa la misma clave). Debe ser un **UUID canónico**: `8-4-4-4-12` dígitos
  hexadecimales **en minúsculas** (36 caracteres, cualquier versión; p. ej. `3f2a9c1e-7b4d-4e8a-9c6f-0d1e2f3a4b5c`). Ausente ⇒
  `400 IDEMPOTENCY_KEY_REQUERIDA`; presente y en blanco ⇒ el mismo `400`, pero **después** del step-up (sin step-up `pin_otp`
  responde antes `401 STEP_UP_REQUERIDO`; el `FakeApi` devuelve el `400` antes del step-up: diferencia conocida AC-04, sin
  impacto porque la app siempre envía un UUID); presente con otra forma (mayúsculas, llaves, `urn:uuid:`, sin guiones, texto opaco,
  forma de número de tarjeta…) ⇒ `400 IDEMPOTENCY_KEY_INVALIDA`, sin crear el pago ni dejar rastro, y sin devolver el valor (U-31).
  Solo minúsculas porque la clave es única sensible a mayúsculas: un mismo UUID no puede ser dos claves.
* Errores (`4xx/5xx`):
  ```json
  {"codigo": "LIMITE_EXCEDIDO", "mensaje": "Texto para mostrar al usuario", "detalles": {}}
  ```
  Códigos usados: `NO_AUTENTICADO`(401), `STEP_UP_REQUERIDO`(401), `PROHIBIDO`(403),
  `NO_ENCONTRADO`(404), `VALIDACION`(400), `CONFLICTO`(409), `REGLA_NEGOCIO`(422),
  `KYC_PENDIENTE`(403), `LIMITE_EXCEDIDO`(422), `IDEMPOTENCY_KEY_REQUERIDA`(400), `IDEMPOTENCY_KEY_INVALIDA`(400),
  `SERVICIO_EXTERNO`(502), `PIN_INVALIDO`(401, `detalles.intentosRestantes`),
  `DISPOSITIVO_REVOCADO`(401/403), `ANTIFRAUDE`(422), y `R-xx`(422) cuando se viola una regla de negocio del E-R
  (p. ej. `R-12` sello, `R-16` pago). La app no debe cerrar sesión ante `PIN_INVALIDO` en `/auth/step-up`.
* **Texto libre con forma de número de tarjeta (R-02, 2026-11-27-r02).** Todo texto que llega de un sistema externo (banco, suiche,
  KYC) o que el titular escribe y el núcleo reenvía se guarda y se devuelve **acotado al largo de su columna, sin caracteres de
  control** y, si tiene forma de PAN (ventana de 13-19 dígitos que pasa Luhn, contigua o con los separadores y agrupaciones que
  define la heurística de `docs/contrato-simuladores.md` §2.2, "Frontera de confianza"), **reemplazado ENTERO** por
  `[omitido: forma de PAN]`. Si el campo tiene un máximo menor que el marcador, el marcador llega cortado (p. ej. 20 caracteres:
  `[omitido: forma de P`). La **forma** del contrato no cambia (mismos campos, tipos y códigos de error; sin error nuevo): solo puede
  cambiar el **valor** de los campos anotados con *(R-02)* más abajo. El `FakeApi` no emite PAN, así que no necesita paridad.

---

## 1. Identidad (M1)

### 1.1 Registro — `POST /auth/registro` (público)
```json
{"nacionalidadDoc": "V", "cedula": 12345678, "primerNombre": "María", "segundoNombre": null,
 "primerApellido": "Pérez", "segundoApellido": null, "fechaNacimiento": "1995-04-12",
 "correo": "maria@correo.com", "telefonoMovil": "04141234567", "pin": "123456",
 "dispositivo": {"huella": "<hash estable del equipo>", "plataforma": "Android", "modelo": "Pixel 8"}}
```
`201` → `Sesion` (ver 1.2). Valida: mayor de edad, cédula/correo/teléfono únicos (`409`), PIN de exactamente 6 dígitos (solo al registrar).
*(R-02)* `primerNombre`, `segundoNombre`, `primerApellido` y `segundoApellido` (máx. 60) y `dispositivo.modelo` (máx. 80) se
guardan como `[omitido: forma de PAN]` si tienen forma de PAN. Destinos: los cuatro nombres se guardan en `identidad.usuario`;
`primerNombre` y `primerApellido` salen además en la `Sesion`, en `GET /me` y en la solicitud al proveedor KYC (los otros dos no salen);
`modelo` se guarda en `identidad.dispositivo` y viaja en el evento `DispositivoRegistrado`. Un nombre obligatorio que solo trae
caracteres de control responde `400 VALIDACION` ("Nombre y apellido son obligatorios"). **Un nombre de más de 60 caracteres no da
error:** el registro responde `201` y el nombre se guarda (y, si es `primerNombre` o `primerApellido`, sale así en la `Sesion`, en `/me` y hacia el KYC) recortado a sus primeros
60 caracteres, igual que un `modelo` de más de 80.

### 1.2 Login — `POST /auth/login` (público)
```json
{"nacionalidadDoc": "V", "cedula": 12345678, "pin": "123456", "huellaDispositivo": "<hash>",
 "plataforma": "Android", "modelo": "Pixel 8"}
```
`200` → `Sesion`
```json
{"accessToken": "eyJ...", "expiraEn": "2026-11-04T11:15:00-04:00",
 "usuario": {"idUsuario": 1, "primerNombre": "María", "primerApellido": "Pérez",
             "kycAprobado": false, "estatus": "activo"},
 "idDispositivo": 3}
```
* 3 PIN fallidos seguidos ⇒ dispositivo revocado (`motivo 3_fallas`), saldo rápido anulado y `401`. **Límite conocido:** el
  bloqueo es eludible (el contador vuelve a 0, el PIN correcto reactiva el dispositivo revocado y una huella nueva no revoca
  nada): no es un bloqueo de la cuenta (riesgo R-A, ALTO, declarado en `docs/auditorías/2026-11-26-s3-stride-owasp.md`).
* Un dispositivo nuevo se registra solo y se envía una notificación de seguridad. *(R-02)* `modelo` sigue la misma regla que en el
  registro (máx. 80; vacío ⇒ `"desconocido"`).

### 1.3 Perfil — `GET /me` → `{"idUsuario","nacionalidadDoc","cedula","primerNombre","primerApellido","correo","telefonoMovil","kycAprobado","estatus","fechaRegistro"}`

### 1.4 Step-up (huella/PIN y OTP)
* `POST /auth/otp` `{"proposito": "pago"}` → `{"idDesafio": "uuid", "expiraEn": "...", "otpDemo": "482913"}`
  Envía el OTP por SMS (simulador). `otpDemo` solo viene cuando el backend corre en modo demo.
  *(R-02)* `proposito` se guarda, se audita y se publica acotado a 20; con forma de PAN, como el marcador cortado `[omitido: forma de P`.
* `POST /auth/step-up` `{"pin": "123456"}` → nivel `pin`; o
  `{"pin": "123456", "idDesafio": "uuid", "otp": "482913"}` → nivel `pin_otp`.
  Respuesta: `{"stepUpToken": "eyJ...", "nivel": "pin|pin_otp", "expiraEn": "..."}` (vida 5 min).

### 1.5 KYC — `POST /kyc/verificaciones`
```json
{"documentos": [{"tipo": "cedula", "contenidoBase64": "..."}, {"tipo": "selfie", "contenidoBase64": "..."}]}
```
→ `{"idVerificacion": 1, "resultado": "aprobado|rechazado|pendiente", "pruebaVidaSuperada": true,
"coincideListaSanciones": false, "motivoRechazo": null}`. Las fotos van cifradas al almacén de
objetos; la BD guarda solo referencia + SHA-256. Sin KYC aprobado, vincular bancos, metas y
pagos responden `403 KYC_PENDIENTE`. *(R-02)* `motivoRechazo` es texto del proveedor (máx. 200): puede llegar como
`[omitido: forma de PAN]`. La alerta AML-04 de backoffice no depende de ese texto: la decide `coincideListaSanciones` (`true` ⇒
alerta, también con un resultado `aprobado`; `false` ⇒ ninguna, aunque el motivo mencione sanciones). Solo un evento `KycResuelto`
serializado antes del indicador (`null`) recurre al texto del motivo ("sancion").

### 1.6 Saldo rápido (F3)
* `POST /auth/saldo-rapido` (Bearer + `X-Step-Up` nivel `pin`) → `{"tokenSaldo": "eyJ...", "expiraEn": "..."}`
  Token de alcance `saldo:leer`, ligado al dispositivo. La app lo guarda en Keychain/Keystore.
* `GET /saldo-rapido` con `Authorization: Bearer <tokenSaldo>` y `X-Dispositivo: <huella>` →
  `{"totalBsCts": 152030044, "totalUsdCts": 304512, "actualizadoEn": "..."}` más `"bancos": [{"nombre", "tipo", "totalBsCts", "totalUsdCts"}]` (desglose por institución, sin cuentas ni movimientos; solo con el token ligado al equipo).
* `DELETE /auth/saldo-rapido` → `204`, desactiva y revoca (no requiere step-up: reduce privilegios).
* `POST /dispositivos/actual/revocar` `{"motivo": "cambio_sim|root|robo|usuario"}` → anula token y sesión.

---

## 2. Consolidación multibanco (M2)

* `GET /instituciones` → `[{"idInstitucion":1,"codigo":"0901","nombre":"Banco Ávila","tipo":"banco|plataforma_cripto","estatusIntegracion":"sandbox"}]`
* `POST /consentimientos` (selección múltiple)
  ```json
  {"instituciones": [1, 2, 5], "permiteDebitoTdc": true}
  ```
  → `201 [{"idConsentimiento": 10, "idInstitucion": 1, "institucion": "Banco Ávila", "estatus": "pendiente",
  "urlAutorizacion": "http://localhost:8090/ob/0901/oauth/authorize?..."}]`
  La app abre cada `urlAutorizacion` en el navegador. El banco redirige a
  `GET /consentimientos/callback?code=..&state=..` (público, responde HTML "Listo, vuelve a Ahorra+").
  La app consulta `GET /consentimientos` hasta que pasen a `activo`.
  `permiteDebitoTdc` se ignora para plataformas cripto (R-03/R-04).
* `GET /consentimientos` → `[{"idConsentimiento","idInstitucion","institucion","estatus":"pendiente|activo|revocado|vencido","permiteLectura":true,"permiteDebitoTdc":true,"fechaOtorgamiento","fechaVencimiento"}]`
* `DELETE /consentimientos/{id}` → revoca (desactiva cuentas de esa institución).
* `POST /consolidado/sincronizar` → `202` (sincroniza saldos, movimientos y tarjetas ahora).
* `GET /consolidado` →
  ```json
  {"tasa": {"fecha": "2026-11-04", "valorBsX10000": 4987321},
   "totalBsCts": 152030044, "totalUsdCts": 304831, "actualizadoEn": "...",
   "instituciones": [{"idInstitucion": 1, "nombre": "Banco Ávila", "tipo": "banco",
      "totalBsCts": 100000000, "totalUsdCts": 200500,
      "cuentas": [{"idCuenta": 7, "alias": "Nómina", "ultimos4": "4821", "tipo": "corriente",
                   "moneda": "VES", "saldoCts": 1543022, "saldoBsCts": 1543022, "saldoUsdCts": 3094,
                   "soloLectura": false}]}]}
  ```
* `PATCH /cuentas/{id}` `{"alias": "Nómina"}` → `204`. *(R-02)* `alias` (máx. 40) se guarda y se devuelve (en `GET /consolidado`,
  `GET /pagos-tdc/cuentas-origen`) como `[omitido: forma de PAN]` si tiene forma de PAN.
* `GET /cuentas/{id}/movimientos` → `[{"idMovimiento","fechaHora","naturaleza","clasificacion","montoCts","moneda","descripcion"}]`.
  *(R-02)* `descripcion` es texto del banco (máx. 200) y puede llegar como `[omitido: forma de PAN]`. **Falso positivo medido (R-M):** una
  descripción que trae una cuenta bancaria de 20 dígitos queda reemplazada entera el 95,67 % de las veces si la cuenta va contigua y
  el 68,22 % si va con guiones 4-4-2-10 (en un alias, el 95,60 %; `TextoExternoFalsosPositivosTest`, semilla fija). El movimiento se
  registra igual y el monto, la naturaleza y la clasificación no cambian; las formas del simulador dan 0 %.
* `GET /tasas/hoy` → `{"fecha","valorBsX10000","fuente":"BCV"}`

---

## 3. Cofre Protector (M5)

### 3.1 Metas
* `POST /metas`
  ```json
  {"nombre": "Viaje en marzo", "categoria": "viaje|emergencia|estudio|salud|hogar|otro",
   "montoObjetivoUsdCts": 30000, "fechaObjetivo": "2027-03-15", "frecuenciaCuota": "diaria|semanal"}
  ```
  → `201 Meta`
* `GET /metas` → `Meta[]`; `GET /metas/{id}` → `Meta`
  ```json
  {"idMeta": 1, "nombre": "Viaje en marzo", "categoria": "viaje", "montoObjetivoUsdCts": 30000,
   "fechaObjetivo": "2027-03-15", "frecuenciaCuota": "diaria", "estatus": "activa",
   "acumuladoUsdCts": 1200, "progresoPb": 400, "fechaCreacion": "...",
   "sello": {"idSello": 2, "montoSelladoUsdCts": 1000, "fechaLiberacion": "2027-03-15", "estatus": "activo"} ,
   "cuotaHoy": RutaDelDia}
  ```
  (`sello` puede ser `null`.) *(R-02)* `nombre` (máx. 60) se guarda y se devuelve como `[omitido: forma de PAN]` si tiene forma de PAN;
  también una meta guardada antes de este cambio se devuelve así (la fila vieja no se reescribe).
* `PATCH /metas/{id}` `{"estatus": "pausada|activa|cancelada"}`

### 3.2 Ruta del día
* `GET /metas/{id}/ruta-del-dia` y `GET /ruta-del-dia` (todas las metas activas) → `RutaDelDia` / `RutaDelDia[]`
  ```json
  {"idMeta": 1, "nombreMeta": "Viaje en marzo", "fecha": "2026-11-04",
   "montoSugeridoUsdCts": 240, "montoSugeridoBsCts": 119696, "tasaValorBsX10000": 4987321,
   "aportadoHoyUsdCts": 0, "estatus": "pendiente|cumplida|parcial|colchon|omitida",
   "periodosRestantes": 131, "mensaje": "Hoy toca apartar $2,40 (Bs 1.196,96) para «Viaje en marzo»"}
  ```
  `PATCH /metas/{id}` devuelve la `Meta`; `PATCH /reglas/{id}` devuelve la `Regla`; `PATCH /cuentas/{id}` → `204`.
  *(R-02)* `nombreMeta` y el nombre dentro de `mensaje` siguen la regla de `nombre` (§3.1).
  Fórmula (R-09): `(objetivo − acumulado) / periodos restantes`, redondeo hacia arriba al céntimo;
  convertida a Bs con la tasa BCV del día.

### 3.3 Aportes y retiros (ledger del cofre, inmutable)
* `POST /metas/{id}/aportes` `{"montoUsdCts": 240, "origen": "manual|cuota_del_dia", "idCuentaOrigen": 7}`
  (`idCuentaOrigen` es opcional e informativo: el cofre es lógico, el dinero queda en esa cuenta del banco)
  → `201`
  ```json
  {"aporte": {"idAporte": 15, "fechaHora": "...", "tipo": "aporte", "origen": "cuota_del_dia",
              "montoUsdCts": 240, "montoBsCts": 119696},
   "meta": Meta, "racha": Racha, "puntosGanados": 36}
  ```
* `POST /metas/{id}/retiros` (`X-Step-Up` pin) `{"montoUsdCts": 500}` → `{"aporte": .., "meta": .., "selloRoto": false}`
  Si el retiro deja el acumulado por debajo del monto sellado antes de la fecha de liberación,
  el sello se rompe y la racha se cierra (se pierde el multiplicador, **nunca dinero**).
* `GET /metas/{id}/aportes` → `Aporte[]`

### 3.4 Reglas de ahorro automático (3 tipos)
* `POST /metas/{id}/reglas` (`X-Step-Up` pin)
  ```json
  {"tipo": "pct_ingreso", "porcentajePb": 1000}
  {"tipo": "redondeo", "multiploRedondeoCts": 10000}
  {"tipo": "fijo_quincenal", "montoFijoUsdCts": 2500}
  ```
  → `201 {"idRegla","idMeta","tipo","porcentajePb","multiploRedondeoCts","montoFijoUsdCts","estatus":"activa","fechaAprobacion"}`
* `GET /metas/{id}/reglas` → `Regla[]`; `PATCH /reglas/{id}` `{"estatus": "activa|pausada|finalizada"}`
* Ejecución (worker): `pct_ingreso` sobre cada movimiento `ingreso`; `redondeo` sobre cada `gasto`
  en Bs (redondea al múltiplo y aparta la diferencia); `fijo_quincenal` los días 15 y último del mes.

### 3.5 Racha con días colchón
* `GET /racha` →
  ```json
  {"idRacha": 3, "fechaInicio": "2026-10-20", "diasConsecutivos": 16, "diasAporte": 14,
   "diasColchonUsados": 2, "colchonesDisponibles": 1, "multiplicadorX100": 125,
   "siguienteTramo": {"diasMinimos": 30, "multiplicadorX100": 150},
   "aporteHoy": true,
   "ultimosDias": [{"fecha": "2026-11-04", "tipo": "aporte|colchon|sin_aporte"}]}
  ```
  `null`-safe: si no hay racha activa, `diasConsecutivos = 0`.

### 3.6 Sello de compromiso
* `POST /metas/{id}/sello` (`X-Step-Up` pin) `{"montoSelladoUsdCts": 1000}` → `Sello` (monto ≤ acumulado; R-12)
* `POST /metas/{id}/sello/romper` (`X-Step-Up` pin) → `Sello` con `estatus: "roto"` (racha cerrada).

### 3.7 Espejo de Impacto
* `GET /espejo-impacto?anio=2026&mes=11` (por defecto mes actual) →
  ```json
  {"anio": 2026, "mes": 11, "provisional": true,
   "saldoCofresUsdCts": 12000, "perdidaEvitadaBsCts": 450385, "perdidaEvitadaUsdCts": 903,
   "tasaInicio": {"fecha": "2026-11-01", "valorBsX10000": 4612000},
   "tasaFin": {"fecha": "2026-11-04", "valorBsX10000": 4987321},
   "devaluacionPb": 814, "inflacionMensualPb": 1240,
   "totalBsCts": 152030044, "totalUsdCts": 304831,
   "frase": "Tu cofre de $120,00 te protegió de perder Bs 4.503,85 este mes.",
   "disclaimer": "Simulación informativa basada en la tasa oficial BCV; no constituye asesoría financiera."}
  ```
  Cálculo: por cada aporte vivo del cofre, `usd × (tasaFin − tasaReferencia)`, con
  `tasaReferencia = tasa BCV del día del aporte o del 1.º del mes, la que sea posterior`.
  Al cierre de mes se persiste una sola vez en `REPORTE_MENSUAL`.

---

## 4. Pago de TDC interbancario (M3)

* `GET /tarjetas` → `[{"idTarjeta": 4, "idInstitucion": 2, "banco": "Banco Orinoco", "ultimos4": "7781", "alias": null,
  "titularConfirmado": "MARIA PEREZ", "esPropia": true,
  "estadoCuenta": {"fechaCorte","fechaLimitePago","saldoTotalCts","pagoMinimoCts"}}]`
* `POST /tarjetas/{id}/beneficiario` → `{"titular": "MARIA PEREZ", "ultimos4": "7781"}` (consulta al suiche; paso 2 de F2)
  La respuesta del suiche no es confiable (R-02): si `ultimos4` no son exactamente 4 dígitos o no coinciden con la tarjeta, o el
  titular falta, pasa de 120 caracteres o tiene forma de número de tarjeta (regla de `contrato-simuladores.md` §2), o la respuesta
  no se puede leer, la respuesta es `502 SERVICIO_EXTERNO` con un mensaje
  genérico; el titular guardado no cambia y la auditoría `BENEFICIARIO_RESPUESTA_INVALIDA` lleva solo el motivo, nunca el valor.
* `GET /pagos-tdc/cuentas-origen` → cuentas en VES con consentimiento de débito activo:
  `[{"idCuenta","banco","ultimos4","alias","saldoCts"}]`
* `GET /pagos-tdc/cotizacion?montoCts=1500000` → `{"montoCts":1500000,"comisionCts":3000,"totalCts":1503000}`
* `POST /pagos-tdc` — headers `Idempotency-Key`, `X-Step-Up` (nivel `pin_otp`)
  ```json
  {"idTarjeta": 4, "idCuentaOrigen": 7, "montoCts": 1500000, "beneficiarioConfirmado": true}
  ```
  → `201` (nuevo) o `200` (misma `Idempotency-Key`: devuelve el pago existente, **nunca duplica**).
  La clave se valida (UUID canónico, ver Convenciones) después del step-up y antes de buscar o crear el pago:
  `400 IDEMPOTENCY_KEY_INVALIDA` no crea nada, no audita y no llega al suiche.
  ```json
  {"idPago": 21, "estado": "CAPTURADO", "montoCts": 1500000, "comisionCts": 3000,
   "referenciaSuiche": "S7B-...", "codigoAutorizacion": "AUT...", "esPuntual": true,
   "motivoRechazo": null, "fechaHoraCreacion": "...",
   "mensaje": "Pago aplicado a tu TDC terminada en 7781",
   "historial": [{"secuencia": 1, "estadoAnterior": null, "estadoNuevo": "PENDIENTE", "fechaHora": "...", "actor": "usuario"}]}
  ```
  Estados (R-14): `PENDIENTE → AUTORIZADO → CAPTURADO → CONCILIADO`; alternos `RECHAZADO`,
  `EN_VERIFICACION` (la app muestra "en proceso", no "fallido"), `REVERSADO`, `CON_DIFERENCIA`.
* `GET /pagos-tdc` → `Pago[]` (sin historial); `GET /pagos-tdc/{id}` → `Pago` con historial.
* *(R-02)* En `POST /pagos-tdc`, `GET /pagos-tdc` y `GET /pagos-tdc/{id}`: `motivoRechazo` es texto del suiche (máx. 200; en la
  captura rechazada conserva el prefijo propio `Captura rechazada por el emisor: `) y puede llegar como `[omitido: forma de PAN]`; y
  `codigoAutorizacion` llega como `[omitido: forma de PAN]` si el suiche lo entrega con forma de PAN (la fila lo conserva crudo porque la
  captura lo reenvía al suiche: llave de protocolo, residual R-O). `referenciaSuiche` se devuelve tal como la entrega el suiche
  (residual R-O aceptado, A9): nunca llega a eventos, ledgers ni casos.
* `GET /limites` → `{"montoMaxDiarioCts": 50000000, "maxOperacionesDiarias": 5, "usadoHoyCts": 1500000, "operacionesHoy": 1}`

---

## 5. Puntos Ahorro y niveles (M6)

* `GET /puntos` →
  `{"saldo": 1240, "puntosGanadosTotal": 1500, "nivel": {"nombre": "Base", "desde": "..."},
  "siguienteNivel": {"nombre": "Gold", "puntosMinimos": 5000, "puntosFaltantes": 3500}}`
* `GET /puntos/movimientos` → `[{"idTransaccion","fechaHora","concepto":"meta|pago_puntual|racha|referido|canje|reverso","descripcion","puntos": 36}]` (puntos con signo para el usuario)
  *(R-02)* `descripcion` (máx. 200) se fija al escribir el asiento (ledger append-only): un texto con forma de PAN queda **entero**
  como `[omitido: forma de PAN]` (el nombre de una meta con esa forma ya llega depurado: `Aporte de $3,00 a «[omitido: forma de PAN]»`).
* `GET /recompensas` → `[{"idRecompensa","descripcion","costoPuntos","comercio","nivelMinimo":"Base|Gold|Platinum","stockDisponible"}]`
* `POST /recompensas/{id}/canjes` → `201 {"idCanje","codigoCanje","puntosCanjeados","estatus":"emitido","fechaHora"}`
* `GET /canjes` → `Canje[]`

---

## 6. Asistente de perfil de riesgo — IA (M4)

* `POST /perfil/evaluaciones`
  `{"objetivoPrincipal": "proteger|meta_corta|crecer", "horizonteMeses": 6, "toleranciaRiesgo": "baja|media|alta"}`
  →
  ```json
  {"idEvaluacion": 2, "perfilResultante": "conservador|moderado|dinamico",
   "recomendacion": {"idRecomendacion": 5, "estatus": "propuesta",
      "explicacion": "Texto redactado por el LLM con datos seudonimizados...",
      "distribucion": [{"instrumento": "USD", "porcentajePb": 6000, "nivelRiesgo": "bajo"}],
      "reglaSugerida": {"tipo": "pct_ingreso", "porcentajePb": 1000},
      "versionModelo": "reglas-1.2 / sim-llm-1.0",
      "disclaimer": "Recomendación orientativa calculada con reglas versionadas; ... no constituye asesoría financiera. ..."}}
  ```
  `versionModelo` = `<reglas> / <redactor>`: el perfil lo calculan las reglas versionadas (`reglas-1.2`) y el LLM
  (simulado, `sim-llm-1.0`) solo redacta; no hay modelo entrenado (migración `V11`; las evaluaciones anteriores
  conservan su etiqueta histórica).
  **Guardrail de salida:** si la redacción del LLM no es fiel a la clasificación (perfil distinto; un porcentaje que no
  es el de **su** instrumento o, si habla de "cada ingreso", el de la regla; un número que no es el horizonte ("N meses")
  ni las metas activas ("N metas"); sin un aviso que niegue directamente la asesoría; o posible PII), el núcleo usa la
  explicación de respaldo determinista y registra `IA_EXPLICACION_DESCARTADA` en auditoría con los códigos del hallazgo
  (nunca el texto del LLM). Si el proveedor **no responde**, también se usa el respaldo, pero **sin** evento de descarte:
  el evento `IA_RECOMENDACION` registra `fuenteExplicacion: "llm" | "respaldo"` en ambos casos.
  `versionModelo` es la versión vigente de reglas y redactor, no indica la fuente del texto mostrado.
* `POST /recomendaciones/{id}/decision` (`X-Step-Up` pin)
  `{"aceptar": true, "entendioExplicacion": true, "idMeta": 1}` → `{"estatus": "aceptada", "reglaCreada": Regla|null}`
  La IA **nunca** ejecuta nada sola: solo al aceptar con PIN se crea la regla sugerida en la meta.
* `POST /recomendaciones/{id}/decision` responde `409 CONFLICTO` si la recomendación ya fue decidida (también ante dos
  decisiones simultáneas: la transición desde `propuesta` es atómica y solo una tiene efecto).
* `GET /recomendaciones` → historial: lista de objetos `recomendacion` (mismo formato que arriba) con además
  `perfilResultante` y `fechaHora`; `estatus` puede ser `expirada` (vigencia 7 días).

---

## 7. Notificaciones

* `GET /notificaciones` → `[{"idNotificacion","canal","tipo","titulo","mensaje","fechaHoraEnvio","estatus","leida"}]`
* `POST /notificaciones/{id}/leida` → `204`

## 8. Modo demo (solo perfil `demo`)

* `POST /demo/reloj/avanzar` `{"dias": 1}` → mueve el reloj del sistema y ejecuta el cierre de día
  (evaluación de racha/colchón, cuotas omitidas, reglas quincenales, conciliación del día anterior).
  Respuesta: `{"fechaActual": "2026-11-05"}`
* `GET /demo/reloj` → `{"fechaActual": "..."}`

## 9. Backoffice (operadores; JWT con rol)

Prefijo `/backoffice`. Login simulado de SSO: `POST /backoffice/auth/login`
`{"correoCorporativo": "conciliacion@ahorramas.test", "clave": "demo"}` → `{"accessToken", "rol"}`.
Roles: `soporte`, `conciliacion`, `oficial_cumpl`, `admin`. UI web mínima en `http://localhost:8080/backoffice/`.

* `GET /backoffice/pagos?estado=EN_VERIFICACION`
* `POST /backoffice/conciliaciones` `{"fecha": "2026-11-04"}` → ejecuta conciliación; `GET /backoffice/conciliaciones?fecha=` → archivo + resultados
  Respuesta `ResumenConciliacion`: `fecha`, `nombreArchivo`, `hashArchivo`, `hashValido`, `estatus`
  (`sin_archivo|recibido|procesado|con_diferencias|hash_invalido`), `totalRegistros`, `montoTotalCts`, `conciliados`, `diferencias`,
  `resultados`. **Integridad (R-19):** si el SHA-256 del archivo del suiche no coincide con su contenido, el archivo queda en
  **cuarentena** (`estatus: "hash_invalido"`, `hashValido: false`): no se concilia, no cambia ningún pago, no se pide ningún reverso,
  se registra `CONCILIACION_ARCHIVO_EN_CUARENTENA` en auditoría y se abre un caso de prioridad alta. Una conciliación o consulta
  posterior del mismo día devuelve la misma cuarentena (no vuelve a descargar el archivo); `hashValido` se deriva del estatus guardado.
  Con hash inválido el contenido **no se interpreta**: un archivo alterado **o malformado** queda igualmente en cuarentena, y la
  cabecera declarada (nombre ≤ 120 y hash ≤ 64 caracteres, sin caracteres de control) solo se guarda como evidencia. Con hash
  válido y registros con formato inválido, o con un cuerpo que no se puede leer, la respuesta es `502 SERVICIO_EXTERNO` y el archivo
  **no** se registra (se puede reintentar). Formato válido de cada registro (nada se trunca ni se coacciona, R-01): `linea` entero
  JSON de **32 bits** ≥ 1 y sin repetir, `montoCts` entero JSON positivo de 64 bits (sin decimales), `estado` ∈ `capturado|reversado`,
  `referenciaSuiche` presente y ≤ 40 caracteres, `referencia` ausente (`null`) o un **UUID canónico** (es la `Idempotency-Key`
  del pago, U-31) y `fechaHoraOperacion` ISO-8601 con offset. Una `referencia` con otra forma (texto opaco, mayúsculas, forma de
  número de tarjeta…) hace inválido el registro ⇒ 502; a la `referencia` **no** se le aplica la heurística de PAN (un UUID
  legítimo que la heurística marcara bloqueaba la conciliación del día). Una `referenciaSuiche` con forma de número de tarjeta
  (regla de `contrato-simuladores.md` §2) hace inválido el registro ⇒ 502 (R-02).
  También es `502 SERVICIO_EXTERNO` sin registrar el archivo (se puede reintentar): **(a)** el campo `registros` ausente o
  `null`, **siempre** (con hash válido o no: solo un arreglo explícito, aunque sea `[]`, describe un día; la ausencia no es "día
  sin operaciones"). Y con hash válido: **(b)** una cabecera inválida: `fechaLiquidacion` **texto** exactamente `yyyy-MM-dd`, sin signo ni año expandido (`+02025-06-10` no vale; un arreglo como
  `[2025,6,10]` o un número no valen), `nombreArchivo` **texto** no vacío de ≤ 120 caracteres, `totalRegistros` y `montoTotalCts`
  enteros JSON exactos (sin decimales ni texto) e iguales a la cantidad de registros y a la suma exacta de sus `montoCts`;
  **(c)** un archivo íntegro cuya `fechaLiquidacion` no es la solicitada (auditoría `CONCILIACION_ARCHIVO_FECHA_DISTINTA`, con las
  dos fechas y el hash, sin el nombre); **(d)** un reintento sobre un archivo ya `recibido` cuya nueva descarga trae otro hash
  (auditoría `CONCILIACION_ARCHIVO_DISTINTO_DEL_RECIBIDO`; con el mismo hash se reanuda). Ninguno de estos 502 cambia pagos ni pide
  reversos. Con hash inválido no se exige la cabecera: la cuarentena se registra con la fecha **solicitada** aunque la declarada sea
  otra, ilegible o no textual, y aunque el nombre falte o no sea texto, o los totales vengan con decimales o ausentes (cambiar eso
  no evita la alerta). Las excepciones, que dan 502 sin rastro persistido (R2-02): `registros` ausente o `null`, totales no
  convertibles a número o fuera de rango, un `hashArchivo` objeto o arreglo, o un cuerpo que no es JSON. **R-02:** un nombre o hash declarado
  con forma de número de tarjeta se reemplaza por `[omitido: forma de PAN]` en toda la evidencia (fila, auditoría, evento, caso,
  log y respuesta). Igual en una **diferencia** de conciliación (`falta_suiche` y las demás): si la referencia del suiche tiene esa
  forma, el evento y la descripción del caso llevan `ref. suiche [omitido: forma de PAN]`; el emparejamiento usa la referencia cruda
  de la fila del pago (residual R-O) y su resultado no cambia.
* `GET /backoffice/casos`, `PATCH /backoffice/casos/{id}` `{"estatus","resolucion"}`
* `GET /backoffice/alertas-aml`, `PATCH /backoffice/alertas-aml/{id}` `{"estatus":"en_revision|descartada|escalada","justificacion"}`
* `POST /backoffice/reportes-regulatorios` `{"idAlerta": 3}` → ROS en borrador (solo desde alerta escalada);
  `POST /backoffice/reportes-regulatorios/{id}/enviar` → `enviado` con `numeroAcuse`; `GET /backoffice/reportes-regulatorios`
* `GET /backoffice/usuarios/{id}/limite`, `PUT /backoffice/usuarios/{id}/limite` `{"montoMaxDiarioCts","maxOperacionesDiarias","motivoCambio"}`
* `GET /backoffice/auditoria?limite=100`
* `GET /backoffice/kpis?rango=24h&bucket=auto` → tablero de KPIs del prototipo (cualquier rol de operador).
  `rango` = `hoy|1h|24h|7d|30d` relativo al reloj del negocio, o `desde`/`hasta` ISO-8601 (máx. 92 días);
  `bucket` = `auto|minuto|hora|dia` (máx. 2 000 intervalos). Respuesta `TableroKpis`: `ventana`, `resumen` y `resumenPrevio`
  (`pagos`, `aprobados`, `rechazados`, `enCurso`, `reversados`, `timeouts`, `tasaAprobacionPb`, `tasaReversosPb`,
  `tasaTimeoutsPb` en puntos básicos (enteros de 64 bits o `null`; pueden superar 10 000 porque `tasaReversosPb` cuenta también
  reversos sin captura), `latenciaSuiche` y `latenciaExtremoAExtremo` con `p50Ms/p95Ms/p99Ms/maxMs`,
  `pagosSegundoPico`, `pagosMinutoPico`, `mensajesSegundoPico`, `montoTotalCts`, `comisionTotalCts`), `latenciasPorTipo`,
  `series` (un `Bucket` por intervalo), `estados`, `motivosRechazo`, `origenReversos`, `pagosRecientes`.
  Definiciones en `pagos/dominio/CalculadoraKpis.java`; interfaz web en `tablero-kpis/`.
