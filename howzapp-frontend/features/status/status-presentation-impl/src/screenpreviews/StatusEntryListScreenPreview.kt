package com.techullurgy.howzapp.feature.status.presentation.impl.screenpreviews

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import com.techullurgy.howzapp.core.presentation.preview.ScreenPreview
import com.techullurgy.howzapp.core.presentation.preview.ScreenPreviewCase
import com.techullurgy.howzapp.core.presentation.preview.ScreenPreviewParameterProvider
import com.techullurgy.howzapp.feature.status.presentation.impl.entrylist.MyStatusUi
import com.techullurgy.howzapp.feature.status.presentation.impl.entrylist.PendingStatusUi
import com.techullurgy.howzapp.feature.status.presentation.impl.entrylist.StatusEntryListScreenContent
import com.techullurgy.howzapp.feature.status.presentation.impl.entrylist.StatusEntryListUiState
import com.techullurgy.howzapp.feature.status.presentation.impl.preview.StatusPreview

/** Every state of the status list screen (the Status tab). */
internal class StatusEntryListScreenStates : ScreenPreviewParameterProvider<StatusEntryListUiState>() {
    private val contacts = StatusEntryListUiState(
        isLoading = false,
        recent = listOf(StatusPreview.entryUnseen, StatusPreview.entryPartlySeen),
        viewed = listOf(StatusPreview.entrySeen, StatusPreview.entryLongName),
    )

    private fun pending(kind: String, percent: Int?, failed: Boolean = false) =
        PendingStatusUi(outboxId = "outbox_1", kind = kind, progressPercent = percent, failed = failed)

    override val cases = listOf(
        "Loading" shows StatusEntryListUiState(isLoading = true),
        "No updates" shows StatusEntryListUiState(isLoading = false),
        "Recent and viewed updates" shows contacts,
        "Own status and contacts" shows contacts.copy(mine = MyStatusUi(entry = StatusPreview.entryMine)),
        "Only viewed updates" shows StatusEntryListUiState(isLoading = false, viewed = listOf(StatusPreview.entrySeen)),
        "Only own status" shows StatusEntryListUiState(isLoading = false, mine = MyStatusUi(entry = StatusPreview.entryMine)),
        "Posting a photo (40%)" shows contacts.copy(mine = MyStatusUi(pending = pending("photo", 40))),
        "Posting a text" shows contacts.copy(mine = MyStatusUi(pending = pending("text", null))),
        "Posting a voice status over an own status" shows contacts.copy(
            mine = MyStatusUi(entry = StatusPreview.entryMine, pending = pending("audio", 75))
        ),
        "Video failed to post" shows contacts.copy(mine = MyStatusUi(pending = pending("video", null, failed = true))),
    )
}

@Preview
@Composable
private fun StatusEntryListScreenPreview(
    @PreviewParameter(StatusEntryListScreenStates::class) case: ScreenPreviewCase<StatusEntryListUiState>,
) = StatusEntryListScreenPreviewBody(case)

/** Draws one case; used by the `@Preview` and by `ScreenPreviewsRenderTest`. */
@Composable
internal fun StatusEntryListScreenPreviewBody(case: ScreenPreviewCase<StatusEntryListUiState>) {
    ScreenPreview(case) { state ->
        StatusEntryListScreenContent(
            state = state,
            onOpenStatus = {},
            onCreateStatus = {},
            onRetry = {},
            onDiscard = {},
        )
    }
}
