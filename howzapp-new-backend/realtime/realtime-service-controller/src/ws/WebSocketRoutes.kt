package com.techullurgy.howzapp.server.realtime.controller.ws

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.core.Ordered
import org.springframework.web.reactive.HandlerMapping
import org.springframework.web.reactive.handler.SimpleUrlHandlerMapping

/** Maps `/ws` to [RealtimeWebSocketHandler] (the gateway forwards the client's `/ws` here unchanged). */
@Configuration(proxyBeanMethods = false)
class WebSocketRoutes {
    @Bean
    fun webSocketMapping(handler: RealtimeWebSocketHandler): HandlerMapping =
        SimpleUrlHandlerMapping(mapOf(PATH to handler), Ordered.HIGHEST_PRECEDENCE)

    companion object {
        const val PATH = "/ws"
    }
}
