package com.techullurgy.howzapp.server.conversation.domain.port

import com.techullurgy.howzapp.server.conversation.domain.model.ChatNotification

/** Pushes hints to users' devices (through the realtime service). */
fun interface ChatNotifier {
    suspend fun notify(notifications: List<ChatNotification>)
}
