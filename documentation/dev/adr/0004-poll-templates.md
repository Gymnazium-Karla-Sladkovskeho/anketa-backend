# ADR-0004: Poll templates — question storage, API split and naming rules

- **Status:** Proposed
- **Date:** 2026-12-16
- **Related:** #27 (Template feature), #22 (Global template feature), ADR-0002 (migrations),
  ADR-0003 (`/api` prefix, pending in !22)

## Context

A template is a reusable draft of a poll: a name plus a list of questions. A teacher or admin
picks one when creating a poll and the questions are copied into the new poll. Swagger describes
templates as `{ name, questions[] }`, where a question is `OPEN`, `CLOSE` (with `choices`) or
`NUMERIC`.

The database has no place for template questions: `questions.polls_id` is `NOT NULL`, so a
question can only belong to a poll, and `poll_templates` holds only `name` and `is_global`.

Swagger also leaves gaps: `GET /template?getAll=true` mixes personal and global templates as
`{ id, name }`, so a client cannot tell which endpoint serves the detail. Questions have no
mandatory flag, although `questions.is_mandatory` exists in the database. Neither the issues
nor Swagger say who may see whose templates.

## Decision

**Storage.** Add a `questions` column to `poll_templates` (`TEXT NOT NULL DEFAULT '[]'`). It holds
the question list as JSON, in the same shape as the API, serialized with kotlinx.serialization.
Templates are never answered and nothing references them; creating a poll copies the questions
into the relational `questions` table, which answers refer to. The schema change is applied as
described in ADR-0002.

The column is `TEXT`, not `JSONB`: Exposed supports `JSONB` only through the extra `exposed-json`
module, and nothing queries inside the JSON, so a new dependency would buy nothing. The
application validates the content on every write.

**Shared question model.** One question DTO and one validation, used by templates now and polls
later. Every question gets `mandatory: boolean`, default `false` when omitted.

**API.** Personal and global templates are fully separate:

- `/template`, `/template/{id}`: only the caller's own personal templates. Role: poll creator
  (teachers and admins).
  The `getAll` query parameter is dropped.
- `/template/global`, `/template/global/{id}`: only global templates. Teacher and admin read;
  only admin creates, updates and deletes.
- Someone else's personal template, or a template requested through the wrong endpoint
  (a global one via `/template/{id}` or vice versa), returns **404**. That way the response does
  not reveal that the template exists, and admin-only rules cannot be bypassed.
- Personal templates are private to their author, admins included.

**Names.** A personal template name is unique per author; a global template name is unique among
global templates. Personal and global names are not checked against each other. Names are
compared trimmed and case-insensitively; both sides are lowercased by PostgreSQL, because
Kotlin's `lowercase()` differs for some letters (e.g. `İ`, `Σ`).

**Validation and limits.** `name` and `questions` are both required, so a PUT cannot wipe the
questions by omitting them. Texts are trimmed and must not be blank or contain control
characters or broken Unicode. Limits: template name ≤ 200 characters, ≤ 100 questions,
question name ≤ 1000, 1–50 choices of ≤ 200 characters each. Anything else is a 400.

**Unreadable stored questions** (e.g. edited by hand) do not break lists, which never read
questions. The detail answers a generic 500 without the stored content, the template id is
logged, and PUT overwrites the questions without reading them, so the template can be repaired.

## Consequences

- One additive column; polls, questions and answers stay untouched. Editing or deleting a
  template never affects existing polls.
- Template questions are not relational, so SQL cannot query individual template questions,
  and the database does not check the JSON. Nothing needs either: templates are always read and
  written whole, through the application. Switching to `JSONB` later is a column type change.
- The API differs from the Swagger draft (`getAll` dropped, `mandatory` added, 404 rules); the
  Swagger file is updated together with the implementation. The frontend (!21) already calls
  the two endpoints separately and is unaffected by dropping `getAll`.
- Swagger's `close_question` and `numeric_question` list `"OPEN"` as their type enum; the
  discriminator mapping (`OPEN`, `CLOSE`, `NUMERIC`) is treated as authoritative and the enums
  are fixed.
- Uniqueness is enforced in the service layer only (check, then insert). Two simultaneous
  requests with the same name can both succeed. Accepted as a known limitation: in practice only
  a double click can cause it, the frontend blocks the save button while saving, and the result
  is two templates with one name, not lost data. A database unique index on the normalized name
  would close the gap if it ever matters.
- Deleting an author deletes their templates: the `poll_templates.poll_creators_id` foreign key
  is `ON DELETE CASCADE`, and deleting a teacher removes the teacher, poll-creator and user rows
  in one transaction. Global templates are created only by admins, and the API cannot delete an
  admin, so in practice only personal templates are affected.
