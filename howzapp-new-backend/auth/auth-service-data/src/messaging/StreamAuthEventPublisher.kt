package com.techullurgy.howzapp.server.auth.data.messaging

import com.techullurgy.howzapp.server.auth.domain.model.Account
import com.techullurgy.howzapp.server.auth.domain.port.AuthEventPublisher
import com.techullurgy.howzapp.server.platform.messaging.EventPublisher
import com.techullurgy.howzapp.server.platform.messaging.events.AccountCreatedEvent
import com.techullurgy.howzapp.server.platform.messaging.events.EventTypes

/** `auth.account-created` on the `authEvents` binding (topic `auth.events`), keyed by user id. */
class StreamAuthEventPublisher(private val publisher: EventPublisher) : AuthEventPublisher {

    override suspend fun accountCreated(account: Account) = publisher.publish(
        binding = BINDING,
        type = EventTypes.ACCOUNT_CREATED,
        key = account.userId.value,
        payload = AccountCreatedEvent(account.userId.value, account.phone.e164, account.createdAt.toEpochMilli()),
        serializer = AccountCreatedEvent.serializer(),
    )

    companion object {
        const val BINDING = "authEvents"
    }
}
