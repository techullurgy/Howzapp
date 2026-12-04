package com.techullurgy.howzapp.server.realtime.controller

import org.springframework.boot.context.properties.ConfigurationProperties
import java.time.Duration

/**
 * `howzapp.realtime.*`.
 *
 * @property cluster `redis`: instances share the connection registry and relay deliveries over Redis (production);
 *   `single`: one instance, everything in memory (local runs, tests).
 * @property sendQueueSize events queued per connection; a client that falls this far behind is disconnected.
 * @property pingInterval websocket ping frames keep idle connections open through proxies and load balancers.
 * @property heartbeatInterval how often this instance tells the registry it is alive.
 * @property instanceTimeout an instance without a heartbeat for this long counts as dead (several heartbeats).
 * @property sweepInterval how often to look for dead instances.
 */
@ConfigurationProperties(prefix = "howzapp.realtime")
data class RealtimeProperties(
    val cluster: Cluster = Cluster.REDIS,
    val sendQueueSize: Int = 256,
    val pingInterval: Duration = Duration.ofSeconds(25),
    val heartbeatInterval: Duration = Duration.ofSeconds(5),
    val instanceTimeout: Duration = Duration.ofSeconds(20),
    val sweepInterval: Duration = Duration.ofSeconds(10),
) {
    init {
        require(sendQueueSize > 0) { "howzapp.realtime.send-queue-size must be positive" }
        require(instanceTimeout > heartbeatInterval.multipliedBy(2)) {
            "howzapp.realtime.instance-timeout must cover at least two heartbeats"
        }
    }

    enum class Cluster { REDIS, SINGLE }
}
