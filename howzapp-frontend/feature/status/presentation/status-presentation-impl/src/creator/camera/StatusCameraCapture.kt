package com.techullurgy.howzapp.feature.status.presentation.impl.creator.camera

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techullurgy.howzapp.core.files.PlatformFile
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.core.ui.camera.CameraCapture
import com.techullurgy.howzapp.core.ui.camera.CameraCommand
import com.techullurgy.howzapp.core.ui.camera.CameraConfig
import com.techullurgy.howzapp.core.ui.camera.CameraPreview
import com.techullurgy.howzapp.core.ui.camera.CameraStatus
import com.techullurgy.howzapp.core.ui.camera.DefaultCameraWrapper
import com.techullurgy.howzapp.core.ui.camera.FlashMode
import com.techullurgy.howzapp.core.ui.camera.retainCameraPlatformContext
import com.techullurgy.howzapp.core.ui.filepicker.FilePickerType
import com.techullurgy.howzapp.core.ui.filepicker.rememberFilePickerLauncher
import com.techullurgy.howzapp.core.ui.permissions.AppPermission
import com.techullurgy.howzapp.core.ui.permissions.PermissionStatus
import com.techullurgy.howzapp.core.ui.permissions.rememberPermissionRequest
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusRules

/**
 * The camera step: the live camera with [StatusCameraControls], plus the gallery pickers.
 * Owns the camera (created here, released when this leaves). Asks for the camera permission, then
 * the microphone (videos record sound only when it is granted). Videos stop by themselves at
 * [StatusRules.MaxVideoDuration] and are kept.
 */
@Composable
internal fun StatusCameraCapture(
    onPhotoCaptured: (filePath: String) -> Unit,
    onVideoCaptured: (filePath: String, durationMs: Long) -> Unit,
    onImagePicked: (PlatformFile) -> Unit,
    onVideoPicked: (PlatformFile) -> Unit,
    onError: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentOnError by rememberUpdatedState(onError)
    var cameraPermission by rememberSaveable { mutableStateOf<PermissionStatus?>(null) }
    var micPermission by rememberSaveable { mutableStateOf<PermissionStatus?>(null) }

    val micRequest = rememberPermissionRequest(AppPermission.RecordAudio) { micPermission = it }
    val cameraRequest = rememberPermissionRequest(AppPermission.Camera) { status ->
        cameraPermission = status
        if (status == PermissionStatus.Granted && micPermission == null) micRequest.launch()
    }
    LaunchedEffect(Unit) {
        if (cameraPermission == null) cameraRequest.launch()
    }

    val pickImage = rememberFilePickerLauncher(FilePickerType.Image) { file -> file?.let(onImagePicked) }
    val pickVideo = rememberFilePickerLauncher(FilePickerType.Video) { file -> file?.let(onVideoPicked) }

    Box(modifier = modifier.fillMaxSize().background(Color.Black)) {
        when {
            cameraPermission == PermissionStatus.Granted && micPermission != null -> CameraWithControls(
                recordAudio = micPermission == PermissionStatus.Granted,
                onPhotoCaptured = onPhotoCaptured,
                onVideoCaptured = onVideoCaptured,
                onPickImage = pickImage::launch,
                onPickVideo = pickVideo::launch,
                onError = { currentOnError(it) },
            )
            cameraPermission == null || cameraPermission == PermissionStatus.Granted -> Unit // asking
            else -> CameraUnavailable(
                text = if (cameraPermission == PermissionStatus.NotSupported) {
                    "The camera is not available here.\nPick a photo or video instead."
                } else {
                    "Allow camera access to take photos and videos.\nTap to try again."
                },
                onRetry = { if (cameraPermission != PermissionStatus.NotSupported) cameraRequest.launch() },
                onPickImage = pickImage::launch,
                onPickVideo = pickVideo::launch,
            )
        }
    }
}

@Composable
private fun CameraWithControls(
    recordAudio: Boolean,
    onPhotoCaptured: (filePath: String) -> Unit,
    onVideoCaptured: (filePath: String, durationMs: Long) -> Unit,
    onPickImage: () -> Unit,
    onPickVideo: () -> Unit,
    onError: (String) -> Unit,
) {
    val context = retainCameraPlatformContext()
    val camera = remember(context, recordAudio) {
        DefaultCameraWrapper(
            context = context,
            config = CameraConfig(
                maxVideoDurationMs = StatusRules.MaxVideoDuration.inWholeMilliseconds,
                recordAudio = recordAudio,
            ),
        )
    }
    DisposableEffect(camera) {
        onDispose { camera.dispatch(CameraCommand.Release) }
    }
    val state by camera.cameraState

    LaunchedEffect(state.lastCapture) {
        when (val capture = state.lastCapture) {
            is CameraCapture.Photo -> onPhotoCaptured(capture.filePath)
            is CameraCapture.Video -> onVideoCaptured(capture.filePath, capture.durationMs)
            null -> return@LaunchedEffect
        }
        camera.dispatch(CameraCommand.ConsumeCapture)
    }
    LaunchedEffect(state.error) {
        val error = state.error ?: return@LaunchedEffect
        onError(error.message)
        camera.dispatch(CameraCommand.DismissError)
    }

    Box(Modifier.fillMaxSize()) {
        CameraPreview(camera, Modifier.fillMaxSize())
        if (state.status != CameraStatus.UNSUPPORTED) {
            StatusCameraControls(
                state = CameraControlsState(
                    canCapture = state.canCapture,
                    isRecording = state.status == CameraStatus.RECORDING,
                    recordingElapsedMs = state.recordingElapsedMs,
                    maxVideoDurationMs = state.maxVideoDurationMs,
                    flashOn = state.flashMode == FlashMode.ON,
                    hasFlash = state.hasFlash,
                    canSwitchLens = state.canSwitchLens,
                ),
                onTakePhoto = { camera.dispatch(CameraCommand.TakePhoto) },
                onStartRecording = { camera.dispatch(CameraCommand.StartRecording) },
                onStopRecording = { camera.dispatch(CameraCommand.StopRecording) },
                onToggleFlash = {
                    camera.dispatch(CameraCommand.SetFlashMode(if (state.flashMode == FlashMode.ON) FlashMode.OFF else FlashMode.ON))
                },
                onSwitchLens = { camera.dispatch(CameraCommand.SwitchLens) },
                onPickImage = onPickImage,
                onPickVideo = onPickVideo,
            )
        } else {
            CameraUnavailable(
                text = "The camera is not available here.\nPick a photo or video instead.",
                onRetry = {},
                onPickImage = onPickImage,
                onPickVideo = onPickVideo,
            )
        }
    }
}

@Composable
private fun CameraUnavailable(
    text: String,
    onRetry: () -> Unit,
    onPickImage: () -> Unit,
    onPickVideo: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        modifier = Modifier.fillMaxSize().padding(24.dp)
    ) {
        AppText(
            text = text,
            style = TextStyle(color = Color.White, fontSize = 15.sp, textAlign = TextAlign.Center),
            modifier = Modifier.clickable(onClick = onRetry)
        )
        listOf("Photo from gallery" to onPickImage, "Video from gallery" to onPickVideo).forEach { (label, onClick) ->
            AppText(
                text = label,
                style = TextStyle(color = Color.White, fontSize = 15.sp),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.2f))
                    .clickable(onClick = onClick)
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            )
        }
    }
}
