package lt.deimantas.stankevicius.gamehubserver.routes

import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.auth.*
import io.ktor.server.response.*
import io.ktor.server.request.*
import io.ktor.server.routing.*
import lt.deimantas.stankevicius.gamehubserver.auth.ErrorResponse
import lt.deimantas.stankevicius.gamehubserver.auth.StatusResponse
import lt.deimantas.stankevicius.gamehubserver.auth.usernameFromJwt
import lt.deimantas.stankevicius.gamehubserver.auth.requireUserIdByUsername
import lt.deimantas.stankevicius.gamehubserver.data.dto.FavoriteCreateRequest
import lt.deimantas.stankevicius.gamehubserver.data.dto.FavoriteItem
import lt.deimantas.stankevicius.gamehubserver.data.dto.FavoritesResponse
import lt.deimantas.stankevicius.gamehubserver.data.dto.GameDto
import lt.deimantas.stankevicius.gamehubserver.data.tables.Favorites
import lt.deimantas.stankevicius.gamehubserver.igdb.IgdbClient
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.and
import org.jetbrains.exposed.sql.deleteWhere
import org.jetbrains.exposed.sql.insertIgnore
import org.jetbrains.exposed.sql.select
import org.jetbrains.exposed.sql.transactions.transaction

fun Route.favoritesRoutes(igdbClient: IgdbClient) {
    authenticate("auth-jwt") {
        route("/favorites") {

            get {
                val username = call.usernameFromJwt()
                val userId = requireUserIdByUsername(username)

                val items = transaction {
                    Favorites
                        .select { Favorites.userId eq userId }
                        .map { FavoriteItem(it[Favorites.igdbGameId]) }
                }

                call.respond(FavoritesResponse(items))
            }

            get("/resolved") {
                val username = call.usernameFromJwt()
                val userId = requireUserIdByUsername(username)

                val ids = transaction {
                    Favorites
                        .select { Favorites.userId eq userId }
                        .map { it[Favorites.igdbGameId] }
                }

                if (ids.isEmpty()) {
                    call.respond(emptyList<GameDto>())
                    return@get
                }

                val igdbGames = igdbClient.getGamesByIds(ids)
                val gamesByIdMap = igdbGames.associateBy { it.id }
                
                // Maintain order from database
                val orderedGames = ids.mapNotNull { id ->
                    gamesByIdMap[id]?.let { game ->
                        GameDto(
                            id = game.id,
                            name = game.name,
                            coverUrl = game.cover?.url,
                            rating = game.rating
                        )
                    }
                }

                call.respond(orderedGames)
            }

            post {
                val username = call.usernameFromJwt()
                val userId = requireUserIdByUsername(username)

                val req = runCatching { call.receive<FavoriteCreateRequest>() }.getOrElse { e ->
                    call.respond(HttpStatusCode.BadRequest, ErrorResponse("invalid request", e.message))
                    return@post
                }

                val created = transaction {
                    Favorites.insertIgnore {
                        it[Favorites.userId] = userId
                        it[Favorites.igdbGameId] = req.igdbGameId
                    }.insertedCount > 0
                }

                if (!created) {
                    call.respond(HttpStatusCode.Conflict, ErrorResponse("already exists"))
                } else {
                    call.respond(HttpStatusCode.Created, StatusResponse("created"))
                }
            }

            delete("/{igdbGameId}") {
                val username = call.usernameFromJwt()
                val userId = requireUserIdByUsername(username)

                val igdbGameId = call.parameters["igdbGameId"]?.toLongOrNull()
                if (igdbGameId == null) {
                    call.respond(HttpStatusCode.BadRequest, ErrorResponse("invalid igdbGameId"))
                    return@delete
                }

                val deleted = transaction {
                    Favorites.deleteWhere {
                        (Favorites.userId eq userId) and (Favorites.igdbGameId eq igdbGameId)
                    }
                }

                if (deleted == 0) {
                    call.respond(HttpStatusCode.NotFound, ErrorResponse("not found"))
                } else {
                    call.respond(HttpStatusCode.OK, StatusResponse("deleted"))
                }
            }
        }
    }
}
