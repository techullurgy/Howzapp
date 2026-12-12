package com.techullurgy.howzapp.common.websocket

import com.techullurgy.howzapp.common.dto.UserDto
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
sealed interface UserBasedServerToClient : ServerToClient

object UserServerEvents {

    /** [user] changed their name, photo or about (sent to the users allowed to see it). */
    @Serializable
    @SerialName("user.updated")
    data class UserUpdated(val user: UserDto) : UserBasedServerToClient

    /** The requester's contact list changed; fetch it again. */
    @Serializable
    @SerialName("contacts.sync_trigger")
    data object ContactsSyncTrigger : UserBasedServerToClient
}
