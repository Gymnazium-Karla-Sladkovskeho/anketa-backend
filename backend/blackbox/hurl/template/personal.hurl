# Personal templates: /template (ADR-0004).
# Fixtures (seed.sql): 1 = global, 2 and 4 = admin's personal, 3 = teacher jindra's personal;
# 4 has unreadable questions in the database.
# Templates created here are deleted again; template 4 is left repaired.

# --- Teacher sees only their own personal templates ---
POST {{baseUrl}}/auth
Content-Type: application/json
{
  "username": "jindra",
  "password": "p2%123a"
}
HTTP 201
[Captures]
token: jsonpath "$.access_token"

GET {{baseUrl}}/template
Authorization: Bearer {{token}}
HTTP 200
[Asserts]
jsonpath "$" count == 1
jsonpath "$[0].id" == 3
jsonpath "$[0].name" == "Hodnocení výuky"
jsonpath "$[0].questions" not exists

GET {{baseUrl}}/template/3
Authorization: Bearer {{token}}
HTTP 200
[Asserts]
jsonpath "$.id" == 3
jsonpath "$.questions" count == 1
jsonpath "$.questions[0].type" == "NUMERIC"
jsonpath "$.questions[0].name" == "Celková známka"
jsonpath "$.questions[0].mandatory" == true

# Someone else's personal template and a global one are invisible here.
GET {{baseUrl}}/template/2
Authorization: Bearer {{token}}
HTTP 404

GET {{baseUrl}}/template/1
Authorization: Bearer {{token}}
HTTP 404

PUT {{baseUrl}}/template/2
Authorization: Bearer {{token}}
Content-Type: application/json
{
  "name": "Ukradená",
  "questions": []
}
HTTP 404

DELETE {{baseUrl}}/template/2
Authorization: Bearer {{token}}
HTTP 404

DELETE {{baseUrl}}/template/1
Authorization: Bearer {{token}}
HTTP 404

# --- Create ---
POST {{baseUrl}}/template
Authorization: Bearer {{token}}
Content-Type: application/json
{
  "name": "  Nová šablona ",
  "questions": [
    { "type": "NUMERIC", "name": "Hodnocení" },
    { "type": "CLOSE", "name": "Obtížnost", "choices": [{ "name": "lehké" }, { "name": "těžké" }], "mandatory": true }
  ]
}
HTTP 201
[Captures]
id: jsonpath "$.id"
[Asserts]
jsonpath "$.name" == "Nová šablona"

GET {{baseUrl}}/template/{{id}}
Authorization: Bearer {{token}}
HTTP 200
[Asserts]
jsonpath "$.name" == "Nová šablona"
jsonpath "$.questions" count == 2
jsonpath "$.questions[0].type" == "NUMERIC"
jsonpath "$.questions[0].mandatory" == false
jsonpath "$.questions[1].type" == "CLOSE"
jsonpath "$.questions[1].choices" count == 2
jsonpath "$.questions[1].mandatory" == true

# Same name again: compared trimmed and case-insensitively.
POST {{baseUrl}}/template
Authorization: Bearer {{token}}
Content-Type: application/json
{
  "name": " nová ŠABLONA",
  "questions": []
}
HTTP 400

# --- Validation ---
POST {{baseUrl}}/template
Authorization: Bearer {{token}}
Content-Type: application/json
{
  "name": "   ",
  "questions": []
}
HTTP 400

POST {{baseUrl}}/template
Authorization: Bearer {{token}}
Content-Type: application/json
{
  "name": "Neplatný typ",
  "questions": [{ "type": "INVALID", "name": "X" }]
}
HTTP 400

POST {{baseUrl}}/template
Authorization: Bearer {{token}}
Content-Type: application/json
{
  "name": "Bez možností",
  "questions": [{ "type": "CLOSE", "name": "Tempo", "choices": [] }]
}
HTTP 400

# NUL would make PostgreSQL fail; it must be a 400, not a 500.
POST {{baseUrl}}/template
Authorization: Bearer {{token}}
Content-Type: application/json
{
  "name": "Nula\u0000",
  "questions": []
}
HTTP 400

# Name longer than 200 characters.
POST {{baseUrl}}/template
Authorization: Bearer {{token}}
Content-Type: application/json
{
  "name": "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",
  "questions": []
}
HTTP 400

# Case-insensitive duplicates also for letters where Kotlin and PostgreSQL lowercase differently.
POST {{baseUrl}}/template
Authorization: Bearer {{token}}
Content-Type: application/json
{
  "name": "İstanbul ΟΔΟΣ",
  "questions": []
}
HTTP 201
[Captures]
unicodeId: jsonpath "$.id"

POST {{baseUrl}}/template
Authorization: Bearer {{token}}
Content-Type: application/json
{
  "name": "İstanbul ΟΔΟΣ",
  "questions": []
}
HTTP 400

DELETE {{baseUrl}}/template/{{unicodeId}}
Authorization: Bearer {{token}}
HTTP 204

# --- Update ---
# Without "questions" the request is rejected instead of wiping them.
PUT {{baseUrl}}/template/{{id}}
Authorization: Bearer {{token}}
Content-Type: application/json
{
  "name": "Jen přejmenování"
}
HTTP 400

# Renaming onto the teacher's other template is a duplicate.
PUT {{baseUrl}}/template/{{id}}
Authorization: Bearer {{token}}
Content-Type: application/json
{
  "name": "hodnocení výuky",
  "questions": []
}
HTTP 400

PUT {{baseUrl}}/template/{{id}}
Authorization: Bearer {{token}}
Content-Type: application/json
{
  "name": "Upravená šablona",
  "questions": [{ "type": "OPEN", "name": "Poznámky" }]
}
HTTP 204

GET {{baseUrl}}/template/{{id}}
Authorization: Bearer {{token}}
HTTP 200
[Asserts]
jsonpath "$.name" == "Upravená šablona"
jsonpath "$.questions" count == 1
jsonpath "$.questions[0].type" == "OPEN"

# --- Delete ---
DELETE {{baseUrl}}/template/{{id}}
Authorization: Bearer {{token}}
HTTP 204

GET {{baseUrl}}/template/{{id}}
Authorization: Bearer {{token}}
HTTP 404

# --- Admin has personal templates too, private like anyone's ---
POST {{baseUrl}}/auth
Content-Type: application/json
{
  "username": "kramny",
  "password": "p2%123a"
}
HTTP 201
[Captures]
token: jsonpath "$.access_token"

# The list works even though template 4 has unreadable questions.
GET {{baseUrl}}/template
Authorization: Bearer {{token}}
HTTP 200
[Asserts]
jsonpath "$" count == 2
jsonpath "$[0].id" == 2
jsonpath "$[1].id" == 4

GET {{baseUrl}}/template/3
Authorization: Bearer {{token}}
HTTP 404

PUT {{baseUrl}}/template/3
Authorization: Bearer {{token}}
Content-Type: application/json
{
  "name": "Převzatá",
  "questions": []
}
HTTP 404

DELETE {{baseUrl}}/template/3
Authorization: Bearer {{token}}
HTTP 404

# --- Unreadable stored questions: a generic 500 without content, repairable by PUT ---
GET {{baseUrl}}/template/4
Authorization: Bearer {{token}}
HTTP 500
[Asserts]
body not contains "not json"

PUT {{baseUrl}}/template/4
Authorization: Bearer {{token}}
Content-Type: application/json
{
  "name": "Opravená šablona",
  "questions": [{ "type": "OPEN", "name": "Znovu" }]
}
HTTP 204

GET {{baseUrl}}/template/4
Authorization: Bearer {{token}}
HTTP 200
[Asserts]
jsonpath "$.name" == "Opravená šablona"
jsonpath "$.questions" count == 1

# --- Students and anonymous callers have no access ---
POST {{baseUrl}}/auth
Content-Type: application/json
{
  "username": "jenda",
  "password": "p2%123a"
}
HTTP 201
[Captures]
token: jsonpath "$.access_token"

GET {{baseUrl}}/template
Authorization: Bearer {{token}}
HTTP 403

POST {{baseUrl}}/template
Authorization: Bearer {{token}}
Content-Type: application/json
{
  "name": "Studentská",
  "questions": []
}
HTTP 403

GET {{baseUrl}}/template
HTTP 401
