package com.techullurgy.howzapp.server.platform.messaging

import com.techullurgy.howzapp.server.platform.messaging.EventHeaders.EVENT_TYPE
import com.techullurgy.howzapp.server.platform.messaging.EventHeaders.PARTITION_KEY
import kotlinx.serialization.KSerializer
import org.springframework.cloud.stream.function.StreamBridge
import org.springframework.messaging.support.MessageBuilder
import java.time.Clock
import java.util.UUID

/**
 * [EventPublisher] over [StreamBridge]. The envelope key also goes into the [PARTITION_KEY] header; bind it as the
 * Kafka record key with `spring.cloud.stream.kafka.bindings.<binding>.producer.message-key-expression:
 * headers['eventKey'].bytes` so all events of one entity land on one partition, in order.
 */
class StreamEventPublisher(
    private val streamBridge: StreamBridge,
    private val clock: Clock = Clock.systemUTC(),
) : EventPublisher {

    override suspend fun <T> publish(binding: String, type: String, key: String, payload: T, serializer: KSerializer<T>) {
        val envelope = EventEnvelope(
            id = UUID.randomUUID().toString(),
            type = type,
            key = key,
            occurredAt = clock.millis(),
            payload = MessagingJson.encodeToJsonElement(serializer, payload),
        )
        val message = MessageBuilder.withPayload(envelope.encode())
            .setHeader(PARTITION_KEY, key)
            .setHeader(EVENT_TYPE, type)
            .build()
        check(streamBridge.send(binding, message)) { "Event $type could not be sent to binding $binding" }
    }
}

object EventHeaders {
    const val PARTITION_KEY = "eventKey"
    const val EVENT_TYPE = "eventType"
}
