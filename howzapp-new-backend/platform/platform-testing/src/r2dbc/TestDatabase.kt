package com.techullurgy.howzapp.server.platform.testing.r2dbc

import io.r2dbc.spi.ConnectionFactories
import org.springframework.r2dbc.core.DatabaseClient
import org.springframework.r2dbc.core.await
import java.util.UUID

/**
 * A fresh in-memory H2 database in PostgreSQL mode with a service's real Flyway migrations applied (classpath paths,
 * e.g. `db/migration/V1__auth_schema.sql`). Docker is not run locally, so adapters are tested here; the same tests
 * against Postgres (Testcontainers) belong in CI.
 */
object TestDatabase {

    suspend fun create(vararg migrations: String): DatabaseClient {
        val factory = ConnectionFactories.get("r2dbc:h2:mem:///test-${UUID.randomUUID()};MODE=PostgreSQL;DB_CLOSE_DELAY=-1")
        val db = DatabaseClient.create(factory)
        migrations.forEach { path -> statements(path).forEach { db.sql(it).await() } }
        return db
    }

    private fun statements(path: String): List<String> {
        val sql = checkNotNull(Thread.currentThread().contextClassLoader.getResource(path)) { "$path not on the classpath" }.readText()
        return sql.lines().filterNot { it.trimStart().startsWith("--") }.joinToString("\n")
            .split(';').map(String::trim).filter(String::isNotEmpty)
    }
}
