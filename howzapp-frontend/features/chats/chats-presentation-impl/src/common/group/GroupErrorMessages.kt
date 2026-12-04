package com.techullurgy.howzapp.feature.chats.presentation.impl.common.group

import com.techullurgy.howzapp.feature.chats.domain.api.models.GroupError

/** What to tell the user when a group change failed. */
internal fun GroupError.toMessage(): String = when (this) {
    GroupError.NoConnection -> "No connection. Nothing was changed."
    GroupError.NotAllowed -> "Only group admins can do that."
    GroupError.GroupFull -> "The group is full."
    GroupError.Rejected -> "That change isn't possible."
    GroupError.UploadFailed -> "The photo couldn't be uploaded."
    GroupError.Unknown -> "Something went wrong. Please try again."
}
