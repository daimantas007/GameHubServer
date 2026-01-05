package lt.deimantas.stankevicius.gamehubserver

import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.auth.*
import io.ktor.server.auth.jwt.*
import io.ktor.server.plugins.callloging.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import io.ktor.client.*
import io.ktor.client.engine.cio.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.plugins.logging.*
import io.ktor.serialization.kotlinx.json.*

import lt.deimantas.stankevicius.gamehubserver.igdb.igdbRoutes
import lt.deimantas.stankevicius.gamehubserver.db.Users
import org.jetbrains.exposed.sql.*
import org.jetbrains.exposed.sql.transactions.transaction
import org.jetbrains.exposed.sql.SchemaUtils
import org.mindrot.jbcrypt.BCrypt
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.TimeZone


import lt.deimantas.stankevicius.gamehubserver.db.UsersTable
import lt.deimantas.stankevicius.gamehubserver.data.tables.Favorites
import lt.deimantas.stankevicius.gamehubserver.auth.Role
import lt.deimantas.stankevicius.gamehubserver.auth.requireRole
import lt.deimantas.stankevicius.gamehubserver.auth.role
import lt.deimantas.stankevicius.gamehubserver.auth.AuthRequest
import lt.deimantas.stankevicius.gamehubserver.auth.AuthResponse
import lt.deimantas.stankevicius.gamehubserver.auth.ErrorResponse
import lt.deimantas.stankevicius.gamehubserver.auth.StatusResponse
import lt.deimantas.stankevicius.gamehubserver.auth.MeResponse
import lt.deimantas.stankevicius.gamehubserver.auth.AdminPingResponse
import lt.deimantas.stankevicius.gamehubserver.igdb.IgdbClient
import lt.deimantas.stankevicius.gamehubserver.igdb.IgdbTokenService
import lt.deimantas.stankevicius.gamehubserver.routes.favoritesRoutes

fun Application.module() {
    TimeZone.setDefault(TimeZone.getTimeZone("UTC"))

    install(CallLogging)
    install(ContentNegotiation) {
        json(Json {
            prettyPrint = true
            ignoreUnknownKeys = true
            isLenient = true
        })
    }

    // --- DB config ---
    val rawJdbcUrl = environment.config.property("db.jdbcUrl").getString()
    val dbUser = environment.config.property("db.user").getString()
    val dbPass = environment.config.property("db.password").getString()

    val options = "options=" + URLEncoder.encode("-c TimeZone=UTC", StandardCharsets.UTF_8)
    val jdbcUrl = if (rawJdbcUrl.contains("?")) "$rawJdbcUrl&$options" else "$rawJdbcUrl?$options"

    val hikari = HikariConfig().apply {
        this.jdbcUrl = jdbcUrl
        this.username = dbUser
        this.password = dbPass
        driverClassName = "org.postgresql.Driver"
        maximumPoolSize = 5
    }
    Database.connect(HikariDataSource(hikari))

    transaction {
        // jei DB jau egzistuoja ir pridėjai role stulpelį, patogiausia dev režime: docker compose down -v
        SchemaUtils.createMissingTablesAndColumns(UsersTable, Favorites)
    }

    // --- JWT config ---
    val jwtIssuer = environment.config.property("jwt.issuer").getString()
    val jwtAudience = environment.config.property("jwt.audience").getString()
    val jwtRealm = environment.config.property("jwt.realm").getString()
    val jwtSecret = environment.config.property("jwt.secret").getString()
    val jwtAlg = Algorithm.HMAC256(jwtSecret)

    fun makeToken(username: String, role: String): String =
        JWT.create()
            .withIssuer(jwtIssuer)
            .withAudience(jwtAudience)
            .withClaim("username", username)
            .withClaim("role", role)
            .sign(jwtAlg)

    install(Authentication) {
        jwt("auth-jwt") {
            realm = jwtRealm
            verifier(
                JWT.require(jwtAlg)
                    .withIssuer(jwtIssuer)
                    .withAudience(jwtAudience)
                    .build()
            )
            validate { credential ->
                val username = credential.payload.getClaim("username").asString()
                val role = credential.payload.getClaim("role").asString()
                if (!username.isNullOrBlank() && !role.isNullOrBlank()) JWTPrincipal(credential.payload) else null
            }
        }
    }

    // --- IGDB client wiring ---
    val igdbClientId = environment.config.property("igdb.clientId").getString()
    val igdbClientSecret = environment.config.property("igdb.clientSecret").getString()

    val httpClient = HttpClient(CIO) {
        install(io.ktor.client.plugins.contentnegotiation.ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true; isLenient = true })
        }
        install(Logging) { logger = Logger.SIMPLE; level = LogLevel.INFO }
    }

    val igdbTokenService = IgdbTokenService(httpClient, igdbClientId, igdbClientSecret)
    val igdbClient = IgdbClient(httpClient, igdbTokenService, igdbClientId)

    routing {
        get("/") { call.respondText("GameHubServer is running") }
        get("/health") { call.respond(StatusResponse("ok")) }

        route("/auth") {
            post("/register") {
                val req = runCatching { call.receive<AuthRequest>() }.getOrElse { e ->
                    call.respond(HttpStatusCode.BadRequest, ErrorResponse("invalid request", e.message))
                    return@post
                }

                if (req.username.isBlank() || req.password.isBlank()) {
                    call.respond(HttpStatusCode.BadRequest, ErrorResponse("username/password required"))
                    return@post
                }

                val created = transaction {
                    val exists = UsersTable.select { UsersTable.username eq req.username }.count() > 0
                    if (exists) return@transaction false

                    UsersTable.insert {
                        it[UsersTable.username] = req.username
                        it[UsersTable.passwordHash] = BCrypt.hashpw(req.password, BCrypt.gensalt(12))
                        it[UsersTable.role] = "USER"
                        it[UsersTable.createdAt] = System.currentTimeMillis()
                    }
                    true
                }

                if (!created) {
                    call.respond(HttpStatusCode.Conflict, ErrorResponse("username already exists"))
                    return@post
                }

                call.respond(HttpStatusCode.Created, StatusResponse("created"))
            }

            post("/login") {
                val req = runCatching { call.receive<AuthRequest>() }.getOrElse { e ->
                    call.respond(HttpStatusCode.BadRequest, ErrorResponse("invalid request", e.message))
                    return@post
                }

                val userRow = transaction {
                    UsersTable.select { UsersTable.username eq req.username }.singleOrNull()
                } ?: run {
                    call.respond(HttpStatusCode.Unauthorized, ErrorResponse("bad credentials"))
                    return@post
                }

                val hash = userRow[Users.passwordHash]
                if (!BCrypt.checkpw(req.password, hash)) {
                    call.respond(HttpStatusCode.Unauthorized, ErrorResponse("bad credentials"))
                    return@post
                }

                val role = userRow[UsersTable.role]
                call.respond(AuthResponse(token = makeToken(req.username, role)))
            }
        }

        // register IGDB routes
        igdbRoutes(igdbClient)
        favoritesRoutes(igdbClient)

        authenticate("auth-jwt") {
            get("/me") {
                val principal = call.principal<JWTPrincipal>()!!
                val username = principal.payload.getClaim("username").asString()
                val role = principal.payload.getClaim("role").asString()
                call.respond(MeResponse(username = username, role = role))
            }

            get("/admin/ping") {
                call.requireRole(Role.ADMIN) ?: return@get
                call.respond(AdminPingResponse(ok = true, msg = "hello admin"))
            }
        }
    }
}
