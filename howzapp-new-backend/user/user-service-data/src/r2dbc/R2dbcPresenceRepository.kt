package com.techullurgy.howzapp.server.user.data.r2dbc

import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.platform.r2dbc.bindNullable
import com.techullurgy.howzapp.server.platform.r2dbc.boolean
import com.techullurgy.howzapp.server.platform.r2dbc.instant
import com.techullurgy.howzapp.server.platform.r2dbc.instantOrNull
import com.techullurgy.howzapp.server.platform.r2dbc.string
import com.techullurgy.howzapp.server.platform.r2dbc.toDb
import com.techullurgy.howzapp.server.user.domain.model.Presence
import com.techullurgy.howzapp.server.user.domain.port.PresenceRepository
import kotlinx.coroutines.flow.toList
import org.springframework.r2dbc.core.DatabaseClient
import org.springframework.r2dbc.core.awaitRowsUpdated
import org.springframework.r2dbc.core.flow
import org.springframework.stereotype.Repository

@Repository
class R2dbcPresenceRepository(private val db: DatabaseClient) : PresenceRepository {

    override suspend fun findByIds(userIds: Collection<UserId>): List<Presence> {
        if (userIds.isEmpty()) return emptyList()
        return db.sql("SELECT user_id, online, last_seen, updated_at FROM presence WHERE user_id IN (:userIds)")
            .bind("userIds", userIds.map(UserId::value).distinct())
            .map { row ->
                Presence(
                    userId = UserId(row.string("user_id")),
                    online = row.boolean("online"),
                    lastSeen = row.instantOrNull("last_seen"),
                    updatedAt = row.instant("updated_at"),
                )
            }
            .flow().toList()
    }

    /**
     * A conditional update first (the common case: the row exists), then an insert for a user seen for the first time.
     * If two first events race, ON CONFLICT drops the loser, which is the same outcome as arriving late.
     */
    override suspend fun saveIfNewer(presence: Presence): Boolean {
        val updated = db.sql(
            """
            UPDATE presence SET online = :online, last_seen = :lastSeen, updated_at = :updatedAt
            WHERE user_id = :userId AND updated_at < :updatedAt
            """.trimIndent(),
        ).bindPresence(presence).fetch().awaitRowsUpdated()
        if (updated == 1L) return true
        return db.sql(
            """
            INSERT INTO presence (user_id, online, last_seen, updated_at) VALUES (:userId, :online, :lastSeen, :updatedAt)
            ON CONFLICT DO NOTHING
            """.trimIndent(),
        ).bindPresence(presence).fetch().awaitRowsUpdated() == 1L
    }

    private fun DatabaseClient.GenericExecuteSpec.bindPresence(presence: Presence) = this
        .bind("userId", presence.userId.value)
        .bind("online", presence.online)
        .bindNullable("lastSeen", presence.lastSeen?.toDb())
        .bind("updatedAt", presence.updatedAt.toDb())
}
