package com.techullurgy.howzapp.server.platform.messaging.events

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

/**
 * The events services exchange over Kafka: one place for producer and consumer to agree on topics, types and
 * payloads. Payloads travel inside an `EventEnvelope`; timestamps are epoch milliseconds.
 */
object Topics {
    /** Auth service: account lifecycle. */
    const val AUTH_EVENTS = "auth.events"

    /** User service: contact list changes (consumed by status for its contact projection). */
    const val USER_EVENTS = "user.events"

    /** Realtime service: users connecting and disconnecting (consumed by user for presence). */
    const val REALTIME_CONNECTIONS = "realtime.connections"

    /** Any service → realtime: a websocket event to deliver to one user. */
    const val REALTIME_OUTBOUND = "realtime.outbound"
}

object EventTypes {
    const val ACCOUNT_CREATED = "auth.account-created"
    const val CONTACT_ADDED = "user.contact-added"
    const val CONTACT_REMOVED = "user.contact-removed"
    const val USER_CONNECTION = "realtime.user-connection"
    const val DELIVERY = "realtime.delivery"
}

/** [EventTypes.ACCOUNT_CREATED], key = user id. */
@Serializable
data class AccountCreatedEvent(val userId: String, val phone: String, val createdAt: Long)

/** [EventTypes.CONTACT_ADDED] / [EventTypes.CONTACT_REMOVED], key = owner id. */
@Serializable
data class ContactChangedEvent(val ownerId: String, val contactId: String, val at: Long)

/**
 * [EventTypes.USER_CONNECTION], key = user id. Sent by realtime when a user's first connection opens ([online] true)
 * and when their last one closes ([online] false); [at] orders them.
 */
@Serializable
data class UserConnectionEvent(val userId: String, val online: Boolean, val at: Long)

/**
 * [EventTypes.DELIVERY], key = recipient. [event] is a `howzapp-common` `ServerToClient` encoded with
 * `WebSocketJson` (it carries its `type`), so realtime forwards it to the user's connections as it is.
 */
@Serializable
data class RealtimeDelivery(val recipientId: String, val event: JsonElement)
