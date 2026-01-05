package lt.deimantas.stankevicius.gamehubserver.igdb

import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.request.*
import io.ktor.http.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlin.math.max

class IgdbTokenService(
    private val http: HttpClient,
    private val clientId: String,
    private val clientSecret: String
) {
    private val mutex = Mutex()

    // cache
    private var cachedToken: String? = null
    private var expiresAtMs: Long = 0L

    suspend fun getBearerToken(): String = mutex.withLock {
        val now = System.currentTimeMillis()
        val token = cachedToken
        if (token != null && now < expiresAtMs) return token

        val resp: TwitchTokenResponse = http.post("https://id.twitch.tv/oauth2/token") {
            parameter("client_id", clientId)
            parameter("client_secret", clientSecret)
            parameter("grant_type", "client_credentials")
            contentType(ContentType.Application.FormUrlEncoded)
        }.body()

        // expires_in yra sekundėmis. pasidarom bufferį, kad neatmuštų ant ribos.
        val bufferSec = 60L
        val ttlSec = max(0L, resp.expires_in - bufferSec)
        cachedToken = resp.access_token
        expiresAtMs = now + ttlSec * 1000L

        resp.access_token
    }

    @Serializable
    private data class TwitchTokenResponse(
        val access_token: String,
        val expires_in: Long,
        val token_type: String
    )
}
