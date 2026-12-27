POST {{baseUrl}}/auth
Content-Type: application/json

{
  "username": "kramny",
  "password": "p2%123a"
}
HTTP 201
[Captures]
token: jsonpath "$.access_token"

PUT {{baseUrl}}/student_list/1
Authorization: Bearer {{token}}
Content-Type: application/json

{
  "name": "renamed-list",
  "students": []
}
HTTP 204

GET {{baseUrl}}/student_list/1
Authorization: Bearer {{token}}
HTTP 200
[Asserts]
jsonpath "$.name" == "renamed-list"
jsonpath "$.students" count == 0

PUT {{baseUrl}}/student_list/1
Authorization: Bearer {{token}}
Content-Type: application/json

{
  "name": "renamed-list",
  "students": [1]
}
HTTP 204

PUT {{baseUrl}}/student_list/3
Authorization: Bearer {{token}}
Content-Type: application/json

{
  "name": "forbidden-update",
  "students": []
}
HTTP 400

PUT {{baseUrl}}/student_list/not-an-id
Authorization: Bearer {{token}}
Content-Type: application/json

{
  "name": "unused",
  "students": []
}
HTTP 400

PUT {{baseUrl}}/student_list/999999999
Authorization: Bearer {{token}}
Content-Type: application/json

{
  "name": "unused",
  "students": []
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

PUT {{baseUrl}}/student_list/3
Authorization: Bearer {{token}}
Content-Type: application/json

{
  "name": "",
  "students": []
}
HTTP 400

PUT {{baseUrl}}/student_list/3
Authorization: Bearer {{token}}
Content-Type: application/json

{
  "name": null,
  "students": []
}
HTTP 400

GET {{baseUrl}}/student_list/3
Authorization: Bearer {{token}}
HTTP 200
[Asserts]
jsonpath "$.name" == "other-owner-list"
jsonpath "$.students[0].id" == 1