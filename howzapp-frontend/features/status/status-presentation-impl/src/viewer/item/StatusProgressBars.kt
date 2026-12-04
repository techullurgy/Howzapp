package com.techullurgy.howzapp.feature.status.presentation.impl.viewer.item

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Color
import com.techullurgy.howzapp.core.presentation.components.AppPreview

/**
 * One bar per status of the user: those before [currentIndex] are full, the one at
 * [currentIndex] shows [currentProgress], the rest are empty.
 */
@Composable
internal fun StatusProgressBars(
    count: Int,
    currentIndex: Int,
    currentProgress: () -> Float,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        repeat(count) { index ->
            StatusProgressBar(
                progress = {
                    when {
                        index < currentIndex -> 1f
                        index == currentIndex -> currentProgress()
                        else -> 0f
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("status_progress_$index")
            )
        }
    }
}

private data class StatusProgressBarsPreviewState(val count: Int, val currentIndex: Int, val progress: Float)

private class StatusProgressBarsPreviewProvider : PreviewParameterProvider<StatusProgressBarsPreviewState> {
    override val values = sequenceOf(
        StatusProgressBarsPreviewState(count = 1, currentIndex = 0, progress = 0.5f),
        StatusProgressBarsPreviewState(count = 4, currentIndex = 0, progress = 0.2f),
        StatusProgressBarsPreviewState(count = 4, currentIndex = 2, progress = 0.7f), // earlier ones full, later ones empty
        StatusProgressBarsPreviewState(count = 12, currentIndex = 11, progress = 1f),
    )
}

@Preview
@Composable
private fun StatusProgressBarsPreview(@PreviewParameter(StatusProgressBarsPreviewProvider::class) state: StatusProgressBarsPreviewState) {
    AppPreview {
        Box(Modifier.width(300.dp).background(Color.DarkGray)) {
            StatusProgressBars(state.count, state.currentIndex, currentProgress = { state.progress })
        }
    }
}
