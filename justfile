set dotenv-load
set windows-shell := ["cmd.exe", "/c"]

db:
    docker compose up -d --wait postgres

db-down:
    docker compose down

demo-data:
    docker compose cp frontend/dev/demo-data.sql postgres:/tmp/demo-data.sql
    docker compose exec -T postgres psql -q -v ON_ERROR_STOP=1 -U "{{ env_var('POSTGRES_USER') }}" -d "{{ env_var('POSTGRES_DB') }}" -f /tmp/demo-data.sql

frontend-install:
    npm --prefix frontend ci

[unix]
backend:
    cd backend && ./gradlew run

[windows]
backend:
    cd backend && .\gradlew.bat run

frontend:
    npm --prefix frontend run dev

dev:
    #!/usr/bin/env bash
    set -euo pipefail
    docker compose up -d --wait postgres
    (cd backend && exec ./gradlew run) &
    backend_pid=$!
    trap 'kill "$backend_pid" 2>/dev/null || true' EXIT
    npm --prefix frontend run dev

[unix]
backend-test:
    cd backend && ./gradlew test

[windows]
backend-test:
    cd backend && .\gradlew.bat test

frontend-check:
    npm --prefix frontend run check
    npm --prefix frontend run lint

test: backend-test frontend-check

[unix]
backend-build:
    cd backend && ./gradlew build

[windows]
backend-build:
    cd backend && .\gradlew.bat build

frontend-build:
    npm --prefix frontend run build

build: backend-build frontend-build
