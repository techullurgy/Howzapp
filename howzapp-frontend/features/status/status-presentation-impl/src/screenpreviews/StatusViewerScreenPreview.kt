package com.techullurgy.howzapp.feature.status.presentation.impl.screenpreviews

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import com.techullurgy.howzapp.core.presentation.preview.ScreenPreview
import com.techullurgy.howzapp.core.presentation.preview.ScreenPreviewCase
import com.techullurgy.howzapp.core.presentation.preview.ScreenPreviewParameterProvider
import com.techullurgy.howzapp.feature.status.presentation.impl.preview.StatusPreview
import com.techullurgy.howzapp.feature.status.presentation.impl.viewer.StatusFeedUiState
import com.techullurgy.howzapp.feature.status.presentation.impl.viewer.StatusItemUi
import com.techullurgy.howzapp.feature.status.presentation.impl.viewer.StatusUserUi
import com.techullurgy.howzapp.feature.status.presentation.impl.viewer.StatusViewerContent
import com.techullurgy.howzapp.feature.status.presentation.impl.viewer.content.LocalStatusPlayerFactory
import com.techullurgy.howzapp.feature.status.presentation.impl.viewer.item.StatusItemContent
import com.techullurgy.howzapp.feature.status.presentation.impl.viewer.item.StatusItemUiState

/**
 * What the status viewer screen can show: the feed while loading or empty ([StatusViewerContent]),
 * otherwise one status of one user ([StatusItemContent], the stateless drawing of a viewer page).
 */
internal sealed interface StatusViewerScreenState {
    data class Feed(val state: StatusFeedUiState) : StatusViewerScreenState

    data class Showing(
        val item: StatusItemUi,
        val user: StatusUserUi,
        val index: Int = 0,
        val count: Int = 3,
        val progress: Float = 0.4f,
        val state: StatusItemUiState = StatusItemUiState(isPaused = false),
    ) : StatusViewerScreenState
}

/** Every state of the status viewer screen. Videos and voice show their "not supported here" state (no player in previews). */
internal class StatusViewerScreenStates : ScreenPreviewParameterProvider<StatusViewerScreenState>() {
    private fun showing(
        content: com.techullurgy.howzapp.feature.status.domain.api.models.StatusContent,
        user: StatusUserUi = StatusPreview.alice,
        postedText: String = "Today, 9:41 AM",
        index: Int = 0,
        count: Int = 3,
        progress: Float = 0.4f,
        state: StatusItemUiState = StatusItemUiState(isPaused = false),
    ) = StatusViewerScreenState.Showing(StatusPreview.item(content, postedText), user, index, count, progress, state)

    override val cases = listOf(
        "Loading" shows StatusViewerScreenState.Feed(StatusFeedUiState.Loading),
        "No status updates" shows StatusViewerScreenState.Feed(StatusFeedUiState.Empty),
        "Text" shows showing(StatusPreview.text),
        "Long text" shows showing(StatusPreview.longTextContent, index = 1, progress = 0.2f),
        "Photo" shows showing(StatusPreview.image, index = 1),
        "Photo with caption" shows showing(StatusPreview.imageWithCaption, StatusPreview.bobWithoutPicture, index = 2, progress = 0.9f),
        "Video" shows showing(StatusPreview.video, count = 1),
        "Video with caption" shows showing(StatusPreview.videoWithCaption, count = 1, progress = 0.1f),
        "Voice status" shows showing(StatusPreview.audio, index = 2, progress = 0.6f),
        "Paused (finger held)" shows showing(StatusPreview.image, state = StatusItemUiState(isPaused = true)),
        "Own status with viewers" shows showing(
            StatusPreview.image, StatusPreview.me, "Just now",
            state = StatusItemUiState(isOwn = true, viewers = StatusPreview.viewers, isPaused = false)
        ),
        "Own status without viewers" shows showing(
            StatusPreview.imageWithCaption, StatusPreview.me, "Just now",
            state = StatusItemUiState(isOwn = true, isPaused = false)
        ),
        "Own status, viewers sheet open" shows showing(
            StatusPreview.text, StatusPreview.me, "Just now",
            state = StatusItemUiState(isOwn = true, viewers = StatusPreview.viewers, isViewersSheetVisible = true)
        ),
    )
}

@Preview
@Composable
private fun StatusViewerScreenPreview(
    @PreviewParameter(StatusViewerScreenStates::class) case: ScreenPreviewCase<StatusViewerScreenState>,
) = StatusViewerScreenPreviewBody(case)

/** Draws one case; used by the `@Preview` and by `ScreenPreviewsRenderTest`. */
@Composable
internal fun StatusViewerScreenPreviewBody(case: ScreenPreviewCase<StatusViewerScreenState>) {
    ScreenPreview(case) { screen ->
        CompositionLocalProvider(LocalStatusPlayerFactory provides { error("No player in previews") }) {
            when (screen) {
                is StatusViewerScreenState.Feed -> StatusViewerContent(screen.state, onClose = {})
                is StatusViewerScreenState.Showing -> StatusItemContent(
                    item = screen.item,
                    user = screen.user,
                    index = screen.index,
                    count = screen.count,
                    state = screen.state,
                    isRunning = !screen.state.isPaused,
                    progress = { screen.progress },
                    onNext = {},
                    onPrevious = {},
                    onPressedChange = {},
                    onBufferingChanged = {},
                    onViewersSheetVisibleChange = {},
                    onClose = {},
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}
