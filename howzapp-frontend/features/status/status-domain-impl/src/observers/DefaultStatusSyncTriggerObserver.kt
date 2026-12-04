@file:Suppress("unused")

package com.techullurgy.howzapp.feature.status.domain.impl.observers

import com.techullurgy.howzapp.feature.users.domain.api.usecases.ResolveUsersUseCase
import com.techullurgy.howzapp.core.domain.AppConnectionState
import com.techullurgy.howzapp.feature.status.domain.api.events.StatusEvent
import com.techullurgy.howzapp.feature.status.domain.api.observers.StatusSyncTriggerObserver
import com.techullurgy.howzapp.feature.status.domain.api.repositories.StatusRepository
import com.techullurgy.howzapp.feature.status.domain.api.sync.StatusSyncManager
import com.techullurgy.howzapp.feature.status.domain.impl.tasks.StatusFeedSyncTask
import com.techullurgy.howzapp.feature.status.domain.impl.tasks.StatusViewedEventHandlerTask
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ObtainOwnerUserUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Singleton
import kotlin.time.Clock

/**
 * Keeps the status feed in step with the server: a sync when the connection comes up and
 * whenever the server says somebody posted, and viewers of the user's own statuses as they
 * are pushed.
 */
@Singleton(binds = [StatusSyncTriggerObserver::class])
internal class DefaultStatusSyncTriggerObserver(
    @Provided private val scope: CoroutineScope,
    @Provided private val statusRepository: StatusRepository,
    @Provided private val statusSyncManager: StatusSyncManager,
    @Provided private val obtainOwnerUserUseCase: ObtainOwnerUserUseCase,
    @Provided private val resolveUsersUseCase: ResolveUsersUseCase,
    private val clock: Clock = Clock.System,
) : StatusSyncTriggerObserver {

    private var eventsJob: Job? = null
    private var reconnectJob: Job? = null

    override fun observe() {
        if (eventsJob?.isActive != true) {
            eventsJob = statusSyncManager.events
                .onEach { event ->
                    safely {
                        when (event) {
                            StatusEvent.Incoming.SyncTriggerEvent -> syncFeed()
                            is StatusEvent.Incoming.StatusViewedEvent -> StatusViewedEventHandlerTask(statusRepository, resolveUsersUseCase)
                                .invoke(event.statusId, event.viewerId, event.viewedAt)
                        }
                    }
                }
                .launchIn(scope)
        }

        if (reconnectJob?.isActive != true) {
            reconnectJob = statusSyncManager.connectionState
                .filter { it == AppConnectionState.Connected }
                .onEach { safely { syncFeed() } }
                .launchIn(scope)
        }
    }

    private suspend fun syncFeed() {
        StatusFeedSyncTask(statusRepository, obtainOwnerUserUseCase, resolveUsersUseCase, clock).invoke()
    }

    /** One failing event must not end the collection of the following ones. */
    private suspend fun safely(block: suspend () -> Unit) {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
