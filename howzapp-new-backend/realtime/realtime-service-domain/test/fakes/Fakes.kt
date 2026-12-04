package com.techullurgy.howzapp.server.realtime.domain.fakes

import com.techullurgy.howzapp.server.platform.domain.Clock
import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.realtime.domain.model.ClientSession
import com.techullurgy.howzapp.server.realtime.domain.model.CloseReason
import com.techullurgy.howzapp.server.realtime.domain.model.ConnectionId
import com.techullurgy.howzapp.server.realtime.domain.model.Delivery
import com.techullurgy.howzapp.server.realtime.domain.model.InstanceId
import com.techullurgy.howzapp.server.realtime.domain.port.ConnectionEventPublisher
import com.techullurgy.howzapp.server.realtime.domain.port.ConnectionRegistry
import com.techullurgy.howzapp.server.realtime.domain.port.InstanceRelay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import java.time.Duration
import java.time.Instant

class MutableClock(var instant: Instant = Instant.parse("2026-01-01T00:00:00Z")) : Clock {
    override fun now(): Instant = instant
    fun advance(by: Duration) {
        instant += by
    }
}

/** Registry with explicit liveness: instances are alive after a heartbeat until [kill]ed. */
class FakeRegistry : ConnectionRegistry {
    val connections = linkedMapOf<ConnectionId, Pair<UserId, InstanceId>>()
    val alive = linkedSetOf<InstanceId>()
    private val known = linkedSetOf<InstanceId>()

    fun kill(instance: InstanceId) {
        alive -= instance
    }

    private fun liveCount(userId: UserId) = connections.values.count { it.first == userId && it.second in alive }

    override suspend fun register(userId: UserId, connection: ConnectionId, instance: InstanceId): Boolean {
        val before = liveCount(userId)
        connections[connection] = userId to instance
        return before == 0
    }

    override suspend fun unregister(userId: UserId, connection: ConnectionId, instance: InstanceId): Boolean {
        connections.remove(connection) ?: return false
        return liveCount(userId) == 0
    }

    override suspend fun instancesOf(userId: UserId) =
        connections.values.filter { it.first == userId && it.second in alive }.map { it.second }.toSet()

    override suspend fun heartbeat(instance: InstanceId) {
        alive += instance
        known += instance
    }

    override suspend fun claimDeadInstances(): List<InstanceId> = (known - alive).toList().also { known -= it.toSet() }

    override suspend fun removeInstance(instance: InstanceId): List<UserId> {
        val users = connections.values.filter { it.second == instance }.map { it.first }.distinct()
        connections.values.removeIf { it.second == instance }
        alive -= instance
        known -= instance
        return users.filter { liveCount(it) == 0 }
    }
}

class RecordingRelay : InstanceRelay {
    val sent = mutableListOf<Pair<InstanceId, Delivery>>()
    override suspend fun send(instance: InstanceId, delivery: Delivery) {
        sent += instance to delivery
    }
    override fun incoming(instance: InstanceId): Flow<Delivery> = emptyFlow()
}

class RecordingEvents : ConnectionEventPublisher {
    val events = mutableListOf<Triple<UserId, Boolean, Instant>>()
    override suspend fun connectionChanged(userId: UserId, online: Boolean, at: Instant) {
        events += Triple(userId, online, at)
    }
    fun take(): List<Pair<UserId, Boolean>> = events.map { it.first to it.second }.also { events.clear() }
}

class FakeSession(
    override val userId: UserId,
    name: String,
    private val capacity: Int = 10,
) : ClientSession {
    override val id = ConnectionId(name)
    val received = mutableListOf<String>()
    var closedWith: CloseReason? = null

    override fun offer(payload: String): Boolean {
        if (closedWith != null || received.size >= capacity) return false
        received += payload
        return true
    }

    override fun close(reason: CloseReason) {
        if (closedWith == null) closedWith = reason
    }
}

val ANN = UserId("ann")
val BOB = UserId("bob")
val HERE = InstanceId("instance-a")
val THERE = InstanceId("instance-b")
