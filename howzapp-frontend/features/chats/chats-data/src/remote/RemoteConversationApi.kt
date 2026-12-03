@file:Suppress("unused")

package com.techullurgy.howzapp.feature.chats.data.remote

import com.techullurgy.howzapp.common.requests.MessageReactionRequest
import com.techullurgy.howzapp.feature.chats.domain.api.models.PendingMessageReaction
import com.techullurgy.howzapp.common.requests.MessageAckRequest
import com.techullurgy.howzapp.common.requests.MessageAckTypeDto
import com.techullurgy.howzapp.common.requests.MessageHistoryRequest
import com.techullurgy.howzapp.common.requests.NewMessageRequest
import com.techullurgy.howzapp.common.requests.SyncConversationRequest
import com.techullurgy.howzapp.common.responses.MessageHistoryResponse
import com.techullurgy.howzapp.common.responses.NewMessageResponse
import com.techullurgy.howzapp.common.responses.SyncConversationResponse
import com.techullurgy.howzapp.common.responses.SyncHandshakeResponse
import com.techullurgy.howzapp.core.network.http.NetworkConfig
import com.techullurgy.howzapp.core.network.http.NetworkRequestMethod
import com.techullurgy.howzapp.core.network.http.NetworkRequestParams
import com.techullurgy.howzapp.core.network.http.SafeNetworkRequest
import com.techullurgy.howzapp.core.network.http.safeNetworkFlow
import com.techullurgy.howzapp.feature.chats.data.mappers.toConversationMessage
import com.techullurgy.howzapp.feature.chats.data.mappers.toMessageContentDto
import com.techullurgy.howzapp.feature.chats.data.repos.ConversationApi
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageAcks
import com.techullurgy.howzapp.feature.chats.domain.api.models.PendingMessageAcks
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.MessageContent
import kotlinx.coroutines.flow.first
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Singleton

/**
 * [ConversationApi] over the app's authenticated [SafeNetworkRequest].
 *
 * Reads retry transient failures (IO errors, 429, 5xx). Writes (send message, acks, reactions) do not:
 * their callers already retry, and the outbox observer must see a failure to keep ordering.
 */
@Singleton(binds = [ConversationApi::class])
internal class RemoteConversationApi(
    @Provided private val networkRequest: SafeNetworkRequest,
) : ConversationApi {

    override suspend fun getMessagesBefore(
        conversationId: String,
        beforeSeqNo: Long,
        loadSize: Int
    ): Result<MessageHistoryResponse> = post(
        url = ConversationApiRoutes.MESSAGE_HISTORY,
        body = MessageHistoryRequest(
            conversationId = conversationId,
            keySeqNo = beforeSeqNo,
            loadSize = loadSize
        ),
        config = READ_CONFIG
    )

    override suspend fun syncHandshake(): Result<List<String>> = with(networkRequest) {
        safeNetworkFlow<SyncHandshakeResponse>(
            params = NetworkRequestParams.WithoutBody(
                url = ConversationApiRoutes.SYNC_HANDSHAKE,
                method = NetworkRequestMethod.POST
            ),
            config = READ_CONFIG
        ).first()
    }.map { it.conversations }

    override suspend fun syncConversationFromServer(
        conversationId: String,
        lastSeqId: Long
    ): Result<List<ConversationMessage>> {
        val messages = mutableListOf<ConversationMessage>()
        var cursor = lastSeqId

        while (true) {
            val page = post<SyncConversationRequest, SyncConversationResponse>(
                url = ConversationApiRoutes.SYNC_CONVERSATION,
                body = SyncConversationRequest(
                    conversationId = conversationId,
                    lastSeqNo = cursor,
                    loadSize = SYNC_PAGE_SIZE
                ),
                config = READ_CONFIG
            ).getOrElse { return Result.failure(it) }

            messages += page.messages.map { it.toConversationMessage() }

            // A short page is the last one.
            if (page.messages.size < SYNC_PAGE_SIZE) break
            cursor = page.messages.maxOf { it.seqNo }
        }

        return Result.success(messages)
    }

    override suspend fun sendPendingMessageAck(acks: PendingMessageAcks): Result<Unit> = post(
        url = ConversationApiRoutes.MESSAGE_ACK,
        body = MessageAckRequest(
            conversationId = acks.conversationId,
            messageId = acks.messageId,
            type = when (acks.ack) {
                MessageAcks.DeliveryReceipt -> MessageAckTypeDto.DELIVERED
                MessageAcks.ReadReceipt -> MessageAckTypeDto.READ
            }
        ),
        config = WRITE_CONFIG
    )

    override suspend fun sendMessageReaction(reaction: PendingMessageReaction): Result<Unit> = post(
        url = ConversationApiRoutes.MESSAGE_REACTION,
        body = MessageReactionRequest(
            conversationId = reaction.conversationId,
            messageId = reaction.messageId,
            emoji = reaction.emoji
        ),
        config = WRITE_CONFIG
    )

    override suspend fun sendMessage(
        conversationId: String,
        batchId: String,
        payload: MessageContent,
        replyTo: String?,
    ): Result<ConversationMessage> = post<NewMessageRequest, NewMessageResponse>(
        url = ConversationApiRoutes.SEND_MESSAGE,
        body = NewMessageRequest(
            conversationId = conversationId,
            localBatchId = batchId,
            messageContent = payload.toMessageContentDto(),
            replyTo = replyTo
        ),
        config = WRITE_CONFIG
    ).map { it.originalMessage.toConversationMessage() }

    private suspend inline fun <reified Body, reified Response : Any> post(
        url: String,
        body: Body,
        config: NetworkConfig
    ): Result<Response> = with(networkRequest) {
        safeNetworkFlow<Response>(
            params = NetworkRequestParams.WithBody(
                url = url,
                method = NetworkRequestMethod.POST,
                body = body
            ),
            config = config
        ).first()
    }

    private companion object {
        const val SYNC_PAGE_SIZE = 100
        val READ_CONFIG = NetworkConfig(maxRetries = 2)
        val WRITE_CONFIG = NetworkConfig(maxRetries = 0)
    }
}
