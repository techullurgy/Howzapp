package com.techullurgy.howzapp.core.download

import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File

/**
 * [FileDownloader] over the system [DownloadManager]: downloads keep running (and retry) while
 * the app is in the background or killed.
 *
 * - The system tracks downloads by a Long id; [DownloadRegistry] persists `our id -> that id`, so
 *   [reconcile] can find them again after a restart.
 * - DownloadManager has no progress callback: while anything is active a poller queries it, and
 *   the completion broadcast triggers an immediate poll.
 * - Files are written straight to their final place under [MediaStorage] (the manager keeps its
 *   own partial file handling); the destination must be app-specific external storage.
 * - Needs the INTERNET and DOWNLOAD_WITHOUT_NOTIFICATION permissions (declared in this module's manifest).
 */
internal class DownloadManagerFileDownloader(
    private val context: Context,
    private val storage: MediaStorage,
    private val registry: DownloadRegistry = DownloadRegistry(context),
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
) : FileDownloader {

    private val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
    private val mutex = Mutex()
    private val _updates = MutableSharedFlow<DownloadUpdate>(extraBufferCapacity = 64)
    private var poller: Job? = null

    override val isSupported: Boolean = true
    override val updates: Flow<DownloadUpdate> = _updates.asSharedFlow()

    init {
        ContextCompat.registerReceiver(
            context,
            object : BroadcastReceiver() {
                override fun onReceive(context: Context, intent: Intent) {
                    scope.launch { pollOnce() }
                }
            },
            IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE),
            ContextCompat.RECEIVER_EXPORTED
        )
    }

    override fun enqueue(request: DownloadRequest) {
        scope.launch {
            mutex.withLock {
                if (registry.contains(request.id)) return@withLock
                val platformId = try {
                    manager.enqueue(request.toPlatformRequest())
                } catch (e: Exception) {
                    _updates.tryEmit(DownloadUpdate(request.id, e.toFailure()))
                    return@withLock
                }
                registry.put(request.id, DownloadRegistry.Entry(platformId, request.relativePath))
                _updates.tryEmit(DownloadUpdate(request.id, DownloadState.Queued))
            }
            startPolling()
        }
    }

    override fun cancel(id: String) {
        scope.launch {
            mutex.withLock {
                val entry = registry.remove(id) ?: return@withLock
                manager.remove(entry.platformId) // also deletes the partial file
                _updates.tryEmit(DownloadUpdate(id, DownloadState.Cancelled))
            }
        }
    }

    override suspend fun reconcile(): List<DownloadUpdate> {
        val result = mutex.withLock { check(emit = false) }
        if (registry.isNotEmpty()) startPolling()
        return result
    }

    private fun DownloadRequest.toPlatformRequest(): DownloadManager.Request {
        val destination = File(storage.resolve(relativePath))
        destination.parentFile?.mkdirs()
        // The manager refuses to overwrite: a leftover file would make the download fail.
        destination.delete()
        return DownloadManager.Request(Uri.parse(url))
            .setDestinationUri(Uri.fromFile(destination))
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_HIDDEN)
            .setAllowedNetworkTypes(
                if (wifiOnly) DownloadManager.Request.NETWORK_WIFI
                else DownloadManager.Request.NETWORK_WIFI or DownloadManager.Request.NETWORK_MOBILE
            )
            .also { request -> headers.forEach { (name, value) -> request.addRequestHeader(name, value) } }
    }

    private fun startPolling() {
        if (poller?.isActive == true) return
        poller = scope.launch {
            while (registry.isNotEmpty()) {
                pollOnce()
                delay(POLL_INTERVAL_MS)
            }
        }
    }

    private suspend fun pollOnce() {
        mutex.withLock { check(emit = true) }
    }

    /**
     * Reads the system state of every tracked download. Finished downloads are forgotten, so each
     * outcome is reported once. A download the system no longer knows (cleared by the user) is Cancelled.
     */
    private fun check(emit: Boolean): List<DownloadUpdate> {
        val entries = registry.all()
        if (entries.isEmpty()) return emptyList()
        val byPlatformId = entries.entries.associate { it.value.platformId to it.key }
        val states = mutableMapOf<String, DownloadState>()

        manager.query(DownloadManager.Query().setFilterById(*byPlatformId.keys.toLongArray()))?.use { cursor ->
            val idColumn = cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_ID)
            val statusColumn = cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS)
            val reasonColumn = cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON)
            val doneColumn = cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)
            val totalColumn = cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
            while (cursor.moveToNext()) {
                val id = byPlatformId[cursor.getLong(idColumn)] ?: continue
                val entry = entries.getValue(id)
                states[id] = when (cursor.getInt(statusColumn)) {
                    DownloadManager.STATUS_PENDING -> DownloadState.Queued
                    DownloadManager.STATUS_RUNNING, DownloadManager.STATUS_PAUSED ->
                        DownloadState.Running(progress(cursor.getLong(doneColumn), cursor.getLong(totalColumn)))
                    DownloadManager.STATUS_SUCCESSFUL -> DownloadState.Completed(entry.relativePath)
                    DownloadManager.STATUS_FAILED -> failureOf(cursor.getInt(reasonColumn))
                    else -> DownloadState.Queued
                }
            }
        }

        return entries.keys.map { id ->
            val state = states[id] ?: DownloadState.Cancelled
            if (state.isFinished) {
                if (state is DownloadState.Failed) manager.remove(entries.getValue(id).platformId)
                registry.remove(id)
            }
            DownloadUpdate(id, state)
        }.filter { update ->
            // While polling only changes are worth reporting; reconcile reports everything.
            !emit || update.state.isFinished || lastReported[update.id] != update.state
        }.also { updates ->
            updates.forEach { lastReported[it.id] = it.state }
            if (emit) updates.forEach { _updates.tryEmit(it) }
        }
    }

    private val lastReported = mutableMapOf<String, DownloadState>()

    private fun progress(done: Long, total: Long): Float? =
        if (total > 0) (done.toFloat() / total).coerceIn(0f, 1f) else null

    private fun failureOf(reason: Int): DownloadState.Failed = when (reason) {
        DownloadManager.ERROR_INSUFFICIENT_SPACE,
        DownloadManager.ERROR_DEVICE_NOT_FOUND,
        DownloadManager.ERROR_FILE_ERROR,
        DownloadManager.ERROR_FILE_ALREADY_EXISTS -> DownloadState.Failed(DownloadFailureReason.Storage)
        DownloadManager.ERROR_HTTP_DATA_ERROR,
        DownloadManager.ERROR_TOO_MANY_REDIRECTS,
        DownloadManager.ERROR_UNHANDLED_HTTP_CODE -> DownloadState.Failed(DownloadFailureReason.Network)
        in HTTP_STATUS_RANGE -> DownloadState.Failed(DownloadFailureReason.Http, "HTTP $reason")
        else -> DownloadState.Failed(DownloadFailureReason.Unknown, "DownloadManager reason $reason")
    }

    private fun Exception.toFailure() = DownloadState.Failed(
        reason = if (this is SecurityException) DownloadFailureReason.Storage else DownloadFailureReason.Unknown,
        message = message
    )

    private companion object {
        const val POLL_INTERVAL_MS = 500L
        val HTTP_STATUS_RANGE = 100..599
    }
}

/** Persists `our download id -> DownloadManager id` so downloads outlive the process. */
internal class DownloadRegistry(context: Context) {
    data class Entry(val platformId: Long, val relativePath: String)

    private val prefs = context.getSharedPreferences("howzapp_downloads", Context.MODE_PRIVATE)
    private val entries = prefs.all.mapNotNull { (id, value) ->
        val (platformId, path) = (value as? String)?.split('\n', limit = 2)?.takeIf { it.size == 2 } ?: return@mapNotNull null
        platformId.toLongOrNull()?.let { id to Entry(it, path) }
    }.toMap().toMutableMap()

    @Synchronized fun contains(id: String) = id in entries
    @Synchronized fun isNotEmpty() = entries.isNotEmpty()
    @Synchronized fun all(): Map<String, Entry> = entries.toMap()

    @Synchronized fun put(id: String, entry: Entry) {
        entries[id] = entry
        prefs.edit().putString(id, "${entry.platformId}\n${entry.relativePath}").apply()
    }

    @Synchronized fun remove(id: String): Entry? {
        prefs.edit().remove(id).apply()
        return entries.remove(id)
    }
}
