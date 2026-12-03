package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation

import AudioContentType
import DefaultMediaPlayerWrapper
import MediaPlayerWrapper
import MediaRequest
import PlaybackState
import PlaybackStatus
import PlayerCommand
import PlayerConfig
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import mediaPlatformContext
import com.techullurgy.howzapp.feature.chats.presentation.impl.di.conversationScopeModule

/** What the conversation is playing right now; [Idle] when nothing is active. */
@Immutable
internal data class AudioPlayback(
    val activeMessageId: String? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
) {
    companion object {
        val Idle = AudioPlayback()
    }
}

/**
 * Owns the conversation's single audio player; voice notes only observe [playback] and ask it to
 * play, pause or seek.
 *
 * - The player is created on demand when a voice note starts and released when playback stops
 *   or ends, and when the ConversationScope closes (see conversationScopeModule).
 * - [pause] and [seekTo] only act on the active message; [play] on another message switches to it.
 * - After [release] the coordinator stays usable: the next [play] creates a fresh player.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class ConversationAudioCoordinator(
    private val playerFactory: () -> MediaPlayerWrapper = ::createSpeechPlayer,
    mainDispatcher: CoroutineDispatcher = Dispatchers.Main.immediate,
) {
    private val scope = CoroutineScope(SupervisorJob() + mainDispatcher)
    private val mediaPlayerFlow = MutableStateFlow<MediaPlayerWrapper?>(null)
    private var endOfPlaybackWatcher: Job? = null

    private val _activeAudioMessageId = MutableStateFlow<String?>(null)
    val activeAudioMessageId: StateFlow<String?> = _activeAudioMessageId.asStateFlow()

    // Requested state, used until the player reports the loaded track.
    private val requestedPlaying = MutableStateFlow(false)

    private val playerState = mediaPlayerFlow.flatMapLatest { player ->
        if (player == null) flowOf(PlaybackState()) else snapshotFlow { player.playbackState.value }
    }

    val playback: StateFlow<AudioPlayback> = combine(
        _activeAudioMessageId,
        requestedPlaying,
        playerState
    ) { activeId, requested, state ->
        when {
            activeId == null -> AudioPlayback.Idle
            state.activeTrackId == activeId -> AudioPlayback(
                activeMessageId = activeId,
                isPlaying = state.isPlaying,
                positionMs = state.currentPositionMs,
                durationMs = state.durationMs
            )
            else -> AudioPlayback(activeMessageId = activeId, isPlaying = requested)
        }
    }.stateIn(scope, SharingStarted.Eagerly, AudioPlayback.Idle)

    /** Plays the audio file at [localPath]; the player only plays files that are on the device. */
    fun play(messageId: String, localPath: String) {
        if (_activeAudioMessageId.value == messageId) {
            if (!isPlayingNow()) {
                mediaPlayerFlow.value?.dispatch(PlayerCommand.Play)
                requestedPlaying.value = true
            }
            return
        }

        _activeAudioMessageId.value = messageId
        requestedPlaying.value = true
        obtainPlayer().dispatch(
            PlayerCommand.Load(
                trackId = messageId,
                request = MediaRequest.Local(localPath, isAudioOnly = true),
                autoPlay = true
            )
        )
    }

    fun pause(messageId: String) {
        if (_activeAudioMessageId.value == messageId && isPlayingNow()) {
            mediaPlayerFlow.value?.dispatch(PlayerCommand.Pause)
            requestedPlaying.value = false
        }
    }

    fun togglePlayback(messageId: String, localPath: String) {
        if (_activeAudioMessageId.value == messageId && isPlayingNow()) {
            pause(messageId)
        } else {
            play(messageId, localPath)
        }
    }

    fun seekTo(messageId: String, positionMs: Long) {
        if (_activeAudioMessageId.value == messageId) {
            mediaPlayerFlow.value?.dispatch(PlayerCommand.SeekTo(positionMs))
        }
    }

    /** Releases the player, if any. The next [play] creates a fresh one. */
    fun stopPlayback() {
        endOfPlaybackWatcher?.cancel()
        endOfPlaybackWatcher = null
        mediaPlayerFlow.value?.dispatch(PlayerCommand.Release)
        mediaPlayerFlow.value = null
        _activeAudioMessageId.value = null
        requestedPlaying.value = false
    }

    /** Called when the ConversationScope closes. Safe to call repeatedly. */
    fun release() {
        stopPlayback()
    }

    private fun isPlayingNow(): Boolean =
        mediaPlayerFlow.value?.playbackState?.value?.isPlaying ?: requestedPlaying.value

    private fun obtainPlayer(): MediaPlayerWrapper =
        mediaPlayerFlow.value ?: playerFactory().also { player ->
            mediaPlayerFlow.value = player
            endOfPlaybackWatcher = scope.launch {
                snapshotFlow { player.playbackState.value.status }
                    .filter { it == PlaybackStatus.ENDED }
                    .first()
                if (mediaPlayerFlow.value === player) stopPlayback()
            }
        }
}

internal fun createSpeechPlayer(): MediaPlayerWrapper =
    DefaultMediaPlayerWrapper(
        context = mediaPlatformContext(),
        config = PlayerConfig(audioContentType = AudioContentType.SPEECH)
    )
