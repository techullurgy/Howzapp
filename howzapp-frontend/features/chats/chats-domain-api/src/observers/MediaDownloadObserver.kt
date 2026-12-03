package com.techullurgy.howzapp.feature.chats.domain.api.observers

/** Keeps the stored download state in step with the platform downloader, including after a restart. */
interface MediaDownloadObserver {
    fun observe()
}
