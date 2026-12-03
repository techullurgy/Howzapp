package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.content

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.time.Duration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.width
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import kotlin.time.Duration.Companion.milliseconds
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider

@Composable
internal fun WavePattern(
    waves: List<Pair<Long, Float>>,
    elapsed: Duration,
    filledWaveColor: Color,
    unfilledWaveColor: Color,
    modifier: Modifier = Modifier
) {
    // Bars up to the playback position are filled; recomputed as elapsed changes.
    val elapsedMs = elapsed.inWholeMilliseconds
    val upToIndex = if (elapsedMs <= 0L) {
        -1
    } else {
        waves.indexOfFirst { (timestamp, _) -> timestamp > elapsedMs }
            .let { if (it == -1) waves.lastIndex else it - 1 }
    }

    Canvas(
        modifier = modifier.fillMaxSize()
    ) {
        val eachLength = size.width / waves.size

        waves.forEachIndexed { index, (_, volume) ->
            val stripSize = Size(eachLength, size.height * volume)
            val topLeft = Offset(
                x = index * eachLength,
                y = (size.height - stripSize.height) * .5f
            )

            val isFilled = index <= upToIndex

            // Unfilled Strips
            drawRoundRect(
                color = unfilledWaveColor,
                topLeft = topLeft,
                size = stripSize,
                cornerRadius = CornerRadius(eachLength/2)
            )

            if(isFilled) {
                // Filled Strips
                drawRoundRect(
                    color = filledWaveColor,
                    topLeft = topLeft,
                    size = stripSize,
                    cornerRadius = CornerRadius(eachLength/2)
                )
            }

            // Outline / Border on Strips
            drawRoundRect(
                color = unfilledWaveColor,
                style = Stroke(eachLength * 0.2f, cap = StrokeCap.Round),
                topLeft = topLeft,
                size = stripSize,
                cornerRadius = CornerRadius(eachLength/2)
            )
        }
    }
}

private data class WavePatternPreviewState(val levels: List<Int>, val elapsedMs: Long, val durationMs: Long = 12_000)

private class WavePatternPreviewProvider : PreviewParameterProvider<WavePatternPreviewState> {
    private val rising = List(30) { it * 3 }
    private val noisy = List(30) { (it * 37) % 100 }

    override val values = sequenceOf(
        WavePatternPreviewState(noisy, elapsedMs = 0),
        WavePatternPreviewState(noisy, elapsedMs = 6_000),
        WavePatternPreviewState(noisy, elapsedMs = 12_000),
        WavePatternPreviewState(rising, elapsedMs = 3_000),
        WavePatternPreviewState(List(5) { 50 }, elapsedMs = 6_000),
    )
}

@Preview
@Composable
private fun WavePatternPreview(@PreviewParameter(WavePatternPreviewProvider::class) state: WavePatternPreviewState) {
    AppPreview {
        WavePattern(
            waves = state.levels.toWaves(state.durationMs),
            elapsed = state.elapsedMs.milliseconds,
            filledWaveColor = AppThemeProvider.colors.messageCardOtherColor,
            unfilledWaveColor = AppThemeProvider.colors.messageCardOtherTintContentColor,
            modifier = Modifier.height(40.dp).width(160.dp)
        )
    }
}
