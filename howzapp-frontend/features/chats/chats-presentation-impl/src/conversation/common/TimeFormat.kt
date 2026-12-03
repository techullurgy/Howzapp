package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.common

import kotlin.math.abs
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.format
import kotlinx.datetime.format.MonthNames
import kotlinx.datetime.format.Padding
import kotlinx.datetime.format.char
import kotlinx.datetime.toLocalDateTime

internal fun instantFormatToString(instant: Instant): String {
    val date = instant.toLocalDateTime().date
    val today = Clock.System.now().toLocalDateTime().date
    val dateDifference = date.daysUntil(today)
    if (dateDifference == 0) {
        return "Today"
    }
    if (abs(dateDifference) == 1) {
        return "Yesterday"
    }

    return date.format(
        LocalDate.Format {
            day()
            char(' ')
            monthName(MonthNames.ENGLISH_ABBREVIATED)
            if (date.year != today.year) {
                char(' ')
                year()
            }
        }
    )
}

internal fun Instant.toLocalDateTime(): LocalDateTime = toLocalDateTime(TimeZone.currentSystemDefault())

/** "last seen today at 10:45", "last seen yesterday at 21:03", "last seen 3 Dec at 08:15". */
internal fun formatLastSeen(
    lastSeen: Instant,
    now: Instant = Clock.System.now(),
    timeZone: TimeZone = TimeZone.currentSystemDefault(),
): String {
    val seen = lastSeen.toLocalDateTime(timeZone)
    val today = now.toLocalDateTime(timeZone).date
    val time = "${seen.hour.toString().padStart(2, '0')}:${seen.minute.toString().padStart(2, '0')}"
    val day = when (seen.date.daysUntil(today)) {
        0 -> "today"
        1 -> "yesterday"
        else -> seen.date.format(
            LocalDate.Format {
                day(padding = Padding.NONE)
                char(' ')
                monthName(MonthNames.ENGLISH_ABBREVIATED)
                if (seen.date.year != today.year) {
                    char(' ')
                    year()
                }
            }
        )
    }
    return "last seen $day at $time"
}
