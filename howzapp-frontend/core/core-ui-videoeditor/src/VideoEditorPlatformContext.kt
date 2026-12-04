package com.techullurgy.howzapp.core.ui.videoeditor

import androidx.compose.runtime.Composable

/**
 * What the platform engine needs (Android: the application context) and where trimmed videos are
 * written: unique files in the platform cache directory, which the engine creates.
 *
 * Obtain via [retainVideoEditorPlatformContext] inside a Composable.
 */
expect class VideoEditorPlatformContext {
    /** Must not touch the disk: it is called on the main thread. */
    fun newTrimmedVideoFilePath(): String
}

/** Creates and retains a [VideoEditorPlatformContext]; pass it to [DefaultVideoTrimmer] / [DefaultVideoFrameExtractor]. */
@Composable
expect fun retainVideoEditorPlatformContext(): VideoEditorPlatformContext
