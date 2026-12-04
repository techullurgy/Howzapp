package com.techullurgy.howzapp.server.realtime.data.registry

import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.realtime.domain.model.ConnectionId
import com.techullurgy.howzapp.server.realtime.domain.model.InstanceId
import com.techullurgy.howzapp.server.realtime.domain.port.ConnectionRegistry
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Test
import java.time.Duration
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The rules every [ConnectionRegistry] adapter must follow; each adapter's test extends this. */
abstract class ConnectionRegistryContract {
    protected abstract fun newRegistry(aliveFor: Duration = Duration.ofMinutes(1)): ConnectionRegistry

    protected val ann = UserId("ann")
    protected val bob = UserId("bob")
    protected val a = InstanceId("instance-a")
    protected val b = InstanceId("instance-b")

    private fun c(name: String) = ConnectionId(name)

    @Test
    fun `first and last connection of a user across instances`() = runBlocking {
        val registry = newRegistry().alive(listOf(a, b))

        assertTrue(registry.register(ann, c("phone"), a))
        assertFalse(registry.register(ann, c("laptop"), b))
        assertFalse(registry.register(ann, c("tablet"), a))
        assertEquals(setOf(a, b), registry.instancesOf(ann))

        assertFalse(registry.unregister(ann, c("phone"), a))
        assertFalse(registry.unregister(ann, c("tablet"), a))
        assertEquals(setOf(b), registry.instancesOf(ann))
        assertTrue(registry.unregister(ann, c("laptop"), b))
        assertEquals(emptySet(), registry.instancesOf(ann))

        assertFalse(registry.unregister(ann, c("laptop"), b), "already gone")
    }

    @Test
    fun `users are independent`() = runBlocking {
        val registry = newRegistry().alive(listOf(a))

        assertTrue(registry.register(ann, c("ann-phone"), a))
        assertTrue(registry.register(bob, c("bob-phone"), a))
        assertTrue(registry.unregister(ann, c("ann-phone"), a))
        assertEquals(setOf(a), registry.instancesOf(bob))
    }

    @Test
    fun `concurrent first connections elect exactly one first`() = runBlocking {
        val registry = newRegistry().alive(listOf(a, b))

        val results = (1..20).map { i -> async { registry.register(ann, c("device-$i"), if (i % 2 == 0) a else b) } }.awaitAll()

        assertEquals(1, results.count { it })
    }

    @Test
    fun `connections on a dead instance stop counting and are swept once`() = runBlocking {
        val registry = newRegistry(aliveFor = Duration.ofMillis(400))
        registry.heartbeat(a)
        registry.heartbeat(b)
        registry.register(ann, c("phone"), a)
        registry.register(ann, c("laptop"), b)
        registry.register(bob, c("bob-phone"), b)

        delay(250)
        registry.heartbeat(a)
        delay(250)

        assertEquals(setOf(a), registry.instancesOf(ann))
        assertEquals(emptySet(), registry.instancesOf(bob))
        assertEquals(listOf(b), registry.claimDeadInstances())
        assertEquals(emptyList(), registry.claimDeadInstances(), "claimed only once")
        assertEquals(listOf(bob), registry.removeInstance(b))
        assertEquals(setOf(a), registry.instancesOf(ann))
        assertTrue(registry.register(bob, c("bob-again"), a), "a stale entry doesn't block coming online")
    }

    @Test
    fun `removing an instance reports only users left with no live connection`() = runBlocking {
        val registry = newRegistry().alive(listOf(a, b))
        registry.register(ann, c("phone"), a)
        registry.register(ann, c("laptop"), b)
        registry.register(bob, c("bob-phone"), a)
        registry.register(bob, c("bob-old"), a)
        registry.unregister(bob, c("bob-old"), a)

        assertEquals(listOf(bob), registry.removeInstance(a))
        assertEquals(setOf(b), registry.instancesOf(ann))
        assertEquals(emptyList(), registry.removeInstance(a))
        assertFalse(registry.unregister(ann, c("phone"), a), "the handler reporting it afterwards changes nothing")
    }

    private suspend fun ConnectionRegistry.alive(instances: List<InstanceId>) = apply { instances.forEach { heartbeat(it) } }
}
