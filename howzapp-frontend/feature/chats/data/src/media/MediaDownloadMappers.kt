package com.techullurgy.howzapp.feature.chats.data.media

import com.techullurgy.howzapp.feature.chats.domain.api.models.MediaDownloadMode
import com.techullurgy.howzapp.feature.chats.domain.api.models.MediaDownloadRecord
import com.techullurgy.howzapp.feature.chats.domain.api.models.MediaDownloadState
import com.techullurgy.howzapp.feature.chats.db.entities.MediaDownloadEntity
import com.techullurgy.howzapp.feature.chats.db.models.MediaDownloadModeStored
import com.techullurgy.howzapp.feature.chats.db.models.MediaDownloadStatusStored

internal fun MediaDownloadEntity.toRecord() = MediaDownloadRecord(
    mediaId = mediaId,
    conversationId = conversationId,
    state = status.toState(),
    progress = progress,
    relativePath = relativePath,
    failureReason = failureReason
)

internal fun MediaDownloadRecord.toEntity() = MediaDownloadEntity(
    mediaId = mediaId,
    conversationId = conversationId,
    status = state.toStored(),
    progress = progress,
    relativePath = relativePath,
    failureReason = failureReason
)

internal fun MediaDownloadStatusStored.toState() = when (this) {
    MediaDownloadStatusStored.QUEUED -> MediaDownloadState.QUEUED
    MediaDownloadStatusStored.DOWNLOADING -> MediaDownloadState.DOWNLOADING
    MediaDownloadStatusStored.DOWNLOADED -> MediaDownloadState.DOWNLOADED
    MediaDownloadStatusStored.FAILED -> MediaDownloadState.FAILED
}

internal fun MediaDownloadState.toStored() = when (this) {
    MediaDownloadState.QUEUED -> MediaDownloadStatusStored.QUEUED
    MediaDownloadState.DOWNLOADING -> MediaDownloadStatusStored.DOWNLOADING
    MediaDownloadState.DOWNLOADED -> MediaDownloadStatusStored.DOWNLOADED
    MediaDownloadState.FAILED -> MediaDownloadStatusStored.FAILED
}

internal fun MediaDownloadModeStored.toMode() = when (this) {
    MediaDownloadModeStored.AUTOMATIC -> MediaDownloadMode.AUTOMATIC
    MediaDownloadModeStored.MANUAL -> MediaDownloadMode.MANUAL
}

internal fun MediaDownloadMode.toStored() = when (this) {
    MediaDownloadMode.AUTOMATIC -> MediaDownloadModeStored.AUTOMATIC
    MediaDownloadMode.MANUAL -> MediaDownloadModeStored.MANUAL
}
