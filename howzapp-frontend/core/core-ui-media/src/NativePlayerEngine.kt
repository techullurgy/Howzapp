
import kotlinx.coroutines.flow.SharedFlow

sealed interface EngineCommand {
    data class Load(
        val generationId: Int,
        val request: MediaRequest,
        val autoPlay: Boolean = true
    ) : EngineCommand

    data object Play : EngineCommand
    data object Pause : EngineCommand
    data class SeekTo(val positionMs: Long) : EngineCommand
    data class SetSpeed(val speed: Float) : EngineCommand
    data class SetMuted(val muted: Boolean) : EngineCommand
    data object Stop : EngineCommand
    data object Release : EngineCommand
}

sealed interface NativePlayerEvent {
    val generationId: Int

    data class StateChanged(
        override val generationId: Int,
        val status: PlaybackStatus,
        val isPlaying: Boolean,
        val durationMs: Long,
        val playbackSpeed: Float,
        val isMuted: Boolean
    ) : NativePlayerEvent

    data class Error(
        override val generationId: Int,
        val error: PlayerError
    ) : NativePlayerEvent
}

interface NativePlayerEngine {
    val events: SharedFlow<NativePlayerEvent>
    val currentPositionMs: Long
    val bufferedPositionMs: Long

    fun dispatch(command: EngineCommand)
}

expect fun provideNativePlayerEngine(context: MediaPlatformContext, config: PlayerConfig): NativePlayerEngine