package com.techullurgy.howzapp.feature.status.presentation.impl.viewer.item

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import com.techullurgy.howzapp.core.presentation.components.AppPreview

/**
 * One status's bar. [progress] is read while drawing, so a changing progress redraws only this
 * bar instead of recomposing what contains it.
 */
@Composable
internal fun StatusProgressBar(
    progress: () -> Float,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(3.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(Color.White.copy(alpha = 0.35f))
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(progress().coerceIn(0f, 1f), 0f..1f)
            }
            .drawBehind {
                drawRect(
                    color = Color.White,
                    size = Size(size.width * progress().coerceIn(0f, 1f), size.height)
                )
            }
    )
}

private class StatusProgressBarPreviewProvider : PreviewParameterProvider<Float> {
    override val values = sequenceOf(0f, 0.35f, 1f)
}

@Preview
@Composable
private fun StatusProgressBarPreview(@PreviewParameter(StatusProgressBarPreviewProvider::class) progress: Float) {
    AppPreview {
        Box(Modifier.width(200.dp).background(Color.DarkGray)) { StatusProgressBar(progress = { progress }) }
    }
}
