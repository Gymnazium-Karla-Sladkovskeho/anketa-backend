# SP2 / Anketa GYKAS — Frontend

School survey application for Gymnázium Karla Sladkovského. The frontend is developed separately from the Kotlin backend and connects to the Kotlin HTTP API.

## Run locally

You need Docker (running), Node.js 22.12 or newer, JDK 21 and [`just`](https://just.systems/). Run `just --list` in the repository root to see all available commands.

### Just looking at the frontend

For backend developers and anyone who only wants to see the frontend:

1. Start Docker. On macOS and Windows that is Docker Desktop; it may already run in the background with only an icon in the menu bar or the system tray.
2. Install the frontend dependencies once, and again after `package-lock.json` changes:

   ```sh
   just frontend-install
   ```

3. Run `just dev`. It starts PostgreSQL, the Kotlin backend and the frontend, whose address it prints at the end (usually <http://localhost:5173>). On Windows use Git Bash, or follow [Step by step](#step-by-step-windows-or-separate-terminals).
4. After the backend prints `Responding at http://0.0.0.0:8080`, load the demo data once in another terminal:

   ```sh
   just demo-data
   ```

5. Open <http://localhost:5173> and sign in as `admin`, `ucitel1` or `student1` with the password `test`. All demo accounts are listed in [Demo data](#demo-data).
6. Ctrl+C stops the backend and frontend; PostgreSQL keeps running. Stop it with `just db-down`; the data stays in the Docker volume.

Users, classes, student lists and templates work. Surveys are not in the backend on `main` yet, so their screens say that the section is not available.

If templates fail to load, your local database is older than they are: the backend does not update existing tables by itself. Apply the newest script from `backend/src/main/resources/db/migration` once, see [Database migrations](../backend/README.md#database-migrations).

### Step by step (Windows, or separate terminals)

Run each step in its own terminal, from the repository root. The `just` recipes work in PowerShell, cmd and bash.

1. Database:

   ```sh
   just db
   ```

2. Backend. Wait for `Responding at http://0.0.0.0:8080`; the first start downloads Gradle and takes a few minutes. It also creates the tables.

   ```sh
   just backend
   ```

3. Demo data, only once, into an empty database (see [Demo data](#demo-data)):

   ```sh
   just demo-data
   ```

4. Frontend. Install dependencies first if you have not already (`just frontend-install`), then start the dev server and open <http://localhost:5173>.

   ```sh
   just frontend
   ```

To stop, press Ctrl+C in the backend and frontend terminals, then run `just db-down`. The data stays in the Docker volume.

If another PostgreSQL already uses port 5432, change `POSTGRES_PORT` in the root `.env` to a free port, for example `5433`, before starting. Docker Compose and the backend both read that file.

The Vite proxy forwards `/api` to `http://localhost:8080`. To use another backend address, copy `frontend/.env.example` to `frontend/.env.local`, set `API_PROXY_TARGET` and restart the frontend. A forgotten `frontend/.env.local` is the usual reason why the frontend talks to the wrong backend, so check it when sign-in fails.

### Demo data

`dev/demo-data.sql` fills a local database with an administrator, teachers, classes, students and student lists, all invented. The password of every account is `test`, so never load the file outside local development. `just demo-data` loads it into an empty database once the backend has created the tables.

| Username | Account |
| --- | --- |
| `admin` | Administrator |
| `ucitel1`, `ucitel2` | Teachers |
| `ucitel3` | Deactivated teacher |
| `student1` to `student20` | Students, five in each of the classes 1.A to 4.A |

Existing data is kept. Loading the file again fails on the taken usernames and changes nothing.

## Current functionality

The backend on `main` offers authentication, users, classes, student lists and templates. Surveys, responses, results and PDF are not implemented yet. Screens that need them call the routes from the draft Swagger and show that the section is not available.

| Area | Implemented | Remaining |
| --- | --- | --- |
| Authentication | Login through `POST /auth` and `GET /auth/me`, logout, role guards, account page with password change, session kept across a refresh | Forced password change at the first sign-in (needs a backend flag) |
| Student home | Open surveys assigned to the student, nearest deadline first, with a warning when three or fewer days remain | Submission/completion tracking |
| Survey form | Responsive preview with text, single-choice, a four-point agreement scale | Sending and storing responses |
| Teacher home | Own surveys in active, scheduled and closed tabs, search, create, author detail, closing-date change/reopening, confirmed deletion and PDF entry point | Real-backend participant assignment and response charts |
| Templates | Personal and administrator global template CRUD; global templates usable for surveys | Marking a question as mandatory |
| Student groups | Teacher/admin group CRUD, class and name filters, bulk selection and membership editing | Updating participants of existing surveys |
| Users | Administrator student/teacher CRUD, teacher activation, password reset, generated credentials; CSV import page without function | CSV import (no backend endpoint yet); backend integration verification |
| Results and PDF | Author-only results entry point and backend PDF download with optional separately confirmed deletion | Charts, responses UI, aggregation and a running backend PDF endpoint |


Scheduled surveys have an opening date in the future; they are not editable drafts. Closed surveys are determined by their closing date; this does not indicate whether a student submitted a response.

## Interface

- The Bearer token and the signed-in user are kept in `sessionStorage`: a page refresh keeps the session, closing the tab or signing out ends it. Why, and what should replace it: [ADR-0005](../documentation/dev/adr/0005-session-storage.md).
- Czech by default, with an English switch. The choice is remembered in the browser. Survey content stays in the language supplied by the API.
- The theme follows the system until the user switches it; the choice is remembered in the browser.
- Teachers and administrators have a side menu, which becomes a slide-out panel on phones. Students have no menu; their name in the header opens the account page.
- The open tab of a list is part of the URL (`?tab=`), so the back button and links restore it.
- Finished actions and failed deletions are reported by a short notification; form errors stay next to the form and the first invalid field gets focus.
- Leaving a form with unsaved changes asks for confirmation.

## Stack and structure

SvelteKit 2, Svelte 5 Runes, TypeScript in strict mode, Tailwind CSS v4, [shadcn-svelte](https://www.shadcn-svelte.com/) and Vite. Rendering is client-side only (`ssr = false`).

```text
src/
├── routes/
│   ├── (public)/             # Login
│   ├── (account)/            # /account, all roles
│   ├── (student)/            # /fill and /fill/[id]
│   ├── (teacher)/            # /surveys, /surveys/..., /templates, /student-groups
│   └── (admin)/              # /admin/...
└── lib/
    ├── features/             # auth, surveys, survey-editor, survey-filling,
    │                         # templates, users, admin, student-groups
    ├── core/                 # api, i18n, styles, ui, utils
    ├── paraglide/            # generated from messages/, not committed
    └── assets/               # SVG branding, favicon and login background

messages/                     # cs.json and en.json interface texts
dev/                          # demo data for local development
docs/api/                     # API contract notes and sources of truth
```

Dependency direction: `routes → features → core`. Routes compose features and handle routing, loading and role layouts. Route data is loaded in `+page.ts`; admin screens use `invalidateAll()` or local updates after mutations instead of duplicating fetch state in components. Feature consumers import through the feature's `index.ts`; feature implementation details remain private. Feature folders contain `api/`, `components/` and `model/` only as needed.

### UI components

Subfolders of `core/ui` hold shadcn-svelte components. They are our source code, so they can be edited; add another one with `npx shadcn-svelte@latest add <name>` and check the diff before overwriting an existing one. Files directly in `core/ui` (`AppShell`, `PageHeader`, `ListRow`, `ConfirmDialog`, `LoadError`, …) are small composites built from them. Before writing a new component, check whether shadcn-svelte already has it.

The command copies every part of a component; delete the parts nothing uses and their exports in `index.ts`, then run `npm run format`. These files differ from the original, so `--overwrite` would lose the changes:

| Files | Change | Reason |
| --- | --- | --- |
| `button`, `input`, `textarea`, `native-select`, `tabs-list`, `tabs-trigger` | Colours | The selected design: solid destructive buttons, filled fields, the active tab in the main colour |
| `button`, `input`, `native-select`, `tabs-list`, `dropdown-menu-item` | 44 px high below 640 px | Easier to tap on phones |
| `dialog-content`, `alert-dialog-content` | Maximum height and scrolling | Long dialogs do not fit on small screens |
| `dialog-content`, `sheet-content` | "Close" comes from the interface texts | The original is English only |
| `badge` | `warning` variant | Missing in the original |

Styling uses Tailwind utility classes only; components have no `<style>` blocks. Colours are theme tokens in `core/styles/app.css` (`bg-card`, `text-muted-foreground`, `bg-primary`, …). They derive from one main and one accent hue, and the `dark` class switches them.

### Interface texts

Texts live in `messages/cs.json` and `messages/en.json` and are compiled by [Paraglide](https://inlang.com/m/gerre34r/library-inlang-paraglideJs) into typed functions:

```svelte
<script lang="ts">
  import { m } from '$lib/paraglide/messages';
</script>

<h1>{m.templates_title()}</h1>
<p>{m.surveys_waiting({ count: 3 })}</p>
```

Add a key to both files. The dev server compiles changes by itself; `npm install` and `npm run check` do it too, and `npm run i18n` does it on demand. `core/i18n` makes the language a rune, so switching it does not reload the page: a reload would drop unsaved forms. For an error kept in state, store the function (`error = m.login_failed`) and call it in the template, so it follows the language.

## Roles and routes

Route groups do not appear in URLs. Their `+layout.ts` files check the user's role.

| Routes | Roles | Screen state |
| --- | --- | --- |
| `/`, `/login` | Everyone | Landing and login |
| `/account` | All signed-in users | Password change |
| `/fill`, `/fill/[id]` | Student | Survey list and form preview |
| `/surveys` | Teacher, admin | Own survey list |
| `/surveys/create` | Teacher, admin | Survey editor with template selection |
| `/surveys/[id]` | Teacher, admin | Author detail, read-only questions, closing-date updates/reopening and confirmed deletion |
| `/surveys/[id]/results` | Teacher, admin | Author-only PDF download; charts pending |
| `/templates`, `/templates/create`, `/templates/[id]/edit` | Teacher, admin | Personal and global templates; only administrators edit global ones (`?global=true`) |
| `/student-groups`, `/student-groups/create`, `/student-groups/[id]` | Teacher, admin | Student lists |
| `/admin/users`, `/admin/users/import`, `/admin/surveys-overview` | Admin | User CRUD, CSV import preview, paginated global survey overview and questions |

Frontend role guards control navigation. The backend must independently enforce authorization. The admin overview is intended to expose survey metadata, not other authors' results.

## API and verification

The frontend uses the Kotlin API. The backend serves every route under `/api` (ADR-0003), so the Vite development proxy forwards `/api/...` unchanged. For deployment, forward `/api` unchanged at the reverse proxy or set `VITE_API_URL` to the backend URL and configure CORS for the frontend origin and `Authorization` header.

From the repository root:

```sh
just test
just build
```

`just test` runs the backend tests, frontend type-check and lint; `just build` builds the backend and frontend.

Verify API changes against a running Kotlin backend. See [API notes](docs/api/README.md) for backend coverage and limitations.

## Agent skills

The rules for AI agents are in the root [`AGENTS.md`](../AGENTS.md); this section explains the setup behind them.

- **Where skills live.** Shared skills are in `.agents/skills/` at the repository root, in the open Agent Skills format. OpenCode, Codex, Cursor, GitHub Copilot and other clients that support the format find them whether they start in the root or in `frontend/`.
- **No copy for Claude Code.** Claude Code loads skills only from `.claude/skills/`. Keeping a second copy there would mean two identical trees that drift apart, so `AGENTS.md` tells Claude to read `.agents/skills/<name>/SKILL.md` itself instead. `CLAUDE.md` only imports `AGENTS.md`.
- **Installed skills.** `svelte-core-bestpractices` and `svelte-code-writer` are the official skills from [`sveltejs/ai-tools`](https://github.com/sveltejs/ai-tools), installed with the [`skills`](https://github.com/vercel-labs/skills) CLI. `skills-lock.json` records the source commit and a hash of the installed files, so do not edit the skills by hand; run `npx skills@1.12.2 check` and `npx skills@1.12.2 update` from the root instead.
- **Svelte MCP.** `svelte-code-writer` calls the `@sveltejs/mcp` command-line tool, which is a pinned dev dependency here, so it works in any agent with shell access after `npm ci`. Setting up the Svelte MCP server itself (for example the `@sveltejs/opencode` plugin or a Claude `.mcp.json`) is a personal choice and stays outside the repository unless the team agrees on a shared configuration.
- **The `svelte-file-editor` subagent** that `svelte-code-writer` mentions is not included. It exists in a different format for each agent, so it would bring back per-agent copies outside `skills-lock.json`, and its fallback runs the unpinned `@sveltejs/mcp@latest`. Its workflow (look up docs, edit, run the autofixer) is the same as the skill's. Add it to your personal agent configuration if you want it.
- **Adding instructions.** Put package-specific rules into the root `AGENTS.md` and this README. Add a nested `AGENTS.md` only if a package really needs rules that differ from the root. Skills useful across the project go to the root `.agents/skills/`.
