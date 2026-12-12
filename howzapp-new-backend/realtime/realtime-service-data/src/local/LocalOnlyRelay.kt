package com.techullurgy.howzapp.server.realtime.data.local

import com.techullurgy.howzapp.server.realtime.domain.model.Delivery
import com.techullurgy.howzapp.server.realtime.domain.model.InstanceId
import com.techullurgy.howzapp.server.realtime.domain.port.InstanceRelay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import org.slf4j.LoggerFactory

private val log = LoggerFactory.getLogger(LocalOnlyRelay::class.java)

/** [InstanceRelay] for a single instance: there is nobody to relay to (the registry only ever names this instance). */
class LocalOnlyRelay : InstanceRelay {
    override suspend fun send(instance: InstanceId, delivery: Delivery) {
        log.warn("No relay in single-instance mode; dropped a delivery for instance {}", instance)
    }

    override fun incoming(instance: InstanceId): Flow<Delivery> = emptyFlow()
}
