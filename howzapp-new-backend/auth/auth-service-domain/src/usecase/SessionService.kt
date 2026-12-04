package com.techullurgy.howzapp.server.auth.domain.usecase

import com.techullurgy.howzapp.server.auth.domain.InvalidRefreshToken
import com.techullurgy.howzapp.server.auth.domain.model.Session
import com.techullurgy.howzapp.server.auth.domain.port.AccountRepository
import com.techullurgy.howzapp.server.auth.domain.port.RefreshTokenRepository
import com.techullurgy.howzapp.server.platform.domain.Clock
import com.techullurgy.howzapp.server.platform.domain.DomainException
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

private val log = LoggerFactory.getLogger(SessionService::class.java)

/** Keeps sessions alive (refresh with rotation) and ends them (logout). */
@Service
class SessionService(
    private val refreshTokens: RefreshTokenRepository,
    private val accounts: AccountRepository,
    private val sessions: SessionIssuer,
    private val clock: Clock,
) {

    /**
     * Uses up [refreshToken] and issues the next pair. An unknown, expired or revoked token is rejected; a token that
     * was already used is treated as stolen and its whole session is revoked. A token of a removed account is rejected.
     */
    // The revocation on reuse must stick although the call then fails, so domain errors don't roll back.
    @Transactional(noRollbackFor = [DomainException::class])
    suspend fun refresh(refreshToken: String): Session {
        val now = clock.now()
        val stored = refreshTokens.findByHash(sha256(refreshToken)) ?: throw InvalidRefreshToken()
        if (stored.revoked || stored.isExpired(now)) throw InvalidRefreshToken()
        if (stored.usedAt != null || !refreshTokens.markUsed(stored.tokenHash, now)) {
            log.warn("Refresh token reused; revoking session family {}", stored.familyId)
            refreshTokens.revokeFamily(stored.familyId)
            throw InvalidRefreshToken()
        }
        val account = accounts.findById(stored.userId) ?: throw InvalidRefreshToken()
        return sessions.issue(account, stored.familyId, now)
    }

    /** Ends the session the token belongs to. Unknown tokens are ignored (logout is best-effort for the client). */
    @Transactional
    suspend fun logout(refreshToken: String) {
        refreshTokens.findByHash(sha256(refreshToken))?.let { refreshTokens.revokeFamily(it.familyId) }
    }
}
