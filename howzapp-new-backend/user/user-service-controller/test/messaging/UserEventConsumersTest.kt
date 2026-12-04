package com.techullurgy.howzapp.server.user.controller.messaging

import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.platform.messaging.EventEnvelope
import com.techullurgy.howzapp.server.platform.messaging.MessagingJson
import com.techullurgy.howzapp.server.platform.messaging.encode
import com.techullurgy.howzapp.server.platform.messaging.events.AccountCreatedEvent
import com.techullurgy.howzapp.server.platform.messaging.events.EventTypes
import com.techullurgy.howzapp.server.platform.messaging.events.UserConnectionEvent
import com.techullurgy.howzapp.server.user.domain.usecase.PresenceService
import com.techullurgy.howzapp.server.user.domain.usecase.UserProvisioning
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.confirmVerified
import io.mockk.mockk
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.JsonObject
import org.junit.jupiter.api.Test
import org.springframework.messaging.support.MessageBuilder
import java.time.Instant

class UserEventConsumersTest {
    private val provisioning = mockk<UserProvisioning>()
    private val presence = mockk<PresenceService>(relaxUnitFun = true)
    private val consumers = UserEventConsumers()

    private fun <T> message(type: String, payload: T, serializer: KSerializer<T>) = MessageBuilder.withPayload(
        EventEnvelope("e1", type, "u1", 1, MessagingJson.encodeToJsonElement(serializer, payload)).encode(),
    ).build()

    @Test
    fun `account created provisions the user`() {
        coEvery { provisioning.ensure(any(), any(), any()) } returns mockk()

        consumers.accountEvents(provisioning).accept(
            message(EventTypes.ACCOUNT_CREATED, AccountCreatedEvent("u1", "+15550000001", 2_000), AccountCreatedEvent.serializer()),
        )

        coVerify { provisioning.ensure(UserId("u1"), "+15550000001", Instant.ofEpochMilli(2_000)) }
    }

    @Test
    fun `connection events update presence`() {
        consumers.connectionEvents(presence).accept(
            message(EventTypes.USER_CONNECTION, UserConnectionEvent("u1", online = false, at = 3_000), UserConnectionEvent.serializer()),
        )

        coVerify { presence.connectionChanged(UserId("u1"), false, Instant.ofEpochMilli(3_000)) }
    }

    @Test
    fun `other event types are skipped`() {
        consumers.accountEvents(provisioning).accept(message("auth.something-new", JsonObject(emptyMap()), JsonObject.serializer()))
        consumers.connectionEvents(presence).accept(message("realtime.something-new", JsonObject(emptyMap()), JsonObject.serializer()))

        confirmVerified(provisioning, presence)
    }
}
