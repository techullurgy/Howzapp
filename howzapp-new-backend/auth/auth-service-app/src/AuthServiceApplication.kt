package com.techullurgy.howzapp.server.auth

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.ConfigurationPropertiesScan
import org.springframework.boot.runApplication

/** Sign-in and sessions. Scans the domain (use cases), data (repositories) and controller packages of auth. */
@SpringBootApplication
@ConfigurationPropertiesScan
class AuthServiceApplication

fun main(args: Array<String>) {
    runApplication<AuthServiceApplication>(*args)
}
