package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.videoplayer

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.common.formatDuration

/** Position slider with "elapsed" and "total" times; dragging seeks when released. */
@Composable
internal fun VideoSeekBar(
    positionMs: Long,
    durationMs: Long,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    val fraction = dragFraction ?: if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
    val timeStyle = TextStyle(color = Color.White, fontSize = 12.sp)

    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier.fillMaxWidth()) {
        AppText(formatDuration((fraction * durationMs).toLong()), style = timeStyle, modifier = Modifier.width(40.dp))
        Slider(
            value = fraction,
            onValueChange = { dragFraction = it },
            onValueChangeFinished = {
                dragFraction?.let { onSeek((it * durationMs).toLong()) }
                dragFraction = null
            },
            enabled = durationMs > 0,
            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White),
            modifier = Modifier.weight(1f).padding(horizontal = 4.dp)
        )
        AppText(formatDuration(durationMs), style = timeStyle, modifier = Modifier.width(40.dp))
    }
}

private data class SeekPreviewState(val positionMs: Long, val durationMs: Long)

private class SeekPreviewProvider : PreviewParameterProvider<SeekPreviewState> {
    override val values = sequenceOf(
        SeekPreviewState(0, 74_000),
        SeekPreviewState(31_000, 74_000),
        SeekPreviewState(74_000, 74_000),
        SeekPreviewState(0, 0), // duration not known yet
    )
}

@Preview
@Composable
private fun VideoSeekBarPreview(@PreviewParameter(SeekPreviewProvider::class) state: SeekPreviewState) {
    AppPreview { VideoSeekBar(state.positionMs, state.durationMs, onSeek = {}) }
}
