package com.techullurgy.howzapp.feature.chats.data.remote

/**
 * HTTP endpoints of the chat feature, relative to the HTTP client's base URL.
 * The bodies are the howzapp-common request/response DTOs named on each route.
 */
internal object ConversationApiRoutes {
    /** POST MessageHistoryRequest → MessageHistoryResponse */
    const val MESSAGE_HISTORY = "/api/v1/conversations/messages/history"

    /** POST NewMessageRequest → NewMessageResponse */
    const val SEND_MESSAGE = "/api/v1/conversations/messages"

    /** POST MessageAckRequest → empty body */
    const val MESSAGE_ACK = "/api/v1/conversations/messages/acks"

    /** PATCH EditMessageRequest → empty body: your own text messages */
    const val EDIT_MESSAGE = "/api/v1/conversations/messages"

    /** POST DeleteMessageRequest → empty body: your own messages, for everyone */
    const val DELETE_MESSAGE = "/api/v1/conversations/messages/delete"

    /** POST StarMessageRequest → empty body: for yourself only */
    const val STAR_MESSAGE = "/api/v1/conversations/messages/star"

    /** POST PollVoteRequest → empty body: replaces your votes */
    const val POLL_VOTE = "/api/v1/conversations/messages/poll-vote"

    /** POST DeleteMessageRequest → empty body: hides any message from the caller only */
    const val DELETE_MESSAGE_FOR_ME = "/api/v1/conversations/messages/delete-for-me"

    /** POST ClosePollRequest → empty body: the poll's sender stops voting */
    const val CLOSE_POLL = "/api/v1/conversations/messages/poll-close"

    /** PATCH EditPollRequest → empty body: the poll's sender changes question and options */
    const val EDIT_POLL = "/api/v1/conversations/messages/poll"

    /** POST MessageReactionRequest → empty body */
    const val MESSAGE_REACTION = "/api/v1/conversations/messages/reactions"

    /** POST (no body) → SyncHandshakeResponse */
    const val SYNC_HANDSHAKE = "/api/v1/sync/handshake"

    /** POST SyncConversationRequest → SyncConversationResponse */
    const val SYNC_CONVERSATION = "/api/v1/sync/conversation"

    /** GET → ConversationDto: the conversation's details as the caller sees them */
    fun conversation(conversationId: String) = "/api/v1/conversations/$conversationId"

    /** POST CreateGroupRequest → 201 ConversationDto (the caller is added as admin) */
    const val CREATE_GROUP = "/api/v1/conversations/group"

    /** PATCH UpdateGroupRequest → ConversationDto: name and photo (admins); same path as [conversation] */
    fun group(conversationId: String) = conversation(conversationId)

    /** POST AddParticipantRequest → empty body (admins) */
    fun participants(conversationId: String) = "/api/v1/conversations/$conversationId/participants"

    /** DELETE → empty body: an admin removes a member, or a member leaves */
    fun participant(conversationId: String, userId: String) = "${participants(conversationId)}/$userId"

    /** POST promotes, DELETE demotes → empty body (admins) */
    fun admin(conversationId: String, userId: String) = "/api/v1/conversations/$conversationId/admins/$userId"

    /** GET ?sizeBytes= → presigned upload url and the file's public url */
    const val MEDIA_SIGNING_URL = "/signing-url"

    /** POST {"publicUrl"} once the file is uploaded */
    const val MEDIA_COMMIT = "/commit"
}
