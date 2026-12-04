package com.techullurgy.howzapp.server.auth.data.r2dbc

import com.techullurgy.howzapp.server.auth.domain.model.PhoneNumber
import com.techullurgy.howzapp.server.auth.domain.model.SignInChallenge
import com.techullurgy.howzapp.server.auth.domain.port.SignInChallengeRepository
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

@Repository
class R2dbcSignInChallengeRepository(private val db: DatabaseClient) : SignInChallengeRepository {

    override suspend fun find(phone: PhoneNumber): SignInChallenge? =
        db.sql("SELECT phone, code_hash, sent_at, expires_at, failed_attempts FROM sign_in_challenges WHERE phone = :phone")
            .bind("phone", phone.e164)
            .map(::toChallenge)
            .awaitOneOrNull()

    /** Update, else insert; a concurrent insert of the same phone makes the insert a no-op, so update again. */
    override suspend fun save(challenge: SignInChallenge) {
        if (update(challenge) > 0) return
        val inserted = db.sql(
            """
            INSERT INTO sign_in_challenges (phone, code_hash, sent_at, expires_at, failed_attempts)
            VALUES (:phone, :codeHash, :sentAt, :expiresAt, :failedAttempts)
            ON CONFLICT DO NOTHING
            """.trimIndent(),
        ).bindChallenge(challenge).fetch().awaitRowsUpdated()
        if (inserted == 0L) update(challenge)
    }

    override suspend fun recordFailedAttempt(phone: PhoneNumber): Int {
        db.sql("UPDATE sign_in_challenges SET failed_attempts = failed_attempts + 1 WHERE phone = :phone")
            .bind("phone", phone.e164)
            .await()
        return find(phone)?.failedAttempts ?: 0
    }

    override suspend fun delete(phone: PhoneNumber) {
        db.sql("DELETE FROM sign_in_challenges WHERE phone = :phone").bind("phone", phone.e164).await()
    }

    private suspend fun update(challenge: SignInChallenge): Long = db.sql(
        """
        UPDATE sign_in_challenges
        SET code_hash = :codeHash, sent_at = :sentAt, expires_at = :expiresAt, failed_attempts = :failedAttempts
        WHERE phone = :phone
        """.trimIndent(),
    ).bindChallenge(challenge).fetch().awaitRowsUpdated()

    private fun DatabaseClient.GenericExecuteSpec.bindChallenge(challenge: SignInChallenge) =
        bind("phone", challenge.phone.e164)
            .bind("codeHash", challenge.codeHash)
            .bind("sentAt", challenge.sentAt.toDb())
            .bind("expiresAt", challenge.expiresAt.toDb())
            .bind("failedAttempts", challenge.failedAttempts)

    private fun toChallenge(row: Readable) = SignInChallenge(
        phone = PhoneNumber.of(row.string("phone")),
        codeHash = row.string("code_hash"),
        sentAt = row.instant("sent_at"),
        expiresAt = row.instant("expires_at"),
        failedAttempts = row.int("failed_attempts"),
    )
}
