package com.techullurgy.howzapp.feature.status.presentation.api

import com.techullurgy.howzapp.core.navigation.AppNavKey
import kotlinx.serialization.Serializable

@Serializable
sealed interface StatusRoute : AppNavKey {

    /** The list of status updates: own status on top, then unseen and seen updates of contacts. */
    @Serializable
    data object StatusEntryListRoute : StatusRoute

    /**
     * The full-screen status viewer. Opens on [startUserId]'s statuses, or on the most recently
     * updated user when it is null.
     */
    @Serializable
    data class StatusViewerRoute(val startUserId: String? = null) : StatusRoute
}
