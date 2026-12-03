package com.techullurgy.howzapp.feature.chats.domain.impl.usecases

import com.techullurgy.howzapp.feature.chats.domain.api.repositories.ConversationRepository
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.ResolveMessageOffsetUseCase
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Provided

@Factory
internal class DefaultResolveMessageOffsetUseCase(
    @Provided private val conversationRepository: ConversationRepository
) : ResolveMessageOffsetUseCase {
    override suspend operator fun invoke(conversationId: String, messageId: String): Int? {
        return conversationRepository.resolveMessageOffset(conversationId, messageId)
    }
}
