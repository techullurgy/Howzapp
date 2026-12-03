package com.techullurgy.howzapp.core.ui.camera

import androidx.compose.runtime.Composable

/**
 * What the platform engine needs (Android: the application context) and where captures are
 * written: unique files in the platform cache directory, which the engine creates.
 *
 * Obtain via [retainCameraPlatformContext] inside a Composable.
 */
expect class CameraPlatformContext {
    fun newPhotoFilePath(): String
    fun newVideoFilePath(): String
}

/** Creates and retains a [CameraPlatformContext]; pass it to [DefaultCameraWrapper]. */
@Composable
expect fun retainCameraPlatformContext(): CameraPlatformContext
