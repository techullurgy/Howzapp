package com.techullurgy.howzapp.server.realtime.controller.messaging

import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.platform.messaging.EventEnvelope
import com.techullurgy.howzapp.server.platform.messaging.MessagingJson
import com.techullurgy.howzapp.server.platform.messaging.encode
import com.techullurgy.howzapp.server.platform.messaging.events.EventTypes
import com.techullurgy.howzapp.server.platform.messaging.events.RealtimeDelivery
import com.techullurgy.howzapp.server.platform.messaging.events.UserConnectionEvent
import com.techullurgy.howzapp.server.realtime.domain.model.Delivery
import com.techullurgy.howzapp.server.realtime.domain.usecase.DeliveryRouter
import io.mockk.coVerify
import io.mockk.confirmVerified
import io.mockk.mockk
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Test
import org.springframework.messaging.support.MessageBuilder

class DeliveryConsumersTest {
    private val router = mockk<DeliveryRouter>(relaxUnitFun = true)
    private val consumer = DeliveryConsumers().deliveries(router)

    private fun <T> message(type: String, payload: T, serializer: KSerializer<T>) = MessageBuilder.withPayload(
        EventEnvelope("e1", type, "k", 1, MessagingJson.encodeToJsonElement(serializer, payload)).encode(),
    ).build()

    @Test
    fun `deliveries are routed with the event as the producer encoded it, other types are skipped`() {
        val event = Json.parseToJsonElement("""{"type":"chat.message_updated","conversationId":"c1","messageId":"m1"}""")

        consumer.accept(message(EventTypes.DELIVERY, RealtimeDelivery("ann", event), RealtimeDelivery.serializer()))
        consumer.accept(message(EventTypes.USER_CONNECTION, UserConnectionEvent("ann", true, 1), UserConnectionEvent.serializer()))

        coVerify { router.route(Delivery(UserId("ann"), """{"type":"chat.message_updated","conversationId":"c1","messageId":"m1"}""")) }
        confirmVerified(router)
    }
}
