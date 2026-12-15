# SP2 / Anketa GYKAS — Frontend

School survey application for Gymnázium Karla Sladkovského. The frontend is developed separately from the Kotlin backend and connects to the Kotlin HTTP API.

## Run locally

```sh
npm ci
npm run dev
```

Run the Kotlin backend first. The Vite proxy forwards `/api` to `http://localhost:8080` by default; to use another address, copy `.env.example` to `.env.local` and set `API_PROXY_TARGET`. Restart Vite after changing the environment. The frontend keeps the Bearer token in memory and requires a new sign-in on refresh.

## Current functionality

| Area | Implemented | Remaining |
| --- | --- | --- |
| Authentication | Login through `POST /auth` and `GET /auth/me`, logout, role guards, password-change screen | Session restoration and backend first-login flag |
| Student home | Assigned surveys loaded from the API; active and closed sections | Submission/completion tracking |
| Survey form | Responsive preview with text, single-choice, a four-point agreement scale | Sending and storing responses |
| Teacher home | Own survey list, create, author detail, closing-date change/reopening, confirmed deletion and PDF entry point | Real-backend participant assignment and response charts |
| Templates | Personal and administrator global template CRUD; global templates usable for surveys | Backend integration verification |
| Student groups | Teacher/admin group CRUD, class and name filters, bulk selection and membership editing | Updating participants of existing surveys |
| Users | Administrator student/teacher CRUD, teacher activation, password reset, generated credentials | Backend integration verification; users without a class are not returned by the class-filtered directory |
| Results and PDF | Author-only results entry point and backend PDF download with optional separately confirmed deletion | Charts, responses UI, aggregation and a running backend PDF endpoint |


Inactive teacher surveys have an opening date in the future. They are scheduled surveys, not editable drafts. Closed surveys are determined by their closing date; this does not indicate whether a student submitted a response.

## Interface

- Czech by default, with an English language switch. Survey content stays in the language supplied by the API.
- Student and teacher screens use the system theme initially; the theme button manually switches between light and dark. The shared selection survives navigation between teacher and administrator layouts and resets on reload.
- Login uses the supplied SVG wordmark and bell; the bell is also the browser favicon. The formula background is shown on wide screens only.
- Student sections stack and can collapse on mobile. Teacher sections stack, with the add-survey button above them on mobile and centered below them on desktop.
- Survey panels grow with their content. There is no internal list scrollbar or UI pagination; the page scrolls. The student list fetches all API pages. Teacher panels have equal heights within the desktop grid.

## Stack and structure

SvelteKit 2, Svelte 5 Runes, TypeScript in strict mode, Tailwind CSS v4 and Vite. Rendering is client-side only (`ssr = false`).

```text
src/
├── routes/
│   ├── (public)/             # Login and student password change
│   ├── (student)/            # /fill and /fill/[id]
│   ├── (teacher)/            # /surveys, /surveys/..., /templates
│   └── (admin)/              # /admin/...
└── lib/
    ├── features/             # auth, surveys, survey-editor, survey-filling,
    │                         # templates, users, admin, student-groups
    ├── core/                 # api, constants, i18n, styles, ui, utils
    └── assets/               # SVG branding, favicon and login background

docs/api/                     # API contract notes and sources of truth
```

Dependency direction: `routes → features → core`. Routes compose features and handle routing, loading and role layouts. Route data is loaded in `+page.ts`; admin screens use `invalidateAll()` or local updates after mutations instead of duplicating fetch state in components. Feature consumers import through the feature's `index.ts`; feature implementation details remain private. Reusable UI belongs in `core/ui`, including `Button`, `Notice`, `ConfirmBox`, `PageHeader`, `Brand` and `DashboardShell`. DOM-only behaviour such as focus management and modal dialogs lives in Svelte actions in `core/utils/focus.ts`; the survey editor's field focus registry lives with that feature in `features/survey-editor/model/field-focus.ts`. Feature folders contain `api/`, `components/` and `model/` only as needed.

User-facing interface text uses `t('key')` from `core/i18n`, with entries in both Czech and English. Styling uses Tailwind utility classes only; components have no `<style>` blocks. Colours live as theme tokens in `core/styles/app.css` (`bg-surface`, `text-panel-fg`, `bg-action`, …) and switch between light and dark through the `dark` class; the shared `field` utility styles inputs and selects.

## Roles and routes

Route groups do not appear in URLs. Their `+layout.ts` files check the user's role.

| Routes | Roles | Screen state |
| --- | --- | --- |
| `/`, `/login` | Everyone | Landing and login |
| `/change-password` | All signed-in users | New password, confirmation and password change through the API |
| `/fill`, `/fill/[id]` | Student | Survey list and form preview |
| `/surveys` | Teacher, admin | Own survey list |
| `/surveys/create` | Teacher, admin | Survey editor with template selection |
| `/surveys/[id]` | Teacher, admin | Author detail, read-only questions, closing-date updates/reopening and confirmed deletion |
| `/surveys/[id]/results` | Teacher, admin | Author-only PDF download; charts pending |
| `/templates`, `/templates/create`, `/templates/[id]/edit` | Teacher, admin | Template list and personal template editor |
| `/student-groups` | Teacher, admin | Student group management |
| `/admin/groups` | Admin | Student group management |
| `/admin/users`, `/admin/surveys-overview` | Admin | User CRUD, paginated global survey overview and questions |
| `/admin/templates`, `/admin/templates/create`, `/admin/templates/[id]/edit` | Admin | Global template CRUD |

Frontend role guards control navigation. The backend must independently enforce authorization. The admin overview is intended to expose survey metadata, not other authors' results.

## API and verification

The frontend uses the Kotlin API. The backend serves every route under `/api` (ADR-0003), so the Vite development proxy forwards `/api/...` unchanged. For deployment, forward `/api` unchanged at the reverse proxy or set `VITE_API_URL` to the backend URL and configure CORS for the frontend origin and `Authorization` header.

```sh
npm run check
npm run lint
npm run build
```

Verify API changes against a running Kotlin backend. See [API notes](docs/api/README.md) for backend coverage and limitations.

## Workspace design

Teacher and administrator pages share the `Button` variants (primary, secondary, text and danger), readable form labels, keyboard focus indicators and `Notice` success/error messages. Branding and the login presentation retain their existing typography; working pages use consistent sans-serif headings.

Administrator navigation separates personal work from school management. At mobile widths it collapses behind a button showing the active section, supports Escape and closes on navigation. Creating/editing a user or opening a confirmation brings the editor into view; at narrow widths it appears above the user list. The user directory shows 15 filtered records per page. Survey question previews and student-group editors also appear above their lists on mobile. Teacher surveys and personal/global templates support accent-insensitive name search. Survey columns still grow with content and retain page scrolling, with a smaller empty minimum height.

The survey/template editor marks missing titles/questions/choices next to their fields, marks invalid dates and missing participant selection, and focuses the first invalid field after submission. Saving as a template validates document content independently of dates and participants. Theme preference is held in a shared reactive module so layout transitions do not reset a manual choice; a fresh app load follows the system. The student survey submission preview and its controls were not changed by this workspace update.
