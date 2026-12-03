package com.techullurgy.howzapp.core.ui.camera

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** Nothing to show on desktop; [CameraPreview] displays the "not supported" message instead. */
@Composable
internal actual fun PlatformCameraViewfinder(
    wrapper: CameraWrapper,
    onFocus: (x: Float, y: Float) -> Unit,
    onZoom: (scale: Float) -> Unit,
    modifier: Modifier,
) = Unit
