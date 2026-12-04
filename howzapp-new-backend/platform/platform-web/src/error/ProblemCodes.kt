package com.techullurgy.howzapp.server.platform.web.error

/** Codes for errors raised outside the domain (transport, validation, unexpected). */
object ProblemCodes {
    const val INVALID_REQUEST = "request.invalid"
    const val MALFORMED_REQUEST = "request.malformed"
    const val INTERNAL = "internal"
}
