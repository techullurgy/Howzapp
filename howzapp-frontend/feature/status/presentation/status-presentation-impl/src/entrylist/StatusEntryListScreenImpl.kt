package com.techullurgy.howzapp.feature.status.presentation.impl.entrylist

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techullurgy.howzapp.core.presentation.components.AppScaffold
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import com.techullurgy.howzapp.feature.status.presentation.api.screens.IStatusEntryListScreen
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.annotation.Factory
import com.techullurgy.howzapp.feature.status.presentation.api.StatusCreatorStart
import com.techullurgy.howzapp.feature.status.presentation.impl.entrylist.components.CreateStatusButtons
import com.techullurgy.howzapp.feature.status.presentation.impl.entrylist.components.StatusEntryListContent

@Factory
internal class IStatusEntryListScreenImpl : IStatusEntryListScreen {
    @Composable
    override operator fun invoke(
        onOpenStatus: (userId: String) -> Unit,
        onCreateStatus: (StatusCreatorStart) -> Unit,
    ) {
        StatusEntryListScreen(onOpenStatus, onCreateStatus)
    }
}

@Composable
internal fun StatusEntryListScreen(
    onOpenStatus: (userId: String) -> Unit,
    onCreateStatus: (StatusCreatorStart) -> Unit,
    viewModel: StatusEntryListViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    AppScaffold(
        containerColor = AppThemeProvider.colors.backgroundColor,
        floatingActionButton = { CreateStatusButtons(onCreate = onCreateStatus) },
        modifier = Modifier.fillMaxSize()
    ) {
        StatusEntryListContent(
            state = state,
            onOpenStatus = onOpenStatus,
            onCreateStatus = onCreateStatus,
            onRetry = viewModel::onRetry,
            onDiscard = viewModel::onDiscard,
            modifier = Modifier.padding(it)
        )
    }
}
