package com.techullurgy.howzapp.feature.status.db.converters

import androidx.room3.ColumnTypeConverter
import com.techullurgy.howzapp.feature.status.db.models.StatusContentStored
import kotlinx.serialization.json.Json

object StatusColumnTypeConverters {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @ColumnTypeConverter
    fun statusContentStoredToString(value: StatusContentStored?): String? =
        value?.let { json.encodeToString<StatusContentStored>(it) }

    @ColumnTypeConverter
    fun stringToStatusContentStored(value: String?): StatusContentStored? =
        value?.let { json.decodeFromString<StatusContentStored>(it) }
}
