package com.techullurgy.howzapp.feature.users.data

import com.techullurgy.howzapp.common.dto.UserDto
import com.techullurgy.howzapp.common.websocket.UserServerEvents
import com.techullurgy.howzapp.feature.users.data.mappers.mergeType
import com.techullurgy.howzapp.feature.users.data.sync.toUserEventIncoming
import com.techullurgy.howzapp.feature.users.db.models.UserExistTypeStored.CONTACT
import com.techullurgy.howzapp.feature.users.db.models.UserExistTypeStored.OTHER
import com.techullurgy.howzapp.feature.users.db.models.UserExistTypeStored.OWNER
import com.techullurgy.howzapp.feature.users.domain.api.events.UserEvent
import kotlin.test.Test
import kotlin.test.assertEquals

class UserMappersTest {

    @Test
    fun `when a fetched type meets a stored one then OWNER is kept and a lookup does not downgrade a contact`() {
        assertEquals(OWNER, mergeType(new = CONTACT, existing = OWNER))
        assertEquals(OWNER, mergeType(new = OTHER, existing = OWNER))
        assertEquals(CONTACT, mergeType(new = OTHER, existing = CONTACT))
        assertEquals(CONTACT, mergeType(new = CONTACT, existing = OTHER))
        assertEquals(OTHER, mergeType(new = OTHER, existing = null))
        assertEquals(OWNER, mergeType(new = OWNER, existing = CONTACT))
    }

    @Test
    fun `when user events arrive then they map to domain events`() {
        val event = UserServerEvents.UserUpdated(UserDto("alice", "+910", "Alice", "https://img", "Hi")).toUserEventIncoming()

        val user = (event as UserEvent.Incoming.UserUpdated).user
        assertEquals("alice", user.userId.id)
        assertEquals("Alice", user.name)
        assertEquals("https://img", user.profileUrl)
        assertEquals("Hi", user.about)
        assertEquals(UserEvent.Incoming.ContactsSyncTrigger, UserServerEvents.ContactsSyncTrigger.toUserEventIncoming())
    }
}
