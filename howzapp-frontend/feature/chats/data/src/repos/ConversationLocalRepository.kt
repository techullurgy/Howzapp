package com.techullurgy.howzapp.feature.chats.data.repos

import androidx.paging.PagingSource
import com.techullurgy.howzapp.feature.chats.db.entities.ConversationMessageEntity
import com.techullurgy.howzapp.feature.chats.domain.api.models.Conversation
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.OutboxMessage
import kotlinx.coroutines.flow.Flow

internal interface ConversationLocalRepository {

    suspend fun saveConversation(conversation: Conversation)
    suspend fun saveMessage(message: ConversationMessage)
    suspend fun saveMessages(messages: List<ConversationMessage>)

    fun observeForConversation(conversationId: String): Flow<Conversation?>
    fun observeForOutboxMessagesInComplete(conversationId: String): Flow<List<OutboxMessage>>
    fun observeUnreadMessagesCount(conversationId: String): Flow<Int>

    fun pagingSource(conversationId: String): PagingSource<Int, ConversationMessageEntity>

    suspend fun hasMessages(conversationId: String): Boolean
    suspend fun getFirstUnreadOffset(conversationId: String): Int?
    suspend fun getMessageOffset(conversationId: String, messageId: String): Int?
    suspend fun getOldestTimestamp(conversationId: String): Long?

    /** @return true when a FAILED or CANCELLED entry was deleted. */
    suspend fun deleteFailedOutboxEntry(outboxId: String): Boolean

    /** @return true when a FAILED or CANCELLED entry was put back to PENDING. */
    suspend fun retryFailedOutboxEntry(outboxId: String): Boolean
}
