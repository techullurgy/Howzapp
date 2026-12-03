package com.techullurgy.howzapp.core.ui.camera

import androidx.appstate.statestore.StateStore
import androidx.appstate.statestore.StateStoreKey
import androidx.compose.runtime.State
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

private class CameraStateKey(config: CameraConfig) : StateStoreKey<CameraState>(
    defaultValue = CameraState(lens = config.initialLens, maxVideoDurationMs = config.maxVideoDurationMs)
)

/**
 * Platform-agnostic [CameraWrapper] with a Unidirectional Data Flow, like the voice recorder:
 *
 * ```
 * UI ──dispatch(CameraCommand)──▶ DefaultCameraWrapper ──CameraEngineCommand──▶ NativeCameraEngine
 *                                          ▲                                          │
 *                                          └──────── NativeCameraEvent (SharedFlow) ◀─┘
 *                                          │
 * UI ◀──cameraState (Compose State)── StateStore
 * ```
 *
 * ### Requests and sessions
 * Each photo gets a request id and each recording a session id; events whose id is not the
 * current one (a cancelled or superseded capture) are dropped.
 *
 * ### Video limit
 * The wrapper ticks [CameraState.recordingElapsedMs] every 100 ms and stops the recording at
 * [CameraConfig.maxVideoDurationMs]; the engine also enforces the limit natively where it can.
 * Either way the clip is kept and delivered as a normal [CameraCapture.Video].
 *
 * All state changes run on [mainDispatcher], so the counters need no synchronisation.
 */
class DefaultCameraWrapper internal constructor(
    val engine: NativeCameraEngine,
    private val newPhotoFilePath: () -> String,
    private val newVideoFilePath: () -> String,
    private val config: CameraConfig = CameraConfig(),
    private val stateStore: StateStore = StateStore(),
    mainDispatcher: CoroutineDispatcher = Dispatchers.Main.immediate,
) : CameraWrapper {

    /** Production constructor: the platform context supplies the engine and the capture file paths. */
    constructor(
        context: CameraPlatformContext,
        config: CameraConfig = CameraConfig(),
        mainDispatcher: CoroutineDispatcher = Dispatchers.Main.immediate,
    ) : this(
        engine = provideNativeCameraEngine(context),
        newPhotoFilePath = context::newPhotoFilePath,
        newVideoFilePath = context::newVideoFilePath,
        config = config,
        mainDispatcher = mainDispatcher,
    )

    private val scope = CoroutineScope(SupervisorJob() + mainDispatcher)
    private val stateKey = CameraStateKey(config)

    override val cameraState: State<CameraState> = stateStore.getState(stateKey)

    private val current: CameraState get() = cameraState.value

    private var photoRequestId = 0
    private var recordingSessionId = 0
    private var elapsedTickerJob: Job? = null

    init {
        scope.launch { engine.events.collect(::onEngineEvent) }
    }

    private fun update(transform: (CameraState) -> CameraState) {
        stateStore.updateState(stateKey) { transform(it) }
    }

    // ── Engine events ─────────────────────────────────────────────────────────

    private fun onEngineEvent(event: NativeCameraEvent) {
        when (event) {
            is NativeCameraEvent.Opened -> update {
                it.copy(
                    status = if (it.status == CameraStatus.RECORDING) it.status else CameraStatus.READY,
                    lens = event.lens,
                    availableLenses = event.capabilities.availableLenses,
                    hasFlash = event.capabilities.hasFlash,
                    torchEnabled = false,
                    minZoomRatio = event.capabilities.minZoomRatio,
                    maxZoomRatio = event.capabilities.maxZoomRatio,
                    zoomRatio = 1f.coerceIn(event.capabilities.minZoomRatio, event.capabilities.maxZoomRatio),
                )
            }

            NativeCameraEvent.Closed -> {
                stopElapsedTicker()
                update { it.copy(status = CameraStatus.CLOSED, torchEnabled = false, recordingElapsedMs = 0L) }
            }

            is NativeCameraEvent.ZoomChanged -> update { it.copy(zoomRatio = event.ratio) }

            is NativeCameraEvent.TorchChanged -> update { it.copy(torchEnabled = event.enabled) }

            is NativeCameraEvent.PhotoSaved -> {
                if (event.requestId != photoRequestId) return
                update {
                    it.copy(
                        status = if (it.status == CameraStatus.TAKING_PHOTO) CameraStatus.READY else it.status,
                        lastCapture = CameraCapture.Photo(event.filePath),
                    )
                }
            }

            is NativeCameraEvent.RecordingStarted -> {
                if (event.sessionId != recordingSessionId) return
                startElapsedTicker()
            }

            is NativeCameraEvent.VideoSaved -> {
                if (event.sessionId != recordingSessionId) return
                stopElapsedTicker()
                update {
                    it.copy(
                        status = if (it.status == CameraStatus.RECORDING) CameraStatus.READY else it.status,
                        recordingElapsedMs = 0L,
                        lastCapture = CameraCapture.Video(event.filePath, event.durationMs),
                    )
                }
            }

            is NativeCameraEvent.RecordingCancelled -> Unit // State was reset when Cancel was dispatched.

            is NativeCameraEvent.Error -> onEngineError(event)
        }
    }

    private fun onEngineError(event: NativeCameraEvent.Error) {
        val sessionId = event.sessionId
        if (sessionId != null && sessionId != photoRequestId && sessionId != recordingSessionId) return
        if (event.error is CameraError.RecordingFailed || current.status == CameraStatus.RECORDING) stopElapsedTicker()
        update {
            it.copy(
                status = when {
                    event.error is CameraError.Unsupported -> CameraStatus.UNSUPPORTED
                    it.status == CameraStatus.OPENING -> CameraStatus.CLOSED
                    it.status == CameraStatus.TAKING_PHOTO || it.status == CameraStatus.RECORDING -> CameraStatus.READY
                    else -> it.status
                },
                recordingElapsedMs = if (it.status == CameraStatus.RECORDING) 0L else it.recordingElapsedMs,
                error = event.error,
            )
        }
    }

    // ── Commands ──────────────────────────────────────────────────────────────

    override fun dispatch(command: CameraCommand) {
        scope.launch { handle(command) }
    }

    private fun handle(command: CameraCommand) {
        when (command) {
            CameraCommand.Open -> {
                if (current.status != CameraStatus.CLOSED) return
                update { it.copy(status = CameraStatus.OPENING) }
                engine.dispatch(CameraEngineCommand.Open(current.lens, config))
            }

            CameraCommand.Close -> {
                if (current.status == CameraStatus.CLOSED || current.status == CameraStatus.UNSUPPORTED) return
                if (current.status == CameraStatus.RECORDING) stopRecording()
                engine.dispatch(CameraEngineCommand.Close)
            }

            CameraCommand.TakePhoto -> {
                if (!current.canCapture) return
                photoRequestId++
                update { it.copy(status = CameraStatus.TAKING_PHOTO) }
                engine.dispatch(
                    CameraEngineCommand.TakePhoto(photoRequestId, newPhotoFilePath(), current.flashMode)
                )
            }

            CameraCommand.StartRecording -> {
                if (!current.canCapture) return
                recordingSessionId++
                stopElapsedTicker()
                update { it.copy(status = CameraStatus.RECORDING, recordingElapsedMs = 0L) }
                engine.dispatch(
                    CameraEngineCommand.StartRecording(recordingSessionId, newVideoFilePath(), config)
                )
            }

            CameraCommand.StopRecording -> if (current.status == CameraStatus.RECORDING) stopRecording()

            CameraCommand.CancelRecording -> {
                if (current.status != CameraStatus.RECORDING) return
                recordingSessionId++ // drops the cancelled recording's remaining events
                stopElapsedTicker()
                update { it.copy(status = CameraStatus.READY, recordingElapsedMs = 0L) }
                engine.dispatch(CameraEngineCommand.CancelRecording)
            }

            CameraCommand.SwitchLens -> {
                if (!current.canSwitchLens) return
                val next = if (current.lens == CameraLens.BACK) CameraLens.FRONT else CameraLens.BACK
                update { it.copy(status = CameraStatus.OPENING, lens = next) }
                engine.dispatch(CameraEngineCommand.SwitchLens(next))
            }

            is CameraCommand.SetFlashMode -> update { it.copy(flashMode = command.mode) }

            is CameraCommand.SetTorch -> {
                if (!current.hasFlash || (current.status != CameraStatus.READY && current.status != CameraStatus.RECORDING)) return
                engine.dispatch(CameraEngineCommand.SetTorch(command.enabled))
            }

            is CameraCommand.SetZoomRatio -> {
                if (current.status != CameraStatus.READY && current.status != CameraStatus.RECORDING) return
                val ratio = command.ratio.coerceIn(current.minZoomRatio, current.maxZoomRatio)
                update { it.copy(zoomRatio = ratio) }
                engine.dispatch(CameraEngineCommand.SetZoomRatio(ratio))
            }

            is CameraCommand.FocusAt -> {
                if (current.status != CameraStatus.READY && current.status != CameraStatus.RECORDING) return
                engine.dispatch(CameraEngineCommand.FocusAt(command.x.coerceIn(0f, 1f), command.y.coerceIn(0f, 1f)))
            }

            CameraCommand.ConsumeCapture -> update { it.copy(lastCapture = null) }

            CameraCommand.DismissError -> update { it.copy(error = null) }

            CameraCommand.Release -> {
                photoRequestId++
                recordingSessionId++
                stopElapsedTicker()
                engine.dispatch(CameraEngineCommand.Release)
                update { CameraState(lens = config.initialLens, maxVideoDurationMs = config.maxVideoDurationMs) }
                scope.cancel()
            }
        }
    }

    /** Asks the engine to finalise the clip; it arrives as [NativeCameraEvent.VideoSaved]. */
    private fun stopRecording() {
        stopElapsedTicker()
        engine.dispatch(CameraEngineCommand.StopRecording)
    }

    // ── Elapsed ticker + limit ────────────────────────────────────────────────

    private fun startElapsedTicker() {
        if (elapsedTickerJob?.isActive == true) return
        elapsedTickerJob = scope.launch {
            var elapsed = 0L
            while (isActive) {
                delay(TICK_MS.milliseconds)
                elapsed += TICK_MS
                update { it.copy(recordingElapsedMs = elapsed) }
                if (elapsed >= config.maxVideoDurationMs) {
                    // The limit keeps the clip: same as the user stopping it.
                    stopRecording()
                    return@launch
                }
            }
        }
    }

    private fun stopElapsedTicker() {
        elapsedTickerJob?.cancel()
        elapsedTickerJob = null
    }

    private companion object {
        const val TICK_MS = 100L
    }
}
