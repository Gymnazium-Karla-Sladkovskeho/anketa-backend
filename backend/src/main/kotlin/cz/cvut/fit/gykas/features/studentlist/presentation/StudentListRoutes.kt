package cz.cvut.fit.gykas.features.studentlist.presentation

import cz.cvut.fit.gykas.core.auth.AuthUser
import cz.cvut.fit.gykas.core.auth.ROLE_ADMIN
import cz.cvut.fit.gykas.core.auth.ROLE_POLL_CREATOR
import cz.cvut.fit.gykas.core.auth.ROLE_TEACHER
import cz.cvut.fit.gykas.core.auth.withRoles
import cz.cvut.fit.gykas.features.auth.application.AuthService
import cz.cvut.fit.gykas.features.studentlist.application.StudentListService
import cz.cvut.fit.gykas.features.studentlist.domain.DeleteStudentListResult
import cz.cvut.fit.gykas.features.studentlist.presentation.dto.CreateStudentListRequest
import cz.cvut.fit.gykas.features.studentlist.presentation.dto.EditStudentListRequest
import cz.cvut.fit.gykas.features.studentlist.presentation.dto.toCreateStudentResponse
import cz.cvut.fit.gykas.features.studentlist.presentation.dto.toStudentListReponse
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.auth.principal
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.RoutingContext
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.path
import io.ktor.server.routing.post
import io.ktor.server.routing.put
import java.util.Optional
import kotlin.jvm.optionals.getOrNull


fun Route.studentListModule(studentListService: StudentListService, authService: AuthService) {
    suspend fun RoutingContext.getUserId(): Int? =
        with(
            call.principal<AuthUser>() ?: return null
        ) {
            authService.getByUuid(uuid).let {
                it ?: return null
                it.id
            }
        }

    withRoles(ROLE_POLL_CREATOR, ROLE_TEACHER, ROLE_ADMIN) {
        post {
            val userId = getUserId() ?: return@post call.respond(HttpStatusCode.Unauthorized)

            val request = call.receive<CreateStudentListRequest>()
            val list = studentListService.createOfPollCreator(
                userId,
                request.name,
                request.students
            ) ?: return@post call.respond(HttpStatusCode.BadRequest)

            call.respond(HttpStatusCode.Created, list.toCreateStudentResponse())
        }

        get {
            val userId = getUserId() ?: return@get call.respond(HttpStatusCode.Unauthorized)

            val res = studentListService.findAllOfPollCreator(userId)
            call.respond(HttpStatusCode.OK, res.map { it.toStudentListReponse() })
        }

        get("{id}") {
            val userId = getUserId() ?: return@get call.respond(HttpStatusCode.Unauthorized)
            val id = call.pathParameters["id"]?.toIntOrNull() ?: return@get call.respond(HttpStatusCode.BadRequest)

            val res = studentListService.findByIdOfPollCreator(userId, id)
                ?: return@get call.respond(HttpStatusCode.NotFound)

            call.respond(HttpStatusCode.OK, res.toStudentListReponse())
        }

        put("{id}") {
            val userId = getUserId() ?: return@put call.respond(HttpStatusCode.Unauthorized)
            val id = call.pathParameters["id"]?.toIntOrNull() ?: return@put call.respond(HttpStatusCode.BadRequest)

            val request = call.receive<EditStudentListRequest>()

            val ok = studentListService.updateOfPollCreator(
                userId,
                id,
                request.name,
                request.students)

            if (!ok) {
                return@put call.respond(HttpStatusCode.BadRequest)
            }

            call.respond(HttpStatusCode.NoContent)
        }

        delete("{id}") {
            val userId = getUserId() ?: return@delete call.respond(HttpStatusCode.Unauthorized)
            val id = call.pathParameters["id"]?.toIntOrNull()
                ?: return@delete call.respond(HttpStatusCode.BadRequest)

            when (studentListService.deleteOfPollCreator(userId, id)) {
                DeleteStudentListResult.NOT_FOUND -> call.respond(HttpStatusCode.NotFound)
                DeleteStudentListResult.IN_USE -> call.respond(HttpStatusCode.BadRequest)
                DeleteStudentListResult.DELETED -> call.respond(HttpStatusCode.NoContent)
            }
        }
    }
}