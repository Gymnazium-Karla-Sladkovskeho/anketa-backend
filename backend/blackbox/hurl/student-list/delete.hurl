POST {{baseUrl}}/auth
Content-Type: application/json

{
  "username": "kramny",
  "password": "p2%123a"
}
HTTP 201
[Captures]
token: jsonpath "$.access_token"

DELETE {{baseUrl}}/student_list/not-an-id
Authorization: Bearer {{token}}
HTTP 400

DELETE {{baseUrl}}/student_list/999999999
Authorization: Bearer {{token}}
HTTP 404

DELETE {{baseUrl}}/student_list/3
Authorization: Bearer {{token}}
HTTP 404

DELETE {{baseUrl}}/student_list/2
Authorization: Bearer {{token}}
HTTP 204

GET {{baseUrl}}/student_list/2
Authorization: Bearer {{token}}
HTTP 404