package com.techullurgy.howzapp.core.ui.camera

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.lifecycle.compose.LifecycleStartEffect

/**
 * The live camera image of [wrapper], with pinch to zoom and tap to focus.
 *
 * It opens the camera while it is on screen and its lifecycle is started, and closes it when the
 * screen stops or it leaves composition, so the camera is never held in the background. Capture
 * buttons and other controls are up to the caller (dispatch [CameraCommand]s).
 */
@Composable
fun CameraPreview(
    wrapper: CameraWrapper,
    modifier: Modifier = Modifier,
) {
    LifecycleStartEffect(wrapper) {
        wrapper.dispatch(CameraCommand.Open)
        onStopOrDispose { wrapper.dispatch(CameraCommand.Close) }
    }
    val state by wrapper.cameraState

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.background(Color.Black)
    ) {
        if (state.status == CameraStatus.UNSUPPORTED) {
            BasicText(
                text = state.error?.message ?: CameraError.Unsupported().message,
                style = TextStyle(color = Color.White)
            )
        } else {
            PlatformCameraViewfinder(
                wrapper = wrapper,
                onFocus = { x, y -> wrapper.dispatch(CameraCommand.FocusAt(x, y)) },
                onZoom = { scale -> wrapper.dispatch(CameraCommand.SetZoomRatio(wrapper.cameraState.value.zoomRatio * scale)) },
                modifier = Modifier.matchParentSize()
            )
        }
    }
}

/**
 * The platform's camera image for [wrapper]'s engine. A tap reports [onFocus] with the point on
 * the camera image, normalised to 0..1; a pinch reports [onZoom] with the scale change since the
 * last report. Gestures are recognised per platform (Compose on Android, UIKit recognisers on iOS,
 * where Compose does not get touches over a native view). Renders nothing for a wrapper it does
 * not know (previews).
 */
@Composable
internal expect fun PlatformCameraViewfinder(
    wrapper: CameraWrapper,
    onFocus: (x: Float, y: Float) -> Unit,
    onZoom: (scale: Float) -> Unit,
    modifier: Modifier,
)

private class PreviewCameraWrapper(state: CameraState) : CameraWrapper {
    override val cameraState = mutableStateOf(state)
    override fun dispatch(command: CameraCommand) = Unit
}

private class CameraPreviewStates : PreviewParameterProvider<CameraState> {
    override val values = sequenceOf(
        CameraState(status = CameraStatus.READY),
        CameraState(status = CameraStatus.UNSUPPORTED, error = CameraError.Unsupported()),
    )
}

@Preview
@Composable
private fun CameraPreviewPreview(@PreviewParameter(CameraPreviewStates::class) state: CameraState) {
    // No engine in previews: READY shows the black frame the camera image is drawn on.
    CameraPreview(wrapper = remember { PreviewCameraWrapper(state) })
}
