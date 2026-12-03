package com.techullurgy.howzapp.core.ui.videoeditor

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSUUID

actual class VideoEditorPlatformContext {
    /** The passthrough export writes a QuickTime movie, like the camera's recordings. */
    actual fun newTrimmedVideoFilePath(): String = "${NSTemporaryDirectory()}TRIM_${NSUUID().UUIDString}.mov"
}

@Composable
actual fun retainVideoEditorPlatformContext(): VideoEditorPlatformContext = remember { VideoEditorPlatformContext() }
