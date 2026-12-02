package com.techullurgy.howzapp.feature.chats.presentation.impl.di

import MediaPlayerWrapper
import com.techullurgy.howzapp.feature.chats.presentation.impl.screens.ConversationAudioCoordinator
import com.techullurgy.howzapp.feature.chats.presentation.impl.screens.ConversationScope
import com.techullurgy.howzapp.feature.chats.presentation.impl.screens.createSpeechPlayer
import org.koin.core.module.Module
import org.koin.dsl.module
import org.koin.dsl.onClose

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
