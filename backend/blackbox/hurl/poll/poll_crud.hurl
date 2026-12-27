# Poll CRUD: POST/GET /poll, GET/PATCH/DELETE /poll/{id}
# Fixtures (seed.sql):
#   jindra (id=3, teacher) owns student_list 3 (students: jenda=1, bozena=1000)
#   kramny (id=2, admin) owns student_list 1 (students: jenda=1)
#   jenda (id=1, student), bozena (id=1000, student)
# Everything created here is deleted at the end.

# --- Auth ---
POST {{baseUrl}}/auth
Content-Type: application/json
{
  "username": "jindra",
  "password": "p2%123a"
}
HTTP 201
[Captures]
teacherToken: jsonpath "$.access_token"

POST {{baseUrl}}/auth
Content-Type: application/json
{
  "username": "kramny",
  "password": "p2%123a"
}
HTTP 201
[Captures]
adminToken: jsonpath "$.access_token"

POST {{baseUrl}}/auth
Content-Type: application/json
{
  "username": "jenda",
  "password": "p2%123a"
}
HTTP 201
[Captures]
jendaToken: jsonpath "$.access_token"

POST {{baseUrl}}/auth
Content-Type: application/json
{
  "username": "bozena",
  "password": "p2%123a"
}
HTTP 201
[Captures]
bozenaToken: jsonpath "$.access_token"

# --- Create polls (POST /poll) ---
# Active poll (jindra, student_list 3)
POST {{baseUrl}}/poll
Authorization: Bearer {{teacherToken}}
Content-Type: application/json
{
  "name": "Běžící anketa",
  "from": "2020-01-01",
  "to": "2099-12-31",
  "student_list": 3,
  "questions": [
    { "type": "OPEN", "name": "Co zlepšit?", "mandatory": false },
    { "type": "NUMERIC", "name": "Známka", "mandatory": true }
  ]
}
HTTP 201

# Ended poll (jindra, student_list 3)
POST {{baseUrl}}/poll
Authorization: Bearer {{teacherToken}}
Content-Type: application/json
{
  "name": "Ukončená anketa",
  "from": "2020-01-01",
  "to": "2020-06-30",
  "student_list": 3,
  "questions": [
    { "type": "CLOSE", "name": "Tempo", "choices": [{ "name": "pomalé" }, { "name": "rychlé" }], "mandatory": true }
  ]
}
HTTP 201

# Future poll (jindra, student_list 3) - questions can still be patched before start
POST {{baseUrl}}/poll
Authorization: Bearer {{teacherToken}}
Content-Type: application/json
{
  "name": "Budoucí anketa",
  "from": "2099-01-01",
  "to": "2099-12-31",
  "student_list": 3,
  "questions": [
    { "type": "OPEN", "name": "Původní otázka", "mandatory": false }
  ]
}
HTTP 201

# Admin's poll with student_list 1 (only jenda, NOT bozena)
POST {{baseUrl}}/poll
Authorization: Bearer {{adminToken}}
Content-Type: application/json
{
  "name": "Adminova anketa",
  "from": "2020-01-01",
  "to": "2099-12-31",
  "student_list": 1,
  "questions": [
    { "type": "OPEN", "name": "Dotaz", "mandatory": false }
  ]
}
HTTP 201

# --- Invalid data on POST /poll ---
# DateTime instead of LocalDate (old swagger format)
POST {{baseUrl}}/poll
Authorization: Bearer {{teacherToken}}
Content-Type: application/json
{
  "name": "Špatný formát data",
  "from": "2025-01-01T00:00:00Z",
  "to": "2025-12-31T23:59:59Z",
  "student_list": 3,
  "questions": []
}
HTTP 400

# "from" is after "to"
POST {{baseUrl}}/poll
Authorization: Bearer {{teacherToken}}
Content-Type: application/json
{
  "name": "Obrácená data",
  "from": "2025-12-31",
  "to": "2025-01-01",
  "student_list": 3,
  "questions": []
}
HTTP 400

# Non-existent student_list
POST {{baseUrl}}/poll
Authorization: Bearer {{teacherToken}}
Content-Type: application/json
{
  "name": "Neexistující seznam",
  "from": "2025-01-01",
  "to": "2025-12-31",
  "student_list": 99999,
  "questions": []
}
HTTP 400

# Someone else's student_list (list 1 belongs to admin)
POST {{baseUrl}}/poll
Authorization: Bearer {{teacherToken}}
Content-Type: application/json
{
  "name": "Cizí seznam",
  "from": "2025-01-01",
  "to": "2025-12-31",
  "student_list": 1,
  "questions": []
}
HTTP 400

# Invalid question (CLOSE with empty choices)
POST {{baseUrl}}/poll
Authorization: Bearer {{teacherToken}}
Content-Type: application/json
{
  "name": "Neplatná otázka",
  "from": "2025-01-01",
  "to": "2025-12-31",
  "student_list": 3,
  "questions": [
    { "type": "CLOSE", "name": "Bez možností", "choices": [] }
  ]
}
HTTP 400

# --- List creator's polls (GET /poll) & capture IDs ---
GET {{baseUrl}}/poll
Authorization: Bearer {{teacherToken}}
HTTP 200
[Captures]
activePollId: jsonpath "$[?(@.name == 'Běžící anketa')].id"
endedPollId: jsonpath "$[?(@.name == 'Ukončená anketa')].id"
futurePollId: jsonpath "$[?(@.name == 'Budoucí anketa')].id"
[Asserts]
jsonpath "$" count == 4

GET {{baseUrl}}/poll
Authorization: Bearer {{adminToken}}
HTTP 200
[Captures]
adminPollId: jsonpath "$[?(@.name == 'Adminova anketa')].id"
[Asserts]
jsonpath "$" count == 1

# Filter: ended=true
GET {{baseUrl}}/poll?ended=true
Authorization: Bearer {{teacherToken}}
HTTP 200
[Asserts]
jsonpath "$" count == 1
jsonpath "$[0].id" == {{endedPollId}}

# Filter: ended=false
GET {{baseUrl}}/poll?ended=false
Authorization: Bearer {{teacherToken}}
HTTP 200
[Asserts]
jsonpath "$" count == 3

# Filter: from / to (LocalDate)
GET {{baseUrl}}/poll?from=2090-01-01
Authorization: Bearer {{teacherToken}}
HTTP 200
[Asserts]
jsonpath "$" count == 2
jsonpath "$[*].id" contains {{futurePollId}}

GET {{baseUrl}}/poll?to=2021-01-01
Authorization: Bearer {{teacherToken}}
HTTP 200
[Asserts]
jsonpath "$" count == 1
jsonpath "$[0].id" == {{endedPollId}}

# Invalid date query params -> 400
GET {{baseUrl}}/poll?from=not-a-date
Authorization: Bearer {{teacherToken}}
HTTP 400

GET {{baseUrl}}/poll?to=2025-01-01T00:00:00Z
Authorization: Bearer {{teacherToken}}
HTTP 400

# --- Get single poll (GET /poll/{id}) ---
# Owner sees own poll
GET {{baseUrl}}/poll/{{activePollId}}
Authorization: Bearer {{teacherToken}}
HTTP 200
[Asserts]
jsonpath "$.id" == {{activePollId}}
jsonpath "$.name" == "Běžící anketa"
jsonpath "$.questions" count == 2

# Teacher cannot see admin's poll -> 404
GET {{baseUrl}}/poll/{{adminPollId}}
Authorization: Bearer {{teacherToken}}
HTTP 404

# Admin can see any poll (including teacher's)
GET {{baseUrl}}/poll/{{activePollId}}
Authorization: Bearer {{adminToken}}
HTTP 200
[Asserts]
jsonpath "$.id" == {{activePollId}}

# Student in student_list 1 (jenda) can see admin's poll
GET {{baseUrl}}/poll/{{adminPollId}}
Authorization: Bearer {{jendaToken}}
HTTP 200
[Asserts]
jsonpath "$.id" == {{adminPollId}}

# Student NOT in student_list 1 (bozena) gets 404
GET {{baseUrl}}/poll/{{adminPollId}}
Authorization: Bearer {{bozenaToken}}
HTTP 404

# Invalid / non-existent id
GET {{baseUrl}}/poll/abc
Authorization: Bearer {{teacherToken}}
HTTP 400

GET {{baseUrl}}/poll/999999
Authorization: Bearer {{teacherToken}}
HTTP 404

# --- Patch poll (PATCH /poll/{id}) ---
# Valid patch on future poll (including questions)
PATCH {{baseUrl}}/poll/{{futurePollId}}
Authorization: Bearer {{teacherToken}}
Content-Type: application/json
{
  "name": "Upravená budoucí anketa",
  "to": "2099-11-30",
  "questions": [
    { "type": "NUMERIC", "name": "Nová otázka", "mandatory": true }
  ]
}
HTTP 204

GET {{baseUrl}}/poll/{{futurePollId}}
Authorization: Bearer {{teacherToken}}
HTTP 200
[Asserts]
jsonpath "$.name" == "Upravená budoucí anketa"
jsonpath "$.questions" count == 1
jsonpath "$.questions[0].type" == "NUMERIC"

# Changing questions after poll has already started -> 400
PATCH {{baseUrl}}/poll/{{activePollId}}
Authorization: Bearer {{teacherToken}}
Content-Type: application/json
{
  "questions": [
    { "type": "OPEN", "name": "Pozdní změna" }
  ]
}
HTTP 400

# Invalid "to" date (before "from") -> 400
PATCH {{baseUrl}}/poll/{{futurePollId}}
Authorization: Bearer {{teacherToken}}
Content-Type: application/json
{
  "to": "2020-01-01"
}
HTTP 400

# Invalid date format -> 400
PATCH {{baseUrl}}/poll/{{futurePollId}}
Authorization: Bearer {{teacherToken}}
Content-Type: application/json
{
  "to": "2099-12-31T00:00:00Z"
}
HTTP 400

# Patching someone else's poll -> 404
PATCH {{baseUrl}}/poll/{{adminPollId}}
Authorization: Bearer {{teacherToken}}
Content-Type: application/json
{
  "name": "Ukradená"
}
HTTP 404

# Invalid path id -> 400
PATCH {{baseUrl}}/poll/abc
Authorization: Bearer {{teacherToken}}
Content-Type: application/json
{
  "name": "Test"
}
HTTP 400

# --- Authorization (401 / 403) ---
GET {{baseUrl}}/poll
HTTP 401

POST {{baseUrl}}/poll
Content-Type: application/json
{
  "name": "Anonym",
  "from": "2025-01-01",
  "to": "2025-12-31",
  "student_list": 3,
  "questions": []
}
HTTP 401

GET {{baseUrl}}/poll/{{activePollId}}
HTTP 401

PATCH {{baseUrl}}/poll/{{activePollId}}
Content-Type: application/json
{
  "name": "Anonym"
}
HTTP 401

DELETE {{baseUrl}}/poll/{{activePollId}}
HTTP 401

# Student has no access to creator endpoints -> 403
GET {{baseUrl}}/poll
Authorization: Bearer {{jendaToken}}
HTTP 403

POST {{baseUrl}}/poll
Authorization: Bearer {{jendaToken}}
Content-Type: application/json
{
  "name": "Studentská",
  "from": "2025-01-01",
  "to": "2025-12-31",
  "student_list": 3,
  "questions": []
}
HTTP 403

PATCH {{baseUrl}}/poll/{{activePollId}}
Authorization: Bearer {{jendaToken}}
Content-Type: application/json
{
  "name": "Studentská úprava"
}
HTTP 403

DELETE {{baseUrl}}/poll/{{activePollId}}
Authorization: Bearer {{jendaToken}}
HTTP 403

# --- Delete polls (DELETE /poll/{id}) & cleanup ---
# Cannot delete someone else's poll -> 404
DELETE {{baseUrl}}/poll/{{adminPollId}}
Authorization: Bearer {{teacherToken}}
HTTP 404

# Invalid id -> 400
DELETE {{baseUrl}}/poll/abc
Authorization: Bearer {{teacherToken}}
HTTP 400

DELETE {{baseUrl}}/poll/{{activePollId}}
Authorization: Bearer {{teacherToken}}
HTTP 204

# Deleting again -> 404
DELETE {{baseUrl}}/poll/{{activePollId}}
Authorization: Bearer {{teacherToken}}
HTTP 404

DELETE {{baseUrl}}/poll/{{endedPollId}}
Authorization: Bearer {{teacherToken}}
HTTP 204

DELETE {{baseUrl}}/poll/{{futurePollId}}
Authorization: Bearer {{teacherToken}}
HTTP 204

DELETE {{baseUrl}}/poll/{{adminPollId}}
Authorization: Bearer {{adminToken}}
HTTP 204