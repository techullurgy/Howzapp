package com.techullurgy.howzapp.common.websocket

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
sealed interface StatusBasedServerToClient : ServerToClient

/**
 * Server → client status events. Each is a hint: the client fetches the actual data over HTTP.
 * Timestamps are epoch milliseconds.
 */
object StatusServerEvents {

    /** A contact posted a status (or one was removed); fetch the status feed. */
    @Serializable
    @SerialName("status.sync_trigger")
    data object SyncTrigger : StatusBasedServerToClient

    /** [viewerId] watched the requester's status [statusId]. */
    @Serializable
    @SerialName("status.viewed")
    data class StatusViewed(
        val statusId: String,
        val viewerId: String,
        val viewedAt: Long,
    ) : StatusBasedServerToClient
}
