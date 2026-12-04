import androidx.compose.runtime.Composable

/**
 * Thin platform wrapper that:
 * - Carries whatever the platform needs to initialise the native engine.
 * - Generates unique cache-file paths for new recording sessions.
 *
 * Obtain via [retainRecorderPlatformContext] inside a Composable.
 */
expect class RecorderPlatformContext {
    /**
     * Returns an absolute file path in the platform cache directory for a new
     * AAC/M4A recording. The file does not exist yet; the engine creates it.
     */
    fun newCacheFilePath(): String
}

/**
 * Creates and retains a [RecorderPlatformContext] for the lifetime of the
 * current composition. Call once near the top of the screen composable and
 * pass the result to [DefaultVoiceRecorderWrapper].
 */
@Composable
expect fun retainRecorderPlatformContext(): RecorderPlatformContext
