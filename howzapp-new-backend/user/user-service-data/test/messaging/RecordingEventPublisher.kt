package com.techullurgy.howzapp.server.user.data.messaging

import com.techullurgy.howzapp.server.platform.messaging.EventPublisher
import com.techullurgy.howzapp.server.platform.messaging.MessagingJson
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.JsonElement

class RecordingEventPublisher : EventPublisher {
    data class Sent(val binding: String, val type: String, val key: String, val payload: JsonElement)

    val sent = mutableListOf<Sent>()

    override suspend fun <T> publish(binding: String, type: String, key: String, payload: T, serializer: KSerializer<T>) {
        sent += Sent(binding, type, key, MessagingJson.encodeToJsonElement(serializer, payload))
    }
}
