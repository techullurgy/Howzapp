package com.techullurgy.howzapp.feature.users.domain.api.events

import com.techullurgy.howzapp.feature.users.domain.api.models.User

sealed interface UserEvent {
    sealed interface Incoming : UserEvent {
        /** [user] changed their name, photo or about. Its [User.userExistType] is not meaningful. */
        data class UserUpdated(val user: User) : Incoming

        /** The signed-in user's contact list changed on the server. */
        data object ContactsSyncTrigger : Incoming
    }
}
