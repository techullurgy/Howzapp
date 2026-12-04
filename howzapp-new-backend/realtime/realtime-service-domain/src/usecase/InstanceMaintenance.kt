package com.techullurgy.howzapp.server.realtime.domain.usecase

import com.techullurgy.howzapp.server.platform.domain.Clock
import com.techullurgy.howzapp.server.realtime.domain.model.CloseReason
import com.techullurgy.howzapp.server.realtime.domain.model.LocalInstance
import com.techullurgy.howzapp.server.realtime.domain.port.ConnectionEventPublisher
import com.techullurgy.howzapp.server.realtime.domain.port.ConnectionRegistry
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service

private val log = LoggerFactory.getLogger(InstanceMaintenance::class.java)

/** Keeps this instance's registry entries alive, cleans up after instances that died, and leaves cleanly on shutdown. */
@Service
class InstanceMaintenance(
    private val hub: SessionHub,
    private val registry: ConnectionRegistry,
    private val events: ConnectionEventPublisher,
    private val instance: LocalInstance,
    private val clock: Clock,
) {
    suspend fun heartbeat() = registry.heartbeat(instance.id)

    /** Removes instances that stopped heart-beating; their users with no other connection go offline. */
    suspend fun sweep() {
        for (dead in registry.claimDeadInstances()) {
            if (dead == instance.id) continue
            val offline = registry.removeInstance(dead)
            log.info("Removed dead instance {} ({} user(s) went offline)", dead, offline.size)
            val at = clock.now()
            offline.forEach { events.connectionChanged(it, online = false, at = at) }
        }
    }

    /**
     * Stopping: closes every connection (devices reconnect to another instance) and drops this instance from the
     * registry, so its users don't wait for the dead-instance sweep.
     */
    suspend fun shutdown() {
        hub.closeAll(CloseReason.SHUTTING_DOWN)
        val offline = registry.removeInstance(instance.id)
        val at = clock.now()
        offline.forEach { events.connectionChanged(it, online = false, at = at) }
    }
}
