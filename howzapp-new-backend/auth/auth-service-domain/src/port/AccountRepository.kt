package com.techullurgy.howzapp.server.auth.domain.port

import com.techullurgy.howzapp.server.auth.domain.model.Account
import com.techullurgy.howzapp.server.auth.domain.model.PhoneNumber
import com.techullurgy.howzapp.server.platform.domain.UserId

interface AccountRepository {
    suspend fun findByPhone(phone: PhoneNumber): Account?

    suspend fun findById(userId: UserId): Account?

    /** Stores a new account; returns the stored one, which is the existing account if the phone was taken meanwhile. */
    suspend fun create(account: Account): Account
}
