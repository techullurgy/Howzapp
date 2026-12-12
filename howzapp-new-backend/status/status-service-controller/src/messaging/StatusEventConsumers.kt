package com.techullurgy.howzapp.server.status.controller.messaging

import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.platform.messaging.EventEnvelope
import com.techullurgy.howzapp.server.platform.messaging.envelopeConsumer
import com.techullurgy.howzapp.server.platform.messaging.events.ContactChangedEvent
import com.techullurgy.howzapp.server.platform.messaging.events.EventTypes
import com.techullurgy.howzapp.server.platform.messaging.payloadAs
import com.techullurgy.howzapp.server.status.domain.usecase.ContactProjection
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.messaging.Message
import java.util.function.Consumer

/** Spring Cloud Stream consumer (named in `spring.cloud.function.definition`); other event types are skipped. */
@Configuration(proxyBeanMethods = false)
class StatusEventConsumers {

    /** `user.events`: contact lists, for who sees whose statuses. */
    @Bean
    fun contactEvents(projection: ContactProjection): Consumer<Message<ByteArray>> = envelopeConsumer { envelope ->
        handleContactEvent(projection, envelope)
    }
}

internal suspend fun handleContactEvent(projection: ContactProjection, envelope: EventEnvelope) {
    when (envelope.type) {
        EventTypes.CONTACT_ADDED -> envelope.contact().let { (owner, contact) -> projection.contactAdded(owner, contact) }
        EventTypes.CONTACT_REMOVED -> envelope.contact().let { (owner, contact) -> projection.contactRemoved(owner, contact) }
        else -> Unit
    }
}

private fun EventEnvelope.contact(): Pair<UserId, UserId> =
    payloadAs(ContactChangedEvent.serializer()).let { UserId(it.ownerId) to UserId(it.contactId) }
