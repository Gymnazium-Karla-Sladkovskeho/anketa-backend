-- Demo data for trying the application out by hand. Local development only:
-- every account has the password "test". All people are invented.
--
--   admin                  administrator
--   ucitel1, ucitel2       teachers
--   ucitel3                deactivated teacher
--   student1 - student20   students, five in each of the classes 1.A - 4.A
--
-- Start the backend once before loading the file, as it creates the tables.
-- Existing data is kept. When one of the usernames is already taken, for example
-- because the file was loaded before, it fails and changes nothing.

BEGIN;

-- One Argon2 hash of "test" is shared by all accounts.
INSERT INTO users (first_name, last_name, uuid, password_hash)
SELECT first_name, last_name, username,
    '$argon2i$v=19$m=65536,t=10,p=1$6G+13g//lDq8BwMCQ4wKYg$gfSOanQ0AzpAgnEQW0/Lk4OBwtvz56L4Kk3yGcKVACg'
FROM (VALUES
    ('Alena', 'Správcová', 'admin'),
    ('Tomáš', 'Učitelský', 'ucitel1'),
    ('Jana', 'Učitelská', 'ucitel2'),
    ('Karel', 'Neaktivní', 'ucitel3'),
    ('Adam', 'Vzorový', 'student1'),
    ('Barbora', 'Ukázková', 'student2'),
    ('Cyril', 'Zkušební', 'student3'),
    ('Dana', 'Smyšlená', 'student4'),
    ('Emil', 'Příkladný', 'student5'),
    ('Filip', 'Ukázkový', 'student6'),
    ('Gita', 'Vzorová', 'student7'),
    ('Hynek', 'Smyšlený', 'student8'),
    ('Iva', 'Zkušební', 'student9'),
    ('Jakub', 'Příkladný', 'student10'),
    ('Klára', 'Vymyšlená', 'student11'),
    ('Leoš', 'Vzorový', 'student12'),
    ('Marie', 'Příkladná', 'student13'),
    ('Norbert', 'Ukázkový', 'student14'),
    ('Olga', 'Smyšlená', 'student15'),
    ('Pavel', 'Vymyšlený', 'student16'),
    ('Radka', 'Ukázková', 'student17'),
    ('Šimon', 'Zkušební', 'student18'),
    ('Tereza', 'Vzorová', 'student19'),
    ('Viktor', 'Smyšlený', 'student20')
) AS demo (first_name, last_name, username);

INSERT INTO poll_creators (id)
SELECT id FROM users WHERE uuid IN ('admin', 'ucitel1', 'ucitel2', 'ucitel3');

INSERT INTO admins (id)
SELECT id FROM users WHERE uuid = 'admin';

INSERT INTO teachers (id, is_active)
SELECT id, uuid <> 'ucitel3' FROM users WHERE uuid IN ('ucitel1', 'ucitel2', 'ucitel3');

INSERT INTO classes (name) VALUES ('1.A'), ('2.A'), ('3.A'), ('4.A')
ON CONFLICT (name) DO NOTHING;

INSERT INTO students (id, classes_id)
SELECT users.id, classes.id
FROM (VALUES
    ('student1', '1.A'),
    ('student2', '1.A'),
    ('student3', '1.A'),
    ('student4', '1.A'),
    ('student5', '1.A'),
    ('student6', '2.A'),
    ('student7', '2.A'),
    ('student8', '2.A'),
    ('student9', '2.A'),
    ('student10', '2.A'),
    ('student11', '3.A'),
    ('student12', '3.A'),
    ('student13', '3.A'),
    ('student14', '3.A'),
    ('student15', '3.A'),
    ('student16', '4.A'),
    ('student17', '4.A'),
    ('student18', '4.A'),
    ('student19', '4.A'),
    ('student20', '4.A')
) AS demo (username, class_name)
JOIN users ON users.uuid = demo.username
JOIN classes ON classes.name = demo.class_name;

INSERT INTO student_lists (poll_creators_id, name)
SELECT users.id, demo.name
FROM (VALUES
    ('ucitel1', 'Seminář z matematiky'),
    ('ucitel1', 'Třída 1.A'),
    ('ucitel2', 'Lyžařský kurz'),
    ('admin', 'Školní parlament')
) AS demo (owner, name)
JOIN users ON users.uuid = demo.owner;

INSERT INTO student_lists_students (student_lists_id, students_id)
SELECT student_lists.id, student.id
FROM (VALUES
    ('ucitel1', 'Seminář z matematiky', 'student1'),
    ('ucitel1', 'Seminář z matematiky', 'student2'),
    ('ucitel1', 'Seminář z matematiky', 'student6'),
    ('ucitel1', 'Seminář z matematiky', 'student7'),
    ('ucitel1', 'Seminář z matematiky', 'student11'),
    ('ucitel1', 'Seminář z matematiky', 'student12'),
    ('ucitel1', 'Třída 1.A', 'student1'),
    ('ucitel1', 'Třída 1.A', 'student2'),
    ('ucitel1', 'Třída 1.A', 'student3'),
    ('ucitel1', 'Třída 1.A', 'student4'),
    ('ucitel1', 'Třída 1.A', 'student5'),
    ('ucitel2', 'Lyžařský kurz', 'student6'),
    ('ucitel2', 'Lyžařský kurz', 'student7'),
    ('ucitel2', 'Lyžařský kurz', 'student8'),
    ('ucitel2', 'Lyžařský kurz', 'student9'),
    ('ucitel2', 'Lyžařský kurz', 'student10'),
    ('ucitel2', 'Lyžařský kurz', 'student13'),
    ('admin', 'Školní parlament', 'student1'),
    ('admin', 'Školní parlament', 'student6'),
    ('admin', 'Školní parlament', 'student11'),
    ('admin', 'Školní parlament', 'student16')
) AS demo (owner, list_name, username)
JOIN users AS owner ON owner.uuid = demo.owner
JOIN student_lists ON student_lists.poll_creators_id = owner.id AND student_lists.name = demo.list_name
JOIN users AS student ON student.uuid = demo.username;

COMMIT;
