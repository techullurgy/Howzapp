package com.techullurgy.howzapp.feature.status.presentation.impl.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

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
