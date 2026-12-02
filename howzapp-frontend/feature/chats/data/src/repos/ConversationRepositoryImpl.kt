@file:Suppress("unused")

package com.techullurgy.howzapp.feature.chats.data.repos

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
import kotlin.time.Clock

@Singleton
internal class ConversationRepositoryImpl(
    @Provided private val conversationLocalRepository: ConversationLocalRepository,
    private val conversationApi: ConversationApi,
    @Provided private val database: Database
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
                database = database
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

        // Fetch continuously from oldest local message downward so there is no unsynced middle gap
        var cursor = conversationLocalRepository.getOldestTimestamp(conversationId)
            ?: Clock.System.now().toEpochMilliseconds()

        while (true) {
            val response = conversationApi.getMessagesBefore(
                conversationId = conversationId,
                loadKey = cursor,
                loadSize = PAGE_SIZE
            )

            if (response.history.isEmpty()) return null

            database.withWriteTransaction {
                conversationLocalRepository.saveMessages(
                    response.history.map { it.toConversationMessage() }
                )
            }

            conversationLocalRepository.getMessageOffset(conversationId, messageId)?.let { return it }

            if (response.history.any { it.seqNo == 1L }) return null

            cursor = response.history.minOf { it.timestamp }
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

    override suspend fun obtainFirstUnreadMessage(conversationId: String): ConversationMessage? {
        TODO("Not yet implemented")
    }

    override suspend fun findMessageInConversation(
        conversationId: String,
        messageId: String
    ): ConversationMessage? {
        TODO("Not yet implemented")
    }

    override fun findIncompletedOutboxEntries(): Flow<List<MessageOutboxEntry>> {
        TODO("Not yet implemented")
    }

    override fun findIncompletedPendingMessageAcks(): Flow<List<PendingMessageAcks>> {
        TODO("Not yet implemented")
    }

    override suspend fun markOutboxEntryAsComplete(outboxId: String) {
        TODO("Not yet implemented")
    }

    override suspend fun markPendingMessageAckAsComplete(id: String) {
        TODO("Not yet implemented")
    }

    override suspend fun isPendingAckAvailable(
        conversationId: String,
        messageId: String,
        ack: MessageAcks
    ): Boolean {
        TODO("Not yet implemented")
    }

    override suspend fun savePendingMessageAck(pendingMessageAcks: PendingMessageAcks) {
        TODO("Not yet implemented")
    }

    override suspend fun obtainLastMessage(conversationId: String): ConversationMessage? {
        TODO("Not yet implemented")
    }

    override suspend fun obtainLastMessageSeqNo(conversationId: String): Long? {
        TODO("Not yet implemented")
    }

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

    override suspend fun findBatchInMessageUploadsPending(batchId: String): List<MessageUpload> {
        TODO("Not yet implemented")
    }

    override fun isBatchCancelledInMessageOutbox(batchId: String): Flow<Boolean> {
        TODO("Not yet implemented")
    }

    override suspend fun updateMessageUploadState(
        uploadId: String,
        updatedState: MessageUploadStatus
    ) {
        TODO("Not yet implemented")
    }

    override suspend fun updateMessageOutboxStateTo(
        batchId: String,
        status: MessageOutboxStatus
    ) {
        TODO("Not yet implemented")
    }

    override suspend fun isBatchUploadCompleteSuccessfully(batchId: String): Boolean {
        TODO("Not yet implemented")
    }

    override suspend fun findMessageUploadEntry(
        batchId: String,
        uploadId: String
    ): MessageUpload {
        TODO("Not yet implemented")
    }

    override suspend fun upsertMessageOutboxEntry(entry: MessageOutboxEntry): MessageOutboxEntry {
        TODO("Not yet implemented")
    }

    override suspend fun sendMessage(
        conversationId: String,
        batchId: String,
        payload: MessageContent
    ): Result<ConversationMessage> {
        return conversationApi.sendMessage(conversationId, batchId, payload)
    }

    override suspend fun deleteFailedOutboxEntry(outboxId: String): Boolean {
        return conversationLocalRepository.deleteFailedOutboxEntry(outboxId)
    }

    override suspend fun retryFailedOutboxEntry(outboxId: String): Boolean {
        return conversationLocalRepository.retryFailedOutboxEntry(outboxId)
    }
}