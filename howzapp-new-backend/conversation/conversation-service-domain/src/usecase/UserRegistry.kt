package com.techullurgy.howzapp.server.conversation.domain.usecase

import com.techullurgy.howzapp.server.conversation.domain.port.KnownUserRepository
import com.techullurgy.howzapp.server.platform.domain.UserId
import org.springframework.stereotype.Service
import java.time.Instant

/** Learns about users from auth's account events (idempotent). */
@Service
class UserRegistry(private val users: KnownUserRepository) {
    suspend fun accountCreated(userId: UserId, at: Instant) = users.add(userId, at)
}
