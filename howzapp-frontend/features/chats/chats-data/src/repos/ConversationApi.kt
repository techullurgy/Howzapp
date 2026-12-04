package com.techullurgy.howzapp.feature.chats.data.repos

import com.techullurgy.howzapp.common.requests.PollOptionEditDto
import com.techullurgy.howzapp.feature.chats.domain.api.models.PendingMessageReaction
import com.techullurgy.howzapp.common.responses.MessageHistoryResponse
import com.techullurgy.howzapp.feature.chats.domain.api.models.Conversation
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.PendingMessageAcks
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.MessageContent

/** Server calls of the chat feature. Every call reports failure through [Result]; none throws. */
interface ConversationApi {

    /**
     * Up to [loadSize] messages older than [beforeSeqNo], newest first.
     * Pass [LATEST_SEQ_NO] for the newest page.
     */
    suspend fun getMessagesBefore(
        conversationId: String,
        beforeSeqNo: Long,
        loadSize: Int
    ): Result<MessageHistoryResponse>

    /** Ids of the conversations that have something to sync. */
    suspend fun syncHandshake(): Result<List<String>>

    /** A conversation's details: the peer of a direct chat, or a group's title, icon, members and admins. */
    suspend fun fetchConversation(conversationId: String): Result<Conversation>

    /** Creates a group with the caller (admin) and [participantIds]. */
    suspend fun createGroup(title: String, participantIds: List<String>, avatarUrl: String?): Result<Conversation>

    /** Renames a group and/or changes its photo; null leaves a field as it is. */
    suspend fun updateGroup(conversationId: String, title: String?, avatarUrl: String?): Result<Conversation>

    suspend fun addParticipant(conversationId: String, userId: String): Result<Unit>
    suspend fun removeParticipant(conversationId: String, userId: String): Result<Unit>
    suspend fun setAdmin(conversationId: String, userId: String, admin: Boolean): Result<Unit>

    suspend fun editMessage(conversationId: String, messageId: String, text: String): Result<Unit>
    suspend fun deleteMessage(conversationId: String, messageId: String): Result<Unit>
    suspend fun starMessage(conversationId: String, messageId: String, starred: Boolean): Result<Unit>

    suspend fun deleteMessageForMe(conversationId: String, messageId: String): Result<Unit>
    suspend fun closePoll(conversationId: String, messageId: String): Result<Unit>
    suspend fun editPoll(conversationId: String, messageId: String, question: String, options: List<PollOptionEditDto>): Result<Unit>

    /** Your choices in a poll; empty removes your vote. */
    suspend fun votePoll(conversationId: String, messageId: String, optionIds: List<String>): Result<Unit>

    /** Every message after [lastSeqId] (all pages). */
    suspend fun syncConversationFromServer(
        conversationId: String,
        lastSeqId: Long
    ): Result<List<ConversationMessage>>

    suspend fun sendPendingMessageAck(acks: PendingMessageAcks): Result<Unit>

    /** Sets (or, with a null emoji, removes) the signed-in user's reaction on a message. */
    suspend fun sendMessageReaction(reaction: PendingMessageReaction): Result<Unit>

    /** Sends an outbox message; [batchId] lets the server de-duplicate retries. */
    suspend fun sendMessage(
        conversationId: String,
        batchId: String,
        payload: MessageContent,
        replyTo: String? = null,
    ): Result<ConversationMessage>

    companion object {
        const val LATEST_SEQ_NO: Long = Long.MAX_VALUE
    }
}
