package com.techullurgy.howzapp.server.status.domain.usecase

import com.techullurgy.howzapp.server.platform.domain.Clock
import com.techullurgy.howzapp.server.status.domain.port.StatusRepository
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import java.time.Duration

private val log = LoggerFactory.getLogger(StatusJanitor::class.java)

/**
 * Removes expired statuses and their views once [KEEP_AFTER_EXPIRY] has passed (late views from offline devices still
 * count until then). Safe to run on every instance.
 */
@Service
class StatusJanitor(private val statuses: StatusRepository, private val clock: Clock) {

    /** One batch; returns how many statuses were removed. */
    suspend fun sweep(batchSize: Int = BATCH): Int {
        val removed = statuses.deleteExpiredBefore(clock.now() - KEEP_AFTER_EXPIRY, batchSize)
        if (removed > 0) log.info("Removed {} expired status(es)", removed)
        return removed
    }

    companion object {
        val KEEP_AFTER_EXPIRY: Duration = Duration.ofDays(1)
        const val BATCH = 500
    }
}
