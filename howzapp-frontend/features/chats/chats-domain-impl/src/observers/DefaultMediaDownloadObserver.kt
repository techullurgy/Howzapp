package com.techullurgy.howzapp.feature.chats.domain.impl.observers

import com.techullurgy.howzapp.core.download.DownloadState
import com.techullurgy.howzapp.core.download.DownloadUpdate
import com.techullurgy.howzapp.core.download.FileDownloader
import com.techullurgy.howzapp.feature.chats.domain.api.models.MediaDownloadState
import com.techullurgy.howzapp.feature.chats.domain.api.observers.MediaDownloadObserver
import com.techullurgy.howzapp.feature.chats.domain.api.repositories.MediaDownloadRepository
import com.techullurgy.howzapp.feature.chats.domain.impl.tasks.MediaDownloadUpdatesTask
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Singleton
import kotlin.math.abs

/**
 * Applies the platform downloader's updates to the stored download state.
 *
 * At start it subscribes first and only then calls [FileDownloader.reconcile], so outcomes that
 * happened while the app was not running are applied and none are missed in between. A download
 * the database still shows as active but the downloader no longer knows (cleared from the system,
 * or lost with its data) is marked FAILED so the user can retry it.
 */
@Singleton(binds = [MediaDownloadObserver::class])
internal class DefaultMediaDownloadObserver(
    @Provided private val scope: CoroutineScope,
    @Provided private val repository: MediaDownloadRepository,
    @Provided private val downloader: FileDownloader,
) : MediaDownloadObserver {

    private val updatesTask = MediaDownloadUpdatesTask(repository)
    private var job: Job? = null

    override fun observe() {
        if (!downloader.isSupported || job?.isActive == true) return
        job = scope.launch {
            val lastProgress = mutableMapOf<String, Float?>()
            launch(start = CoroutineStart.UNDISPATCHED) {
                downloader.updates.collect { update ->
                    if (shouldApply(update, lastProgress)) updatesTask(update)
                }
            }

            val reported = downloader.reconcile()
            reported.forEach { updatesTask(it) }
            val reportedIds = reported.map { it.id }.toSet()
            repository.findActive().filter { it.mediaId !in reportedIds }.forEach {
                repository.updateState(it.mediaId, MediaDownloadState.FAILED, progress = null, failureReason = "Download was interrupted")
            }
        }
    }

    /** Progress is written to the database only when it moved noticeably. */
    private fun shouldApply(update: DownloadUpdate, lastProgress: MutableMap<String, Float?>): Boolean {
        val state = update.state
        if (state !is DownloadState.Running) {
            lastProgress.remove(update.id)
            return true
        }
        val previous = lastProgress[update.id]
        val progress = state.progress
        val changed = update.id !in lastProgress ||
            (progress != null && (previous == null || abs(progress - previous) >= PROGRESS_STEP))
        if (changed) lastProgress[update.id] = progress
        return changed
    }

    private companion object {
        const val PROGRESS_STEP = 0.02f
    }
}
