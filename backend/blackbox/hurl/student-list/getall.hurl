GET {{baseUrl}}/student_list
HTTP 401

POST {{baseUrl}}/auth
Content-Type: application/json

{
  "username": "jenda",
  "password": "p2%123a"
}
HTTP 201
[Captures]
token: jsonpath "$.access_token"

GET {{baseUrl}}/student_list
Authorization: Bearer {{token}}
HTTP 403

POST {{baseUrl}}/auth
Content-Type: application/json

{
  "username": "kramny",
  "password": "p2%123a"
}
HTTP 201
[Captures]
token: jsonpath "$.access_token"

GET {{baseUrl}}/student_list
Authorization: Bearer {{token}}
HTTP 200
[Asserts]
jsonpath "$[?(@.id == 1)].id" == 1
jsonpath "$[?(@.id == 3)].id" not exists