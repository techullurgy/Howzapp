package com.techullurgy.howzapp.server.realtime.domain.model

import com.techullurgy.howzapp.server.platform.domain.UserId

/** One running realtime instance (a process). A new id each start, so a restarted instance never inherits stale entries. */
@JvmInline
value class InstanceId(val value: String) {
    init {
        require(value.isNotBlank() && value.length <= MAX_LENGTH) { "Bad instance id" }
    }

    override fun toString(): String = value

    companion object {
        const val MAX_LENGTH = 64
    }
}

/** The instance this process runs as. */
class LocalInstance(val id: InstanceId)

/** One websocket connection (one device). */
@JvmInline
value class ConnectionId(val value: String) {
    override fun toString(): String = value
}

/**
 * A server event for [recipient]: [payload] is the client event already encoded (the producing service encoded it in
 * the app's websocket format), so realtime forwards it untouched.
 */
data class Delivery(val recipient: UserId, val payload: String)

/** Why the server closes a connection; the client reconnects in every case. */
enum class CloseReason {
    /** Its outgoing queue filled up: the client reads too slowly. It resyncs after reconnecting. */
    TOO_SLOW,

    /** The access token the connection was opened with expired; reconnect with a fresh one. */
    TOKEN_EXPIRED,

    /** This instance is stopping. */
    SHUTTING_DOWN,
}

/** A connected device, as the domain sees it; implemented by the websocket handler. */
interface ClientSession {
    val id: ConnectionId
    val userId: UserId

    /** Queues [payload] for sending; false when the queue is full or the session is closed. Never suspends. */
    fun offer(payload: String): Boolean

    /** Closes the connection (the handler then reports the disconnect). */
    fun close(reason: CloseReason)
}
