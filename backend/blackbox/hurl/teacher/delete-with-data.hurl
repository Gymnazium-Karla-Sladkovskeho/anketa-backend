# Teacher 100 (seed.sql) owns a student list, a poll with answers and a template:
# deleting the teacher deletes all of it (ON DELETE CASCADE).
POST {{baseUrl}}/auth
Content-Type: application/json
{
  "username": "kramny",
  "password": "p2%123a"
}
HTTP 201
[Captures]
token: jsonpath "$.access_token"

GET {{baseUrl}}/teacher/100
Authorization: Bearer {{token}}
HTTP 200

DELETE {{baseUrl}}/teacher/100
Authorization: Bearer {{token}}
HTTP 204

GET {{baseUrl}}/teacher/100
Authorization: Bearer {{token}}
HTTP 404

DELETE {{baseUrl}}/teacher/100
Authorization: Bearer {{token}}
HTTP 404

# The student who answered and was on the list stays.
GET {{baseUrl}}/student/1
Authorization: Bearer {{token}}
HTTP 200

POST {{baseUrl}}/auth
Content-Type: application/json
{
  "username": "odchozi.testovaci",
  "password": "p2%123a"
}
HTTP 401
