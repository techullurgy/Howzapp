package com.techullurgy.howzapp.server.auth.domain.port

import com.techullurgy.howzapp.server.auth.domain.model.Account

/** Tells other services about new accounts (the user service creates the user record from it). */
fun interface AuthEventPublisher {
    suspend fun accountCreated(account: Account)
}
