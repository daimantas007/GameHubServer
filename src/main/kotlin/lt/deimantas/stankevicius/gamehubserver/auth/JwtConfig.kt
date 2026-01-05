package lt.deimantas.stankevicius.gamehubserver.auth

import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import io.ktor.server.application.*
import io.ktor.server.auth.*
import io.ktor.server.auth.jwt.*

data class JwtSettings(
    val issuer: String,
    val audience: String,
    val realm: String,
    val secret: String
)

object JwtConfig {
    lateinit var settings: JwtSettings
    lateinit var algorithm: Algorithm

    fun init(app: Application) {
        val cfg = app.environment.config
        settings = JwtSettings(
            issuer = cfg.property("jwt.issuer").getString(),
            audience = cfg.property("jwt.audience").getString(),
            realm = cfg.property("jwt.realm").getString(),
            secret = cfg.property("jwt.secret").getString()
        )
        algorithm = Algorithm.HMAC256(settings.secret)

        app.install(Authentication) {
            jwt("auth-jwt") {
                realm = settings.realm
                verifier(
                    JWT.require(algorithm)
                        .withIssuer(settings.issuer)
                        .withAudience(settings.audience)
                        .build()
                )
                validate { cred ->
                    val username = cred.payload.getClaim("username").asString()
                    if (!username.isNullOrBlank()) JWTPrincipal(cred.payload) else null
                }
            }
        }
    }

    fun makeToken(username: String, role: String): String =
        JWT.create()
            .withIssuer(settings.issuer)
            .withAudience(settings.audience)
            .withClaim("username", username)
            .withClaim("role", role)
            .sign(algorithm)
}
