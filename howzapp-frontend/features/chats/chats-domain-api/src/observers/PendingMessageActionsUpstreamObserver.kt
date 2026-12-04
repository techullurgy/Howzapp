package com.techullurgy.howzapp.feature.chats.domain.api.observers

/** Sends queued personal changes (stars, votes, delete for me) while connected; started by the app's sync coordinator. */
interface PendingMessageActionsUpstreamObserver {
    fun observe()
}
