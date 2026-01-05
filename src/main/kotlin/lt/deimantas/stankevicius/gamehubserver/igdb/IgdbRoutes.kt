package lt.deimantas.stankevicius.gamehubserver.igdb

import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import lt.deimantas.stankevicius.gamehubserver.auth.ErrorResponse

fun Route.igdbRoutes(igdbClient: IgdbClient) {
    route("/igdb") {
        get("/games/search") {
            val q = call.request.queryParameters["q"]?.trim().orEmpty()
            if (q.isBlank()) {
                call.respond(HttpStatusCode.BadRequest, ErrorResponse("q query param required"))
                return@get
            }

            val limit = call.request.queryParameters["limit"]?.toIntOrNull() ?: 10
            val safeLimit = limit.coerceIn(1, 50)

            try {
                val results = igdbClient.searchGames(q, safeLimit)
                call.respond(results)
            } catch (e: Exception) {
                // expose error message in dev to help debugging (avoid in production)
                call.application.environment.log.error("IGDB search failed", e)
                call.respond(HttpStatusCode.InternalServerError, lt.deimantas.stankevicius.gamehubserver.auth.ErrorResponse("igdb error", e.message))
            }
        }
    }
}
