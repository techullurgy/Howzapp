package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.topbar

import com.techullurgy.howzapp.feature.chats.domain.api.models.content.ImageMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.PollMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.PollOption
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.TextMessage
import com.techullurgy.howzapp.feature.chats.presentation.impl.preview.ChatPreview
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes

class SelectionActionsTest {

    private val mine = ChatPreview.message(TextMessage("hi"), ChatPreview.you(), id = "m1")
    private val theirs = ChatPreview.message(TextMessage("yo"), ChatPreview.other(), id = "m2")
    private val sent = mine.timestamp
    private val everything = SelectionActions(canReply = true, canEdit = true, canStar = true, canDeleteForEveryone = true, canDeleteForMe = true)

    @Test
    fun `your recent text message can be replied to, edited, starred and deleted both ways`() {
        assertEquals(everything, selectionActions(listOf(mine), 1, sent + 1.minutes))
    }

    @Test
    fun `others' messages can only be deleted for you, photos can't be edited`() {
        assertEquals(SelectionActions(canReply = true, canStar = true, canDeleteForMe = true), selectionActions(listOf(theirs), 1, sent))
        val photo = ChatPreview.message(ImageMessage(listOf(ChatPreview.media()), null), ChatPreview.you(), id = "m3")
        assertEquals(everything.copy(canEdit = false), selectionActions(listOf(photo), 1, sent))
        assertEquals(SelectionActions(canStar = true, canDeleteForMe = true), selectionActions(listOf(mine, theirs), 2, sent))
    }

    @Test
    fun `editing stops after 15 minutes and deleting for everyone after 2 days`() {
        assertEquals(everything.copy(canEdit = false), selectionActions(listOf(mine), 1, sent + 16.minutes))
        assertEquals(everything.copy(canEdit = false, canDeleteForEveryone = false), selectionActions(listOf(mine), 1, sent + 3.days))
    }

    @Test
    fun `your open poll is edited in the poll editor, a closed one can't be edited`() {
        val options = listOf(PollOption("a", "A", emptyList()), PollOption("b", "B", emptyList()))
        val poll = ChatPreview.message(PollMessage("Q", options, false), ChatPreview.you(), id = "p1")
        assertEquals(everything.copy(editsPoll = true), selectionActions(listOf(poll), 1, sent))
        val closed = poll.copy(content = PollMessage("Q", options, false, closed = true))
        assertEquals(everything.copy(canEdit = false), selectionActions(listOf(closed), 1, sent))
    }

    @Test
    fun `all starred unstars, deleted ones can still be deleted for you, unsent or unknown ones offer nothing`() {
        val starred = listOf(mine.copy(starred = true), theirs.copy(starred = true))
        assertEquals(SelectionActions(canStar = true, unstars = true, canDeleteForMe = true), selectionActions(starred, 2, sent))
        assertEquals(SelectionActions(canReply = true, canDeleteForMe = true), selectionActions(listOf(mine.copy(deleted = true)), 1, sent))
        assertEquals(SelectionActions(canReply = true), selectionActions(listOf(mine.copy(id = "outbox_1")), 1, sent))
        assertEquals(SelectionActions(), selectionActions(listOf(mine), 2, sent), "one selected message isn't known")
    }
}
