package com.techullurgy.howzapp.server.conversation.data.r2dbc

import com.techullurgy.howzapp.server.conversation.domain.model.Conversation
import com.techullurgy.howzapp.server.conversation.domain.model.ConversationId
import com.techullurgy.howzapp.server.conversation.domain.model.ConversationType
import com.techullurgy.howzapp.server.conversation.domain.model.Participant
import com.techullurgy.howzapp.server.conversation.domain.port.ConversationRepository
import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.platform.r2dbc.bindNullable
import com.techullurgy.howzapp.server.platform.r2dbc.boolean
import com.techullurgy.howzapp.server.platform.r2dbc.instant
import com.techullurgy.howzapp.server.platform.r2dbc.string
import com.techullurgy.howzapp.server.platform.r2dbc.stringOrNull
import com.techullurgy.howzapp.server.platform.r2dbc.toDb
import io.r2dbc.spi.Readable
import kotlinx.coroutines.flow.toList
import org.springframework.r2dbc.core.DatabaseClient
import org.springframework.r2dbc.core.await
import org.springframework.r2dbc.core.awaitOne
import org.springframework.r2dbc.core.awaitOneOrNull
import org.springframework.r2dbc.core.awaitRowsUpdated
import org.springframework.r2dbc.core.flow
import org.springframework.stereotype.Repository

@Repository
class R2dbcConversationRepository(private val db: DatabaseClient) : ConversationRepository {

    override suspend fun findById(id: ConversationId): Conversation? =
        db.sql("$SELECT WHERE conversation_id = :id").bind("id", id.value).map(::toRow).awaitOneOrNull()?.let { withParticipants(listOf(it)).single() }

    override suspend fun findDirect(directKey: String): Conversation? =
        db.sql("$SELECT WHERE direct_key = :key").bind("key", directKey).map(::toRow).awaitOneOrNull()?.let { withParticipants(listOf(it)).single() }

    override suspend fun create(conversation: Conversation, directKey: String?): Boolean {
        val inserted = db.sql(
            """
            INSERT INTO conversations (conversation_id, type, title, avatar_url, created_by, created_at, last_seq_no, direct_key)
            VALUES (:id, :type, :title, :avatarUrl, :createdBy, :createdAt, :lastSeqNo, :directKey)
            ON CONFLICT DO NOTHING
            """.trimIndent(),
        )
            .bind("id", conversation.id.value)
            .bind("type", conversation.type.name)
            .bindNullable("title", conversation.title)
            .bindNullable("avatarUrl", conversation.avatarUrl)
            .bind("createdBy", conversation.createdBy.value)
            .bind("createdAt", conversation.createdAt.toDb())
            .bind("lastSeqNo", conversation.lastSeqNo)
            .bindNullable("directKey", directKey)
            .fetch().awaitRowsUpdated() == 1L
        if (inserted) conversation.participants.forEach { addParticipant(conversation.id, it) }
        return inserted
    }

    override suspend fun conversationsOf(userId: UserId): List<Conversation> = withParticipants(
        db.sql(
            """
            SELECT c.conversation_id, c.type, c.title, c.avatar_url, c.created_by, c.created_at, c.last_seq_no
            FROM conversations c JOIN participants p ON p.conversation_id = c.conversation_id
            WHERE p.user_id = :userId ORDER BY c.created_at, c.conversation_id
            """.trimIndent(),
        ).bind("userId", userId.value).map(::toRow).flow().toList(),
    )

    override suspend fun updateGroup(id: ConversationId, title: String?, avatarUrl: String?) {
        db.sql("UPDATE conversations SET title = :title, avatar_url = :avatarUrl WHERE conversation_id = :id")
            .bind("id", id.value).bindNullable("title", title).bindNullable("avatarUrl", avatarUrl).await()
    }

    override suspend fun addParticipant(id: ConversationId, participant: Participant): Boolean =
        db.sql("INSERT INTO participants (conversation_id, user_id, is_admin, joined_at) VALUES (:id, :userId, :admin, :joinedAt) ON CONFLICT DO NOTHING")
            .bind("id", id.value)
            .bind("userId", participant.userId.value)
            .bind("admin", participant.admin)
            .bind("joinedAt", participant.joinedAt.toDb())
            .fetch().awaitRowsUpdated() == 1L

    override suspend fun removeParticipant(id: ConversationId, userId: UserId): Boolean =
        db.sql("DELETE FROM participants WHERE conversation_id = :id AND user_id = :userId")
            .bind("id", id.value).bind("userId", userId.value).fetch().awaitRowsUpdated() == 1L

    override suspend fun setAdmin(id: ConversationId, userId: UserId, admin: Boolean): Boolean =
        db.sql("UPDATE participants SET is_admin = :admin WHERE conversation_id = :id AND user_id = :userId AND is_admin <> :admin")
            .bind("id", id.value).bind("userId", userId.value).bind("admin", admin).fetch().awaitRowsUpdated() == 1L

    /** The UPDATE takes the row lock (held until commit); the SELECT then reads this transaction's own value. */
    override suspend fun nextSeqNo(id: ConversationId): Long {
        db.sql("UPDATE conversations SET last_seq_no = last_seq_no + 1 WHERE conversation_id = :id").bind("id", id.value).await()
        return db.sql("SELECT last_seq_no FROM conversations WHERE conversation_id = :id")
            .bind("id", id.value).map { row -> checkNotNull(row.get("last_seq_no", java.lang.Long::class.java)).toLong() }.awaitOne()
    }

    private data class Row(
        val id: ConversationId,
        val type: ConversationType,
        val title: String?,
        val avatarUrl: String?,
        val createdBy: UserId,
        val createdAt: java.time.Instant,
        val lastSeqNo: Long,
    )

    private fun toRow(row: Readable) = Row(
        id = ConversationId(row.string("conversation_id")),
        type = ConversationType.valueOf(row.string("type")),
        title = row.stringOrNull("title"),
        avatarUrl = row.stringOrNull("avatar_url"),
        createdBy = UserId(row.string("created_by")),
        createdAt = row.instant("created_at"),
        lastSeqNo = checkNotNull(row.get("last_seq_no", java.lang.Long::class.java)).toLong(),
    )

    private suspend fun withParticipants(rows: List<Row>): List<Conversation> {
        if (rows.isEmpty()) return emptyList()
        val participants = db.sql(
            "SELECT conversation_id, user_id, is_admin, joined_at FROM participants WHERE conversation_id IN (:ids) ORDER BY joined_at, user_id",
        )
            .bind("ids", rows.map { it.id.value })
            .map { row -> row.string("conversation_id") to Participant(UserId(row.string("user_id")), row.boolean("is_admin"), row.instant("joined_at")) }
            .flow().toList()
            .groupBy({ it.first }, { it.second })
        return rows.map { r ->
            Conversation(r.id, r.type, r.title, r.avatarUrl, r.createdBy, r.createdAt, r.lastSeqNo, participants[r.id.value].orEmpty())
        }
    }

    private companion object {
        const val SELECT = "SELECT conversation_id, type, title, avatar_url, created_by, created_at, last_seq_no FROM conversations"
    }
}
