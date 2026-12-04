package com.techullurgy.howzapp.server.realtime.data.redis

import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.realtime.domain.model.InstanceId

/**
 * Redis layout. Every key carries the hash tag `{rt}`, so the scripts that touch several keys stay in one slot on a
 * Redis Cluster (the data is small: one hash field per open connection).
 *
 * - `{rt}:instances` — hash: instance id → alive-until (epoch ms, Redis server time).
 * - `{rt}:conn:<userId>` — hash: connection id → instance id.
 * - `{rt}:users:<instanceId>` — set: users with a connection on that instance (to clean up after it dies).
 * - `{rt}:relay:<instanceId>` — pub/sub channel of deliveries for that instance.
 */
internal object RedisKeys {
    const val INSTANCES = "{rt}:instances"
    const val CONNECTIONS_PREFIX = "{rt}:conn:"

    fun connections(userId: UserId) = CONNECTIONS_PREFIX + userId.value
    fun users(instance: InstanceId) = "{rt}:users:${instance.value}"
    fun relay(instance: InstanceId) = "{rt}:relay:${instance.value}"
}
