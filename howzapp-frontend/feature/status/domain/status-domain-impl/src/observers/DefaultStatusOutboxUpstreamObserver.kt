@file:Suppress("unused")

package com.techullurgy.howzapp.feature.status.domain.impl.observers

import com.techullurgy.howzapp.core.domain.AppConnectionState
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusOutboxStatus
import com.techullurgy.howzapp.feature.status.domain.api.observers.StatusOutboxUpstreamObserver
import com.techullurgy.howzapp.feature.status.domain.api.repositories.StatusRepository
import com.techullurgy.howzapp.feature.status.domain.api.sync.StatusSyncManager
import com.techullurgy.howzapp.feature.status.domain.api.tasks.StatusMediaUploadTask
import com.techullurgy.howzapp.feature.status.domain.impl.tasks.StatusOutboxProcessTask
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.mapLatest
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Singleton

/**
 * Posts the status being created while connected. Statuses are created one at a time, so there
 * is at most one entry to process. Progress and upload updates rewrite the entry, so only a new
 * entry or a change of its status starts processing; a disconnect cancels the work and it
 * starts again on reconnect. A FAILED entry waits until the user retries it.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@Singleton(binds = [StatusOutboxUpstreamObserver::class])
internal class DefaultStatusOutboxUpstreamObserver(
    @Provided private val scope: CoroutineScope,
    @Provided private val statusRepository: StatusRepository,
    @Provided private val statusSyncManager: StatusSyncManager,
    @Provided private val uploadTask: StatusMediaUploadTask,
) : StatusOutboxUpstreamObserver {

    override fun observe() {
        statusSyncManager.connectionState
            .flatMapLatest { if (it == AppConnectionState.Connected) pendingEntries() else emptyFlow() }
            .launchIn(scope)
    }

    private fun pendingEntries() = statusRepository.observeIncompleteOutboxEntry()
        .filterNotNull()
        .distinctUntilChangedBy { it.id to it.status }
        .filter { it.status == StatusOutboxStatus.PENDING }
        .mapLatest { entry -> StatusOutboxProcessTask(statusRepository, uploadTask).invoke(entry) }
}
