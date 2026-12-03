package com.techullurgy.howzapp.feature.chats.presentation.impl.di

import com.techullurgy.howzapp.core.navigation.TopLevelDestination
import com.techullurgy.howzapp.feature.chats.presentation.api.ChatRoute
import com.techullurgy.howzapp.feature.chats.presentation.api.screens.IConversationListScreen
import com.techullurgy.howzapp.feature.chats.presentation.api.screens.IConversationScreen
import com.techullurgy.howzapp.feature.chats.presentation.api.screens.IVideoMessagePlayerScreen
import com.techullurgy.howzapp.core.navigation.AppNavKey
import com.techullurgy.howzapp.core.navigation.Navigator
import org.koin.compose.koinInject
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.dsl.module
import org.koin.dsl.navigation3.navigation

@OptIn(KoinExperimentalAPI::class)
val chatNavigationModule = module {
    // The Chats tab.
    navigation<ChatRoute.ConversationListRoute>(metadata = TopLevelDestination.applyAsDestination()) {
        val navigator = koinInject<Navigator<AppNavKey>>()
        get<IConversationListScreen>().invoke(
            onOpenConversation = { navigator.navigate(ChatRoute.ConversationRoute(it)) }
        )
    }
    navigation<ChatRoute.ConversationRoute> {
        val navigator = koinInject<Navigator<AppNavKey>>()
        get<IConversationScreen>().invoke(
            conversationId = it.conversationId,
            onOpenVideo = { messageId ->
                navigator.navigate(ChatRoute.VideoMessagePlayerRoute(it.conversationId, messageId))
            }
        )
    }
    navigation<ChatRoute.VideoMessagePlayerRoute> {
        val navigator = koinInject<Navigator<AppNavKey>>()
        get<IVideoMessagePlayerScreen>().invoke(
            conversationId = it.conversationId,
            messageId = it.messageId,
            onClose = navigator::goBack
        )
    }
}