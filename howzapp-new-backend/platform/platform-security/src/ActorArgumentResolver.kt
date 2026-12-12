package com.techullurgy.howzapp.server.platform.security

import com.techullurgy.howzapp.server.platform.domain.Actor
import com.techullurgy.howzapp.server.platform.domain.UserId
import org.springframework.core.MethodParameter
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException
import org.springframework.security.core.context.ReactiveSecurityContextHolder
import org.springframework.web.reactive.BindingContext
import org.springframework.web.reactive.result.method.HandlerMethodArgumentResolver
import org.springframework.web.server.ServerWebExchange
import reactor.core.publisher.Mono

/** Lets controller methods take `actor: Actor`, built from the authenticated principal (the JWT subject). */
class ActorArgumentResolver : HandlerMethodArgumentResolver {

    override fun supportsParameter(parameter: MethodParameter): Boolean = parameter.parameterType == Actor::class.java

    override fun resolveArgument(
        parameter: MethodParameter,
        bindingContext: BindingContext,
        exchange: ServerWebExchange,
    ): Mono<Any> = ReactiveSecurityContextHolder.getContext()
        .mapNotNull { it.authentication?.takeIf { auth -> auth.isAuthenticated }?.name }
        .switchIfEmpty(Mono.error(AuthenticationCredentialsNotFoundException("No authenticated user")))
        .map { Actor(UserId(it)) }
}
