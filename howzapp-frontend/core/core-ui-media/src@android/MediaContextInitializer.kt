import android.content.Context
import androidx.startup.Initializer

/**
 * Captures the application [Context] at app start via androidx.startup, so media players never
 * need a Context from composition (and can never be handed an Activity by mistake).
 * Registered in this module's AndroidManifest.xml.
 */
class MediaContextInitializer : Initializer<Unit> {
    override fun create(context: Context) {
        AndroidMediaContext.init(context)
    }

    override fun dependencies(): List<Class<out Initializer<*>>> = emptyList()
}

internal object AndroidMediaContext {
    private lateinit var appContext: Context

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    val applicationContext: Context
        get() {
            check(::appContext.isInitialized) {
                "AndroidMediaContext is not initialized. Is MediaContextInitializer registered " +
                    "with androidx.startup's InitializationProvider?"
            }
            return appContext
        }
}
