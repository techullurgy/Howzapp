package com.techullurgy.howzapp.server.auth.data.r2dbc

import com.techullurgy.howzapp.server.auth.domain.model.RefreshToken
import com.techullurgy.howzapp.server.auth.domain.port.RefreshTokenRepository
import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.platform.r2dbc.instant
import com.techullurgy.howzapp.server.platform.r2dbc.instantOrNull
import com.techullurgy.howzapp.server.platform.r2dbc.int
import com.techullurgy.howzapp.server.platform.r2dbc.boolean
import com.techullurgy.howzapp.server.platform.r2dbc.bindNullable
import com.techullurgy.howzapp.server.platform.r2dbc.string
import com.techullurgy.howzapp.server.platform.r2dbc.toDb
import io.r2dbc.spi.Readable
import org.springframework.r2dbc.core.DatabaseClient
import org.springframework.r2dbc.core.await
import org.springframework.r2dbc.core.awaitOneOrNull
import org.springframework.r2dbc.core.awaitRowsUpdated
import org.springframework.stereotype.Repository
import java.time.Instant

@Repository
class R2dbcRefreshTokenRepository(private val db: DatabaseClient) : RefreshTokenRepository {

    override suspend fun insert(token: RefreshToken) {
        db.sql(
            """
            INSERT INTO refresh_tokens (token_hash, family_id, user_id, issued_at, expires_at, used_at, revoked)
            VALUES (:tokenHash, :familyId, :userId, :issuedAt, :expiresAt, :usedAt, :revoked)
            """.trimIndent(),
        )
            .bind("tokenHash", token.tokenHash)
            .bind("familyId", token.familyId)
            .bind("userId", token.userId.value)
            .bind("issuedAt", token.issuedAt.toDb())
            .bind("expiresAt", token.expiresAt.toDb())
            .bindNullable("usedAt", token.usedAt?.toDb())
            .bind("revoked", token.revoked)
            .await()
    }

    override suspend fun findByHash(tokenHash: String): RefreshToken? = db.sql(
        "SELECT token_hash, family_id, user_id, issued_at, expires_at, used_at, revoked FROM refresh_tokens WHERE token_hash = :tokenHash",
    ).bind("tokenHash", tokenHash).map(::toToken).awaitOneOrNull()

    override suspend fun markUsed(tokenHash: String, at: Instant): Boolean = db.sql(
        "UPDATE refresh_tokens SET used_at = :at WHERE token_hash = :tokenHash AND used_at IS NULL AND revoked = FALSE",
    ).bind("at", at.toDb()).bind("tokenHash", tokenHash).fetch().awaitRowsUpdated() == 1L

    override suspend fun revokeFamily(familyId: String) {
        db.sql("UPDATE refresh_tokens SET revoked = TRUE WHERE family_id = :familyId").bind("familyId", familyId).await()
    }

    private fun toToken(row: Readable) = RefreshToken(
        tokenHash = row.string("token_hash"),
        familyId = row.string("family_id"),
        userId = UserId(row.string("user_id")),
        issuedAt = row.instant("issued_at"),
        expiresAt = row.instant("expires_at"),
        usedAt = row.instantOrNull("used_at"),
        revoked = row.boolean("revoked"),
    )
}
