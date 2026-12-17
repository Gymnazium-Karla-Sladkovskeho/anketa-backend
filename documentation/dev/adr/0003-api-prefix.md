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

The frontend is planned to be served by the backend on the same origin, so browser requests to the
API stay same-origin and no CORS configuration is needed.

## Decision

API routes and Swagger UI are registered inside a single top-level `route("/api")` in
`Application.module()`. Feature modules keep their relative route definitions. Swagger generates its
document from the `/api` subtree only, so frontend/static routes do not appear in the API spec.
Root-level routes (the smoke test, the static demo and later the frontend/SPA) stay outside `/api`,
so the root is reserved for the frontend. `ktor.deployment.rootPath` was considered but rejected because Ktor
3.6's routing-openapi generates paths without the leading slash (`api/auth`) when it is used; the
route wrapper produces `/api/auth`.

## Consequences

- The public API contract is `/api/...`; clients need no proxy rewrite. The Vite proxy must stop
  stripping the prefix in a separate frontend change.
- Serving the frontend from the same Ktor application keeps browser requests same-origin, so no CORS
  configuration is required.
- Blackbox `baseUrl` and the API routes use `/api`; the CI readiness check and `rootUrl` use `/`.
- `/` is not an API endpoint: it currently serves the smoke test and `/static` serves the demo;
  when the frontend is served, it takes over the root.
- Swagger UI is at `/api/openapi` and generated OpenAPI paths include the `/api` prefix.
- A reverse proxy should forward `/api` unchanged and serve everything else from the frontend.
- The old unprefixed API paths are removed without aliases; the frontend in this repository is the
  only known consumer.
