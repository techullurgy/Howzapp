package com.techullurgy.howzapp.feature.chats.db.entities

import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey

/**
 * A personal change to a sent message made on this device (star / unstar, poll vote, delete for me) that the server
 * has not confirmed yet. [key] is one per message and kind of change, so a newer change replaces an unsent older one;
 * [createdAt] tells a replaced row from the one that was sent. [optionIds] are a vote's choices, joined by newlines.
 */
@Entity(indices = [Index(value = ["createdAt"])])
data class PendingMessageActionEntity(
    @PrimaryKey val key: String,
    val conversationId: String,
    val messageId: String,
    val seqNo: Long,
    val kind: String,
    val optionIds: String,
    val createdAt: Long,
)
