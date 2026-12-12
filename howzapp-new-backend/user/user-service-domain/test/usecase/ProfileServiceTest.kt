package com.techullurgy.howzapp.server.user.domain.usecase

import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.user.domain.InvalidAbout
import com.techullurgy.howzapp.server.user.domain.InvalidAvatarUrl
import com.techullurgy.howzapp.server.user.domain.InvalidDisplayName
import com.techullurgy.howzapp.server.user.domain.UserNotFound
import com.techullurgy.howzapp.server.user.domain.fakes.UserFixture
import com.techullurgy.howzapp.server.user.domain.model.Audience
import com.techullurgy.howzapp.server.user.domain.model.Notification.Payload
import com.techullurgy.howzapp.server.user.domain.model.PresenceState
import com.techullurgy.howzapp.server.user.domain.model.PrivacySettings
import com.techullurgy.howzapp.server.user.domain.model.ProfileChanges
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ProfileServiceTest {
    private val f = UserFixture()

    @Test
    fun `me creates the user from the token's phone when the account event has not arrived`() = runTest {
        val me = f.profile.me(f.actor("new"), phoneHint = "+15550009999")

        assertEquals("+15550009999", me.phone)
        assertNull(me.displayName)
        assertEquals("+15550009999", f.users.byId.getValue(UserId("new")).phone)
    }

    @Test
    fun `me without the user or a phone is not found`() = runTest {
        assertThrows<UserNotFound> { f.profile.me(f.actor("ghost"), phoneHint = null) }
    }

    @Test
    fun `updating the profile validates and changes only given fields`() = runTest {
        f.user("ann", about = "old about")

        val view = f.profile.updateProfile(f.actor("ann"), ProfileChanges(displayName = "  Annie "))

        assertEquals("Annie", view.displayName)
        assertEquals("old about", view.about)
        assertThrows<InvalidDisplayName> { f.profile.updateProfile(f.actor("ann"), ProfileChanges(displayName = " ")) }
        assertThrows<InvalidDisplayName> { f.profile.updateProfile(f.actor("ann"), ProfileChanges(displayName = "x".repeat(26))) }
        assertThrows<InvalidAbout> { f.profile.updateProfile(f.actor("ann"), ProfileChanges(about = "x".repeat(140))) }
        assertThrows<InvalidAvatarUrl> { f.profile.updateProfile(f.actor("ann"), ProfileChanges(avatarUrl = "ftp://x/y")) }
    }

    @Test
    fun `removing the avatar wins over a new one`() = runTest {
        f.user("ann")

        val view = f.profile.updateProfile(f.actor("ann"), ProfileChanges(avatarUrl = "https://cdn/new.jpg", removeAvatar = true))

        assertNull(view.avatarUrl)
    }

    @Test
    fun `a profile change reaches the audience, each with their own view`() = runTest {
        f.user("ann", privacy = PrivacySettings(about = Audience.CONTACTS))
        f.user("bob")
        f.user("cid")
        f.user("dan")
        f.contact("ann", "bob") // bob is ann's contact: sees her about
        f.contact("cid", "ann") // cid has ann stored, but is not her contact
        // dan has no relation: hears nothing

        f.profile.updateProfile(f.actor("ann"), ProfileChanges(about = "new"))

        val toBob = assertIs<Payload.UserUpdated>(f.notifier.to("bob").single())
        val toCid = assertIs<Payload.UserUpdated>(f.notifier.to("cid").single())
        assertEquals("new", toBob.user.about)
        assertNull(toCid.user.about)
        assertTrue(f.notifier.to("dan").isEmpty())
        assertTrue(f.notifier.to("ann").isEmpty())
    }

    @Test
    fun `hiding last seen refreshes the user and their presence for the audience`() = runTest {
        f.user("ann")
        f.user("bob")
        f.contact("bob", "ann")

        val settings = f.profile.updatePrivacy(f.actor("ann"), PrivacySettings(lastSeen = Audience.NOBODY))

        assertEquals(Audience.NOBODY, settings.lastSeen)
        assertEquals(settings, f.profile.privacy(f.actor("ann")))
        val payloads = f.notifier.to("bob")
        assertIs<Payload.UserUpdated>(payloads[0])
        assertEquals(PresenceState.UNKNOWN, assertIs<Payload.PresenceChanged>(payloads[1]).presence.state)
    }
}
