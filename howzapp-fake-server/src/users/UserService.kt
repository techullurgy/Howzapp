package com.techullurgy.howzapp.fakeserver.users

import com.techullurgy.howzapp.common.dto.PresenceDto
import com.techullurgy.howzapp.common.dto.PrivacySettingsDto
import com.techullurgy.howzapp.common.dto.UserDto
import com.techullurgy.howzapp.common.requests.UpdateProfileRequest
import com.techullurgy.howzapp.common.websocket.PresenceServerEvents
import com.techullurgy.howzapp.common.websocket.UserServerEvents
import com.techullurgy.howzapp.fakeserver.core.Clock
import com.techullurgy.howzapp.fakeserver.core.MediaUrls
import com.techullurgy.howzapp.fakeserver.core.badRequest
import com.techullurgy.howzapp.fakeserver.core.notFound
import com.techullurgy.howzapp.fakeserver.realtime.ConnectionHub
import com.techullurgy.howzapp.fakeserver.realtime.Delivery
import com.techullurgy.howzapp.fakeserver.store.FakeStore
import com.techullurgy.howzapp.fakeserver.store.StoreData
import com.techullurgy.howzapp.fakeserver.store.UserRecord

/** Users, contacts, profile, privacy and presence (the user-service of the real backend). */
class UserService(
    private val store: FakeStore,
    private val hub: ConnectionHub,
    private val clock: Clock,
) {
    fun isOnline(user: UserRecord): Boolean = user.forcedOnline || hub.isConnected(user.userId)

    fun me(userId: String, urls: MediaUrls): UserDto = store.tx { user(userId).viewFor(userId) }.public(urls)

    fun contacts(userId: String, urls: MediaUrls): List<UserDto> = store.tx {
        user(userId).contacts.mapNotNull { users[it]?.viewFor(userId) }
    }.map { it.public(urls) }

    fun query(userId: String, userIds: List<String>, urls: MediaUrls): List<UserDto> = store.tx {
        userIds.distinct().mapNotNull { users[it]?.viewFor(userId) }
    }.map { it.public(urls) }

    /** Fake-only: adds the user with [phone] or [targetId] to [userId]'s contacts. */
    fun addContact(userId: String, phone: String?, targetId: String?, urls: MediaUrls): UserDto {
        val (dto, deliveries) = store.tx {
            val target = when {
                targetId != null -> users[targetId]
                phone != null -> userByPhone(phone)
                else -> badRequest("Give a phone or a userId")
            } ?: notFound("No Howzapp user with that phone/id")
            if (target.userId == userId) badRequest("You can't add yourself")
            user(userId).contacts += target.userId
            target.viewFor(userId) to listOf(Delivery(userId, UserServerEvents.ContactsSyncTrigger))
        }
        hub.dispatch(deliveries)
        return dto.public(urls)
    }

    fun removeContact(userId: String, targetId: String) {
        val removed = store.tx { user(userId).contacts.remove(targetId) }
        if (removed) hub.send(userId, UserServerEvents.ContactsSyncTrigger)
    }

    fun updateProfile(userId: String, request: UpdateProfileRequest, urls: MediaUrls): UserDto {
        request.displayName?.let { if (it.isBlank() || it.length > 25) badRequest("Name must be 1..25 characters") }
        request.about?.let { if (it.length > 139) badRequest("About must be at most 139 characters") }
        val dto = store.tx {
            val user = user(userId)
            request.displayName?.let { user.displayName = it.trim() }
            request.about?.let { user.about = it }
            when {
                request.removeAvatar -> user.avatarUrl = null
                request.avatarUrl != null -> user.avatarUrl = MediaUrls.toStoredOrNull(request.avatarUrl)
            }
            user.viewFor(userId)
        }
        hub.dispatch(userUpdatedDeliveries(userId))
        return dto.public(urls)
    }

    /** `user.updated` with each receiver's view of [userId] (sent to everyone who has them stored). */
    fun userUpdatedDeliveries(userId: String): List<Delivery> = store.tx {
        val user = user(userId)
        audienceOf(userId).map { viewerId ->
            val view = user.viewFor(viewerId)
            Delivery(viewerId) { urls -> UserServerEvents.UserUpdated(view.public(urls)) }
        }
    }

    fun privacy(userId: String): PrivacySettingsDto = store.tx { user(userId).privacy }

    fun updatePrivacy(userId: String, settings: PrivacySettingsDto): PrivacySettingsDto {
        store.tx { user(userId).privacy = settings }
        // What others may see changed: refresh their copy and the presence they show.
        hub.dispatch(userUpdatedDeliveries(userId) + presenceDeliveries(userId))
        return settings
    }

    fun presence(requesterId: String, targetIds: List<String>): List<PresenceDto> = store.tx {
        targetIds.distinct().mapNotNull { id -> users[id]?.let { it.presenceFor(requesterId, isOnline(it)) } }
    }

    /** `presence.changed` for [userId] to everyone who has them stored and may see their presence. */
    fun presenceDeliveries(userId: String): List<Delivery> = store.tx { presenceDeliveriesIn(this, userId) }

    private fun presenceDeliveriesIn(data: StoreData, userId: String): List<Delivery> {
        val user = data.users[userId] ?: return emptyList()
        val online = isOnline(user)
        return data.audienceOf(userId)
            .filter { user.allows(user.privacy.lastSeen, it) }
            .map { viewerId ->
                val presence = user.presenceFor(viewerId, online)
                Delivery(viewerId, PresenceServerEvents.PresenceChanged(userId, presence.state, presence.lastSeen))
            }
    }

    /** A websocket connected or disconnected, or `/dev` changed [userId]'s presence: record and broadcast it. */
    fun presenceChanged(userId: String) {
        val deliveries = store.tx {
            val user = users[userId] ?: return@tx emptyList()
            if (!isOnline(user)) user.lastSeen = clock.now()
            presenceDeliveriesIn(this, userId)
        }
        hub.dispatch(deliveries)
    }

    fun setForcedOnline(userId: String, online: Boolean) {
        store.tx { user(userId).forcedOnline = online }
        presenceChanged(userId)
    }

    private fun UserDto.public(urls: MediaUrls): UserDto = copy(avatarUrl = urls.toPublicOrNull(avatarUrl))
}
