package com.techullurgy.howzapp.core.ui.camera

import kotlinx.coroutines.flow.SharedFlow

// ── Internal command hierarchy sent Wrapper → Engine ─────────────────────────

sealed interface CameraEngineCommand {
    data class Open(val lens: CameraLens, val config: CameraConfig) : CameraEngineCommand
    data object Close : CameraEngineCommand
    data class SwitchLens(val lens: CameraLens) : CameraEngineCommand

    /** Engine replies with [NativeCameraEvent.PhotoSaved] or an [NativeCameraEvent.Error] for [requestId]. */
    data class TakePhoto(val requestId: Int, val outputFilePath: String, val flashMode: FlashMode) : CameraEngineCommand

    /**
     * @param sessionId Generation counter; events of a superseded recording are dropped by the wrapper.
     * @param config    Carries the duration limit (also enforced natively where possible) and audio flag.
     */
    data class StartRecording(val sessionId: Int, val outputFilePath: String, val config: CameraConfig) : CameraEngineCommand

    /** Finalise the file; engine emits [NativeCameraEvent.VideoSaved]. */
    data object StopRecording : CameraEngineCommand

    /** Stop and delete the file; engine emits [NativeCameraEvent.RecordingCancelled]. */
    data object CancelRecording : CameraEngineCommand

    data class SetTorch(val enabled: Boolean) : CameraEngineCommand
    data class SetZoomRatio(val ratio: Float) : CameraEngineCommand
    data class FocusAt(val x: Float, val y: Float) : CameraEngineCommand
    data object Release : CameraEngineCommand
}

// ── Internal event hierarchy pushed Engine → Wrapper ─────────────────────────

sealed interface NativeCameraEvent {
    data class Opened(val lens: CameraLens, val capabilities: CameraCapabilities) : NativeCameraEvent
    data object Closed : NativeCameraEvent
    data class ZoomChanged(val ratio: Float) : NativeCameraEvent
    data class TorchChanged(val enabled: Boolean) : NativeCameraEvent
    data class PhotoSaved(val requestId: Int, val filePath: String) : NativeCameraEvent
    data class RecordingStarted(val sessionId: Int) : NativeCameraEvent

    /** Also emitted when the native duration limit stopped the recording. */
    data class VideoSaved(val sessionId: Int, val filePath: String, val durationMs: Long) : NativeCameraEvent
    data class RecordingCancelled(val sessionId: Int) : NativeCameraEvent

    /** [sessionId] is the photo request or recording it belongs to; null for camera-level errors. */
    data class Error(val sessionId: Int?, val error: CameraError) : NativeCameraEvent
}

// ── Platform-agnostic engine interface ───────────────────────────────────────

interface NativeCameraEngine {
    val events: SharedFlow<NativeCameraEvent>
    fun dispatch(command: CameraEngineCommand)
}

expect fun provideNativeCameraEngine(context: CameraPlatformContext): NativeCameraEngine
