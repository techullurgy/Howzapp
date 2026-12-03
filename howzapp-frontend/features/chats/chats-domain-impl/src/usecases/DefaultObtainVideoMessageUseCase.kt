package com.techullurgy.howzapp.feature.chats.domain.impl.usecases

import com.techullurgy.howzapp.feature.chats.domain.api.models.content.VideoMessage
import com.techullurgy.howzapp.feature.chats.domain.api.repositories.ConversationRepository
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.ObtainVideoMessageUseCase
import org.koin.core.annotation.Factory

@Factory
internal class DefaultObtainVideoMessageUseCase(
    private val conversationRepository: ConversationRepository
) : ObtainVideoMessageUseCase {
    override suspend fun invoke(conversationId: String, messageId: String): VideoMessage? {
        val message = conversationRepository.findMessageInConversation(conversationId, messageId) ?: return null
        return if (message.deleted) null else message.content as? VideoMessage
    }
}
