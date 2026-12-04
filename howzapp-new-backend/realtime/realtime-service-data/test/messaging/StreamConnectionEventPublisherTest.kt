package com.techullurgy.howzapp.server.realtime.data.messaging

import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.platform.messaging.EventPublisher
import com.techullurgy.howzapp.server.platform.messaging.events.EventTypes
import com.techullurgy.howzapp.server.platform.messaging.events.UserConnectionEvent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.KSerializer
import org.junit.jupiter.api.Test
import java.time.Instant
import kotlin.test.assertEquals

class StreamConnectionEventPublisherTest {
    private val sent = mutableListOf<List<Any?>>()
    private val publisher = object : EventPublisher {
        override suspend fun <T> publish(binding: String, type: String, key: String, payload: T, serializer: KSerializer<T>) {
            sent += listOf(binding, type, key, payload)
        }
    }

    @Test
    fun `connection changes go to realtime connections keyed by user`() = runTest {
        StreamConnectionEventPublisher(publisher).connectionChanged(UserId("ann"), online = false, at = Instant.ofEpochMilli(42))

        assertEquals<List<List<Any?>>>(
            listOf(listOf("realtimeConnections", EventTypes.USER_CONNECTION, "ann", UserConnectionEvent("ann", false, 42))),
            sent,
        )
    }
}
