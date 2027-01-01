# Poll CRUD: POST/GET /poll, GET/PATCH/DELETE /poll/{id}
# Self-contained: cleans up all created polls and temporary lists at the end.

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

# Single-day future poll
POST {{baseUrl}}/poll
Authorization: Bearer {{teacherToken}}
Content-Type: application/json
{
  "name": "Budoucí anketa",
  "from": "2099-01-10",
  "to": "2099-01-10",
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
jsonpath "$" count == 3

GET {{baseUrl}}/poll
Authorization: Bearer {{adminToken}}
HTTP 200
[Captures]
adminPollId: jsonpath "$[?(@.name == 'Adminova anketa')].id"
[Asserts]
jsonpath "$" count == 1

GET {{baseUrl}}/poll?ended=true
Authorization: Bearer {{teacherToken}}
HTTP 200
[Asserts]
jsonpath "$" count == 1
jsonpath "$[0].id" == {{endedPollId}}

GET {{baseUrl}}/poll?ended=false
Authorization: Bearer {{teacherToken}}
HTTP 200
[Asserts]
jsonpath "$" count == 2

GET {{baseUrl}}/poll?from=2090-01-01&to=2099-01-10
Authorization: Bearer {{teacherToken}}
HTTP 200
[Asserts]
jsonpath "$" count == 1
jsonpath "$[0].id" == {{futurePollId}}

# Invalid query params -> 400
GET {{baseUrl}}/poll?from=not-a-date
Authorization: Bearer {{teacherToken}}
HTTP 400

GET {{baseUrl}}/poll?to=2025-01-01T00:00:00Z
Authorization: Bearer {{teacherToken}}
HTTP 400

GET {{baseUrl}}/poll?ended=not-a-bool
Authorization: Bearer {{teacherToken}}
HTTP 400

# --- Get single poll (GET /poll/{id}) ---
GET {{baseUrl}}/poll/{{activePollId}}
Authorization: Bearer {{teacherToken}}
HTTP 200
[Asserts]
jsonpath "$.id" == {{activePollId}}
jsonpath "$.name" == "Běžící anketa"
jsonpath "$.questions" count == 2

GET {{baseUrl}}/poll/{{adminPollId}}
Authorization: Bearer {{teacherToken}}
HTTP 404

GET {{baseUrl}}/poll/{{activePollId}}
Authorization: Bearer {{adminToken}}
HTTP 200
[Asserts]
jsonpath "$.id" == {{activePollId}}

GET {{baseUrl}}/poll/{{adminPollId}}
Authorization: Bearer {{jendaToken}}
HTTP 200

GET {{baseUrl}}/poll/{{adminPollId}}
Authorization: Bearer {{bozenaToken}}
HTTP 404

GET {{baseUrl}}/poll/abc
Authorization: Bearer {{teacherToken}}
HTTP 400

GET {{baseUrl}}/poll/999999
Authorization: Bearer {{teacherToken}}
HTTP 404

# --- Patch poll (PATCH /poll/{id}) ---
# 1) Future poll: full patch (name, to, questions) -> 204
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
jsonpath "$.to" == "2099-11-30"
jsonpath "$.questions" count == 1
jsonpath "$.questions[0].type" == "NUMERIC"

# 2) Ongoing poll: changing ONLY closing date ("to") is allowed -> 204
PATCH {{baseUrl}}/poll/{{activePollId}}
Authorization: Bearer {{teacherToken}}
Content-Type: application/json
{
  "to": "2099-06-30"
}
HTTP 204

GET {{baseUrl}}/poll/{{activePollId}}
Authorization: Bearer {{teacherToken}}
HTTP 200
[Asserts]
jsonpath "$.to" == "2099-06-30"

# Ongoing poll: setting closing date into the past -> 400
PATCH {{baseUrl}}/poll/{{activePollId}}
Authorization: Bearer {{teacherToken}}
Content-Type: application/json
{
  "to": "2020-01-02"
}
HTTP 400

# Ongoing poll: changing questions, name, or student_list -> 400
PATCH {{baseUrl}}/poll/{{activePollId}}
Authorization: Bearer {{teacherToken}}
Content-Type: application/json
{
  "questions": [
    { "type": "OPEN", "name": "Pozdní změna" }
  ]
}
HTTP 400

PATCH {{baseUrl}}/poll/{{activePollId}}
Authorization: Bearer {{teacherToken}}
Content-Type: application/json
{
  "name": "Přejmenování za běhu",
  "to": "2099-07-31"
}
HTTP 400

# 3) Ended poll: reopening by changing "to" is forbidden -> 400
PATCH {{baseUrl}}/poll/{{endedPollId}}
Authorization: Bearer {{teacherToken}}
Content-Type: application/json
{
  "to": "2099-12-31"
}
HTTP 400

# Invalid "to" before "from" & invalid format -> 400
PATCH {{baseUrl}}/poll/{{futurePollId}}
Authorization: Bearer {{teacherToken}}
Content-Type: application/json
{
  "to": "2020-01-01"
}
HTTP 400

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

PATCH {{baseUrl}}/poll/abc
Authorization: Bearer {{teacherToken}}
Content-Type: application/json
{
  "name": "Test"
}
HTTP 400

# --- Deep-copy isolation of student_list ---
POST {{baseUrl}}/student_list
Authorization: Bearer {{teacherToken}}
Content-Type: application/json
{
  "name": "Dočasný seznam",
  "students": [1]
}
HTTP 201

GET {{baseUrl}}/student_list
Authorization: Bearer {{teacherToken}}
HTTP 200
[Captures]
tempListId: jsonpath "$[?(@.name == 'Dočasný seznam')].id"

POST {{baseUrl}}/poll
Authorization: Bearer {{teacherToken}}
Content-Type: application/json
{
  "name": "Anketa s kopií seznamu",
  "from": "2020-01-01",
  "to": "2099-12-31",
  "student_list": {{tempListId}},
  "questions": [{ "type": "OPEN", "name": "Otázka" }]
}
HTTP 201

GET {{baseUrl}}/poll
Authorization: Bearer {{teacherToken}}
HTTP 200
[Captures]
isolatedPollId: jsonpath "$[?(@.name == 'Anketa s kopií seznamu')].id"

# Update original list to remove jenda and add bozena -> poll's respondents must NOT change
PUT {{baseUrl}}/student_list/{{tempListId}}
Authorization: Bearer {{teacherToken}}
Content-Type: application/json
{
  "name": "Dočasný seznam",
  "students": [1000]
}
HTTP 204

GET {{baseUrl}}/poll/{{isolatedPollId}}
Authorization: Bearer {{jendaToken}}
HTTP 200

GET {{baseUrl}}/poll/{{isolatedPollId}}
Authorization: Bearer {{bozenaToken}}
HTTP 404

DELETE {{baseUrl}}/student_list/{{tempListId}}
Authorization: Bearer {{teacherToken}}
HTTP 204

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
  "to": "2099-12-31"
}
HTTP 401

DELETE {{baseUrl}}/poll/{{activePollId}}
HTTP 401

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
  "to": "2099-12-31"
}
HTTP 403

DELETE {{baseUrl}}/poll/{{activePollId}}
Authorization: Bearer {{jendaToken}}
HTTP 403

# --- Delete polls & cleanup ---
DELETE {{baseUrl}}/poll/{{adminPollId}}
Authorization: Bearer {{teacherToken}}
HTTP 404

DELETE {{baseUrl}}/poll/abc
Authorization: Bearer {{teacherToken}}
HTTP 400

DELETE {{baseUrl}}/poll/{{activePollId}}
Authorization: Bearer {{teacherToken}}
HTTP 204

DELETE {{baseUrl}}/poll/{{activePollId}}
Authorization: Bearer {{teacherToken}}
HTTP 404

DELETE {{baseUrl}}/poll/{{endedPollId}}
Authorization: Bearer {{teacherToken}}
HTTP 204

DELETE {{baseUrl}}/poll/{{futurePollId}}
Authorization: Bearer {{teacherToken}}
HTTP 204

DELETE {{baseUrl}}/poll/{{isolatedPollId}}
Authorization: Bearer {{teacherToken}}
HTTP 204

DELETE {{baseUrl}}/poll/{{adminPollId}}
Authorization: Bearer {{adminToken}}
HTTP 204
