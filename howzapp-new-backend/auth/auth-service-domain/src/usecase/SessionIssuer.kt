package com.techullurgy.howzapp.server.auth.domain.usecase

import com.techullurgy.howzapp.server.auth.domain.model.Account
import com.techullurgy.howzapp.server.auth.domain.model.AuthPolicy
import com.techullurgy.howzapp.server.auth.domain.model.RefreshToken
import com.techullurgy.howzapp.server.auth.domain.model.Session
import com.techullurgy.howzapp.server.auth.domain.port.AccessTokenIssuer
import com.techullurgy.howzapp.server.auth.domain.port.RefreshTokenRepository
import com.techullurgy.howzapp.server.auth.domain.port.SecretGenerator
import java.time.Instant
import org.springframework.stereotype.Service

/** Issues an access token and the next refresh token of a session family. */
@Service
class SessionIssuer(
    private val refreshTokens: RefreshTokenRepository,
    private val accessTokens: AccessTokenIssuer,
    private val secrets: SecretGenerator,
    private val policy: AuthPolicy,
) {
    suspend fun issue(account: Account, familyId: String, now: Instant, isNewUser: Boolean = false): Session {
        val refreshToken = secrets.token()
        refreshTokens.insert(
            RefreshToken(
                tokenHash = sha256(refreshToken),
                familyId = familyId,
                userId = account.userId,
                issuedAt = now,
                expiresAt = now + policy.refreshTokenTtl,
            ),
        )
        val accessToken = accessTokens.issue(account, issuedAt = now, expiresAt = now + policy.accessTokenTtl)
        return Session(account.userId, accessToken, refreshToken, isNewUser)
    }
}
