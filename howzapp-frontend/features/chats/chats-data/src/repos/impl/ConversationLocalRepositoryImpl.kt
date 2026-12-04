@file:Suppress("unused")

package com.techullurgy.howzapp.feature.chats.data.repos.impl

import com.techullurgy.howzapp.feature.chats.data.mappers.toPendingMessageAction
import com.techullurgy.howzapp.feature.chats.data.mappers.toEntity
import com.techullurgy.howzapp.feature.chats.domain.api.models.PendingMessageAction
import com.techullurgy.howzapp.feature.chats.db.dao.PendingMessageActionDao
import com.techullurgy.howzapp.feature.chats.db.dao.PendingMessageReactionDao
import com.techullurgy.howzapp.feature.chats.domain.api.models.PendingMessageReaction
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.MessageReaction
import com.techullurgy.howzapp.feature.chats.data.mappers.toMessageReactionsStored
import com.techullurgy.howzapp.feature.chats.data.mappers.toPendingMessageReaction
import com.techullurgy.howzapp.feature.chats.data.mappers.toPendingMessageReactionEntity
import androidx.paging.PagingSource
import com.techullurgy.howzapp.core.database.Database
import com.techullurgy.howzapp.feature.chats.data.mappers.toConversation
import com.techullurgy.howzapp.feature.chats.data.mappers.toConversationMessage
import com.techullurgy.howzapp.feature.chats.data.mappers.toConversationSummary
import com.techullurgy.howzapp.feature.chats.data.mappers.toConversationMessageEntity
import com.techullurgy.howzapp.feature.chats.data.mappers.toMessageAcksStored
import com.techullurgy.howzapp.feature.chats.data.mappers.toMessageOutboxEntry
import com.techullurgy.howzapp.feature.chats.data.mappers.toMessageOutboxStatusStored
import com.techullurgy.howzapp.feature.chats.data.mappers.toMessageUpload
import com.techullurgy.howzapp.feature.chats.data.mappers.toMessageUploadStatusStored
import com.techullurgy.howzapp.feature.chats.data.mappers.toNewUploadEntity
import com.techullurgy.howzapp.feature.chats.data.mappers.toOutboxEntity
import com.techullurgy.howzapp.feature.chats.data.mappers.toPendingMessageAcks
import com.techullurgy.howzapp.feature.chats.data.mappers.toPendingMessageAcksEntity
import com.techullurgy.howzapp.feature.chats.data.mappers.toOutboxMessage
import com.techullurgy.howzapp.feature.chats.data.repos.ConversationLocalRepository
import com.techullurgy.howzapp.feature.chats.db.dao.ConversationDao
import com.techullurgy.howzapp.feature.chats.db.dao.ConversationMessageDao
import com.techullurgy.howzapp.feature.chats.db.dao.ConversationMessageOutboxDao
import com.techullurgy.howzapp.feature.chats.db.dao.MessageUploadsDao
import com.techullurgy.howzapp.feature.chats.db.dao.PendingMessageAcksDao
import com.techullurgy.howzapp.feature.chats.db.entities.ConversationEntity
import com.techullurgy.howzapp.feature.chats.db.entities.ConversationMessageEntity
import com.techullurgy.howzapp.feature.chats.db.entities.DirectConversationEntity
import com.techullurgy.howzapp.feature.chats.db.entities.GroupConversationEntity
import com.techullurgy.howzapp.feature.chats.db.entities.GroupConversationParticipantsCrossRef
import com.techullurgy.howzapp.feature.chats.db.models.GroupParticipantTypeStored
import com.techullurgy.howzapp.feature.chats.domain.api.models.Conversation
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationSummary
import com.techullurgy.howzapp.feature.chats.domain.api.models.GroupParticipantType
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageAcks
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageOutboxEntry
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageOutboxStatus
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageUpload
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageUploadStatus
import com.techullurgy.howzapp.feature.chats.domain.api.models.PendingMessageAcks
import com.techullurgy.howzapp.feature.chats.domain.api.models.OutboxMessage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Singleton
import kotlin.time.Clock

@Singleton
internal class ConversationLocalRepositoryImpl(
    @Provided private val conversationDao: ConversationDao,
    @Provided private val messageDao: ConversationMessageDao,
    @Provided private val outboxDao: ConversationMessageOutboxDao,
    @Provided private val uploadsDao: MessageUploadsDao,
    @Provided private val acksDao: PendingMessageAcksDao,
    @Provided private val reactionsDao: PendingMessageReactionDao,
    @Provided private val actionsDao: PendingMessageActionDao,
    @Provided private val database: Database,
) : ConversationLocalRepository {
    override suspend fun saveConversation(conversation: Conversation) {
        database.withWriteTransaction {
            val conversationEntity = ConversationEntity(conversation.conversationId)
            conversationDao.upsertConversation(conversationEntity)
            when (conversation) {
                is Conversation.Direct -> {
                    val directConversationEntity = DirectConversationEntity(
                        conversationId = conversation.conversationId,
                        to = conversation.to
                    )
                    conversationDao.upsertDirectConversation(directConversationEntity)
                }
                is Conversation.Group -> {
                    val groupConversationEntity = GroupConversationEntity(
                        conversationId = conversation.conversationId,
                        title = conversation.title,
                        avatarUrl = conversation.avatarUrl,
                        createdAt = conversation.createdAt
                    )
                    conversationDao.upsertGroupConversation(groupConversationEntity)
                    conversationDao.deleteGroupParticipantsNotIn(
                        conversationId = conversation.conversationId,
                        userIds = conversation.participants.map { it.userId }
                    )

                    conversation.participants.forEach { participant ->
                        val crossRef = GroupConversationParticipantsCrossRef(
                            conversationId = conversation.conversationId,
                            userId = participant.userId,
                            joinedAt = participant.joinedAt,
                            type = when (participant.type) {
                                GroupParticipantType.ADMIN -> GroupParticipantTypeStored.ADMIN
                                GroupParticipantType.MEMBER -> GroupParticipantTypeStored.MEMBER
                            }
                        )
                        conversationDao.upsertGroupParticipants(crossRef)
                    }
                }
            }
        }
    }

    /** A message you deleted for yourself is never stored: its arriving copy removes the stored one. */
    override suspend fun saveMessage(message: ConversationMessage) {
        if (message.hiddenForMe) {
            messageDao.deleteMessages(message.conversationId.id, listOf(message.id.id))
        } else {
            messageDao.upsert(message.toConversationMessageEntity())
        }
    }

    override suspend fun saveMessages(messages: List<ConversationMessage>) {
        val (hidden, shown) = messages.partition { it.hiddenForMe }
        hidden.groupBy { it.conversationId.id }.forEach { (conversationId, gone) ->
            messageDao.deleteMessages(conversationId, gone.map { it.id.id })
        }
        if (shown.isNotEmpty()) messageDao.upsertAll(shown.map { it.toConversationMessageEntity() })
    }

    override suspend fun savePendingMessageAction(action: PendingMessageAction) = actionsDao.upsert(action.toEntity())

    override fun observePendingMessageActions(): Flow<List<PendingMessageAction>> =
        actionsDao.observeAll().map { rows -> rows.map { it.toPendingMessageAction() } }.distinctUntilChanged()

    override suspend fun completePendingMessageAction(action: PendingMessageAction) =
        actionsDao.deleteIfUnchanged(action.key, action.createdAt.toEpochMilliseconds())

    override suspend fun setMessageStarred(conversationId: String, messageId: String, starred: Boolean) =
        messageDao.updateStarred(conversationId, messageId, starred)

    override suspend fun removeMessages(conversationId: String, messageIds: List<String>) =
        messageDao.deleteMessages(conversationId, messageIds)

    override fun observeForConversation(conversationId: String): Flow<Conversation?> {
        return conversationDao.observeConversation(conversationId)
            .map { it?.toConversation() }
            .distinctUntilChanged()
    }

    override fun observeConversationSummaries(): Flow<List<ConversationSummary>> {
        return conversationDao.observeConversationSummaries()
            .map { rows -> rows.map { it.toConversationSummary() } }
            .distinctUntilChanged()
    }

    override fun observeForOutboxMessagesInComplete(conversationId: String): Flow<List<OutboxMessage>> {
        return outboxDao.observeOutboxMessagesInComplete(conversationId).map {
            it.map { out -> out.toOutboxMessage() }
        }.distinctUntilChanged()
    }

    override fun observeUnreadMessagesCount(conversationId: String): Flow<Int> {
        return messageDao.observeUnreadCount(conversationId).distinctUntilChanged()
    }

    override fun pagingSource(conversationId: String): PagingSource<Int, ConversationMessageEntity> {
        return messageDao.pagingSource(conversationId)
    }

    override fun observeStarredMessages(conversationId: String): Flow<List<ConversationMessage>> =
        messageDao.observeStarred(conversationId)
            .map { rows -> rows.map { it.toConversationMessage() } }
            .distinctUntilChanged()

    override suspend fun hasMessages(conversationId: String): Boolean {
        return messageDao.hasMessages(conversationId)
    }

    override suspend fun getFirstUnreadOffset(conversationId: String): Int? {
        return messageDao.getFirstUnreadOffset(conversationId)
    }

    override suspend fun getMessageOffset(conversationId: String, messageId: String): Int? {
        return messageDao.getMessageOffset(conversationId, messageId)
    }

    override suspend fun getOldestSeqNo(conversationId: String): Long? =
        messageDao.getOldestSeqNo(conversationId)

    override suspend fun getLatestSeqNo(conversationId: String): Long? =
        messageDao.getLatestSeqNo(conversationId)

    override suspend fun findMessage(conversationId: String, messageId: String): ConversationMessage? =
        messageDao.findMessage(conversationId, messageId)?.toConversationMessage()

    override suspend fun findLatestMessage(conversationId: String): ConversationMessage? =
        messageDao.findLatestMessage(conversationId)?.toConversationMessage()

    override suspend fun findFirstUnreadMessage(conversationId: String): ConversationMessage? =
        messageDao.findFirstUnreadMessage(conversationId)?.toConversationMessage()

    override suspend fun findConversation(conversationId: String): Conversation? =
        conversationDao.findConversation(conversationId)?.toConversation()

    override suspend fun markMessagesAsRead(conversationId: String, upToSeqNo: Long): List<ConversationMessage> =
        database.withWriteTransaction {
            val unread = messageDao.findUnreadUpTo(conversationId, upToSeqNo)
            if (unread.isNotEmpty()) messageDao.markReadUpTo(conversationId, upToSeqNo)
            unread.map { it.toConversationMessage() }
        }

    // --- Outbox ---

    override suspend fun enqueueOutboxMessage(entry: MessageOutboxEntry, uploads: List<MessageUpload>) {
        database.withWriteTransaction {
            outboxDao.upsert(entry.toOutboxEntity(updateTime = Clock.System.now()))
            if (uploads.isNotEmpty()) {
                uploadsDao.upsertAll(uploads.map { it.toNewUploadEntity(entry.conversationId) })
            }
        }
    }

    override fun observeIncompleteOutboxEntries(): Flow<List<MessageOutboxEntry>> =
        outboxDao.observeIncomplete()
            .map { entries -> entries.map { it.toMessageOutboxEntry() } }
            .distinctUntilChanged()

    override suspend fun upsertOutboxEntry(entry: MessageOutboxEntry): MessageOutboxEntry {
        val entity = entry.toOutboxEntity(updateTime = Clock.System.now())
        outboxDao.upsert(entity)
        return entity.toMessageOutboxEntry()
    }

    override suspend fun markOutboxEntryCompleted(outboxId: String) {
        outboxDao.markCompleted(outboxId, Clock.System.now())
    }

    override suspend fun updateOutboxStatus(batchId: String, status: MessageOutboxStatus) {
        outboxDao.updateStatusByBatchId(batchId, status.toMessageOutboxStatusStored(), Clock.System.now())
    }

    override fun observeIsBatchCancelledOrDeleted(batchId: String): Flow<Boolean> =
        outboxDao.observeIsBatchCancelledOrDeleted(batchId).distinctUntilChanged()

    // --- Uploads ---

    override suspend fun findUploads(batchId: String): List<MessageUpload> =
        uploadsDao.findByBatch(batchId).map { it.toMessageUpload() }

    override suspend fun findUpload(batchId: String, uploadId: String): MessageUpload? =
        uploadsDao.find(batchId, uploadId)?.toMessageUpload()

    override suspend fun updateUploadStatus(uploadId: String, status: MessageUploadStatus) {
        uploadsDao.updateStatus(uploadId, status.toMessageUploadStatusStored())
    }

    // --- Acks ---

    override fun observeIncompletePendingAcks(): Flow<List<PendingMessageAcks>> =
        acksDao.observeIncomplete()
            .map { acks -> acks.map { it.toPendingMessageAcks() } }
            .distinctUntilChanged()

    override suspend fun savePendingAck(ack: PendingMessageAcks) {
        acksDao.upsert(ack.toPendingMessageAcksEntity())
    }

    override suspend fun markPendingAckDone(id: String) {
        acksDao.markDone(id)
    }

    override suspend fun isPendingAckQueued(
        conversationId: String,
        messageId: String,
        ack: MessageAcks
    ): Boolean = acksDao.exists(conversationId, messageId, ack.toMessageAcksStored())

    // --- Reactions ---

    override suspend fun updateMessageReactions(
        conversationId: String,
        messageId: String,
        reactions: List<MessageReaction>
    ): Boolean = messageDao.updateReactions(conversationId, messageId, reactions.toMessageReactionsStored()) > 0

    override fun observeIncompletePendingReactions(): Flow<List<PendingMessageReaction>> =
        reactionsDao.observeIncomplete()
            .map { reactions -> reactions.map { it.toPendingMessageReaction() } }
            .distinctUntilChanged()

    override suspend fun savePendingReaction(reaction: PendingMessageReaction) {
        reactionsDao.upsert(reaction.toPendingMessageReactionEntity())
    }

    override suspend fun markPendingReactionDone(id: String) {
        reactionsDao.markDone(id)
    }

    override suspend fun deleteFailedOutboxEntry(outboxId: String): Boolean {
        return outboxDao.deleteFailedOrCancelled(outboxId) > 0
    }

    override suspend fun retryFailedOutboxEntry(outboxId: String): Boolean {
        return outboxDao.resetFailedOrCancelledToPending(outboxId, Clock.System.now()) > 0
    }
}
