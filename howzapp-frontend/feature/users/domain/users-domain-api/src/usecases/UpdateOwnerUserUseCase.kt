package com.techullurgy.howzapp.feature.users.domain.api.usecases

import com.techullurgy.howzapp.feature.users.domain.api.models.OwnerProfile

/** Stores the signed-in user's profile as the server confirmed it (called by the profile feature after an edit). */
interface UpdateOwnerUserUseCase {
    suspend operator fun invoke(profile: OwnerProfile)
}
