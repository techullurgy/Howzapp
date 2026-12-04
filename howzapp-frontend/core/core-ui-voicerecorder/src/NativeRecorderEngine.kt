import kotlinx.coroutines.flow.SharedFlow

// ── Internal command hierarchy sent Wrapper → Engine ─────────────────────────

sealed interface RecorderEngineCommand {
    /**
     * @param sessionId     Monotonically-increasing generation counter.
     *                      Allows the wrapper to discard stale events from a
     *                      superseded session.
     * @param outputFilePath Absolute path where the engine must write the recording.
     * @param config         Encoding configuration.
     */
    data class Start(
        val sessionId: Int,
        val outputFilePath: String,
        val config: RecorderConfig
    ) : RecorderEngineCommand

    data object Pause : RecorderEngineCommand
    data object Resume : RecorderEngineCommand
    /** Flush and close the file. Engine emits [NativeRecorderEvent.Stopped] on success. */
    data object Stop : RecorderEngineCommand
    /** Stop and delete the partial file. Engine emits [NativeRecorderEvent.Cancelled]. */
    data object Cancel : RecorderEngineCommand
    data object Release : RecorderEngineCommand
}

// ── Internal event hierarchy pushed Engine → Wrapper ─────────────────────────

sealed interface NativeRecorderEvent {
    /** Recording started successfully. */
    data class Started(val sessionId: Int, val outputFilePath: String) : NativeRecorderEvent

    /**
     * Periodic amplitude snapshot polled at ~100 ms intervals while recording.
     * [amplitude] is normalised to [0, 1] (linear scale).
     */
    data class AmplitudeSnapshot(val sessionId: Int, val amplitude: Float) : NativeRecorderEvent

    data object Paused : NativeRecorderEvent
    data object Resumed : NativeRecorderEvent

    /** File has been flushed and is ready at the path from [Started]. */
    data object Stopped : NativeRecorderEvent

    /** Session was discarded; partial file has been deleted. */
    data object Cancelled : NativeRecorderEvent

    data class Error(val sessionId: Int, val error: RecorderError) : NativeRecorderEvent
}

// ── Platform-agnostic engine interface ───────────────────────────────────────

interface NativeRecorderEngine {
    val events: SharedFlow<NativeRecorderEvent>
    fun dispatch(command: RecorderEngineCommand)
}

expect fun provideNativeRecorderEngine(context: RecorderPlatformContext): NativeRecorderEngine
