package com.techullurgy.howzapp.feature.profile.presentation.impl.setup

import androidx.compose.runtime.Composable
import com.techullurgy.howzapp.feature.profile.presentation.api.screens.IProfileSetupScreen
import org.koin.core.annotation.Factory

@Factory
internal class IProfileSetupScreenImpl : IProfileSetupScreen {
    @Composable
    override operator fun invoke() = ProfileSetupScreen()
}
