import androidx.compose.runtime.State

// ── Enums & value types ───────────────────────────────────────────────────────

enum class RecorderStatus {
    /** Nothing recorded yet, or after Stop/Cancel/Release. */
    IDLE,
    /** Actively capturing audio. */
    RECORDING,
    /** Recording is paused; can be resumed. */
    PAUSED,
    /** Recording finished and file is ready — [RecordingState.cachedFilePath] is set. */
    STOPPED
}

/**
 * Immutable configuration supplied once at construction time.
 *
 * @param sampleRateHz Sample rate in Hz (default 44 100).
 * @param bitRateKbps  AAC encoding bit-rate in kbps (default 128).
 * @param timeoutMs    Optional limit on recorded time in milliseconds (paused time does not count).
 *                     When reached, recording stops and the file is kept, exactly as if
 *                     [RecorderCommand.Stop] was dispatched ([RecorderStatus.STOPPED] with
 *                     [RecordingState.cachedFilePath]). `null` (default) = no limit; it runs until stopped.
 */
data class RecorderConfig(
    val sampleRateHz: Int = 44_100,
    val bitRateKbps: Int = 128,
    val timeoutMs: Long? = null
) {
    init {
        require(timeoutMs == null || timeoutMs > 0) { "timeoutMs must be positive, was $timeoutMs" }
    }
}

/**
 * Immutable snapshot of recorder state observed by the UI.
 *
 * @param status         Current lifecycle status.
 * @param elapsedMs      Wall-clock elapsed recording time in milliseconds.
 *                       Frozen while [status] == [RecorderStatus.PAUSED].
 * @param amplitude      Normalised input level in [0, 1]. 0 = silence, 1 = max.
 * @param cachedFilePath Absolute path to the recorded M4A file.
 *                       Non-null only when [status] == [RecorderStatus.STOPPED].
 * @param error          Last error, if any. Does not block future commands.
 */
data class RecordingState(
    val status: RecorderStatus = RecorderStatus.IDLE,
    val elapsedMs: Long = 0L,
    val amplitude: Float = 0f,
    val cachedFilePath: String? = null,
    val error: RecorderError? = null
)

// ── Errors ────────────────────────────────────────────────────────────────────

sealed interface RecorderError {
    val message: String

    /** Microphone permission was not granted. */
    data class PermissionDenied(
        override val message: String = "Microphone permission not granted"
    ) : RecorderError

    /** Engine failed to initialise (bad config, codec unavailable, etc.). */
    data class SetupFailed(override val message: String) : RecorderError

    /** File I/O failure (stop/flush failed). */
    data class IoError(override val message: String) : RecorderError

    data class Unknown(override val message: String) : RecorderError
}

// ── Commands (what the UI dispatches) ─────────────────────────────────────────

sealed interface RecorderCommand {
    /**
     * Start a fresh recording session.
     * Silently replaces any active session without surfacing a [RecorderError].
     */
    data object Start : RecorderCommand

    /** Pause an active recording. No-op if already [RecorderStatus.PAUSED]. */
    data object Pause : RecorderCommand

    /** Resume a paused recording. No-op if already [RecorderStatus.RECORDING]. */
    data object Resume : RecorderCommand

    /**
     * Stop recording and flush the file to cache.
     * [RecordingState.cachedFilePath] will be populated on success.
     */
    data object Stop : RecorderCommand

    /**
     * Discard the current recording without saving.
     * Resets state to [RecorderStatus.IDLE] and deletes the partial file.
     */
    data object Cancel : RecorderCommand

    /**
     * Release all native resources and cancel the coroutine scope.
     * Must be called when the recorder is no longer needed (e.g. `onDispose`).
     */
    data object Release : RecorderCommand
}

// ── Entry-point interface ─────────────────────────────────────────────────────

interface VoiceRecorderWrapper {
    /** Compose [State] — no `collectAsState()` needed; use `val state by wrapper.recordingState`. */
    val recordingState: State<RecordingState>
    fun dispatch(command: RecorderCommand)
}
