package com.techullurgy.howzapp.server.auth.domain.port

/** Unpredictable values: sign-in codes and refresh tokens. */
interface SecretGenerator {
    /** A code of [length] decimal digits. */
    fun numericCode(length: Int): String

    /** A long random token, safe to put in JSON and URLs. */
    fun token(): String
}
