package com.techullurgy.howzapp.feature.chats.presentation.impl.di

import com.techullurgy.howzapp.feature.chats.presentation.api.screens.ICreatePollScreen
import com.techullurgy.howzapp.feature.chats.presentation.api.screens.IStarredMessagesScreen
import com.techullurgy.howzapp.feature.chats.presentation.api.screens.IAddGroupMembersScreen
import com.techullurgy.howzapp.feature.chats.presentation.api.screens.IGroupInfoScreen
import com.techullurgy.howzapp.feature.chats.presentation.api.screens.INewGroupScreen
import com.techullurgy.howzapp.core.navigation.TopLevelDestination
import com.techullurgy.howzapp.feature.chats.presentation.api.ChatRoute
import com.techullurgy.howzapp.feature.chats.presentation.api.screens.IConversationListScreen
import com.techullurgy.howzapp.feature.chats.presentation.api.screens.IConversationScreen
import com.techullurgy.howzapp.feature.chats.presentation.api.screens.IVideoMessagePlayerScreen
import com.techullurgy.howzapp.core.navigation.LocalAppNavigator
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.dsl.module
import org.koin.dsl.navigation3.navigation

@OptIn(KoinExperimentalAPI::class)
val chatNavigationModule = module {
    // The Chats tab.
    navigation<ChatRoute.ConversationListRoute>(metadata = TopLevelDestination.applyAsDestination()) {
        val navigator = LocalAppNavigator.current
        get<IConversationListScreen>().invoke(
            onOpenConversation = { navigator.navigate(ChatRoute.ConversationRoute(it)) },
            onNewGroup = { navigator.navigate(ChatRoute.NewGroupRoute) }
        )
    }
    navigation<ChatRoute.ConversationRoute> {
        val navigator = LocalAppNavigator.current
        get<IConversationScreen>().invoke(
            conversationId = it.conversationId,
            onOpenVideo = { messageId ->
                navigator.navigate(ChatRoute.VideoMessagePlayerRoute(it.conversationId, messageId))
            },
            onOpenGroupInfo = { navigator.navigate(ChatRoute.GroupInfoRoute(it.conversationId)) },
            onOpenStarredMessages = { navigator.navigate(ChatRoute.StarredMessagesRoute(it.conversationId)) },
            onCreatePoll = { navigator.navigate(ChatRoute.CreatePollRoute(it.conversationId)) },
            onEditPoll = { messageId -> navigator.navigate(ChatRoute.CreatePollRoute(it.conversationId, messageId)) }
        )
    }
    navigation<ChatRoute.StarredMessagesRoute> {
        val navigator = LocalAppNavigator.current
        get<IStarredMessagesScreen>().invoke(conversationId = it.conversationId, onBack = navigator::goBack)
    }
    navigation<ChatRoute.CreatePollRoute> {
        val navigator = LocalAppNavigator.current
        get<ICreatePollScreen>().invoke(conversationId = it.conversationId, editMessageId = it.editMessageId, onClose = navigator::goBack)
    }
    navigation<ChatRoute.NewGroupRoute> {
        val navigator = LocalAppNavigator.current
        get<INewGroupScreen>().invoke(
            onClose = navigator::goBack,
            // The new group replaces this screen: back from it returns to the list.
            onCreated = { conversationId ->
                navigator.goBack()
                navigator.navigate(ChatRoute.ConversationRoute(conversationId))
            }
        )
    }
    navigation<ChatRoute.GroupInfoRoute> {
        val navigator = LocalAppNavigator.current
        get<IGroupInfoScreen>().invoke(
            conversationId = it.conversationId,
            onBack = navigator::goBack,
            onAddMembers = { navigator.navigate(ChatRoute.AddGroupMembersRoute(it.conversationId)) }
        )
    }
    navigation<ChatRoute.AddGroupMembersRoute> {
        val navigator = LocalAppNavigator.current
        get<IAddGroupMembersScreen>().invoke(conversationId = it.conversationId, onClose = navigator::goBack)
    }
    navigation<ChatRoute.VideoMessagePlayerRoute> {
        val navigator = LocalAppNavigator.current
        get<IVideoMessagePlayerScreen>().invoke(
            conversationId = it.conversationId,
            messageId = it.messageId,
            onClose = navigator::goBack
        )
    }
}