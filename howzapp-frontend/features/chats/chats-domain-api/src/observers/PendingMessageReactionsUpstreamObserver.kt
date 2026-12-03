package com.techullurgy.howzapp.feature.chats.domain.api.observers

/** Sends queued reaction changes to the server, in order, while connected. */
interface PendingMessageReactionsUpstreamObserver {
    fun observe()
}
