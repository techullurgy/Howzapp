package com.techullurgy.howzapp.server.realtime.data.redis

import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.realtime.domain.model.Delivery
import com.techullurgy.howzapp.server.realtime.domain.model.InstanceId
import com.techullurgy.howzapp.server.realtime.domain.port.InstanceRelay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.reactive.asFlow
import kotlinx.coroutines.reactive.awaitSingle
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.springframework.data.redis.core.ReactiveStringRedisTemplate

/** [InstanceRelay] over Redis pub/sub: one channel per instance ([RedisKeys.relay]). At most once, like the hints it carries. */
class RedisInstanceRelay(private val redis: ReactiveStringRedisTemplate) : InstanceRelay {

    override suspend fun send(instance: InstanceId, delivery: Delivery) {
        redis.convertAndSend(RedisKeys.relay(instance), RelayJson.encode(delivery)).awaitSingle()
    }

    override fun incoming(instance: InstanceId): Flow<Delivery> =
        redis.listenToChannel(RedisKeys.relay(instance)).asFlow().map { RelayJson.decode(it.message) }
}

/** The relay's wire format. */
internal object RelayJson {
    @Serializable
    private data class Relayed(val recipient: String, val payload: String)

    private val json = Json { ignoreUnknownKeys = true }

    fun encode(delivery: Delivery): String =
        json.encodeToString(Relayed.serializer(), Relayed(delivery.recipient.value, delivery.payload))

    fun decode(text: String): Delivery =
        json.decodeFromString(Relayed.serializer(), text).let { Delivery(UserId(it.recipient), it.payload) }
}
