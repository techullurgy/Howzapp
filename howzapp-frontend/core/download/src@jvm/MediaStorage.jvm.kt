package com.techullurgy.howzapp.core.download

import java.io.File

private class FileMediaStorage(private val base: File) : MediaStorage {
    init { base.mkdirs() }

    override fun resolve(relativePath: String): String {
        MediaPaths.requireValid(relativePath)
        return File(base, relativePath).path
    }

    override fun exists(relativePath: String): Boolean = File(resolve(relativePath)).isFile

    override fun delete(relativePath: String): Boolean = File(resolve(relativePath)).delete()
}

actual fun createMediaStorage(): MediaStorage =
    FileMediaStorage(File(System.getProperty("user.home"), ".howzapp/media"))

/** There is no download facility on desktop; the UI hides the download option. */
actual fun createFileDownloader(storage: MediaStorage): FileDownloader = UnsupportedFileDownloader()
