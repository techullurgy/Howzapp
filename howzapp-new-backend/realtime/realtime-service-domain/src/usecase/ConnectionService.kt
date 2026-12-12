package com.techullurgy.howzapp.server.realtime.domain.usecase

import com.techullurgy.howzapp.server.platform.domain.Clock
import com.techullurgy.howzapp.server.realtime.domain.model.ClientSession
import com.techullurgy.howzapp.server.realtime.domain.model.LocalInstance
import com.techullurgy.howzapp.server.realtime.domain.port.ConnectionEventPublisher
import com.techullurgy.howzapp.server.realtime.domain.port.ConnectionRegistry
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service

private val log = LoggerFactory.getLogger(ConnectionService::class.java)

/** A device connecting and disconnecting. */
@Service
class ConnectionService(
    private val hub: SessionHub,
    private val registry: ConnectionRegistry,
    private val events: ConnectionEventPublisher,
    private val instance: LocalInstance,
    private val clock: Clock,
) {
    /**
     * Opens [session] for deliveries. It joins the local hub first, so a delivery routed as soon as the registry knows
     * it isn't missed. The user's first live connection anywhere publishes "online".
     */
    suspend fun connected(session: ClientSession) {
        hub.add(session)
        val first = try {
            registry.register(session.userId, session.id, instance.id)
        } catch (e: Exception) {
            hub.remove(session)
            throw e
        }
        log.debug("{} connected ({}), first: {}", session.userId, session.id, first)
        if (first) events.connectionChanged(session.userId, online = true, at = clock.now())
    }

    /** Closes [session]; the user's last live connection anywhere publishes "offline" (its time is the last seen). */
    suspend fun disconnected(session: ClientSession) {
        hub.remove(session)
        val last = registry.unregister(session.userId, session.id, instance.id)
        log.debug("{} disconnected ({}), last: {}", session.userId, session.id, last)
        if (last) events.connectionChanged(session.userId, online = false, at = clock.now())
    }
}
