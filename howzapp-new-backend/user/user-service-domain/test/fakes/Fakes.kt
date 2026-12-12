package com.techullurgy.howzapp.server.user.domain.fakes

import com.techullurgy.howzapp.server.platform.domain.Clock
import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.user.domain.model.Notification
import com.techullurgy.howzapp.server.user.domain.model.Presence
import com.techullurgy.howzapp.server.user.domain.model.User
import com.techullurgy.howzapp.server.user.domain.port.ContactRepository
import com.techullurgy.howzapp.server.user.domain.port.PresenceRepository
import com.techullurgy.howzapp.server.user.domain.port.UserEventPublisher
import com.techullurgy.howzapp.server.user.domain.port.UserNotifier
import com.techullurgy.howzapp.server.user.domain.port.UserRepository
import java.time.Duration
import java.time.Instant

class MutableClock(var instant: Instant = Instant.parse("2026-01-01T00:00:00Z")) : Clock {
    override fun now(): Instant = instant
    fun advance(by: Duration) {
        instant += by
    }
}

class InMemoryUsers : UserRepository {
    val byId = linkedMapOf<UserId, User>()
    override suspend fun findById(userId: UserId) = byId[userId]
    override suspend fun findByIds(userIds: Collection<UserId>) = userIds.mapNotNull(byId::get)
    override suspend fun findByPhone(phone: String) = byId.values.firstOrNull { it.phone == phone }
    override suspend fun insertIfAbsent(user: User): Boolean {
        if (user.userId in byId || findByPhone(user.phone) != null) return false
        byId[user.userId] = user
        return true
    }
    override suspend fun update(user: User) {
        byId[user.userId] = user
    }
}

class InMemoryContacts : ContactRepository {
    val pairs = linkedSetOf<Pair<UserId, UserId>>()
    override suspend fun contactsOf(owner: UserId) = pairs.filter { it.first == owner }.map { it.second }
    override suspend fun ownersOf(contact: UserId) = pairs.filter { it.second == contact }.map { it.first }
    override suspend fun ownersAmongHaving(owners: Collection<UserId>, contact: UserId) =
        owners.filter { (it to contact) in pairs }.toSet()
    override suspend fun add(owner: UserId, contact: UserId, at: Instant) = pairs.add(owner to contact)
    override suspend fun remove(owner: UserId, contact: UserId) = pairs.remove(owner to contact)
}

class InMemoryPresences : PresenceRepository {
    val byId = mutableMapOf<UserId, Presence>()
    override suspend fun findByIds(userIds: Collection<UserId>) = userIds.mapNotNull(byId::get)
    override suspend fun saveIfNewer(presence: Presence): Boolean {
        val current = byId[presence.userId]
        if (current != null && current.updatedAt.isAfter(presence.updatedAt)) return false
        byId[presence.userId] = presence
        return true
    }
}

class RecordingNotifier : UserNotifier {
    val sent = mutableListOf<Notification>()
    override suspend fun notify(notifications: List<Notification>) {
        sent += notifications
    }
    fun to(recipient: String) = sent.filter { it.recipient == UserId(recipient) }.map { it.payload }
}

class RecordingUserEvents : UserEventPublisher {
    val events = mutableListOf<String>()
    override suspend fun contactAdded(owner: UserId, contact: UserId, at: Instant) {
        events += "added $owner $contact"
    }
    override suspend fun contactRemoved(owner: UserId, contact: UserId, at: Instant) {
        events += "removed $owner $contact"
    }
}
