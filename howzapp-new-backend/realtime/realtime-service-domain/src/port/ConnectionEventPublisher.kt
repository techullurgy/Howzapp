package com.techullurgy.howzapp.server.realtime.domain.port

import com.techullurgy.howzapp.server.platform.domain.UserId
import java.time.Instant

/** Tells other services (presence, receipts) that a user came online (first connection) or went offline (last one). */
fun interface ConnectionEventPublisher {
    suspend fun connectionChanged(userId: UserId, online: Boolean, at: Instant)
}
