# API contracts

The frontend uses native `fetch` with the authentication token returned by Kotlin. Sources of truth, in order:

1. The backend source (`backend/src/main/kotlin`, DTOs in `presentation/dto`). JSON bodies are snake_case.
2. The running backend's generated docs at `/api/openapi` (route list only, no schemas).
3. `documentation/dev/swagger.json`, an early draft for routes not implemented yet. It already disagrees with the code in places (e.g. `/student-list` vs `/student_list`).

The frontend keeps no copy of the swagger file.

| Feature | Backend state |
| --- | --- |
| Authentication | `POST /auth`, `GET /auth/me`, `PATCH /auth/password`. The backend profile currently omits the first-login password-change flag. |
| Users and classes | `GET /class`, student and teacher CRUD, and `POST /auth/password/{id}`. Creation requires `username`. Teacher list responses include `page`, `page_size`, `total_pages`, and `payload`. Password reset uses the global user ID. |
| Student lists | The client calls `/student_list` with numeric student IDs in write payloads, as in `feat/student_list`; a delete answered with 400 means a survey still uses the list. The route works once that branch reaches `main`. |
| Surveys, templates, results, PDF | Client routes follow the draft contract and depend on backend implementation. The PDF endpoint is expected to return `application/pdf`. |

`NUMERIC` questions display four choices from 1 (`Nesouhlasím`) to 4 (`Souhlasím`). The selected value is an integer from 1 to 4 when submission is implemented. Response submission still requires an endpoint and complete payload contract, including anonymity and how answers identify questions.
