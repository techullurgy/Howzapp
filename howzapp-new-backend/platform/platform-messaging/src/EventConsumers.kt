package com.techullurgy.howzapp.server.platform.messaging

import kotlinx.coroutines.reactor.mono
import org.slf4j.LoggerFactory
import org.springframework.messaging.Message
import java.util.function.Consumer

private val log = LoggerFactory.getLogger("com.techullurgy.howzapp.server.platform.messaging.EventConsumers")

/**
 * A Spring Cloud Stream consumer bean that decodes the [EventEnvelope] and runs [handle] (a suspending use-case call).
 *
 * The Kafka binder calls consumers on its own listener threads, not on a WebFlux event loop, so waiting for the
 * coroutine there is fine and keeps the binder's semantics: the offset is committed only after [handle] returns, and
 * an exception makes the binder retry and then dead-letter the record.
 */
fun envelopeConsumer(handle: suspend (EventEnvelope) -> Unit): Consumer<Message<ByteArray>> = Consumer { message ->
    val envelope = decodeEnvelope(message.payload)
    log.debug("Handling {} {}", envelope.type, envelope.id)
    mono { handle(envelope) }.block()
}
