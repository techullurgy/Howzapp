package com.techullurgy.howzapp.server.gateway.config

import jakarta.validation.constraints.Min
import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.validation.annotation.Validated
import java.net.URI

/** `howzapp.gateway.*`: where each service lives, and the sign-in rate limit. */
@ConfigurationProperties(prefix = "howzapp.gateway")
@Validated
data class GatewayProperties(
    val services: Services = Services(),
    val signInRateLimit: RateLimit = RateLimit(),
) {
    /** Base URIs of the services (the realtime one is `ws://`). */
    data class Services(
        val auth: URI = URI.create("http://localhost:8081"),
        val user: URI = URI.create("http://localhost:8082"),
        val conversation: URI = URI.create("http://localhost:8083"),
        val status: URI = URI.create("http://localhost:8084"),
        val media: URI = URI.create("http://localhost:8085"),
        val realtime: URI = URI.create("ws://localhost:8086"),
    )

    /**
     * Requests per client IP to the sign-in code routes under `/auth/code/` (sending SMS costs money and invites abuse), on Redis so every gateway
     * instance shares the count.
     */
    data class RateLimit(
        val enabled: Boolean = true,
        @Min(1) val replenishPerSecond: Int = 1,
        @Min(1) val burst: Int = 5,
    )
}
