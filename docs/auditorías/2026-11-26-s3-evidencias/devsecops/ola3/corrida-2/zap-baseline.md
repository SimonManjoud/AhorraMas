# ZAP Scanning Report

ZAP by [Checkmarx](https://checkmarx.com/).


## Summary of Alerts

| Risk Level | Number of Alerts |
| --- | --- |
| High | 0 |
| Medium | 1 |
| Low | 4 |
| Informational | 2 |




## Insights

| Level | Reason | Site | Description | Statistic |
| --- | --- | --- | --- | --- |
| Info | Informational | http://host.docker.internal:8080 | Percentage of responses with status code 2xx | 28 % |
| Info | Informational | http://host.docker.internal:8080 | Percentage of responses with status code 3xx | 14 % |
| Info | Informational | http://host.docker.internal:8080 | Percentage of responses with status code 4xx | 57 % |
| Info | Informational | http://host.docker.internal:8080 | Percentage of endpoints with content type application/json | 60 % |
| Info | Informational | http://host.docker.internal:8080 | Percentage of endpoints with content type text/html | 20 % |
| Info | Informational | http://host.docker.internal:8080 | Percentage of endpoints with method GET | 100 % |
| Info | Informational | http://host.docker.internal:8080 | Count of total endpoints | 5    |







## Alerts

| Name | Risk Level | Number of Instances |
| --- | --- | --- |
| Content Security Policy (CSP) Header Not Set | Medium | 1 |
| Cross-Origin-Embedder-Policy Header Missing or Invalid | Low | 1 |
| Cross-Origin-Opener-Policy Header Missing or Invalid | Low | 1 |
| Cross-Origin-Resource-Policy Header Missing or Invalid | Low | 1 |
| Permissions Policy Header Not Set | Low | 1 |
| Modern Web Application | Informational | 1 |
| Non-Storable Content | Informational | 5 |




## Alert Detail



### [ Content Security Policy (CSP) Header Not Set ](https://www.zaproxy.org/docs/alerts/10038/)



##### Medium (High)

### Description

Content Security Policy (CSP) is an added layer of security that helps to detect and mitigate certain types of attacks, including Cross Site Scripting (XSS) and data injection attacks. These attacks are used for everything from data theft to site defacement or distribution of malware. CSP provides a set of standard HTTP headers that allow website owners to declare approved sources of content that browsers should be allowed to load on that page — covered types are JavaScript, CSS, HTML frames, fonts, images and embeddable objects such as Java applets, ActiveX, audio and video files.

* URL: http://host.docker.internal:8080/backoffice/
  * Node Name: `http://host.docker.internal:8080/backoffice/`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: ``
  * Other Info: ``


Instances: 1

### Solution

Ensure that your web server, application server, load balancer, etc. is configured to set the Content-Security-Policy header.

### Reference


* [ https://developer.mozilla.org/en-US/docs/Web/HTTP/Guides/CSP ](https://developer.mozilla.org/en-US/docs/Web/HTTP/Guides/CSP)
* [ https://cheatsheetseries.owasp.org/cheatsheets/Content_Security_Policy_Cheat_Sheet.html ](https://cheatsheetseries.owasp.org/cheatsheets/Content_Security_Policy_Cheat_Sheet.html)
* [ https://www.w3.org/TR/CSP/ ](https://www.w3.org/TR/CSP/)
* [ https://w3c.github.io/webappsec-csp/ ](https://w3c.github.io/webappsec-csp/)
* [ https://web.dev/articles/csp ](https://web.dev/articles/csp)
* [ https://caniuse.com/#feat=contentsecuritypolicy ](https://caniuse.com/#feat=contentsecuritypolicy)
* [ https://content-security-policy.com/ ](https://content-security-policy.com/)


#### CWE Id: [ 693 ](https://cwe.mitre.org/data/definitions/693.html)


#### WASC Id: 15

#### Source ID: 3

### [ Cross-Origin-Embedder-Policy Header Missing or Invalid ](https://www.zaproxy.org/docs/alerts/90004/)



##### Low (Medium)

### Description

Cross-Origin-Embedder-Policy header is a response header that prevents a document from loading any cross-origin resources that don't explicitly grant the document permission (using CORP or CORS).

* URL: http://host.docker.internal:8080/backoffice/
  * Node Name: `http://host.docker.internal:8080/backoffice/`
  * Method: `GET`
  * Parameter: `Cross-Origin-Embedder-Policy`
  * Attack: ``
  * Evidence: ``
  * Other Info: ``


Instances: 1

### Solution

Ensure that the application/web server sets the Cross-Origin-Embedder-Policy header appropriately, and that it sets the Cross-Origin-Embedder-Policy header to 'require-corp' for documents.
If possible, ensure that the end user uses a standards-compliant and modern web browser that supports the Cross-Origin-Embedder-Policy header (https://caniuse.com/mdn-http_headers_cross-origin-embedder-policy).

### Reference


* [ https://developer.mozilla.org/en-US/docs/Web/HTTP/Reference/Headers/Cross-Origin-Embedder-Policy ](https://developer.mozilla.org/en-US/docs/Web/HTTP/Reference/Headers/Cross-Origin-Embedder-Policy)


#### CWE Id: [ 693 ](https://cwe.mitre.org/data/definitions/693.html)


#### WASC Id: 14

#### Source ID: 3

### [ Cross-Origin-Opener-Policy Header Missing or Invalid ](https://www.zaproxy.org/docs/alerts/90004/)



##### Low (Medium)

### Description

Cross-Origin-Opener-Policy header is a response header that allows a site to control if others included documents share the same browsing context. Sharing the same browsing context with untrusted documents might lead to data leak.

* URL: http://host.docker.internal:8080/backoffice/
  * Node Name: `http://host.docker.internal:8080/backoffice/`
  * Method: `GET`
  * Parameter: `Cross-Origin-Opener-Policy`
  * Attack: ``
  * Evidence: ``
  * Other Info: ``


Instances: 1

### Solution

Ensure that the application/web server sets the Cross-Origin-Opener-Policy header appropriately, and that it sets the Cross-Origin-Opener-Policy header to 'same-origin' for documents.
'same-origin-allow-popups' is considered as less secured and should be avoided.
If possible, ensure that the end user uses a standards-compliant and modern web browser that supports the Cross-Origin-Opener-Policy header (https://caniuse.com/mdn-http_headers_cross-origin-opener-policy).

### Reference


* [ https://developer.mozilla.org/en-US/docs/Web/HTTP/Reference/Headers/Cross-Origin-Opener-Policy ](https://developer.mozilla.org/en-US/docs/Web/HTTP/Reference/Headers/Cross-Origin-Opener-Policy)


#### CWE Id: [ 693 ](https://cwe.mitre.org/data/definitions/693.html)


#### WASC Id: 14

#### Source ID: 3

### [ Cross-Origin-Resource-Policy Header Missing or Invalid ](https://www.zaproxy.org/docs/alerts/90004/)



##### Low (Medium)

### Description

Cross-Origin-Resource-Policy header is an opt-in header designed to counter side-channels attacks like Spectre. Resource should be specifically set as shareable amongst different origins.

* URL: http://host.docker.internal:8080/backoffice/
  * Node Name: `http://host.docker.internal:8080/backoffice/`
  * Method: `GET`
  * Parameter: `Cross-Origin-Resource-Policy`
  * Attack: ``
  * Evidence: ``
  * Other Info: ``


Instances: 1

### Solution

Ensure that the application/web server sets the Cross-Origin-Resource-Policy header appropriately, and that it sets the Cross-Origin-Resource-Policy header to 'same-origin' for all web pages.
'same-site' is considered as less secured and should be avoided.
If resources must be shared, set the header to 'cross-origin'.
If possible, ensure that the end user uses a standards-compliant and modern web browser that supports the Cross-Origin-Resource-Policy header (https://caniuse.com/mdn-http_headers_cross-origin-resource-policy).

### Reference


* [ https://developer.mozilla.org/en-US/docs/Web/HTTP/Reference/Headers/Cross-Origin-Embedder-Policy ](https://developer.mozilla.org/en-US/docs/Web/HTTP/Reference/Headers/Cross-Origin-Embedder-Policy)


#### CWE Id: [ 693 ](https://cwe.mitre.org/data/definitions/693.html)


#### WASC Id: 14

#### Source ID: 3

### [ Permissions Policy Header Not Set ](https://www.zaproxy.org/docs/alerts/10063/)



##### Low (Medium)

### Description

Permissions Policy Header is an added layer of security that helps to restrict from unauthorized access or usage of browser/client features by web resources. This policy ensures the user privacy by limiting or specifying the features of the browsers can be used by the web resources. Permissions Policy provides a set of standard HTTP headers that allow website owners to limit which features of browsers can be used by the page such as camera, microphone, location, full screen etc.

* URL: http://host.docker.internal:8080/backoffice/
  * Node Name: `http://host.docker.internal:8080/backoffice/`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: ``
  * Other Info: ``


Instances: 1

### Solution

Ensure that your web server, application server, load balancer, etc. is configured to set the Permissions-Policy header.

### Reference


* [ https://developer.mozilla.org/en-US/docs/Web/HTTP/Reference/Headers/Permissions-Policy ](https://developer.mozilla.org/en-US/docs/Web/HTTP/Reference/Headers/Permissions-Policy)
* [ https://developer.chrome.com/blog/feature-policy/ ](https://developer.chrome.com/blog/feature-policy/)
* [ https://scotthelme.co.uk/a-new-security-header-feature-policy/ ](https://scotthelme.co.uk/a-new-security-header-feature-policy/)
* [ https://w3c.github.io/webappsec-feature-policy/ ](https://w3c.github.io/webappsec-feature-policy/)
* [ https://www.smashingmagazine.com/2018/12/feature-policy/ ](https://www.smashingmagazine.com/2018/12/feature-policy/)


#### CWE Id: [ 693 ](https://cwe.mitre.org/data/definitions/693.html)


#### WASC Id: 15

#### Source ID: 3

### [ Modern Web Application ](https://www.zaproxy.org/docs/alerts/10109/)



##### Informational (Medium)

### Description

The application appears to be a modern web application. If you need to explore it automatically then the Client Spider may well be more effective than the standard one.

* URL: http://host.docker.internal:8080/backoffice/
  * Node Name: `http://host.docker.internal:8080/backoffice/`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `<script>
const API = '/api/v1/backoffice';
let token = sessionStorage.getItem('bo_token'), rol = sessionStorage.getItem('bo_rol'), nombre = sessionStorage.getItem('bo_nombre');
const fmtBs = c => 'Bs ' + (c / 100).toLocaleString('es-VE', {minimumFractionDigits: 2, maximumFractionDigits: 2});
const fecha = s => s ? new Date(s).toLocaleString('es-VE') : '—';
const hoy = () => new Date(Date.now() - 4 * 3600e3).toISOString().slice(0, 10);
const esc = s => String(s ?? '').replace(/[&<>"]/g, c => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;'}[c]));
const chipEstado = e => `<span class="chip ${['CONCILIADO','CAPTURADO','resuelto','cerrado','procesado','enviado','descartada','conciliado'].includes(e) ? 'ok'
  : ['RECHAZADO','REVERSADO','CON_DIFERENCIA','alta','alto','escalada','con_diferencias','hash_invalido','dif_monto','falta_suiche','falta_ahorra'].includes(e) ? 'bad' : 'warn'}">${esc(e)}</span>`;

async function api(metodo, ruta, cuerpo) {
  const r = await fetch(API + ruta, {method: metodo, headers: {'Content-Type': 'application/json', ...(token ? {Authorization: 'Bearer ' + token} : {})},
    body: cuerpo ? JSON.stringify(cuerpo) : undefined});
  const txt = await r.text(); const datos = txt ? JSON.parse(txt) : null;
  if (r.status === 401 && ruta !== '/auth/login') { salir(); }
  if (!r.ok) throw new Error(datos?.mensaje || ('Error ' + r.status));
  return datos;
}

function rapido(u) { document.getElementById('correo').value = u + '@ahorramas.test'; document.getElementById('clave').value = 'demo'; entrar(); }
async function entrar() {
  try {
    const s = await api('POST', '/auth/login', {correoCorporativo: correo.value, clave: clave.value});
    token = s.accessToken; rol = s.rol; nombre = s.nombre;
    sessionStorage.setItem('bo_token', token); sessionStorage.setItem('bo_rol', rol); sessionStorage.setItem('bo_nombre', nombre);
    iniciar();
  } catch (e) { msgLogin.textContent = e.message; }
}
function salir() { sessionStorage.clear(); token = null; location.reload(); }

const PESTANAS = [
  {id: 'pagos', t: 'Pagos', roles: null},
  {id: 'conciliacion', t: 'Conciliación', roles: null},
  {id: 'casos', t: 'Casos de soporte', roles: null},
  {id: 'alertas', t: 'Alertas AML', roles: ['oficial_cumpl', 'admin']},
  {id: 'reportes', t: 'Reportes regulatorios', roles: ['oficial_cumpl', 'admin']},
  {id: 'limites', t: 'Límites', roles: null},
  {id: 'auditoria', t: 'Auditoría', roles: null},
];

function iniciar() {
  login.hidden = true; app.hidden = false;
  yo.innerHTML = `${esc(nombre)} · <b>${esc(rol)}</b> · <a href="#" style="color:#fff" onclick="salir()">salir</a>`;
  tabs.innerHTML = PESTANAS.filter(p => !p.roles || p.roles.includes(rol))
    .map(p => `<button data-id="${p.id}" onclick="ir('${p.id}')">${p.t}</button>`).join('');
  ir('pagos');
}
function ir(id) {
  document.querySelectorAll('nav button').forEach(b => b.classList.toggle('activo', b.dataset.id === id));
  VISTAS[id]().catch(e => contenido.innerHTML = `<div class="tarjeta msg">${esc(e.message)}</div>`);
}

const VISTAS = {
  async pagos(estado = '') {
    const l = await api('GET', '/pagos' + (estado ? '?estado=' + estado : ''));
    const conteo = l.reduce((a, p) => (a[p.estado] = (a[p.estado] || 0) + 1, a), {});
    contenido.innerHTML = `<div class="kpis">${Object.entries(conteo).map(([k, v]) => `<div class="kpi">${chipEstado(k)}<b>${v}</b></div>`).join('')}</div><br>
      <div class="tarjeta"><div class="fila"><select id="fEstado" onchange="VISTAS.pagos(this.value)">${['', 'PENDIENTE', 'AUTORIZADO', 'EN_VERIFICACION', 'CAPTURADO',
        'CONCILIADO', 'RECHAZADO', 'REVERSADO', 'CON_DIFERENCIA'].map(e => `<option ${e === estado ? 'selected' : ''} value="${e}">${e || 'Todos los estados'}</option>`).join('')}</select></div>
      <table><tr><th>#</th><th>Usuario</th><th>Estado</th><th>Monto</th><th>Comisión</th><th>Ref. suiche</th><th>Idempotency-Key</th><th>Creado</th></tr>
      ${l.map(p => `<tr><td>${p.idPago}</td><td>${p.idUsuario}</td><td>${chipEstado(p.estado)}${p.motivoRechazo ? `<br><small>${esc(p.motivoRechazo)}</small>` : ''}</td>
        <td>${fmtBs(p.montoCts)}</td><td>${fmtBs(p.comisionCts)}</td><td><code>${esc(p.referenciaSuiche || '—')}</code></td><td><code>${esc(p.claveIdempotencia)}</code></td>
        <td>${fecha(p.fechaHoraCreacion)}</td></tr>`).join('')}</table></div>`;
  },
  async conciliacion(f) {
    const dia = f || hoy();
    const c = await api('GET', '/conciliaciones?fecha=' + dia);
    contenido.innerHTML = `<div class="tarjeta"><div class="fila"><input type="date" id="fConc" value="${dia}" onchange="VISTAS.conciliacion(this.value)">
      ${['conciliacion', 'admin'].includes(rol) ? `<button class="p" onclick="ejecutarConciliacion()">Ejecutar conciliación del día</button>` : ''}</div>
      <div class="kpis"><div class="kpi">Archivo<b style="font-size:14px">${esc(c.nombreArchivo || 'sin archivo')}</b></div>
      <div class="kpi">Estatus<b>${chipEstado(c.estatus)}</b></div>
      <div class="kpi">${c.estatus === 'hash_invalido' ? 'Registros (declarado, no verificado)' : 'Registros'}<b>${c.totalRegistros}</b></div>
      <div class="kpi">${c.estatus === 'hash_invalido' ? 'Monto declarado (no verificado)' : 'Monto liquidado'}<b style="font-size:16px">${fmtBs(c.montoTotalCts)}</b></div>
      <div class="kpi">Conciliados<b>${c.conciliados}</b></div><div class="kpi">Diferencias<b>${c.diferencias}</b></div></div>
      ${c.hashArchivo ? `<p>SHA-256: <code>${esc(c.hashArchivo)}</code> ${c.hashValido ? '<span class="chip ok">íntegro</span>' : '<span class="chip bad">no coincide</span>'}</p>` : ''}
      <table><tr><th>Pago</th><th>Línea</th><th>Resultado</th><th>Diferencia</th></tr>
      ${c.resultados.map(r => `<tr><td>${r.idPago ?? '—'}</td><td>${r.linea ?? '—'}</td><td>${chipEstado(r.resultado)}</td><td>${r.diferenciaCts == null ? '' : fmtBs(r.diferenciaCts)}</td></tr>`).join('')}</table></div>`;
  },
  async casos() {
    const l = await api('GET', '/casos');
    contenido.innerHTML = `<div class="tarjeta"><table><tr><th>#</th><th>Tipo</th><th>Prioridad</th><th>Estatus</th><th>Descripción</th><th>Pago</th><th>Abierto</th><th></th></tr>
      ${l.map(c => `<tr><td>${c.idCaso}</td><td>${esc(c.tipo)}</td><td>${chipEstado(c.prioridad)}</td><td>${chipEstado(c.estatus)}</td>
        <td>${esc(c.descripcion)}${c.resolucion ? `<br><small><b>Resolución:</b> ${esc(c.resolucion)}</small>` : ''}</td><td>${c.idPago ?? '—'}</td><td>${fecha(c.fechaApertura)}</td>
        <td>${['abierto', 'en_proceso'].includes(c.estatus) && rol !== 'oficial_cumpl' ? `<button class="s" onclick="resolverCaso(${c.idCaso})">Resolver</button>` : ''}</td></tr>`).join('')
        || '<tr><td colspan="8">Sin casos</td></tr>'}</table></div>`;
  },
  async alertas() {
    const l = await api('GET', '/alertas-aml');
    contenido.innerHTML = `<div class="tarjeta"><table><tr><th>#</th><th>Usuario</th><th>Regla</th><th>Riesgo</th><th>Estatus</th><th>Pago</th><th>Fecha</th><th>Justificación</th><th></th></tr>
      ${l.map(a => `<tr><td>${a.idAlerta}</td><td>${a.idUsuario}</td><td><code>${esc(a.reglaDisparada)}</code></td><td>${chipEstado(a.nivelRiesgo)}</td><td>${chipEstado(a.estatus)}</td>
        <td>${a.idPago ?? '—'}</td><td>${fecha(a.fechaHora)}</td><td>${esc(a.justificacion || '')}</td>
        <td>${['nueva', 'en_revision'].includes(a.estatus) ? `<button class="s" onclick="revisar(${a.idAlerta},'descartada')">Descartar</button>
          <button class="s" onclick="revisar(${a.idAlerta},'escalada')">Escalar</button>` : a.estatus === 'escalada' ? `<button class="s" onclick="ros(${a.idAlerta})">Generar ROS</button>` : ''}</td></tr>`).join('')
        || '<tr><td colspan="9">Sin alertas</td></tr>'}</table></div>`;
  },
  async reportes() {
    const l = await api('GET', '/reportes-regulatorios');
    contenido.innerHTML = `<div class="tarjeta"><table><tr><th>#</th><th>Tipo</th><th>Destino</th><th>Estatus</th><th>Generado</th><th>Acuse</th><th>Contenido</th><th></th></tr>
      ${l.map(r => `<tr><td>${r.idReporteReg}</td><td>${esc(r.tipo)}</td><td>${esc(r.destinatario)}</td><td>${chipEstado(r.estatus)}</td><td>${fecha(r.fechaGeneracion)}</td>
        <td><code>${esc(r.numeroAcuse || '—')}</code></td><td><code>${esc(r.contenido)}</code></td>
        <td>${r.estatus === 'borrador' ? `<button class="s" onclick="enviar(${r.idReporteReg})">Enviar a ${esc(r.destinatario)}</button>` : ''}</td></tr>`).join('')
        || '<tr><td colspan="8">Sin reportes</td></tr>'}</table></div>`;
  },
  async limites() {
    contenido.innerHTML = `<div class="tarjeta"><div class="fila"><input id="lUsuario" type="number" placeholder="id de usuario"><button class="p" onclick="verLimite()">Consultar</button></div>
      <div id="lRes"></div></div>`;
  },
  async auditoria() {
    const a = await api('GET', '/auditoria?limite=150');
    contenido.innerHTML = `<div class="tarjeta"><p>Cadena de hashes: ${a.cadenaIntegra ? '<span class="chip ok">íntegra — ningún evento fue alterado</span>' : '<span class="chip bad">ALTERADA</span>'}</p>
      <table><tr><th>#</th><th>Fecha</th><th>Actor</th><th>Acción</th><th>Entidad</th><th>Detalle (sin PII)</th><th>Hash</th></tr>
      ${a.eventos.map(e => `<tr><td>${e.idEvento}</td><td>${fecha(e.fechaHora)}</td><td>${esc(e.actorTipo)} ${esc(e.actorId || '')}</td><td><b>${esc(e.accion)}</b></td>
        <td>${esc(e.entidad)} ${esc(e.idEntidad || '')}</td><td><code>${esc(e.detalle)}</code></td><td><code>${esc(e.hashActual.slice(0, 16))}…</code></td></tr>`).join('')}</table></div>`;
  },
};

async function ejecutarConciliacion() {
  try { await api('POST', '/conciliaciones', {fecha: fConc.value}); VISTAS.conciliacion(fConc.value); } catch (e) { alert(e.message); }
}
async function resolverCaso(id) {
  const res = prompt('Resolución del caso #' + id); if (!res) return;
  try { await api('PATCH', '/casos/' + id, {estatus: 'resuelto', resolucion: res}); ir('casos'); } catch (e) { alert(e.message); }
}
async function revisar(id, estatus) {
  const j = prompt('Justificación (obligatoria)'); if (!j) return;
  try { await api('PATCH', '/alertas-aml/' + id, {estatus, justificacion: j}); ir('alertas'); } catch (e) { alert(e.message); }
}
async function ros(id) { try { await api('POST', '/reportes-regulatorios', {idAlerta: id}); ir('reportes'); } catch (e) { alert(e.message); } }
async function enviar(id) { try { await api('POST', `/reportes-regulatorios/${id}/enviar`); ir('reportes'); } catch (e) { alert(e.message); } }
async function verLimite() {
  const id = lUsuario.value; if (!id) return;
  try {
    const l = await api('GET', `/usuarios/${id}/limite`);
    lRes.innerHTML = `<p>Vigente: <b>${fmtBs(l.montoMaxDiarioCts)}</b> diarios · <b>${l.maxOperacionesDiarias}</b> operaciones</p>
      ${['oficial_cumpl', 'admin'].includes(rol) ? `<div class="fila"><input id="lMonto" type="number" placeholder="nuevo máximo diario (Bs)"><input id="lOps" type="number" placeholder="operaciones/día">
      <input id="lMotivo" placeholder="motivo del cambio" style="flex:1"><button class="p" onclick="cambiarLimite(${id})">Cambiar</button></div>` : ''}`;
  } catch (e) { lRes.innerHTML = `<p class="msg">${esc(e.message)}</p>`; }
}
async function cambiarLimite(id) {
  try {
    await api('PUT', `/usuarios/${id}/limite`, {montoMaxDiarioCts: Math.round(Number(lMonto.value) * 100), maxOperacionesDiarias: Number(lOps.value), motivoCambio: lMotivo.value});
    verLimite();
  } catch (e) { alert(e.message); }
}
if (token) iniciar();
</script>`
  * Other Info: `No links have been found while there are scripts, which is an indication that this is a modern web application.`


Instances: 1

### Solution

This is an informational alert and so no changes are required.

### Reference




#### Source ID: 3

### [ Non-Storable Content ](https://www.zaproxy.org/docs/alerts/10049/)



##### Informational (Medium)

### Description

The response contents are not storable by caching components such as proxy servers. If the response does not contain sensitive, personal or user-specific information, it may benefit from being stored and cached, to improve performance.

* URL: http://host.docker.internal:8080/
  * Node Name: `http://host.docker.internal:8080/`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `no-store`
  * Other Info: ``
* URL: http://host.docker.internal:8080/backoffice
  * Node Name: `http://host.docker.internal:8080/backoffice`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `no-store`
  * Other Info: ``
* URL: http://host.docker.internal:8080/backoffice/
  * Node Name: `http://host.docker.internal:8080/backoffice/`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `no-store`
  * Other Info: ``
* URL: http://host.docker.internal:8080/robots.txt
  * Node Name: `http://host.docker.internal:8080/robots.txt`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `no-store`
  * Other Info: ``
* URL: http://host.docker.internal:8080/sitemap.xml
  * Node Name: `http://host.docker.internal:8080/sitemap.xml`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `no-store`
  * Other Info: ``


Instances: 5

### Solution

The content may be marked as storable by ensuring that the following conditions are satisfied:
The request method must be understood by the cache and defined as being cacheable ("GET", "HEAD", and "POST" are currently defined as cacheable)
The response status code must be understood by the cache (one of the 1XX, 2XX, 3XX, 4XX, or 5XX response classes are generally understood)
The "no-store" cache directive must not appear in the request or response header fields
For caching by "shared" caches such as "proxy" caches, the "private" response directive must not appear in the response
For caching by "shared" caches such as "proxy" caches, the "Authorization" header field must not appear in the request, unless the response explicitly allows it (using one of the "must-revalidate", "public", or "s-maxage" Cache-Control response directives)
In addition to the conditions above, at least one of the following conditions must also be satisfied by the response:
It must contain an "Expires" header field
It must contain a "max-age" response directive
For "shared" caches such as "proxy" caches, it must contain a "s-maxage" response directive
It must contain a "Cache Control Extension" that allows it to be cached
It must have a status code that is defined as cacheable by default (200, 203, 204, 206, 300, 301, 404, 405, 410, 414, 501).

### Reference


* [ https://datatracker.ietf.org/doc/html/rfc7234 ](https://datatracker.ietf.org/doc/html/rfc7234)
* [ https://datatracker.ietf.org/doc/html/rfc7231 ](https://datatracker.ietf.org/doc/html/rfc7231)
* [ https://www.w3.org/Protocols/rfc2616/rfc2616-sec13.html ](https://www.w3.org/Protocols/rfc2616/rfc2616-sec13.html)


#### CWE Id: [ 524 ](https://cwe.mitre.org/data/definitions/524.html)


#### WASC Id: 13

#### Source ID: 3


