// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 Jareer Abdullah

package app.bdstudios.editor.token

import java.util.Base64
import app.bdstudios.editor.ConcatNative
import org.json.JSONObject

/**
 * One BD Studios license token, format 2, as the BD Studios Token Generator
 * makes it:
 *
 *     token   = "BD5-" + b64url(payload) + "." + b64url(signature)
 *     payload = {"v":2,"u":"1","n":"Paijo","a":<epoch s>,"h":<jam>,"e":<epoch s>,"i":"<8 acak>"}
 *     signed  = UTF-8 bytes of "BD5-" + b64url(payload)
 *
 * `u` is the user's number, `n` their name, `a` the activation time, `h`
 * the chosen duration in hours and `e` the expiry, always `a + h * 3600`.
 * The generator shows the token as "User 1 / Paijo / BD5-..."; [LicenseVerifier]
 * accepts that whole line and finds the token in it.
 */
data class License(
    val token: String,
    val userNo: String,
    val userName: String,
    val activeAt: Long,
    val durationHours: Long,
    val expiresAt: Long,
    val id: String,
) {
    fun toJson(): JSONObject = JSONObject()
        .put("token", token)
        .put("u", userNo)
        .put("n", userName)
        .put("a", activeAt)
        .put("h", durationHours)
        .put("e", expiresAt)
        .put("i", id)

    companion object {
        fun fromJson(o: JSONObject) = License(
            token = o.getString("token"),
            userNo = o.getString("u"),
            userName = o.getString("n"),
            activeAt = o.getLong("a"),
            durationHours = o.getLong("h"),
            expiresAt = o.getLong("e"),
            id = o.optString("i"),
        )
    }
}

/** Why a token was refused. */
enum class TokenProblem { FORMAT, SIGNATURE, FIELDS, DURATION, EXPIRY_MISMATCH }

class TokenRejected(val problem: TokenProblem) : Exception(problem.name)

object LicenseVerifier {
    /** The generator's Ed25519 public key (SPKI ...AyEA), raw 32 bytes. */
    val PUBLIC_KEY: ByteArray = Base64.getDecoder().decode("YAxQ4dYJfm46ofZc+DEZgRdDw3tZ94sUW5YdXvKfpDk=")

    val ALLOWED_HOURS = setOf(72L, 168L, 720L, 2400L)
    private val TOKEN = Regex("BD5-[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+")
    private val USER_NO = Regex("[A-Za-z0-9._-]{1,20}")

    /** Signature check: the engine's Ed25519 verifier by default; a JVM test passes its own. */
    var verify: (ByteArray, ByteArray, ByteArray) -> Boolean = { key, message, signature ->
        ConcatNative.verifyEd25519(key, message, signature)
    }

    private fun decode(text: String): ByteArray? = try {
        Base64.getUrlDecoder().decode(text)
    } catch (_: IllegalArgumentException) {
        null
    }

    /** The token inside pasted text - the generator's line, or a bare token. */
    fun find(text: String): String? = TOKEN.find(text.trim())?.value

    @Throws(TokenRejected::class)
    fun parse(input: String): License {
        val token = find(input) ?: throw TokenRejected(TokenProblem.FORMAT)
        val cut = token.lastIndexOf('.')
        val signed = token.substring(0, cut)
        val signature = decode(token.substring(cut + 1)) ?: throw TokenRejected(TokenProblem.FORMAT)
        if (signature.size != 64) throw TokenRejected(TokenProblem.SIGNATURE)
        if (!verify(PUBLIC_KEY, signed.toByteArray(Charsets.UTF_8), signature)) throw TokenRejected(TokenProblem.SIGNATURE)
        val payloadBytes = decode(signed.removePrefix("BD5-")) ?: throw TokenRejected(TokenProblem.FORMAT)
        val payload = try {
            JSONObject(payloadBytes.toString(Charsets.UTF_8))
        } catch (_: Exception) {
            throw TokenRejected(TokenProblem.FIELDS)
        }
        if (payload.optInt("v") != 2) throw TokenRejected(TokenProblem.FIELDS)
        val u = payload.optString("u")
        val n = payload.optString("n")
        val a = payload.optLong("a", -1)
        val h = payload.optLong("h", -1)
        val e = payload.optLong("e", -1)
        if (!USER_NO.matches(u) || n.isBlank() || n.length > 40 || '/' in n || '\n' in n || '\r' in n || a <= 0) {
            throw TokenRejected(TokenProblem.FIELDS)
        }
        if (h !in ALLOWED_HOURS) throw TokenRejected(TokenProblem.DURATION)
        if (e != a + h * 3600) throw TokenRejected(TokenProblem.EXPIRY_MISMATCH)
        return License(token, u, n, a, h, e, payload.optString("i"))
    }
}
