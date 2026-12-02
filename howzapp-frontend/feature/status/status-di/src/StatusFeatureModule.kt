package com.techullurgy.howzapp.feature.status.di

import com.techullurgy.howzapp.feature.status.data.di.StatusDataModule
import com.techullurgy.howzapp.feature.status.domain.impl.di.StatusDomainModule
import com.techullurgy.howzapp.feature.status.presentation.impl.di.StatusPresentationModule
import com.techullurgy.howzapp.feature.status.presentation.impl.di.statusNavigationModule
import com.techullurgy.howzapp.feature.users.data.di.UsersDataModule
import com.techullurgy.howzapp.feature.users.domain.impl.di.UsersDomainModule
import org.koin.core.annotation.Module
import org.koin.dsl.koinConfiguration
import org.koin.plugin.module.dsl.module

@Module(
    includes = [
        StatusDomainModule::class,
        StatusDataModule::class,
        StatusPresentationModule::class,
        // Status owners are resolved through the users feature.
        UsersDomainModule::class,
        UsersDataModule::class,
    ]
)
internal class StatusFeatureModule

val statusFeatureConfiguration = koinConfiguration {
    module<StatusFeatureModule>()
    modules(statusNavigationModule)
}
