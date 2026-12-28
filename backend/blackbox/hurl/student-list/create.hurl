POST {{baseUrl}}/auth
Content-Type: application/json

{
  "username": "kramny",
  "password": "p2%123a"
}
HTTP 201
[Captures]
token: jsonpath "$.access_token"

POST {{baseUrl}}/student_list
Authorization: Bearer {{token}}
Content-Type: application/json

{
  "students": [1]
}
HTTP 201
[Asserts]
jsonpath "$.id" == 12
jsonpath "$.name" == null

POST {{baseUrl}}/student_list
Authorization: Bearer {{token}}
Content-Type: application/json

{
  "name": null,
  "students": [1]
}
HTTP 201
[Asserts]
jsonpath "$.id" == 13
jsonpath "$.name" == null

GET {{baseUrl}}/student_list/12
Authorization: Bearer {{token}}
HTTP 200
[Asserts]
jsonpath "$.name" == null
jsonpath "$.students[0].id" == 1

GET {{baseUrl}}/student_list
Authorization: Bearer {{token}}
HTTP 200
[Asserts]
jsonpath "$[?(@.id == 2)].id" not exists
jsonpath "$[?(@.id == 12)].id" not exists
jsonpath "$[?(@.id == 13)].id" not exists

POST {{baseUrl}}/student_list
Authorization: Bearer {{token}}
Content-Type: application/json

{
  "name": "",
  "students": [1]
}
HTTP 400

POST {{baseUrl}}/student_list
Authorization: Bearer {{token}}
Content-Type: application/json

{
  "name": "shared-list",
  "students": [1]
}
HTTP 201
[Asserts]
jsonpath "$.id" == 14

POST {{baseUrl}}/student_list
Authorization: Bearer {{token}}
Content-Type: application/json

{
  "name": "shared-list",
  "students": [1]
}
HTTP 400

POST {{baseUrl}}/auth
Content-Type: application/json

{
  "username": "jindra",
  "password": "p2%123a"
}
HTTP 201
[Captures]
token: jsonpath "$.access_token"

POST {{baseUrl}}/student_list
Authorization: Bearer {{token}}
Content-Type: application/json

{
  "name": "shared-list",
  "students": [1]
}
HTTP 201
[Asserts]
jsonpath "$.id" == 15

DELETE {{baseUrl}}/student_list/15
Authorization: Bearer {{token}}
HTTP 204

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
jsonpath "$[?(@.name == 'shared-list')].id" == 14
jsonpath "$[?(@.id == 16)].id" not exists

PUT {{baseUrl}}/student_list/14
Authorization: Bearer {{token}}
Content-Type: application/json

{
  "name": "student-list",
  "students": []
}
HTTP 400

GET {{baseUrl}}/student_list/14
Authorization: Bearer {{token}}
HTTP 200
[Asserts]
jsonpath "$.name" == "shared-list"
jsonpath "$.students[0].id" == 1

DELETE {{baseUrl}}/student_list/12
Authorization: Bearer {{token}}
HTTP 204

DELETE {{baseUrl}}/student_list/13
Authorization: Bearer {{token}}
HTTP 204

DELETE {{baseUrl}}/student_list/14
Authorization: Bearer {{token}}
HTTP 204