package com.techullurgy.howzapp.common.requests

import kotlinx.serialization.Serializable

@Serializable
data class PresenceQueryRequest(
    val targetUserIds: List<String>,
)
