package com.techullurgy.howzapp.common.responses

import com.techullurgy.howzapp.common.dto.PresenceDto
import kotlinx.serialization.Serializable

@Serializable
data class PresenceQueryResponse(
    val presences: List<PresenceDto>,
)
