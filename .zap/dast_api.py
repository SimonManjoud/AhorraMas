#!/usr/bin/env python3
"""Ahorra+ · DAST de la API autenticada con OWASP ZAP (R5, ronda 2: E-5 / U-17).

Se ejecuta DESPUÉS de que `scripts/prueba_e2e.py` pasó por el proxy de ZAP (modo demonio). Hace:
  1. Sesión de demo: registra un usuario SINTÉTICO (cédula y PIN aleatorios de esta corrida, nunca datos reales
     ni secretos del repositorio), aprueba el KYC simulado e inicia sesión (`POST /auth/login`), todo a través de ZAP.
  2. Regla del *replacer* de ZAP: agrega `Authorization: Bearer <token de la sesión de demo>` a lo que envía ZAP.
  3. ZAP pide por su cuenta (`core/action/accessUrl`, pasa por el replacer) los GET del contrato y los GET de
     /api/v1 vistos durante el e2e: las reglas pasivas analizan las respuestas JSON reales de la API autenticada.
     (La araña tradicional no sirve aquí: no procesa semillas JSON que aún no están en el árbol del sitio.)
  4. Espera el escaneo pasivo, exporta reportes (HTML, JSON y MD) y aplica los umbrales de `.zap/reglas.tsv`
     (FAIL rompe; WARN e IGNORE no; las reglas no listadas quedan en WARN, igual que zap-baseline.py).
  5. Cobertura obligatoria (ronda 3, E-13): cada GET exigido (por defecto /api/v1/consolidado y /api/v1/tarjetas)
     debe tener un 200 pedido por ZAP con la sesión de demo EN ESA RUTA. Los 200 del e2e no cuentan (otra sesión).

Salida: 0 = sin alertas FAIL y cobertura cumplida · 1 = alertas FAIL (y solo eso) · 3 = fallo operativo (API de ZAP,
red, reportes, excepción del ayudante) o cobertura insuficiente.
La clave de la API de ZAP se lee de la variable de entorno ZAP_API_KEY (generada al vuelo por quien arranca ZAP).
Los tokens (JWT), la clave de la API y el PIN de la corrida se redactan en todo lo que se escribe a disco.
Uso: python -I .zap/dast_api.py --zap http://localhost:8091 --nucleo http://localhost:8080 \
         --reglas .zap/reglas.tsv --salida target/devsecops/zap
"""
import argparse
import http.client
import json
import os
import re
import secrets
import sys
import time
import urllib.error
import urllib.parse
import urllib.request

SALIDA_OK, SALIDA_FAIL, SALIDA_OPERATIVA = 0, 1, 3

# GET del contrato (docs/contrato-api.md) que ZAP pide con la sesión de demo. Los de backoffice quedan fuera:
# la sesión de demo es de usuario, no de operador (que el núcleo los niegue lo verifica el e2e, no este paso).
SEMILLAS = [
    "/api/v1/me", "/api/v1/consolidado", "/api/v1/tarjetas", "/api/v1/instituciones", "/api/v1/consentimientos",
    "/api/v1/tasas/hoy", "/api/v1/metas", "/api/v1/ruta-del-dia", "/api/v1/racha", "/api/v1/espejo-impacto",
    "/api/v1/puntos", "/api/v1/puntos/movimientos", "/api/v1/recompensas", "/api/v1/canjes", "/api/v1/limites",
    "/api/v1/pagos-tdc", "/api/v1/pagos-tdc/cuentas-origen", "/api/v1/notificaciones", "/api/v1/recomendaciones",
]
JWT = re.compile(r"eyJ[A-Za-z0-9_-]{5,}\.[A-Za-z0-9_-]{5,}\.[A-Za-z0-9_-]*")
PIN_JSON = re.compile(r'("pin"\s*:\s*")\d+(")')
# Tipos de historial de ZAP: 1 = proxy (e2e y sesión de demo), 15 = petición de ZAP (accessUrl con el replacer)
ORIGENES = {"1": "proxy", "15": "zap-sesion-demo"}


class Redactor:
    def __init__(self):
        self.literales = []

    def agregar(self, valor):
        if valor and len(valor) >= 4:
            self.literales.append(valor)

    def __call__(self, texto):
        for v in self.literales:
            texto = texto.replace(v, "<redactado>")
        texto = JWT.sub("<jwt-redactado>", texto)
        return PIN_JSON.sub(r"\1<redactado>\2", texto)


class Zap:
    """Cliente mínimo de la API REST de ZAP. Usa el dominio reservado http://zap/ A TRAVÉS del proxy de ZAP: así
    funciona aunque el puerto publicado por Docker no sea el mismo en el que ZAP escucha dentro del contenedor."""

    def __init__(self, proxy, clave):
        self.base, self.clave = "http://zap", clave
        self.directo = urllib.request.build_opener(urllib.request.ProxyHandler({"http": proxy}))

    def _get(self, ruta, **params):
        params["apikey"] = self.clave
        url = f"{self.base}{ruta}?{urllib.parse.urlencode(params)}"
        with self.directo.open(url, timeout=120) as r:
            return r.read()

    def json(self, ruta, **params):
        return json.loads(self._get(ruta, **params).decode("utf-8"))

    def texto(self, ruta, **params):
        return self._get(ruta, **params).decode("utf-8", errors="replace")


def esperar(cond, segundos, paso=3):
    fin = time.monotonic() + segundos
    while time.monotonic() < fin:
        try:
            if cond():
                return True
        except (urllib.error.URLError, OSError, ValueError):
            pass
        time.sleep(paso)
    return False


def llamar_por_zap(opener, metodo, url, cuerpo=None, token=None):
    h = {"Accept": "application/json"}
    datos = None
    if cuerpo is not None:
        datos = json.dumps(cuerpo).encode()
        h["Content-Type"] = "application/json"
    if token:
        h["Authorization"] = "Bearer " + token
    req = urllib.request.Request(url, data=datos, headers=h, method=metodo)
    try:
        with opener.open(req, timeout=60) as r:
            txt = r.read().decode("utf-8")
            return r.status, (json.loads(txt) if txt.strip().startswith(("{", "[")) else {})
    except urllib.error.HTTPError as e:
        return e.code, {}


def sesion_demo(api, opener, redactar):
    """Registro + KYC + login de un usuario sintético de esta corrida. Devuelve el accessToken del login."""
    cedula = 30_000_000 + secrets.randbelow(9_999_999)
    while str(cedula).endswith("666"):          # terminada en 666 = rechazo por listas de sanciones (demo)
        cedula = 30_000_000 + secrets.randbelow(9_999_999)
    pin = f"{secrets.randbelow(10 ** 6):06d}"
    redactar.agregar(pin)
    huella = f"dast-{cedula}"
    s, reg = llamar_por_zap(opener, "POST", api + "/auth/registro", {
        "nacionalidadDoc": "V", "cedula": cedula, "primerNombre": "Prueba", "primerApellido": "Dast",
        "fechaNacimiento": "1995-04-12", "correo": f"dast{cedula}@correo.test",
        "telefonoMovil": "0414" + str(1_000_000 + secrets.randbelow(8_999_999)), "pin": pin,
        "dispositivo": {"huella": huella, "plataforma": "Android", "modelo": "DAST"}})
    if s != 201 or "accessToken" not in reg:
        raise RuntimeError(f"registro de la sesión de demo: HTTP {s}")
    redactar.agregar(reg["accessToken"])
    s, kyc = llamar_por_zap(opener, "POST", api + "/kyc/verificaciones", {"documentos": [
        {"tipo": "cedula", "contenidoBase64": "Zm90by1jZWR1bGE="}, {"tipo": "selfie", "contenidoBase64": "c2VsZmll"}]},
        reg["accessToken"])
    if s != 200:
        raise RuntimeError(f"KYC de la sesión de demo: HTTP {s}")
    s, ses = llamar_por_zap(opener, "POST", api + "/auth/login", {
        "nacionalidadDoc": "V", "cedula": cedula, "pin": pin, "huellaDispositivo": huella,
        "plataforma": "Android", "modelo": "DAST"})
    if s != 200 or "accessToken" not in ses:
        raise RuntimeError(f"login de la sesión de demo: HTTP {s}")
    redactar.agregar(ses["accessToken"])
    return ses["accessToken"], kyc.get("resultado")


def leer_reglas(ruta):
    acciones = {}
    with open(ruta, encoding="utf-8") as f:
        for linea in f:
            if not linea.strip() or linea.startswith("#"):
                continue
            partes = linea.rstrip("\n").split("\t")
            if len(partes) >= 2 and partes[1] in ("IGNORE", "WARN", "FAIL"):
                acciones[partes[0].strip()] = partes[1]
    return acciones


def mensajes(zap, base):
    """Mensajes del historial bajo `base` (paginados). Solo se conservan método, URL, estado y origen."""
    vistos, inicio = [], 0
    while True:
        lote = zap.json("/JSON/core/view/messages/", baseurl=base, start=inicio, count=500).get("messages", [])
        for m in lote:
            if str(m.get("type")) == "0":       # nodos temporales del árbol del sitio, no son tráfico real
                continue
            req = m.get("requestHeader", "").split("\r\n", 1)[0].split(" ")
            res = m.get("responseHeader", "").split("\r\n", 1)[0].split(" ")
            vistos.append({"id": int(m.get("id", 0)), "metodo": req[0] if req else "?",
                           "url": req[1] if len(req) > 1 else "?",
                           "estado": int(res[1]) if len(res) > 1 and res[1].isdigit() else 0,
                           "origen": ORIGENES.get(str(m.get("type")), str(m.get("type")))})
        if len(lote) < 500:
            return vistos
        inicio += 500


def ruta_de(url):
    return urllib.parse.urlsplit(url).path


def main():
    ap = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    ap.add_argument("--zap", default="http://localhost:8091", help="proxy de ZAP (host:puerto publicado)")
    ap.add_argument("--nucleo", default="http://localhost:8080", help="URL del núcleo TAL COMO LA RESUELVE ZAP")
    ap.add_argument("--reglas", default=".zap/reglas.tsv")
    ap.add_argument("--salida", default="target/devsecops/zap")
    ap.add_argument("--exigir", default="/api/v1/consolidado,/api/v1/tarjetas",
                    help="GET que ZAP debe haber visto con 200 (separados por comas)")
    ap.add_argument("--espera-zap", type=int, default=180)
    a = ap.parse_args()
    if hasattr(sys.stdout, "reconfigure"):
        sys.stdout.reconfigure(encoding="utf-8", errors="replace")   # consolas y bitácoras de Windows (cp1252)
        sys.stderr.reconfigure(encoding="utf-8", errors="replace")
    clave = os.environ.get("ZAP_API_KEY", "")
    if not clave:
        print("Falta ZAP_API_KEY en el entorno", file=sys.stderr)
        return SALIDA_OPERATIVA
    redactar = Redactor()
    redactar.agregar(clave)
    # Ronda 3 (E-14): el exit 1 queda reservado a alertas FAIL. Cualquier fallo de la API de ZAP, de la red, de un
    # reporte o del propio ayudante es OPERATIVO (3), con el mensaje redactado; nunca un traceback con exit 1.
    try:
        return ejecutar(a, clave, redactar)
    except ERRORES_OPERATIVOS as e:
        print(redactar(f"Fallo operativo del DAST ({type(e).__name__}): {e}"), file=sys.stderr)
        return SALIDA_OPERATIVA


# Errores que el ayudante trata como operativos (E-14). HTTPError y JSONDecodeError son subclases de URLError y ValueError.
ERRORES_OPERATIVOS = (urllib.error.URLError, OSError, ValueError, KeyError, TypeError, http.client.HTTPException)


def evaluar_cobertura(vistos, exigidos):
    """Ronda 3 (E-13): una ruta exigida cuenta como cubierta SOLO si ZAP la pidió por su cuenta con la sesión de demo
    (origen "zap-sesion-demo", la regla del replacer) y obtuvo 200 en ESA ruta. Los 200 del e2e (origen "proxy") no
    acreditan cobertura: son de otra sesión y no prueban que la autenticación del DAST funcione."""
    def con_200(p, origen):
        return any(m["metodo"] == "GET" and ruta_de(m["url"]) == p and m["estado"] == 200 and m["origen"] == origen
                   for m in vistos)
    cobertura = {p: con_200(p, "zap-sesion-demo") for p in exigidos}
    informativa_e2e = {p: con_200(p, "proxy") for p in exigidos}
    sesion_200 = sum(1 for p in exigidos if cobertura[p])
    cumplida = bool(exigidos) and all(cobertura.values())
    return cobertura, informativa_e2e, sesion_200, cumplida


def ejecutar(a, clave, redactar):
    base = a.nucleo.rstrip("/")
    api = base + "/api/v1"
    os.makedirs(a.salida, exist_ok=True)
    zap = Zap(a.zap, clave)
    por_zap = urllib.request.build_opener(urllib.request.ProxyHandler({"http": a.zap, "https": a.zap}))

    if not esperar(lambda: zap.json("/JSON/core/view/version/").get("version"), a.espera_zap):
        print(f"ZAP no responde en {a.zap}", file=sys.stderr)
        return SALIDA_OPERATIVA
    version = zap.json("/JSON/core/view/version/")["version"]
    print(f"ZAP {version} en {a.zap}; núcleo (visto por ZAP) {base}")

    # 1-2 · sesión de demo y replacer
    try:
        token, kyc = sesion_demo(api, por_zap, redactar)
    except (RuntimeError,) + ERRORES_OPERATIVOS as e:
        print(redactar(f"Sesión de demo fallida: {e}"), file=sys.stderr)
        return SALIDA_OPERATIVA
    print(f"Sesión de demo: login 200 (KYC {kyc}); token solo en memoria y en la regla del replacer")
    regla_puesta = False
    try:
        zap.json("/JSON/replacer/action/addRule/", description="ahorra-sesion-demo", enabled="true",
                 matchType="REQ_HEADER", matchRegex="false", matchString="Authorization",
                 replacement="Bearer " + token, initiators="")
        regla_puesta = True
        # 3 · ZAP pide las semillas + los GET de /api/v1 vistos en el e2e (sin consumir códigos OAuth) con la sesión
        previos = {m["url"] for m in mensajes(zap, base)
                   if m["metodo"] == "GET" and ruta_de(m["url"]).startswith("/api/v1/")
                   and "/backoffice/" not in m["url"] and "/consentimientos/callback" not in m["url"]}
        objetivos = sorted({base + s for s in SEMILLAS} | previos)
        for url in objetivos:
            zap.json("/JSON/core/action/accessUrl/", url=url, followRedirects="false")
    finally:
        if regla_puesta:
            try:
                zap.json("/JSON/replacer/action/removeRule/", description="ahorra-sesion-demo")
            except ERRORES_OPERATIVOS:
                pass   # ZAP se destruye al terminar; el fallo original (si lo hay) es el que se informa

    # 4 · escaneo pasivo y reportes
    if not esperar(lambda: zap.json("/JSON/pscan/view/recordsToScan/").get("recordsToScan") == "0", 600, 2):
        print("El escaneo pasivo no terminó en 10 minutos", file=sys.stderr)
        return SALIDA_OPERATIVA
    for nombre, ruta in (("zap-api.html", "/OTHER/core/other/htmlreport/"),
                         ("zap-api-completo.json", "/OTHER/core/other/jsonreport/"),
                         ("zap-api.md", "/OTHER/core/other/mdreport/")):
        with open(os.path.join(a.salida, nombre), "w", encoding="utf-8", newline="\n") as f:
            f.write(redactar(zap.texto(ruta)))

    vistos = mensajes(zap, base)
    with open(os.path.join(a.salida, "zap-api-urls.txt"), "w", encoding="utf-8", newline="\n") as f:
        f.write(f"# URLs del núcleo vistas por ZAP {version} ({len(vistos)} mensajes): método · estado · origen · URL\n")
        for m in sorted(vistos, key=lambda m: m["id"]):
            f.write(redactar(f"{m['metodo']}\t{m['estado']}\t{m['origen']}\t{m['url']}") + "\n")

    acciones = leer_reglas(a.reglas)
    alertas = zap.json("/JSON/alert/view/alerts/", baseurl=base, start=0, count=100000).get("alerts", [])
    resumen = {}
    for al in alertas:
        pid = str(al.get("pluginId"))
        accion = acciones.get(pid, "WARN")
        r = resumen.setdefault(pid, {"pluginId": pid, "alerta": al.get("alert"), "riesgo": al.get("risk"),
                                     "accion": accion, "instancias": 0, "urls": []})
        r["instancias"] += 1
        if len(r["urls"]) < 5 and al.get("url") not in r["urls"]:
            r["urls"].append(al.get("url"))
    fallas = [r for r in resumen.values() if r["accion"] == "FAIL"]

    # 5 · cobertura obligatoria, por ruta y solo con la sesión de ZAP (E-13)
    exigidos = [p.strip() for p in a.exigir.split(",") if p.strip()]
    cobertura, cobertura_e2e, sesion_200, cumplida = evaluar_cobertura(vistos, exigidos)
    informe = {"zap": version, "nucleo": base, "mensajes": len(vistos), "peticionesZapSesionDemo": len(objetivos),
               "rutasExigidasCon200DeLaSesionDeZap": sesion_200,
               "criterioCobertura": "GET 200 en la ruta exigida, pedido por ZAP con la sesión de demo (origen zap-sesion-demo)",
               "cobertura": cobertura, "coberturaSoloInformativaDelE2e": cobertura_e2e,
               "alertas": sorted(resumen.values(), key=lambda r: (r["accion"], r["pluginId"])),
               "fallas": len(fallas)}
    with open(os.path.join(a.salida, "zap-api.json"), "w", encoding="utf-8", newline="\n") as f:
        f.write(redactar(json.dumps(informe, ensure_ascii=False, indent=2)))

    print(f"Mensajes del núcleo vistos: {len(vistos)} · pedidos por ZAP con la sesión de demo: {len(objetivos)}")
    for p, ok in cobertura.items():
        print(f"  cobertura GET {p} con 200 de la sesión de ZAP: {'sí' if ok else 'NO'}"
              f" (e2e, solo informativo: {'sí' if cobertura_e2e[p] else 'no'})")
    for r in sorted(resumen.values(), key=lambda r: (r["accion"], r["pluginId"])):
        print(f"  {r['accion']:6} {r['pluginId']:>6} {r['alerta']} ({r['riesgo']}) ×{r['instancias']}")
    if not cumplida:
        print("Cobertura insuficiente: la sesión de ZAP no obtuvo 200 en todas las rutas exigidas", file=sys.stderr)
        return SALIDA_OPERATIVA
    return SALIDA_FAIL if fallas else SALIDA_OK


if __name__ == "__main__":
    sys.exit(main())
