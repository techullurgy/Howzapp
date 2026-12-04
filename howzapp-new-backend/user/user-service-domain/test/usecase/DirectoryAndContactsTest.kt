package com.techullurgy.howzapp.server.user.domain.usecase

import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.user.domain.CannotAddSelf
import com.techullurgy.howzapp.server.user.domain.ContactNotFound
import com.techullurgy.howzapp.server.user.domain.InvalidContactRequest
import com.techullurgy.howzapp.server.user.domain.TooManyUsersRequested
import com.techullurgy.howzapp.server.user.domain.fakes.UserFixture
import com.techullurgy.howzapp.server.user.domain.model.Audience
import com.techullurgy.howzapp.server.user.domain.model.Notification.Payload
import com.techullurgy.howzapp.server.user.domain.model.PrivacySettings
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DirectoryAndContactsTest {
    private val f = UserFixture()

    @Test
    fun `query keeps the requested order, drops unknown ids and applies privacy per owner`() = runTest {
        f.user("ann", privacy = PrivacySettings(profilePhoto = Audience.CONTACTS))
        f.user("bob", privacy = PrivacySettings(profilePhoto = Audience.CONTACTS))
        f.contact("bob", "me") // bob has me as a contact, ann does not
        f.user("me")

        val views = f.directory.query(f.actor("me"), listOf(UserId("bob"), UserId("ghost"), UserId("ann"), UserId("bob")))

        assertEquals(listOf("bob", "ann"), views.map { it.userId.value })
        assertEquals("https://cdn/bob.jpg", views[0].avatarUrl)
        assertNull(views[1].avatarUrl)
    }

    @Test
    fun `query has an upper bound`() = runTest {
        assertThrows<TooManyUsersRequested> {
            f.directory.query(f.actor("me"), (1..501).map { UserId("u$it") })
        }
    }

    @Test
    fun `contacts are listed as the requester sees them`() = runTest {
        f.user("me")
        f.user("ann")
        f.contact("me", "ann")

        assertEquals(listOf("ann"), f.directory.contacts(f.actor("me")).map { it.userId.value })
    }

    @Test
    fun `adding a contact by phone syncs the requester and tells other services once`() = runTest {
        f.user("me")
        val ann = f.user("ann")

        val added = f.contactService.add(f.actor("me"), phone = ann.phone, userId = null)
        f.contactService.add(f.actor("me"), phone = null, userId = UserId("ann"))

        assertEquals("ann", added.userId.value)
        assertEquals(listOf("added me ann"), f.events.events)
        assertEquals(listOf(Payload.ContactsChanged), f.notifier.to("me"))
    }

    @Test
    fun `adding needs exactly one known target that is not yourself`() = runTest {
        f.user("me")
        assertThrows<InvalidContactRequest> { f.contactService.add(f.actor("me"), null, null) }
        assertThrows<InvalidContactRequest> { f.contactService.add(f.actor("me"), "+1555", UserId("x")) }
        assertThrows<ContactNotFound> { f.contactService.add(f.actor("me"), "+15559999999", null) }
        assertThrows<CannotAddSelf> { f.contactService.add(f.actor("me"), null, UserId("me")) }
    }

    @Test
    fun `removing a contact syncs and announces, removing a stranger does nothing`() = runTest {
        f.user("me")
        f.user("ann")
        f.contact("me", "ann")

        f.contactService.remove(f.actor("me"), UserId("ann"))
        f.contactService.remove(f.actor("me"), UserId("ann"))

        assertEquals(listOf("removed me ann"), f.events.events)
        assertTrue(f.contacts.pairs.isEmpty())
        assertEquals(1, f.notifier.to("me").size)
    }
}
