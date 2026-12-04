package com.techullurgy.howzapp.server.conversation.controller.messaging

import com.techullurgy.howzapp.server.conversation.domain.usecase.ReceiptService
import com.techullurgy.howzapp.server.conversation.domain.usecase.UserRegistry
import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.platform.messaging.EventEnvelope
import com.techullurgy.howzapp.server.platform.messaging.envelopeConsumer
import com.techullurgy.howzapp.server.platform.messaging.events.AccountCreatedEvent
import com.techullurgy.howzapp.server.platform.messaging.events.EventTypes
import com.techullurgy.howzapp.server.platform.messaging.events.UserConnectionEvent
import com.techullurgy.howzapp.server.platform.messaging.payloadAs
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.messaging.Message
import java.time.Instant
import java.util.function.Consumer

/** Spring Cloud Stream consumers (named in `spring.cloud.function.definition`); unknown event types are skipped. */
@Configuration(proxyBeanMethods = false)
class ConversationEventConsumers {

    /** `auth.events`: new users may be chatted with. */
    @Bean
    fun accountEvents(registry: UserRegistry): Consumer<Message<ByteArray>> = envelopeConsumer { handleAccountEvent(registry, it) }

    /** `realtime.connections`: a user who comes online is asked for receipts they still owe. */
    @Bean
    fun connectionEvents(receipts: ReceiptService): Consumer<Message<ByteArray>> = envelopeConsumer { handleConnectionEvent(receipts, it) }
}

internal suspend fun handleAccountEvent(registry: UserRegistry, envelope: EventEnvelope) {
    if (envelope.type != EventTypes.ACCOUNT_CREATED) return
    val event = envelope.payloadAs(AccountCreatedEvent.serializer())
    registry.accountCreated(UserId(event.userId), Instant.ofEpochMilli(event.createdAt))
}

internal suspend fun handleConnectionEvent(receipts: ReceiptService, envelope: EventEnvelope) {
    if (envelope.type != EventTypes.USER_CONNECTION) return
    val event = envelope.payloadAs(UserConnectionEvent.serializer())
    if (event.online) receipts.requestMissingReceipts(UserId(event.userId))
}
