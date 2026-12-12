package com.techullurgy.howzapp.server.user.domain.model

import com.techullurgy.howzapp.server.platform.domain.UserId
import org.junit.jupiter.api.Test
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertNull

class UserViewTest {
    private val owner = User(
        UserId("o"), "+15550000001", "Owner", about = "hi", avatarUrl = "https://cdn/o.jpg",
        privacy = PrivacySettings(lastSeen = Audience.NOBODY, profilePhoto = Audience.CONTACTS, about = Audience.NOBODY),
        createdAt = Instant.EPOCH,
    )

    @Test
    fun `strangers see neither a contacts-only photo nor a hidden about`() {
        val view = owner.viewFor(UserId("x"), viewerIsContact = false)
        assertNull(view.avatarUrl)
        assertNull(view.about)
        assertEquals("Owner", view.displayName)
    }

    @Test
    fun `contacts see the contacts-only photo`() {
        assertEquals("https://cdn/o.jpg", owner.viewFor(UserId("c"), viewerIsContact = true).avatarUrl)
    }

    @Test
    fun `the owner sees everything of themselves`() {
        val view = owner.viewFor(UserId("o"), viewerIsContact = false)
        assertEquals("hi", view.about)
        assertEquals(true, owner.mayViewPresence(UserId("o"), viewerIsContact = false))
    }
}
