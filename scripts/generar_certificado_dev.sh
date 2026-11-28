#!/usr/bin/env bash
# =====================================================================================
# Ahorra+ · Certificado TLS autofirmado SOLO DE DESARROLLO para el perfil opt-in `tls` del núcleo.
#
#   bash scripts/generar_certificado_dev.sh            # → backend/data/tls/ (ignorado por Git)
#   AHORRA_TLS_DIR=/otra/ruta bash scripts/generar_certificado_dev.sh
#
# Genera un almacén PKCS12 con un par EC P-256 (SHA256withECDSA), válido 90 días, para localhost, 127.0.0.1 y
# 10.0.2.2 (emulador Android), y una clave de almacén ALEATORIA que se guarda junto al almacén en
# tls-dev.properties (permisos 600). Luego:
#
#   cd backend && ./mvnw spring-boot:run -Dspring-boot.run.profiles=local,tls     # https://localhost:8443
#
# Nada de esto se versiona ni sirve fuera de desarrollo: en producción TLS termina en el API Gateway/WAF con un
# certificado emitido por una CA y la app fija la clave pública (pinning).
# Requiere: keytool (JDK 21) y, opcionalmente, openssl (para la clave aleatoria; si no, /dev/urandom).
# =====================================================================================
set -euo pipefail

RAIZ="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
DIR="${AHORRA_TLS_DIR:-$RAIZ/backend/data/tls}"
ALMACEN="$DIR/nucleo-dev.p12"
PROPIEDADES="$DIR/tls-dev.properties"

command -v keytool >/dev/null 2>&1 || { echo "Falta keytool (JDK 21) en el PATH" >&2; exit 1; }

# Permisos restrictivos ANTES de crear el directorio, el almacén y el archivo de la clave (seg Fase E, E-6)
umask 077
mkdir -p "$DIR"
chmod 700 "$DIR" 2>/dev/null || true

if command -v openssl >/dev/null 2>&1; then
  CLAVE="$(openssl rand -hex 24)"
else
  CLAVE="$(head -c 24 /dev/urandom | od -An -tx1 | tr -d ' \n')"
fi

rm -f "$ALMACEN" "$PROPIEDADES"
keytool -genkeypair -noprompt \
  -alias nucleo -keyalg EC -groupname secp256r1 -sigalg SHA256withECDSA -validity 90 \
  -dname "CN=localhost, OU=Desarrollo, O=Impulsa Tech C.A. (simulacion academica), C=VE" \
  -ext "SAN=dns:localhost,ip:127.0.0.1,ip:10.0.2.2" \
  -storetype PKCS12 -keystore "$ALMACEN" -storepass "$CLAVE" -keypass "$CLAVE" >/dev/null

# La clave del almacén no se imprime; la lee el perfil tls (spring.config.import de este archivo)
printf '# Generado por scripts/generar_certificado_dev.sh — SOLO DESARROLLO, no versionar\nahorra.tls.clave-almacen=%s\n' "$CLAVE" > "$PROPIEDADES"
chmod 600 "$PROPIEDADES" "$ALMACEN" 2>/dev/null || true

echo "Certificado de desarrollo creado en: $ALMACEN"
keytool -list -v -keystore "$ALMACEN" -storepass "$CLAVE" -storetype PKCS12 \
  | grep -E "Owner:|Propietario:|Valid from|Válido desde|Signature algorithm|Algoritmo de firma|SubjectAlternativeName|DNSName|IPAddress" || true
echo "Arranque: cd backend && ./mvnw spring-boot:run -Dspring-boot.run.profiles=local,tls   (https://localhost:8443)"
