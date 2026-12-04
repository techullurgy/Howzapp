package com.techullurgy.howzapp.server.conversation.data.r2dbc

import com.techullurgy.howzapp.server.conversation.domain.port.KnownUserRepository
import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.platform.r2dbc.string
import com.techullurgy.howzapp.server.platform.r2dbc.toDb
import kotlinx.coroutines.flow.toSet
import org.springframework.r2dbc.core.DatabaseClient
import org.springframework.r2dbc.core.await
import org.springframework.r2dbc.core.flow
import org.springframework.stereotype.Repository
import java.time.Instant

@Repository
class R2dbcKnownUserRepository(private val db: DatabaseClient) : KnownUserRepository {

    override suspend fun add(userId: UserId, at: Instant) {
        db.sql("INSERT INTO known_users (user_id, added_at) VALUES (:userId, :at) ON CONFLICT DO NOTHING")
            .bind("userId", userId.value).bind("at", at.toDb()).await()
    }

    override suspend fun existing(userIds: Collection<UserId>): Set<UserId> {
        if (userIds.isEmpty()) return emptySet()
        return db.sql("SELECT user_id FROM known_users WHERE user_id IN (:ids)")
            .bind("ids", userIds.map(UserId::value).distinct())
            .map { row -> UserId(row.string("user_id")) }
            .flow().toSet()
    }
}
