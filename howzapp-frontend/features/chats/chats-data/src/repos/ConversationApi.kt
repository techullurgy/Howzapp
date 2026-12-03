package com.techullurgy.howzapp.feature.chats.data.repos

import com.techullurgy.howzapp.feature.chats.domain.api.models.PendingMessageReaction
import com.techullurgy.howzapp.common.responses.MessageHistoryResponse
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
