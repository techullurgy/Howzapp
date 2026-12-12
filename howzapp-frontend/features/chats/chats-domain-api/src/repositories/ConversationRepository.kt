package com.techullurgy.howzapp.feature.chats.domain.api.repositories

import com.techullurgy.howzapp.feature.chats.domain.api.models.PendingMessageAction
import com.techullurgy.howzapp.feature.chats.domain.api.models.PendingMessageReaction
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.MessageReaction
import androidx.paging.PagingData
import com.techullurgy.howzapp.feature.chats.domain.api.models.Conversation
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationSummary
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageAcks
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageOutboxEntry
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageOutboxStatus
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageUpload
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageUploadStatus
import com.techullurgy.howzapp.feature.chats.domain.api.models.OutboxMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.PendingMessageAcks
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.MessageContent
import kotlinx.coroutines.flow.Flow

interface ConversationRepository {
    suspend fun saveConversation(conversation: Conversation)
    suspend fun saveMessages(messages: List<ConversationMessage>)

    fun observeForConversation(conversationId: String): Flow<Conversation?>

    /** Every conversation with its newest message and unread count, newest activity first. */
    fun observeConversationSummaries(): Flow<List<ConversationSummary>>

    fun observeForPagedMessages(
        conversationId: String,
        initialOffset: Int = 0
    ): Flow<PagingData<ConversationMessage>>

    suspend fun getFirstUnreadOffset(conversationId: String): Int?
    suspend fun resolveMessageOffset(conversationId: String, messageId: String): Int?

    /**
     * where status != COMPLETE
     */
    fun observeForOutboxMessagesInComplete(conversationId: String): Flow<List<OutboxMessage>>

    fun observeUnreadMessagesCount(conversationId: String): Flow<Int>

    suspend fun obtainFirstUnreadMessage(conversationId: String): ConversationMessage?
    suspend fun findMessageInConversation(conversationId: String, messageId: String): ConversationMessage?

    /**
     * Every outbox entry that has not been sent yet, across all conversations, including
     * FAILED and CANCELLED ones: those block later entries of their conversation, so they must
     * stay in this list until the user deletes them or retries them (status back to PENDING/READY).
     * Must re-emit after every outbox write.
     */
    fun findIncompletedOutboxEntries() : Flow<List<MessageOutboxEntry>>
    fun findIncompletedPendingMessageAcks(): Flow<List<PendingMessageAcks>>

    suspend fun markOutboxEntryAsComplete(outboxId: String)
    suspend fun markPendingMessageAckAsComplete(id: String)
    suspend fun isPendingAckAvailable(
        conversationId: String,
        messageId: String,
        ack: MessageAcks
    ): Boolean

    suspend fun savePendingMessageAck(pendingMessageAcks: PendingMessageAcks)

    /** Replaces a stored message's reactions; false when the message is not stored. */
    suspend fun updateMessageReactions(conversationId: String, messageId: String, reactions: List<MessageReaction>): Boolean
    suspend fun savePendingMessageReaction(reaction: PendingMessageReaction)
    /** Unsent reaction changes in the order they were made; re-emits after every write. */
    fun findIncompletedPendingMessageReactions(): Flow<List<PendingMessageReaction>>
    suspend fun sendPendingMessageReaction(reaction: PendingMessageReaction): Result<Unit>
    suspend fun markPendingMessageReactionAsComplete(id: String)
    suspend fun obtainLastMessage(conversationId: String): ConversationMessage?
    suspend fun obtainLastMessageSeqNo(conversationId: String): Long?
    /**
     * List of Conversation Ids to sync
     */
    suspend fun syncHandshake(): Result<List<String>>

    /**
     * List of Messages to sync from server
     */
    suspend fun syncConversationFromServer(conversationId: String, lastSeqId: Long): Result<List<ConversationMessage>>
    suspend fun sendPendingMessageAck(acks: PendingMessageAcks): Result<Unit>

    /**
     * Uploads in a batch that still need uploading: every upload whose status is not Completed
     * (never started, interrupted, failed or cancelled), so a retried batch re-uploads them.
     */
    suspend fun findBatchInMessageUploadsPending(batchId: String): List<MessageUpload>

    fun isBatchCancelledInMessageOutbox(batchId: String): Flow<Boolean>
    suspend fun updateMessageUploadState(
        uploadId: String,
        updatedState: MessageUploadStatus
    )

    suspend fun updateMessageOutboxStateTo(batchId: String, status: MessageOutboxStatus)

    /**
     * All Uploads in Batch == CompleteSuccess??
     */
    suspend fun isBatchUploadCompleteSuccessfully(batchId: String): Boolean
    suspend fun findMessageUploadEntry(batchId: String, uploadId: String): MessageUpload
    suspend fun upsertMessageOutboxEntry(entry: MessageOutboxEntry): MessageOutboxEntry
    suspend fun sendMessage(
        conversationId: String,
        batchId: String,
        payload: MessageContent,
        replyTo: String? = null,
    ): Result<ConversationMessage>

    /** Stores a new outbox entry and its not-yet-started uploads together. */
    suspend fun enqueueOutboxMessage(entry: MessageOutboxEntry, uploads: List<MessageUpload>)

    /** The conversation as stored locally, or null if this device does not know it yet. */
    suspend fun findConversation(conversationId: String): Conversation?

    /** The conversation's details (peer, or a group's title, icon, members and admins) as the server has them now. */
    suspend fun fetchConversationFromServer(conversationId: String): Result<Conversation>

    /** Queues a personal change (star, vote, delete for me); it replaces an unsent one of the same key. */
    suspend fun savePendingMessageAction(action: PendingMessageAction)

    /** Unsent personal changes, oldest first; re-emits after every change. */
    fun observePendingMessageActions(): Flow<List<PendingMessageAction>>

    /** The server took [action] (or refused it for good): it leaves the queue, unless a newer one replaced it. */
    suspend fun completePendingMessageAction(action: PendingMessageAction)

    /** Sets the stored message's star (shown at once, before the server confirmed it). */
    suspend fun setMessageStarred(conversationId: String, messageId: String, starred: Boolean)

    /** Removes messages from this device (deleted for me). */
    suspend fun removeMessagesLocally(conversationId: String, messageIds: List<String>)

    /** The conversation's starred messages, newest first. */
    fun observeStarredMessages(conversationId: String): Flow<List<ConversationMessage>>

    /** Re-fetches one message from the server and stores it (e.g. after an edit). */
    suspend fun refreshMessage(conversationId: String, seqNo: Long): Result<Unit>

    /**
     * Marks every unread incoming message up to [upToSeqNo] as read locally.
     * @return the messages that were unread, so read receipts can be queued for them.
     */
    suspend fun markMessagesAsRead(conversationId: String, upToSeqNo: Long): List<ConversationMessage>

    /**
     * Deletes a FAILED or CANCELLED outbox entry together with its uploads, which lets the
     * conversation's later entries be sent.
     * @return false when there is no FAILED or CANCELLED entry with this id (nothing deleted).
     */
    suspend fun deleteFailedOutboxEntry(outboxId: String): Boolean

    /**
     * Puts a FAILED or CANCELLED outbox entry back to PENDING so it is processed again, ahead of
     * the conversation's later entries. Uploads that did not complete are uploaded again.
     * @return false when there is no FAILED or CANCELLED entry with this id (nothing changed).
     */
    suspend fun retryFailedOutboxEntry(outboxId: String): Boolean
}