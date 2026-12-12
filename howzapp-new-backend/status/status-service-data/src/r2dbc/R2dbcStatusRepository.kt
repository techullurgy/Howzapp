package com.techullurgy.howzapp.server.status.data.r2dbc

import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.platform.r2dbc.instant
import com.techullurgy.howzapp.server.platform.r2dbc.string
import com.techullurgy.howzapp.server.platform.r2dbc.toDb
import com.techullurgy.howzapp.server.status.domain.model.Status
import com.techullurgy.howzapp.server.status.domain.model.StatusId
import com.techullurgy.howzapp.server.status.domain.port.StatusRepository
import io.r2dbc.spi.Readable
import kotlinx.coroutines.flow.toList
import org.springframework.r2dbc.core.DatabaseClient
import org.springframework.r2dbc.core.await
import org.springframework.r2dbc.core.awaitOneOrNull
import org.springframework.r2dbc.core.awaitRowsUpdated
import org.springframework.r2dbc.core.flow
import org.springframework.stereotype.Repository
import java.time.Instant

@Repository
class R2dbcStatusRepository(private val db: DatabaseClient) : StatusRepository {

    /** `ON CONFLICT DO NOTHING` (no target, so it works on H2 too): a duplicate batch inserts no row. */
    override suspend fun insert(status: Status): Boolean =
        db.sql(
            """
            INSERT INTO statuses (status_id, owner_id, content_kind, content, created_at, expires_at, local_batch_id)
            VALUES (:id, :owner, :kind, :content, :createdAt, :expiresAt, :batch)
            ON CONFLICT DO NOTHING
            """.trimIndent(),
        )
            .bind("id", status.id.value).bind("owner", status.owner.value)
            .bind("kind", status.content.kind()).bind("content", status.content.encode())
            .bind("createdAt", status.createdAt.toDb()).bind("expiresAt", status.expiresAt.toDb())
            .bind("batch", status.localBatchId)
            .fetch().awaitRowsUpdated() == 1L

    override suspend fun findById(id: StatusId): Status? =
        db.sql("$SELECT WHERE status_id = :id").bind("id", id.value).map(::toStatus).awaitOneOrNull()

    override suspend fun findByBatch(owner: UserId, localBatchId: String): Status? =
        db.sql("$SELECT WHERE owner_id = :owner AND local_batch_id = :batch")
            .bind("owner", owner.value).bind("batch", localBatchId).map(::toStatus).awaitOneOrNull()

    override suspend fun feed(owners: Set<UserId>, since: Instant, now: Instant, limit: Int): List<Status> {
        if (owners.isEmpty()) return emptyList()
        return db.sql(
            "$SELECT WHERE owner_id IN (:owners) AND created_at > :since AND expires_at > :now ORDER BY created_at, status_id LIMIT :limit",
        )
            .bind("owners", owners.map(UserId::value)).bind("since", since.toDb()).bind("now", now.toDb()).bind("limit", limit)
            .map(::toStatus).flow().toList()
    }

    override suspend fun delete(id: StatusId) {
        db.sql("DELETE FROM statuses WHERE status_id = :id").bind("id", id.value).await()
    }

    override suspend fun deleteExpiredBefore(cutoff: Instant, limit: Int): Int =
        db.sql(
            """
            DELETE FROM statuses WHERE status_id IN (
                SELECT status_id FROM statuses WHERE expires_at < :cutoff ORDER BY expires_at LIMIT :limit
            )
            """.trimIndent(),
        )
            .bind("cutoff", cutoff.toDb()).bind("limit", limit).fetch().awaitRowsUpdated().toInt()

    private companion object {
        const val SELECT = "SELECT status_id, owner_id, content, created_at, expires_at, local_batch_id FROM statuses"

        fun toStatus(row: Readable) = Status(
            id = StatusId(row.string("status_id")),
            owner = UserId(row.string("owner_id")),
            content = decodeStatusContent(row.string("content")),
            createdAt = row.instant("created_at"),
            expiresAt = row.instant("expires_at"),
            localBatchId = row.string("local_batch_id"),
        )
    }
}
