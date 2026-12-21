#!/usr/bin/env bash
# Starts the whole application for local development: database, backend, frontend.
# Ctrl+C stops everything it started; the data stays in the Docker volume.
set -euo pipefail
cd "$(dirname "$0")/../.."

# shellcheck source=../../.env
source .env

port_in_use() { (exec 3<>"/dev/tcp/127.0.0.1/$1") 2>/dev/null; }

if ! docker info >/dev/null 2>&1; then
  echo "Docker is not running. Start it and try again." >&2
  exit 1
fi
if port_in_use "$BACKEND_PORT"; then
  echo "Port $BACKEND_PORT is taken, the backend may already be running. Stop it and try again." >&2
  exit 1
fi

backend_pid=''
started_db=''
cleanup() {
  trap '' INT TERM
  echo 'Stopping...'
  if [[ -n "$backend_pid" ]]; then
    kill "$backend_pid" 2>/dev/null || true
    wait "$backend_pid" 2>/dev/null || true
  fi
  if [[ -n "$started_db" ]]; then docker compose stop postgres; fi
}
trap cleanup EXIT

# Reuse a running database. Otherwise move to the next free port when another
# PostgreSQL already occupies the one from .env.
if running=$(docker compose port postgres 5432 2>/dev/null) && [[ -n "$running" ]]; then
  POSTGRES_PORT=${running##*:}
else
  while port_in_use "$POSTGRES_PORT"; do POSTGRES_PORT=$((POSTGRES_PORT + 1)); done
  started_db=1
fi
export POSTGRES_PORT
echo "Database: port $POSTGRES_PORT"
docker compose up -d --wait postgres

echo "Backend: port $BACKEND_PORT (the first start takes a few minutes)"
(cd backend && exec ./gradlew run --console=plain --args="-P:postgres.port=$POSTGRES_PORT") &
backend_pid=$!
until curl -s -o /dev/null "http://localhost:$BACKEND_PORT/"; do
  if ! kill -0 "$backend_pid" 2>/dev/null; then
    echo 'The backend did not start, see the output above.' >&2
    exit 1
  fi
  sleep 1
done

# Nobody can sign in to an empty database, so fill it with the demo accounts.
sql() {
  docker compose exec -T postgres \
    psql -q -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d "$POSTGRES_DB" "$@"
}
if [[ $(sql -tAc 'SELECT count(*) FROM users' </dev/null) == 0 ]]; then
  sql <frontend/dev/demo-data.sql
  echo 'Demo data loaded. Sign in as admin, ucitel1 or student1 with the password "test".'
fi

cd frontend
# Install packages on the first start and whenever package-lock.json changed.
if [[ package-lock.json -nt node_modules/.package-lock.json ]]; then npm ci; fi
API_PROXY_TARGET="http://localhost:$BACKEND_PORT" npm run dev
