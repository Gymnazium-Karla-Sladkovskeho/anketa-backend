# ADR-0006: Deleting a teacher deletes their data

- **Status:** Accepted
- **Date:** 2026-12-23
- **Confirmed:** accepted by the team in chat 2026-12-25
- **Related:** #37, !28, #34 (polls), #28 (transactions), ADR-0004 (templates), client meeting
  minutes of 2026-06-30 (`documentation/public/`, "Role administrátor")

## Context

The client requires that when a teacher is removed, their polls are deleted. The foreign keys from
`polls` and `student_lists` to `poll_creators` did not cascade, so `DELETE /api/teacher/{id}`
returned 500 for any teacher who owned a poll or a student list.

The minutes mention only polls. Student lists and personal templates are also private to their
author, so nobody could reach them once the author is gone.

## Options considered

1. **`ON DELETE CASCADE` in the database** (chosen): the rule is part of each table definition and
   runs in the same transaction as the delete.
2. **Delete the rows one table at a time in the repository**: the same result, but more code, and a
   newly added table is easy to miss.
3. **Keep the data and only mark the teacher inactive**: does not meet the requirement. Deactivation
   stays a separate feature that blocks new polls and keeps the data.

## Decision

Deleting a teacher permanently deletes everything they own:

| Deleted | Through |
| :--- | :--- |
| polls, student lists, templates | `poll_creators` |
| questions and answers | the poll |
| options of closed questions | the question |
| entries of a student list | the list |

Students and their accounts stay.

Two foreign keys deliberately do not cascade:

- **`polls.student_lists_id` is `NO ACTION`.** Deleting only a student list must never delete the
  polls that use it. The API already refuses to delete such a list, and the foreign key backs that
  up. `RESTRICT` is checked immediately and could block deleting the teacher; `NO ACTION` is checked
  after the other cascades finish.
- **`answers.users_id` keeps the default non-cascading foreign key.** Deleting a user must not
  silently remove answers from someone else's poll.

## Consequences

- The delete cannot be undone and includes the students' answers.
- The UI already asks the administrator to confirm and suggests deactivating instead. The message
  names only the polls; it should also mention answers, student lists and templates.
- A new table that belongs to a teacher or a poll must choose its `onDelete` explicitly; otherwise
  deleting a teacher can fail again.
- The poll API (#34) must check that the student list belongs to the caller. A poll using another
  teacher's list would block deleting that teacher.
- `SchemaUtils.create` does not change existing foreign keys and there is no migration script while
  the project is still in development/testing; existing local databases must be recreated
  (`docker compose down -v`, which deletes local data).
- `blackbox/hurl/teacher/delete-with-data.hurl` tests the delete. Nothing yet tests that a student
  list in use cannot be deleted; that needs the poll API or seeded data.
- This ADR does not settle retention periods or what remains in database backups.
