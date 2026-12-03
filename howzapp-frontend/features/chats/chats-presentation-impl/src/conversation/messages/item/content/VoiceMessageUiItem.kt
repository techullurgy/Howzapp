package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.content

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import com.techullurgy.howzapp.core.presentation.components.AppIcon
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import com.techullurgy.howzapp.core.presentation.theme.icons.pause
import com.techullurgy.howzapp.core.presentation.theme.icons.play
import com.techullurgy.howzapp.feature.chats.domain.api.models.MediaDownloadStatus
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.VoiceMessage
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.common.formatDuration
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.media.actionDescription
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.media.actionIcon
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.media.needsAction
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.OwnerMetadata
import com.techullurgy.howzapp.feature.chats.presentation.impl.preview.ChatPreview
import com.techullurgy.howzapp.feature.chats.presentation.impl.preview.PreviewBubble
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

@Composable
internal fun VoiceMessageUiItem(
    item: VoiceMessage,
    owner: OwnerMetadata,
    modifier: Modifier = Modifier,
    isPlaying: Boolean = false,
    elapsedMs: Long = 0L,
    onTogglePlay: () -> Unit = {},
    /** The voice note's download state; null (or downloaded) means it can be played. */
    downloadStatus: MediaDownloadStatus? = null,
) {
    require(owner != OwnerMetadata.System)

    val durationMs = item.durationSeconds * 1000L
    val waves = remember(item.waveForm, durationMs) { item.waveForm.toWaves(durationMs) }

    val mediaColor = when(owner) {
        is OwnerMetadata.Person.Other -> AppThemeProvider.colors.messageCardOtherTintContentColor
        is OwnerMetadata.Person.You -> AppThemeProvider.colors.messageCardYouTintContentColor
    }

    val filledWaveColor = when(owner) {
        is OwnerMetadata.Person.Other -> AppThemeProvider.colors.messageCardOtherColor
        is OwnerMetadata.Person.You -> AppThemeProvider.colors.messageCardYouColor
    }

    Layout(
        content = {
            // Play/Pause Icon
            val needsDownload = downloadStatus?.needsAction == true
            AppIcon(
                imageVector = if (needsDownload) downloadStatus.actionIcon() ?: play else if (isPlaying) pause else play,
                contentDescription = if (needsDownload) downloadStatus.actionDescription() else if (isPlaying) "Pause" else "Play",
                tint = mediaColor,
                modifier = Modifier
                    .size(48.dp)
                    .clickable(onClick = onTogglePlay)
            )

            WaveLayout {
                // Waves
                WavePattern(
                    waves = waves,
                    elapsed = elapsedMs.milliseconds,
                    filledWaveColor = filledWaveColor,
                    unfilledWaveColor = mediaColor,
                    modifier = Modifier.height(40.dp)
                )

                // Elapsed Time(When Playing) / Duration // Aligned Right
                AppText(
                    text = if (isPlaying || elapsedMs > 0) {
                        "${formatDuration(elapsedMs)}/${formatDuration(durationMs)}"
                    } else {
                        formatDuration(durationMs)
                    },
                    style = TextStyle(
                        color = mediaColor,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        },
        modifier = modifier
    ) { measurables, constraints ->
        val placeables = measurables.map { measurable -> measurable.measure(constraints) }
        val totalWidth = placeables.sumOf { it.width }
        val totalHeight = placeables.maxOf { it.height }
        layout(totalWidth, totalHeight) {
            var placeX = 0
            placeables.forEach { placeable ->
                placeable.place(placeX, 0)
                placeX += placeable.width
            }
        }
    }
}

/** Recorded levels (0–100) as bars spread evenly over the note, with a minimum visible height. */
internal fun List<Int>.toWaves(durationMs: Long): List<Pair<Long, Float>> {
    if (isEmpty()) return emptyList()
    val step = durationMs / size
    return mapIndexed { index, level -> index * step to (level.coerceIn(0, 100) / 100f).coerceAtLeast(0.1f) }
}

private data class VoicePreviewState(
    val owner: OwnerMetadata,
    val status: MediaDownloadStatus? = null,
    val isPlaying: Boolean = false,
    val elapsedMs: Long = 0,
    val waveForm: List<Int> = List(30) { (it * 37) % 100 },
)

private class VoicePreviewProvider : PreviewParameterProvider<VoicePreviewState> {
    override val values = sequenceOf(
        VoicePreviewState(ChatPreview.other()),
        VoicePreviewState(ChatPreview.other(), isPlaying = true, elapsedMs = 4_000),
        VoicePreviewState(ChatPreview.other(), elapsedMs = 6_000),
        VoicePreviewState(ChatPreview.you(), isPlaying = true, elapsedMs = 9_000),
        VoicePreviewState(ChatPreview.other(), status = MediaDownloadStatus.NotDownloaded),
        VoicePreviewState(ChatPreview.other(), status = MediaDownloadStatus.Downloading(0.5f)),
        VoicePreviewState(ChatPreview.other(), status = MediaDownloadStatus.Failed("HTTP 404")),
        VoicePreviewState(ChatPreview.you(), waveForm = emptyList()),
    )
}

@Preview
@Composable
private fun VoiceMessageUiItemPreview(@PreviewParameter(VoicePreviewProvider::class) state: VoicePreviewState) {
    AppPreview {
        PreviewBubble(state.owner) {
            VoiceMessageUiItem(
                item = VoiceMessage(ChatPreview.media("voice_1", "audio/mp4", 80_000), 12, state.waveForm),
                owner = state.owner,
                isPlaying = state.isPlaying,
                elapsedMs = state.elapsedMs,
                downloadStatus = state.status,
                modifier = Modifier.padding(4.dp)
            )
        }
    }
}
