package com.techullurgy.howzapp.feature.status.domain.api.sync

import com.techullurgy.howzapp.core.domain.AppConnectionState
import com.techullurgy.howzapp.feature.status.domain.api.events.StatusEvent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface StatusSyncManager {
    val connectionState: StateFlow<AppConnectionState>

    val events: Flow<StatusEvent.Incoming>
}
