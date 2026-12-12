package com.techullurgy.howzapp.server.platform.security

import org.springframework.core.MethodParameter
import org.springframework.security.core.context.ReactiveSecurityContextHolder
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken
import org.springframework.web.reactive.BindingContext
import org.springframework.web.reactive.result.method.HandlerMethodArgumentResolver
import org.springframework.web.server.ServerWebExchange
import reactor.core.publisher.Mono

/** A string claim of the caller's access token, e.g. `@TokenClaim("phone_number") phone: String?` (null when absent). */
@Target(AnnotationTarget.VALUE_PARAMETER)
@Retention(AnnotationRetention.RUNTIME)
annotation class TokenClaim(val name: String)

class TokenClaimArgumentResolver : HandlerMethodArgumentResolver {

    override fun supportsParameter(parameter: MethodParameter): Boolean =
        parameter.hasParameterAnnotation(TokenClaim::class.java) && parameter.parameterType == String::class.java

    override fun resolveArgument(
        parameter: MethodParameter,
        bindingContext: BindingContext,
        exchange: ServerWebExchange,
    ): Mono<Any> {
        val claim = checkNotNull(parameter.getParameterAnnotation(TokenClaim::class.java)).name
        return ReactiveSecurityContextHolder.getContext()
            .mapNotNull { (it.authentication as? JwtAuthenticationToken)?.token?.getClaimAsString(claim) }
    }
}
