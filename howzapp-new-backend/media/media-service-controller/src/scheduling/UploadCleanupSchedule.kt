package com.techullurgy.howzapp.server.media.controller.scheduling

import com.techullurgy.howzapp.server.media.domain.usecase.UploadJanitor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.slf4j.LoggerFactory
import org.springframework.context.SmartLifecycle
import java.time.Duration
import kotlin.time.toKotlinDuration

private val log = LoggerFactory.getLogger(UploadCleanupSchedule::class.java)

/**
 * Runs [UploadJanitor.sweep] every [interval] while the application runs (full batches run again right away). Every
 * instance may run it: the clean-up is safe to run concurrently.
 */
class UploadCleanupSchedule(private val janitor: UploadJanitor, private val interval: Duration) : SmartLifecycle {

    @Volatile
    private var scope: CoroutineScope? = null

    override fun start() {
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Default).apply {
            launch {
                while (true) {
                    val removed = try {
                        janitor.sweep(BATCH)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        log.warn("Upload clean-up failed; retrying in {}", interval, e)
                        0
                    }
                    if (removed < BATCH) delay(interval.toKotlinDuration())
                }
            }
        }
    }

    override fun stop() {
        scope?.cancel()
        scope = null
    }

    override fun isRunning(): Boolean = scope != null

    private companion object {
        const val BATCH = 500
    }
}
