package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.saveable.SaveableStateHolder
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.ViewModelStoreProvider
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner

/**
 * The conversation screen's ViewModelStoreProvider. Each component creates its own
 * ViewModelStoreOwner from it, so the screen never has to know which ViewModels exist.
 * Null outside a conversation screen (e.g. when a component is rendered on its own in tests).
 */
internal val LocalConversationViewModelStoreProvider = compositionLocalOf<ViewModelStoreProvider?> { null }

/**
 * The conversation screen's SaveableStateHolder (`rememberSaveableStateHolder()`); it gives each
 * component its own saved state. Null outside a conversation screen.
 */
internal val LocalConversationSaveableStateHolder = compositionLocalOf<SaveableStateHolder?> { null }

/**
 * Runs [content] as the conversation component [key] (e.g. "input"), with that component's own
 * ViewModelStoreOwner.
 *
 * Every scoped owner of a ViewModelStoreProvider uses the current `LocalSavedStateRegistryOwner` for
 * its ViewModels' SavedStateHandles, and the handles are filed there by ViewModel key only. Sharing the
 * screen's registry, component handles would not be saved (when the screen already saves its own) or
 * would be restored into another component with the same ViewModel class. So the component is wrapped
 * in `SaveableStateProvider(key)`, which gives it its own registry, saved with the screen's state under
 * [key]: its SavedStateHandles (e.g. the input draft) survive process death and stay separate.
 *
 * [key] must be unique within the conversation and stable across process death.
 */
@Composable
internal fun ConversationComponentScope(
    key: String,
    content: @Composable (owner: ViewModelStoreOwner) -> Unit,
) {
    val provider = checkNotNull(LocalConversationViewModelStoreProvider.current) {
        "Conversation component '$key' must be used inside the conversation screen"
    }
    val holder = checkNotNull(LocalConversationSaveableStateHolder.current) {
        "Conversation component '$key' must be used inside the conversation screen"
    }
    holder.SaveableStateProvider(key) {
        // Reads the per-key LocalSavedStateRegistryOwner that SaveableStateProvider provides.
        val owner = rememberViewModelStoreOwner(key = key, provider = provider)
        content(owner)
    }
}
