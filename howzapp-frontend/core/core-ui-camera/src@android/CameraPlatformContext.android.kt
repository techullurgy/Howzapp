package com.techullurgy.howzapp.core.ui.camera

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.retain.retain
import androidx.compose.ui.platform.LocalContext
import java.io.File
import java.util.UUID

actual class CameraPlatformContext(internal val context: Context) {
    actual fun newPhotoFilePath(): String = newFile("IMG", "jpg")
    actual fun newVideoFilePath(): String = newFile("VID", "mp4")

    private fun newFile(prefix: String, extension: String): String {
        val dir = File(context.cacheDir, "camera").apply { mkdirs() }
        return File(dir, "${prefix}_${UUID.randomUUID()}.$extension").absolutePath
    }
}

@Composable
actual fun retainCameraPlatformContext(): CameraPlatformContext {
    val context = LocalContext.current.applicationContext
    return retain { CameraPlatformContext(context) }
}
