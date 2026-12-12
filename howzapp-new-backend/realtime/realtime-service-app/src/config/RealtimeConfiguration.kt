package com.techullurgy.howzapp.server.realtime.config

import com.techullurgy.howzapp.server.platform.domain.Clock
import com.techullurgy.howzapp.server.platform.domain.IdGenerator
import com.techullurgy.howzapp.server.platform.messaging.EventPublisher
import com.techullurgy.howzapp.server.realtime.controller.RealtimeProperties
import com.techullurgy.howzapp.server.realtime.data.local.InMemoryConnectionRegistry
import com.techullurgy.howzapp.server.realtime.data.local.LocalOnlyRelay
import com.techullurgy.howzapp.server.realtime.data.messaging.StreamConnectionEventPublisher
import com.techullurgy.howzapp.server.realtime.data.redis.RedisConnectionRegistry
import com.techullurgy.howzapp.server.realtime.data.redis.RedisInstanceRelay
import com.techullurgy.howzapp.server.realtime.domain.model.InstanceId
import com.techullurgy.howzapp.server.realtime.domain.model.LocalInstance
import com.techullurgy.howzapp.server.realtime.domain.port.ConnectionEventPublisher
import com.techullurgy.howzapp.server.realtime.domain.port.ConnectionRegistry
import com.techullurgy.howzapp.server.realtime.domain.port.InstanceRelay
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.data.redis.core.ReactiveStringRedisTemplate
import java.net.InetAddress

private const val CLUSTER = "howzapp.realtime.cluster"

/** Wires the realtime ports: Redis-backed registry and relay by default, in-memory ones with `cluster: single`. */
@Configuration(proxyBeanMethods = false)
class RealtimeConfiguration {

    /** A fresh id per start (host name for the logs + a random part), so a restart never inherits stale entries. */
    @Bean
    fun localInstance(ids: IdGenerator): LocalInstance {
        val host = runCatching { InetAddress.getLocalHost().hostName }.getOrDefault("realtime").take(HOST_PART)
        return LocalInstance(InstanceId("$host-${ids.newId().take(RANDOM_PART)}"))
    }

    @Bean
    fun connectionEventPublisher(events: EventPublisher): ConnectionEventPublisher = StreamConnectionEventPublisher(events)

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnProperty(name = [CLUSTER], havingValue = "redis", matchIfMissing = true)
    class RedisCluster {
        @Bean
        fun connectionRegistry(redis: ReactiveStringRedisTemplate, properties: RealtimeProperties): ConnectionRegistry =
            RedisConnectionRegistry(redis, properties.instanceTimeout)

        @Bean
        fun instanceRelay(redis: ReactiveStringRedisTemplate): InstanceRelay = RedisInstanceRelay(redis)
    }

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnProperty(name = [CLUSTER], havingValue = "single")
    class SingleInstance {
        @Bean
        fun connectionRegistry(clock: Clock, properties: RealtimeProperties): ConnectionRegistry =
            InMemoryConnectionRegistry(clock, properties.instanceTimeout)

        @Bean
        fun instanceRelay(): InstanceRelay = LocalOnlyRelay()
    }

    private companion object {
        const val HOST_PART = 40
        const val RANDOM_PART = 12
    }
}
