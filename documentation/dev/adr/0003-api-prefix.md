# ADR-0003: Mount the backend API under /api

- **Status:** Proposed
- **Date:** 2026-12-09
- **Related:** ADR-0001 (blackbox test URLs), frontend API client

## Context

The frontend already uses `/api` as its API base and the Vite development proxy strips the prefix
before forwarding. The backend served its routes at `/auth`, `/class`, `/student`, `/teacher`, so
every proxy (development and production) had to know about the rewrite. Swagger and the blackbox
tests documented unprefixed paths, which differed from what clients actually called. Deploying the
frontend and backend on one origin also makes an unprefixed namespace ambiguous.

## Decision

All backend routes — the API, Swagger UI, the smoke-test endpoint and the static demo — are
registered inside a single top-level `route("/api")` in `Application.module()`. Feature modules keep
their relative route definitions. `ktor.deployment.rootPath` was considered but rejected because
Ktor 3.6's routing-openapi generates paths without the leading slash (`api/auth`) when it is used;
the route wrapper produces `/api/auth`.

## Consequences

- The public API contract is `/api/...`; clients need no proxy rewrite. The Vite proxy must stop
  stripping the prefix in a separate frontend change.
- Blackbox `baseUrl` and the CI readiness check use `/api`.
- `/` is no longer served; the smoke-test endpoint is at `/api/`.
- Swagger UI is at `/api/openapi` and generated OpenAPI paths include the `/api` prefix.
- A reverse proxy should forward `/api` unchanged.
- The old unprefixed paths are removed without aliases; the frontend in this repository is the only
  known consumer.
