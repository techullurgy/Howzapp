package com.techullurgy.howzapp.feature.chats.presentation.impl.screenpreviews

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import com.techullurgy.howzapp.core.presentation.preview.ScreenPreview
import com.techullurgy.howzapp.core.presentation.preview.ScreenPreviewCase
import com.techullurgy.howzapp.core.presentation.preview.ScreenPreviewParameterProvider
import com.techullurgy.howzapp.feature.chats.presentation.impl.starred.StarredMessageUi
import com.techullurgy.howzapp.feature.chats.presentation.impl.starred.StarredMessagesScreenContent
import com.techullurgy.howzapp.feature.chats.presentation.impl.starred.StarredMessagesUiState

/** Every state of the starred messages screen. */
internal class StarredMessagesScreenStates : ScreenPreviewParameterProvider<StarredMessagesUiState>() {
    private val items = listOf(
        StarredMessageUi("m3", 3, "Alice", "https://example.com/alice.jpg", "The door code is 4821", "Today"),
        StarredMessageUi("m2", 2, "You", null, "Photo", "Yesterday"),
        StarredMessageUi("m1", 1, "Bob", null, "Here is the address: 221B Baker Street, London. Ring twice, the bell is broken. ".repeat(3), "3 Dec"),
    )

    override val cases = listOf(
        "Loading" shows StarredMessagesUiState(),
        "None starred" shows StarredMessagesUiState(isLoading = false),
        "Starred messages" shows StarredMessagesUiState(isLoading = false, items = items),
        "Unstarring" shows StarredMessagesUiState(isLoading = false, items = items, unstarring = "m3"),
        "Unstar failed" shows StarredMessagesUiState(isLoading = false, items = items, error = "No connection. Nothing was changed."),
    )
}

@Preview
@Composable
private fun StarredMessagesScreenPreview(
    @PreviewParameter(StarredMessagesScreenStates::class) case: ScreenPreviewCase<StarredMessagesUiState>,
) = StarredMessagesScreenPreviewBody(case)

/** Draws one case; used by the `@Preview` and by `ScreenPreviewsRenderTest`. */
@Composable
internal fun StarredMessagesScreenPreviewBody(case: ScreenPreviewCase<StarredMessagesUiState>) {
    ScreenPreview(case) { state -> StarredMessagesScreenContent(state, onBack = {}, onUnstar = {}) }
}
