package com.techullurgy.howzapp.server.user

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

/** Users, profiles, privacy, contacts and presence. Scans the domain, data and controller packages of user. */
@SpringBootApplication
class UserServiceApplication

fun main(args: Array<String>) {
    runApplication<UserServiceApplication>(*args)
}
