package com.techullurgy.howzapp.server.auth.domain.model

import java.time.Instant

/**
 * The one-time code sent to a phone. Only the code's hash is kept. A new request replaces the previous challenge.
 *
 * @property failedAttempts wrong codes entered so far; the challenge is dropped when it reaches the limit.
 */
data class SignInChallenge(
    val phone: PhoneNumber,
    val codeHash: String,
    val sentAt: Instant,
    val expiresAt: Instant,
    val failedAttempts: Int = 0,
) {
    fun isExpired(now: Instant): Boolean = !now.isBefore(expiresAt)
}
