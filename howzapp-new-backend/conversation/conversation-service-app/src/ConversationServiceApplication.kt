package com.techullurgy.howzapp.server.conversation

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

/** Conversations, messages, receipts and catch-up sync. Scans the domain, data and controller packages of conversation. */
@SpringBootApplication
class ConversationServiceApplication

fun main(args: Array<String>) {
    runApplication<ConversationServiceApplication>(*args)
}
