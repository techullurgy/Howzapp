package com.techullurgy.howzapp.server.platform.messaging

import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.Serializable
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.cloud.stream.function.StreamBridge
import org.springframework.messaging.Message
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.assertEquals

class StreamEventPublisherTest {

    @Serializable
    data class UserRenamed(val userId: String, val displayName: String)

    private val streamBridge = mockk<StreamBridge>()
    private val clock = Clock.fixed(Instant.ofEpochMilli(1_000), ZoneOffset.UTC)
    private val publisher = StreamEventPublisher(streamBridge, clock)

    @Test
    fun `sends an encoded envelope keyed by the entity`() = runTest {
        val sent = slot<Message<ByteArray>>()
        every { streamBridge.send("user-events", capture(sent)) } returns true

        publisher.publish("user-events", "user.updated", "u1", UserRenamed("u1", "Ann"), UserRenamed.serializer())

        val envelope = decodeEnvelope(sent.captured.payload)
        assertEquals("user.updated", envelope.type)
        assertEquals("u1", envelope.key)
        assertEquals(1_000, envelope.occurredAt)
        assertEquals(UserRenamed("u1", "Ann"), envelope.payloadAs(UserRenamed.serializer()))
        assertEquals("u1", sent.captured.headers[EventHeaders.PARTITION_KEY])
        assertEquals("user.updated", sent.captured.headers[EventHeaders.EVENT_TYPE])
    }

    @Test
    fun `fails when the binder does not accept the event`() = runTest {
        every { streamBridge.send(any(), any<Message<ByteArray>>()) } returns false

        assertThrows<IllegalStateException> {
            publisher.publish("user-events", "user.updated", "u1", UserRenamed("u1", "Ann"), UserRenamed.serializer())
        }
    }

    @Test
    fun `decoding ignores fields it does not know`() {
        val bytes = """{"id":"e","type":"t","key":"k","occurredAt":1,"payload":{},"newField":true}""".encodeToByteArray()

        assertEquals("t", decodeEnvelope(bytes).type)
    }
}

class EnvelopeConsumerTest {
    @Test
    fun `decodes the envelope and runs the handler to completion`() {
        val handled = mutableListOf<String>()
        val consumer = envelopeConsumer { envelope ->
            kotlinx.coroutines.delay(1)
            handled += envelope.type
        }
        val envelope = EventEnvelope("e1", "user.contact-added", "u1", 1, kotlinx.serialization.json.JsonObject(emptyMap()))

        consumer.accept(org.springframework.messaging.support.MessageBuilder.withPayload(envelope.encode()).build())

        assertEquals(listOf("user.contact-added"), handled)
    }

    @Test
    fun `handler failures reach the binder`() {
        val consumer = envelopeConsumer { error("boom") }
        val envelope = EventEnvelope("e1", "t", "k", 1, kotlinx.serialization.json.JsonObject(emptyMap()))

        assertThrows<IllegalStateException> {
            consumer.accept(org.springframework.messaging.support.MessageBuilder.withPayload(envelope.encode()).build())
        }
    }
}
