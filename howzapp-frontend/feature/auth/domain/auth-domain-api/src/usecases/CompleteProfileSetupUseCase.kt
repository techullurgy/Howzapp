package com.techullurgy.howzapp.feature.auth.domain.api.usecases

/** The new user finished (or skipped) setting up their profile: the app moves on to the tabs. */
interface CompleteProfileSetupUseCase {
    suspend operator fun invoke()
}
