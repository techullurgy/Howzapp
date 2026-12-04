package com.techullurgy.howzapp.feature.profile.data.remote

internal object ProfileApiRoutes {
    /** `PATCH` with `UpdateProfileRequest` → `UserDto`. */
    const val ME_PROFILE = "/me/profile"

    /** `GET` → `PrivacySettingsDto`; `PUT` with `UpdatePrivacyRequest` → `PrivacySettingsDto`. */
    const val ME_PRIVACY = "/me/privacy"

    /** Avatar upload through `FileUploadClient`, as chat and status media. */
    const val AVATAR_SIGNING_URL = "/signing-url"
    const val AVATAR_COMMIT = "/commit"
}
