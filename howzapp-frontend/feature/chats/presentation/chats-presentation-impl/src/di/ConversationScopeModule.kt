package com.techullurgy.howzapp.feature.chats.presentation.impl.di

import MediaPlayerWrapper
import org.koin.core.module.Module
import org.koin.dsl.module
import org.koin.dsl.onClose
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.ConversationAudioCoordinator
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.ConversationScope
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.createSpeechPlayer

/**
 * ConversationScope definitions that need a close hook, which Koin annotations cannot express.
 * The audio coordinator releases its player, if it holds one, when the scope closes.
 */
internal fun conversationScopeModule(
    playerFactory: () -> MediaPlayerWrapper = ::createSpeechPlayer,
): Module = module {
    scope<ConversationScope> {
        scoped { ConversationAudioCoordinator(playerFactory) } onClose { it?.release() }
    }
}

val chatConversationScopeModule: Module = conversationScopeModule()
