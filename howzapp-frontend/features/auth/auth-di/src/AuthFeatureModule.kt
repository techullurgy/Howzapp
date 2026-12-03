package com.techullurgy.howzapp.feature.auth.di

import com.techullurgy.howzapp.feature.auth.data.di.AuthDataModule
import com.techullurgy.howzapp.feature.auth.domain.impl.di.AuthDomainModule
import com.techullurgy.howzapp.feature.auth.presentation.impl.di.AuthPresentationModule
import org.koin.core.annotation.Module
import org.koin.dsl.koinConfiguration
import org.koin.plugin.module.dsl.module

@Module(includes = [AuthDomainModule::class, AuthDataModule::class, AuthPresentationModule::class])
internal class AuthFeatureModule

/** The auth feature: sign-in screen, session state and sign-out. Its screen is shown by the app shell, not a route. */
val authFeatureConfiguration = koinConfiguration {
    module<AuthFeatureModule>()
}
