# Errors handled centrally in core/plugins/StatusPages.kt.

# --- Unreadable request body ---
POST {{baseUrl}}/auth
Content-Type: application/json
```
{ "username": "kramny", "password":
```
HTTP 400

POST {{baseUrl}}/auth
Content-Type: application/json
{
  "username": "kramny"
}
HTTP 400

POST {{baseUrl}}/auth
Content-Type: text/plain
```
kramny p2%123a
```
HTTP 415

# --- Unexpected error: a bare 500 without exception details ---
POST {{baseUrl}}/auth
Content-Type: application/json
{
  "username": "kramny",
  "password": "p2%123a"
}
HTTP 201
[Captures]
token: jsonpath "$.access_token"

# Pagination does not validate its input yet: page size 0 divides by zero.
GET {{baseUrl}}/teacher?pageSize=0
Authorization: Bearer {{token}}
HTTP 500
[Asserts]
body not contains "Exception"
body not contains "zero"
