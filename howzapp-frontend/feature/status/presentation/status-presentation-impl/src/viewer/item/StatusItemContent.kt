package com.techullurgy.howzapp.feature.status.presentation.impl.viewer.item

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusContent
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import androidx.compose.runtime.CompositionLocalProvider
import com.techullurgy.howzapp.feature.status.presentation.impl.preview.StatusPreview
import com.techullurgy.howzapp.feature.status.presentation.impl.viewer.StatusItemUi
import com.techullurgy.howzapp.feature.status.presentation.impl.viewer.StatusUserUi
import com.techullurgy.howzapp.feature.status.presentation.impl.viewer.content.LocalStatusPlayerFactory
import com.techullurgy.howzapp.feature.status.presentation.impl.viewer.content.StatusContentView
import com.techullurgy.howzapp.feature.status.presentation.impl.viewer.viewers.StatusViewersButton
import com.techullurgy.howzapp.feature.status.presentation.impl.viewer.viewers.StatusViewersSheet

/**
 * One status, full screen, drawn from plain state: its content, the progress bars of the user's
 * statuses, who posted it, the touch handling, and (for an own status) the viewers.
 *
 * @param index position of this status among the user's [count] statuses.
 * @param progress how far the status has played, 0..1; read only where it is drawn.
 */
@Composable
internal fun StatusItemContent(
    item: StatusItemUi,
    user: StatusUserUi,
    index: Int,
    count: Int,
    state: StatusItemUiState,
    isRunning: Boolean,
    progress: () -> Float,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onPressedChange: (Boolean) -> Unit,
    onBufferingChanged: (Boolean) -> Unit,
    onViewersSheetVisibleChange: (Boolean) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize().background(Color.Black)) {
        StatusContentView(
            content = item.content,
            isRunning = isRunning,
            onBufferingChanged = onBufferingChanged
        )

        StatusGestureLayer(
            onTapNext = onNext,
            onTapPrevious = onPrevious,
            onPressedChange = onPressedChange,
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 8.dp, vertical = 8.dp)
        ) {
            StatusProgressBars(
                count = count,
                currentIndex = index,
                currentProgress = progress
            )
            StatusUserHeader(
                user = user,
                postedText = item.postedText,
                onClose = onClose,
                modifier = Modifier.padding(top = 10.dp, start = 4.dp)
            )
        }

        if (state.isOwn) {
            StatusViewersButton(
                count = state.viewerCount,
                onClick = { onViewersSheetVisibleChange(true) },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = if (item.content.hasCaption()) 64.dp else 16.dp)
            )
        }

        if (state.isViewersSheetVisible) {
            StatusViewersSheet(
                viewers = state.viewers,
                onDismiss = { onViewersSheetVisibleChange(false) }
            )
        }
    }
}

private fun StatusContent.hasCaption(): Boolean = when (this) {
    is StatusContent.Image -> caption != null
    is StatusContent.Video -> caption != null
    is StatusContent.Text, is StatusContent.Audio -> false
}

private data class StatusItemPreviewState(
    val item: StatusItemUi,
    val user: StatusUserUi,
    val state: StatusItemUiState = StatusItemUiState(),
    val index: Int = 0,
    val count: Int = 3,
    val progress: Float = 0.4f,
)

private class StatusItemPreviewProvider : PreviewParameterProvider<StatusItemPreviewState> {
    override val values = sequenceOf(
        StatusItemPreviewState(StatusPreview.item(StatusPreview.text), StatusPreview.alice),
        StatusItemPreviewState(StatusPreview.item(StatusPreview.image), StatusPreview.alice, index = 1),
        StatusItemPreviewState(StatusPreview.item(StatusPreview.imageWithCaption), StatusPreview.bobWithoutPicture, index = 2, progress = 0.9f),
        StatusItemPreviewState(StatusPreview.item(StatusPreview.video), StatusPreview.alice, count = 1),
        // Own status: the viewer count (and the sheet) are shown.
        StatusItemPreviewState(
            StatusPreview.item(StatusPreview.image, "Just now"), StatusPreview.me,
            state = StatusItemUiState(isOwn = true, viewers = StatusPreview.viewers)
        ),
        StatusItemPreviewState(
            StatusPreview.item(StatusPreview.imageWithCaption, "Just now"), StatusPreview.me,
            state = StatusItemUiState(isOwn = true)
        ),
        StatusItemPreviewState(
            StatusPreview.item(StatusPreview.text, "Just now"), StatusPreview.me,
            state = StatusItemUiState(isOwn = true, viewers = StatusPreview.viewers, isViewersSheetVisible = true)
        ),
    )
}

@Preview
@Composable
private fun StatusItemContentPreview(@PreviewParameter(StatusItemPreviewProvider::class) preview: StatusItemPreviewState) {
    AppPreview {
        CompositionLocalProvider(LocalStatusPlayerFactory provides { error("No video player in previews") }) {
            StatusItemContent(
                item = preview.item,
                user = preview.user,
                index = preview.index,
                count = preview.count,
                state = preview.state,
                isRunning = true,
                progress = { preview.progress },
                onNext = {},
                onPrevious = {},
                onPressedChange = {},
                onBufferingChanged = {},
                onViewersSheetVisibleChange = {},
                onClose = {},
                modifier = Modifier.size(width = 280.dp, height = 520.dp)
            )
        }
    }
}
