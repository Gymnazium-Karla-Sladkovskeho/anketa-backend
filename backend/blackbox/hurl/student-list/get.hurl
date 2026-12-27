POST {{baseUrl}}/auth
Content-Type: application/json

{
  "username": "jindra",
  "password": "p2%123a"
}
HTTP 201
[Captures]
token: jsonpath "$.access_token"

GET {{baseUrl}}/student_list/3
Authorization: Bearer {{token}}
HTTP 200
[Asserts]
jsonpath "$.name" == "other-owner-list"
jsonpath "$.students[0].id" == 1

POST {{baseUrl}}/auth
Content-Type: application/json

{
  "username": "kramny",
  "password": "p2%123a"
}
HTTP 201
[Captures]
token: jsonpath "$.access_token"

GET {{baseUrl}}/student_list/1
Authorization: Bearer {{token}}
HTTP 200
[Asserts]
jsonpath "$.name" == "student-list"
jsonpath "$.students[0].id" == 1

GET {{baseUrl}}/student_list/3
Authorization: Bearer {{token}}
HTTP 404

GET {{baseUrl}}/student_list/not-an-id
Authorization: Bearer {{token}}
HTTP 400

GET {{baseUrl}}/student_list/999999999
Authorization: Bearer {{token}}
HTTP 404