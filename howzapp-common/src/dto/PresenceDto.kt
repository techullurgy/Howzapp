package com.techullurgy.howzapp.common.dto

import kotlinx.serialization.Serializable

/**
 * A user's presence as the requester may see it. [lastSeen] is epoch milliseconds, set when the
 * user is offline and their privacy settings allow it.
 */
@Serializable
data class PresenceDto(
    val userId: String,
    val state: PresenceStateDto,
    val lastSeen: Long? = null,
)

@Serializable
enum class PresenceStateDto {
    ONLINE,
    OFFLINE,
    /** Hidden by the user's privacy settings. */
    UNKNOWN,
}
