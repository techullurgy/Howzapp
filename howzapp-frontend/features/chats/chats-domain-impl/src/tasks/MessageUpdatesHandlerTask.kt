package com.techullurgy.howzapp.feature.chats.domain.impl.tasks

import com.techullurgy.howzapp.feature.chats.domain.api.repositories.ConversationRepository

/**
 * A message was edited, deleted or reacted to on the server. If this device has it, re-fetch it;
 * otherwise drop the update, since the message arrives in its final state whenever it is synced.
 */
class MessageUpdatesHandlerTask(
    private val conversationRepository: ConversationRepository,
) {
    suspend operator fun invoke(conversationId: String, messageId: String) {
        val message = conversationRepository.findMessageInConversation(conversationId, messageId) ?: return
        conversationRepository.refreshMessage(conversationId, message.seqNo)
    }
}
