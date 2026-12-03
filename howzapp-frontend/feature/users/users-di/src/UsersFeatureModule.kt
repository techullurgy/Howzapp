package com.techullurgy.howzapp.feature.users.di

import com.techullurgy.howzapp.feature.users.data.di.UsersDataModule
import com.techullurgy.howzapp.feature.users.domain.impl.di.UsersDomainModule
import org.koin.core.annotation.Module
import org.koin.dsl.koinConfiguration
import org.koin.plugin.module.dsl.module

@Module(includes = [UsersDomainModule::class, UsersDataModule::class])
internal class UsersFeatureModule

/** The users feature, included once by the root DI (chats, status and profile only use its domain API). */
val usersFeatureConfiguration = koinConfiguration {
    module<UsersFeatureModule>()
}
