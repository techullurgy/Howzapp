package com.techullurgy.howzapp.feature.profile.domain.api.usecases

import com.techullurgy.howzapp.feature.profile.domain.api.models.SaveResult

/**
 * Saves the name and/or about text (null = unchanged; both are trimmed, blank about clears it). Server first, then
 * the users feature stores the confirmed profile. A blank name is refused without a server call.
 */
interface UpdateProfileUseCase {
    suspend operator fun invoke(displayName: String? = null, about: String? = null): SaveResult
}
