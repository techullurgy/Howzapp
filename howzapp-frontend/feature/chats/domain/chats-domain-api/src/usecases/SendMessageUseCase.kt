package com.techullurgy.howzapp.feature.chats.domain.api.usecases

import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageDraft

/**
 * Queues a message for sending: stores it in the outbox (with its uploads), where the outbox
 * observer picks it up in order. Returns the outbox entry id.
 * @throws IllegalArgumentException when the draft is empty (blank text, no images).
 */
interface SendMessageUseCase {
    suspend operator fun invoke(conversationId: String, draft: MessageDraft): String
}
