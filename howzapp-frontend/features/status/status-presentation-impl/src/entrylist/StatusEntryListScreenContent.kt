package com.techullurgy.howzapp.feature.status.presentation.impl.entrylist

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.techullurgy.howzapp.core.presentation.components.AppScaffold
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import com.techullurgy.howzapp.feature.status.presentation.api.StatusCreatorStart
import com.techullurgy.howzapp.feature.status.presentation.impl.entrylist.components.CreateStatusButtons
import com.techullurgy.howzapp.feature.status.presentation.impl.entrylist.components.StatusEntryListContent

/**
 * The whole status list screen, stateless: the list with the create buttons as floating action
 * buttons. [StatusEntryListScreen] binds it to [StatusEntryListViewModel]; screen previews draw it
 * directly (`screenpreviews/StatusEntryListScreenPreview.kt`).
 */
@Composable
internal fun StatusEntryListScreenContent(
    state: StatusEntryListUiState,
    onOpenStatus: (userId: String) -> Unit,
    onCreateStatus: (StatusCreatorStart) -> Unit,
    onRetry: (outboxId: String) -> Unit,
    onDiscard: (outboxId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    AppScaffold(
        containerColor = AppThemeProvider.colors.backgroundColor,
        floatingActionButton = { CreateStatusButtons(onCreate = onCreateStatus) },
        modifier = modifier.fillMaxSize()
    ) {
        StatusEntryListContent(
            state = state,
            onOpenStatus = onOpenStatus,
            onCreateStatus = onCreateStatus,
            onRetry = onRetry,
            onDiscard = onDiscard,
            modifier = Modifier.padding(it)
        )
    }
}
