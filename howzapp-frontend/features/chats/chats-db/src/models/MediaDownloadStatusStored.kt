package com.techullurgy.howzapp.feature.chats.db.models

/** A media with no row is simply not downloaded (never started, or cancelled). */
enum class MediaDownloadStatusStored {
    QUEUED, DOWNLOADING, DOWNLOADED, FAILED
}
