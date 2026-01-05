package lt.deimantas.stankevicius.gamehubserver.data.dto

import kotlinx.serialization.Serializable

@Serializable
data class FavoriteCreateRequest(val igdbGameId: Long)

@Serializable
data class FavoriteItem(val igdbGameId: Long)

@Serializable
data class FavoritesResponse(val items: List<FavoriteItem>)

@Serializable
data class GameDto(
    val id: Long,
    val name: String,
    val coverUrl: String? = null,
    val rating: Double? = null
)
