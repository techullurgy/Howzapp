package com.techullurgy.howzapp.server.media

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.ConfigurationPropertiesScan
import org.springframework.boot.runApplication

/** Presigned uploads of chat media, status media and profile photos. Scans the media domain, data and controller. */
@SpringBootApplication
@ConfigurationPropertiesScan
class MediaServiceApplication

fun main(args: Array<String>) {
    runApplication<MediaServiceApplication>(*args)
}
