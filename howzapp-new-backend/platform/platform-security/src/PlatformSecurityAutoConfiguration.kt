package com.techullurgy.howzapp.server.platform.security

import org.springframework.boot.autoconfigure.AutoConfiguration
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity
import org.springframework.security.config.web.server.ServerHttpSecurity
import org.springframework.security.config.web.server.invoke
import org.springframework.security.web.server.SecurityWebFilterChain
import org.springframework.web.reactive.config.WebFluxConfigurer
import org.springframework.web.reactive.result.method.annotation.ArgumentResolverConfigurer

/**
 * Default-deny security for a service: only health/info and [HowzappSecurityProperties.publicPaths] are open,
 * everything else needs a valid bearer JWT. Stateless (no session, no CSRF, no login forms).
 * A service that needs a different chain declares its own [SecurityWebFilterChain] bean.
 */
@AutoConfiguration
@EnableWebFluxSecurity
@EnableConfigurationProperties(HowzappSecurityProperties::class)
class PlatformSecurityAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    fun securityWebFilterChain(http: ServerHttpSecurity, properties: HowzappSecurityProperties): SecurityWebFilterChain =
        http {
            csrf { disable() }
            httpBasic { disable() }
            formLogin { disable() }
            logout { disable() }
            authorizeExchange {
                authorize("/actuator/health/**", permitAll)
                authorize("/actuator/info", permitAll)
                properties.publicPaths.forEach { authorize(it, permitAll) }
                authorize(anyExchange, authenticated)
            }
            oauth2ResourceServer { jwt { } }
        }

    @Bean
    fun actorArgumentResolverConfigurer(): WebFluxConfigurer = object : WebFluxConfigurer {
        override fun configureArgumentResolvers(configurer: ArgumentResolverConfigurer) {
            configurer.addCustomResolver(ActorArgumentResolver())
            configurer.addCustomResolver(TokenClaimArgumentResolver())
        }
    }
}
