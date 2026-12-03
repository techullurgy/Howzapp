package com.techullurgy.howzapp.feature.chats.domain.impl.usecases

import com.techullurgy.howzapp.feature.chats.domain.api.repositories.ConversationRepository
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.GetFirstUnreadOffsetUseCase
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Provided

@Factory
internal class DefaultGetFirstUnreadOffsetUseCase(
    @Provided private val conversationRepository: ConversationRepository
) : GetFirstUnreadOffsetUseCase {
    override suspend operator fun invoke(conversationId: String): Int? {
        return conversationRepository.getFirstUnreadOffset(conversationId)
    }
}
