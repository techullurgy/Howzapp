package com.techullurgy.howzapp.server.user.domain.model

import com.techullurgy.howzapp.server.platform.domain.UserId
import java.time.Instant

/**
 * A Howzapp user. Created when their account is (auth's `auth.account-created`); the profile fields are empty until
 * the user sets them.
 */
data class User(
    val userId: UserId,
    val phone: String,
    val displayName: String? = null,
    val about: String? = null,
    val avatarUrl: String? = null,
    val privacy: PrivacySettings = PrivacySettings(),
    val createdAt: Instant,
    val updatedAt: Instant = createdAt,
) {
    /**
     * What [viewer] may see of this user. [viewerIsContact]: the viewer is in this user's contacts (the `CONTACTS`
     * audience). The user always sees everything of themselves.
     */
    fun viewFor(viewer: UserId, viewerIsContact: Boolean): UserView {
        val sees = { audience: Audience -> audience.admits(viewer == userId, viewerIsContact) }
        return UserView(
            userId = userId,
            phone = phone,
            displayName = displayName,
            avatarUrl = avatarUrl.takeIf { sees(privacy.profilePhoto) },
            about = about.takeIf { sees(privacy.about) },
        )
    }

    fun mayViewPresence(viewer: UserId, viewerIsContact: Boolean): Boolean =
        privacy.lastSeen.admits(viewer == userId, viewerIsContact)

    companion object {
        const val MAX_DISPLAY_NAME = 25
        const val MAX_ABOUT = 139
        const val MAX_AVATAR_URL = 2048
    }
}

/** A user as one viewer may see them (hidden parts are null). */
data class UserView(
    val userId: UserId,
    val phone: String,
    val displayName: String?,
    val avatarUrl: String?,
    val about: String?,
)
