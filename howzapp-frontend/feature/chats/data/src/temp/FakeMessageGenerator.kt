package com.techullurgy.howzapp.feature.chats.data.temp

import com.techullurgy.howzapp.common.dto.MessageContentDto
import com.techullurgy.howzapp.common.dto.MessageDeliveryStatusDto
import com.techullurgy.howzapp.common.dto.MessageDto
import com.techullurgy.howzapp.common.responses.MessageHistoryResponse
import com.techullurgy.howzapp.feature.chats.data.repos.ConversationApi
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.PendingMessageAcks
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.MessageContent
import org.koin.core.annotation.Singleton
import kotlin.time.Clock

private const val INTERVAL_MS = 30 * 60 * 1000L // 30 minutes

@Singleton
class FakeMessageGenerator : ConversationApi {
    private val latestTimestamp: Long = Clock.System.now().toEpochMilliseconds()

    override fun getMessagesBefore(
        conversationId: String,
        loadKey: Long,
        loadSize: Int
    ): MessageHistoryResponse {
        val start = minOf(loadKey, latestTimestamp)

        val history = (1..loadSize).map { index ->
            val ts = start - index * INTERVAL_MS
            MessageDto(
                messageId = "msg_$ts",
                conversationId = conversationId,
                seqNo = index.toLong(),
                senderId = "",
                content = MessageContentDto.TextMessageDto("Message at $ts"),
                timestamp = ts,
                reactions = emptyList(),
                replyTo = null,
                forwarded = false,
                edited = false,
                starred = false,
                deleted = false,
                status = MessageDeliveryStatusDto.DELIVERED,
                isRead = null
            )
        }

        return MessageHistoryResponse(
            conversationId = conversationId,
            history = history
        )
    }

    override suspend fun syncHandshake(): Result<List<String>> = Result.success(emptyList())

    override suspend fun syncConversationFromServer(
        conversationId: String,
        lastSeqId: Long
    ): Result<List<ConversationMessage>> = Result.success(emptyList())

    override suspend fun sendPendingMessageAck(acks: PendingMessageAcks): Result<Unit> = Result.success(Unit)

    override suspend fun sendMessage(
        conversationId: String,
        batchId: String,
        payload: MessageContent
    ): Result<ConversationMessage> = Result.failure(UnsupportedOperationException("FakeMessageGenerator.sendMessage is not implemented"))
}
