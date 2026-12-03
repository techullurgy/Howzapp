package com.techullurgy.howzapp.feature.users.data.sync

import com.techullurgy.howzapp.common.websocket.ClientToServer
import com.techullurgy.howzapp.common.websocket.ServerToClient
import com.techullurgy.howzapp.common.websocket.UserBasedServerToClient
import com.techullurgy.howzapp.common.websocket.UserServerEvents
import com.techullurgy.howzapp.core.domain.AppConnectionState
import com.techullurgy.howzapp.feature.users.data.mappers.toUser
import com.techullurgy.howzapp.feature.users.domain.api.events.UserEvent
import com.techullurgy.howzapp.feature.users.domain.api.sync.UsersSyncManager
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

@Singleton(binds = [UsersSyncManager::class])
internal class UsersSyncManagerImpl(
    @Provided private val syncManager: SyncManager<ServerToClient, ClientToServer>,
    @Provided externalScope: CoroutineScope,
) : UsersSyncManager {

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

    override val events: Flow<UserEvent.Incoming> =
        syncManager.incomingFlow
            .filterIsInstance<UserBasedServerToClient>()
            .map { it.toUserEventIncoming() }
}

internal fun UserBasedServerToClient.toUserEventIncoming(): UserEvent.Incoming = when (this) {
    is UserServerEvents.UserUpdated -> UserEvent.Incoming.UserUpdated(user.toUser())
    UserServerEvents.ContactsSyncTrigger -> UserEvent.Incoming.ContactsSyncTrigger
}
