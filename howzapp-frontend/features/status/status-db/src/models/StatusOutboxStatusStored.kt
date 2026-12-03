package com.techullurgy.howzapp.feature.status.db.models

/** Posted statuses leave the outbox, so every stored entry is still waiting or failed. */
enum class StatusOutboxStatusStored {
    PENDING, FAILED
}
