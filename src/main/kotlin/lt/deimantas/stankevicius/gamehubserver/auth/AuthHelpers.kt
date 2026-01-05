package lt.deimantas.stankevicius.gamehubserver.auth

import io.ktor.server.application.*
import io.ktor.server.auth.principal
import io.ktor.server.auth.jwt.*
import lt.deimantas.stankevicius.gamehubserver.db.Users
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.select
import org.jetbrains.exposed.sql.transactions.transaction

fun ApplicationCall.usernameFromJwt(): String {
    val principal = principal<JWTPrincipal>() ?: error("missing principal")
    return principal.payload.getClaim("username").asString()
}

fun requireUserIdByUsername(username: String): Int =
    transaction {
        Users
            .slice(Users.id)
            .select { Users.username eq username }
            .single()[Users.id].value
    }
