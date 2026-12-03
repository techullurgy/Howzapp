package com.techullurgy.howzapp.core.download

/**
 * The app's private media directory: app-specific external storage on Android, Application
 * Support (excluded from backup) on iOS. Nothing here is visible to other apps.
 *
 * Only relative paths are stored by callers, because the absolute location can change (the iOS
 * app container moves between installs and updates). Use [resolve] when a file must be opened.
 */
interface MediaStorage {
    /** Absolute path of [relativePath]; the file need not exist. */
    fun resolve(relativePath: String): String

    fun exists(relativePath: String): Boolean

    /** @return true when a file was deleted. */
    fun delete(relativePath: String): Boolean
}

/** The storage of the current platform. */
expect fun createMediaStorage(): MediaStorage

/** The platform's downloader (placeholder that reports [FileDownloader.isSupported] = false where not implemented yet). */
expect fun createFileDownloader(storage: MediaStorage): FileDownloader

object MediaPaths {
    fun requireValid(relativePath: String) {
        require(relativePath.isNotBlank()) { "Empty relative path" }
        require(!relativePath.startsWith("/") && !relativePath.startsWith("\\")) { "Path must be relative: $relativePath" }
        require(relativePath.split('/', '\\').none { it == ".." }) { "Path must not leave the media directory: $relativePath" }
    }
}
