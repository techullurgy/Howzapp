package com.techullurgy.howzapp.feature.profile.di

import com.techullurgy.howzapp.feature.profile.data.di.ProfileDataModule
import com.techullurgy.howzapp.feature.profile.domain.impl.di.ProfileDomainModule
import com.techullurgy.howzapp.feature.profile.presentation.impl.di.ProfilePresentationModule
import com.techullurgy.howzapp.feature.profile.presentation.impl.di.profileNavigationModule
import org.koin.core.annotation.Module
import org.koin.dsl.koinConfiguration
import org.koin.plugin.module.dsl.module

@Module(includes = [ProfileDomainModule::class, ProfileDataModule::class, ProfilePresentationModule::class])
internal class ProfileFeatureModule

/** The profile feature: Settings tab, profile editor, privacy and the new user's profile setup. */
val profileFeatureConfiguration = koinConfiguration {
    module<ProfileFeatureModule>()
    modules(profileNavigationModule)
}
