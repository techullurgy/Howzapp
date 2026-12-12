package com.techullurgy.howzapp.server.conversation.config

import com.techullurgy.howzapp.server.conversation.data.messaging.RealtimeChatNotifier
import com.techullurgy.howzapp.server.conversation.domain.port.ChatNotifier
import com.techullurgy.howzapp.server.platform.messaging.EventPublisher
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

/** Wires the conversation ports that are not plain repositories to their adapters. */
@Configuration(proxyBeanMethods = false)
class ConversationConfiguration {

    @Bean
    fun chatNotifier(events: EventPublisher): ChatNotifier = RealtimeChatNotifier(events)
}
