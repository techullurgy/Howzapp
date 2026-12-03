package com.techullurgy.howzapp.feature.profile.presentation.impl.editprofile

import androidx.compose.runtime.Composable
import com.techullurgy.howzapp.feature.profile.presentation.api.screens.IEditProfileScreen
import org.koin.core.annotation.Factory

@Factory
internal class IEditProfileScreenImpl : IEditProfileScreen {
    @Composable
    override operator fun invoke(onBack: () -> Unit) = EditProfileScreen(onBack)
}
