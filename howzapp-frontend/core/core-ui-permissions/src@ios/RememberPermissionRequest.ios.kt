package com.techullurgy.howzapp.core.ui.permissions

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState

/**
 * iOS shows its own prompt the first time the camera or microphone is used (given the usage
 * descriptions in Info.plist), so the request itself always proceeds.
 */
@Composable
actual fun rememberPermissionRequest(
    permission: AppPermission,
    onResult: (PermissionStatus) -> Unit
): PermissionRequest {
    val currentOnResult = rememberUpdatedState(onResult)
    return remember(permission) { PermissionRequest { currentOnResult.value(PermissionStatus.Granted) } }
}
