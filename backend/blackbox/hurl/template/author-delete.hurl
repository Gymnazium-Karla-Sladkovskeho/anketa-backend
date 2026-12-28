# Deleting a teacher who owns templates deletes their personal templates too (ADR-0004),
# and the whole account goes in one transaction (no half-deleted user left behind).
# Uses its own throwaway teacher, so the seed fixtures stay untouched.

POST {{baseUrl}}/auth
Content-Type: application/json
{
  "username": "kramny",
  "password": "p2%123a"
}
HTTP 201
[Captures]
adminToken: jsonpath "$.access_token"

POST {{baseUrl}}/teacher
Authorization: Bearer {{adminToken}}
Content-Type: application/json
{
  "name": "Šablonář",
  "lastname": "Dočasný",
  "username": "sablonar.docasny"
}
HTTP 201
[Captures]
teacherPassword: jsonpath "$.password"

GET {{baseUrl}}/teacher?pageSize=1000
Authorization: Bearer {{adminToken}}
HTTP 200
[Captures]
teacherId: jsonpath "$.payload[?(@.username == 'sablonar.docasny')].id"

POST {{baseUrl}}/auth
Content-Type: application/json
{
  "username": "sablonar.docasny",
  "password": "{{teacherPassword}}"
}
HTTP 201
[Captures]
teacherToken: jsonpath "$.access_token"

POST {{baseUrl}}/template
Authorization: Bearer {{teacherToken}}
Content-Type: application/json
{
  "name": "Šablona mazaného učitele",
  "questions": [{ "type": "OPEN", "name": "Otázka" }]
}
HTTP 201

DELETE {{baseUrl}}/teacher/{{teacherId}}
Authorization: Bearer {{adminToken}}
HTTP 204

# The account is completely gone: deleting again is a 404 and login fails.
DELETE {{baseUrl}}/teacher/{{teacherId}}
Authorization: Bearer {{adminToken}}
HTTP 404

POST {{baseUrl}}/auth
Content-Type: application/json
{
  "username": "sablonar.docasny",
  "password": "{{teacherPassword}}"
}
HTTP 401
