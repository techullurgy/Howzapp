package com.techullurgy.howzapp.server.platform.web.error

import com.techullurgy.howzapp.server.platform.domain.DomainException
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.HttpStatusCode
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.bind.support.WebExchangeBindException
import org.springframework.web.server.ResponseStatusException
import org.springframework.web.server.ServerWebExchange
import org.springframework.web.server.ServerWebInputException

private val log = LoggerFactory.getLogger(ApiExceptionHandler::class.java)

/**
 * The single exception handler of every service: domain errors, validation and malformed input become an
 * [ApiProblem]; anything unexpected becomes a 500 without internals (logged once, here).
 */
@RestControllerAdvice
class ApiExceptionHandler {

    @ExceptionHandler(DomainException::class)
    fun domain(error: DomainException, exchange: ServerWebExchange): ResponseEntity<ApiProblem> =
        problem(error.httpStatus(), error.code, error.message, exchange)

    @ExceptionHandler(WebExchangeBindException::class)
    fun validation(error: WebExchangeBindException, exchange: ServerWebExchange): ResponseEntity<ApiProblem> =
        problem(
            status = HttpStatus.BAD_REQUEST,
            code = ProblemCodes.INVALID_REQUEST,
            detail = "The request has invalid fields",
            exchange = exchange,
            errors = error.fieldErrors.map { ApiProblem.FieldError(it.field, it.defaultMessage ?: "is invalid") },
        )

    /** Unreadable bodies (bad JSON, missing required fields), bad path/query values. */
    @ExceptionHandler(ServerWebInputException::class)
    fun input(error: ServerWebInputException, exchange: ServerWebExchange): ResponseEntity<ApiProblem> =
        problem(HttpStatus.BAD_REQUEST, ProblemCodes.MALFORMED_REQUEST, error.reason, exchange)

    /** Framework statuses (404 for unknown routes, 405, 415, …) keep their status. */
    @ExceptionHandler(ResponseStatusException::class)
    fun status(error: ResponseStatusException, exchange: ServerWebExchange): ResponseEntity<ApiProblem> =
        problem(error.statusCode, "http.${error.statusCode.value()}", error.reason, exchange)

    @ExceptionHandler(Exception::class)
    fun unexpected(error: Exception, exchange: ServerWebExchange): ResponseEntity<ApiProblem> {
        log.error("Unhandled error on {} {}", exchange.request.method, exchange.request.path, error)
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, ProblemCodes.INTERNAL, null, exchange)
    }

    private fun problem(
        status: HttpStatusCode,
        code: String,
        detail: String?,
        exchange: ServerWebExchange,
        errors: List<ApiProblem.FieldError> = emptyList(),
    ): ResponseEntity<ApiProblem> {
        val title = HttpStatus.resolve(status.value())?.reasonPhrase ?: "Error"
        val body = ApiProblem(
            title = title,
            status = status.value(),
            code = code,
            detail = detail,
            instance = exchange.request.path.value(),
            errors = errors,
        )
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_PROBLEM_JSON).body(body)
    }
}

internal fun DomainException.httpStatus(): HttpStatus = when (this) {
    is DomainException.NotFound -> HttpStatus.NOT_FOUND
    is DomainException.Conflict -> HttpStatus.CONFLICT
    is DomainException.Forbidden -> HttpStatus.FORBIDDEN
    is DomainException.RuleViolation -> HttpStatus.UNPROCESSABLE_CONTENT
    is DomainException.InvalidInput -> HttpStatus.BAD_REQUEST
    is DomainException.Unauthenticated -> HttpStatus.UNAUTHORIZED
    is DomainException.Expired -> HttpStatus.GONE
    is DomainException.RateLimited -> HttpStatus.TOO_MANY_REQUESTS
}
