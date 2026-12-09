package cz.cvut.fit.gykas.core.plugins

import io.ktor.server.http.content.staticResources
import io.ktor.server.response.respondText
import io.ktor.server.routing.Route
import io.ktor.server.routing.get

fun Route.configureRouting() {
    // Smoke-test endpoint that does not need the database.
    get("/") {
        call.respondText("Hello, World!")
    }
    // Static files from resources/static served under /api/static.
    staticResources("/static", "static")
}
