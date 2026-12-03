package com.techullurgy.howzapp.core.download

import kotlinx.coroutines.flow.Flow

/**
 * Downloads files through the platform's own download facility (Android DownloadManager, iOS
 * background URLSession), so downloads continue while the app is not in the foreground.
 *
 * Every download is identified by the caller's [DownloadRequest.id]; the platform ids stay
 * inside the implementation. Files are written under [MediaStorage] at
 * [DownloadRequest.relativePath].
 */
interface FileDownloader {
    /** False where the platform has no download facility (JVM); [enqueue] then fails with [DownloadFailureReason.Unsupported]. */
    val isSupported: Boolean

    /** Progress and outcomes of every download, as they happen. Hot: nothing is replayed, use [reconcile] after a restart. */
    val updates: Flow<DownloadUpdate>

    /** Starts the download. Ignored when a download with the same id is already queued or running. */
    fun enqueue(request: DownloadRequest)

    /** Cancels the download and discards its partial file. Does nothing for an unknown or finished id. */
    fun cancel(id: String)

    /**
     * The current outcome of every download this downloader still knows about, including ones that
     * finished while the app was not running. Call once at startup; each id is reported with its
     * latest state, and finished outcomes are reported once. Start collecting [updates] before calling it, so nothing is missed in between.
     */
    suspend fun reconcile(): List<DownloadUpdate>
}
