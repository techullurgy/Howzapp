package com.techullurgy.howzapp.feature.auth.presentation.impl.signin

import androidx.compose.runtime.Composable
import com.techullurgy.howzapp.feature.auth.presentation.api.screens.IAuthScreen
import org.koin.core.annotation.Factory

@Factory
internal class IAuthScreenImpl : IAuthScreen {
    @Composable
    override operator fun invoke() = SignInScreen()
}
