package com.techullurgy.howzapp.core.ui.camera

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State

// ── Value types ───────────────────────────────────────────────────────────────

enum class CameraLens { BACK, FRONT }

/** Flash for photos. While recording video, use [CameraCommand.SetTorch] instead. */
enum class FlashMode { OFF, ON, AUTO }

enum class CameraStatus {
    /** Camera not running (before [CameraCommand.Open], after [CameraCommand.Close]). */
    CLOSED,
    /** Starting, or switching lens. */
    OPENING,
    /** Preview running; can take a photo or start recording. */
    READY,
    TAKING_PHOTO,
    RECORDING,
    /** This platform has no camera support (desktop). */
    UNSUPPORTED,
}

/**
 * Supplied once at construction.
 *
 * @param initialLens        Lens used by the first [CameraCommand.Open].
 * @param maxVideoDurationMs Recording stops at this length and the clip is kept (delivered as a
 *                           normal [CameraCapture.Video]).
 * @param recordAudio        Record microphone audio with videos (needs the microphone permission).
 */
data class CameraConfig(
    val initialLens: CameraLens = CameraLens.BACK,
    val maxVideoDurationMs: Long = 60_000L,
    val recordAudio: Boolean = true,
)

/** What the opened camera can do; reported by the engine when it opens. */
@Immutable
data class CameraCapabilities(
    val availableLenses: Set<CameraLens>,
    val hasFlash: Boolean,
    val minZoomRatio: Float,
    val maxZoomRatio: Float,
)

/** A finished capture; stays in [CameraState.lastCapture] until [CameraCommand.ConsumeCapture]. */
sealed interface CameraCapture {
    val filePath: String

    data class Photo(override val filePath: String) : CameraCapture

    data class Video(override val filePath: String, val durationMs: Long) : CameraCapture
}

/**
 * Immutable snapshot observed by the UI.
 *
 * @param recordingElapsedMs Length of the running recording; 0 when not recording.
 * @param error              Last error, if any; cleared by [CameraCommand.DismissError]. Does not
 *                           block later commands.
 */
@Immutable
data class CameraState(
    val status: CameraStatus = CameraStatus.CLOSED,
    val lens: CameraLens = CameraLens.BACK,
    val availableLenses: Set<CameraLens> = emptySet(),
    val hasFlash: Boolean = false,
    val flashMode: FlashMode = FlashMode.OFF,
    val torchEnabled: Boolean = false,
    val zoomRatio: Float = 1f,
    val minZoomRatio: Float = 1f,
    val maxZoomRatio: Float = 1f,
    val recordingElapsedMs: Long = 0L,
    val maxVideoDurationMs: Long = CameraConfig().maxVideoDurationMs,
    val lastCapture: CameraCapture? = null,
    val error: CameraError? = null,
) {
    val canCapture: Boolean get() = status == CameraStatus.READY
    val canSwitchLens: Boolean get() = availableLenses.size > 1 && status == CameraStatus.READY
}

// ── Errors ────────────────────────────────────────────────────────────────────

sealed interface CameraError {
    val message: String

    /** Camera (or, for video with audio, microphone) permission not granted. */
    data class PermissionDenied(override val message: String = "Camera permission not granted") : CameraError

    /** No camera, or it could not be opened / is in use by another app. */
    data class CameraUnavailable(override val message: String) : CameraError

    data class CaptureFailed(override val message: String) : CameraError

    data class RecordingFailed(override val message: String) : CameraError

    data class Unsupported(override val message: String = "The camera is not supported on this platform") : CameraError
}

// ── Commands (what the UI dispatches) ─────────────────────────────────────────

sealed interface CameraCommand {
    /** Start the camera ([CameraPreview] does this while it is on screen and started). */
    data object Open : CameraCommand

    /** Stop the camera. A running recording is stopped first and its clip kept. */
    data object Close : CameraCommand

    /** Take a photo with the current [FlashMode]. Only when [CameraState.canCapture]. */
    data object TakePhoto : CameraCommand

    /** Start a video; it stops by itself at [CameraConfig.maxVideoDurationMs]. */
    data object StartRecording : CameraCommand

    /** Stop the video and keep it ([CameraState.lastCapture] becomes a [CameraCapture.Video]). */
    data object StopRecording : CameraCommand

    /** Stop the video and delete it. */
    data object CancelRecording : CameraCommand

    /** Switch between the front and back camera (not while recording). */
    data object SwitchLens : CameraCommand

    data class SetFlashMode(val mode: FlashMode) : CameraCommand

    /** Continuous light (the flash LED), e.g. while recording. */
    data class SetTorch(val enabled: Boolean) : CameraCommand

    /** Clamped to the camera's zoom range. */
    data class SetZoomRatio(val ratio: Float) : CameraCommand

    /**
     * Focus and meter at a point of the camera image, normalised to 0..1 (the platform preview
     * converts a tap on the view into these coordinates).
     */
    data class FocusAt(val x: Float, val y: Float) : CameraCommand

    /** The UI handled [CameraState.lastCapture]. */
    data object ConsumeCapture : CameraCommand

    data object DismissError : CameraCommand

    /** Release all native resources; the wrapper cannot be used afterwards (e.g. `onDispose`). */
    data object Release : CameraCommand
}

// ── Entry-point interface ─────────────────────────────────────────────────────

interface CameraWrapper {
    /** Compose [State]: `val state by wrapper.cameraState`. */
    val cameraState: State<CameraState>
    fun dispatch(command: CameraCommand)
}
