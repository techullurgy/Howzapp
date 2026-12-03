package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item

import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.LocalConversationViewModelStoreProvider
import kotlinx.coroutines.flow.StateFlow
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.ParametersDefinition

/**
 * The contract of a message type's own ViewModel: the item's state, and one entry point for the
 * item's events. Each message type with behaviour has `XxxMessageUiState`, a sealed
 * `XxxMessageEvent`, an `XxxMessageViewModel` implementing this, a stateless `XxxMessageUiItem` and an
 * `XxxMessageItem` that binds the two. Types without behaviour (text, sticker, …) have no ViewModel.
 *
 * The ViewModel lives while its item is composed (it is cleared when the item scrolls away), so it
 * holds only what can be rebuilt; anything that must outlive it belongs in the database or a
 * conversation-scoped holder (see `ConversationAudioCoordinator`).
 */
internal interface MessageItemViewModel<S, E> {
    val state: StateFlow<S>
    fun onEvent(event: E)
}

/**
 * The item's ViewModel, created from the conversation's Koin scope and tied to this composition.
 * Null outside a conversation screen (previews, component tests): the item then renders from its
 * message alone and its events do nothing.
 */
@Composable
internal inline fun <reified VM : ViewModel> rememberMessageItemViewModel(
    messageId: String,
    noinline parameters: ParametersDefinition,
): VM? {
    if (LocalConversationViewModelStoreProvider.current == null) return null
    val owner = key(messageId) { rememberViewModelStoreOwner() }
    return koinViewModel<VM>(viewModelStoreOwner = owner, parameters = parameters)
}
