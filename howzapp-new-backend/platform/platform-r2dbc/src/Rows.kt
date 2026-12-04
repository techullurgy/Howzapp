package com.techullurgy.howzapp.server.platform.r2dbc

import io.r2dbc.spi.Readable
import org.springframework.r2dbc.core.DatabaseClient
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneOffset

/** Timestamps travel as UTC `OffsetDateTime` (`TIMESTAMP WITH TIME ZONE` on every driver). */
fun Instant.toDb(): OffsetDateTime = atOffset(ZoneOffset.UTC)

fun Readable.instant(column: String): Instant =
    requireNotNull(get(column, OffsetDateTime::class.java)) { "$column is null" }.toInstant()

fun Readable.instantOrNull(column: String): Instant? = get(column, OffsetDateTime::class.java)?.toInstant()

fun Readable.string(column: String): String = requireNotNull(get(column, String::class.java)) { "$column is null" }

fun Readable.stringOrNull(column: String): String? = get(column, String::class.java)

fun Readable.boolean(column: String): Boolean = requireNotNull(get(column, java.lang.Boolean::class.java)) { "$column is null" }.booleanValue()

fun Readable.int(column: String): Int = requireNotNull(get(column, Integer::class.java)) { "$column is null" }.toInt()

/** A BIGINT column (also a COUNT(*), which is BIGINT on Postgres and H2). */
fun Readable.long(column: String): Long = requireNotNull(get(column, java.lang.Long::class.java)) { "$column is null" }.toLong()

/** Binds [value], or a typed null. */
inline fun <reified T : Any> DatabaseClient.GenericExecuteSpec.bindNullable(name: String, value: T?): DatabaseClient.GenericExecuteSpec =
    if (value != null) bind(name, value) else bindNull(name, T::class.java)
