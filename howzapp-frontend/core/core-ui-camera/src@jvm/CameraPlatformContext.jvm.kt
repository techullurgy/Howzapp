package com.techullurgy.howzapp.core.ui.camera

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import java.io.File
import java.util.UUID

actual class CameraPlatformContext {
    actual fun newPhotoFilePath(): String = newFile("IMG", "jpg")
    actual fun newVideoFilePath(): String = newFile("VID", "mp4")

    private fun newFile(prefix: String, extension: String): String {
        val dir = File(System.getProperty("java.io.tmpdir"), "howzapp_camera").apply { mkdirs() }
        return File(dir, "${prefix}_${UUID.randomUUID()}.$extension").absolutePath
    }
}

@Composable
actual fun retainCameraPlatformContext(): CameraPlatformContext = remember { CameraPlatformContext() }
