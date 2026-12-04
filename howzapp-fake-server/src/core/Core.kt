package com.techullurgy.howzapp.fakeserver.core

import io.ktor.http.HttpStatusCode
import kotlinx.serialization.Serializable
import java.util.UUID

/** Current time in epoch milliseconds; replaced in tests. */
fun interface Clock {
    fun now(): Long

    companion object {
        val System = Clock { java.lang.System.currentTimeMillis() }
    }
}

object Ids {
    fun new(prefix: String): String = "$prefix-${UUID.randomUUID().toString().replace("-", "").take(16)}"
    fun token(): String = UUID.randomUUID().toString() + UUID.randomUUID().toString().replace("-", "")
}

/** Answered as `status` with an [ErrorResponse] body by the StatusPages plugin. */
class ApiException(val status: HttpStatusCode, override val message: String) : RuntimeException(message)

fun badRequest(message: String): Nothing = throw ApiException(HttpStatusCode.BadRequest, message)
fun unauthorized(message: String = "Missing or invalid access token"): Nothing =
    throw ApiException(HttpStatusCode.Unauthorized, message)
fun forbidden(message: String): Nothing = throw ApiException(HttpStatusCode.Forbidden, message)
fun notFound(message: String): Nothing = throw ApiException(HttpStatusCode.NotFound, message)
/** 422: allowed in general, but not for this message any more (too late, closed, deleted). */
fun unprocessable(message: String): Nothing = throw ApiException(HttpStatusCode.UnprocessableEntity, message)

@Serializable
data class ErrorResponse(val error: String)

const val DAY_MILLIS: Long = 24 * 60 * 60 * 1000L
const val MINUTE_MILLIS: Long = 60 * 1000L
const val HOUR_MILLIS: Long = 60 * MINUTE_MILLIS
