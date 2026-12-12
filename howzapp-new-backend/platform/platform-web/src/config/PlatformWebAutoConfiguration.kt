package com.techullurgy.howzapp.server.platform.web.config

import com.techullurgy.howzapp.server.platform.domain.Clock
import com.techullurgy.howzapp.server.platform.domain.IdGenerator
import com.techullurgy.howzapp.server.platform.web.error.ApiExceptionHandler
import org.springframework.boot.autoconfigure.AutoConfiguration
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean
import org.springframework.context.annotation.Bean

/** Registers the shared exception handler and the default time/id ports in every service. */
@AutoConfiguration
class PlatformWebAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    fun apiExceptionHandler(): ApiExceptionHandler = ApiExceptionHandler()

    @Bean
    @ConditionalOnMissingBean
    fun clock(): Clock = Clock.System

    @Bean
    @ConditionalOnMissingBean
    fun idGenerator(): IdGenerator = IdGenerator.RandomUuid
}
