package com.techullurgy.howzapp.fakeserver.realtime

import com.techullurgy.howzapp.common.websocket.ServerToClient
import com.techullurgy.howzapp.fakeserver.core.MediaUrls
import kotlinx.coroutines.channels.Channel
import org.slf4j.LoggerFactory
import java.util.concurrent.ConcurrentHashMap

/**
 * A server event for every connected device of [userId]. [build] gets the receiving connection's [MediaUrls], so
 * events that carry media urls (`user.updated`) point at the host that device uses.
 */
class Delivery(val userId: String, val build: (MediaUrls) -> ServerToClient) {
    constructor(userId: String, event: ServerToClient) : this(userId, { event })
}

/** The open websocket connections, per user (a user may be connected from several devices). */
class ConnectionHub {
    private val log = LoggerFactory.getLogger(ConnectionHub::class.java)
    private val connections = ConcurrentHashMap<String, MutableSet<Connection>>()

    class Connection(val userId: String, val urls: MediaUrls) {
        val outgoing: Channel<ServerToClient> = Channel(Channel.BUFFERED)
    }

    /** Registers a connection; true when it is the user's first (they just came online). */
    fun register(connection: Connection): Boolean {
        var first = false
        connections.compute(connection.userId) { _, existing ->
            val set = existing ?: ConcurrentHashMap.newKeySet()
            first = set.isEmpty()
            set.add(connection)
            set
        }
        return first
    }

    /** Removes a connection; true when it was the user's last (they just went offline). */
    fun unregister(connection: Connection): Boolean {
        var last = false
        connections.computeIfPresent(connection.userId) { _, set ->
            set.remove(connection)
            last = set.isEmpty()
            if (last) null else set
        }
        connection.outgoing.close()
        return last
    }

    fun isConnected(userId: String): Boolean = connections[userId]?.isNotEmpty() == true

    fun connectedUsers(): Set<String> = connections.keys.toSet()

    fun dispatch(deliveries: Iterable<Delivery>) {
        deliveries.forEach { delivery ->
            connections[delivery.userId]?.forEach { connection ->
                val event = delivery.build(connection.urls)
                if (connection.outgoing.trySend(event).isFailure) {
                    log.warn("Dropped {} for {} (slow or closed connection)", event, delivery.userId)
                }
            }
        }
    }

    fun send(userId: String, event: ServerToClient) = dispatch(listOf(Delivery(userId, event)))
}
