@file:Suppress("unused")

package com.techullurgy.howzapp.feature.status.domain.impl.observers

import com.techullurgy.howzapp.feature.status.domain.api.observers.StatusExpiryObserver
import com.techullurgy.howzapp.feature.status.domain.api.repositories.StatusRepository
import com.techullurgy.howzapp.feature.status.domain.impl.tasks.ExpiredStatusCleanupTask
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.mapLatest
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Singleton
import kotlin.time.Clock

/**
 * Deletes each status when it reaches its 24 hours: waits for the soonest expiry, deletes, and
 * repeats for the next one. Needs no connection. A status that expired while the app was closed
 * is deleted as soon as this starts.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@Singleton(binds = [StatusExpiryObserver::class])
internal class DefaultStatusExpiryObserver(
    @Provided private val scope: CoroutineScope,
    @Provided private val statusRepository: StatusRepository,
    private val clock: Clock = Clock.System,
) : StatusExpiryObserver {

    override fun observe() {
        statusRepository.observeEarliestExpiry()
            .distinctUntilChanged()
            .mapLatest { earliest ->
                if (earliest != null) {
                    val wait = earliest - clock.now()
                    if (wait.isPositive()) delay(wait)
                    ExpiredStatusCleanupTask(statusRepository, clock).invoke()
                }
            }
            .launchIn(scope)
    }
}
