package com.techullurgy.howzapp.core.ui.permissions

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

@Composable
actual fun rememberPermissionRequest(
    permission: AppPermission,
    onResult: (PermissionStatus) -> Unit
): PermissionRequest {
    val context = LocalContext.current
    val currentOnResult = rememberUpdatedState(onResult)
    val androidPermission = permission.androidPermission()

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        currentOnResult.value(if (granted) PermissionStatus.Granted else PermissionStatus.Denied)
    }

    return remember(context, androidPermission, launcher) {
        PermissionRequest {
            if (ContextCompat.checkSelfPermission(context, androidPermission) == PackageManager.PERMISSION_GRANTED) {
                currentOnResult.value(PermissionStatus.Granted)
            } else {
                launcher.launch(androidPermission)
            }
        }
    }
}

private fun AppPermission.androidPermission(): String = when (this) {
    AppPermission.Camera -> Manifest.permission.CAMERA
    AppPermission.RecordAudio -> Manifest.permission.RECORD_AUDIO
    AppPermission.Storage -> Manifest.permission.READ_EXTERNAL_STORAGE
}
