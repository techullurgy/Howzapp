package com.techullurgy.howzapp.root.database

import androidx.room3.ColumnTypeConverter
import kotlin.time.Instant

/**
 * Instants are stored as epoch milliseconds (INTEGER) so SQL can order, compare and MIN/MAX them.
 */
object CommonColumnTypeConverters {

    @ColumnTypeConverter
    fun instantToEpochMillis(value: Instant?): Long? = value?.toEpochMilliseconds()

    @ColumnTypeConverter
    fun epochMillisToInstant(value: Long?): Instant? = value?.let(Instant::fromEpochMilliseconds)
}
