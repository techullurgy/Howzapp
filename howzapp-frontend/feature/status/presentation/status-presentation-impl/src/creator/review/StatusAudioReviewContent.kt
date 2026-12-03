package com.techullurgy.howzapp.feature.status.presentation.impl.creator.review

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.techullurgy.howzapp.core.presentation.theme.icons.close
import com.techullurgy.howzapp.core.presentation.theme.icons.mic
import com.techullurgy.howzapp.core.presentation.theme.icons.pause
import com.techullurgy.howzapp.core.presentation.theme.icons.play
import com.techullurgy.howzapp.feature.status.presentation.impl.common.formatClock
import com.techullurgy.howzapp.feature.status.presentation.impl.creator.audio.VoiceStatusBackground
import com.techullurgy.howzapp.feature.status.presentation.impl.creator.components.CaptionBar
import com.techullurgy.howzapp.feature.status.presentation.impl.creator.components.CreatorIconButton

/** Playback of the recording in the voice review; null where it can't be played (no player). */
internal data class AudioReviewPlayback(
    val isPlaying: Boolean,
    val positionMs: Long,
)

/**
 * A finished voice recording before posting, stateless: a play/pause button with the position
 * ("0:04 / 0:18") and a progress bar, "Record again" and send. Without [playback] the button is
 * replaced by a mic and only the length shows.
 */
@Composable
internal fun StatusAudioReviewContent(
    durationMs: Long,
    playback: AudioReviewPlayback?,
    isPosting: Boolean,
    onTogglePlay: () -> Unit,
    onPost: () -> Unit,
    onRecordAgain: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize().background(VoiceStatusBackground)) {
        CreatorIconButton(close, "Discard recording", onClick = onRecordAgain, enabled = !isPosting, modifier = Modifier.padding(16.dp))
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(112.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.2f))
                    .clickable(enabled = playback != null && !isPosting, onClick = onTogglePlay)
                    .testTag("creator_audio_play")
            ) {
                AppIcon(
                    imageVector = when {
                        playback == null -> mic
                        playback.isPlaying -> pause
                        else -> play
                    },
                    contentDescription = when {
                        playback == null -> null
                        playback.isPlaying -> "Pause"
                        else -> "Play"
                    },
                    tint = Color.White,
                    modifier = Modifier.size(56.dp)
                )
            }
            AppText(
                text = if (playback != null && (playback.isPlaying || playback.positionMs > 0)) {
                    "${formatClock(playback.positionMs)} / ${formatClock(durationMs)}"
                } else {
                    "Voice status · ${formatClock(durationMs)}"
                },
                style = TextStyle(color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Medium),
                modifier = Modifier.testTag("creator_audio_duration")
            )
            if (playback != null) {
                LinearProgressIndicator(
                    progress = { if (durationMs > 0) (playback.positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f },
                    color = Color.White,
                    trackColor = Color.White.copy(alpha = 0.3f),
                    modifier = Modifier.width(220.dp)
                )
            }
            AppText(
                text = "Record again",
                style = TextStyle(color = Color.White, fontSize = 15.sp),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.2f))
                    .clickable(enabled = !isPosting, onClick = onRecordAgain)
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            )
        }
        CaptionBar(caption = null, isBusy = isPosting, onSend = onPost, modifier = Modifier.align(Alignment.BottomCenter))
    }
}

private data class AudioReviewPreviewState(val playback: AudioReviewPlayback?, val posting: Boolean = false)

private class StatusAudioReviewContentPreviewProvider : PreviewParameterProvider<AudioReviewPreviewState> {
    override val values = sequenceOf(
        AudioReviewPreviewState(AudioReviewPlayback(isPlaying = false, positionMs = 0)),
        AudioReviewPreviewState(AudioReviewPlayback(isPlaying = true, positionMs = 6_200)),
        AudioReviewPreviewState(AudioReviewPlayback(isPlaying = false, positionMs = 6_200), posting = true),
        AudioReviewPreviewState(playback = null), // no player (desktop)
    )
}

@Preview
@Composable
private fun StatusAudioReviewContentPreview(@PreviewParameter(StatusAudioReviewContentPreviewProvider::class) state: AudioReviewPreviewState) {
    AppPreview {
        StatusAudioReviewContent(
            durationMs = 18_400,
            playback = state.playback,
            isPosting = state.posting,
            onTogglePlay = {},
            onPost = {},
            onRecordAgain = {},
            modifier = Modifier.size(width = 280.dp, height = 500.dp)
        )
    }
}
