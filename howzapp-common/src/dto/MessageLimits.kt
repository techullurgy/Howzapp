package com.techullurgy.howzapp.common.dto

/** How long after sending a message can still be changed; the server enforces them, clients hide what's too late. */
object MessageLimits {
    /** Editing a text message or a poll: 15 minutes. */
    const val EDIT_WINDOW_MILLIS: Long = 15 * 60 * 1000L

    /** Deleting for everyone: 2 days. Deleting for yourself has no limit. */
    const val DELETE_FOR_EVERYONE_WINDOW_MILLIS: Long = 2 * 24 * 60 * 60 * 1000L
}
