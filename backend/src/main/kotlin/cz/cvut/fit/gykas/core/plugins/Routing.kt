package cz.cvut.fit.gykas.core.plugins

import io.ktor.server.http.content.staticResources
import io.ktor.server.response.respondText
import io.ktor.server.routing.Route
import io.ktor.server.routing.get

fun Route.configureRouting() {
    // Root-level routes; this is outside the /api namespace and is reserved for the frontend.
    // Smoke-test endpoint that does not need the database.
    get("/") {
        call.respondText("Hello, World!")
    }
    // Static files from resources/static served under /static.
    staticResources("/static", "static")
}
