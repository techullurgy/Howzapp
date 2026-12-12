package com.techullurgy.howzapp.server.auth.domain.port

import com.techullurgy.howzapp.server.auth.domain.model.RefreshToken
import java.time.Instant

interface RefreshTokenRepository {
    suspend fun insert(token: RefreshToken)

    suspend fun findByHash(tokenHash: String): RefreshToken?

    /**
     * Uses up the token if it is still unused and not revoked. Returns false if it was not (a concurrent or repeated
     * use), so exactly one caller can rotate a token.
     */
    suspend fun markUsed(tokenHash: String, at: Instant): Boolean

    suspend fun revokeFamily(familyId: String)
}
