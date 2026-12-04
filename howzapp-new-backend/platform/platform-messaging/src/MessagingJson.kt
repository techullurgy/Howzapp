package com.techullurgy.howzapp.server.platform.messaging

import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json

/** The JSON used for events between services: tolerant of new fields so producers can evolve first. */
val MessagingJson: Json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
}

fun EventEnvelope.encode(): ByteArray = MessagingJson.encodeToString(EventEnvelope.serializer(), this).encodeToByteArray()

fun decodeEnvelope(bytes: ByteArray): EventEnvelope =
    MessagingJson.decodeFromString(EventEnvelope.serializer(), bytes.decodeToString())

fun <T> EventEnvelope.payloadAs(serializer: KSerializer<T>): T = MessagingJson.decodeFromJsonElement(serializer, payload)
