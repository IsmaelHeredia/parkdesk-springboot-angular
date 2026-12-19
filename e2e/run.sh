#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."

JAR="backend/target/parking-backend-0.0.1-SNAPSHOT.jar"
WEB="frontend/dist/parking-frontend/browser"
COMPOSE=(docker compose -f e2e/docker-compose.yml)

echo "→ 1/4 Compilando el backend (sin tests)…"
(cd backend && mvn -q -DskipTests package)
[ -f "$JAR" ] || { echo "No se encontró $JAR"; exit 1; }

echo "→ 2/4 Compilando el frontend para producción…"
docker compose run --rm -T frontend npx ng build
[ -f "$WEB/index.html" ] || { echo "No se encontró $WEB/index.html"; exit 1; }

E2E_JWT_SECRET="$(openssl rand -base64 48)"
HOST_UID="$(id -u)"
HOST_GID="$(id -g)"
export E2E_JWT_SECRET HOST_UID HOST_GID
export E2E_ARGS="${E2E_ARGS:-}"

cleanup() { "${COMPOSE[@]}" down --remove-orphans >/dev/null 2>&1 || true; }
trap cleanup EXIT
cleanup

echo "→ 3/4 Levantando base de pruebas, backend y web (sin puertos publicados)…"
echo "→ 4/4 Corriendo Playwright…"
set +e
"${COMPOSE[@]}" run --rm playwright
status=$?
set -e

echo
if [ "$status" -eq 0 ]; then
  echo "✔ E2E en verde."
else
  echo "✘ Hubo fallos. Reporte con capturas y trazas: make e2e-report  → http://127.0.0.1:9323"
fi
exit "$status"
