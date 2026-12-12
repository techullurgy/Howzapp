package com.techullurgy.howzapp.feature.chats.domain.api.models

/** Why a change to a sent message (edit, delete, star, vote) was not made, as far as the user needs to know. */
enum class MessageActionError {
    /** The server could not be reached; nothing changed. */
    NoConnection,

    /** Not yours to change, or no longer possible (already deleted, not a text message, not a poll). */
    NotAllowed,

    /** The server refused it (e.g. an empty edit, an option that doesn't exist). */
    Rejected,

    Unknown,
}

/** A failed message action; the message actions repository fails its [Result]s with it. */
class MessageActionException(val error: MessageActionError, cause: Throwable? = null) : Exception(error.name, cause)

/** The outcome of a change to a sent message: done (and the stored copy refreshed), or nothing changed. */
sealed interface MessageActionResult {
    data object Done : MessageActionResult
    data class Failed(val error: MessageActionError) : MessageActionResult
}

/** Which message an action is about; [seqNo] lets the stored copy be fetched again afterwards. */
data class MessageRef(val conversationId: String, val messageId: String, val seqNo: Long)

/** Poll limits the server enforces; the poll composer keeps to them. */
object PollLimits {
    const val MIN_OPTIONS = 2
    const val MAX_OPTIONS = 12
    const val MAX_QUESTION_LENGTH = 255
    const val MAX_OPTION_LENGTH = 100
}

/** How long after sending a message can be changed; the server enforces the same limits. */
object MessageTimeLimits {
    /** Editing a text message or a poll. */
    val EDIT_WINDOW: kotlin.time.Duration = kotlin.time.Duration.parse("15m")

    /** Deleting for everyone (deleting for yourself always works). */
    val DELETE_FOR_EVERYONE_WINDOW: kotlin.time.Duration = kotlin.time.Duration.parse("2d")
}

/** One option of an edited poll: an existing [id] keeps its votes, null adds a new option. */
data class PollOptionEdit(val id: String?, val title: String)

/** A personal change queued on this device until the server confirmed it (so it survives being offline). */
enum class PendingMessageActionKind { Star, Unstar, Vote, Hide }

data class PendingMessageAction(
    val message: MessageRef,
    val kind: PendingMessageActionKind,
    /** A vote's choices (empty removes the vote). */
    val optionIds: List<String> = emptyList(),
    val createdAt: kotlin.time.Instant,
) {
    /** One unsent change per message and kind: a newer star replaces an older unstar, a newer vote an older one. */
    val key: String
        get() = "${message.messageId}|" + when (kind) {
            PendingMessageActionKind.Star, PendingMessageActionKind.Unstar -> "star"
            PendingMessageActionKind.Vote -> "vote"
            PendingMessageActionKind.Hide -> "hide"
        }
}
