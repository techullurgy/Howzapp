package com.techullurgy.howzapp.common.dto

import kotlinx.serialization.Serializable

/**
 * A conversation as the requester sees it (`GET /api/v1/conversations[/{id}]`). [peerId] is set for direct chats,
 * [title]/[avatarUrl] for groups. [lastSeqNo] is the newest message's seqNo; [unreadCount] counts others' messages the
 * requester has not read. Timestamps are epoch milliseconds.
 */
@Serializable
data class ConversationDto(
    val conversationId: String,
    val type: ConversationTypeDto,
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
enum class ConversationTypeDto { DIRECT, GROUP }
