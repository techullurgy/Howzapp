package com.techullurgy.howzapp.server.realtime.domain.port

import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.realtime.domain.model.ConnectionId
import com.techullurgy.howzapp.server.realtime.domain.model.InstanceId

/**
 * Cluster-wide record of which user is connected on which instance. Only connections on **live** instances (those
 * that sent a [heartbeat] recently) count; entries of a dead instance are ignored until [removeInstance] drops them.
 */
interface ConnectionRegistry {

    /** Records [connection]; true when [userId] had no other live connection (the user just came online). */
    suspend fun register(userId: UserId, connection: ConnectionId, instance: InstanceId): Boolean

    /** Forgets [connection] (opened on [instance]); true when it was the user's last live one. False when it was already gone. */
    suspend fun unregister(userId: UserId, connection: ConnectionId, instance: InstanceId): Boolean

    /** Live instances that hold a connection of [userId]. */
    suspend fun instancesOf(userId: UserId): Set<InstanceId>

    /** Marks [instance] alive for a while (it must be repeated well within that time). */
    suspend fun heartbeat(instance: InstanceId)

    /** Instances that stopped sending heartbeats; each one is handed to exactly one caller cluster-wide. */
    suspend fun claimDeadInstances(): List<InstanceId>

    /** Drops every connection of [instance] (and the instance); returns the users left with no live connection. */
    suspend fun removeInstance(instance: InstanceId): List<UserId>
}
