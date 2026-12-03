package com.techullurgy.howzapp.core.ui.videoeditor

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import java.io.File
import java.util.UUID

actual class VideoEditorPlatformContext {
    /** Only builds the path (no disk access). */
    actual fun newTrimmedVideoFilePath(): String =
        File(System.getProperty("java.io.tmpdir"), "howzapp_videoeditor_TRIM_${UUID.randomUUID()}.mp4").absolutePath
}

@Composable
actual fun retainVideoEditorPlatformContext(): VideoEditorPlatformContext = remember { VideoEditorPlatformContext() }
