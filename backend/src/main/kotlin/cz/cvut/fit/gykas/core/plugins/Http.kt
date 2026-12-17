package cz.cvut.fit.gykas.core.plugins

import io.ktor.http.ContentType
import io.ktor.server.plugins.swagger.swaggerUI
import io.ktor.server.routing.Route
import io.ktor.server.routing.openapi.OpenApiDocSource

fun Route.configureHttp() {
    val apiRoute = this
    // Serves Swagger UI at /api/openapi (spec at /api/openapi/documentation.yaml).
    // Generate the document only from the /api subtree so root-level frontend/static
    // routes are not documented as API endpoints (ktor-server-routing-openapi).
    swaggerUI(path = "openapi") {
        source = OpenApiDocSource.Routing(
            contentType = ContentType.Application.Yaml,
            routes = { apiRoute.descendants() }
        )
    }
}
