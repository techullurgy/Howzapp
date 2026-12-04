package com.techullurgy.howzapp.server.conversation.controller.messaging

import com.techullurgy.howzapp.server.conversation.domain.usecase.ReceiptService
import com.techullurgy.howzapp.server.conversation.domain.usecase.UserRegistry
import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.platform.messaging.EventEnvelope
import com.techullurgy.howzapp.server.platform.messaging.MessagingJson
import com.techullurgy.howzapp.server.platform.messaging.encode
import com.techullurgy.howzapp.server.platform.messaging.events.AccountCreatedEvent
import com.techullurgy.howzapp.server.platform.messaging.events.EventTypes
import com.techullurgy.howzapp.server.platform.messaging.events.UserConnectionEvent
import io.mockk.coVerify
import io.mockk.confirmVerified
import io.mockk.mockk
import kotlinx.serialization.KSerializer
import org.junit.jupiter.api.Test
import org.springframework.messaging.support.MessageBuilder
import java.time.Instant

class ConversationEventConsumersTest {
    private val registry = mockk<UserRegistry>(relaxUnitFun = true)
    private val receipts = mockk<ReceiptService>(relaxUnitFun = true)
    private val consumers = ConversationEventConsumers()

    private fun <T> message(type: String, payload: T, serializer: KSerializer<T>) = MessageBuilder.withPayload(
        EventEnvelope("e1", type, "k", 1, MessagingJson.encodeToJsonElement(serializer, payload)).encode(),
    ).build()

    @Test
    fun `new accounts are registered and connecting users are asked for missing receipts`() {
        consumers.accountEvents(registry).accept(message(EventTypes.ACCOUNT_CREATED, AccountCreatedEvent("u1", "+1555", 2_000), AccountCreatedEvent.serializer()))
        consumers.connectionEvents(receipts).accept(message(EventTypes.USER_CONNECTION, UserConnectionEvent("u1", true, 3), UserConnectionEvent.serializer()))
        consumers.connectionEvents(receipts).accept(message(EventTypes.USER_CONNECTION, UserConnectionEvent("u1", false, 4), UserConnectionEvent.serializer()))

        coVerify { registry.accountCreated(UserId("u1"), Instant.ofEpochMilli(2_000)) }
        coVerify(exactly = 1) { receipts.requestMissingReceipts(UserId("u1")) }
        confirmVerified(registry, receipts)
    }
}
