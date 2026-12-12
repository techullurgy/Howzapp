package com.techullurgy.howzapp.server.platform.security

import org.springframework.boot.context.properties.ConfigurationProperties

/**
 * `howzapp.security.*`. The token check itself is Spring's resource server
 * (`spring.security.oauth2.resourceserver.jwt.jwk-set-uri`, pointing at the auth service's JWKS).
 *
 * @property publicPaths path patterns reachable without a token (Spring path patterns, e.g. the auth service opens its sign-in routes).
 */
@ConfigurationProperties(prefix = "howzapp.security")
data class HowzappSecurityProperties(
    val publicPaths: List<String> = emptyList(),
)
