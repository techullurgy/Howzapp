package com.techullurgy.howzapp.feature.status.presentation.impl.entrylist.components

import com.techullurgy.howzapp.feature.status.presentation.api.StatusCreatorStart
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.feature.status.presentation.impl.entrylist.MyStatusUi
import com.techullurgy.howzapp.feature.status.presentation.impl.entrylist.StatusEntryListUiState
import com.techullurgy.howzapp.feature.status.presentation.impl.preview.StatusPreview

/**
 * The status list, stateless (the create buttons are the screen's floating action buttons): own row first, then "Recent updates" (unseen) and "Viewed updates"
 * (seen); a section without users is left out. Nothing is drawn while loading.
 */
@Composable
internal fun StatusEntryListContent(
    state: StatusEntryListUiState,
    onOpenStatus: (userId: String) -> Unit,
    onCreateStatus: (StatusCreatorStart) -> Unit,
    onRetry: (outboxId: String) -> Unit,
    onDiscard: (outboxId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state.isLoading) return

    LazyColumn(modifier = modifier.fillMaxSize()) {
        item(key = "mine") {
            MyStatusRow(
                mine = state.mine,
                // Own statuses when there are any, else straight to making one.
                onOpen = { state.mine.entry?.let { onOpenStatus(it.userId) } ?: onCreateStatus(StatusCreatorStart.CAMERA) },
                onRetry = onRetry,
                onDiscard = onDiscard
            )
        }

        if (state.recent.isNotEmpty()) {
            item(key = "recent_header") { StatusSectionHeader("Recent updates") }
            items(state.recent, key = { "recent_${it.userId}" }) { entry ->
                StatusEntryRow(entry, onClick = { onOpenStatus(entry.userId) })
            }
        }

        if (state.viewed.isNotEmpty()) {
            item(key = "viewed_header") { StatusSectionHeader("Viewed updates") }
            items(state.viewed, key = { "viewed_${it.userId}" }) { entry ->
                StatusEntryRow(entry, onClick = { onOpenStatus(entry.userId) })
            }
        }
    }
}

private class StatusEntryListContentPreviewProvider : PreviewParameterProvider<StatusEntryListUiState> {
    override val values = sequenceOf(
        StatusEntryListUiState(isLoading = true),
        StatusEntryListUiState(isLoading = false), // nobody has a status
        StatusEntryListUiState(
            isLoading = false,
            mine = MyStatusUi(entry = StatusPreview.entryMine),
            recent = listOf(StatusPreview.entryUnseen, StatusPreview.entryPartlySeen),
            viewed = listOf(StatusPreview.entrySeen, StatusPreview.entryLongName),
        ),
        StatusEntryListUiState(isLoading = false, viewed = listOf(StatusPreview.entrySeen)),
    )
}

@Preview
@Composable
private fun StatusEntryListContentPreview(@PreviewParameter(StatusEntryListContentPreviewProvider::class) state: StatusEntryListUiState) {
    AppPreview { StatusEntryListContent(state, onOpenStatus = {}, onCreateStatus = {}, onRetry = {}, onDiscard = {}) }
}
