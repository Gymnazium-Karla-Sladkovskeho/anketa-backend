# API contracts

The frontend uses native `fetch` with the authentication token returned by Kotlin. The checked-in `swagger.json` is an earlier contract draft. For implemented routes, use the backend source and its `/openapi` endpoint.

| Feature | Backend state |
| --- | --- |
| Authentication | `POST /auth`, `GET /auth/me`, `PATCH /auth/password`. The backend profile currently omits the first-login password-change flag. |
| Users and classes | `GET /class`, student and teacher CRUD, and `POST /auth/password/{id}`. Creation requires `username`. Teacher list responses include `page`, `page_size`, `total_pages`, and `payload`. Password reset uses the global user ID. |
| Student lists | Available in `feat/student_list` as `/student_list`. That branch uses numeric student IDs in write payloads. Integration is pending when the route reaches `main`. |
| Surveys, templates, results, PDF | Client routes follow the draft contract and depend on backend implementation. The PDF endpoint is expected to return `application/pdf`. |

`NUMERIC` questions display four choices from 1 (`Nesouhlasím`) to 4 (`Souhlasím`). The selected value is an integer from 1 to 4 when submission is implemented. Response submission still requires an endpoint and complete payload contract, including anonymity and how answers identify questions.
