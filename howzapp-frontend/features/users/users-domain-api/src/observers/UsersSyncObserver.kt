package com.techullurgy.howzapp.feature.users.domain.api.observers

/**
 * Keeps the users table in step with the server while signed in: the signed-in user's `OWNER` row and the contacts on
 * every connection, contacts again when the server says they changed, and pushed profile changes.
 */
interface UsersSyncObserver {
    fun observe()
}
