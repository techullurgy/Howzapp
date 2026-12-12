package com.techullurgy.howzapp.server.user.domain.model

import com.techullurgy.howzapp.server.platform.domain.UserId
import java.time.Instant

/** Whether a user is connected right now, and when they were last. [updatedAt] orders connection events. */
data class Presence(
    val userId: UserId,
    val online: Boolean,
    val lastSeen: Instant?,
    val updatedAt: Instant,
)

/** Presence as one viewer may see it: [PresenceState.UNKNOWN] when the owner hides it from them. */
data class PresenceView(
    val userId: UserId,
    val state: PresenceState,
    val lastSeen: Instant? = null,
)

enum class PresenceState { ONLINE, OFFLINE, UNKNOWN }
