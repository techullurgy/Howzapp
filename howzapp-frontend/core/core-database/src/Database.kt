package com.techullurgy.howzapp.core.database

interface Database {
    suspend fun <R> withWriteTransaction(block: suspend () -> R): R
    suspend fun <R> withReadTransaction(block: suspend () -> R): R

    /** Deletes every row of every table (the session ended: the next user must not see this user's data). */
    suspend fun clearAll()
}
