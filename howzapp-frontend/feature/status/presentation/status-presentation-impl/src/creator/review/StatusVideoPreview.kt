package com.techullurgy.howzapp.feature.status.presentation.impl.creator.review

import MediaRequest
import PlaybackStatus
import PlayerCommand
import VideoSurface
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import com.techullurgy.howzapp.core.presentation.components.AppIcon
import com.techullurgy.howzapp.core.presentation.theme.icons.play
import com.techullurgy.howzapp.core.presentation.theme.icons.volume_off
import com.techullurgy.howzapp.core.presentation.theme.icons.volume_up
import com.techullurgy.howzapp.feature.status.presentation.impl.creator.components.CreatorIconButton
import androidx.compose.foundation.layout.padding
import com.techullurgy.howzapp.core.ui.videoeditor.TrimRange
import com.techullurgy.howzapp.feature.status.presentation.impl.viewer.content.LocalStatusPlayerFactory
import kotlinx.coroutines.delay

/**
 * Plays the kept part ([range]) of the video being reviewed, over and over: it starts at
 * [TrimRange.startMs] and jumps back there on reaching [TrimRange.endMs] (or the end of the video).
 * Moving the range restarts it from the new start once the handles settle. Tap to pause or play;
 * the speaker button (top right) mutes and unmutes the preview (the posted video keeps its sound).
 *
 * Paused while [suspended] (trimming or posting) and while the screen is stopped. Owns its player
 * (from [LocalStatusPlayerFactory]: created here, released when this leaves). Draws nothing until
 * the video is ready, or at all where there is no player (desktop) or it fails, so whatever is
 * behind it (the frame at the start of the range) shows instead.
 */
@Composable
internal fun StatusVideoPreview(
    identifier: String,
    range: TrimRange,
    suspended: Boolean,
    modifier: Modifier = Modifier,
) {
    val createPlayer = LocalStatusPlayerFactory.current
    val player = remember(identifier) { runCatching { createPlayer() }.getOrNull() } ?: return

    DisposableEffect(player) {
        player.dispatch(PlayerCommand.Load(trackId = identifier, request = MediaRequest.Local(identifier), autoPlay = false))
        onDispose { player.dispatch(PlayerCommand.Release) }
    }

    var pausedByUser by rememberSaveable(identifier) { mutableStateOf(false) }
    var muted by rememberSaveable(identifier) { mutableStateOf(false) }
    var screenStarted by remember { mutableStateOf(true) }
    LifecycleStartEffect(player) {
        screenStarted = true
        onStopOrDispose { screenStarted = false }
    }

    val playback = player.playbackState.value
    val isReady = playback.activeTrackId == identifier && playback.error == null &&
        (playback.status == PlaybackStatus.READY || playback.status == PlaybackStatus.ENDED)
    val shouldPlay = isReady && !pausedByUser && !suspended && screenStarted

    // Start (and restart after the range moved) from the range's start; debounced while a handle is dragged.
    LaunchedEffect(isReady, range.startMs, range.endMs) {
        if (!isReady) return@LaunchedEffect
        delay(RANGE_SETTLE_MS)
        player.dispatch(PlayerCommand.SeekTo(range.startMs))
    }
    LaunchedEffect(isReady, muted) {
        if (isReady) player.dispatch(PlayerCommand.SetMuted(muted))
    }
    LaunchedEffect(shouldPlay) {
        player.dispatch(if (shouldPlay) PlayerCommand.Play else PlayerCommand.Pause)
    }
    // Loop the kept part.
    val pastEnd = playback.currentPositionMs >= range.endMs || playback.status == PlaybackStatus.ENDED
    LaunchedEffect(pastEnd, isReady) {
        if (isReady && pastEnd) {
            player.dispatch(PlayerCommand.SeekTo(range.startMs))
            if (shouldPlay) player.dispatch(PlayerCommand.Play)
        }
    }

    if (!isReady) return

    Box(
        modifier = modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = !suspended,
            ) { pausedByUser = !pausedByUser }
            .testTag("creator_video_player")
    ) {
        VideoSurface(wrapper = player, modifier = Modifier.fillMaxSize())
        CreatorIconButton(
            icon = if (muted) volume_off else volume_up,
            contentDescription = if (muted) "Unmute" else "Mute",
            onClick = { muted = !muted },
            modifier = Modifier.align(Alignment.TopEnd).padding(16.dp).testTag("creator_video_mute")
        )
        if (pausedByUser) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.45f))
            ) {
                AppIcon(play, contentDescription = "Play", tint = Color.White, modifier = Modifier.size(40.dp))
            }
        }
    }
}

/** How long the range must stay still before the preview jumps to its new start. */
private const val RANGE_SETTLE_MS = 200L
