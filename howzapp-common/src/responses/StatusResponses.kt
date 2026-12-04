package com.techullurgy.howzapp.common.responses

import com.techullurgy.howzapp.common.dto.StatusDto
import com.techullurgy.howzapp.common.dto.StatusViewerDto
import kotlinx.serialization.Serializable

@Serializable
data class NewStatusResponse(
    val status: StatusDto,
)

@Serializable
data class StatusFeedResponse(
    val statuses: List<StatusDto>,
)

@Serializable
data class StatusViewersResponse(
    val statusId: String,
    val viewers: List<StatusViewerDto>,
)
