package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.topbar

import androidx.compose.runtime.Immutable
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageTimeLimits
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.PollMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.TextMessage
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.common.isStored
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.MessageUiItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.OwnerMetadata
import kotlin.time.Instant

/** What the selection top bar offers for the selected messages. */
@Immutable
internal data class SelectionActions(
    val canReply: Boolean = false,
    /** One of your own text messages or open polls, not deleted, sent less than 15 minutes ago. */
    val canEdit: Boolean = false,
    /** The edit is a poll's (opens the poll editor instead of the composer). */
    val editsPoll: Boolean = false,
    val canStar: Boolean = false,
    /** Every selected message is starred already: the star button unstars. */
    val unstars: Boolean = false,
    /** Only your own messages, none deleted, all sent less than 2 days ago: they can be deleted for everyone. */
    val canDeleteForEveryone: Boolean = false,
    /** Any sent messages (deleted ones too) can be deleted for yourself. */
    val canDeleteForMe: Boolean = false,
) {
    /** The delete button: it asks which kind of delete when both are possible. */
    val canDelete: Boolean get() = canDeleteForMe
}

/**
 * The actions for [selected] (the selected messages whose content is known) out of [selectedCount] selected, at
 * [now]. Only sent messages can be changed; unsent ones only allow replying here (their row has retry / delete).
 */
internal fun selectionActions(selected: Collection<MessageUiItem>, selectedCount: Int, now: Instant): SelectionActions {
    if (selectedCount == 0 || selected.size != selectedCount) return SelectionActions()
    val stored = selected.all { it.isStored }
    val changeable = stored && selected.all { !it.deleted }
    val single = selected.singleOrNull()
    val mine = selected.all { it.owner is OwnerMetadata.Person.You }
    val editable = single != null && changeable && mine && now - single.timestamp <= MessageTimeLimits.EDIT_WINDOW &&
        (single.content is TextMessage || (single.content as? PollMessage)?.closed == false)
    return SelectionActions(
        canReply = single != null,
        canEdit = editable,
        editsPoll = editable && single?.content is PollMessage,
        canStar = changeable,
        unstars = changeable && selected.all { it.starred },
        canDeleteForEveryone = changeable && mine && selected.all { now - it.timestamp <= MessageTimeLimits.DELETE_FOR_EVERYONE_WINDOW },
        canDeleteForMe = stored,
    )
}
