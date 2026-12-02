package com.techullurgy.howzapp.feature.status.presentation.api

import com.techullurgy.howzapp.core.navigation.AppNavKey
import kotlinx.serialization.Serializable

@Serializable
sealed interface StatusRoute : AppNavKey {

    /**
     * The full-screen status viewer. Opens on [startUserId]'s statuses, or on the most recently
     * updated user when it is null.
     */
    @Serializable
    data class StatusViewerRoute(val startUserId: String? = null) : StatusRoute
}
