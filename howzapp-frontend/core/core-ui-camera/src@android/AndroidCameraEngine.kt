package com.techullurgy.howzapp.core.ui.camera

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.core.SurfaceOrientedMeteringPointFactory
import androidx.camera.core.SurfaceRequest
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.TimeUnit

actual fun provideNativeCameraEngine(context: CameraPlatformContext): NativeCameraEngine =
    AndroidCameraEngine(context.context)

/**
 * CameraX engine. It binds the use cases (preview, photo, video) to its **own** lifecycle, moved to
 * RESUMED on Open and back to CREATED on Close, so no Activity or Fragment is held and the camera
 * runs exactly while the UI has it open. The preview's [SurfaceRequest] is published in
 * [surfaceRequest] for `CameraXViewfinder`. All calls run on the main thread, as CameraX requires.
 */
internal class AndroidCameraEngine(private val context: Context) : NativeCameraEngine, LifecycleOwner {

    @SuppressLint("VisibleForTests")
    private val lifecycleRegistry = LifecycleRegistry.createUnsafe(this).apply { currentState = Lifecycle.State.CREATED }
    override val lifecycle: Lifecycle get() = lifecycleRegistry

    override val events: SharedFlow<NativeCameraEvent>
        field = MutableSharedFlow<NativeCameraEvent>(extraBufferCapacity = 32, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    /** The preview surface to draw; null while closed. */
    val surfaceRequest: StateFlow<SurfaceRequest?>
        field = MutableStateFlow<SurfaceRequest?>(null)

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mainExecutor = ContextCompat.getMainExecutor(context)

    private val preview = Preview.Builder().build().apply {
        setSurfaceProvider { request -> surfaceRequest.value = request }
    }
    private val imageCapture = ImageCapture.Builder()
        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
        .build()
    private val recorder = Recorder.Builder()
        .setQualitySelector(QualitySelector.from(Quality.HD, FallbackStrategy.lowerQualityOrHigherThan(Quality.SD)))
        .build()
    private val videoCapture = VideoCapture.withOutput(recorder)

    private var provider: ProcessCameraProvider? = null
    private var camera: Camera? = null
    private var activeRecording: Recording? = null
    private var cancelledRecordingSession: Int? = null

    override fun dispatch(command: CameraEngineCommand) {
        scope.launch {
            try {
                handle(command)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                events.tryEmit(NativeCameraEvent.Error(null, CameraError.CameraUnavailable(e.message ?: "Camera error")))
            }
        }
    }

    private suspend fun handle(command: CameraEngineCommand) {
        when (command) {
            is CameraEngineCommand.Open -> open(command.lens)
            CameraEngineCommand.Close -> close()
            is CameraEngineCommand.SwitchLens -> if (activeRecording == null) bind(command.lens)
            is CameraEngineCommand.TakePhoto -> takePhoto(command)
            is CameraEngineCommand.StartRecording -> startRecording(command)
            CameraEngineCommand.StopRecording -> activeRecording?.stop()
            CameraEngineCommand.CancelRecording -> {
                activeRecording ?: return
                cancelledRecordingSession = currentRecordingSession
                activeRecording?.stop()
            }
            is CameraEngineCommand.SetTorch -> {
                val camera = camera ?: return
                camera.cameraControl.enableTorch(command.enabled)
                events.tryEmit(NativeCameraEvent.TorchChanged(command.enabled))
            }
            is CameraEngineCommand.SetZoomRatio -> camera?.cameraControl?.setZoomRatio(command.ratio)
            is CameraEngineCommand.FocusAt -> {
                val point = SurfaceOrientedMeteringPointFactory(1f, 1f).createPoint(command.x, command.y)
                val action = FocusMeteringAction.Builder(point).setAutoCancelDuration(3, TimeUnit.SECONDS).build()
                camera?.cameraControl?.startFocusAndMetering(action)
            }
            CameraEngineCommand.Release -> {
                close()
                lifecycleRegistry.currentState = Lifecycle.State.DESTROYED
                scope.cancel()
            }
        }
    }

    // ── Open / bind ───────────────────────────────────────────────────────────

    private suspend fun open(lens: CameraLens) {
        if (!hasPermission(Manifest.permission.CAMERA)) {
            events.tryEmit(NativeCameraEvent.Error(null, CameraError.PermissionDenied()))
            return
        }
        if (provider == null) provider = ProcessCameraProvider.awaitInstance(context)
        lifecycleRegistry.currentState = Lifecycle.State.RESUMED
        bind(lens)
    }

    private fun bind(requested: CameraLens) {
        val provider = provider ?: return
        val available = CameraLens.entries.filter { provider.hasCameraSafely(it.selector) }.toSet()
        val lens = requested.takeIf { it in available } ?: available.firstOrNull()
        if (lens == null) {
            events.tryEmit(NativeCameraEvent.Error(null, CameraError.CameraUnavailable("This device has no camera")))
            return
        }
        provider.unbindAll()
        val camera = provider.bindToLifecycle(this, lens.selector, preview, imageCapture, videoCapture)
        this.camera = camera
        val zoom = camera.cameraInfo.zoomState.value
        events.tryEmit(
            NativeCameraEvent.Opened(
                lens = lens,
                capabilities = CameraCapabilities(
                    availableLenses = available,
                    hasFlash = camera.cameraInfo.hasFlashUnit(),
                    minZoomRatio = zoom?.minZoomRatio ?: 1f,
                    maxZoomRatio = zoom?.maxZoomRatio ?: 1f,
                ),
            )
        )
    }

    private fun close() {
        activeRecording?.stop()
        provider?.unbindAll()
        camera = null
        surfaceRequest.value = null
        if (lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            lifecycleRegistry.currentState = Lifecycle.State.CREATED
        }
        events.tryEmit(NativeCameraEvent.Closed)
    }

    // ── Photo ─────────────────────────────────────────────────────────────────

    private fun takePhoto(command: CameraEngineCommand.TakePhoto) {
        imageCapture.flashMode = when (command.flashMode) {
            FlashMode.OFF -> ImageCapture.FLASH_MODE_OFF
            FlashMode.ON -> ImageCapture.FLASH_MODE_ON
            FlashMode.AUTO -> ImageCapture.FLASH_MODE_AUTO
        }
        val options = ImageCapture.OutputFileOptions.Builder(File(command.outputFilePath)).build()
        imageCapture.takePicture(options, mainExecutor, object : ImageCapture.OnImageSavedCallback {
            override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                events.tryEmit(NativeCameraEvent.PhotoSaved(command.requestId, command.outputFilePath))
            }

            override fun onError(exception: ImageCaptureException) {
                events.tryEmit(
                    NativeCameraEvent.Error(command.requestId, CameraError.CaptureFailed(exception.message ?: "Photo failed"))
                )
            }
        })
    }

    // ── Video ─────────────────────────────────────────────────────────────────

    private var currentRecordingSession: Int? = null

    @SuppressLint("MissingPermission") // Checked just before enabling audio.
    private fun startRecording(command: CameraEngineCommand.StartRecording) {
        if (command.config.recordAudio && !hasPermission(Manifest.permission.RECORD_AUDIO)) {
            events.tryEmit(
                NativeCameraEvent.Error(command.sessionId, CameraError.PermissionDenied("Microphone permission not granted"))
            )
            return
        }
        val file = File(command.outputFilePath)
        val output = FileOutputOptions.Builder(file).setDurationLimitMillis(command.config.maxVideoDurationMs).build()
        val pending = recorder.prepareRecording(context, output)
            .let { if (command.config.recordAudio) it.withAudioEnabled() else it }

        currentRecordingSession = command.sessionId
        cancelledRecordingSession = null
        activeRecording = pending.start(mainExecutor) { event ->
            when (event) {
                is VideoRecordEvent.Start -> events.tryEmit(NativeCameraEvent.RecordingStarted(command.sessionId))
                is VideoRecordEvent.Finalize -> onRecordingFinalized(command.sessionId, file, event)
                else -> Unit
            }
        }
    }

    private fun onRecordingFinalized(sessionId: Int, file: File, event: VideoRecordEvent.Finalize) {
        activeRecording = null
        currentRecordingSession = null
        val kept = event.error == VideoRecordEvent.Finalize.ERROR_NONE ||
            event.error == VideoRecordEvent.Finalize.ERROR_DURATION_LIMIT_REACHED
        when {
            cancelledRecordingSession == sessionId -> {
                file.delete()
                events.tryEmit(NativeCameraEvent.RecordingCancelled(sessionId))
            }
            kept && file.exists() -> events.tryEmit(
                NativeCameraEvent.VideoSaved(sessionId, file.absolutePath, event.recordingStats.recordedDurationNanos / 1_000_000)
            )
            else -> {
                file.delete()
                events.tryEmit(
                    NativeCameraEvent.Error(
                        sessionId,
                        CameraError.RecordingFailed(event.cause?.message ?: "Recording failed (code ${event.error})")
                    )
                )
            }
        }
        cancelledRecordingSession = null
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private fun hasPermission(permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    private val CameraLens.selector: CameraSelector
        get() = if (this == CameraLens.FRONT) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA

    private fun ProcessCameraProvider.hasCameraSafely(selector: CameraSelector): Boolean =
        try { hasCamera(selector) } catch (_: Exception) { false }
}
