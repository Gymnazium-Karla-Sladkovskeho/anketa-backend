# Student poll listing, submission date windows, duplicate protection, and response listing:
#   GET /poll/respondent, POST /poll/{id}, GET /poll/{id}/response
# Self-contained: cleans up all created polls at the end.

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

# Active poll for student_list 3 (jenda + bozena)
POST {{baseUrl}}/poll
Authorization: Bearer {{teacherToken}}
Content-Type: application/json
{
  "name": "Aktivní anketa pro odpovědi",
  "from": "2020-01-01",
  "to": "2099-12-31",
  "student_list": 3,
  "questions": [
    { "type": "OPEN", "name": "Komentář", "mandatory": false },
    { "type": "NUMERIC", "name": "Hodnocení", "mandatory": true }
  ]
}
HTTP 201

# Future poll (not yet open for answers)
POST {{baseUrl}}/poll
Authorization: Bearer {{teacherToken}}
Content-Type: application/json
{
  "name": "Budoucí anketa pro odpovědi",
  "from": "2099-01-01",
  "to": "2099-12-31",
  "student_list": 3,
  "questions": [
    { "type": "OPEN", "name": "Dotaz", "mandatory": true }
  ]
}
HTTP 201

# Ended poll (closed for answers)
POST {{baseUrl}}/poll
Authorization: Bearer {{teacherToken}}
Content-Type: application/json
{
  "name": "Ukončená anketa pro odpovědi",
  "from": "2020-01-01",
  "to": "2020-06-30",
  "student_list": 3,
  "questions": [
    { "type": "OPEN", "name": "Dotaz", "mandatory": true }
  ]
}
HTTP 201

# Admin poll for student_list 1 (jenda only)
POST {{baseUrl}}/poll
Authorization: Bearer {{adminToken}}
Content-Type: application/json
{
  "name": "Adminova anketa pro Jendu",
  "from": "2020-01-01",
  "to": "2099-12-31",
  "student_list": 1,
  "questions": [
    { "type": "OPEN", "name": "Dotaz", "mandatory": true }
  ]
}
HTTP 201

GET {{baseUrl}}/poll
Authorization: Bearer {{teacherToken}}
HTTP 200
[Captures]
activePollId: jsonpath "$[?(@.name == 'Aktivní anketa pro odpovědi')].id"
futurePollId: jsonpath "$[?(@.name == 'Budoucí anketa pro odpovědi')].id"
endedPollId: jsonpath "$[?(@.name == 'Ukončená anketa pro odpovědi')].id"

GET {{baseUrl}}/poll
Authorization: Bearer {{adminToken}}
HTTP 200
[Captures]
adminPollId: jsonpath "$[?(@.name == 'Adminova anketa pro Jendu')].id"

# --- GET /poll/respondent ---
GET {{baseUrl}}/poll/respondent?page=1&pageSize=10
Authorization: Bearer {{jendaToken}}
HTTP 200
[Asserts]
jsonpath "$.page" == 1
jsonpath "$.page_size" == 10
jsonpath "$.payload" count == 4

# Bozena is in list 3 (3 polls), NOT in admin's list 1
GET {{baseUrl}}/poll/respondent
Authorization: Bearer {{bozenaToken}}
HTTP 200
[Asserts]
jsonpath "$.payload" count == 3

GET {{baseUrl}}/poll/respondent
Authorization: Bearer {{teacherToken}}
HTTP 403

GET {{baseUrl}}/poll/respondent
Authorization: Bearer {{adminToken}}
HTTP 403

GET {{baseUrl}}/poll/respondent
HTTP 401

# --- POST /poll/{id} (submission date windows & validation) ---
# Future poll -> 400
POST {{baseUrl}}/poll/{{futurePollId}}
Authorization: Bearer {{jendaToken}}
Content-Type: application/json
{
  "answers": ["Brzká odpověď"]
}
HTTP 400

# Ended poll -> 400
POST {{baseUrl}}/poll/{{endedPollId}}
Authorization: Bearer {{jendaToken}}
Content-Type: application/json
{
  "answers": ["Pozdní odpověď"]
}
HTTP 400

# Unassigned student (bozena on adminPollId) -> 404
POST {{baseUrl}}/poll/{{adminPollId}}
Authorization: Bearer {{bozenaToken}}
Content-Type: application/json
{
  "answers": ["Cizí odpověď"]
}
HTTP 404

# Non-existent poll & invalid id -> 404 / 400
POST {{baseUrl}}/poll/999999
Authorization: Bearer {{jendaToken}}
Content-Type: application/json
{
  "answers": ["Nikam"]
}
HTTP 404

POST {{baseUrl}}/poll/abc
Authorization: Bearer {{jendaToken}}
Content-Type: application/json
{
  "answers": ["Neplatné ID", 1]
}
HTTP 400

# Non-students & anonymous -> 403 / 401
POST {{baseUrl}}/poll/{{activePollId}}
Authorization: Bearer {{teacherToken}}
Content-Type: application/json
{
  "answers": ["Učitel", 1]
}
HTTP 403

POST {{baseUrl}}/poll/{{activePollId}}
Content-Type: application/json
{
  "answers": ["Anonym", 1]
}
HTTP 401

# Valid submissions by jenda & bozena -> 201, duplicate -> 409
POST {{baseUrl}}/poll/{{activePollId}}
Authorization: Bearer {{jendaToken}}
Content-Type: application/json
{
  "answers": ["Super výuka", 1]
}
HTTP 201

POST {{baseUrl}}/poll/{{activePollId}}
Authorization: Bearer {{jendaToken}}
Content-Type: application/json
{
  "answers": ["Opakovaná odpověď", 2]
}
HTTP 409

POST {{baseUrl}}/poll/{{activePollId}}
Authorization: Bearer {{bozenaToken}}
Content-Type: application/json
{
  "answers": [null, 3]
}
HTTP 201

# --- GET /poll/{id}/response ---
GET {{baseUrl}}/poll/{{activePollId}}/response?page=1&pageSize=1
Authorization: Bearer {{teacherToken}}
HTTP 200
[Asserts]
jsonpath "$.page" == 1
jsonpath "$.page_size" == 1
jsonpath "$.total_pages" == 2
jsonpath "$.payload" count == 1

GET {{baseUrl}}/poll/{{activePollId}}/response?page=2&pageSize=1
Authorization: Bearer {{teacherToken}}
HTTP 200
[Asserts]
jsonpath "$.page" == 2
jsonpath "$.payload" count == 1

# Other creator (admin) cannot read teacher's responses via creator endpoint -> 404
GET {{baseUrl}}/poll/{{activePollId}}/response
Authorization: Bearer {{adminToken}}
HTTP 404

GET {{baseUrl}}/poll/abc/response
Authorization: Bearer {{teacherToken}}
HTTP 400

GET {{baseUrl}}/poll/{{activePollId}}/response
Authorization: Bearer {{jendaToken}}
HTTP 403

GET {{baseUrl}}/poll/{{activePollId}}/response
HTTP 401

# --- Cleanup ---
DELETE {{baseUrl}}/poll/{{activePollId}}
Authorization: Bearer {{teacherToken}}
HTTP 204

DELETE {{baseUrl}}/poll/{{futurePollId}}
Authorization: Bearer {{teacherToken}}
HTTP 204

DELETE {{baseUrl}}/poll/{{endedPollId}}
Authorization: Bearer {{teacherToken}}
HTTP 204

DELETE {{baseUrl}}/poll/{{adminPollId}}
Authorization: Bearer {{adminToken}}
HTTP 204
