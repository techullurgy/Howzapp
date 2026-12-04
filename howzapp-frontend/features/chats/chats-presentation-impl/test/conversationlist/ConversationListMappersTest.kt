package com.techullurgy.howzapp.feature.chats.presentation.impl.conversationlist

import com.techullurgy.howzapp.feature.chats.domain.api.models.Conversation
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationId
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationMessageId
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationSummary
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.ImageMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.MessageContent
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.SystemEvent
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.SystemMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.TextMessage
import com.techullurgy.howzapp.feature.users.domain.api.models.User
import com.techullurgy.howzapp.feature.users.domain.api.models.UserExistType
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import com.techullurgy.howzapp.feature.users.domain.api.models.UserOnlineStatus
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class ConversationListMappersTest {

    private val utc = TimeZone.UTC
    // 2024-03-15 12:00 UTC
    private val now = Instant.parse("2024-03-15T12:00:00Z")

    private val me = "me"
    private val alice = user("alice", "Alice", profileUrl = "https://cdn/alice.png")
    private val bob = user("bob", "Bob")
    private val users = listOf(alice, bob).associateBy { it.userId.id }

    private fun user(id: String, name: String?, profileUrl: String? = null) = User(
        userId = UserId(id), profileUrl = profileUrl, userExistType = UserExistType.CONTACT,
        contact = "+91 $id", name = name, onlineStatus = UserOnlineStatus.None
    )

    private fun message(
        sender: String,
        content: MessageContent = TextMessage("hello"),
        deleted: Boolean = false,
        at: Instant = Instant.parse("2024-03-15T10:45:00Z"),
    ) = ConversationMessage(
        id = ConversationMessageId("m1"), conversationId = ConversationId("c1"), seqNo = 1,
        senderId = UserId(sender), content = content, timestamp = at, status = null, deleted = deleted
    )

    private fun direct(last: ConversationMessage?, unread: Int = 0, to: String = "alice") =
        ConversationSummary(Conversation.Direct("c1", to), last, unread)

    private fun group(last: ConversationMessage?, unread: Int = 0) = ConversationSummary(
        Conversation.Group("c1", "Weekend trip", "https://cdn/g.png", now, participants = emptyList()), last, unread
    )

    private fun ConversationSummary.ui() = toListItemUi(me, users, now, utc)

    // --- direct -----------------------------------------------------------------------------

    @Test
    fun `when direct chat then title and avatar come from the peer`() {
        val item = direct(message("alice")).ui()

        assertEquals("c1", item.conversationId)
        assertEquals("Alice", item.title)
        assertEquals("https://cdn/alice.png", item.avatarUrl)
    }

    @Test
    fun `when direct peer is unknown then the id is shown as the title`() {
        val item = direct(message("ghost"), to = "ghost").ui()

        assertEquals("ghost", item.title)
        assertNull(item.avatarUrl)
    }

    @Test
    fun `when direct peer has no name then the contact is the title`() {
        val item = direct(message("zed"), to = "zed").toListItemUi(me, mapOf("zed" to user("zed", null)), now, utc)

        assertEquals("+91 zed", item.title)
    }

    @Test
    fun `when the peer sent the last message in a direct chat then the preview has no sender`() {
        val preview = direct(message("alice", TextMessage("Are we meeting?"))).ui().preview

        assertNull(preview.sender)
        assertEquals("Are we meeting?", preview.displayText)
    }

    @Test
    fun `when I sent the last message in a direct chat then the preview starts with You`() {
        val preview = direct(message(me, TextMessage("On my way"))).ui().preview

        assertEquals("You", preview.sender)
        assertEquals("You: On my way", preview.displayText)
    }

    // --- group ------------------------------------------------------------------------------

    @Test
    fun `when group chat then title and avatar come from the group`() {
        val item = group(message("alice")).ui()

        assertEquals("Weekend trip", item.title)
        assertEquals("https://cdn/g.png", item.avatarUrl)
    }

    @Test
    fun `when a member sent the last message in a group then the preview starts with the member name`() {
        val preview = group(message("bob", TextMessage("See you"))).ui().preview

        assertEquals("Bob: See you", preview.displayText)
    }

    @Test
    fun `when I sent the last message in a group then the preview starts with You`() {
        assertEquals("You: See you", group(message(me, TextMessage("See you"))).ui().preview.displayText)
    }

    @Test
    fun `when the group sender is unknown then the preview starts with Someone`() {
        assertEquals("Someone: Hi", group(message("stranger", TextMessage("Hi"))).ui().preview.displayText)
    }

    @Test
    fun `when the last group message is a system event then there is no sender`() {
        val event = SystemMessage(SystemEvent.UserJoined(UserId("bob")))

        val preview = group(message("SYSTEM", event)).ui().preview

        assertNull(preview.sender)
    }

    // --- content / states -------------------------------------------------------------------

    @Test
    fun `when the last message is media then the preview describes it`() {
        val photo = ImageMessage(medias = emptyList(), caption = null)

        assertEquals("Photo", direct(message("alice", photo)).ui().preview.text)
    }

    @Test
    fun `when the last message was deleted then the preview says so`() {
        val preview = direct(message(me, TextMessage("secret"), deleted = true)).ui().preview

        assertEquals(ConversationPreviewUi.Kind.Deleted, preview.kind)
        assertEquals("You: This message was deleted", preview.displayText)
    }

    @Test
    fun `when the conversation has no message then the preview is empty and there is no time`() {
        val item = direct(last = null).ui()

        assertEquals(ConversationPreviewUi.Kind.Empty, item.preview.kind)
        assertEquals("No messages yet", item.preview.displayText)
        assertNull(item.timeLabel)
    }

    @Test
    fun `when the owner is not known then nothing is attributed to You`() {
        val item = direct(message(me, TextMessage("hi"))).toListItemUi(ownerId = null, users = users, now = now, timeZone = utc)

        assertNull(item.preview.sender)
    }

    @Test
    fun `when there are unread messages then the count is carried over`() {
        assertEquals(7, direct(message("alice"), unread = 7).ui().unreadCount)
    }

    @Test
    fun `required users are the direct peer and the last sender`() {
        assertEquals(setOf("alice"), direct(message("alice")).requiredUserIds())
        assertEquals(setOf("alice", "bob"), direct(message("bob")).requiredUserIds())
        assertEquals(setOf("bob"), group(message("bob")).requiredUserIds())
        assertEquals(emptySet(), group(null).requiredUserIds())
    }

    // --- time -------------------------------------------------------------------------------

    @Test
    fun `when the message is from today then the time of day is shown`() {
        assertEquals("10:45", formatListTimestamp(Instant.parse("2024-03-15T10:45:00Z"), now, utc))
        assertEquals("00:05", formatListTimestamp(Instant.parse("2024-03-15T00:05:00Z"), now, utc))
    }

    @Test
    fun `when the message is from yesterday then Yesterday is shown`() {
        assertEquals("Yesterday", formatListTimestamp(Instant.parse("2024-03-14T23:59:00Z"), now, utc))
    }

    @Test
    fun `when the message is older this year then day and month are shown`() {
        assertEquals("3 Jan", formatListTimestamp(Instant.parse("2024-01-03T09:00:00Z"), now, utc))
    }

    @Test
    fun `when the message is from another year then the year is shown too`() {
        assertEquals("14 Nov 2023", formatListTimestamp(Instant.parse("2023-11-14T09:00:00Z"), now, utc))
    }

    @Test
    fun `the time follows the given time zone`() {
        val ist = TimeZone.of("Asia/Kolkata")

        assertEquals("16:15", formatListTimestamp(Instant.parse("2024-03-15T10:45:00Z"), now, ist))
    }
}
