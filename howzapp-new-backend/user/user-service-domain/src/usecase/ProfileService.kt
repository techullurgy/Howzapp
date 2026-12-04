package com.techullurgy.howzapp.server.user.domain.usecase

import com.techullurgy.howzapp.server.platform.domain.Actor
import com.techullurgy.howzapp.server.platform.domain.Clock
import com.techullurgy.howzapp.server.user.domain.InvalidAbout
import com.techullurgy.howzapp.server.user.domain.InvalidAvatarUrl
import com.techullurgy.howzapp.server.user.domain.InvalidDisplayName
import com.techullurgy.howzapp.server.user.domain.UserNotFound
import com.techullurgy.howzapp.server.user.domain.model.Notification
import com.techullurgy.howzapp.server.user.domain.model.PrivacySettings
import com.techullurgy.howzapp.server.user.domain.model.ProfileChanges
import com.techullurgy.howzapp.server.user.domain.model.User
import com.techullurgy.howzapp.server.user.domain.model.UserView
import com.techullurgy.howzapp.server.user.domain.port.ContactRepository
import com.techullurgy.howzapp.server.user.domain.port.UserNotifier
import com.techullurgy.howzapp.server.user.domain.port.UserRepository
import org.springframework.stereotype.Service
import java.net.URI

/** The requester's own profile and privacy settings. Every change is pushed to the user's audience. */
@Service
class ProfileService(
    private val users: UserRepository,
    private val contacts: ContactRepository,
    private val provisioning: UserProvisioning,
    private val audience: AudienceResolver,
    private val presence: PresenceService,
    private val notifier: UserNotifier,
    private val clock: Clock,
) {

    /**
     * The requester as they see themselves. [phoneHint] (from the access token) creates the user if the account
     * event has not arrived yet, so the first request after sign-in works.
     */
    suspend fun me(actor: Actor, phoneHint: String?): UserView {
        val user = users.findById(actor.userId)
            ?: phoneHint?.let { provisioning.ensure(actor.userId, it, clock.now()) }
            ?: throw UserNotFound(actor.userId)
        return user.viewFor(actor.userId, viewerIsContact = true)
    }

    suspend fun updateProfile(actor: Actor, changes: ProfileChanges): UserView {
        val user = users.findById(actor.userId) ?: throw UserNotFound(actor.userId)
        val updated = user.copy(
            displayName = changes.displayName?.let(::validName) ?: user.displayName,
            about = changes.about?.let(::validAbout) ?: user.about,
            avatarUrl = when {
                changes.removeAvatar -> null
                changes.avatarUrl != null -> validAvatar(changes.avatarUrl)
                else -> user.avatarUrl
            },
            updatedAt = clock.now(),
        )
        users.update(updated)
        notifyUserUpdated(updated)
        return updated.viewFor(actor.userId, viewerIsContact = true)
    }

    suspend fun privacy(actor: Actor): PrivacySettings = (users.findById(actor.userId) ?: throw UserNotFound(actor.userId)).privacy

    /** Changes what others see, so their copy of the user and the presence they show are refreshed. */
    suspend fun updatePrivacy(actor: Actor, settings: PrivacySettings): PrivacySettings {
        val user = users.findById(actor.userId) ?: throw UserNotFound(actor.userId)
        val updated = user.copy(privacy = settings, updatedAt = clock.now())
        users.update(updated)
        notifyUserUpdated(updated)
        presence.announce(updated)
        return settings
    }

    private suspend fun notifyUserUpdated(user: User) {
        val viewers = audience.audienceOf(user.userId)
        if (viewers.isEmpty()) return
        val contactsOfUser = contacts.contactsOf(user.userId).toSet()
        notifier.notify(
            viewers.map { viewer ->
                Notification(viewer, Notification.Payload.UserUpdated(user.viewFor(viewer, viewer in contactsOfUser)))
            },
        )
    }

    private fun validName(name: String): String =
        name.trim().takeIf { it.length in 1..User.MAX_DISPLAY_NAME } ?: throw InvalidDisplayName()

    private fun validAbout(about: String): String = about.takeIf { it.length <= User.MAX_ABOUT } ?: throw InvalidAbout()

    private fun validAvatar(url: String): String {
        val uri = runCatching { URI(url) }.getOrNull()
        val ok = uri != null && uri.scheme in setOf("http", "https") && !uri.host.isNullOrBlank() && url.length <= User.MAX_AVATAR_URL
        return if (ok) url else throw InvalidAvatarUrl()
    }
}
