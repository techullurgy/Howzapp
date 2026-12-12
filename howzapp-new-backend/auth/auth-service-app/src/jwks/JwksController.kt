package com.techullurgy.howzapp.server.auth.jwks

import com.techullurgy.howzapp.server.auth.data.jwt.SigningKeys
import org.springframework.http.MediaType
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController

/**
 * The public signing keys (RFC 7517 JWK set) that the gateway and every service use to verify access tokens.
 * Lives in the app (composition root) because it exposes the signing-key adapter directly.
 */
@RestController
class JwksController(private val keys: SigningKeys) {

    @GetMapping(PATH, produces = [MediaType.APPLICATION_JSON_VALUE])
    fun jwks(): String = keys.publicJwkSet.toString()

    companion object {
        const val PATH = "/.well-known/jwks.json"
    }
}
