@file:Suppress("unused")

package com.techullurgy.howzapp.feature.status.domain.impl.observers

import com.techullurgy.howzapp.core.domain.AppConnectionState
import com.techullurgy.howzapp.core.utils.bufferUniqueSequential
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusRules
import com.techullurgy.howzapp.feature.status.domain.api.observers.StatusViewReceiptsUpstreamObserver
import com.techullurgy.howzapp.feature.status.domain.api.repositories.StatusRepository
import com.techullurgy.howzapp.feature.status.domain.api.sync.StatusSyncManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Singleton
import kotlin.time.Clock

/**
 * Reports "I watched this status" receipts, oldest first, while connected. A receipt whose
 * status has long expired is dropped instead of sent: the server no longer has the status.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@Singleton(binds = [StatusViewReceiptsUpstreamObserver::class])
internal class DefaultStatusViewReceiptsUpstreamObserver(
    @Provided private val scope: CoroutineScope,
    @Provided private val statusRepository: StatusRepository,
    @Provided private val statusSyncManager: StatusSyncManager,
    private val clock: Clock = Clock.System,
) : StatusViewReceiptsUpstreamObserver {

    private val receipts = statusRepository.observeUnsentViewReceipts()
        .bufferUniqueSequential { it.statusId }
        .onEach { receipt ->
            if (clock.now() > receipt.viewedAt + StatusRules.Lifetime) {
                statusRepository.markViewReceiptSent(receipt.statusId)
            } else {
                statusRepository.sendViewReceipt(receipt)
                    .onSuccess { statusRepository.markViewReceiptSent(receipt.statusId) }
            }
        }

    override fun observe() {
        statusSyncManager.connectionState
            .flatMapLatest { if (it == AppConnectionState.Connected) receipts else emptyFlow() }
            .launchIn(scope)
    }
}
