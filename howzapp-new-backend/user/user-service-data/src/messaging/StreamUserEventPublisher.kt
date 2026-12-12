package com.techullurgy.howzapp.server.user.data.messaging

import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.platform.messaging.EventPublisher
import com.techullurgy.howzapp.server.platform.messaging.events.ContactChangedEvent
import com.techullurgy.howzapp.server.platform.messaging.events.EventTypes
import com.techullurgy.howzapp.server.user.domain.port.UserEventPublisher
import java.time.Instant

/** `user.contact-added` / `user.contact-removed` on the `userEvents` binding (topic `user.events`), keyed by owner. */
class StreamUserEventPublisher(private val publisher: EventPublisher) : UserEventPublisher {

    override suspend fun contactAdded(owner: UserId, contact: UserId, at: Instant) =
        publish(EventTypes.CONTACT_ADDED, owner, contact, at)

    override suspend fun contactRemoved(owner: UserId, contact: UserId, at: Instant) =
        publish(EventTypes.CONTACT_REMOVED, owner, contact, at)

    private suspend fun publish(type: String, owner: UserId, contact: UserId, at: Instant) = publisher.publish(
        binding = BINDING,
        type = type,
        key = owner.value,
        payload = ContactChangedEvent(owner.value, contact.value, at.toEpochMilli()),
        serializer = ContactChangedEvent.serializer(),
    )

    companion object {
        const val BINDING = "userEvents"
    }
}
