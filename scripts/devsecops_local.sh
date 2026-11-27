#!/usr/bin/env bash
# =====================================================================================
# Ahorra+ · DevSecOps local — R5 del ciclo 2026-11-26-s3 (ronda 2: E-1, E-2, E-5, E-8, E-9)
# Reproduce en tu máquina, con Docker, los mismos controles de .github/workflows/devsecops.yml
# (mismas imágenes con versión + digest fijos y mismas reglas):
#   1. actionlint  · sintaxis de los workflows (incluye shellcheck)
#   2. Semgrep     · pruebas de las reglas propias + SAST (registro + .semgrep/ahorra.yml) + corte ERROR
#   3. Gitleaks    · secretos en TODO el historial de Git y en el árbol que subiría el próximo push
#   4. Trivy fs    · SCA de pom.xml (núcleo y simuladores) y pubspec.lock (app) + configuración (Dockerfiles)
#   5. SBOM        · CycloneDX vía Maven + `trivy sbom` con el mismo corte que CI   (se omite con --sin-maven)
#   6. DAST        · docker compose (proyecto aparte) + Trivy de las imágenes + ZAP: e2e a través del proxy de
#                    ZAP, API autenticada con una sesión de demo (.zap/dast_api.py) y baseline de /backoffice/
#                                                                                   (se omite con --sin-dast)
#
# Uso (Git Bash en Windows, o bash en Linux/macOS), desde la raíz del repositorio:
#   bash scripts/devsecops_local.sh [--sin-maven] [--sin-dast] [--archivar] [--archivar-en <carpeta>]
#     --sin-maven      no invoca mvnw (no genera SBOM CycloneDX)
#     --sin-dast       no levanta docker compose ni ZAP
#     --archivar       copia los reportes a docs/auditorías/2026-11-26-s3-evidencias/devsecops/
#     --archivar-en D  copia los reportes a la carpeta D (implica --archivar). D no debe tener otra corrida
#                      (si ya tiene un resumen.txt el archivado falla: nunca se mezclan corridas, E-15)
# Salida: target/devsecops/ (ignorado por Git) + resumen.txt con el código de salida y el estado de cada paso.
# Códigos de salida del script:
#   0  todo lo pedido corrió y ningún corte encontró hallazgos                 → "Política de corte: OK"
#   1  todo lo pedido corrió y al menos un corte encontró hallazgos bloqueantes → "Política de corte: FALLÓ"
#   2  la evaluación está INCOMPLETA: un paso falló por la herramienta o por una precondición (Docker, SBOM, e2e,
#      puertos ocupados, DAST abortado, cobertura del DAST…). Puede haber además hallazgos: ver los dos contadores.
# "OMITIDO" = lo pidió quien ejecuta (--sin-maven / --sin-dast) y no cuenta como fallo; "ABORTADO" = se pidió y no
# pudo correr, y cuenta como fallo operativo. Un paso de reporte que termina con error también es fallo operativo.
# El DAST usa `docker compose -p ahorra-devsecops`: sus volúmenes son propios y NUNCA toca backend/data/
# ni el volumen pgdata de tu `docker compose up` normal. Aborta si 8080, 8090, 5432 o 8091 ya están ocupados.
# =====================================================================================
# SC2317: las funciones se invocan de forma indirecta a través de `paso` (falso positivo de shellcheck).
# shellcheck disable=SC2317
set -uo pipefail

IMG_ACTIONLINT="rhysd/actionlint:1.7.12@sha256:b1934ee5f1c509618f2508e6eb47ee0d3520686341fec936f3b79331f9315667"
IMG_SEMGREP="semgrep/semgrep:1.184.0@sha256:cc1b68266f267878b39739373ea9985b9a78e5d64497dd875c8de100b22695ed"
IMG_GITLEAKS="ghcr.io/gitleaks/gitleaks:v8.30.1@sha256:c00b6bd0aeb3071cbcb79009cb16a60dd9e0a7c60e2be9ab65d25e6bc8abbb7f"
IMG_TRIVY="aquasec/trivy:0.76.2@sha256:8f6bb947dbc528902e11f2f5be52f7b519f6a39d5d148f41166f2040499768fb"
IMG_ZAP="ghcr.io/zaproxy/zaproxy:2.17.0@sha256:9624669db72f54d86c4b46a7064518bd9bf79d8c61a4c31befa9923489f328af"
CYCLONEDX="org.cyclonedx:cyclonedx-maven-plugin:2.9.3"
PROYECTO_DAST="ahorra-devsecops"
ZAP_CONTENEDOR="ahorra-devsecops-zap"
ZAP_PUERTO=8091
EVIDENCIAS="docs/auditorías/2026-11-26-s3-evidencias/devsecops"
# Código que devuelven Gitleaks y Trivy cuando ENCUENTRAN algo (distinto del 1 de sus errores de ejecución)
COD_HALLAZGO=9

SIN_MAVEN=0; SIN_DAST=0; ARCHIVAR=0
while [ $# -gt 0 ]; do
  case "$1" in
    --sin-maven) SIN_MAVEN=1 ;;
    --sin-dast) SIN_DAST=1 ;;
    --archivar) ARCHIVAR=1 ;;
    --archivar-en) [ $# -ge 2 ] || { echo "--archivar-en requiere una carpeta" >&2; exit 2; }
                   ARCHIVAR=1; EVIDENCIAS="$2"; shift ;;
    -h|--help) sed -n '2,32p' "$0"; exit 0 ;;
    *) echo "Opción desconocida: $1" >&2; exit 2 ;;
  esac
  shift
done

RAIZ="$(cd "$(dirname "$0")/.." && pwd)"
cd "$RAIZ" || exit 2
# Git Bash: evita que MSYS reescriba rutas de contenedor (/src) y usa la ruta Windows para los volúmenes.
# En Docker Desktop los contenedores llegan al anfitrión por host.docker.internal; en Linux se usa la red del host.
case "$(uname -s)" in
  MINGW*|MSYS*|CYGWIN*)
    export MSYS_NO_PATHCONV=1; RAIZ_DOCKER="$(pwd -W)"; ZAP_HOST="host.docker.internal"
    ZAP_RED=(); ZAP_DEMONIO_RED=(-p "127.0.0.1:$ZAP_PUERTO:$ZAP_PUERTO"); ZAP_ESCUCHA="0.0.0.0"
    # Las URL públicas (OAuth del banco simulado y su callback) deben resolverse DENTRO del contenedor de ZAP
    COMPOSE=(docker compose -p "$PROYECTO_DAST" -f docker-compose.yml -f .zap/compose-dast-windows.yml) ;;
  *)
    RAIZ_DOCKER="$RAIZ"; ZAP_HOST="localhost"
    ZAP_RED=(--network host); ZAP_DEMONIO_RED=(--network host); ZAP_ESCUCHA="127.0.0.1"
    COMPOSE=(docker compose -p "$PROYECTO_DAST") ;;
esac

SALIDA="target/devsecops"
ARBOL="target/devsecops-arbol"   # copia del árbol del próximo push: FUERA de la carpeta de reportes, nunca se archiva
# Ronda 3 (E-15): cada corrida empieza con la carpeta de reportes VACÍA, así nunca se archiva un reporte de una corrida
# anterior (p. ej. un SBOM viejo en una corrida con --sin-maven).
rm -rf "$SALIDA" "$ARBOL"
if ! mkdir -p "$SALIDA"; then echo "No se pudo crear $SALIDA" >&2; exit 2; fi
trap 'rm -rf "$ARBOL"' EXIT
RESUMEN="$SALIDA/resumen.txt"
{
  echo "Ahorra+ · DevSecOps local · $(date '+%Y-%m-%dT%H:%M:%S%z')"
  echo "commit: $(git rev-parse HEAD 2>/dev/null || echo '?')  ·  cambios sin confirmar: $(git status --porcelain 2>/dev/null | wc -l | tr -d ' ')"
  echo "docker: $(docker version --format '{{.Server.Version}}' 2>/dev/null || echo 'NO DISPONIBLE')"
  echo "pedido: sbom=$([ "$SIN_MAVEN" = 1 ] && echo no || echo sí) · dast=$([ "$SIN_DAST" = 1 ] && echo no || echo sí)"
} > "$RESUMEN"
HALLAZGOS=0; OPERATIVOS=0; ULTIMO_RC=0

# >>> funciones-probables (las prueba por separado docs/auditorías/…/ronda3/e15-e18-*.txt; no dependen de Docker)
registrar() { printf '%-30s %s\n' "$1" "$2" >> "$RESUMEN"; }
# paso <nombre> <corte|requisito|reporte> <códigos que significan "hallazgo" (p. ej. "1"), o "-"> <comando...>
#   corte:     exit 0 → OK · exit en <códigos> → HALLAZGO (bloqueante) · otro exit → FALLO_OPERATIVO
#   requisito: precondición de otros pasos (SBOM, compose, e2e, ZAP): todo exit ≠ 0 → FALLO_OPERATIVO
#   reporte:   solo informa; un exit ≠ 0 es un error de la herramienta → FALLO_OPERATIVO
paso() {
  local nombre="$1" tipo="$2" codigos="$3"; shift 3
  echo; echo "==> $nombre"
  "$@" > "$SALIDA/$nombre.log.txt" 2>&1
  local rc=$? estado
  tail -n 15 "$SALIDA/$nombre.log.txt"
  if [ "$rc" -eq 0 ]; then
    estado="OK"
  elif [ "$tipo" = corte ] && [[ " $codigos " == *" $rc "* ]]; then
    estado="HALLAZGO"; HALLAZGOS=$((HALLAZGOS + 1))
  else
    estado="FALLO_OPERATIVO"; OPERATIVOS=$((OPERATIVOS + 1))
  fi
  registrar "$nombre" "$(printf 'exit=%-3s %-12s %s' "$rc" "($tipo)" "$estado")"
  ULTIMO_RC=$rc
  return 0
}
omitido() { registrar "$1" "OMITIDO ($2)"; }
abortado() { registrar "$1" "ABORTADO: $2"; OPERATIVOS=$((OPERATIVOS + 1)); }
no_ejecutado() { registrar "$1" "NO EJECUTADO ($2; ya contado arriba)"; }

# Ronda 3 (E-18): la clave efímera de la API de ZAP nunca llega a un archivo (ZAP la escribe en su propio log).
redactar_clave() {
  if [ -n "${ZAP_API_KEY:-}" ]; then sed "s/${ZAP_API_KEY}/<redactado>/g"; else cat; fi
}
# Comprobación final: ningún archivo de la corrida contiene la clave. Si alguno la tiene, es un fallo operativo y ese
# archivo no se archiva (se borra de la salida).
verificar_sin_clave() {
  [ -n "${ZAP_API_KEY:-}" ] || return 0
  local con; con="$(grep -rlF -- "$ZAP_API_KEY" "$SALIDA" 2>/dev/null)"
  if [ -n "$con" ]; then
    registrar "clave-zap-en-archivos" "FALLO_OPERATIVO: $(echo "$con" | wc -l | tr -d ' ') archivo(s) con la clave; se eliminan"
    OPERATIVOS=$((OPERATIVOS + 1))
    echo "$con" | while IFS= read -r f; do rm -f "$f"; done
  else
    registrar "clave-zap-en-archivos" "OK (0 archivos)"
  fi
}
# Ronda 3 (E-15): archiva SOLO lo que produjo esta corrida (la salida empezó vacía), en un destino sin otra corrida, y
# cuenta como fallo operativo cualquier error de mkdir/cp o una copia que no coincide byte a byte.
archivar() {
  if ! mkdir -p "$EVIDENCIAS" 2>/dev/null || [ ! -d "$EVIDENCIAS" ] || [ ! -w "$EVIDENCIAS" ]; then
    registrar "archivado" "FALLO_OPERATIVO: no se pudo crear o escribir $EVIDENCIAS"
    OPERATIVOS=$((OPERATIVOS + 1)); ARCHIVADO=0; return 0
  fi
  if [ -e "$EVIDENCIAS/resumen.txt" ]; then
    registrar "archivado" "FALLO_OPERATIVO: $EVIDENCIAS ya tiene otra corrida (resumen.txt); usa una carpeta nueva"
    OPERATIVOS=$((OPERATIVOS + 1)); ARCHIVADO=0; return 0
  fi
  local n=0 err=0 f
  while IFS= read -r f; do
    [ "$f" = "$RESUMEN" ] && continue      # resumen.txt se copia al final, ya con el resultado del archivado
    if cp "$f" "$EVIDENCIAS/" 2>/dev/null && cmp -s "$f" "$EVIDENCIAS/$(basename "$f")"; then n=$((n + 1)); else err=$((err + 1)); fi
  done < <(find "$SALIDA" -maxdepth 2 -type f \( -name '*.sarif' -o -name '*.json' -o -name '*.html' -o -name '*.md' -o -name '*.txt' \))
  if [ "$err" -gt 0 ]; then
    registrar "archivado" "FALLO_OPERATIVO: $err copia(s) fallidas o distintas ($n correctas) en $EVIDENCIAS"
    OPERATIVOS=$((OPERATIVOS + 1)); ARCHIVADO=0
  else
    registrar "archivado" "OK: $n archivo(s) + resumen.txt en $EVIDENCIAS"; ARCHIVADO=1
  fi
}

terminar() {
  ARCHIVADO=0
  verificar_sin_clave
  [ "$ARCHIVAR" = 1 ] && archivar
  echo "hallazgos bloqueantes: $HALLAZGOS · fallos operativos o de precondición: $OPERATIVOS" >> "$RESUMEN"
  if [ "$ARCHIVADO" = 1 ]; then
    if cp "$RESUMEN" "$EVIDENCIAS/" 2>/dev/null && cmp -s "$RESUMEN" "$EVIDENCIAS/resumen.txt"; then
      echo "Reportes de esta corrida copiados a $EVIDENCIAS/"
    else
      OPERATIVOS=$((OPERATIVOS + 1)); echo "No se pudo copiar resumen.txt a $EVIDENCIAS/ (fallo operativo)" >&2
    fi
  elif [ "$ARCHIVAR" = 1 ]; then
    echo "El archivado NO se completó (ver la línea 'archivado' del resumen)." >&2
  fi
  echo; echo "==> Resumen ($RESUMEN)"; cat "$RESUMEN"
  if [ "$OPERATIVOS" -gt 0 ]; then
    echo "Política de corte: INCOMPLETA ($OPERATIVOS paso(s) no pudieron evaluar; $HALLAZGOS con hallazgos). NO es un verde."
    exit 2
  elif [ "$HALLAZGOS" -gt 0 ]; then
    echo "Política de corte: FALLÓ ($HALLAZGOS corte(s) con hallazgos bloqueantes)"
    exit 1
  fi
  echo "Política de corte: OK"
  exit 0
}
# <<< funciones-probables

if ! docker version --format '{{.Server.Version}}' > /dev/null 2>&1; then
  echo "Docker no está disponible: abre Docker Desktop y vuelve a ejecutar."
  abortado docker "Docker no disponible (ningún control corrió)"
  terminar
fi

dk() { docker run --rm -v "$RAIZ_DOCKER:/src" -w /src "$@"; }
# Trivy resuelve los pom.xml primero contra la caché local de Maven (~/.m2, montada SOLO LECTURA) y luego contra
# Maven Central: así no depende de la red (Central respondió 429 a la ráfaga de una misma IP el 2026-11-26).
M2_MONTAJE=()
if [ -d "${HOME}/.m2/repository" ]; then
  M2_LOCAL="${HOME}/.m2"
  case "$(uname -s)" in MINGW*|MSYS*|CYGWIN*) M2_LOCAL="$(cd "$M2_LOCAL" && pwd -W)" ;; esac
  M2_MONTAJE=(-v "$M2_LOCAL:/root/.m2:ro")
fi
# TRIVY_TIMEOUT: el análisis del repo completo tardó 4:36 en la ronda 2 y superó los 5 min por defecto con la máquina
# cargada (ronda 3); un timeout se cuenta como fallo operativo, no como verde, pero se da margen.
trivy() { docker run --rm -e TRIVY_TIMEOUT=15m -v "$RAIZ_DOCKER:/src" -v ahorra-trivy-cache:/root/.cache "${M2_MONTAJE[@]}" -w /src "$IMG_TRIVY" "$@"; }

# 1 · Workflows
paso actionlint corte 1 docker run --rm -v "$RAIZ_DOCKER:/repo" -w /repo "$IMG_ACTIONLINT" -no-color

# 2 · SAST (alcance de CI + tablero de KPIs, scripts y ayudantes de ZAP; ver E-8 en -cambios.md para los límites)
paso semgrep-test corte 1 dk "$IMG_SEMGREP" semgrep --test --metrics=off --config .semgrep/ahorra.yml .semgrep/tests/ahorra.java
# --no-git-ignore: en local también se analizan los archivos nuevos aún no versionados (código recién generado).
paso semgrep-scan reporte - dk "$IMG_SEMGREP" semgrep scan --metrics=off --disable-version-check --no-git-ignore \
  --config p/java --config p/owasp-top-ten --config p/github-actions --config p/dockerfile \
  --config p/javascript --config p/python --config .semgrep/ahorra.yml \
  --sarif-output="$SALIDA/semgrep.sarif" --json-output="$SALIDA/semgrep.json" \
  backend/src/main mocks/simuladores/src/main .github backend/Dockerfile mocks/simuladores/Dockerfile \
  tablero-kpis scripts .zap
paso semgrep-corte corte 1 dk "$IMG_SEMGREP" semgrep scan --metrics=off --disable-version-check --no-git-ignore --error --severity ERROR \
  --config .semgrep/ahorra.yml backend/src/main mocks/simuladores/src/main

# 3 · Secretos: (a) historial completo de Git; (b) el árbol que subiría el próximo push (versionado + nuevo no
#     ignorado por .gitignore), para anticipar el job `secretos` antes de pedir permiso de push.
paso gitleaks corte "$COD_HALLAZGO" docker run --rm -v "$RAIZ_DOCKER:/repo" -w /repo \
  -e GIT_CONFIG_COUNT=1 -e GIT_CONFIG_KEY_0=safe.directory -e GIT_CONFIG_VALUE_0='*' \
  "$IMG_GITLEAKS" git /repo --config /repo/.gitleaks.toml --redact --no-banner --exit-code "$COD_HALLAZGO" \
  --report-format sarif --report-path "/repo/$SALIDA/gitleaks.sarif"
arbol_publicable() {
  rm -rf "$ARBOL" && mkdir -p "$ARBOL" &&
  git ls-files -z --cached --others --exclude-standard |
    tar --null --ignore-failed-read -cf - -T - | tar -xf - -C "$ARBOL" &&
  echo "archivos en la copia: $(find "$ARBOL" -type f | wc -l | tr -d ' ')"
}
paso arbol-publicable requisito - arbol_publicable
if [ "$ULTIMO_RC" -eq 0 ]; then
  paso gitleaks-arbol corte "$COD_HALLAZGO" docker run --rm -v "$RAIZ_DOCKER/$ARBOL:/arbol:ro" \
    -v "$RAIZ_DOCKER/$SALIDA:/salida" -w /arbol "$IMG_GITLEAKS" dir . --config /arbol/.gitleaks.toml --redact \
    --no-banner --exit-code "$COD_HALLAZGO" --report-format sarif --report-path /salida/gitleaks-arbol.sarif
else
  no_ejecutado gitleaks-arbol "falló arbol-publicable"
fi

# 4 · SCA en modo filesystem (no requiere Maven: Trivy resuelve el pom.xml contra ~/.m2 o Maven Central)
SALTOS=(--skip-dirs backend/data --skip-dirs backend/target --skip-dirs mocks/simuladores/target --skip-dirs target
        --skip-dirs mobile/ahorra_mas_app/build --skip-dirs mobile/ahorra_mas_app/.dart_tool)
paso trivy-fs-nucleo reporte - trivy fs --no-progress --scanners vuln "${SALTOS[@]}" --format json --output "$SALIDA/trivy-fs-nucleo.json" backend
paso trivy-fs-simuladores reporte - trivy fs --no-progress --scanners vuln "${SALTOS[@]}" --format json --output "$SALIDA/trivy-fs-simuladores.json" mocks/simuladores
paso trivy-fs-app reporte - trivy fs --no-progress --scanners vuln "${SALTOS[@]}" --format json --output "$SALIDA/trivy-fs-app.json" mobile/ahorra_mas_app
paso trivy-config reporte - trivy config "${SALTOS[@]}" --format json --output "$SALIDA/trivy-config.json" .
paso trivy-corte corte "$COD_HALLAZGO" trivy fs --no-progress --scanners vuln "${SALTOS[@]}" --severity CRITICAL --ignore-unfixed --exit-code "$COD_HALLAZGO" .

# 5 · SBOM CycloneDX (Maven) + trivy sbom, con el MISMO corte que CI (devsecops.yml, job sca)
if [ "$SIN_MAVEN" = 0 ]; then
  # M-02 (Ola 3): en Git Bash `sh ./mvnw` falla (ClassNotFoundException del Launcher de plexus); allí se usa .\mvnw.cmd vía
  # `cmd /c` (con MSYS_NO_PATHCONV=1 exportado arriba, `cmd //c` abriría un cmd interactivo; la ruta relativa explícita es
  # porque con NoDefaultCurrentDirectoryInExePath=1 cmd no busca en la carpeta actual). Linux/macOS/CI: sin cambios.
  sbom() { (cd "$1" && case "$(uname -s)" in MINGW*|MSYS*|CYGWIN*) cmd /c '.\mvnw.cmd' -B -q "$CYCLONEDX:makeBom" -DoutputFormat=json -DoutputName=bom ;; *) sh ./mvnw -B -q "$CYCLONEDX:makeBom" -DoutputFormat=json -DoutputName=bom ;; esac) && cp "$1/target/bom.json" "$SALIDA/sbom-$2.cdx.json"; }
  for par in "backend nucleo" "mocks/simuladores simuladores"; do
    read -r dir nombre <<< "$par"
    paso "sbom-$nombre" requisito - sbom "$dir" "$nombre"
    if [ "$ULTIMO_RC" -eq 0 ]; then
      paso "trivy-sbom-$nombre" reporte - trivy sbom --no-progress --format json --output "$SALIDA/trivy-sbom-$nombre.json" "$SALIDA/sbom-$nombre.cdx.json"
      paso "trivy-sbom-corte-$nombre" corte "$COD_HALLAZGO" trivy sbom --no-progress --severity CRITICAL --ignore-unfixed --exit-code "$COD_HALLAZGO" "$SALIDA/sbom-$nombre.cdx.json"
    else
      no_ejecutado "trivy-sbom-$nombre" "falló sbom-$nombre"
    fi
  done
else
  omitido sbom "--sin-maven"
fi

# 6 · DAST básico
puerto_ocupado() { curl -s -o /dev/null --max-time 3 "http://127.0.0.1:$1/"; [ $? -ne 7 ]; }   # 7 = nadie escucha
if [ "$SIN_DAST" = 1 ]; then
  omitido dast "--sin-dast"
else
  ocupados=""
  for p in 8080 8090 5432 "$ZAP_PUERTO"; do puerto_ocupado "$p" && ocupados="$ocupados $p"; done
  if [ -n "$ocupados" ]; then
    echo "DAST abortado: puertos ya en uso:$ocupados (apaga tu núcleo, simuladores, PostgreSQL o ZAP antes)."
    abortado dast "puertos en uso:$ocupados"
  else
    levantar() {
      "${COMPOSE[@]}" up --build -d || return 1
      for _ in $(seq 1 90); do
        curl -fsS http://localhost:8080/actuator/health 2>/dev/null | grep -q '"UP"' && return 0
        sleep 5
      done
      return 1
    }
    zap_demonio() {
      docker rm -f "$ZAP_CONTENEDOR" > /dev/null 2>&1
      docker run -d --name "$ZAP_CONTENEDOR" "${ZAP_DEMONIO_RED[@]}" "$IMG_ZAP" zap.sh -daemon -host "$ZAP_ESCUCHA" \
        -port "$ZAP_PUERTO" -config api.key="$ZAP_API_KEY" -config 'api.addrs.addr.name=.*' -config api.addrs.addr.regex=true || return 1
      for _ in $(seq 1 60); do
        curl -fsS -x "http://127.0.0.1:$ZAP_PUERTO" "http://zap/JSON/core/view/version/?apikey=$ZAP_API_KEY" > /dev/null 2>&1 && { echo "ZAP listo"; return 0; }
        sleep 3
      done
      return 1
    }
    e2e_por_zap() {   # urllib respeta http_proxy; sin no_proxy, localhost también pasa por ZAP
      env -u no_proxy -u NO_PROXY http_proxy="http://127.0.0.1:$ZAP_PUERTO" HTTP_PROXY="http://127.0.0.1:$ZAP_PUERTO" \
        python scripts/prueba_e2e.py --nucleo "http://$ZAP_HOST:8080" --simuladores "http://$ZAP_HOST:8090"
    }
    baseline_backoffice() {
      mkdir -p "$SALIDA/zap" && cp .zap/reglas.tsv "$SALIDA/zap/" && chmod -R a+rwx "$SALIDA/zap"
      docker run --rm "${ZAP_RED[@]}" -v "$RAIZ_DOCKER/$SALIDA/zap:/zap/wrk:rw" "$IMG_ZAP" \
        zap-baseline.py -t "http://$ZAP_HOST:8080/backoffice/" -c reglas.tsv -I \
        -r zap-baseline.html -J zap-baseline.json -w zap-baseline.md
    }
    imagenes() { docker run --rm -e TRIVY_TIMEOUT=15m -v /var/run/docker.sock:/var/run/docker.sock -v ahorra-trivy-cache:/root/.cache -v "$RAIZ_DOCKER/$SALIDA:/salida" "$IMG_TRIVY" "$@"; }
    ZAP_API_KEY="$(od -An -tx1 -N16 /dev/urandom | tr -d ' \n')"; export ZAP_API_KEY   # efímera; redactada en logs (E-18) y verificada al terminar
    paso compose-up requisito - levantar
    if [ "$ULTIMO_RC" -eq 0 ]; then
      for img in nucleo simuladores; do
        paso "trivy-imagen-$img" reporte - imagenes image --no-progress --format json --output "/salida/trivy-imagen-$img.json" "$PROYECTO_DAST-$img"
        paso "trivy-imagen-corte-$img" corte "$COD_HALLAZGO" imagenes image --no-progress --severity CRITICAL --ignore-unfixed --exit-code "$COD_HALLAZGO" "$PROYECTO_DAST-$img"
      done
      paso zap-demonio requisito - zap_demonio
      if [ "$ULTIMO_RC" -eq 0 ]; then
        paso prueba-e2e-por-zap requisito - e2e_por_zap
        paso zap-api-autenticada corte 1 python -I .zap/dast_api.py --zap "http://127.0.0.1:$ZAP_PUERTO" \
          --nucleo "http://$ZAP_HOST:8080" --reglas .zap/reglas.tsv --salida "$SALIDA/zap"
      else
        no_ejecutado prueba-e2e-por-zap "falló zap-demonio"; no_ejecutado zap-api-autenticada "falló zap-demonio"
      fi
      docker logs "$ZAP_CONTENEDOR" 2>&1 | redactar_clave > "$SALIDA/zap-demonio.log.txt"   # E-18
      docker rm -f "$ZAP_CONTENEDOR" > /dev/null 2>&1
      paso zap-baseline-backoffice corte 1 baseline_backoffice
    else
      no_ejecutado zap "falló compose-up"
    fi
    "${COMPOSE[@]}" logs --no-color > "$SALIDA/compose.log.txt" 2>&1
    "${COMPOSE[@]}" down -v > /dev/null 2>&1
  fi
fi

terminar
