package com.techullurgy.howzapp.fakeserver.chats

import kotlinx.serialization.Serializable

/*
 * Fake-only contract. howzapp-common has no conversation-details or CRUD routes yet (todo-backend.md §4
 * "Conversation details for sync", "Creating conversations and groups"); these shapes are this server's proposal.
 */

/** `GET /api/v1/conversations[/{id}]`. [peerId] is set for direct chats, [title]/[avatarUrl] for groups. */
@Serializable
data class ConversationDto(
    val conversationId: String,
    val type: String,
    val peerId: String? = null,
    val title: String? = null,
    val avatarUrl: String? = null,
    val participants: List<String>,
    val admins: List<String> = emptyList(),
    val createdBy: String? = null,
    val createdAt: Long,
    val lastSeqNo: Long,
    val unreadCount: Int,
)

@Serializable
data class ConversationsResponse(val conversations: List<ConversationDto>)

/** `POST /api/v1/conversations/direct`: the existing chat with [userId], or a new one. */
@Serializable
data class CreateDirectConversationRequest(val userId: String)

/** `POST /api/v1/conversations/group`. The creator is added and made admin. */
@Serializable
data class CreateGroupRequest(
    val title: String,
    val participantIds: List<String>,
    val avatarUrl: String? = null,
)

/** `PATCH /api/v1/conversations/{id}`: rename a group or change its icon (adds a system message). */
@Serializable
data class UpdateGroupRequest(
    val title: String? = null,
    val avatarUrl: String? = null,
)

/** `POST /api/v1/conversations/{id}/participants`. */
@Serializable
data class AddParticipantRequest(val userId: String)

/** `PATCH /api/v1/conversations/messages`: edit your own text message. */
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
