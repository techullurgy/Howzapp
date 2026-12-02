package com.techullurgy.howzapp.feature.chats.di

import com.techullurgy.howzapp.feature.chats.data.di.ChatDataModule
import com.techullurgy.howzapp.feature.chats.domain.impl.di.ChatDomainModule
import com.techullurgy.howzapp.feature.chats.presentation.impl.di.ChatPresentationModule
import com.techullurgy.howzapp.feature.chats.presentation.impl.di.chatConversationScopeModule
import com.techullurgy.howzapp.feature.chats.presentation.impl.di.chatNavigationModule
import com.techullurgy.howzapp.feature.users.data.di.UsersDataModule
import com.techullurgy.howzapp.feature.users.domain.impl.di.UsersDomainModule
import org.koin.core.annotation.Module
import org.koin.dsl.koinConfiguration
import org.koin.plugin.module.dsl.module

@Module(
    includes = [
        ChatDomainModule::class,
        ChatDataModule::class,
        ChatPresentationModule::class,
        // The chat screens resolve senders through the users feature.
        UsersDomainModule::class,
        UsersDataModule::class,
    ]
)
internal class ChatFeatureModule

val chatFeatureConfiguration = koinConfiguration {
    module<ChatFeatureModule>()
    modules(chatNavigationModule, chatConversationScopeModule)
}
