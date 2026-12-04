package com.techullurgy.howzapp.server.platform.web.error

import kotlinx.serialization.Serializable

/**
 * The error body of every service, shaped like RFC 9457 problem details and sent as `application/problem+json`.
 * Spring's Java `ProblemDetail` has no kotlinx serializer, so the project owns this type.
 *
 * @property code stable machine-readable id (`message.not_found`, `request.invalid`); clients branch on this.
 * @property errors per-field validation errors, only for `request.invalid`.
 */
@Serializable
data class ApiProblem(
    val title: String,
    val status: Int,
    val code: String,
    val detail: String? = null,
    val instance: String? = null,
    val errors: List<FieldError> = emptyList(),
) {
    @Serializable
    data class FieldError(val field: String, val message: String)
}
