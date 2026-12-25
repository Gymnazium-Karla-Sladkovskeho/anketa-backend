# gykas — backend

Minimal, **working** template backend: **Ktor 3 + Exposed (DAO/ORM) + PostgreSQL**, organized with a
**feature-based clean architecture** following the official Ktor recommendations:
<https://ktor.io/docs/server-application-structure.html>

One example feature (`user`) is implemented end-to-end (routes → service → repository → PostgreSQL)
and serves as the template for new features. Starter plugins are wired in minimally: DI
(`ktor-server-di`), Status Pages, JWT auth, Swagger UI, static content, and a smoke test.

---

## Quickstart

Prerequisites: JDK 21 (Gradle auto-provisions a toolchain via the foojay resolver if needed), a
PostgreSQL database and [`just`](https://just.systems/). From the repository root, the root
`justfile` wraps the common commands: `just db`, `just backend`, `just test`, `just build`. The
database runs from the compose file **one folder above** this project (`../docker-compose.yml`,
credentials in `../.env` — the backend reads the same file automatically via a Gradle dotenv plugin,
nothing to export). The direct commands are:

```bash
# from the repository root (one folder up)
docker compose up -d postgres

# from this folder (backend/)
./gradlew run
```

Server starts at <http://localhost:8080>. API routes are mounted under `/api`; `/` and `/static`
are outside the API namespace and reserved for the frontend/static content. Try the smoke-test
endpoint:

```bash
curl http://localhost:8080/                            # 200 "Hello, World!"
```

API docs (Swagger UI) are at <http://localhost:8080/api/openapi>, static content demo at
<http://localhost:8080/static/index.html>. The API itself is exercised by the blackbox
suite (see [Blackbox tests](#blackbox-tests-hurl)).

### API base path

`Application.module()` registers API routes inside a single `route("/api")` and keeps root-level
routes outside it. Clients call `/api/...`; a reverse proxy should forward the `/api` prefix
unchanged and serve everything else from the frontend. The root currently hosts the smoke-test
endpoint and the static demo; when the frontend is served, it takes over `/`. Serving the frontend
from the same backend origin means no CORS configuration is required. Swagger is mounted at
`/api/openapi` and generates paths with the same prefix.

---

## Database migrations

The database schema is defined in Exposed table definitions.

### Generating migration scripts

Migration scripts can be generated using the `runMigrations` Ktor module. This compares the current database schema with the Exposed table definitions and generates the corresponding SQL migration script.

1. Make sure PostgreSQL is running and the database connection is configured in the root `.env` file.
2. Run the migration module:

   ```bash
   cd backend
   ./gradlew run --args="-config=application-migrations.yaml"
   ```

3. The generated SQL scripts are stored in:

   ```text
   backend/src/main/resources/db/migration/
   ```

4. Review the generated SQL script before applying it to the database.

**Important:**
- Generating a migration script does not apply it to the database.
- SQL migrations must currently be applied manually.
- Always review generated SQL, especially statements that drop or modify existing columns or tables.
- Do not run the migration module as part of the normal backend startup.

## How this project was created (exact commands)

1. **Generated** with the [Ktor Project Generator](https://start.ktor.io)
   (group `cz.cvut.fit`, artifact `gykas`, Gradle Kotlin DSL, Netty, YAML config; features:
   ContentNegotiation, kotlinx.serialization, Exposed, PostgreSQL — plus some extras that were later
   removed, see *Decisions*).

2. **Rollback point committed before any changes** (branch `chore/be-structure`):

   ```bash
   git add -A
   git commit -m "chore(be): commit start.ktor.io generated template as rollback point"
   # -> commit 4f7db88
   # To undo everything done after this point:
   git reset --hard 4f7db88
   ```

3. **Baseline build check** of the generated template: `./gradlew build` ✅

4. **Removed the generated sample code** (flat package `cz.cvut.fit`) and extras:

   ```bash
   rm -f src/main/kotlin/*.kt src/main/resources/documentation.yaml
   rm -rf src/main/resources/static src/test
   mkdir -p src/main/kotlin/cz/cvut/fit/gykas/core/database \
            src/main/kotlin/cz/cvut/fit/gykas/core/plugins \
            src/main/kotlin/cz/cvut/fit/gykas/features/user
   ```

   Deleted: `CitySchema.kt` (raw-JDBC sample), `Postgres.kt`, `Exposed.kt`, `UsersService.kt`
   (H2/R2DBC samples), `DI.kt` + `GreetingService.kt` (DI-plugin sample), `Security.kt` (JWT sample),
   `Http.kt` (Swagger sample), `StatusPages.kt`, `main.kt`, static content, OpenAPI spec, sample test.

5. **Added the feature-based structure** described below, trimmed `build.gradle.kts` and
   `gradle/libs.versions.toml`, rewrote `src/main/resources/application.yaml`. The starter **plugins**
   (DI, Status Pages, JWT auth, Swagger UI, static content, test scaffolding) were then **restored** —
   wired minimally into `core/plugins/` instead of the flat demo files; only the generated *demo code*
   (H2/R2DBC samples, raw-JDBC `CitySchema`, `GreetingService`) stayed removed.

6. **Verified** (build + runtime, see *Verification*): `./gradlew build` (runs the test),
   `./gradlew run`, curl CRUD + plugin endpoints.

---

## Project structure (feature-based clean architecture)

Per the Ktor docs, each **feature is a self-contained vertical slice** (routes, service, DTOs,
domain logic); shared/cross-cutting code lives in `core/`:

```
src/main/kotlin/cz/cvut/fit/gykas/
├─ Application.kt                   # fun Application.module() — composition root: wiring + DI
├─ core/                            # shared, feature-independent concerns
│  ├─ database/
│  │  └─ DatabaseFactory.kt         # Exposed Database.connect + schema creation + dbQuery helper
│  └─ plugins/                      # one file per cross-cutting Ktor plugin
│     ├─ Serialization.kt           # ContentNegotiation with kotlinx.serialization JSON
│     ├─ StatusPages.kt             # uncaught exceptions → 500
│     ├─ Security.kt                # JWT bearer auth ("auth-jwt"), configured from application.yaml
│     ├─ Http.kt                    # Swagger UI at /api/openapi (spec from the /api subtree)
│     └─ Routing.kt                 # root-level GET / smoke test (no DB) + /static
└─ features/
   └─ user/                         # one vertical slice; copy this to add a new feature
      ├─ application                # usecases
         └─ UserService.kt          # business logic (place for validation/rules)
      ├─ domain                     # domain models
         ├─ User.kt
         └─ UserRepository.kt       # adapter (interface)
      ├─ infrastructure             # external dependencies (db, redis, firebase, ...)
         ├─ UserTable.kt            # table
         └─ UserRepositoryImpl.kt   # impl specific (db)
      └─ presentation               # crud routes, dto, mappings
         ├─ dto                     # dtos, forms
            ├─ UserRequest
            ├─ UserResponse
            └─ Mapping              # mappings
         └─ UserRoutes.kt           # /users CRUD routes

src/main/resources/
├─ application.yaml                 # ktor modules + postgres.* and jwt.* config (env-overridable)
├─ logback.xml                      # console logging
└─ static/index.html                # served at /static/index.html

src/test/kotlin/cz/cvut/fit/gykas/
└─ ApplicationTest.kt               # smoke test for GET / (runs without a database)
```

Request flow for `GET /users/1`:

```
UserRoutes → UserService → UserRepository → dbQuery → PostgreSQL
```

---

## Code added / changed

### `Application.kt` — composition root

A single Ktor module listed in `application.yaml`. Dependencies are registered in **Ktor's built-in
DI plugin (`ktor-server-di`)** and injected at module boundaries — feature modules still receive
their dependencies explicitly, as the Ktor docs recommend ("a module has no knowledge of how its
dependencies are created"):

```kotlin
fun Application.module() {
    DatabaseFactory.init(environment.config)          // infrastructure

    dependencies {                                    // ktor-server-di registry
        provide { UserRepositoryImpl() }               // Exposed adapter implements UserRepository
        provide { UserService(resolve()) }
    }

    configureSerialization()                          // cross-cutting plugins
    configureStatusPages()
    configureSecurity()
    configureRouting()
    configureHttp()

    val userService: UserService by dependencies      // resolved from the registry
    userModule(userService)                           // feature modules
}
```

### `core/database/DatabaseFactory.kt`

- Composes the JDBC url from `postgres.host` / `postgres.port` / `postgres.db` (Ktor yaml
  substitution is whole-value only) and connects via `org.jetbrains.exposed.v1.jdbc.Database.connect`
  with `postgres.user` / `postgres.password`.
- Creates tables on startup with `SchemaUtils.create(UserTable)` — **template shortcut**; use a
  migration tool (e.g. Flyway) in a real project.
- Exposes `dbQuery { ... }`, a thin wrapper over Exposed's coroutine-safe
  `suspendTransaction(database) { ... }`, so repositories stay one-liners:

```kotlin
suspend fun <T> dbQuery(block: suspend JdbcTransaction.() -> T): T =
    suspendTransaction(DatabaseFactory.database) { block() }
```

### `core/plugins/*` — cross-cutting Ktor plugins (one file each)

- **`Serialization.kt`** — installs `ContentNegotiation { json() }`.
- **`StatusPages.kt`** — `StatusPages` plugin: any uncaught route exception becomes a `500` response.
- **`Security.kt`** — `Authentication` plugin with a named JWT provider (`jwt("auth-jwt")`). Config
  (`secret`, `issuer`, `audience`, `realm`) comes from the `jwt.*` keys in `application.yaml`
  (env-overridable), not hardcoded. **No routes are protected by default** — wrap routes in
  `authenticate("auth-jwt") { ... }` to require a valid bearer token.
- **`Http.kt`** — `Route.configureHttp()` installs `swaggerUI(path = "openapi")` under the `/api`
  route. The OpenAPI document is generated from the `/api` routing subtree only
  (`ktor-server-routing-openapi`), so root-level frontend/static routes are not documented as API
  endpoints. The docs at <http://localhost:8080/api/openapi> always match the registered API routes
  with zero maintenance; generated paths include the `/api` prefix.
- **`Routing.kt`** — `Route.configureRouting()` adds the classic `GET / → "Hello, World!"` smoke-test
  endpoint (no DB needed) and `staticResources("/static", "static")` serving `resources/static`;
  both are registered outside `/api`, so `/` stays available for the frontend.

### `src/test/kotlin/.../ApplicationTest.kt` — smoke test

Uses `ktor-server-test-host` (`testApplication`). It overrides the config with an empty
`MapApplicationConfig` so `application.yaml` (and therefore the full module with its PostgreSQL
connection) is **not** loaded — the test installs only `configureRouting()` and asserts
`GET / → 200 "Hello, World!"`. Runs as part of `./gradlew build`, no database required.

### `features/user/*` — the example feature slice

- **`User.kt`** — plain domain model (`data class User(id, name, email)`), independent of HTTP and DB.
- **`UserTable.kt`** — Exposed `IntIdTable` object (`users` table) **and** the DAO entity
  `UserEntity : IntEntity` with `toDomain()` mapping. This is the ORM part of Exposed.
- **`UserRequest.kt` / `UserResponse.kt`** — serializable HTTP request and response DTOs, so the
  domain model never leaks into the API. **`Mapping.kt`** maps a domain `User` to `UserResponse`.
- **`UserRepositoryImpl.kt`** — persistence (`findAll`, `findById`, `create`, `update`, `delete`) using
  the Exposed DAO API inside `dbQuery`, e.g.:

  ```kotlin
  suspend fun create(name: String, email: String): User = dbQuery {
      UserEntity.new {
          this.name = name
          this.email = email
      }.toDomain()
  }
  ```

- **`AuthService.kt`** — business logic layer (currently a pass-through; add validation/rules here).
- **`AuthRoutes.kt`** — `fun Application.userModule(service: UserService)` with REST CRUD under
  `/users`; maps domain results to status codes (201/200/204/400/404).

### `src/main/resources/application.yaml`

```yaml
ktor:
  deployment:
    port: "$BACKEND_PORT"
  application:
    modules:
      - cz.cvut.fit.gykas.ApplicationKt.module

postgres:
  host: "$POSTGRES_HOST"
  port: "$POSTGRES_PORT"
  db: "$POSTGRES_DB"
  user: "$POSTGRES_USER"
  password: "$POSTGRES_PASSWORD"

jwt:
  secret: "$JWT_SECRET:secret"
  issuer: "$JWT_ISSUER:http://localhost:8080/"
  audience: "$JWT_AUDIENCE:gykas"
  realm: "$JWT_REALM:gykas"
```

**Single source of truth: the `.env` file in the repository root** (the same file docker-compose
reads). The [io.github.dsdolzhenko.dotenv](https://plugins.gradle.org/plugin/io.github.dsdolzhenko.dotenv)
Gradle plugin loads `../.env` into the environment of the `run`/`test` tasks (see
`build.gradle.kts`), so every `"$VAR"` above resolves from `.env` when started via `./gradlew run`.
Every `$VAR` name here exists in `.env` — real environment variables still override it in
deployment. Note: Ktor substitutes only **whole-value** `"$VAR"` references (no mid-string
interpolation), which is why the JDBC url is composed from parts in `DatabaseFactory`.

### `build.gradle.kts` (changed)

The `io.github.dsdolzhenko.dotenv` Gradle plugin is applied and pointed at `../.env`
(`dotenv { files.set(listOf("../.env")) }`), which loads it into the environment of the `run`/`test`
tasks. Dependencies: Ktor + Exposed + PostgreSQL, plus the starter plugins, minimally wired:

```kotlin
dependencies {
    implementation(ktorLibs.server.core)
    implementation(ktorLibs.server.netty)
    implementation(ktorLibs.server.config.yaml)
    implementation(ktorLibs.server.contentNegotiation)
    implementation(ktorLibs.serialization.kotlinx.json)
    implementation(ktorLibs.server.di)
    implementation(ktorLibs.server.statusPages)
    implementation(ktorLibs.server.auth)
    implementation(ktorLibs.server.auth.jwt)
    implementation(ktorLibs.server.swagger)
    implementation(ktorLibs.server.routingOpenapi)

    implementation(libs.exposed.core)
    implementation(libs.exposed.dao)
    implementation(libs.exposed.jdbc)
    implementation(libs.postgresql)

    implementation(libs.logback.classic)

    testImplementation(kotlin("test"))
    testImplementation(ktorLibs.server.testHost)
}
```

### `gradle/libs.versions.toml` (changed)

Removed entries that are no longer used (`exposed-r2dbc`, `h2database-h2`, `h2database-r2dbc`).
Ktor artifacts come from the Ktor version catalog (`io.ktor:ktor-version-catalog:3.6.0`, declared in
`settings.gradle.kts`).

---

## Decisions (and why)

- **Feature-based structure** — recommended by the Ktor docs for medium-sized apps; each feature is a
  vertical slice that can evolve independently. Cross-cutting code (plugins, DB) is in `core/`.
- **Dependency injection via Ktor's built-in `ktor-server-di`** — dependencies are registered in the
  `dependencies { provide { ... } }` registry in `Application.module()` and resolved at module
  boundaries (`val service: UserService by dependencies`), keeping feature-module signatures
  explicit per the Ktor docs. First-party and version-aligned with Ktor (ships from the Ktor version
  catalog, no extra version to manage); the project is expected to grow, so DI is in place from the
  start. (Third-party alternatives like Koin would work the same way, with more features but an
  extra dependency.)
- **Repository interface and implementation are separate** — `UserRepository` in `domain` is the
  persistence port used by `AuthService`; `UserRepositoryImpl` in `infrastructure` implements that
  contract with Exposed/PostgreSQL. `Application.module()` registers the implementation in Ktor DI.
  This keeps application code dependent on the contract rather than the database adapter and allows
  tests or another backend to provide a different implementation.
- **Exposed DAO = the ORM** — Exposed ships two APIs: the SQL-like DSL and the DAO (ORM-style entity)
  API. The template uses the **DAO API** (`IntEntity`, `EntityClass`) since the goal is ORM usage,
  with the classic blocking **JDBC** driver wrapped in `suspendTransaction` for coroutine safety.
  The R2DBC variant was removed to keep a single, simple stack.
- **Single source of truth for environment values: `../.env`** — loaded into the `run`/`test` task
  environment by the `io.github.dsdolzhenko.dotenv` Gradle plugin, so the backend and
  docker-compose always agree (Ktor itself has no dotenv mechanism; its yaml substitution only sees
  process env vars). Defaults after `:` exist only where a sensible dev fallback exists (JWT); the
  database and port have none — if `.env` is missing, startup fails fast and loudly. Running outside
  Gradle (`java -jar`) needs real env vars instead (e.g. `env_file:` in compose).
- **Schema auto-creation on startup** (`SchemaUtils.create`) — keeps the template self-contained and
  runnable with zero setup; documented in-code that migrations (Flyway) belong in real projects.
- **All starter plugins are kept, minimally wired** — DI, Status Pages, JWT auth, Swagger UI, static
  content, and test scaffolding all live in `core/plugins/` (plus `ApplicationTest.kt`), configured
  but not enforced (e.g. no route requires JWT until wrapped in `authenticate("auth-jwt")`). What was
  permanently removed is only the generator's *demo code*: the H2/R2DBC `UsersService` sample, the
  raw-JDBC `CityService` sample, `GreetingService`, and the H2/R2DBC driver dependencies — they
  duplicate or conflict with the real PostgreSQL + Exposed DAO stack.
- **Swagger docs are generated from the `/api` route subtree** — `swaggerUI(path = "openapi")` with
  an explicit `OpenApiDocSource.Routing` over `apiRoute.descendants()` builds the document only from
  the registered API routes, so root-level frontend/static routes stay out of the spec and no spec
  file has to be maintained. (A static spec file can be supplied later if richer descriptions are
  needed.)
- **JWT config lives in `application.yaml`, not code** — with development defaults and env-var
  overrides, same pattern as the database config. The default `secret` is for local development only.
- **API routes live under `/api`; the root is reserved for the frontend** — one top-level
  `route("/api")` in `Application.module()` makes the public contract explicit and lets the frontend
  use the same prefix in development and production. Root-level routes (smoke test, static demo,
  later the SPA) stay outside it. `ktor.deployment.rootPath` was rejected because Ktor 3.6's
  routing-openapi drops the leading slash from generated paths; see ADR-0003.

## HTTP API

API routes live under `/api`; `/` and `/static` are root-level and outside the API namespace.
The prefix is registered once in `Application.module()`. Swagger UI is at `/api/openapi` (spec at
`/api/openapi/documentation.yaml`).

| Method | Path | Access | Body | Success | Errors |
|--------|------|--------|------|---------|--------|
| GET    | `/` | public | — | 200 text | — |
| GET    | `/static/*` | public | — | 200 file | 404 |
| GET    | `/api/openapi` | public | — | 200 Swagger UI | — |
| POST   | `/api/auth` | public | `LoginRequest` | 201 `LoginResponse` | 401 |
| GET    | `/api/auth/me` | authenticated | — | 200 `LoggedInUserResponse` | 401 |
| PATCH  | `/api/auth/password` | authenticated | `SetPasswordRequest` | 204 | 400, 401 |
| POST   | `/api/auth/password/{id}` | admin | — | 201 `ResetOthersPasswordResponse` | 400, 401, 403, 404 |
| GET    | `/api/class` | poll creator, teacher, admin | — | 200 `ClassResponse[]` | 401, 403 |
| GET    | `/api/student?classes=...` | poll creator, teacher, admin | — | 200 `StudentResponse[]` | 400, 401, 403 |
| GET    | `/api/student/{id}` | authenticated; self or elevated role | — | 200 `StudentResponse` | 400, 401, 403, 404 |
| POST   | `/api/student` | admin | `CreateStudentRequest` | 201 `CreateStudentResponse` | 400, 401, 403 |
| PUT    | `/api/student/{id}` | admin | `EditStudentRequest` | 204 | 400, 401, 403, 404 |
| DELETE | `/api/student/{id}` | admin | — | 204 | 400, 401, 403, 404 |
| GET    | `/api/teacher?page=&pageSize=` | admin | — | 200 `Page<TeacherResponse>` | 401, 403 |
| GET    | `/api/teacher/{id}` | authenticated; self or admin | — | 200 `TeacherResponse` | 400, 401, 403, 404 |
| POST   | `/api/teacher` | admin | `CreateTeacherRequest` | 201 `CreateTeacherResponse` | 400, 401, 403 |
| PUT    | `/api/teacher/{id}` | admin | `EditTeacherRequest` | 204 | 400, 401, 403, 404 |
| DELETE | `/api/teacher/{id}` | admin | — | 204 | 400, 401, 403, 404 |

DTO field names are snake_case on the wire. Request examples and role checks are exercised by the
hurl suite in [`blackbox/`](blackbox/README.md).

## Verification (commands actually run, with results)

```bash
# build (compiles and runs the smoke test — no database needed)
./gradlew build                                   # BUILD SUCCESSFUL, test PASSED

# database (the compose service one folder up; on a machine without docker compose,
# the equivalent plain container command was used for verification):
docker compose up -d postgres                     # or:
podman run --name gykas-postgres \
  -e POSTGRES_USER=user -e POSTGRES_PASSWORD=password -e POSTGRES_DB=gykasDB \
  -p 127.0.0.1:5432:5432 -d postgres:17

# run
./gradlew run                                     # Responding at http://0.0.0.0:8080

# plugins (all verified OK)
curl -s localhost:8080/                                  # 200 Hello, World!
curl -s localhost:8080/static/index.html                 # 200 <h1>Hello Ktor!</h1>
curl -s localhost:8080/api/openapi                       # 200 text/html (Swagger UI)
curl -s localhost:8080/api/openapi/documentation.yaml    # 200 generated spec; paths start with /api

# API smoke test (auth/student/teacher) — blackbox hurl suite, all verified OK:
#   ./gradlew run -Penv=test        (terminal 1)
#   blackbox/run.sh                 (terminal 2)
# 16 hurl files, 104 requests, 0 failures
```

## Versions

| Component        | Version  |
|------------------|----------|
| Kotlin           | 2.4.0    |
| Ktor             | 3.6.0    |
| dotenv (Gradle plugin) | 0.1.0 |
| Exposed          | 1.3.1    |
| PostgreSQL JDBC  | 42.7.13  |
| Logback          | 1.5.37   |
| Gradle (wrapper) | 9.5.1    |
| JVM toolchain    | 21       |
| PostgreSQL (compose) | 17   |

## Blackbox tests (hurl)

Hurl black-box API tests live in [`blackbox/`](blackbox/README.md), fully outside the
Gradle build. They run against a dedicated test database (`gykas_test`) on port 8081:

```bash
# terminal 1 — run the app with the test environment
# (the dotenv plugin layers blackbox/test.env over ../.env when -Penv=test is given)
./gradlew run -Penv=test

# terminal 2 — create/reset/seed gykas_test and run the hurl suite
blackbox/run.sh
```

Prerequisites: `hurl` and `psql` installed. See `blackbox/README.md` for details.

## Useful Gradle tasks

| Task             | Description      |
|------------------|------------------|
| `./gradlew build`| Build the project|
| `./gradlew run`  | Run the server (add `-Penv=test` for the blackbox test environment) |
