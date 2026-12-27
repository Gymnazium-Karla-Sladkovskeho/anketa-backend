# Student poll listing, answering, and creator response listing:
#   GET /poll/respondent, POST /poll/{id}, GET /poll/{id}/response
# Fixtures (seed.sql):
#   jindra (id=3, teacher) owns student_list 3 (jenda=1, bozena=1000)
#   kramny (id=2, admin) owns student_list 1 (jenda=1 only)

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

# Create active poll for student_list 1 (jenda only)
POST {{baseUrl}}/poll
Authorization: Bearer {{adminToken}}
Content-Type: application/json
{
  "name": "Anketa pro odpovědi",
  "from": "2020-01-01",
  "to": "2099-12-31",
  "student_list": 1,
  "questions": [
    { "type": "OPEN", "name": "Komentář", "mandatory": false },
    { "type": "NUMERIC", "name": "Hodnocení", "mandatory": true }
  ]
}
HTTP 201

GET {{baseUrl}}/poll
Authorization: Bearer {{adminToken}}
HTTP 200
[Captures]
pollId: jsonpath "$[?(@.name == 'Anketa pro odpovědi')].id"

# --- GET /poll/respondent ---
# Jenda is in student_list 1 -> sees the poll
GET {{baseUrl}}/poll/respondent?page=1&pageSize=10
Authorization: Bearer {{jendaToken}}
HTTP 200
[Asserts]
jsonpath "$.page" == 1
jsonpath "$.page_size" == 10
jsonpath "$.payload" count == 2
jsonpath "$.payload[*].id" contains {{pollId}}

# Bozena is NOT in student_list 1, only in student_list 3 (from answers.hurl) -> sees 1 poll
GET {{baseUrl}}/poll/respondent
Authorization: Bearer {{bozenaToken}}
HTTP 200
[Asserts]
jsonpath "$.payload" count == 1
jsonpath "$.payload[0].name" == "Blackbox odpovědi"

# Non-students and anonymous -> 403 / 401
GET {{baseUrl}}/poll/respondent
Authorization: Bearer {{teacherToken}}
HTTP 403

GET {{baseUrl}}/poll/respondent
Authorization: Bearer {{adminToken}}
HTTP 403

GET {{baseUrl}}/poll/respondent
HTTP 401

# --- POST /poll/{id} (submit answers) ---
# Invalid: wrong number of answers -> 400
POST {{baseUrl}}/poll/{{pollId}}
Authorization: Bearer {{jendaToken}}
Content-Type: application/json
{
  "answers": ["Jen jedna odpověď"]
}
HTTP 400

# Invalid: missing mandatory numeric answer (null) -> 400
POST {{baseUrl}}/poll/{{pollId}}
Authorization: Bearer {{jendaToken}}
Content-Type: application/json
{
  "answers": ["Super výuka", null]
}
HTTP 400

# Invalid path id -> 400
POST {{baseUrl}}/poll/abc
Authorization: Bearer {{jendaToken}}
Content-Type: application/json
{
  "answers": ["Super výuka", 1]
}
HTTP 400

# Student not in poll's student_list (bozena) -> 404
POST {{baseUrl}}/poll/{{pollId}}
Authorization: Bearer {{bozenaToken}}
Content-Type: application/json
{
  "answers": ["Cizí odpověď", 1]
}
HTTP 404

# Non-existent poll -> 404
POST {{baseUrl}}/poll/999999
Authorization: Bearer {{jendaToken}}
Content-Type: application/json
{
  "answers": ["Nikam", 1]
}
HTTP 404

# Non-students and anonymous -> 403 / 401
POST {{baseUrl}}/poll/{{pollId}}
Authorization: Bearer {{teacherToken}}
Content-Type: application/json
{
  "answers": ["Učitel", 1]
}
HTTP 403

POST {{baseUrl}}/poll/{{pollId}}
Content-Type: application/json
{
  "answers": ["Anonym", 1]
}
HTTP 401

# Valid submission by jenda -> 201
POST {{baseUrl}}/poll/{{pollId}}
Authorization: Bearer {{jendaToken}}
Content-Type: application/json
{
  "answers": ["Super výuka", 1]
}
HTTP 201

# --- GET /poll/{id}/response ---
# Owner sees paginated responses
GET {{baseUrl}}/poll/{{pollId}}/response?page=1&pageSize=10
Authorization: Bearer {{adminToken}}
HTTP 200
[Asserts]
jsonpath "$.page" == 1
jsonpath "$.page_size" == 10
jsonpath "$.payload" count == 1

# Another creator (jindra) cannot see admin's poll responses -> 404
GET {{baseUrl}}/poll/{{pollId}}/response
Authorization: Bearer {{teacherToken}}
HTTP 404

# Invalid path id -> 400
GET {{baseUrl}}/poll/abc/response
Authorization: Bearer {{adminToken}}
HTTP 400

# Student and anonymous -> 403 / 401
GET {{baseUrl}}/poll/{{pollId}}/response
Authorization: Bearer {{jendaToken}}
HTTP 403

GET {{baseUrl}}/poll/{{pollId}}/response
HTTP 401

# --- Cleanup ---
DELETE {{baseUrl}}/poll/{{pollId}}
Authorization: Bearer {{adminToken}}
HTTP 204