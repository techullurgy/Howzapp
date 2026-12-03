package com.techullurgy.howzapp.feature.status.presentation.impl.viewer.content

import MediaRequest
import PlaybackStatus
import PlayerCommand
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techullurgy.howzapp.core.presentation.components.AppIcon
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.core.presentation.theme.icons.mic
import com.techullurgy.howzapp.feature.status.presentation.impl.common.formatClock
import com.techullurgy.howzapp.feature.status.presentation.impl.creator.audio.VoiceStatusBackground
import com.techullurgy.howzapp.feature.status.presentation.impl.preview.StatusPreview

/**
 * A voice status: a mic on the voice gradient while [url] plays, with a player owned by this
 * composition (created when it enters, released when it leaves), like [StatusVideoContent]. Plays
 * while [isRunning] and ready; reports loading so the progress waits. Where audio can't be played
 * the progress carries on and a note is shown.
 */
@Composable
internal fun StatusAudioContent(
    url: String,
    durationSeconds: Int,
    isRunning: Boolean,
    onBufferingChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val createPlayer = LocalStatusPlayerFactory.current
    val player = remember(url) { runCatching { createPlayer() }.getOrNull() }
    val currentOnBufferingChanged by rememberUpdatedState(onBufferingChanged)

    var note: String? = null
    if (player == null) {
        LaunchedEffect(Unit) { currentOnBufferingChanged(false) }
        note = "Audio playback is not supported here"
    } else {
        DisposableEffect(player) {
            player.dispatch(PlayerCommand.Load(trackId = url, request = MediaRequest.Audio(url), autoPlay = false))
            onDispose { player.dispatch(PlayerCommand.Release) }
        }
        val playback = player.playbackState.value
        val isReady = playback.activeTrackId == url &&
            (playback.status == PlaybackStatus.READY || playback.status == PlaybackStatus.ENDED)
        LaunchedEffect(isReady, playback.isBuffering) {
            currentOnBufferingChanged(!isReady || playback.isBuffering)
        }
        LaunchedEffect(isReady, isRunning) {
            if (isReady) player.dispatch(if (isRunning) PlayerCommand.Play else PlayerCommand.Pause)
        }
    }

    Box(modifier = modifier.fillMaxSize().background(VoiceStatusBackground).testTag("status_audio")) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(120.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.2f))
            ) {
                AppIcon(mic, contentDescription = "Voice status", tint = Color.White, modifier = Modifier.size(60.dp))
            }
            AppText(
                text = "Voice status · ${formatClock(durationSeconds * 1000L)}",
                style = TextStyle(color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Medium)
            )
            note?.let {
                AppText(it, style = TextStyle(color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp, textAlign = TextAlign.Center))
            }
        }
    }
}

private class StatusAudioPreviewProvider : PreviewParameterProvider<Int> {
    // The recording's length in seconds.
    override val values = sequenceOf(7, 30)
}

/** Previews have no player, so this shows the "playback is not supported" state. */
@Preview
@Composable
private fun StatusAudioContentPreview(@PreviewParameter(StatusAudioPreviewProvider::class) seconds: Int) {
    AppPreview {
        CompositionLocalProvider(LocalStatusPlayerFactory provides { error("No player in previews") }) {
            StatusAudioContent(
                url = StatusPreview.audioMedia.url,
                durationSeconds = seconds,
                isRunning = true,
                onBufferingChanged = {},
                modifier = Modifier.size(width = 240.dp, height = 400.dp)
            )
        }
    }
}
