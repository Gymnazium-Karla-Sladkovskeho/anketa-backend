# Answers to a poll: POST /poll/{id}, GET /poll/{id}/response.
# Answers are matched to questions by position.
# Self-contained: cleans up the created poll at the end.
# Fixtures (seed.sql): students jenda and bozena are in list 3 owned by teacher jindra.

POST {{baseUrl}}/auth
Content-Type: application/json
{
  "username": "jindra",
  "password": "p2%123a"
}
HTTP 201
[Captures]
teacher: jsonpath "$.access_token"

POST {{baseUrl}}/auth
Content-Type: application/json
{
  "username": "jenda",
  "password": "p2%123a"
}
HTTP 201
[Captures]
student: jsonpath "$.access_token"

POST {{baseUrl}}/auth
Content-Type: application/json
{
  "username": "bozena",
  "password": "p2%123a"
}
HTTP 201
[Captures]
student2: jsonpath "$.access_token"

POST {{baseUrl}}/poll
Authorization: Bearer {{teacher}}
Content-Type: application/json
{
  "name": "Blackbox odpovědi",
  "from": "2020-01-01",
  "to": "2099-12-31",
  "student_list": 3,
  "questions": [
    {"type": "OPEN", "name": "Otevřená", "mandatory": true},
    {"type": "OPEN", "name": "Nepovinná"},
    {"type": "CLOSE", "name": "Uzavřená", "choices": [{"name": "1"}, {"name": "2"}], "mandatory": true},
    {"type": "NUMERIC", "name": "Škálová", "mandatory": true}
  ]
}
HTTP 201

GET {{baseUrl}}/poll
Authorization: Bearer {{teacher}}
HTTP 200
[Captures]
poll_id: jsonpath "$[?(@.name == 'Blackbox odpovědi')].id"

# The mandatory last question is missing.
POST {{baseUrl}}/poll/{{poll_id}}
Authorization: Bearer {{student}}
Content-Type: application/json
{"answers": ["42", null, "1"]}
HTTP 400

# More answers than questions.
POST {{baseUrl}}/poll/{{poll_id}}
Authorization: Bearer {{student}}
Content-Type: application/json
{"answers": ["42", null, "1", 3, 3]}
HTTP 400

# Null for a mandatory question.
POST {{baseUrl}}/poll/{{poll_id}}
Authorization: Bearer {{student}}
Content-Type: application/json
{"answers": [null, null, "1", 3]}
HTTP 400

# Only spaces.
POST {{baseUrl}}/poll/{{poll_id}}
Authorization: Bearer {{student}}
Content-Type: application/json
{"answers": ["   ", null, "1", 3]}
HTTP 400

# Empty text is not a way to skip an optional question.
POST {{baseUrl}}/poll/{{poll_id}}
Authorization: Bearer {{student}}
Content-Type: application/json
{"answers": ["42", "", "1", 3]}
HTTP 400

# A number for an open question.
POST {{baseUrl}}/poll/{{poll_id}}
Authorization: Bearer {{student}}
Content-Type: application/json
{"answers": [42, null, "1", 3]}
HTTP 400

# A number for a close question.
POST {{baseUrl}}/poll/{{poll_id}}
Authorization: Bearer {{student}}
Content-Type: application/json
{"answers": ["42", null, 1, 3]}
HTTP 400

# A text for a numeric question.
POST {{baseUrl}}/poll/{{poll_id}}
Authorization: Bearer {{student}}
Content-Type: application/json
{"answers": ["42", null, "1", "3"]}
HTTP 400

# Numeric out of range (1..4) and unknown close choice.
POST {{baseUrl}}/poll/{{poll_id}}
Authorization: Bearer {{student}}
Content-Type: application/json
{"answers": ["42", null, "1", 5]}
HTTP 400

POST {{baseUrl}}/poll/{{poll_id}}
Authorization: Bearer {{student}}
Content-Type: application/json
{"answers": ["42", null, "neexistuje", 3]}
HTTP 400

# Valid; had any rejected attempt stored partial data, this would conflict (409).
POST {{baseUrl}}/poll/{{poll_id}}
Authorization: Bearer {{student}}
Content-Type: application/json
{"answers": ["42", null, "1", 3]}
HTTP 201

# Duplicate submission by the same student -> 409 Conflict.
POST {{baseUrl}}/poll/{{poll_id}}
Authorization: Bearer {{student}}
Content-Type: application/json
{"answers": ["Jiná odpověď", null, "2", 1]}
HTTP 409

# The second student fills in the optional question and picks the other choice.
POST {{baseUrl}}/poll/{{poll_id}}
Authorization: Bearer {{student2}}
Content-Type: application/json
{"answers": ["Nic", "7", "2", 4]}
HTTP 201

# Positions, types, and anonymity are kept (no student names/usernames leaked).
GET {{baseUrl}}/poll/{{poll_id}}/response
Authorization: Bearer {{teacher}}
HTTP 200
[Asserts]
jsonpath "$.payload" count == 2
body contains "[\"42\",null,\"1\",3]"
body contains "[\"Nic\",\"7\",\"2\",4]"
body not contains "jenda"
body not contains "bozena"
body not contains "Perníček"
body not contains "Testovací"

# Cleanup
DELETE {{baseUrl}}/poll/{{poll_id}}
Authorization: Bearer {{teacher}}
HTTP 204
