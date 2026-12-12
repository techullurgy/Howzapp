package com.techullurgy.howzapp.feature.chats.data.repos

import com.techullurgy.howzapp.feature.chats.domain.api.models.PendingMessageAction
import com.techullurgy.howzapp.feature.chats.domain.api.models.PendingMessageReaction
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.MessageReaction
import androidx.paging.PagingSource
import com.techullurgy.howzapp.feature.chats.db.entities.ConversationMessageEntity
import com.techullurgy.howzapp.feature.chats.domain.api.models.Conversation
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationSummary
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageOutboxEntry
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageOutboxStatus
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageUpload
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageUploadStatus
import com.techullurgy.howzapp.feature.chats.domain.api.models.PendingMessageAcks
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageAcks
import com.techullurgy.howzapp.feature.chats.domain.api.models.OutboxMessage
import kotlinx.coroutines.flow.Flow

internal interface ConversationLocalRepository {

    suspend fun saveConversation(conversation: Conversation)
    suspend fun saveMessage(message: ConversationMessage)
    suspend fun saveMessages(messages: List<ConversationMessage>)

    fun observeForConversation(conversationId: String): Flow<Conversation?>
    fun observeConversationSummaries(): Flow<List<ConversationSummary>>
    fun observeForOutboxMessagesInComplete(conversationId: String): Flow<List<OutboxMessage>>
    fun observeUnreadMessagesCount(conversationId: String): Flow<Int>

    fun pagingSource(conversationId: String): PagingSource<Int, ConversationMessageEntity>

    fun observeStarredMessages(conversationId: String): Flow<List<ConversationMessage>>

    suspend fun savePendingMessageAction(action: PendingMessageAction)
    fun observePendingMessageActions(): Flow<List<PendingMessageAction>>
    suspend fun completePendingMessageAction(action: PendingMessageAction)
    suspend fun setMessageStarred(conversationId: String, messageId: String, starred: Boolean)
    suspend fun removeMessages(conversationId: String, messageIds: List<String>)

    suspend fun hasMessages(conversationId: String): Boolean
    suspend fun getFirstUnreadOffset(conversationId: String): Int?
    suspend fun getMessageOffset(conversationId: String, messageId: String): Int?
    suspend fun getOldestSeqNo(conversationId: String): Long?
    suspend fun getLatestSeqNo(conversationId: String): Long?

    suspend fun findMessage(conversationId: String, messageId: String): ConversationMessage?
    suspend fun findLatestMessage(conversationId: String): ConversationMessage?
    suspend fun findFirstUnreadMessage(conversationId: String): ConversationMessage?

    suspend fun findConversation(conversationId: String): Conversation?

    /** Marks unread incoming messages up to [upToSeqNo] read; returns those that were unread. */
    suspend fun markMessagesAsRead(conversationId: String, upToSeqNo: Long): List<ConversationMessage>

    // Outbox
    suspend fun enqueueOutboxMessage(entry: MessageOutboxEntry, uploads: List<MessageUpload>)
    fun observeIncompleteOutboxEntries(): Flow<List<MessageOutboxEntry>>
    suspend fun upsertOutboxEntry(entry: MessageOutboxEntry): MessageOutboxEntry
    suspend fun markOutboxEntryCompleted(outboxId: String)
    suspend fun updateOutboxStatus(batchId: String, status: MessageOutboxStatus)
    fun observeIsBatchCancelledOrDeleted(batchId: String): Flow<Boolean>

    // Uploads
    suspend fun findUploads(batchId: String): List<MessageUpload>
    suspend fun findUpload(batchId: String, uploadId: String): MessageUpload?
    suspend fun updateUploadStatus(uploadId: String, status: MessageUploadStatus)

    // Acks
    fun observeIncompletePendingAcks(): Flow<List<PendingMessageAcks>>
    suspend fun savePendingAck(ack: PendingMessageAcks)
    suspend fun markPendingAckDone(id: String)
    /** Replaces a message's reactions; false when the message is not stored. */
    suspend fun updateMessageReactions(conversationId: String, messageId: String, reactions: List<MessageReaction>): Boolean
    fun observeIncompletePendingReactions(): Flow<List<PendingMessageReaction>>
    suspend fun savePendingReaction(reaction: PendingMessageReaction)
    suspend fun markPendingReactionDone(id: String)

    suspend fun isPendingAckQueued(conversationId: String, messageId: String, ack: MessageAcks): Boolean

    /** @return true when a FAILED or CANCELLED entry was deleted. */
    suspend fun deleteFailedOutboxEntry(outboxId: String): Boolean

    /** @return true when a FAILED or CANCELLED entry was put back to PENDING. */
    suspend fun retryFailedOutboxEntry(outboxId: String): Boolean
}
