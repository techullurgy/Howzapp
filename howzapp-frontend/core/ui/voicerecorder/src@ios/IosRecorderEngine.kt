@file:OptIn(
    kotlinx.cinterop.ExperimentalForeignApi::class,
    kotlinx.cinterop.BetaInteropApi::class
)

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCObjectVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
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
import platform.AVFAudio.*
import platform.CoreAudioTypes.kAudioFormatMPEG4AAC
import platform.Foundation.NSError
import platform.Foundation.NSNumber
import platform.Foundation.NSURL
import kotlin.math.pow

/**
 * iOS implementation of [NativeRecorderEngine] backed by [AVAudioRecorder].
 *
 * ### Audio format
 * AAC-LC in an MPEG-4 container (.m4a) — identical to the Android engine,
 * so files are cross-compatible with the `media` module's [MediaRequest.Local].
 *
 * ### Audio session
 * Uses [AVAudioSessionCategoryRecord], which silences other audio (music,
 * ringtones) while recording. The session is deactivated after Stop/Cancel/Release.
 *
 * ### Amplitude polling
 * [AVAudioRecorder.meteringEnabled] is set to `true`. We call [AVAudioRecorder.updateMeters]
 * and [AVAudioRecorder.peakPowerForChannel] every 100 ms to obtain a dB value in
 * [−160, 0]. This is converted to a linear [0, 1] scale via `10^(dB / 20)`.
 *
 * ### Max-duration
 * [AVAudioRecorder] has no built-in duration limit, so we implement one with a
 * coroutine-based countdown job. When the job fires it calls [handleStop]
 * directly, treating it as a normal stop (file is saved and surfaced to the UI).
 * The countdown runs continuously (it is NOT paused when recording is paused),
 * acting as a wall-clock upper bound on the session.
 */
class IosRecorderEngine : NativeRecorderEngine {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _events = MutableSharedFlow<NativeRecorderEvent>(
        extraBufferCapacity = 32,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    override val events: SharedFlow<NativeRecorderEvent> = _events.asSharedFlow()

    private var recorder: AVAudioRecorder? = null
    private var amplitudeJob: Job? = null
    private var maxDurationJob: Job? = null
    private var currentSessionId: Int = -1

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
        stopAllJobs()
        silentlyReleaseRecorder()

        currentSessionId = command.sessionId

        try {
            // Activate an exclusive recording session.
            val session = AVAudioSession.sharedInstance()
            session.setCategory(AVAudioSessionCategoryRecord, error = null)
            session.setActive(true, error = null)

            val url = NSURL.fileURLWithPath(command.outputFilePath)

            // Build the AVAudioRecorder settings dictionary.
            // kAudioFormatMPEG4AAC = 'aac ' (0x61616320) selects AAC-LC in an M4A container.
            val settings = mapOf<Any?, Any?>(
                AVFormatIDKey to NSNumber(unsignedInt = kAudioFormatMPEG4AAC),
                AVSampleRateKey to NSNumber(double = command.config.sampleRateHz.toDouble()),
                AVNumberOfChannelsKey to NSNumber(int = 1),
                AVEncoderBitRateKey to NSNumber(int = command.config.bitRateKbps * 1_000),
                AVEncoderAudioQualityKey to NSNumber(int = AVAudioQualityHigh.toInt()),
            )

            val newRecorder: AVAudioRecorder = memScoped {
                val errorPtr = alloc<ObjCObjectVar<NSError?>>()
                val r = AVAudioRecorder(uRL = url, settings = settings, error = errorPtr.ptr)
                val err = errorPtr.value
                if (err != null) {
                    _events.tryEmit(
                        NativeRecorderEvent.Error(
                            command.sessionId,
                            RecorderError.SetupFailed(err.localizedDescription)
                        )
                    )
                    return
                }
                r
            }

            newRecorder.meteringEnabled = true

            if (!newRecorder.prepareToRecord()) {
                _events.tryEmit(
                    NativeRecorderEvent.Error(
                        command.sessionId,
                        RecorderError.SetupFailed("AVAudioRecorder.prepareToRecord() failed")
                    )
                )
                return
            }

            if (!newRecorder.record()) {
                _events.tryEmit(
                    NativeRecorderEvent.Error(
                        command.sessionId,
                        RecorderError.SetupFailed("AVAudioRecorder.record() failed — check microphone permission")
                    )
                )
                return
            }

            recorder = newRecorder
            _events.tryEmit(
                NativeRecorderEvent.Started(
                    sessionId = command.sessionId,
                    outputFilePath = command.outputFilePath
                )
            )
            startAmplitudePolling(command.sessionId)
            startMaxDurationCountdown(command.config.maxDurationMs)

        } catch (e: Exception) {
            silentlyReleaseRecorder()
            _events.tryEmit(
                NativeRecorderEvent.Error(
                    command.sessionId,
                    RecorderError.SetupFailed(e.message ?: "Unknown setup error")
                )
            )
        }
    }

    private fun handlePause() {
        // Amplitude polling stops; max-duration countdown continues (wall-clock limit).
        recorder?.pause()
        amplitudeJob?.cancel()
        amplitudeJob = null
        _events.tryEmit(NativeRecorderEvent.Paused)
    }

    private fun handleResume() {
        recorder?.record()
        startAmplitudePolling(currentSessionId)
        _events.tryEmit(NativeRecorderEvent.Resumed)
    }

    /**
     * Flush and close the file. Called by explicit [RecorderEngineCommand.Stop]
     * AND by the max-duration coroutine.
     */
    private fun handleStop() {
        stopAllJobs()
        recorder?.stop()
        recorder = null
        deactivateAudioSession()
        _events.tryEmit(NativeRecorderEvent.Stopped)
    }

    private fun handleCancel() {
        stopAllJobs()
        recorder?.stop()
        recorder?.deleteRecording()   // AVAudioRecorder deletes the output file
        recorder = null
        deactivateAudioSession()
        _events.tryEmit(NativeRecorderEvent.Cancelled)
    }

    private fun handleRelease() {
        stopAllJobs()
        silentlyReleaseRecorder()
        scope.cancel()
    }

    // ── Amplitude polling ─────────────────────────────────────────────────────

    /**
     * Polls the meter every 100 ms. Converts [AVAudioRecorder.peakPowerForChannel]'s
     * dB value [−160, 0] to a linear normalised float [0, 1] via `10^(dB / 20)`.
     */
    private fun startAmplitudePolling(sessionId: Int) {
        amplitudeJob?.cancel()
        amplitudeJob = scope.launch {
            while (isActive) {
                delay(100L)
                val rec = recorder ?: break
                rec.updateMeters()
                val db = rec.peakPowerForChannel(0u)
                // 10^(0/20) = 1.0  (max signal)
                // 10^(-160/20) ≈ 0  (silence)
                val normalised = 10f.pow(db / 20f).coerceIn(0f, 1f)
                _events.tryEmit(
                    NativeRecorderEvent.AmplitudeSnapshot(
                        sessionId = sessionId,
                        amplitude = normalised
                    )
                )
            }
        }
    }

    // ── Max-duration countdown ────────────────────────────────────────────────

    /**
     * Fires [handleStop] after [durationMs] wall-clock milliseconds.
     * The countdown is NOT paused when recording is paused — it acts as an
     * absolute upper bound on the total session lifetime.
     */
    private fun startMaxDurationCountdown(durationMs: Long) {
        maxDurationJob?.cancel()
        maxDurationJob = scope.launch {
            delay(durationMs)
            handleStop()
        }
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private fun stopAllJobs() {
        amplitudeJob?.cancel(); amplitudeJob = null
        maxDurationJob?.cancel(); maxDurationJob = null
    }

    private fun silentlyReleaseRecorder() {
        try { recorder?.stop() } catch (_: Exception) {}
        recorder = null
        deactivateAudioSession()
    }

    private fun deactivateAudioSession() {
        AVAudioSession.sharedInstance().setActive(false, error = null)
    }
}

actual fun provideNativeRecorderEngine(context: RecorderPlatformContext): NativeRecorderEngine {
    return IosRecorderEngine()
}
