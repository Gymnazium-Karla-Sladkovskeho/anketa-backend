package cz.cvut.fit.gykas.core.plugins

import io.ktor.server.plugins.swagger.swaggerUI
import io.ktor.server.routing.Route

fun Route.configureHttp() {
    // Serves Swagger UI at /api/openapi (spec at /api/openapi/documentation.yaml).
    // With no explicit source, the OpenAPI document is generated from the
    // application's routing tree (ktor-server-routing-openapi).
    swaggerUI(path = "openapi")
}
