package com.techullurgy.howzapp.feature.status.domain.api.events

import kotlin.time.Instant

sealed interface StatusEvent {
    sealed interface Incoming : StatusEvent {
        /** Someone posted a status; fetch the feed. */
        data object SyncTriggerEvent : Incoming

        /** [viewerId] watched the signed-in user's status [statusId]. */
        data class StatusViewedEvent(
            val statusId: String,
            val viewerId: String,
            val viewedAt: Instant,
        ) : Incoming
    }
}
