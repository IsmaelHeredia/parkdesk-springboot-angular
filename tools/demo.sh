#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."

env_value() { grep -E "^$1=" .env 2>/dev/null | head -n1 | cut -d= -f2- || true; }
DB_USER="$(env_value POSTGRES_USER)"; DB_USER="${DB_USER:-parking_user}"
DB_NAME="$(env_value POSTGRES_DB)";   DB_NAME="${DB_NAME:-parking}"

run_sql() { docker compose exec -T db psql -U "$DB_USER" -d "$DB_NAME" -v ON_ERROR_STOP=1 "$@"; }
is_number() { [[ "$1" =~ ^[0-9]+$ ]]; }

case "${1:-}" in
  load)
    days="${2:-45}"; active="${3:-14}"
    is_number "$days" && is_number "$active" || { echo "Los parámetros deben ser números."; exit 1; }
    [ "$days" -ge 1 ] && [ "$days" -le 365 ] || { echo "Los días deben estar entre 1 y 365."; exit 1; }
    echo "Cargando $days días de actividad y $active vehículos adentro…"
    run_sql -v days="$days" -v active_now="$active" -f - < tools/demo/seed.sql
    echo "Listo. Abrí http://localhost:4200"
    ;;
  clear)
    run_sql -f - < tools/demo/clear.sql
    echo "Datos de demostración eliminados."
    ;;
  status)
    run_sql -c "SELECT count(*) AS sesiones_de_demostracion FROM demo_session_ids;" 2>/dev/null \
      || echo "No hay datos de demostración cargados."
    ;;
  *)
    echo "Uso: bash tools/demo.sh load [días=45] [vehículos_adentro=14] | clear | status"
    exit 1
    ;;
esac
