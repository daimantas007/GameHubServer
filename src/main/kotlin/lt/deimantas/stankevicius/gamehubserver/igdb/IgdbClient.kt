package lt.deimantas.stankevicius.gamehubserver.igdb

import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.request.*
import io.ktor.http.*
import kotlinx.serialization.Serializable

class IgdbClient(
    private val http: HttpClient,
    private val tokenService: IgdbTokenService,
    private val clientId: String
) {
    suspend fun searchGames(query: String, limit: Int = 10): List<IgdbGame> {
        val token = tokenService.getBearerToken()

        // IGDB query language (body yra plain text)
        val body = buildString {
            append("search \"")
            append(query.replace("\"", "\\\""))
            append("\";")
            append(" fields id,name,summary,first_release_date,cover.url;")
            append(" limit $limit;")
        }

        return http.post("https://api.igdb.com/v4/games") {
            header("Client-ID", clientId)
            header(HttpHeaders.Authorization, "Bearer $token")
            contentType(ContentType.Text.Plain)
            setBody(body)
        }.body()
    }

    suspend fun getGamesByIds(ids: List<Long>): List<IgdbGame> {
        if (ids.isEmpty()) return emptyList()

        val token = tokenService.getBearerToken()

        // Build IGDB query: where id = (123,456,789);
        val idList = ids.joinToString(",")
        val body = "where id = ($idList); fields id,name,cover.url,rating;"

        return http.post("https://api.igdb.com/v4/games") {
            header("Client-ID", clientId)
            header(HttpHeaders.Authorization, "Bearer $token")
            contentType(ContentType.Text.Plain)
            setBody(body)
        }.body()
    }

    @Serializable
    data class IgdbGame(
        val id: Long,
        val name: String,
        val summary: String? = null,
        val first_release_date: Long? = null,
        val cover: IgdbCover? = null,
        val rating: Double? = null
    )

    @Serializable
    data class IgdbCover(
        val url: String? = null
    )
}
