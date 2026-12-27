# Admin global polls view: GET /poll/global
# Fixtures (seed.sql): kramny (id=2, admin), jindra (id=3, teacher), jenda (id=1, student).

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
  "username": "jindra",
  "password": "p2%123a"
}
HTTP 201
[Captures]
teacherToken: jsonpath "$.access_token"

POST {{baseUrl}}/auth
Content-Type: application/json
{
  "username": "jenda",
  "password": "p2%123a"
}
HTTP 201
[Captures]
studentToken: jsonpath "$.access_token"

# Seed two polls: one by teacher (id=3), one by admin (id=2)
POST {{baseUrl}}/poll
Authorization: Bearer {{teacherToken}}
Content-Type: application/json
{
  "name": "Učitelova globální",
  "from": "2020-01-01",
  "to": "2099-12-31",
  "student_list": 3,
  "questions": [{ "type": "OPEN", "name": "Otázka" }]
}
HTTP 201

POST {{baseUrl}}/poll
Authorization: Bearer {{adminToken}}
Content-Type: application/json
{
  "name": "Adminova globální",
  "from": "2020-01-01",
  "to": "2099-12-31",
  "student_list": 1,
  "questions": [{ "type": "OPEN", "name": "Otázka" }]
}
HTTP 201

GET {{baseUrl}}/poll
Authorization: Bearer {{teacherToken}}
HTTP 200
[Captures]
teacherPollId: jsonpath "$[?(@.name == 'Učitelova globální')].id"

GET {{baseUrl}}/poll
Authorization: Bearer {{adminToken}}
HTTP 200
[Captures]
adminPollId: jsonpath "$[?(@.name == 'Adminova globální')].id"

# --- Admin reads all polls ---
GET {{baseUrl}}/poll/global
Authorization: Bearer {{adminToken}}
HTTP 200
[Asserts]
jsonpath "$.page" == 1
jsonpath "$.page_size" == 25
jsonpath "$.payload" count == 3

# Filter by teacher id=3
GET {{baseUrl}}/poll/global?id=3
Authorization: Bearer {{adminToken}}
HTTP 200
[Asserts]
jsonpath "$.payload" count == 2
jsonpath "$.payload[*].id" contains {{teacherPollId}}

# Filter by multiple comma-separated ids
GET {{baseUrl}}/poll/global?id=2,3
Authorization: Bearer {{adminToken}}
HTTP 200
[Asserts]
jsonpath "$.payload" count == 3

# Empty id parameter returns empty page (per PollRoutes.kt)
GET {{baseUrl}}/poll/global?id=
Authorization: Bearer {{adminToken}}
HTTP 200
[Asserts]
jsonpath "$.page" == 0
jsonpath "$.total_pages" == 0
jsonpath "$.page_size" == 0
jsonpath "$.payload" count == 0

# Pagination
GET {{baseUrl}}/poll/global?page=1&pageSize=1
Authorization: Bearer {{adminToken}}
HTTP 200
[Asserts]
jsonpath "$.page" == 1
jsonpath "$.page_size" == 1
jsonpath "$.total_pages" == 3
jsonpath "$.payload" count == 1

# Invalid id parameter -> 400
GET {{baseUrl}}/poll/global?id=abc
Authorization: Bearer {{adminToken}}
HTTP 400

GET {{baseUrl}}/poll/global?id=3,notanumber
Authorization: Bearer {{adminToken}}
HTTP 400

# --- Non-admins and anonymous callers have no access ---
GET {{baseUrl}}/poll/global
Authorization: Bearer {{teacherToken}}
HTTP 403

GET {{baseUrl}}/poll/global
Authorization: Bearer {{studentToken}}
HTTP 403

GET {{baseUrl}}/poll/global
HTTP 401

# --- Cleanup ---
DELETE {{baseUrl}}/poll/{{teacherPollId}}
Authorization: Bearer {{teacherToken}}
HTTP 204

DELETE {{baseUrl}}/poll/{{adminPollId}}
Authorization: Bearer {{adminToken}}
HTTP 204