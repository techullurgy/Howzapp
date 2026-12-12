package com.techullurgy.howzapp.server.realtime.data.local

import com.techullurgy.howzapp.server.platform.domain.Clock
import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.realtime.domain.model.ConnectionId
import com.techullurgy.howzapp.server.realtime.domain.model.InstanceId
import com.techullurgy.howzapp.server.realtime.domain.port.ConnectionRegistry
import java.time.Duration
import java.time.Instant

/**
 * [ConnectionRegistry] in this process, for running a **single** realtime instance (local development, tests). Same
 * rules as the Redis one; every call is serialized on this object.
 */
class InMemoryConnectionRegistry(private val clock: Clock, private val aliveFor: Duration) : ConnectionRegistry {
    private val connections = linkedMapOf<ConnectionId, Pair<UserId, InstanceId>>()
    private val aliveUntil = linkedMapOf<InstanceId, Instant>()

    private fun alive(instance: InstanceId) = aliveUntil[instance]?.isAfter(clock.now()) == true

    private fun liveCount(userId: UserId) = connections.values.count { (user, instance) -> user == userId && alive(instance) }

    override suspend fun register(userId: UserId, connection: ConnectionId, instance: InstanceId): Boolean = synchronized(this) {
        connections.remove(connection)
        val first = liveCount(userId) == 0
        connections[connection] = userId to instance
        first
    }

    override suspend fun unregister(userId: UserId, connection: ConnectionId, instance: InstanceId): Boolean = synchronized(this) {
        connections.remove(connection) != null && liveCount(userId) == 0
    }

    override suspend fun instancesOf(userId: UserId): Set<InstanceId> = synchronized(this) {
        connections.values.filter { (user, instance) -> user == userId && alive(instance) }.mapTo(linkedSetOf()) { it.second }
    }

    override suspend fun heartbeat(instance: InstanceId) = synchronized(this) {
        aliveUntil[instance] = clock.now() + aliveFor
    }

    override suspend fun claimDeadInstances(): List<InstanceId> = synchronized(this) {
        val now = clock.now()
        aliveUntil.filterValues { !it.isAfter(now) }.keys.toList().onEach(aliveUntil::remove)
    }

    override suspend fun removeInstance(instance: InstanceId): List<UserId> = synchronized(this) {
        aliveUntil.remove(instance)
        val users = connections.values.filter { it.second == instance }.map { it.first }.distinct()
        connections.values.removeIf { it.second == instance }
        users.filter { liveCount(it) == 0 }
    }
}
