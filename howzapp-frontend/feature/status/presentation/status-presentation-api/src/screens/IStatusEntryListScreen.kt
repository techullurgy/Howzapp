package com.techullurgy.howzapp.feature.status.presentation.api.screens

import androidx.compose.runtime.Composable

interface IStatusEntryListScreen {
    /** The status updates of the user's contacts; [onOpenStatus] gets the id of the tapped user. */
    @Composable operator fun invoke(onOpenStatus: (userId: String) -> Unit)
}
