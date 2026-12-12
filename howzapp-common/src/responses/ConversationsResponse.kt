package com.techullurgy.howzapp.common.responses

import com.techullurgy.howzapp.common.dto.ConversationDto
import kotlinx.serialization.Serializable

/** `GET /api/v1/conversations`: every conversation of the requester. */
@Serializable
data class ConversationsResponse(val conversations: List<ConversationDto>)
