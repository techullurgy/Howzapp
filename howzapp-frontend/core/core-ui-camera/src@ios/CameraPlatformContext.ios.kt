package com.techullurgy.howzapp.core.ui.camera

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSUUID

actual class CameraPlatformContext {
    actual fun newPhotoFilePath(): String = "${NSTemporaryDirectory()}IMG_${NSUUID().UUIDString}.jpg"

    /** AVCaptureMovieFileOutput writes QuickTime movies. */
    actual fun newVideoFilePath(): String = "${NSTemporaryDirectory()}VID_${NSUUID().UUIDString}.mov"
}

@Composable
actual fun retainCameraPlatformContext(): CameraPlatformContext = remember { CameraPlatformContext() }
