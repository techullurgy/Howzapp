package com.techullurgy.howzapp.feature.status.presentation.impl.entrylist

import androidx.compose.runtime.Immutable

/** One user with active statuses in the list. */
@Immutable
internal data class StatusEntryUi(
    val userId: String,
    val name: String,
    val avatarUrl: String?,
    /** "just now", "5m ago", "3h ago": when the newest status was posted. */
    val timeText: String,
    /** One flag per status, oldest first: true = already seen (drawn grey in the ring). */
    val segmentsSeen: List<Boolean>,
) {
    val hasUnseen: Boolean get() = segmentsSeen.any { !it }
}

/** The status being posted by the signed-in user. */
@Immutable
internal data class PendingStatusUi(
    val outboxId: String,
    val kind: String,
    /** 0..100 while the media uploads, null while there is nothing to upload (or it is waiting). */
    val progressPercent: Int?,
    val failed: Boolean,
)

/** The signed-in user's own row: its statuses (null when none) and a status that is being posted. */
@Immutable
internal data class MyStatusUi(
    val avatarUrl: String? = null,
    val entry: StatusEntryUi? = null,
    val pending: PendingStatusUi? = null,
)

@Immutable
internal data class StatusEntryListUiState(
    val isLoading: Boolean = true,
    val mine: MyStatusUi = MyStatusUi(),
    /** Contacts with statuses not seen yet, most recently updated first. */
    val recent: List<StatusEntryUi> = emptyList(),
    /** Contacts whose statuses were all seen, most recently updated first. */
    val viewed: List<StatusEntryUi> = emptyList(),
)
