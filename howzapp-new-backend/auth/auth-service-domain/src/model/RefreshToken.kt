package com.techullurgy.howzapp.server.auth.domain.model

import com.techullurgy.howzapp.server.platform.domain.UserId
import java.time.Instant

/**
 * A stored refresh token (only its hash). Tokens of one sign-in form a [familyId]: each refresh uses up the
 * presented token and issues the next one in the same family. Presenting a used token again means it was copied, so
 * the whole family (the session) is revoked.
 */
data class RefreshToken(
    val tokenHash: String,
    val familyId: String,
    val userId: UserId,
    val issuedAt: Instant,
    val expiresAt: Instant,
    val usedAt: Instant? = null,
    val revoked: Boolean = false,
) {
    fun isExpired(now: Instant): Boolean = !now.isBefore(expiresAt)
}
