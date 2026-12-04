package com.techullurgy.howzapp.server.user.domain.usecase

import com.techullurgy.howzapp.server.platform.domain.Actor
import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.user.domain.TooManyUsersRequested
import com.techullurgy.howzapp.server.user.domain.model.Notification
import com.techullurgy.howzapp.server.user.domain.model.Presence
import com.techullurgy.howzapp.server.user.domain.model.PresenceState
import com.techullurgy.howzapp.server.user.domain.model.PresenceView
import com.techullurgy.howzapp.server.user.domain.model.User
import com.techullurgy.howzapp.server.user.domain.port.ContactRepository
import com.techullurgy.howzapp.server.user.domain.port.PresenceRepository
import com.techullurgy.howzapp.server.user.domain.port.UserNotifier
import com.techullurgy.howzapp.server.user.domain.port.UserRepository
import org.springframework.stereotype.Service
import java.time.Instant

/**
 * Online / last seen. The realtime service reports connections; presence is shown only to viewers the owner's
 * last-seen setting admits (others see [PresenceState.UNKNOWN]).
 */
@Service
class PresenceService(
    private val users: UserRepository,
    private val contacts: ContactRepository,
    private val presences: PresenceRepository,
    private val audience: AudienceResolver,
    private val notifier: UserNotifier,
) {

    suspend fun query(actor: Actor, userIds: List<UserId>): List<PresenceView> {
        val distinct = userIds.distinct()
        if (distinct.size > UserDirectory.MAX_QUERY) throw TooManyUsersRequested(UserDirectory.MAX_QUERY)
        if (distinct.isEmpty()) return emptyList()
        val found = users.findByIds(distinct).associateBy(User::userId)
        val stored = presences.findByIds(found.keys).associateBy(Presence::userId)
        val ownersKnowingViewer = contacts.ownersAmongHaving(found.keys, actor.userId)
        return distinct.mapNotNull { id ->
            found[id]?.let { user -> viewOf(user, stored[id], actor.userId, id in ownersKnowingViewer) }
        }
    }

    /** A user connected or disconnected at [at]. Out-of-order or repeated events change nothing. */
    suspend fun connectionChanged(userId: UserId, online: Boolean, at: Instant) {
        val user = users.findById(userId) ?: return
        val stored = presences.saveIfNewer(Presence(userId, online, lastSeen = if (online) null else at, updatedAt = at))
        if (stored) announce(user)
    }

    /** Pushes [user]'s current presence to everyone in their audience, as each may see it. */
    suspend fun announce(user: User) {
        val viewers = audience.audienceOf(user.userId)
        if (viewers.isEmpty()) return
        val current = presences.findByIds(listOf(user.userId)).singleOrNull()
        val contactsOfUser = contacts.contactsOf(user.userId).toSet()
        notifier.notify(
            viewers.map { viewer ->
                Notification(viewer, Notification.Payload.PresenceChanged(viewOf(user, current, viewer, viewer in contactsOfUser)))
            },
        )
    }

    private fun viewOf(user: User, presence: Presence?, viewer: UserId, viewerIsContact: Boolean): PresenceView = when {
        !user.mayViewPresence(viewer, viewerIsContact) -> PresenceView(user.userId, PresenceState.UNKNOWN)
        presence?.online == true -> PresenceView(user.userId, PresenceState.ONLINE)
        else -> PresenceView(user.userId, PresenceState.OFFLINE, presence?.lastSeen)
    }
}
