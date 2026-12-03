package com.techullurgy.howzapp.core.download

import java.io.File

private class AndroidMediaStorage(private val base: File) : MediaStorage {
    init { base.mkdirs() }

    override fun resolve(relativePath: String): String {
        MediaPaths.requireValid(relativePath)
        return File(base, relativePath).path
    }

    override fun exists(relativePath: String): Boolean = File(resolve(relativePath)).isFile

    override fun delete(relativePath: String): Boolean = File(resolve(relativePath)).delete()
}

/**
 * App-specific external storage (no permission needed, removed on uninstall); falls back to the
 * internal files directory when external storage is not available.
 */
actual fun createMediaStorage(): MediaStorage {
    val context = DownloadContext.context
    val base = context.getExternalFilesDir(MEDIA_DIRECTORY) ?: File(context.filesDir, MEDIA_DIRECTORY)
    return AndroidMediaStorage(base)
}

actual fun createFileDownloader(storage: MediaStorage): FileDownloader =
    DownloadManagerFileDownloader(DownloadContext.context, storage)

private const val MEDIA_DIRECTORY = "media"
