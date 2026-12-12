package com.techullurgy.howzapp.feature.status.presentation.impl.entrylist

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techullurgy.howzapp.feature.status.presentation.api.screens.IStatusEntryListScreen
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.annotation.Factory
import com.techullurgy.howzapp.feature.status.presentation.api.StatusCreatorStart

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

    StatusEntryListScreenContent(
        state = state,
        onOpenStatus = onOpenStatus,
        onCreateStatus = onCreateStatus,
        onRetry = viewModel::onRetry,
        onDiscard = viewModel::onDiscard,
    )
}
