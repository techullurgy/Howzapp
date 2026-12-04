package com.techullurgy.howzapp.root.database

import androidx.room3.withReadTransaction
import androidx.room3.withWriteTransaction
import com.techullurgy.howzapp.core.database.Database

/** Room transactions behind [Database]; provided by `MainDatabaseModule`. */
internal class HowzappDatabaseImpl internal constructor(
    private val howzappRoomDatabase: HowzappRoomDatabase
): Database {
    override suspend fun <R> withWriteTransaction(
        block: suspend () -> R
    ): R {
        return howzappRoomDatabase.withWriteTransaction {
            block()
        }
    }

    override suspend fun <R> withReadTransaction(
        block: suspend () -> R
    ): R {
        return howzappRoomDatabase.withReadTransaction {
            block()
        }
    }

    override suspend fun clearAll() {
        howzappRoomDatabase.clearAllTables()
    }
}
