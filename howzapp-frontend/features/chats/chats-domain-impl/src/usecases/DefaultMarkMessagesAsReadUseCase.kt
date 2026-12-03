package com.techullurgy.howzapp.feature.chats.domain.impl.usecases

import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageAcks
import com.techullurgy.howzapp.feature.chats.domain.api.models.PendingMessageAcks
import com.techullurgy.howzapp.feature.chats.domain.api.repositories.ConversationRepository
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.MarkMessagesAsReadUseCase
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Provided
import kotlin.uuid.Uuid

@Factory
internal class DefaultMarkMessagesAsReadUseCase(
    @Provided private val conversationRepository: ConversationRepository,
    private val newId: () -> String = { Uuid.random().toString() },
) : MarkMessagesAsReadUseCase {

    override suspend operator fun invoke(conversationId: String, upToSeqNo: Long) {
        val newlyRead = conversationRepository.markMessagesAsRead(conversationId, upToSeqNo)

        newlyRead.forEach { message ->
            val alreadyQueued = conversationRepository.isPendingAckAvailable(
                conversationId = conversationId,
                messageId = message.id.id,
                ack = MessageAcks.ReadReceipt
            )
            if (!alreadyQueued) {
                conversationRepository.savePendingMessageAck(
                    PendingMessageAcks(
                        id = newId(),
                        conversationId = conversationId,
                        messageId = message.id.id,
                        ack = MessageAcks.ReadReceipt
                    )
                )
            }
        }
    }
}
