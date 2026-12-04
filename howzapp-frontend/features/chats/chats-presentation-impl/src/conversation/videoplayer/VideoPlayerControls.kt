package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.videoplayer

import PlaybackState
import PlaybackStatus
import PlayerError
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techullurgy.howzapp.core.presentation.components.AppIcon
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.core.presentation.theme.icons.pause
import com.techullurgy.howzapp.core.presentation.theme.icons.play

/** Play/pause, mute, the seek bar and a retry line when playback failed. */
@Composable
internal fun VideoPlayerControls(
    playback: PlaybackState,
    fallbackDurationMs: Long,
    onTogglePlay: () -> Unit,
    onSeek: (Long) -> Unit,
    onToggleMute: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val durationMs = playback.durationMs.takeIf { it > 0 } ?: fallbackDurationMs
    val label = TextStyle(color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)

    Column(modifier = modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
        playback.error?.let { error ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(bottom = 4.dp)
            ) {
                AppText(
                    text = error.message.ifBlank { "Couldn't play this video" },
                    style = TextStyle(color = Color.White, fontSize = 13.sp),
                    modifier = Modifier.weight(1f)
                )
                if (error.isRetryable) {
                    AppText("Retry", style = label, modifier = Modifier.clickable(onClick = onRetry).padding(8.dp).testTag("video_retry"))
                }
            }
        }

        VideoSeekBar(positionMs = playback.currentPositionMs, durationMs = durationMs, onSeek = onSeek)

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            AppIcon(
                imageVector = if (playback.isPlaying) pause else play,
                contentDescription = if (playback.isPlaying) "Pause" else "Play",
                tint = Color.White,
                modifier = Modifier.size(44.dp).clickable(onClick = onTogglePlay).padding(8.dp)
            )
            AppText(
                text = if (playback.isMuted) "Unmute" else "Mute",
                style = label,
                modifier = Modifier.clickable(onClick = onToggleMute).padding(8.dp)
            )
        }
    }
}

private class VideoControlsPreviewProvider : PreviewParameterProvider<PlaybackState> {
    override val values = sequenceOf(
        PlaybackState(status = PlaybackStatus.READY, isPlaying = true, currentPositionMs = 12_000, durationMs = 74_000),
        PlaybackState(status = PlaybackStatus.READY, isPlaying = false, currentPositionMs = 12_000, durationMs = 74_000, isMuted = true),
        PlaybackState(status = PlaybackStatus.ENDED, currentPositionMs = 74_000, durationMs = 74_000),
        PlaybackState(status = PlaybackStatus.IDLE),
        PlaybackState(error = PlayerError.Network("Network error"), durationMs = 74_000),
        PlaybackState(error = PlayerError.UnsupportedOrCorrupt("This video can't be played")),
    )
}

@Preview
@Composable
private fun VideoPlayerControlsPreview(@PreviewParameter(VideoControlsPreviewProvider::class) playback: PlaybackState) {
    AppPreview { VideoPlayerControls(playback, 74_000, {}, {}, {}, {}) }
}
