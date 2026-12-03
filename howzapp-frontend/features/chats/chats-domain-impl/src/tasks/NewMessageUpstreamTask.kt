package com.techullurgy.howzapp.feature.chats.domain.impl.tasks

import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageOutboxEntry
import com.techullurgy.howzapp.feature.chats.domain.api.repositories.ConversationRepository


class NewMessageUpstreamTask(
    private val conversationRepository: ConversationRepository
) {
    /**
     * Try to Promote to Original Message with SENT Status.
     * Throws when the send fails, so the caller can retry and must not mark the entry complete.
     */
    suspend operator fun invoke(entry: MessageOutboxEntry) {
        val sent = conversationRepository.sendMessage(entry.conversationId, entry.batchId, entry.payload, entry.replyTo)
            .getOrThrow()
        conversationRepository.saveMessages(listOf(sent))
    }
}