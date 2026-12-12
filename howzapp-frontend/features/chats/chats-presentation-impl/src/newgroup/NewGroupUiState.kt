package com.techullurgy.howzapp.feature.chats.presentation.impl.newgroup

import androidx.compose.runtime.Immutable
import com.techullurgy.howzapp.feature.chats.presentation.impl.common.memberpicker.MemberPickerUiState

/** The two steps of creating a group: pick members, then name it (and give it a photo). */
internal enum class NewGroupStep { Members, Details }

@Immutable
internal data class NewGroupUiState(
    val step: NewGroupStep = NewGroupStep.Members,
    val picker: MemberPickerUiState = MemberPickerUiState(),
    /** "Next" is possible: at least one member is picked. */
    val canContinue: Boolean = false,
    /** The picked photo (a local file the image loader can show), uploaded when the group is created. */
    val iconFile: String? = null,
    val canCreate: Boolean = false,
    val isCreating: Boolean = false,
    val error: String? = null,
) {
    val selectedCount: Int get() = picker.selected.size
}
