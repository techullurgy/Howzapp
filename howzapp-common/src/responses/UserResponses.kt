package com.techullurgy.howzapp.common.responses

import com.techullurgy.howzapp.common.dto.UserDto
import kotlinx.serialization.Serializable

/** `POST /users/query`: the users that exist and may be seen; unknown ids are left out. */
@Serializable
data class UserQueryResponse(
    val users: List<UserDto>,
)

/** `GET /contacts`: the requester's whole contact list. */
@Serializable
data class ContactsResponse(
    val contacts: List<UserDto>,
)
