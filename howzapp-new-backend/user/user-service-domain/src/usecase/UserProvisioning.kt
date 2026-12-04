package com.techullurgy.howzapp.server.user.domain.usecase

import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.user.domain.model.User
import com.techullurgy.howzapp.server.user.domain.port.UserRepository
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import java.time.Instant

private val log = LoggerFactory.getLogger(UserProvisioning::class.java)

/** Creates users for new accounts. Idempotent: the account event may arrive twice, or after the user's first request. */
@Service
class UserProvisioning(private val users: UserRepository) {

    /** Returns the user, creating it if needed. */
    suspend fun ensure(userId: UserId, phone: String, at: Instant): User {
        users.findById(userId)?.let { return it }
        if (users.insertIfAbsent(User(userId = userId, phone = phone, createdAt = at))) log.info("Created user {}", userId)
        return checkNotNull(users.findById(userId)) { "User $userId was not stored (phone already used by another user?)" }
    }
}
