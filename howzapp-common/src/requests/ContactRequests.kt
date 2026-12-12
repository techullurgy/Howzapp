package com.techullurgy.howzapp.common.requests

import kotlinx.serialization.Serializable

/**
 * `POST /contacts` → `UserDto`: adds the Howzapp user with [phone] (E.164) or [userId] to the requester's contacts
 * (give exactly one of them). `DELETE /contacts/{userId}` removes one (204, also when it was not a contact). A change
 * pushes `contacts.sync_trigger` to the requester.
 */
@Serializable
data class AddContactRequest(
    val phone: String? = null,
    val userId: String? = null,
)
