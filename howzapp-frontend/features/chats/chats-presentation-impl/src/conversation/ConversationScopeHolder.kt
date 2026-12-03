package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation

import androidx.lifecycle.ViewModel
import org.koin.core.Koin
import org.koin.core.scope.Scope
import com.techullurgy.howzapp.feature.chats.presentation.impl.di.conversationScopeModule

/**
 * Owns the conversation's Koin [ConversationScope] for as long as the conversation's ViewModels
 * live: it sits in the same ViewModelStoreProvider, so the scope survives configuration changes
 * and is closed only when the screen really leaves. Closing it releases the audio player
 * (see conversationScopeModule).
 */
internal class ConversationScopeHolder(
    koin: Koin,
    conversationId: String,
) : ViewModel() {

    val scope: Scope = koin.getOrCreateScope<ConversationScope>(scopeId(conversationId))

    override fun onCleared() {
        if (!scope.closed) scope.close()
    }

    companion object {
        fun scopeId(conversationId: String): String = "conversation_$conversationId"
    }
}
