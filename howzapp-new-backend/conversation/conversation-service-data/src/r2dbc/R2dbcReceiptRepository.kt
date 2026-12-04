package com.techullurgy.howzapp.server.conversation.data.r2dbc

import com.techullurgy.howzapp.server.conversation.domain.model.ConversationId
import com.techullurgy.howzapp.server.conversation.domain.model.Message
import com.techullurgy.howzapp.server.conversation.domain.model.MessageId
import com.techullurgy.howzapp.server.conversation.domain.model.PendingAck
import com.techullurgy.howzapp.server.conversation.domain.model.Receipt
import com.techullurgy.howzapp.server.conversation.domain.port.ReceiptRepository
import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.platform.r2dbc.instantOrNull
import com.techullurgy.howzapp.server.platform.r2dbc.string
import com.techullurgy.howzapp.server.platform.r2dbc.toDb
import kotlinx.coroutines.flow.toList
import org.springframework.r2dbc.core.DatabaseClient
import org.springframework.r2dbc.core.await
import org.springframework.r2dbc.core.flow
import org.springframework.stereotype.Repository
import java.time.Instant

/**
 * One row per (message, recipient), created on first use; each timestamp is set once (COALESCE keeps the first).
 * Unread counts and pending acks scan the conversation's messages; see todo-backend.md for a watermark design.
 */
@Repository
class R2dbcReceiptRepository(private val db: DatabaseClient) : ReceiptRepository {

    override suspend fun markFetched(userId: UserId, messageIds: Collection<MessageId>, at: Instant) {
        if (messageIds.isEmpty()) return
        val ids = messageIds.map(MessageId::value).distinct()
        ensureRows(userId, ids)
        db.sql("UPDATE message_receipts SET fetched_at = COALESCE(fetched_at, :at) WHERE user_id = :userId AND message_id IN (:ids)")
            .bind("at", at.toDb()).bind("userId", userId.value).bind("ids", ids).await()
    }

    override suspend fun markDelivered(messageId: MessageId, userId: UserId, at: Instant) {
        ensureRows(userId, listOf(messageId.value))
        db.sql("UPDATE message_receipts SET delivered_at = COALESCE(delivered_at, :at) WHERE user_id = :userId AND message_id = :id")
            .bind("at", at.toDb()).bind("userId", userId.value).bind("id", messageId.value).await()
    }

    override suspend fun markRead(messageId: MessageId, userId: UserId, at: Instant) {
        ensureRows(userId, listOf(messageId.value))
        db.sql(
            """
            UPDATE message_receipts SET delivered_at = COALESCE(delivered_at, :at), read_at = COALESCE(read_at, :at)
            WHERE user_id = :userId AND message_id = :id
            """.trimIndent(),
        ).bind("at", at.toDb()).bind("userId", userId.value).bind("id", messageId.value).await()
    }

    private suspend fun ensureRows(userId: UserId, messageIds: List<String>) {
        db.sql(
            """
            INSERT INTO message_receipts (message_id, user_id, conversation_id)
            SELECT m.message_id, :userId, m.conversation_id FROM messages m
            WHERE m.message_id IN (:ids)
              AND NOT EXISTS (SELECT 1 FROM message_receipts r WHERE r.message_id = m.message_id AND r.user_id = :userId)
            ON CONFLICT DO NOTHING
            """.trimIndent(),
        ).bind("userId", userId.value).bind("ids", messageIds).await()
    }

    override suspend fun receiptsOf(messageIds: Collection<MessageId>): Map<MessageId, List<Receipt>> {
        if (messageIds.isEmpty()) return emptyMap()
        return db.sql("SELECT message_id, user_id, fetched_at, delivered_at, read_at FROM message_receipts WHERE message_id IN (:ids)")
            .bind("ids", messageIds.map(MessageId::value).distinct())
            .map { row ->
                Receipt(
                    messageId = MessageId(row.string("message_id")),
                    userId = UserId(row.string("user_id")),
                    fetchedAt = row.instantOrNull("fetched_at"),
                    deliveredAt = row.instantOrNull("delivered_at"),
                    readAt = row.instantOrNull("read_at"),
                )
            }
            .flow().toList()
            .groupBy(Receipt::messageId)
    }

    override suspend fun pendingFor(userId: UserId, conversationId: ConversationId, limit: Int): List<PendingAck> = db.sql(
        """
        SELECT m.message_id, r.delivered_at FROM messages m
        LEFT JOIN message_receipts r ON r.message_id = m.message_id AND r.user_id = :userId
        WHERE m.conversation_id = :conversationId AND m.sender_id <> :userId AND m.deleted = FALSE AND r.read_at IS NULL
        ORDER BY m.seq_no LIMIT :limit
        """.trimIndent(),
    )
        .bind("userId", userId.value).bind("conversationId", conversationId.value).bind("limit", limit)
        .map { row ->
            PendingAck(conversationId, MessageId(row.string("message_id")), deliveryNeeded = row.instantOrNull("delivered_at") == null, readNeeded = true)
        }
        .flow().toList()

    override suspend fun fetchedButUnacked(userId: UserId, limit: Int): List<Message> = db.sql(
        """
        SELECT ${R2dbcMessageRepository.COLUMNS.split(',').joinToString { "m." + it.trim() }}
        FROM message_receipts r JOIN messages m ON m.message_id = r.message_id
        WHERE r.user_id = :userId AND r.fetched_at IS NOT NULL AND r.delivered_at IS NULL AND r.read_at IS NULL
          AND m.deleted = FALSE AND m.sender_id <> :userId
        ORDER BY m.sent_at, m.seq_no LIMIT :limit
        """.trimIndent(),
    ).bind("userId", userId.value).bind("limit", limit).map(R2dbcMessageRepository::toMessage).flow().toList()

    override suspend fun unreadCounts(userId: UserId, conversationIds: Collection<ConversationId>): Map<ConversationId, Int> {
        if (conversationIds.isEmpty()) return emptyMap()
        return db.sql(
            """
            SELECT m.conversation_id, COUNT(*) AS unread FROM messages m
            LEFT JOIN message_receipts r ON r.message_id = m.message_id AND r.user_id = :userId
            WHERE m.conversation_id IN (:ids) AND m.sender_id <> :userId AND m.deleted = FALSE AND r.read_at IS NULL
            GROUP BY m.conversation_id
            """.trimIndent(),
        )
            .bind("userId", userId.value).bind("ids", conversationIds.map(ConversationId::value).distinct())
            .map { row -> ConversationId(row.string("conversation_id")) to checkNotNull(row.get("unread", java.lang.Long::class.java)).toInt() }
            .flow().toList().toMap()
    }
}
