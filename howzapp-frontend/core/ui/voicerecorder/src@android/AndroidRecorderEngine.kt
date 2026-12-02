import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

/**
 * Android implementation of [NativeRecorderEngine] backed by [MediaRecorder].
 *
 * ### Audio format
 * AAC-LC in an MPEG-4 container (.m4a). Natively playable by ExoPlayer via
 * [MediaRequest.Local], which allows the existing `media` module to play back
 * recordings without any extra transcoding.
 *
 * ### Amplitude polling
 * [MediaRecorder.getMaxAmplitude] resets its accumulator on every call, making
 * it ideal for a VU-meter: we poll at 100 ms intervals and normalise the raw
 * [0, 32768] PCM value to [0, 1].
 *
 * ### Max-duration
 * [MediaRecorder.setMaxDuration] fires [MediaRecorder.MEDIA_RECORDER_INFO_MAX_DURATION_REACHED]
 * through [MediaRecorder.OnInfoListener] on the main thread when the limit is
 * reached. We treat this as a normal stop — the file is flushed and surfaced
 * via [NativeRecorderEvent.Stopped].
 *
 * ### Pause / Resume
 * Requires API 24+ ([MediaRecorder.pause] / [MediaRecorder.resume]). Since the
 * Context-accepting constructor is already guarded behind API 31, the app's
 * effective minSdk is at minimum 24.
 */
class AndroidRecorderEngine(private val context: Context) : NativeRecorderEngine {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _events = MutableSharedFlow<NativeRecorderEvent>(
        extraBufferCapacity = 32,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    override val events: SharedFlow<NativeRecorderEvent> = _events.asSharedFlow()

    private var recorder: MediaRecorder? = null
    private var amplitudeJob: Job? = null

    /**
     * Mirrors the session ID and output path from the last [RecorderEngineCommand.Start].
     * Used when emitting [NativeRecorderEvent.Error] or deleting the partial file on cancel.
     */
    private var currentSessionId: Int = -1
    private var currentFilePath: String? = null

    override fun dispatch(command: RecorderEngineCommand) {
        when (command) {
            is RecorderEngineCommand.Start -> handleStart(command)
            RecorderEngineCommand.Pause   -> handlePause()
            RecorderEngineCommand.Resume  -> handleResume()
            RecorderEngineCommand.Stop    -> handleStop()
            RecorderEngineCommand.Cancel  -> handleCancel()
            RecorderEngineCommand.Release -> handleRelease()
        }
    }

    // ── Command handlers ──────────────────────────────────────────────────────

    private fun handleStart(command: RecorderEngineCommand.Start) {
        // Silently tear down any existing session before starting a new one.
        stopAmplitudePolling()
        silentlyReleaseRecorder()

        currentSessionId = command.sessionId
        currentFilePath = command.outputFilePath

        try {
            recorder = createMediaRecorder().apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioSamplingRate(command.config.sampleRateHz)
                setAudioEncodingBitRate(command.config.bitRateKbps * 1_000)
                setMaxDuration(command.config.maxDurationMs.toInt())
                setOutputFile(command.outputFilePath)

                // Treat reaching the max duration limit as a normal stop so the
                // recorded file is saved and surfaced to the UI (not discarded).
                setOnInfoListener { _, what, _ ->
                    if (what == MediaRecorder.MEDIA_RECORDER_INFO_MAX_DURATION_REACHED) {
                        handleStop()
                    }
                }

                prepare()
                start()
            }

            _events.tryEmit(
                NativeRecorderEvent.Started(
                    sessionId = command.sessionId,
                    outputFilePath = command.outputFilePath
                )
            )
            startAmplitudePolling(command.sessionId)

        } catch (e: SecurityException) {
            silentlyReleaseRecorder()
            _events.tryEmit(
                NativeRecorderEvent.Error(command.sessionId, RecorderError.PermissionDenied())
            )
        } catch (e: Exception) {
            silentlyReleaseRecorder()
            _events.tryEmit(
                NativeRecorderEvent.Error(
                    command.sessionId,
                    RecorderError.SetupFailed(e.message ?: "MediaRecorder setup failed")
                )
            )
        }
    }

    private fun handlePause() {
        try {
            recorder?.pause()
            stopAmplitudePolling()
            _events.tryEmit(NativeRecorderEvent.Paused)
        } catch (e: Exception) {
            _events.tryEmit(
                NativeRecorderEvent.Error(
                    currentSessionId,
                    RecorderError.Unknown(e.message ?: "Pause failed")
                )
            )
        }
    }

    private fun handleResume() {
        try {
            recorder?.resume()
            startAmplitudePolling(currentSessionId)
            _events.tryEmit(NativeRecorderEvent.Resumed)
        } catch (e: Exception) {
            _events.tryEmit(
                NativeRecorderEvent.Error(
                    currentSessionId,
                    RecorderError.Unknown(e.message ?: "Resume failed")
                )
            )
        }
    }

    /**
     * Flush and close the file. Called by the wrapper's [RecorderCommand.Stop]
     * and also by the max-duration [MediaRecorder.OnInfoListener].
     */
    private fun handleStop() {
        stopAmplitudePolling()
        try {
            recorder?.apply { stop(); release() }
            recorder = null
            _events.tryEmit(NativeRecorderEvent.Stopped)
        } catch (e: Exception) {
            silentlyReleaseRecorder()
            _events.tryEmit(
                NativeRecorderEvent.Error(
                    currentSessionId,
                    RecorderError.IoError(e.message ?: "Stop failed")
                )
            )
        }
    }

    private fun handleCancel() {
        stopAmplitudePolling()
        val path = currentFilePath
        currentFilePath = null
        try { recorder?.apply { stop(); release() } } catch (_: Exception) {}
        recorder = null
        if (path != null) {
            runCatching { File(path).delete() }
        }
        _events.tryEmit(NativeRecorderEvent.Cancelled)
    }

    private fun handleRelease() {
        stopAmplitudePolling()
        silentlyReleaseRecorder()
        scope.cancel()
    }

    // ── Amplitude polling ─────────────────────────────────────────────────────

    /**
     * Idempotent — cancels any running polling job before starting a new one.
     * Polls every 100 ms and normalises [MediaRecorder.getMaxAmplitude]'s
     * raw [0, 32768] value to a [0, 1] float.
     */
    private fun startAmplitudePolling(sessionId: Int) {
        amplitudeJob?.cancel()
        amplitudeJob = scope.launch {
            while (isActive) {
                delay(100L)
                val raw = recorder?.maxAmplitude ?: 0
                val normalised = (raw / 32_768f).coerceIn(0f, 1f)
                _events.tryEmit(
                    NativeRecorderEvent.AmplitudeSnapshot(
                        sessionId = sessionId,
                        amplitude = normalised
                    )
                )
            }
        }
    }

    private fun stopAmplitudePolling() {
        amplitudeJob?.cancel()
        amplitudeJob = null
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private fun silentlyReleaseRecorder() {
        try { recorder?.release() } catch (_: Exception) {}
        recorder = null
    }

    /**
     * Uses the Context-accepting constructor on API 31+ to avoid a deprecation
     * warning; falls back to the no-arg constructor on older APIs.
     */
    private fun createMediaRecorder(): MediaRecorder =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
}

actual fun provideNativeRecorderEngine(context: RecorderPlatformContext): NativeRecorderEngine {
    return AndroidRecorderEngine(context = context.context)
}
