package com.techullurgy.howzapp.core.download

import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSNumber
import platform.Foundation.NSURL
import platform.Foundation.NSURLIsExcludedFromBackupKey
import platform.Foundation.NSUserDomainMask

@OptIn(ExperimentalForeignApi::class)
private class AppleMediaStorage(private val base: String) : MediaStorage {
    private val fileManager = NSFileManager.defaultManager

    init {
        fileManager.createDirectoryAtPath(base, withIntermediateDirectories = true, attributes = null, error = null)
        // Downloaded media can be fetched again, so it must not take up iCloud backup space.
        NSURL.fileURLWithPath(base).setResourceValue(NSNumber(bool = true), forKey = NSURLIsExcludedFromBackupKey, error = null)
    }

    override fun resolve(relativePath: String): String {
        MediaPaths.requireValid(relativePath)
        return "$base/$relativePath"
    }

    override fun exists(relativePath: String): Boolean = fileManager.fileExistsAtPath(resolve(relativePath))

    override fun delete(relativePath: String): Boolean =
        fileManager.removeItemAtPath(resolve(relativePath), error = null)
}

/** Application Support is app-private, unlike Documents which can be exposed to the Files app. */
@OptIn(ExperimentalForeignApi::class)
actual fun createMediaStorage(): MediaStorage {
    val support = NSFileManager.defaultManager
        .URLsForDirectory(NSApplicationSupportDirectory, NSUserDomainMask)
        .firstOrNull() as? NSURL
    val path = requireNotNull(support?.path) { "No Application Support directory" }
    return AppleMediaStorage("$path/media")
}

actual fun createFileDownloader(storage: MediaStorage): FileDownloader = UrlSessionFileDownloader.shared(storage)
