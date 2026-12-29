// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 Jareer Abdullah

package app.bdstudios.editor.token

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Where a license is, in time. */
enum class Phase { NONE, NOT_STARTED, ACTIVE, WARNING, EXPIRED }

data class LicenseStatus(
    val license: License?,
    val phase: Phase,
    /** The time the app counts from, epoch seconds; never earlier than the newest time it has seen. */
    val now: Long,
) {
    val locked get() = phase == Phase.NONE || phase == Phase.EXPIRED
    val remaining get() = license?.let { (it.expiresAt - now).coerceAtLeast(0) } ?: 0
}

/** Why a token could not be used. */
sealed interface ActivateResult {
    data class Ok(val license: License, val renewed: Boolean) : ActivateResult
    data class Refused(val reason: Reason) : ActivateResult

    enum class Reason { BAD_FORMAT, BAD_SIGNATURE, BAD_FIELDS, BAD_DURATION, OTHER_USER, NOT_LONGER }
}

/**
 * The app's license, its rules and its clock.
 *
 * - One user per install: a token for another number is refused while a
 *   token is running.
 * - Tokens do not stack: a renewal replaces the current token and the app
 *   counts to the new token's own expiry; it must end later than the
 *   current one.
 * - When the clock is set back, the app keeps counting from the newest
 *   time it has seen ([TokenStore.lastSeen]).
 * - Expired, or never signed in, the app is locked.
 */
class LicenseManager private constructor(context: Context) {
    val store = TokenStore(context)
    private val app = context.applicationContext
    private val _status = MutableStateFlow(compute())
    val status: StateFlow<LicenseStatus> = _status

    private fun compute(): LicenseStatus {
        val license = store.current
        val now = maxOf(System.currentTimeMillis() / 1000, store.lastSeen)
        store.lastSeen = now
        if (license == null) return LicenseStatus(null, Phase.NONE, now)
        val phase = when {
            now >= license.expiresAt -> Phase.EXPIRED
            now < license.activeAt -> Phase.NOT_STARTED
            license.expiresAt - now <= WARNING_SECONDS -> Phase.WARNING
            else -> Phase.ACTIVE
        }
        return LicenseStatus(license, phase, now)
    }

    /** Called from the app's ticker every second while it is open, and on start. */
    fun tick() {
        _status.value = compute()
        TokenNotifications.schedule(app, store.current)
    }

    fun activate(input: String): ActivateResult {
        val license = try {
            LicenseVerifier.parse(input)
        } catch (e: TokenRejected) {
            return ActivateResult.Refused(
                when (e.problem) {
                    TokenProblem.FORMAT -> ActivateResult.Reason.BAD_FORMAT
                    TokenProblem.SIGNATURE -> ActivateResult.Reason.BAD_SIGNATURE
                    TokenProblem.DURATION, TokenProblem.EXPIRY_MISMATCH -> ActivateResult.Reason.BAD_DURATION
                    TokenProblem.FIELDS -> ActivateResult.Reason.BAD_FIELDS
                },
            )
        }
        val now = maxOf(System.currentTimeMillis() / 1000, store.lastSeen)
        if (license.expiresAt <= now) return ActivateResult.Refused(ActivateResult.Reason.BAD_DURATION)
        val current = store.current
        val currentRunning = current != null && now < current.expiresAt
        if (currentRunning && current!!.userNo != license.userNo) return ActivateResult.Refused(ActivateResult.Reason.OTHER_USER)
        val renewed = currentRunning && current!!.id != license.id
        if (renewed && license.expiresAt <= current!!.expiresAt) return ActivateResult.Refused(ActivateResult.Reason.NOT_LONGER)
        store.current = license
        store.addHistory(TokenRecord(license, now, if (renewed) current else null))
        _status.value = compute()
        TokenNotifications.schedule(app, license)
        return ActivateResult.Ok(license, renewed)
    }

    fun signOut() {
        store.current = null
        TokenNotifications.cancel(app)
        _status.value = compute()
    }

    companion object {
        /** The "token runs out in a day, buy a new one" window. */
        const val WARNING_SECONDS = 24 * 3600L

        @Volatile
        private var instance: LicenseManager? = null

        fun get(context: Context): LicenseManager =
            instance ?: synchronized(this) {
                instance ?: LicenseManager(context.applicationContext).also { instance = it }
            }
    }
}
