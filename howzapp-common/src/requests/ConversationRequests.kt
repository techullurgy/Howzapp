package com.techullurgy.howzapp.common.requests

import kotlinx.serialization.Serializable

/** `POST /api/v1/conversations/direct` → `ConversationDto`: the existing chat with [userId], or a new one. */
@Serializable
data class CreateDirectConversationRequest(val userId: String)

/** `POST /api/v1/conversations/group` → 201 `ConversationDto`. The creator is added and made admin. */
@Serializable
data class CreateGroupRequest(
    val title: String,
    val participantIds: List<String>,
    val avatarUrl: String? = null,
)

/** `PATCH /api/v1/conversations/{id}` → `ConversationDto`: rename a group or change its icon (admins; adds a system message). */
@Serializable
data class UpdateGroupRequest(
    val title: String? = null,
    val avatarUrl: String? = null,
)

/**
 * `POST /api/v1/conversations/{id}/participants` (admins). Also: `DELETE /api/v1/conversations/{id}/participants/{userId}`
 * (an admin removes a member, or a member leaves), `POST` / `DELETE /api/v1/conversations/{id}/admins/{userId}`.
 */
@Serializable
data class AddParticipantRequest(val userId: String)

/** `PATCH /api/v1/conversations/messages`: edit your own text message (`chat.message_updated` to all participants). */
@Serializable
data class EditMessageRequest(
    val conversationId: String,
    val messageId: String,
    val text: String,
)

/** `POST /api/v1/conversations/messages/delete`: delete your own message for everyone. */
@Serializable
data class DeleteMessageRequest(
    val conversationId: String,
    val messageId: String,
)

/** `POST /api/v1/conversations/messages/star`: star or unstar a message for yourself. */
@Serializable
data class StarMessageRequest(
    val conversationId: String,
    val messageId: String,
    val starred: Boolean,
)

/** `POST /api/v1/conversations/messages/poll-vote`: your choices in a poll (empty removes your vote). */
@Serializable
data class PollVoteRequest(
    val conversationId: String,
    val messageId: String,
    val optionIds: List<String>,
)

// `POST /api/v1/conversations/messages/delete-for-me` takes a DeleteMessageRequest: hides any message from the caller
// (all their devices); others still see it.

/** `POST /api/v1/conversations/messages/poll-close`: the poll's sender stops voting (votes are kept). */
@Serializable
data class ClosePollRequest(
    val conversationId: String,
    val messageId: String,
)

/**
 * `PATCH /api/v1/conversations/messages/poll`: the poll's sender changes its question and options while it is open and
 * within [com.techullurgy.howzapp.common.dto.MessageLimits.EDIT_WINDOW_MILLIS]. Options with an [PollOptionEditDto.id]
 * keep their votes, ones without are added, missing ones are removed with their votes.
 */
@Serializable
data class EditPollRequest(
    val conversationId: String,
    val messageId: String,
    val question: String,
    val options: List<PollOptionEditDto>,
)

@Serializable
data class PollOptionEditDto(
    val id: String? = null,
    val title: String,
)
