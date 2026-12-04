package com.techullurgy.howzapp.core.ui.permissions

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState

/** Desktop has no runtime permissions. */
@Composable
actual fun rememberPermissionRequest(
    permission: AppPermission,
    onResult: (PermissionStatus) -> Unit
): PermissionRequest {
    val currentOnResult = rememberUpdatedState(onResult)
    return remember(permission) { PermissionRequest { currentOnResult.value(PermissionStatus.Granted) } }
}
