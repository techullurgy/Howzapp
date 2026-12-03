package com.techullurgy.howzapp.feature.status.presentation.impl.creator.review

import MediaRequest
import PlaybackStatus
import PlayerCommand
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleStartEffect
import com.techullurgy.howzapp.feature.status.presentation.impl.viewer.content.LocalStatusPlayerFactory

/**
 * The voice review step: [StatusAudioReviewContent] with playback of the recording. Owns its
 * player (from [LocalStatusPlayerFactory]: created here, released when this leaves). Play starts
 * from where it was paused, or from the beginning once it has played to the end. Pauses while
 * posting and when the screen stops. Without a player (desktop) the recording can't be played.
 */
@Composable
internal fun StatusAudioReview(
    filePath: String,
    durationMs: Long,
    isPosting: Boolean,
    onPost: () -> Unit,
    onRecordAgain: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val createPlayer = LocalStatusPlayerFactory.current
    val player = remember(filePath) { runCatching { createPlayer() }.getOrNull() }

    if (player != null) {
        DisposableEffect(player) {
            player.dispatch(
                PlayerCommand.Load(trackId = filePath, request = MediaRequest.Local(filePath, isAudioOnly = true), autoPlay = false)
            )
            onDispose { player.dispatch(PlayerCommand.Release) }
        }
        LifecycleStartEffect(player) {
            onStopOrDispose { player.dispatch(PlayerCommand.Pause) }
        }
        LaunchedEffect(player, isPosting) {
            if (isPosting) player.dispatch(PlayerCommand.Pause)
        }
    }

    val playback = player?.playbackState?.value
    val usable = playback != null && playback.activeTrackId == filePath && playback.error == null
    val ended = playback?.status == PlaybackStatus.ENDED

    // Played to the end: back to the start, ready to play again.
    LaunchedEffect(player, ended) {
        if (player != null && ended) {
            player.dispatch(PlayerCommand.Pause)
            player.dispatch(PlayerCommand.SeekTo(0))
        }
    }

    StatusAudioReviewContent(
        durationMs = durationMs,
        playback = if (usable) {
            AudioReviewPlayback(
                isPlaying = playback.isPlaying && !ended,
                positionMs = if (ended) durationMs else playback.currentPositionMs.coerceIn(0, durationMs),
            )
        } else {
            null
        },
        isPosting = isPosting,
        onTogglePlay = {
            if (player == null || playback == null) return@StatusAudioReviewContent
            when {
                playback.isPlaying && !ended -> player.dispatch(PlayerCommand.Pause)
                ended -> {
                    player.dispatch(PlayerCommand.SeekTo(0))
                    player.dispatch(PlayerCommand.Play)
                }
                else -> player.dispatch(PlayerCommand.Play)
            }
        },
        onPost = onPost,
        onRecordAgain = onRecordAgain,
        modifier = modifier,
    )
}
