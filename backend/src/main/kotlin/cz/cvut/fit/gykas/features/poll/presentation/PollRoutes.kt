package cz.cvut.fit.gykas.features.poll.presentation

import cz.cvut.fit.gykas.core.auth.AuthUser
import cz.cvut.fit.gykas.core.auth.ROLE_ADMIN
import cz.cvut.fit.gykas.core.auth.ROLE_POLL_CREATOR
import cz.cvut.fit.gykas.core.auth.ROLE_STUDENT
import cz.cvut.fit.gykas.core.auth.withRoles
import cz.cvut.fit.gykas.core.pagination.Page
import cz.cvut.fit.gykas.core.pagination.PageRequest
import cz.cvut.fit.gykas.features.auth.application.AuthService
import cz.cvut.fit.gykas.features.poll.application.AnswerService
import cz.cvut.fit.gykas.features.poll.application.AnswerWriteResult
import cz.cvut.fit.gykas.features.poll.application.PollService
import cz.cvut.fit.gykas.features.poll.application.PollWriteResult
import cz.cvut.fit.gykas.features.poll.presentation.dto.CreateAnswerRequest
import cz.cvut.fit.gykas.features.poll.presentation.dto.CreatePollRequest
import cz.cvut.fit.gykas.features.poll.presentation.dto.PatchPollRequest
import cz.cvut.fit.gykas.features.poll.presentation.dto.PollResponse
import cz.cvut.fit.gykas.features.poll.presentation.dto.toAnswerResponse
import cz.cvut.fit.gykas.features.poll.presentation.dto.toDetailedPollResponse
import cz.cvut.fit.gykas.features.poll.presentation.dto.toDomain
import cz.cvut.fit.gykas.features.poll.presentation.dto.toPollResponse
import cz.cvut.fit.gykas.features.question.presentation.dto.toDomain
import cz.cvut.fit.gykas.features.student.presentation.dto.StudentResponse
import io.ktor.http.HttpStatusCode
import io.ktor.server.auth.principal
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.RoutingContext
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.patch
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import kotlinx.datetime.LocalDate

private fun PollWriteResult.toStatus() = when (this) {
    is PollWriteResult.Created -> HttpStatusCode.Created
    PollWriteResult.Patched -> HttpStatusCode.NoContent
    PollWriteResult.NotFound -> HttpStatusCode.NotFound
    PollWriteResult.Invalid -> HttpStatusCode.BadRequest
}

private fun AnswerWriteResult.toStatus() = when (this) {
    is AnswerWriteResult.Created -> HttpStatusCode.Created
    AnswerWriteResult.Invalid -> HttpStatusCode.BadRequest
    AnswerWriteResult.Conflict -> HttpStatusCode.Conflict
}

fun Route.pollModule(pollService: PollService, answerService: AnswerService, authService: AuthService) {
    suspend fun RoutingContext.getUserId(): Int? = with(
        call.principal<AuthUser>() ?: return null
    ) {
        authService.getByUuid(uuid).let {
            it ?: return null
            it.id
        }
    }

    withRoles(ROLE_POLL_CREATOR) {
        post {
            val userId = getUserId() ?: return@post call.respond(HttpStatusCode.Unauthorized)

            return@post call.respond(with(call.receive<CreatePollRequest>()) {
                pollService.create(
                    name,
                    from,
                    to,
                    studentList,
                    userId,
                    questions.map { it.toDomain() }
                ).toStatus()
            })
        }

        get {
            val userId = getUserId() ?: return@get call.respond(HttpStatusCode.Unauthorized)

            val ended = call.queryParameters["ended"]?.let {
                it.toBooleanStrictOrNull() ?: return@get call.respond(HttpStatusCode.BadRequest)
            }

            val (from, to) = try {
                val from = call.parameters["from"]?.let { LocalDate.parse(it) }
                val to = call.parameters["to"]?.let { LocalDate.parse(it) }

                Pair(from, to)
            } catch (_: IllegalArgumentException) {
                return@get call.respond(HttpStatusCode.BadRequest)
            }

            return@get call.respond(
                HttpStatusCode.OK,
                pollService.findAllOfPollCreator(
                    ended,
                    from,
                    to,
                    userId
                ).map { it.toPollResponse() }
            )
        }

        patch("{id}") {
            val userId = getUserId() ?: return@patch call.respond(HttpStatusCode.Unauthorized)

            val id = call.pathParameters["id"]?.toIntOrNull()
                ?: return@patch call.respond(HttpStatusCode.BadRequest)

            val request = call.receive<PatchPollRequest>()

            return@patch call.respond(
                pollService.patchOfPollCreator(
                    id,
                    request.name,
                    request.to,
                    request.studentList,
                    request.questions?.map { it.toDomain() },
                    userId
                ).toStatus()
            )
        }

        delete("{id}") {
            val userId = getUserId() ?: return@delete call.respond(HttpStatusCode.Unauthorized)

            val id = call.pathParameters["id"]?.toIntOrNull()
                ?: return@delete call.respond(HttpStatusCode.BadRequest)

            return@delete call.respond(
                if (pollService.deleteOfPollCreator(id, userId)) HttpStatusCode.NoContent
                else HttpStatusCode.NotFound
            )
        }

        get("{id}/response") {
            val userId = getUserId() ?: return@get call.respond(HttpStatusCode.Unauthorized)

            val id = call.parameters["id"]?.toIntOrNull() ?: return@get call.respond(HttpStatusCode.BadRequest)

            val page = call.queryParameters["page"]?.toLongOrNull() ?: 1
            val pageSize = call.queryParameters["pageSize"]?.toIntOrNull() ?: 25

            if (pollService.findByIdOfPollCreator(id, userId) == null) {
                return@get call.respond(HttpStatusCode.NotFound)
            }

            return@get call.respond(
                HttpStatusCode.OK,
                with(
                    answerService.findAllPaginatedOfPoll(id, PageRequest(page, pageSize))
                ) {
                    Page(
                        page,
                        totalPages,
                        pageSize,
                        this.payload.map { it.toAnswerResponse() }
                    )
                }
            )
        }
    }

    withRoles(ROLE_STUDENT) {
        post("{id}") {
            val request = call.receive<CreateAnswerRequest>()
            val userId = getUserId() ?: return@post call.respond(HttpStatusCode.Unauthorized)
            val id = call.pathParameters["id"]?.toIntOrNull()
                ?: return@post call.respond(HttpStatusCode.BadRequest)

            val poll = pollService.findByIdOfStudent(id, userId)
                ?: return@post call.respond(HttpStatusCode.NotFound)

            return@post call.respond(
                answerService.create(
                    poll.questions.map { it.id },
                    request.answers.map { it?.toDomain() },
                    userId
                ).toStatus()
            )
        }

        route("respondent") {
            get {
                val userId = getUserId() ?: return@get call.respond(HttpStatusCode.Unauthorized)

                val page = call.queryParameters["page"]?.toLongOrNull() ?: 1
                val pageSize = call.queryParameters["pageSize"]?.toIntOrNull() ?: 25

                return@get call.respond(
                    HttpStatusCode.OK,
                    with(
                        pollService.findAllPaginatedOfStudent(
                            PageRequest(page, pageSize),
                            userId
                        )
                    ) {
                        Page(
                            page,
                            totalPages,
                            pageSize,
                            this.payload.map { it.toPollResponse() }
                        )
                    }
                )
            }
        }
    }

    withRoles(ROLE_ADMIN) {
        route("global") {
            get {
                val teacherIds = call.queryParameters["id"]?.let {
                    if (it.isEmpty()) return@get call.respond(
                        HttpStatusCode.OK,
                        Page(0, 0, 0, listOf<PollResponse>())
                    )

                    it.split(',').toTypedArray().map {
                        it.toIntOrNull() ?: return@get call.respond(HttpStatusCode.BadRequest)
                    }
                }
                val page = call.queryParameters["page"]?.toLongOrNull() ?: 1
                val pageSize = call.queryParameters["pageSize"]?.toIntOrNull() ?: 25

                return@get call.respond(
                    HttpStatusCode.OK,
                    with(
                        pollService.findAllPaginatedOfTeachers(
                            teacherIds?.toList(),
                            PageRequest(page, pageSize)
                        )
                    ) {
                        Page(
                            page,
                            totalPages,
                            pageSize,
                            this.payload.map { it.toPollResponse() }
                        )
                    })
            }
        }
    }

    get("{id}") {
        val usr = with(
            call.principal<AuthUser>() ?: return@get call.respond(HttpStatusCode.Unauthorized)
        ) {
            authService.getByUuid(uuid) ?: return@get call.respond(HttpStatusCode.Unauthorized)
        }

        val id = call.pathParameters["id"]?.toIntOrNull()
            ?: return@get call.respond(HttpStatusCode.BadRequest)

        if (usr.isAdmin) {
            return@get call.respond(pollService.findById(id)?.toDetailedPollResponse() ?: HttpStatusCode.NotFound)
        }

        if (usr.isPollCreator) {
            return@get call.respond(
                pollService.findByIdOfPollCreator(id, usr.id)?.toDetailedPollResponse()
                    ?: HttpStatusCode.NotFound
            )
        }

        if (usr.isStudent) {
            return@get call.respond(
                pollService.findByIdOfStudent(id, usr.id)?.toDetailedPollResponse()
                    ?: HttpStatusCode.NotFound
            )
        }

        return@get call.respond(HttpStatusCode.Forbidden)
    }
}