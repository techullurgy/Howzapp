package com.techullurgy.howzapp.feature.chats.db.entities

import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import com.techullurgy.howzapp.feature.chats.db.models.MediaDownloadStatusStored

/**
 * Download state of one received media, keyed by the media id.
 * @property relativePath file location relative to the app's media directory (never absolute: the
 * absolute location can change); set once [status] is DOWNLOADED, and meaningful while downloading.
 * @property progress 0..1, null while the size is not known.
 */
@Entity(
    indices = [
        Index(value = ["conversationId"]),
        Index(value = ["status"]),
    ],
    foreignKeys = [
        ForeignKey(
            entity = ConversationEntity::class,
            parentColumns = ["id"],
            childColumns = ["conversationId"],
            onDelete = ForeignKey.CASCADE,
            onUpdate = ForeignKey.CASCADE
        ),
    ]
)
data class MediaDownloadEntity(
    @PrimaryKey val mediaId: String,
    val conversationId: String,
    val status: MediaDownloadStatusStored,
    val progress: Float?,
    val relativePath: String,
    val failureReason: String?,
)
