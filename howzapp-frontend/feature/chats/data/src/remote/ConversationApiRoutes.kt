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

    /** POST MessageReactionRequest → empty body */
    const val MESSAGE_REACTION = "/api/v1/conversations/messages/reactions"

    /** POST (no body) → SyncHandshakeResponse */
    const val SYNC_HANDSHAKE = "/api/v1/sync/handshake"

    /** POST SyncConversationRequest → SyncConversationResponse */
    const val SYNC_CONVERSATION = "/api/v1/sync/conversation"

    /** GET ?sizeBytes= → presigned upload url and the file's public url */
    const val MEDIA_SIGNING_URL = "/signing-url"

    /** POST {"publicUrl"} once the file is uploaded */
    const val MEDIA_COMMIT = "/commit"
}
