package com.techullurgy.howzapp.feature.profile.domain.api.models

/** Why a profile or settings change was not saved, as far as the user needs to know. */
enum class ProfileError {
    /** The server could not be reached; nothing changed. */
    NoConnection,

    /** The server refused the change (e.g. a name that is too long). */
    Rejected,

    /** The photo could not be uploaded. */
    UploadFailed,

    Unknown,
}

/** A failed profile call; the repository fails its [Result]s with it. */
class ProfileException(val error: ProfileError, cause: Throwable? = null) : Exception(error.name, cause)

/** The outcome of saving a change: the server accepted it and it is stored, or nothing changed. */
sealed interface SaveResult {
    data object Saved : SaveResult
    data class Failed(val error: ProfileError) : SaveResult
}
