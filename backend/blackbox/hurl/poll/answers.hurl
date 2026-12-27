# Answers to a poll: POST /poll/{id}, GET /poll/{id}/response.
# Answers are matched to questions by position.
# The poll created here stays in the database until the next reset (run.sh).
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

# A single-day poll is allowed.
POST {{baseUrl}}/poll
Authorization: Bearer {{teacher}}
Content-Type: application/json
{
  "name": "Blackbox odpovědi",
  "from": "2099-01-10",
  "to": "2099-01-10",
  "student_list": 3,
  "questions": [
    {"type": "OPEN", "name": "Otevřená", "mandatory": true},
    {"type": "OPEN", "name": "Nepovinná"},
    {"type": "CLOSE", "name": "Uzavřená", "choices": [{"name": "1"}, {"name": "2"}], "mandatory": true},
    {"type": "NUMERIC", "name": "Škálová", "mandatory": true}
  ]
}
HTTP 201

GET {{baseUrl}}/poll?ended=false&from=2099-01-10&to=2099-01-10
Authorization: Bearer {{teacher}}
HTTP 200
[Captures]
poll_id: jsonpath "$[0].id"
[Asserts]
jsonpath "$" count == 1

GET {{baseUrl}}/poll?ended=true&from=2099-01-10
Authorization: Bearer {{teacher}}
HTTP 200
[Asserts]
jsonpath "$" count == 0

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

# Valid; had any rejected attempt stored something, this would conflict.
POST {{baseUrl}}/poll/{{poll_id}}
Authorization: Bearer {{student}}
Content-Type: application/json
{"answers": ["42", null, "1", 3]}
HTTP 201

# The second student fills in the optional question and picks the other choice.
POST {{baseUrl}}/poll/{{poll_id}}
Authorization: Bearer {{student2}}
Content-Type: application/json
{"answers": ["Nic", "7", "2", 4]}
HTTP 201

# Positions and types are kept: the skipped question is null, numeric texts stay texts.
# The order of students is not defined, so the answers are looked up by the first one.
GET {{baseUrl}}/poll/{{poll_id}}/response
Authorization: Bearer {{teacher}}
HTTP 200
[Asserts]
jsonpath "$.payload" count == 2
body contains "[\"42\",null,\"1\",3]"
body contains "[\"Nic\",\"7\",\"2\",4]"
