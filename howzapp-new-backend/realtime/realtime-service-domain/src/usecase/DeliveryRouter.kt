package com.techullurgy.howzapp.server.realtime.domain.usecase

import com.techullurgy.howzapp.server.realtime.domain.model.Delivery
import com.techullurgy.howzapp.server.realtime.domain.model.LocalInstance
import com.techullurgy.howzapp.server.realtime.domain.port.ConnectionRegistry
import com.techullurgy.howzapp.server.realtime.domain.port.InstanceRelay
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service

private val log = LoggerFactory.getLogger(DeliveryRouter::class.java)

/**
 * Gets a delivery to the recipient's connections, wherever they are. Each delivery is consumed by one instance; it
 * delivers to its own connections and relays to the other instances the recipient is connected to. A recipient with
 * no connection gets nothing: events are hints, and the client syncs when it connects.
 */
@Service
class DeliveryRouter(
    private val hub: SessionHub,
    private val registry: ConnectionRegistry,
    private val relay: InstanceRelay,
    private val instance: LocalInstance,
) {
    suspend fun route(delivery: Delivery) {
        for (target in registry.instancesOf(delivery.recipient)) {
            if (target == instance.id) {
                deliverLocally(delivery)
            } else {
                relay.send(target, delivery)
            }
        }
    }

    /** Delivers what other instances relay to this one; runs until cancelled (for as long as the instance runs). */
    suspend fun receiveRelayed() {
        relay.incoming(instance.id).collect(::deliverLocally)
    }

    /** A delivery for this instance's own connections (consumed here or relayed by another instance). */
    fun deliverLocally(delivery: Delivery) {
        val count = hub.deliver(delivery.recipient, delivery.payload)
        log.trace("Delivered to {} connection(s) of {}", count, delivery.recipient)
    }
}
