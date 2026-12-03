package com.techullurgy.howzapp.feature.status.presentation.impl.creator.camera

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.core.presentation.theme.icons.flash_off
import com.techullurgy.howzapp.core.presentation.theme.icons.flash_on
import com.techullurgy.howzapp.core.presentation.theme.icons.flip_camera
import com.techullurgy.howzapp.core.presentation.theme.icons.image
import com.techullurgy.howzapp.core.presentation.theme.icons.videocam
import com.techullurgy.howzapp.feature.status.presentation.impl.common.formatClock
import com.techullurgy.howzapp.feature.status.presentation.impl.creator.components.CreatorIconButton

/** What the camera controls show; built from the camera's state by [StatusCameraCapture]. */
internal data class CameraControlsState(
    val canCapture: Boolean,
    val isRecording: Boolean,
    val recordingElapsedMs: Long,
    val maxVideoDurationMs: Long,
    val flashOn: Boolean,
    val hasFlash: Boolean,
    val canSwitchLens: Boolean,
)

/**
 * The controls over the camera image: flash at the top; at the bottom the gallery buttons (photo,
 * video), the shutter and the lens switch, with a hint, or the recording time while recording.
 * Leaves room at the very bottom for the mode tabs.
 */
@Composable
internal fun StatusCameraControls(
    state: CameraControlsState,
    onTakePhoto: () -> Unit,
    onStartRecording: () -> Unit,
    onStopRecording: () -> Unit,
    onToggleFlash: () -> Unit,
    onSwitchLens: () -> Unit,
    onPickImage: () -> Unit,
    onPickVideo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        if (state.hasFlash && !state.isRecording) {
            CreatorIconButton(
                icon = if (state.flashOn) flash_on else flash_off,
                contentDescription = if (state.flashOn) "Flash on" else "Flash off",
                onClick = onToggleFlash,
                modifier = Modifier.align(Alignment.TopEnd).padding(16.dp)
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(bottom = 72.dp)
        ) {
            if (state.isRecording) {
                AppText(
                    text = "${formatClock(state.recordingElapsedMs)} / ${formatClock(state.maxVideoDurationMs)}",
                    style = TextStyle(color = Color.White, fontSize = 15.sp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xCCE53935))
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                        .testTag("creator_recording_time")
                )
            } else {
                AppText(
                    text = "Tap for photo, hold for video",
                    style = TextStyle(color = Color.White, fontSize = 13.sp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.Black.copy(alpha = 0.35f))
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }

            Row(
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (state.isRecording) {
                    Spacer(Modifier.size(96.dp))
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CreatorIconButton(image, "Photo from gallery", onClick = onPickImage, modifier = Modifier.testTag("creator_pick_image"))
                        CreatorIconButton(videocam, "Video from gallery", onClick = onPickVideo, modifier = Modifier.testTag("creator_pick_video"))
                    }
                }
                StatusShutterButton(
                    isRecording = state.isRecording,
                    recordingProgress = if (state.maxVideoDurationMs > 0) state.recordingElapsedMs.toFloat() / state.maxVideoDurationMs else 0f,
                    enabled = state.canCapture || state.isRecording,
                    onTap = onTakePhoto,
                    onHoldStart = onStartRecording,
                    onHoldEnd = onStopRecording,
                )
                Box(Modifier.size(96.dp), contentAlignment = Alignment.Center) {
                    if (!state.isRecording) {
                        CreatorIconButton(flip_camera, "Switch camera", onClick = onSwitchLens, enabled = state.canSwitchLens)
                    }
                }
            }
        }
    }
}

private class StatusCameraControlsPreviewProvider : PreviewParameterProvider<CameraControlsState> {
    private val ready = CameraControlsState(
        canCapture = true,
        isRecording = false,
        recordingElapsedMs = 0L,
        maxVideoDurationMs = 30_000L,
        flashOn = false,
        hasFlash = true,
        canSwitchLens = true,
    )
    override val values = sequenceOf(
        ready,
        ready.copy(flashOn = true),
        ready.copy(canCapture = false, isRecording = true, recordingElapsedMs = 12_400L),
        ready.copy(canCapture = false, hasFlash = false, canSwitchLens = false),
    )
}

@Preview
@Composable
private fun StatusCameraControlsPreview(@PreviewParameter(StatusCameraControlsPreviewProvider::class) state: CameraControlsState) {
    AppPreview {
        Box(Modifier.size(width = 320.dp, height = 560.dp).background(Color(0xFF263238))) {
            StatusCameraControls(
                state = state,
                onTakePhoto = {},
                onStartRecording = {},
                onStopRecording = {},
                onToggleFlash = {},
                onSwitchLens = {},
                onPickImage = {},
                onPickVideo = {},
            )
        }
    }
}
