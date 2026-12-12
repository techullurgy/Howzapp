package com.techullurgy.howzapp.server.realtime.data.redis

import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.realtime.domain.model.ConnectionId
import com.techullurgy.howzapp.server.realtime.domain.model.InstanceId
import com.techullurgy.howzapp.server.realtime.domain.port.ConnectionRegistry
import kotlinx.coroutines.reactive.awaitSingle
import org.springframework.data.redis.core.ReactiveStringRedisTemplate
import org.springframework.data.redis.core.script.RedisScript
import java.time.Duration

/**
 * [ConnectionRegistry] on Redis, shared by every realtime instance (layout in [RedisKeys], atomic steps in
 * [RegistryScripts]). An instance is alive for [aliveFor] after its last heartbeat.
 */
class RedisConnectionRegistry(
    private val redis: ReactiveStringRedisTemplate,
    private val aliveFor: Duration,
) : ConnectionRegistry {

    override suspend fun register(userId: UserId, connection: ConnectionId, instance: InstanceId): Boolean =
        run(
            RegistryScripts.register,
            listOf(RedisKeys.connections(userId), RedisKeys.users(instance), RedisKeys.INSTANCES),
            connection.value, instance.value, userId.value,
        ) == 1L

    override suspend fun unregister(userId: UserId, connection: ConnectionId, instance: InstanceId): Boolean =
        run(
            RegistryScripts.unregister,
            listOf(RedisKeys.connections(userId), RedisKeys.users(instance), RedisKeys.INSTANCES),
            connection.value, instance.value, userId.value,
        ) == 1L

    override suspend fun instancesOf(userId: UserId): Set<InstanceId> =
        runList(RegistryScripts.instancesOf, listOf(RedisKeys.connections(userId), RedisKeys.INSTANCES))
            .mapTo(linkedSetOf(), ::InstanceId)

    override suspend fun heartbeat(instance: InstanceId) {
        run(RegistryScripts.heartbeat, listOf(RedisKeys.INSTANCES), instance.value, aliveFor.toMillis().toString())
    }

    override suspend fun claimDeadInstances(): List<InstanceId> =
        runList(RegistryScripts.claimDead, listOf(RedisKeys.INSTANCES)).map(::InstanceId)

    override suspend fun removeInstance(instance: InstanceId): List<UserId> =
        runList(
            RegistryScripts.removeInstance,
            listOf(RedisKeys.users(instance), RedisKeys.INSTANCES),
            instance.value, RedisKeys.CONNECTIONS_PREFIX,
        ).map(::UserId)

    private suspend fun run(script: RedisScript<Long>, keys: List<String>, vararg args: String): Long =
        redis.execute(script, keys, args.toList()).awaitSingle()

    /**
     * A multi-bulk script result. Depending on the driver the reactive call emits the whole list once or each element
     * on its own; both are flattened here.
     */
    private suspend fun runList(script: RedisScript<List<String>>, keys: List<String>, vararg args: String): List<String> =
        redis.execute(script, keys, args.toList()).collectList().awaitSingle().flatMap { item: Any? ->
            when (item) {
                is List<*> -> item.map { it.toString() }
                null -> emptyList()
                else -> listOf(item.toString())
            }
        }
}
