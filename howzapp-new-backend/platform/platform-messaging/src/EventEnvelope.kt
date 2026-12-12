package com.techullurgy.howzapp.server.platform.messaging

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

/**
 * What every service puts on Kafka. Payloads stay `ByteArray` on the wire (encoded with [MessagingJson]); Spring
 * Cloud Stream's own JSON conversion is not used.
 *
 * @property id unique per event, so consumers can de-duplicate redeliveries.
 * @property type `<service>.<event>`, e.g. `user.updated`; consumers switch on it.
 * @property key partition key (usually a user or conversation id) so events of one entity stay ordered.
 * @property occurredAt epoch milliseconds.
 */
@Serializable
data class EventEnvelope(
    val id: String,
    val type: String,
    val key: String,
    val occurredAt: Long,
    val payload: JsonElement,
)
