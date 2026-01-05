package lt.deimantas.stankevicius.gamehubserver.auth

import kotlinx.serialization.Serializable

@Serializable
data class AuthRequest(val username: String, val password: String)

@Serializable
data class AuthResponse(val token: String)

@Serializable
data class ErrorResponse(val error: String, val details: String? = null)

@Serializable
data class StatusResponse(val status: String)

@Serializable
data class MeResponse(val username: String, val role: String)

@Serializable
data class AdminPingResponse(val ok: Boolean, val msg: String)
