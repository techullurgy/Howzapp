package com.techullurgy.howzapp.server.realtime.controller.lifecycle

import com.techullurgy.howzapp.server.realtime.controller.RealtimeProperties
import com.techullurgy.howzapp.server.realtime.domain.usecase.DeliveryRouter
import com.techullurgy.howzapp.server.realtime.domain.usecase.InstanceMaintenance
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.reactor.mono
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.SmartInitializingSingleton
import org.springframework.context.SmartLifecycle
import org.springframework.stereotype.Component
import java.time.Duration
import kotlin.time.toKotlinDuration

private val log = LoggerFactory.getLogger(InstanceLifecycle::class.java)

/**
 * The instance's background work. The first heartbeat runs before anything starts (so the registry counts this
 * instance alive before the first device connects); then heartbeats, dead-instance sweeps and relayed deliveries run
 * until shutdown. Stopping happens before the web server's graceful shutdown: every connection is closed (devices
 * reconnect elsewhere) and the instance leaves the registry.
 */
@Component
class InstanceLifecycle(
    private val maintenance: InstanceMaintenance,
    private val router: DeliveryRouter,
    private val properties: RealtimeProperties,
) : SmartInitializingSingleton, SmartLifecycle {

    @Volatile
    private var scope: CoroutineScope? = null

    override fun afterSingletonsInstantiated() {
        mono { maintenance.heartbeat() }.block()
    }

    override fun start() {
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Default).apply {
            launch { repeatEvery("heartbeat", properties.heartbeatInterval) { maintenance.heartbeat() } }
            launch { repeatEvery("dead-instance sweep", properties.sweepInterval) { maintenance.sweep() } }
            launch { repeatEvery("relay subscription", RELAY_RETRY) { router.receiveRelayed() } }
        }
    }

    override fun stop() {
        scope?.cancel()
        scope = null
        mono { maintenance.shutdown() }.block()
    }

    override fun isRunning(): Boolean = scope != null

    /** Default phase: stops before the web server's graceful shutdown, which would otherwise wait on open sockets. */
    override fun getPhase(): Int = SmartLifecycle.DEFAULT_PHASE

    private suspend fun repeatEvery(task: String, interval: Duration, action: suspend () -> Unit) {
        while (true) {
            try {
                action()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                log.warn("Realtime {} failed; retrying in {}", task, interval, e)
            }
            delay(interval.toKotlinDuration())
        }
    }

    private companion object {
        val RELAY_RETRY: Duration = Duration.ofSeconds(1)
    }
}
