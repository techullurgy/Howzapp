package com.techullurgy.howzapp.feature.chats.domain.impl.usecases

import com.techullurgy.howzapp.feature.chats.domain.api.repositories.ConversationRepository
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.RetryFailedOutboxMessageUseCase
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Provided

@Factory
internal class DefaultRetryFailedOutboxMessageUseCase(
    @Provided private val conversationRepository: ConversationRepository
) : RetryFailedOutboxMessageUseCase {
    override suspend operator fun invoke(outboxId: String): Boolean {
        return conversationRepository.retryFailedOutboxEntry(outboxId)
    }
}
