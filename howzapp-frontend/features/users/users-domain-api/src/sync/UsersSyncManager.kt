package com.techullurgy.howzapp.feature.users.domain.api.sync

import com.techullurgy.howzapp.core.domain.AppConnectionState
import com.techullurgy.howzapp.feature.users.domain.api.events.UserEvent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/** The users feature's view of the websocket: connection state and user events. */
interface UsersSyncManager {
    val connectionState: StateFlow<AppConnectionState>
    val events: Flow<UserEvent.Incoming>
}
