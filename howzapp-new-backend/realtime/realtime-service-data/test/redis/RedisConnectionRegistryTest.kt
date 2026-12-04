package com.techullurgy.howzapp.server.realtime.data.redis

import com.techullurgy.howzapp.server.realtime.data.registry.ConnectionRegistryContract
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable
import org.springframework.data.redis.connection.ReactiveRedisConnection
import org.springframework.data.redis.connection.RedisStandaloneConfiguration
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory
import org.springframework.data.redis.core.ReactiveStringRedisTemplate
import java.net.URI
import java.time.Duration

/**
 * The registry contract against a real Redis. Docker isn't run locally, so this runs only where
 * `HOWZAPP_TEST_REDIS_URL` (e.g. `redis://localhost:6379/15`) points at a disposable database — CI. It flushes it.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@EnabledIfEnvironmentVariable(named = "HOWZAPP_TEST_REDIS_URL", matches = "redis://.+")
class RedisConnectionRegistryTest : ConnectionRegistryContract() {
    private val factory = URI(System.getenv("HOWZAPP_TEST_REDIS_URL")).let { uri ->
        LettuceConnectionFactory(
            RedisStandaloneConfiguration(uri.host, if (uri.port > 0) uri.port else 6379).apply {
                database = uri.path.trim('/').toIntOrNull() ?: 0
            },
        ).apply { afterPropertiesSet() }
    }
    private val redis = ReactiveStringRedisTemplate(factory)

    @BeforeEach
    fun flush() {
        val connection: ReactiveRedisConnection = factory.reactiveConnection
        connection.serverCommands().flushDb().block()
        connection.closeLater().block()
    }

    @AfterAll
    fun close() = factory.destroy()

    override fun newRegistry(aliveFor: Duration) = RedisConnectionRegistry(redis, aliveFor)
}
