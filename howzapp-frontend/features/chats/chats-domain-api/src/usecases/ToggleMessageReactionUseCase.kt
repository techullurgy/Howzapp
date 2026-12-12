package com.techullurgy.howzapp.feature.chats.domain.api.usecases

/**
 * Toggles the signed-in user's [emoji] reaction on a message: adds it (replacing any other reaction
 * of theirs, one per user) or removes it if it is already theirs. Saved locally at once and queued
 * for the server. Returns the user's reaction afterwards (null when removed or not possible: the
 * message is unknown or deleted, or the signed-in user is not stored).
 */
interface ToggleMessageReactionUseCase {
    suspend operator fun invoke(conversationId: String, messageId: String, emoji: String): String?
}
