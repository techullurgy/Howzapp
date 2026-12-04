package com.techullurgy.howzapp.server.user.domain.port

import com.techullurgy.howzapp.server.user.domain.model.Notification

/** Pushes notifications to users' devices (through the realtime service). */
fun interface UserNotifier {
    suspend fun notify(notifications: List<Notification>)
}
