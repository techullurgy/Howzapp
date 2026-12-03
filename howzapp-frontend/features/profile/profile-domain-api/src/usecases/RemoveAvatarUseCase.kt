package com.techullurgy.howzapp.feature.profile.domain.api.usecases

import com.techullurgy.howzapp.feature.profile.domain.api.models.SaveResult

/** Removes the profile photo, then stores the confirmed profile. */
interface RemoveAvatarUseCase {
    suspend operator fun invoke(): SaveResult
}
