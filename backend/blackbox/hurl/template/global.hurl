# Global templates: /template/global (ADR-0004).
# Fixtures (seed.sql): 1 = global, 2 and 4 = admin's personal, 3 = teacher jindra's personal.
# Everything created here is deleted again, so other files see the seed state.

# --- Teacher may read, not write ---
POST {{baseUrl}}/auth
Content-Type: application/json
{
  "username": "jindra",
  "password": "p2%123a"
}
HTTP 201
[Captures]
token: jsonpath "$.access_token"

GET {{baseUrl}}/template/global
Authorization: Bearer {{token}}
HTTP 200
[Asserts]
jsonpath "$" count == 1
jsonpath "$[0].id" == 1
jsonpath "$[0].name" == "Hodnocení výuky"

GET {{baseUrl}}/template/global/1
Authorization: Bearer {{token}}
HTTP 200
[Asserts]
jsonpath "$.questions" count == 2
jsonpath "$.questions[0].type" == "OPEN"
jsonpath "$.questions[0].mandatory" == false
jsonpath "$.questions[1].type" == "CLOSE"
jsonpath "$.questions[1].choices" count == 3
jsonpath "$.questions[1].mandatory" == true

# A personal template is not reachable through the global endpoint.
GET {{baseUrl}}/template/global/3
Authorization: Bearer {{token}}
HTTP 404

POST {{baseUrl}}/template/global
Authorization: Bearer {{token}}
Content-Type: application/json
{
  "name": "Učitelova globální",
  "questions": []
}
HTTP 403

PUT {{baseUrl}}/template/global/1
Authorization: Bearer {{token}}
Content-Type: application/json
{
  "name": "Přepsaná",
  "questions": []
}
HTTP 403

DELETE {{baseUrl}}/template/global/1
Authorization: Bearer {{token}}
HTTP 403

# --- Admin manages global templates ---
POST {{baseUrl}}/auth
Content-Type: application/json
{
  "username": "kramny",
  "password": "p2%123a"
}
HTTP 201
[Captures]
token: jsonpath "$.access_token"

# Global names are unique among global templates (trimmed, case-insensitive).
POST {{baseUrl}}/template/global
Authorization: Bearer {{token}}
Content-Type: application/json
{
  "name": "HODNOCENÍ výuky ",
  "questions": []
}
HTTP 400

# A global name may equal some personal template's name ("Adminova šablona" is personal).
POST {{baseUrl}}/template/global
Authorization: Bearer {{token}}
Content-Type: application/json
{
  "name": "Adminova šablona",
  "questions": [{ "type": "OPEN", "name": "Dotaz", "mandatory": true }]
}
HTTP 201
[Captures]
id: jsonpath "$.id"

GET {{baseUrl}}/template/global
Authorization: Bearer {{token}}
HTTP 200
[Asserts]
jsonpath "$" count == 2

# The admin's personal list is unaffected.
GET {{baseUrl}}/template
Authorization: Bearer {{token}}
HTTP 200
[Asserts]
jsonpath "$" count == 2
jsonpath "$[0].id" == 2
jsonpath "$[1].id" == 4

PUT {{baseUrl}}/template/global/{{id}}
Authorization: Bearer {{token}}
Content-Type: application/json
{
  "name": "Globální anketa o škole",
  "questions": []
}
HTTP 204

GET {{baseUrl}}/template/global/{{id}}
Authorization: Bearer {{token}}
HTTP 200
[Asserts]
jsonpath "$.name" == "Globální anketa o škole"
jsonpath "$.questions" count == 0

# The admin's personal template is not editable through the global endpoint.
PUT {{baseUrl}}/template/global/2
Authorization: Bearer {{token}}
Content-Type: application/json
{
  "name": "Zglobalizovaná",
  "questions": []
}
HTTP 404

DELETE {{baseUrl}}/template/global/{{id}}
Authorization: Bearer {{token}}
HTTP 204

GET {{baseUrl}}/template/global/{{id}}
Authorization: Bearer {{token}}
HTTP 404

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

GET {{baseUrl}}/template/global
Authorization: Bearer {{token}}
HTTP 403

POST {{baseUrl}}/template/global
Authorization: Bearer {{token}}
Content-Type: application/json
{
  "name": "Studentská globální",
  "questions": []
}
HTTP 403

PUT {{baseUrl}}/template/global/1
Authorization: Bearer {{token}}
Content-Type: application/json
{
  "name": "Přepsaná",
  "questions": []
}
HTTP 403

DELETE {{baseUrl}}/template/global/1
Authorization: Bearer {{token}}
HTTP 403

GET {{baseUrl}}/template/global
HTTP 401

GET {{baseUrl}}/template/global/1
HTTP 401

POST {{baseUrl}}/template/global
Content-Type: application/json
{
  "name": "Anonymní",
  "questions": []
}
HTTP 401

PUT {{baseUrl}}/template/global/1
Content-Type: application/json
{
  "name": "Anonymní",
  "questions": []
}
HTTP 401

DELETE {{baseUrl}}/template/global/1
HTTP 401
