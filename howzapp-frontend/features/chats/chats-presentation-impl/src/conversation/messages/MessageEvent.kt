package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages

import androidx.compose.runtime.staticCompositionLocalOf
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.MessageUiItem

/**
 * What a user does to a message as a whole (its bubble, not its content): gestures every message
 * type shares, and the actions on an unsent message. Handled by [MessageInteractionsViewModel];
 * content-specific events (play a voice note, open a video, …) go to the item's own ViewModel.
 *
 * A new whole-message gesture (as double-tap to like was) is one more case here plus its handling in
 * [MessageInteractionsViewModel]; the list and the items do not grow new parameters.
 */
internal sealed interface MessageEvent {
    data class Tapped(val message: MessageUiItem) : MessageEvent
    data class LongPressed(val message: MessageUiItem) : MessageEvent
    /** Likes the message, or removes the like if it is already the user's reaction. */
    data class DoubleTapped(val message: MessageUiItem) : MessageEvent
    data class SwipedToReply(val message: MessageUiItem) : MessageEvent
    data class ReplyQuoteClicked(val replyToMessageId: String) : MessageEvent
    data class RetryPendingClicked(val outboxId: String) : MessageEvent
    data class DeletePendingClicked(val outboxId: String) : MessageEvent
}

/**
 * Where message components send [MessageEvent]s. The conversation screen provides its
 * [MessageInteractionsViewModel]; elsewhere (previews, component tests) events are dropped unless a
 * test provides its own sink.
 */
internal val LocalMessageEvents = staticCompositionLocalOf<(MessageEvent) -> Unit> { {} }
