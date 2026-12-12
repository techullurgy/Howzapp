package com.techullurgy.howzapp.server.realtime

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.ConfigurationPropertiesScan
import org.springframework.boot.runApplication

/** Websocket connections of the devices and delivery of server events. Scans the realtime domain, data and controller. */
@SpringBootApplication
@ConfigurationPropertiesScan
class RealtimeServiceApplication

fun main(args: Array<String>) {
    runApplication<RealtimeServiceApplication>(*args)
}
