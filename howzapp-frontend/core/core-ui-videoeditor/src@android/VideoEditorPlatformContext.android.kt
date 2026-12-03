package com.techullurgy.howzapp.core.ui.videoeditor

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.retain.retain
import androidx.compose.ui.platform.LocalContext
import java.io.File
import java.util.UUID

actual class VideoEditorPlatformContext(internal val context: Context) {
    /** Transformer writes MP4. Only builds the path (no disk access); the engine creates the folder. */
    actual fun newTrimmedVideoFilePath(): String =
        File(File(context.cacheDir, "videoeditor"), "TRIM_${UUID.randomUUID()}.mp4").absolutePath
}

@Composable
actual fun retainVideoEditorPlatformContext(): VideoEditorPlatformContext {
    val context = LocalContext.current.applicationContext
    return retain { VideoEditorPlatformContext(context) }
}
