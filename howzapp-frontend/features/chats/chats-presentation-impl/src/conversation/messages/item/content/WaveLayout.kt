package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.content

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import kotlin.time.Duration.Companion.seconds

@Composable
internal fun WaveLayout(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Layout(
        content = content,
        modifier = modifier
    ) { measurables, constraints ->
        val maxConstraints = constraints.copy(minWidth = 0, maxWidth = 100.dp.roundToPx())

        val wavePatternPlaceable = measurables[0].measure(maxConstraints)
        val durationsPlaceable = measurables[1].measure(maxConstraints)

        val totalWidth = maxOf(wavePatternPlaceable.width, durationsPlaceable.width)
        val totalHeight = wavePatternPlaceable.height + durationsPlaceable.height

        layout(totalWidth, totalHeight) {
            wavePatternPlaceable.place(0, 0)
            durationsPlaceable.place(totalWidth - durationsPlaceable.width, wavePatternPlaceable.height)
        }
    }
}

@Preview
@Composable
private fun WaveLayoutPreview() {
    AppPreview {
        // The wave pattern first, then the time label, as the voice note lays them out.
        WaveLayout {
            WavePattern(
                waves = List(30) { (it * 37) % 100 }.toWaves(12_000),
                elapsed = 4.seconds,
                filledWaveColor = AppThemeProvider.colors.messageCardOtherColor,
                unfilledWaveColor = AppThemeProvider.colors.messageCardOtherTintContentColor,
                modifier = Modifier.height(40.dp)
            )
            AppText("0:04/0:12")
        }
    }
}
