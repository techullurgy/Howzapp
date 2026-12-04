package com.techullurgy.howzapp.server.user.domain.model

import com.techullurgy.howzapp.server.platform.domain.UserId

/** Something to push to one user's devices. Each recipient gets their own view (privacy differs per viewer). */
data class Notification(val recipient: UserId, val payload: Payload) {
    sealed interface Payload {
        /** A user the recipient has stored changed their profile or privacy. */
        data class UserUpdated(val user: UserView) : Payload

        /** The recipient's own contact list changed. */
        data object ContactsChanged : Payload

        data class PresenceChanged(val presence: PresenceView) : Payload
    }
}
