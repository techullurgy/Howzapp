package com.techullurgy.howzapp.server.user.domain.usecase

import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.user.domain.fakes.UserFixture
import com.techullurgy.howzapp.server.user.domain.model.Audience
import com.techullurgy.howzapp.server.user.domain.model.Notification.Payload
import com.techullurgy.howzapp.server.user.domain.model.PresenceState
import com.techullurgy.howzapp.server.user.domain.model.PresenceView
import com.techullurgy.howzapp.server.user.domain.model.PrivacySettings
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class PresenceServiceTest {
    private val f = UserFixture()
    private val t1 = Instant.parse("2026-01-01T10:00:00Z")
    private val t2 = Instant.parse("2026-01-01T10:05:00Z")

    @Test
    fun `connecting and disconnecting are pushed to the audience`() = runTest {
        f.user("ann")
        f.user("bob")
        f.contact("bob", "ann")

        f.presence.connectionChanged(UserId("ann"), online = true, at = t1)
        f.presence.connectionChanged(UserId("ann"), online = false, at = t2)

        val seen = f.notifier.to("bob").map { assertIs<Payload.PresenceChanged>(it).presence }
        assertEquals(
            listOf(PresenceView(UserId("ann"), PresenceState.ONLINE), PresenceView(UserId("ann"), PresenceState.OFFLINE, t2)),
            seen,
        )
    }

    @Test
    fun `a late event does not undo a newer one`() = runTest {
        f.user("ann")
        f.presence.connectionChanged(UserId("ann"), online = false, at = t2)
        f.presence.connectionChanged(UserId("ann"), online = true, at = t1)

        val view = f.presence.query(f.actor("ann"), listOf(UserId("ann"))).single()
        assertEquals(PresenceState.OFFLINE, view.state)
    }

    @Test
    fun `query applies the last seen setting per viewer`() = runTest {
        f.user("ann", privacy = PrivacySettings(lastSeen = Audience.CONTACTS))
        f.user("bob")
        f.user("eve")
        f.contact("ann", "bob")
        f.presence.connectionChanged(UserId("ann"), online = false, at = t2)

        assertEquals(PresenceView(UserId("ann"), PresenceState.OFFLINE, t2), f.presence.query(f.actor("bob"), listOf(UserId("ann"))).single())
        assertEquals(PresenceView(UserId("ann"), PresenceState.UNKNOWN), f.presence.query(f.actor("eve"), listOf(UserId("ann"))).single())
    }

    @Test
    fun `users never connected are offline without a last seen, unknown ids are left out`() = runTest {
        f.user("ann")

        val views = f.presence.query(f.actor("me"), listOf(UserId("ann"), UserId("ghost")))

        assertEquals(listOf(PresenceView(UserId("ann"), PresenceState.OFFLINE)), views)
    }

    @Test
    fun `events for unknown users are ignored`() = runTest {
        f.presence.connectionChanged(UserId("ghost"), online = true, at = t1)
        assertTrue(f.notifier.sent.isEmpty())
    }
}
