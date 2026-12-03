package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.ViewModelStoreProvider
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner

/**
 * The conversation screen's ViewModelStoreProvider. Each component creates its own
 * ViewModelStoreOwner from it, so the screen never has to know which ViewModels exist.
 * Null outside a conversation screen (e.g. when a component is rendered on its own in tests).
 */
internal val LocalConversationViewModelStoreProvider = compositionLocalOf<ViewModelStoreProvider?> { null }

/** A ViewModelStoreOwner for one component of the conversation screen, or null outside one. */
@Composable
internal fun rememberConversationViewModelStoreOwner(key: String): ViewModelStoreOwner? {
    val provider = LocalConversationViewModelStoreProvider.current ?: return null
    return rememberViewModelStoreOwner(provider = provider, key = key)
}
