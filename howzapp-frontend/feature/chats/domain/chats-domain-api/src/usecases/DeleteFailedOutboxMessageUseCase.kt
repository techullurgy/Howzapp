package com.techullurgy.howzapp.feature.chats.domain.api.usecases

/**
 * Deletes a failed or cancelled unsent message, unblocking the messages queued after it.
 * Returns false when the message is not in a failed or cancelled state.
 */
interface DeleteFailedOutboxMessageUseCase {
    suspend operator fun invoke(outboxId: String): Boolean
}
