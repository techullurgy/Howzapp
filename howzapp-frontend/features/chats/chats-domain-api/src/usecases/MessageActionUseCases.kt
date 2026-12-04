package com.techullurgy.howzapp.feature.chats.domain.api.usecases

import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageActionResult
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageRef
import kotlinx.coroutines.flow.Flow

/** Edits your own text message (the text is trimmed and must not be blank). */
interface EditMessageUseCase {
    suspend operator fun invoke(message: MessageRef, text: String): MessageActionResult
}

/** Deletes your own messages for everyone, one by one; stops at the first failure. */
interface DeleteMessagesUseCase {
    suspend operator fun invoke(messages: List<MessageRef>): MessageActionResult
}

/**
 * Stars or unstars messages for yourself: shown at once and queued, so it reaches the server when it can (retried
 * after a lost connection; a refusal puts the stored star back).
 */
interface StarMessagesUseCase {
    suspend operator fun invoke(messages: List<MessageRef>, starred: Boolean): MessageActionResult
}

/**
 * Sets your choices in a poll (empty removes your vote): shown at once and queued like a star. Fails only for a poll
 * that is closed or not stored.
 */
interface VotePollUseCase {
    suspend operator fun invoke(message: MessageRef, optionIds: List<String>): MessageActionResult
}

/** A conversation's starred messages, newest first. */
interface ObserveStarredMessagesUseCase {
    operator fun invoke(conversationId: String): Flow<List<ConversationMessage>>
}

/** Deletes messages for yourself only: gone from this device at once, from your other devices once the server has it. */
interface DeleteMessagesForMeUseCase {
    suspend operator fun invoke(messages: List<MessageRef>)
}

/** The sender closes their poll: the votes stay, no more are taken. */
interface ClosePollUseCase {
    suspend operator fun invoke(message: MessageRef): MessageActionResult
}

/**
 * The sender changes their open poll's question and options (within the edit window): options with an id keep their
 * votes, new ones are added, missing ones are removed. Titles are trimmed; 2..12 distinct, non-empty ones.
 */
interface EditPollUseCase {
    suspend operator fun invoke(
        message: MessageRef,
        question: String,
        options: List<com.techullurgy.howzapp.feature.chats.domain.api.models.PollOptionEdit>,
    ): MessageActionResult
}

/** A stored message, e.g. to fill the poll editor. */
interface FindMessageUseCase {
    suspend operator fun invoke(conversationId: String, messageId: String): ConversationMessage?
}
