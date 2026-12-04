package com.techullurgy.howzapp.server.user.controller.messaging

import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.platform.messaging.EventEnvelope
import com.techullurgy.howzapp.server.platform.messaging.envelopeConsumer
import com.techullurgy.howzapp.server.platform.messaging.events.AccountCreatedEvent
import com.techullurgy.howzapp.server.platform.messaging.events.EventTypes
import com.techullurgy.howzapp.server.platform.messaging.events.UserConnectionEvent
import com.techullurgy.howzapp.server.platform.messaging.payloadAs
import com.techullurgy.howzapp.server.user.domain.usecase.PresenceService
import com.techullurgy.howzapp.server.user.domain.usecase.UserProvisioning
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.messaging.Message
import java.time.Instant
import java.util.function.Consumer

/**
 * Spring Cloud Stream consumers (named in `spring.cloud.function.definition`). Other event types on the same topics are
 * skipped, so producers can add types without breaking this service.
 */
@Configuration(proxyBeanMethods = false)
class UserEventConsumers {

    /** `auth.events`: a new account gets its user. */
    @Bean
    fun accountEvents(provisioning: UserProvisioning): Consumer<Message<ByteArray>> = envelopeConsumer { envelope ->
        handleAccountEvent(provisioning, envelope)
    }

    /** `realtime.connections`: a user's devices connected or all disconnected. */
    @Bean
    fun connectionEvents(presence: PresenceService): Consumer<Message<ByteArray>> = envelopeConsumer { envelope ->
        handleConnectionEvent(presence, envelope)
    }
}

internal suspend fun handleAccountEvent(provisioning: UserProvisioning, envelope: EventEnvelope) {
    if (envelope.type != EventTypes.ACCOUNT_CREATED) return
    val event = envelope.payloadAs(AccountCreatedEvent.serializer())
    provisioning.ensure(UserId(event.userId), event.phone, Instant.ofEpochMilli(event.createdAt))
}

internal suspend fun handleConnectionEvent(presence: PresenceService, envelope: EventEnvelope) {
    if (envelope.type != EventTypes.USER_CONNECTION) return
    val event = envelope.payloadAs(UserConnectionEvent.serializer())
    presence.connectionChanged(UserId(event.userId), event.online, Instant.ofEpochMilli(event.at))
}
