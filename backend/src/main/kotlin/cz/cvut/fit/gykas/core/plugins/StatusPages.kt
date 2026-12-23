package cz.cvut.fit.gykas.core.plugins

import io.ktor.http.HttpStatusCode
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.plugins.BadRequestException
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.request.ContentTransformationException
import io.ktor.server.request.httpMethod
import io.ktor.server.request.path
import io.ktor.server.response.respond
import org.slf4j.LoggerFactory

private val log = LoggerFactory.getLogger("cz.cvut.fit.gykas.core.plugins.StatusPages")

fun Application.configureStatusPages() {
    install(StatusPages) {
        exception<BadRequestException> { call, _ ->
            call.respond(HttpStatusCode.BadRequest)
        }
        exception<ContentTransformationException> { call, _ ->
            call.respond(HttpStatusCode.UnsupportedMediaType)
        }
        exception<Throwable> { call, cause ->
            // The message may contain SQL parameters or request data, so only its type is logged.
            log.error("Unhandled {} on {} {}", cause.javaClass.name, call.request.httpMethod.value, call.request.path())
            log.debug("Unhandled exception", cause)
            call.respond(HttpStatusCode.InternalServerError)
        }
    }
}
