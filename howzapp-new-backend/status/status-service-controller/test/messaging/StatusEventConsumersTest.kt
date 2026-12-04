package com.techullurgy.howzapp.server.status.controller.messaging

import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.platform.messaging.EventEnvelope
import com.techullurgy.howzapp.server.platform.messaging.MessagingJson
import com.techullurgy.howzapp.server.platform.messaging.encode
import com.techullurgy.howzapp.server.platform.messaging.events.AccountCreatedEvent
import com.techullurgy.howzapp.server.platform.messaging.events.ContactChangedEvent
import com.techullurgy.howzapp.server.platform.messaging.events.EventTypes
import com.techullurgy.howzapp.server.status.domain.usecase.ContactProjection
import io.mockk.coVerifyOrder
import io.mockk.confirmVerified
import io.mockk.mockk
import kotlinx.serialization.KSerializer
import org.junit.jupiter.api.Test
import org.springframework.messaging.support.MessageBuilder

class StatusEventConsumersTest {
    private val projection = mockk<ContactProjection>(relaxUnitFun = true)
    private val consumer = StatusEventConsumers().contactEvents(projection)

    private fun <T> message(type: String, payload: T, serializer: KSerializer<T>) = MessageBuilder.withPayload(
        EventEnvelope("e1", type, "k", 1, MessagingJson.encodeToJsonElement(serializer, payload)).encode(),
    ).build()

    @Test
    fun `contact events update the projection, other types are skipped`() {
        consumer.accept(message(EventTypes.CONTACT_ADDED, ContactChangedEvent("ann", "bob", 1), ContactChangedEvent.serializer()))
        consumer.accept(message(EventTypes.ACCOUNT_CREATED, AccountCreatedEvent("ann", "+1", 1), AccountCreatedEvent.serializer()))
        consumer.accept(message(EventTypes.CONTACT_REMOVED, ContactChangedEvent("ann", "bob", 2), ContactChangedEvent.serializer()))

        coVerifyOrder {
            projection.contactAdded(UserId("ann"), UserId("bob"))
            projection.contactRemoved(UserId("ann"), UserId("bob"))
        }
        confirmVerified(projection)
    }
}
