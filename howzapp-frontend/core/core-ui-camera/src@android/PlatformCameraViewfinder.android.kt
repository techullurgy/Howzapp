package com.techullurgy.howzapp.core.ui.camera

import androidx.camera.compose.CameraXViewfinder
import androidx.camera.viewfinder.compose.MutableCoordinateTransformer
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/** `CameraXViewfinder` on the engine's preview surface; a tap focuses there, a pinch zooms. */
@Composable
internal actual fun PlatformCameraViewfinder(
    wrapper: CameraWrapper,
    onFocus: (x: Float, y: Float) -> Unit,
    onZoom: (scale: Float) -> Unit,
    modifier: Modifier,
) {
    val engine = (wrapper as? DefaultCameraWrapper)?.engine as? AndroidCameraEngine ?: return
    val surfaceRequest by engine.surfaceRequest.collectAsStateWithLifecycle()
    val request = surfaceRequest ?: return
    val coordinateTransformer = remember { MutableCoordinateTransformer() }

    CameraXViewfinder(
        surfaceRequest = request,
        coordinateTransformer = coordinateTransformer,
        modifier = modifier
            .pointerInput(request) {
                detectTapGestures { tap ->
                    // View coordinates → camera surface coordinates → 0..1.
                    val surfacePoint = with(coordinateTransformer) { tap.transform() }
                    onFocus(surfacePoint.x / request.resolution.width, surfacePoint.y / request.resolution.height)
                }
            }
            .pointerInput(Unit) {
                detectTransformGestures { _, _, zoom, _ -> if (zoom != 1f) onZoom(zoom) }
            }
    )
}
