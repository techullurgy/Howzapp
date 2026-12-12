package com.techullurgy.howzapp.server.realtime.domain.usecase

import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.realtime.domain.model.ClientSession
import com.techullurgy.howzapp.server.realtime.domain.model.CloseReason
import org.springframework.stereotype.Service
import java.util.concurrent.ConcurrentHashMap

/** The connections open on this instance, by user. Thread-safe; never suspends. */
@Service
class SessionHub {
    private val byUser = ConcurrentHashMap<UserId, Set<ClientSession>>()

    fun add(session: ClientSession) {
        byUser.compute(session.userId) { _, sessions -> sessions.orEmpty() + session }
    }

    fun remove(session: ClientSession) {
        byUser.computeIfPresent(session.userId) { _, sessions -> (sessions - session).ifEmpty { null } }
    }

    /** Queues [payload] on every connection of [userId]; a connection that can't take it is closed as too slow. */
    fun deliver(userId: UserId, payload: String): Int = sessionsOf(userId).count { session ->
        session.offer(payload).also { accepted -> if (!accepted) session.close(CloseReason.TOO_SLOW) }
    }

    fun sessionsOf(userId: UserId): Set<ClientSession> = byUser[userId].orEmpty()

    fun connectedUsers(): Set<UserId> = byUser.keys.toSet()

    fun closeAll(reason: CloseReason) {
        byUser.values.flatten().forEach { it.close(reason) }
    }
}
