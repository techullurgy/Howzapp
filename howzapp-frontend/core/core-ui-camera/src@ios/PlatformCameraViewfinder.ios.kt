@file:OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)

package com.techullurgy.howzapp.core.ui.camera

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.UIKitView
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCAction
import kotlinx.cinterop.readValue
import kotlinx.cinterop.useContents
import platform.AVFoundation.AVCaptureSession
import platform.AVFoundation.AVCaptureVideoPreviewLayer
import platform.AVFoundation.AVLayerVideoGravityResizeAspectFill
import platform.CoreGraphics.CGRectZero
import platform.Foundation.NSSelectorFromString
import platform.UIKit.UIGestureRecognizerStateBegan
import platform.UIKit.UIGestureRecognizerStateChanged
import platform.UIKit.UIPinchGestureRecognizer
import platform.UIKit.UITapGestureRecognizer
import platform.UIKit.UIView

/** An `AVCaptureVideoPreviewLayer` on the engine's session; UIKit recognisers for tap-to-focus and pinch. */
@Composable
internal actual fun PlatformCameraViewfinder(
    wrapper: CameraWrapper,
    onFocus: (x: Float, y: Float) -> Unit,
    onZoom: (scale: Float) -> Unit,
    modifier: Modifier,
) {
    val engine = (wrapper as? DefaultCameraWrapper)?.engine as? IosCameraEngine ?: return
    val currentOnFocus = rememberUpdatedState(onFocus)
    val currentOnZoom = rememberUpdatedState(onZoom)

    UIKitView(
        modifier = modifier,
        factory = {
            CameraPreviewView(
                session = engine.session,
                onTap = { x, y -> currentOnFocus.value(x, y) },
                onPinch = { scale -> currentOnZoom.value(scale) },
            )
        },
        onRelease = { view -> view.previewLayer.session = null },
    )
}

private class CameraPreviewView(
    session: AVCaptureSession,
    private val onTap: (Float, Float) -> Unit,
    private val onPinch: (Float) -> Unit,
) : UIView(frame = CGRectZero.readValue()) {

    val previewLayer: AVCaptureVideoPreviewLayer = AVCaptureVideoPreviewLayer.layerWithSession(session).apply {
        videoGravity = AVLayerVideoGravityResizeAspectFill
    }

    init {
        layer.addSublayer(previewLayer)
        addGestureRecognizer(UITapGestureRecognizer(target = this, action = NSSelectorFromString("handleTap:")))
        addGestureRecognizer(UIPinchGestureRecognizer(target = this, action = NSSelectorFromString("handlePinch:")))
    }

    override fun layoutSubviews() {
        super.layoutSubviews()
        previewLayer.frame = bounds
    }

    /** View point → camera point of interest (0..1, sensor-oriented). */
    @ObjCAction
    fun handleTap(recognizer: UITapGestureRecognizer) {
        val viewPoint = recognizer.locationInView(this)
        previewLayer.captureDevicePointOfInterestForPoint(viewPoint).useContents { onTap(x.toFloat(), y.toFloat()) }
    }

    /** Reports the scale change since the last callback, then resets the recogniser's scale. */
    @ObjCAction
    fun handlePinch(recognizer: UIPinchGestureRecognizer) {
        if (recognizer.state == UIGestureRecognizerStateBegan || recognizer.state == UIGestureRecognizerStateChanged) {
            onPinch(recognizer.scale.toFloat())
            recognizer.scale = 1.0
        }
    }
}
