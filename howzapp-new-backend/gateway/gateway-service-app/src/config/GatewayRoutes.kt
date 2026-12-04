package com.techullurgy.howzapp.server.gateway.config

import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver
import org.springframework.cloud.gateway.filter.ratelimit.RedisRateLimiter
import org.springframework.cloud.gateway.route.RouteLocator
import org.springframework.cloud.gateway.route.builder.GatewayFilterSpec
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import reactor.core.publisher.Mono

/**
 * Path → service. Paths are the ones the app calls (each feature's `*ApiRoutes.kt`); keep them in step.
 * The bearer token is checked here (platform-security) and forwarded, and every service checks it again.
 */
@Configuration(proxyBeanMethods = false)
class GatewayRoutes {

    @Bean
    fun routes(builder: RouteLocatorBuilder, properties: GatewayProperties, signInLimiter: RedisRateLimiter): RouteLocator {
        val services = properties.services
        return builder.routes()
            // Routes are matched in this order: the rate-limited sign-in code routes before the rest of auth.
            .route(AUTH_CODE) { r ->
                r.path("/auth/code/**").filters { f -> f.limitSignInCodes(properties, signInLimiter) }.uri(services.auth)
            }
            .route(AUTH) { r -> r.path("/auth/**", "/.well-known/jwks.json").uri(services.auth) }
            .route(USER) { r -> r.path("/me", "/me/**", "/contacts", "/contacts/**", "/users/**", "/presence/**").uri(services.user) }
            .route(CONVERSATION) { r -> r.path("/api/v1/conversations/**", "/api/v1/sync/**").uri(services.conversation) }
            .route(STATUS) { r -> r.path("/api/v1/status", "/api/v1/status/**").uri(services.status) }
            .route(MEDIA) { r -> r.path("/signing-url", "/commit").uri(services.media) }
            .route(REALTIME) { r -> r.path("/ws").uri(services.realtime) }
            .build()
    }

    /** Only sign-in code requests are limited here; the auth service enforces resend and attempt rules itself. */
    private fun GatewayFilterSpec.limitSignInCodes(properties: GatewayProperties, limiter: RedisRateLimiter): GatewayFilterSpec {
        if (!properties.signInRateLimit.enabled) return this
        return requestRateLimiter { config -> config.setRateLimiter(limiter).setKeyResolver(clientIp) }
    }

    /** Always registered (the gateway's rate-limiter filter factory needs one); it touches Redis only when used. */
    @Bean
    fun signInRateLimiter(properties: GatewayProperties): RedisRateLimiter =
        properties.signInRateLimit.let { RedisRateLimiter(it.replenishPerSecond, it.burst.toLong(), 1) }

    companion object {
        const val AUTH_CODE = "auth-code"
        const val AUTH = "auth"
        const val USER = "user"
        const val CONVERSATION = "conversation"
        const val STATUS = "status"
        const val MEDIA = "media"
        const val REALTIME = "realtime"

        /** The client's IP (the gateway runs behind a load balancer that sets X-Forwarded-For; see server.forward-headers-strategy). */
        private val clientIp = KeyResolver { exchange ->
            Mono.justOrEmpty(exchange.request.remoteAddress?.address?.hostAddress)
        }
    }
}
