package cz.cvut.fit.gykas.features.template.presentation

import cz.cvut.fit.gykas.core.auth.AuthUser
import cz.cvut.fit.gykas.core.auth.ROLE_ADMIN
import cz.cvut.fit.gykas.core.auth.ROLE_POLL_CREATOR
import cz.cvut.fit.gykas.core.auth.ROLE_TEACHER
import cz.cvut.fit.gykas.core.auth.withRoles
import cz.cvut.fit.gykas.features.auth.application.AuthService
import cz.cvut.fit.gykas.features.template.application.TemplateService
import cz.cvut.fit.gykas.features.template.application.TemplateWriteResult
import cz.cvut.fit.gykas.features.template.domain.TemplateScope
import cz.cvut.fit.gykas.features.template.domain.UnreadableTemplateException
import cz.cvut.fit.gykas.features.template.presentation.dto.TemplateRequest
import cz.cvut.fit.gykas.features.template.presentation.dto.toTemplateResponse
import cz.cvut.fit.gykas.features.template.presentation.dto.toTemplateSummaryResponse
import io.ktor.http.HttpStatusCode
import io.ktor.server.auth.principal
import io.ktor.server.plugins.BadRequestException
import io.ktor.server.request.ContentTransformationException
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.RoutingContext
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.put
import io.ktor.server.routing.route

/**
 * Personal templates under `/template`, global ones under `/template/global` (ADR-0004).
 *
 * - personal: any poll creator (teacher or admin), only their own templates;
 * - global: teachers and admins read, only admins write.
 *
 * A template outside the caller's scope, e.g. someone else's personal template or a global
 * one requested via `/template/{id}`, answers 404 so that its existence is not revealed.
 */
fun Route.templateModule(templateService: TemplateService, authService: AuthService) {
    suspend fun RoutingContext.currentUserId(): Int? {
        val principal = call.principal<AuthUser>() ?: return null
        return authService.getByUuid(principal.uuid)?.id
    }

    suspend fun RoutingContext.personalScope(): TemplateScope.Personal? =
        currentUserId()?.let { TemplateScope.Personal(it) }

    route("global") {
        withRoles(ROLE_TEACHER, ROLE_ADMIN) {
            get { listTemplates(templateService, TemplateScope.Global) }
            get("{id}") { getTemplate(templateService, TemplateScope.Global) }
        }

        withRoles(ROLE_ADMIN) {
            post {
                val userId = currentUserId() ?: return@post call.respond(HttpStatusCode.Unauthorized)
                createTemplate(templateService, TemplateScope.Global, userId)
            }
            put("{id}") { updateTemplate(templateService, TemplateScope.Global) }
            delete("{id}") { deleteTemplate(templateService, TemplateScope.Global) }
        }
    }

    withRoles(ROLE_POLL_CREATOR) {
        get {
            val scope = personalScope() ?: return@get call.respond(HttpStatusCode.Unauthorized)
            listTemplates(templateService, scope)
        }
        get("{id}") {
            val scope = personalScope() ?: return@get call.respond(HttpStatusCode.Unauthorized)
            getTemplate(templateService, scope)
        }
        post {
            val scope = personalScope() ?: return@post call.respond(HttpStatusCode.Unauthorized)
            createTemplate(templateService, scope, scope.ownerId)
        }
        put("{id}") {
            val scope = personalScope() ?: return@put call.respond(HttpStatusCode.Unauthorized)
            updateTemplate(templateService, scope)
        }
        delete("{id}") {
            val scope = personalScope() ?: return@delete call.respond(HttpStatusCode.Unauthorized)
            deleteTemplate(templateService, scope)
        }
    }
}

private fun RoutingContext.pathId(): Int? = call.pathParameters["id"]?.toIntOrNull()

/** The request body, or `null` when it is not a valid template JSON (unknown question type, …). */
private suspend fun RoutingContext.receiveTemplateOrNull(): TemplateRequest? =
    try {
        call.receive<TemplateRequest>()
    } catch (_: BadRequestException) {
        null
    } catch (_: ContentTransformationException) {
        null
    }

private suspend fun RoutingContext.listTemplates(service: TemplateService, scope: TemplateScope) {
    call.respond(HttpStatusCode.OK, service.findAll(scope).map { it.toTemplateSummaryResponse() })
}

private suspend fun RoutingContext.getTemplate(service: TemplateService, scope: TemplateScope) {
    val id = pathId() ?: return call.respond(HttpStatusCode.BadRequest)
    val template = try {
        service.findById(scope, id)
    } catch (_: UnreadableTemplateException) {
        // Logged by the repository; the client gets no stored content. PUT can repair it.
        return call.respond(HttpStatusCode.InternalServerError, "Template could not be read")
    } ?: return call.respond(HttpStatusCode.NotFound)

    call.respond(HttpStatusCode.OK, template.toTemplateResponse())
}

private suspend fun RoutingContext.createTemplate(service: TemplateService, scope: TemplateScope, creatorId: Int) {
    val request = receiveTemplateOrNull() ?: return call.respond(HttpStatusCode.BadRequest)

    when (val result = service.create(scope, creatorId, request.name, request.questions)) {
        is TemplateWriteResult.Created ->
            call.respond(HttpStatusCode.Created, result.template.toTemplateSummaryResponse())
        else -> call.respond(result.toStatus())
    }
}

private suspend fun RoutingContext.updateTemplate(service: TemplateService, scope: TemplateScope) {
    val id = pathId() ?: return call.respond(HttpStatusCode.BadRequest)
    val request = receiveTemplateOrNull() ?: return call.respond(HttpStatusCode.BadRequest)

    call.respond(service.update(scope, id, request.name, request.questions).toStatus())
}

private suspend fun RoutingContext.deleteTemplate(service: TemplateService, scope: TemplateScope) {
    val id = pathId() ?: return call.respond(HttpStatusCode.BadRequest)

    call.respond(if (service.delete(scope, id)) HttpStatusCode.NoContent else HttpStatusCode.NotFound)
}

private fun TemplateWriteResult.toStatus() = when (this) {
    is TemplateWriteResult.Created -> HttpStatusCode.Created
    TemplateWriteResult.Updated -> HttpStatusCode.NoContent
    TemplateWriteResult.NotFound -> HttpStatusCode.NotFound
    TemplateWriteResult.Invalid, TemplateWriteResult.DuplicateName -> HttpStatusCode.BadRequest
}
