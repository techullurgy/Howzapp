package com.techullurgy.howzapp.feature.profile.presentation.api.screens

import androidx.compose.runtime.Composable

interface IEditProfileScreen {
    /** Edit name, about and photo; [onBack] also runs after a successful save. */
    @Composable operator fun invoke(onBack: () -> Unit)
}
