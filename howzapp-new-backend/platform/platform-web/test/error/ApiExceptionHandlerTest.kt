package com.techullurgy.howzapp.server.platform.web.error

import com.techullurgy.howzapp.server.platform.domain.DomainException
import jakarta.validation.constraints.NotBlank
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Test
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.test.web.reactive.server.WebTestClient
import org.springframework.test.web.reactive.server.expectBody
import org.springframework.validation.annotation.Validated
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ApiExceptionHandlerTest {

    private class ThingNotFound(id: String) : DomainException.NotFound("Thing $id not found", "thing.not_found")
    private class ThingLimit : DomainException.RuleViolation("Too many things", "thing.limit")
    private class BadCode : DomainException.Unauthenticated("Wrong code", "code.wrong")
    private class OldCode : DomainException.Expired("Code expired", "code.expired")
    private class Hurry : DomainException.RateLimited("Slow down", "code.too_many")

    @Serializable
    data class CreateThing(@field:NotBlank val name: String? = null)

    @RestController
    class ThingController {
        @GetMapping("/things/{id}")
        suspend fun get(@PathVariable id: String): String = throw ThingNotFound(id)

        @PostMapping("/things/limit")
        suspend fun limit(): String = throw ThingLimit()

        @PostMapping("/things")
        suspend fun create(@Validated @RequestBody body: CreateThing): String = body.name.orEmpty()

        @GetMapping("/kind/{kind}")
        suspend fun kind(@PathVariable kind: String): String = throw when (kind) {
            "unauthenticated" -> BadCode()
            "expired" -> OldCode()
            else -> Hurry()
        }

        @GetMapping("/boom")
        suspend fun boom(): String = error("secret internals")
    }

    private val client = WebTestClient.bindToController(ThingController())
        .controllerAdvice(ApiExceptionHandler())
        .build()
        // The first request starts the reactive stack; give it more than 5 s when the whole build runs in parallel.
        .mutate().responseTimeout(java.time.Duration.ofSeconds(30)).build()

    private fun WebTestClient.ResponseSpec.problem(status: HttpStatus): ApiProblem {
        val body = expectStatus().isEqualTo(status)
            .expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON)
            .expectBody<String>().returnResult().responseBody.orEmpty()
        return Json.decodeFromString(body)
    }

    @Test
    fun `not found domain error becomes 404 with its code`() {
        val problem = client.get().uri("/things/7").exchange().problem(HttpStatus.NOT_FOUND)

        assertEquals("thing.not_found", problem.code)
        assertEquals("Thing 7 not found", problem.detail)
        assertEquals("/things/7", problem.instance)
    }

    @Test
    fun `rule violation becomes 422`() {
        val problem = client.post().uri("/things/limit").exchange().problem(HttpStatus.UNPROCESSABLE_CONTENT)

        assertEquals("thing.limit", problem.code)
    }

    @Test
    fun `identity, expiry and rate errors become 401, 410 and 429`() {
        assertEquals("code.wrong", client.get().uri("/kind/unauthenticated").exchange().problem(HttpStatus.UNAUTHORIZED).code)
        assertEquals("code.expired", client.get().uri("/kind/expired").exchange().problem(HttpStatus.GONE).code)
        assertEquals("code.too_many", client.get().uri("/kind/rate").exchange().problem(HttpStatus.TOO_MANY_REQUESTS).code)
    }

    @Test
    fun `invalid field becomes 400 with field errors`() {
        val problem = client.post().uri("/things").contentType(MediaType.APPLICATION_JSON).bodyValue("""{"name":""}""")
            .exchange().problem(HttpStatus.BAD_REQUEST)

        assertEquals(ProblemCodes.INVALID_REQUEST, problem.code)
        assertEquals(listOf("name"), problem.errors.map { it.field })
    }

    @Test
    fun `malformed json becomes 400`() {
        val problem = client.post().uri("/things").contentType(MediaType.APPLICATION_JSON).bodyValue("{not json")
            .exchange().problem(HttpStatus.BAD_REQUEST)

        assertEquals(ProblemCodes.MALFORMED_REQUEST, problem.code)
    }

    @Test
    fun `unexpected error becomes 500 without internals`() {
        val problem = client.get().uri("/boom").exchange().problem(HttpStatus.INTERNAL_SERVER_ERROR)

        assertEquals(ProblemCodes.INTERNAL, problem.code)
        assertNull(problem.detail)
    }
}
