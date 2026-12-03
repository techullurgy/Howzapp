package com.techullurgy.howzapp.feature.profile.presentation.impl.common

import com.techullurgy.howzapp.feature.profile.domain.api.models.ProfileError

/** The message shown when a change was not saved. */
internal fun ProfileError.toMessage(): String = when (this) {
    ProfileError.NoConnection -> "No connection. Your change was not saved."
    ProfileError.Rejected -> "That change is not allowed. Check it and try again."
    ProfileError.UploadFailed -> "The photo could not be uploaded. Try again."
    ProfileError.Unknown -> "Something went wrong. Try again."
}
