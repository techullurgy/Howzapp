package com.techullurgy.howzapp.server.platform.domain

/**
 * Every business error a use case can raise. The kinds are fixed here (so the web layer can map them
 * exhaustively); each service extends a kind, e.g. `class MessageNotFound(id: MessageId) : DomainException.NotFound(...)`.
 *
 * [code] is a stable, machine-readable identifier (`message.not_found`) that ends up in the error body.
 * No HTTP concepts here: the mapping to status codes lives in platform-web.
 */
sealed class DomainException(message: String, val code: String) : RuntimeException(message) {
    /** The thing asked for does not exist (or the actor may not know that it exists). */
    abstract class NotFound(message: String, code: String) : DomainException(message, code)

    /** The request clashes with the current state: duplicate, concurrent modification, already done. */
    abstract class Conflict(message: String, code: String) : DomainException(message, code)

    /** The actor is known but not allowed to do this. */
    abstract class Forbidden(message: String, code: String) : DomainException(message, code)

    /** The request is well-formed but breaks a business rule (limits, expiry, invalid transitions). */
    abstract class RuleViolation(message: String, code: String) : DomainException(message, code)

    /** A value is malformed (bad id, empty text). Validation of input that passed the transport layer. */
    abstract class InvalidInput(message: String, code: String) : DomainException(message, code)

    /** The caller's proof of identity is wrong or no longer valid (wrong sign-in code, rejected refresh token). */
    abstract class Unauthenticated(message: String, code: String) : DomainException(message, code)

    /** The thing existed but has run out (an expired one-time code); asking again will not help. */
    abstract class Expired(message: String, code: String) : DomainException(message, code)

    /** The caller is doing this too often (too many attempts, resend too soon). */
    abstract class RateLimited(message: String, code: String) : DomainException(message, code)
}
