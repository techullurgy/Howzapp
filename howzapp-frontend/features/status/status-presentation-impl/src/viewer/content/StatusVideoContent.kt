package com.techullurgy.howzapp.feature.status.presentation.impl.viewer.content

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.techullurgy.howzapp.core.presentation.components.AppText
import MediaRequest
import PlaybackStatus
import PlayerCommand
import VideoSurface
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import androidx.compose.runtime.CompositionLocalProvider
import com.techullurgy.howzapp.feature.status.presentation.impl.preview.StatusPreview
import com.techullurgy.howzapp.feature.status.presentation.impl.viewer.item.StatusCaption

/**
 * Plays [url] with a player owned by this composition: created when the video enters, released
 * when it leaves. Plays while [isRunning] and the video is ready, pauses otherwise. Where
 * video cannot be played the progress carries on and a note is shown.
 */
@Composable
internal fun StatusVideoContent(
    url: String,
    caption: String?,
    isRunning: Boolean,
    onBufferingChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val createPlayer = LocalStatusPlayerFactory.current
    val player = remember(url) { runCatching { createPlayer() }.getOrNull() }
    val currentOnBufferingChanged by rememberUpdatedState(onBufferingChanged)

    Box(modifier = modifier.fillMaxSize().background(Color.Black)) {
        if (player == null) {
            LaunchedEffect(Unit) { currentOnBufferingChanged(false) }
            AppText(
                text = "Video playback is not supported here",
                style = TextStyle(color = Color.White, textAlign = TextAlign.Center),
                modifier = Modifier.align(Alignment.Center).padding(32.dp)
            )
        } else {
            DisposableEffect(player) {
                player.dispatch(PlayerCommand.Load(trackId = url, request = MediaRequest.Video(url), autoPlay = false))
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

            VideoSurface(wrapper = player, modifier = Modifier.fillMaxSize())
        }
        caption?.let { StatusCaption(it, Modifier.align(Alignment.BottomCenter)) }
    }
}

private class StatusVideoPreviewProvider : PreviewParameterProvider<String?> {
    override val values = sequenceOf(null, "Look at this")
}

/** Previews have no video player, so this shows the "playback is not supported" state of the component. */
@Preview
@Composable
private fun StatusVideoContentPreview(@PreviewParameter(StatusVideoPreviewProvider::class) caption: String?) {
    AppPreview {
        CompositionLocalProvider(LocalStatusPlayerFactory provides { error("No video player in previews") }) {
            StatusVideoContent(
                url = StatusPreview.videoMedia.url,
                caption = caption,
                isRunning = true,
                onBufferingChanged = {},
                modifier = Modifier.size(width = 240.dp, height = 400.dp)
            )
        }
    }
}
