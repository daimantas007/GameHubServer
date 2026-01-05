package lt.deimantas.stankevicius.gamehubserver.auth

import io.ktor.server.application.*
import io.ktor.server.auth.*
import io.ktor.server.auth.jwt.*
import io.ktor.server.response.*
import io.ktor.http.*
import kotlinx.serialization.Serializable

enum class Role { USER, ADMIN }

fun JWTPrincipal.role(): Role {
    val raw = payload.getClaim("role").asString() ?: "USER"
    return runCatching { Role.valueOf(raw) }.getOrDefault(Role.USER)
}

suspend fun ApplicationCall.requireRole(required: Role): JWTPrincipal? {
    val principal = principal<JWTPrincipal>()
    if (principal == null) {
        respond(HttpStatusCode.Unauthorized, lt.deimantas.stankevicius.gamehubserver.auth.ErrorResponse("missing token"))
        return null
    }

    val userRole = principal.role()
    if (userRole != required) {
        val details = "required=${required.name}, got=${userRole.name}"
        respond(HttpStatusCode.Forbidden, lt.deimantas.stankevicius.gamehubserver.auth.ErrorResponse("forbidden", details))
        return null
    }

    return principal
}
