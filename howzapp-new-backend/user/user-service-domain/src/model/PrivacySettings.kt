package com.techullurgy.howzapp.server.user.domain.model

/** Who may see each part of a user's profile. New users share everything. */
data class PrivacySettings(
    val lastSeen: Audience = Audience.EVERYONE,
    val profilePhoto: Audience = Audience.EVERYONE,
    val about: Audience = Audience.EVERYONE,
)

enum class Audience {
    EVERYONE,

    /** The people in the owner's contact list. */
    CONTACTS,
    NOBODY,
    ;

    fun admits(isOwner: Boolean, viewerIsContact: Boolean): Boolean = isOwner || when (this) {
        EVERYONE -> true
        CONTACTS -> viewerIsContact
        NOBODY -> false
    }
}
