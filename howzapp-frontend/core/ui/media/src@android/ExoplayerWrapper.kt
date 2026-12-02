
import android.content.Context
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlin.concurrent.atomics.AtomicInt
import kotlin.concurrent.atomics.ExperimentalAtomicApi

@OptIn(UnstableApi::class)
@kotlin.OptIn(ExperimentalAtomicApi::class)
class ExoPlayerWrapper(
    context: Context,
    private val mediaSourceProvider: MediaSourceProvider,
    config: PlayerConfig = PlayerConfig(),
    exoPlayerCustomizer: (ExoPlayer.Builder.() -> Unit)? = null
) : NativePlayerEngine {

    val nativePlayer: ExoPlayer = ExoPlayer.Builder(context.applicationContext)
        .setLooper(Looper.getMainLooper())
        .apply {
            val contentType = when (config.audioContentType) {
                AudioContentType.SPEECH -> C.AUDIO_CONTENT_TYPE_SPEECH
                AudioContentType.MUSIC -> C.AUDIO_CONTENT_TYPE_MUSIC
                AudioContentType.MOVIE -> C.AUDIO_CONTENT_TYPE_MOVIE
            }
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(contentType)
                    .build(),
                config.handleAudioFocus
            )
            if (config.keepScreenOrCpuAwake) {
                setWakeMode(C.WAKE_MODE_NETWORK)
            }
            exoPlayerCustomizer?.invoke(this)
        }
        .build()
        .apply {
            videoScalingMode = when (config.videoScalingMode) {
                VideoScalingMode.FIT -> C.VIDEO_SCALING_MODE_SCALE_TO_FIT
                VideoScalingMode.CROP -> C.VIDEO_SCALING_MODE_SCALE_TO_FIT_WITH_CROPPING
            }
            volume = if (config.startMuted) 0f else 1f
        }

    private val _events = MutableSharedFlow<NativePlayerEvent>(
        extraBufferCapacity = 32,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    override val events: SharedFlow<NativePlayerEvent> = _events.asSharedFlow()

    override val currentPositionMs: Long
        get() = nativePlayer.currentPosition.coerceAtLeast(0L)

    override val bufferedPositionMs: Long
        get() = nativePlayer.bufferedPosition.coerceAtLeast(0L)

    private val activeGenerationId = AtomicInt(-1)

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            if (activeGenerationId.load() < 0) return
            if (events.containsAny(
                    Player.EVENT_PLAYBACK_STATE_CHANGED,
                    Player.EVENT_IS_PLAYING_CHANGED,
                    Player.EVENT_PLAY_WHEN_READY_CHANGED,
                    Player.EVENT_POSITION_DISCONTINUITY,
                    Player.EVENT_PLAYBACK_PARAMETERS_CHANGED,
                    Player.EVENT_VOLUME_CHANGED
                )
            ) {
                emitStateSnapshot()
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            val gen = activeGenerationId.load()
            if (gen < 0) return
            _events.tryEmit(NativePlayerEvent.Error(generationId = gen, error = mapError(error)))
        }
    }

    init {
        nativePlayer.addListener(listener)
    }

    override fun dispatch(command: EngineCommand) {
        when (command) {
            is EngineCommand.Load -> {
                activeGenerationId.store(command.generationId)
                runCatching {
                    val source = mediaSourceProvider.create(command.request)
                    nativePlayer.setMediaSource(source)
                    nativePlayer.playWhenReady = command.autoPlay
                    nativePlayer.prepare()
                }.onFailure { throwable ->
                    _events.tryEmit(
                        NativePlayerEvent.Error(
                            generationId = command.generationId,
                            error = PlayerError.Unknown(throwable.message ?: "Failed to load media")
                        )
                    )
                }
            }
            EngineCommand.Play -> {
                if (nativePlayer.playbackState == Player.STATE_IDLE) nativePlayer.prepare()
                if (nativePlayer.playbackState == Player.STATE_ENDED) nativePlayer.seekTo(0L)
                nativePlayer.play()
            }
            EngineCommand.Pause -> nativePlayer.pause()
            is EngineCommand.SeekTo -> {
                nativePlayer.seekTo(command.positionMs.coerceAtLeast(0L))
                emitStateSnapshot()
            }
            is EngineCommand.SetSpeed -> {
                nativePlayer.playbackParameters = PlaybackParameters(command.speed)
            }
            is EngineCommand.SetMuted -> {
                nativePlayer.volume = if (command.muted) 0f else 1f
            }
            EngineCommand.Stop -> {
                activeGenerationId.store(-1)
                nativePlayer.stop()
                nativePlayer.clearMediaItems()
            }
            EngineCommand.Release -> {
                activeGenerationId.store(-1)
                nativePlayer.removeListener(listener)
                nativePlayer.stop()
                nativePlayer.clearMediaItems()
                nativePlayer.release()
            }
        }
    }

    private fun emitStateSnapshot() {
        val gen = activeGenerationId.load()
        if (gen < 0) return

        val status = when (nativePlayer.playbackState) {
            Player.STATE_BUFFERING -> PlaybackStatus.BUFFERING
            Player.STATE_READY -> PlaybackStatus.READY
            Player.STATE_ENDED -> PlaybackStatus.ENDED
            else -> PlaybackStatus.IDLE
        }
        val duration = nativePlayer.duration.takeIf { it != C.TIME_UNSET } ?: 0L

        _events.tryEmit(
            NativePlayerEvent.StateChanged(
                generationId = gen,
                status = status,
                isPlaying = nativePlayer.isPlaying,
                durationMs = duration,
                playbackSpeed = nativePlayer.playbackParameters.speed,
                isMuted = nativePlayer.volume == 0f
            )
        )
    }

    private fun mapError(error: PlaybackException): PlayerError {
        val msg = error.localizedMessage ?: "Playback error (${error.errorCodeName})"
        return when (error.errorCode) {
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
            PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS -> PlayerError.Network(msg)

            PlaybackException.ERROR_CODE_DRM_PROVISIONING_FAILED,
            PlaybackException.ERROR_CODE_DRM_LICENSE_ACQUISITION_FAILED,
            PlaybackException.ERROR_CODE_DRM_SCHEME_UNSUPPORTED -> PlayerError.Drm(msg)

            PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED,
            PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
            PlaybackException.ERROR_CODE_DECODING_FAILED -> PlayerError.UnsupportedOrCorrupt(msg)

            else -> PlayerError.Unknown(msg)
        }
    }
}