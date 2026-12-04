package com.techullurgy.howzapp.server.platform.domain

/** A user's id. Issued by the auth service and carried as the JWT subject; shared by every service. */
@JvmInline
value class UserId(val value: String) {
    init {
        require(value.isNotBlank()) { "UserId must not be blank" }
        require(value.length <= MAX_LENGTH) { "UserId must be at most $MAX_LENGTH characters" }
    }

    override fun toString(): String = value

    companion object {
        const val MAX_LENGTH = 64

        /** For ids from requests and messages: a malformed one is an [InvalidUserId] (a 400), not a programming error. */
        fun parse(value: String): UserId = runCatching { UserId(value) }.getOrElse { throw InvalidUserId() }
    }
}

class InvalidUserId : DomainException.InvalidInput("Malformed user id", "request.user_id_invalid")
