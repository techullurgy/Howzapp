package com.techullurgy.howzapp.feature.chats.presentation.impl.addmembers

import androidx.compose.runtime.Immutable
import com.techullurgy.howzapp.feature.chats.presentation.impl.common.memberpicker.MemberPickerUiState

@Immutable
internal data class AddGroupMembersUiState(
    val groupTitle: String = "",
    /** Contacts already in the group are listed but can't be picked. */
    val picker: MemberPickerUiState = MemberPickerUiState(),
    val canAdd: Boolean = false,
    val isAdding: Boolean = false,
    val error: String? = null,
)
