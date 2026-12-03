package com.techullurgy.howzapp.feature.chats.domain.api.usecases

/**
 * Queues a failed or cancelled unsent message to be sent again, before the messages queued after it.
 * Returns false when the message is not in a failed or cancelled state.
 */
interface RetryFailedOutboxMessageUseCase {
    suspend operator fun invoke(outboxId: String): Boolean
}
