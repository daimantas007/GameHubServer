package lt.deimantas.stankevicius.gamehubserver.auth

import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.auth.*
import io.ktor.server.auth.jwt.*
import io.ktor.server.response.*


suspend fun ApplicationCall.requireRole(vararg allowed: Role): JWTPrincipal? {
    val principal = principal<JWTPrincipal>() ?: run {
        respond(HttpStatusCode.Unauthorized, ErrorResponse("unauthorized"))
        return null
    }
    val roleStr = principal.payload.getClaim("role").asString() ?: ""
    val userRole = runCatching { Role.valueOf(roleStr) }.getOrNull() ?: Role.USER
    if (userRole !in allowed) {
        respond(HttpStatusCode.Forbidden, ErrorResponse("forbidden", "required role not found"))
        return null
    }
    return principal
}
