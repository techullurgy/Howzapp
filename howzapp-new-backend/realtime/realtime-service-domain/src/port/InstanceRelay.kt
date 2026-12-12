package com.techullurgy.howzapp.server.realtime.domain.port

import com.techullurgy.howzapp.server.realtime.domain.model.Delivery
import com.techullurgy.howzapp.server.realtime.domain.model.InstanceId
import kotlinx.coroutines.flow.Flow

/** Hands deliveries to another realtime instance (fire and forget: a lost hint is recovered by the client's next sync). */
interface InstanceRelay {
    suspend fun send(instance: InstanceId, delivery: Delivery)

    /** Deliveries other instances sent to [instance]; collected for as long as this instance runs. */
    fun incoming(instance: InstanceId): Flow<Delivery>
}
