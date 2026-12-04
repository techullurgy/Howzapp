package com.techullurgy.howzapp.server.auth.data.r2dbc

import com.techullurgy.howzapp.server.auth.domain.model.Account
import com.techullurgy.howzapp.server.auth.domain.model.PhoneNumber
import com.techullurgy.howzapp.server.auth.domain.port.AccountRepository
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
import org.springframework.stereotype.Repository

@Repository
class R2dbcAccountRepository(private val db: DatabaseClient) : AccountRepository {

    override suspend fun findByPhone(phone: PhoneNumber): Account? =
        db.sql("SELECT user_id, phone, created_at FROM accounts WHERE phone = :phone")
            .bind("phone", phone.e164)
            .map(::toAccount)
            .awaitOneOrNull()

    override suspend fun findById(userId: UserId): Account? =
        db.sql("SELECT user_id, phone, created_at FROM accounts WHERE user_id = :userId")
            .bind("userId", userId.value)
            .map(::toAccount)
            .awaitOneOrNull()

    /** ON CONFLICT DO NOTHING keeps a surrounding transaction usable when another sign-in created the account first. */
    override suspend fun create(account: Account): Account {
        db.sql("INSERT INTO accounts (user_id, phone, created_at) VALUES (:userId, :phone, :createdAt) ON CONFLICT DO NOTHING")
            .bind("userId", account.userId.value)
            .bind("phone", account.phone.e164)
            .bind("createdAt", account.createdAt.toDb())
            .await()
        return checkNotNull(findByPhone(account.phone)) { "Account for ${account.phone.masked()} vanished" }
    }

    private fun toAccount(row: Readable) = Account(
        userId = UserId(row.string("user_id")),
        phone = PhoneNumber.of(row.string("phone")),
        createdAt = row.instant("created_at"),
    )
}
