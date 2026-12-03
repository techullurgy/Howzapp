package com.techullurgy.howzapp.core.ui.permissions

import androidx.compose.runtime.Composable

/** Starts a permission request; the result arrives in the callback given to [rememberPermissionRequest]. */
fun interface PermissionRequest {
    fun launch()
}

/**
 * A permission request usable from shared composables. Already-granted permissions report
 * [PermissionStatus.Granted] without prompting.
 */
@Composable
expect fun rememberPermissionRequest(
    permission: AppPermission,
    onResult: (PermissionStatus) -> Unit
): PermissionRequest
