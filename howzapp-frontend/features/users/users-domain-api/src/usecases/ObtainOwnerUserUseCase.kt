package com.techullurgy.howzapp.feature.users.domain.api.usecases

import com.techullurgy.howzapp.feature.users.domain.api.models.User

/** The signed-in user (the OWNER row), or null if this device has not stored it yet. */
interface ObtainOwnerUserUseCase {
    suspend operator fun invoke(): User?
}
