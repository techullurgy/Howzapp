package com.techullurgy.howzapp.feature.status.presentation.api.screens

import androidx.compose.runtime.Composable
import com.techullurgy.howzapp.feature.status.presentation.api.StatusCreatorStart

interface IStatusEntryListScreen {
    /**
     * The status updates of the user's contacts; [onOpenStatus] gets the id of the tapped user,
     * [onCreateStatus] the creator mode the user picked (camera, text or voice).
     */
    @Composable operator fun invoke(
        onOpenStatus: (userId: String) -> Unit,
        onCreateStatus: (StatusCreatorStart) -> Unit,
    )
}
