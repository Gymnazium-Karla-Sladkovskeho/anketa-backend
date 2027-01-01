POST {{baseUrl}}/auth
Content-Type: application/json

{
  "username": "kramny",
  "password": "p2%123a"
}
HTTP 201
[Captures]
kramnyToken: jsonpath "$.access_token"

POST {{baseUrl}}/student_list
Authorization: Bearer {{kramnyToken}}
Content-Type: application/json

{
  "students": [1]
}
HTTP 201
[Captures]
unnamedId1: jsonpath "$.id"
[Asserts]
jsonpath "$.id" isInteger
jsonpath "$.name" == null

POST {{baseUrl}}/student_list
Authorization: Bearer {{kramnyToken}}
Content-Type: application/json

{
  "name": null,
  "students": [1]
}
HTTP 201
[Captures]
unnamedId2: jsonpath "$.id"
[Asserts]
jsonpath "$.id" isInteger
jsonpath "$.id" != {{unnamedId1}}
jsonpath "$.name" == null

GET {{baseUrl}}/student_list/{{unnamedId1}}
Authorization: Bearer {{kramnyToken}}
HTTP 200
[Asserts]
jsonpath "$.name" == null
jsonpath "$.students[0].id" == 1

GET {{baseUrl}}/student_list
Authorization: Bearer {{kramnyToken}}
HTTP 200
[Asserts]
jsonpath "$[?(@.id == 2)].id" not exists
jsonpath "$[?(@.id == {{unnamedId1}})].id" not exists
jsonpath "$[?(@.id == {{unnamedId2}})].id" not exists

POST {{baseUrl}}/student_list
Authorization: Bearer {{kramnyToken}}
Content-Type: application/json

{
  "name": "",
  "students": [1]
}
HTTP 400

POST {{baseUrl}}/student_list
Authorization: Bearer {{kramnyToken}}
Content-Type: application/json

{
  "name": "shared-list",
  "students": [1]
}
HTTP 201
[Captures]
kramnySharedId: jsonpath "$.id"
[Asserts]
jsonpath "$.id" isInteger

POST {{baseUrl}}/student_list
Authorization: Bearer {{kramnyToken}}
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
jindraToken: jsonpath "$.access_token"

POST {{baseUrl}}/student_list
Authorization: Bearer {{jindraToken}}
Content-Type: application/json

{
  "name": "shared-list",
  "students": [1]
}
HTTP 201
[Captures]
jindraSharedId: jsonpath "$.id"
[Asserts]
jsonpath "$.id" isInteger
jsonpath "$.id" != {{kramnySharedId}}

DELETE {{baseUrl}}/student_list/{{jindraSharedId}}
Authorization: Bearer {{jindraToken}}
HTTP 204

GET {{baseUrl}}/student_list
Authorization: Bearer {{kramnyToken}}
HTTP 200
[Asserts]
jsonpath "$[?(@.name == 'shared-list')].id" == {{kramnySharedId}}
jsonpath "$[?(@.id == {{jindraSharedId}})].id" not exists

PUT {{baseUrl}}/student_list/{{kramnySharedId}}
Authorization: Bearer {{kramnyToken}}
Content-Type: application/json

{
  "name": "student-list",
  "students": []
}
HTTP 400

GET {{baseUrl}}/student_list/{{kramnySharedId}}
Authorization: Bearer {{kramnyToken}}
HTTP 200
[Asserts]
jsonpath "$.name" == "shared-list"
jsonpath "$.students[0].id" == 1

DELETE {{baseUrl}}/student_list/{{unnamedId1}}
Authorization: Bearer {{kramnyToken}}
HTTP 204

DELETE {{baseUrl}}/student_list/{{unnamedId2}}
Authorization: Bearer {{kramnyToken}}
HTTP 204

DELETE {{baseUrl}}/student_list/{{kramnySharedId}}
Authorization: Bearer {{kramnyToken}}
HTTP 204