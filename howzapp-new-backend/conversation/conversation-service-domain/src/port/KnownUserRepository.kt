package com.techullurgy.howzapp.server.conversation.domain.port

import com.techullurgy.howzapp.server.platform.domain.UserId
import java.time.Instant

/** The users that exist (from auth's account events), so chats are only started with real users. */
interface KnownUserRepository {
    suspend fun add(userId: UserId, at: Instant)

    suspend fun existing(userIds: Collection<UserId>): Set<UserId>
}
