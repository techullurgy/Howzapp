package com.techullurgy.howzapp.server.status.controller.scheduling

import com.techullurgy.howzapp.server.status.domain.usecase.StatusJanitor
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

private val log = LoggerFactory.getLogger(StatusCleanupSchedule::class.java)

/** Runs [StatusJanitor.sweep] every [interval] (full batches run again right away); safe on every instance. */
class StatusCleanupSchedule(private val janitor: StatusJanitor, private val interval: Duration) : SmartLifecycle {

    @Volatile
    private var scope: CoroutineScope? = null

    override fun start() {
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Default).apply {
            launch {
                while (true) {
                    val removed = try {
                        janitor.sweep(StatusJanitor.BATCH)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        log.warn("Status clean-up failed; retrying in {}", interval, e)
                        0
                    }
                    if (removed < StatusJanitor.BATCH) delay(interval.toKotlinDuration())
                }
            }
        }
    }

    override fun stop() {
        scope?.cancel()
        scope = null
    }

    override fun isRunning(): Boolean = scope != null
}
