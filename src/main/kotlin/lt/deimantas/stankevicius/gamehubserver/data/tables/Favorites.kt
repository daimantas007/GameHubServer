package lt.deimantas.stankevicius.gamehubserver.data.tables

import org.jetbrains.exposed.dao.id.IntIdTable

object Favorites : IntIdTable("favorites") {
    val userId = integer("user_id").index()
    val igdbGameId = long("igdb_game_id").index()

    init {
        uniqueIndex(userId, igdbGameId)
    }
}
