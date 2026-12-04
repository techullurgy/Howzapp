package com.techullurgy.howzapp.server.auth.domain.port

import com.techullurgy.howzapp.server.auth.domain.model.PhoneNumber

/** Delivers a sign-in code (SMS in production). */
fun interface SignInCodeSender {
    suspend fun send(phone: PhoneNumber, code: String)
}
