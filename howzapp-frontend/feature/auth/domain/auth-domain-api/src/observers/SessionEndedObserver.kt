package com.techullurgy.howzapp.feature.auth.domain.api.observers

/**
 * Wipes the local data whenever a session ends — by signing out or because the server rejected the refresh token —
 * so the next user never sees the previous user's chats, statuses or contacts.
 */
interface SessionEndedObserver {
    fun observe()
}
