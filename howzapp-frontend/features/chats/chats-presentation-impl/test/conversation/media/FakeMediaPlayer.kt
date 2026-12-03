package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.media

import MediaPlayerWrapper
import PlaybackState
import PlaybackStatus
import PlayerCommand
import androidx.compose.runtime.mutableStateOf

/** Records commands and mirrors Load/Play/Pause into its playback state. */
internal class FakeMediaPlayer : MediaPlayerWrapper {
    val dispatched = mutableListOf<PlayerCommand>()
    override val playbackState = mutableStateOf(PlaybackState())
    override fun dispatch(command: PlayerCommand) {
        dispatched.add(command)
        when (command) {
            is PlayerCommand.Load -> playbackState.value = playbackState.value.copy(
                activeTrackId = command.trackId,
                status = PlaybackStatus.READY,
                isPlaying = command.autoPlay
            )
            PlayerCommand.Pause -> playbackState.value = playbackState.value.copy(isPlaying = false)
            PlayerCommand.Play -> playbackState.value = playbackState.value.copy(isPlaying = true)
            else -> Unit
        }
    }
}
