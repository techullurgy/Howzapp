package com.techullurgy.howzapp.server.user.config

import com.techullurgy.howzapp.server.platform.messaging.EventPublisher
import com.techullurgy.howzapp.server.user.data.messaging.RealtimeUserNotifier
import com.techullurgy.howzapp.server.user.data.messaging.StreamUserEventPublisher
import com.techullurgy.howzapp.server.user.domain.port.UserEventPublisher
import com.techullurgy.howzapp.server.user.domain.port.UserNotifier
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

/** Wires the user ports that are not plain repositories to their adapters. */
@Configuration(proxyBeanMethods = false)
class UserConfiguration {

    @Bean
    fun userEventPublisher(events: EventPublisher): UserEventPublisher = StreamUserEventPublisher(events)

    @Bean
    fun userNotifier(events: EventPublisher): UserNotifier = RealtimeUserNotifier(events)
}
