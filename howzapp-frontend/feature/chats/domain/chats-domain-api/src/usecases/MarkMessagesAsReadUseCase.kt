package com.techullurgy.howzapp.feature.chats.domain.api.usecases

/**
 * The user has seen the conversation up to [upToSeqNo]: marks those incoming messages read and
 * queues a read receipt for each one that was unread (sent by the pending-acks observer).
 */
interface MarkMessagesAsReadUseCase {
    suspend operator fun invoke(conversationId: String, upToSeqNo: Long)
}
