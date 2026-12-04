package com.techullurgy.howzapp.server.realtime.controller.messaging

import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.platform.messaging.EventEnvelope
import com.techullurgy.howzapp.server.platform.messaging.envelopeConsumer
import com.techullurgy.howzapp.server.platform.messaging.events.EventTypes
import com.techullurgy.howzapp.server.platform.messaging.events.RealtimeDelivery
import com.techullurgy.howzapp.server.platform.messaging.payloadAs
import com.techullurgy.howzapp.server.realtime.domain.model.Delivery
import com.techullurgy.howzapp.server.realtime.domain.usecase.DeliveryRouter
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.messaging.Message
import java.util.function.Consumer

/** Spring Cloud Stream consumer (named in `spring.cloud.function.definition`); other event types are skipped. */
@Configuration(proxyBeanMethods = false)
class DeliveryConsumers {

    /** `realtime.outbound`: an event for one user, from any service; consumed once across the realtime instances. */
    @Bean
    fun deliveries(router: DeliveryRouter): Consumer<Message<ByteArray>> = envelopeConsumer { envelope ->
        handleDelivery(router, envelope)
    }
}

internal suspend fun handleDelivery(router: DeliveryRouter, envelope: EventEnvelope) {
    if (envelope.type != EventTypes.DELIVERY) return
    val delivery = envelope.payloadAs(RealtimeDelivery.serializer())
    // The event is forwarded as the producer encoded it (it already carries its `type`).
    router.route(Delivery(UserId.parse(delivery.recipientId), delivery.event.toString()))
}
