package com.techullurgy.howzapp.server.user.domain.fakes

import com.techullurgy.howzapp.server.platform.domain.Actor
import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.user.domain.model.PrivacySettings
import com.techullurgy.howzapp.server.user.domain.model.User
import com.techullurgy.howzapp.server.user.domain.usecase.AudienceResolver
import com.techullurgy.howzapp.server.user.domain.usecase.ContactService
import com.techullurgy.howzapp.server.user.domain.usecase.PresenceService
import com.techullurgy.howzapp.server.user.domain.usecase.ProfileService
import com.techullurgy.howzapp.server.user.domain.usecase.UserDirectory
import com.techullurgy.howzapp.server.user.domain.usecase.UserProvisioning
import java.time.Instant

/** The user use cases wired to in-memory fakes. */
class UserFixture {
    val clock = MutableClock()
    val users = InMemoryUsers()
    val contacts = InMemoryContacts()
    val presences = InMemoryPresences()
    val notifier = RecordingNotifier()
    val events = RecordingUserEvents()

    private val audience = AudienceResolver(contacts)
    val provisioning = UserProvisioning(users)
    val directory = UserDirectory(users, contacts)
    val presence = PresenceService(users, contacts, presences, audience, notifier)
    val profile = ProfileService(users, contacts, provisioning, audience, presence, notifier, clock)
    val contactService = ContactService(users, contacts, directory, notifier, events, clock)

    fun user(
        id: String,
        name: String? = id.replaceFirstChar(Char::uppercase),
        about: String? = "about $id",
        avatar: String? = "https://cdn/$id.jpg",
        privacy: PrivacySettings = PrivacySettings(),
    ): User = User(UserId(id), phone = "+1555000${id.hashCode().mod(10_000).toString().padStart(4, '0')}", displayName = name,
        about = about, avatarUrl = avatar, privacy = privacy, createdAt = Instant.EPOCH).also { users.byId[it.userId] = it }

    fun contact(owner: String, contact: String) {
        contacts.pairs += UserId(owner) to UserId(contact)
    }

    fun actor(id: String) = Actor(UserId(id))
}
