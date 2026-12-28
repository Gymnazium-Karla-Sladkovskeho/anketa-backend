-- Resets the blackbox test database (gykas_test) to a known fixture state.
--
-- The schema is created by the application itself on startup
-- (SchemaUtils.create in DatabaseFactory), so this script contains no DDL —
-- it only wipes all data and re-inserts the fixtures, and can run repeatedly
-- without restarting the app.
--
-- The password of all fixture users is: p2%123a
-- (Argon2 parameters are stored inside the hash string, so the hashes keep
-- verifying even if the provider's calibration changes later.)

TRUNCATE TABLE
    answers,
    close_question_options,
    questions,
    polls,
    poll_templates,
    student_lists_students,
    student_lists,
    students,
    classes,
    teachers,
    admins,
    poll_creators,
    users
RESTART IDENTITY CASCADE;

-- All people below are invented test fixtures, not real persons.
INSERT INTO users (first_name, last_name, password_hash, uuid) VALUES
    ('Jenda', 'Perníček',
     '$argon2i$v=19$m=65536,t=10,p=1$ZmRzZmRzZnNkZ2doZ2RzZmZmYmdi$lCmQaHQYrLyGpROzRJdMxw',
     'jenda'),
    ( 'Petr', 'Kramný',
     '$argon2i$v=19$m=65536,t=10,p=1$ZmRzZmRzZnNkZ2doZ2RzZmZmYmdi$lCmQaHQYrLyGpROzRJdMxw',
     'kramny'),
    ('Jindřich', 'ZeSkalice',
     '$argon2i$v=19$m=65536,t=10,p=1$ZmRzZmRzZnNkZ2doZ2RzZmZmYmdi$lCmQaHQYrLyGpROzRJdMxw',
     'jindra');

INSERT INTO classes (id, name) VALUES (1, '3.B');
INSERT INTO classes (id, name) VALUES (2, '9.A');

INSERT INTO students (id, classes_id) VALUES (1, 1);

INSERT INTO poll_creators (id) VALUES (2), (3);

INSERT INTO admins (id) VALUES (2);

INSERT INTO teachers (id, is_active) VALUES (3, true);

-- Creator 2 owns a named and an unnamed list.
-- Creator 3 owns a separate list for ownership checks.
INSERT INTO student_lists (id, poll_creators_id, name) VALUES
    (1, 2, 'student-list'),
    (2, 2, NULL),
    (3, 3, 'other-owner-list');

SELECT setval(pg_get_serial_sequence('student_lists', 'id'), 3);

INSERT INTO student_lists_students (student_lists_id, students_id) VALUES
    (1, 1),
    (2, 1),
    (3, 1);

-- Poll templates (ADR-0004). Ids follow insertion order thanks to RESTART IDENTITY:
--   1 = global (created by admin 2), 2 = admin's personal, 3 = teacher 3's personal,
--   4 = admin's personal with deliberately unreadable questions (as if edited by hand).
-- Template 3 deliberately shares its name with the global one: personal and global
-- names are independent.
INSERT INTO poll_templates (poll_creators_id, name, is_global, questions) VALUES
    (2, 'Hodnocení výuky', true,
     '[{"type":"OPEN","name":"Co se ti líbilo?","mandatory":false},{"type":"CLOSE","name":"Tempo výuky","choices":[{"name":"pomalé"},{"name":"akorát"},{"name":"rychlé"}],"mandatory":true}]'),
    (2, 'Adminova šablona', false, '[]'),
    (3, 'Hodnocení výuky', false,
     '[{"type":"NUMERIC","name":"Celková známka","mandatory":true}]'),
    (2, 'Poškozená šablona', false, 'not json');

-- Teacher 100 owns a student list, a poll with a question, an option and an answer,
-- so that deleting the teacher exercises every cascade. Explicit ids stay clear of
-- the ids that tests create through the API.
INSERT INTO users (id, first_name, last_name, password_hash, uuid) VALUES
    (100, 'Odchozí', 'Testovací',
     '$argon2i$v=19$m=65536,t=10,p=1$ZmRzZmRzZnNkZ2doZ2RzZmZmYmdi$lCmQaHQYrLyGpROzRJdMxw',
     'odchozi.testovaci');
INSERT INTO poll_creators (id) VALUES (100);
INSERT INTO teachers (id, is_active) VALUES (100, true);
INSERT INTO student_lists (id, poll_creators_id, name) VALUES (100, 100, 'odchozi-list');
INSERT INTO student_lists_students (student_lists_id, students_id) VALUES (100, 1);
INSERT INTO polls (id, poll_creators_id, student_lists_id, name, start_date, end_date) VALUES
    (100, 100, 100, 'Odchozí anketa', '2026-01-01', '2026-01-31');
INSERT INTO questions (id, polls_id, title, is_mandatory, type) VALUES (100, 100, 'Tempo', true, 1);
INSERT INTO close_question_options (text, id) VALUES (1, 100);
INSERT INTO answers (id, students_id, users_id, polls_id, answer) VALUES (100, 1, 1, 100, '1');
INSERT INTO poll_templates (poll_creators_id, name, is_global, questions) VALUES
    (100, 'Odchozí šablona', false, '[]');
