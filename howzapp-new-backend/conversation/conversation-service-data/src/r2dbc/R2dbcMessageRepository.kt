package com.techullurgy.howzapp.server.conversation.data.r2dbc

import com.techullurgy.howzapp.server.conversation.domain.model.ConversationId
import com.techullurgy.howzapp.server.conversation.domain.model.Message
import com.techullurgy.howzapp.server.conversation.domain.model.MessageId
import com.techullurgy.howzapp.server.conversation.domain.model.Reaction
import com.techullurgy.howzapp.server.conversation.domain.port.MessageRepository
import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.platform.r2dbc.bindNullable
import com.techullurgy.howzapp.server.platform.r2dbc.boolean
import com.techullurgy.howzapp.server.platform.r2dbc.instant
import com.techullurgy.howzapp.server.platform.r2dbc.string
import com.techullurgy.howzapp.server.platform.r2dbc.stringOrNull
import com.techullurgy.howzapp.server.platform.r2dbc.toDb
import io.r2dbc.spi.Readable
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.flow.toSet
import org.springframework.r2dbc.core.DatabaseClient
import org.springframework.r2dbc.core.await
import org.springframework.r2dbc.core.awaitOneOrNull
import org.springframework.r2dbc.core.awaitRowsUpdated
import org.springframework.r2dbc.core.flow
import org.springframework.stereotype.Repository

@Repository
class R2dbcMessageRepository(private val db: DatabaseClient) : MessageRepository {

    /** ON CONFLICT DO NOTHING without a target: the only expected clash is the sender's (conversation, batch) key. */
    override suspend fun insert(message: Message): Boolean = db.sql(
        """
        INSERT INTO messages (message_id, conversation_id, seq_no, sender_id, content_kind, content, sent_at, reply_to,
                              forwarded, edited, deleted, local_batch_id)
        VALUES (:id, :conversationId, :seqNo, :senderId, :kind, :content, :sentAt, :replyTo,
                :forwarded, :edited, :deleted, :localBatchId)
        ON CONFLICT DO NOTHING
        """.trimIndent(),
    )
        .bind("id", message.id.value)
        .bind("conversationId", message.conversationId.value)
        .bind("seqNo", message.seqNo)
        .bind("senderId", message.senderId.value)
        .bind("kind", message.content.kind())
        .bind("content", message.content.encode())
        .bind("sentAt", message.timestamp.toDb())
        .bindNullable("replyTo", message.replyTo?.value)
        .bind("forwarded", message.forwarded)
        .bind("edited", message.edited)
        .bind("deleted", message.deleted)
        .bindNullable("localBatchId", message.localBatchId)
        .fetch().awaitRowsUpdated() == 1L

    override suspend fun findById(conversationId: ConversationId, id: MessageId, forUpdate: Boolean): Message? =
        db.sql("$SELECT WHERE conversation_id = :conversationId AND message_id = :id${if (forUpdate) " FOR UPDATE" else ""}")
            .bind("conversationId", conversationId.value).bind("id", id.value).map(::toMessage).awaitOneOrNull()

    override suspend fun findByBatch(conversationId: ConversationId, senderId: UserId, localBatchId: String): Message? =
        db.sql("$SELECT WHERE conversation_id = :conversationId AND sender_id = :senderId AND local_batch_id = :batch")
            .bind("conversationId", conversationId.value).bind("senderId", senderId.value).bind("batch", localBatchId)
            .map(::toMessage).awaitOneOrNull()

    override suspend fun after(conversationId: ConversationId, lastSeqNo: Long, limit: Int): List<Message> =
        db.sql("$SELECT WHERE conversation_id = :conversationId AND seq_no > :seqNo ORDER BY seq_no LIMIT :limit")
            .bind("conversationId", conversationId.value).bind("seqNo", lastSeqNo).bind("limit", limit)
            .map(::toMessage).flow().toList()

    override suspend fun before(conversationId: ConversationId, keySeqNo: Long, limit: Int): List<Message> =
        db.sql("$SELECT WHERE conversation_id = :conversationId AND seq_no < :seqNo ORDER BY seq_no DESC LIMIT :limit")
            .bind("conversationId", conversationId.value).bind("seqNo", keySeqNo).bind("limit", limit)
            .map(::toMessage).flow().toList()

    override suspend fun update(message: Message) {
        db.sql("UPDATE messages SET content_kind = :kind, content = :content, edited = :edited, deleted = :deleted WHERE message_id = :id")
            .bind("id", message.id.value)
            .bind("kind", message.content.kind())
            .bind("content", message.content.encode())
            .bind("edited", message.edited)
            .bind("deleted", message.deleted)
            .await()
    }

    /** Update first, insert when the user had none (a portable upsert). */
    override suspend fun setReaction(messageId: MessageId, reaction: Reaction) {
        val updated = db.sql("UPDATE message_reactions SET emoji = :emoji, reacted_at = :at WHERE message_id = :id AND user_id = :userId")
            .bindReaction(messageId, reaction).fetch().awaitRowsUpdated()
        if (updated == 0L) {
            db.sql("INSERT INTO message_reactions (message_id, user_id, emoji, reacted_at) VALUES (:id, :userId, :emoji, :at) ON CONFLICT DO NOTHING")
                .bindReaction(messageId, reaction).await()
        }
    }

    private fun DatabaseClient.GenericExecuteSpec.bindReaction(messageId: MessageId, reaction: Reaction) = this
        .bind("id", messageId.value).bind("userId", reaction.userId.value).bind("emoji", reaction.emoji).bind("at", reaction.at.toDb())

    override suspend fun removeReaction(messageId: MessageId, userId: UserId): Boolean =
        db.sql("DELETE FROM message_reactions WHERE message_id = :id AND user_id = :userId")
            .bind("id", messageId.value).bind("userId", userId.value).fetch().awaitRowsUpdated() == 1L

    override suspend fun clearReactions(messageId: MessageId) {
        db.sql("DELETE FROM message_reactions WHERE message_id = :id").bind("id", messageId.value).await()
    }

    override suspend fun reactionsOf(messageIds: Collection<MessageId>): Map<MessageId, List<Reaction>> {
        if (messageIds.isEmpty()) return emptyMap()
        return db.sql("SELECT message_id, user_id, emoji, reacted_at FROM message_reactions WHERE message_id IN (:ids) ORDER BY reacted_at, user_id")
            .bind("ids", messageIds.map(MessageId::value).distinct())
            .map { row -> MessageId(row.string("message_id")) to Reaction(UserId(row.string("user_id")), row.string("emoji"), row.instant("reacted_at")) }
            .flow().toList()
            .groupBy({ it.first }, { it.second })
    }

    override suspend fun setStar(messageId: MessageId, userId: UserId, starred: Boolean): Boolean {
        val sql = if (starred) {
            "INSERT INTO message_stars (message_id, user_id) VALUES (:id, :userId) ON CONFLICT DO NOTHING"
        } else {
            "DELETE FROM message_stars WHERE message_id = :id AND user_id = :userId"
        }
        return db.sql(sql).bind("id", messageId.value).bind("userId", userId.value).fetch().awaitRowsUpdated() == 1L
    }

    override suspend fun starredAmong(userId: UserId, messageIds: Collection<MessageId>): Set<MessageId> {
        if (messageIds.isEmpty()) return emptySet()
        return db.sql("SELECT message_id FROM message_stars WHERE user_id = :userId AND message_id IN (:ids)")
            .bind("userId", userId.value).bind("ids", messageIds.map(MessageId::value).distinct())
            .map { row -> MessageId(row.string("message_id")) }
            .flow().toSet()
    }

    override suspend fun hide(messageId: MessageId, userId: UserId): Boolean =
        db.sql("INSERT INTO message_hidden (message_id, user_id) VALUES (:id, :userId) ON CONFLICT DO NOTHING")
            .bind("id", messageId.value).bind("userId", userId.value).fetch().awaitRowsUpdated() == 1L

    override suspend fun hiddenAmong(userId: UserId, messageIds: Collection<MessageId>): Set<MessageId> {
        if (messageIds.isEmpty()) return emptySet()
        return db.sql("SELECT message_id FROM message_hidden WHERE user_id = :userId AND message_id IN (:ids)")
            .bind("userId", userId.value).bind("ids", messageIds.map(MessageId::value).distinct())
            .map { row -> MessageId(row.string("message_id")) }
            .flow().toSet()
    }

    internal companion object {
        const val COLUMNS = """message_id, conversation_id, seq_no, sender_id, content, sent_at, reply_to, forwarded, edited,
            deleted, local_batch_id"""
        const val SELECT = "SELECT $COLUMNS FROM messages"

        fun toMessage(row: Readable) = Message(
            id = MessageId(row.string("message_id")),
            conversationId = ConversationId(row.string("conversation_id")),
            seqNo = checkNotNull(row.get("seq_no", java.lang.Long::class.java)).toLong(),
            senderId = UserId(row.string("sender_id")),
            content = decodeContent(row.string("content")),
            timestamp = row.instant("sent_at"),
            replyTo = row.stringOrNull("reply_to")?.let(::MessageId),
            forwarded = row.boolean("forwarded"),
            edited = row.boolean("edited"),
            deleted = row.boolean("deleted"),
            localBatchId = row.stringOrNull("local_batch_id"),
        )
    }
}
