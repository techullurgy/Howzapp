package com.techullurgy.howzapp.server.platform.messaging

import org.springframework.boot.autoconfigure.AutoConfiguration
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean
import org.springframework.cloud.stream.function.StreamBridge
import org.springframework.context.annotation.Bean

/** Registers the [EventPublisher] wherever Spring Cloud Stream is active. */
@AutoConfiguration(afterName = ["org.springframework.cloud.stream.function.FunctionConfiguration"])
class PlatformMessagingAutoConfiguration {

    @Bean
    @ConditionalOnBean(StreamBridge::class)
    @ConditionalOnMissingBean
    fun eventPublisher(streamBridge: StreamBridge): EventPublisher = StreamEventPublisher(streamBridge)
}
