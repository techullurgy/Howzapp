package com.techullurgy.howzapp.server.platform.messaging

import kotlinx.serialization.KSerializer

/**
 * Sends events to a Spring Cloud Stream output binding. Used by `data`-layer adapters that implement a domain's
 * publisher port; never by use cases directly.
 */
interface EventPublisher {
    /**
     * @param binding the output binding name (`<binding>-out-0` style is the adapter's choice); its destination topic
     *   is configured in the service's application.yaml.
     */
    suspend fun <T> publish(binding: String, type: String, key: String, payload: T, serializer: KSerializer<T>)
}
