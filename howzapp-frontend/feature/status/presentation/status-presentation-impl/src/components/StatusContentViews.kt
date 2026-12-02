package com.techullurgy.howzapp.feature.status.presentation.impl.components

import DefaultMediaPlayerWrapper
import MediaPlayerWrapper
import MediaRequest
import PlaybackStatus
import PlayerCommand
import PlayerConfig
import VideoScalingMode
import VideoSurface
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techullurgy.howzapp.core.presentation.components.AppAsyncImage
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusContent
import mediaPlatformContext

/**
 * Creates the player of a video status. Players are created inside the video's composition and
 * released when it leaves, so there is never one without a video on screen. Replaced in tests.
 */
internal val LocalStatusPlayerFactory = staticCompositionLocalOf<() -> MediaPlayerWrapper> {
    {
        DefaultMediaPlayerWrapper(
            context = mediaPlatformContext(),
            config = PlayerConfig(videoScalingMode = VideoScalingMode.FIT)
        )
    }
}

/**
 * What a status shows.
 *
 * @param isRunning whether the status is playing; a video follows it.
 * @param onBufferingChanged reports a video that is loading or stalled, so the progress waits.
 */
@Composable
internal fun StatusContentView(
    content: StatusContent,
    isRunning: Boolean,
    onBufferingChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (content) {
        is StatusContent.Text -> StatusTextContent(content.text, content.backgroundColor, modifier)
        is StatusContent.Image -> StatusImageContent(content.media.url, content.caption, modifier)
        is StatusContent.Video -> StatusVideoContent(
            url = content.media.url,
            caption = content.caption,
            isRunning = isRunning,
            onBufferingChanged = onBufferingChanged,
            modifier = modifier
        )
    }
}

@Composable
internal fun StatusTextContent(
    text: String,
    backgroundColor: Long,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(backgroundColor)),
        contentAlignment = Alignment.Center
    ) {
        AppText(
            text = text,
            style = TextStyle(
                color = Color.White,
                fontSize = 28.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center
            ),
            modifier = Modifier
                .padding(32.dp)
                .testTag("status_text")
        )
    }
}

@Composable
internal fun StatusImageContent(
    url: String,
    caption: String?,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize().background(Color.Black)) {
        AppAsyncImage(
            url = url,
            contentDescription = caption ?: "Status image",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )
        caption?.let { StatusCaption(it, Modifier.align(Alignment.BottomCenter)) }
    }
}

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

@Composable
internal fun StatusCaption(
    text: String,
    modifier: Modifier = Modifier,
) {
    AppText(
        text = text,
        style = TextStyle(color = Color.White, fontSize = 16.sp, textAlign = TextAlign.Center),
        modifier = modifier
            .fillMaxWidth()
            .background(Color.Black.copy(alpha = 0.5f))
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("status_caption")
    )
}
