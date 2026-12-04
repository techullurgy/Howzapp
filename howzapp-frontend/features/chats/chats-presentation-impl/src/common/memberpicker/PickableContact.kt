package com.techullurgy.howzapp.feature.chats.presentation.impl.common.memberpicker

import androidx.compose.runtime.Immutable
import com.techullurgy.howzapp.feature.users.domain.api.models.User

/** A contact in a member picker. [isAlreadyMember] rows are shown but can't be picked (adding to a group). */
@Immutable
internal data class PickableContactUi(
    val userId: String,
    val name: String,
    val phone: String,
    val avatarUrl: String?,
    val isSelected: Boolean = false,
    val isAlreadyMember: Boolean = false,
)

/** The picker rows for [contacts]: [selected] ids are ticked, [members] ids are greyed out. */
internal fun pickableContacts(
    contacts: List<User>,
    selected: Set<String>,
    members: Set<String> = emptySet(),
): List<PickableContactUi> = contacts.map { it.toPickable(selected, members) }

internal fun User.toPickable(selected: Set<String>, members: Set<String> = emptySet()) = PickableContactUi(
    userId = userId.id,
    name = displayName,
    phone = contact,
    avatarUrl = profileUrl,
    isSelected = userId.id in selected,
    isAlreadyMember = userId.id in members,
)
