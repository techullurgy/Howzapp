package com.techullurgy.howzapp.server.status

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

/** 24-hour statuses, their views and who may see them. Scans the status domain, data and controller packages. */
@SpringBootApplication
class StatusServiceApplication

fun main(args: Array<String>) {
    runApplication<StatusServiceApplication>(*args)
}
