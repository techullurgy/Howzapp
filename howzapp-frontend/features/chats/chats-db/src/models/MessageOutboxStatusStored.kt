package com.techullurgy.howzapp.feature.chats.db.models

enum class MessageOutboxStatusStored {
    PENDING, READY, FAILED, CANCELLED, COMPLETED
}