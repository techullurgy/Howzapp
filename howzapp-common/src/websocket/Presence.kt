package com.techullurgy.howzapp.common.websocket

import com.techullurgy.howzapp.common.dto.PresenceStateDto
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
sealed interface PresenceBasedServerToClient : ServerToClient

object PresenceServerEvents {
    /** Pushed to subscribers allowed to see [userId]'s presence when it changes. */
    @Serializable
    @SerialName("presence.changed")
    data class PresenceChanged(
        val userId: String,
        val state: PresenceStateDto,
        val lastSeen: Long? = null,
    ) : PresenceBasedServerToClient
}
