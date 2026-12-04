package com.techullurgy.howzapp.server.realtime.domain.usecase

import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.realtime.domain.fakes.ANN
import com.techullurgy.howzapp.server.realtime.domain.fakes.BOB
import com.techullurgy.howzapp.server.realtime.domain.fakes.FakeRegistry
import com.techullurgy.howzapp.server.realtime.domain.fakes.FakeSession
import com.techullurgy.howzapp.server.realtime.domain.fakes.HERE
import com.techullurgy.howzapp.server.realtime.domain.fakes.MutableClock
import com.techullurgy.howzapp.server.realtime.domain.fakes.RecordingEvents
import com.techullurgy.howzapp.server.realtime.domain.fakes.RecordingRelay
import com.techullurgy.howzapp.server.realtime.domain.fakes.THERE
import com.techullurgy.howzapp.server.realtime.domain.model.CloseReason
import com.techullurgy.howzapp.server.realtime.domain.model.ConnectionId
import com.techullurgy.howzapp.server.realtime.domain.model.Delivery
import com.techullurgy.howzapp.server.realtime.domain.model.InstanceId
import com.techullurgy.howzapp.server.realtime.domain.model.LocalInstance
import com.techullurgy.howzapp.server.realtime.domain.port.ConnectionRegistry
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.time.Duration
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class RealtimeUseCasesTest {
    private val clock = MutableClock()
    private val registry = FakeRegistry()
    private val relay = RecordingRelay()
    private val events = RecordingEvents()
    private val hub = SessionHub()
    private val here = LocalInstance(HERE)
    private val connections = ConnectionService(hub, registry, events, here, clock)
    private val router = DeliveryRouter(hub, registry, relay, here)
    private val maintenance = InstanceMaintenance(hub, registry, events, here, clock)

    @BeforeEach
    fun alive() = runTest {
        registry.heartbeat(HERE)
        registry.heartbeat(THERE)
    }

    @Test
    fun `only the first connection publishes online and only the last one offline`() = runTest {
        val phone = FakeSession(ANN, "phone")
        val laptop = FakeSession(ANN, "laptop")

        connections.connected(phone)
        connections.connected(laptop)
        assertEquals(listOf(ANN to true), events.take())

        connections.disconnected(phone)
        assertEquals(emptyList(), events.take())
        clock.advance(Duration.ofSeconds(5))
        connections.disconnected(laptop)
        assertEquals(listOf(Triple(ANN, false, clock.now())), events.events)
        assertTrue(hub.sessionsOf(ANN).isEmpty())
    }

    @Test
    fun `a connection on another instance means the user is already online`() = runTest {
        registry.register(ANN, ConnectionId("elsewhere"), THERE)

        connections.connected(FakeSession(ANN, "phone"))

        assertEquals(emptyList(), events.take())
    }

    @Test
    fun `a stale connection on a dead instance does not count`() = runTest {
        registry.register(ANN, ConnectionId("elsewhere"), THERE)
        registry.kill(THERE)

        connections.connected(FakeSession(ANN, "phone"))

        assertEquals(listOf(ANN to true), events.take())
    }

    @Test
    fun `a registry failure leaves no half-open session behind`() = runTest {
        val broken = object : ConnectionRegistry by registry {
            override suspend fun register(userId: UserId, connection: ConnectionId, instance: InstanceId): Boolean =
                error("registry down")
        }
        val service = ConnectionService(hub, broken, events, here, clock)

        assertFailsWith<IllegalStateException> { service.connected(FakeSession(ANN, "phone")) }

        assertTrue(hub.sessionsOf(ANN).isEmpty())
        assertEquals(emptyList(), events.take())
    }

    @Test
    fun `deliveries reach local connections and are relayed to other instances`() = runTest {
        val phone = FakeSession(ANN, "phone")
        val laptop = FakeSession(ANN, "laptop")
        connections.connected(phone)
        connections.connected(laptop)
        registry.register(ANN, ConnectionId("tablet"), THERE)

        router.route(Delivery(ANN, "hello"))

        assertEquals(listOf("hello"), phone.received)
        assertEquals(listOf("hello"), laptop.received)
        assertEquals(listOf(THERE to Delivery(ANN, "hello")), relay.sent)
    }

    @Test
    fun `a delivery for someone offline is dropped`() = runTest {
        router.route(Delivery(BOB, "hello"))

        assertTrue(relay.sent.isEmpty())
    }

    @Test
    fun `a relayed delivery goes to local connections only`() = runTest {
        val phone = FakeSession(ANN, "phone")
        connections.connected(phone)

        router.deliverLocally(Delivery(ANN, "relayed"))

        assertEquals(listOf("relayed"), phone.received)
        assertTrue(relay.sent.isEmpty())
    }

    @Test
    fun `a client that can't keep up is closed, the others still get their events`() = runTest {
        val slow = FakeSession(ANN, "slow", capacity = 1)
        val fast = FakeSession(ANN, "fast")
        connections.connected(slow)
        connections.connected(fast)

        router.route(Delivery(ANN, "one"))
        router.route(Delivery(ANN, "two"))

        assertEquals(CloseReason.TOO_SLOW, slow.closedWith)
        assertEquals(listOf("one", "two"), fast.received)
    }

    @Test
    fun `the sweep removes dead instances and takes their users offline`() = runTest {
        connections.connected(FakeSession(ANN, "phone"))
        registry.register(ANN, ConnectionId("tablet"), THERE)
        registry.register(BOB, ConnectionId("bob-phone"), THERE)
        events.take()
        registry.kill(THERE)

        maintenance.sweep()

        assertEquals(listOf(BOB to false), events.take())
        assertEquals(setOf(HERE), registry.instancesOf(ANN))
        maintenance.sweep()
        assertEquals(emptyList(), events.take())
    }

    @Test
    fun `shutdown closes every connection and leaves the registry`() = runTest {
        val phone = FakeSession(ANN, "phone")
        connections.connected(phone)
        connections.connected(FakeSession(BOB, "bob-phone"))
        registry.register(BOB, ConnectionId("bob-tablet"), THERE)
        events.take()

        maintenance.shutdown()

        assertEquals(CloseReason.SHUTTING_DOWN, phone.closedWith)
        assertEquals(listOf(ANN to false), events.take())
        assertEquals(setOf(THERE), registry.instancesOf(BOB))

        // The handlers report the closed connections afterwards: nothing is published twice.
        connections.disconnected(phone)
        assertEquals(emptyList(), events.take())
    }
}
