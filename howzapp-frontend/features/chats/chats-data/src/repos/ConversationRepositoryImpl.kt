@file:Suppress("unused")

package com.techullurgy.howzapp.feature.chats.data.repos

import com.techullurgy.howzapp.feature.chats.domain.api.models.PendingMessageAction
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ResolveUsersUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.models.PendingMessageReaction
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.MessageReaction
import androidx.paging.ExperimentalPagingApi
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.map
import com.techullurgy.howzapp.core.database.Database
import com.techullurgy.howzapp.feature.chats.data.mappers.toConversationMessage
import com.techullurgy.howzapp.feature.chats.data.paging.ConversationRemoteMediator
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
import com.techullurgy.howzapp.feature.chats.domain.api.repositories.ConversationRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Singleton

@Singleton
internal class ConversationRepositoryImpl(
    @Provided private val conversationLocalRepository: ConversationLocalRepository,
    private val conversationApi: ConversationApi,
    @Provided private val database: Database,
    @Provided private val resolveUsersUseCase: ResolveUsersUseCase,
): ConversationRepository {
    override suspend fun saveConversation(conversation: Conversation) {
        conversationLocalRepository.saveConversation(conversation)
    }

    override suspend fun saveMessages(messages: List<ConversationMessage>) {
        messages.forEach { message ->
            conversationLocalRepository.saveMessage(message)
        }
    }

    override fun observeForConversation(conversationId: String): Flow<Conversation?> {
        return conversationLocalRepository.observeForConversation(conversationId)
    }

    override fun observeConversationSummaries(): Flow<List<ConversationSummary>> {
        return conversationLocalRepository.observeConversationSummaries()
    }

    @OptIn(ExperimentalPagingApi::class)
    override fun observeForPagedMessages(
        conversationId: String,
        initialOffset: Int
    ): Flow<PagingData<ConversationMessage>> {
        return Pager(
            config = PagingConfig(
                pageSize = PAGE_SIZE,
                prefetchDistance = 5,
                initialLoadSize = PAGE_SIZE,
                enablePlaceholders = false
            ),
            initialKey = initialOffset,
            remoteMediator = ConversationRemoteMediator(
                conversationId = conversationId,
                conversationLocalRepository = conversationLocalRepository,
                conversationApi = conversationApi,
                database = database,
                resolveUsers = { ids -> resolveUsersUseCase(ids) }
            ),
            pagingSourceFactory = {
                conversationLocalRepository.pagingSource(conversationId)
            }
        ).flow.map { pagingData ->
            pagingData.map { entity -> entity.toConversationMessage() }
        }
    }

    override suspend fun getFirstUnreadOffset(conversationId: String): Int? {
        return conversationLocalRepository.getFirstUnreadOffset(conversationId)
    }

    override suspend fun resolveMessageOffset(conversationId: String, messageId: String): Int? {
        conversationLocalRepository.getMessageOffset(conversationId, messageId)?.let { return it }

        // Fetch continuously from the oldest local message downward so there is no unsynced gap.
        var cursor = conversationLocalRepository.getOldestSeqNo(conversationId)
            ?: ConversationApi.LATEST_SEQ_NO

        while (true) {
            val response = conversationApi.getMessagesBefore(
                conversationId = conversationId,
                beforeSeqNo = cursor,
                loadSize = PAGE_SIZE
            ).getOrElse { return null }

            if (response.history.isEmpty()) return null

            database.withWriteTransaction {
                conversationLocalRepository.saveMessages(
                    response.history.map { it.toConversationMessage() }
                )
            }

            conversationLocalRepository.getMessageOffset(conversationId, messageId)?.let { return it }

            if (response.history.any { it.seqNo == 1L }) return null

            cursor = response.history.minOf { it.seqNo }
        }
    }

    override fun observeForOutboxMessagesInComplete(conversationId: String): Flow<List<OutboxMessage>> {
        return conversationLocalRepository.observeForOutboxMessagesInComplete(conversationId)
    }

    override fun observeUnreadMessagesCount(conversationId: String): Flow<Int> {
        return conversationLocalRepository.observeUnreadMessagesCount(conversationId)
    }

    private companion object {
        const val PAGE_SIZE = 60
    }

    override suspend fun obtainFirstUnreadMessage(conversationId: String): ConversationMessage? =
        conversationLocalRepository.findFirstUnreadMessage(conversationId)

    override suspend fun findMessageInConversation(
        conversationId: String,
        messageId: String
    ): ConversationMessage? = conversationLocalRepository.findMessage(conversationId, messageId)

    override fun findIncompletedOutboxEntries(): Flow<List<MessageOutboxEntry>> =
        conversationLocalRepository.observeIncompleteOutboxEntries()

    override fun findIncompletedPendingMessageAcks(): Flow<List<PendingMessageAcks>> =
        conversationLocalRepository.observeIncompletePendingAcks()

    override suspend fun markOutboxEntryAsComplete(outboxId: String) {
        conversationLocalRepository.markOutboxEntryCompleted(outboxId)
    }

    override suspend fun markPendingMessageAckAsComplete(id: String) {
        conversationLocalRepository.markPendingAckDone(id)
    }

    override suspend fun isPendingAckAvailable(
        conversationId: String,
        messageId: String,
        ack: MessageAcks
    ): Boolean = conversationLocalRepository.isPendingAckQueued(conversationId, messageId, ack)

    override suspend fun savePendingMessageAck(pendingMessageAcks: PendingMessageAcks) {
        conversationLocalRepository.savePendingAck(pendingMessageAcks)
    }

    override suspend fun updateMessageReactions(
        conversationId: String,
        messageId: String,
        reactions: List<MessageReaction>
    ): Boolean = conversationLocalRepository.updateMessageReactions(conversationId, messageId, reactions)

    override suspend fun savePendingMessageReaction(reaction: PendingMessageReaction) {
        conversationLocalRepository.savePendingReaction(reaction)
    }

    override fun findIncompletedPendingMessageReactions(): Flow<List<PendingMessageReaction>> =
        conversationLocalRepository.observeIncompletePendingReactions()

    override suspend fun sendPendingMessageReaction(reaction: PendingMessageReaction): Result<Unit> =
        conversationApi.sendMessageReaction(reaction)

    override suspend fun markPendingMessageReactionAsComplete(id: String) {
        conversationLocalRepository.markPendingReactionDone(id)
    }

    override suspend fun obtainLastMessage(conversationId: String): ConversationMessage? =
        conversationLocalRepository.findLatestMessage(conversationId)

    override suspend fun obtainLastMessageSeqNo(conversationId: String): Long? =
        conversationLocalRepository.getLatestSeqNo(conversationId)

    override suspend fun syncHandshake(): Result<List<String>> {
        return conversationApi.syncHandshake()
    }

    override suspend fun syncConversationFromServer(
        conversationId: String,
        lastSeqId: Long
    ): Result<List<ConversationMessage>> {
        return conversationApi.syncConversationFromServer(conversationId, lastSeqId)
    }

    override suspend fun sendPendingMessageAck(acks: PendingMessageAcks): Result<Unit> {
        return conversationApi.sendPendingMessageAck(acks)
    }

    override suspend fun findBatchInMessageUploadsPending(batchId: String): List<MessageUpload> =
        conversationLocalRepository.findUploads(batchId)
            .filterNot { it.status is MessageUploadStatus.Completed }

    override fun isBatchCancelledInMessageOutbox(batchId: String): Flow<Boolean> =
        conversationLocalRepository.observeIsBatchCancelledOrDeleted(batchId)

    override suspend fun updateMessageUploadState(
        uploadId: String,
        updatedState: MessageUploadStatus
    ) {
        conversationLocalRepository.updateUploadStatus(uploadId, updatedState)
    }

    override suspend fun updateMessageOutboxStateTo(
        batchId: String,
        status: MessageOutboxStatus
    ) {
        conversationLocalRepository.updateOutboxStatus(batchId, status)
    }

    override suspend fun isBatchUploadCompleteSuccessfully(batchId: String): Boolean =
        conversationLocalRepository.findUploads(batchId)
            .all { it.status is MessageUploadStatus.Completed }

    override suspend fun findMessageUploadEntry(
        batchId: String,
        uploadId: String
    ): MessageUpload = checkNotNull(conversationLocalRepository.findUpload(batchId, uploadId)) {
        "No upload $uploadId in batch $batchId"
    }

    override suspend fun upsertMessageOutboxEntry(entry: MessageOutboxEntry): MessageOutboxEntry =
        conversationLocalRepository.upsertOutboxEntry(entry)

    override suspend fun sendMessage(
        conversationId: String,
        batchId: String,
        payload: MessageContent,
        replyTo: String?,
    ): Result<ConversationMessage> {
        return conversationApi.sendMessage(conversationId, batchId, payload, replyTo)
    }

    override suspend fun enqueueOutboxMessage(entry: MessageOutboxEntry, uploads: List<MessageUpload>) {
        conversationLocalRepository.enqueueOutboxMessage(entry, uploads)
    }

    override suspend fun findConversation(conversationId: String): Conversation? =
        conversationLocalRepository.findConversation(conversationId)

    override suspend fun fetchConversationFromServer(conversationId: String): Result<Conversation> =
        conversationApi.fetchConversation(conversationId)

    /** History returns messages older than its key, so "before seqNo + 1" is exactly [seqNo]. */
    override fun observeStarredMessages(conversationId: String): Flow<List<ConversationMessage>> =
        conversationLocalRepository.observeStarredMessages(conversationId)

    override suspend fun savePendingMessageAction(action: PendingMessageAction) =
        conversationLocalRepository.savePendingMessageAction(action)

    override fun observePendingMessageActions(): Flow<List<PendingMessageAction>> =
        conversationLocalRepository.observePendingMessageActions()

    override suspend fun completePendingMessageAction(action: PendingMessageAction) =
        conversationLocalRepository.completePendingMessageAction(action)

    override suspend fun setMessageStarred(conversationId: String, messageId: String, starred: Boolean) =
        conversationLocalRepository.setMessageStarred(conversationId, messageId, starred)

    override suspend fun removeMessagesLocally(conversationId: String, messageIds: List<String>) =
        conversationLocalRepository.removeMessages(conversationId, messageIds)

    override suspend fun refreshMessage(conversationId: String, seqNo: Long): Result<Unit> =
        conversationApi.getMessagesBefore(conversationId, beforeSeqNo = seqNo + 1, loadSize = 1)
            .map { response ->
                response.history
                    .filter { it.seqNo == seqNo }
                    .map { it.toConversationMessage() }
                    .let { conversationLocalRepository.saveMessages(it) }
            }

    override suspend fun markMessagesAsRead(conversationId: String, upToSeqNo: Long): List<ConversationMessage> =
        conversationLocalRepository.markMessagesAsRead(conversationId, upToSeqNo)

    override suspend fun deleteFailedOutboxEntry(outboxId: String): Boolean {
        return conversationLocalRepository.deleteFailedOutboxEntry(outboxId)
    }

    override suspend fun retryFailedOutboxEntry(outboxId: String): Boolean {
        return conversationLocalRepository.retryFailedOutboxEntry(outboxId)
    }
}
