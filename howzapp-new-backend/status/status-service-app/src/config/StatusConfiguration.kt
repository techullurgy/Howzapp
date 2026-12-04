package com.techullurgy.howzapp.server.status.config

import com.techullurgy.howzapp.server.platform.messaging.EventPublisher
import com.techullurgy.howzapp.server.status.controller.scheduling.StatusCleanupSchedule
import com.techullurgy.howzapp.server.status.data.messaging.RealtimeStatusNotifier
import com.techullurgy.howzapp.server.status.domain.port.StatusNotifier
import com.techullurgy.howzapp.server.status.domain.usecase.StatusJanitor
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.time.Duration

/** Wires the status ports that are not plain repositories, and the expiry clean-up. */
@Configuration(proxyBeanMethods = false)
class StatusConfiguration {

    @Bean
    fun statusNotifier(events: EventPublisher): StatusNotifier = RealtimeStatusNotifier(events)

    @Bean
    fun statusCleanupSchedule(janitor: StatusJanitor) = StatusCleanupSchedule(janitor, CLEANUP_INTERVAL)

    private companion object {
        val CLEANUP_INTERVAL: Duration = Duration.ofMinutes(10)
    }
}
