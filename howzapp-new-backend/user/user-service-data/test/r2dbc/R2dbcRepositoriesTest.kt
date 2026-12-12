package com.techullurgy.howzapp.server.user.data.r2dbc

import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.platform.testing.r2dbc.TestDatabase
import com.techullurgy.howzapp.server.user.domain.model.Audience
import com.techullurgy.howzapp.server.user.domain.model.Presence
import com.techullurgy.howzapp.server.user.domain.model.PrivacySettings
import com.techullurgy.howzapp.server.user.domain.model.User
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.springframework.r2dbc.core.DatabaseClient
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class R2dbcRepositoriesTest {
    private val now = Instant.parse("2026-01-01T10:00:00Z")
    private val ann = User(UserId("u1"), "+15550000001", createdAt = now)
    private val bob = User(UserId("u2"), "+15550000002", createdAt = now)
    private val cid = User(UserId("u3"), "+15550000003", createdAt = now)

    private fun withDb(block: suspend (DatabaseClient) -> Unit) = runTest { block(TestDatabase.create("db/migration/V1__user_schema.sql")) }

    private suspend fun seeded(db: DatabaseClient) = R2dbcUserRepository(db).also { users -> listOf(ann, bob, cid).forEach { users.insertIfAbsent(it) } }

    @Test
    fun `users are created once and found by id, ids and phone`() = withDb { db ->
        val users = R2dbcUserRepository(db)
        assertTrue(users.insertIfAbsent(ann))
        assertFalse(users.insertIfAbsent(ann.copy(phone = "+15550000009")), "same id")
        assertFalse(users.insertIfAbsent(bob.copy(phone = ann.phone)), "same phone")
        users.insertIfAbsent(bob)

        assertEquals(ann, users.findById(ann.userId))
        assertEquals(bob, users.findByPhone(bob.phone))
        assertNull(users.findById(UserId("nobody")))
        assertEquals(setOf(ann, bob), users.findByIds(listOf(ann.userId, bob.userId, ann.userId, UserId("nobody"))).toSet())
        assertEquals(emptyList(), users.findByIds(emptyList()))
    }

    @Test
    fun `update saves profile and privacy`() = withDb { db ->
        val users = seeded(db)
        val changed = ann.copy(
            displayName = "Ann",
            about = "Hi",
            avatarUrl = "https://cdn/a.png",
            privacy = PrivacySettings(lastSeen = Audience.NOBODY, profilePhoto = Audience.CONTACTS, about = Audience.EVERYONE),
            updatedAt = now.plusSeconds(5),
        )
        users.update(changed)
        assertEquals(changed, users.findById(ann.userId))

        val cleared = changed.copy(avatarUrl = null, about = null, updatedAt = now.plusSeconds(6))
        users.update(cleared)
        assertEquals(cleared, users.findById(ann.userId))
    }

    @Test
    fun `contacts are added once, listed both ways and removed`() = withDb { db ->
        seeded(db)
        val contacts = R2dbcContactRepository(db)
        assertTrue(contacts.add(ann.userId, bob.userId, now))
        assertFalse(contacts.add(ann.userId, bob.userId, now.plusSeconds(1)))
        contacts.add(ann.userId, cid.userId, now.plusSeconds(2))
        contacts.add(cid.userId, bob.userId, now)

        assertEquals(listOf(bob.userId, cid.userId), contacts.contactsOf(ann.userId))
        assertEquals(listOf(ann.userId, cid.userId), contacts.ownersOf(bob.userId))
        assertEquals(setOf(cid.userId), contacts.ownersAmongHaving(listOf(bob.userId, cid.userId), bob.userId))
        assertEquals(emptySet(), contacts.ownersAmongHaving(emptyList(), bob.userId))

        assertTrue(contacts.remove(ann.userId, bob.userId))
        assertFalse(contacts.remove(ann.userId, bob.userId))
        assertEquals(listOf(cid.userId), contacts.contactsOf(ann.userId))
    }

    @Test
    fun `presence keeps only the newest event`() = withDb { db ->
        seeded(db)
        val presence = R2dbcPresenceRepository(db)
        val online = Presence(ann.userId, online = true, lastSeen = null, updatedAt = now)
        val offline = Presence(ann.userId, online = false, lastSeen = now.plusSeconds(60), updatedAt = now.plusSeconds(60))

        assertTrue(presence.saveIfNewer(online))
        assertTrue(presence.saveIfNewer(offline))
        assertFalse(presence.saveIfNewer(online), "late event")
        assertFalse(presence.saveIfNewer(offline), "repeated event")

        assertEquals(listOf(offline), presence.findByIds(listOf(ann.userId, bob.userId)))
        assertEquals(emptyList(), presence.findByIds(emptyList()))
    }
}
