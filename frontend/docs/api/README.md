# API contracts

The frontend uses native `fetch` with the authentication token returned by Kotlin. Sources of truth, in order:

1. The backend source (`backend/src/main/kotlin`, DTOs in `presentation/dto`). JSON bodies are snake_case.
2. The running backend's generated docs at `/api/openapi` (route list only, no schemas).
3. `documentation/dev/swagger.json`, an early draft for routes not implemented yet. It already disagrees with the code in places (e.g. `/student-list` vs `/student_list`).

The frontend keeps no copy of the swagger file.

| Feature | Backend state |
| --- | --- |
| Authentication | `POST /auth`, `GET /auth/me`, `PATCH /auth/password`. |
| Users and classes | `GET /class`, student and teacher CRUD, and `POST /auth/password/{id}`. Creation requires `username`. Teacher list responses include `page`, `page_size`, `total_pages`, and `payload`. Password reset uses the global user ID. |
| Student lists | The client calls `/student_list` with numeric student IDs in write payloads; a delete answered with 400 means a survey still uses the list. |
| Templates | `/template` (own) and `/template/global` CRUD, see ADR-0004. A write answered with 400 usually means that the name is taken. Questions carry `mandatory`; the editor has no field for it yet and sends back the value it received. |
| Surveys, results, PDF | Not in the backend yet. Client routes follow the draft contract. The PDF endpoint is expected to return `application/pdf`. |

`NUMERIC` questions display four choices from 1 (`Nesouhlasím`) to 4 (`Souhlasím`). The selected value is an integer from 1 to 4 when submission is implemented. Response submission still requires an endpoint and complete payload contract, including anonymity and how answers identify questions.
