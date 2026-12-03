@file:Suppress("unused")

package com.techullurgy.howzapp.feature.status.data.sync

import com.techullurgy.howzapp.common.websocket.ClientToServer
import com.techullurgy.howzapp.common.websocket.ServerToClient
import com.techullurgy.howzapp.common.websocket.StatusBasedServerToClient
import com.techullurgy.howzapp.common.websocket.StatusServerEvents
import com.techullurgy.howzapp.core.domain.AppConnectionState
import com.techullurgy.howzapp.feature.status.domain.api.events.StatusEvent
import com.techullurgy.howzapp.feature.status.domain.api.sync.StatusSyncManager
import com.techullurgy.howzapp.infra.sync.api.SyncConnectionStatus
import com.techullurgy.howzapp.infra.sync.api.SyncManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Singleton
import kotlin.time.Instant

@Singleton(binds = [StatusSyncManager::class])
internal class StatusSyncManagerImpl(
    @Provided private val syncManager: SyncManager<ServerToClient, ClientToServer>,
    @Provided externalScope: CoroutineScope,
) : StatusSyncManager {

    override val connectionState: StateFlow<AppConnectionState> =
        syncManager.connectionStatus
            .map {
                when (it) {
                    SyncConnectionStatus.Connected -> AppConnectionState.Connected
                    SyncConnectionStatus.Connecting -> AppConnectionState.Connecting
                    SyncConnectionStatus.Disconnected -> AppConnectionState.Disconnected
                }
            }
            .stateIn(
                scope = externalScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = AppConnectionState.Disconnected
            )

    override val events: Flow<StatusEvent.Incoming> =
        syncManager.incomingFlow
            .filterIsInstance<StatusBasedServerToClient>()
            .map { it.toStatusEventIncoming() }
}

internal fun StatusBasedServerToClient.toStatusEventIncoming(): StatusEvent.Incoming = when (this) {
    StatusServerEvents.SyncTrigger -> StatusEvent.Incoming.SyncTriggerEvent

    is StatusServerEvents.StatusViewed -> StatusEvent.Incoming.StatusViewedEvent(
        statusId = statusId,
        viewerId = viewerId,
        viewedAt = Instant.fromEpochMilliseconds(viewedAt)
    )
}
