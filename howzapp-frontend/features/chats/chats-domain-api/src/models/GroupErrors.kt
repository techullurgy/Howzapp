package com.techullurgy.howzapp.feature.chats.domain.api.models

/** Why a group change was not made, as far as the user needs to know. */
enum class GroupError {
    /** The server could not be reached; nothing changed. */
    NoConnection,

    /** Only admins may do this (or you are no longer in the group). */
    NotAllowed,

    /** The group already has the most members it can have. */
    GroupFull,

    /** The server refused the change (e.g. a name that is too long, a user it doesn't know). */
    Rejected,

    /** The group photo could not be uploaded. */
    UploadFailed,

    Unknown,
}

/** A failed group call; the group repository fails its [Result]s with it. */
class GroupException(val error: GroupError, cause: Throwable? = null) : Exception(error.name, cause)

/** The outcome of a group change: done (and stored), or nothing changed. */
sealed interface GroupResult {
    data object Done : GroupResult
    data class Failed(val error: GroupError) : GroupResult
}

/** The outcome of creating a group: its conversation id, or nothing was created. */
sealed interface CreateGroupResult {
    data class Created(val conversationId: String) : CreateGroupResult
    data class Failed(val error: GroupError) : CreateGroupResult
}

/** Limits the server enforces; the screens keep to them before sending. */
object GroupLimits {
    const val MAX_TITLE_LENGTH = 100

    /** Members besides the creator (the server allows 256 in all). */
    const val MAX_OTHER_MEMBERS = 255
}
