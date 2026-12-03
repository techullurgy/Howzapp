package com.techullurgy.howzapp.feature.status.di

import com.techullurgy.howzapp.feature.status.data.di.StatusDataModule
import com.techullurgy.howzapp.feature.status.domain.impl.di.StatusDomainModule
import com.techullurgy.howzapp.feature.status.presentation.impl.di.StatusPresentationModule
import com.techullurgy.howzapp.feature.status.presentation.impl.di.statusNavigationModule
import org.koin.core.annotation.Module
import org.koin.dsl.koinConfiguration
import org.koin.plugin.module.dsl.module

@Module(
    includes = [
        StatusDomainModule::class,
        StatusDataModule::class,
        StatusPresentationModule::class,
    ]
)
internal class StatusFeatureModule

val statusFeatureConfiguration = koinConfiguration {
    module<StatusFeatureModule>()
    modules(statusNavigationModule)
}
