package com.techullurgy.howzapp.common.requests

import kotlinx.serialization.Serializable

/** `POST /users/query`: users the client has seen (in a group, a chat, a status) but not stored yet. */
@Serializable
data class UserQueryRequest(
    val userIds: List<String>,
)
