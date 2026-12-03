package com.techullurgy.howzapp.feature.profile.domain.api.usecases

import com.techullurgy.howzapp.feature.profile.domain.api.models.SaveResult

/** Uploads the picked image ([fileIdentifier]) as the profile photo, then stores the confirmed profile. */
interface UpdateAvatarUseCase {
    suspend operator fun invoke(fileIdentifier: String): SaveResult
}
