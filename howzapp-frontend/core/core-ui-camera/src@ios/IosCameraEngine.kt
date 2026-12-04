@file:OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)

package com.techullurgy.howzapp.core.ui.camera

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCSignatureOverride
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import platform.AVFoundation.AVAuthorizationStatusAuthorized
import platform.AVFoundation.AVAuthorizationStatusNotDetermined
import platform.AVFoundation.AVCaptureDevice
import platform.AVFoundation.AVCaptureDeviceInput
import platform.AVFoundation.AVCaptureDevicePosition
import platform.AVFoundation.AVCaptureDevicePositionBack
import platform.AVFoundation.AVCaptureDevicePositionFront
import platform.AVFoundation.AVCaptureDeviceTypeBuiltInWideAngleCamera
import platform.AVFoundation.AVCaptureExposureModeAutoExpose
import platform.AVFoundation.AVCaptureFileOutput
import platform.AVFoundation.AVCaptureFileOutputRecordingDelegateProtocol
import platform.AVFoundation.AVCaptureFlashModeAuto
import platform.AVFoundation.AVCaptureFlashModeOff
import platform.AVFoundation.AVCaptureFlashModeOn
import platform.AVFoundation.AVCaptureFocusModeAutoFocus
import platform.AVFoundation.AVCaptureMovieFileOutput
import platform.AVFoundation.AVCapturePhoto
import platform.AVFoundation.AVCapturePhotoCaptureDelegateProtocol
import platform.AVFoundation.AVCapturePhotoOutput
import platform.AVFoundation.AVCapturePhotoSettings
import platform.AVFoundation.AVCaptureSession
import platform.AVFoundation.AVCaptureSessionPresetHigh
import platform.AVFoundation.AVCaptureTorchModeOff
import platform.AVFoundation.AVCaptureTorchModeOn
import platform.AVFoundation.AVErrorRecordingSuccessfullyFinishedKey
import platform.AVFoundation.AVMediaTypeAudio
import platform.AVFoundation.AVMediaTypeVideo
import platform.AVFoundation.authorizationStatusForMediaType
import platform.AVFoundation.defaultDeviceWithDeviceType
import platform.AVFoundation.fileDataRepresentation
import platform.AVFoundation.hasFlash
import platform.AVFoundation.hasTorch
import platform.AVFoundation.isFocusModeSupported
import platform.AVFoundation.exposurePointOfInterest
import platform.AVFoundation.exposurePointOfInterestSupported
import platform.AVFoundation.exposureMode
import platform.AVFoundation.focusMode
import platform.AVFoundation.focusPointOfInterest
import platform.AVFoundation.focusPointOfInterestSupported
import platform.AVFoundation.maxAvailableVideoZoomFactor
import platform.AVFoundation.minAvailableVideoZoomFactor
import platform.AVFoundation.requestAccessForMediaType
import platform.AVFoundation.torchMode
import platform.AVFoundation.videoZoomFactor
import platform.CoreGraphics.CGPointMake
import platform.CoreMedia.CMTimeGetSeconds
import platform.CoreMedia.CMTimeMakeWithSeconds
import platform.Foundation.NSError
import platform.Foundation.NSFileManager
import platform.Foundation.NSNumber
import platform.Foundation.NSURL
import platform.Foundation.writeToFile
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_queue_create

actual fun provideNativeCameraEngine(context: CameraPlatformContext): NativeCameraEngine = IosCameraEngine()

/**
 * AVFoundation engine: one [AVCaptureSession] with a photo output and a movie output, changed and
 * started on a private serial queue (startRunning blocks). The preview layer in
 * `PlatformCameraViewfinder` shows [session]. Results come back through the photo and recording
 * delegates, which are kept here so they stay alive while a capture runs.
 *
 * Asks for camera (and, for video with audio, microphone) access the first time; needs
 * `NSCameraUsageDescription` and `NSMicrophoneUsageDescription` in the app's Info.plist.
 */
internal class IosCameraEngine : NativeCameraEngine {

    override val events: SharedFlow<NativeCameraEvent>
        field = MutableSharedFlow<NativeCameraEvent>(extraBufferCapacity = 32, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    val session = AVCaptureSession()

    private val queue = dispatch_queue_create("howzapp.camera.session", null)
    private val photoOutput = AVCapturePhotoOutput()
    private val movieOutput = AVCaptureMovieFileOutput()
    private var videoInput: AVCaptureDeviceInput? = null
    private var audioInput: AVCaptureDeviceInput? = null
    private var configured = false

    private var photoDelegate: PhotoDelegate? = null
    private var recordingDelegate: RecordingDelegate? = null

    override fun dispatch(command: CameraEngineCommand) {
        dispatch_async(queue) { handle(command) }
    }

    private fun handle(command: CameraEngineCommand) {
        when (command) {
            is CameraEngineCommand.Open -> withAccess(AVMediaTypeVideo, CameraError.PermissionDenied()) { open(command.lens) }
            CameraEngineCommand.Close -> close()
            is CameraEngineCommand.SwitchLens -> if (!movieOutput.recording) useLens(command.lens)
            is CameraEngineCommand.TakePhoto -> takePhoto(command)
            is CameraEngineCommand.StartRecording -> {
                if (command.config.recordAudio) {
                    withAccess(
                        AVMediaTypeAudio,
                        CameraError.PermissionDenied("Microphone permission not granted"),
                        sessionId = command.sessionId,
                    ) { startRecording(command) }
                } else {
                    startRecording(command)
                }
            }
            CameraEngineCommand.StopRecording -> if (movieOutput.recording) movieOutput.stopRecording()
            CameraEngineCommand.CancelRecording -> {
                recordingDelegate?.cancelled = true
                if (movieOutput.recording) movieOutput.stopRecording()
            }
            is CameraEngineCommand.SetTorch -> withDevice { device ->
                if (device.hasTorch) {
                    device.torchMode = if (command.enabled) AVCaptureTorchModeOn else AVCaptureTorchModeOff
                    events.tryEmit(NativeCameraEvent.TorchChanged(command.enabled))
                }
            }
            is CameraEngineCommand.SetZoomRatio -> withDevice { device ->
                device.videoZoomFactor = command.ratio.toDouble()
                    .coerceIn(device.minAvailableVideoZoomFactor, device.maxAvailableVideoZoomFactor)
            }
            is CameraEngineCommand.FocusAt -> withDevice { device ->
                val point = CGPointMake(command.x.toDouble(), command.y.toDouble())
                if (device.focusPointOfInterestSupported && device.isFocusModeSupported(AVCaptureFocusModeAutoFocus)) {
                    device.focusPointOfInterest = point
                    device.focusMode = AVCaptureFocusModeAutoFocus
                }
                if (device.exposurePointOfInterestSupported) {
                    device.exposurePointOfInterest = point
                    device.exposureMode = AVCaptureExposureModeAutoExpose
                }
            }
            CameraEngineCommand.Release -> {
                close()
                photoDelegate = null
                recordingDelegate = null
            }
        }
    }

    // ── Access ────────────────────────────────────────────────────────────────

    /** Runs [block] on the session queue once access to [mediaType] is granted (asking if needed). */
    private fun withAccess(mediaType: String?, denied: CameraError, sessionId: Int? = null, block: () -> Unit) {
        when (AVCaptureDevice.authorizationStatusForMediaType(mediaType)) {
            AVAuthorizationStatusAuthorized -> block()
            AVAuthorizationStatusNotDetermined -> AVCaptureDevice.requestAccessForMediaType(mediaType) { granted ->
                dispatch_async(queue) {
                    if (granted) block() else events.tryEmit(NativeCameraEvent.Error(sessionId, denied))
                }
            }
            else -> events.tryEmit(NativeCameraEvent.Error(sessionId, denied))
        }
    }

    // ── Session ───────────────────────────────────────────────────────────────

    private fun open(lens: CameraLens) {
        if (!configured) {
            session.beginConfiguration()
            session.sessionPreset = AVCaptureSessionPresetHigh
            if (session.canAddOutput(photoOutput)) session.addOutput(photoOutput)
            if (session.canAddOutput(movieOutput)) session.addOutput(movieOutput)
            session.commitConfiguration()
            configured = true
        }
        if (!useLens(lens)) return
        if (!session.running) session.startRunning()
    }

    /** Puts [requested] (or the other lens, if this one is missing) on the session and reports Opened. */
    private fun useLens(requested: CameraLens): Boolean {
        val available = CameraLens.entries.filter { device(it) != null }.toSet()
        val lens = requested.takeIf { it in available } ?: available.firstOrNull()
        val device = lens?.let(::device)
        if (lens == null || device == null) {
            events.tryEmit(NativeCameraEvent.Error(null, CameraError.CameraUnavailable("This device has no camera")))
            return false
        }
        val input = AVCaptureDeviceInput.deviceInputWithDevice(device, null) as? AVCaptureDeviceInput
        if (input == null) {
            events.tryEmit(NativeCameraEvent.Error(null, CameraError.CameraUnavailable("The camera could not be opened")))
            return false
        }
        session.beginConfiguration()
        videoInput?.let(session::removeInput)
        if (session.canAddInput(input)) {
            session.addInput(input)
            videoInput = input
        }
        session.commitConfiguration()

        events.tryEmit(
            NativeCameraEvent.Opened(
                lens = lens,
                capabilities = CameraCapabilities(
                    availableLenses = available,
                    hasFlash = device.hasFlash,
                    minZoomRatio = device.minAvailableVideoZoomFactor.toFloat(),
                    // Digital zoom beyond this only gets blurrier.
                    maxZoomRatio = device.maxAvailableVideoZoomFactor.toFloat().coerceAtMost(MAX_ZOOM_RATIO),
                ),
            )
        )
        return true
    }

    private fun close() {
        if (movieOutput.recording) movieOutput.stopRecording()
        if (session.running) session.stopRunning()
        events.tryEmit(NativeCameraEvent.Closed)
    }

    // ── Photo ─────────────────────────────────────────────────────────────────

    private fun takePhoto(command: CameraEngineCommand.TakePhoto) {
        val settings = AVCapturePhotoSettings.photoSettings()
        val mode = when (command.flashMode) {
            FlashMode.OFF -> AVCaptureFlashModeOff
            FlashMode.ON -> AVCaptureFlashModeOn
            FlashMode.AUTO -> AVCaptureFlashModeAuto
        }
        if (photoOutput.supportedFlashModes.any { (it as? NSNumber)?.longValue == mode }) settings.flashMode = mode
        val delegate = PhotoDelegate(command.requestId, command.outputFilePath) { event ->
            events.tryEmit(event)
            photoDelegate = null
        }
        photoDelegate = delegate
        photoOutput.capturePhotoWithSettings(settings, delegate)
    }

    // ── Video ─────────────────────────────────────────────────────────────────

    private fun startRecording(command: CameraEngineCommand.StartRecording) {
        if (movieOutput.recording) return
        updateAudioInput(enabled = command.config.recordAudio)
        movieOutput.maxRecordedDuration = CMTimeMakeWithSeconds(command.config.maxVideoDurationMs / 1000.0, 600)
        val delegate = RecordingDelegate(command.sessionId, command.outputFilePath) { event ->
            events.tryEmit(event)
            if (event !is NativeCameraEvent.RecordingStarted) recordingDelegate = null
        }
        recordingDelegate = delegate
        movieOutput.startRecordingToOutputFileURL(NSURL.fileURLWithPath(command.outputFilePath), delegate)
    }

    private fun updateAudioInput(enabled: Boolean) {
        if (enabled == (audioInput != null)) return
        session.beginConfiguration()
        if (enabled) {
            val mic = AVCaptureDevice.defaultDeviceWithMediaType(AVMediaTypeAudio)
            val input = mic?.let { AVCaptureDeviceInput.deviceInputWithDevice(it, null) as? AVCaptureDeviceInput }
            if (input != null && session.canAddInput(input)) {
                session.addInput(input)
                audioInput = input
            }
        } else {
            audioInput?.let(session::removeInput)
            audioInput = null
        }
        session.commitConfiguration()
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private fun device(lens: CameraLens): AVCaptureDevice? {
        val position: AVCaptureDevicePosition =
            if (lens == CameraLens.FRONT) AVCaptureDevicePositionFront else AVCaptureDevicePositionBack
        return AVCaptureDevice.defaultDeviceWithDeviceType(AVCaptureDeviceTypeBuiltInWideAngleCamera, AVMediaTypeVideo, position)
    }

    /** Runs [block] with the current camera locked for configuration. */
    private fun withDevice(block: (AVCaptureDevice) -> Unit) {
        val device = videoInput?.device ?: return
        if (!device.lockForConfiguration(null)) return
        try {
            block(device)
        } finally {
            device.unlockForConfiguration()
        }
    }

    private companion object {
        const val MAX_ZOOM_RATIO = 10f
    }
}

/** Writes the captured photo to [filePath]. */
private class PhotoDelegate(
    private val requestId: Int,
    private val filePath: String,
    private val onResult: (NativeCameraEvent) -> Unit,
) : NSObject(), AVCapturePhotoCaptureDelegateProtocol {

    override fun captureOutput(output: AVCapturePhotoOutput, didFinishProcessingPhoto: AVCapturePhoto, error: NSError?) {
        val data = didFinishProcessingPhoto.fileDataRepresentation()
        onResult(
            if (error == null && data != null && data.writeToFile(filePath, atomically = true)) {
                NativeCameraEvent.PhotoSaved(requestId, filePath)
            } else {
                NativeCameraEvent.Error(requestId, CameraError.CaptureFailed(error?.localizedDescription ?: "Photo failed"))
            }
        )
    }
}

/**
 * Reports the recording's start and end. Reaching `maxRecordedDuration` ends it with an error whose
 * `AVErrorRecordingSuccessfullyFinishedKey` is true: the clip is complete and kept.
 */
private class RecordingDelegate(
    private val sessionId: Int,
    private val filePath: String,
    private val onEvent: (NativeCameraEvent) -> Unit,
) : NSObject(), AVCaptureFileOutputRecordingDelegateProtocol {

    var cancelled = false

    @ObjCSignatureOverride
    override fun captureOutput(output: AVCaptureFileOutput, didStartRecordingToOutputFileAtURL: NSURL, fromConnections: List<*>) {
        onEvent(NativeCameraEvent.RecordingStarted(sessionId))
    }

    @ObjCSignatureOverride
    override fun captureOutput(
        output: AVCaptureFileOutput,
        didFinishRecordingToOutputFileAtURL: NSURL,
        fromConnections: List<*>,
        error: NSError?,
    ) {
        val finished = error == null ||
            (error.userInfo[AVErrorRecordingSuccessfullyFinishedKey] as? NSNumber)?.boolValue == true
        onEvent(
            when {
                cancelled -> {
                    NSFileManager.defaultManager.removeItemAtPath(filePath, null)
                    NativeCameraEvent.RecordingCancelled(sessionId)
                }
                finished -> NativeCameraEvent.VideoSaved(
                    sessionId,
                    filePath,
                    (CMTimeGetSeconds(output.recordedDuration) * 1000).toLong(),
                )
                else -> {
                    NSFileManager.defaultManager.removeItemAtPath(filePath, null)
                    NativeCameraEvent.Error(sessionId, CameraError.RecordingFailed(error?.localizedDescription ?: "Recording failed"))
                }
            }
        )
    }
}
