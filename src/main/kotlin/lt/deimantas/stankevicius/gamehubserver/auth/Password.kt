package lt.deimantas.stankevicius.gamehubserver.auth

import org.mindrot.jbcrypt.BCrypt

fun hashPassword(password: String): String =
    BCrypt.hashpw(password, BCrypt.gensalt(12))

fun verifyPassword(password: String, hash: String): Boolean =
    BCrypt.checkpw(password, hash)
