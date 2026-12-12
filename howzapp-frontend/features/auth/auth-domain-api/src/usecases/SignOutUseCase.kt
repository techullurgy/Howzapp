package com.techullurgy.howzapp.feature.auth.domain.api.usecases

/** Signs out: revokes the session on the server (best-effort), removes it, and wipes the local data. */
interface SignOutUseCase {
    suspend operator fun invoke()
}
