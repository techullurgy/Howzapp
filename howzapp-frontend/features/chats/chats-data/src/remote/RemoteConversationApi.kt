@file:Suppress("unused")

package com.techullurgy.howzapp.feature.chats.data.remote

import com.techullurgy.howzapp.common.requests.PollOptionEditDto
import com.techullurgy.howzapp.common.requests.EditPollRequest
import com.techullurgy.howzapp.common.requests.ClosePollRequest
import com.techullurgy.howzapp.common.requests.PollVoteRequest
import com.techullurgy.howzapp.common.requests.StarMessageRequest
import com.techullurgy.howzapp.common.requests.DeleteMessageRequest
import com.techullurgy.howzapp.common.requests.EditMessageRequest
import com.techullurgy.howzapp.common.requests.AddParticipantRequest
import com.techullurgy.howzapp.common.requests.UpdateGroupRequest
import com.techullurgy.howzapp.common.requests.CreateGroupRequest
import com.techullurgy.howzapp.common.dto.ConversationDto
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
import com.techullurgy.howzapp.feature.chats.data.mappers.toConversation
import com.techullurgy.howzapp.feature.chats.data.mappers.toConversationMessage
import com.techullurgy.howzapp.feature.chats.data.mappers.toMessageContentDto
import com.techullurgy.howzapp.feature.chats.data.repos.ConversationApi
import com.techullurgy.howzapp.feature.chats.domain.api.models.Conversation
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

    override suspend fun fetchConversation(conversationId: String): Result<Conversation> = with(networkRequest) {
        safeNetworkFlow<ConversationDto>(
            params = NetworkRequestParams.WithoutBody(
                url = ConversationApiRoutes.conversation(conversationId),
                method = NetworkRequestMethod.GET
            ),
            config = READ_CONFIG
        ).first()
    }.map { it.toConversation() }

    override suspend fun createGroup(title: String, participantIds: List<String>, avatarUrl: String?): Result<Conversation> =
        post<CreateGroupRequest, ConversationDto>(
            url = ConversationApiRoutes.CREATE_GROUP,
            body = CreateGroupRequest(title = title, participantIds = participantIds, avatarUrl = avatarUrl),
            config = WRITE_CONFIG
        ).map { it.toConversation() }

    override suspend fun updateGroup(conversationId: String, title: String?, avatarUrl: String?): Result<Conversation> =
        request<UpdateGroupRequest, ConversationDto>(
            url = ConversationApiRoutes.group(conversationId),
            method = NetworkRequestMethod.PATCH,
            body = UpdateGroupRequest(title = title, avatarUrl = avatarUrl),
        ).map { it.toConversation() }

    override suspend fun addParticipant(conversationId: String, userId: String): Result<Unit> = post(
        url = ConversationApiRoutes.participants(conversationId),
        body = AddParticipantRequest(userId),
        config = WRITE_CONFIG
    )

    override suspend fun removeParticipant(conversationId: String, userId: String): Result<Unit> =
        withoutBody(ConversationApiRoutes.participant(conversationId, userId), NetworkRequestMethod.DELETE)

    override suspend fun setAdmin(conversationId: String, userId: String, admin: Boolean): Result<Unit> =
        withoutBody(
            url = ConversationApiRoutes.admin(conversationId, userId),
            method = if (admin) NetworkRequestMethod.POST else NetworkRequestMethod.DELETE
        )

    override suspend fun editMessage(conversationId: String, messageId: String, text: String): Result<Unit> =
        request<EditMessageRequest, Unit>(
            url = ConversationApiRoutes.EDIT_MESSAGE,
            method = NetworkRequestMethod.PATCH,
            body = EditMessageRequest(conversationId, messageId, text),
        )

    override suspend fun deleteMessage(conversationId: String, messageId: String): Result<Unit> = post(
        url = ConversationApiRoutes.DELETE_MESSAGE,
        body = DeleteMessageRequest(conversationId, messageId),
        config = WRITE_CONFIG
    )

    override suspend fun starMessage(conversationId: String, messageId: String, starred: Boolean): Result<Unit> = post(
        url = ConversationApiRoutes.STAR_MESSAGE,
        body = StarMessageRequest(conversationId, messageId, starred),
        config = WRITE_CONFIG
    )

    override suspend fun deleteMessageForMe(conversationId: String, messageId: String): Result<Unit> = post(
        url = ConversationApiRoutes.DELETE_MESSAGE_FOR_ME,
        body = DeleteMessageRequest(conversationId, messageId),
        config = WRITE_CONFIG
    )

    override suspend fun closePoll(conversationId: String, messageId: String): Result<Unit> = post(
        url = ConversationApiRoutes.CLOSE_POLL,
        body = ClosePollRequest(conversationId, messageId),
        config = WRITE_CONFIG
    )

    override suspend fun editPoll(
        conversationId: String,
        messageId: String,
        question: String,
        options: List<PollOptionEditDto>,
    ): Result<Unit> = request<EditPollRequest, Unit>(
        url = ConversationApiRoutes.EDIT_POLL,
        method = NetworkRequestMethod.PATCH,
        body = EditPollRequest(conversationId, messageId, question, options),
    )

    override suspend fun votePoll(conversationId: String, messageId: String, optionIds: List<String>): Result<Unit> = post(
        url = ConversationApiRoutes.POLL_VOTE,
        body = PollVoteRequest(conversationId, messageId, optionIds),
        config = WRITE_CONFIG
    )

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

    private suspend inline fun <reified Body, reified Response : Any> request(
        url: String,
        method: NetworkRequestMethod,
        body: Body,
    ): Result<Response> = with(networkRequest) {
        safeNetworkFlow<Response>(
            params = NetworkRequestParams.WithBody(url = url, method = method, body = body),
            config = WRITE_CONFIG
        ).first()
    }

    private suspend fun withoutBody(url: String, method: NetworkRequestMethod): Result<Unit> = with(networkRequest) {
        safeNetworkFlow<Unit>(
            params = NetworkRequestParams.WithoutBody(url = url, method = method),
            config = WRITE_CONFIG
        ).first()
    }

    private companion object {
        const val SYNC_PAGE_SIZE = 100
        val READ_CONFIG = NetworkConfig(maxRetries = 2)
        val WRITE_CONFIG = NetworkConfig(maxRetries = 0)
    }
}
